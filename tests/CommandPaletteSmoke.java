import featurecat.lizzie.ui.command.CommandEntry;
import featurecat.lizzie.ui.command.CommandIndex;
import featurecat.lizzie.ui.command.CommandPalette;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.Action;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JRootPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Dependency-free smoke test for the standalone command palette.
 *
 * <p>Compile the palette package + this file, then run:
 * {@code java -cp <classes>;<test-classes> CommandPaletteSmoke}
 *
 * <p>The model part always runs (even headless): menu traversal, path/tooltip/shortcut
 * extraction, keyword search, ranking, disabled/hidden handling, doClick(0) semantics for plain,
 * check and radio items. The UI part runs when a display is available: Ctrl+K root-pane binding,
 * showPalette, live search filtering, arrow navigation, Enter activation, Escape close, disabled
 * no-op and empty-state/restore.
 */
public class CommandPaletteSmoke {
  private static int openClicks;
  private static int leafClicks;
  private static int disabledClicks;
  private static int hiddenClicks;
  private static int statusClicks;
  private static int modeAClicks;
  private static int modeBClicks;
  private static int accelClicks;

  private static JMenuItem open;
  private static JMenuItem save;
  private static JMenuItem raw;
  private static JMenuItem disabled;
  private static JMenuItem hiddenLeaf;
  private static JMenuItem hiddenSubItem;
  private static JMenuItem hiddenTopItem;
  private static JMenuItem hiddenTopMenu;
  private static JCheckBoxMenuItem status;
  private static JRadioButtonMenuItem modeA;
  private static JRadioButtonMenuItem modeB;
  private static JMenuItem hawk;
  private static JMenuItem leaf;
  private static JMenuItem accelerated;

  public static void main(String[] args) throws Exception {
    final Throwable[] failure = new Throwable[1];
    SwingUtilities.invokeAndWait(
        new Runnable() {
          @Override
          public void run() {
            try {
              runEverything();
            } catch (Throwable t) {
              failure[0] = t;
            }
          }
        });
    if (failure[0] != null) {
      failure[0].printStackTrace(System.err);
      System.exit(1);
    }
  }

  private static void runEverything() {
    JMenuBar bar = buildMenuBar();
    boolean headless = GraphicsEnvironment.isHeadless();

    runModelChecks(bar);
    if (!headless) {
      runUiChecks(bar);
    }
    System.out.println(
        "CommandPaletteSmoke OK: model"
            + (headless ? " only (headless); UI checks skipped" : " + UI keyboard/activation checks"));
  }

  private static JMenuBar buildMenuBar() {
    JMenuBar bar = new JMenuBar();
    JMenu file = new JMenu("File");

    open = new JMenuItem("Open (O)");
    open.setToolTipText("Open an SGF file");
    open.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            openClicks++;
          }
        });
    file.add(open);

    save = new JMenuItem("Save (Ctrl+S)");
    save.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            // not asserted directly; exists to test shortcut ranking
          }
        });
    file.add(save);

    JMenu moreSave = new JMenu("More save");
    raw = new JMenuItem("Save raw game record (Crtl+Shift+S)");
    moreSave.add(raw);
    file.add(moreSave);

    disabled = new JMenuItem("Disabled action");
    disabled.setEnabled(false);
    disabled.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            disabledClicks++;
          }
        });
    file.add(disabled);

    status = new JCheckBoxMenuItem("Show status (Y)");
    status.setSelected(false);
    status.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            statusClicks++;
          }
        });
    file.add(status);

    modeA = new JRadioButtonMenuItem("Mode A");
    modeA.setSelected(true);
    modeA.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            modeAClicks++;
          }
        });
    modeB = new JRadioButtonMenuItem("Mode B");
    modeB.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            modeBClicks++;
          }
        });
    ButtonGroup modes = new ButtonGroup();
    modes.add(modeA);
    modes.add(modeB);
    file.add(modeA);
    file.add(modeB);

    hiddenLeaf = new JMenuItem("Hidden leaf");
    hiddenLeaf.setVisible(false);
    hiddenLeaf.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            hiddenClicks++;
          }
        });
    file.add(hiddenLeaf);

    JMenu hiddenSubmenu = new JMenu("Hidden submenu");
    hiddenSubmenu.setVisible(false);
    hiddenSubItem = new JMenuItem("Hidden submenu item");
    hiddenSubItem.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            hiddenClicks++;
          }
        });
    hiddenSubmenu.add(hiddenSubItem);
    file.add(hiddenSubmenu);

    hawk = new JMenuItem("Hawk eye (Y)");
    file.add(hawk);

    leaf = new JMenuItem("Leaf command");
    leaf.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            leafClicks++;
          }
        });
    file.add(leaf);

    file.addSeparator();
    bar.add(file);

    JMenu view = new JMenu("View");
    accelerated = new JMenuItem("Accelerated command");
    accelerated.setAccelerator(
        KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK));
    accelerated.addActionListener(
        new java.awt.event.ActionListener() {
          @Override
          public void actionPerformed(ActionEvent e) {
            accelClicks++;
          }
        });
    view.add(accelerated);
    bar.add(view);

    JMenu hiddenTop = new JMenu("Hidden top");
    hiddenTop.setVisible(false);
    hiddenTopItem = new JMenuItem("Hidden top item");
    hiddenTop.add(hiddenTopItem);
    bar.add(hiddenTop);
    hiddenTopMenu = hiddenTop;
    return bar;
  }

  private static void runModelChecks(JMenuBar bar) {
    List<CommandEntry> entries = CommandIndex.collect(bar);
    assertEquals(12, entries.size(), "default collect should include hidden leaf/submenu commands only");
    assertEquals("Open", entry(entries, "Open").getTitle(), "title strips shortcut hint");
    assertEquals("File", entry(entries, "Open").getPath(), "top-level path");
    assertEquals("File \u203a Open", entry(entries, "Open").getFullPath(), "full path");
    assertEquals("O", entry(entries, "Open").getShortcut(), "extracted shortcut hint");
    assertEquals("Open an SGF file", entry(entries, "Open").getTooltip(), "tooltip");
    assertTrue(
        entry(entries, "Open").getKeywords().toString().toLowerCase().contains("sgf"),
        "inventory keyword enrichment (sgf) present");
    assertEquals("File \u203a More save", entry(entries, "Save raw game record").getPath(), "nested path");
    assertEquals(
        "Ctrl+Shift+S",
        entry(entries, "Save raw game record").getShortcut(),
        "typo Crtl normalized and shortcut extracted");
    assertEquals("Y", entry(entries, "Hawk eye").getShortcut(), "single-letter shortcut hint");
    assertEquals("Ctrl+L", entry(entries, "Accelerated command").getShortcut(), "real Swing accelerator");
    assertTrue(entry(entries, "Accelerated command").getAccelerator() != null, "accelerator exposed");
    assertEquals("Show status", entry(entries, "Show status").getTitle(), "checkbox title");

    // Disabled and dynamically-hidden items are listed, but never runnable/invoked.
    CommandEntry disabledEntry = entry(entries, "Disabled action");
    assertTrue(!disabledEntry.isEnabled() && !disabledEntry.isRunnable(), "disabled item is shown but not runnable");
    assertTrue(!disabledEntry.invoke() && disabledClicks == 0, "disabled invoke is skipped");
    CommandEntry hiddenLeafEntry = entry(entries, "Hidden leaf");
    assertTrue(!hiddenLeafEntry.isRunnable(), "hidden leaf not runnable");
    assertTrue(!hiddenLeafEntry.invoke() && hiddenClicks == 0, "hidden leaf invoke is skipped");
    CommandEntry hiddenSubEntry = entry(entries, "Hidden submenu item");
    assertTrue(!hiddenSubEntry.isRunnable(), "hidden submenu child not runnable");
    assertTrue(!hiddenSubEntry.invoke() && hiddenClicks == 0, "hidden submenu child invoke is skipped");
    assertTrue(findByTitle(entries, "Hidden top item") == null, "hidden top-level menu excluded by default");

    List<CommandEntry> withHiddenTop = CommandIndex.collect(bar, true);
    assertEquals(13, withHiddenTop.size(), "includeHiddenTopLevelMenus adds hidden top item");
    CommandEntry hiddenTopEntry = entry(withHiddenTop, "Hidden top item");
    assertTrue(!hiddenTopEntry.isRunnable() && !hiddenTopEntry.invoke(), "hidden top item is never runnable");

    // Plain, check and radio items run via the original doClick(0).
    assertTrue(entry(entries, "Leaf command").invoke() && leafClicks == 1, "plain item doClick");
    assertTrue(entry(entries, "Accelerated command").invoke() && accelClicks == 1, "accelerator item doClick");

    CommandEntry statusEntry = entry(entries, "Show status");
    assertTrue(statusEntry.isCheckItem() && !statusEntry.isRadioItem(), "checkbox detected");
    assertTrue(!statusEntry.isSelected(), "checkbox initial state");
    assertTrue(statusEntry.invoke() && statusClicks == 1, "checkbox doClick fires listener");
    assertTrue(status.isSelected() && statusEntry.isSelected(), "checkbox state toggled by doClick");

    CommandEntry modeBEntry = entry(entries, "Mode B");
    assertTrue(modeBEntry.isRadioItem(), "radio detected");
    assertTrue(modeA.isSelected() && !modeB.isSelected(), "radio initial state");
    assertTrue(modeBEntry.invoke() && modeBClicks == 1, "radio doClick fires listener");
    assertTrue(modeB.isSelected() && !modeA.isSelected(), "radio group selection changed by doClick");

    // Search ranking and features.
    assertEquals("Open", first(CommandIndex.search(entries, "open")).getTitle(), "exact title wins");
    assertEquals("Open", first(CommandIndex.search(entries, "OPEN")).getTitle(), "case insensitive");
    assertEquals("Save", first(CommandIndex.search(entries, "ctrl+s")).getTitle(), "shortcut exact ranks first");
    assertEquals(
        "Save raw game record",
        first(CommandIndex.search(entries, "ctrl+shift+s")).getTitle(),
        "longer shortcut exact ranks first");
    assertEquals(
        "Accelerated command",
        first(CommandIndex.search(entries, "ctrl+l")).getTitle(),
        "Swing accelerator searchable");
    assertEquals(
        "Save raw game record",
        first(CommandIndex.search(entries, "more raw")).getTitle(),
        "multi-token search spans path + title");
    assertEquals("Mode B", first(CommandIndex.search(entries, "mode b")).getTitle(), "tokens + title");
    assertEquals("Hawk eye", first(CommandIndex.search(entries, "blunder")).getTitle(), "curated keyword");
    List<CommandEntry> hiddenResults = CommandIndex.search(entries, "hidden");
    assertEquals(2, hiddenResults.size(), "hidden items searchable");
    for (CommandEntry hiddenResult : hiddenResults) {
      assertTrue(!hiddenResult.isRunnable(), "hidden search results are not runnable");
    }
    assertTrue(CommandIndex.search(entries, "zzzzzz").isEmpty(), "no-match query is empty");
    assertEquals(entries.size(), CommandIndex.search(entries, "").size(), "blank query returns all");
    assertEquals(entries.size(), CommandIndex.search(entries, "   ").size(), "whitespace query returns all");
    assertTrue(first(CommandIndex.search(entries, "status")).getTitle().equals("Show status"), "status search");
  }

  private static void runUiChecks(JMenuBar bar) {
    JFrame frame = new JFrame("CommandPaletteSmoke");
    frame.setJMenuBar(bar);
    frame.setSize(900, 700);
    frame.setVisible(true);
    try {
      CommandPalette.install(frame, bar);
      assertTrue(CommandPalette.isInstalled(frame), "install reports installed");
      JRootPane root = frame.getRootPane();
      Object showKey =
          root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(CommandPalette.SHOW_SHORTCUT);
      assertTrue(showKey != null, "Ctrl+K bound on root pane");
      Action showAction = root.getActionMap().get(showKey);
      assertTrue(showAction != null, "Ctrl+K action present");

      // Ctrl+K action opens the palette.
      showAction.actionPerformed(new ActionEvent(root, ActionEvent.ACTION_PERFORMED, "ctrl-k"));
      JDialog dialog = visiblePalette();
      assertTrue(dialog != null && dialog.isShowing(), "palette visible after Ctrl+K action");
      JTextField search = findFirst(dialog, JTextField.class);
      assertTrue(search != null, "search field present");

      // Live filtering + Enter runs the first match and closes.
      search.setText("open");
      JList<?> results = findFirst(dialog, JList.class);
      assertTrue(results != null && results.getModel().getSize() > 0, "search results populated");
      assertEquals("Open", ((CommandEntry) results.getModel().getElementAt(0)).getTitle(), "best match first");
      invokeDialogAction(dialog, KeyEvent.VK_ENTER, 0);
      assertEquals(1, openClicks, "Enter invoked the original Open item once");
      assertTrue(!dialog.isShowing(), "palette closed after invocation");

      // Checkbox through the UI: state was true after the model check; UI run toggles it back.
      JDialog second = CommandPalette.showPalette(frame, bar);
      assertTrue(second.isShowing(), "showPalette returns a visible dialog");
      JTextField secondSearch = findFirst(second, JTextField.class);
      secondSearch.setText("status");
      invokeDialogAction(second, KeyEvent.VK_ENTER, 0);
      assertEquals(2, statusClicks, "Enter ran Show status again");
      assertTrue(!status.isSelected(), "checkbox toggled back via palette");
      assertTrue(!second.isShowing(), "dialog closed after checkbox run");

      // Radio: Mode A becomes selected again; B deselected.
      JDialog third = CommandPalette.showPalette(frame, bar);
      findFirst(third, JTextField.class).setText("mode a");
      invokeDialogAction(third, KeyEvent.VK_ENTER, 0);
      assertEquals(1, modeAClicks, "radio A invoked");
      assertTrue(modeA.isSelected() && !modeB.isSelected(), "radio group restored to A");
      assertTrue(!third.isShowing(), "dialog closed after radio run");

      // Disabled row: shown, Enter is a no-op, Escape closes.
      JDialog fourth = CommandPalette.showPalette(frame, bar);
      findFirst(fourth, JTextField.class).setText("disabled");
      JList<?> disabledResults = findFirst(fourth, JList.class);
      assertTrue(disabledResults != null && disabledResults.getModel().getSize() == 1, "disabled item shown");
      invokeDialogAction(fourth, KeyEvent.VK_ENTER, 0);
      assertEquals(0, disabledClicks, "disabled row did not run");
      assertTrue(fourth.isShowing(), "palette stays open after blocked disabled Enter");
      invokeDialogAction(fourth, KeyEvent.VK_ESCAPE, 0);
      assertTrue(!fourth.isShowing(), "Escape closes the palette");

      // Empty state replaces the list; typing a valid query restores it.
      JDialog fifth = CommandPalette.showPalette(frame, bar);
      JTextField fifthSearch = findFirst(fifth, JTextField.class);
      fifthSearch.setText("zzzzzz");
      assertTrue(findFirst(fifth, JList.class) == null, "empty state shows instead of the list");
      fifthSearch.setText("open");
      assertTrue(findFirst(fifth, JList.class) != null, "list restored after a matching query");
      fifthSearch.setText("");
      JList<?> allResults = findFirst(fifth, JList.class);
      assertTrue(allResults != null && allResults.getModel().getSize() == 12, "blank query lists all entries");
      assertEquals("Open", ((CommandEntry) allResults.getModel().getElementAt(0)).getTitle(), "menu order on blank query");
      assertEquals(0, allResults.getSelectedIndex(), "first runnable initially selected");

      // Arrow navigation (root-pane actions) moves selection with wrap-around.
      invokeDialogAction(fifth, KeyEvent.VK_DOWN, 0);
      assertEquals(1, allResults.getSelectedIndex(), "Down moves selection");
      invokeDialogAction(fifth, KeyEvent.VK_UP, 0);
      assertEquals(0, allResults.getSelectedIndex(), "Up moves selection back");
      invokeDialogAction(fifth, KeyEvent.VK_ESCAPE, 0);
      assertTrue(!fifth.isShowing(), "Escape closes after navigation");

      CommandPalette.uninstall(frame);
      assertTrue(!CommandPalette.isInstalled(frame), "uninstall removes binding");
    } finally {
      frame.dispose();
    }
  }

  private static void invokeDialogAction(JDialog dialog, int keyCode, int modifiers) {
    KeyStroke stroke = KeyStroke.getKeyStroke(keyCode, modifiers);
    JRootPane root = dialog.getRootPane();
    Object key = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(stroke);
    assertTrue(key != null, "action binding missing for keyCode " + keyCode);
    Action action = root.getActionMap().get(key);
    assertTrue(action != null, "action missing for keyCode " + keyCode);
    action.actionPerformed(new ActionEvent(dialog, ActionEvent.ACTION_PERFORMED, "smoke"));
  }

  private static JDialog visiblePalette() {
    for (Window window : Window.getWindows()) {
      if (window instanceof JDialog
          && window.isShowing()
          && "Command Palette".equals(((JDialog) window).getTitle())) {
        return (JDialog) window;
      }
    }
    return null;
  }

  private static <T> T findFirst(Component root, Class<T> type) {
    if (root == null) return null;
    if (type.isInstance(root)) return type.cast(root);
    if (root instanceof Container) {
      for (Component child : ((Container) root).getComponents()) {
        T found = findFirst(child, type);
        if (found != null) return found;
      }
    }
    return null;
  }

  private static CommandEntry first(List<CommandEntry> entries) {
    assertTrue(entries != null && !entries.isEmpty(), "expected at least one search result");
    return entries.get(0);
  }

  private static CommandEntry entry(List<CommandEntry> entries, String title) {
    CommandEntry found = findByTitle(entries, title);
    if (found == null) throw new AssertionError("missing entry: " + title);
    return found;
  }

  private static CommandEntry findByTitle(List<CommandEntry> entries, String title) {
    for (CommandEntry entry : entries) {
      if (title.equals(entry.getTitle())) return entry;
    }
    return null;
  }

  private static void assertTrue(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  private static void assertEquals(Object expected, Object actual, String message) {
    if (expected == null ? actual != null : !expected.equals(actual)) {
      throw new AssertionError(message + " (expected " + expected + ", got " + actual + ")");
    }
  }

  private static void assertEquals(int expected, int actual, String message) {
    if (expected != actual) {
      throw new AssertionError(message + " (expected " + expected + ", got " + actual + ")");
    }
  }
}
