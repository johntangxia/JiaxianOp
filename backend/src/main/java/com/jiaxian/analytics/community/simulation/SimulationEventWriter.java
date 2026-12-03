package com.jiaxian.analytics.community.simulation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiaxian.analytics.community.ChannelCatalog;
import com.jiaxian.analytics.community.events.CommunityProjector;
import com.jiaxian.analytics.community.events.CommunityTelemetry.Data;
import com.jiaxian.analytics.domain.ViewSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SimulationEventWriter {
    public record Summary(long visits, long impressions, long initialExposures, long clicks, long pv,
                          long continuingVisits, long interactions, long points, long members, long content,
                          long eligibleQuestions, long repliedQuestions, long eligibleReaders, long returningReaders, long discussionReturningReaders,
                          Map<String, Long> sources, Map<String, Long> activities) {}
    private record ScopeIds(Map<String, ChannelCatalog.Item> byKey, SimulationConfig config) {
        long channel(int content) {
            return byKey.get(channelKey(content)).id();
        }
        String channelKey(int content) {
            return config.channelKeys().get((content - 1) % config.channelKeys().size());
        }
    }

    private static final String FIRST_REPLIES = """
        WITH first_reply AS (
          SELECT q.employee_id,r.create_time,d.return_visit_id,
             row_number() OVER (PARTITION BY q.employee_id ORDER BY r.create_time,r.id) AS reply_rank
          FROM simulation_discussion d JOIN comment q ON q.id=d.question_id JOIN comment r ON r.id=d.reply_id
        )
        """;

    private final JdbcTemplate jdbc;
    private final ChannelCatalog catalog;
    private final SimulationScenarioPlanner planner;
    private final CommunityProjector projector;
    private final ObjectMapper json;
    private final TransactionTemplate transaction;

    public SimulationEventWriter(JdbcTemplate jdbc, ChannelCatalog catalog, SimulationScenarioPlanner planner,
                                 CommunityProjector projector, ObjectMapper json, PlatformTransactionManager transactions) {
        this.jdbc = jdbc;
        this.catalog = catalog;
        this.planner = planner;
        this.projector = projector;
        this.json = json;
        transaction = new TransactionTemplate(transactions);
    }

    public boolean generate(UUID runId, SimulationConfig config) {
        var plan = planner.plan(config);
        return SimulationDataScope.write(runId, () -> Boolean.TRUE.equals(transaction.execute(ignored -> {
            if (count("SELECT count(*) FROM community_seed WHERE seed_key='scenario-v1' AND complete") > 0) return false;
            config.validateChannels(catalog);
            var ids = new ScopeIds(catalog.list().stream().collect(Collectors.toMap(ChannelCatalog.Item::key, Function.identity())), config);
            dimensions(ids);
            var questions = plan.discussions().stream().collect(Collectors.toMap(SimulationScenarioPlanner.Discussion::visit, Function.identity()));
            for (var visit : plan.visits()) writeVisit(ids, visit, questions.get(visit.number()));
            for (var discussion : plan.discussions()) writeDiscussion(discussion);
            jdbc.update("INSERT INTO community_seed(seed_key,complete) VALUES ('scenario-v1',TRUE)");
            return true;
        })));
    }

    public int project(UUID runId, int limit) {
        if (limit < 1 || limit > 1000) throw new IllegalArgumentException("Invalid simulation projection size");
        return SimulationDataScope.write(runId, () -> Objects.requireNonNull(transaction.execute(status -> {
            var rows = jdbc.queryForList("SELECT id FROM community_outbox WHERE processed=FALSE ORDER BY id LIMIT " + limit, Long.class);
            rows.forEach(projector::project);
            return rows.size();
        })));
    }

    public long pending(UUID id) {
        return SimulationDataScope.read(id, () -> count("SELECT count(*) FROM community_outbox WHERE processed=FALSE"));
    }

    public Summary summarize(UUID runId, SimulationConfig config) {
        return SimulationDataScope.read(runId, () -> {
            var cutoff = config.to().plusDays(1).atStartOfDay().minusDays(7);
            long pv = count("SELECT count(*) FROM pv_log");
            long clicks = count("SELECT count(*) FROM impression WHERE clicked=TRUE");
            long visits = count("SELECT count(*) FROM community_visit");
            long impressions = count("SELECT count(*) FROM impression");
            long initial = count("""
                SELECT count(*) FROM (
                  SELECT v.id FROM community_visit v
                  JOIN community_impression_key k ON k.visit_id=v.id JOIN impression i ON i.id=k.impression_id
                  WHERE i.impression_time>=v.started_at AND i.impression_time<v.started_at+INTERVAL '2 minutes'
                  GROUP BY v.id HAVING count(*)=1
                ) initial_exposures
                """);
            if (pv != count("SELECT COALESCE(SUM(pv_count),0) FROM pv_summary_daily")
                || clicks != pv || visits != config.visits() || initial != visits || impressions != visits * 2 || count("SELECT count(*) FROM community_outbox WHERE processed=FALSE") != 0) {
                throw new IllegalStateException("模拟明细与统计结果未对齐");
            }
            var sources = jdbc.query("SELECT source,COUNT(*) FROM community_visit GROUP BY source ORDER BY source",
                rs -> {
                    Map<String, Long> result = new LinkedHashMap<>();
                    SimulationConfig.SOURCES.forEach(key -> result.put(key, 0L));
                    while (rs.next()) result.put(rs.getString(1),rs.getLong(2));
                    return result;
                });
            var activities = jdbc.query("""
                SELECT label_key,COUNT(*) FROM community_visit_step WHERE position>1 GROUP BY label_key ORDER BY label_key
                """, rs -> {
                    Map<String, Long> result = new LinkedHashMap<>();
                    while (rs.next()) result.put(rs.getString(1), rs.getLong(2));
                    return result;
                });
            return new Summary(visits, impressions, initial, clicks, pv,
                count("""
                    SELECT COUNT(*) FROM (
                      SELECT l.visit_id FROM community_visit_event l JOIN community_outbox e ON e.event_key=l.event_key
                      WHERE e.event_type='VIEW' GROUP BY l.visit_id HAVING count(*)>=2
                    ) continued
                    """),
                count("SELECT count(*) FROM comment") + count("SELECT count(*) FROM engagement_log"),
                count("SELECT COALESCE(sum(points),0) FROM points_ledger"), count("SELECT count(*) FROM employee"),
                count("SELECT count(*) FROM content"),
                count("SELECT count(*) FROM simulation_discussion d JOIN comment q ON q.id=d.question_id WHERE q.create_time<=?", cutoff),
                count("""
                    SELECT count(*) FROM simulation_discussion d JOIN comment q ON q.id=d.question_id
                    JOIN comment r ON r.id=d.reply_id WHERE q.create_time<=? AND r.create_time<=q.create_time+INTERVAL '7 days'
                    """, cutoff),
                count(FIRST_REPLIES + """
                    SELECT count(*) FROM first_reply WHERE reply_rank=1 AND create_time<=?
                    """, cutoff),
                count(FIRST_REPLIES + """
                    SELECT count(*) FROM first_reply r WHERE r.reply_rank=1 AND r.create_time<=?
                      AND EXISTS(SELECT 1 FROM community_visit v WHERE v.member_id=r.employee_id
                        AND v.started_at>r.create_time AND v.started_at<=r.create_time+INTERVAL '7 days')
                    """, cutoff),
                count(FIRST_REPLIES + """
                    SELECT count(*) FROM first_reply r JOIN community_visit v ON v.id=r.return_visit_id
                    WHERE r.reply_rank=1 AND r.create_time<=?
                      AND v.started_at>r.create_time AND v.started_at<=r.create_time+INTERVAL '7 days'
                    """, cutoff), sources, activities);
        });
    }

    private void dimensions(ScopeIds ids) {
        var config = ids.config;
        var first = config.from().atStartOfDay();
        int readers = SimulationConfig.readerCount(config.members());
        for (int id = 1; id <= config.members(); id++) {
            String name = (id > readers ? "模拟专家 " : "模拟读者 ") + id;
            String dept = ids.byKey.get(config.channelKeys().get((id - 1) % config.channelKeys().size())).label();
            jdbc.update("INSERT INTO employee(id,name,dept,join_date,community_join_date) VALUES (?,?,?,?,?)",
                id,name,dept,config.from().minusDays(180),config.from().minusDays(id % 20));
            jdbc.update("INSERT INTO account(id,name,type) VALUES (?,?,'PERSONAL')", id,name);
            jdbc.update("INSERT INTO account_member(account_id,employee_id) VALUES (?,?)",id,id);
            jdbc.update("INSERT INTO community_member(subject,employee_id,account_id,role) VALUES (?,?,?,'MEMBER')",
                "synthetic:" + id, id,id);
        }
        for (int id = 1; id <= config.contentCount(); id++) {
            int author = readers + 1 + (id - 1) % (config.members() - readers);
            boolean video = id % 4 == 0;
            String label = ids.byKey.get(ids.channelKey(id)).label();
            String title = label + (video ? " · 模拟技术讲解 " : " · 模拟实践复盘 ") + id;
            jdbc.update("""
                INSERT INTO content(id,type,channel_id,account_id,publish_time,popularity_weight) VALUES (?,?,?,?,?,1)
                """, id, video ? "VIDEO" : "ARTICLE", ids.channel(id), author, first);
            jdbc.update("INSERT INTO content_author(content_id,employee_id) VALUES (?,?)",id,author);
            jdbc.update("""
                INSERT INTO community_story(content_id,title,body,cover_url,media_url,duration_seconds)
                VALUES (?,?,?,?,?,?)
                """, id,title,"用于全模拟运营的本地样例内容，包含问题、实践和讨论。", "/community-media/server.jpg",
                video ? "/community-media/inference.mp4" : null, video ? 12 : null);
            jdbc.update("INSERT INTO content_tag(content_id,tag) VALUES (?,?)", id, label);
            event("sim:post:" + id, author, "POST", id, null, first, null);
        }
    }

    private void writeVisit(ScopeIds ids, SimulationScenarioPlanner.Visit visit, SimulationScenarioPlanner.Discussion question) {
        var time = visit.startsAt();
        var id = visitId(visit.number());
        int steps = 2 + (visit.clicksRelated() ? 1 : 0) + (question == null ? 0 : 1);
        jdbc.update("INSERT INTO community_visit(id,member_id,source,started_at,touched_at,last_step) VALUES (?,?,?,?,?,?)",
            id, visit.member(), visit.source(), time, time.plusMinutes(6), steps);
        String key = "sim:visit:" + visit.number();
        String first = uuid(key + ":entry");
        String second = uuid(key + ":related");
        long channel = ids.channel(visit.content());
        long recommended = ids.byKey.get("recommended").id();
        ViewSource source = switch (visit.source()) {
            case "welink", "app", "public" -> ViewSource.SHARE;
            case "w3search" -> ViewSource.SEARCH;
            default -> ViewSource.OTHER;
        };
        var exposureData = new Data(id, channel, source, first, null, null, null, null, null);
        var viewData = new Data(id, channel, source, first, uuid(key + ":view"), null, null, null, null);
        // Exercise both orders while linking each click to exactly one rendered exposure.
        boolean clickFirst = visit.number() % 2 == 0;
        visitEvent(id, 1, visit, clickFirst ? "VIEW" : "EXPOSURE", visit.content(), null, time,
            clickFirst ? viewData : exposureData);
        visitEvent(id, 2, visit, clickFirst ? "EXPOSURE" : "VIEW", visit.content(), null, time.plusSeconds(1),
            clickFirst ? exposureData : viewData);
        behaviorStep(id, 1, "content", channel, visit.content());
        dwell(id, 3, visit, viewData.view(), time.plusMinutes(1), 60);
        visitEvent(id, 4, visit, "EXPOSURE", visit.related(), null, time.plusMinutes(2),
            new Data(id, recommended, ViewSource.ENTRY, second, null, null, null, null, null));
        int position = 2;
        if (visit.clicksRelated()) {
            String view = uuid(key + ":next-view");
            visitEvent(id, 5, visit, "VIEW", visit.related(), null, time.plusMinutes(3),
                new Data(id, recommended, ViewSource.ENTRY, second, view, null, null, null, null));
            dwell(id, 6, visit, view, time.plusMinutes(4), 45);
            behaviorStep(id, position++, "browse", ids.channel(visit.related()), visit.related());
        }
        if (question != null) {
            long comment = questionId(visit.number());
            comment(comment, visit.content(), visit.member(), null, question.askedAt(), "这项实践如何在其他场景复现？");
            visitEvent(id, 7, visit, "COMMENT", visit.content(), comment, question.askedAt(), null);
            behaviorStep(id, position++, "comment", channel, visit.content());
        }

        String activity = visit.activity();
        Long destination = switch (activity) {
            case "channel" -> recommended;
            case "domain" -> channel;
            case "otherChannel" -> ids.byKey.values().stream().filter(item -> "DOMAIN".equals(item.type()) && item.id() != channel)
                .min(Comparator.comparingInt(ChannelCatalog.Item::sortOrder)).map(ChannelCatalog.Item::id).orElse(null);
            case "detailRecommend" -> ids.channel(visit.related());
            default -> null;
        };
        behaviorStep(id, position, activity, destination, activity.equals("detailRecommend") ? visit.related() : null);
        if (activity.equals("search")) {
            visitEvent(id, 8, visit, "SEARCH", null, null, time.plusMinutes(6),
                new Data(id,null,ViewSource.SEARCH,null,null,null,null,"模拟技术实践",uuid(key + ":search")));
        } else if (activity.equals("interact")) {
            visitEvent(id, 8, visit, "FAVORITE", visit.content(), null, time.plusMinutes(6), null);
        } else {
            visitEvent(id, 8, visit, "NAVIGATION", null, null, time.plusMinutes(6), null);
        }
    }

    private void writeDiscussion(SimulationScenarioPlanner.Discussion discussion) {
        long question = questionId(discussion.visit());
        Long reply = null;
        if (discussion.replyAt() != null) {
            reply = question + 1;
            comment(reply, discussion.content(), discussion.expert(), question, discussion.replyAt(),
                "建议用固定数据集进行前后对照，并在复盘中记录适用边界。");
            event("sim:reply:" + question, discussion.expert(), "COMMENT", discussion.content(), reply, discussion.replyAt(), null);
        }
        jdbc.update("INSERT INTO simulation_discussion(question_id,reply_id,return_visit_id) VALUES (?,?,?)",
            question, reply, discussion.returnVisit() == null ? null : visitId(discussion.returnVisit()));
    }

    private void comment(long id, int content, int author, Long parent, LocalDateTime at, String body) {
        jdbc.update("INSERT INTO comment(id,content_id,employee_id,parent_comment_id,create_time) VALUES (?,?,?,?,?)",
            id,content,author,parent,at);
        jdbc.update("INSERT INTO community_comment_body(comment_id,employee_id,operation_key,body) VALUES (?,?,?,?)",
            id,author,"synthetic-" + id,body);
    }

    private void behaviorStep(String visit, int position, String type, Long channel, Integer content) {
        jdbc.update("""
            INSERT INTO community_visit_step(visit_id,position,label_key) VALUES (?,?,?)
            """, visit,position,type);
        if (channel != null || content != null) jdbc.update("""
            INSERT INTO simulation_step_destination(visit_id,position,channel_id,content_id) VALUES (?,?,?,?)
            """, visit,position,channel,content);
    }

    private void dwell(String id, int seq, SimulationScenarioPlanner.Visit visit, String view, LocalDateTime time, int seconds) {
        visitEvent(id, seq, visit, "DWELL", null, null, time, new Data(id,null,null,null,view,seconds,true,null,null));
    }

    private void visitEvent(String id, int sequence, SimulationScenarioPlanner.Visit visit, String type,
                            Integer content, Long ref, LocalDateTime time, Data data) {
        String key = "sim:" + visit.number() + ":" + sequence;
        event(key,visit.member(),type,content,ref,time,data);
        jdbc.update("INSERT INTO community_visit_event(event_key,visit_id,sequence_no,reported_at) VALUES (?,?,?,?)",
            key,id,sequence,time);
    }

    private void event(String key,int member,String type,Integer content,Long ref,LocalDateTime time,Data payload) {
        try {
            jdbc.update("""
                INSERT INTO community_outbox(event_key,member_id,event_type,content_id,reference_id,occurred_at,payload)
                VALUES (?,?,?,?,?,?,?)
                """, key,member,type,content,ref,time,payload == null ? null : json.writeValueAsString(payload));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize simulation event", e);
        }
    }

    private long count(String sql, Object... args) {
        return Objects.requireNonNull(jdbc.queryForObject(sql,Long.class,args));
    }
    private static String visitId(int number) { return uuid("synthetic-visit:" + number); }
    private static long questionId(int visit) { return visit * 2L; }
    private static String uuid(String key) { return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString(); }
}
