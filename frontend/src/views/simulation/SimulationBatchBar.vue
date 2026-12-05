<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { simulationApi, type SimulationRun } from '../../api/simulation';
import { activeSimulation, normalizedSimulationId, switchBoard, validSimulationId } from '../../simulation/runScope';
import { runPath, scenarioLabels, settingsPath } from './settingsModel';

const route = useRoute();
const router = useRouter();
const runs = ref<SimulationRun[]>([]);
const loading = ref(false);
const problem = ref('');
const currentId = computed(() => normalizedSimulationId(route.query.runId) ?? String(route.query.runId ?? ''));
let version = 0;

async function load(id: string) {
  const request = ++version;
  activeSimulation.value = undefined;
  loading.value = true;
  problem.value = '';
  try {
    if (id && !validSimulationId(id)) throw new Error('模拟批次编号无效。');
    const [available, selected] = await Promise.all([simulationApi.runs(),id ? simulationApi.run(id) : Promise.resolve(undefined)]);
    if (request !== version) return;
    runs.value = available.filter(row => row.status === 'SUCCEEDED');
    if (selected && selected.status !== 'SUCCEEDED') throw new Error('此批次尚不可用。');
    if (selected && !runs.value.some(row => row.runId === selected.runId)) runs.value.unshift(selected);
    activeSimulation.value = selected;
  } catch {
    if (request === version) problem.value = id ? '该模拟批次不存在、尚未完成或已归档。' : '暂时无法加载模拟批次列表。';
  } finally {
    if (request === version) loading.value = false;
  }
}

watch(currentId, load, { immediate: true });
onBeforeUnmount(() => { version++; activeSimulation.value = undefined; });

function change(runId: string) {
  void router.push({ path: switchBoard(route.path), query: { runId } });
}
</script>

<template>
  <section class="batch-bar lg-surface" aria-label="看板数据范围">
    <label class="batch-label">
      <span class="batch-title">数据范围</span>
      <select aria-label="模拟批次" :value="currentId" :disabled="loading" @change="change(($event.target as HTMLSelectElement).value)">
        <option value="">默认 Demo</option>
        <option v-if="currentId && !runs.some(row => row.runId === currentId)" :value="currentId">当前批次</option>
        <option v-for="row in runs" :key="row.runId" :value="row.runId">{{ scenarioLabels[row.config.scenario] }} · {{ row.runId.slice(0,8) }}</option>
      </select>
    </label>
    <span v-if="activeSimulation" class="batch-indicator">模拟批次 · {{ activeSimulation.config.from }} 至 {{ activeSimulation.config.to }}</span>
    <span v-if="loading && currentId" class="batch-status" role="status">正在加载模拟批次…</span>
    <span v-if="problem" class="batch-alert" role="alert">{{ problem }}</span>
    <button v-if="problem" type="button" class="batch-action ios-pressable" @click="load(currentId)">重试</button>
    <button v-if="currentId" type="button" class="batch-action ios-pressable" @click="change('')">退出批次</button>
    <RouterLink v-if="activeSimulation" class="batch-link" :to="runPath(activeSimulation.runId)">批次详情 →</RouterLink>
    <RouterLink v-else class="batch-link" :to="settingsPath">模拟任务 →</RouterLink>
  </section>
</template>

<style scoped>
.batch-bar {
  display: flex;
  align-items: center;
  gap: 8px 12px;
  flex-wrap: wrap;
  margin: 0 0 14px;
  padding: 9px 14px;
  color: var(--ink-secondary);
  font-size: 13px;
}

.batch-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  max-width: 100%;
  font-weight: 590;
  color: var(--ink-primary);
}

.batch-title {
  color: var(--ink-secondary);
  font-weight: 560;
}

.batch-bar select {
  font: inherit;
  color: var(--ink-primary);
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(0, 0, 0, 0.1);
  border-radius: var(--radius-pill);
  padding: 5px 12px;
  min-width: 0;
  outline: none;
  transition: border-color 180ms ease-out, box-shadow 180ms ease-out;
}

.batch-bar select:focus-visible {
  border-color: var(--apple-blue);
  box-shadow: 0 0 0 3px rgba(0, 122, 255, 0.2);
}

.batch-action {
  font: inherit;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-primary);
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid rgba(0, 0, 0, 0.09);
  border-radius: var(--radius-pill);
  padding: 5px 12px;
  cursor: pointer;
}

.batch-action:hover {
  background: #ffffff;
  border-color: rgba(0, 122, 255, 0.28);
  color: var(--apple-blue);
}

.batch-indicator {
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  background: var(--surface-blue-tint);
  color: var(--apple-blue-deep);
  font-weight: 600;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.batch-status {
  color: var(--ink-muted);
  font-size: 12.5px;
}

.batch-alert {
  color: var(--apple-red);
  font-weight: 560;
  font-size: 12.5px;
}

.batch-link {
  margin-left: auto;
  color: var(--apple-blue);
  text-decoration: none;
  font-weight: 600;
  font-size: 12.5px;
  padding: 4px 10px;
  border-radius: var(--radius-pill);
  transition: background-color 180ms ease-out;
}

.batch-link:hover {
  background: var(--surface-blue-tint);
}
</style>
