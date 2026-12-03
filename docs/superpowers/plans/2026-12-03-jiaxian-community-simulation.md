# 稼先社区全模拟运营实施计划

> 执行时使用 `superpowers:executing-plans`，逐工作包完成测试、实现、验收与本地提交。用 `- [x]` 记录实际完成情况。

**目标** 在社区 Demo 的运营设置中配置模拟任务，用合成的成员、内容和行为跑通导流、专家讨论与频道复盘。

**架构** 任务配置、模板和运行记录存放在现有社区 Demo 的管理数据区。每次运行使用同一演示数据库中的独立 schema，按模拟时间生成业务明细，并复用现有访问流向、PV、互动、积分和人群统计口径。成功批次通过 URL 中的 `runId` 和 API 请求中的 `X-Simulation-Run` 进入现有看板，离开批次后恢复默认 Demo 数据。

**技术栈** Java 17、Spring Boot 3、Maven、OpenGauss、Vue 3、TypeScript、Vite、Element Plus、ECharts。

**设计依据** [已确认的首版范围](#已确认的首版范围)及[稼先社区双端实施计划](2026-12-03-jiaxian-community.md)。以 `codex/jiaxian-community-features` 的 `93084a6` 为当前社区实现基线。

## 已确认的首版范围

- 全部数据由模拟任务生成。使用虚构成员、专家、账号、文章、视频和行为。WeLink、W3 等为模拟来源标签。生成过程使用本地数据，不接企业身份、外部渠道或真实成员资料。
- 入口为「我的 → 运营分析平台 → 运营工具 → 运营设置 → 模拟任务」。普通 Demo 浏览者可查看成功批次，模拟运营账号可配置、运行和归档批次。正式社区实例和原分析演示实例保持各自的权限行为。
- 首版支持运行一次、保存模板、原配置复跑、复制后修改、查看进度、按批次浏览结果及归档。暂缓定时任务。失败和取消批次保留状态及错误摘要。
- 提供三个场景「外部导流与流向」「专家讨论与回访」「频道差距与改进对比」。其中改进对比通过复制基线、只调整一个变量、比较两个成功批次来运行。
- 访问流向默认展示外部入口与站内前三步，下钻沿用同一张图。频道和内容去向需要可查询的聚合数据。站内持续消费包含本次访问的全部后续行为，使用后续行为次数作分母。
- 首版支持总览、访问流向、频道驾驶舱及频道/账号/内容详情、创作者分析、读者分析、积分排行榜的批次浏览。独立跑过这些入口后，再决定管理者看板、KOL 和跨周期告警类看板是否扩展到模拟批次。首版界面标明批次支持范围，打开未接入的页面时明确退出批次。
- 演示验收使用「WeLink 群 → AI学习复盘 → 继续浏览 → 评论 → 专家回复 → 次日回访」，并在匹配的第二个批次只提高文末推荐点击概率。

## 固定口径与参数

| 项目 | 首版约定 |
| --- | --- |
| 模拟时段 | 上海时区。任务明确选择连续 1–31 日。参考比较以模拟期末为统计时点。会话按开始日期归属批次统计区间。 |
| 全站入口默认权重 | 主动打开 5.6%、WeLink 群 33.7%、稼先应用号 17.9%、稼先公众号 2.3%、W3 网站 21.5%、W3 搜索 7.3%、心声社区 2.4%、其他网站 5.9%、待确认 3.4%。前后端以整数基点存储，总计 10,000。 |
| 后续行为构成默认参考 | 综合频道 12.5%、领域频道 2.0%、其他频道 2.5%、个人中心 13.3%、互动操作 8.4%、内容详情页内推荐 4.7%、专家主页 6.1%、一站式搜索 6.0%、旧首页 8.2%、其他 36.3%。实际生成后另展示观测占比。 |
| 次数与会话 | 一次会话只有一个外部来源。连续 30 分钟无行为后产生新访问。媒体完成和停留更新不增加 PV。曝光点击匹配同一次曝光，详情内容浏览独立计 PV。 |
| 模拟规模 | 建议交付默认 1,000 次访问、100 名虚构成员、24 篇图文和视频、14 个模拟日。最大规模由工作包 1 的 OpenGauss 压测验证后固化，前后端采用同一上限。 |
| 继续浏览率 | 至少浏览两篇内容的访问次数 ÷ 至少浏览一篇内容的访问次数。每次访问 PV 为内容 PV ÷ 全部访问次数。 |
| 讨论回复与回访 | 7 天回复率仅纳入拥有完整 7 天观察窗的讨论；回访使用首次收到专家回复后 7 天内的下一次会话，同时单列回到原讨论。分母为拥有完整观察窗且收到专家回复的虚构读者。分母为空显示「—」。 |
| 可复现性 | 固定场景版本、配置、素材目录版本、种子和模拟时段产生相同统计结果。结果校验排除批次 UUID、数据库主键和任务执行时刻。对比任务保留基线种子，同一虚构角色在各阶段用独立的固定随机序列。 |

## 优先审查的五类失败

| 风险 | 对应测试 |
| --- | --- |
| 默认 Demo、历史演示或正式环境的资料进入批次，或请求误写其他批次 | 工作包 1 从共用的内容 ID 读取 A、B 和默认数据，分别核对结果和写保护。 |
| 两个请求并发、服务重启、或投影失败时，任务重复落数据或暴露半成品 | 工作包 3 比对运行命令、状态恢复、事件计数和读取权限。 |
| 相同种子复跑偏离，或修改推荐概率导致入口比例和初期行为也发生变化 | 工作包 2 与 6 比对输入、分阶段明细和结果摘要。 |
| 看板换批次时，日期、明细链接或 CSV 仍沿用上批次，或者权限只在界面判断 | 工作包 1 与 5 验证筛选、空态、非法批次、快速切换和直链访问。 |
| 详情浏览、互动和积分重复计算，流向与内容指标使用不同分母 | 工作包 2 与 6 用精确样本从明细对到看板。 |

## 阶段一　搭建隔离环境和可复跑的数据基础

### 工作包 1　批次存储和权限边界

**主要文件** 新增 `backend/src/main/java/com/jiaxian/analytics/community/simulation/SimulationRunStore.java`、`SimulationSchemaManager.java`、`SimulationDataScope.java`。调整 `CommunityPolicy.java`、`CommunitySecurityConfig.java`、`CommunityEnvironmentGuard.java` 及批次相关建表 SQL。测试放在同包路径下的 `SimulationIsolationIT.java`。

**接口** `SimulationSchemaManager.prepare(UUID runId)` 初始化 `schema.sql` 及冻结的 `simulation-data-v1.sql` 参考数据。活动批次 ID 由白名单查询解析，仅允许服务端生成的 schema 名。运行状态为 `QUEUED → RUNNING → SUCCEEDED / FAILED / CANCELLED`，终态可归档为 `ARCHIVED`。

- [x] 编写 `SimulationIsolationIT`。用 A、B 和默认 Demo 的相同内容 ID 对照；普通身份读取成功批次时获准，创建任务、指定未完成批次、触发管理写 API 时被拒；在正式和历史实例调用新任务接口时不可用。
- [x] 运行 `scripts/test-backend.sh -Dtest=SimulationIsolationIT`，确认首次失败。
- [x] 在隔离测试库验证 OpenGauss 初始化脚本、JPA 与 JDBC 使用同一 schema、连接借还时不继承上一个请求的筛选。启动单独的受控连接，限定 schema 和引用范围。业务身份解析及任务管理连接始终指向默认 Demo 数据区，读批次请求使用单独的只读连接。模拟运营资格由服务端本地演示账号配置授予，普通会话无法通过 URL 或请求参数提权。试跑 1,000 次访问，记录写入时长、峰值连接数与占用空间，再确定上限。
- [x] 重跑集成测试，记录隔离结果和总量上限，在当前开发分支提交本工作包。

### 工作包 2　场景模板和确定性明细

**主要文件** 新增 `SimulationScenario.java`、`SimulationConfig.java`、`SimulationScenarioPlanner.java`、`SimulationEventWriter.java`。复用 `ChannelCatalog.java`、`CommunityProjector.java`、现有积分和 PV 投影逻辑。测试新增 `SimulationScenarioPlannerTest.java`、`SimulationProjectionIT.java`。

**接口** `SimulationScenarioPlanner.plan(SimulationConfig config)` 生成虚构成员、内容、会话和行为。配置包含 `scenario, version, seed, from, to, visits, members, contentCount, sourceWeightsBps, activityWeightsBps, channelKeys, funnel`。前三类场景提供默认模板，调参沿用同一配置模型。

- [x] 编写测试。默认模板 1,000 次访问应有 WeLink 337 次、W3 网站 215 次、待确认 34 次，总和 1,000；权重为负或总和不合规应被拒。同一曝光先记录可见或先记录点击，都只产生一行曝光。连续 29 分钟仍在同一访问，达到 30 分钟产生新访问。
- [x] 运行 `scripts/test-backend.sh -Dtest=SimulationScenarioPlannerTest,SimulationProjectionIT`，确认首次失败。
- [x] 实现固定种子的分配逻辑和批次时钟。按事件发生时间写入合成明细，使用稳定的逻辑事件键。访问步骤保留目标频道与内容标识，路径层仍按行为类别聚合。按同一口径生成曝光、PV、停留、互动、评论回复、积分与后续访问。复用首版 28 个频道目录与本地媒体。
- [x] 重跑测试，对账曝光、点击、PV、积分与会话总数。确认相同配置复跑一致，提交本工作包。

## 阶段二　交付运营设置和批次看板

### 工作包 3　任务运行和恢复

**主要文件** 新增 `SimulationRunController.java`、`SimulationRunService.java`、`SimulationRunWorker.java`。测试新增 `SimulationRunIT.java`。

**接口** `GET /api/community/operations/simulations/scenarios`、`GET/POST /templates`、`PATCH /templates/{id}`、`GET/POST /runs`、`GET /runs/{id}`、`POST /runs/{id}/rerun`、`POST /runs/{id}/cancel`、`POST /runs/{id}/archive`，短路径沿用同一 API 前缀。创建和复跑请求传 `requestKey` 作为幂等键；复跑产生新批次。状态响应包含 `runId, status, stage, progress, config, resultSummary, failureMessage`。

- [x] 编写测试。重复提交同一键只返回一个批次；不同请求复跑生成两个批次；取消后不继续生成；模拟重启后按运行记录恢复，最终结果一致；失败批次不可读；归档只影响选中批次的可见性。
- [x] 运行 `scripts/test-backend.sh -Dtest=SimulationRunIT`，确认首次失败。
- [x] 实现持久化任务锁与运行控制。生成、投影、核对依次更新进度，按确定性键安全重试；完整核对后才开放读取。不自动删除批次 schema。
- [x] 重跑测试，使用两个并发请求和一次中途故障核对状态，提交本工作包。

### 工作包 4　运营设置页面

**主要文件** 新增 `frontend/src/views/simulation/SimulationSettingsView.vue`、`SimulationRunView.vue`、`frontend/src/api/simulation.ts`。调整 `frontend/src/navigation/dashboardNavigation.ts`、`frontend/src/router/index.ts`。新增 `frontend/src/views/simulation/simulationSettings.test.ts`。

**接口** `/operations/settings/simulation` 显示场景、参数和最近任务；`/operations/settings/simulation/runs/:runId` 显示进度、结果和看板链接。只读用户看到成功批次和详情，写操作按钮按服务端权限显示。

- [x] 编写测试。入口只在社区 Demo 的运营设置出现；来源或行为比例合计错误时可定位到字段；保存模板后刷新可恢复；重复点击运行使用同一 `requestKey`；只有成功批次可打开结果看板。
- [x] 运行 `cd frontend && npm test -- simulationSettings`，确认首次失败。
- [x] 实现场景卡、基础参数、展开的来源与行为配置、运行状态及历史列表。手机单列编辑，PC 使用配置与运行概要两列。
- [x] 重跑测试和 `npm run build`。用 390 和 1440 像素验证配置、运行、失败详情和复跑，提交本工作包。

### 工作包 5　看板批次筛选及流向下钻

**主要文件** 新增 `frontend/src/simulation/runScope.ts`，调整 `frontend/src/api/http.ts`、`App.vue`、`VisitFlowView.vue`、`CommunityVisitFlow.java` 和已支持看板的共享详情链接。新增 `SimulationDashboardIT.java`、`frontend/src/simulation/runScope.test.ts`。

**接口** 只有已登记的看板只读 API 使用 `X-Simulation-Run`。URL 中的 `runId` 便于刷新、分享和跨看板延续。首次打开批次默认使用该批次日期范围；切换批次清理上次的结果、明细 ID 和过期请求。流向详情返回该前缀下聚合后的频道和内容去向。

- [x] 编写测试。测试 A、B 批次与无筛选数据，覆盖 URL 刷新、快速切换、跨看板跳转、内容详情、已支持页面导出、待确认来源和未知批次。未知或不可用批次必须有明确反馈。
- [x] 运行 `scripts/test-backend.sh -Dtest=SimulationDashboardIT` 和 `cd frontend && npm test -- runScope`，确认首次失败。
- [x] 加入批次筛选、日期和标签，批次状态从服务端读取。用现有流向图保留前三步和下钻，补齐点击路径后的频道与内容明细。按批次日期读取看板，已支持页面的导出使用当前批次。
- [x] 重跑测试，390 像素检查筛选与详情，819 和 1440 像素检查四列全貌、路径下钻与返回外部入口，提交本工作包。

## 阶段三　跑完对比场景并验收

### 工作包 6　前后对比和全量验收

**主要文件** 新增 `SimulationComparisonService.java`、`frontend/src/views/simulation/SimulationComparisonView.vue`、`scripts/smoke-simulation.py`。新增 `SimulationComparisonIT.java`，更新 `README.md` 的启动和使用步骤。

**接口** `GET /api/community/operations/simulations/compare?baselineRunId=&variantRunId=` 返回两批次配置差异、指标原值、分母及变化。仅比较成功批次。基线复制的推荐案例仅提高文末推荐点击概率。

- [x] 编写确定性验收。固定 1,000 次访问和首个场景默认来源，基线推荐点击概率 20%，改进组 30%。两组的入口次数、初始曝光和虚构角色规模必须一致。用固定夹具对账「WeLink 群 → AI学习内容 → 继续浏览 → 评论」，并验证专家回复和次日回访。另测零分母与不完整观察窗。
- [x] 运行 `scripts/test-backend.sh -Dtest=SimulationComparisonIT`，确认首次失败。
- [x] 实现对比页和冒烟脚本。对比页展示配置差异、PV、每次访问 PV、继续浏览率、讨论回复率和回访率，可打开任一批次的流向和内容明细。界面将对比结论标记为由模拟假设条件产生。
- [x] 重跑专项测试和模拟冒烟。再运行前端 `npm test`、`npm run build`、后端 `mvn test '-Dtest=!*IT'` 和 `scripts/test-backend.sh`。确认原分析演示及默认社区 Demo 仍可打开，数据库内旧数据保持原值。
- [x] 保留手机和 PC 的任务配置、批次运行、访问流向与对比结果截图。记录三个阶段的结果和实测限制，提交工作包及验收结论。

## 阶段放行

| 阶段 | 放行标准 |
| --- | --- |
| 一 | 同一份参数可独立复跑，数据与业务权限隔离，既有演示数据无变动，主指标能按事件明细复算。 |
| 二 | 运营人员在手机和 PC 上均可从设置运行任务，成功后能在看板筛选批次，流向可下钻到频道和内容。 |
| 三 | 两个模拟批次完成一次控制变量对比，访问、PV、互动和积分跨看板对账。全量回归通过并留有截图。 |


## 2026-12-03 验收结果

三个阶段全部通过。在 390 和 1440 像素验证运营设置、模板、运行、批次结果和对比。在 819 和 1440 像素验证访问流向、内容去向和返回外部入口。

对照样本各 1,000 次访问、初始曝光各 1,000 次，详情 PV 1,217 → 1,323，继续浏览率 21.7% → 32.3%。本机用时约 14.1 秒和 13.1 秒，存储约 11 MB 和 12 MB，连接池上限为 4。统计口径区分收到回复后再次访问社区与回到原讨论。

前端 202 项、后端 737 项测试通过，独立后端单测 443 项、生产构建和合成运营 HTTP 冒烟通过。验收文件在本机 `output/jiaxian-community-simulation/`。
