import type { FlowGraph, FlowLink, FlowNode, FlowPath } from './deltaModel';

type Bounds = { width: number; height: number };
type LayoutNode = FlowNode & { x: number; y: number; width: number; height: number; laneCount: number };
type LayoutLink = FlowLink & {
  width: number;
  fromX: number;
  fromY: number;
  toY: number;
  center: string;
  curve: string;
};
type LayoutPipe = {
  key: string;
  width: number;
  center: string;
  links: LayoutLink[];
  start: { x: number; y: number };
  end: { x: number; y: number };
};
type FlowLayout = Bounds & {
  stages: { step: number; x: number }[];
  nodes: LayoutNode[];
  links: LayoutLink[];
  pipes: LayoutPipe[];
};

const GUTTER = 115;

function nodeHeight(node: FlowNode, paths: readonly FlowPath[], scale: number, gap: number) {
  return node.count * scale + (paths.length + 1) * gap;
}

export function layoutFlowGraph(graph: FlowGraph, bounds: Bounds, detail = false): FlowLayout {
  if (!graph.nodes.length) return { ...bounds, stages: [], nodes: [], links: [], pipes: [] };

  const lastStep = Math.max(...graph.nodes.map(node => node.step));
  const stageCount = lastStep - graph.startStep + 1;
  const width = Math.max(bounds.width, GUTTER * 2 + (stageCount - 1) * 146);
  const stages = Array.from({ length: stageCount }, (_, index) => ({
    step: graph.startStep + index,
    x: stageCount === 1 ? width / 2 : GUTTER + index * (width - 2 * GUTTER) / (stageCount - 1),
  }));
  const compact = !detail && bounds.width <= 900;
  // Reserve the heading row and the space occupied by the highest middle-node label.
  const top = detail ? 97 : 53;
  const bottom = compact ? 19 : 29;
  const laneGap = detail ? 15 : compact ? 1.7 : 2.25;
  const nodeGap = detail ? 32 : compact ? 18 : 25;
  const total = graph.paths.reduce((sum, path) => sum + path.count, 0);
  const scale = (detail ? 121 : compact ? 161 : 210) / total;
  let previousOrder = new Map(graph.paths.map(path => [path.key, path.rank]));

  const layers = stages.map(stage => {
    const groups = graph.nodes.filter(node => node.step === stage.step).map(node => {
      const paths = graph.paths.filter(path => path.path[stage.step] === node.id)
        .sort((a, b) => detail ? a.rank - b.rank : previousOrder.get(a.key)! - previousOrder.get(b.key)!);
      const order = paths.reduce((sum, path) => sum + previousOrder.get(path.key)! * path.count, 0) / node.count;
      return { node, paths, order, height: nodeHeight(node, paths, scale, laneGap) };
    });

    groups.sort((a, b) => stage.step === graph.startStep
      ? b.node.count - a.node.count
      : Number(a.node.id === 'end') - Number(b.node.id === 'end') || a.order - b.order);
    // Keep the order inherited from the preceding step inside each shared node.
    previousOrder = new Map(groups.flatMap(group => group.paths).map((path, index) => [path.key, index]));
    const span = groups.reduce((sum, group) => sum + group.height, 0) + (groups.length - 1) * nodeGap;
    return { groups, span };
  });

  const height = Math.max(bounds.height, Math.ceil(top + bottom + Math.max(...layers.map(layer => layer.span))));
  const nodes = new Map<string, LayoutNode>();
  const centers = new Map<string, Map<string, number>>();
  for (const [index, stage] of stages.entries()) {
    const { groups, span } = layers[index];
    const edge = index === 0 || index === stages.length - 1;
    const nodeWidth = edge ? (detail ? 32 : 16) : (detail ? 72 : 34);
    let y = top + (detail ? 0 : (height - top - bottom - span) * 0.43);
    for (const group of groups) {
      nodes.set(group.node.key, {
        ...group.node, x: stage.x - nodeWidth / 2, y,
        width: nodeWidth, height: group.height, laneCount: group.paths.length,
      });

      let cursor = y + laneGap;
      const slots = new Map<string, number>();
      for (const path of group.paths) {
        const thickness = path.count * scale;
        slots.set(path.key, cursor + thickness / 2);
        cursor += thickness + laneGap;
      }
      centers.set(group.node.key, slots);
      y += group.height + nodeGap;
    }
  }

  const linksByPath = new Map<string, LayoutLink[]>();
  const links = graph.links.map(link => {
    const from = nodes.get(link.from)!;
    const to = nodes.get(link.to)!;
    const fromY = centers.get(link.from)!.get(link.pathKey)!;
    const toY = centers.get(link.to)!.get(link.pathKey)!;
    const fromX = from.x + from.width;
    const mid = (fromX + to.x) / 2;
    const curve = `C ${mid} ${fromY}, ${mid} ${toY}, ${to.x} ${toY}`;
    const segment = {
      ...link, width: link.count * scale, fromX, fromY, toY, curve,
      center: `M ${fromX} ${fromY} ${curve}`,
    };
    const sequence = linksByPath.get(link.pathKey) ?? [];
    sequence.push(segment);
    linksByPath.set(link.pathKey, sequence);
    return segment;
  });

  const pipes = graph.paths.map(path => {
    const first = `${graph.startStep}:${path.path[graph.startStep]}`;
    const startNode = nodes.get(first)!;
    const start = { x: startNode.x, y: centers.get(first)!.get(path.key)! };
    const center = [`M ${start.x} ${start.y} H ${startNode.x + startNode.width}`];
    const segments = linksByPath.get(path.key) ?? [];
    let end = { x: startNode.x + startNode.width, y: start.y };
    for (const segment of segments) {
      const to = nodes.get(segment.to)!;
      end = { x: to.x + to.width, y: segment.toY };
      center.push(segment.curve, `H ${end.x}`);
    }
    return { key: path.key, width: path.count * scale, center: center.join(' '), links: segments, start, end };
  });

  return { width, height, stages, nodes: [...nodes.values()], links, pipes };
}
