package com.jiaxian.analytics.community;

import com.jiaxian.analytics.community.simulation.SimulationDataScope;
import java.time.LocalDateTime;
import java.time.ZoneId;

public final class CommunityTime {
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private CommunityTime() {}
    public static LocalDateTime now() {
        var asOf = SimulationDataScope.asOf();
        return asOf == null ? LocalDateTime.now(ZONE) : asOf.atTime(23,59,59);
    }
}
