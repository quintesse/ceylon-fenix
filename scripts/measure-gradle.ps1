param(
    [ValidateSet('Incremental', 'Clean')]
    [string]$Mode = 'Incremental',
    [string]$ReportPath = 'build/gradle-process-time.json'
)

$ErrorActionPreference = 'Stop'
if (-not ('GradleProcessAccounting' -as [type])) {
    Add-Type -Path (Join-Path $PSScriptRoot 'GradleProcessAccounting.cs')
}

$root = Split-Path -Parent $PSScriptRoot
$report = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($ReportPath)
$tasks = switch ($Mode) {
    Incremental { 'test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4' }
    Clean { 'clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4' }
}

# A reused daemon could perform work outside the job. A single-use daemon is
# fine because Gradle launches it from within the job for this invocation.
$command = ".\gradlew.bat $tasks --no-daemon"
$start = [DateTimeOffset]::Now
$measurement = [GradleProcessAccounting]::Run($env:ComSpec, ('/d /c ' + $command), $root)
$result = [ordered]@{
    started = $start.ToString('o')
    command = $command
    mode = $Mode
    exitCode = $measurement.ExitCode
    wrapperWallSeconds = $measurement.WrapperWallSeconds
    processTreeWallSeconds = $measurement.ProcessTreeWallSeconds
    userCpuSeconds = $measurement.UserCpuSeconds
    kernelCpuSeconds = $measurement.KernelCpuSeconds
    totalCpuSeconds = $measurement.UserCpuSeconds + $measurement.KernelCpuSeconds
    processCount = $measurement.ProcessCount
}

New-Item -ItemType Directory -Path (Split-Path -Parent $report) -Force | Out-Null
$json = $result | ConvertTo-Json
Set-Content -LiteralPath $report -Value $json -Encoding utf8
Write-Output $json
exit $measurement.ExitCode
