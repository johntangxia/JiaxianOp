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
  <section class="batch-bar" aria-label="看板数据范围">
    <label>数据范围
      <select aria-label="模拟批次" :value="currentId" :disabled="loading" @change="change(($event.target as HTMLSelectElement).value)">
        <option value="">默认 Demo</option>
        <option v-if="currentId && !runs.some(row => row.runId === currentId)" :value="currentId">当前批次</option>
        <option v-for="row in runs" :key="row.runId" :value="row.runId">{{ scenarioLabels[row.config.scenario] }} · {{ row.runId.slice(0,8) }}</option>
      </select>
    </label>
    <span v-if="activeSimulation" class="batch-indicator">模拟批次 · {{ activeSimulation.config.from }} 至 {{ activeSimulation.config.to }}</span>
    <span v-if="loading && currentId" role="status">正在加载模拟批次…</span>
    <span v-if="problem" role="alert">{{ problem }}</span>
    <button v-if="problem" type="button" class="batch-action" @click="load(currentId)">重试</button>
    <button v-if="currentId" type="button" class="batch-action" @click="change('')">退出批次</button>
    <RouterLink v-if="activeSimulation" :to="runPath(activeSimulation.runId)">批次详情</RouterLink>
    <RouterLink v-else :to="settingsPath">模拟任务</RouterLink>
  </section>
</template>

<style scoped>
.batch-bar{display:flex;align-items:center;gap:7px 12px;flex-wrap:wrap;margin:0 0 12px;border:1px solid #dce6ef;padding:8px 11px;background:#fff;border-radius:8px;color:#38546d;font-size:13px}
.batch-bar label{display:flex;align-items:center;gap:7px;max-width:100%}
.batch-bar select,.batch-action{font:inherit;color:inherit;background:#f8fbfe;border:1px solid #d1ddeb;border-radius:5px;padding:5px;min-width:0}
.batch-action{cursor:pointer}
.batch-indicator{padding:3px 7px;border-radius:10px;background:#e9f3ff;color:#244f81}
.batch-bar a{color:#245689}
</style>
