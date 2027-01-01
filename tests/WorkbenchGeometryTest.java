import featurecat.lizzie.ui.workbench.WorkbenchGeometry;
import featurecat.lizzie.ui.workbench.WorkbenchGeometry.Input;
import featurecat.lizzie.ui.workbench.WorkbenchGeometry.Rects;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Dependency-free tests for the pure Studio workbench geometry solver.
 *
 * <p>Round 1 (task-9) compact rebalance: the 1065x700 window (canvas ~1065x588) uses the left-rail shape
 * (sub-board + variation + comment on the left; candidates + position on the right) so the candidate list
 * receives the whole right-rail pool, the chart keeps >= 120 px and captures sit in the Position card header.
 * The tabbed right-rail shape is used where it fits the targets (e.g. 1100x740, 1000x800, 1420x980, WIDE).
 */
public class WorkbenchGeometryTest {
  private static int checks = 0;

  public static void main(String[] args) {
    testWide1600();
    testWide1440();
    testCompact1065();
    testStandard1280();
    testTight1100();
    testTallTight1000x800();
    testTallNonWide1420();
    testFallbacks();
    testFlagCombinations();
    testInvariants();
    testDeterminismAndSignature();
    System.out.println("WorkbenchGeometryTest OK: " + checks + " assertions passed");
  }

  private static void testWide1600() {
    Rects r = compute(1600, 888);
    check("1600 wide", r != null && r.wide && !r.compact && r.tabbedDetails);
    rect("1600 boardStage", r.boardStage, 262, 12, 896, 864);
    rect("1600 board", r.board, 278, 12, 864, 864);
    rect("1600 candidatesCard", r.candidatesCard, 1168, 12, 420, 339);
    rect("1600 candidates", r.candidates, 1176, 38, 404, 305);
    rect("1600 positionCard", r.positionCard, 1168, 361, 420, 268);
    rect("1600 positionSummary", r.positionSummary, 1176, 387, 404, 92);
    rect("1600 chart", r.chart, 1176, 479, 404, 142);
    rect("1600 captured (position header)", r.captured, 1436, 363, 140, 22);
    check("1600 captured inside position card", r.positionCard.contains(r.captured));
    rect("1600 detailsCard", r.detailsCard, 1168, 639, 420, 237);
    rect("1600 details", r.details, 1176, 665, 404, 203);
    rect("1600 detailsTabs", r.detailsTabs, 1168, 639, 420, 26);
    check("1600 details not stacked", !WorkbenchGeometry.isSet(r.variationCard) && !WorkbenchGeometry.isSet(r.commentCard));
    int tabMid = r.detailsTabs.x + r.detailsTabs.width / 2;
    check("1600 tab left half = variations", r.detailsTabs.contains(tabMid - 10, r.detailsTabs.y + 12) && tabMid - 10 < tabMid);
    check("1600 tab right half = comment", r.detailsTabs.contains(tabMid + 10, r.detailsTabs.y + 12) && tabMid + 10 > tabMid);
    check("1600 click below header is not a tab", !r.detailsTabs.contains(tabMid - 10, r.detailsTabs.y + r.detailsTabs.height + 4));
    // Round 2: the WIDE left rail is a single large sub-board preview (context moved to StudioTopBar).
    check("1600 no session card", !WorkbenchGeometry.isSet(r.sessionCard) && !WorkbenchGeometry.isSet(r.session));
    rect("1600 subBoardCard", r.subBoardCard, 12, 12, 240, 250);
    rect("1600 subBoard", r.subBoard, 22, 34, 220, 220);
  }

  private static void testWide1440() {
    Rects r = compute(1440, 788);
    check("1440 wide", r != null && r.wide && r.tabbedDetails);
    rect("1440 boardStage", r.boardStage, 245, 12, 777, 764);
    rect("1440 board", r.board, 251, 12, 764, 764);
    rect("1440 candidatesCard", r.candidatesCard, 1032, 12, 396, 288);
    rect("1440 candidates", r.candidates, 1040, 38, 380, 254);
    rect("1440 positionCard", r.positionCard, 1032, 310, 396, 252);
    rect("1440 positionSummary", r.positionSummary, 1040, 336, 380, 92);
    rect("1440 chart", r.chart, 1040, 428, 380, 126);
    rect("1440 captured (position header)", r.captured, 1276, 312, 140, 22);
    rect("1440 detailsCard", r.detailsCard, 1032, 572, 396, 204);
    rect("1440 details", r.details, 1040, 598, 380, 170);
    rect("1440 detailsTabs", r.detailsTabs, 1032, 572, 396, 26);
    check("1440 no session card", !WorkbenchGeometry.isSet(r.sessionCard));
    rect("1440 subBoardCard", r.subBoardCard, 12, 12, 223, 233);
    rect("1440 subBoard", r.subBoard, 22, 34, 203, 203);
  }

  /** Compact left-rail shape: candidates get the whole right pool; chart grows to 170; details stay full-height. */
  private static void testCompact1065() {
    Rects r = compute(1065, 588);
    check("1065 compact left-rail", r != null && !r.wide && r.compact && !r.tabbedDetails);
    rect("1065 boardStage", r.boardStage, 181, 8, 580, 572);
    rect("1065 board", r.board, 185, 8, 572, 572);
    // left rail: sub-board on top, then variation + comment stacked full-height
    rect("1065 subBoardCard", r.subBoardCard, 8, 8, 165, 136);
    rect("1065 subBoard", r.subBoard, 37, 30, 106, 106);
    rect("1065 variationCard", r.variationCard, 8, 152, 165, 210);
    rect("1065 variation", r.variation, 16, 174, 149, 180);
    rect("1065 commentCard", r.commentCard, 8, 370, 165, 210);
    rect("1065 comment", r.comment, 16, 392, 149, 180);
    // right rail: candidates + position only; captures moved into the Position card header
    rect("1065 candidatesCard", r.candidatesCard, 769, 8, 288, 296);
    rect("1065 candidates", r.candidates, 777, 34, 272, 262);
    rect("1065 positionCard", r.positionCard, 769, 312, 288, 268);
    rect("1065 captured", r.captured, 905, 314, 140, 22);
    rect("1065 positionSummary", r.positionSummary, 777, 338, 272, 64);
    rect("1065 chart", r.chart, 777, 402, 272, 170);
    check("1065 no tabbed details", !WorkbenchGeometry.isSet(r.detailsCard));
    check("1065 board keeps the old height-limited size (572)", r.board.height == 572);
    // Candidate visibility targets at the 1065x700 window class.
    check("1065 candidates viewport is compact (<300)", r.candidates.width - 8 < 300);
    int rowH = WorkbenchGeometry.candidateRowHeight(r.candidates.width + 16);
    check("1065 candidate row height is 38", rowH == 38);
    check("1065 shows >= 4 candidate cards", r.candidates.height >= rowH * 4 + 4);
    check("1065 shows ~6.8 candidate cards", r.candidates.height / rowH >= 6);
    check("1065 chart >= 120", r.chart.height >= WorkbenchGeometry.CHART_MIN_H);
    check("1065 chart uses spare height (170)", r.chart.height == 170);
    check("1065 summary fits 56..100", r.positionSummary.height >= 56 && r.positionSummary.height <= 100);
    check("1065 summary spans the rail inner width", r.positionSummary.width == r.candidates.width);
  }

  /** Standard left-rail shape: candidates 362 px (7.8 rows), chart 170, details 221 each, sub-board 124. */
  private static void testStandard1280() {
    Rects r = compute(1280, 688);
    check("1280 standard left-rail", r != null && !r.wide && !r.compact && !r.tabbedDetails);
    rect("1280 boardStage", r.boardStage, 214, 8, 704, 672);
    rect("1280 board", r.board, 230, 8, 672, 672);
    rect("1280 subBoardCard", r.subBoardCard, 8, 8, 198, 154);
    rect("1280 subBoard", r.subBoard, 45, 30, 124, 124);
    rect("1280 variationCard", r.variationCard, 8, 170, 198, 251);
    rect("1280 variation", r.variation, 16, 192, 182, 221);
    rect("1280 commentCard", r.commentCard, 8, 429, 198, 251);
    rect("1280 comment", r.comment, 16, 451, 182, 221);
    rect("1280 candidatesCard", r.candidatesCard, 926, 8, 346, 396);
    rect("1280 candidates", r.candidates, 934, 34, 330, 362);
    rect("1280 positionCard", r.positionCard, 926, 412, 346, 268);
    rect("1280 captured", r.captured, 1120, 414, 140, 22);
    rect("1280 positionSummary", r.positionSummary, 934, 438, 330, 64);
    rect("1280 chart", r.chart, 934, 502, 330, 170);
    check("1280 no tabbed details", !WorkbenchGeometry.isSet(r.detailsCard));
    check("1280 session card absent", !WorkbenchGeometry.isSet(r.sessionCard));
    check("1280 candidates fit >= 7 rows at 46 px", r.candidates.height >= 7 * 46 + 4);
  }

  /** Tall narrow window still gets the tabbed right rail (board stays height-limited at 724). */
  private static void testTight1100() {
    Rects r = compute(1100, 740);
    check("1100 tight", r != null && !r.wide && r.compact && r.tabbedDetails);
    rect("1100 boardStage", r.boardStage, 8, 8, 779, 724);
    rect("1100 board", r.board, 35, 8, 724, 724);
    rect("1100 candidatesCard", r.candidatesCard, 795, 8, 297, 190);
    rect("1100 candidates", r.candidates, 803, 34, 281, 156);
    rect("1100 positionCard", r.positionCard, 795, 206, 297, 218);
    rect("1100 captured", r.captured, 940, 208, 140, 22);
    rect("1100 positionSummary", r.positionSummary, 803, 232, 281, 64);
    rect("1100 chart", r.chart, 803, 296, 281, 120);
    rect("1100 subBoardCard", r.subBoardCard, 795, 432, 297, 163);
    rect("1100 subBoard", r.subBoard, 877, 454, 133, 133);
    rect("1100 detailsCard", r.detailsCard, 795, 603, 297, 129);
    rect("1100 details", r.details, 803, 629, 281, 95);
    rect("1100 detailsTabs", r.detailsTabs, 795, 603, 297, 26);
    check("1100 no left-rail detail cards", !WorkbenchGeometry.isSet(r.variationCard) && !WorkbenchGeometry.isSet(r.commentCard));
    check("1100 board keeps width", r.board.width == 724);
    check("1100 chart >= 120", r.chart.height >= 120);
    int rowH = WorkbenchGeometry.candidateRowHeight(r.candidates.width + 16);
    check("1100 candidates >= 4 rows", r.candidates.height >= rowH * 4 + 4);
  }

  /** 1000x800: compact width but enough height for the tabbed rail; candidates 182 px (4.7 rows @38). */
  private static void testTallTight1000x800() {
    Rects r = compute(1000, 800);
    check("1000x800 tight", r != null && !r.wide && r.compact && r.tabbedDetails);
    rect("1000x800 boardStage", r.boardStage, 8, 8, 706, 784);
    rect("1000x800 board", r.board, 8, 47, 706, 706);
    rect("1000x800 candidatesCard", r.candidatesCard, 722, 8, 270, 216);
    rect("1000x800 candidates", r.candidates, 730, 34, 254, 182);
    rect("1000x800 positionCard", r.positionCard, 722, 232, 270, 218);
    rect("1000x800 captured", r.captured, 840, 234, 140, 22);
    rect("1000x800 positionSummary", r.positionSummary, 730, 258, 254, 64);
    rect("1000x800 chart", r.chart, 730, 322, 254, 120);
    rect("1000x800 subBoardCard", r.subBoardCard, 722, 458, 270, 170);
    rect("1000x800 subBoard", r.subBoard, 787, 480, 140, 140);
    rect("1000x800 detailsCard", r.detailsCard, 722, 636, 270, 156);
    rect("1000x800 details", r.details, 730, 662, 254, 122);
    rect("1000x800 detailsTabs", r.detailsTabs, 722, 636, 270, 26);
    check("1000x800 candidates >= 4 rows", r.candidates.height >= 4 * 38 + 4);
  }

  /** 1420x980 is wide but its 1.45 aspect misses the 1.5 WIDE rule: tabbed right rail, board 964. */
  private static void testTallNonWide1420() {
    Rects r = compute(1420, 980);
    check("1420x980 non-wide tall", r != null && !r.wide && !r.compact && r.tabbedDetails);
    rect("1420x980 boardStage", r.boardStage, 8, 8, 1036, 964);
    rect("1420x980 board", r.board, 44, 8, 964, 964);
    rect("1420x980 candidatesCard", r.candidatesCard, 1052, 8, 360, 267);
    rect("1420x980 candidates", r.candidates, 1060, 34, 344, 233);
    rect("1420x980 positionCard", r.positionCard, 1052, 283, 360, 283);
    rect("1420x980 captured", r.captured, 1260, 285, 140, 22);
    rect("1420x980 positionSummary", r.positionSummary, 1060, 309, 344, 92);
    rect("1420x980 chart", r.chart, 1060, 401, 344, 157);
    rect("1420x980 subBoardCard", r.subBoardCard, 1052, 574, 360, 200);
    rect("1420x980 subBoard", r.subBoard, 1147, 596, 170, 170);
    rect("1420x980 detailsCard", r.detailsCard, 1052, 782, 360, 190);
    rect("1420x980 details", r.details, 1060, 808, 344, 156);
    rect("1420x980 detailsTabs", r.detailsTabs, 1052, 782, 360, 26);
    check("1420x980 candidates >= 4 rows at 46", r.candidates.height >= 4 * 46 + 4);
  }

  private static void testFallbacks() {
    Input off = new Input(1600, 888);
    off.studio = false;
    check("studio=false falls back", WorkbenchGeometry.compute(off) == null);
    check("narrow falls back", compute(900, 600) == null);
    check("portrait falls back", compute(1000, 1100) == null);
    check("near-square falls back", compute(1000, 900) == null);
    check("too short falls back", compute(1065, 480) == null);
    check("just fits at 500 high", compute(1065, 500) != null);
    check("tiny 980x520 still works", compute(980, 520) != null);
    // Very small canvases: no crash and every returned rect remains valid.
    check("880x700 falls back", compute(880, 700) == null);
  }

  private static void testFlagCombinations() {
    // No data panels at all: the right rail collapses, the wide left rail stays for the session card.
    Input none = new Input(1600, 800);
    none.showCandidates = false;
    none.showWinrateGraph = false;
    none.showCaptured = false;
    none.showSubBoard = false;
    none.showVariationGraph = false;
    none.showComment = false;
    Rects r = WorkbenchGeometry.compute(none);
    check("all-off wide still returns rects", r != null);
    check("all-off right rail collapses", r.boardStage.x + r.boardStage.width == 1600 - 12);
    check("all-off no cards", !WorkbenchGeometry.isSet(r.candidatesCard)
        && !WorkbenchGeometry.isSet(r.positionCard)
        && !WorkbenchGeometry.isSet(r.detailsCard)
        && !WorkbenchGeometry.isSet(r.variationCard)
        && !WorkbenchGeometry.isSet(r.commentCard)
        && !WorkbenchGeometry.isSet(r.subBoardCard));
    check("all-off wide has no session/sub-board card", !WorkbenchGeometry.isSet(r.sessionCard)
        && !WorkbenchGeometry.isSet(r.subBoardCard)
        && !WorkbenchGeometry.isSet(r.session));

    // No details on a compact window: left rail collapses, tabbed right rail is used, board gets wider.
    Input noDetails = new Input(1065, 588);
    noDetails.showVariationGraph = false;
    noDetails.showComment = false;
    Rects r2 = WorkbenchGeometry.compute(noDetails);
    check("no details compact returns rects", r2 != null);
    check("no details => no left rail", r2.boardStage.x == 8);
    check("no details => no variation/comment/tab", !WorkbenchGeometry.isSet(r2.variationCard)
        && !WorkbenchGeometry.isSet(r2.commentCard)
        && !WorkbenchGeometry.isSet(r2.detailsCard));
    check("no details => board col wider", r2.boardStage.width > 575);
    check("no details => tabbed right rail used", r2.boardStage.width == 753 && r2.candidates.height == 168);

    // Comment only (compact): left-rail shape with sub-board + one comment card.
    Input commentOnly = new Input(1065, 588);
    commentOnly.showVariationGraph = false;
    Rects r3 = WorkbenchGeometry.compute(commentOnly);
    check("comment-only returns rects", r3 != null && WorkbenchGeometry.isSet(r3.commentCard));
    check("comment-only variation hidden", !WorkbenchGeometry.isSet(r3.variationCard));
    check("comment-only left rail visible", r3.commentCard.x == 8);
    check("comment-only sub-board also in left rail", r3.subBoardCard.x == 8 && r3.subBoardCard.y == 8);
    check("comment-only comment content tall", r3.comment.height >= 350);

    // No candidates: remaining right-rail cards stay; tabbed shape fits without candidates.
    Input noCand = new Input(1065, 588);
    noCand.showCandidates = false;
    Rects r4 = WorkbenchGeometry.compute(noCand);
    check("no-candidates returns rects", r4 != null && !WorkbenchGeometry.isSet(r4.candidatesCard));
    check("no-candidates sub-board remains", WorkbenchGeometry.isSet(r4.subBoardCard));
    check("no-candidates tabbed details", r4.tabbedDetails && WorkbenchGeometry.isSet(r4.detailsCard));

    // Winrate graph off: no summary/chart; captured chip remains in the Position card header.
    Input noGraph = new Input(1065, 588);
    noGraph.showWinrateGraph = false;
    Rects r5 = WorkbenchGeometry.compute(noGraph);
    check("no-graph returns rects", r5 != null);
    check("no-graph summary/chart hidden", !WorkbenchGeometry.isSet(r5.positionSummary) && !WorkbenchGeometry.isSet(r5.chart));
    check("no-graph captured kept", WorkbenchGeometry.isSet(r5.captured));
    check("no-graph captured is in the position header", r5.positionCard.contains(r5.captured));
    check("no-graph candidates still >= 4 rows", r5.candidates.height >= 4 * 38 + 4);
    check("no-graph position card is just a header (34 px)", r5.positionCard.height == 34);

    // Winrate graph off on WIDE: the Position card shrinks to its header, holding the captures chip.
    Input noGraphWide = new Input(1600, 888);
    noGraphWide.showWinrateGraph = false;
    Rects r6 = WorkbenchGeometry.compute(noGraphWide);
    check("no-graph wide returns rects", r6 != null);
    check("no-graph wide: position card is just a 34 px header", r6.positionCard.height == 34
        && WorkbenchGeometry.isSet(r6.positionCard));
    check("no-graph wide: no summary/chart", !WorkbenchGeometry.isSet(r6.positionSummary)
        && !WorkbenchGeometry.isSet(r6.chart));
    check("no-graph wide: captured inside position header", WorkbenchGeometry.isSet(r6.captured)
        && r6.positionCard.contains(r6.captured));
    check("no-graph wide: details still tabbed", WorkbenchGeometry.isSet(r6.detailsCard) && r6.tabbedDetails);
    check("no-graph wide: no session card", !WorkbenchGeometry.isSet(r6.sessionCard));

    // Winrate graph off + captured off: no position card anywhere; candidates use the extra space.
    Input noGraphNoCap = new Input(1065, 588);
    noGraphNoCap.showWinrateGraph = false;
    noGraphNoCap.showCaptured = false;
    Rects r7 = WorkbenchGeometry.compute(noGraphNoCap);
    check("no-graph/no-cap returns rects", r7 != null && !WorkbenchGeometry.isSet(r7.positionCard));
    check("no-graph/no-cap candidates taller", r7.candidates.height > r5.candidates.height);
  }

  private static void testInvariants() {
    int nonNull = 0;
    int wideCount = 0;
    int leftRailCount = 0;
    int tightCount = 0;
    for (int w = 980; w <= 2000; w += 40) {
      for (int h = 500; h <= 1100; h += 30) {
        if (w <= h) continue;
        Rects r = compute(w, h);
        if (r == null) continue;
        nonNull++;
        if (r.wide) wideCount++;
        else if (r.tabbedDetails) tightCount++;
        else if (WorkbenchGeometry.isSet(r.variationCard) || WorkbenchGeometry.isSet(r.commentCard)) leftRailCount++;
        String tag = w + "x" + h;
        List<Rectangle> top = new ArrayList<Rectangle>();
        top.add(r.boardStage);
        top.add(r.sessionCard);
        top.add(r.candidatesCard);
        top.add(r.positionCard);
        top.add(r.subBoardCard);
        top.add(r.detailsCard);
        top.add(r.variationCard);
        top.add(r.commentCard);
        for (Rectangle x : top) {
          if (!WorkbenchGeometry.isSet(x)) continue;
          check(tag + " inside canvas " + x, x.x >= 0 && x.y >= 0 && x.x + x.width <= w && x.y + x.height <= h);
        }
        // no two top-level regions overlap
        for (int i = 0; i < top.size(); i++) {
          for (int j = i + 1; j < top.size(); j++) {
            Rectangle a = top.get(i), b = top.get(j);
            if (!WorkbenchGeometry.isSet(a) || !WorkbenchGeometry.isSet(b)) continue;
            check(tag + " overlap " + a + " / " + b, !a.intersects(b));
          }
        }
        // board square, inside stage, not smaller than the minimum
        check(tag + " board square", r.board.width == r.board.height);
        check(tag + " board in stage", r.boardStage.contains(r.board));
        check(tag + " board >= minBoardSide", r.board.width >= 24);
        // inner rects stay inside their cards
        check(tag + " candidates content", inside(r.candidates, r.candidatesCard));
        check(tag + " positionSummary content", inside(r.positionSummary, r.positionCard));
        check(tag + " chart content", inside(r.chart, r.positionCard));
        check(tag + " captured content", inside(r.captured, r.positionCard) || inside(r.captured, r.sessionCard));
        check(tag + " subBoard content", inside(r.subBoard, r.subBoardCard));
        check(tag + " variation content", inside(r.variation, r.variationCard));
        check(tag + " comment content", inside(r.comment, r.commentCard));
        check(tag + " details content", inside(r.details, r.detailsCard));
        check(tag + " detailsTabs in card", inside(r.detailsTabs, r.detailsCard));
        check(tag + " session content", inside(r.session, r.sessionCard));

        // ---- task-9 targets (all sizes, all flag combinations)
        if (inDefault(w, h).showWinrateGraph) {
          check(tag + " chart rect present", WorkbenchGeometry.isSet(r.chart));
          check(tag + " chart >= 120", r.chart.height >= WorkbenchGeometry.CHART_MIN_H);
          check(tag + " chart inside position card", r.chart.y + r.chart.height <= r.positionCard.y + r.positionCard.height);
        }
        if (inDefault(w, h).showCandidates) {
          int railW = r.candidates.width + 2 * WorkbenchGeometry.CARD_INNER_PAD;
          int rowH = WorkbenchGeometry.candidateRowHeight(railW);
          check(tag + " candidates >= 4 rows (" + r.candidates.height + " vs " + (rowH * 4 + 4) + ")",
              r.candidates.height >= rowH * WorkbenchGeometry.CAND_TARGET_ROWS + WorkbenchGeometry.CAND_LIST_PAD);
          check(tag + " candidates viewport has room for a scrollbar",
              r.candidates.width - WorkbenchGeometry.CAND_SCROLLBAR_W > 200);
        }
        if (inDefault(w, h).showSubBoard) {
          check(tag + " sub-board stays visible", WorkbenchGeometry.isSet(r.subBoard));
          check(tag + " sub-board >= 72", r.subBoard.width >= 72);
        }
        if (inDefault(w, h).showVariationGraph || inDefault(w, h).showComment) {
          boolean detailsSet = WorkbenchGeometry.isSet(r.detailsCard)
              || WorkbenchGeometry.isSet(r.variationCard)
              || WorkbenchGeometry.isSet(r.commentCard);
          check(tag + " details have a home", detailsSet);
        }
        // the board should stay dominant in normal landscape sizes
        if (w >= 1065 && h >= 560) {
          check(tag + " board not starved", r.board.height >= Math.min(w, h) * 0.80);
        }
      }
    }
    check("invariant sweep produced layouts", nonNull > 150);
    check("sweep exercised wide shape", wideCount > 20);
    check("sweep exercised left-rail shape", leftRailCount > 20);
    check("sweep exercised tight tabbed shape", tightCount > 20);
  }

  private static Input inDefault(int w, int h) {
    Input in = new Input(w, h);
    in.minBoardSide = 24;
    return in;
  }

  private static void testDeterminismAndSignature() {
    Input a = new Input(1600, 888);
    Rects r1 = WorkbenchGeometry.compute(a);
    Rects r2 = WorkbenchGeometry.compute(a);
    check("deterministic board", r1.board.equals(r2.board));
    check("deterministic candidates", r1.candidatesCard.equals(r2.candidatesCard));
    String sig = a.signature();
    a.showComment = false;
    check("signature changes with flags", !sig.equals(a.signature()));
    check("signature is stable", a.signature().equals(a.signature()));
    // Row-height helper mirrors CandidateListPanel thresholds.
    check("row helper compact", WorkbenchGeometry.candidateRowHeight(288) == 38);
    check("row helper regular", WorkbenchGeometry.candidateRowHeight(330) == 46);
    check("row helper wide", WorkbenchGeometry.candidateRowHeight(420 + 0) == 46);
    check("rows helper compact target", WorkbenchGeometry.candidateRowsHeight(288, 4) == 4 * 38 + 4);
    check("rows helper regular target", WorkbenchGeometry.candidateRowsHeight(330, 4) == 4 * 46 + 4);
  }

  private static Rects compute(int w, int h) {
    return WorkbenchGeometry.compute(inDefault(w, h));
  }

  private static boolean inside(Rectangle inner, Rectangle outer) {
    if (!WorkbenchGeometry.isSet(inner)) return true;
    if (!WorkbenchGeometry.isSet(outer)) return false;
    return inner.x >= outer.x
        && inner.y >= outer.y
        && inner.x + inner.width <= outer.x + outer.width
        && inner.y + inner.height <= outer.y + outer.height;
  }

  private static void rect(String name, Rectangle r, int x, int y, int w, int h) {
    check(name + " expected " + x + "," + y + "," + w + "," + h + " got " + r,
        r.x == x && r.y == y && r.width == w && r.height == h);
  }

  private static void check(String name, boolean ok) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + name);
  }
}
