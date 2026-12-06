package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.events.CommunityTelemetry;
import com.jiaxian.analytics.community.simulation.SimulationDataScope;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Objects;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@Service
public class CommunityDiscoveryService {
    public record Hot(long id, String title, String channelLabel, long participants) {}
    public record Ranked(long id, String title, String channelLabel, long participants, LocalDateTime publishedAt) {}
    public record Board(String kind, String source, LocalDateTime from, LocalDateTime asOf, Ranked pinned, List<Ranked> items) {}
    private record Snapshot(LocalDateTime asOf, Long pinnedId) {}
    private static final int BOARD_LIMIT = 20;
    private static final String STORY = """
        FROM community_story s JOIN content c ON c.id=s.content_id JOIN channel ch ON ch.id=c.channel_id
        """;
    private static final String SORT = " ORDER BY participants DESC,c.publish_time DESC,s.content_id DESC LIMIT ?";

    public record Live(long id, String title, String host, LocalDateTime startsAt, LocalDateTime endsAt,
                       String state, boolean reserved, Long replayContentId) {}
    private final JdbcTemplate jdbc;
    private final CommunityTelemetry telemetry;

    public CommunityDiscoveryService(JdbcTemplate jdbc, CommunityTelemetry telemetry) {
        this.jdbc = jdbc;
        this.telemetry = telemetry;
    }

    public List<Hot> trending() { return trending(CommunityTime.now()); }

    List<Hot> trending(LocalDateTime now) {
        return recent("all", now, 30).stream()
            .map(row -> new Hot(row.id(), row.title(), row.channelLabel(), row.participants())).toList();
    }

    public Board board(String kind, Member member) {
        return board(kind, member.demo() && SimulationDataScope.asOf() == null, CommunityTime.now());
    }

    Board board(String kind, boolean demo, LocalDateTime now) {
        contentType(kind);
        if (demo) {
            // Every sublist uses the same recent/sample source.
            boolean full = recent("discussion", now, BOARD_LIMIT).size() == BOARD_LIMIT
                && recent("video", now, BOARD_LIMIT).size() == BOARD_LIMIT;
            if (!full) {
                var sample = sample(kind);
                if (sample != null) return sample;
            }
        }
        return new Board(kind, "RECENT", now.minusHours(24), now, null, recent(kind, now, BOARD_LIMIT));
    }

    private List<Ranked> recent(String kind, LocalDateTime now, int limit) {
        var type = contentType(kind);
        var args = new ArrayList<Object>(List.of(now.minusHours(24), now));
        if (type != null) args.add(type);
        args.add(limit);
        return jdbc.query("""
            SELECT s.content_id,s.title,ch.name,COUNT(DISTINCT e.actor) AS participants,c.publish_time
            """ + STORY + """
            JOIN (SELECT content_id,employee_id AS actor,changed_at AS event_at
                  FROM community_reaction WHERE active=TRUE
                  UNION ALL
                  SELECT cb.content_id,cb.employee_id,cb.create_time FROM comment cb
                  JOIN community_comment_body b ON b.comment_id=cb.id
                  UNION ALL
                  SELECT content_id,member_id,occurred_at FROM community_outbox WHERE event_type='SHARE'
            ) e ON e.content_id=s.content_id
            WHERE e.event_at>? AND e.event_at<=?
            """ + (type == null ? "" : " AND c.type=?")
            + " GROUP BY s.content_id,s.title,ch.name,c.publish_time" + SORT,
            this::ranked, args.toArray());
    }

    private Board sample(String kind) {
        var snapshot = jdbc.query("SELECT as_of,pinned_id FROM community_demo_hot_snapshot WHERE sample_key=?",
            (rs, n) -> new Snapshot(rs.getTimestamp(1).toLocalDateTime(), rs.getObject(2, Long.class)), CommunityDemoSeed.EDITORIAL)
            .stream().findFirst().orElse(null);
        if (snapshot == null) return null;

        Ranked pinned = snapshot.pinnedId() == null ? null : jdbc.query(
            "SELECT s.content_id,s.title,ch.name,0 AS participants,c.publish_time " + STORY + " WHERE s.content_id=?",
            this::ranked, snapshot.pinnedId()).stream().findFirst().orElse(null);
        var type = contentType(kind);
        var args = new ArrayList<Object>(List.of(CommunityDemoSeed.EDITORIAL));
        if (type != null) args.add(type);
        args.add(BOARD_LIMIT);
        var rows = jdbc.query("""
            SELECT s.content_id,s.title,ch.name,r.participants,c.publish_time
            """ + STORY + """
            JOIN community_demo_hot_story r ON r.content_id=s.content_id
            WHERE r.sample_key=?
            """ + (type == null ? "" : " AND c.type=?") + SORT, this::ranked, args.toArray());
        return new Board(kind, "DEMO_SAMPLE", snapshot.asOf().minusHours(24), snapshot.asOf(), pinned, rows);
    }

    private static String contentType(String kind) {
        return switch (kind) {
            case "all" -> null;
            case "discussion" -> "ARTICLE";
            case "video" -> "VIDEO";
            default -> throw new ResponseStatusException(BAD_REQUEST, "未知热榜分区");
        };
    }

    private Ranked ranked(ResultSet rs, int row) throws SQLException {
        String channel = rs.getString(3);
        return new Ranked(rs.getLong(1), rs.getString(2), Objects.equals(channel, "自动驾驶网络ADN") ? "ADN" : channel,
            rs.getLong(4), rs.getTimestamp(5).toLocalDateTime());
    }

    public List<Live> live(Member member) {
        var now = CommunityTime.now();
        return jdbc.query("""
            SELECT l.id,l.title,l.host,l.starts_at,l.ends_at,l.replay_content_id,
                CASE WHEN r.employee_id IS NULL THEN FALSE ELSE TRUE END AS reserved
            FROM community_live l LEFT JOIN community_reservation r ON r.live_id=l.id AND r.employee_id=?
            ORDER BY l.starts_at DESC,l.id DESC LIMIT 50
            """, (rs, n) -> {
                LocalDateTime starts = rs.getTimestamp(4).toLocalDateTime(), ends = rs.getTimestamp(5).toLocalDateTime();
                Long replay = now.isBefore(ends) ? null : rs.getObject(6, Long.class);
                return new Live(rs.getLong(1), rs.getString(2), rs.getString(3), starts, ends,
                    now.isBefore(starts) ? "UPCOMING" : now.isBefore(ends) ? "IN_PROGRESS" : replay == null ? "ENDED" : "REPLAY",
                    rs.getBoolean(7), replay);
            }, member.memberId());
    }

    @Transactional
    public boolean reserve(Member member, long liveId, boolean active) {
        return reserve(member, liveId, active, null);
    }

    @Transactional
    public boolean reserve(Member member, long liveId, boolean active, String visitId) {
        var starts = jdbc.query("SELECT starts_at FROM community_live WHERE id=?",
            (rs, n) -> rs.getTimestamp(1).toLocalDateTime(), liveId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "场次不存在"));
        if (active && !CommunityTime.now().isBefore(starts)) throw new ResponseStatusException(CONFLICT, "该场次已开始");
        jdbc.queryForObject("SELECT employee_id FROM community_member WHERE employee_id=? FOR UPDATE", Long.class, member.memberId());
        int changed = active ? jdbc.update("""
            INSERT INTO community_reservation(live_id,employee_id)
            SELECT ?,? WHERE NOT EXISTS (SELECT 1 FROM community_reservation WHERE live_id=? AND employee_id=?)
            """, liveId, member.memberId(), liveId, member.memberId())
            : jdbc.update("DELETE FROM community_reservation WHERE live_id=? AND employee_id=?", liveId, member.memberId());
        if (changed > 0) telemetry.interaction(member.memberId(), visitId, "reserve:" + java.util.UUID.randomUUID(),
            "RESERVATION", null, liveId, active ? "reserve" : "cancelReservation");
        return active;
    }
}
