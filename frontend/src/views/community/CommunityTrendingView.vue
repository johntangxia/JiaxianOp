<script setup lang="ts">
import { computed, onScopeDispose, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { communityTrendingBoard, type CommunityBoard } from '../../api/community';
import { boardKind, boardTabs, isNewOnBoard, trendingWindow } from '../../community/trendingPresentation';
import CommunityTrackedLink from './CommunityTrackedLink.vue';

const route = useRoute();
const kind = computed(() => boardKind(route.query.board));
const board = ref<CommunityBoard | null>(null);
const busy = ref(false);
const error = ref('');
let revision = 0;

async function load() {
  const request = ++revision;
  busy.value = true;
  error.value = '';
  board.value = null;
  try {
    const result = await communityTrendingBoard(kind.value);
    if (request === revision) board.value = result;
  } catch (cause) {
    if (request === revision) error.value = cause instanceof Error ? cause.message : '热榜加载失败';
  } finally {
    if (request === revision) busy.value = false;
  }
}

watch(kind, load, { immediate: true });
onScopeDispose(() => { revision++; });
</script>

<template>
  <section class="community-trending" aria-labelledby="community-trending-title">
    <header class="community-trending-head">
      <div class="community-trending-heading">
        <h1 id="community-trending-title">稼先热榜</h1>
        <p v-if="board">{{ trendingWindow(board) }}</p>
      </div>
      <nav class="community-trending-tabs" aria-label="热榜分区">
        <RouterLink v-for="tab in boardTabs" :key="tab.key"
          :to="{ name: 'community-channel', params: { key: 'trending' }, query: tab.key === 'all' ? {} : { board: tab.key } }"
          :aria-current="kind === tab.key ? 'page' : undefined">
          <strong>{{ tab.label }}</strong><small>{{ tab.description }}</small>
        </RouterLink>
      </nav>
    </header>
    <div class="community-trending-list" :aria-busy="busy">
      <p v-if="busy" class="community-trending-state" role="status">正在加载热榜…</p>
      <div v-else-if="error" class="community-trending-state">
        <p role="alert">{{ error }}</p>
        <button class="community-soft" type="button" @click="load">重试</button>
      </div>
      <template v-else-if="board">
        <CommunityTrackedLink v-if="board.pinned" class="community-trending-pin"
          :content-id="board.pinned.id" entry-channel="trending">
          <span>置顶</span><strong>{{ board.pinned.title }}</strong><span aria-hidden="true">›</span>
        </CommunityTrackedLink>
        <ol v-if="board.items.length" class="community-trending-ranks">
          <li v-for="(row, index) in board.items" :key="row.id">
            <CommunityTrackedLink class="community-trending-row" :class="{ 'community-trending-top': index < 3 }"
              :content-id="row.id" entry-channel="trending">
              <span class="community-trending-rank" :class="{ 'community-trending-first': index === 0 }">{{ index + 1 }}</span>
              <span class="community-trending-topic">
                <strong>{{ row.title }}</strong>
                <span v-if="index < 2 && row.participants > 0" class="community-trending-tag">热</span>
                <span v-else-if="isNewOnBoard(row.publishedAt, board)" class="community-trending-tag">新</span>
              </span>
              <span class="community-trending-facts">
                <span class="community-trending-channel">{{ row.channelLabel }}</span>
                <span>{{ row.participants }} 人参与</span>
              </span>
            </CommunityTrackedLink>
          </li>
        </ol>
        <p v-else class="community-trending-state">过去 24 小时暂无上榜内容。</p>
      </template>
    </div>
  </section>
</template>
