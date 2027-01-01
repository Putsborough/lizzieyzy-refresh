// Jade / Studio UI kit for the native readboard (WinForms, .NET Framework 4.0).
//
// This file is purely presentational: colours, fonts, owner-drawn buttons,
// chips and cards plus a few Win32 chrome tweaks. None of the OCR, protocol,
// configuration or language logic lives here. The original control names and
// event handlers are kept by the designer files so Form1.cs logic stays intact.
using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Text;
using System.Runtime.InteropServices;
using System.Windows.Forms;

namespace readboard
{
    internal static class JadePalette
    {
        // Studio / Jade Ink ramp (matches the main LizzieYzy Refresh workbench).
        public static readonly Color Bg = Color.FromArgb(9, 19, 24);
        public static readonly Color BgDeep = Color.FromArgb(7, 15, 19);
        public static readonly Color Header = Color.FromArgb(12, 32, 36);
        public static readonly Color HeaderLine = Color.FromArgb(23, 64, 69);
        public static readonly Color Card = Color.FromArgb(15, 30, 36);
        public static readonly Color CardRaised = Color.FromArgb(18, 36, 43);
        public static readonly Color CardBorder = Color.FromArgb(27, 53, 61);
        public static readonly Color CardBorderHi = Color.FromArgb(38, 74, 82);
        public static readonly Color Field = Color.FromArgb(10, 23, 29);
        public static readonly Color FieldBorder = Color.FromArgb(37, 68, 76);
        public static readonly Color FieldDisabled = Color.FromArgb(13, 26, 32);
        public static readonly Color Ink = Color.FromArgb(232, 243, 244);
        public static readonly Color InkSoft = Color.FromArgb(209, 228, 231);
        public static readonly Color InkDim = Color.FromArgb(170, 196, 201);
        public static readonly Color Muted = Color.FromArgb(126, 151, 158);
        public static readonly Color MutedDim = Color.FromArgb(95, 120, 128);
        public static readonly Color Accent = Color.FromArgb(43, 181, 165);
        public static readonly Color AccentBright = Color.FromArgb(84, 214, 199);
        public static readonly Color AccentDeep = Color.FromArgb(15, 118, 110);
        public static readonly Color AccentFill = Color.FromArgb(22, 143, 134);
        public static readonly Color AccentFillHover = Color.FromArgb(28, 170, 158);
        public static readonly Color AccentFillDown = Color.FromArgb(13, 125, 117);
        public static readonly Color AccentSoft = Color.FromArgb(19, 59, 57);
        public static readonly Color Note = Color.FromArgb(11, 25, 31);
        public static readonly Color NoteBorder = Color.FromArgb(28, 58, 66);
        public static readonly Color Warm = Color.FromArgb(242, 180, 90);
        public static readonly Color WarmFill = Color.FromArgb(58, 42, 22);
        public static readonly Color WarmFillHover = Color.FromArgb(78, 56, 28);
        public static readonly Color WarmBorder = Color.FromArgb(128, 92, 44);
        public static readonly Color Danger = Color.FromArgb(244, 112, 99);
    }

    internal static class JadeFonts
    {
        private static readonly Dictionary<string, Font> Cache = new Dictionary<string, Font>();
        private static readonly string FamilyName = PickFamily();

        private static string PickFamily()
        {
            string[] candidates = new string[]
            {
                "Microsoft YaHei UI", "Microsoft YaHei", "Microsoft JhengHei UI",
                "Yu Gothic UI", "Malgun Gothic", "Segoe UI", "Tahoma", "Arial"
            };
            try
            {
                using (InstalledFontCollection fonts = new InstalledFontCollection())
                {
                    HashSet<string> installed = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
                    foreach (FontFamily ff in fonts.Families) installed.Add(ff.Name);
                    foreach (string candidate in candidates)
                        if (installed.Contains(candidate)) return candidate;
                }
            }
            catch { }
            try { return SystemFonts.DefaultFont.Name; } catch { return "Tahoma"; }
        }

        public static string Family { get { return FamilyName; } }

        public static Font Get(float size)
        {
            return Get(size, FontStyle.Regular);
        }

        public static Font Get(float size, FontStyle style)
        {
            string key = size.ToString("0.##", System.Globalization.CultureInfo.InvariantCulture) + "|" + (int)style;
            Font font;
            if (!Cache.TryGetValue(key, out font))
            {
                font = new Font(FamilyName, size, style, GraphicsUnit.Point);
                Cache[key] = font;
            }
            return font;
        }
    }

    internal static class JadeDraw
    {
        public static GraphicsPath RoundRect(RectangleF r, float radius)
        {
            GraphicsPath path = new GraphicsPath();
            float diameter = Math.Max(0.1f, Math.Min(radius * 2f, Math.Min(r.Width, r.Height)));
            if (diameter <= 0.1f)
            {
                path.AddRectangle(r);
                return path;
            }
            RectangleF arc = new RectangleF(r.X, r.Y, diameter, diameter);
            path.AddArc(arc, 180, 90);
            arc.X = r.Right - diameter;
            path.AddArc(arc, 270, 90);
            arc.Y = r.Bottom - diameter;
            path.AddArc(arc, 0, 90);
            arc.X = r.X;
            path.AddArc(arc, 90, 90);
            path.CloseFigure();
            return path;
        }

        public static void FillRound(Graphics g, RectangleF r, float radius, Color color)
        {
            using (GraphicsPath path = RoundRect(r, radius))
            using (SolidBrush brush = new SolidBrush(color))
                g.FillPath(brush, path);
        }

        public static void DrawRound(Graphics g, RectangleF r, float radius, Color color, float width)
        {
            using (GraphicsPath path = RoundRect(r, radius))
            using (Pen pen = new Pen(color, width))
                g.DrawPath(pen, path);
        }

        public static Color Blend(Color a, Color b, float t)
        {
            if (t < 0f) t = 0f; else if (t > 1f) t = 1f;
            return Color.FromArgb(
                (int)Math.Round(a.A + (b.A - a.A) * t),
                (int)Math.Round(a.R + (b.R - a.R) * t),
                (int)Math.Round(a.G + (b.G - a.G) * t),
                (int)Math.Round(a.B + (b.B - a.B) * t));
        }

        public static int ToColorRef(Color c)
        {
            return c.R | (c.G << 8) | (c.B << 16);
        }
    }

    internal enum JadeGlyph
    {
        None,
        Play,
        Stop,
        Repeat,
        Step,
        Swap,
        Erase,
        Pointer,
        Crop,
        Row,
        Gear,
        Question,
        Info,
        Reset
    }

    internal static class JadeGlyphs
    {
        private static Pen Pen(Color c, float width)
        {
            return new Pen(c, width)
            {
                StartCap = LineCap.Round,
                EndCap = LineCap.Round,
                LineJoin = LineJoin.Round
            };
        }

        private static PointF Pt(RectangleF r, float x, float y)
        {
            float s = r.Width / 16f;
            return new PointF(r.X + x * s, r.Y + y * s);
        }

        private static void FillPoly(Graphics g, Color c, params PointF[] points)
        {
            using (SolidBrush b = new SolidBrush(c)) g.FillPolygon(b, points);
        }

        private static void ArrowHead(Graphics g, Color c, float cx, float cy, float radius, float angleDeg, float scale)
        {
            double rad = angleDeg * Math.PI / 180.0;
            float tipX = cx + radius * (float)Math.Cos(rad);
            float tipY = cy + radius * (float)Math.Sin(rad);
            double tangent = (angleDeg + 90.0) * Math.PI / 180.0;
            float tx = (float)Math.Cos(tangent);
            float ty = (float)Math.Sin(tangent);
            float nx = -ty;
            float ny = tx;
            float len = 3.2f * scale;
            float half = 1.9f * scale;
            PointF b1 = new PointF(tipX - tx * len + nx * half, tipY - ty * len + ny * half);
            PointF b2 = new PointF(tipX - tx * len - nx * half, tipY - ty * len - ny * half);
            FillPoly(g, c, new PointF(tipX + tx * 0.5f * scale, tipY + ty * 0.5f * scale), b1, b2);
        }

        public static void Draw(Graphics g, JadeGlyph glyph, RectangleF r, Color c)
        {
            if (glyph == JadeGlyph.None) return;
            SmoothingMode old = g.SmoothingMode;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            float s = r.Width / 16f;
            try
            {
                switch (glyph)
                {
                    case JadeGlyph.Play:
                        FillPoly(g, c, Pt(r, 4.8f, 2.4f), Pt(r, 13.6f, 8f), Pt(r, 4.8f, 13.6f));
                        break;
                    case JadeGlyph.Stop:
                        JadeDraw.FillRound(g, new RectangleF(r.X + 3.8f * s, r.Y + 3.8f * s, 8.4f * s, 8.4f * s), 1.6f * s, c);
                        break;
                    case JadeGlyph.Repeat:
                    case JadeGlyph.Reset:
                        using (Pen pen = Pen(c, 1.75f * s))
                        {
                            RectangleF arc = new RectangleF(r.X + 2.6f * s, r.Y + 2.6f * s, 10.8f * s, 10.8f * s);
                            g.DrawArc(pen, arc, 200f, 105f);
                            g.DrawArc(pen, arc, 20f, 105f);
                        }
                        ArrowHead(g, c, r.X + 8f * s, r.Y + 8f * s, 5.4f * s, 305f, s);
                        ArrowHead(g, c, r.X + 8f * s, r.Y + 8f * s, 5.4f * s, 125f, s);
                        break;
                    case JadeGlyph.Step:
                        FillPoly(g, c, Pt(r, 3.6f, 3.2f), Pt(r, 10.4f, 8f), Pt(r, 3.6f, 12.8f));
                        using (Pen pen = Pen(c, 1.9f * s))
                            g.DrawLine(pen, Pt(r, 12.6f, 3.2f), Pt(r, 12.6f, 12.8f));
                        break;
                    case JadeGlyph.Swap:
                        using (Pen pen = Pen(c, 1.7f * s))
                        {
                            g.DrawLine(pen, Pt(r, 2.2f, 5.2f), Pt(r, 12.4f, 5.2f));
                            g.DrawLine(pen, Pt(r, 13.8f, 10.8f), Pt(r, 3.6f, 10.8f));
                        }
                        FillPoly(g, c, Pt(r, 14.6f, 5.2f), Pt(r, 11.2f, 2.6f), Pt(r, 11.2f, 7.8f));
                        FillPoly(g, c, Pt(r, 1.4f, 10.8f), Pt(r, 4.8f, 8.2f), Pt(r, 4.8f, 13.4f));
                        break;
                    case JadeGlyph.Erase:
                        using (Pen pen = Pen(c, 1.6f * s))
                        {
                            g.DrawLine(pen, Pt(r, 2.6f, 4.6f), Pt(r, 13.4f, 4.6f));
                            g.DrawLines(pen, new PointF[] { Pt(r, 5.8f, 4.6f), Pt(r, 6.2f, 2.6f), Pt(r, 9.8f, 2.6f), Pt(r, 10.2f, 4.6f) });
                            g.DrawLines(pen, new PointF[] { Pt(r, 4.3f, 6.1f), Pt(r, 5.0f, 13.2f), Pt(r, 11.0f, 13.2f), Pt(r, 11.7f, 6.1f) });
                            g.DrawLine(pen, Pt(r, 6.8f, 8.2f), Pt(r, 7.0f, 11.2f));
                            g.DrawLine(pen, Pt(r, 9.2f, 8.2f), Pt(r, 9.0f, 11.2f));
                        }
                        break;
                    case JadeGlyph.Pointer:
                        FillPoly(g, c, Pt(r, 3.2f, 1.8f), Pt(r, 3.2f, 12.4f), Pt(r, 6.2f, 9.9f), Pt(r, 8.2f, 14.0f),
                            Pt(r, 10.2f, 13.1f), Pt(r, 8.2f, 9.2f), Pt(r, 12.4f, 8.9f));
                        break;
                    case JadeGlyph.Crop:
                        using (Pen pen = Pen(c, 1.7f * s))
                        {
                            g.DrawLines(pen, new PointF[] { Pt(r, 2f, 5.6f), Pt(r, 2f, 2f), Pt(r, 5.6f, 2f) });
                            g.DrawLines(pen, new PointF[] { Pt(r, 10.4f, 2f), Pt(r, 14f, 2f), Pt(r, 14f, 5.6f) });
                            g.DrawLines(pen, new PointF[] { Pt(r, 14f, 10.4f), Pt(r, 14f, 14f), Pt(r, 10.4f, 14f) });
                            g.DrawLines(pen, new PointF[] { Pt(r, 5.6f, 14f), Pt(r, 2f, 14f), Pt(r, 2f, 10.4f) });
                        }
                        break;
                    case JadeGlyph.Row:
                        using (Pen pen = Pen(c, 1.7f * s))
                        {
                            g.DrawLine(pen, Pt(r, 2.2f, 4.2f), Pt(r, 13.8f, 4.2f));
                            g.DrawLine(pen, Pt(r, 4.4f, 2.3f), Pt(r, 4.4f, 6.0f));
                            g.DrawLine(pen, Pt(r, 8f, 2.3f), Pt(r, 8f, 6.0f));
                            g.DrawLine(pen, Pt(r, 11.6f, 2.3f), Pt(r, 11.6f, 6.0f));
                        }
                        using (Pen soft = Pen(JadeDraw.Blend(c, JadePalette.Card, 0.55f), 1.5f * s))
                            g.DrawLine(soft, Pt(r, 2.2f, 9.2f), Pt(r, 13.8f, 9.2f));
                        using (SolidBrush b = new SolidBrush(JadeDraw.Blend(c, JadePalette.Card, 0.35f)))
                        {
                            g.FillEllipse(b, r.X + 3.5f * s, r.Y + 11.2f * s, 2.2f * s, 2.2f * s);
                            g.FillEllipse(b, r.X + 6.9f * s, r.Y + 11.2f * s, 2.2f * s, 2.2f * s);
                            g.FillEllipse(b, r.X + 10.3f * s, r.Y + 11.2f * s, 2.2f * s, 2.2f * s);
                        }
                        break;
                    case JadeGlyph.Gear:
                        using (Pen pen = Pen(c, 1.6f * s))
                        {
                            g.DrawEllipse(pen, r.X + 5.1f * s, r.Y + 5.1f * s, 5.8f * s, 5.8f * s);
                            for (int i = 0; i < 8; i++)
                            {
                                double a = i * Math.PI / 4.0;
                                g.DrawLine(pen,
                                    r.X + (8f + 4.4f * (float)Math.Cos(a)) * s, r.Y + (8f + 4.4f * (float)Math.Sin(a)) * s,
                                    r.X + (8f + 6.6f * (float)Math.Cos(a)) * s, r.Y + (8f + 6.6f * (float)Math.Sin(a)) * s);
                            }
                        }
                        break;
                    case JadeGlyph.Question:
                        using (Pen pen = Pen(c, 1.6f * s))
                            g.DrawEllipse(pen, r.X + 1.6f * s, r.Y + 1.6f * s, 12.8f * s, 12.8f * s);
                        TextRenderer.DrawText(g, "?", JadeFonts.Get(9f, FontStyle.Bold),
                            new Rectangle((int)(r.X - 1 * s), (int)(r.Y - 1 * s), (int)r.Width + 2, (int)r.Height + 1), c,
                            TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix | TextFormatFlags.NoPadding);
                        break;
                    case JadeGlyph.Info:
                        using (Pen pen = Pen(c, 1.6f * s))
                            g.DrawEllipse(pen, r.X + 1.6f * s, r.Y + 1.6f * s, 12.8f * s, 12.8f * s);
                        using (SolidBrush b = new SolidBrush(c))
                        {
                            g.FillEllipse(b, r.X + 7.15f * s, r.Y + 4.0f * s, 1.9f * s, 1.9f * s);
                            g.FillRectangle(b, r.X + 7.25f * s, r.Y + 7.2f * s, 1.7f * s, 5.0f * s);
                        }
                        break;
                }
            }
            finally
            {
                g.SmoothingMode = old;
            }
        }
    }

    internal enum JadeButtonStyle
    {
        Primary,
        Secondary,
        Ghost,
        HeaderGhost,
        Warm
    }

    internal class JadeButton : Button
    {
        private bool hover;
        private bool down;
        private JadeButtonStyle style = JadeButtonStyle.Secondary;
        private JadeGlyph glyph = JadeGlyph.None;

        public JadeButton()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw |
                     ControlStyles.SupportsTransparentBackColor, true);
            FlatStyle = FlatStyle.Flat;
            FlatAppearance.BorderSize = 0;
            UseVisualStyleBackColor = false;
            UseMnemonic = false;
            AutoSize = false;
            Font = JadeFonts.Get(9f);
            ForeColor = JadePalette.Ink;
            BackColor = JadePalette.Card;
            Cursor = Cursors.Hand;
            Margin = new Padding(0);
            TabStop = true;
        }

        public JadeButtonStyle Style
        {
            get { return style; }
            set { style = value; Invalidate(); }
        }

        public JadeGlyph Glyph
        {
            get { return glyph; }
            set { glyph = value; Invalidate(); }
        }

        protected override void OnMouseEnter(EventArgs e) { hover = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hover = false; down = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e) { down = true; Invalidate(); base.OnMouseDown(e); }
        protected override void OnMouseUp(MouseEventArgs e) { down = false; Invalidate(); base.OnMouseUp(e); }
        protected override void OnEnabledChanged(EventArgs e) { Invalidate(); base.OnEnabledChanged(e); }
        protected override void OnTextChanged(EventArgs e) { Invalidate(); base.OnTextChanged(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void OnKeyDown(KeyEventArgs e)
        {
            if (e.KeyCode == Keys.Space) { down = true; Invalidate(); }
            base.OnKeyDown(e);
        }
        protected override void OnKeyUp(KeyEventArgs e)
        {
            if (e.KeyCode == Keys.Space) { down = false; Invalidate(); }
            base.OnKeyUp(e);
        }

        protected override void OnPaint(PaintEventArgs pevent)
        {
            Graphics g = pevent.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.PixelOffsetMode = PixelOffsetMode.HighQuality;
            Color surface = Parent != null ? Parent.BackColor : JadePalette.Bg;
            using (SolidBrush sb = new SolidBrush(surface)) g.FillRectangle(sb, ClientRectangle);

            RectangleF rect = new RectangleF(0.5f, 0.5f, Width - 1f, Height - 1f);
            float radius = 10f;
            Color fill, border, text;
            bool drawBorder = true;
            bool primary = style == JadeButtonStyle.Primary;
            bool warm = style == JadeButtonStyle.Warm;
            bool ghost = style == JadeButtonStyle.Ghost || style == JadeButtonStyle.HeaderGhost;
            bool header = style == JadeButtonStyle.HeaderGhost;

            if (primary)
            {
                fill = JadePalette.AccentFill; border = JadePalette.AccentFill; text = Color.FromArgb(244, 255, 253);
                if (hover) { fill = JadePalette.AccentFillHover; border = JadePalette.AccentFillHover; }
                if (down) { fill = JadePalette.AccentFillDown; border = JadePalette.AccentFillDown; }
                border = JadeDraw.Blend(border, Color.FromArgb(150, 255, 255), 0.25f);
            }
            else if (warm)
            {
                fill = JadePalette.WarmFill; border = JadePalette.WarmBorder; text = JadePalette.Warm;
                if (hover) { fill = JadePalette.WarmFillHover; border = JadePalette.Warm; }
                if (down) { fill = JadeDraw.Blend(JadePalette.WarmFill, Color.Black, 0.15f); }
            }
            else if (header)
            {
                fill = surface; border = Color.FromArgb(43, 84, 91); text = Color.FromArgb(213, 236, 236);
                if (hover) { fill = Color.FromArgb(18, 50, 56); border = JadePalette.Accent; text = Color.FromArgb(240, 255, 253); }
                if (down) { fill = Color.FromArgb(13, 38, 43); }
            }
            else if (ghost)
            {
                fill = surface; border = surface; text = JadePalette.Muted; drawBorder = false; radius = 8f;
                if (hover) { fill = Color.FromArgb(19, 38, 44); text = JadePalette.Ink; drawBorder = true; border = Color.FromArgb(32, 66, 74); }
                if (down) { fill = Color.FromArgb(14, 29, 35); }
            }
            else
            {
                fill = Color.FromArgb(19, 38, 45); border = Color.FromArgb(41, 70, 80); text = JadePalette.InkSoft;
                if (hover) { fill = Color.FromArgb(24, 50, 58); border = Color.FromArgb(58, 105, 113); text = JadePalette.Ink; }
                if (down) { fill = Color.FromArgb(13, 28, 34); border = Color.FromArgb(45, 86, 93); }
            }

            if (!Enabled)
            {
                if (primary) { fill = Color.FromArgb(21, 54, 54); border = Color.FromArgb(28, 69, 68); text = Color.FromArgb(107, 143, 140); }
                else if (warm) { fill = Color.FromArgb(31, 26, 19); border = Color.FromArgb(61, 48, 30); text = Color.FromArgb(120, 100, 68); }
                else if (header || ghost) { fill = surface; border = surface; text = Color.FromArgb(94, 118, 125); drawBorder = false; }
                else { fill = Color.FromArgb(14, 29, 35); border = Color.FromArgb(29, 51, 58); text = Color.FromArgb(105, 132, 139); }
                if (style == JadeButtonStyle.Ghost || style == JadeButtonStyle.HeaderGhost) drawBorder = false;
            }

            using (GraphicsPath path = JadeDraw.RoundRect(rect, radius))
            {
                using (SolidBrush b = new SolidBrush(fill)) g.FillPath(b, path);
                if (drawBorder)
                {
                    using (Pen p = new Pen(border, 1f)) g.DrawPath(p, path);
                }
            }

            if (Focused && ShowFocusCues && Enabled)
            {
                Rectangle fr = new Rectangle(4, 4, Width - 8, Height - 8);
                using (Pen fp = new Pen(Color.FromArgb(70, JadePalette.AccentBright), 1f))
                    using (GraphicsPath pth = JadeDraw.RoundRect(fr, Math.Max(3f, radius - 3f)))
                        g.DrawPath(fp, pth);
            }

            string label = Text ?? "";
            Font font = primary ? JadeFonts.Get(9.5f, FontStyle.Bold) : Font;
            if (font == null) font = JadeFonts.Get(9f);
            Size textSize = TextRenderer.MeasureText(label, font, new Size(int.MaxValue, int.MaxValue),
                TextFormatFlags.NoPadding | TextFormatFlags.SingleLine | TextFormatFlags.NoPrefix);
            int glyphSide = glyph != JadeGlyph.None ? 16 : 0;
            int gap = glyph != JadeGlyph.None ? 7 : 0;
            int total = glyphSide + gap + textSize.Width;
            int startX = Math.Max(6, (Width - total) / 2);
            int top = (Height - Math.Max(textSize.Height, glyphSide)) / 2;
            if (glyph != JadeGlyph.None)
            {
                JadeGlyphs.Draw(g, glyph, new RectangleF(startX, (Height - 16) / 2f, 16f, 16f), text);
            }
            Rectangle textRect = new Rectangle(startX + glyphSide + gap, 0, textSize.Width + 2, Height);
            TextRenderer.DrawText(g, label, font, textRect, text,
                TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine |
                TextFormatFlags.NoPrefix | TextFormatFlags.NoPadding);
        }
    }

    internal class JadeChipRadio : RadioButton
    {
        private bool hover;
        private int chipHeight = 34;
        private int horizontalPad = 12;

        public JadeChipRadio()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
            UseMnemonic = false;
            AutoSize = false;
            Height = chipHeight;
            Font = JadeFonts.Get(9f);
            ForeColor = JadePalette.Ink;
            BackColor = JadePalette.Card;
            Cursor = Cursors.Hand;
            Margin = new Padding(0);
            TabStop = true;
        }

        public int ChipHeight
        {
            get { return chipHeight; }
            set { chipHeight = value; Height = value; UpdateWidth(); Invalidate(); }
        }

        public int HorizontalPad
        {
            get { return horizontalPad; }
            set { horizontalPad = value; UpdateWidth(); Invalidate(); }
        }

        private void UpdateWidth()
        {
            string label = Text ?? "";
            Size sz = TextRenderer.MeasureText(label, Font, new Size(int.MaxValue, int.MaxValue),
                TextFormatFlags.NoPadding | TextFormatFlags.SingleLine | TextFormatFlags.NoPrefix);
            int w = horizontalPad + 6 + 7 + sz.Width + horizontalPad + 2;
            if (w < 40) w = 40;
            if (Width != w) Width = w;
        }

        protected override void OnTextChanged(EventArgs e)
        {
            UpdateWidth();
            Invalidate();
            base.OnTextChanged(e);
            if (Parent != null) Parent.PerformLayout();
        }
        protected override void OnFontChanged(EventArgs e) { UpdateWidth(); base.OnFontChanged(e); }
        protected override void OnHandleCreated(EventArgs e) { UpdateWidth(); base.OnHandleCreated(e); }
        protected override void OnMouseEnter(EventArgs e) { hover = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hover = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnCheckedChanged(EventArgs e) { Invalidate(); base.OnCheckedChanged(e); }
        protected override void OnEnabledChanged(EventArgs e) { Invalidate(); base.OnEnabledChanged(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void OnKeyUp(KeyEventArgs e) { Invalidate(); base.OnKeyUp(e); }
        protected override void OnKeyDown(KeyEventArgs e) { Invalidate(); base.OnKeyDown(e); }

        protected override void OnPaint(PaintEventArgs pevent)
        {
            Graphics g = pevent.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            Color surface = Parent != null ? Parent.BackColor : JadePalette.Card;
            using (SolidBrush sb = new SolidBrush(surface)) g.FillRectangle(sb, ClientRectangle);

            RectangleF rect = new RectangleF(0.5f, 0.5f, Width - 1f, Height - 1f);
            float radius = (Height - 1f) / 2f;
            Color fill, border, text, dot;
            if (Checked)
            {
                fill = JadePalette.AccentSoft; border = JadePalette.Accent; text = Color.FromArgb(228, 255, 250); dot = JadePalette.AccentBright;
                if (hover) { fill = Color.FromArgb(24, 74, 70); border = JadePalette.AccentBright; }
            }
            else
            {
                fill = Color.FromArgb(13, 27, 33); border = JadePalette.CardBorderHi; text = JadePalette.InkDim; dot = Color.FromArgb(52, 82, 90);
                if (hover) { fill = Color.FromArgb(18, 37, 44); border = JadePalette.Accent; text = JadePalette.Ink; dot = JadePalette.Accent; }
            }
            if (!Enabled)
            {
                if (Checked)
                {
                    fill = Color.FromArgb(16, 40, 40); border = Color.FromArgb(29, 82, 78); text = Color.FromArgb(112, 153, 148); dot = Color.FromArgb(75, 124, 118);
                }
                else
                {
                    fill = Color.FromArgb(12, 25, 30); border = Color.FromArgb(27, 46, 53); text = Color.FromArgb(99, 122, 129); dot = Color.FromArgb(46, 69, 76);
                }
            }

            using (GraphicsPath path = JadeDraw.RoundRect(rect, radius))
            {
                using (SolidBrush b = new SolidBrush(fill)) g.FillPath(b, path);
                using (Pen p = new Pen(border, Checked ? 1.3f : 1f)) g.DrawPath(p, path);
            }
            using (SolidBrush db = new SolidBrush(dot))
                g.FillEllipse(db, horizontalPad, (Height - 6f) / 2f, 6f, 6f);

            Rectangle textRect = new Rectangle(horizontalPad + 6 + 7, 0, Width - horizontalPad - 13 - horizontalPad, Height);
            TextRenderer.DrawText(g, Text ?? "", Font, textRect, text,
                TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine |
                TextFormatFlags.NoPrefix | TextFormatFlags.NoPadding | TextFormatFlags.EndEllipsis);
            if (Focused && ShowFocusCues && Enabled)
            {
                Rectangle fr = new Rectangle(3, 3, Width - 6, Height - 6);
                using (Pen fp = new Pen(Color.FromArgb(80, JadePalette.AccentBright), 1f))
                    using (GraphicsPath pth = JadeDraw.RoundRect(fr, Math.Max(3f, radius - 3f)))
                        g.DrawPath(fp, pth);
            }
        }
    }

    internal class JadeCheckBox : CheckBox
    {
        private bool hover;
        private bool autoWidth;

        public JadeCheckBox()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
            UseMnemonic = false;
            AutoSize = false;
            Height = 28;
            Font = JadeFonts.Get(9f);
            ForeColor = JadePalette.Ink;
            BackColor = JadePalette.Card;
            Cursor = Cursors.Hand;
            Margin = new Padding(0);
            TabStop = true;
        }

        public bool AutoWidth
        {
            get { return autoWidth; }
            set { autoWidth = value; UpdateAutoWidth(); Invalidate(); }
        }

        private void UpdateAutoWidth()
        {
            if (!autoWidth) return;
            Size sz = TextRenderer.MeasureText(Text ?? "", Font, new Size(int.MaxValue, int.MaxValue),
                TextFormatFlags.NoPadding | TextFormatFlags.SingleLine | TextFormatFlags.NoPrefix);
            int w = 28 + sz.Width + 4;
            if (Width != w) Width = w;
        }

        protected override void OnTextChanged(EventArgs e)
        {
            UpdateAutoWidth();
            Invalidate();
            base.OnTextChanged(e);
            if (autoWidth && Parent != null) Parent.PerformLayout();
        }
        protected override void OnFontChanged(EventArgs e) { UpdateAutoWidth(); base.OnFontChanged(e); }
        protected override void OnMouseEnter(EventArgs e) { hover = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hover = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnCheckedChanged(EventArgs e) { Invalidate(); base.OnCheckedChanged(e); }
        protected override void OnEnabledChanged(EventArgs e) { Invalidate(); base.OnEnabledChanged(e); }
        protected override void OnGotFocus(EventArgs e) { Invalidate(); base.OnGotFocus(e); }
        protected override void OnLostFocus(EventArgs e) { Invalidate(); base.OnLostFocus(e); }
        protected override void OnKeyUp(KeyEventArgs e) { Invalidate(); base.OnKeyUp(e); }

        protected override void OnPaint(PaintEventArgs pevent)
        {
            Graphics g = pevent.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            Color surface = Parent != null ? Parent.BackColor : JadePalette.Card;
            using (SolidBrush sb = new SolidBrush(surface)) g.FillRectangle(sb, ClientRectangle);

            RectangleF box = new RectangleF(1f, (Height - 18f) / 2f, 18f, 18f);
            Color fill, border, text, mark;
            if (Checked)
            {
                fill = JadePalette.AccentFill; border = JadePalette.AccentBright; mark = Color.FromArgb(246, 255, 253);
                if (hover) fill = JadePalette.AccentFillHover;
                text = JadePalette.Ink;
            }
            else
            {
                fill = JadePalette.Field; border = hover ? JadePalette.Accent : Color.FromArgb(47, 82, 90); mark = JadePalette.Ink; text = JadePalette.InkSoft;
                if (hover) fill = Color.FromArgb(14, 32, 38);
            }
            if (!Enabled)
            {
                fill = Checked ? Color.FromArgb(22, 74, 70) : JadePalette.FieldDisabled;
                border = Checked ? Color.FromArgb(36, 100, 94) : Color.FromArgb(28, 46, 53);
                mark = Color.FromArgb(124, 158, 153);
                text = Color.FromArgb(103, 127, 134);
            }
            using (GraphicsPath path = JadeDraw.RoundRect(box, 5f))
            {
                using (SolidBrush b = new SolidBrush(fill)) g.FillPath(b, path);
                using (Pen p = new Pen(border, 1.15f)) g.DrawPath(p, path);
            }
            if (Checked)
            {
                using (Pen cp = new Pen(mark, 2.1f) { StartCap = LineCap.Round, EndCap = LineCap.Round, LineJoin = LineJoin.Round })
                {
                    g.DrawLines(cp, new PointF[]
                    {
                        new PointF(box.X + 4.1f, box.Y + 9.2f),
                        new PointF(box.X + 7.6f, box.Y + 12.6f),
                        new PointF(box.X + 13.7f, box.Y + 5.8f)
                    });
                }
            }
            Rectangle textRect = new Rectangle(28, 0, Math.Max(10, Width - 28), Height);
            TextRenderer.DrawText(g, Text ?? "", Font, textRect, text,
                TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.SingleLine |
                TextFormatFlags.NoPrefix | TextFormatFlags.NoPadding | TextFormatFlags.EndEllipsis);
            if (Focused && ShowFocusCues && Enabled)
            {
                using (Pen fp = new Pen(Color.FromArgb(90, JadePalette.AccentBright), 1f))
                    using (GraphicsPath pth = JadeDraw.RoundRect(new RectangleF(0.5f, 0.5f, Width - 1f, Height - 1f), 5f))
                        g.DrawPath(fp, pth);
            }
        }
    }

    /// <summary>
    /// Rounded dark input shell around an ordinary TextBox. The original
    /// TextBox fields stay real TextBox instances so every existing handler,
    /// data binding and TextChanged/KeyPress behaviour keeps working.
    /// </summary>
    internal class JadeField : Panel
    {
        private readonly TextBox box;
        private bool hover;

        public JadeField(TextBox inner)
        {
            box = inner;
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
            BackColor = JadePalette.Card;
            TabStop = false;
            Cursor = Cursors.IBeam;
            Margin = new Padding(0);
            Height = 34;

            box.BorderStyle = BorderStyle.None;
            box.BackColor = JadePalette.Field;
            box.ForeColor = JadePalette.Ink;
            box.Font = JadeFonts.Get(9f);
            box.TabStop = true;
            box.Enter += delegate { Invalidate(); };
            box.Leave += delegate { Invalidate(); };
            box.EnabledChanged += delegate { Invalidate(); };
            box.MouseEnter += delegate { hover = true; Invalidate(); };
            box.MouseLeave += delegate { hover = false; Invalidate(); };
            Controls.Add(box);
        }

        public TextBox Box { get { return box; } }

        protected override void OnResize(EventArgs eventargs)
        {
            base.OnResize(eventargs);
            LayoutBox();
        }

        private void LayoutBox()
        {
            int ph = Math.Max(16, box.PreferredHeight);
            box.SetBounds(11, Math.Max(0, (Height - ph) / 2), Math.Max(8, Width - 22), ph);
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            LayoutBox();
        }

        protected override void OnMouseEnter(EventArgs e) { hover = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hover = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnMouseDown(MouseEventArgs e)
        {
            base.OnMouseDown(e);
            if (box.CanFocus) box.Focus();
        }
        protected override void OnEnabledChanged(EventArgs e) { Invalidate(); base.OnEnabledChanged(e); }

        protected override void OnPaint(PaintEventArgs pevent)
        {
            Graphics g = pevent.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            using (SolidBrush sb = new SolidBrush(BackColor)) g.FillRectangle(sb, ClientRectangle);
            RectangleF rect = new RectangleF(0.5f, 0.5f, Width - 1f, Height - 1f);
            bool focused = box.Focused;
            bool enabled = box.Enabled;
            Color fill = enabled ? JadePalette.Field : JadePalette.FieldDisabled;
            Color border = !enabled ? Color.FromArgb(26, 43, 50)
                : (focused ? JadePalette.Accent : (hover ? Color.FromArgb(61, 112, 119) : JadePalette.FieldBorder));
            using (GraphicsPath path = JadeDraw.RoundRect(rect, 9f))
            {
                using (SolidBrush b = new SolidBrush(fill)) g.FillPath(b, path);
                using (Pen p = new Pen(border, focused ? 1.4f : 1f)) g.DrawPath(p, path);
            }
        }
    }

    internal class JadeCard : Panel
    {
        private string title = "";

        public JadeCard()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
            BackColor = JadePalette.Card;
            Margin = new Padding(0);
            Padding = new Padding(0);
        }

        public string Title
        {
            get { return title; }
            set { title = value ?? ""; Invalidate(); }
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            Color outer = Parent != null ? Parent.BackColor : JadePalette.Bg;
            using (SolidBrush b = new SolidBrush(outer)) g.FillRectangle(b, ClientRectangle);

            RectangleF r = new RectangleF(0.5f, 0.5f, Width - 1f, Height - 1f);
            using (GraphicsPath path = JadeDraw.RoundRect(r, 13f))
            {
                using (SolidBrush b = new SolidBrush(JadePalette.Card)) g.FillPath(b, path);
                using (Pen p = new Pen(JadePalette.CardBorder, 1f)) g.DrawPath(p, path);
            }
            // subtle top sheen
            using (LinearGradientBrush sheen = new LinearGradientBrush(new RectangleF(14, 1, Width - 28, 24), Color.FromArgb(26, 70, 78), Color.FromArgb(0, 70, 78), LinearGradientMode.Vertical))
            using (Pen sp = new Pen(sheen, 1f))
            {
                sp.StartCap = LineCap.Round; sp.EndCap = LineCap.Round;
                g.DrawLine(sp, 16f, 1.5f, Width - 16f, 1.5f);
            }

            if (!string.IsNullOrEmpty(title))
            {
                using (GraphicsPath bar = JadeDraw.RoundRect(new RectangleF(17f, 15f, 3f, 14f), 1.5f))
                using (SolidBrush b = new SolidBrush(JadePalette.Accent))
                    g.FillPath(b, bar);
                TextRenderer.DrawText(g, title, JadeFonts.Get(10f, FontStyle.Bold),
                    new Rectangle(28, 9, Math.Max(10, Width - 46), 26), JadePalette.Ink,
                    TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix |
                    TextFormatFlags.SingleLine | TextFormatFlags.EndEllipsis);
            }
        }
    }

    internal class JadeInset : Panel
    {
        public JadeInset()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
            BackColor = JadePalette.Note;
            Margin = new Padding(0);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            Color outer = Parent != null ? Parent.BackColor : JadePalette.Card;
            using (SolidBrush b = new SolidBrush(outer)) g.FillRectangle(b, ClientRectangle);
            RectangleF r = new RectangleF(0.5f, 0.5f, Width - 1f, Height - 1f);
            using (GraphicsPath path = JadeDraw.RoundRect(r, 10f))
            {
                using (SolidBrush b = new SolidBrush(JadePalette.Note)) g.FillPath(b, path);
                using (Pen p = new Pen(JadePalette.NoteBorder, 1f)) g.DrawPath(p, path);
            }
            using (GraphicsPath bar = JadeDraw.RoundRect(new RectangleF(10f, 14f, 3f, Height - 28f), 1.5f))
            using (SolidBrush b = new SolidBrush(Color.FromArgb(96, JadePalette.Accent)))
                g.FillPath(b, bar);
        }
    }

    internal class JadeHeader : Panel
    {
        private string title = "";
        private string subtitle = "";
        private string overline = "LIZZIEYZY  ·  STUDIO";
        private Form boundForm;
        private bool compact;

        public JadeHeader()
        {
            SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint |
                     ControlStyles.OptimizedDoubleBuffer | ControlStyles.ResizeRedraw, true);
            BackColor = JadePalette.Header;
            Margin = new Padding(0);
        }

        public string Title
        {
            get { return title; }
            set { title = value ?? ""; Invalidate(); }
        }

        public string Subtitle
        {
            get { return subtitle; }
            set { subtitle = value ?? ""; Invalidate(); }
        }

        public string Overline
        {
            get { return overline; }
            set { overline = value ?? ""; Invalidate(); }
        }

        public bool Compact
        {
            get { return compact; }
            set { compact = value; Invalidate(); }
        }

        public void BindToForm(Form form)
        {
            if (boundForm != null) boundForm.TextChanged -= BoundFormTextChanged;
            boundForm = form;
            if (form != null)
            {
                form.TextChanged += BoundFormTextChanged;
                Title = form.Text;
            }
        }

        private void BoundFormTextChanged(object sender, EventArgs e)
        {
            if (boundForm != null) Title = boundForm.Text;
        }

        protected override void OnMouseDown(MouseEventArgs e)
        {
            base.OnMouseDown(e);
            if (boundForm != null) JadeChrome.DragForm(boundForm);
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.TextRenderingHint = TextRenderingHint.ClearTypeGridFit;

            using (SolidBrush b = new SolidBrush(JadePalette.Header)) g.FillRectangle(b, ClientRectangle);

            // top accent rule, fading out to the right
            using (LinearGradientBrush lg = new LinearGradientBrush(new RectangleF(0, 0, Math.Max(1, Width), 3),
                JadePalette.Accent, Color.FromArgb(0, JadePalette.Accent), LinearGradientMode.Horizontal))
                g.FillRectangle(lg, 0, 0, Width, 2);
            // bottom border
            using (Pen p = new Pen(JadePalette.HeaderLine, 1f)) g.DrawLine(p, 0, Height - 1, Width, Height - 1);

            // soft jade glow behind the brand tile
            using (GraphicsPath glow = new GraphicsPath())
            {
                glow.AddEllipse(6, Height / 2 - 42, 92, 84);
                using (PathGradientBrush pgb = new PathGradientBrush(glow))
                {
                    pgb.CenterColor = Color.FromArgb(50, JadePalette.Accent);
                    pgb.SurroundColors = new Color[] { Color.FromArgb(0, JadePalette.Accent) };
                    g.FillPath(pgb, glow);
                }
            }

            int tile = compact ? 34 : 44;
            int tx = 22;
            int ty = (Height - tile) / 2;
            RectangleF tileRect = new RectangleF(tx, ty, tile, tile);
            using (GraphicsPath tp = JadeDraw.RoundRect(tileRect, compact ? 10f : 12f))
            {
                using (LinearGradientBrush gb = new LinearGradientBrush(tileRect,
                    Color.FromArgb(58, 209, 190), Color.FromArgb(14, 111, 104), 60f))
                    g.FillPath(gb, tp);
                using (Pen hp = new Pen(Color.FromArgb(70, 255, 255, 255), 1f)) g.DrawPath(hp, tp);
            }
            // Go board mark inside the tile
            float bx = tx + tile * 0.22f;
            float by = ty + tile * 0.22f;
            float bs = tile * 0.56f;
            using (Pen gridPen = new Pen(Color.FromArgb(150, 4, 40, 38), Math.Max(1f, tile / 30f)))
            {
                for (int i = 0; i < 3; i++)
                {
                    float off = i * bs / 2f;
                    g.DrawLine(gridPen, bx + off, by, bx + off, by + bs);
                    g.DrawLine(gridPen, bx, by + off, bx + bs, by + off);
                }
            }
            float stoneR = Math.Max(2.6f, tile * 0.085f);
            using (SolidBrush blackStone = new SolidBrush(Color.FromArgb(8, 32, 34)))
                g.FillEllipse(blackStone, bx + bs * 0.5f - stoneR, by + bs * 0.5f - stoneR, stoneR * 2, stoneR * 2);
            using (SolidBrush whiteStone = new SolidBrush(Color.FromArgb(242, 252, 250)))
                g.FillEllipse(whiteStone, bx + bs - stoneR, by + bs - stoneR, stoneR * 2, stoneR * 2);

            int textX = tx + tile + 14;
            int rightReserve = compact ? 20 : 190;
            int textWidth = Math.Max(50, Width - textX - rightReserve);

            if (compact)
            {
                TextRenderer.DrawText(g, overline, JadeFonts.Get(7.6f, FontStyle.Bold),
                    new Rectangle(textX, 8, textWidth, 16), Color.FromArgb(110, 206, 195),
                    TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix | TextFormatFlags.SingleLine);
                TextRenderer.DrawText(g, title, JadeFonts.Get(13.5f, FontStyle.Bold),
                    new Rectangle(textX, 24, textWidth, 30), Color.FromArgb(242, 251, 250),
                    TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix | TextFormatFlags.SingleLine | TextFormatFlags.EndEllipsis);
            }
            else
            {
                TextRenderer.DrawText(g, overline, JadeFonts.Get(8f, FontStyle.Bold),
                    new Rectangle(textX, 10, textWidth, 16), Color.FromArgb(110, 206, 195),
                    TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix | TextFormatFlags.SingleLine);
                TextRenderer.DrawText(g, title, JadeFonts.Get(16.5f, FontStyle.Bold),
                    new Rectangle(textX, 25, textWidth, 32), Color.FromArgb(242, 251, 250),
                    TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix | TextFormatFlags.SingleLine | TextFormatFlags.EndEllipsis);
                if (!string.IsNullOrEmpty(subtitle))
                {
                    TextRenderer.DrawText(g, subtitle, JadeFonts.Get(8.4f),
                        new Rectangle(textX, 56, textWidth, 18), Color.FromArgb(142, 173, 178),
                        TextFormatFlags.Left | TextFormatFlags.VerticalCenter | TextFormatFlags.NoPrefix | TextFormatFlags.SingleLine | TextFormatFlags.EndEllipsis);
                }
            }
        }
    }

    internal static class JadeChrome
    {
        [DllImport("user32.dll")]
        private static extern bool ReleaseCapture();
        [DllImport("user32.dll")]
        private static extern IntPtr SendMessage(IntPtr hWnd, int msg, int wParam, int lParam);
        [DllImport("dwmapi.dll")]
        private static extern int DwmSetWindowAttribute(IntPtr hwnd, int attr, ref int value, int size);

        public static void DragForm(Form form)
        {
            if (form == null || !form.IsHandleCreated) return;
            try
            {
                ReleaseCapture();
                SendMessage(form.Handle, 0xA1, 0x2, 0);
            }
            catch { }
        }

        public static void EnableDarkTitleBar(Form form)
        {
            if (form == null || !form.IsHandleCreated) return;
            try
            {
                int on = 1;
                int hr = DwmSetWindowAttribute(form.Handle, 20, ref on, 4);
                if (hr != 0) DwmSetWindowAttribute(form.Handle, 19, ref on, 4);
                int caption = JadeDraw.ToColorRef(JadePalette.Header);
                int text = JadeDraw.ToColorRef(Color.FromArgb(242, 251, 250));
                int border = JadeDraw.ToColorRef(JadePalette.HeaderLine);
                DwmSetWindowAttribute(form.Handle, 35, ref caption, 4);
                DwmSetWindowAttribute(form.Handle, 36, ref text, 4);
                DwmSetWindowAttribute(form.Handle, 34, ref border, 4);
            }
            catch { }
        }
    }

    internal static class JadeTheme
    {
        private static Icon appIcon;

        public static Icon AppIcon
        {
            get
            {
                if (appIcon == null)
                {
                    try { appIcon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); }
                    catch { }
                    if (appIcon == null) appIcon = SystemIcons.Application;
                }
                return appIcon;
            }
        }

        /// <summary>Hooks common chrome (icon + dark title bar) once per form.</summary>
        public static void PrepareForm(Form form)
        {
            if (form == null) return;
            try
            {
                form.Icon = AppIcon;
                form.HandleCreated += delegate { JadeChrome.EnableDarkTitleBar(form); };
                form.Shown += delegate { JadeChrome.EnableDarkTitleBar(form); };
            }
            catch { }
        }
    }
}
