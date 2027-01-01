param(
  [string]$JavaExe = "",
  [string]$PythonExe = ""
)

$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$vendor = Join-Path $root "vendor"
$classes = Join-Path $root "build\classes"
$rsp = Join-Path $root "build\sources.rsp"
$ecj = Join-Path $vendor "ecj-3.38.0.jar"
$flatlaf = Join-Path $vendor "flatlaf-3.8.1.jar"
$baseline = Join-Path $vendor "lizzie-yzy2.5.3-shaded.jar"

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
  throw "Java runtime not found. Pass -JavaExe <path to java.exe> or set LIZZIE_REFRESH_JAVA."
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
  throw "Python 3 not found. Pass -PythonExe <path to python.exe> or set LIZZIE_REFRESH_PYTHON."
}

foreach ($required in @($ecj, $flatlaf, $baseline)) {
  if (-not (Test-Path -LiteralPath $required)) { throw "Missing build dependency: $required" }
}

if (Test-Path -LiteralPath $classes) { Remove-Item -LiteralPath $classes -Recurse -Force }
New-Item -ItemType Directory -Path $classes -Force | Out-Null
New-Item -ItemType Directory -Path (Split-Path $rsp) -Force | Out-Null

$sources = Get-ChildItem (Join-Path $root "src\main\java") -Recurse -Filter "*.java" |
  ForEach-Object { '"' + ($_.FullName -replace '\\', '/') + '"' }
[System.IO.File]::WriteAllLines($rsp, $sources, [System.Text.Encoding]::ASCII)

$cp = "$flatlaf;$baseline"
& $JavaExe -jar $ecj -source 8 -target 8 -encoding UTF-8 -nowarn -proc:none -cp $cp -d $classes "@$rsp"
if ($LASTEXITCODE -ne 0) { throw "ECJ compilation failed with exit code $LASTEXITCODE" }

& $PythonExe (Join-Path $root "tools\package_refresh_jar.py")
if ($LASTEXITCODE -ne 0) { throw "JAR packaging failed with exit code $LASTEXITCODE" }

$dist = Join-Path $root "dist"
$themeTarget = Join-Path $dist "theme"
if (Test-Path -LiteralPath $themeTarget) { Remove-Item -LiteralPath $themeTarget -Recurse -Force }
Copy-Item -LiteralPath (Join-Path $root "theme") -Destination $themeTarget -Recurse -Force

Write-Output "Built $dist\lizzieyzy-refresh.jar"
Write-Output "Run: $JavaExe -jar `"$dist\lizzieyzy-refresh.jar`""
