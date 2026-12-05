<script setup lang="ts">
import { computed, ref } from "vue";
import type { ManagementTasks } from "../../api/managementTypes";
import GuidanceButton from "../../components/GuidanceButton.vue";
import { formatMetricValue, METRIC_LABELS, TASK_STATUS_LABELS } from "../../utils/growth";
const props=defineProps<{data:ManagementTasks|null;loading:boolean;error:string|null}>();
const emit=defineEmits<{open:[id:number];retry:[];create:[]}>();
const expanded=ref(false);
const rows=computed(()=>expanded.value?props.data?.tasks:props.data?.tasks.slice(0,5));
</script>
<template>
  <section class="panel"><div class="section-heading"><h2>重点行动与复盘 <GuidanceButton id="management.tasks" label="重点行动与复盘" /></h2><div><el-button link type="primary" @click="emit('create')">新建任务</el-button><el-button v-if="data && data.total>5" link type="primary" @click="expanded=!expanded">{{expanded?'收起':'查看全部任务 →'}}</el-button></div></div>
    <el-alert v-if="error" type="error" :title="error" :closable="false"><el-button @click="emit('retry')">重新加载</el-button></el-alert>
    <el-skeleton v-else-if="loading" :rows="3" animated />
    <template v-else-if="data"><div class="task-counters"><span>进行中 <b>{{data.doing}}</b></span><span>待复盘 <b>{{data.pendingReview}}</b></span><span>已逾期 <b>{{data.overdue}}</b></span></div>
      <div v-if="rows?.length" class="manager-table-wrap"><table class="manager-table"><thead><tr><th>重点事项</th><th>负责人</th><th>观察指标</th><th>基线 → 当前 → 目标</th><th>截止日期</th><th>状态</th><th>操作</th></tr></thead>
        <tbody><tr v-for="row in rows" :key="row.view.task.id"><td>{{row.view.task.title}}</td><td>{{row.view.task.ownerName||'待指定'}}</td><td>{{METRIC_LABELS[row.view.task.metric]}}</td>
          <td>{{formatMetricValue(row.view.task.metric,row.view.task.baselineValue)}} → {{formatMetricValue(row.view.task.metric,row.view.currentValue)}} → {{formatMetricValue(row.view.task.metric,row.view.task.targetValue)}}</td>
          <td>{{row.view.task.dueDate?.slice(0,10)||'未设置'}}</td><td><el-tag :type="row.overdue?'danger':row.needsReview?'warning':'info'" size="small">{{row.overdue?'已逾期':row.needsReview?'待复盘':row.review?'已复盘':TASK_STATUS_LABELS[row.view.task.status]}}</el-tag></td>
          <td><el-button link type="primary" @click="emit('open',row.view.task.id)">查看复盘 →</el-button></td></tr></tbody></table></div>
      <el-empty v-else description="该范围暂无运营任务，可新建任务明确负责人和目标" :image-size="55" />
      <p class="muted">任务数据截至 {{data.taskAsOf}} · 当前值采用近30天，趋势每7天一个窗口；逾期与进行中可能重叠。</p>
    </template>
  </section>
</template>
<style scoped>
.task-counters {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.task-counters span {
  display: inline-flex;
  align-items: baseline;
  gap: 10px;
  padding: 11px 18px;
  background: var(--surface-blue-tint);
  border-radius: var(--radius-card);
  color: var(--apple-blue-deep);
  font-size: 13px;
  font-weight: 600;
}
.task-counters span:nth-child(2) {
  background: var(--surface-orange-tint);
  color: #b45309;
}
.task-counters span:nth-child(3) {
  background: var(--surface-red-tint);
  color: #c42219;
}
.task-counters b {
  font-size: 22px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
</style>
