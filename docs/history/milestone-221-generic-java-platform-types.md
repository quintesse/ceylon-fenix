# M221 generic Java types in the trusted JVM frontend

Implemented 2026-11-26 from M220 at
`3fe729b7b71fcc2e1cf7e4bf7d156d4ebe98d03e`. Closed after independent round 1. [Approved R4.1 batch](../../PLAN.md#approved-r41-batch--m220m222) ·
[M221 contract](../../specs/r4-generic-java-platform-types.md)

## Investigation and implementation

The bounded prototype read real JDK 25 declarations using the local
javac symbol reader and ran the original 223 declaration units together.
Its three M221 units checked cleanly. The original syntax and probe
output are under `build/m221/investigation/`.

Production reads the selected generic and M220 static symbols in one
closeable javac task. It detaches owner kind, parameter names and
selected generic supertype edges. It matches members against their
public erased JVM descriptors, and obtains the generic callable
signature relative to the receiver with `Types.asMemberOf`. Owner
type variables detach by declaration identity and slot. The checker
projects them into its invocation-local Java models with invariant,
non-reified parameters and substituted Ceylon types at the use site.

`ThreadLocal<T>`, `HashMap<K,V>` and `ArrayDeque<E>` each project
the public zero-argument constructor. `ArrayDeque<E>` satisfies the
projected `Deque<E>` with the same type argument. The inherited
`Deque.empty` property records the erased method `()Z` and its
actual declaring owner `java.util.Collection`. The chosen Java
reference results retain unchecked-null information. The projection
shares owner and member binding with the bounded platform model.
Ordinary application batches retain their existing import rules. No
pinned Ceylon or Java bytes changed and no new original sources were
imported.

## Whole unit results

| Original unit | Resolved JDK use sites | Checked generic behavior |
| --- | ---: | --- |
| `Contextual.ceylon` | 7 | `ThreadLocal<Element>` construction and its get, set and remove calls. A get result uses the original source `Element` parameter. |
| `serialization/NativeMap.ceylon` | 13 | `HashMap<Key,Element>`, its map operations and the result types of `Collection<Element>.iterator()` and `Set<Key>.iterator()`. Each `next()` resolves to the corresponding original source type parameter. |
| `serialization/NativeDeque.ceylon` | 5 | `ArrayDeque<Anything>` construction, assignability to `Deque<Anything>`, add and poll methods, and the inherited isEmpty property. |

All seven descriptors and 257 pinned files are still verified. All
five M220 units still pass. The production comparison retained all
2,198 declaration inventory rows and all five existing static bindings.
Of 223 declaration units, 218 now check cleanly and 120 errors remain in
five files.

| Remaining unit | Errors |
| --- | ---: |
| `StringBuilder.ceylon` | 76 |
| `StringTokens.ceylon` | 10 |
| `process.ceylon` | 17 |
| `runtime.ceylon` | 9 |
| `system.ceylon` | 8 |

The Java collection projection makes `java.util` visible in the same
module. In `system.ceylon`, the previous missing-package error is
replaced by individual unavailable `TimeZone` and `Locale` import
errors. These are part of the existing M222 work. No additional unit
reported errors. The production inventory with all diagnostics and
bindings is in `build/m221/production-inventory.tsv`.

## 2026-11-26 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageSourceSetTest' --tests '*VerifiedLanguageDescriptorsTest' --tests '*BootstrapTest' --tests '*TypecheckerTest' --offline --console=plain --max-workers=4
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageSourceSetTest' --offline --console=plain --max-workers=4
~~~

The first invocation passed 22 tests. The second passed the three
maintained source-set cases with the final rejection assertions. The
expanded whole-source case accepts correct iterator and deque assignments
and a typed ThreadLocal value. It rejects both iterator key/value swaps,
an incompatible deque assignment, a ThreadLocal assignment of the wrong
argument type, an out-of-scope constructor overload and interface
construction. The ordinary application test rejects implicit HashMap
binding alongside the existing Java and reserved-package regressions.
Focused logs and final source-set XML are under `build/m221/focused/`.

## 2026-11-26 fresh incremental validation

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The exact wrapper exited 0 in **544.6511516 seconds**. All 691 tests
ran freshly and passed, including 96 CLI, 421 JVM and 174 checker
tests. No failures, errors or skips were reported, and test identities
match M220. The sole new build input is the detached Java generic
symbol reader. The existing whole-source and ordinary application
cases gained the new acceptance and rejection assertions. All 935
frozen source, build and fixture inputs retained SHA-256
`ae80aef812ae7b460e55fea1125bbc0fd75c4fe0032a36078a6a264fcbb57132`.
The host was Windows 11 Pro 26200 on Ryzen 9 5950X with Temurin
25.0.4.1+1 and Gradle 9.2.1, using four workers. The logs, XML, and
input comparisons are under `build/m221/completion/`.

## 2026-11-26 runtime growth review

The CLI finished last at +544.453 seconds. The JVM tests completed
at +339.197 seconds and the checker at +113.246. The wrapper was
3.590 seconds faster than the accepted M220 run of 548.241359 seconds.
The M219 batch-start wrapper took 527.1085555 seconds. The remaining
17.543-second increase (3.33%) crossed the batch threshold. CLI began
at +5.200 seconds, compared with +1.626 for M219 and +1.910 for M220.
The public Java model changes triggered downstream Java compilation
and parser staging before CLI testing. No case crossed the growth
threshold against M220 or M219.

| Case or suite work | M219 seconds | M220 seconds | M221 seconds |
| --- | ---: | ---: | ---: |
| Existing 96 CLI cases | 525.284 | 546.116 | 539.236 |
| Existing 421 JVM cases | 756.149 | 780.926 | 777.900 |
| Existing 171 checker cases | 106.507 | 110.359 | 107.959 |
| Whole-source case |  | 2.196 | 2.061 |
| Ordinary application case |  | 0.831 | 0.843 |

The CLI median paired change was +0.047 seconds against M219 and
−0.041 seconds against M220. The expanded whole-source case took
0.135 seconds less than in M220 and 0.413 more than the 1.648-second
median for bounded native semantic checking and negative platform
binding tests. Complete Float witness replay took 22.835 seconds
against 23.049 in M220 and 22.041 in M219. The larger increase from
M203 remains attributable to the earlier expanded Float witness.
[M219 timing reconciliation](milestone-219-complete-float-witness-replay.md#2026-11-26-matched-runtime-growth)

### Matched staged compiler measurements

The matched run changed only the typechecker JAR in the same staged
directory. The CLI, JVM, model and ANTLR hashes were fixed. It used
the accepted M219 and M220 stage artifacts and the exact M221
typechecker JAR with SHA-256
`e9faaab332d8ccc5c67fab0830e9bb3a1d403a796e6df34a50e9a94422d87194`.
The three maintained CLI cases kept real subprocesses, independent
compilation, packaged launches and runtime owner checks. The order was
M219, M221 and M220. All nine case executions passed.

| Wrapper or case seconds | M219 | M221 | M220 |
| --- | ---: | ---: | ---: |
| Wrapper | 60.341 | 58.718 | 58.636 |
| Complete Float producer/consumer | 23.693 | 22.558 | 22.486 |
| Byte producer/consumer | 26.599 | 26.234 | 26.231 |
| Boxed Float owner | 8.317 | 8.320 | 8.352 |

M221 was 0.082 seconds slower than M220 in the matched wrapper and
1.623 seconds faster than M219. The selected full-suite CLI cases
started later after the changed downstream compilation and staging.
The remaining full-suite change was distributed across 77 of 96
unchanged CLI cases. Of the 58 CLI cases starting after +325 seconds
in M219, 42 were slower and they accumulated 2.185 extra seconds
after the checker had finished. The matched substitution, the
independently reviewed M220 reversal and the widely spread changes
support run-to-run variation and incremental setup as the source of
the batch timing signal. The matched commands, stage hashes and XML
are under `build/m221/matched-compiler/`. The full comparison is in
`build/m221/completion/timing.json` and `growth-bands.txt`.

## 2026-11-26 Independent review round 1

**APPROVED.** The 935 working inputs matched SHA-256
`ae80aef812ae7b460e55fea1125bbc0fd75c4fe0032a36078a6a264fcbb57132`.
The independent staged compiler run verified all 257 pinned byte
streams and checked 218 of 223 units cleanly. All 2,198 branch records
and five previously bound uses matched M220. The three new whole
units report 25 bindings. The remaining five units have 120 errors.

JDK 25 reflection matched all seven detached owners and 20 exact
selected members, including the three zero-argument constructors
and the inherited `Collection.isEmpty()Z` declaring owner. The
projected model retained eight invariant, non-reified owner
parameters with `Anything` bounds and unchecked-null markers on
reference results. A semantic probe accepted guarded reference
results, inherited deque property access and the correct map
arguments. It rejected wrong key and value types, an incompatible
deque argument, an invariant type conversion and wrong type arity.
Ordinary application batches still checked normally and refused
implicit Java imports before and after the trusted check. The review
scripts and results are in `build/m221/review-round-1/`.

All 691 tests ran freshly in **544.6511516 seconds** with zero failures,
errors or skips. Case identities matched M220. The +17.543-second
M219 wrapper difference triggered review even though M221 improved
3.590 seconds over M220. The exact staged JAR comparison yielded
58.718 seconds for M221, 58.636 for M220 and 60.341 for M219. M221's
largest change from M220 was +0.072 seconds on the complete Float
case. The verified controls, prior same-candidate reversal and
downstream staging in the full run account for the batch timing
signal. The runtime growth finding is closed.

## 2026-11-26 closure

Independent round 1 approved M221 and closed the runtime growth finding.
All 935 frozen source, build and fixture inputs matched the approved
SHA-256 manifest
`ae80aef812ae7b460e55fea1125bbc0fd75c4fe0032a36078a6a264fcbb57132`.
The fresh offline suite passed all 691 tests in 544.6511516 seconds.
The trusted JVM frontend checks 218 of the 223 original declaration
units cleanly. The five remaining files have 120 diagnostics and
form the final frontend work in M222.
[Approved R4.1 batch](../../PLAN.md#approved-r41-batch--m220m222)
