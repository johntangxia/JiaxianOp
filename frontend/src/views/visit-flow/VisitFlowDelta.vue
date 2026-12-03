<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import type { FlowGraph } from '../../visitFlow/deltaModel';
import { layoutFlowGraph } from '../../visitFlow/deltaLayout';
import { labels } from '../../visitFlow/flow';

const props = defineProps<{
  graph: FlowGraph;
  mainKey?: string;
  selectedKey?: string;
}>();
const emit = defineEmits<{ select: [key: string] }>();
const scrollRegion = ref<HTMLElement | null>(null);
const width = ref(680);
const playing = ref(false);
const reducedMotion = ref(false);
const PLAY_DURATION = 2160;
let stopTimer: ReturnType<typeof setTimeout> | undefined;
let resizeObserver: ResizeObserver | undefined;
let motionPreference: MediaQueryList | undefined;

const countText = new Intl.NumberFormat('zh-CN');
const layout = computed(() => layoutFlowGraph(props.graph, { width: width.value, height: 342 }));
const selectedLinks = computed(() => layout.value.links.filter(link => link.pathKey === props.selectedKey));
const ribbonOrder = computed(() => [
  ...layout.value.links.filter(link => link.pathKey !== props.selectedKey),
  ...selectedLinks.value,
]);
const routeLabels = computed(() => new Map(props.graph.paths.map(row => [
  row.key,
  `${row.path.map(id => labels[id] ?? id).join(' → ')} · ${countText.format(row.count)} 次`,
])));
const activeNodes = computed(() => new Set(selectedLinks.value.flatMap(link => [link.from, link.to])));
const segmentDuration = computed(() => PLAY_DURATION / Math.max(1, selectedLinks.value.length));

function stop() {
  clearTimeout(stopTimer);
  stopTimer = undefined;
  playing.value = false;
}

function play() {
  if (reducedMotion.value || !selectedLinks.value.length) return;
  playing.value = true;
  stopTimer = setTimeout(stop, PLAY_DURATION);
}

function toggle() {
  if (playing.value) stop();
  else play();
}

function syncMotionPreference() {
  reducedMotion.value = motionPreference?.matches ?? false;
  if (reducedMotion.value) stop();
}

watch(() => props.selectedKey, () => {
  stop();
  play();
});

onMounted(() => {
  motionPreference = window.matchMedia('(prefers-reduced-motion: reduce)');
  motionPreference.addEventListener('change', syncMotionPreference);
  syncMotionPreference();
  if (!scrollRegion.value) return;

  resizeObserver = new ResizeObserver(([entry]) => {
    width.value = Math.floor(entry.contentRect.width);
  });
  resizeObserver.observe(scrollRegion.value);
});

onBeforeUnmount(() => {
  stop();
  resizeObserver?.disconnect();
  motionPreference?.removeEventListener('change', syncMotionPreference);
});
</script>

<template>
  <div class="delta">
    <div class="delta-toolbar">
      <div class="delta-legend" aria-label="流向图图例">
        <span><i class="main-mark"></i>流量最大路径</span>
        <span><i class="branch-mark"></i>其他路径</span>
        <span>带宽表示访问次数</span>
      </div>
      <button
        class="delta-play"
        type="button"
        :disabled="reducedMotion || !selectedLinks.length"
        :aria-describedby="reducedMotion ? 'flow-motion-preference' : undefined"
        @click="toggle"
      >
        <span aria-hidden="true">{{ playing ? '■' : '▶' }}</span>
        {{ playing ? '停止水流' : '播放水流' }}
      </button>
      <span v-if="reducedMotion" id="flow-motion-preference" class="motion-note">系统已启用减少动态效果</span>
    </div>
    <div
      ref="scrollRegion"
      class="delta-scroll"
      role="region"
      aria-label="汇流地图，可在窄屏横向滚动"
      tabindex="0"
    >
      <div v-if="!layout.nodes.length" class="delta-empty">当前范围暂无访问路径</div>
      <svg
        v-else
        class="delta-chart"
        :width="layout.width"
        :height="layout.height"
        :viewBox="`0 0 ${layout.width} ${layout.height}`"
        role="img"
        aria-label="访问路径汇流图，流带宽度对应访问次数。请使用下方路径列表通过键盘选择。"
      >
        <g v-for="stage in layout.stages" :key="stage.step" class="stage-labels">
          <line :x1="stage.x" y1="44" :x2="stage.x" :y2="layout.height - 17" />
          <text :x="stage.x" y="28">{{ stage.step === 0 ? '外部入口' : `第 ${stage.step} 步` }}</text>
        </g>
        <path
          v-for="link in ribbonOrder"
          :key="link.key"
          class="ribbon"
          :class="{
            primary: link.pathKey === mainKey,
            selected: link.pathKey === selectedKey,
            quiet: selectedKey && selectedKey !== mainKey && link.pathKey !== selectedKey,
          }"
          :d="link.outline"
          :data-route-key="link.pathKey"
          @click="emit('select', link.pathKey)"
        >
          <title>{{ routeLabels.get(link.pathKey) }}</title>
        </path>
        <path
          v-for="link in selectedLinks"
          :key="`center:${link.key}`"
          class="selected-center"
          :d="link.center"
          :stroke-width="Math.min(2.3, link.width * 0.45)"
        />
        <g v-if="playing" class="water-pulses">
          <path
            v-for="(link, index) in selectedLinks"
            :key="link.key"
            :d="link.center"
            :stroke-width="Math.min(4, link.width * 0.68)"
            pathLength="100"
            :style="{ animationDuration: `${segmentDuration}ms`, animationDelay: `${index * segmentDuration}ms` }"
          />
        </g>
        <g
          v-for="node in layout.nodes"
          :key="node.key"
          class="delta-node"
          :class="{ 'on-route': activeNodes.has(node.key), terminal: node.id === 'end' }"
        >
          <rect :x="node.x" :y="node.y" :width="node.width" :height="node.height" rx="2" />
          <text :x="node.x + node.width / 2" :y="node.y + node.height / 2 - 2" class="node-name">{{ labels[node.id] ?? node.id }}</text>
          <text :x="node.x + node.width / 2" :y="node.y + node.height / 2 + 16" class="node-count">{{ countText.format(node.count) }} 次</text>
        </g>
      </svg>
    </div>
    <p v-if="layout.nodes.length && layout.width > width" class="delta-note scroll-hint">左右滑动查看完整流向 →</p>
    <p class="delta-note">节点次数仅统计图中流带。结束访问停在实际发生的步骤。</p>
  </div>
</template>

<style scoped>
.delta { min-width: 0; }
.delta-toolbar, .delta-legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 16px;
}
.delta-toolbar { justify-content: space-between; margin-bottom: 12px; }
.delta-legend { color: #49635f; font-size: 13px; }
.delta-legend span { display: flex; align-items: center; gap: 6px; }
.delta-legend i { width: 17px; height: 5px; border-radius: 3px; }
.main-mark { background: #147969; }
.branch-mark { background: #89c2b7; }
.delta-play {
  padding: 7px 12px;
  border: 1px solid #c1ddd5;
  border-radius: 7px;
  background: #fff;
  color: #126c5c;
  font: inherit;
  font-size: 13px;
  cursor: pointer;
  white-space: nowrap;
}
.delta-play:hover:not(:disabled) { background: #eaf6f2; }
.delta-play:disabled { color: #586c68; cursor: default; }
.motion-note { font-size: 12px; color: #586c68; }
.delta-scroll {
  overflow-x: auto;
  border: 1px solid #d3e5df;
  border-radius: 12px;
  background: #fff;
}
.delta-chart { display: block; max-width: none; }
.delta-empty { min-height: 200px; display: grid; place-items: center; color: #586c68; }
.delta-note { margin: 9px 0 0; color: #536d68; font-size: 12px; }
.scroll-hint { color: #126c5c; }
.stage-labels line { stroke: #e8f2ee; stroke-dasharray: 3 5; }
.stage-labels text { fill: #486860; font-size: 13px; font-weight: 600; text-anchor: middle; }
.ribbon { fill: #89c2b7; fill-opacity: .79; transition: fill-opacity .18s; cursor: pointer; }
.ribbon.primary { fill: #147969; }
.ribbon.quiet { fill-opacity: .35; }
.ribbon.selected { fill: #238f7d; fill-opacity: .96; }
.ribbon.primary.selected { fill: #147969; }
.ribbon:hover { fill-opacity: 1; }
.selected-center, .water-pulses { pointer-events: none; }
.selected-center { fill: none; stroke: #e2fbf3; stroke-opacity: .83; stroke-dasharray: 5 9; }
.water-pulses path {
  fill: none;
  stroke: #f1fff9;
  stroke-linecap: round;
  stroke-dasharray: 9 91;
  visibility: hidden;
  animation-name: travel;
  animation-timing-function: linear;
}
@keyframes travel {
  from { stroke-dashoffset: 10; visibility: visible; }
  to { stroke-dashoffset: -90; visibility: visible; }
}
.delta-node { pointer-events: none; }
.delta-node rect { fill: #72a89d; }
.delta-node.on-route rect { fill: #126c5c; }
.delta-node.terminal rect { fill: #6d817c; }
.delta-node text {
  fill: #183936;
  text-anchor: middle;
  stroke: #fff;
  stroke-width: 5px;
  stroke-linejoin: round;
  paint-order: stroke fill;
}
.node-name { font-size: 13px; font-weight: 650; }
.delta-node .node-count { font-size: 12px; fill: #385852; }
@media (prefers-reduced-motion: reduce) {
  .ribbon { transition: none; }
  .water-pulses path { animation: none; }
}
</style>
