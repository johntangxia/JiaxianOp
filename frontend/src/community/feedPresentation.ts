import type { CommunityPost } from '../api/community';

type Media = Pick<CommunityPost, 'type' | 'imageUrls' | 'coverUrl'> & Partial<Pick<CommunityPost, 'durationSeconds'>>;
type PostLayout = 'text' | 'side-image' | 'gallery' | 'video';

function validImage(url: string) {
  if (url.startsWith('/') && !url.startsWith('//') && !url.includes('\\')) return true;
  try {
    return new URL(url).protocol === 'https:';
  } catch {
    return false;
  }
}

export function postImages(post: Media, unavailable: readonly string[] = []): string[] {
  const seen = new Set(unavailable);
  return [...(post.imageUrls ?? []), post.coverUrl].flatMap(value => {
    const url = value?.trim();
    if (!url || seen.has(url) || !validImage(url)) return [];
    seen.add(url);
    return [url];
  });
}

export function postLayout(post: Media, unavailable: readonly string[] = []): PostLayout {
  if (post.type === 'VIDEO') return 'video';
  const count = postImages(post, unavailable).length;
  if (count >= 3) return 'gallery';
  return count > 0 ? 'side-image' : 'text';
}

export function postSummary(body: string): string {
  const first = body.trim().split(/\r?\n\s*\r?\n/, 1)[0];
  const characters = Array.from(first);
  return characters.length > 96 ? characters.slice(0, 95).join('') + '…' : first;
}
