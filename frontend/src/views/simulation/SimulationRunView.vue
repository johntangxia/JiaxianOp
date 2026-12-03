<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { simulationApi, type SimulationRun } from '../../api/simulation';
import { activityLabels, comparisonPath, runPath, scenarioLabels, settingsPath, sourceLabels, statusLabels } from './settingsModel';
import './simulation.css';

const route = useRoute();
const router = useRouter();
const run = ref<SimulationRun>();
const canOperate = ref(false);
const busy = ref(false);
const error = ref('');
const timer = ref<ReturnType<typeof setTimeout>>();
const rerunKey = ref<string>();
let version = 0;
const id = computed(() => String(route.params.runId));
const processing = computed(() => run.value?.status === 'QUEUED' || run.value?.status === 'RUNNING');
const stageText: Record<string,string> = {
  queued: '等待运行', generating: '生成模拟明细', projecting: '计算看板数据', checking: '核对访问、PV 和积分',
  complete: '核对通过', failed: '运行失败', cancelled: '已取消', archived: '已归档',
};
const boards = [
  { name: '访问流向', path: '/visit-flow' }, { name: '频道驾驶舱', path: '/channels' },
  { name: '创作者分析', path: '/creators' }, { name: '读者分析', path: '/readers' },
  { name: '积分排行榜', path: '/leaderboard' }, { name: '总览看板', path: '/' },
];

const observedActivity = computed(() => {
  const grouped: Record<string,number> = {};
  for (const [key,value] of Object.entries(run.value?.resultSummary?.activities ?? {})) {
    const category = key === 'browse' ? 'detailRecommend' : key === 'comment' ? 'interact' : key;
    grouped[category] = (grouped[category] ?? 0) + value;
  }
  const total = Object.values(grouped).reduce((sum,value) => sum + value,0);
  return { grouped, total };
});
const ratio = (count: number, total: number) => total ? (count * 100 / total).toFixed(1) + '%' : '—';

async function refresh(current = version) {
  clearTimeout(timer.value);
  try {
    const data = await simulationApi.run(id.value);
    if (current !== version) return;
    run.value = data;
    error.value = '';
    if (processing.value) timer.value = setTimeout(() => { void refresh(current); }, 1200);
  } catch (cause) {
    if (current === version) error.value = cause instanceof Error ? cause.message : '无法读取批次';
  }
}

watch(id, () => {
  void simulationApi.catalog().then(row => { canOperate.value = row.canOperate; }).catch(() => {});
  run.value = undefined;
  rerunKey.value = undefined;
  error.value = '';
  void refresh(++version);
}, { immediate: true });

onBeforeUnmount(() => { version++; clearTimeout(timer.value); });

async function action(type: 'rerun' | 'cancel' | 'archive') {
  if (busy.value) return;
  busy.value = true;
  error.value = '';
  try {
    if (type === 'rerun') rerunKey.value ??= crypto.randomUUID();
    const data = await simulationApi.action(id.value,type,type === 'rerun' ? rerunKey.value : undefined);
    if (type === 'rerun') await router.push({ path: runPath(data.runId), query: { baselineRunId: id.value } });
    else await refresh();
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '操作失败，请重试';
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <section class="sim-page">
    <header class="sim-heading">
      <div><p class="sim-caption">运营设置 / 模拟任务</p><h1>模拟批次</h1></div>
      <RouterLink class="sim-button" :to="settingsPath">返回模拟任务</RouterLink>
    </header>
    <p v-if="error" role="alert" class="sim-error">{{ error }}</p>
    <p v-if="!run && !error" role="status">正在读取批次…</p>
    <section v-if="run" class="sim-panel sim-run-detail">
      <div class="sim-row-head"><h2>{{ scenarioLabels[run.config.scenario] }} · {{ run.runId.slice(0,8) }}</h2>
        <span class="sim-badge" :data-status="run.status">{{ statusLabels[run.status] }}</span></div>
      <p role="status">{{ run.cancelRequested && processing ? '正在取消' : stageText[run.stage] }} · {{ run.progress }}%</p>
      <progress :value="run.progress" max="100" aria-label="任务进度" />
      <dl><dt>模拟日期</dt><dd>{{ run.config.from }} 至 {{ run.config.to }}</dd><dt>随机种子</dt><dd>{{ run.config.seed }}</dd>
        <dt>访问配置</dt><dd>{{ run.config.visits }} 次访问 · {{ run.config.members }} 名成员 · {{ run.config.contentCount }} 篇内容</dd></dl>
      <p v-if="run.failureMessage" role="alert" class="sim-error">{{ run.failureMessage }}</p>
      <div v-if="canOperate" class="sim-actions">
        <button v-if="processing" class="sim-button" type="button" :disabled="busy || run.cancelRequested" @click="action('cancel')">取消任务</button>
        <template v-else>
          <button class="sim-button" type="button" :disabled="busy" @click="action('rerun')">按原参数复跑</button>
          <RouterLink class="sim-button" :to="{ path: settingsPath, query: { copy: run.runId } }">复制参数为新任务</RouterLink>
          <button v-if="run.status !== 'ARCHIVED'" class="sim-button" type="button" :disabled="busy" @click="action('archive')">归档批次</button>
        </template>
      </div>
    </section>
    <section v-if="run?.status === 'SUCCEEDED' && run.resultSummary" class="sim-panel">
      <div class="sim-row-head"><h2>结果摘要</h2><span class="sim-badge">全模拟数据</span></div>
      <div class="sim-summary-grid">
        <div><span>访问次数</span><strong>{{ run.resultSummary.visits }}</strong></div>
        <div><span>详情 PV</span><strong>{{ run.resultSummary.pv }}</strong></div>
        <div><span>互动次数</span><strong>{{ run.resultSummary.interactions }}</strong></div>
        <div><span>积分合计</span><strong>{{ run.resultSummary.points }}</strong></div>
      </div>
      <div class="sim-actions">
        <RouterLink v-for="board in boards" :key="board.path" :to="{path: board.path,query: {runId: run.runId}}"
          class="sim-button">{{ board.name }}</RouterLink>
        <RouterLink class="sim-button" :to="{path: comparisonPath, query: {
          baselineRunId: route.query.baselineRunId ?? run.runId,
          variantRunId: route.query.baselineRunId ? run.runId : undefined,
        }}">对比批次</RouterLink>
      </div>
    </section>
    <section v-if="run?.status === 'SUCCEEDED' && run.resultSummary" class="sim-distributions">
      <article class="sim-panel">
        <h2>外部入口分布</h2>
        <table><thead><tr><th>入口</th><th>访问次数</th><th>占访问</th></tr></thead>
          <tbody><tr v-for="(label,key) in sourceLabels" :key="key"><td>{{ label }}</td>
            <td>{{ run.resultSummary.sources[key] ?? 0 }}</td>
            <td>{{ ratio(run.resultSummary.sources[key] ?? 0,run.resultSummary.visits) }}</td>
          </tr></tbody></table>
      </article>
      <article class="sim-panel">
        <h2>站内持续消费</h2>
        <p>共 {{ observedActivity.total }} 次后续行为。</p>
        <table><thead><tr><th>行为</th><th>模拟参考</th><th>生成占比</th></tr></thead>
          <tbody><tr v-for="(label,key) in activityLabels" :key="key"><td>{{ label }}</td>
            <td>{{ run.config.activityWeightsBps[key] / 100 }}%</td>
            <td>{{ ratio(observedActivity.grouped[key] ?? 0,observedActivity.total) }}</td>
          </tr></tbody></table>
      </article>
    </section>
  </section>
</template>
