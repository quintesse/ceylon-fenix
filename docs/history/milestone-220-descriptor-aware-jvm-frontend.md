# M220 descriptor-aware JVM language frontend

Implemented 2026-11-26 from `10ce58e0135d6c3efa12bec7566e826603cf1f66`.
Closed after independent round 2. [Approved R4.1 batch](../../PLAN.md#approved-r41-batch--m220m222) ·
[M220 contract](../../specs/r4-descriptor-aware-jvm-frontend.md)

## Descriptor and source selection

The investigation processed all 230 Ceylon streams at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. All 395 top-level
declaration sites matched the original path, line, syntax kind, identifier
and direct native annotation in the R4 declaration inventory. Those sites
contain 313 common declarations, 44 native headers, 19 explicit JVM
declarations and 19 JS declarations. The production result independently
reconciled all 395 top-level sites. Its nested sites include 371 named
headers, the two unnamed native constructors in Array and String, 80 JVM
declarations and 77 JS declarations. The 80 JVM declarations include 78
header-linked sites and two JVM-only members. The original line and syntax
inventory and the initial probe output are preserved in the
[R4 evidence](r4-inventory.md) and `build/m220/investigation/`.

The production `VerifiedLanguageSourceSet.check(Path)` accepts a local
source export and resolves only pinned paths beneath it. The public API
reads the 230 Ceylon sources and 27 Java counterpart blobs. The 24 Ceylon
contract units retain semantic declarations, while their pinned Java
counterparts supply the implementation selection. The other 199 units
supply Ceylon implementations. This includes
`vmArguments_.java`, the three Boolean files and both Tuple files.
The checked declaration inventory keeps inherited common header members
such as `operatingSystem.name`, chooses the JVM `newline` and `version`
bodies with their header links, and omits JS subtrees including their
unannotated nested declarations. The private JVM `NativeMap.m` and the
JVM-only `StringBuilder` setter are selected without a header.

The pinned module descriptor supplies `ceylon.language/1.3.4-SNAPSHOT`,
namespace `maven`, group `org.ceylon-lang` and the sole native JVM
`java.base "7"` import. The import keeps its original declared version and
binds to the installed `jrt:/java.base`. The six original package
descriptors place declarations into the matching module and package.
An external-module semantic check reported error 402 at line 1, column 8
for importing from private `ceylon.language.impl` and admitted the shared
`ceylon.language.serialization` import.

The test constructs its source export in a temporary directory from 208
existing resources and 49 byte-identical additional fixtures. It verifies
all 257 digests, exercises the public path API and reports changed and
missing pinned paths through independent negative cases. The checker
and test need no sibling checkout or downloaded module. Ordinary
application checking still rejects the reserved `ceylon.language`
package, descriptor syntax in source batches and implicit imports of
trusted JVM bindings. The existing bounded bootstrap tests pass.
[Source provenance](../../IMPORTS.md#m220-descriptor-aware-jvm-source-selection)

## Whole unit results

The following whole original units checked cleanly. JDK module ownership
and the declaration identity at each use were verified against local
JDK 25 symbols.

| Original unit | Line | Bound owner, member, and JVM descriptor |
| --- | ---: | --- |
| `identityHash.ceylon` | 22 | `java.lang.System.identityHashCode (Ljava/lang/Object;)I` |
| `infinity.ceylon` | 29 | `java.lang.Double.POSITIVE_INFINITY D` |
| `operatingSystem.ceylon` | 84 | `java.lang.System.lineSeparator ()Ljava/lang/String;` |
| `parseFloat.ceylon` | 224 | `java.lang.Double.parseDouble (Ljava/lang/String;)D`, declared `java.lang.NumberFormatException` |
| `formatFloat.ceylon` | 258 | `java.lang.Math.log10 (D)D` |

Of the 223 declaration units, 215 passed. The eight remaining units
account for 152 semantic errors, all in previously identified units.
The full unit result remains open through M221 and M222.

| Remaining unit | Errors |
| --- | ---: |
| `Contextual.ceylon` | 9 |
| `StringBuilder.ceylon` | 76 |
| `StringTokens.ceylon` | 10 |
| `process.ceylon` | 17 |
| `runtime.ceylon` | 9 |
| `serialization/NativeDeque.ceylon` | 8 |
| `serialization/NativeMap.ceylon` | 16 |
| `system.ceylon` | 7 |

## 2026-11-26 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageSourceSetTest' --tests '*VerifiedLanguageDescriptorsTest' --tests '*BootstrapTest' --tests '*TypecheckerTest' --offline --console=plain --max-workers=4
~~~

All 22 focused tests passed. The log and test XML are under
`build/m220/focused/`.

## 2026-11-26 fresh incremental validation

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **558.7978574 seconds**. All 691 tests ran
freshly and passed, including 96 CLI, 421 JVM and 174 typechecker tests.
There were no failures, errors or skips. The three additional tests exercise
whole-source and platform selection, input pin failures, and ordinary
application admission. The existing 688 test identities are present.
The host was Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1
and Gradle 9.2.1 with four workers. All 934 frozen source, build and
fixture inputs matched manifest SHA-256
`4f98e3a5929b4a7f0ac4be8a26a0e2a74aecc892354278cf036c22a6fddf7fe5`.
The wrapper log, input comparisons and XML reports are under
`build/m220/completion/`.

## 2026-11-26 runtime growth review

M219 is both the preceding milestone and the M220–M222 batch baseline.
It ran the same wrapper on the same host and JDK in 527.1085555 seconds.
M220 grew by **31.6893019 seconds (6.01%)**. CLI finished last at
+558.602 seconds. Its first case started at +4.303 seconds, versus
+1.626 seconds in M219. M220 recompiled the downstream JVM and CLI
projects and restaged the parser distribution before its
tests started. The checker completed at +116.162 seconds and the JVM
suite at +343.548 seconds.

| Cases | Count | M219 summed seconds | M220 summed seconds | Median paired difference |
| --- | ---: | ---: | ---: | ---: |
| Unchanged CLI | 96 | 525.284 | 554.289 | +0.145 |
| Unchanged JVM | 421 | 756.149 | 796.157 | +0.057 |
| Unchanged checker | 171 | 106.507 | 111.017 | +0.001 |

All five CLI test classes slowed, including parser-only witnesses.
The 58 CLI cases starting after +325 seconds in M219 accumulated
9.323 extra seconds and 51 of them slowed. Both checker suites had
finished well before those cases. No existing case crossed the
individual threshold against M219, and none of the new cases crossed
the peer threshold.

| New checker case | Seconds | Peer median | Peers |
| --- | ---: | ---: | --- |
| Whole JVM source set | 2.221 | 1.855 | Bounded native JVM declaration selection, runtime object merge and bad member/body rejection |
| Missing or changed originals | 0.079 | 0.317 | Bootstrap resource and library pin rejection |
| Ordinary admission | 0.813 | 0.480 | Bootstrap real-types check and application descriptor rejection |

The historical M203 incremental wrapper took 527.9467171 seconds.
The accumulated Float test took 13.935 seconds in M203, 22.041 in M219,
and 25.240 in M220. The M219 milestone previously attributed the
accumulated change to the expanded witness workload. The M220 Float
witness source and JVM backend inputs are identical. The isolated
staged-compiler comparison examines the remaining timing difference.
[M219 review](milestone-219-complete-float-witness-replay.md#2026-11-26-matched-runtime-growth)

### Matched staged compiler measurements

The matched test switched only the typechecker JAR at the same staged
path. CLI, JVM, model and ANTLR JAR hashes stayed fixed. The M219 JAR
came from the source-only replay of the accepted production inputs.
An entry-by-entry comparison identified the M220 frontend additions,
the trusted-platform constructor refactor and two generated parser class
entries. Normalizing the single embedded absolute grammar path in each
of the generated classes made those class entries byte-identical.

The same three maintained CLI tests ran with actual compiler subprocesses,
independent compilation, packaged launches and runtime ownership checks.
Compiler variants ran in M219, M220, M220, M219 order.
All 12 case executions passed.

| Wrapper or case seconds | M219 first | M220 first | M220 second | M219 second |
| --- | ---: | ---: | ---: | ---: |
| Wrapper | 61.213 | 60.078 | 59.878 | 59.754 |
| Complete Float producer/consumer | 24.081 | 23.044 | 22.907 | 22.898 |
| Byte producer/consumer | 26.905 | 26.908 | 26.888 | 26.870 |
| Boxed Float owner | 8.499 | 8.500 | 8.529 | 8.419 |

Switching back to M219 reproduced the early-to-late decrease. Its
wrapper dropped 1.460 seconds and its Float case dropped 1.183 seconds
with the same staged bytes. The two M220 wrappers fall within the M219
range, and the Byte and boxed Float controls vary by 0.038 and 0.110
seconds across all four runs. Switching to the M220 staged compiler
did not reproduce the full-suite slowdown. The compiler path inspection,
spread across otherwise unchanged suites, the downstream restaging, and
the matched measurements attribute the signal to run-to-run variation
and incremental setup. The round-1 timing investigation used the
frozen production and test inputs. The init script, commands, stage hashes, XML and
measurements are recorded under `build/m220/matched-compiler/`
and `build/m220/matched.gradle`.

## 2026-11-26 Independent review round 1

**CHANGES REQUIRED.** The 934 working inputs matched the frozen SHA-256
`4f98e3a5929b4a7f0ac4be8a26a0e2a74aecc892354278cf036c22a6fddf7fe5`.
The review independently checked all 257 upstream blob hashes, the 24
counterpart mappings, and the 691 fresh XML results. A JDK 25 probe used
the public path API from the staged typechecker JAR. It confirmed 215 of
223 units passed, all five JDK uses resolved, and all 152 errors fell
outside excluded JS branches. A malformed extra file was ignored, a
missing Java counterpart identified its pinned path, and ordinary
applications retained both normal admission and trusted import refusal.

**P2. Common members in a replaced native header can be reported as JVM
implementations.** A comparison of 114 direct header body declarations
against the original JVM merge rule found five mismatches. In
`StringTokens.ceylon`, the header's `str`, `separator`,
`discardSeparators`, `groupSeparators` and `limit` at lines 14–18 are
reported as `CEYLON` alongside their JVM declarations at lines 155–159.
The original JVM branch declares those initializer parameters itself.
Common signature sites under replaced headers are also reported as
`CEYLON`, including `Contextual.Element`, `Contextual.Using.newValue`,
and the `NativeMap` type parameters. The disposition condition uses the
direct `HEADER` annotation and misses common children of the header.
Keep replaced signatures and declarations as contracts, and keep
unreplaced implemented defaults such as `operatingSystem.name` and
`operatingSystem.string` as Ceylon sites. Verify the affected sites
through the public result and run fresh completion on the fixed inputs.

The 31.689-second wrapper increase met the timing investigation threshold.
The matched staged compiler measurements accounted for the signal as
variation on this candidate. The two M220 wrappers were within the M219
range, the Float case was faster with M220 than in the first M219 control
and essentially equal to the closing M219 control, and Byte and boxed
Float varied by at most 0.110 seconds. The candidate introduces no
whole-source traversal into the application or bounded bootstrap paths.
The review scripts and probe output are in `build/m220/review-round-1/`.

## 2026-11-26 independent round 1 and fix

Round 1 found five native header body declarations in
`StringTokens.ceylon` lines 14–18 incorrectly marked as selected
Ceylon implementations. The JVM alternate supplies its own
initializer declarations at lines 155–159. The review also
identified header signature duplicates in `Contextual.ceylon` and
`NativeMap.ceylon`. The maintained acceptance case reproduced the
`StringTokens.str` failure on the round-1 candidate.

The selector now uses the legacy `NativeUtil.mergeStatements` result
for model-linked JVM alternates. A paired header contributes only its
merged default statements and their descendants. Header signatures and
replaced statements stay as contracts. The selection retains common
`operatingSystem.string` and `operatingSystem.name` from the header.
The independent probe compared 114 direct body declarations with the
legacy JVM merge and found zero differences after the fix. The full
production output changed nine dispositions from Ceylon to contract,
including the five initializer declarations, two declarations in
`Contextual.ceylon` and two type parameters in `NativeMap.ceylon`.
All other branch records, diagnostics and platform uses matched
round 1.

All 22 focused tests passed using the same command as the original
focused validation. The failing reproduction, passing XML, probe
and full inventory delta are under `build/m220/round-2/`.

## 2026-11-26 round-2 fresh incremental validation

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **548.241359 seconds** on the same Windows 11
Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
configuration as round 1. All 691 tests ran freshly and passed.
There were 96 CLI, 421 JVM and 174 checker tests, with no failures,
errors or skips. The whole-source case gained the nine branch
regressions and the inherited `operatingSystem.string` assertion.
Test identities match round 1. Of 934 frozen inputs, only
`LanguageJvmDeclarations.java` and `VerifiedLanguageSourceSetTest.java`
differ from round 1. The round-2 inputs retained SHA-256
`a5ae502b49cb6624d0ecffa6cb35bf6a751758493ba7add93145fdec35a66a9e`.
The wrapper log, XML and both input comparisons are under
`build/m220/round-2/completion/`.

The CLI cases finished last at +548.046 seconds. The wrapper was
10.556 seconds faster than round 1 and 21.133 seconds slower than
M219. The first CLI case began at +1.910 seconds, compared
with +4.303 in round 1 and +1.626 in M219. The more limited round-2
change reused the previous JVM and CLI compiled outputs and
restaged the parser distribution. The expanded whole-source
case took 2.196 seconds against 2.221 in round 1 and a current
peer median of 1.627 seconds. Neither it nor any existing case
crossed the individual thresholds against round 1 or M219.

The 96 unchanged CLI cases accumulated 546.116 seconds against
554.289 in round 1 and 525.284 in M219. The median paired difference
was −0.013 versus round 1 and +0.135 versus M219. The 421 unchanged
JVM cases accumulated 780.926 seconds against 796.157 in round 1 and
756.149 in M219. The existing 171 checker cases accumulated
110.359 seconds against 106.507 in M219. These sums measure
work and reflect overlapping test workers. The 21.133-second
wrapper increase against the batch baseline motivates the exact
round-2 staged compiler confirmation below.

### Round-2 timing confirmation

The fixed candidates replayed the same three matched CLI cases with the
typechecker JAR as the only staged substitution. The M219 baseline
and four fixed companion JAR hashes matched the round-1 comparison.
The round-2 typechecker JAR digest was
`52e8c55a1378327373249aa109330b788875af3f83ad5734fb04def1e5f71c59`.
All six cases passed.

| Wrapper or case seconds | M219 | M220 round 2 |
| --- | ---: | ---: |
| Wrapper | 60.798 | 59.690 |
| Complete Float producer/consumer | 24.109 | 23.075 |
| Byte producer/consumer | 26.588 | 26.614 |
| Boxed Float owner | 8.462 | 8.414 |

In the broader run, 86 of the 96 unchanged CLI cases were slower
than M219. The 58 CLI cases starting at or beyond +325 seconds in M219
accounted for 5.700 additional seconds, with 49 slower cases. The checker
had completed earlier. The exact round-2 compiler substitution did not
reproduce the broader slowdown. The repeated round-1 reversal,
round-2 confirmation, unchanged suite controls and earlier staging
difference account for the timing signal. Reports are in
`build/m220/round-2/matched-compiler/` and
`build/m220/round-2/completion/growth-bands.txt`.

## 2026-11-26 Independent review round 2

**APPROVED.** The 934 working inputs matched SHA-256
`a5ae502b49cb6624d0ecffa6cb35bf6a751758493ba7add93145fdec35a66a9e`.
Only the declaration selector and its test changed between review rounds.
The public staged compiler reproduced the maintained inventory and
fixed all nine round-1 dispositions. The independent comparison
with the original JVM header merge matched all 114 body declarations.
Both operating-system defaults remained active. All other inventory
rows, diagnostic output and the five JDK bindings matched round 1.
The staged API again confirmed ordinary application admission, trusted
import refusal and exclusion of unpinned files. Probe results are in
`build/m220/review-round-2/`.

The prescribed offline wrapper exited 0 in **548.241359 seconds**.
The three participating tasks executed freshly and all 691 tests
passed. Test identities matched round 1. The expanded whole-source
case took 2.196 seconds, down from 2.221. The +21.133-second wrapper
difference against M219 met the investigation threshold. The exact
staged JARs and matched XML confirmed 59.690 seconds for M220 versus
60.798 for M219, with a 1.034-second improvement on the Float case
and changes of at most 0.048 seconds on the two controls. The
round-1 reversal and round-2 matched result account for the remaining
wrapper timing signal as variation. The runtime growth finding is closed.

## 2026-11-26 closure

Independent round 2 approved M220 and closed the runtime growth finding.
All 934 frozen source, build and fixture inputs matched the approved
SHA-256 manifest
`a5ae502b49cb6624d0ecffa6cb35bf6a751758493ba7add93145fdec35a66a9e`.
The fresh offline suite passed all 691 tests in 548.241359 seconds.
The descriptor-aware frontend checks 215 of the 223 declaration units,
including all five approved M220 units. The eight remaining units and
152 diagnostics stay open for M221 and M222. M221 is next in the
[approved R4.1 batch](../../PLAN.md#approved-r41-batch--m220m222).
