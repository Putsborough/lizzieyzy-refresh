package featurecat.lizzie.ui.workbench;

import featurecat.lizzie.ui.refresh.RefreshFonts;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

/**
 * Small, dependency-light painting helpers for the Studio workbench chrome (cards, headings, capture row).
 *
 * <p>Only Java2D is used; every string is supplied by the caller so the workbench shell keeps its own i18n
 * decisions in {@code LizzieFrame}. Colours follow the Refresh "Jade Glass" palette so the light Swing
 * components used by the candidate table / comment view and the dark, graph-friendly cards sit together.
 */
public final class WorkbenchChrome {

  /** Light glass card (candidate list, session card). */
  public static final Color CARD_LIGHT = new Color(245, 248, 250, 240);

  /** Deep ink card (position / chart / sub-board / variation / comment). */
  public static final Color CARD_INK = new Color(10, 22, 31, 218);

  public static final Color BORDER_LIGHT = new Color(26, 42, 51, 34);
  public static final Color BORDER_INK = new Color(255, 255, 255, 30);

  public static final Color INK = new Color(0x1A2A33);
  public static final Color MUTED = new Color(0x5B707C);
  public static final Color PALE = new Color(0xE2E8F0);
  public static final Color PALE_MUTED = new Color(0x94A3B8);
  public static final Color ACCENT = new Color(0x0F766E);
  public static final Color ACCENT_BRIGHT = new Color(0x2DD4BF);
  public static final Color WARN = new Color(0xF59E0B);

  public static final int CARD_ARC = 12;

  private WorkbenchChrome() {}

  /** Cached CJK-safe UI font from the Refresh ramp (Microsoft YaHei UI / Segoe UI / Noto …). */
  public static Font font(int style, int size) {
    return RefreshFonts.ui(style, size);
  }

  /** Cached UI font with letter tracking (em units) for small-caps card overlines. */
  public static Font trackedFont(int style, int size, float tracking) {
    return RefreshFonts.tracked(style, size, tracking);
  }

  public static void prepare(Graphics2D g) {
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
  }

  private static RoundRectangle2D shape(Rectangle r) {
    return new RoundRectangle2D.Float(
        r.x + 0.5f, r.y + 0.5f, Math.max(1, r.width - 1f), Math.max(1, r.height - 1f), CARD_ARC, CARD_ARC);
  }

  /** Paints the rounded card surface + hairline border for a region. */
  public static void fillCard(Graphics2D g, Rectangle r, boolean ink) {
    if (r == null || r.width <= 0 || r.height <= 0) return;
    prepare(g);
    RoundRectangle2D shape = shape(r);
    g.setColor(ink ? CARD_INK : CARD_LIGHT);
    g.fill(shape);
    // Subtle top sheen inside the rounded shape (keeps the existing palette; adds material depth).
    Shape oldClip = g.getClip();
    try {
      g.clip(shape);
      int sheenH = Math.min(ink ? 46 : 34, r.height);
      g.setPaint(
          new GradientPaint(
              r.x,
              r.y,
              new Color(255, 255, 255, ink ? 14 : 110),
              r.x,
              r.y + sheenH,
              new Color(255, 255, 255, 0)));
      g.fillRect(r.x, r.y, r.width, sheenH);
    } catch (Throwable ignored) {
      // Clipping is best-effort; a platform without GradientPaint must still get the flat card.
    } finally {
      // setClip(null) clears the clip. Skipping the restore when oldClip is null left the
      // Graphics2D clipped to the first card, which hid the board and every later card.
      g.setClip(oldClip);
    }
    g.setColor(ink ? BORDER_INK : BORDER_LIGHT);
    g.setStroke(new BasicStroke(1f));
    g.draw(shape);
  }

  /**
   * Draws the section overline inside a card header: a jade tick + tracked small-caps label. Tracking is what
   * makes the label read as a section marker instead of body text; the palette is unchanged.
   */
  public static void heading(Graphics2D g, Rectangle card, String label, boolean ink) {
    if (card == null || card.width <= 0 || label == null || label.isEmpty()) return;
    prepare(g);
    int x = card.x + 11;
    int baseline = card.y + 18;
    g.setColor(ink ? ACCENT_BRIGHT : ACCENT);
    g.fillRoundRect(x, baseline - 10, 3, 11, 3, 3);
    g.setColor(ink ? PALE_MUTED : MUTED);
    g.setFont(trackedFont(Font.BOLD, 11, 0.075f));
    g.drawString(label, x + 10, baseline);
  }

  /** Right-aligned supplementary text in a card header (e.g. counts / mode). */
  public static void headingRight(Graphics2D g, Rectangle card, String label, boolean ink) {
    if (card == null || card.width <= 0 || label == null || label.isEmpty()) return;
    prepare(g);
    Font f = trackedFont(Font.PLAIN, 11, 0.03f);
    g.setFont(f);
    FontMetrics fm = g.getFontMetrics(f);
    int x = card.x + card.width - 12 - fm.stringWidth(label);
    if (x < card.x + 80) return;
    g.setColor(ink ? PALE_MUTED : MUTED);
    g.drawString(label, x, card.y + 18);
  }

  /** Draws text clipped with an ellipsis so it never overflows {@code maxWidth}. */
  public static void clippedText(
      Graphics2D g, String text, int x, int baseline, int maxWidth, Font f, Color color) {
    if (text == null || text.isEmpty() || maxWidth <= 0) return;
    prepare(g);
    g.setFont(f);
    g.setColor(color);
    FontMetrics fm = g.getFontMetrics(f);
    String out = text;
    if (fm.stringWidth(out) > maxWidth) {
      String ellipsis = "\u2026";
      while (out.length() > 1 && fm.stringWidth(out + ellipsis) > maxWidth) {
        out = out.substring(0, out.length() - 1);
      }
      out = out + ellipsis;
    }
    g.drawString(out, x, baseline);
  }

  /**
   * Compact captures row: {@code 提子 ● N  ○ M}. Avoids the pixel-proportional scaling of the legacy
   * {@code drawCaptured} block so it fits the 26–34 px studio strips.
   */
  public static void paintCaptures(
      Graphics2D g, Rectangle r, int blackCaptures, int whiteCaptures, String label, boolean ink) {
    if (r == null || r.width <= 0 || r.height <= 0) return;
    prepare(g);
    int cy = r.y + r.height / 2;
    int x = r.x + 2;
    if (label != null && !label.isEmpty()) {
      Font lf = font(Font.PLAIN, Math.min(11, Math.max(10, r.height - 10)));
      g.setFont(lf);
      g.setColor(ink ? PALE_MUTED : MUTED);
      FontMetrics lfm = g.getFontMetrics(lf);
      g.drawString(label, x, cy + (lfm.getAscent() - lfm.getDescent()) / 2);
      x += lfm.stringWidth(label) + 8;
    }
    int d = Math.max(8, Math.min(11, r.height - 10));
    x = drawStone(g, x, cy, d, true);
    Font nf = font(Font.BOLD, r.height <= 24 ? 11 : 12);
    FontMetrics nfm = g.getFontMetrics(nf);
    g.setFont(nf);
    g.setColor(ink ? PALE : INK);
    String bs = String.valueOf(blackCaptures);
    g.drawString(bs, x + 4, cy + (nfm.getAscent() - nfm.getDescent()) / 2);
    x += 4 + nfm.stringWidth(bs) + 12;

    x = drawStone(g, x, cy, d, false);
    g.setFont(nf);
    g.setColor(ink ? PALE : INK);
    String ws = String.valueOf(whiteCaptures);
    g.drawString(ws, x + 4, cy + (nfm.getAscent() - nfm.getDescent()) / 2);
  }

  private static int drawStone(Graphics2D g, int x, int cy, int d, boolean black) {
    if (black) {
      g.setColor(new Color(17, 24, 39));
      g.fillOval(x, cy - d / 2, d, d);
      g.setColor(new Color(255, 255, 255, 70));
      g.drawOval(x, cy - d / 2, d - 1, d - 1);
    } else {
      g.setColor(new Color(248, 250, 252));
      g.fillOval(x, cy - d / 2, d, d);
      g.setColor(new Color(100, 116, 139));
      g.drawOval(x, cy - d / 2, d - 1, d - 1);
    }
    return x + d;
  }

  /** Status dot used for the engine chip (accent when pondering, muted when idle/offline). */
  public static void statusDot(Graphics2D g, int cx, int cy, boolean active, boolean warn) {
    prepare(g);
    Color c = warn ? WARN : (active ? ACCENT_BRIGHT : new Color(148, 163, 184));
    g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 60));
    g.fillOval(cx - 6, cy - 6, 12, 12);
    g.setColor(c);
    g.fillOval(cx - 3, cy - 3, 6, 6);
  }
}
