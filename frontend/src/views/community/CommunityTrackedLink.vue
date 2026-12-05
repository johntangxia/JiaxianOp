<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { track } from '../../community/telemetry';

defineOptions({ inheritAttrs: false });

const props = defineProps<{ contentId: number; entryChannel: string }>();
const exposure = crypto.randomUUID();
const anchor = ref<HTMLAnchorElement>();
let observer: IntersectionObserver | undefined;
onMounted(() => {
  if (!anchor.value) return;
  observer = new IntersectionObserver(([entry]) => {
    if (!entry?.isIntersecting || entry.intersectionRatio < 0.5) return;
    track({ type: 'EXPOSURE', contentId: props.contentId, channelKey: props.entryChannel, impressionId: exposure });
    observer?.disconnect();
  }, { threshold: 0.5 });
  observer.observe(anchor.value);
});
onBeforeUnmount(() => observer?.disconnect());
</script>

<template>
  <RouterLink custom :to="{ name: 'community-content', params: { id: contentId }, query: {entry: entryChannel, exposure} }"
    v-slot="{ href, navigate }">
    <a ref="anchor" v-bind="$attrs" :href="href" @click="navigate"><slot /></a>
  </RouterLink>
</template>
