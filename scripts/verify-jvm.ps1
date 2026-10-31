param(
    [string]$JdkHome = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang',
    [switch]$SkipBuild
)
# Run from the Fenix root. SkipBuild reuses a just-completed clean offline check/prepareCompiler.
$ErrorActionPreference = 'Stop'
$jdk = (Resolve-Path -LiteralPath $JdkHome).Path
$java = Join-Path $jdk 'bin/java.exe'
$env:JAVA_HOME = $jdk
$env:PATH = "$jdk\bin;$env:PATH"
foreach ($name in @('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS')) {
    Remove-Item "Env:$name" -ErrorAction SilentlyContinue
}
& $java -version
if ($LASTEXITCODE -ne 0) { throw 'Cannot run selected JDK' }
if (!$SkipBuild) {
    & .\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Clean offline regression build failed' }
}
$evidence = Join-Path $PWD ('build/acceptance-jvm/' + [DateTime]::UtcNow.ToString('yyyyMMdd-HHmmss') + '-' + [Guid]::NewGuid().ToString('N').Substring(0,8))
New-Item -ItemType Directory -Path $evidence | Out-Null
$squares = Join-Path $evidence 'squares-app'
$squaresClasses = Join-Path $squares 'classes'
$squaresJar = Join-Path $evidence 'squares-app.jar'
$helloApp = Join-Path $evidence 'hello-app'
$helloClasses = Join-Path $helloApp 'classes'
$tests = 0
foreach ($result in Get-ChildItem -Path 'cli/build/test-results/test','jvm/build/test-results/test','typechecker/build/test-results/test' -Filter 'TEST-*.xml') {
    [xml]$report = Get-Content -LiteralPath $result.FullName -Raw
    if ([int]$report.testsuite.failures -ne 0 -or [int]$report.testsuite.errors -ne 0 -or [int]$report.testsuite.skipped -ne 0) {
        throw "Failed or skipped tests: $($result.FullName)"
    }
    $tests += [int]$report.testsuite.tests
}
"Tests: $tests; failures/errors/skips: 0" | Tee-Object -FilePath (Join-Path $evidence 'tests.txt')
function Invoke-Jdk([string]$Tool, [string[]]$ToolArgs, [string]$Log) {
    $lines = & (Join-Path $jdk "bin/$Tool.exe") @ToolArgs 2>&1
    $status = $LASTEXITCODE
    $lines | Set-Content -Encoding utf8 (Join-Path $evidence $Log)
    if ($status -ne 0) { throw "$Tool failed ($status): $lines" }
    return ($lines -join [Environment]::NewLine)
}
$compile = Invoke-Jdk 'java' @('--class-path','cli/build/parser/lib/*','cli/compile.java','--out',$squares,'--entry','run','examples/jvm/squares.ceylon') 'compile.log'
Write-Host $compile
$run = Invoke-Jdk 'java' @('--class-path',$squaresClasses,'org.eclipse.ceylon.fenix.generated.Program') 'run.log'
$expected = @('sum of squares: 55','true','-2','-1') -join [Environment]::NewLine
if ($run -ne $expected) { throw "Wrong squares output: $run" }
Write-Host $run
$deps = Invoke-Jdk 'jdeps' @('--print-module-deps',$squaresClasses) 'jdeps.log'
if ($deps -ne 'java.base') { throw "Unexpected runtime dependencies: $deps" }
$null = Invoke-Jdk 'jar' @('--create','--file',$squaresJar,'--main-class','org.eclipse.ceylon.fenix.generated.Program','-C',$squaresClasses,'.') 'jar.log'
$jarRun = Invoke-Jdk 'java' @('-jar',$squaresJar) 'jar-run.log'
if ($jarRun -ne $expected) { throw "Wrong JAR output: $jarRun" }
$null = Invoke-Jdk 'java' @('--class-path','cli/build/parser/lib/*','cli/compile.java','--out',$helloApp,'--entry','run','examples/hello.ceylon') 'hello-compile.log'
$hello = Invoke-Jdk 'java' @('--class-path',$helloClasses,'org.eclipse.ceylon.fenix.generated.Program') 'hello-run.log'
if ($hello -ne 'Hello') { throw "Wrong hello output: $hello" }
if ($IsWindows) {
    $lockedPath = Join-Path $evidence 'locked.ceylon'
    [IO.File]::WriteAllText($lockedPath, 'shared void run(){}')
    $locked = [IO.File]::Open($lockedPath, [IO.FileMode]::Open, [IO.FileAccess]::ReadWrite, [IO.FileShare]::None)
    try {
        & $java --class-path 'cli/build/parser/lib/*' cli/compile.java --out (Join-Path $evidence 'locked-app') --entry run $lockedPath *> (Join-Path $evidence 'unreadable.log')
        if ($LASTEXITCODE -ne 2) { throw 'Sharing-denied compile input did not exit 2' }
    } finally { $locked.Dispose() }
}
& .\gradlew.bat :cli:dependencies --configuration runtimeClasspath --offline --console=plain *> (Join-Path $evidence 'dependencies.log')
if ($LASTEXITCODE -ne 0) { throw 'Dependency inspection failed' }
Write-Host "JVM implementation acceptance passed. Evidence: $evidence"
