# UI Refresh 设计说明

> 本文记录 Refresh 1.0 的主题 / 动效层。结构重构版 Studio、Jade Ink 数据组件与命令面板见
> `docs/team/layout-plan.md`、`docs/team/data-ux-spec.md`、`docs/team/command-palette.md` 及根 README。

## 目标

以原始 LizzieYzy 的 Java/Swing 界面为唯一基线，提升「看起来」和「操作起来」的品质：

- 视觉层级、色彩、字体、间距、圆角、状态反馈
- 悬停、淡入、焦点反馈等原生 Swing 动效
- 在不改变业务语义的前提下，让旧控件拥有一致的新外观

**不改变**棋盘规则、SGF、引擎协议、配置字段含义、菜单命令、快捷键、棋谱存储和任何分析算法。

## 视觉方向：Jade Glass（青玉）

采用偏冷静的青玉色，让木纹棋盘仍是注意力中心；原来的高饱和纯色用于强调状态，而不是整片底色。

| Token | 值 | 用途 |
| --- | --- | --- |
| `accent` | `#0F766E` | 焦点边框、选中、主按钮、悬停光 |
| `accent-base` | `#0F766E` / `#2BB5A5` | FlatLaf 派生选中与焦点色的基准 |
| `surface` | `#F5F8FA` | 面板底色 |
| `surface-strong` | `#FFFFFF` | 输入框、表格、工具栏、弹出菜单 |
| `ink` | `#1A2A33` | 主文字 |
| `muted` | `#8A9DA8` | 禁用文字 / 次要文字 |
| `line` | `#D6E0E5` | 边界线 |
| `accent-soft` | `#E4F4F1` | 按钮悬停 / 聚焦底 |
| `accent-pressed` | `#CCEAE5` | 按钮按下 / 选中底 |
| `refresh-bg-top` | `#09131F` → `#0E252C` | 主题背景渐变 |
| `winrate-line` | `rgb(45,212,191)` | Refresh 主题的胜率线 |
| `scoremean-line` | `rgb(251,191,36)` | 目差线 |
| `comment-bg` | `rgba(15,23,42,220)` | 棋谱批注底 |

### Shape & density

- 按钮圆角：14 px；输入框 / 组合框：10 px；通用组件：12 px；滚动条滑块：999 px 胶囊。
- 滚动条宽 14 px、无箭头按钮，轨道留 3 px 内边距。
- 表格显示水平分隔线，选中行 8 px 圆角。
- 控件焦点宽度 1 px，强调色边框；沿用 FlatLaf 的键盘焦点与禁用状态支持。
- 保留原始工具栏布局与图标尺寸，不放大 / 不隐藏任何按钮。

### Typography

字体仍由原版 `Config.sysDefaultFontName` / `Config.frameFontSize` 决定（原版默认 12 px），
只是将默认字体被覆盖的范围统一为 FlatLaf 控件。中文、英文、日文、韩文资源都保留原字体回退。
窗口标题在 7 个 `DisplayStrings` 资源里改为 **LizzieYzy Refresh**。

## 主题：`theme/Refresh`

由 `tools/generate_refresh_theme.py` 生成：

- `background.jpg`：1600×1000，深青墨底 + 右上青玉柔光 + 左下暖琥珀角落 + 轻颗粒，避免压缩色带；
- `board.png` / `black.png` / `white.png`：复用原版棋盘、棋子图像，保留原有质感与可读性；
- `theme.txt`：更新胜率 / 目差折线、关键节点、批注底、最佳候选颜色等。

主题切换仍走原版 `Theme` 系统。若配置没有显式主题（空、`default`、`默认`）且
`theme/Refresh/theme.txt` 存在，则自动用 Refresh；用户明确选择的其它主题保持不变。
`Config.createDefaultConfig()` 的新默认主题也是 `Refresh`。

## 交互与动效

### 1. 窗口 / 对话框淡入

- 安装一次性 AWT 窗口监听；只处理 `JFrame` / `JDialog`，不处理轻量弹出层与 Tooltip 窗口。
- 210 ms，`easeOutCubic`（`1 − (1−t)^3`），16 ms 一帧，只修改 `Window.opacity`。
- 系统不支持 translucency 时捕获并跳过，不影响窗口创建。
- 快速连续创建窗口互不共享状态；窗口关闭时停止自己的计时器。
- 关闭方式：JVM 参数 `-Dlizzie.refresh.reduceMotion=true`。

### 2. 按钮悬停光

- `RefreshButtonUI` / `RefreshToggleButtonUI` 分别继承 FlatLaf 的 `FlatButtonUI` / `FlatToggleButtonUI`。
- 鼠标进入：16 ms 定时器将 `glow` 指数逼近 1（系数 0.28，约 160 ms 稳定）；
  离开时反向淡出，不突兀重置。
- 画在 FlatLaf 背景之上、文本 / 图标之下：最多 24/255 alpha 的青玉色圆角覆层，
  圆角读取 `FlatUIUtils.getBorderArc`；工具栏按钮留 3 px 内边距，普通按钮 2 px。
- 禁用按钮、无背景按钮不画光；`contentAreaFilled=false` 的原有自绘按钮保持原样。
- 鼠标按下时临时将 glow 提升到 0.7，提供按压即时回应，但 `MouseListener` 不消费事件，
  所有原有点击 / 快捷键逻辑不变。

### 3. 控件反馈

- FlatLaf 自带 hover / pressed 底色与聚焦环；配色改为青玉系。
- 工具提示初始延迟 450 ms（更快出现），15 s 自动消失（原值 99999 ms 会长期遮挡界面）。
- FlatLaf 的平滑滚动为默认开启；表格 / 列表 / 树保留键盘选择与系统无障碍。
- 没有改动 `Input`、`InputIndependentMainBoard`、菜单动作、快捷键或事件分发逻辑。

## 改动边界

### 改动的原始文件

| 文件 | 修改原因 |
| --- | --- |
| `Lizzie.java` | `setLookAndFeel()` / `resetLookAndFeel()` 交给 `RefreshTheme.install(config)`；保留原调用时序 |
| `Config.java` | 新用户默认主题 `Refresh`；把 Refresh / 空主题视为默认主题以补全空阈值 |
| `theme/Theme.java` | 未显式选择主题时回退到 `theme/Refresh`；显式主题不变 |
| `gui/LizzieFrame.java` | 空引擎时标题前缀从硬编码 `Lizzie ` 改为资源里的 `LizzieYzy Refresh ` |
| `l10n/DisplayStrings*.properties`（7 个） | 只改 `LizzieFrame.title` 一个键 |
| `pom.xml` | 项目身份 + `com.formdev:flatlaf:3.8.1` 依赖 |
| `README.md` | 替换为 Refresh 说明；原始中文说明完整保存为 `README_UPSTREAM.md` |

### 新增

- `src/main/java/featurecat/lizzie/ui/refresh/`：5 个 Java 类（主题、动效、按钮 UI）。
- `theme/Refresh/`：新主题（生成脚本 + 静态资产）。
- `tools/`、`scripts/build-refresh.ps1`、`tests/RefreshSmoke.java`、`vendor/`（构建输入）。
- `dist/`：打包好的可运行 JAR + 主题 + `.cmd` 启动器。
- `docs/`、新 `README.md`、`NOTICE.md`。原 `README.md` 保留为 `README_UPSTREAM.md`。

其余原始 Java 文件与资源逐字节未改。这是有意约束：UI 层的任何预期都应先通过
主题、UI 委托、绘制层干预来实现；不能用「重构」名义改业务逻辑。

## 验证入口

- 编译：`scripts/build-refresh.ps1` → ECJ 0 个错误、1675 个 class。
- 自动化 UI smoke：`tests/RefreshSmoke.java` 验证窗口标题资源、`RefreshButtonUI` 安装、
  hover 前后像素发生变化。
- 视觉冒烟：原版 baseline 与 Refresh 版都实际启动并截图；Refresh 版用 19 路 SGF
  验证棋谱加载、胜率 / 目差、候选、批注、变化栏与右侧胜率表照常出现。
- 详细记录见 [verification.md](verification.md)。

## 后续候选（未开始）

- 参考图再设计棋盘外框与边栏分隔线；为 Graph 加入更细的动画（需逐块评估性能）。
- 控制面板与设置对话框的横向分组、空状态插画。
- 轻量 Toast 通知替代部分模态消息（需保留原始提示语义）。

> 任何后续调整继续遵守「只改 UI / 交互 / 动效，不改业务逻辑」的边界。
