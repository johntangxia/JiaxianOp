package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityIdentityStore;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import com.jiaxian.analytics.domain.ContentType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CommunityTrendingIT {
    @Autowired JdbcTemplate jdbc;
    @Autowired CommunityIdentityStore identities;
    @Autowired CommunityContentService content;
    @Autowired CommunityInteractionService interactions;
    @Autowired CommunityDiscoveryService discovery;
    @Autowired CommunityFeedQuery feed;

    @Test void ranksEachContentTypeWithDistinctPeopleAndAStableTimeWindow() {
        var writer = member();
        var reader = member();
        long article = post(writer, ContentType.ARTICLE);
        long video = post(writer, ContentType.VIDEO);
        var comment = new CommunityInteractionService.CommentInput("记录复现方式", null, UUID.randomUUID().toString());
        interactions.comment(reader, article, comment, null);
        interactions.react(reader, article, CommunityInteractionService.ReactionKind.LIKE, true, null);
        interactions.react(reader, video, CommunityInteractionService.ReactionKind.FAVORITE, true, null);
        var now = CommunityTime.now().withNano(0);
        jdbc.update("UPDATE content SET publish_time=? WHERE id IN (?,?)", now.minusHours(2), article, video);
        jdbc.update("UPDATE community_reaction SET changed_at=? WHERE content_id=?", now.minusHours(24), article);
        jdbc.update("UPDATE community_reaction SET changed_at=? WHERE content_id=?", now, video);
        jdbc.update("UPDATE comment SET create_time=? WHERE content_id=?", now.minusMinutes(1), article);

        var board = discovery.board("all", false, now);
        assertThat(board.source()).isEqualTo("RECENT");
        assertThat(board.from()).isEqualTo(now.minusHours(24));
        assertThat(board.pinned()).isNull();
        assertThat(board.items()).extracting(CommunityDiscoveryService.Ranked::id).containsExactly(video, article);
        assertThat(board.items()).allMatch(row -> row.participants() == 1);
        assertThat(discovery.board("video", false, now).items()).extracting(CommunityDiscoveryService.Ranked::id)
            .containsExactly(video);
        assertThat(discovery.board("discussion", false, now).items()).extracting(CommunityDiscoveryService.Ranked::id)
            .containsExactly(article);
        jdbc.update("UPDATE comment SET create_time=? WHERE content_id=?", now.minusHours(24), article);
        assertThat(discovery.board("all", false, now).items()).extracting(CommunityDiscoveryService.Ranked::id)
            .containsExactly(video);
        assertThat(discovery.board("all", false, now.plusHours(25)).items()).isEmpty();
        assertThatThrownBy(() -> discovery.board("unknown", false, now)).hasMessageContaining("400");
    }

    @Test void demoFallbackUsesOneFixedSampleWithoutInflatingRecentActivity() {
        new CommunityDemoSeed(jdbc, identities, content, interactions).run(null);
        var later = CommunityTime.now().plusDays(5);
        var all = discovery.board("all", true, later);
        assertThat(all.source()).isEqualTo("DEMO_SAMPLE");
        assertThat(all.asOf()).isBefore(later);
        assertThat(all.from()).isEqualTo(all.asOf().minusHours(24));
        assertThat(all.pinned()).isNotNull();
        assertThat(all.items().stream().map(CommunityDiscoveryService.Ranked::channelLabel).distinct().count())
            .isGreaterThanOrEqualTo(10);
        assertThat(all.items()).anyMatch(row -> row.publishedAt().isAfter(all.from()))
            .anyMatch(row -> !row.publishedAt().isAfter(all.from()));
        for (String kind : java.util.List.of("all", "discussion", "video")) {
            var board = discovery.board(kind, true, later);
            assertThat(board.asOf()).isEqualTo(all.asOf());
            assertThat(board.items()).hasSize(20).allMatch(row -> row.id() != board.pinned().id());
            assertThat(board.items().stream().map(CommunityDiscoveryService.Ranked::id)).doesNotHaveDuplicates();
            if (!kind.equals("all")) {
                assertThat(board.items()).allMatch(row -> feed.detail(row.id()).type().equals(
                    kind.equals("video") ? "VIDEO" : "ARTICLE"));
            }
        }
        assertThat(discovery.board("all", false, later).items()).isEmpty();
        assertThat(discovery.trending(later)).isEmpty();

        var viewer = member();
        for (String kind : java.util.List.of("discussion", "video")) {
            for (var row : discovery.board(kind, true, later).items()) {
                interactions.react(viewer, row.id(), CommunityInteractionService.ReactionKind.LIKE, true, null);
            }
        }
        assertThat(discovery.board("all", true, CommunityTime.now()).source()).isEqualTo("RECENT");
    }

    private long post(Member writer, ContentType type) {
        return content.publish(writer, content.create(writer, new CommunityContentService.DraftInput("compute", type, "技术讨论",
            "正文章节", null, type == ContentType.VIDEO ? "/community-media/inference.mp4" : null, null, "")).id()).id();
    }

    private Member member() {
        long id = identities.create("test:" + UUID.randomUUID(), "模拟成员");
        var account = jdbc.queryForObject("SELECT account_id FROM community_member WHERE employee_id=?", Long.class, id);
        return new Member(id, "模拟成员", account, "MEMBER", false);
    }
}
