# 011: single-parent interface chains

Status: **CLOSED AFTER INDEPENDENT REVIEW**, 2026-11-02.
The user authorized M11 closure and commit on 2026-11-02; see
[closure §11.5](../docs/history/milestone-11-interface-chains.md#115-milestone-closure-2026-11-02).
M1–M10 remain completed and closed at baseline `8b7315b`.
See the [investigation](011-interface-chains-investigation.md),
[experiments](experiments/011-interface-chains/README.md) and
[dated evidence](../docs/history/milestone-11-interface-chains.md).
The [implementor handoff](011-interface-chains-implementation-handoff.md) supplies
the execution instructions without expanding this contract. The
[independent review handoff](011-interface-chains-review-handoff.md) identifies
review seams and validation evidence.

## 1. Accepted outcome and decisions

An interface inherits methods and scalar computed getters through a chain of
interfaces. A child can implement a formal or override a default with an exact
signature. A concrete class inherits that effective implementation or supplies
its own permitted actual. Calls through every ancestor view use the original
object and the most specific implementation, including calls originating in an
ancestor body. This continues roadmap R2; it does not finish R2.

The user accepted these bounded decisions together on 2026-11-01, recorded in
[history §11.2](../docs/history/milestone-11-interface-chains.md#112-user-acceptance-and-implementor-handoff-2026-11-01):

1. Admit **single-parent non-generic interface chains**, exact implemented
   interface actuals and transitive reference upcasts. Retain multiple class
   satisfaction only for disjoint ancestor chains. Exclude all repeated-ancestor
   paths, multiple interface parents, re-abstraction and signature bridges.
2. Extend the private M9/M10 application representation with ordinary Java
   interface `extends` and existing virtual/default methods. Preserve frontend
   refinement semantics; Java defaults do not make a Ceylon non-default member
   overridable. This selects no permanent library ABI or helper convention.
3. Accept **compiler prerequisites only: zero newly demonstrated complete
   unchanged library implementation closures**. The acceptance program is
   synthetic. No original library declaration/body is adapted, extracted or
   imported; no library public API changes or dependency-policy changes occur.

If implementation requires a larger graph, bridges, new carrier, runtime input
or source adaptation, present a concrete revised scope before implementing it.
The approved scope should otherwise proceed without repeatedly
asking about routine implementation details.

## 2. Exact admitted boundary

All M1–M10 admitted behavior is preserved. The following additions apply only
after ordinary source semantic checking succeeds.

| Area | Approved admission | Excluded neighbors |
| --- | --- | --- |
| Interface graph | Top-level, non-generic source interface with zero or one direct admitted source-interface parent; arbitrary finite chain depth | Two or more interface parents, generic/runtime parents, cycles, aliases to unsupported type forms, `of` self/case types, constraints, local/inner/dynamic/native interfaces |
| Class graph | Existing concrete class with one or more directly satisfied source interfaces whose transitive ancestor sets are pairwise disjoint | Shared ancestor reached through two branches, including passive diamonds and redundant `Child & Parent`; superclass, abstract class, object declaration/expression |
| Inheritance | Formal, default and non-default members inherited without redeclaration; child may add new disjoint admitted members | Name-based merging of unrelated declarations or hidden synthesis of conflict resolution |
| Interface actual | `shared actual` implemented method/getter refining formal or default; optional `default` permits further refinement | `actual formal` redeclarations/re-abstraction, shorthand specifier refinements, refining a non-default implementation |
| Methods | Existing M9 method body forms; one required positional parameter list; exact existing scalar/reference/nullable-String/void carrier signature across each refinement | Covariant reference results, nullable-to-non-null result adaptation even when both use Java String, changed parameter signatures, generics, defaulted/sequenced/named/spread calls, callable references |
| Getters | Existing M10 expression-bodied shared Integer/Boolean/String results, exact refinement; formal slots remain bodyless | Block getters, nullable/reference results, variable/setter/late, eager interface state, private members |
| Class actuals | Existing methods, expression getters and immutable required scalar constructor properties may refine an inherited formal/default through the chain | New class state, initialization statements, superclass or super-qualified dispatch |
| Reference transport | Class or interface value may upcast along admitted parent edges, in local initialization/assignment, arguments, returns and lexical `this` transport | Downcast, runtime type test, union/intersection value carriers, nullable references, boxing or widening property/state carriers |
| Bodies/imports | All currently admitted expressions/statements, explicit local Java utilities, source imports and modifier aliases by declaration identity | New library/runtime imports, native binding, metamodel, new expression or control-flow syntax |

The pairwise-disjoint condition concerns **explicit source-interface ancestry**;
implicit language supertypes do not count as shared ancestors. An empty shared
ancestor still makes a repeated path excluded. Two disconnected branches with
unrelated same-spelled members remain subject to existing frontend legality and
M8/M9 signature/identity restrictions. Existing independent direct interfaces
and empty interfaces keep working. A source name does not define an ancestry
edge: imported aliases resolve to the actual declaration identity.

No special finite depth limit is added. Traversal must terminate for malformed
graphs and retain frontend cycle diagnostics. In a semantically legal excluded
graph, diagnose the offending interface/class satisfaction at its source node
before emission. Do not let javac diagnose the graph for the user.

## 3. Semantics and representation

Register the complete type/member graph before lowering bodies or uses. Validate
the executable graph independently of source/member order and retain every
declaration, including unused and always-overridden bodies. Cache ancestry only
within the current compilation, using declaration identities. Do not cache
mutable frontend models across invocations.

Separate three identities:

- The frontend root refined declaration owns the virtual slot.
- Each source member declaration owns its implementation, body kind and map.
- Effective lookup on a descendant chooses the nearest implemented member in
  that single parent chain, unless the class supplies a legal exact actual.

`getRefinedDeclaration()` identifies the root, **not necessarily the nearest
body**. The baseline probe proves that Leaf.caption and Special.caption both
refine Root.caption, while inherited Leaf.weight resolves to Child.weight.
Never copy the root body merely because its slot is selected. Do not merge
unrelated same-spelled declarations, or enumerate inherited bodies as newly
declared bodies in a child.

Use the existing `ScalarIr.ObjectType.interfaces` for parent references if it
continues to express the validated graph clearly. Emit `extends` for interfaces
and `implements` for classes. Both non-default and default Ceylon implemented
interface members emit Java default methods; preserve IMPLEMENTED versus
OVERRIDABLE in IR. A child implementation of a formal is concrete. Non-default
implementations cannot be refined further under Ceylon semantics even though
Java's representation could permit it. No synthetic bridge/helper/forwarder or
new binary beyond one nested type per supplied source type is expected.

Use transitive reachability through **admitted** edges for carrier conversions,
not arbitrary frontend subtype acceptance. This avoids accidentally admitting
runtime Object, generic substitution or union/intersection conversions. Check
every actual signature against its relevant inherited declarations, including
intermediate implementations. Preserve M10's scalar-kind rules (including its
Boolean treatment); reference and nullable-result adaptations remain excluded.

Inherited bodies retain their lexical owner and execute on the original class
instance. Calls from a root method to a getter/method dispatch to the child or
class actual; `this` returned as a root reference preserves identity. No copied
bodies, eager getter evaluation, memoization or wrapper receivers.

Receiver evaluation precedes arguments, which evaluate left to right; the body
then runs once. Each executed property occurrence calls its getter once. A local
snapshot does not repeat the getter. Short-circuited branches do no work, and
abrupt completion prevents later arguments, bodies and statements. Transitive
upcasts introduce no effects, allocations, null checks or conversions.

Keep source-map granularity unchanged: declarations/returns use their defining
source coordinates; caller statements use their own source. A generated child
extends clause maps to its child declaration. Test exact 1-based coordinates,
not filenames alone. Do not promise expression-level runtime stack remapping.
Preserve generated binary/type inventories, hostile-name isolation, isolated
javac inputs, dependency rechecks and whole-batch nonreplacing publication.

## 4. Concrete acceptance application and oracle

The exact four-file [candidate](experiments/011-interface-chains/candidate/)
and [25-line expected output](experiments/011-interface-chains/candidate.expected.txt)
are the canonical future production acceptance:

- `api/Root.ceylon`: Root → Child → Leaf, inherited root bodies, child default
  getter/method actuals and a Leaf non-default getter actual.
- `impl/Items.ceylon`: Plain inherits Child, FinalItem satisfies Leaf plus a
  disjoint Tagged, Special overrides Child defaults with observable effects.
- `other/Root.ceylon`: unrelated same-spelled Root/caption and disjoint Tagged.
- `app/run.ceylon`: alias imports, concrete/child/ancestor views, transitive
  conversion, inherited self, receiver/argument effects, repeated reads,
  snapshots and short circuiting.

Expected stdout, newline-terminated, with no extra success text:

```text
child
child
true
12
leaf
15
tag
caption:special
special
caption:special
special
receiver
argument
weight:special
109
empty:special
true
empty:special
true
empty:special
true
true
false
true
other
```

At the investigation baseline this was **not executable by Fenix**. Those
parse/semantic and rejection results remain historical, separate from the Java
prototype. The new `production.py` runner exercises Fenix execution while retaining
the baseline runner unchanged. See the M11 history for implementation validation.

Future production acceptance must compile copied distribution/source inputs in
fresh directories, run class-directory and executable-JAR forms with an exact
oracle, inspect javap descriptors/inheritance/defaults, and prove no unnecessary
bridges or receiver wrappers. Use a reflection control to check self identity
without widening Ceylon reference equality. Check java.base-only application
dependencies for the canonical application; compiler JARs are not runtime inputs.
Run forward/reverse CLI operands **and actual source/declaration/member
permutations**: API source validation sorts by name, so reversed operands alone
do not prove traversal-order independence. Include a longer chain and renamed
files to change sorted order.

## 5. Required coverage

| Group | Required evidence after implementation |
| --- | --- |
| Positive graph | Empty chain, one/deep edges, child adds formal, child implements root formal getter/method, child overrides root default, class actual at each depth, constructor-property actual, non-default child inherited by leaf, disjoint class branches, unused admitted interfaces |
| Signatures | All three getter kinds, method Integer/Boolean/String/void, exact nullable String transport and exact source-reference arguments/results, transitive return/argument/local/assignment conversions, lexical this; modifier and import aliases |
| Dispatch | Root body calls refined getter and refined method; child body calls inherited root member; concrete/child/root receivers; two unrelated objects; unrelated same-spelled package types/slots; self identity |
| Evaluation order | Canonical oracle; changing getter values using an explicitly supplied Java counter utility; two reads versus snapshot; receiver before two effectful arguments before selected body; left-to-right arithmetic/concatenation; short circuit and untaken branch |
| Abrupt completion | Explicit Java throwing utility in receiver, first argument, child getter/default method and class override. Assert exact preceding trace, expected exception/nonzero exit, no later argument/body/AFTER; skipped getter does not throw |
| Graph exclusions | Multi-parent child even with disjoint members; passive and resolved diamond; redundant ancestor; same empty ancestor twice; re-abstraction of formal/default; excluded graph with no implementor or caller |
| Signature/body exclusions | Covariant reference result, optional-to-non-null refinement, reference/nullable/block getters, setters/mutable/late/private, super, generic parent/method, defaulted/sequenced calls even when supplied, named/spread/callable forms, initializer/singleton/superclass, unsupported body even if always overridden |
| Semantic errors | Missing actual, illegal non-default override (including leaf and aliases), attempt to reopen a non-default member, wrong type/arity, missing transitive formal implementation, inaccessible member, incompatible unrelated members, competing diamond refinements without resolution, cycles, illegal formal body/assignment |
| Diagnostics/maps | Expected frontend category/code where stable; source file/positive line/column; exact selected graph/getter/method/caller map entries across files; no missing binding, stack overflow, exit 3 or internal javac error |
| Infrastructure/regression | Existing M1–M10 tests/acceptances; hostile generated/package/type names; collisions with each new nested binary in directory/JAR inputs; dependency mutation recheck; no compiler-classpath leakage, no source/module/processor discovery; publication nonreplacement/race behavior |

For each semantically valid excluded family use declaration-only/unused forms,
an unused use where meaningful, a mixed batch with a valid entry, same-file use
before/after declaration and both source operand orders. Cover no-implementor
and always-overridden cases independently. Graph and signature negatives need
both interface and concrete receiver uses where meaningful. A declaration
diagnostic suffices; every use does not need its own duplicate diagnostic.

API rejection tests install fail-fast emitter/publication hooks and assert empty
artifact inventories. CLI tests require exit 1, empty success stdout, located
stderr, no destination or staging residue. Test parser, original-syntax gate,
semantic checking and typed backend admission distinctly. For example block
getters and generics currently fail the original-syntax gate even though direct
frontend experiments accept them; no claim of semantic checking on that compiler
path is valid. Frontend-illegal graph cases retain semantic diagnostics when
they pass the earlier syntax gate. Do not silently disable old negatives: replace
newly admitted chain cases with execution positives while retaining neighboring
diamond/generic/re-abstraction exclusions.

## 6. Small implementation sequence and runnable checkpoints

1. **Graph contract and tests.** Add focused interface-chain test cases, root vs
   implementation identity assertions, disjoint/repeated-ancestor gate and
   order-matrix tests. Establish whole-batch rejection for unsupported graphs.
   Checkpoint: M10 application still executes; new excluded families reject
   cleanly; chain execution tests explicitly describe the pending addition.
2. **Minimal chain execution.** Admit passive single-parent edges; emit interface
   extends; implement bounded transitive carrier conversion using the admitted
   graph. Checkpoint: a root-formal/child/class program runs through root and
   child views with exact output; diamonds still reject before emission.
3. **Exact interface refinements.** Admit implemented actual annotations by
   resolved identity; retain root slots, implementation ownership and all exact
   signature checks; explicitly reject re-abstraction. Checkpoint: canonical
   application and formal-implementation variants run; illegal/non-exact
   refinements keep expected errors; all bodies are checked even if overridden.
4. **Behavior and physical output.** Complete effects/failure/order, maps,
   descriptors, identity, binary collision and batch matrices. Checkpoint:
   copied-distribution production runner passes, no prototype counted as Fenix
   execution, all new positives and adjacent negatives covered.
5. **Regression and review.** Run clean offline `check :cli:prepareCompiler`,
   scalar/Java interop/nullable-text/loops/M8/M9/M10 acceptance runners and the
   new runner. Adapt only newly superseded historical-negative assertions in
   production regressions with explicit replacement evidence. Verify no sibling
   checkout/runtime dependency from source and copied inputs; distinguish this
   from OS-enforced isolation. Record results/limitations, update implemented
   usage, then obtain independent review. Closure/commit needs later user
   authorization and is not part of the implementation authorization.

## 7. Deferred questions and approval boundary

Multiple interface parents, passive/competing diamonds and explicit resolution
need a subsequent effective-member contract; re-abstraction needs a separate
decision and negative/dispatch matrix. Generics/variance/bridges/reification,
reference/nullable/block properties, initialization and library-mode metadata/
native helper ABI remain unresolved. This proposal neither chooses nor blocks
their eventual implementation. It does not authorize R0 packaging, R4 native
source binding, library loading, new subprojects, dependencies, repositories,
`.car` files or a Ceylon-to-JPMS mapping.

There is no open semantic ambiguity inside the accepted chain boundary based on
the measured frontend behavior. The user has approved the narrow chain scope,
the private Java-default representation extension and the prerequisite-only
outcome. The implementation checkpoints define the acceptance obligation; they
are not evidence that it has already been met. Broader decisions listed above
remain deferred and require a concrete proposal before expanding this scope.
