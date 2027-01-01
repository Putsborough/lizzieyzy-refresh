param(
  [string]$JavaExe = "",
  [string]$PythonExe = "",
  [string]$BaseJar = "",
  [string]$AssetJar = ""
)

# Rebuilds the simplified Java readboard tool used by the "棋盘同步工具(简易版)" entry.
#
#   tools/readboard_java_src/boardsync/*.java   patched UI sources (ToolFrame, SettingsFrame,
#                                               BoardSyncTool, UiTheme)
#   tools/readboard_java_src/resources/l10n      board-sync resource bundles (original + new keys)
#   vendor/flatlaf-3.8.1.jar                     bundled controls theme (overlaid into the jar)
#   E:\code\_run\rb-original\...                 pristine 1.6.2 jar for a clean rebuild
#                                               (optional; pass -BaseJar)
#
# Output: src/main/resources/assets/readboard_java/readboard-1.6.2-shaded.jar
# Afterwards run scripts/build-refresh.ps1 so dist/lizzieyzy-refresh.jar embeds the new asset.
#
# Run with:
#   powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-readboard-java.ps1

$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$srcDir = Join-Path $root "tools\readboard_java_src\boardsync"
$resDir = Join-Path $root "tools\readboard_java_src\resources"
$overlay = Join-Path $root "tools\readboard_java_src\overlay_readboard_jar.py"
$vendor = Join-Path $root "vendor"
$ecj = Join-Path $vendor "ecj-3.38.0.jar"
$flatlaf = Join-Path $vendor "flatlaf-3.8.1.jar"
$assetDefault = Join-Path $root "src\main\resources\assets\readboard_java\readboard-1.6.2-shaded.jar"
if (-not $AssetJar) { $AssetJar = $assetDefault }
if (-not $BaseJar) {
  if ($env:READBOARD_BASE_JAR) { $BaseJar = $env:READBOARD_BASE_JAR }
  else { $BaseJar = $AssetJar }
}

if (-not $JavaExe) {
  $candidates = @(
    $env:LIZZIE_REFRESH_JAVA,
    (Join-Path $root "build\jre\bin\java.exe"),
    "E:\code\_tools\jre17\bin\java.exe",
    $(if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\java.exe" } else { $null }),
    "E:\katago\jre\java17\bin\java.exe"
  )
  $JavaExe = $candidates | Where-Object { $_ -and (Test-Path -LiteralPath $_) } | Select-Object -First 1
}
if (-not $JavaExe -or -not (Test-Path -LiteralPath $JavaExe)) {
  throw "Java runtime not found. Pass -JavaExe <java.exe> or set LIZZIE_REFRESH_JAVA."
}
if (-not $PythonExe) {
  $candidates = @(
    $env:LIZZIE_REFRESH_PYTHON,
    "D:\DSH\.dsh\dsh-runtimes\dsh-next-primary-runtime\dependencies\python\python.exe",
    "python.exe"
  )
  $PythonExe = $candidates | Where-Object { $_ -and (Get-Command $_ -ErrorAction SilentlyContinue) } | Select-Object -First 1
}
if (-not $PythonExe) {
  throw "Python 3 not found. Pass -PythonExe <python.exe> or set LIZZIE_REFRESH_PYTHON."
}

foreach ($required in @($BaseJar, $assetDefault, $ecj, $flatlaf, $overlay, $srcDir, $resDir)) {
  if (-not (Test-Path -LiteralPath $required)) { throw "Missing build input: $required" }
}

$build = Join-Path $root "build\readboard_java"
$classes = Join-Path $build "classes"
$rsp = Join-Path $build "sources.rsp"
$out = Join-Path $build "readboard-1.6.2-shaded.jar"
if (Test-Path -LiteralPath $classes) { Remove-Item -LiteralPath $classes -Recurse -Force }
New-Item -ItemType Directory -Path $classes -Force | Out-Null

$sources = Get-ChildItem -LiteralPath $srcDir -Filter "*.java" |
  ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' }
[System.IO.File]::WriteAllLines($rsp, $sources, [System.Text.Encoding]::ASCII)

Write-Output "Compiling patched readboard UI sources (Java 8 target)..."
& $JavaExe -jar $ecj -source 8 -target 8 -encoding UTF-8 -nowarn -proc:none `
  -cp "$BaseJar;$flatlaf" -d $classes "@$rsp"
if ($LASTEXITCODE -ne 0) { throw "ECJ compilation of readboard UI failed with exit code $LASTEXITCODE" }

Write-Output "Overlaying classes + l10n + FlatLaf into readboard jar (base: $BaseJar)..."
& $PythonExe $overlay --base-jar $BaseJar --classes-dir $classes --resources-dir $resDir `
  --flatlaf-jar $flatlaf --output-jar $out
if ($LASTEXITCODE -ne 0) { throw "readboard jar overlay failed with exit code $LASTEXITCODE" }

Copy-Item -LiteralPath $out -Destination $AssetJar -Force
Write-Output "Updated $AssetJar"
Write-Output "Next: powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-refresh.ps1"
