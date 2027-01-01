package featurecat.lizzie.ui.workbench;

import featurecat.lizzie.ui.refresh.RefreshFonts;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

/**
 * Studio header bar: the dark jade top chrome that replaces the legacy white quick-action strip while the
 * Studio workbench is active.
 *
 * <p>Layout (44 px logical height): [jade stone logo] LIZZIEYZY · STUDIO [REFRESH pill] │ current game context
 * (players / result over file name) … [engine status chip] [Open SGF] [Save] [Analyze] [Search Ctrl+K] [⋯].
 * The bar is a normal Swing component (child of {@code basePanel}, top layer), its buttons are real
 * non-focusable {@link JButton}s so clicking them never steals keyboard shortcuts from the board, and every
 * action is a callback supplied by the host ({@code LizzieFrame}), which delegates to the original menu /
 * command handlers.
 *
 * <p>All painting is cached-font Java2D, headless-safe (the smoke test paints it to a BufferedImage). It carries
 * no game state of its own: {@link #setContext} and {@link #setEngine} are fed by the host; {@link #setChinese}
 * selects the localized button labels.
 */
public final class StudioTopBar extends JPanel {

  /** Logical height reserved above {@code mainPanel} while the bar is shown. */
  public static final int HEIGHT = 44;

  /** Supplies the overflow popup; the host builds it from the original command index. */
  public interface MenuProvider {
    JPopupMenu createMenu();
  }

  private static final Color BG_TOP = new Color(0x08141A);
  private static final Color BG_BOTTOM = new Color(0x0E242E);
  private static final Color HAIRLINE = new Color(255, 255, 255, 24);
  private static final Color DIVIDER = new Color(255, 255, 255, 34);
  private static final Color PALE = WorkbenchChrome.PALE;
  private static final Color PALE_MUTED = WorkbenchChrome.PALE_MUTED;
  private static final Color ACCENT = WorkbenchChrome.ACCENT;
  private static final Color ACCENT_BRIGHT = WorkbenchChrome.ACCENT_BRIGHT;

  private static final int PAD_LEFT = 12;
  private static final int PAD_RIGHT = 10;
  private static final int BTN_H = 28;
  private static final int BTN_Y = (HEIGHT - BTN_H) / 2;
  private static final int BTN_GAP = 6;

  private final BarButton openBtn = new BarButton(false);
  private final BarButton saveBtn = new BarButton(false);
  private final BarButton analyzeBtn = new BarButton(true);
  private final BarButton paletteBtn = new BarButton(false);
  private final BarButton overflowBtn = new BarButton(false);

  private Runnable onOpen;
  private Runnable onSave;
  private Runnable onAnalyze;
  private Runnable onPalette;
  private MenuProvider menuProvider;

  private String contextTitle = "";
  private String contextSub = "";
  private String engineText = "";
  private boolean engineActive;
  private boolean engineWarn;
  private boolean chinese;
  private boolean compact;
  // Optional localized labels supplied by the host (bundle keys StudioTopBar.*); fall back to built-in en/zh.
  private String lOpen, lOpenCompact, lSave, lAnalyze, lPalette, lPaletteCompact, lRefresh;
  private String tOpen, tSave, tAnalyze, tPalette, tMore;
  private int lastLayoutWidth = -1;
  private int lastLayoutHeight = -1;
  private int layoutButtonsStart;
  private int layoutBrandEnd;
  private int layoutContextX;
  private int layoutContextEnd;
  private int layoutEngineX;
  private int layoutEngineW;

  public StudioTopBar() {
    super(null);
    setOpaque(false);
    setFocusable(false);
    setDoubleBuffered(true);
    setBorder(BorderFactory.createEmptyBorder());
    add(openBtn);
    add(saveBtn);
    add(analyzeBtn);
    add(paletteBtn);
    add(overflowBtn);
    openBtn.addActionListener(
        new ActionListener() {
          public void actionPerformed(ActionEvent e) {
            if (onOpen != null) onOpen.run();
          }
        });
    saveBtn.addActionListener(
        new ActionListener() {
          public void actionPerformed(ActionEvent e) {
            if (onSave != null) onSave.run();
          }
        });
    analyzeBtn.addActionListener(
        new ActionListener() {
          public void actionPerformed(ActionEvent e) {
            if (onAnalyze != null) onAnalyze.run();
          }
        });
    paletteBtn.addActionListener(
        new ActionListener() {
          public void actionPerformed(ActionEvent e) {
            if (onPalette != null) onPalette.run();
          }
        });
    overflowBtn.addActionListener(
        new ActionListener() {
          public void actionPerformed(ActionEvent e) {
            showOverflowMenu();
          }
        });
    applyLabels();
  }

  // ------------------------------------------------------------------ host wiring

  /** Primary action callbacks. Any null callback disables that button. */
  public void setActions(Runnable onOpen, Runnable onSave, Runnable onAnalyze, Runnable onPalette) {
    this.onOpen = onOpen;
    this.onSave = onSave;
    this.onAnalyze = onAnalyze;
    this.onPalette = onPalette;
    applyLabels();
  }

  public void setMenuProvider(MenuProvider provider) {
    this.menuProvider = provider;
  }

  /** Localized labels for the four actions + overflow button. */
  public void setChinese(boolean chinese) {
    if (this.chinese == chinese) return;
    this.chinese = chinese;
    applyLabels();
  }

  /**
   * Optional localized labels from the resource bundle ({@code StudioTopBar.*} keys). Null values keep the
   * built-in English/Chinese defaults. Called by the host on setup/refresh.
   */
  public void setLabels(
      String open,
      String openCompact,
      String save,
      String analyze,
      String palette,
      String paletteCompact,
      String refresh,
      String openTip,
      String saveTip,
      String analyzeTip,
      String paletteTip,
      String moreTip) {
    lOpen = open;
    lOpenCompact = openCompact;
    lSave = save;
    lAnalyze = analyze;
    lPalette = palette;
    lPaletteCompact = paletteCompact;
    lRefresh = refresh;
    tOpen = openTip;
    tSave = saveTip;
    tAnalyze = analyzeTip;
    tPalette = paletteTip;
    tMore = moreTip;
    applyLabels();
  }

  /**
   * Updates the context + engine text shown in the middle of the bar (fed from {@code updateTitle()} so it
   * stays in sync with the window title). Repaints only when something changed.
   */
  public void setContext(
      String title, String subtitle, String engineText, boolean engineActive, boolean engineWarn) {
    String t = title == null ? "" : title;
    String s = subtitle == null ? "" : subtitle;
    String e = engineText == null ? "" : engineText;
    if (t.equals(this.contextTitle)
        && s.equals(this.contextSub)
        && e.equals(this.engineText)
        && engineActive == this.engineActive
        && engineWarn == this.engineWarn) {
      return;
    }
    this.contextTitle = t;
    this.contextSub = s;
    this.engineText = e;
    this.engineActive = engineActive;
    this.engineWarn = engineWarn;
    repaint();
  }

  /** Real Swing buttons (exposed for tests / host focus management). */
  public JButton openButton() {
    return openBtn;
  }

  public JButton saveButton() {
    return saveBtn;
  }

  public JButton analyzeButton() {
    return analyzeBtn;
  }

  public JButton paletteButton() {
    return paletteBtn;
  }

  public JButton overflowButton() {
    return overflowBtn;
  }

  public boolean isCompactLayout() {
    return compact;
  }

  /** Context text last set by the host (for tests/diagnostics). */
  public String contextTitle() {
    return contextTitle;
  }

  public String engineText() {
    return engineText;
  }

  // ------------------------------------------------------------------ labels

  private void applyLabels() {
    openBtn.setText(
        compact
            ? (lOpenCompact != null ? lOpenCompact : (chinese ? "打开" : "Open"))
            : (lOpen != null ? lOpen : (chinese ? "打开棋谱" : "Open SGF")));
    saveBtn.setText(lSave != null ? lSave : (chinese ? "保存" : "Save"));
    analyzeBtn.setText(lAnalyze != null ? lAnalyze : (chinese ? "分析" : "Analyze"));
    paletteBtn.setText(
        compact
            ? (lPaletteCompact != null ? lPaletteCompact : "Ctrl+K")
            : (lPalette != null ? lPalette : (chinese ? "命令  Ctrl+K" : "Search  Ctrl+K")));
    overflowBtn.setText("\u00B7\u00B7\u00B7");
    Font ghost = RefreshFonts.ui(Font.PLAIN, 11);
    Font primary = RefreshFonts.ui(Font.BOLD, 11);
    openBtn.setFont(ghost);
    saveBtn.setFont(ghost);
    paletteBtn.setFont(ghost);
    overflowBtn.setFont(RefreshFonts.ui(Font.BOLD, 12));
    analyzeBtn.setFont(primary);
    openBtn.setEnabled(onOpen != null);
    saveBtn.setEnabled(onSave != null);
    analyzeBtn.setEnabled(onAnalyze != null);
    paletteBtn.setEnabled(onPalette != null);
    openBtn.setToolTipText(tOpen != null ? tOpen : (chinese ? "打开 SGF 棋谱 (O)" : "Open SGF (O)"));
    saveBtn.setToolTipText(tSave != null ? tSave : (chinese ? "保存棋谱 (Ctrl+S)" : "Save game (Ctrl+S)"));
    analyzeBtn.setToolTipText(tAnalyze != null ? tAnalyze : (chinese ? "自动分析 (A)" : "Auto analyze (A)"));
    paletteBtn.setToolTipText(
        tPalette != null ? tPalette : (chinese ? "搜索全部命令 (Ctrl+K)" : "Search all commands (Ctrl+K)"));
    overflowBtn.setToolTipText(tMore != null ? tMore : (chinese ? "更多快捷操作" : "More quick actions"));
    openBtn.getAccessibleContext().setAccessibleName("Open SGF");
    saveBtn.getAccessibleContext().setAccessibleName("Save");
    analyzeBtn.getAccessibleContext().setAccessibleName("Analyze");
    paletteBtn.getAccessibleContext().setAccessibleName("Command palette");
    overflowBtn.getAccessibleContext().setAccessibleName("More actions");
    revalidate();
    repaint();
  }

  // ------------------------------------------------------------------ layout

  /** Recomputes child button bounds from the current width; called from doLayout and paint. */
  private void layoutBar() {
    int w = getWidth();
    int h = getHeight();
    boolean wantCompact = w < 1120;
    if (wantCompact != compact) {
      compact = wantCompact;
      applyLabels();
    }
    if (w == lastLayoutWidth && h == lastLayoutHeight) return;
    lastLayoutWidth = w;
    lastLayoutHeight = h;
    int x = w - PAD_RIGHT;
    int[] widths = new int[5];
    widths[4] = Math.max(28, textWidth(overflowBtn.getText(), overflowBtn.getFont()) + 16);
    widths[3] = Math.max(48, textWidth(paletteBtn.getText(), paletteBtn.getFont()) + 20);
    widths[2] = Math.max(56, textWidth(analyzeBtn.getText(), analyzeBtn.getFont()) + 26);
    widths[1] = Math.max(44, textWidth(saveBtn.getText(), saveBtn.getFont()) + 20);
    widths[0] = Math.max(52, textWidth(openBtn.getText(), openBtn.getFont()) + 20);
    JButton[] btns = {openBtn, saveBtn, analyzeBtn, paletteBtn, overflowBtn};
    for (int i = 4; i >= 0; i--) {
      x -= widths[i];
      btns[i].setBounds(x, BTN_Y, widths[i], BTN_H);
      x -= BTN_GAP;
    }
    layoutButtonsStart = x + BTN_GAP;

    // Measure brand cluster: logo + "LIZZIEYZY" + "·" + "STUDIO" + "REFRESH" pill.
    Font brand = RefreshFonts.tracked(Font.BOLD, 13, 0.05f);
    Font sub = RefreshFonts.tracked(Font.BOLD, 11, 0.14f);
    Font pill = RefreshFonts.tracked(Font.BOLD, 8, 0.12f);
    int bx = PAD_LEFT;
    int brandX = bx + 20 + 8;
    int bw = textWidth("LIZZIEYZY", brand);
    int dotW = textWidth("\u00B7", brand) + 10;
    int studioW = textWidth("STUDIO", sub) + 8;
    String refresh = lRefresh != null ? lRefresh : (chinese ? "\u66F4\u65B0" : "REFRESH");
    int pillW = textWidth(refresh, pill) + 12;
    layoutBrandEnd = brandX + bw + dotW + studioW + 8 + pillW;
    int dividerX = layoutBrandEnd + 11;
    layoutContextX = dividerX + 12;
  }

  private static int textWidth(String text, Font font) {
    if (text == null) return 0;
    java.awt.image.BufferedImage img =
        new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      g.setFont(font);
      return g.getFontMetrics().stringWidth(text);
    } finally {
      g.dispose();
    }
  }

  @Override
  public void doLayout() {
    layoutBar();
  }

  // ------------------------------------------------------------------ painting

  @Override
  protected void paintComponent(Graphics g0) {
    layoutBar();
    if (getWidth() <= 0 || getHeight() <= 0) return;
    Graphics2D g = (Graphics2D) g0.create();
    try {
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      int w = getWidth();
      int h = getHeight();
      g.setPaint(new GradientPaint(0, 0, BG_TOP, w * 0.65f, h, BG_BOTTOM));
      g.fillRect(0, 0, w, h);
      // subtle top sheen + bottom hairline so the bar sits above the wallpaper/rail cards
      g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 14), 0, Math.min(20, h), new Color(255, 255, 255, 0)));
      g.fillRect(0, 0, w, Math.min(20, h));
      g.setColor(HAIRLINE);
      g.fillRect(0, h - 1, w, 1);

      paintBrand(g);
      computeContextRegions(w);
      paintEngineChip(g);
      paintContext(g);
    } finally {
      g.dispose();
    }
  }

  private void computeContextRegions(int w) {
    // Engine chip sits left of the buttons; context takes the remaining middle space.
    Font ef = RefreshFonts.ui(Font.PLAIN, 10);
    int tw = textWidth(engineText == null ? "" : engineText, ef);
    int chipW = engineText == null || engineText.isEmpty() ? 0 : Math.max(74, Math.min(178, tw + 30));
    layoutEngineW = chipW;
    layoutEngineX = layoutButtonsStart - 12 - chipW;
    layoutContextEnd = (chipW > 0 ? layoutEngineX - 12 : layoutButtonsStart - 12);
  }

  private void paintBrand(Graphics2D g) {
    int bx = PAD_LEFT;
    int by = (HEIGHT - 18) / 2;
    // jade stone logo
    g.setColor(new Color(45, 212, 191, 38));
    g.fillOval(bx - 3, by - 3, 24, 24);
    g.setPaint(new GradientPaint(bx, by, new Color(0x2BB5A5), bx + 18, by + 18, new Color(0x0B5F59)));
    g.fillOval(bx, by, 18, 18);
    g.setColor(new Color(255, 255, 255, 64));
    g.setStroke(new BasicStroke(1f));
    g.drawOval(bx, by, 17, 17);
    g.setColor(new Color(255, 255, 255, 120));
    g.fillOval(bx + 4, by + 3, 6, 5);
    g.setColor(new Color(8, 20, 26, 190));
    g.fillOval(bx + 7, by + 7, 5, 5);

    Font brand = RefreshFonts.tracked(Font.BOLD, 13, 0.05f);
    Font sub = RefreshFonts.tracked(Font.BOLD, 11, 0.14f);
    Font pill = RefreshFonts.tracked(Font.BOLD, 8, 0.12f);
    int x = bx + 20 + 8;
    int baseline = (HEIGHT + g.getFontMetrics(brand).getAscent() - g.getFontMetrics(brand).getDescent()) / 2;
    g.setFont(brand);
    g.setColor(PALE);
    g.drawString("LIZZIEYZY", x, baseline);
    x += g.getFontMetrics().stringWidth("LIZZIEYZY") + 5;
    g.setColor(new Color(148, 163, 184, 190));
    g.drawString("\u00B7", x, baseline);
    x += g.getFontMetrics().stringWidth("\u00B7") + 5;
    g.setFont(sub);
    g.setColor(ACCENT_BRIGHT);
    g.drawString("STUDIO", x, baseline);
    x += g.getFontMetrics().stringWidth("STUDIO") + 10;

    String refresh = chinese ? "\u66F4\u65B0" : "REFRESH";
    g.setFont(pill);
    FontMetrics pfm = g.getFontMetrics();
    int pw = pfm.stringWidth(refresh) + 12;
    int ph = 16;
    int py = (HEIGHT - ph) / 2;
    RoundRectangle2D pillShape = new RoundRectangle2D.Float(x, py, pw, ph, 8, 8);
    g.setColor(new Color(45, 212, 191, 28));
    g.fill(pillShape);
    g.setColor(new Color(45, 212, 191, 84));
    g.setStroke(new BasicStroke(1f));
    g.draw(pillShape);
    g.setColor(new Color(0x99F6E4));
    g.drawString(refresh, x + 6, py + (ph + pfm.getAscent() - pfm.getDescent()) / 2);

    // vertical divider
    int dividerX = layoutBrandEnd + 11;
    g.setColor(DIVIDER);
    g.fillRect(dividerX, 11, 1, HEIGHT - 22);
  }

  private void paintContext(Graphics2D g) {
    int x = layoutContextX;
    int maxW = layoutContextEnd - x;
    if (maxW < 70) return;
    Font titleFont = RefreshFonts.ui(Font.BOLD, 12);
    Font subFont = RefreshFonts.ui(Font.PLAIN, 10);
    String title = contextTitle == null ? "" : contextTitle;
    String sub = contextSub == null ? "" : contextSub;
    if (title.isEmpty() && sub.isEmpty()) return;
    if (!title.isEmpty()) {
      WorkbenchChrome.clippedText(g, title, x, 19, maxW, titleFont, PALE);
    }
    if (!sub.isEmpty()) {
      WorkbenchChrome.clippedText(g, sub, x, 34, maxW, subFont, PALE_MUTED);
    }
  }

  private void paintEngineChip(Graphics2D g) {
    if (layoutEngineW <= 0 || engineText == null || engineText.isEmpty()) return;
    int x = layoutEngineX;
    int y = 10;
    int w = layoutEngineW;
    int h = 24;
    RoundRectangle2D chip = new RoundRectangle2D.Float(x, y, w, h, 12, 12);
    if (engineWarn) {
      g.setColor(new Color(245, 158, 11, 30));
      g.fill(chip);
      g.setColor(new Color(245, 158, 11, 80));
    } else {
      g.setColor(new Color(255, 255, 255, 16));
      g.fill(chip);
      g.setColor(new Color(255, 255, 255, 34));
    }
    g.setStroke(new BasicStroke(1f));
    g.draw(chip);
    WorkbenchChrome.statusDot(g, x + 12, y + h / 2, engineActive, engineWarn);
    Font f = RefreshFonts.ui(Font.PLAIN, 10);
    FontMetrics fm = g.getFontMetrics(f);
    WorkbenchChrome.clippedText(
        g, engineText, x + 22, y + (h + fm.getAscent() - fm.getDescent()) / 2, w - 30, f, engineWarn ? new Color(0xFDE68A) : PALE);
  }

  // ------------------------------------------------------------------ overflow

  private void showOverflowMenu() {
    if (menuProvider == null) return;
    JPopupMenu popup;
    try {
      popup = menuProvider.createMenu();
    } catch (Throwable t) {
      t.printStackTrace();
      return;
    }
    if (popup == null) return;
    try {
      popup.show(overflowBtn, Math.max(0, overflowBtn.getWidth() - popup.getPreferredSize().width), overflowBtn.getHeight() + 4);
    } catch (Throwable t) {
      // e.g. headless smoke test: the menu was built successfully, just not shown.
    }
  }

  // ------------------------------------------------------------------ button

  /** Borderless bar button painted in the Studio chrome style; non-focusable so board shortcuts survive. */
  private static final class BarButton extends JButton {
    private final boolean accent;

    BarButton(boolean accent) {
      super("");
      this.accent = accent;
      setFocusable(false);
      setContentAreaFilled(false);
      setBorderPainted(false);
      setOpaque(false);
      setRolloverEnabled(true);
      setMargin(new Insets(0, 0, 0, 0));
      setBorder(BorderFactory.createEmptyBorder());
      setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public Dimension getPreferredSize() {
      return new Dimension(60, BTN_H);
    }

    @Override
    protected void paintComponent(Graphics g0) {
      Graphics2D g = (Graphics2D) g0.create();
      try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        boolean roll = getModel().isRollover();
        boolean press = getModel().isPressed();
        RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 9, 9);
        if (accent) {
          g.setColor(press ? new Color(0x0B5F59) : (roll ? new Color(0x12857C) : ACCENT));
          g.fill(shape);
          g.setColor(new Color(45, 212, 191, press ? 130 : (roll ? 120 : 84)));
          g.setStroke(new BasicStroke(1f));
          g.draw(shape);
        } else {
          int fillA = press ? 52 : (roll ? 30 : 10);
          int lineA = press ? 104 : (roll ? 84 : 34);
          g.setColor(new Color(255, 255, 255, fillA));
          g.fill(shape);
          g.setColor(new Color(255, 255, 255, lineA));
          g.setStroke(new BasicStroke(1f));
          g.draw(shape);
        }
        if (!isEnabled()) {
          g.setColor(new Color(255, 255, 255, 30));
          g.fill(shape);
        }
        Font f = getFont();
        g.setFont(f);
        g.setColor(
            !isEnabled()
                ? new Color(255, 255, 255, 80)
                : (accent ? new Color(0xF0FDFA) : (roll ? Color.WHITE : PALE)));
        FontMetrics fm = g.getFontMetrics();
        String t = getText();
        int tw = fm.stringWidth(t);
        g.drawString(t, (w - tw) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
      } finally {
        g.dispose();
      }
    }
  }
}
