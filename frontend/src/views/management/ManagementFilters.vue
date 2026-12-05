<script setup lang="ts">
import type { ManagementQuery, ManagementPeriod } from "../../api/managementTypes";
import { normalizePeriodStart } from "./managementState";
const props = defineProps<{ query: ManagementQuery; departments: string[]; dataAsOf: string | null }>();
const emit = defineEmits<{ change: [query: ManagementQuery] }>();
function changePeriod(period: ManagementPeriod) {
  emit("change", { ...props.query, period, periodStart: props.query.periodStart ? normalizePeriodStart(period, props.query.periodStart) : undefined });
}
function changeDate(value: string | null) {
  emit("change", { ...props.query, periodStart: value ? normalizePeriodStart(props.query.period, value) : undefined });
}
</script>
<template>
  <div class="manager-filters lg-surface ios-filter-bar">
    <span class="scope-label">经营范围</span>
    <el-select :model-value="query.department || ''" :empty-values="[null, undefined]" aria-label="经营范围" style="width:200px" @update:model-value="value => emit('change', { ...query, department: value || undefined })">
      <el-option label="全站 · 全部负责部门" value="" /><el-option v-for="department in departments" :key="department" :label="department" :value="department" />
    </el-select>
    <el-date-picker :model-value="query.periodStart" type="date" value-format="YYYY-MM-DD" placeholder="最近完整周期" style="width:170px" @update:model-value="changeDate" />
    <el-radio-group :model-value="query.period" @update:model-value="value => changePeriod(value as ManagementPeriod)">
      <el-radio-button value="WEEK">周</el-radio-button><el-radio-button value="MONTH">月</el-radio-button><el-radio-button value="QUARTER">季度</el-radio-button>
    </el-radio-group>
    <span class="data-date">数据截至 {{ dataAsOf || '暂无数据' }}</span>
  </div>
</template>
<style scoped>
.manager-filters {
  display: flex;
  align-items: center;
  gap: 12px 14px;
  flex-wrap: wrap;
  padding: 13px 16px;
}
.scope-label {
  color: var(--ink-secondary);
  font-size: 13px;
  font-weight: 590;
}
.data-date {
  margin-left: auto;
  color: var(--ink-muted);
  font-size: 12.5px;
  font-variant-numeric: tabular-nums;
}
</style>
