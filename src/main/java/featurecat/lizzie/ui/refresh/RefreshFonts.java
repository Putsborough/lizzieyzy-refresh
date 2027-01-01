package featurecat.lizzie.ui.refresh;

import featurecat.lizzie.Config;
import featurecat.lizzie.Lizzie;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.font.TextAttribute;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CJK-safe modern UI font ramp for the Refresh layer (workbench chrome + FlatLaf defaults).
 *
 * <p>The legacy defaults pointed at the logical {@code Dialog.plain} font, which on Windows renders the older
 * {@code Dialog} face. This helper resolves a concrete family once, in priority order:
 *
 * <ol>
 *   <li>an explicitly configured, installed UI font ({@code Config.uiFontName} when it is not the
 *       {@code "Lizzie Default"} placeholder);
 *   <li>{@code Microsoft YaHei UI} → {@code Microsoft YaHei} → {@code Segoe UI} (Windows);
 *   <li>{@code PingFang SC} → {@code Hiragino Sans GB} (macOS), {@code Noto Sans CJK SC} → {@code Noto Sans SC}
 *       → {@code Source Han Sans SC} → {@code WenQuanYi Micro Hei} (Linux), {@code Meiryo UI} / {@code Malgun Gothic};
 *   <li>the logical {@code Dialog} fallback (always carries CJK fallback).
 * </ol>
 *
 * <p>All fonts are cached; call {@link #reset()} after changing the configured UI font / theme. Painting code
 * must go through {@link #ui(int, int)} / {@link #tracked(int, int, float)} instead of allocating fonts per frame.
 * The class never throws in headless test runs: if font enumeration is unavailable it falls back to {@code Dialog}.
 */
public final class RefreshFonts {

  /** Ordered preference list; the first family installed on this machine wins. */
  private static final String[] RAMP = {
    "Microsoft YaHei UI",
    "Microsoft YaHei",
    "Segoe UI",
    "PingFang SC",
    "Hiragino Sans GB",
    "Noto Sans CJK SC",
    "Noto Sans SC",
    "Source Han Sans SC",
    "WenQuanYi Micro Hei",
    "Meiryo UI",
    "Malgun Gothic"
  };

  private static final String LOGICAL_FALLBACK = Font.DIALOG;

  private static volatile String family;
  private static final Map<Integer, Font> FONT_CACHE = new ConcurrentHashMap<Integer, Font>();
  private static final Map<Long, Font> TRACKED_CACHE = new ConcurrentHashMap<Long, Font>();

  private RefreshFonts() {}

  /** The resolved UI family (cached). Never null. */
  public static String uiFamily() {
    String f = family;
    if (f != null) return f;
    synchronized (RefreshFonts.class) {
      if (family == null) family = resolveFamily();
      return family;
    }
  }

  /** Clears the cached family + derived fonts (call after changing theme/UI font settings). */
  public static void reset() {
    synchronized (RefreshFonts.class) {
      family = null;
      FONT_CACHE.clear();
      TRACKED_CACHE.clear();
    }
  }

  private static String resolveFamily() {
    Set<String> installed = installedFamiliesLower();
    // 1) explicit, real UI font chosen by the user / theme
    try {
      Config config = Lizzie.config;
      String explicit = config == null ? null : config.uiFontName;
      if (isRealFamily(explicit) && (installed.isEmpty() || installed.contains(explicit.trim().toLowerCase(Locale.ROOT)))) {
        return explicit.trim();
      }
    } catch (Throwable ignored) {
      // fall through to the built-in ramp
    }
    // 2) built-in CJK-safe modern ramp (only trust it when we could enumerate installed families)
    if (!installed.isEmpty()) {
      for (String candidate : RAMP) {
        if (installed.contains(candidate.toLowerCase(Locale.ROOT))) return candidate;
      }
    }
    // 3) logical Dialog always exists and carries CJK fallback
    return LOGICAL_FALLBACK;
  }

  private static boolean isRealFamily(String name) {
    if (name == null) return false;
    String t = name.trim();
    if (t.isEmpty()) return false;
    if ("Lizzie Default".equalsIgnoreCase(t)) return false;
    if ("Lizzie\u9ed8\u8ba4".equals(t)) return false; // "Lizzie默认"
    if ("Dialog.plain".equalsIgnoreCase(t) || "Dialog".equalsIgnoreCase(t)) return false;
    return true;
  }

  private static Set<String> installedFamiliesLower() {
    Set<String> set = new HashSet<String>();
    try {
      String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
      if (names != null) {
        for (String n : names) {
          if (n != null) set.add(n.trim().toLowerCase(Locale.ROOT));
        }
      }
    } catch (Throwable ignored) {
      // headless / restricted environment: leave empty → logical fallback
    }
    return set;
  }

  /** Cached UI font for a style/size. Size is clamped to >= 9 px so captions stay legible. */
  public static Font ui(int style, int size) {
    int sz = Math.max(9, size);
    int key = (sz << 2) | (style & 3);
    Font cached = FONT_CACHE.get(Integer.valueOf(key));
    if (cached != null) return cached;
    Font created = new Font(uiFamily(), style, sz);
    Font prev = FONT_CACHE.putIfAbsent(Integer.valueOf(key), created);
    return prev != null ? prev : created;
  }

  /**
   * Cached UI font with letter tracking (in em units; e.g. {@code 0.06f}). Useful for small-caps card overlines
   * ("CANDIDATES", "POSITION"): Java2D has no native letter-spacing, tracking via {@link TextAttribute} does.
   */
  public static Font tracked(int style, int size, float tracking) {
    int sz = Math.max(9, size);
    int t = Math.round(tracking * 1000f);
    long key = (((long) sz) << 30) | (((long) (style & 3)) << 20) | (t & 0xFFFFF);
    Font cached = TRACKED_CACHE.get(Long.valueOf(key));
    if (cached != null) return cached;
    Map<TextAttribute, Object> attrs = new HashMap<TextAttribute, Object>();
    attrs.put(TextAttribute.TRACKING, Float.valueOf(tracking));
    Font created = ui(style, sz).deriveFont(attrs);
    Font prev = TRACKED_CACHE.putIfAbsent(Long.valueOf(key), created);
    return prev != null ? prev : created;
  }
}
