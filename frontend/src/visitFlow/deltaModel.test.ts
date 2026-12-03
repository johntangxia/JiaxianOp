import { describe, expect, it } from 'vitest';
import { demoVisits } from './flow';
import { buildFlowGraph, rankFlowPaths } from './deltaModel';

describe('汇流地图的路径统计', () => {
  it('按前缀整体排序，显示前五条并对账其他路径', () => {
    const ranking = rankFlowPaths(demoVisits, []);
    expect(ranking.total).toBe(1000);
    expect(ranking.top.map(row => row.count)).toEqual([117, 74, 61, 40, 33]);
    expect(ranking.top[0].path).toEqual(['welink', 'content', 'browse', 'channel']);
    expect(ranking.topCount).toBe(325);
    expect(ranking.other).toHaveLength(85);
    expect(ranking.otherCount).toBe(675);
  });

  it('合并相同前缀，稳定处理平手，忽略零次并保留提前结束', () => {
    const input = [
      { path: ['b', 'x', 'end'], count: 4 },
      { path: ['a', 'x', 'x', 'y', 'u'], count: 1 },
      { path: ['a', 'x', 'x', 'y', 'v'], count: 3 },
      { path: ['c', 'x'], count: 0 },
    ];
    const ranking = rankFlowPaths(input, []);
    expect(ranking.top.map(row => [row.path, row.count])).toEqual([
      [['a', 'x', 'x', 'y'], 4],
      [['b', 'x', 'end'], 4],
    ]);
    expect(rankFlowPaths(input, ['missing']).total).toBe(0);
    const graph = buildFlowGraph(ranking, []);
    expect(graph.nodes.filter(node => node.id === 'x').map(node => [node.step, node.count]))
      .toEqual([[1, 8], [2, 4]]);
    expect(graph.links.filter(link => link.pathKey === ranking.top[1].key)).toHaveLength(2);
  });

  it('节点汇总仅计入图中路径，交汇后仍保留独立路线', () => {
    const ranking = rankFlowPaths(demoVisits, []);
    const graph = buildFlowGraph(ranking, []);
    const countAt = (step: number, id: string) => graph.nodes.find(node => node.step === step && node.id === id)?.count;
    expect(countAt(1, 'content')).toBe(325);
    expect(countAt(2, 'browse')).toBe(285);
    expect(countAt(3, 'channel')).toBe(252);
    const w3 = graph.links.filter(link => link.pathKey === ranking.top[1].key);
    expect(w3.map(link => link.count)).toEqual([74, 74, 74]);
    expect(w3[0].from).toBe('0:w3');
    expect(w3[2].to).toBe('3:channel');
    const earlyExit = graph.links.filter(link => link.pathKey === ranking.top[3].key);
    expect(earlyExit.map(link => link.to)).toEqual(['1:content', '2:end']);
  });

  it('选中长尾路径后临时加画，保留原榜单和分母', () => {
    const ranking = rankFlowPaths(demoVisits, []);
    const extra = ranking.other[0];
    const extended = buildFlowGraph(ranking, [], extra.key);
    expect(extended.paths).toHaveLength(6);
    expect(extended.paths[extended.paths.length - 1]).toEqual(extra);
    expect(extended.links.some(link => link.pathKey === extra.key)).toBe(true);
    expect(ranking.topCount).toBe(325);
    expect(ranking.total).toBe(1000);
    expect(buildFlowGraph(ranking, [], ranking.top[0].key).paths).toHaveLength(5);
  });

  it('下钻只统计匹配的完整前缀，并保持实际绝对步号', () => {
    const prefix = ['welink', 'content', 'browse', 'channel'];
    const ranking = rankFlowPaths(demoVisits, prefix);
    expect(ranking.total).toBe(117);
    expect(ranking.top.map(row => row.count)).toEqual([84, 33]);
    expect(ranking.top[0].path.slice(prefix.length)).toEqual(['recommended', 'content', 'like']);
    const graph = buildFlowGraph(ranking, prefix);
    expect(graph.nodes[0]).toMatchObject({ id: 'channel', step: 3, count: 117 });
    expect(graph.links.some(link => link.to === '6:end')).toBe(true);
  });
});
