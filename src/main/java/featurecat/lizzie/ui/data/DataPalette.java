package featurecat.lizzie.ui.data;

import java.awt.Color;

/**
 * Semantic colour roles for the Jade Ink data-display layer (see docs/team/data-ux-spec.md §3.1).
 *
 * <p>Two palettes share the same roles: {@link #DARK} ("Jade Ink") for data panels embedded in the
 * dark main-workbench stage, and {@link #PAPER} for detached windows that sit on the light FlatLaf
 * chrome. Components only read roles, never raw hex values. Theme/config colour overrides are the
 * host's job: it may pass a palette built with {@link #withSeries} or a custom instance.
 */
public final class DataPalette {
  public final String name;

  public final Color bgBase;
  public final Color bgSurface;
  public final Color bgRaised;
  /** Solid ink fill used when an embedded component sits inside a Studio card (no own rounded card). */
  public final Color embeddedInk;

  public final Color hairline;
  public final Color lineStrong;

  public final Color textPrimary;
  public final Color textSecondary;
  public final Color textTertiary;
  public final Color textDisabled;

  public final Color accent;
  public final Color accentStrong;
  public final Color accentWash;
  public final Color accentRail;

  public final Color lead;
  public final Color leadWash;

  public final Color seriesWinrate;
  public final Color seriesLead;
  public final Color seriesMissed;

  public final Color played;
  public final Color playedWash;

  public final Color verdict1;
  public final Color verdict2;
  public final Color verdict3;
  public final Color verdict4;
  public final Color verdict5;

  public final Color stoneBlack;
  public final Color stoneWhite;
  public final Color stoneRing;

  public final Color barTrack;
  public final Color barBlack;
  public final Color barWhite;

  public final Color stateSuccess;
  public final Color stateWarning;
  public final Color stateDanger;
  public final Color stateInfo;

  public final Color hover;
  public final Color selected;
  public final Color focus;

  public final Color skeletonBase;
  public final Color skeletonHighlight;

  private DataPalette(Builder b) {
    this.name = b.name;
    this.bgBase = b.bgBase;
    this.bgSurface = b.bgSurface;
    this.bgRaised = b.bgRaised;
    this.embeddedInk = b.embeddedInk;
    this.hairline = b.hairline;
    this.lineStrong = b.lineStrong;
    this.textPrimary = b.textPrimary;
    this.textSecondary = b.textSecondary;
    this.textTertiary = b.textTertiary;
    this.textDisabled = b.textDisabled;
    this.accent = b.accent;
    this.accentStrong = b.accentStrong;
    this.accentWash = b.accentWash;
    this.accentRail = b.accentRail;
    this.lead = b.lead;
    this.leadWash = b.leadWash;
    this.seriesWinrate = b.seriesWinrate;
    this.seriesLead = b.seriesLead;
    this.seriesMissed = b.seriesMissed;
    this.played = b.played;
    this.playedWash = b.playedWash;
    this.verdict1 = b.verdict1;
    this.verdict2 = b.verdict2;
    this.verdict3 = b.verdict3;
    this.verdict4 = b.verdict4;
    this.verdict5 = b.verdict5;
    this.stoneBlack = b.stoneBlack;
    this.stoneWhite = b.stoneWhite;
    this.stoneRing = b.stoneRing;
    this.barTrack = b.barTrack;
    this.barBlack = b.barBlack;
    this.barWhite = b.barWhite;
    this.stateSuccess = b.stateSuccess;
    this.stateWarning = b.stateWarning;
    this.stateDanger = b.stateDanger;
    this.stateInfo = b.stateInfo;
    this.hover = b.hover;
    this.selected = b.selected;
    this.focus = b.focus;
    this.skeletonBase = b.skeletonBase;
    this.skeletonHighlight = b.skeletonHighlight;
  }

  /** Severity colour for a verdict band (1 = mildest loss, 5 = most severe), or {@code null}. */
  public Color verdict(int band) {
    switch (band) {
      case 1:
        return verdict1;
      case 2:
        return verdict2;
      case 3:
        return verdict3;
      case 4:
        return verdict4;
      case 5:
        return verdict5;
      default:
        return null;
    }
  }

  /** Returns a copy whose winrate/lead/missed series colours are overridden (theme integration). */
  public DataPalette withSeries(Color winrate, Color leadColor, Color missed) {
    Builder b = new Builder(this);
    if (winrate != null) {
      b.seriesWinrate = winrate;
      b.accent = winrate;
      b.accentRail = winrate;
    }
    if (leadColor != null) {
      b.seriesLead = leadColor;
      b.lead = leadColor;
    }
    if (missed != null) b.seriesMissed = missed;
    return new DataPalette(b);
  }

  public static final DataPalette DARK;
  public static final DataPalette PAPER;

  static {
    Builder d = new Builder("Jade Ink");
    d.bgBase = rgb(0x0B1A20);
    d.bgSurface = rgb(0x0F2229);
    d.bgRaised = rgb(0x163039);
    d.embeddedInk = rgb(0x0A161F);
    d.hairline = rgba(255, 255, 255, 22);
    d.lineStrong = rgba(255, 255, 255, 42);
    d.textPrimary = rgb(0xEAF3F4);
    d.textSecondary = rgb(0xA7BCC1);
    d.textTertiary = rgb(0x8AA4AB);
    d.textDisabled = rgb(0x5F777E);
    d.accent = rgb(0x2DD4BF);
    d.accentStrong = rgb(0x5EEAD4);
    d.accentWash = rgba(45, 212, 191, 36);
    d.accentRail = rgb(0x2DD4BF);
    d.lead = rgb(0xFBBF24);
    d.leadWash = rgba(251, 191, 36, 30);
    d.seriesWinrate = rgb(0x2DD4BF);
    d.seriesLead = rgb(0xFBBF24);
    d.seriesMissed = rgb(0x8AA4AB);
    d.played = rgb(0x93C5FD);
    d.playedWash = rgba(147, 197, 253, 28);
    d.verdict1 = rgb(0xA3E635);
    d.verdict2 = rgb(0xFACC15);
    d.verdict3 = rgb(0xFB923C);
    d.verdict4 = rgb(0xF87171);
    d.verdict5 = rgb(0xE879F9);
    d.stoneBlack = rgb(0x0A1114);
    d.stoneWhite = rgb(0xF1F5F4);
    d.stoneRing = rgba(255, 255, 255, 112);
    d.barTrack = rgb(0xE8EEEF);
    d.barBlack = rgb(0x0A1114);
    d.barWhite = rgb(0xF8FAF9);
    d.stateSuccess = rgb(0x34D399);
    d.stateWarning = rgb(0xFBBF24);
    d.stateDanger = rgb(0xF87171);
    d.stateInfo = rgb(0x93C5FD);
    d.hover = rgba(255, 255, 255, 15);
    d.selected = rgba(45, 212, 191, 31);
    d.focus = rgb(0x5EEAD4);
    d.skeletonBase = rgb(0x163039);
    d.skeletonHighlight = rgb(0x22434B);
    DARK = new DataPalette(d);

    Builder p = new Builder("Paper");
    p.bgBase = rgb(0xF5F8FA);
    p.bgSurface = rgb(0xFFFFFF);
    p.bgRaised = rgb(0xFFFFFF);
    p.embeddedInk = rgb(0xFFFFFF);
    p.hairline = rgb(0xE1EAEE);
    p.lineStrong = rgb(0xC5D3D9);
    p.textPrimary = rgb(0x1A2A33);
    p.textSecondary = rgb(0x526A75);
    p.textTertiary = rgb(0x5C737C);
    p.textDisabled = rgb(0x94A6AD);
    p.accent = rgb(0x0F766E);
    p.accentStrong = rgb(0x0D9488);
    p.accentWash = rgb(0xE4F4F1);
    p.accentRail = rgb(0x0F766E);
    p.lead = rgb(0xB45309);
    p.leadWash = rgb(0xFEF3C7);
    p.seriesWinrate = rgb(0x0F766E);
    p.seriesLead = rgb(0xB45309);
    p.seriesMissed = rgb(0x5C737C);
    p.played = rgb(0x1D4ED8);
    p.playedWash = rgba(29, 78, 216, 24);
    p.verdict1 = rgb(0x4D7C0F);
    p.verdict2 = rgb(0xA16207);
    p.verdict3 = rgb(0xC2410C);
    p.verdict4 = rgb(0xB91C1C);
    p.verdict5 = rgb(0xA21CAF);
    p.stoneBlack = rgb(0x11181C);
    p.stoneWhite = rgb(0xF8FAF9);
    p.stoneRing = rgba(0, 0, 0, 70);
    p.barTrack = rgb(0xE8EEEF);
    p.barBlack = rgb(0x11181C);
    p.barWhite = rgb(0xFFFFFF);
    p.stateSuccess = rgb(0x047857);
    p.stateWarning = rgb(0xB45309);
    p.stateDanger = rgb(0xB91C1C);
    p.stateInfo = rgb(0x1D4ED8);
    p.hover = rgba(15, 23, 42, 11);
    p.selected = rgb(0xE4F4F1);
    p.focus = rgb(0x0F766E);
    p.skeletonBase = rgb(0xE9EFF2);
    p.skeletonHighlight = rgb(0xF7FAFB);
    PAPER = new DataPalette(p);
  }

  private static Color rgb(int rgb) {
    return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
  }

  private static Color rgba(int r, int g, int b, int a) {
    return new Color(r, g, b, a);
  }

  private static final class Builder {
    String name;
    Color bgBase, bgSurface, bgRaised, embeddedInk, hairline, lineStrong;
    Color textPrimary, textSecondary, textTertiary, textDisabled;
    Color accent, accentStrong, accentWash, accentRail;
    Color lead, leadWash;
    Color seriesWinrate, seriesLead, seriesMissed;
    Color played, playedWash;
    Color verdict1, verdict2, verdict3, verdict4, verdict5;
    Color stoneBlack, stoneWhite, stoneRing;
    Color barTrack, barBlack, barWhite;
    Color stateSuccess, stateWarning, stateDanger, stateInfo;
    Color hover, selected, focus;
    Color skeletonBase, skeletonHighlight;

    Builder(String name) {
      this.name = name;
    }

    Builder(DataPalette src) {
      this.name = src.name;
      this.bgBase = src.bgBase;
      this.bgSurface = src.bgSurface;
      this.bgRaised = src.bgRaised;
      this.embeddedInk = src.embeddedInk;
      this.hairline = src.hairline;
      this.lineStrong = src.lineStrong;
      this.textPrimary = src.textPrimary;
      this.textSecondary = src.textSecondary;
      this.textTertiary = src.textTertiary;
      this.textDisabled = src.textDisabled;
      this.accent = src.accent;
      this.accentStrong = src.accentStrong;
      this.accentWash = src.accentWash;
      this.accentRail = src.accentRail;
      this.lead = src.lead;
      this.leadWash = src.leadWash;
      this.seriesWinrate = src.seriesWinrate;
      this.seriesLead = src.seriesLead;
      this.seriesMissed = src.seriesMissed;
      this.played = src.played;
      this.playedWash = src.playedWash;
      this.verdict1 = src.verdict1;
      this.verdict2 = src.verdict2;
      this.verdict3 = src.verdict3;
      this.verdict4 = src.verdict4;
      this.verdict5 = src.verdict5;
      this.stoneBlack = src.stoneBlack;
      this.stoneWhite = src.stoneWhite;
      this.stoneRing = src.stoneRing;
      this.barTrack = src.barTrack;
      this.barBlack = src.barBlack;
      this.barWhite = src.barWhite;
      this.stateSuccess = src.stateSuccess;
      this.stateWarning = src.stateWarning;
      this.stateDanger = src.stateDanger;
      this.stateInfo = src.stateInfo;
      this.hover = src.hover;
      this.selected = src.selected;
      this.focus = src.focus;
      this.skeletonBase = src.skeletonBase;
      this.skeletonHighlight = src.skeletonHighlight;
    }
  }
}
