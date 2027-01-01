import featurecat.lizzie.ui.refresh.RefreshTheme;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.swing.JButton;

/** Dependency-free smoke check for the UI-only refresh layer. */
public class RefreshSmoke {
  public static void main(String[] args) throws Exception {
    ResourceBundle bundle =
        ResourceBundle.getBundle("l10n.DisplayStrings", Locale.SIMPLIFIED_CHINESE);
    if (!"LizzieYzy Refresh".equals(bundle.getString("LizzieFrame.title"))) {
      throw new AssertionError("refresh window title was not loaded");
    }

    RefreshTheme.install(null);
    JButton button = new JButton("Refresh smoke");
    if (!button.getUI().getClass().getName().contains("RefreshButtonUI")) {
      throw new AssertionError("refresh ButtonUI was not installed: " + button.getUI().getClass());
    }
    button.setSize(button.getPreferredSize());
    BufferedImage before =
        new BufferedImage(button.getWidth(), button.getHeight(), BufferedImage.TYPE_INT_ARGB);
    Graphics2D g0 = before.createGraphics();
    button.paint(g0);
    g0.dispose();

    button.dispatchEvent(
        new MouseEvent(
            button, MouseEvent.MOUSE_ENTERED, System.currentTimeMillis(), 0, 4, 4, 0, false));
    Thread.sleep(350);
    BufferedImage after =
        new BufferedImage(button.getWidth(), button.getHeight(), BufferedImage.TYPE_INT_ARGB);
    Graphics2D g1 = after.createGraphics();
    button.paint(g1);
    g1.dispose();
    if (before.getRGB(button.getWidth() - 5, button.getHeight() / 2)
        == after.getRGB(button.getWidth() - 5, button.getHeight() / 2)) {
      throw new AssertionError("hover glow did not change the rendered button");
    }
    System.out.println("RefreshSmoke OK: title, FlatLaf ButtonUI and hover animation verified");
  }
}
