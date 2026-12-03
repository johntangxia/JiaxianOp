<script setup lang="ts">
import { viewer } from '../../community/state';
</script>

<template>
  <section class="community-panel community-profile">
    <div class="community-profile-intro">
      <span class="community-avatar" aria-hidden="true">{{ viewer?.displayName.slice(0, 1) }}</span>
      <div><h1>我的</h1><p>{{ viewer?.displayName }}{{ viewer?.demo ? ' · 演示账号' : '' }}</p></div>
    </div>
    <div v-if="viewer?.canOpenOperations" class="community-ops">
      <RouterLink to="/">运营分析平台 <span aria-hidden="true">↗</span></RouterLink>
      <p v-if="viewer.demo" class="community-muted">演示环境 · 所有用户可打开</p>
    </div>
  </section>
</template>
