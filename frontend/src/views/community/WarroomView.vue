<script setup lang="ts">
import { computed, ref } from 'vue';
import ChannelAgentBar from './ChannelAgentBar.vue';

type MissionId = 'aidc' | 'agentnet' | 'ads';

interface LayerItem {
  layer: string;
  channels: string;
  metric: string;
  conflict?: string;
}

const missions: Record<MissionId, { name: string; goal: string; layers: LayerItem[]; proposal: string }> = {
  aidc: {
    name: 'AI DC 超节点五层协同作战沙盘',
    goal: '攻克 200kW 单柜全液冷 × 昇腾超节点 × DWDM 800G 光互联系统级能效跃迁',
    layers: [
      { layer: 'L5 应用层', channels: '终端 · 智驾 · 专利', metric: '世界模型万卡仿真提速 +40%' },
      { layer: 'L4 模型层', channels: 'AI 研发 · 算法', metric: 'MoE 稀疏路由压降热密度 -34%' },
      { layer: 'L3 基础设施', channels: '光 · 数通 · 存储 · 云', metric: 'DWDM 800G P99 -31%', conflict: '跨柜光缆需 18mm 弯折槽' },
      { layer: 'L2 芯片计算', channels: '计算 · 半导体 · 2012', metric: '灵衢 2.0 带宽利用率 91%', conflict: '局部热点峰值 112W/cm²' },
      { layer: 'L1 能源制造', channels: '能源 · 制造 · 供应链', metric: '200kW PUE 1.07', conflict: '0.25mm 流道良率仅 78% → 改 0.35mm 达 98.6%' },
    ],
    proposal: '《AI DC 五层联合会签方案 v3.0 · 已收敛 3 处跨层物理冲突》',
  },
  agentnet: {
    name: '智能体网络（Agentic Network）作战沙盘',
    goal: '打通无线 5G-A × 云核 × 端侧小稼的低时延多智能体协同协议',
    layers: [
      { layer: 'L5 应用层', channels: '终端 · 企业协同', metric: '端侧多 Agent 协同耗时 <180ms' },
      { layer: 'L4 模型层', channels: 'AI 研发 · 推理', metric: '端云分层路由成本 -52%' },
      { layer: 'L3 网络层', channels: '无线 · 云核 · 数通', metric: '5G-A 上行确定性时延 <8ms', conflict: '突发信令风暴需切片隔离' },
      { layer: 'L2 算力底座', channels: '计算 · 华为云', metric: '边缘推理并发 3.2×' },
      { layer: 'L1 能源交付', channels: '能源 · 交付服务', metric: '基站 AI 节能 +21%' },
    ],
    proposal: '《智能体网络端边云协同架构联合会签单》',
  },
  ads: {
    name: '乾崑智驾端到端世界模型作战沙盘',
    goal: '拉通车端感知 × 云端万卡仿真 × 12PB 存储吞吐全链路闭环',
    layers: [
      { layer: 'L5 智驾应用', channels: '智能汽车 · 质量', metric: '城区接管里程 MPI +2.4×' },
      { layer: 'L4 世界模型', channels: 'AI 研发', metric: '长尾场景生成保真度 96.2%' },
      { layer: 'L3 存储光网', channels: '存储 · 光 · 华为云', metric: '12PB 训练数据吞吐 +65%', conflict: '热点冷数据分层带宽瓶颈' },
      { layer: 'L2 车云算力', channels: '计算 · 半导体', metric: '昇腾万卡集群利用率 89%' },
      { layer: 'L1 制造合规', channels: '制造 · 质量', metric: '车规级功能安全 ASIL-D' },
    ],
    proposal: '《乾崑智驾世界模型万卡底座联合会签单》',
  },
};

const activeMission = ref<MissionId>('aidc');
const resolved = ref(false);
const signedOff = ref(false);

const mission = computed(() => missions[activeMission.value]);

function switchMission(id: MissionId) {
  activeMission.value = id;
  resolved.value = false;
  signedOff.value = false;
}
</script>

<template>
  <section class="hub-page" data-testid="f07-warroom-view">
    <header class="hub-hero">
      <div>
        <span class="hub-kicker">F07 · P10 / P11 跨频道作战沙盘</span>
        <h1>{{ mission.name }}</h1>
        <p>{{ mission.goal }}</p>
      </div>
      <div class="wr-tabs">
        <button type="button" class="wr-tab" :class="{ active: activeMission === 'aidc' }" data-testid="f07-tab-aidc" @click="switchMission('aidc')">AI DC</button>
        <button type="button" class="wr-tab" :class="{ active: activeMission === 'agentnet' }" data-testid="f07-tab-agentnet" @click="switchMission('agentnet')">智能体网络</button>
        <button type="button" class="wr-tab" :class="{ active: activeMission === 'ads' }" data-testid="f07-tab-ads" @click="switchMission('ads')">乾崑智驾</button>
      </div>
    </header>

    <ChannelAgentBar
      :channel-key="activeMission === 'aidc' ? 'energy' : activeMission === 'agentnet' ? 'adn' : 'service-software'"
      :channel-label="activeMission === 'aidc' ? '能源' : activeMission === 'agentnet' ? 'ADN' : '服务软件'"
    />

    <div class="wr-layers">
      <article
        v-for="item in mission.layers"
        :key="item.layer"
        class="wr-layer-card"
        :class="{ 'has-conflict': item.conflict && !resolved, 'is-resolved': item.conflict && resolved }"
      >
        <div class="wr-layer-left">
          <span class="wr-layer-badge">{{ item.layer }}</span>
          <div>
            <strong>{{ item.channels }}</strong>
            <div class="wr-metric">{{ item.metric }}</div>
          </div>
        </div>
        <div v-if="item.conflict" class="wr-conflict-tag">
          {{ resolved ? `✓ 已收敛：${item.conflict}` : `⚠ 跨层参数冲突：${item.conflict}` }}
        </div>
        <div v-else class="wr-ok-tag">✓ 跨层参数已对齐</div>
      </article>
    </div>

    <footer class="wr-footer">
      <div>
        <strong>{{ mission.proposal }}</strong>
        <p>{{ signedOff ? '5 产业首席架构师已完成在线联合会签，提案已同步至预研立项队列 ✓' : '点击下方按钮自动收敛标红冲突，并发起 5 产业在线联合会签。' }}</p>
      </div>
      <div class="wr-actions">
        <button type="button" class="wr-soft-btn" data-testid="f07-btn-resolve" @click="resolved = true">
          {{ resolved ? '跨层冲突已收敛 ✓' : '⚖️ 一键收敛跨层参数冲突' }}
        </button>
        <button type="button" class="hub-primary-btn" data-testid="f07-btn-signoff" @click="resolved = true; signedOff = true">
          {{ signedOff ? '已完成五层联合会签 ✓' : '✓ 在线联合会签立项' }}
        </button>
      </div>
    </footer>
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
.hub-hero h1 { margin: 0 0 6px; font-size: 21px; color: #0f172a; }
.hub-hero p { margin: 0; font-size: 13.5px; color: #475569; }
.wr-tabs { display: flex; gap: 6px; background: rgba(15,23,42,0.06); padding: 4px; border-radius: 999px; }
.wr-tab {
  padding: 7px 14px; border-radius: 999px; border: none; background: transparent;
  color: #334155; font-size: 12.5px; font-weight: 700; cursor: pointer;
}
.wr-tab.active { background: #007aff; color: #fff; }
.wr-layers { display: grid; gap: 10px; }
.wr-layer-card {
  display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap;
  padding: 13px 16px; border-radius: 16px; background: rgba(255,255,255,0.92);
  border: 1px solid rgba(15,23,42,0.08); transition: all 0.25s ease;
}
.wr-layer-card.has-conflict { border-color: rgba(239, 68, 68, 0.45); background: rgba(254, 242, 242, 0.85); }
.wr-layer-card.is-resolved { border-color: rgba(16, 185, 129, 0.45); background: rgba(236, 253, 245, 0.85); }
.wr-layer-left { display: flex; align-items: center; gap: 12px; }
.wr-layer-badge {
  padding: 5px 10px; border-radius: 10px; background: rgba(0,122,255,0.12);
  color: #0051d5; font-size: 12px; font-weight: 800; white-space: nowrap;
}
.wr-layer-left strong { display: block; font-size: 14px; color: #0f172a; }
.wr-metric { font-size: 12.5px; color: #475569; }
.wr-conflict-tag {
  font-size: 12px; font-weight: 700; color: #b91c1c;
  background: rgba(239, 68, 68, 0.12); padding: 5px 11px; border-radius: 999px;
}
.wr-layer-card.is-resolved .wr-conflict-tag {
  color: #047857; background: rgba(16, 185, 129, 0.15);
}
.wr-ok-tag { font-size: 12px; font-weight: 700; color: #059669; }
.wr-footer {
  display: flex; justify-content: space-between; align-items: center; gap: 14px; flex-wrap: wrap;
  padding: 16px 18px; border-radius: 18px; background: rgba(255,255,255,0.94);
  border: 1px solid rgba(0, 122, 255, 0.24);
}
.wr-footer strong { display: block; font-size: 14.5px; color: #0f172a; margin-bottom: 4px; }
.wr-footer p { margin: 0; font-size: 12.5px; color: #475569; }
.wr-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.wr-soft-btn {
  padding: 9px 15px; border-radius: 999px; border: 1px solid rgba(0,122,255,0.34);
  background: #fff; color: #0051d5; font-size: 12.5px; font-weight: 700; cursor: pointer;
}
.hub-primary-btn {
  padding: 9px 17px; border-radius: 999px; border: none;
  background: linear-gradient(135deg, #007aff, #0051d5); color: #fff; font-size: 12.5px; font-weight: 700; cursor: pointer;
}
</style>
