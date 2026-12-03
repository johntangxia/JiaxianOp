package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityIdentityStore;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import com.jiaxian.analytics.domain.ContentType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class CommunityCoreIT {
    @Autowired CommunityIdentityStore identities;
    @Autowired CommunityContentService content;
    @Autowired CommunityFeedQuery feed;
    @Autowired CommunityInteractionService interactions;
    @Autowired CommunityDiscoveryService discovery;
    @Autowired JdbcTemplate jdbc;

    @Test void privateDraftPublishingFollowAndSearch() {
        var author = member("案例作者");
        var reader = member("案例读者");
        var title = "无线重连_端侧复盘";
        var draft = content.create(author, input("wireless", title));
        assertThatThrownBy(() -> content.draft(reader, draft.id()))
            .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
        assertThat(feed.search(title, null).items()).isEmpty();
        assertThatThrownBy(() -> content.create(author, input("recommended", title))).hasMessageContaining("领域频道");
        long published = content.publish(author, draft.id()).id();
        assertThat(content.publish(author, draft.id()).id()).isEqualTo(published);
        assertThat(feed.search(title, null).items()).extracting(CommunityFeedQuery.Post::id).containsExactly(published);
        assertThat(feed.feed(reader, "following", null).items()).isEmpty();
        interactions.follow(reader, author.accountId(), true);
        assertThat(feed.feed(reader, "following", null).items()).extracting(CommunityFeedQuery.Post::id).containsExactly(published);
        interactions.follow(reader, author.accountId(), false);
        assertThat(feed.feed(reader, "following", null).items()).isEmpty();
    }

    @Test void commentsAndReactionsDoNotDuplicateAndFeedHotRanking() {
        var author = member("首发作者");
        var reader = member("讨论读者");
        long first = content.publish(author, content.create(author, input("compute", "首篇文章")).id()).id();
        long second = content.publish(author, content.create(author, input("compute", "后续文章")).id()).id();
        var input = new CommunityInteractionService.CommentInput("值得做交叉实验", null, UUID.randomUUID().toString());
        var initial = interactions.comment(reader, first, input, null);
        assertThat(interactions.comment(reader, first, input, null).id()).isEqualTo(initial.id());
        assertThat(interactions.list(first)).hasSize(1);
        assertThatThrownBy(() -> interactions.comment(reader, second,
            new CommunityInteractionService.CommentInput("回复", initial.id(), UUID.randomUUID().toString()), null))
            .hasMessageContaining("只能回复本内容");
        interactions.react(reader, first, CommunityInteractionService.ReactionKind.LIKE, true, null);
        assertThat(interactions.react(reader, first, CommunityInteractionService.ReactionKind.LIKE, true, null).likes()).isEqualTo(1);
        assertThat(interactions.react(reader, first, CommunityInteractionService.ReactionKind.LIKE, false, null).likes()).isZero();
        interactions.react(reader, first, CommunityInteractionService.ReactionKind.FAVORITE, true, null);
        assertThat(feed.personal(reader, "saved", null).items()).extracting(CommunityFeedQuery.Post::id).containsExactly(first);
        assertThat(discovery.trending().stream().filter(item -> item.id() == first).findFirst().orElseThrow().participants()).isEqualTo(1);
        assertThat(discovery.trending(CommunityTime.now().plusHours(25))).noneMatch(item -> item.id() == first);
    }

    @Test void liveReservationIsRepeatableAndReplayWaitsForEnd() {
        var reader = member("预约读者");
        var key = UUID.randomUUID().toString();
        long clip = content.publish(reader, content.create(reader, new CommunityContentService.DraftInput("compute",
            ContentType.VIDEO, "回放", "样例", "", "/community-media/inference.mp4", 12, "")).id()).id();
        var now = CommunityTime.now();
        jdbc.update("INSERT INTO community_live(title,host,starts_at,ends_at,replay_content_id,stable_key) VALUES (?,?,?,?,?,?)",
            "未来场次", "架构组", now.plusHours(1), now.plusHours(2), clip, key);
        long id = jdbc.queryForObject("SELECT id FROM community_live WHERE stable_key=?", Long.class, key);
        assertThat(discovery.reserve(reader, id, true)).isTrue();
        assertThat(discovery.reserve(reader, id, true)).isTrue();
        var row = discovery.live(reader).stream().filter(live -> live.id() == id).findFirst().orElseThrow();
        assertThat(row.reserved()).isTrue();
        assertThat(row.replayContentId()).isNull();
        assertThat(discovery.reserve(reader, id, false)).isFalse();
        jdbc.update("UPDATE community_live SET starts_at=?,ends_at=? WHERE id=?", now.minusHours(2), now.minusHours(1), id);
        assertThat(discovery.live(reader).stream().filter(live -> live.id() == id).findFirst().orElseThrow().replayContentId())
            .isEqualTo(clip);
    }

    @Test void paginatesTiedPublicationTimesWithoutDuplicates() {
        var writer = member("同时间发帖样本");
        var timestamp = CommunityTime.now().minusSeconds(1);
        var expected = new java.util.ArrayList<Long>();
        for (int i = 0; i < 21; i++) {
            long id = content.publish(writer, content.create(writer, input("overseas", "分页文章 " + i)).id()).id();
            expected.add(0, id);
            jdbc.update("UPDATE content SET publish_time=? WHERE id=?", timestamp, id);
        }
        var first = feed.personal(writer, "posts", null);
        var next = feed.personal(writer, "posts", first.nextCursor());
        assertThat(first.items()).extracting(CommunityFeedQuery.Post::id).containsExactlyElementsOf(expected.subList(0,20));
        assertThat(next.items()).extracting(CommunityFeedQuery.Post::id).containsExactly(expected.get(20));
        assertThat(next.nextCursor()).isNull();
    }

    private Member member(String name) {
        long id = identities.create("test:" + UUID.randomUUID(), name);
        long account = jdbc.queryForObject("SELECT account_id FROM community_member WHERE employee_id=?", Long.class, id);
        return new Member(id, name, account, "MEMBER", false);
    }

    private static CommunityContentService.DraftInput input(String channel, String title) {
        return new CommunityContentService.DraftInput(channel, ContentType.ARTICLE, title, "复盘正文",
            "", "", null, "试验");
    }
}
