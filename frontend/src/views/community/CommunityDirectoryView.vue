<script setup lang="ts">
import { inject } from 'vue';
import { communityCatalogKey } from '../../community/viewContext';
const catalog = inject(communityCatalogKey)!;
const groups = [
  { type: 'COMPOSITE', name: '综合频道' },
  { type: 'DOMAIN', name: '领域频道' },
];
</script>

<template>
  <section class="community-panel">
    <div class="community-page-top"><h1>全部频道 · {{ catalog.length }}</h1><RouterLink to="/community">返回首页</RouterLink></div>
    <div v-for="group in groups" :key="group.type" class="community-channel-group">
      <h2>{{ group.name }}</h2>
      <div class="community-channel-grid">
        <RouterLink v-for="row in catalog.filter(item => item.type === group.type)" :key="row.id"
          :to="'/community/channels/' + row.key">{{ row.label }}</RouterLink>
      </div>
    </div>
  </section>
</template>
