<script setup lang="ts">
import { computed, inject } from 'vue';
import { useRoute } from 'vue-router';
import { communityCatalogKey } from '../../community/viewContext';
const route = useRoute();
const catalog = inject(communityCatalogKey)!;
const label = computed(() => catalog.value.find(row => row.key === route.params.key)?.label ?? '推荐阅读');
</script>
<template><section class="community-panel"><h1>{{ label }}</h1><p class="community-muted">暂无内容</p></section></template>
