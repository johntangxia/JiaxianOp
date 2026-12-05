<script setup lang="ts">
import { computed, reactive, ref, watch } from "vue";
import type { ManagementSettings, ManagementQuery, ManagementTarget } from "../../api/managementTypes";
import { saveChannelOwner, saveManagementTarget } from "../../api/management";
const props=defineProps<{open:boolean;settings:ManagementSettings|null;query:ManagementQuery}>();
const emit=defineEmits<{close:[];saved:[]}>();
const tab=ref("targets");
const owners=reactive<Record<number,string>>({});
const error=ref("");
const saving=ref(false);
const scopeId=ref(0);
const amount=ref<number|undefined>();
const isCtr=computed(()=>!!props.settings?.channels.find(c=>c.channelId===scopeId.value && c.category==="综合频道"));
const activeTarget=computed(()=>props.settings?.targets.find(t=>t.scopeId===scopeId.value&&t.period===props.query.period&&t.periodStart===props.query.periodStart));
watch(()=>[props.settings,scopeId.value,props.query.period,props.query.periodStart],()=>{
  props.settings?.channels.forEach(c=>owners[c.channelId]=c.department||"");
  amount.value=activeTarget.value?.targetValue===undefined?undefined:activeTarget.value.targetValue*(isCtr.value?100:1);
},{immediate:true});
async function owner(id:number) {
  saving.value=true;error.value="";
  try {await saveChannelOwner(id,owners[id]);emit("saved");ElMessage.success("负责部门已保存");}
  catch(e){error.value=String(e);}finally{saving.value=false;}
}
async function target() {
  if(!props.query.periodStart||amount.value===undefined)return;
  const data:ManagementTarget={scopeType:scopeId.value===0?"OVERALL":"CHANNEL",scopeId:scopeId.value,period:props.query.period,periodStart:props.query.periodStart,metric:isCtr.value?"CTR":"PV",targetValue:amount.value/(isCtr.value?100:1)};
  saving.value=true;error.value="";
  try{await saveManagementTarget(data);emit("saved");ElMessage.success("周期目标已保存");}
  catch(e){error.value=String(e);}finally{saving.value=false;}
}
</script>
<template>
  <el-drawer :model-value="open" title="目标管理与频道责任" size="620px" @close="emit('close')">
    <el-alert v-if="error" type="error" :title="error" :closable="false" />
    <el-tabs v-model="tab"><el-tab-pane label="周期目标" name="targets">
      <p class="muted">目标对应当前所选周期 {{query.periodStart}}。全站及领域频道设置 PV，综合频道设置入口点击率。</p>
      <el-form label-position="top"><el-form-item label="目标对象"><el-select v-model="scopeId" style="width:100%"><el-option :value="0" label="全站 PV" /><el-option v-for="c in settings?.channels" :key="c.channelId" :value="c.channelId" :label="c.name" /></el-select></el-form-item>
        <el-form-item :label="isCtr?'入口点击率目标（%）':'PV 目标（次）'"><el-input-number v-model="amount" :min="isCtr?0.01:1" :max="isCtr?100:undefined" :precision="isCtr?2:0" /></el-form-item>
        <el-button type="primary" :loading="saving" :disabled="!query.periodStart||amount===undefined" @click="target">保存目标</el-button>
      </el-form>
    </el-tab-pane><el-tab-pane label="负责部门" name="owners">
      <p class="muted">明确频道的运营责任归属。清空并保存可取消配置。历史报表也按当前责任映射筛选。</p>
      <div v-for="c in settings?.channels" :key="c.channelId" class="owner-row"><span>{{c.name}}</span><el-input v-model="owners[c.channelId]" placeholder="填写负责部门" maxlength="100" /><el-button :loading="saving" @click="owner(c.channelId)">保存</el-button></div>
    </el-tab-pane></el-tabs>
  </el-drawer>
</template>
<style scoped>
.owner-row {
  display: grid;
  grid-template-columns: 108px 1fr 72px;
  gap: 12px;
  align-items: center;
  padding: 10px 0;
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  color: var(--ink-primary);
  font-size: 13.5px;
  font-weight: 560;
}
</style>
