<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useRoute } from "vue-router";
import { viewer } from "../community/state";
import { activeSimulation, simulationRunQuery, supportsSimulationPage } from "../simulation/runScope";
import { canOpenSimulationSettings, settingsPath } from "../views/simulation/settingsModel";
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
const open = ref<DashboardGroupId | "all">();
let trigger: HTMLButtonElement | undefined;
let compactScreen: MediaQueryList | undefined;

function close(restoreFocus = false) {
  if (restoreFocus) trigger?.focus();
  open.value = undefined;
  trigger = undefined;
}

function toggle(id: DashboardGroupId | "all", event: MouseEvent) {
  if (open.value === id) {
    close();
    return;
  }
  trigger = event.currentTarget as HTMLButtonElement;
  open.value = id;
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
}

watch(() => route.fullPath, () => close());
onMounted(() => {
  compactScreen = window.matchMedia("(max-width: 560px)");
  compactScreen.addEventListener("change", onBreakpointChange);
  document.addEventListener("pointerdown", closeOutside);
  document.addEventListener("focusin", closeOutside);
});
onBeforeUnmount(() => {
  compactScreen?.removeEventListener("change", onBreakpointChange);
  document.removeEventListener("pointerdown", closeOutside);
  document.removeEventListener("focusin", closeOutside);
});
</script>

<template>
  <nav ref="navigation" class="dashboard-nav" aria-label="看板导航" @keydown.esc="onEscape">
    <button
      class="nav-trigger mobile-trigger"
      type="button"
      aria-controls="dashboard-groups"
      :aria-expanded="open === 'all'"
      @click="toggle('all', $event)"
    >看板导航<span class="chevron" aria-hidden="true"></span></button>

    <ul id="dashboard-groups" class="nav-groups" :class="{ 'mobile-open': open === 'all' }">
      <li v-for="group in visibleGroups" :key="group.id" class="nav-group">
        <button
          type="button"
          class="nav-trigger desktop-trigger"
          :class="{ 'active-group': active?.groupId === group.id }"
          :aria-controls="`dashboard-links-${group.id}`"
          :aria-expanded="open === group.id"
          @click="toggle(group.id, $event)"
        >{{ group.label }}<span class="chevron" aria-hidden="true"></span></button>
        <strong class="mobile-group-title" :class="{ 'active-group': active?.groupId === group.id }">{{ group.label }}</strong>

        <ul
          v-show="open === group.id || open === 'all'"
          :id="`dashboard-links-${group.id}`"
          class="dashboard-links"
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
      </li>
    </ul>
  </nav>
</template>

<style scoped>
.dashboard-nav {
  position: relative;
  z-index: 5;
  display: flex;
  align-items: center;
  min-height: 43px;
  box-sizing: border-box;
  padding: 4px 17px;
  background: #fff;
  border-bottom: 1px solid var(--color-border);
}
.nav-groups, .dashboard-links {
  margin: 0;
  padding: 0;
  list-style: none;
}
.nav-groups { display: flex; align-items: center; gap: 8px; }
.nav-group { position: relative; }
.nav-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 34px;
  padding: 0 10px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: #34445a;
  font: inherit;
  font-size: 13px;
  white-space: nowrap;
  cursor: pointer;
}
.nav-trigger:hover, .nav-trigger[aria-expanded="true"], .active-group {
  background: #e9f2ff;
  color: #194eaa;
}
.nav-trigger.active-group { font-weight: 600; }
.chevron {
  width: 5px;
  height: 5px;
  margin: -3px 1px 0;
  border-right: 1px solid currentColor;
  border-bottom: 1px solid currentColor;
  transform: rotate(45deg);
}
.nav-trigger[aria-expanded="true"] .chevron { transform: rotate(225deg); margin-top: 2px; }
.dashboard-links {
  position: absolute;
  inset: calc(100% + 6px) auto auto 0;
  min-width: 188px;
  padding: 6px;
  border: 1px solid #dce5ee;
  border-radius: 9px;
  background: #fff;
  box-shadow: 0 8px 22px #21385826;
}
.nav-group:last-child .dashboard-links { inset-inline: auto 0; }
.dashboard-links a {
  display: block;
  padding: 8px 9px;
  border-radius: 5px;
  color: #23344c;
  font-size: 13px;
  text-decoration: none;
}
.dashboard-links a:hover, .dashboard-links .current-link { background: #e9f2ff; color: #194eaa; }
.nav-trigger:focus-visible, .dashboard-links a:focus-visible {
  outline: 2px solid var(--color-primary);
  outline-offset: 2px;
}
.mobile-trigger, .mobile-group-title { display: none; }

@media (max-width: 560px) {
  .dashboard-nav { padding-inline: 10px; }
  .mobile-trigger { display: flex; }
  .desktop-trigger { display: none; }
  .nav-groups {
    display: none;
    position: absolute;
    inset: 100% 10px auto;
    max-height: min(68dvh, 440px);
    overflow-y: auto;
    padding: 9px;
    border: 1px solid #dce5ee;
    border-radius: 9px;
    background: #fff;
    box-shadow: 0 8px 22px #21385826;
  }
  .nav-groups.mobile-open {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    align-items: start;
  }
  .mobile-group-title {
    display: block;
    padding: 4px 7px;
    border-radius: 5px;
    font-size: 12px;
    color: #52657d;
  }
  .mobile-group-title.active-group { color: #194eaa; }
  .dashboard-links {
    position: static;
    min-width: 0;
    padding: 0;
    border: 0;
    box-shadow: none;
  }
  .dashboard-links a { overflow-wrap: anywhere; }
}
@media (pointer: coarse) {
  .nav-trigger, .dashboard-links a { min-height: 44px; }
  .dashboard-links a { display: flex; align-items: center; box-sizing: border-box; }
}
</style>
