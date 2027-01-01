package featurecat.lizzie.ui.hawkeye;

import featurecat.lizzie.ui.refresh.RefreshFonts;
import featurecat.lizzie.ui.workbench.WorkbenchScrollBarUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicCheckBoxUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Shared visual tokens and Swing helpers for the Super Hawk-Eye (MoveListFrame) Studio / Jade Ink reset.
 *
 * <p>Palette mirrors the main Studio surface: deep jade-ink background, slightly lighter cards, teal accent,
 * pale/muted text. It deliberately lives in its own package so the legacy MoveListFrame paint code can be
 * re-skinned without touching ui/data, ui/workbench or LizzieFrame (owned by other workstreams).
 */
public final class HawkEyeTheme {

  private HawkEyeTheme() {}

  // ---- palette (Jade Ink) -------------------------------------------------------------------
  public static final Color BG_DEEP = new Color(0x07141A);
  public static final Color BG = new Color(0x091820);
  public static final Color CARD = new Color(0x0B1D26);
  public static final Color CARD_ALT = new Color(0x0F2631);
  public static final Color SURFACE = new Color(0x102A35);
  public static final Color INPUT_BG = new Color(0x081820);
  public static final Color LINE = new Color(255, 255, 255, 26);
  public static final Color LINE_STRONG = new Color(255, 255, 255, 44);
  public static final Color PALE = new Color(0xE6EDF3);
  public static final Color MUTED = new Color(0x94A3B8);
  public static final Color DIM = new Color(0x64748B);
  public static final Color ACCENT = new Color(0x2DD4BF);
  public static final Color ACCENT_BRIGHT = new Color(0x5EEAD4);
  public static final Color ACCENT_DEEP = new Color(0x0F766E);
  public static final Color WARN = new Color(0xF59E0B);
  public static final Color ERROR_BG = new Color(0x5B1F24);

  // row / state colours
  public static final Color ROW_EVEN = new Color(0x0B1D26);
  public static final Color ROW_ODD = new Color(0x0E222C);
  public static final Color ROW_NOW = new Color(0x12383F);
  public static final Color ROW_CLICKED = new Color(0x3A3320);
  public static final Color ROW_SELECTED = new Color(0x143A44);

  // diff semantics (dark-bg readable variants of the legacy threshold colours)
  public static final Color DIFF_GAIN = new Color(0x5EEAD4);
  public static final Color DIFF_T5 = new Color(0xF472B6);
  public static final Color DIFF_T4 = new Color(0xF87171);
  public static final Color DIFF_T3 = new Color(0xFB923C);
  public static final Color DIFF_T2 = new Color(0xFBBF24);
  public static final Color DIFF_T1 = new Color(0xFDE047);
  public static final Color DIFF_GOOD = new Color(0x86EFAC);

  // ---- typography ---------------------------------------------------------------------------
  public static Font font(int style, int size) {
    return RefreshFonts.ui(style, size);
  }

  public static Font tracked(int style, int size, float tracking) {
    return RefreshFonts.tracked(style, size, tracking);
  }

  // ---- generic paint helpers ----------------------------------------------------------------

  /** Draws text clipped to maxWidth with an ellipsis; returns the width actually used. */
  public static int clippedText(
      Graphics2D g, String text, int x, int baseline, int maxWidth, Font font, Color color) {
    if (text == null || text.isEmpty() || maxWidth <= 0) return 0;
    g.setFont(font);
    g.setColor(color);
    FontMetrics fm = g.getFontMetrics();
    String t = text;
    if (fm.stringWidth(t) > maxWidth) {
      int ell = fm.stringWidth("\u2026");
      int end = t.length();
      while (end > 0 && fm.stringWidth(t.substring(0, end)) + ell > maxWidth) end--;
      t = end <= 0 ? "\u2026" : t.substring(0, end).trim() + "\u2026";
    }
    g.drawString(t, x, baseline);
    return fm.stringWidth(t);
  }

  /** Returns {@code text} shortened with an ellipsis to fit maxWidth under the given font metrics. */
  public static String clippedTextMeasure(String text, int maxWidth, FontMetrics fm) {
    if (text == null) return "";
    if (maxWidth <= 0 || fm.stringWidth(text) <= maxWidth) return text;
    int ell = fm.stringWidth("\u2026");
    int end = text.length();
    while (end > 0 && fm.stringWidth(text.substring(0, end)) + ell > maxWidth) end--;
    return end <= 0 ? "\u2026" : text.substring(0, end).trim() + "\u2026";
  }

  public static void prepare(Graphics2D g) {
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
  }

  // ---- table ---------------------------------------------------------------------------------

  /** Header renderer: dark surface, muted tracked overline, hairline bottom border. */
  public static final class TableHeaderRenderer extends DefaultTableCellRenderer {
    public TableHeaderRenderer() {
      setHorizontalAlignment(CENTER);
    }

    @Override
    public Component getTableCellRendererComponent(
        JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
      super.getTableCellRendererComponent(table, value, false, false, row, column);
      setOpaque(true);
      setBackground(CARD_ALT);
      setForeground(MUTED);
      setFont(font(Font.BOLD, 11));
      setHorizontalAlignment(CENTER);
      setBorder(
          new CompoundBorder(
              new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(7, 4, 7, 4)));
      return this;
    }
  }

  /** Dark-themes a JTable + its scroll pane (rows are painted by the frame's colour renderers). */
  public static void styleTable(JTable table, JScrollPane scrollpane, int rowHeight) {
    if (table == null) return;
    table.setRowHeight(rowHeight);
    table.setShowGrid(false);
    table.setShowHorizontalLines(false);
    table.setShowVerticalLines(false);
    table.setIntercellSpacing(new Dimension(0, 0));
    table.setBackground(ROW_EVEN);
    table.setForeground(PALE);
    table.setSelectionBackground(ROW_SELECTED);
    table.setSelectionForeground(PALE);
    table.setFont(font(Font.PLAIN, 12));
    table.setFillsViewportHeight(true);
    table.setRowMargin(0);
    JTableHeader header = table.getTableHeader();
    if (header != null) {
      header.setDefaultRenderer(new TableHeaderRenderer());
      header.setPreferredSize(new Dimension(10, 30));
      header.setBackground(CARD_ALT);
      header.setForeground(MUTED);
      header.setFont(font(Font.BOLD, 11));
      header.setReorderingAllowed(false);
    }
    if (scrollpane != null) {
      scrollpane.setBorder(BorderFactory.createEmptyBorder());
      scrollpane.setOpaque(false);
      scrollpane.getViewport().setOpaque(true);
      scrollpane.getViewport().setBackground(ROW_EVEN);
      scrollpane.setBackground(ROW_EVEN);
      scrollpane.setViewportBorder(null);
      scrollpane.getVerticalScrollBar().setOpaque(false);
      WorkbenchScrollBarUI.apply(scrollpane.getVerticalScrollBar());
      if (scrollpane.getHorizontalScrollBar() != null) {
        WorkbenchScrollBarUI.apply(scrollpane.getHorizontalScrollBar());
      }
    }
  }

  // ---- filter / parameter controls -----------------------------------------------------------

  public static final class CheckIcon implements Icon {
    private final boolean checked;
    private final int size;

    public CheckIcon(boolean checked) {
      this(checked, 15);
    }

    public CheckIcon(boolean checked, int size) {
      this.checked = checked;
      this.size = size;
    }

    public int getIconWidth() {
      return size;
    }

    public int getIconHeight() {
      return size;
    }

    public void paintIcon(Component c, Graphics g0, int x, int y) {
      Graphics2D g = (Graphics2D) g0.create();
      try {
        prepare(g);
        if (checked) {
          g.setColor(ACCENT_DEEP);
          g.fillRoundRect(x, y, size, size, 5, 5);
          g.setColor(ACCENT);
          g.setStroke(new BasicStroke(1.2f));
          g.drawRoundRect(x, y, size - 1, size - 1, 5, 5);
          g.setColor(new Color(0xF0FDFA));
          g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
          int s = size;
          g.drawLine(x + 3, y + s / 2, x + s / 2 - 1, y + s - 4);
          g.drawLine(x + s / 2 - 1, y + s - 4, x + s - 3, y + 4);
        } else {
          g.setColor(new Color(255, 255, 255, 16));
          g.fillRoundRect(x, y, size, size, 5, 5);
          g.setColor(new Color(255, 255, 255, 70));
          g.setStroke(new BasicStroke(1.2f));
          g.drawRoundRect(x, y, size - 1, size - 1, 5, 5);
        }
      } finally {
        g.dispose();
      }
    }
  }

  private static final Icon CHECK_OFF = new CheckIcon(false);
  private static final Icon CHECK_ON = new CheckIcon(true);

  /** Custom dark checkbox: Basic UI so our icons + colours are honoured (FlatLaf's icon would stay light). */
  public static void styleCheckBox(JCheckBox cb) {
    if (cb == null) return;
    cb.setUI(new BasicCheckBoxUI());
    cb.setIcon(CHECK_OFF);
    cb.setSelectedIcon(CHECK_ON);
    cb.setOpaque(false);
    cb.setContentAreaFilled(false);
    cb.setBorderPainted(false);
    cb.setFocusPainted(false);
    cb.setForeground(PALE);
    cb.setFont(font(Font.PLAIN, 12));
    cb.setIconTextGap(6);
    cb.setBorder(new EmptyBorder(2, 2, 2, 4));
    cb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
  }

  private static final class RoundedLineBorder extends AbstractBorder {
    private final Color color;
    private final int arc;
    private final int thickness;

    RoundedLineBorder(Color color, int arc, int thickness) {
      this.color = color;
      this.arc = arc;
      this.thickness = thickness;
    }

    public Insets getBorderInsets(Component c) {
      return new Insets(2, 2, 2, 2);
    }

    public Insets getBorderInsets(Component c, Insets insets) {
      insets.set(2, 2, 2, 2);
      return insets;
    }

    public void paintBorder(Component c, Graphics g0, int x, int y, int w, int h) {
      Graphics2D g = (Graphics2D) g0.create();
      try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.setStroke(new BasicStroke(thickness));
        g.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
      } finally {
        g.dispose();
      }
    }
  }

  public static Border inputBorder() {
    return new CompoundBorder(
        new RoundedLineBorder(new Color(255, 255, 255, 46), 8, 1), new EmptyBorder(3, 6, 3, 6));
  }

  public static Border comboBorder() {
    return new CompoundBorder(
        new RoundedLineBorder(new Color(255, 255, 255, 50), 8, 1), new EmptyBorder(2, 4, 2, 2));
  }

  /** Inline numeric field in the filter band. */
  public static void styleField(JTextField f) {
    if (f == null) return;
    f.setOpaque(true);
    f.setBackground(INPUT_BG);
    f.setForeground(PALE);
    f.setCaretColor(PALE);
    f.setSelectionColor(ACCENT_DEEP);
    f.setSelectedTextColor(new Color(0xF0FDFA));
    f.setFont(font(Font.PLAIN, 12));
    f.setBorder(inputBorder());
    f.setMargin(new Insets(0, 2, 0, 2));
    f.setPreferredSize(new Dimension(44, 26));
    f.setMinimumSize(new Dimension(34, 24));
  }

  /** Compact inline field embedded in the match-graph parameter line (existing absolute bounds are kept). */
  public static void styleInlineField(JTextField f) {
    if (f == null) return;
    f.setOpaque(true);
    f.setBackground(INPUT_BG);
    f.setForeground(PALE);
    f.setCaretColor(PALE);
    f.setSelectionColor(ACCENT_DEEP);
    f.setSelectedTextColor(new Color(0xF0FDFA));
    f.setFont(font(Font.BOLD, 11));
    f.setBorder(new EmptyBorder(0, 2, 0, 2));
    f.setMargin(new Insets(0, 0, 0, 0));
  }

  public static void styleCombo(JComboBox<?> combo) {
    if (combo == null) return;
    combo.setUI(new HawkEyeComboBoxUI());
    combo.setFont(font(Font.PLAIN, 12));
    combo.setForeground(PALE);
    combo.setBackground(INPUT_BG);
    combo.setOpaque(false);
    combo.setFocusable(false);
    combo.setBorder(comboBorder());
    combo.setPreferredSize(new Dimension(82, 28));
    combo.setMaximumRowCount(4);
  }

  private static void makeIconButton(JButton b, Dimension size) {
    b.setContentAreaFilled(false);
    b.setBorderPainted(false);
    b.setOpaque(false);
    b.setFocusable(false);
    b.setBorder(new EmptyBorder(2, 3, 2, 3));
    b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    if (size != null) {
      b.setPreferredSize(size);
      b.setMinimumSize(size);
      b.setMaximumSize(size);
    }
  }

  private static void makeChipButton(JButton b) {
    b.setFocusable(false);
    b.setFont(font(Font.BOLD, 11));
    b.setForeground(PALE);
    b.setBackground(new Color(0x1B4B57));
    b.setOpaque(true);
    b.setContentAreaFilled(true);
    b.setBorderPainted(false);
    b.setBorder(new EmptyBorder(5, 10, 5, 10));
    b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    b.setPreferredSize(null);
    b.putClientProperty("JButton.buttonType", "roundRect");
  }

  /** Styles every child of the legacy flow-laid filter panel (checkboxes, fields, combo, buttons). */
  public static void styleFilterPanel(JPanel panel) {
    if (panel == null) return;
    panel.setOpaque(false);
    panel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 7, 4));
    for (Component c : panel.getComponents()) {
      styleFilterComponent(c);
    }
  }

  private static void styleFilterComponent(Component c) {
    if (c instanceof JCheckBox) {
      styleCheckBox((JCheckBox) c);
    } else if (c instanceof JLabel) {
      c.setForeground(MUTED);
      c.setFont(font(Font.PLAIN, 12));
    } else if (c instanceof JTextField) {
      styleField((JTextField) c);
    } else if (c instanceof JComboBox) {
      styleCombo((JComboBox<?>) c);
    } else if (c instanceof JButton) {
      JButton b = (JButton) c;
      if (b.getText() == null || b.getText().trim().isEmpty()) {
        makeIconButton(b, new Dimension(28, 26));
      } else {
        makeChipButton(b);
      }
    }
  }

  /** Styles the small parameter controls that live in matchPanelmin (drawn above the bottom charts). */
  public static void styleParameterRow(JPanel panel) {
    if (panel == null) return;
    panel.setOpaque(false);
    for (Component c : panel.getComponents()) {
      if (c instanceof JLabel) {
        c.setForeground(MUTED);
        c.setFont(font(Font.PLAIN, 11));
      } else if (c instanceof JTextField) {
        styleInlineField((JTextField) c);
      } else if (c instanceof JButton) {
        makeIconButton((JButton) c, null);
      }
    }
  }

  /** Makes a JComponent transparent so the surrounding card paints through. */
  public static void clearBackground(JComponent c) {
    if (c == null) return;
    c.setOpaque(false);
  }

  // ---- small vector icons (replace the legacy black PNG glyphs) -----------------------------

  private static ImageIcon chevron(boolean up, int size, Color color) {
    BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      prepare(g);
      g.setColor(color);
      g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      int mid = size / 2;
      if (up) {
        g.drawLine(3, size - 5, mid, 5);
        g.drawLine(mid, 5, size - 3, size - 5);
      } else {
        g.drawLine(3, 5, mid, size - 5);
        g.drawLine(mid, size - 5, size - 3, 5);
      }
    } finally {
      g.dispose();
    }
    return new ImageIcon(img);
  }

  public static ImageIcon chevronUp() {
    return chevron(true, 16, PALE);
  }

  public static ImageIcon chevronDown() {
    return chevron(false, 16, PALE);
  }

  public static ImageIcon gear() {
    int size = 16;
    BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = img.createGraphics();
    try {
      prepare(g);
      g.setColor(PALE);
      g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      g.drawOval(4, 4, 9, 9);
      g.fillOval(7, 7, 3, 3);
      for (int i = 0; i < 8; i++) {
        double a = Math.PI * 2 * i / 8;
        int x1 = (int) Math.round(8 + Math.cos(a) * 6.2);
        int y1 = (int) Math.round(8 + Math.sin(a) * 6.2);
        int x2 = (int) Math.round(8 + Math.cos(a) * 8.2);
        int y2 = (int) Math.round(8 + Math.sin(a) * 8.2);
        g.drawLine(x1, y1, Math.min(size - 1, Math.max(0, x2)), Math.min(size - 1, Math.max(0, y2)));
      }
    } finally {
      g.dispose();
    }
    return new ImageIcon(img);
  }

  // ---- tiny list helper ----------------------------------------------------------------------

  public static List<String> titles(javax.swing.JTabbedPane tabs) {
    List<String> out = new ArrayList<String>();
    if (tabs == null) return out;
    for (int i = 0; i < tabs.getTabCount(); i++) out.add(tabs.getTitleAt(i));
    return out;
  }

  /** Unused placeholder kept for symmetry with old code style; keeps compilers from flagging imports. */
  public static JComponent spacer() {
    return (JComponent) Box.createHorizontalStrut(0);
  }

  /** Draws a soft rounded card surface used by the Hawk-Eye shell. */
  public static void paintCard(Graphics2D g, int x, int y, int w, int h, Color fill, int arc, boolean sheen) {
    if (w <= 0 || h <= 0) return;
    RoundRectangle2D shape = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1f, h - 1f, arc, arc);
    g.setColor(fill);
    g.fill(shape);
    if (sheen) {
      java.awt.Shape old = g.getClip();
      try {
        g.clip(shape);
        g.setPaint(
            new GradientPaint(
                x, y, new Color(255, 255, 255, 14), x, y + Math.min(52, h), new Color(255, 255, 255, 0)));
        g.fillRect(x, y, w, Math.min(52, h));
      } catch (Throwable ignored) {
      } finally {
        g.setClip(old);
      }
    }
    g.setColor(LINE);
    g.setStroke(new BasicStroke(1f));
    g.draw(shape);
  }
}
