<script setup lang="ts">
import { computed } from "vue";
import GuidanceButton from "../../components/GuidanceButton.vue";
import type { Granularity } from "../../api/types";
import { useCountUp } from "../../composables/useCountUp";
import { formatNumber, formatPeriod, formatRate, rateClass } from "../../utils/format";
import type { Kpis } from "../../utils/kpi";

const props = defineProps<{ kpis: Kpis; granularity: Granularity }>();

const totalPvTarget = computed(() => props.kpis.totalPv);
const latestPvTarget = computed(() => props.kpis.latest?.pv ?? null);
const forecastTarget = computed(() => props.kpis.nextForecast?.value ?? null);

const animatedTotalPv = useCountUp(totalPvTarget);
const animatedLatestPv = useCountUp(latestPvTarget);
const animatedForecast = useCountUp(forecastTarget);
</script>

<template>
  <div class="kpi-row">
    <!-- Lead Hero Card: Radiant Apple System Blue-to-Teal Liquid Atmosphere -->
    <article class="kpi kpi-hero ios-stagger-in ios-specular-card">
      <div class="kpi-head">
        <div class="kpi-label">所选周期合计 PV <GuidanceButton id="metric.pv" label="浏览量 PV" /></div>
        <span class="hero-glass-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none">
            <path d="M2.5 12s3.5-6.5 9.5-6.5 9.5 6.5 9.5 6.5-3.5 6.5-9.5 6.5S2.5 12 2.5 12Z" stroke="currentColor" stroke-width="1.8" />
            <circle cx="12" cy="12" r="3" stroke="currentColor" stroke-width="1.8" />
          </svg>
        </span>
      </div>
      <div class="kpi-hero-body">
        <div>
          <div class="kpi-value">{{ formatNumber(animatedTotalPv ?? kpis.totalPv) }}</div>
          <div v-if="kpis.latest" class="kpi-hero-pills">
            <span class="hero-pill">环比 {{ formatRate(kpis.latest.momRate) }}</span>
            <span class="hero-pill">同比 {{ formatRate(kpis.latest.yoyRate) }}</span>
          </div>
        </div>
        <svg class="hero-wave" viewBox="0 0 180 54" fill="none" aria-hidden="true">
          <defs>
            <linearGradient id="kpiWaveFill" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stop-color="#ffffff" stop-opacity="0.34" />
              <stop offset="100%" stop-color="#ffffff" stop-opacity="0" />
            </linearGradient>
          </defs>
          <path d="M4 46 C 32 42, 46 28, 72 31 C 98 34, 114 14, 142 16 C 158 17, 168 9, 174 7 L 174 52 L 4 52 Z" fill="url(#kpiWaveFill)" />
          <path d="M4 46 C 32 42, 46 28, 72 31 C 98 34, 114 14, 142 16 C 158 17, 168 9, 174 7" stroke="#ffffff" stroke-width="2.4" stroke-linecap="round" />
          <circle cx="174" cy="7" r="3.5" fill="#ffffff" />
        </svg>
      </div>
    </article>

    <!-- Card 2: Latest Completed Period -->
    <article class="panel kpi ios-stagger-in ios-specular-card">
      <div class="kpi-head">
        <div class="kpi-label">
          最近已结束周期
          <span v-if="kpis.latest" class="muted">（{{ formatPeriod(kpis.latest.periodStart, granularity) }}）</span>
        </div>
        <span class="ios-app-icon kpi-badge-teal" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none">
            <path d="M4 16l5-5 4 3 7-8" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
            <path d="M16 6h4v4" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </span>
      </div>
      <template v-if="kpis.latest">
        <div class="kpi-value">{{ formatNumber(animatedLatestPv ?? kpis.latest.pv) }}</div>
        <div class="kpi-sub">
          <span class="delta-chip">环比 <strong :class="rateClass(kpis.latest.momRate)">{{ formatRate(kpis.latest.momRate) }}</strong></span>
          <span class="delta-chip">同比 <strong :class="rateClass(kpis.latest.yoyRate)">{{ formatRate(kpis.latest.yoyRate) }}</strong></span>
        </div>
      </template>
      <div v-else class="kpi-value rate-none">—</div>
    </article>

    <!-- Card 3: Next Period Forecast -->
    <article class="panel kpi ios-stagger-in ios-specular-card">
      <div class="kpi-head">
        <div class="kpi-label">
          下一期预测
          <span v-if="kpis.nextForecast" class="muted">（{{ formatPeriod(kpis.nextForecast.periodStart, granularity) }}）</span>
        </div>
        <span class="ios-app-icon kpi-badge-coral" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none">
            <path d="M12 3l2.2 5.8L20 11l-5.8 2.2L12 19l-2.2-5.8L4 11l5.8-2.2L12 3Z" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" />
          </svg>
        </span>
      </div>
      <template v-if="kpis.nextForecast">
        <div class="kpi-value forecast">{{ formatNumber(animatedForecast ?? kpis.nextForecast.value) }}</div>
        <div class="kpi-sub">
          <span class="forecast-pill">
            区间 {{ formatNumber(kpis.nextForecast.lower) }} ~ {{ formatNumber(kpis.nextForecast.upper) }}
          </span>
        </div>
      </template>
      <div v-else class="kpi-value rate-none">—</div>
    </article>
  </div>
</template>

<style scoped>
.kpi-row {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
}

.kpi {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: 142px;
  box-sizing: border-box;
}

.kpi-hero {
  border-radius: var(--radius-panel);
  padding: 20px 24px;
  color: #ffffff;
  background: linear-gradient(155deg, #0a84ff 0%, #007aff 100%);
  box-shadow:
    inset 0 1.5px 0 rgba(255, 255, 255, 0.34),
    0 14px 32px -14px rgba(0, 122, 255, 0.5);
  transition: transform 280ms var(--ease-ios-spring), box-shadow 260ms var(--ease-ios-out);
}
@media (hover: hover) {
  .kpi-hero:hover {
    transform: translateY(-2px);
    box-shadow:
      inset 0 1.5px 0 rgba(255, 255, 255, 0.44),
      0 20px 40px -14px rgba(0, 122, 255, 0.58);
  }
}
.kpi-hero .kpi-label {
  color: rgba(255, 255, 255, 0.88);
  font-weight: 560;
}
.kpi-hero :deep(.guidance-button) {
  color: rgba(255, 255, 255, 0.92);
}
.kpi-hero :deep(.guidance-button:hover) {
  background: rgba(255, 255, 255, 0.18);
}

.kpi-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.kpi-label {
  color: var(--ink-secondary);
  font-size: 13px;
  font-weight: 560;
}
.hero-glass-icon {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  display: inline-grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.22);
  border: 1px solid rgba(255, 255, 255, 0.34);
  backdrop-filter: blur(10px);
  color: #ffffff;
}
.hero-glass-icon svg {
  width: 19px;
  height: 19px;
}

.kpi-badge-teal,
.kpi-badge-coral {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  flex: none;
  background: #f5f5f7;
  color: var(--apple-blue);
  box-shadow: inset 0 1px 0 #ffffff, 0 0 0 1px rgba(0, 0, 0, 0.06);
}
.kpi-badge-coral {
  color: var(--ink-primary);
}
.kpi-badge-teal::before,
.kpi-badge-coral::before {
  display: none;
}
.kpi-badge-teal svg,
.kpi-badge-coral svg {
  width: 17px;
  height: 17px;
}

.kpi-hero-body {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-top: 8px;
}
.kpi-value {
  margin-top: 8px;
  font-size: 32px;
  font-weight: 720;
  letter-spacing: -0.03em;
  line-height: 1.1;
}
.kpi-hero .kpi-value {
  font-size: 36px;
  margin-top: 2px;
}
.kpi-value.forecast {
  color: var(--ink-primary);
}

.kpi-hero-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.hero-pill {
  padding: 4px 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.3);
  backdrop-filter: blur(10px);
  font-size: 12px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.hero-wave {
  width: 158px;
  height: 50px;
  flex: none;
  opacity: 0.94;
}

.kpi-sub {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
  font-size: 12.5px;
}
.delta-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #f5f5f7;
  color: var(--ink-secondary);
}
.forecast-pill {
  display: inline-flex;
  align-items: center;
  padding: 4px 11px;
  border-radius: 999px;
  background: #f5f5f7;
  color: var(--ink-secondary);
  font-weight: 590;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 1020px) {
  .kpi-row {
    grid-template-columns: 1fr;
  }
  .hero-wave {
    width: 120px;
  }
}
</style>
