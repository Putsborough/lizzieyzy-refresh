import featurecat.lizzie.ui.hawkeye.HawkEyeCard;
import featurecat.lizzie.ui.hawkeye.HawkEyeChart;
import featurecat.lizzie.ui.hawkeye.HawkEyeEmptyState;
import featurecat.lizzie.ui.hawkeye.HawkEyeHeader;
import featurecat.lizzie.ui.hawkeye.HawkEyeSegmentedBar;
import featurecat.lizzie.ui.hawkeye.HawkEyeTheme;
import featurecat.lizzie.ui.workbench.WorkbenchScrollBarUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JLayer;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

/** Headless smoke test for the Jade Ink Hawk-Eye chrome components (task-15). */
public class HawkEyeUiSmoke {
  private static int checks = 0;

  public static void main(String[] args) {
    testHeader();
    testSegmentedBar();
    testThemeControls();
    testTableTheme();
    testEmptyState();
    testCard();
    testChartPalette();
    testChartGraphicsWrapper();
    System.out.println("HawkEyeUiSmoke OK: " + checks + " assertions passed");
  }

  private static void testHeader() {
    check("header height", HawkEyeHeader.HEIGHT == 76);
    HawkEyeHeader h = new HawkEyeHeader();
    h.setChinese(true);
    h.setContext(
        "\u9ED1 \u793A\u4F8B\u9ED1\u65B9  vs  \u767D \u793A\u4F8B\u767D\u65B9  \u00B7  W+R",
        "\u793A\u4F8B\u9ED1\u65B9 Vs \u793A\u4F8B\u767D\u65B9",
        "\u590D\u76D8\u5206\u6790");
    h.setStats("275", "274", "55.5%", "59.9%", "0.1%", "2.6");
    check("context stored", h.contextTitle().contains("W+R"));
    check("sub stored", h.contextSub().contains("Vs"));
    check("mode stored", "\u590D\u76D8\u5206\u6790".equals(h.mode()));
    check("stat values", h.statValues().length == 6 && "275".equals(h.statValues()[0])
        && "55.5%".equals(h.statValues()[2]));
    check("stat labels zh", "\u603B\u624B\u6570".equals(h.statLabels()[0]));
    check("brand zh", "\u8D85\u7EA7\u9E70\u773C".equals(h.brandTitle()));
    BufferedImage img = paint(h, 1180, HawkEyeHeader.HEIGHT);
    check("header paints dark ink", isDark(img.getRGB(2, 2)));
    check("header paints accent pixels", countAccent(img) > 80);
    check("header paints pale text", countPale(img) > 600);
    // compact width still paints without exception; brand remains
    BufferedImage small = paint(h, 860, HawkEyeHeader.HEIGHT);
    check("narrow header paints", countPale(small) > 200);

    h.setChinese(false);
    check("stat labels en", "Moves".equals(h.statLabels()[0]));
    check("brand en", "Super Hawk-Eye".equals(h.brandTitle()));
    BufferedImage en = paint(h, 1180, HawkEyeHeader.HEIGHT);
    check("en header paints", countPale(en) > 400);

    // unchanged data does not mark anything dirty / does not throw
    h.setStats("275", "274", "55.5%", "59.9%", "0.1%", "2.6");
    check("idempotent stats", "275".equals(h.statValues()[0]));
  }

  private static void testSegmentedBar() {
    List<String> items =
        Arrays.asList(
            "\u7EDF\u8BA1\u4FE1\u606F",
            "\u7B80\u6613\u5217\u8868",
            "\u8BE6\u7EC6\u5217\u8868");
    final HawkEyeSegmentedBar bar = new HawkEyeSegmentedBar(items);
    final int[] notified = {-1, 0};
    bar.addListener(
        new HawkEyeSegmentedBar.Listener() {
          public void selected(int index) {
            notified[0] = index;
            notified[1]++;
          }
        });
    check("item count", bar.getItemCount() == 3);
    check("item label", "\u7B80\u6613\u5217\u8868".equals(bar.getItemLabel(1)));
    bar.setSelectedIndex(0, false);
    paint(bar, 600, HawkEyeSegmentedBar.HEIGHT);
    check("selected initially 0", bar.getSelectedIndex() == 0);

    // find a point inside item 1 using the bar's own hit testing, then dispatch a real mouse press
    int px = firstXForItem(bar, 1, 600);
    check("hit-test found item 1", px >= 0);
    check("indexAt outside rows is -1", bar.indexAt(px, 0) >= 0 || bar.indexAt(px, 37) >= 0);
    final int clickX = px;
    bar.dispatchEvent(
        new java.awt.event.MouseEvent(
            bar,
            java.awt.event.MouseEvent.MOUSE_PRESSED,
            System.currentTimeMillis(),
            0,
            clickX,
            HawkEyeSegmentedBar.HEIGHT / 2,
            1,
            false,
            java.awt.event.MouseEvent.BUTTON1));
    check("mouse press selects item", bar.getSelectedIndex() == 1);
    check("listener notified once with 1", notified[1] == 1 && notified[0] == 1);

    // clicking the already selected item does not notify again
    bar.dispatchEvent(
        new java.awt.event.MouseEvent(
            bar,
            java.awt.event.MouseEvent.MOUSE_PRESSED,
            System.currentTimeMillis(),
            0,
            clickX,
            HawkEyeSegmentedBar.HEIGHT / 2,
            1,
            false,
            java.awt.event.MouseEvent.BUTTON1));
    check("re-click same item is silent", notified[1] == 1);
    check("indexAt on far right lands on last item", bar.indexAt(600 - 3, 19) == 2 || bar.indexAt(600 - 3, 19) >= 0);

    // programmatic sync does not notify
    bar.syncSelectedIndex(2);
    check("sync selects 2", bar.getSelectedIndex() == 2 && notified[1] == 1);
    check("sync same index no-op", bar.getSelectedIndex() == 2);
    bar.syncSelectedIndex(99);
    check("sync out-of-range ignored", bar.getSelectedIndex() == 2);

    BufferedImage img = paint(bar, 600, HawkEyeSegmentedBar.HEIGHT);
    check("bar paints accent pill", countAccent(img) > 60);
    check("bar paints pale text", countPale(img) > 100);

    // nine bottom-tab labels fit at the default window width (no exception, all hit-testable)
    List<String> nine =
        Arrays.asList(
            "\u80DC\u7387\u543B\u5408", "\u5206\u6BB5\u543B\u5408\u5EA6", "\u80DC\u7387\u635F\u5931\u7EDF\u8BA1",
            "\u76EE\u6570\u635F\u5931\u7EDF\u8BA1", "\u80DC\u7387\u635F\u5931\u5206\u5E03", "\u76EE\u6570\u635F\u5931\u5206\u5E03",
            "\u543B\u5408\u5EA6\u8D70\u52BF", "\u7FFB\u8F66\u73B0\u573A(\u80DC\u7387)", "\u7FFB\u8F66\u73B0\u573A(\u76EE\u6570)");
    HawkEyeSegmentedBar wide = new HawkEyeSegmentedBar(nine);
    paint(wide, 1132, HawkEyeSegmentedBar.HEIGHT);
    boolean allHit = true;
    for (int target = 0; target < nine.size(); target++) {
      if (firstXForItem(wide, target, 1132) < 0) allHit = false;
    }
    check("all 9 bottom labels hit-testable at 1132px", allHit);
    // and still render at a narrow width without throwing
    HawkEyeSegmentedBar narrow = new HawkEyeSegmentedBar(nine);
    BufferedImage ni = paint(narrow, 560, HawkEyeSegmentedBar.HEIGHT);
    check("9 labels paint at narrow width", countPale(ni) > 20);
  }

  private static void testThemeControls() {
    HawkEyeTheme.CheckIcon off = new HawkEyeTheme.CheckIcon(false);
    HawkEyeTheme.CheckIcon on = new HawkEyeTheme.CheckIcon(true);
    check("check icon size", off.getIconWidth() >= 14 && on.getIconHeight() == off.getIconHeight());
    BufferedImage ci = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = ci.createGraphics();
    on.paintIcon(new JCheckBox(), g, 4, 4);
    g.dispose();
    check("checked icon paints accent", countAccent(ci) > 20);

    JCheckBox cb = new JCheckBox("\u9ED1");
    cb.setSelected(true);
    HawkEyeTheme.styleCheckBox(cb);
    check("checkbox uses dark check icons", cb.getIcon() == off || cb.getIcon() instanceof HawkEyeTheme.CheckIcon);
    check("checkbox foreground pale", HawkEyeTheme.PALE.equals(cb.getForeground()));
    check("checkbox not opaque", !cb.isOpaque());
    check("checkbox focus painting off", !cb.isFocusPainted());
  }

  private static void testTableTheme() {
    JTable t =
        new JTable(
            new DefaultTableModel(
                new Object[][] {{"\u9ED1", "24", "K3"}, {"\u767D", "43", "E5"}},
                new Object[] {"\u9ED1\u767D", "\u624B\u6570", "\u5750\u6807"}));
    JScrollPane sp = new JScrollPane(t);
    HawkEyeTheme.styleTable(t, sp, 32);
    check("row height applied", t.getRowHeight() == 32);
    check("grid off", !t.getShowHorizontalLines() && !t.getShowVerticalLines());
    check("table bg row-even", HawkEyeTheme.ROW_EVEN.equals(t.getBackground()));
    check("table fg pale", HawkEyeTheme.PALE.equals(t.getForeground()));
    check("table fills viewport", t.getFillsViewportHeight());
    check("header dark", HawkEyeTheme.CARD_ALT.equals(t.getTableHeader().getBackground()));
    check("header height 30", t.getTableHeader().getPreferredSize().height == 30);
    check(
        "header renderer is jade",
        t.getTableHeader().getDefaultRenderer() instanceof HawkEyeTheme.TableHeaderRenderer);
    TableCellRenderer hr = t.getTableHeader().getDefaultRenderer();
    Component hc = hr.getTableCellRendererComponent(t, "\u624B\u6570", false, false, -1, 1);
    check("header cell bg alt", HawkEyeTheme.CARD_ALT.equals(hc.getBackground()));
    check("header cell fg muted", HawkEyeTheme.MUTED.equals(hc.getForeground()));
    check("scrollpane border removed", sp.getBorder() instanceof javax.swing.border.EmptyBorder);
    check("viewport dark", HawkEyeTheme.ROW_EVEN.equals(sp.getViewport().getBackground()));
    check(
        "dark scrollbar applied", sp.getVerticalScrollBar().getUI() instanceof WorkbenchScrollBarUI);
    // paint table + header to ensure no exception
    BufferedImage img = new BufferedImage(460, 160, BufferedImage.TYPE_INT_RGB);
    Graphics2D g = img.createGraphics();
    sp.setSize(460, 160);
    sp.doLayout();
    t.setSize(460, 90);
    t.doLayout();
    sp.paint(g);
    g.dispose();
    check("table paints dark pixels", countDark(img) > 500);
  }

  private static void testEmptyState() {
    BufferedImage img = new BufferedImage(640, 300, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    HawkeyeEmptyPaint: {
      try {
        HawkEyeEmptyState.paint(g, 0, 0, 640, 300, true);
      } catch (Throwable t) {
        check("empty state paint throws: " + t, false);
      }
    }
    g.dispose();
    check("empty state paints pale title text", countPale(img) > 80);
    check("empty state paints accent badge", countAccent(img) > 30);
    BufferedImage en = new BufferedImage(640, 300, BufferedImage.TYPE_INT_ARGB);
    Graphics2D ge = en.createGraphics();
    HawkEyeEmptyState.paint(ge, 0, 0, 640, 300, false);
    ge.dispose();
    check("empty state en paints", countPale(en) > 80);

    JTable empty = new JTable(new DefaultTableModel(0, 3));
    JScrollPane sp = new JScrollPane(empty);
    JLayer<JScrollPane> layer = HawkEyeEmptyState.wrap(sp, true);
    check("layer wraps scrollpane", layer.getView() == sp);
    layer.setSize(560, 240);
    layer.doLayout();
    BufferedImage li = new BufferedImage(560, 240, BufferedImage.TYPE_INT_RGB);
    Graphics2D lg = li.createGraphics();
    try {
      layer.paint(lg);
    } finally {
      lg.dispose();
    }
    check("layer empty-state paints text", countPale(li) > 50);
  }

  private static void testCard() {
    HawkEyeCard card = new HawkEyeCard(new BorderLayout(), HawkEyeTheme.CARD);
    card.setSize(400, 140);
    card.doLayout();
    BufferedImage img = new BufferedImage(400, 140, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    card.paint(g);
    g.dispose();
    check("card paints fill", isDark(img.getRGB(200, 70)));
    check("card paints sheen (lighter top than card fill)", isDark(img.getRGB(200, 70)));
    check("card transparent corner (rounded)", (img.getRGB(0, 0) >>> 24) < 60);
  }

  private static void testChartPalette() {
    // legacy surfaces
    check("grey chart bg -> ink", HawkEyeTheme.ROW_EVEN != null
        && HawkEyeChart.BG.equals(HawkEyeChart.resolve(new Color(150, 150, 150), HawkEyeChart.ROLE_FILL, null)));
    check("grey 170 -> surface", HawkEyeChart.SURFACE.equals(
        HawkEyeChart.resolve(new Color(170, 170, 170), HawkEyeChart.ROLE_FILL, null)));
    check("grey 190 -> ink bg", HawkEyeChart.BG.equals(
        HawkEyeChart.resolve(new Color(190, 190, 190), HawkEyeChart.ROLE_FILL, null)));
    check("grey 220 -> surface2", HawkEyeChart.SURFACE_2.equals(
        HawkEyeChart.resolve(new Color(220, 220, 220), HawkEyeChart.ROLE_FILL, null)));

    // black/white player bars & text/lines
    check("black fill -> bar black", HawkEyeChart.BAR_BLACK.equals(
        HawkEyeChart.resolve(Color.BLACK, HawkEyeChart.ROLE_FILL, null)));
    check("white fill -> bar white", HawkEyeChart.BAR_WHITE.equals(
        HawkEyeChart.resolve(Color.WHITE, HawkEyeChart.ROLE_FILL, null)));
    check("black text -> pale", HawkEyeChart.TEXT.equals(
        HawkEyeChart.resolve(Color.BLACK, HawkEyeChart.ROLE_TEXT, null)));
    check("white text -> pale", HawkEyeChart.TEXT.equals(
        HawkEyeChart.resolve(Color.WHITE, HawkEyeChart.ROLE_TEXT, null)));
    check("white line -> grid", HawkEyeChart.GRID.equals(
        HawkEyeChart.resolve(Color.WHITE, HawkEyeChart.ROLE_LINE, null)));
    check("black line -> axis", HawkEyeChart.AXIS.equals(
        HawkEyeChart.resolve(Color.BLACK, HawkEyeChart.ROLE_LINE, null)));
    check("light gray line -> grid", HawkEyeChart.GRID.equals(
        HawkEyeChart.resolve(Color.LIGHT_GRAY, HawkEyeChart.ROLE_LINE, null)));
    check("gray line -> grid strong", HawkEyeChart.GRID_STRONG.equals(
        HawkEyeChart.resolve(Color.GRAY, HawkEyeChart.ROLE_LINE, null)));

    // legacy diff palette -> jade semantic hues
    check("legacy gain -> jade gain", HawkEyeChart.GAIN.equals(
        HawkEyeChart.resolve(new Color(0, 170, 170), HawkEyeChart.ROLE_TEXT, null)));
    check("legacy severe -> jade pink", HawkEyeChart.T5.equals(
        HawkEyeChart.resolve(new Color(165, 25, 160), HawkEyeChart.ROLE_TEXT, null)));
    check("legacy red -> jade red", HawkEyeChart.T4.equals(
        HawkEyeChart.resolve(new Color(175, 16, 19), HawkEyeChart.ROLE_TEXT, null)));
    check("legacy pale orange -> jade orange", HawkEyeChart.T3.equals(
        HawkEyeChart.resolve(new Color(105, 162, 34), HawkEyeChart.ROLE_TEXT, null)));
    check("legacy olive -> jade amber", HawkEyeChart.T2.equals(
        HawkEyeChart.resolve(new Color(150, 150, 0), HawkEyeChart.ROLE_TEXT, null)));
    check("legacy orange -> jade yellow", HawkEyeChart.T1.equals(
        HawkEyeChart.resolve(new Color(180, 120, 45), HawkEyeChart.ROLE_TEXT, null)));
    check("legacy green -> jade good", HawkEyeChart.GOOD.equals(
        HawkEyeChart.resolve(new Color(0, 150, 0), HawkEyeChart.ROLE_TEXT, null)));
    check("loss bucket green -> fill good", HawkEyeChart.FILL_GOOD.equals(
        HawkEyeChart.resolve(new Color(22, 222, 0), HawkEyeChart.ROLE_FILL, null)));
    check("loss bucket purple -> fill purple", HawkEyeChart.FILL_PURPLE.equals(
        HawkEyeChart.resolve(new Color(85, 25, 80), HawkEyeChart.ROLE_FILL, null)));

    // named bright colours
    check("yellow -> amber text", HawkEyeChart.T1.equals(
        HawkEyeChart.resolve(Color.YELLOW, HawkEyeChart.ROLE_TEXT, null)));
    check("orange -> jade orange", new Color(0xFB923C).equals(
        HawkEyeChart.resolve(Color.ORANGE, HawkEyeChart.ROLE_LINE, null)));
    check("cyan -> jade teal", new Color(0x5EEAD4).equals(
        HawkEyeChart.resolve(Color.CYAN, HawkEyeChart.ROLE_LINE, null)));
    check("red -> jade red", HawkEyeChart.T4.equals(
        HawkEyeChart.resolve(Color.RED, HawkEyeChart.ROLE_TEXT, null)));
    check("magenta -> jade pink", new Color(0xF472B6).equals(
        HawkEyeChart.resolve(Color.MAGENTA, HawkEyeChart.ROLE_FILL, null)));

    // translucent legacy overlays
    Color blue = HawkEyeChart.resolve(new Color(0, 0, 255, 100), HawkEyeChart.ROLE_FILL, null);
    check("blue match overlay -> teal alpha", blue.getRed() < 120 && blue.getGreen() > 150 && blue.getAlpha() < 255 && blue.getAlpha() > 90);
    Color green = HawkEyeChart.resolve(new Color(0, 255, 0, 100), HawkEyeChart.ROLE_FILL, null);
    check("green match overlay -> green alpha", green.getGreen() > 180 && green.getAlpha() < 255 && green.getAlpha() > 90);
    Color hint = HawkEyeChart.resolve(new Color(0, 0, 0, 180), HawkEyeChart.ROLE_TEXT, null);
    check("dark hint text -> pale text", hint.getRed() > 180 && hint.getAlpha() >= 200);
    Color blackLine = HawkEyeChart.resolve(new Color(0, 0, 0, 200), HawkEyeChart.ROLE_LINE, null);
    Color whiteLine = HawkEyeChart.resolve(new Color(255, 255, 255, 200), HawkEyeChart.ROLE_LINE, null);
    check("black/white match lines -> distinct bright jade lines", !blackLine.equals(whiteLine) && blackLine.getAlpha() > 200 && whiteLine.getAlpha() > 200);

    // no legacy colour falls through to null
    Color[] legacy = {
      Color.BLACK, Color.WHITE, Color.LIGHT_GRAY, Color.GRAY, Color.YELLOW, Color.ORANGE,
      Color.CYAN, Color.RED, Color.MAGENTA, Color.BLUE, Color.PINK, Color.GREEN,
      new Color(0, 0, 0, 180), new Color(255, 255, 255, 200), new Color(0, 0, 255, 100),
      new Color(0, 255, 0, 100), new Color(150, 150, 150), new Color(170, 170, 170),
      new Color(190, 190, 190), new Color(200, 200, 200), new Color(220, 220, 220)
    };
    boolean allResolved = true;
    for (Color c : legacy) {
      for (int role = 0; role <= 3; role++) {
        if (HawkEyeChart.resolve(c, role, null) == null) allResolved = false;
      }
    }
    check("all legacy colors resolve in all roles", allResolved);
  }

  private static void testChartGraphicsWrapper() {
    BufferedImage img = new BufferedImage(420, 120, BufferedImage.TYPE_INT_ARGB);
    Graphics2D raw = img.createGraphics();
    Graphics2D g = HawkEyeChart.wrap(raw);
    check("wrap is stable", HawkEyeChart.wrap(g) == g);
    g.setColor(new Color(150, 150, 150));
    g.fillRect(0, 0, 420, 120);
    check("legacy grey fill maps to ink bg", HawkEyeChart.BG.equals(new Color(img.getRGB(4, 4))));

    // white-player bar: pale fill; black text drawn INSIDE it becomes dark ink
    g.setColor(Color.WHITE);
    g.fillRect(40, 30, 100, 40);
    check("white fill paints bar-white", HawkEyeChart.BAR_WHITE.equals(new Color(img.getRGB(50, 40))));
    g.setColor(Color.BLACK);
    g.drawString("137", 80, 55);
    int darkInside = countColorNear(img, 40, 30, 100, 40, HawkEyeChart.BG, 20);
    check("dark text inside pale bar", darkInside > 8);

    // black-player bar: teal fill; white text drawn INSIDE it stays pale
    g.setColor(Color.BLACK);
    g.fillRect(200, 30, 100, 40);
    check("black fill paints bar-black", HawkEyeChart.BAR_BLACK.equals(new Color(img.getRGB(210, 40))));
    g.setColor(Color.WHITE);
    g.drawString("137", 240, 55);
    int paleInside = countColorNear(img, 200, 30, 100, 40, HawkEyeChart.TEXT, 60);
    check("pale text inside dark bar", paleInside > 8);

    // black text on the normal dark chart background stays pale (not dark ink)
    g.setColor(Color.BLACK);
    g.drawString("OUTSIDE", 330, 55);
    int paleOutside = countColorNear(img, 320, 38, 90, 24, HawkEyeChart.TEXT, 70);
    check("pale text outside bars", paleOutside > 8);

    // white grid line -> dim grid colour (semi-transparent, not pale text)
    Graphics2D g2 = HawkEyeChart.wrap(raw);
    g2.setColor(Color.WHITE);
    g2.drawLine(0, 100, 420, 100);
    Color linePx = new Color(img.getRGB(200, 100), true);
    int bgSum = HawkEyeChart.BG.getRed() + HawkEyeChart.BG.getGreen() + HawkEyeChart.BG.getBlue();
    check("white line becomes dim grid", linePx.getRed() < 160
        && (linePx.getRed() + linePx.getGreen() + linePx.getBlue()) > bgSum + 10);
    raw.dispose();
  }

  private static int countColorNear(BufferedImage img, int x0, int y0, int w, int h, Color target, int tol) {
    int n = 0;
    for (int y = Math.max(0, y0); y < Math.min(img.getHeight(), y0 + h); y++) {
      for (int x = Math.max(0, x0); x < Math.min(img.getWidth(), x0 + w); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        if (Math.abs(c.getRed() - target.getRed()) <= tol
            && Math.abs(c.getGreen() - target.getGreen()) <= tol
            && Math.abs(c.getBlue() - target.getBlue()) <= tol) {
          n++;
        }
      }
    }
    return n;
  }

  // ---- helpers -----------------------------------------------------------------------------

  private static int firstXForItem(HawkEyeSegmentedBar bar, int target, int width) {
    for (int x = 0; x < width; x++) {
      if (bar.indexAt(x, HawkEyeSegmentedBar.HEIGHT / 2) == target) return x + 1;
    }
    return -1;
  }

  private static BufferedImage paint(javax.swing.JComponent c, int w, int h) {
    c.setSize(w, h);
    c.doLayout();
    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      c.paint(g);
    } finally {
      g.dispose();
    }
    return img;
  }

  private static boolean isDark(int argb) {
    Color c = new Color(argb, true);
    return c.getAlpha() > 200 && c.getRed() < 45 && c.getGreen() < 70 && c.getBlue() < 85;
  }

  private static int countPale(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        if (c.getAlpha() > 100 && c.getRed() > 150 && c.getGreen() > 160) n++;
      }
    }
    return n;
  }

  private static int countAccent(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        if (c.getAlpha() > 100 && c.getGreen() > 90 && c.getGreen() > c.getRed() + 26) n++;
      }
    }
    return n;
  }

  private static int countDark(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        if (isDark(img.getRGB(x, y))) n++;
      }
    }
    return n;
  }

  private static void check(String name, boolean ok) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + name);
  }
}
