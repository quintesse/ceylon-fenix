# M228 native Array snapshot and checked sequence views

## 2026-11-26 implementation

The selected mixed library retains the native Array reference copy,
first getter and sequence conversion. Empty Array conversion returns
canonical Empty. A nonempty conversion constructs a new native Array
around one boxed reference-storage copy and gives it and the generated
ArraySequence the same element descriptor. ArraySequence checks its
backing size through Array.empty. Its size, indexed reads and iterator
delegate to the backing Array. The first getter reads Array.first once
and checks the retained descriptor when the result is null.

The published Sequence default computes lastIndex from size and returns
canonical Empty for size one or a checked Subsequence for larger sizes.
Subsequence captures its original sequence, inclusive bounds and element
descriptor. Relative lookup checks bounds before adding the offset,
including when the caller supplies either signed extreme. Repeated
rest constructs sibling views over the original receiver. The selected
Sequence interface and nested view expose both the Sequential and List
rest return descriptors. The established Tuple and Singleton keep their
own rest refinements.

Subsequence traversal calls the selected Iterable take, skip and iterator
slots. The checked stream verification is shared with the application
compiler. The generated wrappers open lazily, take returns a fresh
counted cursor, and skip returns its existing advanced cursor. The take
cursor returns canonical Finished at the cutoff without another pull.
Skip checks for Finished and counts null as data. The nonpositive branches
return canonical Empty for take and the same receiver for skip. The
published ArraySequence and Subsequence implement the linked JVM Iterable
carrier. Other Sequence owners can use an iterator adapter to preserve
their existing JVM parent descriptors. The original wrapper first and
string members, broader collection refinements and the checked
Iterable.sequence default remain outside this product.
[Contract](../../specs/r4-selected-array-sequence.md)

The extended Java observer compiles using only the published JAR and
launches after relocation under `-Xverify:all --limit-modules java.base`.
It uses the native Array with an instrumented producer, sees live List
tail changes after mutation, inspects the separate snapshot storage and
verifies preserved positions in open and fresh sequence tail cursors.
It exercises both union orders, descriptor identity, root and view
first and indexing, nested null skips, canonical empty and exhaustion,
direct checked construction with empty backing, all three view assertions
and both first assertions using a deliberately inconsistent Java
descriptor/backing pair. An instrumented Iterable verifies laziness,
null preservation, upstream pull cutoff and early finish while skipping.
The classfile checks trace the native snapshot copy and wrap, checked
delegates, inherited rest, relative lookup, and actual upstream
iterator opens and pulls. The same test retains the distinct String and
Category witnesses, pin rejection and archive fingerprint checks.

### Source preservation

The source inputs are from revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The checked Ceylon bodies in
ArraySequence.ceylon, Sequence.ceylon and Iterable.ceylon and the
existing Array.ceylon, List.ceylon and Array.java inputs retain their
original source bytes. The explicit frontend selection checks the
Ceylon declaration models and expression identities. The product lists
native ranges, emitted specifier-statement refinements, wrappers,
constructor descriptors and outstanding members in
`META-INF/ceylon-fenix/array-sequence-bindings.tsv` and the omission
record. The same bindings appear in the selection report.

The generated native Array projects the reference branch of copyArray
directly because the published constructors already guarantee reference
storage. The generated first and sequence methods retain their bodies
and adapt their annotations to the selected JVM parent slots. ArraySequence
and Subsequence use the existing descriptor null check, assertion formatter
and bounds formatter. The JVM Nothing view of Empty uses erased casts.
The generated owners use standard Java interfaces and nested classes for
the checked captures, with source-only metadata left open.

### Focused feedback

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

Both focused invocations passed. The expanded case took 12.745 JUnit
seconds initially and 13.108 seconds after the branch report correction.
Its final XML is under `build/m228/focused.xml`.

### Reproducible product and relocated replay

The independently built JARs and selection reports are byte-identical.
Each build ran from `build/m228/repro/` using the staged compiler and
one of two explicit local source exports with distinct paths. The
product contains 95 classes and 26 resources. The 120 indexed payloads
match their recorded lengths and digests. The new classes are
ArraySequence, Sequence.Subsequence, Skipped, Taken and Taken.Cursor.
The selected report retains the 31 prior emitted rows and adds 17.
Specifier bodies without declaration rows appear in the binding table.
The two export copies of all six Array, List and Sequence inputs match
the repository pins.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `03a51e8488f169b272043fac09070b91f15ab6b899605b731cdbad2320cae669` |
| `selection.tsv` | `a1fe25f90c6f81c81328e97c2e08a7fe8b3afe9019ae38c9bb1b5f5440d04452` |

~~~powershell
$first = 'build/m228/repro/first-export'
$second = 'build/m228/repro/second source export'
$builder = 'org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder'
java -cp 'cli/build/parser/lib/*' $builder --selected-string-contains-every $first build/m228/repeat-first
java -cp 'cli/build/parser/lib/*' $builder --selected-string-contains-every $second build/m228/repeat-second
foreach ($name in 'string.jar', 'selection.tsv') {
    Get-FileHash "build/m228/repeat-first/$name", "build/m228/repeat-second/$name"
}
~~~

The repeat builds took 5.221 and 5.278 seconds. The standalone replay
compiled the two Java observers against the first JAR, compiled the
Category and ordinary Array witnesses separately, and moved their
classes and the JAR into a new launch directory. Both launches used
`-Xverify:all --limit-modules java.base`. Category printed its seven
expected Boolean lines and the observers passed. The original ordinary
`Array(values).sequence()` witness printed `3`, `1`, `-1` and `3`
using the established application collection representation. The replay
and product comparison logs are `build/m228/replay.log` and
`build/m228/repro.log`.

## 2026-11-26 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **568.4961962 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. The 694 test identifiers match M227. All
99 CLI, 421 JVM and 174 checker tests ran freshly with zero failures,
errors or skips. The CLI test task finished last, followed by CLI
check and compiler staging. The expanded linkage case adds native
snapshot and checked view coverage in the existing compilation and
verified launch. The build uses the staged compiler, local Gradle
dependencies and explicit source inputs. The production source and
build configuration contain no paths to the sibling legacy checkout.

The before and after manifests match all 946 frozen code, build and
fixture inputs at SHA-256
`afa459ebfbe76a089cc988cbd0b2a875f838b6f52577976f0d99194930cb569a`.
The baseline is `aac27d23378297047527af6469e7a1b1e257c111`. The
manifests, timeline, log, JUnit XML, input and test deltas, and timing
comparison are in `build/m228/completion/`.

The earlier draft passed the same 694 tests in 565.4758366 seconds.
Its branch table still showed the two anonymous wrapper iterators and
four captures as omitted, although the JAR and binding table accounted
for their implementation. The final candidate assigns those branches
to their emitted JVM members and tests the attribution. The focused
case and the clean command ran again against the corrected report
inputs. The draft run is retained in `build/m228/draft-completion/`.
[Feedback history](development-feedback.md#2026-11-26-m228-fresh-clean-validation)

## 2026-11-26 runtime growth review

The wrapper took 1.377 seconds longer than M227 (0.24%) and 20.689
seconds less than batch-start M225 (3.51%). CLI was the last test task
in all three runs. The expanded selected linkage case took 12.781
JUnit seconds, 0.120 more than M227 and 0.713 more than M225.
No wrapper or individual case reached an investigation threshold.
JUnit sums measure work across overlapping forks.
[M227 baseline](milestone-227-selected-nullable-array.md#2026-11-26-fresh-clean-validation) ·
[M225 baseline](milestone-225-selected-string-contains-every.md#2026-11-26-fresh-clean-validation)

| Group | Cases | M225 JUnit seconds | M227 JUnit seconds | M228 JUnit seconds | Median case delta to M227 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 12.068 | 12.661 | 12.781 | +0.120 |
| Unchanged CLI | 98 | 559.476 | 537.148 | 537.929 | +0.007 |
| Unchanged JVM | 421 | 788.935 | 762.854 | 749.027 | −0.009 |
| Unchanged checker | 174 | 118.277 | 112.864 | 110.873 | −0.001 |

Unchanged linkage peers stayed within 0.385 seconds of M227.
Historical String took 7.911 seconds versus 8.047, boxed Float took
8.387 versus 8.328, selected leaves took 9.602 versus 9.530, Contextual
took 6.486 versus 6.485 and Float's independent consumer took 23.323
versus 22.938. The comparison is in
`build/m228/completion/timing.json`.

## 2026-11-26 implementation handoff

M228 is ready for independent review on the frozen working tree.
The base and manifest above identify the reviewed candidate. The
product and report are under `build/m228/repro/first-output/`. Review
the selected checked expression shapes, JVM binding rows and
descriptor and iterator behavior, and compare the restored runtime
with the relocated observer evidence. The selected runtime still
has an open Iterable.sequence default for M229.
[Acceptance contract](../../specs/r4-selected-array-sequence.md) ·
[Implementation guide](../../specs/r4-selected-array-sequence-handoff.md)

## 2026-11-26 independent review round 1

**CHANGES REQUIRED.** The branch report listed the published Iterable
interface, iterator formal and map as omitted. The omission ledger also
retained an incomplete description of the Iterable receivers and the
Sequence slots. Correct the branch bindings, identify map as existing
support, and verify the corrected package records in the linkage
witness. The independent JVM and ABI probes are under
`build/m228/review-round-1/`. The candidate and build results from
that review remain in their original artifact and completion directories.

## 2026-11-26 round 2 implementation

The selection report binds the checked Sequence and Iterable interfaces
and the Iterable.iterator formal to their actual JVM entries. It credits
the Iterable.map method to the existing `iterable-map-bindings.tsv`
projection and reports the actual erased method descriptor. The omission
writers choose their product-specific descriptions when emitting the
corresponding rows. The selected product describes the ArraySequence
and Subsequence Iterable implementations and the first, lastIndex and
rest Sequence slots. The expanded linkage case verifies the emitted
declarations, map attribution and omission rows.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.invokesLinkedNativeStringThroughCheckedCalls' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

The wrapper exited 0 and all three cases passed. The expanded selected
case took 11.390 JUnit seconds, historical String took 9.071 and the
independent Float consumer took 20.918. XML is in
`build/m228/round-2-focused.xml`.

### Reproducible product and replay

The repeat build commands above used the same selected builder with
the distinct exports in `build/m228/round-2-repro/`. They took 5.164
and 5.232 seconds. Both runs produced identical reports and JARs with
95 classes, 26 resources and 120 verified indexed payloads. The new
report contains 52 emitted rows instead of round 1's 48. Archive
comparison against round 1 found byte-identical classes and changed
payloads only for the omission ledger and entry index. Both strict
relocated launches passed again, with the Category witness's seven
Boolean lines and the ordinary Array witness's four expected values.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `5d6d2fb280d97c7273ee28bc3b12d7151bc2a2d35e7b7c3431896a114fc72c32` |
| `selection.tsv` | `53b82696f3f5c06b3625b428f31999ce1cca8470bc6e48740b3c5a59bf9bd9cc` |

The rebuilt product is in `build/m228/round-2-repro/first-output/`.
The product, payload comparison and replay logs are
`build/m228/round-2-repro.log`,
`build/m228/round-2-archive-delta.log` and
`build/m228/round-2-replay.log`.

### Round 2 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **568.860014 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. All 694 tests ran freshly with zero failures,
errors or skips. The suite ran 99 CLI, 421 JVM and 174 checker tests,
with the same test identifiers as round 1. The CLI test task finished
last, followed by CLI check and compiler staging. The expanded linkage
case now checks the branch bindings and omission coverage directly.

All 946 before and after frozen inputs match SHA-256
`a4eb17f9ecfd74eead6bcb3d252eebe90fa9fd8ae573b5f831474b33677a6f91`.
Eight input files changed from round 1. The manifests, test XML, wrapper
log, timeline and both input deltas are in
`build/m228/round-2-completion/`. The baseline revision remains
`aac27d23378297047527af6469e7a1b1e257c111`.
[Feedback history](development-feedback.md#2026-11-26-m228-round-2-fresh-clean-validation)

### Round 2 runtime growth review

CLI was the last test task in all four runs. The wrapper took 0.364
seconds longer than round 1 (0.06%), 1.741 more than M227 (0.31%),
and 20.325 less than batch-start M225 (3.45%). The expanded case took
12.885 JUnit seconds, up 0.104 from round 1, 0.224 from M227 and
0.817 from M225. No wrapper or case reached an investigation
threshold. JUnit sums measure work across overlapping forks.

| Group | Cases | M225 JUnit seconds | M227 JUnit seconds | Round 1 JUnit seconds | Round 2 JUnit seconds | Median case delta to round 1 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 12.068 | 12.661 | 12.781 | 12.885 | +0.104 |
| Unchanged CLI | 98 | 559.476 | 537.148 | 537.929 | 538.498 | 0.000 |
| Unchanged JVM | 421 | 788.935 | 762.854 | 749.027 | 770.289 | +0.031 |
| Unchanged checker | 174 | 118.277 | 112.864 | 110.873 | 111.643 | +0.001 |

Against M227, unchanged historical String took 7.917 versus 8.047
seconds, boxed Float 8.690 versus 8.328, selected leaves 9.561 versus
9.530, Contextual 6.479 versus 6.485 and the independent Float
consumer 22.586 versus 22.938. The comparisons with all three
baselines are in `build/m228/round-2-completion/timing.json`.
[M227 baseline](milestone-227-selected-nullable-array.md#2026-11-26-fresh-clean-validation) ·
[M225 baseline](milestone-225-selected-string-contains-every.md#2026-11-26-fresh-clean-validation)

### Round 2 implementation handoff

The corrected candidate is ready for independent round 2. Match the
working tree to the manifest and review the emitted Iterable and
Sequence report rows and the repaired omission records against the
published product in `build/m228/round-2-repro/first-output/`. The
accepted scope covers bounded snapshot and view traversal. M229
remains the separate checked Iterable.sequence default.
[Contract](../../specs/r4-selected-array-sequence.md)

## 2026-11-26 independent review round 2

**APPROVED.** The reviewer matched all 946 frozen inputs and confirmed
the corrected Iterable and Sequence bindings and omission entries. All
120 indexed payloads verified and all 95 class payloads matched round
1. Independent strict relocated ABI and traversal probes passed. The
review accepted the matching clean offline validation and runtime
growth comparison. Both round 1 findings are closed.
[Round 1 findings](#2026-11-26-independent-review-round-1) ·
[Round 2 clean validation](#round-2-fresh-clean-validation) ·
[Round 2 timing comparison](#round-2-runtime-growth-review)

## 2026-11-26 closure

The working tree and Git index matched all 946 paths and digests in
the approved manifest
`a4eb17f9ecfd74eead6bcb3d252eebe90fa9fd8ae573b5f831474b33677a6f91`.
All 694 tests passed freshly offline in 568.860014 seconds. M228
closed in the authorized local commit after independent round 2.
The selected native Array snapshot supplies the checked ArraySequence
and nested Sequence view paths. The next increment, M229, links the
checked Iterable.sequence default.
[Independent approval](#2026-11-26-independent-review-round-2) ·
[Approved batch](../../PLAN.md#approved-r42-batch--m226m229)
