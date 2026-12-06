<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useXiaoJia } from '../../assistant/useXiaoJia';
import type { XiaoJiaTab } from '../../assistant/types';
import XiaoJiaAvatar from './XiaoJiaAvatar.vue';
import XiaoJiaBrainPanel from './XiaoJiaBrainPanel.vue';
import XiaoJiaTradeoffStudio from './XiaoJiaTradeoffStudio.vue';
import XiaoJiaBackstageBriefing from './XiaoJiaBackstageBriefing.vue';

const xj = useXiaoJia();
const { state, currentAvatar, currentProvider, pendingApprovalCount, connectors } = xj;

const draftInput = ref('');
const chatScrollRef = ref<HTMLElement | null>(null);

const presetPrompts = [
  { label: '早间 3 分钟简报', prompt: '生成今日稼先社区 3 分钟早间简报，结合当前社区热门内容与我的关注频道' },
  { label: '收藏多帖对比', prompt: '把我收藏夹和社区里关于万卡训练与 Agent 工作流的核心帖子做个横向对比表，并沉淀到产物库' },
  { label: '笔记转专栏草稿', prompt: '帮我把这段零散笔记整理成一篇发到计算频道的专栏草稿：RoCE 网络 4MB 切片优化使 P99 尾延迟降低 38%' },
  { label: '运营大盘异动诊断', prompt: '诊断当前运营大盘的核心异常频道，给出 3 个一键处置方案并起草增长任务' },
];

const mainTabs = computed<Array<{ id: XiaoJiaTab; label: string; badge?: number }>>(() => {
  const base: Array<{ id: XiaoJiaTab; label: string; badge?: number }> = [
    { id: 'feed', label: '动态' },
    { id: 'chat', label: '对话' },
    { id: 'skills', label: '技能' },
  ];
  if (!state.expanded) {
    base.push({ id: 'brain', label: '大脑', badge: pendingApprovalCount.value || undefined });
  }
  return base;
});

watch(
  () => state.expanded,
  (isExpanded) => {
    if (isExpanded && state.activeTab === 'brain') {
      xj.setActiveTab('chat');
    }
  },
);

watch(
  () => state.messages.length,
  async () => {
    await nextTick();
    if (chatScrollRef.value) {
      chatScrollRef.value.scrollTop = chatScrollRef.value.scrollHeight;
    }
  },
);

function submitChat() {
  const text = draftInput.value.trim();
  if (!text || state.busy) return;
  draftInput.value = '';
  void xj.sendPrompt(text);
}

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function renderMarkdown(raw: string): string {
  const lines = raw.split('\n');
  const out: string[] = [];
  let inTable = false;

  const fmtInline = (s: string) =>
    escapeHtml(s)
      .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
      .replace(/`([^`]+)`/g, '<code>$1</code>');

  for (let i = 0; i < lines.length; i++) {
    const line = lines[i].trim();
    if (line.startsWith('|') && line.endsWith('|')) {
      const cells = line.slice(1, -1).split('|').map((c) => c.trim());
      if (cells.every((c) => /^[-:]+$/.test(c))) continue;
      if (!inTable) {
        out.push('<div class="xj-table-wrap"><table><thead><tr>' + cells.map((c) => `<th>${fmtInline(c)}</th>`).join('') + '</tr></thead><tbody>');
        inTable = true;
      } else {
        out.push('<tr>' + cells.map((c) => `<td>${fmtInline(c)}</td>`).join('') + '</tr>');
      }
      continue;
    }
    if (inTable) {
      out.push('</tbody></table></div>');
      inTable = false;
    }
    if (!line) {
      out.push('<div class="xj-spacer"></div>');
    } else if (line.startsWith('### ')) {
      out.push(`<h4>${fmtInline(line.slice(4))}</h4>`);
    } else if (line.startsWith('## ')) {
      out.push(`<h4>${fmtInline(line.slice(3))}</h4>`);
    } else if (line.startsWith('- ')) {
      out.push(`<div class="xj-li">• ${fmtInline(line.slice(2))}</div>`);
    } else {
      out.push(`<p>${fmtInline(line)}</p>`);
    }
  }
  if (inTable) out.push('</tbody></table></div>');
  return out.join('');
}

function onGlobalKeydown(e: KeyboardEvent) {
  if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'j') {
    e.preventDefault();
    if (state.open) {
      xj.closeWorkbench();
    } else {
      xj.openWorkbench({ tab: 'feed' });
    }
  } else if (e.key === 'Escape' && state.open) {
    xj.closeWorkbench();
  }
}

onMounted(() => window.addEventListener('keydown', onGlobalKeydown));
onBeforeUnmount(() => window.removeEventListener('keydown', onGlobalKeydown));
</script>

<template>
  <Teleport to="body">
    <Transition name="xj-backdrop">
      <div
        v-if="state.open"
        class="xj-overlay"
        :class="{ 'is-expanded': state.expanded }"
        @click.self="xj.closeWorkbench()"
      >
        <aside
          class="xj-shell"
          :class="{ 'is-expanded': state.expanded }"
          role="dialog"
          aria-modal="true"
          aria-label="稼先社区个人助理 小稼"
          data-testid="xiaojia-drawer"
        >
          <!-- Pure Apple iOS 27 Liquid Glass Header -->
          <header class="xj-header">
            <div class="xj-brand">
              <XiaoJiaAvatar :size="38" show-dot />
              <div class="xj-brand-text">
                <div class="xj-brand-row">
                  <strong>{{ state.soul.personaName }}</strong>
                  <span class="xj-avatar-name">{{ state.customMediaUrl ? '自定义形象' : currentAvatar.name }}</span>
                </div>
                <span class="xj-engine-sub">{{ currentProvider.name }}</span>
              </div>
            </div>

            <div class="xj-header-actions">
              <button
                type="button"
                class="xj-hdr-btn"
                data-testid="xiaojia-toggle-expand"
                @click="xj.toggleExpanded()"
              >
                {{ state.expanded ? '收起抽屉' : '双栏工作台' }}
              </button>
              <button
                type="button"
                class="xj-hdr-btn"
                @click="state.expanded ? xj.setBrainTab('soul') : xj.setActiveTab('brain')"
              >
                换形象 / 模型
              </button>
              <button
                type="button"
                class="xj-close-btn"
                aria-label="关闭小稼"
                @click="xj.closeWorkbench()"
              >
                ×
              </button>
            </div>
          </header>

          <!-- Main Body: 1-pane drawer OR Muse-style 2-pane fullscreen workbench -->
          <div class="xj-body" :class="{ 'is-two-pane': state.expanded }">
            <!-- Primary Pane -->
            <div class="xj-primary-pane">
              <nav class="xj-droplet-tabs" role="tablist">
                <button
                  v-for="tab in mainTabs"
                  :key="tab.id"
                  type="button"
                  role="tab"
                  :aria-selected="state.activeTab === tab.id"
                  class="xj-droplet-tab"
                  :class="{ active: state.activeTab === tab.id }"
                  :data-testid="`xiaojia-tab-${tab.id}`"
                  @click="xj.setActiveTab(tab.id)"
                >
                  <span>{{ tab.label }}</span>
                  <span v-if="tab.badge" class="xj-red-badge">{{ tab.badge }}</span>
                </button>
              </nav>

              <!-- 1. FEED TAB (Muse-style proactive actionable briefing) -->
              <div v-if="state.activeTab === 'feed'" class="xj-pane-scroll">
                <XiaoJiaBackstageBriefing />
                <section class="xj-hero-card">
                  <XiaoJiaAvatar :size="68" action="happy" show-ground-shadow />
                  <div>
                    <strong>小稼的主动简报</strong>
                    <p>汪！我已经帮你把 {{ state.snapshot.channelsCount }} 个社区频道和运营分析大盘巡检完毕，挑出 3 件最值得现在处理的事：</p>
                  </div>
                </section>

                <article v-for="item in state.feed" :key="item.id" class="xj-feed-card">
                  <div class="xj-feed-top">
                    <span class="xj-feed-badge" :class="`is-${item.tone}`">{{ item.badge }}</span>
                    <span class="xj-time">{{ item.timeLabel }}</span>
                  </div>
                  <h3>{{ item.title }}</h3>
                  <p>{{ item.summary }}</p>
                  <div class="xj-feed-actions">
                    <button
                      type="button"
                      class="xj-like-btn"
                      :class="{ liked: item.liked }"
                      aria-label="赞同该建议"
                      @click="xj.toggleFeedLike(item.id)"
                    >
                      {{ item.liked ? '♥' : '♡' }}
                    </button>
                    <button
                      type="button"
                      class="xj-primary-pill"
                      @click="xj.openWorkbench({ tab: 'chat', prompt: item.primaryPrompt })"
                    >
                      ✦ {{ item.primaryLabel }}
                    </button>
                    <button
                      type="button"
                      class="xj-soft-pill"
                      @click="xj.openWorkbench({ tab: 'chat', prompt: item.secondaryPrompt })"
                    >
                      深聊详情
                    </button>
                  </div>
                </article>
              </div>

              <!-- 2. CHAT TAB (WorkBuddy pills + Muse 3-option decisions + Approval Card) -->
              <div v-else-if="state.activeTab === 'chat'" class="xj-chat-layout">
                <div class="xj-preset-strip">
                  <button
                    v-for="p in presetPrompts"
                    :key="p.label"
                    type="button"
                    class="xj-preset-pill"
                    @click="xj.sendPrompt(p.prompt)"
                  >
                    {{ p.label }}
                  </button>
                </div>

                <div ref="chatScrollRef" class="xj-chat-scroll">
                  <div
                    v-for="msg in state.messages"
                    :key="msg.id"
                    class="xj-msg"
                    :class="`is-${msg.role}`"
                  >
                    <div class="xj-bubble">
                      <!-- Collapsed 1-line thinking summary (never raw English CoT) -->
                      <div v-if="msg.role === 'assistant' && msg.thinkingSummary" class="xj-thinking-pill">
                        <span class="xj-check-dot">✓</span>
                        <span>{{ msg.thinkingSummary }}</span>
                      </div>

                      <!-- eslint-disable-next-line vue/no-v-html -->
                      <div class="xj-md" v-html="renderMarkdown(msg.content)" />

                      <!-- Muse-style 3 dashed one-tap decision cards -->
                      <div v-if="msg.decisions?.length" class="xj-decisions">
                        <button
                          v-for="d in msg.decisions"
                          :key="d.id"
                          type="button"
                          class="xj-decision-btn"
                          @click="xj.sendPrompt(d.prompt)"
                        >
                          <span>{{ d.label }}</span>
                          <span aria-hidden="true">↗</span>
                        </button>
                      </div>

                      <!-- Human-in-the-Loop Approval Card -->
                      <div v-if="msg.approvalId && xj.getApproval(msg.approvalId)" class="xj-approval-box">
                        <template v-for="apr in [xj.getApproval(msg.approvalId)!]" :key="apr.id">
                          <div class="xj-apr-head">
                            <strong>🛡 需你审批后执行</strong>
                            <span class="xj-apr-status" :class="`is-${apr.status}`">
                              {{ apr.status === 'pending' ? '待确认' : apr.status === 'approved' ? '已执行 ✓' : '已取消' }}
                            </span>
                          </div>
                          <div class="xj-apr-title">{{ apr.title }}</div>
                          <p class="xj-apr-desc">{{ apr.targetSummary }}</p>
                          <p v-if="apr.resultNote" class="xj-apr-result">{{ apr.resultNote }}</p>
                          <div v-if="apr.status === 'pending'" class="xj-apr-actions">
                            <button type="button" class="xj-primary-pill" @click="xj.approveAction(apr.id)">
                              同意执行
                            </button>
                            <button type="button" class="xj-soft-pill" @click="xj.rejectAction(apr.id)">
                              拒绝
                            </button>
                          </div>
                        </template>
                      </div>

                      <div class="xj-msg-meta">
                        <span v-if="msg.engineLabel">{{ msg.engineLabel }}</span>
                        <span>{{ msg.createdAt }}</span>
                      </div>
                    </div>
                  </div>

                  <div v-if="state.busy" class="xj-typing">小稼正在结合社区与运营数据思考…</div>
                </div>

                <form class="xj-composer" @submit.prevent="submitChat">
                  <XiaoJiaAvatar :size="34" />
                  <input
                    v-model="draftInput"
                    type="text"
                    placeholder="问小稼：早报、多帖对比、整理草稿、诊断运营异动…"
                    :disabled="state.busy"
                  />
                  <button type="submit" class="xj-send-btn" :disabled="!draftInput.trim() || state.busy" aria-label="发送">
                    ↑
                  </button>
                </form>
              </div>

              <!-- 3. SKILLS & CONNECTORS TAB (WorkBuddy capabilities + Muse Goals) -->
              <div v-else-if="state.activeTab === 'skills'" class="xj-pane-scroll">
                <XiaoJiaTradeoffStudio />
                <section class="xj-section-box">
                  <div class="xj-box-title">已挂载稼先双端连接器 (4)</div>
                  <div class="xj-conn-grid">
                    <div v-for="c in connectors" :key="c.id" class="xj-conn-card">
                      <div class="xj-conn-head">
                        <span class="xj-green-dot" />
                        <strong>{{ c.name }}</strong>
                      </div>
                      <p>{{ c.scope }}</p>
                      <span class="xj-conn-metric">{{ c.metricText }}</span>
                    </div>
                  </div>
                </section>

                <section class="xj-section-box">
                  <div class="xj-box-title">小稼核心技能（点击即刻执行）</div>
                  <div class="xj-skill-list">
                    <button
                      v-for="s in state.skills"
                      :key="s.id"
                      type="button"
                      class="xj-skill-card"
                      @click="xj.openWorkbench({ tab: 'chat', prompt: s.prompt })"
                    >
                      <div class="xj-skill-top">
                        <strong>{{ s.name }}</strong>
                        <span class="xj-skill-cat">{{ s.category }}</span>
                      </div>
                      <p>{{ s.summary }}</p>
                    </button>
                  </div>
                </section>

                <section class="xj-section-box">
                  <div class="xj-box-title">当前推进目标</div>
                  <div class="xj-goal-list">
                    <div v-for="g in state.goals" :key="g.id" class="xj-goal-item">
                      <div class="xj-goal-row">
                        <strong>{{ g.title }}</strong>
                        <span>{{ g.statusLabel }}</span>
                      </div>
                      <div class="xj-progress-track">
                        <div class="xj-progress-fill" :style="{ width: `${g.progress}%` }" />
                      </div>
                    </div>
                  </div>
                </section>
              </div>

              <!-- 4. BRAIN TAB (only in single-pane drawer mode) -->
              <div v-else class="xj-brain-single">
                <XiaoJiaBrainPanel />
              </div>
            </div>

            <!-- Secondary Right Transparent Brain Pane (in Expanded Muse 2-Pane Mode) -->
            <div v-if="state.expanded" class="xj-secondary-pane">
              <XiaoJiaBrainPanel />
            </div>
          </div>
        </aside>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.xj-overlay {
  position: fixed;
  inset: 0;
  z-index: 1200;
  background: rgba(15, 23, 42, 0.24);
  backdrop-filter: blur(4px);
  display: flex;
  justify-content: flex-end;
  padding: 14px;
  box-sizing: border-box;
}
.xj-overlay.is-expanded {
  justify-content: center;
  align-items: center;
  padding: 20px;
}

.xj-shell {
  width: min(468px, 100%);
  height: 100%;
  border-radius: 26px;
  background: rgba(245, 245, 247, 0.88);
  backdrop-filter: blur(28px) saturate(190%);
  -webkit-backdrop-filter: blur(28px) saturate(190%);
  box-shadow:
    0 0 0 1px rgba(255, 255, 255, 0.85),
    0 0 0 1.5px rgba(0, 0, 0, 0.08),
    0 28px 64px -18px rgba(0, 0, 0, 0.28);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: width 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}
.xj-shell.is-expanded {
  width: min(1160px, 100%);
  height: min(860px, 100%);
}

.xj-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 14px;
  background: rgba(255, 255, 255, 0.78);
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  flex-shrink: 0;
}

.xj-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.xj-brand-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.xj-brand-row {
  display: flex;
  align-items: center;
  gap: 6px;
}
.xj-brand-row strong {
  font-size: 15px;
  color: var(--ink-primary, #1d1d1f);
}
.xj-avatar-name {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--apple-blue, #007aff);
  background: rgba(0, 122, 255, 0.1);
  padding: 1px 7px;
  border-radius: 999px;
}
.xj-engine-sub {
  font-size: 11.5px;
  color: var(--ink-muted, #86868b);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.xj-header-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}
.xj-hdr-btn {
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: rgba(255, 255, 255, 0.85);
  color: var(--ink-primary, #1d1d1f);
  border-radius: 999px;
  padding: 5px 10px;
  font: inherit;
  font-size: 11.5px;
  font-weight: 600;
  cursor: pointer;
}
.xj-hdr-btn:hover {
  background: #ffffff;
  border-color: rgba(0, 122, 255, 0.35);
  color: var(--apple-blue, #007aff);
}
.xj-close-btn {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: none;
  background: rgba(0, 0, 0, 0.06);
  color: var(--ink-primary, #1d1d1f);
  font-size: 17px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.xj-close-btn:hover {
  background: rgba(0, 0, 0, 0.12);
}

.xj-body {
  flex: 1;
  min-height: 0;
  display: flex;
  padding: 12px;
  gap: 14px;
}
.xj-primary-pane {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.xj-secondary-pane {
  width: 430px;
  flex-shrink: 0;
  min-height: 0;
  padding-left: 14px;
  border-left: 1px solid rgba(0, 0, 0, 0.07);
}

.xj-droplet-tabs {
  display: flex;
  gap: 4px;
  padding: 4px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.05);
  flex-shrink: 0;
}
.xj-droplet-tab {
  flex: 1;
  border: none;
  background: transparent;
  padding: 7px 10px;
  border-radius: 999px;
  font: inherit;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-secondary, #515154);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  transition: all 0.2s ease;
}
.xj-droplet-tab.active {
  background: #ffffff;
  color: var(--apple-blue, #007aff);
  box-shadow: 0 3px 10px -2px rgba(0, 0, 0, 0.1);
}
.xj-red-badge {
  min-width: 17px;
  height: 17px;
  padding: 0 5px;
  border-radius: 999px;
  background: #ff3b30;
  color: #ffffff;
  font-size: 10.5px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.xj-pane-scroll,
.xj-brain-single {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.xj-brain-single {
  overflow: hidden;
}

.xj-hero-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  border-radius: 20px;
  background: #ffffff;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.055), 0 6px 20px -10px rgba(0, 0, 0, 0.08);
}
.xj-hero-card strong {
  font-size: 14.5px;
  color: var(--ink-primary, #1d1d1f);
}
.xj-hero-card p {
  margin: 4px 0 0;
  font-size: 12.5px;
  line-height: 1.5;
  color: var(--ink-secondary, #515154);
}

.xj-feed-card {
  background: #ffffff;
  border-radius: 20px;
  padding: 14px;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.055), 0 6px 20px -12px rgba(0, 0, 0, 0.09);
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.xj-feed-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.xj-feed-badge {
  padding: 3px 9px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}
.xj-feed-badge.is-blue {
  background: rgba(0, 122, 255, 0.11);
  color: var(--apple-blue, #007aff);
}
.xj-feed-badge.is-orange {
  background: rgba(255, 149, 0, 0.14);
  color: #c96a00;
}
.xj-feed-badge.is-green {
  background: rgba(52, 199, 89, 0.14);
  color: #1c9c4a;
}
.xj-time {
  font-size: 11.5px;
  color: var(--ink-muted, #86868b);
}
.xj-feed-card h3 {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.4;
  color: var(--ink-primary, #1d1d1f);
}
.xj-feed-card p {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.5;
  color: var(--ink-secondary, #515154);
}
.xj-feed-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 2px;
}
.xj-like-btn {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: #ffffff;
  color: var(--ink-muted, #86868b);
  font-size: 15px;
  cursor: pointer;
}
.xj-like-btn.liked {
  color: #ff3b30;
  border-color: rgba(255, 59, 48, 0.3);
  background: rgba(255, 59, 48, 0.07);
}

.xj-primary-pill,
.xj-soft-pill {
  border: none;
  border-radius: 999px;
  padding: 6px 13px;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
.xj-primary-pill {
  background: var(--apple-blue, #007aff);
  color: #ffffff;
}
.xj-primary-pill:hover {
  background: #006be0;
}
.xj-soft-pill {
  background: rgba(0, 0, 0, 0.06);
  color: var(--ink-primary, #1d1d1f);
}
.xj-soft-pill:hover {
  background: rgba(0, 0, 0, 0.1);
}

/* Chat View */
.xj-chat-layout {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.xj-preset-strip {
  display: flex;
  gap: 6px;
  overflow-x: auto;
  padding-bottom: 2px;
  flex-shrink: 0;
}
.xj-preset-pill {
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: rgba(255, 255, 255, 0.88);
  color: var(--ink-primary, #1d1d1f);
  border-radius: 999px;
  padding: 5px 11px;
  font: inherit;
  font-size: 11.5px;
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
}
.xj-preset-pill:hover {
  border-color: var(--apple-blue, #007aff);
  color: var(--apple-blue, #007aff);
}

.xj-chat-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-right: 2px;
}
.xj-msg {
  display: flex;
}
.xj-msg.is-user {
  justify-content: flex-end;
}
.xj-msg.is-assistant {
  justify-content: flex-start;
}

.xj-bubble {
  max-width: 92%;
  border-radius: 18px;
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.55;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.xj-msg.is-user .xj-bubble {
  background: var(--apple-blue, #007aff);
  color: #ffffff;
  border-bottom-right-radius: 6px;
}
.xj-msg.is-assistant .xj-bubble {
  background: #ffffff;
  color: var(--ink-primary, #1d1d1f);
  border-bottom-left-radius: 6px;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.055), 0 4px 14px -8px rgba(0, 0, 0, 0.08);
}

.xj-thinking-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #f5f5f7;
  color: var(--ink-secondary, #515154);
  font-size: 11.5px;
  font-weight: 500;
}
.xj-check-dot {
  width: 15px;
  height: 15px;
  border-radius: 50%;
  background: #34c759;
  color: #ffffff;
  font-size: 10px;
  font-weight: 800;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.xj-md :deep(h4) {
  margin: 4px 0 2px;
  font-size: 13.5px;
  font-weight: 700;
}
.xj-md :deep(p) {
  margin: 0 0 4px;
}
.xj-md :deep(.xj-li) {
  margin: 2px 0;
}
.xj-md :deep(.xj-spacer) {
  height: 4px;
}
.xj-md :deep(code) {
  padding: 1px 5px;
  border-radius: 6px;
  background: rgba(0, 0, 0, 0.07);
  font-size: 12px;
}
.xj-msg.is-user .xj-md :deep(code) {
  background: rgba(255, 255, 255, 0.22);
}
.xj-md :deep(.xj-table-wrap) {
  overflow-x: auto;
  margin: 4px 0;
}
.xj-md :deep(table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 11.5px;
}
.xj-md :deep(th),
.xj-md :deep(td) {
  border: 1px solid rgba(0, 0, 0, 0.09);
  padding: 5px 7px;
  text-align: left;
}
.xj-md :deep(th) {
  background: #f5f5f7;
  font-weight: 700;
}

.xj-decisions {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.xj-decision-btn {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  text-align: left;
  padding: 8px 11px;
  border-radius: 12px;
  border: 1px dashed rgba(0, 122, 255, 0.42);
  background: rgba(0, 122, 255, 0.045);
  color: var(--ink-primary, #1d1d1f);
  font: inherit;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.18s ease, border-color 0.18s ease;
}
.xj-decision-btn:hover {
  background: rgba(0, 122, 255, 0.1);
  border-color: var(--apple-blue, #007aff);
  color: var(--apple-blue, #007aff);
}

.xj-approval-box {
  padding: 11px 12px;
  border-radius: 14px;
  background: #f8f9fc;
  border: 1px solid rgba(0, 122, 255, 0.22);
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.xj-apr-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
}
.xj-apr-status {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}
.xj-apr-status.is-pending {
  background: rgba(255, 149, 0, 0.15);
  color: #c96a00;
}
.xj-apr-status.is-approved {
  background: rgba(52, 199, 89, 0.15);
  color: #1c9c4a;
}
.xj-apr-status.is-rejected {
  background: rgba(0, 0, 0, 0.07);
  color: var(--ink-muted, #86868b);
}
.xj-apr-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-primary, #1d1d1f);
}
.xj-apr-desc {
  margin: 0;
  font-size: 12px;
  color: var(--ink-secondary, #515154);
}
.xj-apr-result {
  margin: 0;
  font-size: 12px;
  font-weight: 600;
  color: #1c9c4a;
}
.xj-apr-actions {
  display: flex;
  gap: 8px;
  margin-top: 2px;
}

.xj-msg-meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  font-size: 10.5px;
  opacity: 0.68;
}

.xj-typing {
  font-size: 12px;
  color: var(--ink-muted, #86868b);
  padding: 4px 8px;
}

.xj-composer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 6px 6px 10px;
  border-radius: 999px;
  background: #ffffff;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.08), 0 6px 18px -10px rgba(0, 0, 0, 0.14);
  flex-shrink: 0;
}
.xj-composer input {
  flex: 1;
  min-width: 0;
  border: none;
  background: transparent;
  font: inherit;
  font-size: 13px;
  color: var(--ink-primary, #1d1d1f);
  outline: none;
}
.xj-send-btn {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  border: none;
  background: var(--apple-blue, #007aff);
  color: #ffffff;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
  flex-shrink: 0;
}
.xj-send-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* Skills Tab */
.xj-section-box {
  background: #ffffff;
  border-radius: 18px;
  padding: 13px;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.055);
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.xj-box-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-primary, #1d1d1f);
}
.xj-conn-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.xj-conn-card {
  padding: 10px;
  border-radius: 12px;
  background: #f5f5f7;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.xj-conn-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}
.xj-green-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #34c759;
  flex-shrink: 0;
}
.xj-conn-card p {
  margin: 0;
  font-size: 11px;
  color: var(--ink-muted, #86868b);
}
.xj-conn-metric {
  font-size: 11px;
  font-weight: 600;
  color: var(--apple-blue, #007aff);
}

.xj-skill-list {
  display: flex;
  flex-direction: column;
  gap: 7px;
}
.xj-skill-card {
  text-align: left;
  border: 1px solid rgba(0, 0, 0, 0.06);
  background: #f9f9fb;
  border-radius: 13px;
  padding: 10px 12px;
  cursor: pointer;
  font: inherit;
  transition: border-color 0.18s ease, background 0.18s ease;
}
.xj-skill-card:hover {
  border-color: rgba(0, 122, 255, 0.4);
  background: #ffffff;
}
.xj-skill-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: var(--ink-primary, #1d1d1f);
}
.xj-skill-cat {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 7px;
  border-radius: 999px;
  background: rgba(0, 122, 255, 0.1);
  color: var(--apple-blue, #007aff);
}
.xj-skill-card p {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--ink-secondary, #515154);
}

.xj-goal-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.xj-goal-row {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 5px;
}
.xj-goal-row span {
  color: var(--apple-blue, #007aff);
  font-weight: 600;
}
.xj-progress-track {
  height: 6px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.07);
  overflow: hidden;
}
.xj-progress-fill {
  height: 100%;
  border-radius: 999px;
  background: var(--apple-blue, #007aff);
}

.xj-backdrop-enter-active,
.xj-backdrop-leave-active {
  transition: opacity 0.22s ease;
}
.xj-backdrop-enter-active .xj-shell,
.xj-backdrop-leave-active .xj-shell {
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.22s ease;
}
.xj-backdrop-enter-from,
.xj-backdrop-leave-to {
  opacity: 0;
}
.xj-backdrop-enter-from .xj-shell,
.xj-backdrop-leave-to .xj-shell {
  transform: translateX(24px) scale(0.98);
  opacity: 0;
}

@media (max-width: 960px) {
  .xj-shell.is-expanded {
    width: 100%;
    height: 100%;
  }
  .xj-secondary-pane {
    display: none;
  }
}
</style>
