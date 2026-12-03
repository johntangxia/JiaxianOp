package com.jiaxian.analytics.community.simulation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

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
            SimulationDataScope.write(run, () -> jdbc.update("DELETE FROM impression WHERE id=(SELECT max(id) FROM impression WHERE clicked=FALSE)"));
            assertThatThrownBy(() -> writer.summarize(run, config)).hasMessageContaining("未对齐");
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + SimulationDataScope.schemaName(run) + " CASCADE");
        }
    }
    @Test void countsAnOrdinaryNextSessionAfterFirstReply() {
        UUID run = UUID.randomUUID();
        var config = SimulationConfig.defaults(SimulationScenario.TRAFFIC, LocalDate.of(2026, 12, 3)).withVisits(2);
        try {
            schemas.prepare(run);
            writer.generate(run,config);
            while (writer.project(run,100) > 0) { /* drain */ }
            SimulationDataScope.write(run, () -> {
                var at = config.from().atStartOfDay();
                jdbc.update("UPDATE community_visit SET member_id=1");
                jdbc.update("INSERT INTO comment(id,content_id,employee_id,create_time) VALUES (1000,1,1,?)",at.plusMinutes(3));
                jdbc.update("INSERT INTO comment(id,content_id,employee_id,parent_comment_id,create_time) VALUES (1001,1,100,1000,?)",at.plusHours(1));
                jdbc.update("INSERT INTO simulation_discussion(question_id,reply_id) VALUES (1000,1001)");
                return null;
            });
            assertThat(writer.summarize(run,config).returningReaders()).isPositive();
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + SimulationDataScope.schemaName(run) + " CASCADE");
        }
    }
}
