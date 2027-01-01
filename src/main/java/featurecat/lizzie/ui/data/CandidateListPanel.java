package featurecat.lizzie.ui.data;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;

/**
 * Jade Ink candidate list: custom-painted two-line candidate cards
 * (docs/team/data-ux-spec.md §5). Replaces the old {@code JTable} candidate list.
 *
 * <p>Host integration surface:
 *
 * <ul>
 *   <li>{@link #setModel(CandidateListModel)} — immutable snapshot, built off the painting path;
 *   <li>{@link #setSelectedCoord(String)} — selection remains host state
 *       ({@code Lizzie.frame.suggestionclick} etc.);
 *   <li>{@link #setOnCandidateClicked(IntConsumer)} / {@link #setOnCandidateRightClicked(IntConsumer)}
 *       — mouse callbacks by row index, plus optional rich {@link Consumer} variants;
 *   <li>{@link #setTheme(DataTheme)}, {@link #setStrings(DataStrings)}, {@link #setShowHeader(boolean)}.
 * </ul>
 *
 * <p>By default a left click toggles the internal selection and then invokes the callback; the host
 * may call {@code setSelectedCoord} again with the authoritative value (or disable auto-select).
 */
public final class CandidateListPanel extends JComponent
    implements Scrollable, MouseListener, MouseMotionListener {

  private DataTheme theme = DataTheme.dark();
  private DataStrings strings = DataStrings.english();
  private CandidateListModel model = CandidateListModel.empty(DataState.NO_DATA, 0, true);
  private String selectedCoord;
  private int hoverIndex = -1;
  private boolean showHeader = true;
  private boolean paintSurface = true;
  private boolean autoSelectOnClick = true;

  private Consumer<CandidateView> onActivate;
  private Consumer<CandidateView> onSecondary;
  private IntConsumer onCandidateClicked;
  private IntConsumer onCandidateRightClicked;
  private IntConsumer onCandidateHovered;

  public CandidateListPanel() {
    setOpaque(false);
    setFocusable(false);
    addMouseListener(this);
    addMouseMotionListener(this);
    if (!GraphicsEnvironment.isHeadless()) {
      ToolTipManager.sharedInstance().registerComponent(this);
    }
  }

  public CandidateListPanel(DataTheme theme) {
    this();
    setTheme(theme);
  }

  // ---------------------------------------------------------------- configuration

  public void setTheme(DataTheme theme) {
    if (theme == null) throw new IllegalArgumentException("theme == null");
    this.theme = theme;
    revalidate();
    repaint();
  }

  public DataTheme getTheme() {
    return theme;
  }

  public void setStrings(DataStrings strings) {
    this.strings = strings == null ? DataStrings.english() : strings;
    revalidate();
    repaint();
  }

  public DataStrings getStrings() {
    return strings;
  }

  public void setModel(CandidateListModel model) {
    this.model = model == null ? CandidateListModel.empty(DataState.NO_DATA, 0, true) : model;
    if (model == null || model.state != DataState.READY || hoverIndex >= model.rows.size()) {
      hoverIndex = -1;
    }
    revalidate();
    repaint();
  }

  public CandidateListModel getModel() {
    return model;
  }

  public void setSelectedCoord(String coord) {
    String next = coord == null ? null : coord.trim();
    if (next != null && next.isEmpty()) next = null;
    if (next == null ? selectedCoord == null : sameCoordName(next, selectedCoord)) return;
    selectedCoord = next;
    repaint();
  }

  public String getSelectedCoord() {
    return selectedCoord;
  }

  public void setShowHeader(boolean showHeader) {
    if (this.showHeader == showHeader) return;
    this.showHeader = showHeader;
    revalidate();
    repaint();
  }

  public boolean isShowHeader() {
    return showHeader;
  }

  /**
   * Embedded mode for the Studio workbench: the shell paints the rounded ink card and its heading,
   * so the panel becomes opaque with a matching solid ink fill and skips its own card surface/header
   * (call {@link #setShowHeader(boolean) setShowHeader(false)} too). Default is {@code true}.
   */
  public void setPaintSurface(boolean paintSurface) {
    if (this.paintSurface == paintSurface) return;
    this.paintSurface = paintSurface;
    setOpaque(!paintSurface);
    revalidate();
    repaint();
  }

  public boolean isPaintSurface() {
    return paintSurface;
  }

  public void setAutoSelectOnClick(boolean autoSelectOnClick) {
    this.autoSelectOnClick = autoSelectOnClick;
  }

  public void setOnCandidateClicked(IntConsumer listener) {
    this.onCandidateClicked = listener;
  }

  public void setOnCandidateRightClicked(IntConsumer listener) {
    this.onCandidateRightClicked = listener;
  }

  public void setOnCandidateHovered(IntConsumer listener) {
    this.onCandidateHovered = listener;
  }

  public void setOnActivate(Consumer<CandidateView> listener) {
    this.onActivate = listener;
  }

  public void setOnSecondary(Consumer<CandidateView> listener) {
    this.onSecondary = listener;
  }

  /** Row index at a component-local y, or -1. */
  public int rowIndexAt(int y) {
    if (model.state != DataState.READY || model.rows.isEmpty()) return -1;
    int w = getWidth();
    int top = bodyTop(w);
    if (y < top) return -1;
    int rowH = rowHeightFor(w);
    if (rowH <= 0) return -1;
    int idx = (y - top) / rowH;
    return idx >= 0 && idx < model.rows.size() ? idx : -1;
  }

  // ---------------------------------------------------------------- layout helpers

  private boolean isCompact(int w) {
    return w < theme.metrics.px(300);
  }

  private boolean isWide(int w) {
    return w >= theme.metrics.px(460);
  }

  private int rowHeightFor(int w) {
    if (isCompact(w)) return theme.metrics.px(38);
    if (isWide(w)) return theme.metrics.px(50);
    return theme.metrics.px(46);
  }

  private int headerHeightFor(int w) {
    if (isCompact(w)) return theme.metrics.px(28);
    if (isWide(w)) return theme.metrics.px(36);
    return theme.metrics.px(32);
  }

  private int staleHeight() {
    return theme.metrics.px(22);
  }

  private int stateBodyHeight() {
    return theme.metrics.px(190);
  }

  private boolean staleActive() {
    return model.stale && model.state == DataState.READY && !model.rows.isEmpty();
  }

  private int bodyTop(int w) {
    int y = showHeader ? headerHeightFor(w) : 0;
    if (staleActive()) y += staleHeight();
    return y;
  }

  /** Height this component wants at the given width. */
  public int preferredHeight(int width) {
    int w = Math.max(width, 120);
    int h = showHeader ? headerHeightFor(w) : 0;
    if (model.state != DataState.READY || model.rows.isEmpty()) {
      return h + stateBodyHeight();
    }
    if (staleActive()) h += staleHeight();
    h += model.rows.size() * rowHeightFor(w) + theme.metrics.px(4);
    return h;
  }

  /** Width of the viewport (or the component itself) so preferred height is right on first layout. */
  private int effectiveWidth() {
    int w = getWidth();
    if (w <= 0 && getParent() != null) w = getParent().getWidth();
    if (w <= 0) w = theme.metrics.px(340);
    return w;
  }

  @Override
  public Dimension getPreferredSize() {
    int w = effectiveWidth();
    return new Dimension(w, preferredHeight(w));
  }

  @Override
  public Dimension getPreferredScrollableViewportSize() {
    int w = theme.metrics.px(340);
    return new Dimension(w, preferredHeight(w));
  }

  @Override
  public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
    return rowHeightFor(effectiveWidth());
  }

  @Override
  public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
    int h = visibleRect == null ? 0 : visibleRect.height;
    return Math.max(rowHeightFor(effectiveWidth()), h - rowHeightFor(effectiveWidth()));
  }

  @Override
  public boolean getScrollableTracksViewportWidth() {
    return true;
  }

  @Override
  public boolean getScrollableTracksViewportHeight() {
    return false;
  }

  // ---------------------------------------------------------------- mouse

  @Override
  public void mouseClicked(MouseEvent e) {
    int idx = rowIndexAt(e.getY());
    if (idx < 0) return;
    CandidateView v = model.rows.get(idx);
    // Check both the legacy modifier mask helper and the event's button id: on some native
    // right-click events the modifier bits do not carry BUTTON3_MASK even though getButton() == 3,
    // which previously made a real right click fall through to the left-click "select" branch.
    boolean rightButton =
        SwingUtilities.isRightMouseButton(e) || e.getButton() == MouseEvent.BUTTON3;
    boolean leftButton =
        SwingUtilities.isLeftMouseButton(e) || e.getButton() == MouseEvent.BUTTON1;
    if (rightButton) {
      if (autoSelectOnClick) toggleSelection(v);
      if (onSecondary != null) onSecondary.accept(v);
      if (onCandidateRightClicked != null) onCandidateRightClicked.accept(idx);
    } else if (leftButton) {
      if (autoSelectOnClick) toggleSelection(v);
      if (onActivate != null) onActivate.accept(v);
      if (onCandidateClicked != null) onCandidateClicked.accept(idx);
    }
  }

  private void toggleSelection(CandidateView v) {
    selectedCoord = sameCoordName(selectedCoord, v.coord) ? null : v.coord;
    repaint();
  }

  @Override
  public void mousePressed(MouseEvent e) {}

  @Override
  public void mouseReleased(MouseEvent e) {}

  @Override
  public void mouseEntered(MouseEvent e) {}

  @Override
  public void mouseExited(MouseEvent e) {
    if (hoverIndex != -1) {
      hoverIndex = -1;
      setHandCursor(false);
      repaint();
      if (onCandidateHovered != null) onCandidateHovered.accept(-1);
    }
  }

  @Override
  public void mouseMoved(MouseEvent e) {
    int idx = rowIndexAt(e.getY());
    if (idx == hoverIndex) return;
    hoverIndex = idx;
    setHandCursor(idx >= 0);
    repaint();
    if (onCandidateHovered != null) onCandidateHovered.accept(idx);
  }

  @Override
  public void mouseDragged(MouseEvent e) {}

  private void setHandCursor(boolean hand) {
    try {
      setCursor(
          java.awt.Cursor.getPredefinedCursor(
              hand ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
    } catch (Throwable ignored) {
      // Headless or restricted environments: cursor is cosmetic only.
    }
  }

  @Override
  public String getToolTipText(MouseEvent e) {
    int idx = rowIndexAt(e.getY());
    if (idx < 0) return null;
    CandidateView v = model.rows.get(idx);
    StringBuilder sb = new StringBuilder(v.coord);
    if (v.played) sb.append("  [").append(strings.playedBadge).append(']');
    if (v.best) sb.append("  [").append(strings.bestBadge).append(']');
    if (!v.pv.isEmpty()) sb.append("  ").append(DataFormatting.pvText(v.pv, 40));
    return sb.toString();
  }

  // ---------------------------------------------------------------- painting

  private static final class Layout {
    int width;
    boolean compact;
    boolean wide;
    int pad;
    int headerH;
    int rowH;
    int rankRight;
    int stoneCx;
    int stoneR;
    int stoneCy;
    int coordX;
    int line1Base;
    int line2Base;
    int winrateRight;
    int unitX;
    int decimalX;
    int winrateBlockLeft;
    int badgeH;
    int badgePad;
    int badgeRadius;
    int badgeGap;
    int badgeTextGap;
    Font fTitle;
    Font fOverline;
    Font fRank;
    Font fRankBold;
    Font fCoord;
    Font fWinrate;
    Font fUnit;
    Font fPv;
    Font fMeta;
    Font fLead;
    Font fBadge;
    Font fDelta;
    Font fStateTitle;
    Font fStateBody;
  }

  private Layout buildLayout(Graphics2D g, int w) {
    DataMetrics m = theme.metrics;
    Layout L = new Layout();
    L.width = w;
    L.compact = isCompact(w);
    L.wide = isWide(w);
    L.pad = m.px(L.compact ? 8 : (L.wide ? 16 : 12));
    L.headerH = headerHeightFor(w);
    L.rowH = rowHeightFor(w);
    L.fTitle = DataFonts.bold(m.fontPx(12.5));
    L.fOverline = DataFonts.bold(m.fontPx(9.5));
    L.fRank = DataFonts.regular(m.fontPx(10.5));
    L.fRankBold = DataFonts.bold(m.fontPx(10.5));
    L.fCoord = DataFonts.bold(m.fontPx(L.compact ? 13 : 15));
    L.fWinrate = DataFonts.bold(m.fontPx(L.compact ? 13 : 15));
    L.fUnit = DataFonts.regular(m.fontPx(10.5));
    L.fPv = DataFonts.regular(m.fontPx(11));
    L.fMeta = DataFonts.regular(m.fontPx(10.5));
    L.fLead = DataFonts.bold(m.fontPx(10.5));
    L.fBadge = DataFonts.bold(m.fontPx(9));
    L.fDelta = DataFonts.bold(m.fontPx(10.5));
    L.fStateTitle = DataFonts.bold(m.fontPx(13));
    L.fStateBody = DataFonts.regular(m.fontPx(11));

    L.rankRight = L.pad + m.px(L.compact ? 14 : 18);
    L.stoneR = m.px(4);
    L.stoneCx = L.rankRight + m.px(L.compact ? 9 : 12);
    L.coordX = L.stoneCx + L.stoneR + m.px(L.compact ? 5 : 7);
    L.line1Base = m.px(L.wide ? 22 : (L.compact ? 16 : 20));
    L.line2Base = m.px(L.wide ? 40 : (L.compact ? 30 : 37));
    L.stoneCy = L.line1Base - m.px(5);

    FontMetrics fmUnit = g.getFontMetrics(L.fUnit);
    L.winrateRight = w - L.pad;
    L.unitX = L.winrateRight - fmUnit.stringWidth(strings.percentUnit);
    int fracW = DataPainting.fractionWidth(g, L.fWinrate, 1);
    L.decimalX = L.unitX - m.px(3) - fracW;
    L.winrateBlockLeft = L.decimalX - DataPainting.maxIntegerWidth(g, L.fWinrate, 3) - m.px(4);

    L.badgeH = m.px(16);
    L.badgePad = m.px(5);
    L.badgeRadius = m.px(4);
    L.badgeGap = m.px(4);
    L.badgeTextGap = m.px(8);
    return L;
  }

  @Override
  protected void paintComponent(Graphics g0) {
    int w = getWidth();
    int h = getHeight();
    if (w <= 0 || h <= 0) return;
    Graphics2D g = DataPainting.prepare(g0);
    try {
      DataPalette p = theme.palette;
      DataMetrics m = theme.metrics;

      // Card surface + hairline (standalone) or solid ink fill matching the Studio card (embedded).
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
          RoundRectangle2D.Float clip =
              new RoundRectangle2D.Float(1, 1, Math.max(0, w - 2), Math.max(0, h - 2), m.px(24), m.px(24));
          gc.clip(clip);
        } else {
          gc.clipRect(0, 0, w, h);
        }
        Layout L = buildLayout(gc, w);
        int y = 0;
        if (showHeader) {
          paintHeader(gc, L, p);
          y = L.headerH;
        }
        if (model.state != DataState.READY || model.rows.isEmpty()) {
          paintState(gc, L, p, y, h - y, model.state == DataState.READY ? DataState.NO_DATA : model.state);
          return;
        }
        if (staleActive()) {
          paintStaleStrip(gc, L, p, y);
          y += staleHeight();
        }
        gc.clipRect(0, y, w, Math.max(0, h - y));
        paintRows(gc, L, p, y, h);
      } finally {
        gc.dispose();
      }
    } finally {
      g.dispose();
    }
  }

  private void paintHeader(Graphics2D g, Layout L, DataPalette p) {
    DataMetrics m = theme.metrics;
    int baseline = DataPainting.centeredBaseline(g, L.fTitle, 0, L.headerH);
    int x = L.pad;
    int titleW = DataPainting.text(g, strings.candidatesTitle, L.fTitle, p.textPrimary, x, baseline);
    if (L.wide && strings.candidatesOverline != null && !strings.candidatesOverline.isEmpty()) {
      int ox = x + titleW + m.px(8);
      DataPainting.tracked(g, strings.candidatesOverline, L.fOverline, p.textTertiary, ox, baseline, m.px(0.35));
    }
    if (model.state == DataState.READY && !model.rows.isEmpty()) {
      String count = countText();
      int tw = DataPainting.textWidth(g, count, L.fMeta);
      int textX = L.width - L.pad - tw;
      int dotCx = textX - m.px(8);
      int dotCy = L.headerH / 2;
      DataPainting.fillCircle(
          g, dotCx, dotCy, Math.max(2, m.px(2.5)), model.stale ? p.stateWarning : p.stateSuccess);
      DataPainting.textRight(g, count, L.fMeta, p.textTertiary, L.width - L.pad, baseline);
    } else if (model.state == DataState.ANALYZING) {
      DataPainting.textRight(g, strings.stateAnalyzing, L.fMeta, p.textTertiary, L.width - L.pad, baseline);
    }
    DataPainting.hairline(g, L.pad, L.headerH - 1, L.width - L.pad, L.headerH - 1, p.hairline);
  }

  private String countText() {
    StringBuilder sb = new StringBuilder();
    sb.append(model.rows.size()).append(' ').append(strings.movesUnit);
    if (model.totalVisits > 0) {
      sb.append(" \u00b7 ").append(DataFormatting.playouts(model.totalVisits)).append(' ').append(strings.visitsUnit);
    }
    return sb.toString();
  }

  private void paintStaleStrip(Graphics2D g, Layout L, DataPalette p, int top) {
    DataMetrics m = theme.metrics;
    int h = staleHeight();
    DataPainting.fillRound(g, 0, top, L.width, h, 0, DataPainting.withAlpha(p.stateWarning, 18));
    DataPainting.clock(g, L.pad + m.px(5), top + h / 2, m.px(4.5), p.stateWarning);
    int baseline = DataPainting.centeredBaseline(g, L.fMeta, top, h);
    DataPainting.textEllipsized(
        g, strings.stale, L.fMeta, p.stateWarning, L.pad + m.px(14), baseline, L.width - L.pad * 2 - m.px(14));
    DataPainting.hairline(g, 0, top + h - 1, L.width, top + h - 1, p.hairline);
  }

  private void paintRows(Graphics2D g, Layout L, DataPalette p, int top, int bottom) {
    List<CandidateView> rows = model.rows;
    for (int i = 0; i < rows.size(); i++) {
      int rowTop = top + i * L.rowH;
      if (rowTop >= bottom) break;
      paintRow(g, L, p, rows.get(i), i, rowTop);
    }
  }

  private void paintRow(Graphics2D g, Layout L, DataPalette p, CandidateView v, int index, int rowTop) {
    DataMetrics m = theme.metrics;
    int rowH = L.rowH;
    int rx = m.px(4);
    int rw = L.width - rx * 2;
    int ry = rowTop + 1;
    int rh = rowH - 2;
    boolean selected = selectedCoord != null && sameCoordName(selectedCoord, v.coord);
    boolean hover = index == hoverIndex;
    int line1 = rowTop + L.line1Base;
    int line2 = rowTop + L.line2Base;

    // Subtle verdict wash for severe played rows only.
    if (v.played && v.verdict >= 3) {
      DataPainting.fillRound(g, rx, ry, rw, rh, m.px(8), Verdicts.wash(p, v.verdict, 20));
    }
    if (selected) {
      DataPainting.fillRound(g, rx, ry, rw, rh, m.px(8), p.selected);
    } else if (hover) {
      DataPainting.fillRound(g, rx, ry, rw, rh, m.px(8), p.hover);
    }

    // Rail: best → accent, played loss → verdict colour.
    Color rail = null;
    if (v.best) rail = p.accentRail;
    else if (v.played && v.verdict > 0) rail = Verdicts.color(p, v.verdict);
    if (rail != null) {
      DataPainting.fillRound(
          g, rx + m.px(2), rowTop + m.px(L.compact ? 7 : 8), m.px(3), rowH - m.px(L.compact ? 14 : 16), m.px(2), rail);
    }

    // Rank (or a play glyph for synthetic rows).
    if (v.hasRank()) {
      DataPainting.textRight(
          g, String.valueOf(v.rank), v.best ? L.fRankBold : L.fRank, v.best ? p.accent : p.textTertiary, L.rankRight, line1);
    } else {
      paintPlayGlyph(g, L.rankRight - m.px(7), line1 - m.px(4), m.px(3.5), p.played);
    }

    // Stone shows the side to move (candidates are moves for that side).
    DataPainting.stone(g, L.stoneCx, rowTop + L.stoneCy, L.stoneR, model.toPlayBlack, p);

    // Coordinate + inline badges + delta chip.
    int coordW = DataPainting.text(g, v.coord, L.fCoord, p.textPrimary, L.coordX, line1);
    int coordEnd = L.coordX + coordW;

    // Delta chip: prefer the winrate loss; when winrate is unchanged but the lead moved (common for
    // a "played" move against the best winrate), show the lead delta instead of a noisy "↑ 0.0".
    String deltaText = null;
    boolean deltaGain = true;
    if (v.played && !v.best) {
      if (v.hasWinrateDelta() && Math.abs(v.winrateDelta) >= 0.05) {
        deltaText = DataFormatting.arrow(v.winrateDelta) + " " + DataFormatting.signed(v.winrateDelta, 1);
        deltaGain = v.winrateDelta >= 0;
      } else if (v.hasLeadDelta() && Math.abs(v.leadDelta) >= 0.05) {
        deltaText =
            DataFormatting.arrow(v.leadDelta) + " " + DataFormatting.signed(v.leadDelta, 1) + " " + strings.pointsUnit;
        deltaGain = v.leadDelta >= 0;
      }
    }
    int deltaW = deltaText == null ? 0 : DataPainting.textWidth(g, deltaText, L.fDelta);
    int deltaRight = L.winrateBlockLeft - m.px(6);
    int deltaLeft = deltaRight - deltaW;

    int badgeX = coordEnd + L.badgeTextGap;
    int badgeLimit = (deltaText == null ? L.winrateBlockLeft : deltaLeft) - m.px(6);
    // In compact mode the 实际 badge is kept down to 250 px: the Studio compact viewport (~264 px
    // after the scrollbar) would otherwise hide the only written marker of the played move.
    boolean showPlayedBadge = !L.compact || L.width >= m.px(250);
    if (v.best) {
      String text = strings.bestBadge;
      int bw = DataPainting.badgeWidth(g, text, L.fBadge, L.badgePad);
      if (badgeX + bw <= badgeLimit) {
        badgeX +=
            DataPainting.badge(
                    g, text, L.fBadge, p.accentStrong, p.accentWash, null, badgeX,
                    line1 - m.px(4), L.badgePad, L.badgeH, L.badgeRadius)
                + L.badgeGap;
      }
    }
    if (v.played && showPlayedBadge) {
      String text = strings.playedBadge;
      int bw = DataPainting.badgeWidth(g, text, L.fBadge, L.badgePad);
      if (badgeX + bw <= badgeLimit) {
        badgeX +=
            DataPainting.badge(
                    g, text, L.fBadge, p.played, p.playedWash, null, badgeX, line1 - m.px(4),
                    L.badgePad, L.badgeH, L.badgeRadius)
                + L.badgeGap;
      }
    }
    if (deltaText != null) {
      Color dc =
          deltaGain
              ? p.accent
              : Verdicts.color(p, v.verdict > 0 ? v.verdict : 1);
      DataPainting.textRight(g, deltaText, L.fDelta, dc == null ? p.verdict1 : dc, deltaRight, line1);
    }

    // Primary winrate, decimal aligned, unit as a separate caption run.
    if (DataFormatting.finite(v.winrateShown)) {
      DataPainting.drawDecimal(
          g, DataFormatting.oneDecimal(v.winrateShown), L.fWinrate, p.textPrimary, strings.percentUnit,
          L.fUnit, p.textTertiary, L.decimalX, L.unitX, line1);
    } else {
      int unknownW = DataPainting.textWidth(g, strings.percentUnit, L.fUnit);
      DataPainting.textRight(g, DataFormatting.UNKNOWN, L.fWinrate, p.textTertiary, L.winrateRight - unknownW - m.px(3), line1);
    }

    // Second line: PV (left) + visits · share (+ lead) right.
    int metaRight = L.width - L.pad;
    int metaW = 0;
    if (!L.compact) {
      String watch = DataFormatting.playouts(v.visits) + " \u00b7 " + (v.share >= 0 ? DataFormatting.sharePercent(v.share) : DataFormatting.UNKNOWN);
      metaW = DataPainting.textWidth(g, watch, L.fMeta);
      DataPainting.textRight(g, watch, L.fMeta, p.textTertiary, metaRight, line2);
      if (v.hasScore && DataFormatting.finite(v.leadShown)) {
        String leadText = DataFormatting.signed(v.leadShown, 1) + " " + strings.pointsUnit;
        int lw = DataPainting.textWidth(g, leadText, L.fLead);
        int lx = metaRight - metaW - m.px(8) - lw;
        DataPainting.text(g, leadText, L.fLead, p.lead, lx, line2);
        metaRight = lx - m.px(8);
      } else {
        metaRight = metaRight - metaW - m.px(8);
      }
    }
    String pvText = DataFormatting.pvText(v.pv, 16);
    if (!pvText.isEmpty() && (!L.compact || L.width >= m.px(240))) {
      int pvRight = L.compact ? L.width - L.pad : metaRight;
      int pvMax = pvRight - L.coordX;
      if (pvMax > m.px(16)) {
        DataPainting.textEllipsized(g, pvText, L.fPv, p.textSecondary, L.coordX, line2, pvMax);
      }
    }

    // Share bar: quiet visual ranking, not a full-row fill.
    if (v.share >= 0) {
      int barH = Math.max(2, m.px(2));
      int barY = rowTop + rowH - m.px(3) - barH + 1;
      int trackX = L.pad;
      int trackW = L.width - L.pad * 2;
      if (trackW > 8) {
        DataPainting.fillRound(g, trackX, barY, trackW, barH, barH, DataPainting.withAlpha(p.textSecondary, 26));
        int fillW = Math.max(1, Math.round(trackW * (float) Math.max(0, Math.min(1, v.share))));
        DataPainting.fillRound(
            g, trackX, barY, Math.max(2, fillW), barH, barH,
            v.best ? p.accent : DataPainting.withAlpha(p.textTertiary, 80));
      }
    }

    // Row separator (inset).
    if (index < model.rows.size() - 1) {
      DataPainting.hairline(g, L.pad, rowTop + rowH - 1, L.width - L.pad, rowTop + rowH - 1, p.hairline);
    }

    if (selected) {
      DataPainting.strokeRound(g, rx, ry, rw, rh, m.px(8), p.accent, 1.5f);
    }
  }

  private void paintPlayGlyph(Graphics2D g, int cx, int cy, int r, Color c) {
    Path2D.Float tri = new Path2D.Float();
    tri.moveTo(cx - r * 0.65f, cy - r);
    tri.lineTo(cx + r * 0.9f, cy);
    tri.lineTo(cx - r * 0.65f, cy + r);
    tri.closePath();
    g.setColor(c);
    g.fill(tri);
  }

  // ---------------------------------------------------------------- states

  private void paintState(Graphics2D g, Layout L, DataPalette p, int top, int height, DataState state) {
    DataMetrics m = theme.metrics;
    int w = L.width;
    int maxW = w - L.pad * 2;
    if (maxW <= 0 || height <= 0) return;

    String title;
    String hint;
    switch (state) {
      case ANALYZING:
        title = strings.stateAnalyzing;
        hint = strings.stateAnalyzingHint;
        break;
      case NO_ENGINE:
        title = strings.stateNoEngine;
        hint = strings.stateNoEngineHint;
        break;
      case PLAY_MODE:
        title = strings.statePlayMode;
        hint = strings.statePlayModeHint;
        break;
      case ERROR:
        title = strings.stateError;
        hint = model.errorDetail != null && !model.errorDetail.isEmpty() ? model.errorDetail : strings.stateErrorHint;
        break;
      case NO_DATA:
      case READY:
      default:
        title = strings.stateEmpty;
        hint = strings.stateEmptyHint;
        break;
    }

    boolean analyzing = state == DataState.ANALYZING;
    int glyphR = m.px(13);
    int glyphBlock = analyzing ? 0 : glyphR * 2 + m.px(12);
    int skelRowH = m.px(26);
    int skelBlock = analyzing ? skelRowH * 3 + m.px(10) : 0;
    int titleH = DataPainting.textHeight(g, L.fStateTitle);
    int hintH = DataPainting.textHeight(g, L.fStateBody);
    int blockH = glyphBlock + skelBlock + titleH + m.px(6) + hintH;
    int y0 = top + Math.max(m.px(8), (height - blockH) / 2);

    if (analyzing) {
      for (int i = 0; i < 3; i++) {
        int ry = y0 + i * skelRowH;
        int cy = ry + skelRowH / 2;
        DataPainting.fillRound(g, L.pad + m.px(2), cy - m.px(3), m.px(9), m.px(6), m.px(3), p.skeletonBase);
        DataPainting.fillRound(g, L.coordX, cy - m.px(5), m.px(34), m.px(10), m.px(5), p.skeletonBase);
        DataPainting.fillRound(g, w - L.pad - m.px(46), cy - m.px(5), m.px(46), m.px(10), m.px(5), p.skeletonBase);
        DataPainting.fillRound(g, L.coordX, ry + skelRowH - m.px(6), m.px(90), m.px(2), m.px(1), DataPainting.withAlpha(p.skeletonBase, 150));
      }
    } else {
      int cx = w / 2;
      int cy = y0 + glyphR;
      if (state == DataState.PLAY_MODE) {
        DataPainting.clock(g, cx, cy, m.px(11), p.textTertiary);
      } else if (state == DataState.ERROR) {
        DataPainting.warning(g, cx, cy, m.px(12), p.stateDanger);
      } else {
        DataPainting.strokeCircle(g, cx, cy, glyphR, p.textTertiary, 1.5f);
        DataPainting.fillCircle(g, cx, cy, m.px(4), DataPainting.withAlpha(p.textTertiary, 150));
      }
    }

    int textStart = y0 + glyphBlock + skelBlock;
    int titleBase = textStart + m.px(4) + g.getFontMetrics(L.fStateTitle).getAscent();
    FontMetrics ftm = g.getFontMetrics(L.fStateTitle);
    Color titleColor = state == DataState.ERROR ? p.stateDanger : p.textPrimary;
    String titleOut = DataPainting.ellipsize(g, title, L.fStateTitle, maxW);
    int titleW = DataPainting.textWidth(g, titleOut, L.fStateTitle);
    DataPainting.text(g, titleOut, L.fStateTitle, titleColor, (w - titleW) / 2, titleBase);

    int hintBase = titleBase + ftm.getDescent() + m.px(6) + g.getFontMetrics(L.fStateBody).getAscent();
    String hintOut = DataPainting.ellipsize(g, hint, L.fStateBody, maxW);
    int hintW = DataPainting.textWidth(g, hintOut, L.fStateBody);
    DataPainting.text(g, hintOut, L.fStateBody, p.textSecondary, (w - hintW) / 2, hintBase);
  }

  // ---------------------------------------------------------------- utility

  private static boolean sameCoordName(String a, String b) {
    if (a == null || b == null) return false;
    return a.equalsIgnoreCase(b);
  }
}
