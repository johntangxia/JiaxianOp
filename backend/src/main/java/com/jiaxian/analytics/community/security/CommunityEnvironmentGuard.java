package com.jiaxian.analytics.community.security;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.Set;

public class CommunityEnvironmentGuard implements EnvironmentPostProcessor {
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        String mode = env.getProperty("community.mode", "legacy");
        if (mode.equals("legacy")) return;
        if (!Set.of("demo", "live").contains(mode)) throw new IllegalStateException("Invalid community mode");
        String url = env.getRequiredProperty("spring.datasource.url").split("\\?", 2)[0];
        String database = url.substring(url.lastIndexOf('/') + 1);
        if ((mode.equals("demo") && !database.equals("jiaxian_community_demo"))
            || (mode.equals("live") && (!database.startsWith("jiaxian_community_") || database.equals("jiaxian_community_demo")))) {
            throw new IllegalStateException("Community requires a separate community database");
        }
        if (mode.equals("live") && Set.of(env.getActiveProfiles()).contains("community-demo")) {
            throw new IllegalStateException("Community demo and live profiles are mutually exclusive");
        }
    }
}
