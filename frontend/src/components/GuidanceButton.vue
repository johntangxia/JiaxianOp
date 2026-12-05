<script setup lang="ts">
import { inject } from "vue";
import { guidanceKey } from "../guidance/context";
import type { GuidanceContext, GuidanceId } from "../guidance/types";
const props = defineProps<{ id: GuidanceId; label: string; page?: boolean; context?: GuidanceContext }>();
const controller = inject(guidanceKey);
function open(event: MouseEvent) { controller?.open(props.id, props.context, event.currentTarget as HTMLElement, !!props.page); }
</script>

<template>
  <button
    type="button"
    class="guidance-button ios-pressable"
    :class="{ page }"
    :aria-label="`查看${label}说明`"
    :title="`查看${label}说明`"
    @click.stop.prevent="open"
  >
    {{ page ? "看板说明" : "ⓘ" }}
  </button>
</template>

<style scoped>
.guidance-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 0;
  background: transparent;
  color: var(--apple-blue);
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
  min-width: 26px;
  min-height: 26px;
  padding: 0 5px;
  border-radius: 999px;
  vertical-align: middle;
}
@media (hover: hover) {
  .guidance-button:hover {
    background: rgba(0, 122, 255, 0.1);
  }
}
.guidance-button:focus-visible {
  outline: 2px solid var(--apple-blue);
  outline-offset: 2px;
}
.guidance-button.page {
  border: 1px solid rgba(0, 122, 255, 0.2);
  background: rgba(255, 255, 255, 0.72);
  color: var(--ink-primary);
  font-size: 12.5px;
  font-weight: 600;
  min-height: 32px;
  padding: 0 12px;
  white-space: nowrap;
}
@media (hover: hover) {
  .guidance-button.page:hover {
    border-color: rgba(0, 122, 255, 0.36);
    background: rgba(0, 122, 255, 0.08);
    color: var(--apple-blue);
  }
}
</style>
