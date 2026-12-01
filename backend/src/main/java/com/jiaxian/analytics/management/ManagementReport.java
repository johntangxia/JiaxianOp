package com.jiaxian.analytics.management;

import com.jiaxian.analytics.channel.ChannelRow;
import java.time.LocalDate;
import java.util.List;

public record ManagementReport(LocalDate dataAsOf,LocalDate dataFrom,ManagementPeriod range,String department,
    String scopeLabel,boolean available,List<Metric> kpis,List<Trend> pvTrend,List<ManagedChannel> channelRows,
    List<Contribution> contributions,ManagementQueryRepository.ExpertSummary expertSummary,
    List<ManagementQueryRepository.Discussion> discussions,List<ManagementSettingsRepository.Target> targets) {
    public record Metric(String key,String label,Double value,Double previousValue,Double delta,Double deltaRate,
                         LocalDate windowFrom,LocalDate windowTo,String availability) {}
    public record Trend(LocalDate from,LocalDate to,Double pv,Double previousYearPv,Double creators,Double commenters,
                        Double uv,Double depth,Double interaction) {}
    public record ManagedChannel(ChannelRow channel,String department,Double median,Double target) {}
    public record Contribution(long channelId,String name,long current,Long previous,Long delta) {}
}
