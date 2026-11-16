# M23 investigation — original Comparable defaults

## 2026-11-16 Investigation and proposal

**Phase: proposed, awaiting approval.** Starting tree clean at `ed3915c78c3915e9ea33304869bd4a2b5d6219df`. Closed M22 runs eight bodies in six complete unchanged original files. Its independently verified 323-test result took 557.8027053 s, with matching production/build/fixture inputs to a 565.35895 s clean run. Those timings belong to M22. [Closure](milestone-22-comparison.md#2026-11-16-milestone-closure) · [Proposed spec](../../specs/023-comparable.md) · [Implementor handoff](../../specs/023-comparable-implementation-handoff.md).

| Candidate and observable caller | Actual requirements and cost relative to M22 | Gain / next use |
| --- | --- | --- |
| **Original Comparable named defaults**. `viewed(high).largerThan(low)` prints the compare marker once and returns true. | Moderate. M22 supplies the exact Comparison result and case identities. Existing interface defaults, Boolean negation and identity already suffice for the four expressions. Add the recursive input parameter, a checked Object-to-concrete input adaptation and directional selection of two pinned units. | Four bodies, one complete file. Opens ordering by named calls on user classes and supplies tested dispatch for later operator work. |
| **identity / noop**. `identity<String>("A")` returns A. `noop(marked("first"), marked("second"))` observes both effects in order. | Identity alone is cheapest but changes selection from whole units to individual owners in intact `functions.ceylon`. Its user equivalent already executes. The sibling noop introduces variadic `Anything*`, arbitrary argument evaluation and sequence/parameter representation. | One body, zero complete files for identity alone. Full selection would cover both declarations only after variadic semantics. |
| **Operators and algorithms**. `(1<=>2).string` gives smaller. `smallest<Integer>(3,2)` gives 2. | Scalar comparison needs a faithful producer of canonical cases. `largest` and `smallest` both use a recursively bounded generic function, `x!=x`, short circuiting and `y>x` or `y<x`. A scalar caller also needs generic primitive transport. `increasing` uses only `x<=>y` but shares a unit with curried comparators and Entry-based functions. | Scalar operator alone adds zero original bodies. The two extrema could add two whole files later. Current defaults yield four original bodies without deciding generic equality, native scalar adapters or partial-unit selection. |
| **Iterator<String>**. A user Once yields A, finished, finished. | Larger. Finished supplies the sentinel. Original Iterator has one formal method, with a covariant union result. Execution requires a single-evaluation union/narrowing protocol and a defined element domain. Supporting null or Finished as elements changes what consumers can distinguish. | One declaration-only file, zero algorithm bodies. Enables iteration; later Iterable algorithms add loops and further dependencies. |
| **General initializer expressions/effects**. Two `stop.string` reads after `object stop extends Signal(mark())` print init, stop, stop. | Nontrivial extension of M22's literal-only base argument. Reentrant, failing, and opposing case initializations need an explicit publication/error policy. | This valid user caller adds zero whole original files. It is unnecessary for every Comparable body. |
| **Arbitrary superclass state**. A Derived instance reads Base state initialized from its constructor input. | General inheritance needs constructor argument evaluation, base-before-derived ordering and member dispatch during initialization. Original `InitializationError` extends `AssertionError(description)`, and `ParseException` extends `Exception(message)`; these paths reach the language exception hierarchy and JVM native Throwable behavior. | A user inheritance slice alone provides no complete original exception execution. Useful for later exception work. |
| **Shared-library singleton ownership**. Two independently compiled consumers sharing a library loader return the same larger instance. | Larger artifact boundary. M22 deliberately owns each case per generated application and defining loader. Shared types must agree on physical identity, packaging, calls, visibility and dependency inputs across compilations. | Zero additional original bodies by itself. Needed for separately compiled libraries, unnecessary in one generated application. |

## Executed baseline probes

Windows, Temurin 25.0.4.1+1, Gradle 9.2.1. `.\gradlew.bat :cli:prepareCompiler --offline --console=plain` succeeded with all 14 tasks up-to-date. Probes used staged Fenix JARs only. Source fixtures, model probe, outputs and diagnostics are retained locally under ignored `build/m23-investigation-ed3915c/`. For a named case with a fresh destination, run from this root:

~~~powershell
$p = 'build/m23-investigation-ed3915c'
$case = 'comparable'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$p/$case.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/$case-fresh" "$p/$case.ceylon"
# For a successful control
java -cp "$p/$case-fresh/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The comparable fixture is the [exact proposed caller](../../specs/023-comparable.md#caller-and-observable-contract). All fifteen paired probes below received both source checks and compile attempts. All thirteen rejected compiles exited 1 with empty stdout and no output tree. Two controls compiled and launched with exit 0, empty runtime stderr.

| Case | Observation at closed M22 |
| --- | --- |
| Comparable original | Source check 0. Compile rejected satisfaction at 1:1, the interface view at 9:1, and a qualified expression at 13:11. |
| User Order | Source check 0. The [renamed checkpoint](../../specs/023-comparable-implementation-handoff.md) hit unsupported TypeConstraintList at 1:23. |
| Isolated bridge | `interface Sink<T> { shared formal String receive(T x); }` and `Printer satisfies Sink<Text>` checked. Its concrete `receive(Text x)` refinement failed the parameter-carrier guard at 4:5. |
| Working comparison/default dispatch control | A nongeneric Order formal returning Comparison and Boolean default `above(Integer n) => compare(n) === larger` ran on Rank(3). Output `smaller / true / false` for compare(4), above(2), above(3). |
| Original identity; original noop | Both checked. Identity hit unsupported read at 1:27. Noop reached the finite required callable signature guard at 2:21. |
| Operator; smallest | Both checked. `(1<=>2).string` hit CompareOp at 1:28. `smallest<Integer>(3,2)` hit unsupported read at 1:27. The additional algorithm dependencies above come from source inspection. |
| Effectful Signal; Once | Both checked. Signal(mark()) hit the literal argument restriction at 3:1. Once hit UnionType at 3:19 and IsCondition at 11:9. |
| Foreign; named alias; scalar view | All checked. `Foreign satisfies Comparable<Rank>` failed source-interface satisfaction at 4:1. A sole named `Order=Comparable` import failed at 1:26. `Comparable<String>` failed as a JVM type at 1:16. |
| Wrong argument | Both routes returned the frontend error at 3:45 that Other is not assignable to Rank for largerThan. |
| Working generic identity control | `T echo<T>(T x) => x;` ran on String and a source instance alongside M22 equal. Output `A / true / true`. |

Two additional source checks, each exit 0, covered receiver/argument effects on a skipped branch and an exact bound reference to a user override through the protocol view. These two were not compiled. No implementation, prototype backend, full suite or M23 runtime result is claimed.

A read-only Java probe of the staged checked model found `Other` is contravariant, its sole bound's declaration is the same Comparable and the applied argument is that same parameter. Rank's inherited formal parameter substitutes from Other to Rank. At lines 98, 104, 110, 116 the checked terms are respectively IdenticalOp, IdenticalOp, NotOp, NotOp. Each refers to the actual declaration of Comparable.compare and the appropriate language singleton (larger, smaller, smaller, larger). The formal result is Comparison. Metadata targets are Comparison, sort, max, min, largest, smallest and Object.equals. These metadata references cannot justify executable selection.

The original upstream Git blob at `060c4faecbcf0f334565832354683b4bb1d31e2c:language/src/ceylon/language/Comparable.ceylon`, the bundled bootstrap resource and its staged typechecker JAR entry were compared byte-for-byte. All three matched, **3,917 bytes**, SHA-256 `15d74d3dd293132164bee6de52cb6655f8bb4e8a4ea9d6c98148b988cb2d6a57`. Only this explicit provenance comparison read the sibling checkout. The four defaults need no native implementation. Current user and original source adaptations: zero.

## 2026-11-16 Approval and implementation candidate

The user approved [spec 023](../../specs/023-comparable.md) and requested the
milestone-workflow implementation/review/fix cycle, explicitly stopping before
closure or commit. M22 remains the latest closed milestone. The implementation
uses finite model-identity checks for the recursive protocol, direct concrete
self-applications, one Object input slot and checked entry recovery, ordinary
virtual defaults and explicit directional Comparable-to-Comparison selection.
The complete original Comparable resource and public API remain unchanged.

The exact proposed caller first passed a focused JVM run. A combined fixture
then exercised renamed Order/Ticket, the twelve predicate results, comparator
call counts, both evaluation/skip oracles, override dispatch and a closed bound
reference, and an independent concrete class. The first combined test's final
assertion counted four defaults while its renamed protocol added a fifth; the
runtime oracle already matched. Correcting that test assertion did not change
production behavior.

A required nested application probe exposed an admission hole: String's native
checked self-satisfaction could pass a direct-self proof inside
Box<Comparable<String>>. The proof now additionally requires the concrete
argument's inventoried executable source-class identity. The nested negative is
permanent. No frontend semantics, language source, library API or dependency
policy changed.

Before review, the evaluation fixture was tightened to the spec's exact silent
comparator trace (recv/arg/false). An in-progress clean invocation was safely
canceled at 166.4367085 s, exit -1; all test children stopped before another run.
It is archived under build/m23-validation/interrupted-attempt and supplies no
completion evidence. The corrected evaluation fixture passed its focused test.

### Clean evidence and measured feedback correction

The first completed clean offline command was:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

It passed all **328 fresh tests**, exit 0, with zero failures/errors/skips, but
**646.5844733 s** exceeded the budget by 46.5844733 s. This was not accepted as
budget completion. It regenerated and compiled every production/generator/
distribution output; all 26 actionable tasks executed. Before/after manifests
match exactly: 628 inputs, SHA-256
ad3e1e9976ed0eec8205ffdcbedbba625e3fd86213458734c6cb21d61567da7d.
Evidence is preserved in build/m23-validation/attempt-1/.

There was active worker CPU throughout, with no identified host stall. Relative
to the last M22 full run, summed testcase costs rose by 20.605 s in CLI,
47.361 s in JVM (15.469 s from the four new cases), and 12.404 s in typechecker.
This comparison does not isolate causation. A warmed 5,000-iteration probe
measured 0.046448 ms per Comparable checked-model verification and 0.005063 ms
per 3,917-byte SHA-256 operation; initial full checking took 2432.6333 ms. This
small probe does not establish cold bootstrap repeatability, but supplies no
evidence of a large verifier cost. See stage-cost-comparison.json,
jvm-cost-comparison.json and capability-cost.json.

Only test wiring changed afterward. ReferenceObjectCompilerTest now shares a
bootstrap among 13 already compatible typed singleton failures and among eight
identity declaration failures. All original source strings and required message
fragments remain. Four syntax singleton cases, two semantic singleton cases,
three semantic identity failures, the primitive call and both line-3
stringification errors stay separately observable. Every batched input has its
own source/package and must produce its own located unsupported error; callbacks
still prohibit emission/publication and output must remain absent.

JavaCheckingTest similarly groups five early Java-owner failures, three normal
argument failures, eight type-position failures and four String/void argument
failures by analysis phase. Every source independently requires a located ERROR;
analysis-completed expectations and unsupported-owner/origin assertions remain.
Named-argument, import-policy, JDK isolation and fresh model/identity checks retain
their separate invocations. No test, input, error cause or timeout was removed.

Focused checks passed: both affected JVM cases and all JavaChecking tests in
45 s; the final stronger per-source ERROR assertions passed JavaChecking again
in 24 s. Task discovery with --test-dry-run passed (discovery is not execution).
Measured focused costs fell from 22.333 to 6.390 s for singleton failures,
17.075 to 12.321 s for identity failures, and 51.303 to 23.349 s for JavaChecking.
These are different runs, not an exclusive-causation or repeatability claim.

### Final candidate

The final frozen manifest has 628 non-Markdown inputs, SHA-256
776f545624da6f0311b561e99e2ee72407dbed3572539d3dcc4171d70f0452ad.
Compared with the successful clean evidence, exactly two test Java files differ:
ReferenceObjectCompilerTest and JavaCheckingTest; no production/build/fixture
input, addition or deletion differs. Final completion uses the development
guide's test-only command, reusing the matching clean production evidence.
Final measured outcome is recorded in the linked
[development feedback](development-feedback.md) and
[review handoff](../../specs/023-comparable-review-handoff.md).
Independent review, closure and commit remain pending; no stage/commit occurred.

### Final validation result · 2026-11-16

The final test-only completion passed **328 fresh tests in 521.8754392 s**,
exit 0, zero failures/errors/skips (CLI39/JVM182/typechecker107), 78.1245608 s
below 600. All 323 prior testcase identities remain plus five; no input or
coverage was removed. Frozen before/after manifest and inventory match SHA-256
776f545624da6f0311b561e99e2ee72407dbed3572539d3dcc4171d70f0452ad.
The matching successful clean run above establishes production regeneration;
its over-budget result remains historical, not accepted timing evidence.

The supplemental staged CLI archive independently retained the exact ten-line
class-directory and executable-JAR oracle with empty runtime stderr, java.base
jdeps, generated Java, all four original mapped lines, four invokeinterface
comparator calls/lazy case reads and one concrete recovery checkcast. The timed
suite had already executed those behaviors. All seven original resources match
upstream and staged JAR bytes; zero source/native adaptations. No production
build/compiler path reads the sibling checkout; only explicit provenance checks
read upstream Git blobs. No OS-enforced network/filesystem trace is claimed.

Evidence is under build/m23-validation/, including final logs/JSON, XML/counts,
matched input manifests, exact two-test-file delta from clean, coverage delta,
preservation.json, oracle/, all-file candidate-files.json and the earlier
attempts. [Development feedback](development-feedback.md#2026-11-16-m23-comparable-implementation-and-feedback-budget)
and [review handoff](../../specs/023-comparable-review-handoff.md) provide the
review map. **Phase: implemented and validated; independent review pending.**
M23 remains open; closure/commit have not been authorized or performed.

## 2026-11-16 Independent review round 1

**CHANGES REQUIRED.** Baseline HEAD was ed3915c78c3915e9ea33304869bd4a2b5d6219df with an empty index diff. Independent enumeration and hashing matched all 754 candidate paths and sizes and both 628-input manifests. The candidate inventory digest was 99271daaee848df25ca44700c2bf2696edd6e0c35aa8e654e1f266234ec52d9e. Clean-to-final differences were confined to the two documented test classes. Source inspection confirmed per-source assertions and separate checks for distinct failure phases. The three XML report totals were 39/182/107 with zero failures, errors and skips. The 521.8754392 s result applies to this candidate.

The reviewer traced the bootstrap byte check and ownership on both checker routes, directed selection, member-root substitution, concrete recovery, direct satisfaction and nested application checks. All seven actual bootstrap resources matched the pinned upstream blobs and staged JAR entries byte for byte. The four mapped original lines and archived bytecode show a virtual compare and a lazy case read per default and one checkcast at the concrete entry. A staged CLI probe captured the recovered Rank argument in a lambda and printed true. A native String named comparison was rejected at 1:25. A probe using the open T as a receiver was rejected at 4:47. The focused probes are under ignored build/m23-validation/review-r1/.

1. **P2. Restrict recursive-protocol defaults to the checked Boolean type.** At ScalarLowering.java line 350, selfProtocol calls booleanType, which also recognizes singleton result types. The following valid Ceylon program compiled to a fresh output and printed true, though its protocol is outside spec 023.

   ~~~ceylon
   class Token() {}
   interface Order<in T> given T satisfies Order<T> {
       shared formal Token relation(T other);
       shared default \Itrue known(T other) => true;
   }
   class Rank() satisfies Order<Rank> { shared actual Token relation(Rank other)=>Token(); }
   shared void run(){print(Rank().known(Rank()));}
   ~~~

   Reproduce from the repository root with the staged classpath and a fresh destination.

   ~~~powershell
   $p = 'build/m23-validation/review-r1'
   java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$p/narrow-fresh" "$p/narrow.ceylon"
   java -cp "$p/narrow-fresh/classes" org.eclipse.ceylon.fenix.generated.Program
   ~~~

   Use checked type equality with the invocation's Boolean type in selfProtocol, as the pinned-unit verifier already does. Preserve singleton Boolean expression lowering. Add an independent source to the existing out-of-domain batch and require a located backend rejection before emission/publication. Check that the exact Boolean renamed and original defaults still run.

2. **P3. Preserve untouched lines in three documentation files.** Compared with HEAD, PLAN.md went from 29 CRLF among 425 lines to all 429 CRLF, docs/history/development-feedback.md from 283/1451 to all 1559, and docs/usage/jvm-execution.md from 64/230 to all 255. Ordinary git diff --stat reports 806, 2444 and 385 changed lines respectively, mostly unrelated to M23. Preserve the baseline bytes of untouched lines and apply the intended M23 documentation edits, including review records. Compare the ordinary diff with git diff --ignore-space-at-eol before handoff.

Fix the findings and validate the changed candidate for round 2. M23 remains open.

## 2026-11-16 M23 round-1 fixes and round-2 candidate

Round 1 returned CHANGES REQUIRED. Both findings are addressed; independent
verification is pending in round 2 of three. Closure and commit remain unauthorized.

P2: ScalarLowering.selfProtocol now compares the checked default result with
the invocation's Boolean type using isExactly. The general scalar Boolean
carrier predicate is unchanged. Two separate, well-typed source/package cases
for singleton \Itrue and \Ifalse results join the existing outside-domain batch;
each must produce its own located unsupported diagnostic before emission or
publication. The original Comparable and renamed exact Boolean protocol
positives remain. Three focused recursive tests passed in 12 seconds.

P3: untouched documentation lines are restored byte-for-byte against HEAD in
PLAN.md, development-feedback.md and jvm-execution.md. Final raw and whitespace-
ignored diff statistics agree, recorded in the fix evidence; no unrelated old-
line CRLF churn remains. Documentation writes were normalized after this record.

The only non-Markdown changes relative to the round-1 candidate are
ScalarLowering.java and GenericReferenceCompilerTest.java, with no additions or
deletions. delta-from-round-1.json records that exact inventory. Frozen before/
after manifests match **628 inputs**, SHA-256 626dc4f082c4b80bca7441bc27c9ce8a86712080d910e7a6be72eb23f12d3b0b.

A production admission change requires fresh clean completion, so this run
regenerated and compiled production/generator/distribution outputs and freshly
executed every participating test task:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

**328 fresh tests passed in 581.3234559 seconds**, exit 0, zero failures/errors/skips:
CLI 39, JVM 182, typechecker 107. Margin below 600 seconds: 18.6765441.
All 328 round-1 testcase identifiers remain; two independent singleton-result
source cases were added within the existing negative batch. No test, prior case,
timeout, worker or coverage was removed or weakened. Environment remains
Windows/ESPERANZA, Temurin 25.0.4.1+1-LTS, wrapper 9.2.1 and normal workers.

Evidence: build/m23-validation/review-fix-1/ contains completion.log/JSON,
focused.xml, counts/XML, exact manifests, delta-from-round-1.json, documentation
diff/restoration checks and the final all-file candidate-files.json. Previous
round-1 and over-budget evidence remains intact. The original seven pinned
resources and API/native code are unchanged. No staging, closure or commit occurred.

## 2026-11-16 Independent review round 2

**APPROVED. Both round 1 findings are resolved. M23 is awaiting user closure.**

The reviewer independently enumerated and hashed all 754 files against the round 2 manifest
(c69451466153279e227d3f91526034c1abe8135e657f7210ed89cc4640b6df8c).
All 628 non-Markdown inputs matched the before/after clean-run manifests
(626dc4f082c4b80bca7441bc27c9ce8a86712080d910e7a6be72eb23f12d3b0b).
The lowerer and its generic reference test were the only changed implementation inputs since round 1.
The fresh clean offline wrapper completed 26 tasks in 581.3234559 seconds, exit 0.
Independent XML totals were CLI 39, JVM 182 and typechecker 107, with zero failures, errors or skips.

For P2, the recognizer now compares a default's checked return type with its unit's exact Boolean type.
The broader scalar expression carrier is preserved. Independently compiled variants of the round 1
reproducer through the staged CLI. Both singleton result variants passed standalone typechecking,
then returned compile status 1 with located errors at 2:1 and 6:38 and absent destinations.
The same program declaring Boolean passed typechecking, compilation and execution, printing true.
Fixtures are under build/m23-validation/review-fix-1/independent/. Reproduce each with the commands
in round 1 and a fresh output directory. The two independent permanent negative cases test the same
boundary for unused declarations. For P3, raw and whitespace-ignored git numstats matched exactly
before verdict edits in all three affected files (PLAN 8/6, development feedback 152/0, usage 27/2).

The review records update PLAN, this history and the reviewer handoff. The post-verdict inventory
is build/m23-validation/review-fix-1/post-verdict-files.json. The implementation remains uncommitted.

## 2026-11-16 Milestone closure

The user explicitly authorized "close and commit" after independent round 2
returned APPROVED. M23 is closed within [spec 023](../../specs/023-comparable.md).
Both findings are independently verified as resolved; earlier pending statements
and earlier validation attempts remain historical evidence.

Before closure, HEAD was ed3915c78c3915e9ea33304869bd4a2b5d6219df and the index
was empty. Complete enumeration matched all 754 post-verdict paths, sizes and
hashes, including seven additions and zero deletions. The reviewer inventory
SHA-256 is 08001b9857e0ec2ec6bf2887cfd03705e5ed771bf8908548400b1d17fe62462b.
All 628 non-Markdown inputs match the clean before/after manifests, SHA-256
626dc4f082c4b80bca7441bc27c9ce8a86712080d910e7a6be72eb23f12d3b0b.
The closure-verification.json record preserves that match. Closure changes only
documentation; the staged implementation is checked against the reviewed inputs.

The accepted clean offline command passed 328 fresh tests in 581.3234559 seconds,
exit 0, zero failures/errors/skips: CLI 39, JVM 182, typechecker 107. All 26 tasks
executed, including regeneration, compilation, distribution and real packaged
programs. Matching validation is reused for documentation-only closure.
[Round-2 approval](#2026-11-16-independent-review-round-2) and
[validation](development-feedback.md#2026-11-16-m23-round-1-fixes-and-round-2-candidate)
provide the independent verdict and reproducible command/environment.

The complete unchanged Comparable unit adds four original bodies, bringing the
demonstrated total to twelve bodies in seven complete unchanged files within the
admitted domains. Its directional Comparison dependency, named default dispatch,
exact recursive protocol and checked erased input boundary are established.
No library source/API/native adaptation or production dependency was introduced.
General F-bounds, wider variance, scalar/native protocol execution, operators,
algorithms and permanent library ABI remain separate decisions.
