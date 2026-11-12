# After M12: choosing the next execution milestone

2026-11-12. **Investigation complete; recommendation UNAPPROVED.** M1–M12 remain
closed. Neither the number 013 nor this investigation authorizes implementation.
Read the [bounded proposal](013-generic-references.md),
[experiment instructions](experiments/013-generic-references/README.md) and
[dated evidence](../docs/history/milestone-13-generic-references.md).

## Baseline and method

Fenix HEAD is `6190269` (`feat(jvm): support bounded lazy conditional expressions`);
the initial worktree and index were clean. Read AGENTS, PLAN, README, the
[library report](language-library-reuse-report.md), specs 011/012 and M12 history
§§12.5–12.7. The performance fix and independent closure stand; no historical gate
is represented here as a newly executed gate. The report's inventory/counts and
statements about the then-missing object backend describe its October baseline.
M8–M12 have since implemented bounded parts of R1, R2(a) and R3(a), not R2–R4.

Legacy reference revision remains `060c4faecbcf0f334565832354683b4bb1d31e2c`.
Its only reported working change is untracked `PROJECT_OVERVIEW.md`; no legacy
source/build artifact was modified or used by a compiler invocation. Read that
architectural map and the maintained sources identified below. No import is proposed.

## Candidates and decision

| Candidate | Concrete user capability | Implementation size and consequence | Outcome / tradeoff |
| --- | --- | --- | --- |
| **A. Reference-only generics and substituted interface dispatch (recommended)** | Reusable boxes, typed providers and generic transport functions over user records; pass `Source<Label>` to `Source<Named>` and recover the correct member type | Medium-to-large relative to prior bounded increments: semantic/applied type algebra, physical erasure, property carriers, substitutions, result bridges, admission and emitter changes. Four runnable checkpoints; no runtime artifact | Best next investment toward R2(b) and collection/callable signatures. No full original implementation closure. Deliberately excludes scalar generic arguments and reification |
| B. Required-arity callables with immutable captures | Store/pass/return a callback, e.g. a predicate capturing a threshold or record; avoids bespoke single-method source interfaces | Medium-to-large: callable kinds/signatures, closure conversion, lexical capture analysis, indirect invocation, generated helper naming/maps. Mutable captures add shared cells and lifetime rules; default/variadic calls add separate conventions | Valuable R3(b) work now made easier by expression regions. Narrow scalar callbacks still leave original generic functions and iterable bodies blocked; full library Callable linking is substantially larger |
| C. Ordered per-instance initialization and mutable instance state | Counters, small state machines and objects that compute/cache fields without Java utilities | Medium for source-only instances: constructor statement IR, lexical initialization order, private fields/read/write, assignment, initialization-time dispatch and escape checks. Singleton/top-level initialization adds cycles, failure and concurrency policy; exclude it from a bounded first slice | Useful remaining R2(a) work, especially iterator state. Less progress on shared generic signatures; original iterators still need unions, sentinels and protocol iteration. No full closure |

These are dependency-based size estimates, not line counts or delivery promises.
A is intentionally larger than a one-form expression extension. Its dependency
order admits useful execution at every checkpoint. If the user prioritizes
mutable application models over reusable abstractions, C is the concrete smaller
alternative; if callbacks are the immediate application requirement, B is viable.

Do not resume the parked String predicates by default: the measured String/List/
descriptor/metamodel cycle in the library report has not disappeared. Adding
reference conditional results or optional numerics would extend R3(a), but would
leave generic container signatures and reference storage blocked. A direct full
runtime build or a seed is much larger than these candidates and needs separate
bootstrap, native-JVM semantic-input and dependency-policy decisions.

## Trace to real original declarations and bodies

Paths below are relative to the pinned legacy checkout, under
`language/src/ceylon/language/`. These are **source inspections**, not newly
executed library code or promises of a minimal runtime closure.

| Candidate / exact source | Real implementation advanced | Remaining dependencies that prevent a complete unchanged closure |
| --- | --- | --- |
| A: `functions.ceylon`, `identity<Value>` | `=> argument`: generic argument/result transport with no algorithm rewrite | Default bound includes all `Anything`, including null and scalars; proposed admission handles only source references. The same file contains sequenced `noop(Anything* arguments)`. Documentation/tagged/since annotations and trusted language-source binding are also outside ordinary application admission. A synthetic `carry<T>` is not execution of this original declaration |
| A: `Entry.ceylon`, `Entry<out Key,out Item>` | Stored `key`/`item` and typed retrieval; prerequisites for `pair` and `coalesced` bodies | Covariant classes, Object bound/superclass, `[key,item]` tuple, reference optional/defaulting, `is Entry<Object,Anything>`, Object equality/hash/stringify, serialization/annotations. Whole class cannot be trimmed to its two properties |
| A: `Singleton.ceylon`, `first`, `last`, `clone`, `reversed` | `=> element` and `=> this`: generic stored/reference results and inherited protocol dispatch | Sequence/List/Iterable ancestry, covariant class, nullable elements, Empty/Tuple, callable methods, unions, hash/equality/stringify, annotations. Single trivial bodies do not close the class |
| A: `impl/bases.ceylon`, BaseIterator/BaseIterable/BaseList | Generic satisfaction and inherited implementations without rewriting the bodies | Abstract classes, Object superclass, bounds (`Absent satisfies Null`), broad SearchableList/Iterable/Map/Set graphs, descriptors/helper/native consumers. Empty class bodies still inherit real dependency obligations |
| B: `not.ceylon`, `not<in Value>` | `=> !p(val)` over a captured predicate | Generic/variant callable argument and multiple parameter lists; annotations; full Callable representation if linked to handwritten Java. A scalar one-list lambda does not execute unchanged `not` |
| B: `compose.ceylon`, `compose<X,Y,Args>` | `=> flatten((Args args) => x(y(*args)))` | Three generic parameters, tuple bound, spread invocation and native `flatten`/Callable/sequence closure; not just lambda emission |
| A+B: `Singleton.ceylon`, `map`, `fold`, `count`; `Iterable.ceylon`, `each`, `map` | `Singleton(collecting(element))`, `accumulating(initial,element)`, predicate selection; `for (element in this) step(element)` and lazy comprehension | Generic methods, callables, actual collection construction, general iterator protocol, Finished/nullable unions and lazy comprehension objects. Neither A nor B alone executes these bodies |
| C: `ChainedIterator.ceylon`, initializer and `next()` | Store `first.iterator()`, then reassign `iter`/`more` exactly when the first stream finishes | Generic Iterable/Iterator and union returns, runtime Finished test, second iterable capture and stringification. Null cannot substitute for Finished |
| C: `Singleton.ceylon`, anonymous iterator `next()` | Mutable `done` flips before the first return of `element`; later calls return `finished` | Object expression/capture/outer, generic Element|Finished union, real sentinel, complete Singleton protocols. Source counter acceptance proves only state/initialization |

Runtime-side inspection in the prior report remains relevant: native String calls
generated List implementations; `AbstractCallable` depends on Sequential/empty and
descriptors; descriptor-to-type operations reach the metamodel loader. A private
erased application carrier does not satisfy these dependencies. No native source,
metadata helper, VariableBox, fake protocol class or library body needs importing
for A. Before future imports, redo class-level closure measurement and preserve
headers/licenses, pinned hashes, original packages and adaptation records.

## Actual compiler seams

Source anchors below are Fenix paths; symbols are stable anchors within the files.

- `jvm/.../ScalarLowering.java`: `SYNTAX` excludes generic/type-argument and
  callable nodes; `function` and `objectType` independently reject generics.
  `scalar` accepts source declarations only with no type arguments.
  `stateScalar` restricts all properties/constructor state to non-null scalar/text.
  `property` reads the raw declaration type; `consumeArguments` reads declared
  parameter types. These must use checked applied member/function substitutions.
  `signatureCompatible` compares existing carriers by identity and rejects
  bridges. `parents` stores declaration-only edges and `consume` uses ancestry;
  neither can prove generic variance or substituted ancestry.
- `jvm/.../ScalarIr.java`: `Reference(String binding)` has no applied arguments;
  a single `Kind` carries semantic and physical information except text null-state.
  `State` derives its field/constructor carrier from the getter result. Generic
  dispatch requires separate semantic types, erased slots and implementation
  results/conversions. Do not turn arbitrary `Object` into a semantic catch-all.
- `jvm/.../JavaEmitter.java`: one nested type per source type; final state fields,
  constructor assignment only; Java defaults and direct member calls; no cast,
  bridge plan, closure or initializer-body representation. A private erased
  calling convention can extend this without a new subproject or runtime JAR.
- `jvm/.../ExpressionRegions.java`: operand regions computed once after M12's
  fix. New reference conversions must participate in ordered expressions without
  duplicating receivers or moving work across a lazy branch.
- `jvm/.../CeylonJvmCompiler.java`: whole-batch syntax/check/lower admission before
  emitter, generated-binary collision checks, dependency recheck, isolated javac,
  staged nonreplacing publication. Preserve this phase boundary.
- `typechecker/.../semantic/CeylonTypechecker.java`: ordinary sources cannot use
  `ceylon.language` packages (`validatePackageName`). `LanguageBootstrap` supplies
  declaration models; that is not an executable source-library linking mode.

## Focused experiments and limitations

The [runner](experiments/013-generic-references/run.py) uses copied staged compiler
JARs and synthetic sources under ignored `build/investigation-013/`. It accesses
no sibling checkout. The canonical candidate parses and independently checks.
Its qualified member model reports declared `T`, applied `Label`, `Box<Label>` or
`Named()`/`Label()` for method references, demonstrating substitution availability.
An invalid invariant Box assignment fails independent checking (code 2100).

All eight source batches are rejected by current Fenix in both input orders:
generic/callable cases at original syntax, instance initialization and reference
properties at typed admission. Fail-fast hooks prove no emission/publication and
no artifacts. Original-syntax rejection does not run the compiler checker; the
separate semantic measurement must not be conflated with that path. Reversing
argv does not prove actual traversal permutation because validation sorts sources.

The handwritten erased Java prototype checks one representation choice against
the 12-line oracle and identity assertions; javap verifies the Object-returning
bridge for Fixed's Label getter. It is **not generated by Fenix**, not a proof of
generic inference/variance admission, and not a library implementation. Its Java
records are a concise test vehicle, not a proposal to change Fenix's class layout.
An existing squares application executes through unchanged Fenix as a control.
No new generic application or original library body executes through Fenix here.
See history for exact commands and results; clean/full regression gates were not
rerun for this planning-only change.
