// Jade / Studio layout for the settings dialog (SettingsForm / Form4.cs).
// All original control field names and handlers are preserved.
using System.Drawing;
using System.Windows.Forms;

namespace readboard
{
    partial class SettingsForm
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
            this.cardGeneral = new JadeCard();
            this.cardRecognize = new JadeCard();
            this.noteInset = new JadeInset();
            this.flowGeneral = new System.Windows.Forms.FlowLayoutPanel();

            this.chkPonder = new JadeCheckBox();
            this.chkMag = new JadeCheckBox();
            this.chkVerifyMove = new JadeCheckBox();
            this.chkAutoMin = new JadeCheckBox();
            this.chkEnhanceScreen = new JadeCheckBox();

            this.lblSyncInterval = new System.Windows.Forms.Label();
            this.txtSyncInterval = new System.Windows.Forms.TextBox();
            this.fieldSyncInterval = new readboard.JadeField(this.txtSyncInterval);

            this.lblBackForeOnly = new System.Windows.Forms.Label();
            this.lblBlackOffsets = new System.Windows.Forms.Label();
            this.lblWhiteOffsets = new System.Windows.Forms.Label();
            this.lblBlackPercents = new System.Windows.Forms.Label();
            this.lblWhitePercents = new System.Windows.Forms.Label();
            this.lblGrayOffsets = new System.Windows.Forms.Label();

            this.txtBlackOffsets = new System.Windows.Forms.TextBox();
            this.txtWhiteOffsets = new System.Windows.Forms.TextBox();
            this.txtBlackPercents = new System.Windows.Forms.TextBox();
            this.txtWhitePercents = new System.Windows.Forms.TextBox();
            this.txtGrayOffsets = new System.Windows.Forms.TextBox();

            this.fieldBlackOffsets = new readboard.JadeField(this.txtBlackOffsets);
            this.fieldWhiteOffsets = new readboard.JadeField(this.txtWhiteOffsets);
            this.fieldBlackPercents = new readboard.JadeField(this.txtBlackPercents);
            this.fieldWhitePercents = new readboard.JadeField(this.txtWhitePercents);
            this.fieldGrayOffsets = new readboard.JadeField(this.txtGrayOffsets);

            this.lblTips = new System.Windows.Forms.Label();
            this.lblTips1 = new System.Windows.Forms.Label();
            this.lblTips2 = new System.Windows.Forms.Label();

            this.btnConfirm = new JadeButton();
            this.btnCancel = new JadeButton();
            this.btnReset = new JadeButton();

            this.header.SuspendLayout();
            this.cardGeneral.SuspendLayout();
            this.cardRecognize.SuspendLayout();
            this.noteInset.SuspendLayout();
            this.flowGeneral.SuspendLayout();
            this.SuspendLayout();

            this.Font = JadeFonts.Get(9f);
            this.ForeColor = JadePalette.Ink;
            this.BackColor = JadePalette.Bg;
            this.AutoScaleDimensions = new System.Drawing.SizeF(7F, 17F);
            this.AutoScaleMode = System.Windows.Forms.AutoScaleMode.Font;
            this.ClientSize = new System.Drawing.Size(640, 614);
            this.Name = "SettingsForm";
            this.Text = "参数设置";
            this.FormBorderStyle = System.Windows.Forms.FormBorderStyle.FixedSingle;
            this.MaximizeBox = false;
            this.MinimizeBox = false;
            this.ShowInTaskbar = false;
            this.StartPosition = System.Windows.Forms.FormStartPosition.CenterScreen;
            this.TopMost = true;
            this.DoubleBuffered = true;

            // Header
            this.header.Name = "header";
            this.header.Location = new System.Drawing.Point(0, 0);
            this.header.Size = new System.Drawing.Size(640, 68);
            this.header.Compact = true;
            this.header.BindToForm(this);

            // -------------------------------------------------------------
            // General options
            // -------------------------------------------------------------
            this.cardGeneral.Name = "cardGeneral";
            this.cardGeneral.Location = new System.Drawing.Point(20, 80);
            this.cardGeneral.Size = new System.Drawing.Size(600, 162);
            this.cardGeneral.Title = "常规";

            this.flowGeneral.Name = "flowGeneral";
            this.flowGeneral.Location = new System.Drawing.Point(12, 44);
            this.flowGeneral.Size = new System.Drawing.Size(580, 62);
            this.flowGeneral.BackColor = JadePalette.Card;
            this.flowGeneral.FlowDirection = System.Windows.Forms.FlowDirection.LeftToRight;
            this.flowGeneral.WrapContents = true;
            this.flowGeneral.AutoScroll = false;
            this.flowGeneral.Padding = new System.Windows.Forms.Padding(0);
            this.flowGeneral.Margin = new System.Windows.Forms.Padding(0);
            this.flowGeneral.TabStop = false;

            this.chkAutoMin.Name = "chkAutoMin";
            this.chkAutoMin.Text = "同步后自动最小化";
            this.chkAutoMin.AutoWidth = true;
            this.chkAutoMin.Margin = new System.Windows.Forms.Padding(0, 0, 4, 0);
            this.chkAutoMin.TabIndex = 0;

            this.chkPonder.Name = "chkPonder";
            this.chkPonder.Text = "后台思考";
            this.chkPonder.AutoWidth = true;
            this.chkPonder.Margin = new System.Windows.Forms.Padding(0, 0, 4, 0);
            this.chkPonder.TabIndex = 1;

            this.chkMag.Name = "chkMag";
            this.chkMag.Text = "使用放大镜";
            this.chkMag.AutoWidth = true;
            this.chkMag.Margin = new System.Windows.Forms.Padding(0, 0, 4, 0);
            this.chkMag.TabIndex = 2;

            this.chkVerifyMove.Name = "chkVerifyMove";
            this.chkVerifyMove.Text = "验证落子以确保成功";
            this.chkVerifyMove.AutoWidth = true;
            this.chkVerifyMove.Margin = new System.Windows.Forms.Padding(0, 0, 4, 0);
            this.chkVerifyMove.TabIndex = 3;

            this.chkEnhanceScreen.Name = "chkEnhanceScreen";
            this.chkEnhanceScreen.Text = "强化截图";
            this.chkEnhanceScreen.AutoWidth = true;
            this.chkEnhanceScreen.Margin = new System.Windows.Forms.Padding(0, 0, 4, 0);
            this.chkEnhanceScreen.TabIndex = 4;

            this.flowGeneral.Controls.Add(this.chkAutoMin);
            this.flowGeneral.Controls.Add(this.chkPonder);
            this.flowGeneral.Controls.Add(this.chkMag);
            this.flowGeneral.Controls.Add(this.chkVerifyMove);
            this.flowGeneral.Controls.Add(this.chkEnhanceScreen);

            this.lblSyncInterval.Name = "lblSyncInterval";
            this.lblSyncInterval.Text = "同步时间间隔(ms):";
            this.lblSyncInterval.AutoSize = false;
            this.lblSyncInterval.Location = new System.Drawing.Point(18, 108);
            this.lblSyncInterval.Size = new System.Drawing.Size(170, 34);
            this.lblSyncInterval.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblSyncInterval.Font = JadeFonts.Get(9f);
            this.lblSyncInterval.ForeColor = JadePalette.InkDim;
            this.lblSyncInterval.BackColor = JadePalette.Card;

            this.txtSyncInterval.Name = "txtSyncInterval";
            this.txtSyncInterval.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtSyncInterval.TabIndex = 0;

            this.fieldSyncInterval.Name = "fieldSyncInterval";
            this.fieldSyncInterval.Location = new System.Drawing.Point(190, 108);
            this.fieldSyncInterval.Size = new System.Drawing.Size(96, 34);
            this.fieldSyncInterval.TabIndex = 5;

            this.cardGeneral.Controls.Add(this.flowGeneral);
            this.cardGeneral.Controls.Add(this.lblSyncInterval);
            this.cardGeneral.Controls.Add(this.fieldSyncInterval);

            // -------------------------------------------------------------
            // OCR / recognition parameters
            // -------------------------------------------------------------
            this.cardRecognize.Name = "cardRecognize";
            this.cardRecognize.Location = new System.Drawing.Point(20, 252);
            this.cardRecognize.Size = new System.Drawing.Size(600, 296);
            this.cardRecognize.Title = "识别参数";

            this.lblBackForeOnly.Name = "lblBackForeOnly";
            this.lblBackForeOnly.Text = "以下选项只对 其他(前台),其他(后台) 类型的同步生效:";
            this.lblBackForeOnly.AutoSize = false;
            this.lblBackForeOnly.Location = new System.Drawing.Point(18, 42);
            this.lblBackForeOnly.Size = new System.Drawing.Size(560, 22);
            this.lblBackForeOnly.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblBackForeOnly.Font = JadeFonts.Get(8.5f);
            this.lblBackForeOnly.ForeColor = JadePalette.Muted;
            this.lblBackForeOnly.BackColor = JadePalette.Card;

            // Column 1: black / white offsets
            this.lblBlackOffsets.Name = "lblBlackOffsets";
            this.lblBlackOffsets.Text = "黑色偏差(0-255)";
            this.lblBlackOffsets.AutoSize = false;
            this.lblBlackOffsets.Location = new System.Drawing.Point(18, 72);
            this.lblBlackOffsets.Size = new System.Drawing.Size(180, 20);
            this.lblBlackOffsets.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblBlackOffsets.Font = JadeFonts.Get(9f);
            this.lblBlackOffsets.ForeColor = JadePalette.InkDim;
            this.lblBlackOffsets.BackColor = JadePalette.Card;

            this.txtBlackOffsets.Name = "txtBlackOffsets";
            this.txtBlackOffsets.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtBlackOffsets.TabIndex = 0;

            this.fieldBlackOffsets.Name = "fieldBlackOffsets";
            this.fieldBlackOffsets.Location = new System.Drawing.Point(18, 94);
            this.fieldBlackOffsets.Size = new System.Drawing.Size(110, 34);
            this.fieldBlackOffsets.TabIndex = 6;

            this.lblWhiteOffsets.Name = "lblWhiteOffsets";
            this.lblWhiteOffsets.Text = "白色偏差(0-255)";
            this.lblWhiteOffsets.AutoSize = false;
            this.lblWhiteOffsets.Location = new System.Drawing.Point(18, 142);
            this.lblWhiteOffsets.Size = new System.Drawing.Size(180, 20);
            this.lblWhiteOffsets.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblWhiteOffsets.Font = JadeFonts.Get(9f);
            this.lblWhiteOffsets.ForeColor = JadePalette.InkDim;
            this.lblWhiteOffsets.BackColor = JadePalette.Card;

            this.txtWhiteOffsets.Name = "txtWhiteOffsets";
            this.txtWhiteOffsets.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtWhiteOffsets.TabIndex = 0;

            this.fieldWhiteOffsets.Name = "fieldWhiteOffsets";
            this.fieldWhiteOffsets.Location = new System.Drawing.Point(18, 164);
            this.fieldWhiteOffsets.Size = new System.Drawing.Size(110, 34);
            this.fieldWhiteOffsets.TabIndex = 7;

            // Column 2: black / white percents
            this.lblBlackPercents.Name = "lblBlackPercents";
            this.lblBlackPercents.Text = "黑色占比(0-100)";
            this.lblBlackPercents.AutoSize = false;
            this.lblBlackPercents.Location = new System.Drawing.Point(212, 72);
            this.lblBlackPercents.Size = new System.Drawing.Size(180, 20);
            this.lblBlackPercents.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblBlackPercents.Font = JadeFonts.Get(9f);
            this.lblBlackPercents.ForeColor = JadePalette.InkDim;
            this.lblBlackPercents.BackColor = JadePalette.Card;

            this.txtBlackPercents.Name = "txtBlackPercents";
            this.txtBlackPercents.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtBlackPercents.TabIndex = 0;

            this.fieldBlackPercents.Name = "fieldBlackPercents";
            this.fieldBlackPercents.Location = new System.Drawing.Point(212, 94);
            this.fieldBlackPercents.Size = new System.Drawing.Size(110, 34);
            this.fieldBlackPercents.TabIndex = 8;

            this.lblWhitePercents.Name = "lblWhitePercents";
            this.lblWhitePercents.Text = "白色占比(0-100)";
            this.lblWhitePercents.AutoSize = false;
            this.lblWhitePercents.Location = new System.Drawing.Point(212, 142);
            this.lblWhitePercents.Size = new System.Drawing.Size(180, 20);
            this.lblWhitePercents.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblWhitePercents.Font = JadeFonts.Get(9f);
            this.lblWhitePercents.ForeColor = JadePalette.InkDim;
            this.lblWhitePercents.BackColor = JadePalette.Card;

            this.txtWhitePercents.Name = "txtWhitePercents";
            this.txtWhitePercents.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtWhitePercents.TabIndex = 0;

            this.fieldWhitePercents.Name = "fieldWhitePercents";
            this.fieldWhitePercents.Location = new System.Drawing.Point(212, 164);
            this.fieldWhitePercents.Size = new System.Drawing.Size(110, 34);
            this.fieldWhitePercents.TabIndex = 9;

            // Column 3: gray offset
            this.lblGrayOffsets.Name = "lblGrayOffsets";
            this.lblGrayOffsets.Text = "灰度偏差(0-255)";
            this.lblGrayOffsets.AutoSize = false;
            this.lblGrayOffsets.Location = new System.Drawing.Point(406, 72);
            this.lblGrayOffsets.Size = new System.Drawing.Size(180, 20);
            this.lblGrayOffsets.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblGrayOffsets.Font = JadeFonts.Get(9f);
            this.lblGrayOffsets.ForeColor = JadePalette.InkDim;
            this.lblGrayOffsets.BackColor = JadePalette.Card;

            this.txtGrayOffsets.Name = "txtGrayOffsets";
            this.txtGrayOffsets.TextAlign = System.Windows.Forms.HorizontalAlignment.Center;
            this.txtGrayOffsets.TabIndex = 0;

            this.fieldGrayOffsets.Name = "fieldGrayOffsets";
            this.fieldGrayOffsets.Location = new System.Drawing.Point(406, 94);
            this.fieldGrayOffsets.Size = new System.Drawing.Size(110, 34);
            this.fieldGrayOffsets.TabIndex = 10;

            // Tip strip
            this.noteInset.Name = "noteInset";
            this.noteInset.Location = new System.Drawing.Point(16, 210);
            this.noteInset.Size = new System.Drawing.Size(568, 72);
            this.noteInset.BackColor = JadePalette.Note;

            this.lblTips.Name = "lblTips";
            this.lblTips.Text = "注意:所有参数都必须为整数";
            this.lblTips.AutoSize = false;
            this.lblTips.Location = new System.Drawing.Point(22, 8);
            this.lblTips.Size = new System.Drawing.Size(534, 18);
            this.lblTips.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblTips.Font = JadeFonts.Get(8.4f);
            this.lblTips.ForeColor = JadePalette.Muted;
            this.lblTips.BackColor = JadePalette.Note;

            this.lblTips1.Name = "lblTips1";
            this.lblTips1.Text = "如某种颜色棋子识别过多,可尝试降低偏差或增大占比";
            this.lblTips1.AutoSize = false;
            this.lblTips1.Location = new System.Drawing.Point(22, 27);
            this.lblTips1.Size = new System.Drawing.Size(534, 18);
            this.lblTips1.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblTips1.Font = JadeFonts.Get(8.4f);
            this.lblTips1.ForeColor = JadePalette.Muted;
            this.lblTips1.BackColor = JadePalette.Note;

            this.lblTips2.Name = "lblTips2";
            this.lblTips2.Text = "如某种颜色棋子识别丢失,可尝试增大偏差或降低占比";
            this.lblTips2.AutoSize = false;
            this.lblTips2.Location = new System.Drawing.Point(22, 46);
            this.lblTips2.Size = new System.Drawing.Size(534, 18);
            this.lblTips2.TextAlign = System.Drawing.ContentAlignment.MiddleLeft;
            this.lblTips2.Font = JadeFonts.Get(8.4f);
            this.lblTips2.ForeColor = JadePalette.Muted;
            this.lblTips2.BackColor = JadePalette.Note;

            this.noteInset.Controls.Add(this.lblTips);
            this.noteInset.Controls.Add(this.lblTips1);
            this.noteInset.Controls.Add(this.lblTips2);

            this.cardRecognize.Controls.Add(this.lblBackForeOnly);
            this.cardRecognize.Controls.Add(this.lblBlackOffsets);
            this.cardRecognize.Controls.Add(this.fieldBlackOffsets);
            this.cardRecognize.Controls.Add(this.lblWhiteOffsets);
            this.cardRecognize.Controls.Add(this.fieldWhiteOffsets);
            this.cardRecognize.Controls.Add(this.lblBlackPercents);
            this.cardRecognize.Controls.Add(this.fieldBlackPercents);
            this.cardRecognize.Controls.Add(this.lblWhitePercents);
            this.cardRecognize.Controls.Add(this.fieldWhitePercents);
            this.cardRecognize.Controls.Add(this.lblGrayOffsets);
            this.cardRecognize.Controls.Add(this.fieldGrayOffsets);
            this.cardRecognize.Controls.Add(this.noteInset);

            // -------------------------------------------------------------
            // Footer actions
            // -------------------------------------------------------------
            this.btnReset.Name = "btnReset";
            this.btnReset.Text = "恢复默认设置";
            this.btnReset.Style = JadeButtonStyle.Secondary;
            this.btnReset.Glyph = JadeGlyph.Reset;
            this.btnReset.Location = new System.Drawing.Point(20, 562);
            this.btnReset.Size = new System.Drawing.Size(170, 38);
            this.btnReset.TabIndex = 11;
            this.btnReset.Click += new System.EventHandler(this.button4_Click);

            this.btnCancel.Name = "btnCancel";
            this.btnCancel.Text = "取消";
            this.btnCancel.Style = JadeButtonStyle.Secondary;
            this.btnCancel.Location = new System.Drawing.Point(398, 562);
            this.btnCancel.Size = new System.Drawing.Size(100, 38);
            this.btnCancel.TabIndex = 12;
            this.btnCancel.Click += new System.EventHandler(this.button2_Click);

            this.btnConfirm.Name = "btnConfirm";
            this.btnConfirm.Text = "确认";
            this.btnConfirm.Style = JadeButtonStyle.Primary;
            this.btnConfirm.Location = new System.Drawing.Point(508, 562);
            this.btnConfirm.Size = new System.Drawing.Size(112, 38);
            this.btnConfirm.TabIndex = 13;
            this.btnConfirm.Click += new System.EventHandler(this.button1_Click);

            this.Controls.Add(this.header);
            this.Controls.Add(this.cardGeneral);
            this.Controls.Add(this.cardRecognize);
            this.Controls.Add(this.btnReset);
            this.Controls.Add(this.btnCancel);
            this.Controls.Add(this.btnConfirm);

            this.header.ResumeLayout(false);
            this.cardGeneral.ResumeLayout(false);
            this.cardRecognize.ResumeLayout(false);
            this.noteInset.ResumeLayout(false);
            this.flowGeneral.ResumeLayout(false);
            this.ResumeLayout(false);
            this.PerformLayout();
            this.flowGeneral.PerformLayout();

            JadeTheme.PrepareForm(this);
        }

        #endregion

        private JadeHeader header;
        private JadeCard cardGeneral;
        private JadeCard cardRecognize;
        private JadeInset noteInset;
        private System.Windows.Forms.FlowLayoutPanel flowGeneral;

        private JadeCheckBox chkPonder;
        private JadeCheckBox chkMag;
        private JadeCheckBox chkVerifyMove;
        private JadeCheckBox chkAutoMin;
        private JadeCheckBox chkEnhanceScreen;

        private System.Windows.Forms.Label lblSyncInterval;
        private System.Windows.Forms.TextBox txtSyncInterval;
        private JadeField fieldSyncInterval;

        private System.Windows.Forms.Label lblBackForeOnly;
        private System.Windows.Forms.Label lblBlackOffsets;
        private System.Windows.Forms.Label lblWhiteOffsets;
        private System.Windows.Forms.Label lblBlackPercents;
        private System.Windows.Forms.Label lblWhitePercents;
        private System.Windows.Forms.Label lblGrayOffsets;

        private System.Windows.Forms.TextBox txtBlackOffsets;
        private System.Windows.Forms.TextBox txtWhiteOffsets;
        private System.Windows.Forms.TextBox txtBlackPercents;
        private System.Windows.Forms.TextBox txtWhitePercents;
        private System.Windows.Forms.TextBox txtGrayOffsets;

        private JadeField fieldBlackOffsets;
        private JadeField fieldWhiteOffsets;
        private JadeField fieldBlackPercents;
        private JadeField fieldWhitePercents;
        private JadeField fieldGrayOffsets;

        private System.Windows.Forms.Label lblTips;
        private System.Windows.Forms.Label lblTips1;
        private System.Windows.Forms.Label lblTips2;

        private JadeButton btnConfirm;
        private JadeButton btnCancel;
        private JadeButton btnReset;
    }
}
