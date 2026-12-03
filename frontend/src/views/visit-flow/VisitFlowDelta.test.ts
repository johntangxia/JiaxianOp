import { renderToString } from '@vue/server-renderer';
import { createSSRApp, h } from 'vue';
import { describe, expect, it } from 'vitest';
import { buildFlowGraph, rankFlowPaths } from '../../visitFlow/deltaModel';
import { demoVisits } from '../../visitFlow/flow';
import VisitFlowView from '../VisitFlowView.vue';
import VisitFlowDelta from './VisitFlowDelta.vue';

function waterClasses(html: string) {
  return [...html.matchAll(/class="([^"]*\bwater-texture\b[^"]*)"/g)]
    .map(([, classes]) => classes.split(/\s+/));
}

describe('汇流地图的水流', () => {
  const ranking = rankFlowPaths(demoVisits, []);
  const graph = buildFlowGraph(ranking, []);

  it('打开访问流向页面时，为每段可见流带开启水纹', async () => {
    const html = await renderToString(createSSRApp(VisitFlowView));
    expect(html).toContain('暂停水流');
    expect(waterClasses(html).filter(classes => classes.includes('flowing'))).toHaveLength(graph.links.length);
  });

  it('暂停整张图的动效时仍可辨认选中的路线', async () => {
    const selectedKey = ranking.top[1].key;
    const app = createSSRApp({
      render: () => h(VisitFlowDelta, { graph, selectedKey, mainKey: ranking.top[0].key, paused: true }),
    });
    const html = await renderToString(app);
    expect(html).toContain('播放水流');
    const textures = waterClasses(html);
    expect(textures.some(classes => classes.includes('flowing'))).toBe(false);
    expect(textures.filter(classes => classes.includes('emphasized'))).toHaveLength(
      graph.links.filter(link => link.pathKey === selectedKey).length,
    );
  });
});
