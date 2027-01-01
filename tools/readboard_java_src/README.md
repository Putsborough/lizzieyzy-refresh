# readboard_java UI reset — build & handoff

Task-16: Jade / Studio UI reset for the **simplified Java board-sync tool** (shown in LizzieYzy as
`同步 → 棋盘同步工具(简易版)` / `Sync → Board synchronization tool(Simplified)`).

The tool is a separate process launched by `featurecat.lizzie.analysis.ReadBoard` from
`src/main/resources/assets/readboard_java/readboard-1.6.2-shaded.jar` (copied to `readboard_java/`
in the working directory at runtime). It is not the C# native board sync tool.

## What changed

Only presentation code was rewritten:

| File | Change |
|---|---|
| `boardsync/ToolFrame.java` | New two-column Jade/Studio card layout (board selection + auto play on the left; sync actions/tools on the right), header status pill, board-selection state line, custom buttons/checkboxes/radios. All original public fields, enable/disable rules, listeners, stdin commands and threads are preserved. |
| `boardsync/SettingsFrame.java` | Two-card layout (color recognition fields / sync & automation), tuning-tips card, themed reset/cancel/apply buttons. Field names, defaults, ranges, config keys and apply/cancel/reset behavior unchanged. |
| `boardsync/ScreenShotDialog.java` | Selection overlay now uses the jade accent rectangle + instruction pill; Esc cancels. The selection/capture coordinate math and field contract are unchanged from 1.6.2. |
| `boardsync/BoardSyncTool.java` | Only `setLookAndFeel()` now installs the shared theme; stdin protocol, startup arguments, placement, verification and shutdown logic unchanged. `setUIFont` kept for binary compatibility. |
| `boardsync/UiTheme.java` | New: FlatLaf Dark-based theme, jade-ink tokens, custom rounded buttons, check/radio glyphs, status pill, page header and cards. |
| `resources/l10n/DisplayStrings*.properties` | Original board-sync bundles + 17 new UI keys (see below). |
| `overlay_readboard_jar.py` | Reproducible zip overlay: patched classes + l10n + FlatLaf into the existing shaded jar, keeping every other dependency entry unchanged. |

FlatLaf 3.8.1 (`vendor/flatlaf-3.8.1.jar`, all `com/formdev/**` classes + resources) is bundled
inside the readboard jar because the tool is launched with `java -jar` and cannot rely on the main
app's classpath. The readboard jar grew from 16,619,565 to 17,557,698 bytes.

### New board-sync l10n keys (17; all referenced)

`ToolFrame.header.subtitle`, `ToolFrame.section.board`, `ToolFrame.section.auto`,
`ToolFrame.section.sync`, `ToolFrame.section.tools`, `ToolFrame.status.idle`,
`ToolFrame.status.syncing`, `ToolFrame.status.boardSet`, `ToolFrame.status.boardNone`,
`ToolFrame.hint.sync`, `ToolFrame.hint.tools`, `ToolFrame.hint.autoPlay`,
`SettingsFrame.header.subtitle`, `SettingsFrame.section.recognition`,
`SettingsFrame.section.sync`, `SettingsFrame.section.tips`, `ScreenShotDialog.hint`.

Added to base / en_US / zh_CN / ja_JP / ko with English defaults, Chinese translations and
Japanese/Korean translations (brand `READBOARD · STUDIO` and version text stay unlocalized).
Original keys were not modified.

## What is preserved (protocol / state contract)

- **stdin/stdout protocol:** exact tokens from the original action listeners: `bothSync`,
  `nobothSync`, `playponder on|off`, `start <w> <h> `, `sync`, `stopsync`,
  `play>black|white>time visits firstVisits`, `noponder`, `pass`, `clear`; incoming `place x y` and
  `quit` handling is untouched in `BoardSyncTool`/`Config`.
- **Public fields read externally:** `ToolFrame.chkBothSync`, `ToolFrame.isKeepSyncing`,
  `ToolFrame.keepSyncThreadInterrupted`, `ToolFrame.txtTotalTime`, `ToolFrame.txtFirstVisits`
  (also `txtTotalVisits`, board fields) — same names/types; `Config.saveAndWriteConfig()` reads
  `chkBothSync`/`txtTotalTime`/`txtFirstVisits`/window location exactly as before.
- **Config file:** same `readboard_boofcv_config.txt`, same JSON keys/defaults/ranges; settings
  apply/reset/cancel behavior copied from 1.6.2 (including the existing `lastTimeTotalVisits`
  quirk and `sendPlayPonder()` after apply).
- **Enable-state chain:** initial `bothSync → bothSync`, else `nobothSync` + auto-play disabled;
  two-way sync enables auto-play; auto-play enables color radios + time/visit fields; disabling
  auto-play clears radios/fields and sends no extra command until syncing; radio group
  remove/add behavior copied.
- **Buttons/actions:** select board / select row one (same ScreenShotDialog + LineDetection flow),
  help (same `readboard_java/help*.docx` path), continuous sync loop, one-time sync, settings
  dialog, toggle analyze / exchange / clear, window closing → `BoardSyncTool.shutdown()`.
- **Arguments:** `java -jar readboard-1.6.2-shaded.jar <cn|en|jp|kr> <useJavaLooks> <fontSize> <w> <h>`
  unchanged. `useJavaLooks` is accepted but the refreshed tool deliberately uses the same
  Jade/Studio theme in both cases (it no longer switches to Metal/Windows LAF).
- **Screen selection:** same MouseInfo global coordinates, same margin expansion in `close()`,
  same `BoardSyncTool.screenImage / screenImageStartX/Y / isGettingScreen` contract. Only the
  overlay's visual border/hint and Esc cancel were added.

## Build

From the repository root (Windows PowerShell):

```powershell
# 1) rebuild the readboard shaded jar -> src/main/resources/assets/readboard_java/
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-readboard-java.ps1

# Optional clean rebuild from the pristine 1.6.2 jar:
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-readboard-java.ps1 `
  -BaseJar E:\code\_run\rb-original\readboard-1.6.2-shaded.jar

# 2) rebuild the main app so dist/lizzieyzy-refresh.jar embeds the new asset
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-refresh.ps1
```

The readboard script compiles `tools/readboard_java_src/boardsync/*.java` with ECJ 3.38
(`-source 8 -target 8 -encoding UTF-8`, classpath = base jar + vendor FlatLaf), runs
`overlay_readboard_jar.py`, and copies the result to the asset path. The overlay is idempotent:
using the current asset as base replaces the previous boardsync/UI/l10n/FlatLaf entries while
leaving every BoofCV/OpenCV/JSON/other shaded entry byte-for-byte intact. A pristine original jar
was backed up at `E:\code\_run\rb-original\readboard-1.6.2-shaded.jar` for clean rebuilds.

## Verification performed

- `scripts/build-readboard-java.ps1` from pristine base: ECJ 0 errors, output 17,557,698 bytes,
  9,965 entries (448 new/overwritten; 42 old UI inner classes replaced). Re-running with the
  default (already-patched base) also succeeds.
- `scripts/build-refresh.ps1`: exit 0, dist jar 33,967,439 bytes; embedded
  `assets/readboard_java/readboard-1.6.2-shaded.jar` SHA-256 matches the asset.
- Standalone launches with the app's exact arguments
  (`-Dsun.java2d.uiScale=1.0 -jar readboard.jar cn false 12 19 19` and `en`):
  - Chinese and English windows render with new layout; stdout contains `nobothSync` +
    `playponder on` (initial protocol unchanged).
  - Clicked `双向同步` → stdout `bothSync`, auto-play enabled; clicked `自动落子` → color radios
    and time/visit fields enabled; clicked `执黑` → selected; active-state screenshot captured.
  - Clicked `设置` → new Settings dialog opens with values 96/33/96/33/50/200, checkboxes checked,
    tips card and new buttons.
- Temp logic harness against the patched jar (headless UI still real windows): verified initial
  `nobothSync` / `playponder on`, `bothSync` on checkbox click, auto-play/radio/field enable
  chain, `play>black>10 1000 300` protocol formatting, `pass` / `clear` / `noponder` tool
  commands, auto-play-off disabling, and SettingsFrame value loading.
- App-level: `AppRbLaunch` harness calls the real `Lizzie.frame.openReadBoardJava()` (the same
  public method the Sync → 棋盘同步工具(简易版) menu action calls) with the final
  `dist/lizzieyzy-refresh.jar` and a JRE-17 `jre/java17` expected by `ReadBoard`/`Utils`.
  Observed `INVOKED openReadBoardJava`, the app extracted the new asset
  (`readboard_java/readboard-1.6.2-shaded.jar`, 17,557,698 bytes), and the new `同步工具` window
  opened on top of the app (screenshot `docs/screenshots/readboard-java-from-app.png`).
- Visual evidence in `docs/screenshots/`:
  `readboard-java-before.png`, `readboard-java-after.png`,
  `readboard-java-after-active.png`, `readboard-java-after-settings.png`,
  `readboard-java-from-app.png`.
- ScreenShotDialog: manually/harness-launched "Select Board" produces the full-screen dark overlay
  with the new jade instruction pill ("拖动框选棋盘区域，松开鼠标确认；按 Esc 取消。"). The automated
  Robot drag used on this shared multi-agent desktop did not reach the dialog in the same harness
  run against the **original** 1.6.2 jar either, so selection-drag capture was not asserted
  automatically; the capture geometry code is byte-for-byte the original formulas.

## Known limitations / notes

- The app-level launch test needs `jre/java17/bin/java.exe` relative to the app working directory
  (or a `java` on PATH); in the isolated test directory I added a junction to `build/jre`. This is
  the existing `Utils.java64Path1` behavior in the main app, not a readboard change.
- `ScreenShotDialog` keeps the original quirky double-instance wrapper (`new ScreenShotDialog(null)`
  inside its constructor) and original capture math for safety; only visuals + Esc were added.
- SettingsFrame interval changes are reflected in `Config.keepSyncIntervalMillseconds` exactly as
  before; the tool button label picks up the new interval on the next start/stop (original
  behavior, not changed in this UI-only task).
- FlatLaf classes are overlaid from `vendor/flatlaf-3.8.1.jar` (base Java 8 classes; multi-release
  `META-INF/versions/9` entries are intentionally not copied because the readboard manifest is not
  marked multi-release). The readboard jar now carries its own FlatLaf; no main-app dependency.
