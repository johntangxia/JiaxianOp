import { getJson, sendJson } from "./http";
import type { ManagementQuery, ManagementReport, ManagementSettings, ManagementTarget, ManagementTasks, TaskReview } from "./managementTypes";
export const fetchManagementReport = (query: ManagementQuery) => getJson<ManagementReport>("/api/management/report", { ...query });
export const fetchManagementSettings = () => getJson<ManagementSettings>("/api/management/settings");
export const fetchManagementTasks = (department?: string) => getJson<ManagementTasks>("/api/management/tasks", { department });
export const saveChannelOwner = (id: number, department: string) =>
  sendJson<void>("PUT", `/api/admin/management/channel-owners/${id}`, { body: { department } });
export const saveManagementTarget = (target: ManagementTarget) =>
  sendJson<void>("PUT", "/api/admin/management/targets", { body: target });
export const fetchTaskReview = (id: number) => getJson<{ review: TaskReview | null }>(`/api/growth/tasks/${id}/review`);
export const saveTaskReview = (id: number, summary: string) =>
  sendJson<TaskReview>("PUT", `/api/admin/growth/tasks/${id}/review`, { body: { summary } });
