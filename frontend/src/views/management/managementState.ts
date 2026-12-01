import type { ManagementPeriod, ManagementQuery, ManagementMetric, ManagementReport } from "../../api/managementTypes";
export function normalizePeriodStart(period: ManagementPeriod, value: string): string {
  const day = new Date(value.slice(0, 10) + "T00:00:00Z");
  if (!Number.isFinite(day.getTime())) return "";
  if (period === "WEEK") day.setUTCDate(day.getUTCDate() - (day.getUTCDay() + 6) % 7);
  else {
    day.setUTCDate(1);
    if (period === "QUARTER") day.setUTCMonth(Math.floor(day.getUTCMonth() / 3) * 3);
  }
  return day.toISOString().slice(0, 10);
}
export function queryFromRoute(q: Record<string, unknown>): ManagementQuery {
  const period: ManagementPeriod = q.period === "WEEK" || q.period === "QUARTER" ? q.period : "MONTH";
  const start = typeof q.periodStart === "string" ? normalizePeriodStart(period, q.periodStart) : "";
  return { period, periodStart: start || undefined, department: typeof q.department === "string" && q.department ? q.department : undefined };
}
export function valueText(value: number | null | undefined, percent = false, decimals = 0): string {
  if (value == null) return "—";
  return percent ? (value * 100).toFixed(1) + "%" : value.toLocaleString("zh-CN", { maximumFractionDigits: decimals });
}
export function metricDelta(metric: ManagementMetric): string {
  if (metric.delta === null) return metric.previousValue === null ? "暂无完整对比期" : "暂无数据";
  if (metric.key === "interaction") return (metric.delta >= 0 ? "+" : "") + (metric.delta * 100).toFixed(1) + " 个百分点";
  if (metric.key === "creators") return (metric.delta >= 0 ? "+" : "") + metric.delta + " 人";
  return metric.deltaRate === null ? "上期为 0" : (metric.deltaRate >= 0 ? "+" : "") + valueText(metric.deltaRate, true);
}
export function detailLink(path: string, report: ManagementReport, returnTo: string) {
  return { path, query: { from: report.range.from, to: report.range.to, returnTo, sourceScope: report.department || undefined } };
}
export function createRequestGate() {
  let version = 0;
  return { start: () => ++version, current: (id: number) => version === id };
}
