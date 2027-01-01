package featurecat.lizzie.ui.refresh;

import com.formdev.flatlaf.ui.FlatButtonUI;
import java.awt.Graphics;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;

/** FlatLaf button painting plus a short, fade-out accent glow on hover. */
public class RefreshButtonUI extends FlatButtonUI {
  private HoverGlow hoverGlow;

  protected RefreshButtonUI() {
    super(false);
  }

  public static ComponentUI createUI(JComponent component) {
    return new RefreshButtonUI();
  }

  @Override
  public void installUI(JComponent component) {
    super.installUI(component);
    if (component instanceof AbstractButton) {
      hoverGlow = new HoverGlow((AbstractButton) component);
    }
  }

  @Override
  public void uninstallUI(JComponent component) {
    if (hoverGlow != null) {
      hoverGlow.dispose();
      hoverGlow = null;
    }
    super.uninstallUI(component);
  }

  @Override
  protected void paintBackground(Graphics graphics, JComponent component) {
    super.paintBackground(graphics, component);
    if (hoverGlow != null) hoverGlow.paint(graphics, component);
  }
}
