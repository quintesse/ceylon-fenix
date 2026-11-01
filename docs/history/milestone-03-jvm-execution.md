# Milestone 03 Jvm Execution

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 3: compile and run a scalar JVM application

Specification: [003-jvm-scalar-execution.md](../../specs/003-jvm-scalar-execution.md). Investigation/source trace: [003 JVM boundary experiments](../../specs/experiments/003-jvm-boundary/README.md). The bounded scalar application backend is implemented and closed after the independent review in section 3.7.

### 3.1 Investigation and ordering recommendation (2026-10-29)

- [x] Trace Java/Ceylon binary reading, model construction, module visibility and metadata separately from artifact acquisition. Legacy `AbstractModelLoader` contains useful conversion logic but also artifact/module-manager coupling; its javac adapter depends on the compiler fork. A classpath alone still does not populate the Fenix semantic graph.
- [x] Trace scalar lowering and runtime requirements. Legacy Integer operations use Java long arithmetic; scalar interpolation uses Java StringBuilder. Full boxed language classes bring generated language interfaces, reified descriptors and metamodel dependencies. The proposed scalar boundary needs no new runtime source imports.
- [x] Evaluate standard Java source compilation and direct JDK Class-File API emission with small reproducible probes. Both work on the selected JDK. Recommend source emission for this bounded milestone because it provides inspectable output and delegates JVM class construction to javac. The permanent backend remains open.
- [x] Define the positive subset, exclusions, API/CLI, output lifecycle, implementation sequence, edge-case acceptance tests and exact source/dependency boundaries in spec 003.

Recommended order: first execute a closed source-batch application; then specify bounded explicit Java/JDK binary loading and calls; decide reusable Ceylon library ABI/metadata/runtime together before adding separately compiled Ceylon libraries. Binary loading is not a prerequisite for the scalar application: all user declarations already resolve in the source batch and javac resolves the backend's JDK implementation calls. This recommendation neither changes language semantics nor commits Ceylon module identities to JPMS names.

The proposed implementation adds a `jvm` subproject, emits one application class through public `JavaCompiler`, and uses only `java.base` at application runtime. It supports Integer/Boolean/String, top-level scalar functions, initialized locals, assignment, if/while, scalar operators/interpolation and print. Unsupported constructs fail explicitly, including unused code. No external dependencies, object runtime, legacy metadata/ABI claim, automatic execution or stable generated API is included. The implemented CLI staging inventory is now five JARs, including the new project-owned JVM backend; generated applications need none of them.

### 3.2 Executed investigation evidence

Legacy HEAD confirmed as `060c4faecbcf0f334565832354683b4bb1d31e2c`. Selected JDK verified as Temurin `25.0.4.1+1-LTS`; no global environment changes. Fenix still has no `.git` directory.

Executed from Fenix:

```powershell
pwsh -NoProfile -File specs/experiments/003-jvm-boundary/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Final script exit 0; all investigation assertions passed:

- The proposed Ceylon calculation/loop/print example passes the existing semantic checker. A **hand-written Java lowering** compiled using public JavaCompiler with empty application classpath/sourcepath, then ran in a separate JDK-only process. Output: `sum of squares: 55`, `true`, `-2`, `-1`. This does not constitute a Ceylon emitter.
- The public JDK Class-File API emitted and parsed a version-69 class; invoking its small arithmetic method returned `42L`. No preview flag or third-party bytecode library. General control flow/debugging was not exercised through this API.
- Public JavacTask/Elements read a fixture generic class, its bound and two overloads from both a class directory and JAR; JDK String resolved in `java.base`. The fixture's throwing static initializer did not execute. No mapping into Ceylon declarations was implemented.
- A synthetic fixture compiled with two **original** legacy annotation definitions retained Ceylon union type text in TypeInfo despite an erased Object return descriptor. Raw classfile reading recovered it without annotation classes on the probe's runtime classpath. This is metadata inspection, not a legacy binary-library compatibility test.
- Actual `typecheck.java` with the fixture JAR on its launcher classpath still rejected the Java package, exit 1 as expected. No semantic dependency loading appeared implicitly.

Only documentation and isolated experiment sources were added/changed; generated files are under ignored `build/experiments/003-jvm-boundary`. The metadata probe reads two legacy sources explicitly as experiment inputs; production has no new sibling dependency. An initial probe compile had an ambiguous Attributes import, corrected before the successful full run. No legacy checkout files were written, no production implementation or build configuration changed, and no chat was created/messaged. The existing 60-test production baseline was not rerun for this documentation/probe-only change. Other platforms, OS network denial, full runtime extraction, JPMS input handling and binary-model adaptation remain unverified.

### 3.3 Implemented boundary and closure

- [x] Implement the bounded spec's original-syntax/typed admission, lowering and source emission.
- [x] Integrate public javac, isolated compiler inputs, output publication and source diagnostic mapping.
- [x] Add the compile API/CLI, staging alias and documented end-to-end example.
- [x] Execute full regressions, isolated compile/run/JAR acceptance and semantic edge cases (observed results below).
- [x] Record implementation mechanics, validation evidence and remaining limitations in README/spec 003.
- [x] Complete independent acceptance review and close Milestone 3 (section 3.7).


### 3.4 Executed implementation acceptance (2026-10-29)

Environment verified by absolute executable: Temurin `25.0.4.1+1-LTS` at `C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang`. Gradle/dependency pins are unchanged: Gradle 9.2.1, ANTLR 3.5.2, JUnit Jupiter 5.14.1. All work was in Fenix; the legacy checkout was read-only reference material. No Git initialization, publication or chat creation/messaging occurred.

Executed from the Fenix root:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat check :cli:prepareCompiler --offline --console=plain
.\gradlew.bat :jvm:test --tests '*crossPackageAliasesAndEscapedNames' --tests '*divisionByZeroRemainsRuntimeFailure' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*bootstrapAliasesAndSameNamesInDifferentPackages' --tests '*allExcludedFamiliesFailEvenUnused' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

The full acceptance script executes `.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain`, then the actual source-launch compiler, separate JDK-only class-directory applications, jdeps, standard jar packaging and java -jar. Its latest version chooses a fresh run directory under `build/acceptance-jvm/`; compiled source/maps/classes/JAR and logs stay there. The manual README commands using `build/squares-app` were also executed successfully by the first script run.

Final corrected-source acceptance completed successfully in **4m 16s**, with 24 Gradle tasks executed. The final script evidence is `build/acceptance-jvm/20261029-180937-d77e313e/`.

Observed: **80 tests passed, zero failures/errors/skips**: all previous 60 regressions, 14 JVM API/execution cases and 6 compiler CLI cases. Clean generation/compilation succeeds offline; only the existing imported-source deprecation/unchecked warnings remain. The first full incremental run passed 77 tests before the final three additional acceptance cases were added.

Acceptance evidence includes:

- The exact investigation Ceylon source is now compiled by the real Ceylon emitter. Class-directory and executable JAR launches both exit 0 with `sum of squares: 55`, `true`, `-2`, `-1`. Hello compiles and runs with output `Hello`. jdeps reports only `java.base`.
- Cross-file/package calls, reverse input order, direct/mutual recursion, distinct same-named declarations/scopes, escaped/Unicode/Java-keyword names, scalar type/annotation/constant/print aliases and scalar-only wildcard imports pass.
- Typed locals/parameters/results, mutable assignment, branches, zero/multiple loop iterations, early returns, constant false/true loops and defensive nonvoid epilogues execute correctly.
- Integer max/min, wraparound, minimum negation/division overflow (including nested literal negation), signed division/remainder, high-bit hex/binary, grouping/magnitudes and direct-vs-parenthesized negative minimum are covered. Excess decimal/hex/binary magnitude is CODEGEN before javac. Division by zero compiles and fails only when the separate application runs.
- Dynamic String value equality/inequality, concatenation/grouping, templates, scalar text, left-to-right single evaluation, short circuiting, quotes, multiline verbatim strings, backslashes, controls/NUL, supplementary Unicode and literal backslash-u text pass. Literal size-limit rejection is explicit; two 35000-byte segments concatenate successfully without javac constant folding.
- Unsupported families are checked in unused code, including original destructuring syntax rewritten by LiteralVisitor. Entry and semantic/syntax/lexer failures publish no output. The checker and parser retain their broader existing behavior.
- The actual source-launch CLI runs from copied five-JAR distributions with fresh homes and ambient Java option overrides removed. A deliberately throwing annotation processor on the launcher classpath does not execute. Generated applications run with only their classes.
- Existing outputs and concurrent destinations are preserved; source failures have no artifacts/main class. Injected javac rejection retains source/map/diagnostics in marked staging; emitter and unexpected failures propagate and the CLI returns 3. Corrupt packaged bootstrap also returns 3; I/O and malformed invocation/input return 2. Windows sharing-denied compiler input returns 2.
- Result-list snapshots, repeated invocation isolation, complete staged inventory, diagnostic coordinates/origins, stream separation and timeouts are tested. Public javac/classpath/processor isolation and production source/dependency inspection establish the local boundary; OS network denial was not enforced.

Initial test-only failures exposed invalid fixtures: Ceylon rejects shadowing an enclosing local and requires multiline-string alignment with its opening delimiter. Fixtures were corrected without changing frontend behavior or suppressing tests. The parser's ordinary assignment is a SpecifierStatement; it is admitted only with eager assignment to a resolved mutable local. Final review also made invalid non-function entries report the declaration location and made the acceptance script use fresh paths on reruns.


Additional source-launch package-entry acceptance used copies of the existing package example under build output:

```powershell
New-Item -ItemType Directory -Force build/package-entry-src/demo, build/package-entry-src/helper | Out-Null
Copy-Item examples/packages/run.ceylon build/package-entry-src/demo/run.ceylon
Copy-Item examples/packages/helper/answer.ceylon build/package-entry-src/helper/answer.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path "cli/build/parser/lib/*" cli/compile.java --out build/package-entry-app --entry demo::run --source-root build/package-entry-src build/package-entry-src/helper/answer.ceylon build/package-entry-src/demo/run.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path build/package-entry-app/classes org.eclipse.ceylon.fenix.generated.Program
```

It compiled successfully with reversed source operands and ran with only application classes, printing 42. A final source inspection identified that unparenthesized nested literal negation could form Java's decrement token. The earlier staged compiler reproduced the generated-Java failure on `print(-(-1)); print(-(-9223372036854775808));` and retained the diagnostic source/map as designed. Unary emission now parenthesizes operands, and the integer execution regression includes both cases. The actual updated source-launch compiler compiled the same probe successfully; an application-only launch printed 1 and -9223372036854775808. The final clean acceptance run passed with that correction.

No approved language semantics, backend, runtime or milestone-scope changes were required. The documented 60000-byte literal-segment limit is the specification's permitted explicit backend-size policy. No other intentional deviations or unresolved implementation failures are recorded. Independent review and closure are still pending; no next milestone work has begun.


### 3.5 Readable generated string literals (2026-10-30)

At the user's request, Java emission now retains printable text as readable source instead of escaping all ASCII as octal and all non-ASCII as Unicode. Standard Java escapes handle quotes, backslashes, newline, carriage return, tab, backspace and form feed. Remaining controls, format/line-separator characters and unpaired surrogates stay escaped. Supplementary Unicode pairs remain readable UTF-8. Every literal backslash is escaped, preserving Java Unicode-preprocessing safety.

Verified on the explicit Temurin JDK 25 with:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*squaresAndHello' --tests '*readableStringLiteralsRoundTripThroughJavac' --tests '*stringValuesEscapesTemplatesAndOrder' --tests '*verbatimStrings' --tests '*largeStringExplicitLimitAndNoConcatFolding' :cli:prepareCompiler --offline --console=plain
& "$env:JAVA_HOME\bin\java.exe" --class-path "cli/build/parser/lib/*" cli/compile.java --out build/readable-strings-app-20261030 --entry run examples/jvm/squares.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path build/readable-strings-app-20261030/classes org.eclipse.ceylon.fenix.generated.Program
```

All five focused tests passed with no failures/errors/skips. The new round-trip test compiles emitted literals with javac and checks every resulting UTF-16 code unit in a separate process: readable ASCII/Unicode, quotes, controls, one through four backslashes before literal u text, line separators, a format character, unpaired surrogates and a trailing backslash. The existing source-level string/template/verbatim/size-limit regressions also pass. Squares compiled and ran with unchanged output (sum of squares: 55, true, -2, -1); generated Program.java visibly contains readable strings such as "sum of squares: ". The full milestone suite was not rerun for this emission-presentation change; the earlier 80-test acceptance remains historical evidence. Independent review and milestone closure remain pending.


### 3.6 Readable Java concatenation (2026-10-30)

At the user's request, the Java emitter now uses `+` for ordinary String addition and interpolation. Integer expressions retain parentheses; templates retain their initial String operand (including an empty string when needed) so consecutive Integer expressions stringify rather than add. Other empty template literal segments are omitted. Source evaluation order and single evaluation remain unchanged.

A conservative 60000-byte bound on constant text selects the existing StringBuilder form for large concatenations. The bound uses modified UTF-8 bytes and scalar formatting bounds, protecting javac's folded constants and invokedynamic recipe constants even when a template includes a dynamic value. Nested builder fallbacks break folding; their parent may use ordinary `+`. Per-literal admission limits remain unchanged.

Executed with the explicit Temurin 25.0.4.1+1 JDK:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*squaresAndHello' --tests '*readableStringLiteralsRoundTripThroughJavac' --tests '*stringValuesEscapesTemplatesAndOrder' --tests '*verbatimStrings' --tests '*largeStringExplicitLimitAndNoConcatFolding' :cli:prepareCompiler --offline --console=plain
& "$env:JAVA_HOME\bin\java.exe" --class-path "cli/build/parser/lib/*" cli/compile.java --out build/plus-strings-app-20261030 --entry run examples/jvm/squares.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path build/plus-strings-app-20261030/classes org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME\bin\javap.exe" -c -p -classpath build/plus-strings-app-20261030/classes org.eclipse.ceylon.fenix.generated.Program
```

All five focused tests passed with zero failures/errors/skips. They verify readable `+` with no StringBuilder in the ordinary example, numeric grouping and consecutive numeric/Boolean interpolation, side-effect order and short circuiting, escaping/UTF-16 round trips, and size-limit behavior. Large ASCII literal concatenation, a dynamic template with 66000 modified-UTF-8 bytes of Unicode literal text, and a parent concat around a nested fallback all compile and execute correctly. The ordinary Squares source-launch compile/run preserved its four expected output lines; generated Java now contains `"sum of squares: " + b4`, and javap confirms `invokedynamic makeConcatWithConstants`. No new external dependencies or runtime boundary changes. The full milestone suite was not rerun for this focused emitter change; independent review and closure remain pending.

### 3.7 Independent acceptance review and closure (2026-10-30)

No blocking finding within spec 003's scalar application boundary. Milestone 3 is closed, including the readable Java literal and concatenation changes. Production/test/build source was not changed during this review. Maintained review probes and the detailed timing report are in [specs/experiments/003-review/README.md](../../specs/experiments/003-review/README.md).

Executed with the explicit Temurin JDK 25 installation, from Fenix:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --profile
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun --parallel --max-workers=3 --offline --console=plain --profile
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

- Clean build: **81 tests passed, zero failures/errors/skips**, all 24 actionable tasks executed, **258.6 seconds**. This includes all previous regressions and the new readable-literal round-trip test. The executed compiler CLI suite verifies isolated source launches, JDK-only application execution, jdeps, ordinary executable JAR packaging, corrupt resources and annotation-processor isolation.
- Reviewed source admission, typed/declaration-identity lowering, integer range/sign/overflow behavior, String value semantics and safe readable concatenation, ordering/short circuiting, flow barriers, source maps, public javac configuration and output publication/failures against the specification.
- Twelve additional independent probes passed: argument ordering, condition reevaluation, else-if returns, discarded scalar calls in void bodies, Boolean singleton types, negative radix literals, empty/adjacent templates, short circuiting, print binding, unsupported unused syntax/imports and unresolved names. Nine programs ran in separate processes with only generated classes. All 200 bootstrap resources still match the legacy originals byte-for-byte.
- Parallel test run: **81 tests passed again**, **130.6 seconds**. All three test tasks executed; 17 compilation/staging prerequisites were up to date. This is separate-worker-JVM parallelism, not evidence of thread-safe shared semantic models.

Validation limits remain: Windows/JDK 25 and the stated scalar subset, no full language/legacy ABI compatibility, no binary dependency loader or complete language runtime, no OS-enforced network denial, and no in-process compiler concurrency guarantee. The legacy checkout remained read-only. Logs and baseline XML/profile evidence are under `build/review-003/` and `build/reports/profile/`; no production fixes were required. Earlier pending-review statements in sections 3.4–3.6 describe their historical state and are superseded by this closure.

### 3.8 Test performance findings and follow-up (2026-10-30)

The four-minute timing is reproduced and explained. Serial Gradle test tasks used **131.08 s CLI**, **97.12 s JVM**, and **15.21 s frontend**; only about 15 s remained for other clean-build work. The 81-test count hides loops: one exclusion test invokes the compiler **47 times** and takes **50.85 s**.

The normal hello check took about **1.2 s when warm**, over **99.9% in constructing/checking the fresh 200-source bootstrap**, versus approximately 0.3–0.4 ms for the rest of the check. A fresh semantic CLI launch takes about **2.5–2.8 s**; source launching itself contributes roughly **0.3 s**. Reading/decoding the 200 resources alone takes about **21–29 ms warm across two runs**, so caching only source text would not remove most of the bootstrap cost. These are local measurements, not guaranteed timings elsewhere.

Measured immediate improvement: project test parallelism reduced test execution from about 243 serial seconds to about 130 seconds (roughly 46%) without changing tests or sharing compiler models. Compilation was up to date in that comparison; this is not a claim of a 2m10s clean build.

Proposed follow-ups, not implemented:

- Return before semantic bootstrap when original-syntax admission already rejects the batch, retaining input validation and ordinary syntax diagnostics. The gate already rejects 36 of the 47 exclusion fixtures, yet `CeylonJvmCompiler` currently still calls the checker before returning.
- Keep all behavioral assertions while moving repetitive pure admission/emission and CLI option/report matrices to their corresponding APIs. Retain meaningful real source-launch/isolation/end-to-end coverage and document any acceptance-strategy change.
- Treat a faster bootstrap representation as separate design work. Do not memoize/share mutable bootstrap ASTs or models; that would violate the existing per-invocation ownership contract. No bootstrap cache or test disabling was introduced here.

The detailed review report records reproducible probes, timing ranges, runner corrections and remaining uncertainties. Only parallel execution has a measured optimized-suite result; the other changes need implementation and before/after validation.

### 3.9 Bounded compiler/test performance follow-up (2026-10-30)

Implementation acceptance completed successfully; independent review is recorded in section 3.10, including a newly reproduced output-publication reliability issue. Milestones 1–3 retain their historical closure. Section 3.8 records the historical pre-change findings; its first two proposed follow-ups are implemented here. Bootstrap representation remains separate design work.

Implementation:

- Expose the checker's existing full batch validation as `CeylonTypechecker.validateSources`, returning the same sorted immutable snapshot without parsing/bootstrap. Ordinary checking calls the same validation and retains its behavior. Compilation preserves its prior null-field → options/output → full source-identity validation precedence before admission; malformed names/packages, reserved bootstrap packages and duplicate labels/package-filenames cannot hide behind unsupported syntax.
- Original-syntax admission now gathers lexer/parser/grammar diagnostics from every source, skips traversal of broken trees and returns early on errors. Diagnostics retain origins, coordinates and deterministic source/line/column order. Early rejection includes syntax/admission diagnostics; later semantic, typed-admission and entry diagnostics are unavailable. Admitted batches still call the real checker once with fresh trees; parser warnings are taken from the checker once. No models/ASTs cross between passes or invocations, and no bootstrap cache was added.
- Add an invocation-local semantic-call seam, alongside the existing emitter/publication seams. Three new JVM tests prove zero checker/emitter/publication calls on unsupported/malformed/mixed batches, complete input/options validation precedence, exact parser diagnostic retention/order, no output/staging, and one real semantic call for admitted input. The copied-distribution corrupt-bootstrap compiler test now also proves unsupported syntax returns exit 1 despite broken resources; admitted input still returns internal exit 3.
- Keep every existing fixture and substantive assertion. All 47 exclusion cases still call the compiler and assert unsupported locations/no artifacts; early cases additionally compare direct syntax admission. Existing direct emitter literal-to-javac round trips and source-level numeric/string/control-flow execution remain. Move repetitive compiler option/input and some entry/codegen cases, plus typechecker option/report ordering/partial-output/error matrices, to real compiled `Command.run` calls in-process. Helpers capture separate streams, pass explicit local fixture paths, and do not mutate cwd/home; typechecker captures strip only the temporary fixture prefix to retain label assertions. Semantic state is rebuilt on each call.
- Keep actual source launches for parse/typecheck/compile, copied JAR distributions/fresh homes, source-root mapping and containment, plain and report modes, success/warnings/source/usage/internal exits, damaged resources, hostile processors, and compile/run/jdeps/JAR execution. No mocks, removed cases, disabled tests or JUnit thread parallelism. Counts rise **81 → 84** solely from the three new JVM tests: 28 CLI, 18 JVM, 38 frontend.
- Document the measured project-parallel test command in README. Build versions/dependencies/global Gradle settings and language/runtime/dependency policy are unchanged. Maintained runtime/build source inspection found no sibling-checkout references; all writes are within Fenix. Copied-distribution execution and offline regeneration verify independence from legacy generated artifacts; OS-enforced read/network denial is not claimed.

Environment: explicit Temurin `25.0.4.1+1-LTS` at `C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang`; Gradle 9.2.1, ANTLR 3.5.2, JUnit 5.14.1 unchanged. Commands run from Fenix with that `JAVA_HOME`:

```powershell
# Identical before/after command; --rerun applies to each test task, not prerequisites.
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun --parallel --max-workers=3 --offline --console=plain --profile
# Full clean/offline acceptance plus source-launch compile/run/JAR/jdeps/sharing-denied input.
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
# Independent review probes, rerun as implementation regressions; not independent closure.
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Executed clean acceptance: `scripts/verify-jvm.ps1` exited 0. Its inner `.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain` regenerated/compiled offline and passed **84 tests, zero failures/errors/skips**, all **24 actionable tasks executed**, Gradle-reported **2m59s**. The complete script took **188.96 s**, including subsequent actual source-launch squares/hello, JDK-only execution, executable JAR, `jdeps` = `java.base`, Windows sharing-denied input (exit 2), and runtime dependency inspection. Evidence: `build/acceptance-jvm/20261030-170936-2009a2af/`. This script total includes work beyond Gradle; do not compare it directly with the historical 258.6 s profiled clean-build figure. Historical clean/parallel measurements in sections 3.7–3.8 remain unchanged.

XML test-name comparison against the saved pre-change run found **zero removed tests** and precisely the three new JVM tests. The final helper-path focused rerun passed; the earlier 4 JVM + 17 CLI focused run had passed all cases except that subsequently corrected path assertion. The full clean suite supersedes those intermediate failures.

Comparable forced parallel rerun (the identical profiled command above):

| Measurement | Before | After |
| --- | ---: | ---: |
| Wall time measured around Gradle | 142.16 s | 89.47 s |
| Tests / failures / errors / skips | 81 / 0 / 0 / 0 | 84 / 0 / 0 / 0 |
| Test tasks executed / prerequisites up to date | 3 / 17 | 3 / 17 |
| `:cli:test` profile time | 141.19 s | 88.55 s |
| `:jvm:test` profile time | 127.98 s | 76.72 s |
| `:typechecker:test` profile time | 25.007 s | 24.156 s |
| 47-case exclusion test XML time | 65.193 s | 15.664 s |

Observed total wall-time reduction: **52.69 s (37.1%)**, with three additional tests and no removed tests. Project task times overlap and must not be summed into parallel wall time. The historical 130.6 s parallel result is preserved as an earlier measurement, not substituted for this run's baseline. These are one before/after pair on the same machine/command with local scheduling/JIT/GC variability, not a guaranteed speedup or an isolated attribution to each edit. Compilation/staging was prepared before the after measurement; no compilation or test skipping accounts for the reported test speedup. Profiles: `profile-2026-10-30-18-01-23.html` and `profile-2026-10-30-18-09-58.html` under `build/reports/profile/`.

The review runner exited 0 with **all 12 probes passing**, including nine JDK-only application runs and three failure/no-output probes. It still counted **47 fixtures, 36 rejected by original syntax, 11 remaining**, with 105.0 ms total gate time in its fresh process. Evidence: `build/review-003/run-20261030-171200-efb2a6c8/`. The unchanged timing probe measured rejected compilation at **9.4 ms first, then 0.2/0.1 ms** in an already warmed semantic process, versus the historical 1193–1260 ms. Admitted hello semantic checks still took 1241.7–1491.2 ms warm, almost entirely bootstrap; admitted compiles took 1321.1–1734.4 ms. Fresh source-launch checks took 2806.4–2860.6 ms and precompiled fresh-process checks 2434.2–2449.7 ms. No faster admitted bootstrap or cold semantic-launch claim is made. Reusing these review probes is implementation validation, not independent review of this follow-up.

Evidence is under `build/performance-followup/`, `build/acceptance-jvm/`, `build/review-003/` and Gradle profile output. Initial development runs found two test-only issues (invalid EntryPoint construction outside assertThrows; platform separator changes in the new fixture helper); both were corrected without relaxing assertions or changing compiler behavior.

Remaining limits: Windows/JDK 25 evidence only; separate Gradle worker JVMs establish process isolation, not concurrent compiler API safety. Fresh semantic/bootstrap work still dominates admitted trivial programs. A faster bootstrap representation, binary loading, broader runtime/executable syntax and backend/ABI design are deferred. Early rejection deliberately cannot report later semantic diagnostics.

### 3.10 Independent performance review (2026-10-30)

The bounded performance changes are sound on inspection and regression testing: full batch/option validation precedes early rejection; lexer/parser/grammar diagnostics are collected across the batch; rejected syntax never reaches semantic analysis or publication; admitted input retains fresh bootstrap/model ownership. In-process CLI matrices still call the real commands. Actual isolated source launchers, stream/exit contracts, report modes, corrupt resources, processor isolation, JAR execution and output-race tests remain. No production or test-suite code was changed by this review.

Independently executed the exact forced parallel test command from section 3.9 with explicit Temurin JDK 25: **84 tests, zero failures/errors/skips**, **90.51 s** wall time, three test tasks executed and 17 prerequisites up to date. Profile: `build/reports/profile/profile-2026-10-30-19-03-32.html`; log/time: `build/performance-review/`. CLI/JVM/frontend task times were 89.61/78.45/24.631 s (overlapping). The 47-case exclusion test took 16.028 s. Comparing saved pre-change XML with this run found no removed test names and exactly the three documented additions. Inspection also confirmed retained fixtures/assertions and integration boundaries; name counts alone would not establish that. The new run corroborates the implementation's 89.47 s measurement. The saved 142.16 s before measurement and clean 84-test acceptance logs were inspected, not independently re-executed as pre-change or clean builds during this review.

Two independent probe attempts measured warm syntax rejection at 0.1–0.3 ms after an 8.4–9.7 ms first compile, while admitted warm semantic checks remained about 1.15–1.40 s, almost entirely bootstrap. The gate probe still counted 47 fixtures / 36 syntax rejections / 11 remaining. The performance improvement does not make admitted bootstrap fast.

**Open reliability finding:** the full independent runner did not pass in the workspace. Four of its nine valid compile/run cases failed at `Files.move(stage, output)` with `AccessDeniedException`; a second run outside the sandbox failed three different valid cases at the same operation. The sandbox is therefore not a sufficient explanation. Evidence: `build/review-003/run-20261030-180545-e2848c9b/` and `run-20261030-180633-6bcf998d/`. These failures must not be hidden by the passing Gradle suite or attributed to changed language behavior.

Added a standalone JDK-only reproducer, [PublicationProbe.java](../../specs/experiments/003-review/PublicationProbe.java), without Fenix classes. In an unsandboxed run, 4/30 directory moves immediately after standard javac failed with access denied; each recovered on the first 50 ms delayed retry (measured 52–56 ms). All 30 plain file-write/move controls succeeded. Evidence: `build/performance-review/publication.log`. This establishes transient publication failures in this environment, not their lock owner, antivirus involvement, platform generality or introduction by this performance change. The final move code predates the performance follow-up.

A controlled rerun of the same twelve independent fixtures, changing only their output parent to a fresh Windows temporary directory on C:, passed all twelve (nine actual application executions and three rejections). Evidence: `build/performance-review/temp-independent.log`, with the output path in `temp-root.txt`. That supports the semantic/execution review but does not clear the workspace publication failure or prove the difference is caused by the drive rather than timing or another environmental factor.

Reproduce from Fenix with the explicit JDK:

```powershell
& 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang\bin\java.exe' specs/experiments/003-review/PublicationProbe.java build/performance-review
```

The probe creates a fresh evidence directory, attempts 30 plain and 30 javac moves, and reports initial failures separately from recovery. Its exit 0 means the experiment completed, not that every initial move succeeded. No broad compiler acceptance or unconditional clean review is claimed from this follow-up.

### 3.11 Proposed next steps

Historical handoff: the publication proposal below was implemented in section 3.12; its independent review passed in section 3.13. The subsequent Milestone 4 specification request is completed by section 4 below. The original proposals and evidence are preserved here.

**First, bound and harden output publication.** Keep the existing complete staging directory and no-replacement move. Retry only a transient `AccessDeniedException` from the final move, with a small fixed backoff and a total bounded delay (at most about one second). Do not recompile/recheck sources or retry unrelated I/O. Preserve immediate rejection of existing/concurrently created destinations, never use replacement or assume an atomic move protects against overwrites, preserve interruption, and propagate persistent access denial as an I/O failure/CLI exit 2. Keep staging cleanup and the separate retained-internal-javac-failure contract intact. Do not add global mutable test switches, dependencies or configuration knobs for this narrow fix.

Use an invocation-local publication seam for deterministic tests: transient denial then success; persistent denial bounded by the retry budget; destination appearing between attempts with its bytes preserved; unrelated I/O without retry; interrupted delay; no published partial output or leaked ordinary-failure staging. Retain the existing real output race test. Re-run the full forced suite and all twelve independent workspace probes, and report any remaining intermittent failures rather than retrying the whole suite until green. The JDK-only reproducer is diagnostic evidence, not a deterministic pass/fail test to add to every build. This is a proposed handoff, not an implemented fix.

**Then specify Milestone 4: explicit local Java dependencies and a first static call.** Prepare `specs/004-java-interop.md` after tracing the Java-to-Ceylon model adaptation boundary from the 003 investigation. Candidate acceptance: a caller-built Java `demo.Numbers` with `public static long twice(long n)` supplied as either a JAR or class directory; Ceylon `import demo { Numbers } shared void run() { print(Numbers.twice(21)); }` typechecks, compiles and prints `42` with that dependency explicitly supplied at runtime. This is proposed behavior, not working support.

Start with public static methods with an exact primitive signature subset; resolve real Java declaration/container/supertype requirements rather than inventing fake classes or silently dropping unsupported signatures. Specify separate explicit dependency inputs for semantic analysis and generated javac, with no ambient launcher-classpath visibility, implicit manifest dependency expansion or remote lookup. Define missing/conflicting binary-name diagnostics and the minimum JDK symbol closure. Investigate whether a public JavacTask/Elements reader can supply the required model facts; the earlier reader experiment did not establish Ceylon adaptation. Keep loader, semantic graph and lowering responsibilities separate.

Defer broad Java overload/generic/null/instance-member interoperation, named Ceylon module/version graphs, JPMS mappings, compiled Ceylon metadata/ABI and boxed runtime expansion until their own traced boundary is specified. Unsupported features must fail explicitly. A faster bootstrap remains separate work; the current approximately 90-second forced development suite is sufficient to move toward useful interoperation after publication is reliable.

### 3.12 Bounded output-publication reliability implementation (2026-10-31)

The section 3.11 publication follow-up is **implementation complete and validated; independent review passed in section 3.13**. Sections 3.9–3.11 and the review experiments remain historical evidence. No Java interoperability, bootstrap redesign or next-milestone work is included.

`OutputPublication` isolates only the final complete-staging move. Production uses `Files.move(stage, output)` with no options. After access denial, the fixed delays are **25, 75, 200 and 500 ms**: at most **five move attempts** and **800 ms cumulative requested delay**. No semantic analysis, emission, javac or unrelated I/O is retried. Before each attempt and after each denial, destination checks use `NOFOLLOW_LINKS` so files, directories and symbolic-link entries stop publication. These checks supplement the move's no-overwrite behavior; neither replacement nor atomic-move options are used. Persistent denial propagates as I/O; unrelated I/O propagates immediately. Interrupted delay restores the flag and throws `InterruptedIOException`; an already interrupted thread stops before moving/delaying. The public API, dependencies and configuration remain unchanged. Move/delay seams are package-private and invocation-local, with no global mutable switches.

Eight deterministic helper tests use no real sleeping and cover transient success, exact bounded exhaustion, destination files/directories appearing during delay, destination appearing at the denied move, a race after the existence check, unrelated I/O, interrupted delay and preexisting interruption. Two compiler integration tests verify complete source/map/class artifacts and execution after recovery, one semantic/emitter pass, ordinary-failure cleanup for persistent/unrelated/interrupted/destination failures, and no newly published output. Existing destination-race and retained internal-javac-failure tests remain. The CLI exception-classification test now explicitly checks access denial and interrupted I/O as exit 2 with separate streams/no success message. Helper tests establish retry policy, compiler tests establish cleanup/artifacts, and the real CLI command boundary establishes exit mapping.

Environment: absolute `java.exe -version` verified Temurin **25.0.4.1+1-LTS** at the installation below; Gradle 9.2.1 and dependencies are unchanged. Executed from Fenix:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat :jvm:test --tests '*OutputPublicationTest' --tests '*publication*' --tests '*internalJavacFailure*' :cli:test --tests '*internalExceptionsAreExitThreeAndIoIsExitTwo' --offline --console=plain
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun --parallel --max-workers=3 --offline --console=plain --profile
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome $env:JAVA_HOME
```

Focused validation passed **12 tests**, zero failures/errors/skips, Gradle-reported **23 s**. The initial sandboxed Gradle launch could not open the existing wrapper-cache lock; the executed tests used approved cache access. This cache-access issue is distinct from the historical final-publication failure and does not identify its cause.

The forced parallel suite passed **94 tests**, zero failures/errors/skips: **28 CLI, 28 JVM, 38 frontend**, **93.923 s** measured wall time (Gradle: **1m33s**). All three test tasks executed and 17 prerequisites were up to date. The count increases from 84 solely through eight helper and two compiler tests; no fixtures, tests or assertions were removed or disabled. No whole-suite retry was used. Evidence: `build/publication-followup/parallel.log`, `parallel-seconds.txt`, `test-totals.csv`; profile `build/reports/profile/profile-2026-10-31-09-44-47.html`.

The independent runner exited **0**, with **all twelve fixtures passing** in its normal workspace output location, including nine compiled/JDK-only application executions and three source rejections. Total runner time: **56.793 s**. Evidence: `build/review-003/run-20261031-084633-2b5580b6/` and `build/publication-followup/independent-runner.log`, `independent-seconds.txt`. No temporary-directory substitution or runner retry was used. Its unchanged gate probe still counted 47 fixtures / 36 original-syntax rejections / 11 remaining. Reusing the independent runner here is implementation validation, not independent review of this fix.

No compiler publication failures remained in these executed validations. This is bounded recovery, not proof that access denial cannot recur: persistent denial still fails with I/O/CLI exit 2. The lock owner remains unknown. Requested backoff totals 800 ms, but OS scheduling and I/O can increase actual elapsed time. Evidence is Windows/JDK 25 only; native symbolic-link creation was not separately exercised by these tests (entry checks use `NOFOLLOW_LINKS`). Ordinary cleanup and retained internal-javac diagnostic staging remain distinct. `PublicationProbe.java` was neither modified nor rerun for acceptance; it intentionally exercises raw JDK moves and may continue to show initial denials. Legacy sources remained read-only. No commits, other chats or next-milestone implementation were created.

### 3.13 Independent publication-fix review (2026-10-31)

**Passed.** The user confirmed that this independent review completed after the Milestone 4 implementation instructions were generated. The recorded evidence below is retained as completed review evidence; Milestone 4 implementation validation neither repeats nor replaces it.

Reviewed commit `c564a5b`, its compiler/CLI integration, deterministic tests and specification against the section 3.11 requirements. **No actionable findings.** Retry scope and bounds, destination preservation, interruption, I/O classification, ordinary staging cleanup and retained internal-javac diagnostics are consistent with the intended fix. No production/test/build changes were needed. Existing Milestone 4 working-tree changes were left intact.

Independently executed from Fenix with explicit Temurin `25.0.4.1+1-LTS`:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun :cli:prepareCompiler --parallel --max-workers=3 --offline --console=plain --profile
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome $env:JAVA_HOME
```

The forced suite passed **94 tests, zero failures/errors/skips** (28 CLI, 28 JVM, 38 frontend); Gradle reported **1m 34s**, with all three test tasks executed and 17 prerequisites up to date. Evidence: `build/publication-review/suite.log`, `test-totals.csv`, and `build/reports/profile/profile-2026-10-31-10-52-06.html`.

The independent runner exited **0** with **all twelve fixtures passing** in its normal workspace output location: nine compiled applications executed with only generated classes, and three source rejections produced no output. The gate probe retained 47 fixtures / 36 syntax rejections / 11 remaining. Evidence: `build/publication-review/probes.log` and `build/review-003/run-20261031-095348-71c51a57/`. Neither suite nor runner was retried or redirected to a different drive to obtain success.

No publication failures occurred in this review. This closes the pending review of the bounded recovery fix, not a guarantee against future persistent denial. The lock owner remains unknown. Validation is Windows/JDK 25 only; native symbolic-link creation and other platforms were not exercised. This was an incremental build with forced tests, not clean regeneration. No sibling-checkout access was needed by the review commands; no runtime dependency or source-import boundary changed.


## Historical README validation notes

Relocated from README.md on 2026-11-01; counts and review-pending statements
are historical. The numbered records above contain subsequent reviews.

The bounded performance follow-up measured this exact command at **142.2 s before (81 tests)** and **89.5 s after (84 tests)** on Windows/JDK 25, with all three test tasks executed and 17 prerequisites up to date in both runs. These are local observations; timings vary with scheduling, JIT and machine load.

The acceptance suite combines source-launch integration with compiled command/helper tests. Repetitive option, report ordering, partial-report and input-error matrices call the real `Command.run` APIs in-process with captured stdout/stderr and explicit fixture paths. Actual source launches remain for all three scripts, copied distributions, source-root mapping, success/error exit categories, reports, corrupt resources and processor isolation; compile/run/JAR execution remains isolated. All 47 exclusion fixtures retain full compilation/no-artifact assertions and now also compare early rejection with direct syntax-admission diagnostics. Literal escaping retains its direct emitter-to-javac round trip, alongside source-level execution regressions. No fixtures were removed or tests disabled. The follow-up adds three JVM tests (81 → 84 total); independent review of that follow-up is pending.
