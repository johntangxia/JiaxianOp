import { getJson, sendJson, setCsrfToken } from './http';

export interface CommunityChannel {
  key: string;
  id: number;
  label: string;
  type: 'COMPOSITE' | 'DOMAIN';
  sortOrder: number;
}
export interface CommunityViewer {
  memberId: number | null;
  displayName: string;
  canOpenOperations: boolean;
  demo: boolean;
  available: boolean;
  csrfToken: string | null;
}

export const communityChannels = () => getJson<CommunityChannel[]>('/api/community/channels');
export async function communityViewer() {
  const viewer = await getJson<CommunityViewer>('/api/community/me');
  setCsrfToken(viewer.csrfToken);
  return viewer;
}
export const communityGet = <T>(path: string, params?: Record<string, string | undefined>) =>
  getJson<T>('/api/community' + path, params);
export const communitySend = <T>(method: 'POST' | 'PUT' | 'PATCH' | 'DELETE', path: string, body?: unknown) =>
  sendJson<T>(method, '/api/community' + path, { body });
