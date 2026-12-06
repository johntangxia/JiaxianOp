export interface PetPersona {
  id: string;
  badge: string;
  ctaLabel: string;
  accentHex: string;
  softBg: string;
  borderGlow: string;
  playLines: string[];
  floorLines: string[];
  peekLines: string[];
  onCardLine: (cardTitle: string) => string;
  promptForCard: (cardTitle: string) => string;
}

export const PET_PERSONAS: Record<string, PetPersona> = {
  corgi: {
    id: 'corgi',
    badge: '🐾',
    ctaLabel: '摸头聊两句',
    accentHex: '#FF9500',
    softBg: 'rgba(255, 250, 242, 0.94)',
    borderGlow: 'rgba(255, 149, 0, 0.34)',
    playLines: [
      '汪呜～刚叼住大骨头，主人快来摸摸头！',
      '哒哒哒～本汪在房间里巡完 28 频道啦！',
      '嘿咻！跳过来陪你一起看数据～',
    ],
    floorLines: [
      '汪！地板好舒服，点我看看今日 3 分钟早报～',
      '本汪刚发现一条新动态，要听我汇报吗？',
    ],
    peekLines: [
      '歪头偷看主人工作… 需要小橘帮忙吗汪？',
      '扒在门框边等你呢，点我跳出来陪你！',
    ],
    onCardLine: (t) => `汪！踩在「${t}」上帮主人盯着呢，要聊聊吗？`,
    promptForCard: (t) => `帮我结合「${t}」这块核心数据或内容，做个快速诊断与行动建议`,
  },
  panda: {
    id: 'panda',
    badge: '🍎',
    ctaLabel: '找团子干活',
    accentHex: '#34C759',
    softBg: 'rgba(244, 253, 246, 0.94)',
    borderGlow: 'rgba(52, 199, 89, 0.32)',
    playLines: [
      '咔嚓啃口大苹果🍎… 主人别太累，重点团子理好啦～',
      '慢悠悠四脚爬过来陪你看看板～',
      '竹篮里装满了今日精华早报，分你一半！',
    ],
    floorLines: [
      '抱好竹篮坐稳啦，随时喊团子读长文哦～',
      '慢慢看别着急，复杂指标团子帮你拆解。',
    ],
    peekLines: [
      '探出毛茸茸的小脑袋… 主人要吃口苹果休息下吗？',
      '团子在边边乖乖候命呢～',
    ],
    onCardLine: (t) => `咔嚓🍎 坐上「${t}」啦，要团子帮你拆解这里吗？`,
    promptForCard: (t) => `帮我用通俗清晰的结构拆解「${t}」的重点与可落地建议`,
  },
  cat: {
    id: 'cat',
    badge: '🎾',
    ctaLabel: '叫米粒查查',
    accentHex: '#7B61FF',
    softBg: 'rgba(248, 245, 255, 0.94)',
    borderGlow: 'rgba(123, 97, 255, 0.32)',
    playLines: [
      '喵呜～刚拍完小网球🎾，顺手抓了个频道小异动！',
      '才不是特意跳过来找你呢喵，点我聊聊嘛～',
      '一跃落地！本喵眼神尖得很，数据细节逃不掉～',
    ],
    floorLines: [
      '舔舔爪子… 要不要本喵帮你做个多帖横向对比？',
      '喵～收藏夹里那几篇硬核文章该复活啦！',
    ],
    peekLines: [
      '猫耳雷达锁定中… 偷偷瞄一眼主人在看啥喵～',
      '从门缝里钻出来啦，戳我一下我就跳过去！',
    ],
    onCardLine: (t) => `喵～跳上「${t}」巡视一圈，要本喵深挖这里吗？`,
    promptForCard: (t) => `帮我敏锐诊断「${t}」背后的核心亮点或潜在异动`,
  },
  box_pura: {
    id: 'box_pura',
    badge: '📦',
    ctaLabel: '开箱找秘籍',
    accentHex: '#B8763C',
    softBg: 'rgba(255, 249, 242, 0.94)',
    borderGlow: 'rgba(184, 118, 60, 0.34)',
    playLines: [
      '[拆箱警告📦] 翻个身翘起小黑腿，等你来翻牌～',
      '别晃盒子啦，里面装满社区运营秘籍呢！',
      '使命必达！小黑腿一路狂奔到位～',
    ],
    floorLines: [
      '纸箱已摆正，随时开箱生成周报或对比矩阵。',
      '需要整理草稿吗？丢进盒子里 10 秒出稿！',
    ],
    peekLines: [
      '斜着露出半个纸箱盖… 暗中观察中📦',
      '叮咚，你的小稼快递已抵达门框边！',
    ],
    onCardLine: (t) => `📦 稳稳立在「${t}」顶上！要开箱分析这里吗？`,
    promptForCard: (t) => `帮我把「${t}」的关键指标与结论打包成结构化摘要`,
  },
  pineapple: {
    id: 'pineapple',
    badge: '🍍',
    ctaLabel: '和菠萝聊聊',
    accentHex: '#FF8A3D',
    softBg: 'rgba(255, 250, 243, 0.94)',
    borderGlow: 'rgba(255, 138, 61, 0.34)',
    playLines: [
      '嘣叽！Q 弹起跳占领高地啦🍍 今天热榜超甜哦～',
      '果冻弹性满格！要不要来点硬核选题灵感？',
      '蹦蹦跳跳串个门，主人今天状态超棒！',
    ],
    floorLines: [
      '菠萝果冻能量满满，点我一起刷今日精选～',
      '灵感来啦！可以把碎片笔记交给我写成专栏哦。',
    ],
    peekLines: [
      '露出绿油油的小菠萝叶冠偷看你🍍～',
      '点我一下，看我一蹦三尺高！',
    ],
    onCardLine: (t) => `嘣叽🍍 跳上「${t}」啦！这块内容要一起看看吗？`,
    promptForCard: (t) => `结合「${t}」给我提炼 3 个有创意的延伸洞察或选题方向`,
  },
  mint_mate: {
    id: 'mint_mate',
    badge: '✨',
    ctaLabel: '收下灵感星',
    accentHex: '#2FA47F',
    softBg: 'rgba(243, 253, 249, 0.94)',
    borderGlow: 'rgba(47, 164, 127, 0.32)',
    playLines: [
      '咻～抖抖薄荷毛掉了两颗灵感小星星✨ 快接住！',
      '踩着小蓝鞋哒哒跑来汇报今日热帖啦～',
      '清新元气上线！随时陪你探索 28 个频道～',
    ],
    floorLines: [
      '毛绒绒待机中✨ 点我开启今日 3 分钟简报～',
      '发现好几篇高赞技术帖，快来一起看！',
    ],
    peekLines: [
      '头顶小黄星先探出来打招呼啦✨',
      '在边边轻盈候场，随时喊我哟～',
    ],
    onCardLine: (t) => `✨ 落在「${t}」上啦，要我帮你提炼亮点吗？`,
    promptForCard: (t) => `帮我快速提炼「${t}」的核心要点与关联社区讨论`,
  },
  geek_pura: {
    id: 'geek_pura',
    badge: '👓',
    ctaLabel: '让极客拆解',
    accentHex: '#007AFF',
    softBg: 'rgba(243, 248, 255, 0.94)',
    borderGlow: 'rgba(0, 122, 255, 0.30)',
    playLines: [
      '扶扶圆框眼镜👓 代码与指标都扫描完毕，方案就绪！',
      '</> 捕获到高价值架构数据，随时展开对比～',
      '小黄靴快速移动就位，主人请下达指令！',
    ],
    floorLines: [
      '极客模式在线👓 擅长万卡架构对比与异动归因。',
      '想把零散笔记结构化成专栏？交给我吧！',
    ],
    peekLines: [
      '镜片反光👓 正在边缘暗中观察数据波动…',
      '发现异常指标随时喊我，秒出三套方案！',
    ],
    onCardLine: (t) => `👓 已扫描「${t}」，要极客蓝球帮你深度拆解吗？`,
    promptForCard: (t) => `从工程师与运营视角深度拆解「${t}」的根因与优化方案`,
  },
  cream_mate: {
    id: 'cream_mate',
    badge: '🌸',
    ctaLabel: '找小绒润色',
    accentHex: '#FF6B8B',
    softBg: 'rgba(255, 245, 248, 0.94)',
    borderGlow: 'rgba(255, 107, 139, 0.32)',
    playLines: [
      'Wink～软乎乎的专栏草稿随时可以找我润色哦🌸',
      '晃晃粉红小皮鞋跳过来陪你工作啦～',
      '今天也辛苦啦，让小绒帮你把信息整理得清清爽爽～',
    ],
    floorLines: [
      '奶呼呼地坐在角落等你🌸 点我一起看早报吧～',
      '有零散灵感可以直接口述给我整理成稿哦！',
    ],
    peekLines: [
      '轻轻探出小脑袋 Wink 一下🌸 需要帮忙吗？',
      '乖巧贴在边边不打扰你，点我就跳出来～',
    ],
    onCardLine: (t) => `🌸 轻轻坐在「${t}」上啦，要小绒帮你整理要点吗？`,
    promptForCard: (t) => `帮我把「${t}」的信息温和清晰地总结成易读简报`,
  },
  crystal: {
    id: 'crystal',
    badge: '✦',
    ctaLabel: '进入小稼',
    accentHex: '#007AFF',
    softBg: 'rgba(255, 255, 255, 0.92)',
    borderGlow: 'rgba(0, 122, 255, 0.28)',
    playLines: ['小稼液态晶球已就绪，随时响应你的提问。'],
    floorLines: ['小稼在线，点我查看今日社区与运营简报。'],
    peekLines: ['小稼在侧边候命，随时唤醒。'],
    onCardLine: (t) => `已定位「${t}」，点击即可展开智能分析。`,
    promptForCard: (t) => `分析「${t}」的核心数据与建议`,
  },
};

export function getPetPersona(id: string): PetPersona {
  return PET_PERSONAS[id] ?? PET_PERSONAS.corgi;
}
