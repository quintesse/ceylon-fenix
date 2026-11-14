# After M15: choosing a bounded M16

2026-11-14. **Historical planning investigation; scope subsequently accepted.**
See [authorization §16.2](../docs/history/milestone-16-generic-callables.md#162-user-acceptance-and-implementor-handoff-2026-11-14).
Pending-approval statements below describe the investigation stage. Library edits,
new runtime policy, closure and commits remain unauthorized.
Read the [proposal](016-generic-callables.md), [probes](experiments/016-generic-callables/README.md)
and [dated evidence](../docs/history/milestone-16-generic-callables.md).

## 1. Baseline and recommendation

M1–M15 are closed. The language baseline is `975ae32`; the actual clean starting
checkout is `83d07d3`, after `a3c3101` (selectable M11 acceptance) and `83d07d3`
(profiling/process shards). Inspected the intervening diff: compiler changes add
phase instrumentation; they do not extend M15 admission or library linkage. The
new probes run the current staged compiler, not a checkout of `975ae32`.

Read AGENTS and PLAN first, spec 015, M15 history including §§15.3–15.5, its
investigation and the library-reuse report. Followed spec 013, the development
feedback guide, earlier boundary probes, upstream architectural map and the
language specification's multiple-parameter-list/execution rules. M15's historical
280-test and 339-command gates were inspected, not repeated as new M16 evidence.

**Recommend reference-only generic callable transport, immutable generic capture
and required curried top-level functions.** This makes reusable, separately applied
predicate combinators executable without a library/runtime input. It removes the
remaining core body operations in `not`, `and` and `or` for reference instantiations.
It deliberately does not claim to execute those files: trusted source binding,
annotation handling and their full scalar/nullable domain remain separate work.

This is the smallest coherent *generic combinator* step, not the smallest possible
patch. A currying-only step leaves the original generic predicate bodies blocked;
a variance-only step merely admits declarations; generic callback invocation alone
does not retain callbacks across the original second-list boundary. Each part has
a runnable checkpoint. No roadmap order or adjacency to M15 determines selection.

## 2. Alternatives with concrete tradeoffs

| Candidate | Useful execution and implementation cost | Original-library outcome / reason for disposition |
| --- | --- | --- |
| **A. Reference generic callbacks + required currying** | Reusable predicates, callback forwarding and retained generic references. Moderate new logical-type/adaptation work; M15 supplies invocation/capture and M12 sequencing. One erased body plus checked callable adapters avoids boxing/descriptors | Removes the direct body blockers of not/and/or for admitted references. Zero complete original closures without source binding. Recommended because its dependency boundary is understood and useful independently |
| A1. Callable variance or generic class covariance only | Useful assignments/producer classes; narrower changes than A, but contravariant callable input adapters must still be sound | Exact generic combinators do not need callable subtyping. Class covariance removes only one ChainedIterator blocker. Defer both; they do not execute its transition logic |
| B1. Finite non-null source-reference unions + `is` | Useful result alternatives; Object carrier and class tests are plausible without runtime imports. Must preserve joins, aliases, narrowing snapshots and distinct logical types | Zero original iterator closures. Neither generic T\|Finished nor the actual library singleton is a finite union of newly invented user classes. Credible alternative if sum-type applications take priority |
| B2. Genuine Finished/singleton and iterator prerequisite | More direct path to streams, but needs abstract enumerated classes, object identity/initialization, unions and trusted library declaration emission; generic nullable elements and overlap cannot be ignored | Finished.ceylon is small, yet compiling it does not close CycledIterator or ChainedIterator. Full stream slice reaches Iterable/Empty and their real bodies. Larger architectural boundary than A |
| C1. First unchanged source slice: not alone, then and/or | **Three full files, three executable bodies, zero explicit native body calls** in the inspected source; not alone is one file/body. A plus internal trusted selection of bootstrap units, annotation admission, identity binding and execution provenance. Could stay application-private with no runtime JAR | A viable follow-on, not ruled out by the historical 150-file semantic SCC. No emitted class closure has been measured. Reference-only execution would be a bounded-domain slice, not full library/API execution. Do not silently fold source-selection policy into A |
| C2. First mixed native slice (compose/flatten or iterator/String path) | Needs genuine Callable, tuple/sequence/empty, boxed carriers, descriptors and native/generated agreement. Existing helpers alone do not supply those bodies | Static class edges and prior failed mixed builds remain blocking; no new complete javac closure established. Much larger than C1. Keep String-predicate proposal parked |
| **D. Callable storage in existing instances** (additional candidate) | A small, useful extension: retain constructor callback in a field and invoke later. Existing M14 state/M15 callable carriers make this credible; formal getters and refinement would need separately bounded coverage | Actual loop body retains `nxt`, but also creates nested objects, implements Iterable, stores Element\|Finished and narrows it. Storage alone closes none of that. Prefer A for the nearer whole predicate algorithms; D remains a reasonable application-focused alternative |

Mutable lexical cells are another useful state expansion but not required by the
three predicate bodies. Their lifetime/aliasing semantics would be extra work
with no corresponding closure gain here. Generic bounds/operators (`plus`,
`smallest`, `largest`) are also less isolated: they require real Summable/Comparable
dispatch, reference conditional results and equality/Float behavior, not just
transport. Do not substitute scalar intrinsics for those generic implementations.

## 3. Verified upstream bodies and dependency roles

`L` denotes read-only `../ceylon-eclipse` at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The new inspector verifies **35 git
blobs**, all exactly equal to checkout bytes; 26 corresponding existing Fenix
bootstrap resources also match byte-for-byte. The sibling's sole reported
untracked file is PROJECT_OVERVIEW.md. No tracked library source changed.
See the [pinned manifest](experiments/016-generic-callables/source-manifest.json).

### Predicate slice: real bodies, not rewritten examples

| Whole pinned file in L/language/src/ceylon/language | Executable dependency trace | Declaration/annotation edges and remaining boundary |
| --- | --- | --- |
| `not.ceylon:14` | `Boolean not<in Value>(Boolean(Value) p)(Value val) => !p(val)`; retain p after first call, pass val, invoke once, negate Boolean | Callable tuple *type* metadata, Boolean and Value; documentation/tagged/since/shared annotations. Backend has no binding to this bootstrap body |
| `and.ceylon:14` | Retain p/q; `p(val) && q(val)`; second predicate must be skipped on false | Same signature/annotation families; no iteration, tuple values or native flatten in the body |
| `or.ceylon:14` | Retain p/q; `p(val) || q(val)`; second predicate must be skipped on true | Same boundaries; ordinary short-circuit lowering is already implemented |

These files are already preserved in the compiler's declaration bootstrap. That
is not source execution. `LanguageBootstrap.load` analyzes 200 resources in ANY
mode; `CeylonTypechecker.run` returns the user units, while their types reference
the fresh language model. `ScalarLowering.lower` inventories only supplied user
functions/types. Its annotations gate rejects documentation and argument-bearing
annotations. `validatePackageName` rejects ordinary ceylon.language inputs.
Calling real `not` passes independent semantic checking, but production rejects
the unresolved executable target before emission. No trusted-body route exists.

A future C1 proposal can use a narrow internal manifest of **complete unmodified
files**, keep reserved user input rejection, bind by fresh declaration identity,
and emit the real checked bodies under private application names. It need not
import the 150-file semantic SCC as runtime code: documentation/type edges are
not all executable calls. It must nevertheless classify every selected-file edge,
retain annotations/source bytes, define metadata omissions explicitly and report
the emitted helper/class closure. Source-linked reference-domain execution would
not implement scalar/null actuals, full Callable variance, reflection or a native
library ABI. Selecting that route requires its own concrete scope approval; it
is not implemented or counted in this investigation.

`functions.ceylon` is not a cheaper complete-file alternative: identity shares
the file with `noop(Anything*)`, requiring Anything and variadic sequence support.
Executing an extracted/renamed identity body would not count as the whole file.
`parseBoolean.ceylon` includes its internal helper: nullable Boolean, a condition
list, type test, switch and ParseException construction remain. `Comparison.ceylon`
contains three singleton objects and an abstract enumerated class with reference
getters; it is a real object-initialization alternative, not already closed by M14.

### Iterator and singleton route

`CycledIterator.ceylon:10` retains Iterable<Element,Null>/times, initializes
Iterator<Element> from **emptyIterator**, calls next, negatively narrows Finished,
increments count, reassigns iter from iterable.iterator, and implements string
with an iterable template. M14 supplies the state shape but not these types.
`ChainedIterator.ceylon:15` adds covariant class parameters, Iterator<Element|Other>,
an Element|Other|Finished result, Boolean `is Finished`, ordered iterator switching
and both iterable strings. M12 supplies short circuiting; M15 adds no direct next
body capability. Removing their string members or replacing count++ is not reuse
of their unchanged implementation.

`Iterator.ceylon` requires next to keep returning finished after exhaustion.
`Finished.ceylon` declares an abstract enumerated class plus the `finished` object
with a string refinement. It is not null: null is a legal stream element.
`Empty.ceylon` owns emptyIterator in the same full file as Empty/empty; it reaches
Sequential/List and extensive generic/callable operations. `Iterable.ceylon`
adds protocol loops (`each`) and generic callback/comprehension algorithms (`map`).
`Singleton`, `Sequence`, `List`, `Tuple` and `impl/bases` retain the broader
collection/protocol dependencies from the reuse report. No stub Iterator,
synthetic Finished or hand-built emptyIterator can prove this original closure.

`loop.ceylon` explains candidate D concretely: it uses `let (initial=first,nxt=next)`,
an anonymous Iterable, another anonymous Iterator, mutable `started` and
`Element|Finished current`, negative Finished narrowing and indirect `nxt(curr)`.
Generic callbacks are one dependency; callable fields alone are not the whole body.

### Native route

`compose.ceylon:25` has X/Y/Args, `Args satisfies Anything[]`, spread into y,
capture of x/y, and native flatten. `flatten_.java:37` constructs AbstractCallable;
its calls create Tuple or use empty_, and compute TypeDescriptor values through
Metamodel helpers. `Callable.java` has fixed/variadic Object/Sequential entry
points; `AbstractCallable` retains descriptors and uses Sequential/empty_. These
are **genuine runtime dependencies if that native implementation is selected**.
TypeDescriptor's conversion methods reach Metamodel; its initialization reaches
runtime model loading. This static trace does not claim every descriptor
construction initializes the metamodel.

M15's primitive/reference invocation interfaces cannot be passed directly to
those native consumers. A compiler/runtime convention and complete emitted/native
class set must agree. The previous report's 475-Java-file failed build is historical
evidence, not a fresh trial; this investigation does not present a new failure
count or pretend unresolved javac outputs form a usable runtime.

Parser/AST and source model support are compiler capabilities. Boxing, sentinel
identity, tuple values and callable protocols are semantic/runtime capabilities.
CMR, JBoss, .car acquisition, Ant, old bootclasspath and the forked javac are
obsolete infrastructure, not missing language semantics to copy transitively.
No runtime registration/resource policy or native adaptation is selected here.

## 4. Current compiler seams and proposed intervention

All anchors refer to current Fenix sources under
`jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/` unless otherwise qualified.

| Seam inspected | Required bounded change / risk |
| --- | --- |
| `ScalarLowering.originalSyntax`, `function` | Candidate already passes syntax admission. function currently requires one list. Derive first-list callable result and nested invocation-owned bodies; do not globally admit new syntax or let a curried member bypass exclusions |
| `scalar`, `closed`, `callable`, `validateGenericArgument`, `validateTypeParameters` | closed rejects ERASED; callable builds exact logical signatures; type actuals allow only source references/T. Preserve actual restriction, add explicit logical variable identities and checked substitution, allow top-level `in` parameters. Do not equate all T/U just because both erase to Object |
| `lambda`, `localRead`, Frame | Immutable capture calls closed, excluding T. Admit eligible opaque generic references/callbacks without permitting print/equality/type tests or mutable cells. Keep transitive capture and function/owner/loop context restoration |
| `call`, `consumeArguments`, `consume`, `adapt`, `reference` | Direct calls currently use declared final result/first list and adapt only ERASED→Reference. Adapt substituted callable parameters/results explicitly, including forwarding and recursive callable results; generic function references remain excluded |
| `ScalarIr.Logical`, Callable, Closure, Function | Preserve logical variable/substitution identity independently of physical Kind. Model adapter and curried-stage targets before emission; one generic implementation, not one body per actual |
| `ExpressionRegions.lower/region` | Lower inferred stages/adapters once. Evaluate callee before each list's arguments and retain earlier snapshots. No premature body execution or duplicated logical-chain traversal |
| `JavaEmitter.emit/type/expression` | Named final-field closures and private signature interfaces already exist. Add bounded typed forwarding adapters; primitive fixed leaves remain primitive. Do not introduce Object arrays, reflection, native Callable or descriptors |
| `CeylonJvmCompiler.compile` | Inventory all adapters/stages before collision checks and emission, retain batch barrier, tracked Java types, dependency recheck, empty javac paths, -proc:none and atomic/nonreplacement publication |
| Typechecker `LanguageBootstrap`, `CeylonTypechecker.run/validatePackageName` | Keep fresh bootstrap and user-unit/reserved-package boundary unchanged for M16. A later library selection capability must be explicit, not hidden as name-based lowering |

The pinned language specification, `declarations.xml#multipleparameterlists`,
defines n lists as n−1 inferred anonymous functions, with the implementation in
the last function. `execution.xml#invocation` specifies callee then ordered
arguments. These rules support nested immutable capture; they do not require
native tuple values for finite required lists. No language redesign is proposed.

## 5. Evidence and remaining uncertainty

The [runner](experiments/016-generic-callables/run.py) records 15 independent
frontend cases and 30 mixed API rejection batches. Fourteen cases typecheck;
the wrong generic callback argument fails with original semantic code 2100 at
1:96. Twelve cases pass syntax admission (including that failure); reference
union, Finished protocol and singleton reject at syntax. Candidate compilation
reaches the checker, rejects with located UNSUPPORTED diagnostics, emits nothing
and never invokes fail-fast emitter/publication hooks. Reversing argv does not
constitute physical traversal permutations; those belong to future acceptance.

Actual Fenix execution: unchanged M15 canonical application, exact 31-line oracle
in classes and JAR; jdeps java.base. Proposed M16 execution: **none**. Separate
handwritten Java: exact proposed 21-line oracle, final-field reference retention,
Object↔Label callable bridges and primitive Boolean result; jdeps java.base.
The prototype uses Java lambdas for some incidental stages and demonstrates only
representation feasibility, not compiler-generated inventory, generic type
soundness, arbitrary nested bridges or source maps. It is not a library execution.

No full suite, clean regeneration, new original-library compilation or native
rebuild ran. Current compiler staging was all up-to-date; the probes are fresh.
Source/hash/argv inspection and copied compiler/application classpaths found no
sibling build/runtime input. This is not OS-enforced filesystem/network denial.

Open questions for later work: source-bound library unit selection/metadata;
scalar/null generic representation; callable variance; bounds/reification;
genuine Finished/iteration; matched native ABI. For M16, the proposed decisions
are explicit in spec 016. If sound adaptation requires any of those exclusions,
revise scope rather than silently add boxing, specialize around invalid generic
bodies or change a library implementation. Expected new complete unchanged
original-library closures remain **zero**.
