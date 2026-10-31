# 006 nullable text experiments and model evidence

Status: implementation in progress. The planning conversation created no durable
006 files; these notes begin with the implementation. Contract and sequence are
in [006](../../006-nullable-text-results.md) and its implementation brief.

Reuse 005's Probe.java and run.py as evidence of real bootstrap identity,
String? Java parameters, unchecked String results and the unsafe non-null
emitter counterexample. The old overlay uses pre-M5 anchors and is historical;
do not run it as a current production implementation or silently change it.

Required reproducible probes inspect real checked declarations and expression
types, unchecked state, original-declaration relationships, present/else and
GuardedVariable identities. Run against staged production jars with explicit
local Java fixture roots. No dependency code executes during these checks.
Commands, observations and limits will be appended after execution.

## Reproduce model inspection

From the project root, using the selected JDK 25 and provisioned dependencies:

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$probe = 'build/experiments/006-model'
New-Item -ItemType Directory -Force "$probe/deps" | Out-Null
'package demo; public final class Text {public static String read(){throw new AssertionError("MUST NOT EXECUTE");}}' | Set-Content "$probe/Text.java"
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$probe/deps" "$probe/Text.java"
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' specs/experiments/006-nullable-text/ModelProbe.java "$probe/deps"
```

Executed successfully on Windows/Temurin 25.0.4.1+1. Output retained in
`build/m6-model-probe.log`. No experiment overlay is used. The Java body throws
if executed; inspection completes without running it.

Observed invocation-local identities (not stable model IDs): raw #2 and copy #4
are String with unchecked=true; the Java read declaration #3 has genuine
bootstrap String identity and underlying java.lang.String. Present raw #5 is
String/unchecked=false with original #2. Its else view #7 is Nothing/unchecked=true,
also original #2. Optional local #9 is String?, with present #10 String and else
#11 Null. Post-guard copy #14 is a distinct GuardedVariable, String/unchecked=false,
original #4; it follows a returning else branch. No frontend model was rewritten.

An additional source-only CLI experiment compiled and ran optional forwarding,
new-binding captures of mutable text, null assignment and post-return narrowing,
printing `present` three times. An initial experiment using parenthesized type
syntax failed at parsing; Ceylon groups types with `<...>`, which is exercised
by the production source-only test. Existing frontend rejection of mutable
shorthand narrowing remains enforced.

The admission audit also checked `exists Object captured=text`: the frontend
accepts it as Object, so backend admission explicitly checks the present
declaration's actual String identity. This neighboring broader type is rejected,
rather than reinterpreted as String from the initializer's carrier.

## Copied-distribution execution

```powershell
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
```

The runner requires staging first; Python is test orchestration only. It copies
exactly five compiler JARs and the source launchers, clears ambient Java flags,
uses a fresh user home and argument-array subprocesses with timeouts, and keeps
per-process logs under a unique ignored build directory. Application JVMs have
only generated classes and the explicit runtime root. It does not modify staged
JARs, production code or imported sources, or read the sibling checkout.

Initial production run passed **26 processes**, evidence
`build/experiments/006-nullable-text/20261031-172338-5838cd5e/` and
`build/m6-cli-acceptance.log`. Both directory/JAR roots check and compile, then
separate present/absent launches verify exact UTF-8 output (tabs, CR/LF,
supplementary Unicode and combining text), empty lines, final-test read count,
unchecked copies, synthetic else null transport, Java null arguments and result
discard. Missing runtime roots fail natively; javap confirms String descriptors.
Three fence cases per format pass ordinary checking and fail compilation with
located UNSUPPORTED/no publication or staging.

Focused production validation initially found test-fixture errors (mutable
shorthand narrowing, invalid multiline-literal indentation, normalized stdout
newline expectation and a repeated release-check filename). They were corrected
without disabling any test. The subsequent focused JVM/model/policy run passed;
full final validation is recorded in PLAN. The first clean attempt also caught
a new nested-binding fixture using the reserved keyword `outer` as a local
name; it was corrected to `outside`, and final clean validation was restarted.
The failed attempt remains in `build/m6-clean-acceptance.log`.

The final runner passed **26 processes**, evidence
`build/experiments/006-nullable-text/20261031-173412-4d2c57c2/` and
`build/m6-final-cli.log`. It additionally counts transformations, proving the
present if initializer executes once (one transformation when present, zero
when absent). Production staging was freshly regenerated; no overlay is used.
Final clean validation passed 187 tests and the existing interop runner passed
190 processes; exact commands/logs and limits are recorded in PLAN 6.2.
These observations establish neither
OS-enforced network/filesystem isolation nor other-platform support.
