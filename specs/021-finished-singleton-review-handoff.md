# M21 independent review handoff

Review the implementation against [accepted spec 021](021-finished-singleton.md)
and the [implementation handoff](021-finished-singleton-implementation-handoff.md).
Baseline is `7571332`; the candidate is in the shared working tree. Independent review round 1 approved the candidate with no actionable findings;
see the [review record](../docs/history/milestone-21-finished-singleton.md#2026-11-16-independent-review-round-1).
The user authorized milestone closure and commit on 2026-11-16; see the
[closure record](../docs/history/milestone-21-finished-singleton.md#2026-11-16-milestone-closure).
Its scope is stateless singleton cases,
empty enumerated bases, explicit checked string dispatch and the whole original
Finished unit. Cross-application ownership and effectful/cyclic initialization
are still design questions.

## Implementation seams

- [VerifiedFinishedUnit](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedFinishedUnit.java)
  binds both package members, the anonymous class/value, sole checked case,
  superclass, synthesized getter/refinement and two Iterator metadata targets.
  LanguageBootstrap verifies the actual bytes before parsing. CeylonTypechecker
  hands a fresh capability to the ordinary and prepared result paths. Public
  TypecheckResult constructors leave it absent.
- [ScalarLowering](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java)
  selects the whole unit by checked named import, value or type use. Selection
  is independent of source labels and display maps escape a supplied matching
  path. Owner-specific metadata exceptions apply to the selected checked unit.
  Source and original declarations share the reference/case inventory and
  bounded superclass admission. String calls use the exact Object.string slot
  only for concrete checked refinements or bases with refinements on every case.
  Supported existing classes also accept parameter-backed refinements.
- [ScalarIr](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarIr.java),
  ExpressionRegions and JavaEmitter carry and emit abstract base, singleton
  subclass and owner relationships. Each private static holder allocates its
  own case once. The accessor and constructor are private. Existing expression
  sequencing and collision checks cover singleton reads and holder names.

## Acceptance and guard coverage

- ReferenceObjectCompilerTest covers two source cases, alias reads, independent
  compilations, concurrent first access through separate generated callers,
  source-mapped line 21, the abstract slot and virtual invocation, and one
  allocation path. It covers constructor visibility, ordered receiver/operator/
  function arguments, short-circuit behavior, holder collisions, type-only and
  import-only selection, homonyms and the supplied bootstrap-label escape.
- Located pre-emission guards cover initialization and nested state, general
  inheritance, partial base refinement and inherited default string,
  print/interpolation separately, equality/hash, Identifiable and excluded
  Iterator/union/narrowing syntax. Abstract direct construction and disjoint
  direct identity remain semantic errors.
- InstanceStateCompilerTest covers computed and parameter-backed string
  refinements in ordinary classes. GenericReferenceCompilerTest carries Finished
  through generic function/storage and the original not predicate. OriginalAndOrTest
  checks both checker routes, freshness and missing/changed/swapped parser bytes.
- The existing relocated CompileCommandTest compiles and executes the combined
  M19/M20/M21 oracle from class directories and an executable JAR and checks
  jdeps for java.base. The last three lines exercise the exact Finished oracle.

## Evidence and review targets

Use the dated [M21 history](../docs/history/milestone-21-finished-singleton.md)
and [development-feedback record](../docs/history/development-feedback.md).
The one frozen clean offline run completed all 315 tests in 437.2614607
seconds, exit 0, with 618 matching input hashes. Its wrapper log, manifests
and test totals are in ignored `build/m21-validation/`. The exact relocated
oracle's source, Java, source map, bytecode, commands and captured streams
are in its `oracle/` directory. The accepted source pin and attribution are recorded in
[IMPORTS](../IMPORTS.md#m21-original-finished-unit). Production code, Gradle and
application inputs use the Fenix checkout and staged JARs. The pinned upstream
Git blob is read only by the explicit byte comparison. No OS-enforced access
monitor was used.

Check the dispatch proof for a base with only some cases implementing string and
for existing classes with stored parameters. Check annotation owner locality
and that no-use emits neither class nor holder. Trace a fresh caller via the
virtual slot, accessor and private holder to the mapped original line 21. Review
the unchanged scalar-only print/template boundary and no-publication behavior.
Reuse the frozen suite for identical inputs and run focused probes for uncovered
risks. Any findings should name the affected seam and include a reproduction and
concrete fix instructions.
