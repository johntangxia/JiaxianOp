<script setup lang="ts">
import type { Segment } from "../../api/types";
import { SEGMENTS } from "../../utils/segment";

defineProps<{ counts: Record<Segment, number>; selected: Segment | undefined }>();
const emit = defineEmits<{ select: [segment: Segment | undefined] }>();
</script>

<template>
  <div class="segment-cards">
    <button
      v-for="(s, idx) in SEGMENTS"
      :key="s.value"
      type="button"
      class="segment-card ios-specular-card ios-stagger-in ios-pressable"
      :class="{ active: selected === s.value }"
      :style="{ '--stagger': idx }"
      @click="emit('select', selected === s.value ? undefined : s.value)"
    >
      <el-tag :type="s.tagType" size="small" effect="plain">{{ s.name }}</el-tag>
      <span class="count">{{ counts[s.value] ?? 0 }}</span>
    </button>
  </div>
</template>

<style scoped>
.segment-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
}
.segment-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
  padding: 15px 16px;
  border: 1px solid transparent;
  border-radius: var(--radius-card);
  background: #ffffff;
  box-shadow: var(--shadow-card);
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  transition:
    transform 260ms var(--ease-ios-spring),
    box-shadow 220ms var(--ease-ios-out),
    background-color 180ms ease-out;
}
@media (hover: hover) {
  .segment-card:hover {
    transform: translateY(-2px);
    box-shadow: var(--shadow-card-hover);
  }
}
.segment-card.active {
  background: rgba(0, 122, 255, 0.05);
  box-shadow:
    0 0 0 2px var(--apple-blue),
    0 12px 28px -12px rgba(0, 122, 255, 0.28);
}
.count {
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.03em;
  color: var(--ink-primary);
  font-variant-numeric: tabular-nums;
}
</style>
