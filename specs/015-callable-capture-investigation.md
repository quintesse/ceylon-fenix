# After M14: comparison of the next bounded execution milestones

2026-11-13. **Historical planning investigation.** The recommendation was
subsequently accepted for implementation; see
[authorization §15.2](../docs/history/milestone-15-callable-capture.md#152-user-acceptance-and-implementor-handoff-2026-11-13).
Pending-approval statements below describe the investigation stage.
Production baseline: `7a42961` (M14 independently reviewed and closed).
See the [proposed contract](015-callable-capture.md) and
[dated measurements](../docs/history/milestone-15-callable-capture.md).
No production/library source, build policy or dependency changes were made.

## 1. Baseline and remaining work

Read AGENTS and PLAN first, spec 014, M14 history including §§14.4–14.5, the M14
investigation, the library-reuse report and linked M13 contract/probe material.
Inspected the actual current backend and the sibling architectural map. Initial
worktree/index were clean. M14's review and 267-test/full acceptance evidence are
historical review results, not tests repeated by this investigation.

| Roadmap portion | What closed milestones establish | What remains relevant |
| --- | --- | --- |
| R2(a) | Bounded default interface methods/getters/chains and M14 ordered initialization/private state | Broader inheritance/property families and constructor forms; no original iterator closure |
| R2(b) | M13 invariant reference classes, producer variance, opaque T transport and result bridges | Covariant/contravariant classes, generic members, useful bounds, parameter bridges, scalar boxing and reification |
| R2(c) | No general singleton/top-level initialization | Object expressions/declarations, first-access cycles/failure/lifetime; relevant to finished and emptyIterator |
| R3(a) | M12 bounded lazy scalar/text regions, with independently verified traversal fix | Reference/callable results and generalized conditions remain excluded |
| R3(b) | No executable callable values/capture | Required calls/capture first; mutable lexical cells, defaults, multiple lists, variadics remain independent expansions |
| R3(c–d) | Bounded String? narrowing and literal Integer loops only | General unions/Finished/is, nullable elements, tuple/sequence values, protocol loops/comprehensions, exceptions/assertions/switch |
| R4 | Source declaration bootstrap and prior dependency investigations | Trusted source selection/linking, native JVM semantic inputs, matched compiler/runtime ABI, real mixed-source generation and closed standard-javac build |
| R5 | No complete runtime behavior established | Metamodel, process/context, resources/services and serialization behavior; explicit local input policy throughout |

The library report's October missing-feature table is historical: objects,
bounded interface dispatch, generic reference transport and private state now
execute. Its static/semantic dependency graphs still inform investigation, but
do not measure today's complete emitted class closure.

## 2. Candidate comparison and recommendation

Costs are relative engineering judgments grounded in the missing seams below,
not calendar estimates. No candidate offers an established cheap complete runtime.

| Candidate | Dependencies and usefulness now | Complexity / principal risks | Original implementation closure enabled or still blocked |
| --- | --- | --- | --- |
| **A. Closed required-arity callables + immutable capture (recommend)** | M12 regions sequence callee/arguments; M13 supplies concrete reference transport; M14 objects provide live state without lexical cells. Useful returned callbacks, predicates, bound virtual methods and higher-order user functions | Medium–large but bounded. New logical signatures, site classes, lexical capture, nested return scopes and output inventory. Exact signatures avoid variance bridges; no T/scalar boxing or native library ABI | Removes capture/indirect-call blockers in `not` and `compose`, and callback shapes in Iterable. **Zero complete original closures**: generic/multiple lists/library binding still block not; tuple/spread/native flatten additionally block compose |
| B1. Finite source-reference unions + nominal narrowing | M13 erasure could carry a closed union as Object with checked instanceof narrowing; M14 can retain state. Useful result alternatives and user-defined stream-like protocols | Medium for non-null concrete source alternatives. Must distinguish physical Object from opaque T, preserve single-evaluation narrowing and sound joins. This does not supply real Finished or nullable/generic element unions | Removes one predicate/carrier blocker in both iterators, but their T unions, actual Finished, generic class variance, iterable/library identities and whole bodies remain. **Zero complete closures** |
| B2. Genuine Finished plus generic iterator prerequisite | Needs union results T\|Finished, positive/negative is narrowing and Boolean is expressions; Finished abstract sealed class/object, singleton initialization, Iterator identity and trusted library emission or an explicitly designed compiler representation | Large if coherent. Null is a legal element and cannot be exhaustion. Nominal `is Finished` itself need not reify T, but overlap/narrowing, nullable/scalar elements and generic union actuals must be represented soundly. Combining library singleton/trust policy with unions expands architectural scope | Directly closer to CycledIterator/ChainedIterator next bodies. Still needs Empty/Iterable and string members, Cycled postfix increment, Chained class covariance/union actuals; **no measured complete closure yet** |
| C. Broader generics | Covariant classes alone could reuse erasure; generic members/bounds support collection APIs and later generic callbacks | Small–medium for variance alone, large for coherent bounded members/bridges, larger with scalar boxing/reification. Avoid treating Object carrier as semantic Object/Anything and reintroducing M13 P2 bypass | ChainedIterator covariance is only one blocker. Entry needs bounds/tuple/optional/intersection/equals/hash/serialization too. Generic `not` needs callable/multiple-list work. **Zero complete closures from variance alone** |
| D. First unchanged source-library slice / mixed native integration | Requires trusted package/source selection, annotations/native selection, ABI and complete executable bodies. Could precede every R3 feature if a genuine small closed slice is measured | Large / uncertain. Existing declaration bootstrap is not execution linkage; identity/noop share a file and native calls reach generated classes/descriptors. Main risk is claiming a sliced method or fake protocol as a whole implementation | Could eventually demonstrate first actual original closure, unlike A–C. None of the four requested drivers is presently closed. `functions.ceylon` still needs Anything/scalar/null/variadic sequences; native String remains an unclosed cycle and its proposal is parked |

A now supplies the best ratio of useful body execution to new architectural
commitments. Its named closures with final captures also preserve room for later
mutable-cell and native calling conventions. B1 is a credible alternative if
sum-type applications become the priority, but should be named finite union
support, not iterator support. B2 is more directly iterator-oriented yet bundles
several unapproved policies. C's small variance-only option would reduce a
signature blocker without executing the essential transitions/callbacks. D should
be revisited with an exact source/emitted/native closure manifest, not attempted
by bypassing reserved language-package checks.

Adding mutable capture to A would buy counter closures but introduce cells shared
between local reads/writes and multiple escaping closures. That is not necessary
to execute stateful callbacks on existing M14 objects. Exact monomorphic callable
signatures are a deliberate temporary boundary; they do not change the native
Callable API or justify altering generic original algorithms to fit it.

## 3. Actual unchanged original bodies and dependencies

All L paths are in reference checkout `../ceylon-eclipse` at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. No compiler command consumes it.
The source-inspection tool reverified 26 pinned blobs/checkout contents modulo
checkout line endings. No original file was copied into this proposal.

### CycledIterator

`L/language/src/ceylon/language/CycledIterator.ceylon:10` is invariant in Element.
Its private inputs are `{Element*} iterable` and Integer times; fields are
`Iterator<Element> iter=emptyIterator` and `count=0`. `next` invokes iter.next,
returns the non-Finished result, or increments count and obtains a fresh iterator
until the repetition limit. It uses **negated is binding**, `count++`, union return
and a string template over iterable/times. The next invocation after the last
cycle must follow the genuine Iterator exhaustion contract.

M14 supplies the *shape* of private input retention, eager fields and repeated
private writes; it does not admit these library-typed fields. Remaining body edges:
Iterable<Element,Null> → Iterator<Element> → Element|Finished; `emptyIterator` →
Iterator<Nothing> and finished; runtime stringification. `Empty.ceylon:279` defines
the actual emptyIterator object, in the same file as Empty and empty. Its whole
file reaches Sequential/List and numerous generic/callable members. Finished is
an abstract enumerated class with an object extending it, not a Java null or a
new synthetic sentinel class. Substituting a stub empty iterator or changing
count++ to suit the backend would not demonstrate this unchanged body.

### ChainedIterator

`.../ChainedIterator.ceylon:15` declares **two covariant** class parameters and
retains first/second iterables. Its private iterator is typed
Iterator<Element|Other>, initially first.iterator; `more=true`. It snapshots
iter.next and evaluates `more && element is Finished`; only the first exhaustion
switches to second.iterator, clears more and invokes the second iterator. The
else branch returns the snapshot. Its string member reads both retained inputs.

M14 now implements the storage/order shape and M12 the short-circuit shape. It
still needs class covariance, unions as generic actuals and results, Boolean
type tests, real Finished and library Iterable/Iterator; its string member and
annotations cannot be discarded because only next is interesting. No callback
occurs directly in either iterator's next body, so A does not directly complete
their transition logic. Callables enter the broader Iterable implementation:
`Iterable.ceylon:370` each uses a callable plus protocol for; `:406` map uses a
generic callable member and comprehension. These are separate execution edges.

### not

`.../not.ceylon:14` is exactly the generic curried declaration
`Boolean not<in Value>(Boolean(Value) p)(Value val) => !p(val)` (with documentation,
tagged/since/shared annotations in the complete file). Calling the first list
must retain p; invoking the returned function executes !p(val). It needs no
mutable capture, iteration, eager object state or native flatten in that body.

This is the nearest of the four to A, but still needs function type-parameter
variance, generic callable signatures/transport, second-list lowering and trusted
unchanged source linkage. The full Value domain ultimately includes scalar/null
values, so M13's reference-only actual restriction is not the final library
contract. The synthetic `negate` fixture is explicitly a callback prerequisite;
it is not a renamed import counted as original reuse. Callable and tuple types
in the semantic model do not require implementing all tuple runtime operations
for a private fixed-arity application; native consumers are different.

### compose

`.../compose.ceylon:25` returns `flatten((Args args) => x(y(*args)))`, with
X/Y/Args, callable argument/result syntax and `Args satisfies Anything[]`.
Capture of x/y and ordered invocation is only the first layer. It needs bounded
generic signatures, tuple/sequence argument representation, spread, and the
native flatten implementation. `flatten.ceylon` declares the signature, not a
Ceylon implementation body.

`L/language/runtime/ceylon/language/flatten_.java:37` constructs a genuine
AbstractCallable and implements `$call$`/`$callvariadic$`; zero arguments pass
empty_, other calls construct Tuple values. `getElementType` uses TypeDescriptor
and Metamodel.getTypeDescriptor/getIteratedTypeDescriptor. Callable.java exposes
fixed and variadic Object/Sequential entry points. AbstractCallable retains return
and argument descriptors and imports Sequential/empty_. TypeDescriptor conversion
methods call Metamodel; Metamodel initialization prepares RuntimeModuleManager/
RuntimeModelLoader. This is a static edge trace, **not** an assertion that every
descriptor allocation immediately initializes the metamodel.

Thus A's private primitive/reference signatures cannot be passed to native
flatten unchanged. Real integration needs a matched convention, boxed values,
tuple/sequence/descriptor support and a measured closed class set. Importing the
old compiler fork, CMR or JBoss would not implement these missing language bodies.

### Broader generic and integration controls

Inspected `Entry.ceylon`: covariance, Key bound/Object superclass, split constructor
property declarations, tuple `pair`, optional/intersection `coalesced`, reified
Entry test, equality/hash/stringify and final/serializable annotations all matter.
One covariance flag does not close Entry. `functions.ceylon` includes both generic
identity and variadic `noop(Anything*)`; identity's short transport body is not a
complete unchanged-file closure with the current carriers. `impl/bases.ceylon`,
Singleton and Sequence/List traces from the pinned M14 investigation still apply;
M14 alone did not admit their abstract/object/protocol/generic/native families.

The re-run read-only traversal over the **historical** semantic graph finds
CycledIterator, ChainedIterator and not each reach 150 files (each in the 150-file
SCC); compose reaches 151 and is itself a singleton SCC. These annotation/type/body
file edges are not minimal runtime class sets, freshly checked JVM bodies, or a
proof that all 150 must be emitted for any source-only slice. No newly demonstrated
complete original-library closure exists in this investigation or in M14.

Dependency roles: parser/AST already represent the forms; the source bootstrap
supplies semantic library declarations. Executable bodies, singleton identity,
capture and primitive/reference conversions are compiler/runtime responsibilities.
Callable/Sequential/Tuple/flatten and descriptors are genuine native link edges
when chosen. Repository acquisition, JBoss, Ant and the compiler fork are obsolete
integration edges to avoid, not transitive compiler features to import.

For a later native integration milestone, report native adaptations separately
from Ceylon changes. The prior report's JDK annotation/template modernization
and model-loading infrastructure replacements are potential native/build seams,
not authority to rewrite algorithms or narrow public APIs. Preserve pinned
`.ceylon` bytes and real bodies; retain native headers, original packages,
licenses/notice and an adaptation-by-adaptation provenance record. No such
adaptation is selected or implemented by this callable proposal.

## 4. Current Fenix seams and risks

| Inspected source | Evidence / proposed intervention |
| --- | --- |
| `jvm/.../ScalarLowering.java:17–77` | Positive syntax allowlist excludes FunctionType/FunctionArgument, UnionType/IsCondition and object definitions. Original syntax gate precedes production checking. Admit callable syntax only with a full typed barrier |
| `ScalarLowering.scalar`, `validateGenericArgument`, `validateTypeParameters` | Types are scalar/source-reference/opaque ERASED. No Callable kind; generic actuals and covariance guards are real. Closed callable types must be logical structures, not another unchecked ERASED value |
| `ScalarLowering.function`, `call`, `property` | One list; no generic members; direct call categories only; callable member references explicitly reject. Indirect call cannot be routed through direct top-level declaration assumptions. Maintain substituted virtual slot/result adaptation |
| `ScalarLowering` owner/functionResult/loops/storage | Mutable lowering context must be nested/restored per lambda; this/return/loop targets must not bind to the enclosing Java helper or source loop. Storage maps identify M14 fields separately from locals; capture analysis must preserve that distinction |
| `ScalarIr` | No callable/signature/closure IR. Its existing `Capture` record is a condition snapshot, **not lexical closure capture**. New capture representation must not conflate them |
| `ExpressionRegions.region/lower` | Currently traverses functions, source members/getters and initializers. Lower new bodies once; keep the M12 logical-chain fix and earlier-operand snapshot when later operands have regions |
| `JavaEmitter.emit/type` | Current private nested source classes/default interfaces and direct constructor statements. Add explicit signature/site classes and final captures with source maps; no arbitrary source spellings should reach generated names |
| `CeylonJvmCompiler.compile:57–105` | Original-syntax/check/lower barriers before emitter; currently inventories Program and source object binaries only. Expand that inventory before helper emission, keep dependency recheck/isolation and one staged publication |
| `CeylonTypechecker.validatePackageName:151`, LanguageBootstrap | Reserved ceylon.language rejected for ordinary input; bootstrap is declarations, not emitted library linkage. A needs no relaxation |

The execution specification's `sequentialexecutionandclosure` and
`anonymousfunctionevaluation` sections require retaining containing frames/instances
beyond maker return. Final copied immutable values/references are sufficient for
this boundary; copying a mutable local's current value would be wrong, hence its
explicit exclusion. Imported SpecificationVisitor and SelfReferenceVisitor already
walk FunctionArgument and enforce capture/initialization rules; do not weaken them.

## 5. New evidence and limits

21 synthetic cases parse. Independent semantic checking succeeds for 19, including
the complete canonical program, mutable capture, generic capture, curried-not shape,
reference union and Finished protocol. Wrong arity and forward capture fail with
original semantic locations. This demonstrates frontend behavior only.

All 42 mixed API batches reject before emitter/publication, in both argv orders.
Seven cases pass the original syntax gate and reach the checker (14 batches);
the other 28 are syntax-admission rejections. Top-level/bound reference cases
expose typed rejection independently of FunctionArgument syntax. The candidate
CLI exits 1, with first located FunctionType rejection at app/run.ceylon:4:1,
empty stdout and absent output/staging. Whole-file/declaration/package permutations
are future implementation acceptance requirements, not claimed by argv reversal.

The separate handwritten Java probe compiles on JDK 25 and prints the specified
31-line oracle with final primitive/reference capture fields, virtual bound calls
and java.base-only dependencies. It does not validate Fenix capture analysis,
type admission, maps, name isolation or complete nested/variance behavior.

Actual Fenix execution is the **unchanged closed M14** canonical program: its
26-line oracle matches class-directory and executable-JAR runs, java.base only.
All compiler JARs/CLI/synthetic inputs are copied and hashed within Fenix build;
compiler argv contains no sibling path. Static inspected build/backend files
have no sibling dependency. This is not OS-enforced network/filesystem denial.
Offline staging was 14 up-to-date tasks, not fresh regeneration or a test rerun.

No library imports, edits, native adaptations, public API changes or complete
unchanged-library execution closures: **0 each**. The proposal is ready for a
scope/representation decision; implementation, independent review and closure
remain future work. The parked String proposal remains unchanged.
