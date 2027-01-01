package featurecat.lizzie.ui.data;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable snapshot for {@link WinrateChartPanel}: the Black-perspective winrate / lead series of
 * the active history branch plus chart flags and state. Built once per refresh by
 * {@code StudioDataAdapter.buildChartModel()}; the panel never touches board history directly.
 */
public final class WinrateChartModel {
  /** Points for move numbers 1..lastMoveNumber in order (size == lastMoveNumber). */
  public final List<WinrateChartPoint> points;
  public final int lastMoveNumber;
  /** x mapping denominator: x(move) = plotX + (move - 1) / maxIndex * plotWidth. */
  public final int maxIndex;
  public final int currentMove;
  public final boolean hasWinrate;
  public final boolean hasLead;
  public final boolean showWinrateLine;
  public final boolean showLeadLine;
  public final boolean hoverEnabled;
  public final DataState state;
  public final String errorDetail;
  public final double maxLead;
  /** Theme colour overrides; null means "use DataPalette series colours". */
  public final Color winrateColor;
  public final Color leadColor;

  private WinrateChartModel(Builder b) {
    this.points =
        b.points == null
            ? Collections.<WinrateChartPoint>emptyList()
            : Collections.unmodifiableList(new ArrayList<WinrateChartPoint>(b.points));
    int last = Math.max(0, b.lastMoveNumber);
    if (last == 0 && !this.points.isEmpty()) last = this.points.size();
    this.lastMoveNumber = last;
    this.maxIndex = b.maxIndex > 0 ? b.maxIndex : Math.max(1, last - 1);
    this.currentMove = Math.max(0, Math.min(b.currentMove, last));
    boolean wr = false;
    boolean ld = false;
    double maxL = 0;
    for (WinrateChartPoint p : this.points) {
      if (p.analyzed && DataFormatting.finite(p.blackWinrate)) wr = true;
      if (p.analyzed && DataFormatting.finite(p.blackLead)) {
        ld = true;
        double a = Math.abs(p.blackLead);
        if (a > maxL) maxL = a;
      }
    }
    this.hasWinrate = b.winrateFlagSet ? b.hasWinrate : wr;
    this.hasLead = b.leadFlagSet ? b.hasLead : ld;
    this.showWinrateLine = b.showWinrateLine;
    this.showLeadLine = b.showLeadLine;
    this.hoverEnabled = b.hoverEnabled;
    this.state = b.state == null ? DataState.NO_DATA : b.state;
    this.errorDetail = b.errorDetail;
    if (b.maxLeadSet) {
      this.maxLead = b.maxLead > 0 ? b.maxLead : 1.0;
    } else {
      this.maxLead = Math.max(1.0, maxL > 0 ? maxL : 15.0);
    }
    this.winrateColor = b.winrateColor;
    this.leadColor = b.leadColor;
  }

  public static WinrateChartModel empty(DataState state) {
    return builder().state(state).build();
  }

  public static WinrateChartModel empty(DataState state, String errorDetail) {
    return builder().state(state).errorDetail(errorDetail).build();
  }

  public boolean hasData() {
    return state == DataState.READY && hasWinrate;
  }

  /** Point for move 1..lastMoveNumber, or null. */
  public WinrateChartPoint pointAt(int moveNumber) {
    if (moveNumber < 1 || moveNumber > points.size()) return null;
    return points.get(moveNumber - 1);
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private List<WinrateChartPoint> points;
    private int lastMoveNumber;
    private int maxIndex;
    private int currentMove;
    private boolean winrateFlagSet;
    private boolean hasWinrate;
    private boolean leadFlagSet;
    private boolean hasLead;
    private boolean showWinrateLine = true;
    private boolean showLeadLine = true;
    private boolean hoverEnabled = true;
    private DataState state = DataState.NO_DATA;
    private String errorDetail;
    private boolean maxLeadSet;
    private double maxLead = 15.0;
    private Color winrateColor;
    private Color leadColor;

    public Builder points(List<WinrateChartPoint> v) {
      this.points = v;
      return this;
    }

    public Builder lastMoveNumber(int v) {
      this.lastMoveNumber = v;
      return this;
    }

    public Builder maxIndex(int v) {
      this.maxIndex = v;
      return this;
    }

    public Builder currentMove(int v) {
      this.currentMove = v;
      return this;
    }

    public Builder hasWinrate(boolean v) {
      this.winrateFlagSet = true;
      this.hasWinrate = v;
      return this;
    }

    public Builder hasLead(boolean v) {
      this.leadFlagSet = true;
      this.hasLead = v;
      return this;
    }

    public Builder showWinrateLine(boolean v) {
      this.showWinrateLine = v;
      return this;
    }

    public Builder showLeadLine(boolean v) {
      this.showLeadLine = v;
      return this;
    }

    public Builder hoverEnabled(boolean v) {
      this.hoverEnabled = v;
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

    public Builder maxLead(double v) {
      this.maxLeadSet = true;
      this.maxLead = v;
      return this;
    }

    public Builder winrateColor(Color v) {
      this.winrateColor = v;
      return this;
    }

    public Builder leadColor(Color v) {
      this.leadColor = v;
      return this;
    }

    public WinrateChartModel build() {
      return new WinrateChartModel(this);
    }
  }
}
