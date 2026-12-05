<script setup lang="ts">
import type { RouteLocationRaw } from "vue-router";

defineProps<{ items: Array<{ label: string; to?: RouteLocationRaw }> }>();
</script>

<template>
  <nav class="crumbs-wrap" aria-label="页面路径">
    <el-breadcrumb separator="›" class="crumbs lg-capsule">
      <el-breadcrumb-item v-for="(item, index) in items" :key="index" :to="item.to">{{ item.label }}</el-breadcrumb-item>
    </el-breadcrumb>
  </nav>
</template>

<style scoped>
.crumbs-wrap {
  display: flex;
}
.crumbs {
  display: inline-flex;
  align-items: center;
  padding: 7px 14px;
  font-size: 13px;
}
.crumbs :deep(.el-breadcrumb__inner),
.crumbs :deep(.el-breadcrumb__inner a) {
  font-weight: 580;
  color: var(--ink-secondary);
}
.crumbs :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) {
  color: var(--ink-primary);
  font-weight: 640;
}
</style>
