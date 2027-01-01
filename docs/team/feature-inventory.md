# Feature Inventory — LizzieYzy original UI (pre-redesign baseline)

Status: evidence-based, read-only inventory of the original Swing UI. Written 2026-12-31 for the
frontend-layout refresh. No source files were changed.

Primary sources read: `gui/Menu.java`, `gui/BottomToolbar.java`, `gui/LizzieFrame.java`,
`gui/Input.java`, `gui/RightClickMenu*.java`, the dialog/window classes named below, and
`Config.java`/`Lizzie.java` for state and startup contracts. Resource labels are from
`src/main/resources/l10n/DisplayStrings.properties` (the English resource is the default bundle).
Line numbers are anchors into the current tree, not API.

> **How to use this file.** Sections 1–2 are the feature-area inventory. Section 3 is the verified
> keyboard/mouse map. Section 4 lists cross-class state contracts that the new frontend must keep
> (or deliberately replace). Section 5 is the coupling/hazard register. Section 6 is a coverage
> checklist for acceptance. Appendix A is a generated leaf index of the main menu tree.

---

## 0. Executive summary (the red lines)

1. The original frontend is not just a frame around a board. It is a **command surface** over
   singletons (`Lizzie.frame`, `Lizzie.board`, `Lizzie.config`, `Lizzie.leelaz`,
   `Lizzie.leelaz2`, `Lizzie.engineManager`), and dozens of other classes read/write
   `LizzieFrame.menu.*` and `LizzieFrame.toolbar.*` directly (Section 5.1).
2. Every action in this inventory is reachable through one of six surfaces:
   **menu bar**, **top toolbar (`Menu.doubleMenu`, visible when `showDoubleMenu`)**,
   **bottom toolbar (`BottomToolbar`)**, **board mouse/keyboard (`Input`)**, **right-click
   context menus**, or **auxiliary windows/dialogs**.
3. A replacement layout may re-group, dock, collapse or resize surfaces, but it must keep a
   discoverable path to every feature in Section 6. The safest seam is: new controls call the
   **existing public methods on `LizzieFrame` / `Board` / `Config` / `EngineManager`** (or
   `LizzieFrame.menu.*.doClick()` / toolbar object methods for legacy entry points) instead of
   duplicating logic.
4. Several surfaces are **deliberately stale or disabled in this snapshot** and should not be
   “fixed” accidentally; see Section 2.21 (Share) and Section 5.8 (deprecated toolbar / stale
   help text).
5. The most dangerous coupling is not the board painting: it is **engine-game / double-engine /
   analysis mode state stored on `BottomToolbar` fields and `Config.extraMode`**, and the
   **focus-based key listener on `mainPanel`**. A new shell that visually replaces the frame
   without a compatibility adapter will break background code paths even if it looks complete.

---

## 1. Original UI surface map

### 1.1 Window chrome and top-level menus

`LizzieFrame` is a `JFrame`; `LizzieFrame.menu` (`Menu extends JMenuBar`) is installed with
`setJMenuBar(menu)` (`LizzieFrame.java:894`). The menu bar is built once in the `Menu`
constructor (`Menu.java:155`) and mutated later by `updateMenuStatus*`, `updateEngineMenu*`,
`updateMenuAfterEngine`, `doubleMenu`, etc.

Top-level menus in code order:

| # | Menu key | Label | Notes |
|---|---|---|---|
| 1 | `Menu.fileMenu` | File | New/Open/Recent/Online/Save variants/Save-load/Clipboard/Load komi/Exit |
| 2 | `Menu.viewMenu` | View | Panels, toolbars, board position, coordinates, move numbers/rank, candidates info, next-move hint, auto play, view modes, graph/board/Kata settings |
| 3 | `Menu.game` | Game | New games, continue vs AI, score mode, AI time, stop/pause, engine-game controls, manual intervention, play best, pass, flatten, ladder |
| 4 | `Menu.analyze` | Analyze | Ponder, hawk eye, tsumego, auto/batch/flash analysis, heatmap, policy, estimate, cache clearing |
| 5 | `Menu.edit` | Edit | Stone add/insert, edit options, clear, main-branch edits, delete/undo/redo, game info, board size, symmetry |
| 6 | `Menu.sync` | Sync | Yike live/room, Tencent/Fox kifu, board-sync tools, live-sync options |
| 7 | `Menu.help` | Help | Check update, manual, about |
| 8 | `Menu.quickLinks` | QuickLinks | External program launcher, hidden by default (`showQuickLinks=false`) |
| 9 | `Menu.settings` | Settings | Engine management, rules/params, init settings, config, theme, language, fonts, looks, sound, contribute visibility |
| 10 | `Menu.contributeMenu` | Contribute | KataGo distributed training; visibility controlled by `config.showContribute` |
| 11 | `engineMenu` / `engineMenu2` | current engine name / second engine | Dynamically built engine switch / restart / shutdown menus; appended at `Menu.java:5383-5391` |
| — | `shareKifu` | Share | **Built but its `add` is commented out** (`Menu.java:3874`); handlers are currently no-ops (Section 2.21) |

`Menu.topToolBar` / `Menu.bottomToolBar` / `Menu.panel` etc. in this doc are **submenus**, not
other top-level bars.

### 1.2 Top toolbar (“double menu”, `Menu.doubleMenu`)

`LizzieFrame.topPanel` is a `JToolBar` in the layered pane. It is populated by
`Menu.doubleMenu(boolean)` (`Menu.java:7485`) and is re-created on mode/config changes. It is
controlled by `Config.showDoubleMenu` (default true), `showTopToolBar` (Separated / Combined in
menu / Invisible) and `autoWrapToolBar`. When shown, the same controls are reachable through
View → Tool bar → Top tool bar / Custom items.

Default top-toolbar groups (source `Menu.java:7493-8670`, `9073-9370`):

| Group | Controls (labels / tooltip keys) | Handler |
|---|---|---|
| File & analysis | New file (`Menu.btnNewFile`), Open (`btnOpen`), Save (`btnSave`), Flash analyze (`btnAnalyze.btnFlashAnalyze`), Auto analyze (`btnAnalyze.toolTipText`), Hawk eye (`btnHawkeye`) | `newEmptyBoard`, `openFile`, `saveOriFile`, flash menu, `StartAnaDialog`, `toggleBadMoves` |
| Branch / turn | Set as main (`btnSetMain`), Back to main (`btnBackMain`), Change turn (`btnChangeTurn`), independent game control panel (`btnContrlPanel`) | `setAsMain`, `moveToMainTrunk`, `board.changeNextTurn`, `openController` |
| Markup | Markup toggle + label, label-number, circle, X, square, triangle, eraser, clear, free drawing | `setMarkupType`, clear SGF markup properties, `drawPainting` |
| Stone placement | Add black, Add white, Play alternately, Pass | `Input.insert=0` + `frame.blackorwhite` / `board.pass` |
| Analysis region | Allow region, Allow-more popup (all/one/custom count), Avoid region, Avoid-more popup, Clear region | `Input.selectMode`, `frame.selectForceAllow`, `LizzieFrame.allowcoords/avoidcoords` |
| Game controller | New game, Pause/continue, Resign, Stop game (when engine game / related state) | `doubleMenuNewGame`, `pauseGame`, `doubleMenuResign`, `stopEngineGame` |
| Komi / KataGo params | Komi spinner + set dialog, PDA field, WRN field, `chkPDA`/`chkWRN`, “more” popup | `SetKomi`, `SetKataPDA`, `SetKataEngines`, `Menu.setPda` etc. |
| Limits | Max analyze time (`chkTime` + text), max playouts (`chkPlayOut` + text) | `Menu` field listeners → `Leelaz` limits; `refreshLimitStatus` |
| Display filters | Analyze (black/white checkboxes), Candidate (show black/white), WinRate, Visits, ScoreLead | `Menu.chkShowWinrate/Playouts/Score`, `chkShowBlack/White`, `chkAnalyzeBlack/White`; `FirstUseSettings` reads these |
| Settings shortcuts | Rules, Tsumego, engine parameters, board size, save/load | `setRules`, `openTsumego`, `setLzSaiEngine`, `SetBoardSize`, `showTempGamePanel` |

`Menu.doubleMenu` also builds a compact/full “Combined in menu” variant and, when
`showBasicBtn` is false, hides the basic-button row. `Menu.updateMenuAfterEngine` and
`Menu.setKomiPanelInDoubleMenu` add engine-dependent controls (new game / stop / pause / resign
and komi panel) dynamically. Do not assume this toolbar exists while reading feature code:
`LizzieFrame.menu.doubleMenu(false)` is called by many toggles.

### 1.3 Bottom toolbar (`BottomToolbar`)

`LizzieFrame.toolbar` (`BottomToolbar extends JPanel`, `BottomToolbar.java:277`) is a manually
laid-out panel with three swappable/ordered modules (`anaPanelOrder`, `enginePkOrder`,
`autoPlayOrder`; configured by `ToolbarPositionConfig`). Its buttons can be hidden individually
from View → Tool bar → Bottom tool bar → Custom items. Buttons are disabled/faded by
`setButtonVisiable()` when irrelevant (e.g. no engine).

Main button row (all are `add(custom)` items in `Menu.java:4589-4870`):

| Button key | English label | Handler |
|---|---|---|
| file | Open file | `frame.openFile()` |
| `savefile` | Save | `frame.saveOriFile()` |
| `refresh` | Refresh | `frame.refreshCurrentMove()` |
| `share` | Share (popup) | share-current / batch-share (currently no-op handlers), edit-history-remote, search-public |
| `flashAnalyze` | Flash analyze (popup) | all game / part / all branches / settings |
| liveButton | Live (popup) | Yike live, Yike room, Fox kifu, Java sync, C# board sync |
| `badMoves` | Hawk eye | `frame.toggleBadMoves()` |
| `analyse` | Analyze / stop | `frame.togglePonderMannul()` |
| `kataEstimate` | Kata estimate | `frame.toggleShowKataEstimate()` |
| `batchOpen` | Batch analyze (popup) | auto analyze, batch analyze, batch analyze (Flash), stop auto analysis, batch table |
| `countButton` | Estimate | resets Kata estimate overlay, `frame.countstones(true)` |
| `finalScore` | Final score | `frame.toggleScoreMode()` |
| `heatMap` | Raw net | `leelaz.toggleHeatmap(false)` |
| `analyzeList` | Candidate list | `frame.toggleBestMoves()` |
| `move` | Move number | `config.toggleShowMoveNumber()` |
| `moveRank` | Move rank | `config.toggleShowMoveRankMark()` |
| `coords` | Coordinates | `config.toggleCoordinates()` |
| `tryPlay` | Try play | `frame.tryPlay(true)` |
| `setMain` / `backMain` | Set / back to main branch | `frame.setAsMain()` / `moveToMainTrunk()` |
| `deleteMove` | Delete move | `board.deleteMoveNoHint()` |
| `clearButton` | Clear board | `frame.newEmptyBoard()` |
| `autoPlay` | Auto play | opens `AutoPlay` dialog |
| first/last/back/forward etc. | `|<`, `>|`, `<<`, `<`, `>`, `>>`, goto field | `firstMove`, `lastMove`, `undo(10)`, `undo(1)`, `redo(1)`, `redo(10)`, `goToMoveNumberBeyondBranch` |
| `leftMove` / `rightMove` | toolbar alignment arrows (small hidden buttons) | set `rightMode`, re-layout toolbar and persist |

Expandable panels built into the bottom toolbar (important feature surfaces, not just status):

- **Auto analysis panel** (`anaPanel`): `chkAutoAnalyse`, `start` (Start/Stop), `chkAnaTime` +
  `txtAnaTime`, `chkAnaPlayouts` + `txtAnaPlayouts`, `chkAnaFirstPlayouts` +
  `txtAnaFirstPlayouts`, `chkAnaAutoSave`, `chkAnaBlack`, `chkAnaWhite`, first/last move fields,
  stop/pause (`btnStop`? see `stopAutoAna`), plus interaction with `StartAnaDialog`.
- **Auto play panel** (`autoPlayPanel`): `chkAutoPlay`, `chkAutoPlayBlack`, `chkAutoPlayWhite`,
  `chkAutoPlayTime` + `txtAutoPlayTime`, `chkAutoPlayPlayouts` + `txtAutoPlayPlayouts`,
  `chkAutoPlayFirstPlayouts` + `txtAutoPlayFirstPlayouts`; also `chkAutoMain`/`chkAutoSub`,
  `txtAutoMain`/`txtAutoSub` (auto replay main/sub-board).
- **Engine PK panel** (`enginePkPanel`): `chkenginePk`, `enginePkBlack`/`enginePkWhite`
  combo boxes (with engine icons), `chkenginePkTime` + `txtenginePkTime`/
  `txtenginePkTimeWhite`, `chkenginePkPlayouts` + `txtenginePkPlayputs`/
  `txtenginePkPlayputsWhite`, `chkenginePkFirstPlayputs` + `txtenginePkFirstPlayputs`/
  `txtenginePkFirstPlayputsWhite`, `chkenginePkBatch` + `txtenginePkBatch`,
  `chkenginePkContinue`, `chkenginePkPlayouts`, `chkenginePkTime`,
  `btnStartPk` (Start/Stop) → `startEngineGame()` / `stopEngineGame()`, `btnEnginePkConfig` →
  `EnginePkConfig`, `btnEnginePkStop` (Pause), `btnEngineMannul` → `Manual`, results label
  `lblenginePkResult`, `isGenmoveToolbar`, `isEngineGameHandicapToolbar`,
  `isRandomMove`, `randomMove`, `randomDiffWinrate`, `maxGameMoves`, `checkGameMaxMove`,
  `enginePkSaveWinrate`, `AutosavePk`, `exChangeToolbar`, `batchPkNameToolbar`, etc.

Most of these fields are **public and written by other classes** (`NewEngineGameDialog`,
`EnginePkConfig`, `StartAnaDialog`, `AutoPlay`, `NewAnaGameDialog`, `SetAiTimes`, `ReadBoard`,
`Leelaz`, `EngineManager`, `Config`, `Board`). See Section 5.1 for the dependency list.

### 1.4 Main-window panel / overlay inventory

The workbench is one custom-painted `mainPanel` (absolute positions computed in
`LizzieFrame.paintMianPanel` / `reSetLoc`) plus sibling components on a `JLayeredPane`
(`basePanel`) in z-order (`LizzieFrame.java:1554-1605`):

`commentBlunderControlPane` > `tempGamePanelAll` > `varTreeScrollPane` > `listScrollpane` >
`blunderContentPane` > `commentEditPane` > `commentScrollPane` > `topPanel` > `toolbar` >
`mainPanel`.

| Region / feature | UI | Enable / toggle | Notes |
|---|---|---|---|
| Main board with candidates, ownership, winrate/score text, move numbers, coordinates, markup, heatmap, policy, estimate overlay, rank marks, stone indicator | painted `BoardRenderer` (or `BoardRenderer` instances 1/2) | Always visible in non-min modes | Painting also draws board name/player, move stats, status hints etc. |
| Sub board (next-move / variation preview, or raw-net board) | `subBoardRenderer` (and 2/3/4 in MultiView) | View→Panel→Sub board; Alt+Z; Shift+F large; Ctrl+F large subboard; `subBoardSettings` | click / wheel switch variation; right-click toggles; only one of variation vs raw |
| Winrate graph | `winrateGraph` | Alt+W; Ctrl+W large; View→Panel→WinRate graph | black / both perspective; winrate/score line; blunder bar; mouse-over info; save screenshot |
| Candidate list table (main-window) | `listScrollpane` / `listTable` custom model | Alt+G; View→Panel→Candidates list panel | sortable rows; click shows variation; data from `MoveData`/best moves; hidden automatically in some extra modes and when large winrate; options in “Candidates info” |
| Comment / info panel | `commentScrollPane`, `commentTextPane`/`commentTextArea`; `blunderContentPane`; `commentBlunderControlPane` | Alt+T; View→Panel→Comment panel | HTML/SGF comment rendering, editable comment editor overlay, blunder list, “only after/black/white” filters and threshold button; buttons for “comment/blunder” tabs |
| Variation graph | `varTreeScrollPane`, custom `VariationTree`/`VariationTreeBig` | Shift+G; View→Panel→Variation panel | click node to navigate; move numbers; node colors/comments; max tree width & ignore-out-of-width settings |
| Captured stones / information | `minScrollpaneBlack/White` + `tablePanelMinBlack/White` | View→Panel→Information panel | captured-stone tables, “<span>min</span>” / games statistics; tables filter rows |
| Status / engine state | left-bottom drawn status, title bar winrate/visits | View→Panel→Status panel; title drawing | `show-status`, title prefix/suffix show engine, visits, winrate, player names |
| Temporary game save/load | `tempGamePanelAll` overlay | File→Save and load; top-toolbar save/load button | add/save/load/delete/all-delete temp games; restore previous panels on close |
| Comment edit | `commentEditPane` + `JIMSendTextPane` | double-click comment editor / after move / `appendComment` | adding comments; SGF write-back |
| Board editor overlays | markup, draw painting (`DrawPainting`), allow/avoid region rectangle, temporary board | top toolbar / Input | see 2.4 |
| GTP console | separate `GtpConsolePane` (persisted) | E; View→Panel→Gtp panel; engine-game E | see 2.20 |
| Independent game controller | separate `Controller` window (persisted if open) | top toolbar / View→Panel→Independent game control panel; `--` startup | 8 buttons: `|<`, `>|`, `<<` (undo 5), `>>` (redo 5), `<`, `>`, Back to main, Free drawing |
| Independent main board / sub board / extra board | `IndependentMainBoard`, `IndependentSubBoard`, `FloatBoard` | View→Panel→Independent main board (Alt+Q) / with origin board / Independent sub board (Alt+A); Alt+7 both; startup persisted; extra mode float board | separate windows with their own renderer, input listener, always-on-top; mirrored navigation state |
| Shortcut help overlay | `showControls` overlay | hold X (`Input.java:549-566`; released at 797-800) | draws the `LizzieFrame.commands` list; **text is stale vs Input.java**, see 5.8 |
| Board position | ratio `BoardPositionProportion` (0..8) | `[` / `]` | shifts main board position; persisted config |
| Board name / player title / result | title bar and painted board text | `showNameInBoard`, `show-title...`; Game info dialog | updates via `updateTitle`, `setPlayers`, `setResult` |

The main window is therefore not a grid of independent components: most regions are **painted
inside `mainPanel`** and their mouse hit-tests are coordinate checks in `Input` →
`LizzieFrame.onMouseMoved / onMousePressed / processPressOnSub / processMouseMoveOnWinrateGraph`
using fields `boardX/Y`, `maxSize`, `subBoardXmouse/...`, `grx/gry/grw/grh`, `statx/...`,
`varTree*`, `listTable` bounds. See 5.3.

### 1.5 Auxiliary windows / dialogs (entry and role)

| Window / class | Opened from | Role (features) |
|---|---|---|
| `NewGameDialog` | `startNewGame`; Game→New game (Genmove mode) (N); top-toolbar new game | Start a genmove-mode human-vs-AI game: side, continue current game, handicap/free handicap, komi, AI time, KataGo time settings, visits/playouts limits, ponder, “enter play mode” (no winrate/variation) |
| `NewAnaGameDialog` | `startAnalyzeGameDialog`; Game→New game (Analyze mode) (Alt+N) | Start an analyze-mode game: engine, raw-net-only, time/visits/best-move visits, ponder, random opening (`SetAnaGameRandomStart`), resign condition, disable WRN, play mode, show candidates, auto-save (Lizzie/MyGames) |
| `NewEngineGameDialog` | `startEngineGameDialog`; Game→New engine game (Alt+E); top toolbar | Configure engine-vs-engine: choose engines/settings for black & white, load SGF opening / multi-SGF (in order/random), time, total visits, best-move visits, komi, handicap (19x19), continue current board, batch games, advance time, allow ponder, start |
| `EnginePkConfig` | NewEngineGameDialog “MoreSettings”, bottom toolbar PK config | Engine-game advanced config: resign thresholds, exchange colors, random move thresholds, batch folder name/start number, Genmove vs Analyze mode, max moves, save game/save winrate images, candidate display (current/previous, only best), timing etc. |
| `StartAnaDialog` | Auto analyze (A / toolbar / menu); batch open (`openFileWithAna`) | Auto-analysis settings: start/end move, total visits, best-candidate visits, time per move, black/white, all branches, enhance-on-big-difference (`SetDiffAnalyze`), exit if paused, auto save; Start/Stop; also used as batch-analysis settings dialog |
| `AutoPlay` | Ctrl+A / menu / toolbar button | Auto-play intervals for main board (sec), sub board (ms), first whole variation (sec), branch (ms); play best candidate / continue with best candidate at end |
| `SetAiTimes` | Game→AI time use settings | AI time per move + visits/playouts settings during a game/AI auto-play; includes analyze mode labels |
| `Manual` | Game→Intervention; bottom PK panel `btnEngineMannul` | Engine-game manual intervention (take over colour, play moves, etc.) |
| `AnalysisFrame` (1, 2) | `toggleBestMoves` (U / toolbar “Candidates list” / view menu) | Independent Candidates list window: list/graph modes, current/mouse-point filters, columns (sort, coord, LCB, winrate, visits, %, policy, score lead, stdev), total visits/max visits/concentration; click shows variation; up/down keys/Q always-on-top; one per engine in double-engine mode |
| `MoveListFrame` (1, 2) | `toggleBadMoves` (Y / toolbar “Hawk eye” / view menu) | HawkEye window — see 2.9; one per engine in double-engine mode |
| `AnalysisTable` | `openAnalysisTable`; menu/toolbar batch table | Batch-analysis progress queue: add files, clear, reorder up/down/delete, start/stop, pause/go, current row; Flash vs normal labels |
| `AnalysisSettings` | `flashAnalyzeSettings`; menu/toolbar flash settings | Flash analysis engine command, MaxVisits, rules (use current/specific), always override, preload, auto-exit, re-analyze |
| `AnalysisPartGame` | `flashAnalyzePart` | “Flash Analyze” partial-game dialog (start/end moves) |
| `AnalysisEngine` / `AnalysisPartGame` / `AnalysisSettings` | above | KataGo analysis-mode engine (`kata-analyze`) used by Flash and batch; separate from main `Leelaz` |
| `EstimateResults` | `countstones` (/ or numpad .) | Estimate (KataGo or Zen): area/territory modes, auto-estimate, stop, hide, lead/stones counts. Title: “Estimate(without komi)” |
| `SetEstimateParam` | Estimate → Settings | Estimate engine: Zen vs KataGo command, threshold, remote-engine settings |
| `ScoreResult` + score mode | Ctrl+Q; final-score toolbar/menu | Final score mode: click dead stones/empty points on board, area vs territory toggle, recalculate, confirm; adds result to game info; `startFinalScore`/`endFinalScore`; black/white score labels |
| `GtpConsolePane` | E; startup persisted; engine-game E | Raw GTP console; see 2.20 |
| `FastCommands` | GTP console “Commands” | list/send saved command shortcuts, reset |
| `MovenumberDialog` | View→Move number→Custom | custom number of move numbers to show on board |
| `SetKomi` | top-toolbar komi spinner; `GtpConsolePane` komi; GameInfo | set komi |
| `GameInfoDialog` | I; Edit→Edit game info; title editing | edit players, result, komi, rules, handicap, date etc. and writes SGF root; recomputes komi from SGF if configured |
| `SetBoardSize` | Ctrl+I; top toolbar / Edit menu | change board size (and reopen board) |
| `SetKataRules` | Shift+D; top toolbar Rules / Settings→engine rules | live-engine rules (KataGo ≥1.3); `SetAnalysisRules` for analysis engine rules |
| `SetKataEngines` | Alt+X / Settings→Engines; top toolbar Params | engine-management dialog incl. KataGo parameters, PDA/WRN, remote engine config; `LizzieFrame.openMoreEngineDialog()` → `MoreEngines` |
| `SetLeelaEngines` | engine management | Leela/Sai engine advanced params; `SetKataEngines` etc. |
| `SetKataPDA` | top-toolbar “more” popup; `Menu.setPda` | set dynamic/static playoutDoublingAdvantage |
| `SetFrameFontSize` | Settings→font size→Other | custom UI font size |
| `SetReplayTime` | View→Candidates info→set replay interval | variation replay interval (hotkey R on mouse over) |
| `SetDelayShowCandidates` | View→Candidates info→Set Delay | candidate display delay |
| `SuggestionInfoOrderSettings` | View→Candidates info→Custom order | order/visibility of candidate info fields; calls `Menu.refreshDoubleMoveInfoStatus` |
| `ToolbarPositionConfig` | View→Tool bar→Detailed toolbar→module order | order of bottom-toolbar modules |
| `FirstUseSettings` | First run / Settings→Initialization settings | one-page wizard for most display/language/looks/cache/limits/engine defaults |
| `ConfigDialog2` | Shift+X / Settings→Config; Settings→Theme; Help→About | tabbed comprehensive settings: UI, Theme, About — see 2.22 |
| `SetFrameFontSize`, `SetCustomMode` | Settings / view custom modes | custom view mode 1/2 configuration (see 2.5) |
| `OtherPrograms` | QuickLinks→settings | manage external quick-launch programs (`ProgramData`, `FastLink`) |
| `CheckVersion` | Help→Check update | network version check dialog |
| `TsumeGoFrame`, `CaptureTsumeGoFrame`, `CaptureTsumeGoSettings` | see 2.14 | Tsumego helpers |
| `ReadBoard`, `FoxKifuDownload`, `BrowserFrame`, `OnlineDialog` | see 2.17 | Sync / live / kifu retrieval |
| `ContributeView`, `ContributeSettings` | see 2.18 | distributed training |
| `ShareFrame`, `BatchShareFrame`, `EditShareFrame`, `ShareMessage`, `PrivateKifuSearch`, `PublicKifuSearch`, `Loggin`, `SetShareLabel` | see 2.21 | sharing / kifu search; current/batch share are disabled in this snapshot |
| `IndependentMainBoard`, `IndependentSubBoard`, `FloatBoard` | see 1.4 / 2.5 | detached boards |
| `Controller`, `FastCommands`, `Manual`, `AutoPlay`, `WaitForAnalysis` | above | helper windows |

Notifications use `Message`, `SMessage`, `ShareMessage`, `HtmlMessage`, `Utils.showMsg*`; these are
modal/non-modal message windows, not just toasts. `WaitForAnalysis` blocks while flash/batch load
finishes.

---

## 2. Feature-area catalog

Each area lists: **UI entry points**, **handlers/actions**, **shortcuts**, and **what a new
frontend must keep accessible**. “Menu →” paths are exact original labels (English; Chinese labels
are translations in the resource bundle). “Keys” are verified from `Input.java` unless noted.

### 2.1 File / SGF lifecycle

**UI entries (File menu, `Menu.java:166-434`; plus drag/open hotkeys):**

| Action | UI label (resource key) | Handler / notes | Keys |
|---|---|---|---|
| New empty board | New File (`Menu.newBoard`) | `frame.newEmptyBoard()`; may show confirm (`showNewBoardHint`) | — |
| Open SGF/web/online | Open (O); Open recent; Open from online (Q) | `frame.openFile()`; `openRecent` submenu built from `config` recent list → `frame.loadFile(file, true, false)`; `openOnlineDialog()` for live URLs | O; Ctrl+O = `openFileWithAna(false)` (batch analyze); Shift+O = Yike live; Alt+O = board sync |
| Save / Save as | Save (Ctrl+S); Save as (S); Save raw (Ctrl+Shift+S); Save raw with comment; Save raw branch (Ctrl+Alt+S) | `frame.saveOriFile()`; `LizzieFrame.saveFile(false)`; `saveFile(true)`; `saveRawFileComment()`; `saveCurrentBranch()` | Ctrl+S; S; Ctrl+Shift+S; Ctrl+Alt+S |
| Save/load temp games | Save and load | `frame.showTempGamePanel()`; add/save/delete temp games (`saveTempGame`, `addTempGame*`, `deleteTempGame`, `deleteAllTempGame`, `hideTempGamePanel`) | — |
| Screenshot files | Save main board screen (Alt+S); Save sub board screen (Shift+S); Save winRatePane screen (Shift+Alt+S) | `saveMainBoardPicture()`, `saveSubBoardPicture()`, `saveImage(statx, staty, grw*1.03, grh+stath)`; file chooser; includes board/comment/table composition | as labelled |
| Screen to clipboard | Copy Board Screen shot (Shift+C); Copy SubBoard Screen shot (Alt+C) | `saveMainBoardToClipboard()`, `copySubBoard()` | Shift+C, Alt+C |
| SGF clipboard | Copy SGF (Ctrl+C); Paste SGF (Ctrl+V) | `copySgf()`; `pasteSgf()` (reads clipboard; handles URL/SGF; may update recent) | Ctrl+C, Ctrl+V |
| Load komi from SGF | Load komi from SGF game record (checkbox) | toggles `config.readKomi`; persisted `read-komi`; affects opening | — |
| Exit | Exit; Force exit | `Lizzie.shutdown()` (auto-save-on-exit, persist config, close engines/contrib/estimate, etc.); `System.exit(0)` | — |
| Auto-resume / autoload | Startup config only | `Lizzie.start`: `autoload-default`, `autoload-last`, `autoload-empty`, `autoResume`, command-line SGF path, `read` argument (read mode) | — |
| Choose files batch | `openFileWithAna` | native `FileDialog` multi-select `*.sgf;*.gib` | Ctrl+O |
| Help manual | Help→Manual; Help→Japanese page | `openHelp()` opens `readme_<lang>.pdf` through `BrowserFrame`; Japanese opens a GitHub wiki via Desktop | — |

**Must keep reachable:** new/open/recent/open-online, all save variants, temp-game panel,
screenshots + clipboard copies, SGF copy/paste, load-komi toggle, clean shutdown/force exit,
recent-file list refresh (`updateRecentFileMenu`), open-by-startup argument (new shell must still
accept a path), and the confirmation-dialog toggles (`showNewBoardHint`, `showReplaceFileHint`).
Also keep `SGFParser`/GIB path support and encoding handling untouched.

### 2.2 Navigation, branches, variation tree

**UI entries:** bottom toolbar first/last/±1/±10/goto; goto move field; auto-play; `VariationTree`
and `VariationTreeBig`; sub-board click/wheel; mouse wheel; middle click; keyboard; MoveListFrame
row clicks (jump to move); `LizzieFrame.menu` view→main board position.

| Action | Handler | Keys/mouse |
|---|---|---|
| Next/previous move | `LizzieFrame.redo/undo(n)`, `redoNoRefresh/undoNoRefresh`; `board.nextMove/previousMove` | → / ←; ↑ / ↓; PageDown / PageUp (±10 when not showing branch); wheel down/up; `Forward/Back` toolbar |
| Next/previous branch / variation | `Input.nextBranch/previousBranch`; `frame.doBranch(±1)` when renderer is showing branch | → / ←; wheel or PgUp/PgDn while branch preview active |
| Undo/redo 10 | `LizzieFrame.undo(10)/redo(10)` | Ctrl+↑ / Ctrl+↓; PgUp / PgDn (when not branch) |
| First / last move | `frame.firstMove()`, `lastMove()` | Home / End; `|<` `>|` buttons |
| Goto move number | `board.goToMoveNumberBeyondBranch(n)` via `BottomToolbar.txtMoveNumber` + `gotomove` | type number in field + Enter / goto button |
| Back to main trunk | `frame.moveToMainTrunk()` | B (unless Alt/Ctrl) |
| Set as main branch | `frame.setAsMain()` | L |
| Reorder branch up/down | `board.moveBranchUp/Down` + `renderVarTree` | Shift+← / Shift+→ |
| Jump to comment node | `goToPreviousNodeWithComment` / `goToNextNodeWithComment` via `Input.goCommentNode` | Ctrl+Shift+↑ / Ctrl+Shift+↓ |
| Undo to child of previous variation | `undoToChildOfPreviousWithVariation` (double use: junction) | Shift+↑; Ctrl+← = undo to first parent with variations |
| Delete move / branch | `board.deleteMove()` / `deleteBranch()` | Delete/Backspace; Shift+Delete |
| Undo/redo delete (edit state) | `board.cleanedit()` / `board.reedit()`; right-click “Undo”/“Redo”/“Clear edit cache” | Edit menu / right-click |
| Variation tree clicking | `VariationTree.onClicked`; `frame.renderVarTree` | click node |
| Sub-board variation switching | `processPressOnSub`, `processSubboardMouseWheelMoved`; alt subboard (`show raw` vs `variation`) | left/right click subboard, wheel over subboard; mouse move shows candidates |
| Auto-replay branch | `replayBranch()` / `replayBranchIndependentMainBoard()`; auto main/sub (`chkAutoMain/Sub`, `txtAutoMain/Sub`) | R (hold/replay under cursor), AutoPlay dialog |
| Board position | `BoardPositionProportion` + `refreshContainer` | `[` / `]` |
| Always go to last on live sync | `config.alwaysGotoLastOnLive` toggled from Sync menu | — |

**Must keep reachable:** every navigation verb above, including branch reorder and “set main”,
comment-node jumps, move-number direct goto, mouse-wheel semantics (undo/redo normally, branch
preview when a branch is shown), sub-board navigation, variation tree click, branch replay,
auto-replay settings, and Ctrl+← “go to junction” behaviour. `Input` also skips branch stepping
while `isPlayingAgainstLeelaz`/`isAnaPlayingAgainstLeelaz`.

### 2.3 Playing moves, trying variations, playing against AI

| Feature | UI entry | Handler | Keys |
|---|---|---|---|
| Place black/white stone on empty point | left click board | `Input.mousePressed` → `frame.onClicked` → `board.place`; respects analyze-mode / engine game | left click |
| Play best move / current variation | `,`; menu Game→Make AI play a best move; hint overlay | `frame.playBestMove()` or `playCurrentVariation()`; if candidates show variations, `playCurrentVariation()` first; Alt+, = `frame.genmove()` | `,` / Alt+, / middle click |
| Try play | bottom toolbar Move; View | `frame.tryPlay(true)`; `tryPlayList`; `clearTryPlay`; title “tryTitle” | V |
| Temporary board (hide candidates while pressed) | keyboard | `startTemporaryBoard()` on key down, `stopTemporaryBoard()` on key up | hold Z |
| Pass | top toolbar; Game→Pass (P) | `board.pass()` | P |
| Double-click find move | Edit→Enable double click finding move; `config.allowDoubleClick` | `frame.onDoubleClicked` → auto place move (by engine/candidates) | double left click (when enabled) |
| Click stone review | Edit→Enable click stone review; `config.enableClickReview` | click-analysis / `onClicked` path | left click (when enabled) |
| Drag stone | Edit→Enable drag stone; `config.allowDrag` | `DraggedMoved/DraggedDragged/DraggedReleased`; `Input.Draggedmode/tempDrag` | drag |
| Add black/white without move order | top-toolbar Add black/Add white, alternate mode; right-click menu “Add black/white” | `frame.onClicked` with `frame.blackorwhite` 1/2; right click `onClickedRight`; `Input.insert=0` | top-toolbar buttons/right-click |
| Insert black/white in variation | Edit→Insert black / Insert white | sets `Input.insert` = 1/2; left click empty point → `frame.insertMove(coords, boolean)` | — (mode; click board) |
| Edit stones on occupied point | right-click occupied intersection → `RightClickMenu2` | findStone (jump to move), exchange, delete, previous move, move stone, review | right click |
| AI game setup | Game→New game→Genmove mode (N); New game→Analyze mode (Alt+N); New game→New engine game (Alt+E) | `startNewGame()` → `NewGameDialog`; `startAnalyzeGameDialog()` → `NewAnaGameDialog`; `startEngineGameDialog()` → `NewEngineGameDialog` | N, Alt+N, Alt+E |
| Continue game vs AI | Game→Continue game against AI (4 variants: genmove/analyze × AI black/white); top toolbar game controller | `continueAiPlaying(isGenmove, continueNow, playerIsB, fromShortcut)` | Enter = genmove AI plays white (player black); Alt+Enter = analyze-mode AI plays white |
| Stop AI game / ponder | bottom toolbar Analyze; menu Game→Stop game; analyze toggle | `togglePonderMannul()`; `stopAiPlayingAndPolicy()`; `isPlayingAgainstLeelaz`/`isAnaPlayingAgainstLeelaz` | Space |
| Pause/continue engine game | bottom PK stop; menu Game→Pause/continue engine game | `toolbar.btnEnginePkStop.doClick()` / `pauseGame()` | Alt+T (engine-game input listener) |
| Stop engine game | menu Game→Stop engine game; toolbar `btnStartPk` | `engineManager.stopEngineGame(-1,true)` | Alt+R (engine-game input listener) |
| Manual intervention | Game→Intervention; PK toolbar button | `new Manual()` | — |
| AI time settings | Game→AI time use settings; toolbar `chkAutoPlay*` fields | `new SetAiTimes(frame)` | — |
| Flatten all moves | Game→Flatten all moves | `frame.flattenBoard()` (irreversible) | — |
| Continue ladder | Game→Continue ladder | `board.continueLadder()`; error message if none | — |
| Play mode (no winrate/candidates) | NewGameDialog/NewAnaGameDialog “Enter play mode” | `isInPlayMode()`; play-mode flag affects drawing & input | — |
| Auto play | Ctrl+A / View→Auto play; top toolbar? | `new AutoPlay()`; `toolbar.autoPlayMain/autoPlaySub`; `autoPlay` button | Ctrl+A |

**Must keep reachable:** all three new-game flows, four “continue vs AI” variants and the
Enter/Alt+Enter shortcuts, AI-time settings, stop/pause paths, Manual intervention, best-move and
current-variation play, try-play, temporary board, pass, genmove, stone placement modes, insert
mode, double-click/drag/click-review toggles, flatten, ladder continuation, auto-play settings.
Keyboard shortcuts must still be blocked while a cursor/dialog is in a text field, and while
engine game is active (different listener).

### 2.4 Editing / SGF authoring

| Feature | UI entry | Handler / key |
|---|---|---|
| Insert move in variation | Edit→Insert black / Insert white; top toolbar stone modes | `Input.insert` (0/1/2); `frame.insertMove(coords,isBlack)` |
| Add stones / play alternately | Edit→Add black / Add white / Play alternately; top toolbar | `frame.blackorwhite=1/2/0`, icon updates in `Menu` |
| Clear board | Edit→Clear board; toolbar Clear; keyboard | `board.clear(false)` + refresh; `newEmptyBoard()`; Ctrl+Home |
| Edit game information | I; Edit→Edit game info | `GameInfoDialog`; writes SGF root (players, komi, result, rules, handicap, date…), `updateTitle` |
| Set board size | Ctrl+I; toolbar; Edit→Set board size | `SetBoardSize` → `board.reopen(w,h)`; updates toolbar/menu and engine boardsize |
| Exchange black/white | Edit→Exchange (`Ctrl+Shift+Alt+→`); input | `board.exchangeBlackWhite()` |
| Rotate right / left | Edit→Rotate right (`Ctrl+Alt+→`), left (`Ctrl+Alt+←`) | `board.SpinAndMirror(1/2)` |
| Flip | Edit→Flip horizontally (`Ctrl+Alt+↑`), vertically (`Ctrl+Alt+↓`) | `board.SpinAndMirror(3/4)` |
| Delete move / branch | Delete / Shift+Delete; Edit menu | `board.deleteMove()` / `deleteBranch()` |
| Undo/redo deletion | Edit→Undo delete/Redo delete; right-click | `board.cleanedit()/reedit()` (game info preserved) |
| Clear edit cache | Right-click “Clear edit cache” | `board.cleanedittemp` |
| Markup tools | Top toolbar Markup button + tools; menu? | `frame.setMarkupType(bool,type)`, types: 0 off, 1 label, 2 circle, 3 X, 4 square, 5 triangle, 6 eraser, 7 label-number; click board; `tryToMarkup/tryToRemoveMarkup`; stored in SGF node properties; “Clear Markups” clears node properties |
| Free drawing | Top toolbar free drawing; Controller window; `DrawPainting` | `frame.drawPainting()`; painting canvas edits board image? (see `DrawPainting.java`) |
| Markup tools visibility | top toolbar `btnMarkup` toggles `config.isShowingMarkupTools` and rebuilds toolbar | `doubleMenu(false)` |
| Allow/Avoid region selection | top toolbar selectAllow/selectAvoid; Alt+drag / Alt+click; right-click allow/avoid | `Input.selectMode`, `frame.selectPressed/Dragged/Released`, `selectForceAllow`; persisted `allowcoords`/`avoidcoords`; `clearSelect`; popups for max/all/one/custom moves; right-click adds/removes allow/avoid; used by KataGo analysis |
| Right-click add black/white | Right-click empty point or stone | `RightClickMenu.addblack/addwhite`; if occupied → RightClickMenu2 operations |
| Right-click “Add as branch” | hover suggestion or branch preview then right click | `RightClickMenu.addSuggestionAsBranch` → `addSuggestionAsBranch` |
| KataGo custom priority | right-click on KataGo | `RightClickMenu.priority/clearPriority` (`Leelaz.isKatagoCustom`) |
| Change next turn | top toolbar Change turn | `board.changeNextTurn()` |
| Auto-save on exit / auto-save temps | config | `autoSaveOnExit`, `autoSavePlayedGame`, `saveAutoGame` (not a visible menu toggle; find in Config dialog) |

**Must keep reachable:** all SGF edit operations, stone insert/add modes, board size, game info,
symmetries, delete/undo/redo, markup types + clear, free drawing, allow/avoid region selection and
its per-analysis limits, right-click stone operations, KataGo priority, change turn, flatten.
These mutate SGF and/or engine weight; never bypass the Board APIs.

### 2.5 Display modes, panels and window layout

**View menu (`Menu.java:459-2767`):**

| Group | Items (label / key) | Handler |
|---|---|---|
| Panel visibility | Sub board (`Menu.subBoard`), WinRate graph (Alt+W), Comment panel (Alt+T), Variation panel (Shift+G), Candidates list panel (Alt+G), Information panel, Status panel, Gtp panel (E), Independent game control panel, Visualized panel settings, Independent main board (Alt+Q), Independent main board with origin board, Independent sub board (Alt+A), Hawk eye (Y), Independent candidates list (U) | `Config.toggleShow*` (`toggleShowSubBoard`, `toggleShowWinrate`, `toggleShowComment`, `toggleShowVariationGraph`, `toggleShowListPane`, `toggleShowCaptured`, `toggleShowStatus`); `frame.toggleGtpConsole`, `openController`, `visualizedPanelSettings`, `toggleOnlyIndependMainBoard`, `toggleShowIndependMainBoard`, `toggleIndependentSubBoard`, `toggleBadMoves`, `toggleBestMoves` |
| Top toolbar | Separated / Combined in menu / Invisible; Auto wrap (separated only) | sets `showTopToolBar`, `autoWrapToolBar`, `doAfterChangeToolarPos`, `frame.reSetLoc` |
| Top toolbar custom items | Show/hide: Combine/Separate button, Basic buttons, Play move tools, Allow/avoid tools, Game controller, max analyze time, max analyze playouts, Analyze controller, Candidate controller, Candidate info controller, Rule menu, Tsumego menu, Parameter menu, Goban menu, Save/load menu | `Config.show*` flags → `setKomiPanelExtra()`/`toggleShowDoubleMenuButton` etc. |
| Bottom toolbar | Visible / Invisible; Custom items (show/hide individual buttons: live, share, kata estimate, flash analyze, batch analyze, open, save, estimate, final score, heatmap, hawk eye, candidates list, refresh, analyze, try play, set main, back main, clear, delete, move rank, move, coordinates, auto play); deprecated “Detailed toolbar” (Chinese only): enable deprecated bar, show detail button, set module order | `toolbar.setVisible`, `frame.reSetLoc`, `toolbar.reSetButtonLocation`; `ToolbarPositionConfig`; `detailedBar` prompts deprecation |
| Main board/frame position | Left move, Right move; Reset frame location | `frame.refresh()` with `BoardPositionProportion ±1`; `config.deletePersist(true)` + `Lizzie.resetAllHints()` (deletes persisted UI positions, not only board) |
| Coordinates / move numbers | Coordinates (C); Move number submenu: None / last 1 / last 5 / last 10 / all / custom (`MovenumberDialog`); Always from 1; In-branch from 1 / continue total; Show all move nums in branch; show move nums in variation pane | `config.toggleCoordinates`, `setMoveNumber`, `MovenumberDialog`, `showMoveNumberFromOne`, `newMoveNumberInBranch`, `toggleShowMoveAllInBranch`, `showVarMove`; persisted keys |
| Move rank marks | Move rank mark submenu (Alt+M): None / last move / custom last-N (popup value) / all moves; show rank in origin board (board sync); base = win-loss or score-loss | `addRankMarkMenu`; `config.moveRankMarkLastMove`, `txtMoveRankMarkLastMove`, `useWinLossInMoveRank`, `useScoreLossInMoveRank`, `disableMoveRankInOrigin`; top-toolbar `btnRankMark` popup |
| Candidates info | show Winrate / Visits / ScoreLead; show score as difference; Custom order (`SuggestionInfoOrderSettings`); Set delay; show suggestion order; reverse color for max value; white uses white on white turn; always show black winrate/score; show variation on mouse-over; variation not refresh on mouse-over; set replay interval; next move hint submenu (None / Simple circle / Info circle + min playouts); auto-play | `config.show*`, `uiConfig.put`, `openSuggestionInfoCustom`, `openCandidatesDelaySettings`, `setShowNextMoves`, `AutoPlay` |
| Main panel settings | Large sub board (Ctrl+F), Large winRate graph (Ctrl+W), Append candidate info to comment, Show name in board, Show comment control bar, Always on top (Ctrl+Z), Show new-board confirm dialog, Show overwrite confirm dialog | `Config.toggleLarge*`, `toggleappendWinrateToComment`, `showNameInBoard`, `hideBlunderControlPane`, `frame.toggleAlwaysOntop`, confirm flags |
| WinRate graph settings | Black perspective / Both; show WinRate/ScoreLead/Both line; Show blunder bar; mouse-over graph stuff; set initial max score lead | `winrateGraph.mode`, `showWinrateLine/ScoreLeadLine`, `showBlunderBar`, `showMouseOverWinrateGraph`, `initialMaxScoreLead` |
| Sub-board settings | Variation / Only board and stone (raw); Heatmap → Heatmap / Heatmap after calculation / No heatmap | `config.showHeat`, `showHeatAfterCalc`; `subBoardRenderer4` etc. |
| KataGo settings | Show score lead with/without komi; Show Kata estimate (off / on subboard / mainboard / both / pure net variants); save estimate state; estimate style: transparent small, transparent, transparent not on live, big square, by size; use moves ownership; use Kata estimate shortcut; estimate in pure net | `config.showKataGo*`, `showKataGoEstimate*`, `saveKataEstimateStatus`, `useMovesOwnership`, `useShortcutKataEstimate`; `frame.toggleShowKataEstimate`; `clearKataEstimate` |
| View modes | Default (Alt+1), Classic (Alt+2), Simple/min (Alt+3), Thinking (Alt+4), MultiView/Four-Sub (Alt+5), DoubleEngine (Alt+6), IndependentBoth (Alt+7), custom mode 1/2 (Alt+8/9), extra independent sub/main/extra board entries | `frame.defaultMode()`, `classicMode()`, `minMode()`, `config.toggleExtraMode(3/1/2)`, `independentBoardMode(bool)`, `switchToCustomMode(1/2)`; `SetCustomMode` configures custom modes |
| Mode-specific panel rules | Many toggles auto-toggle others | See 5.5 (Config.toggleShow* checks `extraMode`, `largeWinrateGraph`, `largeSubBoard`) |

**Must keep reachable:** all panel/window visibility toggles and their shortcuts; top/bottom
toolbar visibility and custom item visibility; window always-on-top; large sub-board / winrate
graph; independent main/sub board and extra-board modes; all view modes and custom modes;
coordinate/move-number/rank settings; graph settings; Kata estimate display modes; reset
persisted layout. Note: some of these are **layout behaviour** rather than content — a new
frontend can choose different default arrangement, but each existing mode/persisted preference
must still have an equivalent control and be honoured on startup. If the new layout removes
concept of e.g. “large sub board”, provide a compatible alternative or explicitly migrate/remove
the old control with lead sign-off.

### 2.6 AI live analysis, candidate data, hints and overlays

| Feature | UI entry | Handler / notes | Keys |
|---|---|---|---|
| Start / stop pondering (analysis) | bottom toolbar Analyze; Analyze→Pondering on/off; Space | `frame.togglePonderMannul()`; `Leelaz.togglePonder/ponder`; engine state icons in menu/toolbars | Space |
| Auto analysis | Analyze→Auto analyze (A); toolbar “Analyze” button popup/menu | `new StartAnaDialog(false, frame)`; `toolbar.startAutoAna/stopAutoAna`; `chkAutoAnalyse` | A |
| Candidates on board | `F`; toolbar? View→Candidates info; candidate list button | `frame.toggleShowCandidates()` / `hideCandidates()`/`showCandidates()`; `config.showBestMoves` etc.; candidate visibility per black/white | F |
| Candidate list window | U; bottom toolbar analyzeList; View→Panel→Independent candidates list; candidates list panel vs window | `toggleBestMoves()` opens `AnalysisFrame(1)` (plus `AnalysisFrame(2)` in double engine); separate in-main candidate table controlled by `showListPane` (Alt+G) | U |
| Candidate display rules | View→Candidates info (show winrate, visits, score, order, max candidates, concentration, white colour, always black perspective, show variations on mouse, no refresh on mouse, min playouts for next move, delay) | `Config` fields + display code; `SuggestionInfoOrderSettings`; `SetDelayShowCandidates`; `MovenumberDialog` n/a; `minPlayoutsForNextMove` prompt | J etc. |
| Next-move hint | View→Next move hint: None / Simple circle / Circle with winrate & score difference; min-playouts prompt | `config.setShowNextMoves(bool, bool)`; `showNextMoves`, `showNextMovesInfo`; hint drawn by `BoardRenderer` | J cycles |
| Move rank marks | Alt+M; top-toolbar `btnRankMark` popup; View→Move rank mark | see 2.5 | Alt+M |
| Evaluation coloring | View menu? (`toggleEvaluationColoring`) | `config.toggleEvaluationColoring()`; tints candidate/winrate values; not in `LizzieFrame.commands` list | Alt+K |
| Raw policy / heatmap | Analyze→Show policy (T); Analyze→Show heatmap (H); toolbar Raw net; keyboard | `frame.togglePolicy()`; `leelaz.toggleHeatmap(false)`; `Leelaz.setHeatmap`, `isShowingPolicy/Heatmap`; sub-board raw mode related | T, H |
| Lizzie cache | Config UI/FirstUse; Analyze→clear cache (all/this move) | `config` `lizzieCache`; `board.clearBoardStat`, `clearbestmoves`, `clearBestMovesInfomation*`; Shift+A clears all cache/stats | Shift+A |
| Analysis clearing | Analyze→Clear analysis (all moves)/(this move); cache versions | `board.clearBestMovesInfomationAfter`, `clearBestMovesInfomation`, `clearAllLizzieBestmoves/This`; `board.clearBoardStat`, `clearbestmoves`; `board.clearBestMovesAfter` | Alt+Delete clears best moves after start |
| Analysis cache/analysis info | board title/appended comment | `appendWinrateToComment`; title update thread; `updateTitle`; detail info | — |
| KataGo analysis params | Settings→Engines; toolbar Params; top toolbar PDA/WRN / limits | `SetKataEngines`, `SetKataPDA`, `SetKataRules`, `SetLeelaEngines`; `Lizzie.config.showWRN`, `chkKataEngineWRN`, `pda`, `pdaCap`, etc. | — |

**Must keep reachable:** ponder toggle, auto-analysis dialog, board candidate overlay + all
candidate info display options, candidate table (in-window and window), next-move hint including
threshold, rank marks, evaluation coloring, policy/heatmap, analysis cache clear, title winrate
info, engine parameters. These read/write `MoveData`/`BestMove` and the engine analysis stream; the
new UI must not keep a stale table when the current node changes or engine switches.

### 2.7 Winrate graph and score lead display

- **UI:** `WinrateGraph` painted in main panel; toolbar/menu toggles; View→WinRate graph settings;
  `WinrateGraph` custom paint; mouse over graph shows info; `statx/staty/statw/stath` define both
  drawing rectangle and screenshot region (see `saveWinrate`).
- **Handlers:** `config.toggleShowWinrate()`, `config.toggleLargeWinrate()`,
  `winrateGraph.mode` (0 black perspective / 1 both), `showWinrateLine`, `showScoreLeadLine`,
  `showBlunderBar`, `showMouseOverWinrateGraph`, `initialMaxScoreLead`,
  `LizzieFrame.clearMouseOverWinrateGraph()`, `frame.repaint()/refresh()`.
- **Keys:** Alt+W toggle; Ctrl+W large; Shift+Alt+S save winrate screenshot.
- **Graph modes:** WinRate line / ScoreLead line / both (three-value combo in ConfigDialog2);
  default black perspective vs both perspective; blunder bars; mouseover values; initial max
  score-lead scale; `winrateMode0/1` menu; saved config keys must remain.
- **Data sources:** per-node winrate/score data in `MoveData`/board history; updates from engine
  analysis and SGF load. `WinrateGraph` reads many static/externals and must be updated when node
  or engine changes.
- **Must keep reachable:** show/hide, large mode, perspective, line selection, blunder bar,
  mouse-over details, max score-lead setting, screenshot. If the new layout replaces the graph
  widget, keep the same data and interactions (hover coordinates → node/move info; click?).

### 2.8 Comment pane, game info, title and status

- **Comment pane:** View→Panel→Comment panel (Alt+T); `showComment`; HTML-rendered SGF comment;
  `commentScrollPane`, `commentTextPane`, `commentTextArea`; `cachedComment`; append candidate
  info to comment; comment node color (`Ctrl+T`, `showCommentNodeColor`, colours for comments,
  blunder nodes); hide comment control bar; comment font size/colour in Config.
- **Comment editing:** `commentEditPane` (`JIMSendTextPane`); after move auto-edit
  (`doCommentAfterMove`), `appendComment()`, `setCommentEditable(true/false)`, `setCommentPaneOrArea`;
  `tryToMarkup` interacts with comment mouse events; editing locked during AI play.
- **Blunder control/list inside comment pane:** `blunderContentPane`, `commentBlunderControlPane`,
  `blunderTabelBlack/White`; filters `chkComment`, `chkBlunder`, `chkOnlyAfter`, threshold button
  (`SetThreshold`); rows link to moves; export popup menus with images; `blunderSortNum`.
- **Game info / title:** GameInfoDialog (I); `updateTitle()` shows player names/result/engine
  visits/winrate/speed; title prefix/suffix from resources; `show-title-win-info`; show name in
  board; `setPlayers`, `setResult`; draw player title; live sync can update.
- **Status panel:** engine status, visits, winrate, speed; `show-status`; render in
  `paintMianPanel`/status area; FirstUseSettings toggles winrate/visits/score.
- **Must keep reachable:** comment view + edit + append candidate info; comment node colour and
  blunder display; display toggles; game-info dialog; title/status info. If comment becomes a
  real component, keep SGF HTML rendering, mouse selection/copy, editable comment changes and
  node association.

### 2.9 Hawk Eye / game review statistics (`MoveListFrame`)

- **Entry:** View→Panel→Hawk eye (Y), Analyze→Hawk eye, bottom toolbar “Hawk eye”, keyboard Y.
  `toggleBadMoves()` opens/closes `MoveListFrame(1)`; in double-engine mode also
  `MoveListFrame(2)`; `badmovesalwaysontop`; persisted `show-badmoves-frame`.
- **Window title:** “HawkEye” + `(Main)` / `(Sub)` + hint `,Y-show/hide,Q-always on top`.
- **Top tabs:** `Statistics` (custom-painted key panel: accuracy/match; loss graph
  score-loss/win-rate-loss + period checkboxes Current/All/Opening/Middle/End/Other + custom
  start/end; thresholds; opening/middle end), `Simple List`, `Detail List`. Top tabs can be
  switched; selection remembered (`selectedIndexTop`), detail = sort column 3.
- **Bottom tabs (9):** WinRateMatch, StageAccuracy, WinLossStatistic, ScoreLossStatistic,
  WinRateLossGraph, ScoreLossGraph, AccuracyTrend, BigBlunder(Win), BigBlunder(Score).
- **Filters/controls:** B/W checkboxes, Branch (Main/Current), list filter threshold
  (`SetThreshold`), statistics threshold (`StatisticsThreshold`), opening/middle end moves,
  match conditions (candidates count + visits ratio), winrate/score loss thresholds, “What is
  accuracy?” help; export context menus (`exportMin1/2`, etc.); double-click/row click jumps to
  move; mouse over charts shows detail; click big blunders jumps to move.
- **Key handlers:** Y show/hide; U candidates; Space ponder; Q toggle always-on-top; O open file;
  on several subcomponents and window itself.
- **Related settings:** View→Candidates info→replay interval; `SetDiffAnalyze` (“Enhance Analyze
  Condition”) from Auto analyze dialog; `SetMatchAiPara` (“About accuracy”); `StatisticsThreshold`;
  `SetThreshold`; FirstUseSettings/Config statistics options; `gameStatisticsCustomStart/End`,
  `openingEndMove`, `middleEndMove`; `lossPanelSelectWinrate`.
- **Must keep reachable:** Y/U/Space/Q/O in the HawkEye window; open/close and always-on-top;
  all tabs and filter controls; jump-to-move from rows; export menus; statistics thresholds;
  its own per-window data (`MoveListFrame` reads analysis data; must update when engine/current
  game changes); supporting dialogs (`SetThreshold`, `StatisticsThreshold`, `SetMatchAiPara`).
  This is a full analysis workbench, not just a table — a redesigned main window must either
  host it or keep the independent window fully functional.

### 2.10 Auto-play and automatic analysis

- **Auto-play (`AutoPlay` dialog, Ctrl+A; also `chkAutoMain`/`chkAutoSub` in toolbar):** interval
  for main board auto-play (seconds), sub-board auto-play (ms), first whole variation (seconds),
  branch replay (ms), play best candidate, continue with best candidate until end. Backing:
  `toolbar.autoPlayMain(boolean)` / `autoPlaySub()`, `chkAutoMain`, `chkAutoSub`, `txtAutoMain`,
  `txtAutoSub`, `config.autoReplayBranch`, `frame.autoReplayBranch()`, `replayBranch()`;
  `toolbar.isAutoPlay` used by `Leelaz` and `ReadBoard`. Auto-play against AI uses
  `continueAiPlaying` + `chkAutoPlay*` / `txtAutoPlay*` / engine `isAutoPlay`.
- **Auto analysis (`StartAnaDialog`; toolbar ana panel; menu A):** start/end move, total visits
  per move, time per move, best-candidate visits, analyze black/white, analyze all branches,
  enhance-on-big-difference (`SetDiffAnalyze`), exit if paused, auto-save; Start/Stop. Backing:
  `toolbar.startAutoAna()`, `stopAutoAna()`, `chkAutoAnalyse`, `chkAna*`, `txtAna*`,
  `txtFirstAnaMove`, `txtLastAnaMove`, `firstMove`, `lastMove`, `startAutoAna`, `stopAutoAna`,
  `isAutoAnalyzingDiffNode`; reads `StartAnaDialog` values set directly on toolbar fields;
  `toolbar.resetAutoAna()`.
- **Batch auto-analysis:** `openFileWithAna(false)` / `openFileWithAna(true)` (Flash batch), see
  2.11–2.12; `chkAnaAutoSave`; auto-save filename is `<name>_<localized analyzed>_<timestamp>.sgf`.
- **Other:** `frame.isAutoReplying`, `isBatchAnalysisMode`, `isBatchAna`, `Batchfiles`,
  `BatchAnaNum`, `analysisTable`; `Leelaz` reads toolbar auto-play flags to decide when to auto
  move.
- **Must keep reachable:** opening AutoPlay dialog, all four auto-play intervals, auto-play
  checkboxes/fields and auto-analysis checkboxes/fields (or a unified “run” panel that exposes
  the same controls), start/stop, auto-save, diff-enhance settings, and the `StartAnaDialog`
  prompt including batch mode. External code reads many of these `toolbar` fields at runtime, so
  preserving them as model fields (even if rendered elsewhere) is the lowest-risk route.

### 2.11 Flash analysis (KataGo analysis mode)

- **Entry:** Analyze→Flash analyze (All game) (Ctrl+B); Flash analyze (Part game); Flash analyze
  (All branches); Flash analyze settings; bottom/top toolbar popups; `openFileWithAna(true)`
  (batch flash).
- **Handlers:** `frame.flashAnalyzeGame(isAllGame, isAllBranches)`,
  `frame.flashAnalyzePart()` → `AnalysisPartGame`; `flashAnalyzeGameBatch(firstMove,lastMove,
  isAllBranches)`; `flashAutoAnaSaveAndLoad`; `AnalysisEngine` (separate `kata-analyze` process,
  `AnalysisEngineSSHController` for remote); `AnalysisSettings` fields (command, MaxVisits, rules,
  override, preload, auto-exit) and `SetAnalysisRules`; `analysisTable`; `analysisStartMove`,
  `analysisEndMove`, `analysisRecentIsAllBranches`, `analysisAutoSave`, `analysisAutoQuit`;
  `WaitForAnalysis`.
- **Behaviour:** all game / part (range) / all branches; uses KataGo analysis mode (separate from
  live GTP engine); loads result visits/candidates/ownership into SGF; batch mode iterates
  `Batchfiles`; auto-save analyzed SGF; status in `AnalysisTable`.
- **Must keep reachable:** 3 flash modes (all game, part, all branches), settings dialog, redo
  analysis, batch-flash entry, stop/cancel, progress table.

### 2.12 Batch analysis

- **Entry:** Analyze→Batch analyze (Ctrl+O; `openFileWithAna(false)`); Batch analyze (Flash)
  (`openFileWithAna(true)`); “Stop auto (batch) analysis”; “Batch analyze progress table”;
  bottom toolbar Batch analyze popup; auto-analyze start path when opened from `AnalysisTable`.
- **Handlers:** `openFileWithAna` (native multi-file chooser SGF/GIB), `StartAnaDialog(isFlashMode,
  frame)`; `AnalysisTable` add/clear/reorder/delete/start-stop/pause-go; `toolbar.loadAutoBatchFile`,
  `stopAutoAna`, `chkAnaAutoSave`, `Batchfiles`, `BatchAnaNum`, `isBatchAna`,
  `isBatchAnalysisMode`, `firstMove`, `lastMove`; `AnalysisTable` reads battery state.
- **Must keep reachable:** batch file selection and queue, settings dialog, run/pause/stop,
  auto-save, progress table, stop auto/batch analysis entry. Both normal/flash batch variants.
  Keep file extension filtering and multi-file flow.

### 2.13 Estimate / final score

Three distinct tools, all must remain:

1. **Estimate engine** (`EstimateResults`, `KataEstimate`, Zen `territory` or KataGo
   `kata-raw-nn`): `/` or numpad `.` → `frame.countstones(true)`; toggle off when already
   counting; `EstimateResults` shows estimate/auto-est/area/territory/lead/stones, StopEst/HideEst,
   Close; `SetEstimateParam` (Zen vs KataGo, command, threshold, remote settings);
   `frame.clearKataEstimate`, `startEstimate...`, `isCounting`, `zen.syncboradstat`.
2. **Kata estimate overlay** (KataGo ownership/score overlay on board, distinct from Estimate
   window): View→KataGo settings→Show Kata estimate; `.` if `useShortcutKataEstimate`;
   `toggleShowKataEstimate()`, `showKataGoEstimate*`, `showKataGoEstimateOnMainbord/Subbord`,
   variants transparent small / transparent / transparent not-on-live / big square / by size;
   pure net; saved status; use moves ownership; `clearKataEstimate`, `drawKataEstimate`.
3. **Final score / score mode** (Ctrl+Q / Game→Final score / toolbar “Final score”):
   `toggleScoreMode()`; `isInScoreMode`; `leftClickInScoreMode`; `startFinalScore`,
   `endFinalScore`, `drawScore`, `clearScore`; `ScoreResult` dialog (black/white score, area vs
   territory scoring toggle, recalculate, confirm adds result to game info, close, click to toggle
   dead stones and empty points); `board.setScoreMode`.

- **UI entries:** Analyze→Estimate; bottom toolbar countButton and finalScore; keyboard;
  top-level view settings for Kata estimate display; right-click? (no).
- **Shortcuts:** `/` and numpad `.` toggle estimate; `.` toggles Kata estimate only if
  `useShortcutKataEstimate`; Ctrl+Q score mode; Ctrl+Home clears board (not estimate).
- **Must keep reachable:** all three tools, including separate windows/dialogs and board
  interaction modes; estimate engine settings; reopening/restarting Zen/Kata estimate engine;
  toggling counting off; ScoreResult confirmation writes game result. Do not merge “estimate”
  and “final score” semantics.

### 2.14 Tsumego

Two workflows, both mutate the analysis board and need careful state restore:

1. **Tsumego frame** — Analyze→Tsumego frame (Shift+E); top toolbar “Tsumego”; `frame.openTsumego()`
   → `TsumeGoFrame`. Controls: Capture, Confirm, Cancel; To Play: Keep On / Black / White;
   Attacker: Auto Detect / Black / White; Add Ko Threat: Both / Attacker / Defender / None;
   Wall Distance. It builds a local tsumego position (~`Tsumego.java`, `extraMoveForTsumego`)
   for engine analysis; `menu.clearInsert()` called on close; cancels/restores state.
2. **Capture tsumego** — Analyze→Capture tsumego (Shift+T); `frame.startCaptureTsumeGo()`,
   `frame.openCaptureTsumego()` → `CaptureTsumeGoFrame`; steps: click start corner (0,0), click
   first square intersection (1,1), Start (Shift+T), Settings (`CaptureTsumeGoSettings`), Esc
   interrupts; `CaptureTsumeGo.java` captures a board region from screen and converts it to a
   tsumego problem; config: capture settings.
- **Other entries:** top toolbar `tsumeGo`; Analyze→Tsumego; bottom toolbar? no direct Tsumego
  button (it is via menu/top bar); `Menu.showTsumeGoMenu` controls top-toolbar visibility.
- **Must keep reachable:** both entry points and their dialogs, all tsumego options, capture
  region workflow, settings, cancel/Esc, board restore, and `clearInsert` cleanup. These interact
  with `Input.insert` and board history; a new shell must not swallow Esc or leave insert mode
  active.

### 2.15 Engine game (engine vs engine; genmove/analyze game modes)

- **Entry:** Game→New engine game (Alt+E); toolbar/top toolbar; `startEngineGameDialog()` →
  `NewEngineGameDialog`; bottom PK panel start/pause; bottom PK config → `EnginePkConfig`;
  Game menu stop/pause/intervention/batch numbers; top toolbar game controller.
- **NewEngineGameDialog:** choose engines/settings for black and white; load SGF opening (multi
  SGF in order/random); time (s), total visits, best-move visits; komi; handicap (19×19 only);
  continue current board; batch games; advance time; allow ponder; start. Calls `toolbar` fields
  and `startEngineGame()`.
- **EnginePkConfig:** black/white resign thresholds (after N moves, winrate below X), exchange
  black/white, random move settings, batch folder name & start number, GenmoveMode vs
  AnalyzeMode, MaxMove, save game, save win graph, display candidates (current/previous, only
  best), plus timing. Calls `toolbar.setGenmove()` etc.
- **Runtime:** `EngineManager` (`isEngineGame`, `isPreEngineGame`, `engineGameInfo`,
  `stopEngineGame`, `engineList`, `switchEngine`), `EngineGameInfo`; `Toolbar.startEngineGame`,
  `resetEnginePk`, `enableDisabelForEngineGame`; `Manual`; `Leelaz` engines; `analysisTable`
  not involved; input mode switches: `InputSubboard` (Alt+R stop, Alt+T pause) + E for GTP console;
  board clicks routed by `Input.mousePressed` → `frame.onClickedForManul` when engine game; main
  shortcuts mostly disabled; `Game` menu stop etc. `currentEnginePkSgfNum`, SGF auto-save, Elo
  statistics in `EngineGameInfo`.
- **Genmove game vs AI** and **analyze-mode AI game** are separate (2.3); engine-game toolbar
  also supports genmove/analyze as its internal modes. Don't conflate.
- **Must keep reachable:** the full engine-game setup dialog and advanced config, starting,
  pausing, stopping, manual intervention, batch count edit, engine selection/roles, SGF opening
  loading, batch runs, saving/winrate images, results/stats. Keep the runtime flags and disabled
  UI states; engine game is incompatible with normal board play shortcuts (must retain that
  guard rather than letting them slip through).

### 2.16 Double engine mode

- **Entry:** View→Extra mode→DoubleEngine mode (Alt+6) (`config.toggleExtraMode(2)` → `frame.extraMode`);
  maybe startup config `extra-mode=2`; second engine loaded selected via second engine menu.
- **Behaviour:** `ExtraMode.Double_Engine`; `Lizzie.leelaz2`, `EngineManager` engine list,
  `BoardRenderer boardRenderer2`; `AnalysisFrame(2)`, `MoveListFrame(2)`; sub-board/comment/etc.
  hidden per `extraMode`; current engine icons in both engine menus (`engineMenu`,
  `engineMenu2`); `setEngineMenuone2status`, `changeEngineIcon2`;
  `analysisFrame2`, `moveListFrame2` toggled with main ones; `Lizzie.board.setMovelistAll2()`;
  switch engine `Ctrl+1..9/0` and `engineManager.switchEngine`.
- **Must keep reachable:** entering/leaving double-engine mode; second-engine selection/status;
  two boards/candidate lists/hawk-eye windows and all per-engine data; switching engines via
  Ctrl+1..9 / Ctrl+0 (10 engines); dual menu/icon status; mode-dependent cleanup. This mode
  changes which panels exist, so new layout's panel model must support two engines and not assume
  single engine/board. (The second engine config is likely via `MoreEngines`/`SetKataEngines` and
  engine menu; check `EngineManager` engine slots.)

### 2.17 Sync / readboard / live game & kifu retrieval

| Feature | UI | Handler / notes | Keys |
|---|---|---|---|
| Yike live | Sync→Yike live; bottom toolbar Live popup | `bowser("https://home.yikeweiqi.com/#/live", …, true)` → embedded `BrowserFrame` (JCEF) | Shift+O |
| Yike lobby/room | Sync→Yike lobby/room | `bowser("https://home.yikeweiqi.com/#/game", …, true)` | — |
| Tencent/Fox kifu search | Sync→Tencent game records; bottom toolbar Live popup | `frame.openFoxReq()` → `FoxKifuDownload` (username search, table, open; `GetFoxRequest`/`FoxRequestQ.jar` network) | — |
| Board sync C# (readboard) | Sync→Board recognition tool; bottom toolbar Live popup | `frame.openBoardSync()` → `ReadBoard` socket client, platforms FoxWQ/TYGEM/SINA/other fg/bg; requires external C# app/port; options: pipeline communication, recognize last move, sync both sides, interval? (properties exist; currently only some exposed) | Alt+O |
| Board sync Java (BoofCV) | Sync→Board sync tool; bottom toolbar Live popup | `frame.openReadBoardJava()` → `ReadBoard(true,true)` Java capture helper; foreground region select; dependencies `readboard_java`; text labels in `ReadBoard.java` | — |
| Live-sync options | Sync menu | Enable enter Yike live/room game room (`openHtmlOnLive`), always go to last move on new move (`alwaysGotoLastOnLive`), readboard settings: always keep board state synchronized (`alwaysSyncBoardStat`), auto get focus when mouse wheel on candidates (`readBoardGetFocus`) | — |
| Online live URL | File→Open from online (Q); `OnlineDialog` | paste/apply URL, auto-refresh, interrupt, parse live rooms (Yike etc.), sync via `BrowserFrame`/`OnlineDialog`; calls `frame.syncOnline`, `syncLiveBoardStat` | Q |
| Auto-play after sync | ReadBoard toolbar fields | ReadBoard writes `toolbar.chkAutoPlay*`, `isAutoPlay`, etc.; synced moves may trigger AI auto-play | — |
| Fox kifu download | `FoxKifuDownload` | username search, column list, open game, minimize/close/keep after opening; network fetch (`GetFoxRequest`) | — |
| Help manual | Help→Manual | embedded browser to local PDF (JCEF) | — |

**Must keep reachable:** Yike live + lobby, Fox kifu search, online URL dialog, both board-sync
tools and their options, live-sync options. Do not assume network/external tools exist at
runtime: preserve graceful failure. If the new frontend removes embedded browser support, the
manual/live viewing paths need a replacement (Desktop browser/URL launch) or explicit product
decision; embedded browser is also used for live sync, so simply deleting JCEF changes behaviour.

### 2.18 Contribute (KataGo distributed training)

- **Entry:** Contribute menu (visible by default `showContribute=true`, toggle in Settings):
  “Visualized KataGo distributed training” → `frame.startContributeEngine()`;
  “KataGo training settings” → `openContributeSettings()` → `ContributeSettings`;
  “Katago official website” → Desktop browse.
- **Runtime:** `ContributeEngine` (runs official KataGo with distributed training), `ContributeView`
  (watch current games: Save Games, Previous, Next Game, Jump/Goto game/move, Auto jump to last,
  Auto Play + interval + next game, Ignore non-19x19, game type/komi/result, show/hide rules;
  scoring/ko/suicide/tax/white handicap bonus), `ContributeSettings` (engine path, config file,
  custom command, remote SSH, username/password Sign Up, simultaneous games, ownership, no rating
  matches, auto-save complete games), `ContributeView.setKomi`; SSH controllers; log line
  callback; shutdown/close; error hints.
- **Must keep reachable:** starting/stopping contribution, settings incl. remote SSH and login,
  viewing live contribution games and navigation/filters/saving, official site link, menu
  visibility toggle. This is not part of core Go review; can live in a secondary window/menu
  group, but must remain available. It also has heavy external dependencies (official KataGo,
  SSH, network); keep failures non-fatal to main UI.

### 2.19 Settings and first-run

**Menu Settings (`Menu.java:5009-5330`):**

| Entry | Label / key | Handler |
|---|---|---|
| Engine management | Engines (Alt+X) | `LizzieFrame.openMoreEngineDialog()` → `MoreEngines` (list engines, add/edit/delete, load engine, remote engine settings, etc.; `LoadEngine`, `ChooseMoreEngine`, `EngineParameter`, `OtherPrograms`?) |
| Engine rules (KataGo) | Shift+D | `frame.setRules()` → `SetKataRules` |
| Engine parameters | Alt+D | `frame.setLzSaiEngine()` → `SetKataEngines`/`SetLeelaEngines` |
| Initialization settings | — | `Lizzie.openFirstUseSettings(false)` → `FirstUseSettings` |
| Config | Shift+X | `frame.openConfigDialog2(0)` → `ConfigDialog2` UI tab |
| Theme | — | `openConfigDialog2(1)` → Theme tab |
| Language | submenu: Default / 中文 / English / 한국어 / 日本語 | stores `use-language`; message says restart required |
| Frame font size | Small / Middle / Big / Other | `frame.setFrameFontSize(0/1/2)`; `SetFrameFontSize` for custom |
| Frame looks | System / Java | stores `use-java-looks`; restart message; `Lizzie.setLookAndFeel` → `RefreshTheme.install` |
| Play sound | Play sound (checkbox) | `config.playSound`; also `notPlaySoundInSync` |
| Contribute menu visibility | Show contribute menu | `config.showContribute`, `contributeMenu.setVisible` |
| QuickLinks visibility | `show-quick-links` (Settings? / config) | `updateFastLinks` |

**ConfigDialog2** (`title = Config(Shift+X)`, tabs: **UI**, **Theme**, **About**):

- **UI tab controls** (source labels; exhaustive categories):
  - view/panel: board size, always on top, show quick links, show captured, show winrate, show
    variation, show comment, show sub board, show status, show coordinates, show move number
    (none/last/all), always show move nums in branch, show blunder bar, winrate perspective
    (black/both), white suggestions colour, candidate colour concentration, append candidate info,
    candidate order, reverse max-value colour, show variations on mouse, no-refresh variations,
    board position proportion, blue ring, name in board, always show black winrate, max candidates,
    limit branch length, out-of-limit circle, min playout ratio for stats, move info fields
    (winrate/visits/scorelead), GTP console style.
  - engine settings: max analyze, man-vs-AI time per move, analyze update interval, SSH analyze
    update interval, fast switch engine, mouse-move rect, background ponder, tip notice limit,
    advance time setting, always log GTP / console files, gomoku mode, etc.
  - other settings: subboard not refresh on mouse, double-click find move, click stone review,
    drag stone, Lizzie cache, right-click function (menu vs previous), move number in branch
    (from 1/continue), jump to end after load game, preload estimate engine / estimate engine,
    show candidate list / independent candidate list / independent hawk eye / independent main /
    independent sub, auto check engine alive, show variation visits left/minimum, remove dead
    chain in variation, variation replay interval, mouse-over graph details, score as difference,
    custom order, set delay, coords style (normal/with I/Fox/number from top/bottom), load komi,
    show move rank, next move hint, log GTP to file, log console to files, stop ponder on empty
    board.
  - theme tab: theme selector, add/delete theme, winrate/score lead stroke widths, minimum
    blunder bar width, visits font, UI font, winrate font, background/board/stone paths,
    winrate line/miss line/blunder bar/score mean line colours, comment background/font colour,
    best-move colour, background filter, comment font size, stone indicator type (circle/triangle/
    solid/none), comment node colour, blunder node thresholds/colours (add/remove/reset), score
    diff percent, shadow size, pure background/board/stone.
  - about tab: Lizzie/upstream info, modified-by info, version, links.
- **FirstUseSettings:** mouse-over candidate/variation refresh policy, mouse-over subboard
  refresh policy, language, looks, max candidates, max variation length, score on board with/without
  komi, winrate perspective, Lizzie cache, max analyze limit (time/visits), plus other first-run
  options; calls `menu.chkShow*` & `menu.refreshLimitStatus`.
- **First-run / init entry:** `Lizzie.openFirstUseSettings`, `Config.createDefaultConfig`.
- **Other settings dialogs:** `SetKataEngines`, `SetLeelaEngines`, `SetKataRules`, `SetKataPDA`,
  `SetEstimateParam`, `SetMatchAiPara`, `SetDiffAnalyze`, `SetThreshold`, `StatisticsThreshold`,
  `SetReplayTime`, `SetDelayShowCandidates`, `SuggestionInfoOrderSettings`, `SetFrameFontSize`,
  `SetCustomMode`, `SetKomi`, `SetBoardSize`, `SetAnaGameRandomStart`, `SetAiTimes`,
  `SetAnalysisRules`, `CaptureTsumeGoSettings`, `AnalysisSettings`, `EnginePkConfig`,
  `RemoteEngineSettings`, `OtherPrograms`, `SetShareLabel`.
- **Must keep reachable:** every original settings tab, field and persisted key; first-run
  wizard; language/fonts/looks (restart notice); theme management; engine management (add/edit/
  remove/load, remote); sound; contribute visibility; quick links visibility. The UI may
  re-organize fields, but no option should silently disappear. `Config` persistence keys (see
  `Config.java` `uiConfig.put(...)`, `reload` and `persist`) are public data contract.
- **Hazards:** most settings are written immediately to `Config` and saved; some require
  restart/engine reload; some directly call `LizzieFrame.menu` (e.g. `refreshLimitStatus`,
  `refreshDoubleMoveInfoStatus`, `setBtnRankMark`, `updateFastLinks`) and expect toolbar/menu
  objects to exist. Theme/font changes rebuild or revalidate UI; new UI must hook in.
- **ConfigDialog2 theme tab** may be a natural place to preserve theme settings; existing theme
  files are user-editable (`theme/<name>/theme.txt`, assets). New chrome must keep the theme
  loading and the Refresh Jade Glass tokens (see `../ui-refresh.md`).

### 2.20 Engine management, GTP console, quick links / helper tools

- **Engine menu:** dynamic top-level menus per active engine: switch engine (engine list up to
  20+; names/icons; `engine[21]`, `engine2[21]`), shutdown current / other / all engines,
  restart current, open “More engine...”, load engine (`LoadEngine`), choose more engines
  (`ChooseMoreEngine`), engine Parameters, remote engine settings, engine failure messages
  (`EngineFailedMessage`), status icons (`changeEngineIcon`, `updateEngineMenu*`),
  `engineManager.switchEngine(n, true)`. Shortcuts Ctrl+1..9/Ctrl+0.
- **GTP console (`GtpConsolePane`):** E toggles; raw command entry/send; Clear; Commands opens
  `FastCommands` (saved/reusable command buttons, reset, close); display engine/estimate/readboard
  logs; intercepts/handles `genmove`, `lz-genmove`, `kata-genmove`, `play`, `showboard`,
  `clear_board`, `heatmap`, `kata-raw*`, `boardsize`, `komi`, `undo`, `pda`/`dympdacap`/`getpda`/
  `getdympdacap`; blocks commands during engine game; logs to file if `logGtpToFile`;
  `gtpShortKey` handles E while engine game; `FastCommands` available commands from engine
  `commandLists`.
- **QuickLinks:** dynamic submenu of external programs (`ProgramData`, `FastLink`, start
  program with commands), Settings→FastLink Manage (`OtherPrograms`: add/edit/delete, icons?);
  `showQuickLinks` toggles menu visibility; `updateFastLinks`.
- **Other helper:** `CheckVersion`; `WaitForAnalysis`; `Message/SMessage/HtmlMessage`;
  `EngineParameter`; `GetEngineLine`; `RemoteEngineSettings`; `AnalysisEngineSSHController` etc.
- **Must keep reachable:** engine switch/shutdown/restart menu and engine icons, engine
  management dialog and loading, remote engines, GTP console with its special commands and
  FastCommands, QuickLinks launcher management. GTP console is a diagnostic power-user feature;
  it can be moved to a developer/diagnostics drawer but must remain openable (E) and functional.

### 2.21 Share / online kifu search (current status matters)

- **Original design (classes exist):** Share current SGF (Ctrl+E), batch share SGF, edit shared
  kifu info, local share-link history, public kifu search; bottom toolbar Share popup with
  share-current, share-batch, edit-history-remote, share-history-remote. `ShareFrame` asks for
  black/white/uploader/remark/label/public + login; `BatchShareFrame` multi-file share;
  `PrivateKifuSearch` (edit info, open), `PublicKifuSearch` (search public records),
  `SetShareLabel`; backend `SocketUpfile`, `SocketGetFile`, `SocketEditFile`, `SocketLoggin`,
  `SocketCheckVersion`, `Loggin`, `ShareMessage`; `EditShareFrame`.
- **Actual current wiring (read this before planning):**
  - `LizzieFrame.shareSGF()` and `batchShareSGF()` bodies are **completely commented out**
    (`LizzieFrame.java:8833-8843`): Ctrl+E / Alt+B / Share buttons are silent no-ops.
  - `Menu.shareKifu` is built but **not added** to the menu bar (`Menu.java:3874` commented).
  - `PrivateKifuSearch` (open “Search (edit) share information”, “edit-history-remote”) and
    `PublicKifuSearch` (“Search public game records”, “share-history-remote”) **are still wired**
    through `openPrivateKifuSearch()` / `openPublicKifuSearch()` and bottom toolbar Share popup.
  - `BatchShareFrame`, `ShareFrame`, `Loggin`, `SetShareLabel` remain in the tree but are not
    reachable from current normal flow (some referenced only by each other).
- **Must keep reachable:** the two still-wired kifu search/edit windows and the Share popup
  entries; ensure login/session behavior if retained. Do not “restore” the disabled share
  actions by accident unless product explicitly requests; if redesign removes no-op Share
  buttons, note that in the change log rather than silently dropping the whole area. This area
  is an explicit open decision for the lead.
- **Network/server dependencies:** these classes make socket/HTTP calls; treat failure
  gracefully (the original shows message dialogs).
- **Related:** `FoxKifuDownload`, `SetShareLabel`; `readme`/manual etc.

### 2.22 Other tools and lifecycle

- **Update check:** Help→Check update → `CheckVersion(false,"","")` (network; version info).
- **About:** Help→About → `ConfigDialog2` with About tab (`openConfigDialog2(2)`); includes
  version/modified-by links.
- **Help manual:** Help→Manual (`openHelp`); Japanese manual link.
- **Reset frame location:** View→Reset frame location (`deletePersistFile`) — deletes persisted
  window positions and `Lizzie.resetAllHints()`; confirm/behaviour.
- **Gomoku / board rules:** ConfigDialog2 gomoku mode (warning); `SetBoardSize`; `SetKataRules`;
  capture rules etc. The board rules are preserved in `rules/*` (not UI); new UI must not change
  them.
- **Startup / shutdown:** `Lizzie.start` autoload options, engine chooser on startup, GtpConsole
  persisted open, independent windows/controller restored, auto replay if configured;
  `Lizzie.shutdown` auto-saves if configured, persists `last-engine`, controller open state,
  `config.persist()` (persisted UI), `config.save()`, closes contribute/engines etc. New shell
  must call shutdown through the same path and keep window-state persistence.
- **Window title / menus:** title shows “LizzieYzy Refresh” + engine/name/visits/winrate; menu bar
  retains top-level menus (the previously verified “9 top-level menus” check must be revisited if
  adding/removing chrome; see docs/verification.md).
- **Mode-aware UI state:** `engine game`, `playing vs AI`, `analyzing game vs AI`, `contributing`,
  `syncBoard`, `isBatchAnalysisMode`, `isInScoreMode`, `isTrying`, `isInTemporaryBoard`,
  `isShowingPolicy/Heatmap`, `isContributing`, `isShowingContributeGame`, etc. Many input paths
  branch on these; a new shell needs a single source of truth or must continue to read the same
  fields.

---

## 3. Keyboard & mouse reference (verified against `Input.java` and related handlers)

### 3.1 `Input.java` key map (main window focus: `mainPanel` / `varTreeScrollPane`)

> Primary source: `Input.keyPressed` (`Input.java:269-790`), `Input.keyReleased`,
> `Input.mouse*`. The shortcut overlay text in `LizzieFrame.commands` is out of date; use this
> table as the code truth. `Ctrl` = control (Meta on macOS via `controlIsPressed`).

| Key | Action | Mode/condition |
|---|---|---|
| E | Ctrl+E `shareSGF()` (no-op now); Alt+E `startEngineGameDialog()`; Shift+E `openTsumego()`; plain E `toggleGtpConsole()` | |
| → | next branch; Shift+→ move branch down; Ctrl+Alt+→ rotate right; Ctrl+Shift+Alt+→ exchange black/white | |
| ← | previous branch; Shift+← move branch up; Ctrl+← undo to first parent with variations; Ctrl+Alt+← rotate left | |
| ↑ | previous move; Shift+↑ undo to child of previous variation; Ctrl+↑ undo 10; Ctrl+Alt+↑ flip horizontally; Ctrl+Shift+↑ previous comment node | when preview branch shown, plain ↑ previews branch back |
| ↓ | next move; Ctrl+↓ redo 10; Ctrl+Alt+↓ flip vertically; Ctrl+Shift+↓ next comment node | when preview branch shown, plain ↓ previews branch forward |
| PageUp / PageDown | undo/redo 10 (or branch -/+ when showing branch) | |
| N | `startNewGame()`; Alt+N `startAnalyzeGameDialog()` | |
| Space | `togglePonderMannul()` (start/stop analysis or stop/pause game) | |
| L | `setAsMain()` | |
| P | `board.pass()` | |
| , | Alt+, `genmove()`; otherwise play current variation (if mouse over or suggestion variations enabled) else best move | |
| M | Ctrl+M toggle all branch move numbers; Alt+M toggle move rank mark; plain M toggle move number display | |
| J | toggle next-move hint | cycles none/simple/info via config |
| F | Shift+F toggle candidate variations on mouse; Ctrl+F toggle large sub board; plain F toggle candidates on board | |
| H | `leelaz.toggleHeatmap(false)` | |
| T | Ctrl+T toggle comment node colour; Alt+T toggle comment panel; Shift+T `startCaptureTsumeGo()`; plain T `togglePolicy()` | |
| Y | `toggleBadMoves()` (HawkEye) | |
| U | `toggleBestMoves()` (independent candidates window) | |
| C | Alt+C copy sub-board; Shift+C copy main board to clipboard; Ctrl+C copy SGF; plain C toggle coordinates | |
| I | Ctrl+I `SetBoardSize`; plain I `editGameInfo()` | |
| S | Ctrl+Shift+S `saveFile(true)`; Ctrl+Alt+S save current branch; Shift+Alt+S save winrate image; Shift+S save sub-board picture; Alt+S save main-board picture; Ctrl+S save original file; plain S save-as | |
| O | Ctrl+O `openFileWithAna(false)`; Alt+O board sync (C#); Shift+O Yike live; plain O open file | |
| V | Ctrl+V paste SGF; Alt+V toggle suggestion variations (persisted); plain V try play | |
| Home / End | Home: first move; Ctrl+Home: clear board (and reponder); End: last move | |
| X | Shift+X `openConfigDialog2(0)`; Alt+X `openMoreEngineDialog()`; plain X press shows shortcut overlay; release hides | keyReleased X |
| W | Ctrl+W large winrate; Alt+W show/hide winrate graph | |
| G | Alt+G show/hide candidate list pane; Shift+G show/hide variation graph; plain G refresh variation at cursor | |
| B | Ctrl+B flash analyze all game; Alt+B `shareSGF()` (no-op); plain B back to main trunk | |
| Enter | Alt+Enter `continueAiPlaying(false, true, true, true)` (analyze mode); Enter `continueAiPlaying(true, true, true, true)` (genmove) | AI plays white/player black |
| Delete/Backspace | Alt+Delete clear best moves after start; Shift+Delete delete branch; plain delete move | |
| Z | Ctrl+Z always on top; Alt+Z show/hide sub-board; hold plain Z temporary board (key up stops) | keyReleased Z |
| Q | Ctrl+Q toggle score mode; Alt+Q toggle independent main board; plain Q open online dialog | |
| A | Ctrl+A AutoPlay dialog; Alt+A toggle independent sub-board (not in sync); Shift+A clear board stats/cache; plain A StartAnaDialog | |
| . (period) / Numpad . / / | Slash or decimal: if counting, clear estimate and hide results; else `countstones(true)`. Period: toggle Kata estimate if `useShortcutKataEstimate` | |
| D | Alt+D `setLzSaiEngine()`; Shift+D `setRules()` | |
| R | replay branch | |
| [ / ] | decrease/increase board position proportion | |
| K | Alt+K toggle evaluation coloring | |
| 1..9 | plain: set mouse-over candidate #; Ctrl: switch engine 0..8; Alt+1..7 view modes: Alt+1 Default, Alt+2 Classic, Alt+3 Simple/min, Alt+4 Thinking, Alt+5 MultiView, Alt+6 DoubleEngine, Alt+7 IndependentBoth; Alt+8/9 custom modes 1/2 | Alt+8/9 `switchToCustomMode`; Ctrl+9 = engine 9, Ctrl+0 = engine 10 |
| 0 | Ctrl+0 switch engine 9 | |

**Key-up handlers:** X → `stopShowingControl()`; Z → `stopTemporaryBoard()` + refresh. If the new
frontend reimplements/shortcuts `X`/`Z`, it must reproduce press-and-hold behavior and key-up
cleanup.

**Mouse (main panel):**

| Mouse | Action |
|---|---|
| Left click | Play stone / navigate depending mode: score mode click toggles dead stone; temporary/live; markup; allow/avoid selection; engine-game manual move; if `Input.insert` 1/2 → `insertMove`; otherwise `onClicked` (play move/preview branch); double-click → `onDoubleClicked` (find move) if enabled & not playing |
| Right click | `openRightClickMenu`: suggestion/variation row click; click an occupied point → `RightClickMenu2` (jump/exchange/delete/move/review); elsewhere context menu; if none → undo one move (`undoForRightClick`) |
| Middle click (release) | `playCurrentVariation()` |
| Wheel | scroll up/down → undo/redo one move; if branch shown → `doBranch(∓1)`; over sub-board → `processSubboardMouseWheelMoved` takes priority; over candidate list may have its own listener; while over sub-board may switch variations |
| Move | hover updates candidate variant (mouse-over suggestions), candidate preview; may show winrate graph info; may show rect; `onMouseMoved` |
| Drag | allow/avoid region when Alt/selectMode; stone drag if enabled; else mouse drag hook (markup/draw) |
| Alt+click | if allow/avoid exists → `clearSelect.doClick()` |
| Mouse enter/exit | stop temporary board maybe; clear hover candidates |

**Sub-board mouse:** left/right click on sub-board switches the displayed variation
(`processPressOnSub`), wheel moves through candidates (`processSubboardMouseWheelMoved`), mouse
hover may update sub-board candidates (`processSubOnMouseMoved`). New UI must wire sub-board
interaction separately if it becomes a real component.

**Other windows' keys (do not regress):**

- `InputIndependentMainBoard` duplicates the 54-case key map for the floating main board, with
  independent-board calls (`independentMainBoard.boardRenderer`, `doBranch`,
  `replayBranchIndependentMainBoard`); Alt+7 is absent; still uses same core methods.
- `InputSubboard`: Alt+R `engineManager.stopEngineGame(-1,true)`, Alt+T
  `toolbar.btnEnginePkStop.doClick()`; mouse/wheel pass-through to subboard.
- `InputIndependentSubboard`: Space, Q, W (independent board-specific).
- `gtpShortKey` (engine-game input): E toggles GTP console only.
- `MoveListFrame`: Y toggle HawkEye, U candidates, Space ponder, Q always-on-top, O open file
  (multiple components register it); clickable rows jump to move.
- `GtpConsolePane`: E toggles console.
- `InputSubboard` is added/removed by `LizzieFrame.addInput/removeInput`; `noInput` field tracks
  which listener set is installed.
- Other dialogs have text-field default buttons (Enter) and Esc where standard Swing; do not
  assume global shortcuts work while a text field/modal dialog is focused.

### 3.2 Shortcut label audit (important)

Menu item labels advertise shortcuts, but **labels are not handlers**. Verified mismatches/stale
text (from `LizzieFrame.commands` / property strings):
- `LizzieFrame.commands.keyD` says “d|show/hide dynamic komi” and `keyE` says
  “e|toggle evaluation coloring”; the code instead binds Alt+D (engine params), Shift+D
  (rules), E (GTP console), Alt+K (evaluation colour).
- `keyY` in old help claims “show hawk-eye” (still Y), `keyHand` H/Y claims raw net (H yes; Y is
  hawk eye), `keyB` says back to main (plain B yes, but Ctrl+B/Alt+B also mapped), `keySlash`
  says estimate, `keyA` says auto analysis (yes), `keyU` candidate list (yes).
- Menu labels such as `Menu.breakGame (Space)` map to `togglePonderMannul()` (stop/pause AI);
  `Menu.breakEngineGame` (Alt+R) / `Menu.pauseEngineGame` (Alt+T) are handled only by
  `InputSubboard`, not `Input.java`.
- When the new shortcut overlay/help is regenerated, derive it from `Input.java` (and
  `InputSubboard`/independent input) rather than the old `commands` array. If labels stay, fix
  them to avoid two sources of truth.

---

## 4. State contracts that outlive the layout

### 4.1 Singletons and startup order

`Lizzie` static fields: `frame`, `board`, `config`, `leelaz`, `leelaz2` (sub-engine),
`engineManager`, `gtpConsole`, `resourceBundle`, `analysisEngine`?, etc. Startup order in
`Lizzie.start(int index, boolean loadDefault)`:

1. `board = new Board()`.
2. `frame = new LizzieFrame()` — this constructs `boardRenderer`(s), `subBoardRenderer`,
   `variationTree`, `winrateGraph`, **`toolbar = new BottomToolbar()`**, **`topPanel`**,
   **`menu = new Menu()`**, right-click menus, and all sub-panels/components.
3. `LizzieFrame.toolbar.setPopupMenu()`, `LizzieFrame.menu.doubleMenu(true)`, `frame.reSetLoc()`,
   `frame.showMainPanel()`, `frame.addResizeLis()`.
4. Swing `invokeLater`: load command-line SGF / resume / focus.
5. `gtpConsole = new GtpConsolePane(frame)` (hidden by persisted flag).
6. restore independent windows/controller; `Thread.sleep(60)`; `new EngineManager(config, index,
   loadDefault)` (may show `LoadEngine` / engine chooser).
7. `autoReplayBranch` if configured.

A new shell still needs: a `Board` before any UI model, `Config` loaded before frame, menus and
toolbar objects available before `EngineManager` starts (the engine path calls menu/toolbar
methods), and the same async order for persisted windows. Replacing `LizzieFrame` with another
`JFrame` subclass is possible only if `Lizzie.frame` references and all callers are still valid
(or a facade preserves the used API).

### 4.2 Persistence keys (do not rename)

- `config.txt` main settings (`Config.java` huge `uiConfig` map + many fields); `persist` file
  stores window/panel geometry and last state (`Config.persist`, `persistedUi`); `persist` keys
  include panel sizes/positions, `ctrl-position`, `gtp-console-position`, open states
  (`gtp-console-opened`, `show-badmoves-frame`, `show-suggestions-frame`, etc.).
- Examples of persisted ui keys: `show-subboard`, `show-winrate-graph`, `show-comment`,
  `show-variation-graph`, `show-list-pane`, `show-captured`, `show-status`, `show-coordinates`,
  `allow-move-number`, `extra-mode`, `large-winrate-graph`, `large-sub-board`, `show-double-menu`,
  `show-top-tool-bar`, `auto-wrap-tool-bar`, `show-top-tool-bar`, `read-komi`,
  `show-suggestion-variations`, `liveButton`, `share`, `kataEstimate`, `flashAnalyze`,
  `batchOpen`, `openfile`, `savefile`, `countButton`, `finalScore`, `heatMap`, `badMoves`,
  `analyze-list`, `refresh`, `analyse`, `tryPlay`, `setMain`, `backMain`, `clearButton`,
  `deleteMove`, `move-rank`, `move`, `coords`, `autoPlay`, etc.
- `config.shareLabel1..3`, `share-label-*`; theme paths; `persistedUi` positions for many
  windows (`autoPlay`? controller, GTP console, etc.). New UI should either read/write the same
  keys or migrate explicitly; otherwise users lose settings. `deletePersist(true)` (Reset frame
  location) must still work for new layout.
- `Save and load` temp game data; recent files list; `last-folder`; `last-engine`.

### 4.3 Cross-object entry points (public methods other classes call)

- `LizzieFrame.*` (most feature handlers in Section 2) — safe seam if signature stays.
- `LizzieFrame.menu` methods: `changeEngineIcon`, `changeEngineIcon2`, `changeicon`,
  `clearAllowAvoidButtonState`, `clearInsert`, `clearSelect` (field/button), `doubleMenu`,
  `refreshDoubleMoveInfoStatus`, `refreshLimitStatus`, `setBtnRankMark`, `setChkShowBlack`,
  `setChkShowWhite`, `setEngineMenuone2status`, `setPda`, `setUseGfPda`, `setUseWrn`, `showPda`,
  `toggleDoubleMenuGameStatus`, `toggleEngineMenuStatus`, `updateEngineMenu`,
  `updateFastLinks`, `updateMenuStatusForEngine`, `updateMenuAfterEngine`, `updateRecentFileMenu`,
  `updateSingleMenu`, `resetMinPlayoutsForNextMove`, etc.
- `LizzieFrame.toolbar` fields/methods (the long list in 5.1): used by `EngineManager`,
  `EngineGameInfo`, `Leelaz`, `Board`, `Config`, `ReadBoard`, `StartAnaDialog`,
  `NewEngineGameDialog`, `NewAnaGameDialog`, `NewGameDialog`, `EnginePkConfig`, `AutoPlay`,
  `SetAiTimes`, `ToolbarPositionConfig`, `ConfigDialog2`, `FirstUseSettings`, `AnalysisTable`,
  `LizzieFrame`, `IndependentMainBoard`, `InputSubboard`, `GtpConsolePane` etc.
- `Input` static fields: `Input.insert`, `Input.selectMode`, `Input.tempDrag`,
  `Input.Draggedmode`; `LizzieFrame.allowcoords`, `LizzieFrame.avoidcoords`.
- `LizzieFrame` public fields: `boardRenderer`, `boardRenderer2`, `subBoardRenderer`,
  `winrateGraph`, `analysisFrame`, `analysisFrame2`, `moveListFrame`, `moveListFrame2`,
  `analysisTable`, `estimateResults`, `independentMainBoard`, `independentSubBoard`, `floatBoard`,
  `contributeView`, `tsumeGoFrame`? (private, window managed in frame), `rightClick` menus,
  `isCounting`, `isPlayingAgainstLeelaz`, etc. Layout colleague should read 5.3 before removing/
  renaming any of these.

### 4.4 Data and analysis provenance (for display components)

- Engine candidates displayed in table/board come from `MoveData`/`BestMove`-like data in
  `rules`/`analysis` and are refreshed on node change/engine updates. `WinrateGraph` and
  `MoveListFrame` read board history / analysis data; maintain their update hooks (`refresh`,
  `updateMoveList`, `renderVarTree`, `updateTitle`, `refreshCurrentMove`).
- `BoardHistoryNode` stores move, comment, SGF properties, best moves, winrate/score; moves can
  be edited/deleted; branch state includes main branch. New UI must keep `Lizzie.board` as sole
  source of truth (no shadow game state).
- `GameInfo` holds players/result/komi/rules; `GameInfoDialog`, `SetKomi`, GTP `komi`, SGF load
  and `NewGameDialog`/`NewAnaGameDialog`/`NewEngineGameDialog` all update it; toolbar komi field
  (`Menu.txtKomi`) is kept in sync in multiple places (`Board`, `GameInfo`, `NewAnaGameDialog`,
  `SetKomi`, GTP console). New UI needs a single komi binding or must preserve these syncs.

---

## 5. Coupling / global-state hazards (prioritized for the redesign)

### 5.1 `LizzieFrame.menu.*` and `LizzieFrame.toolbar.*` are de-facto public APIs

Evidence: references from outside `Menu.java` / `BottomToolbar.java` (grep `LizzieFrame.(menu|toolbar).`):

- **Menu** consumers: `EngineManager`, `Leelaz`, `LizzieFrame`, `Lizzie`, `Config`,
  `FirstUseSettings`, `IndependentMainBoard`, `TsumeGoFrame`, `Input`, `MovenumberDialog`,
  `NewAnaGameDialog`, `NewGameDialog`, `GtpConsolePane`, `SetKataEngines`, `SetKataPDA`,
  `ConfigDialog2`, `SuggestionInfoOrderSettings`, `OtherPrograms`, `Board`, `GameInfo`,
  `SetKataEngines`, etc. Examples: `menu.changeEngineIcon(...)`, `menu.clearSelect.doClick()`,
  `menu.txtKomi`, `menu.txtPDA`, `menu.pondering`?, `menu.setBtnRankMark()`,
  `menu.toggleEngineMenuStatus(...)`, `menu.updateEngineMenu(...)`, `menu.doubleMenu(...)`,
  `menu.chkShowWinrate` etc.
- **Toolbar** consumers include the same engine/board/dialog classes. `toolbar` fields are read
  and written at runtime: `chkAutoAnalyse`, `chkAna*`, `txtAna*`, `txtFirstAnaMove`,
  `txtLastAnaMove`, `firstMove`, `lastMove`, `chkAutoPlay*`, `txtAutoPlay*`, `isAutoPlay`,
  `chkenginePk*`, `txtenginePk*`, `enginePkBlack/White`, `lblenginePkResult`,
  `engineBlackToolbar/engineWhiteToolbar`, `isEngineGameHandicapToolbar`, `isGenmoveToolbar`,
  `isRandomMove`, `randomMove`, `randomDiffWinrate`, `maxGameMoves`, `checkGameMaxMove`,
  `enginePkSaveWinrate`, `AutosavePk`, `exChangeToolbar`, `batchPkNameToolbar`, `anaPanelOrder`,
  `autoPlayOrder`, `enginePkOrder`, `rightMode`, `chkAutoMain`, `chkAutoSub`, `txtAutoMain`,
  `txtAutoSub`, `setkomi`, `currentEnginePkSgfNum`, `isPkStop`, `isPkGenmoveStop`,
  `isPkStopGenmoveB`, etc.

**Consequences:** you cannot simply delete or hide `BottomToolbar`/`Menu` and replace with new
components — other code will dereference fields or call methods, and state written by dialogs
will not reach your new controls. Lowest-risk design:

- keep `BottomToolbar` and `Menu` objects alive as **state/adapter objects** even if their
  visual representation is replaced/embedded; or
- build a facade/controller with the same public fields/methods and update the ~30 call sites
  in a separate coordinated refactor; do not mix.

For quickest safe path, keep original `Menu`/`BottomToolbar` instances but re-parent/restyle
them, or have new UI bind to those fields. If an element is removed visually, still keep a
hidden host bound to it or refactor callers.

### 5.2 Singletons, static state and initialization order

- `Lizzie.frame`, `Lizzie.board`, `Lizzie.config`, `Lizzie.leelaz`, `Lizzie.leelaz2`,
  `Lizzie.engineManager`, `Lizzie.resourceBundle` are static and dereferenced everywhere without
  null checks. A new shell must assign `Lizzie.frame` to itself (or a compatible controller)
  before constructing subwindows; tests/tools also assume it. See startup order in 4.1.
- Static UI fields in `LizzieFrame`: `boardRenderer`, `boardRenderer2`, `subBoardRenderer`,
  `winrateGraph`, `menu`, `toolbar`, `urlSgf`, `allowcoords`, `avoidcoords`, `canGoAfterload`,
  `isSavingRaw`, etc. `BoardRenderer` painting reads static UI state; a second window may
  replace `LizzieFrame.boardRenderer` and change what main window draws. Same for
  `Input.insert/selectMode/tempDrag/Draggedmode`, `RightClickMenu.coords`.
- Global `Config` fields are mutated directly by many dialogs/actions (not always via setter),
  so an event model that caches them will go stale. Prefer direct reads of `Lizzie.config.*` or
  a notification hook.
- Global theme/LAF is installed at startup (`Lizzie.setLookAndFeel` → `RefreshTheme.install`);
  `ConfigDialog2` theme changes mutate `Theme` and reload; new components must use the same
  FlatLaf/Refresh UI defaults and theme resources to stay consistent with `ui-refresh.md`.

### 5.3 Main-window geometry, hit-testing and painting are one module

- `paintMianPanel(Graphics)` (`LizzieFrame.java:3613` onward) both **lays out** and paints board,
  subboard(s), candidate table bounds, winrate graph, variation tree, etc.; it computes and
  writes `boardX/Y/maxSize`, `grx/gry/grw/grh`, `statx/staty/statw/stath`, `subMaxSize`,
  `varTreeX/Y/W/H`, etc. Many other methods read these coordinates for mouse hit-testing and
  screenshots (`saveImage`, `saveWinrate`, `processSubOnMouseMoved`, `onClicked`,
  `processPressOnSub`, `processMouseMoveOnWinrateGraph`, `isMouseOver...`).
- `basePanel` is a `JLayeredPane` with absolute bounds; `reSetLoc()` computes every child's bounds.
  `listScrollpane` (Swing table) lives inside the custom-painted area; `mainPanel`'s own mouse
  listener (Input) handles board, subboard, graph; `listScrollpane`/`varTree` have extra
  listeners. Many `setBounds` and clipping tricks (large graph/subboard etc.).
- `Utils.zoomIn/zoomOut`, `AwareScaled`, `Config.isScaled`, DPI/Win scaling and window resizing
  affect coordinates; all mouse handlers pass through `Utils.zoomOut`/`zoomIn`. A replacement
  must keep the same coordinate transform or re-wire every handler.
- `LizzieFrame.refresh()` is called at the end of every key press and by nearly every action; it
  recomputes visibility/position and repaints. Mixing real Swing layout with the existing
  `paintMianPanel` geometry needs a single owner for geometry to avoid stale `boardX` etc.
- **Recommendation for layout work:** do not re-parent the existing custom-painted components
  into a new GridBag without updating `paintMianPanel` and the hit-tests together. Either:
  (a) new shell as a **separate frame/shell class** that hosts real components and calls
  `Lizzie.frame` handlers + reads `Lizzie.board` (keeping old `LizzieFrame` alive hidden as
  controller), or (b) a new layout class with explicit boxes passed into painting/hit-testing.
  The layout-plan doc should choose one; this inventory's feature methods are valid in either.

### 5.4 Input/focus is explicit and mode-dependent

- `addInput/removeInput` attaches `Input` to `mainPanel` (key/mouse/wheel), `varTreeScrollPane`
  (keys), and `toolbar` (wheel); when removed, `InputSubboard` handles mouse/wheel on mainPanel
  and `gtpShortKey`/engine-game keys; `noInput` flag tracks it.
- Dialogs generally do not register global shortcuts; they must be reachable through buttons
  (and menu items remain usable when the main frame is focused).
- `LizzieFrame.setMainPanelFocus()` must still be called (startup/after dialogs) or shortcuts
  silently stop working; many dialogs call focus restoration.
- `Input.keyPressed` calls `Lizzie.frame.refresh()` unconditionally at the end (even if no case
  handled). Shortcut handling may be bypassed when text fields or subwindows have focus. A new
  layout with real text fields must not accidentally let board shortcuts fire while typing.
- `Input` uses `e.isAltDown()` in mouse handlers etc.; many actions are only mouse-driven
  (wheel, subboard click); ensure new components forward equivalent events.

### 5.5 View/mode state is a matrix, not independent booleans

- `Config.extraMode` (`Normal`, `Four_Sub`, `Double_Engine`, `Thinking`, `Min`, `Float_Board`)
  and `getExtraModeValue`; `toggleExtraMode` calls `Lizzie.frame.extraMode(...)`, which
  **recreates renderers, sets window bounds, hides/shows panels, moves analysis frames and
  triggers engine switching**. E.g. Double_Engine hides subboard/comment/captured/variation/
  winrate, sets `boardRenderer2`, sets engine 2 status, may recreate MoveList/Analysis frames,
  calls `setMovelistAll2()`. Thinking/Four_Sub create additional `SubBoardRenderer`s and hide
  list scroll; `minMode` closes many panels; toggling winrate/list while in Min mode switches
  back to Normal (`toggleExtraMode(0)`) — a side effect.
- `Config.showListPane()` is computed from `extraMode`, `largeWinrateGraph`; `showLargeSubBoard`,
  `showLargeWinrateOnly`, etc. are mode predicates. `toggleShowListPane` writes `extraMode` and
  may reset large graphs. `toggleLargeWinrate` may hide/show subboard and sets
  `hideSubBoardFromLargeWinrate`. A new layout that computes visibility on its own will drift
  from these rules and from persisted state; call the existing toggles or port the matrix.
- `toggleScoreMode`, `startTemporaryBoard`, `toggleTryPlay`, `togglePolicy/Heatmap`,
  `toggleIndependentMainBoard`, `independentBoardMode`, `switchToCustomMode`, `defaultMode`,
  `classicMode`, `minMode` all mutate multiple panels/windows. They are commands with side
  effects, not pure view flags.
- Float board mode (`ExtraMode.Float_Board`): `FloatBoard`/`IndependentMainBoard` windows plus
  click routing (`Input.isFloatBoardMode` paths, `onClickedWinrateOnly`, `ReadBoard` creates
  `FloatBoard`) — new shell must preserve or explicitly retire this mode with a migration plan.

### 5.6 Engine-game / double-engine coupling

- `EngineManager.isEngineGame` gates input (`Input.mousePressed` routes to
  `onClickedForManul`; `togglePonderMannul` returns; `GtpConsolePane.postCommand` refuses);
  `InputSubboard` has only Alt+R/Alt+T; `gtpShortKey` only E; normal shortcuts are removed via
  `removeInput(true)`. If new chrome keeps normal shortcuts active during engine game, it can
  corrupt game state / send commands unexpectedly. Preserve the mode guard.
- `NewEngineGameDialog` sets many `toolbar` fields and calls `toolbar.startEngineGame()`.
  `EngineManager` updates `toolbar.enginePk*`, `lblenginePkResult`, `btnEnginePkStop`, engine
  combo boxes, `currentEnginePkSgfNum`, etc. `EnginePkConfig` mutates toolbar fields and calls
  `setGenmove()`. New UI must keep those objects in sync (adapter/same object).
- Double engine: `AnalysisFrame(2)` / `MoveListFrame(2)` / `boardRenderer2` are created only when
  mode active; `Lizzie.leelaz2` may be null; `EngineManager` `engineList`, menus `engine2[]`,
  `setEngineMenuone2status`, `changeEngineIcon2`, `setMovelistAll2`, `refreshDoubleMoveInfoStatus`
  etc. Removing/rebuilding the second board renderer without updating static `LizzieFrame.
  boardRenderer2` and `EngineManager` callers will break double analysis. Double-engine is also
  why `MoveListFrame`/`AnalysisFrame` need two windows and `EngineManager` has `currentEngineNo2`.
- Engine threads: `Leelaz`/`EngineManager`/`AnalysisEngine` call menu/toolbar update methods from
  engine I/O threads (e.g. `menu.changeEngineIcon`, `menu.updateEngineMenu`,
  `toolbar.lblenginePkResult`). New UI widgets must be updated on the EDT or use thread-safe
  model binding; original code sometimes relies on Swing's repaint tolerance. Keep updates
  EDT-safe and do not block engine threads on modal UI.

### 5.7 Dialog/window lifecycle & null-sensitive singletons

- Many windows are lazily created and cached on `LizzieFrame`: `analysisFrame`, `analysisFrame2`,
  `moveListFrame`, `moveListFrame2`, `analysisTable`, `estimateResults`, `onlineDialog`,
  `browserFrame`, `browserInitializing`, `shareFrame` (unused), `search`, `independentMainBoard`,
  `independentSubBoard`, `floatBoard`, `contributeView`, `tsumeGoFrame`,
  `captureTsumeGoFrame`, `readBoard`, `zen`, `foxKifuDownload`, `configDialog2`, `gtpConsole`.
  `toggle*` methods test null/visibility and create/dispose; `dispose()`/`setVisible(false)`;
  some persist open state in Config (`show-badmoves-frame`, `show-suggestions-frame`,
  `gtp-console-opened`, `is-ctrl-opened`). If new UI embeds these panels into the main window
  instead of separate windows, you must still support the open/close toggle methods, remember
  the pre-existing dual window creation, and keep `LizzieFrame.analysisFrame` etc. references
  valid because other classes read them (e.g., `analysisTable`, `frame.estimateResults`,
  `frame.analysisFrame.isVisible()`).
- Some toggles (`toggleOnlyIndependMainBoard`, `toggleShowIndependMainBoard`,
  `independentBoardMode`) create/destroy the independent monitor windows and reset layout;
  check startup startup persistence (`isShowingIndependentMain`, `isShowingIndependentSub`,
  `isCtrlOpened`). New shell must decide whether these remain OS windows or become embedded
  panels — either way they must be reachable and not crash on startup restoration.
- `AnalysisTable`/`WaitForAnalysis`/`AnalysisEngine` are threaded; `flashAnalyzeGameBatch`
  uses `analysisTable.resetAnalysisMode`, `toolbar.loadAutoBatchFile`, and batch progress during
  long operations. UI must not block EDT while waiting; original uses modal wait windows.
- `GtpConsolePane` is created at startup (not lazily) and must exist for `toggleGtpConsole` / E
  even if hidden. A new shell that drops the console changes `GtpConsole` persistence/E and may
  break `Leelaz` reading/logging? (it reads `Lizzie.gtpConsole` for output).
- `RightClickMenu`/`RightClickMenu2` hold static `coords` and 200 ms timers to reset
  `isShowingRightMenu`; input paths check `isShowingRightMenu` / `isVisible()`. Replacing
  right-click behavior needs equivalent popup blocking/cleanup or board clicks will double-fire.

### 5.8 Intentional legacy / dead wiring (do not “fix” blindly)

- **Share current / batch share** no-ops and Share menu not attached; see 2.21. Bottom toolbar
  Share popup still shows them. Decide with lead whether to hide/disable or leave as-is (the
  UI-refresh prior rule was to change no logic, so keep no-op handlers unless asked).
- **Detailed toolbar** is explicitly deprecated and only added when `isChinese`; its enable
  prompt warns features are obsolete. Leave it hidden/gated (or drop from new UI with explicit
  decision).
- **Help shortcut overlay (`LizzieFrame.commands`)** is stale relative to Input map (see 3.2).
  Use it only as content reference; regenerate or remove stale hints.
- **`Menu.resume` / auto-resume** — menu item commented out; `resumeFile()` is invoked from
  startup config (`autoResume`). Do not present a “Resume” menu item that never worked unless
  wiring it properly.
- **Legacy keys** in resource bundle (e.g. `Menu.defaultPlatform`, `Menu.usePipeline`,
  `Menu.recognizeLastMove`, `Menu.defaultSyncBothSide`, `Menu.setSyncInterval`) have no live
  handlers in this tree; don’t present them as current settings. Verify handler existence before
  adding any of these to new UI.
- **`Config` fields / uiConfig keys** may be written by more code paths than menu exposes
  (e.g. `autoSaveOnExit`, `autoResume`, `useShortcutKataEstimate`); new UI must not drop any
  existing persisted key silently. Enumerate by grepping `uiConfig.put` before deleting old
  controls.

### 5.9 External dependencies that can break UI startup/interaction

- **JCEF/CEF** for `BrowserFrame` (Yike live/room, help manual, live sync): Java-side native
  bundle; `Lizzie.config.browserInitiazed` and `BrowserInitializing` splash gate `bowser()`;
  initialization failure/thread timing matters. Tests on headless/offline machines may hang if
  they open these. Keep lazy init; don't trigger at startup.
- **External C# readboard** (socket, fixed port; `ReadBoard`, `ReadBoardStream`, `Socket*`)
  and **Java BoofCV readboard** (`readboard_java` assets/native libs) may be absent; original
  catches errors with messages. Don't let missing external tool prevent main frame display.
- **Engine processes / SSH / remote**: `Leelaz`, `AnalysisEngine`, `KataEstimate`,
  `ContributeEngine`, `SSHController`, `AnalysisEngineSSHController`,
  `EstimateEngineSSHController`, `ContributeSSHController`; config fields for remote host/port.
  Start/stop, thread lifecycle, and fallback messages must be preserved; new UI should observe
  `EngineManager`'s state rather than spawning engines itself.
- **Network:** `FoxKifuDownload`/`GetFoxRequest`/`FoxRequestQ.jar`, share/kifu search sockets,
  `CheckVersion`, Contribute official site/network. Failures must be messages, not crashes.
- **Themes/fonts**: theme directory loaded by `Theme`; fonts referenced by config may be missing;
  resource bundle 7 locales. New UI must use resource strings (no hard-coded English/Chinese
  leak) and handle long translations; CJK fonts/default fallback are part of UX rules.
- **System scaling/DPI**: `AwareScaled`, `Utils.zoomIn/Out`, `Config.isScaled`,
  `Lizzie.sysScaleFactor`; tests may run at different DPI. Keep scaling hooks.

### 5.10 Operational/QA hazards

- **Threading:** UI state updated from engine threads and scheduled executors (title updater
  every 1 s, engine I/O, `SwingUtilities.invokeLater` inside classes); many methods call
  `Lizzie.frame.refresh()` directly from timers. Test with real engine and delay.
- **Modal/non-modal messages:** many flows use `JOptionPane`/`Utils.showMsg` / `Message`; new UI
  must not block key handlers or lose messages. Keyboard focus after dialogs must return to the
  board (`setMainPanelFocus`).
- **Persistence/exit:** call `Lizzie.shutdown()` (not `dispose`/`System.exit` directly) to
  save state/close engines; force exit is a separate explicit menu item. Window close handler
  should be preserved.
- **Feature flags in `Config` are read in many places:** e.g., `allowDoubleClick`, `allowDrag`,
  `enableClickReview`, `readKomi`, `showSuggestionVariations`, `badmovesalwaysontop`,
  `suggestions-always-ontop`, `playSound`; toggle handlers persist them via `uiConfig.put`.
  New UI should reuse `Config` fields and keys; don’t build a parallel settings store.
- **Rendering correctness/performance:** `paintMianPanel` is large; candidate overlays, heatmap,
  policy, estimate, markup, drawing all paint in one pass and can be expensive. The original
  already has refresh throttling flags (`noRefreshOnMouseMove`, delay candidates, refresh mode).
  New components should keep these performance toggles and avoid repainting the whole board on
  every hover; verify with high playout rates and double engine.
- **Localization:** 7 resource bundles (`DisplayStrings*.properties`); new strings must be added
  for all locales or fallback to default. Changing labels may break automated checks that expect
  old keys (e.g., RefreshSmoke asserts `LizzieFrame.title`). Keep the title resource key working.
- **Tests/scripts:** `tests/RefreshSmoke.java`, `scripts/build-refresh.ps1`, `docs/verification.md`
  currently verify title/LAF/button hover and a screenshot. New layout work should add
  acceptance checks per Section 6 (at least: each major feature area reachable via its new
  command; no old `LizzieFrame.menu.*`/`toolbar.*` dereference breaks; startup/shutdown with
  saved config).

---

## 6. New-UI acceptance checklist (coverage matrix)

Use this as the “no feature lost” gate. A checked item means a user can discover and invoke the
capability without editing config/code, regardless of layout (menu, toolbar, command palette,
context action, or window).

**Chrome & global**
- [ ] All original top-level menu groups represented (File, View, Game, Analyze, Edit, Sync,
      Help, Settings, Contribute; optional QuickLinks; dynamic engine menu(s)).
- [ ] Top toolbar capabilities still reachable (file/analyze/hawk-eye, main/back, turn change,
      controller, markup tools, stone add modes, pass, allow/avoid, game controller, komi/PDA/
      WRN, limits, view filters, rules/tsumego/params/board size/save-load).
- [ ] Bottom toolbar capabilities still reachable (open/save, navigation all 6+goto, refresh,
      analyze, estimate, final score, heatmap, candidates list, move/move-rank/coords, delete,
      clear, set/back main, try-play, auto-play, share, live, flash analyze, batch analyze,
      HawkEye).
- [ ] Main-window panels: board, sub-board(s), winrate graph, candidate table, comment/blunder
      pane, variation graph, captured/status information, temp-game panel, GTP console,
      controller, independent boards can all be shown/hidden and work.
- [ ] Hold X shortcut overlay still works or is replaced by an accurate discoverable shortcut
      reference (updated to real bindings).
- [ ] Keyboard shortcuts in Section 3.1 still work with board focus; shortcuts stay silent when
      editing text; X/Z press-and-hold; engine-game input mode preserved.
- [ ] Mouse interactions in 3.1 still work (left/right/middle/wheel/hover/subboard/region
      selection/double-click/drag); right-click menus for empty and occupied intersections.

**File / SGF**
- [ ] New, Open, Open recent, Open online; multi-file batch open; open via command line.
- [ ] Save, Save as, Save raw, Save raw+comment, Save branch, screenshots main/sub/winrate,
      clipboard copies, SGF copy/paste, temp-game save/load.
- [ ] Load-komi toggle; save/replace confirmations; clean/force exit; auto-resume/autoload
      behavior and shutdown persistence.
- [ ] Recent-file list updates after open/save.

**Navigation/editing**
- [ ] First/last, ±1, ±10, goto number, branch prev/next, branch reorder, set main/back main,
      comment-node jumps, variation tree click, sub-board variation click/wheel, wheel
      undo/redo, R replay/auto-replay, `[`/`]` position.
- [ ] Delete move/branch, undo/redo delete, clear edit cache; game info; board size; exchange/
      rotate/flip; flatten; ladder; clear board; pass.
- [ ] Markup all types + clear; free drawing; allow/avoid region selection + limits + clear;
      right-click add stones/priority/add-as-branch/stone operations.

**Play / AI**
- [ ] New genmove game, new analyze game, new engine game dialogs; continue vs AI all four
      variants; AI time settings; play mode; manual intervention; stop/pause; auto-play.
- [ ] Try play, temporary board, best/current-variation play, genmove; pass; insert/add stone
      modes; double-click/drag/click-review toggles.
- [ ] Auto-play dialog and toolbar controls; auto-analysis dialog/panel; enhance conditions;
      auto-save; start/stop.
- [ ] Ponder toggle; candidate overlays; candidate info options and ordering/delay; next-move
      hint; move numbers/rank; policy/heatmap; evaluation coloring; analysis cache clear.
- [ ] Candidate list window; main candidate table; U/F/Alt+G etc.
- [ ] Winrate graph all controls + save.
- [ ] Comment view/edit, append candidate info, node colour/blunder display, comment control
      bar, filters and thresholds.

**Special tools**
- [ ] HawkEye window all top/bottom tabs, filters, thresholds, jumps, exports, hotkeys;
      independent HawkEye config.
- [ ] Flash analyze: all game, part, all branches, settings, redo; batch flash.
- [ ] Batch analysis: file queue, settings, start/pause/stop, auto-save, progress table.
- [ ] Estimate engine window + settings; Kata estimate overlay variants/shortcut; final score
      mode + ScoreResult (area/territory, dead stones, confirm).
- [ ] Tsumego frame all options + Shift+E; Capture tsumego workflow + Settings + Shift+T; cancel/
      Esc; board restore.
- [ ] Engine game setup + advanced config + runtime controls + manual intervention + batch
      numbers + results; engine-game input guard.
- [ ] Double engine mode: two engines, two boards, two candidate/hawk-eye windows, Ctrl+1..0
      engine switch, second engine menu status, clean exit.
- [ ] Sync: Yike live/room, Fox kifu search, online URL, C#/Java readboard, readboard settings.
- [ ] Contribute: start/stop, settings incl. remote/login, view games/navigation/save/rules.
- [ ] Share/kifu search: private/public kifu search windows reachable; intentional sharing
      no-ops left intentional or product decision recorded.
- [ ] GTP console: send raw commands, special commands, FastCommands, clear, logs; E toggles;
      engine-game behavior.
- [ ] QuickLinks add/edit/launch; Check update; About; Manual; reset frame location.
- [ ] Settings: every ConfigDialog2 tab/field (or re-organized equivalent), FirstUseSettings,
      engine management/config/rules, theme management, language/font/looks (restart notice),
      sound, contribute visibility, and every specialized settings dialog in 2.19.
- [ ] Startup restoration (persisted panels/windows/toolbars, autoload engine/SGF) and shutdown
      persistence work with new layout.

---

## Appendix A. Main menu tree — generated leaf index

Generated from `Menu.java` static construction: leaf label key → main handler calls. Dynamic
submenus (open recent, quick links, engine menus, popup-built rank-mark submenu) are described in
the body. `[x]` = checkable; entries with literal labels have no resource key. This appendix is
evidence of breadth, not a substitute for the area requirements above; labels are the resource
keys (see `DisplayStrings.properties` for English text).


### File (`fileMenu`, Menu.fileMenu)

- **New File** — `Menu.newBoard` (L166) → Lizzie.frame.newEmptyBoard()
- **Open (O)** — `Menu.open` (L176) → Lizzie.frame.openFile()
- **Open recent** — `Menu.openRecent` (L187)
  - **`recentFile` (dynamic, one per recent file)** (L6428) → Lizzie.frame.loadFile(recentF, true, false)
- **Open from online (Q)** — `Menu.openUrl` (L192) → Lizzie.frame.openOnlineDialog()
- **Save (Ctrl+S)** — `Menu.save` (L205) → Lizzie.frame.saveOriFile()
- **Save as (S)** — `Menu.saveAs` (L216) → LizzieFrame.saveFile(false)
- **More save** — `Menu.saveMore` (L227)
  - **Save raw game record (Crtl+Shift+S)** — `Menu.saveRaw` (L231) → LizzieFrame.saveFile(true)
  - **Save raw game record with comment** — `Menu.saveCommentRaw` (L244) → Lizzie.frame.saveRawFileComment()
  - **Save raw branch (Crtl+Alt+S)** — `Menu.saveBranchRaw` (L256) → LizzieFrame.saveCurrentBranch()
  - **Save main board screen shot (Alt+S)** — `Menu.saveMainBoardScreen` (L268) → Lizzie.frame.saveMainBoardPicture()
  - **Save sub board screen shot (Shift+S)** — `Menu.saveSubBoardScreen` (L279) → Lizzie.frame.saveSubBoardPicture()
  - **Save winRatePane screen shot (Shift+Alt+S)** — `Menu.saveWinrate` (L290) → Lizzie.frame.saveImage( Lizzie.frame.statx, Lizzie.frame.staty, (int) (Lizzie.frame.grw * 1.03), Lizzie.frame.grh + Lizzie.frame.stath)
- **Save and load** — `Menu.saveAndLoad` (L307) → Lizzie.frame.showTempGamePanel()
- **Copy Board Screen shot (Shift+C)** — `Menu.copyBoardScreen` (L323) → Lizzie.frame.saveMainBoardToClipboard()
- **Copy SubBoard Screen shot (Alt+C)** — `Menu.copySubBoardScreen` (L337) → Lizzie.frame.copySubBoard()
- **Copy SGF (Ctrl+C)** — `Menu.copySgf` (L351) → Lizzie.frame.copySgf()
- **Paste SGF (Ctrl+V)** — `Menu.pasteSgf` (L364) → Lizzie.frame.pasteSgf()
- **Load komi form SGF game record** — `Menu.loadKomi` (L378) → Lizzie.config.readKomi; Lizzie.config.uiConfig.put("read-komi", Lizzie.config.readKomi)
- **(commented out — not in current menu) `Menu.resume`** — `Menu.resume` (L393)
- **Force exit** — `Menu.forceExit` (L409) → System.exit(0)
- **Exit** — `Menu.exit` (L423) → Lizzie.shutdown()

### View (`viewMenu`, Menu.viewMenu)

- **Panel** — `Menu.panel` (L464)
  - **Sub board (Alt+Z)** — `Menu.subBoard` (L987) → Lizzie.config.toggleShowSubBoard()
  - **WinRate graph (Alt+W)** — `Menu.winrateGraph` (L998) → Lizzie.config.toggleShowWinrate()
  - **Comment panel (Alt+T)** — `Menu.commitPane` (L1009) → Lizzie.config.toggleShowComment()
  - **Variation panel (Shift+G)** — `Menu.variationPane` (L1020) → Lizzie.config.toggleShowVariationGraph()
  - **Variation pane settings** — `Menu.variationPaneSettings` (L1031)
    - **Use scroll pane to expand width** — `Menu.showScrollVariation` (L1034) → showScrollVariation.isSelected(); Lizzie.config.uiConfig.put("show-scroll-variation", Lizzie.config.showScrollVariation); Lizzie.frame.repaint()
    - **Set max width** — `Menu.maxTreeWidth` (L1046) → SwingUtilities.invokeLater( new Runnable() { public void run() { Box box = Box.createVerticalBox(); new JFontLabel(resourceBundle.getString("Menu.maxTreeWidthHint")); label.setAlignmentX(Component.LEFT_ALIGNMENT); box.add(label); Utils.addFiller(box, 5, 5)
    - **Still use scroll pane when out of width(Can't display out region)** — `Menu.ignoreOutOfWidth` (L1102) → ignoreOutOfWidth.isSelected(); Lizzie.config.uiConfig.put("ignore-out-of-width", Lizzie.config.ignoreOutOfWidth); Lizzie.frame.repaint()
  - **Candidates list panel (Alt+G)** — `Menu.listPane` (L1120) → Lizzie.config.toggleShowListPane()
  - **Information panel** — `Menu.informationPane` (L1131) → Lizzie.config.toggleShowCaptured()
  - **Status panel** — `Menu.statusPanel` (L1142) → Lizzie.config.toggleShowStatus()
  - **Gtp panel (E)** — `Menu.gtpPanel` (L1153) → Lizzie.frame.toggleGtpConsole()
  - **Independent game control panel** — `Menu.ctrlPanel` (L1164) → Lizzie.frame.openController()
  - **Visualized panel settings** — `Menu.visualizedPanelSettings` (L1177) → Lizzie.frame.visualizedPanelSettings()
  - **Independent main board (Alt+Q)** — `Menu.independentMainBoard` (L1190) → Lizzie.frame.toggleOnlyIndependMainBoard()
  - **Independent main board (with origin board)** — `Menu.independentMainBoard2` (L1202) → Lizzie.frame.toggleShowIndependMainBoard()
  - **Independent sub board (Alt+A)** — `Menu.independentSubBoard` (L1214) → Lizzie.frame.toggleIndependentSubBoard()
  - **Hawk eye (Y)** — `Menu.hawkEye` (L1226) → Lizzie.frame.toggleBadMoves()
  - **Independent candidates list (U)** — `Menu.SuggestionList` (L1237) → Lizzie.frame.toggleBestMoves()
- **Tool bar** — `Menu.toolbar` (L467)
  - **Top tool bar** — `Menu.topToolBar` (L4101)
    - **Separated** — `Menu.topToolBarSeparated` (L4103) → Lizzie.config.uiConfig.put("show-top-tool-bar", Lizzie.config.showTopToolBar); doAfterChangeToolarPos()
    - **Combined in menu** — `Menu.topToolBarCombined` (L4116) → Lizzie.config.uiConfig.put("show-top-tool-bar", Lizzie.config.showTopToolBar); doAfterChangeToolarPos(); Lizzie.frame.reSetLoc()
    - **Invisible** — `Menu.inVisible` (L4130) → Lizzie.config.uiConfig.put("show-top-tool-bar", Lizzie.config.showTopToolBar); Lizzie.config.uiConfig.optBoolean( "flash-analyze", Lizzie.config.showDoubleMenu && Lizzie.config.showTopToolBar ? false : true); doAfterChangeToolarPos(); Lizzie.frame.reSetLoc()
    - **Auto wrap (Separated only)** — `Menu.autoWrap` (L4151) → Lizzie.config.autoWrapToolBar; Lizzie.frame.topPanel.updateUI(); Lizzie.frame.reSetLoc(); Lizzie.config.uiConfig.put("auto-wrap-tool-bar", Lizzie.config.autoWrapToolBar)
    - **Custom items** — `Menu.customToolbar` (L4327)
      - **Combine/Separate tool bar button** — `Menu.showDoubleMenuBtn` (L4331) → Lizzie.config.showDoubleMenuBtn; Lizzie.config.uiConfig.put("show-double-menu-btn", Lizzie.config.showDoubleMenuBtn); toggleShowDoubleMenuButton(Lizzie.config.showDoubleMenuBtn)
      - **Basic buttons(Separated only)** — `Menu.showBasicBtn` (L4345) → Lizzie.config.showBasicBtn; Lizzie.config.uiConfig.put("show-basic-btn", Lizzie.config.showBasicBtn); doubleMenu(false)
      - **Play move tools** — `Menu.playMoveTools` (L4359) → Lizzie.config.showEditbar; Lizzie.config.uiConfig.put("show-edit-bar", Lizzie.config.showEditbar); toggleShowEditbar(Lizzie.config.showEditbar)
      - **Allow/avoid region tools** — `Menu.allowAvoidTools` (L4372) → Lizzie.config.showForceMenu; Lizzie.config.uiConfig.put("show-force-menu", Lizzie.config.showForceMenu); toggleShowForce(Lizzie.config.showForceMenu)
      - **Game controller** — `Menu.showGameController` (L4385) → Lizzie.config.showDoubleMenuGameControl; Lizzie.config.uiConfig.put( "show-double-menu-game-control", Lizzie.config.showDoubleMenuGameControl); setKomiPanelExtra()
      - **Max analyze per move(Time)(Seconds)** — `Menu.showTimeLimitController` (L4400) → Lizzie.config.showTimeControlInMenu; Lizzie.config.uiConfig.put( "show-time-control-in-menu", Lizzie.config.showTimeControlInMenu); setKomiPanelExtra()
      - **Max analyze per move(Playout)** — `Menu.showPlayoutLimitController` (L4414) → Lizzie.config.showPlayoutControlInMenu; Lizzie.config.uiConfig.put( "show-playout-control-in-menu", Lizzie.config.showPlayoutControlInMenu); setKomiPanelExtra()
      - **Candidate analyze Controller** — `Menu.showAnalyzeController` (L4428) → Lizzie.config.showAnalyzeController; Lizzie.config.uiConfig.put( "show-analyze-controller", Lizzie.config.showAnalyzeController); setKomiPanelExtra()
      - **Candidate display Controller** — `Menu.showCandidateController` (L4443) → Lizzie.config.showDoubleMenuVar; Lizzie.config.uiConfig.put("show-double-menu-var", Lizzie.config.showDoubleMenuVar); setKomiPanelExtra()
      - **Candidate info Controller** — `Menu.showCandidateInfoController` (L4457) → Lizzie.config.showDoubleMenuMoveInfo; Lizzie.config.uiConfig.put( "show-double-menu-moveinfo", Lizzie.config.showDoubleMenuMoveInfo); setKomiPanelExtra()
      - **Rule** — `Menu.showRuleMenu` (L4472) → Lizzie.config.showRuleMenu; Lizzie.config.uiConfig.put("show-rule-menu", Lizzie.config.showRuleMenu); setKomiPanelExtra()
      - **Tsumego** — `Menu.showTsumeGoMenu` (L4485) → Lizzie.config.showTsumeGoMenu; Lizzie.config.uiConfig.put("show-tsume-go-menu", Lizzie.config.showTsumeGoMenu); setKomiPanelExtra()
      - **Parameter** — `Menu.showParamMenu` (L4498) → Lizzie.config.showParamMenu; Lizzie.config.uiConfig.put("show-param-menu", Lizzie.config.showParamMenu); setKomiPanelExtra()
      - **Goban** — `Menu.showGobanMenu` (L4511) → Lizzie.config.showGobanMenu; Lizzie.config.uiConfig.put("show-goban-menu", Lizzie.config.showGobanMenu); setKomiPanelExtra()
      - **Save** — `Menu.showSaveLoadMenu` (L4524) → Lizzie.config.showSaveLoadMenu; Lizzie.config.uiConfig.put("show-saveload-menu", Lizzie.config.showSaveLoadMenu); setKomiPanelExtra()
  - **Bottom tool bar** — `Menu.bottomToolBar` (L4202)
    - **Visible** — `Menu.visible` (L4206) → LizzieFrame.toolbar.setVisible(true); doubleMenu(false); Lizzie.frame.reSetLoc()
    - **Invisible** — `Menu.inVisible` (L4220) → LizzieFrame.toolbar.setVisible(false); doubleMenu(false); Lizzie.frame.reSetLoc()
    - **详细工具栏(过时的)(仅中文)** — `详细工具栏(过时的)(仅中文)` (L4234)
      - **使用详细工具栏** — `使用详细工具栏` (L4237) → SwingUtilities.invokeLater( new Runnable() { public void run() { int ret = JOptionPane.showConfirmDialog( Lizzie.frame, "详细工具栏已过时,其中的内容可以在顶部/底部工具栏中...; LizzieFrame.toolbar.setVisible(true); Lizzie.frame.reSetLoc()
      - **显示拓展/隐藏详细工具栏按钮** — `显示拓展/隐藏详细工具栏按钮` (L4269) → Lizzie.config.showDetailedToolbarMenu; Lizzie.config.uiConfig.put( "show-detailed-toolbar-menu", Lizzie.config.showDetailedToolbarMenu); LizzieFrame.toolbar.restShowDetail()
      - **设置模块顺序** — `设置模块顺序` (L4282) → new ToolbarPositionConfig(); toolbarPositionConfig.setVisible(true)
    - **Custom items** — `Menu.customToolbar` (L4585)
      - **Sync** — `BottomToolbar.liveButton` (L4589) → Lizzie.config.liveButton; Lizzie.config.uiConfig.put("liveButton", Lizzie.config.liveButton); LizzieFrame.toolbar.reSetButtonLocation()
      - **Share** — `BottomToolbar.share` (L4601) → Lizzie.config.share; Lizzie.config.uiConfig.put("share", Lizzie.config.share); LizzieFrame.toolbar.reSetButtonLocation()
      - **KataEstimate** — `BottomToolbar.kataEstimate` (L4613) → Lizzie.config.kataEstimate; Lizzie.config.uiConfig.put("kataEstimate", Lizzie.config.kataEstimate); LizzieFrame.toolbar.reSetButtonLocation()
      - **FlashAnalyze** — `BottomToolbar.flashAnalyze` (L4626) → Lizzie.config.flashAnalyze; Lizzie.config.uiConfig.put("flash-analyze", Lizzie.config.flashAnalyze); LizzieFrame.toolbar.reSetButtonLocation()
      - **AutoAnalyze** — `BottomToolbar.batchOpen` (L4638) → Lizzie.config.batchOpen; Lizzie.config.uiConfig.put("batchOpen", Lizzie.config.batchOpen); LizzieFrame.toolbar.reSetButtonLocation()
      - **Open** — `BottomToolbar.openfile` (L4650) → Lizzie.config.openfile; Lizzie.config.uiConfig.put("openfile", Lizzie.config.openfile); LizzieFrame.toolbar.reSetButtonLocation()
      - **Save** — `BottomToolbar.savefile` (L4662) → Lizzie.config.savefile; Lizzie.config.uiConfig.put("savefile", Lizzie.config.savefile); LizzieFrame.toolbar.reSetButtonLocation()
      - **Estimate** — `BottomToolbar.countButton` (L4674) → Lizzie.config.countButton; Lizzie.config.uiConfig.put("countButton", Lizzie.config.countButton); LizzieFrame.toolbar.reSetButtonLocation()
      - **FinalScore** — `BottomToolbar.finalScore` (L4687) → Lizzie.config.finalScore; Lizzie.config.uiConfig.put("finalScore", Lizzie.config.finalScore); LizzieFrame.toolbar.reSetButtonLocation()
      - **RawNet** — `BottomToolbar.heatMap` (L4699) → Lizzie.config.heatMap; Lizzie.config.uiConfig.put("heatMap", Lizzie.config.heatMap); LizzieFrame.toolbar.reSetButtonLocation()
      - **Hawk eye / bad moves (`badMoves` checkbox)** (L4711) → Lizzie.config.badMoves; Lizzie.config.uiConfig.put("badMoves", Lizzie.config.badMoves); LizzieFrame.toolbar.reSetButtonLocation()
      - **AnalyzeList** — `BottomToolbar.analyzeList` (L4724) → Lizzie.config.analyzeList; Lizzie.config.uiConfig.put("analyze-list", Lizzie.config.analyzeList); LizzieFrame.toolbar.reSetButtonLocation()
      - **Refresh** — `BottomToolbar.refresh` (L4737) → Lizzie.config.refresh; Lizzie.config.uiConfig.put("refresh", Lizzie.config.refresh); LizzieFrame.toolbar.reSetButtonLocation()
      - **StartAnalyze** — `BottomToolbar.analyse` (L4749) → Lizzie.config.analyse; Lizzie.config.uiConfig.put("analyse", Lizzie.config.analyse); LizzieFrame.toolbar.reSetButtonLocation()
      - **Try** — `BottomToolbar.tryPlay` (L4761) → Lizzie.config.tryPlay; Lizzie.config.uiConfig.put("tryPlay", Lizzie.config.tryPlay); LizzieFrame.toolbar.reSetButtonLocation()
      - **SetAsMain** — `BottomToolbar.setMain` (L4773) → Lizzie.config.setMain; Lizzie.config.uiConfig.put("setMain", Lizzie.config.setMain); LizzieFrame.toolbar.reSetButtonLocation()
      - **BackMain** — `BottomToolbar.backMain` (L4785) → Lizzie.config.backMain; Lizzie.config.uiConfig.put("backMain", Lizzie.config.backMain); LizzieFrame.toolbar.reSetButtonLocation()
      - **Clear** — `BottomToolbar.clearButton` (L4797) → Lizzie.config.clearButton; Lizzie.config.uiConfig.put("clearButton", Lizzie.config.clearButton); LizzieFrame.toolbar.reSetButtonLocation()
      - **Delete** — `BottomToolbar.deleteMove` (L4810) → Lizzie.config.deleteMove; Lizzie.config.uiConfig.put("deleteMove", Lizzie.config.deleteMove); LizzieFrame.toolbar.reSetButtonLocation()
      - **MoveRank** — `BottomToolbar.moveRank` (L4822) → Lizzie.config.moveRank; Lizzie.config.uiConfig.put("move-rank", Lizzie.config.moveRank); LizzieFrame.toolbar.reSetButtonLocation()
      - **MoveNumber** — `BottomToolbar.move` (L4834) → Lizzie.config.move; Lizzie.config.uiConfig.put("move", Lizzie.config.move); LizzieFrame.toolbar.reSetButtonLocation()
      - **Coords** — `BottomToolbar.coords` (L4846) → Lizzie.config.coords; Lizzie.config.uiConfig.put("coords", Lizzie.config.coords); LizzieFrame.toolbar.reSetButtonLocation()
      - **AutoPlay** — `BottomToolbar.autoPlay` (L4858) → Lizzie.config.autoPlay; Lizzie.config.uiConfig.put("autoPlay", Lizzie.config.autoPlay); LizzieFrame.toolbar.reSetButtonLocation()
- **Main board/frame position** — `Menu.mainBoardPos` (L471)
  - **Move to left ([)** — `Menu.leftMove` (L475) → Lizzie.frame.refresh()
  - **Move to right (])** — `Menu.rightMove` (L488) → Lizzie.frame.refresh()
- **Coordinates (C)** — `Menu.coordsMenu` (L501) → Lizzie.config.toggleCoordinates(); Lizzie.frame.refresh()
- **Move number (M)** — `Menu.moveMenu` (L514)
  - **None** — `Menu.noMoveNum` (L626) → Lizzie.config.setMoveNumber(0)
  - **Last one** — `Menu.lastOneMoveNum` (L638) → Lizzie.config.setMoveNumber(1)
  - **Last five** — `Menu.lastFiveMoveNum` (L650) → Lizzie.config.setMoveNumber(5)
  - **Last ten** — `Menu.lastTenMoveNum` (L662) → Lizzie.config.setMoveNumber(10)
  - **All** — `Menu.allMoveNum` (L674) → Lizzie.config.setMoveNumber(-1)
  - **Custom** — `Menu.anyMoveNum` (L686) → new MovenumberDialog(); mvDialog.setVisible(true)
  - **Always start from 1** — `Menu.moveNumberAlwaysFromOne` (L699) → Lizzie.config.showMoveNumberFromOne; Lizzie.config.uiConfig.put("movenumber-from-one", Lizzie.config.showMoveNumberFromOne); Lizzie.config.uiConfig.putOpt("show-moveall-inbranch", false); Lizzie.frame.refresh()
  - **From 1 in branch** — `Menu.moveNumberInBracnhFromOne` (L721) → Lizzie.config.uiConfig.put( "new-move-number-in-branch", Lizzie.config.newMoveNumberInBranch)
  - **Continue in branch** — `Menu.moveNumberInBracnhFromOneContinue` (L739) → Lizzie.config.uiConfig.put( "new-move-number-in-branch", Lizzie.config.newMoveNumberInBranch)
  - **Show all move numbers in branch (Ctrl+M)** — `Menu.showAllMoveNumberInBranch` (L760) → Lizzie.config.toggleShowMoveAllInBranch(); Lizzie.frame.refresh()
  - **Show move number on variation pane** — `Menu.showMoveNumberOnVariationPane` (L777) → Lizzie.config.showVarMove; Lizzie.config.uiConfig.put("show-var-move", Lizzie.config.showVarMove); Lizzie.frame.renderVarTree(0, 0, false, false)
- **Move rank mark (Alt+M)** — `Menu.moveRankMenu` (L518)
- **Candidates info** — `Menu.Suggestions` (L523)
  - **WinRate** — `Menu.winrate` (L901) → Lizzie.config.showWinrateInSuggestion; Lizzie.config.uiConfig.put( "show-winrate-in-suggestion", Lizzie.config.showWinrateInSuggestion); Lizzie.frame.refresh(); refreshDoubleMoveInfoStatus()
  - **Visits** — `Menu.visits` (L916) → Lizzie.config.showPlayoutsInSuggestion; Lizzie.config.uiConfig.put( "show-playouts-in-suggestion", Lizzie.config.showPlayoutsInSuggestion); Lizzie.frame.refresh(); refreshDoubleMoveInfoStatus()
  - **Score lead** — `Menu.scoreLead` (L931) → Lizzie.config.showScoremeanInSuggestion; Lizzie.config.uiConfig.put( "show-scoremean-in-suggestion", Lizzie.config.showScoremeanInSuggestion); Lizzie.frame.refresh(); refreshDoubleMoveInfoStatus()
  - **Show score as difference** — `Menu.showScoreAsDiff` (L947) → Lizzie.config.showScoreAsDiff; Lizzie.config.uiConfig.put("show-score-as-diff", Lizzie.config.showScoreAsDiff); Lizzie.frame.refresh()
  - **Custom display order** — `Menu.customInfoOrdr` (L960) → LizzieFrame.openSuggestionInfoCustom(Lizzie.frame)
  - **Set display delay** — `Menu.setCandidatesDelay` (L971) → Lizzie.frame.openCandidatesDelaySettings(Lizzie.frame)
  - **Show candidate order** — `Menu.showSuggestionOrder` (L1274) → Lizzie.config.showSuggestionOrder; Lizzie.config.uiConfig.put("show-suggestion-order", Lizzie.config.showSuggestionOrder)
  - **Reverse color for max value** — `showMaxValueReverse` (L1288) → Lizzie.config.showSuggestionMaxRed; Lizzie.config.uiConfig.put( "show-suggestion-maxred", Lizzie.config.showSuggestionMaxRed)
  - **Use white color for white turn** — `Menu.showWhiteSuggestWhite` (L1304) → Lizzie.config.whiteSuggestionWhite; Lizzie.config.uiConfig.put( "white-suggestion-white", Lizzie.config.whiteSuggestionWhite)
  - **Always show black winRate/score** — `Menu.alwaysShowBlackWinrate` (L1320) → alwaysShowBlackWinrate.isSelected(); Lizzie.config.uiConfig.put("win-rate-always-black", Lizzie.config.winrateAlwaysBlack); Lizzie.frame.refresh()
  - **Show variation on mouse over** — `Menu.showVariationOnMouse` (L1335) → Lizzie.config.showSuggestionVariations; Lizzie.config.uiConfig.put( "show-suggestion-variations", Lizzie.config.showSuggestionVariations)
  - **Variation not refresh on mouse over** — `Menu.noRefreshOnMouse` (L1350) → Lizzie.config.noRefreshOnMouseMove; Lizzie.config.uiConfig.put( "norefresh-onmouse-move", Lizzie.config.noRefreshOnMouseMove)
  - **Set variation replay interval** — `Menu.setReplayInterval` (L1480) → new SetReplayTime(); setReplayTime.setVisible(true)
- **Next move hint (J)** — `Menu.nextMoveHint` (L527)
  - **None** — `Menu.nextMoveHintNone` (L542) → Lizzie.config.setShowNextMoves(false, false)
  - **Simple circle** — `Menu.nextMoveHintSimple` (L554) → Lizzie.config.setShowNextMoves(true, false)
  - **Circle with winRate/score difference(Not candidates or low visits candidate)** — `Menu.nextMoveHintInformation` (L566) → Lizzie.config.setShowNextMoves(true, true)
  - **Set low visits candidate threshold(Current:** — `Menu.minPlayoutsForNextMove` (L578) → SwingUtilities.invokeLater( new Runnable() { public void run() { String result = JOptionPane.showInputDialog( Lizzie.frame, resourceBundle.getStrin...; Integer.parseInt(result); Lizzie.frame.refresh(); resetMinPlayoutsForNextMove(); Lizzie.config.uiConfig.put( "min-playouts-for-next-move", Lizzie.config.minPlayoutsForNextMove)
- **Auto play (Ctrl+A)** — `Menu.makeAutoPlay` (L531) → new AutoPlay(); autoPlay.setVisible(true)
- **Reset frame location** — `Menu.deletePersistFile` (L613) → Lizzie.config.deletePersist(true); Lizzie.resetAllHints()
- **Main panel settings** — `Menu.mainPanelSettings` (L885)
  - **Large sub board (Ctrl+F)** — `Menu.largeSubBoard` (L793) → Lizzie.config.toggleLargeSubBoard()
  - **Large winRate graph (Ctrl+W)** — `Menu.largeWinrateGraph` (L804) → Lizzie.config.toggleLargeWinrate()
  - **Append candidate info to comment** — `Menu.appendWinrateToComment` (L815) → Lizzie.config.toggleappendWinrateToComment()
  - **Show name in board** — `Menu.showNameInBoard` (L826) → Lizzie.config.showNameInBoard; Lizzie.config.uiConfig.put("show-name-in-board", Lizzie.config.showNameInBoard); Lizzie.board.setForceRefresh(true); Lizzie.frame.refresh()
  - **Show comment control bar** — `Menu.showCommentConrolPane` (L840) → Lizzie.config.hideBlunderControlPane; Lizzie.config.uiConfig.put( "hide-blunder-table-control-pane", Lizzie.config.hideBlunderControlPane)
  - **Always on top (Ctrl+Z)** — `Menu.alwaysOnTop` (L852) → Lizzie.frame.toggleAlwaysOntop()
  - **Show confirm dialog in creating new board** — `Menu.showNewBoardConfirmDialog` (L863) → Lizzie.config.showNewBoardHint; Lizzie.config.uiConfig.put("show-new-board-hint", Lizzie.config.showNewBoardHint)
  - **Show overwrite confirm dialog in saving file** — `Menu.showReplaceFileConfirmDialog` (L874) → Lizzie.config.showReplaceFileHint; Lizzie.config.uiConfig.put("show-replace-file-hint", Lizzie.config.showReplaceFileHint)
- **WinRate graph settings** — `Menu.winrateGraphSettings` (L983)
  - **Black perspective** — `Menu.winrateMode0` (L1249) → Lizzie.frame.repaint()
  - **Both perspective** — `Menu.winrateMode1` (L1261) → Lizzie.frame.repaint()
  - **Show winRate or scoreLead line** — `Menu.showWinRateOrScoreLeadLine` (L1365)
    - **win rate** — `Menu.showWinRateOrScoreLeadLine.winrate` (L1369) → Lizzie.config.uiConfig.put("show-win-rate-line", Lizzie.config.showWinrateLine); Lizzie.config.uiConfig.put("show-score-lead-line", Lizzie.config.showScoreLeadLine); Lizzie.frame.refresh()
    - **Score lead** — `Menu.showWinRateOrScoreLeadLine.scoreLead` (L1385) → Lizzie.config.uiConfig.put("show-win-rate-line", Lizzie.config.showWinrateLine); Lizzie.config.uiConfig.put("show-score-lead-line", Lizzie.config.showScoreLeadLine); Lizzie.frame.refresh()
    - **Both** — `Menu.showWinRateOrScoreLeadLine.both` (L1401) → Lizzie.config.uiConfig.put("show-win-rate-line", Lizzie.config.showWinrateLine); Lizzie.config.uiConfig.put("show-score-lead-line", Lizzie.config.showScoreLeadLine); Lizzie.frame.refresh()
  - **Show blunder bar** — `Menu.showBlunderBar` (L1416) → Lizzie.config.showBlunderBar; Lizzie.config.uiConfig.put("show-blunder-bar", Lizzie.config.showBlunderBar); Lizzie.frame.refresh()
  - **Show mouse over winRate graph stuff(Black perspective only)** — `Menu.showMouseOverWinrateGraph` (L1429) → Lizzie.config.showMouseOverWinrateGraph; Lizzie.config.uiConfig.put( "show-mouse-over-winrate-graph", Lizzie.config.showMouseOverWinrateGraph); Lizzie.frame.clearMouseOverWinrateGraph()
  - **Set initial max score lead** — `Menu.initialMaxScoreLead` (L1445) → SwingUtilities.invokeLater( new Runnable() { public void run() { String result = JOptionPane.showInputDialog( Lizzie.frame, resourceBundle.getStrin...; Math.abs(Double.parseDouble(result)); Lizzie.config.uiConfig.put( "initial-max-score-lead", Lizzie.config.initialMaxScoreLead); LizzieFrame.winrateGraph.resetMaxScoreLead(); Lizzie.frame.refresh()
- **Sub board settings** — `Menu.subBoardSettings` (L1494)
  - **Heatmap** — `Menu.heatMapSettings` (L1499)
    - **Heatmap** — `Menu.showHeat` (L1562) → Lizzie.config.showHeat; Lizzie.config.showHeatAfterCalc; Lizzie.frame.subBoardRenderer4.clearBranch(); Lizzie.frame.subBoardRenderer4.removeHeat(); LizzieFrame.subBoardRenderer.clearBranch()
    - **Heatmap after calculation** — `Menu.showHeatAfterCalc` (L1591) → Lizzie.config.showHeat; Lizzie.config.showHeatAfterCalc; Lizzie.frame.subBoardRenderer4.clearBranch(); Lizzie.frame.subBoardRenderer4.removeHeat(); LizzieFrame.subBoardRenderer.clearBranch()
    - **No heatmap** — `Menu.notShowHeat` (L1621) → Lizzie.config.showHeat; Lizzie.config.showHeatAfterCalc; Lizzie.frame.subBoardRenderer4.removeHeat(); LizzieFrame.subBoardRenderer.removeHeat(); Lizzie.config.uiConfig.put("show-heat", false)
  - **Variation** — `Menu.subBoardShowVar` (L1503) → Lizzie.config.showHeat; Lizzie.config.showHeatAfterCalc; Lizzie.frame.subBoardRenderer4.removeHeat(); LizzieFrame.subBoardRenderer.removeHeat(); Lizzie.config.uiConfig.put("show-heat", false)
  - **Only board and stone** — `Menu.subBoardShowRaw` (L1532) → Lizzie.config.showHeat; Lizzie.config.showHeatAfterCalc; Lizzie.frame.subBoardRenderer4.removeHeat(); Optional.empty(); LizzieFrame.subBoardRenderer.removeHeat()
- **KataGo settings** — `Menu.kataSettings` (L1649)
  - **Show score lead** — `Menu.kataScolreLead` (L1945)
    - **Just score** — `Menu.leadWithKomi` (L1949) → Lizzie.config.uiConfig.put( "show-katago-score-lead-with-komi", Lizzie.config.showKataGoScoreLeadWithKomi)
    - **Score+komi** — `Menu.leadJustScore` (L1962) → Lizzie.config.uiConfig.put( "show-katago-score-lead-with-komi", Lizzie.config.showKataGoScoreLeadWithKomi)
  - **Show kata estimate** — `Menu.kataEstimate` (L2042)
    - **Close** — `Menu.kataEstimateClose` (L2046) → Lizzie.config.uiConfig.put("show-katago-estimate", Lizzie.config.showKataGoEstimate); Lizzie.frame.clearKataEstimate(); Lizzie.leelaz.ponder(); Lizzie.frame.refresh()
    - **Hidden** — `Menu.kataEstimateCloseView` (L2063) → Lizzie.config.uiConfig.put("show-katago-estimate", Lizzie.config.showKataGoEstimate); Lizzie.config.uiConfig.put( "show-katago-estimate-onsubbord", Lizzie.config.showKataGoEstimateOnSubbord); Lizzie.config.uiConfig.put( "show-katago-estimate-onmainboard", Lizzie.config.showKataGoEstimateOnMainbord); Lizzie.frame.clearKataEstimate(); Lizzie.leelaz.ponder()
    - **On main board** — `Menu.kataEstimateOnMainBoard` (L2089) → LizzieFrame.subBoardRenderer.removeKataEstimateImage(); Lizzie.leelaz.ponder(); Lizzie.frame.refresh(); Lizzie.config.uiConfig.put("show-katago-estimate", Lizzie.config.showKataGoEstimate); Lizzie.config.uiConfig.put( "show-katago-estimate-onsubbord", Lizzie.config.showKataGoEstimateOnSubbord)
    - **On sub board** — `Menu.kataEstimateOnSubBoard` (L2114) → LizzieFrame.boardRenderer.removeKataEstimateImage(); Lizzie.frame.floatBoard.boardRenderer.removeKataEstimateImage(); Lizzie.leelaz.ponder(); Lizzie.frame.refresh(); Lizzie.config.uiConfig.put("show-katago-estimate", Lizzie.config.showKataGoEstimate)
    - **On both board** — `Menu.kataEstimateOnBothBoard` (L2141) → Lizzie.leelaz.ponder(); Lizzie.frame.refresh(); Lizzie.config.uiConfig.put("show-katago-estimate", Lizzie.config.showKataGoEstimate); Lizzie.config.uiConfig.put( "show-katago-estimate-onsubbord", Lizzie.config.showKataGoEstimateOnSubbord); Lizzie.config.uiConfig.put( "show-katago-estimate-onmainboard", Lizzie.config.showKataGoEstimateOnMainbord)
    - **Remember display status** — `Menu.kataEstimateSaveState` (L2165) → Lizzie.config.saveKataEstimateStatus; Lizzie.config.uiConfig.put( "save-kata-estimate-status", Lizzie.config.saveKataEstimateStatus); Lizzie.config.uiConfig.put("show-katago-estimate", false); Lizzie.config.uiConfig.put("show-katago-estimate-onsubbord", false); Lizzie.config.uiConfig.put("show-katago-estimate-onmainboard", false)
    - **Display occupancy by transparent(small)** — `Menu.kataEstimateByTransparentSmall` (L2191) → Lizzie.frame.toggleShowKataEstimate(); Lizzie.config.saveKataEstimateConfigs()
    - **Display occupancy by transparent** — `Menu.kataEstimateByTransparent` (L2209) → Lizzie.frame.toggleShowKataEstimate(); Lizzie.config.saveKataEstimateConfigs()
    - **Display occupancy by transparent(exclude live stones)** — `Menu.kataEstimateByTransparentNotOnLive` (L2230) → Lizzie.frame.toggleShowKataEstimate(); Lizzie.config.saveKataEstimateConfigs()
    - **Display occupancy by big square under stone** — `Menu.kataEstimateByBigSquare` (L2249) → Lizzie.frame.toggleShowKataEstimate(); Lizzie.config.saveKataEstimateConfigs()
    - **Display occupancy by square size** — `Menu.kataEstimateBySize` (L2270) → Lizzie.frame.toggleShowKataEstimate(); Lizzie.config.saveKataEstimateConfigs()
    - **Display in raw net** — `Menu.kataEstimateInPureNet` (L2289)
      - **Display occupancy by transparent(small)** — `Menu.kataEstimateByTransparentSmall` (L2293) → Lizzie.leelaz.ponder(); Lizzie.config.saveKataEstimateConfigs()
      - **Display occupancy by transparent** — `Menu.kataEstimateByTransparent` (L2310) → Lizzie.leelaz.ponder(); Lizzie.config.saveKataEstimateConfigs()
      - **Display occupancy by transparent(exclude live stones)** — `Menu.kataEstimateByTransparentNotOnLive` (L2330) → Lizzie.leelaz.ponder(); Lizzie.config.saveKataEstimateConfigs()
      - **Display occupancy by big square under stone** — `Menu.kataEstimateByBigSquare` (L2348) → Lizzie.leelaz.ponder(); Lizzie.config.saveKataEstimateConfigs()
      - **Display occupancy by square size** — `Menu.kataEstimateBySize` (L2368) → Lizzie.leelaz.ponder(); Lizzie.config.saveKataEstimateConfigs()
    - **Use per-move ownership(at least v 1.11.0)** — `Menu.useMovesOwnership` (L2388) → Lizzie.config.useMovesOwnership; Lizzie.config.uiConfig.put("use-moves-ownership", Lizzie.config.useMovesOwnership)
    - **Use short cut (.)** — `Menu.useKataEstimateShortcut` (L2400) → Lizzie.config.useShortcutKataEstimate; Lizzie.config.uiConfig.put( "shortcut-kata-estimate", Lizzie.config.useShortcutKataEstimate)
- **Default mode (Alt+1)** — `Menu.defaultView` (L1654) → Lizzie.frame.defaultMode()
- **Classic mode (Alt+2)** — `Menu.classicView` (L1666) → Lizzie.frame.classicMode()
- **Simple mode (Alt+3)** — `Menu.minView` (L1676) → Lizzie.frame.minMode()
- **Thinking mode (Alt+4)** — `Menu.extraMode3` (L1688) → Lizzie.config.toggleExtraMode(3)
- **MultiView mode (Alt+5)** — `Menu.extraMode1` (L1701) → Lizzie.config.toggleExtraMode(1)
- **DoubleEngine mode (Alt+6)** — `Menu.extraMode2` (L1714) → Lizzie.config.toggleExtraMode(2)
- **Independent board mode** — `Menu.independentBoardMode` (L1727)
  - **Independent both board (Alt+7)** — `Menu.indepBothBoard` (L1731) → Lizzie.frame.independentBoardMode(false)
  - **Independent main board** — `Menu.indepMainBoard` (L1744) → Lizzie.frame.independentBoardMode(true); Lizzie.frame.toggleIndependentSubBoard()
  - **Independent sub board** — `Menu.indepSubBoard` (L1758) → Lizzie.frame.defaultMode(); Lizzie.config.toggleShowSubBoard(); Lizzie.frame.toggleIndependentSubBoard(); Lizzie.frame.toggleIndependentMainBoard()
  - **Independent extra board** — `Menu.indepExtraBoard` (L1774) → Lizzie.frame.defaultMode(); Lizzie.frame.toggleIndependentSubBoard(); Lizzie.frame.toggleIndependentMainBoard()
- **?** — `customeMode1` (L1791) → Lizzie.frame.switchToCustomMode(1)
- **?** — `customeMode2` (L1868) → Lizzie.frame.switchToCustomMode(2)

### Game (`gameMenu`, Menu.game)

- **New game** — `Menu.newGame` (L2773)
  - **New game (Genmove mode) (N)** — `Menu.newGenmoveGame` (L2780) → Lizzie.frame.startNewGame()
  - **New game (Analyze mode) (Alt+N)** — `newAnalyzeModeGame` (L2792) → Lizzie.frame.startAnalyzeGameDialog()
  - **New engine game (Alt+E)** — `Menu.newEngineGame` (L2881) → Lizzie.frame.startEngineGameDialog()
- **Continue game against AI** — `Menu.continueGameAgainstAi` (L2776)
  - **Continue game(AI plays black)(Genmove)(Enter)** — `Menu.continueGenmoveGameAsWhite` (L2893) → Lizzie.frame.continueAiPlaying(true, false, false, false)
  - **Continue game(AI plays white)(Genmove)(Enter)** — `Menu.continueGenmoveGameAsBlack` (L2906) → Lizzie.frame.continueAiPlaying(true, false, true, false)
  - **Continue game(AI plays black)(AnalyzeMode)(Alt+Enter)** — `Menu.continueAnalyzeGameAsWhite` (L2919) → Lizzie.frame.continueAiPlaying(true, false, false, false); Lizzie.frame.continueAiPlaying(false, false, false, false)
  - **Continue game (AI plays white) (AnalyzeMode) (Alt+Enter)** — `continueAnalyzeGameAsBlack` (L2934) → Lizzie.frame.continueAiPlaying(true, false, true, false); Lizzie.frame.continueAiPlaying(false, false, true, false)
- **Final score (Ctrl+Q)** — `Menu.scoreGame` (L2950) → Lizzie.frame.toggleScoreMode()
- **AI time use settings** — `Menu.setAiTime` (L2962) → new SetAiTimes(Lizzie.frame); st.setVisible(true)
- **Stop game (Space)** — `Menu.breakGame` (L2975) → Lizzie.frame.togglePonderMannul()
- **Stop engine game (ALT+R)** — `Menu.breakEngineGame` (L2986) → Lizzie.engineManager.stopEngineGame(-1, true)
- **Pause/continue engine game (ALT+T)** — `Menu.pauseEngineGame` (L2998) → LizzieFrame.toolbar.btnEnginePkStop.doClick()
- **Modify engine game batch numbers** — `Menu.changeEngineGameNumbers` (L3010) → SwingUtilities.invokeLater( new Runnable() { public void run() { String result = JOptionPane.showInputDialog( Lizzie.frame, resourceBundle.getStrin...; Integer.parseInt(result); Utils.showMsg(resourceBundle.getString("Menu.inputIntegerHint")); LizzieFrame.toolbar.txtenginePkBatch.setText( String.valueOf(EngineManager.engineGameInfo.batchNumber))
- **Intervention engine game** — `Menu.intervention` (L3041) → new Manual(); manul.setVisible(true)
- **Make AI play a best move (,)** — `Menu.playBestMove` (L3054) → Lizzie.frame.playCurrentVariation()) Lizzie.frame.playBestMove()
- **Pass (P)** — `Menu.playPassMove` (L3085) → Lizzie.board.pass()
- **Flatten all moves(Can't revoke)** — `Menu.flattenBoard` (L3096) → Lizzie.frame.flattenBoard()
- **Continue ladder** — `Menu.game.continueLadder` (L3107) → Lizzie.board.continueLadder() == 0) JOptionPane.showMessageDialog( Lizzie.frame, String.format( resourceBundle.getString("Menu.game.continueLadderF...

### Analyze (`analyzeMenu`, Menu.analyze)

- **Pondering on/off (Space)** — `Menu.togglePonder` (L3129) → Lizzie.frame.togglePonderMannul()
- **Hawk eye (Y)** — `Menu.hawkEye` (L3141) → Lizzie.frame.toggleBadMoves()
- **Tsumego frame (Shift+E)** — `Menu.tsumeGo` (L3152) → Lizzie.frame.openTsumego()
- **Capture tsumego (Shift+T)** — `Menu.captureTsumeGo` (L3162) → Lizzie.frame.openCaptureTsumego()
- **Auto analyze (A)** — `Menu.autoAnalyze` (L3174) → new StartAnaDialog(false, Lizzie.frame); newgame.setVisible(true); newgame.isCancelled()) { LizzieFrame.toolbar.resetAutoAna()
- **Batch analyze (Ctrl+O)** — `Menu.batchAnalyze` (L3191) → Lizzie.frame.openFileWithAna(false)
- **Batch analyze (Flash)** — `Menu.batchAnalysisMode` (L3202) → Lizzie.frame.openFileWithAna(true)
- **Stop auto(batch) analyze** — `Menu.stopAutoAnalyze` (L3213) → LizzieFrame.toolbar.stopAutoAna(true, true)
- **Batch analyze progress table** — `Menu.batchAnalyzeTable` (L3224) → Lizzie.frame.openAnalysisTable()
- **Flash analyze (All game) (Ctrl+B)** — `Menu.flashAnalyzeAllGame` (L3236) → Lizzie.frame.flashAnalyzeGame(true, false)
- **Flash analyze (Part game)** — `Menu.flashAnalyzePartGame` (L3246) → Lizzie.frame.flashAnalyzePart()
- **Flash analyze (All branches)** — `Menu.flashAnalyzeAllBranches` (L3256) → Lizzie.frame.flashAnalyzeGame(false, true)
- **Flash analyze settings** — `Menu.flashAnalyzeSettings` (L3266) → Lizzie.frame.flashAnalyzeSettings()
- **Show raw net (H)** — `Menu.showHeatmap` (L3277) → Lizzie.leelaz.toggleHeatmap(false)
- **Show policy (T)** — `Menu.showPolicy` (L3287) → Lizzie.frame.togglePolicy()
- **Estimate (/ or numpad .)** — `Menu.estimateStones` (L3297) → Lizzie.frame.countstones(true)
- **Clear Lizzie cache (All moves) (Shift+A)** — `Menu.clearAllLizzieCache` (L3309) → Lizzie.board.clearBoardStat()
- **Clear Lizzie cache (This move)** — `Menu.clearThisLizzieCache` (L3320) → Lizzie.board.clearbestmoves()
- **Clear analysis(All moves)** — `Menu.clearAllLizzieBestmoves` (L3330) → Lizzie.board.clearBestMovesInfomationAfter(Lizzie.board.getHistory().getStart()); Lizzie.config.isDoubleEngineMode()) Lizzie.board.clearBestMovesInfomationAfter2(Lizzie.board.getHistory().getStart()); Lizzie.frame.refreshCurrentMove()
- **Clear analysis(This move)** — `Menu.clearThisLizzieBestmoves` (L3344) → Lizzie.board.clearBestMovesInfomation( Lizzie.board.getHistory().getCurrentHistoryNode()); Lizzie.config.isDoubleEngineMode()) Lizzie.board.clearbestmovesInfomation2( Lizzie.board.getHistory().getCurrentHistoryNode()); Lizzie.frame.refreshCurrentMove()

### Edit (`editMenu`, Menu.edit)

- **Add black** — `Menu.addBlack` (L3532) → black.setIcon(iconblack2); white.setIcon(iconwhite); blackwhite.setIcon(iconbh)
- **Add white** — `Menu.addWhite` (L3547) → black.setIcon(iconblack); white.setIcon(iconwhite2); blackwhite.setIcon(iconbh)
- **Play alternately** — `Menu.alternatelyMoves` (L3562) → black.setIcon(iconblack); white.setIcon(iconwhite); blackwhite.setIcon(iconbh2)
- **Enable double click finding move** — `Menu.allowDoubleClick` (L3577) → Lizzie.config.allowDoubleClick; Lizzie.config.uiConfig.put("allow-double-click", Lizzie.config.allowDoubleClick)
- **Enable drag stone** — `Menu.allowDrag` (L3588) → Lizzie.config.allowDrag; Lizzie.config.uiConfig.put("allow-drag", Lizzie.config.allowDrag)
- **Enable click stone review** — `Menu.allowClickReview` (L3599) → Lizzie.config.enableClickReview; Lizzie.config.uiConfig.put("enable-click-review", Lizzie.config.enableClickReview)
- **Insert black** — `Menu.insertBlack` (L3612)
- **Insert white** — `Menu.insertWhite` (L3623)
- **Clear board (Ctrl+Home)** — `Menu.clearBoard` (L3636) → Lizzie.board.clear(false); Lizzie.frame.refresh()
- **Back to main trunk (B)** — `Menu.backToMainBranch` (L3647) → Lizzie.frame.moveToMainTrunk()
- **Set as main trunk (L)** — `Menu.setAsMain` (L3657) → Lizzie.frame.setAsMain()
- **Go to first move (Home)** — `Menu.jumpToFirst` (L3669) → Lizzie.frame.firstMove()
- **Go to last move (End)** — `Menu.jumpToLast` (L3679) → Lizzie.frame.lastMove()
- **Go to left branch (←)** — `Menu.jumpToLeft` (L3689) → Input.previousBranch()
- **Go to right branch (→)** — `Menu.jumpToRight` (L3699) → Input.nextBranch()
- **Delete move (Delete)** — `Menu.delete` (L3711) → Lizzie.board.deleteMove()
- **Delete branch (Shift+Delete)** — `Menu.deleteBranch` (L3721) → Lizzie.board.deleteBranch()
- **Undo delete (also in right click menu)** — `Menu.undoDelete` (L3731) → Lizzie.board.getHistory().getGameInfo(); Lizzie.board.cleanedit(); Lizzie.board.getHistory().setGameInfo(gameInfo); Lizzie.frame.refresh()
- **Redo delete (also in right click menu)** — `Menu.redoDelete` (L3743) → Lizzie.board.getHistory().getGameInfo(); Lizzie.board.reedit(); Lizzie.board.getHistory().setGameInfo(gameInfo); Lizzie.frame.refresh()
- **Edit game info (I)** — `Menu.setInfo` (L3757) → LizzieFrame.editGameInfo()
- **Set board size (Ctrl+I)** — `Menu.setBoard` (L3767) → new SetBoardSize(); setBoardSize.setVisible(true)
- **Exchange white/black (Ctrl+Shift+Alt+→)** — `Menu.exchange` (L3780) → Lizzie.board.exchangeBlackWhite()
- **Rotate right (Ctrl+Alt+→)** — `Menu.spinRight` (L3790) → Lizzie.board.SpinAndMirror(1)
- **Rotate left (Ctrl+Alt+←)** — `Menu.spinLeft` (L3799) → Lizzie.board.SpinAndMirror(2)
- **Flip horizontally (Ctrl+Alt+↑)** — `Menu.mirrorVertical` (L3808) → Lizzie.board.SpinAndMirror(3)
- **Flip vertically (Ctrl+Alt+↓)** — `Menu.mirrorHorizon` (L3817) → Lizzie.board.SpinAndMirror(4)

### Share (`shareKifu`, Menu.share)

- **Share current game (Ctrl+E)** — `Menu.shareCurrentSgf` (L3876) → Lizzie.frame.shareSGF()
- **Share batch games** — `Menu.shareBatchSgf` (L3887) → Lizzie.frame.batchShareSGF()
- **Search(Edit) shared information** — `Menu.shareEdit` (L3898) → Lizzie.frame.openPrivateKifuSearch()
- **History(Local)** — `Menu.shareHistoryLoacl` (L3909) → new File(""); file.getCanonicalPath(); new File(courseFile + "\\" + "shareLinks.txt"); linkHistory.exists()) { Message msg = new Message(); msg.setMessage( resourceBundle.getString( "Menu.shareHistoryLoaclHintEmpty"))
- **Search public game records** — `Menu.shareSearch` (L3944) → Lizzie.frame.openPublicKifuSearch()

### Sync (`live`, Menu.sync)

- **Yike live(Shift+O)** — `Menu.yikeLive` (L3961) → Lizzie.frame.bowser( "https: resourceBundle.getString("BottomToolbar.yikeLive"), true)
- **Yike room** — `Menu.yikeRoom` (L3975) → Lizzie.frame.bowser( "https: resourceBundle.getString("BottomToolbar.yikeRoom"), true)
- **Tencent game records** — `Menu.foxKifu` (L3989) → Lizzie.frame.openFoxReq()
- **Board synchronization tool(Simplified)** — `Menu.readBoardJava` (L4000) → Lizzie.frame.openReadBoardJava()
- **Board synchronization tool(Alt+O)** — `Menu.readBoard` (L4010) → Lizzie.frame.openBoardSync()
- **Enable yike live/room enter game room** — `Menu.EnableEnterYikeGame` (L4022) → Lizzie.config.openHtmlOnLive; Lizzie.config.uiConfig.put("open-html-onlive", Lizzie.config.openHtmlOnLive)
- **Always goto last move when a new move is played** — `Menu.alwaysGoToLastMove` (L4034) → Lizzie.config.alwaysGotoLastOnLive; Lizzie.config.uiConfig.put( "always-gotolast-onlive", Lizzie.config.alwaysGotoLastOnLive)
- **Board synchronization tool settings** — `Menu.readBoardSettings` (L4047)
  - **Always keep board state synchronized** — `Menu.alwaysKeepBoardStatSync` (L4051) → Lizzie.config.alwaysSyncBoardStat; Lizzie.config.uiConfig.put("always-sync-boardstat", Lizzie.config.alwaysSyncBoardStat)
  - **Auto get focus when mouse wheel on candidates** — `Menu.readBoardGetFocus` (L4063) → Lizzie.config.readBoardGetFocus; Lizzie.config.uiConfig.put("read-board-get-focus", Lizzie.config.readBoardGetFocus)

### Help (`helpMenu`, Menu.help)

- **Check update** — `Menu.checkUpdate` (L4941) → new CheckVersion(false, "", ""); checkVersion.setVisible(true)
- **Manual** — `Menu.introduction` (L4962) → Lizzie.frame.openHelp()
- **LizzieYzyの\u4F7F\u3044\u65B9** — `Menu.introductionJpn` (L4973) → new URI("https: java.awt.Desktop.getDesktop().browse(uri); e1.printStackTrace()
- **About** — `Menu.about` (L4991) → Lizzie.frame.openConfigDialog2(2)

### QuickLinks (`quickLinks`, Menu.quickLinks)

- **QuickLinks program entry (dynamic)** — `program` (L10067) → new FastLink(); pro.startProgram(programData.get(index).commands)
- **settings** — `Menu.editProgram` (L10078) → LizzieFrame.openProgramDialog()

### Settings (`settings`, Menu.settings)

- **Engines (Alt+X)** — `Menu.engineConfig` (L5015) → LizzieFrame.openMoreEngineDialog()
- **Set engine rules(KataGo) (Shift+D)** — `Menu.engineRules` (L5025) → Lizzie.frame.setRules()
- **Set engine parameters (Alt+D)** — `Menu.engineParameters` (L5036) → Lizzie.frame.setLzSaiEngine()
- **Initialization settings** — `Menu.initSettings` (L5050) → Lizzie.openFirstUseSettings(false)
- **Config (Shif+X)** — `Menu.comprehensiveSettings` (L5061) → Lizzie.frame.openConfigDialog2(0)
- **Theme** — `Menu.theme` (L5073) → Lizzie.frame.openConfigDialog2(1)
- **Language** — `menu.language` (L5086)
  - **Default** — `menu.language.default` (L5089) → Lizzie.config.uiConfig.put("use-language", Lizzie.config.useLanguage); Utils.showMsg(Lizzie.resourceBundle.getString("Lizzie.hint.restart"))
  - **中文** — `中文` (L5101) → Lizzie.config.uiConfig.put("use-language", Lizzie.config.useLanguage); Utils.showMsg( ResourceBundle.getBundle("l10n.DisplayStrings", new Locale("zh", "CN")) .getString("Lizzie.hint.restart"))
  - **English** — `English` (L5114) → Lizzie.config.uiConfig.put("use-language", Lizzie.config.useLanguage); Utils.showMsg( ResourceBundle.getBundle("l10n.DisplayStrings", new Locale("en", "US")) .getString("Lizzie.hint.restart"))
  - **한국어** — `한국어` (L5127) → Lizzie.config.uiConfig.put("use-language", Lizzie.config.useLanguage); Utils.showMsg( ResourceBundle.getBundle("l10n.DisplayStrings", new Locale("ko")) .getString("Lizzie.hint.restart"))
  - **日本語** — `日本語` (L5141) → Lizzie.config.uiConfig.put("use-language", Lizzie.config.useLanguage); Utils.showMsg( ResourceBundle.getBundle("l10n.DisplayStrings", new Locale("ja", "JP")) .getString("Lizzie.hint.restart"))
- **Frame font size** — `menu.frameFontSize` (L5155)
  - **Small** — `menu.frameFontSizeSmall` (L5159) → Lizzie.frame.setFrameFontSize(0)
  - **Middle** — `menu.frameFontSizeMiddle` (L5170) → Lizzie.frame.setFrameFontSize(1)
  - **Big** — `menu.frameFontSizeBig` (L5181) → Lizzie.frame.setFrameFontSize(2)
  - **Other** — `menu.frameFontSizeOther` (L5192) → new SetFrameFontSize(); setFrameFontSize.setVisible(true)
- **Frame looks** — `menu.frameLooks` (L5204)
  - **System** — `menu.frameLooksSystem` (L5207) → Lizzie.config.uiConfig.put("use-java-looks", Lizzie.config.useJavaLooks); Utils.showMsg(resourceBundle.getString("Lizzie.hint.restart"))
  - **Java** — `menu.frameLooksJava` (L5220) → Lizzie.config.uiConfig.put("use-java-looks", Lizzie.config.useJavaLooks); Utils.showMsg(resourceBundle.getString("Lizzie.hint.restart"))
- **Play sound** — `Menu.playSound` (L5235) → Lizzie.config.playSound; Lizzie.config.uiConfig.put("play-sound", Lizzie.config.playSound)
- **Not play sound during sync** — `Menu.notPlaySoundInSync` (L5247) → Lizzie.config.notPlaySoundInSync; Lizzie.config.uiConfig.put("not-play-sound-insync", Lizzie.config.notPlaySoundInSync)
- **Show contribute menu** — `Menu.showContribute` (L5258) → Lizzie.config.showContribute; Lizzie.config.uiConfig.put("show-Contribute", Lizzie.config.showContribute); contributeMenu.setVisible(Lizzie.config.showContribute)

### Contribute (`contributeMenu`, Menu.contributeMenu)

- **Visualized KataGo distributed training** — `Menu.kataGoDistributedTraining` (L5338) → Lizzie.frame.startContributeEngine()
- **KataGo training settings** — `Menu.kataGoTrainingSettings` (L5349) → Lizzie.frame.openContributeSettings()
- **Katago official website** — `Menu.kataGoOfficialWebsite` (L5360) → new URI("https: java.awt.Desktop.getDesktop().browse(uri); e1.printStackTrace()

### Engine menu — current engine (`engineMenu`; initial label `Menu.noEngine`)

- **Restart current engine** — `Menu.restartCurrentEngine` (L5445) → Lizzie.engineManager.reStartEngine()
- **Shutdown engine** — `Menu.shutdownEngine` (L5455)
  - **Shutdown current engine** — `Menu.shutdownCurrentEngine` (L5458) → Lizzie.engineManager.killThisEngines(); engineMenu.setText(resourceBundle.getString("Menu.noEngine"))
  - **Shutdown other engines** — `Menu.shutdownOtherEngine` (L5469) → Lizzie.engineManager.killOtherEngines(); ex.printStackTrace(); changeEngineIcon(i, 0); changeEngineIcon(Lizzie.leelaz.currentEngineN(), 3)
  - **Shutdown all engines** — `Menu.shutdownAllEngine` (L5487) → Lizzie.engineManager.killAllEngines(); ex.printStackTrace(); changeEngineIcon(i, 0)

### Engine menu — second engine (`engineMenu2`; initial label `Menu.noEngine`)

- **Restart current engine** — `Menu.restartCurrentEngine` (L5506) → Lizzie.engineManager.reStartEngine2()
- **Shutdown current engine** — `Menu.shutdownCurrentEngine` (L5516) → Lizzie.engineManager.killThisEngines2(); engineMenu2.setText(resourceBundle.getString("Menu.noEngine"))

### Shutdown engine (`shutdownEngine`, Menu.shutdownEngine)

- **Shutdown current engine** — `Menu.shutdownCurrentEngine` (L5458) → Lizzie.engineManager.killThisEngines(); engineMenu.setText(resourceBundle.getString("Menu.noEngine"))
- **Shutdown other engines** — `Menu.shutdownOtherEngine` (L5469) → Lizzie.engineManager.killOtherEngines(); ex.printStackTrace(); changeEngineIcon(i, 0); changeEngineIcon(Lizzie.leelaz.currentEngineN(), 3)
- **Shutdown all engines** — `Menu.shutdownAllEngine` (L5487) → Lizzie.engineManager.killAllEngines(); ex.printStackTrace(); changeEngineIcon(i, 0)

### Dynamic / non-static menu parts

- **Open recent** (`Menu.openRecent`) is rebuilt by `Menu.updateRecentFileMenu()` from config
  recent files; each entry calls `Lizzie.frame.loadFile(file, true, false)` (see `Menu.java:6428`).
- **Move rank mark** submenu is built by `addRankMarkMenu(null, moveRankMenu)`: None, show last
  move, set custom last-N, show all moves, show rank on origin board, base Win/Loss vs
  ScoreLoss (win-loss toggles `useWinLossInMoveRank` / `useScoreLossInMoveRank`). The same
  builder is used for the top-toolbar popup; see `Menu.java:8681`.
- **Engine menus** `engineMenu` / `engineMenu2` are rebuilt by `updateEngineMenu()` with one
  entry per configured engine (up to 21 slots), plus engine management and shutdown submenus
  (`LizzieFrame.menu.updateEngineMenu`, `updateEngineMenuone`, `updateEngineMenuone2`).
- **QuickLinks** entries are rebuilt from `ProgramData` by `updateFastLinks()`; dynamic labels
  and `FastLink.startProgram(...)`; settings entry calls `LizzieFrame.openProgramDialog()`.
- **Top toolbar / game controller / komi panel** are built dynamically in `doubleMenu()` and
  `setKomiPanelInDoubleMenu()` — not present as menu items; see Section 1.2.
- **Share menu** (`shareKifu`) is defined here for reference but is not attached to the menu bar
  and its share handlers are currently no-ops; see 2.21.
