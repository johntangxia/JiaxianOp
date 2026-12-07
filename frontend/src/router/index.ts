import { createRouter, createWebHistory } from "vue-router";

import { communityRoutes } from "../community/communityRoutes";
import { inheritRun, supportsSimulationPage, validSimulationId } from "../simulation/runScope";

const router = createRouter({
  history: createWebHistory(),
  routes: [
    communityRoutes,
    { path: "/operations/settings/simulation", name: "simulation-settings", component: () => import("../views/simulation/SimulationSettingsView.vue"), meta: { title: "运营设置" } },
    { path: "/operations/settings/simulation/compare", name: "simulation-comparison", component: () => import("../views/simulation/SimulationComparisonView.vue"), meta: { title: "模拟对比" } },
    { path: "/operations/settings/simulation/runs/:runId", name: "simulation-run", component: () => import("../views/simulation/SimulationRunView.vue"), meta: { title: "模拟批次" } },
    { path: "/management", name: "management", component: () => import("../views/management/ManagementView.vue"), meta: { title: "管理者看板" } },
    { path: "/ops-radar", name: "ops-radar", component: () => import("../views/community/OpsRadarView.vue"), meta: { title: "敏捷运营雷达" } },
    { path: "/dikw", name: "dikw-graph", component: () => import("../views/community/DikwGraphView.vue"), meta: { title: "DIKW 知识图谱" } },
    { path: "/warroom", name: "warroom", component: () => import("../views/community/WarroomView.vue"), meta: { title: "跨频道作战沙盘" } },
    { path: "/admin/security-center", name: "security-center", component: () => import("../views/community/SecurityCenterView.vue"), meta: { title: "L5 分身与安全审计" } },
    { path: "/visit-flow", name: "visit-flow", component: () => import("../views/VisitFlowView.vue"), meta: { title: "访问流向" } },
    { path: "/", name: "overview", component: () => import("../views/OverviewView.vue"), meta: { title: "总览看板" } },
    {
      path: "/channels",
      name: "channels",
      component: () => import("../views/channels/ChannelCockpitView.vue"),
      meta: { title: "频道驾驶舱" },
    },
    {
      path: "/channels/:id",
      name: "channel-detail",
      component: () => import("../views/channels/ChannelDetailView.vue"),
      meta: { title: "频道详情" },
    },
    {
      path: "/readers",
      name: "readers",
      component: () => import("../views/readers/ReadersView.vue"),
      meta: { title: "读者分析" },
    },
    {
      path: "/creators",
      name: "creators",
      component: () => import("../views/creators/CreatorsView.vue"),
      meta: { title: "创作者分析" },
    },
    {
      path: "/users",
      name: "users",
      component: () => import("../views/users/UsersView.vue"),
      meta: { title: "用户分析" },
    },
    {
      path: "/users/:id",
      name: "user-detail",
      component: () => import("../views/users/UserDetailView.vue"),
      meta: { title: "用户 360" },
    },
    {
      path: "/growth",
      name: "growth",
      component: () => import("../views/growth/GrowthView.vue"),
      meta: { title: "增长闭环" },
    },
    {
      path: "/accounts/:id",
      name: "account-detail",
      component: () => import("../views/drill/AccountView.vue"),
      meta: { title: "账号详情" },
    },
    {
      path: "/bloggers/:id",
      name: "blogger-detail",
      component: () => import("../views/drill/BloggerView.vue"),
      meta: { title: "博主详情（作者视角）" },
    },
    {
      path: "/contents/:id",
      name: "content-detail",
      component: () => import("../views/drill/ContentView.vue"),
      meta: { title: "内容详情" },
    },
    {
      path: "/compare",
      name: "compare",
      component: () => import("../views/drill/CompareView.vue"),
      meta: { title: "对比分析" },
    },
    {
      path: "/contest",
      name: "contest",
      component: () => import("../views/contest/ContestView.vue"),
      meta: { title: "频道竞赛榜" },
    },
    {
      path: "/leaderboard",
      name: "leaderboard",
      component: () => import("../views/LeaderboardView.vue"),
      meta: { title: "积分排行榜" },
    },
    { path: "/kol", name: "kol", component: () => import("../views/kol/KolListView.vue"), meta: { title: "KOL 管理" } },
    {
      path: "/kol/:id",
      name: "kol-detail",
      component: () => import("../views/kol/KolDetailView.vue"),
      meta: { title: "博主详情" },
    },
    {
      path: "/admin/simulator",
      name: "simulator",
      component: () => import("../views/admin/SimulatorView.vue"),
      meta: { title: "数据模拟器" },
    },
    {
      path: "/admin/points-config",
      name: "points-config",
      component: () => import("../views/admin/PointsConfigView.vue"),
      meta: { title: "积分权重" },
    },
    {
      path: "/admin/playbook",
      name: "playbook",
      component: () => import("../views/admin/PlaybookView.vue"),
      meta: { title: "建议文案库" },
    },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});


router.beforeEach((to, from) => {
  const inherited = inheritRun(to.path,to.query,from.query.runId);
  if (inherited) return { path: to.path, query: inherited, hash: to.hash };
  if (validSimulationId(from.query.runId) && !supportsSimulationPage(to.path)
    && !to.meta.community && !to.path.startsWith("/operations/settings/") && !to.query.simulationExit) {
    return { path: to.path, query: { ...to.query, simulationExit: '1' }, hash: to.hash };
  }
});

export default router;
