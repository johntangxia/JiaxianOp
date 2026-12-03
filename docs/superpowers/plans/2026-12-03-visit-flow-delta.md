# 访问流向汇流地图实施计划

> **For agentic workers:** 使用 superpowers:executing-plans 按任务执行。本计划采用复选框记录进度。

**Goal:** 将 `/visit-flow` 更新为方案二的汇流地图，呈现全站热门流向，并跟随一条真实存在于样例数据中的访问路径逐层下钻。

**Architecture:** 复用现有 `Visit[]` 合成访问，先按完整前缀排名，再构建带路径身份的节点和流带。Vue 页面维护当前范围和选择，SVG 负责平滑汇流、分流与局部水流动效。

**Tech Stack:** Vue 3、TypeScript、SVG、CSS、Vitest。

**Spec:** [汇流地图设计](../specs/2026-12-03-visit-flow-delta-design.md) · [方案二效果图](../specs/assets/visit-flow-delta-ux.jpg)。

## 全局约束

- 入口仍为 `/visit-flow`。沿用现有入口数据、1,000 次合成访问和模拟标签。
- 首层按外部入口及站内最多 3 步汇总，默认 TOP 5。降序按次数，平手按路径 ID 序列的字典序。
- 节点键由「绝对步号 + 行为 ID」组成。流带保留完整路径键。相同节点的合并只影响画法和节点汇总。
- 线性带宽比例在同一画面内统一。点选主线或分支时保留宽度、位置和名次。重新下钻可按新范围缩放。
- 管内亮纹播放一次约 2 秒并可停止，遵循系统减少动态效果偏好。默认静止。
- 只使用现有前端数据源。本轮开发复用已运行的后端，验收时保留数据库与演示数据卷。

## 文件划分

| 文件 | 职责 |
|---|---|
| `frontend/src/visitFlow/flow.ts` | 沿用现有访问样例、行为字典与类型 |
| `frontend/src/visitFlow/deltaModel.ts` | 路径排名、长尾汇总、按路径键生成节点与流带 |
| `frontend/src/visitFlow/deltaLayout.ts` | 分配各段起终点、节点位置及等比例带宽 |
| `frontend/src/visitFlow/deltaNavigation.ts` | 路径选择、进入子范围及恢复父范围 |
| `frontend/src/views/visit-flow/VisitFlowDelta.vue` | SVG 图、路径追踪及动效 |
| `frontend/src/views/VisitFlowView.vue` | 页面结构、TOP 5 列表、其他路径、面包屑、说明 |
| `frontend/src/guidance/entries/other.ts`、`frontend/src/guidance/details/other.ts`、`README.md` | 说明统计范围、动效和使用方法 |

## 审查重点

1. 分流后重新汇合时，点选路线只点亮它实际经过的段，避免串到同节点的另一条路线。任务 1、2。
2. 提前结束和从不同入口在不同步到达同名节点时，图应保留原步号，终点后无流带。任务 1、2。
3. 折叠条数、访问次数、占比与 TOP 5 对得上。选中长尾路径后，排名和覆盖率仍可核对。任务 1、3。
4. 连续下钻及返回恢复原选中路径，动作连续触发时播放状态不残留。任务 3、4。
5. 窄屏、键盘和减少动态效果模式下仍可完整选择、展开和回到入口。任务 4。

---

## 任务 1 · 锁定排名和统计口径

**新增文件** `frontend/src/visitFlow/deltaModel.ts`、`frontend/src/visitFlow/deltaModel.test.ts`。

**接口** `rankFlowPaths(visits: readonly Visit[], prefix: readonly string[], steps?: number): FlowRanking`，默认 `steps=3`。输出 `{ total, top, other, topCount, otherCount }`，其中路径记录为 `{ key: string, path: readonly string[], count: number }`。`buildFlowGraph(ranking: FlowRanking, prefix: readonly string[], extraKey?: string): FlowGraph`。节点记录绝对步号、行为 ID 和访问次数。流带记录路径键、起终节点键和访问次数。

- [x] 先写测试锁定全站样例。访问总数 1,000，TOP 5 次数分别是 117、74、61、40、33，合计 325。其他路径 85 条、合计 675。
- [x] 加入同名不同步、相同前缀重复合计、同次数稳定排序、零计数、空范围和提前结束用例。第 2 步结束的 40 次访问没有第 3 步流带。
- [x] 加入交汇用例。同列「内容详情」合计 325 次，「继续浏览」285 次，「综合频道」252 次。同时验证仅凭路径键能找出从 W3 网站到综合频道的 74 次路径。
- [x] 用现有 `demoVisits` 实现排名与图模型，长尾路径可由 `extraKey` 加入图模型。加画后 TOP 5 仍为 325 次，节点合计与绘图范围同步。
- [x] 运行 `cd frontend && npm test -- src/visitFlow`。新增与现有用例全部通过后提交该任务。

## 任务 2 · 制作汇流图与水流展示

**新增文件** `frontend/src/visitFlow/deltaLayout.ts`、`frontend/src/visitFlow/deltaLayout.test.ts`、`frontend/src/views/visit-flow/VisitFlowDelta.vue`。

**接口** `layoutFlowGraph(graph: FlowGraph, bounds: { width: number, height: number }): FlowLayout`，返回节点矩形及每条流带的填充轮廓和中心曲线。图组件接收 `graph`、`mainKey`、`selectedKey`，发出 `select(key)`。播放和停止由图组件的控件处理。

- [x] 测试同一画面的 117 和 74 次流带宽度之比为 117∶74、节点内不同路径流带独立占位、提前结束不外溢、空图输出为空。
- [x] 按绝对步号布局，节点次序以访问量、稳定路径顺序决定。进入和离开合流节点时按路径键分配槽位，流带从各自槽位连续通向下一节点。中线与带形复用同一组曲线端点。
- [x] 按效果图完成浅青色流带、深青色主管道、合流节点和步骤标题。节点标签和数量保持可读，点击流带发出对应路径键。无数据时显示空态。
- [x] 沿选中流带中线播放移动亮纹，按段依次接续约 2 秒。停止播放、改变范围、组件卸载时清理状态。系统偏好减少动态效果时显示静态选中轮廓。
- [x] 运行 `cd frontend && npm test -- src/visitFlow` 和 `npm run build`。在本地核对流带宽度与节点标签后提交该任务。

## 任务 3 · 接入路径列表、长尾和下钻返回

**新增或修改** `frontend/src/visitFlow/deltaNavigation.ts`、`frontend/src/visitFlow/deltaNavigation.test.ts`、`frontend/src/views/VisitFlowView.vue`。

**接口** `enterFlowScope(state: FlowNavigation, path: FlowPath): FlowNavigation`、`backFlowScope(state: FlowNavigation): FlowNavigation`。`FlowNavigation` 保存当前完整前缀、选中路径键、长尾展开状态和父级历史。「回到外部入口」使用同一个初始全站状态。

- [x] 测试从第一名的 117 次路径下钻，范围分母为 117。再下钻后逐级返回，原选中项与长尾展开状态恢复。选择结束路径保持当前范围。
- [x] 在现有路由挂载汇流图。同步流带和路径列表的选中状态，展示完整路径、次数和占比。让图例标注节点计数仅覆盖当前图中的流带。
- [x] 接入长尾展开。显示 85 条及 675 次，保留完整排序。选择一条长尾路径时把它临时加画，清楚标出它来自「其他路径」。此时 TOP 5 依然覆盖 32.5%。
- [x] 接入面包屑、下钻、返回上一级和回到外部入口。下钻每次展示后续最多 3 步，终点禁用下钻。返回操作和路径选择保留键盘焦点。
- [x] 运行 `cd frontend && npm test -- src/visitFlow` 和 `npm run build`。确认旧演示入口能正常加载后提交该任务。

## 任务 4 · 说明、视觉验收和交付

**修改** `frontend/src/guidance/entries/other.ts`、`frontend/src/guidance/details/other.ts`、`README.md`。验收时用项目现有浏览器验证方式保存整页图和下钻图。

- [x] 更新看板说明的计算、分析和价值，说明路径与节点的分母、TOP 5 覆盖率、结束访问以及当前模拟数据边界。
- [x] 运行 `cd frontend && npm test && npm run build`。确认全量前端测试及构建成功。
- [x] 从仓库根目录使用现有 Compose 栈更新 web。`docker compose --profile app up -d --no-deps --build web`。访问 `http://localhost:8090/api/health` 确认健康，再打开 `/visit-flow`。
- [x] 按效果图对比横向分列、青色带宽、终点、长尾行及选中路径区。保存桌面整页图和至少一张真实操作后的下钻图。
- [x] 验证点选 W3 路径显示 74 次且高亮连续，播放和停止有效，选中其他路径可追踪、下钻后可逐级返回外部入口。检查 1440 和 1024 桌面布局及 390 窄屏。窄屏图内部可以横向滚动，页面上的所有返回按钮始终可达。
- [x] 验证键盘选择、系统减少动态效果、空数据和提前终止。记录实际结果与效果图差异，提交说明和验收记录。

执行顺序为统计模型 → 汇流图与动效 → 路径交互 → 现场验收。模型、图和导航在同一会话依次实施，便于维持口径一致。

验收结果见 [实际页面与操作核对](../../../output/visit-flow-delta/acceptance.md)。
