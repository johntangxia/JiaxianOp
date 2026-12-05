<script setup lang="ts">
import type { ManagementReport, ManagementMetric, ManagementTrend } from "../../api/managementTypes";
import type { EChartsOption } from "echarts";
import BaseChart from "../../components/BaseChart.vue";
import GuidanceButton from "../../components/GuidanceButton.vue";
import { valueText, metricDelta } from "./managementState";

const props = defineProps<{ report: ManagementReport }>();

const metricAccent: Record<string, string> = {
  pv: "#ffffff",
  dau: "#007aff",
  interaction: "#007aff",
  depth: "#007aff",
  creators: "#007aff",
  posts: "#007aff",
};

function spark(metric: ManagementMetric): EChartsOption {
  const accent = metricAccent[metric.key] ?? "#007aff";
  const isHero = metric.key === "pv";
  return {
    grid: { left: 0, right: 0, top: 6, bottom: 2 },
    tooltip: {
      trigger: "axis",
      valueFormatter: (value) => valueText(value as number | null, metric.key === "interaction", 1),
    },
    xAxis: { type: "category", show: false, data: props.report.pvTrend.map((p) => p.from) },
    yAxis: { type: "value", show: false, scale: true },
    series: [
      {
        type: "line",
        smooth: true,
        showSymbol: false,
        connectNulls: false,
        data: props.report.pvTrend.map((p) => p[metric.key as keyof ManagementTrend]),
        lineStyle: { width: 2.2, color: accent },
        areaStyle: { color: accent, opacity: isHero ? 0.22 : 0.12 },
      },
    ],
  };
}

function example(metric: ManagementMetric): string {
  return `${props.report.scopeLabel}（${metric.windowFrom} 至 ${metric.windowTo}）：${metric.label} ${valueText(metric.value, metric.key === "interaction", metric.key === "depth" ? 1 : 0)}；上期 ${valueText(metric.previousValue, metric.key === "interaction", metric.key === "depth" ? 1 : 0)}，变化 ${metricDelta(metric)}。`;
}
</script>

<template>
  <section class="panel">
    <div class="section-heading">
      <h2>本期经营概况 <GuidanceButton id="management.kpis" label="本期经营概况" /></h2>
      <span>{{ report.range.from }} ~ {{ report.range.to }} · {{ report.scopeLabel }}</span>
    </div>
    <div class="manager-kpis">
      <article
        v-for="metric in report.kpis"
        :key="metric.key"
        class="manager-kpi ios-stagger-in ios-specular-card"
        :class="{ 'is-hero': metric.key === 'pv' }"
      >
        <div class="metric-label">
          {{ metric.key === "pv" && report.department ? "负责领域 PV" : metric.label }}
          <GuidanceButton :id="'management.' + metric.key" :label="metric.label" :context="{ exampleText: () => example(metric) }" />
        </div>
        <strong>{{ valueText(metric.value, metric.key === "interaction", metric.key === "depth" ? 1 : 0) }}</strong>
        <p :class="metric.delta === null ? 'neutral' : metric.delta >= 0 ? 'positive' : 'negative'">
          {{ metricDelta(metric) }}
        </p>
        <span class="metric-window">{{ metric.key === "creators" ? "近90天 · 至少发帖3篇" : "对比上一个自然周期" }}</span>
        <BaseChart :option="spark(metric)" height="40px" />
      </article>
    </div>
  </section>
</template>

<style scoped>
.manager-kpis {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
}
.manager-kpi {
  border: 1px solid rgba(15, 23, 42, 0.07);
  border-radius: var(--radius-card);
  padding: 16px 15px 12px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
  box-shadow: 0 4px 16px -10px rgba(15, 36, 84, 0.14);
  transition: transform 220ms var(--ease-ios-spring), box-shadow 220ms ease-out;
}
@media (hover: hover) {
  .manager-kpi:hover {
    transform: translateY(-2px);
    box-shadow: 0 12px 26px -12px rgba(0, 122, 255, 0.22);
  }
}
.manager-kpi.is-hero {
  background: linear-gradient(155deg, #0a84ff 0%, #007aff 100%);
  border-color: transparent;
  color: #ffffff;
  box-shadow:
    inset 0 1.5px 0 rgba(255, 255, 255, 0.34),
    0 14px 30px -12px rgba(0, 122, 255, 0.48);
}
.manager-kpi.is-hero .metric-label,
.manager-kpi.is-hero .metric-window {
  color: rgba(255, 255, 255, 0.86);
}
.manager-kpi.is-hero :deep(.guidance-button) {
  color: rgba(255, 255, 255, 0.92);
}
.manager-kpi.is-hero p {
  display: inline-block;
  padding: 2px 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.22);
  color: #ffffff;
}
.metric-label {
  font-size: 12.5px;
  font-weight: 560;
  color: var(--ink-secondary);
  display: flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}
.manager-kpi strong {
  display: block;
  font-size: 26px;
  font-weight: 750;
  letter-spacing: -0.03em;
  font-variant-numeric: tabular-nums;
  margin-top: 10px;
}
.manager-kpi p {
  font-size: 12.5px;
  margin: 8px 0 6px;
  font-variant-numeric: tabular-nums;
}
.metric-window {
  display: block;
  font-size: 11px;
  color: var(--ink-muted);
  margin-bottom: 4px;
}
.positive { color: #15803d; font-weight: 650; }
.negative { color: #e12d4b; font-weight: 650; }
.neutral { color: var(--ink-muted); }

@media (max-width: 1250px) {
  .manager-kpis { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
@media (max-width: 680px) {
  .manager-kpis { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
