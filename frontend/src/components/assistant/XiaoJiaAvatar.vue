<script setup lang="ts">
import { computed } from 'vue';
import { useXiaoJia } from '../../assistant/useXiaoJia';
import type { XiaoJiaAction, XiaoJiaAvatarPreset } from '../../assistant/types';

const props = withDefaults(
  defineProps<{
    size?: number;
    preset?: XiaoJiaAvatarPreset;
    action?: XiaoJiaAction;
    flipX?: boolean;
    showDot?: boolean;
    animated?: boolean;
    showGroundShadow?: boolean;
  }>(),
  {
    size: 56,
    flipX: false,
    showDot: false,
    animated: true,
    showGroundShadow: false,
  },
);

const { state, currentAvatar, pendingApprovalCount } = useXiaoJia();

const resolvedPreset = computed(() => props.preset ?? currentAvatar.value);
const useCustom = computed(() => !props.preset && !!state.customMediaUrl);

const resolvedAction = computed<XiaoJiaAction>(() => {
  if (props.action) return props.action;
  if (props.preset) return 'idle';
  if (state.mood === 'working') return 'think';
  if (state.mood === 'celebrate') return 'happy';
  if (state.mood === 'peek') return 'peek';
  return 'idle';
});

const spriteSrc = computed(() => {
  if (useCustom.value) return state.customMediaUrl ?? '';
  const p = resolvedPreset.value;
  if (!props.animated) {
    return p.imageUrl ?? '';
  }
  if (p.spriteBase) {
    return `${p.spriteBase}/${resolvedAction.value}.webp`;
  }
  return p.imageUrl ?? '';
});

const isCustomVideo = computed(() => useCustom.value && state.customMediaKind === 'video');
const dotColor = computed(() => (pendingApprovalCount.value > 0 ? '#FF9500' : '#34C759'));
</script>

<template>
  <span
    class="xj-avatar-shell"
    :class="{
      'is-large': size >= 64,
      'is-flipped': flipX,
      'has-shadow': showGroundShadow,
    }"
    :style="{
      width: `${size}px`,
      height: `${size}px`,
      '--xj-accent': resolvedPreset.accentColor,
    }"
  >
    <span v-if="showGroundShadow" class="xj-ground-shadow" aria-hidden="true" />
    <span class="xj-avatar-stage">
      <video
        v-if="isCustomVideo && spriteSrc"
        class="xj-avatar-media is-custom-clip"
        :src="spriteSrc"
        autoplay
        loop
        muted
        playsinline
      />
      <img
        v-else-if="spriteSrc"
        class="xj-avatar-media"
        :class="{ 'is-custom-clip': useCustom }"
        :src="spriteSrc"
        :alt="resolvedPreset.name"
        draggable="false"
      />
      <span v-else class="xj-crystal-orb" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none">
          <path
            d="M12 2.5L14.4 9.6L21.5 12L14.4 14.4L12 21.5L9.6 14.4L2.5 12L9.6 9.6L12 2.5Z"
            fill="currentColor"
          />
        </svg>
      </span>
    </span>
    <span
      v-if="showDot"
      class="xj-status-dot"
      :style="{ background: dotColor }"
      aria-hidden="true"
    />
  </span>
</template>

<style scoped>
.xj-avatar-shell {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: transparent;
  user-select: none;
  -webkit-user-drag: none;
}

.xj-avatar-stage {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  transition: transform 0.22s cubic-bezier(0.22, 1.35, 0.36, 1);
}

.xj-avatar-shell.is-flipped .xj-avatar-stage {
  transform: scaleX(-1);
}

.xj-avatar-media {
  width: 100%;
  height: 100%;
  object-fit: contain;
  display: block;
  background: transparent;
  filter: drop-shadow(0 5px 10px rgba(0, 0, 0, 0.14));
  pointer-events: none;
}

.xj-avatar-media.is-custom-clip {
  object-fit: cover;
  border-radius: 50%;
}

.xj-ground-shadow {
  position: absolute;
  bottom: 2px;
  left: 50%;
  width: 56%;
  height: 12%;
  transform: translateX(-50%);
  border-radius: 50%;
  background: radial-gradient(ellipse at center, rgba(15, 23, 42, 0.22) 0%, rgba(15, 23, 42, 0) 72%);
  pointer-events: none;
}

.xj-crystal-orb {
  width: 84%;
  height: 84%;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--apple-blue, #007aff);
  background: radial-gradient(circle at 32% 30%, #ffffff 0%, #eaf2ff 58%, #d2e4ff 100%);
  box-shadow: 0 6px 16px -6px rgba(0, 122, 255, 0.35), inset 0 1px 2px #ffffff;
}
.xj-crystal-orb svg {
  width: 48%;
  height: 48%;
}

.xj-status-dot {
  position: absolute;
  right: 0;
  bottom: 2px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  border: 1.8px solid #ffffff;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.18);
  z-index: 2;
}
.is-large .xj-status-dot {
  width: 12px;
  height: 12px;
  right: 4px;
  bottom: 4px;
}
</style>
