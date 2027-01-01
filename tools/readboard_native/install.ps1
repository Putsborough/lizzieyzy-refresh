#requires -Version 5.1
<#
.SYNOPSIS
  Deploys the rebuilt Jade / Studio readboard.exe next to the existing
  installed readboard, after taking a timestamped backup.

.DESCRIPTION
  Only readboard.exe and the four language_*.txt files are replaced.  Config
  files, readme*.rtf, OpenCvSharp native libraries, MouseKeyboardActivityMonitor,
  readboard.bat, readboard.exe.manifest and the dll\x86 folder are left
  untouched.  The original files are copied to
  <BackupRoot>\installed-<timestamp>\ first.

.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File tools\readboard_native\install.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File tools\readboard_native\install.ps1 -Target E:\katago\readboard
#>
[CmdletBinding()]
param(
    [string]$Target = "E:\katago\readboard",
    [string]$BuildDir = "",
    [string]$BackupRoot = ""
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
if (-not $BuildDir) { $BuildDir = Join-Path $root "dist" }
if (-not $BackupRoot) { $BackupRoot = Join-Path $root "backup" }
$Target = [System.IO.Path]::GetFullPath($Target)
$BuildDir = [System.IO.Path]::GetFullPath($BuildDir)

if (-not (Test-Path -LiteralPath $Target)) { throw "Install target not found: $Target" }
$newExe = Join-Path $BuildDir "readboard.exe"
if (-not (Test-Path -LiteralPath $newExe)) { throw "Built exe not found: $newExe (run build.ps1 first)" }
$targetExe = Join-Path $Target "readboard.exe"
if (-not (Test-Path -LiteralPath $targetExe)) { throw "Installed readboard.exe not found in $Target" }
$running = Get-Process -Name readboard -ErrorAction SilentlyContinue
if ($running) { throw "readboard.exe is running. Close it (or let Lizzie shut it down) before installing." }

$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backup = Join-Path $BackupRoot ("installed-$stamp")
if (Test-Path -LiteralPath $backup) { $backup = $backup + "-" + (Get-Random) }
New-Item -ItemType Directory -Force -Path $backup | Out-Null

$files = @("readboard.exe", "readboard.exe.manifest", "config_readboard.txt", "config_readboard_others.txt",
           "language_cn.txt", "language_en.txt", "language_jp.txt", "language_kr.txt")
foreach ($f in $files) {
    $p = Join-Path $Target $f
    if (Test-Path -LiteralPath $p) { Copy-Item -LiteralPath $p -Destination (Join-Path $backup $f) -Force }
}
$oldHash = (Get-FileHash -LiteralPath $targetExe -Algorithm SHA256).Hash

Copy-Item -LiteralPath $newExe -Destination $targetExe -Force
foreach ($lang in @("cn", "en", "jp", "kr")) {
    $srcLang = Join-Path $BuildDir "language_$lang.txt"
    if (-not (Test-Path -LiteralPath $srcLang)) { throw "Missing built language file: $srcLang" }
    Copy-Item -LiteralPath $srcLang -Destination (Join-Path $Target "language_$lang.txt") -Force
}

$newHash = (Get-FileHash -LiteralPath $targetExe -Algorithm SHA256).Hash
Write-Output ("Backup:  {0}" -f $backup)
Write-Output ("Target:  {0}" -f $Target)
Write-Output ("Old exe: {0}" -f $oldHash)
Write-Output ("New exe: {0}" -f $newHash)
Write-Output ("Deployed readboard.exe + language_*.txt; configs and support files untouched.")
