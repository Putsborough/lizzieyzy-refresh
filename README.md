# LizzieYzy Refresh

基于 **LizzieYzy 2.5.3（Java 8 + Swing）** 的界面重构版。保留原始棋谱、引擎、分析、复盘等全部功能与逻辑，重新设计主工作台、数据展示、超级鹰眼和棋盘同步工具的界面。

![LizzieYzy Refresh](docs/screenshots/winrate-fixed-engine.png)

## 主要内容

- **Studio 工作台**：棋盘主舞台 + 右侧分析 rail（候选 / 局面 / 分支与评论）；窄窗口自动重排，可切回经典布局。
- **Jade Ink 数据展示**：候选卡、形势条、胜率图、变化时间线，以及重绘后的超级鹰眼图表与统计面板。
- **超级鹰眼**：新头部、分段导航、深色表格 / 筛选带 / 图表。
- **棋盘同步工具**：原生版与简易 Java 版的界面均已重做，原有 OCR / 同步协议与配置兼容。
- **其他**：新 Studio 顶栏、`Ctrl+K` 命令面板、统一字体与主题、动效；修复空盘白先根导致初始胜率显示 99.1% 的问题。

## 运行

```powershell
dist\LizzieYzy-Refresh.cmd
```

或使用 Java 17：

```powershell
build\jre\bin\java.exe -Dfile.encoding=UTF-8 -jar dist\lizzieyzy-refresh.jar
```

## 构建

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-refresh.ps1
```

构建依赖已放在 `vendor/`；本机使用 `build/jre` 的 Java 17 运行时。

## 文档

- [验证记录](docs/verification.md)
- [UI 刷新说明](docs/ui-refresh.md)
- [团队设计交接](docs/team/)
- [上游 README](README_UPSTREAM.md)

## License

GPL-3.0-only，继承自上游 LizzieYzy；详见 [LICENSE.txt](LICENSE.txt) 与 [NOTICE.md](NOTICE.md)。
