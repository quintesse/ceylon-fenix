param(
    [Parameter(Mandatory=$true)][string]$JdkHome,
    [string]$LegacyRoot = '../ceylon-eclipse'
)
$ErrorActionPreference = 'Stop'
$javaExe = Join-Path $JdkHome 'bin/java.exe'
$probeRoot = 'specs/experiments/003-jvm-boundary'
$probeOutput = 'build/experiments/003-jvm-boundary'
& $javaExe -version
if ($LASTEXITCODE -ne 0) { throw 'Cannot run selected JDK' }
& $javaExe --class-path 'cli/build/parser/lib/*' "$probeRoot/BoundaryProbe.java" $probeRoot $probeOutput
if ($LASTEXITCODE -ne 0) { throw 'Boundary probe failed' }
& $javaExe "$probeRoot/MetadataProbe.java" $LegacyRoot "$probeOutput/metadata"
if ($LASTEXITCODE -ne 0) { throw 'Metadata probe failed' }
& $javaExe --class-path "cli/build/parser/lib/*;$probeOutput/library.jar" cli/typecheck.java "$probeRoot/missing.ceylon"
if ($LASTEXITCODE -ne 1) { throw 'Expected missing semantic dependency despite launcher classpath' }
Write-Output 'All investigation assertions passed (final typecheck exit 1 was expected).'
