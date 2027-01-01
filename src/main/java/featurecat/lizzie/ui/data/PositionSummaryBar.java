package featurecat.lizzie.ui.data;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/**
 * Jade Ink hero strip: Black/White winrate pair, a porcelain split bar with previous-move tick and
 * 50 % notch, and a wrapping meta row (move / side to move / last move / deltas / lead / stdev /
 * extra). Implements docs/team/data-ux-spec.md §4.2 and §6.
 *
 * <p>Design note vs the wireframe in §6.1: the two hero values share one row (Black on the left
 * half, White on the right half) at every width. That keeps the strip at the spec's 92 px height
 * budget on the 309 px rail; the stacked wireframe was illustrative. Everything that used to be in
 * {@code drawMoveStatistics}'s single concatenated line is still present: both percentages, lead,
 * stdev, last-move name/#, last-move winrate/lead deltas, and extra engine-game/colour-engine text.
 *
 * <p><b>Embedded / dense mode.</b> The Studio workbench gives the strip a fixed rectangle (64 px on
 * compact/low canvases, 92 px on larger ones). When the height is smaller than the strip's natural
 * height the component switches to a dense layout: tighter padding, a 20–23 px hero value and one
 * priority meta line (previous-move flag, move/side, winrate delta, lead, lead delta, stdev). The
 * remaining runs (last-move name, extra engine text) stay available in the tooltip. Call
 * {@link #setPaintSurface(boolean) setPaintSurface(false)} to embed the strip in a Studio ink card
 * (solid embedded-ink fill, no rounded card / overline).
 *
 * <p>The host fills {@link PositionSummary} from history/engine data; this component never reads
 * Lizzie state and never computes winrates itself.
 */
public final class PositionSummaryBar extends JComponent {
  private DataTheme theme = DataTheme.dark();
  private DataStrings strings = DataStrings.english();
  private PositionSummary summary = PositionSummary.waiting(0, true);
  private boolean showOverline = false;
  private boolean paintSurface = true;

  public PositionSummaryBar() {
    setOpaque(false);
    setFocusable(false);
  }

  public PositionSummaryBar(DataTheme theme) {
    this();
    setTheme(theme);
  }

  public void setTheme(DataTheme theme) {
    if (theme == null) throw new IllegalArgumentException("theme == null");
    this.theme = theme;
    revalidate();
    repaint();
  }

  public DataTheme getTheme() {
    return theme;
  }

  public void setStrings(DataStrings strings) {
    this.strings = strings == null ? DataStrings.english() : strings;
    updateTooltip();
    revalidate();
    repaint();
  }

  public DataStrings getStrings() {
    return strings;
  }

  public void setModel(PositionSummary summary) {
    this.summary = summary == null ? PositionSummary.waiting(0, true) : summary;
    updateTooltip();
    revalidate();
    repaint();
  }

  public PositionSummary getModel() {
    return summary;
  }

  public void setShowOverline(boolean showOverline) {
    if (this.showOverline == showOverline) return;
    this.showOverline = showOverline;
    revalidate();
    repaint();
  }

  public boolean isShowOverline() {
    return showOverline;
  }

  /**
   * Embedded mode for the Studio workbench: opaque solid embedded-ink fill, no rounded card or
   * hairline (the shell already painted the ink card). Default is {@code true} (standalone card).
   */
  public void setPaintSurface(boolean paintSurface) {
    if (this.paintSurface == paintSurface) return;
    this.paintSurface = paintSurface;
    setOpaque(!paintSurface);
    revalidate();
    repaint();
  }

  public boolean isPaintSurface() {
    return paintSurface;
  }

  private void updateTooltip() {
    setToolTipText(buildTooltip(summary));
  }

  private String buildTooltip(PositionSummary s) {
    if (s == null) return null;
    StringBuilder sb = new StringBuilder("<html>");
    boolean avail = s.available();
    if (avail) {
      sb.append(strings.blackLabel).append(' ').append(DataFormatting.oneDecimal(s.blackWinrate)).append(strings.percentUnit);
      sb.append(" &nbsp;\u00b7&nbsp; ").append(strings.whiteLabel).append(' ').append(DataFormatting.oneDecimal(s.whiteWinrate)).append(strings.percentUnit);
    } else {
      sb.append(strings.waiting);
    }
    if (s.provisional) sb.append(" &nbsp;\u00b7&nbsp; ").append(esc(strings.provisional));
    if (s.moveNumber > 0) {
      sb.append("<br>").append(esc(strings.movePrefix)).append(' ').append(s.moveNumber);
      if (strings.moveSuffix != null) sb.append(esc(strings.moveSuffix));
      sb.append(" \u00b7 ").append(esc(s.blackToPlay ? strings.toPlayBlack : strings.toPlayWhite));
    }
    if (s.deltaAvailable && DataFormatting.finite(s.deltaWinratePp)) {
      sb.append("<br>").append(esc(strings.lastMoveLabel)).append(": ")
          .append(DataFormatting.arrow(s.deltaWinratePp)).append(' ')
          .append(DataFormatting.signed(s.deltaWinratePp, 1)).append(strings.percentUnit);
    }
    if (s.deltaAvailable && DataFormatting.finite(s.deltaLead)) {
      sb.append(" &nbsp;\u00b7&nbsp; ").append(DataFormatting.arrow(s.deltaLead)).append(' ')
          .append(DataFormatting.signed(s.deltaLead, 1)).append(' ').append(esc(strings.pointsUnit));
    }
    if (DataFormatting.finite(s.lead)) {
      sb.append("<br>").append(esc(strings.leadLabel)).append(' ').append(DataFormatting.signed(s.lead, 1)).append(' ')
          .append(esc(strings.pointsUnit));
    }
    if (DataFormatting.finite(s.stdev)) {
      sb.append(" &nbsp;\u00b7&nbsp; \u00b1").append(DataFormatting.oneDecimal(s.stdev));
    }
    if (s.lastMoveLabel != null && !s.lastMoveLabel.isEmpty()) {
      sb.append("<br>").append(esc(strings.lastMoveLabel)).append(' ').append(esc(s.lastMoveLabel));
      if (s.lastMoveCandidateNo > 0) sb.append(" (#").append(s.lastMoveCandidateNo).append(')');
    }
    if (s.extra != null && !s.extra.isEmpty()) sb.append("<br>").append(esc(s.extra));
    sb.append("</html>");
    return sb.toString();
  }

  private static String esc(String s) {
    if (s == null) return "";
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  // ---------------------------------------------------------------- layout

  private static final class Layout {
    int width;
    boolean compact;
    boolean dense;
    boolean tight;
    int pad;
    int overlineH;
    int padTop;
    int heroTop;
    int heroH;
    int heroFontPx;
    int gap1;
    int barTop;
    int barH;
    int gap2;
    int metaTop;
    int lineH;
    int lineGap;
    int padBottom;
    Font fOverline;
    Font fHero;
    Font fUnit;
    Font fLabel;
    Font fMeta;
    Font fMetaBold;
    Font fDelta;
  }

  private Layout buildLayout(Graphics2D g, int w, boolean dense, int availH) {
    DataMetrics m = theme.metrics;
    Layout L = new Layout();
    L.width = w;
    L.dense = dense;
    if (dense) {
      boolean tight = availH > 0 && availH < m.px(80);
      L.tight = tight;
      L.compact = tight || w < m.px(300);
      L.pad = m.px(10);
      L.overlineH = 0;
      L.padTop = m.px(tight ? 5 : 7);
      L.heroH = m.px(tight ? 26 : 30);
      L.heroFontPx = m.fontPx(tight ? 20 : 22);
      L.gap1 = m.px(tight ? 4 : 5);
      L.barH = m.px(tight ? 6 : 7);
      L.gap2 = m.px(tight ? 5 : 6);
      L.lineH = m.px(tight ? 14 : 15);
      L.lineGap = 0;
      L.padBottom = m.px(tight ? 3 : 7);
      L.fLabel = DataFonts.bold(m.fontPx(tight ? 9.5 : 10));
      L.fMeta = DataFonts.regular(m.fontPx(tight ? 10 : 10.5));
      L.fMetaBold = DataFonts.bold(m.fontPx(tight ? 10 : 10.5));
      L.fDelta = DataFonts.bold(m.fontPx(tight ? 10 : 10.5));
    } else {
      L.compact = w < m.px(300);
      L.pad = m.px(L.compact ? 10 : 12);
      L.overlineH = showOverline ? m.px(18) : 0;
      L.padTop = m.px(L.compact ? 10 : 12);
      L.heroH = m.px(L.compact ? 28 : 34);
      L.heroFontPx = m.fontPx(L.compact ? 22 : 26);
      L.gap1 = m.px(L.compact ? 6 : 8);
      L.barH = m.px(L.compact ? 7 : 8);
      L.gap2 = m.px(L.compact ? 7 : 8);
      L.lineH = m.px(L.compact ? 15 : 16);
      L.lineGap = m.px(3);
      L.padBottom = m.px(L.compact ? 10 : 12);
      L.fLabel = DataFonts.bold(m.fontPx(10.5));
      L.fMeta = DataFonts.regular(m.fontPx(L.compact ? 10.5 : 11));
      L.fMetaBold = DataFonts.bold(m.fontPx(L.compact ? 10.5 : 11));
      L.fDelta = DataFonts.bold(m.fontPx(L.compact ? 10.5 : 11));
    }
    L.fOverline = DataFonts.bold(m.fontPx(9.5));
    L.fHero = DataFonts.bold(L.heroFontPx);
    L.fUnit = DataFonts.regular(m.fontPx(L.compact ? 10.5 : 11.5));
    L.heroTop = L.overlineH + L.padTop;
    L.barTop = L.heroTop + L.heroH + L.gap1;
    L.metaTop = L.barTop + L.barH + L.gap2;
    if (dense && availH > 0) {
      int content = L.metaTop + L.lineH + L.padBottom;
      int slack = availH - content;
      if (slack > 0) {
        int extra = Math.min(slack, m.px(20));
        L.padTop += extra / 2;
        L.padBottom += extra - extra / 2;
        L.heroTop = L.overlineH + L.padTop;
        L.barTop = L.heroTop + L.heroH + L.gap1;
        L.metaTop = L.barTop + L.barH + L.gap2;
      }
    }
    return L;
  }

  private static final class Run {
    final String text;
    final Font font;
    final Color color;
    final int gap;
    final int width;

    Run(String text, Font font, Color color, int gap, int width) {
      this.text = text;
      this.font = font;
      this.color = color;
      this.gap = gap;
      this.width = width;
    }
  }

  private static final class MetaLayout {
    final List<List<Run>> lines = new ArrayList<List<Run>>();
    int height;
  }

  private static void addRun(
      List<Run> list, Graphics2D g, String text, Font font, Color color, int gapBefore) {
    if (text == null || text.isEmpty() || color == null) return;
    int w = g.getFontMetrics(font).stringWidth(text);
    list.add(new Run(text, font, color, gapBefore, w));
  }

  private MetaLayout layoutMeta(Graphics2D g, Layout L, DataPalette p, PositionSummary s) {
    DataMetrics m = theme.metrics;
    int maxW = Math.max(40, L.width - 2 * L.pad);
    List<Run> runs = new ArrayList<Run>();
    boolean available = s.available();
    boolean provisional = s.provisional;
    boolean dense = L.dense;
    int gap = m.px(dense ? 8 : 10);

    if (provisional) {
      addRun(runs, g, strings.provisional, L.fMetaBold, p.stateWarning, 0);
    }
    StringBuilder move = new StringBuilder();
    if (s.moveNumber > 0) {
      move.append(strings.movePrefix).append(' ').append(s.moveNumber);
      if (strings.moveSuffix != null) move.append(strings.moveSuffix);
      move.append(" \u00b7 ");
    }
    move.append(s.blackToPlay ? strings.toPlayBlack : strings.toPlayWhite);
    addRun(runs, g, move.toString(), L.fMeta, p.textSecondary, runs.isEmpty() ? 0 : gap);

    if (!available) {
      addRun(runs, g, strings.waiting, L.fMetaBold, provisional ? p.textTertiary : p.stateWarning, gap);
    } else {
      if (s.deltaAvailable && DataFormatting.finite(s.deltaWinratePp)) {
        String text =
            DataFormatting.arrow(s.deltaWinratePp) + " " + DataFormatting.signed(s.deltaWinratePp, 1) + strings.percentUnit;
        Color c = s.deltaWinratePp >= 0 ? p.accent : p.verdict4;
        addRun(runs, g, text, L.fDelta, c, gap);
      }
      if (!dense && s.deltaAvailable && DataFormatting.finite(s.deltaLead)) {
        String text =
            DataFormatting.arrow(s.deltaLead) + " " + DataFormatting.signed(s.deltaLead, 1) + " " + strings.pointsUnit;
        Color c = s.deltaLead >= 0 ? p.accent : p.verdict4;
        addRun(runs, g, text, L.fDelta, c, gap);
      }
      if (DataFormatting.finite(s.lead)) {
        String text = strings.leadLabel + " " + DataFormatting.signed(s.lead, 1) + " " + strings.pointsUnit;
        addRun(runs, g, text, L.fMetaBold, p.lead, gap);
      }
      if (dense && s.deltaAvailable && DataFormatting.finite(s.deltaLead)) {
        String text =
            DataFormatting.arrow(s.deltaLead) + " " + DataFormatting.signed(s.deltaLead, 1) + " " + strings.pointsUnit;
        Color c = s.deltaLead >= 0 ? p.accent : p.verdict4;
        addRun(runs, g, text, L.fDelta, c, gap);
      }
      if (DataFormatting.finite(s.stdev)) {
        addRun(runs, g, "\u00b1" + DataFormatting.oneDecimal(s.stdev), L.fMeta, p.textTertiary, m.px(dense ? 5 : 6));
      }
    }
    if (!dense) {
      if (s.lastMoveLabel != null && !s.lastMoveLabel.isEmpty()) {
        String text = strings.lastMoveLabel + " " + s.lastMoveLabel;
        if (s.lastMoveCandidateNo > 0) text += " (#" + s.lastMoveCandidateNo + ")";
        addRun(runs, g, text, L.fMeta, p.textTertiary, gap);
      }
      if (s.extra != null && !s.extra.isEmpty()) {
        addRun(runs, g, s.extra, L.fMeta, p.textTertiary, gap);
      }
    }

    MetaLayout ml = new MetaLayout();
    if (dense) {
      // One priority line; paintMeta ellipsizes anything that does not fit (tooltip keeps all).
      List<Run> line = new ArrayList<Run>();
      for (Run run : runs) {
        line.add(new Run(run.text, run.font, run.color, line.isEmpty() ? 0 : run.gap, run.width));
      }
      if (line.isEmpty()) line = new ArrayList<Run>();
      ml.lines.add(line);
      ml.height = L.lineH;
      return ml;
    }

    List<Run> cur = new ArrayList<Run>();
    int curW = 0;
    for (Run run : runs) {
      int gb = cur.isEmpty() ? 0 : run.gap;
      if (!cur.isEmpty() && curW + gb + run.width > maxW) {
        ml.lines.add(cur);
        cur = new ArrayList<Run>();
        curW = 0;
        gb = 0;
      }
      cur.add(new Run(run.text, run.font, run.color, gb, run.width));
      curW += gb + run.width;
    }
    if (!cur.isEmpty()) ml.lines.add(cur);
    if (ml.lines.isEmpty()) ml.lines.add(new ArrayList<Run>());
    ml.height = ml.lines.size() * L.lineH + (ml.lines.size() - 1) * L.lineGap;
    return ml;
  }

  /** Natural (non-dense) preferred height at the given width; also used by the preview harness. */
  public int preferredHeight(int width) {
    int w = Math.max(width, 140);
    BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      Layout L = buildLayout(g, w, false, 0);
      MetaLayout ml = layoutMeta(g, L, theme.palette, summary);
      return L.metaTop + ml.height + L.padBottom;
    } finally {
      g.dispose();
    }
  }

  /** Height actually used at the given width and available height (dense when the rect is shorter). */
  public int usedHeight(int width, int availableHeight) {
    int natural = preferredHeight(width);
    if (availableHeight > 0 && availableHeight < natural) return availableHeight;
    return natural;
  }

  @Override
  public Dimension getPreferredSize() {
    int w = getWidth() > 0 ? getWidth() : theme.metrics.px(340);
    return new Dimension(w, preferredHeight(w));
  }

  // ---------------------------------------------------------------- painting

  @Override
  protected void paintComponent(Graphics g0) {
    int w = getWidth();
    int h = getHeight();
    if (w <= 0 || h <= 0) return;
    Graphics2D g = DataPainting.prepare(g0);
    try {
      DataPalette p = theme.palette;
      DataMetrics m = theme.metrics;
      Graphics2D gc = (Graphics2D) g.create();
      try {
        if (paintSurface) {
          DataPainting.fillRound(gc, 0, 0, w, h, m.px(12), p.bgSurface);
          DataPainting.strokeRound(gc, 0, 0, w - 1, h - 1, m.px(12), p.hairline, 1f);
          gc.clip(new RoundRectangle2D.Float(1, 1, Math.max(0, w - 2), Math.max(0, h - 2), m.px(24), m.px(24)));
        } else {
          gc.setColor(p.embeddedInk);
          gc.fillRect(0, 0, w, h);
          gc.clipRect(0, 0, w, h);
        }

        PositionSummary s = summary;
        // Natural height measured with this Graphics2D; if the host gives us a shorter rect, go dense.
        Layout naturalL = buildLayout(gc, w, false, 0);
        MetaLayout naturalMl = layoutMeta(gc, naturalL, p, s);
        int natural = naturalL.metaTop + naturalMl.height + naturalL.padBottom;
        boolean dense = h < natural;
        Layout L = dense ? buildLayout(gc, w, true, h) : naturalL;
        MetaLayout ml = dense ? layoutMeta(gc, L, p, s) : naturalMl;

        if (!dense && showOverline) paintOverline(gc, L, p);
        paintHero(gc, L, p, s);
        paintBar(gc, L, p, s);
        paintMeta(gc, L, p, s, ml);
      } finally {
        gc.dispose();
      }
    } finally {
      g.dispose();
    }
  }

  private void paintOverline(Graphics2D g, Layout L, DataPalette p) {
    int baseline = DataPainting.centeredBaseline(g, L.fOverline, 0, L.overlineH);
    DataPainting.tracked(g, strings.positionOverline, L.fOverline, p.textTertiary, L.pad, baseline, theme.metrics.px(0.35));
  }

  private void paintHero(Graphics2D g, Layout L, DataPalette p, PositionSummary s) {
    DataMetrics m = theme.metrics;
    int innerW = L.width - L.pad * 2;
    int half = innerW / 2;
    int mid = L.pad + half;
    boolean labels = half >= m.px(L.dense ? 88 : 96);
    int baseline = DataPainting.centeredBaseline(g, L.fHero, L.heroTop, L.heroH);
    int heroCy = L.heroTop + L.heroH / 2;

    drawHeroCell(g, L, p, s, true, L.pad, mid - m.px(6), labels, baseline, heroCy);
    drawHeroCell(g, L, p, s, false, mid + m.px(6), L.width - L.pad, labels, baseline, heroCy);
  }

  private void drawHeroCell(
      Graphics2D g,
      Layout L,
      DataPalette p,
      PositionSummary s,
      boolean black,
      int cellLeft,
      int valueRight,
      boolean showLabel,
      int baseline,
      int centerY) {
    DataMetrics m = theme.metrics;
    int stoneR = m.px(L.dense ? 4 : 5);
    int alpha = s.provisional ? 178 : 255;
    DataPainting.stone(g, cellLeft + stoneR + m.px(1), centerY, stoneR, black, p);
    int labelX = cellLeft + stoneR * 2 + m.px(L.dense ? 5 : 7);
    int labelBaseline = DataPainting.centeredBaseline(g, L.fLabel, L.heroTop, L.heroH);
    if (showLabel) {
      DataPainting.text(
          g, black ? strings.blackLabel : strings.whiteLabel, L.fLabel,
          DataPainting.withAlpha(p.textSecondary, alpha), labelX, labelBaseline);
    }

    double value = black ? s.blackWinrate : s.whiteWinrate;
    if (DataFormatting.finite(value)) {
      FontMetrics fmUnit = g.getFontMetrics(L.fUnit);
      int unitW = fmUnit.stringWidth(strings.percentUnit);
      int fracW = DataPainting.fractionWidth(g, L.fHero, 1);
      int unitX = valueRight - unitW;
      int decimalX = unitX - m.px(3) - fracW;
      DataPainting.drawDecimal(
          g, DataFormatting.oneDecimal(value), L.fHero, DataPainting.withAlpha(p.textPrimary, alpha),
          strings.percentUnit, L.fUnit, DataPainting.withAlpha(p.textTertiary, alpha), decimalX, unitX, baseline);
    } else {
      int unitW = g.getFontMetrics(L.fUnit).stringWidth(strings.percentUnit);
      DataPainting.textRight(
          g, DataFormatting.UNKNOWN, L.fHero, p.textTertiary, valueRight - unitW - m.px(2), baseline);
    }
  }

  private void paintBar(Graphics2D g, Layout L, DataPalette p, PositionSummary s) {
    DataMetrics m = theme.metrics;
    int x = L.pad;
    int y = L.barTop;
    int w = L.width - L.pad * 2;
    int h = L.barH;
    int radius = h;
    boolean available = s.available();
    int alpha = s.provisional ? 190 : 255;

    DataPainting.fillRound(g, x, y, w, h, radius, p.barTrack);
    if (available) {
      Graphics2D bc = (Graphics2D) g.create();
      try {
        bc.clip(new RoundRectangle2D.Float(x, y, w, h, radius, radius));
        bc.setColor(DataPainting.withAlpha(p.barWhite, alpha));
        bc.fillRect(x, y, w, h);
        int blackW = (int) Math.round((w - 2) * DataPainting.clamp(s.blackWinrate, 0, 100) / 100.0);
        bc.setColor(DataPainting.withAlpha(p.barBlack, alpha));
        bc.fillRect(x, y, Math.min(w, blackW + 1), h);
      } finally {
        bc.dispose();
      }
      int boundary = x + 1 + (int) Math.round((w - 2) * DataPainting.clamp(s.blackWinrate, 0, 100) / 100.0);
      if (boundary > x + 2 && boundary < x + w - 2) {
        g.setColor(DataPainting.withAlpha(p.barTrack, 200));
        DataPainting.fillRect(g, boundary, y + 2, 2, h - 4);
      }
    }
    DataPainting.strokeRound(g, x, y, w - 1, h - 1, radius, p.lineStrong, 1f);

    // 50 % notch.
    int x50 = x + w / 2;
    g.setColor(DataPainting.withAlpha(p.textTertiary, 180));
    g.fillRect(x50, y - m.px(2), 1, h + m.px(4));

    // Previous-move tick (amber), skipped when the bar already represents the provisional move.
    if (!s.provisional && DataFormatting.finite(s.previousBlackWinrate)) {
      double prev = DataPainting.clamp(s.previousBlackWinrate, 0, 100);
      int px = x + (int) Math.round(w * prev / 100.0);
      DataPainting.fillRound(g, px - 1, y - m.px(4), 2, h + m.px(8), 1, p.lead);
    }
  }

  private void paintMeta(Graphics2D g, Layout L, DataPalette p, PositionSummary s, MetaLayout ml) {
    int maxW = L.width - 2 * L.pad;
    FontMetrics fm = g.getFontMetrics(L.fMeta);
    for (int i = 0; i < ml.lines.size(); i++) {
      List<Run> line = ml.lines.get(i);
      int lineTop = L.metaTop + i * (L.lineH + L.lineGap);
      int baseline = lineTop + (L.lineH - (fm.getAscent() + fm.getDescent())) / 2 + fm.getAscent();
      int cursor = L.pad;
      for (int r = 0; r < line.size(); r++) {
        Run run = line.get(r);
        cursor += run.gap;
        int remaining = maxW - (cursor - L.pad);
        if (remaining <= 0) break;
        int drawn = DataPainting.textEllipsized(g, run.text, run.font, run.color, cursor, baseline, remaining);
        cursor += drawn;
        if (drawn < run.width) break;
      }
    }
  }
}
