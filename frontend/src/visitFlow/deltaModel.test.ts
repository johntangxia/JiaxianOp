import { describe, expect, it } from 'vitest';
import { demoVisits } from './flow';
import { buildFlowGraph, flowPathCode, rankFlowPaths, selectDetailPaths } from './deltaModel';

describe('汇流地图的路径统计', () => {
  it('首页显示全部分组后的路径，按次数排序，且总量可对账', () => {
    const ranking = rankFlowPaths(demoVisits, []);
    expect(ranking.total).toBe(1000);
    expect(ranking.paths).toHaveLength(90);
    expect(ranking.paths.slice(0, 5).map(row => row.count)).toEqual([117, 74, 61, 40, 33]);
    expect(ranking.paths[0].path).toEqual(['welink', 'content', 'browse', 'channel']);
    expect(ranking.paths.reduce((sum, row) => sum + row.count, 0)).toBe(ranking.total);
    expect(flowPathCode(ranking.paths[0])).toBe('P01');
    expect(flowPathCode(ranking.paths[89])).toBe('P90');
  });

  it('合并相同前缀，稳定处理平手，忽略零次并保留提前结束', () => {
    const input = [
      { path: ['b', 'x', 'end'], count: 4 },
      { path: ['a', 'x', 'x', 'y', 'u'], count: 1 },
      { path: ['a', 'x', 'x', 'y', 'v'], count: 3 },
      { path: ['c', 'x'], count: 0 },
    ];
    const ranking = rankFlowPaths(input, []);
    expect(ranking.paths.map(row => [row.path, row.count])).toEqual([
      [['a', 'x', 'x', 'y'], 4],
      [['b', 'x', 'end'], 4],
    ]);
    expect(rankFlowPaths(input, ['missing']).total).toBe(0);
    const graph = buildFlowGraph(ranking.paths, []);
    expect(graph.nodes.filter(node => node.id === 'x').map(node => [node.step, node.count]))
      .toEqual([[1, 8], [2, 4]]);
    expect(graph.links.filter(link => link.pathKey === ranking.paths[1].key)).toHaveLength(2);
  });

  it('节点汇总仅计入图中路径，交汇后仍保留独立路线', () => {
    const ranking = rankFlowPaths(demoVisits, []);
    const graph = buildFlowGraph(ranking.paths, []);
    const countAt = (step: number, id: string) => graph.nodes.find(node => node.step === step && node.id === id)?.count;
    expect(graph.nodes.filter(node => node.step === 0)).toHaveLength(9);
    expect(countAt(0, 'welink')).toBe(337);
    expect(countAt(0, 'w3')).toBe(215);
    expect(countAt(3, 'channel')).toBe(329);
    expect(graph.paths.every(row => graph.links.some(link => link.pathKey === row.key))).toBe(true);
    const w3 = graph.links.filter(link => link.pathKey === ranking.paths[1].key);
    expect(w3.map(link => link.count)).toEqual([74, 74, 74]);
    expect(w3[0].from).toBe('0:w3');
    expect(w3[2].to).toBe('3:channel');
    const earlyExit = graph.links.filter(link => link.pathKey === ranking.paths[3].key);
    expect(earlyExit.map(link => link.to)).toEqual(['1:content', '2:end']);
  });

  it('节点细节保留路径编号和次数，选择共享同一节点的路线', () => {
    const ranking = rankFlowPaths(demoVisits, []);
    const selected = ranking.paths[1];
    const detail = selectDetailPaths(ranking.paths, selected, 0);
    expect(detail.map(flowPathCode)).toEqual(['P01', 'P02', 'P04', 'P05']);
    const graph = buildFlowGraph(detail, []);
    expect(graph.nodes.find(node => node.key === '1:content')?.count).toBe(264);
    expect(ranking.paths).toHaveLength(90);
    expect(ranking.total).toBe(1000);
  });

  it('没有共享节点时仍能查看所选路径', () => {
    const { paths } = rankFlowPaths([{ path: ['a', 'x'], count: 2 }, { path: ['b', 'y'], count: 1 }], []);
    expect(selectDetailPaths(paths, paths[1], 0)).toEqual([paths[1]]);
  });

  it('下钻只统计匹配的完整前缀，并保持实际绝对步号', () => {
    const prefix = ['welink', 'content', 'browse', 'channel'];
    const ranking = rankFlowPaths(demoVisits, prefix);
    expect(ranking.total).toBe(117);
    expect(ranking.paths.map(row => row.count)).toEqual([84, 33]);
    expect(ranking.paths[0].path.slice(prefix.length)).toEqual(['recommended', 'content', 'like']);
    const graph = buildFlowGraph(ranking.paths, prefix);
    expect(graph.nodes[0]).toMatchObject({ id: 'channel', step: 3, count: 117 });
    expect(graph.links.some(link => link.to === '6:end')).toBe(true);
  });
});
