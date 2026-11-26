# M230 selected Iterable.collect default

## 2026-11-26 implementation

The selected build verifies the checked declaration of
`Iterable.collect<Result>` at lines 933–936 of the explicit export. It checks
direct ownership and membership before verifying the result union, callable
shape, virtual map target, inferred result argument, original callable read,
and sequence invocation on that map expression.

The runtime publishes a static
`Iterable.$collect$default(TypeDescriptor, Iterable<E,Null>, Callable<? extends Integer>)`
entry with erased return `Sequential`. The JVM body calls virtual map once
with the original callable and the nullable Integer result descriptor. The
same descriptor and the mapped receiver go to the M229 sequence binding.
The input uses an independent type parameter. Native Array supplies the
existing bounded storage and the checked sequence body selects canonical
Empty or ArraySequence.

The source-library checker and lowering admit the inherited checked default
on implicit or explicit self in a supplied class implementing
`Iterable<Integer?,Null>` or `Iterable<Integer,Null>` directly. Such classes
are emitted final. The checked receiver must inherit both collect and map
from Iterable, fixing the runtime map result to the existing Mapped path.
The direct checked type argument is Integer? and the checked result must be
assignable to Sequential<Integer?>. Call sites requiring a refined or
arbitrary receiver remain outside this binding. Ordinary applications keep
their existing traversal and refinement dispatch.

The selected source-library ABI admits fixed unary nullable Integer results.
Input and output nullability choose their own descriptor and invocation
handling. A nullable input is passed as a boxed Integer or null, and a
nullable result uses the same Java carrier without unboxing at the call.
The original definite Integer signatures stay available. The selected
archive pins recognize the collect binding record while retaining M229 and
earlier pin sets. The selected report, binding table and omission ledger
attribute the checked body and its specialization. The Ceylon and native
library inputs retain their pinned bytes.
[Contract](../../specs/r4-selected-iterable-collect.md) ·
[Provenance](../../IMPORTS.md#m230-selected-iterablecollect-default) ·
[Usage](../usage/jvm-language-library.md#collect-with-a-nullable-integer-result)

The existing selected CLI linkage case builds the same explicit export,
compiles the augmented finite Ceylon producer and Java observers against
the artifact, and relocates the runtime, caller and observers for a strict
launch. The generated caller passes an offset-capturing mapper through the
shipped entry. The witness checks the callable's reified return and tuple
arguments, its boxed nullable indirect call, callback counts and null
input, eager completion, canonical Empty and repeated Finished, independent
result cursors, replay without source effects, and the ArraySequence and
backing Array descriptors and storage. The JVM probe's distinct Java String
producer observes the virtual map call while delegating to the inherited
body. Its one-element runs cover both nullable descriptor orders and a
singleton null result. An interior callback exception follows exactly two
pulls and two invocations and escapes unchanged. The classfiles show the
generated static linkage, the original callable loaded for virtual map, the
same result descriptor reused and the mapped object supplying sequence.

The test also exercises a supplied same-named method, independently located
admission failures for unsupported result and arbitrary receiver before
publication, and archive rejection for changed or stripped binding records.

## 2026-11-26 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

All four cases passed. The expanded linkage case took 17.057 JUnit
seconds. The existing callable and map CLI cases took 12.614 and 30.765
seconds, and ordinary JVM defaults and algorithms took 14.878 seconds.
The negative fixture checks its two admissions in separate owners, which
allows a single compiler invocation to report both errors. A stripped
collect record falls through to the M229 pin set and is rejected on the
first mismatched payload. The test asserts that rejection without depending
on ZIP traversal order. Reports and the wrapper log are in
`build/m230/focused-cli.xml`, `build/m230/focused-jvm.xml` and
`build/m230/focused-final.log`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **575.6487828 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips, comprising 99 CLI, 421 JVM and 174 checker tests. The test
identifiers match M229. CLI was the last test task and the wrapper
then ran CLI check and staged the compiler.

All 948 frozen code, build and fixture inputs match before and after at
SHA-256 `4ba0aee7f756a7852badc4ef7f70611372934fd75cdb80415de5d93c1e1faa23`
against base revision `8194e74f6fc285706a0d18e7b08c90d671f7e120`. The
input manifests, reports, wrapper timing and task timeline are in
`build/m230/completion/`. New coverage lives in the existing selected CLI
linkage case, sharing the generated runtime, compiled producer and
relocated launch. The build and compiler sources have no references to
the sibling legacy checkout.
[Feedback history](development-feedback.md#2026-11-27-m230-fresh-clean-validation)

## 2026-11-27 runtime growth review

M229 is both the preceding milestone and the approved overnight batch
baseline. The new run took 6.457 seconds longer (+1.13%). CLI finished
last in both runs. The expanded selected linkage case took 15.607 JUnit
seconds, up 1.786 seconds (+12.92%). No wrapper or individual case met
an investigation threshold.

| Group | Cases | M229 JUnit seconds | M230 JUnit seconds | Median case delta |
| --- | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 15.607 | +1.786 |
| Unchanged CLI | 98 | 538.289 | 543.390 | +0.033 |
| Unchanged JVM | 421 | 758.271 | 768.953 | +0.014 |
| Unchanged checker | 174 | 111.308 | 111.904 | 0.000 |

The unchanged linkage peers stayed within 0.956 seconds of M229.
Historical String took 8.001 versus 8.188, boxed Float took 8.419
versus 8.386, selected leaves took 9.583 versus 9.559, Contextual
took 6.557 versus 6.491 and Float's independent consumer took 23.669
versus 22.713. JUnit totals measure work across overlapping forks.
The comparison is in `build/m230/completion/timing.json`.
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible product

~~~powershell
python build/m230/repro.py
~~~

The script independently stages all 257 pinned streams in
`build/m230/repro/first-export` and `build/m230/repro/second source export`
from the repository's bundled resources. It checks those streams against
the pin manifest and runs the selected builder in an isolated working
directory with each explicit export. The builds took 5.723 and 5.314
seconds and produced byte-identical JARs and selection reports.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `339e2b4ec7bfe45c4412ae78cc68c3d5d7d295c725e30c48b2581970474bd06a` |
| `selection.tsv` | `1cd516d0846868e6974171009fe95b2ff93d95a879fdc6817d1b75861d7a4ba4` |

The archive contains 95 classes and 28 resources. All 122 indexed
payloads match their recorded sizes and digests. All 53 M229 emitted rows
are retained and one row attributes the checked collect body. The new
collect record is the only added archive entry. The Iterable class adds
the binding and the five map and slice classes in the same generated
file differ only in line tables. Their executable disassemblies and
descriptors are identical to M229. Native Array, checked ArraySequence,
and Empty retain their byte-identical payloads. The nine Ceylon
sources and native Array in the linkage path agree with both exports
and the bundled pins. Checks and digests are in `build/m230/repro.log`.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m230/replay.ps1
pwsh -NoProfile -File build/m230/independent-signatures.ps1
pwsh -NoProfile -File build/m230/old-capability.ps1
~~~

The replay compiled the selected producer with the source-launched CLI,
compiled the observers against the published JAR and moved the runtime,
application, producer and observers to a new directory before launching
with `-Xverify:all --limit-modules java.base`. It printed the expected
seven Category Boolean lines and passed the sequence and collect
assertions. The ordinary Array application printed `3`, `1`, `-1` and
`3` with both the M230 and M229 runtime. The original M229 producer
also compiled against the M229 JAR with the current source compiler.
A call to collect using a previously admitted definite-result callable
was rejected on M229 at `LegacyCollect.ceylon:3:75` with a missing
selected collect runtime diagnostic and no output JAR.

A separate Ceylon producer with definite Integer input captured an
offset in an `Integer?(Integer)` mapper. The strict Java observer read
`null, 10` after three source pulls and confirmed that the callable
reified distinct nullable output and definite input arguments.

Commands, artifacts and oracles are under `build/m230/replay/` and in
the scripts above. The relocated log is `build/m230/replay.log`, the
independent signature and older capability logs sit alongside it, and
the runtime and Ceylon caller disassembly is in `build/m230/bytecode.txt`.

## 2026-11-27 implementation handoff

The frozen M230 candidate is ready for independent review. Use base
`8194e74f6fc285706a0d18e7b08c90d671f7e120` and
`build/m230/completion/inputs-before.json` SHA-256
`4ba0aee7f756a7852badc4ef7f70611372934fd75cdb80415de5d93c1e1faa23`.
The evidence identifies the current code, build and fixtures. The
review can verify checked declaration selection, use of the virtual
map and descriptor identity, the final producer's inheritance proof,
callable ABI, archive recognition and strict linkage. General receiver
and refinement dispatch, non-Null absence and other reified output
carriers remain open.

## 2026-11-27 independent review round 1

**APPROVED.** The review verified all 948 frozen inputs and recounted
the fresh 694 tests with identical case identifiers and zero failures,
errors or skips. Runtime growth was accepted. Both comparison runs
finished CLI last, the wrapper increased by 6.457 seconds, and the
expanded case increased from 13.821 to 15.607 seconds. The largest
increase among the unchanged linkage peers was 0.956 seconds.

The review checked both artifact digest pairs, the indexed payloads
and the shipped call chain. The bytecode supplies the original callable
and result descriptor to one virtual map invocation and forwards the
same descriptor and mapped receiver to the sequence binding. The
relocated witness passed strict JVM verification. Five additional
Ceylon variants on a definite-Integer producer passed, covering
explicit and inferred result arguments, definite and nullable callback
results, and definite and nullable callback inputs.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
948-path manifest
`4ba0aee7f756a7852badc4ef7f70611372934fd75cdb80415de5d93c1e1faa23`.
M230 closes the bounded inherited collect composition on the supplied
finite producer. M231 is next and will trace the native Array dependencies
for the covariant ArraySequence slice refinements.
