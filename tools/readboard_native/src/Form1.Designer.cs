// Jade / Studio layout for the native readboard main window.
//
// The control field names and event-handler wiring are deliberately identical
// to the upstream designer file (Form1.Designer.cs), so none of the OCR,
// sync, TCP, config or language code in Form1.cs needs to change its logic.
// Only the visual tree, geometry, fonts and colours were redesigned.
using System.Drawing;
using System.Windows.Forms;

namespace readboard
{
    partial class MainForm
    {
        private System.ComponentModel.IContainer components = null;

        protected override void Dispose(bool disposing)
        {
            if (disposing && (components != null))
            {
                components.Dispose();
            }
            base.Dispose(disposing);
        }

        #region Windows Form Designer generated code

        private void InitializeComponent()
        {
            this.header = new JadeHeader();
            this.sourceCard = new JadeCard();
            this.boardCard = new JadeCard();
            this.actionsCard = new JadeCard();
            this.autoCard = new JadeCard();
            this.flowSource = new System.Windows.Forms.FlowLayoutPanel();
            this.flowBoard = new System.Windows.Forms.FlowLayoutPanel();
            this.flowAuto = new System.Windows.Forms.FlowLayoutPanel();

            this.rdoFox = new JadeChipRadio();
            this.rdoTygem = new JadeChipRadio();
            this.rdoSina = new JadeChipRadio();
            this.rdoBack = new JadeChipRadio();
            this.rdoFore = new JadeChipRadio();
            this.rdo19x19 = new JadeChipRadio();
            this.rdo13x13 = new JadeChipRadio();
            this.rdo9x9 = new JadeChipRadio();
            this.rdoOtherBoard = new JadeChipRadio();
            this.radioBlack = new JadeChipRadio();
            this.radioWhite = new JadeChipRadio();

            this.chkBothSync = new JadeCheckBox();
            this.chkAutoPlay = new JadeCheckBox();
            this.chkShowInBoard = new JadeCheckBox();

            this.textBox1 = new System.Windows.Forms.TextBox();
            this.textBox2 = new System.Windows.Forms.TextBox();
            this.textBox3 = new System.Windows.Forms.TextBox();
            this.txtBoardWidth = new System.Windows.Forms.TextBox();
            this.txtBoardHeight = new System.Windows.Forms.TextBox();

            this.fieldTime = new readboard.JadeField(this.textBox1);
            this.fieldTotal = new readboard.JadeField(this.textBox2);
            this.fieldBest = new readboard.JadeField(this.textBox3);
            this.fieldBoardWidth = new readboard.JadeField(this.txtBoardWidth);
            this.fieldBoardHeight = new readboard.JadeField(this.txtBoardHeight);

            this.btnCircleBoard = new JadeButton();
            this.btnClickBoard = new JadeButton();
            this.btnOneTimeSync = new JadeButton();
            this.btnKeepSync = new JadeButton();
            this.btnClearBoard = new JadeButton();
            this.btnTogglePonder = new JadeButton();
            this.btnHelp = new JadeButton();
            this.btnSettings = new JadeButton();
            this.btnExchange = new JadeButton();
            this.btnFastSync = new JadeButton();
            this.btnKomi65 = new JadeButton();
            this.btnCircleRow1 = new JadeButton();

            this.lblBoardSize = new System.Windows.Forms.Label();
            this.lblPlayCondition = new System.Windows.Forms.Label();
            this.lblTime = new System.Windows.Forms.Label();
            this.lblTotalVisits = new System.Windows.Forms.Label();
            this.lblBestMoveVisits = new System.Windows.Forms.Label();
            this.label6 = new System.Windows.Forms.Label();
            this.lblVersion = new System.Windows.Forms.Label();

            this.header.SuspendLayout();
            this.sourceCard.SuspendLayout();
            this.boardCard.SuspendLayout();
            this.actionsCard.SuspendLayout();
            this.autoCard.SuspendLayout();
            this.flowSource.SuspendLayout();
            this.flowBoard.SuspendLayout();
            this.flowAuto.SuspendLayout();
            this.SuspendLayout();

            this.Font = JadeFonts.Get(9f);
            this.ForeColor = JadePalette.Ink;
            this.BackColor = JadePalette.Bg;
            this.AutoScaleDimensions = new System.Drawing.SizeF(7F, 17F);
            this.AutoScaleMode = System.Windows.Forms.AutoScaleMode.Font;
            this.ClientSize = new System.Drawing.Size(760, 612);
            this.Name = "MainForm";
            this.Text = "棋盘同步工具";
            this.StartPosition = System.Windows.Forms.FormStartPosition.Manual;
            this.FormBorderStyle = System.Windows.Forms.FormBorderStyle.FixedSingle;
            this.MaximizeBox = false;
            this.MinimizeBox = true;
            this.ShowIcon = true;
            this.TopMost = true;
            this.DoubleBuffered = true;

            // -----------------------------------------------------------------
            // Header (brand + window title, localised title is bound to form.Text)
            // -----------------------------------------------------------------
            this.header.Name = "header";
            this.header.Location = new System.Drawing.Point(0, 0);
            this.header.Size = new System.Drawing.Size(760, 80);
            this.header.TabIndex = 0;
            this.header.BindToForm(this);

            this.btnSettings.Name = "btnSettings";
            this.btnSettings.Text = "参数设置";
            this.btnSettings.Style = JadeButtonStyle.HeaderGhost;
            this.btnSettings.Glyph = JadeGlyph.Gear;
            this.btnSettings.Location = new System.Drawing.Point(552, 24);
            this.btnSettings.Size = new System.Drawing.Size(100, 32);
            this.btnSettings.TabIndex = 0;
            this.btnSettings.Click += new System.EventHandler(this.btnSettings_Click);

            this.btnHelp.Name = "btnHelp";
            this.btnHelp.Text = "帮助";
            this.btnHelp.Style = JadeButtonStyle.HeaderGhost;
            this.btnHelp.Glyph = JadeGlyph.Question;
            this.btnHelp.Location = new System.Drawing.Point(660, 24);
            this.btnHelp.Size = new System.Drawing.Size(78, 32);
            this.btnHelp.TabIndex = 1;
            this.btnHelp.Click += new System.EventHandler(this.button1_Click);

            this.header.Controls.Add(this.btnSettings);
            this.header.Controls.Add(this.btnHelp);

            // -----------------------------------------------------------------
            // 1. Sync source
            // -----------------------------------------------------------------
            this.sourceCard.Name = "sourceCard";
            this.sourceCard.Location = new System.Drawing.Point(22, 92);
            this.sourceCard.Size = new System.Drawing.Size(716, 88);
            this.sourceCard.Title = "同步来源";
            this.sourceCard.TabIndex = 1;

            this.flowSource.Name = "flowSource";
            this.flowSource.Location = new System.Drawing.Point(14, 42);
            this.flowSource.Size = new System.Drawing.Size(688, 36);
            this.flowSource.BackColor = JadePalette.Card;
            this.flowSource.FlowDirection = System.Windows.Forms.FlowDirection.LeftToRight;
            this.flowSource.WrapContents = false;
            this.flowSource.AutoScroll = false;
            this.flowSource.Padding = new System.Windows.Forms.Padding(0);
            this.flowSource.Margin = new System.Windows.Forms.Padding(0);
            this.flowSource.TabStop = false;

            this.rdoFox.Name = "rdoFox";
            this.rdoFox.Text = "野狐";
            this.rdoFox.ChipHeight = 34;
            this.rdoFox.Margin = new System.Windows.Forms.Padding(0, 0, 8, 0);
            this.rdoFox.TabIndex = 0;
            this.rdoFox.CheckedChanged += new System.EventHandler(this.radioButton1_CheckedChanged);

            this.rdoTygem.Name = "rdoTygem";
            this.rdoTygem.Text = "弈城";
            this.rdoTygem.ChipHeight = 34;
            this.rdoTygem.Margin = new System.Windows.Forms.Padding(0, 0, 8, 0);
            this.rdoTygem.TabIndex = 1;
            this.rdoTygem.CheckedChanged += new System.EventHandler(this.radioButton2_CheckedChanged);

            this.rdoSina.Name = "rdoSina";
            this.rdoSina.Text = "新浪";
            this.rdoSina.ChipHeight = 34;
            this.rdoSina.Margin = new System.Windows.Forms.Padding(0, 0, 8, 0);
            this.rdoSina.TabIndex = 2;
            this.rdoSina.CheckedChanged += new System.EventHandler(this.radioButton4_CheckedChanged);

            this.rdoBack.Name = "rdoBack";
            this.rdoBack.Text = "其他(后台)";
            this.rdoBack.ChipHeight = 34;
            this.rdoBack.Margin = new System.Windows.Forms.Padding(0, 0, 8, 0);
            this.rdoBack.TabIndex = 3;
            this.rdoBack.CheckedChanged += new System.EventHandler(this.radioButton3_CheckedChanged);

            this.rdoFore.Name = "rdoFore";
            this.rdoFore.Text = "其他(前台)";
            this.rdoFore.ChipHeight = 34;
            this.rdoFore.Margin = new System.Windows.Forms.Padding(0, 0, 8, 0);
            this.rdoFore.TabIndex = 4;
            this.rdoFore.CheckedChanged += new System.EventHandler(this.rdoqiantai_CheckedChanged);

            this.flowSource.Controls.Add(this.rdoFox);
            this.flowSource.Controls.Add(this.rdoTygem);
            this.flowSource.Controls.Add(this.rdoSina);
            this.flowSource.Controls.Add(this.rdoBack);
            this.flowSource.Controls.Add(this.rdoFore);
            this.sourceCard.Controls.Add(this.flowSource);

            // -----------------------------------------------------------------
            // 2. Board size
            // -----------------------------------------------------------------
            this.boardCard.Name = "boardCard";
            this.boardCard.Location = new System.Drawing.Point(22, 190);
            this.boardCard.Size = new System.Drawing.Size(716, 82);
            this.boardCard.Title = "棋盘规格";
            this.boardCard.TabIndex = 2;

            this.lblBoardSize.Name = "lblBoardSize";
            this.lblBoardSize.Text = "棋盘:";
            this.lblBoardSize.AutoSize = false;
            this.lblBoardSize.Location = new System.Drawing.Point(16, 44);
            this.lblBoardSize.Size = new System.Drawing.Size(70, 34);
            this.lblBoardSize.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblBoardSize.Font = JadeFonts.Get(9f);
            this.lblBoardSize.ForeColor = JadePalette.InkDim;
            this.lblBoardSize.BackColor = JadePalette.Card;

            this.flowBoard.Name = "flowBoard";
            this.flowBoard.Location = new System.Drawing.Point(88, 42);
            this.flowBoard.Size = new System.Drawing.Size(612, 36);
            this.flowBoard.BackColor = JadePalette.Card;
            this.flowBoard.FlowDirection = System.Windows.Forms.FlowDirection.LeftToRight;
            this.flowBoard.WrapContents = false;
            this.flowBoard.AutoScroll = false;
            this.flowBoard.Padding = new System.Windows.Forms.Padding(0);
            this.flowBoard.Margin = new System.Windows.Forms.Padding(0);
            this.flowBoard.TabStop = false;

            this.rdo19x19.Name = "rdo19x19";
            this.rdo19x19.Text = "19×19";
            this.rdo19x19.ChipHeight = 34;
            this.rdo19x19.Margin = new System.Windows.Forms.Padding(0, 0, 6, 0);
            this.rdo19x19.TabIndex = 5;
            this.rdo19x19.CheckedChanged += new System.EventHandler(this.radioButton5_CheckedChanged);

            this.rdo13x13.Name = "rdo13x13";
            this.rdo13x13.Text = "13×13";
            this.rdo13x13.ChipHeight = 34;
            this.rdo13x13.Margin = new System.Windows.Forms.Padding(0, 0, 6, 0);
            this.rdo13x13.TabIndex = 6;
            this.rdo13x13.CheckedChanged += new System.EventHandler(this.radioButton6_CheckedChanged);

            this.rdo9x9.Name = "rdo9x9";
            this.rdo9x9.Text = "9×9";
            this.rdo9x9.ChipHeight = 34;
            this.rdo9x9.Margin = new System.Windows.Forms.Padding(0, 0, 6, 0);
            this.rdo9x9.TabIndex = 7;
            this.rdo9x9.CheckedChanged += new System.EventHandler(this.radioButton7_CheckedChanged);

            this.rdoOtherBoard.Name = "rdoOtherBoard";
            this.rdoOtherBoard.Text = "自定义";
            this.rdoOtherBoard.ChipHeight = 34;
            this.rdoOtherBoard.Margin = new System.Windows.Forms.Padding(0, 0, 5, 0);
            this.rdoOtherBoard.TabIndex = 8;
            this.rdoOtherBoard.CheckedChanged += new System.EventHandler(this.radioButton8_CheckedChanged);

            this.txtBoardWidth.Name = "txtBoardWidth";
            this.txtBoardWidth.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtBoardWidth.TabIndex = 0;
            this.txtBoardWidth.KeyPress += new System.Windows.Forms.KeyPressEventHandler(this.tb_KeyPressWidth);
            this.txtBoardWidth.Leave += new System.EventHandler(this.parseWidth);

            this.fieldBoardWidth.Name = "fieldBoardWidth";
            this.fieldBoardWidth.Size = new System.Drawing.Size(48, 34);
            this.fieldBoardWidth.Margin = new System.Windows.Forms.Padding(0, 0, 4, 0);
            this.fieldBoardWidth.TabIndex = 9;

            this.label6.Name = "label6";
            this.label6.Text = "×";
            this.label6.AutoSize = false;
            this.label6.Size = new System.Drawing.Size(14, 34);
            this.label6.TextAlign = System.Drawing.ContentAlignment.MiddleCenter;
            this.label6.Font = JadeFonts.Get(9f);
            this.label6.ForeColor = JadePalette.Muted;
            this.label6.BackColor = JadePalette.Card;
            this.label6.Margin = new System.Windows.Forms.Padding(0, 0, 2, 0);

            this.txtBoardHeight.Name = "txtBoardHeight";
            this.txtBoardHeight.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtBoardHeight.TabIndex = 0;
            this.txtBoardHeight.KeyPress += new System.Windows.Forms.KeyPressEventHandler(this.tb_KeyPressHeight);
            this.txtBoardHeight.Leave += new System.EventHandler(this.parseHeight);

            this.fieldBoardHeight.Name = "fieldBoardHeight";
            this.fieldBoardHeight.Size = new System.Drawing.Size(48, 34);
            this.fieldBoardHeight.Margin = new System.Windows.Forms.Padding(0);
            this.fieldBoardHeight.TabIndex = 10;

            this.flowBoard.Controls.Add(this.rdo19x19);
            this.flowBoard.Controls.Add(this.rdo13x13);
            this.flowBoard.Controls.Add(this.rdo9x9);
            this.flowBoard.Controls.Add(this.rdoOtherBoard);
            this.flowBoard.Controls.Add(this.fieldBoardWidth);
            this.flowBoard.Controls.Add(this.label6);
            this.flowBoard.Controls.Add(this.fieldBoardHeight);
            this.boardCard.Controls.Add(this.lblBoardSize);
            this.boardCard.Controls.Add(this.flowBoard);

            // -----------------------------------------------------------------
            // 3. Sync actions
            // -----------------------------------------------------------------
            this.actionsCard.Name = "actionsCard";
            this.actionsCard.Location = new System.Drawing.Point(22, 282);
            this.actionsCard.Size = new System.Drawing.Size(716, 142);
            this.actionsCard.Title = "同步操作";
            this.actionsCard.TabIndex = 3;

            this.btnFastSync.Name = "btnFastSync";
            this.btnFastSync.Text = "一键同步";
            this.btnFastSync.Style = JadeButtonStyle.Primary;
            this.btnFastSync.Glyph = JadeGlyph.Play;
            this.btnFastSync.Font = JadeFonts.Get(9.5f, FontStyle.Bold);
            this.btnFastSync.Location = new System.Drawing.Point(16, 44);
            this.btnFastSync.Size = new System.Drawing.Size(154, 42);
            this.btnFastSync.TabIndex = 0;
            this.btnFastSync.Click += new System.EventHandler(this.button10_Click);

            this.btnKeepSync.Name = "btnKeepSync";
            this.btnKeepSync.Text = "持续同步(200ms)";
            this.btnKeepSync.Style = JadeButtonStyle.Secondary;
            this.btnKeepSync.Glyph = JadeGlyph.Repeat;
            this.btnKeepSync.Location = new System.Drawing.Point(180, 44);
            this.btnKeepSync.Size = new System.Drawing.Size(196, 42);
            this.btnKeepSync.TabIndex = 1;
            this.btnKeepSync.Click += new System.EventHandler(this.button5_Click);

            this.btnOneTimeSync.Name = "btnOneTimeSync";
            this.btnOneTimeSync.Text = "单次同步";
            this.btnOneTimeSync.Style = JadeButtonStyle.Secondary;
            this.btnOneTimeSync.Glyph = JadeGlyph.Step;
            this.btnOneTimeSync.Location = new System.Drawing.Point(386, 44);
            this.btnOneTimeSync.Size = new System.Drawing.Size(130, 42);
            this.btnOneTimeSync.TabIndex = 2;
            this.btnOneTimeSync.Click += new System.EventHandler(this.button4_Click);

            this.btnTogglePonder.Name = "btnTogglePonder";
            this.btnTogglePonder.Text = "分析/停止";
            this.btnTogglePonder.Style = JadeButtonStyle.Secondary;
            this.btnTogglePonder.Glyph = JadeGlyph.None;
            this.btnTogglePonder.Location = new System.Drawing.Point(526, 44);
            this.btnTogglePonder.Size = new System.Drawing.Size(130, 42);
            this.btnTogglePonder.TabIndex = 3;
            this.btnTogglePonder.Click += new System.EventHandler(this.button7_Click_1);

            this.btnClickBoard.Name = "btnClickBoard";
            this.btnClickBoard.Text = "选择棋盘(点击棋盘内部)";
            this.btnClickBoard.Style = JadeButtonStyle.Secondary;
            this.btnClickBoard.Font = JadeFonts.Get(8.5f);
            this.btnClickBoard.Location = new System.Drawing.Point(16, 94);
            this.btnClickBoard.Size = new System.Drawing.Size(218, 34);
            this.btnClickBoard.TabIndex = 4;
            this.btnClickBoard.Click += new System.EventHandler(this.button3_Click);

            this.btnCircleBoard.Name = "btnCircleBoard";
            this.btnCircleBoard.Text = "框选棋盘";
            this.btnCircleBoard.Style = JadeButtonStyle.Secondary;
            this.btnCircleBoard.Font = JadeFonts.Get(8.5f);
            this.btnCircleBoard.Location = new System.Drawing.Point(238, 94);
            this.btnCircleBoard.Size = new System.Drawing.Size(130, 34);
            this.btnCircleBoard.TabIndex = 5;
            this.btnCircleBoard.Click += new System.EventHandler(this.Button2_Click);

            this.btnCircleRow1.Name = "btnCircleRow1";
            this.btnCircleRow1.Text = "框选1路线";
            this.btnCircleRow1.Style = JadeButtonStyle.Secondary;
            this.btnCircleRow1.Font = JadeFonts.Get(8.5f);
            this.btnCircleRow1.Location = new System.Drawing.Point(372, 94);
            this.btnCircleRow1.Size = new System.Drawing.Size(112, 34);
            this.btnCircleRow1.TabIndex = 6;
            this.btnCircleRow1.Click += new System.EventHandler(this.button11_Click);

            this.btnExchange.Name = "btnExchange";
            this.btnExchange.Text = "交换顺序";
            this.btnExchange.Style = JadeButtonStyle.Secondary;
            this.btnExchange.Font = JadeFonts.Get(8.5f);
            this.btnExchange.Location = new System.Drawing.Point(496, 94);
            this.btnExchange.Size = new System.Drawing.Size(104, 34);
            this.btnExchange.TabIndex = 7;
            this.btnExchange.Click += new System.EventHandler(this.button8_Click);

            this.btnClearBoard.Name = "btnClearBoard";
            this.btnClearBoard.Text = "清空棋盘";
            this.btnClearBoard.Style = JadeButtonStyle.Secondary;
            this.btnClearBoard.Font = JadeFonts.Get(8.5f);
            this.btnClearBoard.Location = new System.Drawing.Point(604, 94);
            this.btnClearBoard.Size = new System.Drawing.Size(96, 34);
            this.btnClearBoard.TabIndex = 8;
            this.btnClearBoard.Click += new System.EventHandler(this.button6_Click);

            this.actionsCard.Controls.Add(this.btnFastSync);
            this.actionsCard.Controls.Add(this.btnKeepSync);
            this.actionsCard.Controls.Add(this.btnOneTimeSync);
            this.actionsCard.Controls.Add(this.btnTogglePonder);
            this.actionsCard.Controls.Add(this.btnClickBoard);
            this.actionsCard.Controls.Add(this.btnCircleBoard);
            this.actionsCard.Controls.Add(this.btnCircleRow1);
            this.actionsCard.Controls.Add(this.btnExchange);
            this.actionsCard.Controls.Add(this.btnClearBoard);

            // -----------------------------------------------------------------
            // 4. Auto play + engine conditions
            // -----------------------------------------------------------------
            this.autoCard.Name = "autoCard";
            this.autoCard.Location = new System.Drawing.Point(22, 434);
            this.autoCard.Size = new System.Drawing.Size(716, 132);
            this.autoCard.Title = "自动落子";
            this.autoCard.TabIndex = 4;

            this.lblPlayCondition.Name = "lblPlayCondition";
            this.lblPlayCondition.Text = "引擎自动落子条件:";
            this.lblPlayCondition.AutoSize = false;
            this.lblPlayCondition.Location = new System.Drawing.Point(380, 14);
            this.lblPlayCondition.Size = new System.Drawing.Size(310, 22);
            this.lblPlayCondition.TextAlign = System.Drawing.ContentAlignment.MiddleRight;
            this.lblPlayCondition.Font = JadeFonts.Get(8.5f);
            this.lblPlayCondition.ForeColor = JadePalette.Muted;
            this.lblPlayCondition.BackColor = JadePalette.Card;

            this.flowAuto.Name = "flowAuto";
            this.flowAuto.Location = new System.Drawing.Point(14, 46);
            this.flowAuto.Size = new System.Drawing.Size(486, 36);
            this.flowAuto.BackColor = JadePalette.Card;
            this.flowAuto.FlowDirection = System.Windows.Forms.FlowDirection.LeftToRight;
            this.flowAuto.WrapContents = false;
            this.flowAuto.AutoScroll = false;
            this.flowAuto.Padding = new System.Windows.Forms.Padding(0);
            this.flowAuto.Margin = new System.Windows.Forms.Padding(0);
            this.flowAuto.TabStop = false;

            this.chkBothSync.Name = "chkBothSync";
            this.chkBothSync.Text = "双向同步";
            this.chkBothSync.Size = new System.Drawing.Size(118, 28);
            this.chkBothSync.Margin = new System.Windows.Forms.Padding(0, 2, 10, 0);
            this.chkBothSync.TabIndex = 0;
            this.chkBothSync.CheckedChanged += new System.EventHandler(this.checkBox1_CheckedChanged_1);

            this.chkAutoPlay.Name = "chkAutoPlay";
            this.chkAutoPlay.Text = "自动落子";
            this.chkAutoPlay.Size = new System.Drawing.Size(108, 28);
            this.chkAutoPlay.Margin = new System.Windows.Forms.Padding(0, 2, 10, 0);
            this.chkAutoPlay.TabIndex = 1;
            this.chkAutoPlay.CheckedChanged += new System.EventHandler(this.chkAutoPlay_CheckedChanged);

            this.radioBlack.Name = "radioBlack";
            this.radioBlack.Text = "执黑";
            this.radioBlack.ChipHeight = 30;
            this.radioBlack.HorizontalPad = 11;
            this.radioBlack.Margin = new System.Windows.Forms.Padding(0, 0, 6, 0);
            this.radioBlack.TabIndex = 2;
            this.radioBlack.CheckedChanged += new System.EventHandler(this.radioBlack_CheckedChanged);

            this.radioWhite.Name = "radioWhite";
            this.radioWhite.Text = "执白";
            this.radioWhite.ChipHeight = 30;
            this.radioWhite.HorizontalPad = 11;
            this.radioWhite.Margin = new System.Windows.Forms.Padding(0, 0, 6, 0);
            this.radioWhite.TabIndex = 3;
            this.radioWhite.CheckedChanged += new System.EventHandler(this.radioWhite_CheckedChanged);

            this.flowAuto.Controls.Add(this.chkBothSync);
            this.flowAuto.Controls.Add(this.chkAutoPlay);
            this.flowAuto.Controls.Add(this.radioBlack);
            this.flowAuto.Controls.Add(this.radioWhite);

            this.chkShowInBoard.Name = "chkShowInBoard";
            this.chkShowInBoard.Text = "原棋盘上显示选点";
            this.chkShowInBoard.Location = new System.Drawing.Point(520, 48);
            this.chkShowInBoard.Size = new System.Drawing.Size(172, 28);
            this.chkShowInBoard.TabIndex = 4;
            this.chkShowInBoard.CheckedChanged += new System.EventHandler(this.chkShowInBoard_CheckedChanged);

            this.lblTime.Name = "lblTime";
            this.lblTime.Text = "每手用时";
            this.lblTime.AutoSize = false;
            this.lblTime.Location = new System.Drawing.Point(18, 94);
            this.lblTime.Size = new System.Drawing.Size(100, 22);
            this.lblTime.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblTime.Font = JadeFonts.Get(9f);
            this.lblTime.ForeColor = JadePalette.InkDim;
            this.lblTime.BackColor = JadePalette.Card;

            this.textBox1.Name = "textBox1";
            this.textBox1.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.textBox1.TabIndex = 0;
            this.textBox1.TextChanged += new System.EventHandler(this.textbox1_TextChanged);

            this.fieldTime.Name = "fieldTime";
            this.fieldTime.Location = new System.Drawing.Point(120, 88);
            this.fieldTime.Size = new System.Drawing.Size(70, 34);
            this.fieldTime.TabIndex = 5;

            this.lblTotalVisits.Name = "lblTotalVisits";
            this.lblTotalVisits.Text = "最大计算量(选填)";
            this.lblTotalVisits.AutoSize = false;
            this.lblTotalVisits.Location = new System.Drawing.Point(212, 94);
            this.lblTotalVisits.Size = new System.Drawing.Size(132, 22);
            this.lblTotalVisits.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblTotalVisits.Font = JadeFonts.Get(9f);
            this.lblTotalVisits.ForeColor = JadePalette.InkDim;
            this.lblTotalVisits.BackColor = JadePalette.Card;

            this.textBox2.Name = "textBox2";
            this.textBox2.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.textBox2.TabIndex = 0;
            this.textBox2.TextChanged += new System.EventHandler(this.textBox2_TextChanged);

            this.fieldTotal.Name = "fieldTotal";
            this.fieldTotal.Location = new System.Drawing.Point(350, 88);
            this.fieldTotal.Size = new System.Drawing.Size(90, 34);
            this.fieldTotal.TabIndex = 6;

            this.lblBestMoveVisits.Name = "lblBestMoveVisits";
            this.lblBestMoveVisits.Text = "首选计算量(选填)";
            this.lblBestMoveVisits.AutoSize = false;
            this.lblBestMoveVisits.Location = new System.Drawing.Point(462, 94);
            this.lblBestMoveVisits.Size = new System.Drawing.Size(132, 22);
            this.lblBestMoveVisits.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblBestMoveVisits.Font = JadeFonts.Get(9f);
            this.lblBestMoveVisits.ForeColor = JadePalette.InkDim;
            this.lblBestMoveVisits.BackColor = JadePalette.Card;

            this.textBox3.Name = "textBox3";
            this.textBox3.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.textBox3.TabIndex = 0;
            this.textBox3.TextChanged += new System.EventHandler(this.textBox3_TextChanged);

            this.fieldBest.Name = "fieldBest";
            this.fieldBest.Location = new System.Drawing.Point(600, 88);
            this.fieldBest.Size = new System.Drawing.Size(90, 34);
            this.fieldBest.TabIndex = 7;

            this.autoCard.Controls.Add(this.lblPlayCondition);
            this.autoCard.Controls.Add(this.flowAuto);
            this.autoCard.Controls.Add(this.chkShowInBoard);
            this.autoCard.Controls.Add(this.lblTime);
            this.autoCard.Controls.Add(this.fieldTime);
            this.autoCard.Controls.Add(this.lblTotalVisits);
            this.autoCard.Controls.Add(this.fieldTotal);
            this.autoCard.Controls.Add(this.lblBestMoveVisits);
            this.autoCard.Controls.Add(this.fieldBest);

            // -----------------------------------------------------------------
            // Footer: komi rule help link + version label
            // -----------------------------------------------------------------
            this.btnKomi65.Name = "btnKomi65";
            this.btnKomi65.Text = "6.5目规则设置方法";
            this.btnKomi65.Style = JadeButtonStyle.Ghost;
            this.btnKomi65.Glyph = JadeGlyph.Info;
            this.btnKomi65.Font = JadeFonts.Get(8.5f);
            this.btnKomi65.Location = new System.Drawing.Point(22, 570);
            this.btnKomi65.Size = new System.Drawing.Size(176, 28);
            this.btnKomi65.TabIndex = 5;
            this.btnKomi65.Click += new System.EventHandler(this.button9_Click);

            this.lblVersion.Name = "lblVersion";
            this.lblVersion.Text = "READBOARD  ·  v" + Program.version;
            this.lblVersion.AutoSize = false;
            this.lblVersion.Location = new System.Drawing.Point(470, 573);
            this.lblVersion.Size = new System.Drawing.Size(268, 22);
            this.lblVersion.TextAlign = System.Drawing.ContentAlignment.MiddleRight;
            this.lblVersion.Font = JadeFonts.Get(8.2f);
            this.lblVersion.ForeColor = JadePalette.MutedDim;
            this.lblVersion.BackColor = JadePalette.Bg;

            // -----------------------------------------------------------------
            // Form
            // -----------------------------------------------------------------
            this.Controls.Add(this.header);
            this.Controls.Add(this.sourceCard);
            this.Controls.Add(this.boardCard);
            this.Controls.Add(this.actionsCard);
            this.Controls.Add(this.autoCard);
            this.Controls.Add(this.btnKomi65);
            this.Controls.Add(this.lblVersion);

            this.FormClosing += new System.Windows.Forms.FormClosingEventHandler(this.form_closing);
            this.Load += new System.EventHandler(this.Form1_Load);

            this.header.ResumeLayout(false);
            this.sourceCard.ResumeLayout(false);
            this.boardCard.ResumeLayout(false);
            this.actionsCard.ResumeLayout(false);
            this.autoCard.ResumeLayout(false);
            this.flowSource.ResumeLayout(false);
            this.flowBoard.ResumeLayout(false);
            this.flowAuto.ResumeLayout(false);
            this.ResumeLayout(false);
            this.PerformLayout();
            this.flowSource.PerformLayout();
            this.flowBoard.PerformLayout();
            this.flowAuto.PerformLayout();

            JadeTheme.PrepareForm(this);
            this.InitJadeRuntime();
        }

        #endregion

        private JadeHeader header;
        private JadeCard sourceCard;
        private JadeCard boardCard;
        private JadeCard actionsCard;
        private JadeCard autoCard;
        private System.Windows.Forms.FlowLayoutPanel flowSource;
        private System.Windows.Forms.FlowLayoutPanel flowBoard;
        private System.Windows.Forms.FlowLayoutPanel flowAuto;

        private JadeButton btnCircleBoard;
        private JadeButton btnClickBoard;
        private JadeButton btnOneTimeSync;
        private JadeButton btnKeepSync;
        private JadeButton btnClearBoard;
        private JadeButton btnTogglePonder;
        private JadeButton btnHelp;
        private JadeButton btnSettings;
        private JadeButton btnExchange;
        private JadeButton btnFastSync;
        private JadeButton btnKomi65;
        private JadeButton btnCircleRow1;

        private JadeChipRadio rdoFox;
        private JadeChipRadio rdoTygem;
        private JadeChipRadio rdoSina;
        private JadeChipRadio rdoBack;
        private JadeChipRadio rdoFore;
        private JadeChipRadio rdo19x19;
        private JadeChipRadio rdo13x13;
        private JadeChipRadio rdo9x9;
        private JadeChipRadio rdoOtherBoard;
        private JadeChipRadio radioBlack;
        private JadeChipRadio radioWhite;

        private JadeCheckBox chkBothSync;
        private JadeCheckBox chkAutoPlay;
        private JadeCheckBox chkShowInBoard;

        private System.Windows.Forms.TextBox textBox1;
        private System.Windows.Forms.TextBox textBox2;
        private System.Windows.Forms.TextBox textBox3;
        private System.Windows.Forms.TextBox txtBoardWidth;
        private System.Windows.Forms.TextBox txtBoardHeight;

        private JadeField fieldTime;
        private JadeField fieldTotal;
        private JadeField fieldBest;
        private JadeField fieldBoardWidth;
        private JadeField fieldBoardHeight;

        private System.Windows.Forms.Label lblBoardSize;
        private System.Windows.Forms.Label lblPlayCondition;
        private System.Windows.Forms.Label lblTime;
        private System.Windows.Forms.Label lblTotalVisits;
        private System.Windows.Forms.Label lblBestMoveVisits;
        private System.Windows.Forms.Label label6;
        private System.Windows.Forms.Label lblVersion;
    }
}
