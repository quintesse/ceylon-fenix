# M9 investigation: inherited interface implementations

Status: **INVESTIGATION COMPLETE; SPEC 009 APPROVED FOR IMPLEMENTATION**.
The user approved the recommendation on 2026-11-01 (Europe/Madrid); implementation
has not started. Read [the approved contract](009-interface-implementations.md)
alongside this evidence. Proposal and approval-pending statements below preserve
the investigation's historical state before that approval.

## 1. Baseline and evidence boundary

Fenix HEAD: `2ba35bed7372be320938e598fe2108b10b6e8bab`; working tree initially
clean. Legacy HEAD: `060c4faecbcf0f334565832354683b4bb1d31e2c`; its only initial
status entry was untracked `PROJECT_OVERVIEW.md`. That overview was read, not
modified. Commands ran from `ceylon-fenix`. M1–M8 remain closed. PLAN §8.5–8.7,
README, spec 008, the library reuse report and the relevant compiler/tests were
read before writing these experiments. No production source, imported source,
build configuration, dependency policy or runtime packaging changed.

Evidence categories used below:

- **Inspection:** pinned library source and current backend/frontend code.
- **Execution:** current frontend checks, unchanged backend rejection, and
  explicitly handwritten Java representation experiments.
- **Proposal:** future Fenix execution/admission contract. Successful Java
  prototypes do not establish successful Fenix lowering or original-library reuse.

Reproduction and output locations are in the
[experiment README](experiments/009-interface-implementations/README.md).
All logs, copied compiler JARs, generated fixtures, Java classes and JARs live in
ignored `build/investigation-009/`. The tracked fixtures are newly written probes,
not imported or rewritten library implementations.

## 2. Real library demand and incomplete closures

All original paths below are relative to the pinned legacy checkout. Line
numbers refer to that revision. `legacy-source-hashes.json` records pinned Git
blob and checkout SHA-256 values for the principal traces, comparing normalized
line endings explicitly. These hashes are provenance evidence, not execution.

| Original declaration | Body and directly needed declarations | Missing features beyond M8 / proposed M9 | Classification |
| --- | --- | --- | --- |
| `language/src/ceylon/language/Comparable.ceylon:97–116`, `largerThan`, `smallerThan`, `notSmallerThan`, `notLargerThan` | Each invokes formal `compare(Other)` (line 92), then compares the `Comparison` result with `larger` or `smaller` by identity; the latter two negate that comparison | Inherited bodies are useful. Complete source also needs contravariant `Other`, recursive constraints, `Comparison` reference representation, singleton initialization and `===`. `Comparison.ceylon:17–43` is an abstract enumerated class with `equal`, `smaller`, `larger` objects and refined getters. Its source cannot be replaced by integer tags for this milestone | Future candidate, **not a complete executable closure** |
| `language/src/ceylon/language/Enumerable.ceylon:78–94`, `successor`, `predecessor`, `offsetSign` | Computed properties call formal `neighbour(Integer)`; `offsetSign(Other)` calls formal `offset(Other)` and `Integer.sign`. `Enumerable<Other>` satisfies `Ordinal<Other>` with a self type and recursive constraint | Methods motivate virtual calls from inherited bodies. Full declaration additionally needs generics/self types, interface-to-interface satisfaction, covariant reference-valued getters, and the real `Integer.sign` operation. M9 does not admit that scalar member merely because arithmetic uses long | Future candidate; property/hierarchy evidence is **not** a prerequisite for the proposed direct-method increment |
| `language/src/ceylon/language/Category.ceylon:87–114`, `containsEvery`, `containsAny` | Block bodies iterate `{Element*}`, invoke formal `contains(Element)`, and return via loop `else` | Generic contravariant `Element`, iterable/iterator/finished protocol, arbitrary iterable loops and loop-else. M7 literal ranges cannot stand in for iteration over arbitrary elements | Strong evidence for block-bodied inherited methods and dynamic dispatch; no executable closure |
| `language/src/ceylon/language/Collection.ceylon:49`, `empty`; lines 59–78, `contains`, `string` | `empty => size==0` looks scalar but refines `Iterable.empty`; size is inherited. `Iterable.ceylon:197` implements size via `count((e)=>true)`. `contains` iterates `this`, narrows elements and calls equality; `string` calls `commaList(this)` | Whole unchanged `Collection<Element>` satisfies an iterable, declares `clone`, and includes permutations/combinations with object expressions, arrays, tuples, callables and assertions. Generic hierarchy, computed getters, iteration, general nullable values/equality, runtime collection closure and remaining bodies cannot be dropped | A small **body** is not a complete **source** closure. Rehousing `size==0` in a synthetic scalar interface would not count as executing unchanged Collection |
| `language/src/ceylon/language/Resource.ceylon:57–78`, `name`, refined `string` | Non-generic interface: block getter uses `uri.lastOccurrence('/')`, optional Integer narrowing and slicing; `string` uses `className(this)`. Also formal `textContent(String encoding="UTF-8")`, and metamodel Module import | Even this non-generic candidate needs Character, String search/slice operations, optional Integer, block getters, runtime class naming/Object refinement and defaulted parameters. Module import lies beyond current application import admission | Useful counterexample to “non-generic interface means closed”; not executable under M9 |

No selected original interface has a demonstrated complete source/dependency
closure within the recommendation. **No original library implementation is
promised to execute unchanged in M9.** This is a compiler prerequisite, measured
by original source demand, rather than a library runtime delivery. The survey
does not claim to prove impossibility for every body in the entire library.

The final goal remains 100% Ceylon and `ceylon.language` source compatibility,
including real implementation bodies. Retain original `.ceylon` bytes; report
unchanged files separately from justified native adaptations. No API narrowing,
source pruning, fake declarations or native replacement was performed. Future
library validation must close and execute the actual source set, preserve its
notices, and record adaptations against this pin. Compiler APIs and binary layout
are not preservation constraints.

## 3. Executed frontend model findings

`ModelProbe.java` uses the existing `CeylonTypechecker`, printing flags, source
nodes, satisfaction edges, `getRefinedDeclaration()`, inherited sets, resolved
uses and `this` types. Its `#N` identifiers come from `IdentityHashMap`, not name
equality. Names in lookup queries are only inputs to the frontend's own member
lookup; returned declarations and refinement identities are the evidence.
IDs are check-local and may change when source order changes. Diagnostic
coordinates are 1-based; raw AST `getLocation()` strings retain the legacy
debug representation and must not be used as the CLI coordinate convention.

The four-file candidate and its reversed source order both pass semantic
checking. Seventeen additional cases produce eleven successes and six expected
semantic failures (probe processes exit 0 after verifying the expectation).

| Probe | Observed model / result |
| --- | --- |
| `flags` | Formal property: `formal=true`, no body. Default method: `formal=false, default=true`, real body. Concrete implemented method: both flags false, real body. All three self-refine at the root |
| `candidate`, `override` | Inherited uses resolve to the original interface member object, including concrete-typed calls. Class actual members have their own declaration identities and refine the interface root. A class override of a default is legal |
| `candidate` body | `this` has lexical interface type `api::Greeter`. `this.decorate(...)` binds its formal method; unqualified `name` binds the formal property. `twice()` binds the interface `render`, allowing runtime override dispatch. Neither expression binds an arbitrary concrete implementor |
| `chain`, `chain-refinement` | Interface satisfaction is represented by real `getSatisfiedTypes()` edges. Passive inheritance retains the ancestor member identity; an actual default refinement is a distinct member whose refined declaration is the ancestor |
| `diamond` | Two paths to the same ancestor retain one inherited declaration identity; no duplicated implementation is needed |
| `diamond-refinement` | With L refining I and R only inheriting I, C lookup selects `L.f`; the inherited list contains **both** `L.f` and `I.f`. Taking the first arbitrary inherited body is not a dispatch algorithm |
| `diamond-conflict`, `diamond-resolved` | Sibling refinements of one root need explicit class refinement. Without it: semantic error 350. With it: success; class `getRefinedDeclaration()` names root `I.f`, while its inherited set contains `L.f` and `R.f` |
| `unrelated-defaults`, `unrelated-actual` | Two unrelated definitions named `f` remain a semantic error, **even with a class actual body**. Merging by source spelling would lose this rule |
| `disjoint` | Multiple direct interfaces with disjoint members are semantically accepted |
| `computed` | Expression-bodied interface property is a nonformal default Value, with a lazy specifier, distinct from stored state |
| `covariant` | Class `C.get():Q` legally refines interface `I.get():P`, where Q satisfies P. Distinct reference result kinds are a real bridge boundary, not a semantic failure |
| `nondefault-override`, `missing-formal`, `wrong-type` | Semantic errors remain: cannot refine a non-default/non-formal concrete member; missing formal implementation; incompatible result type |
| `defaulted-argument` | A default implementation and defaulted parameter coexist legally in the frontend. Calls may omit the parameter. They are separate backend capabilities |

This confirms that `getRefinedDeclaration()` alone is not the most-specific
implementation selector. A dispatch slot root and its implementing declaration
must remain distinct. `TypeDeclaration.getInheritedMembers()` is documented as
deprecated for general Java inheritance; its identity-deduplicated Ceylon results
are useful evidence but do not justify extending the Java loader. The current
frontend is the authority for semantic legality.

## 4. Current backend seams

Inspected `jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/`:

- `ScalarIr.ObjectType` has an interface flag, satisfied reference list, state,
  members and locations. `Function` has no abstract-versus-implemented marker.
  An empty body is insufficient: an implemented void method can be empty.
- `ScalarLowering.lower()` registers all source identities before lowering,
  then joins actual/refined members into binding roots. This already supports
  calls preceding declarations. It must retain identity-based grouping without
  confusing a group's root with its implementation.
- `objectType()` currently rejects all interface satisfaction and every
  nonformal interface member. `function()` excludes the `default` annotation;
  original-syntax admission and typed admission need coordinated review.
  `self()`, `receiver()`, `property()` and `call()` already express receiver
  operations; ordinary receiver-before-argument order is emitted by Java calls.
- `signatureCompatible()` insists on equal physical kinds. Preserve that bound;
  successful frontend covariance is not proof of admitted lowering.
  `consumeArguments()` checks defaulted/sequenced shapes before exact arity,
  preserving the M8 review correction at both declarations and calls.
- `JavaEmitter` emits every interface member as abstract and uses `implements`
  for nonempty satisfaction lists. Enabling hierarchy would additionally require
  Java `extends` and a more general selection graph; simply lifting admission
  checks would generate wrong Java. Methods with bodies need explicit IR state.
- `CeylonJvmCompiler` rejects diagnostics before emission, inventories nested
  object binaries before invoking the emitter, registers generated type
  references, uses isolated standard javac and publishes without replacement.
  Preserve those paths. No new binaries are needed by ordinary default methods.

`ReferenceObjectCompilerTest` already covers exact refinement, multiple disjoint
formals, receiver/effect ordering, nullable snapshots, aliases, generated binary
collisions and defaulted call failures. These are existing source-inspected
guarantees, not newly rerun regression results.

## 5. Bounded lowering alternatives

| Choice | Dispatch and receiver | Names/maps/collisions | Future native reuse / cost |
| --- | --- | --- | --- |
| **Ordinary Java interface default methods (recommended for M9)** | Use identity-derived dispatch slots; emit real virtual calls on `this`. Exact-signature class actual overrides win. Both Ceylon overridable and non-overridable bodies need Java `default` to inherit; frontend admission must forbid illegal Ceylon refinements before javac | Existing nested interface/class binaries suffice. Map each body operation to its interface source; call sites stay mapped to callers. No source names become Java method names | Small change to current private application layout, no helpers/state/initialization. Does not satisfy legacy `$impl` call sites. Explicitly temporary internal representation |
| Generated implementation helpers plus concrete-class forwarders | Helper takes the actual receiver explicitly. Calls to formals/defaults remain virtual on that receiver; never call a specific class body or substitute a helper instance for Ceylon `this`. Compiler selects effective body and emits forwarding overrides | Helper methods or companion binaries require fresh allocated identities, full collision inventory, type registration and maps for both body and forwarding site. More graph/forwarder code; avoid duplicate effect evaluation | Closer to legacy companion shape, but a static helper alone is not the descriptor-bearing legacy ABI. Useful when native closure or super dispatch demands it; premature for direct-only M9 |
| Body copying into each implementing class | Must rebind lexical interface `this`, locals and parameter identities while retaining virtual calls; easy to accidentally specialize formal calls | Duplicated code/maps and repeated lowering; every inherited body must still be admitted when unused | No source-closure advantage, no existing need. Rejected as unnecessary complexity |

`LoweringPrototype.java` executes the same 21-line trace with ordinary defaults
and explicit-receiver helpers/forwarders. Each mode passed a separate classpath
JVM and executable-JAR JVM; explicit Java identity assertions verify `self()`
returns the original instance. These are handwritten representation controls,
not generated compiler output, source maps, collision or packaging acceptance.

`JavaSemantics.java` separately exercises a most-specific diamond, explicit
resolution of unrelated defaults, and a covariant return. Standard javac accepts
the unrelated explicit override that the Ceylon probe rejects. `javap -s` exposes
both `Child get()` and a `Parent get()` bridge on the covariant class. Therefore:

1. Never ask javac to decide whether a Ceylon hierarchy is legal.
2. M9 can use Java dispatch only after restricting and validating its Ceylon graph.
3. Exclude covariance/bridges explicitly even where javac could synthesize them;
   generated-name identity and future ABI descriptors require a separate contract.

Native evidence: `language/runtime/ceylon/language/String.java:84–85` creates
`Comparable$impl` with a type descriptor and `this`; lines 1222/1246 call List
helpers. `language/runtime/org/eclipse/ceylon/compiler/java/language/FileResource.java:32–47`
stores a `Resource$impl(this)` companion and delegates `getName()`. Legacy
`ClassTransformer.java` builds companions and delegates (notably `buildCompanion`,
`makeDelegateToCompanion`, `assignCompanion`). Java default methods alone cannot
compile those unchanged consumers. M9 neither imports them nor chooses a permanent
library ABI. A future matched runtime/compiler may add companion wrappers or
change this private layout to minimize native-source adaptations.

## 6. Recommendation and open decisions

Propose a small first part of R2(a): direct inheritance of shared implemented
interface **methods**, including overridable defaults and concrete non-default
methods; required arguments; existing result/reference kinds and body operations;
exact-signature explicit class actual refinements. Formal interface properties
remain usable from those methods, including class computed getter implementations.

Retain multiple direct satisfaction for disjoint members and all M8-admitted
formal refinements. Do not add interface-to-interface satisfaction, computed
interface properties, bridges, superclass inheritance or initialization. A graph
with no interface parent edges cannot have interface diamonds; inspect and reject
those neighbors now, and implement their selection rules in a later approved step.

This is useful because two independent classes can share a real algorithm which
dispatches through their different property/method implementations. Restricting
all bodies to one concrete class, or disallowing overrides, would miss the
refinement capability being investigated. Adding getters/hierarchies now would
still not close any selected original library, while increasing independent
admission and dispatch obligations.

Approval decisions are concrete: (1) this direct-method scope versus a wider
getter/hierarchy increment; (2) temporary ordinary Java defaults versus helper
forwarders; (3) acceptance as a compiler prerequisite with **zero newly proven
unchanged library bodies**. No runtime, dependency or library API decision is
bundled into these approvals. See spec 009 for exact tests and implementation order.

Remaining questions are deliberately deferred: effective implementation selection
for general diamonds/re-abstraction, generic/substituted signatures and bridges,
private interface helpers, computed/reference-valued properties, super calls,
state initialization and the matched library/native ABI. If implementation finds
any of these necessary for the proposed application, return with a concrete
scope decision rather than silently extending M9.
