# 008: reference objects, interfaces and immutable properties

Status: **CLOSED AFTER INDEPENDENT REVIEW**; closure recorded 2026-11-01.
The user approved implementation on 2026-10-31. See PLAN §8.7 for review evidence and limits.
This replaces the recommendation, not the preserved evidence, of
[008-text-predicates.md](008-text-predicates.md). Read the
[library reuse report](language-library-reuse-report.md) and current PLAN first.
M1–7 remain closed. Do not combine this with a runtime import or broader Java loader.

## Purpose and acceptance application

The final preservation goal in AGENTS and PLAN governs this prerequisite: develop
the compiler toward executing the original `ceylon.language` implementations,
prefer unchanged `.ceylon` sources and minimize native adaptations. This temporary
execution subset does not narrow `ceylon.language`'s Ceylon-facing public API. Any change to that API
requires an exceptionally strong justification and explicit user confirmation
before implementation. This preservation policy does not broaden the approved M8 scope.
Compiler APIs may be redesigned freely; this preservation rule does not apply to
them. Binary compatibility is not a goal. The final target is 100% Ceylon language
and library source compatibility, with milestone subsets explicitly temporary.

Make an ordinary source-defined record usable through a source-defined interface.
This establishes object/reference lowering that is absent from the scalar backend
and required by the legacy language library. It does **not** claim a runnable
language-library class, reified object ABI or reusable Ceylon binary.

```ceylon
shared interface Named {
    shared formal String name;
}
shared class Label(shared actual String name) satisfies Named {}
String read(Named item) => item.name;
shared void run() {
    print(read(Label("ready")));
}
```

Expected separate-process stdout is `ready` plus a newline, exit 0. The actual
investigation frontend accepted this exact source; the unchanged M7 backend
rejected its class/interface syntax without output. A further acceptance program
adds a required instance method `render(String prefix) => prefix + name` to the
class and formal interface and formats two records. That extension is proposed
acceptance, not an already executed runtime result.

## Approved executable boundary

| Area | Admit | Keep excluded |
| --- | --- | --- |
| Declarations | Top-level concrete non-generic classes with one required positional initializer parameter list; top-level non-generic interfaces containing formal properties/methods | Abstract/user inheritance hierarchies, explicit `extends`, default interface bodies, named/value constructors, inner/local/anonymous classes, object declarations, aliases defined by `alias`, native/dynamic/annotation/serializable classes |
| State | Constructor parameters declared as shared immutable properties, including actual implementations of interface formals; scalar Integer/Boolean/non-null String state | Mutable/shared variable properties, setters, late/lazy fields, arbitrary class initializer statements, eager body fields, delegated constructors, optional object state |
| Properties | Reads of admitted constructor properties and nonvariable expression-bodied computed scalar getters; formal interface properties refined by them | Property references as callables, block-bodied accessors, setters, unadmitted inherited Object/Basic members |
| Instance methods | Required positional parameters and explicit results drawn from existing scalar/void and admitted reference types; bodies use the already supported statement/expression subset plus these object forms | Defaulted/sequenced/generic methods, multiple parameter lists, named/spread calls, member references, default methods, super dispatch |
| References | Non-null constructed instances in immutable locals, function/method parameters/results; exact admitted class/interface types, normal upcasts along admitted satisfaction edges | Object/Anything storage, arbitrary union/intersection/optional refs, downcasts/type tests, reference equality/string/hash/identity APIs, arrays, generic slots |
| Construction | Direct identity-resolved class invocation, listed required arguments; constructor argument types are the three non-null scalar state types | Callable constructor values, Java constructors, constructor argument defaults, references stored in constructor state, escapes before initialization |
| Dispatch | Direct members and virtual dispatch through admitted source interfaces; ordinary `this` for admitted property/method access; unqualified member access in its owning instance | Safe/spread navigation, arbitrary member qualifiers, source `super`, Java instance/field access, metamodel literals |
| Functions | Existing top-level functions may accept/return admitted references and call constructors/members | Implicit entry objects, runtime module initialization, source module descriptors, separate binary compilation |

Existing scalar functions, mutable scalar locals, Java utility calls, M6 nullable
text and M7 loops remain exactly as implemented. Possibly-null Java String results
cannot initialize non-null constructor state or satisfy non-null method arguments
without existing narrowing. This milestone does not add nullable object transport
or broaden inferred null/Anything/Nothing behavior.

The interface hierarchy is bounded to direct satisfaction of admitted formal-only
interfaces; no interface extends/satisfies another interface yet. A class may
satisfy multiple admitted interfaces only if the real frontend reports compatible
refinements and the emitter can represent their identical physical signatures
without ambiguity. Reject conflicting/covariant bridge cases in this increment;
generic/covariant bridges belong to R2. Treat this as a located execution exclusion,
not a changed semantic model. Shared method/property state uses canonical language
types or actual admitted source identities, never name matching.

## Representation and architecture decision

Extend the internal typed representation to include source reference identities;
do not add an untyped `Object` escape hatch to the scalar enum. Retain a closed,
invocation-owned declaration graph containing constructors, fields/getters,
formal members, implementations, parameter types, results and source locations.
Resolve every use by the fresh frontend declaration/refinement identity.

Propose private static nested Java classes/interfaces inside generated Program,
with collision-proof generated names, private backing fields and getter/method
dispatch. Their precise physical layout is internal and may change when library
mode adds metadata/descriptors. Generate standard Java only. Constructor argument
evaluation precedes field assignments in parameter order; no user initializer
statements are admitted, so no synthetic side-effect ordering contract is needed.
An interface-typed receiver invokes the correct object implementation. No boxing
or imported runtime dependency is required by this exact scalar-state subset.

Do not emit counterfeit `ceylon.language` classes or claim these private objects
implement the legacy runtime's ReifiedType/Basic ABI. Source Basic semantics
outside the admitted operations remain unavailable, just as source checking is
already broader than executable support. Before enabling `is`, object equality,
metamodels, generic scalar slots or handwritten library consumers, implement the
real ABI and its descriptors. Reject those uses even in unused source code now.

This boundary is chosen to keep M8 runnable while the full runtime cycle is
unclosed. Reusing `$impl`, descriptors, metadata and Callable conventions later is
an option for preserving native implementation source, not a binary-compatibility
requirement. M8 does not settle that compiler/runtime calling convention.
No new CLI runtime option, Gradle subproject, external dependency or user binary
loader is authorized by this proposed M8 scope.

## Admission, diagnostics and preservation

Keep original-syntax checking before semantic analysis and whole typed-batch
admission before any source emission. Traverse every class/interface member,
getter body, constructor parameter, refinement and unused function. Missing model
facts after successful checking are internal failures; expected unsupported
reference forms are source-located UNSUPPORTED / exit 1, never javac failures.
Preserve existing parser/typechecker behavior and semantic errors for wrong types,
missing implementations, visibility, immutable assignment and scope.

Evaluate receiver once before arguments, then arguments left-to-right once.
Computed getters run once **per source read** (do not cache them as stored fields).
Method/constructor argument failures prevent later effects. Preserve short
circuiting, nullable snapshots, loop transfers and existing JVM failure propagation.
Do not introduce implicit null fences or retries.

All generated classfiles—including nested class/interface binaries—must enter the
output collision inventory, source mapping and all-or-nothing publication path.
Extend generated-type reference registration/file-manager isolation to every
emitted unit/reference. Existing exact Program collision rejection remains early;
additional generated names can be validated once the declaration graph is known,
always before emission/staging. Do not bundle dependency classes. Keep processor,
sourcepath/module-path isolation, dependency rechecks and nonreplacing publication.

## Small implementation sequence after approval

1. Add focused frontend identity/admission tests using the exact Label example,
   aliases and same-spelled declarations. Define a closed reference/member IR and
   whole-batch rejection. Retain the ordinary checker and existing scalar path.
2. Implement required construction, private scalar fields, immutable reference
   locals, direct getters and top-level reference transport. Run Label through a
   separate JVM before adding interface dispatch.
3. Add formal-interface satisfaction, actual property and required method dispatch,
   explicit/unqualified this uses and expression-bodied getters. Assert the resolved
   refinement chain and physical method signatures rather than source spelling.
4. Extend generated binary inventory, type/name isolation, maps, class-directory
   and JAR output. Test collisions with nested helper binary names and hostile
   dependency package prefixes. Preserve publication code unless a specific new
   output requirement demands a separately reviewed adaptation.
5. Run focused tests, then clean offline check/prepareCompiler and existing scalar,
   Java-interop, nullable and loop acceptance. Record failures, counts and outputs
   in PLAN; document implemented commands only after success. Independent review
   and closure remain separate.

Do not fold the complete R2–R5 roadmap into an M8 implementation request. A required
change to semantic models, runtime dependency policy, declared scope or imported
ABI must return as a concrete design proposal before expansion.

## Required acceptance

* Exact Label/Named example checks, compiles and runs with java.base alone from
  copied compiler JARs and separate runtime working directory. Package application
  output as an ordinary executable JAR; include its generated nested classfiles.
* Two different classes satisfying one interface, same member spellings, cross-file
  and cross-package functions, imports/aliases, returned references and multiple
  instances retain correct identity/dispatch/state. Scalar-state construction
  copies each argument value once; two instances never share a backing field.
* Required instance methods accept scalar/reference parameters, return supported
  results and preserve recursion, early returns and supported loops. A computed
  getter with a printing helper runs once on each read; no automatic memoization.
* Receiver and argument helpers append a trace: receiver first, then arguments.
  Earlier failure prevents later output. Short-circuited calls construct no object
  and invoke no getter. Narrowed String snapshots passed into constructors remain
  unchanged after the original mutable text is reassigned.
* Wrong property/method types, missing formal implementations, invisible members,
  assignment to immutable state and invalid `this` retain frontend errors. Known
  unsupported variants get located execution diagnostics and no output, including
  declarations unused by the entry. `print(Label(...))` and object equality remain
  excluded; property reads producing supported scalars may be printed.
* Test unsupported generic/covariant refinements, inheritance/default bodies,
  named/default/sequenced constructor arguments, setters/late fields, nullable
  objects, references in constructor state, metamodel/callable/Java instance uses
  and mixed supported/unsupported batches. No silent fallback to scalar spelling.
* Existing name-capture/dependency/annotation/processor/source isolation, output
  destination races/retries, failure cleanup and retained internal-javac evidence
  remain passing. Every emitted user operation has useful source-map coverage.

Exit: a real runnable object/interface prerequisite with no new runtime dependency
and all established guarantees intact. The complete legacy library, generic and
reified object contracts and exception/metamodel behavior remain explicitly
unproved. Binary compatibility is not an acceptance goal. Approval of this spec is approval of this boundary,
not approval to claim library reuse has already been achieved.

## Production implementation record (2026-10-31)

The authorized bounded contract is implemented through the real source frontend
and production backend. The exact Label/Named application prints `ready` plus
newline from both a separate class-directory JVM and an executable JAR; jdeps
reports java.base alone. Private nested source classes/interfaces, scalar state,
computed getters, required instance methods, reference transport and dispatch use
fresh declaration/refinement identities and the existing isolated JavaCompiler
and nonreplacing publication path. Every generated nested binary enters collision
validation before emission. No runtime, imported source or semantic model stub
was added; IMPORTS and the library sources are unchanged.

Clean offline check/prepareCompiler passed 213 tests with no failures/errors/skips.
The final object acceptance runner passed 40 processes; existing Java interop,
nullable-text and bounded-loop acceptance passed 190, 26 and 35 processes, and
scalar acceptance passed. Exact commands, evidence paths, development corrections
and validation limits are in PLAN §8.6 and the new
[object acceptance record](experiments/008-reference-objects/README.md).
No scope or specification departures were needed. This establishes the bounded
object prerequisite; it does not establish a working language library or binary ABI.
Independent review passed after the defaulted-call admission correction. M8 is closed within this specification; see PLAN §8.7. The independent follow-up passed 16 API tests, 9 CLI tests and 40 copied-distribution processes. The corrected 219-test clean offline build is implementor evidence, inspected but not rerun by the reviewer.
