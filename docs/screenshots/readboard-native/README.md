# readboard native — before/after screenshots

All final screenshots were captured from the built exe
(`2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F`) on 2027-01-01
at 100 % scaling using `tools/readboard_native/tests/ui-harness.ps1` (real exe launched
with Lizzie's socket-mode argv, real loopback TCP connection, dialogs opened by
BM_CLICK on the actual WinForms controls). Settings/tips dialogs are taken from the
temp run dir with enabled state (`type=0`, `syncBoth=1`) unless noted.

| Screenshot | Description |
| --- | --- |
| `baseline-classic.png` | Old installed exe (1,448,448 bytes, classic 459×182 WinForms). Captured before replacing it. |
| `jade-main-installed-cn.png` | New installed exe launched from `E:\katago\readboard\` against the **real installed config** (type 5 / 其他(前台), syncBoth=0). Shows the correct disabled state: 一键同步/选择棋盘 disabled; 框选棋盘/框选1路线 enabled; 自定义 radio disabled; 19×19 active; W×H shows 19 × 19. |
| `jade-main-cn.png` | Final build, 中文, enabled state (type 0 野狐, 双向同步 on). Primary teal 一键同步, enabled 选择棋盘, 自动落子 enabled. |
| `jade-main-en.png` | Final build, English, enabled state. |
| `jade-main-jp.png` | Final build, 日本語, enabled state. |
| `jade-main-kr.png` | Final build, 한국어, enabled state (longest labels fit). |
| `jade-settings-cn.png` | New 参数设置 dialog, 中文. |
| `jade-settings-en.png` | New Settings dialog, English (EnhScreen wraps to row 2 without overlap). |
| `jade-settings-jp.png` | New 設定 dialog, 日本語. |
| `jade-settings-kr.png` | New 설정 dialog, 한국어. |
| `jade-tips-cn.png` | New 提示 dialog, 中文. |
| `jade-tips-en.png` | New Information dialog, English. |
| `jade-tips-jp.png` | New お知らせ dialog, 日本語 (wraps to 2 lines; old 513 px dialog clipped this). |
| `jade-tips-kr.png` | New 정보 dialog, 한국어. |
| `jade-interaction-board-13x13-cn.png` | After BM_CLICK on 13×13 (chip selected, W×H = 13 × 13, config saved 13_13) then 交换顺序 → `pass` and 清空棋盘 → `clear` over TCP. |
| `jade-interaction-autoplay-black-cn.png` | After BM_CLICK on 自动落子 (enables 执黑/执白 + three fields) then 执黑 (chip selected). |

Design / build / verification details:
[`tools/readboard_native/README.md`](../../../tools/readboard_native/README.md) and
[`tools/readboard_native/VERIFICATION.md`](../../../tools/readboard_native/VERIFICATION.md).

Source baseline: `yzyray/readboard` `main` @ `f5b99bcebe1ae4dcadd687dc0716b9cc06d12e0b`.
