package com.jiaxian.analytics.management;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.assertj.core.api.Assertions.*;

class ManagementPeriodTest {
    @Test void defaultsToLastCompleteMonth() {
        var range = ManagementPeriod.resolve("MONTH", null, LocalDate.parse("2026-10-27"));
        assertThat(range.from()).isEqualTo("2026-09-01");
        assertThat(range.to()).isEqualTo("2026-09-30");
        assertThat(range.previousFrom()).isEqualTo("2026-08-01");
    }
    @Test void completeMonthRemainsAvailable() {
        assertThat(ManagementPeriod.resolve("MONTH", null, LocalDate.parse("2024-02-29")).from())
            .isEqualTo("2024-02-01");
    }
    @Test void quartersUseCalendarBoundaries() {
        var range = ManagementPeriod.resolve("QUARTER", LocalDate.parse("2026-07-01"), LocalDate.parse("2026-10-27"));
        assertThat(range.to()).isEqualTo("2026-09-30");
        assertThat(range.previousFrom()).isEqualTo("2026-04-01");
        assertThat(range.previousTo()).isEqualTo("2026-06-30");
    }
    @Test void validatesAndHandlesIsoWeeks() {
        assertThatThrownBy(() -> ManagementPeriod.resolve("MONTH", LocalDate.parse("2026-09-02"), LocalDate.parse("2026-10-27")))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(ManagementPeriod.resolve("WEEK", LocalDate.parse("2020-12-28"), LocalDate.parse("2021-01-10")).yearAgoFrom()).isNull();
        assertThat(ManagementPeriod.resolve("WEEK", null, LocalDate.parse("2026-01-01")).from()).isEqualTo("2025-12-22");
    }
}
