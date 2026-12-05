<script setup lang="ts">
import { computed } from "vue";
import type { ManagementReport } from "../../api/managementTypes";
import GuidanceButton from "../../components/GuidanceButton.vue";
const props=defineProps<{report:ManagementReport}>();
const emit=defineEmits<{channel:[id:number]}>();
const lines=computed(()=>props.report.channelRows.flatMap(r=>r.channel.diagnoses.map(d=>({id:r.channel.id,name:r.channel.name,...d}))).slice(0,3));
function next(code:string) {
  if(code.includes("SUPPLY")) return "对照文章与视频的发布数量，核查供给是否稳定。";
  if(code.includes("CONCENTRATION")) return "查看头部内容与作者贡献，讨论如何扩大供给队伍。";
  if(code.includes("INTERACTION")) return "查看评论参与和内容互动，识别可邀请专家回应的话题。";
  return "查看入口分发、曝光与点击趋势，结合资源安排核查变化。";
}
</script>
<template>
  <section class="panel"><div class="section-heading"><h2>差距与原因线索 <GuidanceButton id="management.insights" label="差距与原因线索" /></h2></div>
    <article v-for="line in lines" :key="line.id+line.code" class="insight"><strong><i></i>{{line.name}} · 重点核查</strong><p>{{line.message}}</p><p class="muted">{{next(line.code)}}</p><el-button type="primary" plain size="small" @click="emit('channel',line.id)">查看频道诊断 →</el-button></article>
    <el-empty v-if="!lines.length" description="当前范围暂无达到诊断阈值的线索" :image-size="65" />
    <p class="muted">原因线索需结合运营记录确认；样本不足时不作判断。</p>
  </section>
</template>
<style scoped>
.insight {
  background: var(--surface-subtle);
  border: 1px solid rgba(255, 149, 0, 0.22);
  border-left: 3px solid var(--apple-orange);
  border-radius: var(--radius-card);
  padding: 15px 17px;
  margin: 12px 0;
  transition: transform 260ms var(--ease-ios-spring), box-shadow 220ms var(--ease-ios-out);
}
@media (hover: hover) {
  .insight:hover {
    transform: translateY(-1px);
    box-shadow: var(--shadow-card);
  }
}
.insight strong {
  display: flex;
  align-items: center;
  font-size: 14px;
  font-weight: 660;
  color: var(--ink-primary);
}
.insight p {
  font-size: 13px;
  line-height: 1.72;
  color: var(--ink-secondary);
  margin: 8px 0;
}
.insight i {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--apple-orange);
  box-shadow: 0 0 0 3px rgba(255, 149, 0, 0.16);
  margin-right: 9px;
}
</style>
