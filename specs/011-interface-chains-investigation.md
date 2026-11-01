# M11 investigation: selecting the next compatibility increment

Status: **INVESTIGATION COMPLETE; SPEC 011 ACCEPTED FOR IMPLEMENTATION**.
2026-11-01. Baseline Fenix commit `8b7315b`; M1–M10 remain closed.
See [accepted spec 011](011-interface-chains.md), the
[reproducible probes](experiments/011-interface-chains/README.md) and
[dated command evidence](../docs/history/milestone-11-interface-chains.md).

The user accepted the recommendation on 2026-11-01; see history §11.2.
At the investigation baseline implementation had not started. Current results
live in [history §11.3](../docs/history/milestone-11-interface-chains.md#113-implementation-and-validation-2026-11-01).
Proposal and pending-approval wording below preserves the investigation's findings; it is superseded by that
acceptance and spec 011's current status, without changing the recorded evidence.

## 1. Recommendation and alternatives

Recommend **single-parent non-generic interface chains, exact implemented
interface refinements, and transitive source-reference upcasts**, extending the
existing private Java-default representation. Keep multiple class satisfaction
only where the ancestor chains are disjoint. This makes inheritance compose with
M8 objects, M9 methods and M10 computed getters without choosing generic boxing,
initialization or a library ABI. It is a small part of roadmap R2, not a new
claim that R2 is complete.

The milestone number did not determine this scope. The alternatives were compared
against actual frontend/backend restrictions and representative pinned sources:

| Option | Source-compatibility value and dependencies | Cost/tradeoff | Recommendation |
| --- | --- | --- | --- |
| **Single-parent chains + exact refinements** | Removes parent-edge and transitive-carrier barriers; supports the inheritance/refinement shape in Enumerable/Ordinal and Collection/Iterable once their other requirements exist | Small coherent extension of current slots/defaults; knowingly defers multiply inherited collection protocols | Next bounded increment; no complete original closure promised |
| Full non-generic interface DAG, passive/resolved diamonds and re-abstraction | Closer to List's multiple protocol parents; reduces another future graph increment | Must specify competing implementation selection, inherited formal/default interaction, explicit resolution and Java/Ceylon differences. Legal resolved diamonds and re-abstraction are demonstrated frontend cases, not just syntax | Strong alternative if broader graph progress is preferred; materially larger dispatch/rejection matrix |
| Reference-only generic Box/Holder dispatch (R2b) | High library exposure; type parameters occur throughout Enumerable, List, Singleton and impl bases | Current IR has only a Reference(binding), no type arguments/substitution; constructor/property storage is scalar-only. Need erased carriers, variance/constraints, bridge rules and a deliberate non-reified execution boundary, even without scalar boxing | Valuable next major foundation, but larger representation decision; does not itself run complete original collections |
| Block/reference/nullable getters | Reference getters are essential to Ordinal/Enumerable; Resource illustrates block String getters | Requires carrier and bridge decisions for reference/nullable refinements; block syntax and flow need admission. Resource.name also needs Character search, slicing, optional Integer; full Resource has default arguments and className/metamodel coupling | Useful separate increment; little complete-source closure gained by block getters alone |
| Class/object/top-level initialization (R2a/R2c) | Necessary for singleton objects, stateful iterators and many library implementations | New state lifetime, order, once-only/reentrancy and abrupt-completion rules; generic Singleton still requires sequence/runtime closure | Defer rather than bundle a new lifetime model with inheritance |
| R3 conditional/default expressions and closures | Needed by emptyOrSingleton, Singleton and collection algorithms; advances real bodies rather than declarations alone | emptyOrSingleton also returns tuple/empty values and uses generic intersections; closures need capture/callable conventions; no demonstrated cheap closed original slice here | Coherent alternative later, with its own representation proposal |
| Parked String predicates / R0 helper import | Short application wins or already measurable helper compilation | Does not unblock inherited generic library bodies; isolated String methods are extracted bodies, not an unchanged String implementation. Unconsumed helpers add packaging without execution progress | Keep parked/optional, not the organizing next step |

The narrow scope deliberately leaves diamonds out even when Java would implement
a passive diamond easily. Root-slot identity alone is insufficient to specify
the effective body across competing branches. Restricting each interface to one
parent and each class's branches to disjoint ancestry gives a precise first
contract, with exact dispatch/evaluation tests. It costs another later graph
increment; accepting the wider DAG alternative is the concrete scope tradeoff.

## 2. Sources and actual dependency trace

Read PLAN, the reuse report (especially R1–R5), spec 010 and M10 history including
independent review and closure. The initial worktree was clean. No existing work
was replaced. The sibling checkout was read only as reference material, including
PROJECT_OVERVIEW.md. The runner snapshots Git blobs from pinned upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c` under ignored build output, with SHA-256
values and the language license. A final audit compared all thirteen snapshots
with the reference checkout, matching after CRLF normalization. These snapshots preserve original bytes/headers;
no original source is added to the production build.

### Frontend and backend

The following source findings are distinct from the executed observations in §3.
Paths are relative to Fenix unless explicitly prefixed with `language/` (upstream).

| Source anchor | Finding and implementation consequence |
| --- | --- |
| `typechecker/.../semantic/CeylonTypechecker.java`, run/validateSources | Fresh parsing/bootstrap/model per check; original library supplies semantic declarations, not executable runtime. Inputs are sorted by sourceName; operand reversal does not itself change frontend traversal order |
| `analyzer/RefinementVisitor.java`, checkRefinement/checkRefiningMember | Sets refined root via getRefinedMember; preserves actual/default/formal legality and inherited signature checking. Non-default override is error 500; missing actual is 600. Reuse these rules; do not delegate Ceylon legality to javac |
| `model/.../TypeDeclaration.java`, getRefinedMember/getMember/getInheritedMembers | Root search prefers supertypes; member lookup can select a nearer implementation. Root slot and effective implementation are different concepts |
| `analyzer/TypeHierarchyVisitor.java` | Checks inherited-member conflicts, missing refinements and ambiguous inheritance. The proposal must preserve these diagnostics before backend admission |
| `ScalarLowering.java`, originalSyntax | SatisfiedTypes and existing member forms already pass syntax admission. AttributeGetterDefinition, TypeParameterList and tuple/sequence forms do not. New parent edges need no grammar migration |
| `ScalarLowering.lower/root/memberBinding` | Registers all source types/members, then connects actuals by frontend identity before lowering. Reuse invocation-owned roots; audit order independence and avoid merging implementation bodies |
| `ScalarLowering.objectType` around 699–703 | Rejects every interface satisfaction edge (`formalOwner`); only direct class satisfaction is currently executable. Add explicit validated graph limits, not merely remove this condition |
| `ScalarLowering.consume` around 402–415 | Only same reference or direct satisfied type converts. Candidate Leaf → Root exposes a real second blocker. Conversion must follow admitted ancestry transitively without opening all model subtypes |
| `function`, `objectType` annotation gates | Interface allowed modifiers omit actual; add implemented interface actuals after graph validation, retaining nonshared and re-abstraction rejection |
| `signatureCompatible/stateScalar` | Exact physical method kinds and non-null scalar getter kinds remain a separate admission requirement. Frontend covariance/optional refinement is more permissive than this milestone |
| `ScalarIr.ObjectType/Function` | Parent-reference list, body kind, implementation identity and virtual binding already exist. No generic/bridge IR or helper inventory is justified by the proposed scope |
| `JavaEmitter.emit/function/expression` | Always prints implements for nonempty parent list; interfaces need extends. Existing defaults and memberCall provide virtual dispatch. Keep source maps at implementation declarations and calling statements |
| `CeylonJvmCompiler.compile` | Original syntax → fresh semantic check → typed lowering → diagnostic barrier → collision/inventory checks → isolated JavaCompiler → staging/publication. Preserve the whole-batch barrier and input separation |

M10's independent review remains authoritative for its closed boundary; this
task does not reopen it. Existing M9/M10 production runners explicitly reject
simple hierarchy fixtures as well as diamonds. Only simple chains will become
positive execution cases; diamond and other neighboring negatives remain. The
historical investigation runners retain their baseline expectations.

### Pinned original library sources

| Original source / symbol | Required logic and closure beyond proposed M11 |
| --- | --- |
| `Enumerable.ceylon:62–95`, `Ordinal.ceylon:52–59` | Enumerable satisfies Ordinal; actual default successor/predecessor call neighbour. Parent-edge refinement is relevant, but these are generic reference getters, self case types and recursive constraints. offsetSign also calls Integer.sign, beyond arbitrary scalar runtime-member admission. Whole files include annotations/docs; no unchanged execution follows from the scalar analogue |
| `Collection.ceylon:36–78` | Generic Collection satisfies Iterable; actual default empty computes size==0. Need generic inherited slots plus Iterable's size/iteration; contains loops and equality, string formatting and later permutations/combinations need further runtime/control capabilities. Cannot copy just empty and call that unchanged Collection |
| `List.ceylon:65–125` and later bodies | Multiple parents Collection, Correspondence and Ranged; actual/formal refinements, nullable Element/Integer, default expressions; later iterator objects, nested classes, callbacks and equality/hash algorithms. Proposed chains remove only one graph prerequisite; List still needs the broader DAG and substantial R2–R4 closure |
| `impl/bases.ceylon` | Abstract generic classes extend Object and satisfy Iterable/Iterator/Map/SearchableList/Set/Sequence. Not concrete M8 classes. Generic bridge, abstract superclass and real native-consumer ABI work remain |
| `Singleton.ceylon` | Generic state, Object superclass and Sequence satisfaction; first/last reference getters, conditional/optional results, Empty and iterator object with mutable done, unions/Finished, type tests and stringify. Initialization or generic Box alone cannot compile this complete unchanged implementation |
| `emptyOrSingleton.ceylon` | Small real body, but generic Element&Object and `[]|[Element&Object]` result plus tuple/empty construction and conditional/exists expression. Requires R3/sequence representation, not just chain support |
| `Resource.ceylon:54–78` | Non-generic, but name is a block getter calling uri.lastOccurrence(Character) and slicing around optional Integer; textContent has a default argument; string uses className and the file imports metamodel Module. Broadening one getter kind does not close the file |
| `Usable`, `Obtainable`, `Destroyable` | Small hierarchy, but Usable has case types, destroy/release take Throwable?, annotations refer to exceptions, and resource use requires try lifetime semantics. These formal protocols are not a new implemented library algorithm closure |
| `language/runtime/ceylon/language/String.java` | Imports TypeDescriptor/BaseIterator and invokes generated interface helpers. Real native code depends on generated generic protocols and descriptors; private Java defaults do not satisfy its helper ABI. This is runtime coupling, not justification to import CMR/JBoss/the fork |

Dependency roles remain separate: grammar/AST support parses these forms; the
existing semantic bootstrap/checker resolves many declarations; the backend
must admit **every supplied declaration/body** before generating code; an
executable original library slice also needs its complete generated/native
class closure and agreed runtime convention. Historical reuse-report ANY-mode
semantic success is not evidence for complete native-JVM body checking. That
full-library experiment was not rerun here.

**Closure conclusion:** no complete unchanged original library implementation
closure is demonstrated or promised by this proposal. It establishes compiler
prerequisites with synthetic source acceptance. This is not an exhaustive proof
that no smaller library slice could ever exist. All original APIs/bodies remain
preserved, with zero new production imports/adaptations. The native/helper and
library packaging decisions remain open; no remote discovery or dependency
policy expansion is needed for the chain milestone.

## 3. Executed results: four boundaries kept separate

The full run passed 48 logged commands, including 29 API batches and six compiler
CLI rejections. Thirteen pinned blobs were snapshotted separately. The baseline
API probe installs fail-fast emitter/publication hooks. Probe exit 0 means
expected **rejection** succeeded, not that the Ceylon program ran.

| Experiment | Parser | Original JVM syntax gate | Direct semantic check | Production backend/execution |
| --- | --- | --- | --- | --- |
| Four-file candidate, both operand orders | Accept | Accept | Accept; root/nearest-member identity assertions pass | Reject UNSUPPORTED at api/Root.ceylon:12:1 and :18:1, plus transitive carrier error at app/run.ceylon:24:5; no emission |
| Empty chain, child implements formal getter/method | Accept | Accept | Accept | Parent-edge rejection; not executed |
| Re-abstraction, disjoint multiple parents, passive/resolved diamond, redundant ancestor | Accept | Accept | Accept | Parent-edge rejection; these are exclusions in proposed M11 too |
| Covariant reference and String?→String method refinement | Accept | Accept | Accept | Parent edge rejects first; present probes do not prove signature checks after widening the graph |
| Block getter, generic Holder-like interface, unsupported tuple body overridden in child | Accept | Reject | Accept when called separately | Compiler stops at original syntax; does not reach semantic check on that path |
| Reference getter, initializer, defaulted method | Accept | Accept | Accept | Typed backend rejects the current boundary |
| Competing refinements, non-default override/reopen, missing actual/formal, wrong type, cycle | Accept | Accept | Reject | Semantic diagnostics preserved, no emission |
| Same-file preceding/following use and separate unused declaration/use + valid entry | Accept | Accept | Accept | Both CLI and API reject cleanly; unused code cannot be pruned to make entry runnable |
| Unchanged M10 candidate copied into evidence directory | Not separately measured in this control | Passed inside compiler | Passed inside compiler | Actual production compilation/execution succeeds with M10's 29-line oracle |

All 29 baseline batches parsed. Twenty-six passed original-syntax admission;
22 direct semantic checks succeeded and seven correctly failed. Every batch
was rejected before emission/publication with zero artifact inventory and a
located diagnostic. Six CLI invocations exited 1 with empty stdout, no
destination/staging residue and no internal failure. The two candidate operand
orders yield the same meaningful identity observations; input sorting limits
the strength of that order evidence.

The candidate proves in the actual frontend that Child's actuals and Leaf's
caption refine Root's declarations; Leaf.weight inherits the Child declaration;
Special.caption also has Root.caption as its refined root; other::Root.caption
remains unrelated. It does **not** prove Fenix chain code generation.

The handwritten `ChainPrototype.java` uses Java interface extends/defaults.
Its class-directory and executable-JAR runs both matched the exact 25-line oracle;
an explicit Java reference comparison verified self identity. javap captured
inheritance/default method descriptors and virtual calls; jdeps reported java.base
only. No Fenix-generated chain Java, original library body, bridge algorithm or
exception-handling extension was used. This controls representation feasibility,
not Ceylon semantic conformance or production correctness. The prototype does
not enforce Ceylon non-default finality; that remains the frontend's obligation.

## 4. Confidence, limitations and approval

High confidence in the current dependency diagnosis and frontend chain behavior;
moderate confidence that the proposed IR/emitter extension is small. The baseline
parent gate masks later implementation paths, so passing frontend cases cannot
validate the future emitter/signature logic. The spec requires production
effects/failure, source-map, conflict, order and whole-batch tests before acceptance.
No new production suite or clean rebuild was run for this planning-only task;
incremental offline prepareCompiler and the narrow M10 execution control passed.

Sources/commands use copied JARs and local inputs. The build/production-source
search found no sibling checkout reference, and compiler commands contain no
sibling path; Git snapshot acquisition intentionally reads the reference checkout.
This is input/source evidence, not filesystem/network-denial tracing.

Approval needed before implementation: choose the narrow chain scope over the
broader DAG/generic alternatives; extend the private Java-default representation;
accept the prerequisite-only outcome with no newly closed original library
implementation. No original library API change is proposed. The exact oracle,
coverage matrix, runnable checkpoints and deferred questions are in spec 011.
No commit, milestone closure, production change or dependency change occurred.
