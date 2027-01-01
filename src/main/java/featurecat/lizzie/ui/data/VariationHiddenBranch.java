package featurecat.lizzie.ui.data;

/**
 * A variation branch that is not drawn because the timeline's visible-lane cap was reached. The
 * parent node shows a {@code +N} chip; clicking it invokes the hidden-branch callback so the host
 * can jump to (or otherwise expose) that branch. {@link #payload} is the host object for the branch
 * root (for the live builder this is the {@code BoardHistoryNode}), so no variation becomes
 * unreachable just because it is hidden behind the lane cap.
 */
public final class VariationHiddenBranch {
  public final int parentId;
  public final int moveNumber;
  public final String coord;
  public final Object payload;

  public VariationHiddenBranch(int parentId, int moveNumber, String coord, Object payload) {
    this.parentId = parentId;
    this.moveNumber = moveNumber;
    this.coord = coord == null ? "" : coord;
    this.payload = payload;
  }
}
