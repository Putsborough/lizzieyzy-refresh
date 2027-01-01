# Super Hawk-Eye (超级鹰眼 / MoveListFrame) — Jade Ink reset (task-15)

Round-2 UI refresh of the Super Hawk-Eye window to the Studio / Jade Ink language. Scope: only
`gui/MoveListFrame.java`, new `ui/hawkeye/**`, `tests/HawkEyeUiSmoke.java` and `docs/screenshots/hawkeye-*.png`.
No changes to LizzieFrame, ui/data, ui/workbench, Config, analysis/Board or engine code; all data models,
thresholds, click handlers, context menus, export actions, timers and window behaviour are the original ones.

## What changed

### New `featurecat.lizzie.ui.hawkeye` package
| file | role |
|---|---|
| `HawkEyeTheme` | Jade Ink palette (deep ink BG, cards, teal accent, dark-bg-readable diff colours), cached `RefreshFonts` typography, dark table/header theming with slim `WorkbenchScrollBarUI`, checkbox/field/combo/chip/icon-button styling, small vector chevron/gear icons. |
| `HawkEyeHeader` | 76 px painted header: jade-stone logo, `超级鹰眼 / SUPER HAWK-EYE` + review-mode pill, game context (players · result, file/title) and six live chips (total moves, analyzed, black/white match %, avg winrate/score loss) + shortcut hint. |
| `HawkEyeSegmentedBar` | Custom-painted segmented nav (selected teal pill, hover state, hit-testing, proportional shrink + ellipsis at narrow widths, non-focusable so board/HawkEye shortcuts keep working). Drives the backing `JTabbedPane.setSelectedIndex`, synced both ways. |
| `HawkEyeTabbedPaneUI` | `BasicTabbedPaneUI` subclass with the legacy tab strip hidden (zero height): keeps content/selection/change-listener behaviour intact while the segmented bar is the visible navigation. |
| `HawkEyeComboBoxUI` | Dark combo UI for the branch selector (pale text + chevron on ink input). |
| `HawkEyeCard` | Rounded card surface (fill + hairline + top sheen) used for the top view card, filter band and bottom chart card. |
| `HawkEyeEmptyState` | Empty-state overlay (jade ring badge + title + hint) for tables via `JLayer<JScrollPane>` (paints only while the table has 0 rows) and for the main chart when the game has no analysed moves. |
| `HawkEyeChart` | Jade chart palette (`BG/SURFACE/GRID/AXIS/TEXT/BAR_BLACK/BAR_WHITE` + semantic diff hues & deep fill tones) and the role-aware legacy-color resolver. |
| `HawkEyeChartGraphics` | Delegating `Graphics2D` that translates every legacy chart `setColor`/fill/text/line into the Jade chart palette on the fly (fills vs text vs lines resolved separately; text inside a light bar switches to dark ink). |

### `MoveListFrame`
- Content pane rebuilt as: `HawkEyeHeader` → top card (`HawkEyeSegmentedBar` for 统计信息/简易列表/详细列表 →
  dark `JTable` view → themed filter band) → bottom card (`HawkEyeSegmentedBar` for the 9 chart tabs → original
  chart panels + `matchPanelmin` parameter row). Native window title bar / icon / always-on-top / closing and
  the `Y/U/Space/Q` key handling are unchanged.
- **Tables**: `table`, `minTable1`, `minTable2` get 32/30 px rows, no grid lines, zebra ink rows, dark 30 px
  headers, centered values, slim dark scrollbars. New `HawkEyeDetailRenderer` / `HawkEyeMinRenderer` keep the
  same threshold → colour semantics (gain / 5 worst buckets / good) but map to bright dark-bg colours; the
  current-node & clicked-blow highlights are Jade-tinted. Legacy renderer classes left in place unused.
- **Filter band**: kept every original control in the same `filterPanel` (checkbox models, text fields,
  document listeners, branch combo, threshold buttons, hide-list/details/settings buttons) but re-laid out as
  a rounded surface with dark checkboxes (custom check icons), dark numeric capsules, chip buttons and
  vector icons (chevrons / gear) replacing the legacy black PNGs. Invalid-input background resets now use
  theme `ERROR_BG`/`INPUT_BG` instead of `Color.RED`/`Color.WHITE`.
- **Statistics tab**: nested loss panel gets its own small segmented bar (`目数损失 / 胜率损失`) in the shell;
  the legacy `drawKeyPanel` / `drawLossPanel` canvases themselves are preserved as-is.
- **Default view**: a fresh profile (no persisted `movelist-selected-indextop`) now opens on the full 详细列表
  table; an explicit saved choice is always respected.
- **Header data**: `updateHawkEyeHeader()` (called from the existing refresh timer + after install) walks the
  current/matched branch and computes total moves, analysed count, black/white match % (`isMatchAi`), average
  |winrateDiff| and |scoreMeanDiff|; game context comes from `GameInfo` (players/result/save file). Nothing is
  persisted or mutated.
- `reSetLoc()` accounts for the new header/nav rows (bottom chart height ≈ `getHeight()/4 + 40`, the
  hide-list mode hides nav/filter/top view and lets the chart card expand); `setPanel()` re-applies parameter
  row styling after each bottom-tab switch.

### Round 2 (task-18): Jade reskin of the legacy chart canvases & statistics panels
The remaining light-grey canvases are now Jade too, with **no changes to data/geometry logic**:
`draw(...)` (all 9 bottom chart tabs), `drawKeyPanel(...)`, `drawLossPanel(...)` and `drawMin(...)` (summary,
legend and parameter rows) each start with `g = HawkEyeChart.wrap(g)`, and every legacy color they set
(including inside the shared helpers `drawRectWithValue` / `drawStringMid` / `drawString`) is translated:

- surfaces: `(150,150,150)` / `(200,200,200)` / `(190,190,190)` → ink chart `BG`; `(170,170,170)` → `SURFACE`;
  `(220,220,220)` → `SURFACE_2`; `(238,221,130)` → `ROW_HI`.
- player bars/markers: `Color.BLACK` fills → `BAR_BLACK` (deep teal slate, `#2D6A77`), `Color.WHITE` fills →
  `BAR_WHITE` (soft slate, `#A9C4CF`); text inside a pale bar switches to dark ink, text elsewhere is pale.
- grid/axes: white / light-gray / gray **lines** → dim translucent `GRID` / `GRID_STRONG` / `AXIS`; text stays
  pale (`TEXT`), small captions muted.
- semantic diff palette: the legacy 6-step accuracy/loss colors → Jade ramp
  `GAIN(teal) / GOOD(green) / T1(yellow) / T2(amber) / T3(orange) / T4(red) / T5(pink)`; loss-distribution
  bucket fills use deeper tones (`FILL_GOOD/LIME/YELLOW/ORANGE/RED/PURPLE`) so the pale value labels stay
  readable. Named colors (yellow/orange/cyan/red/magenta/blue/pink) map to the matching Jade hues.
- translucent legacy overlays: blue match blocks → teal alpha, green match blocks → green alpha, dark hint
  text → pale, black/white data lines → distinct teal / soft-amber lines.

Because the translation happens inside a delegating `Graphics2D`, all 9 `draw` branches, the 2 loss panels and
the key/accuracy panel are covered uniformly; only the color values change. No hit-testing/click code exists
inside these painters (it lives in `mouseClicked`/`mouseMoved`, untouched).

## Verified
- `scripts/build-refresh.ps1` OK (`dist/lizzieyzy-refresh.jar`, 7,329 entries).
- `HawkEyeUiSmoke` (headless, **98 assertions**): header paint/context/stats/labels, segmented bar hit-testing +
  synthetic mouse-press selection + sync + 9-label layout at 1132/560 px, checkbox/icon theme, table/header/
  scrollbar theming, empty-state paint + JLayer wrap, card paint, plus the full `HawkEyeChart.resolve` legacy
  palette matrix (surfaces, bars, text, grid, diff hues, alpha overlays) and a painted `HawkEyeChartGraphics`
  test (fill BAR_WHITE/BAR_BLACK, dark text inside pale bar, pale text inside dark bar / on bg, white line→dim
  grid).
- Live (isolated `E:\code\_run\hawkeye` copy of the showcase run dir; `PrintWindow` captures):
  - 1180×840, fresh default → 详细列表 detail table + Jade 胜率吻合图 (`docs/screenshots/hawkeye-jade-detail.png`).
  - `movelist-selected-indextop=0` → Jade 统计信息 (key/accuracy panel + loss panels) + Jade chart
    (`docs/screenshots/hawkeye-jade-stats.png`).
  - `movelist-selected-indextop=1` → 简易列表 two dark mini tables + Jade 胜率吻合图
    (`docs/screenshots/hawkeye-jade-simple.png`).
  - Jade chart tabs captured live: 分段吻合度 histogram (`hawkeye-jade-chart-stage.png`),
    胜率损失统计 (`hawkeye-jade-chart-winloss-stat.png`), 翻车现场(胜率) (`hawkeye-jade-chart-bigmistake.png`).
  - live click-through on the bottom segmented bar verified tab switching (胜率吻合 → 分段吻合度;
    further tab captures done via config-driven launch because the shared-desktop foreground is flaky).
  - before (legacy light charts/stats): `docs/screenshots/hawkeye-before-legacy.png`.
  - Opened via the original `Y` binding after `Build → 超级鹰眼` flow; app stayed alive with no stderr; main
    window, title, menu, board, chart panels and table actions all continue to work.
- Regression tests: existing `WorkbenchGeometryTest`, `StudioDataIntegrationTest`, `RefreshSmoke`,
  `WinrateChartTest` still pass.

## Not done in this slice / next steps
- Chart/stat canvases are reskinned by color translation only; geometry, labels, metrics and coordinate
  layout are the original ones. That keeps behavior exact but means the legacy dense chart typography /
  information density remains (no new chart components or responsive relayout).
- A few legacy label colors were semantically overloaded (e.g. black text could be a caption or an
  on-white-bar value); the resolver handles this via fill-bounds-aware contrast, so an unusual custom paint
  path outside `draw/drawKeyPanel/drawLossPanel/drawMin` would fall back to the generic luminance mapping.
- Live mouse clicking on the segmented bar was verified for the first switch; further tab captures were
  config-driven (`movelist-selected-index`), because the shared desktop sometimes blocks foreground /
  window overlap. Headless smoke covers hit-testing + synthetic selection.
- Fresh profiles still default to 详细列表 (kept from round 1; the stats view is also fully Jade now, so this
  is a preference, not a workaround).
- Bottom chart tabs keep their original mouse interactions/icons because `matchPanel`/`matchPanelmin` logic
  is unchanged; only the surrounding card/nav styling is new.
- Live mouse-click switching of the segmented bars could not be exercised via system mouse on the shared
  desktop (window overlap); it is covered by synthetic `MouseEvent` dispatch in `HawkEyeUiSmoke`, and by the
  config-driven tab selection in the live captures.
- Language: new chrome labels are bilingual (Chinese + English fallback) chosen from `Lizzie.config.isChinese`;
  no new bundle keys were added (other agents own l10n).
