<script setup lang="ts">
import { ref } from 'vue';

const twinActive = ref(true);
const boundaries = ref([
  { id: 'b1', label: '能源 / 计算 / 光 内部公开语料自动答疑', level: 'L2 内部公开', enabled: true },
  { id: 'b2', label: '跨部门圆桌初步观点起草（需人工确认）', level: 'L3 部门受控', enabled: true },
  { id: 'b3', label: '绝密级芯片参数 / 未公开专利（严格禁止读取）', level: 'L4 绝密隔离', enabled: false },
]);

const approvals = ref([
  { id: 'ap1', action: '向制造部沈知微发送 AI DC 冷板良率联调邀约函', scope: '跨部门消息外发', status: 'pending' as 'pending' | 'approved' | 'rejected' },
  { id: 'ap2', action: '将《AI DC 联合预研提案 #PR-2026-0842》提交评审委员会', scope: '公开发布 / 立项写入', status: 'pending' as 'pending' | 'approved' | 'rejected' },
]);

const auditLogs = ref([
  { id: 'lg1', time: '23:18:04', actor: 'L5 数字分身', detail: '检索帖子 #346/#347（白名单命中），拒绝对 L4 绝密目录发起访问', result: '合规 ✓' },
  { id: 'lg2', time: '23:12:41', actor: '小稼审批网关', detail: '拦截自动发帖请求，转入人工二次确认队列 #ap2', result: '已拦截保护' },
]);

function decide(id: string, decision: 'approved' | 'rejected') {
  const row = approvals.value.find((a) => a.id === id);
  if (!row) return;
  row.status = decision;
  auditLogs.value.unshift({
    id: 'lg-' + Date.now(),
    time: new Date().toTimeString().slice(0, 8),
    actor: '林致远（人工审批）',
    detail: `${decision === 'approved' ? '批准执行' : '已驳回'}：${row.action}`,
    result: decision === 'approved' ? '留痕执行 ✓' : '已拦截',
  });
}
</script>

<template>
  <section class="hub-page" data-testid="f12-security-center">
    <header class="hub-hero">
      <div>
        <span class="hub-kicker">F12 · P12 / P15 安全治理与 L5 分身演进</span>
        <h1>L5 专家数字分身 × 权限边界与安全审批中心</h1>
        <p>严格执行“检索零越权、写操作强审批、全链路可审计”红线，让 20 万专家放心托付自己的数字分身。</p>
      </div>
      <button
        type="button"
        class="sec-switch"
        :class="{ active: twinActive }"
        data-testid="f12-twin-toggle"
        @click="twinActive = !twinActive"
      >
        {{ twinActive ? '● L5 数字分身：受控运行中' : '○ L5 数字分身：已暂停' }}
      </button>
    </header>

    <div class="sec-grid">
      <article class="sec-card">
        <h3>1. 分身授权边界与密级隔离白名单</h3>
        <div class="sec-list">
          <label v-for="b in boundaries" :key="b.id" class="sec-row">
            <div>
              <strong>{{ b.label }}</strong>
              <small>{{ b.level }}</small>
            </div>
            <input v-model="b.enabled" type="checkbox" :data-testid="`f12-bound-${b.id}`" />
          </label>
        </div>
      </article>

      <article class="sec-card" data-testid="f12-approval-queue">
        <h3>2. 高风险写操作 · 人工二次审批队列</h3>
        <div class="sec-list">
          <div v-for="ap in approvals" :key="ap.id" class="sec-apr-card">
            <div class="sec-apr-top">
              <span class="sec-scope">{{ ap.scope }}</span>
              <span class="sec-st" :class="`is-${ap.status}`">
                {{ ap.status === 'pending' ? '待你确认' : ap.status === 'approved' ? '已批准执行 ✓' : '已驳回' }}
              </span>
            </div>
            <strong>{{ ap.action }}</strong>
            <div v-if="ap.status === 'pending'" class="sec-apr-btns">
              <button type="button" class="sec-ok-btn" :data-testid="`f12-approve-${ap.id}`" @click="decide(ap.id, 'approved')">✓ 同意执行</button>
              <button type="button" class="sec-no-btn" :data-testid="`f12-reject-${ap.id}`" @click="decide(ap.id, 'rejected')">✕ 驳回</button>
            </div>
          </div>
        </div>
      </article>
    </div>

    <article class="sec-card" data-testid="f12-audit-log">
      <h3>3. 全链路检索与推理审计轨迹（100% 可回溯）</h3>
      <div class="audit-table">
        <div v-for="lg in auditLogs" :key="lg.id" class="audit-row">
          <span class="audit-time">{{ lg.time }}</span>
          <strong class="audit-actor">{{ lg.actor }}</strong>
          <span class="audit-detail">{{ lg.detail }}</span>
          <span class="audit-res">{{ lg.result }}</span>
        </div>
      </div>
    </article>
  </section>
</template>

<style scoped>
.hub-page { display: grid; gap: 16px; }
.hub-hero {
  display: flex; justify-content: space-between; align-items: flex-start; gap: 14px; flex-wrap: wrap;
  padding: 20px 22px; border-radius: 22px;
  background: linear-gradient(145deg, rgba(255,255,255,0.92), rgba(235,246,255,0.88));
  border: 1px solid rgba(0, 122, 255, 0.22);
}
.hub-kicker {
  display: inline-block; font-size: 11.5px; font-weight: 700; color: #0051d5;
  background: rgba(0, 122, 255, 0.12); padding: 3px 10px; border-radius: 999px; margin-bottom: 6px;
}
.hub-hero h1 { margin: 0 0 6px; font-size: 21px; color: #0f172a; }
.hub-hero p { margin: 0; font-size: 13.5px; color: #475569; }
.sec-switch {
  padding: 9px 16px; border-radius: 999px; border: 1px solid rgba(15,23,42,0.16);
  background: #fff; color: #475569; font-size: 12.5px; font-weight: 700; cursor: pointer;
}
.sec-switch.active { background: rgba(16,185,129,0.14); border-color: rgba(16,185,129,0.4); color: #047857; }
.sec-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 14px; }
.sec-card {
  padding: 16px 18px; border-radius: 18px; background: rgba(255,255,255,0.93);
  border: 1px solid rgba(15,23,42,0.08);
}
.sec-card h3 { margin: 0 0 12px; font-size: 15px; color: #0f172a; }
.sec-list { display: grid; gap: 10px; }
.sec-row {
  display: flex; justify-content: space-between; align-items: center; gap: 12px;
  padding: 10px 12px; border-radius: 12px; background: rgba(15,23,42,0.035); cursor: pointer;
}
.sec-row strong { display: block; font-size: 13px; color: #0f172a; }
.sec-row small { font-size: 11.5px; color: #64748b; }
.sec-apr-card {
  padding: 11px 13px; border-radius: 13px; border: 1px solid rgba(245,158,11,0.3);
  background: rgba(255,251,235,0.85); display: grid; gap: 7px;
}
.sec-apr-top { display: flex; justify-content: space-between; font-size: 11.5px; }
.sec-scope { font-weight: 700; color: #b45309; }
.sec-st.is-pending { color: #b45309; font-weight: 700; }
.sec-st.is-approved { color: #059669; font-weight: 700; }
.sec-st.is-rejected { color: #dc2626; font-weight: 700; }
.sec-apr-card strong { font-size: 13px; color: #0f172a; }
.sec-apr-btns { display: flex; gap: 8px; }
.sec-ok-btn {
  padding: 6px 13px; border-radius: 999px; border: none;
  background: linear-gradient(135deg, #007aff, #0051d5); color: #fff; font-size: 12px; font-weight: 700; cursor: pointer;
}
.sec-no-btn {
  padding: 6px 12px; border-radius: 999px; border: 1px solid rgba(220,38,38,0.3);
  background: #fff; color: #dc2626; font-size: 12px; font-weight: 700; cursor: pointer;
}
.audit-table { display: grid; gap: 7px; }
.audit-row {
  display: grid; grid-template-columns: 76px 130px 1fr 86px; gap: 10px; align-items: center;
  padding: 9px 11px; border-radius: 10px; background: rgba(15,23,42,0.035); font-size: 12.2px;
}
.audit-time { color: #64748b; font-family: monospace; }
.audit-actor { color: #0f172a; }
.audit-detail { color: #334155; }
.audit-res { text-align: right; font-weight: 700; color: #059669; }
</style>
