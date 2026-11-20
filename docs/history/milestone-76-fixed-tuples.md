# M76 fixed listed tuples

M76 starts at closed M75 `64f305f5a0a58a55f2b4214633fec46bd20af78f`
under the [approved milestones](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)
and the [Tuple checkpoint](milestone-75-integer-range-collections.md#2026-11-20-tuple-checkpoint).

The JVM accepts direct listed nonempty tuple literals and eager immutable
locals with the same checked fixed shape. Lowering checks the genuine
Tuple owner, recovers the positions from the model, and uses a fresh
boxed array. The prefix is private and final, with an implicit canonical
Empty tail. Tuple literals evaluate each listed expression once from
left to right, including expressions that introduce their own prelude
statements. `[]` still uses the existing Empty singleton.

The native adaptation reads size, first, last, and bracket positions.
First and literal indexing recover the checked position type. Reads of
`last` preserve the checked element type, including its union and any
null case. A literal out of bounds typechecks as `Null` and still
evaluates the receiver. The private class implements no sequence
protocol. Lowering rejects escapes through parameters, results, captures,
mutable storage and wider collections, along with dynamic indexes,
tails, slices and spread.

[Usage](../usage/jvm-execution.md#fixed-listed-tuples) · [Native provenance](../../IMPORTS.md#m76-fixed-tuple-native-adaptation)

## 2026-11-20 focused validation and provenance

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --tests '*ConditionalExpressionCompilerTest.everyCanonicalBinaryCollision*' :cli:test --tests '*CompileCommandTest.fixedTuple*' :cli:prepareCompiler --offline --console=plain
.\gradlew.bat :jvm:test --tests '*CompilerPhaseTest.eventsAreOptInAndSyntaxAdmissionNeverBootstraps' --tests '*GenericCallableCompilerTest.listedFactorySyntaxFailuresRemainIndependentAndLocated' --offline --console=plain
python build/m76/provenance.py
~~~

The focused Gradle run passed in 1 minute 30 seconds. The added CLI case
compiles the fixture and checks its exact 18-line stdout, empty stderr,
and exit 0 under `--limit-modules java.base` in embedded classes,
an executable JAR, explicitly linked classes, and an explicitly linked
JAR. The oracle covers a listed expression with its own `let` region,
typed and inferred locals, exact head and position reads, present nullable
Integer storage, null String storage, last-element dispatch, both signed
Integer bounds, canonical Empty size, and a materialized sequence control.
The first and second expressions still print in order when a direct
literal receiver is indexed outside its bounds.

The JVM rejection case checks located checker errors for a valid position
with the wrong type and for positive and negative out-of-range positions
assigned to required types. Separate well-typed out-of-scope cases check
located JVM diagnostics before emission or publication. The existing slice
tests reject both bracket span shapes on fixed tuple locals. The existing
collision test covers the private Tuple class name in explicit dependency
directories and JARs.

The initial full run exposed two fixtures that used formerly rejected
listed tuples to test the syntax admission phase. Both now use tuple
spread, which still fails during that phase. The timed initial run was
stopped after 110.5856401 seconds when the two failures appeared. The
updated phase and generic callable cases passed their focused run in
3 seconds. The first run's log and manifest are in `build/m76/first-suite/`.

The provenance probe confirms that four Ceylon sources match the pinned
upstream Git blobs and the staged typechecker JAR byte for byte. It archives
the pinned native `Tuple.java` blob and verifies its constructor and read
anchors. The sibling checkout is used for this comparison. The compile
and launch commands take their inputs from this checkout, the staged
distribution and the explicitly linked local runtime.

## 2026-11-20 packaged validation

~~~powershell
pwsh -NoProfile -File build/m76/package.ps1
~~~

The same fixture matched its 18-line oracle and exited 0 with empty
stderr across all four launches. Raw streams, generated source and maps,
class directories and JARs are in `build/m76/`. Disassembly records the
private final boxed prefix, the nonempty check, size and endpoint reads,
and both signed comparisons before narrowing the index.

## 2026-11-20 frozen candidate and completion

The offline wrapper ran all three test tasks freshly and exited 0 in
**490.6889934 seconds**. The suite passed **451 tests** with zero failures,
errors or skips. The 514 code, build and fixture inputs match before and
after, with manifest SHA-256
`84a27bf7aafdc9fc0f59ad8714b1ac16ec959130c49ca6f81df5bf337aba7fd9`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m76-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** Independent review matched all 514 inputs to the frozen
manifest and reused the fresh offline result. The reviewer checked all
four packaging oracles and the pinned Ceylon and native sources.

Production probes covered coexistence with integer Range and Empty,
explicit Tuple types and a user-defined class named Tuple, signed radix
indexes, nullable mixed last reads, and the effects of evaluating a failing
initializer with an unused indexed result. Additional rejection probes
checked deferred transport and consumer forms, including Tuple capture,
widening, runtime indexes and a `let`-bound Tuple. The supported local
scope is ordinary eager immutable declarations. Checker diagnostics
remained located for incompatible assignments to checked positions.
The independent probes and output are in `build/m76-review/`.

## 2026-11-20 milestone closure

Closed M76 after independent round-1 approval under the user's approved
one-commit-per-milestone batch. The live tree and Git index matched the
inventory and bytes of all 514 reviewed code, build, test and fixture
inputs. Verification is in `build/m76/closure/`. The M75 Tuple checkpoint
is included in this commit. M77 is the next approved milestone.
