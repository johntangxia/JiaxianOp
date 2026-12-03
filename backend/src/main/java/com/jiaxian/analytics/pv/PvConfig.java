package com.jiaxian.analytics.pv;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.jiaxian.analytics.community.CommunityTime;
import com.jiaxian.analytics.community.simulation.SimulationDataScope;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

@Configuration
public class PvConfig {

    /** 统一的时钟 Bean，业务代码取"今天"都走它，测试里可以替换成固定时钟。 */
    @Bean
    public Clock clock() {
        return new AnalyticsClock(ZoneId.systemDefault());
    }

    private static final class AnalyticsClock extends Clock {
        private final ZoneId zone;
        AnalyticsClock(ZoneId zone) { this.zone = zone; }
        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId zone) { return new AnalyticsClock(zone); }
        @Override public Instant instant() {
            var asOf = SimulationDataScope.asOf();
            return asOf == null ? Instant.now() : asOf.atTime(23,59,59).atZone(CommunityTime.ZONE).toInstant();
        }
    }
}
