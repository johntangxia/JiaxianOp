<script setup lang="ts">
import { computed, provide, ref, watch } from "vue";
import zhCn from "element-plus/es/locale/lang/zh-cn";
import { useRoute, useRouter } from "vue-router";
import DashboardNavigation from "./navigation/DashboardNavigation.vue";
import HealthBadge from "./components/HealthBadge.vue";
import GuidanceButton from "./components/GuidanceButton.vue";
import GuidanceDrawer from "./components/GuidanceDrawer.vue";
import LiquidGlassOptics from "./components/LiquidGlassOptics.vue";
import XiaoJiaAvatar from "./components/assistant/XiaoJiaAvatar.vue";
import XiaoJiaPeekButton from "./components/assistant/XiaoJiaPeekButton.vue";
import XiaoJiaDrawer from "./components/assistant/XiaoJiaDrawer.vue";
import { useXiaoJia } from "./assistant/useXiaoJia";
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
const xiaoJia = useXiaoJia();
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
    <LiquidGlassOptics />
    <router-view v-if="route.meta.community" />
    <el-container v-else-if="operationsAccess === 'ready' && systemAllowed" direction="vertical" class="app-shell" :class="{ 'visit-flow-shell': route.name === 'visit-flow' }">
      <header class="ios-floating-dock" role="banner">
        <!-- Capsule 1: Brand Identity -->
        <div class="lg-capsule brand-capsule">
          <RouterLink :to="{ path: '/', query: simulationRunQuery() }" class="brand-link">
            <span class="ios-app-icon brand-emblem" aria-hidden="true">
              <svg viewBox="0 0 24 24" fill="none">
                <circle cx="12" cy="12" r="4" stroke="currentColor" stroke-width="1.8" />
                <path d="M12 3.5v3M12 17.5v3M3.5 12h3M17.5 12h3M6.2 6.2l2.1 2.1M15.7 15.7l2.1 2.1M17.8 6.2l-2.1 2.1M8.3 15.7l-2.1 2.1" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" />
              </svg>
            </span>
            <strong class="brand-name">稼先社区</strong>
          </RouterLink>
          <span class="brand-pill">运营分析看板</span>
          <span v-if="route.name !== 'visit-flow' && route.meta.title" class="page-title">{{ route.meta.title }}</span>
        </div>

        <!-- Capsule 2: Center Floating Liquid Glass Navigation -->
        <DashboardNavigation class="center-nav" />

        <!-- Capsule 3: Live Health + Actions -->
        <div class="lg-capsule actions-capsule">
          <HealthBadge />
          <GuidanceButton v-if="pageGuidance" :id="pageGuidance" :label="String(route.meta.title ?? '看板')" page />
          <button
            type="button"
            class="xiaojia-header-pill ios-pressable"
            data-testid="ops-open-xiaojia"
            title="打开个人助理小稼（快捷键 ⌘J）"
            @click="xiaoJia.openWorkbench({ tab: 'feed' })"
          >
            <XiaoJiaAvatar :size="26" show-dot />
            <span>小稼</span>
          </button>
          <RouterLink v-if="viewer?.available" to="/community" class="community-cta ios-pressable">
            <span>返回社区</span>
            <span aria-hidden="true">↗</span>
          </RouterLink>
        </div>
      </header>

      <el-main>
        <SimulationBatchBar v-if="showSimulationPicker" />
        <p v-if="viewer?.demo && route.query.simulationExit === '1'" class="muted sim-exit-note">已退出模拟批次，此看板显示默认 Demo 数据。</p>
        <div v-if="managementReturn" class="management-return lg-capsule">
          <el-button link type="primary" @click="router.push(managementReturn!)">← 返回管理者看板</el-button>
          <span v-if="route.query.sourceScope" class="muted">来自负责部门 {{ route.query.sourceScope }}；当前页按所选对象或全站口径展示。</span>
          <span v-if="route.path.startsWith('/channels/')" class="muted">日期已保留；频道详情的环比使用等长上期，与管理看板的自然周期可能不同。</span>
        </div>
        <router-view v-if="simulationReady" v-slot="{ Component }">
          <Transition name="ios-page" mode="out-in">
            <component :is="Component" :key="route.path + ':' + requestedSimulation" />
          </Transition>
        </router-view>
      </el-main>
    </el-container>

    <main v-else class="ops-access">
      <section class="panel ops-access-card ios-stagger-in">
        <span class="ios-app-icon brand-emblem ops-emblem" aria-hidden="true">稼</span>
        <p v-if="operationsAccess === 'loading'">正在确认看板权限…</p>
        <p v-else-if="operationsAccess === 'login'">运营看板仅向授权人员开放。<a :href="'/oauth2/authorization/community?returnTo=' + encodeURIComponent(route.fullPath)">使用企业账号登录</a></p>
        <p v-else-if="operationsAccess === 'denied' || !systemAllowed">当前账号没有运营权限。</p>
        <p v-else>暂时无法确认看板权限。</p>
        <div class="ops-access-actions">
          <RouterLink class="community-cta ios-pressable" to="/community">返回稼先社区</RouterLink>
          <button v-if="operationsAccess === 'error'" class="ops-retry ios-pressable" type="button" @click="checkOperations">重试</button>
        </div>
      </section>
    </main>
    <GuidanceDrawer />
    <XiaoJiaPeekButton />
    <XiaoJiaDrawer />
  </el-config-provider>
</template>

<style scoped>
.ios-floating-dock {
  position: sticky;
  top: 12px;
  z-index: 40;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 6px 0 4px;
  flex-wrap: nowrap;
}

.brand-capsule,
.actions-capsule {
  display: flex;
  align-items: center;
  gap: 7px;
  min-height: 46px;
  padding: 4px 10px 4px 6px;
  box-sizing: border-box;
}
.actions-capsule {
  padding: 4px 7px 4px 9px;
  gap: 6px;
  flex-shrink: 0;
}

.brand-link {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  text-decoration: none;
  color: var(--ink-primary);
  white-space: nowrap;
}
.brand-emblem {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(155deg, #0a84ff 0%, #007aff 100%);
  box-shadow:
    inset 0 1.5px 1px rgba(255, 255, 255, 0.55),
    0 5px 12px -4px rgba(0, 122, 255, 0.45);
}
.brand-emblem svg {
  width: 18px;
  height: 18px;
}
.brand-name {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--ink-primary);
}
.brand-pill {
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.05);
  color: var(--ink-secondary);
  font-size: 11.5px;
  font-weight: 600;
  white-space: nowrap;
}
.page-title {
  padding-left: 10px;
  border-left: 1px solid rgba(0, 0, 0, 0.1);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 180px;
}

.center-nav {
  flex: 0 1 auto;
}

.xiaojia-header-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 34px;
  padding: 0 11px 0 6px;
  border-radius: 999px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  background: rgba(255, 255, 255, 0.84);
  color: var(--ink-primary);
  font: inherit;
  font-size: 12.5px;
  font-weight: 620;
  cursor: pointer;
  white-space: nowrap;
}
.xiaojia-header-pill:hover {
  background: #ffffff;
  border-color: rgba(0, 122, 255, 0.32);
  color: var(--apple-blue);
}

.community-cta {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-height: 34px;
  padding: 0 13px;
  border-radius: 999px;
  background: var(--apple-blue);
  color: #ffffff;
  font-size: 12.5px;
  font-weight: 620;
  text-decoration: none;
  white-space: nowrap;
  box-shadow:
    0 5px 14px -5px rgba(0, 122, 255, 0.5),
    inset 0 1px 0 rgba(255, 255, 255, 0.36);
}
@media (hover: hover) {
  .community-cta:hover {
    background: #006be0;
    box-shadow:
      0 7px 18px -5px rgba(0, 122, 255, 0.58),
      inset 0 1px 0 rgba(255, 255, 255, 0.44);
  }
}
.community-cta:focus-visible {
  outline: 2px solid var(--apple-blue);
  outline-offset: 2px;
}

.sim-exit-note {
  margin: 0 0 12px;
  padding: 8px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.72);
}

.management-return {
  display: inline-flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  margin-bottom: 14px;
  padding: 7px 14px;
  font-size: 12px;
}

.visit-flow-shell .el-main {
  min-width: 0;
  padding: 14px 0 22px;
}

.ops-access {
  min-height: 100dvh;
  display: grid;
  place-items: center;
  padding: 24px;
}
.ops-access-card {
  width: min(420px, 100%);
  display: grid;
  justify-items: center;
  text-align: center;
  gap: 14px;
  padding: 32px 26px;
}
.ops-emblem {
  width: 48px;
  height: 48px;
  font-size: 20px;
}
.ops-access-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}
.ops-retry {
  min-height: 34px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.14);
  background: #fff;
  color: var(--ink-primary);
  font: inherit;
  font-size: 13px;
  cursor: pointer;
}

@media (max-width: 1360px) {
  .brand-pill {
    display: none;
  }
}

@media (max-width: 1120px) {
  .ios-floating-dock {
    flex-wrap: wrap;
    row-gap: 8px;
  }
  .center-nav {
    order: 3;
    width: 100%;
    justify-content: center;
  }
}

@media (max-width: 640px) {
  .ios-floating-dock {
    top: 8px;
    gap: 8px;
  }
  .brand-pill,
  .page-title {
    display: none;
  }
  .brand-capsule,
  .actions-capsule {
    min-height: 42px;
    padding: 4px 9px 4px 6px;
  }
}
</style>
