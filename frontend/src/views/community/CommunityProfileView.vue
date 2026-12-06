<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { Collection, Document, Grid, Right, User } from '@element-plus/icons-vue';
import { communityGet, type CommunityDraft, type CommunityFollowed, type CommunityPage } from '../../api/community';
import { viewer } from '../../community/state';
import CommunityAvatar from './CommunityAvatar.vue';
import CommunityPostCard from './CommunityPostCard.vue';
import GlassTransparencySlider from '../../components/GlassTransparencySlider.vue';

const route = useRoute();
const section = computed(() => String(route.query.tab ?? ''));
const posts = ref<CommunityPage>();
const following = ref<CommunityFollowed[]>([]);
const drafts = ref<CommunityDraft[]>([]);
const error = ref('');
const loading = ref(false);
let version = 0;

async function load() {
  const current = ++version;
  const tab = section.value;
  error.value = '';
  posts.value = undefined;
  following.value = [];
  drafts.value = [];
  if (!['saved','following','posts'].includes(tab)) {
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    if (tab === 'following') {
      const rows = await communityGet<CommunityFollowed[]>('/me/following');
      if (version === current) following.value = rows;
    } else {
      const entries = await communityGet<CommunityPage>('/me/' + tab);
      const work = tab === 'posts' ? await communityGet<CommunityDraft[]>('/me/drafts') : [];
      if (current === version) {
        posts.value = entries;
        drafts.value = work;
      }
    }
  } catch (cause) {
    if (current === version) error.value = cause instanceof Error ? cause.message : '加载失败';
  } finally { if (current === version) loading.value = false; }
}

watch(section, load, { immediate: true });
</script>

<template>
  <section class="community-panel community-profile">
    <div class="community-profile-intro">
      <CommunityAvatar :name="viewer?.displayName || '林知行'" :size="44" />
      <div><h1>我的</h1><p class="community-muted">{{ viewer?.displayName }}{{ viewer?.demo ? ' · 演示账号' : '' }}</p></div>
    </div>
    <div class="community-profile-rows">
      <RouterLink :to="{ query: {tab: 'saved'} }"><span><Collection aria-hidden="true" />我的收藏</span><Right aria-hidden="true" /></RouterLink>
      <RouterLink :to="{ query: {tab: 'following'} }"><span><User aria-hidden="true" />我的关注</span><Right aria-hidden="true" /></RouterLink>
      <RouterLink :to="{ query: {tab: 'posts'} }"><span><Document aria-hidden="true" />我的发布与草稿</span><Right aria-hidden="true" /></RouterLink>
    </div>
    <div v-if="error" class="community-profile-results"><p role="alert">{{ error }}</p><button class="community-soft" type="button" @click="load">重试</button></div>
    <p v-else-if="loading" class="community-profile-results community-muted">正在加载…</p>
    <div v-else-if="section === 'following'" class="community-profile-results">
      <p v-for="account in following" :key="account.id">{{ account.name }}</p>
      <p v-if="!following.length" class="community-muted">还没有关注的账号。</p>
    </div>
    <div v-else-if="posts" class="community-profile-results">
      <RouterLink v-for="draft in drafts" :key="draft.id" class="community-story-title"
        :to="{name: 'community-publish', query: {draft: draft.id}}">{{ draft.title || '未命名草稿' }} · 草稿</RouterLink>
      <CommunityPostCard v-for="post in posts.items" :key="post.id" :post="post" />
      <p v-if="!posts.items.length && !drafts.length" class="community-muted">暂无内容</p>
    </div>
    <div class="community-profile-appearance">
      <div>
        <strong>界面外观 · 液态玻璃通透度</strong>
        <p class="community-muted">调节全局毛玻璃与折射通透度，设置自动保存并在社区与运营看板同步生效。</p>
      </div>
      <GlassTransparencySlider />
    </div>
    <div v-if="viewer?.canOpenOperations" class="community-ops">
      <RouterLink to="/"><Grid aria-hidden="true" /><span>运营分析平台</span><span aria-hidden="true">↗</span></RouterLink>
      <p v-if="viewer.demo" class="community-muted">演示环境 · 所有用户可打开</p>
    </div>
  </section>
</template>
