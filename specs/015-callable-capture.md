# 015: required-arity callable values and immutable capture

2026-11-13. **CLOSED after independent review within the accepted bounded scope.**
The user authorized closure and commit; see [closure §15.5](../docs/history/milestone-15-callable-capture.md#155-milestone-closure-2026-11-13).
See [independent review §15.4](../docs/history/milestone-15-callable-capture.md#154-independent-implementation-review-2026-11-13).
The user accepted the scope, private representation and all three checkpoints;
see [authorization §15.2](../docs/history/milestone-15-callable-capture.md#152-user-acceptance-and-implementor-handoff-2026-11-13)
and the [implementor handoff](015-callable-capture-implementation-handoff.md).
M1–M14 remain closed at `7a42961`. Read the [comparison and source trace](015-callable-capture-investigation.md),
[reproducible probes](experiments/015-callable-capture/README.md) and
[dated evidence](../docs/history/milestone-15-callable-capture.md).

## 1. Accepted outcome and rationale

Execute callbacks that outlive their creating invocation, capture immutable
values/references and call existing stateful objects. Admit anonymous functions,
top-level function references and bound method references, with one required
positional argument list and exact callable signature transport. This advances
R3(b) using M12 sequencing, M13 reference transport and M14 instance state.

This is selected over a union/Finished milestone because useful callbacks need
no singleton initialization, abstract class/object hierarchy, generic union
representation or library source-linking convention. It is selected over broader
generics because executable capture/call behavior removes a distinct body-level
blocker, rather than just admitting another declaration signature. It is **not**
selected because R3 follows R2 in the roadmap.

It does not execute original `not`, `compose`, CycledIterator or ChainedIterator.
Expected newly demonstrated complete unchanged original-library closures: **zero**.
`not` still needs generic callable transport, function variance, multiple parameter
lists and source-library binding. `compose` additionally needs tuple/spread/bounds
and genuine native flatten support. Those are future capabilities, not reasons
to edit either source body. Full Ceylon and library source compatibility remains
the final target; all exclusions below are temporary execution boundaries.

## 2. Exact accepted admission

All M1–M14 behavior remains. New forms must pass unchanged semantic analysis and
whole-batch admission, even in unused declarations and untaken branches.

Define a **closed callable signature** recursively as one finite required positional
list, including zero parameters, returning Integer, Boolean, String, an admitted
non-null source reference, or another closed callable. Each parameter has one of
those same types. A source reference may be an M13 applied type such as Box<Label>,
but no type parameter may occur anywhere in its application. Boolean singleton
types use the existing Boolean carrier/normalization. No callable has a void,
Anything, nullable, union, intersection, tuple-value, Java or opaque-T result/parameter.
Tuple *type metadata* encoding required parameters is inspected from the frontend;
no tuple values or tuple runtime are thereby admitted. There is no arbitrary small
arity cap; Java classfile limits remain implementation limits with located errors.

| Area | Newly admitted | Still excluded |
| --- | --- | --- |
| Types and transport | Closed callable types using ordinary `R(P...)` syntax; explicit/inferred locals, local reassignment, required function/method parameters, returns, arguments and immutable capture. Structurally exact logical callable signatures after alias resolution and checked substitution | Callable subtyping/variance conversions even when frontend-valid; callable generic actuals; any T in callable signatures/captures; generic function references; callable type-alias declarations; optional callables, Callable reflection/type tests/equality/hash/stringification |
| Producers | Expression- and block-bodied anonymous functions with exactly one required inline typed parameter list; inferred result checked against the closed signature; references to supplied non-generic top-level functions and bound shared source methods whose substituted signatures are closed | Multiple parameter lists on a declaration/lambda; local named functions/recursion; defaulted, sequenced, named or spread arguments; function-style parameter declarations; constructors as values; unbound `Type.member` references; Java/library function references; void-returning references/lambdas |
| Invocation | Invoke a callable local, parameter, returned expression or nested callable result, including immediate lambda invocation. Evaluate callee once before all arguments, then arguments once left-to-right; invoke body only after argument evaluation | Callable-valued properties/fields, safe/spread navigation, dynamic invocation, overload/runtime arity dispatch, new direct-call defaults/varargs |
| Capture | Immutable parameters and already-defined immutable locals of admitted closed types; nested capture of another callable; reference identity and lifetime beyond return. Capture owning instance when semantically legal; member reads/writes in the body remain live operations on that instance | Capturing any mutable local, including read-only use; deferred/late/indefinite locals, opaque-T capture, new frame/cell runtime, outer/local classes or object expressions. An immutable reference may denote an M14 mutable object; that is not mutable-local capture |
| Existing state/dispatch | Bound receiver evaluated once when the reference is formed; call existing virtual slot at invocation, including interface/default dispatch and existing result recovery. Lambda bodies may call and mutate M14 state through admitted source operations. Existing method parameters/results may be closed callables, with exact refinement signatures | Callable constructor parameters, direct body storage, computed/formal callable properties, callable setter slots; broader property/refinement/parameter-bridge families. Existing non-callable M14 storage rules remain unchanged |
| Control and nesting | Existing statements and M12 scalar/text expressions inside closure bodies, with each closure owning its return/loop scope. Callable locals within semantically legal initializers/control blocks; local callable reassignment and immutable aliases | Callable/reference-valued M12 conditional/default results, new condition forms, nonlocal return/break/continue, exceptions/try syntax, comprehensions/protocol loops, changes to initialization/self-escape rules |

For example, rebinding a mutable local `selected` after evaluating
`value bound = acquire(selected).next` must not retarget `bound`: the expression
captured the evaluated receiver. In contrast, `()=>selected.next(1)` captures a
mutable local and is rejected in this proposal. `value stable=selected; ()=>stable.next(1)`
is admitted and retains that receiver. An immutable reference to an object is not
a frozen copy of its private state. Inside an owner lambda, `this` denotes the
Ceylon instance, never the generated closure object; field reads happen at call time.

Reassigning an admitted callable local requires the exact logical signature.
Transport of a callable cannot use the M13 generic Object escape hatch. Check
opaque T and callable values at all scalar-only operations, including print,
templates, equality and guards, and in unused closure bodies. Keep current Java
unchecked String behavior; no implicit new null fence or unchecked-to-non-null
callable/capture conversion is authorized.

Recognize the frontend's genuine Callable declaration by identity and decode its
required tuple signature at this dedicated boundary. Scalar entries in that
signature do **not** authorize `Box<Integer>`, `carry<Boolean>` or arbitrary
runtime generic applications. Callable argument values use the existing checked
source-reference upcasts; transport/conversion *between callable types* requires
the exact signature, so these two checks must remain distinct.

## 3. Accepted private representation and tradeoffs

1. Retain Program and nested source types. Add a typed callable-signature descriptor
   containing logical parameter/result types, separate from physical JVM carriers.
   Intern **one private nested invocation interface per exact logical signature**
   in the application; its one method uses long, boolean, Java String, generated
   source references or other signature interfaces. Distinct Box<Label> and
   Box<Named> signatures must not merge merely because their physical carrier is
   the same. Existing source generic classes remain erased, one body per declaration.
2. Generate one private static final closure class per syntactic anonymous-function
   or function-reference site, implementing its signature interface. Allocate on
   each evaluated occurrence initially. Immutable captured values/receivers are
   private final fields bound by an effect-free constructor; share source reference
   identity, never copy objects. No shared mutable cells, Java scalar boxing,
   `Object[]` call dispatch, descriptors or Ceylon Callable placeholders.
3. Bound/top-level reference classes delegate to existing typed invocation targets.
   Bound receivers are final fields evaluated before the wrapper is constructed.
   Preserve virtual slot identity and M13 substituted result recovery; do not copy
   a default method body into its reference wrapper or select an implementation
   statically. No new generic method or parameter bridge is admitted.
4. Capture analysis is by semantic declaration identity and lexical scope, not name
   or source-text matching. Analyze nested closures transitively: an outer closure
   must retain values used only by an inner closure created later. Capture the
   owning instance for member operations, rather than snapshotting its fields.
   Check definite assignment/self-reference with the existing frontend. Never
   expose Java null/zero defaults during construction.
5. Extend invocation-owned IR with signature, capture bindings, closure creation
   and indirect invocation operations. Lower each closure body separately through
   ExpressionRegions exactly once; reset/restore function-result, owner and loop
   contexts. An indirect call's operands are callee then arguments. Capture
   construction and bound receiver expressions use the same region sequencing.
   Keep M12's single traversal of logical operand regions and snapshot earlier
   values before later regions can mutate them.
6. Inventory **every** signature/closure/source binary before emission and collision
   checking. Track all external Java references through the current isolation
   mechanism. Stage/publish all outputs together after full admission; preserve
   dependency rechecks, empty source/module/processor paths, `-proc:none`, source
   maps, nonreplacement/race semantics and retained internal-failure evidence.

The interface/class convention is an application-private compiler design, **not**
the native library Callable ABI or a reusable Ceylon binary format. No binary
compatibility obligation is introduced. Logical signatures/capture semantics
should survive a later matched compiler/runtime convention; these helper names
and layouts need not. A later native consumer requires a separate audited bridge
or replacement and a real complete runtime closure.

Alternatives considered:

| Choice | Benefit | Cost / disposition |
| --- | --- | --- |
| Java lambdas / invokedynamic | Less emitted boilerplate and JVM closure optimization | Less explicit helper inventory/layout; still needs typed signature and capture admission. Named classes give inspectable source maps/fields and deterministic collision coverage for this milestone |
| One Object-array callable ABI | Few interfaces and easier heterogeneous signatures | Boxing, runtime casts/arity, logical type bypass risk and premature universal calling convention; rejected for this boundary |
| Genuine legacy Callable/AbstractCallable | Closer to retained native consumers | Sequential/empty/Tuple, boxed values, descriptors and metamodel dependencies; not an independently closed import |
| Mutable capture cells now | Counter closures without an explicit object; common library/user shape | Shared-variable identity, aliasing, read/write order and frame lifetime add a separate state model. Defer; M14 objects already allow stateful callbacks |
| Callable variance adapters now | More natural callback assignment and closer to full Callable semantics | Additional logical subtyping and wrappers/conversions; defer with frontend-valid located negatives. Exact-signature admission is temporary, not a source-language change |

Keep JDK 25 minimum, standalone pinned Gradle, ordinary classes/JARs and explicit
local Java dependencies. No new subproject, runtime input/flag, library import/edit,
seed, sibling dependency, remote module lookup, CMR, JBoss, compiler fork, Ant or
named-module/JPMS decision. String predicates remain parked.

## 4. Canonical fixture and exact oracle

The complete [three-file synthetic application](experiments/015-callable-capture/candidate/)
uses Step, an M14 Counter, returned closures, a captured predicate, an interface
method reference, rebinding of the receiver's former local and M12 snapshots.
`negate` is deliberately synthetic and monomorphic, **not the original `not`**.

Expected stdout (platform newlines normalized; final newline required):

```text
a init
b init
capture
receiver
ready
arg
a next
15
a next
16
predicate
true
capture
callee
first
a next
19
false
100
b next
102
receiver
a next
20
a next
20
22
22
capture
a next
25
```

Require exit 0, empty stderr, no other output, and identical class-directory/JAR
results. The first `receiver` must not call next; `ready` separates creation from
invocation. `callee` precedes `first`. False && suppresses h's mutation. Rebinding
selected does not retarget bound. `show` prints the saved 20 followed by 22/22,
despite its second argument mutating a. Returned closures remain valid after
their maker returns; a and b have independent state.

**At planning time:** parser and independent frontend succeed; production Fenix
rejects before its semantic checker/emitter. The 31-line oracle was observed only
in the separately handwritten Java representation probe. It is a future Fenix
acceptance oracle, not a reported Fenix feature. Commands and probe limitations
are in the [experiment README](experiments/015-callable-capture/README.md).

## 5. Implementation validation contract

| Group | Required evidence before closure |
| --- | --- |
| Positive signatures | Exact canonical class/JAR output; zero/one/multiple (including >3) parameters; each scalar/reference carrier; nested applied references; callable parameter/result and nested callable returns; expression/block lambdas; inferred/explicit local types; local reassignment; discarded call results; import aliases and cross-file/package references |
| Capture and dispatch | Return then invoke twice; independent factory invocations; immutable scalar/reference/callable capture; shadowed spellings bound by declaration identity; transitive nested captures; legal owner capture with private state read at invocation; interface/default/actual/result-bridge bound references; capture after a loop iteration with distinct iteration bindings; unchanged reference identity through a reflection harness |
| Ordering and laziness | Callee/receiver exactly once before left-to-right arguments; wrapper formation never runs body; bound receiver remains fixed after local reassignment; captured object state remains live. Earlier callee/argument/field snapshots before later region mutation; false &&, true || and untaken branches suppress creation/invocation; nested lambdas' effects begin only at their invocation. Retain deterministic long &&/|| chain and timed runtime regression |
| Abrupt completion | Explicit locally compiled Java throwing helper in bound receiver acquisition, callee-producing function, first/later argument, body, nested body and RHS of M14 mutation. Exact trace prefix, no later arguments/body/AFTER, no fabricated successful return; untaken throws suppressed. Harness catches generated-call failure and verifies failed RHS preserved state and an already-created closure remains usable. No new Ceylon try/catch support implied |
| Semantic negatives | Wrong arity/argument/result; invalid return/loop transfer from lambda; forward/indefinite capture; invalid initializer this escape; visibility errors. Verify original frontend diagnostic origin/message/location once syntax is admitted, rather than blaming javac or exit 3 |
| Admission negatives | Mutable-local capture read/write; T capture/signature/generic callable actual; scalar generic actuals; frontend-valid variance conversion; defaults/variadics/named/spread and multiple lists; generic/unbound/Java references; void/Anything/optional/union callables; callable state/getters/constructor parameters; callable conditional result; callable print/template/equality; unsupported syntax nested in an unused lambda; opaque-generic P2 operations nested in a closure/new path |
| Whole-batch barrier | Each unsupported family in unused declaration, untaken code and mixed valid batch. Reverse argv **and** permute actual source filenames, declaration order and package ordering; argv reversal alone is not traversal permutation because validateSources sorts. API must return failure/empty artifacts with fail-fast emitter/publication hooks; CLI exit 1, empty success stdout, located stderr, absent destination/staging. No supported-only or reachable-only emission |
| Layout/maps | Signature interfaces and site classes counted from typed IR, all binaries inventoried; private final captures/receiver, primitive scalar descriptors and no boxes/descriptor/runtime imports; one source generic body/type. Map lambda body, capture site, indirect call and delegated receiver/argument to real 1-based source locations. No invented precise runtime-stack mapping guarantee |
| Isolation/publication | Fresh copied compiler/CLI/source inputs with hashes; generated classes/JAR alone, java.base jdeps; fresh home, scrubbed Java environment, offline build. Explicit throw helper separately inventoried. All generated helper-name/type-reference attacks, processor/source/module-path isolation, dependency mutation, duplicate/collision, existing-output/nonreplacement/races and internal-failure retention gates. Inspect build/argv for sibling dependencies; distinguish that from OS-enforced network/filesystem denial |
| Regression | Fresh clean offline regeneration/check/staging and applicable M1–M14 production/acceptance runners. Preserve M12 performance/sequencing, M13 invoked/unused/untaken opaque-T guards and M14 lexical initialization, final/mutable state, aliases, failed RHS and self-reference rules. Replace only intentionally admitted old negatives with behavior positives plus adjacent exclusions; no skipped tests |
| Preservation accounting | Separate synthetic Fenix executions, handwritten prototypes, unchanged original Ceylon executions and native adaptations. This proposal imports/changes zero library files and promises zero complete original closures. Before any later library claim, pin hashes/licenses, retain real complete bodies, measure emitted/native/resource closure and execute it; declaration bootstrap and semantic SCC counts do not suffice |

## 6. Accepted runnable checkpoints

1. **Closed callable signatures and references.** Top-level and bound source method
   references, local/parameter/return transport and indirect invocation. `inc(2)`
   via `value f=inc` prints 3; a bound Counter reference preserves receiver identity
   and prints 1 then 2. Anonymous functions/capture still reject at this checkpoint.
2. **Immutable anonymous-function capture.** Expression/block bodies, lifetime,
   nested signatures/capture and semantically legal owner references. `offset(2)(3)`
   prints 5; two independently returned functions preserve their own inputs.
   Complete exact-type negative barriers before enabling the syntax gate broadly.
3. **Full sequencing/isolation acceptance.** Exact 31-line oracle in both forms,
   failure/snapshot/whole-batch matrix and all regression gates; prepare independent
   review. No silent widening into mutable cells, unions or library linkage.

Each checkpoint must remain runnable and fail closed on its remainder. Routine IR
record shapes/helper names/test organization are implementor choices. All three
checkpoints and the material representation choices in §3 are approved for
implementation. Do not request that approval again or stop after one checkpoint.
Closure and commits still require subsequent user authorization.

## 7. Decisions explicitly deferred

Mutable lexical cell identity/concurrency; callable variance adapters and generic
capture/boxing/reification; multiple lists/default/variadic conventions; callable
storage and void/Anything results; finite unions/Finished/singletons/protocol loops;
broader generic bounds/methods/classes/bridges; library source-selection trust,
native matching ABI/metadata and exact first complete source/native closure.
Reassess these against original bodies after this bounded milestone; do not make
R4 wait mechanically for every R3 feature if a smaller real closure is measured.

The scope in §2, private named signature/closure convention in §3 and all three
checkpoints were accepted on 2026-11-13. No library API/source adaptation is
authorized. Material expansion beyond this contract needs a separate decision.
