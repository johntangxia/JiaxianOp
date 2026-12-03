package com.jiaxian.analytics.community.simulation;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import static org.assertj.core.api.Assertions.*;

class SimulationComparisonIT {
    @Test void increasingOnlyRecommendationProbabilityPreservesInitialVisitsAndAddsContinuation() {
        var baseline = SimulationConfig.defaults(SimulationScenario.IMPROVEMENT, LocalDate.of(2026,12,3));
        var f = baseline.funnel();
        var variant = new SimulationConfig(baseline.scenario(),baseline.version(),baseline.seed(),baseline.from(),baseline.to(),
            baseline.visits(),baseline.members(),baseline.contentCount(),baseline.sourceWeightsBps(),baseline.activityWeightsBps(),
            baseline.channelKeys(),new SimulationConfig.Funnel(3000,f.questionBps(),f.replyBps(),f.returnBps(),f.replyDelayMinutes()));
        var planner = new SimulationScenarioPlanner();
        var before = planner.plan(baseline);
        var after = planner.plan(variant);
        assertThat(before.visits()).hasSize(1000);
        assertThat(after.visits()).extracting(SimulationScenarioPlanner.Visit::source)
            .containsExactlyElementsOf(before.visits().stream().map(SimulationScenarioPlanner.Visit::source).toList());
        assertThat(after.visits().stream().filter(SimulationScenarioPlanner.Visit::clicksRelated).count())
            .isGreaterThan(before.visits().stream().filter(SimulationScenarioPlanner.Visit::clicksRelated).count());
        assertThat(after.discussions()).isEqualTo(before.discussions());
        assertThat(before.discussions()).anyMatch(discussion -> {
            var visit = before.visits().get(discussion.visit() - 1);
            if (discussion.returnVisit() == null || !visit.source().equals("welink") || !visit.clicksRelated()) return false;
            var returned = before.visits().get(discussion.returnVisit() - 1);
            return returned.startsAt().toLocalDate().equals(discussion.replyAt().toLocalDate().plusDays(1));
        });
        assertThat(SimulationComparisonService.rate(0,0).value()).isNull();
        assertThat(SimulationComparisonService.rate(21,100).value()).isEqualTo(0.21);
    }
}
