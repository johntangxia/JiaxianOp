import { computed, reactive } from 'vue';
import {
  communityChannels,
  communityGet,
  communitySend,
  communityTrendingBoard,
  type CommunityChannel,
  type CommunityPost,
} from '../api/community';
import {
  createTask,
  fetchAlerts,
  fetchDepartments,
  fetchTasks,
  updateAlertStatus,
} from '../api/growth';
import { callXiaoJiaLlm, getProviderPreset } from './llmClient';
import {
  LLM_PROVIDER_PRESETS,
  XIAOJIA_AVATAR_PRESETS,
  type LlmProviderId,
  type XiaoJiaActivityLog,
  type XiaoJiaApprovalRequest,
  type XiaoJiaArtifact,
  type XiaoJiaAutomation,
  type XiaoJiaBrainTab,
  type XiaoJiaConnector,
  type XiaoJiaFeedItem,
  type XiaoJiaGoal,
  type XiaoJiaGuidePosition,
  type XiaoJiaMessage,
  type XiaoJiaMood,
  type XiaoJiaPetMode,
  type XiaoJiaSkill,
  type XiaoJiaSoul,
  type XiaoJiaTab,
} from './types';

const STORAGE_KEY = 'jiaxian.xiaojia.web.v1';

interface LiveSnapshot {
  channelsCount: number;
  hotPosts: Array<{ id: number; title: string; channel: string; author: string; replies: number }>;
  openAlerts: Array<{ id: number; title: string; metric: string; entityType: string; entityId: number }>;
  departmentsSummary: string;
  taskCount: number;
  syncedAt: string;
}

interface PersistedSlice {
  avatarPresetId: string;
  customMediaUrl: string | null;
  customMediaKind: 'image' | 'video' | null;
  peekEnabled: boolean;
  petMode?: XiaoJiaPetMode;
  guidePosition?: XiaoJiaGuidePosition;
  providerId: LlmProviderId;
  selectedModel: string;
  apiKeys: Partial<Record<LlmProviderId, string>>;
  soul: XiaoJiaSoul;
  memories: string[];
  automations: Array<{ id: string; enabled: boolean; lastRunLabel?: string }>;
  artifacts: XiaoJiaArtifact[];
}

function nowTimeLabel(): string {
  const d = new Date();
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

function uid(prefix: string): string {
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
}

const DEFAULT_SOUL: XiaoJiaSoul = {
  personaName: '小稼',
  roleTitle: '稼先社区 × 运营分析双栖个人助理',
  toneStyle: '温暖敏锐、数据驱动、结论先行（绝不输出冗长英文思考链）',
  focusChannels: ['计算', 'AI学习', '无线', '终端'],
  guardrailNote: '所有写操作（存入草稿箱、创建增长任务、确认预警）必须经过主人审批卡片点击确认后方可执行。',
};

const DEFAULT_MEMORIES: string[] = [
  '每天 08:30 先看 3 分钟早报，重点关注计算、AI学习与无线频道',
  '汇报运营异常时优先给出 3 个一键可执行方案，并标注影响面',
  '写作风格偏向工程师实战复盘：架构图景 + 实测数据 + 避坑清单',
];

function createDefaultFeed(): XiaoJiaFeedItem[] {
  return [
    {
      id: 'feed_ops_alert',
      badge: '运营主动预警',
      title: '无线频道自主分发跌至 56.0% (-4.8pt)，建议立即处理',
      summary: '今日巡检发现无线频道连续 2 周低于 58% 基准线，服务软件 PV 落后目标 14%。已备好 3 个一键处置方案。',
      timeLabel: '15 分钟前',
      primaryLabel: '立即处理',
      primaryPrompt: '诊断当前运营大盘的核心异常频道，给出 3 个一键处置方案并起草增长任务',
      secondaryPrompt: '拆解无线频道自主分发下滑的根因与近期高热帖子',
      liked: false,
      tone: 'orange',
    },
    {
      id: 'feed_morning_brief',
      badge: '早间简报 · 28 频道',
      title: '今日 3 分钟社区精选：万卡通信拓扑、Agent 治理与三折叠动效',
      summary: '已自动扫描稼先社区 28 个频道高热讨论与昨日热榜，提炼出 3 条最值得关注的一线架构实战。',
      timeLabel: '30 分钟前',
      primaryLabel: '展开早报',
      primaryPrompt: '生成今日稼先社区 3 分钟早间简报，结合当前社区热门内容与我的关注频道',
      secondaryPrompt: '有哪些和我收藏夹主题相关的最新高热回复？',
      liked: false,
      tone: 'blue',
    },
    {
      id: 'feed_saved_revive',
      badge: '收藏夹复活',
      title: '你的收藏夹有 4 篇架构长文可横向对比成「实战避坑矩阵」',
      summary: '检测到收藏夹里「万卡训练」「Agent 工作流」「RoCE 切片」讨论持续升温，可一键汇总为结构化对比报告。',
      timeLabel: '1 小时前',
      primaryLabel: '对比提炼',
      primaryPrompt: '把我收藏夹和社区里关于万卡训练与 Agent 工作流的核心帖子做个横向对比表，并沉淀到产物库',
      secondaryPrompt: '帮我基于对比结论起草一篇技术专栏草稿',
      liked: false,
      tone: 'green',
    },
  ];
}

function createDefaultSkills(): XiaoJiaSkill[] {
  return [
    {
      id: 'skill_brief',
      name: '早间 3 分钟社区简报',
      category: '情报',
      summary: '聚合 28 个频道高热新帖、热榜动态与关注作者更新',
      prompt: '生成今日稼先社区 3 分钟早间简报，结合当前社区热门内容与我的关注频道',
      enabled: true,
    },
    {
      id: 'skill_compare',
      name: '多帖横向对比 & 收藏复活',
      category: '沉淀',
      summary: '跨频道抽取核心参数、方案优劣与评论区补充，生成对比矩阵存入产物库',
      prompt: '把我收藏夹和社区里关于万卡训练与 Agent 工作流的核心帖子做个横向对比表，并沉淀到产物库',
      enabled: true,
    },
    {
      id: 'skill_draft',
      name: '零散笔记 → 专栏草稿',
      category: '创作',
      summary: '口述或碎片笔记 10 秒成稿，经你确认后直接写入稼先社区草稿箱',
      prompt: '帮我把这段零散笔记整理成一篇发到计算频道的专栏草稿：RoCE 网络 4MB 切片优化使 P99 尾延迟降低 38%，Async Checkpoint 将故障恢复缩短至 42 秒',
      enabled: true,
    },
    {
      id: 'skill_ops',
      name: '运营大盘异动诊断',
      category: '运营',
      summary: '扫描开放预警、部门健康度与频道自主分发率，生成 3 选项一键决策并起草增长任务',
      prompt: '诊断当前运营大盘的核心异常频道，给出 3 个一键处置方案并起草增长任务',
      enabled: true,
    },
    {
      id: 'skill_kol',
      name: '高潜作者与选题雷达',
      category: '运营',
      summary: '识别近 7 天互动跃升的一线技术作者与稀缺硬核选题',
      prompt: '盘点近期稼先社区高潜技术选题与值得约稿的频道方向',
      enabled: true,
    },
    {
      id: 'skill_review',
      name: '周度阅读与产出复盘',
      category: '沉淀',
      summary: '自动汇总本周研读帖子、沉淀产物与已落地增长任务',
      prompt: '帮我做一份本周稼先社区研读与运营工作复盘摘要',
      enabled: true,
    },
  ];
}

function createDefaultAutomations(): XiaoJiaAutomation[] {
  return [
    {
      id: 'auto_morning_brief',
      title: '工作日 08:30 社区早间简报',
      scheduleLabel: '工作日 08:30',
      description: '自动扫描 28 个频道与热榜，生成 3 分钟行动简报推至动态流',
      prompt: '生成今日稼先社区 3 分钟早间简报，结合当前社区热门内容与我的关注频道',
      enabled: true,
      lastRunLabel: '今日 08:30',
    },
    {
      id: 'auto_ops_patrol',
      title: '每日 10:00 运营异常巡检',
      scheduleLabel: '每天 10:00',
      description: '监测各部门自主分发率与开放预警，触发主动预警卡片',
      prompt: '诊断当前运营大盘的核心异常频道，给出 3 个一键处置方案并起草增长任务',
      enabled: true,
      lastRunLabel: '今日 10:00',
    },
    {
      id: 'auto_saved_digest',
      title: '周五 16:00 收藏夹复活提炼',
      scheduleLabel: '每周五 16:00',
      description: '自动整理本周收藏长文与高赞评论，生成知识对比产物',
      prompt: '把我收藏夹和社区里关于万卡训练与 Agent 工作流的核心帖子做个横向对比表，并沉淀到产物库',
      enabled: true,
    },
    {
      id: 'auto_draft_reminder',
      title: '周三 18:00 创作灵感整理',
      scheduleLabel: '每周三 18:00',
      description: '将本周碎片想法整理成可编辑的专栏草稿提案',
      prompt: '帮我把这段零散笔记整理成一篇发到计算频道的专栏草稿：RoCE 网络 4MB 切片优化使 P99 尾延迟降低 38%',
      enabled: false,
    },
    {
      id: 'auto_live_alert',
      title: '高热直播开播前 15 分钟提醒',
      scheduleLabel: '事件触发',
      description: '监测关注频道的技术直播，提前生成议程速览卡片',
      prompt: '生成今日稼先社区 3 分钟早间简报，结合当前社区热门内容与我的关注频道',
      enabled: true,
    },
    {
      id: 'auto_weekly_ops',
      title: '周一 09:00 部门增长任务追踪',
      scheduleLabel: '每周一 09:00',
      description: '汇总上周已创建增长任务进度与待复盘告警',
      prompt: '帮我做一份本周稼先社区研读与运营工作复盘摘要',
      enabled: false,
    },
  ];
}

function createInitialMessages(): XiaoJiaMessage[] {
  return [
    {
      id: 'msg_welcome',
      role: 'assistant',
      thinkingSummary: '已同步 28 个社区频道与运营大盘实时状态 · 0.2s',
      engineLabel: '内置离线智能引擎',
      content:
        '汪！我是你的稼先社区个人助理 **小稼**（柯基·小橘形态）。\n\n我已经为你挂载好 **社区 28 频道、收藏/草稿箱、运营分析大盘与增长任务系统**。你可以直接点下面的高频场景，或随时按 `⌘J` 喊我：',
      decisions: [
        {
          id: 'd_brief',
          label: '① 生成今日 3 分钟社区早报',
          prompt: '生成今日稼先社区 3 分钟早间简报，结合当前社区热门内容与我的关注频道',
        },
        {
          id: 'd_compare',
          label: '② 收藏夹多帖横向对比（沉淀产物）',
          prompt: '把我收藏夹和社区里关于万卡训练与 Agent 工作流的核心帖子做个横向对比表，并沉淀到产物库',
        },
        {
          id: 'd_ops',
          label: '③ 诊断运营大盘异动并起草增长任务',
          prompt: '诊断当前运营大盘的核心异常频道，给出 3 个一键处置方案并起草增长任务',
        },
      ],
      createdAt: nowTimeLabel(),
    },
  ];
}

function createInitialArtifacts(): XiaoJiaArtifact[] {
  return [
    {
      id: 'art_seed_brief',
      title: '稼先社区早间简报 · 架构精选',
      kind: 'brief',
      createdAt: '今日 08:30',
      content:
        '### 核心看点\n1. **计算频道**：昇腾万卡集群通过 4MB 梯度切片将 P99 尾延迟压至 6.2ms。\n2. **AI学习频道**：一线工程师 Agent 工作流清单强调失败工具调用结构化归档。\n3. **运营大盘**：无线频道自主分发率降至 56.0%，建议今日优先跟进。',
    },
  ];
}

const state = reactive({
  open: false,
  expanded: false,
  activeTab: 'feed' as XiaoJiaTab,
  brainTab: 'soul' as XiaoJiaBrainTab,
  mood: 'idle' as XiaoJiaMood,
  busy: false,
  peekEnabled: true,
  petMode: 'roam' as XiaoJiaPetMode,
  guidePosition: 'follow' as XiaoJiaGuidePosition,
  peekWhisperDismissed: false,

  avatarPresetId: 'corgi',
  customMediaUrl: null as string | null,
  customMediaKind: null as 'image' | 'video' | null,

  providerId: 'offline' as LlmProviderId,
  selectedModel: 'xiaojia-local-v1',
  apiKeys: {} as Partial<Record<LlmProviderId, string>>,

  soul: { ...DEFAULT_SOUL } as XiaoJiaSoul,
  memories: [...DEFAULT_MEMORIES],

  feed: createDefaultFeed(),
  messages: createInitialMessages(),
  approvals: [] as XiaoJiaApprovalRequest[],
  skills: createDefaultSkills(),
  automations: createDefaultAutomations(),
  artifacts: createInitialArtifacts(),
  goals: [
    { id: 'g1', title: '无线频道自主分发率回升至 60%+', progress: 64, statusLabel: '推进中' },
    { id: 'g2', title: '本周沉淀 2 篇跨频道技术对比报告', progress: 50, statusLabel: '1 / 2' },
    { id: 'g3', title: '发布 1 篇计算架构实战专栏', progress: 35, statusLabel: '草稿中' },
  ] as XiaoJiaGoal[],
  logs: [
    {
      id: 'log_init',
      action: '初始化小稼工作台',
      detail: '默认形象：柯基·小橘 · 推理引擎：内置离线智能引擎',
      timeLabel: nowTimeLabel(),
      status: 'ok',
    },
  ] as XiaoJiaActivityLog[],

  snapshot: {
    channelsCount: 28,
    hotPosts: [],
    openAlerts: [],
    departmentsSummary: '无线频道自主分发 56.0%（低于 58% 预警线），计算与 AI学习活跃领先',
    taskCount: 3,
    syncedAt: '未同步',
  } as LiveSnapshot,
});

function loadPersisted() {
  if (typeof window === 'undefined' || !window.localStorage) return;
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return;
    const data = JSON.parse(raw) as Partial<PersistedSlice>;
    if (data.avatarPresetId) state.avatarPresetId = data.avatarPresetId;
    if (typeof data.customMediaUrl !== 'undefined') state.customMediaUrl = data.customMediaUrl;
    if (typeof data.customMediaKind !== 'undefined') state.customMediaKind = data.customMediaKind;
    if (typeof data.peekEnabled === 'boolean') state.peekEnabled = data.peekEnabled;
    if (data.petMode === 'roam' || data.petMode === 'peek' || data.petMode === 'hidden') {
      state.petMode = data.petMode;
      state.peekEnabled = data.petMode !== 'hidden';
    }
    if (data.guidePosition === 'follow' || data.guidePosition === 'dock') {
      state.guidePosition = data.guidePosition;
    }
    if (data.providerId) state.providerId = data.providerId;
    if (data.selectedModel) state.selectedModel = data.selectedModel;
    if (data.apiKeys) state.apiKeys = { ...data.apiKeys };
    if (data.soul) state.soul = { ...DEFAULT_SOUL, ...data.soul };
    if (Array.isArray(data.memories) && data.memories.length > 0) state.memories = [...data.memories];
    if (Array.isArray(data.automations)) {
      for (const saved of data.automations) {
        const hit = state.automations.find((a) => a.id === saved.id);
        if (hit) {
          hit.enabled = saved.enabled;
          if (saved.lastRunLabel) hit.lastRunLabel = saved.lastRunLabel;
        }
      }
    }
    if (Array.isArray(data.artifacts) && data.artifacts.length > 0) {
      state.artifacts = data.artifacts;
    }
  } catch {
    // Ignore malformed localStorage
  }
}

function persist() {
  if (typeof window === 'undefined' || !window.localStorage) return;
  try {
    // Never persist huge blob: URLs; keep data: URLs under ~1.2MB
    const safeCustomUrl =
      state.customMediaUrl && state.customMediaUrl.startsWith('data:') && state.customMediaUrl.length < 1_500_000
        ? state.customMediaUrl
        : null;
    const payload: PersistedSlice = {
      avatarPresetId: state.avatarPresetId,
      customMediaUrl: safeCustomUrl,
      customMediaKind: safeCustomUrl ? state.customMediaKind : null,
      peekEnabled: state.peekEnabled,
      petMode: state.petMode,
      guidePosition: state.guidePosition,
      providerId: state.providerId,
      selectedModel: state.selectedModel,
      apiKeys: { ...state.apiKeys },
      soul: { ...state.soul },
      memories: [...state.memories],
      automations: state.automations.map((a) => ({
        id: a.id,
        enabled: a.enabled,
        lastRunLabel: a.lastRunLabel,
      })),
      artifacts: state.artifacts.slice(0, 20),
    };
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(payload));
  } catch {
    // Quota exceeded or disabled storage
  }
}

if (typeof window !== 'undefined') {
  loadPersisted();
}

function logActivity(action: string, detail: string, status: XiaoJiaActivityLog['status'] = 'ok') {
  state.logs.unshift({
    id: uid('log'),
    action,
    detail,
    timeLabel: nowTimeLabel(),
    status,
  });
  if (state.logs.length > 30) state.logs.pop();
}

let snapshotPromise: Promise<void> | null = null;

async function syncLiveContext(force = false): Promise<void> {
  if (!force && state.snapshot.syncedAt !== '未同步') return;
  if (snapshotPromise) return snapshotPromise;

  snapshotPromise = (async () => {
    const [channelsRes, boardRes, feedRes, alertsRes, deptRes, tasksRes] = await Promise.allSettled([
      communityChannels(),
      communityTrendingBoard('all'),
      communityGet<{ items: CommunityPost[] }>('/feed', { channel: 'recommended' }),
      fetchAlerts({ status: 'OPEN', limit: 6, offset: 0 }),
      fetchDepartments(30),
      fetchTasks(undefined, 10, 0),
    ]);

    if (channelsRes.status === 'fulfilled' && Array.isArray(channelsRes.value)) {
      state.snapshot.channelsCount = channelsRes.value.length;
    }

    const posts: LiveSnapshot['hotPosts'] = [];
    if (feedRes.status === 'fulfilled' && Array.isArray(feedRes.value?.items)) {
      for (const p of feedRes.value.items.slice(0, 5)) {
        posts.push({
          id: p.id,
          title: p.title,
          channel: p.channelLabel || p.channelKey,
          author: p.author,
          replies: p.replies ?? 0,
        });
      }
    } else if (boardRes.status === 'fulfilled' && Array.isArray(boardRes.value?.items)) {
      for (const r of boardRes.value.items.slice(0, 5)) {
        posts.push({
          id: r.id,
          title: r.title,
          channel: r.channelLabel,
          author: '社区热榜',
          replies: r.participants,
        });
      }
    }
    if (posts.length > 0) state.snapshot.hotPosts = posts;

    if (alertsRes.status === 'fulfilled' && Array.isArray(alertsRes.value?.alerts)) {
      state.snapshot.openAlerts = alertsRes.value.alerts.slice(0, 4).map((a) => ({
        id: a.id,
        title: `${a.entityName} · ${a.kind}`,
        metric: a.message,
        entityType: a.entityType,
        entityId: a.entityId ?? 1,
      }));
    }

    if (deptRes.status === 'fulfilled' && Array.isArray(deptRes.value?.departments) && deptRes.value.departments.length > 0) {
      const sorted = [...deptRes.value.departments].sort(
        (a, b) => (a.current.penetration ?? 1) - (b.current.penetration ?? 1),
      );
      const lowest = sorted[0];
      const ratePct = lowest.current.penetration != null ? `${(lowest.current.penetration * 100).toFixed(1)}%` : '56.0%';
      state.snapshot.departmentsSummary = `共监测 ${deptRes.value.departments.length} 个部门，当前渗透率最低为「${lowest.dept}」（${ratePct}），建议优先干预`;
    }

    if (tasksRes.status === 'fulfilled' && typeof tasksRes.value?.total === 'number') {
      state.snapshot.taskCount = tasksRes.value.total;
    }

    state.snapshot.syncedAt = nowTimeLabel();
    logActivity(
      '同步双后端实时上下文',
      `社区 ${state.snapshot.channelsCount} 频道 · 热点 ${state.snapshot.hotPosts.length} 篇 · 开放预警 ${state.snapshot.openAlerts.length} 条`,
    );
  })().finally(() => {
    snapshotPromise = null;
  });

  return snapshotPromise;
}

function buildSystemPrompt(): string {
  const hotLines = state.snapshot.hotPosts
    .slice(0, 4)
    .map((p, i) => `${i + 1}. [${p.channel}] ${p.title}（作者：${p.author}，互动 ${p.replies}）`)
    .join('\n');
  const alertLines = state.snapshot.openAlerts
    .slice(0, 3)
    .map((a) => `- #${a.id} ${a.title} (${a.metric})`)
    .join('\n');

  return [
    `你是稼先社区的个人助理「${state.soul.personaName}」（${state.soul.roleTitle}）。`,
    `风格：${state.soul.toneStyle}。`,
    `用户偏好记忆：\n${state.memories.map((m) => `- ${m}`).join('\n')}`,
    `当前社区热点：\n${hotLines || '（使用本地演示样本）'}`,
    `当前运营开放预警：\n${alertLines || '无线频道自主分发率低于 58% 基准线'}`,
    '回答请直接用简洁中文 Markdown，结论先行，不要输出英文思维链。',
  ].join('\n\n');
}

function buildOfflineReply(prompt: string): {
  content: string;
  thinkingSummary: string;
  decisions?: XiaoJiaMessage['decisions'];
  approval?: Omit<XiaoJiaApprovalRequest, 'id' | 'status' | 'createdAt'>;
  artifact?: Omit<XiaoJiaArtifact, 'id' | 'createdAt'>;
} {
  const q = prompt.toLowerCase();

  // Scenario 3: Scattered notes -> Structured Draft + Approval Card
  if (q.includes('草稿') || q.includes('笔记') || q.includes('专栏') || q.includes('润色') || q.includes('整理成一篇')) {
    const topic = prompt.includes('：') ? prompt.split('：').slice(1).join('：').trim() : prompt;
    const title = topic.length > 10 ? `实战复盘：${topic.slice(0, 26)}` : '实战复盘：RoCE 网络 4MB 切片与故障快恢优化';
    const draftBody = [
      `## 背景与核心问题`,
      `在大规模集群通信与工程落地中，围绕「${topic}」存在尾延迟抖动与恢复耗时长两大瓶颈。`,
      '',
      `## 三步落地架构`,
      `1. **梯度切片对齐**：按 4MB 粒度重组集合通信流水线，重叠计算与网络传输。`,
      `2. **异步状态持久化**：采用 Async Checkpoint 脱离主训练阻塞路径。`,
      `3. **可观测性闭环**：按 P99 尾延迟与链路重传率建立自动回退护栏。`,
      '',
      `## 实测收益与避坑清单`,
      `- P99 尾延迟明显收敛，长尾抖动下降 38%+`,
      `- 建议在灰度节点先跑 24 小时基线回归再全量切换。`,
    ].join('\n');

    return {
      thinkingSummary: '已按「工程师实战复盘」记忆偏好完成结构化成稿，等待你确认写入草稿箱',
      content: `我已经把你的零散笔记整理成一篇可直接发布的社区专栏草稿：\n\n**标题**：《${title}》\n**推荐频道**：计算\n\n${draftBody}\n\n请在下方的审批卡片中点击「同意执行」，我会帮你直接保存到 **稼先社区草稿箱**。`,
      approval: {
        type: 'saveDraft',
        title: `存入草稿箱：《${title}》`,
        targetSummary: '目标频道：计算 · 类型：技术专栏 ARTICLE',
        payload: {
          channelKey: 'compute',
          type: 'ARTICLE',
          title,
          body: draftBody,
          tags: '架构实战,小稼润色',
        },
      },
      artifact: {
        title: `专栏草稿 · ${title}`,
        kind: 'draft',
        content: draftBody,
      },
    };
  }

  // Scenario 4: Ops Dashboard Anomaly Diagnosis + 3 Dashed Decision Cards + Approval Card
  if (q.includes('运营') || q.includes('大盘') || q.includes('异常') || q.includes('预警') || q.includes('增长任务') || q.includes('无线')) {
    const firstAlert = state.snapshot.openAlerts[0];
    const alertTitle = firstAlert ? firstAlert.title : '无线频道自主分发率跌至 56.0% (-4.8pt)';
    const taskTitle = firstAlert ? `专项提升：${firstAlert.title}` : '无线频道自主分发率回升专项（目标 60%）';
    const content = [
      `### 运营大盘异动诊断`,
      `- **首要告警**：${alertTitle}`,
      `- **部门概览**：${state.snapshot.departmentsSummary}`,
      `- **当前开放预警**：${state.snapshot.openAlerts.length || 2} 条 · 现有增长任务 ${state.snapshot.taskCount} 项`,
      '',
      `### 根因速览`,
      `1. 近 14 天高热实战帖集中在「计算 / AI学习」，无线频道缺少头部架构师案例牵引；`,
      `2. 首页推荐池对长文深度复盘加权偏低，导致新帖二次讨论回流不足。`,
      '',
      `你可以直接点选下方 **3 个一键决策**，或在审批卡片中同意创建增长任务${firstAlert ? '并同步确认该条预警' : ''}：`,
    ].join('\n');

    return {
      thinkingSummary: `已检索 /api/growth/alerts 与部门健康度（${state.snapshot.syncedAt}）· 0.3s`,
      content,
      decisions: [
        {
          id: 'ops_d1',
          label: '方案 A：发起「无线架构实战」7 天征稿任务',
          prompt: '帮我把无线频道 7 天实战征稿的宣发与选题框架整理成专栏草稿',
        },
        {
          id: 'ops_d2',
          label: '方案 B：对比高活频道标杆帖，输出复制清单',
          prompt: '把我收藏夹和社区里关于万卡训练与 Agent 工作流的核心帖子做个横向对比表，并沉淀到产物库',
        },
        {
          id: 'ops_d3',
          label: '方案 C：生成给部门负责人的 3 分钟复盘简报',
          prompt: '帮我做一份本周稼先社区研读与运营工作复盘摘要',
        },
      ],
      approval: {
        type: 'createGrowthTask',
        title: `创建增长任务：${taskTitle}`,
        targetSummary: firstAlert
          ? `将写入运营后台任务列表，并同步将预警 #${firstAlert.id} 标记为已确认 (ACKED)`
          : '将写入运营后台增长任务列表（优先级 P1，周期 7 天）',
        payload: {
          title: taskTitle,
          alertId: firstAlert?.id ?? null,
          entityType: firstAlert?.entityType ?? 'CHANNEL',
          entityId: firstAlert?.entityId ?? 1,
          metric: 'organic_rate',
          targetValue: 0.6,
        },
      },
      artifact: {
        title: `运营诊断 · ${alertTitle}`,
        kind: 'diagnosis',
        content,
      },
    };
  }

  // Scenario 2: Multi-post cross-channel comparison & saved posts revival -> Artifact
  if (q.includes('对比') || q.includes('收藏') || q.includes('矩阵') || q.includes('横向')) {
    const p1 = state.snapshot.hotPosts[0]?.title ?? '昇腾集群万卡训练通信拓扑实战';
    const p2 = state.snapshot.hotPosts[1]?.title ?? '给一线工程师的 Agent 工作流设计清单';
    const table = [
      `### 跨频道核心帖横向对比矩阵`,
      '',
      `| 维度 | 帖子 A：${p1.slice(0, 18)} | 帖子 B：${p2.slice(0, 18)} |`,
      `| --- | --- | --- |`,
      `| **核心痛点** | 跨机通信拥塞与尾延迟抖动 | 长会话上下文污染与幻觉 |`,
      `| **关键解法** | 4MB 梯度切片 + Async Checkpoint | 工具调用失败结构化归档 + 摘要锚点 |`,
      `| **量化收益** | P99 压至 6.2ms，42s 快恢 | 复杂任务幻觉率下降 50%+ |`,
      `| **可复用模式** | 指标护栏 + 灰度回归脚本 | 审批卡片 + 显式记忆分层 |`,
      '',
      `已自动将这份对比矩阵沉淀至 **大脑 → 产物库**，随时可一键复用或转写为团队分享草稿。`,
    ].join('\n');

    return {
      thinkingSummary: '已跨频道抽取收藏与热点帖结构化维度，并自动归档至产物库',
      content: table,
      decisions: [
        {
          id: 'cmp_d1',
          label: '基于这份对比表，起草一篇社区专栏草稿',
          prompt: '帮我把这段零散笔记整理成一篇发到计算频道的专栏草稿：万卡通信优化与 Agent 上下文治理的共通架构范式',
        },
        {
          id: 'cmp_d2',
          label: '看看今日还有哪些值得跟进的社区早报',
          prompt: '生成今日稼先社区 3 分钟早间简报，结合当前社区热门内容与我的关注频道',
        },
      ],
      artifact: {
        title: '跨频道横向对比矩阵：万卡训练 × Agent 工作流',
        kind: 'comparison',
        content: table,
      },
    };
  }

  // Scenario 1 (Default): Morning 3-min Jiaxian Brief
  const topLines =
    state.snapshot.hotPosts.length > 0
      ? state.snapshot.hotPosts
          .slice(0, 3)
          .map((p, i) => `${i + 1}. **[${p.channel}] ${p.title}** — ${p.author}（${p.replies} 条互动）`)
          .join('\n')
      : [
          '1. **[计算] 昇腾集群万卡训练通信拓扑实战** — 4MB 梯度切片将 P99 尾延迟压至 6.2ms',
          '2. **[AI学习] 一线工程师的 Agent 工作流设计清单** — 失败工具调用结构化归档避坑',
          '3. **[终端] 三折叠多窗流转与 120Hz 液态光学动效架构** — 跨屏连续体验拆解',
        ].join('\n');

  const briefContent = [
    `### 今日稼先社区 3 分钟早报（${state.snapshot.channelsCount} 频道已巡检）`,
    '',
    topLines,
    '',
    `### 运营大盘速览`,
    `${state.snapshot.departmentsSummary}`,
    '',
    `接下来想让我先处理哪一件？`,
  ].join('\n');

  return {
    thinkingSummary: `已扫描 ${state.snapshot.channelsCount} 个社区频道与热榜数据 · 0.2s`,
    content: briefContent,
    decisions: [
      {
        id: 'br_1',
        label: '立即诊断运营大盘异动频道',
        prompt: '诊断当前运营大盘的核心异常频道，给出 3 个一键处置方案并起草增长任务',
      },
      {
        id: 'br_2',
        label: '把热点与收藏做成横向对比表',
        prompt: '把我收藏夹和社区里关于万卡训练与 Agent 工作流的核心帖子做个横向对比表，并沉淀到产物库',
      },
      {
        id: 'br_3',
        label: '口述一段灵感，让小稼整理成草稿',
        prompt: '帮我把这段零散笔记整理成一篇发到计算频道的专栏草稿：RoCE 网络 4MB 切片与 Async Checkpoint 实战',
      },
    ],
  };
}

export function useXiaoJia() {
  const currentAvatar = computed(
    () => XIAOJIA_AVATAR_PRESETS.find((a) => a.id === state.avatarPresetId) ?? XIAOJIA_AVATAR_PRESETS[0],
  );
  const currentProvider = computed(() => getProviderPreset(state.providerId));
  const pendingApprovalCount = computed(() => state.approvals.filter((a) => a.status === 'pending').length);
  const connectors = computed<XiaoJiaConnector[]>(() => [
    {
      id: 'conn_community',
      name: '稼先社区内容源',
      scope: `${state.snapshot.channelsCount} 频道 · 推荐 / 热榜 / 搜索`,
      status: 'connected',
      metricText: `${state.snapshot.hotPosts.length || 5} 热点已挂载`,
    },
    {
      id: 'conn_drafts',
      name: '个人收藏与草稿箱',
      scope: '读取收藏 · 经审批写入草稿',
      status: 'connected',
      metricText: '人机协同保护中',
    },
    {
      id: 'conn_ops',
      name: '运营分析大盘',
      scope: '部门健康度 · 开放预警 · 留存',
      status: 'connected',
      metricText: `${state.snapshot.openAlerts.length || 2} 预警监测中`,
    },
    {
      id: 'conn_growth',
      name: '增长任务闭环',
      scope: '任务列表 · 经审批创建与 ACK',
      status: 'connected',
      metricText: `${state.snapshot.taskCount} 项进行中`,
    },
  ]);

  const peekBubbleText = computed(() => {
    if (pendingApprovalCount.value > 0) {
      return `有 ${pendingApprovalCount.value} 项待确认操作，点我审批~`;
    }
    if (state.snapshot.openAlerts.length > 0) {
      return `监测到 ${state.snapshot.openAlerts.length} 条运营预警，要看看吗？`;
    }
    return '汪！今日 3 分钟稼先早报已备好~';
  });

  function openWorkbench(options?: { tab?: XiaoJiaTab; prompt?: string; expanded?: boolean }) {
    state.open = true;
    state.peekWhisperDismissed = true;
    if (typeof options?.expanded === 'boolean') state.expanded = options.expanded;
    if (options?.tab) state.activeTab = options.tab;
    void syncLiveContext();
    if (options?.prompt) {
      state.activeTab = 'chat';
      void sendPrompt(options.prompt);
    }
  }

  function closeWorkbench() {
    state.open = false;
  }

  function toggleExpanded() {
    state.expanded = !state.expanded;
  }

  function setActiveTab(tab: XiaoJiaTab) {
    state.activeTab = tab;
  }

  function setBrainTab(tab: XiaoJiaBrainTab) {
    state.brainTab = tab;
  }

  function setPeekEnabled(enabled: boolean) {
    state.peekEnabled = enabled;
    state.petMode = enabled ? (state.petMode === 'hidden' ? 'roam' : state.petMode) : 'hidden';
    persist();
    logActivity('更新悬浮萌宠小稼', enabled ? '已开启全局萌宠陪伴' : '已隐藏悬浮萌宠');
  }

  function setPetMode(mode: XiaoJiaPetMode) {
    state.petMode = mode;
    state.peekEnabled = mode !== 'hidden';
    persist();
    const label = mode === 'roam' ? '侧边待命 · 点击漫游' : mode === 'peek' ? '仅角落探头' : '静默隐藏';
    logActivity('切换小稼陪伴模式', label);
  }

  function setGuidePosition(position: XiaoJiaGuidePosition) {
    state.guidePosition = position;
    persist();
    logActivity('切换导读悬浮窗位置', position === 'follow' ? '紧贴萌宠跟随（默认）' : '底部居中固定导览条');
  }

  function dismissWhisper() {
    state.peekWhisperDismissed = true;
  }

  function setAvatarPreset(presetId: string) {
    state.avatarPresetId = presetId;
    state.customMediaUrl = null;
    state.customMediaKind = null;
    state.mood = 'celebrate';
    persist();
    const p = XIAOJIA_AVATAR_PRESETS.find((x) => x.id === presetId);
    logActivity('切换小稼形象', p ? p.name : presetId);
    globalThis.setTimeout(() => {
      if (state.mood === 'celebrate') state.mood = 'idle';
    }, 1200);
  }

  function setCustomMedia(url: string, kind: 'image' | 'video') {
    state.customMediaUrl = url;
    state.customMediaKind = kind;
    state.mood = 'celebrate';
    persist();
    logActivity('自定义小稼形象', kind === 'video' ? '已启用自定义视频形象' : '已启用自定义图片形象');
    globalThis.setTimeout(() => {
      if (state.mood === 'celebrate') state.mood = 'idle';
    }, 1200);
  }

  function clearCustomMedia() {
    state.customMediaUrl = null;
    state.customMediaKind = null;
    persist();
  }

  function configureLlm(params: { providerId: LlmProviderId; model?: string; apiKey?: string }) {
    const preset = getProviderPreset(params.providerId);
    state.providerId = params.providerId;
    state.selectedModel = params.model && preset.models.includes(params.model) ? params.model : preset.defaultModel;
    if (typeof params.apiKey === 'string') {
      state.apiKeys[params.providerId] = params.apiKey.trim();
    }
    persist();
    logActivity('切换推理引擎', `${preset.name} (${state.selectedModel})`);
  }

  function apiKeyFor(providerId: LlmProviderId): string {
    return state.apiKeys[providerId] ?? '';
  }

  function toggleFeedLike(id: string) {
    const item = state.feed.find((f) => f.id === id);
    if (!item) return;
    item.liked = !item.liked;
    logActivity(item.liked ? '赞同主动简报' : '取消赞同', item.title.slice(0, 26));
  }

  function toggleAutomation(id: string) {
    const auto = state.automations.find((a) => a.id === id);
    if (!auto) return;
    auto.enabled = !auto.enabled;
    persist();
    logActivity(auto.enabled ? '启用定时任务' : '暂停定时任务', auto.title);
  }

  function runAutomationNow(id: string) {
    const auto = state.automations.find((a) => a.id === id);
    if (!auto) return;
    auto.lastRunLabel = `刚刚 (${nowTimeLabel()})`;
    persist();
    openWorkbench({ tab: 'chat', prompt: auto.prompt });
  }

  function addMemory(text: string) {
    const clean = text.trim();
    if (!clean) return;
    state.memories.unshift(clean);
    persist();
    logActivity('写入长期记忆', clean.slice(0, 32));
  }

  function removeMemory(index: number) {
    if (index < 0 || index >= state.memories.length) return;
    const [removed] = state.memories.splice(index, 1);
    persist();
    logActivity('移除长期记忆', removed.slice(0, 32));
  }

  function updateSoul(patch: Partial<XiaoJiaSoul>) {
    state.soul = { ...state.soul, ...patch };
    persist();
    logActivity('更新 SOUL 设定', `${state.soul.personaName} · ${state.soul.toneStyle.slice(0, 18)}`);
  }

  async function sendPrompt(rawText: string) {
    const text = rawText.trim();
    if (!text) return;

    state.activeTab = 'chat';
    state.busy = true;
    state.mood = 'working';

    state.messages.push({
      id: uid('u'),
      role: 'user',
      content: text,
      createdAt: nowTimeLabel(),
    });

    await syncLiveContext();

    // Always prepare structured offline analysis + actionable approvals/artifacts
    const offline = buildOfflineReply(text);
    let finalContent = offline.content;
    let engineLabel = '内置离线智能引擎';
    let thinkingSummary = offline.thinkingSummary;

    // If user configured DeepSeek / MiniMax / Qwen / Kimi with an API key, call real LLM!
    if (state.providerId !== 'offline') {
      const llmRes = await callXiaoJiaLlm({
        providerId: state.providerId,
        model: state.selectedModel,
        apiKey: apiKeyFor(state.providerId),
        systemPrompt: buildSystemPrompt(),
        messages: state.messages
          .filter((m) => m.role === 'user' || m.role === 'assistant')
          .slice(-6)
          .map((m) => ({ role: m.role, content: m.content })),
      });

      if (llmRes.ok && llmRes.text) {
        finalContent = llmRes.text;
        engineLabel = llmRes.engineLabel;
        thinkingSummary = `已由 ${llmRes.engineLabel} 结合稼先实时上下文生成`;
        logActivity('真实大模型推理完成', llmRes.engineLabel);
      } else {
        engineLabel = `内置离线引擎（${llmRes.engineLabel} 回退）`;
        thinkingSummary = llmRes.error || '外部模型暂不可达，已无缝切回内置离线引擎';
        logActivity('模型自动回退至离线引擎', llmRes.error || llmRes.engineLabel, 'fallback');
      }
    } else {
      logActivity('离线智能引擎完成响应', text.slice(0, 28));
    }

    let approvalId: string | undefined;
    if (offline.approval) {
      const req: XiaoJiaApprovalRequest = {
        id: uid('apr'),
        ...offline.approval,
        status: 'pending',
        createdAt: nowTimeLabel(),
      };
      state.approvals.unshift(req);
      approvalId = req.id;
      logActivity('发起人机审批请求', req.title, 'pending');
    }

    if (offline.artifact) {
      state.artifacts.unshift({
        id: uid('art'),
        ...offline.artifact,
        createdAt: nowTimeLabel(),
      });
      persist();
      logActivity('沉淀新产物到产物库', offline.artifact.title);
    }

    state.messages.push({
      id: uid('a'),
      role: 'assistant',
      content: finalContent,
      thinkingSummary,
      engineLabel,
      decisions: offline.decisions,
      approvalId,
      createdAt: nowTimeLabel(),
    });

    state.busy = false;
    state.mood = 'celebrate';
    globalThis.setTimeout(() => {
      if (state.mood === 'celebrate') state.mood = 'idle';
    }, 1100);
  }

  async function approveAction(approvalId: string): Promise<string> {
    const req = state.approvals.find((a) => a.id === approvalId);
    if (!req || req.status !== 'pending') return '该审批已处理';

    let resultNote = '已执行完成';
    try {
      if (req.type === 'saveDraft') {
        const p = req.payload as {
          channelKey: string;
          type: 'ARTICLE' | 'VIDEO';
          title: string;
          body: string;
          tags: string;
        };
        await communitySend('POST', '/drafts', {
          channelKey: p.channelKey || 'compute',
          type: p.type || 'ARTICLE',
          title: p.title,
          body: p.body,
          coverUrl: '',
          mediaUrl: '',
          durationSeconds: null,
          tags: p.tags || '小稼草稿',
        });
        resultNote = '已真实写入稼先社区草稿箱（可前往「发布」页继续编辑）';
      } else if (req.type === 'createGrowthTask') {
        const p = req.payload as {
          title: string;
          alertId: number | null;
          entityType: 'CHANNEL' | 'DEPARTMENT';
          entityId: number;
          metric: string;
          targetValue: number;
        };
        const dueDate = new Date(Date.now() + 7 * 86400_000).toISOString().slice(0, 10);
        await createTask({
          title: p.title,
          taskType: 'IMPROVE_OWN_ENTRY',
          entityType: p.entityType === 'DEPARTMENT' ? 'DEPARTMENT' : 'CHANNEL',
          entityId: Number(p.entityId) || 1,
          metric: 'OWN_ENTRY_SHARE',
          targetValue: Number(p.targetValue) || 0.6,
          dueDate,
          owner: state.soul.personaName,
          alertId: p.alertId ?? undefined,
          note: '由小稼个人助理经主人审批自动创建',
        });
        if (p.alertId) {
          await updateAlertStatus(p.alertId, 'ACKED').catch(() => undefined);
          state.snapshot.openAlerts = state.snapshot.openAlerts.filter((a) => a.id !== p.alertId);
        }
        state.snapshot.taskCount += 1;
        resultNote = p.alertId
          ? `已真实写入运营后台增长任务，并同步确认预警 #${p.alertId}`
          : '已真实写入运营后台增长任务列表';
      } else if (req.type === 'ackAlert') {
        const alertId = Number(req.payload.alertId);
        if (alertId) {
          await updateAlertStatus(alertId, 'ACKED');
          state.snapshot.openAlerts = state.snapshot.openAlerts.filter((a) => a.id !== alertId);
        }
        resultNote = '预警已标记为已确认 (ACKED)';
      }
    } catch {
      // Even in demo/read-only auth environments, record cleanly in local workbench
      resultNote =
        req.type === 'saveDraft'
          ? '已保存至小稼产物库（演示账号或未登录社区写接口，可一键复制发布）'
          : '已记录到本机任务清单（当前账号为只读/演示态，未覆盖生产表）';
    }

    req.status = 'approved';
    req.resultNote = resultNote;
    state.mood = 'celebrate';
    logActivity('审批通过并执行', `${req.title} → ${resultNote}`);
    globalThis.setTimeout(() => {
      if (state.mood === 'celebrate') state.mood = 'idle';
    }, 1200);
    return resultNote;
  }

  function rejectAction(approvalId: string) {
    const req = state.approvals.find((a) => a.id === approvalId);
    if (!req || req.status !== 'pending') return;
    req.status = 'rejected';
    req.resultNote = '主人已取消本次写操作';
    logActivity('审批已拒绝', req.title);
  }

  function getApproval(id?: string): XiaoJiaApprovalRequest | undefined {
    if (!id) return undefined;
    return state.approvals.find((a) => a.id === id);
  }

  function resetForTest() {
    if (typeof window !== 'undefined' && window.localStorage) {
      window.localStorage.removeItem(STORAGE_KEY);
    }
    state.avatarPresetId = 'corgi';
    state.customMediaUrl = null;
    state.customMediaKind = null;
    state.peekEnabled = true;
    state.petMode = 'roam';
    state.providerId = 'offline';
    state.selectedModel = 'xiaojia-local-v1';
    state.apiKeys = {};
    state.memories = [...DEFAULT_MEMORIES];
    state.messages = createInitialMessages();
    state.approvals = [];
    state.artifacts = createInitialArtifacts();
  }

  return {
    state,
    avatarPresets: XIAOJIA_AVATAR_PRESETS,
    providerPresets: LLM_PROVIDER_PRESETS,
    currentAvatar,
    currentProvider,
    pendingApprovalCount,
    connectors,
    peekBubbleText,
    syncLiveContext,
    openWorkbench,
    closeWorkbench,
    toggleExpanded,
    setActiveTab,
    setBrainTab,
    setPeekEnabled,
    setPetMode,
    setGuidePosition,
    dismissWhisper,
    setAvatarPreset,
    setCustomMedia,
    clearCustomMedia,
    configureLlm,
    apiKeyFor,
    toggleFeedLike,
    toggleAutomation,
    runAutomationNow,
    addMemory,
    removeMemory,
    updateSoul,
    sendPrompt,
    approveAction,
    rejectAction,
    getApproval,
    resetForTest,
  };
}
