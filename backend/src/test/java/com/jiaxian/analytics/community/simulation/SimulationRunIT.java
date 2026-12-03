package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.security.CommunityIdentityStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "community.simulations.enabled=true")
class SimulationRunIT {
    @Autowired SimulationRunStore store;
    @Autowired SimulationRunService jobs;
    @Autowired SimulationRunWorker worker;
    @Autowired SimulationSchemaManager schemas;
    @Autowired SimulationEventWriter events;
    @Autowired CommunityIdentityStore identities;
    @Autowired JdbcTemplate jdbc;

    @Test void deduplicatesConcurrentRequestsResumesAndArchivesOnlyOneRun() {
        long member = identities.create("sim-it:" + UUID.randomUUID(), "模拟系统测试");
        var config = SimulationConfig.defaults(SimulationScenario.TRAFFIC, LocalDate.of(2026, 12, 3)).withVisits(12);
        UUID key = UUID.randomUUID();
        Set<UUID> ids = new HashSet<>();
        try {
            var first = CompletableFuture.supplyAsync(() -> jobs.create(member, key, config));
            var retry = CompletableFuture.supplyAsync(() -> jobs.create(member, key, config));
            var id = first.join().runId();
            ids.add(id);
            assertThat(retry.join().runId()).isEqualTo(id);
            assertThatThrownBy(() -> store.readable(id)).hasMessageContaining("404");
            store.start(id);
            schemas.prepare(id);
            events.generate(id, config);
            assertThat(events.project(id, 2)).isEqualTo(2);
            worker.runNext();
            var completed = store.readable(id);
            assertThat(completed.resultSummary().visits()).isEqualTo(12);
            var replay = jobs.rerun(member, UUID.randomUUID(), id);
            ids.add(replay.runId());
            worker.runNext();
            assertThat(store.readable(replay.runId()).resultSummary()).isEqualTo(completed.resultSummary());
            jobs.archive(id);
            assertThatThrownBy(() -> store.readable(id)).hasMessageContaining("404");
            assertThat(store.readable(replay.runId()).status()).isEqualTo(SimulationRunStore.Status.SUCCEEDED);

            var cancelled = jobs.create(member, UUID.randomUUID(), config);
            ids.add(cancelled.runId());
            jobs.cancel(cancelled.runId());
            assertThat(store.get(cancelled.runId()).status()).isEqualTo(SimulationRunStore.Status.CANCELLED);
            assertThatThrownBy(() -> store.readable(cancelled.runId())).hasMessageContaining("404");
        } finally {
            for (UUID id : ids) jdbc.execute("DROP SCHEMA IF EXISTS " + SimulationDataScope.schemaName(id) + " CASCADE");
            jdbc.update("DELETE FROM simulation_run WHERE owner_id=?", member);
            jdbc.update("DELETE FROM account_member WHERE employee_id=?", member);
            long account = jdbc.queryForObject("SELECT account_id FROM community_member WHERE employee_id=?", Long.class, member);
            jdbc.update("DELETE FROM employee WHERE id=?", member);
            jdbc.update("DELETE FROM account WHERE id=?", account);
        }
    }
}
