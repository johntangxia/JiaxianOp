<script setup lang="ts">
import { inject, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { communityGet, communitySend, type CommunityDraft, type CommunityDraftInput } from '../../api/community';
import { ApiError } from '../../api/http';
import { interactionVisit } from '../../community/telemetry';
import { communityCatalogKey } from '../../community/viewContext';
const route = useRoute();
const router = useRouter();
const catalog = inject(communityCatalogKey)!;
const draftId = ref(typeof route.query.draft === 'string' ? route.query.draft : undefined);
const status = ref('');
const error = ref('');
const saving = ref(false);
const fields = reactive<CommunityDraftInput>({
  title: '', body: '', channelKey: 'ai-learning', type: 'ARTICLE', coverUrl: '', mediaUrl: '', durationSeconds: null, tags: '',
});

onMounted(async () => {
  if (!draftId.value) return;
  saving.value = true;
  try {
    const draft = await communityGet<CommunityDraft>('/drafts/' + draftId.value);
    if (draft.publishedContentId) {
      await router.replace('/community/contents/' + draft.publishedContentId);
      return;
    }
    Object.assign(fields, draft);
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '无法打开草稿';
  } finally {
    saving.value = false;
  }
});

async function save(publish: boolean) {
  saving.value = true;
  error.value = '';
  status.value = '';
  try {
    const { channelKey, type, title, body, coverUrl, mediaUrl, durationSeconds, tags } = fields;
    const payload = { channelKey, type, title, body, coverUrl, mediaUrl, durationSeconds: durationSeconds || null, tags };
    const draft = await communitySend<CommunityDraft>(draftId.value ? 'PATCH' : 'POST',
      draftId.value ? '/drafts/' + draftId.value : '/drafts', payload).catch(error => {
      if (draftId.value && error instanceof ApiError && error.status === 409) {
        return communityGet<CommunityDraft>('/drafts/' + draftId.value);
      }
      throw error;
    });
    if (draft.publishedContentId) {
      await router.replace('/community/contents/' + draft.publishedContentId);
      return;
    }
    draftId.value = draft.id;
    if (publish) {
      const post = await communitySend<{id: number}>('POST', '/drafts/' + draft.id + '/publish', undefined, await interactionVisit());
      await router.replace('/community/contents/' + post.id);
    } else {
      await router.replace({name: 'community-publish', query: {draft: draft.id}});
      status.value = '草稿已保存';
    }
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '保存失败，请重试';
  } finally { saving.value = false; }
}
</script>

<template>
  <section class="community-panel community-reader">
    <div class="community-page-top"><h1>发布内容</h1><RouterLink to="/community/me?tab=posts">我的草稿</RouterLink></div>
    <p v-if="error" class="community-problem" role="alert">{{ error }}</p>
    <p v-if="status" class="community-muted" aria-live="polite">{{ status }}</p>
    <form class="community-form" @submit.prevent="save(true)">
      <label class="community-field">内容类型<select v-model="fields.type"><option value="ARTICLE">文章</option><option value="VIDEO">视频</option></select></label>
      <label class="community-field">发布到领域频道<select v-model="fields.channelKey">
        <option v-for="item in catalog.filter(row => row.type === 'DOMAIN')" :key="item.id" :value="item.key">{{ item.label }}</option>
      </select></label>
      <label class="community-field">标题<input v-model="fields.title" maxlength="160" placeholder="给分享起个标题" required /></label>
      <label class="community-field">{{ fields.type === 'VIDEO' ? '视频简介' : '正文' }}<textarea v-model="fields.body" rows="6" maxlength="20000" placeholder="写下你的发现、问题或复盘" required /></label>
      <label v-if="fields.type === 'VIDEO'" class="community-field">视频地址<input v-model="fields.mediaUrl" placeholder="https://" required /></label>
      <label v-if="fields.type === 'VIDEO'" class="community-field">视频时长（秒，选填）<input v-model.number="fields.durationSeconds" type="number" min="1" max="86400" /></label>
      <label class="community-field">封面地址（选填）<input v-model="fields.coverUrl" placeholder="https://" /></label>
      <label class="community-field">标签（选填）<input v-model="fields.tags" placeholder="多个标签用逗号分隔" /></label>
      <div class="community-reader-actions">
        <button class="community-soft" type="button" :disabled="saving" @click="save(false)">保存草稿</button>
        <button class="community-primary" type="submit" :disabled="saving">发布</button>
      </div>
    </form>
  </section>
</template>
