# M229 selected Iterable.sequence default

## 2026-11-26 implementation

The selected mixed build consumes the checked `Iterable.sequence()`
declaration in its explicit export at lines 294–304. It reuses
`VerifiedStreamUnit.verifySequence` to check the declaration, constructor
applications, stored receiver, condition, assertion and returns against
the same checked models used to select the branch. The source retains
its zero parameters and result `[Element+]|[]&Iterable<Element,Absent>`.

The JVM entry is the static
`Iterable.$sequence$default(TypeDescriptor, Iterable<Integer,Null>)`
with erased return `Sequential`. A JVM caller supplies the element
descriptor and selects the inherited default for a finite source
producer checked as `Iterable<Integer?,Null>`. The Integer carrier
cannot express the element's nullability. Native Array validates the
supplied descriptor and accepts both nullable Integer union orders.
The Java receiver signature fixes Absent to Null. For this specialization,
Empty's Nothing element type and Null absence establish the checked
assertion. The generated body constructs one Array, tests its empty
property, and returns canonical Empty or passes the original Array and
descriptor to the checked ArraySequence constructor.

The static method is a body binding for that receiver domain. Array's
native snapshot, the Sequence and Empty refinements in ordinary
applications, and the existing map, take and skip slots retain their
existing dispatch. The binding table serves as the selected product's
archive discriminator and the M228 and earlier classpath pin sets are
retained. The selection report attributes the source declaration to the
static JVM entry, the omission ledger identifies the remaining
Iterable.sequence linkage, and the imported source bytes are unchanged.
[Contract](../../specs/r4-selected-iterable-sequence.md) ·
[Provenance](../../IMPORTS.md#m229-selected-iterablesequence-default)

The existing selected linkage case compiles the Ceylon producer through
`--library`, compiles the observer against the runtime and producer,
and relocates both with the existing Ceylon caller. At method return it
checks one acquisition and four pulls for `1, null, 3`, and one
acquisition and one pull for empty input. It also checks boxed storage,
descriptor identity, fresh cursor replay without source visits,
canonical Empty and Finished, and invalid element-descriptor rejection
before traversal. The classfile checks see the caller's static invocation,
both constructors receiving the same descriptor, the stored Array
receiving the empty check and being passed unchanged to ArraySequence,
and the canonical Empty branch.

## 2026-11-26 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

Both focused cases passed. The ordinary application case exercises its
existing source selection and dispatch independently from the selected JVM
binding. The initial fixture assertion expected the output newline of a
process instead of the in-process compiler's platform newline. The
checkpoint run verifies the corrected fixture.

The selected linkage case took 15.450 JUnit seconds and the ordinary
application case took 16.613 JUnit seconds in this focused invocation.
The focused XML is in `build/m229/focused-cli.xml` and
`build/m229/focused-jvm.xml`.

## 2026-11-26 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **569.1917819 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. All 694 tests ran freshly, comprising
99 CLI, 421 JVM and 174 checker tests with zero failures, errors or
skips. The identifiers match M228. The last test task was CLI,
followed by CLI check and compiler staging.

All 947 frozen code, build and fixture inputs match before and after at
SHA-256 `b063a22453c3227231bbf12238cdb33022569582769a88585f6c0365ce33d35e`
on base revision `56174183d0dd064d401a256e90c4dfc76a117922`. Manifests,
JUnit XML, exact command, wrapper log and task timeline are under
`build/m229/completion/`. The new coverage lives in the existing
selected linkage case, which shares the runtime build and relocated
launch. The production build and compiler inputs have no sibling legacy
checkout references, and the selected builds run against explicit
exports in an isolated working directory.
[Feedback history](development-feedback.md#2026-11-26-m229-fresh-clean-validation)

## 2026-11-26 runtime growth review

The wrapper took 0.332 seconds longer than M228 round 2 (0.06%) and
19.993 seconds less than batch-start M225 (3.39%). CLI was the last
test task in all three runs. The expanded linkage case took 13.821
JUnit seconds, up 0.936 from M228 and 1.753 from M225. Neither the
wrapper nor any individual case reached an investigation threshold.
JUnit sums measure work across overlapping forks.

| Group | Cases | M225 JUnit seconds | M228 round 2 JUnit seconds | M229 JUnit seconds | Median case delta to M228 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 12.068 | 12.885 | 13.821 | +0.936 |
| Unchanged CLI | 98 | 559.476 | 538.498 | 538.289 | −0.003 |
| Unchanged JVM | 421 | 788.935 | 770.289 | 758.271 | −0.017 |
| Unchanged checker | 174 | 118.277 | 111.643 | 111.308 | 0.000 |

The unchanged compile-and-launch linkage peers stayed within 0.304
seconds of M228. Historical String took 8.188 versus 7.917, boxed
Float took 8.386 versus 8.690, selected leaves took 9.559 versus
9.561, Contextual took 6.491 versus 6.479 and Float's independent
consumer took 22.713 versus 22.586. Both baseline comparisons are
in `build/m229/completion/timing.json`.
[M228 round 2](milestone-228-selected-array-sequence.md#round-2-runtime-growth-review) ·
[M225 baseline](milestone-225-selected-string-contains-every.md#2026-11-26-fresh-clean-validation)

## 2026-11-26 reproducible product and relocated replay

~~~powershell
$first = 'build/m229/repro/first-export'
$second = 'build/m229/repro/second source export'
$builder = 'org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder'
java -cp 'cli/build/parser/lib/*' $builder --selected-string-contains-every $first build/m229/repro/first-output
java -cp 'cli/build/parser/lib/*' $builder --selected-string-contains-every $second 'build/m229/repro/second output'
~~~

The two builds from independently staged directories took 5.534 and
5.230 seconds. The JAR and selection report match byte for byte.
The product has 95 classes and 27 resources, with 121 indexed payloads
matching their recorded sizes and SHA-256 digests. The 52 existing
emitted branch rows are retained, and one row attributes
`Iterable.ceylon:294` to the static default-body binding. Both exports
and the bundled pins match for the nine Ceylon units in the linkage
path and native Array.java. The existing ArraySequence binding table
continues to account for the native and checked result owners.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `5c144706ad9db05ee003777a9cca3d372a9445ffb3bf714ca9f410042e3b3f81` |
| `selection.tsv` | `6bc0d4486a7aa9d63aea3dde6b0979b82728d34a1a127ddeaf10e3ca46d1e194` |

The class delta from M228 is the new Iterable member and updated line
tables for the five generated map, take and skip classes in the same
generated file. Those five classes have identical executable
disassembly and descriptors. The native Array and checked ArraySequence
and Empty implementation payloads remain byte-identical. The new binding
record, updated omission ledger and indexed payload sizes agree with the
published class and selection report.

An additional standalone replay compiled the Ceylon producer with the
source-launched CLI, compiled the Java caller against the published
artifacts and launched both after relocation with
`-Xverify:all --limit-modules java.base`. The Category observer printed
the expected seven Boolean lines and its Iterable assertions passed.
The existing ordinary Array witness compiled and ran separately against
the M229 JAR and the admitted M228 JAR. Each strict launch printed
`3`, `1`, `-1` and `3`.
The replay commands and logs are in `build/m229/replay.ps1`,
`build/m229/replay.log`, and the product comparison and provenance are
in `build/m229/repro.log`.

## 2026-11-26 implementation handoff

The frozen M229 candidate is ready for independent review. The selected
product and branch report are under `build/m229/repro/first-output/`.
The clean evidence identifies the candidate by manifest and base revision.
The review can inspect the checked default and the bounded caller binding,
its preserved refinement entry points, and the relocated producer and
runtime owners. The selected path admits finite inherited
`Iterable<Integer?,Null>` producers with explicit descriptors for this
materialization. Wider linkage and whole-artifact replay remain open.
[Investigation and handoff](../../specs/r4-selected-iterable-sequence-handoff.md)

## 2026-11-26 independent review round 1

**APPROVED.** The reviewer verified all 947 frozen inputs and the clean
evidence for all 694 tests. The runtime growth comparison against M228
round 2 and batch-start M225 was accepted. An independently staged
export verified all 257 source streams and reproduced the published JAR
and selection report. All 121 indexed payloads matched. The reviewer
independently verified the bounded JVM binding, descriptor and receiver
transport, and the separately compiled Ceylon producer in the strict
relocated replay. The classpath reader refused archives with a changed
or missing binding record. No actionable findings remained.
[Clean evidence](#2026-11-26-fresh-clean-validation) ·
[Product evidence](#2026-11-26-reproducible-product-and-relocated-replay)

## 2026-11-26 closure and batch reassessment

The working and staged code, build and fixture inputs matched the
independently approved 947-path manifest
`b063a22453c3227231bbf12238cdb33022569582769a88585f6c0365ce33d35e`.
The M229 linkage scope and the approved M226–M229 R4.2 batch are
closed. M226 links the second checked Category default through the
native String membership path. The staged M227–M229 work links native
nullable Integer storage and live List tails, native snapshots and
checked sequence views, and the original inherited Iterable
materialization on a separate Ceylon producer. The selected product
adds one emitted source row over M228 and accounts for 95 classes and
27 resources in its own profile.

The complete mixed artifact still requires remaining collection
refinements, native owners and generated templates, and the mixed
metamodel and serialization support dependencies. Wider sequence
dispatch and reification also remain R4.2 work. R4.3 still needs
whole-target inventory reconciliation across those compiled classes
and resources. R4.4 still needs independent source-only rebuilds and
relocated scalar and combined witness replay on that complete
artifact. The bounded replay in this batch establishes the collection
path in the selected product.
[Target inventory](r4-inventory.md) ·
[Independent review](#2026-11-26-independent-review-round-1)
