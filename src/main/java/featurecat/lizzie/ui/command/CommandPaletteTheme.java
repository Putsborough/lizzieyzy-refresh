package featurecat.lizzie.ui.command;

import java.awt.Color;

/** Jade / Studio dark-glass tokens for the command palette overlay (matches docs/team palette notes). */
final class CommandPaletteTheme {
  private CommandPaletteTheme() {}

  static final Color BG_TOP = new Color(0x0E252C);
  static final Color BG_BOTTOM = new Color(0x09131F);
  static final Color BG_OUTER = new Color(0x071017);
  static final Color BORDER = new Color(0x21434B);
  static final Color BORDER_TOP = new Color(0x2C5A61);

  static final Color ACCENT = new Color(0x2BB5A5);
  static final Color ACCENT_DEEP = new Color(0x0F766E);
  static final Color ACCENT_BRIGHT = new Color(0x7FE3D8);

  static final Color TEXT = new Color(0xEAF3F3);
  static final Color TEXT_STRONG = new Color(0xFFFFFF);
  static final Color MUTED = new Color(0x91A7B1);
  static final Color MUTED_SOFT = new Color(0x6F8792);
  static final Color DISABLED = new Color(0x5F7681);

  static final Color SELECTION = new Color(0x123B3C);
  static final Color SELECTION_BORDER = new Color(0x2BB5A5);
  static final Color SELECTION_TEXT = new Color(0xB7D9D5);
  static final Color SELECTION_MUTED = new Color(0x8FC6C1);

  static final Color INPUT_BG = new Color(0x07151C);
  static final Color INPUT_BORDER = new Color(0x23434C);
  static final Color INPUT_PLACEHOLDER = new Color(0x738B96);

  static final Color BADGE_BG = new Color(255, 255, 255, 14);
  static final Color BADGE_BG_SELECTED = new Color(43, 181, 165, 44);
  static final Color BADGE_BORDER = new Color(255, 255, 255, 26);
  static final Color BADGE_TEXT = new Color(0xB8E6DF);

  static final Color FOOTER_SEPARATOR = new Color(255, 255, 255, 22);
  static final Color UNAVAILABLE = new Color(0xE3B584);

  static Color alpha(Color color, int alpha) {
    int a = Math.max(0, Math.min(255, alpha));
    return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
  }
}
