<template>
  <!-- Invisible global SVG defs for iOS 27 Tier 3 Liquid Glass convex optical lens refraction -->
  <svg class="lg-optics-defs" width="0" height="0" aria-hidden="true" focusable="false">
    <defs>
      <!-- Smooth convex dome displacement map (R = horizontal lens shift, G = vertical lens shift) -->
      <filter id="ios27-droplet-lens" x="-12%" y="-12%" width="124%" height="124%" color-interpolation-filters="sRGB">
        <feImage
          result="lensMap"
          preserveAspectRatio="none"
          href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 120 48'%3E%3Cdefs%3E%3ClinearGradient id='gx' x1='0' y1='0' x2='1' y2='0'%3E%3Cstop offset='0%25' stop-color='%23ff8080'/%3E%3Cstop offset='18%25' stop-color='%23968080'/%3E%3Cstop offset='50%25' stop-color='%23808080'/%3E%3Cstop offset='82%25' stop-color='%236a8080'/%3E%3Cstop offset='100%25' stop-color='%23008080'/%3E%3C/linearGradient%3E%3ClinearGradient id='gy' x1='0' y1='0' x2='0' y2='1'%3E%3Cstop offset='0%25' stop-color='%2380ff80'/%3E%3Cstop offset='25%25' stop-color='%23809a80'/%3E%3Cstop offset='50%25' stop-color='%23808080'/%3E%3Cstop offset='75%25' stop-color='%23806680'/%3E%3Cstop offset='100%25' stop-color='%23800080'/%3E%3C/linearGradient%3E%3C/defs%3E%3Crect width='120' height='48' rx='24' fill='url(%23gx)'/%3E%3Crect width='120' height='48' rx='24' fill='url(%23gy)' style='mix-blend-mode:hard-light' opacity='0.52'/%3E%3C/svg%3E"
        />
        <feDisplacementMap
          in="SourceGraphic"
          in2="lensMap"
          scale="7"
          xChannelSelector="R"
          yChannelSelector="G"
        />
      </filter>
    </defs>
  </svg>
</template>

<style scoped>
.lg-optics-defs {
  position: fixed;
  width: 0;
  height: 0;
  pointer-events: none;
  overflow: hidden;
}
</style>
