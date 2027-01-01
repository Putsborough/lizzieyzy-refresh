#requires -Version 5.1
<#
.SYNOPSIS
  Launches readboard.exe exactly like Lizzie does (TCP mode), speaks the
  readboard<->Lizzie line protocol, opens its dialogs and captures screenshots.

.DESCRIPTION
  The installed readboard manifest requires elevation, so the helper uses
  Start-Process -Verb RunAs. The harness lives in a non-elevated process and
  owns the loopback TCP listener; the readboard process connects to it.

  This is a verification utility only. It never modifies the installed files.

.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tests\ui-harness.ps1 `
    -Exe ..\dist\readboard.exe -WorkDir E:\code\_run\new-run -Language cn `
    -Mode all -ShotPrefix E:\code\_run\shots\readboard-cn
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$Exe,
    [Parameter(Mandatory = $true)][string]$WorkDir,
    [int]$Port = 47911,
    [ValidateSet("cn", "en", "jp", "kr")][string]$Language = "cn",
    [ValidateSet("main", "settings", "tips", "all")][string]$Mode = "main",
    [string]$ShotPrefix = "",
    [int]$MoveX = 90,
    [int]$MoveY = 60,
    [string]$LogPath = "",
    [string]$ClickKeys = "",
    [ValidateSet("close", "cancel", "confirm")][string]$SettingsAction = "close",
    [switch]$KeepOpen
)

$ErrorActionPreference = "Stop"
if ($LogPath) {
    $logDir = Split-Path -Parent $LogPath
    if ($logDir -and -not (Test-Path -LiteralPath $logDir)) { New-Item -ItemType Directory -Force -Path $logDir | Out-Null }
    Start-Transcript -Path $LogPath -Force | Out-Null
}
Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.Windows.Forms

Add-Type @"
using System;
using System.Text;
using System.Drawing;
using System.Runtime.InteropServices;
public static class RbNative
{
    public delegate bool EnumProc(IntPtr hWnd, IntPtr lParam);
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int Left, Top, Right, Bottom; }
    [DllImport("user32.dll")] public static extern bool EnumWindows(EnumProc cb, IntPtr lParam);
    [DllImport("user32.dll")] public static extern bool EnumChildWindows(IntPtr parent, EnumProc cb, IntPtr lParam);
    [DllImport("user32.dll", CharSet = CharSet.Unicode)] public static extern int GetWindowText(IntPtr hWnd, StringBuilder sb, int max);
    [DllImport("user32.dll", CharSet = CharSet.Unicode)] public static extern int GetClassName(IntPtr hWnd, StringBuilder sb, int max);
    [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr hWnd);
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr hWnd, out RECT rect);
    [DllImport("user32.dll")] public static extern bool SetWindowPos(IntPtr hWnd, IntPtr after, int x, int y, int cx, int cy, uint flags);
    [DllImport("user32.dll")] public static extern IntPtr SendMessage(IntPtr hWnd, int msg, IntPtr wParam, IntPtr lParam);
    [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr hWnd, int msg, IntPtr wParam, IntPtr lParam);
    [DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr hWnd, out uint pid);
    [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);

    public static string Text(IntPtr h)
    {
        StringBuilder sb = new StringBuilder(1024);
        GetWindowText(h, sb, sb.Capacity);
        return sb.ToString();
    }
    public static bool IsOfProcess(IntPtr h, uint pid)
    {
        uint p; GetWindowThreadProcessId(h, out p); return p == pid;
    }
}
"@

function Get-TopWindows([uint32]$ProcessId) {
    $list = New-Object System.Collections.ArrayList
    $cb = [RbNative+EnumProc]{
        param($h, $l)
        if ([RbNative]::IsOfProcess($h, [uint32]$ProcessId) -and [RbNative]::IsWindowVisible($h)) {
            $t = [RbNative]::Text($h)
            $r = New-Object RbNative+RECT
            [RbNative]::GetWindowRect($h, [ref]$r) | Out-Null
            [void]$list.Add([pscustomobject]@{ Handle = $h; Title = $t; Left = $r.Left; Top = $r.Top; Width = ($r.Right - $r.Left); Height = ($r.Bottom - $r.Top) })
        }
        return $true
    }
    [RbNative]::EnumWindows($cb, [IntPtr]::Zero) | Out-Null
    return $list
}

function Get-ChildWindows([IntPtr]$Parent) {
    $list = New-Object System.Collections.ArrayList
    $cb = [RbNative+EnumProc]{
        param($h, $l)
        [void]$list.Add([pscustomobject]@{ Handle = $h; Text = [RbNative]::Text($h) })
        return $true
    }
    [RbNative]::EnumChildWindows($Parent, $cb, [IntPtr]::Zero) | Out-Null
    return $list
}

function Click-ChildByText([IntPtr]$Parent, [string]$Text) {
    $c = Get-ChildWindows $Parent | Where-Object { $_.Text -eq $Text } | Select-Object -First 1
    if (-not $c) {
        $all = (Get-ChildWindows $Parent | Where-Object { $_.Text } | ForEach-Object { $_.Text }) -join " | "
        throw "Child control '$Text' not found. Candidates: $all"
    }
    [RbNative]::PostMessage($c.Handle, 0x00F5, [IntPtr]::Zero, [IntPtr]::Zero) | Out-Null   # BM_CLICK
    return $c.Handle
}

function Save-WindowShot([IntPtr]$Hwnd, [string]$Path) {
    $r = New-Object RbNative+RECT
    [RbNative]::GetWindowRect($Hwnd, [ref]$r) | Out-Null
    $w = $r.Right - $r.Left; $h = $r.Bottom - $r.Top
    $bmp = New-Object System.Drawing.Bitmap $w, $h
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    try { $g.CopyFromScreen($r.Left, $r.Top, 0, 0, (New-Object System.Drawing.Size $w, $h)) }
    finally { $g.Dispose() }
    $dir = Split-Path -Parent $Path
    if ($dir -and -not (Test-Path -LiteralPath $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
    $bmp.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    return [pscustomobject]@{ Path = $Path; Width = $w; Height = $h; X = $r.Left; Y = $r.Top }
}

if (-not (Test-Path -LiteralPath $Exe)) { throw "Exe not found: $Exe" }
if (-not (Test-Path -LiteralPath $WorkDir)) { throw "WorkDir not found: $WorkDir" }
if (-not $ShotPrefix) { $ShotPrefix = Join-Path $WorkDir "shots\readboard-$Language" }
$Exe = (Resolve-Path -LiteralPath $Exe).Path
$WorkDir = (Resolve-Path -LiteralPath $WorkDir).Path

# Stop any stale readboard so window lookup cannot pick the wrong process.
Get-Process -Name readboard -ErrorAction SilentlyContinue | ForEach-Object { try { $_.Kill() } catch { } }
Start-Sleep -Milliseconds 300

$listener = New-Object System.Net.Sockets.TcpListener([System.Net.IPAddress]::Loopback, $Port)
$listener.Start()
$proc = $null
try {
    $proc = Start-Process -FilePath $Exe -ArgumentList @('yzy', '" "', '" "', '" "', '1', $Language, "$Port") -WorkingDirectory $WorkDir -Verb RunAs -PassThru
    Write-Output ("[harness] started pid={0}" -f $proc.Id)

    $accept = $listener.AcceptTcpClientAsync()
    if (-not $accept.Wait(20000)) { throw "readboard did not connect to the harness socket" }
    $client = $accept.Result
    $stream = $client.GetStream()
    $stream.ReadTimeout = 350
    Start-Sleep -Milliseconds 1200

    function Read-Available([int]$Rounds = 3) {
        $sb = New-Object System.Text.StringBuilder
        for ($i = 0; $i -lt $Rounds; $i++) {
            $buf = New-Object byte[] 8192
            try { $n = $stream.Read($buf, 0, $buf.Length); if ($n -gt 0) { [void]$sb.Append([System.Text.Encoding]::UTF8.GetString($buf, 0, $n)) } }
            catch { }
            Start-Sleep -Milliseconds 160
        }
        return $sb.ToString().Trim()
    }
    $initial = Read-Available 2
    Write-Output ("[protocol] initial: {0}" -f ($initial -replace "`r`n", " | "))

    # Wait for main window
    $hwnd = [IntPtr]::Zero
    for ($i = 0; $i -lt 60; $i++) {
        $wins = Get-TopWindows ([uint32]$proc.Id) | Where-Object { $_.Title -ne "" -and $_.Width -gt 300 }
        $m = $wins | Sort-Object Width -Descending | Select-Object -First 1
        if ($m) { $hwnd = $m.Handle; break }
        Start-Sleep -Milliseconds 200
    }
    if ($hwnd -eq [IntPtr]::Zero) { throw "main window not found" }
    Start-Sleep -Milliseconds 400
    [RbNative]::SetWindowPos($hwnd, [IntPtr]::Zero, $MoveX, $MoveY, 0, 0, 0x0001 -bor 0x0004 -bor 0x0010) | Out-Null
    [RbNative]::SetForegroundWindow($hwnd) | Out-Null
    Start-Sleep -Milliseconds 450
    $mainWin = Get-TopWindows ([uint32]$proc.Id) | Where-Object { $_.Handle -eq $hwnd } | Select-Object -First 1
    Write-Output ("[harness] main window title=[{0}] size={1}x{2}" -f $mainWin.Title, $mainWin.Width, $mainWin.Height)

    if ($Mode -in @("main", "all")) {
        $s = Save-WindowShot $hwnd "$ShotPrefix-main.png"
        Write-Output ("[shot] {0} ({1}x{2} at {3},{4})" -f $s.Path, $s.Width, $s.Height, $s.X, $s.Y)
    }

    if ($ClickKeys) {
        $labels = @{
            "exchange" = @{ cn = "交换顺序"; en = "Exchange"; jp = "交換"; kr = "순서 바꿈(패스)" }[$Language]
            "clear"    = @{ cn = "清空棋盘"; en = "ClearBoard"; jp = "碁盤をクリア"; kr = "바둑판초기화" }[$Language]
            "ponder"   = @{ cn = "分析/停止"; en = "Ponder/off"; jp = "分析切替"; kr = "생각 켜기/끄기" }[$Language]
            "autoplay" = @{ cn = "自动落子"; en = "AutoPlay"; jp = "自動再生"; kr = "자동 착수" }[$Language]
            "bothsync" = @{ cn = "双向同步"; en = "BothSync"; jp = "双方向同期"; kr = "양방향 연결" }[$Language]
            "fox"      = @{ cn = "野狐"; en = "FoxWQ"; jp = "野狐"; kr = "한큐" }[$Language]
            "tygem"    = @{ cn = "弈城"; en = "Tygem"; jp = "タイゼム"; kr = "타이젬" }[$Language]
            "sina"     = @{ cn = "新浪"; en = "Sina"; jp = "新浪"; kr = "오로" }[$Language]
            "custom"   = @{ cn = "自定义"; en = "Custom"; jp = "カスタム"; kr = "사용자 지정" }[$Language]
            "13x13"    = "13×13"
            "9x9"      = "9×9"
            "19x19"    = "19×19"
            "showinboard" = @{ cn = "原棋盘上显示选点"; en = "DisplayOnOriginal"; jp = "候補手を表示"; kr = "원본바둑판에 표시" }[$Language]
            "black"    = @{ cn = "执黑"; en = "PlayB"; jp = "黒を再生"; kr = "흑번" }[$Language]
            "white"    = @{ cn = "执白"; en = "PlayW"; jp = "白を再生"; kr = "백번" }[$Language]
        }
        foreach ($k in $ClickKeys.Split(",")) {
            $key = $k.Trim().ToLowerInvariant()
            if (-not $labels.ContainsKey($key) -or -not $labels[$key]) { throw "Unknown ClickKeys token: $key" }
            $label = $labels[$key]
            Click-ChildByText $hwnd $label | Out-Null
            Write-Output ("[click] {0} ({1})" -f $label, $key)
            Start-Sleep -Milliseconds 600
        }
        Start-Sleep -Milliseconds 300
        $s = Save-WindowShot $hwnd "$ShotPrefix-after-clicks.png"
        Write-Output ("[shot] {0} ({1}x{2})" -f $s.Path, $s.Width, $s.Height)
        $afterClicks = Read-Available 2
        if ($afterClicks) { Write-Output ("[protocol] after clicks: {0}" -f ($afterClicks -replace "`r`n", " | ")) }
    }

    if ($Mode -in @("settings", "all")) {
        $btnText = @{ cn = "参数设置"; en = "Settings"; jp = "設定"; kr = "설정" }[$Language]
        Click-ChildByText $hwnd $btnText | Out-Null
        Start-Sleep -Milliseconds 900
        $dlg = $null
        for ($i = 0; $i -lt 30; $i++) {
            $dlg = Get-TopWindows ([uint32]$proc.Id) | Where-Object { $_.Handle -ne $hwnd -and $_.Width -gt 300 -and $_.Height -gt 200 } | Select-Object -First 1
            if ($dlg) { break }
            Start-Sleep -Milliseconds 200
        }
        if (-not $dlg) { throw "settings window not found" }
        [RbNative]::SetWindowPos($dlg.Handle, [IntPtr]::Zero, $MoveX + 70, $MoveY + 20, 0, 0, 0x0001 -bor 0x0004 -bor 0x0010) | Out-Null
        [RbNative]::SetForegroundWindow($dlg.Handle) | Out-Null
        Start-Sleep -Milliseconds 500
        $dlg = Get-TopWindows ([uint32]$proc.Id) | Where-Object { $_.Handle -eq $dlg.Handle } | Select-Object -First 1
        $s = Save-WindowShot $dlg.Handle "$ShotPrefix-settings.png"
        Write-Output ("[shot] {0} ({1}x{2}) title=[{3}]" -f $s.Path, $s.Width, $s.Height, $dlg.Title)
        if ($SettingsAction -eq "cancel") {
            $t = @{ cn = "取消"; en = "Cancel"; jp = "取り消し"; kr = "취소" }[$Language]
            Click-ChildByText $dlg.Handle $t | Out-Null
            Write-Output ("[click] {0} (settings cancel)" -f $t)
        } elseif ($SettingsAction -eq "confirm") {
            $t = @{ cn = "确认"; en = "Confirm"; jp = "適用"; kr = "확인" }[$Language]
            Click-ChildByText $dlg.Handle $t | Out-Null
            Write-Output ("[click] {0} (settings confirm)" -f $t)
        } else {
            [RbNative]::PostMessage($dlg.Handle, 0x0010, [IntPtr]::Zero, [IntPtr]::Zero) | Out-Null   # WM_CLOSE
        }
        Start-Sleep -Milliseconds 700
        $still = Get-TopWindows ([uint32]$proc.Id) | Where-Object { $_.Handle -eq $dlg.Handle }
        Write-Output ("[harness] settings window after action: " + $(if ($still) { "STILL OPEN" } else { "closed" }))
    }

    if ($Mode -in @("tips", "all")) {
        $chkText = @{ cn = "原棋盘上显示选点"; en = "DisplayOnOriginal"; jp = "候補手を表示"; kr = "원본바둑판에 표시" }[$Language]
        Click-ChildByText $hwnd $chkText | Out-Null
        Start-Sleep -Milliseconds 1000
        $dlg = $null
        for ($i = 0; $i -lt 30; $i++) {
            $dlg = Get-TopWindows ([uint32]$proc.Id) | Where-Object { $_.Handle -ne $hwnd -and $_.Width -gt 300 -and $_.Height -gt 150 } | Select-Object -First 1
            if ($dlg) { break }
            Start-Sleep -Milliseconds 200
        }
        if ($dlg) {
            [RbNative]::SetWindowPos($dlg.Handle, [IntPtr]::Zero, $MoveX + 70, $MoveY + 80, 0, 0, 0x0001 -bor 0x0004 -bor 0x0010) | Out-Null
            [RbNative]::SetForegroundWindow($dlg.Handle) | Out-Null
            Start-Sleep -Milliseconds 500
            $dlg = Get-TopWindows ([uint32]$proc.Id) | Where-Object { $_.Handle -eq $dlg.Handle } | Select-Object -First 1
            $s = Save-WindowShot $dlg.Handle "$ShotPrefix-tips.png"
            Write-Output ("[shot] {0} ({1}x{2}) title=[{3}]" -f $s.Path, $s.Width, $s.Height, $dlg.Title)
            $okText = @{ cn = "确定"; en = "Confirm"; jp = "適用"; kr = "확인" }[$Language]
            try { Click-ChildByText $dlg.Handle $okText | Out-Null } catch { Write-Output ("[harness] tips ok button not found: " + $_.Exception.Message) }
            Start-Sleep -Milliseconds 500
        } else {
            Write-Output "[harness] TIPS DIALOG WAS NOT FOUND (does config_readboard.txt have showInBoardHint=1?)"
        }
    }

    # Protocol round-trip after UI interactions
    $msg = [System.Text.Encoding]::UTF8.GetBytes("version`n")
    $stream.Write($msg, 0, $msg.Length); $stream.Flush()
    Start-Sleep -Milliseconds 500
    $ver = Read-Available 2
    Write-Output ("[protocol] version reply: {0}" -f ($ver -replace "`r`n", " | "))

    if (-not $KeepOpen) {
        $msg = [System.Text.Encoding]::UTF8.GetBytes("quit`n")
        $stream.Write($msg, 0, $msg.Length); $stream.Flush()
        Start-Sleep -Milliseconds 1000
        $alive = Get-Process -Id $proc.Id -ErrorAction SilentlyContinue
        Write-Output ("[harness] after quit: process " + $(if ($alive) { "STILL RUNNING" } else { "exited" }))
    } else {
        Write-Output ("[harness] -KeepOpen: leaving pid {0} running" -f $proc.Id)
    }
}
finally {
    try { $listener.Stop() } catch { }
    if ($LogPath) { try { Stop-Transcript | Out-Null } catch { } }
}
