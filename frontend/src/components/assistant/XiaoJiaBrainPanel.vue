<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useXiaoJia } from '../../assistant/useXiaoJia';
import type { LlmProviderId, XiaoJiaAction, XiaoJiaBrainTab, XiaoJiaPetMode } from '../../assistant/types';
import XiaoJiaAvatar from './XiaoJiaAvatar.vue';

const xj = useXiaoJia();
const { state, avatarPresets, providerPresets, currentAvatar, currentProvider, pendingApprovalCount } = xj;

const fileInputRef = ref<HTMLInputElement | null>(null);
const previewAction = ref<XiaoJiaAction>('idle');
const selectedModel = ref(state.selectedModel);
const apiKeyInput = ref(xj.apiKeyFor(state.providerId));
const showKey = ref(false);
const keySavedNotice = ref('');
const newMemoryText = ref('');
const expandedArtifactId = ref<string | null>(null);
const copiedId = ref<string | null>(null);

watch(
  () => state.providerId,
  (pid) => {
    const preset = providerPresets.find((p) => p.id === pid) ?? providerPresets[0];
    selectedModel.value = preset.models.includes(state.selectedModel) ? state.selectedModel : preset.defaultModel;
    apiKeyInput.value = xj.apiKeyFor(pid);
    keySavedNotice.value = '';
  },
);

const brainTabs = computed<Array<{ id: XiaoJiaBrainTab; label: string; badge?: number }>>(() => [
  { id: 'soul', label: '形象与大脑' },
  { id: 'approvals', label: '审批', badge: pendingApprovalCount.value || undefined },
  { id: 'schedule', label: '定时' },
  { id: 'artifacts', label: '产物库', badge: state.artifacts.length || undefined },
  { id: 'trace', label: '轨迹' },
]);

const previewActions: Array<{ id: XiaoJiaAction; label: string }> = [
  { id: 'idle', label: '待机' },
  { id: 'run', label: '跑动' },
  { id: 'happy', label: '欢跃' },
  { id: 'peek', label: '探头' },
  { id: 'think', label: '思考' },
];

const petModes: Array<{ id: XiaoJiaPetMode; label: string }> = [
  { id: 'roam', label: '自由漫游' },
  { id: 'peek', label: '仅角落探头' },
  { id: 'hidden', label: '隐藏浮宠' },
];

function selectProvider(id: LlmProviderId) {
  const preset = providerPresets.find((p) => p.id === id) ?? providerPresets[0];
  selectedModel.value = preset.defaultModel;
  apiKeyInput.value = xj.apiKeyFor(id);
  xj.configureLlm({ providerId: id, model: preset.defaultModel, apiKey: apiKeyInput.value });
  keySavedNotice.value = id === 'offline' ? '已切换为内置离线智能引擎（免配置）' : '';
}

function saveLlmSettings() {
  xj.configureLlm({
    providerId: state.providerId,
    model: selectedModel.value,
    apiKey: apiKeyInput.value,
  });
  keySavedNotice.value = apiKeyInput.value.trim()
    ? `已保存 ${currentProvider.value.name} · ${selectedModel.value}`
    : '已保存模型选择（未填 Key 时将自动使用离线引擎）';
}

function triggerUpload() {
  fileInputRef.value?.click();
}

function onCustomFileChange(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  if (!file) return;
  const isVideo = file.type.startsWith('video/');
  if (isVideo) {
    const url = URL.createObjectURL(file);
    xj.setCustomMedia(url, 'video');
  } else {
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        xj.setCustomMedia(reader.result, 'image');
      }
    };
    reader.readAsDataURL(file);
  }
  input.value = '';
}

function submitMemory() {
  if (!newMemoryText.value.trim()) return;
  xj.addMemory(newMemoryText.value);
  newMemoryText.value = '';
}

async function copyArtifact(id: string, text: string) {
  try {
    await navigator.clipboard.writeText(text);
    copiedId.value = id;
    globalThis.setTimeout(() => {
      if (copiedId.value === id) copiedId.value = null;
    }, 1500);
  } catch {
    // Clipboard unavailable
  }
}
</script>

<template>
  <div class="xj-brain">
    <!-- Muse-inspired 5-Tab Transparent Brain Sub-navigation -->
    <div class="xj-subtabs" role="tablist" aria-label="小稼大脑模块">
      <button
        v-for="tab in brainTabs"
        :key="tab.id"
        type="button"
        role="tab"
        :aria-selected="state.brainTab === tab.id"
        class="xj-subtab"
        :class="{ active: state.brainTab === tab.id }"
        @click="xj.setBrainTab(tab.id)"
      >
        <span>{{ tab.label }}</span>
        <span v-if="tab.badge" class="xj-mini-badge">{{ tab.badge }}</span>
      </button>
    </div>

    <!-- Tab 1: Avatar Studio + LLM Engine + SOUL & Memory Dual Cards -->
    <div v-if="state.brainTab === 'soul'" class="xj-brain-scroll">
      <!-- Embodied Frameless Transparent Animated Stage -->
      <section class="xj-card xj-stage-card">
        <div class="xj-stage-head">
          <button
            type="button"
            class="xj-stage-pet-btn"
            title="点击试看小稼动作"
            @click="previewAction = previewAction === 'happy' ? 'run' : previewAction === 'run' ? 'idle' : 'happy'"
          >
            <XiaoJiaAvatar :size="84" :action="previewAction" show-ground-shadow />
          </button>
          <div class="xj-stage-meta">
            <div class="xj-stage-title-row">
              <strong>{{ state.soul.personaName }} · {{ state.customMediaUrl ? '自定义形象' : currentAvatar.name }}</strong>
              <span class="xj-pill-tag is-blue">透明动态</span>
            </div>
            <p class="xj-muted">{{ state.customMediaUrl ? '已启用你上传的专属形象' : currentAvatar.subtitle }}</p>
            <div class="xj-action-chips">
              <button
                v-for="act in previewActions"
                :key="act.id"
                type="button"
                class="xj-act-chip"
                :class="{ active: previewAction === act.id }"
                @click="previewAction = act.id"
              >
                {{ act.label }}
              </button>
            </div>
            <div class="xj-stage-actions">
              <button type="button" class="xj-soft-btn" @click="triggerUpload">
                上传图片 / 视频
              </button>
              <button
                v-if="state.customMediaUrl"
                type="button"
                class="xj-soft-btn"
                @click="xj.clearCustomMedia()"
              >
                恢复预设
              </button>
              <input
                ref="fileInputRef"
                type="file"
                accept="image/*,video/*"
                class="xj-hidden-input"
                @change="onCustomFileChange"
              />
            </div>
          </div>
        </div>

        <!-- 3x3 Frameless Transparent Animated Avatar Grid -->
        <div class="xj-avatar-grid">
          <button
            v-for="preset in avatarPresets"
            :key="preset.id"
            type="button"
            class="xj-avatar-tile"
            :class="{ selected: !state.customMediaUrl && state.avatarPresetId === preset.id }"
            :data-testid="`xiaojia-avatar-${preset.id}`"
            @click="xj.setAvatarPreset(preset.id)"
          >
            <XiaoJiaAvatar :size="54" :preset="preset" action="idle" />
            <span>{{ preset.name }}</span>
          </button>
        </div>

        <!-- 3-Mode Roaming Companion Switch -->
        <div class="xj-mode-block">
          <div>
            <strong>全局小稼漫游模式</strong>
            <p class="xj-muted">默认自由漫游：沿屏幕边缘巡逻探头，单击会跑动卖萌，双击秒开工作台</p>
          </div>
          <div class="xj-mode-pills" role="radiogroup" aria-label="小稼漫游模式">
            <button
              v-for="m in petModes"
              :key="m.id"
              type="button"
              class="xj-mode-pill"
              :class="{ active: state.petMode === m.id }"
              :data-testid="`xiaojia-petmode-${m.id}`"
              @click="xj.setPetMode(m.id)"
            >
              {{ m.label }}
            </button>
          </div>
        </div>

        <!-- Guide Bubble Placement Preference (Follow Pet vs Fixed Bottom Dock) -->
        <div class="xj-mode-block" style="margin-top:12px;">
          <div>
            <strong>导读悬浮窗位置</strong>
            <p class="xj-muted">默认跟随萌宠身旁（对话气泡感）；也可切换为底部居中固定导览条，鼠标不动连续点「下一条」</p>
          </div>
          <div class="xj-mode-pills" role="radiogroup" aria-label="导读悬浮窗位置">
            <button
              type="button"
              class="xj-mode-pill"
              :class="{ active: state.guidePosition === 'follow' }"
              data-testid="xiaojia-guidepos-follow"
              @click="xj.setGuidePosition('follow')"
            >
              跟随萌宠（默认）
            </button>
            <button
              type="button"
              class="xj-mode-pill"
              :class="{ active: state.guidePosition === 'dock' }"
              data-testid="xiaojia-guidepos-dock"
              @click="xj.setGuidePosition('dock')"
            >
              底部居中固定
            </button>
          </div>
        </div>
      </section>

      <!-- Dual Inference Engine & 4 Preconfigured LLM Providers -->
      <section class="xj-card">
        <div class="xj-section-head">
          <strong>推理引擎与大模型配置</strong>
          <span class="xj-pill-tag is-blue">{{ currentProvider.name }}</span>
        </div>
        <p class="xj-muted">默认内置离线引擎零配置即用；切换以下 4 家大模型只需输入 API Key，地址与模型由系统预置。</p>

        <div class="xj-provider-pills">
          <button
            v-for="p in providerPresets"
            :key="p.id"
            type="button"
            class="xj-provider-pill"
            :class="{ active: state.providerId === p.id }"
            :data-testid="`xiaojia-provider-${p.id}`"
            @click="selectProvider(p.id)"
          >
            {{ p.name }}
          </button>
        </div>

        <div v-if="currentProvider.requiresKey" class="xj-llm-form">
          <div class="xj-field">
            <label>模型选择（系统已预置接口地址）</label>
            <select v-model="selectedModel" class="xj-input" @change="saveLlmSettings">
              <option v-for="m in currentProvider.models" :key="m" :value="m">{{ m }}</option>
            </select>
          </div>
          <div class="xj-field">
            <label>API Key（仅保存在当前浏览器本地）</label>
            <div class="xj-key-row">
              <input
                v-model="apiKeyInput"
                :type="showKey ? 'text' : 'password'"
                class="xj-input"
                :placeholder="currentProvider.keyHint || '粘贴你的 API Key'"
              />
              <button type="button" class="xj-soft-btn" @click="showKey = !showKey">
                {{ showKey ? '隐藏' : '显示' }}
              </button>
              <button type="button" class="xj-primary-btn" @click="saveLlmSettings">
                保存
              </button>
            </div>
          </div>
          <p class="xj-endpoint-hint">Endpoint: {{ currentProvider.baseUrl }}</p>
        </div>
        <p v-if="keySavedNotice" class="xj-save-notice">{{ keySavedNotice }}</p>
      </section>

      <!-- Muse-style Red/Blue SOUL & Memory Dual Cards -->
      <div class="xj-dual-cards">
        <section class="xj-card xj-soul-card">
          <div class="xj-section-head">
            <strong class="xj-soul-label">SOUL · 身份与护栏</strong>
          </div>
          <p class="xj-body-text"><strong>角色：</strong>{{ state.soul.roleTitle }}</p>
          <p class="xj-body-text"><strong>风格：</strong>{{ state.soul.toneStyle }}</p>
          <p class="xj-body-text"><strong>护栏：</strong>{{ state.soul.guardrailNote }}</p>
        </section>

        <section class="xj-card xj-memory-card">
          <div class="xj-section-head">
            <strong class="xj-memory-label">MEMORY · 长期记忆 ({{ state.memories.length }})</strong>
          </div>
          <ul class="xj-memory-list">
            <li v-for="(mem, idx) in state.memories" :key="idx">
              <span>{{ mem }}</span>
              <button type="button" class="xj-icon-x" aria-label="删除记忆" @click="xj.removeMemory(idx)">×</button>
            </li>
          </ul>
          <form class="xj-memory-form" @submit.prevent="submitMemory">
            <input
              v-model="newMemoryText"
              class="xj-input"
              placeholder="新增偏好记忆（如：周五优先看无线频道）"
            />
            <button type="submit" class="xj-soft-btn">记住</button>
          </form>
        </section>
      </div>
    </div>

    <!-- Tab 2: Human-in-the-Loop Approvals -->
    <div v-else-if="state.brainTab === 'approvals'" class="xj-brain-scroll">
      <div v-if="state.approvals.length === 0" class="xj-empty-card xj-card">
        <strong>暂无待审批操作</strong>
        <p class="xj-muted">当小稼需要帮你写入社区草稿箱、创建增长任务或确认告警时，都会在这里和对话中弹出审批卡片。</p>
      </div>
      <section v-for="req in state.approvals" :key="req.id" class="xj-card xj-approval-item">
        <div class="xj-section-head">
          <strong>{{ req.title }}</strong>
          <span class="xj-status-pill" :class="`is-${req.status}`">
            {{ req.status === 'pending' ? '待你确认' : req.status === 'approved' ? '已执行' : '已拒绝' }}
          </span>
        </div>
        <p class="xj-muted">{{ req.targetSummary }}</p>
        <p v-if="req.resultNote" class="xj-result-note">{{ req.resultNote }}</p>
        <div v-if="req.status === 'pending'" class="xj-approval-actions">
          <button type="button" class="xj-primary-btn" @click="xj.approveAction(req.id)">同意执行</button>
          <button type="button" class="xj-soft-btn" @click="xj.rejectAction(req.id)">暂不执行</button>
        </div>
      </section>
    </div>

    <!-- Tab 3: Scheduled Automation Templates (6 presets) -->
    <div v-else-if="state.brainTab === 'schedule'" class="xj-brain-scroll">
      <section v-for="auto in state.automations" :key="auto.id" class="xj-card xj-auto-card">
        <div class="xj-section-head">
          <div>
            <strong>{{ auto.title }}</strong>
            <span class="xj-pill-tag">{{ auto.scheduleLabel }}</span>
          </div>
          <label class="xj-switch">
            <input type="checkbox" :checked="auto.enabled" @change="xj.toggleAutomation(auto.id)" />
            <span class="xj-slider" />
          </label>
        </div>
        <p class="xj-muted">{{ auto.description }}</p>
        <div class="xj-auto-foot">
          <span class="xj-muted">{{ auto.lastRunLabel ? `上次运行：${auto.lastRunLabel}` : '尚未运行' }}</span>
          <button type="button" class="xj-soft-btn" @click="xj.runAutomationNow(auto.id)">立即试跑</button>
        </div>
      </section>
    </div>

    <!-- Tab 4: Artifacts Knowledge Compounding Library -->
    <div v-else-if="state.brainTab === 'artifacts'" class="xj-brain-scroll">
      <section v-for="art in state.artifacts" :key="art.id" class="xj-card xj-artifact-card">
        <div class="xj-section-head">
          <strong>{{ art.title }}</strong>
          <span class="xj-muted">{{ art.createdAt }}</span>
        </div>
        <pre v-if="expandedArtifactId === art.id" class="xj-artifact-pre">{{ art.content }}</pre>
        <p v-else class="xj-muted xj-clamp">{{ art.content.replace(/[#*|`]/g, '') }}</p>
        <div class="xj-auto-foot">
          <button
            type="button"
            class="xj-soft-btn"
            @click="expandedArtifactId = expandedArtifactId === art.id ? null : art.id"
          >
            {{ expandedArtifactId === art.id ? '收起正文' : '展开全文' }}
          </button>
          <button type="button" class="xj-soft-btn" @click="copyArtifact(art.id, art.content)">
            {{ copiedId === art.id ? '已复制 ✓' : '复制 Markdown' }}
          </button>
        </div>
      </section>
    </div>

    <!-- Tab 5: Transparent Activity Trace -->
    <div v-else class="xj-brain-scroll">
      <section class="xj-card">
        <div class="xj-section-head">
          <strong>全透明执行轨迹</strong>
          <span class="xj-muted">最近 {{ state.logs.length }} 条</span>
        </div>
        <ul class="xj-trace-list">
          <li v-for="log in state.logs" :key="log.id">
            <span class="xj-trace-dot" :class="`is-${log.status}`" />
            <div class="xj-trace-body">
              <div class="xj-trace-row">
                <strong>{{ log.action }}</strong>
                <span class="xj-muted">{{ log.timeLabel }}</span>
              </div>
              <p class="xj-muted">{{ log.detail }}</p>
            </div>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>

<style scoped>
.xj-brain {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  gap: 10px;
}

.xj-subtabs {
  display: flex;
  gap: 4px;
  padding: 4px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.045);
  flex-shrink: 0;
}

.xj-subtab {
  flex: 1;
  border: none;
  background: transparent;
  padding: 6px 8px;
  border-radius: 999px;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-secondary, #515154);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  transition: background 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}
.xj-subtab.active {
  background: #ffffff;
  color: var(--apple-blue, #007aff);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.xj-mini-badge {
  min-width: 16px;
  height: 16px;
  padding: 0 5px;
  border-radius: 999px;
  background: rgba(0, 122, 255, 0.14);
  color: var(--apple-blue, #007aff);
  font-size: 10.5px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.xj-brain-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-right: 2px;
}

.xj-card {
  background: #ffffff;
  border-radius: 18px;
  padding: 14px;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.055), 0 4px 14px -8px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.xj-stage-head {
  display: flex;
  align-items: center;
  gap: 12px;
}
.xj-stage-pet-btn {
  border: none;
  background: transparent;
  padding: 0;
  cursor: pointer;
  flex-shrink: 0;
}
.xj-action-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 2px;
}
.xj-act-chip {
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: #f5f5f7;
  color: var(--ink-secondary, #515154);
  border-radius: 999px;
  padding: 2px 8px;
  font: inherit;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
}
.xj-act-chip.active {
  background: rgba(0, 122, 255, 0.12);
  border-color: var(--apple-blue, #007aff);
  color: var(--apple-blue, #007aff);
}
.xj-mode-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
}
.xj-mode-pills {
  display: flex;
  gap: 5px;
  padding: 3px;
  border-radius: 999px;
  background: #f2f2f7;
}
.xj-mode-pill {
  flex: 1;
  border: none;
  background: transparent;
  padding: 6px 8px;
  border-radius: 999px;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-secondary, #515154);
  cursor: pointer;
}
.xj-mode-pill.active {
  background: #ffffff;
  color: var(--apple-blue, #007aff);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
}
.xj-stage-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.xj-stage-title-row {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.xj-stage-actions {
  display: flex;
  gap: 6px;
  margin-top: 2px;
}
.xj-hidden-input {
  display: none;
}

.xj-avatar-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
}
.xj-avatar-tile {
  border: 1.5px solid rgba(0, 0, 0, 0.06);
  background: #f8f8fa;
  border-radius: 14px;
  padding: 9px 6px 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  font: inherit;
  font-size: 11.5px;
  font-weight: 600;
  color: var(--ink-primary, #1d1d1f);
  transition: border-color 0.2s ease, background 0.2s ease, transform 0.2s ease;
}
.xj-avatar-tile:hover {
  background: #ffffff;
  transform: translateY(-1px);
}
.xj-avatar-tile.selected {
  border-color: var(--apple-blue, #007aff);
  background: rgba(0, 122, 255, 0.07);
  color: var(--apple-blue, #007aff);
}

.xj-toggle-row,
.xj-section-head,
.xj-auto-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.xj-toggle-row {
  padding-top: 8px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
}

.xj-provider-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.xj-provider-pill {
  border: 1px solid rgba(0, 0, 0, 0.09);
  background: #f5f5f7;
  color: var(--ink-primary, #1d1d1f);
  border-radius: 999px;
  padding: 6px 11px;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.18s ease;
}
.xj-provider-pill.active {
  background: var(--apple-blue, #007aff);
  border-color: var(--apple-blue, #007aff);
  color: #ffffff;
}

.xj-llm-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 10px;
  border-radius: 12px;
  background: #f5f5f7;
}
.xj-field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.xj-field label {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--ink-secondary, #515154);
}
.xj-key-row {
  display: flex;
  gap: 6px;
}
.xj-input {
  flex: 1;
  min-width: 0;
  border: 1px solid rgba(0, 0, 0, 0.12);
  background: #ffffff;
  border-radius: 10px;
  padding: 7px 10px;
  font: inherit;
  font-size: 12.5px;
  color: var(--ink-primary, #1d1d1f);
}
.xj-input:focus {
  outline: 2px solid rgba(0, 122, 255, 0.28);
  border-color: var(--apple-blue, #007aff);
}
.xj-endpoint-hint {
  margin: 0;
  font-size: 11px;
  color: var(--ink-muted, #86868b);
  word-break: break-all;
}
.xj-save-notice {
  margin: 0;
  font-size: 12px;
  font-weight: 600;
  color: #1c9c4a;
}

.xj-dual-cards {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}
.xj-soul-card {
  border-left: 3px solid #ff5c5c;
}
.xj-memory-card {
  border-left: 3px solid var(--apple-blue, #007aff);
}
.xj-soul-label {
  color: #d93025;
  font-size: 12.5px;
}
.xj-memory-label {
  color: var(--apple-blue, #007aff);
  font-size: 12.5px;
}
.xj-body-text {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.5;
  color: var(--ink-primary, #1d1d1f);
}

.xj-memory-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.xj-memory-list li {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  padding: 7px 9px;
  border-radius: 10px;
  background: rgba(0, 122, 255, 0.06);
  font-size: 12px;
  line-height: 1.45;
  color: var(--ink-primary, #1d1d1f);
}
.xj-icon-x {
  border: none;
  background: transparent;
  color: var(--ink-muted, #86868b);
  cursor: pointer;
  font-size: 15px;
  line-height: 1;
}
.xj-memory-form {
  display: flex;
  gap: 6px;
}

.xj-muted {
  margin: 0;
  font-size: 12px;
  line-height: 1.45;
  color: var(--ink-muted, #86868b);
}
.xj-pill-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.055);
  color: var(--ink-secondary, #515154);
  font-size: 11px;
  font-weight: 600;
  margin-left: 6px;
}
.xj-pill-tag.is-blue {
  background: rgba(0, 122, 255, 0.11);
  color: var(--apple-blue, #007aff);
}

.xj-primary-btn,
.xj-soft-btn {
  border: none;
  border-radius: 999px;
  padding: 6px 12px;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
}
.xj-primary-btn {
  background: var(--apple-blue, #007aff);
  color: #ffffff;
}
.xj-soft-btn {
  background: rgba(0, 0, 0, 0.06);
  color: var(--ink-primary, #1d1d1f);
}
.xj-soft-btn:hover {
  background: rgba(0, 0, 0, 0.1);
}

.xj-switch {
  position: relative;
  display: inline-block;
  width: 42px;
  height: 24px;
  flex-shrink: 0;
}
.xj-switch input {
  opacity: 0;
  width: 0;
  height: 0;
}
.xj-slider {
  position: absolute;
  inset: 0;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.18);
  transition: background 0.2s ease;
  cursor: pointer;
}
.xj-slider::before {
  content: '';
  position: absolute;
  left: 2px;
  top: 2px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #ffffff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.2);
  transition: transform 0.22s cubic-bezier(0.22, 1.35, 0.36, 1);
}
.xj-switch input:checked + .xj-slider {
  background: var(--apple-blue, #007aff);
}
.xj-switch input:checked + .xj-slider::before {
  transform: translateX(18px);
}

.xj-status-pill {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}
.xj-status-pill.is-pending {
  background: rgba(255, 149, 0, 0.15);
  color: #c96a00;
}
.xj-status-pill.is-approved {
  background: rgba(52, 199, 89, 0.15);
  color: #1c9c4a;
}
.xj-status-pill.is-rejected {
  background: rgba(0, 0, 0, 0.07);
  color: var(--ink-muted, #86868b);
}
.xj-approval-actions {
  display: flex;
  gap: 8px;
}
.xj-result-note {
  margin: 0;
  font-size: 12px;
  color: #1c9c4a;
  font-weight: 600;
}

.xj-clamp {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.xj-artifact-pre {
  margin: 0;
  padding: 10px;
  border-radius: 12px;
  background: #f5f5f7;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11.5px;
  line-height: 1.55;
  white-space: pre-wrap;
  color: var(--ink-primary, #1d1d1f);
}

.xj-trace-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.xj-trace-list li {
  display: flex;
  gap: 9px;
  align-items: flex-start;
}
.xj-trace-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-top: 5px;
  flex-shrink: 0;
  background: #34c759;
}
.xj-trace-dot.is-pending {
  background: #ff9500;
}
.xj-trace-dot.is-fallback {
  background: #007aff;
}
.xj-trace-body {
  flex: 1;
  min-width: 0;
}
.xj-trace-row {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  font-size: 12.5px;
}
.xj-empty-card {
  text-align: center;
  padding: 28px 16px;
}
</style>
