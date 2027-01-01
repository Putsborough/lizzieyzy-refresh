# Verification log — readboard native Jade / Studio UI reset

Date: 2027-01-01 (Asia/Shanghai). Host: DESKTOP-CIVL69K, Windows 11 build 26300,
2560×1440 @ 100 % scaling. All launches were done against the real exe with the exact
argument vector used by `ReadBoard.java` (socket mode): `yzy " " " " " " 1 <lang> <port>`,
with a loopback `TcpListener` standing in for Lizzie.

## 1. Source baseline confirmation

| Check | Result |
| --- | --- |
| Installed exe | `E:\katago\readboard\readboard.exe`, 1,448,448 bytes, SHA-256 `4147054D35A3B6C11F12AFE8F8FD887787F42FDD6FF47F8815860AD7F4FB8919`, PE machine 0x14C (x86), PE timestamp `1651281464` = 2022-04-30 01:17:44 UTC |
| Installed `language_{cn,en,jp,kr}.txt` vs upstream `main` | **byte-identical** — SHA-256 `8930B06E…`, `1C64B7D8…`, `95A7D002…`, `8011A8ED…` |
| Upstream snapshot | `yzyray/readboard` `main` @ `f5b99bcebe1ae4dcadd687dc0716b9cc06d12e0b` (2022-05-27, "update translation"), downloaded via the GitHub archive zip |
| Old exe protocol version | baseline run printed `version: 220430`; `Program.version` unchanged |
| Old exe baseline screenshot | `docs/screenshots/readboard-native/baseline-classic.png` (465×211) |

## 2. Form1.cs diff audit (native vs pristine upstream)

`Compare-Object` on line arrays: 3,971 → 3,972 lines, **19 differing lines = 10 removed + 9 added, all UI only**:

```
+ ApplyJadeLanguage();                                            (called once, after this.Text = getLangStr("MainForm_title"))
~ this.Location = new Point(Math.Max(0, Math.Min(Math.Max(0, posX), w - this.Width)),
                            Math.Max(0, Math.Min(Math.Max(0, posY), h - this.Height)));
  (was: Math.Min(Math.Max(0, posX), w - 476), Math.Min(Math.Max(0, posY), h - 217))
~ 3× this.txtBoardHeight.BackColor / 3× this.txtBoardWidth.BackColor
  3× txtBoardWidth.BackColor / 1× txtBoardHeight.BackColor
  System.Drawing.SystemColors.Menu  ->  JadePalette.Field
```

No other line of `Form1.cs` was touched. `Program.cs`, `Form2.cs`, `Form5.cs`,
`Form7.cs` are byte-identical to upstream. `Form4.cs` only gained `ApplyJadeLanguage();`
before the constructor's closing brace. Designer files and `JadeUI.cs` /
`*Form.Jade.cs` are the new UI.

## 3. Build

Command used:

```
powershell -NoProfile -ExecutionPolicy Bypass -File tools\readboard_native\build.ps1
```

Output:

```
Built E:\code\lizzieyzy-refresh\tools\readboard_native\dist\readboard.exe
  size:   386,048 bytes
  sha256: 2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F
  langs:  language_cn.txt, language_en.txt, language_jp.txt, language_kr.txt
```

Compiler: vendored Roslyn `5.13.0-1.26580.3` (`tools/roslyn/csc.dll` via `dotnet`),
`/target:winexe /platform:x86 /optimize+ /deterministic+ /nostdlib+`, .NET Framework 4.0
x86 reference assemblies from `C:\Windows\Microsoft.NET\Framework\v4.0.30319`. Zero
compiler warnings at `/warn:4`. Two consecutive rebuilds of this source produced the
same SHA-256 (`2085BD64…`), so the final build is reproducible on this host.
(An earlier build without `/deterministic+` was 385,536 bytes / SHA-256 `E028341A…`; it
was replaced by the deterministic rebuild, and all screenshots/logs below are from the
final `2085BD64…` exe.)

Final payload hashes:

| File | Bytes | SHA-256 |
| --- | ---: | --- |
| `readboard.exe` | 386,048 | `2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F` |
| `language_cn.txt` | 3,846 | `BAD28BF2417FC5F67AAC74806FBF8B4ECCBFEBC779A7C8477AF049E8995CEB3D` |
| `language_en.txt` | 3,570 | `61B49FDA79CE6243D721FB0C70F072AC90D782C9413893483424068B71105D90` |
| `language_jp.txt` | 4,487 | `2B44FA8FDDC134E607CDC4092A61C9E2167DCF7770092D87C7619F0FAFAA0D23` |
| `language_kr.txt` | 4,335 | `94E587C0AF786388C5B2191C42F1BD79AE054C1B62F8036E710214475E5A5968` |

(Full hashes are recorded by `Get-FileHash` and compared across `dist`, asset copy and
installed copy: all equal.)

Embedded Win32 manifest check on built exe: contains `requireAdministrator` and
`dpiAware`; no `lw.dll` dependency (the runtime `readboard.exe.manifest` in the install
folder was left untouched and both versions launch with it present).

## 4. Deployment

```
powershell -NoProfile -ExecutionPolicy Bypass -File tools\readboard_native\install.ps1
```

The first install (14:44:59) replaced the pre-refresh exe and preserved it in
`backup/installed-20270101-144459/`:

```
Backup:  E:\code\lizzieyzy-refresh\tools\readboard_native\backup\installed-20270101-144459
Target:  E:\katago\readboard
Old exe: 4147054D35A3B6C11F12AFE8F8FD887787F42FDD6FF47F8815860AD7F4FB8919   (1,448,448 bytes)
New exe: E028341A68A0A7CB63D6688422A90C7C8EA25D368783EC2F89EF40C7B9BFDCF1   (intermediate non-deterministic build)
```

After adding `/deterministic+`, the same script was run again at 14:49:44 to deploy the
final build:

```
Backup:  E:\code\lizzieyzy-refresh\tools\readboard_native\backup\installed-20270101-144944
Target:  E:\katago\readboard
Old exe: E028341A68A0A7CB63D6688422A90C7C8EA25D368783EC2F89EF40C7B9BFDCF1   (385,536 bytes)
New exe: 2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F   (386,048 bytes)
Deployed readboard.exe + language_*.txt; configs and support files untouched.
```

The first backup (144459) is the true pre-refresh rollback: original `readboard.exe`,
`readboard.exe.manifest`, `config_readboard*.txt`, and the four original language files.
The second backup (144944) holds the intermediate build and the (restored) original
configs/languages. After each verification run the two config files were restored
byte-for-byte from the original backup (the test launches rewrote them on graceful quit):

```
config_readboard.txt         96_33_96_33_1_1_1_0_0_0_DESKTOP-CIVL69K_5
config_readboard_others.txt  220430_19_19_-1_-1_200_0_50_0_0_0_1
```

## 5. Final harness runs (final exe, hash 2085BD64…, 386,048 bytes)

Harness: `tests/ui-harness.ps1`, run elevated (needed for UIPI so BM_CLICK can reach
the `requireAdministrator` readboard windows); it owns the loopback TCP listener.
Screenshots/logs written under `E:\code\_run\final2-shots\`; screenshots copied into
`docs/screenshots/readboard-native/` and the raw transcripts copied into
`tools/readboard_native/tests/logs/`.

### 5.1 Installed exe, real installed config (type 5 / "其他(前台)")

```
[harness] started pid=17488
[protocol] initial: ready | playponder on
[harness] main window title=[棋盘同步工具] size=766x641
[shot] E:\code\_run\final2-shots\installed-main.png (766x641 at 0,0)
[protocol] version reply: version: 220430
[harness] after quit: process exited
```

The shot (`jade-main-installed-cn.png`) shows the disabled state matching the installed
config: 一健同步 and 选择棋盘 disabled, 框选棋盘/框选1路线 enabled, 其他(前台) chip selected,
19×19 selected and the custom W×H inputs displaying 19 × 19.

### 5.2 Four-language full runs (`-Mode all`: main + settings + tips)

| Lang | Window title | main shot | settings shot | tips shot | protocol | exit |
| --- | --- | --- | --- | --- | --- | --- |
| cn | 棋盘同步工具 | 766×641 | 646×643 `[参数设置]` | 646×283 `[提示]` | `bothSync | ready | playponder on` … `version: 220430` | process exited |
| en | Board Synchronization Tool | 766×641 | 646×643 `[Settings]` | 646×283 `[Information]` | same | exited |
| jp | 碁盤同期機能 | 766×641 | 646×643 `[設定]` | 646×283 `[お知らせ]` | same | exited |
| kr | 바둑판 동기화 도구 | 766×641 | 646×643 `[설정]` | 646×283 `[정보]` | same | exited |

Each settings window was opened by BM_CLICK on the localised 参数设置/Settings/設定/설정
button, captured, closed via WM_CLOSE; each tips window was opened by BM_CLICK on the
original `原棋盘上显示选点` CheckBox (with `showInBoardHint=1` in temp config) and closed
with the localised OK button. All four languages were visually reviewed for clipping:
EN settings wraps `EnhScreen` to a second row inside the reserved 62 px flow height
without overlapping; JP tips wraps to 2 lines; KR longest button label fits.

### 5.3 Interaction / behaviour checks (Chinese, temp config type 0 + syncBoth=1)

**Board preset + protocol buttons** (`-ClickKeys 13x13,exchange,clear`):

```
[protocol] initial: bothSync | ready | playponder on
[click] 13×13 (13x13)
[click] 交换顺序 (exchange)
[click] 清空棋盘 (clear)
[protocol] after clicks: pass | clear
[protocol] version reply: version: 220430
[harness] after quit: process exited
```

The after-click screenshot shows 13×13 selected and the W×H fields reading 13 × 13.
The config saved on quit in the same test (observed in an earlier identical run of this
source; the final2 temp dir was reset afterwards) was
`220430_13_13_13_13_200_1_50_90_60_0_1` (boardW=13, boardH=13, customW=13, customH=13,
syncBoth=1 → the original `saveOtherConfig()` wrote it; position 90,60 from the harness).

**Auto-play toggles** (`-ClickKeys autoplay,black`):

```
[click] 自动落子 (autoplay)
[click] 执黑 (black)
```

Screenshot confirms the original `chkAutoPlay_CheckedChanged` ran: 自动落子 checked,
执黑/执白 chips and the three engine fields changed from disabled to enabled, then
执黑 chip selected (jade). No protocol messages expected for this case.

**Settings confirm** (`-Mode settings -SettingsAction confirm`):

```
[harness] started pid=16376
[protocol] initial: bothSync | ready | playponder on
[harness] main window title=[棋盘同步工具] size=766x641
[shot] E:\code\_run\final2-shots\cn-settings-confirm-settings.png (646×643) title=[参数设置]
[click] 确认 (settings confirm)
[harness] settings window after action: closed
[protocol] version reply: playponder on | version: 220430
[harness] after quit: process exited
```

Confirms the new `确认` JadeButton still raises the original `button1_Click`; the dialog
closed and the main process stayed alive. An earlier run of the same source also recorded
the config file mtime changing from 14:43:25 to 14:43:34 on Confirm (the settings handler
rewrote `config_readboard.txt`). The final2 run's temp config after the test was
`220430_19_19_19_19_200_1_50_90_60_0_1`.

**Default/cancel path**: closing the settings window with WM_CLOSE (and the separate
cancel test) removes the window and the main process continues; tip dialog `确定` closes
it. All dialogs are opened via the original `Show()`/`ShowDialog()` call sites in
`Form1.cs` (no changes there).

### 5.4 Baseline capture before replacement

```
[protocol] initial: ready | playponder on
proc pid=20420 hwnd=1051304 title=[棋盘同步工具]
rect=0,0,465,211
shot saved E:\code\_run\baseline.png
after version: version: 220430
```

`baseline.png` → `docs/screenshots/readboard-native/baseline-classic.png`.
The old layout is 459×182 client with overlapping GroupBoxes/FlowLayouts and 9 pt
SimSun; the new one is 760×612 client with four cards, a branded header and the
Jade/Studio palette.

## 6. Screenshot index (`docs/screenshots/readboard-native/`)

| File | What |
| --- | --- |
| `baseline-classic.png` | old installed exe, real installed config (before replacement) |
| `jade-main-installed-cn.png` | **new installed exe**, real installed config, CN, at 0,0 |
| `jade-main-cn.png` | final build, enabled state (type 0, syncBoth=1), CN |
| `jade-main-en.png`, `jade-main-jp.png`, `jade-main-kr.png` | final build, enabled state in EN/JP/KR |
| `jade-settings-{cn,en,jp,kr}.png` | new settings dialog in all four languages |
| `jade-tips-{cn,en,jp,kr}.png` | new first-run tips dialog in all four languages |
| `jade-interaction-board-13x13-cn.png` | after clicking 13×13 + 交换顺序 + 清空棋盘 |
| `jade-interaction-autoplay-black-cn.png` | after clicking 自动落子 + 执黑 |

## 7. Notes / things not claimed

* No live OCR sync against a running Fox/Tygem/Sina board was executed; that would
  require a target Go client and time. The visual/UI changes and the 10-line Form1.cs
  diff leave the OCR/capture paths intact.
* The main LizzieYzy app was left running; it had been started before this change and
  therefore still holds the old jar. The deployed `readboard.exe` will be launched by
  the app's existing `ReadBoard.java` path next time the user opens 棋盘同步工具 or
  restarts the app. The harness replicated the exact argv (`yzy " " " " " " 1 cn <port>`).
* No automated unit tests exist in upstream. Verification here is compile + launch +
  protocol + real-control BM_CLICK + pixel review; all evidence is in this file and the
  screenshots.
