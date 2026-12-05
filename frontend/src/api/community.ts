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
  accountId: number | null;
  displayName: string;
  canOpenOperations: boolean;
  canManageSystem: boolean;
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
export const communitySend = <T>(
  method: 'POST' | 'PUT' | 'PATCH' | 'DELETE', path: string, body?: unknown, visit?: string, keepalive?: boolean,
) => sendJson<T>(method, '/api/community' + path, { body, headers: visit ? { 'X-Community-Visit': visit } : undefined, keepalive });

export interface CommunityPost {
  id: number;
  accountId: number;
  author: string;
  channelKey: string;
  channelLabel: string;
  type: 'ARTICLE' | 'VIDEO';
  title: string;
  body: string;
  coverUrl: string | null;
  imageUrls?: string[];
  mediaUrl: string | null;
  durationSeconds: number | null;
  publishedAt: string;
  featuredOrder: number;
  replies: number;
}
export interface CommunityPage { items: CommunityPost[]; nextCursor: string | null }
export type CommunityBoardKind = 'all' | 'discussion' | 'video';
export interface CommunityRanked {
  id: number;
  title: string;
  channelLabel: string;
  participants: number;
  publishedAt: string;
}
export interface CommunityBoard {
  kind: CommunityBoardKind;
  source: 'RECENT' | 'DEMO_SAMPLE';
  from: string;
  asOf: string;
  pinned: CommunityRanked | null;
  items: CommunityRanked[];
}
export const communityTrendingBoard = (kind: CommunityBoardKind) =>
  communityGet<CommunityBoard>('/trending/board', { kind });
export interface CommunityLive {
  id: number; title: string; host: string; startsAt: string; endsAt: string;
  state: 'UPCOMING' | 'IN_PROGRESS' | 'ENDED' | 'REPLAY'; reserved: boolean; replayContentId: number | null;
}
export interface CommunityDraftInput {
  channelKey: string; type: 'ARTICLE' | 'VIDEO'; title: string; body: string;
  coverUrl: string; mediaUrl: string; durationSeconds: number | null; tags: string;
}
export interface CommunityDraft extends CommunityDraftInput { id: string; publishedContentId: number | null }
export interface CommunityInteraction { liked: boolean; saved: boolean; following: boolean; likes: number }
export interface CommunityComment {
  id: number; contentId: number; parentId: number | null; author: string; body: string; createdAt: string;
}
export interface CommunityFollowed { id: number; name: string }
