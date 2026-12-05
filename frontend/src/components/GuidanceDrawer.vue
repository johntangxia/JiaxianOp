<script setup lang="ts">
import { computed, inject } from "vue";
import { guidanceKey } from "../guidance/context";
import { ratioExample } from "../guidance/examples";
import { getGuidance } from "../guidance/catalog";
import { getGuidanceDetail } from "../guidance/details";
const controller = inject(guidanceKey)!;
const example = computed(() => {
  const text = controller.state.context?.exampleText;
  if (text) return typeof text === "function" ? text() : text;
  const value = controller.state.context?.example;
  const input = typeof value === "function" ? value() : value;
  return input ? ratioExample(input, input) : null;
});
const content = computed(() => controller.state.id ? getGuidance(controller.state.id) : null);
const detail = computed(() => controller.state.id ? getGuidanceDetail(controller.state.id) : null);
</script>
<template>
  <el-drawer :model-value="!!content" :size="'min(520px, 100vw)'" :modal="false" :lock-scroll="false" :close-on-click-modal="false" :title="content?.title ?? '说明'" @close="controller.close" @closed="controller.restoreFocus">
    <article v-if="content && detail" class="guidance-content">
      <section><h3>含义与范围</h3><p>{{ content.meaning }}</p></section>
      <section><h3>怎么算</h3><p>{{ content.calculation }}</p></section>
      <section v-if="example"><h3>当前数据示例</h3><p>{{ example }}</p></section>
      <section v-else-if="content.illustration"><h3>示意例子</h3><p>{{ content.illustration }}</p></section>
      <section><h3>怎么看</h3><ul><li v-for="item in detail.reading" :key="item">{{ item }}</li></ul></section>
      <section><h3>怎么分析</h3><ol><li v-for="item in detail.analysis" :key="item">{{ item }}</li></ol></section>
      <section><h3>价值分析</h3><ul><li v-for="item in detail.value" :key="item">{{ item }}</li></ul></section>
      <section><h3>注意事项</h3><p>{{ content.caution }}</p></section>
      <section v-if="detail.related?.length"><h3>相关说明</h3><div class="related"><button v-for="id in detail.related" :key="id" type="button" @click="controller.open(id)">{{ getGuidance(id).title }} →</button></div></section>
      <p class="guidance-footnote">本项目使用模拟数据验证分析方案；请结合实际业务和数据质量判断。</p>
    </article>
  </el-drawer>
</template>
<style scoped>
.guidance-content {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.guidance-content section {
  margin: 0;
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
}

.guidance-content h3 {
  color: var(--ink-primary);
  font-size: 14px;
  font-weight: 680;
  letter-spacing: -0.015em;
  margin: 0 0 6px;
}

.guidance-content p {
  color: var(--ink-secondary);
  font-size: 13.5px;
  line-height: 1.72;
  white-space: pre-line;
  margin: 0;
}

.guidance-content ul,
.guidance-content ol {
  color: var(--ink-secondary);
  font-size: 13.5px;
  line-height: 1.72;
  margin: 0;
  padding-left: 1.35em;
}

.guidance-content li + li {
  margin-top: 6px;
}

.related {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.related button {
  color: var(--apple-blue);
  background: var(--surface-blue-tint);
  border: 1px solid rgba(0, 122, 255, 0.16);
  border-radius: var(--radius-pill);
  padding: 6px 12px;
  cursor: pointer;
  font: inherit;
  font-size: 12.5px;
  font-weight: 600;
  transition:
    background-color 180ms ease-out,
    transform 220ms var(--ease-ios-spring),
    box-shadow 180ms ease-out;
}

.related button:hover {
  background: var(--surface-blue-tint-strong);
  box-shadow: 0 4px 12px -4px rgba(0, 122, 255, 0.25);
}

.related button:active {
  transform: scale(0.95);
}

.related button:focus-visible {
  outline: 2px solid var(--apple-blue);
  outline-offset: 2px;
}

.guidance-footnote {
  color: var(--ink-muted) !important;
  font-size: 12px !important;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
  padding-top: 14px;
  margin-top: 4px !important;
}
</style>
