# M34 implementor handoff — lazy filter

**Closed 2026-11-18** after independent round-3 APPROVED and explicit user
“Close and commit M34.” authorization. See [closure](../docs/history/milestone-34-lazy-filter.md#2026-11-18-milestone-closure).

**Approved 2026-11-18. Implementation and independent round-3 review complete; closed with user authorization.**
Baseline `7ef47797cfa20b89f60b2d9995aea4224d8ff438`, closed M33, initially clean.
Read [spec 034](034-lazy-filter.md), the [investigation](../docs/history/milestone-34-lazy-filter.md),
AGENTS/PLAN and [development feedback](../docs/usage/development-feedback.md).
Planning edits are Markdown only; ignored scratch probes are not maintained tests.

## 1. General bounded producer lowering

In `jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java`, inspect
`SYNTAX`/`syntax`, `selectStreams`, `element`/`streamApplication`, `closed`,
`exactStreams`, `expr`, `lambda`/`localRead`, `Frame` and owner capture. Current
syntax rejects SequenceEnumeration before semantic lowering; there is no lazy
producer IR. Existing statement `stream` is consuming traversal, not a resumable
producer. Do not repurpose its loop-else state as a comprehension cursor.

Recognize exactly one comprehension inside a brace enumeration, with one
ValueIterator, optional single Boolean guard and expression clause. Reject
unsupported enumeration/clauses before emission, including unused declarations.
Retain exact source/result Logical applications separately from private carriers.
Permit opaque owner Element only for the verified original filter; do not relax
M33 `memberContract` to admit map or arbitrary protocol-valued generic results.

Add explicit typed producer/capture/init/next operations in `ScalarIr.java` as
needed. Reuse existing exact Iterator/Iterable References and slot bindings;
synthetic classes need no fabricated frontend declarations or placeholder types.
Extend `ExpressionRegions.java` and `JavaEmitter.java` exhaustively so captures
are sequenced at construction, source evaluation at iterator creation, and
guard/yield effects within next. Deferred expression regions must never be
hoisted into construction or a preceding call site. No AST/model leaks into IR.

An iterable packages captures; each iterator packages one underlying iterator
and the required context. The source iterable expression must remain a deferred
region, not a saved eagerly evaluated value. A source that itself returns shared
iterator state must not be cloned. The pull loop checks Finished before cast,
then guard, then yield. Follow the specified post-exhaustion pull behavior.
Reuse numeric/Boolean boxing and optional String/reference transport.

Reuse immutable lexical and owner capture rather than adding mutable cells.
Analyze source, guard and yield captures, preserve nested lambda scope and
per-element snapshots, restore lowering scopes/loops after synthetic bodies, and
enforce generated constructor slot limits. Existing captured-owner fields remain
live reads in the region where the source expression occurs.

Runnable checkpoint after approval: the spec's direct-comprehension oracle and
unguarded variant; tracing construction/iterator/next; two independent traversals;
nullable payload and differing closed E/R. Confirm malformed/unsupported forms
still fail before javac. No original source credit at this checkpoint.

## 2. Verified original filter, selection and dispatch

In `typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedStreamUnit.java`,
add filter to the checked executable capability, verifying its shared/default
nongeneric declaration, one required Boolean(Element) functional parameter,
exact Iterable<Element,Null> result and original comprehension shape under the
existing whole-file pin. Current DEFAULTS/verifier assumes non-fold functions
return Boolean/Integer/void and have block loops; do not weaken those assertions
globally. Preserve all original/unselected declarations in the checked model.

In `ScalarLowering.selectStreams`, introduce filter demand separately from fold.
Find demand through actual/refined identities, direct/retained uses and admitted
comprehensions; a standalone comprehension needs stream protocols even when its
type is inferred. Existing M33-only programs must select no filter implementation.
Lower the selected original AST body via the same construct as user code.

Inspect `functionStage`, stream member calls, `reference`, `boundary`,
`declarationReference` and refinement agreement for exact protocol result
substitution. Do not compare merely erased carriers or method names. Ordinary
closed source methods returning comprehensions and actual filter overrides use
the same protocol return path. Retained filter binds one receiver and invokes
the actual method when called; predicate construction stays ordinary argument
evaluation. A class override that returns its supplied source must not construct
or traverse an inherited filter in a hidden preamble.

Synthetic producers inherit genuine selected defaults through the existing
private interface; do not duplicate original bodies per concrete E/R. Filter
results must compose with direct loops, original any/every/count, size/each and
M33 fold and with another separately constructed filter/comprehension stage.
No Category identity/contains slot or other unselected member is synthesized.

Runnable checkpoint: the spec's filter oracle, combined original source-map assertion,
retained/exact-view/actual override witnesses, empty/all-rejected/infinite early
stop, null/identity and scalar carrier boundaries. Confirm construction and
deferred exception timing with source/iterator/predicate/yield trace points.

## 3. Maintained validation and review handoff

Extend these existing families rather than adding milestone runners:

- `jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/StreamCompilerTest.java` and
  `jvm/src/test/resources/programs/streams/success.ceylon` / `expected.txt`.
  Combine positive traces, carrier cases and composition in shared compilations;
  keep rejection causes independently located. Inspect filter original locations
  (declaration/body at Iterable lines 471–477) and actual guard/yield nodes.
  A combined fold+filter demand emits eight original Iterable bodies, filter
  without fold emits seven, old M32-only emits six. Preserve existing checks.
- `typechecker/src/test/java/org/eclipse/ceylon/compiler/typechecker/semantic/StreamProtocolTest.java`
  for verified declaration/callback/result/AST identities and detached/fresh model
  behavior. Preserve whole resources and provenance tests.
- Existing callable/reference tests for exact signatures, immutable captures and
  nested scope interaction; no blanket matrix of unrelated combinations.
- `cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java`, especially
  `isolatedSourceStreamsClassesJarAndTransactionalFailures`, using the expanded
  shared fixture for real classes/JAR output, java.base, relocated inputs/empty
  home, jdeps, statuses/streams, output protection and trusted resource failures.

Focused commands during edits, run one suite at a time:

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

These are proposed future commands, not executed planning evidence. Broaden
affected capture/sequencing families after code changes, not by historical gates.
After freezing code/build/fixtures, use one timed completion invocation:

~~~powershell
$m34Timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$m34Exit = $LASTEXITCODE
$m34Timer.Stop()
"exit=$m34Exit elapsedSeconds=$($m34Timer.Elapsed.TotalSeconds)"
~~~

All participating tasks must be fresh; elapsed must be below 600 seconds. The
closed baseline is 381 tests (40 CLI / 232 JVM / 109 checker), 542.0012243 s.
Only 57.9987757 s historical headroom is available; new cost cannot be promised.
Keep prior IDs/coverage; combine fixtures and inspect stalls before retrying.
An over-budget necessary suite leaves completion open, without raised deadlines.

Record commands/environment/time/exit/totals/coverage in development-feedback
history and implementation evidence in the M34 record. Freeze a reviewable input
manifest including added/deleted paths, preserve all 200 source streams/115 native
descriptors, and update IMPLEMENTED usage/provenance credit only when demonstrated.
Provide source-map/body evidence separately from output. No sibling production
inputs, network discovery or new runtime library dependency. Independent review
may reuse identical full evidence and probe uncovered risks; closure/commit
requires separate explicit authorization after review acceptance.
