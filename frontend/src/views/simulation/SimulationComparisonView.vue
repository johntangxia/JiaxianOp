<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { simulationApi, type SimulationComparison, type SimulationRun } from '../../api/simulation';
import { activityLabels, probabilityFields, runPath, scenarioLabels, settingsPath, sourceLabels } from './settingsModel';
import './simulation.css';

const route = useRoute();
const router = useRouter();
const baselineId = ref('');
const variantId = ref('');
const runs = ref<SimulationRun[]>([]);
const result = ref<SimulationComparison>();
const error = ref('');
const loading = ref(false);
let version = 0;
const eligible = computed(() => baselineId.value && variantId.value && baselineId.value !== variantId.value);
const number = new Intl.NumberFormat('zh-CN',{maximumFractionDigits: 2});
const average = new Intl.NumberFormat('zh-CN',{maximumFractionDigits: 3});
const fieldLabels: Record<string,string> = {
  scenario: '场景', version: '场景版本', seed: '随机种子', from: '开始日期', to: '结束日期',
  visits: '访问次数', members: '虚构成员', contentCount: '内容数量', channelKeys: '领域频道', 'funnel.replyDelayMinutes': '模拟回复等待',
  ...Object.fromEntries(Object.entries(probabilityFields).map(([id,label]) => ['funnel.' + id,label])),
  ...Object.fromEntries(Object.entries(activityLabels).map(([id,label]) => ['activityWeightsBps.' + id,label + '占比'])),
  ...Object.fromEntries(Object.entries(sourceLabels).map(([id,label]) => ['sourceWeightsBps.' + id,label + '占比'])),
};

function valueOf(value: number | null, unit: string, differential = false) {
  if (value === null) return '—';
  const shown = unit === 'percent' ? value * 100 : value;
  const sign = differential && shown > 0 ? '+' : '';
  return sign + (unit === 'average' ? average : number).format(shown) + (unit === 'percent' ? (differential ? ' 个百分点' : '%') : '');
}

function changeValue(field: string, value: unknown) {
  if (typeof value === 'number' && /Bps(?:\.|$)/.test(field)) return number.format(value / 100) + '%';
  if (field === 'funnel.replyDelayMinutes') return value + ' 分钟';
  if (Array.isArray(value)) return value.join('、');
  return value == null ? '—' : String(value);
}

async function load() {
  const key = ++version;
  result.value = undefined;
  error.value = '';
  loading.value = false;
  if (!eligible.value) return;
  loading.value = true;
  try {
    const data = await simulationApi.compare(baselineId.value,variantId.value);
    if (key === version) result.value = data;
  } catch (cause) {
    if (key === version) error.value = cause instanceof Error ? cause.message : '无法比较所选批次';
  } finally {
    if (key === version) loading.value = false;
  }
}

watch(() => [route.query.baselineRunId,route.query.variantRunId],([before,after]) => {
  baselineId.value = typeof before === 'string' ? before : '';
  variantId.value = typeof after === 'string' ? after : '';
  void load();
}, { immediate: true });
onMounted(async () => {
  try { runs.value = (await simulationApi.runs()).filter(row => row.status === 'SUCCEEDED'); }
  catch (cause) { error.value = cause instanceof Error ? cause.message : '无法加载批次列表'; }
});
onBeforeUnmount(() => { version++; });

function compare() {
  void router.replace({ query: { baselineRunId: baselineId.value, variantRunId: variantId.value } });
}
</script>

<template>
  <section class="sim-page">
    <header class="sim-heading">
      <div><p class="sim-caption">运营设置 / 模拟任务</p><h1>模拟批次对比</h1></div>
      <RouterLink class="sim-button" :to="settingsPath">返回模拟任务</RouterLink>
    </header>
    <form class="sim-panel" @submit.prevent="compare">
      <div class="sim-compare-form">
        <label>基线批次<select v-model="baselineId" required><option value="">选择基线</option>
          <option v-for="row in runs" :key="row.runId" :value="row.runId">{{ scenarioLabels[row.config.scenario] }} · {{ row.runId.slice(0,8) }}</option></select></label>
        <label>改进批次<select v-model="variantId" required><option value="">选择改进批次</option>
          <option v-for="row in runs" :key="row.runId" :value="row.runId">{{ scenarioLabels[row.config.scenario] }} · {{ row.runId.slice(0,8) }}</option></select></label>
      </div>
      <button type="submit" class="sim-button sim-primary" :disabled="!eligible || loading">比较两个批次</button>
    </form>
    <p v-if="loading" role="status">正在比较批次…</p>
    <p v-if="error" role="alert" class="sim-error">{{ error }}</p>
    <template v-if="result">
      <section class="sim-panel">
        <div class="sim-row-head"><h2>指标变化</h2><span class="sim-badge">模拟条件下的结果</span></div>
        <table class="sim-comparison-table"><thead><tr><th>指标</th><th>基线</th><th>改进</th><th>变化</th></tr></thead>
          <tbody><tr v-for="metric in result.metrics" :key="metric.key"><th scope="row">{{ metric.label }}</th>
            <td>{{ valueOf(metric.baseline.value,metric.unit) }}<small v-if="metric.baseline.denominator !== null" class="sim-change">{{ metric.baseline.numerator }} / {{ metric.baseline.denominator }}</small></td>
            <td>{{ valueOf(metric.variant.value,metric.unit) }}<small v-if="metric.variant.denominator !== null" class="sim-change">{{ metric.variant.numerator }} / {{ metric.variant.denominator }}</small></td>
            <td>{{ valueOf(metric.delta,metric.unit,true) }}</td>
          </tr></tbody></table>
        <div class="sim-actions" style="margin-top:12px">
          <RouterLink class="sim-button" :to="{path:'/visit-flow',query:{runId:result.baseline.runId}}">基线流向</RouterLink>
          <RouterLink class="sim-button" :to="{path:'/visit-flow',query:{runId:result.variant.runId}}">改进流向</RouterLink>
          <RouterLink class="sim-button" :to="runPath(result.baseline.runId)">基线结果</RouterLink>
          <RouterLink class="sim-button" :to="runPath(result.variant.runId)">改进结果</RouterLink>
        </div>
      </section>
      <section class="sim-panel">
        <h2>配置差异</h2>
        <p v-if="!result.changes.length">两个批次使用相同参数。</p>
        <table v-else class="sim-comparison-table"><thead><tr><th>参数</th><th>基线</th><th>改进</th></tr></thead>
          <tbody><tr v-for="change in result.changes" :key="change.field"><td>{{ fieldLabels[change.field] ?? change.field }}</td>
            <td>{{ changeValue(change.field,change.baseline) }}</td><td>{{ changeValue(change.field,change.variant) }}</td>
          </tr></tbody></table>
      </section>
    </template>
  </section>
</template>
