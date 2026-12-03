import { describe, expect, it } from 'vitest';
import { demoVisits } from './flow';
import { buildFlowGraph, rankFlowPaths } from './deltaModel';
import { layoutFlowGraph } from './deltaLayout';

describe('汇流地图的比例带宽及槽位', () => {
  const ranking = rankFlowPaths(demoVisits, []);
  const graph = buildFlowGraph(ranking, []);
  const layout = () => layoutFlowGraph(graph, { width: 900, height: 350 });

  it('每条流带在所有转接段保持统一比例', () => {
    const ribbons = layout().links;
    const first = ribbons.filter(link => link.pathKey === ranking.top[0].key);
    const second = ribbons.filter(link => link.pathKey === ranking.top[1].key);
    expect(first).toHaveLength(3);
    expect(first.every(link => link.width === first[0].width)).toBe(true);
    expect(first[0].width / second[0].width).toBeCloseTo(117 / 74);
  });

  it('合流的路径独立占位，下一段从同一槽位离开', () => {
    const ribbons = layout().links;
    const first = ribbons.filter(link => link.pathKey === ranking.top[0].key);
    const second = ribbons.filter(link => link.pathKey === ranking.top[1].key);
    expect(first[0].toY).toBe(first[1].fromY);
    expect(second[0].toY).toBe(second[1].fromY);
    expect(first[0].toY + first[0].width / 2).toBeLessThanOrEqual(second[0].toY - second[0].width / 2 + 1e-8);
    expect(first[0].outline).toMatch(/ Z$/);
  });

  it('提前结束的路径只画到实际结束列', () => {
    const result = layout();
    const end = result.nodes.find(node => node.id === 'end')!;
    expect(end.step).toBe(2);
    expect(end.y + end.height).toBeLessThan(result.height);
    expect(result.links.filter(link => link.pathKey === ranking.top[3].key)).toHaveLength(2);
  });

  it('无访问时绘图结果为空', () => {
    const result = layoutFlowGraph(buildFlowGraph(rankFlowPaths([], []), []), { width: 700, height: 340 });
    expect(result.nodes).toEqual([]);
    expect(result.links).toEqual([]);
    expect(result.stages).toEqual([]);
  });
});
