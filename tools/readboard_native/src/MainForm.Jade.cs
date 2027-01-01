// Jade / Studio runtime glue for the main window.
// Only UI text + state styling lives here; the original Form1.cs logic is untouched.
using System;

namespace readboard
{
    public partial class MainForm
    {
        /// <summary>Looks up a language item without invoking the original error path.</summary>
        private string LangOr(string key, string fallback)
        {
            try
            {
                object value = Program.langItems[key];
                if (value != null)
                {
                    string s = value.ToString();
                    if (!string.IsNullOrEmpty(s)) return s;
                }
            }
            catch { }
            return fallback;
        }

        private void InitJadeRuntime()
        {
            this.btnFastSync.TextChanged += delegate { UpdateFastSyncState(); };
            // Keep the compact size inputs in step with the preset chips. The
            // original handlers only update boardW/boardH, which left the old
            // fields blank; syncing the display text is purely cosmetic.
            this.rdo19x19.CheckedChanged += delegate { SyncBoardSizeFields(); };
            this.rdo13x13.CheckedChanged += delegate { SyncBoardSizeFields(); };
            this.rdo9x9.CheckedChanged += delegate { SyncBoardSizeFields(); };
            UpdateFastSyncState();
        }

        private void SyncBoardSizeFields()
        {
            if (!(this.rdo19x19.Checked || this.rdo13x13.Checked || this.rdo9x9.Checked)) return;
            string w = this.boardW.ToString();
            string h = this.boardH.ToString();
            if (!string.Equals(this.txtBoardWidth.Text, w)) this.txtBoardWidth.Text = w;
            if (!string.Equals(this.txtBoardHeight.Text, h)) this.txtBoardHeight.Text = h;
        }

        /// <summary>Primary action turns from a jade "play" button into an amber "stop" button.</summary>
        private void UpdateFastSyncState()
        {
            string stop = LangOr("stopSync", "停止同步");
            bool stopping = string.Equals(this.btnFastSync.Text, stop, StringComparison.Ordinal);
            this.btnFastSync.Style = stopping ? JadeButtonStyle.Warm : JadeButtonStyle.Primary;
            this.btnFastSync.Glyph = stopping ? JadeGlyph.Stop : JadeGlyph.Play;
        }

        /// <summary>Called from Form1_Load after the original language assignments.</summary>
        private void ApplyJadeLanguage()
        {
            this.header.Subtitle = LangOr("MainForm_subtitle", "让引擎实时看见你的棋局");
            this.sourceCard.Title = LangOr("MainForm_secSource", "同步来源");
            this.boardCard.Title = LangOr("MainForm_secBoard", "棋盘规格");
            this.actionsCard.Title = LangOr("MainForm_secActions", "同步操作");
            this.autoCard.Title = LangOr("MainForm_secAuto", "自动落子");
            this.rdoOtherBoard.Text = LangOr("MainForm_customBoard", "自定义");
            // Show the effective board dimensions in the custom-size inputs even
            // when a preset radio is selected (they were blank in the old layout).
            if (this.txtBoardWidth.Text.Length == 0) this.txtBoardWidth.Text = this.boardW.ToString();
            if (this.txtBoardHeight.Text.Length == 0) this.txtBoardHeight.Text = this.boardH.ToString();
            this.UpdateFastSyncState();
            this.header.Invalidate();
            this.sourceCard.Invalidate();
            this.boardCard.Invalidate();
            this.actionsCard.Invalidate();
            this.autoCard.Invalidate();
            this.flowBoard.PerformLayout();
            this.flowSource.PerformLayout();
            this.flowAuto.PerformLayout();
        }
    }
}
