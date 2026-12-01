import type { ChannelRow, GrowthTaskView } from "./types";
export type ManagementPeriod = "WEEK" | "MONTH" | "QUARTER";
export interface ManagementQuery { period: ManagementPeriod; periodStart?: string; department?: string }
export interface ManagementMetric {
  key: string; label: string; value: number | null; previousValue: number | null;
  delta: number | null; deltaRate: number | null; windowFrom: string; windowTo: string; availability: string;
}
export interface ManagementTarget {
  scopeType: "OVERALL" | "CHANNEL"; scopeId: number; period: ManagementPeriod;
  periodStart: string; metric: "PV" | "CTR"; targetValue: number;
}
export interface ManagementSettings {
  channels: { channelId: number; name: string; category: string; department: string | null }[];
  departments: string[]; targets: ManagementTarget[];
}
export interface ManagedChannel { channel: Omit<ChannelRow, 'previous'> & { previous: ChannelRow['previous'] | null }; department: string | null; median: number | null; target: number | null }
export interface ManagementContribution { channelId: number; name: string; current: number; previous: number | null; delta: number | null }
export interface ManagementTrend { from: string; to: string; pv: number | null; previousYearPv: number | null; creators: number | null; commenters: number | null; uv: number | null; depth: number | null; interaction: number | null }
export interface ManagementReport {
  dataAsOf: string | null; dataFrom: string | null; department: string | null; scopeLabel: string; available: boolean;
  range: { period: ManagementPeriod; from: string; to: string; previousFrom: string; previousTo: string; complete: boolean };
  kpis: ManagementMetric[]; pvTrend: ManagementTrend[]; channelRows: ManagedChannel[]; contributions: ManagementContribution[];
  expertSummary: { snapshotDate: string | null; stars: number; stable: number; alerts: number };
  discussions: { contentId: number; type: string; comments: number; participants: number }[];
  targets: ManagementTarget[];
}
export interface TaskReview { summary: string; baselineValue: number | null; currentValue: number | null; targetValue: number; reviewedAt: string }
export interface ManagementTasks {
  taskAsOf: string; doing: number; pendingReview: number; overdue: number; total: number;
  tasks: { view: GrowthTaskView; overdue: boolean; needsReview: boolean; review: TaskReview | null }[];
}
