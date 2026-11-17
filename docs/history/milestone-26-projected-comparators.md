# M26 investigation — original projected comparators

## 2026-11-17 Proposal awaiting approval

Closed M25 baseline `65019e0805fe00bcb0f432c102af912891f93d02`, initially clean. M25 executes 16 original bodies across nine fully executable unchanged files and two intact files with one executable declaration each. Its final clean 331-test completion took 555.4494228 seconds, exit 0. This investigation exercised the staged M25 tools. [M25 closure](milestone-25-natural-order-functions.md#2026-11-17-milestone-closure) · [Proposed scope and runnable caller](../../specs/026-projected-comparators.md) · [Implementor handoff](../../specs/026-projected-comparators-implementation-handoff.md).

| Candidate and observable outcome | Actual dependencies and relative cost | Follow-on |
| --- | --- | --- |
| **Original byIncreasing/byDecreasing.** Retain separate row comparators, observe which row each callback receives first, and dispatch through the returned keys. | Moderate. The originals share the already pinned M25 resources. Both use one functional-style parameter, two type variables, a curried stage and a three-way comparison over the bounded callback result. Selection needs two owners from the same file. M16 supplies exact logical callable adaptation and stage capture. M25 supplies virtual comparison on a recursively bounded key. | Two additional original bodies. Gives callers reusable comparators for distinct element/key types and prepares callback consumers. Each of the two files still has two Entry-based siblings. |
| **Original identity.** For a source instance x, `identity(x)===x` returns true. | Smallest new-body candidate. The same generic body already executes under a user name. Authorize a new full-resource pin and one owner in `functions.ceylon`. Its other declaration, `noop(Anything* arguments)`, needs variadic Anything transport to complete the unit. | One original body in a third partially executable file. Confirms trusted execution of generic identity with little new ordinary-language capability. |
| **Closed generic function values.** Keep `decreasing<Rank>` as a `Comparison(Rank,Rank)` and invoke it. | Smaller, if limited to closed applications with already admitted signatures. The generic function reference guard rejects it even though M25 admits the direct call. Need first-class checked type-argument and bound proofs, plus a retained adapted callable. | Makes existing comparators easier to pass to callbacks. Zero new original bodies. Does not supply streams or the `Iterable.sort` implementation. |
| **Complete both comparator files.** Compare entry keys/items as well as projected keys. | Larger. The remaining four functions take `Key->Anything` or `Object->Item` and actually read the real Entry properties. Its complete class has two covariant parameters, Object construction/bound, a tuple getter, optional intersection, narrowing/value equality and stringification. Would need real Entry execution or a separate deliberate member-selection policy. | Up to six additional comparator bodies from M25 and both files fully executable. Also positions Entry for byKey/byItem. |
| **Original Iterator.** A Once implementation yields a String and then finished on repeated calls. | Larger type/control-flow change. Original `Iterator<out Element>.next()` returns `Element\|Finished`. M21 supplies finished. Need union transport, result narrowing after one invocation and a decision about possible element/sentinel overlap. | One original declaration-only file, zero algorithm bodies. Prepares protocol-based iteration and the roadmap's iterable work. |

Select the projected pair for the combination of observable library behavior and a reusable ordinary compiler feature. The controls below isolate the missing parts from stage capture and callback transport already working on M25. The higher-cost whole-file option introduces a collection representation decision unrelated to projected-key order.

## Executed probes

Windows PowerShell, Temurin 25.0.4.1+1-LTS and Gradle wrapper 9.2.1. Ran `.\gradlew.bat :cli:prepareCompiler --offline --console=plain`, exit 0, all 14 actionable tasks up-to-date. From the repository root, 13 independent sources each received a source check and a compile attempt with a fresh destination. Twelve source checks passed. Three programs compiled and ran with exit 0 and empty runtime stderr. All ten rejected compilations exited 1 with empty stdout and absent output. Rows identify locations in the generated fixtures. The proposed original programs did not execute.

| Fixture | Observed on M25 |
| --- | --- |
| `original`, exact spec caller | Checks. Compile rejects the imported projected owners at 1:26 and 1:44 and the use at 17:16. |
| `concrete` | Replaced the aliases with concrete double-list functions as below. Both class-directory and executable-JAR runs produced the spec's 21 lines. `jdeps --print-module-deps` on the JAR returned `java.base`. |
| `ordinary` | Replaced imports with same-shaped renamed ordinary generic functions. Checks. Compile rejects FunctionalParameterDeclaration at 15:21 and 17:22. |
| `callable_value` | Spelling the parameter `K(E) key` in those same functions also checks. Compile now reaches the constrained-function guard at 15:1 and 17:1. |
| `functional_only` | A concrete `Rank apply(Rank key(Row r), Row x) => key(x);` isolates the functional parameter. Checks, compile rejects its syntax at 15:12. |
| `transport` | `K projectBack<E,K>(K(E) key)(E x,E y) => key(y);` saved and invoked with Row, then with Box<Row> and String. Ran with lines `arg a, arg b, make pick, pick b, true, true, right, 3`. Both identity checks observed the original selected Rank. |
| `native`, `variant`, `wrong` | An inferred Integer key and `byIncreasing<Row,Rank>(anyKey)` with `Rank anyKey(Named obj)` for Row satisfying Named each pass semantics, then fail on the unselected function read. Supplying `Integer wrongKey(Row row)` for explicit Rank instead fails both source check and compile at 16:50 with the callable assignability error. |
| `firstclass` | `Comparison(Rank,Rank) f = decreasing<Rank>` checks, then receives the non-generic function-reference restriction at 15:47. |
| `identity`, `identityctrl` | Original `identity(x)` checks and fails compilation on the read at 2:41. Substituting `T pass<T>(T x)=>x;` runs and prints true. |
| `iterator` | Repeated the M25 Once source probe. Source check passed and compile rejected UnionType at 1:86 and IsCondition at 1:203. |

For reproduction, save the spec caller as `original.ceylon`. For the concrete control, remove the import, insert the following two functions just before run, and remove explicit `<Row,Rank>` at the second use. For the ordinary probe, replace those functions with the generic forms below and restore the explicit type arguments. Use separate input and output paths.

~~~ceylon
Comparison asc(Rank(Row) key)(Row x, Row y) => key(x)<=>key(y);
Comparison desc(Rank(Row) key)(Row x, Row y) => key(y)<=>key(x);
~~~

~~~ceylon
Comparison asc<E,K>(K key(E item))(E x, E y)
        given K satisfies Comparable<K> => key(x)<=>key(y);
Comparison desc<E,K>(K key(E item))(E x, E y)
        given K satisfies Comparable<K> => key(y)<=>key(x);
~~~

~~~powershell
$p = 'build/m26-investigation-65019e0'
$id = 'concrete'
$out = Join-Path $p ($id + '-' + [Guid]::NewGuid())
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$p/$id.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out "$p/$id.ceylon"
# For a successful compile
java -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out/classes" .
java -jar "$out/app.jar"
jdeps --print-module-deps "$out/app.jar"
~~~

### Checked model and byte provenance

A read-only Java probe loaded the staged `LanguageBootstrap` and found each projected declaration by identity against the language package's direct member. Each unit contains four declarations in source order, starting with the projected owner then the plain owner. It verified the following in both ASTs and their fresh models:

- The functional parameter is a Function whose result is the second type variable and whose sole required input uses the first. The observed parameter type prints `Value`; its full typed reference prints `Value(Element)`. Both second-list element declarations use Element. The recursive bound targets the original Comparable at Value; the final result targets original Comparison.
- Both checked expressions are CompareOp at 27:20. Their operands are actual invocations of the same function-parameter declaration, each returning Value. For byIncreasing the reads resolve to the x then y declaration; for byDecreasing they resolve to y then x.

The bundled resources, the corresponding staged typechecker JAR entries and the two original Git blobs at upstream `060c4faecbcf0f334565832354683b4bb1d31e2c` matched byte-for-byte. The original paths are `language/src/ceylon/language/byIncreasing.ceylon` (2478 bytes, SHA-256 `ef28d5c6c9b8cd553be10ef3114cb55fa41c1a276962d435ada56b4e786a675b`) and `byDecreasing.ceylon` in the same directory (2476 bytes, SHA-256 `08c194e38d1e6d902db393f02a36d658e1869b076f7b8c8fe56fdd588724dbd8`). Used the [M25 comparison procedure](milestone-25-natural-order-functions.md#executed-baseline-and-reproduction). The sibling checkout was read by the explicit Git provenance comparison only. Fenix probes used the staged compiler JARs; source inspection of LanguageBootstrap confirms its classloader resource path.

The ignored local directory `build/m26-investigation-65019e0/` contains exact sources, `probe.py`, `observations.jsonl`, `Owner.java`, model output and the concrete control JAR. Reproduce the model inspection with:

~~~powershell
javac -cp 'cli/build/parser/lib/*' -d $p "$p/Owner.java"
java -cp "$p;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.Owner
~~~

No compiler/build/fixture input changed. M25's clean timing remains the production baseline; no full completion suite ran for this documentation-only investigation.

## 2026-11-17 Expanded approval and handoff

The user approved the first **three** investigated candidates for one implementation milestone: the projected comparators, original identity and closed generic function values. The [combined spec](../../specs/026-projected-comparators.md) and [implementor handoff](../../specs/026-projected-comparators-implementation-handoff.md) supersede the initial projected-only proposal. Phase: approved and ready for implementation on closed M25; review rounds completed: 0. The boundary for function values is an explicit, fully closed type argument list on an admitted generic top-level function and exact substituted callable agreement. Direct generic calls retain their existing inference. The combined preservation target is 19 bodies, nine fully executable files and three intact partially executable files.

The original path `language/src/ceylon/language/functions.ceylon` at pinned upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`, the bundled resource and its staged typechecker JAR entry matched byte-for-byte at 740 bytes, SHA-256 `539c100994574a4f54809584ee4ac6e3e0b99a6179c7467c9a2432d227e28c7c`. Used the M25 byte-comparison procedure above with filename functions.ceylon. Its line 13 identity returns its sole parameter read. Line 18 declares variadic noop. The new selection is limited to identity; its file and API stay intact.

Two additional M25 source checks passed. `expanded.ceylon` consists of the first acceptance example's Rank, Row, choose and mark declarations (without the import), followed by the second spec caller. Compiling it failed on the currently unselected `identity<Rank>` at 19:18, exit 1, empty stdout and absent destination. The earlier isolated `decreasing<Rank>` probe separately reached the generic-function-reference guard. For `expanded-control.ceylon` replace identity on Rank/String with concrete pass-throughs, bind the decreasing reference through a concrete Rank wrapper, use the concrete two-list comparator from the previous control, and bind a concrete Rank wrapper calling generic echo. The class-directory program exited 0 and produced the exact additional 13-line oracle with empty runtime stderr. No original identity or generic function value ran on M25.

Reproduce with the earlier typecheck/compile/class-directory commands and fresh destinations, using `$id = 'expanded'` and then `$id = 'expanded-control'`. Sources and per-command outcomes are retained in the same ignored directory with `expanded.jsonl`. These checks add two paired probes to the original 13. They change no production/test/build input and supply no M26 completion evidence.

## 2026-11-17 Implementation and focused validation

Phase: implementation candidate; independent review rounds completed: 0. All
three approved features use ordinary checked AST/generic/callable lowering.
Projected declarations recognize the genuine original Comparable bound and full
functional-parameter signature, retain immutable callback capture in the existing
second-list closure, and enable only K `<=>` in that declaration's final body
frame. Nested source lambdas gain no open ordering, equality or conditional
capability. Direct constrained calls prove closed element/key types and the
exact substituted callback before adapting the supplied closure.

Resource pins now stand separately from selectable method descriptors. The
existing intact comparator resources expose both independently selected owners;
selected declarations aggregate by checked-unit identity and lower once in
source order. The complete functions.ceylon pin exposes only original identity.
Identity-only imports execute no ordering unit. Metadata remains inert.
Expression-bodied return statements map to their expression term, which gives
the trivial identity read its original functions.ceylon:13 location.

Explicit complete closed generic top-level references prove declaration identity,
transitive closed actuals, applicable original ordering bounds and the checked
substituted full type at creation. Their private wrapper adapts arguments and
results recursively through existing callable boundaries, including retained
later lists. No target is invoked while taking a reference. Open/container-open,
native scalar, inferred/polymorphic, generic member, void, defaulted and sequenced
forms retain located rejection. No new runtime ABI, specialization or dependency
was introduced.

Focused commands, run individually from this repository with Temurin 25.0.4.1:

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --tests '*GenericCallableCompilerTest' --tests '*OriginalAndOrCompilerTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain
~~~

Final focused results: 3 typechecker tests passed; 32 JVM tests passed (18 generic
reference, 12 generic callable, 2 original predicate); 1 integrated CLI test
passed. XML snapshots are retained under `build/m26-validation/focused/`.
Intermediate focused failures identified a missing trivial-read line mapping
and frontend-invalid negatives masking backend cases in a combined batch;
these were corrected and rerun before freeze. Pin mutations assert that bytes
actually change, including key-only/item-only and noop-only corruption.

The CLI fixture now appends the exact contiguous 21-line and 13-line spec traces
to its prior M25 oracle and reuses actual class/JAR launches, empty stderr,
java.base inspection and publication refusal. The JVM families add four tests
for original and ordinary projected bodies/closed values, closed String/applied
and projected element controls, exact callable consumers, retained stages,
first-projection abrupt completion and individually attributed unused rejects.
Existing import-selection cases now distinguish same-file line 27/44 owners,
identity line 13 and a colliding user origin. Historical unsupported projected
imports/closed increasing references are replaced by positive coverage and
unsupported key-owner/invalid-bound successors.

No bundled original source, library API, native implementation, dependency or
build policy changed. The original inventory remains 200 resource files;
execution reaches 19 original bodies in nine fully executable unchanged files
and three intact files with selected owners. No sibling checkout was read by
the implementation/build/validation commands. Pinned provenance remains the
previously verified upstream revision; [IMPORTS](../../IMPORTS.md#m26-projected-comparators-and-identity)
records the additional executable owner/pin.

Code/build/tests/fixtures were frozen before the clean completion. The 628-file
implementation inventory `build/m26-validation/inputs-before.json` has SHA-256
`6b842e35d4252c34c25b48e6a6a51df0c888151287d81a072be38ed65a3a249d`.
Unchanged source-line endings were restored before freeze; no whole-file ending
normalization belongs to the candidate. Full completion and candidate evidence
will be appended below. No commit or closure is authorized by this record.

## 2026-11-17 Clean completion and review candidate

**Ready for independent review round 1. Review rounds completed: 0.** The single
clean offline completion command passed with frozen implementation inputs:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

PowerShell stopwatch through wrapper exit: **566.0138197 seconds, exit 0**, below
600 seconds. All 26 actionable tasks executed; all participating tests were
fresh. Totals: 39 CLI + 189 JVM + 107 typechecker = **335 tests**, zero
failures/errors/skips. Four added JVM test IDs, zero removed IDs. The
[feedback record](development-feedback.md#2026-11-17-m26-clean-completion)
contains command/environment/coverage detail. Runtime evidence includes the
original factory traces, original identity, generic function references and
classes/executable-JAR publication behavior, rather than source inspection alone.

The matching before/after inventory is still 628 implementation inputs,
SHA-256 `6b842e35d4252c34c25b48e6a6a51df0c888151287d81a072be38ed65a3a249d`.
`build/m26-validation/candidate-files.json` supplies the final reviewable full
working-tree inventory, additions/deletions and per-file SHA-256 against closed
M25 `65019e0805fe00bcb0f432c102af912891f93d02`. Evidence under that same directory
includes raw stopwatch/log, copied XML and counts/ID delta, focused snapshots,
and the 200-file baseline/staged-resource comparison. `build/m26-manifest.py`
and `build/m26-report.py` reproduce inventory and report aggregation.

[Independent review handoff](../../specs/026-projected-comparators-review-handoff.md)
identifies changed paths, risks and the approved exclusions. Candidate remains
uncommitted; milestone remains open pending independent review and later
explicit closure authorization. No independent verdict is claimed here.

## 2026-11-17 Independent review round 1

**CHANGES REQUIRED. P2 — Closed generic function values admit callable variance across Boolean singleton types.** The checked declaration result of `yes<String>` below is `\Itrue`. Passing it to the wider callback compiles, publishes the application and prints `true` with exit 0. Spec 026 requires exact substituted callback types at every use. This case requires a located unsupported diagnostic and no output publication.

~~~ceylon
\Itrue yes<T>(T x)=>true;
Boolean apply(Boolean(String) f)=>f("hello");
shared void run(){print(apply(yes<String>));}
~~~

The same bypass reproduces after explicit local storage as `\Itrue(String) typed=yes<String>`. Passing that local to an exact singleton consumer and to the wider consumer prints two true lines. The opposite variance direction occurs in a parameter, including inside the following retained stage. It compiled and printed `nested`.

~~~ceylon
T choose<T>()(Boolean flag,T x)=>x;
String narrow(String(\Itrue,String)() f)=>f()(true,"nested");
shared void run(){print(narrow(choose<String>));}
~~~

In ScalarLowering.java, `reference` checks the reference expression against its declaration at line 390. `closed` then derives a Logical from `scalar` at line 271, which collapses true, false and Boolean to the same carrier. `signature` interns those distinct callables together and `consume` accepts the resulting interface at the consumer (e.g. direct call line 1482). Preserve the checked distinctions for callable logical leaves recursively, or check exact checked logical types at each callable consumption boundary before adaptation. Keep the primitive Boolean representation and existing scalar and exact-callable behavior. Add regressions for direct, explicitly stored and nested/curried cases, both variance directions, and exact singleton/Boolean controls. Verify rejection before Java emission or publication, rerun affected tests, freeze and validate the changed compiler inputs for round 2.

Reviewer evidence is under `build/m26-validation/round1/`. Reproduce the above with the prepared distribution from the repository root:

~~~powershell
$p='build/m26-validation/round1'
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$p/repro-app" --entry run "$p/boolean-variance.ceylon"
java -cp "$p/repro-app/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Use fresh output paths with `boolean-exactstored.ceylon`, `boolean-input.ceylon` and `nested-variance.ceylon` for the related cases. An independent positive combines a three-level recursive callable boundary, retained text and a functional projection captured by a nested source lambda. Its compiler and generated application exited 0 with `retained` and `true`. An unsupported nested documentation annotation received a located syntax diagnostic and exit 1.

All 766 paths and bytes matched the reviewed candidate, with four additions and zero deletions against closed M25. The original inventory is preserved in `round1/reviewed-files.json` (SHA-256 `3f145b8e5074f7f8cacca8ed433aaaca94db09751bcbedf56fda3d6fcf72087d`). Both 628-input completion manifests matched `6b842e35d4252c34c25b48e6a6a51df0c888151287d81a072be38ed65a3a249d`. The review reused the matching 566.0138197-second clean offline result, independently recounted XML totals (39 CLI, 189 JVM, 107 typechecker, all passing), and verified all 200 resource byte streams against Git blobs and the staged typechecker JAR. Inspection covered same-file owner filtering and dependency selection, pins and bindings, bound checks on unused references, compiler-created frames, source maps and publication checks. The review changed only evidence and status documents. The full inventory after the verdict is `round1/post-verdict-files.json` under the same validation directory.

## 2026-11-17 Round-1 P2 fix implementation

The single round-1 finding is addressed in the implementation candidate for
round 2; independent verification remains pending. `ScalarIr.Logical` now
retains GENERAL/TRUE/FALSE Boolean domains independently of its primitive
carrier. `ScalarLowering.closed` derives the domain from the checked source
type. Callable signature interning therefore preserves Boolean singleton leaves
recursively through input/result signatures and retained callable stages.
Existing exact consumption checks distinguish these interfaces before any
callable adapter or Java emission. Scalar Boolean operations and primitive
representation remain unchanged; no callable variance or new runtime ABI is
introduced.

The existing checked-unsupported batch now independently attributes seven
frontend-valid regressions: direct true-result widening, explicitly stored
true-result and false-result widening, Boolean-input narrowing to true and
false (including storage), retained-stage input narrowing, and stored
retained-stage result widening. Each requires a located UNSUPPORTED diagnostic
and cannot reach the test's emission/publication hooks. One new executable
control covers exact true/false/Boolean results, explicit storage, true inputs,
Boolean and true retained stages, and generic callable forwarding.

Focused commands passed individually:

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.exactBooleanSingletonCallableControlsExecute' --tests '*GenericReferenceCompilerTest.projectedAndGenericReferenceRejectionsAreLocatedBeforeEmission' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --tests '*GenericCallableCompilerTest' --tests '*CallableCompilerTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.projectedAndGenericReferenceRejectionsAreLocatedBeforeEmission' --offline --console=plain
~~~

The last command covers the final added stored-true reproduction; its XML is
retained in `build/m26-validation/round2/focused/`. No production input changed
after these checks except restoration of unchanged line endings before freeze.
The round-2 628-input freeze inventory has SHA-256
`99edf30fbcc24abd6ba85a7254d45b10bb14e532911f379eb288e5bc925151a6`.
Earlier round-1 manifests, result and independent evidence remain intact.

## 2026-11-17 Round-2 completion and review candidate

**Ready for independent round 2. Review rounds completed: 1.** The sole round-1
P2 is fixed in this candidate; independent verification is pending. The frozen
clean offline command passed:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Measured wrapper invocation through exit: **575.3310278 seconds, exit 0**,
less than 600 seconds. All 26 actionable tasks executed. Fresh totals: 39 CLI,
190 JVM and 107 typechecker = **336 tests**, zero failures/errors/skips.
One added exact-control test ID, no removals; seven independently located
variance rejects extend the existing unused-declaration batch. See the
[feedback record](development-feedback.md#2026-11-17-m26-round-1-p2-fix-clean-completion)
for environment, timing and coverage details.

Both round-2 628-input inventories match SHA-256
`99edf30fbcc24abd6ba85a7254d45b10bb14e532911f379eb288e5bc925151a6`.
`build/m26-validation/round2/candidate-files.json` is the final all-path candidate
inventory against closed M25, including additions/deletions and SHA-256 hashes.
The same directory retains raw log/stopwatch metadata, copied XML and counts/ID
delta, focused evidence, the three-input fix delta and 200-resource byte
comparison. Earlier round-1 reviewed/post-verdict inventories and evidence
remain intact. No original library/API/native/dependency adaptation or sibling
checkout read; the preservation count stays 19 bodies in nine complete files
and three intact selected-owner files.

The [review handoff](../../specs/026-projected-comparators-review-handoff.md)
identifies this candidate for round 2. No code/build/test/fixture changed after
freeze; remaining edits record evidence and status only. No independent verdict,
commit or closure is claimed.

## 2026-11-17 Independent review round 2

**APPROVED. Awaiting user closure.** The round-1 P2 is verified fixed. Checked true, false and general Boolean now stay distinct when the compiler interns a callable signature. The same logical values flow through nested callable arguments, returned stages and closed generic substitution. Their emitted scalar representation remains primitive Boolean.

The staged CLI reran the four unchanged round-1 probes: `boolean-variance.ceylon`, `boolean-exactstored.ceylon`, `boolean-input.ceylon` and `nested-variance.ceylon`. Each exited 1 with a located backend error, empty stdout and no destination. The explicitly typed local failed only at its wider consumer. A new higher-order probe passing a generic function whose callback parameter itself differed at a false/Boolean leaf also rejected at the outer call (line 4, column 25). Independent exact controls for a stored true result, false result, general Boolean result and a retained true-result stage compiled and ran with exit 0, empty stderr and four lines: true, false, true, true.

Reproduce from the repository root with a fresh destination, substituting the corresponding source for the other probes:

~~~powershell
$p='build/m26-validation/round2/probes'
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$p/recheck-reject" --entry run build/m26-validation/round1/nested-variance.ceylon
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$p/recheck-exact" --entry run "$p/exact.ceylon"
java -cp "$p/recheck-exact/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Raw cases and observations are in `build/m26-validation/round2/probes/`. An initial extra probe used a lambda whose result the frontend inferred as Boolean; the recorded higher-callback case instead supplies an explicitly false-returning function and reaches the backend check.

The reviewed inventory under `build/m26-validation/round2/reviewed-files.json` matched all 766 checkout paths and bytes, SHA-256 `33166ff91128f5edbd19ef0558a15bcbec71cee089050a4f9a71b1707216985f` (four additions, zero deletions against closed M25). The round-1 post-verdict comparison confirmed exactly three changed implementation inputs: ScalarIr.java, ScalarLowering.java and GenericReferenceCompilerTest.java. Both 628-input completion inventories match `99edf30fbcc24abd6ba85a7254d45b10bb14e532911f379eb288e5bc925151a6`. Review reused the matching clean offline run, independently recounted the XML (39 CLI, 190 JVM, 107 typechecker; zero failures/errors/skips) and confirmed 26 actionable tasks executed, exit 0, in 575.3310278 seconds. The [completion record](development-feedback.md#2026-11-17-m26-round-1-p2-fix-clean-completion) includes the command and environment.

The post-verdict checkout inventory for the closer is `build/m26-validation/round2/post-verdict-files.json`. Only status and evidence documentation changed during review. There are no outstanding findings. Closure and commit await explicit user authorization.

## 2026-11-17 Milestone closure

The user accepted the independent round-2 APPROVED verdict and explicitly
instructed "close and commit". M26 is closed within
[spec 026](../../specs/026-projected-comparators.md). The sole round-1 P2 was
fixed and independently verified in round 2; no review findings remain.

Before recording closure, independent path enumeration and byte hashing matched
all 766 approved post-verdict paths, SHA-256
`2449c920cc1b3fd1dc86c446795136ab434e6cc32e9501266895f210f5358673`.
The original reviewed inventory remains intact, SHA-256
`33166ff91128f5edbd19ef0558a15bcbec71cee089050a4f9a71b1707216985f`.
Only the six documented review status/evidence Markdown files differ between
those inventories. No current tracked or nonignored untracked path differed
from the post-verdict inventory; its four intended additions and zero deletions
against closed M25 also matched. Baseline HEAD
`65019e0805fe00bcb0f432c102af912891f93d02` and the empty initial index were verified.
All 628 implementation inputs match both clean-completion inventories, SHA-256
`99edf30fbcc24abd6ba85a7254d45b10bb14e532911f379eb288e5bc925151a6`.
Evidence: `build/m26-validation/round2/closure-verification.json` and the retained
inventories. Closure changes only authorized milestone documentation; staged
implementation inputs are checked against the same approved bytes before commit.

The matching [clean completion](development-feedback.md#2026-11-17-m26-round-1-p2-fix-clean-completion)
passed 336 fresh tests in 575.3310278 seconds, exit 0, zero failures/errors/skips,
with all 26 actionable tasks executed. The
[independent round-2 review](#2026-11-17-independent-review-round-2) reused that
matching result and executed the corrected rejections and exact Boolean
singleton/general/retained-stage controls through the staged CLI. No suite
rerun is needed for unchanged reviewed implementation inputs. Earlier round-1
and round-2 evidence remains preserved.

Execution now includes 19 unchanged original bodies: nine fully executable
files and three intact files with selected owners. Original projected
comparators and identity use ordinary constrained generic/callable lowering;
explicit closed generic function values preserve exact recursive signatures,
including Boolean singleton distinctions, without widening callable variance.
No original Ceylon/API/native/dependency adaptation, compiler-time discovery,
legacy installation or sibling-checkout input was introduced. Native scalar
keys, Entry/key/item algorithms, noop, open/polymorphic values, general bounds
and reusable library packaging remain outside this milestone.
