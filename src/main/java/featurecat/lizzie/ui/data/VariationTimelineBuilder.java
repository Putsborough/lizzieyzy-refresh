package featurecat.lizzie.ui.data;

import featurecat.lizzie.Lizzie;
import featurecat.lizzie.rules.Board;
import featurecat.lizzie.rules.BoardData;
import featurecat.lizzie.rules.BoardHistoryNode;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds a {@link VariationTimelineModel} from a pure input tree or from live Lizzie history.
 *
 * <p>Layout (docs/team/data-ux-spec.md §8):
 *
 * <ul>
 *   <li>every node sits on {@code row = depth from root}; the main trunk (repeated first children) is
 *       lane 0 — so the timeline reads top-to-bottom as move numbers, and variations branch right;
 *   <li>each variation starts a lane. The branches on the <b>root → current path</b> are always
 *       allocated first (so the current route can never be hidden); remaining branches fill the
 *       visible lanes up to {@code maxVisibleLanes} by row order. Extra branches are omitted and
 *       recorded as {@link VariationHiddenBranch}s on their parent for the {@code +N} chip;
 *   <li>the node's verdict/comments/winrate come from the input tree; the live history adapter
 *       approximates the old {@code getBlunderNodeColor} verdict by comparing the move's winrate and
 *       score lead before/after and mapping the loss through the Config thresholds;
 *   <li>from live history the payload of each view is the {@code BoardHistoryNode}, so a host click
 *       handler can call {@code Lizzie.board.moveToAnyPosition(node)} directly. Dummy end nodes are
 *       skipped, and the active branch/tree shape matches what {@code VariationTree} draws.
 * </ul>
 */
public final class VariationTimelineBuilder {
  public static final int DEFAULT_MAX_VISIBLE_LANES = 3;

  private VariationTimelineBuilder() {}

  /** Input tree node for the pure builder (tests, previews, host-built models). */
  public static final class Node {
    public int id;
    public int moveNumber;
    public String coord = "";
    public boolean hasComment;
    public int verdict;
    public boolean moverBlack;
    public double blackWinrate = Double.NaN;
    public double blackLead = Double.NaN;
    public Object payload;
    public final List<Node> children = new ArrayList<Node>();

    public Node() {}

    public Node(int id, int moveNumber, String coord) {
      this.id = id;
      this.moveNumber = moveNumber;
      this.coord = coord == null ? "" : coord;
    }

    public Node add(Node child) {
      if (child != null) children.add(child);
      return this;
    }

    public Node comment(boolean v) {
      this.hasComment = v;
      return this;
    }

    public Node verdict(int v) {
      this.verdict = v;
      return this;
    }

    public Node moverBlack(boolean v) {
      this.moverBlack = v;
      return this;
    }

    public Node blackWinrate(double v) {
      this.blackWinrate = v;
      return this;
    }

    public Node blackLead(double v) {
      this.blackLead = v;
      return this;
    }

    public Node payload(Object v) {
      this.payload = v;
      return this;
    }
  }

  public static VariationTimelineModel build(Node root, int currentId, int maxVisibleLanes) {
    return build(root, currentId, maxVisibleLanes, null);
  }

  /**
   * Pure layout. {@code currentId} selects the current node (unknown → root). {@code maxVisibleLanes}
   * includes the main trunk; path branches are always shown even if that exceeds the requested cap.
   */
  public static VariationTimelineModel build(
      Node root, int currentId, int maxVisibleLanes, Color commentColor) {
    if (root == null) {
      return VariationTimelineModel.builder()
          .state(DataState.NO_DATA)
          .commentColor(commentColor)
          .build();
    }

    // 1) Index the full input tree (all nodes, visible or hidden).
    final List<Node> all = new ArrayList<Node>();
    final Map<Integer, Node> nodeById = new HashMap<Integer, Node>();
    final Map<Integer, Integer> parentOf = new HashMap<Integer, Integer>();
    final Map<Integer, Integer> rowOf = new HashMap<Integer, Integer>();
    final Map<Integer, Integer> indexInParent = new HashMap<Integer, Integer>();
    index(root, -1, 0, -1, all, nodeById, parentOf, rowOf, indexInParent, 0);

    if (!nodeById.containsKey(Integer.valueOf(currentId))) currentId = root.id;

    // 2) Root → current path (ids).
    final Set<Integer> path = new HashSet<Integer>();
    int walk = currentId;
    int guard = 0;
    while (walk != -1 && nodeById.containsKey(Integer.valueOf(walk)) && guard++ < 5000) {
      path.add(Integer.valueOf(walk));
      Integer p = parentOf.get(Integer.valueOf(walk));
      walk = p == null ? -1 : p.intValue();
    }

    // 3) Branch roots = every non-first child anywhere in the tree.
    final Set<Integer> firstChildIds = new HashSet<Integer>();
    for (Node n : all) {
      if (!n.children.isEmpty()) firstChildIds.add(Integer.valueOf(n.children.get(0).id));
    }
    final List<Node> branchRoots = new ArrayList<Node>();
    for (Node n : all) {
      Integer pid = parentOf.get(Integer.valueOf(n.id));
      // The root stores parentId -1; it is never a branch root.
      if (pid != null && pid.intValue() >= 0 && !firstChildIds.contains(Integer.valueOf(n.id))) {
        branchRoots.add(n);
      }
    }
    final List<Node> pathBranches = new ArrayList<Node>();
    final List<Node> otherBranches = new ArrayList<Node>();
    for (Node b : branchRoots) {
      if (path.contains(Integer.valueOf(b.id))) pathBranches.add(b);
      else otherBranches.add(b);
    }
    final Comparator<Node> byRow = new Comparator<Node>() {
      @Override
      public int compare(Node a, Node b) {
        int ra = rowOf.get(Integer.valueOf(a.id)).intValue();
        int rb = rowOf.get(Integer.valueOf(b.id)).intValue();
        if (ra != rb) return ra < rb ? -1 : 1;
        Integer pa = parentOf.get(Integer.valueOf(a.id));
        Integer pb = parentOf.get(Integer.valueOf(b.id));
        if (pa != null && pb != null && pa.intValue() != pb.intValue()) {
          int pra = rowOf.get(pa).intValue();
          int prb = rowOf.get(pb).intValue();
          if (pra != prb) return pra < prb ? -1 : 1;
          return pa.intValue() < pb.intValue() ? -1 : 1;
        }
        Integer ia = indexInParent.get(Integer.valueOf(a.id));
        Integer ib = indexInParent.get(Integer.valueOf(b.id));
        if (ia != null && ib != null && ia.intValue() != ib.intValue()) return ia < ib ? -1 : 1;
        return a.id < b.id ? -1 : (a.id == b.id ? 0 : 1);
      }
    };
    Collections.sort(pathBranches, byRow);
    Collections.sort(otherBranches, byRow);

    // 4) Lane allocation: path branches first (always visible), then other branches up to the cap.
    final int requested = Math.max(1, maxVisibleLanes);
    final int cap = Math.max(requested, 1 + pathBranches.size());
    final Map<Integer, Integer> branchLane = new HashMap<Integer, Integer>();
    int nextLane = 1;
    for (Node b : pathBranches) branchLane.put(Integer.valueOf(b.id), Integer.valueOf(nextLane++));
    for (Node b : otherBranches) {
      if (nextLane >= cap) break;
      branchLane.put(Integer.valueOf(b.id), Integer.valueOf(nextLane++));
    }

    // 5) Visible nodes: first child continues its parent's lane; non-first children only if allocated.
    final Map<Integer, Integer> laneOf = new HashMap<Integer, Integer>();
    assignVisible(root, 0, branchLane, laneOf);

    // Main trunk = repeated first children from the root.
    final Set<Integer> mainIds = new HashSet<Integer>();
    Node mn = root;
    int mainGuard = 0;
    while (mn != null && mainGuard++ < 5000) {
      mainIds.add(Integer.valueOf(mn.id));
      mn = mn.children.isEmpty() ? null : mn.children.get(0);
    }

    // Full-tree totals (used by the header count, even when lanes are hidden).
    int maxMove = 0;
    int maxRow = 0;
    int totalBranches = branchRoots.size();
    for (Node n : all) {
      if (n.moveNumber > maxMove) maxMove = n.moveNumber;
      int r = rowOf.get(Integer.valueOf(n.id)).intValue();
      if (r > maxRow) maxRow = r;
    }

    // 6) Build views for visible nodes.
    final List<VariationNodeView> views = new ArrayList<VariationNodeView>();
    final List<VariationHiddenBranch> hiddenAll = new ArrayList<VariationHiddenBranch>();
    for (Node n : all) {
      Integer lane = laneOf.get(Integer.valueOf(n.id));
      if (lane == null) continue; // hidden subtree
      Integer pid = parentOf.get(Integer.valueOf(n.id));
      int parentId = pid == null ? -1 : pid.intValue();
      int row = rowOf.get(Integer.valueOf(n.id)).intValue();

      List<VariationHiddenBranch> hidden = new ArrayList<VariationHiddenBranch>();
      int visibleChildren = 0;
      for (int i = 0; i < n.children.size(); i++) {
        Node c = n.children.get(i);
        boolean vis = i == 0 || branchLane.containsKey(Integer.valueOf(c.id));
        if (vis) visibleChildren++;
        else hidden.add(new VariationHiddenBranch(n.id, c.moveNumber, c.coord, c.payload));
      }
      hiddenAll.addAll(hidden);

      views.add(
          new VariationNodeView(
              n.id,
              parentId,
              n.moveNumber,
              row,
              lane.intValue(),
              n.coord,
              parentId < 0,
              mainIds.contains(Integer.valueOf(n.id)),
              n.id == currentId,
              path.contains(Integer.valueOf(n.id)),
              n.hasComment,
              n.moverBlack,
              n.verdict,
              n.blackWinrate,
              n.blackLead,
              n.children.size(),
              visibleChildren,
              hidden,
              n.payload));
    }

    return VariationTimelineModel.builder()
        .nodes(views)
        .hiddenBranches(hiddenAll)
        .laneCount(0) // computed from nodes in the model
        .rowCount(0)
        .totalMoves(Math.max(maxMove, maxRow))
        .branchCount(totalBranches)
        .currentId(currentId)
        .state(DataState.READY)
        .commentColor(commentColor)
        .build();
  }

  private static void index(
      Node n,
      int parentId,
      int row,
      int indexInParentValue,
      List<Node> all,
      Map<Integer, Node> nodeById,
      Map<Integer, Integer> parentOf,
      Map<Integer, Integer> rowOf,
      Map<Integer, Integer> indexInParent,
      int depth) {
    if (n == null || depth > 2000) return;
    Integer key = Integer.valueOf(n.id);
    if (nodeById.containsKey(key)) return; // duplicated id: ignore the cycle/duplicate
    nodeById.put(key, n);
    all.add(n);
    parentOf.put(key, Integer.valueOf(parentId));
    rowOf.put(key, Integer.valueOf(row));
    indexInParent.put(key, Integer.valueOf(indexInParentValue));
    for (int i = 0; i < n.children.size(); i++) {
      index(
          n.children.get(i),
          n.id,
          row + 1,
          i,
          all,
          nodeById,
          parentOf,
          rowOf,
          indexInParent,
          depth + 1);
    }
  }

  private static void assignVisible(
      Node n, int lane, Map<Integer, Integer> branchLane, Map<Integer, Integer> laneOf) {
    if (n == null || laneOf.containsKey(Integer.valueOf(n.id))) return;
    laneOf.put(Integer.valueOf(n.id), Integer.valueOf(lane));
    for (int i = 0; i < n.children.size(); i++) {
      Node c = n.children.get(i);
      if (i == 0) {
        assignVisible(c, lane, branchLane, laneOf);
      } else {
        Integer cl = branchLane.get(Integer.valueOf(c.id));
        if (cl != null) assignVisible(c, cl.intValue(), branchLane, laneOf);
      }
    }
  }

  // ---------------------------------------------------------------- live history adapter

  /**
   * Builds a model from the application's live history. Root = history start; current = current
   * history node. Payload of every node view (and hidden branch) is the {@link BoardHistoryNode}.
   * Ready for the host wiring round; call on the EDT.
   */
  public static VariationTimelineModel fromLizzie(int maxVisibleLanes) {
    try {
      BoardHistoryNode start = Lizzie.board.getHistory().getStart();
      BoardHistoryNode current = Lizzie.board.getHistory().getCurrentHistoryNode();
      double[] wt = Verdicts.DEFAULT_WIN_LOSS;
      double[] st = Verdicts.DEFAULT_SCORE_LOSS;
      Color commentColor = null;
      try {
        wt =
            new double[] {
              Lizzie.config.winLossThreshold1,
              Lizzie.config.winLossThreshold2,
              Lizzie.config.winLossThreshold3,
              Lizzie.config.winLossThreshold4,
              Lizzie.config.winLossThreshold5
            };
        st =
            new double[] {
              Lizzie.config.scoreLossThreshold1,
              Lizzie.config.scoreLossThreshold2,
              Lizzie.config.scoreLossThreshold3,
              Lizzie.config.scoreLossThreshold4,
              Lizzie.config.scoreLossThreshold5
            };
        commentColor = Lizzie.config.commentNodeColor;
      } catch (Throwable ignored) {
      }
      return fromHistory(start, current, maxVisibleLanes, commentColor, wt, st);
    } catch (Throwable t) {
      return VariationTimelineModel.empty(
          DataState.ERROR, t == null ? null : String.valueOf(t.getMessage()));
    }
  }

  /** Public live-tree variant for hosts/tests that already hold history nodes. */
  public static VariationTimelineModel fromHistory(
      BoardHistoryNode start,
      BoardHistoryNode current,
      int maxVisibleLanes,
      Color commentColor) {
    double[] wt = Verdicts.DEFAULT_WIN_LOSS;
    double[] st = Verdicts.DEFAULT_SCORE_LOSS;
    try {
      wt =
          new double[] {
            Lizzie.config.winLossThreshold1,
            Lizzie.config.winLossThreshold2,
            Lizzie.config.winLossThreshold3,
            Lizzie.config.winLossThreshold4,
            Lizzie.config.winLossThreshold5
          };
      st =
          new double[] {
            Lizzie.config.scoreLossThreshold1,
            Lizzie.config.scoreLossThreshold2,
            Lizzie.config.scoreLossThreshold3,
            Lizzie.config.scoreLossThreshold4,
            Lizzie.config.scoreLossThreshold5
          };
      if (commentColor == null) commentColor = Lizzie.config.commentNodeColor;
    } catch (Throwable ignored) {
    }
    return fromHistory(start, current, maxVisibleLanes, commentColor, wt, st);
  }

  private static VariationTimelineModel fromHistory(
      BoardHistoryNode start,
      BoardHistoryNode current,
      int maxVisibleLanes,
      Color commentColor,
      double[] wt,
      double[] st) {
    if (start == null) return VariationTimelineModel.empty(DataState.NO_DATA);
    int[] idGen = {1};
    int[] count = {0};
    IdentityHashMap<BoardHistoryNode, Integer> ids =
        new IdentityHashMap<BoardHistoryNode, Integer>();
    Node root = buildLive(start, null, 0, idGen, count, ids, wt, st);
    if (root == null) return VariationTimelineModel.empty(DataState.ERROR, "history tree too large");
    Integer cur = current == null ? null : ids.get(current);
    int currentId = cur == null ? root.id : cur.intValue();
    return build(root, currentId, maxVisibleLanes, commentColor);
  }

  private static Node buildLive(
      BoardHistoryNode h,
      BoardData parentData,
      int depth,
      int[] idGen,
      int[] count,
      IdentityHashMap<BoardHistoryNode, Integer> ids,
      double[] wt,
      double[] st) {
    if (h == null || depth > 1200 || count[0] >= 6000) return null;
    count[0]++;
    BoardData d = h.getData();
    int id = idGen[0]++;
    ids.put(h, Integer.valueOf(id));

    String coord = "";
    boolean moverBlack = false;
    if (d != null) {
      int mn = d.moveNumber;
      if (mn > 0) {
        moverBlack = !d.blackToPlay;
        try {
          if (d.lastMove != null && d.lastMove.isPresent()) {
            int[] lm = d.lastMove.get();
            coord = Board.convertCoordinatesToName(lm[0], lm[1]);
          } else {
            coord = "Pass";
          }
        } catch (Throwable ignored) {
          coord = "";
        }
      }
    }
    Node n = new Node(id, d == null ? depth : Math.max(depth, d.moveNumber), coord);
    n.payload = h;
    n.moverBlack = moverBlack;
    if (d != null) {
      n.hasComment = d.comment != null && !d.comment.trim().isEmpty();
      boolean analyzed = d.getPlayouts() > 0 && DataFormatting.finite(d.winrate);
      if (analyzed) {
        n.blackWinrate = d.blackToPlay ? d.winrate : 100.0 - d.winrate;
        if (DataFormatting.finite(d.scoreMean)) {
          n.blackLead = d.blackToPlay ? d.scoreMean : -d.scoreMean;
        }
      }
      if (parentData != null
          && analyzed
          && parentData.getPlayouts() > 0
          && DataFormatting.finite(parentData.winrate)) {
        // Mover-perspective loss: before winrate − after winrate (after = 100 − side-to-move at child).
        double lossWr = parentData.winrate + d.winrate - 100.0;
        double lossLead =
            DataFormatting.finite(parentData.scoreMean) && DataFormatting.finite(d.scoreMean)
                ? parentData.scoreMean + d.scoreMean
                : Double.NaN;
        n.verdict = Verdicts.band(lossWr, lossLead, wt, st);
      }
    }

    int childCount = 0;
    try {
      childCount = h.numberOfChildren();
    } catch (Throwable ignored) {
    }
    for (int i = 0; i < childCount; i++) {
      try {
        BoardHistoryNode child = h.getVariation(i).orElse(null);
        if (child == null || child.isEndDummay()) continue;
        Node cn = buildLive(child, d, depth + 1, idGen, count, ids, wt, st);
        if (cn != null) n.add(cn);
      } catch (Throwable ignored) {
      }
    }
    return n;
  }
}
