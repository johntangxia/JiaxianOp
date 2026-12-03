package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.events.CommunityTelemetry;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@Service
public class CommunityDiscoveryService {
    public record Hot(long id, String title, String channelLabel, long participants) {}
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
        return jdbc.query("""
            SELECT s.content_id,s.title,ch.name,COUNT(DISTINCT e.actor) AS participants
            FROM community_story s JOIN content c ON c.id=s.content_id JOIN channel ch ON ch.id=c.channel_id
            JOIN (SELECT content_id,employee_id AS actor,changed_at AS event_at
                  FROM community_reaction WHERE active=TRUE
                  UNION ALL
                  SELECT cb.content_id,cb.employee_id,cb.create_time FROM comment cb
                  JOIN community_comment_body b ON b.comment_id=cb.id
                  UNION ALL
                  SELECT content_id,member_id,occurred_at FROM community_outbox WHERE event_type='SHARE'
            ) e ON e.content_id=s.content_id
            WHERE e.event_at>? AND e.event_at<=?
            GROUP BY s.content_id,s.title,ch.name,c.publish_time
            ORDER BY participants DESC,c.publish_time DESC,s.content_id DESC LIMIT 30
            """, (rs, n) -> {
                String channel = rs.getString(3);
                return new Hot(rs.getLong(1), rs.getString(2),
                    channel.equals("自动驾驶网络ADN") ? "ADN" : channel, rs.getLong(4));
            }, now.minusHours(24), now);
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
