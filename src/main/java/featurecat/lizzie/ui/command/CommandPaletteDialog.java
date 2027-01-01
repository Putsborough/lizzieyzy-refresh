package featurecat.lizzie.ui.command;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.WindowFocusListener;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.RootPaneContainer;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * The swing overlay itself: a dark Jade/Studio glass card with a borderless search field, a
 * keyboard-driven result list and a footer that shows the selected command's tooltip/path.
 * Package-private; the public entry point is {@link CommandPalette}.
 */
final class CommandPaletteDialog extends JDialog {
  private static final long serialVersionUID = 1L;

  static final int ROW_HEIGHT = 56;
  private static final int SHADOW = 10;
  private static final int CARD_ARC = 22;
  private static final long FOCUS_LOSS_GRACE_MILLIS = 220L;

  private static final String ACTION_NEXT = "lizzie.commandPalette.next";
  private static final String ACTION_PREVIOUS = "lizzie.commandPalette.previous";
  private static final String ACTION_PAGE_DOWN = "lizzie.commandPalette.pageDown";
  private static final String ACTION_PAGE_UP = "lizzie.commandPalette.pageUp";
  private static final String ACTION_ACTIVATE = "lizzie.commandPalette.activate";
  private static final String ACTION_CLOSE = "lizzie.commandPalette.close";

  private static final String HINT_LINE =
      "\u2191\u2193  Navigate      Enter  Run      Esc  Close";

  private final Window ownerWindow;
  private final JMenuBar menuBar;
  private final Component previousFocus;
  private final boolean translucent;
  private final long openedAt;

  private final Font titleFont;
  private final Font pathFont;
  private final Font shortcutFont;
  private final Font detailFont;
  private final Font hintFont;

  private final PaletteRoot root;
  private final SearchField searchField;
  private final DefaultListModel<CommandEntry> listModel = new DefaultListModel<CommandEntry>();
  private final JList<CommandEntry> list;
  private final JScrollPane scrollPane;
  private final JPanel emptyPanel;
  private final FooterPanel footer;
  private JRootPane glassRoot;
  private Component previousGlassPane;
  private JComponent clickCatcher;

  private final Action nextAction;
  private final Action previousAction;
  private final Action pageDownAction;
  private final Action pageUpAction;
  private final Action activateAction;
  private final Action closeAction;

  private List<CommandEntry> entries = Collections.emptyList();
  private List<CommandEntry> hits = Collections.emptyList();
  private int selectedIndex = -1;

  private boolean gainedFocus;
  private boolean focusRestored;

  CommandPaletteDialog(Window owner, JMenuBar menuBar, Component previousFocus) {
    super(owner, Dialog.ModalityType.MODELESS);
    this.ownerWindow = owner;
    this.menuBar = menuBar;
    this.previousFocus = previousFocus;
    this.openedAt = System.currentTimeMillis();

    setTitle("Command Palette");
    setUndecorated(true);
    setResizable(false);
    setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
    boolean canBeTranslucent = false;
    try {
      GraphicsDevice device =
          GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
      canBeTranslucent =
          device.isWindowTranslucencySupported(
              GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
    } catch (Throwable ignored) {
      canBeTranslucent = false;
    }
    boolean useTranslucent = false;
    if (canBeTranslucent) {
      try {
        setBackground(new Color(0, 0, 0, 0));
        useTranslucent = true;
      } catch (Throwable ignored) {
        setBackground(CommandPaletteTheme.BG_OUTER);
      }
    } else {
      setBackground(CommandPaletteTheme.BG_OUTER);
    }
    this.translucent = useTranslucent;

    Font baseFont = UIManager.getFont("Label.font");
    if (baseFont == null) baseFont = new Font(Font.DIALOG, Font.PLAIN, 13);
    titleFont = baseFont.deriveFont(Font.PLAIN, 15f);
    pathFont = baseFont.deriveFont(Font.PLAIN, 11.5f);
    shortcutFont = new Font(Font.MONOSPACED, Font.BOLD, 11);
    detailFont = baseFont.deriveFont(Font.PLAIN, 12f);
    hintFont = baseFont.deriveFont(Font.PLAIN, 11.5f);

    nextAction = new SimpleAction(ACTION_NEXT) { @Override public void run() { moveSelection(1); } };
    previousAction =
        new SimpleAction(ACTION_PREVIOUS) { @Override public void run() { moveSelection(-1); } };
    pageDownAction =
        new SimpleAction(ACTION_PAGE_DOWN) { @Override public void run() { movePage(1); } };
    pageUpAction =
        new SimpleAction(ACTION_PAGE_UP) { @Override public void run() { movePage(-1); } };
    activateAction =
        new SimpleAction(ACTION_ACTIVATE) { @Override public void run() { runSelected(); } };
    closeAction =
        new SimpleAction(ACTION_CLOSE) { @Override public void run() { closePalette(true); } };

    searchField = new SearchField(titleFont.deriveFont(Font.PLAIN, 18f));
    searchField.getAccessibleContext().setAccessibleName("Search commands");
    searchField.getDocument().addDocumentListener(
        new DocumentListener() {
          @Override
          public void insertUpdate(DocumentEvent e) {
            applyQuery(searchField.getText());
          }

          @Override
          public void removeUpdate(DocumentEvent e) {
            applyQuery(searchField.getText());
          }

          @Override
          public void changedUpdate(DocumentEvent e) {
            applyQuery(searchField.getText());
          }
        });

    list = new JList<CommandEntry>(listModel);
    list.setOpaque(false);
    list.setFocusable(false);
    list.setRequestFocusEnabled(false);
    list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    list.setFixedCellHeight(ROW_HEIGHT);
    list.setCellRenderer(new RowRenderer());
    list.setBorder(new EmptyBorder(0, 0, 0, 0));
    list.getAccessibleContext().setAccessibleName("Commands");
    list.getAccessibleContext().setAccessibleDescription("Matching menu commands");

    scrollPane =
        new JScrollPane(
            list,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    scrollPane.setOpaque(false);
    scrollPane.setBorder(new EmptyBorder(0, 0, 0, 0));
    scrollPane.getViewport().setOpaque(false);
    scrollPane.getVerticalScrollBar().setUI(new PaletteScrollBarUI());
    scrollPane.getVerticalScrollBar().setOpaque(false);
    scrollPane.getVerticalScrollBar().setFocusable(false);
    scrollPane.getVerticalScrollBar().setUnitIncrement(ROW_HEIGHT);
    scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
    scrollPane.getHorizontalScrollBar().setFocusable(false);

    emptyPanel = createEmptyPanel();
    footer = new FooterPanel();

    root = new PaletteRoot();
    root.setOpaque(false);
    root.setBorder(
        new EmptyBorder(SHADOW + 14, SHADOW + 18, SHADOW + 10, SHADOW + 18));
    JPanel searchWrap = new JPanel(new BorderLayout());
    searchWrap.setOpaque(false);
    searchWrap.setBorder(new EmptyBorder(0, 0, 10, 0));
    searchWrap.add(searchField, BorderLayout.CENTER);
    root.add(searchWrap, BorderLayout.NORTH);
    root.add(scrollPane, BorderLayout.CENTER);
    root.add(footer, BorderLayout.SOUTH);
    setContentPane(root);
    try {
      getRootPane().setOpaque(false);
      getLayeredPane().setOpaque(false);
    } catch (Throwable ignored) {
      // opaque fallback is fine
    }

    installKeyBindings();
    installMouseHandlers();
    installWindowHandlers();
    configureGeometry();

    syncMenuStates(menuBar);
    entries = CommandIndex.collect(menuBar);
    applyQuery("");
  }

  /** Shows the modaless window and focuses the search field. */
  void open() {
    installClickCatcher();
    setVisible(true);
    SwingUtilities.invokeLater(
        new Runnable() {
          @Override
          public void run() {
            focusSearch();
          }
        });
  }

  void focusSearch() {
    searchField.requestFocusInWindow();
  }

  /** Rebuilds the index from the live menu bar. Useful if integration keeps one palette alive. */
  void reloadIndex() {
    syncMenuStates(menuBar);
    entries = CommandIndex.collect(menuBar);
    applyQuery(searchField.getText());
  }

  /**
   * The original Menu syncs many check-item states and conditional visibility inside its
   * {@code MenuListener.menuSelected} callbacks (e.g. View toggles, Edit's undo-delete visibility).
   * Since a palette never opens the real popup menus, ask those listeners to refresh their UI
   * state before indexing, exactly as selecting the menu would. All calls are isolated so a
   * listener that depends on app state cannot stop the palette from opening. No original source
   * is changed and no menu action is fired.
   */
  private static void syncMenuStates(JMenuBar menuBar) {
    if (menuBar == null) return;
    for (int i = 0; i < menuBar.getMenuCount(); i++) {
      JMenu menu = menuBar.getMenu(i);
      if (menu == null || !menu.isVisible()) continue;
      MenuListener[] listeners = menu.getMenuListeners();
      if (listeners == null) continue;
      for (MenuListener listener : listeners) {
        try {
          listener.menuSelected(new MenuEvent(menu));
        } catch (Throwable ignored) {
          // State sync is best-effort; the palette still opens with the items as they are.
        }
      }
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Search / selection
  // ---------------------------------------------------------------------------------------------

  private void applyQuery(String query) {
    List<CommandEntry> newHits = CommandIndex.search(entries, query);
    hits = newHits;
    listModel.clear();
    for (CommandEntry hit : hits) listModel.addElement(hit);

    if (hits.isEmpty()) {
      selectedIndex = -1;
      list.clearSelection();
      if (scrollPane.getViewport().getView() != emptyPanel) {
        scrollPane.setViewportView(emptyPanel);
      }
    } else {
      if (scrollPane.getViewport().getView() != list) {
        scrollPane.setViewportView(list);
      }
      int initial = firstRunnableIndex(hits);
      selectIndex(initial >= 0 ? initial : 0, true);
    }
    updateFooter();
    list.repaint();
    scrollPane.revalidate();
  }

  private int firstRunnableIndex(List<CommandEntry> candidates) {
    for (int i = 0; i < candidates.size(); i++) {
      if (candidates.get(i).isRunnable()) return i;
    }
    return -1;
  }

  private void selectIndex(int index, boolean scroll) {
    if (hits.isEmpty()) {
      selectedIndex = -1;
      list.clearSelection();
      updateFooter();
      return;
    }
    int clamped = Math.max(0, Math.min(index, hits.size() - 1));
    selectedIndex = clamped;
    list.setSelectedIndex(clamped);
    if (scroll) list.ensureIndexIsVisible(clamped);
    updateFooter();
  }

  private void moveSelection(int delta) {
    int size = hits.size();
    if (size == 0) return;
    int next;
    if (selectedIndex < 0) {
      next = delta >= 0 ? 0 : size - 1;
    } else {
      next = (selectedIndex + delta) % size;
      if (next < 0) next += size;
    }
    selectIndex(next, true);
  }

  private void movePage(int direction) {
    if (hits.isEmpty()) return;
    int visible = Math.max(2, list.getVisibleRect().height / ROW_HEIGHT - 1);
    int base = selectedIndex < 0 ? 0 : selectedIndex;
    int next = base + direction * visible;
    if (next < 0) next = 0;
    if (next >= hits.size()) next = hits.size() - 1;
    selectIndex(next, true);
  }

  private CommandEntry selectedEntry() {
    if (selectedIndex < 0 || selectedIndex >= hits.size()) return null;
    return hits.get(selectedIndex);
  }

  private void updateFooter() {
    CommandEntry selected = selectedEntry();
    String detail;
    boolean unavailable = false;
    if (selected == null) {
      detail = hits.isEmpty() ? "No commands match this search." : "";
    } else {
      unavailable = !selected.isRunnable();
      String tooltip = selected.getTooltip();
      detail = tooltip != null && !tooltip.isEmpty() ? tooltip : selected.getFullPath();
      if (unavailable) detail = "Unavailable in the current state  \u00b7  " + detail;
    }
    String count;
    if (hits.size() == entries.size()) count = entries.size() + " commands";
    else count = hits.size() + " of " + entries.size() + " commands";
    footer.setContent(detail, unavailable, count);
  }

  /**
   * Runs the selected command. The palette is hidden, focus is returned to the previous component
   * and the original item's {@code doClick(0)} runs synchronously on the EDT. Disabled/hidden
   * entries never fire.
   */
  void runSelected() {
    CommandEntry selected = selectedEntry();
    if (selected == null) return;
    if (!selected.isRunnable()) {
      updateFooter();
      return;
    }
    dispose();
    restoreFocusIfNeeded();
    selected.invoke();
  }

  void closePalette(boolean restoreFocus) {
    if (isDisplayable() || isShowing()) {
      dispose();
    }
    removeClickCatcher();
    if (restoreFocus) restoreFocusIfNeeded();
  }

  /**
   * While the palette is open, cover the owner's content with a transparent click-catcher so a
   * click outside the palette dismisses it without falling through to the Go board (which would
   * otherwise place a stone). The original glass pane is restored on every close path.
   */
  private void installClickCatcher() {
    if (!(ownerWindow instanceof RootPaneContainer)) return;
    final JRootPane ownerRoot = ((RootPaneContainer) ownerWindow).getRootPane();
    if (ownerRoot == null) return;
    glassRoot = ownerRoot;
    previousGlassPane = ownerRoot.getGlassPane();
    clickCatcher =
        new JComponent() {
          private static final long serialVersionUID = 1L;
        };
    clickCatcher.setOpaque(false);
    clickCatcher.setFocusable(false);
    clickCatcher.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mousePressed(MouseEvent e) {
            closePalette(true);
          }
        });
    ownerRoot.setGlassPane(clickCatcher);
    clickCatcher.setVisible(true);
  }

  private void removeClickCatcher() {
    if (glassRoot == null) return;
    JRootPane root = glassRoot;
    Component previous = previousGlassPane;
    JComponent catcher = clickCatcher;
    glassRoot = null;
    previousGlassPane = null;
    clickCatcher = null;
    if (catcher != null) catcher.setVisible(false);
    if (previous != null) root.setGlassPane(previous);
  }

  private void restoreFocusIfNeeded() {
    if (focusRestored) return;
    focusRestored = true;
    if (previousFocus != null && previousFocus.isShowing()) {
      previousFocus.requestFocusInWindow();
      return;
    }
    if (ownerWindow != null && ownerWindow.isShowing()) {
      ownerWindow.requestFocusInWindow();
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Wiring
  // ---------------------------------------------------------------------------------------------

  private void installKeyBindings() {
    JRootPane rootPane = getRootPane();
    InputMap rootKeys = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
    ActionMap rootActions = rootPane.getActionMap();
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), ACTION_NEXT, nextAction);
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), ACTION_PREVIOUS, previousAction);
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, 0), ACTION_PAGE_DOWN, pageDownAction);
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, 0), ACTION_PAGE_UP, pageUpAction);
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), ACTION_ACTIVATE, activateAction);
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), ACTION_CLOSE, closeAction);
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_N, java.awt.event.InputEvent.CTRL_DOWN_MASK), "lizzie.commandPalette.next2", nextAction);
    bind(rootKeys, rootActions, KeyStroke.getKeyStroke(KeyEvent.VK_P, java.awt.event.InputEvent.CTRL_DOWN_MASK), "lizzie.commandPalette.previous2", previousAction);

    InputMap fieldKeys = searchField.getInputMap(JComponent.WHEN_FOCUSED);
    ActionMap fieldActions = searchField.getActionMap();
    bind(fieldKeys, fieldActions, KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), ACTION_NEXT, nextAction);
    bind(fieldKeys, fieldActions, KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), ACTION_PREVIOUS, previousAction);
    bind(fieldKeys, fieldActions, KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, 0), ACTION_PAGE_DOWN, pageDownAction);
    bind(fieldKeys, fieldActions, KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, 0), ACTION_PAGE_UP, pageUpAction);
    bind(fieldKeys, fieldActions, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), ACTION_ACTIVATE, activateAction);
    bind(fieldKeys, fieldActions, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), ACTION_CLOSE, closeAction);
  }

  private static void bind(InputMap inputMap, ActionMap actionMap, KeyStroke stroke, String name, Action action) {
    inputMap.put(stroke, name);
    actionMap.put(name, action);
  }

  private void installMouseHandlers() {
    list.addMouseMotionListener(
        new MouseMotionAdapter() {
          @Override
          public void mouseMoved(MouseEvent e) {
            int index = indexAt(e);
            if (index >= 0 && index != selectedIndex) selectIndex(index, false);
          }
        });
    list.addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseReleased(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e)) return;
            int index = indexAt(e);
            if (index < 0) return;
            if (index != selectedIndex) selectIndex(index, false);
            runSelected();
          }
        });
  }

  private int indexAt(MouseEvent e) {
    int index = list.locationToIndex(e.getPoint());
    if (index < 0 || index >= hits.size()) return -1;
    Rectangle bounds = list.getCellBounds(index, index);
    if (bounds == null || !bounds.contains(e.getPoint())) return -1;
    return index;
  }

  private void installWindowHandlers() {
    addWindowListener(
        new WindowAdapter() {
          @Override
          public void windowOpened(WindowEvent e) {
            SwingUtilities.invokeLater(
                new Runnable() {
                  @Override
                  public void run() {
                    focusSearch();
                  }
                });
          }

          @Override
          public void windowClosing(WindowEvent e) {
            closePalette(true);
          }

          @Override
          public void windowClosed(WindowEvent e) {
            removeClickCatcher();
            restoreFocusIfNeeded();
            CommandPalette.dialogClosed(CommandPaletteDialog.this);
          }
        });
    addWindowFocusListener(
        new WindowFocusListener() {
          @Override
          public void windowGainedFocus(WindowEvent e) {
            gainedFocus = true;
          }

          @Override
          public void windowLostFocus(WindowEvent e) {
            if (!gainedFocus || !isShowing()) return;
            if (System.currentTimeMillis() - openedAt < FOCUS_LOSS_GRACE_MILLIS) return;
            SwingUtilities.invokeLater(
                new Runnable() {
                  @Override
                  public void run() {
                    if (isShowing() && !isFocused()) closePalette(true);
                  }
                });
          }
        });
  }

  private void configureGeometry() {
    Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
    boolean showOverOwner = ownerWindow != null && ownerWindow.isShowing();
    int refW = showOverOwner ? ownerWindow.getWidth() : screen.width;
    int refH = showOverOwner ? ownerWindow.getHeight() : screen.height;
    int cardW = clamp((int) Math.round(refW * 0.60), 620, 860);
    int cardH = clamp((int) Math.round(refH * 0.66), 380, 580);
    int dialogW = cardW + 2 * SHADOW;
    int dialogH = cardH + 2 * SHADOW;
    int x;
    int y;
    if (showOverOwner) {
      x = ownerWindow.getX() + (ownerWindow.getWidth() - dialogW) / 2;
      y = ownerWindow.getY() + Math.max(32, (ownerWindow.getHeight() - dialogH) / 3);
    } else {
      x = screen.x + (screen.width - dialogW) / 2;
      y = screen.y + (screen.height - dialogH) / 2;
    }
    int margin = 8;
    if (x < screen.x + margin) x = screen.x + margin;
    if (y < screen.y + margin) y = screen.y + margin;
    if (x + dialogW > screen.x + screen.width - margin) {
      x = screen.x + screen.width - dialogW - margin;
    }
    if (y + dialogH > screen.y + screen.height - margin) {
      y = screen.y + screen.height - dialogH - margin;
    }
    setBounds(x, y, dialogW, dialogH);
  }

  private static int clamp(int value, int min, int max) {
    if (value < min) return min;
    if (value > max) return max;
    return value;
  }

  JTextField searchField() {
    return searchField;
  }

  boolean isOwnedBy(Window window) {
    return ownerWindow == window;
  }

  JList<CommandEntry> resultsList() {
    return list;
  }

  List<CommandEntry> hits() {
    return Collections.unmodifiableList(hits);
  }

  int selectedIndex() {
    return selectedIndex;
  }

  // ---------------------------------------------------------------------------------------------
  // UI components
  // ---------------------------------------------------------------------------------------------

  private JPanel createEmptyPanel() {
    JPanel wrap = new JPanel(new java.awt.GridBagLayout());
    wrap.setOpaque(false);
    JPanel box = new JPanel();
    box.setOpaque(false);
    box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
    JLabel title = new JLabel("No matching commands");
    title.setFont(titleFont);
    title.setForeground(CommandPaletteTheme.TEXT);
    title.setAlignmentX(Component.CENTER_ALIGNMENT);
    JLabel hint = new JLabel("Try a menu name, keyword or shortcut (e.g. \"hawk eye\", \"Ctrl+S\").");
    hint.setFont(detailFont);
    hint.setForeground(CommandPaletteTheme.MUTED);
    hint.setAlignmentX(Component.CENTER_ALIGNMENT);
    box.add(title);
    box.add(Box.createVerticalStrut(8));
    box.add(hint);
    wrap.add(box);
    return wrap;
  }

  private abstract class SimpleAction extends AbstractAction {
    private static final long serialVersionUID = 1L;

    SimpleAction(String name) {
      putValue(Action.NAME, name);
    }

    @Override
    public void actionPerformed(java.awt.event.ActionEvent e) {
      run();
    }

    abstract void run();
  }

  /** Root glass card. Also draws the soft shadow around the card when translucency is available. */
  private final class PaletteRoot extends JPanel {
    private static final long serialVersionUID = 1L;

    PaletteRoot() {
      super(new BorderLayout());
      setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
      int w = getWidth();
      int h = getHeight();
      if (w <= 2 * SHADOW || h <= 2 * SHADOW) return;
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g2.setRenderingHint(
          RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

      if (translucent) {
        for (int i = SHADOW; i >= 1; i--) {
          int alpha = 5 + (SHADOW - i) * 2;
          g2.setColor(new Color(0, 0, 0, Math.min(60, alpha)));
          RoundRectangle2D.Float layer =
              new RoundRectangle2D.Float(
                  SHADOW - i,
                  SHADOW - i + 2,
                  w - 2 * (SHADOW - i),
                  h - 2 * (SHADOW - i),
                  CARD_ARC + 2 * i,
                  CARD_ARC + 2 * i);
          g2.fill(layer);
        }
      } else {
        g2.setColor(CommandPaletteTheme.BG_OUTER);
        g2.fillRect(0, 0, w, h);
      }

      RoundRectangle2D.Float card =
          new RoundRectangle2D.Float(
              SHADOW, SHADOW, w - 2 * SHADOW, h - 2 * SHADOW, CARD_ARC, CARD_ARC);
      g2.setPaint(
          new GradientPaint(
              0, SHADOW, CommandPaletteTheme.BG_TOP, 0, h - SHADOW, CommandPaletteTheme.BG_BOTTOM));
      g2.fill(card);

      Shape oldClip = g2.getClip();
      g2.clip(card);
      try {
        float radius = Math.max(40f, w * 0.62f);
        RadialGradientPaint glow =
            new RadialGradientPaint(
                w * 0.74f,
                SHADOW + 4f,
                radius,
                new float[] {0f, 1f},
                new Color[] {
                  new Color(43, 181, 165, 42), new Color(43, 181, 165, 0)
                });
        g2.setPaint(glow);
        g2.fillRect(SHADOW, SHADOW, w - 2 * SHADOW, h - 2 * SHADOW);
      } catch (Throwable ignored) {
        // glow is purely decorative
      }
      g2.setClip(oldClip);

      g2.setColor(CommandPaletteTheme.BORDER);
      g2.setStroke(new BasicStroke(1f));
      g2.draw(card);
      g2.setColor(CommandPaletteTheme.alpha(CommandPaletteTheme.BORDER_TOP, 160));
      g2.draw(
          new RoundRectangle2D.Float(
              SHADOW + 1,
              SHADOW + 1,
              w - 2 * SHADOW - 2,
              h - 2 * SHADOW - 2,
              CARD_ARC - 2,
              CARD_ARC - 2));
      g2.dispose();
    }
  }

  /** Borderless search input with a hand-drawn magnifier, focus ring and placeholder. */
  private static final class SearchField extends JTextField {
    private static final long serialVersionUID = 1L;
    private final String placeholder;

    SearchField(Font font) {
      super();
      this.placeholder = "Search commands, menu paths, shortcuts...";
      setOpaque(false);
      setBorder(BorderFactory.createEmptyBorder());
      setMargin(new Insets(0, 38, 0, 14));
      setFont(font);
      setForeground(CommandPaletteTheme.TEXT);
      setCaretColor(CommandPaletteTheme.ACCENT_BRIGHT);
      setSelectionColor(new Color(43, 181, 165, 110));
      setSelectedTextColor(CommandPaletteTheme.TEXT_STRONG);
      setPreferredSize(new Dimension(100, 46));
      addFocusListener(
          new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
              repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
              repaint();
            }
          });
    }

    @Override
    protected void paintComponent(Graphics g) {
      int w = getWidth();
      int h = getHeight();
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      RoundRectangle2D.Float shape =
          new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 12f, 12f);
      g2.setColor(CommandPaletteTheme.INPUT_BG);
      g2.fill(shape);
      g2.setColor(hasFocus() ? CommandPaletteTheme.ACCENT : CommandPaletteTheme.INPUT_BORDER);
      g2.setStroke(new BasicStroke(hasFocus() ? 1.5f : 1f));
      g2.draw(shape);

      int cx = 17;
      int cy = h / 2;
      g2.setColor(hasFocus() ? CommandPaletteTheme.ACCENT : CommandPaletteTheme.MUTED);
      g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      g2.drawOval(cx - 6, cy - 7, 11, 11);
      g2.drawLine(cx + 4, cy + 3, cx + 9, cy + 8);

      String text = getText();
      if (text == null || text.isEmpty()) {
        g2.setFont(getFont());
        FontMetrics metrics = g2.getFontMetrics();
        int baseline = (h - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(CommandPaletteTheme.INPUT_PLACEHOLDER);
        g2.drawString(placeholder, 38, baseline);
      }
      g2.dispose();
      super.paintComponent(g);
    }
  }

  private final class FooterPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private String detail = "";
    private String count = "";
    private boolean unavailable;

    FooterPanel() {
      setOpaque(false);
      setPreferredSize(new Dimension(100, 50));
    }

    void setContent(String detail, boolean unavailable, String count) {
      this.detail = detail == null ? "" : detail;
      this.unavailable = unavailable;
      this.count = count == null ? "" : count;
      repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
      int w = getWidth();
      int h = getHeight();
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2.setColor(CommandPaletteTheme.FOOTER_SEPARATOR);
      g2.drawLine(2, 1, w - 2, 1);

      g2.setFont(detailFont);
      FontMetrics dm = g2.getFontMetrics();
      g2.setColor(
          unavailable ? CommandPaletteTheme.UNAVAILABLE : CommandPaletteTheme.MUTED);
      g2.drawString(ellipsize(detail, dm, w - 8), 3, 20);

      g2.setFont(hintFont);
      FontMetrics hm = g2.getFontMetrics();
      g2.setColor(CommandPaletteTheme.MUTED_SOFT);
      g2.drawString(HINT_LINE, 3, h - 9);
      if (count != null && !count.isEmpty()) {
        int countWidth = hm.stringWidth(count);
        g2.drawString(count, Math.max(3, w - 3 - countWidth), h - 9);
      }
      g2.dispose();
    }
  }

  /** Custom row: selection pill, check/radio state, title, breadcrumb path and shortcut badge. */
  private final class RowRenderer extends JPanel implements ListCellRenderer<CommandEntry> {
    private static final long serialVersionUID = 1L;
    private CommandEntry entry;
    private boolean selected;

    RowRenderer() {
      setOpaque(false);
    }

    @Override
    public Component getListCellRendererComponent(
        JList<? extends CommandEntry> list,
        CommandEntry value,
        int index,
        boolean isSelected,
        boolean cellHasFocus) {
      this.entry = value;
      this.selected = isSelected;
      return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
      if (entry == null) return;
      int w = getWidth();
      int h = getHeight();
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      boolean runnable = entry.isRunnable();

      if (selected) {
        RoundRectangle2D.Float pill =
            new RoundRectangle2D.Float(4, 3, w - 8, h - 6, 12, 12);
        g2.setColor(CommandPaletteTheme.SELECTION);
        g2.fill(pill);
        g2.setColor(CommandPaletteTheme.alpha(CommandPaletteTheme.SELECTION_BORDER, 130));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(pill);
        g2.setColor(CommandPaletteTheme.ACCENT);
        g2.fill(new RoundRectangle2D.Float(8, 16, 3, h - 32, 3, 3));
      }

      int textLeft = 20;
      boolean hasIndicator = entry.isCheckItem() || entry.isRadioItem();
      if (hasIndicator) {
        paintIndicator(g2, h);
        textLeft = 50;
      }

      String shortcut = entry.getShortcut();
      int badgeWidth = 0;
      int badgeHeight = 21;
      if (shortcut != null && !shortcut.isEmpty()) {
        g2.setFont(shortcutFont);
        FontMetrics sfm = g2.getFontMetrics();
        String badgeText = ellipsize(shortcut, sfm, 170);
        badgeWidth = sfm.stringWidth(badgeText) + 18;
        int badgeX = w - 16 - badgeWidth;
        int badgeY = (h - badgeHeight) / 2;
        RoundRectangle2D.Float badge =
            new RoundRectangle2D.Float(badgeX, badgeY, badgeWidth, badgeHeight, 9, 9);
        g2.setColor(
            selected
                ? CommandPaletteTheme.BADGE_BG_SELECTED
                : CommandPaletteTheme.BADGE_BG);
        g2.fill(badge);
        g2.setColor(CommandPaletteTheme.BADGE_BORDER);
        g2.draw(badge);
        g2.setColor(
            runnable ? CommandPaletteTheme.BADGE_TEXT : CommandPaletteTheme.DISABLED);
        int baseline = badgeY + (badgeHeight - sfm.getHeight()) / 2 + sfm.getAscent();
        g2.drawString(badgeText, badgeX + 9, baseline);
      }

      int maxText = w - 18 - (badgeWidth > 0 ? badgeWidth + 12 : 0) - textLeft;
      if (maxText < 30) maxText = 30;

      g2.setFont(titleFont);
      FontMetrics tfm = g2.getFontMetrics();
      g2.setColor(
          runnable
              ? (selected ? CommandPaletteTheme.TEXT_STRONG : CommandPaletteTheme.TEXT)
              : CommandPaletteTheme.DISABLED);
      g2.drawString(ellipsize(entry.getTitle(), tfm, maxText), textLeft, 25);

      String path = entry.getPath();
      if (path != null && !path.isEmpty()) {
        g2.setFont(pathFont);
        FontMetrics pfm = g2.getFontMetrics();
        g2.setColor(
            runnable
                ? (selected
                    ? CommandPaletteTheme.SELECTION_MUTED
                    : CommandPaletteTheme.MUTED)
                : CommandPaletteTheme.MUTED_SOFT);
        g2.drawString(ellipsize(path, pfm, maxText), textLeft, 43);
      }
      g2.dispose();
    }

    private void paintIndicator(Graphics2D g2, int rowHeight) {
      int size = 15;
      int ix = 20;
      int iy = (rowHeight - size) / 2;
      boolean checked = entry.isSelected();
      boolean enabled = entry.isRunnable();
      if (entry.isRadioItem()) {
        if (checked) {
          g2.setColor(enabled ? CommandPaletteTheme.ACCENT : CommandPaletteTheme.DISABLED);
          g2.fillOval(ix, iy, size, size);
          g2.setColor(CommandPaletteTheme.BG_BOTTOM);
          g2.fillOval(ix + 5, iy + 5, size - 10, size - 10);
        } else {
          g2.setColor(
              enabled ? new Color(0x89A5AF) : CommandPaletteTheme.DISABLED);
          g2.setStroke(new BasicStroke(1.4f));
          g2.drawOval(ix, iy, size, size);
        }
      } else {
        RoundRectangle2D.Float box =
            new RoundRectangle2D.Float(ix, iy, size, size, 4.5f, 4.5f);
        if (checked) {
          g2.setColor(enabled ? CommandPaletteTheme.ACCENT : CommandPaletteTheme.DISABLED);
          g2.fill(box);
          g2.setColor(CommandPaletteTheme.BG_BOTTOM);
          g2.setStroke(
              new BasicStroke(
                  1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
          g2.drawLine(ix + 3, iy + 8, ix + 6, iy + 11);
          g2.drawLine(ix + 6, iy + 11, ix + 12, iy + 4);
        } else {
          g2.setColor(
              enabled ? new Color(0x89A5AF) : CommandPaletteTheme.DISABLED);
          g2.setStroke(new BasicStroke(1.4f));
          g2.draw(box);
        }
      }
    }
  }

  private static String ellipsize(String text, FontMetrics metrics, int maxWidth) {
    if (text == null) return "";
    if (maxWidth <= 0) return "";
    if (metrics.stringWidth(text) <= maxWidth) return text;
    String ellipsis = "\u2026";
    int ellipsisWidth = metrics.stringWidth(ellipsis);
    int low = 0;
    int high = text.length();
    while (low < high) {
      int mid = (low + high + 1) >>> 1;
      if (metrics.stringWidth(text.substring(0, mid)) + ellipsisWidth <= maxWidth) low = mid;
      else high = mid - 1;
    }
    if (low <= 0) return ellipsis;
    return text.substring(0, low) + ellipsis;
  }

  /** Minimal, theme-matched scrollbar for the dark overlay. */
  private static final class PaletteScrollBarUI extends BasicScrollBarUI {
    @Override
    protected JButton createDecreaseButton(int orientation) {
      return zeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
      return zeroButton();
    }

    private JButton zeroButton() {
      JButton button = new JButton();
      Dimension zero = new Dimension(0, 0);
      button.setPreferredSize(zero);
      button.setMinimumSize(zero);
      button.setMaximumSize(zero);
      button.setFocusable(false);
      button.setOpaque(false);
      button.setContentAreaFilled(false);
      button.setBorder(BorderFactory.createEmptyBorder());
      return button;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
      // Transparent track; the card gradient shows through.
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
      if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) return;
      int x = thumbBounds.x + 3;
      int y = thumbBounds.y + 2;
      int w = Math.max(3, thumbBounds.width - 6);
      int h = Math.max(10, thumbBounds.height - 4);
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      boolean rollover = isThumbRollover();
      g2.setColor(
          CommandPaletteTheme.alpha(
              CommandPaletteTheme.ACCENT, rollover ? 185 : 95));
      g2.fillRoundRect(x, y, w, h, 7, 7);
      g2.dispose();
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
      return new Dimension(10, 0);
    }
  }
}
