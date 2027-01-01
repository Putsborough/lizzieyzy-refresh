package featurecat.lizzie.ui.data;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/**
 * Jade Ink winrate / lead chart (docs/team/data-ux-spec.md §7; task-8). Replaces the legacy grey
 * {@code WinrateGraph} rendering inside the Studio POSITION card.
 *
 * <p>Design: one anchored y-axis — <b>Black winrate 0..100</b> — so the curve means the same thing
 * on every ply (the old graph mixed a side-to-move axis with mover-coloured lines). The winrate
 * series is a jade line with a soft area fill; an amber lead line is mapped to a zero-centred scale
 * ({@code ±maxLead}) and normalised to Black's perspective, with a fixed readout strip above the
 * plot so no labels are ever painted over the data. A crosshair + dot shows the hovered move and the
 * strip reports its Black winrate / lead; the current move gets a subtle accent marker. Unanalyzed
 * stretches are dotted neutral segments carrying the last valid value. Empty/loading/play states draw
 * an inked grid with a caption instead of a grey placeholder.
 *
 * <p>Mouse semantics (equivalent to the old Studio chart region): hover → readout + crosshair;
 * left click on move m (1..lastMoveNumber) → {@code onMoveChosen(m)}; wheel → {@code onWheel}
 * (the host forwards it to {@code Input.mouseWheelMoved} so undo/redo keeps working over the chart).
 * The component does not know about Lizzie; the host supplies a {@link WinrateChartModel} snapshot
 * and callbacks.
 */
public final class WinrateChartPanel extends JComponent
    implements MouseListener, MouseMotionListener, MouseWheelListener {

  private DataTheme theme = DataTheme.dark();
  private DataStrings strings = DataStrings.english();
  private WinrateChartModel model = WinrateChartModel.empty(DataState.NO_DATA);
  private boolean paintSurface = true;
  private int hoverMove = -1;
  private IntConsumer onMoveChosen;
  private Consumer<MouseWheelEvent> onWheel;

  public WinrateChartPanel() {
    setOpaque(false);
    setFocusable(false);
    addMouseListener(this);
    addMouseMotionListener(this);
    addMouseWheelListener(this);
  }

  public WinrateChartPanel(DataTheme theme) {
    this();
    setTheme(theme);
  }

  public void setTheme(DataTheme theme) {
    if (theme == null) throw new IllegalArgumentException("theme == null");
    this.theme = theme;
    repaint();
  }

  public DataTheme getTheme() {
    return theme;
  }

  public void setStrings(DataStrings strings) {
    this.strings = strings == null ? DataStrings.english() : strings;
    repaint();
  }

  public DataStrings getStrings() {
    return strings;
  }

  public void setModel(WinrateChartModel model) {
    WinrateChartModel next = model == null ? WinrateChartModel.empty(DataState.NO_DATA) : model;
    if (hoverMove > 0
        && (next.state != DataState.READY
            || !next.hoverEnabled
            || hoverMove > next.lastMoveNumber)) {
      hoverMove = -1;
    }
    this.model = next;
    repaint();
  }

  public WinrateChartModel getModel() {
    return model;
  }

  /**
   * Embedded mode for the Studio POSITION card: opaque solid embedded-ink fill, no rounded card or
   * hairline (the shell owns the card). Default is {@code true} (standalone card, e.g. previews).
   */
  public void setPaintSurface(boolean paintSurface) {
    if (this.paintSurface == paintSurface) return;
    this.paintSurface = paintSurface;
    setOpaque(!paintSurface);
    repaint();
  }

  public boolean isPaintSurface() {
    return paintSurface;
  }

  /** Callback for left clicks; argument is the target move number (1-based, along the active branch). */
  public void setOnMoveChosen(IntConsumer listener) {
    this.onMoveChosen = listener;
  }

  /** Host hook for mouse-wheel events over the chart (forwarded to Input so undo/redo still works). */
  public void setOnWheel(Consumer<MouseWheelEvent> listener) {
    this.onWheel = listener;
  }

  public int getHoverMove() {
    return hoverMove;
  }

  // ---------------------------------------------------------------- geometry

  private static final class Geometry {
    int width;
    int height;
    boolean compact;
    int pad;
    int stripTop;
    int stripH;
    int plotX;
    int plotY;
    int plotW;
    int plotH;
    int bottom;
    int plotRight;
    int plotBottom;
  }

  private Geometry geometry(int w, int h) {
    DataMetrics m = theme.metrics;
    Geometry g = new Geometry();
    g.width = w;
    g.height = h;
    g.compact = w < m.px(360) || h < m.px(112);
    g.pad = m.px(g.compact ? 8 : 10);
    g.stripTop = m.px(3);
    g.stripH = m.px(g.compact ? 17 : 19);
    g.plotX = m.px(g.compact ? 26 : 32);
    g.plotY = g.stripTop + g.stripH + m.px(g.compact ? 3 : 5);
    g.bottom = m.px(g.compact ? 12 : 14);
    g.plotW = Math.max(0, w - g.plotX - m.px(g.compact ? 6 : 10));
    g.plotH = Math.max(0, h - g.plotY - g.bottom);
    g.plotRight = g.plotX + g.plotW;
    g.plotBottom = g.plotY + g.plotH;
    return g;
  }

  private double xForMove(int moveNumber, Geometry g, WinrateChartModel md) {
    if (moveNumber <= 0) return g.plotX;
    int denom = Math.max(1, md.maxIndex);
    double t = (moveNumber - 1) / (double) denom;
    if (t < 0) t = 0;
    if (t > 1) t = 1;
    return g.plotX + t * g.plotW;
  }

  private double yForWinrate(double winrate, Geometry g) {
    double p = DataPainting.clamp(winrate, 0, 100) / 100.0;
    return g.plotY + (1.0 - p) * g.plotH;
  }

  private double yForLead(double lead, Geometry g, WinrateChartModel md) {
    double max = md.maxLead > 0 ? md.maxLead : 1.0;
    double v = DataPainting.clamp(lead, -max, max) / max;
    return g.plotY + g.plotH / 2.0 - v * g.plotH / 2.0;
  }

  /** Public hit-test: move number (1..lastMoveNumber) for a component-local point, or -1. */
  public int moveNumberAt(int x, int y) {
    return moveAt(x, y);
  }

  /** Move number under an x coordinate, or -1 when outside the plotted range. */
  private int moveAt(int x, int y) {
    WinrateChartModel md = model;
    if (md == null || md.state != DataState.READY || md.lastMoveNumber <= 0) return -1;
    if (y < 0 || y > getHeight() || getWidth() <= 0) return -1;
    Geometry g = geometry(getWidth(), getHeight());
    if (g.plotW <= 0 || g.plotH <= 0) return -1;
    if (x < g.plotX - 4 || x > g.plotRight + 4) return -1;
    int m = (int) Math.round((x - g.plotX) * (double) md.maxIndex / g.plotW) + 1;
    if (m < 1) m = 1;
    if (m > md.lastMoveNumber) return -1;
    return m;
  }

  // ---------------------------------------------------------------- mouse

  @Override
  public void mouseMoved(MouseEvent e) {
    WinrateChartModel md = model;
    int next = -1;
    if (md != null && md.hoverEnabled && md.hasData()) {
      next = moveAt(e.getX(), e.getY());
    }
    if (next != hoverMove) {
      hoverMove = next;
      setHandCursor(hoverMove >= 0);
      repaint();
    } else if (next < 0) {
      setHandCursor(false);
    }
  }

  @Override
  public void mouseExited(MouseEvent e) {
    if (hoverMove != -1) {
      hoverMove = -1;
      setHandCursor(false);
      repaint();
    }
  }

  @Override
  public void mouseClicked(MouseEvent e) {
    boolean left = SwingUtilities.isLeftMouseButton(e) || e.getButton() == MouseEvent.BUTTON1;
    if (!left) return;
    // Old chart clicks navigated even when hover readout was disabled by mode/config.
    int m = moveAt(e.getX(), e.getY());
    if (m >= 1 && onMoveChosen != null) onMoveChosen.accept(m);
  }

  @Override
  public void mouseWheelMoved(MouseWheelEvent e) {
    if (onWheel != null) onWheel.accept(e);
  }

  @Override
  public void mousePressed(MouseEvent e) {}

  @Override
  public void mouseReleased(MouseEvent e) {}

  @Override
  public void mouseEntered(MouseEvent e) {}

  @Override
  public void mouseDragged(MouseEvent e) {}

  private void setHandCursor(boolean hand) {
    try {
      setCursor(
          Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    } catch (Throwable ignored) {
    }
  }

  // ---------------------------------------------------------------- painting

  @Override
  protected void paintComponent(Graphics g0) {
    int w = getWidth();
    int h = getHeight();
    if (w <= 0 || h <= 0) return;
    Graphics2D g = DataPainting.prepare(g0);
    try {
      DataPalette p = theme.palette;
      DataMetrics m = theme.metrics;
      if (paintSurface) {
        DataPainting.fillRound(g, 0, 0, w, h, m.px(12), p.bgSurface);
        DataPainting.strokeRound(g, 0, 0, w - 1, h - 1, m.px(12), p.hairline, 1f);
      } else {
        g.setColor(p.embeddedInk);
        g.fillRect(0, 0, w, h);
      }

      Graphics2D gc = (Graphics2D) g.create();
      try {
        if (paintSurface) {
          gc.clip(new RoundRectangle2D.Float(1, 1, Math.max(0, w - 2), Math.max(0, h - 2), m.px(24), m.px(24)));
        } else {
          gc.clipRect(0, 0, w, h);
        }
        WinrateChartModel md = model == null ? WinrateChartModel.empty(DataState.NO_DATA) : model;
        Geometry G = geometry(w, h);
        if (G.plotW < m.px(60) || G.plotH < m.px(22)) {
          paintCentered(gc, strings.chartTooSmall, DataFonts.regular(m.fontPx(10)), p.textTertiary, w / 2, h / 2, w - 12);
          return;
        }
        boolean dataState = md.hasData();
        paintPlotFrame(gc, G, md, p, dataState);
        if (dataState) {
          paintSeries(gc, G, md, p);
          paintCurrent(gc, G, md, p);
          paintHover(gc, G, md, p);
          paintReadout(gc, G, md, p);
        } else {
          paintEmptyState(gc, G, md, p);
        }
      } finally {
        gc.dispose();
      }
    } finally {
      g.dispose();
    }
  }

  private void paintPlotFrame(Graphics2D g, Geometry G, WinrateChartModel md, DataPalette p, boolean dataState) {
    DataMetrics m = theme.metrics;
    Font tickFont = DataFonts.regular(m.fontPx(9));
    Color tickColor = p.textTertiary;

    // Horizontal grid: 25/50/75 (only when there is room), with a stronger 50 % baseline.
    if (G.plotH >= m.px(64)) {
      Color faint = DataPainting.withAlpha(tickColor, dataState ? 46 : 28);
      int y75 = Math.round((float) yForWinrate(75, G));
      int y25 = Math.round((float) yForWinrate(25, G));
      DataPainting.hairline(g, G.plotX, y75, G.plotRight, y75, faint);
      DataPainting.hairline(g, G.plotX, y25, G.plotRight, y25, faint);
    }
    int y50 = Math.round((float) yForWinrate(50, G));
    DataPainting.hairline(
        g, G.plotX, y50, G.plotRight, y50, DataPainting.withAlpha(tickColor, dataState ? 105 : 70));

    // Y labels 100 / 50 / 0.
    FontMetrics fm = g.getFontMetrics(tickFont);
    int labelRight = G.plotX - m.px(5);
    DataPainting.textRight(g, "100", tickFont, tickColor, labelRight, G.plotY + fm.getAscent() - m.px(1));
    int midBase = y50 + (fm.getAscent() - fm.getDescent()) / 2;
    DataPainting.textRight(g, "50", tickFont, tickColor, labelRight, midBase);
    DataPainting.textRight(g, "0", tickFont, tickColor, labelRight, G.plotBottom + m.px(1));

    // X axis baseline + tick labels (round steps chosen to keep ~58 px spacing).
    DataPainting.hairline(g, G.plotX, G.plotBottom, G.plotRight, G.plotBottom, DataPainting.withAlpha(tickColor, 90));
    int last = md.lastMoveNumber;
    if (last > 0) {
      int target = Math.max(2, G.plotW / m.px(58));
      int rawStep = Math.max(1, (int) Math.ceil(last / (double) target));
      int step = niceStep(rawStep);
      int baseline = G.plotBottom + m.px(2) + fm.getAscent();
      int lastLabelRight = Integer.MIN_VALUE;
      for (int move = step; move <= last; move += step) {
        int cx = (int) Math.round(xForMove(move, G, md));
        String label = String.valueOf(move);
        int tw = g.getFontMetrics(tickFont).stringWidth(label);
        int lx = cx - tw / 2;
        if (lx < G.plotX) lx = G.plotX;
        if (lx + tw > G.plotRight) lx = G.plotRight - tw;
        if (lx < lastLabelRight + m.px(4)) continue;
        DataPainting.text(g, label, tickFont, tickColor, lx, baseline);
        lastLabelRight = lx + tw;
      }
    }
    // Current move number always gets a bottom tick label (accent) if it is not on a tick.
    if (dataState && md.currentMove > 0 && md.currentMove <= last) {
      // The readout strip shows the current move; a small accent tick under the plot adds position.
      int cx = (int) Math.round(xForMove(md.currentMove, G, md));
      g.setColor(DataPainting.withAlpha(p.accent, 210));
      g.fillRect(cx, G.plotBottom, 1, m.px(3));
    }
  }

  private static int niceStep(int raw) {
    int[] steps = {1, 2, 5, 10, 20, 25, 50, 100, 200, 250, 500, 1000, 2000, 5000, 10000};
    for (int s : steps) if (raw <= s) return s;
    return raw;
  }

  private void paintSeries(Graphics2D g, Geometry G, WinrateChartModel md, DataPalette p) {
    List<WinrateChartPoint> pts = md.points;
    if (pts == null || pts.isEmpty()) return;
    Color jade = md.winrateColor != null ? md.winrateColor : p.seriesWinrate;
    Color amber = md.leadColor != null ? md.leadColor : p.seriesLead;
    Color missed = DataPainting.withAlpha(p.seriesMissed, 170);

    Graphics2D pc = (Graphics2D) g.create();
    try {
      pc.clipRect(G.plotX - 1, G.plotY - 1, G.plotW + 2, G.plotH + 2);

      int firstAnalyzed = -1;
      for (int i = 0; i < pts.size(); i++) {
        WinrateChartPoint pt = pts.get(i);
        if (pt.analyzed && DataFormatting.finite(pt.blackWinrate)) {
          firstAnalyzed = i;
          break;
        }
      }

      // Winrate: soft area + jade line (dotted neutral for unanalyzed stretches).
      if (md.showWinrateLine && firstAnalyzed >= 0) {
        Path2D.Float area = new Path2D.Float();
        double firstX = xForMove(pts.get(firstAnalyzed).moveNumber, G, md);
        area.moveTo(firstX, G.plotBottom);
        double lastX = firstX;
        for (int i = firstAnalyzed; i < pts.size(); i++) {
          WinrateChartPoint pt = pts.get(i);
          if (!DataFormatting.finite(pt.blackWinrate)) continue;
          lastX = xForMove(pt.moveNumber, G, md);
          area.lineTo(lastX, yForWinrate(pt.blackWinrate, G));
        }
        area.lineTo(lastX, G.plotBottom);
        area.closePath();
        pc.setPaint(
            new GradientPaint(
                0, G.plotY, DataPainting.withAlpha(jade, 62), 0, G.plotBottom, DataPainting.withAlpha(jade, 4)));
        pc.fill(area);

        Stroke old = pc.getStroke();
        BasicStroke solid = new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        BasicStroke dotted =
            new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[] {0.5f, 3.2f}, 0f);
        for (int i = firstAnalyzed; i < pts.size() - 1; i++) {
          WinrateChartPoint a = pts.get(i);
          WinrateChartPoint b = pts.get(i + 1);
          if (!DataFormatting.finite(a.blackWinrate) || !DataFormatting.finite(b.blackWinrate)) continue;
          boolean analyzedSeg = a.analyzed && b.analyzed;
          pc.setColor(analyzedSeg ? jade : missed);
          pc.setStroke(analyzedSeg ? solid : dotted);
          pc.drawLine(
              (int) Math.round(xForMove(a.moveNumber, G, md)), (int) Math.round(yForWinrate(a.blackWinrate, G)),
              (int) Math.round(xForMove(b.moveNumber, G, md)), (int) Math.round(yForWinrate(b.blackWinrate, G)));
        }
        pc.setStroke(old);
      }

      // Lead: amber, thinner, zero-centred; only over analyzed stretches with finite score data.
      if (md.showLeadLine && md.hasLead) {
        Stroke old = pc.getStroke();
        pc.setColor(DataPainting.withAlpha(amber, 235));
        pc.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < pts.size() - 1; i++) {
          WinrateChartPoint a = pts.get(i);
          WinrateChartPoint b = pts.get(i + 1);
          if (!a.analyzed || !b.analyzed) continue;
          if (!DataFormatting.finite(a.blackLead) || !DataFormatting.finite(b.blackLead)) continue;
          pc.drawLine(
              (int) Math.round(xForMove(a.moveNumber, G, md)), (int) Math.round(yForLead(a.blackLead, G, md)),
              (int) Math.round(xForMove(b.moveNumber, G, md)), (int) Math.round(yForLead(b.blackLead, G, md)));
        }
        pc.setStroke(old);
      }
    } finally {
      pc.dispose();
    }
  }

  private void paintCurrent(Graphics2D g, Geometry G, WinrateChartModel md, DataPalette p) {
    int cur = md.currentMove;
    if (cur < 0 || cur > md.lastMoveNumber) return;
    double xd = xForMove(cur, G, md);
    int x = (int) Math.round(xd);
    int pad = theme.metrics.px(2);
    // Soft accent band + hairline marker so the current move reads without covering the curve.
    g.setColor(DataPainting.withAlpha(p.accent, 18));
    g.fillRect(x - pad, G.plotY, pad * 2 + 1, G.plotH);
    g.setColor(DataPainting.withAlpha(p.accent, 190));
    DataPainting.fillRect(g, x, G.plotY, 1, G.plotH);

    WinrateChartPoint pt = md.pointAt(cur);
    if (pt != null && md.showWinrateLine && DataFormatting.finite(pt.blackWinrate)) {
      int cy = (int) Math.round(yForWinrate(pt.blackWinrate, G));
      if (pt.analyzed) {
        DataPainting.fillCircle(g, x, cy, theme.metrics.px(4) + 1, p.embeddedInk);
        DataPainting.fillCircle(g, x, cy, theme.metrics.px(3) + 1, p.accent);
      } else {
        DataPainting.strokeCircle(g, x, cy, theme.metrics.px(4), DataPainting.withAlpha(p.accent, 220), 1.5f);
      }
    }
  }

  private void paintHover(Graphics2D g, Geometry G, WinrateChartModel md, DataPalette p) {
    int hov = hoverMove;
    if (hov < 1 || hov > md.lastMoveNumber || !md.hoverEnabled || !md.hasData()) return;
    int x = (int) Math.round(xForMove(hov, G, md));
    DataPainting.hairline(g, x, G.plotY, x, G.plotBottom, DataPainting.withAlpha(p.textSecondary, 140));
    WinrateChartPoint pt = md.pointAt(hov);
    if (pt == null) return;
    DataMetrics m = theme.metrics;
    if (md.showWinrateLine && DataFormatting.finite(pt.blackWinrate)) {
      int cy = (int) Math.round(yForWinrate(pt.blackWinrate, G));
      DataPainting.fillCircle(g, x, cy, m.px(5), p.embeddedInk);
      DataPainting.fillCircle(g, x, cy, m.px(3) + 1, p.accent);
    }
    if (md.showLeadLine && md.hasLead && pt.analyzed && DataFormatting.finite(pt.blackLead)) {
      int sy = (int) Math.round(yForLead(pt.blackLead, G, md));
      DataPainting.fillCircle(g, x, sy, m.px(3) + 1, p.lead);
    }
  }

  private void paintReadout(Graphics2D g, Geometry G, WinrateChartModel md, DataPalette p) {
    DataMetrics m = theme.metrics;
    boolean compact = G.compact;
    Font legendFont = DataFonts.regular(m.fontPx(compact ? 9 : 9.5));
    Font readoutFont = DataFonts.regular(m.fontPx(compact ? 9.5 : 10));
    int baseline = DataPainting.centeredBaseline(g, readoutFont, G.stripTop, G.stripH);
    int cy = G.stripTop + G.stripH / 2;

    int shown = (hoverMove >= 1 && hoverMove <= md.lastMoveNumber) ? hoverMove : md.currentMove;
    String readout = readoutText(md, shown);

    // Legend: jade swatch + "Black winrate", amber swatch + "Lead".
    boolean wantJade = md.showWinrateLine;
    boolean wantAmber = md.showLeadLine && md.hasLead;
    int legendW = 0;
    int sw = m.px(10);
    int gap = m.px(4);
    int groupGap = m.px(9);
    if (wantJade) {
      legendW += sw + gap + g.getFontMetrics(legendFont).stringWidth(strings.chartWinrateLegend);
    }
    if (wantAmber) {
      if (legendW > 0) legendW += groupGap;
      legendW += sw + gap + g.getFontMetrics(legendFont).stringWidth(strings.chartLeadLegend);
    }
    int readoutW = DataPainting.textWidth(g, readout, readoutFont);
    int maxReadoutW = G.width - G.pad * 2;
    boolean showLegend = legendW > 0 && G.pad * 2 + legendW + m.px(10) + readoutW <= G.width;
    if (!showLegend && wantJade && wantAmber) {
      // Try swatch-only legend for tight widths.
      int swatchOnly = sw + groupGap + sw;
      if (G.pad * 2 + swatchOnly + m.px(8) + readoutW <= G.width) {
        int x = G.pad;
        g.setColor(md.winrateColor != null ? md.winrateColor : p.seriesWinrate);
        g.fillRoundRect(x, cy - 1, sw, 2, 2, 2);
        x += sw + groupGap;
        g.setColor(md.leadColor != null ? md.leadColor : p.seriesLead);
        g.fillRoundRect(x, cy - 1, sw, 2, 2, 2);
        maxReadoutW = G.width - G.pad * 2 - swatchOnly - m.px(8);
      }
    } else if (showLegend) {
      int x = G.pad;
      if (wantJade) {
        g.setColor(md.winrateColor != null ? md.winrateColor : p.seriesWinrate);
        g.fillRoundRect(x, cy - 1, sw, 2, 2, 2);
        x += sw + gap;
        x += DataPainting.text(g, strings.chartWinrateLegend, legendFont, p.textSecondary, x, baseline);
        if (wantAmber) x += groupGap;
      }
      if (wantAmber) {
        g.setColor(md.leadColor != null ? md.leadColor : p.seriesLead);
        g.fillRoundRect(x, cy - 1, sw, 2, 2, 2);
        x += sw + gap;
        DataPainting.text(g, strings.chartLeadLegend, legendFont, p.textSecondary, x, baseline);
      }
      maxReadoutW = G.width - G.pad * 2 - legendW - m.px(10);
    }
    if (maxReadoutW < m.px(40)) maxReadoutW = G.width - G.pad * 2;
    if (readoutW > maxReadoutW) {
      // Drop to a numeric readout before ellipsizing: move + winrate + lead without long labels.
      String compactReadout = compactReadout(md, shown);
      if (DataPainting.textWidth(g, compactReadout, readoutFont) <= maxReadoutW) {
        readout = compactReadout;
        readoutW = DataPainting.textWidth(g, readout, readoutFont);
      }
    }
    Color textColor = hoverMove >= 1 ? p.textPrimary : p.textSecondary;
    DataPainting.textRightEllipsized(
        g, readout, readoutFont, textColor, G.width - G.pad, baseline, maxReadoutW);
  }

  private String moveLabel(int move) {
    StringBuilder sb = new StringBuilder();
    sb.append(strings.movePrefix == null ? "Move" : strings.movePrefix).append(' ').append(move);
    if (strings.moveSuffix != null) sb.append(strings.moveSuffix);
    return sb.toString();
  }

  private String readoutText(WinrateChartModel md, int shown) {
    String ml = moveLabel(shown);
    WinrateChartPoint pt = md.pointAt(shown);
    if (pt == null) return ml;
    if (!pt.analyzed) return ml + " \u00b7 " + strings.chartUnanalyzed;
    StringBuilder sb = new StringBuilder(ml);
    if (DataFormatting.finite(pt.blackWinrate)) {
      sb.append(" \u00b7 ").append(DataFormatting.oneDecimal(pt.blackWinrate)).append(strings.percentUnit);
    }
    if (md.showLeadLine && md.hasLead && DataFormatting.finite(pt.blackLead)) {
      sb.append(" \u00b7 ").append(DataFormatting.signed(pt.blackLead, 1)).append(' ').append(strings.pointsUnit);
    }
    return sb.toString();
  }

  private String compactReadout(WinrateChartModel md, int shown) {
    WinrateChartPoint pt = md.pointAt(shown);
    if (pt == null) return String.valueOf(shown);
    if (!pt.analyzed) return shown + " \u00b7 " + strings.chartUnanalyzed;
    StringBuilder sb = new StringBuilder();
    sb.append(shown).append(" \u00b7 ").append(DataFormatting.oneDecimal(pt.blackWinrate)).append(strings.percentUnit);
    if (md.showLeadLine && md.hasLead && DataFormatting.finite(pt.blackLead)) {
      sb.append(" \u00b7 ").append(DataFormatting.signed(pt.blackLead, 1)).append(' ').append(strings.pointsUnit);
    }
    return sb.toString();
  }

  private void paintEmptyState(Graphics2D g, Geometry G, WinrateChartModel md, DataPalette p) {
    DataMetrics m = theme.metrics;
    String title;
    String hint = null;
    switch (md.state) {
      case PLAY_MODE:
        title = strings.chartPlayMode;
        hint = strings.chartPlayModeHint;
        break;
      case ANALYZING:
        title = strings.chartAnalyzing;
        break;
      case NO_ENGINE:
        title = strings.chartNoEngine;
        hint = strings.chartNoEngineHint;
        break;
      case ERROR:
        title = strings.chartError;
        hint = md.errorDetail;
        break;
      case NO_DATA:
      default:
        title = strings.chartNoData;
        break;
    }
    Font titleFont = DataFonts.bold(m.fontPx(md.state == DataState.PLAY_MODE ? 12 : 11.5));
    Font hintFont = DataFonts.regular(m.fontPx(9.5));
    int cx = G.plotX + G.plotW / 2;
    int titleBase = G.plotY + G.plotH / 2;
    if (hint != null && !hint.isEmpty()) titleBase -= m.px(7);
    paintCentered(g, title, titleFont, p.textSecondary, cx, titleBase, G.plotW - m.px(8));
    if (hint != null && !hint.isEmpty()) {
      paintCentered(g, hint, hintFont, p.textTertiary, cx, titleBase + m.px(15), G.plotW - m.px(8));
    }
  }

  private void paintCentered(Graphics2D g, String text, Font f, Color c, int cx, int baseline, int maxW) {
    if (text == null || text.isEmpty() || maxW <= 0) return;
    String out = DataPainting.ellipsize(g, text, f, maxW);
    int tw = DataPainting.textWidth(g, out, f);
    DataPainting.text(g, out, f, c, cx - tw / 2, baseline);
  }
}
