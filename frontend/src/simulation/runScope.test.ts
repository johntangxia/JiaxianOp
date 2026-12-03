import { describe, expect, it } from 'vitest';
import { batchForRequest, inheritRun, simulationExportUrl, switchBoard, normalizedSimulationId } from './runScope';

const run = '12345678-1234-4001-b123-123456789abc';

describe('simulation read scopes', () => {
  it('scopes dashboard reads and CSV links, leaving identity and writes outside the scope', () => {
    const page = { pathname: '/visit-flow', search: '?runId=' + run };
    expect(batchForRequest('/api/community/operations/visit-flow',page)).toBe(run);
    expect(batchForRequest('/api/community/me',page)).toBeUndefined();
    expect(batchForRequest('/api/community/operations/simulations/runs',page)).toBeUndefined();
    expect(batchForRequest('/api/management/summary',page)).toBeUndefined();
    expect(simulationExportUrl('/api/creators/ranking/export?from=2026-11-20',page)).toBe(
      '/api/creators/ranking/export?from=2026-11-20&simulationRun=' + run);
  });

  it('preserves the batch on supported routes and discards old detail IDs on switching', () => {
    expect(inheritRun('/creators',{ tab: 'ranking' },run)).toEqual({ tab: 'ranking',runId: run });
    expect(inheritRun('/growth',{},run)).toBeUndefined();
    expect(inheritRun('/channels',{ runId: '' },run)).toBeUndefined();
    expect(switchBoard('/accounts/41')).toBe('/channels');
    expect(normalizedSimulationId(run.toUpperCase())).toBe(run);
  });
});
