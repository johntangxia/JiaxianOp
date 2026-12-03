package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.CommunityTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import static org.springframework.http.HttpStatus.*;

@Service
public class SimulationDestinations {
    public record Destination(int step, long channelId, String channel, Long contentId, String title, long visits) {}
    private final JdbcTemplate jdbc;

    public SimulationDestinations(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Destination> read(LocalDate from, LocalDate to, String prefix) {
        if (SimulationDataScope.asOf() == null) throw new ResponseStatusException(NOT_FOUND);
        if (from.isAfter(to) || to.isAfter(from.plusYears(1)) || prefix == null || prefix.length() > 3200
            || !prefix.matches("[a-zA-Z0-9,]+")) throw new ResponseStatusException(BAD_REQUEST,"无效的流向前缀或时间");
        String[] path = prefix.split(",");
        if (path.length > 101) throw new ResponseStatusException(BAD_REQUEST,"流向步骤过深");
        var sql = new StringBuilder("""
            SELECT d.position,ch.id,ch.name,d.content_id,s.title,COUNT(DISTINCT d.visit_id) AS visits
            FROM simulation_step_destination d
            JOIN community_visit v ON v.id=d.visit_id
            JOIN channel ch ON ch.id=d.channel_id
            LEFT JOIN community_story s ON s.content_id=d.content_id
            WHERE v.started_at>=? AND v.started_at<? AND v.source=?
            """);
        var args = new ArrayList<Object>(List.of(from.atStartOfDay(),to.plusDays(1).atStartOfDay(),path[0]));
        int max = Math.max(path.length - 1,3);
        sql.append(" AND d.position<=?");
        args.add(max);
        for (int index = 1; index < path.length; index++) {
            if ("end".equals(path[index]) && index == path.length - 1) {
                sql.append(" AND v.last_step=? AND v.touched_at<=?");
                args.add(index - 1);
                args.add(CommunityTime.now().minusMinutes(30));
            } else {
                sql.append(" AND EXISTS (SELECT 1 FROM community_visit_step p WHERE p.visit_id=v.id AND p.position=? AND p.label_key=?)");
                args.add(index);
                args.add(path[index]);
            }
        }
        sql.append(" GROUP BY d.position,ch.id,ch.name,d.content_id,s.title ORDER BY d.position,visits DESC,ch.id,d.content_id");
        return jdbc.query(sql.toString(),(rs,n) -> new Destination(rs.getInt(1),rs.getLong(2),rs.getString(3),
            rs.getObject(4,Long.class),rs.getString(5),rs.getLong(6)),args.toArray());
    }
}
