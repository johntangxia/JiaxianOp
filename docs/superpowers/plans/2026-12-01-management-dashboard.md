# 管理者综合决策看板实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 将确认的 UX 实现为连接 Java 后端的管理者看板，支持增长判断、部门晾晒、专家交流分析和行动复盘。

**Architecture:** 在现有 Spring Boot 中新增 management 查询与配置模块，复用频道统计和增长任务能力。Vue 页面采用一个经营报表接口和一个任务汇总接口，避免前端拼接大量请求造成口径漂移。新增配置与复盘记录采用兼容已有数据库的增量建表。

**Tech Stack:** Java 17、Spring Boot 3、OpenGauss、Vue 3、TypeScript、Element Plus、ECharts、Vitest、Maven。

**Spec:** [设计依据](../specs/2026-12-01-management-dashboard-design.md)，[已确认 UX](../specs/assets/management-dashboard-ux.png)。

## Global Constraints

- 从当前 main 的完整后端版本开展实施，建议开发分支 `codex/management-dashboard`，使用当前工作区。
- 保留本地未提交的 PPTX、PDF 等材料；按任务明确暂存文件，避免把构建目录和材料一起提交。
- 默认最近一个数据完整的自然月；支持自然周、月、季度和部门筛选。
- 首版继续使用现有模拟数据；不执行清空回填或重置数据库。
- 领域频道按内容归属统计，综合频道按分发入口统计，禁止相加造成 PV 重复计数。
- UV、作者、评论参与者按统计范围整体去重，禁止相加各频道的去重人数。
- 所有已确认板块、帮助说明、下钻入口必须可用；未配置或缺历史用明确空态。
- 项目采用北京时间日边界，查询时间区间统一为开始日包含、结束日次日不包含。
- 数据及状态来源标识、固定窗口标签和后端真实健康状态均须准确。
- 先完成产品代码、测试及 UX 比对；发布、分支合并和远端推送需后续明确授权。

## Review Focus

1. 数据截至日处于月中或季中时，不把未完整周期展示为完整经营结果；任务 1、2 验证。
2. 同一读者跨频道、内容合著及综合入口分发时，去重和 PV 归属正确；任务 2 验证。
3. 部门配置缺失或修改、空部门、切换筛选时，汇总与表格范围一致；任务 1、2、4 验证。
4. 上期为零、历史不足、目标未配置、任务超期或取消时，状态和分母处理明确；任务 2、3 验证。
5. 请求返回顺序颠倒、局部接口失败、窄屏表格滚动及下钻返回时，筛选和页面可恢复；任务 4、6 验证。

## 指标和接口契约

### 经营时间与筛选

`GET /api/management/report?period=MONTH&periodStart=2026-09-01&department=...`

- period 枚举 WEEK / MONTH / QUARTER；periodStart 须为该自然周期首日，否则返回 400。
- 缺省日期由后端根据数据截至日选最近完整周期。同比采用去年同月/同季度；周模式采用同 ISO 周，缺对应周显示缺数据。
- 环比为上一个完整自然周期；季度不截断为 90 天。趋势展示截至所选期的最近 6 个同粒度周期。
- 截至日复用现有数据日期来源，不能把服务器今天视为数据完整日。报告返回 dataAsOf、from、to、previousFrom、previousTo、isComplete 和 scopeLabel。历史覆盖不足时返回可用性标记。
- 每个指标返回 value、previousValue、delta、deltaRate、windowFrom、windowTo、availability。比率变化使用百分点。上期为零时百分比变化为 null，前端显示“上期为 0”。
- department 缺省为全站。部门模式 PV/UV/互动/评论/作者按负责领域内容集合计算；综合频道表按其责任映射过滤。KOL 使用截至所选期末最近可用全站快照，独立标明日期和范围。

### 六项经营指标

| 指标 | 定义 |
|---|---|
| PV | 周期内浏览事件次数，沿用现有统计过滤规则 |
| 阅读 UV | 同范围浏览用户去重数 |
| 人均浏览 | PV / UV，UV 为 0 时返回 null |
| 互动率 | 点赞、评论、转发、收藏次数 / PV，复用现有互动事件口径 |
| 近 90 天活跃创作者 | 截至期末近 90 天至少发布 3 篇的作者数，合著每位作者计一篇；上期对照采用上期期末的同长度窗口 |
| 评论参与人数 | 周期内评论行为发起者去重数，确定唯一事件来源，避免 comment 表和行为日志重复统计 |

增长贡献用领域本期 PV 减上期 PV，正负各展示最多 5 项，支持展开全部；无法归属的浏览单列“未归属”，完整列表的增减总和须与全站同口径增减对账。

### 频道对照和诊断

- 表格基础字段复用 ChannelCockpitService；补充负责人映射、目标和同类中位数。综合与领域分别使用自身适用指标。
- 同类中位数以全站同类别有效频道为基准，不随单部门筛选改变；空比率排除，有效零值保留。
- 需要关注按下降 PV 绝对值优先，之后按现有诊断数量降序，最后按 id 稳定排序；进步明显按增长 PV 排序；整体表现按本期 PV 排序。自动关注不直接等同部门考核评级。
- 原因线索复用已有频道诊断规则，返回 ruleId、evidence、建议核查内容、channelId 和日期。无依据时不生成文字结论。
- 本期关注从有效指标、存在诊断的频道数和 KOL 预警生成，最多 3 条，缺数据则省略对应句。

### 配置及任务

- `GET /api/management/settings` 返回频道责任映射、可选部门和当前周期目标。
- `PUT /api/admin/management/channel-owners/{channelId}`，body `{department}`；明确为当前责任映射，历史数据筛选也使用当前映射。
- `PUT /api/admin/management/targets`，body `{scopeType, scopeId, period, periodStart, metric, targetValue}`。首版支持全站/领域 PV、综合频道 CTR。目标要求正值，CTR 上限 1，组合键唯一且重复保存幂等。
- `GET /api/management/tasks?department=...` 返回当前任务状态统计和重点任务列表，独立显示 taskAsOf。部门模式包含映射频道的任务与该部门任务，全站任务在全站模式展示。
- 进行中沿用 DOING；逾期为截止日早于 taskAsOf 且处于 TODO/DOING。待复盘为 DONE 且没有复盘记录，取消任务排除。逾期可与进行中重叠，页面说明统计口径。
- `PUT /api/admin/growth/tasks/{id}/review` 保存 `{summary}`，仅 DONE 可复盘。记录基线、当前值、目标快照和 reviewedAt，重复提交更新同一任务记录。任务重开后旧记录保留历史痕迹，重新完成时重新进入待复盘。
- 任务度量沿用 GrowthMetric：基线和当前值为 30 天，趋势点为 7 天窗口，不用经营月报的整月值替换。效果图中的“自主入口点击”和“回访完成数”首版分别采用支持的 OWN_ENTRY_SHARE、ACTIVE_USERS 等适用任务示例，前端显示实际指标名称。

## Task 1：数据配置与周期规则

**Files**
- 新增 `backend/src/main/java/com/jiaxian/analytics/management/ManagementPeriod.java`、`ManagementSettingsRepository.java`、`ManagementSettingsService.java`、`ManagementSettingsController.java`。
- 修改 `backend/src/main/resources/schema.sql`，按现有幂等初始化模式新增 channel_owner、management_target 表；复盘表在任务 3 实施。
- 新增 `backend/src/test/java/com/jiaxian/analytics/management/ManagementPeriodTest.java`、`ManagementSettingsIT.java`。

**Interfaces**：`ManagementPeriod.resolve(period, periodStart, dataAsOf)` 返回当前/上期/同比/6期趋势区间；配置接口使用上文契约。

- [x] 为月中默认期、跨年自然周、闰年、季度长度、数据不足和非法起始日期写断言。
- [x] 实现周期解析，复用已有时区和数据日期规则。
- [x] 增量新增配置表及读写接口，验证 channelId 存在、指标适用、唯一键幂等。旧数据库启动可正常增加表。
- [x] 测试缺映射、清除映射、部门改名后的过滤行为和非法目标值，重启后配置可读取。
- [x] 运行相应单测和使用隔离库的集成测试，按任务提交代码。

## Task 2：经营数据聚合与诊断

**Files**
- 新增 `management/ManagementReport.java`、`ManagementQueryRepository.java`、`ManagementService.java`、`ManagementController.java`，路径均位于后端 analytics 包下。
- 复用 `channel/ChannelCockpitService.java`、`people/PeopleQueryRepository.java`、`kol/BloggerListService.java` 中已有统计语义，按需要提取可复用查询，避免复制计分规则。
- 新增 `backend/src/test/java/com/jiaxian/analytics/management/ManagementServiceTest.java`、`ManagementQueryRepositoryIT.java`。

**Interfaces**：`ManagementService.report(period, periodStart, department)` 输出 metadata、kpis、pvTrend、contributions、channelRows、diagnostics、expertSummary、participationTrend。该接口供前端唯一经营数据请求使用。

- [x] 阅读实际事件表与已有互动/作者查询，为各指标写可对账的小样本测试。
- [x] 实现聚合查询，覆盖跨频道同一读者、合著作者、回复评论、缺失内容关联、零浏览和空数据。
- [x] 验证 3 篇门槛和 90 天边界、同比无覆盖、上期零值以及同类中位数样本范围。
- [x] 接入频道增减贡献与诊断，全部贡献含未归属项的合计等于总变化，Top 项不冒充全量合计。
- [x] 实现 KOL 独立快照日期，缺快照明确显示；不将当期末未来的快照用于历史经营期。
- [x] 调用接口核对现有总览、频道和创作者页面在相同口径下的一致性；按任务提交。

## Task 3：任务汇总与复盘记录

**Files**
- 新增 `management/ManagementTaskService.java`。
- 新增 `growth/GrowthTaskReview.java`、`GrowthTaskReviewRepository.java`。
- 修改 `growth/GrowthController.java`、`GrowthService.java`、`schema.sql`。
- 新增 `backend/src/test/java/com/jiaxian/analytics/growth/GrowthTaskReviewIT.java`。

**Interfaces**：实现 tasks 查询和 review 写入接口；复用已有 `GrowthService.task(id, asOf)` 获取基线、当前和效果序列。

- [x] 定义 task_review 记录结构与完成版本关联规则，使用事务保证重复保存和任务状态修改的一致性。
- [x] 实现待复盘、进行中、逾期统计，先汇总全部符合条件任务再分页，首页最多显示 5 条。
- [x] 验证无截止日、截止当日、取消、DONE 无记录、已有复盘、任务重开及重复提交。
- [x] 把复盘入口接入现有任务抽屉，提交前展示当前指标和观察窗口。
- [x] 验证任务记录保存后刷新有效，并且原任务创建、编辑和详情流程仍可使用；按任务提交。

## Task 4：页面结构、筛选和数据接入

**Files**
- 新增 `frontend/src/api/management.ts` 与 `managementTypes.ts`。
- 新增 `frontend/src/views/management/ManagementView.vue`、`ManagementFilters.vue`、`ManagementKpis.vue`、`ManagementTrends.vue`、`ManagementChannelTable.vue`、`ManagementInsights.vue`、`ManagementExperts.vue`、`ManagementTasks.vue`、`ManagementSettingsDrawer.vue`。
- 修改 `frontend/src/App.vue`、`frontend/src/router/index.ts`。
- 新增 `frontend/src/views/management/managementState.ts`、`managementState.test.ts`，仅集中日期/查询参数/异步请求状态逻辑。

**Interfaces**：`fetchManagementReport(query)`、`fetchManagementTasks(department)` 及配置保存函数对应上文后端接口；前后端字段定义逐项匹配。

- [x] 新增 `/management` 路由与菜单首项，采用确认图的板块顺序和蓝色视觉体系。
- [x] URL 保存 period、periodStart、department；刷新和返回恢复筛选。日期以接口默认完整周期为准。
- [x] 接入经营与任务请求，快速切换筛选时只采用最新响应，避免旧结果覆盖。
- [x] 完成指标卡、两种图表、领域/综合频道表与排序选项、诊断、专家交流及任务统计。
- [x] 完成目标管理抽屉中的责任映射与目标编辑，成功保存后重新加载相关数据。
- [x] 覆盖无目标、空数据、无诊断、无任务、局部请求失败和重试；真实数据有多少行显示多少行。
- [x] 验证 1440px 和 1920px 桌面，1024px 布局折行，表格只在自身区域横向滚动；按任务提交。

## Task 5：下钻和指标说明

**Files**
- 修改 `frontend/src/views/growth/TaskDrawer.vue`、`TasksTab.vue`、`GrowthView.vue`。
- 按实际筛选需要修改 `channels/ChannelDetailView.vue`、`creators/CreatorsView.vue`、`readers/ReadersView.vue`、`kol/KolListView.vue`。
- 新增 `frontend/src/guidance/entries/management.ts`、`details/management.ts`，接入 `catalog.ts`、`details.ts`、`context.ts`。
- 新增 `frontend/src/views/management/managementLinks.test.ts`、`frontend/src/guidance/management.test.ts`。

**Interfaces**：下钻统一传递有效 from/to 或目标页面支持的 asOf，并带 returnTo；无法支持的部门筛选在目标页显式告知范围变化。

- [x] 完成频道行、贡献条、诊断卡到频道/来源/内容区块的跳转，目标区块定位明确。
- [x] 完成专家预警到 KOL 筛选、讨论内容到相关内容明细，以及任务 ID 到现有任务抽屉的跳转。现有内容数据若无评论正文，展示评论统计与参与指标。
- [x] 为看板及各板块提供用途、计算、分析步骤、价值、当前筛选案例和限制说明，每个关键指标一行。
- [x] 测试 URL 参数编码、历史日期、无目标对象、返回筛选、固定 90 天/12 个月窗口提示。
- [x] 检查每个文字按钮与帮助按钮均有对应功能；按任务提交。

## Task 6：联调、视觉比对与交付

**Files**
- 修改 `README.md` 的功能说明。
- 保存验收截图和比对记录到 `output/management-dashboard/`，该目录仅存最终验收材料，其他临时文件放忽略目录。

- [x] Java 17 下运行后端单测 `cd backend && mvn test '-Dtest=!*IT'`，新增集成测试通过项目隔离数据库流程执行 `scripts/test-backend.sh`。
- [x] 前端运行 `cd frontend && npm test` 和 `npm run build`。
- [x] 构建并启动修改后的本地应用，访问 `/management`，检查服务健康和浏览器错误。
- [x] 浏览器逐项操作周期、部门、榜单标签、排序、目标保存、下钻返回、任务复盘，刷新确认持久化结果。
- [x] 截取完整页面，与确认图并排比对导航、卡片数量、板块顺序、列布局、色彩、文字层级、间距、表格和状态。修复截断、重叠、模糊图表及无法读清的数字。
- [x] 使用相同数据条件复核数字与接口一致；单列效果图示例数字及任务指标口径的合理差异。
- [x] 在常规演示数据量下测量多次加载耗时并记录；明显重复查询或慢查询先定位再优化，不为此引入新缓存系统。
- [x] 回归总览、频道驾驶舱、KOL 和增长闭环常用入口，确认新增功能与旧页面一致。
- [x] 交付可访问页面、完整截图、必要的局部截图、测试结果与已知限制；记录分支和提交，按需请求后续合并授权。

## 实施顺序与验收里程碑

1. 数据口径与配置就绪，周期和责任范围有明确结果。
2. 聚合接口与任务复盘就绪，所有卡片和表格有真实数据来源。
3. 完整页面可操作，下钻、配置与说明全部接通。
4. 测试通过、效果图比对完成，交付最终页面。

建议在当前会话按任务顺序实施，优先保持前后端契约一致。计划阶段仅交付本计划、设计依据和确认图，开发在用户确认执行后开始。

## 实施记录（2026-12-01）

已按六个任务交付，验收细节见 `output/management-dashboard/acceptance.md`。实际文件组织遵循已有模块边界，做了以下调整：

- 责任配置、报表、任务汇总和复盘 API 均封装在 `management` 包；复用 GrowthService，不修改它的既有构造和公开契约。复盘通过 JDBC 表保存。
- 配置及复盘数据库测试集中在 ManagementQueryRepositoryIT，包含整份报表、去重、90 天门槛、幂等、状态版本和非法输入；前端 URL 与请求顺序测试集中在 managementState.test.ts。
- 下钻返回提示由 App 统一承接；频道详情沿用自身等长前期比较，页面明确提示与自然周期报表的差别。
- 任务基线及当前值保持已有 30 天窗口，效果序列为 7 天窗口。任务的任何编辑都会使旧版本复盘失效，旧快照保留。
- 当前演示数据没有预置负责部门、经营目标与运营任务，页面显示真实空态；已通过临时记录验证保存和刷新，验收后清理。
- 保留当前开发分支，不在本次实施中合并或推送。
