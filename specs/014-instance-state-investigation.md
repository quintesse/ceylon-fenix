# After M13: selecting the next execution milestone

2026-11-12. **Planning complete; recommendation UNAPPROVED.** M1–M13 remain
closed at baseline `e8bbe4495210af15dbc0b64449742e9f8d35f8e1`. No M14
implementation, library import, milestone closure or commit is authorized.
Read the [proposal](014-instance-state.md), [proposed handoff](014-instance-state-implementation-handoff.md),
[reproduction instructions](experiments/014-instance-state/README.md) and
[dated evidence](../docs/history/milestone-14-instance-state.md).

## Baseline and method

Read AGENTS, PLAN, spec 013 and M13 history, including the independently verified
P2 correction and closure §§13.4–13.7. The worktree/index were initially clean.
The [library reuse report](language-library-reuse-report.md) is a roadmap and
historical investigation, not implementation approval. Its October feature-gap
table predates M8–M13: source objects, bounded default methods/getters/chains,
scalar/text conditional regions and reference-only generics now execute. It does
not follow that the library's complete versions of those constructs execute.

The sibling is reference material at
`060c4faecbcf0f334565832354683b4bb1d31e2c`; its only working addition was untracked
`PROJECT_OVERVIEW.md`. Read that map. The separate source-inspection script hashes
26 pinned git blobs, checks their working contents modulo checkout line endings,
and traverses the previously recorded semantic file graph. Compiler probes use
only copied Fenix JARs and synthetic sources inside this project. No legacy code,
generated artifact, infrastructure or new dependency is imported.

## Candidate comparison

Costs are relative to prior bounded milestones, not delivery estimates. Each
candidate is useful user-code execution; none by itself guarantees a complete
unchanged original library closure. R2–R5 need not be executed in listed order.

| Candidate | Current support and proposed increment | Semantic / representation / runtime cost | Implementation cost and decision |
| --- | --- | --- | --- |
| **A. Ordered instance initialization and private mutable state** | M13 already transports T/reference values and dispatches getters. Add private required parameters, eager body storage, lexical initializer statements and private member assignment | Preserve definite assignment, self-escape restrictions, single evaluation, per-instance identity and abrupt completion. Existing long/boolean/String/reference/Object carriers suffice; private fields and constructor statement regions; no runtime artifact | **Medium**, three runnable checkpoints. Requires separating constructor parameters from fields and emitted getters. Smaller coherent next step; recommended for real iterator/state shapes |
| B. Required-arity callable values with immutable capture | M12 regions and M13 opaque transport help; no callable type, lambda, method-reference or indirect-call lowering exists | Callable type compatibility/variance, lexical capture and return lifetime; private typed invocation interfaces and closure objects could avoid runtime initially. Mutable capture requires shared cells; default/variadic invocation and multiple parameter lists add conventions | **Medium-to-large** even for a one-list subset. Strong alternative for callbacks, but cannot claim original `not`/`compose` or Iterable without more generic/call/control and integration work |
| C. Broader reference generics: covariant classes, bounded parameters and generic methods | Owner-T methods, invariant containers, covariant interface views and result-only bridges already work. Add a selected broader family, not boxed scalars by default | Bounds need semantic member operations beyond opaque transport; inherited applied generic methods and parameter adaptation introduce new slots/bridges. Covariant read-only classes alone can keep erasure, but do not provide unions/reification | **Small-to-medium** for covariant classes alone, **large** for useful Entry/collection-like closure. An isolated variance switch advances signatures less than A advances executable bodies. Scalar generic boxing/reification is a separate, larger representation decision |
| D. First trusted source-library link, starting with original functions or native String | Declaration bootstrap supplies models, not executable library bodies. Ordinary application packages reject `ceylon.language`; no library build mode or native matched ABI | Trusted source selection, annotations/native binding, library identities, callable/sequence packing for whole files, artifact verification. A source-only private application convention could precede a native ABI, but needs an explicit design. Full native path reaches descriptors/metamodel | **Large/very large** for measured complete closures; premature as M14. Do not use a seed, carve bodies into intrinsics or reopen the parked String proposal |

A is larger than admitting one syntax node, but smaller than combining closure
conversion, callable signatures and library source binding. Merely adding eager
fields would leave the real `iter`/`more`/`count` transitions blocked; merely
adding mutation would leave their initial values blocked. Combining ordered
construction and private state is therefore coherent. Private parameters matter:
the original iterators retain input streams without exposing them as public API.

## Pinned original sources and dependency closures

All L paths below are relative to the sibling checkout at the revision above.
These are inspected **whole declarations/files**, not copied fragments. Dependency
arrows describe necessary edges; the transitive file analysis below is deliberately
separate from a future exact emitted-class/runtime closure.

### A: persistent initialization and state

- `L/language/src/ceylon/language/ChainedIterator.ceylon:15` declares covariant
  Element/Other and retains private `first`/`second` streams. Line 19 initializes
  `iter` with `first.iterator()`; line 20 initializes `more`. `next()` snapshots
  `iter.next()`, switches to `second.iterator()` only upon the first Finished,
  then clears `more`. Its string member also reads both retained inputs.
  Necessary closure: ChainedIterator → Iterable<Element,Null> / Iterator<Element|Other>
  → Element|Other|Finished and the genuine `finished` value; Iterable's other
  implemented methods and protocol parents, scalar operations and stringification
  remain obligations. A advances private retained inputs, eager call evaluation
  and repeated writes; covariant classes, union carriers, `is Finished`, native
  library types, general protocol iteration and library binding still block it.
- `CycledIterator.ceylon:10` is invariant and thus closer to M13's generic class
  shape. It retains `iterable`/`times`, initializes `iter=emptyIterator`, stores
  `count=0`, updates both in `next()`, and uses `count++`. Closure includes
  Iterable → Iterator/Finished and `Empty.ceylon`'s `emptyIterator` object →
  `Iterator<Nothing>` / `finished`. The same Empty file also defines the Empty
  interface and empty object; do not copy only its convenient sentinel. A does
  not add singleton initialization, Nothing actuals, negated type tests, union
  results, postfix increment, collection protocols or stringification.
- `Singleton.ceylon`, `iterator()` creates an anonymous Iterator with private
  `done=false`; first `next()` sets it true and returns `element`, subsequent
  calls return `finished`. This is a concrete state/laziness driver, but closure
  includes outer capture/object expression, Element|Finished and the **whole**
  Singleton → Sequence → Sequential/List and Iterable hierarchy. Other members
  require tuples, equality/hash, optional/intersection results, generic callable
  methods and assertions. Neither a named Counter nor a named generic Cell
  executes that original anonymous iterator or closes Singleton.

The pinned execution specification (`typechecker/en/modules/execution.xml`,
body execution around line 235, initialization around 428, and scope lifetime
around 475) requires lexical execution and persistent per-instance values.
Retaining every private value as a field is a permissible simple representation;
the specification permits discarding values unobservable after initialization.
Imported `SpecificationVisitor.checkReference` rejects forward/indefinite/default
member access; `SelfReferenceVisitor` rejects initializer self escape and inherited
member use. Keep these semantic checks, rather than expose Java zero/null defaults.
Top-level initialization at line 570 has distinct first-access/cycle behavior:
it is not ordinary instance construction and is excluded from A.

### B: callable/control prerequisites

- `not.ceylon:14`: original `not<in Value>(Boolean(Value) p)(Value val) => !p(val)`.
  Its small body needs capture of p, two parameter lists, a contravariant type
  parameter, invocation of a callable and a Boolean result. A required-arity
  scalar lambda is a useful precursor but does not admit this unchanged function.
  Whole source also contains tagged/since annotations and library identity.
- `compose.ceylon:25`: `flatten((Args args) => x(y(*args)))` needs X/Y/Args,
  `Args satisfies Anything[]`, a tuple argument, spread, capture and native
  `flatten` (`flatten.ceylon` has a native signature, not a Ceylon body).
  Follow Callable → Sequential/Tuple and the native implementation convention;
  private callback classes do not close that graph.
- `Iterable.ceylon:370` each uses protocol `for` plus a callable parameter;
  map at line 406 introduces a generic member, retained callable and lazy
  comprehension. `Singleton.map/fold/count` are shorter bodies with the same
  function-parameter obstacle plus their class's full closure. General control
  includes genuine Finished discrimination and nullable elements, not null-as-end.

Native link is materially different: `language/runtime/ceylon/language/Callable.java`
has fixed and variadic `$call$` entry points and Sequential parameters;
`.../java/language/AbstractCallable.java` stores return/argument TypeDescriptors
and uses Sequential/empty_. TypeDescriptor's conversion paths call Metamodel,
whose static initialization prepares RuntimeModuleManager/RuntimeModelLoader.
This is a static dependency/call-path trace, not a claim every descriptor
construction immediately initializes the whole metamodel. Mutable captures can
eventually share private cells without importing legacy helpers; native consumers
need a real matched convention, not fake Callable/descriptor classes.

### C: remaining generic prerequisites

- `Entry.ceylon:23`: covariant Key/Item, Object superclass and Key bound; constructor
  parameters are declared as body properties. `pair` builds `[key,item]` (Tuple),
  `coalesced` narrows an optional item, `equals` uses `is Entry<Object,Anything>`,
  hash/string invoke Object/stringify. M13 preserves identity for a synthetic
  Box, but cannot supply these bounds, carriers, reified tests, superclass,
  annotations/serialization or constructor declaration form. A won't supply
  them either. Covariant class admission alone would remove just one blocker.
- `impl/bases.ceylon`: BaseIterator satisfies Iterator<Element>; BaseIterable
  constrains Absent to Null; BaseList/BaseSequence/BaseMap/BaseSet lead to
  SearchableList/Sequence/Map/Set and Object. Empty bodies still carry abstract
  superclass, protocol, constraint and native-consumer obligations. M11's disjoint
  single-parent source-interface graph and M13's erased results are prerequisites,
  not those complete graphs or their helper ABI.
- `Singleton.map<Result>` also motivates generic members, but immediately needs
  Callable<Result,...>, construction with a new actual type and the full Sequence
  closure. Scalar generic arguments would require a deliberate boxing/equality/
  null/reification design; Java Long is not a Ceylon Integer implementation.

### D: early library integration

- `functions.ceylon:14` identity's body is already the generic transport shape
  M13 runs. Its contract still permits Anything/null/scalar arguments, and the
  same unchanged file contains `noop(Anything* arguments)`. Whole-file source
  linking therefore encounters sequenced arguments and real Anything/sequence
  representations, as well as annotations and reserved language-package binding.
  Extracting/renaming identity or treating noop as a magic no-op would not prove
  unchanged whole-file execution. A future trusted source-link mode could begin
  before the full native runtime, provided it records exact omissions and proves
  every admitted body and reachable implementation.
- `language/runtime/ceylon/language/String.java` calls generated List/SearchableList
  implementations and constructs AbstractCallable/iterable helpers. Its class
  descriptor reaches TypeDescriptor, whose model-conversion paths reach Metamodel.
  The measured generated/native cycle and parked String proposal remain unresolved.
  Neither removing metadata nor declaring marker protocol classes closes it.

All candidates depend on parsing/model analysis already provided by Fenix. Library
annotations/types may be semantic dependencies without being runtime calls; private
application probes use those bootstrap declarations without claiming to emit them.
Iterable/Iterator/Finished and callable/tuple bodies are execution dependencies.
Native descriptors, metadata and helpers become linkage/runtime obligations at
R4. CMR/JBoss/old compiler/Ant/repository fallback are legacy infrastructure to
replace, not compiler features to copy transitively. R5's reflection, process,
resources, services and serialization behavior remains beyond a first source slice.

## Measured graph versus complete reuse

The new read-only traversal of the existing backend-neutral semantic graph finds:

| Starting file | Direct file targets | Reachable files including self | Its SCC size |
| --- | ---: | ---: | ---: |
| ChainedIterator | 6 | 150 | 150 |
| CycledIterator | 7 | 150 | 150 |
| Singleton | 15 | 150 | 150 |
| Entry | 9 | 150 | 150 |
| not | 3 | 150 | 150 |
| compose | 4 | 151 | 1 |
| functions | 3 | 150 | 150 |

These are newly computed reachability results over **historical** frontend edges,
including annotations and type references; the semantic graph was not regenerated.
They are not required JVM class counts, proof of a minimal execution slice, or a
reason to implement every semantic neighbor simultaneously. The separate curated
build graph is likewise a group overapproximation. Before claiming an original
closure, measure selected native/generated class and resource dependencies,
admitted bodies, source selection and actual executed paths afresh. No candidate
in this investigation has that proof; newly demonstrated original closures: **0**.

## Current implementation seams

- `jvm/.../ScalarLowering.java`: original syntax already permits initializer
  expression/statement AST forms and AssignOp, so A mostly changes typed admission.
  `objectType` currently demands shared immutable required constructor properties;
  State's field/getter/parameter relationship is one-to-one. It rejects executable
  class statements, eager body attributes and variable properties. Statement
  assignment only accepts declarations tracked as mutable locals. `stateScalar`
  already has non-null Integer/Boolean/String/source reference/opaque T carriers.
  Preserve `validateApplication`, substituted signature checks and the P2 rejection
  of ERASED/source-reference values at scalar-only operations.
- `ScalarIr.State` stores only field+getter; ObjectType has no initializer block
  or separate constructor parameters. It needs explicit storage mutability,
  owner-bound reads/writes and ordered constructor operations. Keep identity-based
  declaration binding and logical applied-type checks; do not infer field identity
  from names or physical Object carriers.
- `JavaEmitter.emit`: all current fields are final and assigned directly from
  constructor arguments. Add explicit constructor-region execution, preserving
  stored reads versus computed virtual getters. No per-type specialization,
  callable classes, global initialization holder or runtime box is needed for A.
- `ExpressionRegions.lower`: currently traverses functions, state getters and
  members only. New initializer statements must use the same region lowering;
  writes need sequencing too. Earlier reads must be snapshotted before a later
  region mutates state. Preserve M12's single traversal of logical operands.
- `CeylonJvmCompiler.compile`: complete original-syntax/check/lower barrier before
  emitter, collision inventory, dependency recheck, isolated javac, staged
  nonreplacing publication. Keep constructor operations behind that barrier.
- `typechecker/.../semantic/CeylonTypechecker.validatePackageName` rejects ordinary
  `ceylon.language` inputs; `LanguageBootstrap` is a semantic declaration input,
  not a trusted executable library linkage seam. No bypass is proposed for A.

## New probes and evidence limits

The candidate parses and independently typechecks; its original syntax is already
admitted. Current CLI rejects at `impl/Cell.ceylon:8:22` (private parameter), exit
1, empty stdout and no output/staging. Individual probes expose further blockers:
eager attributes, member mutation and constructor statements. Closure syntax fails
before the compiler checker; independent checking succeeds. Generic member/scalar
actual probes fail typed admission. Forward access and initializer self escape
fail semantic checking with original located diagnostics. The unused generic-print
probe retains the M13 P2 rejection. All 16 batches (including the two checkpoint
fixtures) reject in both input orders,
each mixed with a valid unused declaration, with fail-fast emitter/publication hooks.
Reversing argv alone does not establish traversal permutation: sources are sorted.

The unchanged M13 canonical application executes through current Fenix with its
12-line oracle in both class-directory and JAR forms; jdeps reports java.base.
This is actual baseline Fenix execution, **not M14 execution**. No new handwritten
Java prototype was created or executed. M14's 26-line oracle is derived from source
semantics, not observed generated behavior. Older M13 prototypes remain historical
and are not recounted as results here. Offline staging was up-to-date, not a clean
regeneration or fresh compiler-test run. Full regression/isolation gates belong
to an approved implementation; see the proposed handoff.
