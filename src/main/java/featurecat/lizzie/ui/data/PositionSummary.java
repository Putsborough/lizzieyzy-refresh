package featurecat.lizzie.ui.data;

/**
 * Immutable snapshot for the hero position strip (docs/team/data-ux-spec.md §4.2, §6). The host
 * fills it from history/engine data using the original formulas:
 *
 * <ul>
 *   <li>{@code blackWR = blackToPlay ? currentWinrate : 100 - currentWinrate}; white = 100 - black;
 *   <li>when the current position has no winrate yet the original showed the previous move's value
 *       ({@code curWR = 100 - lastWR}, {@code curScore = -lastScore}); that is flagged as
 *       {@link #provisional} here so the UI can mark it instead of passing stale data off as current;
 *   <li>last-move deltas: {@code deltaWinratePp = 100 - lastWR - curWR},
 *       {@code deltaLead = (-lastScore) - curScore} (only when both sides are valid);
 *   <li>lead: original hero formula (LizzieFrame.java:5516-5527), i.e. best candidate's scoreMean
 *       adjusted for black-to-play and (optionally) komi.
 * </ul>
 */
public final class PositionSummary {
  public final boolean provisional;
  public final double blackWinrate;
  public final double whiteWinrate;
  /** Previous move's Black winrate, for the tick on the bar; NaN when unavailable. */
  public final double previousBlackWinrate;
  /** Display lead in points; NaN when unavailable. */
  public final double lead;
  /** Score uncertainty (±); NaN when not shown. */
  public final double stdev;
  public final boolean deltaAvailable;
  public final double deltaWinratePp;
  public final double deltaLead;
  public final int moveNumber;
  public final boolean blackToPlay;
  /** Colour-engine stage/komi or engine-game text (legacy extras); nullable. */
  public final String extra;
  /** Coordinate name of the last move, e.g. "Q16" / "Pass"; nullable. */
  public final String lastMoveLabel;
  /** Candidate number of the last move (0 = unknown). */
  public final int lastMoveCandidateNo;

  private PositionSummary(Builder b) {
    this.provisional = b.provisional;
    this.blackWinrate = b.blackWinrate;
    this.whiteWinrate = b.whiteWinrate;
    this.previousBlackWinrate = b.previousBlackWinrate;
    this.lead = b.lead;
    this.stdev = b.stdev;
    this.deltaAvailable = b.deltaAvailable;
    this.deltaWinratePp = b.deltaWinratePp;
    this.deltaLead = b.deltaLead;
    this.moveNumber = b.moveNumber;
    this.blackToPlay = b.blackToPlay;
    this.extra = b.extra;
    this.lastMoveLabel = b.lastMoveLabel;
    this.lastMoveCandidateNo = b.lastMoveCandidateNo;
  }

  public boolean available() {
    return DataFormatting.finite(blackWinrate) && DataFormatting.finite(whiteWinrate);
  }

  public static Builder builder() {
    return new Builder();
  }

  /** Neutral "no data yet" summary; the panel renders — values and a waiting caption. */
  public static PositionSummary waiting(int moveNumber, boolean blackToPlay) {
    return builder().moveNumber(moveNumber).blackToPlay(blackToPlay).build();
  }

  public static final class Builder {
    private boolean provisional;
    private double blackWinrate = Double.NaN;
    private double whiteWinrate = Double.NaN;
    private double previousBlackWinrate = Double.NaN;
    private double lead = Double.NaN;
    private double stdev = Double.NaN;
    private boolean deltaAvailable;
    private double deltaWinratePp = Double.NaN;
    private double deltaLead = Double.NaN;
    private int moveNumber;
    private boolean blackToPlay = true;
    private String extra;
    private String lastMoveLabel;
    private int lastMoveCandidateNo;

    public Builder provisional(boolean v) {
      this.provisional = v;
      return this;
    }

    public Builder blackWinrate(double v) {
      this.blackWinrate = v;
      return this;
    }

    public Builder whiteWinrate(double v) {
      this.whiteWinrate = v;
      return this;
    }

    public Builder previousBlackWinrate(double v) {
      this.previousBlackWinrate = v;
      return this;
    }

    public Builder lead(double v) {
      this.lead = v;
      return this;
    }

    public Builder stdev(double v) {
      this.stdev = v;
      return this;
    }

    public Builder deltaAvailable(boolean v) {
      this.deltaAvailable = v;
      return this;
    }

    public Builder deltaWinratePp(double v) {
      this.deltaWinratePp = v;
      return this;
    }

    public Builder deltaLead(double v) {
      this.deltaLead = v;
      return this;
    }

    public Builder moveNumber(int v) {
      this.moveNumber = v;
      return this;
    }

    public Builder blackToPlay(boolean v) {
      this.blackToPlay = v;
      return this;
    }

    public Builder extra(String v) {
      this.extra = v;
      return this;
    }

    public Builder lastMoveLabel(String v) {
      this.lastMoveLabel = v;
      return this;
    }

    public Builder lastMoveCandidateNo(int v) {
      this.lastMoveCandidateNo = v;
      return this;
    }

    public PositionSummary build() {
      return new PositionSummary(this);
    }
  }
}
