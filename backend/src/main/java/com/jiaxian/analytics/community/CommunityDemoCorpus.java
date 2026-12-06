package com.jiaxian.analytics.community;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class CommunityDemoCorpus {
    static final String SERVER = "/community-media/server.jpg";
    static final String CHIP = "/community-media/chip.jpg";
    static final String CLIP = "/community-media/inference.mp4";
    static final String PIN_KEY = "ai-research:0:discussion";
    private static final List<String> GALLERY = List.of(SERVER, CHIP, "/community-media/inference-detail.jpg");

    /**
     * 23 领域频道专属账号矩阵：每频道 1 个产业机构专栏号（首项）+ 3 位互不重复的个人专家实名号，共 92 个独立账号。
     */
    private static final Map<String, List<String>> CHANNEL_ACCOUNTS = Map.ofEntries(
        Map.entry("ai-learning",      List.of("AI使能·工程学院", "林书瑶 · 端侧AI", "周彦博 · Agent工程", "宋知晴 · 评测架构")),
        Map.entry("wireless",         List.of("无线5G-A前沿院", "赵景行 · 5G-A射频", "秦朗 · 厘米波外场", "许宁远 · 无线智能体")),
        Map.entry("compute",          List.of("昇腾超节点架构堂", "陈志远 · 昇腾架构", "高明远 · 灵衢互联", "严思源 · 鲲鹏内核")),
        Map.entry("devices",          List.of("鸿蒙生态架构联盟", "周明轩 · 鸿蒙交互", "白露 · 小艺智能体", "郑浩文 · AI PC硬件")),
        Map.entry("cloud",            List.of("华为云·CloudMatrix", "许嘉宁 · GaussDB", "范承泽 · 智算调度", "钟意 · 云原生观测")),
        Map.entry("strategy",         List.of("战略研究院·前沿观察", "韩思远 · 产业战略", "姜维清 · 生态布局", "陆明朗 · 全球趋势")),
        Map.entry("delivery",         List.of("全球技术服务·交付一线", "何景澄 · 大网割接", "魏东来 · 海外交付", "罗星辰 · 运维工具")),
        Map.entry("supply-chain",     List.of("柔性供应链·数字化营", "叶清源 · 智能排产", "邱明德 · 器件韧性", "田致远 · 全球履约")),
        Map.entry("datacom",          List.of("星河AI数通工坊", "谢明川 · 骨干路由器", "袁博闻 · 无损以太", "彭子谦 · 园区安全")),
        Map.entry("adn",              List.of("ADN高阶自智实验室", "方知行 · L4自智网", "马晓峰 · 数字孪生", "谭若琳 · 故障自愈")),
        Map.entry("service-software", List.of("服务软件·体验经营社", "温景明 · BSS/OSS", "施浩宇 · 智慧港口", "卢清欢 · 交通大模型")),
        Map.entry("storage",          List.of("数据存储·以存代算社", "沈沐风 · AI数据湖", "任天行 · KV-Cache", "余嘉禾 · 全闪存引擎")),
        Map.entry("semiconductor",    List.of("海思·芯片架构与封装", "程砚秋 · 先进封装", "段云舒 · 端侧SoC", "黎明哲 · 热电协同")),
        Map.entry("cloud-core",       List.of("云核心网·AI演进室", "苏砚白 · 核心网架构", "贺知章 · 新通话信令", "陶然 · 会话编排")),
        Map.entry("optical",          List.of("光网FTTR全光视界", "江疏影 · DWDM/OXC", "柳乘风 · 万兆FTTR", "莫言深 · 车载光显示")),
        Map.entry("energy",           List.of("数字能源·光储实验室", "唐逸凡 · 电力电子", "夏侯明 · 构网储能", "石磊 · 200kW液冷")),
        Map.entry("smart-car",        List.of("乾崑智驾×鸿蒙座舱", "孙浩然 · 端到端智驾", "薛景明 · 鸿蒙座舱", "萧远山 · 世界模型")),
        Map.entry("ai-research",      List.of("诺亚方舟·大模型前沿", "陆知微 · 稀疏推理", "褚云帆 · Long-CoT", "季明川 · 多模态底座")),
        Map.entry("ip",               List.of("知识产权·全球专利院", "齐衡远 · 标准必要专利", "孟清风 · 开源合规", "尹思齐 · 交叉许可")),
        Map.entry("manufacturing",    List.of("智能制造·精密工艺坊", "段明哲 · 精密铰链", "孔令辉 · AI视觉全检", "崔建国 · 液冷产线")),
        Map.entry("quality",          List.of("以质取胜·质量门禁社", "沈知行 · MTBF可靠性", "邹明礼 · 混沌演练", "窦文渊 · 质量前移")),
        Map.entry("overseas",         List.of("全球海外研究所联席", "林远舟 · 慕尼黑所", "傅青主 · 苏黎世所", "纪晓岚 · 巴黎算法所")),
        Map.entry("2012",             List.of("2012·前瞻基础研究", "顾清扬 · 硅光互连", "章北海 · 热力学材料", "闻人羽 · AI基础数学"))
    );

    record Topic(String title, String context, String evidence, String question) {}
    record Group(String channel, String author, String video, List<Topic> topics) {}
    record Story(String key, String channel, String author, String title, String body, List<String> images,
                 boolean video, String videoUrl, int featuredOrder) {}

    private CommunityDemoCorpus() {}

    static List<Story> stories() {
        try (var in = new ClassPathResource("community/demo-editorial-v2.json").getInputStream()) {
            var groups = new ObjectMapper().readValue(in, new TypeReference<List<Group>>() {});
            return groups.stream().flatMap(group -> stories(group).stream()).toList();
        } catch (IOException failure) {
            throw new IllegalStateException("无法加载社区演示语料", failure);
        }
    }

    private static List<Story> stories(Group group) {
        var stories = new ArrayList<Story>();
        String ch = group.channel();
        String clipUrl = (group.video() != null && !group.video().isBlank()) ? group.video() : CLIP;
        List<String> roster = CHANNEL_ACCOUNTS.getOrDefault(ch, List.of(group.author()));
        String orgAccount = roster.get(0);

        for (int i = 0; i < group.topics().size(); i++) {
            Topic topic = group.topics().get(i);
            String context = topic.context() == null ? "" : topic.context();
            String evidence = topic.evidence() + "。";
            String question = (topic.question() != null && !topic.question().isBlank())
                ? topic.question()
                : "如果把这一实践复用到其他产业，你会优先关注哪项边界条件？";

            // Rotate between official org column (index 0) and 3 unique personal experts (indices 1..3)
            String practiceAuthor   = (i == 0 || i == 2) ? orgAccount : roster.get(1 + (i % Math.max(1, roster.size() - 1)));
            String checklistAuthor  = roster.get(1 + ((i + 1) % Math.max(1, roster.size() - 1)));
            String discussionAuthor = roster.get(1 + ((i + 2) % Math.max(1, roster.size() - 1)));
            String videoAuthor      = (i == 3) ? roster.get(1) : (i % 2 == 0 ? orgAccount : roster.get(1 + (i % Math.max(1, roster.size() - 1))));

            // Assign a distinct real-world photo per topic (1..5) so consecutive cards never collide
            String imgMain = "/community-media/ch_" + ch + "_" + ((i % 5) + 1) + ".jpg";
            String imgAlt1 = "/community-media/ch_" + ch + "_" + (((i + 1) % 5) + 1) + ".jpg";
            String imgAlt2 = "/community-media/ch_" + ch + "_" + (((i + 2) % 5) + 1) + ".jpg";
            String imgVid  = "/community-media/ch_" + ch + "_" + (((i + 3) % 5) + 1) + ".jpg";

            // 1. Practice (rich article: 3-photo gallery on topic 0, unique single photo on topics 1..4)
            List<String> practiceImgs = (i == 0) ? List.of(imgMain, imgAlt1, imgAlt2) : List.of(imgMain);
            stories.add(story(group, practiceAuthor, i, "practice",
                topic.title() + " · 一线实战复盘",
                "【业务背景】" + context + "\n\n"
                    + "【关键做法与实测】" + evidence + " 复核阶段我们严格固定基线输入、样本规模与现网时间窗口，逐项拆解影响收益与尾延迟的核心变量，确保结论可跨团队复现。\n\n"
                    + "【跨产业思考】" + question,
                practiceImgs, false, null));

            // 2. Checklist (structured engineering handoff with distinct photo on topics 0..2, clean text on 3..4)
            List<String> checkImgs = (i <= 2) ? List.of(imgAlt2) : List.of();
            stories.add(story(group, checklistAuthor, i, "checklist",
                topic.title() + " · 工程验收与交接清单",
                "【适用场景】" + context + "\n\n"
                    + "【交付守门项】第一项必须固化基线与边界数据：" + evidence
                    + " 第二项需记录异常回滚条件、关键监控阈值与明确责任人；出现偏差时先复现基线再核对上下游环境变化，避免把外部波动误判为本模块回归。",
                checkImgs, false, null));

            // 3. Discussion (cross-industry debate starter — clean text card)
            stories.add(story(group, discussionAuthor, i, "discussion",
                topic.title() + " · 跨产业思辨与碰撞",
                "【议题背景】" + context + "\n\n"
                    + "【实测线索】" + evidence + "\n\n"
                    + "【邀请各产业专家共议】" + question + " 欢迎兄弟产业一线专家贴出实测约束或反例，共同打磨系统级最优解。",
                List.of(), false, null));

            // 4. Video (domain-specific playable MP4 + unique per-topic video cover)
            stories.add(story(group, videoAuthor, i, "video",
                topic.title() + " · 技术拆解视频",
                "【视频导览】本片围绕「" + topic.title() + "」展开可视化技术拆解。\n\n"
                    + "【核心亮点】" + context + " 片中重点演示：" + evidence + "\n\n"
                    + "【延展讨论】" + question,
                List.of(imgVid), true, clipUrl));
        }
        return stories;
    }

    private static Story story(Group group, String authorName, int topicIndex, String kind, String title, String body,
                               List<String> pictures, boolean video, String videoUrl) {
        String key = group.channel() + ":" + topicIndex + ":" + kind;
        return switch (key) {
            case PIN_KEY -> new Story(key, group.channel(), authorName,
                "本周跨产业议题 · 发挥华为“大杂烩”优势：AI DC × 智能体网络 × 终端 × 智驾如何联合破壁？",
                body, pictures, false, null, 0);
            case "ai-research:0:practice" -> new Story(key, group.channel(), authorName,
                "AI DC 跨五层联合复盘：昇腾超节点 × 200kW 液冷能效跃迁实测",
                body, GALLERY, false, null, 504);
            case "ai-learning:3:video" -> new Story(key, group.channel(), authorName,
                "端侧大模型 4bit 量化拆解：AI Phone / AI PC 精度与时延守门实战",
                body, pictures, true, videoUrl, 503);
            case "cloud:2:practice" -> new Story(key, group.channel(), authorName,
                "CloudMatrix × GaussDB 金融核心现代化：峰值性能提升 5 倍实战复盘",
                body, List.of("/community-media/ch_cloud.jpg"), false, null, 502);
            case "storage:0:discussion" -> new Story(key, group.channel(), authorName,
                "以存代算破显存墙：AI 数据湖与 KV-Cache 存储池化跨层大讨论",
                body, List.of(), false, null, 501);
            default -> new Story(key, group.channel(), authorName, title, body, pictures, video, videoUrl, 0);
        };
    }
}
