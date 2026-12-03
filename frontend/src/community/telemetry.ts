import { communitySend } from '../api/community';
import { ApiError } from '../api/http';
import { viewer } from './state';

type Action = {
  type: 'EXPOSURE' | 'VIEW' | 'DWELL' | 'SEARCH' | 'NAVIGATION';
  contentId?: number;
  channelKey?: string;
  impressionId?: string;
  step?: string;
  viewId?: string;
  seconds?: number;
  completed?: boolean;
  keyword?: string;
  searchId?: string;
};

const storageKey = 'jiaxian.community.visit';
let current: { member: number; id: string } | undefined;
let queue: Promise<void> = Promise.resolve();
let firstEntry = true;

function previouslySeen(member: number): string | undefined {
  if (current) return current.member === member ? current.id : undefined;
  try {
    const row = JSON.parse(sessionStorage.getItem(storageKey) ?? 'null');
    return row?.member === member && typeof row.id === 'string' ? row.id : undefined;
  } catch {
    return undefined;
  }
}

async function withRetry<T>(send: () => Promise<T>): Promise<T> {
  try {
    return await send();
  } catch (error) {
    if (error instanceof ApiError && error.status < 500) throw error;
    return send();
  }
}

async function open(renew = false) {
  const identity = viewer.value;
  if (!identity?.available || identity.memberId === null) return undefined;
  const member = identity.memberId;
  const url = new URL(location.href);
  const previousVisitId = renew ? undefined : previouslySeen(member);
  const params = {
    previousVisitId,
    requestId: crypto.randomUUID(),
    source: firstEntry ? url.searchParams.get('source') ?? undefined : undefined,
    landingUrl: url.origin + url.pathname,
    referrer: firstEntry ? document.referrer : '',
  };
  const result = await withRetry(() => communitySend<{visitId: string}>('POST', '/visits', params));
  firstEntry = false;
  current = { member, id: result.visitId };
  try { sessionStorage.setItem(storageKey, JSON.stringify(current)); } catch { /* session still works in memory */ }
  return current.id;
}

export function track(action: Action): string {
  const eventId = crypto.randomUUID();
  const occurredAt = new Date().toISOString();
  queue = queue.then(async () => {
    const send = (visitId: string) => withRetry(() => communitySend('POST', '/events',
      { ...action, eventId, visitId, occurredAt }, undefined, action.type === 'DWELL'));
    const visitId = current?.member === viewer.value?.memberId ? current?.id : await open();
    if (!visitId) return;
    try { await send(visitId); }
    catch (error) {
      if (!(error instanceof ApiError) || error.status !== 409 || action.type === 'DWELL') throw error;
      const renewed = await open(true);
      if (renewed) await send(renewed);
    }
  }).catch(error => { console.warn('稼先社区行为提交失败', action.type, error); });
  return eventId;
}

export async function interactionVisit() {
  await queue;
  return open().catch(() => undefined);
}
