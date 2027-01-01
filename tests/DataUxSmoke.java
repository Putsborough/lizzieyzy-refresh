import featurecat.lizzie.analysis.MoveData;
import featurecat.lizzie.ui.data.CandidateListBuilder;
import featurecat.lizzie.ui.data.CandidateListModel;
import featurecat.lizzie.ui.data.CandidateListPanel;
import featurecat.lizzie.ui.data.CandidateView;
import featurecat.lizzie.ui.data.DataFonts;
import featurecat.lizzie.ui.data.DataFormatting;
import featurecat.lizzie.ui.data.DataPainting;
import featurecat.lizzie.ui.data.DataPalette;
import featurecat.lizzie.ui.data.DataState;
import featurecat.lizzie.ui.data.DataStrings;
import featurecat.lizzie.ui.data.DataTheme;
import featurecat.lizzie.ui.data.PositionSummary;
import featurecat.lizzie.ui.data.PositionSummaryBar;
import featurecat.lizzie.ui.data.Verdicts;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JComponent;

/**
 * Dependency-free smoke + visual-preview harness for the Jade Ink data layer (task-5).
 *
 * <p>Run from the repo root (classpath: build classes + new data classes + vendored jars):
 *
 * <pre>
 *   java ... DataUxSmoke [outputDir]
 * </pre>
 *
 * It asserts the builder/formatting/verdict rules, simulates hover/click/right-click on the
 * candidate panel, verifies selection/hover/theme/state repaints change pixels, and writes two
 * design-review PNGs into docs/screenshots/.
 */
public class DataUxSmoke {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    System.setProperty("java.awt.headless", "true");
    DataFonts.setFamily("Dialog");

    testFormatting();
    testBuilderMerge();
    testPerspectiveAndKomi();
    testSyntheticPlayedRow();
    testStates();
    testThresholds();
    testCandidatePanel();
    testPositionSummary();
    testThemeScale();

    File outDir = new File(args.length > 0 ? args[0] : "docs/screenshots");
    if (!outDir.exists() && !outDir.mkdirs()) {
      throw new AssertionError("cannot create preview directory: " + outDir);
    }
    writeCandidatesPreview(new File(outDir, "data-ux-candidates.png"));
    writeStatesPreview(new File(outDir, "data-ux-states.png"));

    System.out.println("DataUxSmoke OK: " + checks + " checks; previews written to " + outDir.getPath());
  }

  // ---------------------------------------------------------------- fixtures

  private static DataStrings zhStrings() {
    DataStrings s = DataStrings.english();
    s.candidatesTitle = "\u5019\u9009\u7740\u6cd5";
    s.candidatesOverline = "CANDIDATES";
    s.movesUnit = "\u624b";
    s.visitsUnit = "\u8ba1\u7b97";
    s.bestBadge = "\u6700\u4f73";
    s.playedBadge = "\u5b9e\u9645";
    s.stateAnalyzing = "\u6b63\u5728\u5206\u6790\u2026";
    s.stateAnalyzingHint = "\u9996\u6279\u8ba1\u7b97\u5b8c\u6210\u540e\u663e\u793a\u5019\u9009";
    s.stateNoEngine = "\u5c1a\u672a\u8fde\u63a5\u5f15\u64ce";
    s.stateNoEngineHint = "\u542f\u52a8\u5f15\u64ce\u540e\uff0c\u5019\u9009\u7740\u6cd5\u4f1a\u663e\u793a\u5728\u8fd9\u91cc";
    s.stateEmpty = "\u6b64\u5c40\u9762\u6682\u65e0\u5019\u9009\u7740\u6cd5";
    s.stateEmptyHint = "\u5f00\u59cb\u5206\u6790\u540e\u5c06\u5728\u6b64\u5217\u51fa\u63a8\u8350\u7740\u6cd5";
    s.statePlayMode = "\u5bf9\u5f08\u8fdb\u884c\u4e2d";
    s.statePlayModeHint = "\u5207\u6362\u56de\u5206\u6790\u6a21\u5f0f\u67e5\u770b\u5019\u9009\u7740\u6cd5";
    s.stateError = "\u5019\u9009\u6570\u636e\u8bfb\u53d6\u5931\u8d25";
    s.stateErrorHint = "\u8bf7\u68c0\u67e5\u5f15\u64ce\u65e5\u5fd7\u540e\u91cd\u8bd5";
    s.stale = "\u6570\u636e\u66f4\u65b0\u4e2d\u2026";
    s.positionOverline = "\u5c40\u9762";
    s.blackLabel = "\u9ed1";
    s.whiteLabel = "\u767d";
    s.toPlayBlack = "\u9ed1\u65b9\u884c\u68cb";
    s.toPlayWhite = "\u767d\u65b9\u884c\u68cb";
    s.movePrefix = "\u7b2c";
    s.moveSuffix = "\u624b";
    s.lastMoveLabel = "\u4e0a\u4e00\u624b";
    s.leadLabel = "\u9886\u5148";
    s.provisional = "\u6cbf\u7528\u4e0a\u4e00\u624b";
    s.waiting = "\u7b49\u5f85\u5206\u6790";
    s.pointsUnit = "\u76ee";
    return s;
  }

  private static MoveData mv(
      String coord, double winrate, int visits, double score, int order, String... pv) {
    MoveData m = new MoveData();
    m.coordinate = coord;
    m.winrate = winrate;
    m.playouts = visits;
    m.scoreMean = score;
    m.order = order;
    m.variation = new ArrayList<String>(Arrays.asList(pv));
    m.isKataData = true;
    m.policy = 4.2;
    m.lcb = 91.0;
    m.scoreStdev = 0.9;
    return m;
  }

  private static List<MoveData> sampleMoves() {
    List<MoveData> list = new ArrayList<MoveData>();
    list.add(mv("Q16", 62.4, 12345, 2.4, 0, "Q16", "D4", "Q4", "D16", "C6", "R14", "Q12"));
    list.add(mv("D4", 61.8, 8120, 2.1, 1, "D4", "Q16", "Q4", "D16", "R14"));
    list.add(mv("Q4", 60.9, 3450, 1.8, 2, "Q4", "Q16", "D16", "C6"));
    list.add(mv("R14", 55.6, 1500, -0.8, 3, "R14", "Q16", "D4"));
    list.add(mv("C6", 59.9, 700, 1.2, 4, "C6", "Q16", "D4"));
    list.add(mv("R4", 58.4, 500, 0.9, 5, "R4", "Q16", "Q4"));
    list.add(mv("C10", 57.0, 300, 0.6, 6, "C10", "Q16", "D4"));
    list.add(mv("Q12", 56.2, 120, 0.3, 7, "Q12", "Q16", "D4"));
    return list;
  }

  private static CandidateListBuilder.Input sampleInput() {
    CandidateListBuilder.Input in = CandidateListBuilder.Input.of(sampleMoves(), true);
    in.hasScore = true;
    in.winrateAlwaysBlack = false;
    in.showKomi = false;
    in.komi = 7.5;
    in.moveNumber = 42;
    in.maxRows = 20;
    in.generation = 42L;
    in.played = CandidateListBuilder.PlayedMove.of("R14", false, 44.4, 1.0, 1600);
    return in;
  }

  private static CandidateListModel sampleModel() {
    return CandidateListBuilder.build(sampleInput());
  }

  private static PositionSummary sampleSummary() {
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

  private static PositionSummary provisionalSummary() {
    return PositionSummary.builder()
        .moveNumber(43)
        .blackToPlay(false)
        .provisional(true)
        .blackWinrate(57.5)
        .whiteWinrate(42.5)
        .previousBlackWinrate(Double.NaN)
        .lead(1.2)
        .stdev(0.7)
        .deltaAvailable(false)
        .lastMoveLabel("Q16")
        .lastMoveCandidateNo(1)
        .build();
  }

  private static PositionSummary waitingSummary() {
    return PositionSummary.waiting(43, false);
  }

  // ---------------------------------------------------------------- assertions

  private static void check(boolean condition, String message) {
    checks++;
    if (!condition) throw new AssertionError(message);
  }

  private static void near(double actual, double expected, double eps, String message) {
    check(Math.abs(actual - expected) <= eps, message + " (expected " + expected + ", got " + actual + ")");
  }

  private static void eq(Object actual, Object expected, String message) {
    check(expected == null ? actual == null : expected.equals(actual), message + " (expected " + expected + ", got " + actual + ")");
  }

  // ---------------------------------------------------------------- tests

  private static void testFormatting() {
    eq(DataFormatting.playouts(999), "999", "playouts < 1000");
    eq(DataFormatting.playouts(1000), "1.0k", "playouts 1000 (matches Utils.getPlayoutsString)");
    eq(DataFormatting.playouts(12345), "12k", "playouts 12345 (Utils: >= 9950 uses integer k)");
    eq(DataFormatting.playouts(8120), "8.1k", "playouts 8120 one-decimal k");
    eq(DataFormatting.playouts(9950), "10k", "playouts 9950 integer k");
    eq(DataFormatting.playouts(9949), "9.9k", "playouts 9949 one-decimal k");
    eq(DataFormatting.playouts(12345678), "12.3m", "playouts 12345678");
    eq(DataFormatting.signed(1.8, 1), "+1.8", "signed positive");
    eq(DataFormatting.signed(-1.8, 1), "\u22121.8", "signed negative uses true minus");
    eq(DataFormatting.signed(0.0, 1), "0.0", "signed zero");
    eq(DataFormatting.arrow(-0.1), "\u2193", "down arrow");
    eq(DataFormatting.arrow(0.1), "\u2191", "up arrow");
    eq(DataFormatting.sharePercent(0.472), "47.2%", "share percent");
    eq(DataFormatting.pvText(Arrays.asList("Q16", "D4", "Q4"), 2), "Q16 D4 \u2026", "PV truncation");
    eq(DataFormatting.oneDecimal(Double.NaN), "\u2014", "NaN renders as em dash");
  }

  private static void testBuilderMerge() {
    List<MoveData> moves = sampleMoves();
    CandidateListBuilder.Input in = sampleInput();
    in.bestMoves = moves;
    CandidateListModel m = CandidateListBuilder.build(in);

    eq(m.state, DataState.READY, "state READY");
    check(m.isReady(), "model ready with rows");
    eq(m.rows.size(), 8, "eight engine rows");
    eq(m.engineRowCount, 8, "engine count");
    eq(m.totalVisits, 27035, "total visits excludes synthetic");
    eq(m.moveNumber, 42, "move number carried");

    int played = 0;
    double shareSum = 0;
    for (CandidateView v : m.rows) {
      if (v.played) played++;
      if (!v.synthetic) shareSum += v.share;
    }
    eq(played, 1, "played move appears exactly once (no duplicate row)");
    near(shareSum, 1.0, 1e-9, "shares sum to 1 over engine rows");

    CandidateView p = m.rows.get(3);
    eq(p.coord, "R14", "played row is R14");
    check(p.played && !p.synthetic && !p.best, "played flags");
    eq(p.rank, 4, "rank = order + 1");
    eq(p.engineIndex, 3, "engine index preserved");
    eq(p.verdict, 3, "played loss band (-6.8pp / -3.2pts) is band 3");
    near(p.winrateDelta, -6.8, 1e-9, "winrate delta vs best");
    near(p.leadDelta, -3.2, 1e-9, "lead delta vs best (raw scoreMean)");
    near(p.share, 1500.0 / 27035.0, 1e-12, "R14 share");
    near(p.leadShown, -0.8, 1e-9, "R14 lead shown (no komi)");
    eq(p.pv.get(0), "R14", "PV copied");
    eq(m.rows.get(0).coord, "Q16", "best candidate first");
    check(m.rows.get(0).best && m.rows.get(0).verdict == 0, "best row untouched");
    near(m.rows.get(0).leadShown, 2.4, 1e-9, "best lead shown");
    check(Double.isNaN(m.rows.get(0).winrateDelta), "best row has no delta");
    check(Double.isNaN(m.rows.get(2).winrateDelta), "non-played row has no delta");

    // Original MoveData objects must not be mutated (old getRowCount() mutated isNextMove/bestWinrate).
    for (MoveData d : moves) {
      check(!d.isNextMove, "builder must not mutate MoveData.isNextMove");
      near(d.bestWinrate, 0.0, 0.0, "builder must not mutate MoveData.bestWinrate");
    }
    eq(moves.get(3).order, 3, "MoveData.order untouched");

    // Custom maxRows caps engine rows but share still uses all engine visits.
    CandidateListBuilder.Input capped = sampleInput();
    capped.bestMoves = moves;
    capped.maxRows = 3;
    CandidateListModel cm = CandidateListBuilder.build(capped);
    eq(cm.rows.size(), 4, "maxRows caps engine rows at 3, plus one pinned synthetic played row");
    eq(cm.engineRowCount, 3, "engine count capped");
    eq(cm.totalVisits, 27035, "share denominator still all engine visits");
    // The played row (index 3) is outside the displayed cap; builder pins a synthetic played row.
    eq(cm.rows.get(0).coord, "R14", "played outside cap is pinned as synthetic row");
    check(cm.rows.get(0).synthetic && cm.rows.get(0).played, "pinned row flags");
    eq(cm.rows.get(0).rank, 0, "synthetic has no rank");
    eq(cm.rows.get(0).share, -1.0, "synthetic share unknown");
    eq(cm.rows.get(1).coord, "Q16", "engine rows follow the pinned row");
  }

  private static void testPerspectiveAndKomi() {
    CandidateListBuilder.Input black = CandidateListBuilder.Input.of(sampleMoves(), true);
    black.hasScore = true;
    black.winrateAlwaysBlack = true;
    CandidateListModel bm = CandidateListBuilder.build(black);
    near(bm.rows.get(0).winrateShown, 62.4, 1e-9, "black to play: winrate shown unchanged");
    near(bm.rows.get(0).winrate, 62.4, 1e-9, "raw winrate preserved");

    CandidateListBuilder.Input white = CandidateListBuilder.Input.of(sampleMoves(), false);
    white.hasScore = true;
    white.winrateAlwaysBlack = true;
    white.showKomi = true;
    white.komi = 7.5;
    CandidateListModel wm = CandidateListBuilder.build(white);
    near(wm.rows.get(0).winrateShown, 37.6, 1e-9, "white to play + alwaysBlack: 100 - 62.4");
    near(wm.rows.get(0).leadShown, -(2.4 - 7.5), 1e-9, "old table lead: -(score - komi) for white to play + alwaysBlack");

    CandidateListBuilder.Input genmove = CandidateListBuilder.Input.of(sampleMoves(), true);
    genmove.hasScore = true;
    genmove.engineGameGenmove = true;
    genmove.showKomi = true;
    genmove.komi = 7.5;
    genmove.winrateAlwaysBlack = true;
    CandidateListModel gm = CandidateListBuilder.build(genmove);
    near(gm.rows.get(0).leadShown, 5.1, 1e-9, "old genmove lead branch: -(2.4 - 7.5)");

    CandidateListBuilder.Input noScore = CandidateListBuilder.Input.of(sampleMoves(), true);
    noScore.hasScore = false;
    CandidateListModel nm = CandidateListBuilder.build(noScore);
    check(Double.isNaN(nm.rows.get(0).leadShown), "no score capability hides lead");
    check(nm.rows.get(0).hasScore == false, "hasScore flag false");
  }

  private static void testSyntheticPlayedRow() {
    List<MoveData> moves = new ArrayList<MoveData>();
    moves.add(mv("Q16", 62.4, 12345, 2.4, 0, "Q16", "D4"));
    moves.add(mv("D4", 61.8, 8120, 2.1, 1, "D4", "Q16"));
    CandidateListBuilder.Input in = CandidateListBuilder.Input.of(moves, true);
    in.hasScore = true;
    in.played = CandidateListBuilder.PlayedMove.of("P16", false, 45.0, 1.2, 800);
    CandidateListModel m = CandidateListBuilder.build(in);
    eq(m.rows.size(), 3, "synthetic row + two engine rows");
    eq(m.engineRowCount, 2, "engine count excludes synthetic");
    eq(m.totalVisits, 20465, "total visits excludes synthetic");
    CandidateView syn = m.rows.get(0);
    check(syn.synthetic && syn.played && !syn.best, "synthetic flags");
    eq(syn.order, -100, "synthetic order");
    eq(syn.engineIndex, -1, "synthetic engine index");
    eq(syn.rank, 0, "synthetic rank");
    eq(syn.coord, "P16", "synthetic coordinate");
    near(syn.winrate, 55.0, 1e-9, "synthetic raw winrate = 100 - nextWinrate");
    near(syn.leadShown, -1.2, 1e-9, "synthetic raw lead = -nextScoreMean");
    near(syn.winrateDelta, 55.0 - 62.4, 1e-9, "synthetic winrate delta");
    near(syn.leadDelta, -1.2 - 2.4, 1e-9, "synthetic lead delta");
    eq(syn.verdict, 3, "synthetic verdict band (-7.4pp)");
    eq(syn.visits, 800, "synthetic visits from next node");
    eq(syn.share, -1.0, "synthetic share unknown");
    eq(syn.pv.size(), 0, "synthetic PV empty");
    eq(m.rows.get(1).coord, "Q16", "engine row follows synthetic");

    // Pass as the actual move, not in engine list.
    CandidateListBuilder.Input passIn = CandidateListBuilder.Input.of(moves, true);
    passIn.hasScore = true;
    passIn.played = CandidateListBuilder.PlayedMove.of("pass", true, 40.0, 0.0, 500);
    CandidateListModel pm = CandidateListBuilder.build(passIn);
    eq(pm.rows.get(0).coord, "Pass", "synthetic pass label");
    check(pm.rows.get(0).pass, "synthetic pass flag");

    // Merge when the played move matches (case-insensitive coordinate).
    CandidateListBuilder.Input matchIn = CandidateListBuilder.Input.of(moves, true);
    matchIn.hasScore = true;
    matchIn.played = CandidateListBuilder.PlayedMove.of("q16", false, 40.0, 0.0, 100);
    CandidateListModel mm = CandidateListBuilder.build(matchIn);
    eq(mm.rows.size(), 2, "match does not add row");
    check(mm.rows.get(0).played && mm.rows.get(0).best, "matched best row marked played");
    check(Double.isNaN(mm.rows.get(0).winrateDelta), "no delta when played is best");
  }

  private static void testStates() {
    CandidateListBuilder.Input in = sampleInput();
    in.state = DataState.NO_ENGINE;
    CandidateListModel noEngine = CandidateListBuilder.build(in);
    eq(noEngine.state, DataState.NO_ENGINE, "NO_ENGINE state");
    eq(noEngine.rows.size(), 0, "NO_ENGINE rows empty");

    in.state = DataState.PLAY_MODE;
    eq(CandidateListBuilder.build(in).state, DataState.PLAY_MODE, "PLAY_MODE state");
    eq(CandidateListBuilder.build(in).rows.size(), 0, "PLAY_MODE rows empty");

    in.state = DataState.ANALYZING;
    eq(CandidateListBuilder.build(in).state, DataState.ANALYZING, "ANALYZING state");

    in.state = DataState.ERROR;
    in.errorDetail = "engine restart";
    CandidateListModel err = CandidateListBuilder.build(in);
    eq(err.state, DataState.ERROR, "ERROR state");
    eq(err.errorDetail, "engine restart", "error detail carried");

    CandidateListBuilder.Input empty = CandidateListBuilder.Input.of(new ArrayList<MoveData>(), true);
    eq(CandidateListBuilder.build(empty).state, DataState.NO_DATA, "empty input infers NO_DATA");
    CandidateListModel fallback = CandidateListModel.error(5, true, "boom");
    eq(fallback.state, DataState.ERROR, "error factory");
    eq(fallback.errorDetail, "boom", "error factory detail");
    eq(CandidateListModel.empty(DataState.ANALYZING, 9, false).moveNumber, 9, "empty factory");
  }

  private static void testThresholds() {
    double[] wt = Verdicts.DEFAULT_WIN_LOSS;
    double[] st = Verdicts.DEFAULT_SCORE_LOSS;
    eq(Verdicts.band(-0.2, 0.0, wt, st), 0, "small loss below threshold → no verdict");
    eq(Verdicts.band(-2.2, 0.0, wt, st), 1, "-2.2pp → band 1");
    eq(Verdicts.band(-5.3, 0.0, wt, st), 2, "-5.3pp → band 2 (old thresholds)");
    eq(Verdicts.band(-6.8, -3.2, wt, st), 3, "-6.8/-3.2 → band 3");
    eq(Verdicts.band(-13.0, 0.0, wt, st), 4, "-13pp → band 4");
    eq(Verdicts.band(-30.0, 0.0, wt, st), 5, "-30pp → band 5");
    eq(Verdicts.band(Double.NaN, -0.6, wt, st), 1, "score-only loss uses score thresholds");
    eq(Verdicts.band(Double.NaN, Double.NaN, wt, st), 0, "no data → no verdict");
    // Old behaviour is OR; WORSE is opt-in.
    eq(Verdicts.band(-10.0, 0.0, wt, st, Verdicts.Policy.EITHER), 3, "EITHER flags one metric crossing");
    eq(Verdicts.band(-10.0, 0.0, wt, st, Verdicts.Policy.WORSE), 0, "WORSE requires both metrics");
    // Custom thresholds from Config must be honoured.
    double[] cw = {-0.5, -1.0, -2.0, -4.0, -8.0};
    double[] cs = {-0.2, -0.5, -1.0, -2.0, -4.0};
    eq(Verdicts.band(-5.3, 0.0, cw, cs), 4, "custom thresholds: -5.3 ≤ -4 → band 4");
    check(Verdicts.color(DataPalette.DARK, 3) != null, "verdict colour exists");
    check(Verdicts.color(DataPalette.DARK, 0) == null, "band 0 has no colour");
    check(Verdicts.wash(DataPalette.PAPER, 2, 20).getAlpha() == 20, "verdict wash alpha");
  }

  private static BufferedImage paint(JComponent c, int w, int h) {
    c.setSize(w, h);
    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setColor(new Color(0x08141A));
    g.fillRect(0, 0, w, h);
    c.paint(g);
    g.dispose();
    return img;
  }

  private static int diff(BufferedImage a, BufferedImage b) {
    if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return Integer.MAX_VALUE;
    int n = 0;
    for (int y = 0; y < a.getHeight(); y++) {
      for (int x = 0; x < a.getWidth(); x++) {
        if (a.getRGB(x, y) != b.getRGB(x, y)) n++;
      }
    }
    return n;
  }

  private static boolean hasNonBackground(BufferedImage img, int bg) {
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        if (img.getRGB(x, y) != bg) return true;
      }
    }
    return false;
  }

  private static void testCandidatePanel() {
    DataStrings zh = zhStrings();
    CandidateListPanel panel = new CandidateListPanel(DataTheme.dark());
    panel.setStrings(zh);
    panel.setModel(sampleModel());
    eq(panel.preferredHeight(360), 404, "preferred height: header 32 + 8*46 + 4");
    eq(panel.preferredHeight(280), 336, "compact preferred height: 28 + 8*38 + 4");
    eq(panel.preferredHeight(520), 440, "wide preferred height: 36 + 8*50 + 4");
    eq(panel.preferredHeight(360), panel.getPreferredSize().height, "getPreferredSize matches preferredHeight");

    BufferedImage base = paint(panel, 360, 404);
    check(hasNonBackground(base, new Color(0x08141A).getRGB()), "panel paints content");
    int baseDark = base.getRGB(180, 10);
    check(baseDark != new Color(0x08141A).getRGB(), "card surface painted (not transparent)");

    // Selection repaint changes pixels.
    panel.setSelectedCoord("D4");
    BufferedImage selected = paint(panel, 360, 404);
    check(diff(base, selected) > 300, "selection changes >300 pixels (was " + diff(base, selected) + ")");
    panel.setSelectedCoord(null);

    // Hover via mouseMoved at row 1 center (header 32 + 46 + 23 = 101).
    final int[] hovered = {-99};
    final int[] clicked = {-99};
    final int[] rightClicked = {-99};
    panel.setOnCandidateHovered(idx -> hovered[0] = idx);
    panel.setOnCandidateClicked(idx -> clicked[0] = idx);
    panel.setOnCandidateRightClicked(idx -> rightClicked[0] = idx);
    panel.mouseMoved(new MouseEvent(panel, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, 100, 101, 0, false));
    eq(hovered[0], 1, "hover callback receives row index 1");
    BufferedImage hover = paint(panel, 360, 404);
    check(diff(base, hover) > 100, "hover changes pixels (was " + diff(base, hover) + ")");
    eq(panel.rowIndexAt(101), 1, "rowIndexAt maps y=101 to row 1");
    eq(panel.rowIndexAt(30), -1, "rowIndexAt header → -1");
    eq(panel.rowIndexAt(404 + 10), -1, "rowIndexAt below list → -1");
    panel.mouseExited(new MouseEvent(panel, MouseEvent.MOUSE_EXITED, System.currentTimeMillis(), 0, 0, 0, 0, false));
    eq(hovered[0], -1, "mouseExited resets hover callback");
    eq(panel.rowIndexAt(101), 1, "row index still valid after hover reset");

    // Left click row 1 selects it (auto-select) and notifies by index.
    panel.mouseClicked(new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 100, 101, 1, false, MouseEvent.BUTTON1));
    eq(clicked[0], 1, "left click callback receives row index 1");
    eq(panel.getSelectedCoord(), "D4", "left click auto-selects coordinate");
    // Second click toggles off.
    panel.mouseClicked(new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 100, 101, 1, false, MouseEvent.BUTTON1));
    eq(clicked[0], 1, "second click callback still row 1");
    eq(panel.getSelectedCoord(), null, "second click toggles selection off");
    // Right click row 0 (y = 32 + 23 = 55).
    panel.mouseClicked(new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 100, 55, 1, false, MouseEvent.BUTTON3));
    eq(rightClicked[0], 0, "right click callback receives row index 0");
    eq(clicked[0], 1, "right click does not trigger left callback");
    eq(panel.getSelectedCoord(), "Q16", "right click selects coordinate");
    panel.setSelectedCoord(null);

    // Rich callback variant.
    final String[] activated = {null};
    panel.setOnActivate(v -> activated[0] = v.coord);
    panel.setOnSecondary(v -> {});
    panel.mouseClicked(new MouseEvent(panel, MouseEvent.MOUSE_CLICKED, System.currentTimeMillis(), 0, 100, 101, 1, false, MouseEvent.BUTTON1));
    eq(activated[0], "D4", "rich activate callback receives CandidateView");
    panel.setSelectedCoord(null);

    // Compact / wide / paper / scaled variants paint without exceptions.
    BufferedImage compact = paint(panel, 280, panel.preferredHeight(280));
    check(hasNonBackground(compact, new Color(0x08141A).getRGB()), "compact panel paints");
    BufferedImage wide = paint(panel, 520, panel.preferredHeight(520));
    check(hasNonBackground(wide, new Color(0x08141A).getRGB()), "wide panel paints");
    panel.setTheme(DataTheme.paper());
    BufferedImage paper = paint(panel, 360, 404);
    check(diff(selected, paper) > 1000, "paper palette differs from dark");
    panel.setTheme(DataTheme.dark().withScale(1.25));
    BufferedImage scaled = paint(panel, 450, panel.preferredHeight(450));
    check(hasNonBackground(scaled, new Color(0x08141A).getRGB()), "1.25 scale paints");
    check(panel.preferredHeight(450) > 404, "scaled preferred height grows");
    panel.setTheme(DataTheme.dark());

    // States: each renders non-empty and different from the others.
    DataState[] states = {DataState.NO_ENGINE, DataState.ANALYZING, DataState.NO_DATA, DataState.PLAY_MODE, DataState.ERROR};
    BufferedImage prev = null;
    for (DataState st : states) {
      CandidateListModel sm =
          CandidateListModel.builder()
              .state(st)
              .moveNumber(42)
              .toPlayBlack(true)
              .errorDetail(st == DataState.ERROR ? "engine timeout" : null)
              .build();
      panel.setModel(sm);
      int h = panel.preferredHeight(280);
      check(h >= 200, "state panel has a usable body height (" + st + ")");
      BufferedImage im = paint(panel, 280, h);
      check(hasNonBackground(im, new Color(0x08141A).getRGB()), "state paints (" + st + ")");
      if (prev != null) check(diff(prev, im) > 100, "states differ visually (" + st + ")");
      prev = im;
      eq(panel.rowIndexAt(h / 2), -1, "no rows are clickable in state " + st);
    }

    // Stale READY adds a banner and is taller; rows still render.
    CandidateListModel stale =
        CandidateListModel.builder()
            .state(DataState.READY)
            .rows(sampleModel().rows)
            .totalVisits(sampleModel().totalVisits)
            .engineRowCount(8)
            .moveNumber(42)
            .toPlayBlack(true)
            .stale(true)
            .build();
    panel.setModel(stale);
    eq(panel.preferredHeight(360), 404 + 22, "stale banner adds 22 px");
    BufferedImage staleImg = paint(panel, 360, 426);
    check(hasNonBackground(staleImg, new Color(0x08141A).getRGB()), "stale panel paints");

    // Header can be hidden by the shell (which paints its own card heading).
    panel.setModel(sampleModel());
    panel.setShowHeader(false);
    eq(panel.preferredHeight(360), 8 * 46 + 4, "hidden header removes header height");
    panel.setShowHeader(true);
    String tip =
        panel.getToolTipText(
            new MouseEvent(panel, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, 100, 101, 0, false));
    check(tip != null && tip.contains("D4") && tip.contains("Q16"), "tooltip exposes coordinate + PV: " + tip);
  }

  private static void testPositionSummary() {
    DataStrings zh = zhStrings();
    PositionSummaryBar bar = new PositionSummaryBar(DataTheme.dark());
    bar.setStrings(zh);
    bar.setModel(sampleSummary());
    int h = bar.preferredHeight(360);
    check(h >= 84 && h <= 140, "regular summary height in range (got " + h + ")");
    BufferedImage normal = paint(bar, 360, h);
    check(hasNonBackground(normal, new Color(0x08141A).getRGB()), "summary paints content");
    int hCompact = bar.preferredHeight(280);
    check(hCompact > 0 && hCompact <= h + 40, "compact summary height reasonable (" + hCompact + ")");
    BufferedImage compact = paint(bar, 280, hCompact);
    check(hasNonBackground(compact, new Color(0x08141A).getRGB()), "compact summary paints");

    bar.setModel(provisionalSummary());
    int hp = bar.preferredHeight(360);
    BufferedImage provisional = paint(bar, 360, hp);
    check(diff(normal, provisional) > 500, "provisional summary differs");
    check(hp > 0, "provisional summary height");

    bar.setModel(waitingSummary());
    int hw = bar.preferredHeight(360);
    BufferedImage waiting = paint(bar, 360, hw);
    check(diff(normal, waiting) > 500, "waiting summary differs");
    check(hasNonBackground(waiting, new Color(0x08141A).getRGB()), "waiting summary paints");

    // Paper + overline + scaled variants.
    bar.setTheme(DataTheme.paper());
    bar.setShowOverline(true);
    bar.setModel(sampleSummary());
    int ho = bar.preferredHeight(360);
    check(ho > h, "overline adds height");
    BufferedImage paper = paint(bar, 360, ho);
    check(diff(paper, normal) > 500, "paper summary differs from dark");
    bar.setTheme(DataTheme.dark().withScale(1.25));
    check(bar.preferredHeight(450) > ho, "scaled summary height grows");
    paint(bar, 450, bar.preferredHeight(450));

    // Long extras must wrap, never throw; preferred height should grow for the extra line.
    bar.setTheme(DataTheme.dark());
    bar.setShowOverline(false);
    PositionSummary.Builder wide = PositionSummary.builder()
        .moveNumber(180).blackToPlay(false)
        .blackWinrate(38.4).whiteWinrate(61.6)
        .previousBlackWinrate(39.1).lead(-7.3).stdev(1.4)
        .deltaAvailable(true).deltaWinratePp(-0.7).deltaLead(-0.9)
        .lastMoveLabel("Q4").lastMoveCandidateNo(2)
        .extra("colour engine \u00b7 stage: middle game \u00b7 komi: 7.5");
    bar.setModel(wide.build());
    int hExtra = bar.preferredHeight(300);
    check(hExtra >= 80, "long meta wraps into a usable strip height (" + hExtra + ")");
    paint(bar, 300, hExtra);
  }

  private static void testThemeScale() {
    check(DataPalette.DARK.verdict(1) == DataPalette.DARK.verdict1, "verdict accessor");
    check(DataPalette.PAPER.accent != DataPalette.DARK.accent, "palette roles differ");
    DataTheme scaled = DataTheme.dark().withScale(1.5);
    eq(scaled.metrics.px(12), 18, "metrics scale 1.5");
    eq(scaled.metrics.fontPx(10), 15, "font scale 1.5");
    eq(DataTheme.dark().metrics.px(3), 3, "scale 1 px");
    check(DataTheme.paper().palette == DataPalette.PAPER, "paper theme palette");
    check(DataPainting.withAlpha(Color.BLACK, 128).getAlpha() == 128, "withAlpha");
    check(DataPainting.ellipsize(null, null, null, 0).isEmpty(), "ellipsize null-safe");
  }

  // ---------------------------------------------------------------- preview composition

  private static void fillBackground(Graphics2D g, int w, int h) {
    g.setPaint(new GradientPaint(0, 0, new Color(0x07141A), 0, h, new Color(0x0F2630)));
    g.fillRect(0, 0, w, h);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setColor(DataPainting.withAlpha(DataPalette.DARK.accent, 16));
    g.fillOval(w - 360, -220, 520, 520);
    g.setColor(DataPainting.withAlpha(DataPalette.DARK.lead, 10));
    g.fillOval(-200, h - 160, 480, 320);
  }

  private static void previewHeader(Graphics2D g, int w, String title, String subtitle) {
    DataPainting.tracked(g, "LIZZIEYZY REFRESH  \u00b7  JADE INK DATA DISPLAY", DataFonts.bold(9),
        DataPalette.DARK.accent, 44, 34, 1.6f);
    DataPainting.text(g, title, DataFonts.bold(21), DataPalette.DARK.textPrimary, 44, 64);
    DataPainting.text(g, subtitle, DataFonts.regular(11), DataPalette.DARK.textSecondary, 44, 84);
  }

  private static void previewCaption(Graphics2D g, int x, int y, String text) {
    DataPainting.tracked(g, text, DataFonts.bold(9), DataPalette.DARK.textTertiary, x, y, 0.6f);
  }

  private static void paintAt(Graphics2D canvas, JComponent c, int x, int y) {
    Graphics2D g = (Graphics2D) canvas.create();
    try {
      g.translate(x, y);
      g.clipRect(0, 0, c.getWidth(), c.getHeight());
      c.paint(g);
    } finally {
      g.dispose();
    }
  }

  private static CandidateListPanel styledPanel(
      DataTheme theme, DataStrings strings, CandidateListModel model, int w) {
    CandidateListPanel p = new CandidateListPanel(theme);
    p.setStrings(strings);
    p.setModel(model);
    p.setSize(w, p.preferredHeight(w));
    return p;
  }

  private static void writeCandidatesPreview(File file) throws Exception {
    int W = 1240;
    int H = 940;
    BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    fillBackground(g, W, H);
    previewHeader(
        g, W,
        "Candidate list, hero strip and palettes",
        "Painted offscreen from CandidateListPanel / PositionSummaryBar (100 % scale, Dialog font). Sample data, not engine output.");

    DataStrings zh = zhStrings();
    CandidateListModel model = sampleModel();

    // 1) Regular dark candidate list (360 px), selected D4, hover Q4.
    CandidateListPanel c1 = styledPanel(DataTheme.dark(), zh, model, 360);
    c1.setSelectedCoord("D4");
    c1.mouseMoved(new MouseEvent(c1, MouseEvent.MOUSE_MOVED, System.currentTimeMillis(), 0, 120, 32 + 2 * 46 + 23, 0, false));
    previewCaption(g, 40, 116, "CANDIDATE LIST  \u00b7  REGULAR 360 PX  \u00b7  SELECTED D4  \u00b7  HOVER Q4");
    paintAt(g, c1, 40, 124);

    // 2) Compact dark candidate list (280 px).
    CandidateListPanel c2 = styledPanel(DataTheme.dark(), zh, model, 280);
    c2.setSelectedCoord("D4");
    previewCaption(g, 428, 116, "COMPACT 280 PX");
    paintAt(g, c2, 428, 124);

    // 3) Hero strip (392 px) + provisional + waiting.
    PositionSummaryBar s1 = new PositionSummaryBar(DataTheme.dark());
    s1.setStrings(zh);
    s1.setModel(sampleSummary());
    s1.setShowOverline(true);
    s1.setSize(392, s1.preferredHeight(392));
    previewCaption(g, 728, 116, "POSITION SUMMARY  \u00b7  392 PX");
    paintAt(g, s1, 728, 124);

    PositionSummaryBar s2 = new PositionSummaryBar(DataTheme.dark());
    s2.setStrings(zh);
    s2.setModel(provisionalSummary());
    s2.setSize(392, s2.preferredHeight(392));
    previewCaption(g, 728, 124 + s1.getHeight() + 22, "PROVISIONAL  \u00b7  PREVIOUS-MOVE FALLBACK IS FLAGGED");
    paintAt(g, s2, 728, 124 + s1.getHeight() + 30);

    PositionSummaryBar s3 = new PositionSummaryBar(DataTheme.dark());
    s3.setStrings(zh);
    s3.setModel(waitingSummary());
    s3.setSize(392, s3.preferredHeight(392));
    previewCaption(g, 728, 124 + s1.getHeight() + 30 + s2.getHeight() + 22, "WAITING  \u00b7  NO FAKE ZEROS");
    paintAt(g, s3, 728, 124 + s1.getHeight() + 30 + s2.getHeight() + 30);

    // 4) Paper palette candidate list (detached AnalysisFrame/HawkEye look) with 6 rows.
    CandidateListBuilder.Input pin = sampleInput();
    List<MoveData> six = new ArrayList<MoveData>(sampleMoves().subList(0, 6));
    pin.bestMoves = six;
    CandidateListModel paperModel = CandidateListBuilder.build(pin);
    CandidateListPanel c3 = styledPanel(DataTheme.paper(), zh, paperModel, 360);
    c3.setSelectedCoord("R14");
    int paperY = Math.max(124 + c1.getHeight() + 30, 124 + s1.getHeight() + 30 + s2.getHeight() + 30 + s3.getHeight() + 30);
    previewCaption(g, 40, paperY - 8, "PAPER PALETTE  \u00b7  DETACHED WINDOW  \u00b7  6 ROWS");
    paintAt(g, c3, 40, paperY);

    // 5) Paper hero strip (360 px) beside it.
    PositionSummaryBar s4 = new PositionSummaryBar(DataTheme.paper());
    s4.setStrings(zh);
    s4.setModel(sampleSummary());
    s4.setShowOverline(true);
    s4.setSize(360, s4.preferredHeight(360));
    previewCaption(g, 428, paperY - 8, "PAPER PALETTE  \u00b7  POSITION SUMMARY");
    paintAt(g, s4, 428, paperY);

    g.dispose();
    writePng(img, file);
  }

  private static void writeStatesPreview(File file) throws Exception {
    int W = 1280;
    int H = 368;
    BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    fillBackground(g, W, H);
    previewHeader(
        g, W,
        "Designed states instead of blank panels",
        "CandidateListPanel states at 228 px (compact): no engine, analyzing skeleton, play mode, error, empty. Header + 190 px body.");

    DataStrings zh = zhStrings();
    DataState[] states = {DataState.NO_ENGINE, DataState.ANALYZING, DataState.PLAY_MODE, DataState.ERROR, DataState.NO_DATA};
    String[] labels = {"NO_ENGINE", "ANALYZING", "PLAY_MODE", "ERROR", "NO_DATA / EMPTY"};
    for (int i = 0; i < states.length; i++) {
      int x = 40 + i * (228 + 13);
      CandidateListModel m =
          CandidateListModel.builder()
              .state(states[i])
              .moveNumber(42)
              .toPlayBlack(true)
              .errorDetail(states[i] == DataState.ERROR ? "engine timeout after 5000 ms" : null)
              .build();
      CandidateListPanel p = styledPanel(DataTheme.dark(), zh, m, 228);
      previewCaption(g, x, 112, labels[i] + "  \u00b7  228 PX");
      paintAt(g, p, x, 122);
    }
    g.dispose();
    writePng(img, file);
  }

  private static void writePng(BufferedImage img, File file) throws Exception {
    if (!ImageIO.write(img, "png", file)) throw new AssertionError("no PNG writer");
    check(file.isFile() && file.length() > 4000, "preview written: " + file.getName() + " (" + file.length() + " bytes)");
    System.out.println("preview: " + file.getPath() + "  " + img.getWidth() + "x" + img.getHeight());
  }
}
