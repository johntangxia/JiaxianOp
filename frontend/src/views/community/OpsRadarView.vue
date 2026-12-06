<script setup lang="ts">
import { ref } from 'vue';

const attributionRun = ref(false);
const kolSimRun = ref(false);
const taskDispatched = ref(false);

const heatmapRows = [
  { from: '能源', to: '计算/半导体', visits: 1842, lift: '+62%', hot: true },
  { from: '光网络', to: 'AI 研发', visits: 1490, lift: '+48%', hot: true },
  { from: '制造', to: '能源', visits: 1126, lift: '+41%', hot: false },
  { from: '智能汽车', to: '存储', visits: 984, lift: '+35%', hot: false },
  { from: '海外研究所', to: '半导体', visits: 876, lift: '+54%', hot: true },
];
</script>

<template>
  <section class="hub-page" data-testid="f06-ops-radar">
    <header class="hub-hero">
      <div>
        <span class="hub-kicker">F06 · P09 敏捷运营驾驶舱</span>
        <h1>实时归因 × KOL 预警仿真 × 23 产业创新雷达</h1>
        <p>小稼直读经营大盘，3 秒定位波动根因频道，模拟 KOL 激励策略，并量化 23 产业跨界思想流动性。</p>
      </div>
      <div class="ops-top-actions">
        <button type="button" class="hub-primary-btn" data-testid="f06-btn-attr" @click="attributionRun = true">
          🔍 小稼 3 秒异常归因
        </button>
        <button type="button" class="hub-soft-btn" data-testid="f06-btn-sim" @click="kolSimRun = true">
          🧪 KOL 预警仿真推演
        </button>
      </div>
    </header>

    <div class="ops-kpis">
      <div class="ops-kpi"><span>日活跃硬核专家</span><strong>42,860</strong><small class="ok">+14.2% 周环比</small></div>
      <div class="ops-kpi"><span>23 产业跨界互访率</span><strong>31.8%</strong><small class="ok">+8.6pp 创新流动性</small></div>
      <div class="ops-kpi"><span>高价值 KOL 风险预警</span><strong>7 位</strong><small class="warn">3 位已触发小稼挽留仿真</small></div>
      <div class="ops-kpi"><span>本月跨层联合提案</span><strong>29 份</strong><small class="ok">90 天试点超额 145%</small></div>
    </div>

    <div v-if="attributionRun" class="ops-card is-highlight" data-testid="f06-attr-result">
      <div class="ops-card-head">
        <strong>✦ 小稼异常归因结论（耗时 1.8s）</strong>
        <button type="button" class="ops-action-btn" data-testid="f06-btn-dispatch" @click="taskDispatched = true">
          {{ taskDispatched ? '运营行动单已下发 ✓' : '一键下发运营行动单 →' }}
        </button>
      </div>
      <p>
        本周「能源 × 计算 × 光」跨界流量激增 <b>+62%</b>，主要受 200kW 液冷实测帖 #346 带动；但「无线」与「终端」频道近 7 天跨界互动率下滑 11%，建议立即开启「端云协同」专题共振条并定向邀请 4 位无线首席入场。
      </p>
    </div>

    <div class="ops-two-col">
      <article class="ops-card">
        <h3>23 产业跨界互访热力图 & 创新流动性雷达</h3>
        <div class="heat-list">
          <div v-for="r in heatmapRows" :key="r.from + r.to" class="heat-row">
            <span class="heat-pair"><strong>{{ r.from }}</strong> ⇄ <strong>{{ r.to }}</strong></span>
            <div class="heat-bar-wrap">
              <div class="heat-bar" :class="{ hot: r.hot }" :style="{ width: `${Math.min(100, r.visits / 20)}%` }" />
            </div>
            <span class="heat-val">{{ r.visits }} 次 ({{ r.lift }})</span>
          </div>
        </div>
      </article>

      <article class="ops-card" data-testid="f06-kol-sim-card">
        <h3>KOL 沉寂预警与策略仿真沙箱</h3>
        <p class="ops-sub">预测 3 位资深芯片/无线专家近 14 天发帖意愿下降，点击上方「KOL 预警仿真推演」对比激励收益：</p>
        <div v-if="kolSimRun" class="sim-result" data-testid="f06-sim-result">
          <div class="sim-row"><span>基线方案（无干预）</span><strong class="warn">30 天留存 61% · 产出 2 帖</strong></div>
          <div class="sim-row"><span>仿真方案（小稼约稿 + 跨层圆桌主宾）</span><strong class="ok">30 天留存 94% (+33pp) · 产出 9 帖</strong></div>
        </div>
        <div v-else class="sim-placeholder">点击「🧪 KOL 预警仿真推演」运行蒙特卡洛留存对比…</div>
      </article>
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
.hub-hero p { margin: 0; font-size: 13.5px; color: #475569; max-width: 640px; }
.ops-top-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.hub-primary-btn {
  padding: 9px 16px; border-radius: 999px; border: none;
  background: linear-gradient(135deg, #007aff, #0051d5); color: #fff; font-size: 12.5px; font-weight: 700; cursor: pointer;
}
.hub-soft-btn {
  padding: 9px 15px; border-radius: 999px; border: 1px solid rgba(0,122,255,0.32);
  background: #fff; color: #0051d5; font-size: 12.5px; font-weight: 700; cursor: pointer;
}
.ops-kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 10px; }
.ops-kpi {
  padding: 14px 16px; border-radius: 16px; background: rgba(255,255,255,0.9);
  border: 1px solid rgba(15,23,42,0.08); display: grid; gap: 4px;
}
.ops-kpi span { font-size: 12px; color: #64748b; font-weight: 600; }
.ops-kpi strong { font-size: 24px; color: #0f172a; }
.ops-kpi small.ok, .ok { color: #059669; font-weight: 700; font-size: 12px; }
.ops-kpi small.warn, .warn { color: #b45309; font-weight: 700; font-size: 12px; }
.ops-card {
  padding: 16px 18px; border-radius: 18px; background: rgba(255,255,255,0.92);
  border: 1px solid rgba(15,23,42,0.08);
}
.ops-card.is-highlight {
  border-color: rgba(0, 122, 255, 0.36);
  background: linear-gradient(145deg, rgba(240,249,255,0.95), rgba(255,255,255,0.95));
}
.ops-card-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 8px; }
.ops-card h3 { margin: 0 0 10px; font-size: 15.5px; color: #0f172a; }
.ops-card p { margin: 0; font-size: 13px; color: #334155; line-height: 1.55; }
.ops-sub { margin-bottom: 12px !important; color: #64748b !important; }
.ops-action-btn {
  padding: 6px 13px; border-radius: 999px; border: none;
  background: #007aff; color: #fff; font-size: 12px; font-weight: 700; cursor: pointer;
}
.ops-two-col { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 14px; }
.heat-list { display: grid; gap: 10px; }
.heat-row { display: grid; grid-template-columns: 140px 1fr 115px; align-items: center; gap: 10px; font-size: 12.2px; }
.heat-bar-wrap { height: 9px; border-radius: 999px; background: rgba(15,23,42,0.07); overflow: hidden; }
.heat-bar { height: 100%; border-radius: 999px; background: linear-gradient(90deg, #38bdf8, #007aff); }
.heat-bar.hot { background: linear-gradient(90deg, #007aff, #0ea5e9); }
.heat-val { text-align: right; color: #334155; font-weight: 700; }
.sim-result { display: grid; gap: 8px; }
.sim-row {
  display: flex; justify-content: space-between; gap: 10px; flex-wrap: wrap;
  padding: 10px 12px; border-radius: 12px; background: rgba(15,23,42,0.04); font-size: 12.5px;
}
.sim-placeholder {
  padding: 18px; border-radius: 12px; border: 1px dashed rgba(0,122,255,0.28);
  text-align: center; color: #64748b; font-size: 12.5px;
}
</style>
