package featurecat.lizzie.ui.hawkeye;

import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.Paint;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.BufferedImageOp;
import java.awt.image.ImageObserver;
import java.awt.image.RenderedImage;
import java.awt.image.renderable.RenderableImage;
import java.text.AttributedCharacterIterator;
import java.util.Map;

/**
 * Delegating {@link Graphics2D} that translates every legacy chart color to the Jade Ink chart palette on the
 * fly. Fill / text / line operations each resolve the current logical color with the matching role, so the
 * legacy painters keep drawing the same pixels & data while the result reads as a dark Jade chart.
 */
final class HawkEyeChartGraphics extends Graphics2D {

  private final Graphics2D d;
  private Color orig;
  private Paint origPaint;
  private Color lastFill;
  private Rectangle lastFillBounds;

  HawkEyeChartGraphics(Graphics2D d) {
    this(d, d.getColor() == null ? Color.BLACK : d.getColor(), null, null);
  }

  HawkEyeChartGraphics(Graphics2D d, Color orig, Color lastFill) {
    this(d, orig, lastFill, null);
  }

  HawkEyeChartGraphics(Graphics2D d, Color orig, Color lastFill, Rectangle lastFillBounds) {
    this.d = d;
    this.orig = orig == null ? Color.BLACK : orig;
    this.lastFill = lastFill;
    this.lastFillBounds = lastFillBounds;
  }

  private Color textColor() {
    return HawkEyeChart.resolve(orig, HawkEyeChart.ROLE_TEXT, lastFill);
  }

  /**
   * Text inside a light fill (e.g. the white-player bar/loss block) switches to dark ink; text next to or
   * outside it stays pale on the dark chart surface. This reproduces the legacy black-text-on-white /
   * white-text-on-black contrast logic in Jade colours without changing any draw order.
   */
  private Color textColorAt(int x, int y) {
    Color c = textColor();
    if (lastFill != null
        && HawkEyeChart.isLight(lastFill)
        && lastFillBounds != null
        && lastFillBounds.contains(x, y)) {
      return HawkEyeChart.BG;
    }
    return c;
  }

  private void rememberFill(int x, int y, int w, int h) {
    lastFillBounds = new Rectangle(x, y, Math.max(1, w), Math.max(1, h));
  }

  private void pushLine() {
    d.setColor(HawkEyeChart.resolve(orig, HawkEyeChart.ROLE_LINE, lastFill));
  }

  private void pushFill() {
    Color m = HawkEyeChart.resolve(orig, HawkEyeChart.ROLE_FILL, lastFill);
    lastFill = m;
    d.setColor(m);
  }

  // ---- color / paint ------------------------------------------------------------------------

  @Override
  public void setColor(Color c) {
    orig = c == null ? Color.BLACK : c;
    d.setColor(HawkEyeChart.resolve(orig, HawkEyeChart.ROLE_GENERIC, lastFill));
  }

  @Override
  public Color getColor() {
    return orig;
  }

  @Override
  public void setPaint(Paint paint) {
    origPaint = paint;
    d.setPaint(HawkEyeChart.mapPaint(paint));
  }

  @Override
  public Paint getPaint() {
    return origPaint != null ? origPaint : d.getPaint();
  }

  @Override
  public void setBackground(Color color) {
    d.setBackground(HawkEyeChart.resolve(color, HawkEyeChart.ROLE_FILL, lastFill));
  }

  @Override
  public Color getBackground() {
    return d.getBackground();
  }

  // ---- primitives: fill role ----------------------------------------------------------------

  @Override
  public void fillRect(int x, int y, int width, int height) {
    pushFill();
    rememberFill(x, y, width, height);
    d.fillRect(x, y, width, height);
  }

  @Override
  public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
    pushFill();
    rememberFill(x, y, width, height);
    d.fillRoundRect(x, y, width, height, arcWidth, arcHeight);
  }

  @Override
  public void fillOval(int x, int y, int width, int height) {
    pushFill();
    rememberFill(x, y, width, height);
    d.fillOval(x, y, width, height);
  }

  @Override
  public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
    pushFill();
    rememberFill(x, y, width, height);
    d.fillArc(x, y, width, height, startAngle, arcAngle);
  }

  @Override
  public void fillPolygon(int[] xPoints, int[] yPoints, int nPoints) {
    pushFill();
    if (xPoints != null && yPoints != null && nPoints > 0) {
      int minX = xPoints[0], maxX = xPoints[0], minY = yPoints[0], maxY = yPoints[0];
      for (int i = 1; i < nPoints && i < xPoints.length && i < yPoints.length; i++) {
        if (xPoints[i] < minX) minX = xPoints[i];
        if (xPoints[i] > maxX) maxX = xPoints[i];
        if (yPoints[i] < minY) minY = yPoints[i];
        if (yPoints[i] > maxY) maxY = yPoints[i];
      }
      rememberFill(minX, minY, maxX - minX, maxY - minY);
    } else {
      lastFillBounds = null;
    }
    d.fillPolygon(xPoints, yPoints, nPoints);
  }

  @Override
  public void fillPolygon(Polygon p) {
    pushFill();
    lastFillBounds = p == null ? null : p.getBounds();
    d.fillPolygon(p);
  }

  @Override
  public void fill(Shape s) {
    pushFill();
    lastFillBounds = s == null ? null : s.getBounds();
    d.fill(s);
  }

  // ---- primitives: text role ----------------------------------------------------------------

  @Override
  public void drawString(String str, int x, int y) {
    d.setColor(textColorAt(x, y));
    d.drawString(str, x, y);
  }

  @Override
  public void drawString(String str, float x, float y) {
    d.setColor(textColorAt((int) x, (int) y));
    d.drawString(str, x, y);
  }

  @Override
  public void drawString(AttributedCharacterIterator iterator, int x, int y) {
    d.setColor(textColorAt(x, y));
    d.drawString(iterator, x, y);
  }

  @Override
  public void drawString(AttributedCharacterIterator iterator, float x, float y) {
    d.setColor(textColorAt((int) x, (int) y));
    d.drawString(iterator, x, y);
  }

  @Override
  public void drawGlyphVector(GlyphVector g, float x, float y) {
    d.setColor(textColorAt((int) x, (int) y));
    d.drawGlyphVector(g, x, y);
  }

  // ---- primitives: line / stroke role -------------------------------------------------------

  @Override
  public void drawLine(int x1, int y1, int x2, int y2) {
    pushLine();
    d.drawLine(x1, y1, x2, y2);
  }

  @Override
  public void drawRect(int x, int y, int width, int height) {
    pushLine();
    d.drawRect(x, y, width, height);
  }

  @Override
  public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
    pushLine();
    d.drawRoundRect(x, y, width, height, arcWidth, arcHeight);
  }

  @Override
  public void drawOval(int x, int y, int width, int height) {
    pushLine();
    d.drawOval(x, y, width, height);
  }

  @Override
  public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
    pushLine();
    d.drawArc(x, y, width, height, startAngle, arcAngle);
  }

  @Override
  public void drawPolygon(int[] xPoints, int[] yPoints, int nPoints) {
    pushLine();
    d.drawPolygon(xPoints, yPoints, nPoints);
  }

  @Override
  public void drawPolygon(Polygon p) {
    pushLine();
    d.drawPolygon(p);
  }

  @Override
  public void drawPolyline(int[] xPoints, int[] yPoints, int nPoints) {
    pushLine();
    d.drawPolyline(xPoints, yPoints, nPoints);
  }

  @Override
  public void draw(Shape s) {
    pushLine();
    d.draw(s);
  }

  // ---- images: delegate untouched ------------------------------------------------------------

  @Override
  public boolean drawImage(Image img, int x, int y, ImageObserver observer) {
    return d.drawImage(img, x, y, observer);
  }

  @Override
  public boolean drawImage(Image img, int x, int y, int width, int height, ImageObserver observer) {
    return d.drawImage(img, x, y, width, height, observer);
  }

  @Override
  public boolean drawImage(Image img, int x, int y, Color bgcolor, ImageObserver observer) {
    return d.drawImage(img, x, y, bgcolor, observer);
  }

  @Override
  public boolean drawImage(
      Image img, int x, int y, int width, int height, Color bgcolor, ImageObserver observer) {
    return d.drawImage(img, x, y, width, height, bgcolor, observer);
  }

  @Override
  public boolean drawImage(
      Image img,
      int dx1,
      int dy1,
      int dx2,
      int dy2,
      int sx1,
      int sy1,
      int sx2,
      int sy2,
      ImageObserver observer) {
    return d.drawImage(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, observer);
  }

  @Override
  public boolean drawImage(
      Image img,
      int dx1,
      int dy1,
      int dx2,
      int dy2,
      int sx1,
      int sy1,
      int sx2,
      int sy2,
      Color bgcolor,
      ImageObserver observer) {
    return d.drawImage(img, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, bgcolor, observer);
  }

  @Override
  public boolean drawImage(Image img, AffineTransform xform, ImageObserver obs) {
    return d.drawImage(img, xform, obs);
  }

  @Override
  public void drawImage(BufferedImage img, BufferedImageOp op, int x, int y) {
    d.drawImage(img, op, x, y);
  }

  @Override
  public void drawRenderedImage(RenderedImage img, AffineTransform xform) {
    d.drawRenderedImage(img, xform);
  }

  @Override
  public void drawRenderableImage(RenderableImage img, AffineTransform xform) {
    d.drawRenderableImage(img, xform);
  }

  // ---- state delegation ---------------------------------------------------------------------

  @Override
  public Graphics create() {
    return new HawkEyeChartGraphics(
        (Graphics2D) d.create(),
        orig,
        lastFill,
        lastFillBounds == null ? null : new Rectangle(lastFillBounds));
  }

  @Override
  public Graphics create(int x, int y, int width, int height) {
    return new HawkEyeChartGraphics(
        (Graphics2D) d.create(x, y, width, height),
        orig,
        lastFill,
        lastFillBounds == null ? null : new Rectangle(lastFillBounds));
  }

  @Override
  public void dispose() {
    d.dispose();
  }

  @Override
  public void clearRect(int x, int y, int width, int height) {
    d.clearRect(x, y, width, height);
  }

  @Override
  public void copyArea(int x, int y, int width, int height, int dx, int dy) {
    d.copyArea(x, y, width, height, dx, dy);
  }

  @Override
  public void setPaintMode() {
    d.setPaintMode();
  }

  @Override
  public void setXORMode(Color c1) {
    d.setXORMode(c1);
  }

  @Override
  public void setComposite(Composite comp) {
    d.setComposite(comp);
  }

  @Override
  public Composite getComposite() {
    return d.getComposite();
  }

  @Override
  public void setStroke(Stroke s) {
    d.setStroke(s);
  }

  @Override
  public Stroke getStroke() {
    return d.getStroke();
  }

  @Override
  public void setFont(Font font) {
    d.setFont(font);
  }

  @Override
  public Font getFont() {
    return d.getFont();
  }

  @Override
  public FontMetrics getFontMetrics() {
    return d.getFontMetrics();
  }

  @Override
  public FontMetrics getFontMetrics(Font f) {
    return d.getFontMetrics(f);
  }

  @Override
  public FontRenderContext getFontRenderContext() {
    return d.getFontRenderContext();
  }

  @Override
  public GraphicsConfiguration getDeviceConfiguration() {
    return d.getDeviceConfiguration();
  }

  @Override
  public void setRenderingHint(RenderingHints.Key hintKey, Object hintValue) {
    d.setRenderingHint(hintKey, hintValue);
  }

  @Override
  public Object getRenderingHint(RenderingHints.Key hintKey) {
    return d.getRenderingHint(hintKey);
  }

  @Override
  public void setRenderingHints(Map<?, ?> hints) {
    d.setRenderingHints(hints);
  }

  @Override
  public void addRenderingHints(Map<?, ?> hints) {
    d.addRenderingHints(hints);
  }

  @Override
  public RenderingHints getRenderingHints() {
    return d.getRenderingHints();
  }

  @Override
  public void translate(int x, int y) {
    d.translate(x, y);
  }

  @Override
  public void translate(double tx, double ty) {
    d.translate(tx, ty);
  }

  @Override
  public void rotate(double theta) {
    d.rotate(theta);
  }

  @Override
  public void rotate(double theta, double x, double y) {
    d.rotate(theta, x, y);
  }

  @Override
  public void scale(double sx, double sy) {
    d.scale(sx, sy);
  }

  @Override
  public void shear(double shx, double shy) {
    d.shear(shx, shy);
  }

  @Override
  public void transform(AffineTransform Tx) {
    d.transform(Tx);
  }

  @Override
  public void setTransform(AffineTransform Tx) {
    d.setTransform(Tx);
  }

  @Override
  public AffineTransform getTransform() {
    return d.getTransform();
  }

  @Override
  public Shape getClip() {
    return d.getClip();
  }

  @Override
  public void setClip(Shape clip) {
    d.setClip(clip);
  }

  @Override
  public void setClip(int x, int y, int width, int height) {
    d.setClip(x, y, width, height);
  }

  @Override
  public void clip(Shape s) {
    d.clip(s);
  }

  @Override
  public void clipRect(int x, int y, int width, int height) {
    d.clipRect(x, y, width, height);
  }

  @Override
  public Rectangle getClipBounds() {
    return d.getClipBounds();
  }

  @Override
  public Rectangle getClipBounds(Rectangle r) {
    return d.getClipBounds(r);
  }

  @Override
  public boolean hit(Rectangle rect, Shape s, boolean onStroke) {
    return d.hit(rect, s, onStroke);
  }

  @Override
  public boolean hitClip(int x, int y, int width, int height) {
    return d.hitClip(x, y, width, height);
  }
}
