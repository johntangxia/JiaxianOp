import { describe, expect, it } from "vitest";
import { dashboardGroups, dashboardSection } from "./dashboardNavigation";

describe("顶部分组导航", () => {
  it("每个现有看板入口归入唯一的分类", () => {
    expect(dashboardGroups.map(group => group.label)).toEqual([
      "管理看板", "流量分析", "人群分析", "运营工具", "系统管理",
    ]);
    const links = dashboardGroups.flatMap(group => group.links.map(link => link.path));
    expect(new Set(links).size).toBe(links.length);
    expect([...links].sort()).toEqual([
      "/", "/management", "/operations/settings/simulation", "/channels", "/visit-flow", "/contest", "/compare",
      "/readers", "/creators", "/users", "/growth", "/leaderboard", "/kol",
      "/admin/simulator", "/admin/points-config", "/admin/playbook",
    ].sort());
    for (const group of dashboardGroups) {
      for (const { path } of group.links) {
        expect(dashboardSection(path)).toEqual({ groupId: group.id, path });
      }
    }
  });

  it("详情页按所属看板高亮，KOL 详情仅归运营工具", () => {
    for (const path of ["/channels/6", "/accounts/4", "/contents/10", "/bloggers/12"]) {
      expect(dashboardSection(path)).toEqual({ groupId: "traffic", path: "/channels" });
    }
    expect(dashboardSection("/users/18")).toEqual({ groupId: "audience", path: "/users" });
    expect(dashboardSection("/kol/99")).toEqual({ groupId: "operations", path: "/kol" });
    expect(dashboardSection("/kol-old/99")).toBeUndefined();
  });
});
