package com.jiaxian.analytics.community.events;

import com.jiaxian.analytics.community.CommunityTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class CommunityVisitFlow {
    public record Path(List<String> path, long count, boolean hasMore) {
        public Path(List<String> path, long count) { this(path, count, false); }
    }
    private record Count(long visits, boolean hasMore) {}
    public record Result(long total, List<Path> visits) {}
    private record Visit(List<String> path, LocalDateTime touched, int steps) {}
    private final JdbcTemplate jdbc;

    public CommunityVisitFlow(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Result read(LocalDate from, LocalDate to, String prefix) {
        if (from.isAfter(to) || to.isAfter(from.plusYears(1))) throw new ResponseStatusException(BAD_REQUEST, "日期范围无效（最长一年）");
        if (prefix != null && (prefix.length() > 3200 || !prefix.matches("[a-zA-Z0-9,]*"))) throw new ResponseStatusException(BAD_REQUEST);
        List<String> filter = prefix == null || prefix.isBlank() ? List.of() : List.of(prefix.split(","));
        int limit = Math.max(1, filter.size()) + 3;
        var expiration = CommunityTime.now().minusMinutes(CommunityTelemetry.TIMEOUT_MINUTES);
        Map<String, Visit> sessions = new LinkedHashMap<>();
        jdbc.query("""
            SELECT v.id,v.source,v.touched_at,s.label_key,v.last_step FROM community_visit v
            LEFT JOIN community_visit_step s ON v.id=s.visit_id AND s.position<?
            WHERE v.started_at>=? AND v.started_at<? ORDER BY v.id,s.position
            """, rs -> {
                String id = rs.getString(1);
                Visit row = sessions.get(id);
                if (row == null) {
                    row = new Visit(new ArrayList<>(List.of(rs.getString(2))), rs.getTimestamp(3).toLocalDateTime(), rs.getInt(5));
                    sessions.put(id, row);
                }
                if (rs.getString(4) != null) row.path.add(rs.getString(4));
            }, limit, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Map<List<String>, Count> counts = new HashMap<>();
        long total = 0;
        for (Visit visit : sessions.values()) {
            boolean ended = !visit.touched.isAfter(expiration);
            if (ended && visit.steps + 1 == visit.path.size() && visit.path.size() < limit) visit.path.add("end");
            if (visit.path.size() < filter.size() || !visit.path.subList(0, filter.size()).equals(filter)) continue;
            boolean more = visit.steps + (ended ? 2 : 1) > limit;
            counts.merge(List.copyOf(visit.path), new Count(1, more),
                (a, b) -> new Count(a.visits + b.visits, a.hasMore || b.hasMore));
            total++;
        }
        var paths = counts.entrySet().stream().map(e -> new Path(e.getKey(), e.getValue().visits, e.getValue().hasMore))
            .sorted(Comparator.comparingLong(Path::count).reversed().thenComparing(p -> String.join(",", p.path)))
            .toList();
        return new Result(total, paths);
    }
}
