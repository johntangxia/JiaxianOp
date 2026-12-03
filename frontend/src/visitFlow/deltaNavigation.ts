import type { FlowPath } from './deltaModel';
import type { Visit } from './flow';

type FlowScope = {
  prefix: readonly string[];
  selectedKey?: string;
  otherOpen: boolean;
  otherLimit: number;
};

export type FlowNavigation = FlowScope & { history: readonly FlowScope[] };
export const OTHER_PAGE_SIZE = 8;

function freshScope(prefix: readonly string[]): FlowScope {
  return { prefix, otherOpen: false, otherLimit: OTHER_PAGE_SIZE };
}

export function initialFlowNavigation(): FlowNavigation {
  return { ...freshScope([]), history: [] };
}

export function canDrillFlowPath(visits: readonly Visit[], path: FlowPath): boolean {
  if (!path.path.length || path.path.includes('end')) return false;
  return visits.some(visit => visit.count > 0 && visit.path.length > path.path.length
    && path.path.every((id, i) => id === visit.path[i]));
}

export function enterFlowScope(state: FlowNavigation, path: FlowPath): FlowNavigation {
  if (path.path.includes('end') || path.path.length <= state.prefix.length
    || !state.prefix.every((id, i) => id === path.path[i])) return state;

  const { history, ...current } = state;
  return { ...freshScope(path.path), history: [...history, current] };
}

export function backFlowScope(state: FlowNavigation): FlowNavigation {
  const parent = state.history[state.history.length - 1];
  return parent ? { ...parent, history: state.history.slice(0, -1) } : state;
}
