<script setup lang="ts">
import { computed, ref } from "vue";
import type { EChartsOption } from "echarts";
import type { ManagementReport } from "../../api/managementTypes";
import BaseChart from "../../components/BaseChart.vue";
import GuidanceButton from "../../components/GuidanceButton.vue";
import { valueText } from "./managementState";
const props=defineProps<{report:ManagementReport}>();
const emit=defineEmits<{kol:[];content:[id:number]}>();
const expanded=ref(false);
const option=computed<EChartsOption>(()=>({
  color:["#007aff","#30b0c7"],tooltip:{trigger:"axis"},legend:{top:0,right:0},grid:{left:45,right:20,top:42,bottom:28},
  xAxis:{type:"category",data:props.report.pvTrend.map(p=>p.from.slice(5)),axisLine:{lineStyle:{color:"rgba(0,0,0,0.08)"}}},
  yAxis:{type:"value",name:"人数",splitLine:{lineStyle:{color:"rgba(0,0,0,0.05)"}}},
  series:[{type:"line",smooth:0.25,name:"近90天活跃创作者",data:props.report.pvTrend.map(p=>p.creators),symbolSize:6,lineStyle:{width:2.5}},
    {type:"line",smooth:0.25,name:"当期评论参与",data:props.report.pvTrend.map(p=>p.commenters),symbolSize:6,lineStyle:{width:2.5}}]
}));
</script>
<template>
  <section class="panel"><div class="section-heading"><h2>专家与交流 <GuidanceButton id="management.experts" label="专家与交流" /></h2></div>
    <div class="expert-metrics">
      <div class="expert-tile ios-specular-card"><span>近90天活跃创作者</span><strong>{{valueText(report.kpis.find(m=>m.key==='creators')?.value)}}</strong></div>
      <div class="expert-tile ios-specular-card"><span>全站 KOL 流失预警</span><strong class="negative">{{report.expertSummary.snapshotDate?report.expertSummary.alerts:'—'}}</strong></div>
      <div class="expert-tile ios-specular-card"><span>当期评论参与人数</span><strong>{{valueText(report.kpis.find(m=>m.key==='commenters')?.value)}}</strong></div>
    </div>
    <h3 class="chart-subtitle">作者与评论参与趋势</h3><BaseChart :option="option" height="230px" />
    <p class="muted">KOL 为全站近12个月积分口径 · 快照 {{report.expertSummary.snapshotDate||'暂无'}}；其余指标随负责部门筛选。</p>
    <div class="expert-links"><el-button link type="primary" :disabled="!report.expertSummary.snapshotDate" @click="emit('kol')">查看专家预警 →</el-button><el-button link type="primary" @click="expanded=!expanded">{{expanded?'收起讨论内容':'查看讨论内容 →'}}</el-button></div>
    <div v-if="expanded" class="discussions"><p v-if="!report.discussions.length" class="muted">所选周期暂无评论内容</p><div v-for="item in report.discussions" :key="item.contentId"><el-button link type="primary" @click="emit('content',item.contentId)">{{item.type==='VIDEO'?'视频':'文章'}} #{{item.contentId}}</el-button><span>{{item.comments}} 条评论 · {{item.participants}} 人参与</span></div></div>
  </section>
</template>
<style scoped>
.expert-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}
.expert-tile {
  background: var(--surface-subtle);
  border-radius: var(--radius-card);
  padding: 14px 16px;
  box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.045);
}
.expert-tile span {
  font-size: 12px;
  font-weight: 560;
  color: var(--ink-muted);
}
.expert-tile strong {
  display: block;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--ink-primary);
  font-variant-numeric: tabular-nums;
  margin-top: 6px;
}
.chart-subtitle {
  font-size: 14px;
  font-weight: 660;
  color: var(--ink-primary);
  margin: 20px 0 10px;
}
.expert-links {
  display: flex;
  justify-content: flex-end;
  gap: 16px;
}
.discussions > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
  padding: 9px 0;
  font-size: 13px;
  color: var(--ink-secondary);
}
@media (max-width: 720px) {
  .expert-metrics { grid-template-columns: 1fr; }
}
</style>
