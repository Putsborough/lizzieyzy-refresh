import featurecat.lizzie.analysis.MoveData;
import featurecat.lizzie.ui.data.CandidateListBuilder;
import featurecat.lizzie.ui.data.CandidateListModel;
import featurecat.lizzie.ui.data.CandidateListPanel;
import featurecat.lizzie.ui.data.DataPalette;
import featurecat.lizzie.ui.data.DataState;
import featurecat.lizzie.ui.data.DataTheme;
import featurecat.lizzie.ui.data.PositionSummary;
import featurecat.lizzie.ui.data.PositionSummaryBar;
import featurecat.lizzie.ui.workbench.WorkbenchGeometry;
import featurecat.lizzie.ui.workbench.WorkbenchScrollBarUI;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;

/**
 * Headless integration checks for the task-7 Studio rail wiring: geometry rects, the candidate panel
 * embedded in a JScrollPane at those rects, dense summary fitting the geometry heights, the dar
 * scrollbar UI, and the click-row mapping used by the LizzieFrame bridge.
 *
 * <p>Run from the repo root with the classpath that includes build/classes + ui/data (jar/classes).
 */
public class StudioDataIntegrationTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    System.setProperty("java.awt.headless", "true");
    testCompactGeometryAndEmbeddedCandidate();
    testWideGeometryAndDenseSummary();
    testScrollbarUI();
    System.out.println("StudioDataIntegrationTest OK: " + checks + " assertions passed");
  }

  private static void check(boolean c, String msg) {
    checks++;
    if (!c) throw new AssertionError(msg);
  }

  private static Color rgb(int v) {
    return new Color((v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF);
  }

  private static MoveData mv(String coord, double wr, int visits, double score, int order, String... pv) {
    MoveData m = new MoveData();
    m.coordinate = coord;
    m.winrate = wr;
    m.playouts = visits;
    m.scoreMean = score;
    m.order = order;
    m.variation = new ArrayList<String>(Arrays.asList(pv));
    m.isKataData = true;
    return m;
  }

  private static CandidateListModel model() {
    List<MoveData> moves = new ArrayList<MoveData>();
    moves.add(mv("Q16", 62.4, 12345, 2.4, 0, "Q16", "D4", "Q4", "D16", "C6"));
    moves.add(mv("D4", 61.8, 8120, 2.1, 1, "D4", "Q16", "Q4"));
    moves.add(mv("Q4", 60.9, 3450, 1.8, 2, "Q4", "Q16", "D16"));
    moves.add(mv("R14", 55.6, 1500, -0.8, 3, "R14", "Q16", "D4"));
    moves.add(mv("C6", 59.9, 700, 1.2, 4, "C6", "Q16"));
    moves.add(mv("R4", 58.4, 500, 0.9, 5, "R4", "Q16"));
    moves.add(mv("C10", 57.0, 300, 0.6, 6, "C10", "Q16"));
    moves.add(mv("Q12", 56.2, 120, 0.3, 7, "Q12", "Q16"));
    CandidateListBuilder.Input in = CandidateListBuilder.Input.of(moves, true);
    in.hasScore = true;
    in.moveNumber = 42;
    in.played = CandidateListBuilder.PlayedMove.of("R14", false, 44.4, 1.0, 1600);
    return CandidateListBuilder.build(in);
  }

  private static PositionSummary summary() {
    return PositionSummary.builder()
        .moveNumber(42)
        .blackToPlay(true)
        .blackWinrate(56.2)
        .whiteWinrate(43.8)
        .previousBlackWinrate(54.9)
        .lead(1.6)
        .stdev(0.9)
        .deltaAvailable(true)
        .deltaWinratePp(1.3)
        .deltaLead(0.4)
        .lastMoveLabel("R14")
        .lastMoveCandidateNo(4)
        .build();
  }

  private static void layoutTree(Component c) {
    if (c instanceof Container) {
      Container ct = (Container) c;
      ct.doLayout();
      for (int i = 0; i < ct.getComponentCount(); i++) layoutTree(ct.getComponent(i));
    }
  }

  private static BufferedImage paint(Component c, int w, int h) {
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
    int n = 0;
    for (int y = 0; y < a.getHeight(); y++)
      for (int x = 0; x < a.getWidth(); x++) if (a.getRGB(x, y) != b.getRGB(x, y)) n++;
    return n;
  }

  private static int nonBg(BufferedImage img, int x0, int y0, int x1, int y1, int bg) {
    int n = 0;
    for (int y = Math.max(0, y0); y < Math.min(img.getHeight(), y1); y++)
      for (int x = Math.max(0, x0); x < Math.min(img.getWidth(), x1); x++)
        if (img.getRGB(x, y) != bg) n++;
    return n;
  }

  private static void testCompactGeometryAndEmbeddedCandidate() {
    WorkbenchGeometry.Input in = new WorkbenchGeometry.Input(1065, 588);
    WorkbenchGeometry.Rects r = WorkbenchGeometry.compute(in);
    check(r != null, "Studio geometry available at 1065x588");
    check(r.candidates.width >= 260, "compact candidates rail >= 260 px (" + r.candidates.width + ")");
    check(r.candidates.height >= 90, "compact candidates content has usable height (" + r.candidates.height + ")");
    check(r.positionSummary.width == r.candidates.width, "summary spans the rail inner width");
    check(r.positionSummary.height >= 56 && r.positionSummary.height <= 100,
        "compact summary rect height in expected range (" + r.positionSummary.height + ")");
    check(WorkbenchGeometry.isSet(r.chart), "chart rect present");
    check(r.candidates.x + r.candidates.width <= r.candidatesCard.x + r.candidatesCard.width,
        "candidates content inside card");

    CandidateListPanel panel = new CandidateListPanel(DataTheme.dark());
    panel.setShowHeader(false);
    panel.setPaintSurface(false);
    panel.setModel(model());
    check(panel.isOpaque(), "embedded candidate panel is opaque (no transparency over cached image)");
    check(!panel.isShowHeader(), "embedded candidate panel hides its own header (shell heading owns it)");

    JScrollPane sp =
        new JScrollPane(
            panel,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    sp.setBorder(null);
    sp.setOpaque(true);
    sp.setBackground(DataPalette.DARK.embeddedInk);
    sp.getViewport().setOpaque(true);
    sp.getViewport().setBackground(DataPalette.DARK.embeddedInk);
    sp.setSize(r.candidates.width, r.candidates.height);
    layoutTree(sp);

    int viewW = sp.getViewport().getWidth();
    check(viewW > 200 && viewW < r.candidates.width, "viewport width accounts for the always-on scrollbar (" + viewW + ")");
    check(panel.getWidth() == viewW, "Scrollable tracks viewport width (" + panel.getWidth() + " vs " + viewW + ")");
    check(panel.getHeight() > sp.getViewport().getHeight(), "8 candidate cards overflow the compact viewport and scroll (" + panel.getHeight() + " > " + sp.getViewport().getHeight() + ")");
    check(panel.getWidth() < 300, "compact row metrics selected from actual viewport width");
    check(panel.rowIndexAt(4) == 0, "row 0 hit at top when header is hidden");
    check(panel.rowIndexAt(38) == 1, "row 1 hit at 38 px (compact row height)");
    check(panel.rowIndexAt(37) == 0, "row bounds respect compact row height");
    check(panel.rowIndexAt(panel.getHeight() + 20) == -1, "below the last row is not hittable");

    BufferedImage img = paint(sp, r.candidates.width, r.candidates.height);
    int ink = DataPalette.DARK.embeddedInk.getRGB();
    check(img.getRGB(2, 2) == ink, "embedded ink fills the scroll viewport background");
    check(nonBg(img, 0, 0, r.candidates.width, r.candidates.height, rgb(0x08141A).getRGB()) > 1000,
        "candidate list paints content inside the compact viewport");

    // Scroll and verify different content appears.
    sp.getViewport().setViewPosition(new Point(0, 140));
    layoutTree(sp);
    BufferedImage scrolled = paint(sp, r.candidates.width, r.candidates.height);
    check(diff(img, scrolled) > 500, "scrolling the viewport reveals different candidate rows");
    sp.getViewport().setViewPosition(new Point(0, 0));
    layoutTree(sp);

    // Selection + hover + click callback by row index (the host bridge consumes this index).
    final int[] clicked = {-99, -99};
    panel.setOnCandidateClicked(idx -> clicked[0] = idx);
    panel.setOnCandidateRightClicked(idx -> clicked[1] = idx);
    int row1Y = panel.rowIndexAt(38) * 38 + 19;
    panel.mouseClicked(new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 80, row1Y, 1, false, MouseEvent.BUTTON1));
    check(clicked[0] == 1, "left click reports row index 1 to the host bridge (got " + clicked[0] + ")");
    check("D4".equals(panel.getSelectedCoord()), "left click auto-selects that row's coordinate");
    panel.mouseClicked(new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 80, row1Y, 1, false, MouseEvent.BUTTON3));
    check(clicked[1] == 1, "right click reports row index 1 to the host bridge");
    panel.setSelectedCoord("R14");
    check("R14".equals(panel.getSelectedCoord()), "host can set selection by coordinate");
    panel.setSelectedCoord(null);
    check(panel.getSelectedCoord() == null, "host can clear selection");
  }

  private static void testWideGeometryAndDenseSummary() {
    WorkbenchGeometry.Input in = new WorkbenchGeometry.Input(1600, 888);
    WorkbenchGeometry.Rects r = WorkbenchGeometry.compute(in);
    check(r != null && r.wide, "Studio geometry available and wide at 1600x888");
    check(r.candidates.width >= 380, "wide candidates rect is roomy (" + r.candidates.width + ")");
    check(r.positionSummary.height >= 80, "wide summary rect height (" + r.positionSummary.height + ")");
    check(WorkbenchGeometry.isSet(r.chart), "wide chart rect present");

    // Candidate panel at wide rect in a scroll pane.
    CandidateListPanel panel = new CandidateListPanel(DataTheme.dark());
    panel.setShowHeader(false);
    panel.setPaintSurface(false);
    panel.setModel(model());
    JScrollPane sp =
        new JScrollPane(
            panel,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    sp.setBorder(null);
    sp.setBackground(DataPalette.DARK.embeddedInk);
    sp.getViewport().setBackground(DataPalette.DARK.embeddedInk);
    sp.setSize(r.candidates.width, r.candidates.height);
    layoutTree(sp);
    BufferedImage candImg = paint(sp, r.candidates.width, r.candidates.height);
    check(nonBg(candImg, 0, 0, r.candidates.width, r.candidates.height, rgb(0x08141A).getRGB()) > 2000,
        "wide candidate panel paints rows");

    // Summary at the wide rect height 92: natural height is larger, so dense mode must engage.
    PositionSummaryBar bar = new PositionSummaryBar(DataTheme.dark());
    bar.setPaintSurface(false);
    bar.setModel(summary());
    bar.setSize(r.positionSummary.width, r.positionSummary.height);
    int natural = bar.preferredHeight(r.positionSummary.width);
    check(natural > r.positionSummary.height, "wide summary natural height (" + natural + ") > geometry rect (" + r.positionSummary.height + "), dense mode required");
    check(bar.usedHeight(r.positionSummary.width, r.positionSummary.height) == r.positionSummary.height,
        "usedHeight matches the geometry rect when dense");
    BufferedImage compactH = paint(bar, r.positionSummary.width, r.positionSummary.height);
    int ink = DataPalette.DARK.embeddedInk.getRGB();
    check(compactH.getRGB(2, 2) == ink, "summary embeds on solid ink (opaque)");
    int bg = rgb(0x08141A).getRGB();
    check(nonBg(compactH, 0, 0, r.positionSummary.width, r.positionSummary.height, bg) > 1500,
        "dense summary paints hero + bar + meta inside the geometry height");
    check(nonBg(compactH, 8, r.positionSummary.height - 22, r.positionSummary.width - 8, r.positionSummary.height - 2, bg) > 30,
        "dense summary meta line stays inside the rect bottom");
    check(bar.isOpaque(), "embedded summary is opaque");

    // Compact summary rect 64 px: dense/tight layout must still paint hero + bar + meta.
    PositionSummaryBar bar2 = new PositionSummaryBar(DataTheme.dark());
    bar2.setPaintSurface(false);
    bar2.setModel(summary());
    int smallH = r.positionSummary.height > 64 ? 64 : r.positionSummary.height;
    bar2.setSize(r.positionSummary.width, smallH);
    check(bar2.preferredHeight(r.positionSummary.width) > smallH, "summary natural height > 64 px compact rect");
    BufferedImage small = paint(bar2, r.positionSummary.width, smallH);
    check(small.getRGB(2, 2) == ink, "compact dense summary fills ink");
    check(nonBg(small, 0, 0, r.positionSummary.width, smallH, bg) > 800, "compact dense summary paints within 64 px");
    check(nonBg(small, 4, smallH - 20, r.positionSummary.width - 4, smallH - 1, bg) > 20,
        "compact dense summary meta line stays inside the 64 px rect");

    // Provisional / waiting states must also fit 64 px without throwing.
    PositionSummaryBar p = new PositionSummaryBar(DataTheme.dark());
    p.setPaintSurface(false);
    p.setModel(
        PositionSummary.builder().provisional(true).moveNumber(43).blackToPlay(false)
            .blackWinrate(57.5).whiteWinrate(42.5).lead(1.2).lastMoveLabel("Q16").lastMoveCandidateNo(1).build());
    BufferedImage prov = paint(p, r.positionSummary.width, smallH);
    check(nonBg(prov, 0, 0, r.positionSummary.width, smallH, bg) > 800, "provisional dense summary paints");
    p.setModel(PositionSummary.waiting(43, false));
    BufferedImage waitImg = paint(p, r.positionSummary.width, smallH);
    check(nonBg(waitImg, 0, 0, r.positionSummary.width, smallH, bg) > 400, "waiting dense summary paints");
  }

  private static void testScrollbarUI() {
    JScrollBar bar = new JScrollBar(JScrollBar.VERTICAL);
    bar.setUI(new WorkbenchScrollBarUI());
    bar.setUnitIncrement(24);
    bar.setValues(0, 20, 0, 120);
    bar.setSize(8, 120);
    bar.doLayout(); // BasicScrollBarUI (LayoutManager) computes the thumb bounds here
    BufferedImage img = new BufferedImage(8, 120, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setColor(new Color(0x08141A));
    g.fillRect(0, 0, 8, 120);
    bar.paint(g);
    g.dispose();
    Color track = img.getRGB(1, 100) == 0 ? null : new Color(img.getRGB(1, 100), true);
    check(track != null, "scrollbar painted");
    check(track.getRed() < 60 && track.getGreen() < 80, "Studio scrollbar track is dark, not the legacy light track (" + track + ")");
    int nonTrack = 0;
    for (int y = 0; y < 120; y++) {
      Color c = new Color(img.getRGB(4, y), true);
      if (c.getRed() > 40 || c.getGreen() > 60) nonTrack++;
    }
    check(nonTrack > 10, "scrollbar paints a visible dark-jade thumb (" + nonTrack + " px)");
  }
}
