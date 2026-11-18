# M34 performance correction handoff

**Closed 2026-11-18** after independent round-3 APPROVED and explicit user
“Close and commit M34.” authorization. See [closure](../docs/history/milestone-34-lazy-filter.md#2026-11-18-milestone-closure).

2026-11-18, Astra High investigation. The user authorized continued investigation
and bringing the suite back under budget. This is a measured compiler performance
correction proposal within M34, not a language or library scope change. Production
inputs still match the 482-path `31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56`
manifest. R2-F1 remains open; neither full completion nor review approval is claimed.

## Implement the structural flow summaries

Exact tested scratch patch:
`build/m34-validation/performance-investigation/followup/proposed-flow-facts.patch`.
Before/prototype file hashes are `followup/prototype-files.json`. Full prototype
sources are `performance-investigation/flow-facts/SpecificationVisitor.java` and
`SemanticPipeline.java`. Do not import the discarded lookup-order or lexical-pruning
prototypes: they are separate experiments and are not part of this proposal.

Only two production paths need the change:

- `typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/analyzer/SpecificationVisitor.java`
- `typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/SemanticPipeline.java`

The existing flow pass visits the compilation unit once for every declaration.
Each visit repeats the same structural continue scan and two block-termination
queries. Keep every semantic visitor, declaration, order and diagnostic check.
Share only the following derived facts among declaration visitors for one unit:

1. For each statement, the last `Continue` encountered by the existing nested
   ContinueVisitor and the identity set of all continues it encounters. Preserve
   its existing exclusions for declarations and nested while/for statements and
   its exception handler. Original `cv.found` becomes membership of the current
   non-null `olc`; clearing `olc`/`olcs` and all other flow-state updates stay intact.
2. `blockEndsInReturnThrow(block)`.
3. `blockEndsInReturnThrowBreak(block)`.

The two Boolean computations retain their original recursive bodies. Wrappers
memoize by block identity; null continues to return false. Store false distinctly
from an absent entry. `blockEndsInBreak` retains its original conjunction.

Create the summary owner in SemanticPipeline **inside the per-unit final-flow
loop**, after that unit's TypeHierarchyVisitor and ControlFlowVisitor, before
its declaration loop. Pass it to each SpecificationVisitor for that unit. Keep
the original constructor available, delegating to its own fresh owner where
needed. No static or cross-unit/invocation storage, TypeCache policy changes,
AST/model reuse, semantic-pass skipping or concurrency change.

The prototype stores a completed private ContinueVisitor as its continue fact.
For production, prefer a small immutable summary (last node plus an unmodifiable
identity set) to make its lifecycle explicit. This is a representation cleanup,
not permission to alter traversal boundaries or membership semantics. Retain
identity semantics rather than relying on structural equality of AST nodes.

## Why the lifetime is valid

Expression/type analysis and flow prerequisites precede these queries. The
SpecificationVisitor and interleaved SelfReferenceVisitor do not rewrite AST
structure or type models; they add diagnostics and update their own visitor
state. Their source contains no model/AST setter calls. The termination helpers
read block shape and already-resolved true/false/nonempty-iterable types.
Their results do not depend on the declaration currently being checked.

The continue summary replaces only a pure nested scan. All declaration-specific
flags, loops, initialization state, captured/forward-reference checks and errors
are still computed independently. The owner and its AST identity keys become
unreachable when the unit's final flow pass ends; neither ASTs nor summaries are
stored in results or reused by a later check. An exception during computation
must propagate and must not create a successful cached entry.

Preserve imported headers and record the significant adaptation in IMPORTS.md
against upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`, original path
`typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/SpecificationVisitor.java`.
No `.ceylon`/native implementation or public library API changes or source-credit
increase. Compiler API changes are not constrained by library preservation.

## Executed evidence

All evidence is under `build/m34-validation/performance-investigation/followup/`.

- `facts-alternating-a/` and `facts-alternating-b/`: baseline and prototype
  alternate inside one JVM using separate compiler classloaders and fresh
  models/output directories. Both orders were exercised, with three warm-up
  calls per compiler before seven measured calls. Prototype mean wall cost
  **1.000502 vs 1.192981s (16.13% lower)** in candidate-first order and
  **1.171480 vs 1.464159s (19.99% lower)** in baseline-first order. Thread CPU
  savings are 15.25% and 19.03%. The latter records 258 vs 282ms total GC time
  across the seven measured calls: GC difference does not explain the gain.
  There is no JFR recording or affinity override. Summary: `alternating-summary.json`.
- `counted-once/`: one compile still analyzes 200 bootstrap units plus its user
  unit and runs **5,152** SpecificationVisitors. Continue queries **310,749**
  require only **1,807** scans; return/throw queries **304,749** and
  return/throw/break queries **212,357** each require **1,131** computations.
- `facts-families.log/json` and `facts-families-xml/`: real Gradle workers,
  **151 fresh tests passed** (109 complete checker tests and 42 JVM
  Callable/GenericCallable/Stream tests), exit 0, no skips/failures,
  **99.6833987s** wrapper through exit. This includes original stream execution,
  fresh bootstrap/isolation and semantic diagnostics. Incremental build;
  diagnostic classpath overlay only, not completion evidence.
- `DiagnosticProbe.java` / `diagnostic-equivalence.log`: all **15** public checker
  baseline/prototype comparisons match success and complete diagnostic text,
  locations and codes. Cases cover conditional assignment, nested continue/break,
  multiple declarations, defaults and capture, return/throw, class initialization,
  constructors, refinement, switch, nonempty loops and adjacent functions.

Earlier separate-process timing swung from 30.2s to 20.9s on unchanged code.
Those runs do not establish optimization benefit. The interleaved measurements
above control that confound. The measured improvement is substantial, but a
sub-600 full result is still to be demonstrated; do not promise it from estimates.

## Implementation and validation checkpoints

1. Apply/clean up only these two production changes and provenance documentation.
   Add a compact behavior regression in the existing checker family for multiple
   declarations sharing nested continue/return/break shapes, preserving exact
   definite-assignment diagnostics. Reuse the differential cases as appropriate;
   do not turn all 15 scratch comparisons into separate expensive tests.
2. Run the complete checker family and affected JVM stream/capture/loop families
   on actual production classes. The prototype command was:

   ~~~powershell
   .\gradlew.bat :typechecker:test :jvm:test --tests org.eclipse.ceylon.fenix.jvm.CallableCompilerTest --tests org.eclipse.ceylon.fenix.jvm.GenericCallableCompilerTest --tests org.eclipse.ceylon.fenix.jvm.StreamCompilerTest --offline --no-build-cache --console=plain -I build/m34-validation/performance-investigation/followup/all-test-snapshot.init.gradle -PprobeSnapshot=flow-facts
   ~~~

   Omit the scratch `-I` and `-P` arguments for production validation. Include
   LoopCompilerTest for changed continue-summary behavior. Keep all original
   tests and real CLI/classes/JAR executions in the maintained full suite.
3. Freeze final code/build/tests/fixtures and run exactly one required timed
   clean offline completion command from the development guide. Capture all
   fresh tasks/tests/IDs, environment, before/after inventories and elapsed time.
   Preserve the old 668/680/681-second evidence. If elapsed remains >=600,
   keep R2-F1 open and report measured cost; do not silently add more tuning.
4. Hand the identified candidate and evidence to independent Astra Medium for
   round 3, including the summary lifetime/identity proof and existing resolved
   M34 functional fixes. No closure or commit is authorized.
