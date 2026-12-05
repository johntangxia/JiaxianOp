<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from "vue";
import { useLiquidGlass } from "../composables/useLiquidGlass";

const { clarity, setDragging } = useLiquidGlass();
const dragging = ref(false);
const releaseWave = ref(0);
let releaseTimer: ReturnType<typeof setTimeout> | undefined;

function setActiveDrag(next: boolean) {
  const wasDragging = dragging.value;
  dragging.value = next;
  setDragging(next);
  if (wasDragging && !next) {
    releaseWave.value += 1;
    if (releaseTimer) clearTimeout(releaseTimer);
    releaseTimer = setTimeout(() => {
      releaseWave.value = 0;
    }, 560);
  }
}
onBeforeUnmount(() => {
  if (releaseTimer) clearTimeout(releaseTimer);
  setDragging(false);
});
const modeLabel = computed(() =>
  clarity.value <= 25 ? "高对比磨砂" : clarity.value >= 75 ? "极清折射" : "标准液态玻璃",
);
const fillStyle = computed(() => ({ width: `${clarity.value}%` }));
const thumbStyle = computed(() => ({ left: `${clarity.value}%` }));
</script>

<template>
  <label
    class="lg-slider-pill"
    :class="{ 'is-dragging': dragging }"
    :title="`iOS 27 液态玻璃通透度：${clarity}%（${modeLabel}）`"
  >
    <svg class="lg-slider-icon" viewBox="0 0 20 20" fill="none" aria-hidden="true">
      <path d="M3.5 6h13M3.5 14h13" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" />
      <circle cx="7.5" cy="6" r="2.1" fill="currentColor" />
      <circle cx="12.5" cy="14" r="2.1" fill="currentColor" />
    </svg>
    <span class="lg-slider-label">通透度</span>
    <span class="lg-slider-control">
      <span class="lg-track" aria-hidden="true">
        <span class="lg-track-fill" :style="fillStyle"></span>
      </span>
      <!-- Authentic iOS 27 Transient Liquid Glass Thumb: pure GPU scale into crystal lens on drag -->
      <span class="lg-liquid-thumb" :style="thumbStyle" aria-hidden="true"></span>
      <span v-if="releaseWave" :key="releaseWave" class="lg-slider-release-ring" :style="thumbStyle" aria-hidden="true"></span>
      <Transition name="ios-bubble">
        <span v-if="dragging" class="lg-thumb-bubble" :style="thumbStyle" aria-hidden="true">{{ clarity }}%</span>
      </Transition>
      <input
        v-model.number="clarity"
        class="lg-range"
        type="range"
        min="0"
        max="100"
        step="2"
        aria-label="液态玻璃通透度"
        :aria-valuetext="`${clarity}% ${modeLabel}`"
        @pointerdown="setActiveDrag(true)"
        @pointerup="setActiveDrag(false)"
        @pointercancel="setActiveDrag(false)"
        @blur="setActiveDrag(false)"
      />
    </span>
  </label>
</template>

<style scoped>
.lg-slider-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 4px 10px;
  border-radius: 999px;
  color: var(--ink-secondary);
  font-size: 12px;
  font-weight: 540;
  white-space: nowrap;
  cursor: pointer;
  user-select: none;
  transition: background-color 160ms ease-out, color 160ms ease-out;
}
@media (hover: hover) {
  .lg-slider-pill:hover {
    background: rgba(0, 0, 0, 0.045);
    color: var(--ink-primary);
  }
}
.lg-slider-icon {
  width: 14px;
  height: 14px;
  color: var(--apple-blue);
  flex: none;
}
.lg-slider-label {
  letter-spacing: -0.01em;
}
.lg-slider-control {
  position: relative;
  display: inline-flex;
  align-items: center;
  width: 58px;
  height: 22px;
}
.lg-track {
  position: relative;
  width: 100%;
  height: 5px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.11);
  overflow: hidden;
  transition: transform 200ms var(--ease-ios-settle);
}
.lg-slider-pill.is-dragging .lg-track {
  transform: scaleY(1.35);
}
.lg-track-fill {
  position: absolute;
  inset: 0 auto 0 0;
  border-radius: 999px;
  background: var(--apple-blue);
}

/* Resting solid Apple pill thumb -> Transient Liquid Glass magnified droplet via pure GPU scale */
.lg-liquid-thumb {
  position: absolute;
  top: 50%;
  width: 18px;
  height: 14px;
  border-radius: 999px;
  transform: translate(-50%, -50%) scale(1);
  pointer-events: none;
  background: #ffffff;
  box-shadow:
    0 0 0 1px rgba(0, 0, 0, 0.14),
    inset 0 1px 0 #ffffff,
    0 2px 6px rgba(0, 0, 0, 0.16);
  transition:
    transform 240ms var(--ease-ios-spring),
    background-color 180ms ease-out,
    box-shadow 180ms ease-out,
    backdrop-filter 180ms ease-out;
}
@media (hover: hover) {
  .lg-slider-pill:hover .lg-liquid-thumb {
    transform: translate(-50%, -50%) scale(1.18, 1.12);
    background: rgba(255, 255, 255, 0.9);
    box-shadow:
      0 0 0 1px rgba(0, 0, 0, 0.15),
      inset 0 1.5px 0 #ffffff,
      0 4px 10px rgba(0, 0, 0, 0.16);
  }
}
/* iOS 27 Signature Transient Liquid Glass Expansion while actively dragging */
.lg-slider-pill.is-dragging .lg-liquid-thumb {
  transform: translate(-50%, -50%) scale(1.78, 1.52);
  background: rgba(255, 255, 255, 0.34);
  -webkit-backdrop-filter: blur(6px) saturate(210%) brightness(1.08);
  backdrop-filter: blur(6px) saturate(210%) brightness(1.08);
  box-shadow:
    0 0 0 1px rgba(0, 0, 0, 0.16),
    inset 0 1.5px 1px rgba(255, 255, 255, 0.98),
    inset 0 -1px 1.5px rgba(0, 0, 0, 0.08),
    0 8px 18px -4px rgba(0, 0, 0, 0.22);
}

/* Miniature concentric water ring on slider thumb release */
@keyframes lg-thumb-release-wave {
  0% {
    transform: translate(-50%, -50%) scale(0.8);
    opacity: 0.9;
  }
  100% {
    transform: translate(-50%, -50%) scale(2.45);
    opacity: 0;
  }
}

.lg-slider-release-ring {
  position: absolute;
  top: 50%;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  pointer-events: none;
  border: 1.4px solid rgba(255, 255, 255, 0.95);
  box-shadow:
    0 0 0 1px rgba(0, 0, 0, 0.12),
    inset 0 0 4px rgba(255, 255, 255, 0.7);
  animation: lg-thumb-release-wave 500ms cubic-bezier(0.14, 0.86, 0.28, 1) forwards;
}

.lg-thumb-bubble {
  position: absolute;
  bottom: calc(100% + 10px);
  transform: translate(-50%, 0);
  transform-origin: bottom center;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.94);
  -webkit-backdrop-filter: blur(14px) saturate(180%);
  backdrop-filter: blur(14px) saturate(180%);
  color: var(--ink-primary);
  font-size: 11px;
  font-weight: 680;
  font-variant-numeric: tabular-nums;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.1), 0 6px 14px -4px rgba(0, 0, 0, 0.18);
  pointer-events: none;
}

.lg-range {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  margin: 0;
  opacity: 0;
  cursor: pointer;
}
.lg-range:focus-visible ~ .lg-liquid-thumb,
.lg-slider-control:has(.lg-range:focus-visible) .lg-liquid-thumb {
  outline: 2px solid var(--apple-blue);
  outline-offset: 3px;
}
@media (max-width: 980px) {
  .lg-slider-label { display: none; }
  .lg-slider-control { width: 46px; }
}
@media (max-width: 680px) {
  .lg-slider-pill { display: none; }
}
</style>
