<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { Collection, Document, Grid, Right, User } from '@element-plus/icons-vue';
import { communityGet, type CommunityDraft, type CommunityFollowed, type CommunityPage } from '../../api/community';
import { viewer } from '../../community/state';
import {
  resolveExpertTier,
  setViewerDemoTier,
  viewerDemoTier,
  type ExpertTier,
} from '../../community/expertTier';
import CommunityAvatar from './CommunityAvatar.vue';
import CommunityPostCard from './CommunityPostCard.vue';
import ExpertTierBadge from './ExpertTierBadge.vue';
import GlassTransparencySlider from '../../components/GlassTransparencySlider.vue';

const route = useRoute();
const section = computed(() => String(route.query.tab ?? ''));
const posts = ref<CommunityPage>();
const following = ref<CommunityFollowed[]>([]);
const drafts = ref<CommunityDraft[]>([]);
const error = ref('');
const loading = ref(false);
let version = 0;

const viewerName = computed(() => viewer.value?.displayName || '林致远 · 首席系统架构师');
const tierInfo = computed(() => resolveExpertTier(viewerName.value));

const DEMO_TIERS: Array<{ id: ExpertTier; label: string }> = [
  { id: 'diamond', label: '钻石专家' },
  { id: 'gold', label: '黄金专家' },
  { id: 'silver', label: '白银专家' },
];

async function load() {
  const current = ++version;
  const tab = section.value;
  error.value = '';
  posts.value = undefined;
  following.value = [];
  drafts.value = [];
  if (!['saved', 'following', 'posts'].includes(tab)) {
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
  } finally {
    if (current === version) loading.value = false;
  }
}

watch(section, load, { immediate: true });
</script>

<template>
  <section class="community-panel community-profile">
    <!-- Apple Card-grade Expert Identity Card -->
    <div
      class="expert-identity-card"
      :class="tierInfo ? `is-${tierInfo.tier}` : ''"
      data-testid="expert-identity-card"
    >
      <div class="expert-identity-top">
        <CommunityAvatar :name="viewerName" :size="76" />
        <div class="expert-identity-meta">
          <div class="expert-identity-title-row">
            <h1>{{ viewerName.split('·')[0]?.trim() || '我的' }}</h1>
            <ExpertTierBadge :name="viewerName" variant="full" />
          </div>
          <p class="expert-identity-role">{{ viewerName.split('·')[1]?.trim() || '首席系统架构师' }}</p>
          <div v-if="tierInfo" class="expert-identity-points-row">
            <span class="expert-identity-points">{{ tierInfo.points.toLocaleString() }}</span>
            <span class="expert-identity-unit">积分 · {{ tierInfo.percentile }}</span>
          </div>
        </div>
      </div>

      <div v-if="tierInfo" class="expert-identity-progress">
        <div class="expert-identity-bar">
          <i :style="{ width: `${tierInfo.progressPct}%` }" />
        </div>
        <div class="expert-identity-progress-meta">
          <span>{{ tierInfo.perks }}</span>
          <strong>
            {{ tierInfo.nextTierLabel ? `距 ${tierInfo.nextTierLabel} 还差 ${(tierInfo.nextTierPoints! - tierInfo.points).toLocaleString()} 分` : '巅峰殿堂 · 最高荣誉' }}
          </strong>
        </div>
      </div>

      <!-- 3-Tier Live Preview Switcher -->
      <div class="expert-tier-switcher" role="group" aria-label="演示等级切换">
        <span class="expert-tier-switcher-label">等级效果演示</span>
        <div class="expert-tier-segmented">
          <button
            v-for="item in DEMO_TIERS"
            :key="item.id"
            type="button"
            class="expert-tier-seg-btn"
            :class="[`is-${item.id}`, { 'is-active': viewerDemoTier === item.id }]"
            @click="setViewerDemoTier(item.id)"
          >
            {{ item.label }}
          </button>
        </div>
      </div>
    </div>

    <div class="community-profile-rows">
      <RouterLink :to="{ query: { tab: 'saved' } }"><span><Collection aria-hidden="true" />我的收藏</span><Right aria-hidden="true" /></RouterLink>
      <RouterLink :to="{ query: { tab: 'following' } }"><span><User aria-hidden="true" />我的关注</span><Right aria-hidden="true" /></RouterLink>
      <RouterLink :to="{ query: { tab: 'posts' } }"><span><Document aria-hidden="true" />我的发布与草稿</span><Right aria-hidden="true" /></RouterLink>
    </div>
    <div v-if="error" class="community-profile-results"><p role="alert">{{ error }}</p><button class="community-soft" type="button" @click="load">重试</button></div>
    <p v-else-if="loading" class="community-profile-results community-muted">正在加载…</p>
    <div v-else-if="section === 'following'" class="community-profile-results">
      <p v-for="account in following" :key="account.id">{{ account.name }}</p>
      <p v-if="!following.length" class="community-muted">还没有关注的账号。</p>
    </div>
    <div v-else-if="posts" class="community-profile-results">
      <RouterLink
        v-for="draft in drafts"
        :key="draft.id"
        class="community-story-title"
        :to="{ name: 'community-publish', query: { draft: draft.id } }"
      >{{ draft.title || '未命名草稿' }} · 草稿</RouterLink>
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

<style scoped>
.expert-identity-card {
  position: relative;
  padding: 24px 24px 18px;
  border-radius: 22px;
  overflow: hidden;
  border: 1px solid rgba(15, 23, 42, 0.08);
  transition: background 0.35s ease, border-color 0.35s ease, box-shadow 0.35s ease;
}

/* Diamond: Sapphire Crystal Refraction Surface */
.expert-identity-card.is-diamond {
  background:
    radial-gradient(120% 90% at 100% 0%, rgba(56, 189, 248, 0.18) 0%, rgba(99, 102, 241, 0.09) 42%, transparent 72%),
    linear-gradient(135deg, rgba(248, 251, 255, 0.96) 0%, rgba(235, 245, 255, 0.92) 55%, rgba(240, 244, 255, 0.95) 100%);
  border-color: rgba(56, 189, 248, 0.38);
  box-shadow:
    inset 0 1.5px 0 rgba(255, 255, 255, 0.98),
    0 12px 32px -18px rgba(37, 99, 235, 0.32);
}
.expert-identity-card.is-diamond::before {
  content: '';
  position: absolute;
  top: 0;
  left: 10%;
  right: 10%;
  height: 1.5px;
  background: linear-gradient(90deg, transparent, rgba(56, 189, 248, 0.85), rgba(99, 102, 241, 0.75), transparent);
}

/* Gold: Champagne Brushed Satin Surface */
.expert-identity-card.is-gold {
  background:
    radial-gradient(110% 90% at 100% 0%, rgba(229, 190, 103, 0.22) 0%, rgba(200, 155, 60, 0.08) 45%, transparent 72%),
    linear-gradient(135deg, rgba(255, 253, 247, 0.96) 0%, rgba(252, 245, 226, 0.92) 55%, rgba(250, 242, 218, 0.94) 100%);
  border-color: rgba(200, 155, 60, 0.38);
  box-shadow:
    inset 0 1.5px 0 rgba(255, 252, 240, 0.98),
    0 12px 30px -18px rgba(180, 130, 32, 0.28);
}
.expert-identity-card.is-gold::before {
  content: '';
  position: absolute;
  top: 0;
  left: 10%;
  right: 10%;
  height: 1.5px;
  background: linear-gradient(90deg, transparent, rgba(229, 190, 103, 0.9), transparent);
}

/* Silver: Brushed Aerospace Aluminum Surface */
.expert-identity-card.is-silver {
  background:
    radial-gradient(110% 90% at 100% 0%, rgba(148, 163, 184, 0.16) 0%, transparent 68%),
    linear-gradient(135deg, rgba(250, 252, 255, 0.96) 0%, rgba(238, 242, 247, 0.93) 100%);
  border-color: rgba(148, 163, 184, 0.36);
  box-shadow:
    inset 0 1.5px 0 rgba(255, 255, 255, 0.98),
    0 10px 26px -18px rgba(71, 85, 105, 0.22);
}

.expert-identity-top {
  display: flex;
  align-items: center;
  gap: 18px;
}
.expert-identity-meta {
  flex: 1;
  min-width: 0;
}
.expert-identity-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.expert-identity-title-row h1 {
  margin: 0;
  font-size: 23px;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: #1d1d1f;
}
.expert-identity-role {
  margin: 3px 0 8px;
  font-size: 13px;
  color: #5b6475;
}
.expert-identity-points-row {
  display: flex;
  align-items: baseline;
  gap: 7px;
}
.expert-identity-points {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
  color: #0b4aa2;
}
.expert-identity-card.is-gold .expert-identity-points {
  color: #8a5e14;
}
.expert-identity-card.is-silver .expert-identity-points {
  color: #334155;
}
.expert-identity-unit {
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
}

.expert-identity-progress {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid rgba(15, 23, 42, 0.07);
}
.expert-identity-bar {
  height: 6px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.07);
  overflow: hidden;
}
.expert-identity-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  transition: width 0.35s cubic-bezier(0.22, 1, 0.36, 1);
  background: linear-gradient(90deg, #38bdf8, #2563eb, #6366f1);
}
.expert-identity-card.is-gold .expert-identity-bar i {
  background: linear-gradient(90deg, #e5be67, #c89b3c, #9a6f1c);
}
.expert-identity-card.is-silver .expert-identity-bar i {
  background: linear-gradient(90deg, #cbd5e1, #94a3b8, #64748b);
}
.expert-identity-progress-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 8px;
  font-size: 12px;
  color: #64748b;
}
.expert-identity-progress-meta strong {
  font-size: 12px;
  font-weight: 700;
  color: #334155;
}

.expert-tier-switcher {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed rgba(15, 23, 42, 0.08);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}
.expert-tier-switcher-label {
  font-size: 12px;
  font-weight: 600;
  color: #64748b;
}
.expert-tier-segmented {
  display: inline-flex;
  padding: 3px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.055);
  gap: 3px;
}
.expert-tier-seg-btn {
  border: 0;
  background: transparent;
  padding: 5px 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  color: #475569;
  cursor: pointer;
  transition: all 0.2s ease;
}
.expert-tier-seg-btn.is-active {
  background: #ffffff;
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.12);
}
.expert-tier-seg-btn.is-active.is-diamond { color: #0b4aa2; }
.expert-tier-seg-btn.is-active.is-gold { color: #8a5e14; }
.expert-tier-seg-btn.is-active.is-silver { color: #334155; }
</style>
