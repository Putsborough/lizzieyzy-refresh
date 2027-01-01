package featurecat.lizzie.ui.data;

import java.util.Locale;

/**
 * Pure formatting helpers shared by the data panels. The playout formatter mirrors the original
 * {@code Utils.getPlayoutsString(int)} exactly (no dependency on Lizzie state); signed values carry
 * a true minus (U+2212) and a plus sign so colour is never the only signal.
 */
public final class DataFormatting {
  public static final String MINUS = "\u2212";
  public static final String UNKNOWN = "\u2014";

  private DataFormatting() {}

  /** Mirrors featurecat.lizzie.util.Utils.getPlayoutsString for non-negative visits. */
  public static String playouts(int playouts) {
    if (playouts >= 10_000_000) {
      return round1(playouts / 100_000.0) + "m";
    } else if (playouts >= 9950) {
      return Math.round(playouts / 1_000.0) + "k";
    } else if (playouts >= 1_000) {
      return round1(playouts / 100.0) + "k";
    }
    return String.valueOf(playouts);
  }

  private static double round1(double value) {
    return Math.round(value) / 10.0;
  }

  public static boolean finite(double v) {
    return !Double.isNaN(v) && !Double.isInfinite(v);
  }

  /** Formats a finite number with exactly {@code decimals} digits; "—" for NaN/Infinity. */
  public static String fixed(double value, int decimals) {
    if (!finite(value)) return UNKNOWN;
    return String.format(Locale.ENGLISH, "%." + Math.max(0, decimals) + "f", value);
  }

  /** "99.1" (one decimal), or "—" for NaN. */
  public static String oneDecimal(double value) {
    return fixed(value, 1);
  }

  /** Signed one-decimal text with a plus for positive values and U+2212 for negatives. */
  public static String signed(double value, int decimals) {
    if (!finite(value)) return UNKNOWN;
    String body = fixed(Math.abs(value), decimals);
    if (value > 0) return "+" + body;
    if (value < 0) return MINUS + body;
    return body;
  }

  /** e.g. "47.2%" from a 0..1 share. */
  public static String sharePercent(double share) {
    if (!finite(share) || share < 0) return UNKNOWN;
    return fixed(share * 100.0, 1) + "%";
  }

  /** Arrow for a signed delta; returns "" for NaN. */
  public static String arrow(double delta) {
    if (!finite(delta)) return "";
    return delta >= 0 ? "\u2191" : "\u2193";
  }

  /** Joins PV coordinates with single spaces; empty/null becomes "". */
  public static String pvText(java.util.List<String> pv, int maxItems) {
    if (pv == null || pv.isEmpty()) return "";
    StringBuilder sb = new StringBuilder();
    int limit = Math.min(pv.size(), maxItems <= 0 ? pv.size() : maxItems);
    for (int i = 0; i < limit; i++) {
      String token = pv.get(i);
      if (token == null || token.isEmpty()) continue;
      if (sb.length() > 0) sb.append(' ');
      sb.append(token);
    }
    if (maxItems > 0 && pv.size() > maxItems) sb.append(" \u2026");
    return sb.toString();
  }
}
