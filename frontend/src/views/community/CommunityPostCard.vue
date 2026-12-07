<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { VideoPlay } from '@element-plus/icons-vue';
import type { CommunityPost } from '../../api/community';
import { formatCommunityDate, formatDuration } from '../../community/format';
import { postImages, postLayout, postSummary } from '../../community/feedPresentation';
import { track } from '../../community/telemetry';
import CommunityAvatar from './CommunityAvatar.vue';
import ExpertTierBadge from './ExpertTierBadge.vue';

const props = defineProps<{ post: CommunityPost; entryChannel?: string; searchId?: string }>();
const element = ref<HTMLElement>();
const failed = ref<string[]>([]);
const layout = computed(() => postLayout(props.post, failed.value));
const images = computed(() => postImages(props.post, failed.value).slice(0, layout.value === 'gallery' ? 3 : 1));
const summary = computed(() => postSummary(props.post.body));
const exposure = crypto.randomUUID();
const destination = computed(() => ({
  name: 'community-content',
  params: { id: props.post.id },
  query: {
    entry: props.entryChannel,
    exposure: props.entryChannel ? exposure : undefined,
    search: props.searchId,
  },
}));
let observer: IntersectionObserver | undefined;
onMounted(() => {
  if (!element.value || !props.entryChannel) return;
  observer = new IntersectionObserver(([entry]) => {
    if (!entry?.isIntersecting || entry.intersectionRatio < 0.5) return;
    track({ type: 'EXPOSURE', contentId: props.post.id, channelKey: props.entryChannel, impressionId: exposure });
    observer?.disconnect();
  }, { threshold: 0.5 });
  observer.observe(element.value);
});
onBeforeUnmount(() => observer?.disconnect());
</script>

<template>
  <article ref="element" class="community-story" :data-layout="layout" :data-content-id="post.id">
    <RouterLink class="community-story-link" :to="destination">
      <div class="community-story-body">
        <h2 class="community-story-title">{{ post.title }}</h2>
        <div v-if="layout === 'video'" class="community-story-cover">
          <img v-if="images[0]" :src="images[0]" alt="" loading="lazy" @error="failed.push(images[0])" />
          <VideoPlay class="community-play" aria-hidden="true" />
          <span v-if="post.durationSeconds" class="community-duration">{{ formatDuration(post.durationSeconds) }}</span>
          <span class="community-sr-only">观看视频</span>
        </div>
        <div v-else-if="images.length" class="community-story-pictures">
          <img v-for="image in images" :key="image" :src="image" alt="" loading="lazy" @error="failed.push(image)" />
        </div>
        <p v-else-if="summary" class="community-story-summary">{{ summary }}</p>
      </div>
      <div class="community-story-meta">
        <CommunityAvatar :name="post.author" :channel-key="post.channelKey" :size="26" />
        <ExpertTierBadge :name="post.author" variant="compact" />
        <strong>{{ post.author }}</strong>
        <time :datetime="post.publishedAt">{{ formatCommunityDate(post.publishedAt) }}</time>
        <span>{{ post.replies }} 评论</span>
      </div>
    </RouterLink>
  </article>
</template>
