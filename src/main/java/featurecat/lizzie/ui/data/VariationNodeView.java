package featurecat.lizzie.ui.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable view of one visible node on the Jade Ink variation timeline (docs/team/data-ux-spec.md
 * §8). Coordinates are logical: {@code row} is the move depth (root = 0) and {@code lane} is the
 * column (main trunk = 0). The panel computes pixels from these; the model stays pure and testable.
 */
public final class VariationNodeView {
  public final int id;
  /** Parent node id, or -1 for the root. */
  public final int parentId;
  /** Game move number (0 for the root; total moves along the branch for variations). */
  public final int moveNumber;
  /** Vertical depth from the root (root = 0). */
  public final int row;
  /** Horizontal lane (0 = main trunk, 1.. = variation lanes). */
  public final int lane;
  /** Coordinate label of the move, e.g. "Q16" / "Pass"; empty for the root. */
  public final String coord;

  public final boolean root;
  /** On the structurally main trunk (every step is the first child). */
  public final boolean mainTrunk;
  /** This is the history's current node. */
  public final boolean current;
  /** On the unique path root → current (the current route is drawn in accent). */
  public final boolean onCurrentPath;
  public final boolean hasComment;
  /** True when the move was made by Black. */
  public final boolean moverBlack;
  /** True when a finite Black-perspective winrate is available. */
  public final boolean analyzed;
  /** Verdict band 0..5 (1 = mild loss, 5 = most severe); 0 = none. */
  public final int verdict;

  /** Black-perspective winrate 0..100; NaN when unknown. */
  public final double blackWinrate;
  /** Black-perspective lead in points; NaN when unknown. */
  public final double blackLead;

  /** Total children in the underlying tree. */
  public final int childCount;
  /** Children that are actually drawn (including the lane-continuing first child). */
  public final int visibleChildCount;
  /** True when more than one child is visible (a fork marker is drawn). */
  public final boolean fork;
  /** Branches of this node hidden behind the lane cap (+N chip); never null. */
  public final List<VariationHiddenBranch> hiddenBranches;

  /** Host object for this node (BoardHistoryNode with the live builder); may be null. */
  public final Object payload;

  VariationNodeView(
      int id,
      int parentId,
      int moveNumber,
      int row,
      int lane,
      String coord,
      boolean root,
      boolean mainTrunk,
      boolean current,
      boolean onCurrentPath,
      boolean hasComment,
      boolean moverBlack,
      int verdict,
      double blackWinrate,
      double blackLead,
      int childCount,
      int visibleChildCount,
      List<VariationHiddenBranch> hiddenBranches,
      Object payload) {
    this.id = id;
    this.parentId = parentId;
    this.moveNumber = moveNumber;
    this.row = row;
    this.lane = lane;
    this.coord = coord == null ? "" : coord;
    this.root = root;
    this.mainTrunk = mainTrunk;
    this.current = current;
    this.onCurrentPath = onCurrentPath;
    this.hasComment = hasComment;
    this.moverBlack = moverBlack;
    this.analyzed = DataFormatting.finite(blackWinrate);
    this.verdict = Math.max(0, Math.min(5, verdict));
    this.blackWinrate = blackWinrate;
    this.blackLead = blackLead;
    this.childCount = childCount;
    this.visibleChildCount = visibleChildCount;
    this.fork = visibleChildCount > 1;
    this.hiddenBranches =
        hiddenBranches == null
            ? Collections.<VariationHiddenBranch>emptyList()
            : Collections.unmodifiableList(new ArrayList<VariationHiddenBranch>(hiddenBranches));
    this.payload = payload;
  }

  /** 1-based move label, or "0" for the root. */
  public String moveLabel() {
    return String.valueOf(Math.max(0, moveNumber));
  }
}
