<script setup lang="ts">
import { computed, ref } from 'vue';

interface CompareCandidate {
  id: string;
  channel: string;
  title: string;
  layer: string;
  metric: string;
  constraint: string;
  selected: boolean;
}

const candidates = ref<CompareCandidate[]>([
  { id: 'c1', channel: '光', title: 'DWDM 800G 全光互联功耗与时延实测', layer: 'L3 基础设施', metric: 'P99 98μs (-31%)', constraint: '光纤弯折半径 ≥ 18mm', selected: true },
  { id: 'c2', channel: '计算', title: '昇腾超节点 × 灵衢 2.0 万卡通信压测', layer: 'L2 芯片计算', metric: '带宽利用率 91%', constraint: '局部热点峰值 112W/cm²', selected: true },
  { id: 'c3', channel: '能源', title: '200kW 全液冷单柜 PUE 1.07 实测复盘', layer: 'L1 能源工程', metric: '单柜 200kW · PUE 1.07', constraint: '进液温度 ≤ 42℃', selected: true },
  { id: 'c4', channel: '制造', title: '0.35mm 真空钎焊微流道量产良率窗口', layer: 'L1 制造工艺', metric: '量产良率 98.6%', constraint: '温升较 0.25mm +1.4℃', selected: false },
]);

const matrixGenerated = ref(false);
const draftGenerated = ref(false);
const savedNote = ref(false);

const selectedItems = computed(() => candidates.value.filter((c) => c.selected));

function toggleCandidate(id: string) {
  const item = candidates.value.find((c) => c.id === id);
  if (item) item.selected = !item.selected;
}

function generateMatrix() {
  if (!selectedItems.value.length) return;
  matrixGenerated.value = true;
}

function generateSpeechDraft() {
  draftGenerated.value = true;
}
</script>

<template>
  <section class="xj-f02-box" data-testid="f02-tradeoff-studio">
    <div class="xj-f02-head">
      <div>
        <span class="xj-f02-pill">F02 · 召唤形态</span>
        <h4>跨 28 频道多帖对比 · 五层参数权衡矩阵</h4>
      </div>
      <span class="xj-f02-count">已选 {{ selectedItems.length }} 篇</span>
    </div>

    <div class="xj-f02-picks">
      <button
        v-for="c in candidates"
        :key="c.id"
        type="button"
        class="xj-f02-pick"
        :class="{ active: c.selected }"
        :data-testid="`f02-pick-${c.id}`"
        @click="toggleCandidate(c.id)"
      >
        <span class="xj-f02-check">{{ c.selected ? '✓' : '+' }}</span>
        <span class="xj-f02-ch">{{ c.channel }}</span>
        <span class="xj-f02-t">{{ c.title }}</span>
      </button>
    </div>

    <div class="xj-f02-actions">
      <button
        type="button"
        class="xj-f02-primary"
        data-testid="f02-btn-matrix"
        @click="generateMatrix"
      >
        ⚡ 生成 AI DC 五层权衡矩阵
      </button>
      <button
        v-if="matrixGenerated"
        type="button"
        class="xj-f02-soft"
        data-testid="f02-btn-draft"
        @click="generateSpeechDraft"
      >
        📝 生成评审发言草稿
      </button>
    </div>

    <div v-if="matrixGenerated" class="xj-f02-matrix" data-testid="f02-matrix-result">
      <table>
        <thead>
          <tr>
            <th>层级 / 频道</th>
            <th>核心实测收益</th>
            <th>跨层物理约束</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in selectedItems" :key="row.id">
            <td><strong>{{ row.layer }}</strong> · {{ row.channel }}</td>
            <td class="is-ok">{{ row.metric }}</td>
            <td class="is-warn">{{ row.constraint }}</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="draftGenerated" class="xj-f02-draft" data-testid="f02-draft-result">
      <div class="xj-f02-draft-head">
        <strong>《AI DC 五层评审发言草稿 · 自动溯源 {{ selectedItems.length }} 篇实测》</strong>
        <button type="button" class="xj-f02-save" data-testid="f02-btn-save" @click="savedNote = true">
          {{ savedNote ? '已存入产物库 ✓' : '存入产物库' }}
        </button>
      </div>
      <p>
        各位专家：结合光、计算、能源与制造跨层实测，建议采用「DWDM 800G 光互联 + 灵衢 2.0 + 0.35mm 阶梯冷板」折中方案：在保持 P99 延迟 -31% 与单柜 PUE 1.07 的同时，将量产气密良率从 78% 抬升至 98.6%，彻底规避实验室指标无法量产的风险。
      </p>
    </div>
  </section>
</template>

<style scoped>
.xj-f02-box {
  background: linear-gradient(155deg, rgba(255, 255, 255, 0.92), rgba(236, 245, 255, 0.86));
  border: 1px solid rgba(0, 122, 255, 0.22);
  border-radius: 16px;
  padding: 14px;
  margin-bottom: 14px;
  box-shadow: 0 10px 24px -14px rgba(0, 81, 213, 0.22);
}
.xj-f02-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 10px;
}
.xj-f02-pill {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  color: #0066d6;
  background: rgba(0, 122, 255, 0.12);
  padding: 2px 8px;
  border-radius: 999px;
  margin-bottom: 4px;
}
.xj-f02-head h4 {
  margin: 0;
  font-size: 14px;
  color: #0f172a;
}
.xj-f02-count {
  font-size: 12px;
  font-weight: 700;
  color: #007aff;
  white-space: nowrap;
}
.xj-f02-picks {
  display: grid;
  gap: 6px;
  margin-bottom: 10px;
}
.xj-f02-pick {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  text-align: left;
  padding: 7px 10px;
  border-radius: 10px;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: rgba(255, 255, 255, 0.8);
  cursor: pointer;
  font-size: 12.5px;
  color: #1e293b;
}
.xj-f02-pick.active {
  border-color: rgba(0, 122, 255, 0.42);
  background: rgba(0, 122, 255, 0.08);
}
.xj-f02-check {
  width: 18px;
  height: 18px;
  border-radius: 6px;
  display: grid;
  place-items: center;
  font-size: 11px;
  font-weight: 800;
  background: rgba(0, 122, 255, 0.14);
  color: #0066d6;
  flex-shrink: 0;
}
.xj-f02-pick.active .xj-f02-check {
  background: #007aff;
  color: #fff;
}
.xj-f02-ch {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 6px;
  border-radius: 6px;
  background: rgba(15, 23, 42, 0.06);
  color: #334155;
  flex-shrink: 0;
}
.xj-f02-t {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.xj-f02-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.xj-f02-primary {
  padding: 8px 14px;
  border-radius: 999px;
  border: none;
  background: linear-gradient(135deg, #007aff, #0051d5);
  color: #fff;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
}
.xj-f02-soft {
  padding: 8px 13px;
  border-radius: 999px;
  border: 1px solid rgba(0, 122, 255, 0.3);
  background: rgba(255, 255, 255, 0.9);
  color: #0051d5;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
}
.xj-f02-matrix {
  margin-top: 10px;
  overflow-x: auto;
  border-radius: 10px;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: rgba(255, 255, 255, 0.92);
}
.xj-f02-matrix table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}
.xj-f02-matrix th,
.xj-f02-matrix td {
  padding: 7px 8px;
  text-align: left;
  border-bottom: 1px solid rgba(15, 23, 42, 0.06);
}
.xj-f02-matrix th {
  background: rgba(0, 122, 255, 0.06);
  color: #334155;
  font-weight: 700;
}
.xj-f02-matrix td.is-ok { color: #059669; font-weight: 600; }
.xj-f02-matrix td.is-warn { color: #b45309; font-weight: 600; }
.xj-f02-draft {
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(16, 185, 129, 0.08);
  border: 1px solid rgba(16, 185, 129, 0.28);
}
.xj-f02-draft-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
  font-size: 12px;
  color: #065f46;
}
.xj-f02-draft p {
  margin: 0;
  font-size: 12.2px;
  line-height: 1.55;
  color: #1e293b;
}
.xj-f02-save {
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid rgba(5, 150, 105, 0.35);
  background: #fff;
  color: #047857;
  font-size: 11.5px;
  font-weight: 700;
  cursor: pointer;
}
</style>
