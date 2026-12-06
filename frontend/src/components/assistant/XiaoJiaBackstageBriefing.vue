<script setup lang="ts">
import { ref } from 'vue';

interface OvernightSignal {
  id: string;
  time: string;
  source: string;
  tag: string;
  tone: 'blue' | 'amber' | 'green';
  title: string;
  impact: string;
  matchAction: string;
  status: 'pending' | 'approved' | 'dismissed';
}

const signals = ref<OvernightSignal[]>([
  {
    id: 'ov1',
    time: '02:15 慕尼黑所',
    source: '海外研究所',
    tag: '跨时区论文捕获',
    tone: 'blue',
    title: '硅光共封装 CPO 低功耗互连新拓扑（实测能效 +38%）',
    impact: '与你正在跟踪的 AI DC L3 全光互联高度相关，可降低 800G 端口功耗。',
    matchAction: '向光网络首席陈景行发起跨时区联合评审函',
    status: 'pending',
  },
  {
    id: 'ov2',
    time: '04:40 供应链频道',
    source: '供应链 × 能源',
    tag: '风险提前预警',
    tone: 'amber',
    title: '200kW 液冷微流道精密泵阀交期延长至 14 周',
    impact: '可能影响 Q2 AI DC 试点交付，已自动匹配 12 位液冷与采购架构师。',
    matchAction: '一键触发备选泵阀验证与跨部门同步会',
    status: 'pending',
  },
]);

const expandedDigest = ref(false);

function approve(id: string) {
  const row = signals.value.find((s) => s.id === id);
  if (row) row.status = 'approved';
}
</script>

<template>
  <section class="xj-f04-box" data-testid="f04-backstage-briefing">
    <div class="xj-f04-head">
      <div>
        <span class="xj-f04-pill">F04 · 幕后形态 · 08:30 异构早报</span>
        <h4>夜间跨 28 频道异步守望战报</h4>
      </div>
      <button
        type="button"
        class="xj-f04-toggle"
        data-testid="f04-btn-digest"
        @click="expandedDigest = !expandedDigest"
      >
        {{ expandedDigest ? '收起 3 分钟精要' : '展开 3 分钟早报' }}
      </button>
    </div>

    <div v-if="expandedDigest" class="xj-f04-digest" data-testid="f04-digest-panel">
      <strong>🌅 08:30 异构早报摘要（已过滤 1,420 条噪声，浓缩 2 条高危/前沿信号）</strong>
      <ul>
        <li>• <b>海外所前沿</b>：慕尼黑研究所发布硅光 CPO 拓扑实测，建议接入 AI DC L3 作战沙盘。</li>
        <li>• <b>供应链预警</b>：液冷泵阀交期波动，制造部 0.35mm 阶梯流道方案可同步对冲风险。</li>
      </ul>
    </div>

    <div class="xj-f04-list">
      <article v-for="s in signals" :key="s.id" class="xj-f04-card">
        <div class="xj-f04-meta">
          <span class="xj-f04-tag" :class="`is-${s.tone}`">{{ s.tag }}</span>
          <span class="xj-f04-time">{{ s.time }}</span>
        </div>
        <h5>{{ s.title }}</h5>
        <p>{{ s.impact }}</p>
        <div class="xj-f04-foot">
          <span class="xj-f04-act-label">待审批撮合：{{ s.matchAction }}</span>
          <button
            v-if="s.status === 'pending'"
            type="button"
            class="xj-f04-approve"
            :data-testid="`f04-approve-${s.id}`"
            @click="approve(s.id)"
          >
            ✓ 人工确认发送
          </button>
          <span v-else class="xj-f04-done" :data-testid="`f04-done-${s.id}`">已留痕发送 ✓</span>
        </div>
      </article>
    </div>
  </section>
</template>

<style scoped>
.xj-f04-box {
  background: linear-gradient(155deg, rgba(255, 255, 255, 0.94), rgba(240, 249, 255, 0.88));
  border: 1px solid rgba(14, 165, 233, 0.28);
  border-radius: 16px;
  padding: 14px;
  margin-bottom: 14px;
}
.xj-f04-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 10px;
}
.xj-f04-pill {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  color: #0369a1;
  background: rgba(14, 165, 233, 0.14);
  padding: 2px 8px;
  border-radius: 999px;
  margin-bottom: 4px;
}
.xj-f04-head h4 {
  margin: 0;
  font-size: 14px;
  color: #0f172a;
}
.xj-f04-toggle {
  padding: 5px 10px;
  border-radius: 999px;
  border: 1px solid rgba(14, 165, 233, 0.35);
  background: #fff;
  color: #0369a1;
  font-size: 11.5px;
  font-weight: 700;
  cursor: pointer;
  white-space: nowrap;
}
.xj-f04-digest {
  margin-bottom: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(0, 122, 255, 0.06);
  border: 1px solid rgba(0, 122, 255, 0.18);
  font-size: 12px;
  color: #1e293b;
}
.xj-f04-digest ul {
  margin: 6px 0 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 4px;
}
.xj-f04-list {
  display: grid;
  gap: 8px;
}
.xj-f04-card {
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(15, 23, 42, 0.08);
}
.xj-f04-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 5px;
}
.xj-f04-tag {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 999px;
}
.xj-f04-tag.is-blue { background: rgba(0, 122, 255, 0.12); color: #0051d5; }
.xj-f04-tag.is-amber { background: rgba(245, 158, 11, 0.15); color: #b45309; }
.xj-f04-time {
  font-size: 11px;
  color: #64748b;
  font-weight: 600;
}
.xj-f04-card h5 {
  margin: 0 0 4px;
  font-size: 13px;
  color: #0f172a;
}
.xj-f04-card p {
  margin: 0 0 8px;
  font-size: 12px;
  color: #475569;
  line-height: 1.45;
}
.xj-f04-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.xj-f04-act-label {
  font-size: 11.5px;
  color: #334155;
  font-weight: 600;
}
.xj-f04-approve {
  padding: 5px 11px;
  border-radius: 999px;
  border: none;
  background: linear-gradient(135deg, #007aff, #0051d5);
  color: #fff;
  font-size: 11.5px;
  font-weight: 700;
  cursor: pointer;
}
.xj-f04-done {
  font-size: 12px;
  font-weight: 700;
  color: #059669;
}
</style>
