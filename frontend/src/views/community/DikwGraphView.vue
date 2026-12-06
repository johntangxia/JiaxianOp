<script setup lang="ts">
import { computed, ref } from 'vue';

type StageKey = 'D' | 'I' | 'K' | 'W';

interface DikwStage {
  key: StageKey;
  code: string;
  name: string;
  tagline: string;
  count: string;
  nodes: Array<{ id: string; channel: string; title: string; detail: string; status: string }>;
}

const stages: DikwStage[] = [
  {
    key: 'D',
    code: 'Data · 原始实测数据',
    name: '28 频道一线工程实测入湖',
    tagline: '聚合能源液冷曲线、昇腾芯片热流、DWDM 拆解视频与制造工艺日志',
    count: '128,400+ 条原始语料',
    nodes: [
      { id: 'd1', channel: '能源频道', title: '200kW 液冷单柜 PUE 1.07 实测日志', detail: '进液 42℃ · 48V 直流母线 · 满载冗余 14%', status: '已入湖' },
      { id: 'd2', channel: '计算/半导体', title: '昇腾超节点 MoE 瞬态热流分布', detail: '局部热点峰值 112W/cm² · 灵衢 2.0 带宽 91%', status: '已入湖' },
      { id: 'd3', channel: '光频道', title: 'DWDM 800G 跨柜全光互联眼图视频', detail: 'P99 时延 98μs (-31%) · 光纤弯折半径 ≥18mm', status: '已入湖' },
    ],
  },
  {
    key: 'I',
    code: 'Information · 结构化画像',
    name: '专家实绩画像 × 参数台账对齐',
    tagline: '自动抽取作者实绩标签、物理边界参数与跨部门依赖关系',
    count: '20 万+ 专家实绩画像',
    nodes: [
      { id: 'i1', channel: '专家画像', title: '周明远（能源）× 沈知微（制造）× 陈景行（光）', detail: '自动识别 3 位专家在 200kW 液冷与光互联存在高互补实绩', status: '画像对齐' },
      { id: 'i2', channel: '参数台账', title: 'AI DC 跨层因果参数表 v2.4', detail: '功率密度 ↔ 流道宽度 ↔ 光缆走线空间三元约束显性化', status: '已结构化' },
    ],
  },
  {
    key: 'K',
    code: 'Knowledge · 冲突与共识图谱',
    name: '跨产业观点碰撞 × 物理权衡图谱',
    tagline: '自动标红“实验室最优 vs 产线良率”等跨部门隐性冲突',
    count: '3,840 个跨层知识图谱簇',
    nodes: [
      { id: 'k1', channel: '核心冲突', title: '0.25mm 极细流道（散热优）vs 量产气密良率 78%', detail: '制造频道实测指出 0.35mm 阶梯流道可将良率抬升至 98.6%，温升仅 +1.4℃', status: '冲突已收敛' },
      { id: 'k2', channel: '已达共识', title: 'MoE 稀疏激活路由反控热流 + DWDM 800G 直连', detail: '5 大产业专家实测互证，系统级能效提升 34%', status: '共识锁定' },
    ],
  },
  {
    key: 'W',
    code: 'Wisdom · 组织级智慧立项',
    name: '可立项联合预研 Idea 与专利簇',
    tagline: '从碎片发帖跃迁为带 5 产业出处与专家署名的系统级立项提案',
    count: '142 份已立项联合提案',
    nodes: [
      { id: 'w1', channel: '预研提案', title: '《AI DC 200kW 全液冷 × 昇腾超节点联合架构提案 #PR-2026-0842》', detail: '整合能源/计算/光/制造/专利 5 产业实测，附 3 项高价值系统专利布局', status: '已推送评审' },
    ],
  },
];

const activeKey = ref<StageKey>('D');
const selectedNodeId = ref('d1');
const exported = ref(false);

const activeStage = computed(() => stages.find((s) => s.key === activeKey.value) || stages[0]);
const activeNode = computed(() => activeStage.value.nodes.find((n) => n.id === selectedNodeId.value) || activeStage.value.nodes[0]);

function selectStage(k: StageKey) {
  activeKey.value = k;
  const st = stages.find((s) => s.key === k);
  if (st?.nodes.length) selectedNodeId.value = st.nodes[0].id;
}
</script>

<template>
  <section class="hub-page" data-testid="f05-dikw-view">
    <header class="hub-hero">
      <div>
        <span class="hub-kicker">F05 · P08 核心架构 · DIKW 认知跃迁引擎</span>
        <h1>DIKW 知识图谱演进视图（D → I → K → W）</h1>
        <p>点击任意层级，实时追踪 28 频道原始工程实测如何逐层提炼为专家画像、冲突图谱与可立项智慧提案。</p>
      </div>
      <button type="button" class="hub-primary-btn" data-testid="f05-btn-export" @click="exported = true">
        {{ exported ? '已生成 DIKW 溯源立项卡 ✓' : '✦ 萃取当前链路为立项智慧卡' }}
      </button>
    </header>

    <div class="dikw-stepper">
      <button
        v-for="st in stages"
        :key="st.key"
        type="button"
        class="dikw-step"
        :class="{ active: activeKey === st.key }"
        :data-testid="`f05-stage-${st.key}`"
        @click="selectStage(st.key)"
      >
        <span class="dikw-letter">{{ st.key }}</span>
        <div>
          <strong>{{ st.code }}</strong>
          <small>{{ st.count }}</small>
        </div>
      </button>
    </div>

    <div class="dikw-grid">
      <div class="dikw-nodes">
        <div class="dikw-section-head">
          <h2>{{ activeStage.name }}</h2>
          <span>{{ activeStage.tagline }}</span>
        </div>
        <button
          v-for="node in activeStage.nodes"
          :key="node.id"
          type="button"
          class="dikw-node-card"
          :class="{ active: activeNode.id === node.id }"
          :data-testid="`f05-node-${node.id}`"
          @click="selectedNodeId = node.id"
        >
          <div class="dikw-node-top">
            <span class="dikw-ch">{{ node.channel }}</span>
            <span class="dikw-st">{{ node.status }}</span>
          </div>
          <h3>{{ node.title }}</h3>
          <p>{{ node.detail }}</p>
        </button>
      </div>

      <aside class="dikw-inspector" data-testid="f05-inspector">
        <span class="dikw-ins-pill">全链路语义溯源</span>
        <h3>{{ activeNode.title }}</h3>
        <p class="dikw-ins-detail">{{ activeNode.detail }}</p>
        <div class="dikw-chain">
          <div class="dikw-chain-row"><span>D · 原始实测</span><strong>帖子 #346 / #347 / #349</strong></div>
          <div class="dikw-chain-row"><span>I · 专家画像</span><strong>能源 × 制造 × 光 3 位首席</strong></div>
          <div class="dikw-chain-row"><span>K · 权衡图谱</span><strong>0.35mm 流道良率 98.6% 胜出</strong></div>
          <div class="dikw-chain-row"><span>W · 组织智慧</span><strong>联合立项提案 #PR-2026-0842</strong></div>
        </div>
        <div v-if="exported" class="dikw-exported" data-testid="f05-export-done">
          ✓ 已将完整 D→I→K→W 证据链打包为可评审智慧卡，所有引用均附原始实测出处。
        </div>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.hub-page { display: grid; gap: 16px; }
.hub-hero {
  display: flex; justify-content: space-between; align-items: flex-start; gap: 14px; flex-wrap: wrap;
  padding: 20px 22px; border-radius: 22px;
  background: linear-gradient(145deg, rgba(255,255,255,0.92), rgba(235,246,255,0.88));
  border: 1px solid rgba(0, 122, 255, 0.22);
}
.hub-kicker {
  display: inline-block; font-size: 11.5px; font-weight: 700; color: #0051d5;
  background: rgba(0, 122, 255, 0.12); padding: 3px 10px; border-radius: 999px; margin-bottom: 6px;
}
.hub-hero h1 { margin: 0 0 6px; font-size: 22px; color: #0f172a; }
.hub-hero p { margin: 0; font-size: 13.5px; color: #475569; max-width: 680px; }
.hub-primary-btn {
  padding: 10px 18px; border-radius: 999px; border: none;
  background: linear-gradient(135deg, #007aff, #0051d5); color: #fff;
  font-size: 13px; font-weight: 700; cursor: pointer; white-space: nowrap;
}
.dikw-stepper {
  display: grid; grid-template-columns: repeat(auto-fit, minmax(210px, 1fr)); gap: 10px;
}
.dikw-step {
  display: flex; align-items: center; gap: 12px; text-align: left;
  padding: 13px 15px; border-radius: 16px;
  border: 1px solid rgba(15, 23, 42, 0.08); background: rgba(255,255,255,0.88);
  cursor: pointer; transition: all 0.2s ease;
}
.dikw-step.active {
  border-color: rgba(0, 122, 255, 0.48);
  background: linear-gradient(145deg, rgba(235,246,255,0.96), rgba(255,255,255,0.96));
  box-shadow: 0 10px 24px -14px rgba(0, 122, 255, 0.4);
}
.dikw-letter {
  width: 38px; height: 38px; border-radius: 12px; display: grid; place-items: center;
  font-size: 18px; font-weight: 900; background: rgba(0, 122, 255, 0.12); color: #0051d5; flex-shrink: 0;
}
.dikw-step.active .dikw-letter { background: #007aff; color: #fff; }
.dikw-step strong { display: block; font-size: 13.5px; color: #0f172a; }
.dikw-step small { font-size: 11.5px; color: #64748b; }
.dikw-grid {
  display: grid; grid-template-columns: minmax(0, 1.3fr) minmax(280px, 0.9fr); gap: 14px;
}
@media (max-width: 820px) { .dikw-grid { grid-template-columns: 1fr; } }
.dikw-nodes { display: grid; gap: 10px; align-content: start; }
.dikw-section-head h2 { margin: 0 0 3px; font-size: 16px; color: #0f172a; }
.dikw-section-head span { font-size: 12.5px; color: #64748b; }
.dikw-node-card {
  text-align: left; padding: 14px 16px; border-radius: 16px;
  border: 1px solid rgba(15, 23, 42, 0.08); background: rgba(255,255,255,0.9); cursor: pointer;
}
.dikw-node-card.active { border-color: rgba(0, 122, 255, 0.45); background: rgba(240,249,255,0.95); }
.dikw-node-top { display: flex; justify-content: space-between; font-size: 11.5px; margin-bottom: 6px; }
.dikw-ch { font-weight: 700; color: #0051d5; background: rgba(0,122,255,0.1); padding: 2px 8px; border-radius: 999px; }
.dikw-st { font-weight: 700; color: #059669; }
.dikw-node-card h3 { margin: 0 0 5px; font-size: 14.5px; color: #0f172a; }
.dikw-node-card p { margin: 0; font-size: 12.5px; color: #475569; }
.dikw-inspector {
  padding: 18px; border-radius: 18px; background: rgba(255,255,255,0.94);
  border: 1px solid rgba(0, 122, 255, 0.22); align-self: start;
}
.dikw-ins-pill {
  display: inline-block; font-size: 11px; font-weight: 700; color: #0369a1;
  background: rgba(14,165,233,0.14); padding: 3px 9px; border-radius: 999px; margin-bottom: 8px;
}
.dikw-inspector h3 { margin: 0 0 6px; font-size: 15.5px; color: #0f172a; }
.dikw-ins-detail { margin: 0 0 14px; font-size: 13px; color: #475569; line-height: 1.5; }
.dikw-chain { display: grid; gap: 8px; }
.dikw-chain-row {
  display: flex; justify-content: space-between; gap: 10px; padding: 9px 11px;
  border-radius: 10px; background: rgba(15, 23, 42, 0.04); font-size: 12.2px;
}
.dikw-chain-row span { color: #64748b; font-weight: 600; }
.dikw-chain-row strong { color: #0f172a; text-align: right; }
.dikw-exported {
  margin-top: 12px; padding: 10px 12px; border-radius: 12px;
  background: rgba(16, 185, 129, 0.12); color: #047857; font-size: 12.5px; font-weight: 600;
}
</style>
