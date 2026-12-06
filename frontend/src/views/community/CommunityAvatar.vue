<script setup lang="ts">
import { computed } from 'vue';

const props = withDefaults(defineProps<{
  name: string;
  channelKey?: string;
  size?: number;
}>(), {
  channelKey: '',
  size: 26,
});

function hashStr(s: string): number {
  let h = 2166136261;
  for (let i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

const isOrgAccount = computed(() => {
  const n = props.name || '';
  if (n.includes('×')) return true;
  // Personal expert format: "2-3 char Chinese name · specialty" (space around dot)
  if (/^[\u4e00-\u9fa5]{2,3}\s+·\s+/.test(n)) return false;
  if (/(院|堂|联盟|工坊|实验室|视界|社|坊|室|联席|小组|组|部|营|前沿|架构|观察|一线|CloudMatrix|研究)$/.test(n)) return true;
  if (/·/.test(n) && !/\s+·\s+/.test(n)) return true;
  return false;
});

const ORG_PALETTES: Array<[string, string]> = [
  ['#0B57D0', '#38BDF8'], // Deep Ocean
  ['#0F766E', '#2DD4BF'], // Emerald Teal
  ['#B45309', '#FBBF24'], // Solar Amber
  ['#4338CA', '#818CF8'], // Royal Indigo
  ['#BE123C', '#FB7185'], // Crimson Tech
  ['#0369A1', '#22D3EE'], // Optical Cyan
  ['#15803D', '#4ADE80'], // Jade Green
  ['#6D28D9', '#C084FC'], // AI Violet
  ['#C2410C', '#FB923C'], // Hardware Orange
  ['#334155', '#64748B'], // Titanium Slate
  ['#0E7490', '#67E8F9'], // Marine Aqua
  ['#1D4ED8', '#60A5FA'], // Sapphire
];

const CHANNEL_ICON: Record<string, string> = {
  'wireless': 'signal',
  'cloud-core': 'core',
  'compute': 'cube',
  'devices': 'device',
  'cloud': 'cloud',
  'strategy': 'compass',
  'delivery': 'wrench',
  'supply-chain': 'chain',
  'datacom': 'router',
  'adn': 'radar',
  'service-software': 'layers',
  'storage': 'database',
  'semiconductor': 'chip',
  'optical': 'prism',
  'energy': 'bolt',
  'smart-car': 'car',
  'ai-learning': 'spark',
  'ai-research': 'brain',
  'ip': 'award',
  'manufacturing': 'gear',
  'quality': 'shield',
  'overseas': 'globe',
  '2012': 'atom',
};

const h = computed(() => hashStr(`${props.name}|${props.channelKey}`));
const uid = computed(() => `av-${h.value.toString(36)}`);

const orgPalette = computed(() => ORG_PALETTES[h.value % ORG_PALETTES.length]!);
const orgIcon = computed(() => {
  if (props.channelKey && CHANNEL_ICON[props.channelKey]) return CHANNEL_ICON[props.channelKey];
  const n = props.name;
  if (n.includes('无线') || n.includes('5G')) return 'signal';
  if (n.includes('能源') || n.includes('光储')) return 'bolt';
  if (n.includes('光网') || n.includes('FTTR')) return 'prism';
  if (n.includes('昇腾') || n.includes('鲲鹏')) return 'cube';
  if (n.includes('海思') || n.includes('芯片')) return 'chip';
  if (n.includes('云')) return 'cloud';
  if (n.includes('车') || n.includes('智驾')) return 'car';
  if (n.includes('鸿蒙') || n.includes('终端')) return 'device';
  if (n.includes('2012')) return 'atom';
  if (n.includes('质量')) return 'shield';
  return 'spark';
});

// Procedural vector human portrait attributes (deterministic per person name)
const PERSON_BGS = [
  '#E0F2FE', '#DCFCE7', '#FEF3C7', '#EDE9FE', '#FCE7F3',
  '#E0E7FF', '#CCFBF1', '#FFEDD5', '#F1F5F9', '#DBEAFE',
];
const SHIRT_COLORS = [
  '#1D4ED8', '#0F766E', '#4F46E5', '#B45309', '#334155',
  '#0369A1', '#BE185D', '#15803D', '#6D28D9', '#C2410C',
];
const SKIN_TONES = ['#F7D6BE', '#F2C7A5', '#EAC09E', '#F9DFC8'];
const HAIR_COLORS = ['#1E293B', '#27272A', '#3B2314', '#1F2937', '#451A03'];

const personCfg = computed(() => {
  const v = h.value;
  return {
    bg: PERSON_BGS[v % PERSON_BGS.length]!,
    shirt: SHIRT_COLORS[(v >>> 4) % SHIRT_COLORS.length]!,
    skin: SKIN_TONES[(v >>> 8) % SKIN_TONES.length]!,
    hair: HAIR_COLORS[(v >>> 11) % HAIR_COLORS.length]!,
    hairStyle: (v >>> 14) % 5, // 0: short, 1: side-part, 2: bob, 3: long, 4: bun
    glasses: ((v >>> 17) % 5) < 2, // 40% wear crisp glasses
    collar: ((v >>> 20) % 2) === 0,
  };
});
</script>

<template>
  <span
    class="community-rich-avatar"
    :class="isOrgAccount ? 'is-org' : 'is-person'"
    :style="{ width: `${size}px`, height: `${size}px` }"
    aria-hidden="true"
  >
    <!-- 1. Official Industry Column Logo -->
    <svg v-if="isOrgAccount" viewBox="0 0 36 36" width="100%" height="100%" fill="none">
      <defs>
        <linearGradient :id="uid" x1="0" y1="0" x2="36" y2="36" gradientUnits="userSpaceOnUse">
          <stop offset="0%" :stop-color="orgPalette[0]" />
          <stop offset="100%" :stop-color="orgPalette[1]" />
        </linearGradient>
      </defs>
      <rect x="1" y="1" width="34" height="34" rx="10" :fill="`url(#${uid})`" />
      <g stroke="#FFFFFF" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
        <template v-if="orgIcon === 'signal'">
          <path d="M18 25v-7M14 25h8M13.5 14.5a6.5 6.5 0 0 1 9 0M10.5 11.5a10.5 10.5 0 0 1 15 0" />
          <circle cx="18" cy="18" r="1.5" fill="#FFFFFF" stroke="none" />
        </template>
        <template v-else-if="orgIcon === 'bolt'">
          <path d="M19.5 8.5L11.5 19h6l-1 8.5L24.5 17h-6l1-8.5z" fill="rgba(255,255,255,0.22)" />
        </template>
        <template v-else-if="orgIcon === 'prism'">
          <polygon points="18,9 27,25 9,25" fill="rgba(255,255,255,0.18)" />
          <path d="M18 14l4 8h-8l4-8z" stroke-width="1.4" />
        </template>
        <template v-else-if="orgIcon === 'cube'">
          <polygon points="18,8.5 26.5,13.2 26.5,22.8 18,27.5 9.5,22.8 9.5,13.2" fill="rgba(255,255,255,0.14)" />
          <path d="M18 18v9.5M18 18l8.5-4.8M18 18l-8.5-4.8" />
        </template>
        <template v-else-if="orgIcon === 'chip'">
          <rect x="13" y="13" width="10" height="10" rx="2" fill="rgba(255,255,255,0.2)" />
          <path d="M15.5 9v4M20.5 9v4M15.5 23v4M20.5 23v4M9 15.5h4M9 20.5h4M23 15.5h4M23 20.5h4" />
        </template>
        <template v-else-if="orgIcon === 'cloud'">
          <path d="M12.5 24h11.5a4 4 0 0 0 .5-7.95A5.5 5.5 0 0 0 13.8 14.5 4.2 4.2 0 0 0 12.5 24z" fill="rgba(255,255,255,0.2)" />
        </template>
        <template v-else-if="orgIcon === 'car'">
          <path d="M10 21l2-6h12l2 6M9 21h18v3H9z" fill="rgba(255,255,255,0.18)" />
          <circle cx="13" cy="24.5" r="1.7" fill="#FFFFFF" stroke="none" />
          <circle cx="23" cy="24.5" r="1.7" fill="#FFFFFF" stroke="none" />
        </template>
        <template v-else-if="orgIcon === 'device'">
          <rect x="12" y="9" width="12" height="18" rx="2.5" fill="rgba(255,255,255,0.16)" />
          <path d="M16.5 24h3" />
        </template>
        <template v-else-if="orgIcon === 'atom'">
          <ellipse cx="18" cy="18" rx="9" ry="3.8" transform="rotate(35 18 18)" />
          <ellipse cx="18" cy="18" rx="9" ry="3.8" transform="rotate(-35 18 18)" />
          <circle cx="18" cy="18" r="2" fill="#FFFFFF" stroke="none" />
        </template>
        <template v-else-if="orgIcon === 'shield'">
          <path d="M18 9l7.5 3v6c0 4.5-3.2 7.6-7.5 9-4.3-1.4-7.5-4.5-7.5-9v-6L18 9z" fill="rgba(255,255,255,0.18)" />
          <path d="M15 18.2l2.1 2.1 4.2-4.3" />
        </template>
        <template v-else-if="orgIcon === 'globe'">
          <circle cx="18" cy="18" r="8.5" />
          <ellipse cx="18" cy="18" rx="4" ry="8.5" />
          <path d="M9.8 18h16.4" />
        </template>
        <template v-else-if="orgIcon === 'database'">
          <ellipse cx="18" cy="12" rx="7.5" ry="2.8" fill="rgba(255,255,255,0.22)" />
          <path d="M10.5 12v12c0 1.5 3.4 2.8 7.5 2.8s7.5-1.3 7.5-2.8V12M10.5 18c0 1.5 3.4 2.8 7.5 2.8s7.5-1.3 7.5-2.8" />
        </template>
        <template v-else-if="orgIcon === 'gear'">
          <circle cx="18" cy="18" r="3.5" fill="rgba(255,255,255,0.25)" />
          <path d="M18 9.5v2.5M18 24v2.5M9.5 18H12M24 18h2.5M12 12l1.8 1.8M22.2 22.2L24 24M24 12l-1.8 1.8M13.8 22.2L12 24" />
        </template>
        <template v-else-if="orgIcon === 'radar'">
          <circle cx="18" cy="18" r="8.5" />
          <circle cx="18" cy="18" r="4.5" stroke-opacity="0.7" />
          <path d="M18 18l5.5-5.5" />
        </template>
        <template v-else-if="orgIcon === 'router' || orgIcon === 'core'">
          <circle cx="18" cy="11.5" r="2.2" fill="#FFFFFF" stroke="none" />
          <circle cx="11.5" cy="23.5" r="2.2" fill="#FFFFFF" stroke="none" />
          <circle cx="24.5" cy="23.5" r="2.2" fill="#FFFFFF" stroke="none" />
          <path d="M18 12l-6 11M18 12l6 11M12 23.5h12" />
        </template>
        <template v-else-if="orgIcon === 'compass'">
          <circle cx="18" cy="18" r="8.5" />
          <polygon points="21.5,14.5 19.2,19.2 14.5,21.5 16.8,16.8" fill="#FFFFFF" stroke="none" />
        </template>
        <template v-else-if="orgIcon === 'layers'">
          <polygon points="18,10 26.5,14.5 18,19 9.5,14.5" fill="rgba(255,255,255,0.25)" />
          <path d="M9.5 19.2L18 23.7l8.5-4.5M9.5 23L18 27.5 26.5 23" />
        </template>
        <template v-else-if="orgIcon === 'chain'">
          <rect x="10" y="14.5" width="9" height="7" rx="3.5" />
          <rect x="17" y="14.5" width="9" height="7" rx="3.5" />
        </template>
        <template v-else-if="orgIcon === 'award'">
          <circle cx="18" cy="15" r="5.5" fill="rgba(255,255,255,0.2)" />
          <path d="M14.5 20l-1.5 7 5-2.5 5 2.5-1.5-7" />
        </template>
        <template v-else-if="orgIcon === 'wrench'">
          <path d="M22.5 11.5a4.5 4.5 0 0 0-5.8 5.8L11 23l2 2 5.7-5.7a4.5 4.5 0 0 0 5.8-5.8l-2.3 2.3-2-2 2.3-2.3z" fill="rgba(255,255,255,0.18)" />
        </template>
        <template v-else>
          <!-- brain / spark -->
          <path d="M18 9l2.4 6.6L27 18l-6.6 2.4L18 27l-2.4-6.6L9 18l6.6-2.4L18 9z" fill="rgba(255,255,255,0.28)" />
        </template>
      </g>
    </svg>

    <!-- 2. Personal Expert Vector Human Portrait -->
    <svg v-else viewBox="0 0 36 36" width="100%" height="100%" fill="none">
      <defs>
        <clipPath :id="`${uid}-clip`">
          <circle cx="18" cy="18" r="17" />
        </clipPath>
      </defs>
      <circle cx="18" cy="18" r="17" :fill="personCfg.bg" stroke="rgba(15,23,42,0.08)" stroke-width="1" />
      <g :clip-path="`url(#${uid}-clip)`">
        <!-- Back hair for long/bob styles -->
        <path v-if="personCfg.hairStyle === 3" d="M9.5 16c0-5.2 3.8-9 8.5-9s8.5 3.8 8.5 9v13H9.5V16z" :fill="personCfg.hair" />
        <path v-else-if="personCfg.hairStyle === 2" d="M10 15.5c0-4.8 3.6-8.5 8-8.5s8 3.7 8 8.5v7.5H10v-7.5z" :fill="personCfg.hair" />
        <circle v-else-if="personCfg.hairStyle === 4" cx="18" cy="7.5" r="3.6" :fill="personCfg.hair" />

        <!-- Shoulders & Shirt -->
        <path d="M6 36c1-6.5 5.4-10 12-10s11 3.5 12 10H6z" :fill="personCfg.shirt" />
        <path v-if="personCfg.collar" d="M14.2 26.2L18 30l3.8-3.8" stroke="rgba(255,255,255,0.75)" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />

        <!-- Neck & Head -->
        <rect x="15.6" y="21.5" width="4.8" height="5.2" rx="2.2" :fill="personCfg.skin" />
        <ellipse cx="18" cy="16.8" rx="6.2" ry="7.1" :fill="personCfg.skin" />

        <!-- Front Hair -->
        <path v-if="personCfg.hairStyle === 0" d="M11.6 15.8c0-4.2 2.8-6.8 6.4-6.8s6.4 2.6 6.4 6.8c-1.4-2.1-3.5-3.1-6.4-3.1s-5 1-6.4 3.1z" :fill="personCfg.hair" />
        <path v-else-if="personCfg.hairStyle === 1" d="M11.6 16.4c-.2-4.6 3-7.6 6.8-7.4 3.6.2 6 2.8 6 6.8-1.6-1.8-3.7-2.6-6.2-2.2-2.4.4-4.7 1.3-6.6 2.8z" :fill="personCfg.hair" />
        <path v-else d="M11.5 16c.3-4.3 3-7 6.5-7s6.2 2.7 6.5 7c-1.8-1.5-3.9-2.4-6.5-2.4s-4.7.9-6.5 2.4z" :fill="personCfg.hair" />

        <!-- Eyes & Friendly Smile -->
        <circle cx="15.6" cy="17.1" r="0.95" fill="#1E293B" />
        <circle cx="20.4" cy="17.1" r="0.95" fill="#1E293B" />
        <path d="M16.1 20.4c.6.7 1.3 1 1.9 1s1.3-.3 1.9-1" stroke="#9A5B47" stroke-width="1.15" stroke-linecap="round" />

        <!-- Optional Glasses -->
        <g v-if="personCfg.glasses" stroke="#334155" stroke-width="1.05" fill="rgba(255,255,255,0.22)">
          <rect x="13.2" y="15.3" width="4.4" height="3.2" rx="1.2" />
          <rect x="18.4" y="15.3" width="4.4" height="3.2" rx="1.2" />
          <path d="M17.6 16.9h.8" />
        </g>
      </g>
    </svg>

    <span v-if="isOrgAccount && size >= 22" class="community-org-dot" />
  </span>
</template>

<style scoped>
.community-rich-avatar {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  border-radius: 50%;
}
.community-rich-avatar.is-org {
  border-radius: 7px;
}
.community-org-dot {
  position: absolute;
  right: -1px;
  bottom: -1px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #0A84FF;
  border: 1.5px solid #FFFFFF;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.16);
}
</style>
