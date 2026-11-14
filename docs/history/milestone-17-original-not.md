# M17 investigation — first original predicate body

## 17.1 Investigation and proposal, 2026-11-14

**Recommendation.** Select the one unchanged `not.ceylon` file for M16 reference-domain applications. Its checked expression executed in a controlled experiment using the closed compiler. The public compiler still rejects the call. The first production proof requires preserving the complete annotated AST, binding it to the caller by identity and executing the resulting application. [Proposed spec 017](../../specs/017-original-not.md)

### Provenance

Clean Fenix baseline `7654102942abd06aa7b5870e1e72efb137b0a261`; JDK 25.0.4.1+1 Temurin on Windows. Read the project instructions, plan, [016 §7](../../specs/016-generic-callables.md#7-approval-boundary-and-unresolved-later-decisions), [M16 investigation](../../specs/016-generic-callables-investigation.md) and [validation guide](../usage/development-feedback.md). The pin in [IMPORTS.md](../../IMPORTS.md) and the reference checkout HEAD agree at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

For each file the **Git blob at the pinned revision**, sibling working-file bytes, local Fenix resource and uncompressed entry in the staged typechecker JAR matched exactly, including line endings. Upstream paths begin `language/src/ceylon/language/`. Local resources are under `typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/`. The JAR resource name begins at `org/`. Each file has the original Red Hat et al. Apache-2.0 header. Upstream `language/LICENSE` and the Fenix root license both hash to `cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30`.

| File | Git blob ID | Bytes | SHA-256 of content |
| --- | --- | ---: | --- |
| not.ceylon | `3cc59e0735b51f3edf80a1f92acc5fa5a2669182` | 716 | `b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584` |
| and.ceylon | `725569c8f7f8978da912a0a6be492796e8c315fc` | 784 | `75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee` |
| or.ceylon | `d0c9dd5eb5b17e76ecc0fbf51a5d77743d4e6c7c` | 782 | `42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6` |

### Trace for the one-file slice

1. `LanguageBootstrap.load` reads the private resource list and parses 200 complete files into fresh checked units. It binds their ASTs to the language module with `Backends.ANY`. `SemanticPipeline` constructs declarations, then analyzes types, expressions, annotations and flow. The bootstrap contains the full library AST for `shared Boolean not<in Value>(Boolean(Value) p)(Value val) => !p(val)`, including both required parameter lists.
2. `CeylonTypechecker.run` binds the user unit in the default module with an import of this same language module. `Package.getMemberOrParameter` considers imports and direct package members before `Unit.getLanguageModuleDeclaration` looks up a shared language member. The observed user call target, that language member and the bootstrap `Tree.MethodDeclaration.getDeclarationModel()` are the **same object**. An aliased import resolves to it too. The returned `TypecheckResult.units()` contains the one user unit. A bootstrap from another check has no legitimate role in this binding. [Frontend implementation](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/CeylonTypechecker.java)
3. `ScalarLowering.lower` inventories function identities and type variables from returned units. `allowedImport` admits functions in that inventory. `call` treats other targets outside its direct set as potential indirect callees. Genuine `not` is absent from the inventory and has no local binding. It fails during the callee read. Joining the correct same-invocation unit in a diagnostic experiment fixes the inventory boundary for this call and exposes `annotations` rejecting the method doc. On an ordinary source copy the earlier `originalSyntax` gate already rejects `AnonymousAnnotation`. `functionStage` separately validates annotations on each value parameter. [Backend implementation](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java)
4. The doc string at lines 10–11, `tagged("Functions")`, `since("1.1.0")`, `shared`, and the doc for `p` at line 15 are genuine source inputs. The first three supply descriptive metadata, `shared` controls visibility and the parameter doc belongs to the public declaration. Their strings, annotation constructors and metadata types are frontend edges. The predicate body creates no annotation objects. Its semantic signature uses Boolean, generic Value, Callable and its argument tuple types (including the one-element tuple and empty tail). `Anything` permits wider actuals, including nullable types. These types' definitions, including native declarations in the bootstrap, need no native body call, reified descriptor or tuple *value* here. Concrete Sample, its label and demonstration printing belong to the caller. The full semantic bootstrap remains required in M16; its size is not the execution closure.
5. A selected method can reuse `functionStage` to emit a private factory/retained second stage. In the expression-body branch it traverses the real specifier: `NotOp` around the indirect invocation of the resolved first-list parameter `p` using the resolved second-list parameter `val`. M16 supplies final-field capture, declaration-specific logical substitution, erased reference transport and typed callable adapters. Boolean stays primitive. `ExpressionRegions`, `JavaEmitter`, isolated javac and atomic publication already process this representation. The experiment below exercises this path after an explicit change to the test input trees.

### Reproduce the focused probes

Run from the Fenix root. Only the first two commands inspect the sibling. The source inspector reads Git blobs directly and records per-file working-tree and bundled equality flags. Check the three predicate entries for `checkout_exact` and `bundled_exact`; the new runner additionally asserts the three pinned SHA-256 values on the staged JAR bytes and checks them against Fenix resources.

```powershell
git -C ../ceylon-eclipse rev-parse HEAD
python specs/experiments/016-generic-callables/inspect_sources.py --legacy ../ceylon-eclipse --output build/investigation-017/sources.json
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/017-original-not/probe.py
```

Staging succeeded in 992 ms, all 14 actionable tasks up-to-date. The final fresh runner used 29 child commands (53.55 s summed child elapsed time). The completed run directory is `build/investigation-017/tmplad54vvk/`. Its `commands.json` holds argv, elapsed times and exits, `inputs.json` the hashes, and per-command stdout/stderr and generated programs remain beside them. Staged JVM JAR SHA-256 `10385030516d630813c1bf14ba3d2b0ee1c6f3fe91a76dacfaf39843cd739fb4`; typechecker JAR `ff69b64a108304476dd401f5aa3b573511260d98dd1d7d0b986dae3c55db1649`. The sibling was a read-only provenance/architecture reference. The runner copied the five local compiler JARs, used explicit classpaths, a fresh home and cleared Java environment overrides. Compiler and application commands have no sibling input. Source/argv inspection and isolated runtime classpaths are the extent of this check; no OS file/network access monitor was used.

The first exploratory run stopped at an incorrect expected diagnostic for the genuine nullable application. The fallback's logical callable check rejects it earlier than the local-read error seen for `Sample`. The corrected probe passed in `tmpl813znz8`. The final run above adds the checked-body control. Only focused investigations ran; clean builds, ordinary JUnit and production acceptance are future implementation gates.

### Closed M16 through its ordinary entry points

The [runner](../../specs/experiments/017-original-not/probe.py) saves each source. [BoundaryProbe](../../specs/experiments/017-original-not/BoundaryProbe.java) checks independent original-syntax admission, independent frontend analysis, and actual compiler rejection with fail-fast emission/publication hooks. All 12 cases had located rejections and zero published artifacts. Eleven passed independent semantic analysis. The one semantic error is identified below.

| Input | First observed boundary |
| --- | --- |
| Canonical `not<Sample>(select())` | Syntax and frontend pass. `ceylon.language::not`, one identity match to its original method, 200 bootstrap units, one returned user unit. Compiler UNSUPPORTED at 14:22, “Only local scalar reads are supported”. Same result from source-launch CLI, exit 1, empty stdout and no output directory. No original generated code or launch on this path. |
| Aliased genuine `invert=not` | Same target. Import admission at 1:26 and callee read at 15:22. In the joined inventory only the library annotation error remains. |
| Integer and String? genuine calls | Both typecheck. Ordinary compile rejects Integer at 1:25 on the callee read; String? at 1:59 on non-null callable-signature admission. After the diagnostic join, Integer hits generic-argument admission at 1:25 and String? hits non-null callable admission at 1:72, in addition to the file's own docs. Synthetic generic controls isolate the same respective domain guards at 2:25 and 2:73. |
| Wrong callback `Boolean(B)` for `not<A>` | Original semantic error 2100 at 1:56 about parameter `p`. No backend judgment needed. |
| Full annotated predicate text placed in ordinary package with caller | Semantic success. Syntax gate reports `AnonymousAnnotation` at 10:1 and 15:5. A parameter-doc-only control rejects at 1:14. A `tagged("Functions")`-only control survives syntax and fails typed annotation admission at 1:1. Explicit `ceylon.language` user package separately fails API validation as reserved. |
| Genuine `and` and `or` | Both resolve to the corresponding original checked methods (two calls per method). First ordinary backend rejection at the first `and`, 6:11. The joined-inventory probe reports documentation at 10:1 in each original file. |
| Generic `Once<T> satisfies Iterator<T>` with `T\|Finished next()` | Semantic success. First compiler error is UNSUPPORTED `UnionType` at 1:84 during syntax admission. This tests a prerequisite, not the full stream implementation. |

**Ordinary successful controls.** Synthetic `flip` and synthetic `both/either` compiled with the public CLI and ran from classes and JAR, with exact oracles and `java.base` only. The deliberately non-negating user `app::not` with the original signature also compiled and printed `select, ready, first, true, second, false` on both launches. Its maps contain only user locations. The canonical fixture contains no user definition of `not`.

### Executing the checked expression in an experiment

[BootstrapProbe](../../specs/experiments/017-original-not/BootstrapProbe.java) observes the existing package-private checker seam. It loads a fresh bootstrap, supplies it to the normal user analysis and verifies identity against the method in the original unit. A diagnostic-only joined inventory left the entire AST intact. On the canonical input its sole lowering error was `not.ceylon:10:1`, “Documentation annotations are outside JVM scalar scope”.

[BodyControl](../../specs/experiments/017-original-not/BodyControl.java) goes one step further **only in the experiment process**. After normal analysis it joins those units and suppresses lowering-time annotation lists on disposable checked method/parameter nodes, retaining the shared modifier. It checks that the specifier object is unchanged. It neither edits file bytes nor constructs a replacement expression. The M16 compiler's test seam accepts this result and runs ordinary lowering, Java emission, javac and publication. This is evidence about the original expression's execution with a modified frontend handoff. The complete annotated file still lacks a production execution path.

| Checked input | Generated evidence | Observed executions |
| --- | --- | --- |
| Original `not` expression, reference actual | Caller invokes private factory `$b3`. It constructs `$closure3` with a final callback field. Its `$invoke(Object)` returns `!(callback.$invoke(val))`. Generated line 40 maps to `org/eclipse/ceylon/fenix/bootstrap/ceylon/language/not.ceylon:17:13`. Eight classes total: Program, one user class, two signatures and four closures (one deferred library stage, one callback reference, two adapters). | Classes and executable JAR each exit 0, empty stderr, exact six-line canonical oracle. One factory effect before `ready`, one predicate effect per invocation, both truth values inverted. `jdeps` reports `java.base`. |
| Original `and/or` expressions, same reference domain | Two retained callbacks per body and the ordinary `&&` and `\|\|` operators. Mapped callback calls on original line 19 in **both** files. For four call sites, 27 classes total: Program, one user class, three signatures and 22 closures. | Classes and JAR each exit 0, empty stderr and `java.base` only. Exact ten lines in order: `no, false, yes, no, false, yes, true, no, yes, true`. The first and third applications suppress the second callback. |

For the completed run, inspect bytecode from the Fenix root with:

```powershell
javap -p -c -cp build/investigation-017/tmplad54vvk/ast-control-canonical-output/classes 'org.eclipse.ceylon.fenix.generated.Program$$closure3'
```

Observed `aload_1`, one `invokeinterface ...$invoke:(Ljava/lang/Object;)Z` at offset 12, then `ifne` and complementary Boolean constants returned by `ireturn`. These helper names are evidence for this run only. The canonical caller SHA-256 is `038c5ff42be69fd2e7b6ec346c8aef9479e7d6fdf4673c9979d3a00afbdb231a`; oracle `fb0c8d19423c4a5c8b2987557d457ad2442d21acc098cc1eb65fc611b09afd29`. Production acceptance requires the same chain through the normal CLI/API with the annotated tree intact, plus a runtime frame mapped back to the original call. Matching stdout alone could be obtained from `flip`.

### Cost and original public contract

| Candidate | Additional compiler work and proof | Original behavior demonstrated if accepted |
| --- | --- | --- |
| **One complete file, M16 reference domain** | One trusted resource and one body. New work crosses loader provenance, frontend handoff, identity-based selection, method/parameter metadata admission and source mapping. Body and private calling convention already exercised by the control. No new runtime artifact. | Original negation, deferred callback capture, reference identity and repeated calls for exact reference signatures. Source declaration retains its full domain. |
| Add `and` and `or` on references | Two more pins, 1,566 additional bytes and two more complete methods. Each adds a second documented callback, two captures and an ordered lazy branch, with no new native or operator mechanism in the control. Test p/q factory order, all Boolean paths, skipped/throwing q, individual/combined selection, aliases and no accidental emission of unselected siblings. Artifact counts above use different callers; their difference is not a per-file class cost. | Three original algorithms exercised, including original short circuiting. The admitted Value domain stays the same. Low marginal lowering cost; increases trust and acceptance surface before the first production proof. |
| Include scalar and nullable actuals | String already has a reference carrier but `validateGenericArgument` excludes it. Integer and Boolean need agreed primitive ↔ erased Object bridges in both stage and callback directions (or a separately justified specialization). Preserve primitive fixed Boolean results and exact logical type checks. Nullable String needs null-aware signatures/transport even though the JVM carrier is unchanged; nullable source references and optional numerics need additional representations, capture and recovery rules. Test null/non-null, no accidental unboxing, primitive ranges, forwarding and erased-signature collisions. A local relaxation in `not` would create different rules for otherwise identical generic functions. | More of unconstrained `Value` becomes executable, notably callbacks receiving actual null and scalar values. A bounded scalar/optional list still leaves broader unions, arbitrary Value types, callable variance and reflection unproven. Only the declarations retain the full public API in these slices. |
| Genuine Finished, then an iterator | The shortest original stream step is `Finished.ceylon`: abstract enumerated class, unique initialized object, inherited string refinement and `see` declaration-reference metadata alongside the same trust problem. To exercise `Iterator.next`, carry and narrow `Element\|Finished`, preserve identity across calls and distinguish a nullable element from exhaustion. `CycledIterator` additionally stores `emptyIterator` from `Empty.ceylon`, resets from Iterable and implements count and string behavior. `ChainedIterator` avoids that initial empty value but needs covariant classes, multi-way generic unions, two Iterable sources, state transition and strings. Complete Iterable/Empty lead into Sequential/List and collection implementations. | The standalone original Finished file could demonstrate its concrete sentinel. Finite nominal unions or a synthetic sentinel do not demonstrate any original iterator's transition or repeated-exhaustion contract. Larger next boundary for a first working library body. |

No original source adaptation or new native input is needed for the recommended slice. M17 approval would prioritize one production-proven file over either more files or a wider generic domain. The policy decisions and the proposed acceptance gates are in [spec 017](../../specs/017-original-not.md).

## 17.2 Implementation authorization and handoff, 2026-11-14

The user accepted the proposal for implementation and requested instructions for an implementor model. Approval covers [spec 017](../../specs/017-original-not.md) and all three checkpoints, including the one-file M16 reference domain, invocation-local selection of the verified declaration, private emission and scoped omission of descriptive runtime metadata. The [implementor handoff](../../specs/017-original-not-implementation-handoff.md) identifies the compiler paths, acceptance evidence and deliverable for independent review. Section 17.1 records planning experiments at closed M16. Production implementation, validation and independent review are pending. Closure and commit require separate instruction.


## 17.3 Production implementation and validation, 2026-11-14

All three authorized checkpoints are implemented on baseline `7654102`; milestone
closure and commit remain separate instructions. The planning files, original
canonical source/oracle and §17.1 probes are retained unchanged.

### Implementation and preservation

`LanguageBootstrap.read` hashes the exact byte array subsequently decoded for its
single parse. It requires the 716-byte SHA-256 pin from spec 017. After successful
200-unit analysis it checks the sole shared declaration in the fresh language
package and creates an invocation-local `VerifiedLanguageFunction`. The final
checker result carries that handle separately from its user-unit inventory, through
both normal and prepared-Java-dependency routes. Public result constructors cannot
attach a handle. These internal bridge types stay beside the existing semantic
orchestration so construction remains package-private; no new module loader or
runtime is introduced.

`ScalarLowering` collects resolved uses and explicit named import identities over
all user trees before registering/lowering bodies. Only the exact verified model
selects the original unit; its function/type variables enter the inventory before
calls. Context then switches to the original checked unit for ordinary
`functionStage`, indirect call, unary negation, region lowering and Java emission.
One declaration supplies one factory/stage across admitted concrete actuals; a
no-use application emits no library body. Entry selection remains user-only.

The existing syntax visitor is shared with the checked library traversal. Only
the two exact anonymous-doc nodes receive syntax exceptions. Typed metadata
admission checks site identity, literal-doc shape, method/parameter annotation
counts, resolved tagged/since/shared identities and original tagged/since literal
arguments. No annotation list or executable AST node is removed, replaced or
mutated. Frontend annotation checking and ordinary user annotation gates remain
active. Descriptive metadata has no private runtime representation. A user display
path equal to the original resource is emitted with a `user:` prefix in maps.

The original not resource remains byte-for-byte unchanged; no new original source
or native implementation is imported/adapted. Its source header and the existing
component licenses/ANTLR notice are retained. `IMPORTS.md` records its executable
role, pin and bounded domain. Full-domain transport, and/or, Finished, reflective
metadata and reusable binary linking remain outside M17.

### Incremental and checkpoint evidence

All commands ran from `E:\ProjectsOther\ceylon\ceylon-fenix`, JDK
25.0.4.1+1 Temurin. Focused runs, without clean:

```powershell
./gradlew.bat :typechecker:test --tests '*OriginalNotTest' --tests '*BootstrapTest' --offline --console=plain
./gradlew.bat :jvm:test --tests '*OriginalNotCompilerTest' --offline --console=plain
./gradlew.bat :jvm:test :cli:test :cli:prepareCompiler --offline --console=plain
./gradlew.bat :jvm:test --tests '*OriginalNotCompilerTest' :typechecker:test --tests '*OriginalNotTest' :cli:prepareCompiler --offline --console=plain
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --preflight
```

All passed. Observed Gradle elapsed times were 9 s, 14 s, 11m08s and 21 s.
The broad JVM/CLI run preceded the final literal-metadata shape checks; the last
focused run verified those checks. The forthcoming clean full gate covers the
complete final production inputs.

The preflight evidence directory is
`build/acceptance-original-not/20261114-161830-000f301e/`: **23 child commands**,
396.49 s summed child time, **180 rejected API batches across 30 families**.
It independently checks frontend success/failure, source/line/column/origin,
original frontend diagnostics, whole-batch physical/package/order permutations,
empty artifacts and fail-fast emission/publication hooks. Public API identity
observations verify fresh models, the package/call/AST identity, original operator,
p/val binding and intact annotations after lowering. Both checker routes and
reserved-package rejection are covered. CLI and repeated public API class/JAR
launches match the six-line oracle, with empty stderr and final newline. The
throwing callback and bytecode/source-map witnesses pass. This is explicitly
**incomplete checkpoint evidence**, not the complete M17 acceptance gate.

Canonical checkpoint inventory: Program, one user class, two private callable
signatures and four private closures (one callback reference, two typed adapters,
one retained original stage): eight classfiles. Discovered factory `$b3` is called
on generated Java line 71, mapped to user `run.ceylon:14:22`. It constructs stage
`$closure3`; its callback/negation on generated line 40 maps to original
`not.ceylon:17:13`. `javap -p -c -l` shows Object argument transport, one callback
invokeinterface and Boolean inversion. The throwing run's stage frame on line 40
maps to the same original site. Numeric names are observations, not assertions
hardcoded into the runner. Generated Java, maps, complete binary inventories,
class hashes, bytecode and runtime stderr are retained with the commands.

### Frozen final-candidate gates

The final sequential driver is `build/m17-final/run_gates.py`; its exact argv,
start times, exits and durations go to `gates.json`, with one log per gate.
`source-inputs.json`, `all-non-document-inputs.json` and `environment.json` record
frozen compiler/fixture/build inputs, supplemental non-document inputs and host/JDK.
No compiler, build, test or fixture changes are permitted during these gates.
The initial full clean command is:

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
```

The clean gate, complete M17 gate, M16 production gate and development guide's
predecessor/infrastructure inventory are running sequentially. Fresh XML, counts
and distribution hashes will be copied after clean completion. Pending gates
are not passing evidence; final completed results will be appended below.


### Clean full gate completed

The frozen clean offline gate passed in **747.55 s (12m27s)**, all **25 tasks
executed**. Fresh XML contains **301 tests**, zero failures/errors/skips:
103 typechecker, 163 JVM and 35 CLI; model has no tests. The driver checked every
XML file's modification time against this gate's start and copied results to
`build/m17-final/junit/{typechecker,jvm,cli}/`. Counts are in
`junit-counts.json`; five staged JAR hashes are in `distribution-sha256.json`.
The complete log is `00-clean.log`. Both freeze manifests still matched at the
intermediate audit (561 selected source/build inputs; 585 non-document inputs).
The complete M17 runner then started at
`build/acceptance-original-not/20261114-163856-0e1519f1/`; its unfinished status
at this point does not count as acceptance success.


### Complete M17 production gate completed

The default complete runner passed in **561.91 s (9m22s wall gate time)**:
**121 child commands, 30 negative families, 180 rejected API batches**. Every
expected exit matched. Final evidence is
`build/acceptance-original-not/20261114-163856-0e1519f1/`, with `summary.json`,
`commands.json`, `resource.json`, `input-sha256.json`, `case-input-sha256.json`,
`api-summary.txt`, generated Java/maps, bytecode and per-application inventories.
The clean compiler JARs and copied distribution match. Repository resource and
staged JAR entry match the 716-byte original pin.

CLI and repeated API class-directory/executable-JAR launches matched exactly:

```text
select
ready
first
false
second
true
```

Each successful launch exited 0 with empty stderr and the final newline.
Canonical jdeps output for classes and JAR was `java.base`. Canonical inventory
is eight classes: Program, one user class, two signature interfaces and four
closures. Dynamic discovery again found factory `$b3`, caller Java line 71
(`app/run.ceylon:14:22`), original stage `$closure3` and callback/negation Java
line 40 (`org/eclipse/ceylon/fenix/bootstrap/ceylon/language/not.ceylon:17:13`).
`canonical-inventory.json` records SHA-256 for every generated file/class;
`canonical-bytecode.txt` includes the actual factory/stage/callback path.

The throwing callback printed exactly `select`, `ready`, `throw` and terminated
with exit 1 before LATER. Runtime stderr includes:

```text
at demo.Fail.number(Fail.java:1)
at org.eclipse.ceylon.fenix.generated.Program.$b0(Program.java:49)
at org.eclipse.ceylon.fenix.generated.Program$$closure0.$invoke(Program.java:10)
at org.eclipse.ceylon.fenix.generated.Program$$closure1.$invoke(Program.java:20)
at org.eclipse.ceylon.fenix.generated.Program$$closure3.$invoke(Program.java:40)
```

The stage frame on line 40 is the mapped original callback call, not a user
homonym. Its names/line numbers are run observations; the runner discovers them.
The full trace and `throw-inventory.json`/`throw-bytecode.txt` remain in evidence.
This application explicitly needs the local demo.Fail dependency; the canonical
application needs only java.base.

All remaining spec §5 controls passed: inferred/aliased calls, exact reference
identity via observable instance state, factory/callback counts, deferred/repeated
execution, independent stages and two concrete actuals sharing one original
body; explicit-import-only and no-use controls; unnegated homonym/mixed targets;
forged original display path with escaped user provenance; exact full user copy
with ordinary metadata rejection; reserved package/subpackage API/CLI failures;
corrupt documentation, still-parseable changed body and missing compiler resource
as CLI 3 bootstrap failures, with no output; same-path explicit dependency
resources; located typed/semantic/annotation negatives; positive physical layouts;
every generated binary colliding against directory and JAR inputs; unchanged
existing outputs. The [coverage ledger](../../specs/017-original-not-coverage.md)
maps these to commands and the preserved global infrastructure gates.

Newly demonstrated complete original implementations: **one unchanged file and
one body**, original `ceylon.language::not`, on **M16's admitted non-null
source-reference actuals with exact callback agreement**. Original source/native
adaptations: **zero**. Other 199 bootstrap units retain their semantic role;
and/or, Finished and full-domain generic transport are not exercised original
implementations in this milestone. M16 and predecessor/infrastructure regression
gates are still running; no independent review, closure or commit is claimed.

### Interrupted M16 attempt and restart

The first M16 attempt stopped recording at 17:19:55 after 499 child commands.
The session handle was gone on resumption, no M16 runner or child was active,
and there was no summary or exit result. The last recorded command compiled a
generated helper collision fixture successfully. The interruption cause is
unverified. The attempt is preserved in
`build/acceptance-generic-callables/20261114-164818-f0b285f9/` and
`build/m17-final/interrupted-gates.json`.
The 585 non-document input hashes and five staged JAR hashes matched their
freeze manifests. A detached driver resumed the sequence from a fresh complete
M16 attempt, keeping the completed clean and M17 results. It uses the original
gate arguments and writes results to `build/m17-final/gates.json`.


### Final validation and independent-review candidate

All 16 gates passed sequentially on the frozen candidate. The full command,
timestamps, exit and duration for each gate are in `build/m17-final/gates.json`.
The logs use the corresponding gate ID. The successful M16 run recorded 635
commands, 118 negative families and 708 rejected API batches in
`build/acceptance-generic-callables/20261114-172545-a24bfeea/`.
The M11 mapped runner verified all 280 cases and the retained external checks.
The Java interop infrastructure gate passed 190 processes.

| Gate | Elapsed seconds |
| --- | ---: |
| `00-clean` | 747.55 |
| `01-m17` | 561.91 |
| `02-m16` | 2107.66 |
| `03-006-nullable-text` | 46.94 |
| `04-007-bounded-loops` | 44.38 |
| `05-008-reference-objects` | 65.00 |
| `06-009-interface-implementations` | 549.64 |
| `07-010-interface-properties` | 428.44 |
| `08-011-interface-chains` | 669.75 |
| `09-012-conditional-expressions` | 636.92 |
| `10-013-generic-references` | 182.73 |
| `11-014-instance-state` | 282.10 |
| `12-014-instance-state` | 15.92 |
| `13-015-callable-capture` | 515.24 |
| `14-jvm-infrastructure` | 8.76 |
| `15-java-infrastructure` | 243.45 |

The final audit matched all 585 frozen non-document inputs and all 5
staged compiler JAR hashes. It verified the baseline HEAD and empty index.
See `build/m17-final/final-audit.json`. The working tree is ready for
[independent review](../../specs/017-original-not-review-handoff.md).
M17 remains open and uncommitted.

## 17.4 Independent implementation review (2026-11-14)

Reviewed the working-tree implementation against baseline `7654102`, spec 017,
its handoff and coverage ledger. **No actionable defects found within the accepted
one-file, non-null source-reference scope.** No production code was changed.
Closure and commit remain separate decisions.

Source inspection traced the hashed byte array into the single bootstrap parse,
the invocation-local checked declaration handle through both checker routes,
whole-batch identity selection, exact metadata sites and original-body lowering
through the ordinary callable/negation path. User-unit inventory, entry selection,
binary collision checks and publication remain bounded as specified. The public
compiler does not accept caller-supplied checked trees.

Fresh sequential commands from the project root, with JDK
`25.0.4.1+1-temurin-jbang`:

```powershell
./gradlew.bat :typechecker:test --tests '*OriginalNotTest' --tests '*BootstrapTest' --rerun --offline --console=plain
./gradlew.bat :jvm:test --tests '*OriginalNotCompilerTest' --rerun :cli:prepareCompiler --offline --console=plain
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --smoke
& "$env:JAVA_HOME/bin/java.exe" -cp 'cli/build/parser/lib/*' build/m17-review/ReviewProbe.java build/m17-review/probe-output
```

All **8 selected JUnit tests** freshly passed, with zero failures/errors/skips.
Compilation/staging dependencies were up-to-date. Reported Gradle elapsed times
were 1 minute and 1m28s; XML test times were 53.558 seconds for the four frontend
tests and 15.008 seconds for the four JVM tests. XML copies and review summary
are in `build/m17-review/`.

The smoke passed **23 child commands** (18.337 seconds summed child time), with
evidence in `build/acceptance-original-not/20261114-191507-a3f4387e/`. This is
explicitly incomplete acceptance and runs zero negative API matrix batches.
Canonical CLI/API class-directory and executable-JAR launches matched the exact
six-line oracle. Dynamic bytecode/map inspection connected factory `$b3` to
stage `$closure3`, whose generated callback/negation line 40 maps to original
`not.ceylon:17:13`; the throwing callback stack included that stage frame.
The canonical dependency closure was `java.base`.

The independent public-API probe combined an aliased user homonym with the exact
original resource display path, an aliased genuine target, and a generic wrapper
applying genuine `not` twice. Execution printed `true`, `false`, `true`; the map
kept escaped user provenance distinct from original provenance. An unused explicit
import selected the original body. A byte-identical annotated original file in an
ordinary user package was rejected without artifacts or output publication.
The reproducible probe is retained in `build/m17-review/ReviewProbe.java`; reruns
must choose a fresh output directory.

All **585 frozen non-document input hashes** and **five staged compiler JAR
hashes** matched the implementation's final manifests. The complete clean/full
JUnit, M17/M16 and predecessor/infrastructure gates in §17.3 were inspected as
existing evidence, not rerun or claimed as fresh review execution. No OS-level
filesystem/network tracing was performed.

During review, shell output and Gradle startup were temporarily delayed. Process
inventory, a Gradle thread snapshot and a small E: read/write probe were inspected;
the probe passed and Gradle resumed without retry or increased deadlines. Other
Java processes included IDE/Gradle daemons; the exact delay cause was not proven.
No failed or interrupted test run was counted as passing evidence.


## 17.5 Milestone closure (2026-11-14)

The user authorized marking M17 closed and committing the relevant changes after
independent review. **M17 is closed within spec 017's accepted scope:** one complete
unchanged original `ceylon.language::not` file/body executes on M16's admitted
non-null source-reference actuals with exact callback agreement. Source/native
adaptations: zero. Full-domain transport, `and`/`or`, Finished, reflective metadata,
general library linking and a reusable runtime ABI remain separate decisions.

Closure relies on the frozen implementation gates in §17.3 and independent review
in §17.4: 301 full-gate tests, complete M17/M16 and required predecessor gates,
then eight fresh focused review tests, the 23-command smoke and independent
impersonation/composition probes. Review found no actionable defects. Closure
changes only status documentation; production inputs remain the reviewed candidate,
so no compiler suite was rerun for this documentation update.

PLAN.md now directs investigation and a concrete M18 proposal before implementation
approval. Earlier pending-review/closure statements and handoffs are historical.
The accompanying milestone commit includes implementation, focused tests, original
source provenance, accepted specification, planning probes, production acceptance
runner, usage and the complete dated record. Generated artifacts and local review
outputs remain ignored under `build/`.
