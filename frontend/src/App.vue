<script setup lang="ts">
import { computed, provide, ref, watch } from "vue";
import zhCn from "element-plus/es/locale/lang/zh-cn";
import { useRoute, useRouter } from "vue-router";
import HealthBadge from "./components/HealthBadge.vue";
import GuidanceButton from "./components/GuidanceButton.vue";
import GuidanceDrawer from "./components/GuidanceDrawer.vue";
import { createGuidanceController, guidanceKey } from "./guidance/context";
import { getPageGuidance } from "./guidance/catalog";

const route = useRoute();
const router = useRouter();
const flowMenuOpen = ref(false);
const managementReturn = computed(() => typeof route.query.returnTo === "string" && /^\/management(?:\?|$)/.test(route.query.returnTo) ? route.query.returnTo : null);
const guidance = createGuidanceController();
provide(guidanceKey, guidance);
watch(() => route.path, () => guidance.routeChanged(), { flush: "sync" });
watch(() => route.path, () => { flowMenuOpen.value = false; });
const pageGuidance = computed(() => getPageGuidance(String(route.name ?? ""), guidance.state.tabRoute === route.name ? guidance.state.tab ?? undefined : undefined));
// 详情页高亮对应的一级菜单
const activeMenu = computed(() => {
  if (route.path.startsWith("/kol")) return "/kol";
  if (route.path.startsWith("/channels") || route.path.startsWith("/accounts") || route.path.startsWith("/contents")) return "/channels";
  if (route.path.startsWith("/bloggers")) return "/channels";
  if (route.path.startsWith("/users")) return "/users";
  return route.path;
});
</script>

<template>
  <el-config-provider :locale="zhCn">
    <el-container class="app-shell" :class="{ 'visit-flow-shell': route.name === 'visit-flow' }">
      <el-aside width="200px" class="app-aside">
        <div class="brand">稼先社区<br /><small>运营分析看板</small></div>
        <button
          v-if="route.name === 'visit-flow'"
          class="flow-menu-toggle"
          type="button"
          :aria-expanded="flowMenuOpen"
          aria-controls="app-navigation"
          @click="flowMenuOpen = !flowMenuOpen"
        >{{ flowMenuOpen ? '收起导航' : '展开导航' }}</button>
        <el-menu id="app-navigation" :default-active="activeMenu" :default-openeds="['admin']" router class="app-menu" :class="{ 'flow-menu-open': flowMenuOpen }">
          <el-menu-item index="/management">管理者看板</el-menu-item>
          <el-menu-item index="/">总览看板</el-menu-item>
          <el-menu-item index="/channels">频道驾驶舱</el-menu-item>
          <el-menu-item index="/visit-flow">访问流向</el-menu-item>
          <el-menu-item index="/contest">频道竞赛榜</el-menu-item>
          <el-menu-item index="/compare">对比分析</el-menu-item>
          <el-menu-item index="/readers">读者分析</el-menu-item>
          <el-menu-item index="/creators">创作者分析</el-menu-item>
          <el-menu-item index="/users">用户分析</el-menu-item>
          <el-menu-item index="/growth">增长闭环</el-menu-item>
          <el-menu-item index="/leaderboard">积分排行榜</el-menu-item>
          <el-menu-item index="/kol">KOL 管理</el-menu-item>
          <el-sub-menu index="admin">
            <template #title>系统管理</template>
            <el-menu-item index="/admin/simulator">数据模拟器</el-menu-item>
            <el-menu-item index="/admin/points-config">积分权重</el-menu-item>
            <el-menu-item index="/admin/playbook">建议文案库</el-menu-item>
          </el-sub-menu>
        </el-menu>
      </el-aside>
      <el-container>
        <el-header class="app-header" :class="{ 'management-header': route.path === '/management' }">
          <span class="page-title">{{ route.meta.title }}</span>
          <div class="header-actions"><GuidanceButton v-if="pageGuidance" :id="pageGuidance" :label="String(route.meta.title ?? '看板')" page /><HealthBadge /></div>
        </el-header>
        <el-main>
          <div v-if="managementReturn" class="management-return">
            <el-button link type="primary" @click="router.push(managementReturn!)">← 返回管理者看板</el-button>
            <span v-if="route.query.sourceScope" class="muted">来自负责部门 {{ route.query.sourceScope }}；当前页按所选对象或全站口径展示。</span>
            <span v-if="route.path.startsWith('/channels/')" class="muted">日期已保留；频道详情的环比使用等长上期，与管理看板的自然周期可能不同。</span>
          </div>
          <router-view />
        </el-main>
      </el-container>
    </el-container>
    <GuidanceDrawer />
  </el-config-provider>
</template>

<style scoped>
.management-return { display:flex;flex-wrap:wrap;gap:12px;align-items:center;margin-bottom:14px;font-size:12px; }
.header-actions { display: flex; align-items: center; gap: 14px; }
.management-header .page-title { font-size:24px; letter-spacing:-.5px; }
.visit-flow-shell > .el-container { min-width: 0; }
.flow-menu-toggle { display: none; }
@media (max-width: 680px) {
  .visit-flow-shell { flex-direction: column; }
  .visit-flow-shell .app-aside { position: relative; width: 100%; }
  .visit-flow-shell .brand { padding: 10px 14px; font-size: 15px; }
  .visit-flow-shell .brand br { display: none; }
  .visit-flow-shell .brand small { margin-left: 8px; }
  .visit-flow-shell .app-menu { display: none; }
  .visit-flow-shell .flow-menu-open { display: block; max-height: 48vh; overflow-y: auto; }
  .flow-menu-toggle {
    position: absolute;
    top: 6px;
    right: 10px;
    display: block;
    border: 1px solid #6a7a9d;
    border-radius: 6px;
    padding: 5px 8px;
    background: transparent;
    color: #fff;
    font: inherit;
    font-size: 12px;
  }
  .visit-flow-shell .app-header { padding: 0 12px; }
  .visit-flow-shell .el-main { padding: 12px; }
}
</style>
