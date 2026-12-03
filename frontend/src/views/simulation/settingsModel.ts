import type { SimulationFunnel } from '../../api/simulation';

export const settingsPath = '/operations/settings/simulation';
export const comparisonPath = settingsPath + '/compare';
export const runPath = (id: string) => settingsPath + '/runs/' + id;
export const scenarioLabels = {
  TRAFFIC: '外部导流与流向', DISCUSSION: '专家讨论与回访', IMPROVEMENT: '频道差距与改进对比',
};
export const statusLabels = {
  QUEUED: '排队中', RUNNING: '运行中', SUCCEEDED: '已完成', FAILED: '失败', CANCELLED: '已取消', ARCHIVED: '已归档',
};
export const sourceLabels = {
  welink: 'WeLink 群', w3: 'W3 网站', app: '稼先应用号', w3search: 'W3 搜索', otherSite: '其他网站',
  direct: '主动打开', voice: '心声社区', public: '稼先公众号', pending: '待确认',
};
export const activityLabels = {
  channel: '综合频道', domain: '领域频道', otherChannel: '其他频道', personal: '个人中心', interact: '互动操作',
  detailRecommend: '内容详情页内推荐', expert: '专家主页', search: '一站式搜索', oldHome: '旧首页', other: '其他',
};
export const probabilityFields = {
  recommendationClickBps: '文末推荐点击概率', questionBps: '提出讨论概率', replyBps: '专家回复概率', returnBps: '次日回到原讨论概率',
} satisfies Partial<Record<keyof SimulationFunnel, string>>;

export function canOpenSimulationSettings(viewer?: { available: boolean; demo: boolean } | null) {
  return viewer?.available === true && viewer.demo;
}

export function percentBps(value: string) {
  return /^\d{1,3}(\.\d{1,2})?$/.test(value.trim()) ? Math.round(Number(value) * 100) : NaN;
}

export function validWeightTotal(weights: Record<string, number>) {
  return Object.values(weights).every(value => Number.isInteger(value) && value >= 0 && value <= 10000)
    && Object.values(weights).reduce((sum, value) => sum + value, 0) === 10000;
}

export function createRunSubmission(newKey: () => string = () => crypto.randomUUID()) {
  let previous: { snapshot: string; requestKey: string } | undefined;
  return (config: unknown) => {
    const snapshot = JSON.stringify(config);
    if (previous?.snapshot !== snapshot) previous = { snapshot, requestKey: newKey() };
    return previous.requestKey;
  };
}

export function visibleSimulationRuns<T extends { status: string }>(runs: readonly T[], operator: boolean) {
  return operator ? runs : runs.filter(run => run.status === 'SUCCEEDED');
}
