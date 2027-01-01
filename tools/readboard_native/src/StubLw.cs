// Compile-time stand-in for the optional "lw" (乐玩) COM automation typelib.
//
// The upstream source hard-disables canUseLW (Form1.cs: "canUseLW = false;// true;"),
// so every lw call site is unreachable at runtime. The original project embeds a
// COM interop type generated from lw.dll; this source tree ships without the COM
// typelib, so the same members are declared here with matching signatures. No
// behaviour changes: the members are never invoked by the hard-disabled paths.
namespace lw
{
    public class lwsoft
    {
        public int BindWindow(int hwnd, int display, int mouse, int keypad, int mode, int extra) { return 0; }
        public int MoveTo(int x, int y) { return 0; }
        public int LeftClick() { return 0; }
        public int UnBindWindow() { return 0; }
        public int ForceUnBindWindow(int hwnd) { return 0; }
    }
}
