package featurecat.lizzie.ui.workbench;

import java.awt.Rectangle;

/**
 * Pure geometry solver for the "Studio" main-window workbench.
 *
 * <p>The solver is deliberately free of Swing, Config and game state. Callers pass a plain {@link Input}
 * snapshot and receive an {@link Rects} set in <em>paint/logical coordinates</em>: origin at the top-left of
 * {@code mainPanel}, one unit = one paint pixel (the same space the legacy {@code paintMianPanel} formulas use).
 * Child component bounds are derived from these rects by the caller with the existing DPI conversion helpers.
 *
 * <p>Shapes produced for Normal landscape windows:
 *
 * <pre>
 *   WIDE (W &gt;= 1400 and W &gt;= 1.5 * H):
 *     [ left: large Sub-board ] [ board stage ] [ right: Candidates | Position | Details tabs ]
 *   NARROW, "tabbed" (W &lt; 1400, or tall narrow): the tabbed right rail fits the targets
 *     [ board stage ] [ right: Candidates | Position (+captures) | Sub-board | Details tabs ]
 *   NARROW, "left rail" (compact / short canvases where the tabbed rail would squeeze Candidates below
 *   4 cards or the chart below 120 px):
 *     [ left: Sub-board + Variation + Comment ] [ board stage ] [ right: Candidates | Position (+captures) ]
 * </pre>
 *
 * <p>Compact rebalance (round 1): the previous "roomy" left-rail/right-rail mix is replaced by the shapes above.
 * In particular the 1065x700 window (canvas ~1065x588) now uses the left-rail shape: the candidate card gets
 * the full right-rail pool (>= 4, typically 6+ candidate cards), the chart always keeps a usable height
 * ({@link #CHART_MIN_H} px) and the details keep two full-height stacked cards. In the tabbed shape the
 * candidate pool is allocated so that the 4-card target is guaranteed before the extra is split 1.5:1 with the
 * Details tab. Captures live in the Position card header on every shape so they never cost a separate strip.
 * Round 2: the WIDE left-rail Session card is gone — the new StudioTopBar carries game context/engine status —
 * leaving the rail as one large sub-board preview.
 *
 * <p>Every painted surface is still produced by the original renderers/painters. When the window is too small
 * (or not landscape, or the feature is disabled) {@link #compute(Input)} returns {@code null} and the caller
 * falls back to the legacy "classic" layout.
 */
public final class WorkbenchGeometry {

  /** Below this canvas size the Studio layout is not attempted. */
  public static final int MIN_CANVAS_WIDTH = 980;

  public static final int MIN_CANVAS_HEIGHT = 500;

  /** A canvas narrower than this multiple of its height is treated as too square: legacy layout. */
  public static final int MIN_CANVAS_RATIO_PERCENT = 115;

  /** Left rail with Session + Sub-board appears at this canvas width and above (plus the 1.5 ratio rule). */
  public static final int WIDE_MIN_WIDTH = 1400;

  /** Below this width the layout uses compact metrics. */
  public static final int COMPACT_MAX_WIDTH = 1180;

  /** Below this canvas height the layout uses compact metrics. */
  public static final int COMPACT_MAX_HEIGHT = 640;

  /** Below this height the position/chart cards use compact heights. */
  public static final int LOW_HEIGHT = 720;

  /** Below this board-column width Studio gives up and the legacy layout takes over. */
  public static final int MIN_BOARD_COLUMN_WIDTH = 440;

  // Card metrics shared with WorkbenchChrome / LizzieFrame painting.
  public static final int CARD_HEAD = 26;
  public static final int CARD_FOOT = 8;
  public static final int DETAIL_HEAD = 22;
  public static final int CARD_INNER_PAD = 8;

  // Candidate list metrics mirrored from CandidateListPanel (read-only contract; the panel stays the source).
  /** Width of the always-on vertical candidate scrollbar in Studio ({@code WorkbenchScrollBarUI}). */
  public static final int CAND_SCROLLBAR_W = 8;

  /** CandidateListPanel switches to compact 38 px rows below this viewport width (and to 50 px at 460+). */
  public static final int CAND_COMPACT_WIDTH = 300;

  public static final int CAND_WIDE_WIDTH = 460;

  public static final int CAND_ROW_H_COMPACT = 38;

  public static final int CAND_ROW_H_REGULAR = 46;

  public static final int CAND_ROW_H_WIDE = 50;

  /** Minimum number of fully visible candidate cards the Studio rail targets. */
  public static final int CAND_TARGET_ROWS = 4;

  /** CandidateListPanel adds 4 px of bottom padding to its preferred height. */
  public static final int CAND_LIST_PAD = 4;

  /** Candidate cards kept when the extra rail height is better spent on the chart. */
  public static final int CAND_CAP_ROWS = 6;

  /** Minimum usable height of the new Jade Ink winrate chart; never shrunk below this. */
  public static final int CHART_MIN_H = 120;

  /** Maximum height the chart grows to before the remaining rail height goes back to the candidates. */
  public static final int CHART_MAX_H = 170;

  /** Captures chip embedded in the Position card header (non-WIDE shapes). */
  public static final int CAPTURE_HEADER_W = 140;

  public static final int CAPTURE_HEADER_H = 22;

  private WorkbenchGeometry() {}

  /** Snapshot of every input that can change the Studio geometry. */
  public static final class Input {
    /** Canvas (mainPanel) width in paint/logical pixels. */
    public int width;
    /** Canvas (mainPanel) height in paint/logical pixels. */
    public int height;
    /** Minimum square side the board renderer must be allowed to draw. */
    public int minBoardSide = 24;
    /** False disables Studio (classic layout); usually mirrors Config.workbenchLayout. */
    public boolean studio = true;

    public boolean showCandidates = true;
    public boolean showWinrateGraph = true;
    public boolean showCaptured = true;
    public boolean showSubBoard = true;
    public boolean showVariationGraph = true;
    public boolean showComment = true;
    public boolean showStatus = true;

    public Input() {}

    public Input(int width, int height) {
      this.width = width;
      this.height = height;
    }

    public String signature() {
      return width
          + "x"
          + height
          + "|m"
          + minBoardSide
          + "|s"
          + (studio ? 1 : 0)
          + "|c"
          + (showCandidates ? 1 : 0)
          + "|g"
          + (showWinrateGraph ? 1 : 0)
          + "|p"
          + (showCaptured ? 1 : 0)
          + "|b"
          + (showSubBoard ? 1 : 0)
          + "|v"
          + (showVariationGraph ? 1 : 0)
          + "|k"
          + (showComment ? 1 : 0)
          + "|t"
          + (showStatus ? 1 : 0);
    }
  }

  /**
   * Resolved regions in paint/logical coordinates relative to {@code mainPanel}. A region whose feature is hidden
   * is a zero-width/zero-height rectangle; use {@link #isSet(Rectangle)} before drawing/laying it out.
   */
  public static final class Rects {
    public int width;
    public int height;
    public boolean wide;
    public boolean compact;
    /** True when details are a single tabbed card in the right rail; false for the left-rail stack. */
    public boolean tabbedDetails;

    /** Board column: the full stage; the square board is centred inside it. */
    public Rectangle boardStage = new Rectangle();

    /** The square passed to {@code BoardRenderer.setLocation/setBoardLength}. */
    public Rectangle board = new Rectangle();

    /** Card shell + inner content rect of the candidate list. */
    public Rectangle candidatesCard = new Rectangle();

    public Rectangle candidates = new Rectangle();

    /** Position card: stats block, chart and (non-WIDE) the captures chip in its header row. */
    public Rectangle positionCard = new Rectangle();

    public Rectangle captured = new Rectangle();
    public Rectangle positionSummary = new Rectangle();
    public Rectangle chart = new Rectangle();

    /** Sub-board card + the square passed to SubBoardRenderer. */
    public Rectangle subBoardCard = new Rectangle();

    public Rectangle subBoard = new Rectangle();

    /** Details in the left rail (stacked cards): variation tree and comment. */
    public Rectangle variationCard = new Rectangle();

    public Rectangle variation = new Rectangle();
    public Rectangle commentCard = new Rectangle();
    public Rectangle comment = new Rectangle();

    /** Details as a single tabbed card in the right rail. */
    public Rectangle detailsCard = new Rectangle();

    public Rectangle details = new Rectangle();

    /** Hit area for the two tab labels (the header row of {@link #detailsCard}). */
    public Rectangle detailsTabs = new Rectangle();

    /** Session card (WIDE only): game identity, engine status, captures. */
    public Rectangle sessionCard = new Rectangle();

    public Rectangle session = new Rectangle();
  }

  public static boolean isSet(Rectangle r) {
    return r != null && r.width > 0 && r.height > 0;
  }

  private static int clamp(int min, int value, int max) {
    if (value < min) return min;
    if (value > max) return max;
    return value;
  }

  /** The viewport width {@code CandidateListPanel} will actually see for a right rail of {@code rightW}. */
  public static int candidateViewportWidth(int rightW) {
    return rightW - 2 * CARD_INNER_PAD - CAND_SCROLLBAR_W;
  }

  /** Row height CandidateListPanel selects for a right rail of {@code rightW} (mirrors CandidateListPanel). */
  public static int candidateRowHeight(int rightW) {
    int viewport = candidateViewportWidth(rightW);
    if (viewport < CAND_COMPACT_WIDTH) return CAND_ROW_H_COMPACT;
    if (viewport >= CAND_WIDE_WIDTH) return CAND_ROW_H_WIDE;
    return CAND_ROW_H_REGULAR;
  }

  /** Height of {@code rows} candidate cards at the given right-rail width, including the panel's 4 px pad. */
  public static int candidateRowsHeight(int rightW, int rows) {
    return candidateRowHeight(rightW) * rows + CAND_LIST_PAD;
  }

  /**
   * Computes the Studio layout for the given snapshot, or {@code null} when the legacy layout should be used
   * (feature disabled, too small, portrait, or not enough room for the minimum card sizes).
   */
  public static Rects compute(Input in) {
    if (in == null || !in.studio) return null;
    final int W = in.width;
    final int H = in.height;
    if (W < MIN_CANVAS_WIDTH || H < MIN_CANVAS_HEIGHT || W <= H) return null;
    // Nearly-square canvases keep the legacy layout: the Studio rails would starve the board there.
    if (W * 100 < H * MIN_CANVAS_RATIO_PERCENT) return null;

    if (W >= WIDE_MIN_WIDTH && W * 100 >= H * 150) {
      Rects wide = computeWide(in);
      if (wide != null) return wide;
    }
    return computeNarrow(in);
  }

  // ======================================================================================
  // WIDE: left = Session + Sub-board; right = Candidates + Position + Details (tabbed).
  // ======================================================================================

  private static Rects computeWide(Input in) {
    final int W = in.width;
    final int H = in.height;
    final int pad = 12;
    final int gap = 10;
    final int railH = H - 2 * pad;
    final boolean low = H < LOW_HEIGHT;

    final int nDetails = (in.showVariationGraph ? 1 : 0) + (in.showComment ? 1 : 0);
    final int leftW = clamp(208, Math.round(W * 0.155f), 240);
    int rightW = clamp(300, Math.round(W * 0.275f), 420);

    // Round 2 (task-10): the StudioTopBar now carries game context + engine status, so the WIDE left rail no
    // longer needs the Session card. Captures move to the Position card header like the narrow shapes and the
    // rail becomes a single large sub-board preview.
    final boolean positionContent = in.showWinrateGraph || in.showCaptured;
    final boolean rightHasContent = in.showCandidates || positionContent || nDetails > 0;
    if (!rightHasContent) rightW = 0;

    final int colX = pad + leftW + gap;
    final int boardColW = W - colX - (rightW > 0 ? gap + rightW : 0) - pad;
    if (boardColW < MIN_BOARD_COLUMN_WIDTH) return null;

    final Rects r = new Rects();
    r.width = W;
    r.height = H;
    r.wide = true;
    r.compact = false;

    final int boardSide = Math.max(Math.min(boardColW, railH), in.minBoardSide);
    r.boardStage.setBounds(colX, pad, boardColW, railH);
    r.board.setBounds(
        colX + (boardColW - boardSide) / 2, pad + (railH - boardSide) / 2, boardSide, boardSide);

    // ---- left rail: one large sub-board preview (context/engine moved into StudioTopBar)
    if (in.showSubBoard) {
      int side = Math.min(leftW - 20, clamp(200, Math.round(H * 0.28f), 300));
      int cardH = DETAIL_HEAD + side + CARD_FOOT;
      r.subBoardCard.setBounds(pad, pad, leftW, cardH);
      r.subBoard.setBounds(pad + (leftW - side) / 2, pad + DETAIL_HEAD, side, side);
    }
    if (rightW == 0) return r;

    // ---- right rail
    final int railX = W - pad - rightW;
    final int innerW = rightW - 2 * CARD_INNER_PAD;
    final int summaryH = in.showWinrateGraph ? (low ? 64 : 92) : 0;
    final int chartH =
        in.showWinrateGraph
            ? (low ? CHART_MIN_H : clamp(CHART_MIN_H, Math.round(H * 0.16f), CHART_MAX_H))
            : 0;
    final int positionCardH =
        positionContent ? CARD_HEAD + summaryH + chartH + CARD_FOOT : 0;
    final int candChrome = in.showCandidates ? CARD_HEAD + CARD_FOOT : 0;
    final int detailsChrome = nDetails > 0 ? CARD_HEAD + CARD_FOOT : 0;
    final int nCards =
        (in.showCandidates ? 1 : 0) + (positionContent ? 1 : 0) + (nDetails > 0 ? 1 : 0);
    final int gaps = Math.max(0, nCards - 1) * gap;
    final int candTarget = candidateRowsHeight(rightW, CAND_TARGET_ROWS);
    final int detailMin = 100;
    final int need = (in.showCandidates ? candTarget : 0) + (nDetails > 0 ? detailMin : 0);

    final int pool = railH - positionCardH - candChrome - detailsChrome - gaps;
    if (pool < need) return null;

    int candContent = 0;
    int detailsContent = 0;
    if (nDetails > 0) {
      if (in.showCandidates) {
        int wish = Math.round(pool * 0.6f);
        candContent = Math.max(candTarget, Math.min(wish, pool - detailMin));
        if (candContent > pool - detailMin) candContent = pool - detailMin;
        detailsContent = pool - candContent;
      } else {
        detailsContent = pool;
      }
    } else if (in.showCandidates) {
      candContent = pool;
    }

    int y = pad;
    if (in.showCandidates) {
      r.candidatesCard.setBounds(railX, y, rightW, CARD_HEAD + candContent + CARD_FOOT);
      r.candidates.setBounds(railX + CARD_INNER_PAD, y + CARD_HEAD, innerW, candContent);
      y += r.candidatesCard.height + gap;
    }
    if (positionContent) {
      r.positionCard.setBounds(railX, y, rightW, positionCardH);
      if (in.showCaptured) {
        r.captured.setBounds(
            railX + rightW - 12 - CAPTURE_HEADER_W, y + 2, CAPTURE_HEADER_W, CAPTURE_HEADER_H);
      }
      int cy = y + CARD_HEAD;
      if (summaryH > 0) {
        r.positionSummary.setBounds(railX + CARD_INNER_PAD, cy, innerW, summaryH);
        cy += summaryH;
      }
      if (chartH > 0) {
        r.chart.setBounds(railX + CARD_INNER_PAD, cy, innerW, chartH);
      }
      y += positionCardH + gap;
    }
    if (nDetails > 0) {
      r.detailsCard.setBounds(railX, y, rightW, CARD_HEAD + detailsContent + CARD_FOOT);
      r.details.setBounds(railX + CARD_INNER_PAD, y + CARD_HEAD, innerW, detailsContent);
      r.detailsTabs.setBounds(railX, y, rightW, CARD_HEAD);
    }
    r.tabbedDetails = nDetails > 0;
    return r;
  }

  // ======================================================================================
  // NARROW: tabbed right rail when it fits the targets; otherwise the left-rail shape.
  // ======================================================================================

  private static Rects computeNarrow(Input in) {
    final int W = in.width;
    final int H = in.height;
    final int pad = 8;
    final int gap = 8;
    final int railH = H - 2 * pad;
    final boolean compact = W < COMPACT_MAX_WIDTH || H < COMPACT_MAX_HEIGHT;
    final boolean low = compact || H < LOW_HEIGHT;

    final int nDetails = (in.showVariationGraph ? 1 : 0) + (in.showComment ? 1 : 0);
    final boolean hasPosition;
    final int rightW =
        compact
            ? clamp(260, Math.round(W * 0.27f), 300)
            : clamp(300, Math.round(W * 0.27f), 360);
    final int rowH = candidateRowHeight(rightW);
    final int candFour = rowH * CAND_TARGET_ROWS + CAND_LIST_PAD;
    final int summaryH = in.showWinrateGraph ? (low ? 64 : 92) : 0;
    int chartH =
        in.showWinrateGraph
            ? (low ? CHART_MIN_H : clamp(CHART_MIN_H, Math.round(H * 0.16f), CHART_MAX_H))
            : 0;
    final int subTarget = clamp(low ? 96 : 120, Math.round(0.18f * H), low ? 140 : 170);
    final int subMin = low ? 72 : 96;
    final int candChrome = in.showCandidates ? CARD_HEAD + CARD_FOOT : 0;
    final int detailMin = low ? 84 : 110;

    final boolean positionContent = in.showWinrateGraph || in.showCaptured;
    int positionCardH = 0;
    if (positionContent) {
      positionCardH = CARD_HEAD + summaryH + chartH + CARD_FOOT;
    }

    // ---- Would the tabbed rail fit the candidate target, the chart (>= 120) and the Details tab?
    int tightCards =
        (in.showCandidates ? 1 : 0)
            + (positionContent ? 1 : 0)
            + (in.showSubBoard ? 1 : 0)
            + (nDetails > 0 ? 1 : 0);
    int tightGaps = Math.max(0, tightCards - 1) * gap;
    int tightMinFixed =
        candChrome
            + positionCardH
            + (in.showSubBoard ? DETAIL_HEAD + subMin + CARD_FOOT : 0)
            + (nDetails > 0 ? CARD_HEAD + CARD_FOOT : 0)
            + tightGaps;
    int needTight = (in.showCandidates ? candFour : 0) + (nDetails > 0 ? detailMin : 0);
    boolean tightViable = (railH - tightMinFixed) >= needTight;

    Rects r = new Rects();
    r.width = W;
    r.height = H;
    r.wide = false;
    r.compact = compact;

    if (tightViable) {
      return layoutNarrowTight(
          r,
          in,
          W,
          H,
          pad,
          gap,
          railH,
          rightW,
          rowH,
          candFour,
          summaryH,
          chartH,
          positionCardH,
          positionContent,
          subTarget,
          subMin,
          candChrome,
          detailMin,
          nDetails,
          needTight);
    }
    return layoutNarrowLeftRail(
        r,
        in,
        W,
        H,
        pad,
        gap,
        railH,
        rightW,
        rowH,
        candFour,
        summaryH,
        chartH,
        positionCardH,
        positionContent,
        subTarget,
        candChrome,
        nDetails);
  }

  /** Tabbed right-rail shape: [ board ] [ Candidates | Position | Sub-board | Details tabs ]. */
  private static Rects layoutNarrowTight(
      Rects r,
      Input in,
      int W,
      int H,
      int pad,
      int gap,
      int railH,
      int rightW,
      int rowH,
      int candFour,
      int summaryH,
      int chartH,
      int positionCardH,
      boolean positionContent,
      int subTarget,
      int subMin,
      int candChrome,
      int detailMin,
      int nDetails,
      int needTight) {
    int subSide = in.showSubBoard ? subTarget : 0;
    if (subSide > 0) {
      int fixed =
          candChrome
              + positionCardH
              + DETAIL_HEAD
              + subSide
              + CARD_FOOT
              + (nDetails > 0 ? CARD_HEAD + CARD_FOOT : 0)
              + Math.max(
                  0,
                  ((in.showCandidates ? 1 : 0)
                          + (positionContent ? 1 : 0)
                          + 1
                          + (nDetails > 0 ? 1 : 0))
                      - 1)
                      * gap;
      int p = railH - fixed;
      if (p < needTight) {
        subSide -= Math.min(subSide - subMin, needTight - p);
      }
    }
    int subCardH = subSide > 0 ? DETAIL_HEAD + subSide + CARD_FOOT : 0;
    int cards =
        (in.showCandidates ? 1 : 0)
            + (positionContent ? 1 : 0)
            + (subSide > 0 ? 1 : 0)
            + (nDetails > 0 ? 1 : 0);
    int gaps = Math.max(0, cards - 1) * gap;
    int pool = railH - candChrome - positionCardH - subCardH - (nDetails > 0 ? CARD_HEAD + CARD_FOOT : 0) - gaps;
    if (pool < needTight) return null;

    int candContent = 0;
    int detailsContent = 0;
    if (nDetails > 0) {
      if (in.showCandidates) {
        int wish = Math.round(pool * 0.6f);
        candContent = Math.max(candFour, Math.min(wish, pool - detailMin));
        if (candContent > pool - detailMin) candContent = pool - detailMin;
        detailsContent = pool - candContent;
      } else {
        detailsContent = pool;
      }
    } else if (in.showCandidates) {
      candContent = pool;
    }

    int boardColW = W - 2 * pad - gap - rightW;
    if (boardColW < MIN_BOARD_COLUMN_WIDTH) return null;
    int boardSide = Math.max(Math.min(boardColW, railH), in.minBoardSide);
    r.boardStage.setBounds(pad, pad, boardColW, railH);
    r.board.setBounds(
        pad + (boardColW - boardSide) / 2, pad + (railH - boardSide) / 2, boardSide, boardSide);

    final int railX = W - pad - rightW;
    final int innerW = rightW - 2 * CARD_INNER_PAD;
    int y = pad;
    if (in.showCandidates) {
      r.candidatesCard.setBounds(railX, y, rightW, CARD_HEAD + candContent + CARD_FOOT);
      r.candidates.setBounds(railX + CARD_INNER_PAD, y + CARD_HEAD, innerW, candContent);
      y += r.candidatesCard.height + gap;
    }
    if (positionContent) {
      r.positionCard.setBounds(railX, y, rightW, positionCardH);
      if (in.showCaptured) {
        r.captured.setBounds(
            railX + rightW - 12 - CAPTURE_HEADER_W, y + 2, CAPTURE_HEADER_W, CAPTURE_HEADER_H);
      }
      int cy = y + CARD_HEAD;
      if (summaryH > 0) {
        r.positionSummary.setBounds(railX + CARD_INNER_PAD, cy, innerW, summaryH);
        cy += summaryH;
      }
      if (chartH > 0) {
        r.chart.setBounds(railX + CARD_INNER_PAD, cy, innerW, chartH);
      }
      y += positionCardH + gap;
    }
    if (subSide > 0) {
      r.subBoardCard.setBounds(railX, y, rightW, subCardH);
      r.subBoard.setBounds(railX + (rightW - subSide) / 2, y + DETAIL_HEAD, subSide, subSide);
      y += subCardH + gap;
    }
    if (nDetails > 0) {
      r.detailsCard.setBounds(railX, y, rightW, CARD_HEAD + detailsContent + CARD_FOOT);
      r.details.setBounds(railX + CARD_INNER_PAD, y + CARD_HEAD, innerW, detailsContent);
      r.detailsTabs.setBounds(railX, y, rightW, CARD_HEAD);
    }
    r.tabbedDetails = nDetails > 0;
    return r;
  }

  /** Left-rail shape: [ Sub-board + Variation + Comment ] [ board ] [ Candidates | Position ]. */
  private static Rects layoutNarrowLeftRail(
      Rects r,
      Input in,
      int W,
      int H,
      int pad,
      int gap,
      int railH,
      int rightW,
      int rowH,
      int candFour,
      int summaryH,
      int chartH,
      int positionCardH,
      boolean positionContent,
      int subTarget,
      int candChrome,
      int nDetails) {
    final boolean leftUsed = in.showSubBoard || nDetails > 0;
    final int leftW = leftUsed ? clamp(160, Math.round(W * 0.155f), 200) : 0;
    final boolean rightHasContent = in.showCandidates || positionContent;
    final int rw = rightHasContent ? rightW : 0;

    final int colX = pad + (leftUsed ? leftW + gap : 0);
    final int boardColW = W - colX - (rw > 0 ? gap + rw : 0) - pad;
    if (boardColW < MIN_BOARD_COLUMN_WIDTH) return null;
    final int boardSide = Math.max(Math.min(boardColW, railH), in.minBoardSide);
    r.boardStage.setBounds(colX, pad, boardColW, railH);
    r.board.setBounds(
        colX + (boardColW - boardSide) / 2, pad + (railH - boardSide) / 2, boardSide, boardSide);

    // ---- left rail: sub-board on top, then variation + comment as full-height stacked cards
    if (leftUsed) {
      int ly = pad;
      if (in.showSubBoard) {
        int side = Math.min(leftW - 20, subTarget);
        int cardH = DETAIL_HEAD + side + CARD_FOOT;
        r.subBoardCard.setBounds(pad, ly, leftW, cardH);
        r.subBoard.setBounds(pad + (leftW - side) / 2, ly + DETAIL_HEAD, side, side);
        ly += cardH + gap;
      }
      if (nDetails > 0) {
        int block = (pad + railH) - ly;
        int contentEach =
            nDetails == 2
                ? (block - 2 * (DETAIL_HEAD + CARD_FOOT) - gap) / 2
                : block - (DETAIL_HEAD + CARD_FOOT);
        if (contentEach < 40) return null;
        int cardH = DETAIL_HEAD + contentEach + CARD_FOOT;
        if (in.showVariationGraph) {
          r.variationCard.setBounds(pad, ly, leftW, cardH);
          r.variation.setBounds(
              pad + CARD_INNER_PAD, ly + DETAIL_HEAD, leftW - 2 * CARD_INNER_PAD, contentEach);
          ly += cardH + gap;
        }
        if (in.showComment) {
          r.commentCard.setBounds(pad, ly, leftW, cardH);
          r.comment.setBounds(
              pad + CARD_INNER_PAD, ly + DETAIL_HEAD, leftW - 2 * CARD_INNER_PAD, contentEach);
        }
      }
    }
    r.tabbedDetails = false;

    if (rw == 0) return r;

    // ---- right rail: Candidates + Position only; spare height goes to the chart (<= CHART_MAX_H) first,
    //      so the candidates keep at least the 4-card target without leaving an empty rail tail.
    final int railX = W - pad - rw;
    final int innerW = rw - 2 * CARD_INNER_PAD;
    final int cardsB = (in.showCandidates ? 1 : 0) + (positionContent ? 1 : 0);
    final int gapsB = Math.max(0, cardsB - 1) * gap;
    int pool = railH - candChrome - positionCardH - gapsB;
    int candContent = 0;
    if (in.showCandidates) {
      if (in.showWinrateGraph) {
        int candCap = rowH * CAND_CAP_ROWS + CAND_LIST_PAD;
        if (pool > candCap) {
          int extra = pool - candCap;
          int add = Math.min(extra, CHART_MAX_H - chartH);
          chartH += add;
          positionCardH += add;
          int rest = extra - add;
          candContent = candCap + rest;
        } else {
          candContent = pool;
        }
      } else {
        candContent = pool;
      }
      if (candContent < candFour) return null;
    }

    int y = pad;
    if (in.showCandidates) {
      r.candidatesCard.setBounds(railX, y, rw, CARD_HEAD + candContent + CARD_FOOT);
      r.candidates.setBounds(railX + CARD_INNER_PAD, y + CARD_HEAD, innerW, candContent);
      y += r.candidatesCard.height + gap;
    }
    if (positionContent) {
      r.positionCard.setBounds(railX, y, rw, positionCardH);
      if (in.showCaptured) {
        r.captured.setBounds(
            railX + rw - 12 - CAPTURE_HEADER_W, y + 2, CAPTURE_HEADER_W, CAPTURE_HEADER_H);
      }
      int cy = y + CARD_HEAD;
      if (summaryH > 0) {
        r.positionSummary.setBounds(railX + CARD_INNER_PAD, cy, innerW, summaryH);
        cy += summaryH;
      }
      if (chartH > 0) {
        r.chart.setBounds(railX + CARD_INNER_PAD, cy, innerW, chartH);
      }
    }
    return r;
  }
}
