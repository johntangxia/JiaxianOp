import type { GuidanceEntry } from "../types";
export const management: GuidanceEntry[] = [
  {
    "id": "page.management",
    "title": "管理者看板",
    "meaning": "围绕增长、频道差距、专家参与和行动复盘组织管理决策。",
    "calculation": "经营数据按自然周期统计；KOL 按固定积分窗口；任务按自身观察窗口。",
    "analysis": "先定位绝对 PV 增减最大的频道，避免只看增长率。",
    "caution": "先核对日期与负责部门范围，再比较目标和趋势。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.kpis",
    "title": "本期经营概况",
    "meaning": "同时观察访问规模、浏览深度、互动与内容供给。",
    "calculation": "PV 为浏览次数；阅读 UV 为读者去重；人均浏览为 PV/UV；互动率为互动/PV；活跃作者为近90天至少3篇；评论人数按评论者去重。",
    "analysis": "PV 增长时用 UV 和人均浏览拆解增长来源。",
    "caution": "卡片下方显示相邻自然周期变化，作者另有固定90天窗口。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.pv",
    "title": "浏览量 PV",
    "meaning": "范围内实际发生的内容浏览次数。",
    "calculation": "统计浏览日志条数；同一用户多次浏览分别计数。",
    "analysis": "点击增长贡献查看来源频道。",
    "caution": "领域内容归属和综合入口分发可能覆盖同一浏览。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.uv",
    "title": "阅读 UV",
    "meaning": "所选范围内有浏览行为的去重用户数。",
    "calculation": "按浏览者 ID 在整个周期与范围内去重，不累加频道 UV。",
    "analysis": "与 PV 联合判断增长来自更多人还是更多次阅读。",
    "caution": "同一用户跨频道或跨日阅读只计一人。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.depth",
    "title": "人均浏览量",
    "meaning": "每位读者在所选周期平均产生的浏览次数。",
    "calculation": "PV / 阅读 UV，UV 为零时显示缺值。",
    "analysis": "先观察 UV 是否下降导致均值被动提高。",
    "caution": "该值是总体平均，少数高频读者可能抬高均值。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.interaction",
    "title": "互动率",
    "meaning": "内容浏览对应的点赞、评论、转发、收藏参与强度。",
    "calculation": "内容点赞、转发、收藏加评论条数，再除以 PV；评论点赞不计入该口径。",
    "analysis": "先同时查看互动次数与 PV 分母变化。",
    "caution": "一个人可多次互动，人数需另看评论参与。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.creators",
    "title": "近90天活跃创作者",
    "meaning": "截至所选期末近90天至少发布3篇内容的作者。",
    "calculation": "按作者统计去重内容数，合著内容对每位作者记一篇；达到3篇计一人。",
    "analysis": "结合新作者成长与头部集中度观察供给队伍。",
    "caution": "数据历史不足90天时显示缺值，不把未知历史当零。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.commenters",
    "title": "评论参与人数",
    "meaning": "在周期内发表评论的去重成员数。",
    "calculation": "从评论表按作者 ID 去重，包含回复评论，不重复叠加行为日志。",
    "analysis": "对照浏览 UV，观察参与是否跟随阅读规模增长。",
    "caution": "人数不能衡量讨论内容质量，需继续查看讨论内容。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.trends",
    "title": "全站 PV 趋势",
    "meaning": "最近六个同粒度自然周期的浏览变化。",
    "calculation": "每点对应一个完整自然周期；去年同期按同月、同季或 ISO 周对应。",
    "analysis": "先看持续趋势再判断单期波动。",
    "caution": "自然周期比较需结合天数、假期及活动差异。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.contribution",
    "title": "领域频道 PV 增减贡献",
    "meaning": "按内容所属领域拆解本期浏览增减。",
    "calculation": "本期频道 PV 减上期频道 PV；默认正负各最多5项，展开可看全量。",
    "analysis": "优先查看绝对下降较大的频道。",
    "caution": "Top 项不是全量合计，未归属项单列参与对账。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.channels",
    "title": "部门与频道晾晒",
    "meaning": "将频道表现与当前负责部门、同类基准和目标对应。",
    "calculation": "领域看 PV 与自主分发；综合看入口点击与点击率；中位数来自全站同类有效样本。",
    "analysis": "比较绝对量、比例与前期变化，避免只按单一排名判断。",
    "caution": "未配置责任或目标时明确显示；历史报表也按当前责任映射。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.insights",
    "title": "差距与原因线索",
    "meaning": "按现有频道诊断阈值提炼值得进一步核查的问题。",
    "calculation": "复用频道低自主分发、低点击、低供给、集中度和下滑规则。",
    "analysis": "进入同频道的趋势、来源和内容明细核查。",
    "caution": "样本不足不生成结论，相关变化需结合运营记录验证。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.experts",
    "title": "专家与交流",
    "meaning": "把作者供给、KOL 风险与评论参与放在一起观察。",
    "calculation": "作者按滚动90天；评论按所选期；KOL 取期末之前最近全站快照，积分窗口12个月。",
    "analysis": "先看作者队伍变化，再核查专家预警名单。",
    "caution": "作者和评论趋势受部门范围影响，KOL 预警需另看快照日期。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  },
  {
    "id": "management.tasks",
    "title": "重点行动与复盘",
    "meaning": "跟踪负责人、目标与实际指标，并保存复盘结论。",
    "calculation": "当前及基线沿用30天口径，趋势每7天一个窗口；DONE 无有效复盘为待复盘，TODO/DOING 超期为逾期。",
    "analysis": "先处理逾期和待复盘事项，再核对趋势及目标。",
    "caution": "任务编辑使旧复盘快照失效，需要重新确认；历史记录保留。",
    "source": "management/ManagementService.java；management/ManagementTaskService.java",
    "illustration": ""
  }
];
