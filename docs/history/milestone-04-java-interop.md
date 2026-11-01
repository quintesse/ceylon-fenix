# Milestone 04 Java Interop

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 4: explicit local Java dependencies and a first static call

### 4.1 Investigation and specification (2026-10-31)

- [x] Trace legacy mirrors, model loader/mapping rules and actual infrastructure closure; trace current semantic and scalar backend integration points.
- [x] Prove adaptation of real public javac symbols into invocation-owned Ceylon declarations accepted by the existing visitors, beyond the 003 symbol-inspection probe.
- [x] Demonstrate the candidate source through an isolated typed-AST translator and separate JVM for both an explicit class directory and an ordinary JAR, with an explicit runtime dependency.
- [x] Probe hidden dependency discovery, duplicate identities, missing signature types, unsupported primitives/reference signatures and loading-time initialization.
- [x] Write implementation-ready [spec 004](../../specs/004-java-interop.md), including API/CLI contracts, source/dependency policies, real model ownership, frontend use admission, typed backend targets, provenance, small work units and acceptance tests.
- [x] Implement input validation/indexing and public-JDK detached symbol facts.
- [x] Implement real model adaptation, identity bindings and Java-use admission in the checker.
- [x] Integrate external static-call IR/emission and the same explicit roots into generated javac.
- [x] Add CLI options/documentation and execute production regression/acceptance (section 4.3).
- [ ] Obtain separate independent Milestone 4 review.

Chosen proposed boundary: explicitly supplied ordinary JARs/class directories, one unversioned Java classpath group visible through a direct import from the default source module, no user-visible JDK declarations. Initially admit public final top-level nongeneric utility classes extending Object directly, with only admitted public/protected nonconstructor surface: public static exact long/boolean methods, no overloads, reference signatures, bean transformations or throws. Constructors and all other Java class/type/member uses are explicitly rejected. Private implementation details remain outside semantic exposure. This is deliberately narrower than general Java interop; no language redesign, CMR, forked javac, new external library or boxed runtime is required.

Important resolved model facts: legacy `setExtendedType` maps a direct Java Object superclass to the real Ceylon Basic; the existing bootstrap supplies Basic/Object and Integer/Boolean. The probe preserves that relation and Java provenance instead of inventing a Java Object or primitive model. Canonical long/boolean use null `underlyingType` in the legacy mapper; exact JVM owner/name/descriptors are separate identity-bound facts. A fresh standard javac task reads symbols, detached facts survive its closed file manager, and each semantic invocation builds fresh Java and language models.

Input policy is explicit: reject duplicate roots/binary names, source/binary package collisions, invalid classfiles, nonempty manifest Class-Path, multi-release layouts and module descriptors. No ambient launcher-classpath fallback or implicit Java source discovery. Public signature references must resolve within explicit roots or the internal platform boundary; runtime-only body dependencies remain the caller's responsibility. Recognizable legacy Ceylon metadata is rejected, not reinterpreted as plain Java. Named Ceylon/JPMS modules and reusable Ceylon ABI remain separate design work.

### 4.2 Executed experiment evidence and limits

Absolute executable verified Temurin `25.0.4.1+1-LTS` at the previously recorded JDK installation. Existing wrapper configuration remains Gradle 9.2.1. Fenix baseline is `c564a5b`; legacy HEAD was read-only verified as `060c4faecbcf0f334565832354683b4bb1d31e2c`.

Executed from Fenix:

```powershell
pwsh -NoProfile -File specs/experiments/004-java-interop/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Final runner **exit 0**. Durable sources and detailed observations: [004 experiment README](../../specs/experiments/004-java-interop/README.md). Final generated artifacts/native logs: `build/experiments/004-java-interop/run-20261031-102639-89a6e87e/`.

- Four actual semantic/adaptation/emission/runtime cases passed: candidate and extended scalar source × directory and JAR. The existing checker/visitors analyze the actual Ceylon AST; a deliberately small experiment translator emits from its resolved declaration identities. Candidate output is **42** for both roots. Extended output is **42, true, true, 42, 12, 3**, proving aliases, Boolean/mixed/zero-argument signatures and nested left-to-right single evaluation. Javap confirms `invokestatic demo/Numbers.twice:(J)J`; dependencies are not copied into application output.
- Separate launches omitting dependencies fail with `NoClassDefFoundError: demo/Numbers`. The production checker still exits 1 for the same source with the JAR only on its launcher classpath: no production binary loader appeared implicitly.
- Throwing initializer did not execute during Java-symbol reading or checking a call; repeated checks use distinct Java declaration identities. Wrong primitive argument and named arguments receive the real existing semantic diagnostics. Java lang imports remain unavailable to Ceylon source.
- Explicit-empty reader classpath defeats ambient fixture visibility. A raw javac control **does follow manifest Class-Path**; the chosen pre-index rejection prevents expansion. Explicit empty sourcepath prevents source-only dependency discovery. Duplicate canonical roots and duplicate directory/JAR binaries are rejected. Missing referenced return class appears as an ERROR mirror and unavailable element. Java String signature, future major 70, malformed header, MR marker and module-info presence are rejected by the small demonstrator.
- Unguarded model observations expose necessary production work: a Java class in a parameter type and a Java static callable reference currently pass the experiment, while construction gets a misleading no-default-constructor error from an intentionally absent constructor model. Spec 004 therefore requires an identity-aware Java-use admission barrier before later semantic phases; these forms are not claimed as supported.
- A separate inspection at that proposed barrier, after the real declaration/import visitors, resolves an aliased Java owner through actual scope/identity lookup and distinguishes one direct-call qualifier from constructor/type/callable references using AST parents. The basic gate mechanism is demonstrated; exhaustive admission and shadowing coverage remain implementation work.

An initial boundary run failed because the JDK classfile parser rejected major 70 before the probe's expected custom version diagnostic. The probe now validates the header first. Earlier successful runs and the initial failure are recorded in the experiment README; the final complete run includes preserved native logs, bytecode checks and early-gate identity inspection. No failing production test was suppressed.

Only PLAN, spec 004 and isolated experiment sources/instructions changed. Generated files stay under ignored build output. No production or build configuration changes, new legacy imports, commits, other chats or legacy-checkout writes. The experiments use only standard JDK and existing Fenix libraries and do not read the sibling checkout at execution time. The existing 94-test suite and twelve publication probes were **not rerun** for this documentation/experiment task; their section 3.12 results remain historical implementation validation, not independent closure. Full input-policy coverage, early-use gate, CLI/public API/backend integration, failure cleanup, other platforms and OS-enforced isolation remain proposed acceptance work.

### 4.3 Production implementation and acceptance (2026-10-31)

**Implemented and validated; independent Milestone 4 review pending.** The bounded spec 004 contract now works through the production API, CLI, scalar lowering/emitter and separate runtime launches. No semantics, dependency-policy or milestone-scope expansion was needed. No source was copied from the legacy checkout, no new dependency/subproject was added, and IMPORTS remains unchanged. All changes are within Fenix; no commit, other chat, message or delegation was created.

Implementation increments:

1. `org.eclipse.ceylon.fenix.interop` adds immutable dependency inputs/targets, structured DEPENDENCY input errors, canonical indexing and content fingerprints, whole-root format/metadata checks and a closeable public-JDK symbol reader. Directory and JAR handles/streams close before detached facts leave the reader. Raw field/method/nested-type facts prevent javac's hidden synthetic members from escaping whole-owner policy. Version checks are capped at release 25. Manifest expansion, MR layouts, module descriptors, reserved packages, duplicates/overlaps/conflicts and recognizable Ceylon metadata are rejected before a symbol task.
2. Explicit import requests select complete owners before bootstrap or model installation. Fresh eager Java Class/Function/Value models register with real modules/packages/ExternalUnits, preserving Java provenance, exact primitive types, the verified Object-to-Basic mapping and declaration-identity bindings. Imports run once after declarations, followed by the identity/parent-aware use gate before later semantic phases. A successful analysis validates resolved call/owner identity again. Source-only APIs and broader ordinary Ceylon checking remain available; bootstrap and semantic graphs are never cached/shared.
3. Scalar lowering admits only bound direct qualified static calls, carrying immutable typed physical targets in a dedicated IR operation. Emission uses the real binary owner/name and preserves argument order/single evaluation, scalar arithmetic and Boolean short circuiting. Generated javac receives the same canonical roots after fingerprint recheck; source/module/processor paths are empty and processors disabled. OutputPublication and its existing tests/assertions are unchanged. Application output contains no dependency classes.
4. Checker/compiler CLIs share repeatable one-path `--java-dependency` validation and structured input diagnostics; existing 0/1/2/3 classifications remain. Parser behavior is unchanged. README contains verified source-launch commands; staging still contains exactly five JARs.

Environment: absolute executable verified Temurin **25.0.4.1+1-LTS**, session-local JAVA_HOME `C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang`; Gradle **9.2.1**, dependency pins unchanged. No global configuration was changed.

Executed acceptance commands from Fenix:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
.\gradlew.bat :typechecker:test --tests '*JavaMetadataTest' :jvm:test --tests '*publicationRetryPublishesCompleteArtifactsWithoutRecompiling' --tests '*JavaInteropCompilerTest' :cli:test --tests '*JavaDependencyCommandTest' --parallel --max-workers=3 --offline --console=plain
.\gradlew.bat clean check :cli:prepareCompiler --parallel --max-workers=3 --offline --console=plain
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The existing verify-jvm runner passed clean offline generation, all then-current **154 tests**, scalar class-directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base inspection and sharing-denied source input. It reported **4m 43s**, 24 executed Gradle tasks. Evidence: `build/acceptance-jvm/20261031-102626-f90d466d/`.

A supplementary malformed generic Signature probe then exposed a real input-classification defect: raw indexing accepted `?`, and javac lookup led to a missing-symbol exit 1. Indexing now explicitly decodes class/method/field/record signatures and the other declaration attributes used by reading/admission; the new regression covers all three signature positions. The actual production CLI now reports `Invalid classfile ... Unexpected character ?` at the root/entry and exits **2**. Evidence: `build/interop-invalid-signature/` and `build/interop-implementation/invalid-signature-cli.log`. This is format validation, not a JVM bytecode-verifier claim.

An intermediate clean parallel run with a broad new java.io.tmpdir setting failed **one unchanged publication integration assertion**: expected two move attempts, observed three after an additional native workspace access denial. Publication itself succeeded. The broad setting was removed; existing test locations/assertions and publication logic were preserved. Only new interop tests use invocation-local JUnit factories under each subproject's `build/tmp/java-interop-tests`. Evidence of the failed run is retained in `build/interop-implementation/workspace-temp-failed.log`; it is not reported as successful acceptance. The focused rerun passed **10 tests**, zero failures/skips, in **31s**, before the final clean run. This Milestone 4 validation does not reopen or replace the passed independent publication-fix review in section 3.13.

**Final clean offline result: 155 tests passed, zero failures/errors/skips**: **93 frontend, 33 JVM, 29 CLI** (all historical 94 tests plus 61 new cases, including dynamic whole-surface exclusions). Gradle reported **2m 19s**, with **24 tasks executed**. Evidence: `build/interop-implementation/final-clean.log`, `test-totals.csv`, `final-focused.log`, and the three subproject test reports. No tests/fixtures were disabled, assertions weakened, or production compilation retried to mask errors. Additional full runs were justified by the signature correction and the failed environmental test change.

**Final production interop runner: exit 0, 37 processes passed.** Evidence: `build/acceptance-java-interop/20261031-103539-08311779/` and `build/interop-implementation/final-production-acceptance.log`. It runs copied five-JAR distributions/scripts from a directory with spaces and fresh homes, compiles ordinary Java fixtures with javac, then checks/compiles the actual Ceylon candidate and alias/Boolean/order program through production APIs. Both directory and ordinary JAR candidates print **42**; extended output is **42, true, true, 42, 12, 3**. Separate launches omit the runtime dependency and fail with `NoClassDefFoundError: demo/Numbers`; application JAR launches with explicit classpaths print 42. Javap confirms `invokestatic demo/Numbers.twice:(J)J`, with no bundled dependency classes. Launcher-only/absent roots fail, parser remains syntax-only, source-only dependencies remain undiscovered, processors on both launcher/dependency paths never execute, manifest expansion is rejected even with linked roots explicit, and locked-JAR/reparse inputs exit 2. Post-run JAR moves succeed.

The exact README Numbers-only commands were also executed with `build/java-example`: directory and JAR typecheck/compile succeed, each separate application prints **42**, exit 0. Evidence: `build/interop-implementation/readme-example.log`.

Focused API coverage additionally includes mixed/zero-argument Boolean signatures, nested calls, discarded results, min/max and long overflow, mutable counter/short-circuit evaluation, class aliases, same-named source/Java targets, split packages and reversed root/source order; real target/type/container identities and invocation isolation; the excluded owner/member/signature/name/use families, including unsupported unused imports, missing references through the accessible signature closure, metadata without annotation classes (visible/invisible/member/parameter/type-use/package), corruption/versions/module/MR/duplicates/conflicts/reserved packages; changed roots before javac and no publication on failure; runtime-only missing helpers and throwing initialization. Existing scalar/ordinary source semantics, entry/output races, bounded publication recovery/cleanup and retained-internal-javac staging regressions remain green.

Limits: only the exact utility-owner/long/boolean/direct-call surface is admitted. No general Java/JDK types, constructors, instance/field/property use, overloads/generics/reference conversions, JPMS/named Ceylon modules or reusable Ceylon binaries. Private bytecode/resource dependencies are not a statically closed runtime graph. Metadata rejection recognizes the specified raw namespaces and cannot identify stripped/obfuscated provenance. Inputs must remain unchanged; fingerprints do not promise atomic external-writer isolation. Windows/JDK 25 is validated; other platforms/newer hosts, concurrency and OS-enforced network denial remain unestablished. Copied-distribution runs and source inspection require no sibling checkout or Ceylon installation/repository. Independent Milestone 4 review remains pending; publication fix c564a5b has separately passed independent review (section 3.13).

### 4.4 Milestone 4 review corrections: generated names and binary collision (2026-10-31)

**Both findings fixed and implementation-validated; independent review of the fixes remains pending.** The independent review's reported baseline was 155 passing tests, without these cases. Historical implementation and publication-review evidence above is preserved. Publication behavior and its existing assertions were not changed or re-reviewed here.

1. Generated Java bindings used `bN`, so an Integer local/parameter could shadow the first package segment in a physical external call such as `b1.Numbers.twice(b1)`. ScalarLowering now assigns `$bN` to source-function, local and parameter bindings. Java permits `$` in these internal identifiers; the admitted dependency package policy requires lowercase-starting ordinary identifiers, so the generated names cannot shadow an admitted package segment. Physical external owner/member names and Java admission remain unchanged.
2. Compilation now calls `PreparedJavaDependencies.rejectBinaryCollision(MAIN_CLASS)` immediately after complete dependency preparation, before original-syntax admission, semantic analysis, emission, staging or publication. This checks every indexed class, including unimported helpers, for exactly `org.eclipse.ceylon.fenix.generated.Program`. It throws DependencyInputException with an ERROR/DEPENDENCY diagnostic whose message names the binary and whose source label identifies the canonical artifact and class entry. CompileCommand's existing handler returns exit 2 with empty stdout. No package prefix is reserved: a utility Numbers in the same generated package still compiles/runs, and standalone typechecking still admits otherwise supported Java owners, including Program.

Durable regressions extend the existing JavaInteropCompilerTest (four cases) and JavaDependencyCommandTest (one case). Local and parameter calls through `b1`/`b2` dependencies compile and execute as 42 using both class directories and ordinary JARs. Direct Program imports and demo.Numbers calls whose Java body uses Program reject for both formats, with structured diagnostics, no output/staging, and guards proving that emission/publication are not reached. A same-package Numbers control remains executable in both formats. Tests generate fixtures under the existing build-local temporary directories and do not depend on disposable build/review-m4 files.

Executed from the Fenix root, with the absolute Java executable verified as Temurin **25.0.4.1+1-LTS**, Gradle **9.2.1**, unchanged dependencies:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat :jvm:test --tests '*generatedLocalBindingsDoNotShadowJavaPackages' --tests '*generatedParameterBindingsDoNotShadowJavaPackages' --tests '*generatedApplicationBinaryCollisionRejectsDirectAndHiddenDependencies' --tests '*otherBinaryNamesInGeneratedPackageRemainSupported' :cli:test --tests '*generatedBinaryCollisionIsInputErrorForDirectAndHiddenDirectoryAndJarInputs' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

Before the production fix, the four selected JVM regressions reproduced **three failures** (local shadowing, parameter shadowing, missing binary-collision preflight); the same-package control passed. Evidence: `build/m4-review-fixes/before.log`. After the fix, the five focused JVM/CLI tests passed, zero failures/skips, Gradle **25s**; `build/m4-review-fixes/focused.log`.

The unmodified verify-jvm runner executed `.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain` once after focused success: **160 tests passed, zero failures/errors/skips** (**93 frontend, 37 JVM, 30 CLI**), **4m 55s**, **24 Gradle tasks executed**. It also passed real scalar source-launch compilation and class-directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base dependency inspection and locked-source exit 2. Evidence: `build/m4-review-fixes/full-offline-jvm.log`, `test-totals.csv`, and `build/acceptance-jvm/20261031-110117-29047072/`. All original 155 tests remain; five new durable cases account for the increase.

The expanded copied-five-JAR production interop runner passed **59 processes**, exit 0. Both local and parameter regressions print **42** for directories and JARs. Four direct/hidden generated-binary collision commands return **2**, print canonical artifact/entry diagnostics identifying `org.eclipse.ceylon.fenix.generated.Program`, produce no success summary/output/staging, and release JAR handles. All earlier candidate, Boolean/alias/order, explicit runtime linkage, processor/source/manifest/locked/reparse controls remain passing. Evidence: `build/acceptance-java-interop/20261031-110429-034718b7/` and `build/m4-review-fixes/production-interop-final.log`.

The first expanded acceptance runner stopped on its own JAR path assertion: it compared a mixed-slash supplied path against the correctly canonicalized path in an exit-2 diagnostic. Its expectation now uses Resolve-Path, preserving the exact artifact assertion. Failed harness evidence remains in `build/m4-review-fixes/production-interop.log` and `build/acceptance-java-interop/20261031-110226-a1e4ae60/`. Production code did not change between the two runner executions; no compiler retries, test disabling or assertion weakening concealed a compilation failure. The full suite was not rerun after this harness-only correction.

Remaining limits are unchanged: the generated-name isolation proof relies on the admitted package naming subset; the binary reservation checks only explicit compile-time dependency roots and the one currently emitted application binary. This is not bytecode-body/transitive runtime link analysis, validation of additional runtime-only roots, or a reusable ABI guarantee. Other platforms/newer JDK hosts, concurrency and OS-enforced network denial remain unestablished. No new library, legacy import, commit, delegation or publication-policy change was introduced. Independent Milestone 4 review stays pending; the separately passed publication-fix review remains recorded in section 3.13.

### 4.5 Milestone 4 follow-up: dependency type capture in generated Java (2026-10-31)

**Implemented; validation recorded below; independent review pending.** The independent baseline passed 160 tests and 59 acceptance processes but missed same-package `String`, `AssertionError`, `java`, and external-package-prefix helper types. Four durable regressions first reproduced four failures: the `String` case compiled but failed Java launch, and the other three failed generated javac. Evidence: `build/review-m4-followup-before-durable.log`. Tests generate their own directory/JAR fixtures and do not use `build/review-m4-followup`.

Chosen solution: keep canonical physical type references and the single generated `Program`, qualify the main parameter and non-void epilogue with `java.lang`, and give generated javac a narrowly filtered classpath symbol view. JavaEmitter records every platform/external type reference, including String locals/results, System printing and the large-concatenation StringBuilder fallback. GeneratedJavaFileManager hides (only from CLASS_PATH listing and direct class lookup) a type in the generated package matching a reference's first package component, and types whose binary names equal any canonical package prefix. Thus `generated.java` cannot capture `java.lang.System`, and `generated.demo` cannot capture `demo.Numbers`. The standard manager still owns the unchanged canonical roots and closes all resources.

The alternatives were presented before implementation: per-owner Java bridge units with explicit imports would add emitted binaries, mapping and collision reservations; explicit imports alone cannot distinguish multiple external owners with the same simple name. The filtered view keeps one application binary without changing dependency admission or publication. Package segments start lowercase and admitted owners uppercase, so no admitted owner can be hidden by this rule. Arbitrary unimported helpers remain permitted, fully indexed, validated and fingerprinted, and available to runtime bytecode; a regression calls a hidden-from-javac helper from a dependency method body. No generated-package ban, dependency rejection, new dependency/subproject, runtime adapter or publication change was introduced. The `$bN` binding fix and exact `Program` preflight remain in place with their existing regressions.

Five new durable JavaInteropCompilerTest cases compile/run directory and ordinary-JAR dependencies. Four cover the reported platform/external-prefix cases with output 42. The fifth combines `java`/`org`/external-prefix and platform simple-name helpers, three distinct physical `Numbers` owners (including one in the generated package), String results and the StringBuilder fallback. Its output is three lines of 42. The production acceptance runner also covers all four reported cases in both formats, while retaining every prior case.

Commands run from Fenix with verified Temurin **25.0.4.1+1-LTS**, Gradle **9.2.1**, unchanged dependency pins:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat :jvm:test --tests '*dependencyStringCannotChangeMainSignature' --tests '*dependencyAssertionErrorCannotChangeEpilogue' --tests '*dependencyJavaCannotCapturePlatformPackage' --tests '*dependencyTypeCannotCaptureExternalPackage' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*JavaInteropCompilerTest' :cli:test --tests '*JavaDependencyCommandTest' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The four-test command was run before the fix and failed all four cases as described above. The focused JVM/CLI selection passed after implementation (`build/review-m4-followup-focused-initial.log`, **1m 6s**). After adding the combined owner/string/fallback regression and the dependency-bytecode helper control, the final focused selection passed (**14 JVM + 2 CLI tests**, CLI task up to date from the initial run), **1m 1s**; evidence: `build/review-m4-followup-focused.log`.

The unchanged verify-jvm runner then performed one clean offline `clean check :cli:prepareCompiler --offline --console=plain`: **165 tests passed, zero failures/errors/skips**, **93 frontend / 42 JVM / 30 CLI**, **5m 23s**, **24 tasks executed**. All original 160 cases remain. Scalar directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base inspection and locked-source input checks passed. Evidence: `build/review-m4-followup-full-offline.log`, `build/review-m4-followup-test-totals.csv`, and `build/acceptance-jvm/20261031-112549-602c45dc/`.

The production copied-five-JAR interop runner passed **83 processes**, exit **0**, including all previous 59 processes and 24 new fixture/compile/runtime processes. Each of String, AssertionError, java and external-prefix demo compiles and prints **42** for both directory and JAR inputs. Existing local/parameter bindings, direct/hidden exact-Program rejection, explicit runtime linkage, processors, source isolation, manifest, locked/reparse and handle-release checks remain green. New fixture JAR moves also succeed. Evidence: `build/review-m4-followup-production-interop.log` and `build/acceptance-java-interop/20261031-112625-f62d4e95/`. No tests or assertions were weakened/disabled, no compilation was retried to conceal a failure, and publication implementation/behavior was not modified. The pre-fix failures remain recorded separately; after the final focused success, the full suite and production runner each ran once successfully. Source/build inputs contain no sibling-checkout dependency; copied-distribution execution requires no Ceylon installation or repository. OS-enforced file/network isolation was not exercised.

Limits: this isolation proof depends on the existing admitted naming subset and the closed emitter recording every type reference. Broader owner/package naming, general Java signature closure and additional generated binaries require revisiting it. Existing runtime graph, ABI, platform/concurrency and isolation limits remain unchanged. Independent Milestone 4 review remains pending; publication fix c564a5b retains its separately passed review.

### 4.6 Milestone 4 final review finding: package-prefix helpers in symbol reading (2026-10-31)

**Implemented; independent review remains pending.** The independent baseline of 165 tests and 83 production acceptance processes missed a default-package `demo` class beside `demo.Numbers`, and `alpha.demo` beside `alpha.demo.Numbers`. Both are permitted unimported helpers. Two new durable JVM regressions first failed at typechecking with the reported missing-owner diagnostic (`build/review-m4-prefix-before.log`). The separate signature-closure control passed before the correction (`build/review-m4-prefix-signature-before.log`); no pre-fix closure failure is claimed.

JavaSymbolReader now obtains the exact package with public Elements.getPackageElement, enumerates its real TypeElement members and matches Elements.getBinaryName against the explicitly indexed owner. This avoids interpreting the indexed binary spelling as a Java source qualified name through Elements.getTypeElement. The signature closure uses its already resolved DECLARED mirror and binary name, without re-resolving the qualified spelling; ERROR mirrors and explicit index membership for unnamed-module references still reject genuinely missing classes. Platform Object validation, explicit-root paths, detached facts and try-with-resources remain in place. No helper is hidden from this reader, rejected or modeled artificially. The previous generated-javac filtering is retained for its separate emission responsibility, along with `$bN` bindings and the exact Program collision preflight. Publication implementation and assertions are unchanged.

The new JVM tests separately compile each Java class, assemble the binary root, and place the Ceylon source in `app`. Both prefix depths are checked and compiled against directories and ordinary JARs, then executed in separate JVMs printing 42. Numbers.answer() invokes the helper reflectively from dependency bytecode, proving runtime availability despite Java source's class/package naming restriction. A new reader test distinguishes an existing unsupported reference signature from an actually removed signature class in both root formats and checks released JAR handles. Fixtures are generated by the tests, with no input from `build/review-m4-final`.

Commands run from Fenix (Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, unchanged dependency pins):

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*defaultPackageHelperCannotObstructOwnerPackage' --tests '*nestedPackageHelperCannotObstructOwnerPackage' :typechecker:test --tests '*signatureReferencesWithObstructedPackagesRemainRealTypes' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*signatureReferencesWithObstructedPackagesRemainRealTypes' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*JavaInteropCompilerTest' :typechecker:test --tests '*JavaInputsTest' :cli:test --tests '*JavaDependencyCommandTest' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1
pwsh -NoProfile -File scripts/verify-java-interop.ps1
```

The first command was run before the fix and stopped after the two failing JVM tests; the separate second command passed its one signature control. After the correction, the focused selection passed **25 tests, zero failures/errors/skips** (**16 JVM / 7 reader-input / 2 CLI**), **1m 26s**, including all earlier shadowing and exact-Program cases. Evidence: `build/review-m4-prefix-focused.log`.

The unchanged verify-jvm runner passed one clean offline `clean check :cli:prepareCompiler --offline --console=plain`: **168 tests, zero failures/errors/skips** (**94 frontend / 44 JVM / 30 CLI**), **5m 28s**, all **24 tasks executed**. The original 165 tests remain, plus the three new durable tests. Scalar directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base dependency inspection and locked-source input checks passed. Evidence: `build/review-m4-prefix-full-offline.log`, `build/review-m4-prefix-test-totals.csv`, and `build/acceptance-jvm/20261031-114801-3542e618/`.

The expanded production interop runner passed **115 processes**, exit **0**, using the copied five-JAR distribution and fresh homes. This retains all previous 83 processes and adds 32 fixture/check/compile/runtime/missing-signature processes. For each prefix depth and dependency format, checking and compilation succeed and a separate JVM prints **42** by invoking the unimported helper. Actually absent signature types still produce `missing referenced class demo.Value` / `alpha.demo.Value` in `api.Missing.answer`, with checker/compiler exit **1** and no application output. Both successful and missing-reference JARs are movable afterward. Earlier generated binding/type-capture cases, direct/hidden exact-Program collision, runtime linkage, processors/source/manifest isolation and locked/reparse controls remain passing. Evidence: `build/review-m4-prefix-production-interop.log` and `build/acceptance-java-interop/20261031-114816-cae1f6ff/`.

After the focused success, the full offline runner and production interop runner each passed on one execution. No tests/assertions were weakened or disabled, no production compilation was retried to conceal a failure, and publication behavior was not modified. No new dependency, legacy import, agent delegation or commit was introduced. Test inputs and copied-distribution execution require neither the sibling legacy checkout nor a Ceylon installation/repository; no OS-enforced filesystem/network denial was exercised.

Limits: package-member lookup addresses indexed top-level owners under the existing bounded admission contract; it does not add general Java name resolution, Java source coexistence, richer signatures, nested owner support or a static runtime dependency closure. The reflection used by test dependency bodies is ordinary runtime fixture behavior, not compiler classloading. Existing platform, concurrency, ABI and OS-enforced isolation limits remain. Independent Milestone 4 review stays pending; the separately passed publication review is preserved.

### 4.7 Independent Milestone 4 review closure (2026-10-31)

**Passed; Milestone 4 closed for the bounded spec 004 contract.** Independent review confirmed all reported generated-name, generated-binary, type-capture and package-prefix lookup issues resolved, with no further findings. Historical implementation and correction records above retain their status at the time of each handoff.

Executed on Windows/JDK 25 from the project root:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat check :cli:prepareCompiler --rerun-tasks --parallel --max-workers=3 --offline --console=plain
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

Forced offline regeneration/build passed **168 tests**, zero failures/errors/skips, with all **20 actionable tasks executed** in **3m 35s**. The copied-distribution production acceptance runner passed **115 processes**. Logs: `build/review-m4-prefix-review-tests.log`, `build/review-m4-prefix-review-interop.log`; acceptance evidence: `build/acceptance-java-interop/20261031-122035-20a62ba7/`.

A supplementary owner-lookup/helper-isolation probe compiled and printed 42 with an unused helper whose superclass was absent and a constructor parameter type hidden from generated javac. No production changes were made during review. Broader Java interop, other platforms/newer hosts, concurrency, reusable ABI and OS-enforced network isolation remain outside the verified scope. Publication review remains separately recorded in section 3.13.


## Historical README validation notes

Relocated from README.md on 2026-11-01; counts and review-pending statements
are historical. The numbered records above contain subsequent reviews.

Initial Milestone 4 implementation validation (2026-10-31): **155 tests passed** (93 frontend, 33 JVM, 29 CLI), zero failures/errors/skips, after clean offline regeneration. The production interop runner passed **37 processes** from copied distributions; both dependency formats and the Numbers-only commands above print `42`. Exact commands, earlier unsuccessful validation attempts, evidence paths and review status are recorded in PLAN section 4.3 and the spec 004 implementation record. No additional legacy source was copied; IMPORTS is unchanged.

The Milestone 4 review corrections now pass **160 tests** (zero failures/errors/skips) and **59 copied-distribution production acceptance processes**. Generated bindings avoid Java package shadowing, and compilation rejects the exact generated Program binary from all explicit dependency entries, including hidden helpers. The original 155-test evidence above remains historical. See PLAN section 4.4 and the spec 004 review-fix record for exact commands and evidence; subsequent corrections and independent review closure are recorded in PLAN sections 4.5–4.7 (168 tests and 115 acceptance processes passed).
