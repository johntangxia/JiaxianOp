<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue';
import VisitFlowDelta from './visit-flow/VisitFlowDelta.vue';
import { flowPathCode, rankFlowPaths, selectDetailPaths } from '../visitFlow/deltaModel';
import {
  backFlowScope,
  canDrillFlowPath,
  enterFlowScope,
  initialFlowNavigation,
} from '../visitFlow/deltaNavigation';
import { communityGet } from '../api/community';
import { viewer } from '../community/state';
import { activeSimulation, simulationDates, simulationRunQuery } from '../simulation/runScope';
import { demoVisits, labels, type Visit } from '../visitFlow/flow';
import { pipeColor } from '../visitFlow/pipeColor';

const navigation = ref(initialFlowNavigation());
const motionPaused = ref(false);
const mapHeading = ref<HTMLHeadingElement | null>(null);
const usingCommunity = computed(() => viewer.value?.available === true);
const sourcedVisits = ref<Visit[]>([]);
const loading = ref(false);
const problem = ref('');
const day = (date: Date) => new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Shanghai', dateStyle: 'short' }).format(date);
const from = ref(simulationDates()?.from ?? day(new Date(Date.now() - 6 * 86400000)));
const to = ref(simulationDates()?.to ?? day(new Date()));
let request = 0;
async function loadPaths() {
  const key = ++request;
  if (!usingCommunity.value) return;
  loading.value = true;
  problem.value = '';
  sourcedVisits.value = [];
  try {
    const response = await communityGet<{ visits: Visit[] }>('/operations/visit-flow', { from: from.value, to: to.value,
      prefix: navigation.value.prefix.length ? navigation.value.prefix.join(',') : undefined });
    if (key === request) sourcedVisits.value = response.visits;
  } catch (error) {
    if (key === request) problem.value = error instanceof Error ? error.message : '访问流向加载失败';
  } finally {
    if (key === request) loading.value = false;
  }
}
watch([usingCommunity, from, to], () => {
  navigation.value = initialFlowNavigation();
  if (from.value && to.value) void loadPaths();
}, { immediate: true });
const visits = computed(() => usingCommunity.value ? sourcedVisits.value : demoVisits);
const ranking = computed(() => rankFlowPaths(visits.value, navigation.value.prefix));
const mainKey = computed(() => ranking.value.paths[0]?.key);
const selected = computed(() =>
  ranking.value.paths.find(row => row.key === navigation.value.selectedKey) ?? ranking.value.paths[0],
);
const visiblePaths = computed(() => navigation.value.detailOpen && selected.value
  ? selectDetailPaths(ranking.value.paths, selected.value, Math.max(0, navigation.value.prefix.length - 1))
  : ranking.value.paths,
);
const scopeKey = computed(() => JSON.stringify(navigation.value.prefix));
const canDrill = computed(() => !!selected.value && canDrillFlowPath(visits.value, selected.value));
const isDrilled = computed(() => navigation.value.history.length > 0);
const sourceCount = computed(() => new Set(ranking.value.paths.map(path => path.path[0])).size);
const count = new Intl.NumberFormat('zh-CN');
const pathText = (path: readonly string[]) => path.map(id => labels[id] ?? id).join(' → ');
const percent = (value: number) => ranking.value.total ? (100 * value / ranking.value.total).toFixed(1) + '%' : '—';

interface Destination { step: number; channelId: number; channel: string; contentId: number | null; title: string | null; visits: number }
const destinations = ref<Destination[]>([]);
const destinationLoading = ref(false);
const destinationError = ref('');
const showingDestinations = computed(() => activeSimulation.value && (isDrilled.value || navigation.value.detailOpen));
watch([showingDestinations, selected, from, to], async (_, __, onCleanup) => {
  let current = true;
  onCleanup(() => { current = false; });
  destinations.value = [];
  destinationError.value = '';
  destinationLoading.value = false;
  if (!showingDestinations.value || !selected.value) return;
  destinationLoading.value = true;
  try {
    const rows = await communityGet<Destination[]>('/operations/visit-flow/destinations', {
      from: from.value, to: to.value, prefix: selected.value.path.join(','),
    });
    if (current) destinations.value = rows;
  } catch (error) {
    if (current) destinationError.value = error instanceof Error ? error.message : '无法读取去向';
  } finally {
    if (current) destinationLoading.value = false;
  }
});

function select(key: string) {
  navigation.value.selectedKey = key;
}

async function focusMap() {
  await nextTick();
  mapHeading.value?.focus();
}

function drill() {
  if (!selected.value || !canDrill.value) return;
  navigation.value = enterFlowScope(navigation.value, selected.value);
  void loadPaths();
  void focusMap();
}

function back() {
  navigation.value = backFlowScope(navigation.value);
  void loadPaths();
  void focusMap();
}

function reset() {
  navigation.value = initialFlowNavigation();
  void loadPaths();
  void focusMap();
}
</script>

<template>
  <div class="visit-flow-page">
    <header class="flow-heading">
      <div>
        <p>流量分析 / 访问流向{{ isDrilled ? ' / 路径下钻' : '' }}</p>
        <h1 ref="mapHeading" tabindex="-1">{{ isDrilled ? '所选路径的后续流向' : '全量路径流向' }}</h1>
      </div>
      <span class="demo-badge">{{ activeSimulation ? '模拟批次' : usingCommunity ? (viewer?.demo ? '社区 Demo · 实际访问' : '社区实际访问') : '模拟演示' }}</span>
    </header>

    <div v-if="usingCommunity" class="flow-period">
      <label>起始日期 <input v-model="from" type="date" :max="to" /></label>
      <label>结束日期 <input v-model="to" type="date" :min="from" /></label>
      <button type="button" @click="loadPaths">刷新</button>
    </div>
    <p v-if="loading" role="status">正在加载访问流向…</p>
    <p v-else-if="problem" role="alert">{{ problem }}</p>
    <p v-else-if="usingCommunity && !ranking.total" role="status">所选日期内还没有社区访问记录。</p>

    <div v-if="isDrilled" class="scope-navigation">
      <p>{{ pathText(navigation.prefix) }}</p>
      <div class="navigation-actions">
        <button type="button" @click="back">← 返回上一级</button>
        <button type="button" @click="reset">回到外部入口</button>
      </div>
    </div>

    <VisitFlowDelta
      v-if="!usingCommunity || (!loading && !problem && ranking.total)"
      :key="scopeKey"
      v-model:paused="motionPaused"
      :paths="visiblePaths"
      :prefix="navigation.prefix"
      :detail="navigation.detailOpen"
      :main-key="mainKey"
      :selected-key="selected?.key"
      @select="select"
    >
      <template #scope>
        <div class="scope-stats" aria-live="polite">
          <strong>{{ count.format(ranking.total) }} 次访问</strong>
          <span v-if="navigation.detailOpen">局部放大 · {{ visiblePaths.length }} 条路径（全图 {{ ranking.paths.length }} 条）</span>
          <span v-else>{{ isDrilled ? '' : `${sourceCount} 个入口 · ` }}{{ ranking.paths.length }} 条路径 · {{ isDrilled ? '后续最多 3 步' : '站内最多 3 步' }}</span>
        </div>
      </template>
      <template #actions>
        <button
          v-if="selected"
          class="detail-toggle"
          type="button"
          :aria-pressed="navigation.detailOpen"
          aria-controls="visit-flow-chart"
          @click="navigation.detailOpen = !navigation.detailOpen"
        >{{ navigation.detailOpen ? '返回全量地图' : '查看节点细节 ↗' }}</button>
      </template>
    </VisitFlowDelta>

    <section v-if="selected" class="path-detail" aria-label="选中路径">
      <div class="selection" aria-live="polite">
        <span class="path-code" :style="{ backgroundColor: pipeColor(selected.path[0]) }">
          {{ flowPathCode(selected) }}{{ selected.key === mainKey ? ' · 主管道' : '' }}
        </span>
        <strong class="selected-path">{{ pathText(selected.path) }}</strong>
        <span class="selection-figures">{{ count.format(selected.count) }} 次 · {{ percent(selected.count) }}</span>
      </div>
      <div class="path-actions">
        <label class="path-choice">
          <span>定位路径</span>
          <select :value="selected.key" @change="select(($event.target as HTMLSelectElement).value)">
            <option v-for="row in ranking.paths" :key="row.key" :value="row.key">
              {{ flowPathCode(row) }} · {{ pathText(row.path) }} · {{ count.format(row.count) }} 次
            </option>
          </select>
        </label>
        <button v-if="canDrill" class="drill-button" type="button" @click="drill">下钻 →</button>
        <span v-else class="end-note">无后续步骤</span>
      </div>
    </section>

    <section v-if="showingDestinations" class="flow-destinations">
      <h2>当前路径的频道与内容去向</h2>
      <p v-if="destinationLoading" role="status">正在读取去向…</p>
      <p v-else-if="destinationError" role="alert">{{ destinationError }}</p>
      <p v-else-if="!destinations.length">当前路径暂无可展开的频道或内容。</p>
      <table v-else>
        <thead><tr><th scope="col">步骤</th><th scope="col">去向</th><th scope="col">访问次数</th></tr></thead>
        <tbody>
          <tr v-for="row in destinations" :key="`${row.step}:${row.channelId}:${row.contentId}`">
            <td>第 {{ row.step }} 步</td>
            <td><RouterLink :to="{ path: row.contentId ? '/contents/' + row.contentId : '/channels/' + row.channelId, query: { from, to, ...simulationRunQuery() } }">{{ row.title ?? row.channel }}</RouterLink>
              <small v-if="row.title">{{ row.channel }}</small></td>
            <td>{{ count.format(row.visits) }}</td>
          </tr>
        </tbody>
      </table>
    </section>
    <p v-if="activeSimulation" class="flow-footnote">模拟会话按开始日期和上海时区统计。管道粗细采用访问次数，站内持续消费采用后续行为次数。</p>
    <p v-else-if="usingCommunity" class="flow-footnote">按访问开始日期和上海时区统计。连续 30 分钟无行为后产生新访问，已结束的访问以「结束访问」标记。各管道按所选日期内的访问次数绘制。</p>
    <p v-else class="flow-footnote">入口占比采用参考数值，其中 3.4% 的来源待确认。站内路径为合成演示，真实来源、访问会话与 30 分钟无行为规则尚未接入。</p>
  </div>
</template>

<style scoped>
.visit-flow-page {
  --flow-ink: #172b42;
  --flow-muted: #4f6579;
  --flow-line: #d7e3ed;
  --flow-accent: #086d5b;
  color: var(--flow-ink);
  min-width: 0;
}
.flow-heading, .scope-navigation, .navigation-actions, .scope-stats, .selection, .path-actions {
  display: flex;
  align-items: center;
  gap: 8px 12px;
  flex-wrap: wrap;
}
.flow-heading, .scope-navigation, .selection { justify-content: space-between; }
.flow-heading { margin-bottom: 14px; }
.flow-heading h1 { margin: 3px 0 0; font-size: 26px; }
.flow-heading p, .scope-navigation p { margin: 0; font-size: 13px; color: var(--flow-muted); overflow-wrap: anywhere; }
.scope-navigation { margin-bottom: 14px; }
.flow-destinations { margin-top: 12px; border: 1px solid var(--flow-line); border-radius: 8px; padding: 12px; background: white; }
.flow-destinations h2 { font-size: 15px; margin: 0 0 8px; }
.flow-destinations table { width: 100%; text-align: left; border-collapse: collapse; table-layout: fixed; font-size: 13px; }
.flow-destinations th:first-child { width: 75px; }
.flow-destinations th:last-child { width: 75px; }
.flow-destinations td, .flow-destinations th { padding: 6px; border-bottom: 1px solid var(--flow-line); overflow-wrap: anywhere; }
.flow-destinations small { color: var(--flow-muted); margin-left: 8px; }
.flow-period { display: flex; align-items: center; flex-wrap: wrap; gap: 10px 14px; margin-bottom: 14px; }
.flow-period input, .flow-period button { padding: 5px 8px; border: 1px solid var(--flow-line); border-radius: 6px; background: white; color: inherit; }
.demo-badge {
  background: #eaf5f2;
  color: var(--flow-accent);
  border-radius: 16px;
  padding: 4px 10px;
  font-size: 12px;
}
.scope-stats strong { font-size: 15px; }
.scope-stats span { color: var(--flow-muted); font-size: 13px; }
.visit-flow-page button, .path-choice select {
  border: 1px solid var(--flow-line);
  border-radius: 7px;
  padding: 7px 10px;
  background: #fff;
  color: var(--flow-ink);
  font: inherit;
  font-size: 13px;
}
.visit-flow-page button { cursor: pointer; }
.visit-flow-page button:hover, .visit-flow-page button[aria-pressed="true"] { background: #eaf5f2; color: var(--flow-accent); }
.visit-flow-page button:focus-visible, .path-choice select:focus-visible { outline: 2px solid var(--flow-accent); outline-offset: 2px; }
.path-detail {
  margin-top: 11px;
  padding: 10px 12px;
  background: #eaf5f2;
  border: 1px solid #d7e9e4;
  border-radius: 10px;
}
.selection { font-size: 13px; }
.path-code { color: #fff; border-radius: 5px; padding: 3px 7px; font-weight: 700; white-space: nowrap; }
.selected-path { flex: 1 1 220px; font-weight: 650; overflow-wrap: anywhere; }
.selection-figures, .end-note { color: var(--flow-muted); white-space: nowrap; font-size: 13px; }
.path-actions { margin-top: 8px; }
.path-choice { display: flex; gap: 8px; align-items: center; min-width: 0; font-size: 13px; color: var(--flow-muted); }
.path-choice span { white-space: nowrap; }
.path-choice select { width: min(44vw, 480px); text-overflow: ellipsis; }
.visit-flow-page .drill-button { color: var(--flow-accent); font-weight: 650; }
.flow-footnote { margin: 10px 0 0; color: var(--flow-muted); font-size: 12px; line-height: 1.7; }
@media (max-width: 680px) {
  .flow-heading h1 { font-size: 22px; }
  .visit-flow-page button, .path-choice select { min-height: 40px; }
  .path-choice { flex: 1 1 100%; }
  .path-choice select { width: 100%; min-width: 0; }
}
</style>
