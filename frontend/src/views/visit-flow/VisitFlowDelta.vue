<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { buildFlowGraph, flowPathCode, type FlowPath } from '../../visitFlow/deltaModel';
import { layoutFlowGraph } from '../../visitFlow/deltaLayout';
import { labels } from '../../visitFlow/flow';
import { pipeColor } from '../../visitFlow/pipeColor';

const props = defineProps<{
  paths: readonly FlowPath[];
  prefix: readonly string[];
  mainKey?: string;
  selectedKey?: string;
  detail?: boolean;
}>();
const emit = defineEmits<{ select: [key: string] }>();
const paused = defineModel<boolean>('paused', { required: true });
const scrollRegion = ref<HTMLElement | null>(null);
const width = ref(940);
const reducedMotion = ref(false);
let resizeObserver: ResizeObserver | undefined;
let motionPreference: MediaQueryList | undefined;

const number = new Intl.NumberFormat('zh-CN');
const graph = computed(() => buildFlowGraph(props.paths, props.prefix));
const layout = computed(() => layoutFlowGraph(graph.value, { width: width.value, height: 330 }, props.detail));
const playing = computed(() => !paused.value && !reducedMotion.value && layout.value.links.length > 0);
const byKey = computed(() => new Map(props.paths.map(path => [path.key, path])));
const pipes = computed(() => layout.value.pipes.map(pipe => {
  const path = byKey.value.get(pipe.key)!;
  return {
    ...pipe,
    code: flowPathCode(path),
    color: pipeColor(path.path[0]),
    title: `${flowPathCode(path)} · ${path.path.map(id => labels[id] ?? id).join(' → ')} · ${number.format(path.count)} 次`,
    selected: path.key === props.selectedKey,
    primary: path.key === props.mainKey,
  };
}).sort((a, b) =>
  Number(a.selected) - Number(b.selected) || Number(a.primary) - Number(b.primary) || a.width - b.width,
));
const lastStep = computed(() => layout.value.stages[layout.value.stages.length - 1]?.step ?? graph.value.startStep);
const labelSide = (step: number) => {
  if (props.detail) return 0;
  return step === graph.value.startStep ? -1 : step === lastStep.value ? 1 : 0;
};
const sharedNode = computed(() => layout.value.nodes.find(node =>
  node.step > graph.value.startStep && node.laneCount > 1,
));

function syncMotionPreference() {
  reducedMotion.value = motionPreference?.matches ?? false;
}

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
  resizeObserver?.disconnect();
  motionPreference?.removeEventListener('change', syncMotionPreference);
});
</script>

<template>
  <div class="delta">
    <div class="delta-toolbar">
      <slot name="scope" />
      <div class="delta-actions">
        <slot name="actions" />
        <button
          class="delta-play"
          type="button"
          :disabled="reducedMotion || !layout.links.length"
          :aria-describedby="reducedMotion ? 'flow-motion-preference' : undefined"
          @click="paused = !paused"
        >{{ playing ? '暂停水流' : '播放水流' }}</button>
        <span v-if="reducedMotion" id="flow-motion-preference" class="motion-note">系统已启用减少动态效果</span>
      </div>
    </div>

    <div class="delta-surface">
      <div
        ref="scrollRegion"
        class="delta-scroll"
        role="region"
        aria-label="汇流地图，可滚动查看完整画布"
        tabindex="0"
      >
        <div v-if="!layout.nodes.length" class="delta-empty">当前范围暂无访问路径</div>
        <svg
          v-else
          id="visit-flow-chart"
          class="delta-chart"
          :width="layout.width"
          :height="layout.height"
          :viewBox="`0 0 ${layout.width} ${layout.height}`"
          role="img"
          aria-label="各入口用不同颜色标识，每条管道宽度对应访问次数。可用定位路径选择管道。"
        >
          <g v-for="stage in layout.stages" :key="stage.step" class="stage-labels">
            <line :x1="stage.x" y1="38" :x2="stage.x" :y2="layout.height - 17" />
            <text :x="stage.x" y="27">{{ stage.step === 0 ? '外部入口' : `第 ${stage.step} 步` }}</text>
          </g>
          <rect
            v-for="node in layout.nodes"
            :key="node.key"
            class="node-box"
            :x="node.x" :y="node.y" :width="node.width" :height="node.height"
            rx="4"
          />
          <g
            v-for="pipe in pipes"
            :key="pipe.key"
            :data-flow-pipe="pipe.code"
            :data-selected="pipe.selected"
            :style="{ '--pipe-color': pipe.color }"
          >
            <path
              v-for="link in pipe.links"
              :key="link.key"
              class="pipe-cut"
              :d="link.center"
              :stroke-width="pipe.width + (detail ? 4 : pipe.selected ? 3.6 : 1.15)"
            />
            <path
              class="ribbon"
              :class="{ primary: pipe.primary, selected: pipe.selected }"
              :d="pipe.center"
              :stroke-width="pipe.width"
              @click="emit('select', pipe.key)"
            ><title>{{ pipe.title }}</title></path>
            <path
              v-if="playing || pipe.selected"
              class="water-texture"
              :class="{ flowing: playing, emphasized: pipe.selected }"
              :d="pipe.center"
              :stroke-width="Math.min(pipe.selected ? 2.6 : 2.1, pipe.width * .55)"
              aria-hidden="true"
            />
          </g>
          <g v-for="node in layout.nodes" :key="node.key" class="node-label">
            <text
              :x="node.x + node.width / 2 + labelSide(node.step) * (node.width / 2 + 8)"
              :y="labelSide(node.step) ? node.y + node.height / 2 - 3 : node.y - 7"
              :text-anchor="labelSide(node.step) === -1 ? 'end' : labelSide(node.step) === 1 ? 'start' : 'middle'"
              class="node-name"
              :style="{ fill: node.step === 0 ? pipeColor(node.id) : undefined }"
            >
              {{ labels[node.id] ?? node.id }}
              <tspan v-if="detail && !labelSide(node.step)" class="node-count"> · {{ number.format(node.count) }} 次</tspan>
              <tspan
                v-if="labelSide(node.step)"
                :x="node.x + node.width / 2 + labelSide(node.step) * (node.width / 2 + 8)"
                dy="15"
                class="node-count"
              >{{ number.format(node.count) }} 次</tspan>
            </text>
          </g>
          <g v-if="detail" class="pipe-identities" aria-hidden="true">
            <g v-for="pipe in pipes" :key="pipe.key" :fill="pipe.color">
              <text :x="pipe.start.x - 8" :y="pipe.start.y + 4" text-anchor="end">{{ pipe.code }}</text>
              <text :x="pipe.end.x + 8" :y="pipe.end.y + 4">{{ pipe.code }}</text>
            </g>
            <text
              v-if="sharedNode"
              class="detail-guide"
              :x="sharedNode.x + sharedNode.width / 2" :y="sharedNode.y - 31"
            >共用节点 · 各走一槽</text>
          </g>
        </svg>
      </div>
      <div class="delta-legend" aria-label="流向图图例">
        <span><i class="width-mark"></i>粗细表示访问次数</span>
        <span><i class="cross-mark"></i>交叉处留白</span>
        <span><i class="lane-mark"></i>共享节点内分道</span>
        <span v-if="layout.width > width" class="scroll-hint">左右滑动查看完整画布 →</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.delta { min-width: 0; }
.delta-toolbar, .delta-actions, .delta-legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 14px;
}
.delta-toolbar { justify-content: space-between; margin-bottom: 11px; }
.delta-play {
  padding: 7px 10px;
  border: 1px solid var(--flow-line);
  border-radius: 7px;
  background: #fff;
  color: var(--flow-ink);
  font: inherit;
  font-size: 13px;
  cursor: pointer;
}
.delta-play:hover:not(:disabled) { background: #eaf5f2; color: var(--flow-accent); }
.delta-play:disabled { color: var(--flow-muted); cursor: default; }
.motion-note { font-size: 12px; color: var(--flow-muted); }
.delta-surface { border: 1px solid var(--flow-line); border-radius: 12px; background: #fff; overflow: hidden; }
.delta-scroll { overflow-x: auto; }
.delta-scroll:focus-visible { outline: 2px solid var(--flow-accent); outline-offset: -2px; }
.delta-chart { display: block; max-width: none; }
.delta-empty { min-height: 200px; display: grid; place-items: center; color: var(--flow-muted); }
.stage-labels line { stroke: #dbe6ed; stroke-dasharray: 3 5; }
.stage-labels text { fill: var(--flow-muted); font-size: 13px; font-weight: 650; text-anchor: middle; }
.node-box { fill: #edf5f8; stroke: #d6e5ed; }
.pipe-cut, .ribbon, .water-texture { fill: none; }
.pipe-cut { stroke: #fff; pointer-events: none; }
.ribbon { stroke: var(--pipe-color); stroke-opacity: .67; cursor: pointer; }
.ribbon.primary { stroke-opacity: .94; }
.ribbon.selected, .ribbon:hover { stroke-opacity: 1; }
.water-texture {
  pointer-events: none;
  stroke: #f1fff8;
  stroke-opacity: .64;
  stroke-linecap: round;
  stroke-dasharray: 5 13;
}
.water-texture.emphasized { stroke-opacity: .97; }
.water-texture.flowing { animation: stream 1.45s linear infinite; }
@keyframes stream {
  from { stroke-dashoffset: 0; }
  to { stroke-dashoffset: -36; }
}
.node-label, .pipe-identities { pointer-events: none; }
.node-label text, .pipe-identities text {
  paint-order: stroke fill;
  stroke: #fff;
  stroke-width: 4px;
  stroke-linejoin: round;
}
.node-name { fill: var(--flow-ink); font-size: 12px; font-weight: 650; }
.node-count { fill: var(--flow-muted); font-size: 11px; font-weight: 400; }
.pipe-identities { font-size: 11px; font-weight: 750; }
.detail-guide { fill: var(--flow-accent); text-anchor: middle; }
.delta-legend { padding: 9px 12px; border-top: 1px solid var(--flow-line); color: var(--flow-muted); font-size: 12px; }
.delta-legend span { display: flex; align-items: center; gap: 6px; }
.delta-legend i { width: 17px; height: 6px; border-radius: 2px; }
.width-mark { background: #397f71; }
.delta-legend .cross-mark { height: 10px; background: linear-gradient(128deg, #52938a 25%, #fff 25% 42%, #6495c1 42% 58%, #fff 58% 75%, #52938a 75%); }
.delta-legend .lane-mark { height: 10px; background: linear-gradient(#52938a 33%, transparent 33% 67%, #397fba 67%); }
.scroll-hint { margin-left: auto; }
@media (prefers-reduced-motion: reduce) {
  .water-texture.flowing { animation: none; }
}
</style>
