<script setup lang="ts">
import { computed, ref } from "vue";
import type { EChartsOption } from "echarts";
import type { ManagementReport } from "../../api/managementTypes";
import BaseChart from "../../components/BaseChart.vue";
import GuidanceButton from "../../components/GuidanceButton.vue";
import { valueText } from "./managementState";
const props = defineProps<{ report: ManagementReport }>();
const emit = defineEmits<{ channel: [id: number] }>();
const expanded = ref(false);
const rows = computed(() => {
  const valid = props.report.contributions.filter(x => x.delta !== null);
  if (expanded.value) return valid.sort((a,b) => b.delta! - a.delta!);
  return [...valid.filter(x => x.delta! > 0).sort((a,b) => b.delta! - a.delta!).slice(0,5),
    ...valid.filter(x => x.delta! < 0).sort((a,b) => a.delta! - b.delta!).slice(0,5)];
});
const trend = computed<EChartsOption>(() => ({
  color:["#007aff","#8e8e93"],tooltip:{trigger:"axis"},legend:{right:0,top:0},
  grid:{left:55,right:22,top:48,bottom:35},
  xAxis:{type:"category",data:props.report.pvTrend.map(x=>x.from.slice(5)),axisLine:{lineStyle:{color:"rgba(0,0,0,0.08)"}}},
  yAxis:{type:"value",name:"PV（次）",splitLine:{lineStyle:{color:"rgba(0,0,0,0.05)"}}},
  series:[{name:"本期序列",type:"line",smooth:0.25,data:props.report.pvTrend.map(x=>x.pv),symbolSize:7,lineStyle:{width:3},areaStyle:{opacity:.08}},
    {name:"去年同期",type:"line",smooth:0.25,data:props.report.pvTrend.map(x=>x.previousYearPv),lineStyle:{type:"dashed",width:2},symbol:"none"}]
}));
const bars = computed<EChartsOption>(()=>({
  tooltip:{trigger:"axis"},grid:{left:80,right:65,top:18,bottom:32},
  xAxis:{type:"value",splitLine:{lineStyle:{color:"rgba(0,0,0,0.05)"}}},
  yAxis:{type:"category",inverse:true,data:rows.value.map(x=>x.name),axisTick:{show:false},axisLine:{show:false}},
  series:[{type:"bar",barMaxWidth:20,data:rows.value.map(x=>({value:x.delta,itemStyle:{color:x.delta!>=0?"#007aff":"#ff9500",borderRadius:x.delta!>=0?[0,8,8,0]:[8,0,0,8]},
    label:{show:true,position:x.delta!>=0?"right":"left",formatter:(x.delta!>0?"+":"")+valueText(x.delta)}}))}]
}));
</script>
<template>
  <div class="management-chart-row">
    <section class="panel ios-stagger-in" style="--stagger: 2"><div class="section-heading"><h2>{{ report.department ? '负责领域' : '全站' }} PV 趋势 <GuidanceButton id="management.trends" label="全站 PV 趋势" /></h2></div><BaseChart :option="trend" height="270px" /></section>
    <section class="panel ios-stagger-in" style="--stagger: 3"><div class="section-heading"><h2>领域频道 PV 增减贡献 <GuidanceButton id="management.contribution" label="领域频道 PV 增减贡献" /></h2><el-button link type="primary" @click="expanded = !expanded">{{ expanded ? '收起' : '查看全部' }}</el-button></div>
      <p class="muted">与上个自然周期相比 · 按内容归属统计</p>
      <BaseChart v-if="rows.length" :option="bars" :height="Math.max(230, rows.length * 30) + 'px'" @chart-click="p => rows[p.dataIndex]?.channelId && emit('channel', rows[p.dataIndex].channelId)" />
      <el-empty v-else description="暂无可比较的频道增减数据" :image-size="65" />
    </section>
  </div>
</template>
<style scoped>.management-chart-row{display:grid;grid-template-columns:minmax(0,1.1fr) minmax(0,1fr);gap:16px}@media(max-width:1100px){.management-chart-row{grid-template-columns:1fr}}</style>
