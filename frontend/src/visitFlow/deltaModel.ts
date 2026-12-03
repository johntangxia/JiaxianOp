import type { Visit } from './flow';

type PathCount = { key: string; path: readonly string[]; count: number };
export type FlowPath = PathCount & { rank: number };
export type FlowRanking = { total: number; paths: FlowPath[] };
export type FlowNode = { key: string; id: string; step: number; count: number };
export type FlowLink = {
  key: string;
  pathKey: string;
  from: string;
  to: string;
  count: number;
};
export type FlowGraph = {
  paths: readonly FlowPath[];
  nodes: FlowNode[];
  links: FlowLink[];
  startStep: number;
};

export function flowPathCode(path: FlowPath): string {
  return `P${String(path.rank).padStart(2, '0')}`;
}

export function rankFlowPaths(
  visits: readonly Visit[],
  prefix: readonly string[],
  steps = 3,
): FlowRanking {
  const ranked = new Map<string, PathCount>();
  const length = Math.max(1, prefix.length) + steps;
  let total = 0;
  for (const visit of visits) {
    if (visit.count <= 0 || !visit.path.length) continue;
    const terminal = visit.path.indexOf('end');
    const pathLength = terminal === -1 ? visit.path.length : terminal + 1;
    if (prefix.length > pathLength || !prefix.every((id, i) => id === visit.path[i])) continue;

    const path = visit.path.slice(0, Math.min(length, pathLength));
    const key = JSON.stringify(path);
    const current = ranked.get(key);
    if (current) current.count += visit.count;
    else ranked.set(key, { key, path, count: visit.count });
    total += visit.count;
  }

  const paths = [...ranked.values()].sort((a, b) => {
    return b.count - a.count || (a.key < b.key ? -1 : Number(a.key > b.key));
  });
  return { total, paths: paths.map((path, index) => ({ ...path, rank: index + 1 })) };
}

export function selectDetailPaths(
  paths: readonly FlowPath[],
  selected: FlowPath,
  startStep: number,
): FlowPath[] {
  // Compare routes that actually pass through the same node in the current step.
  for (let step = startStep + 1; step < selected.path.length; step++) {
    const id = selected.path[step];
    const peers = paths.filter(path => path !== selected && path.path[step] === id);
    if (!peers.length) continue;

    const anchor = peers.find(path => path.path[0] !== selected.path[0]) ?? peers[0];
    const siblings = peers.filter(path => path !== anchor && path.path[0] === anchor.path[0]);
    const remaining = peers.filter(path => path.path[0] !== anchor.path[0]);
    return [selected, anchor, ...[...siblings, ...remaining].slice(0, 2)].sort((a, b) => a.rank - b.rank);
  }
  return [selected];
}

export function buildFlowGraph(
  paths: readonly FlowPath[],
  prefix: readonly string[],
): FlowGraph {
  const startStep = Math.max(0, prefix.length - 1);
  const nodes = new Map<string, FlowNode>();
  const links: FlowLink[] = [];

  for (const row of paths) {
    let previous: string | undefined;
    for (let step = startStep; step < row.path.length; step++) {
      const id = row.path[step];
      const key = `${step}:${id}`;
      const node = nodes.get(key);
      if (node) node.count += row.count;
      else nodes.set(key, { key, id, step, count: row.count });

      if (previous) {
        links.push({ key: `${row.key}:${step}`, pathKey: row.key, from: previous, to: key, count: row.count });
      }
      previous = key;
      if (id === 'end') break;
    }
  }

  return { paths, nodes: [...nodes.values()], links, startStep };
}
