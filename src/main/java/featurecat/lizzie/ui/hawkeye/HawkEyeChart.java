package featurecat.lizzie.ui.hawkeye;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;

/**
 * Jade Ink palette + color-translation rules for the legacy Super Hawk-Eye chart canvases.
 *
 * <p>The original {@code MoveListFrame.draw / drawKeyPanel / drawLossPanel / drawMin} painters were written for
 * a light-grey canvas (grey fills, black text, white grid, bright green/red blocks, black/white bars). Instead
 * of rewriting thousands of lines of data/geometry logic, the paint methods wrap their {@link Graphics2D} with
 * {@link HawkEyeChartGraphics}, which intercepts {@code setColor} and colour-consuming primitives and resolves
 * each legacy colour into a Jade Ink equivalent, <em>role-aware</em> (fill vs text vs line). All data values,
 * thresholds, labels, coordinates, hit-testing and layout stay byte-for-byte the original logic.
 */
public final class HawkEyeChart {

  private HawkEyeChart() {}

  // ---- Jade Ink chart surface ---------------------------------------------------------------
  public static final Color BG = new Color(0x08161D);
  public static final Color SURFACE = new Color(0x0C2029);
  public static final Color SURFACE_2 = new Color(0x102A35);
  public static final Color GRID = new Color(255, 255, 255, 24);
  public static final Color GRID_STRONG = new Color(255, 255, 255, 44);
  public static final Color AXIS = new Color(255, 255, 255, 58);
  public static final Color TEXT = new Color(0xE6EDF3);
  public static final Color TEXT_MUTED = new Color(0x94A3B8);
  public static final Color TEXT_DIM = new Color(0x64748B);
  public static final Color ROW_HI = new Color(0x3A3320);

  /** Player bar / marker fills: black side = deep teal slate, white side = soft pale slate. */
  public static final Color BAR_BLACK = new Color(0x2D6A77);
  public static final Color BAR_WHITE = new Color(0xA9C4CF);

  // semantic diff hues (text / lines / markers — bright on dark)
  public static final Color GAIN = new Color(0x5EEAD4);
  public static final Color T5 = new Color(0xF472B6);
  public static final Color T4 = new Color(0xF87171);
  public static final Color T3 = new Color(0xFB923C);
  public static final Color T2 = new Color(0xFBBF24);
  public static final Color T1 = new Color(0xFDE047);
  public static final Color GOOD = new Color(0x86EFAC);

  // deeper tones for filled loss buckets so pale labels stay readable on top of them
  public static final Color FILL_GOOD = new Color(0x2E7D5B);
  public static final Color FILL_LIME = new Color(0x557A2A);
  public static final Color FILL_YELLOW = new Color(0x8A741A);
  public static final Color FILL_ORANGE = new Color(0x8A5A2B);
  public static final Color FILL_RED = new Color(0x8E3438);
  public static final Color FILL_PURPLE = new Color(0x6B3B7A);

  public static final int ROLE_GENERIC = 0;
  public static final int ROLE_FILL = 1;
  public static final int ROLE_TEXT = 2;
  public static final int ROLE_LINE = 3;

  /** Wraps a chart Graphics2D so all subsequent color use is translated to the Jade chart palette. */
  public static Graphics2D wrap(Graphics2D g) {
    if (g == null) return null;
    if (g instanceof HawkEyeChartGraphics) return g;
    return new HawkEyeChartGraphics(g);
  }

  /** Wraps an already-wrapped graphics with a fresh translate context (used by create()). */
  static Graphics2D wrap(Graphics2D g, Color orig, Color lastFill) {
    return new HawkEyeChartGraphics(g, orig, lastFill);
  }

  static boolean isLight(Color c) {
    if (c == null) return false;
    return (c.getRed() * 0.3f + c.getGreen() * 0.59f + c.getBlue() * 0.11f) / 255f > 0.5f;
  }

  /**
   * Resolves one legacy color into the Jade chart palette for the given role. Deterministic and side-effect
   * free so it can be unit-tested without painting.
   */
  public static Color resolve(Color c, int role, Color lastFill) {
    if (c == null) return TEXT;
    final int r = c.getRed();
    final int g = c.getGreen();
    final int b = c.getBlue();
    final int a = c.getAlpha();
    final boolean fill = role == ROLE_FILL;
    final boolean text = role == ROLE_TEXT;

    if (a < 255) return resolveAlpha(r, g, b, a, role, lastFill);

    // ---- legacy chart surface greys ---------------------------------------------------------
    if (r == 150 && g == 150 && b == 150) return BG;
    if (r == 170 && g == 170 && b == 170) return SURFACE;
    if (r == 190 && g == 190 && b == 190) return BG;
    if (r == 200 && g == 200 && b == 200) return BG;
    if (r == 220 && g == 220 && b == 220) return SURFACE_2;
    if (r == 238 && g == 221 && b == 130) return (fill || role == ROLE_LINE) ? ROW_HI : T1;

    // ---- legacy 6-step diff palette (key panel / loss panel) --------------------------------
    if (r == 0 && g == 170 && b == 170) return GAIN; // better than +3
    if (r == 165 && g == 25 && b == 160) return fill ? FILL_PURPLE : T5;
    if (r == 175 && g == 16 && b == 19) return fill ? FILL_RED : T4;
    if (r == 105 && g == 162 && b == 34) return fill ? FILL_ORANGE : T3;
    if (r == 150 && g == 150 && b == 0) return fill ? FILL_YELLOW : T2;
    if (r == 180 && g == 120 && b == 45) return fill ? FILL_ORANGE : T1;
    if (r == 0 && g == 150 && b == 0) return fill ? FILL_GOOD : GOOD;

    // ---- legacy loss-distribution palette ---------------------------------------------------
    if (r == 22 && g == 222 && b == 0) return fill ? FILL_GOOD : GAIN;
    if (r == 158 && g == 232 && b == 34) return fill ? FILL_LIME : new Color(0xA3E635);
    if (r == 222 && g == 222 && b == 0) return fill ? FILL_YELLOW : T1;
    if (r == 200 && g == 140 && b == 50) return fill ? FILL_ORANGE : new Color(0xFDBA74);
    if (r == 172 && g == 16 && b == 19) return fill ? FILL_RED : T4;
    if (r == 85 && g == 25 && b == 80) return fill ? FILL_PURPLE : new Color(0xE879F9);
    if (r == 150 && g == 100 && b == 0) return text ? TEXT : (fill ? FILL_ORANGE : new Color(0xFDBA74));

    // ---- named AWT colours ------------------------------------------------------------------
    if (c.equals(Color.BLACK)) {
      if (fill) return BAR_BLACK;
      if (text) return TEXT;
      return AXIS;
    }
    if (c.equals(Color.WHITE)) {
      if (fill) return BAR_WHITE;
      if (text) return TEXT;
      return GRID;
    }
    if (c.equals(Color.LIGHT_GRAY)) {
      if (fill) return SURFACE_2;
      if (text) return TEXT_MUTED;
      return GRID;
    }
    if (c.equals(Color.GRAY)) {
      if (fill) return SURFACE;
      if (text) return TEXT_MUTED;
      return GRID_STRONG;
    }
    if (c.equals(Color.YELLOW)) return fill ? T2 : T1;
    if (c.equals(Color.ORANGE)) return new Color(0xFB923C);
    if (c.equals(Color.CYAN)) return new Color(0x5EEAD4);
    if (c.equals(Color.RED)) return T4;
    if (c.equals(Color.MAGENTA)) return new Color(0xF472B6);
    if (c.equals(Color.BLUE)) return new Color(0x60A5FA);
    if (c.equals(Color.PINK)) return new Color(0xF9A8D4);
    if (c.equals(Color.GREEN)) return fill ? FILL_GOOD : new Color(0x4ADE80);

    // ---- fallback: greys via luminance, chromatic lifted for dark backgrounds ----------------
    float[] hsb = Color.RGBtoHSB(r, g, b, null);
    float lum = (r * 0.3f + g * 0.59f + b * 0.11f) / 255f;
    if (hsb[1] < 0.16f) {
      if (text) return lum < 0.5f ? TEXT : TEXT_MUTED;
      if (role == ROLE_LINE) return lum < 0.5f ? AXIS : GRID;
      return lum < 0.4f ? SURFACE : SURFACE_2;
    }
    if (lum < 0.35f) {
      return Color.getHSBColor(hsb[0], Math.min(1f, Math.max(0.45f, hsb[1])), Math.max(hsb[2], 0.72f));
    }
    if (fill) {
      // slightly deepen very bright legacy fills so pale foreground labels remain legible
      if (hsb[2] > 0.82f) return Color.getHSBColor(hsb[0], hsb[1], 0.62f);
    }
    return c;
  }

  private static Color resolveAlpha(int r, int g, int b, int a, int role, Color lastFill) {
    final boolean text = role == ROLE_TEXT;
    final boolean line = role == ROLE_LINE;
    final boolean fill = role == ROLE_FILL;
    // dark overlays: chart hint text becomes pale; data lines for the "black" side become teal
    if (r == 0 && g == 0 && b == 0) {
      if (text) return new Color(230, 237, 243, Math.min(255, a + 50));
      if (line) return new Color(94, 234, 212, Math.min(255, a + 90));
      return new Color(7, 20, 26, a);
    }
    // white overlays: pale highlight text / soft amber data lines for the "white" side
    if (r == 255 && g == 255 && b == 255) {
      if (text) return new Color(230, 237, 243, Math.min(255, a + 40));
      if (line) return new Color(253, 230, 138, Math.min(255, a + 70));
      return new Color(230, 237, 243, a);
    }
    // legacy translucent match blocks: blue -> jade teal, green -> jade green
    if (r == 0 && g == 0 && b == 255) return new Color(45, 212, 191, Math.min(200, a + 30));
    if (r == 0 && g == 255 && b == 0) return new Color(134, 239, 172, Math.min(200, a + 30));
    if (r == 255 && g == 0 && b == 0) return new Color(248, 113, 113, a);
    Color base = resolve(new Color(r, g, b), fill ? ROLE_FILL : (text ? ROLE_TEXT : (line ? ROLE_LINE : ROLE_GENERIC)), lastFill);
    if (text) return new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.min(255, Math.max(a, 180)));
    return new Color(base.getRed(), base.getGreen(), base.getBlue(), Math.max(24, Math.min(255, a)));
  }

  /** Maps a legacy Paint (GradientPaint) to Jade colors; other paints pass through. */
  static Paint mapPaint(Paint p) {
    if (p instanceof GradientPaint) {
      GradientPaint gp = (GradientPaint) p;
      Color c1 = resolve(gp.getColor1(), ROLE_FILL, null);
      Color c2 = resolve(gp.getColor2(), ROLE_FILL, null);
      return new GradientPaint(gp.getPoint1(), c1, gp.getPoint2(), c2, gp.isCyclic());
    }
    return p;
  }
}
