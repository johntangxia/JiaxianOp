package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.events.CommunityVisitFlow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "community.simulations.enabled=true")
class SimulationDashboardIT {
    @Autowired SimulationSchemaManager schemas;
    @Autowired SimulationEventWriter writer;
    @Autowired SimulationDestinations destinations;
    @Autowired CommunityVisitFlow flows;
    @Autowired JdbcTemplate jdbc;

    @Test void restoresTheBatchDateAndResolvesAggregatedContentTargets() {
        UUID run = UUID.randomUUID();
        var config = SimulationConfig.defaults(SimulationScenario.TRAFFIC, LocalDate.of(2025, 12, 3)).withVisits(18);
        try {
            schemas.prepare(run);
            writer.generate(run,config);
            assertThat(SimulationDataScope.read(run,config.to(), () -> flows.read(config.from(),config.to(),null).total()))
                .isEqualTo(18);
            assertThat(SimulationDataScope.read(run,config.to(), () -> destinations.read(config.from(),config.to(),"welink,content")))
                .anyMatch(row -> row.contentId() != null && row.title().contains("AI学习"));
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + SimulationDataScope.schemaName(run) + " CASCADE");
        }
    }

    @Test void exportIsScopedAndManagementAndMutationRoutesAreExcluded() {
        assertThat(SimulationBatchFilter.supports("/api/creators/ranking/export")).isTrue();
        assertThat(SimulationBatchFilter.supports("/api/community/operations/visit-flow")).isTrue();
        assertThat(SimulationBatchFilter.supports("/api/community/operations/simulations/runs")).isFalse();
        assertThat(SimulationBatchFilter.supports("/api/users/export")).isFalse();
    }
}
