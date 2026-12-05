<script setup lang="ts">
import { ref, watch } from "vue";
import { fetchTaskReview, saveTaskReview } from "../../api/management";
import type { TaskReview } from "../../api/managementTypes";
const props=defineProps<{taskId:number;status:string;version:string}>();
const emit=defineEmits<{saved:[]}>();
const summary=ref(""),error=ref(""),saving=ref(false),loading=ref(true),review=ref<TaskReview|null>(null);
let generation=0;
watch(()=>[props.taskId,props.version],async()=>{
  const current=++generation;loading.value=true;error.value="";summary.value="";review.value=null;
  try{const data=await fetchTaskReview(props.taskId);if(current===generation){review.value=data.review;summary.value=data.review?.summary||"";}}
  catch(e){if(current===generation)error.value=String(e);}
  finally{if(current===generation)loading.value=false;}
},{immediate:true});
async function save(){
  if(loading.value||saving.value)return;
  const current=++generation;
  saving.value=true;error.value="";
  try{const result=await saveTaskReview(props.taskId,summary.value);if(current===generation){review.value=result;emit("saved");ElMessage.success("复盘已保存");}}
  catch(e){if(current===generation)error.value=String(e);}finally{saving.value=false;}
}
</script>
<template>
  <section class="review-box"><h4>任务复盘</h4><p class="muted">结合基线、当前值与趋势记录结果。当前值为近30天，趋势点为7天窗口。任务修改后需重新确认复盘。</p>
    <p v-if="review" class="muted">最近复盘 {{review.reviewedAt.replace('T',' ').slice(0,19)}}</p>
    <p v-if="loading" class="muted">正在读取复盘记录…</p>
    <el-input v-model="summary" type="textarea" :rows="3" maxlength="2000" show-word-limit placeholder="记录采取的行动、观察结果，以及后续安排" :disabled="status!=='DONE'||loading||saving" />
    <p v-if="status!=='DONE'" class="muted">先将任务保存为“已完成”，再提交复盘。</p>
    <el-alert v-if="error" type="error" :title="error" :closable="false" />
    <el-button type="primary" :disabled="status!=='DONE'||!summary.trim()||loading" :loading="saving" @click="save">保存复盘</el-button>
  </section>
</template>
<style scoped>
.review-box {
  border-top: 1px solid rgba(0, 0, 0, 0.07);
  padding-top: 14px;
  margin-top: 14px;
}
.review-box h4 {
  margin: 0 0 10px;
  font-size: 14.5px;
  font-weight: 680;
  color: var(--ink-primary);
}
.review-box .el-button {
  margin-top: 12px;
}
</style>
