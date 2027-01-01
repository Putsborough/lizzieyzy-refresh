import featurecat.lizzie.ui.data.DataFonts;
import featurecat.lizzie.ui.data.DataPainting;
import featurecat.lizzie.ui.data.DataPalette;
import featurecat.lizzie.ui.data.DataState;
import featurecat.lizzie.ui.data.DataStrings;
import featurecat.lizzie.ui.data.DataTheme;
import featurecat.lizzie.ui.data.VariationHiddenBranch;
import featurecat.lizzie.ui.data.VariationNodeView;
import featurecat.lizzie.ui.data.VariationTimelineBuilder;
import featurecat.lizzie.ui.data.VariationTimelineModel;
import featurecat.lizzie.ui.data.VariationTimelinePanel;
import featurecat.lizzie.ui.data.Verdicts;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;

/**
 * Headless tests + visual preview for the standalone Jade Ink VariationTimeline (task-12).
 *
 * <p>Sample tree: 12-move main line (root + m1..m12), a 5-move variation at m4 (a5..a9), a 2-move
 * sub-variation off a6 (b7..b8, current = b8), plus two extra branches (c5..c6 at m4 and d10..d11 at
 * m9) that must be collapsed into +N chips behind the 3-lane cap. Verdicts, comments, winrate/lead
 * and an unanalyzed node are seeded so the preview exercises every visual state.
 */
public class VariationTimelineTest {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    System.setProperty("java.awt.headless", "true");
    DataFonts.setFamily("Dialog");

    testLayout();
    testLaneCapAndCurrentInMain();
    testPaintAndHitMap();
    testInteraction();
    testHoverAndChip();
    testHostCallbacksNarrowAndAutoScroll();
    testAutoScrollAndViewport();
    testStatesAndThemes();

    File out = new File(args.length > 0 ? args[0] : "docs/screenshots/variation-preview.png");
    writePreview(out);
    System.out.println("VariationTimelineTest OK: " + checks + " assertions; preview: " + out.getPath());
  }

  private static void check(boolean c, String msg) {
    checks++;
    if (!c) throw new AssertionError(msg);
  }

  private static Color rgb(int v) {
    return new Color((v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF);
  }

  private static double r1(double v) {
    return Math.round(v * 10.0) / 10.0;
  }

  // ---------------------------------------------------------------- sample tree

  private static VariationTimelineBuilder.Node nd(
      int id, int move, String coord, int verdict, boolean comment, double wr, double lead) {
    VariationTimelineBuilder.Node n = new VariationTimelineBuilder.Node(id, move, coord);
    n.verdict = verdict;
    n.hasComment = comment;
    n.moverBlack = (move % 2 == 1);
    n.blackWinrate = wr;
    n.blackLead = lead;
    n.payload = "n:" + id;
    return n;
  }

  private static double wr(int move, double offset) {
    return r1(50.0 + 7.0 * Math.sin(move / 4.0) - 0.25 * move + offset);
  }

  private static double ld(int move, double offset) {
    return r1(4.0 * Math.sin(move / 5.5) - 0.12 * move + offset);
  }

  private static final int CURRENT_ID = 202;

  private static VariationTimelineBuilder.Node sampleRoot() {
    VariationTimelineBuilder.Node root = nd(0, 0, "", 0, false, Double.NaN, Double.NaN);
    root.moverBlack = false;

    String[] coords = {"Q16", "D4", "Q4", "D16", "C6", "R14", "R4", "C10", "Q12", "F3", "O3", "D6"};
    VariationTimelineBuilder.Node[] main = new VariationTimelineBuilder.Node[13];
    main[0] = root;
    for (int m = 1; m <= 12; m++) {
      int verdict = 0;
      if (m == 3) verdict = 1;
      if (m == 5) verdict = 2;
      if (m == 9) verdict = 3;
      if (m == 11) verdict = 1;
      boolean comment = m == 3 || m == 10;
      double w = (m == 7) ? Double.NaN : wr(m, 0);
      double l = (m == 7) ? Double.NaN : ld(m, 0);
      main[m] = nd(m, m, coords[m - 1], verdict, comment, w, l);
      main[m - 1].add(main[m]);
    }

    // Variation A: a5..a9 attached to main m4 (children order: main m5, a5, hidden c5).
    VariationTimelineBuilder.Node a5 = nd(101, 5, "C3", 0, false, wr(5, 1.5), ld(5, 1.0));
    VariationTimelineBuilder.Node a6 = nd(102, 6, "C17", 0, true, wr(6, 1.5), ld(6, 1.0));
    VariationTimelineBuilder.Node a7 = nd(103, 7, "R3", 2, false, wr(7, 1.5), ld(7, 1.0));
    VariationTimelineBuilder.Node a8 = nd(104, 8, "R17", 1, false, wr(8, 1.5), ld(8, 1.0));
    VariationTimelineBuilder.Node a9 = nd(105, 9, "C4", 0, false, wr(9, 1.5), ld(9, 1.0));
    a5.add(a6);
    a6.add(a7);
    a7.add(a8);
    a8.add(a9);
    main[4].add(a5);

    // Hidden branch B at m4: c5 -> c6.
    VariationTimelineBuilder.Node c5 = nd(301, 5, "R6", 0, false, wr(5, -1.0), ld(5, -1.0));
    VariationTimelineBuilder.Node c6 = nd(302, 6, "O5", 0, false, wr(6, -1.0), ld(6, -1.0));
    c5.add(c6);
    main[4].add(c5);

    // Variation A2: b7 -> b8 attached to a6 after a7; b8 is the current node.
    VariationTimelineBuilder.Node b7 = nd(201, 7, "D4", 0, false, wr(7, 0.6), ld(7, 0.4));
    VariationTimelineBuilder.Node b8 = nd(202, 8, "Q16", 3, true, wr(8, 0.6), ld(8, 0.4));
    b7.add(b8);
    a6.add(b7);

    // Hidden branch C at m9: d10 -> d11.
    VariationTimelineBuilder.Node d10 = nd(401, 10, "F17", 0, false, wr(10, 2.0), ld(10, 2.0));
    VariationTimelineBuilder.Node d11 = nd(402, 11, "D18", 0, false, wr(11, 2.0), ld(11, 2.0));
    d10.add(d11);
    main[9].add(d10);

    return root;
  }

  private static VariationTimelineModel sampleModel() {
    return VariationTimelineBuilder.build(sampleRoot(), CURRENT_ID, 3, rgb(0x5EEAD4));
  }

  private static VariationTimelineModel rootOnlyModel() {
    VariationTimelineBuilder.Node root = nd(0, 0, "", 0, false, Double.NaN, Double.NaN);
    root.moverBlack = false;
    return VariationTimelineBuilder.build(root, 0, 3, rgb(0x5EEAD4));
  }

  private static DataStrings zhStrings() {
    DataStrings s = DataStrings.english();
    s.variationTitle = "\u68cb\u8c31";
    s.variationEmpty = "\u5c1a\u65e0\u68cb\u8c31";
    s.variationError = "\u68cb\u8c31\u6811\u6682\u65f6\u65e0\u6cd5\u663e\u793a";
    s.variationRoot = "\u8d77\u70b9";
    s.variationBranchesUnit = "\u5206\u652f";
    s.variationHiddenHint = "\u53e6\u6709";
    s.movesUnit = "\u624b";
    s.movePrefix = "\u7b2c";
    s.moveSuffix = "\u624b";
    s.blackLabel = "\u9ed1";
    s.whiteLabel = "\u767d";
    s.chartWinrateLegend = "\u9ed1\u80dc\u7387";
    s.leadLabel = "\u9886\u5148";
    s.pointsUnit = "\u76ee";
    s.percentUnit = "%";
    return s;
  }

  // ---------------------------------------------------------------- layout tests

  private static void testLayout() {
    VariationTimelineModel m = sampleModel();
    check(m.state == DataState.READY, "state READY");
    check(m.isReady(), "isReady");
    check(m.nodes.size() == 20, "20 visible nodes, got " + m.nodes.size());
    check(m.laneCount == 3, "3 visible lanes (main + two path branches), got " + m.laneCount);
    check(m.rowCount == 13, "13 rows incl root, got " + m.rowCount);
    check(m.totalMoves == 12, "totalMoves 12, got " + m.totalMoves);
    check(m.branchCount == 4, "4 branches in full tree, got " + m.branchCount);
    check(m.hiddenBranches.size() == 2, "2 hidden branch roots, got " + m.hiddenBranches.size());
    check(m.currentId == CURRENT_ID && m.currentNode() != null, "current node present");
    check(m.currentNode().moveNumber == 8 && m.currentNode().coord.equals("Q16"), "current is b8 Q16");
    check(m.currentNode().current && m.currentNode().onCurrentPath, "current flags");

    VariationNodeView root = m.node(0);
    check(root != null && root.root && root.row == 0 && root.lane == 0, "root row 0 lane 0");
    check(root.onCurrentPath && root.current == false, "root lies on current path");
    check(root.mainTrunk, "root main trunk");
    check(m.node(1).mainTrunk && m.node(12).mainTrunk, "main line nodes are mainTrunk");
    check(!m.node(101).mainTrunk && !m.node(201).mainTrunk, "variation nodes are not mainTrunk");

    // Lanes/rows: main m5 lane0 row5; a5 lane1 row5; a7 lane1 row7; b7 lane2 row7; b8 lane2 row8.
    check(m.node(5).lane == 0 && m.node(5).row == 5, "m5 lane0 row5");
    check(m.node(101).lane == 1 && m.node(101).row == 5, "a5 lane1 row5");
    check(m.node(103).lane == 1 && m.node(103).row == 7, "a7 lane1 row7");
    check(m.node(201).lane == 2 && m.node(201).row == 7, "b7 lane2 row7");
    check(m.node(202).lane == 2 && m.node(202).row == 8, "b8 lane2 row8");

    // Current path: root, m1..m4, a5, a6, b7, b8.
    int[] onPath = {0, 1, 2, 3, 4, 101, 102, 201, 202};
    int[] offPath = {5, 6, 7, 8, 9, 10, 11, 12, 103, 104, 105};
    for (int id : onPath) check(m.node(id).onCurrentPath, "onCurrentPath " + id);
    for (int id : offPath) check(!m.node(id).onCurrentPath, "off current path " + id);
    for (int id : offPath) check(!m.node(id).current, "not current " + id);

    // Hidden branches attached to main m4 (R6) and main m9 (F17); children order counts.
    VariationNodeView m4 = m.node(4);
    check(m4.hiddenBranches.size() == 1, "m4 has one hidden branch (+1 chip)");
    check(m4.hiddenBranches.get(0).moveNumber == 5 && m4.hiddenBranches.get(0).coord.equals("R6"), "hidden c5 on m4");
    check("n:301".equals(m4.hiddenBranches.get(0).payload), "hidden payload is branch root");
    check(m4.hiddenBranches.get(0).parentId == 4, "hidden parentId 4");
    check(m4.childCount == 3 && m4.visibleChildCount == 2 && m4.fork, "m4 children: 3 total, 2 visible, fork");
    VariationNodeView m9 = m.node(9);
    check(m9.hiddenBranches.size() == 1 && m9.hiddenBranches.get(0).coord.equals("F17"), "hidden d10 on m9");
    check(m9.childCount == 2 && m9.visibleChildCount == 1 && !m9.fork, "m9: 2 total, 1 visible");

    // Hidden nodes are not visible; hidden nodes' unrelated ids absent.
    for (int id : new int[] {301, 302, 401, 402}) check(m.node(id) == null, "hidden node " + id + " not in model");
    // A2 branches are visible (path priority), a6 has two visible children -> fork with no hidden chip.
    check(m.node(102).fork && m.node(102).hiddenBranches.isEmpty(), "a6 fork, no hidden chip");
    check(m.node(5).fork == false && m.node(5).hiddenBranches.isEmpty(), "m5 leaf has neither");

    // Verdicts / comments / data.
    check(m.node(5).verdict == 2 && m.node(9).verdict == 3 && m.node(103).verdict == 2 && m.node(202).verdict == 3, "verdict bands carried");
    check(m.node(3).hasComment && m.node(102).hasComment && m.node(202).hasComment, "comment flags");
    check(!m.node(1).hasComment && !m.node(5).hasComment, "no spurious comments");
    check(!m.node(7).analyzed && Double.isNaN(m.node(7).blackWinrate), "m7 unanalyzed (NaN)");
    check(m.node(1).analyzed && m.node(1).moverBlack, "m1 analyzed, black mover");
    check(!m.node(2).moverBlack, "m2 white mover");
    check(m.node(4).hiddenBranches.size() == 1 && m.node(4).hiddenBranches.get(0).payload != null, "hidden payload kept");

    // Row grouping & order.
    List<VariationNodeView> row5 = m.nodesAtRow(5);
    check(row5.size() == 2 && row5.get(0).id == 5 && row5.get(1).id == 101, "row5 = m5, a5 (lane order)");
    List<VariationNodeView> row7 = m.nodesAtRow(7);
    check(row7.size() == 3 && row7.get(0).id == 7 && row7.get(1).id == 103 && row7.get(2).id == 201,
        "row7 = main m7, a7, b7");
    List<VariationNodeView> row8 = m.nodesAtRow(8);
    check(row8.size() == 3 && row8.get(0).id == 8 && row8.get(1).id == 104 && row8.get(2).id == 202, "row8 = m8, a8, b8");
    for (int i = 1; i < m.nodes.size(); i++) {
      VariationNodeView a = m.nodes.get(i - 1);
      VariationNodeView b = m.nodes.get(i);
      check(a.row < b.row || (a.row == b.row && a.lane <= b.lane), "nodes sorted by row then lane at " + i);
    }
  }

  private static void testLaneCapAndCurrentInMain() {
    // Cap 4: path branches keep lanes 1-2; the first remaining branch (c5, row 5) takes lane 3;
    // the later d10 branch (row 10) is the one left behind the +N chip.
    VariationTimelineModel cap4 = VariationTimelineBuilder.build(sampleRoot(), CURRENT_ID, 4, null);
    check(cap4.laneCount == 4, "cap 4 + 2 path branches -> 4 lanes, got " + cap4.laneCount);
    check(cap4.nodes.size() == 22, "cap 4 shows 22 nodes (20 + c5/c6), got " + cap4.nodes.size());
    check(cap4.node(301) != null && cap4.node(301).lane == 3, "c5 lane3 under cap 4");
    check(cap4.node(401) == null, "d10 still hidden under cap 4");
    check(cap4.node(9).hiddenBranches.size() == 1 && cap4.node(9).hiddenBranches.get(0).coord.equals("F17"),
        "m9 keeps the +1 chip under cap 4");
    check(cap4.node(4).hiddenBranches.isEmpty() && cap4.node(4).visibleChildCount == 3, "m4 all three children visible under cap 4");
    check(cap4.hiddenBranches.size() == 1, "one hidden branch root under cap 4");
    check(cap4.totalMoves == 12 && cap4.branchCount == 4, "totals unchanged with cap 4");

    // Cap 5: both extra branches visible (lanes 3 and 4); no hidden branch, no +N chips.
    VariationTimelineModel cap5 = VariationTimelineBuilder.build(sampleRoot(), CURRENT_ID, 5, null);
    check(cap5.laneCount == 5, "cap 5 -> 5 lanes, got " + cap5.laneCount);
    check(cap5.nodes.size() == 24, "cap 5 shows 24 nodes (all: 13 main + 5 varA + 2 varA2 + 2 varB + 2 varC), got " + cap5.nodes.size());
    check(cap5.hiddenBranches.isEmpty(), "cap 5 has no hidden branches");
    check(cap5.node(301) != null && cap5.node(301).lane == 3, "c5 lane3 under cap 5");
    check(cap5.node(401) != null && cap5.node(401).lane == 4, "d10 lane4 under cap 5");
    check(cap5.node(4).hiddenBranches.isEmpty() && cap5.node(9).hiddenBranches.isEmpty(), "no +N chips under cap 5");

    // Cap 1: path branches are still visible (path never hidden) -> 3 lanes, extra branches hidden.
    VariationTimelineModel cap1 = VariationTimelineBuilder.build(sampleRoot(), CURRENT_ID, 1, null);
    check(cap1.laneCount == 3, "cap 1 still shows path branches in 3 lanes, got " + cap1.laneCount);
    check(cap1.node(202) != null && cap1.node(202).onCurrentPath, "current stays visible under cap 1");
    check(cap1.hiddenBranches.size() == 2, "extra branches hidden under cap 1");

    // Current on main line (m9): no path branches; branches fill lanes 1..2 by row order.
    VariationTimelineModel mainCur = VariationTimelineBuilder.build(sampleRoot(), 9, 3, null);
    check(mainCur.currentId == 9 && mainCur.currentNode().moveNumber == 9, "current m9");
    check(mainCur.laneCount == 3, "current-in-main: 3 lanes");
    check(mainCur.node(101) != null && mainCur.node(101).lane == 1, "a5 gets lane1 (first other branch by row)");
    check(mainCur.node(301) != null && mainCur.node(301).lane == 2, "c5 gets lane2");
    check(mainCur.node(201) == null, "b7 hidden under cap 3 when not on current path");
    check(mainCur.node(401) == null, "d10 hidden under cap 3 when not on current path");
    check(mainCur.hiddenBranches.size() == 2, "hidden branches = b7 (on a6) + d10 (on m9)");
    check(mainCur.node(102).hiddenBranches.size() == 1 && "D4".equals(mainCur.node(102).hiddenBranches.get(0).coord),
        "a6 hides b7 (D4)");
    boolean hidB7 = false;
    boolean hidD10 = false;
    for (VariationHiddenBranch hb : mainCur.hiddenBranches) {
      if ("n:201".equals(hb.payload)) hidB7 = true;
      if ("n:401".equals(hb.payload)) hidD10 = true;
    }
    check(hidB7 && hidD10, "hidden b7/d10 payloads remain re-accessible");
    check(mainCur.nodes.get(0).id == 0 && mainCur.node(0).onCurrentPath, "root on path");

    // Unknown current id falls back to root without crashing.
    VariationTimelineModel unknown = VariationTimelineBuilder.build(sampleRoot(), 99999, 3, null);
    check(unknown.currentId == 0 && unknown.currentNode().root, "unknown current → root");
    check(unknown.currentNode().onCurrentPath, "root is on its own path");
    // Null root → empty NO_DATA.
    VariationTimelineModel none = VariationTimelineBuilder.build(null, 0, 3, null);
    check(none.nodes.isEmpty() && none.state == DataState.NO_DATA, "null root → empty model");
    // Empty model helpers.
    check(VariationTimelineModel.empty(DataState.ERROR, "x").errorDetail.equals("x"), "empty(error) carries detail");
  }

  // ---------------------------------------------------------------- paint + hit map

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

  private static int nonBg(BufferedImage img, int x0, int y0, int x1, int y1, int bg) {
    int n = 0;
    for (int y = Math.max(0, y0); y < Math.min(img.getHeight(), y1); y++)
      for (int x = Math.max(0, x0); x < Math.min(img.getWidth(), x1); x++)
        if (img.getRGB(x, y) != bg) n++;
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

  private static int countVerdict(BufferedImage img) {
    // orange / red / lime verdict fills (not the jade accent, not neutral greys)
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        int r = c.getRed(), g = c.getGreen(), b = c.getBlue();
        boolean orange = r > 190 && g > 70 && g < 190 && b < 100;
        boolean red = r > 190 && g < 140 && b < 140 && r > g + 60;
        boolean lime = g > 160 && r > 100 && r < 190 && b < 110;
        if (orange || red || lime) n++;
      }
    }
    return n;
  }

  private static void testPaintAndHitMap() {
    DataStrings zh = zhStrings();
    VariationTimelinePanel p = new VariationTimelinePanel(DataTheme.dark());
    p.setStrings(zh);
    p.setShowHeader(true);
    p.setShowReadout(true);
    p.setModel(sampleModel());
    int w = 340;
    int h = p.preferredHeight(w);
    check(h == 32 + 20 + 6 + 13 * 26 + 8, "regular preferred height (32+20+6+13*26+8), got " + h);
    BufferedImage img = paint(p, w, h);
    int bg = rgb(0x08141A).getRGB();
    check(img.getRGB(w / 2, 2) == DataPalette.DARK.bgSurface.getRGB(), "standalone card surface painted at top");
    check(nonBg(img, 0, 0, w, h, bg) > 3000, "timeline paints content");
    check(countJade(img) > 60, "accent route/current halo/comment rings render jade (" + countJade(img) + " px)");
    check(countVerdict(img) > 30, "verdict fills render orange/red/lime (" + countVerdict(img) + " px)");
    check(nonBg(img, 0, 0, w, 32, bg) > 40, "header strip painted");
    check(nonBg(img, 0, 32, w, 52, bg) > 20, "readout strip painted");
    check(nonBg(img, 0, 126, w, 140, bg) > 10, "edge lines cross the body");

    // Hit map: scan the whole panel; every visible node must be hittable somewhere outside a chip.
    Map<Integer, int[]> nodePts = new HashMap<Integer, int[]>();
    Map<Integer, int[]> chipPts = new HashMap<Integer, int[]>();
    Set<Integer> found = new HashSet<Integer>();
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        int chip = p.chipParentIdAt(x, y);
        if (chip >= 0 && !chipPts.containsKey(chip)) chipPts.put(chip, new int[] {x, y});
        int id = p.nodeIdAt(x, y);
        if (id >= 0) {
          found.add(id);
          if (chip < 0 && !nodePts.containsKey(id)) nodePts.put(id, new int[] {x, y});
        }
      }
    }
    for (VariationNodeView n : p.getModel().nodes) {
      check(found.contains(n.id), "visible node " + n.id + " is hittable");
      check(nodePts.containsKey(n.id), "visible node " + n.id + " has a hit point outside chips");
    }
    for (int hidden : new int[] {301, 302, 401, 402}) check(!found.contains(hidden), "hidden node " + hidden + " not hittable");
    check(!found.contains(999), "unknown id not hittable");
    check(chipPts.size() == 2 && chipPts.containsKey(4) && chipPts.containsKey(9), "both +N chips are hittable (+1 on m4 and m9)");
    check(p.nodeIdAt(2, h - 3) == -1, "bottom padding is not hittable");
    check(p.nodeIdAt(w - 2, h - 3) == -1, "right padding is not hittable");

    // Header/readout visibility toggles affect preferred height.
    p.setShowHeader(false);
    check(p.preferredHeight(w) == h - 32, "showHeader=false removes 32 px");
    p.setShowReadout(false);
    check(p.preferredHeight(w) == h - 32 - 20, "showReadout=false removes 20 px");
    p.setShowHeader(true);
    p.setShowReadout(true);

    // Compact 200 px: all nodes still reachable (3 lanes fit).
    VariationTimelinePanel pc = new VariationTimelinePanel(DataTheme.dark());
    pc.setStrings(zh);
    pc.setShowHeader(true);
    pc.setModel(sampleModel());
    int cw = 200;
    int ch = pc.preferredHeight(cw);
    check(ch == 28 + 18 + 6 + 13 * 22 + 8, "compact preferred height, got " + ch);
    BufferedImage cimg = paint(pc, cw, ch);
    check(nonBg(cimg, 0, 0, cw, ch, bg) > 1500, "compact timeline paints");
    Set<Integer> cFound = new HashSet<Integer>();
    for (int y = 0; y < ch; y++) for (int x = 0; x < cw; x++) { int id = pc.nodeIdAt(x, y); if (id >= 0) cFound.add(id); }
    for (VariationNodeView n : pc.getModel().nodes) check(cFound.contains(n.id), "compact node " + n.id + " hittable");
    // A 200 px compact panel must not show a horizontal scrollbar need: content fits within the width.
    check(cw >= 181, "compact 3-lane content fits 200 px (content ~181 px)");

    // Wide 520 px.
    VariationTimelinePanel pw = new VariationTimelinePanel(DataTheme.dark());
    pw.setStrings(zh);
    pw.setShowHeader(true);
    pw.setModel(sampleModel());
    int wh = pw.preferredHeight(520);
    check(wh == 32 + 20 + 6 + 13 * 28 + 8, "wide preferred height, got " + wh);
    BufferedImage wimg = paint(pw, 520, wh);
    check(nonBg(wimg, 0, 0, 520, wh, bg) > 2500, "wide timeline paints");
    Set<Integer> wFound = new HashSet<Integer>();
    for (int y = 0; y < wh; y += 2) for (int x = 0; x < 520; x += 2) { int id = pw.nodeIdAt(x, y); if (id >= 0) wFound.add(id); }
    for (VariationNodeView n : pw.getModel().nodes) check(wFound.contains(n.id), "wide node " + n.id + " hittable");
  }

  // ---------------------------------------------------------------- interaction

  private static int[] findNode(VariationTimelinePanel p, int id, int w, int h) {
    for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (p.chipParentIdAt(x, y) < 0 && p.nodeIdAt(x, y) == id) return new int[] {x, y};
    return null;
  }

  private static void testInteraction() {
    VariationTimelinePanel p = new VariationTimelinePanel(DataTheme.dark());
    p.setStrings(zhStrings());
    p.setShowHeader(true);
    p.setModel(sampleModel());
    int w = 340;
    int h = p.preferredHeight(w);
    BufferedImage base = paint(p, w, h);

    final int[] moved = {-99};
    final String[] nodePayload = {null};
    final int[] nodeId = {-99};
    final int[] hiddenMove = {-99};
    final String[] hiddenPayload = {null};
    p.setOnMoveChosen(m -> moved[0] = m);
    p.setOnNodeChosen(n -> { nodePayload[0] = (String) n.payload; nodeId[0] = n.id; });
    p.setOnHiddenBranchChosen(hb -> { hiddenMove[0] = hb.moveNumber; hiddenPayload[0] = (String) hb.payload; });

    int[] pt5 = findNode(p, 5, w, h);
    check(pt5 != null, "found hit point for main m5");
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, pt5[0], pt5[1], 1, false, MouseEvent.BUTTON1));
    check(moved[0] == 5, "click m5 → onMoveChosen(5), got " + moved[0]);
    check(nodeId[0] == 5 && "n:5".equals(nodePayload[0]), "rich callback gives view + payload");

    int[] pt202 = findNode(p, 202, w, h);
    check(pt202 != null, "found current node hit point");
    moved[0] = -99;
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, pt202[0], pt202[1], 1, false, MouseEvent.BUTTON1));
    check(moved[0] == 8, "click current b8 → move number 8, got " + moved[0]);
    moved[0] = -99;
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, pt202[0], pt202[1], 1, false, MouseEvent.BUTTON3));
    check(moved[0] == -99, "right click ignored");

    int[] rootPt = findNode(p, 0, w, h);
    check(rootPt != null, "found root hit point");
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, rootPt[0], rootPt[1], 1, false, MouseEvent.BUTTON1));
    check(moved[0] == 0, "click root → move number 0, got " + moved[0]);

    // Hidden branch chip on m4 → c5 ("n:301"), and it must NOT fire onMoveChosen.
    int[] chip4 = null;
    for (int y = 0; y < h && chip4 == null; y++) for (int x = 0; x < w; x++) if (p.chipParentIdAt(x, y) == 4) { chip4 = new int[] {x, y}; break; }
    check(chip4 != null, "found +N chip on m4");
    moved[0] = -99;
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, chip4[0], chip4[1], 1, false, MouseEvent.BUTTON1));
    check(hiddenMove[0] == 5 && "n:301".equals(hiddenPayload[0]), "chip click → hidden c5 (n:301), got " + hiddenMove[0] + "/" + hiddenPayload[0]);
    check(moved[0] == -99, "chip click does not fire onMoveChosen");

    // Hidden branch chip on m9 → d10 ("n:401").
    int[] chip9 = null;
    for (int y = 0; y < h && chip9 == null; y++) for (int x = 0; x < w; x++) if (p.chipParentIdAt(x, y) == 9) { chip9 = new int[] {x, y}; break; }
    check(chip9 != null, "found +N chip on m9");
    hiddenPayload[0] = null;
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, chip9[0], chip9[1], 1, false, MouseEvent.BUTTON1));
    check(hiddenMove[0] == 10 && "n:401".equals(hiddenPayload[0]), "chip m9 → hidden d10 (n:401)");

    // Clicking empty space / header / readout / padding does nothing.
    moved[0] = -99;
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, w - 3, h - 3, 1, false, MouseEvent.BUTTON1));
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 4, 10, 1, false, MouseEvent.BUTTON1));
    check(moved[0] == -99, "empty/header clicks do nothing");
  }

  private static void testHoverAndChip() {
    VariationTimelinePanel p = new VariationTimelinePanel(DataTheme.dark());
    p.setStrings(zhStrings());
    p.setShowHeader(true);
    p.setModel(sampleModel());
    int w = 340;
    int h = p.preferredHeight(w);
    BufferedImage base = paint(p, w, h);

    int[] pt101 = findNode(p, 101, w, h);
    check(pt101 != null, "found a5 hit point");
    p.mouseMoved(new MouseEvent(p, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, pt101[0], pt101[1], 0, false));
    check(p.getHoverNodeId() == 101 && p.getHoverChipParentId() == -1, "hover a5");
    BufferedImage hov = paint(p, w, h);
    check(diff(base, hov) > 30, "hover changes pixels (ring + readout), diff=" + diff(base, hov));

    // Hovering the chip takes precedence and clears the node hover.
    int[] chip4 = null;
    for (int y = 0; y < h && chip4 == null; y++) for (int x = 0; x < w; x++) if (p.chipParentIdAt(x, y) == 4) { chip4 = new int[] {x, y}; break; }
    p.mouseMoved(new MouseEvent(p, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, chip4[0], chip4[1], 0, false));
    check(p.getHoverChipParentId() == 4 && p.getHoverNodeId() == -1, "hover +N chip sets chip parent, clears node");
    BufferedImage chipHov = paint(p, w, h);
    check(diff(hov, chipHov) > 20, "chip hover repaints chip + readout");

    p.mouseExited(new MouseEvent(p, MouseEvent.MOUSE_EXITED, System.currentTimeMillis(), 0, 0, 0, 0, false));
    check(p.getHoverNodeId() == -1 && p.getHoverChipParentId() == -1, "mouse exit clears hover");
    BufferedImage cleared = paint(p, w, h);
    check(diff(base, cleared) == 0, "clearing hover restores base image exactly");

    // Moving to empty space clears hover too.
    p.mouseMoved(new MouseEvent(p, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, pt101[0], pt101[1], 0, false));
    check(p.getHoverNodeId() == 101, "hover set again");
    p.mouseMoved(new MouseEvent(p, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, w - 2, h - 2, 0, false));
    check(p.getHoverNodeId() == -1 && p.getHoverChipParentId() == -1, "moving to empty space clears hover");
  }

  // ---------------------------------------------------------------- scroll / viewport

  private static void testHostCallbacksNarrowAndAutoScroll() throws Exception {
    DataStrings zh = zhStrings();

    // Host callbacks: right-click + wheel on the timeline mirror the old varTreePane.
    VariationTimelinePanel p = new VariationTimelinePanel(DataTheme.dark());
    p.setStrings(zh);
    p.setModel(sampleModel());
    int w = 340;
    int h = p.preferredHeight(w);
    paint(p, w, h);
    final int[] moves = {-1};
    final int[] secondary = {0};
    final int[] wheel = {0};
    p.setOnMoveChosen(m -> moves[0] = m);
    p.setOnSecondaryClick(() -> secondary[0]++);
    p.setOnWheel(e -> wheel[0] = e.getWheelRotation());
    int[] pt5 = findNode(p, 5, w, h);
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, pt5[0], pt5[1], 1, false, MouseEvent.BUTTON1));
    check(moves[0] == 5, "left click still navigates with host callbacks");
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, pt5[0], pt5[1], 1, false, MouseEvent.BUTTON3));
    check(secondary[0] == 1, "right click invokes host secondary handler");
    check(moves[0] == 5, "right click does not navigate");
    p.mouseWheelMoved(new MouseWheelEvent(p, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0, pt5[0], pt5[1], 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, 1));
    check(wheel[0] == 1, "wheel down forwards rotation +1");
    p.mouseWheelMoved(new MouseWheelEvent(p, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(), 0, pt5[0], pt5[1], 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, -1));
    check(wheel[0] == -1, "wheel up forwards rotation -1");

    // Narrow 150 px (the 1065x700 left-rail card): 3 lanes must fit without horizontal scrolling.
    VariationTimelinePanel narrow = new VariationTimelinePanel(DataTheme.dark());
    narrow.setStrings(zh);
    narrow.setPaintSurface(false);
    narrow.setShowHeader(false);
    narrow.setModel(sampleModel());
    int nh = narrow.preferredHeight(150);
    check(nh == 18 + 6 + 13 * 21 + 8, "narrow preferred height (readout 18 + top 6 + 13*21 + 8), got " + nh);
    BufferedImage nimg = paint(narrow, 150, nh);
    check(nonBg(nimg, 0, 0, 150, nh, rgb(0x08141A).getRGB()) > 1000, "narrow 150 timeline paints");
    Set<Integer> nfound = new HashSet<Integer>();
    Map<Integer, int[]> npts = new HashMap<Integer, int[]>();
    Set<Integer> nchips = new HashSet<Integer>();
    for (int y = 0; y < nh; y++) {
      for (int x = 0; x < 150; x++) {
        if (narrow.chipParentIdAt(x, y) >= 0) nchips.add(narrow.chipParentIdAt(x, y));
        int id = narrow.nodeIdAt(x, y);
        if (id >= 0) {
          nfound.add(id);
          if (narrow.chipParentIdAt(x, y) < 0 && !npts.containsKey(id)) npts.put(id, new int[] {x, y});
        }
      }
    }
    for (VariationNodeView n : narrow.getModel().nodes) {
      check(nfound.contains(n.id), "narrow 150 node " + n.id + " hittable");
      check(npts.containsKey(n.id), "narrow 150 node " + n.id + " has non-chip hit point");
    }
    check(nchips.size() == 2 && nchips.contains(4) && nchips.contains(9), "narrow 150: both +N chips hittable");
    final int[] nmoves = {-1};
    narrow.setOnMoveChosen(m -> nmoves[0] = m);
    int[] npt202 = npts.get(202);
    narrow.mouseClicked(new MouseEvent(narrow, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, npt202[0], npt202[1], 1, false, MouseEvent.BUTTON1));
    check(nmoves[0] == 8, "narrow 150: clicking lane-2 current node reports move 8");
    final String[] nhidden = {null};
    narrow.setOnHiddenBranchChosen(hb -> nhidden[0] = (String) hb.payload);
    int[] nchip4 = null;
    for (int y = 0; y < nh && nchip4 == null; y++) for (int x = 0; x < 150; x++) if (narrow.chipParentIdAt(x, y) == 4) { nchip4 = new int[] {x, y}; break; }
    check(nchip4 != null, "narrow 150: chip point found");
    narrow.mouseClicked(new MouseEvent(narrow, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, nchip4[0], nchip4[1], 1, false, MouseEvent.BUTTON1));
    check("n:301".equals(nhidden[0]), "narrow 150: +N chip click still reports hidden branch root");

    // In a 150 px JScrollPane the narrow layout fits (no horizontal bar); 5 lanes need horizontal scroll.
    VariationTimelinePanel narrowView = new VariationTimelinePanel(DataTheme.dark());
    narrowView.setStrings(zh);
    narrowView.setPaintSurface(false);
    narrowView.setShowHeader(false);
    narrowView.setModel(sampleModel());
    JScrollPane narrowSp = new JScrollPane(narrowView, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
    narrowSp.setBorder(null);
    narrowSp.setSize(150, 180);
    layoutTree(narrowSp);
    check(narrowView.getWidth() <= 150 && narrowView.getWidth() >= 130, "150 px viewport: narrow layout tracks the reduced viewport width (panel w=" + narrowView.getWidth() + ")");
    check(!narrowSp.getHorizontalScrollBar().isVisible(), "150 px viewport: 3 lanes fit, no horizontal scrollbar");
    check(narrowView.getHeight() > 180, "150 px viewport: rows overflow vertically (h=" + narrowView.getHeight() + ")");

    VariationTimelinePanel wideTree = new VariationTimelinePanel(DataTheme.dark());
    wideTree.setStrings(zh);
    wideTree.setPaintSurface(false);
    wideTree.setShowHeader(false);
    wideTree.setModel(VariationTimelineBuilder.build(sampleRoot(), CURRENT_ID, 5, null));
    check(wideTree.getModel().laneCount == 5, "5-lane model for horizontal scroll test");
    JScrollPane wideSp = new JScrollPane(wideTree, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
    wideSp.setBorder(null);
    wideSp.setSize(220, 180);
    layoutTree(wideSp);
    check(wideTree.getWidth() > 220, "5 lanes in 220 px: content keeps its preferred width (w=" + wideTree.getWidth() + ")");
    BufferedImage wimg = new BufferedImage(220, 180, BufferedImage.TYPE_INT_ARGB);
    Graphics2D wg = wimg.createGraphics();
    wg.setColor(rgb(0x08141A));
    wg.fillRect(0, 0, 220, 180);
    wideSp.paint(wg);
    wg.dispose();
    check(nonBg(wimg, 0, 0, 220, 180, rgb(0x08141A).getRGB()) > 600, "5-lane horizontal-scroll view paints");

    // Auto-scroll memory: setModel scrolls on current change / new tree, but re-setting an identical
    // model does not yank the viewport back if the user scrolled away.
    VariationTimelinePanel auto = new VariationTimelinePanel(DataTheme.dark());
    auto.setStrings(zh);
    auto.setPaintSurface(false);
    auto.setShowHeader(false);
    auto.setAutoScroll(true);
    JScrollPane autoSp = new JScrollPane(auto, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    autoSp.setBorder(null);
    autoSp.setSize(220, 150);
    layoutTree(autoSp);
    auto.setModel(sampleModel());
    SwingUtilities.invokeAndWait(new Runnable() { public void run() {} });
    layoutTree(autoSp);
    int autoY = autoSp.getViewport().getViewPosition().y;
    check(autoY > 0, "setModel auto-scrolls to current row on first show (y=" + autoY + ")");
    autoSp.getViewport().setViewPosition(new Point(0, 0));
    auto.setModel(sampleModel()); // same current id/row/rowCount → no auto scroll
    SwingUtilities.invokeAndWait(new Runnable() { public void run() {} });
    layoutTree(autoSp);
    check(autoSp.getViewport().getViewPosition().y == 0, "identical model does not yank scroll back (y=" + autoSp.getViewport().getViewPosition().y + ")");
    auto.setModel(VariationTimelineBuilder.build(sampleRoot(), 9, 3, null)); // current moves to main m9 row 9
    SwingUtilities.invokeAndWait(new Runnable() { public void run() {} });
    layoutTree(autoSp);
    int autoY2 = autoSp.getViewport().getViewPosition().y;
    check(autoY2 > 0, "current change auto-scrolls again (y=" + autoY2 + ")");
    Rectangle curRect = auto.currentNodeBounds();
    Rectangle viewRect = autoSp.getViewport().getViewRect();
    check(curRect != null && curRect.y + curRect.height > viewRect.y && curRect.y < viewRect.y + viewRect.height,
        "new current row visible after auto-scroll");
  }

  private static void layoutTree(Component c) {
    if (c instanceof Container) {
      Container ct = (Container) c;
      ct.doLayout();
      for (int i = 0; i < ct.getComponentCount(); i++) layoutTree(ct.getComponent(i));
    }
  }

  private static void testAutoScrollAndViewport() {
    VariationTimelinePanel p = new VariationTimelinePanel(DataTheme.dark());
    p.setStrings(zhStrings());
    p.setPaintSurface(false);
    p.setShowHeader(false);
    p.setAutoScroll(false);
    p.setModel(sampleModel());
    JScrollPane sp =
        new JScrollPane(p, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    sp.setBorder(null);
    sp.setSize(220, 160);
    layoutTree(sp);
    check(p.getHeight() > sp.getViewport().getHeight(), "tall tree content overflows 160 px viewport (content h=" + p.getHeight() + ")");
    check(p.getWidth() <= 220 && p.getWidth() >= 180, "viewport width applied to Scrollable view (" + p.getWidth() + ")");
    int before = sp.getViewport().getViewPosition().y;
    check(before == 0, "starts at top");
    p.scrollToCurrent();
    layoutTree(sp);
    int after = sp.getViewport().getViewPosition().y;
    check(after > 0, "scrollToCurrent scrolls down (view position " + after + ")");
    Rectangle cur = p.currentNodeBounds();
    check(cur != null, "current node bounds available");
    Rectangle view = sp.getViewport().getViewRect();
    check(cur.y + cur.height > view.y && cur.y < view.y + view.height, "current node row is inside the viewport after auto-scroll");
    check(cur.y >= 0, "current node bounds non-negative");

    // Paint the scroll viewport (clipped to the visible part): non-uniform content renders.
    BufferedImage img = new BufferedImage(220, 160, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setColor(rgb(0x08141A));
    g.fillRect(0, 0, 220, 160);
    sp.paint(g);
    g.dispose();
    check(nonBg(img, 0, 0, 220, 160, rgb(0x08141A).getRGB()) > 800, "scrolled viewport paints nodes/edges");

    // Short content (root only) fills a taller viewport via getScrollableTracksViewportHeight.
    VariationTimelinePanel rootPanel = new VariationTimelinePanel(DataTheme.dark());
    rootPanel.setStrings(zhStrings());
    rootPanel.setPaintSurface(false);
    rootPanel.setShowHeader(true);
    rootPanel.setAutoScroll(false);
    rootPanel.setModel(rootOnlyModel());
    JScrollPane sp2 =
        new JScrollPane(rootPanel, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    sp2.setBorder(null);
    sp2.setSize(220, 300);
    layoutTree(sp2);
    check(rootPanel.getHeight() >= 290, "root-only panel fills the viewport height (" + rootPanel.getHeight() + ")");
    check(rootPanel.preferredHeight(220) < 300, "root-only preferred height is less than viewport");
    BufferedImage rimg = new BufferedImage(220, 300, BufferedImage.TYPE_INT_ARGB);
    Graphics2D rg = rimg.createGraphics();
    rg.setColor(rgb(0x08141A));
    rg.fillRect(0, 0, 220, 300);
    sp2.paint(rg);
    rg.dispose();
    check(nonBg(rimg, 0, 0, 220, 300, rgb(0x08141A).getRGB()) > 500, "root-only scroll view paints root + caption");
    check(rootPanel.getModel().rowCount == 1 && rootPanel.getModel().branchCount == 0, "root-only model counts");
  }

  // ---------------------------------------------------------------- states / themes

  private static void testStatesAndThemes() {
    DataStrings zh = zhStrings();
    int bg = rgb(0x08141A).getRGB();
    int ink = DataPalette.DARK.embeddedInk.getRGB();

    // Empty / NO_DATA.
    VariationTimelinePanel p = new VariationTimelinePanel(DataTheme.dark());
    p.setStrings(zh);
    p.setPaintSurface(false);
    p.setShowHeader(true);
    p.setModel(VariationTimelineModel.empty(DataState.NO_DATA));
    check(p.isOpaque(), "embedded timeline is opaque");
    check(p.preferredHeight(260) > 80, "empty preferred height usable");
    BufferedImage empty = paint(p, 260, p.preferredHeight(260));
    check(empty.getRGB(2, 2) == ink, "embedded ink fill in empty state");
    check(nonBg(empty, 0, 0, 260, empty.getHeight(), bg) > 200, "empty state paints caption");
    check(p.nodeIdAt(100, 100) == -1 && p.chipParentIdAt(100, 100) == -1, "empty state has no hit targets");
    final int[] clicks = {0};
    p.setOnMoveChosen(m -> clicks[0]++);
    p.setOnHiddenBranchChosen(h -> clicks[0]++);
    p.mouseClicked(new MouseEvent(p, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 100, 100, 1, false, MouseEvent.BUTTON1));
    check(clicks[0] == 0, "empty state clicks are ignored");

    // Error state with a detail line.
    p.setModel(VariationTimelineModel.empty(DataState.ERROR, "history unavailable"));
    BufferedImage err = paint(p, 260, p.preferredHeight(260));
    check(diff(empty, err) > 40, "error state differs from empty / paints detail");
    check(nonBg(err, 0, 0, 260, err.getHeight(), bg) > 200, "error state paints caption");

    // Root-only READY.
    VariationTimelinePanel rp = new VariationTimelinePanel(DataTheme.dark());
    rp.setStrings(zh);
    rp.setShowHeader(true);
    rp.setModel(rootOnlyModel());
    int rh = rp.preferredHeight(300);
    BufferedImage rimg = paint(rp, 300, rh);
    check(nonBg(rimg, 0, 0, 300, rh, bg) > 250, "root-only READY paints root + empty caption");
    Set<Integer> rfound = new HashSet<Integer>();
    for (int y = 0; y < rh; y++) for (int x = 0; x < 300; x++) { int id = rp.nodeIdAt(x, y); if (id >= 0) rfound.add(id); }
    check(rfound.size() == 1 && rfound.contains(0), "root-only: only root is hittable");
    final int[] rootMoves = {-1};
    rp.setOnMoveChosen(m -> rootMoves[0] = m);
    int[] rootPt = findNode(rp, 0, 300, rh);
    check(rootPt != null, "root hit point in root-only model");
    rp.mouseClicked(new MouseEvent(rp, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, rootPt[0], rootPt[1], 1, false, MouseEvent.BUTTON1));
    check(rootMoves[0] == 0, "clicking root in root-only model reports move 0");

    // Embedded dark vs standalone card vs paper palette.
    VariationTimelinePanel card = new VariationTimelinePanel(DataTheme.dark());
    card.setStrings(zh);
    card.setShowHeader(true);
    card.setModel(sampleModel());
    BufferedImage cardImg = paint(card, 300, card.preferredHeight(300));
    check(cardImg.getRGB(150, 2) == DataPalette.DARK.bgSurface.getRGB(), "standalone dark card surface");
    check(!card.isOpaque(), "standalone card is non-opaque (rounded corners)");

    VariationTimelinePanel paper = new VariationTimelinePanel(DataTheme.paper());
    paper.setStrings(zh);
    paper.setShowHeader(true);
    paper.setModel(sampleModel());
    BufferedImage paperImg = paint(paper, 300, paper.preferredHeight(300));
    check(diff(cardImg, paperImg) > 5000, "paper palette differs from dark card");
    check(paperImg.getRGB(150, 2) == DataPalette.PAPER.bgSurface.getRGB(), "paper card surface painted");

    // Scaled metrics.
    VariationTimelinePanel scaled = new VariationTimelinePanel(DataTheme.dark().withScale(1.25));
    scaled.setStrings(zh);
    scaled.setShowHeader(true);
    scaled.setModel(sampleModel());
    int sh = scaled.preferredHeight(370);
    check(sh > cardImg.getHeight(), "1.25 scale grows preferred height (" + sh + ")");
    BufferedImage simg = paint(scaled, 370, sh);
    check(nonBg(simg, 0, 0, 370, sh, bg) > 1500, "scaled timeline paints");
    Set<Integer> sfound = new HashSet<Integer>();
    for (int y = 0; y < sh; y += 2) for (int x = 0; x < 370; x += 2) { int id = scaled.nodeIdAt(x, y); if (id >= 0) sfound.add(id); }
    check(sfound.contains(202) && sfound.contains(0), "scaled timeline hit map still works");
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

  private static int[] findHoverPoint(VariationTimelinePanel p, int id, int w, int h) {
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        if (p.chipParentIdAt(x, y) < 0 && p.nodeIdAt(x, y) == id) return new int[] {x, y};
      }
    }
    return null;
  }

  private static void writePreview(File file) throws Exception {
    int W = 1240;
    int H = 1020;
    BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setPaint(new GradientPaint(0, 0, new Color(0x07141A), 0, H, new Color(0x0F2630)));
    g.fillRect(0, 0, W, H);
    DataPainting.tracked(g, "LIZZIEYZY REFRESH  \u00b7  JADE INK VARIATION TIMELINE", DataFonts.bold(9), DataPalette.DARK.accent, 36, 30, 1.6f);
    DataPainting.text(g, "Standalone VariationTimeline \u2014 move-number gutter, verdict nodes, comment rings, root\u2192current accent, +N lane cap", DataFonts.bold(17), DataPalette.DARK.textPrimary, 36, 54);
    DataPainting.text(g, "Offscreen sample: 12-move main line, 3 visible lanes, 4 branches (2 folded into +N chips), current = b8 (move 8, lane 2).", DataFonts.regular(10), DataPalette.DARK.textSecondary, 36, 72);

    DataStrings zh = zhStrings();
    VariationTimelineModel m = sampleModel();

    // Regular 340 px, header + readout, hover at main m9 (Q12).
    VariationTimelinePanel p1 = new VariationTimelinePanel(DataTheme.dark());
    p1.setStrings(zh);
    p1.setShowHeader(true);
    p1.setShowReadout(true);
    p1.setModel(m);
    int h1 = p1.preferredHeight(340);
    p1.setSize(340, h1);
    int[] hov = findHoverPoint(p1, 9, 340, h1);
    if (hov != null) p1.mouseMoved(new MouseEvent(p1, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, hov[0], hov[1], 0, false));
    caption(g, 36, 96, "READY  \u00b7  340 PX  \u00b7  HEADER + READOUT  \u00b7  HOVER M9 (Q12)");
    paintAt(g, p1, 36, 104, 340, h1);

    // Compact 200 px.
    VariationTimelinePanel p2 = new VariationTimelinePanel(DataTheme.dark());
    p2.setStrings(zh);
    p2.setShowHeader(true);
    p2.setModel(m);
    int h2 = p2.preferredHeight(200);
    caption(g, 398, 96, "COMPACT  \u00b7  200 PX  \u00b7  3 LANES");
    paintAt(g, p2, 398, 104, 200, h2);

    // Paper palette standalone card 300 px.
    VariationTimelinePanel p3 = new VariationTimelinePanel(DataTheme.paper());
    p3.setStrings(zh);
    p3.setShowHeader(true);
    p3.setModel(m);
    int h3 = p3.preferredHeight(300);
    caption(g, 620, 96, "PAPER PALETTE  \u00b7  300 PX");
    paintAt(g, p3, 620, 104, 300, h3);

    // Right column: root-only + error states.
    VariationTimelinePanel p4 = new VariationTimelinePanel(DataTheme.dark());
    p4.setStrings(zh);
    p4.setShowHeader(true);
    p4.setModel(rootOnlyModel());
    int h4 = 150;
    caption(g, 948, 96, "ROOT-ONLY  \u00b7  READY  \u00b7  EMPTY CAPTION");
    paintAt(g, p4, 948, 104, 268, h4);

    VariationTimelinePanel p5 = new VariationTimelinePanel(DataTheme.dark());
    p5.setStrings(zh);
    p5.setShowHeader(true);
    p5.setShowReadout(false);
    p5.setModel(VariationTimelineModel.empty(DataState.ERROR, "history unavailable"));
    caption(g, 948, 280, "ERROR  \u00b7  CAPTION + DETAIL");
    paintAt(g, p5, 948, 288, 268, 128);

    // Notes / legend block, right bottom.
    int nx = 580;
    int ny = 566;
    DataPainting.tracked(g, "LEGEND", DataFonts.bold(9), DataPalette.DARK.accent, nx, ny, 1.2f);
    int ly = ny + 26;
    String[] names = {"verdict 1  (mild)", "verdict 2", "verdict 3", "verdict 4", "verdict 5  (severe)"};
    for (int i = 0; i < 5; i++) {
      DataPainting.fillCircle(g, nx + 7, ly + i * 20 - 3, 5, Verdicts.color(DataPalette.DARK, i + 1));
      DataPainting.text(g, names[i], DataFonts.regular(10), DataPalette.DARK.textSecondary, nx + 22, ly + i * 20);
    }
    int lx = nx + 190;
    DataPainting.fillCircle(g, lx + 7, ly - 3, 5, DataPalette.DARK.bgRaised);
    DataPainting.strokeCircle(g, lx + 7, ly - 3, 8, rgb(0x5EEAD4), 2f);
    DataPainting.text(g, "comment node (ring in commentNodeColor)", DataFonts.regular(10), DataPalette.DARK.textSecondary, lx + 22, ly);
    DataPainting.fillCircle(g, lx + 7, ly + 17, 5, DataPalette.DARK.accent);
    DataPainting.strokeCircle(g, lx + 7, ly + 17, 10, DataPalette.DARK.accent, 2f);
    DataPainting.text(g, "current node (halo + centre dot)", DataFonts.regular(10), DataPalette.DARK.textSecondary, lx + 22, ly + 20);
    DataPainting.fillCircle(g, lx + 7, ly + 37, 5, DataPalette.DARK.bgRaised);
    DataPainting.strokeRound(g, lx + 22, ly + 28, 24, 15, 7, DataPalette.DARK.lineStrong, 1f);
    DataPainting.text(g, "+N", DataFonts.bold(9), DataPalette.DARK.textSecondary, lx + 26, ly + 39);
    DataPainting.text(g, "hidden-branch chip (click \u2192 branch root payload)", DataFonts.regular(10), DataPalette.DARK.textSecondary, lx + 52, ly + 40);
    DataPainting.fillCircle(g, lx + 7, ly + 57, 5, DataPalette.DARK.bgRaised);
    DataPainting.strokeCircle(g, lx + 7, ly + 57, 5, DataPalette.DARK.lineStrong, 1.2f);
    DataPainting.text(g, "unanalyzed / no verdict", DataFonts.regular(10), DataPalette.DARK.textSecondary, lx + 22, ly + 60);

    DataPainting.fillCircle(g, nx + 7, ly + 111, 5, DataPalette.DARK.accent);
    DataPainting.text(g, "root\u2192current path = accent edge; off-path main trunk = muted; variation = faint.", DataFonts.regular(10), DataPalette.DARK.textSecondary, nx + 22, ly + 114);
    DataPainting.text(g, "Node dot = verdict colour; move number sits in a per-lane gutter left of the dot.", DataFonts.regular(10), DataPalette.DARK.textSecondary, nx + 22, ly + 134);
    DataPainting.text(g, "Click node \u2192 onMoveChosen(moveNumber) + onNodeChosen(view); right click untouched (host keeps undo).", DataFonts.regular(10), DataPalette.DARK.textSecondary, nx + 22, ly + 154);
    DataPainting.text(g, "Rows = move depth; lane cap = 3 (main + 2); path branches are never hidden.", DataFonts.regular(10), DataPalette.DARK.textSecondary, nx + 22, ly + 174);

    // Bottom row: wide 520 px.
    VariationTimelinePanel p6 = new VariationTimelinePanel(DataTheme.dark());
    p6.setStrings(zh);
    p6.setShowHeader(true);
    p6.setModel(m);
    int h6 = p6.preferredHeight(520);
    caption(g, 36, 534, "WIDE  \u00b7  520 PX  \u00b7  WIDER LANES / ROW STEP");
    paintAt(g, p6, 36, 542, 520, h6);

    DataPainting.tracked(g, "SOURCE & INTERACTION", DataFonts.bold(9), DataPalette.DARK.accent, 36, 984, 1.2f);
    DataPainting.text(g, "VariationTimelineModel / Builder / Panel (new, standalone) \u00b7 sample tree in tests/VariationTimelineTest.java \u00b7 not wired into LizzieFrame this round", DataFonts.regular(10), DataPalette.DARK.textTertiary, 180, 984);

    g.dispose();
    File parent = file.getParentFile();
    if (parent != null && !parent.exists()) parent.mkdirs();
    if (!ImageIO.write(img, "png", file)) throw new AssertionError("no PNG writer");
    check(file.isFile() && file.length() > 4000, "preview written (" + file.length() + " bytes)");
  }
}
