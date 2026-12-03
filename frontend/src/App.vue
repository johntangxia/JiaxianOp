<script setup lang="ts">
import { computed, provide, ref, watch } from "vue";
import zhCn from "element-plus/es/locale/lang/zh-cn";
import { useRoute, useRouter } from "vue-router";
import DashboardNavigation from "./navigation/DashboardNavigation.vue";
import HealthBadge from "./components/HealthBadge.vue";
import GuidanceButton from "./components/GuidanceButton.vue";
import GuidanceDrawer from "./components/GuidanceDrawer.vue";
import { createGuidanceController, guidanceKey } from "./guidance/context";
import { loadCommunityViewer, viewer } from "./community/state";
import { ApiError } from "./api/http";
import { getPageGuidance } from "./guidance/catalog";
import SimulationBatchBar from "./views/simulation/SimulationBatchBar.vue";
import { activeSimulation, normalizedSimulationId, simulationRunQuery, supportsSimulationPage } from "./simulation/runScope";

const route = useRoute();
const router = useRouter();
const showSimulationPicker = computed(() => viewer.value?.demo === true && supportsSimulationPage(route.path));
const requestedSimulation = computed(() => showSimulationPicker.value ? normalizedSimulationId(route.query.runId) ?? String(route.query.runId ?? "") : "");
const simulationReady = computed(() => !requestedSimulation.value || activeSimulation.value?.runId === requestedSimulation.value);
const managementReturn = computed(() => typeof route.query.returnTo === "string" && /^\/management(?:\?|$)/.test(route.query.returnTo) ? route.query.returnTo : null);
const guidance = createGuidanceController();
provide(guidanceKey, guidance);
watch(() => route.path, () => guidance.routeChanged(), { flush: "sync" });
const pageGuidance = computed(() => getPageGuidance(String(route.name ?? ""), guidance.state.tabRoute === route.name ? guidance.state.tab ?? undefined : undefined));

const systemAllowed = computed(() => {
  if (!route.path.startsWith('/admin/') || !viewer.value?.available) return true;
  return viewer.value.canManageSystem && route.path !== '/admin/simulator';
});
const operationsAccess = ref<"loading" | "ready" | "login" | "denied" | "error">("loading");
async function checkOperations() {
  try {
    const member = await loadCommunityViewer();
    operationsAccess.value = member.canOpenOperations ? "ready" : "denied";
  } catch (error) {
    operationsAccess.value = error instanceof ApiError && error.status === 401 ? "login"
      : error instanceof ApiError && error.status === 403 ? "denied" : "error";
  }
}
watch(() => route.meta.community, community => {
  if (!community) void checkOperations();
}, { immediate: true });
</script>

<template>
  <el-config-provider :locale="zhCn">
    <router-view v-if="route.meta.community" />
    <el-container v-else-if="operationsAccess === 'ready' && systemAllowed" direction="vertical" class="app-shell" :class="{ 'visit-flow-shell': route.name === 'visit-flow' }">
      <el-header height="54px" class="app-header">
        <div class="app-identity">
          <RouterLink :to="{ path: '/', query: simulationRunQuery() }" class="brand-name">稼先社区</RouterLink>
          <span class="brand-description">运营分析看板</span>
          <span v-if="route.name !== 'visit-flow'" class="page-title">{{ route.meta.title }}</span>
        </div>
        <div class="header-actions"><RouterLink v-if="viewer?.available" to="/community">返回社区</RouterLink><GuidanceButton v-if="pageGuidance" :id="pageGuidance" :label="String(route.meta.title ?? '看板')" page /><HealthBadge /></div>
      </el-header>
      <DashboardNavigation />
      <el-main>
        <SimulationBatchBar v-if="showSimulationPicker" />
        <p v-if="viewer?.demo && route.query.simulationExit === '1'" class="muted">已退出模拟批次，此看板显示默认 Demo 数据。</p>
        <div v-if="managementReturn" class="management-return">
          <el-button link type="primary" @click="router.push(managementReturn!)">← 返回管理者看板</el-button>
          <span v-if="route.query.sourceScope" class="muted">来自负责部门 {{ route.query.sourceScope }}；当前页按所选对象或全站口径展示。</span>
          <span v-if="route.path.startsWith('/channels/')" class="muted">日期已保留；频道详情的环比使用等长上期，与管理看板的自然周期可能不同。</span>
        </div>
        <router-view v-if="simulationReady" :key="route.path + ':' + requestedSimulation" />
      </el-main>
    </el-container>
    <main v-else class="ops-access">
      <p v-if="operationsAccess === 'loading'">正在确认看板权限…</p>
      <p v-else-if="operationsAccess === 'login'">运营看板仅向授权人员开放。<a :href="'/oauth2/authorization/community?returnTo=' + encodeURIComponent(route.fullPath)">使用企业账号登录</a></p>
      <p v-else-if="operationsAccess === 'denied' || !systemAllowed">当前账号没有运营权限。</p>
      <p v-else>暂时无法确认看板权限。</p>
      <RouterLink to="/community">返回稼先社区</RouterLink>
      <button v-if="operationsAccess === 'error'" type="button" @click="checkOperations">重试</button>
    </main>
    <GuidanceDrawer />
  </el-config-provider>
</template>

<style scoped>
.ops-access { padding: 24px; }
.app-header { padding-inline: 17px; }
.app-identity, .header-actions { display: flex; align-items: center; gap: 12px; }
.app-identity { min-width: 0; }
.header-actions { flex-shrink: 0; }
.brand-name { color: #172b42; font-size: 16px; font-weight: 700; text-decoration: none; white-space: nowrap; }
.brand-description { color: #51647c; font-size: 12px; white-space: nowrap; }
.page-title {
  padding-left: 12px;
  border-left: 1px solid var(--color-border);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.management-return { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; margin-bottom: 14px; font-size: 12px; }
.visit-flow-shell .el-main { min-width: 0; padding: 15px 17px 18px; }
@media (max-width: 560px) {
  .app-header { padding-inline: 10px; }
  .app-identity, .header-actions { gap: 7px; }
  .brand-description { display: none; }
  .page-title { padding-left: 7px; font-size: 13px; }
  .visit-flow-shell .el-main { padding: 12px 10px; }
}
</style>
