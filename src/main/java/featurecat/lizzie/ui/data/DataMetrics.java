package featurecat.lizzie.ui.data;

/**
 * Scale-aware metrics for the data layer. Logical pixel values follow
 * docs/team/data-ux-spec.md §3.3; {@link #px(double)} / {@link #fontPx(double)} apply the scale
 * (UI font size factor and/or HiDPI factor) supplied by the host.
 */
public final class DataMetrics {
  public final double scale;

  public static final DataMetrics DEFAULT = new DataMetrics(1.0);

  private DataMetrics(double scale) {
    this.scale = clamp(scale, 0.75, 2.0);
  }

  public static DataMetrics of(double scale) {
    return new DataMetrics(scale);
  }

  /** Maps a logical pixel value to device pixels (never below 1). */
  public int px(double logical) {
    return Math.max(1, (int) Math.round(logical * scale));
  }

  /** Maps a logical font size to device pixels (floor 9 px for legibility). */
  public int fontPx(double logical) {
    return Math.max(9, (int) Math.round(logical * scale));
  }

  /** Maps a logical radius/arc to device pixels (floor 1). */
  public int radius(double logical) {
    return Math.max(1, (int) Math.round(logical * scale));
  }

  public static double clamp(double v, double lo, double hi) {
    return v < lo ? lo : (v > hi ? hi : v);
  }
}
