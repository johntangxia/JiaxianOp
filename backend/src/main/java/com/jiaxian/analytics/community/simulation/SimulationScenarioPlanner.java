package com.jiaxian.analytics.community.simulation;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class SimulationScenarioPlanner {
    public record Visit(int number, int member, int content, int related, LocalDateTime startsAt, String source,
                        String activity, boolean clicksRelated) {}
    public record Discussion(int visit, int member, int expert, int content, LocalDateTime askedAt,
                             LocalDateTime replyAt, Integer returnVisit) {}
    public record Plan(List<Visit> visits, List<Discussion> discussions) {}

    public Plan plan(SimulationConfig config) {
        var start = config.from().atStartOfDay();
        var end = config.to().plusDays(1).atStartOfDay();
        long spanSeconds = Duration.between(start, end.minusMinutes(10)).getSeconds();
        int readers = SimulationConfig.readerCount(config.members());
        var sources = sourceSequence(config);
        var rows = new ArrayList<Visit>(config.visits());
        for (int i = 0; i < config.visits(); i++) {
            String source = sources.get(i);
            int story = source.equals("welink") && config.channelKeys().contains("ai-learning")
                ? config.channelKeys().indexOf("ai-learning") + 1
                : random(config, i, 2).nextInt(1, config.contentCount() + 1);
            int related = story % config.contentCount() + 1;
            rows.add(new Visit(i + 1, i % readers + 1, story, related, start.plusSeconds(spanSeconds * i / config.visits()),
                source, activity(config, i), chance(config, i, 4, config.funnel().recommendationClickBps())));
        }
        List<Discussion> discussions = discussions(config, rows, end, readers);
        return new Plan(List.copyOf(rows), List.copyOf(discussions));
    }

    public static boolean newVisit(LocalDateTime lastActivity, LocalDateTime now) {
        return !now.isBefore(lastActivity.plusMinutes(30));
    }

    private List<Discussion> discussions(SimulationConfig config, List<Visit> visits, LocalDateTime end, int readers) {
        var discussions = new ArrayList<Discussion>();
        var claimedReturns = new HashSet<Integer>();
        for (int i = 0; i < visits.size(); i++) {
            Visit visit = visits.get(i);
            if (!chance(config, i, 5, config.funnel().questionBps())) continue;
            LocalDateTime question = visit.startsAt.plusMinutes(5);
            LocalDateTime reply = question.plusMinutes(config.funnel().replyDelayMinutes());
            int expert = readers + 1 + (visit.content - 1) % (config.members() - readers);
            Integer returnNumber = null;
            if (!reply.isBefore(end) || !chance(config, i, 6, config.funnel().replyBps())) {
                reply = null;
            } else if (chance(config, i, 7, config.funnel().returnBps())) {
                var earliest = reply.toLocalDate().plusDays(1).atStartOfDay();
                for (int candidate = i + readers; candidate < visits.size(); candidate += readers) {
                    Visit next = visits.get(candidate);
                    if (next.startsAt.isBefore(earliest)) continue;
                    if (!next.startsAt.isBefore(reply.plusDays(7))) break;
                    if (!claimedReturns.add(next.number)) continue;
                    int related = visit.content % config.contentCount() + 1;
                    visits.set(candidate, new Visit(next.number, next.member, visit.content, related, next.startsAt,
                        next.source, next.activity, next.clicksRelated));
                    returnNumber = next.number;
                    break;
                }
            }
            discussions.add(new Discussion(visit.number, visit.member, expert, visit.content, question, reply, returnNumber));
        }
        return discussions;
    }

    private static List<String> sourceSequence(SimulationConfig config) {
        var keys = SimulationConfig.SOURCES;
        var quantity = new HashMap<String,Integer>();
        for (String key : keys) quantity.put(key, config.visits() * config.sourceWeightsBps().get(key) / 10000);
        int remaining = config.visits() - quantity.values().stream().mapToInt(Integer::intValue).sum();
        keys.stream().sorted(Comparator.<String>comparingInt(k -> config.visits() * config.sourceWeightsBps().get(k) % 10000)
            .reversed().thenComparing(Comparator.naturalOrder())).limit(remaining).forEach(key -> quantity.merge(key, 1, Integer::sum));
        var sequence = new ArrayList<String>(config.visits());
        keys.forEach(key -> sequence.addAll(Collections.nCopies(quantity.get(key), key)));
        Collections.shuffle(sequence, new Random(config.seed()));
        return sequence;
    }

    private String activity(SimulationConfig config, int i) {
        int value = random(config, i, 3).nextInt(10000);
        for (String activity : SimulationConfig.ACTIVITIES) {
            value -= config.activityWeightsBps().get(activity);
            if (value < 0) return activity;
        }
        throw new IllegalStateException("Missing activity distribution");
    }

    private static boolean chance(SimulationConfig config, int visit, int stream, int bps) {
        return random(config, visit, stream).nextInt(10000) < bps;
    }

    private static SplittableRandom random(SimulationConfig config, int visit, int stream) {
        return new SplittableRandom(config.seed() * 0x9e3779b97f4a7c15L + (long) visit * 7919 + stream * 31L);
    }
}
