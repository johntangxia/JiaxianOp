<script setup lang="ts">
import { computed, ref } from 'vue';
import { isOrgAccountName, resolveExpertTier } from '../../community/expertTier';

const props = withDefaults(defineProps<{
  name: string;
  channelKey?: string;
  size?: number;
  showTierRing?: boolean;
}>(), {
  channelKey: '',
  size: 26,
  showTierRing: true,
});

// 1-to-1 bespoke photorealistic portraits (56) & PBR 3D org emblems (7) = 63 unique avatars
const EXACT_AVATAR_MAP: Record<string, string> = {
  // --- Organizations & Joint Taskforces (7 PBR 3D emblems) ---
  '能源 × 昇腾 × 光网联合专班': 'org_joint_taskforce',
  '乾崑智驾×鸿蒙座舱': 'org_smartcar_cockpit',
  '光网FTTR全光视界': 'org_optical_fttr',
  '华为云·CloudMatrix': 'org_cloudmatrix',
  '数字能源·光储实验室': 'org_digital_power',
  '昇腾超节点架构堂': 'org_ascend_supernode',
  '诺亚方舟·大模型前沿': 'org_noah_ark',

  // --- Male Senior Experts & Architects (43) ---
  '林致远': 'lin_zhiyuan',
  '周明远': 'zhou_mingyuan',
  '陈景行': 'chen_jingxing',
  '顾长风': 'gu_changfeng',
  '贺明诚': 'he_mingcheng',
  '方知行': 'fang_zhixing',
  '程远山': 'cheng_yuanshan',
  '陆星河': 'lu_xinghe',
  '唐致远': 'tang_zhiyuan',
  '丁一鸣': 'ding_yiming',
  '冯越洋': 'feng_yueyang',
  '叶晨光': 'ye_chenguang',
  '姜守正': 'jiang_shouzheng',
  '孙致和': 'sun_zhihe',
  '徐子墨': 'xu_zimo',
  '曹清源': 'cao_qingyuan',
  '杜若衡': 'du_ruoheng',
  '梁思齐': 'liang_siqi',
  '潘启明': 'pan_qiming',
  '罗嘉木': 'luo_jiamu',
  '胡明澈': 'hu_mingche',
  '袁致宁': 'yuan_zhining',
  '谢清川': 'xie_qingchuan',
  '赵凌云': 'zhao_lingyun',
  '郑开元': 'zheng_kaiyuan',
  '钱景行': 'qian_jingxing',
  '高远帆': 'gao_yuanfan',
  '魏明朗': 'wei_minglang',
  '韩思远': 'han_siyuan',
  '何景澄': 'he_jingcheng',
  '叶清源': 'ye_qingyuan',
  '周明轩': 'zhou_mingxuan',
  '林远舟': 'lin_yuanzhou',
  '段明哲': 'duan_mingzhe',
  '沈沐风': 'shen_mufeng',
  '沈知行': 'shen_zhixing',
  '温景明': 'wen_jingming',
  '谢明川': 'xie_mingchuan',
  '赵景行': 'zhao_jingxing',
  '陈志远': 'chen_zhiyuan',
  '顾清扬': 'gu_qingyang',
  '齐衡远': 'qi_hengyuan',
  '苏砚白': 'su_yanbai',

  // --- European Overseas Lab Scientists (2) ---
  'Dr. Lukas Weber': 'dr_lukas_weber',
  'Dr. Weber': 'dr_lukas_weber',
  'Dr. Elena Rostova': 'dr_elena_rostova',

  // --- Female Senior Experts & Architects (11) ---
  '苏婉清': 'su_wanqing',
  '沈知微': 'shen_zhiwei',
  '林书瑶': 'lin_shuyao',
  '林知夏': 'lin_zhixia',
  '许清晏': 'xu_qingyan',
  '宋文澜': 'song_wenlan',
  '季安宁': 'ji_anning',
  '沈怀瑾': 'shen_huaijin',
  '程砚秋': 'cheng_yanqiu',
  '许嘉宁': 'xu_jianing',
  '陆知微': 'lu_zhiwei',
};

const PERSON_POOL = [
  'lin_zhiyuan', 'zhou_mingyuan', 'chen_jingxing', 'gu_changfeng', 'he_mingcheng',
  'fang_zhixing', 'cheng_yuanshan', 'lu_xinghe', 'tang_zhiyuan', 'su_wanqing',
  'shen_zhiwei', 'lin_shuyao', 'lin_zhixia', 'xu_qingyan', 'song_wenlan',
  'ji_anning', 'shen_huaijin', 'ding_yiming', 'feng_yueyang', 'ye_chenguang',
  'jiang_shouzheng', 'sun_zhihe', 'xu_zimo', 'cao_qingyuan', 'du_ruoheng',
  'liang_siqi', 'pan_qiming', 'luo_jiamu', 'hu_mingche', 'yuan_zhining',
  'xie_qingchuan', 'zhao_lingyun', 'zheng_kaiyuan', 'qian_jingxing', 'gao_yuanfan',
  'wei_minglang', 'han_siyuan', 'he_jingcheng', 'ye_qingyuan', 'zhou_mingxuan',
  'lin_yuanzhou', 'duan_mingzhe', 'shen_mufeng', 'shen_zhixing', 'wen_jingming',
  'xie_mingchuan', 'zhao_jingxing', 'chen_zhiyuan', 'gu_qingyang', 'qi_hengyuan',
  'su_yanbai', 'cheng_yanqiu', 'xu_jianing', 'lu_zhiwei',
];

const ORG_POOL = [
  'org_joint_taskforce',
  'org_smartcar_cockpit',
  'org_optical_fttr',
  'org_cloudmatrix',
  'org_digital_power',
  'org_ascend_supernode',
  'org_noah_ark',
];

function hashStr(s: string): number {
  let h = 2166136261;
  for (let i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

const isOrgAccount = computed(() => isOrgAccountName(props.name));
const tierInfo = computed(() => (props.showTierRing ? resolveExpertTier(props.name) : null));
const tier = computed(() => tierInfo.value?.tier ?? null);

function resolveAvatarId(rawName: string, channelKey: string): string {
  const clean = (rawName || '').replace(/（我）|\(我\)/g, '').trim();
  if (EXACT_AVATAR_MAP[clean]) return EXACT_AVATAR_MAP[clean]!;

  if (clean.includes('×') && clean.includes('·')) {
    const right = clean.split('·').pop()?.trim() || '';
    if (EXACT_AVATAR_MAP[right]) return EXACT_AVATAR_MAP[right]!;
  }

  if (clean.includes('·')) {
    const left = clean.split('·')[0]!.trim();
    if (EXACT_AVATAR_MAP[left]) return EXACT_AVATAR_MAP[left]!;
  }

  for (const [key, id] of Object.entries(EXACT_AVATAR_MAP)) {
    if (clean.includes(key)) return id;
  }

  const h = hashStr(`${clean}|${channelKey}`);
  if (isOrgAccount.value) {
    return ORG_POOL[h % ORG_POOL.length]!;
  }
  return PERSON_POOL[h % PERSON_POOL.length]!;
}

const imgFailed = ref(false);
const avatarId = computed(() => resolveAvatarId(props.name, props.channelKey));
const avatarSrc = computed(() => `/community-media/avatars/${avatarId.value}.jpg`);
const fallbackChar = computed(() => (props.name || '稼').trim().charAt(0));
</script>

<template>
  <span
    class="community-rich-avatar"
    :class="[
      { 'is-org': isOrgAccount },
      tier ? `tier-${tier}` : '',
      size >= 56 ? 'is-large' : '',
    ]"
    :style="{ width: `${size}px`, height: `${size}px` }"
    :title="tierInfo ? `${name} · ${tierInfo.label} (${tierInfo.points.toLocaleString()} 积分)` : name"
  >
    <span class="community-rich-avatar-crop">
      <img
        v-if="!imgFailed"
        :src="avatarSrc"
        :alt="name"
        class="community-rich-avatar-img"
        loading="lazy"
        decoding="async"
        @error="imgFailed = true"
      />
      <span v-else class="community-rich-avatar-fallback">{{ fallbackChar }}</span>
    </span>
  </span>
</template>

<style scoped>
.community-rich-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
  flex-shrink: 0;
  position: relative;
  box-sizing: border-box;
  background: #eef1f5;
  padding: 1.5px;
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.10);
}

/* Luxury watch-bezel metallic & sapphire rings */
.community-rich-avatar.tier-silver {
  padding: 1.75px;
  background: linear-gradient(135deg, #f8fafc 0%, #b5c1d1 45%, #e2e8f0 70%, #8392a6 100%);
  box-shadow:
    0 2px 6px rgba(71, 85, 105, 0.18),
    inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.community-rich-avatar.tier-gold {
  padding: 2px;
  background: linear-gradient(135deg, #faecc4 0%, #c89b3c 42%, #f4dd9e 68%, #956918 100%);
  box-shadow:
    0 2px 9px rgba(184, 134, 40, 0.30),
    inset 0 1px 0 rgba(255, 250, 235, 0.95);
}

.community-rich-avatar.tier-diamond {
  padding: 2.25px;
  background: conic-gradient(from 130deg, #e0f2fe, #38bdf8, #4f46e5, #bae6fd, #ffffff, #0284c7, #e0f2fe);
  box-shadow:
    0 3px 12px rgba(37, 99, 235, 0.32),
    0 0 0 1px rgba(56, 189, 248, 0.22);
}

.community-rich-avatar.is-large.tier-silver { padding: 2.5px; }
.community-rich-avatar.is-large.tier-gold { padding: 3px; }
.community-rich-avatar.is-large.tier-diamond { padding: 3.5px; }

.community-rich-avatar.is-org {
  padding: 1.5px;
  background: linear-gradient(135deg, #bae6fd, #007aff);
  box-shadow: 0 2px 8px rgba(0, 81, 213, 0.16);
}

.community-rich-avatar-crop {
  width: 100%;
  height: 100%;
  border-radius: 999px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #eef1f5;
  box-shadow: 0 0 0 1.25px #ffffff;
}

.community-rich-avatar.is-large .community-rich-avatar-crop {
  box-shadow: 0 0 0 2px #ffffff;
}

.community-rich-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 20%;
  display: block;
}

.community-rich-avatar.is-org .community-rich-avatar-img {
  object-position: center center;
}

.community-rich-avatar-fallback {
  font-size: 0.45em;
  font-weight: 700;
  color: #334155;
}

/* Bottom-right micro jewel emblem */
.community-tier-gem {
  position: absolute;
  right: -2px;
  bottom: -2px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 2px;
  box-sizing: border-box;
  border: 1.5px solid #ffffff;
  box-shadow: 0 2px 5px rgba(15, 23, 42, 0.24);
  z-index: 2;
}
.community-tier-gem svg {
  width: 100% !important;
  height: 100% !important;
  display: block;
}
.community-tier-gem.is-diamond {
  background: linear-gradient(135deg, #38bdf8, #2563eb 55%, #4f46e5);
}
.community-tier-gem.is-gold {
  background: linear-gradient(135deg, #e5be67, #b88628 60%, #8a5e14);
}
.community-tier-gem.is-silver {
  background: linear-gradient(135deg, #cbd5e1, #64748b);
}

.community-org-dot {
  position: absolute;
  right: -1px;
  bottom: -1px;
  border-radius: 999px;
  background: linear-gradient(135deg, #38bdf8, #007aff);
  border: 1.5px solid #ffffff;
  box-shadow: 0 1px 4px rgba(0, 81, 213, 0.35);
}
</style>
