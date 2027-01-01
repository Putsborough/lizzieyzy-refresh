package featurecat.lizzie.ui.command;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenuItem;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;

/**
 * One searchable command backed by a real {@link JMenuItem} from the original menu bar.
 *
 * <p>The entry never copies or re-implements an action. Running it calls
 * {@link JMenuItem#doClick(int)} with {@code 0}, which fires the original action listeners,
 * {@code ItemListener}s, button-group selection and check-box state exactly like a mouse click
 * on the original menu would. Entries are snapshots of labels/paths at collection time, while
 * {@link #isEnabled()}, {@link #isSelected()} and {@link #isRunnable()} are read live from the
 * item so a stale snapshot cannot bypass the original enabled/visible state.
 */
public final class CommandEntry {
  static final String PATH_SEPARATOR = " \u203a ";

  private final JMenuItem item;
  private final List<String> pathSegments;
  private final String rawLabel;
  private final String title;
  private final String shortcutHint;
  private final String acceleratorText;
  private final KeyStroke accelerator;
  private final String tooltip;
  private final List<String> keywords;
  private final String actionCommand;
  private final int order;
  private final boolean reachableInMenu;

  private final String normalizedTitle;
  private final String normalizedLabel;
  private final String normalizedShortcut;
  private final String normalizedPath;
  private final String normalizedFullPath;
  private final String normalizedKeywords;
  private final String normalizedTooltip;
  private final String normalizedActionCommand;

  CommandEntry(
      JMenuItem item,
      List<String> pathSegments,
      String rawLabel,
      String title,
      String shortcutHint,
      KeyStroke accelerator,
      String tooltip,
      List<String> keywords,
      String actionCommand,
      int order,
      boolean reachableInMenu) {
    this.item = item;
    this.pathSegments = Collections.unmodifiableList(new ArrayList<String>(pathSegments));
    this.rawLabel = rawLabel == null ? "" : rawLabel;
    this.title = title == null || title.isEmpty() ? this.rawLabel : title;
    this.shortcutHint = shortcutHint;
    this.accelerator = accelerator;
    this.acceleratorText = acceleratorText(accelerator);
    this.tooltip = tooltip;
    this.keywords = Collections.unmodifiableList(new ArrayList<String>(keywords));
    this.actionCommand = actionCommand;
    this.order = order;
    this.reachableInMenu = reachableInMenu;

    String path = joinPath(this.pathSegments);
    String visibleShortcut = getShortcut();
    this.normalizedTitle = normalizeSearch(this.title);
    this.normalizedLabel = normalizeSearch(this.rawLabel);
    this.normalizedShortcut = normalizeSearch(visibleShortcut == null ? "" : visibleShortcut);
    this.normalizedPath = normalizeSearch(path);
    this.normalizedFullPath = normalizeSearch(joinPath(this.pathSegments, this.title));
    StringBuilder keywordBuilder = new StringBuilder();
    for (String keyword : this.keywords) {
      if (keyword == null || keyword.trim().isEmpty()) continue;
      if (keywordBuilder.length() > 0) keywordBuilder.append(' ');
      keywordBuilder.append(keyword);
    }
    this.normalizedKeywords = normalizeSearch(keywordBuilder.toString());
    this.normalizedTooltip = normalizeSearch(tooltip == null ? "" : tooltip);
    this.normalizedActionCommand = normalizeSearch(actionCommand == null ? "" : actionCommand);
  }

  /** The original item. Exposed for integration code that needs its identity; do not replace it. */
  public JMenuItem getItem() {
    return item;
  }

  /** Raw label text exactly as returned by {@link JMenuItem#getText()} (may include a shortcut hint). */
  public String getLabel() {
    return rawLabel;
  }

  /** Label with one or more recognised trailing shortcut hints removed, for clean display. */
  public String getTitle() {
    return title;
  }

  /** UTF-8 menu path from the top-level menu down to the leaf's parent, e.g. {@code View › Panel}. */
  public String getPath() {
    return joinPath(pathSegments);
  }

  /** Cleaned menu labels of the ancestors, from top-level menu to the leaf's parent. */
  public List<String> getPathSegments() {
    return pathSegments;
  }

  /** Full cleaned path including this command's title. */
  public String getFullPath() {
    return joinPath(pathSegments, title);
  }

  /**
   * Shortcut shown to the user: a real Swing accelerator if one is set, otherwise the shortcut hint
   * that was printed in the original menu label (for example {@code Ctrl+Shift+S}). May be null.
   */
  public String getShortcut() {
    if (acceleratorText != null && !acceleratorText.isEmpty()) return acceleratorText;
    if (shortcutHint != null && !shortcutHint.isEmpty()) return shortcutHint;
    return null;
  }

  /** The shortcut hint extracted from the original label, if any. Null when the label had none. */
  public String getShortcutHint() {
    return shortcutHint;
  }

  /** Swing accelerator set on the item via {@code setAccelerator}, if any. */
  public KeyStroke getAccelerator() {
    return accelerator;
  }

  /** Plain-text tooltip from the item, if any. */
  public String getTooltip() {
    return tooltip;
  }

  /** Search-only curated keywords and synonyms (the inventory's bilingual feature vocabulary). */
  public List<String> getKeywords() {
    return keywords;
  }

  /** The item's action command, if the original item set one. */
  public String getActionCommand() {
    return actionCommand;
  }

  /** Stable menu-order index; used as the tie-breaker after search score. */
  public int getOrder() {
    return order;
  }

  /** True for check-box menu items (including the original JFontCheckBoxMenuItem subclass). */
  public boolean isCheckItem() {
    return item instanceof JCheckBoxMenuItem;
  }

  /** True for radio-button menu items (the original app mostly uses checkable items for toggles). */
  public boolean isRadioItem() {
    return item instanceof JRadioButtonMenuItem;
  }

  /** Current check/radio state read live from the original item. */
  public boolean isSelected() {
    return (item instanceof JCheckBoxMenuItem && ((JCheckBoxMenuItem) item).isSelected())
        || (item instanceof JRadioButtonMenuItem && ((JRadioButtonMenuItem) item).isSelected());
  }

  /** Live enabled state of the original item. */
  public boolean isEnabled() {
    return item.isEnabled();
  }

  /**
   * Whether the item was visible through visible, enabled ancestor menus when collected. Items that
   * are hidden by the original dynamic menu state are still indexed (shown dimmed) but are never run.
   */
  public boolean isVisibleInMenu() {
    return reachableInMenu;
  }

  /** True only when the original item is enabled and was reachable (visible) in the menu tree. */
  public boolean isRunnable() {
    return reachableInMenu && item.isEnabled();
  }

  /**
   * Runs the original menu item with {@code doClick(0)}. This preserves action listeners,
   * check-box toggling and radio-button group selection. Disabled/hidden items are skipped and
   * return false; they are never invoked.
   */
  public boolean invoke() {
    if (!isRunnable()) return false;
    item.doClick(0);
    return true;
  }

  String getNormalizedTitle() {
    return normalizedTitle;
  }

  String getNormalizedLabel() {
    return normalizedLabel;
  }

  String getNormalizedShortcut() {
    return normalizedShortcut;
  }

  String getNormalizedPath() {
    return normalizedPath;
  }

  String getNormalizedFullPath() {
    return normalizedFullPath;
  }

  String getNormalizedKeywords() {
    return normalizedKeywords;
  }

  String getNormalizedTooltip() {
    return normalizedTooltip;
  }

  String getNormalizedActionCommand() {
    return normalizedActionCommand;
  }

  @Override
  public String toString() {
    String shortcut = getShortcut();
    return getFullPath()
        + (shortcut == null ? "" : " [" + shortcut + "]")
        + (isRunnable() ? "" : " (unavailable)");
  }

  // ---------------------------------------------------------------------------------------------
  // Text helpers (package-private; shared by CommandIndex and the palette UI)
  // ---------------------------------------------------------------------------------------------

  /**
   * Splits a raw menu label into a clean title and the trailing shortcut hint printed in the
   * original label. The original app mostly advertises shortcuts as "(O)" / "(Ctrl+S)" text rather
   * than Swing accelerators, so both are supported.
   */
  static String[] splitShortcut(String raw) {
    String title = raw == null ? "" : raw.trim();
    String shortcut = null;
    while (title.endsWith(")")) {
      int open = matchingOpenParen(title);
      if (open < 0) break;
      String group = title.substring(open + 1, title.length() - 1).trim();
      if (!isShortcutGroup(group)) break;
      if (shortcut == null) shortcut = cleanShortcut(group);
      title = title.substring(0, open).trim();
    }
    if (title.isEmpty() && raw != null) title = raw.trim();
    return new String[] {title, shortcut};
  }

  private static int matchingOpenParen(String text) {
    int depth = 0;
    for (int i = text.length() - 1; i >= 0; i--) {
      char c = text.charAt(i);
      if (c == ')') depth++;
      else if (c == '(') {
        depth--;
        if (depth == 0) return i;
      }
    }
    return -1;
  }

  private static boolean isShortcutGroup(String group) {
    if (group.isEmpty() || group.length() > 36) return false;
    String lower = group.toLowerCase(Locale.ROOT);
    if (lower.contains("ctrl")
        || lower.contains("crtl")
        || lower.contains("alt")
        || lower.contains("shift")
        || lower.contains("shif")
        || lower.contains("meta")) {
      return true;
    }
    if (lower.equals("space")
        || lower.equals("enter")
        || lower.equals("return")
        || lower.equals("home")
        || lower.equals("end")
        || lower.equals("delete")
        || lower.equals("backspace")
        || lower.equals("esc")
        || lower.equals("escape")
        || lower.equals("tab")
        || lower.equals("pageup")
        || lower.equals("pagedown")) {
      return true;
    }
    if (group.matches("[A-Z]") || group.matches("[Ff][0-9]{1,2}")) return true;
    if (group.matches("[\u2190-\u2193]")) return true;
    if (lower.contains("numpad")) return true;
    return false;
  }

  private static String cleanShortcut(String group) {
    String cleaned = group.trim().replaceAll("(?i)crtl", "Ctrl");
    cleaned = cleaned.replaceAll("(?i)\\bshif\\b", "Shift");
    cleaned = cleaned.replaceAll("\\s*\\+\\s*", "+");
    return cleaned;
  }

  /** Friendly text for a real Swing accelerator (null when the stroke is null). */
  static String acceleratorText(KeyStroke stroke) {
    if (stroke == null) return null;
    int modifiers = stroke.getModifiers();
    int keyCode = stroke.getKeyCode();
    char keyChar = stroke.getKeyChar();
    StringBuilder text = new StringBuilder();
    if ((modifiers & InputEvent.CTRL_DOWN_MASK) != 0) text.append("Ctrl+");
    if ((modifiers & InputEvent.META_DOWN_MASK) != 0) text.append("Meta+");
    if ((modifiers & InputEvent.ALT_DOWN_MASK) != 0) text.append("Alt+");
    if ((modifiers & InputEvent.SHIFT_DOWN_MASK) != 0) text.append("Shift+");
    if (keyCode != 0) {
      text.append(KeyEvent.getKeyText(keyCode));
    } else if (keyChar != KeyEvent.CHAR_UNDEFINED) {
      text.append(Character.toUpperCase(keyChar));
    } else {
      return null;
    }
    String result = text.toString().trim();
    return result.isEmpty() ? null : result;
  }

  /**
   * Case/width/punctuation-insensitive search normalisation that keeps Latin, digits, CJK letters
   * and the '+' of shortcut combinations (so "Ctrl+S" survives as one searchable token).
   */
  static String normalizeSearch(String value) {
    if (value == null) return "";
    String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    StringBuilder out = new StringBuilder(normalized.length());
    boolean pendingSpace = false;
    for (int i = 0; i < normalized.length(); ) {
      int cp = normalized.codePointAt(i);
      i += Character.charCount(cp);
      if (Character.isLetterOrDigit(cp) || cp == '+') {
        if (pendingSpace && out.length() > 0) out.append(' ');
        pendingSpace = false;
        out.appendCodePoint(cp);
      } else {
        pendingSpace = true;
      }
    }
    return out.toString();
  }

  private static String joinPath(List<String> segments) {
    if (segments == null || segments.isEmpty()) return "";
    StringBuilder builder = new StringBuilder();
    for (String segment : segments) {
      if (segment == null || segment.isEmpty()) continue;
      if (builder.length() > 0) builder.append(PATH_SEPARATOR);
      builder.append(segment);
    }
    return builder.toString();
  }

  private static String joinPath(List<String> segments, String title) {
    String path = joinPath(segments);
    if (path.isEmpty()) return title == null ? "" : title;
    return path + PATH_SEPARATOR + (title == null ? "" : title);
  }
}
