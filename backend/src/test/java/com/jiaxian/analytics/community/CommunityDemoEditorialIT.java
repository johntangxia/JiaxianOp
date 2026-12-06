package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityIdentityStore;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CommunityDemoEditorialIT {
    @Autowired JdbcTemplate jdbc;
    @Autowired CommunityIdentityStore identities;
    @Autowired CommunityContentService content;
    @Autowired CommunityInteractionService interactions;
    @Autowired CommunityFeedQuery feed;
    @Autowired CommunityDiscoveryService discovery;
    @Autowired ChannelCatalog channels;

    @Test void upgradesAlreadySeededDemoAndKeepsLegacyRowsOnRepeat() {
        var seed = new CommunityDemoSeed(jdbc, identities, content, interactions);
        jdbc.update("INSERT INTO community_seed(seed_key,complete) VALUES ('edition-1',TRUE)");
        var legacy = member("existing", false);
        long id = content.publish(legacy, content.create(legacy,
            new CommunityContentService.DraftInput("wireless", com.jiaxian.analytics.domain.ContentType.ARTICLE,
                "既有样例", "安装前已发布的正文", "/community-media/chip.jpg", null, null, "")).id()).id();
        identities.createDemo("demo:old-demo", "启动期间加入的演示成员");
        var existingDemo = demo("old-demo");
        assertThat(feed.feed(existingDemo, "following", null).items()).isEmpty();
        seed.run(null);

        assertThat(feed.feed(existingDemo, "following", null).items()).hasSize(20);
        identities.createDemo("demo:new-demo", "新演示成员");
        var fresh = demo("new-demo");
        var following = feed.feed(fresh, "following", null);
        assertThat(following.items()).hasSize(20);
        interactions.follow(fresh, following.items().get(0).accountId(), false);

        var first = feed.feed(legacy, "recommended", null).items().get(0);
        assertThat(first.imageUrls()).containsExactly("/community-media/server.jpg", "/community-media/chip.jpg",
            "/community-media/inference-detail.jpg");
        assertThat(feed.detail(id).imageUrls()).containsExactly("/community-media/chip.jpg");
        Integer stories = jdbc.queryForObject("SELECT COUNT(*) FROM community_story", Integer.class);
        assertThat(stories).isGreaterThanOrEqualTo(461);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM community_seed WHERE seed_key='edition-2' AND complete", Integer.class))
            .isEqualTo(1);
        for (var channel : channels.list().stream().filter(item -> item.type().equals("DOMAIN")).toList()) {
            var page = feed.feed(legacy, channel.key(), null);
            assertThat(page.items()).hasSize(20).allMatch(row -> row.channelKey().equals(channel.key()));
            assertThat(page.items().stream().map(CommunityFeedQuery.Post::id)).doesNotHaveDuplicates();
            assertThat(page.items()).anyMatch(row -> row.type().equals("ARTICLE")).anyMatch(row -> row.type().equals("VIDEO"));
            if (page.nextCursor() != null) {
                assertThat(feed.feed(legacy, channel.key(), page.nextCursor()).items().stream().map(CommunityFeedQuery.Post::id))
                    .doesNotContainAnyElementsOf(page.items().stream().map(CommunityFeedQuery.Post::id).toList());
            }
        }
        assertThat(feed.detail(id).title()).isEqualTo("既有样例");
        assertThat(feed.feed(legacy, "video", null).items()).hasSize(20);
        assertThat(discovery.live(legacy)).hasSizeGreaterThanOrEqualTo(20).anyMatch(row -> row.replayContentId() != null)
            .anyMatch(row -> row.state().equals("UPCOMING"));
        seed.run(null);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM community_story", Integer.class)).isEqualTo(stories);
        assertThat(feed.feed(fresh, "following", null).items()).isEmpty();
    }

    private Member demo(String suffix) {
        return jdbc.queryForObject("SELECT employee_id,account_id FROM community_member WHERE subject=?",
            (rs, n) -> new Member(rs.getLong(1), suffix, rs.getLong(2), "MEMBER", true), "demo:" + suffix);
    }

    private Member member(String key, boolean demo) {
        long id = identities.create((demo ? "demo:" : "test:") + key, "模拟成员");
        var account = jdbc.queryForObject("SELECT account_id FROM community_member WHERE employee_id=?", Long.class, id);
        return new Member(id, "模拟成员", account, "MEMBER", demo);
    }
}
