import { ref, watch } from "vue";

export const LIQUID_GLASS_STORAGE_KEY = "jiaxian.ios27.liquidGlass.clarity";
export const DEFAULT_CLARITY = 64;

export interface LiquidGlassTokens {
  glassAlpha: string;
  glassStrongAlpha: string;
  glassBlur: string;
  glassSat: string;
  edgeDarkAlpha: string;
  specularAlpha: string;
}

export function clampClarity(value: number): number {
  if (!Number.isFinite(value)) return DEFAULT_CLARITY;
  return Math.min(100, Math.max(0, Math.round(value)));
}

/**
 * Maps iOS 27 Liquid Glass clarity slider (0 = Tinted high-contrast frosted, 100 = Ultra-Clear lens)
 * to optical CSS custom properties with darkened edges & specular highlights.
 */
export function computeLiquidGlassTokens(clarity: number): LiquidGlassTokens {
  const t = clampClarity(clarity) / 100;
  // Wide dynamic range so sliding produces an immediately unmistakable optical shift:
  // Tinted (0) => 0.94 solid frosted porcelain; Ultra-Clear (100) => 0.36 crystal optical lens
  const glassAlpha = (0.94 - t * 0.58).toFixed(3);
  const glassStrongAlpha = (0.96 - t * 0.30).toFixed(3);
  const glassBlur = `${Math.round(14 + t * 18)}px`;
  const glassSat = `${Math.round(145 + t * 85)}%`;
  const edgeDarkAlpha = (0.08 + t * 0.08).toFixed(3);
  const specularAlpha = (0.76 + t * 0.24).toFixed(3);
  return { glassAlpha, glassStrongAlpha, glassBlur, glassSat, edgeDarkAlpha, specularAlpha };
}

const clarity = ref<number>(DEFAULT_CLARITY);
const scrolled = ref(false);
let initialized = false;

function applyTokensToRoot(value: number) {
  if (typeof document === "undefined") return;
  const root = document.documentElement;
  const tokens = computeLiquidGlassTokens(value);
  root.style.setProperty("--lg-glass-alpha", tokens.glassAlpha);
  root.style.setProperty("--lg-glass-strong-alpha", tokens.glassStrongAlpha);
  root.style.setProperty("--lg-glass-blur", tokens.glassBlur);
  root.style.setProperty("--lg-glass-sat", tokens.glassSat);
  root.style.setProperty("--lg-edge-dark", tokens.edgeDarkAlpha);
  root.style.setProperty("--lg-specular-alpha", tokens.specularAlpha);
  root.dataset.lgMode = value <= 25 ? "tinted" : value >= 75 ? "clear" : "balanced";
}

function syncScrollState() {
  if (typeof window === "undefined" || typeof document === "undefined") return;
  const isScrolled = window.scrollY > 12;
  scrolled.value = isScrolled;
  document.documentElement.dataset.scrolled = isScrolled ? "true" : "false";
}

let pointerRaf = 0;
let pendingPointer: { target: HTMLElement; clientX: number; clientY: number } | null = null;

function flushPointer() {
  pointerRaf = 0;
  const item = pendingPointer;
  pendingPointer = null;
  if (!item || !item.target.isConnected) return;
  const rect = item.target.getBoundingClientRect();
  if (!rect.width || !rect.height) return;
  const x = Math.round(item.clientX - rect.left);
  const y = Math.round(item.clientY - rect.top);
  item.target.style.setProperty("--lg-mx", `${x}px`);
  item.target.style.setProperty("--lg-my", `${y}px`);
}

function onPointerMove(event: PointerEvent) {
  if (event.pointerType === "touch") return;
  const target = event.target instanceof Element
    ? event.target.closest<HTMLElement>(".lg-capsule, .lg-surface, .ios-specular-card")
    : null;
  if (!target) return;
  pendingPointer = { target, clientX: event.clientX, clientY: event.clientY };
  if (!pointerRaf && typeof window !== "undefined") {
    pointerRaf = window.requestAnimationFrame(flushPointer);
  }
}

export function setGlassDragging(active: boolean) {
  if (typeof document === "undefined") return;
  document.documentElement.dataset.lgDragging = active ? "true" : "false";
}

const RIPPLE_PILL_SELECTOR = [
  ".community-strip a",
  ".nav-trigger",
  ".community-directory-link",
  ".community-primary",
  ".community-soft",
  ".community-ops-pill",
  ".community-cta",
  ".el-button:not(.is-link):not(.is-disabled)",
  ".el-radio-button__inner",
  ".sim-button:not(:disabled)",
  ".ios-pressable",
].join(", ");

const RIPPLE_CARD_SELECTOR = [
  ".community-story",
  ".community-channel-grid a",
  ".ios-specular-card",
  ".sim-scenario",
  ".segment-card",
].join(", ");

/**
 * Spawns a clean, colorless dual-ring concentric optical water ripple inside a target element.
 * Respects prefers-reduced-motion and automatically cleans up its DOM node after animation.
 */
export function spawnWaterRipple(
  host: HTMLElement,
  clientX: number,
  clientY: number,
  variant: "pill" | "card" | "droplet" = "pill",
) {
  if (typeof window === "undefined" || typeof document === "undefined") return;
  if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) return;
  if (host.matches(":disabled, .is-disabled, [aria-disabled='true']")) return;

  const rect = host.getBoundingClientRect();
  if (!rect.width || !rect.height) return;

  const x = clientX - rect.left;
  const y = clientY - rect.top;
  const maxDx = Math.max(x, rect.width - x);
  const maxDy = Math.max(y, rect.height - y);
  const radius = Math.hypot(maxDx, maxDy);
  const maxDiameter = variant === "card" ? Math.min(radius * 1.45, 360) : Math.max(radius * 2.15, 76);

  const computedPos = window.getComputedStyle(host).position;
  if (computedPos === "static") {
    host.style.position = "relative";
  }

  let layer = host.querySelector<HTMLElement>(":scope > .lg-ripple-layer");
  if (!layer) {
    layer = document.createElement("span");
    layer.className = "lg-ripple-layer";
    layer.setAttribute("aria-hidden", "true");
    host.appendChild(layer);
  }

  const wave = document.createElement("span");
  wave.className = `lg-water-ripple is-${variant}`;
  wave.style.left = `${Math.round(x)}px`;
  wave.style.top = `${Math.round(y)}px`;
  wave.style.width = `${Math.round(maxDiameter)}px`;
  wave.style.height = `${Math.round(maxDiameter)}px`;

  const ring1 = document.createElement("span");
  ring1.className = "lg-ripple-ring lg-ripple-ring-primary";
  const ring2 = document.createElement("span");
  ring2.className = "lg-ripple-ring lg-ripple-ring-echo";
  wave.append(ring1, ring2);
  layer.appendChild(wave);

  const cleanup = () => {
    wave.remove();
    if (layer && layer.childElementCount === 0) {
      layer.remove();
    }
  };
  ring2.addEventListener("animationend", cleanup, { once: true });
  window.setTimeout(cleanup, 780);
}

function onPointerDown(event: PointerEvent) {
  if (event.button !== 0 || !(event.target instanceof Element)) return;
  const pill = event.target.closest<HTMLElement>(RIPPLE_PILL_SELECTOR);
  if (pill) {
    spawnWaterRipple(pill, event.clientX, event.clientY, "pill");
    return;
  }
  const card = event.target.closest<HTMLElement>(RIPPLE_CARD_SELECTOR);
  if (card) {
    spawnWaterRipple(card, event.clientX, event.clientY, "card");
  }
}

export function initLiquidGlass() {
  if (initialized || typeof window === "undefined") return;
  initialized = true;
  try {
    const saved = window.localStorage.getItem(LIQUID_GLASS_STORAGE_KEY);
    if (saved !== null) {
      clarity.value = clampClarity(Number(saved));
    } else if (window.matchMedia?.("(prefers-reduced-transparency: reduce)").matches) {
      clarity.value = 12;
    }
  } catch {
    clarity.value = DEFAULT_CLARITY;
  }

  applyTokensToRoot(clarity.value);
  syncScrollState();
  window.addEventListener("scroll", syncScrollState, { passive: true });
  document.addEventListener("pointermove", onPointerMove, { passive: true });
  document.addEventListener("pointerdown", onPointerDown, { passive: true });

  watch(clarity, (next) => {
    const clamped = clampClarity(next);
    if (clamped !== next) {
      clarity.value = clamped;
      return;
    }
    applyTokensToRoot(clamped);
    try {
      window.localStorage.setItem(LIQUID_GLASS_STORAGE_KEY, String(clamped));
    } catch {
      // Ignore storage failures
    }
  });
}

export function useLiquidGlass() {
  initLiquidGlass();
  return {
    clarity,
    scrolled,
    setClarity(value: number) {
      clarity.value = clampClarity(value);
    },
    setDragging: setGlassDragging,
  };
}
