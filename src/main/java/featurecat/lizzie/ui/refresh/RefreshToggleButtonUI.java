package featurecat.lizzie.ui.refresh;

import com.formdev.flatlaf.ui.FlatToggleButtonUI;
import java.awt.Graphics;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;

/** Toggle-button variant of the refreshed hover motion. */
public class RefreshToggleButtonUI extends FlatToggleButtonUI {
  private HoverGlow hoverGlow;

  protected RefreshToggleButtonUI() {
    super(false);
  }

  public static ComponentUI createUI(JComponent component) {
    return new RefreshToggleButtonUI();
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
