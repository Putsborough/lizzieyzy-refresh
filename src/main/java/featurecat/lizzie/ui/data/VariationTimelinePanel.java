package featurecat.lizzie.ui.data;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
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
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

/**
 * Jade Ink variation timeline (docs/team/data-ux-spec.md §8; task-12). Standalone component — the
 * host wires it in a later round; this class never reads Lizzie state.
 *
 * <p>Visual structure:
 *
 * <ul>
 *   <li>one row per move depth; the main trunk is lane 0, variation lanes branch to the right;
 *       each node has its own move-number gutter immediately to its left, so labels never collide
 *       with dots or lines;
 *   <li>nodes are 11–13 px dots filled by verdict band (1..5, same palette as the candidate list),
 *       with a ring for comments, a halo + centre mark for the current node, an accent route for
 *       root → current, and a rounded-elbow connector for branches;
 *   <li>branches beyond the lane cap are collapsed into a {@code +N} chip on the parent; clicking
 *       the chip reports the hidden branch root via {@link #setOnHiddenBranchChosen(Consumer)}, so
 *       nothing is unreachable;
 *   <li>optional header (title + "N moves · M branches") and a fixed readout strip showing the
 *       hovered / current node: move number, coordinate, mover, Black winrate and lead;
 *   <li>clicking a node invokes {@link #setOnMoveChosen(IntConsumer)} (move number; 0 = root) and
 *       optionally {@link #setOnNodeChosen(Consumer)} with the full view + payload;
 *   <li>virtualized painting (only rows in the clip are drawn) inside a full-height
 *       {@link Scrollable}; {@link #scrollToCurrent()} keeps the current move visible.
 * </ul>
 *
 * <p>Host integration surface: {@code setModel}, {@code setSelected/...} not needed (current comes
 * from the model), {@code setStrings}, {@code setTheme}, {@code setPaintSurface(false)} for an
 * embedded ink card, callbacks, {@code setShowHeader}, {@code setShowReadout}, {@code setAutoScroll}.
 */
public final class VariationTimelinePanel extends JComponent
    implements Scrollable, MouseListener, MouseMotionListener, MouseWheelListener {

  private DataTheme theme = DataTheme.dark();
  private DataStrings strings = DataStrings.english();
  private VariationTimelineModel model = VariationTimelineModel.empty(DataState.NO_DATA);
  private boolean paintSurface = true;
  private boolean showHeader = false;
  private boolean showReadout = true;
  private boolean autoScroll = true;
  private int hoverNodeId = -1;
  private int hoverChipParentId = -1;

  private IntConsumer onMoveChosen;
  private Consumer<VariationNodeView> onNodeChosen;
  private Consumer<VariationHiddenBranch> onHiddenBranchChosen;
  private Consumer<MouseWheelEvent> onWheel;
  private Runnable onSecondaryClick;

  /** Auto-scroll memory: only jump to the current row when the selection/layout actually moved. */
  private int lastCurrentId = Integer.MIN_VALUE;
  private int lastCurrentRow = Integer.MIN_VALUE;
  private int lastRowCount = -1;

  public VariationTimelinePanel() {
    setOpaque(false);
    setFocusable(false);
    addMouseListener(this);
    addMouseMotionListener(this);
    addMouseWheelListener(this);
  }

  public VariationTimelinePanel(DataTheme theme) {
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

  public void setModel(VariationTimelineModel model) {
    this.model = model == null ? VariationTimelineModel.empty(DataState.NO_DATA) : model;
    VariationNodeView newCurrent = this.model.currentNode();
    int newId = newCurrent == null ? Integer.MIN_VALUE : newCurrent.id;
    int newRow = newCurrent == null ? Integer.MIN_VALUE : newCurrent.row;
    int newRows = this.model.rowCount;
    boolean currentChanged =
        newId != lastCurrentId || newRow != lastCurrentRow || newRows != lastRowCount;
    lastCurrentId = newId;
    lastCurrentRow = newRow;
    lastRowCount = newRows;
    if (hoverNodeId >= 0 && this.model.node(hoverNodeId) == null) hoverNodeId = -1;
    if (hoverChipParentId >= 0) {
      VariationNodeView p = this.model.node(hoverChipParentId);
      if (p == null || p.hiddenBranches.isEmpty()) hoverChipParentId = -1;
    }
    revalidate();
    repaint();
    if (autoScroll && currentChanged) {
      SwingUtilities.invokeLater(
          new Runnable() {
            @Override
            public void run() {
              scrollToCurrent();
            }
          });
    }
  }

  public VariationTimelineModel getModel() {
    return model;
  }

  /**
   * Embedded mode for the Studio Details card: opaque solid embedded-ink fill, no rounded card.
   * Default is {@code true} (standalone card, e.g. previews).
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

  /** Optional in-component header (title left, "N moves · M branches" right). Default off. */
  public void setShowHeader(boolean showHeader) {
    if (this.showHeader == showHeader) return;
    this.showHeader = showHeader;
    revalidate();
    repaint();
  }

  public boolean isShowHeader() {
    return showHeader;
  }

  /** Fixed hover/current readout strip. Default on. */
  public void setShowReadout(boolean showReadout) {
    if (this.showReadout == showReadout) return;
    this.showReadout = showReadout;
    revalidate();
    repaint();
  }

  public boolean isShowReadout() {
    return showReadout;
  }

  public void setAutoScroll(boolean autoScroll) {
    this.autoScroll = autoScroll;
  }

  public void setOnMoveChosen(IntConsumer listener) {
    this.onMoveChosen = listener;
  }

  public void setOnNodeChosen(Consumer<VariationNodeView> listener) {
    this.onNodeChosen = listener;
  }

  /** Clicking a +N overflow chip reports the first hidden branch root (payload = host node). */
  public void setOnHiddenBranchChosen(Consumer<VariationHiddenBranch> listener) {
    this.onHiddenBranchChosen = listener;
  }

  /** Optional wheel hook (the Studio host forwards it to the legacy undo/redo wheel behaviour). */
  public void setOnWheel(Consumer<MouseWheelEvent> listener) {
    this.onWheel = listener;
  }

  /** Optional secondary-button hook (the Studio host forwards it to undoForRightClick). */
  public void setOnSecondaryClick(Runnable listener) {
    this.onSecondaryClick = listener;
  }

  public int getHoverNodeId() {
    return hoverNodeId;
  }

  public int getHoverChipParentId() {
    return hoverChipParentId;
  }

  // ---------------------------------------------------------------- geometry

  private static final class Layout {
    int width;
    int height;
    boolean compact;
    boolean narrow;
    boolean wide;
    int padLeft;
    int padRight;
    int topPad;
    int rowStep;
    int dotR;
    int labelSlot;
    int laneWidth;
    int headerH;
    int readoutH;
    int contentTop;
    Font fTitle;
    Font fCount;
    Font fReadout;
    Font fLabel;
    Font fLabelBold;
    Font fChip;
    Font fEmpty;
    Font fEmptyHint;
  }

  private Layout layout(int w, int h) {
    DataMetrics m = theme.metrics;
    Layout L = new Layout();
    L.width = w;
    L.height = h;
    L.compact = w < m.px(300);
    L.narrow = w < m.px(200);
    L.wide = w >= m.px(430);
    L.padLeft = m.px(L.narrow ? 3 : (L.compact ? 6 : (L.wide ? 16 : 12)));
    L.padRight = m.px(L.narrow ? 3 : (L.compact ? 6 : (L.wide ? 16 : 12)));
    L.topPad = m.px(6);
    L.rowStep = m.px(L.narrow ? 21 : (L.compact ? 22 : (L.wide ? 28 : 26)));
    L.dotR = m.px(L.compact ? 5 : 6);
    L.labelSlot = m.px(L.narrow ? 17 : (L.compact ? 24 : (L.wide ? 28 : 26)));
    L.laneWidth = m.px(L.narrow ? 31 : (L.compact ? 38 : (L.wide ? 68 : 60)));
    L.headerH = showHeader ? m.px(L.compact ? 28 : 32) : 0;
    L.readoutH = showReadout ? m.px(L.compact ? 18 : 20) : 0;
    L.contentTop = L.headerH + L.readoutH + L.topPad;
    L.fTitle = DataFonts.bold(m.fontPx(L.compact ? 11.5 : 12.5));
    L.fCount = DataFonts.regular(m.fontPx(L.compact ? 9.5 : 10));
    L.fReadout = DataFonts.regular(m.fontPx(L.compact ? 9.5 : 10.5));
    L.fLabel = DataFonts.regular(m.fontPx(L.compact ? 9.5 : 10.5));
    L.fLabelBold = DataFonts.bold(m.fontPx(L.compact ? 9.5 : 10.5));
    L.fChip = DataFonts.bold(m.fontPx(L.narrow ? 8 : 9));
    L.fEmpty = DataFonts.bold(m.fontPx(L.compact ? 11 : 12));
    L.fEmptyHint = DataFonts.regular(m.fontPx(9.5));
    return L;
  }

  private int effectiveWidth() {
    int w = getWidth();
    if (w <= 0 && getParent() != null) w = getParent().getWidth();
    if (w <= 0) w = theme.metrics.px(280);
    return w;
  }

  private int laneCount() {
    return Math.max(1, model == null ? 1 : model.laneCount);
  }

  private int preferredContentWidth(Layout L) {
    return L.padLeft
        + laneCount() * L.laneWidth
        + L.labelSlot
        + L.dotR
        + theme.metrics.px(L.narrow ? 11 : (L.compact ? 26 : 30))
        + L.padRight;
  }

  /** Full content height at the given width (strips + all rows + bottom padding). */
  public int preferredHeight(int width) {
    int w = Math.max(width, 80);
    return preferredHeightForLayout(layout(w, 0));
  }

  private int preferredHeightForLayout(Layout L) {
    int bodyRows = Math.max(1, model == null ? 1 : model.rowCount);
    if (isEmptyBody()) {
      return L.contentTop + theme.metrics.px(96) + theme.metrics.px(8);
    }
    return L.contentTop + bodyRows * L.rowStep + theme.metrics.px(8);
  }

  private boolean isEmptyBody() {
    return model == null || model.nodes.isEmpty() || model.state == DataState.ERROR;
  }

  @Override
  public Dimension getPreferredSize() {
    int w = effectiveWidth();
    Layout L = layout(w, 0);
    int contentW = preferredContentWidth(L);
    int width = Math.max(w, contentW);
    // Keep the tier selected from the viewport width when the content is wider (horizontal scroll):
    // the actual component width then equals the content width, so use that tier's row step.
    Layout actual = width == w ? L : layout(width, 0);
    return new Dimension(width, preferredHeightForLayout(actual));
  }

  @Override
  public Dimension getPreferredScrollableViewportSize() {
    return new Dimension(theme.metrics.px(280), theme.metrics.px(300));
  }

  @Override
  public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
    return layout(effectiveWidth(), 0).rowStep;
  }

  @Override
  public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
    int step = layout(effectiveWidth(), 0).rowStep;
    int h = visibleRect == null ? 0 : visibleRect.height;
    return Math.max(step, h - step * 2);
  }

  @Override
  public boolean getScrollableTracksViewportWidth() {
    if (getParent() == null || getParent().getWidth() <= 0) return true;
    int avail = getParent().getWidth();
    // Fit the lanes when they fit; otherwise keep the content width and let the scroll pane show
    // a horizontal bar (used when the current route needs more lanes than the narrow rail fits).
    return preferredContentWidth(layout(avail, 0)) <= avail;
  }

  @Override
  public boolean getScrollableTracksViewportHeight() {
    if (getParent() == null) return false;
    return getParent().getHeight() > getPreferredSize().height;
  }

  private int nodeX(VariationNodeView n, Layout L) {
    return L.padLeft + n.lane * L.laneWidth + L.labelSlot;
  }

  private int nodeY(VariationNodeView n, Layout L) {
    return L.contentTop + n.row * L.rowStep + L.rowStep / 2;
  }

  private String chipText(VariationNodeView n) {
    return "+" + n.hiddenBranches.size();
  }

  private Rectangle chipBounds(VariationNodeView n, Layout L) {
    if (n.hiddenBranches.isEmpty()) return null;
    String text = chipText(n);
    FontMetrics fm = getFontMetrics(L.fChip);
    int tw = fm.stringWidth(text);
    int h = theme.metrics.px(L.narrow ? 12 : (L.compact ? 13 : 16));
    int w = tw + theme.metrics.px(L.narrow ? 2 : (L.compact ? 4 : 9));
    int x;
    int y;
    if (L.compact) {
      // Narrow lanes: a full-height chip to the right of the dot would cover the next lane's
      // move-number label. Tuck a tighter chip into the upper-right gap instead (it ends before
      // the neighbouring gutter label begins).
      x = nodeX(n, L) + L.dotR + theme.metrics.px(L.narrow ? 1 : 2);
      y = nodeY(n, L) - h + 1;
    } else {
      x = nodeX(n, L) + L.dotR + theme.metrics.px(5);
      y = nodeY(n, L) - h / 2;
    }
    return new Rectangle(x, y, w, h);
  }

  // ---------------------------------------------------------------- hit testing / scrolling

  /** Node id under a local point, or -1. The +N chip area is handled separately by {@link #chipParentIdAt}. */
  public int nodeIdAt(int x, int y) {
    return nodeIdAtInternal(x, y);
  }

  private int nodeIdAtInternal(int x, int y) {
    if (model == null || model.nodes.isEmpty() || model.state == DataState.ERROR) return -1;
    Layout L = layout(getWidth(), getHeight());
    if (y < L.contentTop) return -1;
    int row = (y - L.contentTop) / L.rowStep;
    if (row < 0 || row >= model.rowCount) return -1;
    int best = -1;
    int bestDist = Integer.MAX_VALUE;
    for (VariationNodeView n : model.nodes) {
      if (n.row != row) continue;
      int cx = nodeX(n, L);
      int cy = nodeY(n, L);
      if (Math.abs(y - cy) > L.rowStep / 2 + 1) continue;
      int left = cx - L.labelSlot - theme.metrics.px(2);
      int right = cx + L.dotR + theme.metrics.px(10);
      if (x < left || x > right) continue;
      int d = Math.abs(x - cx);
      if (d < bestDist) {
        bestDist = d;
        best = n.id;
      }
    }
    return best;
  }

  /** Parent node id of a +N chip under the point, or -1. */
  public int chipParentIdAt(int x, int y) {
    if (model == null || model.nodes.isEmpty() || model.state == DataState.ERROR) return -1;
    Layout L = layout(getWidth(), getHeight());
    for (VariationNodeView n : model.nodes) {
      if (n.hiddenBranches.isEmpty()) continue;
      Rectangle r = chipBounds(n, L);
      if (r != null && r.contains(x, y)) return n.id;
    }
    return -1;
  }

  /** Scrolls the current move row into view (no-op when not inside a JViewport). */
  public void scrollToCurrent() {
    if (model == null || model.nodes.isEmpty()) return;
    VariationNodeView cur = model.currentNode();
    if (cur == null) return;
    Layout L = layout(getWidth(), getHeight());
    int y = nodeY(cur, L);
    scrollRectToVisible(
        new Rectangle(0, Math.max(0, y - L.rowStep), Math.max(1, getWidth()), L.rowStep * 3));
  }

  /** Bounds of the current node in component coordinates, or null. */
  public Rectangle currentNodeBounds() {
    if (model == null) return null;
    VariationNodeView cur = model.currentNode();
    if (cur == null) return null;
    Layout L = layout(getWidth(), getHeight());
    return new Rectangle(
        nodeX(cur, L) - L.dotR - 4, nodeY(cur, L) - L.rowStep / 2, L.dotR * 2 + 8, L.rowStep);
  }

  // ---------------------------------------------------------------- mouse

  @Override
  public void mouseMoved(MouseEvent e) {
    int chip = chipParentIdAt(e.getX(), e.getY());
    int node = chip >= 0 ? -1 : nodeIdAtInternal(e.getX(), e.getY());
    if (chip != hoverChipParentId || node != hoverNodeId) {
      hoverChipParentId = chip;
      hoverNodeId = node;
      setHandCursor(chip >= 0 || node >= 0);
      repaint();
    } else if (chip < 0 && node < 0) {
      setHandCursor(false);
    }
  }

  @Override
  public void mouseExited(MouseEvent e) {
    if (hoverNodeId != -1 || hoverChipParentId != -1) {
      hoverNodeId = -1;
      hoverChipParentId = -1;
      setHandCursor(false);
      repaint();
    }
  }

  @Override
  public void mouseClicked(MouseEvent e) {
    if (e.getButton() == MouseEvent.BUTTON3 || SwingUtilities.isRightMouseButton(e)) {
      if (onSecondaryClick != null) onSecondaryClick.run();
      return;
    }
    boolean left = SwingUtilities.isLeftMouseButton(e) || e.getButton() == MouseEvent.BUTTON1;
    if (!left) return;
    int chip = chipParentIdAt(e.getX(), e.getY());
    if (chip >= 0) {
      VariationNodeView p = model.node(chip);
      if (p != null && !p.hiddenBranches.isEmpty() && onHiddenBranchChosen != null) {
        onHiddenBranchChosen.accept(p.hiddenBranches.get(0));
      }
      return;
    }
    int id = nodeIdAtInternal(e.getX(), e.getY());
    if (id < 0) return;
    VariationNodeView n = model.node(id);
    if (n == null) return;
    if (onMoveChosen != null) onMoveChosen.accept(n.moveNumber);
    if (onNodeChosen != null) onNodeChosen.accept(n);
  }

  @Override
  public void mousePressed(MouseEvent e) {}

  @Override
  public void mouseReleased(MouseEvent e) {}

  @Override
  public void mouseEntered(MouseEvent e) {}

  @Override
  public void mouseDragged(MouseEvent e) {}

  @Override
  public void mouseWheelMoved(MouseWheelEvent e) {
    if (onWheel != null) onWheel.accept(e);
  }

  private void setHandCursor(boolean hand) {
    try {
      setCursor(Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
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
        Layout L = layout(w, h);
        if (showHeader) paintHeader(gc, L, p);
        if (showReadout) paintReadoutStrip(gc, L, p);

        if (isEmptyBody()) {
          paintEmpty(gc, L, p, true, h);
          return;
        }
        // Body clip (below the strips); only rows intersecting the clip are painted.
        Graphics2D body = (Graphics2D) gc.create();
        try {
          body.clipRect(0, L.contentTop, w, Math.max(0, h - L.contentTop));
          Rectangle clip = body.getClipBounds();
          int firstRow = 0;
          int lastRow = model.rowCount - 1;
          if (clip != null) {
            firstRow = Math.max(0, (clip.y - L.contentTop) / L.rowStep - 1);
            lastRow = Math.min(lastRow, (clip.y + clip.height - L.contentTop) / L.rowStep + 1);
          }
          // Edges first so nodes stay on top at branch elbows.
          for (VariationNodeView n : model.nodes) {
            if (n.parentId < 0 || n.row < firstRow || n.row > lastRow) continue;
            VariationNodeView parent = model.node(n.parentId);
            if (parent != null) paintEdge(body, parent, n, L, p);
          }
          for (VariationNodeView n : model.nodes) {
            if (n.row < firstRow || n.row > lastRow) continue;
            paintNode(body, n, L, p);
          }
        } finally {
          body.dispose();
        }
        if (!model.hasMoves()) {
          // Root-only history: keep the root node, show the designed empty caption beneath it.
          String text = strings.variationEmpty;
          int y = L.contentTop + L.rowStep + Math.max(m.px(10), (h - L.contentTop - L.rowStep) / 2);
          paintCentered(gc, text, L.fEmpty, p.textTertiary, w / 2, y, w - L.padLeft - L.padRight);
        }
      } finally {
        gc.dispose();
      }
    } finally {
      g.dispose();
    }
  }

  private void paintHeader(Graphics2D g, Layout L, DataPalette p) {
    int baseline = DataPainting.centeredBaseline(g, L.fTitle, 0, L.headerH);
    DataPainting.text(g, strings.variationTitle, L.fTitle, p.textPrimary, L.padLeft, baseline);
    String count =
        model.totalMoves
            + " "
            + strings.movesUnit
            + " \u00b7 "
            + model.branchCount
            + " "
            + strings.variationBranchesUnit;
    DataPainting.textRightEllipsized(
        g, count, L.fCount, p.textTertiary, L.width - L.padRight, baseline, L.width - L.padLeft * 2 - theme.metrics.px(70));
    DataPainting.hairline(g, L.padLeft, L.headerH - 1, L.width - L.padRight, L.headerH - 1, p.hairline);
  }

  private void paintReadoutStrip(Graphics2D g, Layout L, DataPalette p) {
    String text = readoutText(L);
    if (!text.isEmpty()) {
      int baseline = DataPainting.centeredBaseline(g, L.fReadout, L.headerH, L.readoutH);
      Color c = (hoverNodeId >= 0 || hoverChipParentId >= 0) ? p.textPrimary : p.textSecondary;
      DataPainting.textEllipsized(
          g, text, L.fReadout, c, L.padLeft, baseline, L.width - L.padLeft - L.padRight);
    }
    DataPainting.hairline(
        g, L.padLeft, L.headerH + L.readoutH - 1, L.width - L.padRight, L.headerH + L.readoutH - 1, p.hairline);
  }

  private String readoutText(Layout L) {
    if (model == null) return "";
    if (hoverChipParentId >= 0) {
      VariationNodeView par = model.node(hoverChipParentId);
      if (par != null && !par.hiddenBranches.isEmpty()) {
        StringBuilder sb = new StringBuilder();
        sb.append(strings.variationHiddenHint)
            .append(' ')
            .append(par.hiddenBranches.size())
            .append(' ')
            .append(strings.variationBranchesUnit)
            .append(" \u00b7 ");
        for (int i = 0; i < par.hiddenBranches.size() && i < 3; i++) {
          if (i > 0) sb.append(' ');
          String c = par.hiddenBranches.get(i).coord;
          sb.append(c == null || c.isEmpty() ? "?" : c);
        }
        if (par.hiddenBranches.size() > 3) sb.append(" \u2026");
        return sb.toString();
      }
    }
    if (hoverNodeId >= 0) {
      VariationNodeView n = model.node(hoverNodeId);
      if (n != null) return readoutFor(n, L.compact);
    }
    VariationNodeView cur = model.currentNode();
    if (cur != null) return readoutFor(cur, L.compact);
    return "";
  }

  private String readoutFor(VariationNodeView n, boolean compact) {
    if (n == null) return "";
    if (n.root) return strings.variationRoot;
    StringBuilder sb = new StringBuilder();
    sb.append(strings.movePrefix == null ? "Move" : strings.movePrefix).append(' ').append(n.moveNumber);
    if (strings.moveSuffix != null && !strings.moveSuffix.isEmpty()) sb.append(strings.moveSuffix);
    if (n.coord != null && !n.coord.isEmpty()) {
      if (compact) sb.append(' ').append(n.coord);
      else sb.append(" \u00b7 ").append(n.coord);
    }
    if (!compact) sb.append(" \u00b7 ").append(n.moverBlack ? strings.blackLabel : strings.whiteLabel);
    if (n.analyzed) {
      sb.append(" \u00b7 ");
      if (!compact) sb.append(strings.chartWinrateLegend).append(' ');
      sb.append(DataFormatting.oneDecimal(n.blackWinrate)).append(strings.percentUnit);
      if (DataFormatting.finite(n.blackLead)) {
        sb.append(" \u00b7 ");
        if (!compact) sb.append(strings.leadLabel).append(' ');
        sb.append(DataFormatting.signed(n.blackLead, 1)).append(' ').append(strings.pointsUnit);
      }
    }
    return sb.toString();
  }

  private void paintEmpty(Graphics2D g, Layout L, DataPalette p, boolean error, int h) {
    String title = model != null && model.state == DataState.ERROR ? strings.variationError : strings.variationEmpty;
    Color c = model != null && model.state == DataState.ERROR ? p.stateDanger : p.textTertiary;
    int y = L.contentTop + Math.max(theme.metrics.px(16), (h - L.contentTop) / 2);
    paintCentered(g, title, L.fEmpty, c, L.width / 2, y, L.width - L.padLeft - L.padRight);
    if (model != null && model.errorDetail != null && !model.errorDetail.isEmpty()) {
      paintCentered(
          g, model.errorDetail, L.fEmptyHint, p.textTertiary, L.width / 2, y + theme.metrics.px(17),
          L.width - L.padLeft - L.padRight);
    }
  }

  private void paintCentered(Graphics2D g, String text, Font f, Color c, int cx, int baseline, int maxW) {
    if (text == null || text.isEmpty() || maxW <= 0) return;
    String out = DataPainting.ellipsize(g, text, f, maxW);
    int tw = DataPainting.textWidth(g, out, f);
    DataPainting.text(g, out, f, c, cx - tw / 2, baseline);
  }

  private void paintEdge(
      Graphics2D g, VariationNodeView parent, VariationNodeView child, Layout L, DataPalette p) {
    boolean path = child.onCurrentPath;
    int px = nodeX(parent, L);
    int py = nodeY(parent, L);
    int cx = nodeX(child, L);
    int cy = nodeY(child, L);
    Color color;
    float width;
    if (path) {
      color = p.accent;
      width = 2.2f;
    } else if (child.mainTrunk) {
      color = DataPainting.withAlpha(p.textSecondary, 80);
      width = 1.6f;
    } else {
      color = DataPainting.withAlpha(p.textTertiary, 105);
      width = 1.4f;
    }
    Stroke old = g.getStroke();
    g.setColor(color);
    g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
    if (parent.lane == child.lane) {
      g.drawLine(px, py + L.dotR, cx, cy - L.dotR);
    } else {
      // Branch elbow: turn halfway between the two rows and enter the child from the top. Routing
      // the horizontal leg at the child's centre line would strike through the child's move-number
      // gutter label; the midpoint is clear of both rows' labels and nodes.
      int bend = (py + cy) / 2;
      int corner = Math.max(2, Math.min(theme.metrics.px(5), (cy - py - L.dotR * 2) / 2));
      Path2D.Float pathShape = new Path2D.Float();
      pathShape.moveTo(px, py + L.dotR);
      pathShape.lineTo(px, bend - corner);
      pathShape.quadTo(px, bend, px + corner, bend);
      pathShape.lineTo(cx - corner, bend);
      pathShape.quadTo(cx, bend, cx, bend + corner);
      pathShape.lineTo(cx, cy - L.dotR);
      g.draw(pathShape);
    }
    g.setStroke(old);
  }

  private void paintNode(Graphics2D g, VariationNodeView n, Layout L, DataPalette p) {
    DataMetrics m = theme.metrics;
    int x = nodeX(n, L);
    int y = nodeY(n, L);
    int r = L.dotR;
    boolean hovered = hoverNodeId == n.id || hoverChipParentId == n.id;
    Color verdictColor = n.verdict > 0 ? Verdicts.color(p, n.verdict) : null;
    Color fill = verdictColor != null ? verdictColor : p.bgRaised;
    Color stroke =
        verdictColor != null ? DataPainting.withAlpha(verdictColor, 230) : p.lineStrong;
    Color commentColor = model.commentColor != null ? model.commentColor : p.accentStrong;

    // Current halo / hover ring (drawn under the node).
    if (n.current) {
      DataPainting.fillCircle(g, x, y, r + 6, DataPainting.withAlpha(p.accent, 38));
      DataPainting.strokeCircle(g, x, y, r + 5, p.accent, 2f);
    } else if (hovered) {
      DataPainting.strokeCircle(g, x, y, r + 5, DataPainting.withAlpha(p.accent, 170), 1.5f);
    }
    // Comment ring (outer ring, outside the node, inside the current halo).
    if (n.hasComment) {
      DataPainting.strokeCircle(g, x, y, r + 3, DataPainting.withAlpha(commentColor, 235), 2.2f);
    }

    if (n.root) {
      int sz = r * 2 + m.px(2);
      int rx = x - sz / 2;
      int ry = y - sz / 2;
      DataPainting.fillRound(g, rx, ry, sz, sz, m.px(3), p.bgRaised);
      DataPainting.strokeRound(
          g, rx, ry, sz - 1, sz - 1, m.px(3), n.onCurrentPath ? p.accent : p.lineStrong, n.onCurrentPath ? 1.7f : 1.2f);
      DataPainting.fillCircle(g, x, y, m.px(2) + 1, n.onCurrentPath ? p.accent : p.textTertiary);
    } else {
      DataPainting.fillCircle(g, x, y, r, fill);
      DataPainting.strokeCircle(
          g, x, y, r, n.onCurrentPath && verdictColor == null ? p.accent : stroke, n.onCurrentPath ? 1.8f : 1.2f);
      if (n.current) {
        DataPainting.fillCircle(g, x, y, m.px(2) + 1, p.embeddedInk);
      } else if (n.onCurrentPath) {
        DataPainting.fillCircle(g, x, y, m.px(2), p.embeddedInk);
      }
    }

    // Move-number gutter label, right-aligned immediately before the node.
    Color labelColor = n.current ? p.accentStrong : (n.onCurrentPath ? p.accent : p.textTertiary);
    Font lf = (n.current || n.onCurrentPath) ? L.fLabelBold : L.fLabel;
    FontMetrics fm = g.getFontMetrics(lf);
    int labelBaseline = y + (fm.getAscent() - fm.getDescent()) / 2;
    DataPainting.textRight(g, n.moveLabel(), lf, labelColor, x - r - m.px(5), labelBaseline);

    // +N hidden-branch chip, or a quiet fork diamond when all children are visible.
    if (!n.hiddenBranches.isEmpty()) {
      Rectangle cb = chipBounds(n, L);
      boolean hot = hoverChipParentId == n.id;
      DataPainting.fillRound(g, cb.x, cb.y, cb.width, cb.height, cb.height / 2, hot ? p.accentWash : p.bgRaised);
      DataPainting.strokeRound(
          g, cb.x, cb.y, cb.width - 1, cb.height - 1, cb.height / 2, hot ? p.accent : p.lineStrong, 1f);
      FontMetrics cfm = g.getFontMetrics(L.fChip);
      int cbBase = cb.y + (cb.height - (cfm.getAscent() + cfm.getDescent())) / 2 + cfm.getAscent();
      int chipTextX = cb.x + (L.narrow ? m.px(1) : (L.compact ? m.px(2) : m.px(5)));
      DataPainting.text(g, chipText(n), L.fChip, hot ? p.accentStrong : p.textSecondary, chipTextX, cbBase);
    } else if (n.fork) {
      int dx = x + r + m.px(8);
      int s = m.px(3);
      Path2D.Float d = new Path2D.Float();
      d.moveTo(dx, y - s);
      d.lineTo(dx + s, y);
      d.lineTo(dx, y + s);
      d.lineTo(dx - s, y);
      d.closePath();
      g.setColor(DataPainting.withAlpha(p.textTertiary, 190));
      g.fill(d);
    }
  }
}
