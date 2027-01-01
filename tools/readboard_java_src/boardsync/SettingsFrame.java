package boardsync;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/**
 * Settings dialog for color recognition and sync automation.
 *
 * <p>All original fields, defaults, clamping rules, config keys and apply/cancel/reset behaviour
 * remain unchanged; the dialog is rebuilt as two Jade/Studio cards plus a tuning-tips card.
 */
public class SettingsFrame
extends JDialog {
    private static final long serialVersionUID = 3L;

    private JTextField txtBlackOffset;
    private JTextField txtBlackPercent;
    private JTextField txtWhiteOffset;
    private JTextField txtWhitePercent;
    private JTextField txtSyncInterval;
    private JTextField txtGrayOffset;
    private JCheckBox chkAutoMin;
    private JCheckBox chkVerifyPlacedMove;
    private JCheckBox chkPlayPonder;
    private JButton btnReset;
    private JButton btnApply;
    private JButton btnCancel;

    public SettingsFrame(Window owner) {
        super(owner);
        this.setResizable(false);
        this.setTitle(BoardSyncTool.resourceBundle.getString("SettingsFrame.title"));
        try {
            this.setIconImage(ImageIO.read(ToolFrame.class.getResourceAsStream("/assets/logo.png")));
        }
        catch (IOException e) {
            e.printStackTrace();
        }

        this.txtBlackOffset = UiTheme.textField(96, 32);
        this.txtBlackPercent = UiTheme.textField(96, 32);
        this.txtWhiteOffset = UiTheme.textField(96, 32);
        this.txtWhitePercent = UiTheme.textField(96, 32);
        this.txtGrayOffset = UiTheme.textField(96, 32);
        this.txtSyncInterval = UiTheme.textField(96, 32);
        this.chkAutoMin = UiTheme.checkBox(res("SettingsFrame.lblAutoMin"));
        this.chkVerifyPlacedMove = UiTheme.checkBox(res("SettingsFrame.lblVerifyPlacedMove"));
        this.chkPlayPonder = UiTheme.checkBox(res("SettingsFrame.lblPlayPonder"));
        this.chkPlayPonder.setToolTipText(res("SettingsFrame.lblPlayPonder.toolTips"));
        this.btnReset = UiTheme.button(res("SettingsFrame.btnReset"), UiTheme.ButtonKind.GHOST, 38);
        this.btnCancel = UiTheme.button(res("SettingsFrame.btnCancel"), UiTheme.ButtonKind.SECONDARY, 38);
        this.btnApply = UiTheme.button(res("SettingsFrame.btnApply"), UiTheme.ButtonKind.PRIMARY, 38);

        this.txtBlackOffset.setDocument(new IntDocument());
        this.txtBlackPercent.setDocument(new IntDocument());
        this.txtWhiteOffset.setDocument(new IntDocument());
        this.txtWhitePercent.setDocument(new IntDocument());
        this.txtGrayOffset.setDocument(new IntDocument());
        this.txtSyncInterval.setDocument(new IntDocument());

        this.btnReset.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                SettingsFrame.this.txtBlackOffset.setText("96");
                SettingsFrame.this.txtBlackPercent.setText("33");
                SettingsFrame.this.txtWhiteOffset.setText("96");
                SettingsFrame.this.txtWhitePercent.setText("33");
                SettingsFrame.this.txtGrayOffset.setText("50");
                SettingsFrame.this.txtSyncInterval.setText("200");
                SettingsFrame.this.chkAutoMin.setSelected(true);
                SettingsFrame.this.chkVerifyPlacedMove.setSelected(true);
                SettingsFrame.this.chkPlayPonder.setSelected(true);
            }
        });
        this.btnApply.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                BoardSyncTool.config.blackOffset = Utils.parseTextToInt(SettingsFrame.this.txtBlackOffset, BoardSyncTool.config.blackOffset, 0, 255);
                BoardSyncTool.config.blackPercent = Utils.parseTextToInt(SettingsFrame.this.txtBlackPercent, BoardSyncTool.config.blackPercent, 1, 100);
                BoardSyncTool.config.whiteOffset = Utils.parseTextToInt(SettingsFrame.this.txtWhiteOffset, BoardSyncTool.config.whiteOffset, 0, 255);
                BoardSyncTool.config.whitePercent = Utils.parseTextToInt(SettingsFrame.this.txtWhitePercent, BoardSyncTool.config.whitePercent, 1, 100);
                BoardSyncTool.config.grayOffset = Utils.parseTextToInt(SettingsFrame.this.txtGrayOffset, BoardSyncTool.config.grayOffset, 0, 255);
                BoardSyncTool.config.keepSyncIntervalMillseconds = Utils.parseTextToInt(SettingsFrame.this.txtSyncInterval, BoardSyncTool.config.keepSyncIntervalMillseconds);
                BoardSyncTool.config.autoMinimize = SettingsFrame.this.chkAutoMin.isSelected();
                BoardSyncTool.config.verifyPlacedMove = SettingsFrame.this.chkVerifyPlacedMove.isSelected();
                BoardSyncTool.config.playPonder = SettingsFrame.this.chkPlayPonder.isSelected();
                try {
                    BoardSyncTool.config.saveAndWriteConfig();
                }
                catch (IOException e1) {
                    e1.printStackTrace();
                }
                SettingsFrame.this.setVisible(false);
                BoardSyncTool.toolFrame.sendPlayPonder();
            }
        });
        this.btnCancel.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                SettingsFrame.this.setVisible(false);
            }
        });

        this.loadValue();
        this.initComponents();
    }

    private String res(String key) {
        return BoardSyncTool.resourceBundle.getString(key);
    }

    private void initComponents() {
        UiTheme.RootPanel root = new UiTheme.RootPanel();
        root.setBorder(new EmptyBorder(20, 24, 18, 24));

        JPanel header =
            UiTheme.pageHeader(
                UiTheme.BRAND_SETTINGS_TEXT,
                this.res("SettingsFrame.title"),
                this.res("SettingsFrame.header.subtitle"),
                null);
        JPanel headerWrap = new JPanel(new BorderLayout());
        headerWrap.setOpaque(false);
        headerWrap.add(header, BorderLayout.CENTER);
        headerWrap.setBorder(new EmptyBorder(0, 0, 14, 0));
        root.add(headerWrap, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridBagLayout());
        cards.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.BOTH;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 12, 0);

        JPanel columns = new JPanel(new GridLayout(1, 2, 14, 0));
        columns.setOpaque(false);
        columns.add(this.buildRecognitionCard());
        columns.add(this.buildSyncCard());
        cards.add(columns, c);

        c.gridy = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 0, 0);
        cards.add(this.buildTipsCard(), c);
        root.add(cards, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(16, 0, 0, 0));
        footer.add(this.btnReset, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(this.btnCancel);
        actions.add(this.btnApply);
        footer.add(actions, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        this.setContentPane(root);
        this.pack();
        this.setMinimumSize(this.getPreferredSize());
        this.setLocationRelativeTo(this.getOwner());
    }

    private JComponent buildRecognitionCard() {
        JPanel grid = new JPanel(new GridLayout(3, 2, 14, 12));
        grid.setOpaque(false);
        grid.add(UiTheme.fieldGroup(this.res("SettingsFrame.lblBlackOffset"), this.txtBlackOffset));
        grid.add(UiTheme.fieldGroup(this.res("SettingsFrame.lblBlackPercent"), this.txtBlackPercent));
        grid.add(UiTheme.fieldGroup(this.res("SettingsFrame.lblWhiteOffset"), this.txtWhiteOffset));
        grid.add(UiTheme.fieldGroup(this.res("SettingsFrame.lblWhitePercent"), this.txtWhitePercent));
        grid.add(UiTheme.fieldGroup(this.res("SettingsFrame.lblGrayOffset"), this.txtGrayOffset));
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        grid.add(filler);
        return UiTheme.card(this.res("SettingsFrame.section.recognition"), grid);
    }

    private JComponent buildSyncCard() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;

        JPanel intervalWrap = new JPanel(new BorderLayout());
        intervalWrap.setOpaque(false);
        intervalWrap.add(
            UiTheme.fieldGroup(this.res("SettingsFrame.lblSyncInterval"), this.txtSyncInterval),
            BorderLayout.WEST);
        c.gridy = 0;
        c.insets = new Insets(0, 0, 14, 0);
        content.add(intervalWrap, c);

        c.gridy = 1;
        content.add(UiTheme.hairline(), c);

        JPanel checks = new JPanel();
        checks.setOpaque(false);
        checks.setLayout(new BoxLayout(checks, BoxLayout.Y_AXIS));
        this.chkAutoMin.setAlignmentX(Component.LEFT_ALIGNMENT);
        this.chkVerifyPlacedMove.setAlignmentX(Component.LEFT_ALIGNMENT);
        this.chkPlayPonder.setAlignmentX(Component.LEFT_ALIGNMENT);
        checks.add(this.chkAutoMin);
        checks.add(Box.createVerticalStrut(8));
        checks.add(this.chkVerifyPlacedMove);
        checks.add(Box.createVerticalStrut(8));
        checks.add(this.chkPlayPonder);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 0, 0);
        content.add(checks, c);

        return UiTheme.card(this.res("SettingsFrame.section.sync"), content);
    }

    private JComponent buildTipsCard() {
        JPanel tips = new JPanel();
        tips.setOpaque(false);
        tips.setLayout(new BoxLayout(tips, BoxLayout.Y_AXIS));
        tips.add(this.tipRow(this.res("SettingsFrame.notice1")));
        tips.add(Box.createVerticalStrut(5));
        tips.add(this.tipRow(this.res("SettingsFrame.notice2")));
        return UiTheme.card(this.res("SettingsFrame.section.tips"), tips);
    }

    private JComponent tipRow(String text) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        JLabel bullet = UiTheme.label("\u2022", UiTheme.font(Font.BOLD, UiTheme.fs()), UiTheme.ACCENT);
        row.add(bullet, BorderLayout.WEST);
        row.add(
            UiTheme.label(text, UiTheme.font(Font.PLAIN, UiTheme.fs(-1f)), UiTheme.MUTED),
            BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    private void loadValue() {
        this.txtBlackOffset.setText(String.valueOf(BoardSyncTool.config.blackOffset));
        this.txtBlackPercent.setText(String.valueOf(BoardSyncTool.config.blackPercent));
        this.txtWhiteOffset.setText(String.valueOf(BoardSyncTool.config.whiteOffset));
        this.txtWhitePercent.setText(String.valueOf(BoardSyncTool.config.whitePercent));
        this.txtGrayOffset.setText(String.valueOf(BoardSyncTool.config.grayOffset));
        this.txtSyncInterval.setText(String.valueOf(BoardSyncTool.config.keepSyncIntervalMillseconds));
        this.chkAutoMin.setSelected(BoardSyncTool.config.autoMinimize);
        this.chkVerifyPlacedMove.setSelected(BoardSyncTool.config.verifyPlacedMove);
        this.chkPlayPonder.setSelected(BoardSyncTool.config.playPonder);
    }
}
