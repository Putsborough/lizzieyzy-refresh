package featurecat.lizzie.ui.refresh;

import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import featurecat.lizzie.Config;
import featurecat.lizzie.Lizzie;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/**
 * The visual layer of LizzieYzy Refresh. It only changes Swing defaults and
 * adds gentle motion; game logic, engines, SGF rules and all command handlers
 * stay in the original classes.
 */
public final class RefreshTheme {
  public static final ColorUIResource ACCENT = new ColorUIResource(0x0F766E);
  private static final ColorUIResource SURFACE = new ColorUIResource(0xF5F8FA);
  private static final ColorUIResource SURFACE_STRONG = new ColorUIResource(0xFFFFFF);
  private static final ColorUIResource LINE = new ColorUIResource(0xD6E0E5);
  private static final ColorUIResource MUTED = new ColorUIResource(0x8A9DA8);
  private static final ColorUIResource ACCENT_SOFT = new ColorUIResource(0xE4F4F1);
  private static final ColorUIResource ACCENT_PRESSED = new ColorUIResource(0xCCEAE5);
  private static final ColorUIResource INK = new ColorUIResource(0x1A2A33);

  private RefreshTheme() {}

  public static void install(Config config) {
    try {
      System.setProperty("awt.useSystemAAFontSettings", "on");
      System.setProperty("swing.aatext", "true");
      Map<String, String> extra = new HashMap<String, String>();
      extra.put("@accentBaseColor", "#0F766E");
      extra.put("@accentBase2Color", "#2BB5A5");
      extra.put("@background", "#F5F8FA");
      extra.put("@foreground", "#1A2A33");
      extra.put("@componentBackground", "#FFFFFF");
      extra.put("@disabledForeground", "#8A9DA8");
      // The original MenuBar has many entries and must keep its own row.
      // FlatLaf's embedded title/menu bar clips them, so use native window
      // decorations and the conventional separate menu row.
      extra.put("TitlePane.useWindowDecorations", "false");
      extra.put("TitlePane.menuBarEmbedded", "false");
      FlatLaf.setGlobalExtraDefaults(extra);
      if (config != null && config.useJavaLooks) {
        FlatIntelliJLaf.setup();
      } else {
        FlatLightLaf.setup();
      }
    } catch (Throwable error) {
      error.printStackTrace();
    }
    applyDefaults();
  }

  private static void applyDefaults() {
    UIManager.put("Component.arc", Integer.valueOf(12));
    UIManager.put("Button.arc", Integer.valueOf(14));
    UIManager.put("TextComponent.arc", Integer.valueOf(10));
    UIManager.put("ScrollBar.thumbArc", Integer.valueOf(999));
    UIManager.put("ScrollBar.width", Integer.valueOf(14));
    UIManager.put("ScrollBar.thumbInsets", new Insets(3, 3, 3, 3));
    UIManager.put("ScrollBar.showButtons", Boolean.FALSE);
    UIManager.put("Component.focusWidth", Integer.valueOf(1));
    UIManager.put("Component.innerFocusWidth", Integer.valueOf(1));
    UIManager.put("Component.arrowType", "chevron");
    UIManager.put("Table.showHorizontalLines", Boolean.TRUE);
    UIManager.put("Table.selectionArc", Integer.valueOf(8));
    UIManager.put("TabbedPane.tabHeight", Integer.valueOf(34));
    UIManager.put("TabbedPane.tabArc", Integer.valueOf(10));
    UIManager.put("MenuItem.selectionArc", Integer.valueOf(8));
    UIManager.put("MenuBar.selectionArc", Integer.valueOf(8));
    UIManager.put("PopupMenu.borderCornerRadius", Integer.valueOf(12));
    UIManager.put("PopupMenu.borderWidth", Integer.valueOf(1));
    UIManager.put("TitlePane.useWindowDecorations", Boolean.FALSE);
    UIManager.put("TitlePane.menuBarEmbedded", Boolean.FALSE);

    UIManager.put("Component.borderColor", LINE);
    UIManager.put("Component.disabledBorderColor", new ColorUIResource(0xDDE5E9));
    UIManager.put("Component.focusedBorderColor", ACCENT);
    UIManager.put("Component.focusColor", new ColorUIResource(0x99D5CF));
    UIManager.put("Button.borderColor", LINE);
    UIManager.put("Button.hoverBorderColor", new ColorUIResource(0x7CC6BC));
    UIManager.put("Button.focusedBorderColor", ACCENT);
    UIManager.put("Button.focusedBackground", ACCENT_SOFT);
    UIManager.put("Button.hoverBackground", ACCENT_SOFT);
    UIManager.put("Button.pressedBackground", ACCENT_PRESSED);
    UIManager.put("Button.selectedBackground", ACCENT_PRESSED);
    UIManager.put("Button.default.background", ACCENT);
    UIManager.put("Button.default.foreground", new ColorUIResource(Color.WHITE));
    UIManager.put("Button.default.focusedBackground", new ColorUIResource(0x12857C));
    UIManager.put("Button.default.hoverBackground", new ColorUIResource(0x0D6B64));
    UIManager.put("Button.default.pressedBackground", new ColorUIResource(0x0A5751));
    UIManager.put("Button.default.borderColor", ACCENT);
    UIManager.put("Button.default.focusedBorderColor", ACCENT);
    UIManager.put("Button.toolbar.hoverBackground", ACCENT_SOFT);
    UIManager.put("Button.toolbar.pressedBackground", ACCENT_PRESSED);
    UIManager.put("Button.toolbar.selectedBackground", ACCENT_PRESSED);
    UIManager.put("Panel.background", SURFACE);
    UIManager.put("MenuBar.background", SURFACE_STRONG);
    UIManager.put("Menu.background", SURFACE_STRONG);
    UIManager.put("PopupMenu.background", SURFACE_STRONG);
    UIManager.put("ToolBar.background", SURFACE_STRONG);
    UIManager.put("ToolBar.borderColor", new ColorUIResource(0xE1EAEE));
    UIManager.put("ScrollPane.background", SURFACE_STRONG);
    UIManager.put("Table.background", SURFACE_STRONG);
    UIManager.put("List.background", SURFACE_STRONG);
    UIManager.put("OptionPane.background", SURFACE_STRONG);
    UIManager.put("TextField.background", SURFACE_STRONG);
    UIManager.put("TextArea.background", SURFACE_STRONG);
    UIManager.put("TextPane.background", SURFACE_STRONG);
    UIManager.put("EditorPane.background", SURFACE_STRONG);
    // Round 1: use the CJK-safe modern UI ramp (Microsoft YaHei UI / Segoe UI / Noto Sans …) for FlatLaf's
    // defaults instead of the legacy "Dialog.plain" placeholder. Sizes still follow Config.frameFontSize.
    String uiFamily = RefreshFonts.uiFamily();
    FontUIResource defaultFont = new FontUIResource(uiFamily, Font.PLAIN, Config.frameFontSize);
    UIManager.put("defaultFont", defaultFont);
    applyFont(defaultFont);
    UIManager.put("OptionPane.buttonFont", new FontUIResource(uiFamily, Font.PLAIN, Config.frameFontSize));
    UIManager.put("OptionPane.messageFont", new FontUIResource(uiFamily, Font.PLAIN, Config.frameFontSize));
    UIManager.put("ButtonUI", "featurecat.lizzie.ui.refresh.RefreshButtonUI");
    UIManager.put("ToggleButtonUI", "featurecat.lizzie.ui.refresh.RefreshToggleButtonUI");
    if (Lizzie.config != null) {
      // Make sure Windows' derived defaults (font/disabled colors) follow the refresh palette.
      FlatLaf.updateUI();
    }
    ToolTipManager.sharedInstance().setInitialDelay(450);
    ToolTipManager.sharedInstance().setDismissDelay(15000);
    RefreshMotion.install();
  }

  private static void applyFont(FontUIResource font) {
    Enumeration<Object> keys = UIManager.getDefaults().keys();
    while (keys.hasMoreElements()) {
      Object key = keys.nextElement();
      Object value = UIManager.get(key);
      if (value instanceof FontUIResource) UIManager.put(key, font);
    }
  }
}
