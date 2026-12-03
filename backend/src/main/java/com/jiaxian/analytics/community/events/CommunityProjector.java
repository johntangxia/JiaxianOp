package com.jiaxian.analytics.community.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiaxian.analytics.repository.*;
import com.jiaxian.analytics.simulator.BehaviorEventGenerator;
import com.jiaxian.analytics.simulator.ViewDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Random;

@Service
public class CommunityProjector {
    private record Row(long member, String type, Long content, Long ref, LocalDateTime occurred, String payload, boolean processed) {}
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final CommentRepository comments;
    private final BehaviorEventGenerator writer;

    public CommunityProjector(JdbcTemplate jdbc, ObjectMapper json, CommentRepository comments,
                              PvLogRepository pv, EngagementLogRepository engagement, ActiveActionLogRepository actions,
                              ContentAuthorRepository authors, PointsWeightConfigRepository weights, PointsLedgerRepository points,
                              ImpressionRepository impressions, FollowRelationRepository follows, SearchLogRepository searches,
                              ContentTagRepository tags) {
        this.jdbc = jdbc;
        this.json = json;
        this.comments = comments;
        writer = new BehaviorEventGenerator(pv, engagement, actions, authors, weights, points,
            comments, impressions, follows, searches, tags, new Random());
    }

    @Transactional
    public void project(long id) {
        var row = jdbc.query("""
            SELECT member_id,event_type,content_id,reference_id,occurred_at,payload,processed FROM community_outbox
            WHERE id=? FOR UPDATE
            """, (rs, n) -> new Row(rs.getLong(1),rs.getString(2),rs.getObject(3,Long.class),rs.getObject(4,Long.class),
                rs.getTimestamp(5).toLocalDateTime(),rs.getString(6),rs.getBoolean(7)), id).stream().findFirst().orElse(null);
        if (row == null || row.processed) return;
        jdbc.queryForObject("SELECT employee_id FROM community_member WHERE employee_id=? FOR UPDATE", Long.class, row.member);
        // A second worker can fetch a later row before this member's earlier work commits.
        if (jdbc.queryForObject("SELECT COUNT(*) FROM community_outbox WHERE member_id=? AND id<? AND processed=FALSE",
            Long.class, row.member, id) > 0) return;
        switch (row.type) {
            case "EXPOSURE" -> impression(row, data(row), false);
            case "VIEW" -> view(row, data(row));
            case "DWELL" -> dwell(row, data(row));
            case "SEARCH" -> search(row, data(row));
            case "POST", "PUBLISHED" -> writer.generatePost(row.content, row.member, row.occurred, null);
            case "LIKE" -> writer.generateLike(row.content, row.member, row.occurred, null);
            case "FAVORITE" -> writer.generateFavorite(row.content, row.member, row.occurred, null);
            case "SHARE" -> writer.generateShare(row.content, row.member, row.occurred, null);
            case "COMMENT" -> writer.creditComment(comments.findById(row.ref).orElseThrow());
            case "NAVIGATION", "REACTIVATED", "RELATION", "RESERVATION" -> { /* These events contribute only to the visit path. */ }
            default -> throw new IllegalStateException("Unknown community event: " + row.type);
        }
        jdbc.update("UPDATE community_outbox SET processed=TRUE WHERE id=?", id);
    }

    private CommunityTelemetry.Data data(Row row) {
        try { return json.readValue(row.payload, CommunityTelemetry.Data.class); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Cannot decode community event", e); }
    }

    private void view(Row row, CommunityTelemetry.Data data) {
        if (data.exposure() != null) impression(row, data, true);
        if (data.search() != null) jdbc.update("""
            UPDATE search_log SET clicked_content_id=?
            WHERE id=(SELECT k.search_id FROM community_search_key k JOIN community_visit v ON v.id=k.visit_id
                      WHERE v.member_id=? AND k.search_key=? LIMIT 1)
              AND clicked_content_id IS NULL
            """, row.content, row.member, data.search());
        Long id = writer.recordView(row.content, row.member, row.occurred, null,
            new ViewDetail(data.source(), data.entry(), null, null)).getId();
        jdbc.update("""
            INSERT INTO pv_summary_daily(content_id,summary_date,pv_count) VALUES (?,?,1)
            ON DUPLICATE KEY UPDATE pv_count=pv_summary_daily.pv_count+1
            """, row.content, row.occurred.toLocalDate().atStartOfDay());
        jdbc.update("INSERT INTO community_view_key(member_id,view_key,pv_id) VALUES (?,?,?)", row.member, data.view(), id);
    }

    private void impression(Row row, CommunityTelemetry.Data data, boolean clicked) {
        var existing = jdbc.query("""
            SELECT i.id,i.content_id,i.entry_channel_id FROM impression i JOIN community_impression_key k ON k.impression_id=i.id
            JOIN community_visit v ON v.id=k.visit_id
            WHERE v.member_id=? AND k.exposure_key=? LIMIT 1
            """, (rs,n) -> new ImpressionKey(rs.getLong(1),rs.getLong(2),rs.getLong(3)), row.member, data.exposure())
            .stream().findFirst().orElse(null);
        if (existing == null) {
            long id = writer.generateImpression(row.content, row.member, data.entry(), row.occurred, clicked, null).getId();
            jdbc.update("INSERT INTO community_impression_key(visit_id,exposure_key,impression_id) VALUES (?,?,?)",
                data.visit(), data.exposure(), id);
        } else if (clicked && Objects.equals(row.content, existing.content) && Objects.equals(data.entry(), existing.entry)) {
            jdbc.update("UPDATE impression SET clicked=TRUE WHERE id=?", existing.id);
        }
    }

    private record ImpressionKey(long id, long content, long entry) {}

    private void dwell(Row row, CommunityTelemetry.Data data) {
        jdbc.update("""
            UPDATE pv_log
            SET dwell_seconds=GREATEST(COALESCE(dwell_seconds,0), ?),
                completed=COALESCE(completed,FALSE) OR ?
            WHERE id=(SELECT pv_id FROM community_view_key WHERE member_id=? AND view_key=?)
            """, data.seconds(), Boolean.TRUE.equals(data.completed()), row.member, data.view());
    }

    private void search(Row row, CommunityTelemetry.Data data) {
        long id = writer.generateSearch(row.member, data.keyword(), row.occurred, null, null).getId();
        jdbc.update("INSERT INTO community_search_key(visit_id,search_key,search_id) VALUES (?,?,?)",
            data.visit(), data.search(), id);
    }
}
