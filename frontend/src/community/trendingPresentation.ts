import type { CommunityBoard, CommunityBoardKind } from '../api/community';
import { formatCommunityDate } from './format';

type BoardWindow = Pick<CommunityBoard, 'source' | 'from' | 'asOf'>;

export const boardTabs = [
  { key: 'all', label: '全站热榜', description: '社区讨论焦点' },
  { key: 'discussion', label: '技术讨论', description: '经验与问题' },
  { key: 'video', label: '视频热榜', description: '热门技术视频' },
] as const;

export function boardKind(value: unknown): CommunityBoardKind {
  return value === 'discussion' || value === 'video' ? value : 'all';
}

export function isNewOnBoard(publishedAt: string, board: BoardWindow | null): boolean {
  if (!board) return false;
  const time = Date.parse(publishedAt + '+08:00');
  return time > Date.parse(board.from + '+08:00') && time <= Date.parse(board.asOf + '+08:00');
}

export function trendingWindow(board: BoardWindow): string {
  if (board.source === 'RECENT') return '近 24 小时 · 按有效参与人数排序';
  return '模拟热榜 · ' + formatCommunityDate(board.from) + ' 至 ' + formatCommunityDate(board.asOf);
}
