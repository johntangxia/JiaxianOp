import { describe, expect, it } from 'vitest';
import { communityRoutes } from './communityRoutes';

describe('社区路由', () => {
  it('提供社区入口，频道和内容均可独立打开', () => {
    expect(communityRoutes.path).toBe('/community');
    expect(communityRoutes.children?.map(route => route.path)).toEqual(
      ['', 'channels/:key', 'directory', 'contents/:id', 'search', 'publish', 'me'],
    );
  });
});
