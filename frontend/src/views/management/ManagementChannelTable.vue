<script setup lang="ts">
import { computed, ref } from "vue";
import type { ManagementReport, ManagedChannel } from "../../api/managementTypes";
import GuidanceButton from "../../components/GuidanceButton.vue";
import { valueText } from "./managementState";
const props = defineProps<{ report: ManagementReport }>();
const emit = defineEmits<{ channel: [id: number]; settings: [] }>();
const category = ref("domain");
const sort = ref("attention");
const expanded = ref(false);
const total = computed(() => props.report.channelRows.filter(r => category.value === "domain" ? !!r.channel.current.content : !r.channel.current.content));
function pv(row: ManagedChannel, previous = false): number | null {
  const p = previous ? row.channel.previous : row.channel.current;
  return p ? p.content?.pv ?? p.distribution.clicks : null;
}
function delta(row: ManagedChannel) { const previous = pv(row,true); return previous === null ? null : pv(row)! - previous; }
const rows = computed(() => {
  const list = [...total.value].sort((a,b) => {
    if (sort.value === "overall") return pv(b)!-pv(a)! || a.channel.id-b.channel.id;
    const diff = sort.value === "improving" ? (delta(b) ?? -Infinity)-(delta(a) ?? -Infinity) : (delta(a) ?? Infinity)-(delta(b) ?? Infinity);
    return diff || b.channel.diagnoses.length-a.channel.diagnoses.length || a.channel.id-b.channel.id;
  });
  return expanded.value ? list : list.slice(0,6);
});
function changeText(row: ManagedChannel) {
  const previous=pv(row,true), difference=delta(row);
  if (previous === null) return "暂无对比";
  if (previous === 0) return "上期为 0";
  return (difference!>=0?"+":"")+valueText(difference!/previous,true);
}
</script>
<template>
  <section class="panel">
    <div class="section-heading"><h2>部门与频道晾晒 <GuidanceButton id="management.channels" label="部门与频道晾晒" /></h2><el-button type="primary" plain size="small" @click="emit('settings')">目标管理</el-button></div>
    <div class="table-tools"><el-radio-group v-model="category"><el-radio-button value="domain">领域频道</el-radio-button><el-radio-button value="composite">综合频道</el-radio-button></el-radio-group>
      <el-radio-group v-model="sort" size="small"><el-radio-button value="attention">需要关注</el-radio-button><el-radio-button value="improving">进步明显</el-radio-button><el-radio-button value="overall">整体表现</el-radio-button></el-radio-group></div>
    <div class="manager-table-wrap"><table class="manager-table"><thead><tr><th>负责部门</th><th>频道</th><th>{{category==='domain'?'本期 PV':'入口点击'}}</th><th>环比</th><th>{{category==='domain'?'自主分发占比':'入口点击率'}}</th><th>同类中位数</th><th>周期目标</th><th>主要问题</th><th>跟进</th></tr></thead>
      <tbody><tr v-for="row in rows" :key="row.channel.id"><td>{{row.department||'未配置'}}</td>
        <td><el-button link type="primary" @click="emit('channel',row.channel.id)">{{row.channel.name}}</el-button></td><td class="numeric">{{valueText(pv(row))}}</td>
        <td :class="(delta(row)??0)<0?'negative':'positive'">{{changeText(row)}}</td>
        <td>{{valueText(row.channel.current.content ? row.channel.current.content.ownEntryShare : row.channel.current.distribution.ctr, true)}}</td><td>{{valueText(row.median,true)}}</td>
        <td>{{row.target===null?'未设置':valueText(row.target,category==='composite')}}</td>
        <td><el-tooltip v-if="row.channel.diagnoses.length" :content="row.channel.diagnoses.map(d=>d.message).join('；')"><el-tag type="warning" size="small">{{row.channel.diagnoses.length}} 项线索</el-tag></el-tooltip><span v-else class="muted">暂无明显异常</span></td>
        <td><el-button link type="primary" @click="emit('channel',row.channel.id)">查看诊断 →</el-button></td>
      </tr></tbody></table></div>
    <el-empty v-if="!rows.length" description="该范围暂无频道，请先配置频道负责部门" :image-size="55" />
    <div class="table-footer"><span>按全站同类频道中位数比较 · 部门采用当前责任映射</span><el-button v-if="total.length>6" link type="primary" @click="expanded=!expanded">{{expanded?'收起':'展开全部 '+total.length+' 个频道'}}</el-button></div>
  </section>
</template>
<style scoped>
.table-tools {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px 14px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.table-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 14px;
  font-size: 12px;
  color: var(--ink-muted);
}
</style>
