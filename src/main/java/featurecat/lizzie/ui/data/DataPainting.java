package featurecat.lizzie.ui.data;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Shared Java2D helpers for the Jade Ink data layer (docs/team/data-ux-spec.md §3.4). Every method
 * is stateless, allocation-light and Java 8 compatible. Fonts come from {@link DataFonts}; colours
 * come from {@link DataPalette} roles or explicit alpha derivations of them.
 */
public final class DataPainting {
  private DataPainting() {}

  /** Creates a scratch Graphics2D with the hints used by all data painting. Caller must dispose. */
  public static Graphics2D prepare(Graphics g) {
    Graphics2D g2 = (Graphics2D) g.create();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    return g2;
  }

  public static Color withAlpha(Color c, int alpha) {
    if (c == null) return new Color(0, 0, 0, Math.max(0, Math.min(255, alpha)));
    return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
  }

  public static Color blend(Color from, Color to, float t) {
    float clamped = Math.max(0f, Math.min(1f, t));
    return new Color(
        Math.round(from.getRed() + (to.getRed() - from.getRed()) * clamped),
        Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * clamped),
        Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * clamped),
        Math.round(from.getAlpha() + (to.getAlpha() - from.getAlpha()) * clamped));
  }

  /** Fills a rectangle using the Graphics2D's current colour (set by the caller). */
  public static void fillRect(Graphics2D g, int x, int y, int w, int h) {
    if (w <= 0 || h <= 0) return;
    g.fillRect(x, y, w, h);
  }

  public static double clamp(double value, double lo, double hi) {
    return value < lo ? lo : (value > hi ? hi : value);
  }

  public static void fillRound(
      Graphics2D g, int x, int y, int w, int h, int radius, Color color) {
    if (w <= 0 || h <= 0 || color == null) return;
    g.setColor(color);
    int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
    if (r <= 0) {
      g.fillRect(x, y, w, h);
      return;
    }
    g.fill(new RoundRectangle2D.Float(x, y, w, h, r * 2f, r * 2f));
  }

  public static void strokeRound(
      Graphics2D g, int x, int y, int w, int h, int radius, Color color, float width) {
    if (w <= 0 || h <= 0 || color == null) return;
    Stroke old = g.getStroke();
    g.setColor(color);
    g.setStroke(new BasicStroke(Math.max(1f, width), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
    if (r <= 0) g.drawRect(x, y, w, h);
    else g.draw(new RoundRectangle2D.Float(x, y, w, h, r * 2f, r * 2f));
    g.setStroke(old);
  }

  /** Crisp 1 px horizontal/vertical rule; falls back to a 1 px line for diagonals. */
  public static void hairline(Graphics2D g, int x1, int y1, int x2, int y2, Color color) {
    if (color == null) return;
    g.setColor(color);
    if (y1 == y2) {
      g.fillRect(Math.min(x1, x2), y1, Math.abs(x2 - x1), 1);
    } else if (x1 == x2) {
      g.fillRect(x1, Math.min(y1, y2), 1, Math.abs(y2 - y1));
    } else {
      Stroke old = g.getStroke();
      g.setStroke(new BasicStroke(1f));
      g.drawLine(x1, y1, x2, y2);
      g.setStroke(old);
    }
  }

  public static int text(Graphics2D g, String s, Font f, Color c, int x, int baseline) {
    if (s == null || s.isEmpty() || f == null || c == null) return 0;
    g.setFont(f);
    g.setColor(c);
    g.drawString(s, x, baseline);
    return g.getFontMetrics(f).stringWidth(s);
  }

  public static int textWidth(Graphics2D g, String s, Font f) {
    if (s == null || s.isEmpty() || f == null) return 0;
    return g.getFontMetrics(f).stringWidth(s);
  }

  public static int textRight(
      Graphics2D g, String s, Font f, Color c, int right, int baseline) {
    int w = textWidth(g, s, f);
    text(g, s, f, c, right - w, baseline);
    return w;
  }

  /** Draws text within a right edge, ellipsizing when needed. Returns the drawn width. */
  public static int textRightEllipsized(
      Graphics2D g, String s, Font f, Color c, int right, int baseline, int maxWidth) {
    int w = textWidth(g, s, f);
    if (w <= maxWidth) {
      textRight(g, s, f, c, right, baseline);
      return w;
    }
    int clipped = clippedWidth(g, s, f, maxWidth);
    textRight(g, clipToWidth(g, s, f, clipped), f, c, right, baseline);
    return clipped;
  }

  /**
   * Draws left-aligned text clipped to {@code maxWidth} using a trailing ellipsis. Returns the
   * drawn advance (0 when there is no room).
   */
  public static int textEllipsized(
      Graphics2D g, String s, Font f, Color c, int x, int baseline, int maxWidth) {
    if (s == null || s.isEmpty() || f == null || c == null || maxWidth <= 0) return 0;
    FontMetrics fm = g.getFontMetrics(f);
    int full = fm.stringWidth(s);
    if (full <= maxWidth) return text(g, s, f, c, x, baseline);
    String clipped = ellipsize(g, s, f, maxWidth);
    if (clipped.isEmpty()) return 0;
    return text(g, clipped, f, c, x, baseline);
  }

  /** Returns {@code s} clipped to {@code maxWidth}, appending a single ellipsis when shortened. */
  public static String ellipsize(Graphics2D g, String s, Font f, int maxWidth) {
    if (s == null || s.isEmpty() || maxWidth <= 0) return "";
    FontMetrics fm = g.getFontMetrics(f);
    if (fm.stringWidth(s) <= maxWidth) return s;
    String ell = "\u2026";
    int ellW = fm.stringWidth(ell);
    if (ellW > maxWidth) return "";
    int lo = 0;
    int hi = s.length();
    while (lo < hi) {
      int mid = (lo + hi + 1) >>> 1;
      if (fm.stringWidth(s.substring(0, mid)) + ellW <= maxWidth) lo = mid;
      else hi = mid - 1;
    }
    if (lo == 0) return ell;
    return s.substring(0, lo).trim() + ell;
  }

  private static int clippedWidth(Graphics2D g, String s, Font f, int maxWidth) {
    FontMetrics fm = g.getFontMetrics(f);
    if (fm.stringWidth(s) <= maxWidth) return fm.stringWidth(s);
    int ellW = fm.stringWidth("\u2026");
    if (ellW > maxWidth) return 0;
    int lo = 0;
    int hi = s.length();
    while (lo < hi) {
      int mid = (lo + hi + 1) >>> 1;
      if (fm.stringWidth(s.substring(0, mid)) + ellW <= maxWidth) lo = mid;
      else hi = mid - 1;
    }
    return fm.stringWidth(s.substring(0, lo)) + ellW;
  }

  private static String clipToWidth(Graphics2D g, String s, Font f, int targetWidth) {
    FontMetrics fm = g.getFontMetrics(f);
    if (fm.stringWidth(s) <= targetWidth) return s;
    int ellW = fm.stringWidth("\u2026");
    int lo = 0;
    int hi = s.length();
    while (lo < hi) {
      int mid = (lo + hi + 1) >>> 1;
      if (fm.stringWidth(s.substring(0, mid)) + ellW <= targetWidth) lo = mid;
      else hi = mid - 1;
    }
    return s.substring(0, lo).trim() + "\u2026";
  }

  /** Draws text with fixed extra tracking between glyphs (for micro overlines). */
  public static int tracked(Graphics2D g, String s, Font f, Color c, int x, int baseline, float tracking) {
    if (s == null || s.isEmpty() || f == null || c == null) return 0;
    g.setFont(f);
    g.setColor(c);
    FontMetrics fm = g.getFontMetrics(f);
    float cursor = x;
    for (int i = 0; i < s.length(); i++) {
      String ch = s.substring(i, i + 1);
      g.drawString(ch, Math.round(cursor), baseline);
      cursor += fm.stringWidth(ch) + tracking;
    }
    return Math.max(0, Math.round(cursor - tracking - x));
  }

  public static int textHeight(Graphics2D g, Font f) {
    FontMetrics fm = g.getFontMetrics(f);
    return fm.getAscent() + fm.getDescent();
  }

  /** Baseline that vertically centres a single line of {@code f} in [top, top + height]. */
  public static int centeredBaseline(Graphics2D g, Font f, int top, int height) {
    FontMetrics fm = g.getFontMetrics(f);
    return top + (height - (fm.getAscent() + fm.getDescent())) / 2 + fm.getAscent();
  }

  /** Rounded label with measured width. Returns total width. {@code bg} / {@code border} may be null. */
  public static int badge(
      Graphics2D g,
      String text,
      Font f,
      Color fg,
      Color bg,
      Color border,
      int x,
      int centerY,
      int padX,
      int height,
      int radius) {
    if (text == null || text.isEmpty()) return 0;
    FontMetrics fm = g.getFontMetrics(f);
    int w = fm.stringWidth(text) + padX * 2;
    int y = centerY - height / 2;
    if (bg != null) fillRound(g, x, y, w, height, radius, bg);
    if (border != null) strokeRound(g, x, y, w, height, radius, border, 1f);
    int baseline = y + (height - (fm.getAscent() + fm.getDescent())) / 2 + fm.getAscent();
    text(g, text, f, fg, x + padX, baseline);
    return w;
  }

  public static int badgeWidth(Graphics2D g, String text, Font f, int padX) {
    if (text == null || text.isEmpty()) return 0;
    return g.getFontMetrics(f).stringWidth(text) + padX * 2;
  }

  /** Stone swatch: literal black/white with a guaranteed visible ring. */
  public static void stone(Graphics2D g, int cx, int cy, int radius, boolean black, DataPalette p) {
    int r = Math.max(2, radius);
    Shape oval = new Ellipse2D.Float(cx - r, cy - r, r * 2f, r * 2f);
    g.setColor(black ? p.stoneBlack : p.stoneWhite);
    g.fill(oval);
    Stroke old = g.getStroke();
    g.setColor(black ? DataPainting.withAlpha(Color.WHITE, 110) : p.stoneRing);
    g.setStroke(new BasicStroke(1f));
    g.draw(oval);
    g.setStroke(old);
  }

  public static void fillCircle(Graphics2D g, int cx, int cy, int radius, Color c) {
    if (c == null || radius <= 0) return;
    g.setColor(c);
    g.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2f, radius * 2f));
  }

  public static void strokeCircle(Graphics2D g, int cx, int cy, int radius, Color c, float width) {
    if (c == null || radius <= 0) return;
    Stroke old = g.getStroke();
    g.setColor(c);
    g.setStroke(new BasicStroke(width));
    g.draw(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2f, radius * 2f));
    g.setStroke(old);
  }

  /** Small clock glyph used by provisional/loading states. */
  public static void clock(Graphics2D g, int cx, int cy, int radius, Color c) {
    Stroke old = g.getStroke();
    g.setColor(c);
    g.setStroke(new BasicStroke(Math.max(1.3f, radius / 6f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g.draw(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2f, radius * 2f));
    g.drawLine(cx, cy, cx, cy - Math.round(radius * 0.55f));
    g.drawLine(cx, cy, cx + Math.round(radius * 0.42f), cy + Math.round(radius * 0.2f));
    g.setStroke(old);
  }

  /** Small warning triangle with an exclamation mark. */
  public static void warning(Graphics2D g, int cx, int cy, int radius, Color c) {
    Stroke old = g.getStroke();
    Path2D.Float tri = new Path2D.Float();
    tri.moveTo(cx, cy - radius);
    tri.lineTo(cx + radius, cy + radius * 0.82f);
    tri.lineTo(cx - radius, cy + radius * 0.82f);
    tri.closePath();
    g.setColor(c);
    g.setStroke(new BasicStroke(Math.max(1.3f, radius / 6f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    g.draw(tri);
    g.drawLine(cx, cy - Math.round(radius * 0.32f), cx, cy + Math.round(radius * 0.24f));
    fillCircle(g, cx, cy + Math.round(radius * 0.56f), Math.max(1, radius / 9), c);
    g.setStroke(old);
  }

  /**
   * Draws a decimal number + separate unit run so decimal points align across rows. The caller
   * computes {@code decimalX} (where the '.' sits) and {@code unitX} (where the unit starts) from the
   * widest integer/fraction widths in the column. Returns the unit's right edge.
   */
  public static int drawDecimal(
      Graphics2D g,
      String number,
      Font numFont,
      Color numColor,
      String unit,
      Font unitFont,
      Color unitColor,
      int decimalX,
      int unitX,
      int baseline) {
    String n = number == null ? "" : number;
    int dot = n.indexOf('.');
    if (dot < 0) {
      int w = textWidth(g, n, numFont);
      text(g, n, numFont, numColor, decimalX - w, baseline);
    } else {
      String intPart = n.substring(0, dot);
      String fracPart = n.substring(dot);
      int iw = textWidth(g, intPart, numFont);
      text(g, intPart, numFont, numColor, decimalX - iw, baseline);
      text(g, fracPart, numFont, numColor, decimalX, baseline);
    }
    int uw = textWidth(g, unit, unitFont);
    if (uw > 0) text(g, unit, unitFont, unitColor, unitX, baseline);
    return unitX + uw;
  }

  /** Width of the widest fractional run for {@code decimals} digits (e.g. ".0"..".9"). */
  public static int fractionWidth(Graphics2D g, Font numFont, int decimals) {
    FontMetrics fm = g.getFontMetrics(numFont);
    int max = fm.stringWidth("." + repeat('0', Math.max(1, decimals)));
    for (char d = '0'; d <= '9'; d++) {
      int w = fm.stringWidth("." + repeat(d, Math.max(1, decimals)));
      if (w > max) max = w;
    }
    return max;
  }

  public static int maxIntegerWidth(Graphics2D g, Font numFont, int digits) {
    FontMetrics fm = g.getFontMetrics(numFont);
    int max = fm.stringWidth(repeat('0', Math.max(1, digits)));
    for (char d = '0'; d <= '9'; d++) {
      int w = fm.stringWidth(repeat(d, Math.max(1, digits)));
      if (w > max) max = w;
    }
    return max;
  }

  private static String repeat(char ch, int count) {
    StringBuilder sb = new StringBuilder(count);
    for (int i = 0; i < count; i++) sb.append(ch);
    return sb.toString();
  }
}
