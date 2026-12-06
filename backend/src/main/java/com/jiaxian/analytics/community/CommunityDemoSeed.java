package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.security.CommunityIdentityStore;
import com.jiaxian.analytics.community.security.CommunityViewer.Member;
import com.jiaxian.analytics.domain.ContentType;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name="community.mode", havingValue="demo")
public class CommunityDemoSeed implements ApplicationRunner {
    private static final String SERVER = "/community-media/server.jpg", CHIP = "/community-media/chip.jpg";
    private static final String SAMPLE_CLIP = "/community-media/inference.mp4";
    static final String EDITORIAL = "edition-2";
    private record SampleStory(CommunityDemoCorpus.Story story, long id) {}

    private final JdbcTemplate jdbc;
    private final CommunityIdentityStore identities;
    private final CommunityContentService content;
    private final CommunityInteractionService interactions;

    public CommunityDemoSeed(JdbcTemplate jdbc, CommunityIdentityStore identities, CommunityContentService content,
                            CommunityInteractionService interactions) {
        this.jdbc = jdbc;
        this.identities = identities;
        this.content = content;
        this.interactions = interactions;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (claim("edition-1")) {
            seedLegacySamples();
            complete("edition-1");
        }
        if (claim(EDITORIAL)) {
            seedEditorialSamples();
            complete(EDITORIAL);
        }
    }

    private boolean claim(String key) {
        jdbc.update("""
            INSERT INTO community_seed(seed_key) VALUES (?) ON DUPLICATE KEY UPDATE complete=complete
            """, key);
        return Boolean.FALSE.equals(jdbc.queryForObject(
            "SELECT complete FROM community_seed WHERE seed_key=? FOR UPDATE", Boolean.class, key));
    }

    private void complete(String key) {
        jdbc.update("UPDATE community_seed SET complete=TRUE WHERE seed_key=?", key);
    }

    private void seedLegacySamples() {
        Member inference = author("inference", "周彦博 · Agent工程");
        Member radio = author("radio", "赵景行 · 5G-A射频");
        Member classroom = author("classroom", "昇腾超节点架构堂");
        Member quality = author("quality", "沈知行 · MTBF可靠性");
        Member cloud = author("cloud", "许嘉宁 · GaussDB");

        long feature = add(inference, "ai-learning", "大模型推理首字时延翻倍，跨层先查哪三件事？",
            "同一 MoE 模型在压测里很稳定，上线后的 P99 却突然翻倍。这次复盘先把排队、Prefill 与 Decode 拆开，拉通计算、存储与数通信号。\n\n"
            + "先固定请求长度和并发，确认慢请求是否集中在 KV-Cache 换入阶段；再拆出首字延迟与逐 token 延迟；最后只改一个变量用前后分布复核。",
            "/community-media/ch_ai-learning.jpg", null, 100);
        long roaming = add(radio, "wireless", "5G-A 厘米波高密场景上行抖动排查复盘",
            "围绕 AI Phone 多模态实时回传场景，从无线空口质量、波束切换时间线和云核心网会话日志三个维度对齐排查，精准定位上行速率抖动根因。",
            "/community-media/ch_wireless.jpg", null, 30);
        long clip = add(classroom, "compute", "昇腾超节点吞吐与尾延迟的工程权衡",
            "配套拆解短片。结合灵衢 2.0 互联协议与 UMDK 通信加速，演示批处理规模对吞吐与 P99 延迟的拐点影响。",
            "/community-media/ch_compute.jpg", "/community-media/vid_aidc_compute.mp4", 20);
        long release = add(quality, "quality", "以质取胜：跨产业大方案上线前的质量复盘清单",
            "把实验室源头设计与现网监控指标绑定，记录采样条件、观察窗口和异常秒级回滚动作。", null, null, 10);
        add(cloud, "cloud", "CloudMatrix 万卡智算集群全链路观测实战",
            "示例拆解短片。演示如何按作业上下文对齐算力、存储与星河 AI 网络时间线，分钟级定位慢节点。",
            "/community-media/ch_cloud.jpg", "/community-media/vid_ai_cloud_storage.mp4", 5);
        reply(classroom, feature, "把 KV-Cache 换入和 Prefill 分开统计很关键，长上下文场景下两者的走势完全不同。", "demo-comment-1");
        reply(quality, feature, "建议补一组 32K/128K 不同上下文长度的分布，对「数据存储」评估分层命中率很有帮助。", "demo-comment-2");
        reply(cloud, feature, "我们已在 CloudMatrix 现网同步开启慢节点隔离，下周分享对比数据。", "demo-comment-3");
        reply(classroom, roaming, "把 5G-A 空口日志和云核心网会话时间戳对齐后，问题复现效率提升一倍。", "demo-comment-4");
        reply(inference, roaming, "建议把端侧 AI Phone 型号与天线模式一并纳入复盘维度。", "demo-comment-5");
        reply(radio, release, "记录现网采样背景与边界条件，能大幅减少跨产业复盘争议。", "demo-comment-6");

        var next = CommunityTime.now().toLocalDate().plusDays(2).atTime(19,30);
        jdbc.update("INSERT INTO community_live(title,host,starts_at,ends_at,stable_key) VALUES (?,?,?,?,?)",
            "AI DC × AI 智能体网络：跨产业系统级协同架构圆桌", "鲲鹏与昇腾架构堂", next, next.plusHours(1), "performance-qa");
        jdbc.update("INSERT INTO community_live(title,host,starts_at,ends_at,replay_content_id,stable_key) VALUES (?,?,?,?,?,?)",
            "昇腾超节点与灵衢 2.0 互联实战回放", "鲲鹏与昇腾架构堂", next.minusDays(5), next.minusDays(5).plusHours(1), clip, "inference-replay");
    }

    private void seedEditorialSamples() {
        var authors = new HashMap<String, Member>();
        LocalDateTime now = CommunityTime.now();
        var published = new ArrayList<SampleStory>();
        int screenings = 0;
        int storyIndex = 0;
        for (var story : CommunityDemoCorpus.stories()) {
            Member author = authors.computeIfAbsent(story.author(),
                name -> author("editorial-v2:" + story.channel() + ":" + Integer.toHexString(name.hashCode()), name));
            long id = add(author, story.channel(), story.title(), story.body(),
                story.images().isEmpty() ? null : story.images().get(0),
                story.video() ? story.videoUrl() : null, story.featuredOrder());
            var publishedAt = editorialPublishTime(story, now, storyIndex++);
            jdbc.update("UPDATE content SET publish_time=? WHERE id=?", publishedAt, id);
            jdbc.update("UPDATE community_outbox SET occurred_at=? WHERE content_id=? AND event_type='POST'", publishedAt, id);
            published.add(new SampleStory(story, id));
            for (int i = 0; i < story.images().size(); i++) {
                jdbc.update("INSERT INTO community_story_image(content_id,position,image_url) VALUES (?,?,?)",
                    id, i, story.images().get(i));
            }
            if (story.video() && screenings < 20) {
                var start = now.minusDays(++screenings);
                jdbc.update("""
                    INSERT INTO community_live(title,host,starts_at,ends_at,replay_content_id,stable_key)
                    VALUES (?,?,?,?,?,?)
                    """, story.title() + " · 回放", story.author(), start, start.plusHours(1),
                    id, "editorial-v2-replay-" + screenings);
            }
        }
        var next = now.toLocalDate().plusDays(1).atTime(15, 0);
        jdbc.update("""
            INSERT INTO community_live(title,host,starts_at,ends_at,stable_key) VALUES (?,?,?,?,?)
            """, "华为五大产业跨界直播：AI DC、智能体网络与鸿蒙生态实战答疑", "诺亚方舟·大模型前沿", next, next.plusHours(1), "editorial-v2-preview");
        seedHotSample(published);
        identities.initializeExistingDemoFollows();
    }

    private static LocalDateTime editorialPublishTime(CommunityDemoCorpus.Story story, LocalDateTime now, int index) {
        if (story.featuredOrder() > 0) return now.minusHours(505 - story.featuredOrder());
        if (index % 8 == 0) return now.minusHours(6).minusMinutes(index % 175);
        return now.minusDays(1 + index % 12).minusMinutes(index % 175);
    }

    private void seedHotSample(List<SampleStory> published) {
        SampleStory pinned = published.stream().filter(item -> item.story().key().equals(CommunityDemoCorpus.PIN_KEY))
            .findFirst().orElseThrow();
        jdbc.update("INSERT INTO community_demo_hot_snapshot(sample_key,as_of,pinned_id) VALUES (?,?,?)",
            EDITORIAL, CommunityTime.now(), pinned.id());
        for (boolean video : new boolean[]{false, true}) {
            var selection = hotSampleStories(published, pinned.id(), video);
            for (int i = 0; i < selection.size(); i++) {
                SampleStory item = selection.get(i);
                int people = simulateParticipants(item.story(), i);
                jdbc.update("INSERT INTO community_demo_hot_story(sample_key,content_id,participants) VALUES (?,?,?)",
                    EDITORIAL, item.id(), people);
            }
        }
    }

    private static List<SampleStory> hotSampleStories(List<SampleStory> published, long pinnedId, boolean video) {
        var candidates = published.stream().filter(item -> item.id() != pinnedId && item.story().video() == video).toList();
        var selection = candidates.stream().filter(item -> item.story().featuredOrder() > 0)
            .sorted(Comparator.comparingInt((SampleStory item) -> item.story().featuredOrder()).reversed())
            .collect(Collectors.toCollection(ArrayList::new));
        var byChannel = candidates.stream().filter(item -> item.story().featuredOrder() == 0)
            .collect(Collectors.groupingBy(item -> item.story().channel(), LinkedHashMap::new, Collectors.toList()));
        var channels = new ArrayList<>(byChannel.values());
        if (video) Collections.reverse(channels);
        int depth = channels.stream().mapToInt(List::size).max().orElse(0);
        for (int round = 0; round < depth && selection.size() < 30; round++) {
            for (var items : channels) {
                if (items.size() > round) selection.add(items.get(round));
                if (selection.size() == 30) break;
            }
        }
        return selection;
    }

    private static int simulateParticipants(CommunityDemoCorpus.Story story, int position) {
        var random = new Random(story.key().hashCode());
        double likelihood = story.featuredOrder() > 0 ? 0.43 + (story.featuredOrder() - 501) * 0.08
            : (story.video() ? 0.35 : 0.37) - position * 0.006;
        int people = 0;
        for (int i = 0; i < 540; i++) {
            boolean reacted = random.nextDouble() < likelihood;
            boolean commented = random.nextDouble() < likelihood / 6;
            if (reacted || commented) people++;
        }
        return people;
    }

    private Member author(String key, String name) {
        long id = identities.create("seed:" + key, name);
        long account = jdbc.queryForObject("SELECT account_id FROM community_member WHERE employee_id=?", Long.class, id);
        return new Member(id, name, account, "MEMBER", true);
    }

    private long add(Member author, String channel, String title, String body, String cover, String video, int rank) {
        var draft = content.create(author, new CommunityContentService.DraftInput(channel,
            video == null ? ContentType.ARTICLE : ContentType.VIDEO, title, body, cover, video, video == null ? null : 12, "技术分享"));
        long id = content.publish(author, draft.id()).id();
        jdbc.update("UPDATE community_story SET featured_order=? WHERE content_id=?", rank, id);
        return id;
    }

    private void reply(Member author, long contentId, String body, String key) {
        interactions.comment(author, contentId, new CommunityInteractionService.CommentInput(body, null, key), null);
    }
}
