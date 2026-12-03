import { shallowRef } from 'vue';
import type { SimulationRun } from '../api/simulation';

const idPattern = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const boardPattern = /^\/(?:$|visit-flow$|channels(?:\/\d+)?$|creators$|readers$|leaderboard$|(?:contents|accounts|bloggers)\/\d+$)/;
const apiPattern = /^\/api\/(?:meta\/pv-range|dimensions\/(?:channels|accounts|employees)|analytics\/pv\/(?:trend|top)|channels\/(?:cockpit|\d+\/detail)|drill\/(?:channels\/\d+\/accounts|(?:accounts|bloggers|contents)\/\d+)|creators\/(?:overview|ranking(?:\/export)?|ladder|concentration)|readers\/(?:range|activity|retention|funnel|segments|lurkers(?:\/export)?)|leaderboard\/(?:month|year)(?:\/periods)?|community\/operations\/visit-flow(?:\/destinations)?)$/;
const exportPattern = /^\/api\/(?:creators\/ranking|readers\/lurkers)\/export$/;
type PageUrl = { pathname: string; search: string };
const browserPage = () => typeof window === 'undefined' ? undefined : window.location;
export const activeSimulation = shallowRef<SimulationRun>();

export function supportsSimulationPage(path: string) { return boardPattern.test(path); }

export function validSimulationId(value: unknown): value is string {
  return typeof value === 'string' && idPattern.test(value);
}

export function normalizedSimulationId(value: unknown) {
  return validSimulationId(value) ? value.toLowerCase() : undefined;
}

export function simulationRunQuery() {
  const run = activeSimulation.value;
  return run ? { runId: run.runId } : {};
}

export function batchForRequest(path: string, page: PageUrl | undefined = browserPage()) {
  if (!page || !supportsSimulationPage(page.pathname) || !apiPattern.test(path)) return undefined;
  const id = new URLSearchParams(page.search).get('runId');
  return normalizedSimulationId(id);
}

export function simulationExportUrl(url: string, page: PageUrl | undefined = browserPage()) {
  const index = url.indexOf('?');
  const path = index < 0 ? url : url.slice(0,index);
  if (!exportPattern.test(path)) return url;
  const id = batchForRequest(path,page);
  if (!id) return url;
  const params = new URLSearchParams(index < 0 ? '' : url.slice(index + 1));
  params.set('simulationRun',id);
  return path + '?' + params;
}

export function inheritRun<T extends Record<string, unknown>>(path: string, query: T, previous: unknown) {
  if (!Object.prototype.hasOwnProperty.call(query,'runId') && validSimulationId(previous) && supportsSimulationPage(path)) {
    return { ...query, runId: previous.toLowerCase() };
  }
}

export function switchBoard(path: string) {
  return /\/(?:channels|accounts|bloggers|contents)\/\d+$/.test(path) ? '/channels' : path;
}

export function simulationDates() {
  const run = activeSimulation.value;
  return run ? { from: run.config.from, to: run.config.to } : undefined;
}
