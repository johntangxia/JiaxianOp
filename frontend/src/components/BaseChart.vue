<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from "vue";
import * as echarts from "echarts/core";
import { BarChart, LineChart, PieChart } from "echarts/charts";
import { GridComponent, LegendComponent, TooltipComponent } from "echarts/components";
import { CanvasRenderer } from "echarts/renderers";
import type { EChartsOption } from "echarts";

echarts.use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer]);

const props = withDefaults(defineProps<{ option: EChartsOption; height?: string }>(), { height: "360px" });
const emit = defineEmits<{ chartClick: [params: { name: string; seriesName?: string; dataIndex: number }] }>();

const container = ref<HTMLDivElement | null>(null);
let chart: echarts.ECharts | null = null;
let observer: ResizeObserver | null = null;

function withAppleLiquidTheme(raw: EChartsOption): EChartsOption {
  const reducedMotion =
    typeof window !== "undefined" && window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
  const rawTooltip = raw.tooltip;
  const enhancedTooltip =
    rawTooltip && !Array.isArray(rawTooltip)
      ? {
          backgroundColor: "rgba(255, 255, 255, 0.88)",
          borderColor: "rgba(15, 23, 42, 0.12)",
          borderWidth: 1,
          padding: [10, 14],
          textStyle: {
            color: "#0f172a",
            fontSize: 12.5,
            fontFamily:
              '-apple-system, BlinkMacSystemFont, "SF Pro Text", "PingFang SC", sans-serif',
          },
          extraCssText:
            "border-radius: 14px; backdrop-filter: blur(20px) saturate(180%); -webkit-backdrop-filter: blur(20px) saturate(180%); box-shadow: 0 14px 32px -10px rgba(15, 36, 84, 0.22), inset 0 1px 0 rgba(255,255,255,0.9);",
          ...rawTooltip,
        }
      : rawTooltip;

  return {
    animation: !reducedMotion,
    animationDuration: reducedMotion ? 0 : 620,
    animationEasing: "cubicOut",
    animationDurationUpdate: reducedMotion ? 0 : 380,
    animationEasingUpdate: "cubicOut",
    textStyle: {
      fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", "PingFang SC", sans-serif',
      color: "#475569",
      ...(raw.textStyle as Record<string, unknown> | undefined),
    },
    ...raw,
    tooltip: enhancedTooltip,
  };
}

onMounted(() => {
  if (!container.value) {
    return;
  }
  chart = echarts.init(container.value);
  chart.setOption(withAppleLiquidTheme(props.option) as echarts.EChartsCoreOption);
  chart.on("click", (params) =>
    emit("chartClick", params as unknown as { name: string; seriesName?: string; dataIndex: number }),
  );
  observer = new ResizeObserver(() => chart?.resize());
  observer.observe(container.value);
});

// 配置整体替换（不合并），避免切换数据后残留旧系列
watch(
  () => props.option,
  (option) => chart?.setOption(withAppleLiquidTheme(option) as echarts.EChartsCoreOption, true),
);

onBeforeUnmount(() => {
  observer?.disconnect();
  chart?.dispose();
  chart = null;
});
</script>

<template>
  <div ref="container" class="ios-chart-host" :style="{ width: '100%', height }"></div>
</template>

<style scoped>
.ios-chart-host {
  min-width: 0;
}
</style>
