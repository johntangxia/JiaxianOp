<script setup lang="ts">
import { ref } from 'vue';
import HomeView from './views/HomeView.vue';
import LearningCenter from './views/LearningCenter.vue';
import LearningPlayer from './components/LearningPlayer.vue';

const view = ref<'home' | 'learning'>('home');

function goHome() {
  view.value = 'home';
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function openLearning() {
  view.value = 'learning';
  window.scrollTo({ top: 0, behavior: 'smooth' });
}
</script>

<template>
  <div class="ai-learning-apple-skin" data-testid="ai-learning-channel">
    <HomeView v-if="view === 'home'" @learning="openLearning" />
    <LearningCenter v-else @back="goHome" />
    <LearningPlayer />
  </div>
</template>

<style>
/* =====================================================================
   PURE SKIN MIGRATION · Apple Liquid Glass Tokens for jiaxianAILearning
   100% preserves original layout, content & interactions; only reskins
   surface tokens, accent palette, frosted blur, radii, and elevation.
   ===================================================================== */
.ai-learning-apple-skin {
  --ground: transparent;
  --surface: rgba(255, 255, 255, 0.84);
  --surface-2: rgba(255, 255, 255, 0.68);
  --surface-3: rgba(0, 122, 255, 0.10);
  --ink: #1d1d1f;
  --ink-2: #485263;
  --muted: #6e7687;
  --border: rgba(15, 23, 42, 0.08);
  --border-strong: rgba(15, 23, 42, 0.14);
  --accent: #007aff;
  --accent-ink: #0051d5;
  --accent-soft: rgba(0, 122, 255, 0.11);
  --accent-line: rgba(0, 122, 255, 0.28);
  --live: #ff3b30;

  --l1: #007aff;
  --l2: #0ea5e9;
  --l3: #5856d6;
  --l4: #af52de;
  --l5: #1d1d1f;

  --b-basics: #007aff;
  --b-tools: #0ea5e9;
  --b-dev: #5856d6;
  --b-arch: #5856d6;
  --b-strategy: #059669;

  --shadow: 0 12px 30px -16px rgba(0, 81, 213, 0.24), inset 0 1px 0 rgba(255, 255, 255, 0.82);
  --shadow-card: 0 10px 26px -16px rgba(15, 23, 42, 0.18), inset 0 1px 0 rgba(255, 255, 255, 0.85);
  --font-sans: -apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', 'Hiragino Sans GB', sans-serif;
  --font-mono: ui-monospace, 'SF Mono', 'Menlo', monospace;
  --maxw: 1180px;

  font-family: var(--font-sans);
  color: var(--ink);
}

/* Apple Liquid Glass tactile polish on original components */
.ai-learning-apple-skin .viewport {
  margin-top: 2px !important;
  width: 100%;
}
.ai-learning-apple-skin .page {
  display: grid !important;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  min-width: 100%;
}
.ai-learning-apple-skin .bcard {
  display: block !important;
  width: 100%;
  aspect-ratio: 16 / 9;
  min-height: 196px;
  border-radius: 18px !important;
  border: 1px solid rgba(255, 255, 255, 0.65);
  box-shadow: 0 14px 32px -18px rgba(0, 48, 128, 0.34) !important;
}
@media (max-width: 820px) {
  .ai-learning-apple-skin .page {
    grid-template-columns: 1fr;
  }
}
.ai-learning-apple-skin .toolbar {
  padding: 10px 14px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(18px) saturate(160%);
  -webkit-backdrop-filter: blur(18px) saturate(160%);
  border: 1px solid rgba(255, 255, 255, 0.75);
  box-shadow: 0 8px 24px -14px rgba(15, 23, 42, 0.14);
}
.ai-learning-apple-skin .card,
.ai-learning-apple-skin .panel,
.ai-learning-apple-skin .dialog {
  backdrop-filter: blur(16px) saturate(150%);
  -webkit-backdrop-filter: blur(16px) saturate(150%);
  border-radius: 18px !important;
}
.ai-learning-apple-skin .s.on,
.ai-learning-apple-skin .c.on {
  background: linear-gradient(135deg, #007aff, #0051d5) !important;
  color: #ffffff !important;
  box-shadow: 0 6px 14px -6px rgba(0, 122, 255, 0.65);
}
.ai-learning-apple-skin .my-learning {
  background: linear-gradient(135deg, rgba(0, 122, 255, 0.12), rgba(14, 165, 233, 0.12)) !important;
  border-color: rgba(0, 122, 255, 0.34) !important;
  color: #0051d5 !important;
}
.ai-learning-apple-skin .my-learning:hover {
  background: #007aff !important;
  color: #ffffff !important;
}
.ai-learning-apple-skin .search {
  background: rgba(255, 255, 255, 0.9) !important;
  border-radius: 999px !important;
}
.ai-learning-apple-skin .dot.on {
  background: #007aff !important;
}
</style>
