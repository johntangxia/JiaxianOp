import { describe, expect, it } from 'vitest';
import { boardKind, isNewOnBoard, trendingWindow } from './trendingPresentation';

const asOf = '2026-12-03T10:15:00';
const board = { source: 'DEMO_SAMPLE' as const, from: '2026-12-02T10:15:00', asOf };

describe('community trending presentation', () => {
  it('resolves only valid board names from a route query', () => {
    expect(boardKind('discussion')).toBe('discussion');
    expect(boardKind('video')).toBe('video');
    expect(boardKind(['video'])).toBe('all');
    expect(boardKind('invalid')).toBe('all');
  });

  it('uses the displayed snapshot time to determine new content', () => {
    expect(isNewOnBoard(asOf, board)).toBe(true);
    expect(isNewOnBoard(board.from, board)).toBe(false);
    expect(isNewOnBoard('2026-12-03T11:00:00', board)).toBe(false);
    expect(isNewOnBoard('2026-12-04T00:00:00', null)).toBe(false);
  });

  it('shows the simulated reference period distinctly', () => {
    expect(trendingWindow(board)).toContain('模拟热榜');
    expect(trendingWindow(board)).toContain('12 月 2 日 10:15');
    expect(trendingWindow({ ...board, source: 'RECENT' })).toBe('近 24 小时 · 按有效参与人数排序');
  });
});
