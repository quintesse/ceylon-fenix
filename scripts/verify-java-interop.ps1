param(
    [string]$JdkHome = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang',
    [ValidateRange(1,3600)][int]$SourceLaunchTimeoutSeconds = 45
)
# Production CLI acceptance. Run after verify-jvm.ps1 for clean offline regression evidence.
$ErrorActionPreference = 'Stop'
$jdk = (Resolve-Path -LiteralPath $JdkHome).Path
$env:JAVA_HOME = $jdk
& "$jdk/bin/java.exe" -version
if ($LASTEXITCODE -ne 0) { throw 'Selected JDK failed' }
& .\gradlew.bat :cli:prepareCompiler --offline --console=plain
if ($LASTEXITCODE -ne 0) { throw 'Compiler staging failed' }
$evidence = Join-Path $PWD ('build/acceptance-java-interop/' + [DateTime]::UtcNow.ToString('yyyyMMdd-HHmmss') + '-' + [Guid]::NewGuid().ToString('N').Substring(0,8))
$null = New-Item -ItemType Directory -Path $evidence
$distribution = New-Item -ItemType Directory -Path (Join-Path $evidence 'copied distribution')
Copy-Item -LiteralPath 'cli/build/parser/lib' -Destination $distribution.FullName -Recurse
foreach ($script in @('parse.java','typecheck.java','compile.java')) { Copy-Item -LiteralPath "cli/$script" -Destination $distribution.FullName }
if ((Get-ChildItem -LiteralPath "$distribution/lib" -Filter '*.jar').Count -ne 5) { throw 'Expected exactly five compiler JARs' }
$homePath = (New-Item -ItemType Directory -Path "$evidence/fresh home").FullName
$dependency = (New-Item -ItemType Directory -Path "$evidence/dependency with spaces").FullName
$sources = (New-Item -ItemType Directory -Path "$evidence/sources").FullName
Copy-Item -Path 'specs/experiments/004-java-interop/fixtures/demo/*.java' -Destination $sources
Copy-Item -LiteralPath 'specs/experiments/004-java-interop/program.ceylon','specs/experiments/004-java-interop/scalars.ceylon' -Destination $evidence
$count = 0
function Invoke-Tool([string]$Tool, [string[]]$ToolArgs, [string]$Label, [int]$ExpectedExit = 0) {
    $info = [Diagnostics.ProcessStartInfo]::new()
    $info.FileName = Join-Path $jdk "bin/$Tool.exe"
    $info.WorkingDirectory = $evidence
    $info.UseShellExecute = $false
    $info.RedirectStandardOutput = $true
    $info.RedirectStandardError = $true
    foreach ($arg in $ToolArgs) { $info.ArgumentList.Add($arg) }
    foreach ($name in @('CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS')) { $null = $info.Environment.Remove($name) }
    $info.Environment['HOME'] = $homePath
    $info.Environment['USERPROFILE'] = $homePath
    $process = [Diagnostics.Process]::Start($info)
    $stdout = $process.StandardOutput.ReadToEndAsync()
    $stderr = $process.StandardError.ReadToEndAsync()
    $waitMs = 45000
    if ($Tool -eq 'java') {
        for ($i = 0; $i -lt $ToolArgs.Count; $i++) {
            $arg = $ToolArgs[$i]
            if ($arg -in @('-jar','-m','--module')) { break }
            if ($arg -in @('-cp','-classpath','--class-path','-p','--module-path','--source','--add-modules','--add-exports','--add-opens')) { $i++; continue }
            if ($arg.StartsWith('-')) { continue }
            if ($arg.EndsWith('.java')) { $waitMs = $SourceLaunchTimeoutSeconds * 1000 }
            break
        }
    }
    if (!$process.WaitForExit($waitMs)) { $process.Kill($true); throw "Timed out: $Label" }
    $outText = $stdout.GetAwaiter().GetResult()
    $errText = $stderr.GetAwaiter().GetResult()
    $exit = $process.ExitCode
    $process.Dispose()
    "exit=$exit`nstdout:`n$outText`nstderr:`n$errText" | Set-Content -Encoding utf8 "$evidence/$Label.log"
    if ($exit -ne $ExpectedExit) { throw "$Label expected exit $ExpectedExit, got $exit`n$outText`n$errText" }
    $script:count++
    return @{ Out=$outText.Replace("`r`n","`n").TrimEnd(); Err=$errText }
}
$null = Invoke-Tool javac (@('--release','25','-proc:none','-d',$dependency) + (Get-ChildItem -LiteralPath $sources -Filter '*.java').FullName) 'fixture-javac'
$jar = Join-Path $evidence 'numbers.jar'
$null = Invoke-Tool jar @('--create','--file',$jar,'-C',$dependency,'.') 'dependency-jar'
# A processor on BOTH compiler-launcher and explicit dependency paths must never execute.
$processorSource = Join-Path $sources 'Hostile.java'
@'
package hostile;
public final class Hostile extends javax.annotation.processing.AbstractProcessor {
    public Hostile(){throw new AssertionError("PROCESSOR EXECUTED");}
    public java.util.Set<String> getSupportedAnnotationTypes(){return java.util.Set.of("*");}
    public javax.lang.model.SourceVersion getSupportedSourceVersion(){return javax.lang.model.SourceVersion.latestSupported();}
    public boolean process(java.util.Set<? extends javax.lang.model.element.TypeElement> a, javax.annotation.processing.RoundEnvironment r){throw new AssertionError("PROCESSOR EXECUTED");}
}
'@ | Set-Content -Encoding utf8 $processorSource
$processorRoot = (New-Item -ItemType Directory -Path "$evidence/processor").FullName
$null = Invoke-Tool javac @('--release','25','-proc:none','-d',$processorRoot,$processorSource) 'processor-javac'
$null = New-Item -ItemType Directory -Path "$processorRoot/META-INF/services" -Force
'hostile.Hostile' | Set-Content -Encoding ascii "$processorRoot/META-INF/services/javax.annotation.processing.Processor"
$processorJar = Join-Path $evidence 'processor.jar'
$null = Invoke-Tool jar @('--create','--file',$processorJar,'-C',$processorRoot,'.') 'processor-jar'
$compilerCp = "$distribution/lib/*;$processorJar"
$typecheck = "$distribution/typecheck.java"
$compile = "$distribution/compile.java"
$program = Join-Path $evidence 'program.ceylon'
$scalars = Join-Path $evidence 'scalars.ceylon'
foreach ($format in @('directory','jar')) {
    $root = if ($format -eq 'directory') { $dependency } else { $jar }
    foreach ($case in @('program','scalars')) {
        $source = if ($case -eq 'program') { $program } else { $scalars }
        $app = Join-Path $evidence "$format-$case-app"
        $inputs = @('--java-dependency',$root,'--java-dependency',$processorJar)
        $null = Invoke-Tool java (@(('-Duser.home=' + $homePath),'-cp',$compilerCp,$typecheck) + $inputs + @($source)) "$format-$case-typecheck"
        $null = Invoke-Tool java (@(('-Duser.home=' + $homePath),'-cp',$compilerCp,$compile) + $inputs + @('--out',$app,'--entry','run',$source)) "$format-$case-compile"
        $runtime = Invoke-Tool java @('-cp',"$app/classes;$root",'org.eclipse.ceylon.fenix.generated.Program') "$format-$case-runtime"
        $expected = if ($case -eq 'program') { '42' } else { "42`ntrue`ntrue`n42`n12`n3" }
        if ($runtime.Out -ne $expected) { throw "Wrong output for $format/$case : $($runtime.Out)" }
        $missing = Invoke-Tool java @('-cp',"$app/classes",'org.eclipse.ceylon.fenix.generated.Program') "$format-$case-missing-runtime" 1
        if ($missing.Err -notmatch 'NoClassDefFoundError: demo/Numbers') { throw 'Missing runtime dependency not demonstrated' }
        if (Test-Path -LiteralPath "$app/classes/demo") { throw 'Dependency was bundled' }
        $bytecode = Invoke-Tool javap @('-c','-p','-classpath',"$app/classes",'org.eclipse.ceylon.fenix.generated.Program') "$format-$case-javap"
        if ($bytecode.Out -notmatch 'demo/Numbers.twice:\(J\)J') { throw 'Wrong invokestatic target' }
        if ($case -eq 'program') {
            $appJar = "$app.jar"
            $null = Invoke-Tool jar @('--create','--file',$appJar,'-C',"$app/classes",'.') "$format-application-jar"
            $jarRun = Invoke-Tool java @('-cp',"$appJar;$root",'org.eclipse.ceylon.fenix.generated.Program') "$format-application-jar-runtime"
            if ($jarRun.Out -ne '42') { throw 'Application JAR failed' }
        }
    }
}
$null = Invoke-Tool java @('-cp',"$compilerCp;$jar",$typecheck,$program) 'launcher-only' 1
$null = Invoke-Tool java @('-cp',$compilerCp,$typecheck,$program) 'dependency-absent' 1
$null = Invoke-Tool java @('-cp',$compilerCp,"$distribution/parse.java",$program) 'parser-stays-syntax-only'
# Java source beside binaries must not become a dependency.
$null = New-Item -ItemType Directory -Path "$dependency/hidden"
'package hidden; public final class SourceOnly {public static long answer(){return 42;}}' | Set-Content -Encoding utf8 "$dependency/hidden/SourceOnly.java"
$hidden = Join-Path $evidence 'hidden.ceylon'
'import hidden { SourceOnly } shared void run(){print(SourceOnly.answer());}' | Set-Content -Encoding utf8 $hidden
$null = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--java-dependency',$dependency,$hidden) 'hidden-source-typecheck' 1
$null = Invoke-Tool java @('-cp',$compilerCp,$compile,'--java-dependency',$dependency,'--out',"$evidence/hidden-app",'--entry','run',$hidden) 'hidden-source-compile' 1
if ((Test-Path "$dependency/hidden/SourceOnly.class") -or (Test-Path "$evidence/hidden-app")) { throw 'Source discovery/output leak' }
# Reject manifest expansion even when the linked roots are also explicit.
$manifest = Join-Path $evidence 'manifest.mf'
"Manifest-Version: 1.0`nClass-Path: processor.jar`n`n" | Set-Content -Encoding ascii $manifest
$linked = Join-Path $evidence 'linked.jar'
$null = Invoke-Tool jar @('--create','--file',$linked,'--manifest',$manifest,'-C',$dependency,'.') 'linked-jar'
$manifestFailure = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--java-dependency',$linked,'--java-dependency',$processorJar,$program) 'manifest-rejected' 2
if ($manifestFailure.Err -notmatch 'manifest Class-Path') { throw 'Missing manifest diagnostic' }
if ($IsWindows) {
    $locked = [IO.File]::Open($jar,[IO.FileMode]::Open,[IO.FileAccess]::Read,[IO.FileShare]::None)
    try { $null = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--java-dependency',$jar,$program) 'locked-dependency' 2 }
    finally { $locked.Dispose() }
    # Windows junctions require no symbolic-link privilege.
    $junction = Join-Path $dependency 'junction'
    $null = New-Item -ItemType Junction -Path $junction -Target $processorRoot
    try { $null = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--java-dependency',$dependency,$program) 'reparse-rejected' 2 }
    finally { Remove-Item -LiteralPath $junction }
}
# Generated local/parameter bindings must not shadow admitted dependency package names.
foreach ($case in @('local','parameter')) {
    $pkg = if ($case -eq 'local') { 'b1' } else { 'b2' }
    $bindingSources = (New-Item -ItemType Directory -Path "$evidence/binding-$case-sources").FullName
    $bindingRoot = (New-Item -ItemType Directory -Path "$evidence/binding-$case-classes").FullName
    "package $pkg; public final class Numbers {public static long twice(long n){return n*2;}}" | Set-Content -Encoding utf8 "$bindingSources/Numbers.java"
    $null = Invoke-Tool javac @('--release','25','-proc:none','-d',$bindingRoot,"$bindingSources/Numbers.java") "binding-$case-javac"
    $bindingJar = "$evidence/binding-$case.jar"
    $null = Invoke-Tool jar @('--create','--file',$bindingJar,'-C',$bindingRoot,'.') "binding-$case-jar"
    $bindingSource = "$evidence/binding-$case.ceylon"
    $code = if ($case -eq 'local') {
        "import $pkg { Numbers } shared void run(){value n=21; print(Numbers.twice(n));}"
    } else {
        "import $pkg { Numbers } Integer calculate(Integer n)=>Numbers.twice(n); shared void run(){print(calculate(21));}"
    }
    $code | Set-Content -Encoding utf8 $bindingSource
    foreach ($format in @('directory','jar')) {
        $root = if ($format -eq 'directory') { $bindingRoot } else { $bindingJar }
        $app = "$evidence/binding-$case-$format-app"
        $null = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--java-dependency',$root,$bindingSource) "binding-$case-$format-typecheck"
        $null = Invoke-Tool java @('-cp',$compilerCp,$compile,'--java-dependency',$root,'--out',$app,'--entry','run',$bindingSource) "binding-$case-$format-compile"
        $run = Invoke-Tool java @('-cp',"$app/classes;$root",'org.eclipse.ceylon.fenix.generated.Program') "binding-$case-$format-runtime"
        if ($run.Out -ne '42') { throw "Generated binding shadows $pkg in $case/$format" }
    }
}
# Same-package helper types must not change generated platform or physical-call resolution.
foreach ($case in @('String','AssertionError','java','demo')) {
    $shadowSources = (New-Item -ItemType Directory -Path "$evidence/shadow-$case-sources").FullName
    $shadowRoot = (New-Item -ItemType Directory -Path "$evidence/shadow-$case-classes").FullName
    "package org.eclipse.ceylon.fenix.generated; public final class $case {}" | Set-Content -Encoding utf8 "$shadowSources/$case.java"
    'package demo; public final class Numbers {public static long twice(long n){return n*2;}}' | Set-Content -Encoding utf8 "$shadowSources/Numbers.java"
    $null = Invoke-Tool javac @('--release','25','-proc:none','-d',$shadowRoot,"$shadowSources/$case.java","$shadowSources/Numbers.java") "shadow-$case-javac"
    $shadowJar = "$evidence/shadow-$case.jar"
    $null = Invoke-Tool jar @('--create','--file',$shadowJar,'-C',$shadowRoot,'.') "shadow-$case-jar"
    $shadowSource = "$evidence/shadow-$case.ceylon"
    $code = switch ($case) {
        'AssertionError' { 'Integer answer()=>42; shared void run(){print(answer());}' }
        'demo' { 'import demo { Numbers } shared void run(){print(Numbers.twice(21));}' }
        default { 'shared void run(){print(42);}' }
    }
    $code | Set-Content -Encoding utf8 $shadowSource
    foreach ($format in @('directory','jar')) {
        $root = if ($format -eq 'directory') { $shadowRoot } else { $shadowJar }
        $app = "$evidence/shadow-$case-$format-app"
        $null = Invoke-Tool java @('-cp',$compilerCp,$compile,'--java-dependency',$root,'--out',$app,'--entry','run',$shadowSource) "shadow-$case-$format-compile"
        $run = Invoke-Tool java @('-cp',"$app/classes;$root",'org.eclipse.ceylon.fenix.generated.Program') "shadow-$case-$format-runtime"
        if ($run.Out -ne '42') { throw "Same-package helper captured a generated reference in $case/$format" }
    }
    Move-Item -LiteralPath $shadowJar -Destination "$evidence/released-shadow-$case.jar"
}
# Package-prefix classes are permitted helpers, even when they obstruct qualified Java lookup.
foreach ($case in @('default','nested')) {
    $prefix = if ($case -eq 'default') { 'demo' } else { 'alpha.demo' }
    $package = if ($case -eq 'default') { '' } else { 'package alpha;' }
    $prefixSources = (New-Item -ItemType Directory -Path "$evidence/prefix-$case-sources").FullName
    $prefixRoot = (New-Item -ItemType Directory -Path "$evidence/prefix-$case-classes").FullName
    $helperRoot = (New-Item -ItemType Directory -Path "$evidence/prefix-$case-helper").FullName
    "$package public final class demo {public static long answer(){return 42;}}" | Set-Content -Encoding utf8 "$prefixSources/demo.java"
    # Separate compilation is essential: these class/package names cannot coexist in Java source.
    $null = Invoke-Tool javac @('--release','25','-proc:none','-classpath',$helperRoot,'-d',$helperRoot,"$prefixSources/demo.java") "prefix-$case-helper-javac"
    "package $prefix; public final class Numbers {public static long answer(){try{return (Long)Class.forName(`"$prefix`").getMethod(`"answer`").invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}}" | Set-Content -Encoding utf8 "$prefixSources/Numbers.java"
    $null = Invoke-Tool javac @('--release','25','-proc:none','-classpath',$prefixRoot,'-d',$prefixRoot,"$prefixSources/Numbers.java") "prefix-$case-owner-javac"
    Copy-Item -Path "$helperRoot/*" -Destination $prefixRoot -Recurse -Force
    $prefixJar = "$evidence/prefix-$case.jar"
    $null = Invoke-Tool jar @('--create','--file',$prefixJar,'-C',$prefixRoot,'.') "prefix-$case-jar"
    $sourceRoot = (New-Item -ItemType Directory -Path "$evidence/prefix-$case-ceylon/app").Parent.FullName
    $prefixSource = "$sourceRoot/app/run.ceylon"
    "import $prefix { Numbers } shared void run(){print(Numbers.answer());}" | Set-Content -Encoding utf8 $prefixSource
    foreach ($format in @('directory','jar')) {
        $root = if ($format -eq 'directory') { $prefixRoot } else { $prefixJar }
        $app = "$evidence/prefix-$case-$format-app"
        $null = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--source-root',$sourceRoot,'--java-dependency',$root,$prefixSource) "prefix-$case-$format-typecheck"
        $null = Invoke-Tool java @('-cp',$compilerCp,$compile,'--source-root',$sourceRoot,'--java-dependency',$root,'--out',$app,'--entry','app::run',$prefixSource) "prefix-$case-$format-compile"
        $run = Invoke-Tool java @('-cp',"$app/classes;$root",'org.eclipse.ceylon.fenix.generated.Program') "prefix-$case-$format-runtime"
        if ($run.Out -ne '42') { throw "Package-prefix helper obstructed owner lookup or runtime linkage in $case/$format" }
    }
    # A truly absent signature type still fails, even with the obstructing helper present.
    $supportRoot = (New-Item -ItemType Directory -Path "$evidence/prefix-$case-signature-support").FullName
    "package $prefix; public class Value {}" | Set-Content -Encoding utf8 "$prefixSources/Value.java"
    $null = Invoke-Tool javac @('--release','25','-proc:none','-classpath',$supportRoot,'-d',$supportRoot,"$prefixSources/Value.java") "prefix-$case-signature-support-javac"
    "package api; public final class Missing {public static $prefix.Value answer(){return null;}}" | Set-Content -Encoding utf8 "$prefixSources/Missing.java"
    $null = Invoke-Tool javac @('--release','25','-proc:none','-classpath',$supportRoot,'-d',$prefixRoot,"$prefixSources/Missing.java") "prefix-$case-missing-owner-javac"
    $missingJar = "$evidence/prefix-$case-missing.jar"
    $null = Invoke-Tool jar @('--create','--file',$missingJar,'-C',$prefixRoot,'.') "prefix-$case-missing-jar"
    $missingSource = "$sourceRoot/app/missing.ceylon"
    'import api { Missing } shared void run(){}' | Set-Content -Encoding utf8 $missingSource
    foreach ($format in @('directory','jar')) {
        $root = if ($format -eq 'directory') { $prefixRoot } else { $missingJar }
        $app = "$evidence/prefix-$case-$format-missing-app"
        $checked = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--source-root',$sourceRoot,'--java-dependency',$root,$missingSource) "prefix-$case-$format-missing-typecheck" 1
        $compiled = Invoke-Tool java @('-cp',$compilerCp,$compile,'--source-root',$sourceRoot,'--java-dependency',$root,'--out',$app,'--entry','app::run',$missingSource) "prefix-$case-$format-missing-compile" 1
        foreach ($failure in @($checked,$compiled)) {
            if (!$failure.Err.Contains("missing referenced class $prefix.Value in api.Missing.answer")) { throw 'Missing signature diagnostic lost' }
        }
        if (Test-Path -LiteralPath $app) { throw 'Missing signature published output' }
    }
    Move-Item -LiteralPath $missingJar -Destination "$evidence/released-prefix-$case-missing.jar"
    Move-Item -LiteralPath $prefixJar -Destination "$evidence/released-prefix-$case.jar"
}
# Reject the generated binary even when only a dependency method body references it.
$collisionSources = (New-Item -ItemType Directory -Path "$evidence/collision-sources").FullName
$collisionRoot = (New-Item -ItemType Directory -Path "$evidence/collision-classes").FullName
'package org.eclipse.ceylon.fenix.generated; public final class Program {public static long twice(long n){return n*2;}}' | Set-Content -Encoding utf8 "$collisionSources/Program.java"
'package demo; public final class Numbers {public static long twice(long n){return org.eclipse.ceylon.fenix.generated.Program.twice(n);}}' | Set-Content -Encoding utf8 "$collisionSources/Numbers.java"
$null = Invoke-Tool javac @('--release','25','-proc:none','-d',$collisionRoot,"$collisionSources/Program.java","$collisionSources/Numbers.java") 'collision-javac'
$collisionJar = "$evidence/collision.jar"
$null = Invoke-Tool jar @('--create','--file',$collisionJar,'-C',$collisionRoot,'.') 'collision-jar'
foreach ($case in @('direct','hidden')) {
    $collisionSource = "$evidence/collision-$case.ceylon"
    $code = if ($case -eq 'direct') {
        'import org.eclipse.ceylon.fenix.generated { Program } shared void run(){print(Program.twice(21));}'
    } else {
        'import demo { Numbers } shared void run(){print(Numbers.twice(21));}'
    }
    $code | Set-Content -Encoding utf8 $collisionSource
    foreach ($format in @('directory','jar')) {
        $root = if ($format -eq 'directory') { $collisionRoot } else { $collisionJar }
        $canonicalRoot = (Resolve-Path -LiteralPath $root).Path
        $app = "$evidence/collision-$case-$format-app"
        $failure = Invoke-Tool java @('-cp',$compilerCp,$compile,'--java-dependency',$root,'--out',$app,'--entry','run',$collisionSource) "collision-$case-$format" 2
        if ($failure.Out -ne '' -or !$failure.Err.Contains($canonicalRoot) -or !$failure.Err.Contains('org.eclipse.ceylon.fenix.generated.Program') -or !$failure.Err.Contains('!org/eclipse/ceylon/fenix/generated/Program.class:?:?: error:')) {
            throw 'Missing structured generated-binary collision diagnostic'
        }
        if (Test-Path -LiteralPath $app) { throw 'Generated-binary collision published output' }
    }
}
if (Get-ChildItem -LiteralPath $evidence -Directory -Filter '.fenix-staging-*') { throw 'Unexpected collision staging output' }
Move-Item -LiteralPath $collisionJar -Destination "$evidence/released-collision.jar"
# Milestone 5 text/effect acceptance uses only copied production launchers.
$textSources = (New-Item -ItemType Directory -Path "$evidence/text-sources").FullName
$textRoot = (New-Item -ItemType Directory -Path "$evidence/text-classes").FullName
@'
package demo;
public final class Reports {
    private static long count;
    public static void store(String path,String text){
        try {java.nio.file.Files.writeString(java.nio.file.Path.of(path),text);}
        catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
    public static long size(String text){return text.length();}
    public static boolean same(String a,String b){return a.equals(b);}
    public static long next(){return ++count;}
    public static boolean tick(String label){System.out.println(label);return true;}
    public static void mixed(String text,long n,boolean b){System.out.println(text+":"+n+":"+b);}
    public static long boom(){throw new IllegalArgumentException("ARGUMENT");}
    public static void fail(){throw new IllegalStateException("VOID BODY");}
    public static void done(){System.out.println("done");}
}
'@ | Set-Content -Encoding utf8 "$textSources/Reports.java"
$null = Invoke-Tool javac @('--release','25','-proc:none','-d',$textRoot,"$textSources/Reports.java") 'text-javac'
$textJar = "$evidence/text.jar"
$null = Invoke-Tool jar @('--create','--file',$textJar,'-C',$textRoot,'.') 'text-jar'
foreach ($format in @('directory','jar')) {
    $root = if ($format -eq 'directory') { $textRoot } else { $textJar }
    $source = "$evidence/text-$format.ceylon"
    $report = "$evidence/text-$format.txt"
    $reportLiteral = $report.Replace('\','\\')
    @'
import demo { R=Reports }
String text()=>"total: ``6*7``";
void finish()=>R.done();
shared void run(){
    R.store("REPORT",text());
    R.mixed("order: ``R.next()``",R.next(),false && R.tick("SKIPPED"));
    print(true || R.tick("SKIPPED")); print(R.next());
    print(R.same("😀e\{#0301}","😀e\{#0301}")); R.size("discard"); finish();
}
'@.Replace('REPORT',$reportLiteral) | Set-Content -Encoding utf8 $source
    $app = "$evidence/text-$format-app"
    $inputs = @('--java-dependency',$root,'--java-dependency',$processorJar)
    $null = Invoke-Tool java (@('-cp',$compilerCp,$typecheck) + $inputs + @($source)) "text-$format-check"
    $null = Invoke-Tool java (@('-cp',$compilerCp,$compile) + $inputs + @('--out',$app,'--entry','run',$source)) "text-$format-compile"
    if (Test-Path -LiteralPath $report) { throw 'Compilation executed report effect' }
    $run = Invoke-Tool java @('-cp',"$app/classes;$root",'org.eclipse.ceylon.fenix.generated.Program') "text-$format-run"
    if ($run.Out -ne "order: 1:2:false`ntrue`n3`ntrue`ndone") { throw "Text/order mismatch: $($run.Out)" }
    if ([Convert]::ToHexString([IO.File]::ReadAllBytes($report)) -ne '746F74616C3A203432') { throw 'Wrong UTF-8 report bytes' }
    if (Test-Path -LiteralPath "$app/classes/demo") { throw 'Bundled text dependency' }
    $bytecode = Invoke-Tool javap @('-c','-p','-classpath',"$app/classes",'org.eclipse.ceylon.fenix.generated.Program') "text-$format-javap"
    if ($bytecode.Out -notmatch 'demo/Reports.store:\(Ljava/lang/String;Ljava/lang/String;\)V') { throw 'Wrong String/void descriptor' }
    $missing = Invoke-Tool java @('-cp',"$app/classes",'org.eclipse.ceylon.fenix.generated.Program') "text-$format-missing-runtime" 1
    if ($missing.Err -notmatch 'NoClassDefFoundError: demo/Reports') { throw 'Missing text runtime not demonstrated' }
    $cases = [ordered]@{
        null='print(null);'
        optional='String? s="x"; print(s);'
        value='value x=R.done();'
        print='print(R.done());'
        operand='value x=R.done()+1;'
        argument='R.mixed("x",R.done(),true);'
        condition='if(R.done()){}'
        wrong='R.size(1);'
        arity='R.size();'
        named='R.size {arg0="x";};'
        callable='value f=R.store;'
        construct='value r=R();'
    }
    foreach ($case in $cases.Keys) {
        $badSource = "$evidence/text-$format-$case.ceylon"
        ('import demo {R=Reports} shared void run(){' + $cases[$case] + '}') | Set-Content -Encoding utf8 $badSource
        if ($case -in @('null','optional','value')) {
            $null = Invoke-Tool java (@('-cp',$compilerCp,$typecheck) + $inputs + @($badSource)) "text-$format-$case-check"
        }
        $badApp = "$evidence/text-$format-$case-app"
        $failure = Invoke-Tool java (@('-cp',$compilerCp,$compile) + $inputs + @('--out',$badApp,'--entry','run',$badSource)) "text-$format-$case-compile" 1
        if ($failure.Err -notmatch ':1:\d+: error:' -or $failure.Out -ne '') { throw 'Expected located source failure' }
        if (Test-Path -LiteralPath $badApp) { throw 'Text failure published output' }
    }
    foreach ($case in @('body','argument')) {
        $throwSource = "$evidence/text-$format-throw-$case.ceylon"
        $body = if ($case -eq 'body') {'R.fail(); R.done();'} else {'R.mixed("first",R.boom(),R.tick("LATER")); R.done();'}
        ('import demo {R=Reports} shared void run(){' + $body + '}') | Set-Content -Encoding utf8 $throwSource
        $throwApp = "$evidence/text-$format-throw-$case-app"
        $null = Invoke-Tool java (@('-cp',$compilerCp,$compile) + $inputs + @('--out',$throwApp,'--entry','run',$throwSource)) "text-$format-throw-$case-compile"
        $failure = Invoke-Tool java @('-cp',"$throwApp/classes;$root",'org.eclipse.ceylon.fenix.generated.Program') "text-$format-throw-$case-runtime" 1
        $expected = if ($case -eq 'body') {'IllegalStateException: VOID BODY'} else {'IllegalArgumentException: ARGUMENT'}
        if ($failure.Out -ne '' -or !$failure.Err.Contains($expected)) { throw 'Runtime failure/order changed' }
    }
}
if (Get-ChildItem -LiteralPath $evidence -Directory -Filter '.fenix-staging-*') { throw 'Unexpected text failure staging' }
Move-Item -LiteralPath $textJar -Destination "$evidence/released-text.jar"
# Raw annotation presence remains a source surface failure even without annotation classes.
$annotationRoot = (New-Item -ItemType Directory -Path "$evidence/annotation-classes").FullName
@'
package mark;
import java.lang.annotation.*;
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.TYPE,ElementType.METHOD,ElementType.PARAMETER,ElementType.TYPE_USE})
public @interface Mark {}
'@ | Set-Content -Encoding utf8 "$textSources/Mark.java"
$null = Invoke-Tool javac @('--release','25','-proc:none','-d',$annotationRoot,"$textSources/Mark.java") 'annotation-javac'
foreach ($case in @('owner','method','parameter','result')) {
    $body = switch ($case) {
        owner {'@mark.Mark public final class Annotated {public static void write(String s){} }'}
        method {'public final class Annotated {@mark.Mark public static void write(String s){} }'}
        parameter {'public final class Annotated {public static void write(@mark.Mark String s){} }'}
        result {'public final class Annotated {@mark.Mark public static String write(String s){return s;} }'}
    }
    ('package demo; ' + $body) | Set-Content -Encoding utf8 "$textSources/Annotated.java"
    $annotatedRoot = (New-Item -ItemType Directory -Path "$evidence/annotated-$case").FullName
    $null = Invoke-Tool javac @('--release','25','-proc:none','-cp',$annotationRoot,'-d',$annotatedRoot,"$textSources/Annotated.java") "annotated-$case-javac"
    $annotatedJar = "$evidence/annotated-$case.jar"
    $null = Invoke-Tool jar @('--create','--file',$annotatedJar,'-C',$annotatedRoot,'.') "annotated-$case-jar"
    $source = "$evidence/annotated-$case.ceylon"
    'import demo {Annotated} shared void run(){}' | Set-Content -Encoding utf8 $source
    foreach ($format in @('directory','jar')) {
        $root = if ($format -eq 'directory') { $annotatedRoot } else { $annotatedJar }
        $null = Invoke-Tool java @('-cp',$compilerCp,$typecheck,'--java-dependency',$root,$source) "annotated-$case-$format-check" 1
        $app = "$evidence/annotated-$case-$format-app"
        $failure = Invoke-Tool java @('-cp',$compilerCp,$compile,'--java-dependency',$root,'--out',$app,'--entry','run',$source) "annotated-$case-$format-compile" 1
        if ($failure.Out -ne '' -or $failure.Err -notmatch ':1:\d+: error:' -or (Test-Path -LiteralPath $app)) { throw 'Annotated surface failure classification/publication changed' }
    }
    Move-Item -LiteralPath $annotatedJar -Destination "$evidence/released-annotated-$case.jar"
}
# Successful/failed readers and javac must have closed every JAR handle.
Move-Item -LiteralPath $jar -Destination "$evidence/released-numbers.jar"
Move-Item -LiteralPath $processorJar -Destination "$evidence/released-processor.jar"
"Production Java interop acceptance passed: $count processes; copied five-JAR distribution; directory/JAR outputs 42; evidence: $evidence" | Tee-Object -FilePath "$evidence/result.txt"
