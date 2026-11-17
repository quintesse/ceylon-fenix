# M27 investigation — comparator composition

## 2026-11-17 Proposal awaiting approval

Baseline `32053934145bdbe880ed6c932e36d41861d68263`, initially clean. M26 closed with 19 unchanged original bodies in nine complete files and three intact files with selected declarations. Its frozen clean run passed 336 tests in 575.3310278 seconds. [M26 closure](milestone-26-projected-comparators.md#2026-11-17-milestone-closure) · [Proposed M27 caller and contract](../../specs/027-comparing.md) · [Implementor handoff](../../specs/027-comparing-implementation-handoff.md).

| Candidate and observable result | Dependencies and relative cost from closed M26 | Follow-on value |
| --- | --- | --- |
| **Original comparing.** Retain several projected comparators, stop on the first non-equal result, reuse the chain and get equal for zero comparators. | Moderate. M26 already executes individual factories and exact retained callable stages. The real body introduces a zero-or-more callable parameter, contravariant declaration parameter, iteration over the captured list, loop exhaustion, and value inequality on original Comparison cases. Its plain block is a new shape for a trusted top-level function. | One complete original file/body. Supplies a consumer of arbitrary numbers of original comparators and an ordinary backend path for a bounded sequenced parameter. |
| **Original plus on source classes.** Combine two Piece instances with a real user-defined addition method and pass `plus<Piece>` as a closed function. | Moderate, a distinct protocol direction. The real `Summable<Other> of Other` uses an invariant self type, a case list and a formal consuming **and returning** Other. Existing self-protocol recognition expects a contravariant parameter, no case list and a formal returning an already inventoried concrete reference. Add protocol selection, result adaptation and `+` dispatch for an exact witness. `times` has the stronger Numeric bound. | Two fully admitted original files, one executable original algorithm and one formal interface. Opens user-defined arithmetic. It does not itself supply folding or numeric runtime classes. |
| **String keys for the M25/M26 comparators.** Compare two actual text projections. | Moderate. String already travels in erased slots; ordering insists on an emitted source-class Comparable witness. The upstream JVM String implementation uses Java String.compareTo and converts its sign into the three Ceylon cases. Executing the same open original comparator for source and native carriers needs a checked witness/bridge strategy with non-null String ingress. | Expands domains of existing bodies with no new original files. Introduces a native representation decision. |
| **Original noop.** Run `noop()` or evaluate mixed arguments with observable effects and discard their values. | Zero-only is small but covers little of the contract. Meaningful listed mixed arguments require `Anything*`, homogeneous storage for heterogeneous/nullable/primitive values, and a sequenced void shape. The body is empty. | One additional body and completion of functions.ceylon. Provides less evidence of real working sequence traversal. |
| **Entry key/item comparators.** Compare actual entries on stored keys/items. | Larger. Comparator inputs widen to `Key->Anything` or `Object->Item`. Original Entry has covariance, an Object bound and superclass, a tuple getter, optional/intersection coalescing, narrowing, equals/hash/string. Partial member execution would require its own owner-selection decision. | Four remaining comparator bodies, eventual completion of both comparator units, and a route toward original byKey/byItem. |
| **Iterator first.** Repeatedly obtain a non-null String or the original finished singleton from Once. | Larger foundation. Original covariant Iterator returns `Element\|Finished`; the caller narrows the result, and element/sentinel overlap and null-as-data affect the future protocol. Genuine Iterable and a sequence implementation require further work. | One declaration-only file, no algorithm body. Enables later protocol-based traversals beyond listed arguments. |
| **Original compose.** Compose two functions and retain the result. | Larger than chaining known comparator signatures. Original `compose<X,Y,Args>` has tuple-shaped parameter lists, `Args satisfies Anything[]`, spread invocation and original/native flatten infrastructure. A unary wrapper would bypass the original implementation. | General function composition and tuple-based application. |

Choose comparing for direct reuse of M26 closures and a complete unchanged library algorithm with observable callback order. A private carrier is viable because all inputs are evaluated positional expressions and the only collection operation admitted is direct ordered traversal. A future first-class sequence can replace the carrier internally when its actual protocol has been implemented. The approval choice is between this bounded execution slice and advancing the full iteration/collection boundary first. No library API change or infrastructure import is proposed.

### Source and execution probes

On Windows PowerShell, Temurin 25.0.4.1+1-LTS, wrapper 9.2.1, ran `.\gradlew.bat :cli:prepareCompiler --offline --console=plain`, exit 0, all 14 actionable tasks up-to-date. All source checks and compiler runs below used the staged JARs, independent fresh output paths and the normal source launchers. Only the fixed-arity control compiled successfully. The other final compile attempts reported located errors, exit 1, empty stdout and absent destinations.

| Probe | Observed on M26 |
| --- | --- |
| Exact spec caller using imported alias; same caller inferring Row on the populated factory | Both source checks passed. Both compiles rejected the alias at 1:26 and variadic callable at 18:29. The zero-argument application specifies Row explicitly. An unaliased single-callback inferred call independently checked and failed at 3:27. |
| Fixed-arity control | Replaced the first factory call with the ordinary fixed function below and the other with an empty comparator function. Both class-directory and executable-JAR launches returned exit 0, empty stderr and the spec's identical 25 lines. `jdeps --print-module-deps` returned `java.base`. Exercises the real M26 projected callbacks. |
| Renamed source factory | Copied the exact two lists and loop body from the bundled source, including `in Value`, dropped the metadata and used the name chain. Checks. Backend rejects SequencedType at 16:28 and the new loop/else at 18:5. |
| Isolated features | Concrete `void receive(Comparison(Row,Row)* callbacks) {}` and `Boolean decisive(Comparison c) => c != equal;` each check. The former rejects SequencedType at 2:14 and the latter rejects incompatible scalar operands at 1:35. |
| Callback boundary | A callback taking a superinterface Label of the explicit Row passes the checker and reaches the known missing factory. A Boolean-returning callback for Row fails both check and compile at 4:38 with the variadic-parameter assignability diagnostic. |
| Alternatives | `plus<Piece>` on a self-Summable source class checks, then rejects the import, source satisfaction and read. `increasing<String>("a","b")` checks and rejects the concrete ordering witness at 1:26. `noop()` checks and rejects the variadic callable at 1:19. Once checks and rejects UnionType at 1:86 and IsCondition at 1:203. The Entry and compose rows above are source inspection only. |

~~~ceylon
Comparison fixed(Comparison(Row,Row) one, Comparison(Row,Row) two)(Row x,Row y) {
    value answer=one(x,y);
    if (!(answer === equal)) { return answer; }
    return two(x,y);
}
Comparison emptyOrder(Row x,Row y) => equal;
~~~

For the control, remove the spec caller's import and local emptyOrder declaration, insert the functions above before run and call fixed instead of the populated chain. Initial probes using `r.primary.n.string` hit an unrelated unsupported Integer member read. The final caller uses string templates and the fixed control runs unmodified. The proposed original algorithm, four-comparator and abrupt-exit cases have not executed on M26.

Save the spec caller at the chosen input path, use a fresh destination per compile, and run from ceylon-fenix:

~~~powershell
$p='build/m27-investigation-3205393'
$src=Join-Path $p 'final_original.ceylon'
$out=Join-Path $p ('probe-' + [Guid]::NewGuid())
java -cp 'cli/build/parser/lib/*' cli/typecheck.java $src
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $src
# For the successful fixed control
java -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out/classes" .
java -jar "$out/app.jar"
jdeps --print-module-deps "$out/app.jar"
~~~

The ignored local investigation directory contains the sources, harness, observations.jsonl, debug and final controls, class/JAR outputs and Owner.java. A Java probe against the staged bootstrap found one original MethodDefinition by identity, with a contravariant V, two lists, a zero-or-more sequenced first parameter of checked type `Comparison(Value, Value)[]`, and an iterator binding of exactly its element type. The collection read resolves to the factory parameter at 37:21. The call at 38:28 resolves to that iterator's loop variable and uses x and y in order. At 39:13 the NotEqualOp's operand types are Comparison and equal. Both equal reads (39:27 and 44:16) resolve to the language-package singleton; line 40 returns the saved callback result. Reproduction with the retained probe:

~~~powershell
javac -cp 'cli/build/parser/lib/*' -d $p "$p/Owner.java"
java -cp "$p;cli/build/parser/lib/*" org.eclipse.ceylon.compiler.typechecker.semantic.Owner
~~~

Compared the exact bytes of `typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/comparing.ceylon`, the corresponding staged typechecker JAR entry and upstream Git blob `060c4faecbcf0f334565832354683b4bb1d31e2c:language/src/ceylon/language/comparing.ceylon`. All three equal 1,582 bytes, SHA-256 `5c6b305b836c5ba9940b75b6b759dd901f57e613508397a104c5d382c43b052b`. The sibling was explicitly read for source/provenance investigation only. Staging and compiler commands used Fenix inputs. The actual existing M26 clean run leaves 24.6689722 seconds below the 600-second limit. Planning ran no full suite; M27 implementation must measure its own frozen inputs and report over-budget coverage if necessary.

## 2026-11-17 User approval and implementation

The user explicitly approved spec 027 and requested implementation, validation and independent review with milestone-workflow defaults. Phase: implementation. Review count: 0. Baseline remains `32053934145bdbe880ed6c932e36d41861d68263`.

## 2026-11-17 Implementation, completion and review candidate

Phase: **awaiting independent review**. Review count: **0**. No verdict,
commit or closure is claimed. The user-approved scope is implemented through
ordinary compiler and CLI entry points; the
[review handoff](../../specs/027-comparing-review-handoff.md) maps acceptance
boundaries to tests and identifies the candidate.

The original complete comparing block now executes unchanged. Ordinary
same-shaped invariant/contravariant factories accept individually listed exact
closed callbacks, store a private per-application typed array and retain it in
the ordinary second stage. Each call restarts ordered traversal and preserves
first-decisive return, zero-callback exhaustion, targeted break/continue,
nested-loop targets and exceptions. Genuine original Comparison inequality uses
the identity-based value equality inherited by its sealed final cases.
No original API/source/native/dependency redesign or general Iterable ABI was
introduced. The temporary adapter and replacement boundary are documented in
IMPORTS.md and implemented usage.

Focused commands, from the repository root with provisioned JDK 25 inputs:

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericCallableCompilerTest.listed*' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.comparingAbrupt*' --tests '*GenericReferenceCompilerTest.naturalOrderImport*' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' :jvm:test --tests '*GenericReferenceCompilerTest' --tests '*GenericCallableCompilerTest' --tests '*LoopCompilerTest' --offline --console=plain
~~~

All final focused runs passed. The final affected-family checkpoint completed
in 1m35s (47 JVM and 3 typechecker tests); the focused real CLI case passed in
16s. Copied focused XML/counts are in `build/m27-validation/focused/`.
Coverage demonstrates four-callback early stop/reuse/interleaving, explicit and
inferred closed types including applied references and String, ordinary renamed
factories, empty/targeted-break/continue/nested-loop exhaustion, independent
checked-unsupported signatures/open actuals/escape/shape failures, frontend
Boolean callback errors, source-map collisions and three abrupt-completion
modes. The real CLI fixture appends the exact contiguous 25-line trace, runs
classes and JAR with java.base only, and preserves rejection/publication checks.

After freezing all compiler/build/test/fixture inputs, ran the required single
completion command:

~~~powershell
$timer=[Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$exitCode=$LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$exitCode
~~~

**Exit 0 in 560.7036033 seconds**, below 600 seconds. All 26 actionable tasks
executed freshly, including regeneration, CLI/JVM/typechecker tests and real
packaged programs. Environment: ESPERANZA, Windows NT 10.0.26200.0, PowerShell,
Temurin 25.0.4.1+1-LTS (64-bit), Gradle wrapper 9.2.1, JAVA_HOME
`C:\Users\tako\.jbang\currentjdk`, provisioned offline dependencies.

| Module | Tests | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| cli | 39 | 0 | 0 | 0 |
| jvm | 194 | 0 | 0 | 0 |
| typechecker | 107 | 0 | 0 | 0 |
| Total | 340 | 0 | 0 | 0 |

Four test IDs were added relative to closed M26; none were removed. Existing
owner-selection and CLI fixture cases gained coverage without extra standalone
suite gates. No tests were disabled. Raw `clean-completion.log`,
`completion.json`, copied XML, counts, IDs and delta live in
`build/m27-validation/`. Standard module reports remain available too.

Both 628-input before/after manifests match SHA-256
`f2eb68cadee7d6fa7e81dbd50f572e8c3cb6bb52643e0e996a10b660fceedcc8`.
They cover all non-Markdown tracked/nonignored inputs and additions/deletions
against baseline `32053934145bdbe880ed6c932e36d41861d68263`. The final
`candidate-files.json` additionally inventories every status/spec/history file.
Only evidence/status Markdown changed after freeze. Reproducible helpers:
`build/m27-manifest.py`, `build/m27-report.py`, `build/m27-resources.py`.
Windows-aware `git -c core.whitespace=cr-at-eol diff --check` passed; unchanged
baseline line-ending bytes are retained.

All 200 bundled original resource streams match baseline Git blobs and the
fresh staged typechecker JAR; zero adapted Ceylon or native files. Separate
explicit provenance comparison of upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` confirms comparing's unchanged
1,582 bytes and SHA-256
`5c6b305b836c5ba9940b75b6b759dd901f57e613508397a104c5d382c43b052b`.
The sibling was read only for that explicit provenance command, never as a
build/compiler dependency. Evidence: `resource-pins.json` and
`upstream-comparing.json`. Cumulative execution is 20 original bodies in ten
complete unchanged files and three additional intact selected-owner files.

A separate physical-independence probe copied only the five staged Fenix JARs,
source launcher and CLI fixture into
`build/m27-validation/isolated/ceylon-fenix`, whose parent contains no
ceylon-eclipse sibling. From that isolated ceylon-fenix directory, ran:

~~~powershell
java -cp 'lib/*' compile.java --entry run --out out run.ceylon
java -cp out/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C out/classes .
java -jar app.jar
jdeps --print-module-deps app.jar
~~~

All five commands exited 0. Both runs exactly match the fixture (including the
25-line M27 trace), all stderr is empty, and jdeps returns only java.base.
`standalone.json` records paths, commands, statuses, exact-output assertions and
input JAR hashes. These are Fenix execution inputs; the upstream comparison is
separate evidence. No implementation risk is known before independent review;
general sequences/Iterable and variadic factory values remain excluded as
approved, rather than claimed as working support.

## 2026-11-17 Independent review round 1

**APPROVED** against spec 027. Review count: 1. Phase: **awaiting user closure**. No outstanding findings. The review made no compiler, build, fixture or test changes. No closure or commit was requested.

Reviewed the working-tree diff against closed M26 at 32053934145bdbe880ed6c932e36d41861d68263, including the trusted block/model bindings, owner and metadata selection, exact recursively interned callable signatures before erased conversion, capture/escape and loop transfer targets, expression sequencing, genuine Comparison inequality, diagnostics, source maps, preservation, packaging and publication. Independently enumerated tracked and nonignored paths and hashed working-tree bytes: all 770 matched the supplied candidate (four additions; zero deletions), SHA-256 b39050384f9b9e766b94610cb96cb44d86d7ed38b02d11e2ee20eab15a804772. Both implementation freezes matched current inputs (628 paths; SHA-256 f2eb68cadee7d6fa7e81dbd50f572e8c3cb6bb52643e0e996a10b660fceedcc8). Reused the matching clean offline completion: exit 0, 560.7036033 seconds, 26 executed tasks; independently recounted XML: cli 39, jvm 194, typechecker 107, total 340 with zero failures/errors/skips.

Additional review probes used the staged JDK 25 compiler. Sources, expected output, scripts and results are under build/m27-validation/review-1/:

- Extracted the caller and expected stdout verbatim from spec 027. Ran the source launcher, JVM class-directory launch, JDK jar creation, executable JAR launch and jdeps. All exited 0 with empty stderr. Both launches matched all 25 lines including the final newline; jdeps reported java.base. Reproduce with python build/m27-validation/review-1/check-caller.py and a fresh output directory.
- Compiled and ran nested.ceylon. Two traversals over the same pack, inner break, outer continue, capture of the current callback by a nested lambda and normal outer exhaustion produced equal/equal/equal/larger/smaller in order. This distinguishes valid iterator-element capture from unsupported nested capture of the pack.
- projected.ceylon checked successfully but supplying Box<out Box<out Row>> callback inputs for Box<Box<Row>> failed at the consumption site (4:57). shadow.ceylon checked successfully but inequality on an unrelated user class named Comparison failed at 2:45. Both compile exits were 1 with empty stdout and no output destination.

The ignored review-1/reviewed.json preserves the exact pre-verdict inventory; review-1/post-verdict.json covers the working tree including the status edits. Review evidence is additive. The dated implementation handoff and freeze remain available unchanged in candidate-files.json and its associated evidence.

## 2026-11-17 Milestone closure

The user accepted the independent round-1 **APPROVED** verdict and explicitly
authorized **close and commit**. M27 is closed within
[spec 027](../../specs/027-comparing.md). Review count: 1. No findings remain.
The [review](#2026-11-17-independent-review-round-1) and
[completion](#2026-11-17-implementation-completion-and-review-candidate)
remain preserved; closure adds no implementation changes.

Before recording closure, independently enumerated every tracked/nonignored
untracked path, including additions and deletions, and checked current bytes
against `build/m27-validation/review-1/post-verdict.json`: all **770 paths**
matched SHA-256
`7b6a994dbbce30c47c953c0aa2da81f271a4dfd160aca5c44e297d7275d665bd`.
The original reviewed inventory remains SHA-256
`b39050384f9b9e766b94610cb96cb44d86d7ed38b02d11e2ee20eab15a804772`.
Only the four recorded status/review Markdown files differ between those
inventories. Four authorized additions and zero deletions matched; baseline
HEAD `32053934145bdbe880ed6c932e36d41861d68263` and an empty initial index
were verified. Both **628-input** implementation inventories match current
paths and hashes, SHA-256
`f2eb68cadee7d6fa7e81dbd50f572e8c3cb6bb52643e0e996a10b660fceedcc8`.
Evidence: `build/m27-validation/review-1/closure-verification.json`; the
reviewed/post-verdict/frozen inventories remain intact. Closure documentation
alone changes after this check; staged implementation bytes are checked against
the same approved inputs before commit.

The matching clean offline command
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`
passed **340 fresh tests** (39 CLI, 194 JVM, 107 typechecker), zero failures,
errors or skips, in **560.7036033 seconds**, exit 0; all 26 actionable tasks
executed. Independent review reused that exact evidence and additionally ran
the verbatim 25-line caller/classes/JAR/java.base control, nested traversal/
transfer/callback-element capture and projected-signature/shadow-Comparison
rejections. No compiler/build/test/fixture input changed, so no suite rerun is
needed for closure.

Twenty unchanged original bodies now execute in ten complete unchanged files
and three additional intact selected-owner files. All 200 bundled original
resource streams remain unchanged, with zero library API/source/native or
dependency adaptations. The compiler-private listed-callback array supports
only the approved ordinary factory/direct-traversal boundary; general
Iterable/sequences, broader variadic ABI, factory values and other excluded
library algorithms remain future decisions.
