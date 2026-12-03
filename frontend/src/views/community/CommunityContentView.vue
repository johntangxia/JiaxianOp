<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { communityGet, communitySend, type CommunityComment, type CommunityInteraction, type CommunityPage, type CommunityPost } from '../../api/community';
import { viewer } from '../../community/state';
import { formatCommunityDate } from '../../community/format';

const route = useRoute();
const id = computed(() => String(route.params.id));
const post = ref<CommunityPost>();
const state = ref<CommunityInteraction>();
const comments = ref<CommunityComment[]>([]);
const related = ref<CommunityPost[]>([]);
const feedback = ref('');
const problem = ref('');
const sending = ref(false);
const loading = ref(true);
const body = ref('');
const parent = ref<CommunityComment>();
const shareUrl = ref('');
let operationKey: string | undefined;

async function load() {
  const current = id.value;
  loading.value = true;
  feedback.value = '';
  problem.value = '';
  post.value = undefined;
  state.value = undefined;
  related.value = [];
  comments.value = [];
  parent.value = undefined;
  body.value = '';
  operationKey = undefined;
  shareUrl.value = '';
  try {
    const result = await Promise.all([
      communityGet<CommunityPost>('/contents/' + current),
      communityGet<CommunityInteraction>('/contents/' + current + '/interaction'),
      communityGet<CommunityComment[]>('/contents/' + current + '/comments'),
    ]);
    if (current !== id.value) return;
    [post.value, state.value, comments.value] = result;
    loading.value = false;
    const list = await communityGet<CommunityPage>('/feed', {channel: 'recommended'}).catch(() => null);
    if (current === id.value) related.value = (list?.items ?? []).filter(row => String(row.id) !== current).slice(0, 3);
  } catch (error) {
    if (current === id.value) problem.value = error instanceof Error ? error.message : '无法打开内容';
  } finally {
    if (current === id.value) loading.value = false;
  }
}

async function interact(action: () => Promise<void>) {
  if (sending.value) return;
  sending.value = true;
  problem.value = '';
  try { await action(); }
  catch (error) { problem.value = error instanceof Error ? error.message : '操作失败，请重试'; }
  finally { sending.value = false; }
}

function react(kind: 'LIKE' | 'FAVORITE') {
  const current = id.value;
  const active = kind === 'LIKE' ? !state.value?.liked : !state.value?.saved;
  void interact(async () => {
    const result = await communitySend<CommunityInteraction>('PUT', '/contents/' + current + '/reaction', { kind, active });
    if (id.value === current) state.value = result;
  });
}

function follow() {
  if (!post.value || !state.value) return;
  const target = post.value.accountId;
  const active = !state.value.following;
  void interact(async () => {
    const result = await communitySend<{ active: boolean }>('PUT', '/accounts/' + target + '/follow', { active });
    if (state.value && post.value?.accountId === target) state.value.following = result.active;
  });
}

function comment() {
  if (!body.value.trim()) return;
  const current = id.value;
  operationKey ??= crypto.randomUUID();
  void interact(async () => {
    const result = await communitySend<CommunityComment>('POST', '/contents/' + current + '/comments',
      { body: body.value, parentId: parent.value?.id, operationKey });
    if (current !== id.value) return;
    if (!comments.value.some(entry => entry.id === result.id)) comments.value.unshift(result);
    body.value = '';
    parent.value = undefined;
    operationKey = undefined;
  });
}

function share() {
  const url = new URL('/community/contents/' + id.value, window.location.origin);
  url.searchParams.set('source', 'share');
  shareUrl.value = url.href;
  if (!navigator.clipboard) return;
  const current = id.value;
  void interact(async () => {
    await navigator.clipboard.writeText(url.href);
    await communitySend('POST', '/contents/' + current + '/share', { operationKey: crypto.randomUUID() });
    feedback.value = '已复制分享链接';
  });
}

watch(id, (value) => { if (value !== 'undefined') void load(); }, { immediate: true });
</script>

<template>
  <article class="community-panel community-reader">
    <div class="community-page-top"><h1>{{ post?.type === 'VIDEO' ? '视频详情' : '文章详情' }}</h1><RouterLink to="/community">返回首页</RouterLink></div>
    <p v-if="problem" role="alert" class="community-problem">{{ problem }}</p>
    <p v-if="loading" class="community-muted">正在加载内容…</p>
    <template v-if="post && state">
      <span class="community-kicker">{{ post.channelLabel }} · {{ post.type === 'VIDEO' ? '视频' : '文章' }}</span>
      <h2>{{ post.title }}</h2>
      <p class="community-muted">{{ post.author }} · {{ formatCommunityDate(post.publishedAt) }}</p>
      <video v-if="post.mediaUrl" :key="post.id" class="community-reader-image" :src="post.mediaUrl" :poster="post.coverUrl ?? undefined" controls playsinline preload="metadata" />
      <img v-else-if="post.coverUrl" class="community-reader-image" :src="post.coverUrl" alt="" />
      <p class="community-article-body">{{ post.body }}</p>
      <div class="community-reader-actions">
        <button class="community-soft" type="button" :disabled="sending" :aria-pressed="state.liked" @click="react('LIKE')">{{ state.liked ? '已点赞' : '点赞' }} {{ state.likes }}</button>
        <button class="community-soft" type="button" :disabled="sending" :aria-pressed="state.saved" @click="react('FAVORITE')">{{ state.saved ? '已收藏' : '收藏' }}</button>
        <button v-if="viewer?.displayName !== post.author || !viewer?.demo" class="community-soft" type="button" :disabled="sending" :aria-pressed="state.following" @click="follow">{{ state.following ? '已关注' : '关注' }} {{ post.author }}</button>
        <button class="community-soft" type="button" :disabled="sending" @click="share">分享</button>
      </div>
      <label v-if="shareUrl" class="community-field">分享链接<input :value="shareUrl" readonly /></label>
      <p v-if="feedback" class="community-muted" aria-live="polite">{{ feedback }}</p>
      <section class="community-comments">
        <h3>参与讨论 · {{ comments.length }}</h3>
        <form class="community-form" @submit.prevent="comment">
          <label class="community-field">{{ parent ? '回复 ' + parent.author : '评论' }}
            <textarea v-model="body" maxlength="2000" required rows="2" placeholder="分享你的经验或提个问题" />
          </label>
          <div class="community-reader-actions">
            <button class="community-primary" type="submit" :disabled="sending">发送评论</button>
            <button v-if="parent" class="community-soft" type="button" @click="parent = undefined">取消回复</button>
          </div>
        </form>
        <ul><li v-for="item in comments" :key="item.id">
          <strong>{{ item.author }}</strong><span class="community-muted">{{ formatCommunityDate(item.createdAt) }}</span>
          <p>{{ item.body }}</p><button class="community-soft" type="button" @click="parent = item">回复</button>
        </li></ul>
      </section>
      <section v-if="related.length" class="community-comments">
        <h3>继续浏览</h3>
        <ul><li v-for="item in related" :key="item.id"><RouterLink :to="{ name: 'community-content', params: { id: item.id }, query: { via: 'detail' } }">{{ item.title }}</RouterLink></li></ul>
      </section>
    </template>
  </article>
</template>
