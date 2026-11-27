# M232 selected Sequence and view spans

## 2026-11-27 implementation

The selected build verifies the original span cases, constructor and
backing-array applications, Sequence sublist, bounds translation, Reverse
properties and cursor, and native and checked last reads. The shared
span-body verifier checks the two partial-copy calls. The selected
verifier also checks the direction, ordered empty and identity guards,
reified applications, virtual outer targets, clamp operands and named
argument order. The bound Integer clamps use the original strict
comparisons as primitive-long code on the projected Sequence owner.
The revived native Array adds the pinned reference-storage getLast
body and reuses M231's native span.

The project-owned `SequenceSpans` interface supplies a bounded virtual
entry. Its default calls the checked Sequence body projection. ArraySequence
overrides it, boxes both endpoints for native Array.span and copies even
a full in-bounds range. The default returns the receiver for a full
forward span and the virtual reversed view for a full descending span.
Both partial default arms materialize through the native Array constructor
and the checked ArraySequence wrapper with the original descriptor.

The proved Subsequence and Reverse use final captured outer references.
The Subsequence bound arithmetic uses signed JVM addition and the checked
clamps before the outer receiver's virtual call. This preserves crossed
or wrapped endpoints. Reverse preserves the captured outer's identity on
double reversal, swaps last and first, and translates indexes with signed
JVM subtraction. Its cursor calls the checked Sequence.getElement after
decrementing its saved index, using the old value as the argument. The
checked null assertion continues to admit null as data.

The source-library path extends the M231 receiver proof. In the true arm
of the nominal guard on a Sequence<Integer?> parameter, a checked call
may span that root, its directly reversed view, or a nonempty binding from
a proved sublist or rest. The proof follows the actual checked declarations
within their true arms, including nested receivers. The bounded interface
preserves each selected refinement. A different Sequence owner can follow
a source-written alternate branch. The runtime pins the new span capability
and retains earlier pin sets. Whole List slicing, the other receiver
families and broader reification remain open. The original source bytes
and public Ceylon API are unchanged.
[Contract](../../specs/r4-selected-sequence-view-spans.md) ·
[Provenance](../../IMPORTS.md#m232-selected-sequence-and-view-spans) ·
[Usage](../usage/jvm-language-library.md#span-a-selected-sequence-or-view)

The selected CLI case runs a Ceylon caller that receives the actual
nonempty M230 collect result as Sequence. It verifies virtual root, nested
sublist, rest and reverse spans, both nullable union descriptor orders,
checked last, both crossed cases, wrapped endpoints, fresh cursors and
canonical Empty and Finished. A backing mutation distinguishes live views
from copied arrays. Counts on the original producer and mapper remain fixed
during slice and replay. A separately compiled Java receiver inherits the
shipped Sequence default and exercises the two partial native
materializations, both full-range identity/view decisions and an empty
branch. A throwing outer read proves the Reverse cursor advances before
the read. The ABI assertions inspect the actual default, the native Array
calls and both view owners' virtual outer dispatch. Unsupported caller
proofs and changed archive binding records fail before publication.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.sequenceViewsRangesAndJoinsRunInClassesAndJars' :jvm:test --tests '*SequenceCompilerTest.joinedSequenceSpanRetainsSeamsAndExecutesOriginalFallback' --tests '*SequenceCompilerTest.reverseSlicesWorkWithoutSubsequenceProducers' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

All four cases passed. The expanded selected linkage case took 13.906
JUnit seconds, the ordinary packaged sequence case took 8.023 seconds,
and the original joined span and reverse JVM cases took 3.742 and
1.591 seconds. The Java default witness uses the generic interface's
element descriptor so its runtime descriptor has the declared arity.
Reports and wrapper log are in `build/m232/focused-cli.xml`,
`build/m232/focused-jvm.xml` and `build/m232/focused-final.log`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **569.4792707 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed and all 694 tests ran freshly with zero failures, errors
or skips. The 99 CLI, 421 JVM and 174 checker identifiers match M231 and
M229. CLI finished last and the wrapper completed CLI check and compiler
staging.

All 955 frozen code, build and fixture inputs match before and after at
SHA-256 `820e8c5f97b5313254d6480fa9ecbd62dc74a28b9853f43e6a39301a08a30b39`
on base `b8a15e0f66268005a18a829dca1831ae44ec7da5`. The manifests, XML,
wrapper log and task timeline are in `build/m232/completion/`. The new
coverage extends the selected CLI linkage case and shares its runtime
build, source-compiled artifact and relocated launch.
[Feedback history](development-feedback.md#2026-11-27-m232-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 2.091 seconds longer than M231 (+0.37%) and 0.287 longer
than batch-start M229 (+0.05%). CLI finished last in all three runs. The
expanded case took 15.381 JUnit seconds, up 0.356 seconds from M231 and
1.560 from M229. No threshold triggered an investigation.

| Group | Cases | M229 JUnit seconds | M231 JUnit seconds | M232 JUnit seconds | Median case delta to M231 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 15.025 | 15.381 | +0.356 |
| Unchanged CLI | 98 | 538.289 | 535.371 | 538.249 | +0.0195 |
| Unchanged JVM | 421 | 758.271 | 762.416 | 753.519 | −0.010 |
| Unchanged checker | 174 | 111.308 | 110.574 | 110.662 | +0.001 |

Unchanged linkage peers stayed within 0.146 seconds of M231 and 0.499
seconds of M229. Historical String took 7.945 seconds, boxed Float 8.320,
selected leaves 9.490, Contextual 6.445 and the independent Float consumer
23.212. The totals measure work across overlapping forks. The full
comparison is in `build/m232/completion/timing.json`.
[M231 baseline](milestone-231-selected-array-sequence-slices.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m232/repro.py
~~~

The two source-only builds independently staged and verified all 257
pinned streams from bundled resources and ran against explicit exports
in an isolated working directory. They took 6.265 and 5.790 seconds.
The artifacts match byte for byte.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `20b0feb486a9c75e01debfe1763aac457d2ef1e24707bf36710d3162a1800ead` |
| `selection.tsv` | `880ee89c3093669496540dba228df6279eda70946c79ed73f2dcc127846a09d2` |

The selected product has 99 classes and 30 resources. All 128 indexed
payload sizes and hashes match the archive. The build retains 61 M231
emission rows and adds 11 declaration rows. The span ledger separately
attributes the checked shortcut statements, two Integer clamps, owning
JVM methods and bounded interface. The Array iterator, collect binding, canonical Empty and M231 slice
interface payloads match M231 byte for byte. The native Array source and
the Ceylon linkage sources retain the pinned bytes. No compiler or
production build reference uses the sibling legacy checkout.
Results are in `build/m232/repro.log`.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m232/replay.ps1
pwsh -NoProfile -File build/m232/old-capability.ps1
~~~

The runtime, application, separately built Ceylon artifact and Java
observers were moved to a new directory before the
`-Xverify:all --limit-modules java.base` launch. All span, collect and
earlier assertions passed. The Category application printed the seven
expected Boolean lines. The current compiler also compiled the M231
producer and guarded directional slice reader against the earlier
runtime. Its strict replay used those newly compiled Ceylon classes with
the M231 observer and runtime. The earlier product rejected the guarded
span witness at `Reader.ceylon:4:20` with a missing span capability
diagnostic and no output JAR.

The ordinary Array application printed `3`, `1`, `-1` and `3` against both
runtime profiles. A fresh ordinary compilation and strict run of
`build/m232/investigation/oracle.ceylon` reproduced the crossed
Subsequence, reversed-sublist and joined-span oracles. The launch
commands and output are in `build/m232/replay.ps1`,
`build/m232/replay.log` and `build/m232/oracle.log`. The Java owners
and compiled Ceylon witness are disassembled in
`build/m232/bytecode.txt`. The checked clamp source matches both exports
and its recorded selection digest in `build/m232/clamp-source.txt`.

## 2026-11-27 implementation handoff

The frozen M232 candidate is ready for independent review. Use base
`b8a15e0f66268005a18a829dca1831ae44ec7da5` and
`build/m232/completion/inputs-before.json` SHA-256
`820e8c5f97b5313254d6480fa9ecbd62dc74a28b9853f43e6a39301a08a30b39`.
The review can verify the receiver proof scopes, exact source branching
and shortcut attribution, wrapping and crossed endpoint behavior, actual
virtual dispatch and independent default entry, and reified storage and
archive continuity.

## 2026-11-27 independent review round 1

**APPROVED.** The review verified all 955 frozen inputs and recounted
the 694 fresh tests with identical identifiers and zero failures, errors
or skips. CLI finished last, and the selected case took 15.381 seconds
against 15.025 for M231 and 13.821 for M229. The timing changes remained
below the investigation thresholds.

The review checked the byte-identical product pairs and all 128 indexed
payloads, then reran the strict relocated witness. The independent span
oracle passed 2,746 cases across actual views and a receiver that inherits
the shipped default. Additional Ceylon probes exercised evaluation order,
guard scoping and rejection of unproved receivers.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-selected-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
955-path manifest
`820e8c5f97b5313254d6480fa9ecbd62dc74a28b9853f43e6a39301a08a30b39`.
M232 closes the bounded checked Sequence span default and selected
view refinements. The selected product accounts for 99 classes and
30 resources. M233 is next and targets the checked JVM operatingSystem
owner.
