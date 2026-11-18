# M37 — original stream coalescing

## 2026-11-18 investigation at closed M36

**Phase: awaiting scope approval.** The checkout began clean on `main` at
`c684783261771da3ac84d5b7072c9dd535003d3d`. The proposed milestone would
make a stream of optional primitives usable through projection, narrowing and
accumulation, and execute the original `Iterable.coalesced`. The checked getter
uses the same single-generator structure as filter and the same positive
presence test used in search. Its new compiler capability is a narrowing
guard in a lazy comprehension. [Proposed spec and conditional handoff](../../specs/037-stream-coalesced.md)

### Candidates

| Candidate | Observable result | Dependencies, relative cost and follow-on |
| --- | --- | --- |
| **coalesced plus exact nullable primitive elements** | Map 1, 2, 3 to 1, null, 3. Size sees three elements, coalesced yields 1 and 3, and fold can carry an optional accumulator. | **Moderate.** M36 supplies the private four optional carriers and exact positive presence views. Extend element and generic-member admission, optional callback adaptation and the producer guard's scoped binding. One additional original body. Opens pipelines from nullable scalar computations and user-defined effectful narrowing comprehensions. |
| coalesced on the current element domain only | Remove null from a stream of String? or source-class references. | **Lower.** The same guard, checked intersection and virtual getter work would deliver this subset. M36 would continue rejecting an optional numeric or Boolean projection before the getter. This is a smaller independent scope if the validation cost of the four new elements is unacceptable. |
| reduce | Return absent for empty streams, the untouched first element for singletons, and a callback-produced result after that. | **Higher for the original heterogeneous contract.** The checked open callback input and accumulator are `Result\|Element`, and the method returns `Result\|Element\|Absent`. Finished tests, private fold adapters and the existing proof for the empty assertion help. A heterogeneous caller also needs canonical closed union transport, type tests and branch narrowing, including nullable and overlapping cases. Homogeneous closed applications could defer that problem, but would establish a narrower feature. Genuine heterogeneous unions would also help future reducers. |
| takeWhile / skipWhile | Expose a lazy prefix or the suffix after the first predicate failure. | **Higher.** Both originals contain nested anonymous stream/iterator objects, capture, `outer` and a `string` refinement. takeWhile uses mutable per-cursor state and an ordered Boolean/Finished condition. skipWhile scans during iterator acquisition, captures the first rejected element, then passes subsequent pulls through, and returns `emptyIterator` from Empty.ceylon on exhaustion. Integer skip also uses an anonymous producer and an effectful skip loop. Integer take includes an empty enumeration, nested iterator and inherited first forwarding. Reusable anonymous stream objects would unlock other lazy views. |
| flatMap / expand | Traverse a stream of streams lazily in nested order. | **Higher.** flatMap calls expand(map(collecting)). Expand has an input whose element is an exact Iterable, an absent type from each level, and two for generators with a resumable inner cursor. M35's private projection supports closed leaf outputs. Supporting nesting would add a complete original expand and enable more comprehensions. |
| defaultNullElements | Replace each null lazily with a provided default. | **Higher for the full result type.** The original calls map, introduces a method type parameter bounded by Object and returns a stream containing `Element&Object\|Default`. Heterogeneous defaults require additional union handling. It can reuse this proposal's nullable element domain when its result and callback contracts are addressed. |

### Executed probes

On Windows with Temurin 25.0.4.1+1, the four project JARs in
`cli/build/parser/lib` matched their local module build JARs by SHA-256.
Thirteen one-file examples ran through both public source-launchable CLIs.
Twelve passed typechecking. Only the M36 control compiled and published
output. All twelve failed compilations reported located diagnostics, returned
1 and left the requested output absent. The control ran with `java.base`,
exit 0, stdout `1\n6\n1\n` and empty stderr using M36 first, fold and optional
Integer transport. Scratch sources, the two drivers, captured outputs and
checked-model probe are in the ignored `build/m37-investigation/` directory.

| Case | M36 observation |
| --- | --- |
| Public example, smaller optional map | Checker accepts the programs. The backend rejects the exact nullable Integer element. |
| Original getter on an existing nullable String stream | Checker accepts the access. Backend reports an unsupported qualified member expression at the getter. |
| User presence guard and two exact getter refinements | Both shorthand and an explicit effectful guard binding typecheck. Comprehensions in user code and in String/Boolean source refinements reach the single-Boolean-guard restriction. |
| Heterogeneous reduce, takeWhile, flatMap | All pass the checker. Reduce reports unsupported `String\|Integer` at its callback and `String\|Integer\|Null` at the invocation. takeWhile and flatMap each report an unsupported qualified member. |
| Exactness boundary | Assigning a possibly-null-element stream to a non-null-element variable fails semantic checking. The reverse widening passes the checker and currently fails backend element admission. M37 must diagnose the latter as inexact transport after both types become executable. |

A separate Java source-launch probe used `CeylonTypechecker.check` and walked
the checked original in `executableStreamUnits()`. The owner is the original
Iterable, the node is an AttributeDeclaration and M36 reports it unowned for
execution. Its generator reads `this`, the guard reads the generator variable
and its yield resolves to the narrowed declaration of type `Element&Object`.
The four client stream types `{Integer?*}`, `{Boolean?*}`, `{String*}` and `{String?*}`
resolved their getters to `{Integer*}`, `{Boolean*}`, `{String*}` and
`{String*}`. For an optional Integer stream, the checker reported these member types.

~~~text
first   Integer?
next    Null|Integer|Finished
find    Integer?(Boolean(Integer))
fold<Boolean?>   Boolean?(Boolean?, Boolean?(Boolean?, Integer?))
~~~

To reproduce the main baseline observation independently of the scratch
directory, save the public program in the spec as `build/m37-public.ceylon`
and use an unused output path. Dependencies must already be staged locally.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java build/m37-public.ceylon
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m37-public-out --entry run build/m37-public.ceylon
~~~

The candidate comparison also uses inspection of the bundled original
[Iterable](../../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon),
[expand](../../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/expand.ceylon)
and [Empty](../../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Empty.ceylon),
the [M36 exact stream contract](../../specs/036-stream-element-access.md) and
the [library reuse investigation](../../specs/language-library-reuse-report.md).
No production inputs changed and no suite ran for this planning phase.
M36 closed with 384 fresh passes in 466.5485706 seconds, 54 original bodies,
27 complete files and five intact selected-body files. The new source credit
and all M37 execution and timing targets are prospective.

## 2026-11-18 approval and implementation

The user approved [spec 037](../../specs/037-stream-coalesced.md) for
implementation, validation and independent review. The checked original
getter is selected by declaration identity, including reads and exact
source refinements. Its result element is verified as the original owner
Element intersected with the original Object and its result Absent is Null.
The emitted default uses the same lazy producer path as source comprehensions.

The producer IR keeps the pull, nullable payload, bound present value and
yield in their evaluation regions. The emitter checks the original Finished
singleton first and takes a snapshot of the guard expression once per payload.
Open Element and its present view have distinct logical identities in the IR
even though they share an Object carrier. Optional primitive values use the
existing M36 carriers at exact stream and generic-member boundaries.

Focused validation from the project root passed this command on Temurin
25.0.4.1+1-LTS. Test reports for the run are in `build/m37-validation/`.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' --tests '*NullableTextCompilerTest' --tests '*ReferenceObjectCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

## 2026-11-18 first frozen timing and staged execution

The offline wrapper exited 0 with 384 fresh tests passing in
**604.8605217 seconds** on Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1. CLI, JVM and checker reported 40, 233 and 111 tests
respectively. The test ID set matches M36. The run exceeded the completion
limit by 4.8605217 seconds. Before and after manifests match across all
482 code, build, test and fixture paths, with SHA-256
`6764b8a77d3fd81bc6821e1be0ada678a172a5f5eec2677262b0be50c461219c`.

Compared with M36, summed JVM test-class time increased from 470.46 to
661.14 seconds across both JVM workers. Unedited
`GenericReferenceCompilerTest` and `JavaInteropCompilerTest` increased
by 38.65 and 24.14 seconds respectively. The modified `StreamCompilerTest`
increased by 6.12 seconds, and the shared real CLI stream case by 5.44.
These measurements include host effects and the expanded fixture.

A separate source-launcher replay copied the staged compiler JARs and
launcher into `build/m37-validation/product/ceylon-fenix/`, which has no
legacy sibling, and assigned an isolated user home. The exact public example
and shared fixture each compiled with exit 0 and empty stderr. Class-directory
and executable JAR launches under `java.base` matched the respective six-line
and 498-line oracles and exited 0 with empty stderr. Both `jdeps` checks
reported `java.base`.

Provenance compared all 200 bundled Ceylon sources with the M36 and pinned
upstream Git blobs. All matched byte for byte, including the staged checker
JAR entries. The native retention ledger still verifies 115 descriptors,
with 110 unchanged original bodies and five recorded adaptations. The
staged JVM JAR matches those recorded local native resources. The candidate
credits 55 original bodies in 27 complete unchanged files and five intact
selected-body files, including 17 Iterable defaults. Build and compiler
source inspection found no reference to the legacy checkout. The provenance
comparison accesses that checkout only for original Git blobs.

The wrapper log, XML reports, source and native proof, frozen inputs and
test ID delta are in `build/m37-validation/`. Staged run commands, stdout,
stderr and artifact hashes are in its `product/` directory.

### Timing diagnosis

A scratch A/B probe ran two fresh JVMs per variant. Each JVM warmed
up with five checks, then timed twenty identical checks of
`shared void run(){}`. The baseline variant shadowed only
`VerifiedStreamUnit` with the class compiled from M36, using the same staged
JARs and a 512 MiB heap for all samples. The samples in execution order were
20.340995 seconds on M36, 20.180884 and 20.431142 on M37, and 27.399804
on M36. This probe found no increased cost from the new verifier and observed
7.058809 seconds of variation between the two baseline samples. The checker
probe and raw timings are in `build/m37-validation/timing/`.

The unchanged frozen candidate entered a repeat of the same completion
command after the timing probe exited. All 482 path hashes matched before the
repeat and there were no other active Gradle test workers at launch. Its
evidence is in `build/m37-validation-repeat/`.

## 2026-11-18 repeat validation and independent review handoff

M37 is ready for independent review, round 1. The diff base is the closed M36
commit `c684783261771da3ac84d5b7072c9dd535003d3d`. The wrapper invocation
from `ceylon-fenix` used Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1.

~~~powershell
$m37SuiteTime = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
$m37SuiteExit = $LASTEXITCODE
$m37SuiteTime.Stop()
$m37SuiteTime.Elapsed.TotalSeconds
$m37SuiteExit
~~~

The wrapper exited 0 in **586.0007341 seconds**, with 13.9992659 seconds of
headroom. All three participating test tasks ran freshly. The XML reports give
384 passes, with 40 CLI, 233 JVM and 111 checker tests, and zero failures,
errors or skips. Model has no tests. All M36 test IDs are retained. The tests
extend the existing stream families with exact nullable mapping and folding,
all four optional primitive carriers, original-body selection, same-name
isolation, getter refinements, null handling in access/search/ordinary
callbacks and presence-guard timing and failure.

All 482 frozen inputs matched before and after both timed invocations,
manifest SHA-256
`6764b8a77d3fd81bc6821e1be0ada678a172a5f5eec2677262b0be50c461219c`.
The unchanged staged launcher and JARs match the relocated product replay,
which proved both output formats for both programs. The full working-tree
inventory for review is `build/m37-validation-repeat/candidate-files.json`.
Its digest and path-set delta are in `candidate-summary.json`. That directory
also contains the repeat log, timing, per-module XML, test ID delta, frozen
manifests and staged-source verification.

The main review points are the checked getter identities in
`VerifiedStreamUnit`, exact applications and virtual refinements in
`ScalarLowering`, and the snapshot, presence test and recovery order in
`ScalarIr.Producer`, `ExpressionRegions` and `JavaEmitter`. The shared stream
fixture and `StreamCompilerTest` exercise the observable behavior. The real CLI
case verifies exact class/JAR stdout, empty stderr, located rejection and
absent output. Timing remains the measured validation risk.

## 2026-11-18 independent review round 1 and fix

Round 1 returned **CHANGES REQUIRED**. The retained reviewer verified the
843-path candidate, 482 frozen inputs, test results and byte-for-byte source
identity. Independent probes passed for nullable primitive cursors, retained
generic dispatch, exact getter refinements, guarded effects and scoping, and
the rejection boundaries. One P2 finding concerned an unrelated property
read. `class Plain() {} shared void run(){print(Plain().string);}` passed
typechecking and then exited 3 because coalesced dispatch asked for a root
before confirming that the declaration had a registered JVM slot. In M36 this
program exited 1 with a located `Object.string` refinement diagnostic.

The fix checks membership before following the root declaration, as the
existing element-access helper does. The regression runs as a separate
one-file compilation in the CLI source failure family and checks the located
diagnostic, exit 1, empty stdout and absent output. The standalone fixture
avoids a registered `Object.string` override that would mask this failure.
The original failure was reproduced through `cli/compile.java` and is
recorded under `build/m37-validation-round2/`.

The revised real launcher diagnosed the multiline review fixture at
`plain-string.ceylon:3:11`, exited 1, produced empty stdout and left the
output absent. The focused JVM stream and CLI source-failure and packaged
stream tests passed this command from the project root.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.sourceFailuresAndEntryFailures' --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

## 2026-11-18 round-2 candidate validation

M37 is ready for independent review, round 2, with the same retained reviewer.
Only `ScalarLowering.java` and `CompileCommandTest.java` differ from
round 1 among the frozen inputs. The closed M36 diff base remains
`c684783261771da3ac84d5b7072c9dd535003d3d`.

One fresh `.\gradlew.bat test --rerun --offline --no-build-cache --console=plain`
run from `ceylon-fenix` on Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1 exited 0 in **584.5860923 seconds**, with 15.4139077 seconds
of headroom. CLI, JVM and checker tests executed freshly with 40, 233 and
111 passes respectively. All 384 test IDs are retained and there were zero
failures, errors or skips. The revised standalone `Object.string` case ran
inside the existing CLI source-failure test.

All 482 frozen input paths match before and after the run, manifest SHA-256
`3fe58fe8b3bdc281ae42de2045efb3cb5d89dd221ea68042bcfb22d8f56b6109`.
The full candidate inventory and digest are under
`build/m37-validation-round2/candidate-files.json` and `candidate-summary.json`.
That directory also retains the logs, XML reports, frozen manifests,
two-path input delta, and before/after launcher evidence for the finding.

The revised compiler distribution reproduced the six-line public and
498-line shared outputs in both class-directory and executable JAR forms
under `java.base`, with exit 0, empty stderr, and no legacy sibling in the
replay workspace. The product report identifies the exact staged JARs.
All 200 bundled Ceylon sources matched the pinned upstream and M36,
including their staged entries. The native ledger still verifies 115
descriptors with 110 unchanged bodies and five recorded adaptations.
Source credit remains 55 original bodies including 17 Iterable defaults.

## 2026-11-18 independent review round 2

**APPROVED. Phase: awaiting user closure.** The retained independent Sol High
reviewer verified the 843-path candidate inventory, SHA-256
`b6ec35b64755ca6d06dbfc16cf01c03d3d36f31d1a9427a3a4a83269d9d75758`,
and all 482 frozen inputs against the before and after manifests. Only the
lowering fix and CLI regression changed frozen inputs after round 1.

The reviewer independently replayed the standalone `Object.string` source
through the staged launcher. It reported the expected diagnostic at 3:11,
exited 1 and left the output absent. Exact concrete and interface getter
refinements and effectful guard regions passed independent `java.base` probes.
The reviewer verified the 384 fresh passes in 584.5860923 seconds, unchanged
test IDs, exact six-line public and 498-line shared class/JAR oracles, staged
JAR hashes, all 200 original source entries and the native ledger. There were
no actionable findings. The approval record updates documentation after the
reviewed inventory snapshot. The frozen implementation inputs remain intact.

## 2026-11-18 milestone closure

The user accepted the independent round-2 approval and authorized closure
and commit. **M37 is closed.** [Approved contract](../../specs/037-stream-coalesced.md)

Closure matched all 843 reviewed paths and 482 frozen inputs, including the
added and deleted path inventories. The plan, spec and milestone record
approval updates were reconciled by reconstructing their reviewed bytes and
matching their SHA-256 hashes. The staged implementation matched the same
frozen manifest. Evidence is in `build/m37-validation-round2/closure/`.

Closure reused the matching offline run of 384 fresh passes in
584.5860923 seconds with exit 0 and zero failures, errors or skips. The public
and shared class-directory and executable JAR runs under `java.base` matched
their six-line and 498-line oracles with empty stderr. Source credit is 55
original bodies across 27 complete files and five intact selected-body files,
including 17 Iterable defaults.
[Round-2 validation](#2026-11-18-round-2-candidate-validation) ·
[Independent approval](#2026-11-18-independent-review-round-2)
