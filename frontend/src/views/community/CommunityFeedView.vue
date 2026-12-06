<script setup lang="ts">
import { computed, inject, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { communityGet, communitySend, type CommunityLive, type CommunityPage, type CommunityPost } from '../../api/community';
import { communityCatalogKey } from '../../community/viewContext';
import { formatCommunityDate } from '../../community/format';
import { interactionVisit, track } from '../../community/telemetry';
import CommunityAvatar from './CommunityAvatar.vue';
import CommunityPostCard from './CommunityPostCard.vue';
import CommunityTrackedLink from './CommunityTrackedLink.vue';
import CommunityTrendingView from './CommunityTrendingView.vue';
import ChannelAgentBar from './ChannelAgentBar.vue';
import LiveThoughtStudio from './LiveThoughtStudio.vue';

const route = useRoute();
const catalog = inject(communityCatalogKey)!;
const key = computed(() => typeof route.params.key === 'string' ? route.params.key : 'recommended');
const searching = computed(() => route.name === 'community-search');
const keyword = computed(() => searching.value ? String(route.query.q ?? '').trim() : '');
const trending = computed(() => !searching.value && key.value === 'trending');
const liveChannel = computed(() => !searching.value && key.value === 'live');
const isDomainChannel = computed(() => !searching.value && catalog.value.some(row => row.key === key.value && row.type === 'DOMAIN'));
const breakthroughOn = ref(true);
const label = computed(() => catalog.value.find(row => row.key === key.value)?.label ?? '推荐');
const headline = computed(() => searching.value ? '搜索结果' : label.value);
const items = ref<CommunityPost[]>([]);
const next = ref<string | null>(null);
const live = ref<CommunityLive[]>([]);
const error = ref('');
const reservationError = ref('');
const busy = ref(false);
const reservation = ref<number>();
const searchId = ref<string>();
let revision = 0;

function liveCoverUrl(row: CommunityLive): string {
  const slot = ((Math.max(1, row.id) - 1) % 23) + 1;
  return `/community-media/live/live_${String(slot).padStart(2, '0')}.jpg`;
}

async function load(append = false) {
  const version = ++revision;
  if (trending.value) return;
  busy.value = true;
  error.value = '';
  const cursor = append ? next.value ?? undefined : undefined;
  if (!append) {
    items.value = [];
    live.value = [];
    next.value = null;
    reservationError.value = '';
    searchId.value = keyword.value && keyword.value.length <= 100
      ? track({ type: 'SEARCH', keyword: keyword.value }) : undefined;
  }

  try {
    if (liveChannel.value) {
      const rows = await communityGet<CommunityLive[]>('/live');
      if (version === revision) live.value = rows;
      return;
    }
    const result = await communityGet<CommunityPage>(searching.value ? '/search' : '/feed',
      searching.value ? { q: keyword.value, cursor } : { channel: key.value, cursor });
    if (version !== revision) return;
    const existing = append ? new Set(items.value.map(item => item.id)) : new Set<number>();
    const incoming = result.items.filter(item => {
      if (existing.has(item.id)) return false;
      existing.add(item.id);
      return true;
    });
    items.value = append ? [...items.value, ...incoming] : incoming;
    next.value = result.nextCursor;
  } catch (cause) {
    if (version === revision) error.value = cause instanceof Error ? cause.message : '加载内容失败';
  } finally {
    if (version === revision) busy.value = false;
  }
}

async function reserve(row: CommunityLive) {
  const version = revision;
  reservation.value = row.id;
  reservationError.value = '';
  try {
    const result = await communitySend<{ active: boolean }>('PUT', '/live/' + row.id + '/reservation', { active: !row.reserved }, await interactionVisit());
    row.reserved = result.active;
  } catch (cause) {
    if (version === revision) reservationError.value = cause instanceof Error ? cause.message : '预约失败，请重试';
  } finally {
    reservation.value = undefined;
  }
}

watch([key, searching, keyword], () => void load(), { immediate: true });
</script>

<template>
  <CommunityTrendingView v-if="trending" />
  <section v-else class="community-feed-main" :aria-busy="busy">
    <div class="community-stream-heading">
      <h1>{{ headline }}</h1>
      <span v-if="!busy && (live.length || items.length)" class="community-muted">
        {{ liveChannel ? live.length + ' 个场次' : items.length + ' 条内容' }}
      </span>
      <button
        v-if="key === 'recommended' && !searching"
        type="button"
        class="f09-break-pill"
        :class="{ active: breakthroughOn }"
        data-testid="f09-breakthrough-toggle"
        @click="breakthroughOn = !breakthroughOn"
      >
        <span>{{ breakthroughOn ? '✦ 70/30 破茧启发：已开启（含 30% 跨产业异构帖）' : '○ 仅看本专业（点击开启 30% 破茧启发）' }}</span>
      </button>
    </div>
    <ChannelAgentBar v-if="isDomainChannel" :channel-key="key" :channel-label="label" />
    <LiveThoughtStudio v-if="liveChannel" />
    <div v-if="error" class="community-panel" role="alert">
      <p>{{ error }}</p><button class="community-soft" type="button" @click="load(!!items.length)">重试</button>
    </div>
    <p v-if="reservationError" class="community-panel" role="alert">{{ reservationError }}</p>
    <p v-if="busy && !items.length && !live.length" class="community-panel community-muted" role="status">正在加载内容…</p>
    <template v-if="liveChannel">
      <div v-if="live.length" class="community-live-grid">
        <article v-for="row in live" :key="row.id" class="community-panel community-live-item">
          <div class="community-live-cover">
            <img :src="liveCoverUrl(row)" :alt="row.title" loading="lazy" />
            <span class="community-live-badge" :class="`is-${row.state.toLowerCase()}`">
              <span v-if="row.state === 'IN_PROGRESS'" class="community-live-dot" aria-hidden="true" />
              {{ row.state === 'UPCOMING' ? '预告' : row.state === 'REPLAY' ? '回放' : row.state === 'IN_PROGRESS' ? '直播中' : '已结束' }}
              · {{ formatCommunityDate(row.startsAt) }}
            </span>
          </div>
          <div class="community-live-body">
            <h2>{{ row.title }}</h2>
            <div class="community-live-footer">
              <div class="community-live-host">
                <CommunityAvatar :name="row.host" :size="24" />
                <span>{{ row.host }}</span>
              </div>
              <button v-if="row.state === 'UPCOMING'" class="community-soft" type="button" :disabled="reservation !== undefined" @click="reserve(row)">
                {{ row.reserved ? '已预约' : '预约直播' }}
              </button>
              <CommunityTrackedLink v-else-if="row.replayContentId" class="community-soft" :content-id="row.replayContentId" entry-channel="live">观看回放</CommunityTrackedLink>
            </div>
          </div>
        </article>
      </div>
      <p v-else-if="!busy && !error" class="community-panel community-muted">暂无直播场次。</p>
    </template>
    <template v-else>
      <div v-if="items.length" class="community-feed-list">
        <CommunityPostCard v-for="post in items" :key="post.id" :post="post"
          :entry-channel="searching ? undefined : key" :search-id="searchId" />
      </div>
      <p v-else-if="!busy && !error" class="community-panel community-muted">{{ searching ? '没有找到匹配的内容。' : key === 'following' ? '关注账号后，这里会显示它们发布的内容。' : '这个频道暂时没有内容。' }}</p>
      <button v-if="next" class="community-soft community-load-more" type="button" :disabled="busy" @click="load(true)">
        {{ busy ? '加载中…' : '加载更多' }}
      </button>
    </template>
  </section>
</template>
