package com.jiaxian.analytics.community.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiaxian.analytics.community.ChannelCatalog;
import com.jiaxian.analytics.community.CommunityFeedQuery;
import com.jiaxian.analytics.community.CommunityTime;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import com.jiaxian.analytics.domain.ViewSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Set;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;

@Service
public class CommunityTelemetry {
    static final int TIMEOUT_MINUTES = 30;
    private static final Set<String> SOURCES = Set.of("welink", "w3", "app", "w3search", "otherSite",
        "direct", "voice", "public", "pending");
    private static final Set<String> NAVIGATION = Set.of("channel", "domain", "personal", "recommended", "follow", "other");
    private static final int MAX_STEPS = 100;
    private final JdbcTemplate jdbc;
    private final CommunityOutbox outbox;
    private final ChannelCatalog channels;
    private final CommunityFeedQuery content;
    private final ObjectMapper json;

    public record Event(String eventId, String visitId, String type, Long contentId, String channelKey,
                        String impressionId, String step, String viewId, Integer seconds, Boolean completed,
                        String keyword, String searchId, OffsetDateTime occurredAt) {}
    public record Data(String visit, Long entry, ViewSource source, String exposure, String view, Integer seconds,
                Boolean completed, String keyword, String search) {}
    private record Visit(String id, String source, LocalDateTime touched) {}

    public CommunityTelemetry(JdbcTemplate jdbc, CommunityOutbox outbox, ChannelCatalog channels,
                              CommunityFeedQuery content, ObjectMapper json) {
        this.jdbc = jdbc;
        this.outbox = outbox;
        this.channels = channels;
        this.content = content;
        this.json = json;
    }

    @Transactional
    public String open(Member member, String previous, String requestId, String source) {
        requireId(requestId);
        lock(member.memberId());
        var now = CommunityTime.now();
        Visit repeated = lookup(member.memberId(), requestId);
        if (repeated != null) return repeated.id;
        Visit visit = lookup(member.memberId(), previous);
        if (current(visit, now)) return visit.id;
        if (source == null || !SOURCES.contains(source)) source = "pending";
        jdbc.update("INSERT INTO community_visit(id,member_id,source,started_at,touched_at) VALUES (?,?,?,?,?)",
            requestId, member.memberId(), source, now, now);
        return requestId;
    }

    @Transactional
    public void record(Member member, Event event) {
        requireId(event.eventId);
        requireId(event.visitId);
        if (event.type == null) throw new ResponseStatusException(BAD_REQUEST);
        long actor = member.memberId();
        lock(actor);
        String eventKey = "event:" + actor + ":" + event.eventId;
        if (exists(eventKey)) return;

        var now = CommunityTime.now();
        Visit visit = lookup(actor, event.visitId);
        // A final dwell update can arrive after the visit expires.
        if (visit == null || (!event.type.equals("DWELL") && !current(visit, now))) {
            throw new ResponseStatusException(CONFLICT, "请重新开始访问");
        }

        Long entry = event.channelKey == null ? null : channels.require(event.channelKey).id();
        String keyword = event.keyword == null ? null : event.keyword.trim();
        ViewSource source = entry != null ? ViewSource.ENTRY : event.searchId != null ? ViewSource.SEARCH
            : "browse".equals(event.step) ? ViewSource.OTHER : Set.of("welink", "app", "public").contains(visit.source) ? ViewSource.SHARE
            : visit.source.equals("w3search") ? ViewSource.SEARCH : ViewSource.OTHER;
        String step = switch (event.type) {
            case "EXPOSURE" -> {
                published(event.contentId);
                requireId(event.impressionId);
                if (entry == null) throw new ResponseStatusException(BAD_REQUEST, "曝光需要入口频道");
                yield null;
            }
            case "VIEW" -> {
                published(event.contentId);
                if (event.impressionId != null) {
                    requireId(event.impressionId);
                    if (entry == null) throw new ResponseStatusException(BAD_REQUEST, "点击需要入口频道");
                }
                yield "browse".equals(event.step) ? "browse" : "content";
            }
            case "DWELL" -> {
                requireId(event.viewId);
                if (event.seconds == null || event.seconds < 0 || event.seconds > 14400) {
                    throw new ResponseStatusException(BAD_REQUEST, "停留时长无效");
                }
                yield null;
            }
            case "SEARCH" -> {
                if (keyword == null || keyword.isBlank() || keyword.length() > 100) throw new ResponseStatusException(BAD_REQUEST);
                yield "search";
            }
            case "NAVIGATION" -> {
                if (event.step == null || !NAVIGATION.contains(event.step)) throw new ResponseStatusException(BAD_REQUEST);
                yield event.step;
            }
            default -> throw new ResponseStatusException(BAD_REQUEST, "行为类型无效");
        };
        if (event.searchId != null) requireId(event.searchId);
        Data data = new Data(visit.id, entry, source, event.impressionId, event.type.equals("VIEW") ? event.eventId : event.viewId,
            event.seconds, event.completed, keyword, event.type.equals("SEARCH") ? event.eventId : event.searchId);
        outbox.append(eventKey, actor, event.type, event.contentId, null, serialize(data));
        var reported = event.occurredAt == null ? null
            : event.occurredAt.atZoneSameInstant(ZoneId.of("Asia/Shanghai")).toLocalDateTime();
        boolean expired = !current(visit, now);
        link(eventKey, visit, reported);
        if (!expired) appendStep(visit.id, step, now);
    }

    // Runs inside the interaction's transaction while the actor membership row is locked.
    public void interaction(long actor, String visitId, String eventKey, String type, Long contentId, Long ref, String step) {
        if (exists(eventKey)) return;
        outbox.append(eventKey, actor, type, contentId, ref, null);
        var now = CommunityTime.now();
        Visit visit = lookup(actor, visitId);
        if (current(visit, now)) {
            link(eventKey, visit, now);
            appendStep(visit.id, step, now);
        }
    }

    private void link(String eventKey, Visit visit, LocalDateTime reported) {
        jdbc.update("""
            INSERT INTO community_visit_event(event_key,visit_id,sequence_no,reported_at)
            SELECT ?,?,COALESCE(MAX(sequence_no),0)+1,? FROM community_visit_event WHERE visit_id=?
            """, eventKey, visit.id, reported, visit.id);
    }

    private void published(Long contentId) {
        if (contentId == null) throw new ResponseStatusException(BAD_REQUEST);
        content.detail(contentId);
    }

    private void lock(long actor) {
        jdbc.queryForObject("SELECT employee_id FROM community_member WHERE employee_id=? FOR UPDATE", Long.class, actor);
    }

    private boolean exists(String eventKey) {
        return !jdbc.queryForList("SELECT id FROM community_outbox WHERE event_key=?", Long.class, eventKey).isEmpty();
    }

    private Visit lookup(long actor, String id) {
        if (id == null || id.length() != 36) return null;
        return jdbc.query("SELECT id,source,touched_at FROM community_visit WHERE id=? AND member_id=?",
            (rs,n) -> new Visit(rs.getString(1), rs.getString(2), rs.getTimestamp(3).toLocalDateTime()), id, actor)
            .stream().findFirst().orElse(null);
    }

    private boolean current(Visit visit, LocalDateTime now) {
        return visit != null && visit.touched.isAfter(now.minusMinutes(TIMEOUT_MINUTES));
    }

    private void appendStep(String visit, String step, LocalDateTime now) {
        jdbc.update("UPDATE community_visit SET touched_at=? WHERE id=?", now, visit);
        if (step == null) return;
        int index = Objects.requireNonNull(jdbc.queryForObject("SELECT last_step FROM community_visit WHERE id=?", Integer.class, visit));
        if (index >= MAX_STEPS) return;
        jdbc.update("INSERT INTO community_visit_step(visit_id,position,label_key) VALUES (?,?,?)", visit, index + 1, step);
        jdbc.update("UPDATE community_visit SET last_step=? WHERE id=?", index + 1, visit);
    }

    private String serialize(Data value) {
        try { return json.writeValueAsString(value); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize community event", e); }
    }

    private static void requireId(String value) {
        if (value == null || !value.matches("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}")) {
            throw new ResponseStatusException(BAD_REQUEST, "请求编号无效");
        }
    }
}
