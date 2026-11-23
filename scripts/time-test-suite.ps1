$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false

Push-Location -LiteralPath (Join-Path $PSScriptRoot '..')
try {
    $timingWatch = [System.Diagnostics.Stopwatch]::StartNew()
    .\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
    $timingExit = $LASTEXITCODE
    $timingWatch.Stop()
    'Elapsed: {0:F3} seconds | Exit code: {1}' -f $timingWatch.Elapsed.TotalSeconds, $timingExit
} finally {
    Pop-Location
}

exit $timingExit
