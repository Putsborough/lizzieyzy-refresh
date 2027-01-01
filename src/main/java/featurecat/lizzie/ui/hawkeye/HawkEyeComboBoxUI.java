package featurecat.lizzie.ui.hawkeye;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicComboBoxUI;

/** Minimal dark Jade combo box UI (used for the Hawk-Eye branch selector) – replaces FlatLaf's light field. */
public final class HawkEyeComboBoxUI extends BasicComboBoxUI {

  @Override
  protected JButton createArrowButton() {
    JButton b = new JButton(HawkEyeTheme.chevronDown());
    b.setBorder(null);
    b.setContentAreaFilled(false);
    b.setFocusable(false);
    b.setOpaque(false);
    b.setPreferredSize(new Dimension(20, 20));
    return b;
  }

  @Override
  public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
    if (bounds == null || g == null) return;
    g.setColor(HawkEyeTheme.INPUT_BG);
    g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
  }

  @Override
  public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
    if (g == null || bounds == null) return;
    Graphics2D g2 = (Graphics2D) g.create();
    try {
      HawkEyeTheme.prepare(g2);
      String t = "";
      try {
        Object sel = comboBox.getSelectedItem();
        t = sel == null ? "" : sel.toString();
      } catch (Throwable ignored) {
      }
      int maxW = Math.max(10, bounds.width - 24);
      Font f = HawkEyeTheme.font(Font.PLAIN, 12);
      g2.setFont(f);
      FontMetrics fm = g2.getFontMetrics();
      String tt = HawkEyeTheme.clippedTextMeasure(t, maxW, fm);
      g2.setColor(HawkEyeTheme.PALE);
      g2.drawString(tt, bounds.x + 7, bounds.y + (bounds.height - fm.getHeight()) / 2 + fm.getAscent());
    } finally {
      g2.dispose();
    }
  }

  @Override
  protected Dimension getDefaultSize() {
    return new Dimension(78, 26);
  }
}
