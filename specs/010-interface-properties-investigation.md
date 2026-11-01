# M10 investigation: inherited computed interface properties

Status: **INVESTIGATION COMPLETE; SPEC 010 APPROVED FOR IMPLEMENTATION**, 2026-11-01.
Read [spec 010](010-interface-properties.md) for the approved contract and
[history](../docs/history/milestone-10-interface-properties.md) for exact commands,
counts, failures and limits. Implementation has not started. The user approved
the proposal after this investigation; see history §10.2. Pending-approval
statements below preserve the investigation's pre-approval state.

## 1. Baseline and source-inspection facts

Fenix HEAD is `c411873564fb30c3af12a486ee7935a7983daa4d`, with an initially
clean working tree. M1–M9 are closed. Legacy reference HEAD is pinned at
`060c4faecbcf0f334565832354683b4bb1d31e2c`; its existing untracked
PROJECT_OVERVIEW.md was read and preserved. Investigation inputs are synthetic,
separate from production tests. Only specification/experiment/history files and
PLAN change. No imported source, dependency, runtime source or build change.

The following are **source-inspection findings**, not new runtime results.
Paths under typechecker/jvm are in Fenix; original library paths are in the pinned
sibling reference checkout. The runner compares seven inspected legacy files
with their pinned Git blobs, recording both SHA-256 hashes and explicit CRLF
normalization. It does not compile or import them.

### Frontend identity and legality

- `DeclarationVisitor.java:1467–1520` creates a Value for an AttributeDeclaration.
  A LazySpecifierExpression sets transient=true and implemented=true. A formal
  without specification is not transient/implemented. Nonformal interface
  properties require a specification; a formal property cannot have one.
  Block getters are separate AttributeGetterDefinition nodes, also transient.
- `DeclarationVisitor.java:2649–2680` sets actual/default/formal flags and rejects
  formal+default. Its import visitor around line 2885 records modifier aliases
  in Unit.getModifiers(); `tree/TreeUtil.java:47–75` uses that mapping during
  early annotation recognition. After resolution, backend annotation admission
  in `ScalarLowering.annotations()` compares the language declaration objects,
  so alias spelling must not become a separate backend feature gate.
- `RefinementVisitor.java:800–847` assigns self or frontend root refinement
  identity. `checkRefiningMember()` at 1041–1113 requires actual, rejects refining
  a non-default/non-formal implementation, and checks member categories and
  mutability. Type checking at 1159 onward permits assignable/covariant immutable
  property refinements; variable members require exact types. Thus frontend
  success alone does **not** establish the proposed exact backend signature.
  `checkNonMember()` at 1653–1668 also rejects unshared actual/formal/default
  declarations. These flags are member modifiers, not permission for private or
  top-level overridable properties.
- `ControlFlowVisitor.java:411` rejects interface initializer/state statements.
  Shared non-default computed properties are legal implementations but cannot
  be refined by a class. Existing frontend analysis also owns missing formal
  implementations, visibility, immutable assignment and unrelated-member conflicts.

### Existing backend seams

| Current code | Consequence for the smallest coherent change |
| --- | --- |
| `ScalarIr.Function`, BodyKind, implementation vs binding | Already represents abstract/implemented/overridable bodies with independent implementation and dispatch identities. A getter can reuse a zero-parameter Function; no new IR node is justified |
| `ScalarLowering.lower():150–172` | Registers all members and refinement roots before bodies. Preserve this order independence and identity grouping |
| `self()`, `receiver()`, `property():629–643` | Lexical owner determines this type; a property read becomes a memberCall with receiver as first operand. No read caching or class specialization exists |
| `stateScalar()`, `signatureCompatible():665–690` | Restrict properties to Integer/Boolean/String and compare physical kinds for actual/inherited signatures. Preserve these guards; do not widen scalar() globally |
| `objectType():746–760` | Getter annotations currently exclude default. All nonformal interface properties are then rejected. Class lazy getter lowering already creates a return with IMPLEMENTED. Extend this local admission/body-kind choice; leave body/state/hierarchy gates explicit |
| `JavaEmitter.function():54–62`, expression memberCall | Already emits public default for nonabstract interface functions and a normal virtual receiver call. No new emitter branch/binary is expected, subject to production verification |
| `CeylonJvmCompiler.compile()` | Checks whole-batch diagnostics before emitter, inventories nested binaries, isolates javac inputs and stages/publishes only admitted batches. Preserve this unchanged pipeline |

Current source maps associate generated declarations/statements with source
locations; they are not a new expression-level runtime stack remapper. Getter
returns should use their interface source, while reading statements retain the
caller's source. Existing InterfaceImplementationCompilerTest and
ReferenceObjectCompilerTest cover receiver identity, aliases, exact signatures,
effects, rejection hooks, name isolation and publication. Those suites were
inspected; their old successful execution is M9 evidence, not rerun M10 evidence.
Some existing negative computed-property cases will need explicit replacement
with production positives after approval, while block/reference/nullable cases stay.

### Original library demand, not executable closures

| Pinned source | Useful pattern | Complete-source blockers beyond this proposal |
| --- | --- | --- |
| `language/src/ceylon/language/Collection.ceylon:35–49` | `empty => size==0` is an actual default getter; lines 76–78 read empty from another getter | Generic Collection satisfies Iterable; size/empty are inherited, not directly declared formal slots. Real remaining bodies include iteration, clone, conditional expressions, formatting, permutations/combinations, tuples/callables/arrays/object expressions. Dropping them or moving empty into a new interface is not unchanged Collection execution |
| `Iterable.ceylon:169–197` | Default Boolean empty and Integer size demonstrate recomputation on reads | Generic hierarchy and nullable element protocol; empty calls iterator().next() with Finished type test, size calls count with a closure. Complete Iterable has a large iterable/runtime closure |
| `Enumerable.ceylon:62–79`, `Ordinal.ceylon:52–59` | successor/predecessor default getters invoke a formal method, refining formal getters | Self/recursive generic constraints, parent edge, substituted reference result and broader Enumerable members. These establish future bridge/reference-getter demand, not a prerequisite for direct scalar getters |
| `Resource.ceylon:54–78` | Non-generic default name getter illustrates useful computed String behavior | It is a block getter using Character search/slicing and optional Integer; full source includes metamodel import, defaulted textContent and Object.string/className. Non-generic does not mean a closed executable source set |

No representative original declaration has a demonstrated complete unchanged
executable closure here. No claim of exhaustive impossibility across the library
is made. All inspected `.ceylon` implementations remain untouched; no library API
is narrowed. M10 would advance one prerequisite in R2, not finish R2's initialization,
generic/bridge or library-mode declaration comparison work. The final source
preservation and 100% language/library compatibility goals remain intact. See the
broader [library-reuse roadmap](language-library-reuse-report.md) for R2–R5.

## 2. Executed probe findings

The [runner and fixtures](experiments/010-interface-properties/README.md) use the
real frontend and copied M9 compiler JARs. PropertyProbe asserts backend rejection
with fail-fast emission/publication hooks; its output logs model identities and
lazy/formal flags. IDs are per-check IdentityHashMap IDs, not name equality.
Successful probe exit 0 means its **expected rejection** was verified.
The corrected full run passed 95 logged commands and seven pinned-blob comparisons:
52 API rejection checks and 26 CLI rejections. Exact evidence and the earlier
harness-only CLI-option correction are preserved in the linked history.

| Probe group | Observed result |
| --- | --- |
| Four-file candidate, forward/reverse operands | Frontend accepts; this has api::Sized type. Zero's inherited empty/caption/doubled are the same declaration objects as the interface roots. Special's actuals are distinct and refine those roots. The unrelated other::Sized.empty remains distinct. Aliased annotations resolve to ceylon.language declarations |
| formal/default/non-default, constant, constructor override, computed override, disjoint interfaces | Frontend accepts. Formal has no body; lazy default/non-default have transient+implemented flags; constructor actual is nontransient yet refines the default getter. Current backend rejects these batches due to new interface bodies |
| block, nullable, reference, covariant, hierarchy, diamond, private helper, mutable formal, unused overridden tuple body | Frontend accepts these neighbors; backend rejects. Block/tuple shapes hit original-syntax admission; other exclusions retain typed admission. Covariant reference property is not a frontend error |
| non-default override (ordinary and aliased annotations), missing actual/formal, wrong type, formal body, formal+default, bodyless default, stored interface state, unrelated defaults with/without actual, immutable assignment | Frontend semantic errors and no emission/publication. Stored interface `=` reports “statement or initializer may not occur directly in interface body” |
| Declaration/use/mixed batches for constant, block, nullable, reference and hierarchy | Located backend rejection, including callers before/after declarations and both operand orders; unused function/read does not evade whole-batch admission |

Candidate CLI diagnostics show two current gates precisely: default getters report
unsupported annotation at `api/Sized.ceylon:5:12`, `6:12`, `7:12`; non-default
bodies report unsupported interface property body at `8:5`, `11:5` and
`other/Sized.ceylon:1:26`. No internal failure or partial artifact is accepted.

The handwritten DefaultGetterPrototype is deliberately independent of Fenix
lowering. It tests ordinary Java virtual defaults with exact long/boolean/String
getters, class overrides, actual-object identity, repeated reads and failure
ordering. Directory and JAR JVMs matched the 29-line oracle; four throwing JVMs
each printed only FAIL and exited 1 with the expected exception. The frontend
accepted all four corresponding Ceylon throwing variants with an explicit local
utility; the current backend rejected them. The Java control does not
establish Fenix code generation, source mapping, name isolation or original-library
execution. Future production acceptance is separately specified in spec 010.

## 3. Recommendation, alternatives and unresolved questions

Recommend exactly the direct scalar expression-getter boundary in spec 010.
Reuse M9's Java-default representation and existing Function/memberCall operations.
The key change is coherent attribute admission plus correct BodyKind, with
production regressions proving dispatch and per-read semantics. Do not simply
remove the current rejection without preserving formal, type, annotation, state
and whole-batch checks.

Helpers plus forwarders remain a possible future native-library convention; they
would add forwarding selection, identities, maps and possibly binaries now.
Copying bodies into classes would multiply lowering/maps and risk receiver
specialization without enabling a complete library closure. Neither is needed
for the proposed acceptance. Java defaults naturally extend M9, but Java's more
permissive override rules must not replace Ceylon frontend legality.

**No scope-expanding prerequisite was found.** Pending material approval is the
bounded scope and continued private Java-default representation, accepting compiler
progress without an original-library closure claim. Deferred questions remain
interface effective implementation selection/diamonds, generic getter bridges,
block/reference/nullable getters, initialization and the matched native/library
ABI. They are not silently included by this recommendation.

Limits: Windows/JDK 25 only; no production modification, complete regression/clean
build rerun, legacy compiler/runtime build or OS-enforced filesystem/network audit.
Build/compiler source searches and copied-distribution probe inputs establish
no configured sibling dependency; explicit Git provenance reads are the only
intentional sibling inputs to this investigation runner.
