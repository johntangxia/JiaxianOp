<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, provide, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Grid, House, Plus, Search, User, VideoPlay } from '@element-plus/icons-vue';
import { communityChannels, type CommunityChannel } from '../../api/community';
import { ApiError } from '../../api/http';
import { loadCommunityViewer, viewer } from '../../community/state';
import CommunityAvatar from './CommunityAvatar.vue';
import { communityCatalogKey } from '../../community/viewContext';
import { track } from '../../community/telemetry';
import { useXiaoJia } from '../../assistant/useXiaoJia';
import { useFluidDroplet } from '../../composables/useFluidDroplet';
import { spawnWaterRipple } from '../../composables/useLiquidGlass';
import './community.css';

const route = useRoute();
const router = useRouter();
const xiaoJia = useXiaoJia();
const catalog = ref<CommunityChannel[]>([]);
const status = ref<'loading' | 'ready' | 'login' | 'denied' | 'inactive' | 'error'>('loading');
const query = ref('');
const searchInput = ref<HTMLInputElement | null>(null);
const stripRef = ref<HTMLElement | null>(null);
const { droplet, wake, hoverPill, moveTo, hide, hoverAt, clearHover } = useFluidDroplet();

const channel = computed(() => typeof route.params.key === 'string' ? route.params.key : 'recommended');
const directoryMode = computed(() => route.name === 'community-directory');
const activeChannelKey = computed<string | null>(() => {
  const name = String(route.name || '');
  if (name === 'community-home') return 'recommended';
  if (name === 'community-channel') return channel.value;
  if (name === 'community-content') {
    const entry = typeof route.query.entry === 'string' ? route.query.entry : '';
    return entry && catalog.value.some((c) => c.key === entry) ? entry : null;
  }
  return null;
});
const showChannels = computed(() => status.value === 'ready');
provide(communityCatalogKey, catalog);

function updateStripDroplet(animateStretch = true, scrollActive = false) {
  const strip = stripRef.value;
  if (!strip) return;
  const key = activeChannelKey.value;
  if (!key) {
    hide();
    return;
  }
  const el = strip.querySelector<HTMLAnchorElement>(`a[data-channel-key="${key}"]`);
  if (!el || el.offsetWidth === 0) {
    hide();
    return;
  }
  if (scrollActive && typeof el.scrollIntoView === 'function') {
    el.scrollIntoView({ inline: 'center', block: 'nearest', behavior: 'smooth' });
  }
  moveTo(el.offsetLeft, el.offsetWidth, animateStretch, () => {
    const rect = el.getBoundingClientRect();
    spawnWaterRipple(el, rect.left + rect.width / 2, rect.top + rect.height / 2, 'droplet');
  });
}

function onChannelHover(key: string) {
  const strip = stripRef.value;
  if (!strip) return;
  const isActive = key === activeChannelKey.value;
  if (isActive) {
    hoverAt(0, 0, true);
    return;
  }
  const el = strip.querySelector<HTMLAnchorElement>(`a[data-channel-key="${key}"]`);
  if (!el || el.offsetWidth === 0) return;
  hoverAt(el.offsetLeft, el.offsetWidth, false);
}

function onStripLeave() {
  clearHover();
}

async function start() {
  status.value = 'loading';
  try {
    const user = await loadCommunityViewer();
    if (!user.available) {
      status.value = 'inactive';
      return;
    }
    catalog.value = await communityChannels();
  } catch (error) {
    status.value = error instanceof ApiError && error.status === 401 ? 'login'
      : error instanceof ApiError && error.status === 403 ? 'denied' : 'error';
    return;
  }
  status.value = 'ready';
  void nextTick(() => updateStripDroplet(false, true));
}

function search() {
  const q = query.value.trim();
  if (q) void router.push({ name: 'community-search', query: { q } });
}

function onGlobalShortcut(event: KeyboardEvent) {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault();
    searchInput.value?.focus();
  }
}

onMounted(() => {
  window.addEventListener('keydown', onGlobalShortcut);
  if (route.query.openXiaojia === '1') {
    const t = String(route.query.tab || 'feed');
    const validTab = ['feed', 'chat', 'skills', 'brain'].includes(t) ? (t as 'feed' | 'chat' | 'skills' | 'brain') : 'feed';
    xiaoJia.openWorkbench({ tab: validTab });
  }
});
onBeforeUnmount(() => {
  window.removeEventListener('keydown', onGlobalShortcut);
});

watch([activeChannelKey, () => route.name, catalog], () => {
  clearHover();
  void nextTick(() => updateStripDroplet(true, true));
});

watch([() => route.name, channel, status], () => {
  if (status.value !== 'ready') return;
  if (route.name === 'community-profile') track({ type: 'NAVIGATION', step: 'personal' });
  if (route.name === 'community-home') track({ type: 'NAVIGATION', step: 'recommended' });
  if (route.name === 'community-channel') {
    const item = catalog.value.find(row => row.key === channel.value);
    if (item) track({ type: 'NAVIGATION', step: item.type === 'DOMAIN' ? 'domain'
      : channel.value === 'following' ? 'follow' : channel.value === 'recommended' ? 'recommended' : 'channel' });
  }
}, { flush: 'sync', immediate: true });

void start();
</script>

<template>
  <div class="community-ui">
    <header class="community-mast">
      <div class="community-mast-inner">
        <div class="lg-capsule community-brand-capsule">
          <RouterLink class="community-wordmark" to="/community">
            <span class="ios-app-icon community-brand-icon" aria-hidden="true">稼</span>
            <strong>稼先社区</strong>
          </RouterLink>
        </div>

        <form v-if="status === 'ready'" class="lg-capsule community-search" role="search" @submit.prevent="search">
          <Search aria-hidden="true" />
          <input
            ref="searchInput"
            v-model="query"
            type="search"
            aria-label="搜索内容或频道"
            placeholder="搜索芯片架构、技术讨论、文章和视频"
          />
        </form>

        <div v-if="status === 'ready'" class="lg-capsule community-actions-capsule">
          <RouterLink class="community-primary ios-pressable" to="/community/publish">
            <Plus aria-hidden="true" />发布
          </RouterLink>
          <RouterLink class="community-account-link ios-pressable" to="/community/me">
            <CommunityAvatar :name="viewer?.displayName || '林知行'" :size="28" />
            <span>我的</span>
          </RouterLink>
        </div>
      </div>
    </header>

    <nav v-if="showChannels" class="community-channelbar" aria-label="社区频道">
      <div class="community-channelbar-inner lg-capsule">
        <div
          ref="stripRef"
          class="community-strip"
          @mouseleave="onStripLeave"
        >
          <!-- Translucent liquid wake bridge during long channel jumps -->
          <span
            v-if="wake.visible"
            :key="wake.key"
            class="lg-droplet-wake strip-wake"
            :style="{
              left: `${wake.x}px`,
              width: `${wake.width}px`,
            }"
            aria-hidden="true"
          />
          <!-- Subtle magnetic hover pillow (never steals active channel anchor) -->
          <span
            class="lg-hover-droplet strip-hover-droplet"
            :style="{
              width: `${hoverPill.width}px`,
              opacity: hoverPill.visible ? 1 : 0,
              transform: `translate3d(${hoverPill.x}px, 0, 0)`,
            }"
            aria-hidden="true"
          />
          <!-- Tier 3 3D Convex Liquid Crystal Droplet anchored strictly to active channel -->
          <span
            v-show="droplet.visible"
            class="lg-fluid-droplet strip-droplet"
            :class="{ 'is-gliding': droplet.phase === 'gliding', 'is-settling': droplet.phase === 'settling' }"
            :style="{
              width: `${droplet.width}px`,
              transform: `translate3d(${droplet.x + droplet.pullX}px, 0, 0)`,
            }"
            aria-hidden="true"
          >
            <span
              class="lg-droplet-body"
              :style="droplet.phase === 'gliding' ? { transform: `scale(${droplet.stretchX}, ${droplet.stretchY})` } : undefined"
            />
          </span>
          <RouterLink
            v-for="row in catalog"
            :key="row.id"
            :data-channel-key="row.key"
            :to="'/community/channels/' + row.key"
            :class="{ selected: row.key === activeChannelKey }"
            @pointerenter="onChannelHover(row.key)"
          >
            {{ row.label }}
          </RouterLink>
        </div>
        <RouterLink
          :to="{ name: 'community-directory', query: { channel: channel === 'recommended' ? undefined : channel } }"
          class="community-directory-link ios-pressable"
          aria-label="全部频道"
        >
          <Grid aria-hidden="true" /><span>全部频道</span>
        </RouterLink>
      </div>
    </nav>

    <main class="community-body">
      <RouterView v-if="status === 'ready'" v-slot="{ Component }">
        <Transition name="ios-page" mode="out-in">
          <component :is="Component" :key="route.fullPath" />
        </Transition>
      </RouterView>
      <section v-else class="community-panel community-status ios-stagger-in" aria-live="polite">
        <p v-if="status === 'loading'">正在加载社区…</p>
        <template v-else-if="status === 'login'">
          <h1>登录稼先社区</h1>
          <a class="community-primary ios-pressable" :href="'/oauth2/authorization/community?returnTo=' + encodeURIComponent(route.fullPath)">使用企业账号登录</a>
        </template>
        <p v-else-if="status === 'denied'">当前账号尚未开通社区，请联系运营人员。</p>
        <p v-else-if="status === 'inactive'">当前实例是运营分析演示，社区服务未启用。</p>
        <template v-else>
          <p>暂时无法加载社区。</p>
          <button class="community-soft ios-pressable" type="button" @click="start">重试</button>
        </template>
      </section>
    </main>

    <nav v-if="status === 'ready'" class="community-dock lg-capsule" aria-label="主导航">
      <RouterLink to="/community" :class="{ selected: (showChannels || directoryMode) && channel !== 'video' }"><House aria-hidden="true" />首页</RouterLink>
      <RouterLink to="/community/channels/video" :class="{ selected: showChannels && channel === 'video' }"><VideoPlay aria-hidden="true" />视频</RouterLink>
      <RouterLink to="/community/me"><User aria-hidden="true" />我的</RouterLink>
    </nav>
  </div>
</template>

<style scoped>
.community-xiaojia-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 32px;
  padding: 0 11px 0 5px;
  border-radius: 999px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: rgba(255, 255, 255, 0.84);
  color: var(--ink-primary, #1d1d1f);
  font: inherit;
  font-size: 12.5px;
  font-weight: 620;
  cursor: pointer;
  white-space: nowrap;
}
.community-xiaojia-pill:hover {
  background: #ffffff;
  border-color: rgba(0, 122, 255, 0.35);
  color: var(--apple-blue, #007aff);
}
.community-hub-strip {
  max-width: 1120px;
  margin: 6px auto 0;
  padding: 0 18px;
}
.community-hub-strip-inner {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.hub-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 600;
  color: #334155;
  text-decoration: none;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(15, 23, 42, 0.08);
  backdrop-filter: blur(12px);
  transition: all 0.2s ease;
}
.hub-chip:hover,
.hub-chip.active {
  background: rgba(0, 122, 255, 0.12);
  border-color: rgba(0, 122, 255, 0.38);
  color: #0051d5;
}
.hub-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.hub-dot.is-blue { background: #007aff; }
.hub-dot.is-cyan { background: #0ea5e9; }
.hub-dot.is-green { background: #10b981; }
.hub-dot.is-amber { background: #f59e0b; }
</style>
