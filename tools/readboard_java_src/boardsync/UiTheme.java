package boardsync;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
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
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/**
 * One small, self-contained Jade / Studio theme for the simplified readboard tool.
 *
 * <p>It uses FlatLaf Dark for native Swing controls (bundled into the shaded readboard jar) and adds
 * the same jade-ink cards, overlines, pills and custom buttons used by the refreshed main UI.
 * The tool is launched as its own process, so this theme is intentionally independent of the main
 * LizzieYzy resources and does not touch any protocol/state of the board synchronizer.
 */
final class UiTheme {
  private UiTheme() {}

  // ---- Jade Ink tokens (shared with the Studio rail look) ----
  static final Color BG_TOP = new Color(0x0E252C);
  static final Color BG_BOTTOM = new Color(0x09131F);
  static final Color BG_OUTER = new Color(0x071017);

  static final Color CARD_TOP = new Color(0x102730);
  static final Color CARD_BOTTOM = new Color(0x0B1C24);
  static final Color CARD_BORDER = new Color(0x22454E);
  static final Color CARD_TOP_LINE = new Color(0x2C5A61);

  static final Color ACCENT = new Color(0x2BB5A5);
  static final Color ACCENT_BRIGHT = new Color(0x7FE3D8);
  static final Color ACCENT_DEEP = new Color(0x0F766E);
  static final Color ACCENT_TEXT = new Color(0x8FE0D6);

  static final Color TEXT = new Color(0xEAF3F3);
  static final Color TEXT_STRONG = new Color(0xFFFFFF);
  static final Color MUTED = new Color(0x91A7B1);
  static final Color MUTED_SOFT = new Color(0x6F8792);
  static final Color DISABLED = new Color(0x5F7681);
  static final Color AMBER = new Color(0xF0B35B);
  static final Color AMBER_SOFT = new Color(0xE3B584);

  static final Color INPUT_BG = new Color(0x081820);
  static final Color INPUT_BORDER = new Color(0x2A4A54);

  static final Color BRAND_STUDIO = new Color(0x8FE0D6);
  static final String BRAND_STUDIO_TEXT = "READBOARD  \u00B7  STUDIO";
  static final String BRAND_SETTINGS_TEXT = "READBOARD  \u00B7  SETTINGS";
  static final String TOOL_VERSION_TEXT = "readboard_java 1.6.2";

  private static String family = "Dialog";
  private static int baseSize = 12;
  private static boolean installed;

  // ------------------------------------------------------------------ setup

  /**
   * Installs FlatLaf Dark plus our jade overrides. Must be called before any readboard frame or
   * dialog is created. {@code useJavaLooks} is accepted for backward compatibility with the
   * launcher's arguments; the refreshed tool uses its own consistent Jade/Studio theme in both
   * cases (it no longer switches to the old Windows/Metal LAF).
   */
  static void install(int fontSize, boolean useJavaLooks) {
    baseSize = Math.max(10, Math.min(30, fontSize));
    family = chooseFamily();
    try {
      Map<String, String> extra = new HashMap<String, String>();
      extra.put("@accentBaseColor", "#2BB5A5");
      extra.put("@accentBase2Color", "#3CC7B7");
      extra.put("@accentFocusColor", "#2BB5A5");
      extra.put("@background", "#0B1A22");
      extra.put("@foreground", "#EAF3F3");
      extra.put("@componentBackground", "#081820");
      extra.put("@disabledForeground", "#627A85");
      extra.put("@buttonBackground", "#14313A");
      extra.put("@buttonArrowColor", "#EAF3F3");
      FlatLaf.setGlobalExtraDefaults(extra);
      FlatDarkLaf.setup();
      installed = true;
    } catch (Throwable error) {
      installed = false;
      try {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
      } catch (Throwable ignored) {
        // Fall back to the default Swing LAF; custom painting still works.
      }
    }

    // FlatLaf window decorations give the small tool the same dark chrome as the Studio top bar.
    try {
      JFrame.setDefaultLookAndFeelDecorated(true);
      JDialog.setDefaultLookAndFeelDecorated(true);
    } catch (Throwable ignored) {
    }

    applyUiDefaults();
    applyGlobalFont();
    if (installed) {
      try {
        FlatLaf.updateUI();
      } catch (Throwable ignored) {
      }
    }
    try {
      ToolTipManager.sharedInstance().setInitialDelay(400);
      ToolTipManager.sharedInstance().setDismissDelay(15000);
    } catch (Throwable ignored) {
    }
  }

  private static String chooseFamily() {
    String[] candidates = {
      "Microsoft YaHei UI",
      "Microsoft YaHei",
      "Segoe UI",
      "PingFang SC",
      "Noto Sans CJK SC",
      "Noto Sans SC",
      "Source Han Sans SC",
      "Malgun Gothic",
      "Meiryo UI",
      "Arial",
      "Dialog"
    };
    try {
      Set<String> available =
          new HashSet<String>(
              Arrays.asList(
                  GraphicsEnvironment.getLocalGraphicsEnvironment()
                      .getAvailableFontFamilyNames()));
      for (String candidate : candidates) {
        if (available.contains(candidate)) return candidate;
      }
    } catch (Throwable ignored) {
    }
    return "Dialog";
  }

  private static void applyUiDefaults() {
    UIManager.put("Component.arc", Integer.valueOf(12));
    UIManager.put("Button.arc", Integer.valueOf(12));
    UIManager.put("TextComponent.arc", Integer.valueOf(10));
    UIManager.put("Component.focusWidth", Integer.valueOf(1));
    UIManager.put("Component.innerFocusWidth", Integer.valueOf(1));
    UIManager.put("Component.focusColor", new ColorUIResource(ACCENT));
    UIManager.put("Component.borderColor", new ColorUIResource(INPUT_BORDER));
    UIManager.put("Component.disabledBorderColor", new ColorUIResource(0x1C343C));
    UIManager.put("Component.focusedBorderColor", new ColorUIResource(ACCENT));

    UIManager.put("Panel.background", new ColorUIResource(BG_BOTTOM));
    UIManager.put("Label.foreground", new ColorUIResource(TEXT));
    UIManager.put("Label.disabledForeground", new ColorUIResource(DISABLED));
    UIManager.put("OptionPane.background", new ColorUIResource(0x0B1C24));
    UIManager.put("OptionPane.messageForeground", new ColorUIResource(TEXT));
    UIManager.put("OptionPane.border", BorderFactory.createEmptyBorder(12, 12, 12, 12));

    UIManager.put("TextField.background", new ColorUIResource(INPUT_BG));
    UIManager.put("TextField.foreground", new ColorUIResource(TEXT));
    UIManager.put("TextField.caretColor", new ColorUIResource(ACCENT_BRIGHT));
    UIManager.put("TextField.selectionColor", new ColorUIResource(new Color(43, 181, 165, 130)));
    UIManager.put("TextField.selectedTextColor", new ColorUIResource(TEXT_STRONG));
    UIManager.put("TextField.disabledBackground", new ColorUIResource(0x0B1C23));
    UIManager.put("TextField.disabledForeground", new ColorUIResource(0x627A85));
    UIManager.put("TextField.inactiveBackground", new ColorUIResource(INPUT_BG));
    UIManager.put("TextArea.inactiveBackground", new ColorUIResource(INPUT_BG));
    UIManager.put("TextComponent.selectionBackground", new ColorUIResource(new Color(43, 181, 165, 130)));

    UIManager.put("ToolTip.background", new ColorUIResource(0x0C1E26));
    UIManager.put("ToolTip.foreground", new ColorUIResource(TEXT));
    UIManager.put("ToolTip.borderColor", new ColorUIResource(INPUT_BORDER));
    UIManager.put("ToolTip.borderWidth", Integer.valueOf(1));
    UIManager.put("ToolTip.padding", new Insets(6, 9, 6, 9));

    UIManager.put("TitlePane.background", new ColorUIResource(0x09161D));
    UIManager.put("TitlePane.inactiveBackground", new ColorUIResource(0x0B1A22));
    UIManager.put("TitlePane.foreground", new ColorUIResource(0xD7E6E9));
    UIManager.put("TitlePane.inactiveForeground", new ColorUIResource(0x7C949E));
    UIManager.put("TitlePane.buttonHoverBackground", new ColorUIResource(0x17343D));
    UIManager.put("TitlePane.buttonPressedBackground", new ColorUIResource(0x102830));
  }

  private static void applyGlobalFont() {
    FontUIResource ui = new FontUIResource(family, Font.PLAIN, baseSize);
    try {
      Enumeration<Object> keys = UIManager.getDefaults().keys();
      while (keys.hasMoreElements()) {
        Object key = keys.nextElement();
        Object value = UIManager.get(key);
        if (value instanceof FontUIResource) UIManager.put(key, ui);
      }
      UIManager.put("defaultFont", ui);
      UIManager.put("OptionPane.buttonFont", ui);
      UIManager.put("OptionPane.messageFont", ui);
      UIManager.put("ToolTip.font", ui);
    } catch (Throwable ignored) {
    }
  }

  // ------------------------------------------------------------------ type scale

  static Font font(int style, float size) {
    float safe = Math.max(9f, Math.min(48f, size));
    return new Font(family, style, Math.round(safe));
  }

  /** Relative to the launcher's configured font size (normally 12). */
  static float fs(float delta) {
    return Math.max(9f, baseSize + delta);
  }

  static float fs() {
    return baseSize;
  }

  static int baseSize() {
    return baseSize;
  }

  // ------------------------------------------------------------------ labels

  static JLabel label(String text, Font font, Color color) {
    JLabel label = new JLabel(text == null ? "" : text);
    label.setFont(font);
    label.setForeground(color);
    label.setOpaque(false);
    return label;
  }

  /** Uppercase section heading with slight tracking, as used on the Studio rail cards. */
  static JLabel overline(String text) {
    Map<TextAttribute, Object> attributes = new HashMap<TextAttribute, Object>();
    attributes.put(TextAttribute.TRACKING, Float.valueOf(0.11f));
    Font tracking = font(Font.BOLD, fs(-2f)).deriveFont(attributes);
    JLabel label = new JLabel(text == null ? "" : text);
    label.setFont(tracking);
    label.setForeground(ACCENT_TEXT);
    label.setOpaque(false);
    return label;
  }

  static JLabel hint(String text) {
    JLabel label = label(text, font(Font.PLAIN, fs(-1f)), MUTED);
    label.setOpaque(false);
    return label;
  }

  static JComponent hairline() {
    JPanel line = new JPanel();
    line.setOpaque(false);
    line.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 22)));
    line.setPreferredSize(new Dimension(10, 1));
    line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
    return line;
  }

  // ------------------------------------------------------------------ layout helpers

  /**
   * Page header: brand overline + title + subtitle on the left, optional trailing component
   * (for example the sync status pill) vertically centred on the right.
   */
  static JPanel pageHeader(String overlineText, String titleText, String subtitleText, JComponent trailing) {
    JPanel header = new JPanel(new java.awt.BorderLayout(16, 0));
    header.setOpaque(false);
    JPanel left = new JPanel();
    left.setOpaque(false);
    left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
    JLabel overlineLabel = overline(overlineText);
    overlineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
    JLabel titleLabel = label(titleText, font(Font.BOLD, fs(9f)), TEXT_STRONG);
    titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
    JLabel subtitleLabel = label(subtitleText, font(Font.PLAIN, fs(-0.5f)), MUTED);
    subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
    left.add(overlineLabel);
    left.add(Box.createVerticalStrut(5));
    left.add(titleLabel);
    left.add(Box.createVerticalStrut(5));
    left.add(subtitleLabel);
    header.add(left, java.awt.BorderLayout.CENTER);
    if (trailing != null) {
      JPanel wrap = new JPanel(new java.awt.GridBagLayout());
      wrap.setOpaque(false);
      wrap.add(trailing);
      header.add(wrap, java.awt.BorderLayout.EAST);
    }
    return header;
  }

  /** A vertical label-over-field group used inside cards. */
  static JPanel fieldGroup(String labelText, JComponent field) {
    JPanel group = new JPanel(new java.awt.BorderLayout(0, 5));
    group.setOpaque(false);
    group.add(label(labelText, font(Font.PLAIN, fs(-1f)), MUTED), java.awt.BorderLayout.NORTH);
    group.add(field, java.awt.BorderLayout.CENTER);
    return group;
  }

  static JTextField textField(int preferredWidth, int preferredHeight) {
    JTextField field = new JTextField();
    field.setFont(font(Font.PLAIN, fs()));
    field.setForeground(TEXT);
    field.setCaretColor(ACCENT_BRIGHT);
    field.setBackground(INPUT_BG);
    field.setSelectionColor(new Color(43, 181, 165, 135));
    field.setSelectedTextColor(TEXT_STRONG);
    field.setHorizontalAlignment(JTextField.CENTER);
    field.setPreferredSize(new Dimension(preferredWidth, preferredHeight));
    field.setMinimumSize(new Dimension(42, preferredHeight));
    return field;
  }

  static JCheckBox checkBox(String text) {
    final JCheckBox box = new JCheckBox(text);
    styleToggle(box, false);
    return box;
  }

  static JRadioButton radioButton(String text) {
    final JRadioButton radio = new JRadioButton(text);
    styleToggle(radio, true);
    return radio;
  }

  private static void styleToggle(final AbstractButton button, final boolean radio) {
    button.setOpaque(false);
    button.setContentAreaFilled(false);
    button.setBorderPainted(false);
    button.setFocusPainted(false);
    button.setFont(font(Font.PLAIN, fs(-0.25f)));
    button.setForeground(TEXT);
    button.setIconTextGap(8);
    button.setBorder(new EmptyBorder(1, 0, 1, 0));
    button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    button.setIcon(new ToggleIcon(button, radio, false, false));
    button.setSelectedIcon(new ToggleIcon(button, radio, true, false));
    button.setDisabledIcon(new ToggleIcon(button, radio, false, true));
    button.setDisabledSelectedIcon(new ToggleIcon(button, radio, true, true));
    button.addFocusListener(
        new FocusAdapter() {
          @Override
          public void focusGained(FocusEvent e) {
            button.repaint();
          }

          @Override
          public void focusLost(FocusEvent e) {
            button.repaint();
          }
        });
    button.addPropertyChangeListener(
        "enabled",
        new PropertyChangeListener() {
          @Override
          public void propertyChange(PropertyChangeEvent evt) {
            button.setForeground(button.isEnabled() ? TEXT : DISABLED);
            button.repaint();
          }
        });
  }

  /** Custom jade check/radio glyph so selected toggles always use the accent colour. */
  private static final class ToggleIcon implements Icon {
    private final AbstractButton owner;
    private final boolean radio;
    private final boolean selected;
    private final boolean disabled;

    ToggleIcon(AbstractButton owner, boolean radio, boolean selected, boolean disabled) {
      this.owner = owner;
      this.radio = radio;
      this.selected = selected;
      this.disabled = disabled;
    }

    @Override
    public int getIconWidth() {
      return 18;
    }

    @Override
    public int getIconHeight() {
      return 18;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g2.translate(x, y);
      boolean focus = owner != null && owner.isFocusOwner() && !disabled;
      Color accent = disabled ? new Color(0x3D5B64) : ACCENT;
      Color border = disabled ? new Color(0x38535C) : new Color(0x7697A3);
      if (radio) {
        if (selected) {
          g2.setColor(accent);
          g2.fillOval(2, 2, 14, 14);
          g2.setColor(new Color(0x06171D));
          g2.fillOval(6, 6, 6, 6);
        } else {
          g2.setColor(new Color(0x0A1A21));
          g2.fillOval(2, 2, 14, 14);
          g2.setColor(border);
          g2.setStroke(new BasicStroke(1.5f));
          g2.drawOval(2, 2, 13, 13);
        }
      } else {
        RoundRectangle2D.Float box = new RoundRectangle2D.Float(2, 2, 14, 14, 4.5f, 4.5f);
        if (selected) {
          g2.setColor(accent);
          g2.fill(box);
          g2.setColor(new Color(0x06171D));
          g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
          g2.drawLine(5, 9, 8, 12);
          g2.drawLine(8, 12, 13, 5);
        } else {
          g2.setColor(new Color(0x0A1A21));
          g2.fill(box);
          g2.setColor(border);
          g2.setStroke(new BasicStroke(1.5f));
          g2.draw(box);
        }
      }
      if (focus) {
        g2.setColor(withAlpha(ACCENT_BRIGHT, 170));
        g2.setStroke(new BasicStroke(1.2f));
        if (radio) g2.drawOval(0, 0, 17, 17);
        else g2.drawRoundRect(0, 0, 17, 17, 6, 6);
      }
      g2.dispose();
    }
  }

  /**
   * Compact pill used in the header for live sync state. Call {@link #setState(boolean, String)}
   * from any thread; updates are marshalled to the EDT.
   */
  static final class StatusPill extends JLabel {
    private static final long serialVersionUID = 1L;
    private boolean active;

    StatusPill() {
      setOpaque(false);
      setFont(font(Font.BOLD, fs(-1.25f)));
      setBorder(new EmptyBorder(0, 0, 0, 0));
      setHorizontalAlignment(JLabel.CENTER);
    }

    void setState(final boolean active, final String text) {
      Runnable update =
          new Runnable() {
            @Override
            public void run() {
              StatusPill.this.active = active;
              setText(text == null ? "" : text);
              revalidate();
              repaint();
            }
          };
      runOnEdt(update);
    }

    @Override
    public Dimension getPreferredSize() {
      FontMetrics fm = getFontMetrics(getFont());
      String text = getText() == null ? "" : getText();
      return new Dimension(fm.stringWidth(text) + 42, 30);
    }

    @Override
    protected void paintComponent(Graphics g) {
      int w = getWidth();
      int h = getHeight();
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      RoundRectangle2D.Float pill = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h, h);
      g2.setColor(active ? new Color(17, 56, 55, 235) : new Color(10, 27, 34, 235));
      g2.fill(pill);
      g2.setColor(active ? withAlpha(ACCENT, 170) : new Color(0x2A4A54));
      g2.setStroke(new BasicStroke(1f));
      g2.draw(pill);
      int dot = 7;
      int dotX = 13;
      int dotY = (h - dot) / 2;
      if (active) {
        g2.setColor(withAlpha(ACCENT_BRIGHT, 62));
        g2.fillOval(dotX - 4, dotY - 4, dot + 8, dot + 8);
      }
      g2.setColor(active ? ACCENT_BRIGHT : MUTED);
      g2.fillOval(dotX, dotY, dot, dot);
      g2.setFont(getFont());
      FontMetrics fm = g2.getFontMetrics();
      String text = getText() == null ? "" : getText();
      g2.setColor(active ? new Color(0xD8F6F1) : new Color(0xB4C7CE));
      int baseline = (h - fm.getHeight()) / 2 + fm.getAscent();
      g2.drawString(text, 27, baseline);
      g2.dispose();
    }
  }

  /** Dot + text line used for the "board area selected / not selected" state. */
  static final class StateLine extends JLabel {
    private static final long serialVersionUID = 1L;
    private boolean ok;

    StateLine() {
      setOpaque(false);
      setFont(font(Font.PLAIN, fs(-0.25f)));
      setBorder(new EmptyBorder(0, 0, 0, 0));
    }

    void setState(final boolean ok, final String text) {
      Runnable update =
          new Runnable() {
            @Override
            public void run() {
              StateLine.this.ok = ok;
              setText(text == null ? "" : text);
              revalidate();
              repaint();
            }
          };
      runOnEdt(update);
    }

    @Override
    public Dimension getPreferredSize() {
      FontMetrics fm = getFontMetrics(getFont());
      String text = getText() == null ? "" : getText();
      return new Dimension(fm.stringWidth(text) + 20, Math.max(20, fm.getHeight() + 3));
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      int h = getHeight();
      int dot = 7;
      int dotY = (h - dot) / 2;
      if (ok) {
        g2.setColor(withAlpha(ACCENT_BRIGHT, 55));
        g2.fillOval(1, dotY - 4, dot + 8, dot + 8);
      }
      g2.setColor(ok ? ACCENT_BRIGHT : AMBER);
      g2.fillOval(3, dotY, dot, dot);
      g2.setFont(getFont());
      FontMetrics fm = g2.getFontMetrics();
      g2.setColor(ok ? TEXT : MUTED);
      String text = getText() == null ? "" : getText();
      g2.drawString(text, 19, (h - fm.getHeight()) / 2 + fm.getAscent());
      g2.dispose();
    }
  }

  private static void runOnEdt(Runnable task) {
    if (javax.swing.SwingUtilities.isEventDispatchThread()) task.run();
    else javax.swing.SwingUtilities.invokeLater(task);
  }

  static Color withAlpha(Color color, int alpha) {
    return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
  }

  // ------------------------------------------------------------------ custom painting surfaces

  /** Root window surface: jade-ink gradient, soft teal glow top-right, faint amber corner. */
  static final class RootPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    RootPanel() {
      super(new java.awt.BorderLayout());
      setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
      int w = getWidth();
      int h = getHeight();
      if (w <= 0 || h <= 0) return;
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOTTOM));
      g2.fillRect(0, 0, w, h);
      try {
        g2.setPaint(
            new RadialGradientPaint(
                w * 0.78f,
                12f,
                Math.max(180f, w * 0.55f),
                new float[] {0f, 1f},
                new Color[] {new Color(43, 181, 165, 38), new Color(43, 181, 165, 0)}));
        g2.fillRect(0, 0, w, h);
        g2.setPaint(
            new RadialGradientPaint(
                0f,
                h,
                Math.max(180f, w * 0.48f),
                new float[] {0f, 1f},
                new Color[] {new Color(251, 191, 36, 16), new Color(251, 191, 36, 0)}));
        g2.fillRect(0, 0, w, h);
      } catch (Throwable ignored) {
        // Gradient glows are decorative only.
      }
      g2.dispose();
    }
  }

  /** Rounded dark-ink card used for every section in the tool and settings dialogs. */
  static final class CardPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    CardPanel() {
      super(new java.awt.BorderLayout(0, 10));
      setOpaque(false);
      setBorder(new EmptyBorder(16, 18, 16, 18));
    }

    @Override
    protected void paintComponent(Graphics g) {
      int w = getWidth();
      int h = getHeight();
      if (w <= 0 || h <= 0) return;
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      RoundRectangle2D.Float card =
          new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 18f, 18f);
      g2.setPaint(new GradientPaint(0, 0, CARD_TOP, 0, h, CARD_BOTTOM));
      g2.fill(card);
      Shape oldClip = g2.getClip();
      g2.clip(card);
      try {
        g2.setPaint(
            new RadialGradientPaint(
                w * 0.88f,
                0f,
                Math.max(120f, w * 0.7f),
                new float[] {0f, 1f},
                new Color[] {new Color(43, 181, 165, 20), new Color(43, 181, 165, 0)}));
        g2.fillRect(0, 0, w, h);
      } catch (Throwable ignored) {
      }
      g2.setClip(oldClip);
      g2.setColor(CARD_BORDER);
      g2.setStroke(new BasicStroke(1f));
      g2.draw(card);
      g2.setColor(withAlpha(CARD_TOP_LINE, 140));
      g2.draw(
          new RoundRectangle2D.Float(
              1.5f, 1.5f, w - 3f, h - 3f, 16f, 16f));
      g2.dispose();
    }
  }

  /** Creates an ink card with an overline heading and the supplied content component. */
  static JPanel card(String overlineText, JComponent content) {
    CardPanel card = new CardPanel();
    card.add(overline(overlineText), java.awt.BorderLayout.NORTH);
    card.add(content, java.awt.BorderLayout.CENTER);
    return card;
  }

  // ------------------------------------------------------------------ buttons

  enum ButtonKind {
    PRIMARY,
    SECONDARY,
    SOFT,
    GHOST,
    WARNING
  }

  /**
   * Builds a custom-painted rounded button. The button is a real {@link JButton}, so all original
   * action listeners/keyboard activation work unchanged; only painting is themed.
   */
  static JButton button(String text, ButtonKind kind, int height) {
    return new JadeButton(text, kind, height);
  }

  static void setButtonKind(JButton button, ButtonKind kind) {
    if (button instanceof JadeButton) {
      ((JadeButton) button).setKind(kind);
    }
  }

  private static final class JadeButton extends JButton {
    private static final long serialVersionUID = 1L;
    private ButtonKind kind;
    private final int height;

    JadeButton(String text, ButtonKind kind, int height) {
      super(text == null ? "" : text);
      this.kind = kind == null ? ButtonKind.SECONDARY : kind;
      this.height = height;
      setOpaque(false);
      setContentAreaFilled(false);
      setBorderPainted(false);
      setFocusPainted(false);
      setRolloverEnabled(true);
      setBorder(new EmptyBorder(0, 0, 0, 0));
      setAlignmentX(Component.LEFT_ALIGNMENT);
      setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      setFont(
          font(
              this.kind == ButtonKind.PRIMARY || this.kind == ButtonKind.WARNING
                  ? Font.BOLD
                  : Font.PLAIN,
              fs(height >= 44 ? 1f : height >= 36 ? -0.25f : -1f)));
      setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }

    void setKind(ButtonKind kind) {
      if (kind == null || this.kind == kind) return;
      this.kind = kind;
      setFont(
          font(
              this.kind == ButtonKind.PRIMARY || this.kind == ButtonKind.WARNING
                  ? Font.BOLD
                  : Font.PLAIN,
              fs(height >= 44 ? 1f : height >= 36 ? -0.25f : -1f)));
      revalidate();
      repaint();
    }

    @Override
    public Dimension getPreferredSize() {
      FontMetrics fm = getFontMetrics(getFont());
      String text = getText() == null ? "" : getText();
      int pad = height >= 44 ? 28 : height >= 36 ? 22 : 18;
      return new Dimension(Math.max(height + 44, fm.stringWidth(text) + pad * 2), height);
    }

    @Override
    protected void paintComponent(Graphics g) {
      int w = getWidth();
      int h = getHeight();
      if (w <= 0 || h <= 0) return;
      Graphics2D g2 = (Graphics2D) g.create();
      g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      boolean enabled = isEnabled();
      boolean hover = enabled && getModel().isRollover();
      boolean pressed = enabled && getModel().isPressed();
      float arc = Math.min(16f, h - 4f);

      Color top;
      Color bottom;
      Color border;
      Color textColor;
      if (!enabled) {
        top = new Color(0x10232A);
        bottom = new Color(0x0E1E25);
        border = new Color(0x1D343C);
        textColor = DISABLED;
      } else if (kind == ButtonKind.PRIMARY) {
        top = pressed ? new Color(0x0B625C) : hover ? new Color(0x1AC3B4) : new Color(0x16A99C);
        bottom = pressed ? new Color(0x0A5852) : hover ? new Color(0x108F85) : new Color(0x0E7D73);
        border = withAlpha(ACCENT_BRIGHT, pressed ? 70 : 120);
        textColor = TEXT_STRONG;
      } else if (kind == ButtonKind.WARNING) {
        top = pressed ? new Color(0x2A1E0F) : hover ? new Color(0x493720) : new Color(0x3A2C18);
        bottom = pressed ? new Color(0x241A0D) : hover ? new Color(0x3E2E1A) : new Color(0x312413);
        border = new Color(0x8A6A33);
        textColor = new Color(0xFFD89B);
      } else if (kind == ButtonKind.SOFT) {
        top = pressed ? new Color(0x0D2C2D) : hover ? new Color(0x174A48) : new Color(0x123B3C);
        bottom = pressed ? new Color(0x0B2627) : hover ? new Color(0x133F3E) : new Color(0x0F3132);
        border = new Color(0x2E6C68);
        textColor = new Color(0xD3F4EF);
      } else if (kind == ButtonKind.GHOST) {
        top = pressed ? withAlpha(TEXT_STRONG, 18) : hover ? withAlpha(TEXT_STRONG, 11) : withAlpha(TEXT_STRONG, 0);
        bottom = top;
        border = withAlpha(TEXT_STRONG, 0);
        textColor = hover || pressed ? TEXT : new Color(0xB7CBD3);
      } else {
        top = pressed ? new Color(0x0D222A) : hover ? new Color(0x1A3D48) : new Color(0x13303A);
        bottom = pressed ? new Color(0x0B1C23) : hover ? new Color(0x15343E) : new Color(0x0F262F);
        border = new Color(0x2A4E58);
        textColor = TEXT;
      }

      RoundRectangle2D.Float shape =
          new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, arc, arc);
      if (enabled && (kind == ButtonKind.PRIMARY || pressed)) {
        g2.setColor(new Color(0, 0, 0, 55));
        g2.fill(new RoundRectangle2D.Float(0.5f, 2f, w - 1f, h - 1f, arc, arc));
      }
      if (top.getAlpha() > 0 || bottom.getAlpha() > 0) {
        g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        g2.fill(shape);
      }
      if (border.getAlpha() > 0) {
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(shape);
      }
      if (isFocusOwner() && enabled) {
        g2.setColor(withAlpha(ACCENT_BRIGHT, 150));
        g2.setStroke(new BasicStroke(1.4f));
        g2.draw(new RoundRectangle2D.Float(2.5f, 2.5f, w - 5f, h - 5f, Math.max(4f, arc - 3f), Math.max(4f, arc - 3f)));
      }
      g2.setFont(getFont());
      FontMetrics fm = g2.getFontMetrics();
      String text = getText() == null ? "" : getText();
      int textWidth = fm.stringWidth(text);
      int x = Math.max(4, (w - textWidth) / 2);
      int baseline = (h - fm.getHeight()) / 2 + fm.getAscent();
      g2.setColor(textColor);
      g2.drawString(text, x, baseline);
      g2.dispose();
    }
  }
}
