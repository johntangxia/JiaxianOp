<script setup lang="ts">
import type { ManagementReport, ManagementMetric, ManagementTrend } from "../../api/managementTypes";
import type { EChartsOption } from "echarts";
import BaseChart from "../../components/BaseChart.vue";
import GuidanceButton from "../../components/GuidanceButton.vue";
import { valueText, metricDelta } from "./managementState";
const props=defineProps<{ report: ManagementReport }>();
function spark(metric:ManagementMetric):EChartsOption {
  return {grid:{left:0,right:0,top:6,bottom:2},tooltip:{trigger:'axis',valueFormatter:value=>valueText(value as number|null,metric.key==='interaction',1)},
    xAxis:{type:'category',show:false,data:props.report.pvTrend.map(p=>p.from)},yAxis:{type:'value',show:false,scale:true},
    series:[{type:'line',showSymbol:false,connectNulls:false,data:props.report.pvTrend.map(p=>p[metric.key as keyof ManagementTrend]),lineStyle:{width:2,color:'#3276f5'},areaStyle:{color:'#3276f5',opacity:.08}}]};
}
function example(metric:ManagementMetric):string {
  return `${props.report.scopeLabel}（${metric.windowFrom} 至 ${metric.windowTo}）：${metric.label} ${valueText(metric.value,metric.key==='interaction',metric.key==='depth'?1:0)}；上期 ${valueText(metric.previousValue,metric.key==='interaction',metric.key==='depth'?1:0)}，变化 ${metricDelta(metric)}。`;
}
</script>
<template>
  <section class="panel">
    <div class="section-heading"><h2>本期经营概况 <GuidanceButton id="management.kpis" label="本期经营概况" /></h2><span>{{ report.range.from }} ~ {{ report.range.to }} · {{ report.scopeLabel }}</span></div>
    <div class="manager-kpis">
      <article v-for="metric in report.kpis" :key="metric.key" class="manager-kpi">
        <div class="metric-label">{{ metric.key === 'pv' && report.department ? '负责领域 PV' : metric.label }} <GuidanceButton :id="'management.' + metric.key" :label="metric.label" :context="{exampleText:()=>example(metric)}" /></div>
        <strong>{{ valueText(metric.value, metric.key === 'interaction', metric.key === 'depth' ? 1 : 0) }}</strong>
        <p :class="metric.delta === null ? 'neutral' : metric.delta >= 0 ? 'positive' : 'negative'">{{ metricDelta(metric) }}</p>
        <span class="metric-window">{{ metric.key === 'creators' ? '近90天 · 至少发帖3篇' : '对比上一个自然周期' }}</span>
        <BaseChart :option="spark(metric)" height="38px" />
      </article>
    </div>
  </section>
</template>
<style scoped>
.manager-kpis{display:grid;grid-template-columns:repeat(6,minmax(0,1fr));gap:14px}.manager-kpi{border:1px solid #e5eaf2;border-radius:8px;padding:17px 14px;background:linear-gradient(180deg,#fff,#f9fbff)}.metric-label{font-size:13px;color:#526075;display:flex;align-items:center;gap:4px;white-space:nowrap}.manager-kpi strong{display:block;font-size:28px;letter-spacing:-.6px;margin-top:12px}.manager-kpi p{font-size:13px;margin:9px 0}.metric-window{font-size:11px;color:#8793a4}.positive{color:#16885b}.negative{color:#d65c3b}.neutral{color:#8390a2}@media(max-width:1250px){.manager-kpis{grid-template-columns:repeat(3,minmax(0,1fr))}}
</style>
