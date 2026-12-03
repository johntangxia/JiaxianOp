package com.jiaxian.analytics.community.simulation;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.stream.Collectors;
import static org.assertj.core.api.Assertions.*;

class SimulationScenarioPlannerTest {
    private final SimulationScenarioPlanner planner = new SimulationScenarioPlanner();

    @Test void exactSourcesAndStableReplay() {
        var config = SimulationConfig.defaults(SimulationScenario.TRAFFIC, LocalDate.of(2026, 12, 3));
        var first = planner.plan(config);
        var counts = first.visits().stream().collect(Collectors.groupingBy(SimulationScenarioPlanner.Visit::source, Collectors.counting()));
        assertThat(first.visits()).hasSize(1000);
        assertThat(counts).containsEntry("welink", 337L).containsEntry("w3", 215L).containsEntry("pending", 34L);
        assertThat(planner.plan(config)).isEqualTo(first);
        assertThat(first.discussions()).anyMatch(d -> d.replyAt() != null && d.returnVisit() != null);
        var invalid = new HashMap<>(config.sourceWeightsBps());
        invalid.put("welink", -1);
        assertThatThrownBy(() -> config.withSources(invalid)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void visitTimeoutUsesThirtyMinutes() {
        var at = LocalDate.of(2026, 12, 3).atStartOfDay();
        assertThat(SimulationScenarioPlanner.newVisit(at, at.plusMinutes(29))).isFalse();
        assertThat(SimulationScenarioPlanner.newVisit(at, at.plusMinutes(30))).isTrue();
    }
}
