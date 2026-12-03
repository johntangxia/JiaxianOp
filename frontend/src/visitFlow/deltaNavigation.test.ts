import { describe, expect, it } from 'vitest';
import { demoVisits } from './flow';
import { rankFlowPaths } from './deltaModel';
import { backFlowScope, canDrillFlowPath, enterFlowScope, initialFlowNavigation } from './deltaNavigation';

describe('汇流地图下钻', () => {
  const first = rankFlowPaths(demoVisits, []).top[0];

  it('按原路径下钻，逐级返回恢复选择和其他路径展开状态', () => {
    const root = { ...initialFlowNavigation(), selectedKey: first.key, otherOpen: true, otherLimit: 16 };
    const child = enterFlowScope(root, first);
    expect(child.prefix).toEqual(first.path);
    expect(child.selectedKey).toBeUndefined();
    expect(child.otherOpen).toBe(false);
    const ranking = rankFlowPaths(demoVisits, child.prefix);
    expect(ranking.total).toBe(117);
    expect(ranking.top.map(row => row.count)).toEqual([84, 33]);
    const deep = enterFlowScope(child, ranking.top[0]);
    expect(deep.prefix).toHaveLength(7);
    expect(backFlowScope(deep)).toEqual(child);
    expect(backFlowScope(backFlowScope(deep))).toEqual(root);
  });

  it('结束和无后续记录都不可下钻', () => {
    const terminal = rankFlowPaths(demoVisits, []).top[3];
    const root = initialFlowNavigation();
    expect(canDrillFlowPath(demoVisits, terminal)).toBe(false);
    expect(enterFlowScope(root, terminal)).toBe(root);
    expect(backFlowScope(root)).toBe(root);
    expect(canDrillFlowPath([{ path: ['a', 'b'], count: 1 }], {
      key: 'a/b', path: ['a', 'b'], count: 1,
    })).toBe(false);
  });

  it('使用新范围时拒绝旧范围的路径', () => {
    const child = enterFlowScope(initialFlowNavigation(), first);
    const otherEntry = rankFlowPaths(demoVisits, []).top[1];
    expect(enterFlowScope(child, otherEntry)).toBe(child);
    expect(enterFlowScope(child, first)).toBe(child);
  });
});
