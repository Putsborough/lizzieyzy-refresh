package featurecat.lizzie.ui.hawkeye;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/**
 * Custom-painted Jade Ink segmented navigation used for the Hawk-Eye top views (统计 / 简易列表 / 详细列表)
 * and the bottom chart groups. It replaces the legacy JTabbedPane tab strips (those panes keep their content
 * and change listeners; this bar just drives {@code setSelectedIndex}).
 */
public final class HawkEyeSegmentedBar extends JPanel {

  public static final int HEIGHT = 38;

  /** Selection callback; index is the new selected item. */
  public interface Listener {
    void selected(int index);
  }

  private String[] items = new String[0];
  private int selectedIndex;
  private int hoverIndex = -1;
  private int[] xs = new int[0];
  private int[] ws = new int[0];
  private int lastLayoutWidth = -1;
  private final List<Listener> listeners = new ArrayList<Listener>();

  public HawkEyeSegmentedBar() {
    this(new ArrayList<String>());
  }

  public HawkEyeSegmentedBar(List<String> items) {
    super(null);
    setOpaque(false);
    setFocusable(false);
    setDoubleBuffered(true);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    setItems(items);
    MouseAdapter mouse =
        new MouseAdapter() {
          @Override
          public void mouseMoved(MouseEvent e) {
            int idx = indexAt(e.getX(), e.getY());
            if (idx != hoverIndex) {
              hoverIndex = idx;
              repaint();
            }
          }

          @Override
          public void mouseExited(MouseEvent e) {
            if (hoverIndex != -1) {
              hoverIndex = -1;
              repaint();
            }
          }

          @Override
          public void mousePressed(MouseEvent e) {
            int idx = indexAt(e.getX(), e.getY());
            if (idx >= 0) {
              setSelectedIndex(idx, true);
            }
          }
        };
    addMouseListener(mouse);
    addMouseMotionListener(mouse);
  }

  public void setItems(List<String> newItems) {
    List<String> safe = newItems == null ? new ArrayList<String>() : newItems;
    items = safe.toArray(new String[0]);
    if (selectedIndex >= items.length) selectedIndex = Math.max(0, items.length - 1);
    lastLayoutWidth = -1;
    revalidate();
    repaint();
  }

  public int getItemCount() {
    return items.length;
  }

  public String getItemLabel(int i) {
    return i >= 0 && i < items.length ? items[i] : "";
  }

  public int getSelectedIndex() {
    return selectedIndex;
  }

  public void addListener(Listener l) {
    if (l != null && !listeners.contains(l)) listeners.add(l);
  }

  /** Programmatic sync from the backing JTabbedPane; does not notify listeners (avoids feedback loops). */
  public void syncSelectedIndex(int index) {
    if (index < 0 || index >= items.length || index == selectedIndex) return;
    selectedIndex = index;
    repaint();
  }

  public void setSelectedIndex(int index, boolean notify) {
    if (index < 0 || index >= items.length) return;
    boolean changed = index != selectedIndex;
    selectedIndex = index;
    repaint();
    if (notify && changed) {
      for (int i = 0; i < listeners.size(); i++) listeners.get(i).selected(index);
      if (index != selectedIndex) repaint();
    }
  }

  /** Returns the item index under a local (x,y) point, or -1. */
  public int indexAt(int x, int y) {
    if (y < 0 || y > getHeight()) return -1;
    layoutItems();
    for (int i = 0; i < xs.length; i++) {
      if (x >= xs[i] && x < xs[i] + ws[i]) return i;
    }
    return -1;
  }

  @Override
  public Dimension getPreferredSize() {
    return new Dimension(Math.max(200, naturalWidth()), HEIGHT);
  }

  private int naturalWidth() {
    String[] it = items;
    Font f = HawkEyeTheme.font(Font.BOLD, 12);
    int total = 0;
    for (String s : it) total += measure(s, f) + 26;
    total += Math.max(0, it.length - 1) * 5;
    return total + 4;
  }

  private static int measure(String s, Font f) {
    java.awt.image.BufferedImage img =
        new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      g.setFont(f);
      return g.getFontMetrics().stringWidth(s == null ? "" : s);
    } finally {
      g.dispose();
    }
  }

  private void layoutItems() {
    int w = getWidth();
    if (w <= 0) return;
    if (w == lastLayoutWidth && xs.length == items.length) return;
    lastLayoutWidth = w;
    int n = items.length;
    xs = new int[n];
    ws = new int[n];
    if (n == 0) return;
    Font f = HawkEyeTheme.font(Font.BOLD, 12);
    int[] tw = new int[n];
    int sumTw = 0;
    for (int i = 0; i < n; i++) {
      tw[i] = Math.min(measure(items[i], f), Math.max(20, w - 24));
      sumTw += tw[i];
    }
    int gap = 5;
    int avail = Math.max(40, w - 4);
    int space = avail - gap * (n - 1);
    int[] bw = new int[n];
    if (space >= sumTw + 12 * n) {
      int extra = space - sumTw;
      for (int i = 0; i < n; i++) {
        bw[i] = tw[i] + extra / n + (i < extra % n ? 1 : 0);
      }
    } else if (space > sumTw) {
      int extra = space - sumTw;
      for (int i = 0; i < n; i++) bw[i] = tw[i] + extra / n + (i < extra % n ? 1 : 0);
    } else {
      // very narrow: shrink proportionally and clip labels with ellipsis
      double scale = space / (double) Math.max(1, sumTw);
      int used = 0;
      for (int i = 0; i < n; i++) {
        bw[i] = Math.max(26, (int) Math.floor(tw[i] * scale));
        used += bw[i];
      }
      int over = used - space;
      while (over > 0) {
        boolean cut = false;
        for (int i = n - 1; i >= 0 && over > 0; i--) {
          if (bw[i] > 26) {
            bw[i]--;
            over--;
            cut = true;
          }
        }
        if (!cut) break;
      }
    }
    int total = gap * (n - 1);
    for (int i = 0; i < n; i++) total += bw[i];
    int x = Math.max(2, (w - total) / 2);
    for (int i = 0; i < n; i++) {
      xs[i] = x;
      ws[i] = bw[i];
      x += bw[i] + gap;
    }
  }

  @Override
  public void doLayout() {
    layoutItems();
  }

  @Override
  protected void paintComponent(Graphics g0) {
    if (getWidth() <= 0 || getHeight() <= 0) return;
    layoutItems();
    Graphics2D g = (Graphics2D) g0.create();
    try {
      HawkEyeTheme.prepare(g);
      int h = getHeight();
      int ph = 28;
      int py = (h - ph) / 2;
      Font f = HawkEyeTheme.font(Font.BOLD, 12);
      FontMetrics fm = g.getFontMetrics(f);
      for (int i = 0; i < items.length; i++) {
        boolean sel = i == selectedIndex;
        boolean hov = i == hoverIndex;
        RoundRectangle2D pill = new RoundRectangle2D.Float(xs[i], py, ws[i], ph, 10, 10);
        if (sel) {
          g.setColor(HawkEyeTheme.ACCENT_DEEP);
          g.fill(pill);
          g.setColor(new Color(94, 234, 212, 130));
          g.setStroke(new BasicStroke(1f));
          g.draw(pill);
        } else if (hov) {
          g.setColor(new Color(255, 255, 255, 18));
          g.fill(pill);
          g.setColor(new Color(255, 255, 255, 34));
          g.setStroke(new BasicStroke(1f));
          g.draw(pill);
        }
        g.setFont(f);
        g.setColor(sel ? new Color(0xF0FDFA) : (hov ? HawkEyeTheme.PALE : HawkEyeTheme.MUTED));
        String t = items[i] == null ? "" : items[i];
        int tw = fm.stringWidth(t);
        int maxTextW = Math.max(10, ws[i] - 10);
        if (tw > maxTextW) {
          t = HawkEyeTheme.clippedTextMeasure(t, maxTextW, fm);
          tw = fm.stringWidth(t);
        }
        g.drawString(t, xs[i] + (ws[i] - tw) / 2, py + (ph - fm.getHeight()) / 2 + fm.getAscent());
      }
    } finally {
      g.dispose();
    }
  }
}
