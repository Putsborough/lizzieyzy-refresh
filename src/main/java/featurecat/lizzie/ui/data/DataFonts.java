package featurecat.lizzie.ui.data;

import java.awt.Font;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cached font ramp for the data layer. No {@code new Font(...)} calls are allowed inside painting
 * code; everything goes through this cache.
 *
 * <p>The family defaults to the logical {@code Dialog} font (which carries CJK fallback) and can be
 * configured once by the host from {@code Config.uiFontName} / {@code Config.sysDefaultFontName}.
 * Placeholder values such as "Lizzie Default" are ignored because they do not name an installed
 * family. Nothing here depends on {@code Config} or {@code Lizzie}, so the components can be painted
 * in a unit/smoke harness without booting the application.
 */
public final class DataFonts {
  private static volatile String family = "Dialog";
  private static final Map<Integer, Font> CACHE = new ConcurrentHashMap<Integer, Font>();

  private DataFonts() {}

  /** Sets the base family; placeholders and empty values fall back to the logical Dialog font. */
  public static void setFamily(String name) {
    String next = normalize(name);
    if (!next.equals(family)) {
      family = next;
      CACHE.clear();
    }
  }

  public static String family() {
    return family;
  }

  private static String normalize(String name) {
    if (name == null) return "Dialog";
    String trimmed = name.trim();
    if (trimmed.isEmpty()) return "Dialog";
    if ("Lizzie Default".equalsIgnoreCase(trimmed) || "Lizzie默认".equals(trimmed)) return "Dialog";
    return trimmed;
  }

  public static Font regular(int px) {
    return of(px, Font.PLAIN);
  }

  public static Font bold(int px) {
    return of(px, Font.BOLD);
  }

  public static Font of(int px, int style) {
    int size = Math.max(8, px);
    int key = (size << 2) | (style & 3);
    Font cached = CACHE.get(Integer.valueOf(key));
    if (cached != null) return cached;
    Font created = new Font(family, style, size);
    Font previous = CACHE.putIfAbsent(Integer.valueOf(key), created);
    return previous != null ? previous : created;
  }
}
