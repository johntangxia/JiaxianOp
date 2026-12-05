import { onBeforeUnmount, ref, watch, type Ref } from "vue";

export function easeOutExpo(t: number): number {
  if (t <= 0) return 0;
  if (t >= 1) return 1;
  return 1 - Math.pow(2, -10 * t);
}

/**
 * Smoothly animates a numeric KPI value on change while respecting prefers-reduced-motion.
 */
export function useCountUp(target: Ref<number | null | undefined>, durationMs = 520) {
  const display = ref<number | null>(target.value ?? null);
  let frame = 0;

  function cancel() {
    if (frame && typeof cancelAnimationFrame === "function") {
      cancelAnimationFrame(frame);
      frame = 0;
    }
  }

  function animateTo(next: number | null | undefined) {
    cancel();
    if (next == null || !Number.isFinite(next)) {
      display.value = null;
      return;
    }

    const reduced =
      typeof window === "undefined" ||
      typeof requestAnimationFrame !== "function" ||
      window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;

    if (reduced || durationMs <= 0) {
      display.value = next;
      return;
    }

    const from = display.value ?? Math.round(next * 0.72);
    if (from === next) {
      display.value = next;
      return;
    }

    const start = performance.now();
    const isInteger = Number.isInteger(next);
    const tick = (now: number) => {
      const progress = Math.min(1, (now - start) / durationMs);
      const current = from + (next - from) * easeOutExpo(progress);
      display.value = isInteger ? Math.round(current) : Number(current.toFixed(2));
      if (progress < 1) {
        frame = requestAnimationFrame(tick);
      } else {
        display.value = next;
        frame = 0;
      }
    };
    frame = requestAnimationFrame(tick);
  }

  watch(target, (value) => animateTo(value), { immediate: true });
  onBeforeUnmount(cancel);

  return display;
}
