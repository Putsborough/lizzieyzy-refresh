#requires -Version 5.1
# Thin top-level entry point for the native readboard.exe UI refresh build.
# Usage: powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build-readboard-native.ps1
$ErrorActionPreference = "Stop"
$build = Join-Path (Split-Path -Parent $PSScriptRoot) "tools\readboard_native\build.ps1"
& $build @args
exit $LASTEXITCODE
