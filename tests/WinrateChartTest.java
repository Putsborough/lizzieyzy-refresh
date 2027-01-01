import featurecat.lizzie.ui.data.DataFonts;
import featurecat.lizzie.ui.data.DataFormatting;
import featurecat.lizzie.ui.data.DataPainting;
import featurecat.lizzie.ui.data.DataPalette;
import featurecat.lizzie.ui.data.DataState;
import featurecat.lizzie.ui.data.DataStrings;
import featurecat.lizzie.ui.data.DataTheme;
import featurecat.lizzie.ui.data.WinrateChartModel;
import featurecat.lizzie.ui.data.WinrateChartPanel;
import featurecat.lizzie.ui.data.WinrateChartPoint;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JComponent;

/**
 * Headless tests + visual preview for the Jade Ink WinrateChartPanel (task-8): series painting
 * (jade area/line + amber lead), compact/width variants, hover crosshair + stable readout, click
 * hit-testing and callback, hover-disabled config, show/hide flags, empty/loading/play/error states,
 * and model auto-flags. Writes a review PNG (default build/winrate-chart-preview.png).
 */
public class WinrateChartTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    System.setProperty("java.awt.headless", "true");
    DataFonts.setFamily("Dialog");

    testModelFlags();
    testPaintReady();
    testHoverClickAndWheel();
    testFlags();
    testStates();
    File out = new File(args.length > 0 ? args[0] : "build/winrate-chart-preview.png");
    writePreview(out);
    System.out.println("WinrateChartTest OK: " + checks + " assertions; preview: " + out.getPath());
  }

  private static void check(boolean c, String msg) {
    checks++;
    if (!c) throw new AssertionError(msg);
  }

  private static Color rgb(int v) {
    return new Color((v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF);
  }

  private static WinrateChartPoint analyzed(int m, double wr, double lead) {
    return WinrateChartPoint.analyzed(m, wr, lead);
  }

  private static List<WinrateChartPoint> samplePoints() {
    List<WinrateChartPoint> pts = new ArrayList<WinrateChartPoint>();
    double carried = 50.0;
    double maxLead = 0;
    for (int m = 1; m <= 42; m++) {
      boolean missed = m >= 18 && m <= 20;
      if (missed) {
        pts.add(new WinrateChartPoint(m, carried, Double.NaN, false));
        continue;
      }
      double wr;
      double lead;
      if (m <= 17) {
        wr = 50.0 + m * 0.62;
        lead = -2.0 + m * 0.36;
      } else {
        wr = 60.0 - (m - 21) * 0.22;
        lead = 4.2 - (m - 21) * 0.21;
      }
      wr = DataPainting.clamp(wr, 5, 95);
      pts.add(analyzed(m, wr, lead));
      carried = wr;
      maxLead = Math.max(maxLead, Math.abs(lead));
    }
    return pts;
  }

  private static WinrateChartModel model(
      boolean hoverEnabled, boolean showWinrate, boolean showLead, DataState state) {
    return WinrateChartModel.builder()
        .points(samplePoints())
        .lastMoveNumber(42)
        .maxIndex(41)
        .currentMove(30)
        .state(state)
        .hoverEnabled(hoverEnabled)
        .showWinrateLine(showWinrate)
        .showLeadLine(showLead)
        .maxLead(15)
        .build();
  }

  private static DataStrings zhStrings() {
    DataStrings s = DataStrings.english();
    s.chartWinrateLegend = "\u9ed1\u80dc\u7387";
    s.chartLeadLegend = "\u9886\u5148";
    s.chartNoData = "\u5c1a\u65e0\u5206\u6790\u6570\u636e";
    s.chartAnalyzing = "\u6b63\u5728\u5206\u6790\u2026";
    s.chartNoEngine = "\u5c1a\u672a\u8fde\u63a5\u5f15\u64ce";
    s.chartNoEngineHint = "\u542f\u52a8\u5f15\u64ce\u540e\u663e\u793a\u80dc\u7387\u66f2\u7ebf";
    s.chartPlayMode = "\u5bf9\u5f08\u8fdb\u884c\u4e2d";
    s.chartPlayModeHint = "\u5207\u6362\u56de\u5206\u6790\u6a21\u5f0f\u67e5\u770b\u80dc\u7387\u66f2\u7ebf";
    s.chartError = "\u80dc\u7387\u5386\u53f2\u8bfb\u53d6\u5931\u8d25";
    s.chartUnanalyzed = "\u672a\u5206\u6790";
    s.movePrefix = "\u7b2c";
    s.moveSuffix = "\u624b";
    s.percentUnit = "%";
    s.pointsUnit = "\u76ee";
    return s;
  }

  private static BufferedImage paint(JComponent c, int w, int h) {
    c.setSize(w, h);
    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setColor(rgb(0x08141A));
    g.fillRect(0, 0, w, h);
    c.paint(g);
    g.dispose();
    return img;
  }

  private static int diff(BufferedImage a, BufferedImage b) {
    if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return Integer.MAX_VALUE;
    int n = 0;
    for (int y = 0; y < a.getHeight(); y++)
      for (int x = 0; x < a.getWidth(); x++) if (a.getRGB(x, y) != b.getRGB(x, y)) n++;
    return n;
  }

  private static int countJade(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        int r = c.getRed(), g = c.getGreen(), b = c.getBlue();
        if (g > 110 && g > r + 35 && b > 90) n++;
      }
    }
    return n;
  }

  private static int countAmber(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        int r = c.getRed(), g = c.getGreen(), b = c.getBlue();
        if (r > 170 && g > 105 && b < 120 && r > b + 70) n++;
      }
    }
    return n;
  }

  private static int nonBg(BufferedImage img, int x0, int y0, int x1, int y1, int bg) {
    int n = 0;
    for (int y = Math.max(0, y0); y < Math.min(img.getHeight(), y1); y++)
      for (int x = Math.max(0, x0); x < Math.min(img.getWidth(), x1); x++)
        if (img.getRGB(x, y) != bg) n++;
    return n;
  }

  // ---------------------------------------------------------------- tests

  private static void testModelFlags() {
    WinrateChartModel m = WinrateChartModel.builder().points(samplePoints()).lastMoveNumber(42).build();
    check(m.hasWinrate, "auto hasWinrate");
    check(m.hasLead, "auto hasLead");
    check(m.maxLead >= 4.0, "auto maxLead from data (" + m.maxLead + ")");
    check(m.maxIndex == 41, "auto maxIndex = last-1");
    check(m.pointAt(0) == null && m.pointAt(43) == null, "pointAt bounds");
    check(m.pointAt(18) != null && !m.pointAt(18).analyzed, "missed point preserved");
    check(m.pointAt(17).analyzed, "analyzed point");
    check(Double.isNaN(m.pointAt(18).blackLead), "missed points carry no lead");
    WinrateChartModel e = WinrateChartModel.empty(DataState.PLAY_MODE);
    check(e.state == DataState.PLAY_MODE && !e.hasData() && e.lastMoveNumber == 0, "empty model");
    check(e.maxIndex == 1 && e.currentMove == 0, "empty model geometry defaults");
  }

  private static void testPaintReady() {
    WinrateChartPanel panel = new WinrateChartPanel(DataTheme.dark());
    panel.setPaintSurface(false);
    panel.setStrings(zhStrings());
    panel.setModel(model(true, true, true, DataState.READY));
    check(panel.isOpaque(), "embedded chart is opaque");

    // Regular 404 x 142 (wide Studio geometry).
    BufferedImage reg = paint(panel, 404, 142);
    int ink = DataPalette.DARK.embeddedInk.getRGB();
    check(reg.getRGB(2, 2) == ink, "embedded ink fill at top-left");
    int jade = countJade(reg);
    int amber = countAmber(reg);
    check(jade > 120, "jade area/line/legend rendered (" + jade + " px)");
    check(amber > 15, "amber lead line/legend rendered (" + amber + " px)");
    int bg = rgb(0x08141A).getRGB();
    check(nonBg(reg, 0, 0, 404, 30, bg) > 40, "readout strip / legend painted in the top strip");
    check(nonBg(reg, 0, 0, 24, 142, bg) > 25, "y-axis tick labels painted in the left gutter");
    check(nonBg(reg, 30, 128, 404, 142, bg) > 20, "x-axis tick labels painted under the plot");
    // Hover should not have been set yet.
    check(panel.getHoverMove() == -1, "no hover before mouse move");

    // Compact-height 404 x 92 (current Studio compact geometry, same width).
    BufferedImage low = paint(panel, 404, 92);
    check(low.getRGB(2, 2) == ink, "compact height embeds ink");
    check(countJade(low) > 60, "compact height renders jade line (" + countJade(low) + " px)");
    check(countAmber(low) > 8, "compact height renders amber lead (" + countAmber(low) + " px)");
    check(nonBg(low, 0, 0, 404, 22, bg) > 30, "compact height readout painted");

    // Compact width 272 x 84 (1065 compact rail).
    BufferedImage small = paint(panel, 272, 84);
    check(small.getRGB(2, 2) == ink, "compact 272x84 embeds ink");
    check(countJade(small) > 40, "compact 272x84 renders jade (" + countJade(small) + " px)");
    check(countAmber(small) > 5, "compact 272x84 renders amber (" + countAmber(small) + " px)");
    check(nonBg(small, 0, 0, 272, 22, bg) > 20, "compact 272x84 readout/legend painted");
    check(nonBg(small, 0, 0, 22, 84, bg) > 10, "compact 272x84 y ticks painted");

    // Too small -> caption only, no exception.
    BufferedImage tiny = paint(panel, 60, 20);
    check(nonBg(tiny, 0, 0, 60, 20, bg) > 5 || nonBg(tiny, 0, 0, 60, 20, ink) > 5, "tiny chart paints a caption/fill");
  }

  private static int findX(WinrateChartPanel p, int move, int w, int h) {
    for (int x = 0; x < w; x++) {
      if (p.moveNumberAt(x, h / 2) == move) return x;
    }
    return -1;
  }

  private static void testHoverClickAndWheel() {
    WinrateChartPanel p = new WinrateChartPanel(DataTheme.dark());
    p.setPaintSurface(false);
    p.setStrings(zhStrings());
    p.setModel(model(true, true, true, DataState.READY));
    BufferedImage base = paint(p, 404, 142);

    check(p.moveNumberAt(10, 60) == -1, "left of plot → no move");
    check(p.moveNumberAt(400, 60) == -1, "right of plot → no move");
    int x1 = findX(p, 1, 404, 142);
    int x42 = findX(p, 42, 404, 142);
    check(x1 >= 0 && x1 < 50, "move 1 maps near the left edge (x=" + x1 + ")");
    check(x42 > 350, "move 42 maps near the right edge (x=" + x42 + ")");
    int x20 = findX(p, 20, 404, 142);
    int x15 = findX(p, 15, 404, 142);
    check(x20 > 0 && x15 > 0, "hit-test finds moves 20 and 15");

    p.mouseMoved(new MouseEvent(p, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, x20, 60, 0, false));
    check(p.getHoverMove() == 20, "hover maps to move 20 (got " + p.getHoverMove() + ")");
    BufferedImage hov = paint(p, 404, 142);
    check(diff(base, hov) > 60, "hover crosshair/readout changes pixels (" + diff(base, hov) + ")");

    p.mouseMoved(new MouseEvent(p, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, 3, 5, 0, false));
    check(p.getHoverMove() == -1, "moving off the plot clears hover");
    BufferedImage cleared = paint(p, 404, 142);
    check(diff(base, cleared) == 0, "clearing hover restores the base image exactly");

    final int[] chosen = {-99};
    final int[] wheelCount = {0};
    p.setOnMoveChosen(m -> chosen[0] = m);
    p.setOnWheel(e -> wheelCount[0]++);
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, x15, 60, 1, false, MouseEvent.BUTTON1));
    check(chosen[0] == 15, "left click selects move 15 (got " + chosen[0] + ")");
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, x20, 60, 1, false, MouseEvent.BUTTON3));
    check(chosen[0] == 15, "right click does not navigate");
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 4, 60, 1, false, MouseEvent.BUTTON1));
    check(chosen[0] == 15, "click outside the plot does nothing");
    p.mouseWheelMoved(new java.awt.event.MouseWheelEvent(p, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0, x15, 60, 0, false, java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, 1));
    check(wheelCount[0] == 1, "wheel is forwarded to the host hook");

    // Hover disabled (config showMouseOverWinrateGraph=false or winrateGraph.mode==1): readout stays
    // at current, but clicking still navigates like the old handler.
    WinrateChartPanel p2 = new WinrateChartPanel(DataTheme.dark());
    p2.setPaintSurface(false);
    p2.setStrings(zhStrings());
    p2.setModel(model(false, true, true, DataState.READY));
    BufferedImage base2 = paint(p2, 404, 142);
    p2.mouseMoved(new MouseEvent(p2, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, x20, 60, 0, false));
    check(p2.getHoverMove() == -1, "hover disabled keeps hoverMove -1");
    BufferedImage afterMove = paint(p2, 404, 142);
    check(diff(base2, afterMove) == 0, "hover disabled: moving does not alter the chart");
    final int[] chosen2 = {-99};
    p2.setOnMoveChosen(m -> chosen2[0] = m);
    p2.mouseClicked(new MouseEvent(p2, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, x20, 60, 1, false, MouseEvent.BUTTON1));
    check(chosen2[0] == 20, "click navigation works even when hover is disabled");
  }

  private static void testFlags() {
    WinrateChartPanel p = new WinrateChartPanel(DataTheme.dark());
    p.setPaintSurface(false);
    BufferedImage both = paint(p, 404, 142);
    // Need a fresh model/panel sized first (paint sets size).
    p.setModel(model(true, true, true, DataState.READY));
    both = paint(p, 404, 142);
    int jadeBoth = countJade(both);
    int amberBoth = countAmber(both);

    p.setModel(model(true, true, false, DataState.READY));
    BufferedImage noLead = paint(p, 404, 142);
    check(countAmber(noLead) == 0, "showLeadLine=false removes amber pixels (got " + countAmber(noLead) + ")");
    check(countJade(noLead) > 100, "winrate still drawn when lead hidden");
    check(amberBoth > 15, "both flags on had amber");

    p.setModel(model(true, false, true, DataState.READY));
    BufferedImage noWr = paint(p, 404, 142);
    check(countJade(noWr) < jadeBoth, "showWinrateLine=false removes jade area/line (" + countJade(noWr) + " < " + jadeBoth + ")");
    check(countAmber(noWr) > 10, "lead still drawn when winrate hidden");
  }

  private static void testStates() {
    WinrateChartPanel p = new WinrateChartPanel(DataTheme.dark());
    p.setPaintSurface(false);
    p.setStrings(zhStrings());
    int bg = rgb(0x08141A).getRGB();
    int ink = DataPalette.DARK.embeddedInk.getRGB();
    DataState[] states = {DataState.NO_ENGINE, DataState.ANALYZING, DataState.NO_DATA, DataState.PLAY_MODE, DataState.ERROR};
    BufferedImage prev = null;
    for (DataState st : states) {
      WinrateChartModel m =
          st == DataState.ERROR
              ? WinrateChartModel.empty(st, "engine restart")
              : WinrateChartModel.empty(st);
      p.setModel(m);
      check(p.moveNumberAt(100, 40) == -1, "no hit-testing in state " + st);
      final int[] clicked = {0};
      p.setOnMoveChosen(v -> clicked[0]++);
      p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 100, 40, 1, false, MouseEvent.BUTTON1));
      check(clicked[0] == 0, "no navigation click in state " + st);
      BufferedImage img = paint(p, 404, 120);
      check(img.getRGB(2, 2) == ink, "empty/loading state fills ink (" + st + ")");
      check(nonBg(img, 0, 0, 404, 120, bg) > 150, "state paints grid + caption (" + st + ")");
      if (prev != null) check(diff(prev, img) > 10, "state visuals differ (" + st + ")");
      prev = img;
      // Compact too.
      BufferedImage small = paint(p, 272, 84);
      check(nonBg(small, 0, 0, 272, 84, bg) > 80, "compact state paints (" + st + ")");
    }

    // READY with points but no analyzed winrate -> styled empty state, no series.
    WinrateChartModel noDataPts =
        WinrateChartModel.builder()
            .points(java.util.Arrays.asList(new WinrateChartPoint(1, 50, Double.NaN, false), new WinrateChartPoint(2, 50, Double.NaN, false)))
            .lastMoveNumber(2)
            .currentMove(2)
            .state(DataState.READY)
            .build();
    p.setModel(noDataPts);
    BufferedImage emptyReady = paint(p, 404, 120);
    check(countJade(emptyReady) == 0, "READY without analyzed data draws no jade series");
    check(nonBg(emptyReady, 0, 0, 404, 120, bg) > 100, "READY without analyzed data paints an empty state caption");

    // Play mode with a data-set model still shows the play state (series suppressed).
    p.setModel(model(true, true, true, DataState.PLAY_MODE));
    BufferedImage play = paint(p, 404, 142);
    check(countJade(play) == 0, "PLAY_MODE suppresses the series even when points exist");
    check(nonBg(play, 0, 0, 404, 142, bg) > 100, "PLAY_MODE paints its caption");
  }

  // ---------------------------------------------------------------- preview

  private static void caption(Graphics2D g, int x, int y, String text) {
    DataPainting.tracked(g, text, DataFonts.bold(9), DataPalette.DARK.textTertiary, x, y, 0.6f);
  }

  private static void paintAt(Graphics2D canvas, JComponent c, int x, int y, int w, int h) {
    c.setSize(w, h);
    Graphics2D g = (Graphics2D) canvas.create();
    try {
      g.translate(x, y);
      g.clipRect(0, 0, w, h);
      c.paint(g);
    } finally {
      g.dispose();
    }
  }

  private static void writePreview(File file) throws Exception {
    int W = 960;
    int H = 720;
    BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setPaint(new GradientPaint(0, 0, new Color(0x07141A), 0, H, new Color(0x0F2630)));
    g.fillRect(0, 0, W, H);
    DataPainting.tracked(g, "LIZZIEYZY REFRESH  \u00b7  JADE INK WINRATE CHART", DataFonts.bold(9), DataPalette.DARK.accent, 36, 30, 1.6f);
    DataPainting.text(g, "Studio POSITION card \u2014 anchored Black winrate, jade area+line, amber lead, fixed readout", DataFonts.bold(17), DataPalette.DARK.textPrimary, 36, 54);
    DataPainting.text(g, "Offscreen render at 1x. Sample data (42 moves, 3 unanalyzed); not engine output.", DataFonts.regular(10), DataPalette.DARK.textSecondary, 36, 72);

    DataStrings zh = zhStrings();
    WinrateChartPanel p = new WinrateChartPanel(DataTheme.dark());
    p.setPaintSurface(false);
    p.setStrings(zh);
    p.setModel(model(true, true, true, DataState.READY));

    caption(g, 36, 98, "READY  \u00b7  404x142  \u00b7  HOVER MOVE 22");
    // hover move 22
    p.setSize(404, 142);
    int x22 = -1;
    for (int x = 0; x < 404; x++) if (p.moveNumberAt(x, 60) == 22) { x22 = x; break; }
    if (x22 >= 0) p.mouseMoved(new MouseEvent(p, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, x22, 60, 0, false));
    paintAt(g, p, 36, 106, 404, 142);

    WinrateChartPanel p2 = new WinrateChartPanel(DataTheme.dark());
    p2.setPaintSurface(false);
    p2.setStrings(zh);
    p2.setModel(model(true, true, true, DataState.READY));
    caption(g, 36, 274, "READY  \u00b7  404x92  \u00b7  CURRENT MOVE 30");
    paintAt(g, p2, 36, 282, 404, 92);

    WinrateChartPanel p3 = new WinrateChartPanel(DataTheme.dark());
    p3.setPaintSurface(false);
    p3.setStrings(zh);
    p3.setModel(model(true, true, true, DataState.READY));
    caption(g, 36, 398, "READY  \u00b7  272x84  \u00b7  COMPACT RAIL");
    paintAt(g, p3, 36, 406, 272, 84);

    WinrateChartPanel paper = new WinrateChartPanel(DataTheme.paper());
    paper.setStrings(zh);
    paper.setModel(model(true, true, true, DataState.READY));
    caption(g, 36, 516, "PAPER PALETTE  \u00b7  404x142");
    paintAt(g, paper, 36, 524, 404, 142);

    // Empty / loading / play / no-engine / error states on the right.
    int ry = 106;
    DataState[] states = {DataState.NO_DATA, DataState.ANALYZING, DataState.PLAY_MODE, DataState.NO_ENGINE, DataState.ERROR};
    String[] labels = {"NO_DATA  \u00b7  404x92", "ANALYZING  \u00b7  404x84", "PLAY_MODE  \u00b7  404x92", "NO_ENGINE  \u00b7  404x84", "ERROR  \u00b7  404x84"};
    int[] hs = {92, 84, 92, 84, 84};
    for (int i = 0; i < states.length; i++) {
      WinrateChartPanel sp = new WinrateChartPanel(DataTheme.dark());
      sp.setPaintSurface(false);
      sp.setStrings(zh);
      sp.setModel(states[i] == DataState.ERROR ? WinrateChartModel.empty(states[i], "engine timeout") : WinrateChartModel.empty(states[i]));
      caption(g, 476, ry - 8, labels[i]);
      paintAt(g, sp, 476, ry, 404, hs[i]);
      ry += hs[i] + 26;
    }

    g.dispose();
    File parent = file.getParentFile();
    if (parent != null && !parent.exists()) parent.mkdirs();
    if (!ImageIO.write(img, "png", file)) throw new AssertionError("no PNG writer");
    check(file.isFile() && file.length() > 4000, "preview written (" + file.length() + " bytes)");
  }
}
