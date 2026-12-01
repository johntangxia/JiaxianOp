import { describe, it, expect } from "vitest";
import { normalizePeriodStart, queryFromRoute, createRequestGate, metricDelta, detailLink } from "./managementState";
import type { ManagementReport } from "../../api/managementTypes";
import { createMemoryHistory, createRouter } from "vue-router";
describe("management state", () => {
  it("uses calendar boundaries including cross-year ISO weeks", () => {
    expect(normalizePeriodStart("WEEK", "2026-01-01")).toBe("2025-12-29");
    expect(normalizePeriodStart("QUARTER", "2026-08-19")).toBe("2026-07-01");
    expect(normalizePeriodStart("MONTH", "invalid")).toBe("");
  });
  it("restores scope and ignores stale responses", () => {
    expect(queryFromRoute({ department: "无线 & 计算", period: "QUARTER", periodStart: "2026-07-01" }).department).toBe("无线 & 计算");
    const gate = createRequestGate(); const old = gate.start(); const latest = gate.start();
    expect(gate.current(old)).toBe(false); expect(gate.current(latest)).toBe(true);
  });
  it("renders a zero baseline without infinite growth", () => {
    expect(metricDelta({ key: "pv", label: "PV", value: 10, previousValue: 0, delta: 10, deltaRate: null, windowFrom: "", windowTo: "", availability: "COMPLETE" })).toBe("上期为 0");
  });
  it("keeps dates and encoded department context across a drilldown return", () => {
    const router=createRouter({history:createMemoryHistory(),routes:[{path:'/management',component:{}},{path:'/channels/:id',component:{}}]});
    const returnTo=router.resolve({path:'/management',query:{period:'MONTH',periodStart:'2026-09-01',department:'无线 & 计算'}}).fullPath;
    const report={department:'无线 & 计算',range:{from:'2026-09-01',to:'2026-09-30'}} as ManagementReport;
    const resolved=router.resolve(detailLink('/channels/6',report,returnTo));
    const restored=router.resolve(String(router.resolve(resolved.fullPath).query.returnTo));
    expect(queryFromRoute(restored.query)).toEqual({period:'MONTH',periodStart:'2026-09-01',department:'无线 & 计算'});
    expect(resolved.query.to).toBe('2026-09-30');
  });
});
