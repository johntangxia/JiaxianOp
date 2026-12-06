# 稼先社区运营分析平台

面向公司内网"稼先社区"（类今日头条的内容社区）的运营分析平台：监控、分析和预测社区的浏览量（PV）和人气，识别头部博主（KOL）并给出运营建议。**这是一个模拟与验证参考项目**。原分析演示使用内置模拟器。独立社区 Demo 自带样本内容，并采集在社区页面发生的实际演示操作。

## 能做什么

- **访问流向**：首页按外部入口与站内最多 3 步展示全部汇总路径。同一入口使用同色，管道宽度对应访问次数，路径在共享节点内分道，交叉处留白。所有可见管道默认播放水流，可统一暂停。使用「定位路径」或点选管道高亮路线，使用「查看节点细节」放大共享节点，再沿同一张图继续下钻或返回外部入口。原分析演示采用合成路径。社区实例按实际访问会话和上海时区聚合，连续 30 分钟无行为后产生新访问。
- **PV 多维分析**：按频道、账号、博主、内容类型切片，日/周/月/年粒度，环比、同比和简单趋势预测（移动平均 + 漂移，带置信区间）。
- **频道驾驶舱**：综合频道（关注、推荐、热点、视频、直播）和领域频道（23 个）用同一套"自己入口的分发"口径（曝光、点击、点击率、UV、停留），领域频道的**自主分发**单列并突出显示，带来源构成（自主入口/综合入口/搜索/分享/其他）、环比、互动率、供给、头部集中度，以及基于同类中位数的自动诊断；点进频道看趋势、构成和 Top 内容。
- **增长闭环**：从发现到行动再到复盘——部门渗透率、热点内容和潜力内容识别、告警中心（频道诊断、DAU 下滑、新成员激活、部门渗透率、KOL 流失预警，可确认/关闭，每天早上 7 点自动重算）、运营任务（基线 → 当前 → 目标、进度、7 天窗口效果趋势，可以从告警、热点内容或部门一键创建）。
- **创作者分析**：创作者数与新增/流失/回流、创作者留存同期群、创作者排行（发帖、PV、互动率、读完率、名下账号新增关注）、成长阶梯（读者 → 互动者 → 创作者 → 活跃创作者 → KOL，到达率和耗时）、产出集中度（头部占比、基尼系数、个人账号 vs 团队账号）。
- **用户分析**：全员的生命周期（新成员/活跃/回流/沉默/流失/未激活，含 30 天前对比和流转矩阵）、价值分层（RFM：核心/活跃/待唤醒/低活跃/沉睡）、各领域的阅读去向（本领域占比、爱看的其他领域）、可筛选的用户列表，以及点进任意一个人的**用户 360**（阶段、近 12 周时间轴、阅读偏好、关注的账号、积分、最近行为）。
- **导出**：用户列表、创作者排行、沉默读者名单都能一键导出 CSV（UTF-8 带 BOM，Excel 直接打开；筛选和排序和页面一致，导出全部不分页；以 = + - @ 开头的文本会被中和，防止 CSV 注入）。
- **读者分析**：DAU/WAU/MAU 与黏性、新成员留存同期群热力表、激活漏斗（首次浏览/互动/发帖/第 2 周仍活跃）、读者分层和**沉默读者名单**（展示姓名，可按部门筛选）。
- **下钻与对比**：从频道一路下钻到账号、博主（作者视角）、单篇内容，每一级都有 KPI、来源趋势和构成、下一级明细；对比页把 2–5 个同类对象（领域频道、账号、博主）并排对照，标出每项指标的最优者。
- **频道竞赛榜**：领域榜（23 个领域频道）和综合榜（5 个综合入口）分开排名，健康分由自主分发、流量、互动、触达用户、内容供给（综合榜是点击率、曝光、点击、触达用户、领域覆盖）在榜内的百分位得分加权得出，周榜/月榜，带名次变化和进步榜。
- **积分排行榜**：员工有"主动行为"和"被动互动"两类积分（发帖、登录、被浏览、被点赞……），月榜/年榜按**当期**积分排名，已结束的周期有归档快照。
- **KOL 管理**：对近 12 个月积分前 1000 名做 RFM 打分和分层（明星 KOL、稳定贡献者、成长潜力新人、流失预警、沉寂用户、观察中），流失预警，运营建议文案库，博主详情（RFM 历史轨迹、活跃时间轴、积分构成）。
- **数据模拟器**：历史批量回填 + 实时事件（Kafka）模拟（事件结构和历史回填同一个模型：每次登录约 2 次浏览、互动约占浏览的 3%，演员按最近登录次数加权、内容按热度和新鲜度挑），带"博主画像"，让每个分层都能在模拟数据里出现。频道体系仿今日头条：5 个综合频道（关注、推荐、热点、视频、直播，只做分发）+ 23 个领域频道（内容只产生在这里）；员工归属某个领域、有"加入社区日期"（新成员陆续加入，加入前没有任何行为），行为带留存分型（常驻/偶尔/淡出）、周末与上班时段规律、浏览热度衰减、同领域偏好和沉默读者（只看不互动）。每次浏览带来源（频道入口 / 搜索 / 分享 / 其他）和入口频道，领域频道的自主入口与综合频道入口可以区分；另有曝光与点击率、停留时长、关注关系、搜索日志、内容标签。
- **系统管理**：积分权重（按生效日期版本化）、建议文案库、数据任务（重算汇总/快照/KOL 结果）。

## 架构

```
浏览器 ──▶ Nginx（托管 Vue 静态资源，/api 反向代理）
                      │
                      ▼
                Spring Boot 后端 ──▶ OpenGauss（明细 + 汇总 + 快照）
                      │   ▲
                      │   └── Kafka（实时模拟事件 → 消费者落库、更新 Redis 计数器）
                      └────▶ Redis（今日实时计数器）
```

| 目录 | 内容 |
|---|---|
| `backend/` | Spring Boot 3（Java 17）：模拟器、积分引擎、Kafka 流水线、分析接口 |
| `frontend/` | Vue 3 + TypeScript + Vite + Element Plus + ECharts |
| `scripts/` | 演示数据脚本、冒烟测试脚本 |
| `docs/superpowers/` | 设计文档（`specs/`）和实施计划（`plans/`） |
| `docker-compose.yml` | 基础设施（OpenGauss、Redis、Kafka）和应用（后端、Nginx）的编排 |

使用 Codex 开发时，先阅读仓库根目录的 [AGENTS.md](AGENTS.md)。它汇总了目录职责、验证命令和模拟数据的操作边界；详细的产品说明和启动步骤仍以本 README 为准。

各看板右上角的「看板说明」介绍当前页面或标签的用途和口径；指标旁的 ⓘ 可查看计算、分析方法和限制。频道详情的互动率以及频道账号表的内容点击率会在数据可用时显示当前筛选条件下的计算示例。

说明的含义、计算和注意事项位于 `frontend/src/guidance/entries/`，阅读方法、分析步骤、价值及相关说明位于 `frontend/src/guidance/details/`，页面与标签映射位于 `frontend/src/guidance/catalog.ts`。修改业务计算、窗口或口径时，应对照相应后端代码和测试同步核对说明；可配置权重和阈值以实际运行配置为准。

## 快速开始：全栈容器

前提：Docker（macOS 上可以用 Colima，先 `colima start`）。

```bash
cp .env.example .env                       # 可选：按需修改口令和端口
docker compose --profile app up -d --build # 构建并拉起全栈（首次构建要几分钟）
scripts/seed-demo.sh                       # 灌入演示数据（历史回填 + 重算，约三四分钟）
scripts/smoke-test.sh                      # 可选：冒烟测试
```

然后打开 http://localhost:8090 。后端也直接暴露在 http://localhost:8081（调管理接口方便）。

停止：`docker compose --profile app down`（加 `-v` 会同时删除数据卷）。

**演示数据是持久化的**：数据库放在 Docker 卷 `opengauss-data` 里，重启电脑、`docker compose stop/down`、重建镜像都不会丢，下次启动直接用，不用重新生成；只有 `down -v` 会删。灌好一次之后可以存个快照，被误清空或做了破坏性实验时几十秒恢复：

```bash
scripts/demo-snapshot.sh save       # 保存当前数据（约 1 分钟，快照约 500MB，存在 .demo-snapshots/，已被 git 忽略）
scripts/demo-snapshot.sh restore    # 用快照覆盖当前数据库（会短暂停止数据库和后端）
scripts/demo-snapshot.sh list       # 列出快照；也可以 save/restore 指定名字
```

## 双端稼先社区 Demo

```bash
docker compose up -d
scripts/create-community-demo-db.sh
docker compose --profile community-demo up -d --build community-web
```

打开 [稼先社区 Demo](http://localhost:8092/community)。手机和 PC 使用同一红白主题，默认进入「推荐」。内容流在 PC 上双列、手机上单列，展示纯文、右侧单图、三图和视频。23 个领域频道各带 20 条新版模拟内容，5 个综合频道按关注、推荐、热榜、直播和视频的规则组织。新 Demo 会话预置一个演示关注账号，读者可以取消关注。直播提供预告、预约和样例回放。图文封面来自 Taylor Vick 与 He Junhui 摄影，视频中的本地 12 秒无声片段用于演示播放，技术说明见各条正文。

[稼先热榜](http://localhost:8092/community/channels/trending) 提供全站、技术讨论和视频三个单列榜单。近期榜单按最近 24 小时的有效参与人数去重排序。Demo 的图文或视频榜不足 20 条时，三个榜单显示同一固定时段的模拟样本。样本参与数单独保存，不计入运营看板。首次升级会追加新版样例，已存在的内容和批次会保留。

运行 `python3 scripts/smoke-community.py --catalog-only` 可以核对 28 个频道的条目数、分页、热榜分区和本地媒体。该检查使用新的虚构演示会话，无需发布验收文章。

「我的 → 运营分析平台」默认向 Demo 浏览者开放。社区 Demo 使用 `jiaxian_community_demo`、Redis 库 2 和独立的 Kafka 配置。应用只绑定本机端口，历史模拟器与管理写入口受限。历史分析演示仍通过 [8090](http://localhost:8090/) 访问。社区分析可用 `scripts/smoke-community.py` 对账。它会创建一篇带有验收标记的样例文章。

### 全模拟运营任务

从「我的 → 运营分析平台 → 运营工具 → 运营设置」进入模拟任务。普通 Demo 浏览者可查看成功批次。运营人员使用本地实例配置的演示运营口令解锁任务操作。

用一个至少 24 字符的随机口令启用任务操作。可将口令保存在本地权限为 `0600` 的文件，并在启动时读取。以下变量只传给社区 Demo 服务。

```bash
umask 077
mkdir -p "$HOME/.config/JiaxianOp"
openssl rand -hex 24 > "$HOME/.config/JiaxianOp/simulation-operator-key"
COMMUNITY_SIMULATION_OPERATOR_KEY="$(cat "$HOME/.config/JiaxianOp/simulation-operator-key")" \
  docker compose --profile community-demo up -d --build community-web
python3 scripts/smoke-simulation.py --operator-key-file "$HOME/.config/JiaxianOp/simulation-operator-key"
```

仅在初次配置时生成口令。后续启动读取同一文件。运行冒烟会在社区 Demo 中留下两组各 1,000 次的合成访问批次。使用「复制参数为新任务」调整单个条件，并在「对比批次」查看结果。看板的「数据范围」可切换成功批次，归档仅隐藏选中批次，保留其数据。首版批次支持总览、访问流向、频道驾驶舱及相关详情、读者分析、创作者分析和积分排行榜。单次任务上限为 3,000 次访问、300 名虚构成员、120 篇内容和 31 天。

正式环境使用 `community-live` profile，设置独立的 `COMMUNITY_DB_URL`、`COMMUNITY_DB_USERNAME`、`COMMUNITY_DB_PASSWORD`，以及 `COMMUNITY_OIDC_ISSUER`、`COMMUNITY_OIDC_CLIENT_ID`、`COMMUNITY_OIDC_CLIENT_SECRET`。回调路径为 `/login/oauth2/code/community`，企业身份按 `issuer|subject` 预置到 `community_member`，角色为 `MEMBER`、`OPERATOR` 或 `ADMIN`。部署使用 HTTPS，入口代理应保留实际域名与协议供 OAuth 回调使用。可在 `COMMUNITY_SOURCE_HOSTS` 中用逗号分隔配置 `主机名=入口键`，如 `welink.huaweicloud.com=welink`。企业入口未配置时归入其他网站，未能识别且带分享标记的来访归入待确认。

## 开发模式

本机开发需要 Java 17、Maven、Node.js（CI 使用 20）和 Docker。macOS 使用 Homebrew 安装 `openjdk@17` 后，可以在当前终端选择项目使用的 Java 版本：

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
java -version && mvn -version
```

每个新终端都要重新设置这两个环境变量，或使用本机的 Java 版本管理工具选择 Java 17。

只拉起基础设施，后端和前端在本机跑：

```bash
docker compose up -d                                                       # OpenGauss + Redis + Kafka
cd backend && mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8093
cd frontend && npm install && VITE_API_TARGET=http://localhost:8093 npm run dev   # http://localhost:5173
```

> 如果本机 8080 没被占用，后端可以不加 `--server.port`，前端也不用设置 `VITE_API_TARGET`。

## 测试

```bash
docker compose up -d           # 后端的集成测试连真实的 OpenGauss、Redis 和 Kafka
scripts/test-backend.sh        # 后端：单元测试 + 集成测试（约 15 分钟；先自动建好独立的测试库）
scripts/test-backend.sh -Dtest=PeopleEndToEndIT   # 额外参数原样传给 mvn
cd backend && mvn test '-Dtest=!*IT'               # 只跑单元测试：不需要任何基础设施，约半分钟（430 个）
cd frontend && npm test        # 前端：纯逻辑和图表配置的单元测试
cd frontend && npm run build   # 前端：类型检查 + 生产构建
```

后端测试**不碰演示数据，也不用停后端容器**：测试连独立的数据库 `jiaxian_test`、Kafka 主题 `community-events-test`、消费组 `jiaxian-analytics-realtime-test` 和 Redis 库 1（配置在 `backend/src/test/resources/application.properties`，`TestIsolationIT` 守着这一点）。第一次跑之前要建库，`scripts/test-backend.sh` 会自动执行 `scripts/create-test-db.sh`（幂等）；直接用 `mvn test` 的话要先手动跑一次这个脚本。

## 配置

通过环境变量（Docker 下写在 `.env` 里，见 `.env.example`）：

| 变量 | 默认 | 说明 |
|---|---|---|
| `GS_USERNAME` / `GS_PASSWORD` | `jiaxian_app` / `Jiaxian@2026` | 数据库业务账号。**默认口令只适合演示，部署前请修改**（OpenGauss 要求同时包含大小写字母、数字和特殊字符） |
| `WEB_PORT` | `8090` | 前端（Nginx）暴露在宿主机的端口 |
| `API_PORT` | `8081` | 后端暴露在宿主机的端口 |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=75` | 后端 JVM 参数 |
| `TZ` | `Asia/Shanghai` | 后端容器时区（后端用系统时区取"今天"） |

后端自身的配置在 `backend/src/main/resources/application.yml`，数据库、Redis、Kafka 地址都可以用环境变量覆盖（`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_HOST`、`REDIS_PORT`、`KAFKA_BOOTSTRAP_SERVERS`）；KOL 分析的参数在 `analytics.kol.*`（名单人数、统计窗口、流失预警阈值等）。

## 演示流程

1. 打开 http://localhost:8090/admin/simulator，点"清空并回填"（或运行 `scripts/seed-demo.sh`），再点"一键重算全部"。
2. **总览看板**：切换日/周/月/年，用频道/账号/博主/内容类型筛选；趋势图的虚线和浅色带是预测和置信区间。
   **增长闭环**：先点"重算告警"，再从一条告警"创建任务"，填目标值和负责人，到"运营任务"里点开看效果趋势；热点内容和部门渗透页也能一键建任务。
   **读者分析**：四个标签页看活跃趋势、留存热力表、新成员激活漏斗，以及只看不互动的沉默读者名单。
   **创作者分析**：四个标签页看创作者趋势和留存、排行（点姓名进博主页）、成长阶梯、产出集中度。
   **用户分析**：看生命周期卡片和流转矩阵（点卡片看该阶段的人）、价值分层、兴趣与跨领域，在用户列表里点一个人进入用户 360。
   **下钻与对比**：在频道详情里点一个账号 → 点作者 → 点内容，面包屑可以退回；侧边栏"对比分析"选 2–5 个同类对象并排看。
   **频道竞赛榜**：切换周榜/月榜和周期，看领域榜和综合榜的前三名、各维度得分条、名次升降和进步榜。
   **频道驾驶舱**：看综合频道入口分发和领域频道自主入口分发的对比、各频道的来源构成和诊断标签（鼠标悬停看原因），点一行进入频道详情。
3. **积分排行榜**：切换月榜/年榜和周期，看主动/被动积分构成。
4. **KOL 管理**：点击分层卡片筛选；点进一位"流失预警"的博主，看 RFM 历史、标签变化和活跃时间轴的断崖。
5. **系统管理**：修改积分权重（只影响之后新产生的事件）、维护建议文案库、启动实时模拟并观察已发送事件数。

## 常见问题

- **构建时报 `BuildKit is enabled but the buildx component is missing`**：说明本机的 Docker 没有装 buildx。Dockerfile 不依赖 BuildKit 专属特性，用经典构建器即可：`DOCKER_BUILDKIT=0 COMPOSE_BAKE=false docker compose --profile app up -d --build`（或者安装 buildx）。
- **`colima is not running` / 连不上 Docker**：`colima start`，然后等 OpenGauss 和 Kafka 就绪（`docker compose ps` 都是 `healthy`）。
- **端口被占用**：在 `.env` 里改 `WEB_PORT`、`API_PORT`；本机 `8080` 常被别的进程占用，所以默认用了 `8090`/`8081`。
- **OpenGauss 首次启动慢**：初始化要几十秒，`backend` 会等它健康后才启动，耐心等 `docker compose --profile app ps`。
- **历史回填要十几秒到一分钟**：整个回填在一个事务里，期间页面按钮显示"回填中…"，数据库里也看不到新数据，完成后才一次性可见。
- **Vite 开发服务器第一次打开某个页面时控制台有一条 404**：开发模式下依赖重新优化造成的，刷新即可，生产构建没有。
- **升级旧库后频道列表里还有"已停用"的频道**：旧种子里的移动无线、固定网络、IT计算被旧内容引用时只会被停用，不会删除；下一次"清空并回填"会一并清掉。总览的频道筛选只列领域频道，不受影响。
- **KOL 页面全是"沉寂"**：模拟数据是历史的，以"今天"为统计日所有人都不活跃了。用控制台的"一键重算全部"（或重算 KOL 时不填统计日），它会取最近一次登录/发帖的日期作为统计日。

## 持续集成

`.github/workflows/ci.yml`：每次推送到 `main` 和每个 Pull Request 都会跑三个任务——前端（测试 + 类型检查 + 构建）、后端单元测试（半分钟）、后端集成测试（用 `docker compose up --wait` 拉起 OpenGauss、Redis、Kafka，再执行 `scripts/test-backend.sh`，约 15–20 分钟；失败时把 surefire 报告作为构件保留 7 天）。集成测试只在单元测试通过后才跑。

## 已知限制

- 原分析演示实例的 `/api/admin/**` 沿用无鉴权内网演示配置。社区实例通过服务端角色保护运营及管理接口，并关闭模拟器。
- 单实例部署，不含高可用、HTTPS、日志收集和监控告警。
- 默认口令仅用于演示。
- **模拟数据的量级**：演示库（1000 员工、100 账号、1500 篇内容、18 个月）约 26 万次浏览、80 万条曝光、70 万条积分流水。浏览由登录产生，`viewsPerActiveDay`（每个登录日平均浏览次数，默认 2.0，回填接口可选参数）是数据量的旋钮，调到 1.0 约减半；实时模拟器（Kafka）按同样的比例发事件（每次登录约 2 次浏览），但发多快由它自己的"批次间隔 × 每批事件数"决定，不随它变化。
- **KOL 名单人数**：`application.yml` 里是 1000（企业规模的设计值）；演示用的 `docker-compose.yml` 通过 `ANALYTICS_KOL_TOP_N`（默认 600）覆盖，让 1000 员工的演示数据里六个分层都出现。明星 KOL 占比由五分位打分决定，名单越大占比越高。
- **内存**：后端容器的 JVM 默认用 50% 内存（`JAVA_OPTS`），在 4GB 的 Docker 虚拟机里 75% 会把数据库挤垮；`docker compose --build` 编译时内存也很紧，偶尔会让数据库容器自动重启，等它健康后再灌数据。

## 设计文档与实施计划

按建设顺序：

| 阶段 | 设计 | 计划 |
|---|---|---|
| 总体设计 | [community-analytics-design](docs/superpowers/specs/2026-09-23-community-analytics-design.md) | — |
| 基础设施与数据模型、历史回填模拟器 | 同上 | [infra-and-data-model](docs/superpowers/plans/2026-09-23-infra-and-data-model.md) |
| 积分引擎与 Kafka 实时流水线 | [points-engine-kafka-pipeline](docs/superpowers/specs/2026-09-23-points-engine-kafka-pipeline-design.md) | [kafka-realtime-pipeline](docs/superpowers/plans/2026-10-04-kafka-realtime-pipeline.md) |
| PV 多维聚合与预测 | [pv-analytics](docs/superpowers/specs/2026-10-04-pv-analytics-design.md) | [pv-analytics](docs/superpowers/plans/2026-10-04-pv-analytics.md) |
| 积分排行榜 | [leaderboard](docs/superpowers/specs/2026-10-04-leaderboard-design.md) | [leaderboard](docs/superpowers/plans/2026-10-04-leaderboard.md) |
| KOL 分层与流失预警 | [kol-segmentation](docs/superpowers/specs/2026-10-04-kol-segmentation-design.md) | [kol-segmentation](docs/superpowers/plans/2026-10-04-kol-segmentation.md) |
| 博主详情页接口 | [blogger-profile](docs/superpowers/specs/2026-10-04-blogger-profile-design.md) | [blogger-profile](docs/superpowers/plans/2026-10-04-blogger-profile.md) |
| 前端：总览与排行榜 | [frontend-dashboard](docs/superpowers/specs/2026-10-04-frontend-dashboard-design.md) | [frontend-dashboard](docs/superpowers/plans/2026-10-04-frontend-dashboard.md) |
| 前端：KOL 与系统管理 | [kol-and-admin-ui](docs/superpowers/specs/2026-10-05-kol-and-admin-ui-design.md) | [kol-and-admin-ui](docs/superpowers/plans/2026-10-05-kol-and-admin-ui.md) |
| 部署与整合 | [deployment](docs/superpowers/specs/2026-10-05-deployment-design.md) | [deployment](docs/superpowers/plans/2026-10-05-deployment.md) |
| 数据基础：频道体系与模拟真实度 | [data-foundation](docs/superpowers/specs/2026-10-05-data-foundation-design.md) | [data-foundation](docs/superpowers/plans/2026-10-05-data-foundation.md) |
| 行为数据扩充：来源、曝光、关注、搜索、标签 | [behavior-data](docs/superpowers/specs/2026-10-05-behavior-data-design.md) | [behavior-data](docs/superpowers/plans/2026-10-05-behavior-data.md) |
| 频道运营驾驶舱 | [channel-cockpit](docs/superpowers/specs/2026-10-05-channel-cockpit-design.md) | [channel-cockpit](docs/superpowers/plans/2026-10-05-channel-cockpit.md) |
| 频道竞赛榜 | [channel-contest](docs/superpowers/specs/2026-10-05-channel-contest-design.md) | [channel-contest](docs/superpowers/plans/2026-10-05-channel-contest.md) |
| 下钻与对比 | [drilldown-compare](docs/superpowers/specs/2026-10-05-drilldown-compare-design.md) | [drilldown-compare](docs/superpowers/plans/2026-10-05-drilldown-compare.md) |
| 读者侧分析 | [reader-analytics](docs/superpowers/specs/2026-10-05-reader-analytics-design.md) | [reader-analytics](docs/superpowers/plans/2026-10-05-reader-analytics.md) |
| 增长闭环 | [growth-loop](docs/superpowers/specs/2026-10-05-growth-loop-design.md) | [growth-loop](docs/superpowers/plans/2026-10-05-growth-loop.md) |
| 创作者与用户分析 | [creator-user-analytics](docs/superpowers/specs/2026-10-05-creator-user-analytics-design.md) | [creator-user-analytics](docs/superpowers/plans/2026-10-05-creator-user-analytics.md) |
| 模拟数据校准 | [simulation-calibration](docs/superpowers/specs/2026-10-06-simulation-calibration-design.md) | [simulation-calibration](docs/superpowers/plans/2026-10-06-simulation-calibration.md) |

### 管理者看板

访问 `/management` 查看综合决策看板，包括经营指标、领域 PV 增减贡献、部门与频道晾晒、原因线索、专家交流和任务复盘。支持自然周、月、季度，默认最近一个数据完整的自然周期。使用“目标管理”配置频道负责部门及周期目标，未配置时展示明确提示。部门范围按当前责任映射下的领域内容统计，KOL 使用独立标明日期的全站快照。

近 90 天活跃创作者沿用至少 3 篇的门槛。任务基线与当前值沿用近 30 天口径，效果趋势采用 7 天窗口。任务保存为已完成后可记录复盘，修改任务会要求重新确认复盘并保留此前记录。新增配置和复盘表在应用启动时增量创建，无需清空演示数据。
