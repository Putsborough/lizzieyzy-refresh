package featurecat.lizzie.ui.command;

import java.awt.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JSeparator;
import javax.swing.KeyStroke;

/**
 * Traverses a live {@link JMenuBar} into searchable {@link CommandEntry} objects and ranks them
 * for a fuzzy query.
 *
 * <p>Nothing here caches menu contents between calls: {@link #collect(JMenuBar)} is cheap and is
 * run every time the palette opens, so dynamic engine menus, recent files, engine-game items and
 * runtime visibility states are picked up as the original app has them at that moment.
 */
public final class CommandIndex {
  private CommandIndex() {}

  // Weights for the field that satisfies each query token (greatest matching field wins).
  private static final int W_TITLE = 130;
  private static final int W_LABEL = 110;
  private static final int W_SHORTCUT = 105;
  private static final int W_KEYWORDS = 72;
  private static final int W_PATH = 68;
  private static final int W_TOOLTIP = 40;
  private static final int W_ACTION = 32;

  /**
   * Collects all leaf commands in the attached, currently visible top-level menus. Disabled
   * commands and commands hidden by dynamic item/sub-menu visibility are included (dimmed and not
   * runnable) so they remain discoverable; hidden top-level menus (for example an inactive
   * second-engine menu or QuickLinks) are skipped to avoid exposing dead commands.
   */
  public static List<CommandEntry> collect(JMenuBar menuBar) {
    return collect(menuBar, false);
  }

  /**
   * Same as {@link #collect(JMenuBar)}, optionally indexing hidden top-level menus as well. In that
   * mode their commands are still marked not runnable unless the original menu is actually
   * visible.
   */
  public static List<CommandEntry> collect(JMenuBar menuBar, boolean includeHiddenTopLevelMenus) {
    if (menuBar == null) return Collections.emptyList();
    List<CommandEntry> entries = new ArrayList<CommandEntry>();
    IdentityHashMap<JMenuItem, Boolean> seen = new IdentityHashMap<JMenuItem, Boolean>();
    int[] order = new int[] {0};
    for (int i = 0; i < menuBar.getMenuCount(); i++) {
      JMenu menu = menuBar.getMenu(i);
      if (menu == null) continue;
      if (!includeHiddenTopLevelMenus && !menu.isVisible()) continue;
      collectMenu(menu, Collections.<String>emptyList(), true, entries, seen, order);
    }
    return Collections.unmodifiableList(entries);
  }

  private static void collectMenu(
      JMenu menu,
      List<String> ancestors,
      boolean parentReachable,
      List<CommandEntry> entries,
      IdentityHashMap<JMenuItem, Boolean> seen,
      int[] order) {
    String menuLabel = CommandEntry.splitShortcut(menu.getText())[0];
    if (menuLabel.isEmpty()) menuLabel = fallbackLabel(menu, "Menu");
    List<String> path = new ArrayList<String>(ancestors);
    path.add(menuLabel);
    boolean reachable = parentReachable && menu.isVisible() && menu.isEnabled();

    Component[] components = menu.getMenuComponents();
    if (components == null) return;
    for (Component component : components) {
      if (component == null) continue;
      if (component instanceof JSeparator || component instanceof JPopupMenu.Separator) continue;
      if (component instanceof JMenu) {
        collectMenu((JMenu) component, path, reachable, entries, seen, order);
        continue;
      }
      if (!(component instanceof JMenuItem)) continue;
      JMenuItem item = (JMenuItem) component;
      if (seen.put(item, Boolean.TRUE) != null) continue;

      String rawLabel = item.getText();
      if (rawLabel == null || rawLabel.trim().isEmpty()) rawLabel = item.getActionCommand();
      String tooltip = plainTooltip(item.getToolTipText());
      if (rawLabel == null || rawLabel.trim().isEmpty()) rawLabel = tooltip;
      rawLabel = rawLabel == null ? "" : rawLabel.trim();
      String[] parsed = CommandEntry.splitShortcut(rawLabel);
      String title = parsed[0];
      if (title.isEmpty()) title = fallbackLabel(item, "Command");
      String hint = parsed[1];
      KeyStroke accelerator = item.getAccelerator();
      String actionCommand = item.getActionCommand();
      String acceleratorLabel = CommandEntry.acceleratorText(accelerator);
      List<String> keywords =
          CommandKeywords.enrich(
              path, rawLabel, title, tooltip, hint, acceleratorLabel, actionCommand);
      boolean itemReachable = reachable && item.isVisible();
      entries.add(
          new CommandEntry(
              item,
              path,
              rawLabel,
              title,
              hint,
              accelerator,
              tooltip,
              keywords,
              actionCommand,
              order[0]++,
              itemReachable));
    }
  }

  private static String fallbackLabel(JMenuItem item, String fallback) {
    String action = item.getActionCommand();
    if (action != null && !action.trim().isEmpty()) return action.trim();
    return fallback;
  }

  /** Removes HTML markup/entities from a menu tooltip so it is displayable and searchable. */
  private static String plainTooltip(String raw) {
    if (raw == null) return null;
    String text = raw.replaceAll("(?is)<[^>]+>", " ");
    text =
        text.replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'");
    text = text.replaceAll("\\s+", " ").trim();
    return text.isEmpty() ? null : text;
  }

  /**
   * Filters and ranks commands for a query. Spaces separate terms; every term must match the
   * title, raw label, path, shortcut, curated keywords, tooltip or action command. Matching is
   * case-insensitive, width-insensitive and tolerant of punctuation/hyphens; longer typos can
   * fall back to a low-weight subsequence match. An empty/blank query returns all entries in menu
   * order.
   */
  public static List<CommandEntry> search(List<CommandEntry> entries, String query) {
    if (entries == null || entries.isEmpty()) return Collections.emptyList();
    String normalizedQuery = CommandEntry.normalizeSearch(query);
    if (normalizedQuery.isEmpty()) return new ArrayList<CommandEntry>(entries);
    List<String> tokens = new ArrayList<String>();
    for (String token : normalizedQuery.split(" ")) {
      if (!token.isEmpty()) tokens.add(token);
    }
    if (tokens.isEmpty()) return new ArrayList<CommandEntry>(entries);

    List<Scored> scored = new ArrayList<Scored>();
    for (CommandEntry entry : entries) {
      int score = score(entry, tokens, normalizedQuery);
      if (score > 0) scored.add(new Scored(entry, score));
    }
    Collections.sort(
        scored,
        new Comparator<Scored>() {
          @Override
          public int compare(Scored a, Scored b) {
            if (a.score != b.score) return b.score - a.score;
            return a.entry.getOrder() - b.entry.getOrder();
          }
        });
    List<CommandEntry> result = new ArrayList<CommandEntry>(scored.size());
    for (Scored hit : scored) result.add(hit.entry);
    return result;
  }

  private static int score(CommandEntry entry, List<String> tokens, String query) {
    int total = 0;
    for (String token : tokens) {
      int best = 0;
      best = Math.max(best, fieldScore(token, entry.getNormalizedTitle(), W_TITLE, true));
      best = Math.max(best, fieldScore(token, entry.getNormalizedLabel(), W_LABEL, false));
      best = Math.max(best, fieldScore(token, entry.getNormalizedShortcut(), W_SHORTCUT, true));
      best = Math.max(best, fieldScore(token, entry.getNormalizedKeywords(), W_KEYWORDS, true));
      best = Math.max(best, fieldScore(token, entry.getNormalizedPath(), W_PATH, false));
      best = Math.max(best, fieldScore(token, entry.getNormalizedTooltip(), W_TOOLTIP, false));
      best =
          Math.max(best, fieldScore(token, entry.getNormalizedActionCommand(), W_ACTION, false));
      if (best == 0) return 0;
      total += best;
    }

    String title = entry.getNormalizedTitle();
    String shortcut = entry.getNormalizedShortcut();
    String fullPath = entry.getNormalizedFullPath();
    if (title.equals(query)) total += 320;
    else if (title.startsWith(query)) total += 150;
    else if (!query.isEmpty() && title.contains(query)) total += 75;
    if (!shortcut.isEmpty() && shortcut.equals(query)) total += 140;
    else if (!shortcut.isEmpty() && query.contains("+") && shortcut.contains(query)) total += 60;
    if (fullPath.equals(query)) total += 80;
    else if (!query.isEmpty() && fullPath.endsWith(query)) total += 40;
    if (tokens.size() > 1) {
      boolean allInTitle = true;
      for (String token : tokens) {
        if (!title.contains(token)) {
          allInTitle = false;
          break;
        }
      }
      if (allInTitle) total += 40;
    }
    return total;
  }

  private static int fieldScore(String token, String field, int weight, boolean allowFuzzy) {
    if (field == null || field.isEmpty()) return 0;
    double strength = matchStrength(token, field);
    if (strength <= 0.0 && allowFuzzy) strength = fuzzyStrength(token, field);
    if (strength <= 0.0) return 0;
    return (int) Math.round(weight * strength);
  }

  private static double matchStrength(String token, String field) {
    if (field.equals(token)) return 1.0;
    if (field.startsWith(token)) return 0.95;
    int from = 0;
    while (true) {
      int index = field.indexOf(token, from);
      if (index < 0) break;
      int end = index + token.length();
      boolean wordStart = index == 0 || field.charAt(index - 1) == ' ';
      boolean wordEnd = end == field.length() || field.charAt(end) == ' ';
      if (wordStart && wordEnd) return 0.88;
      // Prefix of a following word, e.g. "auto" in "auto play" is handled by startsWith above.
      if (wordStart && token.length() >= 2) return 0.82;
      from = index + 1;
    }
    return field.contains(token) ? 0.68 : 0.0;
  }

  private static double fuzzyStrength(String token, String field) {
    if (token.length() < 4 || field.length() < token.length()) return 0.0;
    int matched = 0;
    for (int i = 0; i < field.length() && matched < token.length(); i++) {
      if (field.charAt(i) == token.charAt(matched)) matched++;
    }
    return matched == token.length() ? 0.28 : 0.0;
  }

  private static final class Scored {
    final CommandEntry entry;
    final int score;

    Scored(CommandEntry entry, int score) {
      this.entry = entry;
      this.score = score;
    }
  }
}
