<script setup lang="ts">
import { computed, ref } from 'vue';

const props = defineProps<{ channelKey: string; channelLabel: string }>();

interface ResonanceProfile {
  agentName: string;
  peerChannel: string;
  summary: string;
  leftTitle: string;
  leftMetric: string;
  leftDetail: string;
  rightTitle: string;
  rightMetric: string;
  rightDetail: string;
  jointAction: string;
}

const PROFILES: Record<string, ResonanceProfile> = {
  energy: {
    agentName: '能源频道代言 Agent',
    peerChannel: '半导体 × 制造频道',
    summary: '检测到 200kW 液冷冷板热流与昇腾芯片瞬态热点存在强共振，建议同屏核对微流道良率。',
    leftTitle: '能源实测 · 200kW 全液冷单柜',
    leftMetric: 'PUE 1.07 · 进液 42℃',
    leftDetail: '48V 直流母线 + 冷板直冷，满载散热冗余 14%',
    rightTitle: '半导体 × 制造实测 · 0.35mm 阶梯流道',
    rightMetric: '良率 98.6% · 热点 112W/cm²',
    rightDetail: '真空钎焊工艺窗口放宽至 0.35mm，彻底消除微流道气密漏点',
    jointAction: '已同步至 AI DC 作战沙盘 L1-L2 台账',
  },
  optical: {
    agentName: '光频道代言 Agent',
    peerChannel: '计算 × AI 研发频道',
    summary: '检测到 DWDM 800G 跨机柜光路时延与 MoE KV-Cache 迁移存在高频共振。',
    leftTitle: '光网络实测 · DWDM 800G 全光直连',
    leftMetric: 'P99 98μs (-31%)',
    leftDetail: '单端口功耗下降 28%，需预留 18mm 光纤弯折半径',
    rightTitle: '计算 × AI 研发 · 万卡长思考推理',
    rightMetric: '吞吐 +45% · 显存命中 91%',
    rightDetail: '4MB 切片调度消除跨柜通信尾延迟抖动',
    jointAction: '已同步至 AI DC 作战沙盘 L3-L4 台账',
  },
  adn: {
    agentName: 'ADN 频道代言 Agent',
    peerChannel: '无线 × 云核 × 数通频道',
    summary: '检测到电信 OSS 跨域告警压缩与无线/云核故障自愈存在强联动，建议同屏核对 L4 自闭环指标。',
    leftTitle: 'ADN 电信 OSS · L4 跨域根因定界',
    leftMetric: '告警压缩 99.4% · 定界 90s',
    leftDetail: '意图引擎 + 因果图谱支撑现网工单 86% 自动闭环',
    rightTitle: '无线 × 云核实测 · 信令自愈与数字孪生',
    rightMetric: '变更零中断 · 18 个月',
    rightDetail: '大网割接前自动仿真校验，消除跨域配置冲突风险',
    jointAction: '已同步至智能体网络作战沙盘台账',
  },
  'service-software': {
    agentName: '服务软件频道代言 Agent',
    peerChannel: '无线 × ADN × 交付服务频道',
    summary: '检测到 SmartCare 体验定界、AI 网规网优与 BSS 多量纲体验经营存在端到端闭环共振。',
    leftTitle: '服务软件 · BSS × SmartCare × 网规网优',
    leftMetric: 'ARPU +14.8% · 定界 95.3%',
    leftDetail: 'OCS 实时切片计费 + SmartCare KQI 关联 + AI 自动网优寻优',
    rightTitle: '无线 × 交付服务 · 5G-A 现网提效',
    rightMetric: '边缘速率 +26% · 节能 18%',
    rightDetail: '从网规仿真到体验保障与商业变现全链路打通',
    jointAction: '已同步至 5G-A 体验经营专题台账',
  },
  strategy: {
    agentName: '战略频道代言 Agent',
    peerChannel: 'AI DC × 智驾 × 2012 频道',
    summary: '检测到未来五年算网融合战略研判与一线能源/芯片/光网实测存在 4 处关键控制点共振。',
    leftTitle: '战略研判 · 2026–2030 价值链控制点',
    leftMetric: '5 层全栈协同窗口',
    leftDetail: '锚定自主算力超节点、L4 自智网络与体验经营新范式',
    rightTitle: '一线实战互证 · 23 产业实测数据',
    rightMetric: '142 份联合预研提案',
    rightDetail: '一线工程边界实时反哺战略规划迭代',
    jointAction: '已同步至战略研判知识图谱',
  },
};

const profile = computed<ResonanceProfile>(() => {
  return PROFILES[props.channelKey] || {
    agentName: `${props.channelLabel}频道代言 Agent`,
    peerChannel: '能源 × 计算跨层频道',
    summary: `检测到「${props.channelLabel}」最新实战帖与 AI DC 能源/计算底座存在 3 处关键参数共振。`,
    leftTitle: `${props.channelLabel}频道一线实测`,
    leftMetric: '关键指标 +28%',
    leftDetail: '已自动结构化提取近 7 天 14 篇高赞工程复盘',
    rightTitle: '兄弟频道交叉约束',
    rightMetric: '物理边界已对齐',
    rightDetail: '能源 200kW 功耗红线与制造 98.6% 良率窗口同步校验',
    jointAction: '已生成跨频道参数对照卡',
  };
});

const expanded = ref(false);
const synced = ref(false);
</script>

<template>
  <section class="ch-agent-bar" data-testid="f08-channel-agent">
    <div class="ch-agent-top">
      <div class="ch-agent-id">
        <span class="ch-agent-orb">✦</span>
        <div>
          <div class="ch-agent-kicker">
            <strong>{{ profile.agentName }}</strong>
            <span class="ch-agent-link-pill">共振连线 · {{ profile.peerChannel }}</span>
          </div>
          <p class="ch-agent-msg">{{ profile.summary }}</p>
        </div>
      </div>
      <button
        type="button"
        class="ch-agent-btn"
        data-testid="f08-btn-compare"
        @click="expanded = !expanded"
      >
        {{ expanded ? '收起同屏对照' : '⚡ 同屏对照实测参数' }}
      </button>
    </div>

    <div v-if="expanded" class="ch-agent-split" data-testid="f08-split-panel">
      <div class="ch-agent-col is-left">
        <span class="ch-col-tag">本频道实测</span>
        <h4>{{ profile.leftTitle }}</h4>
        <div class="ch-col-val">{{ profile.leftMetric }}</div>
        <p>{{ profile.leftDetail }}</p>
      </div>
      <div class="ch-agent-col is-right">
        <span class="ch-col-tag is-peer">跨频道共振实测</span>
        <h4>{{ profile.rightTitle }}</h4>
        <div class="ch-col-val">{{ profile.rightMetric }}</div>
        <p>{{ profile.rightDetail }}</p>
      </div>
      <div class="ch-agent-foot">
        <span>{{ synced ? `✓ ${profile.jointAction}` : '点击可将两频道实测约束写入跨层作战沙盘' }}</span>
        <button
          type="button"
          class="ch-sync-btn"
          data-testid="f08-btn-sync"
          @click="synced = true"
        >
          {{ synced ? '已写入作战沙盘 ✓' : '一键同步至作战沙盘 →' }}
        </button>
      </div>
    </div>
  </section>
</template>

<style scoped>
.ch-agent-bar {
  margin-bottom: 14px;
  padding: 13px 16px;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.9), rgba(235, 246, 255, 0.86));
  border: 1px solid rgba(0, 122, 255, 0.24);
  backdrop-filter: blur(14px);
  box-shadow: 0 12px 26px -16px rgba(0, 81, 213, 0.26);
}
.ch-agent-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.ch-agent-id {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  flex: 1;
  min-width: 240px;
}
.ch-agent-orb {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: linear-gradient(135deg, #007aff, #0ea5e9);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 16px;
  flex-shrink: 0;
}
.ch-agent-kicker {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 3px;
}
.ch-agent-kicker strong { font-size: 13.5px; color: #0f172a; }
.ch-agent-link-pill {
  font-size: 11px;
  font-weight: 700;
  color: #0066d6;
  background: rgba(0, 122, 255, 0.12);
  padding: 2px 8px;
  border-radius: 999px;
}
.ch-agent-msg {
  margin: 0;
  font-size: 12.5px;
  color: #334155;
  line-height: 1.45;
}
.ch-agent-btn {
  padding: 8px 14px;
  border-radius: 999px;
  border: none;
  background: linear-gradient(135deg, #007aff, #0051d5);
  color: #fff;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
  white-space: nowrap;
}
.ch-agent-split {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(15, 23, 42, 0.08);
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 10px;
}
.ch-agent-col {
  padding: 11px 13px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(15, 23, 42, 0.08);
}
.ch-agent-col.is-right {
  border-color: rgba(14, 165, 233, 0.34);
  background: rgba(240, 249, 255, 0.9);
}
.ch-col-tag {
  font-size: 11px;
  font-weight: 700;
  color: #0051d5;
  background: rgba(0, 122, 255, 0.1);
  padding: 2px 8px;
  border-radius: 999px;
}
.ch-col-tag.is-peer {
  color: #0369a1;
  background: rgba(14, 165, 233, 0.16);
}
.ch-agent-col h4 { margin: 6px 0 4px; font-size: 13.5px; color: #0f172a; }
.ch-col-val { font-size: 16px; font-weight: 800; color: #0066d6; margin-bottom: 4px; }
.ch-agent-col p { margin: 0; font-size: 12px; color: #475569; line-height: 1.45; }
.ch-agent-foot {
  grid-column: 1 / -1;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  font-size: 12px;
  color: #334155;
  padding-top: 4px;
}
.ch-sync-btn {
  padding: 6px 13px;
  border-radius: 999px;
  border: 1px solid rgba(0, 122, 255, 0.35);
  background: #fff;
  color: #0051d5;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
</style>
