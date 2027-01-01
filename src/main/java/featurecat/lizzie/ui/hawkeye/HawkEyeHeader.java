package featurecat.lizzie.ui.hawkeye;

import featurecat.lizzie.ui.refresh.RefreshFonts;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * Dark Jade Ink header for the Super Hawk-Eye window: brand lock-up, review mode pill, game context
 * (players / result / file) and a row of live summary chips (total moves, analyzed, match %, average losses).
 *
 * <p>Pure painting: the owning {@code MoveListFrame} feeds strings through {@link #setContext} and
 * {@link #setStats}; nothing here touches game state.
 */
public final class HawkEyeHeader extends JPanel {

  /** Logical height of the header band. */
  public static final int HEIGHT = 76;

  private static final Color BG_TOP = new Color(0x07141A);
  private static final Color BG_BOTTOM = new Color(0x0C232C);

  private boolean chinese;
  private String contextTitle = "";
  private String contextSub = "";
  private String mode = "";
  private String total = "--";
  private String analyzed = "--";
  private String blackMatch = "--";
  private String whiteMatch = "--";
  private String avgWinLoss = "--";
  private String avgScoreLoss = "--";

  public HawkEyeHeader() {
    super(null);
    setOpaque(false);
    setFocusable(false);
    setDoubleBuffered(true);
  }

  public void setChinese(boolean chinese) {
    if (this.chinese == chinese) return;
    this.chinese = chinese;
    repaint();
  }

  public boolean isChinese() {
    return chinese;
  }

  /** Game context: e.g. title "黑 示例黑方  vs  白 示例白方 · W+R", sub "refresh-demo.sgf", mode "复盘分析". */
  public void setContext(String title, String sub, String mode) {
    String t = title == null ? "" : title;
    String s = sub == null ? "" : sub;
    String m = mode == null ? "" : mode;
    if (t.equals(contextTitle) && s.equals(contextSub) && m.equals(this.mode)) return;
    contextTitle = t;
    contextSub = s;
    this.mode = m;
    repaint();
  }

  public void setStats(
      String total,
      String analyzed,
      String blackMatch,
      String whiteMatch,
      String avgWinLoss,
      String avgScoreLoss) {
    String a = total == null ? "--" : total;
    String b = analyzed == null ? "--" : analyzed;
    String c = blackMatch == null ? "--" : blackMatch;
    String d = whiteMatch == null ? "--" : whiteMatch;
    String e = avgWinLoss == null ? "--" : avgWinLoss;
    String f = avgScoreLoss == null ? "--" : avgScoreLoss;
    if (a.equals(this.total)
        && b.equals(this.analyzed)
        && c.equals(this.blackMatch)
        && d.equals(this.whiteMatch)
        && e.equals(this.avgWinLoss)
        && f.equals(this.avgScoreLoss)) {
      return;
    }
    this.total = a;
    this.analyzed = b;
    this.blackMatch = c;
    this.whiteMatch = d;
    this.avgWinLoss = e;
    this.avgScoreLoss = f;
    repaint();
  }

  // ---- test / diagnostics API --------------------------------------------------------------

  public String contextTitle() {
    return contextTitle;
  }

  public String contextSub() {
    return contextSub;
  }

  public String mode() {
    return mode;
  }

  /** [total, analyzed, blackMatch, whiteMatch, avgWinLoss, avgScoreLoss]. */
  public String[] statValues() {
    return new String[] {total, analyzed, blackMatch, whiteMatch, avgWinLoss, avgScoreLoss};
  }

  public String[] statLabels() {
    if (chinese) {
      return new String[] {"\u603B\u624B\u6570", "\u5DF2\u5206\u6790", "\u9ED1\u543B\u5408\u7387",
          "\u767D\u543B\u5408\u7387", "\u5E73\u5747\u80DC\u7387\u635F\u5931", "\u5E73\u5747\u76EE\u6570\u635F\u5931"};
    }
    return new String[] {"Moves", "Analyzed", "Black match", "White match", "Avg WR loss", "Avg score loss"};
  }

  public String brandTitle() {
    return chinese ? "\u8D85\u7EA7\u9E70\u773C" : "Super Hawk-Eye";
  }

  public String brandOverline() {
    return chinese ? "SUPER HAWK-EYE" : "STUDIO REVIEW";
  }

  // ---- painting -----------------------------------------------------------------------------

  @Override
  protected void paintComponent(Graphics g0) {
    if (getWidth() <= 0 || getHeight() <= 0) return;
    Graphics2D g = (Graphics2D) g0.create();
    try {
      HawkEyeTheme.prepare(g);
      int w = getWidth();
      int h = getHeight();
      g.setPaint(new GradientPaint(0, 0, BG_TOP, w * 0.7f, h, BG_BOTTOM));
      g.fillRect(0, 0, w, h);
      // subtle top sheen + teal glow at the brand
      g.setPaint(new GradientPaint(0, 0, new Color(45, 212, 191, 22), 260, 0, new Color(45, 212, 191, 0)));
      g.fillRect(0, 0, Math.min(w, 300), h);
      g.setColor(new Color(255, 255, 255, 22));
      g.fillRect(0, h - 1, w, 1);
      paintBrand(g, w);
      paintContext(g, w);
      paintChips(g, w, h);
    } finally {
      g.dispose();
    }
  }

  private void paintBrand(Graphics2D g, int w) {
    int bx = 16;
    int by = 8;
    // jade stone logo with glow
    g.setColor(new Color(45, 212, 191, 34));
    g.fillOval(bx - 4, by - 4, 30, 30);
    g.setPaint(new GradientPaint(bx, by, new Color(0x2BB5A5), bx + 22, by + 22, new Color(0x0B5F59)));
    g.fillOval(bx, by, 22, 22);
    g.setColor(new Color(255, 255, 255, 70));
    g.setStroke(new BasicStroke(1f));
    g.drawOval(bx, by, 21, 21);
    g.setColor(new Color(255, 255, 255, 126));
    g.fillOval(bx + 5, by + 4, 7, 6);
    g.setColor(new Color(8, 20, 26, 200));
    g.fillOval(bx + 9, by + 8, 6, 6);

    Font title = HawkEyeTheme.font(Font.BOLD, 17);
    Font over = HawkEyeTheme.tracked(Font.BOLD, 9, 0.14f);
    int x = bx + 30;
    g.setFont(title);
    g.setColor(HawkEyeTheme.PALE);
    FontMetrics tm = g.getFontMetrics();
    int baseline = by + 16;
    String t = brandTitle();
    g.drawString(t, x, baseline);
    x += tm.stringWidth(t) + 10;
    g.setFont(over);
    g.setColor(HawkEyeTheme.ACCENT_BRIGHT);
    FontMetrics om = g.getFontMetrics();
    String o = brandOverline();
    g.drawString(o, x, baseline - 1);
    x += om.stringWidth(o) + 12;

    // mode pill
    String m = mode == null || mode.isEmpty() ? (chinese ? "\u590D\u76D8\u5206\u6790" : "Review") : mode;
    Font mf = HawkEyeTheme.font(Font.BOLD, 10);
    g.setFont(mf);
    FontMetrics mm = g.getFontMetrics();
    int mw = mm.stringWidth(m) + 18;
    int mh = 20;
    int my = by + 1;
    if (x + mw < w - 60) {
      RoundRectangle2D pill = new RoundRectangle2D.Float(x, my, mw, mh, 10, 10);
      g.setColor(new Color(45, 212, 191, 26));
      g.fill(pill);
      g.setColor(new Color(45, 212, 191, 92));
      g.setStroke(new BasicStroke(1f));
      g.draw(pill);
      g.setColor(new Color(0x99F6E4));
      g.drawString(m, x + 9, my + (mh + mm.getAscent() - mm.getDescent()) / 2);
    }
  }

  private void paintContext(Graphics2D g, int w) {
    int right = w - 16;
    int maxW = Math.max(120, Math.min((int) (w * 0.44), right - 320));
    String title = contextTitle;
    if (title == null || title.isEmpty()) {
      title = chinese ? "\u672A\u8F7D\u5165\u5BF9\u5C40" : "No game loaded";
    }
    Font tf = HawkEyeTheme.font(Font.BOLD, 12);
    FontMetrics fm = g.getFontMetrics(tf);
    String tt = HawkEyeTheme.clippedTextMeasure(title, maxW, fm);
    g.setFont(tf);
    g.setColor(HawkEyeTheme.PALE);
    g.drawString(tt, right - fm.stringWidth(tt), 22);
    String sub = contextSub;
    if (sub != null && !sub.isEmpty()) {
      Font sf = HawkEyeTheme.font(Font.PLAIN, 10);
      FontMetrics sm = g.getFontMetrics(sf);
      String ss = HawkEyeTheme.clippedTextMeasure(sub, maxW, sm);
      g.setFont(sf);
      g.setColor(HawkEyeTheme.MUTED);
      g.drawString(ss, right - sm.stringWidth(ss), 36);
    }
  }

  private void paintChips(Graphics2D g, int w, int h) {
    String[] labels = statLabels();
    String[] values = statValues();
    Font lf = HawkEyeTheme.font(Font.PLAIN, 10);
    Font vf = HawkEyeTheme.font(Font.BOLD, 11);
    int x = 16;
    int y = 42;
    int ch = 25;
    for (int i = 0; i < labels.length; i++) {
      FontMetrics lm = g.getFontMetrics(lf);
      FontMetrics vm = g.getFontMetrics(vf);
      int lw = lm.stringWidth(labels[i]);
      int vw = vm.stringWidth(values[i]);
      int cw = lw + vw + 10 + 18;
      if (x + cw > w - 14) break;
      RoundRectangle2D chip = new RoundRectangle2D.Float(x, y, cw, ch, 12, 12);
      g.setColor(new Color(255, 255, 255, 11));
      g.fill(chip);
      g.setColor(new Color(255, 255, 255, 28));
      g.setStroke(new BasicStroke(1f));
      g.draw(chip);
      g.setFont(lf);
      g.setColor(HawkEyeTheme.MUTED);
      g.drawString(labels[i], x + 9, y + (ch + lm.getAscent() - lm.getDescent()) / 2);
      g.setFont(vf);
      g.setColor(HawkEyeTheme.PALE);
      g.drawString(values[i], x + 9 + lw + 7, y + (ch + vm.getAscent() - vm.getDescent()) / 2);
      x += cw + 7;
    }
    // right-aligned keyboard hint on the chip row if there is room
    String hint = chinese ? "Y \u663E\u793A/\u9690\u85CF \u00B7 Q \u603B\u5728\u6700\u524D" : "Y toggle \u00B7 Q always on top";
    Font hf = HawkEyeTheme.font(Font.PLAIN, 10);
    int hw = g.getFontMetrics(hf).stringWidth(hint);
    if (x + 24 + hw <= w - 16) {
      g.setFont(hf);
      g.setColor(HawkEyeTheme.DIM);
      g.drawString(hint, w - 16 - hw, y + (ch + g.getFontMetrics(hf).getAscent() - g.getFontMetrics(hf).getDescent()) / 2);
    }
  }
}
