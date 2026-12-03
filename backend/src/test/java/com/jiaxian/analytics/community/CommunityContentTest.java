package com.jiaxian.analytics.community;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommunityContentTest {
    @Test void cursorKeepsTimestampAndStableTieBreaker() {
        var cursor = new CommunityFeedQuery.Cursor(2, LocalDateTime.parse("2026-12-03T10:15:30.123"), 42);
        assertThat(CommunityFeedQuery.Cursor.decode(cursor.encode())).isEqualTo(cursor);
        assertThatThrownBy(() -> CommunityFeedQuery.Cursor.decode("invalid")).hasMessageContaining("分页");
    }
    @Test void publishedMediaIsRestrictedToLocalDemoAssetsOrHttps() {
        assertThat(CommunityContentService.media("/community-media/inference.mp4")).endsWith(".mp4");
        assertThat(CommunityContentService.media("https://example.org/sample.mp4")).startsWith("https://");
        assertThatThrownBy(() -> CommunityContentService.media("//example.org/media")).hasMessageContaining("媒体");
    }
}
