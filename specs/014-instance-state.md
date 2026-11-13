# 014: ordered instance initialization and private mutable state

2026-11-13. **CLOSED after implementation, independent review and user authorization.**
Closure is limited to the accepted scope below; see
[closure §14.5](../docs/history/milestone-14-instance-state.md#145-milestone-closure-2026-11-13).
The proposal/checkpoint wording below preserves the original acceptance contract
and historical expectations; current implementation and validation are in history §§14.3–14.4.

The user accepted the proposal, including its scope, private representation and
all three checkpoints; see [authorization §14.2](../docs/history/milestone-14-instance-state.md#142-user-acceptance-and-implementor-handoff-2026-11-12).
M13 baseline was `e8bbe44`; its P2 fix remains independently verified.
See the [candidate comparison and dependency evidence](014-instance-state-investigation.md),
[implementor handoff](014-instance-state-implementation-handoff.md) and
[planning history](../docs/history/milestone-14-instance-state.md).

## 1. Accepted outcome

Execute source objects that compute persistent values once during construction
and change private state over repeated method calls. Preserve lexical initialization
order, argument order, identity and frontend definite-assignment/self-reference
rules. This completes a bounded part of remaining R2(a), building on M13's typed
reference transport; it does not complete R2, R3 or library reuse.

Real drivers are ChainedIterator's retained inputs/iter/more, CycledIterator's
iter/count and Singleton.iterator's done flag. The proposal implements their
state prerequisites, **not those unchanged classes**: unions/Finished, callable
and iterable machinery, object expressions, broader generics and library linkage
remain separate. Zero new complete original-library closures are promised.

## 2. Exact accepted admission

All M1–M13 behavior remains admitted. New forms require ordinary semantic success
and whole-batch typed admission, including unused classes and untaken code.

| Area | Newly admitted | Excluded neighbors |
| --- | --- | --- |
| Classes and parameters | Existing top-level concrete invariant generic/non-generic classes and interface satisfaction. One required positional list; extend existing inline typed immutable shared parameters to inline typed immutable **non-shared** parameters, retained for later member use | Defaulted/sequenced/named parameters; mutable parameters; parameter declarations split between list and body; named/delegating constructors; superclass, abstract/native/local/inner classes and object expressions |
| Eager storage | Direct class-body attributes with an initializer `=` at declaration: private immutable, shared immutable (including exact actual refinements under M13), and **private variable**. Explicit admitted type or frontend-inferred `value` / `variable value` | Shared variable properties/setters; late or initially unassigned fields; later specification of immutable fields; interface storage; default eager attributes; block getters; new annotation kinds. Existing computed getters keep their old rules |
| Storage types | Existing non-null Integer, Boolean, String, admitted source references/applied references and in-scope opaque owner T; exact existing M13 generic-actual restrictions | Nullable fields/parameters, optional numerics/references, union/intersection/callable/tuple/Java/runtime carriers; scalar/String generic actuals; new boxing, reification or generic operators |
| Initializer execution | Eager declarations and executable class-body statements in lexical order: existing admitted call/effect statements, simple assignment, Boolean or bounded String-exists if/while, M7 literal-range for, their local declarations and loop-local break/continue. Existing M12 lazy expressions only within their current result restrictions | Return from initializer; new condition lists/narrowing, switch/assert/try/throw/resource syntax, protocol iteration; top-level value/object/static initialization; constructor recursion policy beyond existing language semantics |
| Reads and writes | Private stored reads by declaration identity from owning initializer/method/getter. Simple `=` **statement** writes to a private variable via unqualified name or explicit `this.member`; existing local assignment stays supported. Shared immutable reads keep virtual getter dispatch | Assignment expressions used as values, compound/update operators (`+=`, `++`, etc.), writes through any other receiver (even the same class), new public setter slots, closure capture of state |
| Member execution | Existing methods and computed getters may read state and methods may mutate private state. Existing semantically legal calls during initialization are eligible; no weakening of forward/self-escape/default/formal/inherited-member checks | Forward or indefinite access that the frontend rejects; implicit publication of partially initialized this; changing virtual dispatch to direct calls to evade a semantic error; method generics/parameter bridges/further covariance |

Nested control-block declarations remain locals of that block, not instance fields.
Member declarations/getter bodies do not execute merely because construction
passes their source position. Each direct eager initializer executes exactly once
per constructed instance. Separate instances have separate storage. An immutable
stored reference keeps the original object even if another private field changes.

No automatic null fence is introduced: preserve existing unchecked Java String
input rules, rejecting inadmissible nullable/unchecked-to-non-null consumption
under the established boundary. An opaque T remains transport-only even when
stored or reassigned; `print(T)` stays rejected in unused bodies as well.

## 3. Accepted representation and scope choices

1. Keep the current private application layout: one Program plus one generated
   nested source type per declaration. Separate constructor parameters, stored
   attributes, getter slots and ordered initializer statements in typed IR.
   Use existing carriers; T fields remain Object with logical checked types and
   existing recovery casts. No per-application specialization or runtime bundle.
2. Use private Java fields for retained parameters and direct class-body stored
   values. Immutable fields are final; private variable fields are ordinary
   per-instance mutable fields. Initially retaining all such values is simplest;
   avoiding fields for values used only during construction is a later optimization.
   Direct owning-instance storage accesses must remain distinct from virtual
   computed/shared getters. Existing result bridges continue to serve shared actuals.
3. Evaluate all constructor arguments left-to-right before executing the initializer.
   Bind immutable parameters once, then execute eager assignments and statements
   in source order in the Java constructor body. Do not use Java declaration-site
   field initializers that run before parameter binding. All new regions pass through
   ExpressionRegions; failed argument/initializer evaluation stops subsequent work.
4. Use frontend initialization rules as the semantic authority. Java's zero/null
   field defaults must never become observable as successful Ceylon initialization.
   No synthetic late checks, global locks, shared variable boxes, lazy holder or
   reset-on-failure convention. No new concurrency guarantee is selected.

**Accepted material choices:** candidate A and its three checkpoints form one
milestone; private mutable storage is admitted while public variable properties
and top-level/object initialization stay separate; use the private field/constructor
representation with unchanged M13 erasure. These are compiler scope/architecture
choices, not library API changes. Do not request approval again for these choices.

Alternative: public mutable properties would require setter slots, receiver/RHS
ordering, refinement and variance rules; it is avoidable for the original private
iterator state. A frame/cell object would share a future closure convention but adds
allocation and aliasing infrastructure unused here. Top-level initialization would
add first-access cycles and failure semantics. Neither alternative is included.

Retain JDK 25 minimum and pinned standalone Gradle, ordinary class directories/JARs,
explicit local Java dependencies and java.base-only canonical runtime. No library
imports/edits, new subproject, new CLI runtime input, named-module/JPMS mapping,
CMR/JBoss/fork, Ant, seed, repository lookup or automatic module discovery. Build
dependencies may be provisioned normally; compiler execution stays independent
of network, Ceylon installation and sibling artifacts. Preserve original APIs,
bodies, package names and attribution in any later separately approved reuse.
The String proposal remains parked and unapproved.

## 4. Canonical program and exact oracle

The complete three-file [candidate](experiments/014-instance-state/candidate/)
contains Source<T>, Cell<T>, Label and run. Cell retains private initial/tag
parameters; executes traced eager storage, initializes and changes private fields;
exposes immutable original and computed current/count getters; and implements
Source<T>. The application constructs two instances, reads via an interface,
replaces one value, and checks state snapshots around an effectful M12 region.
These are original **synthetic acceptance sources**, not rewritten library bodies.

Exact stdout after platform-newline normalization, including final newline:

```text
arg left
tag a
a begin
store
warm
a ready
arg right
tag b
b begin
store
b ready
left
receiver
arg next
next
left
right
2
0
false
change
arg new
next
true
new
3
```

Require exit 0, empty stderr and no extra output in both class-directory and
executable-JAR runs. The first two markers precede each constructor body. `store`
occurs once per instance; subsequent reads do not rerun it. Receiver precedes
replacement argument. a.original and b.item stay unchanged. `false &&` and the
untaken construction produce no effects. The first show argument snapshots `next`
before the later conditional mutates a; its third argument sees `new`.

At proposal time this program parses/typechecks but is rejected by Fenix at
Cell's non-shared parameter. **This oracle is specified, not yet observed through
Fenix.** No handwritten prototype has been executed. Reproducible future acceptance:

```powershell
# From ceylon-fenix with JDK 25 and staged compiler; expected failure before M14.
$s14 = 'specs/experiments/014-instance-state/candidate'
$o14 = Join-Path 'build' ('m14-acceptance-' + [guid]::NewGuid().ToString('N'))
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $s14 --out $o14 --entry app::run "$s14/api/Source.ceylon" "$s14/impl/Cell.ceylon" "$s14/app/run.ceylon"
# Run these only after a successful approved implementation compile:
java -cp "$o14/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$o14.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$o14/classes" .
java -jar "$o14.jar"
```

Expected class inventory is Program + Source + Cell + Label (four binaries),
with one physical Cell for every admitted type application. No closure/state-holder
class or scalar box is required. Reflection/bytecode fixtures must verify reference
identity, final versus mutable fields and descriptors without adding source equality
or reflection to the language subset.

## 5. Required validation for implementation

| Group | Required behavior and evidence |
| --- | --- |
| Positive state | Canonical exact class/JAR oracle; all admitted storage carriers and inferred fields; private retained parameter read after construction; private/shared immutable eager values; generic/nested reference state; exact shared actual getter refinement; implicit and this-qualified read/write; two instances and aliases to one instance; repeated calls and discarded construction still perform effects |
| Initialization order | Arguments before body, earlier eager field available to later initializers, statements interleaved with fields, method/getter declarations cause no eager execution. One initialization per instance, immutable snapshot versus repeated computed reads; legal calls to prior own members; local/member same-spelled names and shadowing resolve by declaration identity |
| Lazy/order interactions | False &&, true ||, untaken if and M12 then/default/conditional branches suppress constructors and mutations. Snapshot a field/getter/receiver before later region effects. RHS evaluates once before a write; alias mutations visible on subsequent reads; bounded loops and break/continue use their proper targets, including nested initializer loops |
| Abrupt completion | Explicit locally built Java throwing utility in first/later constructor argument, eager field, initializer statement, and RHS of a state write. Trace stops at throw; later argument/field/body/AFTER markers absent; no successful constructed return. Post-construction failed RHS leaves previous state observable via a subsequent explicit local helper callback/test harness where feasible, without adding Ceylon try/catch or Java source-reference interop. At minimum inspect write placement and use a generated-code reflection harness to catch and reread. Untaken throwing paths remain lazy |
| Semantic negatives | Forward and indefinite reads, initializer self escape, formal/default/inherited member access where forbidden, immutable reassignment, wrong field types, bad invariant assignment, invalid refinement, illegal initializer return and private visibility access. Original semantic origin/location/message retained when syntax is admitted; no internal javac/exit 3 |
| Exclusion negatives | Every §2 excluded family exercised in unused declaration, mixed valid batch and untaken use where meaningful: shared variable/qualified other-receiver writes, late/deferred field, nullable state, compound/value assignment, setter/block getter, object/top-level initialization, constructor variants/superclass, lambda/object capture, broader generic operations and scalar actuals. Include P2 generic print in unused new initializer/member forms; no accidental Object stringification |
| Whole-batch barrier | Both source orders and actual declaration/file/package permutations for unsupported families; failed compilation, empty artifacts, fail-fast emitter/publication hooks. CLI exit 1, empty success stdout, located stderr, no destination or staging. Unsupported unused initializers and always-overridden bodies cannot be pruned to get a partial application |
| Diagnostics/maps | Exact selected 1-based locations for parameter, field declaration/initializer, member read/write, body statement and branch-local temporary. Preserve syntax/lexer/input failure exits. Attribute generated constructor assignments and RHS errors to source operations; no invented precise runtime exception mapping |
| Representation | javap final/mutable fields and one erased generic body/type; Object T and concrete reference descriptors/casts; no Java Long or runtime Ceylon boxes. Existing interface/default/refinement bridges preserved. Four-binary canonical inventory; generated name/reference isolation includes every introduced helper if implementation changes inventory |
| Regression | Clean offline regeneration/check/staging and all existing M1–M13 applicable acceptance gates. Retain M12 deterministic long-chain lowering and M13 invoked/unused P2 tests. Update only negatives intentionally admitted by §2, with positive replacement plus adjacent negatives; no silently skipped tests |
| Isolation/publication | Fresh copied compiler/source distribution; classes/JAR alone at runtime, java.base jdeps for canonical, empty home/offline execution; explicit local throw helper separately inventoried. Check input hashes, no sibling/build artifacts, no .car or repositories. Preserve adversarial generated names, processor/source/module-path isolation, dependency mutation recheck, nonreplacement/race tests and internal-failure retention. Distinguish source/argv audits from actual OS-enforced access denial |

Use focused behavior tests, not implementation mirrors. Report unchanged original
library files/new imports/adaptations separately from synthetic executions (expected
new original implementations here: zero). Imported reference specifications do not
authorize changing library APIs or executing half a native class.

## 6. Accepted runnable checkpoints (not yet implemented)

1. **Private parameters and ordered immutable storage.** Separate constructor
   parameters from fields/getters; admit private required parameters and direct
   eager immutable attributes. A `Cached(Integer n)` whose eager helper prints
   `init`, then returns n+1, prints `init / 3 / 3` for two reads after Cached(2).
   Verify order, reference identity, generic immutable storage, shared refinement
   and exclusion of variable/uninitialized fields. No free initializer statements
   or member mutation claimed yet.
2. **Private mutable state.** Admit private eager variables and statement writes
   in existing methods; generic cells and counters retain state across calls.
   Two Counter instances called in order a.next/a.next/b.next print `1 / 2 / 1`.
   Test this-qualified writes, generic reference replacement, alias/snapshot/order,
   failed RHS retention and P2 barriers. Shared variable/setter/compound forms still
   reject. Initializer statements remain a located exclusion until checkpoint 3.
3. **Initializer statement regions and full acceptance.** Add lexical interleaving
   with existing control forms and private writes, preserving frontend initialization
   checks. Execute the exact 26-line canonical oracle in both forms; complete the
   matrix, regression and isolation gates; prepare independent review. Do not close
   or commit without subsequent user authorization.

Each checkpoint must leave a runnable admitted subset and complete rejection of
the remainder. Local IR reorganization is authorized necessary work; unrelated
backend rewrites or changes to the frontend language rules are not.

## 7. Unresolved decisions and handoff boundary

The user approved the scope and representation in §3 and all three checkpoints
on 2026-11-12. Implement the complete accepted scope without requesting that
approval again. Closure and commit still require subsequent user authorization.
Routine field names, IR record shape and test organization are implementor choices.
If Java final-field analysis conflicts with a frontend-legal admitted initializer,
first lower explicit sequencing without moving effects; if that cannot meet this
contract, bring a concrete failing program and representation alternatives back.
Do not silently omit finality or expose a Java default as the source value.

Deferred: shared setter ABI; late/top-level/object cycles, retry and concurrency;
captured mutable-cell convention; unions/Finished and protocol iteration; broader
generic bounds/variance/methods/boxing/reification; trusted library source-selection
and first exact emitted-class closure; matched native metadata/helper ABI; R5
reflection/resources/process/serialization behavior. None is implied by M14.

After approved implementation, rerank callable versus union/iterator prerequisites
using the unchanged CycledIterator/ChainedIterator and not/compose closures. Do not
assign M15 automatically or claim R4 readiness from this state milestone alone.
