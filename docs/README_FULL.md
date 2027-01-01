# LizzieYzy Refresh · Studio

> 保留原始 LizzieYzy 的全部功能与业务逻辑，但把主界面从布局、字体、数据层级到交互入口真正重做。

LizzieYzy Refresh 基于原始 **LizzieYzy 2.5.3（Java 8 + Swing）** 的固定源码快照，不是上一轮的
React 重写版。引擎、棋谱、SGF、规则、分析、复盘、鹰眼、死活题、引擎对局、棋盘同步、双引擎与
分布式训练等逻辑沿用原版；新的 Studio 只是原版 `Lizzie.frame` 之上的视图 / 交互层。

## 当前状态

**Refresh 2.0 · Studio Workbench（结构重构版，可运行）。**

- 上游源码：`yzyray/lizzieyzy` 提交 `741c301495947608b0cebc36e9c123caf0c90901`
- 许可证：GPL-3.0-only（原始 `LICENSE.txt` 原样保留）
- 项目目录：`E:\code\lizzieyzy-refresh`
- 原始说明与原截图：[上游 README](README_UPSTREAM.md) · `README_EN.md` · `README_KO.md`
- 源码快照 346 个文件、179 个 Java 文件全部保留；现在是 228 个 Java 源文件（原 179 + 新增 49）

### Studio 布局与顶栏：不是换皮，是重排

![LizzieYzy Refresh Studio · 新引擎初始胜率已修正为 38.0% / 62.0%](docs/screenshots/winrate-fixed-engine.png)

主窗口 Normal 模式默认进入 **Studio**：

- **棋盘成为绝对主角**：不再被左右 sidebar 挤压；棋盘保持正方形并按可用舞台居中。
- **新 Studio 顶栏**（44 px 深色 Jade 渐变，替代 Studio 内旧的白色快捷图标条）：品牌标示、
  当前对局 / 文件 / 引擎状态 chip、打开棋谱 / 保存 / 分析 / 命令面板（Ctrl+K）/ `···` 更多；
  更多菜单里保留原快捷命令与“经典工具栏 / 经典布局”逃生口。所有动作仍调用原菜单 handler。
- **左侧 rail**：宽屏只保留大号 Sub-board 小棋盘；紧凑窗口为 `小棋盘 / 分支 / 评论` 堆叠；
  提子与对局信息移入顶栏与 POSITION 卡头。
- **右侧分析 rail**：CANDIDATES 候选卡 → POSITION 形势条 + Jade Ink 胜率图 → Details
  「分支 | 评论」标签或 `COMMENT` 卡（无变体时）；窄窗口会自动采用 tabbed 或 left-rail 形状。
- **变体时间线**：Studio 的“分支”卡不再使用旧 VariationTree 绘制，而是 Jade Ink
  `VariationTimelinePanel`：手数 gutter、verdict / comment 环、root→current 青玉路径、
  当前手 halo、inline readout、`+N` 折叠分支；点击节点 / root / hidden chip 走原
  `moveToAnyPosition` 语义，右键 undo、滚轮 undo/redo 也已接入。
- 旧布局通过 **命令 → Studio 工作台** 可一键切回 `classic`；四子模式、双引擎、思考模式、
  浮动棋盘、纵向窗口等非 Normal 场景继续走原版布局。
- 原来的全窗口像素级绝对定位改为 `WorkbenchGeometry` 的矩形求解与 `Studio` 绘制路径；
  原有点击命中字段（棋盘、图表、缩略棋盘）由同一份几何结果同步，旧功能逻辑不重写。
- 顶部**原生菜单栏**仍保留全部原菜单；底部 transport 仍是原版（下一阶段继续视觉统一）。

紧凑窗口实拍：

![Studio compact](docs/screenshots/studio-compact.png)

### 数据展示：Jade Ink 设计系统

![Jade Ink 数据组件](docs/screenshots/data-ux-candidates.png)

- **候选表重做**：不再是 5 列挤在一起的浅灰表格，而是两行候选卡：名次 / 棋子色 / 坐标 /
  `最佳` / `实际` 徽标、与最佳着胜率差、目差 chip、胜率大字、PV 变化、访问量·占比、
  占比条与语义 verdict 侧条；`实际` 与引擎候选按坐标合并，不再重复造行或稀释 share。
- **形势条重做**：黑 / 白双方大数字、瓷白分界条、上一手标记、50% 刻度、与上一手的
  `+pp / +目` 变化与领先 / 标准差；无数据时为 "— / 等待分析" 而不是假 0.0。
- **状态设计**：NO_ENGINE / ANALYZING / NO_DATA / PLAY_MODE / ERROR 都有专门空状态与说明。
- **候选卡自适应**：宽 / 常规 / 紧凑三档宽度，滚动条为 Studio 专用细 Jade 轨道。
- **字体系统**：数据层使用 10 / 11 / 12 / 13 / 15 / 20 / 28 px 字阶、数字对齐、独立单位 run，
  中文字体族优先 `Microsoft YaHei UI` / CJK 回退。
- **胜率图重做**：Studio POSITION 卡底部不再使用原版灰色占位图；换成 Jade Ink 锚定黑胜率轴、
  青玉面积曲线 + 琥珀目差线、网格 / 当前手标记 / 固定顶部读数、未分析点虚线与五种空状态。
  小窗会自动压缩读数与图高，图表点击仍可跳转手数，滚轮仍转发给原 Input。

![Jade Ink 胜率图与状态](docs/screenshots/data-ux-chart.png)

![Jade Ink 变体时间线](docs/screenshots/variation-preview.png)

### 命令面板：所有功能都可搜索

- 新增 `Ctrl+K` **Command Palette**（也可以通过新增的顶部 `命令` 菜单打开）。
- 自动遍历原始 `JMenuBar` 的 300+ 菜单项：支持中英文关键词（鹰眼 / blunder、flash、batch、
  tsumego、readboard、estimate、candidates、comments 等）、路径、快捷键、描述搜索。
- 回车调用的仍是原 `JMenuItem.doClick(0)`，handler、快捷键、check/radio 语义不变；
  禁用 / 暂时隐藏的项可见但不会执行。`Ctrl+K` 外的原快捷键全部保留。

### 动效与主题（保留上一阶段的成果）

- FlatLaf 3.8.1 圆角控件、细滚动条、文字 / 焦点 / 悬停状态。
- `Refresh` 主题的深青墨背景与语义色；原棋盘、棋子、原主题仍可选。
- 主窗口 / 对话框 210 ms 淡入；按钮 / 切换按钮约 160 ms 青玉悬停光与按压反馈；
  tooltip 450 ms 出现、15 s 消失；可用 `-Dlizzie.refresh.reduceMotion=true` 关闭。
- 标题为 **LizzieYzy Refresh**；7 个语言资源的窗口标题已更新，默认主题回退 `Refresh`。

### 2027-01-01 更新：初始胜率修复 + 超级鹰眼 / 双同步工具 UI 重置

**初始胜率 99.1% 的根因与修复**

- 复现发现：演示 SGF 首手是 `;W[pp]` 且无 HA/PL，旧解析逻辑把空棋盘根节点状态翻成“白方行棋”。
  `Leelaz.maybeAddPlayer()` 于是对空盘发送 `kata-analyze W`；KataGo 会按“黑方已停一手”评估，
  给出白方 99.1% / 目差 +14。新引擎本身没有问题。
- 修复仅落在 `SGFParser`：对 **空盘、无让子、无 setup、无 PL/HA 的白先根节点** 恢复为
  “黑方行棋”的标准初始状态，并清掉根节点上属于旧“黑停一手”评估的过期数字与自动分析注释；
  子节点的保存分析、普通黑先 SGF、显式 `PL[W]`、让子 / setup 根节点保持原样。
- 现在空盘 + 新引擎显示 **黑 38.0% / 白 62.0%**（与 raw `kata-analyze b` 约 37.6% 一致）；
  无引擎时显示 `— / 等待分析` 与“尚未连接引擎”，不再出现 99.1%。
  截图见 `docs/screenshots/winrate-fixed-engine.png` / `winrate-no-engine.png`。

**超级鹰眼（MoveListFrame）UI 重置**

- 新增 `ui.hawkeye`：Jade Ink 头部（对局信息 + 总手数 / 已分析 / 黑白吻合率 / 平均损失 chips）、
  胶囊分段导航（统计信息 / 简易列表 / 详细列表 与九个图表 tab）、深色自绘表格 / 表头 / 筛选带、
  Jade 色表头/选中行/卷轴、空状态、`HawkEyeTheme` 字体与图标。
- 九个图表画布与统计信息 panel 也通过 `HawkEyeChart` / `HawkEyeChartGraphics` 完成 Jade 角色翻译
  （数据、阈值、布局、点击命中不变）。
- 截图：`docs/screenshots/hawkeye-jade-detail.png`、`hawkeye-jade-simple.png`、
  `hawkeye-jade-stats.png`、`hawkeye-before-legacy.png`。

**两个棋盘同步工具 UI 重置**

- **棋盘同步工具（原生 C#）**：从 `yzyray/readboard` 上游源码重建，主窗体改为深色 Studio 头部 +
  同步来源 / 棋盘规格 / 同步操作 / 引擎与自动落子四张卡片，设置与帮助对话框同步重绘；
  当前已部署到 `E:\katago\readboard\readboard.exe`，备份在
  `tools/readboard_native/backup/`。截图在 `docs/screenshots/readboard-native/`。
- **棋盘同步工具（简易版 Java）**：反编译 `readboard-1.6.2-shaded.jar` 的 `boardsync` 包后重写
  `ToolFrame` / `SettingsFrame` / `ScreenShotDialog` UI，保留 stdin/stdout 协议、字段、配置项与
  连续同步 / 自动落子逻辑；源码在 `tools/readboard_java_src`，构建脚本
  `scripts/build-readboard-java.ps1`。截图：`docs/screenshots/readboard-java-after.png` 等。

### 保真边界

- **未改** 棋谱规则、变化树、提子 / 劫 / 禁入点、形势判断、GTP / KataGo 分析、SGF 序列化、
  引擎对局、鹰眼、批量分析、复盘、同步、死活题、双引擎、分布式训练等业务逻辑。
- SGF 加载仅新增“空盘白先根规范化”这一项针对初始状态的数据修正（`SGFParser`）；OCR / 同步 / 引擎
  协议、图标数据结构等均未改。两个同步工具只改 UI，对外命令与配置保持兼容。
- 修改的旧文件仍集中在 UI 接入面：`Lizzie.java`、`Config.java`（`workbench-layout`、默认主题、
  空阈值补全）、`Theme.java`、`LizzieFrame.java`（Studio 挂载、数据面板 / 时间线 / 命令面板入口）、
  `Menu.java`（仅 Studio 隐藏旧工具栏的 guard）、`MoveListFrame.java`（超级鹰眼 UI）、
  `SGFParser.java`（空盘白先根规范化）、7 个 `DisplayStrings*.properties`（标题 + 新
  `DataUI.*` / `StudioTopBar.*` 等 80 条 UI 文案）、`pom.xml`、`README.md`。
- 新代码位于独立包：`featurecat.lizzie.ui.refresh`（主题/动效）、`.ui.workbench`（Studio 几何与 chrome）、
  `.ui.data`（Jade Ink 数据组件与 host adapter）、`.ui.command`（命令面板）、`.ui.hawkeye`（超级鹰眼）。
  `tools/readboard_java_src`、`tools/readboard_native` 与 `tools/readboard_upstream` 为两个同步工具的
  重绘源码 / 构建 / 上游留档。详见
  [团队设计与集成记录](docs/team/) 以及 [验证记录](docs/verification.md)。

## 立即运行

```powershell
dist\LizzieYzy-Refresh.cmd
```

或直接用本机 Java 17：

```powershell
E:\code\lizzieyzy-refresh\build\jre\bin\java.exe -Dfile.encoding=UTF-8 -jar E:\code\lizzieyzy-refresh\dist\lizzieyzy-refresh.jar
```

也可以把 SGF 路径附在命令末尾。首次启动没有 `config.txt` 时会走原版首次设置。
可用 `-Dlizzie.refresh.reduceMotion=true` 关闭动效。`workbench-layout` 保存在配置的 `ui` 中，
`studio` 为默认，`classic` 为原版布局（也可从 `命令` 菜单切换）。

## 构建与测试

依赖已放入 `vendor/`，本机无 JDK / Maven 也能重建：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-refresh.ps1
```

构建用 ECJ 3.38 以 Java 8 source/target 编译 `src/main/java`（当前 228 个 Java 文件、1819 个 class），
再把编译结果、资源、FlatLaf 与原始 fat JAR 合并为 `dist/lizzieyzy-refresh.jar`。

已添加的纯逻辑 / 绘制 / 集成 smoke：

| 测试 | 结果 |
| --- | --- |
| `WorkbenchGeometryTest` | 19740 assertions（含 compact 重排、candidates ≥ 4 行、chart ≥ 120px、WIDE 无 Session 卡） |
| `DataUxSmoke` | 189 checks（写出 Jade Ink 预览） |
| `StudioDataIntegrationTest` | 45 assertions（嵌入面板、点击 / 右键、滚动、summary 紧凑布局） |
| `WinrateChartTest` | 83 assertions（新胜率图绘制、hover / click / wheel、空状态） |
| `StudioTopBarSmoke` | 64 assertions（新顶栏结构、动作绑定、响应式标签） |
| `VariationTimelineTest` | 344 assertions（时间线布线、点击 / chip / hover / 虚拟化） |
| `HawkEyeUiSmoke` | 98 assertions（鹰眼头部 / 胶囊导航 / 表格主题 / 空状态 / Jade 图表颜色翻译） |
| `SgfRootNormalizationTest` | 35 assertions（空盘白先根规范化 / 保护 PL[W] 与让子） |
| `CommandPaletteSmoke` | model + UI keyboard / activation checks |
| `RefreshSmoke` | 标题、ButtonUI、hover 像素变化 |

本轮实际运行验证：Studio 宽屏 1680×1040（含全盘 275 手分析数据的 SGF）与紧凑 1065×700 都启动并加载了 19 路 SGF；
候选选择 / 滚轮 / 右键取消、`Ctrl+K` 搜索与 `命令` 菜单入口均已走查到。
完整结果和未完成边界见 [验证记录](docs/verification.md)。

## 目录

```text
lizzieyzy-refresh/
├─ src/main/java/featurecat/lizzie/
│  ├─ gui/                         # 原始 Swing 窗口/面板/输入；仅 UI 接入点改动
│  ├─ ui/refresh/                  # 首阶段主题、按钮 hover、窗口淡入
│  ├─ ui/workbench/                # Studio 几何、chrome、滚动条
│  ├─ ui/data/                     # Jade Ink 候选卡、形势条、adapter
│  └─ ui/command/                  # 命令面板、索引与关键词
├─ docs/team/                      # 布局 / 功能清单 / 数据 UX 设计交接
├─ docs/screenshots/               # 基线、Studio 宽屏、数据组件预览、旧版 after
├─ theme/Refresh/                  # 深青墨主题与原有主题
├─ tools/ scripts/ tests/ vendor/  # 构建、主题生成、冒烟、离线依赖
├─ dist/                           # 可直接运行 JAR + theme + .cmd 启动器
├─ LICENSE.txt                     # GPL-3.0-only
└─ README_UPSTREAM.md              # 原始中文 README
```

## 上游与许可证

本项目是上游的来源披露版本（source-available under GPL-3.0-only）。上游来源、固定提交与本地快照
位置见 [NOTICE.md](NOTICE.md)。FlatLaf 以 Apache-2.0 引入，ECJ 构建工具以 EPL-2.0 引入。
`vendor/lizzie-yzy2.5.3-shaded.jar` 是原始 2.5.3 安装包的本地基线，用于离线编译和打包，不是新功能来源。
