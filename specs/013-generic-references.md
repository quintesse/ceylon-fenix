# 013: reference-only generics and substituted interface dispatch

2026-11-12. **IMPLEMENTED, INDEPENDENTLY REVIEWED AND CLOSED within the scope below.**
M1–M13 are closed; see [closure §13.7](../docs/history/milestone-13-generic-references.md#137-milestone-closure-2026-11-12).
The user accepted the proposal in full, including its bounded scope, private erased
representation and four checkpoints; see [authorization §13.2](../docs/history/milestone-13-generic-references.md#132-user-acceptance-and-implementor-handoff-2026-11-12).
Follow the [implementor handoff](013-generic-references-implementation-handoff.md).
The [candidate comparison and source evidence](013-generic-references-investigation.md)
remain historical investigation evidence. Closure and commit were authorized on
2026-11-12 after independent verification of the P2 fix.

## 1. Accepted outcome

Execute reusable source containers/providers and generic transport functions over
existing source objects. Preserve checked substitutions through storage, calls,
returns and single-parent interface chains, including covariant producer views.
This is a bounded part of roadmap R2(b), with reference property support as its
first prerequisite. Initialization, R3 closures and R4 library integration remain
separate. **Zero new complete unchanged original library implementation closures
are promised.** Synthetic acceptance must never be counted as original-source reuse.

## 2. Exact accepted admission

All M1–M12 behavior stays admitted. New forms require ordinary semantic success
and complete backend admission, including unused declarations and untaken code.

| Area | Accepted forms | Excluded neighbors |
| --- | --- | --- |
| Generic declarations | Top-level concrete classes with invariant parameters; top-level interfaces with invariant or `out` parameters; top-level functions with ordinary unmodified type parameters. Any finite parameter count | Contravariant parameters; covariant classes; generic member methods; defaults/explicit constraints/self/case types; local/inner/native/abstract types; aliases to excluded forms |
| Type arguments | Non-null admitted source classes/interfaces, recursively applied admitted source generic types, or in-scope type parameters. Explicit and inferred arguments; source alias imports by declaration identity | Integer/Boolean/String and every other language/runtime/Java type as generic actual, null/optional/union/intersection/tuple/callable actuals, raw or unresolved applications. String is excluded even though its current physical carrier is a Java reference |
| Type parameters in bodies | Opaque transport: required parameters, locals/assignment, stored properties, arguments and return values; forwarding to another admitted generic declaration. Implicit language bound unchanged | Member calls/operators on unconstrained T, construction of T, runtime type tests/type literals, equality/hash/stringification of T, reification. Do not alter the source bound or pretend it satisfies a source interface |
| Properties/state | Extend existing immutable required shared constructor properties and formal/expression-bodied shared getters to admitted non-null source references and type parameters | Nullable reference properties, block getters, eager body fields, mutable/setter/late/private state, initialization statements; scalar property rules unchanged |
| Graph/variance | Existing single-parent interface chains, with checked substitutions on each edge; invariant equality and covariant `out` source upcasts; multiple class satisfaction only on disjoint declaration ancestor sets as in M11 | Diamonds/redundant ancestors even with different type arguments, re-abstraction, superclass, mixed carrier conversions, contravariant views, intersection carriers |
| Members/refinement | Existing method forms using owner type parameters; formal/default/non-default getter and method results may be T or reference; actuals must match inherited semantic signatures **after substitution** | General covariant refinement beyond that substitution, changed parameter signatures, defaulted/sequenced/named/spread invocation, method references/callables. New bridges are result-only; a refinement requiring parameter-carrier adaptation is rejected |
| Expressions/control | Existing M12 expressions inside these bodies where their existing result restrictions hold; reference transport through existing statements/calls | Reference conditional/default results, optional numerics, broader conditions, generic operations disguised as scalar intrinsics, general iteration, exceptions/assertions, new runtime calls |

An uninstantiated generic declaration may be admitted if its body uses only the
opaque operations above. Every concrete type application anywhere in the batch,
including unused code, must meet the actual-type restriction. This is an execution
admission boundary, not a narrowing of Ceylon's type system or of any original
library signature. Preserve frontend bounds/inference/variance diagnostics.

Examples: `Box<Label>`, `Box<Box<Label>>`, `Source<Named>` and forwarding `Box<T>`
are eligible; `Box<String>`, `Box<Label?>` and `Source<Anything>` are not. A class
actual Label getter for `Source<Label>.item` matches the substituted result.
An actual Label getter for `Source<Named>.item` is a further covariant refinement
and remains excluded. A generic parameter cannot acquire member access merely
because one observed call instantiated it as Label.

## 3. Accepted representation and dependency policy

Use a **private erased application representation**, one generated class/interface
per source declaration and one body per source function, rather than specialization
per type argument. Preserve separate logical applied types and physical carriers:

1. Invocation-owned semantic descriptors retain declaration identity, type arguments,
   variance and substituted ancestry. Validate the whole graph/signatures before
   emission. Use frontend applied references/substitution APIs; do not substitute
   by identifier spelling or raw declared types. Structural type comparison must
   replace relevant carrier-identity comparisons; never cache models across calls.
2. Erase transported T to `java.lang.Object` in generic fields/parameters/results.
   Non-generic source references keep their generated type. Existing long/boolean/
   Java String carriers stay unchanged and cannot cross the generic boundary.
   This Object carrier is neither the Ceylon Object runtime nor a license to admit
   arbitrary Java objects, null or boxed scalars.
3. Insert typed, effect-free reference adaptations at known erased boundaries.
   Cast once to the validated physical source carrier where a caller needs it;
   transport itself preserves identity without wrappers/copies/extra null checks.
   Keep logical `Box<Label>` distinct from `Box<Named>` even if both erase to the
   same generated class. No monomorphization, fake type descriptors or Java Long.
4. Retain root virtual-slot identity separately from source implementation and
   instantiated signature. For erased Object-result slots implemented with a
   concrete source-reference result, emit compatible Java signatures and let
   javac supply the covariant result bridge, verified by descriptor/dispatch tests.
   Do not overwrite an inherited generic default with a copied specialized body.
   If correct lowering requires parameter bridges or another bridge family,
   stop at that boundary and revise the proposal before implementing that expansion.
5. Keep one generated Program and its source-type binaries, existing Java defaults,
   constructor state assignments and source maps. Track every introduced Java type
   in the emitter's isolation inventory. Result bridge methods add no new binaries.

Erasure without descriptors is sound only for this closed, non-reflective admitted
surface. Reified `is`, metamodel, callable/library consumers and scalar generic
values require a future representation decision. This milestone selects no public
Ceylon binary format, library `$impl` layout, metadata ABI or native calling convention.

Alternative representations: Java generic declarations plus wildcard views make
some bridges automatic but introduce a second variance translation; per-application
specialization simplifies some calls but multiplies code and complicates recursive
generic uses, dispatch and identity. Erasure with explicit logical types is the
accepted bounded choice. The prototype validates only result bridging/casts,
not the complete future lowering algorithm.

No imports or dependency changes: JDK 25 minimum, pinned standalone Gradle,
ordinary class directories/JARs, explicit local Java dependencies, java.base-only
canonical runtime. No new subproject, runtime flag/JAR, compiler-time discovery,
CMR, JBoss, fork, sibling artifacts or seeds. Parsing, checking, dependency input,
lowering and publication remain distinct. No named-module/JPMS mapping is selected.
Library public API/source changes are neither necessary nor authorized.

## 4. Canonical acceptance application

The three-file [candidate](experiments/013-generic-references/candidate/) is the
canonical small application: source Named/Label records; invariant Box; covariant
Source and Forward chain; generic carry/first; nested boxes; a concrete Fixed
provider exercising a result bridge. Effectful receiver/argument functions and
short-circuit/untaken statements make ordering observable.

Exact stdout, final newline required after platform-newline normalization:

```text
create
create
receiver
create
carry
carry
left
right
left
create
fixed
false
```

Require exit 0, empty stderr, no other output in both class-directory and executable
JAR launches. Constructor argument executes once; reads don't reconstruct it;
receiver executes once; both generic arguments execute left-to-right even though
first discards the second; the false branch and RHS produce no receiver marker.
Test reference identity separately through a reflection/probe control, without
adding source reference equality to the milestone.

At proposal time the candidate parsed and independently typechecked but could not
execute through Fenix; the handwritten Java prototype was representation evidence
only. M13 now executes the unchanged candidate with this oracle in both output
forms (see history §13.3–13.6). Reproducible commands:

```powershell
# Run from ceylon-fenix, using JDK 25 and a fresh output path.
$g13 = 'specs/experiments/013-generic-references/candidate'
$g13out = Join-Path 'build' ('m13-acceptance-' + [guid]::NewGuid().ToString('N'))
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $g13 --out $g13out --entry app::run "$g13/api/Source.ceylon" "$g13/impl/Box.ceylon" "$g13/app/run.ceylon"
java -cp "$g13out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$g13out.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$g13out/classes" .
java -jar "$g13out.jar"
```

Expected binary inventory: Program plus six source types (Named, Source, Forward,
Label, Box, Fixed), with bridge methods where required but no type-specialization
classes. Test a second Label-like type and two Box applications to prove one
physical generic class and distinct logical instantiations.

## 5. Validation matrix for implementation

| Group | Required checks / oracle |
| --- | --- |
| Basic behavior | Canonical exact oracle in class/JAR forms; one/multiple type parameters; explicit/inferred calls; nested application; unused legal generics; two concrete argument types; non-generic reference properties; generic locals/assignment/returns; opaque T forwarded without widening |
| Graph and substitution | Direct/deep Source<T> chains; generic child substitutes parent parameter; non-generic child fixes Label; declaration/import aliases and same-spelled unrelated types; invariant rejection, covariant out upcast; ancestor method reads class actual getter on original receiver; actual source/member/file permutations, not merely reversed CLI argv |
| Bridges and carriers | javap Object/typed result descriptors and synthetic bridges; concrete/interface/ancestor calls return same object; no extra generic classes or boxed scalars. Two type arguments never merged logically by erasure; parameter-adaptation and further-covariant-refinement negatives fail admission |
| Order and laziness | Receiver before all arguments before body; earlier read snapshotted before later M12 region effects; each property occurrence executes once; multiple reads versus local snapshot; conditional scalar results can use reference getter reads in taken arms; false &&/true || and untaken if avoid all work |
| Abrupt completion | Explicit local Java throwing helper inside receiver factory, first/later argument, getter and inherited body; exact trace stops at throw. No later argument/body/AFTER or duplicate read; untaken throwing access stays lazy. No new exception syntax implied |
| Semantic failures | Bad variance use, bound/type/arity mismatch, missing actual, non-default override, invalid invariant assignment, incompatible refinement, cyclic inheritance. Preserve original located diagnostics when syntax is admitted; no internal javac/exit 3 |
| Excluded neighbors | Each exclusion in §2 in an unused declaration, mixed valid batch and untaken use when expressible: scalar/String/null actuals, constraints/defaults, contra/covariant class, method generics, reification, parameter bridges, runtime parents, new property/state/initialization, reference conditionals, closures, diamonds, generic library imports |
| Whole-batch barrier | Every unsupported family in both source orders; unused generic bodies and always-overridden defaults must be inspected even without instantiation. API fail-fast emitter/publication hooks, unsuccessful result and empty artifacts; CLI exit 1, no success stdout, located stderr, no destination/staging. Distinguish parser, syntax, semantic and typed-admission paths |
| Diagnostics/maps | Exact selected 1-based declaration, constructor/property, generic call, return and inserted cast locations; bridge attribution to implementing declaration; no invented runtime source-map precision. Missing/unreadable input and syntax/lexer regressions retain documented exits |
| Regression/infrastructure | Clean offline regeneration/check/staging; all M1–M12 test and applicable production acceptance gates, including deterministic M12 long-chain test. Fresh copied-distribution/source execution, class/JAR hash inventory, java.base-only jdeps, empty-home/offline run, no compiler JAR runtime requirement; hostile names/collisions for all seven binaries, processor/source/module isolation, dependency mutation recheck, nonreplacement/race and internal-failure retention |

Update older negative tests only for forms explicitly admitted here, replacing them
with positive behavior plus adjacent negatives. Do not silently disable tests.
Bound ancestry/substitution traversal and test larger chains/nested applications;
ensure work is tied to the finite source/type graph rather than repeated exponential
expansion. Retain M12's deterministic check, not just wall-clock time limits.
Source/argv audits and relocation are not OS-enforced sibling/network denial;
report stronger isolation only if it was actually applied.

## 6. Accepted implementation checkpoints

1. **Reference properties:** admit immutable constructor/formal/expression getter
   source-reference values with exact non-generic refinements. Runnable Box(Label)
   program prints `a`; identity/getter-order and nullable/state exclusions pass.
   No generics are yet executable; keep their diagnostics.
2. **Generic transport functions:** add logical type parameters/applied calls and
   erasure conversions for top-level carry/first. Runnable Label carry prints `a`;
   explicit/inferred two-type calls, argument-order and String/null negatives pass.
   A generic function still has one emitted body; no fake descriptors.
3. **Invariant containers:** generic classes/interfaces with exact same-carrier
   signatures, fields and nested Box storage. Runnable nested Box program prints
   `a`; distinct instantiations remain distinct logically; invariant bad assignment
   and unused unsupported body controls pass. No covariance or new result bridge
   family is claimed before checkpoint 4.
4. **Substituted producer dispatch:** out interfaces, parent substitutions and
   result bridges; full canonical class/JAR oracle plus matrix. Inspect descriptor
   and bridge evidence, complete regression/isolation gates and prepare independent
   review. Do not close the milestone without subsequent user authorization.

Each checkpoint must leave a working admitted subset and located rejection of the
rest. Test/IR reorganization needed to represent logical versus physical types is
routine implementation work within approval; unrelated broad backend rewrites are
not part of this proposal.

## 7. Accepted decisions and remaining boundaries

The user accepted these decisions on 2026-11-12:

1. Candidate A over B/C, including the exact §2 boundary, reference-valued properties,
   generic top-level functions and classes, out interfaces and result-only bridges.
   This deliberately advances another prerequisite rather than promising an early
   complete original-library closure.
2. The private erased representation and separate semantic/applied type
   model, with no descriptors or scalar generic arguments. This is temporary
   application scope, not a permanent library ABI or weakened generic semantics.
3. All four runnable checkpoints as one bounded milestone. Do not ask again about
   these accepted choices or silently stop at a smaller checkpoint.

Unresolved beyond this proposal: scalar boxing/reification, contravariance and
generic methods, broader result/parameter bridges, initialization and callable
conventions, trusted library build/source selection, matched native/runtime ABI and
explicit runtime artifact validation. None is implicitly authorized. No dependency
policy or library public API change is requested. If either becomes necessary,
present the concrete change and obtain explicit approval before implementation.
