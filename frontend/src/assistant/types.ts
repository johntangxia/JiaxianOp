export type XiaoJiaMood = 'idle' | 'peek' | 'listening' | 'working' | 'celebrate';

export type XiaoJiaAction = 'idle' | 'run' | 'happy' | 'peek' | 'think';

export type XiaoJiaPetMode = 'roam' | 'peek' | 'hidden';

export type XiaoJiaGuidePosition = 'follow' | 'dock';

export type XiaoJiaTab = 'feed' | 'chat' | 'skills' | 'brain';

export type XiaoJiaBrainTab = 'trace' | 'approvals' | 'schedule' | 'soul' | 'artifacts';

export interface XiaoJiaAvatarPreset {
  id: string;
  name: string;
  subtitle: string;
  imageUrl: string | null;
  spriteBase?: string;
  accentColor: string;
}

export const XIAOJIA_AVATAR_PRESETS: XiaoJiaAvatarPreset[] = [
  {
    id: 'corgi',
    name: '柯基·小橘',
    subtitle: '活力探头陪伴 · 5 态透明动图',
    imageUrl: '/xiaojia/corgi.png',
    spriteBase: '/xiaojia/sprites/corgi',
    accentColor: '#FF9500',
  },
  {
    id: 'panda',
    name: '熊猫·团子',
    subtitle: '国宝治愈系 · 5 态透明动图',
    imageUrl: '/xiaojia/panda.png',
    spriteBase: '/xiaojia/sprites/panda',
    accentColor: '#34C759',
  },
  {
    id: 'mint_mate',
    name: '薄荷毛球·Mate',
    subtitle: '清新毛绒 · 5 态透明动图',
    imageUrl: '/xiaojia/mint_mate.png',
    spriteBase: '/xiaojia/sprites/mint_mate',
    accentColor: '#30B0C7',
  },
  {
    id: 'geek_pura',
    name: '深蓝极客·Pura',
    subtitle: '代码专家 · 5 态透明动图',
    imageUrl: '/xiaojia/geek_pura.png',
    spriteBase: '/xiaojia/sprites/geek_pura',
    accentColor: '#007AFF',
  },
  {
    id: 'cream_mate',
    name: '奶白小绒·Mate',
    subtitle: '温柔写手 · 5 态透明动图',
    imageUrl: '/xiaojia/cream_mate.png',
    spriteBase: '/xiaojia/sprites/cream_mate',
    accentColor: '#FF6B8B',
  },
  {
    id: 'cat',
    name: '奶牛猫·米粒',
    subtitle: '敏锐巡检 · 5 态透明动图',
    imageUrl: '/xiaojia/cat.png',
    spriteBase: '/xiaojia/sprites/cat',
    accentColor: '#5856D6',
  },
  {
    id: 'box_pura',
    name: '酷酷快递盒·Pura',
    subtitle: '极简效率 · 5 态透明动图',
    imageUrl: '/xiaojia/box_pura.png',
    spriteBase: '/xiaojia/sprites/box_pura',
    accentColor: '#B8763C',
  },
  {
    id: 'pineapple',
    name: '菠萝仔·Pura',
    subtitle: '元气创意 · 5 态透明动图',
    imageUrl: '/xiaojia/pineapple.png',
    spriteBase: '/xiaojia/sprites/pineapple',
    accentColor: '#FF8A3D',
  },
  {
    id: 'crystal',
    name: '液态晶球·iOS 27',
    subtitle: '极简苹果美学 · 无干扰',
    imageUrl: null,
    accentColor: '#007AFF',
  },
];

export type LlmProviderId = 'offline' | 'deepseek' | 'minimax' | 'qwen' | 'kimi';

export interface LlmProviderPreset {
  id: LlmProviderId;
  name: string;
  tagline: string;
  baseUrl: string;
  models: string[];
  defaultModel: string;
  requiresKey: boolean;
  keyHint: string;
}

export const LLM_PROVIDER_PRESETS: LlmProviderPreset[] = [
  {
    id: 'offline',
    name: '内置离线智能引擎',
    tagline: '零配置即用 · 实时读取稼先社区与运营大盘数据',
    baseUrl: '',
    models: ['xiaojia-local-v1'],
    defaultModel: 'xiaojia-local-v1',
    requiresKey: false,
    keyHint: '',
  },
  {
    id: 'deepseek',
    name: 'DeepSeek',
    tagline: '高性价比深度推理与技术总结',
    baseUrl: 'https://api.deepseek.com/v1',
    models: ['deepseek-chat', 'deepseek-reasoner'],
    defaultModel: 'deepseek-chat',
    requiresKey: true,
    keyHint: 'sk-...',
  },
  {
    id: 'minimax',
    name: 'MiniMax',
    tagline: '中文对话自然、长文润色细腻',
    baseUrl: 'https://api.minimax.chat/v1',
    models: ['MiniMax-Text-01', 'MiniMax-M1', 'abab6.5s-chat'],
    defaultModel: 'MiniMax-Text-01',
    requiresKey: true,
    keyHint: 'eyJ... 或 sk-...',
  },
  {
    id: 'qwen',
    name: 'Qwen（通义千问）',
    tagline: '阿里云百炼 · 架构分析与企业知识问答',
    baseUrl: 'https://dashscope.aliyuncs.com/compatible-mode/v1',
    models: ['qwen-plus', 'qwen-max', 'qwen-turbo'],
    defaultModel: 'qwen-plus',
    requiresKey: true,
    keyHint: 'sk-...',
  },
  {
    id: 'kimi',
    name: 'Kimi（月之暗面）',
    tagline: '超长上下文多帖对比与收藏研读',
    baseUrl: 'https://api.moonshot.cn/v1',
    models: ['kimi-k2-0711-preview', 'moonshot-v1-32k', 'moonshot-v1-8k'],
    defaultModel: 'kimi-k2-0711-preview',
    requiresKey: true,
    keyHint: 'sk-...',
  },
];

export interface XiaoJiaFeedItem {
  id: string;
  badge: string;
  title: string;
  summary: string;
  timeLabel: string;
  primaryLabel: string;
  primaryPrompt: string;
  secondaryPrompt: string;
  liked: boolean;
  tone: 'blue' | 'orange' | 'green';
}

export interface XiaoJiaDecisionOption {
  id: string;
  label: string;
  prompt: string;
}

export type XiaoJiaApprovalType = 'saveDraft' | 'createGrowthTask' | 'ackAlert';
export type XiaoJiaApprovalStatus = 'pending' | 'approved' | 'rejected';

export interface XiaoJiaApprovalRequest {
  id: string;
  type: XiaoJiaApprovalType;
  title: string;
  targetSummary: string;
  payload: Record<string, unknown>;
  status: XiaoJiaApprovalStatus;
  createdAt: string;
  resultNote?: string;
}

export interface XiaoJiaMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  thinkingSummary?: string;
  engineLabel?: string;
  decisions?: XiaoJiaDecisionOption[];
  approvalId?: string;
  createdAt: string;
}

export interface XiaoJiaSkill {
  id: string;
  name: string;
  category: string;
  summary: string;
  prompt: string;
  enabled: boolean;
}

export interface XiaoJiaConnector {
  id: string;
  name: string;
  scope: string;
  status: 'connected' | 'ready';
  metricText: string;
}

export interface XiaoJiaAutomation {
  id: string;
  title: string;
  scheduleLabel: string;
  description: string;
  prompt: string;
  enabled: boolean;
  lastRunLabel?: string;
}

export interface XiaoJiaArtifact {
  id: string;
  title: string;
  kind: 'brief' | 'comparison' | 'draft' | 'diagnosis';
  createdAt: string;
  content: string;
}

export interface XiaoJiaActivityLog {
  id: string;
  action: string;
  detail: string;
  timeLabel: string;
  status: 'ok' | 'pending' | 'fallback';
}

export interface XiaoJiaGoal {
  id: string;
  title: string;
  progress: number;
  statusLabel: string;
}

export interface XiaoJiaSoul {
  personaName: string;
  roleTitle: string;
  toneStyle: string;
  focusChannels: string[];
  guardrailNote: string;
}
