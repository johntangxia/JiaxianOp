type DashboardLink = { readonly path: string; readonly label: string };
type DashboardGroup = { readonly id: string; readonly label: string; readonly links: readonly DashboardLink[] };

export const dashboardGroups = [
  { id: "management", label: "管理看板", links: [
    { path: "/management", label: "管理者看板" },
    { path: "/", label: "总览看板" },
    { path: "/ops-radar", label: "敏捷运营雷达" },
  ] },
  { id: "traffic", label: "流量分析", links: [
    { path: "/channels", label: "频道驾驶舱" },
    { path: "/visit-flow", label: "访问流向" },
    { path: "/contest", label: "频道竞赛榜" },
    { path: "/compare", label: "对比分析" },
  ] },
  { id: "audience", label: "人群分析", links: [
    { path: "/readers", label: "读者分析" },
    { path: "/creators", label: "创作者分析" },
    { path: "/users", label: "用户分析" },
  ] },
  { id: "operations", label: "运营工具", links: [
    { path: "/growth", label: "增长闭环" },
    { path: "/leaderboard", label: "积分排行榜" },
    { path: "/kol", label: "KOL 管理" },
    { path: "/dikw", label: "DIKW 知识图谱" },
    { path: "/warroom", label: "跨频道作战沙盘" },
    { path: "/operations/settings/simulation", label: "运营设置" },
  ] },
  { id: "system", label: "系统管理", links: [
    { path: "/admin/simulator", label: "数据模拟器" },
    { path: "/admin/points-config", label: "积分权重" },
    { path: "/admin/playbook", label: "建议文案库" },
    { path: "/admin/security-center", label: "L5 分身与安全审计" },
  ] },
] as const satisfies readonly DashboardGroup[];

export type DashboardGroupId = (typeof dashboardGroups)[number]["id"];

const channelDrilldown = /^\/(accounts|bloggers|contents)\//;

export function dashboardSection(routePath: string): { groupId: DashboardGroupId; path: string } | undefined {
  const path = channelDrilldown.test(routePath) ? "/channels" : routePath;
  for (const group of dashboardGroups) {
    const link = group.links.find(item => item.path === path || (item.path !== "/" && path.startsWith(item.path + "/")));
    if (link) return { groupId: group.id, path: link.path };
  }
}
