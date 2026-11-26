# M227 selected native nullable Array and live List tail

## 2026-11-26 implementation

The existing selected mixed build reads the verified Array.java counterpart
from the explicit export alongside String.java. The constructor retains the
caller’s `Integer|Null` descriptor and selects boxed `Integer[]` storage.
The native producer reads through Finished, the native sized List route uses
one size read and exactly that many cursor reads, and the native Array route
copies storage. The selected Array retains native empty, size, indexing,
iterator and mutation behavior. Its `getRest()` calls the generated
`List$impl` through the native accessor.

The List companion shares checked body validation and the generic tail with
the earlier Float projection. The selected product keeps its invariant JVM
`List<Element>` return and existing interface method descriptors. Its
Sublist cursor calls a private rendering of the checked outer
`getElement`. The selected descriptor projection adds the null-admission
test for its existing nominal and union carriers. The cursor advances
through the captured inclusive bounds and fetches each element from the
original owner. Empty results and exhausted cursors use the canonical
runtime singletons.

The separate Java consumer compiles against the published JAR and moves
with that JAR to the relocated launch directory. It verifies loader origins
under full bytecode verification with `java.base`, exact iterator calls
for both producer contracts, both descriptor orders, the component class
and retained descriptor identity, null positions, live views and
preexisting cursors, independent copied storage and bounds assertions.
It also verifies the checked null assertion and its postincrement through
the companion with a non-null descriptor. Bytecode assertions cover the
native-to-generated dispatch and the indexed interface call. The combined
case retains the original String and Category behaviors and rejects a
modified native String input, a modified Category class and a modified
Array class. Missing native Array input remains covered by the explicit
source selection rejection case.
[Contract](../../specs/r4-selected-nullable-array.md) ·
[Scope probe](milestone-227-selected-array-sequence-probe.md)

### Source preservation and reproducible product

Both explicit source exports use revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The checked Array.ceylon,
List.ceylon and native Array.java in each export match the repository pins
byte for byte. The builder reads the export and established bundled JVM
support. The repeat-build script runs from a directory inside
`build/m227/repro/` with only the staged compiler classpath and its two
explicit source export arguments.

The generated Array keeps the pinned native reference-storage branches,
including the copy dispatch, iterator and assertion messages. It uses
the existing selected union equality for bounded component selection
and the selected JVM List/Iterable parent declarations. The binding
record names the native source ranges, the checked List bodies and
JVM slots, and the descriptor null-admission adaptation. Whole-library
Array metadata, alternate constructors, general storage, immutable
sequence materialization and other List slots remain open.

Both products contain 90 classes and 25 resources. All 114 indexed
payloads match their recorded lengths and hashes. Five classes were
added for Array, its iterator, the companion, Sublist and its cursor.
The selected descriptor class and provenance, omission and entry
index records changed. The added bindings record matches its
selection-report section. The report retains the prior 21 emitted
branches and adds ten Array and List declarations. Sublist
specifier-statement refinements are detailed in the binding table.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `b7a83f264d6fcbf796f0233afa3d7e3a03ea88b59754153632c1966d2ecc598c` |
| `selection.tsv` | `d4cea2986e53f453dc15ee2f63cf7c1ddb4990c4544e0433854461b7d8848d96` |

~~~powershell
$first = 'build/m227/repro/first-export'
$second = 'build/m227/repro/second source export'
$builder = 'org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder'
java -cp 'cli/build/parser/lib/*' $builder --selected-string-contains-every $first build/m227/repeat-first
java -cp 'cli/build/parser/lib/*' $builder --selected-string-contains-every $second build/m227/repeat-second
foreach ($name in 'string.jar', 'selection.tsv') {
    Get-FileHash "build/m227/repeat-first/$name", "build/m227/repeat-second/$name"
}
~~~

The observed repeat runs took 5.217 and 5.345 seconds. Their inputs,
outputs and entry-by-entry evidence are under `build/m227/repro/` and
`build/m227/repro.log`.

### Focused feedback

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --offline --console=plain --max-workers=4
~~~

Both focused invocations passed. The Float case covers the existing
indexed and native Array products and their pinned artifact and relocated
execution assertions. The final run of the expanded linkage case took
12.717 JUnit seconds.

A fresh ordinary Ceylon compile of the probe's `Array(values).sequence()`
example with `{Integer?*}` against the M227 JAR printed `3, 1, -1, 3`
under `-Xverify:all --limit-modules java.base`. The witness uses the
existing application-side Array and sequence representation. The Java
consumer supplies the native storage and tail execution evidence.

~~~powershell
$runtime = (Resolve-Path 'build/m227/repro/first-output/string.jar').Path
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m227/ordinary --entry run --language-runtime $runtime build/m227/investigation/app.ceylon
java -Xverify:all --limit-modules java.base -cp "build/m227/ordinary/classes;$runtime" org.eclipse.ceylon.fenix.generated.Program
~~~

## 2026-11-26 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **567.1192077 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. The same 694 cases as M226 executed freshly
with zero failures, errors or skips. The CLI, JVM and checker suites
ran 99, 421 and 174 tests, respectively. CLI tests finished last,
followed by CLI check and compiler staging.

The before and after manifests match all 944 frozen code, build and
fixture inputs at SHA-256
`da8096ac1a6e0faad6d4ed458cc1227a4b1eba9a08c8d06732dffadf6f860151`.
The base revision is `2f65f1331867db34133cec7f19891d0fbc65faf5`.
The manifests, log, task timeline, XML and input and test deltas
are under `build/m227/completion/`. The selected linkage case adds
the native Array producer/copy and live List tail coverage across a
separately compiled and relocated Java caller.
[Feedback history](development-feedback.md#2026-11-26-m227-fresh-clean-validation)

## 2026-11-26 runtime growth review

The wrapper ran 11.328 seconds faster than the preceding M226 run
(1.96%) and 22.066 seconds faster than the batch-start M225 run (3.75%).
CLI was the last test task in all three runs. The expanded linkage
case took 12.661 JUnit seconds, 0.011 less than M226 and 0.593 more
than M225. No wrapper or individual case reached an investigation
threshold. JUnit sums measure work across overlapping forks.
[M226 baseline](milestone-226-selected-string-contains-any.md#2026-11-26-fresh-clean-validation) ·
[M225 baseline](milestone-225-selected-string-contains-every.md#2026-11-26-fresh-clean-validation)

| Group | Cases | M225 JUnit seconds | M226 JUnit seconds | M227 JUnit seconds | Median case delta to M226 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 12.068 | 12.672 | 12.661 | −0.011 |
| Unchanged CLI | 98 | 559.476 | 549.173 | 537.148 | −0.089 |
| Unchanged JVM | 421 | 788.935 | 772.210 | 762.854 | −0.016 |
| Unchanged checker | 174 | 118.277 | 114.304 | 112.864 | 0.000 |

The unchanged linkage peers also finished faster than M226. Historical
String took 8.047 seconds versus 8.230, boxed Float took 8.328 versus
8.545, selected leaves took 9.530 versus 9.686, Contextual took 6.485
versus 6.630 and Float's independent consumer took 22.938 versus 24.016.
The detailed comparisons against both baselines are in
`build/m227/completion/timing.json`.

## 2026-11-26 implementation handoff

M227 is ready for independent review on the frozen working tree. The
runtime and selection report are in `build/m227/repro/first-output/`.
Review the binding, provenance and omission deltas, the published Array
and List slots, the relocated observer and the timing comparison.
M228's checked ArraySequence view and native snapshot and M229's
checked Iterable.sequence() remain separate milestones.

## 2026-11-26 independent review round 1

**APPROVED.** The reviewer matched all 944 frozen input hashes and
confirmed there were no added or missing inputs. The matching clean
run and runtime growth comparison were accepted. Independent checks
verified the 114 indexed payloads, the explicit-export rebuild and
the published Array-to-List dispatch. The additional JVM probe
verified live cursor and nominal union behavior. The ordinary
Ceylon collection witness ran against both M226 and M227.
Review artifacts are under `build/m227/review-round-1/`.
[Clean validation](#2026-11-26-fresh-clean-validation) ·
[Timing comparison](#2026-11-26-runtime-growth-review)

## 2026-11-26 closure

The working tree and staged implementation matched all 944 paths in
the approved manifest
`da8096ac1a6e0faad6d4ed458cc1227a4b1eba9a08c8d06732dffadf6f860151`.
All 694 tests passed freshly offline in 567.1192077 seconds. M227
closed after round 1 and received its authorized local commit. M228
starts with the checked ArraySequence view and native snapshot.
[Independent review](#2026-11-26-independent-review-round-1) ·
[Approved batch](../../PLAN.md#approved-r42-batch--m226m228)
