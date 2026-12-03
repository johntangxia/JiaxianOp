<script setup lang="ts">
import { computed, inject } from 'vue';
import { useRoute } from 'vue-router';
import { communityCatalogKey } from '../../community/viewContext';
const catalog = inject(communityCatalogKey)!;
const route = useRoute();
const current = computed(() => catalog.value.find(row => row.key === route.query.channel)?.key ?? 'recommended');
const back = computed(() => current.value === 'recommended' ? '/community' : '/community/channels/' + current.value);
const groups = [
  { type: 'COMPOSITE', name: '综合频道' },
  { type: 'DOMAIN', name: '领域频道' },
];
</script>

<template>
  <section class="community-panel">
    <div class="community-page-top"><h1>全部频道 · {{ catalog.length }}</h1><RouterLink :to="back">← 返回</RouterLink></div>
    <div v-for="group in groups" :key="group.type" class="community-channel-group">
      <h2>{{ group.name }}</h2>
      <div class="community-channel-grid">
        <RouterLink v-for="row in catalog.filter(item => item.type === group.type)" :key="row.id"
          :to="'/community/channels/' + row.key" :aria-current="row.key === current ? 'true' : undefined">{{ row.label }}</RouterLink>
      </div>
    </div>
  </section>
</template>
