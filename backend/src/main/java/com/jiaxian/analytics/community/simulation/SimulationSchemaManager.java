package com.jiaxian.analytics.community.simulation;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "community.simulations.enabled", havingValue = "true")
public class SimulationSchemaManager {
    private final JdbcTemplate jdbc;
    private final DataSource connections;

    SimulationSchemaManager(JdbcTemplate jdbc, DataSource connections) {
        this.jdbc = jdbc;
        this.connections = connections;
    }

    public void prepare(UUID runId) {
        jdbc.execute("CREATE SCHEMA IF NOT EXISTS " + SimulationDataScope.schemaName(runId));
        SimulationDataScope.write(runId, () -> {
            var scripts = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"), new ClassPathResource("simulation-data-v1.sql"));
            scripts.setSqlScriptEncoding("UTF-8");
            scripts.execute(connections);
            return null;
        });
    }
}
