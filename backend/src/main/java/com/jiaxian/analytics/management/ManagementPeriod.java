package com.jiaxian.analytics.management;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;

public record ManagementPeriod(String period, LocalDate from, LocalDate to,
                               LocalDate previousFrom, LocalDate previousTo,
                               LocalDate yearAgoFrom, LocalDate yearAgoTo, boolean complete) {
    public static ManagementPeriod resolve(String period, LocalDate requested, LocalDate dataAsOf) {
        String kind = period == null ? "MONTH" : period;
        if (!java.util.Set.of("WEEK", "MONTH", "QUARTER").contains(kind)) {
            throw new IllegalArgumentException("不支持的周期");
        }
        LocalDate from = requested;
        if (from == null) {
            from = floor(kind, dataAsOf);
            if (next(kind, from).minusDays(1).isAfter(dataAsOf)) from = previous(kind, from);
        }
        if (!from.equals(floor(kind, from))) throw new IllegalArgumentException("请选择自然周期首日");
        if (from.isAfter(dataAsOf)) throw new IllegalArgumentException("周期晚于数据截至日");
        LocalDate to = next(kind, from).minusDays(1);
        LocalDate yearAgo = from.minusYears(1);
        if (kind.equals("WEEK")) {
            int week = from.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
            int year = from.get(IsoFields.WEEK_BASED_YEAR) - 1;
            yearAgo = LocalDate.of(year, 1, 4).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .plusWeeks(week - 1);
            if (yearAgo.get(IsoFields.WEEK_BASED_YEAR) != year) yearAgo = null;
        }
        return new ManagementPeriod(kind, from, to, previous(kind, from), from.minusDays(1),
            yearAgo, yearAgo == null ? null : next(kind, yearAgo).minusDays(1), !to.isAfter(dataAsOf));
    }
    public static LocalDate floor(String kind, LocalDate day) {
        return switch (kind) {
            case "WEEK" -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "QUARTER" -> LocalDate.of(day.getYear(), (day.getMonthValue() - 1) / 3 * 3 + 1, 1);
            default -> day.withDayOfMonth(1);
        };
    }
    public static LocalDate next(String kind, LocalDate day) {
        return kind.equals("WEEK") ? day.plusWeeks(1) : day.plusMonths(kind.equals("QUARTER") ? 3 : 1);
    }
    public static LocalDate previous(String kind, LocalDate day) {
        return kind.equals("WEEK") ? day.minusWeeks(1) : day.minusMonths(kind.equals("QUARTER") ? 3 : 1);
    }
}
