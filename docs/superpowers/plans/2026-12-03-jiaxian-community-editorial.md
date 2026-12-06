# 稼先社区双端内容流与热榜实施计划

> 执行时使用 `superpowers:executing-plans`，按三个阶段逐项验证。通过后更新对应复选框。

**目标** 在现有社区 Demo 上交付红白主题、内容丰富的双端信息流和独立热榜，为技术内容发现、专家交流和运营复盘提供可演示的路径。

**架构** 社区继续共用 Vue 路由、Spring Boot API 和 OpenGauss。默认演示库提供可浏览的模拟内容和样本热榜，运营设置继续管理隔离的模拟任务批次。内容详情、发布、互动、搜索和运营入口复用现有能力。

**技术栈** Vue 3、TypeScript、Vite、Element Plus、Java 17、Spring Boot 3、Maven、OpenGauss。

**设计依据** 对话中定稿的红白版 [推荐页与单列热榜效果图](/Users/redschapira/.codex/visualizations/2026/10/28/01a18131-2ef2-7e70-b8c9-6f87652ae26f/jiaxian-pc-editorial.html) 优先于早期效果图。现有功能见 [双端社区实施计划](2026-12-03-jiaxian-community.md) 和 [全模拟运营实施计划](2026-12-03-jiaxian-community-simulation.md)。以当前开发分支 `codex/jiaxian-community-features` 的 `99dace5` 为计划基线。

## 全局约定

- 社区展示顺序为关注、推荐、热榜、直播、视频、AI学习、无线、计算、终端、华为云、战略、交付服务、供应链、数通、ADN、服务软件、数据存储、半导体、云核、光、能源、智能汽车、AI研发、知识产权、制造、质量、海外研究所、2012。公开路由继续使用 `/community/channels/trending`，热榜的分析归因键继续使用 `trending`。
- 23 个领域频道各提供至少 20 条不同的已发布模拟内容。推荐、关注、热榜、直播和视频各按自己的规则在默认 Demo 中提供至少 20 条可浏览记录。数量按频道累计可浏览的不同 ID 验收。关注数量以首次打开为准，后续由用户关注关系决定。搜索结果按实际命中返回。
- 推荐和领域频道使用 PC 双列、手机单列。卡片支持纯文、右侧单图、三图和视频，显示实际返回的作者、发布时间和评论数。热榜在两端均为单列，先切换榜单，再看置顶和连续排名。颜色和结构以定稿为准，验证范围包括社区首页、频道、详情、发布及「我的」。
- 资料、作者、行为与直播场次全部使用模拟样本。采用同一社区主题的范围为面向成员的页面。运营入口位于「我的 → 运营分析平台」，Demo 默认可打开，正式角色仍由服务端校验。「运营工具 → 运营设置 → 模拟任务」保留当前配置与运行方式。默认社区演示语料的数量要求与隔离模拟任务的参数上限分别管理。
- 使用已有开发分支。本次实现只添加新版演示语料，保留既有样例、访问记录、用户操作及运行批次。升级测试用独立数据库或隔离演示实例。禁止在验收时调用清空数据的历史回填脚本。
- 开发按任务先写测试，再实现和复验。通过人工视觉对照及对应测试后才记录阶段通过。计划中的数据策略、接口和断点是实施约定，供开发时验证。

## 优先核对的情形

| 情形 | 验证点 |
| --- | --- |
| 旧 Demo 已完成首版初始化，再次升级或重启 | 阶段一比对新旧记录和重复执行结果，确认不覆盖旧内容，不重复创建。 |
| 新访问者打开「关注」，随后取消推荐关注 | 阶段一验证初始化后至少 20 条，反复进入页面也不恢复已取消关注。 |
| Demo 隔天打开，近 24 小时参与人数不足 | 阶段一验证样本榜单仍可读，显示样本时段，与近期参与记录分开。 |
| 长标题、缺图、旧内容、快速切换榜单 | 阶段二验证布局回退和错误重试，过时请求不能替换当前列表。 |
| 有多个点击目标、重复筛选或刷新 | 阶段三从榜单与内容流进入详情，对账曝光、点击和 PV，检查权限和批次能否正常读取。 |

## 阶段一 · 扩充模拟数据并打通接口

### 任务 1 · 内容供给、媒体与演示初始化

**文件** 修改 `backend/src/main/java/com/jiaxian/analytics/community/CommunityDemoSeed.java`、`CommunityFeedQuery.java`、`ChannelCatalog.java`、`security/CommunityIdentityStore.java`、`security/CommunityViewer.java` 和 `backend/src/main/resources/schema.sql`。新增 `backend/src/main/resources/community/demo-editorial-v2.json` 及同包的 `CommunityDemoCorpus.java`。覆盖 `backend/src/test/java/com/jiaxian/analytics/community/ChannelCatalogTest.java`，新增同目录 `CommunityDemoCorpusTest.java`、`CommunityDemoEditorialIT.java`。

**接口** `GET /api/community/channels` 只更新热榜显示名。原有 `GET /api/community/feed?channel=...&cursor=...`、搜索和详情继续返回原字段，`CommunityFeedQuery.Post` 增加有序 `imageUrls: string[]`。旧内容没有媒体明细时，以原 `coverUrl` 生成单图列表或空列表。图片按内容 ID 和位置保存，分页先查内容，再批量获取当页图片，避免图片行改变分页和去重。现有发帖路径继续支持纯文、单封面和视频。

- [x] 添加目录与语料测试，逐一校验 28 个名称及顺序。23 个领域频道各准备 20 条新版样本，标题和正文与所属领域匹配，每个领域包含文章和视频。全站至少有 20 个可播放的视频 ID，推荐首屏覆盖四种卡片。在验收样本中，每种卡片提供完整元数据。
- [x] 添加集成测试，覆盖首版已初始化的库、空演示库、同版本执行两次、旧单图降级、三图顺序、分页无重复、新 Demo 会话默认关注，以及取消后重启不恢复。直播验证至少 20 条可浏览场次，包含可播放的回放与可预约的预告。
- [x] 运行 `scripts/test-backend.sh -Dtest=ChannelCatalogTest,CommunityDemoCorpusTest,CommunityDemoEditorialIT`，确认断言能识别当前数据量和接口缺口。
- [x] 实现 `edition-2` 的事务式追加。以版本锁确保只完整应用一次，样本使用稳定标识，保留 `edition-1` 原样例。文章通过既有发布模型落库。为推荐配置四种卡片的展示顺序。直播回放关联实际可播放的模拟视频，预约沿用现有服务；预告自然过期后仍可浏览历史场次，回放保持可用。媒体放在现有本地素材目录，视频示例与对应标题和正文保持一致；同一演示片段复用时标注样例片段。
- [x] 为虚构 Demo 会话建一次性默认关注关系，覆盖新会话以及无关注历史的旧 Demo 会话。已有关注或取消历史的旧会话沿用自己的选择。关注流使用同一套真实关系查询。
- [x] 重跑本任务命令。在隔离 Demo 确认 23 个领域频道逐一可取得至少 20 条，推荐、初始关注、直播和视频各达到最低数量。记录重跑前后数量和 ID 对照。

### 任务 2 · 热榜的分榜、置顶和数据来源

**文件** 修改 `backend/src/main/java/com/jiaxian/analytics/community/CommunityDiscoveryController.java`、`CommunityDiscoveryService.java`，扩展任务 1 的 `CommunityDemoCorpus.java`、`CommunityDemoSeed.java` 和 `schema.sql`，新增 `backend/src/test/java/com/jiaxian/analytics/community/CommunityTrendingIT.java`。

**接口** 新增 `GET /api/community/trending/board?kind=all|discussion|video`，返回 `{ kind, source, from, asOf, pinned, items }`。 `source` 为 `RECENT` 或 `DEMO_SAMPLE`，`pinned` 可空，`items` 每项含 `id,title,channelLabel,participants,publishedAt`。保留原 `GET /api/community/trending` 的数组响应和既有调用。

- [x] 编写时间和筛选测试。热榜按上海时间最近 24 小时内对同一内容产生合格互动的去重人数排序。同一个人多种行为只算一人，动作资格复用现有查询，排序依次为人数、发布时间和内容 ID 降序。验证起止边界、同分顺序、视频和技术图文分别取数、非法 `kind` 返回 400、置顶移出排名且不占名次。
- [x] 编写样本隔离测试。默认 Demo 的近期技术图文榜或视频榜不足 20 条时，三个榜单一起使用同一个明确标注时段的模拟快照。每个分榜至少 20 条，置顶可单独打开。近期两类都达到 20 条时切回近期实算。正式环境只用近期实算，参与数为零或内容不足时返回实际条数。
- [x] 运行 `scripts/test-backend.sh -Dtest=CommunityCoreIT,CommunityTrendingIT`，确认现有接口行为和新增断言覆盖的差异。
- [x] 从共用的近期排名查询构建分榜，按内容类型筛选后再截取前 20 名。用独立的演示快照保存模拟时段、置顶和按虚构参与者去重后的快照人数，写入新版种子事务。榜单响应只用一种数据来源。维护社区默认 Demo、正式实例和模拟分析批次之间的隔离，快照在运营看板中不计为近期互动。
- [x] 重跑测试。用固定样本核对 1 个置顶、20 条榜单记录，以及切换各榜单和过了一天后展示的数据来源。阶段一通过后保留接口响应样本，供阶段二开发和验收。

## 阶段二 · 上线社区主题与双端界面

### 任务 3 · 红白主题、导航与四类卡片

**文件** 调整 `frontend/src/views/community/CommunityShell.vue`、`CommunityFeedView.vue`、`CommunityPostCard.vue`、`community.css` 和 `frontend/src/api/community.ts`。新增 `frontend/src/community/feedPresentation.ts` 与 `feedPresentation.test.ts`，根据需要调整社区频道与详情的已有测试。

**接口** `postLayout(post: CommunityPost): 'text' | 'side-image' | 'gallery' | 'video'`。视频优先识别，文章根据有效图片数量决定排版，三张及以上展示前三张，一或两张采用右侧单图。缺图、旧字段或图片请求失败时保留可读标题、信息和跳转。

- [x] 编写展示测试，覆盖四类卡片、旧封面、未知图片列表、无效图片、缺少视频时长、长标题和 28 个频道顺序。列表页面保持内容 ID 唯一，视频内容可以打开详情播放。
- [x] 运行 `cd frontend && npm test -- feedPresentation communityRoutes`，确认新增用例能暴露缺口。
- [x] 继承社区壳的红色顶部、白色内容区、浅灰边界和深色标题。选中频道用红色强调。推荐、关注、领域、视频、直播内容列表按定稿适配，文章和视频流采用同一套卡片与元数据，保留既有直播状态和预约操作。推荐移除影响首屏两栏的独立大头图和侧栏。选择现有 690 像素断点，`691px` 起内容区双列，`690px` 及以下为单列。
- [x] 在卡片外层保留原有的可见曝光观察，标题和媒体共享此卡片的频道与曝光标识。继续使用后端游标加载更多。重跑测试并运行 `cd frontend && npm run build`，比对 390 和 1024 像素的推荐页首屏。

### 任务 4 · 单列热榜及分榜交互

**文件** 新增 `frontend/src/views/community/CommunityTrendingView.vue`。修改 `frontend/src/views/community/CommunityFeedView.vue`、`CommunityTrackedLink.vue`、`community.css` 和 `frontend/src/api/community.ts`。可复用原 `channels/:key` 路由，在识别到 `trending` 时渲染榜单视图。

- [x] 创建榜单交互验证用例，覆盖默认全站热榜、切换及刷新三种分榜、置顶无名次、前三突出、20 条连续排名、空态和错误重试。以 URL `?board=discussion` 等保存当前分榜，直接打开和浏览器返回时恢复；快速切换以最后一次请求为准。
- [x] 实现红色榜单头、横向子榜单、跨整行的置顶和白底连续排名。移动端保留标题、排名和参与人数，窄屏可省略右侧频道列。样本数据展示「模拟热榜」及对应时段，近期数据展示「近 24 小时」。根据服务端发布时间与 `asOf` 判断「新」，有有效参与人数的前两名可显示「热」。标题和整行共用一个可点击链接。
- [x] 运行前端测试及构建。分别用 390、819、1024、1440 像素检查单列热榜，确认首屏可见榜单切换、置顶和前三名。阶段二通过后保存手机和 PC 截图。

## 阶段三 · 联调回归与双端验收

### 任务 5 · 业务路径、运营入口和效果图对比

**文件** 扩展 `scripts/smoke-community.py` 或同目录只读检查脚本，复用 `scripts/smoke-simulation.py`。扩展 `backend/src/test/java/com/jiaxian/analytics/community/CommunityTelemetryIT.java` 和 `backend/src/test/java/com/jiaxian/analytics/community/security/CommunityAccessIT.java` 中的回归覆盖。更新 `README.md` 说明模拟榜单与验证入口。

- [x] 对账「推荐/领域频道或热榜 → 详情 → 播放、评论或收藏 → 我的」。使用隔离实例核对同一展示只记一次曝光，详情点击仍归于正确入口，达到浏览条件后只计一次 PV。校验发布、搜索、关注与取消关注、视频和直播回放、预约和取消预约。
- [x] 验证 Demo 普通访问者可通过「我的」进入运营分析平台，模拟任务写操作仍要求 Demo 运营权限。正式非运营账号无法直接访问运营功能，运营角色能进入。打开既有模拟批次和两个看板，核对批次过滤与默认 Demo 数据分离。权限按现有接口判断。
- [x] 跑完前端全量测试和构建，运行 `scripts/test-backend.sh` 和隔离实例的社区冒烟。对全部 28 个频道逐一验证首屏和追加页数量，检查重复 ID、资源失效和错误响应。涉及新增样例文章或新运行批次的冒烟限用测试环境。
- [x] 以 **390 px 手机、1024 px 定稿预览宽度、1440 px PC** 对齐验收截图，以 **320 px 和 819 px** 补充检查边界。推荐截图需看到首屏的卡片层级并补齐四种卡片示例。热榜截图覆盖榜头、置顶、前三及第 20 名，跨屏用完整滚动截图。比较布局、配色、信息密度、图片比例、文字截断和交互状态，逐项记录差异与修正结果。手机按同一设计系统做单列重排。
- [x] 汇总三阶段的截图、测试结果和 28 个频道计数，记录本地验证版本与入口。验收范围包括项目功能和设计定稿，提交与远端合并另按用户指令开展。

## 实际验收结果

2026 年 12 月 3 日完成三个阶段。前端 208 项测试通过且构建成功，后端全量 741 项通过，最终样本调整后的社区定向回归 15 项通过。独立演示实例完成 28 个频道、社区和运营模拟冒烟。浏览器覆盖 320、390、819、1024 和 1440 像素。

本地 Demo 地址为 http://localhost:8092/community。社区数据库追加 460 条样本，升级前后保留 8 个模拟批次和 27 条已有访问记录。对照图和详细数据见 [验收记录](../../../output/jiaxian-community-editorial-acceptance/验收记录.md)。
