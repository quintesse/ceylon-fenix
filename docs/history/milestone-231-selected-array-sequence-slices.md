# M231 selected ArraySequence slicing

## 2026-11-27 implementation

The verifier selects the original ArraySequence `measure`, `spanFrom`
and `spanTo` bodies from the explicit checked export. It reuses the
ordinary verifier's Ranged refinement signatures and backing slice
endpoint checks, and verifies the ordered guards, the identity and
empty returns, and placement of the constructor and its checked
element application. The native Array headers point to their real
boxed JVM entries, including the span dependency used by both
directional slices.

The selected Array retains the pinned native span interval
normalization, clipping, reference copying and reversal, and the native
measure length logic. The native empty storage sentinel is Object[0].
A successful Sequence refinement creates a checked ArraySequence over
the native copy and keeps the original descriptor. A successful
measure always copies. The full directional branches return the
receiver, and the checked empty branches return canonical Empty. The
measure guard uses signed JVM long addition in source order.

The source-library path admits listed Integer bounds in a call on the
same immutable `Sequence<Integer?>` parameter that a sole positive
`is ArraySequence<Anything> actual = source` condition checks. The proof
applies within the true arm and uses checked declaration identity.
The emitted caller retains its Sequence argument, uses a nominal
ArraySequence test, and invokes the projected method virtually on
`org.eclipse.ceylon.fenix.runtime.ArraySequenceSlices`. ArraySequence
implements that interface. Other Sequence owners can follow a
source-written alternate branch. The existing application lowering
continues to use its ordinary slice path.

The selected archive pins its new binding table as a capability and
retains the earlier pin sets. The original Ceylon and native Array
files retain their pinned bytes. Sequence defaults, public source span
linkage and broader owner dispatch remain open.
[Contract](../../specs/r4-selected-array-sequence-slices.md) ·
[Provenance](../../IMPORTS.md#m231-selected-arraysequence-slices) ·
[Usage](../usage/jvm-language-library.md#slice-a-selected-arraysequence-through-sequence)

The shared selected CLI case compiles the slice reader and finite
producer against the published runtime, then runs them with the Java
observer after relocation. The reader receives the actual nonempty
M230 collect result as Sequence. The witness checks descriptor
identity in both union orders, boxed nullable storage, independent
copies including a full measure, retained nulls, singleton results,
clipping, signed extremes, overflow, canonical Empty, identity and
fresh cursor replay through canonical Finished. An observed write to
the original backing Array leaves the saved measured copy intact.
Slicing and replay leave collect's acquisition, pull and mapper
counts unchanged. A Subsequence exercises the source fallback, and
the Java witness exercises native descending span and the native
empty sentinel. Located negatives cover missing proof, another
receiver and use beyond the true arm. The case also checks branch
attribution, caller linkage and bytecode, native delegates and copy
calls, and rejected archive tampering.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.sequenceViewsRangesAndJoinsRunInClassesAndJars' :jvm:test --tests '*SequenceCompilerTest.joinedDirectionalSlicesPreserveCutoverAndVirtualSpan' --tests '*SequenceCompilerTest.bracketMeasureDemandsLastIndexAndSizeWithoutDirectCalls' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

All four cases passed. The expanded linkage case took 13.416 JUnit
seconds and the ordinary packaged sequence case took 7.845 seconds.
The ordinary JVM directional slice and bracket measure cases took
3.506 and 1.497 seconds. An earlier focused run found that the source
library's existing export rules reject a parameter named `to`. The
Ceylon fixture uses `end` for that parameter. The XML reports and
wrapper log are in `build/m231/focused-cli.xml`,
`build/m231/focused-jvm.xml` and `build/m231/focused-second.log`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **567.3882984 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed and all 694 tests ran freshly with zero failures, errors
or skips. The 99 CLI, 421 JVM and 174 checker case identifiers match
M230 and M229. CLI finished last and the wrapper completed CLI check
and compiler staging.

The 951 frozen code, build and fixture inputs match before and after at
SHA-256 `a9cda223a90e41fc431e8fda8cfb310638254b7474a1a37274c1dad7de85f082`
on base `1b578f5cc875a718e0d3d4081b9b481d32bb3cde`. Manifests, XML,
wrapper log and task timeline are in `build/m231/completion/`. The new
coverage extends the selected linkage test and shares its product and
relocated launch. The build and compiler sources have no references to
the sibling legacy checkout.
[Feedback history](development-feedback.md#2026-11-27-m231-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 8.260 seconds less than M230 (−1.43%) and 1.803 seconds
less than batch-start M229 (−0.32%). CLI was the last test task in all
three runs. The expanded linkage case took 15.025 JUnit seconds, down
0.582 seconds from M230 and up 1.204 from M229. No investigation
threshold was met.

| Group | Cases | M229 JUnit seconds | M230 JUnit seconds | M231 JUnit seconds | Median case delta to M230 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 15.607 | 15.025 | −0.582 |
| Unchanged CLI | 98 | 538.289 | 543.390 | 535.371 | −0.051 |
| Unchanged JVM | 421 | 758.271 | 768.953 | 762.416 | −0.008 |
| Unchanged checker | 174 | 111.308 | 111.904 | 110.574 | −0.001 |

The unchanged linkage peers stayed within 0.603 seconds of M230 and
0.353 of M229. Historical String ran in 7.905 seconds, boxed Float
in 8.292, selected leaves in 9.458, Contextual in 6.404, and Float's
independent consumer in 23.066. The totals measure work across
overlapping forks. Both comparisons are in
`build/m231/completion/timing.json`.
[M230 evidence](milestone-230-selected-iterable-collect.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible product

~~~powershell
python build/m231/repro.py
~~~

The script independently stages and verifies all 257 pinned streams in
each export from the bundled sources and launches the builder with the
explicit export in an isolated working directory. The builds took 5.923
and 5.215 seconds. The JARs and selection reports match byte for byte.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `f59ac87754781f160a4f9a30fec364e0f673138b79cde969cb0db5775ca42bfb` |
| `selection.tsv` | `26a17f973626b67779cf64463c6e98a3920f933c6c9f243d02dff3e519a15797` |

The product contains 96 classes and 29 resources. All 124 indexed
payloads match their recorded sizes and SHA-256 digests. All 54 M230
emitted rows remain, with seven new rows for the three checked bodies
and four native headers. The new binding table separately attributes the
project-owned virtual slice interface. Array and ArraySequence carry
the new executable slots. Array's cursor has the same executable
instructions and descriptors as M230, with shifted line tables after
the import additions. The nine Ceylon inputs and native Array in the
linkage path agree with both exports and the bundled pins.
The script output is in `build/m231/repro.log`.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m231/replay.ps1
pwsh -NoProfile -File build/m231/old-capability.ps1
~~~

The compiled Ceylon producer and slice reader, runtime, Java observers
and Category application were moved to a new directory before the
`-Xverify:all --limit-modules java.base` launch. The seven expected Category
Boolean lines and the sequence, collect and slice assertions passed.
The ordinary Array application printed `3`, `1`, `-1` and `3` with both
the M231 and M230 runtimes. The M230 Ceylon collect producer compiled
against its original runtime with the current compiler. A checked
guarded slice call against M230 gave a located capability diagnostic
at `NominalReader.ceylon:4:20` with no output JAR.

The replay scripts and outputs are under `build/m231/`. The disassembly
of the selected Array, ArraySequence, slot interface and Ceylon slice
reader is in `build/m231/bytecode.txt`.

## 2026-11-27 implementation handoff

The frozen M231 candidate is ready for independent review. Use base
`1b578f5cc875a718e0d3d4081b9b481d32bb3cde` and
`build/m231/completion/inputs-before.json` SHA-256
`a9cda223a90e41fc431e8fda8cfb310638254b7474a1a37274c1dad7de85f082`.
The review can verify receiver proof scoping, native bound clipping,
the actual slice owners and descriptor and storage transport, pin
continuity and the strict replay. M232 covers the wider Sequence and
Subsequence span and view candidates.

## 2026-11-27 independent review round 1

**APPROVED.** The review verified all 951 frozen inputs and recounted
the 694 fresh tests with identical case identifiers and zero failures,
errors or skips. CLI finished last in all three comparison runs.
The expanded linkage case took 15.025 seconds against 15.607 for M230
and 13.821 for batch-start M229. No timing investigation threshold was
met.

The review checked both reproduced artifact pairs and all 124 indexed
digests, the actual JVM dispatch and native entries, and the strict
relocated run. Its independent 559-case endpoint probe verified measure
and directional branches, including descriptor identity, clipping and
signed extremes. Further probes covered nested true-arm evaluation,
fallback on a nominally different Sequence proxy, and located rejection
of receivers without a valid proof.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
951-path manifest
`a9cda223a90e41fc431e8fda8cfb310638254b7474a1a37274c1dad7de85f082`.
M231 closes the three native-backed ArraySequence refinements through
a guarded Sequence caller. The selected product accounts for 96 classes
and 29 resources. M232 is next and covers the wider Sequence and
Subsequence span and reversed-view linkage.
