# 稼先社区双端实施计划

> 执行时使用 superpowers:executing-plans 或经用户选定的 superpowers:subagent-driven-development。每个工作包独立验收，先写回归测试，再实现。

**目标** 在现有运营分析平台的同一项目内提供手机版和 PC 版稼先社区，打通内容消费、创作、运营度量三条链路。

**架构** 社区与运营看板使用独立的 Vue 页面外壳，共用 Spring Boot 服务。社区 API 负责内容、关系、互动和权限，行为投影把社区事件转换为现有统计口径。历史分析演示、社区 Demo 和正式社区使用独立配置及独立数据实例。

**技术栈** Vue 3、TypeScript、Vite、Spring Boot 3、Java 17、OpenGauss、现有 Docker Compose。

**设计依据** 已确认的手机版和 PC 版稼先社区原型《稼先社区手机与 PC 设计》（`jiaxian-community-ux.html`），以及下面的首版范围。开发在 `codex/jiaxian-community-features` 分支上进行，基线为 `d1d1e5c`。

## 首版范围与约定

- 手机首页使用单列图文流、横向频道栏和底部「首页 / 视频 / 我的」。PC 首页使用内容主列与侧栏，侧栏提供「社区热版」和「直播预告」。两端提供搜索、全部频道与发布。
- 频道默认打开「推荐」。全部频道入口按下列顺序横向排列或分组展示，共 28 个，前 5 个为综合分发入口，其余 23 个为可发布的领域频道。首版使用固定顺序。
- 关注流按已关注账号最近发布排序。推荐流先用运营选编、发布时间和稳定次序。热版使用近 24 小时社区有效互动热度。领域频道按发布时间倒序。视频频道展示视频与可播放的直播回放。
- 用户可看图文和视频，发布、保存草稿、点赞、评论、收藏、关注与分享。直播首版提供预告、预约和回放，社区内开播列入后续范围。
- 运营入口位于两端的「我的」。正式环境由服务端运营角色控制页面与 API。社区 Demo 默认所有浏览者可打开运营看板并查看演示数据。销毁数据、调权重等管理写操作沿用专门授权，演示普通身份只拥有看板读取权限。
- 首版建议把用户端挂在 `/community`。已有看板和链接继续使用现有路径。在社区模式下，运营页面通过「我的」进入，并提供「返回社区」入口。

### 频道清单

```text
关注、推荐、热版、直播、视频、AI学习、无线、计算、终端、华为云、战略、交付服务、供应链、数通、ADN、服务软件、数据存储、半导体、云核、光、能源、智能汽车、AI研发、知识产权、制造、质量、海外研究所、2012
```

社区频道目录通过稳定的 `key` 和排序字段关联现有 `channel.id`。界面「热版」映射现有「热点」统计入口，「ADN」映射「自动驾驶网络ADN」。发布时后端只接受有效领域频道。界面按目录的顺序渲染，不从数据库插入顺序推断。

## 审查重点

| 风险 | 对应验收 |
| --- | --- |
| 旧库频道顺序不同，别名被当成新频道 | 工作包 1 在已有库读取 28 项，验证「热版」「ADN」仍指向既有 ID |
| 正式普通成员通过收藏的看板链接或 API 访问运营数据 | 工作包 2 验证直接访问返回 403，社区 Demo 的看板读取仍可用 |
| 草稿对外可见，或并发发布生成两份内容 | 工作包 3 验证跨账号读取被拒，同一草稿只生成一个已发布内容 ID |
| 重试重复记 PV、曝光或积分，互动日志与状态脱节 | 工作包 4 和 6 验证并发重试、投影失败后重放、先曝光后点击的计数 |
| 模拟器清空表影响社区内容和行为，或者篡改跨入口归因 | 工作包 2 和 7 验证独立库及回填防护，重跑已知三步路径样本 |

## 工作包 1 · 频道目录和双端外壳

**文件** `backend/src/main/java/com/jiaxian/analytics/community/ChannelCatalog.java`、`CommunityChannelController.java`、`frontend/src/router/index.ts`、`frontend/src/App.vue`、`frontend/src/views/community/CommunityShell.vue`、`frontend/src/api/community.ts`。

**接口** `GET /api/community/channels` 返回 `{key, id, label, type, sortOrder}[]`。建立 `/community`、`/community/channels/:key`、`/community/me`，PC 和手机复用这些路径。

- [ ] 先写 `ChannelCatalogTest`，断言 28 项名称、顺序、5/23 分类、别名 ID 映射和禁用旧频道的排除。前端 `communityRoutes.test.ts` 覆盖社区路由与旧看板路由。
- [ ] 运行相关用例，确认现有实现无法满足断言。实现目录及两个页面外壳，频道栏支持横向浏览，全部频道按 5/23 展示。
- [ ] 推进本地验收，验证默认推荐、任一频道深链刷新、360 与 390 像素手机宽度、1024 与 1440 像素 PC 宽度，以及既有看板仍能直接打开。

## 工作包 2 · 会话、运营授权与演示隔离

**文件** `backend/src/main/java/com/jiaxian/analytics/community/security/CommunitySecurityConfig.java`、`CommunityViewerController.java`、`backend/src/main/resources/application.yml`、`docker-compose.yml`、`frontend/src/views/community/CommunityProfileView.vue`。

**接口** `GET /api/community/me` 返回 `{memberId, displayName, canOpenOperations, demo}`。服务端按会话解析账号和角色。正式环境接入部署方指定的企业身份提供方。社区 Demo 由服务端分配演示身份。用户角色由服务端维护。

- [ ] 先写 `CommunityAccessIT`，覆盖匿名 401、成员查看运营资源 403、运营角色访问成功、Demo 默认看板可读、普通 Demo 身份的管理写操作被拒绝；覆盖直接打开旧看板路径和直接调用旧接口。
- [ ] 实现按部署模式启用的访问策略。正式模式下，`/api/community/**` 使用成员会话及对象级校验，既有运营 API 与 `/api/community/operations/**` 统一经运营权限校验，系统管理写操作另有授权。未认证的运营 API 返回 401，已认证但无权限返回 403。受保护的写请求校验 CSRF。社区身份和角色不由前端传参决定。
- [ ] 社区 Demo 单独配置数据库、Redis 命名空间与 Kafka 资源，使用合成样本。现有历史模拟器会批量清空内容和员工等表，社区模式对历史回填及实时模拟入口都关闭，并在回填服务入口防止直接调用。正式模式启动时拒绝启用 Demo 权限。
- [ ] 两端「我的」根据 `canOpenOperations` 显示入口。覆盖实际会话下的展示与直链权限，切向已有分析演示环境时验证原工作流依旧可用。

## 工作包 3 · 内容、信息流与搜索

**文件** `backend/src/main/java/com/jiaxian/analytics/community/ContentController.java`、`CommunityContentService.java`、`CommunityFeedQuery.java`、`backend/src/main/resources/schema.sql`、`frontend/src/views/community/CommunityFeedView.vue`、`CommunityContentView.vue`、`CommunityComposeView.vue`。

**接口** `GET /api/community/feed?channel=&cursor=`、`GET /api/community/search?q=&cursor=`、`GET /api/community/contents/{id}`、`POST /api/community/drafts`、`PATCH /api/community/drafts/{id}`、`POST /api/community/drafts/{id}/publish`。列表返回 `{items,nextCursor}`，详细内容使用已发布内容 ID。

- [ ] 先写 `CommunityContentIT`，覆盖草稿仅作者可见、领域频道校验、文章与视频字段、重复发布、同时间内容分页、空频道、加载失败可重试和关键词只搜到已发布内容。
- [ ] 使用增量、可重复的 SQL，新增草稿表和发布内容正文元数据表。首次发布在同一事务内创建现有 `content` / `content_author` 维度及社区正文、封面、标签、可播放媒体引用。草稿与发布结果通过唯一关联保证重试只生成一个 ID。同一事务写入已发布事件，定义社区发件箱表及 `append(eventKey, memberId, type, payload)` 写入接口供工作包 4 和 6 使用。兼容历史内容行，正文缺失的模拟记录只在旧分析环境使用。
- [ ] 实现按频道和内容类型筛选信息流，游标采用与排序一致的时间和唯一 ID，推荐补充稳定选编序号。搜索匹配标题、正文或标签，返回受可见性约束的结果。
- [ ] 按原型交付推荐信息流、领域流、视频列表和详情页。发布表单提供草稿、发布成功后的可分享详情地址，PC 与手机使用同一个内容 ID。

## 工作包 4 · 互动与个人中心

**文件** `backend/src/main/java/com/jiaxian/analytics/community/CommunityInteractionController.java`、`CommunityInteractionService.java`、`frontend/src/views/community/CommunityProfileView.vue`、`CommunityContentView.vue`。

**接口** 内容下的 `/comments` 支持读取与提交，`PUT /api/community/contents/{id}/reaction` 设置 `{kind, active}`，`PUT /api/community/accounts/{id}/follow` 设置 `{active}`；「我的」查询 `/api/community/me/{saved,following,posts,drafts}`。分享生成可直接打开的社区内容链接。

- [ ] 先写 `CommunityInteractionIT`，覆盖点赞与收藏的重复提交和取消、关注后「关注」流变化、跨内容回复被拒、评论重试只生成一条、他人无法读取自己的私有集合。
- [ ] 评论正文以附表扩展现有 `comment`。点赞、收藏和关注采用基于操作者与目标的唯一状态记录，在同一事务写行为发件箱。评论使用客户端操作键作幂等处理。分享使用受控来源参数，访问权限仍由详情页判断。
- [ ] 上线两端的收藏、关注、发布与草稿清单，详情页交互失败时恢复正确状态。验证重复点击与网络重试。

## 工作包 5 · 热版与直播

**文件** `backend/src/main/java/com/jiaxian/analytics/community/TrendingController.java`、`LiveController.java`、`frontend/src/views/community/CommunityTrendingView.vue`、`CommunityLiveView.vue`。

**接口** `GET /api/community/trending`、`GET /api/community/live`、`PUT /api/community/live/{id}/reservation`。预约请求使用 `{active}`。直播返回场次时间、状态、预约状态与可用回放引用。

- [ ] 先写 `CommunityDiscoveryIT`，覆盖过去 24 小时边界、热度并列排序、不可见内容排除、跨设备预约一致、取消后状态正确、回放链接仅在可用时展示。
- [ ] 热版建议首版按每个成员对每个内容计一次有效互动人数，按人数、发布时间和内容 ID 稳定排序。真实社区采用同一统计窗口，后台规则可在验证后再迭代。
- [ ] 实现预告、预约、取消与回放。PC 首页右侧摘要和两端完整热版、直播频道复用同一接口。Demo 使用独立的样例场次与可合法使用的视频媒体。

## 工作包 6 · 事件接入和统计对账

**文件** `backend/src/main/java/com/jiaxian/analytics/community/events/CommunityEventController.java`、`CommunityEventProjector.java`、`CommunityOutboxWorker.java`、`frontend/src/community/telemetry.ts`。

**接口** `POST /api/community/visits` 接收入口来源并在首次进站或会话超时后返回绑定到当前成员的 `visitId`。`POST /api/community/events` 接收 `eventId, visitId, type, contentId?, entryChannelId?, impressionId?, occurredAt`。服务端从会话识别成员，按首次接收顺序分配会话内序号。客户端重试沿用同一事件键。业务写操作由服务端生成事件，对已有访问关联使用同一序号分配规则。

- [ ] 先写 `CommunityEventProjectionIT`，覆盖「同一曝光先可见后点击」「先点击再收到曝光」「同一事件重试两次」「同一事务投影失败再重放」「重复点赞后积分不变」。
- [ ] 区分曝光、点击、详情浏览、停留和读完或播完。一个 `impressionId` 对应一条曝光，点击更新同一条记录，详情加载成功后用独立浏览键记 PV。外部进站来源按服务端允许的来源键及可用跳转信息归因，无法确认时归为待确认。沿用 `ENTRY / SEARCH / SHARE / OTHER` 作为既有分析口径，外部来源和站内导航步骤单独保存。数据元字段包括内容归属频道、站内入口频道、外部来源及会话序号。
- [ ] 浏览事件先幂等落库，业务写操作与事件发件箱同事务保存，后台投影按事件键幂等生成 `impression`、`pv_log`、`search_log`、`engagement_log`、行为和积分记录。复用现有权重及统计逻辑，避免借用模拟器写入路径产生重复曝光或第二条评论。
- [ ] 建立一组可复算的最小样本，验证曝光 1、点击 1、PV 1，并核对两端同一互动的状态、积分流水和既有分析统计。

## 工作包 7 · 访问流向与双端验收

**文件** `backend/src/main/java/com/jiaxian/analytics/community/events/CommunityVisitFlowQuery.java`、`CommunityVisitFlowController.java`、`frontend/src/views/VisitFlowView.vue`、`frontend/src/visitFlow/deltaModel.ts`。

**接口** 在社区部署中提供运营专用 `GET /api/community/operations/visit-flow?from=&to=&prefix=`，返回当前范围会话数和带访问次数的路径。查询口径按会话进入时间及固定 `Asia/Shanghai` 对应日期区间处理，首屏聚合外部入口和站内最多三步。

- [ ] 先写 `CommunityVisitFlowIT`，覆盖 30 分钟无行为后返回算新访问、同一人多次访问分别计数、站内跳转保留首次来源、事件乱序重放不改变路径、同一前缀继续下钻。
- [ ] 对社区实例接入实际采集、按会话聚合。独立历史演示实例继续使用标注为「模拟演示」的路径。复用现有分道图、路径定位和钻取界面。
- [ ] 跑通样例链路「WeLink 群 → AI学习文章 → 继续浏览 → 评论」，核对外部来源、站内去向、PV 和互动。验证系统模拟器无法清空社区实例，历史分析演示流程仍能正常运行。
- [ ] 进行双端浏览器验收。检查首页、全部频道、推荐、热版、视频、直播、详情、发布、我的及运营入口，核对 28 个频道顺序，以及运营端 819 像素下图表和右侧标签。对照已批准的手机和 PC 原型保留实际页面截图。
- [ ] 在隔离测试环境运行 `cd frontend && npm test && npm run build`、`cd backend && mvn test '-Dtest=!*IT'`、`scripts/test-backend.sh`，以及包含社区登录、发布、互动与分析对账的专用冒烟流程。

## 执行与放行顺序

- **阶段一** 完成工作包 1–2，先验收双端外壳、全量频道和权限边界。
- **阶段二** 完成工作包 3–5，串通从浏览到发布、互动与回访的社区体验。热版和前台交互先用独立样本核验。
- **阶段三** 完成工作包 6–7，核对计数、来源、积分和流向，完成两端与旧看板的回归验收。
- 各工作包验收后独立记录本地提交。对外发布前，归档环境配置、数据库备份和前一版镜像。出现权限泄漏或计数对账差异时，先切回原版本，保留社区数据供复盘。

## 2026-12-03 验收记录

| 阶段 | 验收结论 | 证据 |
| --- | --- | --- |
| 一 · 工作包 1–2 | 本地通过 | 360、390、1024、1440 像素验证默认推荐、28 个频道、深链、个人中心与看板入口。服务端验证正式匿名、普通成员、运营角色、CSRF 与 Demo 数据隔离。 |
| 二 · 工作包 3–5 | 本地通过 | `CommunityCoreIT` 覆盖草稿权限、幂等发布、分页、关注、互动、热版及预约。双端浏览器核对首页、全部频道、我的、热版、直播、视频、详情与发布原型。 |
| 三 · 工作包 6–7 | 本地通过 | `CommunityTelemetryIT` 验证来源、超时、事件顺序、曝光合并、PV 与积分投影、失败重放。社区冒烟和 819、1440 像素浏览器核对验证下钻与返回。原分析实例在 819 像素继续展示 1,000 次合成访问。 |

工作包用例分别归入 `CommunityAccessIT`、`CommunityCoreIT` 和 `CommunityTelemetryIT`，可通过 `scripts/test-backend.sh` 运行。前端 197 项、后端全量 727 项测试通过，前端构建通过。截图与实际数据示例保存在本机的 `output/jiaxian-community-acceptance/`。

正式企业身份提供方尚待联调。Demo 视频为合法样例素材制作的 12 秒回放。
