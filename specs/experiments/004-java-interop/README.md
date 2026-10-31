# Milestone 4 Java interop investigation

This is **experimentally demonstrated feasibility, not production Java interop**. See [spec 004](../../004-java-interop.md) for the proposed implementation contract. All maintained changes are specification/experiment/plan files. No loader, semantic pipeline, compiler, CLI or build configuration was changed. No commit or other chat was created. The publication fix's independent review was not performed.

Environment observed on 2026-10-31: Windows, Temurin `25.0.4.1+1-LTS`, selected using the absolute JDK path below. Existing wrapper configuration pins Gradle 9.2.1; Gradle and its tests were not rerun for this probe-only change. `git log -1` identifies Fenix baseline `c564a5b`. Read-only `git -C ../ceylon-eclipse rev-parse HEAD` confirms the legacy reference `060c4faecbcf0f334565832354683b4bb1d31e2c`.

## Reproduction

From the Fenix root, with current Fenix libraries already staged in `cli/build/parser/lib`:

```powershell
pwsh -NoProfile -File specs/experiments/004-java-interop/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

If staging is absent, first select that `JAVA_HOME` and run the existing `.\gradlew.bat :cli:prepareCompiler --offline --console=plain`. This prerequisite command was not needed in this investigation. All execution uses standard JDK tools/APIs and existing staged Fenix JARs. No probe reads the legacy checkout, downloads dependencies or modifies production files. Generated artifacts and logs go to a fresh `build/experiments/004-java-interop/run-<time>-<id>/`; the script neither removes nor overwrites earlier run directories. No generated output belongs in source control.

The runner compiles Java fixtures with `javac --release 25 -proc:none`, packages the same class tree using ordinary `jar`, compiles three experimental helper sources, and runs the probes. Four model/emission invocations cover two source programs × two dependency formats. Each application runs in a separate JVM with only the generated application directory and the explicit Java dependency; a second launch deliberately omits the dependency. The final real production `typecheck.java` launch is expected to exit **1** despite the dependency being on its launcher classpath. The runner exits **0** only if its assertions hold.

Latest complete recorded run: `build/experiments/004-java-interop/run-20261031-102639-89a6e87e/` (exit 0). It includes explicit native-process logs in addition to `transcript.txt`:

- `jdk.log`, `fixture-javac.log`, `probe-javac.log`, `jar.log`, `boundary.log`.
- `{directory,jar}-{program,scalars}-model.log`: real semantic results, exact bound physical targets and out-of-boundary observations.
- Matching `-runtime.log`, `-missing-runtime.log`, `-javap.log`: application output, omitted-dependency failure and physical `invokestatic` evidence.
- `production-launcher-only.log`: current CLI's missing-package/type errors.
- Fixture classes/JAR, generated `ProbeApplication.java` and class files, and negative boundary fixtures.

## Durable sources and what they do

| Source | Role / limit |
| --- | --- |
| `fixtures/demo/Numbers.java` | Exact candidate public static `long twice(long)` dependency. |
| `fixtures/demo/Logic.java` | Boolean argument/result, long-to-Boolean, mixed `boolean,long,long` signatures. |
| `fixtures/demo/Order.java` | Private counter with `next()` and `pair(long,long)` makes evaluation count/order observable. |
| `fixtures/demo/Bomb.java` | Throwing initializer must not run during binary reading or Ceylon checking. Its call is checked but never executed. |
| `program.ceylon` | Exact candidate Ceylon program; no handwritten equivalent replaces it. |
| `scalars.ceylon` | Class import alias, Boolean calls, mixed signatures and nested order-sensitive calls. |
| `SemanticBridge.java` | Only package-access bridge to the existing `CeylonTypechecker.check(..., beforeAnalysis)` seam and real LanguageBootstrap. An additional inspection path runs the real declaration/import visitors and stops before type/expression visitors to test the proposed gate position; it never runs phases twice. It lives in the semantic package solely for that access and does not copy/shadow/replace any production class. |
| `ModelProbe.java` | Uses public JavacTask/Elements/Types over one explicit fixture root, detaches class/method facts while the file manager is open, closes it, constructs genuine Ceylon Class/Function/Value models in a fresh imported module before normal analysis, and invokes the existing checker/visitors. Asserts Java provenance, Basic/Object supertype relation and declaration identity isolation. A tiny AST translator handles only print, scalar literals and direct nested external calls from the actual checked trees. It is intentionally not a ScalarLowering/JavaEmitter implementation. |
| `BoundaryProbe.java` | Small index/policy demonstration: duplicates, headers, manifest expansion/rejection, source discovery, missing signature class and restricted signature rejection. Generates auxiliary fixture sources under build via public JavaCompiler. It does not implement all policies in spec 004. |
| `run.ps1` | Standard-tool build, independent runtime launches, exact output checks, missing-runtime checks, javap descriptor checks, no-bundled-class check and current production boundary check. |

No legacy source text/implementation fragments were copied into this experiment. The existing Fenix imported model/analyzers/bootstrap are reused through their local JARs. New mapping code follows the inspected rules in legacy `model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java` (`addMethod`, `setMethodOrValueFlags`, `setParameters`, `setExtendedType`, `applyTypeMapping`, `getUnderlyingType`) and the provenance contracts in `loader/model/{LazyClass,JavaMethod,JavaParameterValue}.java`, at the pinned revision. Full closure/provenance rules for future copying are in spec 004 and IMPORTS.md. The experiment's eager class implements the existing LazyElement marker honestly as loaded/nonlocal/non-Ceylon; it is not a fake implementation of the large legacy loader.

## Observed results

| Probe | Observation | Boundary of the evidence |
| --- | --- | --- |
| Real adaptation, directory and JAR | Full existing semantic pipeline succeeds for candidate and scalar programs. Class container is the actual Java owner; method references resolve by identity to adapted declarations. | Does not make the current public checker overload or CLI dependency option exist. |
| Candidate runtime | Both formats print `42`, exit 0. Javap shows `invokestatic demo/Numbers.twice:(J)J`. | Emission is the probe's deliberately small typed-AST translator, not the production backend. |
| Extended scalar runtime | Both print `42`, `true`, `true`, `42`, `12`, `3`, each on its own line. | Alias, exact `(Z)Z`, `(J)Z`, `(ZJJ)J`, zero-arg `()J` and `(JJ)J` signatures; two nested next calls occur left to right once. Not exhaustive operator/control-flow testing. |
| Runtime dependency omitted | All four launches fail nonzero with `NoClassDefFoundError: demo/Numbers`. | JVM behavior, not a new Fenix runtime diagnostic/loader. |
| Output inventory | Each application directory has only one generated class, ProbeApplication; dependency classes are not copied. | No production artifact/publication path is exercised. |
| Primitive types | Integer/Boolean declarations come from each real fresh bootstrap. Long/Boolean underlyingType remains null, as in the legacy mapper; JVM descriptors remain separate physical facts. | No int narrowing, boxed conversion, String mapping, void or overload support. |
| Supertype closure | Reader verifies direct superclass equals platform java.base Object; model extends actual Basic and is a subtype of actual Object. | No Java Object surrogate or JDK Ceylon package is built. No arbitrary inheritance/interface closure. |
| Fresh invocations and Bomb | A second real check receives distinct Java declaration objects and succeeds with a Bomb call; its throwing initializer does not execute. | Only no-initialization during inspected paths is demonstrated; no concurrency claim. |
| Wrong argument | Existing semantic code 2100: true is not assignable to Integer, at the actual argument location. | No invented semantic check substitutes for the frontend. |
| Named Java arguments | Existing visitor reports `named invocations of Java methods not supported`. | Parameter names do not make named invocation supported. |
| Proposed early-gate position | After real declaration/import visitors, scope lookup resolves an imported alias to the actual Java owner identity. AST parents distinguish exactly 1 direct-call qualifier among 4 owner references (also constructor, parameter type and callable reference). | Establishes a feasible gate mechanism before later analysis, not a complete production admission pass or exhaustive shadowing coverage. |
| JDK user import | `import java.lang { Object }` fails; no such Ceylon package was exposed. | Javac's internal platform visibility is separate. |
| Empty explicit reader classpath, fixture on launcher classpath | `demo.Numbers` absent from Elements lookup. | No ambient fallback for the configured reader. |
| Current production CLI, fixture only on launcher classpath | Exit 1, package demo and type Numbers missing. | Confirms production interop remains unimplemented. |
| Canonical duplicate root | Rejected, including the same root through `.`. | Does not test Windows hardlinks/reparse points or every input-policy edge. |
| Same binaries in directory and JAR supplied together | Rejected as duplicate binary name with both roots. | No first-wins selection. |
| Manifest Class-Path control | Standard javac discovers hidden.Helper from hidden.jar linked by a supplied JAR's manifest. | Setting CLASS_PATH alone does **not** isolate roots. |
| Manifest policy demonstration | Pre-index rejection of nonempty Class-Path prevents that reader task. | Spec chooses rejection, not a custom file manager or manifest-ignore claim. |
| Source-only class on classpath root | Not visible when SOURCE_PATH is explicitly empty; no class is generated. | `-implicit:none` is retained but is not treated as sufficient isolation alone. |
| Missing referenced class | `broken.Uses.missing()` returns absent.Gone; javac exposes kind ERROR and explicit lookup of absent.Gone is null. | Shows how to diagnose a missing public signature. No full runtime-body closure/linker. |
| Unsupported Java String signature | Adapter rejects DECLARED instead of mapping it to a fake scalar/Anything. | Whole production owner policy and source-located diagnostics still need implementation. |
| Future major 70, truncated header | Explicit rejection before model adaptation. | Not exhaustive malformed-classfile verification. |
| MR marker, module-info entry | Explicit rejection by the demonstrator. | The module-info rejection fixture is deliberately empty: policy rejects entry presence before attempting to decode it. No JPMS/MR support. |
| File-manager lifetime | All managers/streams close structurally; a subsequent write-lock probe on the ordinary JAR succeeds. | Not forensic proof of absence of every OS handle or all failure cleanup paths. |

### Unsuccessful/unsafe approaches recorded

The first boundary runner (`run-20261031-101104-9b2717cb`) failed its expected-message assertion for future classfile 70: the JDK Class-File parser rejected it **before** the demonstrator's later version check, with `Unsupported class file version: 70`. This was a probe error, not a successful run. The corrected probe validates magic/major/minor header bytes first, then invokes the parser. The subsequent full run `run-20261031-101119-a8c44dcd` passed; `run-20261031-101454-c7e038cf` added the out-of-boundary observations and passed, and `run-20261031-102233-e199f03d` added explicit native logs and javap assertions and passed. The final run additionally demonstrates the early-gate scope/identity mechanism. Early PowerShell transcripts did not preserve all native output in this environment; the final runner saves each native log explicitly.

The more important semantic limitation is reproducible in every final ModelProbe run:

```ceylon
import demo { Numbers }
void consume(Numbers? n) {} // unguarded experiment: semantic success
shared void run() {}
```

Likewise `value f=Numbers.twice;` succeeds in the unguarded model. `value n=Numbers();` fails with “does not have a default constructor” because the experiment does not populate constructor models, even though javac generated a real public default constructor. These are **observations outside the admitted subset**, not permission to expose incomplete Java class semantics. They establish the need for spec 004's identity-aware Java-use gate before later semantic phases, and its explicit constructor/type/callable rejection. The probe does not implement that gate and must not be moved wholesale into production.

The raw javac manifest experiment is an intentionally unsafe control limited to local build fixtures. Its successful hidden-symbol discovery is evidence against simply setting CLASS_PATH and assuming the explicit-input policy has been enforced.

## What remains proposed

The complete validator, naming/bean restrictions, metadata policy, scope-aware early use gate, public APIs, CLI errors/exit codes, general scalar IR integration and lifecycle/failure handling are specification work. The probe eagerly attaches four fixture owners rather than implementing demand-driven explicit-import adaptation. It does not cover all unimported-helper, source/binary-package, symbol missing-reference or unreadable/symlink cases. It does not reject every unsupported class use; the observations above intentionally expose that limitation.

No full 94-test production regression or twelve-probe publication review was rerun: production code did not change, and those counts remain historical implementation evidence for c564a5b. No Ceylon binary loading/compatibility, metadata round trip, full JDK interop, boxed runtime, annotation processing, arbitrary Java source compilation, OS-enforced network denial, other platform or concurrent API guarantee follows from these experiments. The handoff in spec 004 lists the additional acceptance tests required before production support can be claimed.
