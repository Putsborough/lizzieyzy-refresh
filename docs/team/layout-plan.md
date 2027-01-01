# Layout architecture audit and "Studio" workbench plan

Task: `task-1` (layout architect). Status: audit complete; implementation plan only — **no source files were modified**.
Repository: `E:\code\lizzieyzy-refresh` (Java 8 + Swing, LizzieYzy 2.5.3 + Refresh theme layer).

This is the layout handoff. It answers: how the current main window is built and painted, where its geometry
comes from, which state hit-testing and other windows depend on, whether a new top-level shell can reuse the
existing logic, and what exactly to change, in what order, with what risk.

Companion documents (owned by other teammates): `docs/team/feature-inventory.md` (full feature/shortcut list),
`docs/team/data-ux-spec.md` (candidate table/graph/typography detail). Existing theme work: `docs/ui-refresh.md`.
Line references below are to the current working tree and use `File.java:line` or `File.java:a-b`.

---

## 0. Recommendation (TL;DR)

1. **Do not build a separate `JFrame` shell that replaces `LizzieFrame`.** `LizzieFrame` is simultaneously frame,
   view, controller and a de-facto global state bag. Engine/board code and ~37 other classes reach into the
   `Lizzie.frame` singleton for 150+ members (see §3.1). A standalone new shell would either require a type-wide
   rewrite of `Lizzie.frame` or a duplicate of 12k lines of interaction logic. Both are high-risk and unnecessary.
2. **Do replace the view inside `LizzieFrame`**: introduce a new *workbench shell* that owns the window's inner
   layout — a pure geometry model (`WorkbenchGeometry`), a real layout manager on `basePanel`, shared chrome
   painting, and new small components (session strip, details tabs). `LizzieFrame` keeps every public field,
   every action method, every listener and the `Lizzie.frame` singleton type; it delegates *layout* to the shell.
   This is the "new shell class reusing existing state/services" that works.
3. **One source of layout truth.** Today geometry is 1,100+ lines of arithmetic inside `paintMianPanel`, and paint
   also calls `setBounds`/`setVisible` on child components. New rule: `WorkbenchGeometry.compute(...)` returns
   immutable rects; a `LayoutManager2` applies them to child components; painting only reads the same rects.
   `setBounds` never happens inside `paintComponent`.
4. **New top-level arrangement: "Studio"** (Normal mode, landscape). Native `JMenuBar` → existing quick-action
   `topPanel` → body with **board stage (dominant, flexible)** + **one data rail** (Candidates →
   PositionSummary → WinrateChart → SubBoard → Details tabs [Variations | Comments]) → a 44 px transport bar.
   At wide windows (≥ 1400 px) a narrow left rail appears holding Session (game info + engine status + captures
   + clock) and the SubBoard, which frees the whole right rail for data. The old left "remainder column",
   right "remainder column" (tree/candidates/comment stacked on the board's right edge) and every
   `BoardPositionProportion`/`showLargeSubBoard`/`showLargeWinrate` special case disappear from the default path.
   A `classic` policy keeps the old geometry available as a fallback switch.
5. **Sequence**: P0 geometry seam with the *old* layout reproduced exactly (no visual change) → P1 Studio in
   Normal mode behind a config switch → P2 chrome, session strip, tabs, typography → P3 remaining modes and
   transport-bar grouping → P4 cleanup and removal of the legacy branch. Details in §10.
6. **Do not touch** rules, SGF, engine protocol, config field *meanings*, menu commands, shortcuts, or any
   `Board`/`Leelaz`/`EngineManager` code. The only non-UI files that need edits are dialogs that hard-code
   board geometry (`ScoreResult`, `EstimateResults`, `ContributeView`) and `Config` (one new UI key).
7. **Data panels are a separate workstream.** `docs/team/data-ux-spec.md` ("Jade Ink") defines self-contained
   `JComponent`s under `featurecat.lizzie.ui.data` (`CandidateListPanel`, `PositionSummaryBar`,
   `WinrateChartPanel`, `VariationTimeline`, `HawkEyePanel`). The workbench shell only guarantees their rects,
   mounting order and the host callbacks they need (§4.7). P1 uses the existing Swing components for parity;
   the data-v2 components mount in the same rects behind their own flag after this plan's P1/P2.

Budget estimate: new code ≈ 900–1,300 LOC (geometry ~350, layout manager ~150, chrome ~250, session strip ~150,
tabs ~150) + moving existing paint calls. P0 is ~1 day and is the main de-risking step.

---

## 1. How the main window works today

### 1.1 Ownership and component tree

- `Lizzie.java:185-192`: `frame = new LizzieFrame(); ... frame.reSetLoc(); frame.showMainPanel();
  frame.addResizeLis();`. The field is `public static LizzieFrame frame` (`Lizzie.java:39`).
- `LizzieFrame extends JFrame` (`LizzieFrame.java:88`), 12,450 lines. The constructor (501–1578) builds the
  entire UI:
  - renderers/objects: `boardRenderer`, `subBoardRenderer`, `variationTree`, `variationTreeBig`, `winrateGraph`,
    `toolbar = new BottomToolbar()`, `menu = new Menu()`, `RightClickMenu`, `RightClickMenu2` (503–512);
  - `mainPanel` is an **anonymous `JPanel`** whose only job is `paintComponent → Utils.ajustScale(g);
    paintMianPanel(g)` (549–556). It is not a layout container in the normal sense: almost everything inside it
    is painted by hand into a `BufferedImage` (3628–3630, 4987–4998);
  - `topPanel` is a `JToolBar` with `ModifiedFlowLayout` holding the icon quick-actions (509, 688–690); its
    content is (re)built by `Menu.doubleMenu(...)` (`Menu.java:7485-7492`, removes/adds to `Lizzie.frame.topPanel`);
  - `listTable` is a real `JTable` (6 columns, model at 9844–9962) inside `listScrollpane` — this is the
    candidate table ("选点列表"); column 1 (coordinate) is hidden (745), column 5 toggled by `tableTimer`
    (854–893). `listScrollpane` is a child of `basePanel`, not of `mainPanel`.
  - `varTreePane` (596–623) is a `JPanel` that just blits `cachedVarImage2`; `varTreeScrollPane` (628–651).
  - comment: `commentTextArea` / `commentTextPane` in `commentScrollPane` (1452–1459), edit overlay
    `commentEditPane` (652–659), blunder tables `blunderContentPane` (layers 6 / 1355–1358),
    `commentBlunderControlPane` (a 20 px strip with comment/blunder checkboxes; 1810–2086).
  - `tempGamePanelAll` (568–594) is a full-content overlay for the save/load-temp-games chooser
    (`showTempGamePanel()`, 10842–10890 sets its own bounds).
- `basePanel` is a `JLayeredPane` with **null layout** (1558–1563); it is the only child of the content pane
  (1562). Every docked view is added with an explicit layer (1564–1573):

  | layer | component | role |
  |---|---|---|
  | 10 | `commentBlunderControlPane` | hover strip: Comment / Blunder-table switch |
  | 9 | `tempGamePanelAll` | full overlay: temp save/load chooser |
  | 8 | `varTreeScrollPane` | variation tree (or `varTreePane` blit) |
  | 7 | `listScrollpane` | candidate table (`JTable`) |
  | 6 | `blunderContentPane` | blunder table (mutually exclusive with comment) |
  | 5 | `commentEditPane` | comment editing overlay |
  | 4 | `commentScrollPane` | comment view (html-ish text pane) |
  | 3 | `topPanel` | quick-action icon toolbar |
  | 2 | `toolbar` | `BottomToolbar` (32 buttons, move-number field, popups) |
  | 1 | `mainPanel` | custom-painted canvas: board, subboard, graph, stats, captured, status, overlays |

- `setJMenuBar(menu)` at 894; the menu bar is the native window menu (kept outside `basePanel`).
- `LizzieFrame` public fields that are really "the view model" include `grx/gry/grw/grh` (graph rect),
  `statx/staty/statw/stath` (move-statistics rect), `boardX/boardY/maxSize`, `subBoardXmouse/subBoardYmouse/
  subBoardLengthmouse`, `subMaxSize`, `toolbarHeight`, `topPanelHeight` (336–356, 317–318, 445–447).

### 1.2 Paint flow (`paintMianPanel`, 3613–4999)

```
mainPanel.paintComponent (552-555)
  Utils.ajustScale(g)                       // Config.isScaled: g.scale(1/javaScaleFactor, ...)
  paintMianPanel(g0)
    redrawWinratePaneOnly? -> drawWinratePane(grx,gry,grw,grh); return          (3614-3616)
    width = mainPanel.getWidth(); height = mainPanel.getHeight()
    if background cache invalid -> createBackground(w,h) (blurred wallpaper)    (3622-3627, 5057-5083)
    if (!showControls):
      cachedImage = new BufferedImage(width,height,ARGB)                        (3628-3630)  // EVERY paint
      g = cachedImage.createGraphics()
      if Four_Sub        -> ... (3632-3876)
      else if Double_Engine -> ... (3877-3957)
      else if Thinking   -> ... (3958-4199)
      else if Float_Board-> ... (4200-4403)
      else               -> default workbench  (4404-4983)
            ... hundreds of absolute rect computations and draw calls ...
      g.dispose(); this.cachedImage = cachedImage                              (4985-4987)
    g0.drawImage(cachedBackground); g0.drawImage(cachedImage)                  (4991-4992)
    if showWinrateGraph && cachedWinrateImage != null && !showControls
        g0.drawImage(cachedWinrateImage, grx, gry)                             (4993-4994)
    if showVariationGraph && shouldShowSimpleVariation()
        g0.drawImage(cachedVariationTreeBigImage, varBigX, varBigY)            (4995-4998)
```

Key consequences:

- A **full-size ARGB image is allocated and all custom content re-rendered on every repaint** (3628–3630).
  Only the background (so far as cached), the winrate pane (`drawWinratePane`, 6023–6061: cached when
  `lastGrw/lastGrh` unchanged and ≤200 ms old) and the "simple" variation image (background thread, 9082–9100)
  are cached separately. The candidate table/comment/tree are Swing children painted after `mainPanel`.
- **Paint mutates layout and state.** `setListScrollpane(...)` (9050–9066) sets bounds and visibility;
  `drawComment(...)` (7398–7436) sets bounds of `commentScrollPane` / `blunderContentPane` / `commentEditPane`
  and calls `setComment(true)`; `createVarTreeImage(...)` (9078–9208) starts a thread that later calls
  `varTreeScrollPane.setBounds(...)` (9187–9191) and `varTreePane.updateUI()`; paint assigns `boardX`, `grx`,
  `statx`, `subBoardXmouse`… which are read by mouse handlers. So **a repaint is also a layout + hit-test update**;
  skipping/altering any branch leaves input geometry stale.
- The winrate pane is drawn twice: as part of the main image content (`drawWinratePane` 4830/4981 caches it and
  potentially assigns `cachedWinrateImage`) and again as a blit on top (4993–4994).
- `showControls` (set on long idle, 5286–5352) suppresses the whole cached-image branch and shows the
  command-hint overlay; the normal layout is simply skipped, so nothing may depend on paint for correctness.

### 1.3 Where geometry comes from (default Normal mode)

All numbers are in **paint/logical coordinates** (the graphics object is already scaled by `Utils.ajustScale`).
`width`/`height` are `mainPanel` size. In the default branch (4404–4983):

```
maxSize  = max( min(width-left-right, height-top-bottom), max(boardWidth, boardHeight)+5 )   (4422-4423)
boardX   = (width - maxSize) / 8 * BoardPositionProportion                                   (4424)
boardY   = topInset + (height - topInset - bottomInset - maxSize)/2                         (4425)
panelMargin = maxSize * 0.02                                                                  (4427)
capx,capy = leftInset,topInset ; capw = boardX - panelMargin - leftInset                     (4430-4433)
caph     = boardY + maxSize/8 - topInset                                                     (4433)
statx,staty,statw,stath = capx, capy+caph, capw, maxSize/10                                  (4437-4440)
grx,gry,grw,grh = statx, staty+stath, statw, maxSize/3                                      (4442-4446)
vx = boardX + maxSize + panelMargin ; vy = capy ; vw = width - vx - rightInset               (4449-4451)
vh = height - vy - bottomInset                                                               (4452)
```

Then landscape-only overrides (4495–4612) for `showLargeSubBoard()` / `showLargeWinrate()` recalc
`boardX`, panel heights, `grw/grh`, subboard and comment rectangles; a comment/subboard **swap** block
(4595–4611) exchanges `cx/cy/cw/ch` with `subBoardX/Y/Length`; a later `treeh` fix-up (4642–4648) adjusts the
tree/comment split by `vh/2 - subBoardLength`. The actual draw order is: command hint (4621–4622),
move statistics (4628–4638), board (4639–4641), container/card background overlays `drawContainer` (4650–4687),
engine status text (4689–4718), captured (4734–4740), variation tree + candidate list + comment (4743–4786),
subboard (4788–4803), winrate (4804–4835). Candidate list placement changes at 4753–4760, 4812–4819 and
4833–4834: it is placed **inside the tree/comment region, or inside the graph region, depending on flags**.
Portrait (4836–4983) is a separate, second implementation of nearly everything. Four-sub (3632–3876),
Double-Engine (3877–3957), Thinking (3958–4199) and Float-Board (4200–4403) are further full copies of the
coordinate logic with their own variants. `paintMianPanel` alone is 1,386 lines.

Other geometry written during paint and read elsewhere:

- `boardRenderer.setLocation(boardX, boardY)` + `setBoardLength(maxSize, maxSize)` (4639–4641 etc.). The
  renderer's `setBoardLength → setupSizeParameters` can *re-center itself* via
  `setLocation(x + (boardWidth0-boardWidth)/2, ...)` (`BoardRenderer.java:516-549`), so the rect passed in must be
  the square stage, not the final board bounds; `convertScreenToCoordinates` (4192–4225) uses the re-centered
  `x/y`, `scaledMargin*`, `square*`.
- `subBoardRenderer.setLocation(subBoardX, subBoardY)` / `setBoardLength(...)` and the
  `subBoardXmouse/Ymouse/Lengthmouse` mirror fields (4788–4803).
- graph rect (`grx/gry/grw/grh`) is read by `onClickedWinrateOnly` (6079–6088), `processMouseMoveOnWinrateGraph`
  (6428–6464), `onMouseDragged` (6693–6698), `onClicked` (6127–6140) and the save-image routines.
- `statx/staty/statw/stath` and `maxSize/boardX/boardY` are read by `ScoreResult`, `EstimateResults`,
  `ContributeView` and the save-image code (see §1.7).

Scale model: `Config.isScaled` + `Lizzie.javaScaleFactor` are set in `AwareScaled` (Windows DPI).
`Utils.zoomOut(pos) = pos * scale`, `Utils.zoomIn(pos) = pos / scale` (`Utils.java`). Paint coords are logical;
`Input` converts mouse coords with `zoomOut` before calling into `LizzieFrame`; component bounds are set with
`zoomIn` and, for the three docked panes, plus `topPanelHeight` when `showDoubleMenu` is on (9058, 9063, 7414,
7429, 9189). `mainPanel` bounds are set with `zoomOut(width)` etc. in `reSetLoc` (9648–9658), which is the
existing asymmetry that makes "logical vs component pixels" easy to get wrong in any new code. The new layout
model must have one documented unit and convert once at the boundaries.

### 1.4 Input, hit-testing and keyboard contract

- `Input` is a `MouseInputAdapter` + `KeyListener` instance owned by the frame (`input`, `input2`; 324–325).
  Listeners are (re)attached to `mainPanel`: `addInput(false)` → key/mouse/motion/wheel listeners (2205–2220);
  `addMouseMotionListener(input)` and `toolbar.addMouseWheelListener(input)` (1555–1556). `removeInput`/`addInput`
  swap the listener set for engine games (2220–2234). **If `mainPanel` is replaced by a new canvas panel, these
  calls must keep pointing at the focusable canvas** (or the new panel must be `mainPanel`).
- Every mouse event is converted with `Utils.zoomOut(e.getX()/getY())` and dispatched to `LizzieFrame`
  methods: `onMouseMoved`, `onClicked`, `onDoubleClicked`, `onClickedForManul`, `onClickedWinrateOnly`,
  `onClickedRight`, `openRightClickMenu`, `DraggedMoved/DraggedDragged/DraggedReleased`, `select*`,
  `processCommentMousePressed`, `processPressOnSub`, `leftClickInScoreMode`, `tryToMarkup`, etc.
  (`Input.java:19-165` and following). Keyboard is a single `switch(e.getKeyCode())` in
  `Input.keyPressed` (`Input.java:269-...`) with Ctrl/Alt/Shift variants; **there are essentially no menu
  `Accelerator`s** (only 3 `setAccelerator/setMnemonic` hits in `Menu.java`, all commented). Shortcuts
  therefore depend on `mainPanel` having key focus; `onMouseMoved` re-requests focus (`LizzieFrame.java:6480-6482`)
  and `setMainPanelFocus()` does `mainPanel.requestFocus()` (3309–3311). `E` in engine game has a separate
  `gtpShortKey` listener on `mainPanel` (541–548, 2217/2232).
- Hit-test rects live in public fields, **not** in components: `subBoardXmouse/Ymouse/Lengthmouse` for subboard
  hover/click (asserted in `processSubOnMouseMoved` 6318–6348 and `processPressOnSub` 6714–6820; four-sub mode
  uses `subBoardLengthmouse/2` quadrants), `grx/gry` for graph hover/click; `boardRenderer.convertScreenToCoordinates`
  for board; `winrateGraph.mode==1` disables graph hover (6429). The candidate table, comment, variation tree
  and toolbar are real Swing components and get their own mouse events; their **bounds** are what the layout
  must set.
- Drag/drop SGF is a `TransferHandler` on `mainPanel` (901–965) and must remain on the canvas.
- Four-sub mode hover is special-cased in `onMouseMoved` (6502–6513) and `onMouseExited` (6350+).

### 1.5 Visibility / layout flags that drive the current geometry

Source: `Config.java` (UI block, 19–95, 320–380, 447–499). Names relevant to layout:

| flag | default | effect today |
|---|---|---|
| `showWinrateGraph`, `largeWinrateGraph` | true, false | graph region / `showLargeWinrate()` branch |
| `showVariationGraph` | true | `createVarTreeImage` + tree region |
| `showListPane()` | true | candidate table (`listScrollpane`) and where it is placed |
| `showComment` | true | comment region; comment/subboard swap |
| `showSubBoard`, `showLargeSubBoard()` | true, false | subboard square + large-subboard branch |
| `showCaptured` | true | captured-stone block in left column |
| `showStatus`, `userKnownX` | true, false | pondering/status text, command hint |
| `showTopToolBar`, `showDoubleMenu`, `autoWrapToolBar`, `showBasicBtn`, `showDetailedToolbarMenu` | true, true, true, true, false | `topPanel` height/visibility; top quick actions |
| `boardPositionProportion` | 4 | `boardX = (width-maxSize)/8 * value` |
| `showMouseOverWinrateGraph` | true | graph hover readout |
| `isFrameFontSmall/Middle` (derived), `frameFontSize`, `menuHeight` | 12, 20 | table header/row metrics |
| `isClassicMode`, `extraMode`, `isFourSubMode()`, `isDoubleEngineMode()`, `isThinkingMode()`, `isFloatBoardMode()`, `isMinMode()` | Normal | select a completely different paint branch |
| `hideBlunderControlPane`, `isShowingBlunderTabel` | – | comment/blunder content switch |

Modes are not just flags: `extraMode()`/`classicMode()`/`defaultMode()`/`minMode()`/`independentBoardMode()`
(2620–2875) **mutate many `show*` flags, re-create `boardRenderer`/`boardRenderer2`, resize the window**, and call
`reSetLoc()`. Any new layout must tolerate flag flips at any time and must not assume flags are user intent only.

### 1.6 Typography today (the structural part)

There is no type scale. Text sizes are computed from panel pixels inside each painter:

- `drawPonderingState` / `drawPonderingState2` / `drawCommandString`: font size =
  `max(mainPanel.getWidth(), mainPanel.getHeight()) * size` (5156–5157, 5205–5207, 5302–5304, 5360–5364);
  the pondering size itself depends on `userKnownX` (4455). Status text is drawn as a translucent black box at
  the bottom-left of `mainPanel` (ponderingY 4458–4469), partly under the subboard region, and truncated to the
  board's x position (5162–5170).
- `drawMoveStatistics`: `setPanelFont(g, (int)(min(maxBarwidth*0.63, height)*0.24))` (5658) and
  `min(width*0.63, height)*0.24` (5696) for the big winrate/score numbers; the region's height is
  `maxSize/10` or `panelH*0.33` depending on mode. Contains winrate headline, score lead (with komi/stdev),
  last-move text and byoyomi time (5396–5417, 5533–5584, 5664–5702).
- `drawCaptured` (5725–6017): stone diameter derived from `min(width/2, height)/3`, labels at
  `height*0.18` (5826–5831, 5947–5952); it is designed to be at least ~60 px tall.
- `drawWinratePane` delegates text to `WinrateGraph.draw` (`WinrateGraph.java:30`), which has its own
  font sizing (uses `Lizzie.config` / `uiFont` in places).
- `BoardRenderer` fonts (names, candidate labels, move numbers) are derived from
  `squareWidth/squareHeight/stoneRadius` and fitted per string (`BoardRenderer.java:4024-4088`, names at
  604–743). These are intentionally board-relative and should stay board-relative.
- The Swing tables/comments use `Config.frameFontSize` (default 12), `uiFont`/`winrateFont` which are assigned
  in `ConfigDialog2` (3442–3464 etc.) from the active `Theme`; `setFrameFontSize` only persists 12/16/20 and
  asks for restart (11703–11720).

So a 1051 px and a 1920 px window produce different type sizes for the same label; a real typography layer
must define roles (`caption`, `label`, `body`, `title`, `metric`, `heroMetric`) once and let painters read
them, while board-relative text remains derived from the board square.

### 1.7 Out-of-frame consumers of main-window geometry

These are real writes/reads outside `LizzieFrame`/`Input`; grep over all sources for `Lizzie.frame.*` gives
roughly 150 distinct members, the layout-relevant ones being:

- `ScoreResult.java:90-124` — positions the final-score dialog next to the board:
  `boardX = zoomIn(Lizzie.frame.boardX)`, `boardY = zoomIn(boardY + mainPanel.getY()) + Config.menuHeight +
  topPanel.getHeight()`, `boardLength = maxSize`; falls back to `independentMainBoard` in float mode.
- `EstimateResults.java:215-230` — same formula (uses `zoomIn(maxSize)`).
- `ContributeView.java:661-676` — same formula (uses raw `maxSize`).
- `Menu.java` — 89 references to `Lizzie.frame.topPanel`, mostly popup anchors
  (`popup.show(Lizzie.frame.topPanel, btn.getX(), btn.getY()+btn.getHeight())`, e.g. 7736–7741);
  `doubleMenu` removes/adds children of `topPanel` (7485–7492); these anchors keep working as long as
  `topPanel` remains a real, visible parent at the top.
- `LizzieFrame.reSetLoc()` is called from `BottomToolbar` (915), `Menu` (4125, 4145, 4158, 4216, 4230, 4258,
  4264, 6770, 8675), `Lizzie.start` (190), `extraMode/minMode/classicMode/defaultMode` (2722, 2746, 2835, 2872).
  Keeping the method name and semantics is the cheapest compatibility seam.
- save/copy image paths in `LizzieFrame`: full-window `saveImage()` (8251–8258, 8432–8434, 8572–8574) composes
  `cachedBackground + cachedImage + cachedWinrateImage@grx,gry`; board-only `saveMainBoardPicture()`
  (8288–8293) uses `boardX/boardY/maxSize`; subboard is at 8296. A geometry refactor must either keep these
  public fields mirrored or change these routines to `getBoardRect()` (recommended; small and contained).
- `GtpConsolePane`, `AnalysisFrame`, `MoveListFrame`, `AnalysisTable`, `Task` dialogs, `FloatBoard`,
  `IndependentMainBoard`, `IndependentSubBoard` all call back into `Lizzie.frame` for state/actions; none
  depend on `basePanel`/`mainPanel` internals except the above.
- `Lizzie.frame.mainPanel.getWidth()/getHeight()` is used by wallpaper/buffer sizing (5064–5065) and by some
  dialogs. Keeping a real `mainPanel` covering the body preserves these.

External library dependencies are minimal: Swing/AWT/Java2D only for this layout; FlatLaf 3.8.1 is used by the
Refresh theme (`RefreshTheme.install`, FlatLaf UI delegates) and requires no new dependency. `org.json` is used
for persisted UI config. No layout library, no JavaFX, no WebView is involved. The asset/theme layer
(`theme/Refresh`, `RefreshTheme`) provides colors/arcs; the `Refresh*UI` delegates apply to real Swing
components only, not to the custom-painted blocks.

### 1.8 Lifecycle, resize, threads

- `addResizeLis()` (2099–2108) sets `refreshWinratePane = true` and calls `reSetLoc()` on `componentResized`;
  registered from `Lizzie.start` (`Lizzie.java:192`).
- `reSetLoc()` (9622–9679) schedules on the EDT (`SwingUtilities.invokeLater(new Thread(){...})`), reads
  `getWidth()/insets`, sets `topPanel` bounds + `topPanelHeight` (9609–9647), then `mainPanel` (9648–9658),
  `toolbar` (9659–9667), `toolbar.reSetButtonLocation()` (9669), temp panel (9670) and remembers non-maximized
  bounds. It **does not** position the docked children — those are positioned by paint helpers.
- `refresh()` (5020–5030) and `refresh(int)` (5032–5047) repaint, refresh independent windows and call
  `appendComment()`; `refreshContainer()` sets `redrawBackgroundAnyway` (5015–5018). Board/Leelaz/EngineManager
  call `Lizzie.frame.refresh()` constantly (18 refs in `Board.java`, 8 in `Leelaz.java`, 3 in `EngineManager`).
  So `refresh()` is the hot path and must stay cheap enough; today it re-allocates a full ARGB image per paint.
- Background threads: `createVarTreeImage` (9082–9200) draws the tree into an image and then mutates Swing
  (`setBounds`, `updateUI`, scrollbars) off-EDT; `renderVarTree` (9287–9373) similar; the 1 s `showPlayouts`
  timer updates the title, `updateMoveList` and auto-save (1494–1543); `tableTimer` (854–893) touches table
  columns every 100 ms. A new layout must move all `setBounds` to the EDT (layout manager) and never compute
  geometry from these threads.
- `paintMianPanel` reads `cachedImage`, `cachedBackground`, `cachedWinrateImage`, `cachedVariationTreeBigImage`,
  `cachedVariationTreeBigImageX/Y`; `cachedImage` is only written at 4987. The `showControls` branch skips both
  the render and the assignment, relying on the previous cached image; that is another stateful hazard to keep
  in mind when splitting paint into per-region caches.

---

## 2. Why this needs structural change (not a theme)

1. **Layout runs inside paint and mutates state.** Bounds, visibility and hit-test fields are written while
   painting: `setListScrollpane` (9050), `drawComment` (7398), `createVarTreeImage` (9187), assignments to
   `grx…/statx…/subBoardXmouse…` (3721–3730, 4788–4797 etc.). A repaint is required to make the UI clickable
   correctly; background-thread bounds writes add races. Theme work cannot fix this.
2. **Two coordinate systems are mixed with three conversion conventions** (paint logical, `zoomIn` component
   pixels, `zoomOut` mouse coordinates, plus `+topPanelHeight` applied only in some places). Every new panel
   would duplicate the same traps.
3. **The default layout is a pixel-remainder design.** The left column is whatever is left of the board before
   `(width-maxSize)/8*proportion`; the right column is the rest. Captured, stats, graph and subboard are stacked
   in the left remainder; tree, candidate table and comment compete for the right remainder with
   `vh/2`, `vh/4`, `vh*3/4` splits; the candidate table is placed inside the tree/comment region *or* inside the
   graph region depending on `showLargeSubBoard`/`showLargeWinrate` (4753–4760, 4812–4819).
4. **132 lines of paint are spent on the board itself; ~1,000 on arranging data around it.** The graph is
   `maxSize/3` tall on the left in default mode; the candidate table is `(remainingRightHeight/2)`; at 1065×700
   it is ~213×153 px. Information hierarchy is accidental, not designed.
5. **Five complete layout implementations** (Normal, Four_Sub, Double_Engine, Thinking, Float) plus portrait and
   "large subboard/large winrate" branches to keep in sync; any change to one is not mirrored in the others.
6. **Typography is size-derived per block** (§1.6): the same label can be 4 px or 40 px; no role hierarchy.
7. **The visual chrome is fake.** Translucent black boxes are painted inside the canvas (`drawContainer` blurs
   the wallpaper: 5085–5098, called 3686–4686; status boxes 5188–5195) and are not real containers, so they
   cannot be themed, focused, scrolled or laid out by FlatLaf. The "cards" are just blurred rectangles.
8. **Out-of-frame dialogs replicate geometry formulas** (§1.7), so any layout change silently misplaces them
   unless geometry gets a public, single API.

A full replacement of the toolbar/menu is *not* required to fix these; see §3.

---

## 3. Options considered

### 3.1 A. Separate new shell (`StudioFrame extends JFrame`) that replaces `Lizzie.frame`

What would be required, from the actual references:

- `Lizzie.frame` is statically typed `LizzieFrame` (`Lizzie.java:39`). ~37 files reference it; a count of
  `Lizzie.frame.<member>` occurrences across non-`LizzieFrame` sources gives: `refresh` 177, `topPanel` 92,
  `isPlayingAgainstLeelaz` 82, `independentMainBoard` 80, `floatBoard` 63, `isAnaPlayingAgainstLeelaz` 61,
  `isShowingHeatmap` 54, `analysisFrame` 41, `playerIsBlack` 36, `independentSubBoard` 36, `toolbar` 35,
  `analysisTable` 30, `refreshContainer` 28, `BatchAnaNum` 27, `contributeEngine` 26, `toggleBestMoves` 26,
  `Batchfiles` 25, `moveListFrame` 25, `blackorwhite` 24, `BoardPositionProportion` 23, … (60+ members above
  10 uses, 150+ distinct names).
- Core model code calls into the frame: `Board.java` has 123 `Lizzie.frame.*` references, `Leelaz.java` 100
  (including `Lizzie.frame.refresh()` from engine/board updates, play modes, estimate, etc.).
- Secondary windows (`AnalysisFrame`, `MoveListFrame`, `AnalysisTable`, `IndependentMainBoard/SubBoard`,
  `FloatBoard`, `GameInfoDialog`, `ContributeView`, `Controller`, config/online dialogs) hold `Lizzie.frame`
  fields and call actions on it; they would all need a new host interface or rewrite.
- All hit-testing/action logic (≈5,000 lines in `LizzieFrame`, plus `Input`, menu/toolbar action listeners)
  would have to be re-attached to the new shell's components; `Input` is instantiated as `new Input()` and bound
  to `mainPanel`; RightClick menus are `JPopupMenu`s shown on `mainPanel`.

Verdict: **not viable as the first move**. It is a multi-week rewrite that risks the very logic the project
must preserve ("do not change behaviour"). A thin "new shell" that only wraps the old frame would be the same
as option B but with more layers.

### 3.2 B. Replace the view tree inside `LizzieFrame`; introduce a workbench shell (recommended)

`LizzieFrame` stays exactly what the rest of the code expects (`Lizzie.frame`, all fields/methods/listeners).
What changes is how the 12k-line frame *organises its own child views*:

- a new workbench package owns **geometry** (pure rect solver), **layout application** (`LayoutManager2` on
  `basePanel`), **chrome** (card/heading painting) and small new view components;
- `paintMianPanel` is reduced to delegating to region painters that consume the same rects;
- `basePanel`'s children get their bounds from the layout manager and visibility from a `LayoutModel` derived
  from Config + transient states; paint sets no bounds, no visibility and no hit fields.

This gives a genuinely new top-level layout ("Studio", §5) with the old layout still available as a policy,
without changing a single game/engine/SGF/menu/shortcut behaviour. All access points that third-party classes
use (`refresh`, `reSetLoc`, `topPanel`, `boardX`, `grx`, …) continue to exist; geometry is additionally exposed
through one new API for dialogs/save-image.

### 3.3 C. Incremental re-layout only (replace formulas with nested BorderLayout/GridBag and keep the same panels)

Would fix a few arithmetic bugs but leave: paint-driven bounds (a `LayoutManager` would fight `setBounds` calls
from paint), the candidate table/tree/comment/graph placement branches, and the visual hierarchy. It also has an
awkward intermediate state where some panels are managed and some are absolutely positioned. Not recommended as
the main approach; the *policy* concept from B can be implemented incrementally, which is P0→P1.

### 3.4 Decision

| criterion | A separate shell | B view-shell extraction | C layout-only |
|---|---|---|---|
| preserves logic/state without rewrite | no | yes | yes |
| removes paint-driven layout | yes | yes | no |
| enables a new top-level layout | yes | yes | partly |
| touches core/engine code | yes (many files) | no | no |
| risk / effort | very high / weeks | medium / ~1 week | low / days but limited |

**Choose B.** "New shell class" = new `featurecat.lizzie.ui.workbench` classes hosted by `LizzieFrame`, not a new
`JFrame` subclass. If a different window class is ever required, first make `Lizzie.frame` an interface (later
phase), not now.

---

## 4. Target architecture (new workbench shell)

### 4.1 New classes and ownership

Package `featurecat.lizzie.ui.workbench` (pure-Swing, no engine/rules imports):

| class | responsibility | notes |
|---|---|---|
| `WorkbenchGeometry` | **Pure layout solver.** `compute(Input) → Rects`. No Swing, no static game access. `Input` = logical content size, top-bar height, toggles, policy, defaults. `Rects` = immutable rect fields. Also `role → Rect` mapping and invariants (`validate()`). | Unit-testable headless. Source of truth for the whole window. |
| `WorkbenchLayoutManager implements LayoutManager2` | Applies `Rects` to the components hosted in `basePanel` (via client-property role). Recomputes when `basePanel` size changes; converts logical→component px once (`Utils.zoomIn`). | Installed with `basePanel.setLayout(...)`; replaces the null layout. `preferredLayoutSize` returns frame-friendly defaults. |
| `WorkbenchLayoutState` (or methods on LizzieFrame) | Builds `Input` from `Config`, `extraMode`, transient overlay state (`showTempGamePanel`, `showControls`, comment edit) and a `LayoutId`. | The only place that knows about flags. |
| `WorkbenchChrome` (static helpers) | Card background, radius, hairline, section heading, metric text, disclosure/tab painting, focus rings. All colors from `RefreshTheme` tokens. | Replaces fake `drawContainer` blur for cards in Studio; classic policy may keep `drawContainer`. |
| `WorkbenchSessionBar` (new `JPanel`) | One compact context card: game file/players/result/komi + engine status chip (name, pondering/off, playouts/speed). Optional P2; in P1 a plain painted rect. Data from same sources as `updateTitle()` / status text (`playerTitle`, `resultTitle`, `fileNameTitle`, `Lizzie.leelaz.oriEnginename`, `isPondering()`, `visitsString`, `EngineManager.isEmpty`). | Must repaint on the existing 1 s title timer (`updateTitle` 1494–1543) and on refresh; no new state. |
| `WorkbenchTabs` (`JPanel`) | Tab switcher hosting the two existing scroll panes (`varTreeScrollPane`, comment/blunder content) under one "Details" card. | Only needed in P2; keeps both existing components (and their listeners) untouched. |
| `LizzieFrame` | Host/controller: owns renderers, existing draw methods, actions. New methods: `relayoutWorkbench()`, `getWorkbenchRects()`, `getBoardScreenBounds()`, `applyRectsToLegacyFields()`. | Keeps all existing public API; `reSetLoc()` becomes a thin wrapper around `relayoutWorkbench()`. |

Not a new class, but required helper: `Rect` (use `java.awt.Rectangle`; it is immutable enough by convention) and
a `Role` enum (`BOARD` is not a component; `CANDIDATES`, `VARIATION`, `COMMENT`, `COMMENT_EDIT`, `BLUNDER`,
`DETAIL_TABS`, `SESSION`, `SUB_BOARD` is painted, …).

### 4.2 The layout contract

```
// Pseudo-signature (Java 8)
public final class WorkbenchGeometry {
  public enum LayoutId { CLASSIC, STUDIO, FOUR_SUB, DOUBLE_ENGINE, THINKING, MINIMAL }
  public static final class Input {
    int width, height;            // logical content size (main body, after menu/top bars)
    int topBarHeight;             // 0 or topPanelHeight
    LayoutId layout;
    boolean showCandidates, showWinrate, showVariation, showComment, showSubBoard, showCaptured, showStatus;
    boolean compact;              // height < 640 or width < 1200
  }
  public static final class Rects {
    Rect boardStage, board, subBoard, winrate, positionCard, candidates, details, session;
    Rect variation, comment, commentChrome, tempGame;   // component regions
    Rect captured, moveStatistics;                       // sub-rects used by painters
    Rect fourSub1..4, board2;                            // mode policies
  }
  public static Rects compute(Input in);
  public static LayoutId resolve(Config config, ExtraMode mode);  // one place for mode→policy
}
```

Rules the implementation must hold (encoded as assertions in `tests/WorkbenchGeometryTest.java`):

1. All rects lie inside the content rect; no two sibling regions overlap (except deliberate overlays:
   `commentChrome` sits on the Details header row; `tempGame` covers the body).
2. `board` is a square of side `min(stageW, stageH)` clamped to `≥ max(Board.boardWidth, board.boardHeight)+5`
   (same lower bound as 4423), centred in `boardStage`. If the viewport is too small for the minimum, the board
   overflows symmetrically and the stage clips (same as today's `maxSize = max(...)`).
3. The board keeps at least ~88 % of the content height in STUDIO at 1600×1000 and is never smaller than the
   current default board minus ~6 % at 1065×700 (see §5.4).
4. Hidden sections (flag off) are removed and their space is redistributed by the same weights; no region has
   zero/negative size unless its feature is hidden (then the rect is empty and not used).
5. Same `Input` → identical `Rects` (pure). `CLASSIC` must reproduce the pre-refactor coordinates for the
   supported sizes (golden values captured before changing paint).
6. Component bounds = logical rect converted through one `toComponent(Rect)` (`Utils.zoomIn`); this conversion
   lives only in one place for docked views and works with `Config.isScaled` both false/true.

Application order (EDT only, in `relayoutWorkbench()`):

1. read window size/insets (`basePanel` size, `topPanelHeight`) → `Input` → `Rects` (cache by Input);
2. `applyRectsToLegacyFields(rects)` — set `boardX/Y/maxSize`, `grx…`, `statx…`, `subBoardXmouse…`,
   `subBoardLengthmouse`, `subMaxSize`, `toolbarHeight`, `topPanelHeight`;
3. configure renderer geometry **outside paint**: `boardRenderer.setLocation(rects.board…); setBoardLength(...)`;
   same for `subBoardRenderer`, `boardRenderer2`, four-sub renderers;
4. `basePanel.revalidate()` (the layout manager sets component bounds), `basePanel.repaint()`.
5. `reSetLoc()` = (1)–(4) + existing topPanel height logic + `toolbar.reSetButtonLocation()` + temp overlay.
   Keep `SwingUtilities.invokeLater` (EDT) but drop the nested `new Thread` idiom.

Paint: `paintMianPanel` becomes (`redrawWinratePaneOnly` fast path unchanged):

```
width/height = mainPanel size
if background invalid -> createBackground
if (!showControls) {
  cachedImage = new BufferedImage(...); g = ...
  WorkbenchGeometry.Rects r = getWorkbenchRects();
  drawStudioBackdrop(g, r);                 // card surfaces, hairline, headings
  paintBoardStage(g, r);                    // boardRenderer.draw at r.board; command hint
  paintPositionCard(g, r);                  // captured strip + move stats headline + winrate pane
  paintSubBoard(g, r);                      // subBoardRenderer.draw at r.subBoard
  paintSessionBar(g, r);                    // if not a component
  // Details tab content and candidates table are real children; the canvas only paints their card shell
  ...
}
```

`drawWinratePane` keeps its internal caching, but its rect now comes from `r.winrate` / `r.positionCard`
rather than fields mutated by paint.

### 4.3 Seams — what the new layout can call unchanged

The new layout/paint layers only need these existing entry points (all already public or trivially widened in
`LizzieFrame`):

| need | existing seam | note |
|---|---|---|
| draw board | `boardRenderer.setLocation/setBoardLength/draw(Graphics2D)` (`BoardRenderer.java:4153,4167,162`) | draws candidates, candidate numbers, heat maps, policy, names, estimates, markup; reads game state via statics. No change. |
| draw subboard | `subBoardRenderer.*` (`SubBoardRenderer`) at `rects.subBoard`; four-sub via `subBoardRenderer2..4` | update `subBoardXmouse/Ymouse/Lengthmouse` in layout pass. |
| draw graph | `drawWinratePane(x,y,w,h)` (6023) → `winrateGraph.draw(g, gBlunder, gBackground, 0,0,w,h)` (`WinrateGraph.java:30`) | `winrateGraph.mode`, `setMouseOverNode`, `moveNumber` unchanged. |
| draw stats / captured | `drawMoveStatistics(g,x,y,w,h)` (5383), `drawCaptured(g,x,y,w,h,isSmallCap)` (5725) | refactor texts only for typography in P2; region now from Rects. |
| candidates | existing `listScrollpane`/`listTable` + model (`getTableModel` 9844–9962) + `ColorTableCellRenderer` (10079–10205) + `handleTableClick/RightClick` (9797, 9829) + `tableTimer` (854–893) | component is re-parented/pinned by layout manager; do not rebuild its model/listeners. |
| variation tree | `createVarTreeImage/renderVarTree` (9078, 9287), `varTreePane`, `varTreeScrollPane`, `variationTree.onClicked` | keep component; geometry from `rects.variation`; move bounds writes out of the worker thread. |
| comment | `commentScrollPane`, `commentEditPane`, `blunderContentPane`, `commentBlunderControlPane`; `setComment`, `setCommentEditable`, `setCommentPaneContent` (2088), `setBlunderControlPane` (1810) | set positions from rects; replace the 8-branch relative positioning in `setBlunderControlPane` with "anchor at top of comment rect". |
| engine/status text | `drawPonderingState*` (5100–5357), `getLoadingText`, `visitsString`, `isContributing`, `EngineManager.isEmpty` | in Studio, render into `Session` card or keep as overlay; data sources unchanged. |
| SGF load/drop, clicks, shortcuts | `Input`, `TransferHandler` on `mainPanel`, all `onClicked*`/`onMouse*` methods | keep listener wiring identical; only the rects they read change. |
| board geometry for other windows | new `getBoardScreenBounds()` using rects + frame location + content offsets | replaces the three duplicated formulas. |
| modes | `extraMode`, `classicMode`, `defaultMode`, `minMode`, `independentBoardMode` (2620–2875) | unchanged; they call `reSetLoc()` → layout re-resolves policy from Config. |

Nothing in `Board`, `BoardHistory*`, `Leelaz`, `EngineManager`, `SGFParser`, `MoveData`, `KataEstimate`, etc.
needs to change. That is the key finding: layout can be replaced entirely at the `LizzieFrame` view boundary.

### 4.4 Reuse vs new views

| surface | reuse? | plan |
|---|---|---|
| board, candidates overlay, names, markup | yes | `BoardRenderer` as is, drawn at `rects.board`. Keep board-relative fonts. |
| subboard | yes | `SubBoardRenderer` at `rects.subBoard`; its own padding/labels preserved. |
| winrate graph | yes | `WinrateGraph` + `drawWinratePane` caching; headline strip is new text layout (can read the same data as `drawMoveStatistics`). |
| candidate table | yes → data-v2 | P1: same JTable/model/renderers inside the new `candidates` card. Later: mount `CandidateListPanel` (`ui.data`) in the same rect behind `ui-data-v2`; the old table stays as fallback. |
| position summary + chart | yes → data-v2 | P1: `drawMoveStatistics` headline + `drawWinratePane`. Later: `PositionSummaryBar` and `WinrateChartPanel` at `positionSummary` / `chart` rects. |
| variation tree | yes → data-v2 | P1: same components in Details. Later: `VariationTimeline` in `varTreeScrollPane` (pane right-click/wheel stays with the host). |
| comment / blunder / edit | yes | same components; hosted in Details tabs; edit overlay above the same rect. |
| captured / stats | partially | first P0 keep `drawCaptured`/`drawMoveStatistics` at new rects; P2 split out a headline painter and restyle. |
| session bar | new | P2 `WorkbenchSessionBar` (data from `updateTitle` sources). |
| quick actions (`topPanel`) | yes | untouched; positioned by layout. Popup anchors keep working. |
| transport (`BottomToolbar`) | yes in P0–P2 | occupies `rects.transport` (full width, 44 px); grouping P3. |
| overlays (`showControls`, tempGame, comment edit, right-click menus) | yes | overlays are above the layout; `tempGame`/`showControls` are exclusive modes (§4.5). |
| modes Four_Sub / Double_Engine / Thinking / Float / Min | yes (unchanged) | P0–P1: keep their current branches/policy; P3 maps what is worth mapping into Studio; `Float_Board`/independent windows keep their own renderers. |
| HawkEye / detached AnalysisFrame | owned by data-ux | Not part of the main workbench. `HawkEyePanel` / `AnalysisCandidatesPanel` mount in `MoveListFrame` / `AnalysisFrame`; main-window entry points (`badMoves`, `analyzeList`, menu) unchanged. Paper palette there, Jade Ink in the main rail. |

### 4.5 Overlays and transient states

- `showTempGamePanel()` (10842) hides comment/var tree, sets config flags temporarily, sets its own bounds and
  later `hideTempGamePanel` restores. In the new model: a transient `overlay = TEMP_GAMES` flag in the layout
  state; the layout manager pins `tempGamePanelAll` to the body rect; the save/load restore logic stays.
- `showControls` (5286–5352): full-canvas hint mode; do not touch layout; just skip panel painting and draw the
  hint as today (and do not rely on paint to update hit fields any more).
- `commentEditPane` visible in edit mode; positioned to the comment region (layout manager, not `drawComment`).
- `isShowingBlunderTabel` switches comment vs blunder content within the same region; keep
  `setCommentPaneContent()` but let the tabs controller call it.
- `commentBlunderControlPane`: hover-only 20 px strip. In Studio it becomes a small control in the Details tab
  bar (top-right), always visible when the comment tab is active; this removes the fragile
  over/under/inside placement logic (2026–2085). If keeping it hover-only is required, anchor to
  `rects.comment.x, rects.comment.y` in the layout pass.
- right-click menus (`RightClickMenu`, `RightClickMenu2`) show on `mainPanel` at logical coordinates
  (`showmenu` 2450–2458) — unchanged.

### 4.6 Modes and the fallback switch

`LayoutId` resolution (single function):

| Config state | P0/P1 behaviour | P2+ |
|---|---|---|
| Normal, landscape | `CLASSIC` (P0 parity) → `STUDIO` (P1 behind flag) | `STUDIO` default |
| Normal, portrait / very narrow | `CLASSIC` (or `STUDIO_PORTRAIT` later) | unchanged |
| `isClassicMode()` | `CLASSIC` | `CLASSIC` (still supported) |
| Four_Sub / Double_Engine / Thinking / Min | existing branches, untouched | optionally map at P3; until then `CLASSIC`-style legacy paint |
| Float_Board / independent main & sub windows | their own classes; main window keeps its existing paint | untouched |

Config addition: `uiConfig` key `"workbench-layout"` = `"classic" | "studio"` (default `"classic"` in P1,
`"studio"` after P2 acceptance). Keep `classic` working at least one release; users who persisted
`boardPositionProportion`, `showLargeSubBoard`, `showLargeWinrate` get exactly old behaviour under `classic`.
In `studio`, those three keys are ignored by geometry (document in README); all `show*` honesty flags are honored.

### 4.7 Host contract for the data panels (aligned with `docs/team/data-ux-spec.md` §13.2)

The workbench shell does not own data rendering; it must keep these seams open for the `ui.data` components:

- **Rect mounting.** Each data component is a real `JComponent` placed by `WorkbenchLayoutManager` at a named
  rect: `candidates` → `CandidateListPanel` (wrapped in the existing `listScrollpane`), `positionSummary` →
  `PositionSummaryBar`, `chart` → `WinrateChartPanel`, `details` → `VariationTimeline` inside
  `varTreeScrollPane`. Data components paint themselves; the shell paints only the card background, headings and
  focus rings behind/around them. Main-rail embedded panels use the **dark Jade Ink** token set; detached
  `AnalysisFrame`/`MoveListFrame` use **Paper** on the light FlatLaf chrome (data-ux §D6). The shell's card
  colour for the rail must therefore be the dark palette (`DataPalette.DARK`), not the light `RefreshTheme`
  surface; in `classic` policy the old light/translucent treatment remains.
- **Candidate selection is host state, not component state.** Selection remains derived from
  `Lizzie.frame.suggestionclick`, `clickOrder`, `selectedorder`, `currentRow` (set by `handleTableClick`,
  `handleTableRightClick`, `onMouseMoved`, `setMouseOverCoords`, `onClicked` etc.). The data-ux bridge
  (`CandidatePanelBridge`) needs the click logic as **coordinate-based** helpers: refactor
  `handleTableClick(int row,int col)` / `handleTableRightClick` (9797–9842) into
  `selectCandidateByCoordinate(int[] coords, ...)` / `rightClickCandidateByCoordinate(...)` with the old
  methods delegating (no behaviour change). Candidate preview on board hover must still update the same fields.
- **Chart callbacks.** Click/drag/hover go through `goToMoveNumberBeyondBranch(moveNumber)` (6079–6088 and
  6174–6178) and respect `winrateGraph.mode` (mode 1 = no hover readout, 6429),
  `Lizzie.config.showMouseOverWinrateGraph`, and `canGoAfterload`. `WinrateGraph.moveNumber(x,y)` stays the
  hit-test helper for any legacy path; the new panel uses its own geometry.
- **Tree callbacks.** Node click → `Lizzie.board.moveToAnyPosition(node)` (or the existing branch equivalents),
  right-click → `undoForRightClick()` (9765), wheel → `Input.undo()/redo()` (676–686). The host keeps the
  pane-level listeners; the `VariationTimeline` handles only node hit-testing/hover internally. Simple mode
  (`shouldShowSimpleVariation()`, 9073–9076) and `showScrollVariation`/`ignoreOutOfWidth`/`maxTreeWidth` still
  switch mounting mode.
- **Play mode / engine-off / provisional states** come from the data-ux state matrix; the host simply hides or
  shows the components per §5.3 flags and `isInPlayMode()` (6700–6704). In play mode the byoyomi clock is game
  HUD, not data (data-ux §6): keep the old `drawMoveStatistics` clock path or move it into the Session/board
  footer, but do not feed it into `PositionSummaryBar`.
- **Flags.** The data-v2 mount is gated independently (`uiConfig` `"ui-data-v2"`, default off until QA) so
  layout work (P0–P2) can land before the data components are finished. `classic` policy + old table/tree/graph
  remain for fallback.

---

## 5. "Studio" layout specification (new default for Normal landscape)

### 5.1 Wireframe (wide, 1600×1000 logical)

```
┌──────────────────────────────────────────────────────────────────────────────────────────────────┐
│ JMenuBar  (existing Menu: File View Game Analyze Edit Sync Help QuickLinks Settings …)             │ ~26
├──────────────────────────────────────────────────────────────────────────────────────────────────┤
│ quick actions (existing topPanel, Menu.doubleMenu; icons + popups; wraps if narrow)                │ ~30
├──────────────┬──────────────────────────────────────────────┬────────────────────────────────────┤
│ SESSION      │                                              │ ┌─ Candidates ─────────────────────┐ │
│ demo.sgf     │                                              │ │ CandidateListPanel (data-v2) or   │ │
│ 黑 vs 白 ·W+R│              BOARD STAGE                     │ │ listTable in listScrollpane (P1)   │ │
│ 贴目 7.5     │        square board, centred in the          │ └────────────────────────────────────┘ │
│ ●3 ○1 0:00   │        stage; fills the stage height         │ ┌─ PositionSummaryBar ───────────────┐ │
│ KataGo ● 12k │        (no side columns painted)             │ │  ● 99.1%    ○ 0.9%   ← 领先 +13.9  │ │
├──────────────┤                                              │ └────────────────────────────────────┘ │
│ ┌ Sub-board ┐│                                              │ ┌─ WinrateChart ─────────────────────┐ │
│ │  square   ││                                              │ └────────────────────────────────────┘ │
│ └───────────┘│                                              │ ┌─ Details  [ 分支 | 评注 ] ──────────┐ │
│              │                                              │ │ VariationTimeline / comment tree   │ │
│              │                                              │ └────────────────────────────────────┘ │
├──────────────┴──────────────────────────────────────────────┴────────────────────────────────────┤
│ Transport: existing BottomToolbar (all 32 buttons + move field; overflow arrows)               44 │
└──────────────────────────────────────────────────────────────────────────────────────────────────┘
```

There is **no full-width header row**: player names already render on the board (`BoardRenderer.drawName`,
default `showNameInBoard=true`) and the window title already carries the title string built by `updateTitle()`
(7161–7265). The left rail exists only at wide sizes; the right rail always carries the data column.
`Session` (file/players/result/engine/captures/clock) and `Sub-board` move to the left rail at WIDE; in
STANDARD/COMPACT the Sub-board joins the right rail, captures+clock become a 26–28 px strip on the Position
card, and engine status stays a small overlay at the bottom of the board column (as today, but inside the
stage). The right rail is **≥ 300 px** by construction (data-ux requirement: 300–420 regular, 260 min compact),
so the data components never see today's ~170–213 px column.

### 5.2 Region rules (logical px)

Inputs: `W,H` = body size = content area minus menu, minus quick-action row, minus transport bar.
Policy is a pure function of size (thresholds are single constants in `WorkbenchGeometry`):

| policy | when | columns |
|---|---|---|
| `STUDIO_WIDE` | landscape, `W ≥ 1400` | left rail `LW` + board column + right rail `RW` |
| `STUDIO_STANDARD` | landscape, `1180 ≤ W < 1400`, `H_body ≥ 640` | board column + right rail |
| `STUDIO_COMPACT` | landscape, `W < 1180` or `H_body < 640`, and `H_body ≥ 520` | board column + right rail (narrow) |
| `CLASSIC` | portrait / `H_body < 520` / classic mode / remaining modes | old geometry (P0–P2) |

Constants: outer padding `P = 12` (`8` in STANDARD/COMPACT); gap `G = 10` (`8` in STANDARD/COMPACT);
right rail `RW = clamp(300, round(0.275*W), 420)` in WIDE (1600→420, 1440→396),
`clamp(300, round(0.275*W), 380)` in STANDARD (1280→352, 1180→325),
`clamp(260, round(0.29*W), 320)` in COMPACT (1065→309) — **always ≥ 260, ≥ 300 outside COMPACT**.
Left rail only in WIDE: `LW = clamp(208, round(0.155*W), 240)` (1600→240, 1440→223).
Board column `BW = W - 2P - (LW+G if WIDE) - G - RW`. Transport bar height `TH = 44`
(`toolbarHeight = 44` in Studio; `TH` keeps the old value in classic).

- `transport`: full-width band `(0, contentH-TH, contentW, TH)`. Keep full width so
  `BottomToolbar.reSetButtonLocation()` (which reads `Lizzie.frame.getWidth()`, 4555) and its overflow arrows
  keep working. Only its 26 px buttons need a vertical offset `(getHeight()-26)/2` inside
  `reSetButtonLocation`/`setLocationLeft/Right` (tiny, isolated change).
- `mainPanel`: covers the body above the transport (`0, topBars, contentW, H_body`) and paints the board stage
  plus the rail backdrop/cards. Docked data components are children of `basePanel` placed above it by the
  layout manager (same as today's z-order), or `JPanel`s inside the rail — either way their rects come from
  `Rects` (§4.2). Command hint / `showControls` are anchored to the stage.
- **Board column** `(xCol, P, BW, H-2P)` (`xCol = P + (LW+G if WIDE)`):
  `boardStage = board column`; `board` = square `S = min(BW, H-2P)`, centred
  (`x = xCol+(BW-S)/2`, `y = P+(H-2P-S)/2`), clamped to the minimum board size (§4.2 rule 2).
- **Left rail** (WIDE only) `(P, P, LW, H-2P)`, inner width `CW_L = LW-24`, cards gap `G`:
  1. `session` — 44 px text rows (file/players/result + engine name/status) + 30 px captures row when
     `showCaptured` + 26 px clock row in play/byo → nominal 74–100 px (use `showStatus`/`showCaptured`/byo to
     size it; no content → collapsed).
  2. `subboard` — square `SB = min(CW_L, clamp(160, round(0.22*H_body), 240))` + 24 px caption; `subBoard` rect
     is `SB×SB` centred; the rest of the rail remains empty (do not stretch the sub-board).
  - If the left rail has no content (e.g. `showSubBoard=false` and session hidden), it collapses and
    `BW += LW+G`.
- **Right rail** `(W-P-RW, P, RW, H-2P)`, inner `CW = RW-24`, cards gap `G`, in this order:
  1. `candidates` — flexible **weight 1.5**, min `150` (WIDE) / `140` (STANDARD) / `130` (COMPACT); no max.
     (Data-ux rows are ~46 px regular / 38 compact + 32 px header, so min sizes show ≥ 2 rows; the flex weight
     gives ~320–360 px at WIDE, i.e. a useful list.)
  2. `positionSummary` — data-ux `PositionSummaryBar`: 92 px regular (≥ 300 wide), 64 px compact (< 300 wide, or
     when `H_body < 720`). In STANDARD/COMPACT a **captures+clock strip** of 26–28 px is added on top of it
     (when `showCaptured`); in WIDE those live in `session`.
  3. `chart` — `WinrateChartPanel`: `GH = clamp(96, round(0.16*H_body), 170)` regular; in STANDARD/COMPACT
     with `H_body < 720` and in COMPACT use `clamp(84, round(0.125*H_body), 120)`.
  4. `subboard` (STANDARD/COMPACT only) — square `SB = min(CW, clamp(110, round(0.18*H_body), 170))`
     (COMPACT min 96) + 24 px caption.
  5. `details` — flexible **weight 1.0**, min `120` regular / `100` COMPACT; 28 px tab bar; content = rest.
  - Hidden sections are removed and their height goes to the flex pool; if the whole rail is hidden, `RW → 0`
    and the board column takes the full width.
- **Responsive guarantee order** (encoded in `WorkbenchGeometry`, not paint): (a) if `candidates`/`details`
  would fall below min, shrink `subboard` to its minimum; (b) drop the `chart` to its compact height;
  (c) set `fallbackClassic = true` in `Rects` — the frame then uses the CLASSIC policy for that window. There
  is no negative-size or overlapping rect in any case; `validate()` asserts it.

Worked sums (logical, 100 %):

- 1600×1000 WIDE: body ≈ 900 → inner 876. Right rail: summary 92 + chart 150 + gaps 30 = 272 fixed →
  flex 604 → **candidates ≈ 362, details ≈ 242**. Left rail: session 84 + subboard 240+24 = 348 of 876.
  `BW = 1600-24-240-10-420-10 = 896` → board `min(896, 876) = 876`.
- 1440×900 WIDE: body ≈ 800 → inner 776. Right rail: 92 + 128 + gaps 30 = 250 → flex 526 →
  **candidates ≈ 316, details ≈ 210**. `BW = 1440-24-223-10-396-10 = 777` → board 776.
- 1280×800 STANDARD (body 700 < 720 → compact heights): captures 28 + summary 64 = 92; chart 84;
  subboard 110+22 = 132; gaps 4×8 = 32 → fixed 340 → flex 328 → **candidates ≈ 191, details ≈ 137**.
  `BW = 1280-16-352-8 = 904` → board `min(904, 684) = 684`.
- 1065×700 COMPACT: body ≈ 600 → inner 584. captures 26 + summary 64 = 90; chart 84; subboard 96+20 = 116;
  gaps 32 → fixed 322 → flex 262 → **candidates ≈ 156, details ≈ 106**. `BW = 1065-16-309-8 = 732` →
  board `min(732, 584) = 584`.
- 1920×1080 WIDE: body ≈ 980 → inner 956; summary 92 + chart 170 + gaps 30 = 292 → flex 664 →
  **candidates ≈ 398, details ≈ 266**; `BW = 1920-24-240-10-420-10 = 1216` → board `min(1216, 956) = 956`.

### 5.3 Deterministic assignment from flags

Every existing visibility toggle maps to exactly one region: `showTopToolBar/showDoubleMenu` → quick bar
(0 or existing wrapped height); `showListPane()` → `candidates` (hidden → its flex goes to `details`);
`showWinrateGraph` → `positionSummary` + `chart` (hidden → both gone; the strip/captures stay);
`showCaptured` → captures row (Session in WIDE, Position card header otherwise); `showSubBoard` → subboard
(left rail in WIDE, right rail otherwise); `showVariationGraph` → "分支" tab; `showComment` → "评注" tab;
`isShowingBlunderTabel` → content inside "评注"; `showStatus` → engine chip in Session (WIDE) and the compact
status overlay at the bottom of the board column (STANDARD/COMPACT) + command hint. If both tabs are disabled
the Details card is hidden; if only one tab is enabled the tab strip is hidden and the content is shown
directly. `showCaptured` and all other flags remain independent, as today.

### 5.4 Board size check (logical, 100 %)

| window (content, logical) | current default board (approx.) | Studio board (est.) | note |
|---|---|---|---|
| 1600×1000 | 900 | 876 | WIDE; LW 240 + RW 420, `BW=896`; height-limited by `H-2P` |
| 1440×900 | 800 | 776 | WIDE; LW 223, RW 396, `BW=777` |
| 1280×800 | ~700 | 684 | STANDARD; RW 352, `BW=904`; height-limited (`H_body−16`) |
| 1065×700 | ~600 | 584 | COMPACT; RW 309, `BW=732`; height-limited |
| 1920×1080 | ~980 | 956 | WIDE; `BW=1216`; height-limited |

Studio loses ~2–3 % board diameter at ordinary window sizes because of the 44 px transport band and outer
padding; it does **not** lose board size to the data rails (the board was already height-limited in the old
layout at these sizes). If measurements on the real build show a larger drop, the fallback is
`COMPACT → CLASSIC` (one line in `resolve()`); decide after a visual check. Values above are computed from
the formulas in §5.2 (current column assumes menu 26 + quick 30 + toolbar 26; Studio assumes menu 26 +
quick 30 + transport 44) and must be replaced by measurements once P1 runs (see `tests/WorkbenchGeometryTest`).

---

## 6. Typography and chrome (layout-owned part)

The data-ux teammate owns the detailed table/move-list/graph type. The workbench layer must provide the shared
scale and enforce it:

- **Scale tokens**, derived from `Config.frameFontSize` (`fs`, default 12) so "设置 → 字号 12/16/20" still
  scales the whole UI: `caption = max(10, fs-2)`, `label = fs-1`, `body = fs`, `title = fs+1` bold,
  `metric = fs+4` semibold, `heroMetric = fs+10` (only for the winrate headline), `monoNum = uiFont` with
  tabular digits where available. Board-relative text (candidate numbers, names, move numbers) keeps its
  `BoardRenderer`/`SubBoardRenderer` derivations and is *not* part of this scale.
- **Replace the three pixel-proportional painters** in Studio: `drawPonderingState*` text (5156, 5205, 5302),
  `drawMoveStatistics` headline (5658, 5696), `drawCaptured` labels (5826–5831, 5947–5952). In classic policy
  they stay as-is. The headline becomes `WorkbenchChrome.drawMetric(...)` with the same data (winrate, score
  lead, komi/stdev, last move, byo). `LizzieFrame.uiFont`/`winrateFont` remain the source; build the role fonts
  lazily keyed on `(uiFont, frameFontSize)` so the theme-settings dialog's font change still takes effect.
- **Chrome**: card radius 12 (matches `RefreshTheme` arc), 1 px `line` hairline, `surface` at ~92 % alpha over
  the Refresh wallpaper (or an opaque surface in classic/pure-background mode), 12 px inner padding, 10 px gaps;
  section heading = `caption`/`label` in muted ink with letter spacing not available in Java2D (use uppercase
  for Latin, an accent bar for the active tab). No blurred rectangles for cards in Studio — the old
  `drawContainer` blur remains only for classic; this is the "fake chrome → real chrome" change that a theme
  cannot do.
- **Palette split (data-ux §D6)**: the right/left rails in the main window use the **dark Jade Ink** token set
  and `DataFonts`/`DataMetrics` for embedded data components (`CandidateListPanel`, `PositionSummaryBar`,
  `WinrateChartPanel`, `VariationTimeline`); the stage keeps the Refresh wallpaper/board asset; detached
  `AnalysisFrame`/`MoveListFrame` stay **Paper** on light FlatLaf chrome. The workbench's own card shell and
  section headings in the rail must therefore share Jade Ink's palette (expose one `DataPalette.DARK` instance to
  `WorkbenchChrome`), not the light `RefreshTheme` surface. In `classic` policy the existing light/translucent
  look is unchanged.
- Draw chrome first, content second, per card, and **no shadows under the board** beyond what the board asset
  already has (the board is the visual anchor).
- Focus/selection states: table selection, tab focus and hover remain FlatLaf where they are real components;
  the custom-painted tabs need a visible focus ring (keyboard `Alt+...` shortcuts still work because Input on
  `mainPanel` retains focus — clicking a tab should return focus to `mainPanel` afterwards, like
  `varTreePane` mouse listener does at 723–728).

---

## 7. Data hierarchy (layout-level; details in data-ux-spec)

Reading order the new arrangement encodes:

1. **Board** — primary, never sharing a row with data columns; overlays (candidates, winrate overlay, names)
   stay where they are. The stage is visually quiet: no stats, no clock, no engine text inside it.
2. **Candidates** — "what should be played now": primary data, first card of the right rail, full rail width
   (`≥ 300 px` regular, `≥ 260 px` compact, vs today's ~170–213 px), scrollable, max 20 rows (unchanged model).
   P1 keeps the current JTable/columns (序号, 胜率, 计算量, 占比, 目差; hidden coordinate column); the data-v2
   `CandidateListPanel` replaces the rows in the same rect (data-ux §5: two-line rows, verdict rail, delta chips).
3. **PositionSummary** — "what the evaluation says about the current position": hero Black/White winrate, bar
   with previous-move tick and 50 % notch, deltas, lead (+stdev/komi/last move) — `PositionSummaryBar` at
   92 px/64 px. In STANDARD/COMPACT the captures + clock strip (26–28 px) sits on top of this card.
4. **WinrateChart** — the trend below the hero numbers: `WinrateChartPanel`; hover/click/drag semantics kept via
   the bridge (`goToMoveNumberBeyondBranch`, `winrateGraph.mode`, `canGoAfterload`). This splits the old
   `drawMoveStatistics` block into "current value" and "history" instead of one number soup.
5. **Sub-board** — "what the variations look like": one square; WIDE puts it in the left rail under Session,
   STANDARD/COMPACT put it after the chart in the right rail. Hover/click semantics unchanged (hover preview,
   L/R click cycles candidates, middle-click toggles large mode).
6. **Details tabs** — "how did we get here / what did people say": `分支` (`VariationTimeline`) and `评注`
   (comment, with blunder switch). Tab presence follows `showVariationGraph`/`showComment`. This replaces the
   current simultaneous stacking where both get whatever height is left; at 1051×693 both were ~150 px, one tab
   gives each a full card. Note: `showVariationGraph && showComment` users lose the side-by-side view in
   Studio; classic policy keeps it. (Open decision D2, §12.)
7. **Session** — context in WIDE only: file, players/result, komi, engine name/status (pondering, playouts,
   speed), captures and clock/byo. Lowest priority; at STANDARD/COMPACT this info is covered by the window
   title, board names, captures+clock strip, and the status overlay (no session card).
8. **Transport** — navigation and action: keep the existing button set and order for P1; P3 groups into
   `[文件/对局] [分析/工具] [导航 | 手数 | |< << < > >> >|] [显示开关]` with the same actions, popups and
   visibility configs.

Removed from the main canvas: the left/right remainder columns, floating "black/white lead" text as a canvas
region, the full-canvas `drawMoveStatistics` block, and "captured stones" as a tall left-column block. What
remains on the canvas: board, subboard, the compact engine/status overlay (STANDARD/COMPACT), command hint and
the transient overlays (`showControls`, temp games, comment edit).

---

## 8. Main-window feature reachability checklist

Everything below must remain reachable after each phase; the detailed action/shortcut map is
`docs/team/feature-inventory.md`. Check items off in the PR description.

**Menus (native `JMenuBar`, unchanged in P0–P2)** — top-level: File, View, Game, Analyze, Edit, Sync, Help,
Quick links, Settings, Contribute, Engine(s) (`Menu.java:164,461,2771,3127,3384,3959,4939,5006,5013,5335,5383,5391`).
Includes: new board/open/recent/URL, save/save-as/save raw/save comment raw/save branch raw, save main/sub board
screenshot, save winrate, save/load, copy board/subboard screenshot, copy/paste SGF, load komi, exit/force exit;
view toggles (the flags in §1.5), board position left/right, coordinates/move numbers/move rank, suggestions,
next-move hint, auto-play, delete persisted file, large subboard/large winrate/always-on-top/confirm dialogs;
all game/analyze/edit/sync/help/settings/contribute/engine entries. `openRecent` is dynamic. Keep
`Menu.doubleMenu` and its `topPanel` population intact.

**Quick actions (`topPanel`)** — icon buttons created in `Menu.doubleMenu` (7485+): new/open/save/analyze,
HawkEye, set/back main branch, change turn, control panel, markup tools (label, circle, cross, square, etc.)
and their popups anchored on `topPanel`. Position by layout, never remove.

**Transport (`BottomToolbar`)** — all 32 buttons and the move-number field; visibility switches
(`setButtonVisiable`, 4032–4080; config keys `openfile`, `savefile`, `analyse`, `analyzList`, …); popups anchored
on `buttonPane`/buttons (622, 883, 988, 995); overflow arrows `leftMove/rightMove` when too narrow
(4553–4623); mouse wheel (`LizzieFrame:1556`); `detail` expand + `showDetail`; `setTxtUnfocuse` and engine-game
disable (`enableDisabelForEngineGame`, 3544). Buttons: rightMove, leftMove, deleteMove, badMoves (HawkEye),
share, flashAnalyze, liveButton, clearButton, firstButton, lastButton, countButton, finalScore, forward10,
backward10, gotomove, savefile, backward1, forward1, openfile, kataEstimate, analyse, heatMap, backMain, setMain,
batchOpen, refresh, tryPlay, analyzeList, move, moveRank, coords, autoPlay + move-number field
(`BottomToolbar.java:289-336`, 363–399).

**Canvas surfaces** — board (stones, last-move mark, move numbers/ranks, candidate circles/numbers/winrates/
visits, next-move hint, blunder first move, policy/heatmap, ownership/estimate, names, score mode, markup
layers, selection rectangle, dragged stone, focus stone, taken-stone block, pass, hint boxes); subboard (normal
or four-sub quadrants; hover/click; "large subboard" toggles via middle click); winrate graph (two
`winrateGraph.mode`s; hover readout and click/drag navigation; blunder bars); command hint / `showControls`
idle overlay; status/pondering text; captured stones; move statistics.

**Docked components** — candidate table (JTable, 20-row cap, column 5 dynamic, right-click menu, row click
branches); variation tree (scrollable; or simple full-image variant; left click jumps, right click undo, wheel
= undo/redo; `showScrollVariation`, `ignoreOutOfWidth`, `maxTreeWidth`); comment view/edit (click-to-edit,
Ctrl/Alt actions, `JIMSendTextPane` spell/undo, append comment on move, auto-save); blunder table (two tables,
sort, column visibility, export menu — 1039–1130, 1355–1358, 1593–1808); comment/blunder switch strip; temp
game save/load overlay; GTP console (`GtpConsolePane`, separate window); right-click menus on board
(`RightClickMenu`, `RightClickMenu2`); open-online/share/browser dialogs (menu actions, unchanged).

**Input/behaviour** — all keyboard shortcuts in `Input.keyPressed` (`Input.java:269-810`): navigation
(Left/Right/Up/Down/PageUp/PageDown/Home/End, Ctrl/Alt/Shift variants), Space toggle ponder, S save variants,
O open variants, U undo? (verify in feature-inventory), V paste, C copy, X delete, Z/Y undo/redo, W winrate
toggle, G variation/list, T toolbar, B etc., A autoplay/analyze, D, R, F, H, L, I, P, M, J, Q, K, comma,
brackets, digits 1–9/0 (engine/candidates), `Alt+...` toggles; engine-game `E` Gtp console; all
`shift/alt/ctrl` combinations. These are `Input` listeners on `mainPanel` — **no menu accelerators exist**, so
`mainPanel` (or its replacement canvas) must remain focusable/focused and receive the same listeners. Mouse
wheel on board (navigation/zoom?), on subboard (candidate cycling), on table (branch cycling when `clickOrder`
set, 813–829), on toolbar (1556), drag-and-drop SGF (901–965), Enter handling, popup anchoring.

**Other windows still reachable** — floating candidates list (`AnalysisFrame`), HawkEye (`MoveListFrame`),
batch analysis table (`AnalysisTable`), independent main/sub boards (`IndependentMainBoard`,
`IndependentSubBoard`), floating board mode (`FloatBoard`), config dialogs (`ConfigDialog2`, `FirstUseSettings`,
engine settings), `GameInfoDialog`, `ContributeView`, tsumego frames, online/search/share dialogs, `ScoreResult`
dialog (must be positioned by `getBoardScreenBounds()`), `EstimateResults` and `ContributeView` dialogs too.
`ScoreResult` and `EstimateResults` position relative to the board — regression-test them after P1.

**Persistence** — `persistedUi`: `main-window-position`, `window-maximized`, `winrate-graph` (mode),
`board-postion-propotion`, `main-window-other` (toolbarHeight, bowser bounds), `main-window-list`,
`main-window-blunder`, `show-list-pane`, `is-showing-blunder-table`, etc. (755–807). Studio must keep reading
window position/maximized; old layout keys become no-ops under Studio (kept for classic).

---

## 9. File-level touchpoints

| # | file | change | phase | risk |
|---|---|---|---|---|
| 1 | **new** `src/main/java/featurecat/lizzie/ui/workbench/WorkbenchGeometry.java` | pure solver, `LayoutId`, `Input`, `Rects`, role mapping, validator. Move Normal default landscape+portrait formulas here first as `CLASSIC`; add `STUDIO`. | P0/P1 | seam; unit-testable |
| 2 | **new** `.../ui/workbench/WorkbenchLayoutManager.java` | `LayoutManager2` for `basePanel`; applies rects to components via role keys, converts px once. | P0 | medium (must match old z-order/visibility) |
| 3 | **new** `.../ui/workbench/WorkbenchChrome.java` | card surface, section title, metric text, tab bar, hairline, focus ring; rail uses `DataPalette.DARK` (Jade Ink) once data-v2 lands, stage uses `RefreshTheme`; classic fallback uses old blur. | P1 | low |
| 4 | **new** `.../ui/workbench/WorkbenchSessionBar.java` | optional component for session card (WIDE left rail: file/players/result/komi/engine/captures/clock); data from `updateTitle` sources. | P2 | low |
| 5 | **new** `.../ui/workbench/WorkbenchTabs.java` | details tab container hosting existing tree/comment scroll panes (later `VariationTimeline`); syncs visibility from flags. | P2 | medium (visibility writers, focus) |
| 5b | **data-ux workstream** `featurecat/lizzie/ui/data/**` (see `docs/team/data-ux-spec.md` §13) | `CandidateListPanel`, `PositionSummaryBar`, `WinrateChartPanel`, `VariationTimeline` etc. Mounted by the shell at `candidates`, `positionSummary`, `chart`, `details` rects behind `ui-data-v2`; requires coordinate-based candidate handlers and the callbacks in §4.7. | after P1 (P2/P3) | high effort, separate owner |
| 6 | `gui/LizzieFrame.java` | (a) install layout manager on `basePanel`; (b) replace `reSetLoc` body with `relayoutWorkbench` (keep name); (c) reduce `paintMianPanel` default branch to rect-driven region painters; (d) remove `setBounds`/`setVisible` from `setListScrollpane`, `drawComment`, `createVarTreeImage`, `renderVarTree` bounds (9187–9191, 9313–9317), worker-thread Swing mutations; (e) mirror fields in one `applyRectsToLegacyFields`; (f) add `getWorkbenchRects()`, `getBoardScreenBounds()`; (g) reparent/role-tag docked panes; (h) session/tabs wiring; (i) `setBlunderControlPane` anchoring. | P0–P2 | **highest** — 12k-line file; do in small commits |
| 7 | `gui/BottomToolbar.java` | P1: no button changes, only vertical centring inside 44 px (y offset) and ensure `reSetButtonLocation` reads its own width consistently (4555 uses `Lizzie.frame.getWidth()`; full-width bar so unchanged). P3: group buttons with separators using same instances/actions/popups; keep overflow. | P1/P3 | medium (popups, engine-game states) |
| 8 | `gui/Menu.java` | no required change in P0–P2. Keep `doubleMenu`/topPanel. P2: add "外观 → 工作台布局 (Studio/经典)" toggle calling `Lizzie.frame.reSetLoc()`; P3: optional menu grouping (do not change commands/shortcuts). | P2 | low |
| 9 | `gui/BoardRenderer.java` | ideally none (pass exact square rect). Check `setupSizeParameters` re-centring when rect equals final stage; no changes to drawing. P2: optional card frame via caller only. | P0 | low |
| 10 | `gui/SubBoardRenderer.java`, `gui/WinrateGraph.java` | P0 none. P2: accept insets/typography from new geometry; graph keeps `draw` signature. `WinrateGraph` stays for legacy/classic even after `WinrateChartPanel` lands. | P2 | low |
| 11 | `gui/VariationTree.java`, `gui/VariationTreeBig.java` | P2: transparent/card background support for Details tab (today `createVarTreeImage` fills black alpha 9079–9080 and tree draws on its own cache); keep `draw` and `onClicked` for legacy; `VariationTimeline` mounts in `varTreeScrollPane` when data-v2 is on. | P2 | medium |
| 12 | `gui/ScoreResult.java` (90–124), `gui/EstimateResults.java` (215–230), `gui/ContributeView.java` (661–676) | replace duplicated board-geometry formulas with `Lizzie.frame.getBoardScreenBounds()`; keep float/independent fallbacks. | P1 | low–medium |
| 13 | `Config.java` | add persisted UI key `workbench-layout` (classic/studio); accessor; default classic → studio. No meaning changes to existing flags. | P1/P2 | low |
| 14 | `ui/refresh/RefreshTheme.java` (+ `theme/Refresh/theme.txt` if needed) | publish workbench tokens (surface/card/line/ink/muted/accent/caption/metric) & role fonts; keep existing FlatLaf delegates. | P1/P2 | low |
| 15 | `Lizzie.java` | no change needed (`start` calls `reSetLoc`/`addResizeLis`, both kept). Optional: nothing. | — | — |
| 16 | **new** `tests/WorkbenchGeometryTest.java` | dependency-free main() assertions: invariants, golden CLASSIC values, STUDIO table for 1600×1000, 1440×900, 1280×800, 1065×700, flag combinations, no-overlap, min sizes, deterministic. | P0/P1 | low |
| 17 | **new/altered** `tests/WorkbenchSmoke.java` / existing `RefreshSmoke.java` | add checks: `WorkbenchChrome` draws; tabs switch; optional component-bounds test via a stub container. | P1/P2 | low |
| 18 | `docs/ui-refresh.md`, `README.md`, `docs/verification.md` | document Studio, classic fallback, removed/ignored keys, verification screenshots & how to run. | P2/P4 | — |

Nothing in `analysis/`, `rules/`, `util/` (except none), `l10n/` (except possibly new labels for tabs/cards),
`theme/` assets other than tokens. No new Maven dependency. No source edit in this task.

---

## 10. Sequencing, acceptance gates

Assume one experienced implementer; estimates are effort, not calendar promises.

### P0 — Geometry seam, pixel parity (≈1 day; do first, independently of design)

1. Snapshot current baseline at 1600×1000, 1280×800, 1065×700 and 1065×700 with `show-status=false` (same SGF,
   same config) — these are the golden images; record window/screenshot command in `docs/verification.md`.
2. Create `WorkbenchGeometry` with `LayoutId.CLASSIC` reproducing the *default Normal* branch (landscape +
   portrait) exactly; add `tests/WorkbenchGeometryTest` golden numbers captured from the old code (can compute
   from formulas). Do not touch other mode branches yet.
3. Add `WorkbenchLayoutManager`; install on `basePanel`; keep all existing child creation and z-order.
4. Move `setBounds`/`setVisible` for `listScrollpane`, comment panes, tree panes out of paint into
   `relayoutWorkbench`; paint takes rects from `getWorkbenchRects()`. Make paint side-effect-free w.r.t. layout
   (it may still write nothing except caches). Compile.
5. Add `getBoardScreenBounds()` and switch `ScoreResult`, `EstimateResults`, `ContributeView` to it; verify
   dialogs still open next to the board (float mode too).
6. Gate: pixel diff (allow only antialias noise) vs golden; interaction smoke: board click/hover/drag, candidate
   row click/right-click, graph click/hover/drag, subboard click/hover, comment edit, list scroll, window resize
   from 1600×1000→1065×700→back, maximize/restore, DPI scaling if available, temp-game overlay open/close,
   `showControls` hint, save/copy image, SGF drag-drop. `RefreshSmoke` still passes.
   No visual change is expected in P0; if there is, fix the geometry before proceeding.

### P1 — Studio in Normal landscape behind the flag (≈2 days)

1. Add `LayoutId.STUDIO` + `Input` fields; write the geometry per §5; unit tests for invariants and the table in
   §5.4 before wiring paint.
2. Implement Studio paint path in `paintMianPanel` using the new rects: board stage, Position card (captures
   strip + old `drawMoveStatistics` headline, old `drawWinratePane` graph), subboard, session (painted), chrome.
   P1 still uses the old data painters/components — data-v2 mounts later in the same rects. Keep classic intact.
3. Layout manager: candidates card, `positionSummary` + `chart` rects, details (for P1, **stack** variation and
   comment as two cards inside `details` — no tabs yet; tab card comes in P2; if both on, split flex 1:1,
   giving each a fair card rather than old `vh/2` fights), subboard; set `listScrollpane`/`varTreeScrollPane`/
   `comment*` bounds from rects.
4. Wire `Config` key `workbench-layout` (default `classic` for this phase), a debug switch for testing; set
   `toolbarHeight=44`.
5. Gate: Studio at 1600×1000, 1280×800 and 1065×700 visually reviewed; all checklist items in §8 operable;
   classic mode still pixel-identical; save/copy image, ScoreResult dialogs, temp overlay, resize, all toggles
   (each flag off/on) work without stale bounds; `showControls`; engine off state; empty SGF state; no
   exception logs. Rail width ≥ 300 regular / ≥ 260 compact verified.

### P2 — Chrome, session, details tabs, typography, data-ux integration (≈2–3 days, with data-ux spec)

1. `WorkbenchChrome`: real card surfaces/hairlines/headings, accent tab indicator, focus rings; replace fake
   blurred `drawContainer` in Studio; rail adopts Jade Ink palette (data-ux §3) while the stage keeps Refresh.
2. `WorkbenchSessionBar` (or painted session card): file/players/result/komi + engine chip + captures + clock
   from `updateTitle`/status data; hook into `updateTitle`/refresh. Retire the floating status/pondering text
   in Studio WIDE only; in STANDARD/COMPACT keep a compact overlay at the bottom of the board column.
3. `WorkbenchTabs`: Variations | Comments (+ blunder inside Comments); remove bounds/visibility fights; update
   visibility writers; tab state not persisted (or persisted as a small key); map `isShowingBlunderTabel`.
4. Typography roles: replace pixel-proportional texts in Studio (`drawMoveStatistics` headline, captured labels,
   engine status); keep classic untouched. When data-v2 is enabled, `CandidateListPanel`,
   `PositionSummaryBar`, `WinrateChartPanel`, `VariationTimeline` bring their own `DataFonts`/`DataMetrics`;
   the shell just sizes the rects.
4b. Data-v2 mount (with data-ux owner): coordinate-based candidate handlers, `CandidatePanelBridge`,
   `GraphBridge`, `TreeBridge`, `ui-data-v2` flag; old table/tree/graph remain default until QA.
5. Gate: visual review against token spec; each flag combination; keyboard focus after tab clicks; comment edit
   round-trip; blunder table round-trip; tree click/scroll; high-DPI screen; font sizes 12/16/20; pure-background
   mode; empty engine; long text truncation (title, names, byo strings).

### P3 — Modes and transport (≈2 days)

1. Map modes: classic→CLASSIC; normal→STUDIO default; consider Studio variants for Four_Sub/Double_Engine/
   Thinking/Min or keep legacy. Decide based on usage; at minimum, mode switching must not leave stale
   Studio rects (resolve in one function).
2. `BottomToolbar` grouping/centring; verify every popup (`autoAnalyzePopup`, `yike`, `sharePopup`,
   `flashAnalyzePopup`, engine-pk, etc.), overflow arrows, `enableDisabelForEngineGame`, displayed/hidden
   buttons, engine-game state.
3. Optional: collapse `showLargeSubBoard`/`showLargeWinrate`/`boardPositionProportion` settings from Studio UI
   (keep keys for classic); add layout toggle to View menu; update README/l10n.
4. Gate: mode matrix smoke (Normal, Classic, Four_Sub, Double_Engine, Thinking, Min, Float, independent boards);
   toolbar at 1065 width with all buttons on; popups open above the bar; resize while a popup is open.

### P4 — Cleanup and hardening (≈1–2 days)

1. Once Studio is default and accepted, delete the old default-branch geometry/paint code and redundant
   `showLarge*` branches (keep classic policy if the fallback is kept one release). Reduce `paintMianPanel`
   further by moving region painters into `WorkbenchPainter` (optional) and add per-region caches if profiling
   shows full-canvas ARGB allocation hurts.
2. Tests: extend `tests/WorkbenchGeometryTest`, add `WorkbenchSmoke`; run `scripts/build-refresh.ps1`; visual
   verification record with screenshots; documentation.
3. Gate: full acceptance pass + `docs/verification.md` update.

**What not to do first:** do not rewrite the candidate table, comment editor or variation tree, do not replace
`BottomToolbar` buttons/actions, do not change `Menu` actions/shortcuts, do not convert `Fragment`s of geometry
piecemeal without P0's seam. Those are the "logic" the project must preserve.

---

## 11. Risks and mitigations

| # | risk | evidence | mitigation |
|---|---|---|---|
| R1 | Hit-testing breaks after a paint/layout change (clicks land on old board/graph). | Hit fields are assigned inside paint (3721–3730, 4788–4797); input reads them (6079–6140, 6428–6464, 6714–6820). | P0: all hit fields set only in `applyRectsToLegacyFields` during relayout; assert in tests; add a manual smoke matrix (board, subboard, graph, drag, hover). Keep `refresh()` repaint; never rely on paint to update rects. |
| R2 | Layout/paint feedback loop: `setBounds` inside paint triggers `revalidate`/repaint storms or one-frame lag. | `drawComment` 7408–7434, `setListScrollpane` 9057–9065 called from paint. | No component bounds/visibility changes in paint; layout manager owns them; `relayoutWorkbench` on resize/flag change only. Verify UI stays idle (no CPU churn) when nothing changes. |
| R3 | Reparenting/visibility conflicts with code that calls `setVisible` directly (`showTempGamePanel` 10852–10855, `setCommentPaneContent`, `setHideListScrollpane`). | 18 `varTreeScrollPane`/`commentScrollPane`/`listScrollpane` visibility call sites in LizzieFrame, 2 in Input, etc. | Introduce `overlay` state + `applyVisibility()` in layout; replace direct `setVisible` with model changes where practical; keep a `syncVisibilityFromLegacy()` for the rest; tests for each flag combo + temp overlay + comment/blunder toggle. |
| R4 | DPI scaling regressions (`Config.isScaled`, `javaScaleFactor`). | paint vs component vs mouse coordinate conventions (§1.3); existing `zoomIn/zoomOut` mix. | One `toComponent` conversion in the layout manager; geometry works in logical units like paint; unit-test round-trips for scale 1.0 and 1.25; run manual smoke on a scaled display if available; keep `Utils.ajustScale` untouched. |
| R5 | Geometry consumers outside the frame misplace dialogs. | `ScoreResult` 90–124, `EstimateResults` 215–230, `ContributeView` 661–676; save image 8251–8258/8288–8293. | Add `getBoardScreenBounds()` and migrate all three in P0; keep `boardX/Y/maxSize/grx…` mirrored for any other readers; test dialogs in Normal, largest/smallest window, float mode. |
| R6 | `topPanel`/toolbar anchors break because containers move or heights change. | 89 `Lizzie.frame.topPanel` references (popup anchors); `reSetLoc` computes `topPanelHeight`; `ScoreResult` adds `topPanel.getHeight()`. | Keep `topPanel` as a child of `basePanel` at the top with same popup behavior; keep `topPanelHeight`/`toolbarHeight` accurate; don't inset toolbar horizontally in P1 (full width); verify each popup in smoke. |
| R7 | Thread safety: variation tree / image caches written off-EDT; `paintMianPanel` reads caches. | 9182–9191 set bounds/UI off EDT; 9313–9317; 9083–9100 thread; `showPlayouts` timer. | In P0 move bounds/preferred-size updates to `SwingUtilities.invokeLater`; background threads only render images and publish references; layout state reads on EDT. Keep caches volatile or synchronize reference publication. |
| R8 | Visual regression / board size loss at common window sizes. | §5.4 table; default window 1065×700 (`setSize(1065,700)`, 809). | Golden screenshots per size; geometry tests assert board ≥ chosen floor; compare before/after; if 1065×700 board drop is unacceptable, use classic at compact widths (one-line policy) rather than shrinking the rail further. |
| R9 | Modes (Four_Sub, Double_Engine, Thinking, Min, Float) read stale Studio rects or vice versa. | mode methods 2620–2875 mutate flags/create renderers; legacy branches use their own fields. | `LayoutId.resolve` one place; `extraMode()` etc. call `reSetLoc`; classic branches still compute their own coords until P3; tests/smoke for each mode after P3. |
| R10 | Losing a feature when a flag/panel is hidden by the new layout. | flags in §1.5 and modes toggling them; checklist §8. | Feature checklist reviewed in every phase PR; automated layout tests only check geometry; manual smoke matrix per flag (all on, each off); do not delete old branches until parity is proven. |
| R11 | Editing a 12,450-line file causes merge conflicts / regressions. | `LizzieFrame.java` 502 KB; concurrent teammates. | P0/P1 changes localized to: new classes, `reSetLoc`, `paintMianPanel` default branch (4404–4835), helper bounds methods, `setBlunderControlPane`. Keep the old branch as a separate private method `paintClassic(...)`; move, don't rewrite, code. Run build+smoke each step. |
| R12 | `WorkbenchGeometry` duplicating `showLarge*` behavior subtly wrong for classic. | formulas in 4495–4612, portrait 4836+, swap 4595–4611. | Capture golden rects from old code before changing anything (P0); classic policy keeps those branches verbatim initially (wrapper around translated math), no "cleanup" during parity. |
| R13 | Performance: new chrome/card painting + per-region caches may regress `refresh()`-driven repaints. | full ARGB allocation every paint (3628–3630); `refresh()` called at high frequency by Leelaz/Board. | Keep the single image approach initially; profile `paintMianPanel` before/after; only then consider per-region caches; chrome only paints flat rects/text. |
| R14 | Accessibility/focus: tabs/card headers mouse-only; shortcut focus lost. | shortcuts are `KeyListener`s, not accelerators; focus requested on mouse move (6480–6482). | New interactive components (tabs, session buttons) return focus to `mainPanel` on click; give tabs accessible names and keyboard activation; Java2D-only content is not screen-reader accessible today — don't regress existing Swing tables; optional later: real labels for card headings. |
| R15 | Default-layout change surprises existing users / configs. | `persistedUi` board proportion, large-subboard, winrate mode etc. | `workbench-layout` persisted; default classic in P1, switch to studio after review; document ignored keys under Studio; offer classic in View menu; keep `winrateGraph.mode` honoured. |
| R16 | Data-v2 integration changes selection/click behaviour. | `CandidateListPanel`/`VariationTimeline` need host callbacks; selection state is scattered across `suggestionclick`, `clickOrder`, `selectedorder`, `currentRow` (set in `handleTableClick` 9797–9842, `onMouseMoved`, `setMouseOverCoords` 9776–9795). | §4.7 host contract; refactor click handlers to coordinate-based helpers with old `JTable` methods delegating; keep `ui-data-v2` off until parity checklist passes; old table/tree/graph remain as fallback. |

---

## 12. Open decisions (need lead / design confirmation)

- **D1. Scope of modes.** Should Studio also cover Four_Sub / Double_Engine / Thinking / Min in this effort,
  or is Normal-only acceptable with the legacy layout for those modes? Recommendation: Normal-only in P1–P2;
  map in P3 only the ones with real usage; float/independent windows are out of scope.
- **D2. Details as tabs vs stacked.** Studio as specified tabs Variation tree and Comment (matches "one
  primary data column" hierarchy). It means users who kept both visible lose the simultaneous view; classic
  policy keeps it. Alternative: stacked at wide widths, tabs only in compact. Recommendation: tabs everywhere
  for consistency; add "show both" only if tests/feedback demand it.
- **D3. `showStatus` text.** In Studio WIDE the floating engine/lead text is retired and its data lives in
  `Session` (engine/status), `PositionSummaryBar` (winrate/score/lead), captures+clock strip. In
  STANDARD/COMPACT a compact status overlay stays at the bottom of the board column. Need confirmation that
  every string is covered (winrate/score lead, stdev, komi, last move, byo; engine name/status/visits; "no
  engine" hints). If something is missing, list it before P1.
- **D4. Compact floor.** Accept ~2–3 % smaller board at 1065×700 / 1280×800 (computed in §5.4), or fall back to
  classic below 1280×720? Recommendation: build Studio, measure real screenshots, decide with the lead. Board is
  the product's identity — do not trade it for chrome. (Data-ux's ≥ 300 regular / ≥ 260 compact rail is
  compatible with both options.)
- **D5. Fallback lifetime.** Keep `workbench-layout=classic` for one release and remove after; who owns the
  removal and documentation?
- **D6. Quick actions.** Keep existing `topPanel` icon row as-is in this work (it is an anchor for 89 popups and
  a lot of user muscle memory). Do not merge it into the Session card now; optional P4.
- **D7. Candidate table geometry.** Studio gives the data rail ≥ 300 px regular / ≥ 260 px compact (aligned with
  data-ux; ~320–360 px at 1600 WIDE, vs ~213 today). Data-ux's `CandidateListPanel` may drop/merge old columns
  (序号, 胜率, 占比); that is owned by the data-ux spec. P1 keeps the current JTable columns and hidden column 1 /
  dynamic column 5 behaviour intact. Layout only fixes the rect.
- **D8. Data-v2 timing & palette.** Data-ux's components (`featurecat.lizzie.ui.data`) are a separate, larger
  workstream (their P0–P5). Proposal: layout P0–P2 lands with the old data painters in the new rects; data-v2
  mounts behind `ui-data-v2` afterwards, rail painted Jade Ink, stage/wallpaper left as is; detached windows
  Paper. Confirm this sequencing and that the rail palette may be dark while the stage keeps the current Refresh
  look.
- **D9. WIDE left rail at ≥ 1400.** It holds Session + SubBoard and frees ~150 px of right-rail height for
  Candidates/Details at the cost of ~110 px of board-column width (board is height-limited at these sizes so
  the board is unchanged, per §5.4). If the lead prefers a pure two-column layout at all widths, drop the left
  rail rule `LW` and put Session+SubBoard in the right rail at WIDE too; `WorkbenchGeometry` parameterises it.

---

## Appendix A — quick reference index

| what | where |
|---|---|
| frame construction / singleton | `Lizzie.java:39,185-192`; `LizzieFrame.java:88,501-1578` |
| basePanel z-order | `LizzieFrame.java:1558-1578` |
| `mainPanel` paint hook | `LizzieFrame.java:549-556` |
| `paintMianPanel` | `LizzieFrame.java:3613-4999`; default branch `4404-4983`; landscape `4495-4835`; portrait `4836-4983` |
| default geometry | `4422-4452`; large-sub/large-graph `4495-4612`; comment swap `4595-4611` |
| resize/relayout | `2099-2108`, `9622-9679`; caller `Lizzie.java:190,192` |
| paint side-effect bounds | `9050-9066`, `7398-7436`, `9078-9208` (esp. `9182-9191`) |
| growable caches | `3622-3630`, `5057-5083`, `4985-4998`, `6023-6061` |
| hit fields | `336-356`, `154-156`, `4788-4797`; used at `6079-6140`, `6428-6464`, `6693-6698`, `6318-6348`, `6714-6820` |
| Input listeners / shortcuts | `LizzieFrame.java:1555-1557,2205-2234`; `Input.java:19-165,269-810` |
| BoardRenderer geometry | `BoardRenderer.java:516-549,162-266,4153-4314` |
| candidate JTable | `LizzieFrame.java:690-754,854-893,9797-9830,9844-9962,10079-10205` |
| variation tree | `LizzieFrame.java:596-651,9078-9373`; `VariationTree.java:44,349,353,481` |
| comment / blunder / control strip | `LizzieFrame.java:1039-1130,1355-1358,1810-2086,2088-2097,7398-7440,7442-7529` |
| winrate graph | `WinrateGraph.java:20,30,1394,1407`; panel `LizzieFrame.java:6023-6061`; inputs `6079-6088,6428-6464` |
| move statistics / captured | `LizzieFrame.java:5383-5724`, `5725-6017` |
| status text | `LizzieFrame.java:5100-5357,4689-4718` |
| topPanel / quick actions | `LizzieFrame.java:509,688,1564-1573`; `Menu.java:7485-7492`; popup anchors e.g. `7736-7741` |
| BottomToolbar | `BottomToolbar.java:277-399,4032-4080,4187-4623`; popups `622,883,988,995` |
| menu top-levels | `Menu.java:164,461,2771,3127,3384,3959,4939,5006,5013,5335,5383,5391` |
| title/status data | `LizzieFrame.java:1494-1543,7161-7265` |
| temp-game overlay | `LizzieFrame.java:10830-10920` |
| geometry consumers | `ScoreResult.java:90-124`; `EstimateResults.java:215-230`; `ContributeView.java:661-676`; save image `LizzieFrame.java:8251-8258,8288-8293,8382+` |
| scaling helpers | `Utils.java` (`zoomIn/zoomOut/ajustScale`); `AwareScaled.java:22-23` |
| UI config flags | `Config.java:25-95,163,320-380,447-499`; `ExtraMode.java` |
| modes | `LizzieFrame.java:2620-2875` |
| existing smoke test | `tests/RefreshSmoke.java`; build `scripts/build-refresh.ps1`; verification `docs/verification.md` |
