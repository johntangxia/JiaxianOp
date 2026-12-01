package com.jiaxian.analytics.management;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.sql.Date;
import java.util.*;

@Repository
public class ManagementQueryRepository {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;
    public ManagementQueryRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; this.named=new NamedParameterJdbcTemplate(jdbc); }
    public record Coverage(LocalDate first,LocalDate last) {
        public boolean covers(LocalDate from,LocalDate to) {
            return first!=null && from!=null && !from.isBefore(first) && !to.isAfter(last);
        }
    }
    public Coverage coverage() {
        return jdbc.queryForObject("SELECT MIN(event_date),MAX(event_date) FROM (SELECT MIN(view_time)::date AS event_date FROM pv_log UNION ALL SELECT MAX(view_time)::date FROM pv_log "
            +"UNION ALL SELECT MIN(occur_time)::date FROM active_action_log UNION ALL SELECT MAX(occur_time)::date FROM active_action_log) d",
            (rs,i)->new Coverage(date(rs.getDate(1)),date(rs.getDate(2))));
    }
    public record Figures(long pv,long uv,long interactions,long creators,long commenters) {}
    public Figures figures(LocalDate from,LocalDate to,String department) {
        if(from==null || to==null || to.isBefore(from)) return new Figures(0,0,0,0,0);
        Map<String,Object> params=new HashMap<>();
        params.put("from",from.atStartOfDay()); params.put("end",to.plusDays(1).atStartOfDay());
        params.put("authorFrom",to.minusDays(89).atStartOfDay()); params.put("department",department);
        String scope=department==null?"":" WHERE EXISTS (SELECT 1 FROM management_channel_owner o WHERE o.channel_id=c.channel_id AND o.department=:department)";
        String sql="WITH scoped AS (SELECT c.id FROM content c"+scope+"), views AS (SELECT COUNT(*) pv,COUNT(DISTINCT viewer_employee_id) uv FROM pv_log WHERE content_id IN (SELECT id FROM scoped) AND view_time>=:from AND view_time<:end), "
            +"comments AS (SELECT COUNT(*) total,COUNT(DISTINCT employee_id) users FROM comment WHERE content_id IN (SELECT id FROM scoped) AND create_time>=:from AND create_time<:end), "
            +"engagement AS (SELECT COUNT(*) total FROM engagement_log WHERE content_id IN (SELECT id FROM scoped) AND occur_time>=:from AND occur_time<:end), "
            +"authors AS (SELECT a.employee_id FROM content_author a JOIN content c ON c.id=a.content_id WHERE c.id IN (SELECT id FROM scoped) AND c.publish_time>=:authorFrom AND c.publish_time<:end GROUP BY a.employee_id HAVING COUNT(DISTINCT c.id)>=3) "
            +"SELECT v.pv,v.uv,m.total+e.total,(SELECT COUNT(*) FROM authors),m.users FROM views v CROSS JOIN comments m CROSS JOIN engagement e";
        return named.queryForObject(sql,params,(rs,i)->new Figures(rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getLong(4),rs.getLong(5)));
    }
    public record ExpertSummary(LocalDate snapshotDate,long stars,long stable,long alerts) {}
    public ExpertSummary experts(LocalDate to) {
        Date date=jdbc.queryForObject("SELECT MAX(as_of_date) FROM blogger_rfm_score WHERE as_of_date<=?",Date.class,to);
        if(date==null) return new ExpertSummary(null,0,0,0);
        return jdbc.queryForObject("SELECT COUNT(CASE WHEN segment_label='STAR_KOL' THEN 1 END),COUNT(CASE WHEN segment_label='STEADY' THEN 1 END),COUNT(CASE WHEN churn_alert THEN 1 END) FROM blogger_rfm_score WHERE as_of_date=?",
            (rs,i)->new ExpertSummary(date.toLocalDate(),rs.getLong(1),rs.getLong(2),rs.getLong(3)),date);
    }
    public record Discussion(long contentId,String type,long comments,long participants) {}
    public List<Discussion> discussions(LocalDate from,LocalDate to,String department) {
        Map<String,Object> params=new HashMap<>();
        params.put("from",from.atStartOfDay());params.put("end",to.plusDays(1).atStartOfDay());params.put("department",department);
        return named.query("SELECT c.id,c.type,COUNT(*),COUNT(DISTINCT m.employee_id) FROM comment m JOIN content c ON c.id=m.content_id "
            +"WHERE m.create_time>=:from AND m.create_time<:end "
            +(department==null?"":"AND EXISTS (SELECT 1 FROM management_channel_owner o WHERE o.channel_id=c.channel_id AND o.department=:department) ")
            +"GROUP BY c.id,c.type ORDER BY COUNT(*) DESC,c.id LIMIT 5",params,
            (rs,i)->new Discussion(rs.getLong(1),rs.getString(2),rs.getLong(3),rs.getLong(4)));
    }
    private static LocalDate date(Date date) { return date==null?null:date.toLocalDate(); }
}
