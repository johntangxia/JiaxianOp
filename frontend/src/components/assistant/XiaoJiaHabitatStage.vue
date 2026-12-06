<script setup lang="ts">
import type { PetHabitatSpec } from '../../assistant/habitatCatalog';

defineProps<{
  habitat: PetHabitatSpec | null;
  visible: boolean;
}>();
</script>

<template>
  <Transition name="xj-hab-sprout">
    <div
      v-if="visible && habitat"
      :key="habitat.id"
      class="xj-habitat-stage"
      :class="`fx-${habitat.motionStyle}`"
      :data-habitat-id="habitat.id"
      data-testid="xiaojia-habitat-stage"
      aria-hidden="true"
    >
      <!-- Ambient soft contact shadow onto card top rim -->
      <span class="xj-hab-shadow" />

      <!-- 3D Transparent C4D Miniature Habitat Diorama -->
      <img
        class="xj-hab-img"
        :src="habitat.imageUrl"
        :alt="habitat.name"
        draggable="false"
      />

      <!-- GPU-accelerated 120Hz habitat-specific micro-motion overlay -->
      <span v-if="habitat.motionStyle === 'circuit'" class="xj-hab-circuit-scan" />
      <span v-else-if="habitat.motionStyle === 'shimmer'" class="xj-hab-shimmer-glint" />

      <!-- Gentle drifting organic particles (petals / leaves / sparks / bubbles) -->
      <span
        v-if="habitat.motionStyle === 'petals' || habitat.motionStyle === 'sparks' || habitat.motionStyle === 'bubbles' || habitat.motionStyle === 'breeze'"
        class="xj-hab-particle p1"
      >{{ habitat.particleGlyph }}</span>
      <span
        v-if="habitat.motionStyle === 'sparks' || habitat.motionStyle === 'bubbles'"
        class="xj-hab-particle p2"
      >{{ habitat.particleGlyph }}</span>
    </div>
  </Transition>
</template>

<style scoped>
.xj-habitat-stage {
  position: absolute;
  left: 50%;
  bottom: -14px;
  width: 174px;
  height: 82px;
  transform: translateX(-50%);
  transform-origin: center bottom;
  pointer-events: none;
  z-index: 1;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}

.xj-hab-shadow {
  position: absolute;
  bottom: 2px;
  left: 50%;
  width: 78%;
  height: 12px;
  transform: translateX(-50%);
  border-radius: 999px;
  background: radial-gradient(ellipse at center, rgba(15, 23, 42, 0.2) 0%, rgba(15, 23, 42, 0) 74%);
}

.xj-hab-img {
  position: relative;
  width: 168px;
  max-height: 84px;
  object-fit: contain;
  display: block;
  filter: drop-shadow(0 6px 10px rgba(15, 23, 42, 0.14));
  transform-origin: center bottom;
}

/* Habitat-specific calm 120Hz GPU micro-motions */
.fx-breeze .xj-hab-img {
  animation: xj-hab-breeze 4.6s ease-in-out infinite;
}
.fx-cushion .xj-hab-img {
  animation: xj-hab-cushion 4.2s ease-in-out infinite;
}
.fx-shimmer .xj-hab-img,
.fx-circuit .xj-hab-img {
  animation: xj-hab-hover 5.2s ease-in-out infinite;
}
.fx-petals .xj-hab-img,
.fx-sparks .xj-hab-img,
.fx-bubbles .xj-hab-img {
  animation: xj-hab-breeze 4.8s ease-in-out infinite;
}

@keyframes xj-hab-breeze {
  0%, 100% { transform: skewX(0deg) scaleY(1); }
  50% { transform: skewX(1.35deg) scaleY(1.018); }
}

@keyframes xj-hab-cushion {
  0%, 100% { transform: scale(1, 1); }
  50% { transform: scale(1.018, 0.984); }
}

@keyframes xj-hab-hover {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-2px); }
}

/* Circuit blue energy scanline for Geek/Logistics habitats */
.xj-hab-circuit-scan {
  position: absolute;
  bottom: 18px;
  left: 18px;
  right: 18px;
  height: 10px;
  border-radius: 999px;
  background: linear-gradient(90deg, transparent 0%, rgba(0, 122, 255, 0.42) 50%, transparent 100%);
  filter: blur(3px);
  animation: xj-circuit-sweep 3.4s ease-in-out infinite;
}

@keyframes xj-circuit-sweep {
  0%, 100% { opacity: 0.15; transform: translateX(-22%) scaleX(0.6); }
  50% { opacity: 0.85; transform: translateX(22%) scaleX(0.95); }
}

/* Shimmer highlight glint for lamps/water/porcelain */
.xj-hab-shimmer-glint {
  position: absolute;
  bottom: 24px;
  left: 34%;
  width: 48px;
  height: 16px;
  border-radius: 999px;
  background: radial-gradient(ellipse at center, rgba(255, 255, 255, 0.78) 0%, transparent 72%);
  animation: xj-shimmer-pulse 3.6s ease-in-out infinite;
}

@keyframes xj-shimmer-pulse {
  0%, 100% { opacity: 0.15; transform: scale(0.85); }
  50% { opacity: 0.8; transform: scale(1.15); }
}

/* Gentle floating organic particles */
.xj-hab-particle {
  position: absolute;
  font-size: 12px;
  line-height: 1;
  pointer-events: none;
  z-index: 4;
}
.xj-hab-particle.p1 {
  right: 18px;
  bottom: 34px;
  animation: xj-particle-float 4.2s ease-in-out infinite;
}
.xj-hab-particle.p2 {
  left: 20px;
  bottom: 28px;
  font-size: 10px;
  animation: xj-particle-float 4.8s ease-in-out 1.4s infinite;
}

@keyframes xj-particle-float {
  0% { opacity: 0; transform: translate(0, 4px) scale(0.75) rotate(-8deg); }
  30% { opacity: 0.88; transform: translate(-4px, -10px) scale(1) rotate(4deg); }
  80% { opacity: 0.65; transform: translate(4px, -22px) scale(0.92) rotate(12deg); }
  100% { opacity: 0; transform: translate(8px, -30px) scale(0.7) rotate(18deg); }
}

/* Elastic sprout-in / fold-out transition */
.xj-hab-sprout-enter-active {
  transition: opacity 0.28s ease, transform 0.36s cubic-bezier(0.22, 1.42, 0.36, 1);
}
.xj-hab-sprout-leave-active {
  transition: opacity 0.22s ease, transform 0.24s ease-in;
}
.xj-hab-sprout-enter-from,
.xj-hab-sprout-leave-to {
  opacity: 0;
  transform: translateX(-50%) scale(0.68, 0.55) translateY(8px);
}

@media (prefers-reduced-motion: reduce) {
  .xj-hab-img,
  .xj-hab-circuit-scan,
  .xj-hab-shimmer-glint,
  .xj-hab-particle {
    animation: none !important;
  }
}
</style>
