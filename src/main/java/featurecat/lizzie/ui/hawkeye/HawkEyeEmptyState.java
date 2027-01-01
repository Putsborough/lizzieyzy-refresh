package featurecat.lizzie.ui.hawkeye;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.JLayer;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.plaf.LayerUI;

/**
 * Empty-state overlay for the Hawk-Eye tables and charts: a quiet jade ring badge + a clear title/hint instead
 * of a blank dark rectangle. For tables it is installed as a {@link JLayer} over the scroll pane and only paints
 * while the table model has zero rows, so live analysis updates simply make it disappear.
 */
public final class HawkEyeEmptyState {

  private HawkEyeEmptyState() {}

  private static String title(boolean chinese) {
    return chinese ? "\u6682\u65E0\u9E70\u773C\u6570\u636E" : "No Hawk-Eye data yet";
  }

  private static String hint(boolean chinese) {
    return chinese
        ? "\u6253\u5F00\u5E26\u6709 AI \u5206\u6790\u7684\u5BF9\u5C40\uFF0C\u6216\u5148\u8FD0\u884C\u5206\u6790 \u2014\u2014 \u8D85\u7EA7\u9E70\u773C\u4F1A\u81EA\u52A8\u6C47\u603B\u6F0F\u7740\u3001\u543B\u5408\u7387\u4E0E\u66F2\u7EBF\u3002"
        : "Load a game with AI analysis, or run analysis first \u2014 Hawk-Eye will summarise blunders, match rates and curves.";
  }

  /** Paints the centred empty state inside the given rectangle (already translated to the target component). */
  public static void paint(Graphics2D g0, int x, int y, int w, int h, boolean chinese) {
    if (w < 80 || h < 70) return;
    Graphics2D g = (Graphics2D) g0.create();
    try {
      HawkEyeTheme.prepare(g);
      int cx = x + w / 2;
      int cy = y + h / 2;
      // jade ring badge
      int r = 19;
      g.setColor(new Color(45, 212, 191, 20));
      g.fillOval(cx - r - 5, cy - 46 - 5, (r + 5) * 2, (r + 5) * 2);
      g.setColor(new Color(45, 212, 191, 120));
      g.setStroke(new java.awt.BasicStroke(1.6f));
      g.drawOval(cx - r, cy - 46 - r, r * 2, r * 2);
      g.setColor(new Color(94, 234, 212, 200));
      g.fillOval(cx - 6, cy - 46 - 6, 12, 12);
      g.setColor(new Color(7, 20, 26, 210));
      g.fillOval(cx - 2, cy - 46 - 2, 4, 4);

      Font tf = HawkEyeTheme.font(Font.BOLD, 15);
      Font hf = HawkEyeTheme.font(Font.PLAIN, 11);
      g.setFont(tf);
      g.setColor(HawkEyeTheme.PALE);
      FontMetrics tm = g.getFontMetrics();
      String t = title(chinese);
      g.drawString(t, cx - tm.stringWidth(t) / 2, cy);
      g.setFont(hf);
      g.setColor(HawkEyeTheme.MUTED);
      FontMetrics hm = g.getFontMetrics();
      String hint = HawkEyeTheme.clippedTextMeasure(hint(chinese), Math.max(120, w - 60), hm);
      g.drawString(hint, cx - hm.stringWidth(hint) / 2, cy + 22);
    } finally {
      g.dispose();
    }
  }

  /** LayerUI that paints the empty state while the wrapped JTable has zero rows. */
  private static final class EmptyLayer extends LayerUI<JScrollPane> {
    private final boolean chinese;

    EmptyLayer(boolean chinese) {
      this.chinese = chinese;
    }

    @Override
    public void paint(Graphics g, JComponent c) {
      super.paint(g, c);
      if (!(c instanceof JLayer)) return;
      Object v = ((JLayer<?>) c).getView();
      if (!(v instanceof JScrollPane)) return;
      JScrollPane sp = (JScrollPane) v;
      java.awt.Component view = sp.getViewport().getView();
      if (view instanceof JTable && ((JTable) view).getRowCount() > 0) return;
      if (view instanceof JTable && ((JTable) view).getRowCount() == 0) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
          HawkEyeEmptyState.paint(g2, 0, 0, c.getWidth(), c.getHeight(), chinese);
        } finally {
          g2.dispose();
        }
      }
    }
  }

  /** Wraps a table scroll pane in a JLayer that shows the empty state when the table has no rows. */
  public static JLayer<JScrollPane> wrap(JScrollPane scrollpane, boolean chinese) {
    return new JLayer<JScrollPane>(scrollpane, new EmptyLayer(chinese));
  }

  /** Small helper to paint an empty state directly in a custom chart panel. */
  public static void paintPanel(Graphics g0, int w, int h, boolean chinese) {
    Graphics2D g = (Graphics2D) g0.create();
    try {
      paint(g, 0, 0, w, h, chinese);
    } finally {
      g.dispose();
    }
  }
}
