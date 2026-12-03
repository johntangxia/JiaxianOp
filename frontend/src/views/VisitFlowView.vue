<script setup lang="ts">
import { computed, nextTick, ref } from 'vue';
import VisitFlowDelta from './visit-flow/VisitFlowDelta.vue';
import { buildFlowGraph, rankFlowPaths } from '../visitFlow/deltaModel';
import {
  backFlowScope,
  canDrillFlowPath,
  enterFlowScope,
  initialFlowNavigation,
  OTHER_PAGE_SIZE,
} from '../visitFlow/deltaNavigation';
import { demoVisits, labels } from '../visitFlow/flow';

const navigation = ref(initialFlowNavigation());
const motionPaused = ref(false);
const mapHeading = ref<HTMLHeadingElement | null>(null);
const otherToggle = ref<HTMLButtonElement | null>(null);
const ranking = computed(() => rankFlowPaths(demoVisits, navigation.value.prefix));
const mainKey = computed(() => ranking.value.top[0]?.key);
const selected = computed(() => {
  const key = navigation.value.selectedKey;
  const { top, other } = ranking.value;
  return top.find(row => row.key === key) ?? other.find(row => row.key === key) ?? top[0];
});
const selectedKey = computed(() => selected.value?.key);
const extraKey = computed(() => ranking.value.other.find(row => row.key === selectedKey.value)?.key);
const graph = computed(() => buildFlowGraph(ranking.value, navigation.value.prefix, extraKey.value));
const scopeKey = computed(() => JSON.stringify(navigation.value.prefix));
const canDrill = computed(() => !!selected.value && canDrillFlowPath(demoVisits, selected.value));
const isDrilled = computed(() => navigation.value.history.length > 0);
const count = new Intl.NumberFormat('zh-CN');
const pathText = (path: readonly string[]) => path.map(id => labels[id] ?? id).join(' → ');
const percent = (value: number) => ranking.value.total ? (100 * value / ranking.value.total).toFixed(1) + '%' : '—';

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
  void focusMap();
}

function back() {
  navigation.value = backFlowScope(navigation.value);
  void focusMap();
}

function reset() {
  navigation.value = initialFlowNavigation();
  void focusMap();
}

async function showMorePaths() {
  const nextIndex = navigation.value.otherLimit;
  navigation.value.otherLimit += OTHER_PAGE_SIZE;
  await nextTick();
  const items = otherToggle.value?.closest('.other-section')?.querySelectorAll<HTMLButtonElement>('.other-path');
  items?.[nextIndex]?.focus();
}
</script>

<template>
  <div class="visit-flow-page">
    <header class="flow-heading">
      <div>
        <h1>入口与去向汇流</h1>
        <p>全站访问流向</p>
      </div>
      <span class="demo-badge">模拟演示</span>
    </header>

    <section class="flow-panel" aria-labelledby="flow-map-heading">
      <header class="flow-scope">
        <div class="scope-text">
          <h2 id="flow-map-heading" ref="mapHeading" tabindex="-1">
            {{ isDrilled ? '所选路径的后续流向' : '全站热门路径' }}
          </h2>
          <p v-if="isDrilled" class="scope-prefix">{{ pathText(navigation.prefix) }}</p>
          <p><strong>{{ count.format(ranking.total) }} 次</strong>
            <span> · {{ isDrilled ? '后续最多 3 步' : '外部入口 + 站内最多 3 步' }}</span>
          </p>
        </div>
        <div v-if="isDrilled" class="navigation-actions">
          <button type="button" @click="back">← 返回上一级</button>
          <button type="button" @click="reset">回到外部入口</button>
        </div>
      </header>

      <VisitFlowDelta
        :key="scopeKey"
        v-model:paused="motionPaused"
        :graph="graph"
        :main-key="mainKey"
        :selected-key="selectedKey"
        @select="select"
      />

      <div v-if="selected" class="flow-summary">
        <div class="coverage">
          <strong>TOP {{ ranking.top.length }} · {{ count.format(ranking.topCount) }} 次</strong>
          <span>占当前范围 {{ percent(ranking.topCount) }}</span>
          <span v-if="extraKey" class="extra-label">另显示 1 条其他路径</span>
        </div>
        <div class="path-detail">
          <div class="selection" aria-live="polite">
            <span class="path-kind">{{ selected.key === mainKey ? '主管道' : '所选路径' }}</span>
            <strong class="selected-path">{{ pathText(selected.path) }}</strong>
            <span class="selection-figures">{{ count.format(selected.count) }} 次 · {{ percent(selected.count) }}</span>
          </div>
          <button v-if="canDrill" class="drill-button" type="button" @click="drill">下钻 →</button>
          <span v-else class="end-note">无后续步骤</span>
        </div>
        <div class="path-options" role="group" aria-label="TOP 路径">
          <span>选择路径</span>
          <button
            v-for="(row, index) in ranking.top"
            :key="row.key"
            type="button"
            :aria-label="`路径 ${index + 1}，${pathText(row.path)}，${count.format(row.count)} 次`"
            :aria-pressed="row.key === selectedKey"
            :title="pathText(row.path)"
            @click="select(row.key)"
          >
            <strong>{{ index + 1 }}</strong><span>{{ count.format(row.count) }} 次</span>
          </button>
        </div>
      </div>

      <div v-if="ranking.other.length" class="other-section">
        <button
          ref="otherToggle"
          class="other-toggle"
          type="button"
          :aria-expanded="navigation.otherOpen"
          aria-controls="other-flow-paths"
          @click="navigation.otherOpen = !navigation.otherOpen"
        >
          <span>{{ navigation.otherOpen ? '收起其他路径' : '展开其他路径' }} <span aria-hidden="true">{{ navigation.otherOpen ? '⌃' : '⌄' }}</span></span>
          <span>{{ count.format(ranking.other.length) }} 条 · {{ count.format(ranking.otherCount) }} 次 · {{ percent(ranking.otherCount) }}</span>
        </button>
        <div v-show="navigation.otherOpen" id="other-flow-paths" class="other-list">
          <ol :start="ranking.top.length + 1">
            <li v-for="row in ranking.other.slice(0, navigation.otherLimit)" :key="row.key">
              <button class="other-path" type="button" :aria-pressed="row.key === selectedKey" @click="select(row.key)">
                <span>{{ pathText(row.path) }}</span>
                <strong>{{ count.format(row.count) }} 次 · {{ percent(row.count) }}</strong>
              </button>
            </li>
          </ol>
          <button v-if="navigation.otherLimit < ranking.other.length" type="button" @click="showMorePaths">
            查看更多路径（还有 {{ ranking.other.length - navigation.otherLimit }} 条）
          </button>
        </div>
      </div>
    </section>

    <p class="flow-footnote">入口占比采用参考数值，其中 3.4% 的来源待确认。站内路径为合成演示，真实来源、访问会话与 30 分钟无行为规则尚未接入。</p>
  </div>
</template>

<style scoped>
.visit-flow-page {
  --flow-ink: #153a34;
  --flow-muted: #4b6862;
  --flow-line: #d5e6e0;
  --flow-accent: #087563;
  color: var(--flow-ink);
  min-width: 0;
}
.flow-heading, .flow-scope, .navigation-actions, .path-detail, .coverage, .selection, .path-options {
  display: flex;
  align-items: center;
  gap: 8px 12px;
  flex-wrap: wrap;
}
.flow-heading, .flow-scope, .path-detail { justify-content: space-between; }
.flow-heading { margin-bottom: 14px; }
.flow-heading h1 { margin: 0; font-size: 25px; }
.flow-heading p { margin: 4px 0 0; font-size: 13px; color: var(--flow-muted); }
.demo-badge {
  border: 1px solid #c2dbd2;
  background: #edf8f4;
  color: #166958;
  border-radius: 16px;
  padding: 4px 10px;
  font-size: 12px;
}
.flow-panel {
  padding: 16px 20px;
  border: 1px solid var(--flow-line);
  border-radius: 12px;
  background: #f1f8f5;
}
.flow-scope { margin-bottom: 15px; }
.flow-scope h2 { margin: 0; font-size: 17px; }
.scope-text p { margin: 5px 0 0; font-size: 13px; color: var(--flow-muted); overflow-wrap: anywhere; }
.scope-text strong { color: var(--flow-ink); }
.flow-panel button {
  border: 1px solid #c6ddd6;
  border-radius: 7px;
  padding: 7px 10px;
  background: #fff;
  color: var(--flow-ink);
  font: inherit;
  font-size: 13px;
  cursor: pointer;
}
.flow-panel button:hover, .flow-panel button[aria-pressed="true"] {
  background: #e0f2ec;
  border-color: #6ab1a0;
}
.flow-panel button:focus-visible { outline: 2px solid var(--flow-accent); outline-offset: 2px; }
.flow-summary { margin-top: 12px; }
.coverage { margin: 0 0 11px; font-size: 13px; color: var(--flow-muted); }
.coverage strong { color: var(--flow-ink); }
.extra-label { color: #166958; border: 1px solid #b9d7ce; border-radius: 12px; padding: 2px 7px; font-size: 12px; }
.path-detail {
  padding: 9px 12px;
  background: #e1f2ec;
  border-radius: 8px;
}
.selection { flex: 1 1 330px; min-width: 0; font-size: 13px; }
.path-kind { color: var(--flow-accent); font-weight: 700; white-space: nowrap; }
.selected-path { flex: 1 1 220px; font-weight: 600; overflow-wrap: anywhere; }
.selection-figures, .end-note { color: var(--flow-muted); white-space: nowrap; font-size: 13px; }
.flow-panel .drill-button { color: var(--flow-accent); font-weight: 600; }
.path-options { padding: 10px 0 0; color: var(--flow-muted); font-size: 13px; }
.path-options button { display: inline-flex; align-items: center; gap: 6px; }
.path-options button strong { color: var(--flow-accent); }
.other-section { margin-top: 14px; }
.flow-panel .other-toggle {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 5px 10px;
  padding: 9px 12px;
}
.other-toggle > span:first-child { font-weight: 650; }
.other-toggle > span:last-child { color: var(--flow-muted); }
.other-list { padding: 6px 0 0; }
.other-list ol { margin: 0 0 8px; padding-left: 27px; color: var(--flow-muted); font-size: 13px; }
.other-list li { padding: 3px 0; }
.flow-panel .other-path {
  width: 100%;
  display: flex;
  justify-content: space-between;
  gap: 4px 12px;
  flex-wrap: wrap;
  text-align: left;
}
.other-path span { overflow-wrap: anywhere; }
.other-path strong { white-space: nowrap; }
.flow-footnote { margin: 12px 0 0; color: var(--flow-muted); font-size: 12px; line-height: 1.7; }
@media (max-width: 680px) {
  .flow-heading h1 { font-size: 22px; }
  .flow-panel { padding: 12px; }
  .flow-panel button { min-height: 40px; }
  .selection { flex-basis: 100%; }
}
</style>
