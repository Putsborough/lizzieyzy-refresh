package featurecat.lizzie.ui.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable view of one candidate row (docs/team/data-ux-spec.md §4.1). Built by
 * {@link CandidateListBuilder}; the original {@code MoveData} objects are never mutated.
 */
public final class CandidateView {
  /** 0 for a synthetic (not-in-engine-list) played row; otherwise order + 1. */
  public final int rank;
  /** MoveData.order; -100 for a synthetic played row. */
  public final int order;
  /** Index in the engine bestMoves list used by the 1..9 keyboard shortcut, or -1. */
  public final int engineIndex;

  public final int x;
  public final int y;
  public final boolean pass;
  public final String coord;

  /** Side-to-move winrate as stored by the engine (0..100). */
  public final double winrate;
  /** Winrate after the original table's winrateAlwaysBlack handling. */
  public final double winrateShown;

  public final int visits;
  /** Share of engine visits, 0..1; -1 when unknown (synthetic played row). */
  public final double share;

  /** Lead shown in the row (after the original table formula); NaN when no score data. */
  public final double leadShown;
  public final boolean hasScore;

  /** Delta against the best engine candidate for played rows; NaN otherwise. */
  public final double winrateDelta;
  /** Raw score-mean delta against the best engine candidate for played rows; NaN otherwise. */
  public final double leadDelta;

  /** Principal variation coordinates (possibly empty; never null). */
  public final List<String> pv;

  public final double lcb;
  public final double policy;
  public final double stdev;

  public final boolean best;
  public final boolean played;
  public final boolean synthetic;
  /** Verdict band 0..5; only played rows can carry a loss band. */
  public final int verdict;

  private CandidateView(Builder b) {
    this.rank = b.rank;
    this.order = b.order;
    this.engineIndex = b.engineIndex;
    this.x = b.x;
    this.y = b.y;
    this.pass = b.pass;
    this.coord = b.coord == null ? "" : b.coord;
    this.winrate = b.winrate;
    this.winrateShown = b.winrateShown;
    this.visits = b.visits;
    this.share = b.share;
    this.leadShown = b.leadShown;
    this.hasScore = b.hasScore;
    this.winrateDelta = b.winrateDelta;
    this.leadDelta = b.leadDelta;
    this.pv = b.pv == null ? Collections.<String>emptyList() : Collections.unmodifiableList(new ArrayList<String>(b.pv));
    this.lcb = b.lcb;
    this.policy = b.policy;
    this.stdev = b.stdev;
    this.best = b.best;
    this.played = b.played;
    this.synthetic = b.synthetic;
    this.verdict = b.verdict;
  }

  public static Builder builder() {
    return new Builder();
  }

  /** True when a finite winrate delta against the best candidate is available. */
  public boolean hasWinrateDelta() {
    return DataFormatting.finite(winrateDelta);
  }

  public boolean hasLeadDelta() {
    return DataFormatting.finite(leadDelta);
  }

  /** A synthetic row has no rank in the engine list; the panel shows a played glyph instead. */
  public boolean hasRank() {
    return rank > 0;
  }

  public static final class Builder {
    private int rank;
    private int order;
    private int engineIndex = -1;
    private int x = -1;
    private int y = -1;
    private boolean pass;
    private String coord = "";
    private double winrate = Double.NaN;
    private double winrateShown = Double.NaN;
    private int visits;
    private double share = -1.0;
    private double leadShown = Double.NaN;
    private boolean hasScore;
    private double winrateDelta = Double.NaN;
    private double leadDelta = Double.NaN;
    private List<String> pv;
    private double lcb = Double.NaN;
    private double policy = Double.NaN;
    private double stdev = Double.NaN;
    private boolean best;
    private boolean played;
    private boolean synthetic;
    private int verdict;

    public Builder rank(int v) {
      this.rank = v;
      return this;
    }

    public Builder order(int v) {
      this.order = v;
      return this;
    }

    public Builder engineIndex(int v) {
      this.engineIndex = v;
      return this;
    }

    public Builder coords(int x, int y) {
      this.x = x;
      this.y = y;
      return this;
    }

    public Builder pass(boolean v) {
      this.pass = v;
      return this;
    }

    public Builder coord(String v) {
      this.coord = v;
      return this;
    }

    public Builder winrate(double v) {
      this.winrate = v;
      return this;
    }

    public Builder winrateShown(double v) {
      this.winrateShown = v;
      return this;
    }

    public Builder visits(int v) {
      this.visits = v;
      return this;
    }

    public Builder share(double v) {
      this.share = v;
      return this;
    }

    public Builder leadShown(double v) {
      this.leadShown = v;
      return this;
    }

    public Builder hasScore(boolean v) {
      this.hasScore = v;
      return this;
    }

    public Builder winrateDelta(double v) {
      this.winrateDelta = v;
      return this;
    }

    public Builder leadDelta(double v) {
      this.leadDelta = v;
      return this;
    }

    public Builder pv(List<String> v) {
      this.pv = v;
      return this;
    }

    public Builder lcb(double v) {
      this.lcb = v;
      return this;
    }

    public Builder policy(double v) {
      this.policy = v;
      return this;
    }

    public Builder stdev(double v) {
      this.stdev = v;
      return this;
    }

    public Builder best(boolean v) {
      this.best = v;
      return this;
    }

    public Builder played(boolean v) {
      this.played = v;
      return this;
    }

    public Builder synthetic(boolean v) {
      this.synthetic = v;
      return this;
    }

    public Builder verdict(int v) {
      this.verdict = v;
      return this;
    }

    public CandidateView build() {
      return new CandidateView(this);
    }
  }
}
