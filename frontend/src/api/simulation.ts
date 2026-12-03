import { getJson, sendJson } from './http';
import type { CommunityChannel } from './community';

export type ScenarioKey = 'TRAFFIC' | 'DISCUSSION' | 'IMPROVEMENT';
export type RunStatus = 'QUEUED' | 'RUNNING' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED' | 'ARCHIVED';
export interface SimulationFunnel {
  recommendationClickBps: number;
  questionBps: number;
  replyBps: number;
  returnBps: number;
  replyDelayMinutes: number;
}
export interface SimulationConfig {
  scenario: ScenarioKey;
  version: number;
  seed: number;
  from: string;
  to: string;
  visits: number;
  members: number;
  contentCount: number;
  sourceWeightsBps: Record<string, number>;
  activityWeightsBps: Record<string, number>;
  channelKeys: string[];
  funnel: SimulationFunnel;
}
export interface SimulationSummary {
  visits: number;
  impressions: number;
  initialExposures: number;
  clicks: number;
  pv: number;
  continuingVisits: number;
  interactions: number;
  points: number;
  members: number;
  content: number;
  eligibleQuestions: number;
  repliedQuestions: number;
  eligibleReaders: number;
  returningReaders: number;
  discussionReturningReaders: number;
  sources: Record<string, number>;
  activities: Record<string, number>;
}
export interface SimulationRun {
  runId: string;
  status: RunStatus;
  stage: string;
  progress: number;
  config: SimulationConfig;
  resultSummary: SimulationSummary | null;
  failureMessage: string | null;
  createdAt: string;
  cancelRequested: boolean;
}
export interface SimulationCatalog {
  canOperate: boolean;
  scenarios: { id: ScenarioKey; label: string; description: string; defaults: SimulationConfig }[];
  channels: CommunityChannel[];
  maxVisits: number;
  maxMembers: number;
  maxContent: number;
}
export interface SimulationTemplate { id: string; name: string; config: SimulationConfig; updatedAt: string }

export interface ComparisonValue { value: number | null; numerator: number; denominator: number | null }
export interface SimulationComparison {
  baseline: SimulationRun;
  variant: SimulationRun;
  changes: { field: string; baseline: unknown; variant: unknown }[];
  metrics: { key: string; label: string; unit: 'count' | 'average' | 'percent'; baseline: ComparisonValue;
    variant: ComparisonValue; delta: number | null }[];
}

const root = '/api/community/operations/simulations';
export const simulationApi = {
  compare: (baselineRunId: string, variantRunId: string) =>
    getJson<SimulationComparison>(root + '/compare', { baselineRunId, variantRunId }),
  catalog: () => getJson<SimulationCatalog>(root + '/scenarios'),
  unlock: (key: string) => sendJson<{ canOperate: boolean }>('POST', root + '/operator', { body: { key } }),
  runs: () => getJson<SimulationRun[]>(root + '/runs'),
  run: (id: string) => getJson<SimulationRun>(root + '/runs/' + encodeURIComponent(id)),
  create: (config: SimulationConfig, requestKey: string) =>
    sendJson<SimulationRun>('POST', root + '/runs', { body: { config, requestKey } }),
  action: (id: string, action: 'rerun' | 'cancel' | 'archive', requestKey?: string) =>
    sendJson<SimulationRun>('POST', root + '/runs/' + encodeURIComponent(id) + '/' + action,
      { body: requestKey ? { requestKey } : undefined }),
  templates: () => getJson<SimulationTemplate[]>(root + '/templates'),
  save: (name: string, config: SimulationConfig, id?: string) =>
    sendJson<SimulationTemplate>(id ? 'PATCH' : 'POST', root + '/templates' + (id ? '/' + encodeURIComponent(id) : ''),
      { body: { name, config } }),
};
