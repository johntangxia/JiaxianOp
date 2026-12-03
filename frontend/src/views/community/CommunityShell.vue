<script setup lang="ts">
import { computed, provide, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { Grid, House, Plus, Search, User, VideoPlay } from '@element-plus/icons-vue';
import { communityChannels, type CommunityChannel } from '../../api/community';
import { ApiError } from '../../api/http';
import { loadCommunityViewer, viewer } from '../../community/state';
import { communityCatalogKey } from '../../community/viewContext';
import { track } from '../../community/telemetry';
import './community.css';

const route = useRoute();
const router = useRouter();
const catalog = ref<CommunityChannel[]>([]);
const status = ref<'loading' | 'ready' | 'login' | 'denied' | 'inactive' | 'error'>('loading');
const query = ref('');
const channel = computed(() => typeof route.params.key === 'string' ? route.params.key : 'recommended');
const directoryMode = computed(() => route.name === 'community-directory');
const showChannels = computed(() => ['community-home', 'community-channel', 'community-search'].includes(String(route.name)));
provide(communityCatalogKey, catalog);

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
}

function search() {
  const q = query.value.trim();
  if (q) void router.push({ name: 'community-search', query: { q } });
}
watch([() => route.fullPath, status], () => {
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
        <RouterLink class="community-wordmark" to="/community"><span aria-hidden="true">稼</span><strong>稼先社区</strong></RouterLink>
        <form v-if="status === 'ready'" class="community-search" role="search" @submit.prevent="search">
          <Search aria-hidden="true" /><input v-model="query" type="search" aria-label="搜索内容或频道" placeholder="搜索内容或频道" />
        </form>
        <RouterLink v-if="status === 'ready'" class="community-primary" to="/community/publish"><Plus aria-hidden="true" />发布</RouterLink>
        <RouterLink v-if="status === 'ready'" class="community-account-link" to="/community/me">
          <span class="community-avatar" aria-hidden="true">{{ viewer?.displayName.slice(0, 1) }}</span>我的
        </RouterLink>
      </div>
    </header>
    <nav v-if="status === 'ready' && showChannels" class="community-channelbar" aria-label="社区频道">
      <div class="community-channelbar-inner">
        <div class="community-strip">
          <RouterLink v-for="row in catalog" :key="row.id" :to="'/community/channels/' + row.key"
            :class="{ selected: route.name !== 'community-search' && row.key === channel }">{{ row.label }}</RouterLink>
        </div>
        <RouterLink :to="{ name: 'community-directory', query: { channel: channel === 'recommended' ? undefined : channel } }" class="community-directory-link" aria-label="全部频道"><Grid aria-hidden="true" /><span>全部频道</span></RouterLink>
      </div>
    </nav>
    <main class="community-body">
      <RouterView v-if="status === 'ready'" />
      <section v-else class="community-panel community-status" aria-live="polite">
        <p v-if="status === 'loading'">正在加载社区…</p>
        <template v-else-if="status === 'login'"><h1>登录稼先社区</h1><a class="community-primary" :href="'/oauth2/authorization/community?returnTo=' + encodeURIComponent(route.fullPath)">使用企业账号登录</a></template>
        <p v-else-if="status === 'denied'">当前账号尚未开通社区，请联系运营人员。</p>
        <p v-else-if="status === 'inactive'">当前实例是运营分析演示，社区服务未启用。</p>
        <template v-else><p>暂时无法加载社区。</p><button class="community-soft" type="button" @click="start">重试</button></template>
      </section>
    </main>
    <nav v-if="status === 'ready'" class="community-dock" aria-label="主导航">
      <RouterLink to="/community" :class="{ selected: (showChannels || directoryMode) && channel !== 'video' }"><House aria-hidden="true" />首页</RouterLink>
      <RouterLink to="/community/channels/video" :class="{ selected: showChannels && channel === 'video' }"><VideoPlay aria-hidden="true" />视频</RouterLink>
      <RouterLink to="/community/me"><User aria-hidden="true" />我的</RouterLink>
    </nav>
  </div>
</template>
