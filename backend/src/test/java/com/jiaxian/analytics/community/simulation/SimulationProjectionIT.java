package com.jiaxian.analytics.community.simulation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "community.simulations.enabled=true")
class SimulationProjectionIT {
    @Autowired SimulationSchemaManager schemas;
    @Autowired SimulationEventWriter writer;
    @Autowired JdbcTemplate jdbc;

    @Test void bothArrivalOrdersAndReplayReconcileVisitsViewsAndPoints() {
        UUID run = UUID.randomUUID();
        var config = SimulationConfig.defaults(SimulationScenario.TRAFFIC, LocalDate.of(2026, 12, 3)).withVisits(30);
        try {
            schemas.prepare(run);
            assertThat(writer.generate(run, config)).isTrue();
            assertThat(writer.generate(run, config)).isFalse();
            while (writer.project(run, 100) > 0) { /* drain */ }
            var summary = writer.summarize(run, config);
            assertThat(summary.visits()).isEqualTo(30);
            assertThat(summary.impressions()).isEqualTo(60);
            assertThat(summary.clicks()).isEqualTo(summary.pv());
            assertThat(summary.pv()).isGreaterThanOrEqualTo(30);
            assertThat(summary.points()).isPositive();
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + SimulationDataScope.schemaName(run) + " CASCADE");
        }
    }
}
