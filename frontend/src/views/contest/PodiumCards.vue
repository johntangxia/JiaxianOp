<script setup lang="ts">
import type { ContestEntry } from "../../api/types";
import { formatScore, medalClass, rankMove, scoreChangeText } from "../../utils/contest";

defineProps<{ entries: ContestEntry[] }>();
const emit = defineEmits<{ open: [entry: ContestEntry] }>();
</script>

<template>
  <div class="podium">
    <div
      v-for="(entry, idx) in entries.slice(0, 3)"
      :key="entry.channelId"
      class="panel card ios-specular-card ios-stagger-in ios-pressable"
      :class="medalClass(entry.rank)"
      :style="{ '--stagger': idx }"
      @click="emit('open', entry)"
    >
      <div class="card-top">
        <span class="rank-pill" :class="medalClass(entry.rank)">第 {{ entry.rank }} 名</span>
        <span :class="{ 'rate-up': rankMove(entry.rankChange).kind === 'up', 'rate-down': rankMove(entry.rankChange).kind === 'down', 'rate-none': rankMove(entry.rankChange).kind === 'flat' || rankMove(entry.rankChange).kind === 'none' }" class="move">
          {{ rankMove(entry.rankChange).text }}
        </span>
      </div>
      <div class="name">{{ entry.name }}</div>
      <div class="score">{{ formatScore(entry.score) }}<small>分</small></div>
      <div class="sub muted">分数 {{ scoreChangeText(entry.scoreChange) }}</div>
      <div class="strengths muted">最强：{{ entry.strongest ?? "—" }} · 最弱：{{ entry.weakest ?? "—" }}</div>
    </div>
  </div>
</template>

<style scoped>
.podium {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
  gap: 16px;
}
.card {
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.card.medal-gold {
  box-shadow:
    0 0 0 1.5px rgba(0, 122, 255, 0.24),
    0 12px 30px -14px rgba(0, 122, 255, 0.22);
}
.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.rank-pill {
  display: inline-flex;
  align-items: center;
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  font-size: 12px;
  font-weight: 660;
  background: var(--surface-subtle);
  color: var(--ink-secondary);
}
.rank-pill.medal-gold {
  background: var(--surface-blue-tint);
  color: var(--apple-blue);
}
.rank-pill.medal-silver {
  background: rgba(118, 118, 128, 0.12);
  color: var(--ink-primary);
}
.rank-pill.medal-bronze {
  background: var(--surface-orange-tint);
  color: #b45309;
}
.move {
  font-size: 12.5px;
  font-variant-numeric: tabular-nums;
}
.name {
  margin-top: 6px;
  font-size: 19px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--ink-primary);
}
.score {
  margin-top: 6px;
  font-size: 34px;
  font-weight: 720;
  letter-spacing: -0.03em;
  line-height: 1.08;
  color: var(--apple-blue);
  font-variant-numeric: tabular-nums;
}
.score small {
  margin-left: 3px;
  font-size: 13.5px;
  font-weight: 560;
  color: var(--ink-muted);
}
.sub {
  margin-top: 4px;
  font-variant-numeric: tabular-nums;
}
.strengths {
  margin-top: 6px;
  padding-top: 8px;
  border-top: 1px solid rgba(0, 0, 0, 0.055);
}
</style>
