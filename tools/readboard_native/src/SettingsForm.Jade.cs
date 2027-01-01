// Localised titles for the Jade / Studio settings dialog.
using System;

namespace readboard
{
    public partial class SettingsForm
    {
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

        private void ApplyJadeLanguage()
        {
            this.header.Subtitle = LangOr("SettingsForm_subtitle", "识别 · 同步 · 引擎行为");
            this.cardGeneral.Title = LangOr("SettingsForm_secGeneral", "常规");
            this.cardRecognize.Title = LangOr("SettingsForm_secRecognize", "识别参数");
            this.header.Invalidate();
            this.cardGeneral.Invalidate();
            this.cardRecognize.Invalidate();
            this.flowGeneral.PerformLayout();
        }
    }
}
