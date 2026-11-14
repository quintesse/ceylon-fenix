# 016: reference generic callables and required curried functions

2026-11-14. **M16 is closed within spec 016.** [Closure §16.7](../docs/history/milestone-16-generic-callables.md#167-milestone-closure-2026-11-14). See [re-review §16.6](../docs/history/milestone-16-generic-callables.md#166-independent-re-review-of-both-fixes-2026-11-14).
Both [independent review findings](../docs/history/milestone-16-generic-callables.md#164-independent-review-2026-11-14) have implementor fixes and fresh validation in [§16.5](../docs/history/milestone-16-generic-callables.md#165-p2-fixes-and-validation-2026-11-14).
The user accepted the scope, private representation and all three checkpoints;
see [authorization §16.2](../docs/history/milestone-16-generic-callables.md#162-user-acceptance-and-implementor-handoff-2026-11-14)
and the [implementor handoff](016-generic-callables-implementation-handoff.md).
Language baseline: closed M15 at `975ae32`; current tooling baseline: `83d07d3`.
See [investigation](016-generic-callables-investigation.md),
[experiments](experiments/016-generic-callables/README.md) and
[planning evidence](../docs/history/milestone-16-generic-callables.md).

## 1. Accepted runnable outcome

Execute generic callback consumers/producers over admitted source references,
retain immutable generic values after the creating function returns, and apply
required top-level parameter lists separately. A generic predicate combinator
can accept a concrete callback, return a new callback and forward it through
another generic function while retaining exact checked logical types.

This removes core body-level prerequisites for original not/and/or. It does not
select those bootstrap bodies for emission, execute them or implement their full
Value domain. **New complete unchanged original-library execution closures: zero.**
The String-predicate proposal remains parked. No library source/API edits, native
adaptations, runtime inputs, public ABI, new subproject or runtime policy changes.

## 2. Exact accepted admission

All closed M1–M15 behavior remains. New forms require ordinary unchanged semantic
analysis and complete batch admission, including unused and untaken bodies.

An **eligible variable** is an in-scope type parameter of an admitted top-level
generic function. Concrete generic actuals remain exactly M13's non-null supplied
source references, recursively applied source references, or eligible forwarded
variables; Integer, Boolean and String are still excluded *as generic actuals*.
No source bound is rewritten. An open callable type is M15's finite required
signature recursively extended with eligible variables and admitted source
applications containing them. Fixed Integer/Boolean/String leaves remain allowed,
so Boolean(T) is eligible even though Boolean is not a valid T actual.

| Area | Newly admitted | Still excluded |
| --- | --- | --- |
| Generic callable transport | Explicit/inferred locals, local assignment, required top-level function parameters/results, arguments, indirect invocation and immutable capture with eligible open signatures. Forward T through another admitted generic function; nested callable parameters/results; T or Box<T> in signature positions | Callable used as a generic actual (Box<Boolean(Label)> or carry of a callable); arbitrary Object/Anything, scalar/null/union/Java actuals; runtime tests/reflection/boxing; new bounds/defaults/higher kinds |
| Generic capture | Immutable T, admitted source application containing T, or open callable; nested/transitive captures by declaration identity. Reference identity survives return and independent invocations | Mutable lexical variables even for read-only use, deferred/late capture; generic owner capture or open signatures in member/constructor/property state. Existing M15 closed owner capture unchanged |
| Generic declarations | Existing top-level generic function forms plus `in` type parameters where accepted by the frontend, for example `Boolean flip<in T>(Boolean(T) p)(T x)` | Generic member/local functions, constraints, class variance expansion, parameter bridges for virtual slots. A declaration variance marker does not authorize callable variance conversion |
| Multiple lists | Non-void top-level functions with explicit admitted final result and one or more finite required positional lists, including empty lists. Expression/block body runs only on the final list. Intermediate results may be saved, reassigned with exact signature, passed, returned or invoked repeatedly | Curried member declarations, multi-list lambda syntax, defaults/sequenced/named/spread arguments, functional-style parameter declarations; void final results for new curried functions. Existing one-list void direct functions remain |
| Function references | Existing M15 references; extend non-generic top-level references to admitted curried declarations. Direct calls to generic functions, followed by value calls on returned stages | Instantiated or uninstantiated generic function references; new unbound, Java, constructor or library references; open receiver/method reference expansion |
| Type agreement | Structurally exact callable logical types **after checked substitution**, including nested applications and nested callable leaves. Existing source-reference upcasts when passing ordinary argument values remain | Frontend-valid callable covariance/contravariance conversions; treating T and U, or Box<A> and Box<B>, as equal because they share a carrier. Optional callable/reference conditional results remain excluded |
| Body operations | Existing opaque-T transport, existing scalar operations on known fixed leaves, existing M12 control and M14/M15 operations on admitted concrete objects/callbacks | Print/template/equality/hash/member access/type test on opaque T; general condition lists/union/is/singleton/protocol loops, tuple values, exceptions or new control forms |

Open-signature support is confined to top-level generic functions and their
anonymous/inferred nested stages. It does not implicitly extend generic class
members or permit an open callable to escape into M13's erased storage channel.
Every actual application in unused code must satisfy the same rules. Uninstantiated
generic bodies are checked once under their declared opaque types, never under a
convenient observed actual. Generic callback arguments must match exactly after
substitution even when the frontend permits a wider callable assignment.
There is no arbitrary small arity/list-count cap. Check the actual JVM parameter
slot limit for every generated method, stage and capture/adapter constructor;
oversized shapes receive located admission errors before emission, not javac failure.

## 3. Accepted representation and architectural decisions

1. **Retain erasure and one implementation per generic source declaration.**
   T uses java.lang.Object only as an opaque carrier for the admitted reference
   domain. Fixed scalar leaves keep long/boolean/Java String. No specialization,
   boxed scalars, Object-array dispatcher, runtime descriptors or native Callable.
2. **Make logical variables explicit.** Extend invocation-owned logical types
   with stable type-parameter identity (declaration plus parameter position) and
   recursive signature/application structure. Use semantic applied references to
   construct substitutions. Retain these logical proofs separately from carriers;
   do not reduce them to the existing single ERASED enum. The emitter receives
   resolved IR identities, not mutable frontend models or unchecked source names.
3. **Use private typed adapter classes at proven substitution boundaries.**
   Keep M15 closed signature interfaces; add open signature interfaces with erased
   variable positions. For Boolean(Label) passed to Boolean(T) at T=Label, an
   adapter implements the open interface and casts its Object argument to Label
   before calling the captured closed callback. For a returned Boolean(T), a
   closed-facing adapter forwards Label to the open callback. T results recover
   the validated reference carrier on exit; recursively adapt callable leaves on
   invocation, not by eagerly invoking a callback. Same-carrier source applications
   still need logical equality checks. Generic-to-generic forwarding must use the
   actual substitution, including distinct declaration identities for caller T and
   callee U; equal erased descriptors alone authorize nothing.
4. Adapters have one private final target and effect-free constructors. One helper
   per statically required conversion shape/direction is sufficient; instances
   retain the evaluated target once. Reuse a carrier-compatible target only after
   logical validation. Creating a wrapper never invokes its body, tests values or
   stringifies anything. No mutable cells. Callable wrapper identity is not exposed
   by this subset; captured source reference identity must be preserved.
5. **Lower n required lists into n−1 inferred closures**, per the original
   multipleparameterlists specification. The first direct call accepts only its
   first list and returns the next stage. Each stage accepts just its own list;
   the final stage executes the original body. Capture required earlier immutable
   parameters transitively, but always evaluate every supplied argument even if
   its parameter is unused. Each invocation has its own return/loop context.
   This is IR construction from checked models, not source-text rewriting.
6. Feed inferred closures and adapters through the typed IR, helper inventory and
   source mapping before emission. Lower bodies/operand regions once. Callee then
   arguments execute once left-to-right for **each list**; intervening user effects
   remain between lists. A body throw cannot occur during mere partial application.
   Preserve M12 snapshots/laziness and M15 bound-receiver/owner behavior.
7. Keep whole-batch validation, collision checking for every generated binary,
   tracked external type references, dependency recheck, empty javac source/module/
   processor paths, -proc:none, staged publication, nonreplacement/race guarantees
   and retained internal-failure evidence. No partial application output from a
   rejected source batch. Helpers/casts are compiler decisions, not runtime inputs.

This is an application-private convention. It is not binary-compatible with native
AbstractCallable and is not intended to be. The original native source may later
require a separate matched boundary. Library APIs and their complete original
implementation bodies remain protected.

Rejected alternatives: specialization duplicates generic implementations and
risks checking bodies only for reached instantiations; a universal Object[] ABI
adds boxing/arity/type checks unrelated to this milestone; Java generic/wildcard
interfaces add a second variance system without eliminating logical admission;
genuine AbstractCallable brings the unclosed tuple/descriptor/native dependencies.
Named typed adapters extend the current inspectable private convention. Finite
nested signature conversion must terminate structurally; no helper generation
per runtime value or recursively expanding generic instantiation is permitted.

## 4. Canonical executable fixture and oracle

The complete [three-file synthetic application](experiments/016-generic-callables/candidate/)
contains Label/Code, generic flip/both/keep/apply/forward/third, concrete callbacks,
and separately applied lists. It is not a copy or import of not/and/or. Expected
stdout, with platform newlines normalized and a final newline:

```text
select
ready
label
false
reject
false
label
label
true
label
7
echo
label
label
false
first
between
second
later
third
third
```

Require exit 0, empty stderr and exact output from class-directory and executable
JAR launches. `select` occurs once before `ready`; reject suppresses accept;
keep recovers two different reference types; apply adapts both parameter/result;
forward crosses two generic declaration environments. The three lists retain
their separation (`first`, `between`, `second`, `later`, `third`); UNTAKEN is absent.
Repeated calls, body deferral and identity are additional acceptance fixtures.

**At planning time:** independent frontend success, Fenix rejection before emission.
The oracle was executed only in the separately handwritten Java control. Commands
for future Fenix acceptance are in the experiment README; they are not passing
M16 commands today.

## 5. Implementation acceptance contract

| Group | Required evidence |
| --- | --- |
| Positive | Exact canonical class/JAR oracle; zero/one/many required parameters and >2 lists; expression/block curried bodies; direct and non-generic referenced curried functions; explicit/inferred type actuals; primitive fixed leaves; T parameter/result, Box<T>, nested applied references and nested callable inputs/results; generic-to-generic forwarding with different variable names/declarations; same function used with two different concrete types |
| Capture/lifetime | Return then invoke repeatedly; independent factories and independent partially applied stages; immutable generic value/callback capture; shadowed spellings; transitive nested capture; no source-object copy; reflection harness verifies retained reference identity; existing live M14 owner state through a concrete callback; generic owner capture remains rejected |
| Logical boundaries | Distinguish two type variables with the same Object carrier; distinguish invariant Box<A>/Box<B> and nested signatures with the same erased shape. Verify recursive input/output adapters and forwarding. Every use in an unused generic body is checked; no reachability/specialization loophole. Exactly one generic implementation body; helper set finite and inventoried |
| Sequencing | Creation never executes body. Each stage's callee once before that list's arguments; repeated stage invocation does not rerun earlier arguments. Required unused arguments still execute. Earlier argument/callee snapshots survive later region mutation; false &&, true || and untaken branches suppress callbacks/adapters. Preserve deterministic long logical-chain traversal and timed runtime regression |
| Abrupt completion | Explicit local Java throwing helper in callee acquisition, first/later argument of each list, callback and final curried body. Exact trace prefix, no later effect/AFTER, no fabricated result. Previously created stage stays usable after a later failed invocation; failed state RHS preserves M14 state. No new Ceylon exception syntax implied |
| Semantic negatives | Wrong arity at each list, wrong callback argument/result, wrong generic actual, invalid variance position, illegal return/loop transfer and indefinite capture retain original frontend origin/location. No ordinary unsupported program may fail as internal javac error |
| Admission negatives | Scalar/String/null/Anything/union/Java/callable generic actuals; callable variance; callable storage/constructors/properties; generic or open-bound references; curried members and multi-list lambdas; default/named/spread/sequenced/functional parameters; void curried results; bounds/reification; mutable capture; generic owner capture; T print/template/equality/guards inside unused or untaken closures; optional/reference/callable conditional results and new syntax stay excluded |
| Batch barrier | All unsupported families alone, in unused declarations, meaningful untaken code and mixed valid batches. Reverse argv **and physically permute filenames/declarations/packages**. API failure/empty artifacts with fail-fast emission/publication; CLI exit 1, empty success stdout, located stderr, no destination/staging. Retained semantic-failure cases remain semantic, not fabricated admission errors |
| Layout/maps/isolation | One source implementation, final capture/adapter fields, expected Object/reference/primitive descriptors, no boxing/descriptors/native runtime. Boundary tests for method/stage/capture JVM slot limits. Inventory and attack every helper binary/type reference. Map explicit body, inferred stage, adapter call site and casts to real locations without promising exact runtime stack mapping. Run copied/hashed distribution with fresh home/scrubbed Java environment; generated class/JAR alone and java.base jdeps; explicit throw helper audited separately |
| Publication/dependencies | Preserve duplicate input/binary collision, processor/source/module-path isolation, dependency mutation, output race/nonreplacement and internal-failure retention tests. Ordinary ceylon.language source/native/metadata rejection stays intact. Audit build and compiler arguments for sibling/repository dependencies; do not label audits OS-enforced denial |
| Regressions | Fresh ordinary full JUnit gate and complete M16 acceptance after input freeze; clean regeneration/staging for the compiler production change, plus applicable predecessor gates using the current M11 mapped aggregate. Preserve M12 performance/snapshots, M13 P2 opaque-T guards and one-body semantics, M14 initialization/state and M15 invocation/capture/dispatch. Replace old negatives only when this exact scope admits them, with positive behavior plus adjacent rejection coverage; no disabled tests |
| Preservation | Report unchanged upstream byte hashes separately from executed files. New imported/modified Ceylon/native library files: zero. New complete original-library execution closures: zero. Synthetic application execution and handwritten controls are separate evidence categories |

Use [development-feedback tiers](../docs/usage/development-feedback.md): focused
tests without clean during editing; mapped neighboring regressions and canonical
smoke at checkpoints; one suite at a time. At final freeze use one fresh clean
offline check/staging gate and the new complete M16 runner, then the guide's
unchanged predecessor/infrastructure inventory sequentially. M11 uses acceptance.py
and its complete assertion ledger, not both old and new full matrices. Diagnose
host stalls before retrying; copied-tree allowances require hashes and explicit
evidence. Independent review is subsequent work, not supplied by implementation.

## 6. Accepted runnable implementation checkpoints

1. **Closed required currying.** Lower two/three/empty-list non-generic top-level
   functions and their references into existing closed signatures/stages. Run
   deferred-body, repeated partial application, ordering and block-return fixtures;
   retain unsupported generic/multiple-member-list barriers and M15 regression.
2. **Single-list generic callbacks and immutable T capture.** Add logical variables,
   exact substitutions and typed adapters, then run generic apply/keep/forward and
   nested callback results with two concrete types. Verify identity, one body,
   opaque-T negatives, nested adapter termination and unchanged M13/M15 paths.
3. **Generic required currying and full contract.** Compose the mechanisms without
   special-casing predicate names; run the canonical fixture, generic `in` forms,
   all batch/permutation/isolation/abrupt-completion acceptance, maps and final
   sequential gates. Append dated evidence; request independent review. Do not
   mark M16 closed or commit without a further user instruction.

## 7. Approval boundary and unresolved later decisions

The user's acceptance covers sections 1–6, the erased private adapter/stage
representation and all three checkpoints. It does **not** authorize a trusted
source-library emission path, metadata omission policy, a runtime bundle or
library changes. Implementation names/helper deduplication are routine choices;
proof of exact logical substitution and the stated execution boundary are not.
Implement all three checkpoints without requesting scope approval again. Closure
and commits still require subsequent user authorization. Material expansion beyond
this contract requires a separate decision.

After M16, remeasure the complete not-only source-linked candidate first, then
and/or, against union/Finished and other body traces. Decide whether the first
slice deliberately demonstrates only reference-domain applications or waits for
scalar/nullable generic support; neither may be called full public-API execution.
Callable variance, boxing/reification, mutable cells, callable state, generic
members, iteration/singletons and native ABI remain unresolved separate scopes.
If a checkpoint needs one, stop that expansion and present a revised concrete
proposal. Do not rewrite original library bodies to avoid it.
