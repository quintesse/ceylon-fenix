# Run from the Ceylon Fenix root with JDK 25 selected. No source changes survive this script.
$ErrorActionPreference = 'Stop'
$evidence = Join-Path $PWD 'build/acceptance'
New-Item -ItemType Directory -Force $evidence | Out-Null
function Invoke-Check([string]$Name, [string[]]$GradleArgs, [bool]$ExpectSuccess = $true) {
    $log = Join-Path $evidence "$Name.log"
    & .\gradlew.bat @GradleArgs --console=plain --warning-mode all *> $log
    $status = $LASTEXITCODE
    if (($ExpectSuccess -and $status -ne 0) -or (!$ExpectSuccess -and $status -eq 0)) {
        Get-Content $log -Tail 60
        throw "Unexpected exit $status for $Name"
    }
    Write-Host "$Name verified (exit $status)"
    return Get-Content $log -Raw
}
function Require-Task([string]$Log, [string]$Task, [bool]$UpToDate) {
    $pattern = '(?m)^> Task ' + [regex]::Escape($Task) + $(if ($UpToDate) { ' UP-TO-DATE\s*$' } else { '\s*$' })
    if ($Log -notmatch $pattern) { throw "Expected task state not found: $Task; up-to-date=$UpToDate" }
}
$null = Invoke-Check 'clean' @('clean', 'check', ':cli:prepareParser')
$incremental = Invoke-Check 'incremental' @('check', ':cli:prepareParser', '--offline')
foreach ($task in @(':typechecker:generateTreegenParsers', ':typechecker:generateAst', ':typechecker:generateCeylonParser', ':typechecker:compileJava', ':cli:test', ':typechecker:test', ':cli:prepareParser')) {
    Require-Task $incremental $task $true
}
$cases = @(
    @('parser', 'typechecker/src/main/antlr/Ceylon.g', ':typechecker:generateCeylonParser'),
    @('nodes', 'typechecker/src/main/tree/Ceylon.nodes', ':typechecker:generateAst'),
    @('treegen', 'typechecker/src/treegen/antlr/Treegen.g', ':typechecker:generateTreegenParsers')
)
foreach ($case in $cases) {
    $path = Join-Path $PWD $case[1]
    $original = [IO.File]::ReadAllBytes($path)
    try {
        [IO.File]::AppendAllText($path, "`n ", [Text.UTF8Encoding]::new($false))
        $log = Invoke-Check "regenerate-$($case[0])" @(':typechecker:compileJava', '--offline')
        Require-Task $log $case[2] $false
        # Lexical errors that ANTLR can recover from must still cause a failing build.
        [IO.File]::AppendAllText($path, "`n" + [char]1, [Text.UTF8Encoding]::new($false))
        $null = Invoke-Check "broken-$($case[0])" @(':typechecker:compileJava', '--offline') $false
    } finally { [IO.File]::WriteAllBytes($path, $original) }
}
$nodesPath = Join-Path $PWD 'typechecker/src/main/tree/Ceylon.nodes'
$originalNodes = [IO.File]::ReadAllBytes($nodesPath)
try {
    [IO.File]::WriteAllText($nodesPath, '^(BROKEN', [Text.UTF8Encoding]::new($false))
    $null = Invoke-Check 'broken-node-syntax' @(':typechecker:compileJava', '--offline') $false
} finally { [IO.File]::WriteAllBytes($nodesPath, $originalNodes) }
# Sync must remove obsolete JARs, and restored inputs must rebuild successfully.
$obsolete = Join-Path $PWD 'cli/build/parser/lib/obsolete.jar'
[IO.File]::WriteAllText($obsolete, 'obsolete')
$null = Invoke-Check 'restored-offline' @('check', ':cli:prepareParser', '--offline')
if (Test-Path $obsolete) { throw 'prepareParser did not remove obsolete artifact' }
$null = Invoke-Check 'runtime-dependencies' @(':cli:dependencies', '--configuration', 'runtimeClasspath', '--offline')
if ($IsWindows) {
    $lockedPath = Join-Path $evidence 'locked.ceylon'
    [IO.File]::WriteAllText($lockedPath, 'shared void run() {}')
    $locked = [IO.File]::Open($lockedPath, [IO.FileMode]::Open, [IO.FileAccess]::ReadWrite, [IO.FileShare]::None)
    try {
        & java --class-path "cli/build/parser/lib/*" cli/parse.java $lockedPath *> (Join-Path $evidence 'unreadable-input.log')
        if ($LASTEXITCODE -ne 2) { throw 'Sharing-denied input did not exit 2' }
        & java --class-path "cli/build/parser/lib/*" cli/typecheck.java $lockedPath *> (Join-Path $evidence 'unreadable-typecheck-input.log')
        if ($LASTEXITCODE -ne 2) { throw 'Sharing-denied typechecker input did not exit 2' }
    } finally { $locked.Dispose() }
    Write-Host 'Sharing-denied input verified (exit 2)'
}
Write-Host "Build acceptance complete. Logs: $evidence"
