package com.jiaxian.analytics.community;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jiaxian.analytics.community.events.*;
import com.jiaxian.analytics.community.security.CommunityIdentityStore;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import com.jiaxian.analytics.domain.ContentType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class CommunityTelemetryIT {
    @Autowired CommunityIdentityStore identities;
    @Autowired CommunityContentService content;
    @Autowired CommunityInteractionService interactions;
    @Autowired CommunityTelemetry telemetry;
    @Autowired CommunityProjector projector;
    @Autowired CommunityVisitFlow flow;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired ObjectMapper json;

    @Test void preservesArrivalOrderAndCountsIndependentVisitsWithImmutableSources() {
        Member reader = member();
        Member stranger = member();
        long id = post(reader);
        String one = telemetry.open(reader, null, key(), "welink");
        assertThat(telemetry.open(reader, one, key(), "w3")).isEqualTo(one);
        var view = event(one, "VIEW", id, null, null, null);
        var next = event(one, "VIEW", id, null, null, "browse");
        telemetry.record(reader, view);
        telemetry.record(reader, next);
        telemetry.record(reader, view);
        interactions.comment(reader, id, new CommunityInteractionService.CommentInput("复盘评论", null, key()), one);
        assertThat(jdbc.queryForList("SELECT sequence_no FROM community_visit_event WHERE visit_id=? ORDER BY sequence_no", Integer.class, one))
            .containsExactly(1, 2, 3);
        assertThatThrownBy(() -> telemetry.record(stranger, event(one, "NAVIGATION", null, null, null, "personal")))
            .hasMessageContaining("409");
        jdbc.update("UPDATE community_visit SET touched_at=? WHERE id=?", CommunityTime.now().minusMinutes(30), one);
        String two = telemetry.open(reader, one, key(), "w3");
        assertThat(two).isNotEqualTo(one);
        var today = CommunityTime.now().toLocalDate();
        assertThat(flow.read(today, today, null).visits()).contains(
            new CommunityVisitFlow.Path(List.of("welink", "content", "browse", "comment"), 1, true));
        var subset = flow.read(today, today, "welink,content");
        assertThat(subset.visits()).contains(new CommunityVisitFlow.Path(List.of("welink", "content", "browse", "comment", "end"), 1));
        assertThat(flow.read(today, today, "w3").visits())
            .contains(new CommunityVisitFlow.Path(List.of("w3"), 1));
    }

    @Test void joinsClickAndExposureInEitherOrderAndProjectsEachEventOnce() {
        Member author = member();
        Member reader = member();
        long id = post(author);
        String visit = telemetry.open(reader, null, key(), "direct");
        for (boolean clickFirst : List.of(false, true)) {
            String exposure = key();
            String entry = clickFirst ? "trending" : "recommended";
            var impression = event(visit, "EXPOSURE", id, entry, exposure, null);
            var view = event(visit, "VIEW", id, entry, exposure, null);
            for (var operation : clickFirst ? List.of(view, impression) : List.of(impression, view)) {
                telemetry.record(reader, operation);
                telemetry.record(reader, operation);
            }
        }
        interactions.react(reader, id, CommunityInteractionService.ReactionKind.LIKE, true, visit);
        interactions.react(reader, id, CommunityInteractionService.ReactionKind.LIKE, true, visit);
        projectPending(reader);
        projectPending(reader);
        assertCount("SELECT COUNT(*) FROM impression WHERE content_id=? AND clicked=TRUE", id, 2);
        assertCount("SELECT COUNT(*) FROM impression WHERE content_id=?", id, 2);
        assertThat(jdbc.queryForList("""
            SELECT ch.name FROM impression i JOIN channel ch ON ch.id=i.entry_channel_id WHERE i.content_id=? AND i.clicked=TRUE
            """, String.class, id)).containsExactlyInAnyOrder("推荐", "热点");
        assertCount("SELECT COUNT(*) FROM pv_log WHERE content_id=?", id, 2);
        assertCount("SELECT SUM(pv_count) FROM pv_summary_daily WHERE content_id=?", id, 2);
        assertCount("SELECT COUNT(*) FROM engagement_log WHERE content_id=? AND action_type='LIKE'", id, 1);
        assertCount("SELECT COUNT(*) FROM points_ledger WHERE ref_id=? AND action_type='LIKE'", id, 1);
    }

    @Test void aClickAfterExpiryUpdatesTheSameImpression() {
        Member author = member();
        Member reader = member();
        long id = post(author);
        String first = telemetry.open(reader, null, key(), "direct");
        String exposure = key();
        telemetry.record(reader, event(first, "EXPOSURE", id, "recommended", exposure, null));
        projectPending(reader);
        jdbc.update("UPDATE community_visit SET touched_at=? WHERE id=?", CommunityTime.now().minusMinutes(30), first);
        String next = telemetry.open(reader, first, key(), "direct");
        telemetry.record(reader, event(next, "VIEW", id, "recommended", exposure, null));
        projectPending(reader);
        assertCount("SELECT COUNT(*) FROM impression WHERE content_id=?", id, 1);
        assertCount("SELECT COUNT(*) FROM impression WHERE content_id=? AND clicked=TRUE", id, 1);
    }

    private record Pending(long member, long account, long content, long event, String payload) {}

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failedProjectionRollsBackAndCanBeRetried() throws Exception {
        var tx = new TransactionTemplate(transactionManager);
        Pending fixture = tx.execute(status -> {
            Member author = member();
            long id = post(author);
            projectPending(author);
            String visit = telemetry.open(author, null, key(), "direct");
            telemetry.record(author, event(visit, "VIEW", id, null, null, null));
            return jdbc.queryForObject("""
                SELECT id,payload FROM community_outbox WHERE member_id=? AND event_type='VIEW'
                """, (rs, n) -> new Pending(author.memberId(), author.accountId(), id, rs.getLong(1), rs.getString(2)), author.memberId());
        });
        try {
            // Force a database constraint failure after the view and points have been inserted.
            var broken = (ObjectNode) json.readTree(fixture.payload);
            broken.putNull("view");
            jdbc.update("UPDATE community_outbox SET payload=? WHERE id=?", json.writeValueAsString(broken), fixture.event);
            assertThatThrownBy(() -> projector.project(fixture.event)).isInstanceOf(RuntimeException.class);
            assertCount("SELECT COUNT(*) FROM pv_log WHERE content_id=?", fixture.content, 0);
            assertCount("SELECT COUNT(*) FROM points_ledger WHERE ref_id=? AND action_type='VIEW'", fixture.content, 0);
            assertThat(jdbc.queryForObject("SELECT processed FROM community_outbox WHERE id=?", Boolean.class, fixture.event)).isFalse();

            jdbc.update("UPDATE community_outbox SET payload=? WHERE id=?", fixture.payload, fixture.event);
            projector.project(fixture.event);
            projector.project(fixture.event);
            assertCount("SELECT COUNT(*) FROM pv_log WHERE content_id=?", fixture.content, 1);
            assertCount("SELECT SUM(pv_count) FROM pv_summary_daily WHERE content_id=?", fixture.content, 1);
            assertCount("SELECT COUNT(*) FROM points_ledger WHERE ref_id=? AND action_type='VIEW'", fixture.content, 1);
        } finally {
            tx.executeWithoutResult(status -> {
                jdbc.update("DELETE FROM points_ledger WHERE employee_id=?", fixture.member);
                jdbc.update("DELETE FROM active_action_log WHERE employee_id=?", fixture.member);
                jdbc.update("DELETE FROM pv_log WHERE viewer_employee_id=?", fixture.member);
                jdbc.update("DELETE FROM content_tag WHERE content_id=?", fixture.content);
                jdbc.update("DELETE FROM content_author WHERE content_id=?", fixture.content);
                jdbc.update("DELETE FROM content WHERE id=?", fixture.content);
                jdbc.update("DELETE FROM account_member WHERE employee_id=?", fixture.member);
                jdbc.update("DELETE FROM employee WHERE id=?", fixture.member);
                jdbc.update("DELETE FROM account WHERE id=?", fixture.account);
            });
        }
    }

    private void projectPending(Member member) {
        jdbc.queryForList("SELECT id FROM community_outbox WHERE member_id=? ORDER BY id", Long.class, member.memberId())
            .forEach(projector::project);
    }

    private void assertCount(String sql, long id, long count) {
        assertThat(jdbc.queryForObject(sql, Long.class, id)).isEqualTo(count);
    }

    private Member member() {
        long id = identities.create("test:" + key(), "会话样本");
        long account = jdbc.queryForObject("SELECT account_id FROM community_member WHERE employee_id=?", Long.class, id);
        return new Member(id, "会话样本", account, "MEMBER", false);
    }

    private long post(Member member) {
        return content.publish(member, content.create(member, new CommunityContentService.DraftInput("ai-learning",
            ContentType.ARTICLE, "事件对账", "内容详情", "", "", null, "")).id()).id();
    }

    private static String key() { return UUID.randomUUID().toString(); }

    private static CommunityTelemetry.Event event(String visit, String type, Long content, String channel, String exposure, String step) {
        return new CommunityTelemetry.Event(key(), visit, type, content, channel, exposure, step, null, null, null, null, null, null);
    }
}
