package com.jiaxian.analytics.community.simulation;

import com.jiaxian.analytics.community.security.CommunityPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "community.simulations.enabled=true")
class SimulationIsolationIT {
    @Autowired SimulationSchemaManager schemas;
    @Autowired JdbcTemplate jdbc;

    @Test void sameTableAndKeyResolveIndependentlyAndReadScopeRejectsWrites() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        long defaultCount = jdbc.queryForObject("SELECT count(*) FROM account", Long.class);
        try {
            for (UUID id : new UUID[] { a, b }) {
                schemas.prepare(id);
                SimulationDataScope.write(id, () -> jdbc.update(
                    "INSERT INTO account(id,name,type) VALUES (556,?,'PERSONAL')", id.toString()));
            }
            assertThat(SimulationDataScope.read(a,
                () -> jdbc.queryForObject("SELECT name FROM account WHERE id=556", String.class))).isEqualTo(a.toString());
            assertThat(SimulationDataScope.read(b,
                () -> jdbc.queryForObject("SELECT name FROM account WHERE id=556", String.class))).isEqualTo(b.toString());
            assertThatThrownBy(() -> SimulationDataScope.read(a, () -> jdbc.update("DELETE FROM account")))
                .isInstanceOf(DataAccessException.class);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM account", Long.class)).isEqualTo(defaultCount);
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + SimulationDataScope.schemaName(a) + " CASCADE");
            jdbc.execute("DROP SCHEMA IF EXISTS " + SimulationDataScope.schemaName(b) + " CASCADE");
        }
    }

    @Test void simulationPermissionsDoNotInheritDashboardAccess() {
        assertThat(CommunityPolicy.permission("POST", "/api/community/operations/simulations/runs"))
            .isEqualTo(CommunityPolicy.Access.SIMULATION_OPERATOR);
        assertThat(CommunityPolicy.permission("GET", "/api/community/operations/simulations/runs"))
            .isEqualTo(CommunityPolicy.Access.SIMULATION_READER);
    }
}
