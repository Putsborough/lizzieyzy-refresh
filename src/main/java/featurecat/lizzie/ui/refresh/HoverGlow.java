package featurecat.lizzie.ui.refresh;

import com.formdev.flatlaf.ui.FlatUIUtils;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JToolBar;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Fades a soft accent tint in/out while a button is hovered. */
final class HoverGlow {
  private static final Color TINT = new Color(0x0F, 0x76, 0x6E);
  private final AbstractButton button;
  private final MouseAdapter listener;
  private Timer timer;
  private float glow;
  private float target;

  HoverGlow(AbstractButton button) {
    this.button = button;
    listener =
        new MouseAdapter() {
          @Override
          public void mouseEntered(MouseEvent event) {
            animateTo(1f);
          }

          @Override
          public void mouseExited(MouseEvent event) {
            animateTo(0f);
          }

          @Override
          public void mousePressed(MouseEvent event) {
            glow = Math.max(glow, 0.7f);
            button.repaint();
          }
        };
    button.addMouseListener(listener);
  }

  void dispose() {
    button.removeMouseListener(listener);
    if (timer != null) timer.stop();
    timer = null;
  }

  private void animateTo(float value) {
    target = value;
    if (timer == null) {
      timer =
          new Timer(
              16,
              new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent event) {
                  glow += (target - glow) * 0.28f;
                  if (Math.abs(target - glow) < 0.012f) {
                    glow = target;
                    ((Timer) event.getSource()).stop();
                  }
                  button.repaint();
                }
              });
      timer.setCoalesce(true);
    }
    if (!timer.isRunning()) timer.start();
  }

  void paint(Graphics graphics, JComponent component) {
    if (glow <= 0.01f || !button.isEnabled() || !button.isContentAreaFilled()) return;
    Graphics2D g = (Graphics2D) graphics.create();
    try {
      FlatUIUtils.setRenderingHints(g);
      int inset = SwingUtilities.getAncestorOfClass(JToolBar.class, button) == null ? 2 : 3;
      float arc = Math.max(6f, FlatUIUtils.getBorderArc(component));
      g.setColor(new Color(TINT.getRed(), TINT.getGreen(), TINT.getBlue(), Math.round(24f * glow)));
      g.fillRoundRect(
          inset,
          inset,
          Math.max(1, component.getWidth() - inset * 2),
          Math.max(1, component.getHeight() - inset * 2),
          Math.round(arc),
          Math.round(arc));
    } finally {
      g.dispose();
    }
  }
}
