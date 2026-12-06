<script setup lang="ts">
import { computed, ref } from 'vue';
import CommunityAvatar from './CommunityAvatar.vue';

export interface RoundtableReply {
  id: string;
  author: string;
  dept: string;
  body: string;
  badge: string;
}

const props = defineProps<{
  postTitle: string;
  commentCount: number;
}>();

const emit = defineEmits<{
  (e: 'experts-joined', replies: RoundtableReply[]): void;
}>();

type Stage = 'idle' | 'clustered' | 'invited' | 'extracted' | 'approved';
const stage = ref<Stage>('idle');
const busy = ref(false);

const isAidc = computed(() => /AI\s*DC|液冷|超节点|算力|能效/i.test(props.postTitle || ''));
const displayCount = computed(() => Math.max(props.commentCount, 82));

const consensusText = computed(() =>
  isAidc.value
    ? '推理稀疏度前馈可削平 3× 功耗波峰；KV-Cache 需分级卸载至近算存储'
    : '端到端指标需打破单部门边界，以跨产业联合实测作为统一验收基线'
);
const conflictText = computed(() =>
  isAidc.value
    ? '200kW 冷板微流道在量产装配下的气密良率边界与专利布局尚未收敛'
    : '方案在规模制造良率与跨层接口规范上仍存在关键视角缺位'
);

const invitedReplies: RoundtableReply[] = [
  {
    id: 'rt-duan',
    author: '段明哲',
    dept: '制造部 · 工艺架构师',
    badge: '微米级焊接良率 99.4%',
    body: '【跨界补位 · 制造部】采用真空钎焊 + 氦质谱微漏全检方案，200kW 微流道冷板量产气密良率已稳达 99.4%，可支撑规模交付边界。'
  },
  {
    id: 'rt-qi',
    author: '齐衡远',
    dept: '知识产权部 · 系统专利师',
    badge: '3 项系统级专利空白点',
    body: '【跨界补位 · 知识产权部】交叉检索近五年全球液冷与算力协同专利，已标出 3 项高价值系统级专利空白点，建议同步提交联合专利包。'
  }
];

function openRoundtable() {
  stage.value = 'clustered';
}

function inviteExperts() {
  if (busy.value) return;
  busy.value = true;
  setTimeout(() => {
    busy.value = false;
    stage.value = 'invited';
    emit('experts-joined', invitedReplies);
  }, 420);
}

function extractProposal() {
  if (busy.value) return;
  busy.value = true;
  setTimeout(() => {
    busy.value = false;
    stage.value = 'extracted';
  }, 420);
}

function approveProposal() {
  stage.value = 'approved';
}

function resetDemo() {
  stage.value = 'idle';
}
</script>

<template>
  <section class="rt-shell" :data-rt-stage="stage">
    <!-- Idle Banner -->
    <div v-if="stage === 'idle'" class="rt-banner">
      <div class="rt-banner-copy">
        <span class="rt-kicker">✦ AI 主持跨界圆桌辩论</span>
        <p class="rt-banner-text">
          已扫描 <strong>{{ displayCount }} 条</strong> 跨部门评论，发现 <strong>2 个缺位产业视角</strong>（制造部、知识产权部）
        </p>
      </div>
      <button type="button" class="rt-btn-primary" data-rt-btn="open" @click="openRoundtable">
        ✦ 开启 AI 跨界圆桌
      </button>
    </div>

    <!-- Expanded Interactive Roundtable Stage -->
    <div v-else class="rt-stage">
      <header class="rt-head">
        <div class="rt-head-left">
          <span class="rt-kicker">✦ AI 跨界圆桌主持人 · 实时运行中</span>
          <span class="rt-meta">已解析 {{ displayCount }} 条讨论 · 5 产业共振</span>
        </div>
        <button type="button" class="rt-reset" @click="resetDemo">重置演示</button>
      </header>

      <!-- STEP 01: Consensus & Conflict -->
      <div class="rt-card">
        <div class="rt-step-row">
          <span class="rt-step-pill">STEP 01</span>
          <strong>百层盖楼实时聚类：自动提炼共识与核心分歧</strong>
          <span class="rt-badge is-blue">已解析 {{ displayCount }} 条</span>
        </div>
        <div class="rt-dual">
          <div class="rt-box is-ok">
            <span>✓ 已达成共识（2 条）</span>
            <strong>{{ consensusText }}</strong>
          </div>
          <div class="rt-box is-warn">
            <span>⚡ 核心分歧（1 条）</span>
            <strong>{{ conflictText }}</strong>
          </div>
        </div>
      </div>

      <!-- STEP 02: Missing Perspectives & Cross-Domain Invite -->
      <div class="rt-card" :class="{ 'is-focus': stage === 'clustered' || stage === 'invited' }">
        <div class="rt-step-row">
          <span class="rt-step-pill">STEP 02</span>
          <strong>AI 识别视角盲区 · 定向摇人补位发声</strong>
          <span class="rt-badge" :class="stage === 'clustered' ? 'is-warn' : 'is-good'">
            {{ stage === 'clustered' ? '检测到 2 个缺位产业' : '2 位大咖已入场 ✓' }}
          </span>
        </div>

        <div v-if="stage === 'clustered'" class="rt-action-strip">
          <p>当前讨论集中在算法与算力间拉锯，缺少<strong>制造部</strong>（良率边界）与<strong>知识产权部</strong>（专利布局）把关。</p>
          <button type="button" class="rt-btn-primary" data-rt-btn="invite" :disabled="busy" @click="inviteExperts">
            {{ busy ? '正在定向邀约…' : '🎯 定向摇人补位（制造部 / 知识产权部）' }}
          </button>
        </div>

        <div v-else class="rt-experts">
          <article v-for="rep in invitedReplies" :key="rep.id" class="rt-expert-card">
            <CommunityAvatar :name="rep.author" :size="36" />
            <div class="rt-expert-info">
              <div class="rt-expert-top">
                <strong>{{ rep.author }}</strong>
                <span>{{ rep.dept }}</span>
                <em>✓ 已补位</em>
              </div>
              <p>{{ rep.body }}</p>
            </div>
          </article>
        </div>
      </div>

      <!-- STEP 03: Extract & Approve Joint Proposal -->
      <div v-if="stage === 'invited' || stage === 'extracted' || stage === 'approved'" class="rt-card" :class="{ 'is-focus': stage === 'extracted' }">
        <div class="rt-step-row">
          <span class="rt-step-pill">STEP 03</span>
          <strong>辩论收敛 · 一键萃取可立项联合预研提案</strong>
          <span class="rt-badge is-good">
            {{ stage === 'approved' ? '已提交预研评审 ✓' : stage === 'extracted' ? '提案已生成 ✓' : '待萃取' }}
          </span>
        </div>

        <div v-if="stage === 'invited'" class="rt-action-strip">
          <p>5 产业核心实测已全部对齐，可立即自动生成带原帖出处与贡献专家署名的联合预研提案。</p>
          <button type="button" class="rt-btn-primary" data-rt-btn="extract" :disabled="busy" @click="extractProposal">
            {{ busy ? '正在萃取提案…' : '✨ 一键萃取联合预研提案' }}
          </button>
        </div>

        <div v-else class="rt-proposal">
          <div class="rt-prop-head">
            <div>
              <h4>《AI DC 五层能效与液冷良率联合预研提案 v1》</h4>
              <div class="rt-prop-tags">
                <span>5 产业同屏共振</span>
                <span>挂载 7 篇实测出处</span>
                <span>保留 6 位专家署名</span>
                <span>收敛周期 3周→3天</span>
              </div>
            </div>
          </div>
          <ul class="rt-prop-points">
            <li>① 模型稀疏度前馈反控 200kW 液冷泵阀，推理峰值功耗削平 3×</li>
            <li>② 锁定真空钎焊 + 氦质谱全检工艺，冷板量产气密良率稳达 99.4%</li>
            <li>③ 同步布局 3 项系统级跨层专利，纳入 Q2 预研立项评审</li>
          </ul>
          <div class="rt-prop-foot">
            <span v-if="stage === 'approved'" class="rt-approved-pill">
              ✅ 人工已确认提交公司级预研评审 · 审计编号 #PR-2026-0842
            </span>
            <template v-else>
              <span class="rt-guard-note">🛡 安全红线：需专家本人确认后正式提交立项</span>
              <button type="button" class="rt-btn-primary" data-rt-btn="approve" @click="approveProposal">
                ✓ 人工确认并提交预研评审
              </button>
            </template>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.rt-shell {
  margin: 18px 0 20px;
  border-radius: 20px;
  background: linear-gradient(145deg, rgba(246, 251, 255, 0.96), rgba(235, 245, 255, 0.9));
  border: 1.5px solid rgba(0, 122, 255, 0.26);
  box-shadow: 0 14px 32px -18px rgba(0, 62, 168, 0.28);
  padding: 16px 18px;
}
.rt-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}
.rt-kicker {
  display: inline-flex;
  align-items: center;
  padding: 4px 11px;
  border-radius: 999px;
  background: rgba(0, 122, 255, 0.12);
  color: #0051d5;
  font-size: 12.5px;
  font-weight: 800;
}
.rt-banner-text {
  margin: 6px 0 0;
  font-size: 14.5px;
  color: #1e293b;
  line-height: 1.45;
}
.rt-btn-primary {
  appearance: none;
  border: 0;
  cursor: pointer;
  padding: 10px 18px;
  border-radius: 999px;
  background: linear-gradient(135deg, #007aff, #0051d5);
  color: #ffffff;
  font-size: 14px;
  font-weight: 800;
  box-shadow: 0 10px 22px -10px rgba(0, 81, 213, 0.65);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  white-space: nowrap;
}
.rt-btn-primary:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 14px 26px -10px rgba(0, 81, 213, 0.78);
}
.rt-btn-primary:disabled {
  opacity: 0.7;
  cursor: wait;
}

.rt-stage {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.rt-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.rt-head-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.rt-meta {
  font-size: 13px;
  font-weight: 600;
  color: #475569;
}
.rt-reset {
  appearance: none;
  border: 1px solid rgba(15, 23, 42, 0.12);
  background: rgba(255, 255, 255, 0.85);
  color: #475569;
  font-size: 12.5px;
  font-weight: 700;
  padding: 5px 12px;
  border-radius: 999px;
  cursor: pointer;
}

.rt-card {
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid rgba(15, 23, 42, 0.08);
  border-radius: 16px;
  padding: 14px 16px;
  display: flex;
  flex-direction: column;
  gap: 11px;
  animation: rtFadeUp 0.34s cubic-bezier(0.22, 1, 0.36, 1);
}
.rt-card.is-focus {
  border-color: rgba(0, 122, 255, 0.36);
  box-shadow: 0 10px 24px -14px rgba(0, 81, 213, 0.25);
}
.rt-step-row {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-wrap: wrap;
  font-size: 14.5px;
  color: #0f172a;
}
.rt-step-pill {
  padding: 3px 9px;
  border-radius: 7px;
  background: linear-gradient(135deg, #007aff, #0051d5);
  color: #ffffff;
  font-size: 11.5px;
  font-weight: 850;
}
.rt-badge {
  margin-left: auto;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
}
.rt-badge.is-blue { background: rgba(0, 122, 255, 0.12); color: #0051d5; }
.rt-badge.is-warn { background: #fef3c7; color: #b45309; }
.rt-badge.is-good { background: #dcfce7; color: #15803d; }

.rt-dual {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.rt-box {
  padding: 11px 13px;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.rt-box.is-ok { background: #f0fdf4; border: 1px solid rgba(22, 163, 74, 0.24); }
.rt-box.is-warn { background: #fffbeb; border: 1px solid rgba(245, 158, 11, 0.32); }
.rt-box span { font-size: 12px; font-weight: 800; color: #334155; }
.rt-box strong { font-size: 13.5px; font-weight: 700; line-height: 1.44; color: #0f172a; }

.rt-action-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 11px 13px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px dashed rgba(0, 122, 255, 0.32);
}
.rt-action-strip p {
  margin: 0;
  font-size: 13.5px;
  color: #334155;
  flex: 1;
  min-width: 200px;
  line-height: 1.45;
}

.rt-experts {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
.rt-expert-card {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 11px 12px;
  border-radius: 13px;
  background: #f8fafc;
  border: 1px solid rgba(0, 122, 255, 0.18);
}
.rt-expert-info { flex: 1; min-width: 0; }
.rt-expert-top {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
  margin-bottom: 4px;
}
.rt-expert-top strong { font-size: 13.5px; color: #0f172a; }
.rt-expert-top span { font-size: 12px; color: #64748b; }
.rt-expert-top em { margin-left: auto; font-style: normal; font-size: 12px; font-weight: 800; color: #059669; }
.rt-expert-info p { margin: 0; font-size: 13px; line-height: 1.45; color: #334155; }

.rt-proposal {
  padding: 13px 15px;
  border-radius: 14px;
  background: linear-gradient(150deg, #f8fbff, #eef6ff);
  border: 1px solid rgba(0, 122, 255, 0.24);
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.rt-proposal h4 { margin: 0 0 6px; font-size: 15.5px; font-weight: 850; color: #0f172a; }
.rt-prop-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.rt-prop-tags span {
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(0, 122, 255, 0.1);
  color: #0051d5;
  font-size: 12px;
  font-weight: 750;
}
.rt-prop-points {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 5px;
  font-size: 13.5px;
  font-weight: 600;
  color: #1e293b;
}
.rt-prop-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding-top: 8px;
  border-top: 1px solid rgba(0, 122, 255, 0.12);
}
.rt-guard-note { font-size: 12.5px; font-weight: 700; color: #b45309; }
.rt-approved-pill {
  padding: 7px 14px;
  border-radius: 999px;
  background: #dcfce7;
  color: #15803d;
  font-size: 13px;
  font-weight: 800;
}

@media (max-width: 720px) {
  .rt-dual, .rt-experts { grid-template-columns: 1fr; }
  .rt-shell { padding: 13px 13px; }
  .rt-btn-primary { width: 100%; text-align: center; }
}

@keyframes rtFadeUp {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
