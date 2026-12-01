package com.jiaxian.analytics.management;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Repository
public class ManagementSettingsRepository {
    private final JdbcTemplate jdbc;
    public ManagementSettingsRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Owner(long channelId, String name, String category, String department) {}
    public record Target(String scopeType, long scopeId, String period, LocalDate periodStart,
                         String metric, double targetValue) {}
    public List<Owner> channels() {
        return jdbc.query("SELECT c.id,c.name,c.category,o.department FROM channel c LEFT JOIN management_channel_owner o ON o.channel_id=c.id ORDER BY c.id",
            (rs, i) -> new Owner(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4)));
    }
    public Map<Long, String> owners() {
        Map<Long,String> result = new LinkedHashMap<>();
        channels().forEach(c -> { if(c.department()!=null) result.put(c.channelId(),c.department()); });
        return result;
    }
    public List<Target> targets() {
        return jdbc.query("SELECT scope_type,scope_id,period,period_start,metric,target_value FROM management_target ORDER BY period_start DESC",
            (rs,i)->new Target(rs.getString(1),rs.getLong(2),rs.getString(3),rs.getDate(4).toLocalDate(),rs.getString(5),rs.getDouble(6)));
    }
    public void saveOwner(long id, String department) {
        jdbc.update("DELETE FROM management_channel_owner WHERE channel_id=?",id);
        if (department != null && !department.isBlank())
            jdbc.update("INSERT INTO management_channel_owner(channel_id,department) VALUES (?,?)",id,department.trim());
    }
    public void saveTarget(Target t) {
        jdbc.execute("LOCK TABLE management_target IN SHARE ROW EXCLUSIVE MODE");
        jdbc.update("DELETE FROM management_target WHERE scope_type=? AND scope_id=? AND period=? AND period_start=? AND metric=?",
            t.scopeType(),t.scopeId(),t.period(),t.periodStart(),t.metric());
        jdbc.update("INSERT INTO management_target(scope_type,scope_id,period,period_start,metric,target_value) VALUES (?,?,?,?,?,?)",
            t.scopeType(),t.scopeId(),t.period(),t.periodStart(),t.metric(),t.targetValue());
    }

    public void lockChannel(long id) {
        jdbc.queryForObject("SELECT id FROM channel WHERE id=? FOR UPDATE",Long.class,id);
    }
}
