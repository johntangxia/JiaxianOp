package com.jiaxian.analytics.community.simulation;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.AbstractDataSource;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "community.simulations.enabled", havingValue = "true")
class SimulationDataSourceConfig {
    @Bean(destroyMethod = "close")
    ScopedDataSource dataSource(DataSourceProperties settings) {
        var main = settings.initializeDataSourceBuilder().type(HikariDataSource.class).build();
        var batches = settings.initializeDataSourceBuilder().type(HikariDataSource.class).build();
        batches.setPoolName("CommunitySimulation");
        batches.setMaximumPoolSize(4);
        batches.setMinimumIdle(0);
        return new ScopedDataSource(main, batches);
    }

    static final class ScopedDataSource extends AbstractDataSource {
        private final HikariDataSource main;
        private final HikariDataSource batches;

        ScopedDataSource(HikariDataSource main, HikariDataSource batches) {
            this.main = main;
            this.batches = batches;
        }

        @Override public Connection getConnection() throws SQLException {
            var scope = SimulationDataScope.current();
            if (scope == null) return main.getConnection();
            Connection connection = batches.getConnection();
            try {
                try (var statement = connection.createStatement()) {
                    statement.execute("SET search_path TO " + scope.schema());
                    statement.execute("SET default_transaction_read_only TO " + (scope.readOnly() ? "on" : "off"));
                }
                return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals("close")) {
                            release(connection);
                            return null;
                        }
                        try {
                            return method.invoke(connection, args);
                        } catch (InvocationTargetException cause) {
                            throw cause.getCause();
                        }
                    });
            } catch (SQLException | RuntimeException e) {
                batches.evictConnection(connection);
                connection.close();
                throw e;
            }
        }

        private void release(Connection connection) throws SQLException {
            if (connection.isClosed()) return;
            try {
                if (!connection.getAutoCommit()) {
                    connection.rollback();
                    connection.setAutoCommit(true);
                }
                try (var statement = connection.createStatement()) {
                    statement.execute("RESET default_transaction_read_only");
                    statement.execute("RESET search_path");
                }
            } catch (SQLException failure) {
                batches.evictConnection(connection);
                throw failure;
            } finally {
                connection.close();
            }
        }

        @Override public Connection getConnection(String user, String password) throws SQLException {
            if (SimulationDataScope.current() != null) throw new SQLException("Explicit credentials are unavailable in a batch");
            return main.getConnection(user, password);
        }

        public void close() { batches.close(); main.close(); }
    }
}
