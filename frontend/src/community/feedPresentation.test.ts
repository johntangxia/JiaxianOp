import { describe, expect, it } from 'vitest';
import { postImages, postLayout, postSummary } from './feedPresentation';

const article = { type: 'ARTICLE' as const, coverUrl: null, imageUrls: [] };

describe('community feed presentation', () => {
  it('selects four layouts and keeps old covers working', () => {
    expect(postLayout(article)).toBe('text');
    expect(postLayout({ ...article, coverUrl: '/community-media/chip.jpg' })).toBe('side-image');
    expect(postLayout({ ...article, imageUrls: ['/a.jpg', '/b.jpg', '/c.jpg', '/d.jpg'] })).toBe('gallery');
    expect(postLayout({ ...article, type: 'VIDEO', durationSeconds: null })).toBe('video');
  });

  it('discards invalid, unavailable and duplicate images when selecting the layout', () => {
    const post = { ...article, imageUrls: ['/a.jpg', '/a.jpg', 'javascript:alert(0)', '/b.jpg', '/c.jpg'] };
    expect(postImages(post, ['/c.jpg'])).toEqual(['/a.jpg', '/b.jpg']);
    expect(postLayout(post, ['/b.jpg', '/c.jpg'])).toBe('side-image');
    expect(postLayout({ ...article, imageUrls: ['/a.jpg'] }, ['/a.jpg'])).toBe('text');
  });

  it('builds a compact summary from the first paragraph', () => {
    expect(postSummary('  一次观测\n\n后续说明')).toBe('一次观测');
    expect(postSummary('样'.repeat(200))).toBe('样'.repeat(95) + '…');
  });
});
