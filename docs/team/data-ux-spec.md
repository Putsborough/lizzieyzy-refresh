# Data-display UX spec — "Jade Ink" for LizzieYzy Refresh

**Task:** task-3 · **Owner:** data-ux-designer · **Status:** implementation handoff
**Scope:** candidate list, position summary bar, winrate/lead chart, variation tree, HawkEye (move list) window, detached AnalysisFrame candidates, comment/data typography, and all empty/loading/error states.
**Non-goals:** main-window shell layout (see `layout-plan.md`), board rendering, engine / SGF / game rules, feature inventory (see `feature-inventory.md`).

> **For the implementer in a hurry:** build the token layer (§3) and `CandidateListPanel` + `PositionSummaryBar` (§5–6) first; they deliver most of the visible improvement. The chart (§7) and tree (§8) are self-contained. HawkEye (§9) is the largest and can ship last. Everything below is new code under `featurecat.lizzie.ui.data`; old `JTable` paths stay untouched behind a flag until sign-off.

> **Shell alignment (with `docs/team/layout-plan.md` §4.7).** The Studio workbench mounts these components at named rects — `candidates` → `CandidateListPanel`, `positionSummary` → `PositionSummaryBar`, `chart` → `WinrateChartPanel`, `details` → `VariationTimeline` (in `varTreeScrollPane`) — gated by `uiConfig` key `"ui-data-v2"` (default off until QA); the shell paints only the card background/headings/focus rings, and embedded rail panels must sit on `DataPalette.DARK` (Jade Ink). Right-rail widths are ≥300 px regular (309 at 1065×700, 396 at 1440, 420 at 1600) and ≥260 compact, so no data panel is designed for the old ~170 px column. Detached `AnalysisFrame` / `MoveListFrame` use Paper. Candidate selection stays host state (`Lizzie.frame.suggestionclick` / `clickOrder` / `selectedorder` / `currentRow`); the bridge and hook list in §13.2 are the agreed host contract. Play-mode clock remains game HUD, not `PositionSummaryBar`.

---

## 0. TL;DR — what changes

| Old | New |
| --- | --- |
| 5–12 centred number columns at 10–45 px width, 12 px text, `JTable` | **Candidate cards**: 2-line rows, rank + stone + coordinate + primary winrate, PV line, visits/share, optional lead; semantic badges; 3 responsive widths |
| Old table background is light grey inside a dark canvas; header cells hard-coded `#D0D0D0`/`#B2B2B2` | One **Jade Ink** data surface family (dark) with a **Paper** palette for detached windows; all colours from tokens |
| Played move is copied into the list (can duplicate), shares include the synthetic row, `getRowCount()` mutates `MoveData` and rebuilds a list on every call | Immutable `CandidateView` snapshot built once per data version; played move **merged by coordinate**, share over engine rows only, no mutation of engine data |
| Winrate bar = one concatenated string + black/white bar + green/red triangle | **Hero strip**: Black%/White% (with stone swatches), porcelain split bar, previous-move tick, signed delta chips, lead/stdev metadata, explicit *provisional* state |
| Winrate chart = grey gradient, white dashed grid, 16 px labels drawn over the line with ad-hoc collision nudging, line colour encodes mover while the y-axis is side-to-move winrate | **Jade Ink chart**: single anchored y-axis (Black winrate 0–100), jade line + area, amber lead line on a zero-centred scale, fixed readout strip (never over the line), crosshair, current/fork markers, honest empty state |
| Variation tree = 11 px dots, 9 px move numbers floating above dots, 20 px lanes, white/grey lines on arbitrary background, horizontal scroll | **Variation rail**: move-number gutter, 13 px verdict-coloured nodes, root→current path highlighted, comment/current rings, lane cap with `+N` overflow, auto scroll-to-current, hover readout |
| HawkEye = 12-column bold spreadsheet, 9 chart tabs, 9 px labels, grey chart backgrounds | **Move review**: summary cards → filtered/sorted mistake feed with loss magnitude bars and expandable detail → trend/detail tray; the 9 old charts kept but restyled and demoted to secondary tabs |
| No loading/empty/error design; blank white panels, `#  ` placeholders, fake 0.0 values | A defined state machine and copy for every panel (§11) |

---

## 1. Evidence: current implementation

All references are to `E:\code\lizzieyzy-refresh\src\main\java\featurecat\lizzie\`. The candidate model is `analysis/MoveData` (there is **no** separate `BestMove` class in this tree; "best move" = `order == 0` / `bestMoves.get(0)` and the derived `bestWinrate` / `bestScoreMean` fields).

### 1.1 Candidate list in the main window

- Built in `gui/LizzieFrame.java:690-750`: `JTable listTable` over an anonymous `AbstractTableModel` (`:9844-10053`), renderer `ColorTableCellRenderer` (`:10079-10205`).
- Columns: `0 序号`, `1 坐标` (**hidden by default** via `hiddenColumn(1, listTable)` at `:745`), `2 胜率(%)`, `3 计算量`, `4 占比(%)`, `5 目差`. Preferred widths `10 / 30 / 30 / 45 / 30` px (`:746-751`). Row height `Config.menuHeight - 4` = 16–26 px (`:706`); header height 20–28 px (`:694-701`). Font is `Config.sysDefaultFontName` 12 px for header and cells. Every column is `CENTER` aligned (`:10091`).
- Header backgrounds are hard-coded grey `new Color(208,208,208)` / `(178,178,178)` (`:711-712`); table is light (`:114`, `:722`) although the canvas and board are dark.
- Selection is **not** JTable selection: the renderer always calls `super.getTableCellRendererComponent(table, value, false, false, …)` (`:10128`, `:10136`) and decides "selected" by comparing the row coordinate to `Lizzie.frame.suggestionclick` (`:10116-10120`). Selected row: `foreground BLUE`, background `rgba(0,0,0,70)` (`:10155-10158`).
- Played move rows get one of 6 threshold background fills (purple → red → orange → yellow → lime → green; alpha 50–120; `:10162-10197`) selected by `Config.winLossThreshold1..5` / `scoreLossThreshold1..5`. The comparison uses `||`, so one good metric and one bad metric still flag the row. Whole-row fills carry all the colour.
- Values are concatenated into single cells:
  - winrate for a played move: `"↓" + diff + "(" + winrate + ")"` (`:9985-9999`); score: `"↓" + diff + "(" + score + ")"` (`:10040-10046`). Parentheses/arrows make digits jump and break alignment.
  - rank for a played move: `order + 1 + "(实际)"` or a literal `"\n实际\n"` for `order == -100` (`:9971-9981`).
- The played move is added to the row list by inserting a **copy** at index 0 in the `order != 0` branches (`:9910-9921`, `:9926-9941`) **without removing the original row**; the played move can therefore appear twice. The copy is also included in `totalPlayouts` (`:9964-9967`), so every share is diluted. `MoveData.isNextMove`, `bestWinrate`, `bestScoreMean` are **mutated in place** (`:9890-9892`, etc.).
- `getRowCount()` rebuilds `data2` and recomputes all of this on every call (`:9860-9948`); rows are capped at 20 (`:9947`).
- Interactions: click/right-click handlers `handleTableClick` / `handleTableRightClick` (`:9797-9842`); mouse listeners `:831-852`; wheel over the list navigates branches while a candidate preview is active (`:813-829`); numeric keys 1–9 preview candidates by `bestMoves` index (`setMouseOverCoords`, `:9776-9795`, called from `Input.java:780`).
- No empty/loading/error state exists; a blank table is rendered. PV (`MoveData.variation`) is never shown in the list, only as board variation.

### 1.2 Position summary (`drawMoveStatistics`)

- `LizzieFrame.java:5383-5706`. Draws an all-in-one line: `领先: <lead> (±<stdev>) 最后一步(#n): +x.x% +y.y目` (built at `:5531-5582`), a hard-coded `height/3` black/white bar with green/red delta triangle (`:5597-5655`), percentage text painted inside the bar at a size derived from bar height (`:5658-5682`), and 3 dashed grey grid lines (`:5689-5692`).
- Background `rgba(0,0,0,130)`; white/black hard-coded colours (`:5473-5490`, `:5608-5613`). Font size is `min(width*0.63, height)*0.24` (`:5658`), so the same text is 9 px in a short panel and 20 px in a tall one. No hierarchy; everything reads at one volume.
- Provenance is not exposed: when `!validWinrate` it silently shows `curWR = 100 - lastWR`, `curScore = -lastScore` (`:5460-5463`) — stale "last move" data looks identical to current data. The last-move index prints `(#  )` placeholders (`:5575`).

### 1.3 Winrate graph (`WinrateGraph.draw`)

- `WinrateGraph.java:30-1375`, cached to a `BufferedImage` and refreshed at most every 200 ms (`LizzieFrame.java:6023-6061`); hover path `LizzieFrame.java:6428-6477`; click path `onClickedWinrateOnly` `:6079-6088`; hit-testing `WinrateGraph.moveNumber` `:1407-1423`.
- Hard-coded vertical grey gradient `rgba(120…155)` (`:44-60`); white dashed grid (`:75-86`); winrate line colour depends on mover: **black when `blackToPlay`, white otherwise** while the y-value is `node.winrate` from the side to move (`:251-262`) — colour encodes mover, the axis silently changes meaning every ply. Score line is always yellow (`:1268`, `:1324`), blunder bars flat coloured (`:231-248`), miss line lavender (`:521-523`), current-move cursor cyan (`:648`).
- Labels are 14–16 px bold drawn directly on the plot with ad-hoc collision nudging (`:1233-1368`); `largeEnough = width > 475 && height > 335` only switches label size. No y-axis labels, no legend, no fixed readout. Minimum useful height is effectively large; in the ~170 px-wide left column the graph is cramped.
- Section `:170-232` (engine games), `:500-760` (variations), `:980-1228` (score lead), `:1233-1368` (labels) make the method ~1,350 lines; any restyle touches all branches.

### 1.4 Variation tree

- `gui/VariationTree.java`: constants `YSPACING = XSPACING = 20`, `DOT_DIAM = 11`, `CENTER_DIAM = 5`, `RING_DIAM = 15` (`:13-19`, scaled ×1.5 at `:32-41`); node painting and 9 px (12 px large-scale) white move numbers drawn **above** dots (`:159-177`, `:285-305`); main trunk white, variations `new Color(103,103,103)` (`:56-58`, `:220-221`); comment nodes = 15 px ring (`:137-145`); verdict colours from `getBlunderNodeColor` (`:146-148`); root = white square with black outline and red inner square (`:198-206`); current node = 5 px black centre dot (`:178-186`, `:260-268`).
- Parent pane: `LizzieFrame.java:9278-9318` renders the whole tree into an off-screen image on a worker thread and sets the pane's preferred size from it; `renderVarTreeCur` (`:9210-9257`) repaints only the current-node highlight. Click hit test is `VariationTree.inNode` ±half lane spacing (`:477-491`); clicking jumps via `Lizzie.board.moveToAnyPosition` (`:487`); right-click undo and wheel undo/redo live on the pane (`LizzieFrame.java:660-687`).
- No hover feedback, no legend, no current-path emphasis, no branch count; many lanes force horizontal scrolling; move numbers collide with dots/lines at 9 px.

### 1.5 HawkEye / move-list window (`MoveListFrame`)

- Separate `JFrame`, default 856–996 × 565 (`MoveListFrame.java:286-287`), cell font `BOLD max(frameFontSize, 14)` and header 13 px (`:316-317`), row height `Config.menuHeight` (`:325`); every cell centred (`:322-324`).
- Detail table has **12 columns** for KataGo (`Color, MoveNum, Coords, WinDiff, ScoreDiff, ThisWin, BestWin, ThisScore, BestScore, Visits, NextVisits, Accuracy`) and 9 otherwise (`:7124-7127`, `:7174-7218`). Simple mode = two 5–8 column mini tables (`getTableModelMin1/2`, `:7678`, `:7978`).
- Colour-coded foreground by loss thresholds with six hard-coded colours (`:6814-6890`); `new Color(238,221,130)` row highlight for current move (`:6832`, `:6904`). Accuracy/match summary is a custom-painted panel (`drawKeyPanel` `:6380`); nine bottom tabs (`:661-680`) each contain a custom chart on a `new Color(150,150,150)`/`(200,200,200)` background with `BOLD 10` axis labels (`:3277-…`, `:3375`, `:5992-5994`).
- No state design: before auto-analysis the tables are empty and a hint is drawn only inside chart panels (`:3298-3308`).

### 1.6 Detached candidates (`AnalysisFrame`)

- `AnalysisFrame.java:91-107` uses the same bold 14 px cells and centred columns. Columns: `Sort, Coord, Lcb, WinRate, Visits, Percents, Policy` (+ `ScoreLead, ScoreStdev` for KataGo) (`:720-733`, `:883-894`). Colour-coded backgrounds are duplicated from the main table renderer (`:558-665`). Bottom checkboxes toggle list/graph/next/mouse-follow (`:118-188`).

### 1.7 Comment and board overlays (context only)

- Comment pane: `LizzieFrame.java:7480-7616` builds an HTML style from `commentFontColor` / `commentBackgroundColor` / `Config.frameFontSize`; the area variant wraps text by manual `JlabelSetText` (`:7543-7617`). Typography is theme-driven but unrelated to the data panels.
- Board suggestion overlay: `BoardRenderer.java:2119-2338` draws coloured circles with winrate / playouts / lead text; colour is hue-swept from red to cyan. Not re-designed here beyond keeping colour semantics aligned with §3 (verdict / accent) and font tokens.

### 1.8 Root causes

1. **No type scale or spacing system**: sizes are derived ad hoc (`height*0.24`, `menuHeight-4`, `BOLD 14`, `BOLD 10`), so hierarchy cannot exist.
2. **Data concatenation**: deltas, units, qualifiers and priorities live inside formatted strings in the same 12 px cell; columns are too narrow to show them, so text clips (see `docs/screenshots/after.png`: header reads `计算…`, row 0 is `10.0(...)`).
3. **Colour is the only carrier**: 6 whole-row fills for verdict, blue text for selection, coloured threshold text in HawkEye; no text/shape redundancy; several colours are hard-coded and clash with the Refresh theme.
4. **No data provenance**: provisional (last-move fallback) values, duplicated played-move rows, shares diluted by synthetic rows, and a chart whose axis meaning changes per ply.
5. **No state model**: blank tables, fake `0.0`, `#  ` placeholders; no distinction between "engine offline", "waiting", "no analysis", "play mode".
6. **Fixed geometry**: chart/tree only look right in a large panel; the current default left column (~170 px wide) is far below the graph's `largeEnough` threshold.

---

## 2. Design direction — "Jade Ink"

The board is the hero. Data panels are a calm instrument cluster: one dark jade-ink surface family embedded in the canvas, with a paper variant for detached windows so the existing FlatLaf chrome does not have to be re-themed.

**Three reading distances**

1. **Glance (1 s):** hero strip — who is ahead, by how much, what changed on the last move. Big numbers, one bar.
2. **Scan (3–10 s):** candidate cards, chart shape, tree path — a single accent marks the leading line; verdict colours appear only for losses; PV and secondary metrics sit on a quieter second line.
3. **Drill (on demand):** full PV, score stdev / policy / LCB, per-node hover readout, expanded HawkEye row, tooltip legend.

**Rules**

- One accent hue (jade) + one secondary data hue (amber for score lead) + a severity ramp (lime → magenta) that is *only* used for loss. No full-row rainbow, no saturated fills behind body text.
- Numbers are right-aligned / decimal-aligned; units (`%`, `目`) are smaller and quieter; deltas always carry a sign and an arrow (colour is never the only signal).
- Every panel has a header (title + count/status), a body, and a designed empty/loading/error state. No blank rectangles.
- No new dependencies; Java 8 source level (ECJ 3.38, `-source 8 -target 8`), Swing + Java2D only.
- Keep all existing engine/game semantics. Where the old code is inconsistent (score-lead sign, played-move duplication, share denominator), the spec calls it out as an explicit decision in §14 rather than silently "fixing" it.

---

## 3. Visual tokens

### 3.1 Colour roles

Two palettes map the same **semantic roles**. Embedded panels in the main workbench use **Jade Ink (dark)**. Detached data windows (`AnalysisFrame`, `MoveListFrame`, any new data dialog) use **Paper (light)** to sit on FlatLaf's light chrome. A component receives a `DataPalette`; it never reads colours from `Config` directly (the host injects theme overrides, see precedence below).

| Role | Jade Ink (dark) | Paper (light) | Usage |
| --- | --- | --- | --- |
| `bg.base` | `#0B1A20` | `#F5F8FA` | panel canvas behind cards |
| `bg.surface` | `#0F2229` | `#FFFFFF` | card / row surface |
| `bg.raised` | `#163039` | `#FFFFFF` | hover base, popover, pills |
| `line.hairline` | `rgba(255,255,255,0.08)` | `#E1EAEE` | separators, row rules |
| `line.strong` | `rgba(255,255,255,0.16)` | `#C5D3D9` | control borders, bar track border |
| `text.primary` | `#EAF3F4` | `#1A2A33` | coordinates, hero values, titles |
| `text.secondary` | `#A7BCC1` | `#526A75` | PV, labels, captions |
| `text.tertiary` | `#8AA4AB` | `#5C737C` | units, rank, axis ticks, metadata |
| `text.disabled` | `#5F777E` | `#94A6AD` | disabled actions, placeholders |
| `accent` | `#2DD4BF` | `#0F766E` | leading/series winrate, best marker, focus accent |
| `accent.strong` | `#5EEAD4` | `#0D9488` | current path, active hover, focus ring |
| `accent.wash` | `rgba(45,212,191,0.14)` | `#E4F4F1` | selected-row fill, best badge bg |
| `accent.rail` | `#2DD4BF` | `#0F766E` | 3 px best/selected rail |
| `lead` | `#FBBF24` | `#B45309` | score-lead series + lead text |
| `lead.wash` | `rgba(251,191,36,0.12)` | `#FEF3C7` | lead chips |
| `series.winrate` | `#2DD4BF` | `#0F766E` | chart winrate line |
| `series.lead` | `#FBBF24` | `#B45309` | chart score-lead line |
| `series.missed` | `#8AA4AB` (dotted) | `#5C737C` | unanalysed/unknown segments |
| `played` | `#93C5FD` | `#1D4ED8` | `实际` badge / played marker (never red/green) |
| `verdict.1` | `#A3E635` | `#4D7C0F` | loss `<= -1` (or score loss `<= -0.5`) |
| `verdict.2` | `#FACC15` | `#A16207` | loss `<= -3` (`<= -1.5`) |
| `verdict.3` | `#FB923C` | `#C2410C` | loss `<= -6` (`<= -3`) |
| `verdict.4` | `#F87171` | `#B91C1C` | loss `<= -12` (`<= -6`) |
| `verdict.5` | `#E879F9` | `#A21CAF` | loss `<= -24` (`<= -12`) |
| `stone.black` | `#0A1114` + 1 px `rgba(255,255,255,0.42)` ring | `#11181C` | black stone swatch |
| `stone.white` | `#F1F5F4` + 1 px `#B9C7CB` ring | `#F8FAF9` + 1 px `#B9C7CB` | white stone swatch |
| `bar.track` | `#E8EEEF` | `#E8EEEF` | porcelain winrate bar track |
| `bar.black` | `#0A1114` | `#11181C` | black share of winrate bar |
| `bar.white` | `#F8FAF9` | `#FFFFFF` | white share of winrate bar |
| `state.success` | `#34D399` | `#047857` | "ready" dot |
| `state.warning` | `#FBBF24` | `#B45309` | provisional / stale |
| `state.danger` | `#F87171` | `#B91C1C` | error |
| `state.info` | `#93C5FD` | `#1D4ED8` | hints |
| `hover` | `rgba(255,255,255,0.055)` | `rgba(15,23,42,0.045)` | row hover / chart hover band |
| `selected` | `rgba(45,212,191,0.12)` | `#E4F4F1` | selected row fill |
| `focus` | `#5EEAD4` | `#0F766E` | 2 px focus ring |
| `skeleton` | `#163039` → shimmer `#22434B` | `#E9EFF2` → `#F7FAFB` | loading rows |

**Contrast (WCAG 2.1, computed):** Jade Ink on `bg.base / bg.surface / bg.raised`: `text.primary` 15.8 / 14.5 / 12.3; `text.secondary` 9.0 / 8.3 / 7.0; `text.tertiary` 6.8 / 6.2 / 5.3; `accent` 9.5 / 8.8 / 7.4; `lead` 10.6 / 9.8 / 8.3; `verdict.1..5` ≥ 5.0 on all three (worst 5.0 for `verdict.4` on raised). Paper on `#FFFFFF / #F5F8FA`: `text.primary` 14.8 / 13.8; `text.secondary` 5.7 / 5.4; `text.tertiary` 5.0 / 4.7; `accent` 5.5 / 5.1; `lead` 5.0 / 4.7; verdicts 4.9–6.5. **Rule:** ≥ 11 px text always uses `text.primary/secondary` or a verdict on its base surface; `text.tertiary` is allowed for 10 px metadata only on `bg.base`/`bg.surface` (not on `bg.raised` in dark, where it is 5.3). Non-text UI (bars, rails, dots) ≥ 3:1.

**Theme precedence (must preserve theme switching):**

1. Explicit user/theme colours continue to win: `Lizzie.config.winrateLineColor` → `series.winrate`; `scoreMeanLineColor` → `series.lead`; `winrateMissLineColor` → `series.missed`; `blunderBarColor` → blunder columns; `blunderNodeColors` + `blunderWinrateThresholds` → tree/row verdicts. `Theme`'s Refresh defaults are already jade `rgb(45,212,191)`, amber `rgb(251,191,36)`, lavender miss `rgb(167,139,250)`; they equal or closely match the tokens above.
2. `DataTheme.forcePalette(...)` exists for a future fully custom theme; when the palette is forced, config colours are ignored.
3. The new tokens only supply defaults, empty/loading states, chrome, and series that had no theme key before.
4. For the legacy table's 6-band thresholds, `Verdicts` reads `Config.winLossThreshold1..5` / `scoreLossThreshold1..5` at runtime (never hard-code −1/−3/−6/−12/−24) and maps band 1→`verdict.1` … band 5→`verdict.5`; "no loss" bands map to `accent` for the best row and no colour for other rows. This preserves the user's configurable thresholds.

### 3.2 Typography

**Families**

- `DataFonts.ui`: `Lizzie.config.uiFontName` if non-null and not the placeholder "Lizzie Default"/"Lizzie默认", else `Config.sysDefaultFontName` (logical `Dialog`). This keeps CJK/KR/JP coverage and the user's font setting.
- `DataFonts.num`: same family, `Font.BOLD` (coordinates, winrate, visits). Do not use the bundled `OpenSans-Semibold.ttf` for mixed CJK strings (physical fonts created with `Font.createFont` do not get Java logical-font fallback); it may only be used for verified ASCII-only numeric runs as a later polish. `SourceCodePro` is not needed.
- `DataFonts.mono` (optional, P4): for the PV coordinate string only when locale fonts permit; default to `ui` so CJK-adjacent text never shows tofu.
- Cache every `Font` in an `EnumMap<FontKey, Font>`; **never** construct a `Font` inside `paintComponent` (the old code does this dozens of times per frame in `WinrateGraph`/`MoveListFrame`).

**Ramp (logical px at 100 %; scale in §3.3)**

| Token | Size / weight | Line-height | Used for |
| --- | --- | --- | --- |
| `hero` | 28 bold | 32 | Black%/White% hero values |
| `metric` | 20 bold | 24 | HawkEye summary values, large chart readout value |
| `dataStrong` | 15 bold | 20 | candidate coordinate, candidate winrate, lead value in hero, selected-move value |
| `data` | 13 semibold | 18 | dense table numbers (HawkEye, AnalysisFrame), tree hover readout |
| `body` | 12 regular | 17 | PV text, HawkEye move name, comment body base |
| `label` | 12 semibold | 16 | panel titles, section headings, chart readout label |
| `caption` | 11 regular | 15 | units, metadata, tooltips, empty-state body |
| `micro` | 10 semibold, tracking +0.4 px | 14 | table header rail, overline labels ("CANDIDATES"), axis ticks, badges |

- Letter-spacing is not available through `Font`; implement `DataPainting.drawTracked(g, text, x, y, tracking)` for `micro` overlines only.
- Weights: use `Font.PLAIN` for body/caption and `Font.BOLD` for numeric/semibold roles. Do not make everything bold (the old HawkEye table bolds all 14 px cells; that is the main reason nothing stands out).
- **Units are separate runs:** `99.1` at `dataStrong` + `%` at `caption` `text.tertiary`, 2 px gap, baseline-aligned. Same for `目`, `k`, `x`. Never `99.1(%)`, never `+2.4目` in the same weight.
- **Numeric alignment:** decimal-align numeric columns by splitting on the decimal point (`DataPainting.drawDecimalAligned`) or right-align at least; never centre numbers. Coordinates are left-aligned, use `Font.BOLD` and a slightly wider tracking.
- **Truncation:** `DataPainting.ellipsize(text, fontMetrics, maxWidth)` appends `…`; no mid-glyph clipping. Tooltips show the full PV / full text.
- **Scale:** `fontScale = clamp(Config.frameFontSize / 12.0, 0.9, 1.3)`; `dpiScale = Config.isScaled ? max(1, Lizzie.javaScaleFactor) : 1`; `px(base) = max(10, round(base * fontScale * dpiScale))` for fonts and spacing tokens. Row heights in §3.3 are logical; `CandidateLayout` uses `metrics.scale`. If the host already paints in a scaled `Graphics2D`, pass `scale = 1` to avoid double scaling.
- **CJK:** labels come from `Lizzie.resourceBundle`; never compute button/column widths from English-only strings; measure the actual glyphs with `FontMetrics` and let layouts flex.

### 3.3 Spacing, shape, elevation, motion

**Spacing scale (logical px):** `0, 2, 4, 6, 8, 10, 12, 16, 20, 24, 32, 40`. Panels use 12 px inner padding; gaps 8/12; list rows separated by a 1 px hairline inset 12 px.

**Shape:** radius `r4 = 4` (badges, swatches), `r8 = 8` (rows, cards), `r12 = 12` (panel cards, popovers), `999` (pills, share bar). Border 1 px hairline (device-pixel-snapped via `DataPainting.hairline(g, x1,y1,x2,y2)` using an integer offset). Elevation is flat: dark cards are separated by surface step + hairline; no drop shadows inside custom-painted data panels (cheap and crisp). Popovers may use a 1 px border + `rgba(0,0,0,0.35)` outer shadow.

**Component metrics (regular / compact / wide):**

| Token | Compact `< 300 px` | Regular `300–459 px` | Wide `>= 460 px` |
| --- | --- | --- | --- |
| panel padding | 8 | 12 | 16 |
| panel header height | 28 | 32 | 36 |
| candidate row height | 38 | 46 | 50 |
| candidate PV line | omitted if width < 240, else 1 line | 1 line | 1 line |
| candidate rank gutter | 22 | 26 | 30 |
| hero strip height | 64 | 92 | 104 |
| chart min height | 84 | 128 | 160 |
| tree row step (`YSPACING`) | 20 | 24 | 26 |
| tree lane width (`XSPACING`) | 36 | 56 | 60 |
| touch / click target | ≥ 28 | ≥ 32 | ≥ 32 |
| table dense row (HawkEye) | 34 | 38 | 40 |

Breakpoints are decided by the component's **own** width (`getWidth()`), not the window's, so panels work in any shell.

**Motion:** `fast = 120 ms`, `base = 180 ms`, `easeOutCubic`; hover fills fade 0→1 over `fast`; selection rail fades `fast`; chart crosshair appears instantly with a 120 ms fade; tooltip appears after 250 ms, disappears on exit (keep `ToolTipManager` 450 ms for system tooltips or use the custom readout for charts). **Do not** animate numeric values (count-ups) or continuously repaint a sparkline; the main loop already calls `refresh()` frequently. Winrate graph updates are throttled to 200 ms (`LizzieFrame.java:6029-6057`) and the legacy table timer is 100 ms (`:854-856`); new components must not add timers beyond hover fades. Respect `-Dlizzie.refresh.reduceMotion=true` (same property as `RefreshMotion`): skip fades/shimmer → static skeleton. Java2D hints: `KEY_ANTIALIASING=ON`, `KEY_TEXT_ANTIALIASING=ON` (LCD off on translucent surfaces), `KEY_STROKE_CONTROL=PURE`, `KEY_RENDERING=QUALITY` for lines; restore strokes with try/finally; never rely on mutable default stroke after `setStroke`.

**Icons (Path2D, no assets):** `chevronRight/Down` 8×8, `playTriangle` 8×8 (actual move), `diamond` 7×7 (fork), `commentBubble` 10×10, `warningTriangle` 12×12, `check` 10×10, `clock` 10×10 (provisional), `arrowUp/Down` 8×8. Stroke 1.5 px, round caps; tinted by the adjacent text colour.

### 3.4 Shared painting helpers (`DataPainting`)

```java
static Graphics2D prepare(Graphics g, DataPalette p)      // hints + copy
static void fillRound(Graphics2D g, int x, int y, int w, int h, int r, Color c)
static void strokeRound(Graphics2D g, int x, int y, int w, int h, int r, Color c, float wpx)
static void hairline(Graphics2D g, int x1, int y1, int x2, int y2, Color c) // y+0.5 snap
static int  text(Graphics2D g, String s, Font f, Color c, int x, int y)     // baseline; returns advance
static int  textRight(Graphics2D g, String s, Font f, Color c, int right, int baseline)
static int  textEllipsized(Graphics2D g, String s, Font f, Color c, int x, int baseline, int maxW)
static int  drawDecimalAligned(Graphics2D g, String number, String unit, Font numFont, Color numC,
                               Font unitFont, Color unitC, int right, int baseline)
static void numberedBadge(Graphics2D g, int x, int baseline, String text, Font f, Color fg, Color bg, int h)
static void tracked(Graphics2D g, String s, Font f, Color c, int x, int y, float tracking)
static void pill(Graphics2D g, int x, int y, int w, int h, Color fill, Color border)
static void focusRing(Graphics2D g, int x, int y, int w, int h, int r, Color c)
static void stone(Graphics2D g, int cx, int cy, int r, boolean black, DataPalette p)
```

All badge widths are measured, never fixed; `DataPainting` returns the advance so layouts can chain.

---

## 4. Data model and view models

All new model classes live in `featurecat.lizzie.ui.data.model` and are **immutable value objects**, built once per snapshot on the EDT (or built on a worker thread from a snapshot and published via `SwingUtilities.invokeLater`). No component may mutate `MoveData`, `BoardData`, `NodeInfo`, or `BoardHistoryNode`.

### 4.1 `CandidateView` and `CandidateListModel`

```java
final class CandidateView {
  final int rank;              // 0 = synthetic/no rank; else order + 1 (parity with old "序号")
  final int order;             // MoveData.order, -100 for "not in engine list"
  final int engineIndex;       // index in bestMoves (number-key shortcut mapping) or -1
  final int x, y; final boolean pass; final String coord; // Board.convertCoordinatesToName
  final double winrate;        // side-to-move winrate, as stored (0..100)
  final double winrateShown;   // config.winrateAlwaysBlack applied (old table formula)
  final int visits;
  final double share;          // 0..1, over engine bestMoves only; -1 if unknown
  final double scoreShown;     // NaN if no score data
  final double leadShown;      // same value as scoreShown for the candidate rows; named for clarity
  final boolean hasScore;
  final double winrateDelta;   // winrate - bestWinrate for played rows, else NaN
  final double leadDelta;      // scoreMean - bestScoreMean for played rows, else NaN
  final List<String> pv;       // MoveData.variation (may be empty); never null
  final double lcb, policy, stdev; // NaN when not provided
  final boolean best;          // engineIndex == 0 (engine rows only)
  final boolean played;        // coordinate matches next node's lastMove
  final boolean synthetic;     // played move not present in bestMoves (order == -100)
  final int verdict;           // 0..5, computed by Verdicts (0 = no loss / not played)
}
enum DataState { READY, ANALYZING, NO_ENGINE, NO_DATA, PLAY_MODE, ERROR }
final class CandidateListModel {
  final long generation;       // monotonically increasing snapshot id
  final int moveNumber;        // history move number the snapshot belongs to
  final List<CandidateView> rows;
  final int totalVisits;       // sum over engine rows only
  final int engineRowCount;
  final DataState state;
  final String errorDetail;    // nullable
  final boolean scoreColumnHidden; // legacy "score hidden for non-Kata" setting, if kept
}
```

**Build rules (`CandidateListBuilder.build(CandidateListModel.Input)`)** — the input is a small plain struct filled by the host, so the builder is unit-testable without `Lizzie`:

1. **State:** `PLAY_MODE` if `Lizzie.frame.isInPlayMode()`; `NO_ENGINE` if `Lizzie.leelaz == null || EngineManager.isEmpty` or engine not loaded; otherwise if `bestMoves == null || bestMoves.isEmpty()` → `ANALYZING` when pondering/analysis is active, else `NO_DATA`; `READY` otherwise. Exceptions while building → `ERROR` with the message; the host may keep the previous `READY` snapshot and surface a `stale` flag instead (recommended).
2. **Engine rows:** `data2 = bestMoves` in engine order, max `20` rows (keep the legacy cap; make it `Config`-overridable later). `engineRowCount = min(20, bestMoves.size() - hidden?)`; `totalVisits = Σ bestMoves[i].playouts` over **all** engine rows (the 20-row display cap should not distort share; if that differs from old behaviour, decide in §14).
3. **Played move merge:** find `next = currentHistoryNode.next()`; if `next.data.lastMove` present, convert to coord. If that coordinate exists among engine rows → set `played = true` on that single row and compute `winrateDelta = move.winrate - data2.get(0).winrate`, `leadDelta = move.scoreMean - data2.get(0).scoreMean` (old formula; note `winrateAlwaysBlack` did **not** affect the delta; keep parity). **Do not** insert a duplicate. If it is absent from engine rows and `next.data.bestMoves` is non-empty, create one synthetic `CandidateView` (`synthetic = true`, `rank = 0`, `played = true`, `order = -100`, `engineIndex = -1`, `winrate = 100 - next.data.winrate`, `score = -next.data.scoreMean`, `visits = next.data.playouts`, PV = empty) and place it at index 0; it is excluded from `totalVisits`. This is the deliberate fix for `LizzieFrame.java:9910-9941`; see D3 in §14.
   - **One parity subtlety:** when the played coordinate is already an engine row and `next.data.getPlayouts() > move.playouts`, the old code inserted a *copy* carrying the next-node values at index 0 and left the original row in place. The new builder must not duplicate; recommend keeping the single engine row with its own current-node values (the engine row is the ranking basis) and showing the next-node values only in context (HawkEye / board). If product wants the old "front copy" values, update that row's displayed winrate/visits in place from the next node when the playouts condition holds — pick one in D3 and freeze it in fixtures.
4. **Share:** `share = visits / totalVisits` (`0` when `totalVisits == 0`; `-1` for synthetic rows → render `—`). Clamp to `[0,1]`.
5. **Winrate shown:** copy the old table formula exactly (`LizzieFrame.java:10001-10005`): `winrateAlwaysBlack ? (history.isBlacksTurn() ? move.winrate : 100 - move.winrate) : move.winrate`.
6. **Score lead shown:** copy the old **table** formula (`:10012-10047`) verbatim into `CandidateDisplay.leadForTable(...)`, including the engine-game / genmove / `showKataGoScoreLeadWithKomi` / `winrateAlwaysBlack` branches. Do **not** unify with the hero formula in this pass (they differ; see D2). Put the formula in one tested helper so it can be unified later in one place.
7. **Rank:** `rank = order + 1` for engine rows (matches old `序号` and number-key label expectation); synthetic = 0. `engineIndex` is the array index used by `setMouseOverCoords`; they are equal when the engine order is dense, which is the normal case.
8. **PV:** `pv = move.variation == null ? emptyList : new ArrayList<>(move.variation)`; truncate for display, not in the model. `pvVisits` are kept in the model for a future per-PV-step tooltip (P2).
9. **Verdict (`Verdicts.forPlayed(...)`):** only for `played` rows (`isNextMove` in old code). Reproduce old threshold logic (`LizzieFrame.java:10162-10197`): loss band 5 if `wrDelta <= winLossThreshold5 || scoreDelta <= scoreLossThreshold5`, else band 4, 3, 2, 1; no band otherwise. Preserve `||` by default (`VerdictPolicy.EITHER`); expose `WORSE` (both must exceed the band) as a future, explicit opt-in (D4).
10. **Score data availability (`hasScore`):** old code lazily hides column 5 for non-KataGo via a 100 ms timer (`LizzieFrame.java:854-869`). New builder sets `hasScore = curData.isKataData || curData.isSaiData || engine is KataGo/Sai || EngineManager engine game with a Kata engine` matching `:5505-5515` and old column logic; if false → hero shows lead only when available, rows omit lead, no fake `0.0`. Non-Kata engines: table shows no lead column; keep the old `scoreColumnIsHidden` behaviour as a visual decision (D5).

**Snapshot/refresh contract**

- The host calls `CandidateListBuilder.build(input)` at most once per repaint trigger and caches by `(moveNumber, bestMoves identity/version, config generation, played coord)`. If the host cannot provide a version, rebuild on every `refresh()` but never inside `getRowCount()`-style getters.
- `DataSnapshot` should also carry `historyMoveNumber`, `enginePondering`, `engineLoaded`, `engineName`, `totalVisits`, `isKata` so the header can show status.
- Counts in headers: `rows.size()` + `Utils.getPlayoutsString(totalVisits)`; e.g. `候选着法` / `CANDIDATES` overline + `12 手 · 8.4k 计算`.

### 4.2 `PositionSummary`

```java
final class PositionSummary {
  final boolean valid, provisional;   // provisional = !validWinrate (old fallback to last move)
  final double blackWinrate, whiteWinrate; // 0..100; NaN when !available
  final double previousBlackWinrate;  // for the tick on the bar; NaN if unavailable
  final double lead;                  // display lead (old hero formula), NaN if unavailable
  final double stdev;                 // NaN if not shown
  final boolean deltaAvailable;       // validWinrate && validLastWinrate
  final double deltaWinratePp;        // old: 100 - lastWR - curWR
  final double deltaLead;             // old: (-lastScore) - curScore
  final int moveNumber;
  final boolean blackToPlay;
  final String extra;                 // colour-engine stage/komi or engine-game text; nullable
  final String lastMoveLabel;         // e.g. "Q16" / "Pass"; nullable
  final int lastMoveCandidateNo;      // 0 if unknown
}
```

- `blackWR = curData.blackToPlay ? curWR : 100 - curWR`, `whiteWR = 100 - blackWR` (`LizzieFrame.java:5464-5471`).
- `if (!validWinrate) { curWR = 100 - lastWR; curScore = -lastScore; }` (`:5460-5463`) → `provisional = true`. Never present provisional numbers at full emphasis: 70 % opacity + hollow/`clock` chip + caption.
- Lead: copy the **hero** formula (`:5516-5527`) into `CandidateDisplay.leadForHero(...)`: best candidate's `scoreMean`, adjusted by `blackToPlay` / `showKataGoScoreLeadWithKomi`; `(−stdev)` when `isThinkingMode() || isFourSubMode()` (`:5536-5537`); engine-game text and colour-engine `stage/komi` (`:5538-5555`) go into `extra`/metadata (never dropped).
- Deltas: `deltaWinratePp = 100 - lastWR - curWR`, `deltaLead = (-lastScore) - curScore` (`:5569-5570`), only when both valid; rendered as `↑ +1.8%` / `↓ −0.4%` etc. If no last-move candidate number, omit `(#  )` entirely.
- Data availability: if neither valid → `available = false`; hero shows `—` and the bar is a neutral 50/50 skeleton labelled `等待分析` (never fake `0.0%`).

### 4.3 Chart models

```java
final class GraphSeries {
  final int maxMove;                 // >= 50 (old floor), else based on data; >= 1
  final List<GraphPoint> points;     // in x order, index = moveNumber - 1
  final boolean hasWinrate, hasLead;
  final double maxScoreLead;         // old setMaxScoreLead result, floor config.initialMaxScoreLead
  final boolean engineGame, pkBoard;
  final int currentMove;
  final boolean largeEnough;         // optional; new layout uses breakpoints instead
}
final class GraphPoint {
  final int moveNumber; final boolean mainTrunk, fork, analyzed, current;
  final double winrate, blackWinrate, scoreMean, scoreDelta;
  final int verdict;   // 0..5 for the move played *at* this point (blunder strip/markers)
}
```

- Port the traversal from `WinrateGraph.draw` (`:95-128`, `:500-760`, `:980-1228`) — do not invent a new history walk; the old code knows about variations, `topOfVariation`, `lastOkMove` (missed analysis), engine-game special cases, `isPkBoard`. Extract it into `GraphSeriesBuilder.build(...)` and keep a test fixture comparing the produced `(moveNumber, y)` tuples against the old implementation for sample logs.
- `blackWinrate = data.blackToPlay ? data.winrate : 100 - data.winrate` is the **new canonical chart y**; see D1 for parity with the old mover-coloured line. If the product keeps the old semantics, use `winrate` raw and tint segments by mover (`pieceColor`), but label the axis "当前行棋方胜率" so it is honest.
- `maxScoreLead` = max `|scoreMean|` over the chain, floored at `Config.initialMaxScoreLead` (`:1383-1392`, `:1425-1427`); clamp to `convertScoreLead` (`:1377-1381`). The lead y is `mid - clamp(lead)/max * h/2`; keep this zero-centred mapping.
- `currentMove = currentHistoryNode.getData().moveNumber`; `fork = node.isCurTrunk()==false / numberOfChildren>1` for markers.
- The old `winrateGraph.mode == 1` disabled hover (`LizzieFrame.java:6429`); preserve by `setHoverEnabled(false)`.
- Cache: `WinrateChartPanel` keeps an offscreen `BufferedImage` keyed by `(w,h,series.generation,theme,hoverMove)` and repaints it on hover; matches the old 200 ms throttle in `LizzieFrame.drawWinratePane`.

### 4.4 Variation models

```java
final class VariationGraphView {
  final List<VariationNodeView> nodes;   // paint order: edges first, then nodes
  final List<VariationEdge> edges;       // {fromId, toId, lane, isMain, onCurrentPath}
  final int laneCount, rowCount;
  final int currentId;
}
final class VariationNodeView {
  final int id; final BoardHistoryNode ref; // identity for click; never dereference off-EDT
  final int moveNumber; final String coord; final boolean mainTrunk, current, hasComment, fork;
  final int verdict; final double blackWinrate; final double lead;
  final int lane, row;
}
```

- `VariationGraphBuilder` is a pure port of `VariationTree.drawTree`'s lane allocation (`VariationTree.java:44-347`) plus `getCurLane` (`:505-536`), but **no painting**. Build once per history version; publish an immutable view. `ref` is only used on the EDT in `onNodeChosen` → `Lizzie.board.moveToAnyPosition(ref)`.
- `maxVisibleLanes` default 3 including main (i.e. 2 variations); deeper siblings are counted on the parent node (`overflowCount`) and shown as a `+N` chip (§8).
- Old `VariationTreeBig` (simple mode, `shouldShowSimpleVariation()`) is covered by `fitAll = true` (use all lanes, no scrolling, no lane cap; same renderer).

### 4.5 HawkEye models

```java
final class HawkEyeInput {            // filled by bridge from MoveListFrame state
  List<NodeInfo> allNodes;            // main end or current branch, as old showBranch selection
  boolean mainEngine; boolean isKatago; boolean isBlackSelected, isWhiteSelected;
  Set<Integer> sortKeys;              // preserved sortnum / isOriginOrder
  double winrateThreshold, visitsThreshold, scoreThreshold;
  int moveRangeStart, moveRangeEnd;    // opening/middle/end/custom
  int currentMoveNumber; boolean topCurrentNode;
}
final class HawkEyeRowView {
  final int nodeId; final int moveNumber; final boolean black; final String coord;
  final int visits, previousVisits;
  final double winrate, bestWinrate, winrateLoss, score, bestScore, scoreLoss, accuracy;
  final boolean best; final int band;  // 0..5, same thresholds as old table foreground
  final List<String> pv;               // from node data bestMoves variation (if available)
  final String bestCoord;              // bestMoves.get(0).coordinate, if available
}
final class HawkEyeSummary {
  final int analyzedBlack, analyzedWhite, totalMoves;
  final double accuracyBlack, accuracyWhite, matchBlack, matchWhite; // existing computations
  final int countByBand[6]; final int bestMoveCount; final double avgWinLoss, avgScoreLoss;
  final boolean ready; final int progressAnalyzed, progressTotal;
}
```

- `HawkEyeBuilder` must reproduce old filtering (`MoveListFrame.java:7129-7172`), sorting (the full comparator at `:7256-...` — extract it rather than reimplement by memory), and summary numbers (`drawKeyPanel`/`drawLossPanel` sources). Keep `getWinrateDiff()`/`getScoreMeanDiff()` (`NodeInfo`) semantics: they return 0 for `isBest`; use those methods, not raw fields, for parity.
- `accuracy` = `percentsMatch`? No: in the old table, col 11 "Accuracy" maps to a computed accuracy value; read `getValueAt` for the exact mapping before implementation and keep it in the builder. `bestWinrate`/`bestScore` come from the node's best move candidate; copy the old mapping.
- A row's `band` matches the old foreground decision: `scoreLoss >= 1.5` → band 5 etc. (the old else-if ladder at `:6848-6872`). Reuse a single `Verdicts.forHawkEye(...)`.

---

## 5. Candidate list (`CandidateListPanel`)

**Class:** `featurecat.lizzie.ui.data.CandidateListPanel extends JComponent implements Scrollable`
**Replaces:** main-window `listTable`/`listScrollpane`; reused by `AnalysisFrame` in `Mode.ANALYSIS` (with extra metrics) and optionally by the new shell.

### 5.1 Anatomy

```
 Candidates overline (micro, tracking, text.tertiary)         [● Ready]  12 手 · 8.4k 计算
 ───────────────────────────────────────────────────────────────────────────────  hairline
  #   ● Q16  最佳                                       99.1%      12.3k · 47.2%
      Q16 D4 Q4 D16 C6 …                                           +2.4 目
  ───────────────────────────────────────────────────────────────────────────────  hairline inset
  #   ● D4  [实际] ↓−1.9                               97.2%       8.1k · 31.0%
      D4 Q16 Q4 …                                                  +2.4 目
  ───────────────────────────────────────────────────────────────────────────────
  ▪  C6  实际 · 未入选引擎候选                         97.8%      2.0k · —
      （无后续变化）
```

- **Header (32 px):** left: `候选着法` (`label`, text.primary) + `CANDIDATES` overline optional in wide; right: status dot (`state.success`/`state.warning`/`none`) + `N 手 · 8.4k 计算` (`caption`, text.tertiary). In `Mode.ANALYSIS` add engine label and a sort indicator only if the host passes a sort state (sorting itself is owned by the host; the main pane never sorts). No column header row: the hero strip already labels winrate vs lead, and each row is self-describing. If a header rail is desired for wide mode, show micro column labels `胜率`, `计算量 · 占比` right-aligned above the first row; keep it optional (`showColumnRail`).
- **Row grid** (regular, `rowH = 46`, padding 12; all x relative to row left; `rail` = 3 px; use `CandidateLayout`):

| Zone | x range | y | Content |
| --- | --- | --- | --- |
| rail | 0–3 | 6–rowH−6 | 3 px rounded rail: accent if `best`, verdict colour if `played && verdict>0`, transparent otherwise; selected adds accent ring around the row (not replacing rail) |
| rank | 12–36 | baseline 19 | `micro`/`data` 11 px right-aligned; best rank in accent; synthetic shows a `▪` / played icon instead of a number |
| stone | 42–52 | centre y=12.5 | 9–10 px stone swatch for side to move (`stone()`; black/white per `history.isBlacksTurn`) |
| coord | 58… | baseline 19 | `dataStrong` 15 px, text.primary; `Pass` for pass; letter-spacing +0.2 |
| badges | after coord + 8 | baseline 19 | `最佳` pill (accent wash / accent.strong text, 16 px high, r4) and/or `实际` pill (played wash / played text); sit inline before the delta |
| delta | before winrate, right-aligned block | baseline 18 | `↓ −1.9` (`data` 12 px, verdict colour) or `↑ +0.3` (accent) — only for `played` with finite delta and `rank != 1`; arrow + sign + one decimal; unit none |
| winrate | right 12, width ~64 | baseline 19 | `dataStrong` 15 px text.primary, right aligned; decimal-aligned inside its block; `%` caption text.tertiary; if `provisional` style → 70 % + clock icon before |
| PV | x=58 … `rightBlock.x − 12` | baseline 36 | `body` 11–12 px, text.secondary; coordinates joined by thin spaces; ellipsize; if PV empty → render a 1 px hairline or nothing (no placeholder noise) |
| visits/share | right 12 | baseline 36 | `caption` 10.5–11 px text.tertiary: `12.3k · 47.2%` (visits from `Utils.getPlayoutsString`, share 1 decimal); `—` when unknown |
| lead (wide only) | right 12, inside line 2 after visits/share | baseline 36 | `+2.4 目` in `lead` colour, `caption`/`data` 11 px; omitted when `!hasScore`; `—` when NaN |
| share bar | x=12 … width−12, height 2 | y=rowH−2 | track `rgba(255,255,255,0.05)` (paper `#EEF3F5`), fill accent (best, 80 %) / text.tertiary at 35 % (others); width = share × track; rounded 1 px. Hidden when share<0. |

- **Row height per breakpoint:** compact 38 (12 px padding; rank 22; coord 12.5–13 bold; winrate 13 bold; no PV line if width < 240; no visits/share numbers — keep the share bar; delta chip kept because it is a loss signal; badges `最佳` shown, `实际` reduced to a 6 px played dot + tooltip if width < 280). Regular 46 as above. Wide 50; lead value added; PV shows more characters.
- **Hit targets:** whole row is clickable (`rowAt(y)`); height ≥ 38; hover only on the row area. Do not make badges separate click targets.
- **Rows are not buttons:** no pressed depression; pressed state = 70 % selected wash.
- **Sheet/texture:** panel surface `bg.surface` with 12 px radius and 1 px `line.hairline` when floating in the canvas; list surface may be `bg.base` inside the card. Row separators are hairlines from x=12 to width−12, skipped after the last row.
- **Selected row (candidate preview):** `selected` wash fill + 1.5 px accent border (r8, inset 3 px) + rail; winrate stays text.primary (not blue); selection is keyed by **coordinate**, not row index.
- **Best row:** rail accent, rank accent, `最佳` badge; when the selected row is best, accent border + wash as well.
- **Played row:** left rail verdict colour, delta chip verdict colour, optional 8 % verdict wash across the row only for bands ≥ 3 (subtle; no more 50–120 alpha fills). If played and best → both badges, no delta.
- **Hover row:** `hover` fill; cursor default (it's a selectable row, not a hyperlink) or hand if the host wires preview on single click; keep default for parity.
- **Keyboard focus:** not focusable by default; all candidate interaction is mouse + the existing global 1–9 keys. If the new shell later wants arrow navigation, add it behind an explicit opt-in so `Input` key handling is not disturbed.

### 5.2 Paint order (pseudo-code)

```java
@Override protected void paintComponent(Graphics g0) {
  if (isOpaque()) { /* fill bg */ }
  Graphics2D g = DataPainting.prepare(g0, palette);
  try {
    paintCard(g);                                 // rounded surface + hairline
    int y = paintHeader(g, state);                // returns bodyTop
    if (state != READY) { paintState(g, state, bodyTop); return; }
    paintColumnRail(g, bodyTop);                  // optional, wide only
    g.clipRect(0, bodyTop, getWidth(), getHeight() - bodyTop);
    int first = Math.max(0, viewportY / layout.rowStride);
    for (int i = first; i < rows.size(); i++) {
      int rowY = bodyTop + i * layout.rowStride - viewportY;
      if (rowY > getHeight()) break;
      paintRow(g, rows.get(i), layout, rowY,
               visualState(i), i == hoverIndex, rows.get(i).coord.equals(selectedCoord));
    }
    paintScrollFade(g, bodyTop);                  // 12 px gradient at top/bottom when scrollable
    paintScrollbar(g);                            // optional slim 4 px custom thumb; prefer JScrollPane UI
  } finally { g.dispose(); }
}

private void paintRow(Graphics2D g, CandidateView v, CandidateLayout L, int y, RowVisual st, boolean hover, boolean selected) {
  if (hover || selected) DataPainting.fillRound(g, 4, y + 1, getWidth() - 8, L.rowH - 2, 8, selected ? pal.selected : pal.hover);
  paintRail(g, v, L, y);                  // best / verdict
  paintRank(g, v, L, y);
  paintStone(g, v, L, y);
  paintCoordAndBadges(g, v, L, y);        // coord + 最佳/实际 pills + delta
  paintWinrate(g, v, L, y);               // right block, decimal aligned, unit run
  if (!L.compact) { paintPv(g, v, L, y); paintMeta(g, v, L, y); }
  paintShareBar(g, v, L, y);
  if (selected) DataPainting.strokeRound(g, 4, y + 1, getWidth() - 8, L.rowH - 2, 8, pal.accent, 1.5f);
  if (st.focused) DataPainting.focusRing(...);
  if (y + L.rowH < getHeight()) DataPainting.hairline(g, 12, y + L.rowH - 1, getWidth() - 12, y + L.rowH - 1, pal.hairline);
}
```

`CandidateLayout` is computed in `layout(int width, DataMetrics m)` and cached; it exposes `rowH`, `rowStride = rowH + 1`, `rankX`, `coordX`, `winrateRight`, `pvRight`, `metaRight`, `rightBlockX`, `compact/wide` flags. No magic numbers in `paintRow`; all come from `CandidateLayout` + `DataMetrics`.

### 5.3 Interactions and parity

| Old behaviour | New component / bridge |
| --- | --- |
| Left click a row: preview/select that candidate; click again → deselect (`handleTableClick`, `LizzieFrame.java:9797-9827`) | `CandidateActions.onActivate(v)`: `LizzieFrame.handleCandidateClick(v.x, v.y)` — same logic as old (calls `boardRenderer.startNormalBoard()`, ignores pass, uses coordinate, updates `clickOrder`/`selectedorder`/`currentRow`, `mouseOverCoordinate`, `suggestionclick`, `isMouseOver`, `refresh()`). The copy currently reads `listTable.getValueAt(row, 1)`; the bridge passes `v.coord` directly. Clicking the same coordinate toggles off. |
| Right click toggles preview (`handleTableRightClick`, `:9829-9842`) | `onSecondary(v)` → `handleCandidateRightClick(v.x, v.y)`, same `selectedorder`/`suggestionclick` toggle. Pass ignored. |
| Mouse wheel while a candidate is selected navigates branches; otherwise scrolls (`:813-829`) | Bridge forwards wheel: if `clickOrder != -1` → existing `doBranch(±1)` + refresh; else let the `JScrollPane`/viewport scroll. Expose `setWheelNavigates(boolean)` from host. |
| Numeric keys 1–9 preview candidate by `bestMoves` array index (`Input`: `setMouseOverCoords`, `:9776-9795`) | Unchanged; `Input` stays untouched. Candidate rank labels use `order + 1`; tooltip "按 数字键快速预览" only when `order == engineIndex`. Component never consumes key events. |
| Board hover over a suggestion sets `suggestionclick`? / table highlight compares `suggestionclick` (`:10116-10120`) | Selection is **derived**: after each host refresh, bridge computes `selectedCoord = suggestionclick` if it is inside the board, and calls `panel.setSelectedCoord(coord)`. Row lookup is by coordinate; if the selected candidate drops out of the list, selection clears and the old `suggestionclick` is reset by existing logic. |
| `clickOrder`/`selectedorder`/`currentRow` are row indexes used elsewhere | Bridge recomputes these from the selected coordinate's current row index before/after refresh (`rowOf(coord)`); do not store them only inside the component. |
| `startNormalBoard()` on click | Keep exactly (old `handleTableClick` first line). |
| Hovering a candidate row in the old table does nothing | New: hover only highlights the row; optional P2: on hover set board marker preview via existing `isMouseOverSuggestions` mechanism. Do not enable by default (extra repaint cost while pondering). |
| Sorting/order | Main pane: engine order, unchanged. `AnalysisFrame`: existing sort order/`SuggestionInfoOrderSettings` drives the input list; the component paints provided order. |

**Bridge sketch**

```java
public final class CandidatePanelBridge {
  private final CandidateListPanel panel;
  private final Host host; // LizzieFrame or AnalysisFrame adapter
  public void refresh() {
    CandidateListModel model = CandidateListBuilder.build(host.input());
    panel.setModel(model);
    Coordinates sel = host.selectedSuggestion();          // suggestionclick if valid else null
    panel.setSelectedCoord(sel == null ? null : sel.name());
  }
  // CandidateActions implementation: onActivate/onSecondary -> host.handleCandidateClick/RightClick(coord)
}
```

The bridge is the only place that touches `Lizzie.frame.suggestionclick`, `selectedorder`, `clickOrder`, `currentRow`; the component stays testable with plain callbacks.

### 5.4 States

State body area is below the header, centred vertically in the remaining height (min 160 px):

| State | Trigger | Visual | Copy (new key → English default) |
| --- | --- | --- | --- |
| `ANALYZING` | engine loaded, pondering, no candidates yet | 3 skeleton rows: rank pill, 34×10 coord pill, 48×10 winrate pill, shimmer only if motion allowed; status dot warning/pulsing | `DataUI.candidates.analyzing` = "正在分析…" ; sub `DataUI.candidates.analyzingHint` = "首个候选将在首批计算后出现" |
| `NO_ENGINE` | `Lizzie.leelaz == null || EngineManager.isEmpty || !loaded` | 28 px outlined stone/board glyph (`text.tertiary`), title, 1-line hint | `DataUI.candidates.noEngine` = "尚未连接引擎"; `DataUI.candidates.noEngineHint` = "启动引擎后，候选着法会显示在这里" |
| `NO_DATA` | engine loaded, not pondering/has no candidates for this position | glyph + title + hint | `DataUI.candidates.empty` = "此局面暂无候选着法"; `DataUI.candidates.emptyHint` = "开始分析后将在此列出推荐着法" |
| `PLAY_MODE` | `Lizzie.frame.isInPlayMode()` | compact crescent/clock glyph; if the host hides the list pane in play mode, this state is never shown; otherwise | `DataUI.candidates.playMode` = "对弈进行中"; `DataUI.candidates.playModeHint` = "切换回分析模式查看候选着法" |
| `ERROR` | builder exception | warning icon `state.danger`, title, error detail (`caption`), optional "重试" only if `onRetry` wired | `DataUI.candidates.error` = "候选数据读取失败"; detail is `ex.getMessage()` or localized generic |
| `READY` + stale banner | previous snapshot kept while new one builds | 20 px warning strip at body top: `clock` + "数据更新中…" (no skeleton, rows dim by 15 %) | `DataUI.stale = "数据更新中…"` |

No numeric placeholders (`0.0`, `#  `) anywhere: unknown values render `—` or are omitted.

### 5.5 AnalysisFrame variant

- Reuse `CandidateListPanel` with `Mode.ANALYSIS`: same rows plus a toggleable "详细" (Details) affordance in the header (default off, persisted under `ui.data.analysisDetails`). When on, each row expands to 28 px extra showing `LCB`, `Policy`, `ScoreLead`, `ScoreStdev`, `Visits` — secondary `caption` metrics; PV gets a second line.
- Keep the existing bottom toggles (`列表 / 图表 / 显示实际下一手 / 鼠标悬停`; `AnalysisFrame.java:118-188`) in a new compact footer bar using FlatLaf checkboxes; `showBestMovesGraph` can mount `WinrateChartPanel` under the list when enabled.
- Window title / always-on-top / close handler / timer stay in `AnalysisFrame`; only the table block (`:91-107` + renderer) is replaced. Both `index == 1` (main) and `index == 2` (sub) instances use the same builder with `bestMoves2` as the source.
- The legacy model supports an arbitrary number of rows (no 20 cap); pass `cap = Integer.MAX_VALUE` for this mode.

---

## 6. Position summary bar (`PositionSummaryBar`)

**Replaces** the text-and-bar block drawn by `drawMoveStatistics` (`LizzieFrame.java:5383-5706`). It is always paired with `WinrateChartPanel` in the same card (summary on top, chart below) so the numbers and the plot share the same surface and time axis.

### 6.1 Anatomy (regular, ~340×92)

```
 ┌──────────────────────────────────────────────────────────────────┐
 │  ● 黑                                            99.1%          │  hero row 1: stone swatch + caption, value 28 bold
 │  ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▒░░░░░░░░░░░░░░░░░░░░░  │  porcelain bar 8 px, 2px tick at prev, notch at 50%
 │  ○ 白                                             0.9%          │  hero row 2
 │  第 42 手 · 黑方行棋    ↑ +1.8%   ↑ +0.6 目   领先 +13.9 目     │  meta + delta chips row
 └──────────────────────────────────────────────────────────────────┘
```

- **Header row (optional):** overline `局面` / `POSITION` + move number on the right; if the host already shows move number elsewhere, omit to save height.
- **Hero row 1 (Black):** left: 10 px stone swatch + `黑` (`caption` text.secondary); right: `99.1` `hero` (28 bold) + `%` caption, right aligned at padding 12. **Hero row 2 (White):** same with white stone and `白`. If `winrateAlwaysBlack == false` the two numbers are still always Black-left / White-right (old hero did this: `blackWR`/`whiteWR`); no perspective ambiguity. If only `validWinrate` is false, both use the provisional flag.
- **Bar** (full width, below the two values, 8 px high, 8 px vertical margin): rounded pill on a **porcelain track** (`bar.track`, 1 px `line.strong`) — left segment `bar.black` for `blackWR`, remainder `bar.white`. This makes literal stone colours readable on the dark ink surface and avoids the invisible-black-on-dark problem. A 2 px `lead`/amber tick at `previousBlackWinrate` (the previous move's Black winrate) when available; a 1 px notch at 50 %. Rounded ends; segment boundary rounded 2 px. Optional 120 ms width ease on value change (not on every ponder tick; only when the displayed 0.1-rounded value changes).
- **Meta row** (baseline 15 px below bar): left: `第 42 手 · 黑方行棋` (`caption`, text.secondary) — generates strings from new keys, uses existing move-number formatting; then delta chips: `↑ +1.8%` (winrate delta, colored by whether the side that moved gained; old `isGain = gain >= 0` → accent for gain, verdict.4 for loss) and `↑ +0.6 目` (lead delta, `lead` sign if positive, verdict.4 if negative); then lead value `领先 +13.9 目` with `lead` colour and `±0.9` stdev caption if present. On narrow width, lead/deltas wrap to a second meta line (bar height grows 16 px) rather than clipping.
- **Provisional state:** both hero values at 70 % opacity; a `clock` glyph + `沿用上一步` (`state.warning`) pill at the left of the meta row; `provisional` tooltip "此局面尚未计算，显示上一步的胜率/目差"; deltas hidden (old hides when invalid). The bar is 70 % opacity.
- **Unknown state:** no `validWinrate` and no `validLastWinrate`: hero values `—`, 50/50 skeleton bar in `bg.raised`, meta `等待分析`; never `0.0%`.
- **Extra engine info:** old line appended `stdev`, colour-engine `stage`, `komi`, engine-game text (`:5538-5555`). New: put `extra` at the end of the meta row (truncate with tooltip). Do not drop fields; if space is insufficient, it moves to the hero tooltip (`setToolTipText` HTML with all values).
- **Compact (< 300 px):** height 64; no `黑/白` labels, use only stone swatches inline before the hero values on one row: `● 99.1%   ○ 0.9%`; bar below; meta row shows only deltas (lead if wide enough). Hero size 22. Tooltip has the full set.
- **Paper palette:** same layout; `bar.track` `#E8EEEF`, stone swatches as defined.
- **No engine-game clock:** old `drawMoveStatistics` returns a byoyomi clock display in play mode (`:5386-5418`) — that is game HUD, not data; keep it in the play-mode HUD/board owner, not in `PositionSummaryBar`. If the host still shows the data column in play mode, the summary shows `PLAY_MODE` empty state.

### 6.2 Paint method

```java
@Override protected void paintComponent(Graphics g0) {
  Graphics2D g = DataPainting.prepare(g0, pal);
  int w = getWidth(), pad = m.panelPad;
  paintOverline(g, w);                         // optional
  paintHeroPair(g, summary, w, pad);           // two rows; compact = one row
  paintBar(g, summary, w, pad);                // porcelain track + black/white + prev tick + 50% notch
  paintMeta(g, summary, w, pad);               // hand + deltas + lead + extra, wrap as needed
  if (summary.provisional) paintProvisionalBadge(g, w, pad);
  if (summary.leadUnavailable) paintLeadUnknown(g, w, pad);
}
```

No strings are concatenated inside paint except final visual text from pre-formatted runs; use `DataFormatting.signed(double, decimals)` to produce `+1.8` / `−1.8` (true minus U+2212) and `DataFormatting.percent(...)`, `DataFormatting.points(...)` in one tested place.

---

## 7. Winrate / lead chart (`WinrateChartPanel`)

**Replaces** `WinrateGraph.draw` in the embedded pane. Keep `WinrateGraph` as a facade or delete after parity; the new panel may call a `GraphSeriesBuilder` that reuses the old traversal.

### 7.1 Anatomy (regular)

```
 ┌─────────────────────────────────────────────────────────────────────┐
 │  ● 黑胜率   ━━ 领先        [第 42 手  Q16 · 黑胜率 52.3% · 领先 +1.2]   │  legend left, readout right (fixed strip, 22 px)
 │ 100 ┤                                                              │
 │  75 ┤ ····························································  │  grid 25/50/75, 50% stronger
 │  50 ┤────────────────────────────────────────────────────────────  │  strong 50% line
 │  25 ┤ ····························································  │
 │   0 ┤▁▁▂▃▅▇█▇▆▅▃▂▁▁▂▃▅▆▇█▇▆▅▄▃▂▁▁▂▃▄▅▆▇█▇▆▅▄▃▂▁▁▂▃▄▅▆▇              │  jade area + line; amber lead around centre
 │     1   10   20   30   40   50   60   70   80   90  100            │  x ticks every round step
 └─────────────────────────────────────────────────────────────────────┘
```

- **Legend/readout strip** (top, 22 px): left: `● 黑胜率` (jade swatch + `caption`), `━ 领先` (amber) when `showScoreLeadLine`; right: the **fixed readout** for the hovered/current move: `第 42 手 · Q16 · 黑胜率 52.3% · 领先 +1.2` (`caption`, 11 px, text.secondary; values text.primary). When not hovering, show the current move. Long readout truncates **from the left**? No — ellipsize the move label first; keep values. The readout never overlaps the plot, so all the old label-nudging code (`WinrateGraph.java:1233-1368`) is removed. On hover, draw a 1 px crosshair at the hovered move and a 3.5 px dot with a 1.5 px surface ring on each series at that x; readout shows that move.
- **Plot geometry:** `Margins(left=30 or 0 compact, right=10, top=24, bottom=18)`. `plot = (left, top, w-left-right, h-top-bottom)`. Reject paint if `plot.w < 24 || plot.h < 24` (draw nothing / compact message). The strip counts as 24 top; heights below 110 hide the strip and show a tiny in-plot readout only on hover (tooltip fallback); below 84 show the 50 % line + a "面板过小" caption instead.
- **X mapping:** `x(m) = plot.x + (m - 1) / (double) maxMove * plot.w`, `maxMove = max(50, lastMoveNumber - 1, topOfVariation depth as old)`; old used `movenum = moveNumber - 1` and `numMoves` (`:116-120`, `:109-114`). Keep 2 % right padding by reducing plot width by `0.02*w` (old `:120`). Hit test inverse: `m = round((x - plot.x) / plot.w * maxMove) + 1`; clamp `[1, maxMove]`; outside plot → -1. Provide `int moveNumber(int x, int y)` with the old signature semantics (component-local coordinates) so `LizzieFrame` callers can pass `x - grx, y - gry` unchanged; or expose `GraphGeometry` to the bridge.
- **Y mapping:** winrate `y(p) = plot.y + plot.h * (1 - clamp(p,0,100)/100)`; lead `y(s) = plot.y + plot.h/2 - clamp(s, -M, M)/M * plot.h/2`. `M = series.maxScoreLead`. If `hasLead == false` (no Kata/score data or `showScoreLeadLine == false`) the lead layer is skipped and the amber legend hidden; if `showWinrateLine == false` (old flag), only lead is drawn; if both off → empty state "未选择显示曲线" (or host hides).
- **Grid:** y at 25/50/75 if `Lizzie.frame.winRateGridLines` is 3 (keep configurable; compute `i*100/(grid+1)` as old `:81-86`); `line.hairline` for 25/75, `line.strong` at 50; no white dashes. X grid: none (ticks below only), or ultra-faint vertical lines at ticks in wide mode (`alpha 0.04`). Y labels `100`, `50`, `0` at left 30 px gutter, `micro` text.tertiary, right-aligned to `plot.x - 8`; on compact (left margin 0) hide y labels and rely on readout + 50% line.
- **Winrate series:** area fill under the curve: vertical gradient from `rgba(accent, 0.20)` at the top to `rgba(accent, 0.02)` at plot bottom, clipped to the plot; line = 2 px (scale-aware, >= 1.7) jade, round joins/caps; missed/unknown segments (`lastNodeOk == false`, old `winrateMissLineColor` usage at `:521-523`) = 1.5 px dotted `series.missed` (custom pattern `{1, 3}` round cap) or theme `winrateMissLineColor` when explicitly set. Discontinuities: do not connect across unknown data unless old did; keep old's `lastOkMove` logic.
- **Lead series:** 1.5 px amber (`lead`), 0.9 alpha, no fill; a faint dotted zero line at plot mid only when lead is the only series; when both, the 50 % line doubles as the zero reference (state in legend tooltip). Add small right-edge endpoint labels only if they do not collide (`+1.2` amber at current point); otherwise the readout covers it. Labels are 11 px `data`/`caption`, never 14–16 bold over the plot.
- **Current-move marker:** 1 px vertical `accent` at `x(current)` with 35 % alpha across the plot; a pill above the x-axis? Put the move number at the bottom tick in `accent` text; endpoint dot 3.5 px with 1.5 px `bg.surface` ring.
- **Verdict / blunder strip:** when `showBlunderBar`, draw per-move columns **below the x-axis** (a 5 px strip inside the bottom margin) or as 2 px-wide columns behind the area from the bottom with `verdict` colour at 22 % alpha (old filled from bottom; new is quieter). Severity uses the same `Verdicts` mapping as the tree (`blunderNodeColors`/thresholds), so the chart, tree, and candidate rows agree. A tiny legend swatch row (five verdict chips) appears in the chart footer/legend on hover of the strip or in the `?` tooltip. No flat `blunderBarColor` bar unless a custom theme overrides it.
- **Fork markers:** for points where the history branches (`numberOfChildren > 1` or not main trunk), draw a 5 px diamond on the x-axis in `text.tertiary`/`accent` when current branch; tooltip "此处有 N 个分支". This is new, small, and helps explain the tree.
- **Interaction parity:** hover → `onHoverMove(int moveNumber)` → bridge mirrors old `processMouseMoveOnWinrateGraph` (`LizzieFrame.java:6428-6464`): find node by walking from the current node, set `winrateGraph.setMouseOverNode`, set `redrawWinratePaneOnly`/`refreshWinratePane`, `repaint()` (the new panel handles its own hover repaint; the old node-walk can remain in the bridge). Click → old `onClickedWinrateOnly`/`onClicked` call `Lizzie.board.goToMoveNumberBeyondBranch(moveNumber)` (`:6086`, `:6178`); the panel exposes `onMoveChosen(moveNumber)` and the bridge calls the existing method, guarded by `canGoAfterload`, `isPlayingAgainstLeelaz`, `showWinrateGraph`, `config.showMouseOverWinrateGraph` exactly as before. Hover disabled when `winrateGraph.mode == 1` or `!config.showMouseOverWinrateGraph`. Mouse cursor: hand only when clickable (`canGoAfterload` etc.).
- **States:** `ANALYZING/NO_ENGINE/NO_DATA` → draw the plot frame (grid + 50 % line at 50 % alpha for empty/loading; none for no-engine) and a centred caption: `尚无分析数据` / `等待分析…`; if engine offline: `未连接引擎`. `PLAY_MODE`: if host shows it, a flat "对弈中" placeholder. `ERROR`: `state.danger` caption. Never draw a misleading rising line from fake zeros.
- **Caching & performance:** cache a `BufferedImage` of the static plot (surface, grid, area, line, labels) keyed by `(w, h, generation, palette)`; repaint only the hover overlay/readout directly. `Graphics2D` disposable in `finally`. No allocations of `Font`/`Color`/`BasicStroke` per frame (static final strokes per palette/width). The old implementation recomputes and redraws the whole graph every 200 ms; the new one should do the same work only when data changes and only redraw the cursor on hover.
- Keep `winrateGraph.clearParames()`/`setMouseOverNode`/`clearMouseOverNode`/`mode` API surface by either retaining `WinrateGraph` as a data holder or adding equivalent methods on the new panel; `LizzieFrame` call sites are listed in §13.
- **Dark/paper:** in Jade Ink the chart surface is `bg.surface` inside the canvas; in paper it's a white card with a `#E1EAEE` hairline. The old theme override `winrateLineColor` (jade) remains default; never use pure `Color.WHITE`/`Color.BLACK` for axes/data.

---

## 8. Variation tree (`VariationTimeline`)

**Replaces** `VariationTree` painting (and `VariationTreeBig` in simple mode); keeps the pane-level click/right-click/wheel handlers and `moveToAnyPosition` jump.

### 8.1 Anatomy

```
 棋谱  42 手 · 3 分支                                           [当前 42]      ← header 32 px; "当前" chip optional
 ───────────────────────────────────────────────────────────────────────
  40  ●───┐                                                              │  main trunk: 2px solid line.strong→accent for current path
  41  ●   │   ← move-number gutter, right-aligned 11px (current = accent, else text.tertiary)
  42  ◉   │                                                              │  current: 16px halo/ring accent.strong + 9px fill (verdict or accent)
  43  ◉   └──○ 41?                                                       │  variation lane 1, elbow connector
            ● 42                                                         │  lane 2 (max 3 lanes incl. main); deeper lanes => +N chip
            ◆ 43  (comment badge)                                        │  comment = 3px outer ring; fork = diamond; verdict = node fill
 ───────────────────────────────────────────────────────────────────────
```

Wait — move numbers must not be placed at a shared y across lanes if they differ. Layout: each lane has its own 24 px label slot immediately left of its node: `laneWidth = 56`, node at `x = padLeft + lane*laneWidth + 22`; label right-aligned to `nodeX - 8`; so a variation lane at row 41 shows `41` next to its own node. Main lane: label at `padLeft..padLeft+14`, node at `padLeft+22`.

- **Vertical rail:** node position `y = top + (row - firstVisibleRow) * YSPACING`; `YSPACING = 24` (20 compact, 26 wide); nodes 13 px (`DOT_DIAM`), rows every 24 px. The root is a 13 px rounded square with a 5 px inner dot, labelled `0`/`开始` (`caption`).
- **Edges:** main-trunk edge = 2 px `line.strong` (or `text.secondary` at 40 %), variation edge = 1.5 px `line.strong` at 60 %; the unique path root→current is drawn in 2 px `accent` (jade) so the user can see the active line; branch elbows are rounded 4 px (`Path2D` quadratic). Edges are drawn before nodes.
- **Node fill = verdict** from the existing `getBlunderNodeColor` semantics (band 0 → no verdict: fill `bg.raised`, 1.5 px `line.strong` ring). Verdict bands use the palette mapping; if theme gives explicit `blunderNodeColors`, use those (override). Avoid the old white dots with black centre on white/black states; keep the 5 px centre dot only for the current node (accent.strong or surface).
- **Current node:** 20 px halo ring (2 px `accent.strong`, 35 % alpha fill), 13 px node filled with verdict colour or `accent`; centre dot `bg.surface` 4 px; move number label in `accent.strong` bold; automatically scroll into view (`scrollRectToVisible` with 16 px inset) when the current node changes and is outside the viewport; do not jump if already visible. A small `当前` chip in the header mirrors the current move number.
- **Comment nodes:** 3 px outer ring in `commentNodeColor` (theme; default jade `#5EEAD4`) around the node, or a 9 px comment-bubble glyph in the label gutter when the ring would clash with the current halo. Tooltip shows first 60 chars of the comment. Option `showCommentNodeColor` respected.
- **Fork/branch count:** parent nodes with >1 children show a small `+N` chip (`caption` 10 px, `bg.raised`, `line.strong` border, 16 px high) to the right of the node, or after the last visible lane: e.g. `+2`. Clicking the chip opens a popover listing hidden variations (`第 12 手 · Q16`, `第 18 手 · D4`, …); choosing one scrolls/reveals that lane (temporarily `maxVisibleLanes` increases) or jumps to that branch's first node. If popover is too much for P2, the chip can simply be a non-interactive count with the tooltip "还有 N 个分支（在棋谱树中滚动查看）" **only if** the hidden branches remain reachable elsewhere; better to implement click → jump to first hidden variation node so no variation becomes unreachable.
- **Lane cap & overflow:** `maxVisibleLanes` default 3 (main + 2). If the model has more lanes, the last visible lane shows the `+N` chip; the horizontal scrollbar is removed for <= 3 lanes and appears only in `fitAll` mode (old `VariationTreeBig`/`shouldShowSimpleVariation`) if needed. This removes the old `XSPACING=20` horizontal-scroll maze.
- **Scrolling/panes:** `VariationTimeline extends JComponent implements Scrollable` with `getPreferredSize = (padLeft + lanes*laneWidth + padRight, padTop + rowCount*YSPACING + padBottom)`; placed in the existing `varTreeScrollPane` (or new `JScrollPane`). Hide the horizontal scrollbar unless needed; the vertical scrollbar uses the Refresh slim style. Because rows are virtualized (paint only `firstVisible..lastVisible`), a 300-move game stays cheap; no offscreen full-tree image on a background thread is needed. If the host still uses the old async `renderVarTree` path, the component can keep an offscreen cache keyed by `view.generation`; do not call Swing from the worker.
- **Hover:** highlight the hovered node (10 % accent ring), show a lightweight tooltip/readout (system tooltip is fine, 450 ms is too slow for a chart; custom overlay after 180 ms or a bottom readout strip): `第 42 手 Q16 · 黑 · 黑胜率 52.3% · 领先 +1.2`. For performance, compute a `rowAt(y)` / `nodeAt(x,y)` map from the immutable view; no model rebuild on mouse move.
- **Click:** `onNodeChosen(view.ref)` → `Lizzie.board.moveToAnyPosition(node)` + `refresh()`; same as old `VariationTree.onClicked` (`:481-491`). Hit target: nearest node within `laneWidth/2 × YSPACING/2` (old `inNode`, `:477-479`); clicking empty space does nothing. Right-click and wheel stay on the pane and are **not** consumed by the component (`LizzieFrame.java:660-687`).
- **Empty/dim states:** only root / no moves: draw the root node and a caption `暂无棋谱` (`DataUI.tree.empty`); in `PLAY_MODE`/engine game if the host shows the tree, keep it (history still exists) — no special state. If build fails: caption `棋谱树暂时无法显示`.
- **Compact:** `< 240 px`: lane width 36; hide move-number labels except current and every 10th (tooltip has the number); hide node centre dots except current; YSPACING 20. This keeps a 200 px panel usable.
- **Data coherence:** the current path highlight and verdict colours must use the same `Verdicts` as the candidate rows. `VariationNodeView` winrate/lead come from the same `blackWinrate` normalization as the chart when `winrateAlwaysBlack`/D1 is settled; otherwise show the side-to-move value with a "当前方" label in the tooltip to avoid mixing perspectives.

---

## 9. HawkEye / move list window (`HawkEyePanel`)

The old window is a spreadsheet with nine charts. The new one is a **review workflow**: *what happened → where were the mistakes → how did the game trend → details on demand*. `MoveListFrame` remains the window controller (title, always-on-top, double-engine duplication, timers, persisted bounds, settings dialogs, filters, existing export/help flows); only its content pane is replaced by `HawkEyePanel`.

### 9.1 Information architecture

```
┌ HawkEye — 黑 示例黑方  vs  白 示例白方 · 已分析 180/180 手 · 主引擎 ───────────────────────┐
│ [总览] [失误 23] [全部着法]      B● W●   [整盘 ▾] [全部阶段 ▾] [按损失 ▾]   [筛选] [设置]     │  header 40 px
├──────────────────────────────────────────────────────────────────────────────────────────┤
│  吻合度       一选率        平均损目      平均损胜率      失误(≥6%)      严重(≥12%)        │  summary cards 72 px
│  78.4%        54.2%         −2.6 目      −5.8%          9 手           3 手               │  metric 20 bold + caption
├──────────────────────────────────────────────────────────────────────────────────────────┤
│ 总览:  [胜率走势 / 吻合度曲线 (主图, 320 px, WinrateChartPanel 复用)]                        │
│        [关键失误分布 strip]                                                               │
│ 失误:  [第 42 手 ● Q16   ↓ −12.3% 目损 −3.4  恶手 ████████░░]                             │  feed row 44 px
│        [展开] 实际 R14 → 引擎推荐 Q16 · 胜率 61.2% → 48.9% · 计算 8.1k → 12.3k · PV …        │  expanded 72 px
│        [第 87 手 ○ D4   ↓ −6.1% 目损 −1.8   失误  █████░░░░░]                             │
│ 全部:  [手] [●/○] [着法] [损失] [实际→AI 胜率] [计算量] ... (dense table, sortable)        │
├──────────────────────────────────────────────────────────────────────────────────────────┤
│ 分析图表: [胜率吻合图] [阶段目差] [胜率统计] [目差统计] [胜率差异] [目差差异] [AI评分曲线] [胜率大失误] [目差大失误]  → 可折叠托盘 │
└──────────────────────────────────────────────────────────────────────────────────────────┘
```

- **Window size:** default 1040×680 (was 856–996×565), minimum 900×600, resizable; persisted `badmoves-list-position` kept. In double-engine mode the second window offsets by width as before (`MoveListFrame.java:278-287`).
- **Header:** title (player names when available + engine tag), analysis progress (`已分析 n/N 手`, with a 3 px progress bar; green dot when complete), and a `[设置]`/`[筛选]` button area. Keep existing settings buttons reachable (thresholds, filter, match settings); group them in one toolbar row with overflow.
- **Mode switch (replaces the old top tabs):** `总览` (summary + trend, old Statistics tab), `失误` (new default; the former detail list sorted by loss, default sort by loss magnitude), `全部着法` (former simple/detail list, dense table; sortable by all old keys). Persist the selected tab under `selectedIndexTop`.
- **Summary cards:** 4 primary cards (`吻合度`, `一选率`, `平均损目`, `平均损胜率`) + 2 compact danger cards (`失误数`, `严重失误数`) — all sourced from `drawKeyPanel`'s existing maths; values `metric` 20 bold, labels `micro` uppercase, help tooltips from existing `Movelistframe.keyPanel.*.tip` keys. For White/Black comparison show paired mini-bars or two columns (`黑 / 白`) in the cards, not a separate dual table. If the old Statistics graph is kept as a card, place a sparkline in the first card.
- **Mistake feed (default view):** rows filtered exactly as old (`checkBlack/checkWhite`, branch `整盘/当前分支`, stage ranges, thresholds) and grouped by verdict band or simply sorted by loss. Row:
  - line 1: `第 42 手` (`data`, text.secondary), stone swatch, coord (`dataStrong`), then right: `↓ −12.3%` (`dataStrong`, verdict colour), `目损 −3.4` (`caption`, verdict), verdict badge (`微瑕 / 疑问 / 失误 / 恶手 / 重大失误`? — better: derive labels from band: band1 `小损`, band2 `失误`, band3 `严重`, band4 `恶手`, band5 `重大恶手`; localized new keys; thresholds remain configurable, so also show the numeric ranges in the legend/tooltip), magnitude bar (5 px high, width proportional to loss relative to max loss/24 pp, verdict colour) so the "big picture" is visible while scrolling.
  - line 2: `实际 R14 → 推荐 Q16` (played coord in `played` colour, arrow `text.tertiary`, recommended coord in `accent`), `胜率 61.2 → 48.9` / `目差 +2.4 → −1.0` (when score data), `计算 12.3k`; PV for the recommended move if available (ellipsized).
  - expanded: full PV, best move, this/best winrate and score, visits & next visits, policy, accuracy; clicking row jumps the board to that move (old click-to-jump); `展开` chevron is a separate hit target; hover shows `在棋盘定位`/`落子演示` if old context supports it.
  - **Grouping:** by default sorted by magnitude (loss) descending; offer `按手数`/`按胜率损失`/`按目损`/`按一选…` via the sort menu — all old keys preserved (see mapping table below). Filtering logic is extracted in `HawkEyeBuilder`, not reimplemented in the view.
- **Dense "全部着法" table:** implement as a lightweight custom `DataTable` (`JTable`-free) or a `JTable` with the new renderer; recommended columns (KataGo): `手`, `●/○`, `着法`, `损失` (win+score combined into two stacked runs or one primary + secondary), `实际 → AI 胜率`, `计算量`, `一选率/AI评分`; move the rest (`BestWin`, `ThisScore`, `BestScore`, `NextVisits`, `Accuracy`, `ScoreDiff`) into an expandable detail row / column chooser. All 12 old data fields remain accessible via a `列` (columns) popover with checkboxes, persisted. Row height 38; numeric data font 13 semibold; numbers right-aligned; no bold-everything. Sort by clicking header (all old sort keys), with 3-state indicator; keep `isOriginOrder` toggle for loss columns.
- **Old top tabs → new:** `统计` → `总览` tab; `简报列表` → `全部着法` tab's compact mode; `详细列表` → `全部着法` tab with columns popover / `失误` feed. **Old bottom tabs → new:** the 9 tabs become a collapsible "分析图表" tray of 9 segmented tabs, each in a shared `ChartCard`; default tab = 胜率吻合图, all 9 remain reachable and their computation unchanged:
  1. 胜率吻合图 (`matchPanelAll` / `draw`) — restyle with `ChartStyle` (paper surface, hairline grid, 11 px axis labels, readout); keep click-to-jump.
  2. 阶段目差 (`matchHistogramAll`), 3. 胜率统计 (`winrateDiffStatics`), 4. 目差统计 (`scoreDiffStatics`), 5. 胜率差异 (`mistakePanelAll`), 6. 目差差异 (`scoreDiffGraphAll`), 7. AI评分曲线 (`matchGraphAll`), 8. 胜率大失误 (`bigMistakePanel`), 9. 目差大失误 (`bigScoreMistakePanel`).
  Restyling: replace `new Color(150,150,150)`/`(200,200,200)` backgrounds with `pal.bg.surface`, white dashed grid with `pal.hairline`, `Color.WHITE` labels with `pal.text.secondary`, hard-coded axis labels with `DataFonts.micro`, and the 10 px font with 11 px. The internal computations stay as-is (only colour/font/geometry constants swap); this is a safe wrapper/monkey-patch layer. `draw` and `drawMin` can be kept but delegate to `ChartStyle` primitives; `drawLossPanel`/`drawKeyPanel` get the same treatment. In P3, wrap first (background, fonts, axis labels, readout); full re-layout per chart in P4 only if time allows.
- **Filters (preserve all):** B/W checkboxes (shown as two chips), `整盘/当前分支`, stage presets `布局/中盘/官子/自定义` with move-range fields (existing config values; inline validation), winrate/score/visits thresholds via the existing settings/filter dialogs rather than duplicating inputs. The old filter panel is very tall (fields per threshold); new compact filter summary chips show active thresholds and open the existing `SetThreshold` / filter dialogs (`LizzieConfig` flows) — do not remove the dialogs.
- **States:**
  - `NO_ANALYSIS` (no `analyzed` nodes): header progress 0/N; body shows a centred empty state with glyph, `尚未分析`, `开始分析后，这里会列出每一手的失误与吻合度`, and a primary button only if `onStartAnalysis` is wired to the existing menu action; otherwise the hint names the menu. Keep existing hint text for engine games (`Movelistframe.engineGameHint`) as the body copy.
  - `ANALYZING`: progress bar + cards with `—`; rows appear as nodes become analyzed (sorted by current sort; count text `已分析 n/N 手`); no skeleton table required beyond a subtle placeholder.
  - `READY` with zero mistakes under current filters: `当前筛选下没有达到阈值的失误` + `调整筛选条件` (opens existing filter dialog) — not a blank table.
  - `ERROR`: error strip, keep last good data if any.
  - Single engine only: hide sub comparison; missing score data (`!isKatago`): hide score columns/cards (`目差`) gracefully; show only winrate metrics. `isKatago == false` path currently has 9 columns; new model uses `hasScore` capability.
- **Hit/input parity:** click row → jump to move; graphs click → jump; checkboxes/filters unchanged; right-click if old had context menu preserved. All row sorting survives refresh.
- **Paper palette + FlatLaf:** the window keeps FlatLaf light chrome (tabs replaced by custom segmented control or FlatLaf toggle buttons); `HawkEyePanel` paints Paper. Ensure scrollbars are FlatLaf light; no dark surfaces inside this window.

---

## 10. Comment pane, board overlays, shared legend

- **Comment pane:** keep the editable/view modes and HTML rendering (`LizzieFrame.java:7442-7541`), but align typography with the data skin: body 13 px (from `Config.frameFontSize + 1`), line-height ~1.55, text colour `text.primary` on `bg.surface`; meta header above the text: `第 42 手 · ● Q16` (`micro`) + an `编辑` affordance (pencil icon, 24×24 hit) that invokes the existing `setCommentEditable(true)`; empty state: `此手暂无批注` + `点击编辑添加批注` (only if editing is allowed by the existing engine/loaded conditions, else just the first line). Keep `commentFontSize` / `commentFontColor` / `commentBackgroundColor` config overrides (theme precedence); default comment colours in Refresh remain valid. The `JlabelSetText` manual wrap can stay; if new code uses `JTextPane`, preserve the comment editing toggling behaviour. Comments must not be part of the data-card surface; give them a distinct subtle inset or a "comment" accent bar.
- **Board suggestion labels:** keep existing data and positions (`BoardRenderer.java:2119-2338`); only replace hard-coded fonts with `DataFonts.winrate(…, stoneRadius)` and make the top candidate's ring use `accent` (`#2DD4BF`) instead of the red→cyan hue sweep; other candidates use `text.primary` on `rgba(2,10,12,0.62)` pills. Do not change which numbers are shown (`showWinrateInSuggestion`, `showPlayouts`, `showScoremeanInSuggestion`, `suggestionInfoOrder`) or the click behaviour. This is a coordination point with the board/layout owner; if not in scope, leave board rendering untouched (no half-migration).
- **Shared verdict legend:** one `VerdictLegend` helper (not a permanent widget): five small squares with the *current* threshold values, e.g. `≤ −1`, `≤ −3`, `≤ −6`, `≤ −12`, `≤ −24` (winrate pp; score thresholds in tooltip), shown in the candidate header `?` popover, chart footer `?`, tree header `?`, HawkEye filter popover. It guarantees the same loss colour means the same band everywhere and avoids inventing prose labels for user-configurable thresholds.

---

## 11. Cross-component state matrix

| State | Trigger | Candidate list | Summary | Chart | Tree | HawkEye |
| --- | --- | --- | --- | --- | --- | --- |
| `PLAY_MODE` | `Lizzie.frame.isInPlayMode()` | empty state (or hidden by host) | game HUD stays with board/clock; data summary hidden | host hides / placeholder | history still valid → render | review remains usable for game records; analysis disabled |
| `NO_ENGINE` | engine empty/not loaded | "尚未连接引擎" + hint | values `—`, neutral bar | frame + "未连接引擎" | normal (history exists) | hint from existing chart text; empty state |
| `ANALYZING` | engine pondering, no rows yet | skeleton rows + "正在分析…" | last-move fallback marked **provisional** (70 %) if available, else `—` | points appear as analyzed; dotted missed segments | normal | progress + partial rows |
| `READY` | rows exist | cards | full emphasis; provisional flag if fallback | full series | verdict colours | cards + feed |
| `PROVISIONAL` | `!validWinrate` but last move data | row winrates from engine? (none) | fallback values 70 % + clock chip | no point for current; previous points fade | normal | n/a |
| `STALE` | snapshot older than current move | dim 15 % + banner; never silently | dim or last snapshot + banner | same | normal | n/a |
| `NO_DATA` | engine on, not analyzing, no candidates | "此局面暂无候选着法" | `—`/等待分析 | empty chart caption | normal | n/a |
| `ERROR` | builder/paint data exception | warning icon + detail; keep last good with stale banner | keep last good + warning strip | empty chart / last good + strip | caption "棋谱树暂时无法显示" | error strip |

**Copy & i18n.** All new strings via `Lizzie.resourceBundle` with new keys added to all 7 `DisplayStrings*.properties` (English default in the bundle; English fallback `DataUI.*` in code? No—Java `ResourceBundle` already falls back to the base bundle). Reuse existing keys wherever possible: `AnalysisFrame.column1..9`, `LizzieFrame.listColumn2/4`, `LizzieFrame.display.lastMove`, `LizzieFrame.scoreLeadWithKomi/JustScore`, `LizzieFrame.scoreStdev`, `LizzieFrame.komi`, `LizzieFrame.pts`, `AnalysisFrame.actual`, `AnalysisFrame.checkList/checkGraph`, `Movelistframe.*` (including `keyPanel.*.tip`, `engineGameHint`, `checkBlackFilter`, `checkWhiteFilter`). Proposed new keys: `DataUI.candidates.*`, `DataUI.hero.*`, `DataUI.chart.*`, `DataUI.tree.*`, `DataUI.hawkeye.*`, `DataUI.state.*`, `DataUI.legend.*` (see §15 for the full list).

---

## 12. Accessibility, input, performance

- **Contrast** per §3.1; body text ≥ 4.5:1, large (≥ 18.66 px bold or 24 px) ≥ 3:1; never colour-only: played has `实际` text + arrow; verdict has signed numbers; best has `最佳`; selected has border + wash; errors have icons + text.
- **Hit targets:** rows ≥ 38 px tall, badges are not separate targets, overflow chip and expander ≥ 24×24; hover feedback is immediate; no double-click-only actions.
- **Keyboard:** do not steal global shortcuts. Existing numeric-key candidate preview (`Input`), undo/redo shortcuts, wheel-over-tree undo/redo and tree right-click undo remain owned by the old panes/Input. If the new shell adds list keyboard navigation, gate it behind a component-focused opt-in and prevent conflict with `Input`; document in `feature-inventory` follow-up.
- **Accessible names:** `getAccessibleContext().setAccessibleName("Candidates")` etc.; for custom-painted lists, expose the selected row text via `AccessibleContext` and, if cheap, implement `AccessibleSelection`; not a blocker for P0–P2 but set names/roles.
- **Tooltips:** 250–450 ms, dismiss 15 s (existing `RefreshTheme` sets 450/15000); critical info is never tooltip-only; tooltips follow the theme.
- **Performance budgets:** candidate list ≤ 20 rows, paint only visible rows, no allocations in loops (cache fonts/strokes/colors); chart re-render only on data change (200 ms throttle from old host) and cursor-only on hover; tree virtualizes rows and rebuilds the model only when history version changes; no `new Thread` per repaint; no per-row Swing components; no `AffineTransform` scaling of text on every paint (metrics pre-scaled). Target: main-window data column repaint ≤ 4 ms at 340 px on the dev machine (JFR/manual timing); no regression in existing 200 ms refresh cadence.
- **Threading:** all Swing painting on EDT. History snapshots are read on the EDT at refresh; heavy model builds (HawkEye full game, graph traversal) may run on a worker from a copied snapshot, then publish the immutable model via `SwingUtilities.invokeLater` with a generation counter; drop stale results. Never touch `BoardHistoryNode` off the EDT (the old code builds `cachedVarImage` off-EDT and calls `Lizzie.frame.*` from the worker — do not copy that pattern in new code).
- **Java 8 compatibility:** no `var`, no records, no switch expressions; use `final` classes + builders. Existing ECJ build (`scripts/build-refresh.ps1`) has no new dependencies; no FlatLaf APIs beyond what the project already vendors.

---

## 13. Implementation plan

### 13.1 New package `featurecat.lizzie.ui.data` (all new files; no engine/core edits)

| File | Est. LOC | Responsibility |
| --- | --- | --- |
| `theme/DataPalette.java` | 120 | immutable colour roles; `DARK`, `PAPER`, `fromTheme(...)` override mapping |
| `theme/DataMetrics.java` | 60 | spacing/radius/row metrics + scale |
| `theme/DataFonts.java` | 90 | cached font ramp; CJK-safe family |
| `paint/DataPainting.java` | 220 | AA setup, rounded rect, hairline, text/ellipsis/decimal alignment, pills, badges, stones, focus ring, tracked text, icons, gradients |
| `model/CandidateView.java`, `CandidateListModel.java` | 160 | immutable candidate snapshot + state |
| `model/CandidateListBuilder.java` | 220 | build/merge/verdict/share/delta rules; pure & unit-testable |
| `model/CandidateDisplay.java` | 90 | copied old formulas: winrate/score for table & hero; formatting helpers; single place for D2 follow-up |
| `model/Verdicts.java` | 90 | threshold → band for candidates/HawkEye/tree; theme override mapping |
| `model/GraphSeries*.java` | 220 | port of old graph traversal → immutable points; geometry helpers |
| `model/VariationGraphBuilder.java` | 200 | port of old tree lane allocation |
| `model/HawkEye*.java` | 300 | filter/sort/summary/rows builder (port of old comparator + filters) |
| `ui/CandidateListPanel.java` | 420 | rich candidate cards (main + Analysis mode) |
| `ui/PositionSummaryBar.java` | 260 | hero strip |
| `ui/WinrateChartPanel.java` | 360 | chart + hover/cursor + offscreen cache |
| `ui/VariationTimeline.java` | 320 | virtualized tree/rail |
| `ui/HawkEyePanel.java` + `ui/hawkeye/*` | 600–800 | review window content: header/cards/feed/dense table/filters/controls + chart tray wrapper |
| `ui/AnalysisCandidatesPanel.java` | 80 | AnalysisFrame wrapper (panel + footer toggles) |
| `bridge/CandidatePanelBridge.java` | 140 | candidate selection ↔ `suggestionclick`/`clickOrder`/handlers |
| `bridge/GraphBridge.java`, `TreeBridge.java` | 120 | hit-test/hover/click parity to old `LizzieFrame` methods |
| `i18n/DataUIStrings.java` (or direct bundle use) | 60 | optional key constants to avoid typo drift |

Total ≈ 3.6–4.4k LOC; can be split across the implementation team by file (no shared files except `DataPalette`/`DataPainting` which should land first).

### 13.2 Host integration seams (touch points)

- **Main window** (`LizzieFrame`): keep `listTable` construction untouched behind the agreed `uiConfig` key `"ui-data-v2"` (default off until visual QA; a `-Dlizzie.ui.dataV2=true` system-property override is optional for dev). When on: do not add `listScrollpane` to the panel; instead add `CandidateListPanel` wrapped in a `JScrollPane` at the same bounds as `setListScrollpane` (`LizzieFrame.java:9050-9066`) — or let the new shell own the placement. `paint` is handled by the component; the host still calls `setBounds` from `paintMianPanel`.
  - `refreshWinratePane`/`drawWinratePane` (`:6023-6061`) → host adds `WinrateChartPanel` at `grx,gry,grw,grh`, calls `chart.setSeries(GraphSeriesBuilder.build(...))` on refresh; keep the old 200 ms throttle.
  - `createVarTreeImage` (`:9078-…`) / `renderVarTree` → when flag on, mount `VariationTimeline` in `varTreeScrollPane` (already a scroll pane; verify its viewport/layout setup) and call `setView(VariationGraphBuilder.build(...))`; retain the pane's mouse listeners (click/right-click/wheel) — let the component handle only left-click node hit and hover.
  - `drawMoveStatistics` call sites (`:3730`, `:3819`, etc.) → replaced by a `PositionSummaryBar` placed with the same `stat*` bounds or embedded in the new shell's left column; `drawCaptured` stays separate.
  - `onClickedWinrateOnly`/`onClicked`/`processMouseMoveOnWinrateGraph`/`onMouseMoved` (`:6079-6088`, `:6174-6178`, `:6428-6477`, `:6479`) remain the behavioural source; new panels call through the bridge with `moveNumber` rather than `winrateGraph.moveNumber` raw coordinates.
  - `handleTableClick`/`handleTableRightClick` (`:9797-9842`) refactor to coordinate-based helpers (keep old methods delegating) so the bridge can call them without a `JTable` row.
  - `listTable` timer (`:854-869`) and `ColorTableCellRenderer`/`getTableModel` stay for legacy flag; no edits to their behaviour.
- **AnalysisFrame:** replace table block (`:91-107`, renderer/`getTableModel`) with `AnalysisCandidatesPanel` + `CandidatePanelBridge`; keep columns' source data by reusing `CandidateListBuilder` on `bestMoves`/`bestMoves2` (the old next-move synthesis logic at `:765-880` is currently duplicated from the main table — the new builder replaces both with one rule; note the AnalysisFrame variant caps, see D3).
- **MoveListFrame:** replace content pane construction (`:248-…` and `:560-700`) with `HawkEyePanel` fed by `HawkEyeBuilder`; keep filters/config/settings listeners and window logic; old `draw`, `drawMin`, `drawKeyPanel`, `drawLossPanel` can be adapted via static `ChartStyle` or left for P4. If phased, first add `HawkEyePanel` with `总览/失误/全部着法` and mount existing chart panels in the tray untouched, restyled only via a wrapper.
- **Theme:** `RefreshTheme.install` already sets FlatLaf defaults; no change required for embedded dark panels; for Paper detached windows, controls keep light FlatLaf. Add `RefreshMotion.isReduceMotion()` helper (or duplicate the property check) for new fades.
- **Do not touch:** `MoveData`, `NodeInfo`, `BoardData`, `Board`, `Leelaz`, `EngineManager`, SGF parsing, menu actions, shortcuts. The only permitted edits outside new files are `LizzieFrame.java`, `AnalysisFrame.java`, `MoveListFrame.java` (construction/seam only) and resource bundles.

### 13.3 Phases & acceptance

**P0 — Tokens + helpers (1–2 days).** `DataPalette/Metrics/Fonts/Painting`, `Verdicts`, `CandidateDisplay` and unit fixtures for formatting/thresholds. *Accept:* contrast table holds; no `new Font/new Color` in paint helpers' hot paths; pure helpers tested; build passes.

**P1 — Position summary + candidate list (3–4 days).** `PositionSummaryBar`, `CandidateListBuilder`, `CandidateListPanel`, bridge, flag-gated mount in the main window. *Accept:*
- Rows never duplicate the played move; shares sum to 100 % over engine rows; no `MoveData` mutation (assert in tests); 20-row cap; no `#  ` / `0.0` placeholders.
- At widths 260 / 340 / 480 px, no text overlaps or clips; coordinate, winrate, PV, visits/share visible; delta chip readable for played rows; compact hides non-essential data per §5.
- Click/right-click/wheel/1–9 behaviour matches the old table (manual checklist: select, toggle off, pass, switch candidate, wheel branch navigation when selected, scroll otherwise, number-key preview, board-hover selection sync survives refresh).
- Summary: hero values match old formulas; provisional flagged; last-move delta matches old; score/lead hidden when no score data; no fake numbers in all states.
- All states from §5.4 render correctly with engine offline / loaded-no-candidates / play mode / induced exception.
- Screenshot review: `docs/screenshots/` new captures at 1065×700 and 1400×900.

**P2 — Chart (2–3 days).** `GraphSeriesBuilder`, `WinrateChartPanel`, bridge; replace embedded graph. *Accept:* hover/click parity (including `canGoAfterload`, `mode == 1`, `showMouseOverWinrateGraph` off); variation and engine-game branches render as before; 0/50/100 labels, readout strip, legend; no label overlaps at 120 px and 320 px heights; empty/loading states; 200 ms data throttle kept, hover repaint cheap; compare rendered series points against old debug dump for 2 SGFs.

**P3 — Tree (2 days).** `VariationGraphBuilder`, `VariationTimeline`, mount in `varTreeScrollPane`; click jump/right-click/wheel parity. *Accept:* current node visible / auto-scrolled; all variations reachable (visible lanes + `+N` jump); comment rings, verdict colours, fork markers; no overlap of numbers and nodes; 300-move tree paints within budget; simple-mode (`fitAll`) still works.

**P4 — HawkEye (4–5 days).** `HawkEyeBuilder` + `HawkEyePanel`: summary cards, filters/sort dropdown, mistake feed with expansion, dense table with column chooser, state handling; mount in `MoveListFrame`. Keep all existing settings/filter dialogs and 9 chart tabs reachable; restyle charts with `ChartStyle` (first pass: backgrounds/grid/fonts/labels). *Accept:* filter/sort results identical to old for a seeded game (compare row count, order, key values across all sort keys and filter combos); all 9 old charts open and compute; double-engine windows still work; window bounds/persistence unchanged; empty/progress states; no bold spreadsheet.

**P5 — AnalysisFrame + comment + board overlay polish (2–3 days).** Reuse candidate panel in `AnalysisFrame`; comment typography + empty/edit affordance; optional board label restyle; remove legacy table code paths once flag default-on and QA signs off. *Accept:* both main/sub AnalysisFrames; checkboxes still work; comment edit round-trip; no regression in SGF save/load or board clicks.

### 13.4 Tests

- **Pure unit tests** (plain `main`-style or JUnit-free harness per repo convention): `CandidateListBuilder` (played merge, duplicate absence, synthetic row, share denominator, cap 20, verdict bands with custom thresholds, pass, `winrateAlwaysBlack`), `CandidateDisplay` (copied old formulas vs fixture values captured from the old table for a known engine output), `HawkEyeBuilder` (each sort key + filter combination vs captured legacy rows), `GraphSeriesBuilder` (point count, maxMove, missed segments, variation branch), `VariationGraphBuilder` (lanes/rows/overflow for synthetic trees), `DataFormatting` (signs, units, minus U+2212), `GraphGeometry` (x↔move round-trip within plot, outside → −1).
- **Smoke**: extend `tests/RefreshSmoke.java` or add `tests/DataPanelSmoke.java` to build each component offscreen with sample models and assert no exception, expected preferred sizes, and pixel checks (e.g. selected row accent pixel, empty-state text renders).
- **Visual QA matrix** for screenshots/checks: widths 260/340/480/640 × heights 120/200/320; 0/1/5/20 candidates; Kata vs non-Kata; provisional; engine offline; play mode; long CJK PV; comment; tree with 3+ branches; HawkEye filter none; palette dark/paper; scale 100/125/150 %; reduce motion on.
- **Performance**: time 200 paints of the candidate panel / chart at 340×280; no unbounded allocations in steady state; no new long-running threads.

---

## 14. Decisions for the lead / product (recommendations included)

| # | Question | Recommendation | Impact if not decided |
| --- | --- | --- | --- |
| D1 | Chart perspective: the old graph's y is side-to-move winrate while line colour switches black/white by mover (`WinrateGraph.java:251-262`). | **Black winrate always** on the chart y-axis, single jade line (colour no longer encodes mover); legend says `黑胜率`. Keep hero/table perspective as-is. Offer an "alternating view" only if users object. | Chart meaning stays confusing; new theme can't use one jade line. Implement behind `GraphSeriesBuilder.perspective` so it is a one-line switch. |
| D2 | Four different score-lead formulas exist (hero `:5516-5527`, main table `:10012-10047`, AnalysisFrame, HawkEye `NodeInfo.scoreLead`). They disagree on perspective/komi. | **Copy each old formula verbatim** in P0 into one `CandidateDisplay` helper set, capture golden fixtures, ship; unify only as a separate, explicitly approved bug-fix after visual QA. | Silent number changes vs old build; users may see "different score" in different panels. |
| D3 | Played move shown twice in old main table (copy inserted at index 0 without removing original) and synthetic row included in share/rows. | **Merge by coordinate, one row**; exclude synthetic from share denominator and from `engineRowCount`; pin synthetic (not-in-engine) at top with `实际` badge. AnalysisFrame applies the same rule (old code duplicated there too). | Keeping duplicates breaks the new layout and confuses rank/shortcut mapping. |
| D4 | Old verdict uses `||`: a move can be flagged when either winrate loss or score loss crosses the band. | Preserve default `EITHER` for parity; expose `WORSE` as an opt-in setting later. Tests cover both. | Flagging behaviour changes without warning. |
| D5 | Non-Kata engines hide the score column via a 100 ms timer; is that still desired? | Keep `hasScore` capability detection and hide lead in non-Kata; do **not** bring back the column-hiding timer. | Rows show `0.0` lead for non-Kata → misleading. |
| D6 | Where do dark vs paper palettes apply? | Embedded main-window panels use Jade Ink; detached `AnalysisFrame`/`MoveListFrame` use Paper (they sit on FlatLaf light chrome). A future global dark chrome can switch them with one palette argument. | Mixed light tables on the dark canvas (current) or half-themed windows. |
| D7 | Responsive widths/row caps: outer shell may give the data column more than 170 px. | Build responsive components; do not bake in current `grw`. If the shell keeps ~170 px, default to compact 38 px rows and accept fewer visible rows. Recommend ≥ 300 px for the main data column. | Cramped components or wasted space. |
| D8 | New verdict labels (HawkEye bands) vs colour-only thresholds. | Use numeric range legend + generic band names (`失误/严重失误/恶手/重大恶手`) as new i18n keys; colour never alone. | Ambiguous colour semantics across users' custom thresholds. |

---

## 15. Evidence index & old→new mapping

**Key source locations**

- Candidate table setup/renderer/model: `LizzieFrame.java:690-750`, `:9844-10205`; handlers `:813-852`, `:9776-9842`.
- Summary old: `LizzieFrame.java:5383-5706`; winrate cache: `:6023-6061`; graph hover/click: `:6079-6088`, `:6178`, `:6428-6477`; graph model/traversal `WinrateGraph.java:30-1375`, geometry `:1377-1427`.
- Tree: `VariationTree.java:13-46`, `:44-347`, `:349-402`, `:462-491`, `:505-536`; host render/pane `LizzieFrame.java:660-687`, `:9078-9373`.
- HawkEye: `MoveListFrame.java:248-365`, `:579-700`, `:7121-7219`, `:7678-7750`, `:7978-8050`, `:6814-6940`, `:3277-…`, `:5992-…`, `:6380-…`.
- AnalysisFrame: `AnalysisFrame.java:91-107`, `:118-188`, `:720-894`.
- Comment: `LizzieFrame.java:7398-7616`. Board overlay: `BoardRenderer.java:2119-2338`.
- Theme/tokens: `theme/Refresh/theme.txt`, `ui-refresh.md`, `ui/refresh/RefreshTheme.java`, `ui/refresh/RefreshMotion.java`; fonts `Utils.java:86-109`; config flags `Config.java:25-34`, `:134-154`, `:221-237`, `:448-453`, `:488`, `:602-612`, `:1160-1161`, `:1205-1209`.
- Data model: `analysis/MoveData.java:13-34`; `rules/NodeInfo.java:1-28`.

**Old → new surface map**

| Old widget / key | New component |
| --- | --- |
| `listScrollpane` / `listTable` (`LizzieFrame.java:690-752`) | `CandidateListPanel` (main, dark) |
| `ColorTableCellRenderer` (`:10079-10205`) | `paintRow` + `Verdicts` + `CandidateLayout` |
| `drawMoveStatistics` (`:5383-5706`) | `PositionSummaryBar` (+ play-mode clock stays in HUD) |
| `WinrateGraph.draw` + `drawWinratePane` (`:6023-6061`) | `WinrateChartPanel` + `GraphSeriesBuilder` |
| `VariationTree` / `VariationTreeBig` + `renderVarTree*` | `VariationTimeline` + `VariationGraphBuilder` |
| `MoveListFrame` table/tabs/charts | `HawkEyePanel` (header, cards, feed, dense table, chart tray) |
| `AnalysisFrame` table | `CandidateListPanel` in `Mode.ANALYSIS` |
| `ColorTableCellRenderer` (AnalysisFrame) / threshold fills | shared `Verdicts`, no full-row fills |
| `drawContainer` background behind data | keep canvas; data cards draw their own `bg.surface`/hairline |
| Comment HTML style | comment typography aligned, editing preserved |

**Old data-field coverage (nothing may be lost)**

| Old column / field | Where it goes |
| --- | --- |
| `序号` / `order+1` | rank gutter; tooltip shows source `order` |
| `坐标` (hidden) | stone + coordinate (now primary) |
| `胜率(%)` + `(actual)` / `↑↓` delta | winrate block + delta chip |
| `计算量` / playouts | `visits` meta (`Utils.getPlayoutsString`) |
| `占比(%)` | numeric share + 2 px share bar |
| `目差` (+ delta) | `lead` meta on wide/regular when `hasScore`; delta chip |
| PV (`MoveData.variation`) | new PV line (was not shown in list) |
| `pvVisits`, `lcb`, `policy`, `stdev` | AnalysisFrame details row / tooltip; HawkEye expanded row |
| Summary `scoreLead`, `stdev`, `komi`, `stage`, engine-game text, `lastMove` diff | hero meta row + tooltip |
| `winrateAlwaysBlack`, `showKataGoScoreLeadWithKomi`, `showKataGoScoreMean` | formulas in `CandidateDisplay` |
| `showWinrateGraph`, `showVariationGraph`, `showComment`, `showListPane`, `showBlunderBar`, `showWinrateLine`, `showScoreLeadLine`, `showMouseOverWinrateGraph`, `winrateStrokeWidth`, `scoreLeadStrokeWidth` | host gating/panel flags; theme colours via palette override |
| HawkEye: Color, MoveNum, Coords, WinDiff, ScoreDiff, ThisWin, BestWin, ThisScore, BestScore, Visits, NextVisits, Accuracy | feed primary/secondary, expanded row, dense-table column chooser, sort keys; all values still computed |
| HawkEye: B/W filters, branches, stage ranges, thresholds, top-current, sort keys, simple/detail tabs, 9 charts, accuracy/match tips | filter/sort controls + feed; chart tray; tooltips |
| AnalysisFrame: Lcb, WinRate, Visits, Percents, Policy, ScoreLead, ScoreStdev + list/graph/next/mouse toggles | `Mode.ANALYSIS` details row + footer toggles |
| `frameFontSize`, `uiFontName`, `menuHeight` | mapped to `DataMetrics.scale`/`DataFonts`; row heights no longer equal `menuHeight` |

**New i18n keys (add to all 7 bundles; English defaults shown)** — `DataUI.candidates.title` "Candidates", `.overline` "CANDIDATES", `.count` "{0} moves · {1} visits" (use placeholder formatting via `MessageFormat` or simple concat), `.analyzing` "Analyzing…", `.analyzingHint` "The first candidates will appear after the first visits", `.noEngine` "No engine connected", `.noEngineHint` "Start an engine and candidate moves will appear here", `.empty` "No candidate moves for this position", `.emptyHint` "Start analysis to list recommended moves", `.playMode` "Game in progress", `.playModeHint` "Switch back to analysis mode to see candidates", `.error` "Could not read candidate data", `.retry` "Retry", `.best` "Best", `.actual` "Played", `.pvUnavailable` "No continuation"; `DataUI.stale` "Updating…"; `DataUI.hero.black` "Black", `.white` "White", `.toPlayBlack` "Black to play", `.toPlayWhite` "White to play", `.provisional` "Using previous move", `.provisionalTip` "This position has not been evaluated yet; showing the previous move's winrate and lead", `.lead` "Lead", `.waiting` "Waiting for analysis", `.unknown` "—", `.moveNo` "Move {0}", `.lastMove` "Last move", `.deltaWinrate` "Last move", `.deltaLead` "Lead change"; `DataUI.chart.winrateLegend` "Black winrate", `.leadLegend` "Lead", `.noData` "No analysis data yet", `.waiting` "Waiting for analysis…", `.noEngine` "No engine connected", `.tooSmall` "Panel too small", `.fork` "Branch point"; `DataUI.tree.title` "Game tree", `.count` "{0} moves · {1} branches", `.empty` "No moves yet", `.current` "Current", `.more` "+{0}", `.moreTip` "Show {0} more variations", `.error` "Game tree is unavailable"; `DataUI.hawkeye.title` "HawkEye", `.tab.overview` "Overview", `.tab.mistakes` "Mistakes", `.tab.moves` "All moves", `.analyzing` "Analyzed {0}/{1} moves", `.noAnalysis` "Not analyzed yet", `.noAnalysisHint` "Run a full-game analysis to review mistakes and accuracy here", `.noMistakes` "No mistakes reach this filter", `.adjustFilter` "Adjust filters", `.card.accuracy` "Accuracy", `.card.bestMoveRate` "Best-move rate", `.card.avgScoreLoss` "Avg score loss", `.card.avgWinLoss` "Avg winrate loss", `.card.mistakes` "Mistakes", `.card.severe` "Severe", `.verdict.1..5` ("Inaccuracy", "Mistake", "Big mistake", "Blunder", "Severe blunder" — or generic `Loss band 1..5` to avoid semantic over-claim), `.shown.winrate` "Winrate", `.shown.lead` "Score lead", `.recommended` "Recommended", `.played` "Played", `.expand` "Details", `.collapse` "Hide details", `.columns` "Columns", `.charts` "Analysis charts", `.error` "Review data is unavailable"; `DataUI.legend.title` "Loss bands (winrate pp)", `.scoreNote` "Score-loss bands follow the same colours"; `DataUI.comment.empty` "No comment for this move"; `.edit` "Edit"; `.hint` "Click to edit".

---

## 16. Do-not-do list

- Do not "restyle" the old `JTable` with colours/rounded selections and call it done; the row model, hierarchy, and states above are the redesign.
- Do not drop old fields, old charts, old filters/sort keys, old shortcuts, or old click semantics to simplify the layout. Map them first; revisit only with product sign-off.
- Do not compute game/analysis data inside paint, mutate `MoveData`/history in view models, or call `Lizzie.frame.refresh()` from a data-model builder.
- Do not add hard-coded colours/fonts/sizes in new paint code; tokens or theme override only. No pure white/black text; no full-row 50–120 alpha rainbow fills.
- Do not display `0.0`/`#  ` placeholders for unknown data; use `—`/omitted/designed states.
- Do not change engine protocols, analysis logic, SGF, config semantics, menu commands, or shortcuts. New keyboard paths must be opt-in and conflict-checked with `Input`.
- Do not use dark palette inside the light FlatLaf detached windows unless the window chrome is also re-themed; use Paper there.
