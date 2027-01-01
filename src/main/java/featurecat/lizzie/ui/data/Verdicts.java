package featurecat.lizzie.ui.data;

import java.awt.Color;

/**
 * Maps loss thresholds to verdict bands 1..5 (1 = mild loss, 5 = most severe) and to palette
 * colours. Thresholds default to the original Config values and are always supplied by the host so
 * user-configured thresholds keep working. The original code flags a played move when
 * {@code winrateDelta <= winThreshold || scoreDelta <= scoreThreshold}; that {@code ||} behaviour is
 * preserved as {@link Policy#EITHER} (the default).
 */
public final class Verdicts {
  public static final double[] DEFAULT_WIN_LOSS = {-1.0, -3.0, -6.0, -12.0, -24.0};
  public static final double[] DEFAULT_SCORE_LOSS = {-0.5, -1.5, -3.0, -6.0, -12.0};

  public enum Policy {
    /** Original behaviour: either metric crossing the band flags the move. */
    EITHER,
    /** Both metrics must cross the band (opt-in, not the default). */
    WORSE
  }

  private Verdicts() {}

  /** Band 0 for no loss/invalid; 1..5 for loss severity. */
  public static int band(
      double winrateDelta, double scoreDelta, double[] winThresholds, double[] scoreThresholds) {
    return band(winrateDelta, scoreDelta, winThresholds, scoreThresholds, Policy.EITHER);
  }

  public static int band(
      double winrateDelta,
      double scoreDelta,
      double[] winThresholds,
      double[] scoreThresholds,
      Policy policy) {
    double[] wt = validThresholds(winThresholds, DEFAULT_WIN_LOSS);
    double[] st = validThresholds(scoreThresholds, DEFAULT_SCORE_LOSS);
    boolean wrOk = DataFormatting.finite(winrateDelta);
    boolean scOk = DataFormatting.finite(scoreDelta);
    if (!wrOk && !scOk) return 0;
    for (int i = 4; i >= 0; i--) {
      boolean wrHit = wrOk && winrateDelta <= wt[i];
      boolean scHit = scOk && scoreDelta <= st[i];
      boolean hit = policy == Policy.WORSE ? (wrHit && scHit) : (wrHit || scHit);
      if (hit) return i + 1;
    }
    return 0;
  }

  private static double[] validThresholds(double[] candidate, double[] fallback) {
    if (candidate == null || candidate.length < 5) return fallback;
    return candidate;
  }

  public static Color color(DataPalette palette, int band) {
    if (palette == null) return null;
    return palette.verdict(band);
  }

  public static Color wash(DataPalette palette, int band, int alpha) {
    Color c = color(palette, band);
    return c == null ? null : DataPainting.withAlpha(c, alpha);
  }

  public static boolean isLoss(int band) {
    return band >= 1 && band <= 5;
  }
}
