# M21 implementor handoff — completed

Implementation and independent review are complete; M21 was closed with user
authorization on 2026-11-16. This handoff preserves the implementation assignment.
[Closure record](../docs/history/milestone-21-finished-singleton.md#2026-11-16-milestone-closure).

**Authorized for implementation, 2026-11-16, under accepted
[spec 021](021-finished-singleton.md).** Baseline `7571332`; preserve
these planning documents. Read AGENTS, PLAN, spec 021, the
[M21 investigation](../docs/history/milestone-21-finished-singleton.md), M20's
review/fix and the [feedback workflow](../docs/usage/development-feedback.md).
Production currently executes four complete unchanged original files. Do not
report a fifth before demonstrating its original body and singleton behavior.

## Checkpoint 1: shared source capability

Make spec 021's Signal caller run before selecting Finished. Work in the current
checkout with JDK 25. Use the original parser, DeclarationVisitor, TypeVisitor,
RefinementVisitor and ExpressionVisitor results; no new placeholder semantic
types or rewritten library ASTs. In particular, shortcut `string` is a checked
SpecifierStatement with a synthesized Value; it is not an AttributeDeclaration
and must not enter eager-assignment lowering.

Trace these current seams:

| Source | Required intervention / guard |
| --- | --- |
| `ScalarLowering.originalSyntax`, `syntax` | Admit object/extends/case syntax only with subsequent complete typed shape validation. Do not return success for unhandled shapes, including unused declarations. |
| `lower` inventories, `references`, `parents`, `members`, `memberRoots` | Register the object value separately from its anonymous Class. Register bounded base edges and synthesized getter identities before lowering any caller, independent of source order. Preserve checked case closure and M20 subtype/carrier proof. |
| `objectType`, `signatureCompatible`, `statement`, `property`, `receiver` | Lower empty abstract base/object forms. Recognize the exact Object.string root and explicit/shortcut implementations. Base-typed/inferred receiver selection resolves to Object.string; admit only a proven executable family on that receiver. Never globally mark every Object.string read executable. |
| `scalar`, `consume`, `closed`, `boundary`, `identityValue` | Preserve the logical reference, singleton-class/base upcasts, existing generic storage/callable forms and physical non-null proofs. M20's direct parameter restriction remains. |
| `ScalarIr`, `ExpressionRegions` | Carry explicit abstract/base/singleton/getter operations with invocation-owned bindings and source locations; update IR reconstruction as well as initial lowering. Keep all existing closure/object fields when reconstructing. |
| `JavaEmitter`, compiler artifact inventory | Emit a real abstract superclass, final singleton subclass and lazy private holder/accessor; never use an enum/null/string constant as a stand-in. Inventory extra generated types for collision/publication checks. Preserve ordered receiver/argument evaluation and mapped getter bodies. |

Keep singleton initialization empty by admission. A per-value JVM holder then
cannot encounter source initialization cycles. Test concurrent first access in
one fresh class loader using the generated application, and repeat entry/caller
access in that loader. Do not solve general recursive initialization with JVM
null/default values or ExceptionInInitializerError; it is outside the accepted
subset. Do not add Ceylon thread APIs or a public generated testing API.

The explicit-string controls apply to existing concrete classes too. Preserve
M20's scalar-only print/template check; do not quietly make Java `toString` a
fallback. A receiver with no admitted refinement must still fail before emission.

## Checkpoint 2: intact Finished unit

Use the 885-byte/hash pin in spec 021. `LanguageBootstrap.read` must verify actual
parser bytes. Introduce an invocation-owned capability for the whole verified
class/object unit, not a generalized “trusted file” flag that admits arbitrary
declarations. Existing function descriptors/handles may be refactored if useful;
preserve their sole-method and owner-specific assertions. Compiler APIs are not
public library preservation constraints.

Both `CeylonTypechecker.check` and `checkPrepared` must carry the capability into
`TypecheckResult` without letting public constructors fabricate trusted origins.
Validate package-member identities, anonymous class/value relation, sole Finished
case, extends link, shortcut getter/refinement identity and both Iterator metadata
targets in the fresh models. Select the complete unit from genuine resolved value
or type use/named imports; handle aliases and generic/signature positions.
No selection from a user-provided path or name alone.

Run the exact three-line oracle in spec 021. Follow the emitted singleton access
and virtual call to line 21's original getter. Record pin/resource equality,
generated source-map anchor and bytecode/IR evidence, including allocation owner
and constructor count/path. Verify the same getter through an inferred local and
a base-typed result; their checked member target is Object.string. Keep the
original docs/annotations descriptive, with permissions local to verified sites.

No library `.ceylon` or native source adaptations are expected. Do not import the
sibling checkout into build inputs. If an unexpected dependency requires broader
semantics, a runtime import or API/source edits, report the concrete dependency
and discuss it instead of broadening M21 silently.

## Checkpoint 3: integrated behavior and completion

Extend ReferenceObjectCompilerTest for singleton/refinement/identity and guard
coverage; InstanceStateCompilerTest for retained instance-state regressions;
GenericReferenceCompilerTest and existing original-predicate cases for transport;
OriginalAndOrTest/other bootstrap tests for fresh trust capabilities and pins.
Keep predicate-specific descriptor assertions scoped to predicates rather than
treating a class/object unit as another method. Check no-use, aliases, homonyms,
both checker routes and independent compilations without a global model cache.

Combine compatible acceptance programs. Independently exercise rejection sites
that could mask one another, particularly print versus interpolation and inherited
default string versus an explicit refinement. Existing rejection helpers must
confirm located diagnostics, no emitter entry and no output publication. Inspect
affected tests that assumed all inheritance/objects were rejected; replace only
the exact newly admitted examples with meaningful positive assertions and retain
adjacent unsupported shapes. No migration flags or historical runner edits.

Extend `CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar` with the
Finished oracle, retaining M19/M20 coverage. Require the original getter through
both launches, empty stderr, exit 0 and `jdeps` output `java.base`. Check compiler
and generated application independence using staged/local inputs and build-path
inspection; do not claim filesystem/network denial unless actually tested.

Example focused commands (use only affected cases during edits):

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar' --offline --console=plain
~~~

Freeze code/build/fixtures after focused feedback. Production output changes need
this **one** completion command; its `check` supplies the entire suite:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$suiteExit = $LASTEXITCODE
$timer.Stop()
"Exit $suiteExit in $($timer.Elapsed.TotalSeconds) seconds"
~~~

Compare with 308 tests / 483.207 seconds, verify fresh typechecker/JVM/CLI tests
including real launches, and report actual totals and any coverage changes.
Require under 600 seconds through wrapper exit. Run one suite at a time and
diagnose stalls before retrying; no second unfiltered run for identical inputs.
Append evidence to development-feedback and M21 history, update implemented usage
and PLAN, and prepare an independent review handoff. Completion, review and
closure are separate statuses; none is claimed by this planning assignment.
