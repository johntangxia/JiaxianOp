import { onBeforeUnmount, ref } from "vue";

export interface DropletKinematics {
  stretchX: number;
  stretchY: number;
  wakeLeft: number;
  wakeWidth: number;
}

/**
 * Computes volume-preserving liquid elongation & wake bridge based on horizontal travel distance.
 */
export function computeDropletKinematics(
  prevX: number,
  prevWidth: number,
  nextX: number,
  nextWidth: number,
): DropletKinematics {
  const distance = Math.abs(nextX - prevX);
  const rawStretch = 1.07 + Math.min(distance, 340) / 1950;
  const stretchX = Number(Math.min(1.24, Math.max(1.07, rawStretch)).toFixed(3));
  const stretchY = Number(Math.max(0.81, Math.min(0.93, 0.995 / stretchX)).toFixed(3));
  const wakeLeft = Math.min(prevX, nextX);
  const wakeRight = Math.max(prevX + prevWidth, nextX + nextWidth);
  return {
    stretchX,
    stretchY,
    wakeLeft,
    wakeWidth: Math.max(0, wakeRight - wakeLeft),
  };
}

/**
 * Computes subtle hydrophobic magnetic cohesion pull (±2.5px) toward a hovered neighbor.
 */
export function computeMagneticPull(activeCenterX: number, hoverCenterX: number): number {
  const delta = hoverCenterX - activeCenterX;
  if (Math.abs(delta) < 6) return 0;
  const sign = delta > 0 ? 1 : -1;
  const strength = Math.min(2.6, 0.9 + Math.min(Math.abs(delta), 220) / 130);
  return Number((sign * strength).toFixed(2));
}

export interface DropletState {
  x: number;
  width: number;
  visible: boolean;
  phase: "idle" | "gliding" | "settling";
  stretchX: number;
  stretchY: number;
  pullX: number;
}

export interface WakeState {
  x: number;
  width: number;
  visible: boolean;
  key: number;
}

export interface HoverPillState {
  x: number;
  width: number;
  visible: boolean;
}

export function useFluidDroplet() {
  const droplet = ref<DropletState>({
    x: 0,
    width: 0,
    visible: false,
    phase: "idle",
    stretchX: 1,
    stretchY: 1,
    pullX: 0,
  });

  const wake = ref<WakeState>({
    x: 0,
    width: 0,
    visible: false,
    key: 0,
  });

  const hoverPill = ref<HoverPillState>({
    x: 0,
    width: 0,
    visible: false,
  });

  let glideTimer: ReturnType<typeof setTimeout> | undefined;
  let settleTimer: ReturnType<typeof setTimeout> | undefined;
  let wakeTimer: ReturnType<typeof setTimeout> | undefined;

  function clearTimers() {
    if (glideTimer) clearTimeout(glideTimer);
    if (settleTimer) clearTimeout(settleTimer);
    if (wakeTimer) clearTimeout(wakeTimer);
    glideTimer = undefined;
    settleTimer = undefined;
    wakeTimer = undefined;
  }

  function hide() {
    clearTimers();
    droplet.value = { ...droplet.value, visible: false, phase: "idle", pullX: 0 };
  }

  function moveTo(nextX: number, nextWidth: number, animate = true, onSettle?: () => void) {
    const prev = droplet.value;
    const distance = Math.abs(nextX - prev.x);
    const shouldAnimate = animate && prev.visible && distance > 2;

    clearTimers();

    if (!shouldAnimate) {
      droplet.value = {
        x: nextX,
        width: nextWidth,
        visible: true,
        phase: "idle",
        stretchX: 1,
        stretchY: 1,
        pullX: 0,
      };
      return;
    }

    const k = computeDropletKinematics(prev.x, prev.width, nextX, nextWidth);

    // Emit brief translucent liquid wake bridge across the travel path
    if (distance > 18) {
      wake.value = {
        x: k.wakeLeft,
        width: k.wakeWidth,
        visible: true,
        key: wake.value.key + 1,
      };
      wakeTimer = setTimeout(() => {
        wake.value = { ...wake.value, visible: false };
      }, 360);
    }

    droplet.value = {
      x: nextX,
      width: nextWidth,
      visible: true,
      phase: "gliding",
      stretchX: k.stretchX,
      stretchY: k.stretchY,
      pullX: 0,
    };

    glideTimer = setTimeout(() => {
      droplet.value = {
        ...droplet.value,
        phase: "settling",
        stretchX: 1,
        stretchY: 1,
      };
      onSettle?.();
      settleTimer = setTimeout(() => {
        droplet.value = { ...droplet.value, phase: "idle" };
      }, 320);
    }, 155);
  }

  function hoverAt(x: number, width: number, isActiveTarget: boolean) {
    if (isActiveTarget) {
      hoverPill.value = { ...hoverPill.value, visible: false };
      droplet.value = { ...droplet.value, pullX: 0 };
      return;
    }
    hoverPill.value = { x, width, visible: true };
    if (droplet.value.visible && droplet.value.phase === "idle") {
      const activeCenter = droplet.value.x + droplet.value.width / 2;
      const hoverCenter = x + width / 2;
      droplet.value = {
        ...droplet.value,
        pullX: computeMagneticPull(activeCenter, hoverCenter),
      };
    }
  }

  function clearHover() {
    hoverPill.value = { ...hoverPill.value, visible: false };
    if (droplet.value.pullX !== 0) {
      droplet.value = { ...droplet.value, pullX: 0 };
    }
  }

  onBeforeUnmount(clearTimers);

  return {
    droplet,
    wake,
    hoverPill,
    moveTo,
    hide,
    hoverAt,
    clearHover,
  };
}
