import { describe, expect, it } from 'vitest';
import { demoVisits } from './flow';
import { buildFlowGraph, rankFlowPaths } from './deltaModel';
import { layoutFlowGraph } from './deltaLayout';

describe('汇流地图的比例带宽及槽位', () => {
  const ranking = rankFlowPaths(demoVisits, []);
  const graph = buildFlowGraph(ranking.paths, []);
  const layout = () => layoutFlowGraph(graph, { width: 900, height: 350 });

  it('每条流带在所有转接段保持统一比例', () => {
    const ribbons = layout().links;
    const first = ribbons.filter(link => link.pathKey === ranking.paths[0].key);
    const second = ribbons.filter(link => link.pathKey === ranking.paths[1].key);
    expect(first).toHaveLength(3);
    expect(first.every(link => link.width === first[0].width)).toBe(true);
    expect(first[0].width / second[0].width).toBeCloseTo(117 / 74);
  });

  it('合流的路径独立占位，下一段从同一槽位离开', () => {
    const ribbons = layout().links;
    const first = ribbons.filter(link => link.pathKey === ranking.paths[0].key);
    const second = ribbons.filter(link => link.pathKey === ranking.paths[1].key);
    expect(first[0].toY).toBe(first[1].fromY);
    expect(second[0].toY).toBe(second[1].fromY);
    expect(first[0].toY + first[0].width / 2).toBeLessThan(second[0].toY - second[0].width / 2);
    const firstRoute = layout().pipes.find(pipe => pipe.key === ranking.paths[0].key)!;
    expect(firstRoute.center).toContain(` H ${first[1].fromX} C`);
    const node = layout().nodes.find(node => node.key === '1:content')!;
    expect(node.laneCount).toBeGreaterThan(4);
    expect(layout().pipes).toHaveLength(90);
  });

  it('提前结束的路径只画到实际结束列', () => {
    const result = layout();
    const end = result.nodes.find(node => node.id === 'end')!;
    expect(end.step).toBe(2);
    expect(end.y + end.height).toBeLessThan(result.height);
    expect(result.links.filter(link => link.pathKey === ranking.paths[3].key)).toHaveLength(2);
  });

  it('中等宽度完整显示四列，并为全部路径保留分道空间', () => {
    const result = layoutFlowGraph(graph, { width: 777, height: 330 });
    expect(result.width).toBe(777);
    expect(result.height).toBeLessThanOrEqual(550);
    expect(result.stages.map(stage => stage.step)).toEqual([0, 1, 2, 3]);
    expect(result.pipes).toHaveLength(90);
    const content = result.links.filter(link => link.to === '1:content').sort((a, b) => a.toY - b.toY);
    expect(content.every((link, i) => i === 0 ||
      link.toY - link.width / 2 > content[i - 1].toY + content[i - 1].width / 2)).toBe(true);
  });

  it('紧凑布局为下钻后的阶段标题和最高节点名称留出间距', () => {
    const visits = Array.from({ length: 8 }, (_, id) => ({
      path: ['welink', 'content', 'browse', 'comment', 'target' + id, 'end'],
      count: 10,
    }));
    const prefix = ['welink', 'content', 'browse', 'comment'];
    const partial = buildFlowGraph(rankFlowPaths(visits, prefix).paths, prefix);
    const result = layoutFlowGraph(partial, { width: 783, height: 330 });
    expect(Math.min(...result.nodes.filter(node => node.step === 4).map(node => node.y))).toBeGreaterThanOrEqual(52);
  });

  it('无访问时绘图结果为空', () => {
    const result = layoutFlowGraph(buildFlowGraph([], []), { width: 700, height: 340 });
    expect(result.nodes).toEqual([]);
    expect(result.links).toEqual([]);
    expect(result.stages).toEqual([]);
  });
});
