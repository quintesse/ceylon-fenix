# M8 investigation: text predicates, dynamic endpoints and nullable defaults

**Planning evidence only; spec 008 is proposed, not approved.** These sources
are not in any Gradle production/test source set. No new Ceylon lowering is
implemented here. Baseline: `eead4df16886933145a3a30ea751d3a5eaef7850`, clean
working tree before investigation. Legacy read-only reference:
`../ceylon-eclipse`, revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.

## Reproduction and observed results (2026-10-31)

From the Fenix root, with the provisioned JDK/dependencies:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/008-text-predicates/run.py --jdk $env:JAVA_HOME
```

Observed Windows/Temurin 25.0.4.1+1 results:

- Offline staging passed; 14 actionable tasks were up to date. This was **not**
  a clean build or test-suite rerun.
- Runner passed four processes: javac fixture, real model/backend probe,
  standalone Java controls, and one generated M7 literal-loop application.
  Evidence: `build/experiments/008-planning/5a5731d9/`, with exact argument lists,
  working directories and per-process logs in `commands.txt` and `*.log`.
- ModelProbe passed **14 cases**, each using the actual CeylonTypechecker and
  unchanged CeylonJvmCompiler APIs. Thirteen checked successfully; the optional
  receiver case failed semantically. Only the literal control compiled; all
  thirteen rejections had no output directory. Dynamic/fallback/text-predicate
  compilation remains unsupported. The emitted literal control printed 3, 2, 1.
- StandaloneProbe passed **144 endpoint-pair arithmetic checks**, **62 complete
  loops of at most seven elements**, three endpoint snapshot/exception traces,
  **121 String-pair oracle comparisons** and five extra String checks. It also
  ran the hand-written filter and verified exact `ERROR disk full\n` report bytes,
  selected=1 and reads=7. No large span was executed, even as a prefix.
- No report existed after frontend/production compiler probes; the standalone
  application was the first phase to call the façade. Fixture methods are ordinary
  unannotated static long/String/void methods under the existing interop contract.

The preliminary direct ModelProbe invocation also passed the same 14 cases at
`build/experiments/008-planning/models.log`. The preserved runner adds isolated
working-directory checks and the standalone/generated controls. There were no
failed executable probes; a preliminary source search used the old nested grammar
path and was corrected to the current flat `src/main/antlr/Ceylon.g` layout.

This runner uses staged compiler artifacts and a directory dependency, not a
copied-distribution/JAR acceptance harness. Those variants are proposed production
acceptance in spec 008. No full regression, legacy runtime execution, filesystem
tracing, enforced network denial or other-platform validation was performed. The
runner and production build have no sibling paths; the legacy tree was consulted
by source-reading commands only. No legacy source was copied; IMPORTS is unchanged.

## Actual frontend and backend observations

| Probe | Observed frontend | Observed baseline compiler |
| --- | --- | --- |
| Complete candidate / four predicates | Resolves String.empty, startsWith, endsWith and contains; Boolean results. Ordinary QualifiedMemberExpression with MemberOp; invocations for methods, value read for empty. | UNSUPPORTED at candidate line 6 column 13: QualifiedMemberExpression. |
| Alias `Text=String` | Same exact member declaration identity as String.getMember(name, null, false). | Call rejected by existing Java-static-only qualified-call path. |
| Mutable optional snapshot / post-guard | Capture type String, unchecked=false. Shorthand guard generates present String, else Null and post-guard GuardedVariable identities originating from input. Predicate resolves on the narrowed declaration. | Unsupported qualified member; no claimed predicate execution. |
| Direct Java String result receiver | Ordinary checker accepts member invocation on nominal String. This does not prove runtime non-nullness (M6 tracks it separately). | Qualified call unsupported. Proposed M8 must diagnose null consumption before emission. |
| `String?` receiver | Semantic error: member empty not defined in String?. | Same semantic error; no output. |
| `contains(1)` / startsWith tuple | Checker accepts broad formals: contains(Object), startsWith(List<Anything>). | Combined case fails at Tuple in original syntax. It is **not** an independent production contains(1) gate test. |
| `String? else String` / Java result else literal | DefaultOp, result String; Java-result left has nominal String and is allowed by unchecked-null handling. | Original syntax rejects DefaultOp. |
| Parameter endpoints / function-call endpoints | RangeOp resolves genuine Range<Integer>; immutable iterator Integer. AST operands are BaseMemberExpression or InvocationExpression. | Located endpoint-literal-only rejection. |
| Dynamic loop returning on first iteration | Frontend marks function block definitelyReturns=true; Range<Integer> is a nonempty iterable. | Dynamic endpoint admission still rejects. No generated-return claim. |
| Literal descending control | Same real Range/Integer identities. | Compiles; generated application prints 3, 2, 1. |

## Source trace and dependencies

Fenix paths below are relative to the project; legacy paths are relative to the
pinned read-only sibling. Method names are stable trace anchors, line numbers
describe the investigation baseline.

| Location | Finding / consequence |
| --- | --- |
| Fenix `typechecker/src/main/tree/Ceylon.nodes` (ValueIterator ~555, DefaultOp ~664, RangeOp ~668, QualifiedMemberExpression ~765) and `src/main/antlr/Ceylon.g` | Existing syntax already represents every candidate. No grammar migration or generated-source edits are needed. |
| Fenix `.../analyzer/ExpressionVisitor.java`: visit(ValueIterator) ~1265, visitSpanOperator ~6642, visitDefaultOperator ~7021, checkOptional ~1139 | Iterator inference uses iterable element type; span operands must have compatible Enumerable types and getSpanType supplies Range. Default result is union(definite left, right); unchecked Java nulls are allowed by checkOptional. No JVM endpoint-distance enforcement lives here. |
| Fenix `.../analyzer/AnalyzerUtil.isAtLeastOne` ~1163, `ControlFlowVisitor.visit(ForStatement)` ~489, `SpecificationVisitor.visit(ForStatement)` ~2380 | Flow uses nonempty iterable type, loop break/continue state and definite specification. A runtime-dependent range still has at least one element if evaluation completes. Preserve the frontend's return/assignment checks; do not invent emptiness for descending spans. |
| Fenix `.../analyzer/DeclarationVisitor.addGuardedVariables`, ~2149 | Synthesizes GuardedVariable after eligible guards with a link to the original ConditionList. M6 ScalarLowering.capture/view aliases these identities to one captured value; predicates must consume that value unchanged. |
| Fenix `.../semantic/SemanticPipeline.java` | Original declaration/import/type/expression/flow/specification phase barriers remain. New backend admission must not substitute for them. |
| Embedded bootstrap String.ceylon; legacy `language/src/ceylon/language/String.ceylon` ~532–569, ~822 | contains accepts Object (String or Character behavior), startsWith/endsWith accept List<Anything>, empty is Boolean. Exact String-only execution is a backend subset, not a change to these declarations. |
| Legacy `language/runtime/ceylon/language/String.java`: getEmpty ~291, contains ~1200, startsWith ~1214, endsWith ~1238 | Non-null String branches use isEmpty/indexOf/startsWith/endsWith on the Java carrier. Generic List/Character branches depend on boxed Ceylon interfaces/runtime; they are not needed for the proposed subset. |
| Fenix `jvm/.../ScalarLowering.java`: originalSyntax, expr, call, scalar, nonNull, capture/view, endpoint | Qualified member syntax is already admitted for Java calls. Typed call routing only permits identity-bound Java statics; value member reads fall through. New target-specific predicate routes are needed; original whitelist membership alone is no admission proof. |
| Fenix `ScalarIr.Expr`, `JavaEmitter.expression` | Closed typed expressions can hold Boolean intrinsic operations with ordered operands. Direct native calls need no statement preamble or runtime helper. A default operator would instead need a single-evaluation let/conditional solution inside arbitrary expressions. |
| Fenix `.../interop/JavaInterop.admit/validateResolved`, JavaBindings | Gates apply to imported Java owner identities. They already allow expressions containing direct static calls as String receivers/arguments; do not widen Java owner/member policy for language intrinsics. |
| Fenix `CeylonJvmCompiler.compile`, GeneratedJavaFileManager, OutputPublication | Entire typed batch is lowered before emitter/javac; dependencies rechecked; canonical type references protected; private staged output published without replacement. No change needed for these candidates' bounded backend work. |
| Legacy `compiler-java/.../codegen/ExpressionTransformer.transform(DefaultOp)` ~2317 | Uses a let-bound left expression and lazy conditional right; then/else fusion is an optimization, not permission to evaluate both sides. The legacy javac let node/framework must not be imported into Fenix. |

Legacy backend imports involve relocated javac trees, transformers, naming,
boxing/reification and language runtime support. Legacy Span relies on the
generic Iterable/Iterator/Finished and Enumerable model/runtime. These are
implementation dependencies of those legacy paths, not prerequisites for the
proposed four exact String operations. Keep the existing frontend models as
semantic truth and emit small operations in the current backend; no CMR, JBoss,
forked javac, boxed runtime or generated sibling artifacts are required.

## Dynamic endpoints: investigated, deliberately deferred

Language-level facts and implementation choices must be separated:

- `Span.ceylon` (~18–53, ~131–160) includes both endpoints; increasing uses
  last.offsetSign(first)>=0. Integer.offsetSign compares values without subtracting.
  Ascending, descending and singleton behavior follow values, not bound syntax.
- `ExpressionTransformer.transform(RangeOp)` (~2296) emits span(lower, upper)
  with ordered arguments. `StatementTransformer.SpanOpIterationOptimization`
  (~3393–3407) explicitly creates final first then final last temporaries. Together
  these support left-to-right, once-only endpoint evaluation; the optimization
  is not evidence that all runtime range operations can be erased.
- A first endpoint exception prevents the second and body. A second endpoint
  exception occurs after first-endpoint effects and prevents body. Snapshot the
  first result before evaluating the second, and snapshot the second before the
  body. A right-endpoint call may mutate the variable read by the first; body
  assignments may mutate either original variable. Neither permits re-reading a
  bound, including after continue. Do not hoist evaluation out of an outer loop:
  endpoints are evaluated anew on each entry to that source for statement.
- Within M7's distance bound, compare endpoint values for direction; retain the
  current terminate-before-advance rule. MIN..MIN, MAX..MAX and adjacent endpoints
  work without incrementing MAX or decrementing MIN. Break/return/throw skip
  advancement; continue advances once unless already at the endpoint. This is
  a lowering consequence, not an invitation to broaden the bound.
- Endpoint arithmetic would keep existing wrapped long evaluation. For example,
  MAX+1 yields MIN before any range decision. Never evaluate runtime expressions
  as unbounded mathematical integers just to simplify the span check. Literal
  magnitude validation remains separate. `Math.abs(last-first)` on long is not
  a valid distance check because subtraction and abs(MIN) can overflow.

The unresolved boundary is real. In legacy `Integer.java` (~789), offset(a,b)
throws language OverflowException if a-b cannot fit signed long.
`SpanOpIterationOptimization.makeIncreasingExpr` (~3454) checks offset(last,first)
before entering the body. Generic `Span.iterator.next` (~150) checks
offset(current,last) **before returning** the next element, including the first.
Span construction uses offsetSign, not this subtracting check. These are different
paths, not one consistent extreme-span runtime failure rule:

| Endpoints | Exact distance | Optimized initial last-first | Generic first-next first-last |
| --- | --- | --- | --- |
| MIN .. -1 (or reverse) | 2^63-1 | Fits | Fits |
| MIN .. 0 | 2^63 | Overflows | Fits (-2^63); first element can be returned |
| 0 .. MIN | 2^63 | Fits (-2^63) | Overflows before first element |
| MIN .. MAX (or reverse) | 2^64-1 | Overflows | Overflows |

This table is a source-derived inference confirmed by standalone exact arithmetic,
**not** a run of either legacy compiler/runtime. It explains why an early break
cannot be used to declare every extreme span safe. Even at exact distance MAX,
element count is MAX+1; generic Span.size (~76–84) can throw while bounded direct
iteration is valid. Do not conflate size, distance, iteration count or elapsed
time. Integer successor/predecessor themselves wrap (Integer.java ~903–920);
Integer.neighbour/offset have checked overflow. The distinction matters when
reading legacy generic code and is another reason not to copy it wholesale.

StandaloneProbe checks all 144 pairs against BigInteger, confirms that **both
initial directed offsets fit iff abs(last-first)<=MAX**, and enumerates only 62
tiny spans. Its snapshot traces are LRB, L!, LR! for normal/left-throw/right-throw;
mutable last-source reassignment in the body does not alter the captured end.
They validate the hand-written snapshot design, not production dynamic Ceylon
execution. The source inspection, not this control, establishes the language
evaluation-order evidence. Mutation by a right-endpoint call and nested loop
reentry were inspected/reasoned about, not executed in a Ceylon backend probe.

Before a future dynamic milestone, choose explicitly among:

1. Prove the symmetric distance bound statically for a precisely defined subset.
   No new runtime failure, but useful unrestricted input is excluded; interval/
   relational analysis and diagnostics are new work, not an incidental M7 edit.
2. Approve a runtime bound guard, including exception identity, timing after both
   endpoint evaluations, message/location policy and whether any runtime support
   is acceptable. Arbitrary Java ArithmeticException/IllegalArgumentException
   would be a new policy, not faithful legacy behavior established by this trace.
3. Revisit extreme-span semantics as a separate design/conformance decision,
   reconciling optimized/generic behavior. This would broaden M7 and is not
   authorized by planning or recommended for M8.

No option is selected or implemented here. A caller's unverified promise that
inputs stay small is insufficient for admission. Dynamic endpoints remain
rejected under M7.

## Nullable default alternative

Observed DefaultOp types support a small String?-to-String fallback milestone;
unchecked Java String on the left is accepted by the real frontend too. A viable
bounded future contract would snapshot left once and evaluate right only on null,
including nested chains, arguments and repeated while tests. A nullable/unchecked
right would keep possible-null state; a non-null right could yield safe String.
That proposal is not approved here. A helper taking two ordinary arguments would
be eager, and `(left != null ? left : right)` repeats left. Introducing Java
Suppliers/lambdas would bring capture and mutable-local constraints not needed by
the recommended text predicates. A small expression-prelude/temporary design or
specialized lowering needs focused experiments before promising that scope.

## Remaining uncertainty and handoff

Spec 008's exact runtime text predicate semantics are supported by the pinned
native source and standalone operations. Production identity admission, nullable
fences, order/failure behavior, source maps and name isolation still require
implementation tests. Real member parameter binding should be asserted then;
the planning probe printed formal types but did not exhaust all invocation forms.
No runtime/architecture/dependency policy expansion is approved. Read spec 008's
acceptance matrix and obtain scope approval before changing production sources.
