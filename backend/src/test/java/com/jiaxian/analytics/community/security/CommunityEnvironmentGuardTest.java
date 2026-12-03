package com.jiaxian.analytics.community.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommunityEnvironmentGuardTest {
    private final CommunityEnvironmentGuard guard = new CommunityEnvironmentGuard();

    @Test void allowsOnlyConsistentProfilesAndDatabase() {
        guard.postProcessEnvironment(env("legacy", "postgres"), null);
        guard.postProcessEnvironment(env("demo", "jiaxian_community_demo", "community-demo"), null);
        guard.postProcessEnvironment(env("live", "jiaxian_community_company", "community-live"), null);
        for (var invalid : new MockEnvironment[] {
            env("legacy", "jiaxian_community_company"),
            env("legacy", "postgres", "community-live"),
            env("demo", "jiaxian_community_demo", "community-live", "community-demo"),
            env("live", "jiaxian_community_demo"),
        }) {
            assertThatThrownBy(() -> guard.postProcessEnvironment(invalid, null)).isInstanceOf(IllegalStateException.class);
        }
    }

    private MockEnvironment env(String mode, String database, String ... profiles) {
        var env = new MockEnvironment().withProperty("community.mode", mode)
            .withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/" + database);
        env.setActiveProfiles(profiles);
        return env;
    }
}
