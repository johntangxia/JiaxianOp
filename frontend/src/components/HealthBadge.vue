<script setup lang="ts">
import { onMounted, ref } from "vue";
import { fetchHealth } from "../api/health";

const status = ref<"checking" | "ok" | "down">("checking");

onMounted(async () => {
  try {
    await fetchHealth();
    status.value = "ok";
  } catch {
    status.value = "down";
  }
});
</script>

<template>
  <span class="health-pill" :class="`is-${status}`" role="status">
    <span class="ios-pulse-dot" :class="`is-${status}`" aria-hidden="true"></span>
    <span>{{ status === "ok" ? "实时流在线" : status === "down" ? "后端离线" : "检测中" }}</span>
  </span>
</template>

<style scoped>
.health-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  min-height: 30px;
  padding: 0 11px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  background: rgba(40, 180, 84, 0.11);
  color: #15803d;
}
.health-pill.is-down {
  background: rgba(255, 55, 95, 0.12);
  color: #c61a3d;
}
.health-pill.is-checking {
  background: rgba(255, 149, 0, 0.12);
  color: #b45309;
}
</style>
