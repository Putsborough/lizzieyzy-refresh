# Command Palette — standalone implementation handoff

Status: **implementation complete, integration deferred to lead** (task-6). All code is new and
lives in `src/main/java/featurecat/lizzie/ui/command/`; no existing source, integration file,
build file, resource bundle, or layout file was edited. The palette has zero dependencies beyond
JDK 8 / Swing and is designed to be wired into the new workbench in one call.

Related: [`feature-inventory.md`](feature-inventory.md) (the menu/action inventory and keyword
vocabulary used here), [`layout-plan.md`](layout-plan.md) (layout context), and
[`../ui-refresh.md`](../ui-refresh.md) (Jade Glass visual tokens).

---

## 1. Files

| File | Lines | Role |
|---|---:|---|
| `src/main/java/featurecat/lizzie/ui/command/CommandPalette.java` | ~210 | **Public entry point.** `install/uninstall/isInstalled`, `showPalette` overloads, `SHOW_SHORTCUT`, active-dialog lifecycle, EDT marshalling. |
| `.../CommandPaletteDialog.java` | ~1110 | Package-private Swing overlay: undecorated translucent Jade glass card, search field, custom-painted result rows, empty state, footer, scrollbar, keyboard/mouse wiring, outside-click glass catcher, focus restore. |
| `.../CommandEntry.java` | ~385 | Immutable snapshot of one real `JMenuItem`: clean title, menu path, raw label, tooltip, original shortcut hint + real Swing accelerator, curated keywords, live enabled/selected state, `invoke()` via `doClick(0)`. |
| `.../CommandIndex.java` | ~265 | Collects/flattens a live `JMenuBar`; tokenising fuzzy search with field weights and ranking. |
| `.../CommandKeywords.java` | ~170 | Bilingual (EN + ZH) search synonym rules derived from the feature inventory (HawkEye/blunder, flash, batch, tsumego, PK/engine game, readboard, contribute, estimate, settings…). Search-only; no display text. |
| `.../CommandPaletteTheme.java` | ~46 | Jade / Studio dark-glass colour tokens (shared with the screenshot check). |
| `tests/CommandPaletteSmoke.java` | ~472 | Dependency-free smoke: model checks always, UI keyboard/activation checks when a display exists. |
| `docs/team/command-palette.md` | this file | API, integration notes, verification evidence, limitations. |

Package: `featurecat.lizzie.ui.command`. No other workspace files were written (the only temp
artifacts were ECJ output and a screenshot under `%TEMP%`).

---

## 2. Public API

### 2.1 One-call integration (required)

```java
import featurecat.lizzie.ui.command.CommandPalette;

// after the original JMenuBar exists and is attached:
CommandPalette.install(frame, menuBar);
```

`install` binds **Ctrl+K** on `frame.getRootPane()` (`WHEN_IN_FOCUSED_WINDOW`) and stores
`menuBar` on the root pane. It changes no menu item, handler, accelerator, config or game state.
Calling it again replaces the binding/reference. It is safe from the EDT or during frame
construction (menu mutations are marshalled to the EDT via `invokeAndWait` when needed).

Suggested seam in the original app: `LizzieFrame` after `setJMenuBar(menu)` / after the frame is
constructed. Lead owns the actual integration edit; nothing here assumes the new layout class
name. A new shell that is not a `JFrame` can still use `showPalette(Window, JMenuBar)`; only the
Ctrl+K convenience binding is JFrame-specific.

### 2.2 Methods

```java
public final class CommandPalette {
  public static final KeyStroke SHOW_SHORTCUT; // Ctrl+K

  public static void install(JFrame owner, JMenuBar menuBar);
  public static void uninstall(JFrame owner);
  public static boolean isInstalled(JFrame owner);

  // Bind-free / toolbar / alternative shortcut entry points:
  public static JDialog showPalette(Window owner, JMenuBar menuBar);
  public static JDialog showPalette(JFrame owner, JMenuBar menuBar);
  public static JDialog showPalette(JFrame owner); // uses installed bar, falls back to owner.getJMenuBar()
}
```

- `showPalette(...)` returns the modeless `JDialog` (the actual palette window) so callers/tests
  can inspect or dispose it. Returned immediately if called on the EDT; if called off-EDT it blocks
  until shown and returns the dialog.
- If another palette is already open, `showPalette` closes it and opens a fresh one against the
  supplied live menu bar (the index is never cached across opens).
- `uninstall(owner)` removes only the palette's Ctrl+K entry from the root-pane InputMap/ActionMap
  and closes this owner's palette if open.
- The palette is owned by the frame (modeless JDialog, no taskbar entry), auto-closes on Escape,
  on running a command, on clicking outside (via the owner glass pane), or when it loses focus to
  another application. The previous focus owner is restored on every close path.

### 2.3 Index API (useful for tests / a future command browser)

```java
List<CommandEntry> entries = CommandIndex.collect(menuBar);       // visible top-level menus
List<CommandEntry> all     = CommandIndex.collect(menuBar, true); // also index hidden top-level menus
List<CommandEntry> hits    = CommandIndex.search(entries, "hawk"); // ranked, query "" => all in menu order

CommandEntry e = ...;
e.getTitle(); e.getLabel(); e.getPath(); e.getFullPath(); e.getPathSegments();
e.getShortcut(); e.getShortcutHint(); e.getAccelerator(); e.getTooltip(); e.getKeywords();
e.getActionCommand(); e.isEnabled(); e.isSelected(); e.isCheckItem(); e.isRadioItem();
e.isVisibleInMenu(); e.isRunnable(); e.getOrder();
e.getItem(); e.invoke(); // doClick(0) only if runnable; returns whether it ran
```

A quick real-menu coverage check after integration:

```java
int n = CommandIndex.collect(LizzieFrame.menu).size();
System.out.println("palette commands: " + n);
```

(No full-app run was done in this task; the smoke uses a synthetic `JMenuBar`. See §6.)

---

## 3. Behaviour

### 3.1 What is indexed (coverage rules)

- Walks `JMenuBar.getMenuCount()` → each visible top-level `JMenu` → `JMenu.getMenuComponents()`
  recursively, collecting every leaf `JMenuItem` (including `JCheckBoxMenuItem`,
  `JRadioButtonMenuItem`, and the original `JFontMenuItem`/`JFontCheckBoxMenuItem` subclasses,
  which are verified to extend the standard Swing classes).
- Path = cleaned labels of all ancestor menus, joined with ` › `:
  `View › Panel › Hawk eye`; the command title is separate from its breadcrumb path. Both are
  searchable and the full path is displayed in the footer when there is no tooltip.
- **Disabled items are included** (dimmed) and never invoked.
- **Hidden leaf items / children of hidden or disabled submenus are included** as dimmed,
  non-runnable entries (`isVisibleInMenu()==false`) so state-hidden commands remain discoverable
  but cannot bypass the original menu state. (Examples: Undo delete / Redo delete which the
  original Edit menu shows/hides dynamically.)
- **Hidden top-level menus are skipped** by default (inactive second-engine menu, QuickLinks
  when disabled, Share menu not attached, etc.), avoiding duplicate/dead commands. The optional
  `collect(menuBar, true)` indexes them as unavailable.
- Separators and non-`JMenuItem` custom components are skipped; a `JMenu` container is not itself a
  command; only leaf items are. Compose-only popups not attached to the `JMenuBar` (e.g. the
  top/bottom toolbar `JPopupMenu`s and the board right-click menus) are **not** part of this
  task's menu-bar scope; their features remain reachable through their original surfaces.
- **Live rebuild:** collect runs on every open. Dynamic engine menus, recent files, engine-game
  items and config-driven visibility are whatever the original menu bar has at that moment.
  If integration swaps the menu bar object, call `install` again or pass the new bar to
  `showPalette(Window, JMenuBar)`.
- Before indexing, the palette calls each visible top-level menu's `MenuListener.menuSelected`
  listeners (best-effort, exceptions isolated). The original Menu uses these callbacks to sync
  check-item states and conditional visibility (View toggles, Edit's undo-delete visibility, the
  next-move-hint states, etc.). A palette never opens real popups, so this is how checkbox
  indicators stay truthful without firing any menu action. No action listener is invoked at index
  time.

### 3.2 Labels, paths, tooltips and “original accelerators”

The original app has almost no `JMenuItem.setAccelerator(...)` calls (the only real accelerator in
the synthetic test is deliberate). Shortcuts are printed inside labels such as `Save (Ctrl+S)` or
`Continue game(AI plays white)(AnalyzeMode)(Alt+Enter)`. Both sources are supported:

- `getAccelerator()` → the real `KeyStroke` (if set), formatted as e.g. `Ctrl+L`.
- `getShortcutHint()` → trailing shortcut group extracted from the label. Parsing rules:
  - strips one or more trailing `(...)` groups that look like shortcuts: controls (`Ctrl`, `Alt`,
    `Shift`, `Meta`; handles original typos `Crtl`, `Shif` and normalises them), `Space`, `Enter`,
    `Home`, `End`, `Delete`, `Backspace`, `Esc`, `Tab`, `PageUp`, `PageDown`, a single uppercase
    letter `(O)`, function keys `(F5)`, arrow symbols `← ↑ → ↓`, and `/ or numpad .`;
  - recognises `(Ctrl+Shift+Alt+→)` and `(/ or numpad .)`, but preserves descriptive parentheses
    such as `(Genmove mode)`, `(Current: 50)`, `(AI plays white)` as part of the title;
  - `getTitle()` is the cleaned display title; `getLabel()` is the untouched original; `getPath()`
    uses cleaned ancestor labels; `getFullPath()` = breadcrumb + cleaned title.
- Tooltips come from `JMenuItem.getToolTipText()`, HTML-stripped and whitespace-normalised for
  display/search. Missing tooltips are null; the footer then shows the full menu path.
- Search fields include: cleaned title, raw label (so the shortcut hint text still matches),
  shortcut display, ancestor path, full path, tooltip, action command, curated keywords.
- Bilingual keywords are added by `CommandKeywords`: e.g. searching `blunder`, `accuracy` or
  `恶手` reaches Hawk eye commands even on an English/Chinese UI respectively; `flash`/`闪电`,
  `batch`/`批量`, `tsumego`/`死活`, `pk`/`对战`, `readboard`/`棋盘同步`, `contribute`/`贡献`,
  `estimate`/`形势判断`, `candidate`/`候选`, `comment`/`批注`, `markup`/`标记`,
  `sgf`/`打开`/`保存`, etc. The vocabulary is derived from the feature inventory's 22 areas.
- Chrome strings are English (`Search commands...`, footer hints, empty state); original menu
  titles and tooltips stay in the current app locale. Chrome strings are isolated in
  `CommandPaletteDialog` and can later be moved to the app's resource bundle if desired.

### 3.3 Search and ranking (`CommandIndex.search`)

- Query normalisation: NFKC + lower-case; punctuation/whitespace/hyphens/slashes/`>`/`›` become
  separators, while `+` is preserved so `Ctrl+S` is one token. `Ctrl + S` / `ctrl+s` /
  `Ctrl+Shift+Alt+→` all work. Every token must match at least one field.
- Field weights (greatest matching field per token): title 130, raw label 110, shortcut 105,
  curated keywords 72, path 68, tooltip 40, action command 32. Matching strength: exact field 1.0,
  prefix 0.95, word-level 0.88, word-prefix 0.82, substring 0.68, low-weight subsequence typo
  fallback 0.28 (only for title/keywords/shortcut, token length ≥ 4).
- Boosts: exact title +320, title prefix +150, title contains +75; exact shortcut +140; full-path
  exact/ends-with +80/+40; all query tokens in title +40. Ties use original menu order (`order`).
  Empty/blank query returns all entries in original menu order.
- Examples verified in the smoke test: `open` → **Open**; `ctrl+s` → **Save** (not “Save raw
  game record”, whose full chord is Ctrl+Shift+S); `ctrl+shift+s` → **Save raw game record**;
  `ctrl+l` → the real-accelerator item; `more raw` → nested **Save raw game record**;
  `mode b` → Mode B; `blunder` → **Hawk eye** (curated keyword); `hidden` → hidden items shown
  but not runnable; `zzzzzz` → empty; blank → all in menu order.
- No results: an empty-state panel replaces the list (“No matching commands” + hint); the footer
  says “No commands match this search.” Typing a matching query restores the list.

### 3.4 Invocation and original state semantics

- Running an entry is **only** `JMenuItem.doClick(0)` on the original item (via
  `CommandEntry.invoke()`), exactly like a mouse click:
  - action listeners run; original handlers/state changes are unchanged;
  - `JCheckBoxMenuItem` toggles its own selection via `doClick` — the palette never calls
    `setSelected` itself and never suppresses the item's own ItemListener/ActionListener;
  - `JRadioButtonMenuItem` participates in its original `ButtonGroup` (group selection changes
    exactly as on a real click); original items that use checkable items for mutually exclusive
    choices also work as the original handlers expect;
  - disabled or dynamically hidden/disabled items return `false` and are never clicked.
- Ordering on activation: the palette is disposed, focus is restored to the previously focused
  component, then `doClick(0)` runs synchronously on the EDT. This means an action that opens a
  modal dialog starts from a clean, closed palette. If the action is async, the palette is simply
  gone. If the original `Input` needs the board focused after an action that came from a toolbar
  click, the lead can call `Lizzie.frame.setMainPanelFocus()` as usual after the action; opened via
  Ctrl+K from the board, the previous focus owner is the board/main panel and is restored directly.
- The palette itself does not mutate config, game state, menu items, or selection. The only
  original code invoked before the user picks something is the menu-state sync described in 3.1
  (state/listener sync only; exceptions isolated) — no action is fired until Enter/click.

### 3.5 Layout and visual design

- Undecorated modeless `JDialog`, owned by the frame. Per-pixel translucency is used when the
  platform supports it; otherwise it falls back to an opaque dark window with the same card.
- Dark Jade/Studio card: vertical `#0E252C → #09131F` gradient, soft radial teal glow top-right,
  rounded 22 px card + soft shadow, double hairline border, per the existing Refresh palette
  direction (ui-refresh.md's Jade Glass tokens).
- Width: 60% of the owner's width clamped to 620–860 px; height: 66% of owner height clamped to
  380–580 px; centred over the owner and clamped to the screen work area. Owner null / non-showing
  centres on the screen.
- Search field: borderless 46 px dark capsule with hand-drawn magnifier, teal focus ring, caret,
  selection colour and placeholder. Placeholder: “Search commands, menu paths, shortcuts...”.
- Rows (56 px): selection pill with left teal accent bar, optional check/radio indicator reflecting
  live `isSelected()`, title, breadcrumb path (ancestor menus), right-aligned shortcut badge
  (real accelerator or extracted label hint). Disabled/unavailable rows are dimmed but selectable;
  check/radio indicators are drawn from the original item state.
- Footer: separator line, selected command's tooltip (or full path), orange “Unavailable in the
  current state · …” prefix for disabled/hidden entries, key hints
  `↑↓ Navigate · Enter Run · Esc Close`, and `N commands` / `N of M commands`.
- Thin themed scrollbar with no arrow buttons; empty state has its own panel.
- Accessible names: search field “Search commands”, list “Commands”.

### 3.6 Keyboard / mouse contract

| Input | Action |
|---|---|
| Ctrl+K (frame root pane, installed) | Open palette; press Esc/run to close. If another palette is open, opening again replaces it. |
| Type in search field | Live filter + rank; resets selection to the first runnable hit (or row 0 if all matches are disabled). |
| ↑ / ↓ | Move one row, wrap around (also bound on root pane and search field). |
| PageUp / PageDown | Move one visible page (clamped). |
| Ctrl+N / Ctrl+P | Next / previous row (IDE-style alias; optional convenience). |
| Enter | Run selected command if runnable; disabled/hidden stays open and shows unavailable footer. |
| Esc | Close (does not clear text first). |
| Mouse hover | Select row under pointer. |
| Mouse left click row | Run that row (same rules as Enter; disabled stays open). |
| Mouse wheel / scrollbar | Scroll list. |
| Click outside | Closes palette. While open, a transparent glass-pane click-catcher on the owner consumes the click and restores the original glass pane on close, so dismissing the palette does **not** fall through and place a stone on the board. |
| Alt+Tab / focus lost to another app | Auto-close after a 220 ms grace period (after the window has gained focus), avoiding accidental click-through. |
| Alt+F4 | Same close path (`windowClosing` → close + restore focus). |

The list itself is non-focusable; focus stays in the search field so typing and arrow navigation
always work. Keyboard action names are internal (`lizzie.commandPalette.*`); the smoke test reaches
them through the dialog's public Swing InputMap/ActionMap, so they are not part of the app API.

### 3.7 Threading & lifecycle

- `install`, `uninstall`, `showPalette`, and `isInstalled` may be called from any thread;
  `install/uninstall/showPalette` marshal to the EDT with `invokeAndWait` when needed.
  `showPalette` blocks only when called from a non-EDT thread (returns after shown).
- One `active` palette per JVM; it is tracked statically on the EDT and cleared in `windowClosed`
  regardless of close path (Esc, Enter/click, outside click, focus loss, `dispose`).
- Focus restore is idempotent and targets the focus owner captured before opening; if that
  component is no longer showing, the owner window is focused. No global key listeners or timers
  are left behind after close.
- Temp artifacts: none in the workspace; only new package, test, and this doc are added.

---

## 4. Integration checklist for the lead

1. After the new workbench has a live `JMenuBar` containing the original menu items (the original
   `LizzieFrame.menu` object is ideal — its handlers/state stay untouched), call
   `CommandPalette.install(frame, menuBar)` once. If the new shell has its own frame class that is
   a `JFrame`, pass it; if not, use its `Window` + `showPalette(Window, JMenuBar)` from whatever
   shortcut/toolbar action you wire.
2. Do not remove or replace original menu items: the palette only calls their `doClick(0)`.
   Keep the same `JMenuBar` instance updated for dynamic engine menus/recent files; the palette
   reads it fresh on every open.
3. Ensure Ctrl+K is not also bound elsewhere. In the current tree `Input.java` binds only
   Alt+K (evaluation colouring); no existing Ctrl+K was found. If a future binding adds it, either
   let the palette win/rebind, or use `showPalette` from the new command button instead.
4. Focus: opening from the board via Ctrl+K captures the existing focus owner (typically the
   original `mainPanel`) and restores it before/after the action. If the palette is opened from a
   new toolbar button and the original board shortcuts require `mainPanel` focus afterwards, call
   `Lizzie.frame.setMainPanelFocus()` post-action as the existing dialogs do.
5. Outside click uses the owner's `JRootPane` glass pane while open and restores the previous
   glass pane. If the new workbench installs its own glass overlay concurrently, coordinate or
   remove/replace this catcher (currently installed in `open()`).
6. After integration, run the quick coverage check:
   `CommandIndex.collect(LizzieFrame.menu).size()` and spot-check search terms from §5 against
   the real menu (Open, Save, Hawk eye, Flash analyze, Tsumego, Board synchronization, Contribute,
   Config…). No original file in this task was changed to do that.

---

## 5. Verification done in this task

Environment: bundled JRE 17 at `build\jre\bin\java.exe`, ECJ 3.38 (`vendor\ecj-3.38.0.jar`),
`-source 8 -target 8 -encoding UTF-8 -proc:none`.

Commands used (all output went to `%TEMP%`; workspace only received the new files):

```powershell
$out = Join-Path $env:TEMP 'lizzie-command-palette-classes'
# compile only the new package (no dependency on app classes or FlatLaf)
java -jar vendor\ecj-3.38.0.jar -source 8 -target 8 -encoding UTF-8 -nowarn -proc:none `
  -d $out @palette-sources.rsp
# compile the smoke
java -jar vendor\ecj-3.38.0.jar -source 8 -target 8 -encoding UTF-8 -nowarn -proc:none `
  -cp $out -d $testout tests\CommandPaletteSmoke.java
# model checks on any machine:
java -Djava.awt.headless=true  -cp "$out;$testout" CommandPaletteSmoke
# model + UI keyboard/activation checks (needs a display):
java -Djava.awt.headless=false -cp "$out;$testout" CommandPaletteSmoke
```

Observed results (2026-12-31):

- ECJ compile: **0 errors** for the package and the smoke. No app classes were needed to compile
  (the package imports only `java.*` / `javax.swing.*`).
- Headless: `CommandPaletteSmoke OK: model only (headless); UI checks skipped`.
- Desktop: `CommandPaletteSmoke OK: model + UI keyboard/activation checks`.
- The smoke covers: 12-entry synthetic tree with nested submenu, hidden leaf, hidden submenu,
  hidden top menu, separator, real accelerator, tooltip, disabled item, check item, radio group;
  exact count after separator skipping; path/title/shortcut extraction including `Crtl→Ctrl` and
  `Ctrl+Shift+Alt` style; curated keyword (`blunder` → Hawk eye); ranking for `open`, `ctrl+s`,
  `ctrl+shift+s`, `ctrl+l`, `more raw`, `mode b`; model invocation of plain/check/radio items;
  disabled and hidden never invoked; install/binding/action; Ctrl+K opening; live filtering;
  Enter activation (plain, checkbox, radio); disabled Enter no-op; Escape; empty-state
  replacement/restore; blank-query menu order and selection; Down/Up navigation; uninstall.
- Out-of-band desktop check (temp harness, not in repo): Robot click at `(110,300)` on the owner
  while the palette was open produced `paletteShowing=false ownerClicks=0 glass=javax.swing.JPanel`
  — i.e. the outside click closed the palette, the owner's content did not receive the click, and
  the original glass pane was restored.
- Visual check: desktop screenshot preview of the Jade glass card in the real Windows session
  (`%TEMP%` only): rounded gradient card + shadow, magnifier search field, selection pill, path
  lines, shortcut badges (O, Ctrl+S, Alt+S, Ctrl+Shift+S), footer hints/count and thin scrollbar
  all rendered correctly at 100% Windows scaling.

Not yet done (integration-owned): running the palette against the real `Menu` object inside the
full app, and a real-engine/game regression. The code is generic over Swing `JMenuBar`/`JMenuItem`;
the synthetic smoke exercises the same classes but cannot guarantee every original dynamic menu
listener behaves as expected without the real app. Integration should run the coverage/spot-check
in §4.6.

---

## 6. Known limits / deliberate choices

- **Menu-bar scope only.** This implements what the task asked: leaf `JMenuItem`s reachable from a
  `JMenuBar`. It does not index top/bottom-toolbar buttons, popup menus owned by toolbars, board
  right-click menus, or non-menu actions. Those remain on their original surfaces; a future
  version could feed additional `CommandEntry` factories if desired.
- **No favorite/recency ranking or categories UI** (not requested). Search + full list only.
  Ordering on a blank query is original menu order. Alphabetical/frequency ranking would be a
  follow-up.
- **Shortcut hints are labels, not handlers.** The palette does not add or change shortcuts; it only
  surfaces the original hint text and any real Swing accelerator. Some original label shortcuts
  are stale/old (see feature-inventory §3.2); the palette faithfully surfaces the original label.
  Ctrl+K itself is the only new key and is installed on the frame root pane by `install`.
- **Check state syncing is best-effort.** The palette calls original top-level `menuSelected`
  listeners before indexing so checkboxes that the original Menu syncs on menu-open reflect current
  config. It does not invoke menu listeners on submenus (e.g. the rank-mark popup); such items
  may show their current Swing `selected` value, which is what a real `doClick(0)` acts on. If a
  future menu listener has side effects, the try/catch isolation keeps the palette opening but the
  lead should review that listener.
- **Chrome strings are English.** Menu labels/tooltips come from the current resource bundle and
  search keywords are bilingual; only the palette's own placeholder/hints/empty-state strings are
  hard-coded English and can be moved to l10n later.
- **Hidden top-level menus** are excluded by default; if the new workbench exposes a permanently
  hidden menu and wants its items in the palette, pass `collect(bar, true)` (indexes them
  unavailable) or wire those actions separately.
- **Translucency** is detected at dialog creation; if unsupported, the window background is opaque
  dark (`BG_OUTER`) and all content/shape still works.
- **Localization / theme reapply**: changing app theme at runtime after the dialog was created
  does not matter (a new dialog is created on each open); menu labels are read on each open.
