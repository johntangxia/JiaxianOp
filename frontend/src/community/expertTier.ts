import { ref } from 'vue';

export type ExpertTier = 'diamond' | 'gold' | 'silver';

export interface ExpertTierInfo {
  tier: ExpertTier;
  points: number;
  label: string;
  shortLabel: string;
  percentile: string;
  nextTierLabel: string | null;
  nextTierPoints: number | null;
  progressPct: number;
  perks: string;
}

const STORAGE_KEY = 'jiaxian.viewerDemoTier';

function loadInitialDemoTier(): ExpertTier {
  try {
    const saved = window.localStorage.getItem(STORAGE_KEY);
    if (saved === 'diamond' || saved === 'gold' || saved === 'silver') return saved;
  } catch {
    // ignore storage errors in restricted environments
  }
  return 'diamond';
}

/** Reactive demo tier override for current viewer (林致远) so user can preview all 3 tiers live. */
export const viewerDemoTier = ref<ExpertTier>(loadInitialDemoTier());

export function setViewerDemoTier(tier: ExpertTier) {
  viewerDemoTier.value = tier;
  try {
    window.localStorage.setItem(STORAGE_KEY, tier);
  } catch {
    // ignore
  }
}

export const DEMO_TIER_POINTS: Record<ExpertTier, number> = {
  diamond: 18640,
  gold: 9820,
  silver: 3460,
};

// Realistic, seniority-matched expert point registry:
// ~1/3 of accounts (< 1,000 pts) are intentionally unranked (no ring/badge) to preserve tier prestige.
const EXPERT_POINTS: Record<string, number> = {
  // Organizations & Official Columns (7: 3 Diamond, 2 Gold, 1 Silver, 1 Unranked)
  '能源 × 昇腾 × 光网联合专班': 24800,
  '昇腾超节点架构堂': 22600,
  '诺亚方舟·大模型前沿': 21900,
  '华为云·CloudMatrix': 12800,
  '乾崑智驾×鸿蒙座舱': 9600,
  '数字能源·光储实验室': 3800,
  '光网FTTR全光视界': 720,

  // Diamond (>= 15,000) — Top Chief Architects, Fellows & Overseas Lab Directors (11)
  '周明远': 19420,
  'Dr. Lukas Weber': 19150,
  'Dr. Weber': 19150,
  '林致远': 18640,
  '方知行': 18210,
  '陈景行': 17850,
  'Dr. Elena Rostova': 17460,
  '苏婉清': 16920,
  '贺明诚': 16580,
  '钱景行': 16320,
  '谢清川': 15840,

  // Gold (5,000 - 14,999) — Senior Principal Engineers & Domain Specialists (14)
  '顾长风': 13150,
  '沈知微': 12480,
  '沈怀瑾': 11620,
  '宋文澜': 11200,
  '姜守正': 10840,
  '赵凌云': 10490,
  '丁一鸣': 9820,
  '梁思齐': 9420,
  '高远帆': 9180,
  '林书瑶': 8960,
  '沈知行': 8650,
  '段明哲': 8220,
  '潘启明': 7850,
  '冯越洋': 7440,

  // Silver (1,000 - 4,999) — Experienced Contributors (12)
  '程远山': 4120,
  '唐致远': 3850,
  '孙致和': 3620,
  '曹清源': 3480,
  '魏明朗': 3290,
  '郑开元': 2940,
  '叶清源': 2750,
  '陈志远': 2540,
  '谢明川': 2360,
  '陆知微': 2180,
  '何景澄': 1920,
  '苏砚白': 1640,

  // Unranked (< 1,000 — exactly ~1/3 of all experts, NO tier ring or badge!) (20)
  '陆星河': 680,
  '许清晏': 740,
  '季安宁': 620,
  '林知夏': 810,
  '叶晨光': 590,
  '徐子墨': 650,
  '杜若衡': 520,
  '罗嘉木': 780,
  '胡明澈': 460,
  '袁致宁': 640,
  '韩思远': 590,
  '周明轩': 740,
  '林远舟': 520,
  '沈沐风': 680,
  '温景明': 490,
  '赵景行': 780,
  '顾清扬': 540,
  '齐衡远': 610,
  '程砚秋': 760,
  '许嘉宁': 520,
};

function hashStr(s: string): number {
  let h = 2166136261;
  for (let i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

export function isOrgAccountName(rawName: string): boolean {
  const n = (rawName || '').trim();
  if (!n) return false;
  if (n.includes('×')) return true;
  if (/^[\u4e00-\u9fa5]{2,3}\s+·\s+/.test(n)) return false;
  if (/(院|堂|联盟|工坊|实验室|视界|社|坊|室|联席|小组|组|部|营|前沿|架构|观察|一线|CloudMatrix|研究|专班)$/.test(n)) return true;
  if (/·/.test(n) && !/\s+·\s+/.test(n)) return true;
  return false;
}

export function tierInfoFromPoints(points: number, isOrg = false): ExpertTierInfo {
  const suffix = isOrg ? '机构' : '专家';
  if (points >= 15000) {
    return {
      tier: 'diamond',
      points,
      label: `钻石${suffix}`,
      shortLabel: '钻石',
      percentile: '全站 Top 1%',
      nextTierLabel: null,
      nextTierPoints: null,
      progressPct: 100,
      perks: isOrg
        ? '官方旗舰技术专班 · 跨产业权威认证 · 巅峰殿堂光学铭牌'
        : '跨产业技术评审席位 · 巅峰殿堂光学铭牌 · 提案优先直通',
    };
  }
  if (points >= 5000) {
    const pct = Math.min(99, Math.round(((points - 5000) / 10000) * 100));
    return {
      tier: 'gold',
      points,
      label: `黄金${suffix}`,
      shortLabel: '黄金',
      percentile: '全站 Top 8%',
      nextTierLabel: `钻石${suffix}`,
      nextTierPoints: 15000,
      progressPct: pct,
      perks: isOrg
        ? '核心技术实验室认证 · 香槟金缎面铭牌 · 专题联合发布权重'
        : '领域核心评审权限 · 香槟金缎面铭牌 · 跨界圆桌优先受邀',
    };
  }
  const pct = Math.min(99, Math.max(8, Math.round(((points - 1000) / 4000) * 100)));
  return {
    tier: 'silver',
    points,
    label: `白银${suffix}`,
    shortLabel: '白银',
    percentile: '全站 Top 25%',
    nextTierLabel: `黄金${suffix}`,
    nextTierPoints: 5000,
    progressPct: pct,
    perks: isOrg
      ? '认证技术专栏 · 铂银拉丝铭牌 · 社区共创积分加速'
      : '专业技术贡献认证 · 铂银拉丝铭牌 · 社区共创积分加速',
  };
}

export function resolveExpertTier(rawName: string): ExpertTierInfo | null {
  const clean = (rawName || '').replace(/（我）|\(我\)/g, '').trim();
  if (!clean) return null;
  const org = isOrgAccountName(clean);

  // Viewer reactive demo override for 林致远
  if (!org && clean.startsWith('林致远')) {
    return tierInfoFromPoints(DEMO_TIER_POINTS[viewerDemoTier.value], false);
  }

  let points = EXPERT_POINTS[clean];
  if (points === undefined && clean.includes('×') && clean.includes('·')) {
    const right = clean.split('·').pop()?.trim() || '';
    points = EXPERT_POINTS[right];
  }
  if (points === undefined && clean.includes('·')) {
    const left = clean.split('·')[0]!.trim();
    points = EXPERT_POINTS[left];
  }
  if (points === undefined) {
    for (const [k, v] of Object.entries(EXPERT_POINTS)) {
      if (clean.includes(k)) {
        points = v;
        break;
      }
    }
  }
  if (points === undefined) {
    const h = hashStr(clean) % 100;
    if (h < 34) return null; // ~1/3 unranked
    if (h < 50) points = 15200 + (hashStr(clean + 'p') % 4500);
    else if (h < 76) points = 5400 + (hashStr(clean + 'p') % 8800);
    else points = 1400 + (hashStr(clean + 'p') % 3200);
  }
  if (points < 1000) return null;
  return tierInfoFromPoints(points, org);
}
