package featurecat.lizzie.ui.workbench;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Slim dark scrollbar used by the Studio candidate list (Jade Ink). The legacy
 * {@code DemoScrollBarUI2} paints a light track which would cut a bright stripe into the dark
 * candidates card; this one is a 8 px transparent-looking track with a rounded jade-grey thumb and
 * no arrow buttons. It is installed only while Studio is active; classic mode restores the original
 * UI.
 */
public final class WorkbenchScrollBarUI extends BasicScrollBarUI {
  private static final Color TRACK = new Color(0x0A161F);
  private static final Color THUMB = new Color(0x34505B);
  private static final Color THUMB_HOVER = new Color(0x4B7280);

  @Override
  protected void installDefaults() {
    super.installDefaults();
    scrollbar.setOpaque(false);
    scrollbar.setBorder(null);
  }

  @Override
  protected JButton createDecreaseButton(int orientation) {
    return zeroButton();
  }

  @Override
  protected JButton createIncreaseButton(int orientation) {
    return zeroButton();
  }

  private JButton zeroButton() {
    JButton b = new JButton();
    b.setPreferredSize(new Dimension(0, 0));
    b.setMinimumSize(new Dimension(0, 0));
    b.setMaximumSize(new Dimension(0, 0));
    b.setFocusable(false);
    b.setBorder(null);
    return b;
  }

  @Override
  public Dimension getPreferredSize(JComponent c) {
    return new Dimension(8, 8);
  }

  @Override
  protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
    g.setColor(TRACK);
    g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
  }

  @Override
  protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
    if (r == null || r.width <= 0 || r.height <= 0) return;
    Graphics2D g2 = (Graphics2D) g.create();
    try {
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setColor(isThumbRollover() || isDragging ? THUMB_HOVER : THUMB);
      int w = Math.max(4, r.width - 4);
      int h = Math.max(8, r.height - 2);
      g2.fillRoundRect(r.x + (r.width - w) / 2, r.y + 1, w, h, w, w);
    } finally {
      g2.dispose();
    }
  }

  /** BasicScrollBarUI exposes isDragging only as a field; keep a safe accessor for thumb colour. */
  private boolean isDragging() {
    try {
      return isDragging;
    } catch (Throwable ignored) {
      return false;
    }
  }

  /** Refresh the whole scrollbar so the thumb colour follows hover/drag state. */
  @Override
  protected void setThumbRollover(boolean active) {
    super.setThumbRollover(active);
    if (scrollbar != null) scrollbar.repaint();
  }

  @Override
  protected TrackListener createTrackListener() {
    return new TrackListener() {
      @Override
      public void mousePressed(java.awt.event.MouseEvent e) {
        super.mousePressed(e);
        if (scrollbar != null) scrollbar.repaint();
      }

      @Override
      public void mouseReleased(java.awt.event.MouseEvent e) {
        super.mouseReleased(e);
        if (scrollbar != null) scrollbar.repaint();
      }
    };
  }

  @Override
  protected void paintDecreaseHighlight(Graphics g) {}

  @Override
  protected void paintIncreaseHighlight(Graphics g) {}

  /** Convenience: helper that never uses the legacy light track. */
  public static JScrollBar apply(JScrollBar bar) {
    if (bar == null) return null;
    bar.setUI(new WorkbenchScrollBarUI());
    bar.setUnitIncrement(24);
    bar.setBlockIncrement(160);
    bar.setOpaque(false);
    bar.setBorder(null);
    return bar;
  }
}
