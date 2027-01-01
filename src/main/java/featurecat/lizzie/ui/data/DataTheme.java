package featurecat.lizzie.ui.data;

/** Palette + metrics bundle passed to the Jade Ink components. */
public final class DataTheme {
  public final DataPalette palette;
  public final DataMetrics metrics;

  public DataTheme(DataPalette palette, DataMetrics metrics) {
    if (palette == null) throw new IllegalArgumentException("palette == null");
    if (metrics == null) throw new IllegalArgumentException("metrics == null");
    this.palette = palette;
    this.metrics = metrics;
  }

  public static DataTheme dark() {
    return new DataTheme(DataPalette.DARK, DataMetrics.DEFAULT);
  }

  public static DataTheme paper() {
    return new DataTheme(DataPalette.PAPER, DataMetrics.DEFAULT);
  }

  public DataTheme withScale(double scale) {
    return new DataTheme(palette, DataMetrics.of(scale));
  }

  public DataTheme withPalette(DataPalette p) {
    return new DataTheme(p, metrics);
  }

  public DataTheme withMetrics(DataMetrics m) {
    return new DataTheme(palette, m);
  }
}
