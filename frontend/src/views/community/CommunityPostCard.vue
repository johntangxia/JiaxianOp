<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { ChatDotRound, VideoPlay } from '@element-plus/icons-vue';
import type { CommunityPost } from '../../api/community';
import { formatCommunityDate, formatDuration } from '../../community/format';

import { track } from '../../community/telemetry';

const props = defineProps<{ post: CommunityPost; variant?: 'feature' | 'video'; to?: string; entryChannel?: string; searchId?: string }>();
const element = ref<HTMLElement>();
const exposure = crypto.randomUUID();
const destination = computed(() => props.to ?? {
  name: 'community-content',
  params: { id: props.post.id },
  query: {
    entry: props.entryChannel,
    exposure: props.entryChannel ? exposure : undefined,
    search: props.searchId,
  },
});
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
  <article ref="element" v-if="variant === 'feature'" class="community-feature">
    <img v-if="post.coverUrl" :src="post.coverUrl" :alt="post.channelLabel + '内容配图'" />
    <RouterLink :to="destination">
      <span class="community-kicker">{{ post.channelLabel }} · 技术复盘</span>
      <strong>{{ post.title }}</strong>
      <small>{{ post.author }} · {{ post.replies }} 条讨论</small>
    </RouterLink>
  </article>
  <article ref="element" v-else class="community-story" :class="{ 'community-video-item': variant === 'video' }">
    <div>
      <span class="community-kicker">{{ post.channelLabel }} · {{ post.type === 'VIDEO' ? '视频' : '文章' }}</span>
      <RouterLink class="community-story-title" :to="destination">{{ post.title }}</RouterLink>
      <div class="community-story-meta"><span>{{ post.author }}</span><span>{{ formatCommunityDate(post.publishedAt) }}</span><span><ChatDotRound aria-hidden="true" />{{ post.replies }} 评论</span></div>
    </div>
    <RouterLink v-if="post.coverUrl || post.type === 'VIDEO'" class="community-thumb"
      :to="destination" :aria-label="post.title">
      <img v-if="post.coverUrl" :src="post.coverUrl" alt="" loading="lazy" />
      <VideoPlay v-if="variant === 'video'" class="community-play" aria-hidden="true" />
      <span v-if="post.durationSeconds" class="community-duration">{{ formatDuration(post.durationSeconds) }}</span>
    </RouterLink>
  </article>
</template>
