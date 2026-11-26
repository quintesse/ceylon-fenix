# M226 second checked Category membership default on native String

Implemented from closed M225 at `c79bfb5ba6f7bb8e9aa703ca9f2ce2d0b37571a0`.
[Contract](../../specs/r4-selected-string-contains-any.md) ·
[Baseline probe](../../specs/r4-selected-string-contains-any-handoff.md#executed-baseline-probe) ·
[Usage](../usage/jvm-language-library.md#build-the-selected-stringcontainsevery-runtime)

## 2026-11-26 implementation and focused validation

The verified export supplies the original checked `Category.ceylon` and
`String.ceylon` declarations and the original native `String.java`. The
companion generator checks both inherited slots on `Category<Object>`
and uses each checked loop's iterable parameter, element declaration,
formal membership call, condition polarity and Boolean returns. Both
defaults open one iterator and stop at the canonical `Finished` or
their first decisive membership result. The new native scalar and boxed
dispatch bodies are extracted at lines 1261–1266 and 3345–3348. Both
native methods use the M225 receiver-only companion accessor.
[Source provenance](../../IMPORTS.md#m226-second-selected-category-default-on-native-string)

The existing selected runtime and CLI paths accept either inherited
method on an exact String receiver with one exact String operand. They
pass the scalar receiver and a boxed String Character iterable to the
native bridge. The selection report attributes the new method to checked
line 103 and records its formal call at line 105, inherited slot and
native bridge ranges. The report and the JAR publish together through
the existing builder entry point.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.invokesLinkedNativeStringThroughCheckedCalls' --offline --no-build-cache --console=plain --max-workers=4
~~~

Both cases passed. The expanded linkage case builds once, compiles a
Ceylon program and a separate Java observer, and launches the relocated
classes and JAR together with `-Xverify:all` and `java.base`. The program
prints `true`, `false`, `true`, `false`, then `true`, `false`, `false`.
The Java observer's two guarded paths each open once and read twice.
One stops after finding a miss, and one stops after finding a matching
boxed substring. The next read would throw. The observer still checks
exhaustion, canonical Empty and defining origins. Separate bytecode
checks trace each static bridge through receiver boxing and the boxed
instance method to the companion, then verify its `invokeinterface`
callback. Each unsupported operand receives a located failure without
an application output. The tampered companion and changed native pin
are rejected, and the latter leaves the JAR and report intact. The
focused log and XML are in `build/m226/focused.log` and
`build/m226/focused/`.

## 2026-11-26 source preservation and reproducible product

~~~powershell
python build/m226/repro.py
~~~

Two source-only exports and differently named output directories
produced byte-identical `string.jar` and `selection.tsv`. The build
used the staged compiler and explicit local source exports. The CLI
suite stages its export from bundled resources. The three pinned
source files match the repository resources and both exports byte
for byte. The relevant pin and provenance records match.

The selected JAR retains 85 classes and 24 resources. All 108 indexed
payloads match their sizes and SHA-256 digests. The only payload
changes from M225 are `Category.class`, `Category$impl.class`,
`String.class`, and the Category binding, omission and entry-index
records. The report carries forward all 20 M225 emitted rows and adds
the checked `containsAny` companion binding. Its binding table matches
the JAR's record. The log lists each changed payload and source digest
at `build/m226/repro.log`.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `6066931a814f9715b8bdbab3d035e5a9f58942d8fc4c8b6a2e6243bc3feb63b1` |
| `selection.tsv` | `56d778492afd411cfcc611279f714bb7aa257be94b89989fbfcd946edebc69a6` |

~~~powershell
$runtime = (Resolve-Path 'build/m226/repro/first-output/string.jar').Path
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m226/order-app --entry run --language-runtime $runtime build/m226/evaluation-order.ceylon
New-Item -ItemType Directory -Force build/m226/order-relocated
Copy-Item $runtime build/m226/order-relocated/string.jar
Move-Item build/m226/order-app/classes build/m226/order-relocated/classes
java -Xverify:all --limit-modules java.base -cp 'build/m226/order-relocated/classes;build/m226/order-relocated/string.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The separate call-order probe printed the receiver marker, operand
marker and `true` once per method, in that order. The probe source,
output and companion disassembly are under `build/m226/`.

## 2026-11-26 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **578.4476243 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. All 694 cases passed freshly, including 99
CLI, 421 JVM and 174 checker tests with zero failures, errors or skips.
CLI tests finished last, followed by CLI check and compiler staging.
Test identities match M225. The expanded coverage is in the existing
relocated String and Category linkage case.

The before and after manifests match for all 942 frozen code, build
and fixture inputs, SHA-256
`a62535fdff8d54ef42e52dc8f982d494d1f5fd2d2f7ca4e4128461bf2fc4048b`.
The manifests, log, task timeline, XML and input and test deltas are
in `build/m226/completion/`.
[Feedback history](development-feedback.md#2026-11-26-m226-fresh-clean-validation)

## 2026-11-26 runtime growth review

M225 is both the preceding and batch-start clean baseline. The wrapper
was 10.737 seconds faster (1.82%). The expanded linkage case was 0.604
seconds slower (5.00%). No wrapper or individual case reached a growth
threshold. The unchanged controls had the following timings. JUnit
sums measure work across overlapping forks.
[M225 command and baseline reports](milestone-225-selected-string-contains-every.md#2026-11-26-fresh-clean-validation)

| Group | Cases | M225 JUnit seconds | M226 JUnit seconds | Median case delta |
| --- | ---: | ---: | ---: | ---: |
| Expanded String and Category linkage | 1 | 12.068 | 12.672 | +0.604 |
| Unchanged CLI | 98 | 559.476 | 549.173 | −0.051 |
| Unchanged JVM | 421 | 788.935 | 772.210 | −0.016 |
| Unchanged checker | 174 | 118.277 | 114.304 | −0.004 |

Separate runtime build and linkage controls were stable. Historical
String took 8.230 seconds versus 8.085, boxed Float took 8.545 versus
8.682, selected JVM leaves took 9.686 versus 9.855, and Contextual took
6.630 versus 6.650. The per-group summaries and comparison results
are in `build/m226/completion/timing.json`.

## 2026-11-26 independent review round 1

**APPROVED.** The reviewer matched all 942 frozen inputs and reused
the clean run. Independent checks audited the 108 indexed payloads,
source attribution and both bridge paths. An M225-compiled Ceylon
caller and a Java consumer compiled against the M225 selected JAR both
ran against the M226 runtime. The historical String profile retained
its ordinary call behavior and located unsupported membership calls.
The reviewer confirmed the timing comparison. Probe commands and
results are in `build/m226/review-round1/`.

## 2026-11-26 closure

The working and staged inputs matched all 942 paths in the approved
manifest `a62535fdff8d54ef42e52dc8f982d494d1f5fd2d2f7ca4e4128461bf2fc4048b`.
All 694 tests passed freshly offline in 578.4476243 seconds. M226 is
closed. M227 starts with the Array storage and descriptor probe.
[Clean validation](#2026-11-26-fresh-clean-validation) ·
[Approved batch](../../PLAN.md#approved-r42-batch--m226m228)
