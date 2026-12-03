package com.jiaxian.analytics.community;

import java.time.LocalDateTime;
import java.time.ZoneId;

public final class CommunityTime {
    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private CommunityTime() {}
    public static LocalDateTime now() { return LocalDateTime.now(ZONE); }
}
