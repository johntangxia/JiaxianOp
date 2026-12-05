<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { fetchManagementReport, fetchManagementSettings, fetchManagementTasks } from "../../api/management";
import type { ManagementReport, ManagementSettings, ManagementTasks, ManagementQuery } from "../../api/managementTypes";
import { queryFromRoute, createRequestGate, detailLink, valueText } from "./managementState";
import ManagementFilters from "./ManagementFilters.vue";
import ManagementKpis from "./ManagementKpis.vue";
import ManagementTrends from "./ManagementTrends.vue";
import ManagementChannelTable from "./ManagementChannelTable.vue";
import ManagementInsights from "./ManagementInsights.vue";
import ManagementExperts from "./ManagementExperts.vue";
import ManagementTasksPanel from "./ManagementTasks.vue";
import ManagementSettingsDrawer from "./ManagementSettingsDrawer.vue";
import TaskDrawer from "../growth/TaskDrawer.vue";
import TaskDialog from "../growth/TaskDialog.vue";

const route=useRoute(),router=useRouter();
const query=computed(()=>queryFromRoute(route.query));
const report=ref<ManagementReport|null>(null),settings=ref<ManagementSettings|null>(null),tasks=ref<ManagementTasks|null>(null);
const error=ref(""),settingsError=ref(""),taskError=ref("");
const loading=ref(false),taskLoading=ref(false);
const settingsOpen=ref(false),taskId=ref<number|null>(null),createOpen=ref(false);
const taskAnchor=ref<HTMLElement|null>(null);
const reportGate=createRequestGate(),taskGate=createRequestGate();
async function loadReport() {
  const id=reportGate.start();loading.value=true;error.value="";report.value=null;
  try {
    const result=await fetchManagementReport(query.value);
    if(!reportGate.current(id))return;
    report.value=result;
    if(!query.value.periodStart && result.dataAsOf) {
      await router.replace({query:{...route.query,period:result.range.period,periodStart:result.range.from}});
    }
  }catch(e){if(reportGate.current(id))error.value=String(e);}
  finally{if(reportGate.current(id))loading.value=false;}
}
async function loadTasks() {
  const id=taskGate.start();taskLoading.value=true;taskError.value="";tasks.value=null;
  try{const result=await fetchManagementTasks(query.value.department);if(taskGate.current(id))tasks.value=result;}
  catch(e){if(taskGate.current(id))taskError.value=String(e);}
  finally{if(taskGate.current(id))taskLoading.value=false;}
}
async function loadSettings() {
  settingsError.value="";
  try{settings.value=await fetchManagementSettings();}catch(e){settingsError.value=String(e);}
}
async function change(next:ManagementQuery){await router.push({query:{period:next.period,periodStart:next.periodStart,department:next.department}});}
async function saved(){await loadSettings();await Promise.all([loadReport(),loadTasks()]);}
watch(()=>route.fullPath,()=>{void loadReport();void loadTasks();},{immediate:true});
void loadSettings();
function channel(id:number){if(report.value)void router.push(detailLink('/channels/'+id,report.value,route.fullPath));}
function content(id:number){if(report.value)void router.push(detailLink('/contents/'+id,report.value,route.fullPath));}
function kol(){if(report.value)void router.push({path:"/kol",query:{asOf:report.value.expertSummary.snapshotDate,alert:"true",returnTo:route.fullPath,sourceScope:report.value.department||undefined}});}
const attention=computed(()=>report.value?.channelRows.filter(r=>r.channel.diagnoses.length).length||0);
const pv=computed(()=>report.value?.kpis.find(m=>m.key==="pv"));
const target=computed(()=>!report.value?.department?report.value?.targets.find(t=>t.scopeType==="OVERALL"):undefined);
</script>
<template>
  <div class="management-page">
    <div class="manager-title"><div><el-tag type="warning" effect="plain" size="small">演示数据</el-tag><span>经营结果、频道差距与行动复盘</span></div></div>
    <ManagementFilters :query="query" :departments="settings?.departments||[]" :data-as-of="report?.dataAsOf||null" @change="change" />
    <el-alert v-if="settingsError" type="warning" title="配置加载失败"><el-button @click="loadSettings">重新加载配置</el-button></el-alert>
    <el-alert v-if="error" type="error" :title="error" :closable="false"><el-button @click="loadReport">重新加载报表</el-button></el-alert>
    <el-skeleton v-if="loading" :rows="12" animated class="panel" />
    <template v-else-if="report">
      <div class="management-brief"><div><strong>本期关注</strong><span v-if="pv?.deltaRate!=null"> PV {{pv.deltaRate>=0?'增长':'下降'}} {{valueText(Math.abs(pv.deltaRate),true)}}，</span><span>{{attention}} 个频道有诊断线索</span><span v-if="report.expertSummary.snapshotDate">，全站 {{report.expertSummary.alerts}} 名 KOL 存在流失预警。</span>
        <span v-if="target && pv?.value!=null"> PV 目标 {{valueText(target.targetValue)}}，完成 {{valueText(pv.value/target.targetValue,true)}}。</span></div><el-button link type="primary" @click="taskAnchor?.scrollIntoView({behavior:'smooth',block:'start'})">查看重点事项 →</el-button></div>
      <el-alert v-if="!report.available" type="warning" title="所选周期数据未完整覆盖，核心指标和增长对比暂不展示；下方明细为已有记录。" :closable="false" />
      <ManagementKpis :report="report" />
      <ManagementTrends :report="report" @channel="channel" />
      <ManagementChannelTable :report="report" @channel="channel" @settings="settingsOpen=true" />
      <div class="management-analysis-row"><ManagementInsights :report="report" @channel="channel" /><ManagementExperts :report="report" @kol="kol" @content="content" /></div>
    </template>
    <div ref="taskAnchor"><ManagementTasksPanel :data="tasks" :loading="taskLoading" :error="taskError||null" @retry="loadTasks" @open="id=>taskId=id" @create="createOpen=true" /></div>
    <ManagementSettingsDrawer :open="settingsOpen" :settings="settings" :query="query" @close="settingsOpen=false" @saved="saved" />
    <TaskDrawer :task-id="taskId" @close="taskId=null" @changed="loadTasks" />
    <TaskDialog v-model:visible="createOpen" :draft="null" @created="loadTasks" />
  </div>
</template>
<style>
.management-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
  color: var(--ink-primary);
}
.management-page .panel {
  min-width: 0;
  padding: 22px;
  border: 1px solid transparent;
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-card);
  background: rgba(255, 255, 255, 0.92);
}
.manager-title > div {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--ink-secondary);
  font-size: 13px;
}
.management-brief {
  display: flex;
  gap: 18px;
  align-items: center;
  justify-content: space-between;
  background: rgba(255, 255, 255, var(--lg-glass-alpha));
  backdrop-filter: blur(var(--lg-glass-blur)) saturate(var(--lg-glass-sat));
  -webkit-backdrop-filter: blur(var(--lg-glass-blur)) saturate(var(--lg-glass-sat));
  border: 1px solid rgba(0, 0, 0, var(--lg-edge-dark));
  box-shadow: inset 0 1.5px 0 rgba(255, 255, 255, 0.94), 0 10px 26px -12px rgba(0, 0, 0, 0.12);
  border-radius: 18px;
  padding: 15px 20px;
  font-size: 14px;
  line-height: 1.75;
}
.management-brief strong {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 999px;
  background: var(--apple-blue);
  color: #ffffff;
  font-size: 12px;
  font-weight: 660;
  margin-right: 12px;
}
.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
}
.section-heading h2 {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: -0.02em;
  display: flex;
  gap: 6px;
  align-items: center;
}
.section-heading > span {
  color: var(--ink-muted);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}
.management-page .muted {
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink-muted);
}
.management-analysis-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.1fr);
  gap: 18px;
}
.manager-table-wrap {
  overflow-x: auto;
}
.manager-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  white-space: nowrap;
}
.manager-table th {
  background: rgba(242, 245, 252, 0.9);
  color: var(--ink-secondary);
  font-weight: 650;
  text-align: left;
  padding: 13px 12px;
}
.manager-table th:first-child { border-radius: 10px 0 0 10px; }
.manager-table th:last-child { border-radius: 0 10px 10px 0; }
.manager-table td {
  padding: 13px 12px;
  border-bottom: 1px solid rgba(15, 23, 42, 0.06);
  transition: background-color 140ms ease-out;
}
@media (hover: hover) {
  .manager-table tbody tr:hover td {
    background: rgba(0, 122, 255, 0.045);
  }
}
.manager-table .numeric {
  font-weight: 650;
  font-variant-numeric: tabular-nums;
}
.management-page .positive {
  color: #15803d;
  font-weight: 650;
}
.management-page .negative {
  color: #e12d4b;
  font-weight: 650;
}
@media (max-width: 1100px) {
  .management-analysis-row { grid-template-columns: 1fr; }
  .section-heading { flex-wrap: wrap; }
}
@media (max-width: 760px) {
  .management-page .panel { min-width: 0; padding: 15px; }
  .management-brief { flex-wrap: wrap; }
}
</style>
