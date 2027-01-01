# Refresh 2.0 · Studio 验证记录

日期：2026-12-31 初版；2027-01-01 增补胜率修复、超级鹰眼与双同步工具 UI 重置

## 基线

- 原始快照：`E:\code\_templates\lizzieyzy\upstream`，固定上游提交
  `741c301495947608b0cebc36e9c123caf0c90901`；原模板未被修改。
- 原始 `LizzieFrame` 仍是全局 `Lizzie.frame` 控制器，Studio 保留其全部 public 字段、监听器与动作方法；
  没有新建第二套业务逻辑窗口。
- 业务逻辑边界：SGF、棋谱规则、`Board` / `Leelaz` / `EngineManager`、菜单动作、快捷键、
  输入分发均未改写。改动为 UI 视图层和入口。

## 构建

| 步骤 | 结果 |
| --- | --- |
| `scripts/build-refresh.ps1`（ECJ 3.38，`-source 8 -target 8`） | 退出码 0 |
| Java 源文件 | 228 个（原 179 + 新增 UI / hawkeye 等 49） |
| 编译 class | 1819 个 |
| `dist/lizzieyzy-refresh.jar` | 34,069,824 字节 / 7332 entries |
| JAR 内新图层 | refresh 10 / workbench 14 / data 44 / command 37 / hawkeye 15 个 class 条目；并含更新后的 readboard_java jar 与 readboard 资源 |
| 启动器 | `dist/LizzieYzy-Refresh.cmd`（临时目录重测启动过 javaw 与首启配置生成） |

运行环境：`build\jre`（原始 JRE 17.0.3 的本地副本，补 `release` 以让 ECJ 定位 `java.base`）。
`scripts/build-refresh.ps1` 默认从该目录取 Java；`vendor/` 含原 fat JAR、FlatLaf 3.8.1、ECJ 3.38。

## 自动化检查（最终树全部实际执行）

| 测试 | 结果 | 覆盖 |
| --- | --- | --- |
| `WorkbenchGeometryTest` | OK，19740 assertions | Studio 矩形求解、WIDE/标准/compact/left-rail 形状、candidates ≥ 4 行、chart ≥ 120 px、tab 命中、不重叠 / 越界 invariant |
| `DataUxSmoke` | OK，189 checks | 候选构造、胜负 / 目差公式、合并实际着、状态、点击、渲染、形势条响应式 / paper |
| `StudioDataIntegrationTest` | OK，45 assertions | Studio 内嵌候选卡 + 滚动、点击 / 右键回调、summary 紧凑高度、暗滚动条 |
| `WinrateChartTest` | OK，83 assertions | 新胜率图绘制、hover / click / wheel 回调、开关、5 种空状态、tiny size |
| `StudioTopBarSmoke` | OK，64 assertions | 新顶栏结构、按钮动作绑定、响应式标签 |
| `VariationTimelineTest` | OK，344 assertions | 时间线布局 / lanes / path、点击 / chip / right-click / wheel、滚动、auto-scroll 记忆、narrow 150px |
| `HawkEyeUiSmoke` | OK，98 assertions | 鹰眼头部 / 胶囊导航 / 表格滚动条 / 空状态 / Jade 图表 palette 翻译与绘制 |
| `SgfRootNormalizationTest` | OK，35 assertions | 空盘白先根规范化 / 清理过期评估与注释 / 保护正常黑先、PL[W]、让子、setup、子树数据 |
| `CommandPaletteSmoke` | OK（desktop） | 菜单遍历、搜索排序、禁用 / 隐藏不执行、Ctrl+K、Enter/Escape、check/radio doClick |
| `RefreshSmoke` | OK（desktop） | 标题资源、FlatLaf ButtonUI、hover 像素变化 |

原始程序没有可复用的测试套件；以上是新 UI 图层测试，旧功能回归见边界。

## 实际运行 / 视觉冒烟

- 基线 / 主题版 / 数据组件预览：`baseline.png`、`after.png`、`data-ux-candidates.png`、
  `data-ux-states.png`、`data-ux-chart.png`、`variation-preview.png`。
- **最终 Studio 宽屏**：`docs/screenshots/studio-wide-clean.png`（1680×1040，
  `workbench-layout=studio`，载入 19 路 275 手分析 SGF，`show-variation-graph=true`）：
  - 新深色 StudioTopBar（品牌 / 对局 / 引擎 chip / 打开棋谱 / 保存 / 分析 / 命令 Ctrl+K / ···）
    位于原生菜单栏与工作区之间；旧白色快捷图标条在 Studio 中被替换。
  - 左侧仅 Sub-board 大预览；中间棋盘；右侧 6 行候选卡、形势条 + Jade Ink 胜率图、
    「分支 | 评论」Details 卡，其中“分支”显示 Jade Ink VariationTimeline。
  - 提子行在 POSITION 卡头；旧 menu / 底部 transport 仍显示。
  - 注：该宽屏图摄于 2027-01-01 增补修复前，画面中的 0.9% / 99.1% 正是被修复的旧“白先空盘”根评估；
    修复后的实际初始值见 `winrate-fixed-engine.png`（黑 38.0% / 白 62.0%）。
- **最终 Studio 紧凑**：`docs/screenshots/studio-compact.png`（1065×700）：
  - 顶栏自动切换 compact 文案（打开 / 保存 / 分析 / Ctrl+K / ···）；
  - 左 rail：小棋盘 / 分支 / 评论；右 rail：候选 / 局面（形势条 + 新图）；
  - candidates 内容约 254–257px（约 6.8 张 38px 卡），chart 约 170px。
- **时间线点击实拍**：1065×700 下左键点击时间线第 3 行后，棋盘 / 标题 / 当前手移动到第 3 手，
  readout 变为“第 3 手 R6 · 0.9% · −13.6 目”，current halo 与青玉路径移动，右侧图表当前手标记同步，
  错误日志为空（详见数据 teammate 的 `live6-crop.png`，已收进 `studio-compact.png`）。
- **命令面板**：真实窗口中 Ctrl+K 打开，索引到 **307 commands**；输入 `theme` 实时过滤到 89 条；
  上下选择 / Esc 关闭可用。截图 `command-palette.png`（该图来自顶栏重做前，菜单/键盘行为未变）。
- **经典回退**：`workbench-layout=classic` 实际启动验证 → 旧白色快捷图标条 + 传统布局恢复、
  StudioTopBar 隐藏（teammate 实拍 `classic-check.png`）。
- **i18n**：7 个 bundle 各新增 80 条键（DataUI / StudioTopBar / commands / variation / CommandPalette
  预留）；所有 80 键在 7 个 bundle 可解析、无新增重复。中文 / 英文实机启动均显示本地化顶栏与卡片标题。

## 本轮修复的宽屏回归

宽屏重验收时发现：`WorkbenchChrome.fillCard` 在 `Graphics2D` 旧 clip 为 `null` 时没有在 finally 里恢复 clip，
导致第一张 Session 卡之后的绘制（棋盘、候选 / 位置 / 详情卡）都被裁在 Session 卡内。已改为
`g.setClip(oldClip)`（`null` 即清除 clip），随后重新构建并重拍宽屏截图验证：棋盘、左下 Sub-board、
候选卡、position、chart、comment 卡全部恢复。该 bug 不涉及业务逻辑。

## 2027-01-01 增补：初始胜率 bug + 超级鹰眼 / 双同步工具 UI

### 初始胜率 99.1%：根因与实测

- 演示 SGF 首手 `;W[pp]`，无 `HA`/`PL`/`AB`/`AW`。`BoardHistoryNode.addOrGoto` 之前会把空盘 root
  改成 `blackToPlay=false`；`Leelaz.maybeAddPlayer(false,false)` 因 `isBlacksTurn=false` 发出
  `kata-analyze W 10`。
- Raw KataGo 实测（TensorRT 冷启动后）：
  - `kata-analyze W` on empty board → `winrate 0.9906 / scoreLead +13.98`（W 视为黑已停一手）；
  - `kata-analyze b` / 无 player 参数 → `winrate ~0.3759 / scoreLead -1.03`；
  - 所以 99.1% 是**真实的新引擎对“白方行棋空盘”的输出**，并非缓存或 UI 反色 bug。
- 修复（只改 `SGFParser.java`）：新增 `normalizeWhiteFirstEmptyRoot` 在主 parse 与 parseValue 收尾，
  仅针对「空盘 / 无 HA / 无 PL / 无 AB AW / 无让子 / 无 setup / root moveNumber=0 / root 为白方行棋」：
  root 设为黑方行棋，清掉 root-local 旧评估（winrate/score/playouts/bestMoves/engineName 等）；
  剥离 root 自动分析注释但保留规则行与用户文字。
- 实测（1065×700，最终 build）：
  - 新引擎：窗口标题 `[38.0 -0.9 124k] 新引擎 1968 搜索/秒`；候选 Q16 / Q4 / D16 38.0%；
    POSITION 黑 38.0% / 白 62.0%，黑方行棋，领先 −0.9 目；Comment 白 62.0% / 领先 0.9。
    截图 `docs/screenshots/winrate-fixed-engine.png`；
  - 无引擎：标题无旧 bracket，POSITION `— / —` + 等待分析，候选“尚未连接引擎 / 启动引擎后…”，
    Comment 仅“引擎规则: 中国规则”。截图 `docs/screenshots/winrate-no-engine.png`。
- 限制：该白先 SGF 的子节点旧分析仍保留（它是 White-first 记录的历史复盘）；root 以上已清除，
  move 1+ 的旧点仍会在 chart 上出现；显式 `PL[W]` / 让子 / setup 根节点保持原语义，仍可合理地
  显示 W 约 99%。

### 超级鹰眼 UI 重置

- 新 `ui.hawkeye` 7 个类 + `MoveListFrame` rebuild：
  - 新 Jade Ink header（总手数 275 / 已分析 274 / 黑吻合 55.5% / 白吻合 59.9% / 平均胜率损失 0.1%
    / 平均目数损失 2.6；对局、结果、文件名）；
  - 胶囊分段导航替换旧 Tab，两张卡片分别承载表格 / 筛选与九个图表 tab；
  - 深色表格、列头、筛选带、滚动条和空状态；原有数据模型、排序、过滤、点击、右键、导出、
    图表绘制逻辑与窗口行为保留；新版默认打开“详细列表”，用户保存的选择仍优先。
- 实机（1180×840）截图：`docs/screenshots/hawkeye-jade-detail.png`（新默认）、
  `hawkeye-jade-simple.png`、`hawkeye-jade-stats.png`、`hawkeye-before-legacy.png`。
- 图表画布 v2：`HawkEyeChart` / `HawkEyeChartGraphics` 用角色感知的颜色翻译包装 legacy 画布
  （胜率吻合、分段吻合、损失统计 / 分布、翻车现场等 9 个 tab + 统计信息 key/loss panel），
  不改变数据 / 阈值 / 坐标 / 点击逻辑。最终实拍：`hawkeye-jade-detail.png`、
  `hawkeye-jade-stats.png`、`hawkeye-jade-simple.png`、`hawkeye-jade-chart-stage.png`、
  `hawkeye-jade-chart-winloss-stat.png`、`hawkeye-jade-chart-bigmistake.png`。
- 限制：颜色翻译保留旧图表字体 / 密度；少量 legacy 深色标注在高亮块上对比度仍偏低；
  4 个 chart tab 有实拍，其余 5 个共用同一 draw 路径由 palette 矩阵 smoke 覆盖；分段导航首次点击已验证，
  其余 tab 实拍使用 config 驱动。

### 两个棋盘同步工具 UI 重置

| 工具 | 实现与位置 | 验证 |
| --- | --- | --- |
| 棋盘同步工具（原生 C#） | 基于 `github.com/yzyray/readboard` 源码重建；四卡片主窗体 + 设置 + 提示弹窗 Jade 化；`tools/readboard_native/dist/readboard.exe` 386,048 B；已部署 `E:\katago\readboard\readboard.exe`，备份在 `tools/readboard_native/backup/` | 四语言（中/英/日/韩）主窗体 + 设置 + tips 截图 `docs/screenshots/readboard-native/`；协议 version 220430 / ready / playponder / quit、按钮真实点击（13×13 切换、交换顺序、清空、自动落子、设置确认）通过；原 configs 恢复 |
| 棋盘同步工具（简易版 Java） | 反编译 `boardsync` 后重写 `ToolFrame`/`SettingsFrame`/`ScreenShotDialog`/`BoardSyncTool` UI，新增 `UiTheme`；`tools/readboard_java_src` 源码，`scripts/build-readboard-java.ps1` 构建；更新 `src/main/resources/assets/readboard_java/readboard-1.6.2-shaded.jar` 17,557,698 B + 内嵌 FlatLaf；已打包进 dist | 从最终 app 调用 `openReadBoardJava` 并截图 `readboard-java-from-app.png`；`readboard-java-before/after/after-active/after-settings.png`；stdin/stdout 协议、字段、配置、自动落子 enable 链与设置值读取通过 |

说明：主 app 的 `ReadBoard` 是以相对路径启动 `readboard\readboard.exe` / `readboard_java\...jar` 的；本轮把
新原生 exe 部署回 `E:\katago\readboard`，并保留项目 `assets/readboard` 副本。此前 showcase 的临时
工作目录未放 `readboard` 文件夹，因此在 showcase 里点击原生同步会按原逻辑找不到 exe；正式从
`E:\katago` / 自带 readboard 的目录运行时才可启动。原生 OCR 真机同步与截图选区拖动本轮未做完整
端到端验证（OCR / 选区逻辑未改；选区 overlay 有自动化抓取失败的历史，原始版本同样失败）。

## 验证边界 / 尚未完成

- **原版主界面之外的大量功能没有逐一真机回归**：引擎加载 / 对弈 / 鹰眼 / 闪电分析 / 批量分析 /
  同步 / 死活题 / 双引擎 / 贡献等在代码路径上未改写；现阶段主要验证编译、Studio layout、候选 /
  时间线 / 命令面板 / 新 chart / SGF 载入与 click。
- **仍沿用旧视觉的原版组件**：底部 transport、Comment 编辑面板、HawkEye（MoveListFrame）、
  AnalysisFrame 独立窗口、部分对话框 / 工具栏图标；它们已在新主布局或菜单里可达。
- **新 chart / 时间线的差异**（按 data-ux 设计取舍）：
  - chart 统一 Black 视角单 Y 轴，不再按 black/white 换线色；未复刻 blunder bars / fork /
    engine-game markers；x 轴自适应。Classic 保留旧图。
  - VariationTimeline 使用配置阈值近似 verdict（非精确 `getBlunderNodeColor`）；
    lane 上限 3，隐藏分支以 +N chip 表示；未复刻 engine-game / PK 特殊颜色与 branch-local
    手数；+N chip 本轮只跳首个隐藏分支根，完整列表保留待后续 popover。
  - 多 lane 与 +N chip 实机点击未用真实分支 SGF 验证，headless 测试 / preview 覆盖；
    富分析 SGF 为纯主线。
- **顶栏「经典工具栏」opt-in 开关**：代码与菜单已实现持久化 + 古典 guard，
  但只验证了默认关闭；该 opt-in 路径未逐一实拍。
- **DataUI.variation 文案** 已由 lead 映射进 `StudioDataAdapter`；`CommandPalette.*` 9 条预留键
 尚未接入 CommandPaletteDialog 的英文 Chrome（功能不受影响）。
- 仍为原版的其它模式（四子 / 双引擎 / 思考 / 浮动棋盘 / 纵向窗口）继续走 classic layout。
- 本轮没有对真实外部引擎进行新的集成测试（SGF 自带历史候选 / 胜率数据；
  ANALYZING / NO_ENGINE / PLAY_MODE 状态由单元 / 绘制测试覆盖，未连续跑整盘引擎对局）。
- 尚未把项目上传 GitHub。
