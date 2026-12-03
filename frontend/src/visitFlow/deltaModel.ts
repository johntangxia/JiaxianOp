import type { Visit } from './flow';

export type FlowPath = { key: string; path: readonly string[]; count: number };
export type FlowRanking = {
  total: number;
  top: FlowPath[];
  other: FlowPath[];
  topCount: number;
  otherCount: number;
};
export type FlowNode = { key: string; id: string; step: number; count: number };
export type FlowLink = {
  key: string;
  pathKey: string;
  from: string;
  to: string;
  count: number;
};
export type FlowGraph = {
  paths: FlowPath[];
  nodes: FlowNode[];
  links: FlowLink[];
  startStep: number;
};

const TOP_PATHS = 5;

export function rankFlowPaths(
  visits: readonly Visit[],
  prefix: readonly string[],
  steps = 3,
): FlowRanking {
  const ranked = new Map<string, FlowPath>();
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
  const top = paths.slice(0, TOP_PATHS);
  const topCount = top.reduce((sum, row) => sum + row.count, 0);
  return { total, top, other: paths.slice(TOP_PATHS), topCount, otherCount: total - topCount };
}

export function buildFlowGraph(
  ranking: FlowRanking,
  prefix: readonly string[],
  extraKey?: string,
): FlowGraph {
  const startStep = Math.max(0, prefix.length - 1);
  const extra = ranking.other.find(path => path.key === extraKey);
  const paths = extra ? [...ranking.top, extra] : ranking.top;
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
