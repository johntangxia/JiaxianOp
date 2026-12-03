import { describe, expect, it } from 'vitest';
import { canOpenSimulationSettings, createRunSubmission, percentBps, validWeightTotal, visibleSimulationRuns } from './settingsModel';

describe('simulation settings', () => {
  it('limits the entry to the community Demo and limits readers to successful results', () => {
    expect(canOpenSimulationSettings({ available: true, demo: true })).toBe(true);
    expect(canOpenSimulationSettings({ available: true, demo: false })).toBe(false);
    expect(canOpenSimulationSettings({ available: false, demo: true })).toBe(false);
    const runs = [{ status: 'QUEUED' }, { status: 'SUCCEEDED' }, { status: 'FAILED' }] as const;
    expect(visibleSimulationRuns(runs, false)).toEqual([runs[1]]);
    expect(visibleSimulationRuns(runs, true)).toEqual(runs);
  });

  it('uses exact basis points and preserves the retry key for the same submitted configuration', () => {
    expect(percentBps('33.7')).toBe(3370);
    expect(percentBps('3.4')).toBe(340);
    expect(percentBps('')).toBeNaN();
    expect(validWeightTotal({ a: 3370, b: 6630 })).toBe(true);
    expect(validWeightTotal({ a: 3370, b: 6631 })).toBe(false);
    let n = 0;
    const prepare = createRunSubmission(() => String(++n));
    expect(prepare({ count: 1 })).toBe('1');
    expect(prepare({ count: 1 })).toBe('1');
    expect(prepare({ count: 2 })).toBe('2');
  });
});
