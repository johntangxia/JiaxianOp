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

@Component
@ConditionalOnProperty(name="community.mode", havingValue="demo")
public class CommunityDemoSeed implements ApplicationRunner {
    private static final String SERVER = "/community-media/server.jpg", CHIP = "/community-media/chip.jpg";
    private static final String SAMPLE_CLIP = "/community-media/inference.mp4";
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
        jdbc.update("""
            INSERT INTO community_seed(seed_key) VALUES ('edition-1') ON DUPLICATE KEY UPDATE complete=complete
            """);
        boolean done = jdbc.queryForObject("SELECT complete FROM community_seed WHERE seed_key='edition-1' FOR UPDATE", Boolean.class);
        if (done) return;

        Member inference = author("inference", "推理实践组");
        Member radio = author("radio", "无线案例小组");
        Member classroom = author("classroom", "架构小课堂");
        Member quality = author("quality", "质量共创组");
        Member cloud = author("cloud", "云上实践组");

        long feature = add(inference, "ai-learning", "推理延迟突然翻倍，先查哪三件事？",
            "同一模型在压测里很稳定，上线后的 P99 却突然翻倍。这次复盘先把排队、预填充和生成拆开，约定哪些信号足以支持下一轮实验。\n\n"
            + "先固定请求长度和并发，确认慢请求是否集中在等待阶段。再从同一批请求中拆出首字延迟和逐 token 延迟。最后只改一个变量，用前后分布复核，避免把流量结构变化误判成性能回归。",
            SERVER, null, 100);
        long roaming = add(radio, "wireless", "一次办公网漫游抖动的排查复盘",
            "复盘从业务感知、切换时间线和设备日志三个角度展开。先把用户感受到的卡顿时间与网络切换记录对齐，再区分终端差异和网络侧现象。",
            null, null, 30);
        long clip = add(classroom, "compute", "推理吞吐与延迟的取舍",
            "演示短片配合阅读。吞吐量表示单位时间完成的工作，延迟表示单次请求等待的时间。增大批处理可以提高吞吐，但需要检查排队导致的尾延迟。",
            CHIP, SAMPLE_CLIP, 20);
        long release = add(quality, "quality", "上线前的质量复盘，哪些指标值得留下？",
            "把指标与具体的上线决策绑定，并记录采样条件、观察窗口和异常时的处置动作。", null, null, 10);
        add(cloud, "cloud", "怎么看懂一次跨服务调用的时间线？",
            "示例封面短片。先找到高耗时的调用，按请求上下文对齐各服务的时间线。", SERVER, SAMPLE_CLIP, 5);
        reply(classroom, feature, "把排队和首字延迟分开统计很关键，高并发时两者的走势往往不同。", "demo-comment-1");
        reply(quality, feature, "是否能补一组不同请求长度下的分布？对定位长尾会很有帮助。", "demo-comment-2");
        reply(cloud, feature, "我们会先复核长请求占比，然后再开始调整并发。", "demo-comment-3");
        reply(classroom, roaming, "把切换日志和端侧时间戳对齐后，问题更容易重现。", "demo-comment-4");
        reply(inference, roaming, "建议把终端型号加进复盘维度。", "demo-comment-5");
        reply(radio, release, "记录采样背景以后能减少很多复盘争议。", "demo-comment-6");

        var next = CommunityTime.now().toLocalDate().plusDays(2).atTime(19,30);
        jdbc.update("INSERT INTO community_live(title,host,starts_at,ends_at,stable_key) VALUES (?,?,?,?,?)",
            "模型上线前的性能验收", "架构小课堂", next, next.plusHours(1), "performance-qa");
        jdbc.update("INSERT INTO community_live(title,host,starts_at,ends_at,replay_content_id,stable_key) VALUES (?,?,?,?,?,?)",
            "推理实验室回放", "架构小课堂", next.minusDays(5), next.minusDays(5).plusHours(1), clip, "inference-replay");
        jdbc.update("UPDATE community_seed SET complete=TRUE WHERE seed_key='edition-1'");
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
