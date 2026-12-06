import type {
  CommunityBoard,
  CommunityBoardKind,
  CommunityChannel,
  CommunityComment,
  CommunityDraft,
  CommunityInteraction,
  CommunityLive,
  CommunityPage,
  CommunityPost,
  CommunityViewer,
} from './community';

export const FALLBACK_VIEWER: CommunityViewer = {
  memberId: 1001,
  accountId: 1001,
  displayName: '林致远 · 首席系统架构师',
  canOpenOperations: true,
  canManageSystem: true,
  demo: true,
  available: true,
  csrfToken: 'demo-csrf-token',
};

export const FALLBACK_CHANNELS: CommunityChannel[] = [
  { key: 'recommended', id: 1, label: '推荐', type: 'COMPOSITE', sortOrder: 1 },
  { key: 'trending', id: 2, label: '热榜', type: 'COMPOSITE', sortOrder: 2 },
  { key: 'following', id: 3, label: '关注', type: 'COMPOSITE', sortOrder: 3 },
  { key: 'live', id: 4, label: '直播', type: 'COMPOSITE', sortOrder: 4 },
  { key: 'videos', id: 5, label: '视频', type: 'COMPOSITE', sortOrder: 5 },
  { key: 'energy', id: 101, label: '能源', type: 'DOMAIN', sortOrder: 10 },
  { key: 'compute', id: 102, label: '计算', type: 'DOMAIN', sortOrder: 11 },
  { key: 'semiconductor', id: 103, label: '半导体', type: 'DOMAIN', sortOrder: 12 },
  { key: 'optical', id: 104, label: '光', type: 'DOMAIN', sortOrder: 13 },
  { key: 'datacom', id: 105, label: '数通', type: 'DOMAIN', sortOrder: 14 },
  { key: 'storage', id: 106, label: '存储', type: 'DOMAIN', sortOrder: 15 },
  { key: 'cloud', id: 107, label: '华为云', type: 'DOMAIN', sortOrder: 16 },
  { key: 'ai-learning', id: 108, label: 'AI 研发', type: 'DOMAIN', sortOrder: 17 },
  { key: 'wireless', id: 109, label: '无线', type: 'DOMAIN', sortOrder: 18 },
  { key: 'terminal', id: 110, label: '终端', type: 'DOMAIN', sortOrder: 19 },
  { key: 'automotive', id: 111, label: '智能汽车', type: 'DOMAIN', sortOrder: 20 },
  { key: 'manufacturing', id: 112, label: '制造', type: 'DOMAIN', sortOrder: 21 },
  { key: 'supply-chain', id: 113, label: '供应链', type: 'DOMAIN', sortOrder: 22 },
  { key: 'ip', id: 114, label: '知识产权', type: 'DOMAIN', sortOrder: 23 },
  { key: 'quality', id: 115, label: '质量', type: 'DOMAIN', sortOrder: 24 },
  { key: 'lab-2012', id: 116, label: '2012 实验室', type: 'DOMAIN', sortOrder: 25 },
  { key: 'delivery', id: 117, label: '交付服务', type: 'DOMAIN', sortOrder: 26 },
  { key: 'core-net', id: 118, label: '核心网', type: 'DOMAIN', sortOrder: 27 },
  { key: 'software', id: 119, label: '基础软件', type: 'DOMAIN', sortOrder: 28 },
  { key: 'materials', id: 120, label: '材料科学', type: 'DOMAIN', sortOrder: 29 },
  { key: 'security', id: 121, label: '安全隐私', type: 'DOMAIN', sortOrder: 30 },
  { key: 'architecture', id: 122, label: '系统架构', type: 'DOMAIN', sortOrder: 31 },
  { key: 'overseas', id: 123, label: '海外研究所', type: 'DOMAIN', sortOrder: 32 },
];

export const FALLBACK_POSTS: CommunityPost[] = [
  {
    id: 346,
    accountId: 201,
    author: '周明远 · 能源液冷首席专家',
    channelKey: 'energy',
    channelLabel: '能源',
    type: 'ARTICLE',
    title: 'AI DC 跨五层联合复盘：昇腾超节点 × 200kW 液冷能效跃迁实测',
    body: '单柜功耗从 20kW 跃升至 200kW 后，液冷散热与 MoE 稀疏推理的瞬态功率尖峰形成强耦合。\n\n本轮联合实测覆盖 L1 能源（48V 直流母线 + 冷板微流道）、L2 昇腾超节点（灵衢 2.0 统一总线）、L3 DWDM 800G 全光互联以及 L4 MoE 稀疏激活路由。\n\n核心实测数据：\n1. 推理端稀疏激活将瞬时热密度压降 34%，单柜 PUE 稳定在 1.07；\n2. 但在 200kW 极限压测中，冷板微流道气密良率与 KV-Cache 跨机柜光互联时延仍存在明显权衡；\n3. 亟需制造部、供应链与知识产权专家共同介入，明确量产工艺窗口与系统专利布局。',
    coverUrl: null,
    mediaUrl: null,
    durationSeconds: null,
    publishedAt: '2026-12-06T09:15:00Z',
    featuredOrder: 1,
    replies: 82,
  },
  {
    id: 347,
    accountId: 202,
    author: '陈景行 · 光网络首席架构师',
    channelKey: 'optical',
    channelLabel: '光',
    type: 'ARTICLE',
    title: 'DWDM 800G 全光互联跨机柜实测：P99 尾延迟降低 31% 的光路权衡',
    body: '针对万卡超节点跨机柜 KV-Cache 同步瓶颈，我们对比了传统电交换与 DWDM 800G 全光直连在 4MB 切片负载下的实测表现：P99 延迟从 142μs 降至 98μs，单端口功耗下降 28%。',
    coverUrl: null,
    mediaUrl: null,
    durationSeconds: null,
    publishedAt: '2026-12-06T08:40:00Z',
    featuredOrder: 2,
    replies: 64,
  },
  {
    id: 348,
    accountId: 203,
    author: '苏婉清 · 昇腾计算系统专家',
    channelKey: 'compute',
    channelLabel: '计算',
    type: 'ARTICLE',
    title: '昇腾超节点 × 灵衢 2.0 万卡压测复盘：内存带宽利用率如何推至 91%',
    body: '通过统一高速总线消除跨节点通信拷贝开销，万卡训练有效算力利用率提升 45%。文中附完整热流分布曲线，欢迎能源与半导体频道交叉校验。',
    coverUrl: null,
    mediaUrl: null,
    durationSeconds: null,
    publishedAt: '2026-12-06T07:55:00Z',
    featuredOrder: 3,
    replies: 51,
  },
  {
    id: 349,
    accountId: 204,
    author: '沈知微 · 精密制造首席工艺师',
    channelKey: 'manufacturing',
    channelLabel: '制造',
    type: 'ARTICLE',
    title: '200kW 液冷微流道量产良率边界：0.35mm 真空钎焊工艺窗口实测',
    body: '实验室 0.25mm 流道在 200kW 下散热极佳，但量产气密良率仅 78%；放宽至 0.35mm 阶梯流道后良率跃升至 98.6%，温升仅增加 1.4℃。',
    coverUrl: null,
    mediaUrl: null,
    durationSeconds: null,
    publishedAt: '2026-12-05T19:30:00Z',
    featuredOrder: 4,
    replies: 47,
  },
  {
    id: 350,
    accountId: 205,
    author: '陆星河 · AI 研发算法专家',
    channelKey: 'ai-learning',
    channelLabel: 'AI 研发',
    type: 'ARTICLE',
    title: 'MoE 长思考稀疏推理反控热流：把电源峰值压进 185kW 红线',
    body: '将热传感反馈直接接入 MoE 路由调度层，实现算力与散热的闭环协同。在精度损失 <0.1% 的前提下，避免冷板过热触发降频。',
    coverUrl: null,
    mediaUrl: null,
    durationSeconds: null,
    publishedAt: '2026-12-05T16:10:00Z',
    featuredOrder: 5,
    replies: 39,
  },
  {
    id: 351,
    accountId: 206,
    author: '顾长风 · 乾崑智驾系统架构师',
    channelKey: 'automotive',
    channelLabel: '智能汽车',
    type: 'ARTICLE',
    title: '端到端世界模型万卡仿真训练：对 L3 存储与全光网络吞吐的反向牵引',
    body: '智驾世界模型单次迭代需吞吐 12PB 多模态路测视频，对 L3 存储 IOPS 与光互联带宽提出全新指标约束。',
    coverUrl: null,
    mediaUrl: null,
    durationSeconds: null,
    publishedAt: '2026-12-05T14:20:00Z',
    featuredOrder: 6,
    replies: 33,
  },
];

export const FALLBACK_COMMENTS: CommunityComment[] = [
  {
    id: 9001,
    contentId: 346,
    parentId: null,
    author: '陈景行 · 光网络首席架构师',
    body: '同意推理端稀疏激活压降热密度的结论。但 KV-Cache 跨机柜迁移如果切到 DWDM 800G，机柜间光纤弯折半径需要能源侧在布线槽预留 18mm 空间。',
    createdAt: '2026-12-06T09:42:00Z',
  },
  {
    id: 9002,
    contentId: 346,
    parentId: null,
    author: '苏婉清 · 昇腾计算系统专家',
    body: '昇腾超节点在 185kW 稳态下热流最均匀，一旦 MoE 专家路由扎堆到单个模组，局部热点会冲到 112W/cm²，需要液冷与路由联合限峰。',
    createdAt: '2026-12-06T10:05:00Z',
  },
];

export const FALLBACK_LIVES: CommunityLive[] = [
  {
    id: 1,
    title: 'AI DC 跨五层联合评审直播：200kW 全液冷 × 昇腾超节点 × DWDM 光互联',
    host: '周明远 · 能源 × 昇腾 × 光网联合专班',
    startsAt: '2026-12-06T14:00:00Z',
    endsAt: '2026-12-06T16:00:00Z',
    state: 'REPLAY',
    reserved: true,
    replayContentId: 346,
  },
  {
    id: 2,
    title: '慕尼黑研究所连线：后摩尔时代硅光共封装 CPO 低功耗拓扑拆解',
    host: 'Dr. Weber · 欧洲光芯片研究所',
    startsAt: '2026-12-06T19:30:00Z',
    endsAt: '2026-12-06T21:00:00Z',
    state: 'IN_PROGRESS',
    reserved: false,
    replayContentId: null,
  },
  {
    id: 3,
    title: '乾崑智驾端到端世界模型：万卡仿真底座与车云协同实测复盘',
    host: '顾长风 · 智能汽车解决方案 BU',
    startsAt: '2026-12-07T10:00:00Z',
    endsAt: '2026-12-07T11:30:00Z',
    state: 'UPCOMING',
    reserved: false,
    replayContentId: null,
  },
];

export function fallbackGet<T>(path: string, params?: Record<string, string | undefined>): T {
  if (path === '/live') return FALLBACK_LIVES as unknown as T;
  if (path === '/feed') {
    const ch = params?.channel || 'recommended';
    const filtered = ['recommended', 'following', 'videos'].includes(ch)
      ? FALLBACK_POSTS
      : FALLBACK_POSTS.filter((p) => p.channelKey === ch);
    const items = filtered.length ? filtered : FALLBACK_POSTS;
    return { items, nextCursor: null } as unknown as T;
  }
  if (path === '/search') {
    const q = (params?.q || '').toLowerCase();
    const items = q
      ? FALLBACK_POSTS.filter((p) => p.title.toLowerCase().includes(q) || p.body.toLowerCase().includes(q))
      : FALLBACK_POSTS;
    return { items, nextCursor: null } as unknown as T;
  }
  if (path === '/trending/board') {
    const kind = (params?.kind || 'all') as CommunityBoardKind;
    const board: CommunityBoard = {
      kind,
      source: 'DEMO_SAMPLE',
      from: '2026-12-01T00:00:00Z',
      asOf: '2026-12-06T12:00:00Z',
      pinned: {
        id: 346,
        title: FALLBACK_POSTS[0].title,
        channelLabel: '能源 × 计算 × 光',
        participants: 428,
        publishedAt: FALLBACK_POSTS[0].publishedAt,
      },
      items: FALLBACK_POSTS.map((p, idx) => ({
        id: p.id,
        title: p.title,
        channelLabel: p.channelLabel,
        participants: 380 - idx * 42,
        publishedAt: p.publishedAt,
      })),
    };
    return board as unknown as T;
  }
  const contentMatch = path.match(/^\/contents\/(\d+)$/);
  if (contentMatch) {
    const id = Number(contentMatch[1]);
    const post = FALLBACK_POSTS.find((p) => p.id === id) || FALLBACK_POSTS[0];
    return post as unknown as T;
  }
  const commentsMatch = path.match(/^\/contents\/(\d+)\/comments$/);
  if (commentsMatch) {
    return FALLBACK_COMMENTS as unknown as T;
  }
  const interactionMatch = path.match(/^\/contents\/(\d+)\/interaction$/);
  if (interactionMatch) {
    const inter: CommunityInteraction = { liked: false, saved: true, following: true, likes: 186 };
    return inter as unknown as T;
  }
  if (path.startsWith('/me/')) {
    return [] as unknown as T;
  }
  return {} as unknown as T;
}

export function fallbackSend<T>(method: string, path: string, body?: unknown): T {
  if (path.includes('/reservation')) {
    const b = (body as { active?: boolean }) || {};
    return { active: Boolean(b.active) } as unknown as T;
  }
  if (path.includes('/comments') && method === 'POST') {
    const b = (body as { body?: string; parentId?: number | null }) || {};
    const created: CommunityComment = {
      id: Date.now(),
      contentId: 346,
      parentId: b.parentId ?? null,
      author: FALLBACK_VIEWER.displayName,
      body: b.body || '',
      createdAt: new Date().toISOString(),
    };
    return created as unknown as T;
  }
  if (path === '/drafts' || path.startsWith('/drafts/')) {
    if (path.endsWith('/publish')) return { id: 346 } as unknown as T;
    const b = (body as Partial<CommunityDraft>) || {};
    return {
      id: 'demo-draft-1',
      channelKey: b.channelKey || 'energy',
      type: b.type || 'ARTICLE',
      title: b.title || '',
      body: b.body || '',
      coverUrl: b.coverUrl || '',
      mediaUrl: b.mediaUrl || '',
      durationSeconds: b.durationSeconds ?? null,
      tags: b.tags || '',
      publishedContentId: null,
    } as unknown as T;
  }
  return { ok: true, liked: true, saved: true, following: true, likes: 187 } as unknown as T;
}
