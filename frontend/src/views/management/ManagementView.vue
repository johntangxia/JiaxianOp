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
.management-page{display:flex;flex-direction:column;gap:18px;color:#243148}.management-page .panel{min-width:0;padding:22px;border:1px solid #e2e8f1;border-radius:10px;box-shadow:0 2px 6px #20365a03;background:white}.manager-title>div{display:flex;align-items:center;gap:12px;color:#758399;font-size:13px}.management-brief{display:flex;gap:18px;align-items:center;justify-content:space-between;background:#edf4ff;border:1px solid #dce9fd;border-radius:8px;padding:16px 20px;font-size:14px;line-height:1.8}.management-brief strong{color:#205dbb;margin-right:14px}.section-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:18px}.section-heading h2{margin:0;font-size:18px;font-weight:650;display:flex;gap:6px;align-items:center}.section-heading>span{color:#8490a2;font-size:12px}.management-page .muted{font-size:12px;line-height:1.7;color:#7e8a9d}.management-analysis-row{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1.1fr);gap:18px}.manager-table-wrap{overflow-x:auto}.manager-table{width:100%;border-collapse:collapse;font-size:13px;white-space:nowrap}.manager-table th{background:#f6f8fc;color:#627086;font-weight:500;text-align:left;padding:14px 12px}.manager-table td{padding:14px 12px;border-bottom:1px solid #edf1f6}.manager-table .numeric{font-weight:600;font-variant-numeric:tabular-nums}.management-page .positive{color:#16885b}.management-page .negative{color:#d5653d}@media(max-width:1100px){.management-analysis-row{grid-template-columns:1fr}.section-heading{flex-wrap:wrap}}@media(max-width:760px){.management-page .panel{min-width:0;padding:14px}.management-brief{flex-wrap:wrap}}
</style>
