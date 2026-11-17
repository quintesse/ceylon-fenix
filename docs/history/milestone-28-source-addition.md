# M28 investigation — source-defined addition

## 2026-11-17 Proposal awaiting approval

Initially clean HEAD `3ba7cebb3e933a0c07572d1a252ced7bad166fa2`. [M27 closure](milestone-27-comparing.md#2026-11-17-milestone-closure) verified 20 original bodies, ten complete unchanged files and three additional intact files with selected owners. M27 executes chained comparators with a private immutable pack of listed callbacks. Its 340-test clean completion took 560.7036033 seconds, exit 0. [Proposed M28 contract and caller](../../specs/028-source-addition.md) · [Implementor checkpoints](../../specs/028-source-addition-implementation-handoff.md).

| Candidate and observable result | Dependencies and cost from M27 | Follow-on value |
| --- | --- | --- |
| **Summable and plus on source classes.** Add two Piece values through a retained original function, dispatch through a Summable view, and preserve a returned Choice by identity. | Moderate. Needs one invariant self-case interface, one virtual slot consuming and returning its parameter, a bounded generic body and checked operator dispatch. Existing erased protocol parameters, covariant results, function values and source-class representation provide most of the machinery. | Two complete original units, one executable body. Opens user-defined addition and prepares other self-result protocols without starting native numeric representation. |
| **Original any/every/count on Boolean streams.** Observe short circuiting and count true elements. | Larger from M27 despite the simple loops. Each accepts one iterable `{Boolean*}` value. M27's pack is produced by a sequenced positional formal and its direct traversal is restricted to callbacks. Braced stream enumeration needs correct lazy evaluation across traversals; eagerly materializing expressions would observably break any/every. A general protocol route also needs Iterator's union/sentinel and a Boolean carrier. | Three algorithm bodies and a greater step toward collection execution. Good reason to fund genuine iterable production/consumption as its own milestone. |
| **Native String comparison keys.** Run `comparing<String>(increasing<String>)` on real strings. | Moderate, with a native representation decision. String already travels as non-null text; the open original ordering algorithm currently calls a slot on an emitted source class. Needs a checked witness or native bridge producing genuine Comparison cases and preserving existing source dispatch. | Broader use of existing comparators, no new original algorithm or file. |
| **Original noop.** Evaluate heterogeneous arguments, including a side effect and null. | Smaller for a direct call with discarded values, larger for ordinary user-defined `Anything*` whose body can observe the arguments. Existing pack is typed to comparison callbacks and its factory requires a second list. | Completes the partially executable functions.ceylon; noop's body is empty. Offers less evidence for generic virtual dispatch or real iteration. |
| **Original times or sum.** Multiply two values or fold a stream. | Larger. `times` requires `Numeric<T>`, which satisfies Invertible and Multiplicable; Invertible inherits Summable and defines minus via addition/unary negation. The JVM body of `sum` requires a nonempty stream, iterator, Finished, scalar type tests, native fast paths and StringBuilder. | Natural arithmetic follow-ons, with substantially more dependencies than binary addition. |

Select plus and Summable together. Summable alone has no method body. The source of plus is exactly `x+y`, so a checked virtual addition path is required for the original function. A private erased virtual slot permits one emitted generic body across distinct source implementations. Native String/Integer witnesses would require an additional representation decision. Choosing the iterable candidate instead would prioritize lazy streams and iteration over a smaller complete algorithm. Neither scope has been approved.

### Executed on closed M27

Windows PowerShell, Temurin 25.0.4.1+1-LTS, Gradle wrapper 9.2.1. Ran `.\gradlew.bat :cli:prepareCompiler --offline --console=plain`, exit 0, 14 tasks up-to-date. Used staged Fenix JARs and the source launchers for the following probes. Every rejected compile below exited 1 with empty stdout and no fresh destination.

| Source | Observed |
| --- | --- |
| Spec caller | Checker exit 0. Compile rejects the alias at 1:26, both satisfactions at 2:1/8:1, the view at 12:1 and the saved generic reference at 14:18. |
| Concrete control | Replaced the generic protocol with a nongeneric Joiner, used its virtual join through the view and a concrete pair function value, and returned the Choice argument from an ordinary concrete method. Generated classes and JAR both returned 0, empty stderr and the exact 17-line spec output. Jar creation succeeded; jdeps returned only java.base. This isolates caller order, virtual calls, text/identity and packaging. |
| Renamed ordinary generic function | Replaced the import with `T add<T>(T x,T y) given T satisfies Summable<T> => x+y;`. Checks. Compile rejects the constrained function at 1:1, before admitting the operation. |
| Renamed Merger protocol | The snippet in handoff checkpoint 1 checks. Compile rejects constraints at 1:1 and the parameter-carrier bridge at 2:39. |
| Isolated operand and bound method | A concrete `Choice()+y` and a saved `Piece(Piece) f=viewed(left).plus` each check. With the genuine protocols unavailable for execution, the respective backend sites also report unsupported scalar operands (12:52) and unsupported qualified member expression (12:83). An early compact spelling of the Choice assertion failed parsing; the final probe binds the sum to a local before its identity check. |
| Wrong argument, foreign self case, lookalike | Checker and compiler both reject Choice for Piece at 12:51, foreign application of Summable<Piece> at 12:27, and `Fake()+Fake()` at 2:29 despite a user member named plus. All three are semantic errors. |
| Domain limits | `plus<String>("a","b")`, returning `plus<T>` with an open bound, and `Box<T> satisfies Summable<Box<T>>` instantiated on String all check. Compile rejects the top-level native call at 1:27, the open function at 1:1, and the generic class satisfaction at 1:1. |
| Alternatives | `any({ marked(true), marked(false) })` checks and compilation rejects SequenceEnumeration at 2:31. `noop(mark(),"hello",null)` checks and compilation rejects the variadic callable at 2:21. `comparing<String>(increasing<String>)("a","b")` checks and compilation rejects the native ordering witness at 1:45. Numeric/stream implementation costs in the table come from source inspection. |

A Java probe in the checker's semantic package loaded a fresh bootstrap from staged JARs. It found one syntactic case type, model cases `[Other]`, `Summable.getSelfType()` denoting Other, and the reverse `Other.getSelfTypedDeclaration()` denoting the original interface. The formal and top-level plus resolve to distinct declarations. The formal's parameter and result both denote Other. Both recursive bounds resolve to the same original Summable with their respective declaration's parameter. The top-level body is a real SumOp at 17:12; the two reads resolve to the function's x and y and its result denotes Value.

Compared exact bundled bytes, staged typechecker JAR entries and `git show` at upstream `060c4faecbcf0f334565832354683b4bb1d31e2c:language/src/ceylon/language/`. All three copies matched for each file. Only this explicit provenance read needed the sibling.

| Resource | Bytes | SHA-256 |
| --- | ---: | --- |
| plus.ceylon | 712 | `482d6b935482e5b4214ba1752a3db3fe91af53514e4b99f8ae4bfbd907073dc8` |
| Summable.ceylon | 1,936 | `24db457adcf25064cdf37e0f2c4d93ace21094122efcd298f687ef5d683812d9` |

### Reproduction

From ceylon-fenix, save the first Ceylon block of spec 028 as the source below. For the concrete control, replace the import with `interface Joiner { shared formal Piece join(Piece other); }`. Have Piece satisfy Joiner and rename its actual to join. Give Choice a plain `shared Choice choose(Choice other) => other;` and no satisfied interface. Return Joiner from viewed. Define `Piece pair(Piece x,Piece y) => x.join(y);` and assign `both=pair`. Translate the two source additions and the named protocol invocation in run to calls of join, and replace the Choice call with `Choice().choose(picked)`. These substitutions are only for reproducing the baseline control.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$p = 'build/m28-investigation-3ba7ceb'
$source = Join-Path $p 'original.ceylon' # use control.ceylon for the runnable control
$out = Join-Path $p ('probe-' + [Guid]::NewGuid())
java -cp 'cli/build/parser/lib/*' cli/typecheck.java $source
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $source
# After a successful control compile
java -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out/classes" .
java -jar "$out/app.jar"
jdeps --print-module-deps "$out/app.jar"
~~~

The ignored investigation directory retains individual inputs, commands in `probe.py`, per-probe JSON (stdout/stderr, status and destination), generator, and the runnable control. Reproduce the model and provenance observations locally with:

~~~powershell
javac -cp 'cli/build/parser/lib/*' -d $p "$p/Owner.java"
java -cp "$p;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.Owner
python "$p/pins.py"
~~~

No production, build, test, fixture or original library input changed. No full suite ran for planning. M27's run left 39.2963967 seconds to the 600-second limit. The handoff uses existing test families and the existing class/JAR launch; final M28 completion still requires its own unfiltered clean run on frozen inputs.

## 2026-11-17 Expanded Numeric investigation

The user preferred the complete original Numeric interface and its parents. This supersedes the addition-only proposal above. The [revised proposal](../../specs/028-numeric-hierarchy.md) and [handoff](../../specs/028-numeric-hierarchy-implementation-handoff.md) await approval. The earlier proposal, examples and probes remain historical. Baseline and JDK are unchanged.

Source inspection found exactly four interface units. Numeric directly satisfies Invertible and Multiplicable; Invertible separately satisfies Summable. The declared operations are Summable.plus, Invertible.negated and default minus, Multiplicable.times, and Numeric.divided. Only minus has an implementation. Numeric does not satisfy Comparable or its downstream children Number, Integral or Exponentiable. Documentation links to Integer, Float, String, Number, infinity and Integral.remainder introduce no executable dependencies. In the source checker both unary signs require Invertible. Separate upstream reference-source inspection of `ExpressionTransformer.transformOverridableUnaryOperator` confirms unary positive returns the evaluated operand at its self type.

| Choice from closed M27 | Observable gain and cost |
| --- | --- |
| Earlier addition-only scope | Two complete units and one body. Misses inherited methods, multiplication, subtraction and division. |
| Four complete hierarchy units | Implements all four formal obligations and executes the inherited subtraction body. Adds a self-typed getter, an open default with virtual calls, transitive self-bound substitution, two disjoint parent interfaces, and dispatch through their views. Four more complete units and one body. |
| **Recommend the hierarchy plus original top-level plus and times** | Retains the first proposal's useful direct/callable addition client. The top-level times adds a second pinned one-expression function and tests a materially different bound: Numeric rather than Multiplicable. Both use the same checked call/reference mechanism. Six more complete units and three bodies (target 23 bodies, 16 complete unchanged units and three intact selected-owner files). |
| Native numeric inputs or downstream protocols | Generic native witnesses must bridge to the same virtual body from primitive/native carriers. Number introduces ordering, Integral requires further protocols and remainder, and Exponentiable adds a second type parameter and power. These are larger separate choices. |

### Additional executed probes

All probes used the same staged Fenix JARs on the closed M27 baseline, fresh destinations and the check/compile/launch commands above. Each rejected compile returned 1, empty stdout and absent destination.

| Source | Observation |
| --- | --- |
| Exact revised spec caller | Checks, exit 0. Compile rejects imports at 1:26 and 1:36, Numeric satisfaction at 2:1, and the four unadmitted views beginning at 15:1. |
| Concrete control | Replaced the four view types with Whole, removed protocol satisfaction, used ordinary methods/getter for each operation, implemented subtraction as `this.join(y.negated)`, and bound the multiply function value to a concrete method-calling function. Both classes and JAR ran the exact 21-line oracle, exit 0 with empty stderr; jdeps reported java.base. This control exercised ordering, arithmetic and packaging. The original hierarchy/default has not run on M27. |
| Renamed four-interface hierarchy | `numeric_renamed.ceylon` checks. Compile rejects the four constrained declarations at 1:1, 2:1, 6:1, 7:1 and concrete parameter-carrier refinement at 11:5, 13:5, 14:5. Its user default invokes combine on this and inverse on the argument. |
| Override and generic function | A second class Pick overrides minus and returns its right argument from subtraction on a Numeric<Pick> view. Checks, fails on satisfaction and view. A renamed generic two-argument product with the Numeric self-bound also checks; compile rejects the constrained function at 19:1. |
| Missing declaration and native witness | Omitting divided while implementing all inherited formals fails check and compile at 1:1 with the missing-formal diagnostic. `times<Integer>(6,7)` checks but compile rejects its unselected owner at 1:25. |
| Remainder and power | For the spec's Whole, `x%x` and `x^x` both fail source checking at 19:44. The former requires Integral, the latter Exponentiable. Compile reports the same Integral diagnostic for remainder and the existing syntax guard for PowerOp at that location. |

The fresh Java bootstrap probe printed the four exact model-parent lists and verified invariant self parameters, their reciprocal self-owner links and the parent substitutions. It resolved the unchanged subtraction body to a SumOp at 43:48 with result Other, a This of type Invertible<Other> at 43:48, and a NegativeOp at 43:55 on the actual parameter read at 43:56, both typed Other. These types require the original default to call a real inherited slot on this and a real getter on the supplied argument.

The six bundled parser resources matched their staged JAR entries and the corresponding files at upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`. The plus/Summable pins are recorded above; the four additional exact byte counts and hashes follow.

| Resource | Bytes | SHA-256 |
| --- | ---: | --- |
| Invertible.ceylon | 1,524 | `d9571ac6326bc60e97fbac775a03b3bb53d6ac879616f0b7bb2b836caa189764` |
| Multiplicable.ceylon | 1,805 | `9ec1121c8d918f9fff5b8ead086355f848d78b7054df52182a2f0c99dff38067` |
| Numeric.ceylon | 2,983 | `f2f8f8cf82be1b70b2cbcc9a5446ed1526d808052e4f131fc6d8bd8b3a6074d0` |
| times.ceylon | 720 | `afdf9f97e1b69758be8b6cfbf6ed4987bda1777ff3cfa8d882fe1c34458a954f` |

To reproduce, use the revised spec Ceylon block as `numeric.ceylon` in the earlier check/compile commands, and `numeric_control.ceylon` for class-directory/JAR commands. The ignored local investigation directory retains the exact sources, sample/control generator, per-probe process JSON, Java model probe and provenance script:

~~~powershell
$p = 'build/m28-investigation-3ba7ceb'
python "$p/numeric-samples.py"
foreach ($name in 'numeric','numeric_control','numeric_renamed','numeric_override','numeric_power','numeric_remainder','numeric_missing','numeric_scalar','numeric_generic') {
    python "$p/probe.py" $name
}
javac -cp 'cli/build/parser/lib/*' -d $p "$p/NumericOwner.java"
java -cp "$p;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.NumericOwner
python "$p/numeric-pins.py"
~~~

Only planning documents changed. No completion suite ran for this revision. The normal unfiltered clean run under 600 seconds remains an implementation requirement with 39.2963967 seconds of historical headroom.

## 2026-11-17 Approved Numeric implementation

The user explicitly approved the revised complete Numeric scope, including its four original interface units, inherited minus body, all six operators and original plus/times clients. Implementation is in progress against M27 `3ba7cebb3e933a0c07572d1a252ced7bad166fa2`; no library API or native representation changes are authorized or required.

### Implementation checkpoints and frozen candidate

The renamed Join/Opp/Product/Operations hierarchy compiled and ran its inherited
ordinary named-call default, returning the supplied instance by identity. The
exact revised spec program compiled and executed the complete 21-line trace.
No copied original resource, native implementation, API or dependency changed.

`VerifiedNumericUnit` authorizes the four actual original interfaces after
whole-resource byte pinning and invocation-local self/parent/member/default AST
verification. Separate plus/times verified handles retain the actual top-level
owners and bodies. Detached check results keep no trusted capabilities.

The backend inventories bounded invariant self shapes independently of source
order and proves concrete witnesses through exact typed supertypes. Original
operators dispatch through real virtual slots/getters; original inherited minus
runs once on its owner and class overrides remain virtual. Existing private
erased input/result recovery, Java covariant bridges and expression sequencing
supply the representation, without introducing fake semantic declarations or
runtime protocol implementations. Comparable's prior contravariant path remains.

Owner selection follows executable parent edges, including import-only demands,
while documentation metadata is inert. The six original resources contribute
three real bodies: Invertible.minus and top-level plus/times. Cumulative target
is 23 original bodies in 16 complete unchanged files and three intact files with
selected owners. Native witnesses, downstream protocols, arbitrary F-bounds and
overlapping diamonds remain outside this approved scope.

Focused commands, sequentially from ceylon-fenix on Temurin 25:

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.completeOriginalNumericBodiesAndExactReferencesExecute' :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain
~~~

The full affected family passed 25 JVM and three typechecker tests in 1m24s. The
final explicit ancestor-bound-reference fixture and real CLI case passed in 21s.
Earlier focused failures were test fixture/count mistakes (declaration locations,
entry included in function count, interface identity narrowing, reserved alias,
standalone arithmetic statement and newly added handle count); each was corrected
before freeze. No tests were disabled and no deadline increased.

Frozen implementation/build/test/fixture inventory:
`build/m28-validation/inputs-before.json`, 631 inputs, SHA-256
`4de0a173acc8c65d83c196bd855a8168466caba52210c6128d4697b660509cab`.
The matching after inventory covers the same inputs; later Markdown edits only
record status and evidence and are included by the full candidate inventory.
The required single timed clean offline completion began after this freeze.

### 2026-11-17 Completion and review candidate

**Implementation complete; awaiting independent review (round 1 not started).**
No self-approval, milestone closure or commit is claimed. The user-approved
[spec](../../specs/028-numeric-hierarchy.md) and
[review handoff](../../specs/028-numeric-hierarchy-review-handoff.md) define the
candidate and review focus.

From ceylon-fenix on ESPERANZA, Windows 10.0.26200.0, PowerShell, Temurin
25.0.4.1+1-LTS (`JAVA_HOME=C:\Users\tako\.jbang\currentjdk`), wrapper 9.2.1,
provisioned dependencies, timed wrapper invocation through exit:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$completionExit = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$completionExit
~~~

Observed **518.994299 seconds, exit 0**, all 26 actionable tasks executed.
All 345 tests executed freshly: CLI 39, JVM 199, typechecker 107; zero failures,
errors or skips. Model has no test sources. Parser/tree generation and compilation
ran cleanly. The invocation included real CLI and packaged-program execution.
It leaves 81.005701 seconds below the 600-second limit. This is the single
completion command for these frozen inputs; no predecessor gate, exclusion,
filter, coverage reduction or deadline increase was introduced.

Coverage delta against M27: five added Numeric behavior test IDs and no removed
IDs. Existing ownership/pin/detached tests now cover the four protocols and two
clients; the maintained real Comparable CLI fixture executes the full 21-line
Numeric trace in both classes and JAR. Named operations, ancestor recovery,
overrides, exact bound references, explicit/inferred generic calls and multiple
witness types execute. Independent error causes remain located and observable;
five runtime-failure paths prove evaluation/exception order and source origins.

`build/m28-validation/inputs-before.json` and `inputs-after.json` match byte for
byte: 631 implementation/build/test/fixture inputs, SHA-256
`4de0a173acc8c65d83c196bd855a8168466caba52210c6128d4697b660509cab`.
The final `candidate-files.json` includes779 tracked/nonignored paths, nine
additions and zero deletions against M27, with Markdown status/evidence included.
`build/m28-manifest.py` regenerates the inventories. The tracked diff is retained
as `candidate.patch`; the manifest also inventories all nonignored additions.

Preservation is separate from execution: all 200 bundled original resource streams
match M27 Git blobs and the freshly staged typechecker JAR, recorded individually
in `resource-pins.json`. Earlier pinned upstream comparisons establish their
source revision; M28 changes none. There are zero original Ceylon, public-library
API or native adaptations. Executed originals add Invertible.minus, plus and
times: 23 bodies in 16 complete unchanged files and three intact selected-owner
files. The six resource byte counts/hashes and adaptation rationale are in
[IMPORTS](../../IMPORTS.md#m28-complete-numeric-hierarchy-and-arithmetic-clients).

A copied Fenix launcher/JAR distribution with no legacy sibling compiled the
full Comparable/Numeric fixture, then ran classes and executable JAR with exact
stdout, empty stderr, exit 0 and `jdeps` reporting only java.base. `standalone.json`
records commands, results, copied-library hashes and the isolated cwd. The
production/build configuration contains no sibling-checkout reference; bootstrap
continues reading its own classloader resources. No legacy artifacts were used.

Evidence under `build/m28-validation/`: raw `clean-completion.log`, stopwatch and
environment `completion.json`, copied CLI/JVM/typechecker XML, `counts.json`,
`test-identifiers.json`, `test-identifier-delta.json`, focused XML, before/after
implementation manifests, full candidate manifest, preservation and isolated
results. Standard reports remain each module's `build/test-results/test/` and
`build/reports/tests/test/`. Reproduction helpers are `build/m28-report.py`,
`build/m28-resources.py` and `build/m28-standalone.py`.

## 2026-11-17 independent review round 1

**CHANGES REQUIRED (1 of at most 3 rounds).** Reviewed the uncommitted
779-path candidate `4a2feacf1e333e975e9604a7f29a8c212c811e3bb08bbf3e963561156756c0c5`
against closed M27 `3ba7cebb3e933a0c07572d1a252ced7bad166fa2`.
Independently rehashed all full and frozen paths, including additions/deletions:
both 631-input freeze manifests match `4de0a173acc8c65d83c196bd855a8168466caba52210c6128d4697b660509cab`.
Recounted live XML: 39 CLI + 199 JVM + 107 checker, no failures/errors/skips.
Reused the recorded clean offline completion (518.994299 s, exit 0, 26 tasks
executed), inspected the preservation/isolation evidence and the original
owner verification, exact substitutions, virtual dispatch and source-map tests.

Additional real CLI probes in `build/m28-validation/review1/` confirmed a
direct Invertible witness through its inherited plus bound reference, minus and
unary positive (stdout: recv/true/true/true). Callable-shaped protocol/client
parameters, an unused projected local, a widened plus function result and an
overlapping ancestor graph all failed with located errors before publication.

**P2: renamed self protocols admit an additional enumerated constraint.**
At `ScalarLowering.java:495`, `numericRole` checks the interface's case list
and the self parameter's satisfied types, but omits the parameter's own case
list. This admits a different constrained interface shape outside spec 028.
The real compiler published this program and it printed true:

~~~ceylon
interface Restricted<T> of T given T of C|D satisfies Restricted<T>{shared formal T mix(T x);}
class C() satisfies Restricted<C> {shared actual C mix(C other)=>other;}
class D() satisfies Restricted<D> {shared actual D mix(D other)=>other;}
shared void run(){C c=C();print(c.mix(c)===c);}
~~~

Reproduce with the displayed source saved to `extra-case.ceylon`, using
`java -cp "cli/build/parser/lib/*" cli/compile.java --entry run --out fresh-out extra-case.ceylon`.
Observed exit 0; expected a located unsupported diagnostic, exit 1, no
destination. Require no extra case constraint on the parameter in the
structural classifier (keep the interface's own required `of T`). Add an
independently attributable negative in the existing arithmetic rejection
family, exercise the ordinary renamed positive control, then rerun timed
clean offline validation on the new frozen inputs. Resume with the implementor;
return the corrected candidate for independent round 2. No closure or commit.
Review documentation does not alter frozen inputs; the post-verdict path
inventory is `build/m28-validation/review1/post-verdict-files.json`.

## 2026-11-17 round-1 fix and round-2 validation

Addressed the round-1 P2 within the approved scope. `numericRole` now rejects
nonempty `TypeParameter.getCaseTypes()` in addition to its existing exact
recursive satisfied-bound check. This does not change the interface's required
`of T` case list. The reviewer's Restricted/C/D source is an independently
attributable unused-declaration negative in the existing arithmetic rejection
family: it must report a located UNSUPPORTED diagnostic before emission or
publication. Existing projected and stronger-bound negatives remain active.

Focused rejection, renamed hierarchy in both source orders, and complete
original Numeric success passed (three tests, 15 seconds). The only frozen
input differences from the reviewed candidate are ScalarLowering.java and
GenericReferenceCompilerTest.java; no input additions/deletions. Frozen 631-input
identity is `b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`;
`build/m28-validation/round2/round1-input-delta.json` records both hashes per
changed file. No library, native, build or fixture input changed.

### First corrected-candidate clean attempt and bounded diagnosis

The same required clean offline command executed all 26 tasks and passed all
345 tests (39 CLI, 199 JVM, 107 checker; zero failures/errors/skips), but took
**609.3614005 seconds**, exit 0: **9.3614005 seconds over budget**. It is
functional evidence, not accepted completion evidence. All prior round-1
results/review remain intact. This attempt is preserved in
`build/m28-validation/round2/` with raw log, stopwatch/environment JSON, copied
full XML/counts/IDs, preservation, before/after inventories and probes.

Before any retry, compared actual XML durations against the 518.994299-second
round-1 run. CLI class-time sum increased 8.912 seconds; JVM class-time sum
increased 156.798 seconds across two workers; checker sum changed -0.014 seconds.
Unrelated families slowed too: JavaInterop 70.072 to 100.757 seconds,
GenericCallable 49.383 to 69.927, InterfaceImplementation 34.068 to 50.365;
GenericReference changed 71.060 to 100.772. `timing-comparison.json` contains
all classes. This distribution does not isolate the slowdown to the new guard
or negative case.

A bounded post-run host snapshot found about 39 GB free memory and no disk
queue. It cannot establish the historical cause. One unaffected focused
InterfaceImplementation family then passed eight tests: 40.397 class seconds,
42.5467369 wrapper seconds, down from 50.365 class seconds in the slow full run
but still above the prior 34.068. This used one active test worker, so it is
not a controlled measurement of the full two-worker phase. The improved
throughput is consistent with a transient phase slowdown; no cause is claimed
as proven. Logs/XML and metadata are in `round2/host-probe/`; host snapshot is
`host-after-run.json`. No unrelated process was killed, machine configuration
changed, deadline increased, coverage removed or input modified.

On this bounded evidence, the coordinator authorized one monitored identical
clean retry, preserving all attempts and the 600-second requirement. Its
separate evidence directory is `build/m28-validation/round2/retry1/`; the
before inventory remains the same 631-input identity above. Completion remains
open until this exact candidate has a matching under-budget result.

The corrected staged real CLI independently rejected the reviewer's source:
exit 1, empty stdout, located error at extra-case.ceylon:1:1 and absent fresh
destination (`round2/extra-case-probe.json`). All 200 original streams still
match baseline and fresh JAR with zero adaptations, and the copied Fenix
classes/JAR isolation probe passed exact output, empty stderr and java.base-only
dependencies with no legacy sibling (`round2/resource-pins.json`,
`round2/standalone.json`). These are functional/preservation evidence; they do
not replace the timing requirement.

### Accepted corrected-candidate completion and round-2 handoff

The coordinator-authorized identical retry passed the unchanged required command:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Measured wrapper invocation through exit: **594.3109416 seconds, exit 0**,
all **26 actionable tasks executed**. All **345 tests executed freshly**:
39 CLI + 199 JVM + 107 checker, zero failures/errors/skips. Clean regeneration,
compilation, real CLI processes and packaged-program runs participated. This
matching result is below 600 seconds by **5.6890584 seconds**. It is the accepted
completion evidence for the corrected candidate. The earlier 609.3614005-second
attempt remains recorded as over budget; no limit, coverage or frozen input was
changed between attempts. The timing margin remains small.

Before/after retry inventories match exactly: 631 inputs, SHA-256
`b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`.
No test IDs were added or removed from the reviewed 345-test suite. Coverage
adds one independently attributable extra-case-bound negative within the
existing rejection family; all ordinary renamed/original positives remain.
All 200 original source streams again match baseline and the freshly built JAR,
with zero original/native/API adaptations. The identical corrected source inputs
already passed the exact real CLI rejection and copied-distribution isolation
probes recorded above; those matching results are reused without further probes.

Current completion evidence is under `build/m28-validation/round2/retry1/`:
`completion.json`, `clean-completion.log`, copied module XML, `counts.json`,
`test-identifiers.json`, `test-identifier-delta.json`, `resource-pins.json`,
`monitor.jsonl`, before/after inputs and final `candidate-files.json`. The full
candidate inventory covers all 779 tracked/nonignored paths, nine additions and
zero deletions against M27, including current documentation. Its tracked diff
is `candidate.patch`. Regenerate using `build/m28-round2-retry1-manifest.py`;
report/resource helpers have the same prefix. The full first corrected attempt,
host diagnosis/control, source-launcher rejection and isolation remain in
`build/m28-validation/round2/`; round-1 evidence remains at its original paths.

**Ready for independent round 2 of 3**, with the sole round-1 finding addressed
and awaiting independent verification. No self-approval, closure or commit.
See the [updated review handoff](../../specs/028-numeric-hierarchy-review-handoff.md).

## 2026-11-17 independent review round 2

**APPROVED in round 2 of 3. M28 awaits user closure.** The sole round-1
finding is fixed. The classifier rejects cases attached to the self parameter
while admitting the required interface case. The rejection family now
identifies the restricted protocol in an unused source unit.

The reviewer repeated the original CLI reproduction against freshly built
JARs. The extra `of C|D` produced an unsupported error at line 1, column 1,
exit 1, empty stdout and an absent destination. Removing just that clause
compiled successfully, and the positive program printed `true` with exit 0
and empty stderr. Both inputs are under
`build/m28-validation/round2/review2/`.

The reviewer matched every path and hash in the pre-verdict manifest
`15c1705b01d1c6775e5999c817533c1f71a47b376cfb846cab3d4475a8786c4f`
(779 files, nine added, zero deleted against closed M27). Both 631-input
freeze inventories matched `b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`.
The corrected classifier and its rejection case account for the two changed
frozen files since round 1. Live test XML confirms 39 CLI, 199 JVM and 107
typechecker tests with zero failures, errors or skips. The matching clean
offline validation executed all 26 tasks and finished in 594.3109416 seconds,
exit 0, with 5.6890584 seconds of margin. The previous 609.3614005-second run
and host diagnosis remain in the validation record.

The reviewer also independently rechecked all 200 original streams against
M27 and the fresh JAR. The retry helper previously wrote the evidence to the
round-1 directory. Its corrected output is now at the documented
`build/m28-validation/round2/retry1/resource-pins.json`. Review changed only
status/evidence documentation and ignored validation artifacts. Closure can
check `build/m28-validation/round2/review2/post-verdict-files.json` along
with the frozen manifest above. Closure and commit await user authorization.

## 2026-11-17 milestone closure

After independent **APPROVED in round 2**, the user explicitly authorized
**close and commit** for M28. No findings remain. Closure is limited to
[spec 028](../../specs/028-numeric-hierarchy.md); native witnesses and downstream
protocols remain separate unapproved work.

Before recording closure, independently enumerated all tracked and nonignored
untracked files, including additions/deletions, and matched the approved
post-verdict inventory `build/m28-validation/round2/review2/post-verdict-files.json`:
779 paths, nine additions, zero deletions, SHA-256
`107fd80d781e915cc25c449932eb0c526c674ee47482c366902ed65974463249`.
HEAD remained closed M27 `3ba7cebb3e933a0c07572d1a252ced7bad166fa2`, and the
initial index was empty. All 631 frozen implementation inputs matched the
before/after manifests SHA-256
`b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`.
No compiler, build, test, fixture or original resource changed during closure.
Only authorized status/evidence Markdown was updated; no suite rerun was needed.

The accepted matching clean offline completion remains **345 fresh tests**
(39 CLI, 199 JVM, 107 checker), zero failures/errors/skips, **594.3109416 seconds**,
exit 0, all 26 tasks executed. Its 5.6890584-second budget margin and the earlier
609.3614005-second over-budget attempt/diagnosis remain recorded. The reviewer
independently verified the restricted-parameter rejection and constraint-removed
positive, all 200 preserved resources and the matching evidence. Cumulative
original execution remains 23 bodies in 16 complete unchanged files plus three
intact selected-owner files, zero original/public-API/native adaptations.

`build/m28-validation/round2/review2/closure-verification.json` records the
approved/frozen identity checks and staged implementation verification.
The stage was inspected for unrelated files and its implementation compared
to the approved frozen inputs before commit. The resulting Git commit records
this closed milestone; its hash is reported by the closure task.
