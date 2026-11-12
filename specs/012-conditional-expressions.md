# 012: bounded lazy conditional expressions

Status: **CLOSED AFTER INDEPENDENT REVIEW**. 2026-11-12.
Review found exponential repeated lowering of ordinary logical chains; see
[history §12.4](../docs/history/milestone-12-conditional-expressions.md#124-independent-review-2026-11-12).
The localized fix and fresh validation are recorded in
[history §12.5](../docs/history/milestone-12-conditional-expressions.md#125-p2-logical-chain-traversal-fix-2026-11-12);
Follow-up review verified the fix with no outstanding findings; see
[history §12.6](../docs/history/milestone-12-conditional-expressions.md#126-independent-p2-follow-up-review-2026-11-12).
The accepted scope below is unchanged.
The user accepted this proposal for implementation; see
[history §12.2](../docs/history/milestone-12-conditional-expressions.md#122-user-acceptance-and-implementor-handoff-2026-11-12)
and the [implementor handoff](012-conditional-expressions-implementation-handoff.md).
M1–M11 remain closed at baseline 379c76e. Implementation and validation are
complete within the accepted boundary;
the user authorized closure and commit on 2026-11-12, recorded in
[history §12.7](../docs/history/milestone-12-conditional-expressions.md#127-milestone-closure-2026-11-12). See the [investigation](012-conditional-expressions-investigation.md),
[experiments](experiments/012-conditional-expressions/README.md) and
[M12 history](../docs/history/milestone-12-conditional-expressions.md).

## 1. Accepted outcome

Run scalar/text expressions that select one branch lazily, recover from nullable
text and narrow a text snapshot within an expression. Compose them with existing
functions, methods, interface getters, locals and loops. This is part of roadmap
R3(a), independent of finishing R2 generics/initialization. Preserve the existing
frontend semantics and all M1–M11 contracts.

This proves compiler prerequisites, not a language-library build. Acceptance is
synthetic; zero new complete unchanged original implementation closures are promised.

## 2. Exact admitted boundary

All additions require ordinary semantic success and the physical restrictions below.

| Form | Admitted | Excluded neighbors |
| --- | --- | --- |
| if (condition) then a else b | Exactly one Boolean condition or positive text exists condition; mandatory else; nested if/else-if; Integer, Boolean, String or String? result | Reference results, null-only result, unrelated unions, optional numerics, multiple/negated/type/nonempty conditions, switch/let |
| test then a else b | DefaultOp whose ungrouped left operand is ThenOp; Boolean test; physically non-null Integer/Boolean/String a; same-kind Integer/Boolean b, or text b that may be String/String?/null | Escaping optional numeric intermediate, reference result, mixed numeric/text branches, optional a, void branches |
| test then text | Boolean test, physically non-null String RHS, String? result | Standalone Integer?/Boolean?/reference results; unchecked or nullable RHS without explicit narrowing |
| text else fallback | String/String?/unchecked Java text LHS, or explicit null; String/String?/null fallback, with String/String? semantic result; evaluate LHS once; retain redundant-narrowing warnings | Numeric/reference defaulting, null-only result, safe navigation, implicit null fences |
| exists condition | Existing shorthand and specified forms, such as exists s and exists s = read(); one snapshot, scoped non-null view | Arbitrary reference/generic narrowing, new multi-condition lists |
| Locations | Every expression position already admitted for these carriers: returns/specifiers/getters, local initialization/assignment, call/constructor/Java arguments, print, arithmetic/comparison/templates, short circuit, if/while conditions | New initializer declarations/state, default/named/sequenced calls, callable references, value-producing assignment or general expression statements |

Branch joins are Integer with Integer, Boolean with Boolean (including true/false
singleton types), or text with text/null. At least one text branch has String/String?
type; no standalone null/Nothing carrier expansion. No Object/Anything widening,
boxing or general union representation follows. Existing reference receivers and
arguments may surround new scalar expressions; the new conditional's result is
restricted to scalar/text.

For paired Integer/Boolean then/else, the optional intermediate exists only inside
a validated expression pattern, never as storage or a nullable numeric runtime
value. Recognize the pattern before recursively requiring an intermediate carrier;
parentheses do not change it. Validate both arms even with a constant condition.
Standalone “value x = test then 1” remains unsupported even if x is unused.

## 3. Accepted language and representation decisions

### Semantics

Retain the frontend's branch union, nonoptional then-RHS rule and definite-LHS
defaulting rule (the checker warns, rather than errors, for a nonoptional LHS).
Do not modify grammar/model/library signatures to encode the
backend subset. Evaluate the condition once and only the selected branch.
Then yields null when false; else snapshots its left value once and evaluates
fallback only when that value is null.

Fusing then/else into a direct conditional requires a truly non-null then carrier.
A raw Java String result remains physically nullable despite nominal String type:
reject it as a then RHS unless explicitly narrowed, consistent with existing
nonnull consumption. It may be used as defaulting's LHS.

If branches may transport unchecked text into nullable storage. Derive physical
nullability from both branch carriers independently of nominal semantic type.
A nullable default fallback keeps the result nullable. Reject subsequent nonnull
consumption without narrowing; add no throwing fences or null-to-empty conversion.

Exists captures once. Bind the frontend's narrowed declaration only in its proper
scope; nested/shadowed bindings must not overwrite outer mappings. A frontend
null view in the else arm refers to the same snapshot, never a reread of the
mutable source or effectful invocation.

### Private representation

Retain long, boolean and java.lang.String and the private Program/nested-type
layout. Introduce typed expression regions: ordered evaluation statements plus
a value, with nested branch regions. Use local snapshot/result temporaries,
invocation-owned generated names and source locations. Frontend trees/models
must not reach the emitter. This selects no permanent library ABI.

Compose regions in source order. Preserve earlier operand values before a later
operand's region: receiver, first argument, second argument, call; likewise
arithmetic, concatenation and templates. Never hoist an untaken arm's prelude.
Keep &&/|| RHS regions lazy. A while-condition region runs on every test,
including after continue; preserve nearest-loop targets and M7 range/overflow
rules. Constructor arguments still complete before construction.

No Suppliers/lambdas, wrapper receivers, global scratch fields, Java numeric
boxing, fake Ceylon wrappers/descriptors or runtime imports. A Java ternary is an
optional optimization only after single evaluation and physical typing are proved;
it is not the general capture/defaulting strategy.

Keep source-map granularity: defining declarations/returns and caller statements
retain their locations; inserted region lines map to the originating expression
or condition with positive 1-based coordinates. Verify exact maps; no promise
of expression-level runtime stack remapping.

### Admission and publication

Preserve parsing, original-syntax admission, fresh semantic checking, typed
admission, emission and publication as separate phases. Inspect all supplied
declarations, unused functions, constant untaken arms and always-overridden bodies.
Rejected batches must not reach emission/javac/publication. Preserve located
diagnostics, generated-name and binary collision checks, dependency rechecks,
empty source/module/processor paths and nonreplacing publication.

## 4. Concrete acceptance application

The two-file [candidate](experiments/012-conditional-expressions/candidate/) has
an interface with a nullable-text method, computed inherited getter and conditional
scalar method, plus a concrete implementation and observable branch/read/argument
effects. Its [26-line oracle](experiments/012-conditional-expressions/candidate.expected.txt)
is exact, including the final newline after platform-newline normalization:

    read:ready
    ready
    read:none
    missing
    7
    condition
    then
    7
    operator
    else
    9
    fallback
    fallback
    present
    then-only
    none
    left
    nested
    right
    3
    false
    null-read
    empty
    default-read
    recover
    ok!

At the **M11 baseline**, the candidate did not execute on Fenix: parse and independent
typechecking succeed, compilation rejects original syntax. The handwritten Java
prototype matches this oracle and is explicitly representation evidence only.
Separate actual Fenix implementation/validation is recorded in
[history §12.3](../docs/history/milestone-12-conditional-expressions.md#123-implementation-and-validation-2026-11-12);
see the [review handoff](012-conditional-expressions-review-handoff.md).

Run from the root with fresh output paths (PowerShell):

    $env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
    $m12Java = "$env:JAVA_HOME/bin/java.exe"
    .\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
    & $m12Java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/012-conditional-expressions/candidate --out build/m12-acceptance --entry app::run specs/experiments/012-conditional-expressions/candidate/api/Caption.ceylon specs/experiments/012-conditional-expressions/candidate/app/run.ceylon
    & $m12Java -cp build/m12-acceptance/classes org.eclipse.ceylon.fenix.generated.Program
    & "$env:JAVA_HOME/bin/jar.exe" --create --file build/m12-acceptance.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m12-acceptance/classes .
    & $m12Java -jar build/m12-acceptance.jar

The separate production runner now passes these class/JAR acceptance obligations;
observed results are recorded in history §12.3. Production
acceptance must also copy compiler/source inputs to fresh directories, assert
stdout/exit exactly, inspect javap and jdeps, and execute class/JAR forms without
compiler JARs at runtime. Expect Program plus two nested source types, no added
helper/closure/bridge binaries, and java.base only.

## 5. Required coverage

| Group | Required evidence |
| --- | --- |
| Carriers | Both outcomes for all four carriers; Boolean singleton normalization; text/null in either arm; nullable/nullable joins; nested if/else-if; parenthesized paired primitives; standalone text then; nullable fallback stored and narrowed |
| Contexts/dispatch | Functions/methods/arguments/locals/assignment/returns/templates/arithmetic/if/while; scalar constructor arguments; class and inherited interface getters/defaults; overrides; aliases, two packages, repeated reads versus snapshots |
| Ordering | Receiver before two effectful arguments, conditional in each position; earlier simple argument captured before later region; left-to-right arithmetic/templates/concatenation; default LHS once; nested fallback chain; exists lexical shadowing; separate objects/invocations |
| Laziness/loops | Both arms, nested defaults, &&/|| skipped/taken RHS; untaken throwing arm; while reevaluation after continue, nested while/range transfers, break suppresses future condition work; no canonical UNTAKEN label |
| Abrupt completion | Explicit local Java utility throws in condition, exists input, default LHS, selected arm, receiver, first/second argument and fallback. Assert preceding trace, nonzero runtime exit and no later body/argument/AFTER. No Ceylon exception syntax added |
| Java null | Utility returns null/non-null unchecked String: if joins propagate physical null, default snapshots once, nullable fallback remains nullable; reject unchecked then RHS and nonnull consumption, accept explicit narrowing; no fences or duplicate calls |
| Valid exclusions | Standalone optional Integer/Boolean; numeric defaulting; reference-valued conditional/operator forms; unrelated unions/null-only results; multiple/negated/type/nonempty conditions; safe navigation/switch/let; generics, new properties/state/initializers, wider inheritance |
| Semantic diagnostics | Non-Boolean condition, optional then RHS, wrong return/assignment/call type, void arm, out-of-scope narrowed variable, unresolved names; retain frontend category/code where stable. Nonoptional text default LHS is a positive warning control, not a semantic failure |
| Rejection matrix | Unused declaration/no caller/no implementor/always-overridden body/constant untaken arm; same-file use before/after declaration; mixed batch with valid entry in both operand orders; API hooks prove barrier; CLI exit 1, empty stdout, no output/staging |
| Diagnostics/maps | Syntax/lexer and missing-input behavior retained; checker versus typed unsupported distinguished; positive locations and exact selected maps across files/returns/branches/callers/conditions; no exit 3/internal javac error/missing binding |
| Regression/infrastructure | Clean offline check and existing M1–M11 acceptance gates; replace only newly obsolete negatives, retain adjacent exclusions; actual source/declaration/member permutations; hostile names, every binary collision, dependency mutation/isolation and publication races/nonreplacement |

Keep original library ANY/JVM semantic evidence distinct. Bootstrap model success
is not native-body checking or runtime execution.

## 6. Small implementation checkpoints

1. Add typed expression regions and ordered composition behind existing syntax.
   Run existing effect/null/loop-transfer/interface checks; retain a runnable M11
   result with unchanged runtime inventory. Admit no new source syntax yet.
2. Admit Boolean if expressions with scalar/text joins in every existing expression
   context. Verify order, laziness, physical null propagation and excluded carriers
   with runnable synthetic controls.
3. Add scoped single text exists, text defaulting/then and paired primitive then/else.
   Inspect both arms before optimization. Pass the canonical oracle and throwing,
   null and loop-condition coverage.
4. Complete the rejection matrix, copied-distribution/class/JAR checks, maps and
   prior regressions; record evidence and source-preservation counts. Prepare an
   independent review handoff. Do not close or commit implicitly.

Checkpoint boundaries never authorize partially checked constructs. If boxing,
general references, new runtime inputs or semantic changes become necessary,
present a revised scope before expanding implementation.

## 7. Preservation and decisions

No production library source/API/package change or import is authorized by this scope.
Experiments pin upstream 060c4faecbcf0f334565832354683b4bb1d31e2c and preserve
bytes, paths, headers, language LICENSE and upstream NOTICE for attribution review.
Existing imports/provenance remain unchanged. Future copying must record exact
revision/path/license and adaptations, including any legacy compiler algorithms.
Report unchanged/adapted originals separately from synthetic acceptance and
complete executed closures (currently zero); do not rewrite bodies to fit this subset.

The user accepted these decisions together on 2026-11-12:

1. This scalar/text R3(a) slice instead of generic transport, state or wider graphs,
   including the explicit result/condition exclusions.
2. Private expression regions with current carriers and no runtime ABI/import.
3. Prerequisite-only success, with no promised complete original library closure.

No library API modification approval is requested or implied. Later unresolved
choices remain generic erasure/variance/bridges/reification, reference/optional
numeric conditionals, general condition lists/narrowing, initialization lifetime,
library layout/metadata, native binding and the first measured mixed-source closure.
Internal record names and temporary allocation details are routine implementation
choices; proceed without requesting approval again for the accepted scope.

JDK 25, independent Gradle, ordinary classes/JARs and explicit local inputs remain
mandatory. No CMR, JBoss, compiler fork, .car requirement, remote discovery or
build/runtime reliance on the sibling checkout or its outputs.
