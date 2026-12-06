<script setup lang="ts">
import { computed, ref } from 'vue';

interface FrameSlice {
  id: string;
  ts: string;
  pct: number;
  channel: string;
  speaker: string;
  title: string;
  subtitle: string;
  metric: string;
  cited: boolean;
}

const slices = ref<FrameSlice[]>([
  {
    id: 's1',
    ts: '04:12',
    pct: 14,
    channel: '能源',
    speaker: '周明远 · 能源首席',
    title: '200kW 全液冷冷板热流红外实拍帧',
    subtitle: '“单柜冲上 200kW 后，冷板进液 42℃ 仍可把 PUE 压在 1.07，但局部热点需算法配合。”',
    metric: 'PUE 1.07 · 散热冗余 14%',
    cited: false,
  },
  {
    id: 's2',
    ts: '11:38',
    pct: 38,
    channel: '光',
    speaker: '陈景行 · 光网络架构师',
    title: 'DWDM 800G 跨机柜眼图与尾延迟对比帧',
    subtitle: '“把跨机柜 KV-Cache 切到全光直连，P99 尾延迟直接从 142μs 降到 98μs。”',
    metric: 'P99 -31% · 功耗 -28%',
    cited: false,
  },
  {
    id: 's3',
    ts: '19:05',
    pct: 64,
    channel: '制造',
    speaker: '沈知微 · 精密制造工艺师',
    title: '0.35mm 阶梯流道真空钎焊良率剖面帧',
    subtitle: '“实验室 0.25mm 流道量产良率只有 78%，放宽到 0.35mm 即可跃升至 98.6%。”',
    metric: '量产良率 98.6%',
    cited: false,
  },
  {
    id: 's4',
    ts: '26:40',
    pct: 88,
    channel: '计算',
    speaker: '苏婉清 · 昇腾计算专家',
    title: '灵衢 2.0 统一总线万卡通信吞吐帧',
    subtitle: '“消除跨节点拷贝后内存带宽利用率达到 91%，可与液冷限峰形成闭环。”',
    metric: '带宽利用率 91%',
    cited: false,
  },
]);

const activeId = ref('s1');
const showMindmap = ref(true);
const activeSlice = computed(() => slices.value.find((s) => s.id === activeId.value) || slices.value[0]);
const citedCount = computed(() => slices.value.filter((s) => s.cited).length);

function selectSlice(id: string) {
  activeId.value = id;
}

function citeActive() {
  activeSlice.value.cited = true;
}
</script>

<template>
  <section class="f10-studio" data-testid="f10-live-studio">
    <div class="f10-head">
      <div>
        <span class="f10-pill">F10 · 直播与视频 · 思想同传 × 帧级多模态论据切片</span>
        <h2>AI DC 跨五层联合评审回放 · 2 小时浓缩 3 分钟思想图谱</h2>
      </div>
      <div class="f10-head-right">
        <span class="f10-cited-badge" data-testid="f10-cited-count">已引用至提案：{{ citedCount }} 帧</span>
        <button type="button" class="f10-mind-btn" data-testid="f10-btn-mindmap" @click="showMindmap = !showMindmap">
          {{ showMindmap ? '隐藏 3 分钟观点图谱' : '展开 3 分钟观点图谱' }}
        </button>
      </div>
    </div>

    <div class="f10-player">
      <div class="f10-screen">
        <div class="f10-screen-top">
          <span class="f10-live-chip">● 实测回放 · {{ activeSlice.ts }} / 30:00</span>
          <span class="f10-ch-chip">{{ activeSlice.channel }}频道 · {{ activeSlice.speaker }}</span>
        </div>
        <div class="f10-frame-focus">
          <div class="f10-frame-metric">{{ activeSlice.metric }}</div>
          <h3>{{ activeSlice.title }}</h3>
          <p class="f10-subtitle">「思想同传」{{ activeSlice.subtitle }}</p>
        </div>
        <div class="f10-scrub">
          <div class="f10-scrub-track">
            <div class="f10-scrub-fill" :style="{ width: `${activeSlice.pct}%` }" />
            <button
              v-for="s in slices"
              :key="s.id"
              type="button"
              class="f10-marker"
              :class="{ active: s.id === activeId }"
              :style="{ left: `${s.pct}%` }"
              :title="`${s.ts} ${s.title}`"
              @click="selectSlice(s.id)"
            />
          </div>
          <button
            type="button"
            class="f10-cite-btn"
            data-testid="f10-btn-cite"
            @click="citeActive"
          >
            {{ activeSlice.cited ? '已插入联合提案引用 ✓' : '📎 一键拖入提案引用' }}
          </button>
        </div>
      </div>

      <aside v-if="showMindmap" class="f10-slices" data-testid="f10-slices-list">
        <div class="f10-slices-title">秒级帧论据卡（点击秒跳对应画面）</div>
        <button
          v-for="s in slices"
          :key="s.id"
          type="button"
          class="f10-slice-card"
          :class="{ active: s.id === activeId }"
          :data-testid="`f10-slice-${s.id}`"
          @click="selectSlice(s.id)"
        >
          <div class="f10-slice-top">
            <span class="f10-ts">{{ s.ts }}</span>
            <span class="f10-s-ch">{{ s.channel }}</span>
            <span v-if="s.cited" class="f10-s-cited">已引用 ✓</span>
          </div>
          <strong>{{ s.title }}</strong>
          <small>{{ s.metric }}</small>
        </button>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.f10-studio {
  margin-bottom: 18px;
  padding: 16px;
  border-radius: 20px;
  background: linear-gradient(155deg, rgba(255, 255, 255, 0.94), rgba(235, 245, 255, 0.88));
  border: 1px solid rgba(0, 122, 255, 0.22);
  box-shadow: 0 14px 32px -18px rgba(0, 81, 213, 0.25);
}
.f10-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.f10-pill {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  color: #0051d5;
  background: rgba(0, 122, 255, 0.12);
  padding: 3px 9px;
  border-radius: 999px;
  margin-bottom: 5px;
}
.f10-head h2 { margin: 0; font-size: 17px; color: #0f172a; }
.f10-head-right { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.f10-cited-badge {
  font-size: 12px;
  font-weight: 700;
  color: #059669;
  background: rgba(16, 185, 129, 0.12);
  padding: 5px 10px;
  border-radius: 999px;
}
.f10-mind-btn {
  padding: 6px 12px;
  border-radius: 999px;
  border: 1px solid rgba(0, 122, 255, 0.28);
  background: #fff;
  color: #0051d5;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.f10-player {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(240px, 1fr);
  gap: 12px;
}
@media (max-width: 780px) {
  .f10-player { grid-template-columns: 1fr; }
}
.f10-screen {
  border-radius: 16px;
  padding: 16px;
  background: linear-gradient(155deg, #0b162d, #132a52);
  color: #f8fafc;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: 230px;
}
.f10-screen-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-size: 12px;
}
.f10-live-chip {
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(56, 189, 248, 0.2);
  color: #7dd3fc;
  font-weight: 700;
}
.f10-ch-chip { color: #cbd5e1; font-weight: 600; }
.f10-frame-focus { margin: 16px 0; }
.f10-frame-metric {
  display: inline-block;
  font-size: 12.5px;
  font-weight: 800;
  color: #34d399;
  background: rgba(16, 185, 129, 0.16);
  padding: 3px 10px;
  border-radius: 999px;
  margin-bottom: 8px;
}
.f10-frame-focus h3 { margin: 0 0 8px; font-size: 18px; color: #fff; }
.f10-subtitle {
  margin: 0;
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.09);
  border: 1px solid rgba(255, 255, 255, 0.16);
  font-size: 13px;
  line-height: 1.5;
  color: #e2e8f0;
}
.f10-scrub {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.f10-scrub-track {
  position: relative;
  flex: 1;
  min-width: 160px;
  height: 7px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.2);
}
.f10-scrub-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #38bdf8, #007aff);
  transition: width 0.28s ease;
}
.f10-marker {
  position: absolute;
  top: 50%;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  transform: translate(-50%, -50%);
  border: 2px solid #fff;
  background: #0ea5e9;
  cursor: pointer;
}
.f10-marker.active {
  background: #34d399;
  box-shadow: 0 0 0 5px rgba(52, 211, 153, 0.3);
}
.f10-cite-btn {
  padding: 7px 13px;
  border-radius: 999px;
  border: none;
  background: linear-gradient(135deg, #007aff, #0ea5e9);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  white-space: nowrap;
}
.f10-slices {
  display: grid;
  gap: 7px;
  align-content: start;
}
.f10-slices-title {
  font-size: 12px;
  font-weight: 700;
  color: #475569;
  margin-bottom: 2px;
}
.f10-slice-card {
  text-align: left;
  padding: 9px 11px;
  border-radius: 12px;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: rgba(255, 255, 255, 0.88);
  cursor: pointer;
  display: grid;
  gap: 3px;
}
.f10-slice-card.active {
  border-color: rgba(0, 122, 255, 0.45);
  background: rgba(0, 122, 255, 0.09);
}
.f10-slice-top { display: flex; align-items: center; gap: 6px; font-size: 11px; }
.f10-ts { font-weight: 800; color: #0051d5; }
.f10-s-ch { padding: 1px 6px; border-radius: 5px; background: rgba(15, 23, 42, 0.06); color: #334155; font-weight: 700; }
.f10-s-cited { margin-left: auto; color: #059669; font-weight: 700; }
.f10-slice-card strong { font-size: 12.5px; color: #0f172a; }
.f10-slice-card small { font-size: 11.5px; color: #047857; font-weight: 600; }
</style>
