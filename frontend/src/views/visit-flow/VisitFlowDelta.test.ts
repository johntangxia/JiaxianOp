import { renderToString } from '@vue/server-renderer';
import { createSSRApp, h } from 'vue';
import { describe, expect, it } from 'vitest';
import { rankFlowPaths } from '../../visitFlow/deltaModel';
import { demoVisits } from '../../visitFlow/flow';
import VisitFlowView from '../VisitFlowView.vue';
import VisitFlowDelta from './VisitFlowDelta.vue';

function waterClasses(html: string) {
  return [...html.matchAll(/class="([^"]*\bwater-texture\b[^"]*)"/g)]
    .map(([, classes]) => classes.split(/\s+/));
}

describe('汇流地图的水流', () => {
  const ranking = rankFlowPaths(demoVisits, []);

  it('打开访问流向页面时，为每段可见流带开启水纹', async () => {
    const html = await renderToString(createSSRApp(VisitFlowView));
    expect(html).toContain('暂停水流');
    expect(html).toContain('9 个入口 · 90 条路径');
    expect(html).toContain('data-flow-pipe="P90"');
    expect(html).toContain('定位路径');
    expect(html).not.toContain('展开其他路径');
    expect(waterClasses(html).filter(classes => classes.includes('flowing'))).toHaveLength(ranking.paths.length);
  });

  it('暂停整张图的动效时仍可辨认选中的路线', async () => {
    const selectedKey = ranking.paths[1].key;
    const app = createSSRApp({
      render: () => h(VisitFlowDelta, { paths: ranking.paths, prefix: [], selectedKey, mainKey: ranking.paths[0].key, paused: true }),
    });
    const html = await renderToString(app);
    expect(html).toContain('播放水流');
    const textures = waterClasses(html);
    expect(textures.some(classes => classes.includes('flowing'))).toBe(false);
    expect(textures.filter(classes => classes.includes('emphasized'))).toHaveLength(
      1,
    );
  });
});
