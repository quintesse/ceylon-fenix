# M36 — original stream element access and search

## 2026-11-18 proposal at closed M35

**Phase: awaiting scope approval.** The checkout started clean on M35
`3d73fa41e12644dce221289fa1c108a3de85db4c`. The Astra High investigator
compared the bundled originals, checked frontend model and JVM lowering, and
ran focused baseline probes. The [proposed spec](../../specs/036-stream-element-access.md)
contains the executable oracle, scope boundary and conditional implementor handoff.

| Candidate | Observable result | Dependencies, cost and follow-on |
| --- | --- | --- |
| **Original first, last, getFromFirst** | Observe the head, final or indexed element of an exact source or mapped stream, with null on absence. | **Moderate.** Shares optional primitive transport, exact member slots, stream iteration and Finished narrowing. Original first/last are block getters and first needs a bounded proof of the Absent assertion. Original last adds a first dispatch dependency. Existing for/else can express indexed exhaustion. Establishes the optional result channel for subsequent search. |
| Original find/findLast | Return the first or last matching non-null element. | **Higher.** Needs the same optional result channel plus exact substitution of `Element&Object` for the callback and ordered short-circuit narrowing in the original two-condition list. Builds naturally on element access. |
| Original reduce | Use the first element as seed, run the reducer over the rest and return absent on an empty stream. | **Higher.** Fold provides opaque accumulation, but the original reducer uses `Result\|Element` as a callback input and accumulator, returns `Result\|Element\|Absent`, and asserts Absent on empty input. Needs a carrier and admission rule for heterogeneous generic unions. |
| Original flatMap/expand | Pull a lazy, flattened stream of projected streams. | **Higher.** M35 provides map for closed leaf results. These originals also require stream-valued elements, related Absent types, and nested resumable traversal for expand's two generators. This is a separate lazy producer increment. |

Closed M35 recorded 384 fresh passing tests in 576.2206576 seconds and
49 executable original bodies, including eleven Iterable defaults.
Those are the [M35 closure results](milestone-35-stream-map.md#2026-11-18-milestone-closure).
M36 completion timing and credit remain prospective.

### Baseline observations

The live checked-model probe found unowned `AttributeGetterDefinition`
nodes for `first` and `last` and an unowned `MethodDefinition` for the
indexed form. The open getters return `Absent|Element`; the method returns
`Element?`. The checked first assertion tests the original owner Absent
against genuine null, and the last initializer resolves to the original
first getter. On an exact Integer stream all three results close to
`Integer?`. The retained indexed member closes to `Integer?(Integer)`.

The combined public example, its three individual access forms, and a
standalone optional Integer transport probe passed typechecking and failed
JVM compilation. The source block-bodied actual exposed an independent
syntax-admission gap at the getter declaration. A wrong String index
triggered the expected checker diagnostic. A mapped String control with
indexed stream for/else compiled and ran under `java.base`, printing
`2\nabsent\ntrue\n`. This establishes the current statement capability,
while execution of the three originals remains a proposed result.

With Temurin 25.0.4.1+1, the four staged project JARs matched the local
build JARs. The investigator ran 15 typechecks, 15 compiles, two java.base
control launches and one live checked-model inspection. All 13 failed
compiles stopped before publication. The second control preserved nullable
text and printed `retained\n`. A text-only first access isolated the missing
getter even without optional primitive transport. A legal covariantly
narrowed actual, homogeneous reduce, find, a two-generator comprehension
and an `{Integer?*}` parameter all passed semantic checking and remained
outside the M35 backend boundary. No full suite ran during investigation.

From the repository root, use the saved fixture and a fresh output path:

~~~powershell
$probe = 'build/m36-investigation-3d73fa4'
$source = "$probe/public.ceylon"
java -cp 'cli/build/parser/lib/*' cli/typecheck.java $source
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/replay-public" $source
java -cp 'cli/build/parser/lib/*' "$probe/LookupModel.java" $source
~~~

The ignored scratch directory also has `probe.py`, `results.json` and
the supplemental text getter and narrowed actual inputs. For the for/else
control compile `m35-control.ceylon` with the same command and a separate
fresh output path, then launch `org.eclipse.ceylon.fenix.generated.Program`
from its `classes` directory with `java --limit-modules java.base -cp`.

## 2026-11-18 expanded approval and implementation

The user approved both element access and search. The [approved spec](../../specs/036-stream-element-access.md)
covers five original defaults with the same exact M35 stream domain. The compiler
selects their checked declarations on demand. The original `last` body selects
`first` and reads it through its virtual slot. The original `first` proof
checks the identity of its assertion and folds it only under the closed owner
Absent=Null rule, preserving its narrowed null binding for the return.

The closed result boundary reuses private numeric boxes already used for stream
elements and Java Boolean for the optional Boolean case. Present scalar views
unbox in the successful branch of the null check. Concrete references and
String retain their existing nullable carriers. The original search guard
lowers through a presence branch around the Boolean guard. Original
`Element&Object` closes to the non-null callback argument through checked
substitution. Source statements may use the same pair in an `if` without
an else branch. Adaptation preserves exact callback signatures and virtual
method/getter slots. The bundled Ceylon and native sources match the baseline bytes.

### Focused evidence

- The checker identity test and staging run passed from the repository root.

  ~~~powershell
  .\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :cli:prepareCompiler --offline --console=plain
  ~~~

  The test verifies all five owners, the distinction between the two open
  result shapes, the search callback intersection and the genuine-null
  assertion identity. The closed M35 byte pins remain in force.
- The existing JVM and real CLI stream families passed together:

  ~~~powershell
  .\gradlew.bat :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
  ~~~

  The integrated oracle adds 137 lines for a total of 409. It covers
  all five operations on empty streams, optional scalar recovery, nullable
  text and reference elements, index evaluation, last's second traversal,
  override and retained binding effects, ordered search and source guards.
  The source map shows the original five bodies. The M35-only JVM control
  omits them. The separate CLI selection control references last and emits
  first plus last, omitting the indexed method and both search bodies.
  The widened retained search callback exits 1 with a located diagnostic
  and no output directory. API rejection batches additionally exercise
  checked wrong arguments, missing presence proof, narrowed actual results,
  nonempty and nullable-primitive streams, and unsupported guard forms.
- The existing `GenericReferenceCompilerTest.unsupportedNumericDomainsFailInUnusedDeclarations`
  passed after its standalone Float? and Byte? rejections were replaced by
  valid checked heterogeneous-union cases. The stream fixture exercises
  Float? and Byte? positively. A staged public scratch probe also exercised
  standalone optional arguments/results and a retained exact optional
  signature, eager and computed getters, and primitive null branches.

### First frozen run and return-conversion correction

The first frozen `test --rerun --offline --no-build-cache --console=plain` run
exited 1 after 417.8461649 seconds. The JVM suite reported three failures in
`NullableTextCompilerTest.reversedPostGuardsNestedBindingsAndInvocationDiscard`,
`ReferenceObjectCompilerTest.originalComparisonExecutesIntactUnit` and
`ReferenceObjectCompilerTest.pinnedFinishedHasOneLazyOwnerPerApplicationAndLoader`.
The added conversion ran on ordinary expression bodies, so it rejected a
discarded nullable-text result in a void body and inserted unnecessary casts
around Comparison and Finished values. The return path now converts to the
physical slot only when that slot differs from the checked result carrier.
The first input manifest and failure reports remain in `build/m36-validation/`.

The three affected tests and the stream oracle passed on the corrected code
in a 13-second focused Gradle run.

~~~powershell
.\gradlew.bat :jvm:test --tests '*NullableTextCompilerTest.reversedPostGuardsNestedBindingsAndInvocationDiscard' --tests '*ReferenceObjectCompilerTest.originalComparisonExecutesIntactUnit' --tests '*ReferenceObjectCompilerTest.pinnedFinishedHasOneLazyOwnerPerApplicationAndLoader' --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --offline --console=plain
~~~

## 2026-11-18 frozen completion and review handoff

**Phase: ready for independent review.** Baseline is the closed M35 commit
`3d73fa41e12644dce221289fa1c108a3de85db4c`. The corrected candidate passed
the full suite on Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS and Gradle
9.2.1. The wrapper took **466.5485706 seconds** to exit 0. Each participating
test task executed freshly, giving **384 passing tests** (40 CLI, 233 JVM,
111 checker) with zero failures, errors or skips. All 384 M35 test IDs
are present. The timer used the ordinary test command for compiler-source
and fixture changes.

~~~powershell
$m36SuiteTime = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
$m36SuiteExit = $LASTEXITCODE
$m36SuiteTime.Stop()
$m36SuiteTime.Elapsed.TotalSeconds
$m36SuiteExit
~~~

The separate staged product replay ran the real compiler and launched
the classes and executable JAR under `java.base`. Each run exited 0 with
empty stderr and the exact 409-line oracle. `jdeps` reported `java.base`.
The retained search-only replay matched its nine-line trace with a single
`read once` marker. It emitted original `find`, omitted the other
four M36 bodies, and executed a same-name source `findLast` without selecting
the library method. The isolated CLI suite checks that selecting `last`
also emits the original `first`.

The evidence credits **54 original bodies in 27 complete unchanged files and
five intact selected-body files**, including sixteen original Iterable defaults.
All 200 bundled Ceylon streams matched both M35 and the pinned upstream bytes.
The staged checker JAR contains the same 200 streams. The native retention
ledger still verifies 115 descriptors, with 110 original bodies and five
previously documented adaptations.

The 482 code, build and fixture paths matched before and after the wrapper
run. Their SHA-256 manifest is
`ecc1987808b334320b7c1c646b654f844df29158a9b056bb94cdefe740885243`.
The full working-tree inventory for review is
`build/m36-validation-round1/candidate-files.json`, with its digest and
path-set delta in `candidate-summary.json`. The same directory retains
`completion.log`, `completion.json`, `counts.json`, before/after input
manifests, XML report copies, test ID delta, staged-source verification,
and `product/results.json` with the launch commands and artifact digests.

## 2026-11-18 independent review round 1 and documentation fix

Round 1 returned **CHANGES REQUIRED** for two stale exclusions in the JVM usage
guide. The review verified the 841 candidate paths and 482 frozen inputs. The
reviewer's CLI probes exercised optional scalar storage and narrowing, argument
order, actual dispatch and rejected applications. Probe inputs and observations
are in `build/m36-review-round1/`.

The numeric and Byte sections now describe exact optional scalar transport and
link to the M36 rules. Those rules cover standalone parameters and results,
direct and retained calls, and stream-access results. The fold, comprehension
and stream element boundaries still exclude optional primitives in those
positions. [JVM usage guide](../usage/jvm-execution.md#element-access-and-search)

**Phase: ready for independent review round 2.** The 482 compile, build and
fixture paths were checked byte-for-byte against the 466.5485706-second
completion run. Its 384 fresh passes apply to this candidate. The round-2
inventory and comparison are in `build/m36-validation-round2/candidate-files.json`,
`candidate-summary.json` and `round1-comparison.json`.

## 2026-11-18 independent review round 2

**APPROVED. Phase: awaiting user closure.** The retained independent Sol High
reviewer verified both usage corrections and all 841 paths in the round-2
candidate inventory. The manifest SHA-256 is
`65266b3b59ac702112cb4e0db02d9d34ec3b2950c33900b390d7eb609acd453e`.
Only the plan, milestone record and usage guide differed from round 1.
All 482 frozen inputs matched the completion manifest. The reviewer reused
the 384 fresh passes in 466.5485706 seconds and replayed the classes and
executable JAR under `java.base`. Each replay exited 0, matched all 409
stdout lines and produced empty stderr. Four staged JARs still matched the
local build JARs. No findings remain.

The approval status edits to the plan and this record followed the review.
The round-2 manifest identifies the reviewed inputs.

## 2026-11-18 milestone closure

The user accepted the independent round-2 approval and authorized closure
and commit. **M36 is closed.** [Approved contract](../../specs/036-stream-element-access.md)

Closure checked the working tree and Git index against all 841 reviewed paths
and 482 frozen inputs, including the added and deleted path inventories. The
two approval-status amendments were reconciled by reconstructing the reviewed
plan and milestone record and matching their approved SHA-256 hashes.
The staged implementation was verified against the same frozen manifest.
Evidence is in `build/m36-validation-round2/closure/`.

The matching offline run passed 384 fresh tests (40 CLI, 233 JVM and 111
checker) with exit 0 in **466.5485706 seconds** and zero failures, errors or
skips. Each reviewed class-directory and executable JAR run under
`java.base` matched the 409-line oracle with empty stderr. The retained source
evidence credits 54 original bodies across 27 complete files and five intact
selected-body files, including sixteen original Iterable defaults.
