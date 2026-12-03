package com.jiaxian.analytics.community.simulation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;

@Service
public class SimulationComparisonService {
    public record Value(Double value, long numerator, Long denominator) {}
    public record Metric(String key, String label, String unit, Value baseline, Value variant, Double delta) {}
    public record Change(String field, JsonNode baseline, JsonNode variant) {}
    public record Comparison(SimulationRunStore.Run baseline, SimulationRunStore.Run variant, List<Change> changes,
                             List<Metric> metrics) {}

    private final SimulationRunStore store;
    private final ObjectMapper json;

    public SimulationComparisonService(SimulationRunStore store, ObjectMapper json) {
        this.store = store;
        this.json = json;
    }

    public Comparison read(UUID baselineId, UUID variantId) {
        var baseline = store.readable(baselineId);
        var variant = store.readable(variantId);
        var changes = new ArrayList<Change>();
        differences("",json.valueToTree(baseline.config()),json.valueToTree(variant.config()),changes);
        var before = baseline.resultSummary();
        var after = variant.resultSummary();
        return new Comparison(baseline,variant,changes,List.of(
            metric("visits","访问次数","count",before,after,s -> count(s.visits())),
            metric("pv","详情 PV","count",before,after,s -> count(s.pv())),
            metric("pvPerVisit","每次访问 PV","average",before,after,s -> rate(s.pv(),s.visits())),
            metric("continueRate","继续浏览率","percent",before,after,s -> rate(s.continuingVisits(),s.visits())),
            metric("interactions","互动次数","count",before,after,s -> count(s.interactions())),
            metric("replyRate","7 天回复率","percent",before,after,s -> rate(s.repliedQuestions(),s.eligibleQuestions())),
            metric("returnRate","回复后 7 天回访率","percent",before,after,s -> rate(s.returningReaders(),s.eligibleReaders())),
            metric("discussionReturnRate","回复后回到原讨论","percent",before,after,s -> rate(s.discussionReturningReaders(),s.eligibleReaders()))
        ));
    }

    private static Metric metric(String key, String label, String unit, SimulationEventWriter.Summary before,
                                 SimulationEventWriter.Summary after, Function<SimulationEventWriter.Summary,Value> formula) {
        var first = formula.apply(before);
        var second = formula.apply(after);
        Double change = first.value == null || second.value == null ? null : second.value - first.value;
        return new Metric(key,label,unit,first,second,change);
    }

    private static Value count(long value) { return new Value((double)value,value,null); }

    static Value rate(long numerator, long denominator) {
        return new Value(denominator == 0 ? null : (double)numerator / denominator,numerator,denominator);
    }

    private static void differences(String prefix, JsonNode baseline, JsonNode variant, List<Change> changes) {
        if (baseline.equals(variant)) return;
        if (!baseline.isObject() || !variant.isObject()) {
            changes.add(new Change(prefix,baseline,variant));
            return;
        }
        var fields = new TreeSet<String>();
        baseline.fieldNames().forEachRemaining(fields::add);
        variant.fieldNames().forEachRemaining(fields::add);
        for (String name : fields) {
            differences(prefix.isEmpty() ? name : prefix + "." + name,baseline.path(name),variant.path(name),changes);
        }
    }
}
