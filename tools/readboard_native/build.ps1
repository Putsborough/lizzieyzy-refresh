#requires -Version 5.1
<#
.SYNOPSIS
  Reproducible build for the Jade / Studio UI refresh of the native readboard.exe.

.DESCRIPTION
  The upstream project is a .NET Framework 4.0 WinForms x86 executable.  This
  machine has the .NET Framework 4.x runtime / reference assemblies but no
  .NET SDK, and MSBuild 4.0's bundled C# 4 compiler cannot parse the C# 7 code
  in Form1.cs.  We therefore invoke a vendored Roslyn C# compiler
  (Microsoft.Net.Compilers.Toolset 5.13.0, csc.dll) through the installed
  dotnet runtime.  No build step requires the network.

  Outputs: <OutputDir>\readboard.exe plus the four language files.
  The readboard.exe.manifest / readme*.rtf / OpenCvSharp native dlls already
  live in the installed readboard folder and are not rebuilt here.

.EXAMPLE
  pwsh tools/readboard_native/build.ps1
  pwsh tools/readboard_native/build.ps1 -OutputDir E:\code\_run\readboard-new
#>
[CmdletBinding()]
param(
    [string]$OutputDir = "",
    [string]$DotnetExe = ""
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$src = Join-Path $root "src"
$lib = Join-Path $root "lib"
$csc = Join-Path $root "tools\roslyn\csc.dll"
$fw = Join-Path $env:WINDIR "Microsoft.NET\Framework\v4.0.30319"
if (-not (Test-Path -LiteralPath (Join-Path $fw "mscorlib.dll"))) {
    throw "x86 .NET Framework v4.0 reference assemblies not found at $fw"
}
if (-not (Test-Path -LiteralPath $csc)) { throw "Vendored Roslyn compiler missing: $csc" }
if (-not $DotnetExe) {
    $cmd = Get-Command dotnet -ErrorAction SilentlyContinue
    if ($cmd) { $DotnetExe = $cmd.Source }
    elseif (Test-Path "C:\Program Files\dotnet\dotnet.exe") { $DotnetExe = "C:\Program Files\dotnet\dotnet.exe" }
}
if (-not $DotnetExe -or -not (Test-Path -LiteralPath $DotnetExe)) {
    throw "dotnet runtime not found. Pass -DotnetExe <path to dotnet.exe>."
}
if (-not $OutputDir) { $OutputDir = Join-Path $root "dist" }
$OutputDir = [System.IO.Path]::GetFullPath($OutputDir)
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

$sources = @(
    "Program.cs",
    "Form1.cs", "Form1.Designer.cs",
    "Form2.cs", "Form2.designer.cs",
    "Form4.cs", "Form4.Designer.cs",
    "Form5.cs", "Form5.Designer.cs",
    "Form7.cs", "Form7.Designer.cs",
    "JadeUI.cs", "MainForm.Jade.cs", "SettingsForm.Jade.cs",
    "StubLw.cs",
    "Properties\AssemblyInfo.cs"
)
foreach ($s in $sources) {
    if (-not (Test-Path -LiteralPath (Join-Path $src $s))) { throw "Missing source: $s" }
}

$frameworkRefs = @(
    "mscorlib.dll", "System.dll", "System.Core.dll", "System.Windows.Forms.dll",
    "System.Drawing.dll", "System.Xml.dll", "System.Xml.Linq.dll",
    "System.Data.dll", "System.Data.DataSetExtensions.dll",
    "Microsoft.CSharp.dll", "System.Deployment.dll"
)
$managedRefs = @(
    "OpenCvSharp.dll", "OpenCvSharp.Blob.dll", "OpenCvSharp.Extensions.dll",
    "OpenCvSharp.UserInterface.dll", "MouseKeyboardActivityMonitor.dll"
)

$exe = Join-Path $OutputDir "readboard.exe"
if (Test-Path -LiteralPath $exe) { Remove-Item -LiteralPath $exe -Force }

$args = New-Object System.Collections.Generic.List[string]
$args.Add($csc)
$args.Add("/nologo")
$args.Add("/nostdlib+")
$args.Add("/target:winexe")
$args.Add("/platform:x86")
$args.Add("/optimize+")
$args.Add("/deterministic+")
$args.Add("/warn:4")
$args.Add("/win32icon:" + (Join-Path $src "lizziey.ico"))
$args.Add("/win32manifest:" + (Join-Path $src "Properties\app.manifest"))
$args.Add("/out:" + $exe)
foreach ($r in $frameworkRefs) { $args.Add("/r:" + (Join-Path $fw $r)) }
foreach ($r in $managedRefs) {
    $path = Join-Path $lib $r
    if (-not (Test-Path -LiteralPath $path)) { throw "Missing managed reference: $path" }
    $args.Add("/r:" + $path)
}
foreach ($s in $sources) { $args.Add((Join-Path $src $s)) }

& $DotnetExe @args
if ($LASTEXITCODE -ne 0) { throw "csc failed with exit code $LASTEXITCODE" }
if (-not (Test-Path -LiteralPath $exe)) { throw "Build produced no readboard.exe" }

foreach ($lang in @("cn", "en", "jp", "kr")) {
    Copy-Item -LiteralPath (Join-Path $src "language_$lang.txt") -Destination (Join-Path $OutputDir "language_$lang.txt") -Force
}

$info = Get-Item -LiteralPath $exe
$hash = (Get-FileHash -LiteralPath $exe -Algorithm SHA256).Hash
Write-Output ("Built {0}" -f $exe)
Write-Output ("  size:   {0:N0} bytes" -f $info.Length)
Write-Output ("  sha256: {0}" -f $hash)
Write-Output ("  langs:  {0}" -f ((@("cn", "en", "jp", "kr") | ForEach-Object { "language_$_.txt" }) -join ", "))
