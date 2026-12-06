<script setup lang="ts">
import { computed, onScopeDispose, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { communityTrendingBoard, type CommunityBoard } from '../../api/community';
import { boardKind, boardTabs, isNewOnBoard, trendingWindow } from '../../community/trendingPresentation';
import CommunityTrackedLink from './CommunityTrackedLink.vue';

const route = useRoute();
const kind = computed(() => boardKind(route.query.board));
const collisionMode = ref(route.query.board === 'collision');
const collisionItems = [
  { id: 346, title: 'AI DC 跨五层联合复盘：昇腾超节点 × 200kW 液冷能效跃迁实测', sectors: '能源 × 计算 × 光 × 制造', intensity: '98.4 烈度', conflicts: '3 处物理权衡已收敛', participants: 428 },
  { id: 347, title: 'DWDM 800G 全光互联跨机柜实测：P99 尾延迟降低 31% 的光路权衡', sectors: '光 × 数通 × AI 研发', intensity: '94.2 烈度', conflicts: '2 处布线约束共振', participants: 338 },
  { id: 349, title: '200kW 液冷微流道量产良率边界：0.35mm 真空钎焊工艺窗口实测', sectors: '制造 × 能源 × 供应链', intensity: '91.7 烈度', conflicts: '实验室 vs 产线良率碰撞', participants: 296 },
  { id: 351, title: '端到端世界模型万卡仿真训练：对 L3 存储与全光网络吞吐的反向牵引', sectors: '智能汽车 × 存储 × 光', intensity: '89.1 烈度', conflicts: '12PB 吞吐反向牵引', participants: 254 },
];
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
          :aria-current="!collisionMode && kind === tab.key ? 'page' : undefined"
          @click="collisionMode = false">
          <strong>{{ tab.label }}</strong><small>{{ tab.description }}</small>
        </RouterLink>
        <button
          type="button"
          class="f09-collision-tab"
          :class="{ active: collisionMode }"
          data-testid="f09-collision-tab"
          @click="collisionMode = true"
        >
          <strong>⚡ 跨界碰撞榜</strong><small>按跨产业争鸣烈度排序</small>
        </button>
      </nav>
    </header>
    <div v-if="collisionMode" class="f09-collision-list" data-testid="f09-collision-list">
      <div class="f09-collision-banner">
        <span>F09 · 破茧推荐引擎</span>
        <strong>打破部门信息茧房：优先浮现跨 3+ 产业真实物理约束交锋的硬核讨论</strong>
      </div>
      <ol class="community-trending-ranks">
        <li v-for="(row, idx) in collisionItems" :key="row.id">
          <CommunityTrackedLink class="community-trending-row community-trending-top" :content-id="row.id" entry-channel="trending">
            <span class="community-trending-rank" :class="{ 'community-trending-first': idx === 0 }">{{ idx + 1 }}</span>
            <span class="community-trending-topic">
              <strong>{{ row.title }}</strong>
              <span class="f09-intensity">{{ row.intensity }}</span>
            </span>
            <span class="community-trending-facts">
              <span class="community-trending-channel">{{ row.sectors }}</span>
              <span>{{ row.conflicts }} · {{ row.participants }} 人参与</span>
            </span>
          </CommunityTrackedLink>
        </li>
      </ol>
    </div>
    <div v-else class="community-trending-list" :aria-busy="busy">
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
