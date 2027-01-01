import featurecat.lizzie.ui.workbench.StudioTopBar;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPopupMenu;

/** Headless smoke test for the new Studio top-bar chrome (task-10). */
public class StudioTopBarSmoke {
  private static int checks = 0;

  public static void main(String[] args) throws Exception {
    check("bar height constant", StudioTopBar.HEIGHT == 44);

    final StudioTopBar bar = new StudioTopBar();
    final int[] clicks = {0, 0, 0, 0, 0};
    bar.setActions(
        new Runnable() {
          public void run() {
            clicks[0]++;
          }
        },
        new Runnable() {
          public void run() {
            clicks[1]++;
          }
        },
        new Runnable() {
          public void run() {
            clicks[2]++;
          }
        },
        new Runnable() {
          public void run() {
            clicks[3]++;
          }
        });
    bar.setMenuProvider(
        new StudioTopBar.MenuProvider() {
          public JPopupMenu createMenu() {
            clicks[4]++;
            return null; // headless: built successfully but nothing to show
          }
        });
    bar.setChinese(false);
    bar.setContext(
        "Black vs White (W+R)", "refresh-demo.sgf", "KataGo  \u00b7  Pondering", true, false);
    check("context title stored", "Black vs White (W+R)".equals(bar.contextTitle()));
    check("engine stored", bar.engineText().contains("KataGo"));

    // ---- layout + paint at the compact default window width
    BufferedImage img = paint(bar, 1065);
    check("1065 compact layout", bar.isCompactLayout());
    check("compact open label", "Open".equals(bar.openButton().getText()));
    check("compact palette label", "Ctrl+K".equals(bar.paletteButton().getText()));
    check("compact analyze label", "Analyze".equals(bar.analyzeButton().getText()));
    checkButtonOrder(bar, 1065);
    check("bar paints dark ink background", isDark(img.getRGB(2, 2)));
    check("bar paints the jade brand/logo", countAccent(img) > 60);
    check("bar paints pale text", countPale(img) > 500);

    // ---- wide layout
    BufferedImage wide = paint(bar, 1680);
    check("1680 regular layout", !bar.isCompactLayout());
    check("wide open label", "Open SGF".equals(bar.openButton().getText()));
    check("wide palette label", bar.paletteButton().getText().contains("Ctrl+K"));
    check("wide palette label starts with Search", bar.paletteButton().getText().startsWith("Search"));
    checkButtonOrder(bar, 1680);
    check("wide paints dark ink background", isDark(wide.getRGB(2, 2)));
    check("wide paints pale text", countPale(wide) > 800);

    // ---- callbacks (real Swing buttons, non-focusable so board shortcuts survive)
    bar.openButton().doClick();
    bar.saveButton().doClick();
    bar.analyzeButton().doClick();
    bar.paletteButton().doClick();
    bar.overflowButton().doClick();
    check("open callback", clicks[0] == 1);
    check("save callback", clicks[1] == 1);
    check("analyze callback", clicks[2] == 1);
    check("palette callback", clicks[3] == 1);
    check("overflow menu provider called", clicks[4] == 1);
    check("buttons never steal keyboard focus", !bar.openButton().isFocusable()
        && !bar.saveButton().isFocusable()
        && !bar.analyzeButton().isFocusable()
        && !bar.paletteButton().isFocusable()
        && !bar.overflowButton().isFocusable());
    check("bar itself is non-focusable", !bar.isFocusable());

    // ---- localized label overrides (bundle keys StudioTopBar.*)
    bar.setLabels(
        "OPEN!", "O", "SAVE!", "ANALYZE!", "PAL!", "CK", "RF", "ot", "st", "at", "pt", "mt");
    paint(bar, 1680);
    check("override wide open label", "OPEN!".equals(bar.openButton().getText()));
    check("override palette label", "PAL!".equals(bar.paletteButton().getText()));
    paint(bar, 1065);
    check("override compact open label", "O".equals(bar.openButton().getText()));
    check("override compact palette label", "CK".equals(bar.paletteButton().getText()));
    check("override tooltip", "ot".equals(bar.openButton().getToolTipText()));

    // ---- null callbacks disable the matching buttons
    bar.setActions(null, null, null, null);
    check("null open callback disables Open", !bar.openButton().isEnabled());
    check("null palette callback disables palette", !bar.paletteButton().isEnabled());

    // ---- Chinese built-in labels (without bundle overrides)
    StudioTopBar cn = new StudioTopBar();
    cn.setActions(noop(), noop(), noop(), noop());
    cn.setChinese(true);
    cn.setContext("\u9ED1\u65B9 vs \u767D\u65B9", "demo.sgf", "\u672A\u52A0\u8F7D\u5F15\u64CE", false, true);
    BufferedImage cni = paint(cn, 1680);
    check("chinese open label", "\u6253\u5F00\u68CB\u8C31".equals(cn.openButton().getText()));
    check("chinese analyze label", "\u5206\u6790".equals(cn.analyzeButton().getText()));
    check("chinese bar paints", countPale(cni) > 800);
    // engine warning state (amber dot) must still paint something
    StudioTopBar warn = new StudioTopBar();
    warn.setActions(noop(), noop(), noop(), noop());
    warn.setChinese(false);
    warn.setContext("No game", "LizzieYzy Refresh", "No engine", false, true);
    BufferedImage wi = paint(warn, 1065);
    check("warning engine chip paints", countNonDark(wi) > 500);

    System.out.println("StudioTopBarSmoke OK: " + checks + " assertions passed");
  }

  private static Runnable noop() {
    return new Runnable() {
      public void run() {}
    };
  }

  private static void checkButtonOrder(StudioTopBar bar, int width) {
    JButton[] b = {
      bar.openButton(), bar.saveButton(), bar.analyzeButton(), bar.paletteButton(), bar.overflowButton()
    };
    for (int i = 0; i < b.length; i++) {
      Rectangle r = b[i].getBounds();
      check("button bounds positive " + i, r.width > 0 && r.height > 0);
      check("button inside bar " + i, r.x >= 0 && r.x + r.width <= width && r.y >= 0 && r.y + r.height <= StudioTopBar.HEIGHT);
      if (i > 0) {
        check("button order/gap " + i, r.x >= b[i - 1].getBounds().x + b[i - 1].getBounds().width + 3);
      }
    }
    check("brand left of buttons", bar.openButton().getBounds().x > 200);
  }

  private static BufferedImage paint(StudioTopBar bar, int width) {
    bar.setSize(width, StudioTopBar.HEIGHT);
    bar.doLayout();
    BufferedImage img = new BufferedImage(width, StudioTopBar.HEIGHT, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      bar.paint(g);
    } finally {
      g.dispose();
    }
    bar.doLayout();
    return img;
  }

  private static boolean isDark(int rgb) {
    Color c = new Color(rgb, true);
    return c.getAlpha() > 200 && c.getRed() < 40 && c.getGreen() < 60 && c.getBlue() < 75;
  }

  private static int countPale(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        if (c.getAlpha() > 100 && c.getRed() > 160 && c.getGreen() > 170) n++;
      }
    }
    return n;
  }

  private static int countAccent(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        if (c.getAlpha() > 120 && c.getGreen() > 100 && c.getGreen() > c.getRed() + 30) n++;
      }
    }
    return n;
  }

  private static int countNonDark(BufferedImage img) {
    int n = 0;
    for (int y = 0; y < img.getHeight(); y++) {
      for (int x = 0; x < img.getWidth(); x++) {
        Color c = new Color(img.getRGB(x, y), true);
        if (c.getAlpha() > 100 && (c.getRed() + c.getGreen() + c.getBlue()) > 150) n++;
      }
    }
    return n;
  }

  private static void check(String name, boolean ok) {
    checks++;
    if (!ok) throw new AssertionError("FAILED: " + name);
  }
}
