package featurecat.lizzie.ui.data;

/**
 * One x-position of the Jade Ink winrate chart, keyed by move number (1..lastMoveNumber). Values are
 * always from <b>Black's</b> point of view, regardless of whose turn it is at that node:
 *
 * <ul>
 *   <li>{@code blackWinrate = data.blackToPlay ? data.winrate : 100 - data.winrate};</li>
 *   <li>{@code blackLead = data.blackToPlay ? data.scoreMean : -data.scoreMean} (no komi adjustment,
 *       matching the legacy chart's raw scoreMean handling but normalised to one perspective);</li>
 *   <li>for an unanalyzed node ({@code playouts == 0}) the previous valid value is carried so the line
 *       can continue as a dotted "missed" segment; {@link #analyzed} stays false and the readout says
 *       "not analyzed" instead of presenting a carried value as fresh data.</li>
 * </ul>
 */
public final class WinrateChartPoint {
  public final int moveNumber;
  /** Black winrate 0..100; NaN when no value is known yet. */
  public final double blackWinrate;
  /** Black-perspective lead in points; NaN when unknown. */
  public final double blackLead;
  public final boolean analyzed;

  public WinrateChartPoint(int moveNumber, double blackWinrate, double blackLead, boolean analyzed) {
    this.moveNumber = moveNumber;
    this.blackWinrate = blackWinrate;
    this.blackLead = blackLead;
    this.analyzed = analyzed;
  }

  public static WinrateChartPoint analyzed(int moveNumber, double blackWinrate, double blackLead) {
    return new WinrateChartPoint(moveNumber, blackWinrate, blackLead, true);
  }

  public static WinrateChartPoint missed(int moveNumber, double carriedWinrate) {
    return new WinrateChartPoint(moveNumber, carriedWinrate, Double.NaN, false);
  }
}
