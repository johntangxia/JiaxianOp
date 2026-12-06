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
  title: '', body: '', channelKey: 'energy', type: 'ARTICLE', coverUrl: '', mediaUrl: '', durationSeconds: null, tags: '',
});

// F03: 人机双写副驾状态
const rawLabLog = ref('');
const verified = ref(false);
const insertedIds = ref<string[]>([]);

interface EvidenceCard {
  id: string;
  channel: string;
  author: string;
  title: string;
  checkNote: string;
  citation: string;
}

const evidenceCards: EvidenceCard[] = [
  {
    id: 'ev1',
    channel: '制造频道',
    author: '沈知微 · 精密制造',
    title: '0.35mm 真空钎焊阶梯冷板量产良率 98.6%',
    checkNote: '校验提示：你的草稿提到 0.25mm 流道，但制造部实测良率仅 78%，建议改用 0.35mm 阶梯流道。',
    citation: '\n\n> [引用 · 制造频道 · 沈知微] 200kW 液冷冷板采用 0.35mm 真空钎焊阶梯流道后，气密良率由 78% 跃升至 98.6%，温升仅 +1.4℃（来源：稼先实战帖 #349）。',
  },
  {
    id: 'ev2',
    channel: '光频道',
    author: '陈景行 · 光网络架构',
    title: 'DWDM 800G 跨机柜全光互联 P99 延迟 -31%',
    checkNote: '跨层补全：能源布线槽需预留 18mm 光纤弯折半径，方可同时支撑 800G 全光直连。',
    citation: '\n\n> [引用 · 光频道 · 陈景行] DWDM 800G 全光互联将跨柜 KV-Cache P99 延迟降至 98μs (-31%)，机柜布线槽需预留 ≥18mm 弯折半径（来源：稼先实战帖 #347）。',
  },
];

function loadSampleLog() {
  fields.channelKey = 'energy';
  fields.title = '200kW 全液冷单柜实测复盘：冷板散热与跨柜布线权衡';
  rawLabLog.value = '实测单柜 200kW 满载，48V 直流母线 + 0.25mm 冷板微流道 PUE=1.07；但量产气密良率和跨柜高速光缆走线空间尚未跨部门核对。';
  fields.body = '本轮测试围绕单柜 200kW 全液冷展开，进液 42℃ 条件下整机 PUE 稳定在 1.07。\n\n初步方案采用 0.25mm 冷板微流道，后续需与制造部、光网络团队联合核对量产工艺窗口与布线约束。';
  fields.tags = 'AI DC,200kW液冷,跨层协同';
}

function runCrossVerify() {
  if (!fields.body.trim()) loadSampleLog();
  verified.value = true;
}

function insertEvidence(card: EvidenceCard) {
  if (insertedIds.value.includes(card.id)) return;
  fields.body = (fields.body || '').trimEnd() + card.citation;
  insertedIds.value.push(card.id);
  status.value = `已插入「${card.channel}」带出处实测引用卡 ✓`;
}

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
      draftId.value ? '/drafts/' + draftId.value : '/drafts', payload).catch(err => {
      if (draftId.value && err instanceof ApiError && err.status === 409) {
        return communityGet<CommunityDraft>('/drafts/' + draftId.value);
      }
      throw err;
    });
    if (draft.publishedContentId) {
      await router.replace('/community/contents/' + draft.publishedContentId);
      return;
    }
    draftId.value = draft.id;
    if (publish) {
      const post = await communitySend<{ id: number }>('POST', '/drafts/' + draft.id + '/publish', undefined, await interactionVisit());
      await router.replace('/community/contents/' + post.id);
    } else {
      await router.replace({ name: 'community-publish', query: { draft: draft.id } });
      status.value = '草稿已保存';
    }
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '保存失败，请重试';
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <div class="dualwrite-grid" data-testid="f03-dualwrite-layout">
    <section class="community-panel community-reader">
      <div class="community-page-top">
        <h1>发布内容 · 人机双写编辑器</h1>
        <RouterLink to="/community/me?tab=posts">我的草稿</RouterLink>
      </div>
      <p v-if="error" class="community-problem" role="alert">{{ error }}</p>
      <p v-if="status" class="dw-status" aria-live="polite">{{ status }}</p>
      <form class="community-form" @submit.prevent="save(true)">
        <label class="community-field">内容类型<select v-model="fields.type"><option value="ARTICLE">文章</option><option value="VIDEO">视频</option></select></label>
        <label class="community-field">发布到领域频道<select v-model="fields.channelKey">
          <option v-for="item in catalog.filter(row => row.type === 'DOMAIN')" :key="item.id" :value="item.key">{{ item.label }}</option>
        </select></label>
        <label class="community-field">标题<input v-model="fields.title" maxlength="160" placeholder="给分享起个标题" required /></label>
        <label class="community-field">{{ fields.type === 'VIDEO' ? '视频简介' : '正文' }}<textarea v-model="fields.body" rows="8" maxlength="20000" placeholder="写下你的发现、问题或复盘，右侧小稼可实时跨频道核对实测数据" required /></label>
        <label v-if="fields.type === 'VIDEO'" class="community-field">视频地址<input v-model="fields.mediaUrl" placeholder="https://" required /></label>
        <label v-if="fields.type === 'VIDEO'" class="community-field">视频时长（秒，选填）<input v-model.number="fields.durationSeconds" type="number" min="1" max="86400" /></label>
        <label class="community-field">标签（选填）<input v-model="fields.tags" placeholder="多个标签用逗号分隔" /></label>
        <div class="community-reader-actions">
          <button class="community-soft" type="button" :disabled="saving" @click="save(false)">保存草稿</button>
          <button class="community-primary" type="submit" :disabled="saving">发布</button>
        </div>
      </form>
    </section>

    <aside class="dw-copilot" data-testid="f03-copilot-panel">
      <div class="dw-head">
        <span class="dw-pill">F03 · 小稼双写副驾</span>
        <h2>跨 28 频道实测论据交叉校验</h2>
        <p>导入实验日志或草稿，小稼自动检索兄弟频道实测数据，帮你纠偏物理边界并一键插入带出处引用卡。</p>
      </div>

      <div class="dw-actions">
        <button type="button" class="dw-soft-btn" data-testid="f03-btn-sample" @click="loadSampleLog">
          📋 载入 200kW 液冷实验日志
        </button>
        <button type="button" class="dw-primary-btn" data-testid="f03-btn-verify" @click="runCrossVerify">
          🔍 跨频道实测交叉校验
        </button>
      </div>

      <div v-if="rawLabLog" class="dw-log-box">
        <strong>原始实验日志摘要</strong>
        <p>{{ rawLabLog }}</p>
      </div>

      <div v-if="verified" class="dw-results" data-testid="f03-verify-results">
        <div class="dw-res-title">命中 2 条跨产业关键实测约束（点击插入正文）</div>
        <article v-for="card in evidenceCards" :key="card.id" class="dw-card">
          <div class="dw-card-top">
            <span class="dw-ch">{{ card.channel }}</span>
            <span class="dw-author">{{ card.author }}</span>
          </div>
          <h3>{{ card.title }}</h3>
          <p>{{ card.checkNote }}</p>
          <button
            type="button"
            class="dw-insert-btn"
            :class="{ done: insertedIds.includes(card.id) }"
            :data-testid="`f03-insert-${card.id}`"
            @click="insertEvidence(card)"
          >
            {{ insertedIds.includes(card.id) ? '已插入带出处引用卡 ✓' : '➕ 一键插入带出处引用卡' }}
          </button>
        </article>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.dualwrite-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(290px, 0.95fr);
  gap: 16px;
  align-items: start;
}
@media (max-width: 860px) {
  .dualwrite-grid { grid-template-columns: 1fr; }
}
.dw-status {
  padding: 8px 12px;
  border-radius: 10px;
  background: rgba(16, 185, 129, 0.12);
  color: #047857;
  font-size: 13px;
  font-weight: 600;
}
.dw-copilot {
  padding: 18px;
  border-radius: 20px;
  background: linear-gradient(155deg, rgba(255, 255, 255, 0.94), rgba(235, 245, 255, 0.88));
  border: 1px solid rgba(0, 122, 255, 0.24);
  box-shadow: 0 16px 32px -20px rgba(0, 81, 213, 0.28);
}
.dw-pill {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  color: #0051d5;
  background: rgba(0, 122, 255, 0.12);
  padding: 3px 9px;
  border-radius: 999px;
  margin-bottom: 6px;
}
.dw-head h2 { margin: 0 0 6px; font-size: 16px; color: #0f172a; }
.dw-head p { margin: 0 0 12px; font-size: 12.5px; color: #475569; line-height: 1.5; }
.dw-actions { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 12px; }
.dw-soft-btn {
  padding: 8px 12px;
  border-radius: 999px;
  border: 1px solid rgba(0, 122, 255, 0.3);
  background: #fff;
  color: #0051d5;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.dw-primary-btn {
  padding: 8px 14px;
  border-radius: 999px;
  border: none;
  background: linear-gradient(135deg, #007aff, #0051d5);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.dw-log-box {
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(15, 23, 42, 0.04);
  border: 1px dashed rgba(15, 23, 42, 0.16);
  margin-bottom: 12px;
  font-size: 12px;
}
.dw-log-box strong { display: block; margin-bottom: 4px; color: #334155; }
.dw-log-box p { margin: 0; color: #475569; line-height: 1.45; }
.dw-results { display: grid; gap: 10px; }
.dw-res-title { font-size: 12px; font-weight: 700; color: #0369a1; }
.dw-card {
  padding: 12px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(0, 122, 255, 0.18);
}
.dw-card-top { display: flex; justify-content: space-between; font-size: 11px; margin-bottom: 5px; }
.dw-ch { font-weight: 700; color: #0051d5; background: rgba(0, 122, 255, 0.1); padding: 2px 7px; border-radius: 6px; }
.dw-author { color: #64748b; }
.dw-card h3 { margin: 0 0 5px; font-size: 13.5px; color: #0f172a; }
.dw-card p { margin: 0 0 9px; font-size: 12px; color: #b45309; line-height: 1.45; }
.dw-insert-btn {
  width: 100%;
  padding: 7px 12px;
  border-radius: 10px;
  border: 1px solid rgba(0, 122, 255, 0.32);
  background: rgba(0, 122, 255, 0.08);
  color: #0051d5;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.dw-insert-btn.done {
  background: rgba(16, 185, 129, 0.14);
  border-color: rgba(16, 185, 129, 0.35);
  color: #047857;
}
</style>
