import type { FlowGraph, FlowLink, FlowNode } from './deltaModel';

type Bounds = { width: number; height: number };
export type LayoutNode = FlowNode & { x: number; y: number; width: number; height: number };
export type LayoutLink = FlowLink & {
  width: number;
  fromY: number;
  toY: number;
  center: string;
  outline: string;
};
type FlowLayout = Bounds & {
  stages: { step: number; x: number }[];
  nodes: LayoutNode[];
  links: LayoutLink[];
};

const TOP = 58;
const BOTTOM = 33;
const NODE_WIDTH = 7;
const NODE_GAP = 32;
const GUTTER = 92;

export function layoutFlowGraph(graph: FlowGraph, bounds: Bounds): FlowLayout {
  if (!graph.nodes.length) return { ...bounds, stages: [], nodes: [], links: [] };

  const byStep = new Map<number, FlowNode[]>();
  for (const node of graph.nodes) {
    const layer = byStep.get(node.step) ?? [];
    layer.push(node);
    byStep.set(node.step, layer);
  }

  const lastStep = Math.max(...byStep.keys());
  const stageCount = lastStep - graph.startStep + 1;
  const width = Math.max(bounds.width, GUTTER * 2 + (stageCount - 1) * 150);
  const largestLayer = Math.max(...[...byStep.values()].map(layer => layer.length));
  const height = Math.max(bounds.height, TOP + BOTTOM + (largestLayer - 1) * NODE_GAP + 124);
  const space = height - TOP - BOTTOM;
  const scale = Math.min(...[...byStep.values()].map(layer => {
    const layerCount = layer.reduce((sum, node) => sum + node.count, 0);
    return (space - (layer.length - 1) * NODE_GAP) / layerCount;
  }));

  const stages = Array.from({ length: stageCount }, (_, index) => ({
    step: graph.startStep + index,
    x: stageCount === 1 ? width / 2 : GUTTER + index * (width - 2 * GUTTER) / (stageCount - 1),
  }));
  const nodes = new Map<string, LayoutNode>();
  for (const stage of stages) {
    const layer = byStep.get(stage.step) ?? [];
    layer.sort((a, b) => Number(a.id === 'end') - Number(b.id === 'end') || b.count - a.count);
    const layerHeight = layer.reduce((sum, node) => sum + node.count * scale, 0) + (layer.length - 1) * NODE_GAP;
    let y = TOP + (space - layerHeight) / 2;
    for (const node of layer) {
      const nodeHeight = node.count * scale;
      nodes.set(node.key, { ...node, x: stage.x - NODE_WIDTH / 2, y, width: NODE_WIDTH, height: nodeHeight });
      y += nodeHeight + NODE_GAP;
    }
  }

  const slotCenters = new Map<string, Map<string, number>>();
  const nextY = new Map([...nodes].map(([key, node]) => [key, node.y]));
  for (const row of graph.paths) {
    for (let step = graph.startStep; step < row.path.length; step++) {
      const key = `${step}:${row.path[step]}`;
      const y = nextY.get(key);
      if (y === undefined) continue;
      const slot = slotCenters.get(key) ?? new Map<string, number>();
      slot.set(row.key, y + row.count * scale / 2);
      slotCenters.set(key, slot);
      nextY.set(key, y + row.count * scale);
    }
  }

  const links = graph.links.map(link => {
    const fromNode = nodes.get(link.from)!;
    const toNode = nodes.get(link.to)!;
    const fromY = slotCenters.get(link.from)!.get(link.pathKey)!;
    const toY = slotCenters.get(link.to)!.get(link.pathKey)!;
    const x1 = fromNode.x + fromNode.width;
    const x2 = toNode.x;
    const mid = (x1 + x2) / 2;
    const half = link.count * scale / 2;
    return {
      ...link,
      width: half * 2,
      fromY,
      toY,
      center: `M ${x1} ${fromY} C ${mid} ${fromY}, ${mid} ${toY}, ${x2} ${toY}`,
      outline: [
        `M ${x1} ${fromY - half}`,
        `C ${mid} ${fromY - half}, ${mid} ${toY - half}, ${x2} ${toY - half}`,
        `L ${x2} ${toY + half}`,
        `C ${mid} ${toY + half}, ${mid} ${fromY + half}, ${x1} ${fromY + half} Z`,
      ].join(' '),
    };
  });

  return { width, height, stages, nodes: [...nodes.values()], links };
}
