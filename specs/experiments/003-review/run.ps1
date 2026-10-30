param([Parameter(Mandatory=$true)][string]$JdkHome)
$ErrorActionPreference='Stop'
$jdk=(Resolve-Path -LiteralPath $JdkHome).Path
$root='specs/experiments/003-review'
$output=Join-Path $PWD ('build/review-003/run-'+[DateTime]::UtcNow.ToString('yyyyMMdd-HHmmss')+'-'+[guid]::NewGuid().ToString('N').Substring(0,8))
$classes=Join-Path $output 'probe-classes'
New-Item -ItemType Directory -Force $classes | Out-Null
& "$jdk/bin/java.exe" -version
& "$jdk/bin/javac.exe" --release 25 -proc:none -cp 'cli/build/parser/lib/*' -d $classes "$root/TimingProbe.java" "$root/ReviewProbe.java" "$root/GateProbe.java"
if($LASTEXITCODE -ne 0){throw 'Probe compilation failed'}
$classpath="$classes;cli/build/parser/lib/*"
function Run-Probe([string]$Class,[string[]]$Arguments,[string]$Log) {
    & "$jdk/bin/java.exe" -cp $classpath $Class @Arguments *> (Join-Path $output $Log)
    if($LASTEXITCODE -ne 0){Get-Content (Join-Path $output $Log);throw "$Class failed"}
    Get-Content (Join-Path $output $Log)
}
Run-Probe 'org.eclipse.ceylon.compiler.typechecker.semantic.TimingProbe' @((Join-Path $output 'timing')) 'timing.log'
Run-Probe 'org.eclipse.ceylon.compiler.typechecker.semantic.TimingProbe' @('resources') 'resources.log'
Run-Probe 'ReviewProbe' @((Join-Path $output 'independent')) 'independent.log'
Run-Probe 'org.eclipse.ceylon.fenix.jvm.GateProbe' @('jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/JvmCompilerTest.java') 'gate.log'
$rows=@()
foreach($mode in @('source-help','compiled-help','source-check','compiled-check')) {
    for($i=0;$i -lt 3;$i++) {
        [string[]]$tail=if($mode.EndsWith('help')){@('--help')}else{@('examples/hello.ceylon')}
        [string[]]$head=if($mode.StartsWith('source')){@('cli/typecheck.java')}else{@('org.eclipse.ceylon.compiler.typechecker.semantic.TimingProbe','cli')}
        $timer=[Diagnostics.Stopwatch]::StartNew()
        & "$jdk/bin/java.exe" -cp $classpath @head @tail *> (Join-Path $output 'launch-last.log')
        $timer.Stop()
        if($LASTEXITCODE -ne 0){throw 'Launch timing failed'}
        $rows += [pscustomobject]@{Mode=$mode;Run=$i;Milliseconds=[math]::Round($timer.Elapsed.TotalMilliseconds,1)}
    }
}
$rows | Export-Csv -NoTypeInformation (Join-Path $output 'launch-times.csv')
$rows | Format-Table -AutoSize
Write-Output "Review evidence: $output"
