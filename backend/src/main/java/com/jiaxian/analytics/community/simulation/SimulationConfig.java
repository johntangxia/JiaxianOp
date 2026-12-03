package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.ChannelCatalog;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record SimulationConfig(SimulationScenario scenario, int version, int seed, LocalDate from, LocalDate to,
    int visits, int members, int contentCount, Map<String, Integer> sourceWeightsBps, Map<String, Integer> activityWeightsBps,
    List<String> channelKeys, Funnel funnel) {

    public static final int MAX_VISITS = 3000;
    public static final int MAX_MEMBERS = 300;
    public static final int MAX_CONTENT = 120;
    static final List<String> SOURCES = List.of("welink", "w3", "app", "w3search", "otherSite", "direct", "voice", "public", "pending");
    static final List<String> ACTIVITIES = List.of("channel", "domain", "otherChannel", "personal", "interact",
        "detailRecommend", "expert", "search", "oldHome", "other");

    public record Funnel(int recommendationClickBps, int questionBps, int replyBps, int returnBps, int replyDelayMinutes) {
        public Funnel {
            for (int rate : new int[] { recommendationClickBps, questionBps, replyBps, returnBps }) {
                if (rate < 0 || rate > 10000) throw new IllegalArgumentException("行为概率须在 0% 至 100% 之间");
            }
            if (replyDelayMinutes < 1 || replyDelayMinutes > 10080) {
                throw new IllegalArgumentException("回复等待时间须在 1 至 10080 分钟之间");
            }
        }
    }

    public SimulationConfig {
        if (scenario == null || version != 1 || from == null || to == null || from.isAfter(to)
            || ChronoUnit.DAYS.between(from, to) > 30) throw new IllegalArgumentException("请选择连续 1 至 31 个模拟日及当前场景版本");
        if (visits < 1 || visits > MAX_VISITS || members < 4 || members > MAX_MEMBERS || contentCount < 2 || contentCount > MAX_CONTENT) {
            throw new IllegalArgumentException("访问次数、成员数或内容数超出首版上限");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (visits > days * readerCount(members) * 35) throw new IllegalArgumentException("当前成员数与日期范围不足以生成该访问量");
        if (channelKeys == null || channelKeys.isEmpty() || channelKeys.size() > contentCount
            || channelKeys.stream().anyMatch(key -> key == null || !key.matches("[a-z0-9-]{1,32}"))
            || channelKeys.stream().distinct().count() != channelKeys.size() || funnel == null) {
            throw new IllegalArgumentException("请选择不同的领域频道，数量须小于等于内容数");
        }
        channelKeys = List.copyOf(channelKeys);
        sourceWeightsBps = weights(sourceWeightsBps, SOURCES, "来源");
        activityWeightsBps = weights(activityWeightsBps, ACTIVITIES, "行为");
    }

    public static SimulationConfig defaults(SimulationScenario scenario, LocalDate end) {
        boolean discussion = scenario == SimulationScenario.DISCUSSION;
        return new SimulationConfig(scenario, 1, 42, end.minusDays(13), end, 1000, 100, 24,
            Map.of("welink", 3370, "w3", 2150, "app", 1790, "w3search", 730,
                "otherSite", 590, "direct", 560, "voice", 240, "public", 230, "pending", 340),
            Map.of("channel", 1250, "domain", 200, "otherChannel", 250, "personal", 1330, "interact", 840,
                "detailRecommend", 470, "expert", 610, "search", 600, "oldHome", 820, "other", 3630),
            List.of("ai-learning", "wireless", "strategy"),
            new Funnel(2000, discussion ? 5500 : 2800, discussion ? 8500 : 7000, 6000, 180));
    }

    void validateChannels(ChannelCatalog catalog) { channelKeys.forEach(catalog::requireDomain); }

    static int readerCount(int members) { return members - Math.max(1, members / 5); }

    SimulationConfig withVisits(int count) {
        return new SimulationConfig(scenario, version, seed, from, to, count, members, contentCount,
            sourceWeightsBps, activityWeightsBps, channelKeys, funnel);
    }

    SimulationConfig withSources(Map<String,Integer> weights) {
        return new SimulationConfig(scenario, version, seed, from, to, visits, members, contentCount,
            weights, activityWeightsBps, channelKeys, funnel);
    }

    private static Map<String, Integer> weights(Map<String,Integer> values, List<String> keys, String label) {
        if (values == null || values.size() != keys.size() || !values.keySet().containsAll(keys)
            || values.values().stream().anyMatch(Objects::isNull)
            || values.values().stream().anyMatch(p -> p < 0 || p > 10000)
            || values.values().stream().mapToInt(Integer::intValue).sum() != 10000) {
            throw new IllegalArgumentException(label + "占比须合计 100%");
        }
        return Map.copyOf(values);
    }
}
