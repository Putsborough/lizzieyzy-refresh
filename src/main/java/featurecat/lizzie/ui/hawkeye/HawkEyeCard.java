package featurecat.lizzie.ui.hawkeye;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import javax.swing.JPanel;

/** Rounded Jade Ink card surface used by the Hawk-Eye shell (top view card, filter band, chart card). */
public final class HawkEyeCard extends JPanel {

  private final Color fill;
  private final int arc;
  private final boolean sheen;

  public HawkEyeCard(LayoutManager layout, Color fill) {
    this(layout, fill, 14, true);
  }

  public HawkEyeCard(LayoutManager layout, Color fill, int arc, boolean sheen) {
    super(layout);
    this.fill = fill;
    this.arc = arc;
    this.sheen = sheen;
    setOpaque(false);
  }

  @Override
  protected void paintComponent(Graphics g0) {
    if (getWidth() <= 0 || getHeight() <= 0) return;
    Graphics2D g = (Graphics2D) g0.create();
    try {
      HawkEyeTheme.prepare(g);
      HawkEyeTheme.paintCard(g, 0, 0, getWidth(), getHeight(), fill, arc, sheen);
    } finally {
      g.dispose();
    }
  }
}
