<script setup lang="ts">
import { computed, ref } from 'vue';
import { resolveExpertTier, type ExpertTierInfo } from '../../community/expertTier';

const props = withDefaults(defineProps<{
  name: string;
  variant?: 'compact' | 'full';
  interactive?: boolean;
}>(), {
  variant: 'compact',
  interactive: false,
});

const info = computed<ExpertTierInfo | null>(() => resolveExpertTier(props.name));
const crestSrc = computed(() =>
  info.value ? `/community-media/badges/crest_${info.value.tier}.png` : '',
);
const open = ref(false);
</script>

<template>
  <span
    v-if="info"
    class="expert-tier-wrap"
    @mouseenter="interactive ? (open = true) : undefined"
    @mouseleave="interactive ? (open = false) : undefined"
  >
    <!-- Direction B: Heraldic Breaking 3D Crest + Slanted Metallic Relief Nameplate -->
    <span
      class="expert-plaque"
      :class="[`is-${info.tier}`, `is-${variant}`, { 'is-interactive': interactive }]"
      :title="`${info.label} · ${info.points.toLocaleString()} 积分 (${info.percentile})`"
      @click.stop.prevent="interactive ? (open = !open) : undefined"
    >
      <img
        :src="crestSrc"
        alt=""
        class="expert-plaque-crest"
        decoding="async"
      />
      <span class="expert-plaque-bar-shell">
        <span class="expert-plaque-bar">
          <span class="expert-plaque-text">{{ variant === 'full' ? info.label : info.shortLabel }}</span>
        </span>
      </span>
    </span>

    <!-- Optional Liquid Glass hover popover on detail pages -->
    <div v-if="interactive && open" class="expert-tier-popover" :class="`is-${info.tier}`" role="tooltip">
      <div class="expert-tier-pop-head">
        <strong>{{ info.label }}</strong>
        <span>{{ info.percentile }}</span>
      </div>
      <div class="expert-tier-pop-pts">
        <span>{{ info.points.toLocaleString() }}</span>
        <small>专业贡献积分</small>
      </div>
      <div class="expert-tier-pop-bar">
        <i :style="{ width: `${info.progressPct}%` }" />
      </div>
      <p class="expert-tier-pop-sub">
        {{ info.nextTierLabel ? `距 ${info.nextTierLabel} 还需 ${(info.nextTierPoints! - info.points).toLocaleString()} 分` : '已达社区最高专家殿堂等级' }}
      </p>
      <p class="expert-tier-pop-perks">{{ info.perks }}</p>
    </div>
  </span>
</template>

<style scoped>
.expert-tier-wrap {
  position: relative;
  display: inline-flex;
  align-items: center;
  vertical-align: middle;
  flex-shrink: 0;
}

.expert-plaque {
  position: relative;
  display: inline-flex;
  align-items: center;
  user-select: none;
  line-height: 1;
  filter: drop-shadow(0 2px 4px rgba(15, 23, 42, 0.16));
}
.expert-plaque.is-interactive {
  cursor: pointer;
}

/* Oversized 3D skeuomorphic crest breaking above & below the metallic bar */
.expert-plaque-crest {
  position: relative;
  z-index: 2;
  display: block;
  object-fit: contain;
  flex-shrink: 0;
  pointer-events: none;
  filter: drop-shadow(0 2px 3px rgba(15, 23, 42, 0.28));
}
.expert-plaque.is-compact .expert-plaque-crest {
  width: 26px;
  height: 26px;
  margin-right: -11px;
}
.expert-plaque.is-full .expert-plaque-crest {
  width: 34px;
  height: 34px;
  margin-right: -14px;
}

/* Outer metallic chamfered bevel shell (creates real 1.2px beveled edge on all sides including slant!) */
.expert-plaque-bar-shell {
  position: relative;
  z-index: 1;
  display: inline-flex;
  padding: 1.25px;
  clip-path: polygon(0 0, 100% 0, calc(100% - 7px) 100%, 0 100%);
}
.expert-plaque.is-full .expert-plaque-bar-shell {
  padding: 1.5px;
  clip-path: polygon(0 0, 100% 0, calc(100% - 9px) 100%, 0 100%);
}

/* Inner brushed metallic nameplate strip */
.expert-plaque-bar {
  position: relative;
  display: inline-flex;
  align-items: center;
  overflow: hidden;
  white-space: nowrap;
  clip-path: polygon(0 0, 100% 0, calc(100% - 6px) 100%, 0 100%);
}
.expert-plaque.is-compact .expert-plaque-bar {
  height: 19px;
  padding: 0 11px 0 14px;
}
.expert-plaque.is-full .expert-plaque-bar {
  height: 24px;
  padding: 0 15px 0 18px;
  clip-path: polygon(0 0, 100% 0, calc(100% - 8px) 100%, 0 100%);
}

/* Brushed metallic horizontal micro-grain */
.expert-plaque-bar::before {
  content: '';
  position: absolute;
  inset: 0;
  background: repeating-linear-gradient(
    0deg,
    rgba(255, 255, 255, 0.14) 0px,
    rgba(255, 255, 255, 0.14) 1px,
    rgba(0, 0, 0, 0.03) 1px,
    rgba(0, 0, 0, 0.03) 2px
  );
  pointer-events: none;
}

.expert-plaque-text {
  position: relative;
  z-index: 1;
  font-weight: 800;
  letter-spacing: 0.06em;
  line-height: 1;
}
.expert-plaque.is-compact .expert-plaque-text {
  font-size: 11px;
}
.expert-plaque.is-full .expert-plaque-text {
  font-size: 12.5px;
}

/* --- DIAMOND (B2): Imperial Amethyst-Sapphire Prism & Iridescent White-Gold Bevel --- */
.expert-plaque.is-diamond .expert-plaque-bar-shell {
  background: linear-gradient(135deg, #ffffff 0%, #d8b4fe 32%, #a5b4fc 62%, #f5f3ff 82%, #6d28d9 100%);
}
.expert-plaque.is-diamond .expert-plaque-bar {
  background: linear-gradient(180deg, #3b267d 0%, #271a62 46%, #1b1348 78%, #2e2070 100%);
  color: #f8faff;
  text-shadow: 0 1px 2px rgba(15, 10, 42, 0.72), 0 0 8px rgba(196, 181, 253, 0.45);
}
.expert-plaque.is-diamond .expert-plaque-bar::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(110deg, transparent 20%, rgba(233, 213, 255, 0.55) 48%, transparent 76%);
  transform: translateX(-140%);
  animation: plaque-diamond-sheen 6s ease-in-out infinite;
  pointer-events: none;
}

/* --- GOLD: 18K Satin Champagne Gold --- */
.expert-plaque.is-gold .expert-plaque-bar-shell {
  background: linear-gradient(135deg, #fff8de 0%, #b88a2e 45%, #f5df9c 75%, #8a6214 100%);
}
.expert-plaque.is-gold .expert-plaque-bar {
  background: linear-gradient(180deg, #fbf0cb 0%, #e6c675 44%, #c99f44 76%, #e9cd83 100%);
  color: #5b3b06;
  text-shadow: 0 1px 0 rgba(255, 246, 214, 0.82);
}

/* --- SILVER: Radial Brushed Sterling Titanium --- */
.expert-plaque.is-silver .expert-plaque-bar-shell {
  background: linear-gradient(135deg, #ffffff 0%, #8f9cad 45%, #e3e8ef 75%, #697586 100%);
}
.expert-plaque.is-silver .expert-plaque-bar {
  background: linear-gradient(180deg, #f3f6fa 0%, #d5dde7 44%, #b3becd 76%, #dbe2eb 100%);
  color: #334155;
  text-shadow: 0 1px 0 rgba(255, 255, 255, 0.85);
}

@keyframes plaque-diamond-sheen {
  0%, 62% { transform: translateX(-140%); }
  84% { transform: translateX(140%); }
  100% { transform: translateX(140%); }
}

/* Hover / Click Popover */
.expert-tier-popover {
  position: absolute;
  top: calc(100% + 10px);
  left: 0;
  z-index: 40;
  width: 242px;
  padding: 12px 14px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(22px) saturate(180%);
  -webkit-backdrop-filter: blur(22px) saturate(180%);
  border: 1px solid rgba(15, 23, 42, 0.10);
  box-shadow: 0 16px 36px -14px rgba(15, 23, 42, 0.24), inset 0 1px 0 rgba(255, 255, 255, 0.95);
  color: #1d1d1f;
  text-align: left;
}
.expert-tier-pop-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12.5px;
  margin-bottom: 6px;
}
.expert-tier-pop-head span {
  font-size: 11px;
  font-weight: 600;
  color: #64748b;
}
.expert-tier-pop-pts {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 8px;
}
.expert-tier-pop-pts span {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
}
.expert-tier-pop-pts small {
  font-size: 11px;
  color: #64748b;
}
.expert-tier-pop-bar {
  height: 5px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.08);
  overflow: hidden;
  margin-bottom: 6px;
}
.expert-tier-pop-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #38bdf8, #2563eb, #6366f1);
}
.expert-tier-popover.is-gold .expert-tier-pop-bar i {
  background: linear-gradient(90deg, #e5be67, #b88628);
}
.expert-tier-popover.is-silver .expert-tier-pop-bar i {
  background: linear-gradient(90deg, #cbd5e1, #64748b);
}
.expert-tier-pop-sub {
  margin: 0 0 6px;
  font-size: 11px;
  color: #475569;
}
.expert-tier-pop-perks {
  margin: 0;
  padding-top: 6px;
  border-top: 1px solid rgba(15, 23, 42, 0.07);
  font-size: 10.5px;
  line-height: 1.45;
  color: #64748b;
}
</style>
