package boardsync;

import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.Document;

/**
 * Synchronization Tool window.
 *
 * <p>The window was rebuilt as a Jade/Studio two-column card layout (board selection + auto play on
 * the left, sync actions/tools on the right). Every original control, listener, stdin command and
 * public field used by BoardSyncTool/Config is preserved; only presentation code changed.
 */
public class ToolFrame
extends JFrame {
    private static final long serialVersionUID = 1L;
    public boolean isKeepSyncing = false;
    public boolean keepSyncThreadInterrupted = false;

    private final JButton btnSelectBoard;
    private final JButton btnSelectRow1;
    private final JButton btnHelp;
    private final JButton btnKeepSync;
    private final JButton btnOneTimeSync;
    private final JButton btnSettings;
    public final JCheckBox chkBothSync;
    private final JCheckBox chkAutoPlay;
    private final JRadioButton rdoPlayBlack;
    private final JRadioButton rdoPlayWhite;
    public final JTextField txtTotalVisits;
    public final JTextField txtTotalTime;
    public final JTextField txtFirstVisits;
    private final JTextField txtBoardWidth;
    private final JTextField txtBoardHeight;
    private final JButton btnPass;
    private final JButton btnClear;
    private final JButton btnToggleAnalyze;
    private final ButtonGroup rdoGroup = new ButtonGroup();
    private JFrame thisFrame;
    private UiTheme.StatusPill statusPill;
    private UiTheme.StateLine boardStateLine;

    public ToolFrame() {
        thisFrame = this;

        // ---- controls (same types/public fields, themed paint) ----
        btnKeepSync = UiTheme.button(
            String.valueOf(BoardSyncTool.resourceBundle.getString("ToolFrame.btnKeepSync"))
                + "(" + BoardSyncTool.config.keepSyncIntervalMillseconds + "ms)",
            UiTheme.ButtonKind.PRIMARY, 46);
        btnOneTimeSync = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnOneTimeSync"),
            UiTheme.ButtonKind.SECONDARY, 38);
        btnSettings = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnSettings"),
            UiTheme.ButtonKind.GHOST, 32);
        btnHelp = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnHelp"),
            UiTheme.ButtonKind.GHOST, 32);
        btnSelectBoard = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnSelectBoard"),
            UiTheme.ButtonKind.SOFT, 36);
        btnSelectRow1 = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnSelectRow1"),
            UiTheme.ButtonKind.SECONDARY, 36);
        btnToggleAnalyze = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnToggleAnalyze"),
            UiTheme.ButtonKind.SECONDARY, 34);
        btnPass = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnPass"),
            UiTheme.ButtonKind.SECONDARY, 34);
        btnClear = UiTheme.button(
            BoardSyncTool.resourceBundle.getString("ToolFrame.btnClear"),
            UiTheme.ButtonKind.SECONDARY, 34);

        chkBothSync = UiTheme.checkBox(
            BoardSyncTool.resourceBundle.getString("ToolFrame.chkBothSync"));
        chkAutoPlay = UiTheme.checkBox(
            BoardSyncTool.resourceBundle.getString("ToolFrame.chkAutoPlay"));
        rdoPlayBlack = UiTheme.radioButton(
            BoardSyncTool.resourceBundle.getString("ToolFrame.rdoPlayBlack"));
        rdoPlayWhite = UiTheme.radioButton(
            BoardSyncTool.resourceBundle.getString("ToolFrame.rdoPlayWhite"));

        txtTotalVisits = UiTheme.textField(86, 32);
        txtTotalTime = UiTheme.textField(86, 32);
        txtFirstVisits = UiTheme.textField(86, 32);
        txtBoardWidth = UiTheme.textField(52, 32);
        txtBoardHeight = UiTheme.textField(52, 32);

        final ButtonGroup rdoGroup = this.rdoGroup;
        rdoGroup.add(this.rdoPlayBlack);
        rdoGroup.add(this.rdoPlayWhite);
        this.chkBothSync.setSelected(BoardSyncTool.config.lastTimeBothSync);
        if (this.chkBothSync.isSelected()) {
            Utils.send("bothSync");
            this.rdoPlayBlack.setEnabled(false);
            this.rdoPlayWhite.setEnabled(false);
            this.txtFirstVisits.setEnabled(false);
            this.txtTotalTime.setEnabled(false);
            this.txtTotalVisits.setEnabled(false);
        } else {
            Utils.send("nobothSync");
            this.chkAutoPlay.setEnabled(false);
            this.rdoPlayBlack.setEnabled(false);
            this.rdoPlayWhite.setEnabled(false);
            this.txtFirstVisits.setEnabled(false);
            this.txtTotalTime.setEnabled(false);
            this.txtTotalVisits.setEnabled(false);
        }
        this.chkBothSync.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                if (ToolFrame.this.chkBothSync.isSelected()) {
                    ToolFrame.this.chkAutoPlay.setEnabled(true);
                    Utils.send("bothSync");
                } else {
                    Utils.send("nobothSync");
                    rdoGroup.remove(ToolFrame.this.rdoPlayBlack);
                    rdoGroup.remove(ToolFrame.this.rdoPlayWhite);
                    ToolFrame.this.chkAutoPlay.setEnabled(false);
                    ToolFrame.this.rdoPlayBlack.setSelected(false);
                    ToolFrame.this.rdoPlayWhite.setSelected(false);
                    ToolFrame.this.chkAutoPlay.setSelected(false);
                    ToolFrame.this.rdoPlayBlack.setEnabled(false);
                    ToolFrame.this.rdoPlayWhite.setEnabled(false);
                    ToolFrame.this.txtFirstVisits.setEnabled(false);
                    ToolFrame.this.txtTotalTime.setEnabled(false);
                    ToolFrame.this.txtTotalVisits.setEnabled(false);
                    rdoGroup.add(ToolFrame.this.rdoPlayBlack);
                    rdoGroup.add(ToolFrame.this.rdoPlayWhite);
                }
            }
        });
        this.chkAutoPlay.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                if (ToolFrame.this.chkAutoPlay.isSelected()) {
                    ToolFrame.this.rdoPlayBlack.setEnabled(true);
                    ToolFrame.this.rdoPlayWhite.setEnabled(true);
                    ToolFrame.this.txtFirstVisits.setEnabled(true);
                    ToolFrame.this.txtTotalTime.setEnabled(true);
                    ToolFrame.this.txtTotalVisits.setEnabled(true);
                } else {
                    rdoGroup.remove(ToolFrame.this.rdoPlayBlack);
                    rdoGroup.remove(ToolFrame.this.rdoPlayWhite);
                    ToolFrame.this.rdoPlayBlack.setSelected(false);
                    ToolFrame.this.rdoPlayWhite.setSelected(false);
                    ToolFrame.this.rdoPlayBlack.setEnabled(false);
                    ToolFrame.this.rdoPlayWhite.setEnabled(false);
                    ToolFrame.this.txtFirstVisits.setEnabled(false);
                    ToolFrame.this.txtTotalTime.setEnabled(false);
                    ToolFrame.this.txtTotalVisits.setEnabled(false);
                    rdoGroup.add(ToolFrame.this.rdoPlayBlack);
                    rdoGroup.add(ToolFrame.this.rdoPlayWhite);
                }
            }
        });
        this.txtBoardHeight.setDocument(new IntDocument());
        this.txtBoardWidth.setDocument(new IntDocument());
        this.txtFirstVisits.setDocument(new IntDocument());
        this.txtTotalTime.setDocument(new IntDocument());
        this.txtTotalVisits.setDocument(new IntDocument());
        Document dtTxtBoardHeight = this.txtBoardHeight.getDocument();
        dtTxtBoardHeight.addDocumentListener(new DocumentListener(){

            @Override
            public void insertUpdate(DocumentEvent e) {
                ToolFrame.this.updateBoardHeight();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ToolFrame.this.updateBoardHeight();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ToolFrame.this.updateBoardHeight();
            }
        });
        Document dtTxtBoardWidth = this.txtBoardWidth.getDocument();
        dtTxtBoardWidth.addDocumentListener(new DocumentListener(){

            @Override
            public void insertUpdate(DocumentEvent e) {
                ToolFrame.this.updateBoardWidth();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ToolFrame.this.updateBoardWidth();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ToolFrame.this.updateBoardWidth();
            }
        });
        Document dtTxtFirstVisits = this.txtFirstVisits.getDocument();
        dtTxtFirstVisits.addDocumentListener(new DocumentListener(){

            @Override
            public void insertUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }
        });
        Document dtTxtTotalTime = this.txtTotalTime.getDocument();
        dtTxtTotalTime.addDocumentListener(new DocumentListener(){

            @Override
            public void insertUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }
        });
        Document DTtxtTotalVisits = this.txtTotalVisits.getDocument();
        DTtxtTotalVisits.addDocumentListener(new DocumentListener(){

            @Override
            public void insertUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }
        });
        this.rdoPlayBlack.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }
        });
        this.rdoPlayWhite.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                ToolFrame.this.sendAutoPlayInfo();
            }
        });
        this.bindActions();
        this.loadValue();

        this.setTitle(BoardSyncTool.resourceBundle.getString("ToolFrame.title"));
        try {
            this.setIconImage(ImageIO.read(ToolFrame.class.getResourceAsStream("/assets/logo.png")));
        }
        catch (IOException e) {
            e.printStackTrace();
        }
        this.setResizable(false);
        this.initComponents();
        this.sendPlayPonder();
        this.setAlwaysOnTop(true);
        this.setLocation(BoardSyncTool.config.locationX, BoardSyncTool.config.locationY);
        this.addWindowListener(new WindowAdapter(){

            @Override
            public void windowClosing(WindowEvent e) {
                BoardSyncTool.shutdown();
            }
        });
    }

    private void loadValue() {
        this.txtBoardWidth.setText(String.valueOf(BoardSyncTool.boardWidth));
        this.txtBoardHeight.setText(String.valueOf(BoardSyncTool.boardHeight));
        if (BoardSyncTool.config.lastTimeTotalTime > 0) {
            this.txtTotalTime.setText(String.valueOf(BoardSyncTool.config.lastTimeTotalTime));
        }
        if (BoardSyncTool.config.lastTimeTotalVisits > 0) {
            this.txtTotalVisits.setText(String.valueOf(BoardSyncTool.config.lastTimeTotalVisits));
        }
        if (BoardSyncTool.config.lastTimeFirstVisits > 0) {
            this.txtFirstVisits.setText(String.valueOf(BoardSyncTool.config.lastTimeFirstVisits));
        }
    }

    private void updateBoardHeight() {
        try {
            BoardSyncTool.boardHeight = Integer.parseInt(this.txtBoardHeight.getText());
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    private void updateBoardWidth() {
        try {
            BoardSyncTool.boardWidth = Integer.parseInt(this.txtBoardWidth.getText());
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
    }

    /** All original button actions: same stdin commands, dialogs and state changes as 1.6.2. */
    private void bindActions() {
        this.btnSelectBoard.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent arg0) {
                SwingUtilities.invokeLater(new Runnable(){

                    @Override
                    public void run() {
                        ToolFrame.this.selectBoard(false);
                    }
                });
            }
        });
        this.btnSelectRow1.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent arg0) {
                SwingUtilities.invokeLater(new Runnable(){

                    @Override
                    public void run() {
                        ToolFrame.this.selectBoard(true);
                    }
                });
            }
        });
        this.btnHelp.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent arg0) {
                try {
                    Desktop.getDesktop().open(new File("readboard_java" + File.separator + BoardSyncTool.resourceBundle.getString("Help.helpFileName")));
                }
                catch (IOException e) {
                    e.printStackTrace();
                }
            }
        });
        this.btnKeepSync.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                if (ToolFrame.this.isKeepSyncing) {
                    ToolFrame.this.stopKeepSync();
                } else {
                    ToolFrame.this.startKeepSync();
                }
            }
        });
        this.btnOneTimeSync.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent arg0) {
                BoardOCR boardOCR = new BoardOCR();
                try {
                    if (BoardSyncTool.isWindows) {
                        ToolFrame.this.setExtendedState(1);
                    }
                    if (BoardSyncTool.boardPosition == null) {
                        Utils.showMssage(BoardSyncTool.toolFrame, BoardSyncTool.resourceBundle.getString("ToolFrame.noBoard"), BoardSyncTool.resourceBundle.getString("ToolFrame.information"));
                        return;
                    }
                    Utils.send("start " + BoardSyncTool.boardWidth + " " + BoardSyncTool.boardHeight + " ");
                    boardOCR.oneTimeSync();
                    if (BoardSyncTool.isWindows) {
                        ToolFrame.this.setExtendedState(0);
                    }
                }
                catch (AWTException e) {
                    e.printStackTrace();
                }
            }
        });
        this.btnSettings.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent arg0) {
                SettingsFrame settingsFrame = new SettingsFrame((Window)ToolFrame.this.thisFrame);
                settingsFrame.setVisible(true);
            }
        });
        this.btnToggleAnalyze.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                Utils.send("noponder");
            }
        });
        this.btnPass.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                Utils.send("pass");
            }
        });
        this.btnClear.addActionListener(new ActionListener(){

            @Override
            public void actionPerformed(ActionEvent e) {
                Utils.send("clear");
            }
        });
    }

    // ======================================================================================
    // Jade / Studio layout
    // ======================================================================================

    private String res(String key) {
        return BoardSyncTool.resourceBundle.getString(key);
    }

    private void initComponents() {
        UiTheme.RootPanel root = new UiTheme.RootPanel();
        root.setBorder(new EmptyBorder(20, 24, 20, 24));
        root.add(this.buildHeader(), BorderLayout.NORTH);
        root.add(this.buildBody(), BorderLayout.CENTER);
        this.setContentPane(root);
        this.pack();
        this.setMinimumSize(this.getPreferredSize());
        this.setLocationRelativeTo(null);
    }

    private JComponent buildHeader() {
        this.statusPill = new UiTheme.StatusPill();
        this.updateSyncUi(this.isKeepSyncing);
        JPanel header =
            UiTheme.pageHeader(
                UiTheme.BRAND_STUDIO_TEXT,
                this.res("ToolFrame.title"),
                this.res("ToolFrame.header.subtitle"),
                this.statusPill);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(header, BorderLayout.CENTER);
        wrap.setBorder(new EmptyBorder(0, 0, 16, 0));
        return wrap;
    }

    private JComponent buildBody() {
        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);

        JPanel left = new JPanel(new GridBagLayout());
        left.setOpaque(false);
        GridBagConstraints lc = new GridBagConstraints();
        lc.gridx = 0;
        lc.weightx = 1.0;
        lc.fill = GridBagConstraints.HORIZONTAL;
        lc.anchor = GridBagConstraints.NORTHWEST;
        lc.gridy = 0;
        lc.insets = new Insets(0, 0, 14, 0);
        left.add(this.buildBoardCard(), lc);
        lc.gridy = 1;
        lc.insets = new Insets(0, 0, 0, 0);
        left.add(this.buildAutoCard(), lc);
        Dimension leftPreferred = left.getPreferredSize();
        left.setPreferredSize(new Dimension(408, leftPreferred.height));
        body.add(left, BorderLayout.WEST);
        body.add(this.buildSyncCard(), BorderLayout.CENTER);
        return body;
    }

    private JComponent buildBoardCard() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;

        this.boardStateLine = new UiTheme.StateLine();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 12, 0);
        content.add(this.boardStateLine, c);

        JPanel selectRow = new JPanel(new GridLayout(1, 2, 10, 0));
        selectRow.setOpaque(false);
        selectRow.add(this.btnSelectBoard);
        selectRow.add(this.btnSelectRow1);
        c.gridy = 1;
        content.add(selectRow, c);

        JPanel sizeRow = new JPanel(new BorderLayout(10, 0));
        sizeRow.setOpaque(false);
        sizeRow.add(
            UiTheme.label(
                this.res("ToolFrame.lblBoard"),
                UiTheme.font(Font.PLAIN, UiTheme.fs(-1f)),
                UiTheme.MUTED),
            BorderLayout.WEST);
        JPanel sizeFields = new JPanel();
        sizeFields.setOpaque(false);
        sizeFields.setLayout(new BoxLayout(sizeFields, BoxLayout.X_AXIS));
        sizeFields.add(this.txtBoardWidth);
        sizeFields.add(Box.createHorizontalStrut(6));
        JLabel times =
            UiTheme.label(
                "\u00d7", UiTheme.font(Font.BOLD, UiTheme.fs(-0.5f)), UiTheme.MUTED);
        times.setAlignmentY(Component.CENTER_ALIGNMENT);
        sizeFields.add(times);
        sizeFields.add(Box.createHorizontalStrut(6));
        sizeFields.add(this.txtBoardHeight);
        sizeRow.add(sizeFields, BorderLayout.EAST);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 0, 0);
        content.add(sizeRow, c);

        JComponent card = UiTheme.card(this.res("ToolFrame.section.board"), content);
        this.refreshBoardState();
        return card;
    }

    private JComponent buildAutoCard() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;

        JPanel toggleRow = new JPanel(new GridLayout(1, 2, 10, 0));
        toggleRow.setOpaque(false);
        toggleRow.add(this.chkBothSync);
        toggleRow.add(this.chkAutoPlay);
        c.gridy = 0;
        c.insets = new Insets(0, 0, 8, 0);
        content.add(toggleRow, c);

        JLabel autoHint = UiTheme.hint(this.res("ToolFrame.hint.autoPlay"));
        c.gridy = 1;
        c.insets = new Insets(0, 0, 12, 0);
        content.add(autoHint, c);

        JPanel playRow = new JPanel(new GridLayout(1, 2, 10, 0));
        playRow.setOpaque(false);
        playRow.add(this.rdoPlayBlack);
        playRow.add(this.rdoPlayWhite);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 12, 0);
        content.add(playRow, c);

        JPanel fields = new JPanel(new GridLayout(1, 3, 10, 0));
        fields.setOpaque(false);
        fields.add(
            UiTheme.fieldGroup(
                this.res("ToolFrame.lblTotalTime"),
                this.txtTotalTime));
        fields.add(
            UiTheme.fieldGroup(
                this.res("ToolFrame.lblTotalVisits"),
                this.txtTotalVisits));
        fields.add(
            UiTheme.fieldGroup(
                this.res("ToolFrame.lblFirstVisits"),
                this.txtFirstVisits));
        c.gridy = 3;
        c.insets = new Insets(0, 0, 0, 0);
        content.add(fields, c);

        return UiTheme.card(this.res("ToolFrame.section.auto"), content);
    }

    private JComponent buildSyncCard() {
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);

        JPanel upper = new JPanel();
        upper.setOpaque(false);
        upper.setLayout(new BoxLayout(upper, BoxLayout.Y_AXIS));

        JLabel syncHint = UiTheme.hint(this.res("ToolFrame.hint.sync"));
        syncHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        upper.add(syncHint);
        upper.add(Box.createVerticalStrut(10));

        this.btnKeepSync.setAlignmentX(Component.LEFT_ALIGNMENT);
        upper.add(this.btnKeepSync);
        upper.add(Box.createVerticalStrut(10));

        this.btnOneTimeSync.setAlignmentX(Component.LEFT_ALIGNMENT);
        upper.add(this.btnOneTimeSync);
        upper.add(Box.createVerticalStrut(18));

        upper.add(UiTheme.hairline());
        upper.add(Box.createVerticalStrut(12));

        JLabel toolsOverline = UiTheme.overline(this.res("ToolFrame.section.tools"));
        toolsOverline.setAlignmentX(Component.LEFT_ALIGNMENT);
        upper.add(toolsOverline);
        upper.add(Box.createVerticalStrut(6));
        JLabel toolsHint = UiTheme.hint(this.res("ToolFrame.hint.tools"));
        toolsHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        upper.add(toolsHint);
        upper.add(Box.createVerticalStrut(10));

        JPanel tools = new JPanel(new GridLayout(1, 3, 8, 0));
        tools.setOpaque(false);
        tools.add(this.btnToggleAnalyze);
        tools.add(this.btnPass);
        tools.add(this.btnClear);
        tools.setAlignmentX(Component.LEFT_ALIGNMENT);
        tools.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        upper.add(tools);

        content.add(upper, BorderLayout.NORTH);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);
        footer.add(
            UiTheme.label(
                UiTheme.TOOL_VERSION_TEXT,
                UiTheme.font(Font.PLAIN, UiTheme.fs(-2f)),
                UiTheme.MUTED_SOFT),
            BorderLayout.WEST);
        JPanel footerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        footerActions.setOpaque(false);
        footerActions.add(this.btnHelp);
        footerActions.add(this.btnSettings);
        footer.add(footerActions, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);

        return UiTheme.card(this.res("ToolFrame.section.sync"), content);
    }

    private void updateSyncUi(final boolean syncing) {
        Runnable update = new Runnable() {
            @Override
            public void run() {
                if (ToolFrame.this.statusPill != null) {
                    ToolFrame.this.statusPill.setState(
                        syncing,
                        ToolFrame.this.res(
                            syncing ? "ToolFrame.status.syncing" : "ToolFrame.status.idle"));
                }
                UiTheme.setButtonKind(
                    ToolFrame.this.btnKeepSync,
                    syncing ? UiTheme.ButtonKind.WARNING : UiTheme.ButtonKind.PRIMARY);
            }
        };
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }

    private void refreshBoardState() {
        final boolean selected = BoardSyncTool.boardPosition != null;
        Runnable update = new Runnable() {
            @Override
            public void run() {
                if (ToolFrame.this.boardStateLine != null) {
                    ToolFrame.this.boardStateLine.setState(
                        selected,
                        ToolFrame.this.res(
                            selected
                                ? "ToolFrame.status.boardSet"
                                : "ToolFrame.status.boardNone"));
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }

    // ======================================================================================
    // Original behaviour (listeners and protocol are unchanged below this line)
    // ======================================================================================

    private void sendAutoPlayInfo() {
        if (this.isKeepSyncing && !this.keepSyncThreadInterrupted && (this.rdoPlayBlack.isSelected() || this.rdoPlayWhite.isSelected())) {
            Utils.send("play>" + (this.rdoPlayBlack.isSelected() ? "black" : "white") + ">" + (this.txtTotalTime.getText().trim().equals("") ? "0" : this.txtTotalTime.getText().trim()) + " " + (this.txtTotalVisits.getText().trim().equals("") ? "0" : this.txtTotalVisits.getText().trim()) + " " + (this.txtFirstVisits.getText().trim().equals("") ? "0" : this.txtFirstVisits.getText().trim()));
        }
    }

    private void setKeepSyncStatus(boolean isSyncing) {
        if (isSyncing) {
            if (BoardSyncTool.config.autoMinimize) {
                this.setExtendedState(1);
            }
            this.btnKeepSync.setText(BoardSyncTool.resourceBundle.getString("ToolFrame.stopSync"));
            this.btnSelectBoard.setEnabled(false);
            this.btnSelectRow1.setEnabled(false);
            Utils.send("sync");
            Utils.send("start " + BoardSyncTool.boardWidth + " " + BoardSyncTool.boardHeight + " ");
            this.sendAutoPlayInfo();
        } else {
            this.btnKeepSync.setText(String.valueOf(BoardSyncTool.resourceBundle.getString("ToolFrame.btnKeepSync")) + "(" + BoardSyncTool.config.keepSyncIntervalMillseconds + "ms)");
            this.btnSelectBoard.setEnabled(true);
            this.btnSelectRow1.setEnabled(true);
            Utils.send("stopsync");
        }
        this.btnKeepSync.setEnabled(true);
        this.btnKeepSync.requestFocus();
        this.updateSyncUi(isSyncing);
    }

    private void stopKeepSync() {
        this.btnKeepSync.setEnabled(false);
        this.keepSyncThreadInterrupted = true;
    }

    private void startKeepSync() {
        if (this.isKeepSyncing) {
            Utils.showMssage(this.thisFrame, BoardSyncTool.resourceBundle.getString("ToolFrame.stopSyncFirst"), BoardSyncTool.resourceBundle.getString("ToolFrame.information"));
            return;
        }
        if (BoardSyncTool.boardPosition == null) {
            Utils.showMssage(BoardSyncTool.toolFrame, BoardSyncTool.resourceBundle.getString("ToolFrame.noBoard"), BoardSyncTool.resourceBundle.getString("ToolFrame.information"));
            return;
        }
        this.isKeepSyncing = true;
        this.setKeepSyncStatus(true);
        new Thread(){

            @Override
            public void run() {
                BoardOCR boardOCR = new BoardOCR();
                while (!ToolFrame.this.keepSyncThreadInterrupted) {
                    try {
                        boardOCR.oneTimeSync();
                    }
                    catch (AWTException e) {
                        e.printStackTrace();
                    }
                    try {
                        Thread.sleep(BoardSyncTool.config.keepSyncIntervalMillseconds);
                    }
                    catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
                ToolFrame.this.isKeepSyncing = false;
                ToolFrame.this.keepSyncThreadInterrupted = false;
                ToolFrame.this.setKeepSyncStatus(false);
            }
        }.start();
    }

    private void selectBoard(final boolean selectRow1) {
        BoardSyncTool.isGettingScreen = true;
        this.setExtendedState(1);
        SwingUtilities.invokeLater(new Runnable(){

            @Override
            public void run() {
                ScreenShotDialog screenShotDialog = new ScreenShotDialog();
                screenShotDialog.start();
            }
        });
        new Thread(){

            @Override
            public void run() {
                while (BoardSyncTool.isGettingScreen) {
                    try {
                        Thread.sleep(20L);
                    }
                    catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
                ToolFrame.this.setExtendedState(0);
                if (BoardSyncTool.screenImage != null) {
                    if (selectRow1) {
                        int vGap = Math.round((float)BoardSyncTool.screenImage.getWidth() / (float)BoardSyncTool.boardWidth);
                        int hGap = Math.round((float)BoardSyncTool.screenImage.getHeight() / (float)BoardSyncTool.boardHeight);
                        BoardPosition position = new BoardPosition();
                        position.x = BoardSyncTool.screenImageStartX - (vGap + 1) / 2;
                        position.y = BoardSyncTool.screenImageStartY - (hGap + 1) / 2;
                        position.width = BoardSyncTool.screenImage.getWidth() + (vGap + 1) / 2 * 2;
                        position.height = BoardSyncTool.screenImage.getHeight() + (hGap + 1) / 2 * 2;
                        BoardSyncTool.boardPosition = position;
                    } else {
                        LineDetection lineDetection = new LineDetection();
                        BoardSyncTool.boardPosition = lineDetection.getBoardPosition(BoardSyncTool.screenImage);
                    }
                }
                ToolFrame.this.refreshBoardState();
            }
        }.start();
    }

    public void sendPlayPonder() {
        if (BoardSyncTool.config.playPonder) {
            Utils.send("playponder on");
        } else {
            Utils.send("playponder off");
        }
    }
}
