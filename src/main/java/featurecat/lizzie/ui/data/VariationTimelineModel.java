package featurecat.lizzie.ui.data;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Immutable snapshot for {@link VariationTimelinePanel}: visible nodes in (row, lane) order plus the
 * lane/row counts, hidden branches, header totals and state. Built by {@link VariationTimelineBuilder}
 * from a pure input tree or from live board history.
 */
public final class VariationTimelineModel {
  /** Visible nodes, sorted by row then lane then id. */
  public final List<VariationNodeView> nodes;

  /** All hidden branch roots (in visible-node order), aggregated for hosts/tests. */
  public final List<VariationHiddenBranch> hiddenBranches;

  /** Number of visible lanes (>= 1 when there is a root). */
  public final int laneCount;
  /** Number of rows incl. the root (>= 1 when there is a root). */
  public final int rowCount;
  /** Highest move number in the full tree (visible + hidden), for the "N moves" header count. */
  public final int totalMoves;
  /** Total variation branches in the full tree (every non-first child). */
  public final int branchCount;
  public final int currentId;
  public final DataState state;
  public final String errorDetail;
  /** Comment ring colour; null → palette default. */
  public final Color commentColor;

  private final Map<Integer, VariationNodeView> byId;

  private VariationTimelineModel(Builder b) {
    List<VariationNodeView> list =
        b.nodes == null ? new ArrayList<VariationNodeView>() : new ArrayList<VariationNodeView>(b.nodes);
    Collections.sort(
        list,
        new Comparator<VariationNodeView>() {
          @Override
          public int compare(VariationNodeView a, VariationNodeView c) {
            if (a.row != c.row) return a.row < c.row ? -1 : 1;
            if (a.lane != c.lane) return a.lane < c.lane ? -1 : 1;
            return a.id < c.id ? -1 : (a.id == c.id ? 0 : 1);
          }
        });
    this.nodes = Collections.unmodifiableList(list);
    List<VariationHiddenBranch> hidden =
        b.hiddenBranches == null
            ? new ArrayList<VariationHiddenBranch>()
            : new ArrayList<VariationHiddenBranch>(b.hiddenBranches);
    this.hiddenBranches = Collections.unmodifiableList(hidden);
    int maxLane = 0;
    int maxRow = 0;
    for (VariationNodeView n : this.nodes) {
      if (n.lane > maxLane) maxLane = n.lane;
      if (n.row > maxRow) maxRow = n.row;
    }
    this.laneCount = Math.max(b.laneCount, this.nodes.isEmpty() ? 0 : maxLane + 1);
    this.rowCount = Math.max(b.rowCount, this.nodes.isEmpty() ? 0 : maxRow + 1);
    this.totalMoves = Math.max(0, b.totalMoves);
    this.branchCount = Math.max(0, b.branchCount);
    this.currentId = b.currentId;
    this.state = b.state == null ? DataState.NO_DATA : b.state;
    this.errorDetail = b.errorDetail;
    this.commentColor = b.commentColor;
    Map<Integer, VariationNodeView> map = new HashMap<Integer, VariationNodeView>();
    for (VariationNodeView n : this.nodes) map.put(Integer.valueOf(n.id), n);
    this.byId = Collections.unmodifiableMap(map);
  }

  public static VariationTimelineModel empty(DataState state) {
    return builder().state(state).build();
  }

  public static VariationTimelineModel empty(DataState state, String errorDetail) {
    return builder().state(state).errorDetail(errorDetail).build();
  }

  public static Builder builder() {
    return new Builder();
  }

  /** Visible node by id, or null. */
  public VariationNodeView node(int id) {
    return byId.get(Integer.valueOf(id));
  }

  /** The current node, or null when absent. */
  public VariationNodeView currentNode() {
    return byId.get(Integer.valueOf(currentId));
  }

  /** Visible nodes on a given row (sorted by lane). */
  public List<VariationNodeView> nodesAtRow(int row) {
    List<VariationNodeView> out = new ArrayList<VariationNodeView>();
    for (VariationNodeView n : nodes) {
      if (n.row == row) out.add(n);
      else if (n.row > row) break;
    }
    return out;
  }

  /** True when the tree contains at least one move (more than just the root). */
  public boolean hasMoves() {
    return rowCount > 1 && nodes.size() > 1;
  }

  public boolean isReady() {
    return state == DataState.READY && !nodes.isEmpty();
  }

  public static final class Builder {
    private List<VariationNodeView> nodes;
    private List<VariationHiddenBranch> hiddenBranches;
    private int laneCount;
    private int rowCount;
    private int totalMoves;
    private int branchCount;
    private int currentId = -1;
    private DataState state = DataState.NO_DATA;
    private String errorDetail;
    private Color commentColor;

    public Builder nodes(List<VariationNodeView> v) {
      this.nodes = v;
      return this;
    }

    public Builder hiddenBranches(List<VariationHiddenBranch> v) {
      this.hiddenBranches = v;
      return this;
    }

    public Builder laneCount(int v) {
      this.laneCount = v;
      return this;
    }

    public Builder rowCount(int v) {
      this.rowCount = v;
      return this;
    }

    public Builder totalMoves(int v) {
      this.totalMoves = v;
      return this;
    }

    public Builder branchCount(int v) {
      this.branchCount = v;
      return this;
    }

    public Builder currentId(int v) {
      this.currentId = v;
      return this;
    }

    public Builder state(DataState v) {
      this.state = v == null ? DataState.NO_DATA : v;
      return this;
    }

    public Builder errorDetail(String v) {
      this.errorDetail = v;
      return this;
    }

    public Builder commentColor(Color v) {
      this.commentColor = v;
      return this;
    }

    public VariationTimelineModel build() {
      return new VariationTimelineModel(this);
    }
  }
}
