# readboard native — Jade / Studio UI reset

Native advanced board-sync tool (`readboard.exe`, C# WinForms, .NET Framework 4.0, x86),
redesigned to match the **LizzieYzy Refresh · Studio / Jade Ink** visual language.

This folder is a self-contained, maintainable source copy + reproducible build + installer.
See [`VERIFICATION.md`](VERIFICATION.md) for hashes, launch logs, screenshots and the
exact verification steps that were run.

| | |
| --- | --- |
| Upstream | <https://github.com/yzyray/readboard> — `main` @ `f5b99bcebe1ae4dcadd687dc0716b9cc06d12e0b` (2022-05-27) |
| Snapshot | [`../readboard_upstream/`](../readboard_upstream/) (pristine, for reference) |
| Source in this folder | `src/` (patched copy of the same upstream revision) |
| Built binary | `dist/readboard.exe` — 386,048 bytes, SHA-256 `2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F` |
| Deployed to | `E:\katago\readboard\readboard.exe` + `language_*.txt` (final deploy backup `backup/installed-20270101-144944/`; original pre-refresh exe in `backup/installed-20270101-144459/`) |
| Project asset copy | [`src/main/resources/assets/readboard/`](../../src/main/resources/assets/readboard/) (`readboard.exe` + 4 language files) |
| Interface language | 简体中文, English, 日本語, 한국어 — all four restyled and re-captured |

The installed exe was built 2022-04-30 and reports protocol version `220430`; the four
installed `language_*.txt` files are byte-identical to upstream `main` (SHA-256 checked),
so this source is the right baseline. `Program.version` is unchanged (`220430`) and the
`version` command still replies `version: 220430`.

---

## 1. What changed

### Visual system

The app now uses the same dark jade studio language as the refreshed main LizzieYzy UI:

* **Window / chrome** — 760×612 client (766×641 outer) instead of the old 459×182 strip.
  Dark DWM caption + border colours are requested from Windows 11 (`DwmSetWindowAttribute`
  20/34/35/36; silently skipped on older Windows), embedded upstream icon, custom header
  with brand tile (Go-board mark), `LIZZIEYZY · STUDIO` overline, localised title/subtitle.
  The header can be dragged to move the window.
* **Palette** — `#091318` canvas, `#0F1E24` rounded cards with `#1B353D` borders,
  `#2BB5A5` jade accent, `#E8F3F4` ink, `#7E979E` muted text, amber `#F2B45A` stop state.
  (Same family as the main workbench tokens in `docs/ui-refresh.md`.)
* **Typography** — Microsoft YaHei UI 9 pt body (Segoe UI / fallbacks), 16.5 pt bold hero
  title, 10 pt bold section titles with jade accent bar, 9.5 pt bold primary button,
  8.5 pt compact secondary buttons and hint captions.
* **Components** — fully owner-drawn WinForms controls in `src/JadeUI.cs`:
  `JadeHeader`, `JadeCard`, `JadeButton` (Primary / Secondary / Ghost / HeaderGhost / Warm,
  with vector glyphs: play, stop, repeat, step, swap, trash, pointer, crop, row1, gear,
  help, info, reset), `JadeChipRadio` (pill chips for sync source and board presets),
  `JadeCheckBox`, `JadeField` (rounded dark input shell around a real `TextBox`),
  `JadeInset` (tip strip). Focus rings, hover, pressed and disabled states are all painted.
* **Layout** (`src/Form1.Designer.cs`) — four clear sections instead of overlapping
  GroupBoxes / FlowLayoutPanels:
  1. **同步来源 / Sync source** — 野狐 · 弈城 · 新浪 · 其他(后台) · 其他(前台) as pills.
  2. **棋盘规格 / Board size** — 19×19 · 13×13 · 9×9 · 自定义 + `W × H` inputs.
  3. **同步操作 / Sync controls** — primary `一键同步` (teal, play icon), `持续同步(200ms)`,
     `单次同步`, `分析/停止` on row 1; `选择棋盘`, `框选棋盘`, `框选1路线`, `交换顺序`,
     `清空棋盘` on row 2.
  4. **引擎与自动落子 / Engine & auto play** — 双向同步, 自动落子, 执黑/执白 chips,
     原棋盘上显示选点, and the three engine-condition fields (每手用时 /
     最大计算量(选填) / 首选计算量(选填)) with the original `引擎自动落子条件:` caption.
  Footer: `6.5目规则设置方法` ghost link + `READBOARD · v220430`.
  `参数设置` / `帮助` are Studio-style ghost buttons in the header.
* **State styling** — the primary button switches from jade **Play** to amber **Stop**
  when `btnFastSync.Text` becomes the localised `stopSync` string. Disabled controls
  (including those toggled by the original handlers) get a legible muted treatment.
  The board `W × H` inputs now show the effective dimensions (`19 × 19`) and stay in
  step with the preset chips (cosmetic only; `boardW/boardH` remain owned by `Form1.cs`).
* **Settings dialog** (`src/Form4.Designer.cs`, now 640×614) — Jade header; **常规** card
  with all five checkboxes in a wrapping flow row + 同步时间间隔; **识别参数** card with
  a 3-column grid (黑色/白色 偏差, 黑色/白色 占比, 灰度偏差) and the three tip lines in
  a Jade inset; `恢复默认设置` / `取消` / `确认` footer. All original fields and handlers.
* **Tip dialog** (`src/Form7.Designer.cs`, now 640×254) — Jade header, inset text card,
  `确定` / `不再提示` buttons. Long Japanese text now wraps properly (the old 513 px
  single-line layout clipped it).
* **Magnifier overlay** (`Form5`) — unchanged functionally (still the 120×120 zoom box);
  only the obsolete `.resx` icon lookup was removed (the executable icon is used).
* **Region-select overlay** (`Form2`) — untouched (it is a transparent full-screen
  crosshair layer, not part of the visual language).

### Deliberately unchanged

All OCR, screen capture, hooking, TCP protocol, config file format, help launching,
language loading, and sync algorithms are untouched:

* `Program.cs` — byte-identical.
* `Form1.cs` — **10 functional lines only** (verified with a line diff against upstream):
  * `ApplyJadeLanguage();` added once at the end of the original language assignment
    block in `Form1_Load`.
  * Board window restore clamp changed from the old fixed `w - 476 / h - 217` to
    `w - this.Width / h - this.Height` (so the larger window cannot be restored off-screen).
  * 8× `txtBoardWidth/Height.BackColor = System.Drawing.SystemColors.Menu` →
    `JadePalette.Field` (the old light-grey system colour would clash with dark inputs).
  Everything else, including every protocol `Send(...)`, message box, timer, thread and
  event handler, is identical.
* `Form2.cs`, `Form5.cs`, `Form7.cs`, `Form4.cs` logic — only `Form4.cs` has one added
  `ApplyJadeLanguage()` call. All other edits are designer-only.
* All control names and event-handler names are identical to upstream, so the ~3,900
  lines of `Form1.cs` / `Form4.cs` logic bind to the new UI without modification.
* Existing language keys/values are untouched; 9 new keys are appended to all four
  `language_*.txt` files (`MainForm_subtitle`, `MainForm_secSource`, `MainForm_secBoard`,
  `MainForm_secActions`, `MainForm_secAuto`, `MainForm_customBoard`,
  `SettingsForm_subtitle`, `SettingsForm_secGeneral`, `SettingsForm_secRecognize`).
  Missing keys fall back gracefully to Chinese defaults (`LangOr`), so an old
  language file without the new keys still works.
* Config file names, field order, values and writing logic are unchanged. The only
  observable config difference is that the custom-size fields are prefilled/kept in
  sync, so `config_readboard_others.txt` may store `19_19` instead of `-1_-1` for the
  custom W/H slots (board size itself was already 19×19).
* `lw` COM automation stays hard-disabled exactly as upstream (`canUseLW = false; // true;`).
  We ship `src/StubLw.cs` only to satisfy compile-time references, since the COM typelib
  is not part of the source snapshot; a grep confirms all lw calls are in dead branches.

---

## 2. Build

The upstream project targets .NET Framework 4.0 x86 and normally builds from Visual
Studio. This machine has no .NET SDK/VS; the .NET Framework 4.x runtime, reference
assemblies and old `MSBuild 4.0`/`csc 4.0` are present, but `Form1.cs` uses C# 7
(`out var`), which `csc 4.0` rejects. We therefore compile with **Roslyn 5.13.0**
(vendored from the `Microsoft.Net.Compilers.Toolset` NuGet package) through the
installed `dotnet` runtime. No network is needed for the build.

```powershell
cd E:\code\lizzieyzy-refresh
powershell -NoProfile -ExecutionPolicy Bypass -File tools\readboard_native\build.ps1
```

or `pwsh` if you have PowerShell 7. The script:

1. Uses `C:\Windows\Microsoft.NET\Framework\v4.0.30319\*.dll` + the five managed DLLs in
   `lib/` (copied from the installed readboard folder: OpenCvSharp, .Blob, .Extensions,
   .UserInterface, MouseKeyboardActivityMonitor).
2. Invokes `dotnet tools\roslyn\csc.dll /nostdlib+ /target:winexe /platform:x86 /optimize+`
   with `/win32icon:src\lizziey.ico` and `/win32manifest:src\Properties\app.manifest`
   (embedded; the old external `readboard.exe.manifest` stays in the installed folder
   untouched and harmless). No `.resx` resources are needed any more: the old resx
   files only contained the window icon, which now comes from the exe icon via
   `JadeTheme.AppIcon`.
3. Writes `dist\readboard.exe` + the four `language_*.txt` files and prints size + SHA-256.

| Build input | Notes |
| --- | --- |
| `src/*.cs` | program + 3 form pairs + designers (2 files of logic) + `JadeUI.cs`, 2 partial glue files, `StubLw.cs` |
| `src/Properties/app.manifest` | upstream manifest (requireAdministrator, dpiAware=true) embedded |
| `src/lizziey.ico` | upstream icon embedded as Win32 icon |
| `lib/*.dll` | OpenCvSharp 4.0.0.20181129 + MouseKeyboardActivityMonitor 4.0.5474.21294 (matching installed versions) |
| `tools/roslyn/` | csc.dll + csc deps + Microsoft.CodeAnalysis(.CSharp).dll from Microsoft.Net.Compilers.Toolset 5.13.0 (MIT; ThirdPartyNotices.rtf kept) |

The old `readboard.csproj` is intentionally not used for the build (MSBuild 4.0 can't
compile C# 7). `tools/readboard_upstream/readboard/readboard.csproj` is kept as the
pristine reference. If you open the source in a modern Visual Studio, build via the
script; the project list can be inferred from `build.ps1`.

### Result (final build)

```
dist/readboard.exe     386,048 bytes
SHA-256                2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F
dist/language_cn.txt   3,846 bytes   SHA-256 BAD28BF2417FC5F6… (full hash in VERIFICATION.md)
dist/language_en.txt   3,570 bytes
dist/language_jp.txt   4,487 bytes
dist/language_kr.txt   4,335 bytes
```

The rebuilt exe is much smaller than the old 1,448,448-byte binary because the four
embedded icon `.resx` resources (≈1.1 MB) are no longer compiled in; the Win32 icon is
still embedded and the title-bar icon is extracted from the exe at runtime.

`/deterministic+` is passed to Roslyn: two consecutive builds from the same sources
produced the same SHA-256 (`2085BD64…`), so the hash above is reproducible on this
host. (An earlier non-deterministic build of the same sources — 385,536 bytes, SHA-256
`E028341A…` — was used for the first screenshots and first install; the final exe and all
delivered screenshots are rebuilt from the deterministic build.)

---

## 3. Install / deploy

The installed app is `E:\katago\readboard\`. To install the built payload with a backup:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools\readboard_native\install.ps1
# optional: -Target <dir>  -BuildDir <dir>  -BackupRoot <dir>
```

It refuses to run while `readboard.exe` is running, copies the files that will be replaced
(`readboard.exe`, `readboard.exe.manifest`, both config files, all four language files)
to `backup\installed-<yyyyMMdd-HHmmss>\`, then copies only `dist\readboard.exe` and
`dist\language_*.txt` into the target. Configs, RTF help, OpenCvSharp natives,
`readboard.bat`, `readboard.exe.manifest` and `dll\x86\` are untouched.

The deployment performed for this task:

* Original backup: `tools/readboard_native/backup/installed-20270101-144459/` holds the
  pre-refresh exe (1,448,448 bytes, SHA-256
  `4147054D35A3B6C11F12AFE8F8FD887787F42FDD6FF47F8815860AD7F4FB8919`), manifest, both
  configs and the four original language files (installed 14:44:59).
* Final deployment backup: `tools/readboard_native/backup/installed-20270101-144944/`
  holds the intermediate 385,536-byte build (SHA-256 `E028341A…`) that was live for a
  few minutes before the deterministic rebuild; restoring the first backup is the true
  pre-refresh rollback.
* Installed exe new hash: `2085BD64CA9C3C4B00E91E0812B5AA9E6DAC49EA560A73E1E8E54F78F4D5C73F`
  (386,048 bytes; same as `dist\readboard.exe` and the asset copy).
* Installed language files now equal `dist\language_*.txt` (byte-for-byte).
* Installed configs were restored to their pre-test contents after verification:
  `config_readboard.txt = 96_33_96_33_1_1_1_0_0_0_DESKTOP-CIVL69K_5`,
  `config_readboard_others.txt = 220430_19_19_-1_-1_200_0_50_0_0_0_1`.

Rollback: copy the files from the backup folder back into `E:\katago\readboard\` (stop
readboard first).

Project asset copy: `src/main/resources/assets/readboard/` contains the same exe and
language files for packaging/distribution. The native readboard is resolved at runtime
from the working directory (`readboard\readboard.exe` in `ReadBoard.java`), so the
existing deployment step (copy the `readboard` folder from dist to the install root)
applies. This folder did not exist in `src/main/resources/assets` before; it was added
so the refreshed native tool is versioned with the project. If you prefer not to ship
it inside the jar, delete `src/main/resources/assets/readboard/` — the live install and
`tools/readboard_native/dist` are unaffected.

---

## 4. Verification in brief

Full details/logs are in [`VERIFICATION.md`](VERIFICATION.md). Screenshots are under
[`docs/screenshots/readboard-native/`](../../docs/screenshots/readboard-native/).

```powershell
# elevated harness: launches the exe with the exact readboard <- Lizzie args,
# accepts the loopback TCP connection, opens dialogs via BM_CLICK, captures PNGs,
# sends version/quit and checks the process exits.
powershell -NoProfile -ExecutionPolicy Bypass -File tools\readboard_native\tests\ui-harness.ps1 `
  -Exe tools\readboard_native\dist\readboard.exe -WorkDir <temp-run-dir> `
  -Language cn -Mode all -ShotPrefix <shots\prefix> -LogPath <log.txt>
```

For the hook / UIPI reason the harness itself must be run elevated when it needs to click
the exe's windows (its manifest is `requireAdministrator`); it writes a transcript to
`-LogPath`. `-ClickKeys 13x13,exchange,clear` or `autoplay,black` exercises controls;
`-SettingsAction confirm|cancel` clicks the settings footer buttons.

Verified:

* **Launch + protocol** — actual installed exe (`E:\katago\readboard\readboard.exe`,
  hash above) launched with `yzy " " " " " " 1 cn <port>`: connected, sent `ready` /
  `playponder on`, `version` → `version: 220430`, `quit` → process exits. On the final
  build: installed-exe launch, four full language runs (main + settings + tips), two
  interaction runs and a settings-confirm run — see VERIFICATION for logs.
* **All 4 languages** — main, settings and tips captured in CN/EN/JP/KR with no clipped
  buttons/labels; JP tips wraps to 2 lines where the old 513px dialog clipped.
* **Real interactions** (via BM_CLICK on the real controls — original handlers executed):
  * clicking `13×13` selects the chip, updates `boardW/H` to 13, saves config
    `220430_13_13_13_13_...`, and the custom `W × H` fields display `13 × 13`;
  * clicking `交换顺序` / `清空棋盘` sends `pass` / `clear` over the real TCP pipe;
  * clicking `自动落子` enables 执黑/执白 + three fields; selecting `执黑` shows the chip
    selected; disabled states render correctly before/after;
  * opening `参数设置` via BM_CLICK shows the new settings dialog; clicking `确认`
    closes it and rewrites `config_readboard.txt`; the main window keeps running;
  * clicking `原棋盘上显示选点` (with `showInBoardHint=1`) opens the new Tips dialog;
    its `确定` button closes it;
  * settings dialog `WM_CLOSE`/cancel/confirm paths close cleanly.
* **Existing baseline** captured from the old exe before replacement
  (`docs/screenshots/readboard-native/baseline-classic.png`).
* **Form1.cs diff audit** — only the 10 lines listed in §1 (line diff against upstream).

### Not verified / limitations

* End-to-end OCR sync against a live Fox/Tygem/Sina window was **not** run in this
  timebox; no OCR/capture code was changed (Form1.cs diff above), and the existing
  `E:\katago\readboard` support files are still the ones the old exe used.
* Launching via the main LizzieYzy menu was not exercised here; the exact argv used by
  `ReadBoard.java` (socket mode) was replicated by the harness, and the previously
  running main app was left untouched. The running app was started before this change,
  so restart/reopen readboard (or the app) to pick up the new exe/languages.
* Layout is tuned for 100 % scaling (96 DPI) at 760×612; WinForms font auto-scaling is
  still enabled (`AutoScaleMode.Font`, 7×17 design dimensions from YaHei UI 9 pt), but
  high-DPI pixel positions of custom-painted card titles are not independently tuned.
* The dark DWM caption colour uses Windows 11 attributes; on Windows 10 the title bar is
  dark via attribute 20 but its caption colour falls back to the system dark colour.
* New section titles are localised in all 4 shipped language files; if someone uses an
  older `language_*.txt` only, the new titles fall back to the built-in Chinese defaults
  (all original strings still come from the file exactly as before).
* `lw` COM auto-click remains disabled as in upstream; the stub is compile-only.
* The larger topmost window (766×641 outer vs 465×211) is intentional for the new layout;
  users who relied on the old tiny strip can use the existing “同步后自动最小化” option.
* `readboard.exe.manifest` and the RTF help/readme files were left untouched.

---

## 5. File map

```
tools/readboard_native/
  README.md                  this file
  VERIFICATION.md            detailed evidence + command logs + hashes
  build.ps1                  reproducible Roslyn build (no network)
  install.ps1                timestamped-backup installer for E:\katago\readboard
  src/
    JadeUI.cs                palette, fonts, glyphs, owner-drawn controls, DWM chrome
    Form1.Designer.cs        new main window layout (same field names/handlers)
    MainForm.Jade.cs         partial: new-title localisation, fast-sync stop styling, size-field sync
    Form4.Designer.cs        new settings dialog layout
    SettingsForm.Jade.cs     partial: settings section-title localisation
    Form7.Designer.cs        new tips dialog layout
    Form1.cs / Form4.cs      only the tiny UI-only deltas described in §1
    Form2.cs / Form5.cs / Form7.cs / Program.cs   upstream logic untouched
    Form5.Designer.cs        icon resx removed (exe icon used)
    StubLw.cs                compile-only stand-in for disabled lw COM typelib
    language_{cn,en,jp,kr}.txt   upstream text + 9 appended keys
    lizziey.ico, App.config, Properties/app.manifest, Properties/AssemblyInfo.cs
  lib/                       managed runtime deps used for compilation
  tools/roslyn/              vendored Roslyn 5.13.0 csc (trimmed, ~10 MB)
  tests/ui-harness.ps1       elevated launch/protocol/dialog/screenshot harness
  tests/logs/                raw transcripts of the final (2085BD64…) verification runs
  dist/                      built readboard.exe + 4 language files
  backup/installed-…/        original installed files captured before deployment

tools/readboard_upstream/    pristine upstream source snapshot (see UPSTREAM_SNAPSHOT.md)
src/main/resources/assets/readboard/   project copy: readboard.exe + 4 language files + README
docs/screenshots/readboard-native/     before/after screenshots (CN/EN/JP/KR; main/settings/tips)
scripts/build-readboard-native.ps1     thin top-level wrapper for build.ps1
```

### Thanks / provenance

UI refresh built on yzyray's readboard source (© its authors). Upstream snapshot has no
explicit LICENSE file; keep the upstream attribution and source for any redistribution.
Roslyn compiler comes from Microsoft's `Microsoft.Net.Compilers.Toolset` NuGet package
(MIT); its `ThirdPartyNotices.rtf` is included under `tools/roslyn/`.
