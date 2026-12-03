<script setup lang="ts">
import { ChatDotRound, VideoPlay } from '@element-plus/icons-vue';
import type { CommunityPost } from '../../api/community';
import { formatCommunityDate, formatDuration } from '../../community/format';

defineProps<{ post: CommunityPost; variant?: 'feature' | 'video'; to?: string }>();
</script>

<template>
  <article v-if="variant === 'feature'" class="community-feature">
    <img v-if="post.coverUrl" :src="post.coverUrl" :alt="post.channelLabel + '内容配图'" />
    <RouterLink :to="to ?? '/community/contents/' + post.id">
      <span class="community-kicker">{{ post.channelLabel }} · 技术复盘</span>
      <strong>{{ post.title }}</strong>
      <small>{{ post.author }} · {{ post.replies }} 条讨论</small>
    </RouterLink>
  </article>
  <article v-else class="community-story" :class="{ 'community-video-item': variant === 'video' }">
    <div>
      <span class="community-kicker">{{ post.channelLabel }} · {{ post.type === 'VIDEO' ? '视频' : '文章' }}</span>
      <RouterLink class="community-story-title" :to="to ?? '/community/contents/' + post.id">{{ post.title }}</RouterLink>
      <div class="community-story-meta"><span>{{ post.author }}</span><span>{{ formatCommunityDate(post.publishedAt) }}</span><span><ChatDotRound aria-hidden="true" />{{ post.replies }} 评论</span></div>
    </div>
    <RouterLink v-if="post.coverUrl || post.type === 'VIDEO'" class="community-thumb"
      :to="to ?? '/community/contents/' + post.id" :aria-label="post.title">
      <img v-if="post.coverUrl" :src="post.coverUrl" alt="" loading="lazy" />
      <VideoPlay v-if="variant === 'video'" class="community-play" aria-hidden="true" />
      <span v-if="post.durationSeconds" class="community-duration">{{ formatDuration(post.durationSeconds) }}</span>
    </RouterLink>
  </article>
</template>
