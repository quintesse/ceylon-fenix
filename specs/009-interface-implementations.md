# 009: direct inherited interface method implementations

Status: **APPROVED FOR IMPLEMENTATION** by the user on 2026-11-01.
**COMPLETED AND CLOSED** on 2026-11-01 after implementation, validation,
independent review and explicit user authorization. M1–M8 remain closed. This document defines the
approved first increment of roadmap R2, not approval of all R2 or a runtime ABI.
The [investigation](009-interface-implementations-investigation.md) separates
source inspection, executed probes and future acceptance.

## 1. Outcome and approved decisions

Let two source classes inherit one interface algorithm that invokes their
different formal-property/method implementations. Support exact-signature class
overrides of Ceylon `default` methods, with normal virtual dispatch from other
inherited methods. Execute through both concrete and interface reference types.

The user approved these decisions on 2026-11-01:

1. **Direct method bodies only.** Include overridable `shared default` methods
   and non-overridable `shared` implemented methods, formal members, required
   arguments, and explicit class `actual` refinement. Exclude interface parent
   edges and computed interface properties. This reaches a useful application
   without also solving diamonds/getter admission; it does not yet execute the
   selected original library declarations.
2. **Ordinary Java defaults in the private application representation.** Keep
   frontend semantic checks authoritative. This minimizes new machinery and
   binaries. Helpers/forwarders are a viable alternative with more graph, map
   and inventory work and a closer eventual native-source convention. Approval
   does not select a permanent library ABI or require legacy binary compatibility.
3. **Acceptance as a compiler prerequisite.** Zero original library bodies have
   a demonstrated complete unchanged executable closure in this scope. Do not
   import/rewrite library sources to manufacture an M9 reuse claim.

These decisions authorize implementation within this contract. Routine
implementation details do not require additional approval.
If a prerequisite would expand semantics, dependencies, runtime packaging or
the boundary below, present that prerequisite and its tradeoff separately.

## 2. Exact executable boundary

Everything admitted by M1–M8 remains admitted with the same observable behavior.
M9 adds only the following surface to spec 008:

| Area | Admit | Explicit boundary |
| --- | --- | --- |
| Interfaces | Top-level non-generic interfaces with shared formal properties/methods and shared implemented methods | No `satisfies` edges on an interface, even to an empty interface; no interface state, local/inner types, private helpers or case/self types |
| Method implementations | Explicit results, one required positional parameter list; expression or block bodies using current admitted expressions/statements; empty void bodies | No defaulted/sequenced parameters, multiple lists, generic methods, callable references, named/spread arguments or inferred-result expansion |
| Refinement | Class `shared actual` implementation of an interface formal, or override of an interface default method, with identical admitted parameter/result kinds and identities | No covariance, contravariant/substituted signature adaptation, bridges, or overriding non-default concrete members; illegal source retains frontend errors |
| Properties | Existing formal interface scalar properties read by bodies; existing immutable class constructor properties and class expression-bodied computed getters implementing them | **No computed interface properties**, including a constant expression; no reference-valued or nullable state/getters beyond M8, block getters, mutable properties or setters |
| Satisfaction | A class may directly satisfy one or several admitted interfaces. Permit disjoint member sets, and retain any exact formal refinement already admitted by M8 | No new rule for same-spelled unrelated members. Frontend conflicts stay errors; no name-based merging or automatic conflict resolution. Shared-ancestor diamonds necessarily require excluded interface parent edges |
| Receiver/dispatch | `this` as an admitted reference or receiver; unqualified accesses in their lexical instance; virtual formal and implemented-method calls; ordinary upcasts and reference transport | No `super`, outer receiver, static method references, downcasts, type tests, identity APIs, Object methods or metamodel |
| Results/arguments | Existing Integer, Boolean, String, bounded String?, void results and exact admitted non-null source reference kinds, where M8 permits them | No new boxing, generalized nullable objects, unions/intersections or language runtime types |

`default` describes an overridable **implementation** here. It does not admit a
default **argument**. The prohibition applies even when callers supply all
arguments explicitly, and even when the member is unused.

Class shape remains the M8 concrete scalar-state shape. Superclass inheritance,
abstract classes, initializer statements/order, object singletons, top-level
value initialization, generics, variance/reification, runtime imports, native
declarations and broader Java loading are not prerequisites for this increment
and remain excluded. No subproject, dependency, CLI runtime option, `.car`,
automatic lookup, JPMS mapping or reusable Ceylon binary format is added.

## 3. Model, lowering and emission invariants

Build the complete source declaration graph before lowering any body or call.
Retain a separate identity for the source member, its refinement/dispatch family,
its owner, implementation body and source location. Follow actual frontend
declaration/refinement identities and resolved call targets. Names may be used
to query the frontend model, never as proof that two slots are the same.

Represent abstract versus implemented members explicitly in IR. Do not infer
abstractness from an empty statement list. Retain whether a source implementation
is overridable for validation; emission of Java `default` alone does not express
the Ceylon distinction. Require exact existing kind/reference identities for
refinements before emission, including nullable versus non-null text distinctions.

Emit admitted implemented interface methods as Java default methods using the
existing generated slot names. Emit formals as abstract methods and class actuals
as normal instance methods. For Ceylon non-default concrete methods, rely on
frontend rejection of illegal refinements before emission; never permit javac's
more permissive unrelated-default override to redefine Ceylon semantics.

Inside an inherited body, `this` is the real receiver, lexically typed as the
declaring interface. Formal/property calls must dispatch to that receiver's
class implementation. Calls to another default must dispatch virtually, so a
class override is observed. Do not statically bind bodies to a class, duplicate
receiver construction, allocate replacement receiver objects, or cache getters.

Evaluate the receiver once, then arguments once left-to-right. In the body,
preserve source ordering, short circuiting, nullable snapshots, early returns,
loop targets and abrupt completion. A class getter runs once for each source
read in an inherited body. Earlier failure prevents later arguments/body effects.

Every inherited body is checked even if no class satisfies its interface, every
class overrides it, or the entry never calls it. Admit the entire supplied batch
before emitting any Java. An unsupported declaration must not leave a half-built
signature which causes a later call to fail internally. In particular retain
M8's defaulted/sequenced-parameter check **before** exact-arity assertions.

Default methods introduce no extra generated binaries under the recommendation.
All existing nested types still enter collision inventory before emission.
If implementation needs an additional helper, inventory and register its binary
and type references before emission too. Map body instructions to the interface
source; map invocation operations to their call sites. Preserve useful mappings
for expression and empty void bodies. Names remain generated and independent of
user package/member spelling; foreign `java`, `org`, `String`, `Program` and
generated-looking names must not capture references.

Keep explicit dependency validation/rechecks, isolated javac classpath/sourcepath/
processor/module settings, all-or-nothing output and nonreplacing publication.
Do not emit a `ceylon.language` substitute or alter publication to bypass failure.

## 4. Canonical acceptance application

The complete, semantically checked application is tracked under
[candidate/](experiments/009-interface-implementations/candidate/):

- [api/Greeter.ceylon](experiments/009-interface-implementations/candidate/api/Greeter.ceylon): formal `name` and `decorate`; inherited default `render`; concrete `self` and `twice` implementations.
- [impl/Labels.ceylon](experiments/009-interface-implementations/candidate/impl/Labels.ceylon): Plain and Loud inherit render with different decorators; Loud's computed name traces reads; Override explicitly refines render.
- [other/Greeter.ceylon](experiments/009-interface-implementations/candidate/other/Greeter.ceylon): an unrelated, same-spelled interface/method in another package.
- [app/run.ceylon](experiments/009-interface-implementations/candidate/app/run.ceylon): imported aliases, concrete/interface calls, receiver/argument effects, reference-returning self calls and repeat calls.

Core algorithm:

```ceylon
shared interface Greeter {
    shared formal String name;
    shared formal String decorate(String text);
    shared default String render(String prefix) {
        print("body");
        return this.decorate(prefix + name);
    }
    shared Greeter self() => this;
    shared String twice() => render("1") + render("2");
}
```

The exact expected output is
[candidate.expected.txt](experiments/009-interface-implementations/candidate.expected.txt).
It is the exact **Fenix** execution oracle. During investigation it was reproduced
by both handwritten Java representations while the then-current backend rejected
this source. Production acceptance now reproduces it with real Fenix output. In
particular `receiver`, `arg:#`, `body`, `get:b`, `L:#b` must occur in that order
once for the traced call. `twice` must read Loud's name twice, never once or four
times. `self().name` and `self().decorate` must observe the actual object's state
and class implementation.

Implementation acceptance must compile the exact files in both forward and
reverse operand order, from a copied compiler distribution, with explicit
`--source-root`, `--entry app::run` and a fresh `--out`. Execute its generated main
class in a separate JVM with only the application class directory; build an
ordinary executable JAR containing all generated nested classes and execute it
in another JVM. Require exit 0 and byte-equivalent normalized newline output
for each. Use a fresh working directory/home for runtime; inspect dependencies
with jdeps and require java.base only. This is separate from the handwritten
Java JAR experiment. No sibling legacy files may be build/runtime inputs.

Additional required positive cases:

1. Inherited `twice()` on Override must call Override.render twice (expected
   `override:1coverride:2c` for name c); test via both concrete and interface types.
   Check empty void bodies, effectful void defaults, integer/Boolean results,
   required scalar/reference parameters and exact reference results.
2. Two directly satisfied interfaces with disjoint implemented methods, mixed
   formal-only and implemented interfaces, and empty interfaces. Preserve M8
   acceptance. Include annotation aliases for `shared`, `actual`, `formal`,
   `default`; use resolved annotation identities.
3. Return `this` without wrapping or copying. A focused generated-artifact Java
   inspection/test may assert reference identity against the original instance;
   this does not add Ceylon `===` or mutable reference state to the language subset.
4. Calls from inherited bodies to formal properties, formal methods and other
   defaults, with recursion/early return and existing loops. Class computed
   getters produce observable output once per read. Unused valid implementations
   are emitted/admitted correctly.
5. A throwing existing explicit Java utility in a receiver/first argument/formal
   implementation prevents later arguments/body/read effects. False `&&` and
   true `||` skip inherited calls. Use the existing nullable-text utility boundary
   for String? parameters/results and narrowed snapshots; add no null fences.
6. Repeated checks create fresh identities; same-spelled declarations in different
   packages remain distinct. Test hostile dependency prefixes and all generated
   nested-binary collisions for directory and JAR inputs. Inspect source maps for
   interface bodies and callers, including package aliases.

## 5. Negative acceptance and diagnostic contract

For each semantically valid excluded shape below, test a declaration-only case,
a call/read in an unused function, and a mixed batch containing a valid entry.
Put the use before and after the declaration and reverse source-file operands.
Use both interface-typed and concrete-typed receivers where meaningful.
Do not stop at declaration-only rejection. For defaulted/sequenced targets,
assert located diagnostics at the invocation as well as at the declaration.

| Excluded neighbor | Concrete fixture/use to include |
| --- | --- |
| Interface satisfaction | `interface J satisfies I {}`; call an inherited method through J and a class satisfying J; shared diamond, most-specific refinement and explicitly resolved sibling diamond from the probe set |
| Interface computed properties | `shared default Boolean empty => size==0;` and block getter; read both unused and from an inherited method |
| Defaults/sequences | `f(String s="x")`; omitted and supplied argument calls, through interface and class; required class actual refining a defaulted formal; sequenced zero/one/multiple arguments |
| Covariance/bridges | Interface returns P, class actual returns Q satisfying P; call through both types. Also formal-only M8 covariance remains excluded |
| Generics/reification | Generic interface, generic implemented method, explicit/inferred type arguments, type tests and metamodel uses |
| Initialization/inheritance | Abstract class, `extends`, initializer effect, eager body value, singleton and `super` call, including unused declarations |
| Calling/property neighbors | Callable member values, named/spread calls, local/inner/private interface helpers, setters, mutable/reference/nullable state, unsupported Object member access |
| Runtime boundary | Runtime/Ceylon metadata imports and broader Java instance/constructor/member loading remain governed by existing source/dependency diagnostics; no implicit loading |

Semantically valid exclusions require **located UNSUPPORTED diagnostics, exit 1,
no artifacts, no emission and no publication**. API tests install fail-fast
emission/publication hooks; CLI tests assert empty success stdout, no destination
or staging directory and no internal-failure text/exit 3. Unsupported targets
must not reach exact-arity assertions, missing-binding lookups or javac. Invalid
explicit dependency inputs keep the established input-error contract rather
than being relabeled as source UNSUPPORTED.

Keep frontend semantic errors (also exit 1, no output) for missing formal
implementations, incompatible signatures, invisible members, immutable assignment,
invalid `this`, illegal override of a non-default implementation and unrelated
same-spelled inherited definitions. Probe examples distinguish an unresolved
shared-root diamond from its legal explicit class refinement. Where a construct
is rejected by the existing original-syntax gate before semantic checking,
retain that gate's located diagnostic; do not claim semantic analysis ran.
Test semantic cases with admitted syntax separately, so execution exclusions
cannot mask a regression in those frontend checks.

## 6. Approved implementation sequence

1. Turn probe facts into focused identity/refinement tests. Specify the closed
   direct-satisfaction graph and explicit body marker in IR. Add whole-batch
   declaration/call negatives first; preserve the omitted-default regression.
2. Lower direct inherited concrete/default methods with existing body operations
   and receiver identity; enable default annotations by model identity. Run the
   Plain/Loud case before adding refinement acceptance.
3. Add exact class overrides, inherited-to-virtual calls, multiple disjoint
   interfaces, cross-package aliases and order permutations. Keep hierarchy and
   getter gates explicit. Do not introduce generic bridge generation.
4. Emit Java defaults, map inherited operations, verify binary inventory/name
   isolation and runtime identity. Execute the complete canonical application
   in separate class-directory/JAR processes and run focused failure cases.
5. Run appropriate M1–M8 regressions, clean offline check/prepareCompiler and
   existing copied-distribution scalar, Java-interop, nullable, loop and object
   acceptances. Record counts, commands, exact output and limitations. Only then
   update README to describe implemented support. Independent review and closure
   remain a separate step.

The user approved this implementation contract on 2026-11-01. Approval does not
establish implementation, validation or milestone closure. The original library,
its API, source preservation goal and broader R2–R5 roadmap remain intact.

## Production implementation status (2026-11-01)

Implemented through the existing identity-based frontend/lowering/emission path,
with explicit abstract/implemented/overridable body IR and distinct implementation
versus dispatch identities. Ordinary Java defaults execute on the actual receiver;
frontend legality, exact physical signatures, whole-batch admission, generated-name
isolation, nested binary inventory and publication guarantees remain authoritative.
No approved boundary was expanded and no library/runtime/dependency policy changed.

Clean offline check/prepareCompiler passed 228 tests. Production acceptance passed
345 processes, including the exact four-file application in both source orders,
class-directory/JAR JVMs, java.base inspection, maps and 328 negative CLI batches;
a single API JVM separately checked all 328 batches with fail-fast emission and
publication hooks. The final concrete-sequenced fixture passed a 25-process focused
rerun. Existing scalar, 190-process Java-interop, 26-process nullable-text,
35-process loop and 40-process object acceptance passed. Stronger inherited
nullable-loop/getter-failure assertions passed in a focused test after clean;
production code was unchanged.

Commands, failures, exact evidence paths, fixture corrections and limitations are
in [M9 history §9.4–9.5](../docs/history/milestone-09-interface-implementations.md#94-approved-implementation-and-focused-validation-2026-11-01).
Use [production.py](experiments/009-interface-implementations/production.py) and
[production API hooks](experiments/009-interface-implementations/ProductionAdmission.java)
for current acceptance; historical investigation probes retain their original
expected rejections. [Independent review §9.6](../docs/history/milestone-09-interface-implementations.md#96-independent-implementation-review-2026-11-01)
found no actionable defects. **M9 is completed and closed**; see
[closure §9.7](../docs/history/milestone-09-interface-implementations.md#97-milestone-closure-2026-11-01).
