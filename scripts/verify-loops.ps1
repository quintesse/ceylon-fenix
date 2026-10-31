param([string]$JdkHome = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$jdk = (Resolve-Path -LiteralPath $JdkHome).Path
$env:JAVA_HOME = $jdk
& "$jdk/bin/java.exe" -version
if ($LASTEXITCODE -ne 0) { throw 'Selected JDK failed' }
& .\gradlew.bat :cli:prepareCompiler --offline --console=plain
if ($LASTEXITCODE -ne 0) { throw 'Compiler staging failed' }
python specs/experiments/007-bounded-loops/run.py --jdk $jdk
if ($LASTEXITCODE -ne 0) { throw 'Loop acceptance failed' }
