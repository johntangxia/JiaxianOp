<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { simulationApi, type SimulationCatalog, type SimulationConfig, type SimulationRun, type SimulationTemplate } from '../../api/simulation';
import { activityLabels, comparisonPath, createRunSubmission, percentBps, probabilityFields, runPath, scenarioLabels, sourceLabels,
  statusLabels, validWeightTotal, visibleSimulationRuns } from './settingsModel';
import './simulation.css';

const router = useRouter();
const route = useRoute();
const catalog = ref<SimulationCatalog>();
const config = ref<SimulationConfig>();
const runs = ref<SimulationRun[]>([]);
const templates = ref<SimulationTemplate[]>([]);
const templateId = ref('');
const templateName = ref('');
const operatorKey = ref('');
const error = ref('');
const notice = ref('');
const busy = ref(false);
const loading = ref(true);
const prepareRequest = createRunSubmission();
const operator = computed(() => catalog.value?.canOperate === true);
const visibleRuns = computed(() => visibleSimulationRuns(runs.value, operator.value));
const sourceValid = computed(() => config.value && validWeightTotal(config.value.sourceWeightsBps));
const activityValid = computed(() => config.value && validWeightTotal(config.value.activityWeightsBps));
const weightTotal = (weights: Record<string, number>) => Object.values(weights).reduce((sum, value) => sum + value, 0);
const copyConfig = (value: SimulationConfig): SimulationConfig => JSON.parse(JSON.stringify(value));

function pick(value: SimulationConfig) {
  config.value = copyConfig(value);
  templateId.value = '';
  templateName.value = '';
  notice.value = '';
  error.value = '';
}

async function load() {
  loading.value = true;
  error.value = '';
  try {
    const [options, history, saved] = await Promise.all([simulationApi.catalog(),simulationApi.runs(),simulationApi.templates()]);
    catalog.value = options;
    runs.value = history;
    templates.value = saved;
    if (!config.value && options.scenarios[0]) pick(options.scenarios[0].defaults);
    if (typeof route.query.copy === 'string') {
      const original = await simulationApi.run(route.query.copy);
      pick(original.config);
      notice.value = '已复制批次参数，调整后可运行新任务。';
    }
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '无法加载模拟任务';
  } finally {
    loading.value = false;
  }
}

function selectTemplate() {
  const selected = templates.value.find(row => row.id === templateId.value);
  if (!selected) return;
  pick(selected.config);
  templateId.value = selected.id;
  templateName.value = selected.name;
}

async function perform(action: () => Promise<void>) {
  if (busy.value) return;
  busy.value = true;
  error.value = '';
  notice.value = '';
  try { await action(); }
  catch (cause) { error.value = cause instanceof Error ? cause.message : '操作失败，请重试'; }
  finally { busy.value = false; }
}

function unlock() {
  void perform(async () => {
    await simulationApi.unlock(operatorKey.value);
    operatorKey.value = '';
    await load();
  });
}

function checkedConfig() {
  if (!config.value || !sourceValid.value || !activityValid.value) throw new Error('请将来源和后续行为分别配置为 100%。');
  if (!config.value.channelKeys.length) throw new Error('请选择至少一个领域频道。');
  return copyConfig(config.value);
}
function submit() {
  void perform(async () => {
    const selected = checkedConfig();
    const run = await simulationApi.create(selected,prepareRequest(selected));
    await router.push({ path: runPath(run.runId), query: { baselineRunId: route.query.copy } });
  });
}
function saveTemplate() {
  void perform(async () => {
    const selected = checkedConfig();
    const saved = await simulationApi.save(templateName.value,selected,templateId.value || undefined);
    templates.value = await simulationApi.templates();
    templateId.value = saved.id;
    notice.value = '模板已保存';
  });
}

onMounted(load);
</script>

<template>
  <section class="sim-page">
    <header class="sim-heading">
      <div><p class="sim-caption">运营工具 / 运营设置</p><h1>模拟任务</h1></div>
      <span class="sim-badge">全模拟数据</span>
    </header>
    <p v-if="error" role="alert" class="sim-error">{{ error }}</p>
    <p v-if="loading" role="status">正在加载运营设置…</p>
    <button v-else-if="!catalog" class="sim-button" type="button" @click="load">重新加载</button>

    <template v-if="catalog && config">
      <form v-if="!operator" class="sim-panel sim-unlock" @submit.prevent="unlock">
        <div><h2>演示运营权限</h2><p>可查看已完成的模拟批次。输入本地演示运营口令后可配置和运行任务。</p></div>
        <label>演示运营口令<input v-model="operatorKey" type="password" autocomplete="off" maxlength="256" required /></label>
        <button type="submit" class="sim-button sim-primary" :disabled="busy">开启运营操作</button>
      </form>

      <form v-if="operator" class="sim-settings-grid" @submit.prevent="submit">
        <section class="sim-panel">
          <h2>配置任务</h2>
          <div class="sim-scenarios" role="group" aria-label="模拟场景">
            <button v-for="item in catalog.scenarios" :key="item.id" type="button" class="sim-scenario"
              :aria-pressed="config.scenario === item.id" @click="pick(item.defaults)">
              <strong>{{ item.label }}</strong><small>{{ item.description }}</small>
            </button>
          </div>
          <div class="sim-fields">
            <label>开始日期<input v-model="config.from" type="date" required /></label>
            <label>结束日期<input v-model="config.to" type="date" :min="config.from" required /></label>
            <label>访问次数<input v-model.number="config.visits" type="number" min="1" :max="catalog.maxVisits" required /></label>
            <label>虚构成员<input v-model.number="config.members" type="number" min="4" :max="catalog.maxMembers" required /></label>
            <label>内容数量<input v-model.number="config.contentCount" type="number" min="2" :max="catalog.maxContent" required /></label>
            <label>随机种子<input v-model.number="config.seed" type="number" min="-2147483648" max="2147483647" required /></label>
          </div>
          <fieldset class="sim-channels">
            <legend>领域频道</legend>
            <label v-for="channel in catalog.channels" :key="channel.key">
              <input v-model="config.channelKeys" type="checkbox" :value="channel.key" />{{ channel.label }}
            </label>
          </fieldset>
          <details class="sim-options">
            <summary>入口来源占比 <span :class="{ 'sim-error': !sourceValid }">{{ weightTotal(config.sourceWeightsBps) / 100 }}%</span></summary>
            <div class="sim-fields">
              <label v-for="(label, key) in sourceLabels" :key="key">{{ label }}（%）
                <input :value="config.sourceWeightsBps[key] / 100" type="number" min="0" max="100" step="0.01"
                  @input="config.sourceWeightsBps[key] = percentBps(($event.target as HTMLInputElement).value)" />
              </label>
            </div>
          </details>
          <details class="sim-options">
            <summary>站内后续行为参考占比 <span :class="{ 'sim-error': !activityValid }">{{ weightTotal(config.activityWeightsBps) / 100 }}%</span></summary>
            <div class="sim-fields">
              <label v-for="(label, key) in activityLabels" :key="key">{{ label }}（%）
                <input :value="config.activityWeightsBps[key] / 100" type="number" min="0" max="100" step="0.01"
                  @input="config.activityWeightsBps[key] = percentBps(($event.target as HTMLInputElement).value)" />
              </label>
            </div>
          </details>
          <details class="sim-options">
            <summary>继续浏览、讨论与回访参数</summary>
            <div class="sim-fields">
              <label v-for="(label, key) in probabilityFields" :key="key">{{ label }}（%）
                <input :value="config.funnel[key] / 100" type="number" min="0" max="100" step="0.01"
                  @input="config.funnel[key] = percentBps(($event.target as HTMLInputElement).value)" />
              </label>
              <label>模拟回复等待（分钟）<input v-model.number="config.funnel.replyDelayMinutes" type="number" min="1" max="10080" /></label>
            </div>
          </details>
        </section>
        <aside class="sim-panel sim-run-summary">
          <h2>运行概要</h2>
          <dl><dt>场景</dt><dd>{{ scenarioLabels[config.scenario] }}</dd><dt>日期</dt><dd>{{ config.from }} 至 {{ config.to }}</dd>
            <dt>规模</dt><dd>{{ config.visits }} 次访问 · {{ config.members }} 名成员</dd><dt>频道</dt><dd>{{ config.channelKeys.length }} 个领域频道</dd></dl>
          <p v-if="notice" role="status">{{ notice }}</p>
          <p v-if="!sourceValid || !activityValid">来源和后续行为的占比须各自合计 100%。</p>
          <button class="sim-button sim-primary" type="submit" :disabled="busy || !sourceValid || !activityValid">运行模拟任务</button>
          <div class="sim-template">
            <label>载入模板<select v-model="templateId" @change="selectTemplate"><option value="">选择已保存模板</option>
              <option v-for="item in templates" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
            <label>模板名称<input v-model="templateName" maxlength="80" /></label>
            <div class="sim-actions">
              <button class="sim-button" type="button" :disabled="busy || !templateName.trim()" @click="saveTemplate">{{ templateId ? '更新模板' : '保存模板' }}</button>
              <button v-if="templateId" class="sim-button" type="button" @click="templateId = ''">另存为新模板</button>
            </div>
          </div>
        </aside>
      </form>

      <section class="sim-panel">
        <div class="sim-row-head"><h2>运行历史</h2><div class="sim-actions">
          <RouterLink v-if="runs.filter(row => row.status === 'SUCCEEDED').length >= 2" class="sim-button" :to="comparisonPath">对比批次</RouterLink>
          <button class="sim-button" type="button" :disabled="loading || busy" @click="load">刷新</button></div></div>
        <p v-if="!visibleRuns.length">暂无可查看的批次。</p>
        <ul v-else class="sim-list">
          <li v-for="run in visibleRuns" :key="run.runId">
            <RouterLink :to="runPath(run.runId)">{{ scenarioLabels[run.config.scenario] }} · {{ run.runId.slice(0, 8) }}</RouterLink>
            <span>{{ run.config.from }} 至 {{ run.config.to }}</span>
            <span class="sim-badge" :data-status="run.status">{{ statusLabels[run.status] }}</span>
          </li>
        </ul>
      </section>
    </template>
  </section>
</template>
