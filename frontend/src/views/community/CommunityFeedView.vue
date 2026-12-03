<script setup lang="ts">
import { computed, inject, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { communityGet, communitySend, type CommunityHot, type CommunityLive, type CommunityPage, type CommunityPost } from '../../api/community';
import { communityCatalogKey } from '../../community/viewContext';
import { formatCommunityDate } from '../../community/format';
import { interactionVisit, track } from '../../community/telemetry';
import CommunityPostCard from './CommunityPostCard.vue';
import CommunityTrackedLink from './CommunityTrackedLink.vue';

const route = useRoute();
const catalog = inject(communityCatalogKey)!;
const key = computed(() => typeof route.params.key === 'string' ? route.params.key : 'recommended');
const searching = computed(() => route.name === 'community-search');
const video = computed(() => !searching.value && key.value === 'video');
const label = computed(() => catalog.value.find(row => row.key === key.value)?.label ?? '推荐阅读');
const recommend = computed(() => !searching.value && key.value === 'recommended');
const items = ref<CommunityPost[]>([]);
const next = ref<string | null>(null);
const hot = ref<CommunityHot[]>([]);
const live = ref<CommunityLive[]>([]);
const error = ref('');
const busy = ref(false);
const reservation = ref<number>();
const searchId = ref<string>();
let revision = 0;
const headline = computed(() => searching.value ? '搜索结果' : recommend.value ? '推荐阅读' : key.value === 'trending' ? '社区热版' : label.value);
const caption = computed(() => searching.value ? '' : ({
  recommended: '技术分享与交流', trending: '过去 24 小时', video: '技术讲解与回放',
  live: '近期安排', following: '关注账号动态',
})[key.value] ?? '领域频道');
const feature = computed(() => recommend.value && items.value[0]?.featuredOrder ? items.value[0] : undefined);
const visible = computed(() => feature.value ? items.value.slice(1) : items.value);
const upcoming = computed(() => live.value.filter(row => row.state === 'UPCOMING').sort((a, b) => a.startsAt.localeCompare(b.startsAt))[0]);

async function load(append = false) {
  const version = ++revision;
  busy.value = true;
  error.value = '';
  const cursor = append ? next.value ?? undefined : undefined;
  if (!append) {
    items.value = [];
    hot.value = [];
    live.value = [];
    next.value = null;
    const keyword = String(route.query.q ?? '').trim();
    searchId.value = searching.value && keyword.length > 0 && keyword.length <= 100 ? track({ type: 'SEARCH', keyword }) : undefined;
  }

  try {
    if (!searching.value && ['trending', 'live'].includes(key.value)) {
      if (key.value === 'trending') {
        const rows = await communityGet<CommunityHot[]>('/trending');
        if (version === revision) hot.value = rows;
      } else {
        const rows = await communityGet<CommunityLive[]>('/live');
        if (version === revision) live.value = rows;
      }
      return;
    }
    const result = await communityGet<CommunityPage>(searching.value ? '/search' : '/feed',
      searching.value ? { q: String(route.query.q ?? ''), cursor } : { channel: key.value, cursor });
    if (version !== revision) return;
    items.value = append ? [...items.value, ...result.items] : result.items;
    next.value = result.nextCursor;
    if (recommend.value && !append) {
      const results = await Promise.allSettled([communityGet<CommunityHot[]>('/trending'), communityGet<CommunityLive[]>('/live')]);
      if (version !== revision) return;
      if (results[0].status === 'fulfilled') hot.value = results[0].value;
      if (results[1].status === 'fulfilled') live.value = results[1].value;
    }
  } catch (cause) {
    if (version === revision) error.value = cause instanceof Error ? cause.message : '加载内容失败';
  } finally {
    if (version === revision) busy.value = false;
  }
}

async function reserve(row: CommunityLive) {
  reservation.value = row.id;
  try {
    const result = await communitySend<{ active: boolean }>('PUT', '/live/' + row.id + '/reservation', { active: !row.reserved }, await interactionVisit());
    row.reserved = result.active;
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '预约失败，请重试';
  } finally {
    reservation.value = undefined;
  }
}

watch(() => route.fullPath, () => {
  if (['community-home','community-channel','community-search'].includes(String(route.name))) void load();
}, { immediate: true });
</script>

<template>
  <div class="community-home-grid" :class="{ 'community-single': !recommend }">
    <section class="community-feed-main">
      <div class="community-stream-heading"><h1>{{ headline }}</h1><span v-if="caption" class="community-muted">{{ caption }}</span></div>
      <div v-if="error" class="community-panel" role="alert"><p>{{ error }}</p><button class="community-soft" type="button" @click="load()">重试</button></div>
      <p v-if="busy && !items.length" class="community-panel community-muted">正在加载内容…</p>
      <template v-if="!searching && key === 'trending'">
        <ol v-if="hot.length" class="community-panel community-rank">
          <li v-for="(row, i) in hot" :key="row.id"><b>{{ i + 1 }}</b><CommunityTrackedLink :content-id="row.id" entry-channel="trending">{{ row.title }}</CommunityTrackedLink><small>{{ row.channelLabel }} · {{ row.participants }} 人参与</small></li>
        </ol>
        <p v-else-if="!busy && !error" class="community-panel community-muted">过去 24 小时暂无热版内容。</p>
      </template>
      <template v-else-if="!searching && key === 'live'">
        <div v-if="live.length" class="community-live-grid">
          <article v-for="row in live" :key="row.id" class="community-panel community-live-item">
            <span class="community-live-date">{{ row.state === 'UPCOMING' ? '预告' : row.state === 'REPLAY' ? '回放' : row.state === 'IN_PROGRESS' ? '进行中' : '已结束' }} · {{ formatCommunityDate(row.startsAt) }}</span>
            <h2>{{ row.title }}</h2><p class="community-muted">{{ row.host }}</p>
            <button v-if="row.state === 'UPCOMING'" class="community-soft" type="button" :disabled="reservation === row.id" @click="reserve(row)">{{ row.reserved ? '取消预约' : '预约直播' }}</button>
            <CommunityTrackedLink v-else-if="row.replayContentId" class="community-soft" :content-id="row.replayContentId" entry-channel="live">观看回放</CommunityTrackedLink>
          </article>
        </div>
        <p v-else-if="!busy && !error" class="community-panel community-muted">暂无直播场次。</p>
      </template>
      <template v-else>
        <CommunityPostCard v-if="feature" :post="feature" variant="feature" :entry-channel="key" />
        <div v-if="visible.length" :class="video ? 'community-video-grid' : 'community-feed-list'">
          <CommunityPostCard v-for="post in visible" :key="post.id" :post="post" :variant="video ? 'video' : undefined"
            :entry-channel="searching ? undefined : key" :search-id="searchId" />
        </div>
        <p v-if="!busy && !error && !items.length" class="community-panel community-muted">{{ searching ? '没有找到匹配的内容。' : key === 'following' ? '关注账号后，这里会显示它们发布的内容。' : '这个频道暂时没有内容。' }}</p>
        <button v-if="next" class="community-soft" type="button" :disabled="busy" @click="load(true)">加载更多</button>
      </template>
    </section>
    <aside v-if="recommend" class="community-side">
      <section class="community-panel community-side-panel">
        <div class="community-side-title"><h2>社区热版</h2><RouterLink to="/community/channels/trending">查看全部 ›</RouterLink></div>
        <ol v-if="hot.length" class="community-rank"><li v-for="(row, i) in hot.slice(0, 3)" :key="row.id"><b>{{ i + 1 }}</b><CommunityTrackedLink :content-id="row.id" entry-channel="trending">{{ row.title }}</CommunityTrackedLink></li></ol>
        <p v-else class="community-muted">暂无热版内容</p>
      </section>
      <section class="community-panel community-side-panel">
        <div class="community-side-title"><h2>直播预告</h2><RouterLink to="/community/channels/live">全部直播</RouterLink></div>
        <template v-if="upcoming"><span class="community-live-date">{{ formatCommunityDate(upcoming.startsAt) }}</span><RouterLink class="community-story-title" to="/community/channels/live">{{ upcoming.title }}</RouterLink><p class="community-muted">{{ upcoming.host }}</p></template>
        <p v-else class="community-muted">暂无直播预告</p>
      </section>
    </aside>
  </div>
</template>
