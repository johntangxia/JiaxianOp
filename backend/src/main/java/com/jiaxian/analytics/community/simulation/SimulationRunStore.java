package com.jiaxian.analytics.community.simulation;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiaxian.analytics.community.CommunityTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import static org.springframework.http.HttpStatus.*;

@Repository
public class SimulationRunStore {
    public enum Status { QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELLED, ARCHIVED }

    public record Run(UUID runId, Status status, String stage, int progress, SimulationConfig config,
                      SimulationEventWriter.Summary resultSummary, String failureMessage, LocalDateTime createdAt,
                      boolean cancelRequested, @JsonIgnore long ownerId) {}
    public record Template(UUID id, String name, SimulationConfig config, LocalDateTime updatedAt) {}

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final DataSource connections;

    public SimulationRunStore(JdbcTemplate jdbc, ObjectMapper json, DataSource connections) {
        this.jdbc = jdbc;
        this.json = json;
        this.connections = connections;
    }

    Run create(long owner, UUID requestKey, SimulationConfig config) {
        if (requestKey == null || config == null) throw new ResponseStatusException(BAD_REQUEST, "任务参数及请求编号必填");
        jdbc.update("""
            INSERT INTO simulation_run(id,owner_id,request_key,config_json,status,stage,created_at)
            VALUES (?,?,?,?,'QUEUED','queued',?) ON DUPLICATE KEY UPDATE created_at=created_at
            """, UUID.randomUUID().toString(), owner, requestKey.toString(), write(config), CommunityTime.now());
        var run = jdbc.queryForObject("SELECT * FROM simulation_run WHERE owner_id=? AND request_key=?",
            this::row, owner, requestKey.toString());
        if (run == null || !run.config.equals(config)) throw new ResponseStatusException(CONFLICT, "请求编号已关联其他任务参数");
        return run;
    }

    public Run get(UUID id) {
        return jdbc.query("SELECT * FROM simulation_run WHERE id=?", this::row, id.toString()).stream().findFirst()
            .orElseThrow(() -> unavailable());
    }

    public Run readable(UUID id) {
        var run = get(id);
        if (run.status != Status.SUCCEEDED) throw unavailable();
        return run;
    }

    List<Run> list(boolean operator) {
        String where = operator ? "" : " WHERE status='SUCCEEDED'";
        return jdbc.query("SELECT * FROM simulation_run" + where + " ORDER BY created_at DESC,id DESC LIMIT 100", this::row);
    }

    Run next() {
        return jdbc.query("""
            SELECT * FROM simulation_run WHERE status IN ('RUNNING','QUEUED')
            ORDER BY CASE WHEN status='RUNNING' THEN 0 ELSE 1 END,created_at,id LIMIT 1
            """, this::row).stream().findFirst().orElse(null);
    }

    void start(UUID id) {
        jdbc.update("""
            UPDATE simulation_run SET status='RUNNING',stage='generating',progress=5 WHERE id=? AND status='QUEUED'
            """, id.toString());
    }

    void progress(UUID id, String stage, int progress) {
        jdbc.update("UPDATE simulation_run SET stage=?,progress=GREATEST(progress,?) WHERE id=? AND status='RUNNING'",
            stage, progress, id.toString());
    }

    void succeed(UUID id, SimulationEventWriter.Summary summary) {
        int changed = jdbc.update("""
            UPDATE simulation_run SET status='SUCCEEDED',stage='complete',progress=100,summary_json=?
            WHERE id=? AND status='RUNNING' AND cancel_requested=FALSE
            """, write(summary), id.toString());
        if (changed == 0) finishCancelled(id);
    }

    void failed(UUID id) {
        jdbc.update("""
            UPDATE simulation_run SET status='FAILED',stage='failed',failure_message='生成或投影失败，可使用原参数重新运行。'
            WHERE id=? AND status='RUNNING' AND cancel_requested=FALSE
            """, id.toString());
        finishCancelled(id);
    }

    void requestCancel(UUID id) {
        jdbc.update("""
            UPDATE simulation_run
            SET cancel_requested=TRUE,status=CASE WHEN status='QUEUED' THEN 'CANCELLED' ELSE status END,
                stage=CASE WHEN status='QUEUED' THEN 'cancelled' ELSE stage END
            WHERE id=? AND status IN ('QUEUED','RUNNING')
            """, id.toString());
    }

    void finishCancelled(UUID id) {
        jdbc.update("""
            UPDATE simulation_run SET status='CANCELLED',stage='cancelled'
            WHERE id=? AND status='RUNNING' AND cancel_requested=TRUE
            """, id.toString());
    }

    void archive(UUID id) {
        int changed = jdbc.update("""
            UPDATE simulation_run SET status='ARCHIVED',stage='archived'
            WHERE id=? AND status IN ('SUCCEEDED','FAILED','CANCELLED','ARCHIVED')
            """, id.toString());
        if (changed == 0) throw new ResponseStatusException(CONFLICT, "请先等待任务结束或取消");
    }

    void withDispatcher(Runnable work) {
        if (jdbc.queryForObject("SELECT count(*) FROM simulation_dispatch WHERE id=1", Long.class) == 0) {
            jdbc.update("INSERT INTO simulation_dispatch(id) VALUES (1) ON DUPLICATE KEY UPDATE marker=marker");
        }
        try (var connection = connections.getConnection()) {
            connection.setAutoCommit(false);
            try (var statement = connection.createStatement()) {
                statement.executeQuery("SELECT id FROM simulation_dispatch WHERE id=1 FOR UPDATE NOWAIT").close();
                work.run();
            } finally {
                connection.rollback();
            }
        } catch (SQLException busy) {
            if (!"55P03".equals(busy.getSQLState())) throw new IllegalStateException("Cannot acquire simulation dispatcher", busy);
        }
    }

    List<Template> templates(long owner) {
        return jdbc.query("SELECT * FROM simulation_template WHERE owner_id=? ORDER BY updated_at DESC,id DESC LIMIT 100",
            this::template, owner);
    }

    Template saveTemplate(long owner, UUID templateId, String name, SimulationConfig config) {
        String title = name == null ? "" : name.trim();
        if (title.isBlank() || title.length() > 80 || config == null) throw new ResponseStatusException(BAD_REQUEST, "请输入 1 至 80 字的模板名称");
        var id = templateId == null ? UUID.randomUUID() : templateId;
        var now = CommunityTime.now();
        if (templateId == null) {
            jdbc.update("INSERT INTO simulation_template(id,owner_id,name,config_json,updated_at) VALUES (?,?,?,?,?)",
                id.toString(), owner, title, write(config), now);
        } else if (jdbc.update("UPDATE simulation_template SET name=?,config_json=?,updated_at=? WHERE id=? AND owner_id=?",
            title, write(config), now, id.toString(), owner) == 0) {
            throw new ResponseStatusException(NOT_FOUND, "模板不存在");
        }
        return new Template(id,title,config,now);
    }

    private Run row(ResultSet rs, int number) throws SQLException {
        return new Run(UUID.fromString(rs.getString("id")), Status.valueOf(rs.getString("status")), rs.getString("stage"),
            rs.getInt("progress"), read(rs.getString("config_json"),SimulationConfig.class),
            read(rs.getString("summary_json"),SimulationEventWriter.Summary.class),
            rs.getString("failure_message"),rs.getTimestamp("created_at").toLocalDateTime(),
            rs.getBoolean("cancel_requested"),rs.getLong("owner_id"));
    }

    private Template template(ResultSet rs, int number) throws SQLException {
        return new Template(UUID.fromString(rs.getString("id")),rs.getString("name"),
            read(rs.getString("config_json"),SimulationConfig.class),rs.getTimestamp("updated_at").toLocalDateTime());
    }

    private String write(Object value) {
        try { return json.writeValueAsString(value); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Cannot save simulation result", ex); }
    }

    private <T> T read(String value, Class<T> type) {
        if (value == null) return null;
        try { return json.readValue(value, type); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Cannot read simulation result", ex); }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(NOT_FOUND, "模拟批次不存在或尚不可用");
    }
}
