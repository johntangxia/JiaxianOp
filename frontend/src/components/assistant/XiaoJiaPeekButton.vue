<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { useXiaoJia } from '../../assistant/useXiaoJia';
import { getPetPersona } from '../../assistant/petPersonas';
import { PetHabitatDeck, type PetHabitatSpec } from '../../assistant/habitatCatalog';
import type { XiaoJiaAction } from '../../assistant/types';
import XiaoJiaAvatar from './XiaoJiaAvatar.vue';
import XiaoJiaHabitatStage from './XiaoJiaHabitatStage.vue';

interface SpotlightSpot {
  kind: 'card' | 'bar' | 'floor' | 'edge';
  edge?: 'left' | 'right';
  el?: HTMLElement;
  key: string;
  title: string;
  /** Concise real content summary extracted from the card (KPI numbers / alert / article excerpt) */
  summary: string;
  /** Higher score = higher priority for purposeful guidance */
  score: number;
  x: number;
  y: number;
  size: number;
  anchorRatio?: number;
}

interface PawTrail {
  id: number;
  x: number;
  y: number;
  badge: string;
}

const route = useRoute();
const { state, openWorkbench, dismissWhisper, setGuidePosition } = useXiaoJia();

const FLOOR_SIZE = 84;
const PERCH_SIZE = 68;

const habitatDeck = new PetHabitatDeck();
const guidedCardKeys = new Set<string>();
let stopsInCurrentViewport = 0;

const action = ref<XiaoJiaAction>('idle');
const flipX = ref(false);
const petSize = ref(FLOOR_SIZE);
const posX = ref(0);
const posY = ref(0);
const jumpLiftY = ref(0);
const crouchScaleY = ref(1);
const moveDurationMs = ref(0);
const isMoving = ref(false);
const isPeekingEdge = ref<'none' | 'left' | 'right'>('right');
const isDragging = ref(false);
const userRoamActive = ref(false);
const bubbleVisible = ref(false);
const bubbleMode = ref<'floating' | 'dock'>('floating');
const bubblePosX = ref(0);
const bubblePosY = ref(0);
const bubbleDockEdge = ref<'top' | 'bottom'>('bottom');
const bubbleHovered = ref(false);
const perchedKind = ref<'card' | 'bar' | 'floor' | 'edge'>('floor');
const activeHabitat = ref<PetHabitatSpec | null>(null);
const currentSpotTitle = ref<string | null>(null);
const currentSpotSummary = ref<string | null>(null);
const customBubbleText = ref<string | null>(null);
const pawTrails = ref<PawTrail[]>([]);

let perchedEl: HTMLElement | null = null;
let perchedRatio = 0.78;
let lineCounter = 0;
let trailId = 1;

let theaterTimer: number | null = null;
let guideTimer: number | null = null;
let animTimer: number | null = null;
let animTimer2: number | null = null;
let scrollWakeTimer: number | null = null;
let scrollRaf: number | null = null;
let clickTimer: number | null = null;
let autoHideTimer: number | null = null;
let routeSettleTimer: number | null = null;
let initialGuideTimer: number | null = null;

const showAttractCue = computed(
  () => !bubbleVisible.value && !isMoving.value && !isDragging.value && state.petMode !== 'hidden',
);

let dragStartX = 0;
let dragStartY = 0;
let dragOriginX = 0;
let dragOriginY = 0;
let didDragMove = false;

const persona = computed(() => getPetPersona(state.avatarPresetId));
const showHabitat = computed(
  () => (perchedKind.value === 'card' || perchedKind.value === 'bar') && !isMoving.value && !isDragging.value && !!activeHabitat.value,
);

const displayBubbleText = computed(() => {
  if (customBubbleText.value) return customBubbleText.value;
  if (currentSpotTitle.value && currentSpotSummary.value) {
    return currentSpotSummary.value;
  }
  if (currentSpotTitle.value) return persona.value.onCardLine(currentSpotTitle.value);
  if (isPeekingEdge.value !== 'none') return persona.value.peekLines[0];
  return persona.value.floorLines[0];
});

function getViewport() {
  if (typeof window === 'undefined') return { w: 1280, h: 800 };
  return { w: window.innerWidth, h: window.innerHeight };
}

function clearPerchedElement(leavePaws = false) {
  if (!perchedEl) return;
  if (leavePaws) {
    const r = perchedEl.getBoundingClientRect();
    if (r.top > 40 && r.top < getViewport().h - 30) {
      spawnPawTrail(posX.value + petSize.value * 0.45, r.top - 4);
    }
  }
  perchedEl.removeAttribute('data-xiaojia-perched');
  perchedEl.removeAttribute('data-xiaojia-landing');
  perchedEl = null;
  currentSpotTitle.value = null;
  currentSpotSummary.value = null;
  activeHabitat.value = null;
}

function applyPerchedLanding(el: HTMLElement, ratio: number, title: string, summary: string, habitat: PetHabitatSpec) {
  clearPerchedElement(false);
  perchedEl = el;
  perchedRatio = ratio;
  currentSpotTitle.value = title;
  currentSpotSummary.value = summary;
  activeHabitat.value = habitat;
  el.setAttribute('data-xiaojia-perched', 'true');
  el.setAttribute('data-xiaojia-landing', 'true');
  window.setTimeout(() => {
    el.removeAttribute('data-xiaojia-landing');
  }, 480);
}

function spawnPawTrail(x: number, y: number) {
  const id = trailId++;
  pawTrails.value.push({ id, x, y, badge: persona.value.badge });
  window.setTimeout(() => {
    pawTrails.value = pawTrails.value.filter((p) => p.id !== id);
  }, 2000);
}

/** Extracts real readable title, numbers, and excerpt from a card so the pet genuinely introduces its content! */
function inspectCardContent(el: HTMLElement): { title: string; summary: string; score: number } {
  const rawText = (el.textContent ?? '').replace(/\s+/g, ' ').trim();
  const isKpi =
    el.classList.contains('manager-kpi') ||
    el.classList.contains('kpi-card') ||
    el.classList.contains('kpi');
  const headingEl =
    el.querySelector<HTMLElement>(
      '.metric-label, .kpi-label, .kpi-title, .stat-label, h1, h2, h3, .community-post-title, .card-title, .panel-title, .panel-head strong, header strong',
    ) ?? el.querySelector<HTMLElement>('a');
  const headingText = headingEl
    ? Array.from(headingEl.childNodes)
        .filter((n) => n.nodeType === Node.TEXT_NODE || (n.nodeType === Node.ELEMENT_NODE && !(n as HTMLElement).matches('button, svg, .sr-only, .duration, time')))
        .map((n) => n.textContent ?? '')
        .join(' ')
    : '';
  const titleRaw = (el.getAttribute('data-title') || headingText || headingEl?.textContent || '')
    .replace(/\b\d{1,2}:\d{2}\b/g, '')
    .replace(/观看视频/g, '')
    .replace(/\s+/g, ' ')
    .trim();
  const title = (titleRaw.length >= 2 ? titleRaw : '重点内容').replace(/[ⓘℹ?？]/g, '').trim().slice(0, 18);

  let score = 40;
  // Detect Operations Alerts / Drops / Key KPIs
  const kpiValueText = isKpi
    ? (el.querySelector<HTMLElement>('strong, .kpi-value, .metric-value')?.textContent ?? '').replace(/\s+/g, ' ').trim()
    : '';
  const kpiDeltaText = isKpi
    ? (el.querySelector<HTMLElement>('p.positive, p.negative, p.neutral, .kpi-delta')?.textContent ?? '').replace(/\s+/g, ' ').trim()
    : '';
  const deltaMatch = (kpiDeltaText || rawText).match(/[+-]\d+(?:\.\d+)?%/);
  const numberMatch = rawText.match(/\b\d{1,3}(?:,\d{3})+(?:\.\d+)?\b|\b\d+(?:\.\d+)?%\b/);
  const hasAlert = /本期关注|预警|下降|流失|诊断|异常|落后/.test(rawText);
  const isCommunityPost =
    !isKpi &&
    (el.classList.contains('community-card') ||
      el.classList.contains('community-post') ||
      (el.tagName.toLowerCase() === 'article' && !!el.querySelector('h2, h3, a')));

  if (hasAlert) score += 45;
  if (deltaMatch && deltaMatch[0].startsWith('-')) score += 28;
  if (isKpi) score += 22;
  if (isCommunityPost) {
    score += 24;
    if (el.querySelector('img, video')) score += 12;
    if (/AI|算力|万卡|组网|架构|推理|存储|无线|计算/.test(rawText)) score += 16;
  }

  let summary: string;
  if (isKpi && (kpiValueText || numberMatch)) {
    const val = kpiValueText || numberMatch![0];
    const deltaPart = deltaMatch ? `（${deltaMatch[0]}）` : '';
    const isDrop = deltaMatch && deltaMatch[0].startsWith('-');
    summary = isDrop
      ? `留意「${title}」当前 ${val}${deltaPart}，点我帮你深挖波动原因！`
      : `关注「${title}」当前 ${val}${deltaPart}，要一起看趋势细节吗？`;
  } else if (hasAlert && deltaMatch) {
    summary = `快看「${title}」：指标波动 ${deltaMatch[0]}，点我帮你做根因诊断！`;
  } else if (isCommunityPost) {
    const pEl = el.querySelector<HTMLElement>('p');
    const excerpt = pEl?.textContent?.replace(/\s+/g, ' ').trim();
    if (excerpt && excerpt.length > 10) {
      summary = `推荐读《${title}》：${excerpt.slice(0, 22)}…`;
    } else {
      summary = `这篇《${title}》很值得先看，点我帮你 30 秒提炼精华！`;
    }
  } else if (numberMatch) {
    summary = `帮你留意「${title}」关键数据 ${numberMatch[0]}，需要展开解读吗？`;
  } else {
    summary = `这里有重点「${title}」，点我为你划重点并给出建议！`;
  }

  return { title, summary, score };
}

/** Scans real visible cards & ranks them purposefully by attention value (never random wandering!). */
function scanSpotlightTargets(): SpotlightSpot[] {
  const { w, h } = getViewport();
  const targets: SpotlightSpot[] = [];

  if (typeof document !== 'undefined') {
    const selector = [
      '.kpi-card',
      '.kpi',
      '.panel',
      '.el-card',
      '.community-card',
      '.community-post',
      'article',
    ].join(', ');
    const nodes = Array.from(document.querySelectorAll<HTMLElement>(selector));
    const usedRects: DOMRect[] = [];

    for (const el of nodes) {
      if (el.closest('[data-testid="xiaojia-drawer"]') || el.closest('.xj-roam-layer')) continue;
      const r = el.getBoundingClientRect();
      if (r.width < 160 || r.height < 52) continue;
      if (r.top < 114 || r.top > h - 104) continue;
      if (r.left < 8 || r.right > w - 8) continue;
      // Skip wrapper panel if we already selected a more specific child KPI inside it (or vice versa too close)
      if (usedRects.some((u) => Math.abs(u.top - r.top) < 16 && Math.abs(u.left - r.left) < 30)) continue;
      usedRects.push(r);

      const { title, summary, score } = inspectCardContent(el);
      const key = `${route.path}::${title}::${Math.round(r.left / 40)}`;
      const ratio = r.width > 340 ? 0.80 : 0.72;
      const x = Math.min(w - PERCH_SIZE - 26, Math.max(26, r.left + r.width * ratio - PERCH_SIZE * 0.5));
      const y = r.top - PERCH_SIZE + 6;
      const unguidedBonus = guidedCardKeys.has(key) ? -60 : 35;

      targets.push({
        kind: 'card',
        el,
        key,
        title,
        summary,
        score: score + unguidedBonus,
        x,
        y,
        size: PERCH_SIZE,
        anchorRatio: ratio,
      });
    }
  }

  targets.sort((a, b) => b.score - a.score);
  return targets;
}

function makeDoorframeSpot(side: 'left' | 'right' = 'right'): SpotlightSpot {
  const { w, h } = getViewport();
  return {
    kind: 'edge',
    edge: side,
    key: `edge:${side}`,
    title: '',
    summary: '',
    score: 0,
    x: side === 'right' ? w - FLOOR_SIZE + 16 : -16,
    y: Math.max(176, h * 0.58),
    size: FLOOR_SIZE,
  };
}

function pickNextPurposefulSpot(forceNextCard = false): SpotlightSpot {
  const targets = scanSpotlightTargets().filter((t) => t.el !== perchedEl);
  const unguided = targets.filter((t) => !guidedCardKeys.has(t.key));

  // If user didn't explicitly click and we already guided 3 highlights in this viewport -> rest politely at doorframe!
  if (!forceNextCard && (unguided.length === 0 || stopsInCurrentViewport >= 3)) {
    return makeDoorframeSpot('right');
  }

  if (unguided.length > 0) return unguided[0];
  if (forceNextCard && targets.length > 0) {
    // User clicked to keep touring -> reset guided set for a fresh round!
    guidedCardKeys.clear();
    return targets[0];
  }
  return makeDoorframeSpot('right');
}

/** Deterministic bubble placement honoring user's configurable guidePosition:
 * - 'dock'   (Option A): Always anchored cleanly at bottom-center Dynamic Island bar (zero mouse movement for "下一条 →").
 * - 'follow' (Option B, default): Always anchored right beside the pet (left/right/above/below, zero pet overlap, never jumps to bottom dock on desktop).
 */
function computeSmartBubblePlacement() {
  const { w: vw, h: vh } = getViewport();
  const bw = Math.min(520, vw - 28);
  const bh = 50;

  // Option A (Fixed Bottom Center Dock) or narrow mobile screens
  if (state.guidePosition === 'dock' || vw < 760) {
    bubbleMode.value = 'dock';
    bubbleDockEdge.value = 'bottom';
    return;
  }

  // Option B (Default: Always Follow Pet — consistent spatial bond, strict 0px pet overlap!)
  const px = posX.value;
  const py = posY.value;
  const ps = petSize.value;

  const pad = 18;
  const petL = px - pad;
  const petT = py - pad;
  const petR = px + ps + pad;
  const petB = py + ps + pad;

  const clampX = (x: number) => Math.max(14, Math.min(vw - bw - 14, x));
  const clampY = (y: number) => Math.max(76, Math.min(vh - bh - 16, y));

  const rawCandidates = [
    { x: px + ps + 22, y: clampY(py + (ps - bh) * 0.5), bias: 0 },   // pure right of pet
    { x: px - bw - 22, y: clampY(py + (ps - bh) * 0.5), bias: 0 },   // pure left of pet
    { x: clampX(px + ps - bw), y: py - bh - 22, bias: 180 },         // pure above-left
    { x: clampX(px), y: py - bh - 22, bias: 180 },                   // pure above-right
    { x: clampX(px + ps - bw), y: py + ps + 22, bias: 260 },         // pure below-left
    { x: clampX(px), y: py + ps + 22, bias: 260 },                   // pure below-right
  ];

  const validCandidates = rawCandidates.filter((c) => {
    const cl = c.x;
    const ct = c.y;
    const cr = cl + bw;
    const cb = ct + bh;
    if (cl < 12 || cr > vw - 12 || ct < 72 || cb > vh - 14) return false;
    const ovW = Math.min(cr, petR) - Math.max(cl, petL);
    const ovH = Math.min(cb, petB) - Math.max(ct, petT);
    return !(ovW > 0 && ovH > 0);
  });

  if (validCandidates.length === 0) {
    // Ultra-tight fallback only if viewport literally cannot fit beside pet
    bubbleMode.value = 'dock';
    bubbleDockEdge.value = 'bottom';
    return;
  }

  // Pick the valid beside-pet candidate with the least foreground overlap (ALWAYS stays in 'floating' mode!)
  const obstacles: Array<{ l: number; t: number; r: number; b: number; weight: number }> = [];
  if (typeof document !== 'undefined') {
    const nodes = document.querySelectorAll<HTMLElement>(
      'h1, h2, h3, h4, p, strong, .metric-label, .kpi-value, .section-heading, img, video, button, nav, header',
    );
    for (const el of nodes) {
      if (el.closest('.xj-roam-layer') || el.closest('[data-testid="xiaojia-drawer"]')) continue;
      const r = el.getBoundingClientRect();
      if (r.width < 12 || r.height < 10) continue;
      if (r.bottom < 0 || r.top > vh || r.right < 0 || r.left > vw) continue;
      const tag = el.tagName.toLowerCase();
      const weight = tag === 'h1' || tag === 'h2' || tag === 'h3' || tag === 'p' || tag === 'strong' ? 2.2 : 1.1;
      obstacles.push({ l: r.left, t: r.top, r: r.right, b: r.bottom, weight });
    }
  }

  let best = validCandidates[0];
  let bestScore = Infinity;
  for (const cand of validCandidates) {
    const cl = cand.x;
    const ct = cand.y;
    const cr = cand.x + bw;
    const cb = cand.y + bh;
    let score = cand.bias;
    for (const ob of obstacles) {
      const ovW = Math.max(0, Math.min(cr, ob.r) - Math.max(cl, ob.l));
      if (ovW <= 0) continue;
      const ovH = Math.max(0, Math.min(cb, ob.b) - Math.max(ct, ob.t));
      if (ovH <= 0) continue;
      score += ovW * ovH * ob.weight;
    }
    if (score < bestScore) {
      bestScore = score;
      best = cand;
    }
  }

  bubbleMode.value = 'floating';
  bubblePosX.value = Math.round(best.x);
  bubblePosY.value = Math.round(best.y);
}

function toggleGuidePosition() {
  setGuidePosition(state.guidePosition === 'follow' ? 'dock' : 'follow');
  if (bubbleVisible.value) {
    computeSmartBubblePlacement();
  }
}

function clearAutoHideTimer() {
  if (autoHideTimer) {
    window.clearTimeout(autoHideTimer);
    autoHideTimer = null;
  }
}

function scheduleAutoHide() {
  clearAutoHideTimer();
  // During user-initiated roaming, keep the floating guide pill open so user can click "下一条 →" anytime
  if (userRoamActive.value) return;
  autoHideTimer = window.setTimeout(() => {
    if (!bubbleHovered.value) {
      bubbleVisible.value = false;
    }
  }, 10000);
}

function openGuideBubble() {
  state.peekWhisperDismissed = false;
  computeSmartBubblePlacement();
  bubbleVisible.value = true;
  scheduleAutoHide();
}

function hideGuideBubble() {
  clearAutoHideTimer();
  bubbleVisible.value = false;
}

/** Park pet calmly at the right side edge and end active roaming. */
function dockToSide(animate = true) {
  clearTimers();
  hideGuideBubble();
  userRoamActive.value = false;
  clearPerchedElement(false);
  const { w, h } = getViewport();
  petSize.value = FLOOR_SIZE;
  moveDurationMs.value = animate ? 420 : 0;
  posX.value = Math.max(16, w - FLOOR_SIZE - 16);
  posY.value = Math.max(96, h - FLOOR_SIZE - 20);
  perchedKind.value = 'edge';
  isPeekingEdge.value = 'right';
  flipX.value = false;
  action.value = 'idle';
  currentSpotTitle.value = null;
  currentSpotSummary.value = null;
  if (animate) {
    window.setTimeout(() => {
      if (!isMoving.value) moveDurationMs.value = 0;
    }, 440);
  }
}

/** 4-phase organic motion -> sprout exclusive 3D micro-habitat -> perform matched action -> introduce content if requested! */
function guideToSpot(spot: SpotlightSpot, showBubbleOnArrive = false) {
  if (isDragging.value) return;
  clearTimers();
  hideGuideBubble();
  clearPerchedElement(true);

  const dx = spot.x - posX.value;
  const dy = spot.y - posY.value;
  const dist = Math.hypot(dx, dy);
  const isJump = spot.kind === 'card' || Math.abs(dy) > 58;

  // Phase 1: Anticipation crouch & turn
  isMoving.value = true;
  isPeekingEdge.value = 'none';
  flipX.value = dx < -4;
  crouchScaleY.value = 0.86;
  action.value = 'idle';

  animTimer = window.setTimeout(() => {
    // Phase 2: Moving posture (run/crawl/hop) + parabolic lift
    crouchScaleY.value = 1;
    action.value = 'run';
    petSize.value = spot.size;
    const dur = Math.min(1650, Math.max(620, Math.round(dist * 2.2)));
    moveDurationMs.value = dur;
    posX.value = spot.x;
    posY.value = spot.y;

    if (isJump) {
      jumpLiftY.value = -Math.min(52, Math.max(24, Math.abs(dy) * 0.24 + 22));
      window.setTimeout(() => {
        jumpLiftY.value = 0;
      }, Math.round(dur * 0.48));
    }

    // Phase 3: Arrive -> sprout NEXT exclusive 3D habitat -> play matched action to attract attention -> introduce card!
    animTimer2 = window.setTimeout(() => {
      isMoving.value = false;
      moveDurationMs.value = 0;
      jumpLiftY.value = 0;
      crouchScaleY.value = 0.88;
      window.setTimeout(() => {
        crouchScaleY.value = 1;
      }, 170);

      perchedKind.value = spot.kind;
      if (spot.kind === 'card' && spot.el) {
        const nextHabitat = habitatDeck.nextFor(state.avatarPresetId);
        applyPerchedLanding(spot.el, spot.anchorRatio ?? 0.78, spot.title, spot.summary, nextHabitat);
        guidedCardKeys.add(spot.key);
        stopsInCurrentViewport += 1;
        flipX.value = false;
        customBubbleText.value = null;

        // Perform the habitat-matched attention gesture first, then settle into slow calm idle!
        action.value = nextHabitat.matchedAction;
        if (nextHabitat.matchedAction !== 'idle') {
          window.setTimeout(() => {
            if (!isMoving.value && !isDragging.value && isPeekingEdge.value === 'none') {
              action.value = 'idle';
            }
          }, 2200);
        }
      } else if (spot.kind === 'edge') {
        isPeekingEdge.value = spot.edge ?? 'right';
        flipX.value = spot.edge === 'left';
        action.value = 'peek';
        customBubbleText.value = persona.value.peekLines[lineCounter++ % persona.value.peekLines.length];
      } else {
        isPeekingEdge.value = 'none';
        flipX.value = false;
        action.value = 'idle';
        customBubbleText.value = persona.value.floorLines[lineCounter++ % persona.value.floorLines.length];
      }

      if (showBubbleOnArrive) {
        openGuideBubble();
      }
    }, dur);
  }, 180);
}

function clearTimers() {
  if (animTimer) window.clearTimeout(animTimer);
  if (animTimer2) window.clearTimeout(animTimer2);
  animTimer = null;
  animTimer2 = null;
}

/** Jump to next highlight card with fresh exclusive 3D habitat and keep guide bubble open on arrival! */
function goNextHighlight() {
  if (isMoving.value) return;
  clearTimers();
  hideGuideBubble();
  isPeekingEdge.value = 'none';
  action.value = activeHabitat.value?.matchedAction ?? 'happy';
  animTimer = window.setTimeout(() => {
    const next = pickNextPurposefulSpot(true);
    guideToSpot(next, true);
  }, 260);
}

/** Single-click:
 * - If resting at side (default) -> start user-initiated roaming: hop to first highlight & open floating guide pill!
 * - If already roaming -> advance to NEXT highlight card (keeping floating guide pill open on arrival)!
 */
function handleSingleTap() {
  if (isMoving.value) return;
  clearTimers();

  if (state.petMode === 'peek') {
    action.value = 'happy';
    openGuideBubble();
    animTimer = window.setTimeout(() => {
      action.value = 'idle';
    }, 2200);
    return;
  }

  if (!userRoamActive.value) {
    userRoamActive.value = true;
    stopsInCurrentViewport = 0;
    guidedCardKeys.clear();
    goNextHighlight();
    return;
  }

  if (!bubbleVisible.value) {
    customBubbleText.value = null;
    action.value = activeHabitat.value?.matchedAction ?? 'happy';
    openGuideBubble();
    return;
  }

  goNextHighlight();
}

function onPetClick() {
  if (didDragMove) {
    didDragMove = false;
    return;
  }
  if (clickTimer) {
    window.clearTimeout(clickTimer);
    clickTimer = null;
    openContextualWorkbench();
    return;
  }
  clickTimer = window.setTimeout(() => {
    clickTimer = null;
    handleSingleTap();
  }, 220);
}

function openContextualWorkbench() {
  if (currentSpotTitle.value) {
    const ctxPrompt = currentSpotSummary.value
      ? `请帮我深度解读「${currentSpotTitle.value}」（页面导读：${currentSpotSummary.value}），给出 3 点核心洞察与下一步建议`
      : persona.value.promptForCard(currentSpotTitle.value);
    openWorkbench({ tab: 'chat', prompt: ctxPrompt });
  } else {
    openWorkbench({ tab: 'feed' });
  }
}

function onPointerDown(e: PointerEvent) {
  if (e.button !== 0) return;
  isDragging.value = true;
  didDragMove = false;
  hideGuideBubble();
  dragStartX = e.clientX;
  dragStartY = e.clientY;
  dragOriginX = posX.value;
  dragOriginY = posY.value;
  moveDurationMs.value = 0;
  (e.currentTarget as HTMLElement)?.setPointerCapture?.(e.pointerId);
}

function onPointerMove(e: PointerEvent) {
  if (!isDragging.value) return;
  const dx = e.clientX - dragStartX;
  const dy = e.clientY - dragStartY;
  if (Math.hypot(dx, dy) > 6) {
    didDragMove = true;
    clearPerchedElement(false);
    isPeekingEdge.value = 'none';
    action.value = 'happy';
  }
  if (didDragMove) {
    const { w, h } = getViewport();
    posX.value = Math.min(w - petSize.value + 16, Math.max(-16, dragOriginX + dx));
    posY.value = Math.min(h - petSize.value - 8, Math.max(76, dragOriginY + dy));
  }
}

function onPointerUp(e: PointerEvent) {
  if (!isDragging.value) return;
  isDragging.value = false;
  (e.currentTarget as HTMLElement)?.releasePointerCapture?.(e.pointerId);
  if (!didDragMove) return;

  const spots = scanSpotlightTargets();
  let best = spots[0];
  let bestDist = Infinity;
  for (const s of spots) {
    const d = Math.hypot(s.x - posX.value, s.y - posY.value);
    if (d < bestDist) {
      bestDist = d;
      best = s;
    }
  }
  if (best && bestDist < 200) {
    guideToSpot(best, false);
  } else {
    guideToSpot(makeDoorframeSpot(posX.value < getViewport().w * 0.5 ? 'left' : 'right'), false);
  }
}

function syncPerchedPositionOnScroll() {
  if (isDragging.value || isMoving.value) return;
  if (bubbleVisible.value) hideGuideBubble();
  const { w, h } = getViewport();
  if (perchedEl) {
    const r = perchedEl.getBoundingClientRect();
    if (r.top < 96 || r.top > h - 76) {
      clearPerchedElement(true);
      moveDurationMs.value = 380;
      petSize.value = FLOOR_SIZE;
      posX.value = w - FLOOR_SIZE + 16;
      posY.value = Math.max(176, h * 0.58);
      perchedKind.value = 'edge';
      isPeekingEdge.value = 'right';
      flipX.value = false;
      action.value = 'peek';
      window.setTimeout(() => {
        moveDurationMs.value = 0;
      }, 400);
    } else {
      moveDurationMs.value = 0;
      posX.value = Math.min(w - PERCH_SIZE - 20, Math.max(20, r.left + r.width * perchedRatio - PERCH_SIZE * 0.5));
      posY.value = r.top - PERCH_SIZE + 6;
    }
  }

  // Never auto-roam on scroll; pet only roams when user explicitly clicks it
  if (scrollWakeTimer) {
    window.clearTimeout(scrollWakeTimer);
    scrollWakeTimer = null;
  }
}

function onDocumentPointerDown(e: PointerEvent) {
  if (!bubbleVisible.value) return;
  // During active roaming, keep the floating guide pill visible until user clicks "×"
  if (userRoamActive.value) return;
  const target = e.target as HTMLElement | null;
  if (!target) return;
  if (
    target.closest('[data-testid="xiaojia-peek"]') ||
    target.closest('[data-testid="xiaojia-pet-bubble"]') ||
    target.closest('[data-testid="xiaojia-dock-pill"]')
  ) {
    return;
  }
  hideGuideBubble();
}

function onScroll() {
  if (scrollRaf) return;
  scrollRaf = window.requestAnimationFrame(() => {
    scrollRaf = null;
    syncPerchedPositionOnScroll();
  });
}

function placeAndGuideInitial() {
  // Default: stay calmly docked on the right side edge; never roam until clicked!
  stopsInCurrentViewport = 0;
  dockToSide(false);
}

function rebindCalmlyAfterRouteChange() {
  if (state.open || state.petMode === 'hidden' || isDragging.value) return;
  // On route change, calmly dock back to the right side edge until user clicks to roam
  dockToSide(false);
}

function startLifeSchedulers() {
  // Periodic gentle habitat-matched gesture every ~22s while actively perched during user roaming
  if (theaterTimer) window.clearInterval(theaterTimer);
  theaterTimer = window.setInterval(() => {
    if (!userRoamActive.value || state.open || state.petMode === 'hidden' || isDragging.value || isMoving.value || isPeekingEdge.value !== 'none') {
      return;
    }
    const matched = activeHabitat.value?.matchedAction ?? 'happy';
    action.value = matched === 'idle' ? 'happy' : matched;
    window.setTimeout(() => {
      if (!isMoving.value && !isDragging.value && isPeekingEdge.value === 'none') {
        action.value = 'idle';
      }
    }, 2400);
  }, 22000);

  // Autonomous roaming disabled: pet only advances when user clicks the pet or "下一条 →"
  if (guideTimer) {
    window.clearInterval(guideTimer);
    guideTimer = null;
  }
}

watch(
  () => route.path,
  (nextPath, prevPath) => {
    if (!prevPath || nextPath === prevPath) return;
    clearTimers();
    if (initialGuideTimer) {
      window.clearTimeout(initialGuideTimer);
      initialGuideTimer = null;
    }
    if (routeSettleTimer) {
      window.clearTimeout(routeSettleTimer);
      routeSettleTimer = null;
    }
    isMoving.value = false;
    moveDurationMs.value = 0;
    jumpLiftY.value = 0;
    crouchScaleY.value = 1;
    hideGuideBubble();
    stopsInCurrentViewport = 0;
    if (state.open || state.petMode === 'hidden' || isDragging.value) return;

    // Wait briefly for the new channel/view DOM to finish rendering, then silently rebind in place (ZERO jumping!)
    routeSettleTimer = window.setTimeout(() => {
      routeSettleTimer = null;
      rebindCalmlyAfterRouteChange();
    }, 320);
  },
);

watch(
  () => state.avatarPresetId,
  (nextPetId) => {
    customBubbleText.value = null;
    if (perchedEl) {
      // Immediately swap to the newly selected pet's own exclusive habitat (zero cross-pet reuse!)
      const nextHab = habitatDeck.nextFor(nextPetId);
      activeHabitat.value = nextHab;
      action.value = nextHab.matchedAction;
    }
  },
);

watch(
  () => state.guidePosition,
  () => {
    if (bubbleVisible.value) {
      computeSmartBubblePlacement();
    }
  },
);

watch(
  () => state.petMode,
  (mode) => {
    if (mode === 'peek') {
      clearPerchedElement(false);
      const { w, h } = getViewport();
      petSize.value = FLOOR_SIZE;
      posX.value = Math.max(16, w - FLOOR_SIZE - 22);
      posY.value = Math.max(96, h - FLOOR_SIZE - 16);
      isPeekingEdge.value = 'none';
      action.value = 'idle';
    } else if (mode === 'hidden') {
      clearPerchedElement(false);
    }
  },
);

onMounted(() => {
  placeAndGuideInitial();
  startLifeSchedulers();
  window.addEventListener('scroll', onScroll, { passive: true });
  window.addEventListener('resize', syncPerchedPositionOnScroll, { passive: true });
  document.addEventListener('pointerdown', onDocumentPointerDown, { passive: true });
});

onBeforeUnmount(() => {
  clearTimers();
  clearAutoHideTimer();
  clearPerchedElement(false);
  if (theaterTimer) window.clearInterval(theaterTimer);
  if (guideTimer) window.clearInterval(guideTimer);
  if (scrollWakeTimer) window.clearTimeout(scrollWakeTimer);
  if (routeSettleTimer) window.clearTimeout(routeSettleTimer);
  if (initialGuideTimer) window.clearTimeout(initialGuideTimer);
  if (clickTimer) window.clearTimeout(clickTimer);
  if (scrollRaf) window.cancelAnimationFrame(scrollRaf);
  window.removeEventListener('scroll', onScroll);
  window.removeEventListener('resize', syncPerchedPositionOnScroll);
  document.removeEventListener('pointerdown', onDocumentPointerDown);
});
</script>

<template>
  <Transition name="xj-peek-fade">
    <div
      v-if="state.petMode !== 'hidden' && !state.open"
      class="xj-roam-layer"
      aria-live="polite"
    >
      <!-- Leaving Paw Prints when hopping to the next highlight -->
      <span
        v-for="paw in pawTrails"
        :key="paw.id"
        class="xj-paw-trail"
        :style="{ left: `${paw.x}px`, top: `${paw.y}px` }"
        aria-hidden="true"
      >
        {{ paw.badge }}
      </span>

      <!-- Doorframe Soft Seam Glow when resting at edge -->
      <span
        v-if="isPeekingEdge !== 'none'"
        class="xj-doorframe-glow"
        :class="`is-${isPeekingEdge}`"
        :style="{ top: `${posY - 12}px`, '--xj-pet-glow': persona.borderGlow }"
        aria-hidden="true"
      />

      <div
        class="xj-pet-anchor"
        :class="{ 'is-dragging': isDragging }"
        :style="{
          width: `${petSize}px`,
          height: `${petSize}px`,
          transform: `translate3d(${posX}px, ${posY}px, 0)`,
          transition: moveDurationMs > 0 ? `transform ${moveDurationMs}ms cubic-bezier(0.32, 0.84, 0.34, 1)` : 'none',
          '--xj-accent': persona.accentHex,
          '--xj-soft-bg': persona.softBg,
          '--xj-glow': persona.borderGlow,
        }"
        data-testid="xiaojia-peek"
      >
        <!-- Exclusive 3D Micro-Habitat Stage with 120Hz GPU Micro-Motions -->
        <XiaoJiaHabitatStage :habitat="activeHabitat" :visible="showHabitat" />

        <!-- Silent Mode: Tiny Textless Liquid-Glass Micro-Badge Above Head (Invites Click Without Occlusion!) -->
        <Transition name="xj-cue-pop">
          <button
            v-if="showAttractCue"
            type="button"
            class="xj-attract-cue"
            data-testid="xiaojia-attract-cue"
            aria-label="点击听小稼导读"
            @click.stop="handleSingleTap"
          >
            <span class="xj-cue-ring" aria-hidden="true" />
            <span class="xj-cue-glyph" aria-hidden="true">{{ persona.badge }}</span>
          </button>
        </Transition>

        <!-- Parabolic Jump + Elastic Landing Wrapper -->
        <div
          class="xj-pet-physics"
          :style="{
            transform: `translate3d(0, ${jumpLiftY}px, 0) scaleY(${crouchScaleY})`,
          }"
        >
          <button
            type="button"
            class="xj-pet-trigger"
            :style="{ width: `${petSize}px`, height: `${petSize}px` }"
            :aria-label="`和小稼萌宠互动（单击展开本卡导读，双击打开工作台）`"
            :title="activeHabitat ? `${activeHabitat.name} · 点我听本卡导读` : '点我听小稼导读 · 双击打开工作台'"
            @click="onPetClick"
            @pointerdown="onPointerDown"
            @pointermove="onPointerMove"
            @pointerup="onPointerUp"
          >
            <XiaoJiaAvatar
              :size="petSize"
              :action="action"
              :flip-x="flipX"
              :show-ground-shadow="!showHabitat && perchedKind === 'floor' && !isMoving"
            />
          </button>
        </div>
      </div>

      <!-- Plan C: Translucent Apple Liquid-Glass Guide Bubble (Smart Whitespace Floating OR Safe-Zone Dynamic Island Pill) -->
      <Transition name="xj-cloud-pop">
        <div
          v-if="bubbleVisible && !state.peekWhisperDismissed && !isDragging"
          class="xj-liquid-guide"
          :class="[
            bubbleMode === 'dock' ? `is-dock is-dock-${bubbleDockEdge}` : 'is-floating',
          ]"
          :style="
            bubbleMode === 'floating'
              ? {
                  left: `${bubblePosX}px`,
                  top: `${bubblePosY}px`,
                  '--xj-accent': persona.accentHex,
                  '--xj-glow': persona.borderGlow,
                }
              : {
                  '--xj-accent': persona.accentHex,
                  '--xj-glow': persona.borderGlow,
                }
          "
          :data-testid="bubbleMode === 'dock' ? 'xiaojia-dock-pill' : 'xiaojia-pet-bubble'"
          :data-bubble-mode="bubbleMode"
          @mouseenter="bubbleHovered = true; clearAutoHideTimer()"
          @mouseleave="bubbleHovered = false; scheduleAutoHide()"
        >
          <span class="xj-cloud-badge" aria-hidden="true">{{ persona.badge }}</span>
          <span class="xj-cloud-text">{{ displayBubbleText }}</span>
          <button
            v-if="state.petMode === 'roam'"
            type="button"
            class="xj-cloud-next"
            data-testid="xiaojia-bubble-next"
            @click.stop="goNextHighlight"
          >
            下一条 →
          </button>
          <button
            type="button"
            class="xj-cloud-cta"
            data-testid="xiaojia-bubble-open"
            @click.stop="openContextualWorkbench"
          >
            {{ persona.ctaLabel }}
          </button>
          <button
            type="button"
            class="xj-cloud-next"
            data-testid="xiaojia-bubble-pin"
            :title="state.guidePosition === 'follow' ? '切换为底部居中固定导览条' : '切换为跟随萌宠身旁'"
            @click.stop="toggleGuidePosition"
          >
            {{ state.guidePosition === 'follow' ? '固定底部' : '跟随萌宠' }}
          </button>
          <button
            type="button"
            class="xj-cloud-close"
            aria-label="收起导读并返回侧边"
            @click.stop="dockToSide(true); dismissWhisper()"
          >
            ×
          </button>
        </div>
      </Transition>
    </div>
  </Transition>
</template>

<style scoped>
.xj-roam-layer {
  position: fixed;
  inset: 0;
  z-index: 95;
  pointer-events: none;
  overflow: hidden;
}

.xj-pet-anchor {
  position: fixed;
  left: 0;
  top: 0;
  pointer-events: auto;
  will-change: transform;
}

.xj-pet-physics {
  position: relative;
  z-index: 3;
  width: 100%;
  height: 100%;
  transform-origin: center bottom;
  transition: transform 0.28s cubic-bezier(0.22, 1.4, 0.36, 1);
}

.xj-pet-trigger {
  padding: 0;
  border: none;
  background: transparent;
  cursor: grab;
  display: flex;
  align-items: center;
  justify-content: center;
  touch-action: none;
  transition: transform 0.22s cubic-bezier(0.22, 1.35, 0.36, 1);
}
.xj-pet-trigger:hover {
  transform: scale(1.06) translateY(-2px);
}
.xj-pet-anchor.is-dragging .xj-pet-trigger {
  cursor: grabbing;
  transform: scale(1.1);
}

/* Silent Mode: Tiny Textless Liquid-Glass Micro-Badge Above Head */
.xj-attract-cue {
  position: absolute;
  top: -11px;
  right: 2px;
  z-index: 5;
  width: 22px;
  height: 22px;
  padding: 0;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.86);
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(8px) saturate(150%);
  -webkit-backdrop-filter: blur(8px) saturate(150%);
  box-shadow:
    0 4px 12px -2px var(--xj-glow, rgba(255, 149, 0, 0.34)),
    0 1px 4px rgba(0, 0, 0, 0.08);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  pointer-events: auto;
  animation: xj-cue-bob 2.6s ease-in-out infinite;
}

.xj-cue-ring {
  position: absolute;
  inset: -3px;
  border-radius: 50%;
  border: 1.5px solid var(--xj-accent, #ff9500);
  opacity: 0;
  animation: xj-cue-pulse 2.6s ease-out infinite;
}

.xj-cue-glyph {
  font-size: 11px;
  line-height: 1;
  position: relative;
  z-index: 1;
}

@keyframes xj-cue-bob {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-3px) scale(1.06); }
}

@keyframes xj-cue-pulse {
  0% { opacity: 0.45; transform: scale(0.92); }
  70% { opacity: 0; transform: scale(1.38); }
  100% { opacity: 0; transform: scale(1.38); }
}

.xj-cue-pop-enter-active,
.xj-cue-pop-leave-active {
  transition: opacity 0.22s ease, transform 0.26s cubic-bezier(0.22, 1.4, 0.36, 1);
}
.xj-cue-pop-enter-from,
.xj-cue-pop-leave-to {
  opacity: 0;
  transform: scale(0.5) translateY(4px);
}

/* Plan C: Translucent Apple Liquid-Glass Guide (Faintly shows underlying content while text stays crisp!) */
.xj-liquid-guide {
  position: fixed;
  z-index: 98;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 9px 7px 12px;
  border-radius: 22px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.68) 0%, rgba(255, 255, 255, 0.54) 100%);
  backdrop-filter: blur(8px) saturate(155%);
  -webkit-backdrop-filter: blur(8px) saturate(155%);
  border: 1px solid rgba(255, 255, 255, 0.78);
  box-shadow:
    0 10px 28px -10px var(--xj-glow, rgba(15, 23, 42, 0.22)),
    0 3px 12px -4px rgba(15, 23, 42, 0.08),
    inset 0 1px 0 rgba(255, 255, 255, 0.92);
  white-space: nowrap;
  max-width: min(440px, calc(100vw - 28px));
  pointer-events: auto;
  font-family: 'SF Pro Rounded', 'PingFang SC', 'Hiragino Maru Gothic ProN', system-ui, sans-serif;
}

.xj-liquid-guide.is-dock {
  left: 50%;
  transform: translateX(-50%);
}
.xj-liquid-guide.is-dock-bottom {
  bottom: 18px;
}
.xj-liquid-guide.is-dock-top {
  top: 74px;
}

.xj-cloud-badge {
  font-size: 14px;
  line-height: 1;
  flex-shrink: 0;
}

.xj-cloud-text {
  font-size: 12.5px;
  font-weight: 650;
  letter-spacing: 0.01em;
  color: #1d1d1f;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.72);
  overflow: hidden;
  text-overflow: ellipsis;
}

.xj-cloud-next {
  border: 1px solid rgba(29, 29, 31, 0.12);
  border-radius: 999px;
  padding: 3.5px 9px;
  background: rgba(255, 255, 255, 0.64);
  color: #1d1d1f;
  font: inherit;
  font-size: 11px;
  font-weight: 650;
  cursor: pointer;
  flex-shrink: 0;
  transition: transform 0.16s ease, background 0.16s ease;
}
.xj-cloud-next:hover {
  background: rgba(255, 255, 255, 0.92);
  transform: scale(1.04);
}
.xj-cloud-next:active {
  transform: scale(0.95);
}

.xj-cloud-cta {
  border: none;
  border-radius: 999px;
  padding: 4px 11px;
  background: var(--xj-accent, #ff9500);
  color: #ffffff;
  font: inherit;
  font-size: 11.5px;
  font-weight: 700;
  cursor: pointer;
  flex-shrink: 0;
  box-shadow: 0 4px 10px -4px var(--xj-glow, rgba(255, 149, 0, 0.5));
  transition: transform 0.18s cubic-bezier(0.22, 1.4, 0.36, 1), filter 0.18s ease;
}
.xj-cloud-cta:hover {
  transform: scale(1.05);
  filter: brightness(1.04);
}
.xj-cloud-cta:active {
  transform: scale(0.94);
}

.xj-cloud-close {
  border: none;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: rgba(43, 36, 32, 0.08);
  color: #6b5f58;
  font-size: 13px;
  line-height: 1;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.xj-paw-trail {
  position: fixed;
  font-size: 16px;
  pointer-events: none;
  animation: xj-paw-fade 2s ease-out forwards;
}

@keyframes xj-paw-fade {
  0% { opacity: 0.9; transform: translate(-50%, 0) scale(0.75) rotate(-10deg); }
  25% { opacity: 0.82; transform: translate(-50%, -6px) scale(1.08) rotate(4deg); }
  100% { opacity: 0; transform: translate(-50%, -18px) scale(0.9) rotate(12deg); }
}

.xj-doorframe-glow {
  position: fixed;
  width: 10px;
  height: 112px;
  border-radius: 999px;
  background: radial-gradient(ellipse at center, var(--xj-pet-glow) 0%, transparent 72%);
  pointer-events: none;
}
.xj-doorframe-glow.is-right { right: 0; }
.xj-doorframe-glow.is-left { left: 0; }

.xj-cloud-pop-enter-active,
.xj-cloud-pop-leave-active {
  transition: opacity 0.24s ease, transform 0.28s cubic-bezier(0.22, 1.4, 0.36, 1);
}
.xj-cloud-pop-enter-from,
.xj-cloud-pop-leave-to {
  opacity: 0;
  transform: translateY(6px) scale(0.92);
}

.xj-peek-fade-enter-active,
.xj-peek-fade-leave-active {
  transition: opacity 0.24s ease;
}
.xj-peek-fade-enter-from,
.xj-peek-fade-leave-to {
  opacity: 0;
}
</style>
