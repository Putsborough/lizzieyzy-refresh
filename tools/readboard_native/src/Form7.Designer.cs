// Jade / Studio layout for the first-run tip dialog (TipsForm / Form7.cs).
// Control names, localisation assignments and click handlers are unchanged.
using System.Drawing;
using System.Windows.Forms;

namespace readboard
{
    partial class TipsForm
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
            this.noteInset = new JadeInset();
            this.lblTips = new System.Windows.Forms.Label();
            this.lblTips1 = new System.Windows.Forms.Label();
            this.btnConfirm = new JadeButton();
            this.btnNotAskAgain = new JadeButton();

            this.header.SuspendLayout();
            this.noteInset.SuspendLayout();
            this.SuspendLayout();

            this.Font = JadeFonts.Get(9f);
            this.ForeColor = JadePalette.Ink;
            this.BackColor = JadePalette.Bg;
            this.AutoScaleDimensions = new System.Drawing.SizeF(7F, 17F);
            this.AutoScaleMode = System.Windows.Forms.AutoScaleMode.Font;
            this.ClientSize = new System.Drawing.Size(640, 254);
            this.Name = "TipsForm";
            this.Text = "提示";
            this.FormBorderStyle = System.Windows.Forms.FormBorderStyle.FixedSingle;
            this.MaximizeBox = false;
            this.MinimizeBox = false;
            this.ShowInTaskbar = false;
            this.StartPosition = System.Windows.Forms.FormStartPosition.CenterParent;
            this.TopMost = true;
            this.DoubleBuffered = true;

            this.header.Name = "header";
            this.header.Location = new System.Drawing.Point(0, 0);
            this.header.Size = new System.Drawing.Size(640, 64);
            this.header.Compact = true;
            this.header.BindToForm(this);

            this.noteInset.Name = "noteInset";
            this.noteInset.Location = new System.Drawing.Point(20, 78);
            this.noteInset.Size = new System.Drawing.Size(600, 104);
            this.noteInset.BackColor = JadePalette.Note;

            this.lblTips.Name = "lblTips";
            this.lblTips.Text = "注: 快捷键Ctrl+D,[前台]方式同步时不支持此功能,选点显示在原棋盘上后,原棋盘将无法落子";
            this.lblTips.AutoSize = false;
            this.lblTips.Location = new System.Drawing.Point(22, 12);
            this.lblTips.Size = new System.Drawing.Size(552, 42);
            this.lblTips.TextAlign = System.Drawing.ContentAlignment.TopLeft;
            this.lblTips.Font = JadeFonts.Get(9f);
            this.lblTips.ForeColor = JadePalette.InkSoft;
            this.lblTips.BackColor = JadePalette.Note;

            this.lblTips1.Name = "lblTips1";
            this.lblTips1.Text = "可通过勾选双向同步选项恢复落子功能";
            this.lblTips1.AutoSize = false;
            this.lblTips1.Location = new System.Drawing.Point(22, 58);
            this.lblTips1.Size = new System.Drawing.Size(552, 32);
            this.lblTips1.TextAlign = System.Drawing.ContentAlignment.TopLeft;
            this.lblTips1.Font = JadeFonts.Get(9f);
            this.lblTips1.ForeColor = JadePalette.InkSoft;
            this.lblTips1.BackColor = JadePalette.Note;

            this.noteInset.Controls.Add(this.lblTips);
            this.noteInset.Controls.Add(this.lblTips1);

            this.btnConfirm.Name = "btnConfirm";
            this.btnConfirm.Text = "确定";
            this.btnConfirm.Style = JadeButtonStyle.Primary;
            this.btnConfirm.Location = new System.Drawing.Point(360, 198);
            this.btnConfirm.Size = new System.Drawing.Size(104, 36);
            this.btnConfirm.TabIndex = 0;
            this.btnConfirm.Click += new System.EventHandler(this.button1_Click);

            this.btnNotAskAgain.Name = "btnNotAskAgain";
            this.btnNotAskAgain.Text = "不再提示";
            this.btnNotAskAgain.Style = JadeButtonStyle.Secondary;
            this.btnNotAskAgain.Location = new System.Drawing.Point(474, 198);
            this.btnNotAskAgain.Size = new System.Drawing.Size(146, 36);
            this.btnNotAskAgain.TabIndex = 1;
            this.btnNotAskAgain.Click += new System.EventHandler(this.button2_Click);

            this.Controls.Add(this.header);
            this.Controls.Add(this.noteInset);
            this.Controls.Add(this.btnConfirm);
            this.Controls.Add(this.btnNotAskAgain);

            this.header.ResumeLayout(false);
            this.noteInset.ResumeLayout(false);
            this.ResumeLayout(false);
            this.PerformLayout();

            JadeTheme.PrepareForm(this);
        }

        #endregion

        private JadeHeader header;
        private JadeInset noteInset;
        private System.Windows.Forms.Label lblTips;
        private System.Windows.Forms.Label lblTips1;
        private JadeButton btnConfirm;
        private JadeButton btnNotAskAgain;
    }
}
