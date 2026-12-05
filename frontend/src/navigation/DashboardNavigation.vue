<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useRoute } from "vue-router";
import { viewer } from "../community/state";
import { activeSimulation, simulationRunQuery, supportsSimulationPage } from "../simulation/runScope";
import { canOpenSimulationSettings, settingsPath } from "../views/simulation/settingsModel";
import { useFluidDroplet } from "../composables/useFluidDroplet";
import { spawnWaterRipple } from "../composables/useLiquidGlass";
import { dashboardGroups, dashboardSection, type DashboardGroupId } from "./dashboardNavigation";

const route = useRoute();
const active = computed(() => dashboardSection(route.path));
const visibleGroups = computed(() => dashboardGroups
  .filter(group => group.id !== 'system' || !viewer.value?.available || viewer.value.canManageSystem)
  .map(group => ({
    ...group,
    links: group.links.filter(link => {
      if (link.path === settingsPath) return canOpenSimulationSettings(viewer.value);
      if (link.path === '/admin/simulator') return !viewer.value?.available;
      return true;
    }),
  })));
const navigation = ref<HTMLElement>();
const groupList = ref<HTMLUListElement>();
const open = ref<DashboardGroupId | "all">();
const { droplet, wake, hoverPill, moveTo, hide, hoverAt, clearHover } = useFluidDroplet();
let trigger: HTMLButtonElement | undefined;
let compactScreen: MediaQueryList | undefined;
let resizeObserver: ResizeObserver | undefined;

function activeAnchorId(): DashboardGroupId | null {
  if (open.value && open.value !== "all") return open.value;
  return active.value?.groupId ?? null;
}

function updateDroplet(animateStretch = true) {
  const list = groupList.value;
  if (!list) return;
  const id = activeAnchorId();
  if (!id) {
    hide();
    return;
  }
  const btn = list.querySelector<HTMLButtonElement>(`button[data-group-id="${id}"]`);
  if (!btn || btn.offsetWidth === 0) {
    hide();
    return;
  }
  const listRect = list.getBoundingClientRect();
  const btnRect = btn.getBoundingClientRect();
  moveTo(btnRect.left - listRect.left, btnRect.width, animateStretch, () => {
    const r = btn.getBoundingClientRect();
    spawnWaterRipple(btn, r.left + r.width / 2, r.top + r.height / 2, "droplet");
  });
}

function onGroupEnter(id: DashboardGroupId) {
  const list = groupList.value;
  if (!list) return;
  if (id === activeAnchorId()) {
    hoverAt(0, 0, true);
    return;
  }
  const btn = list.querySelector<HTMLButtonElement>(`button[data-group-id="${id}"]`);
  if (!btn || btn.offsetWidth === 0) return;
  const listRect = list.getBoundingClientRect();
  const btnRect = btn.getBoundingClientRect();
  hoverAt(btnRect.left - listRect.left, btnRect.width, false);
}
function onNavLeave() {
  clearHover();
}

function close(restoreFocus = false) {
  if (restoreFocus) trigger?.focus();
  open.value = undefined;
  trigger = undefined;
  updateDroplet(true);
}

function toggle(id: DashboardGroupId | "all", event: MouseEvent) {
  if (open.value === id) {
    close();
    return;
  }
  trigger = event.currentTarget as HTMLButtonElement;
  open.value = id;
  clearHover();
  if (id !== "all") updateDroplet(true);
}

function closeOutside(event: Event) {
  if (open.value && event.target instanceof Node && !navigation.value?.contains(event.target)) close();
}

function onEscape(event: KeyboardEvent) {
  if (!open.value) return;
  event.preventDefault();
  close(true);
}

function followLink(event: MouseEvent) {
  if (event.button === 0 && !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) close(true);
}

function onBreakpointChange() {
  close();
  void nextTick(() => updateDroplet(false));
}

watch(() => route.fullPath, () => {
  close();
  void nextTick(() => updateDroplet(true));
});
watch(visibleGroups, () => void nextTick(() => updateDroplet(false)));

onMounted(() => {
  compactScreen = window.matchMedia("(max-width: 560px)");
  compactScreen.addEventListener("change", onBreakpointChange);
  document.addEventListener("pointerdown", closeOutside);
  document.addEventListener("focusin", closeOutside);
  if (groupList.value) {
    resizeObserver = new ResizeObserver(() => updateDroplet(false));
    resizeObserver.observe(groupList.value);
  }
  void nextTick(() => updateDroplet(false));
});
onBeforeUnmount(() => {
  resizeObserver?.disconnect();
  compactScreen?.removeEventListener("change", onBreakpointChange);
  document.removeEventListener("pointerdown", closeOutside);
  document.removeEventListener("focusin", closeOutside);
});
</script>

<template>
  <nav ref="navigation" class="dashboard-nav lg-capsule" aria-label="看板导航" @keydown.esc="onEscape" @mouseleave="onNavLeave">
    <button
      class="nav-trigger mobile-trigger ios-pressable"
      type="button"
      aria-controls="dashboard-groups"
      :aria-expanded="open === 'all'"
      @click="toggle('all', $event)"
    >看板导航<span class="chevron" aria-hidden="true"></span></button>

    <ul id="dashboard-groups" ref="groupList" class="nav-groups" :class="{ 'mobile-open': open === 'all' }">
      <!-- Translucent liquid wake bridge during nav group transitions -->
      <span
        v-if="wake.visible"
        :key="wake.key"
        class="lg-droplet-wake nav-wake"
        :style="{
          left: `${wake.x}px`,
          width: `${wake.width}px`,
        }"
        aria-hidden="true"
      />
      <!-- Subtle magnetic hover pillow (never steals active nav anchor) -->
      <span
        class="lg-hover-droplet nav-hover-droplet"
        :style="{
          width: `${hoverPill.width}px`,
          opacity: hoverPill.visible ? 1 : 0,
          transform: `translate3d(${hoverPill.x}px, 0, 0)`,
        }"
        aria-hidden="true"
      />
      <!-- Tier 3 3D Convex Liquid Crystal Droplet anchored strictly to active/open group -->
      <span
        v-show="droplet.visible"
        class="lg-fluid-droplet nav-droplet"
        :class="{ 'is-gliding': droplet.phase === 'gliding', 'is-settling': droplet.phase === 'settling' }"
        :style="{
          width: `${droplet.width}px`,
          transform: `translate3d(${droplet.x + droplet.pullX}px, 0, 0)`,
        }"
        aria-hidden="true"
      >
        <span
          class="lg-droplet-body"
          :style="droplet.phase === 'gliding' ? { transform: `scale(${droplet.stretchX}, ${droplet.stretchY})` } : undefined"
        />
      </span>
      <li v-for="group in visibleGroups" :key="group.id" class="nav-group">
        <button
          type="button"
          :data-group-id="group.id"
          class="nav-trigger desktop-trigger ios-pressable"
          :class="{ 'active-group': active?.groupId === group.id }"
          :aria-controls="`dashboard-links-${group.id}`"
          :aria-expanded="open === group.id"
          @pointerenter="onGroupEnter(group.id)"
          @click="toggle(group.id, $event)"
        >{{ group.label }}<span class="chevron" aria-hidden="true"></span></button>
        <strong class="mobile-group-title" :class="{ 'active-group': active?.groupId === group.id }">{{ group.label }}</strong>

        <Transition name="ios-popover">
          <ul
            v-show="open === group.id || open === 'all'"
            :id="`dashboard-links-${group.id}`"
            class="dashboard-links lg-popover"
            :aria-label="group.label"
          >
            <li v-for="link in group.links" :key="link.path">
              <RouterLink
                :to="{ path: link.path, query: supportsSimulationPage(link.path) ? simulationRunQuery()
                  : activeSimulation && link.path !== settingsPath ? { simulationExit: '1' } : {} }"
                :class="{ 'current-link': active?.path === link.path }"
                :aria-current="active?.path === link.path ? (route.path === link.path ? 'page' : 'location') : undefined"
                @click="followLink"
              >{{ link.label }}</RouterLink>
            </li>
          </ul>
        </Transition>
      </li>
    </ul>
  </nav>
</template>

<style scoped>
.dashboard-nav {
  position: relative;
  z-index: 20;
  display: inline-flex;
  align-items: center;
  min-height: 46px;
  box-sizing: border-box;
  padding: 4px 6px;
}
.nav-groups, .dashboard-links {
  margin: 0;
  padding: 0;
  list-style: none;
}
.nav-groups {
  position: relative;
  display: flex;
  align-items: center;
  gap: 3px;
}
.nav-droplet,
.nav-wake {
  top: 0;
  height: 100%;
}
.nav-group {
  position: relative;
  z-index: 1;
}
.nav-trigger {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-height: 36px;
  padding: 0 12px;
  border: 1px solid transparent;
  border-radius: 999px;
  background: transparent;
  color: var(--ink-secondary);
  font: inherit;
  font-size: 13px;
  font-weight: 540;
  white-space: nowrap;
  cursor: pointer;
}
.nav-trigger[aria-expanded="true"],
.nav-trigger.active-group {
  color: var(--apple-blue);
  font-weight: 660;
}
@media (hover: hover) {
  .nav-trigger:hover {
    color: var(--ink-primary);
  }
  .nav-trigger.active-group:hover {
    color: var(--apple-blue);
  }
}
.chevron {
  width: 5px;
  height: 5px;
  margin: -3px 1px 0;
  border-right: 1.5px solid currentColor;
  border-bottom: 1.5px solid currentColor;
  transform: rotate(45deg);
  transition: transform 240ms var(--ease-ios-spring);
}
.nav-trigger[aria-expanded="true"] .chevron {
  transform: rotate(225deg);
  margin-top: 2px;
}

.dashboard-links {
  position: absolute;
  inset: calc(100% + 12px) auto auto 0;
  transform-origin: top left;
  min-width: 196px;
  padding: 7px;
  z-index: 50;
}
.nav-group:last-child .dashboard-links {
  inset-inline: auto 0;
  transform-origin: top right;
}
.dashboard-links a {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 12px;
  border-radius: 12px;
  color: var(--ink-primary);
  font-size: 13px;
  font-weight: 520;
  text-decoration: none;
  transition: background-color 140ms ease-out, color 140ms ease-out, transform 180ms var(--ease-ios-spring);
}
@media (hover: hover) {
  .dashboard-links a:hover {
    background: rgba(0, 122, 255, 0.09);
    color: var(--apple-blue);
    transform: translateX(3px);
  }
}
.dashboard-links .current-link {
  background: rgba(0, 122, 255, 0.11);
  color: var(--apple-blue);
  font-weight: 660;
}
.dashboard-links .current-link::after {
  content: "";
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--apple-blue);
}
.nav-trigger:focus-visible,
.dashboard-links a:focus-visible {
  outline: 2px solid var(--apple-blue);
  outline-offset: 2px;
}
.mobile-trigger, .mobile-group-title { display: none; }

@media (max-width: 560px) {
  .dashboard-nav {
    width: auto;
    min-height: 42px;
    padding: 3px 6px;
  }
  .nav-droplet { display: none; }
  .mobile-trigger { display: flex; }
  .desktop-trigger { display: none; }
  .nav-groups {
    display: none;
    position: absolute;
    inset: calc(100% + 8px) 0 auto;
    min-width: min(92vw, 340px);
    max-height: min(68dvh, 440px);
    overflow-y: auto;
    overscroll-behavior: contain;
    padding: 12px;
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.94);
    backdrop-filter: blur(26px) saturate(190%);
    box-shadow: var(--shadow-popover);
  }
  .nav-groups.mobile-open {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
    align-items: start;
  }
  .mobile-group-title {
    display: block;
    padding: 4px 8px;
    border-radius: 8px;
    font-size: 12px;
    color: var(--ink-muted);
  }
  .mobile-group-title.active-group { color: var(--apple-blue); }
  .dashboard-links {
    position: static;
    min-width: 0;
    padding: 0;
    border: 0;
    background: transparent;
    backdrop-filter: none;
    box-shadow: none;
  }
  .dashboard-links a { overflow-wrap: anywhere; }
}
@media (pointer: coarse) {
  .nav-trigger, .dashboard-links a { min-height: 44px; }
}
</style>
