# 005 investigation: useful next execution boundary

Investigation date: 2026-10-31, Windows, Temurin `25.0.4.1+1-LTS`. This is evidence and a recommendation for Ceylon Fenix's revival and modernization, **not production support or milestone approval**. The [proposed specification](../../005-java-text-effects.md) and [implementation brief](../../005-implementation-brief.md) define the handoff.

The experimental runner targets the recorded `c406172` investigation baseline and its original physical-kind API. After production implementation, use `scripts/verify-jvm.ps1` and `scripts/verify-java-interop.ps1` for current acceptance; the historical overlays are not the production implementation.

## Baselines and evidence categories

- **Inspected:** Fenix HEAD `c406172f2633b87bdf45f38402817e551c06889a`; initial `git status --short` empty. Legacy HEAD `060c4faecbcf0f334565832354683b4bb1d31e2c`; its pre-existing untracked `PROJECT_OVERVIEW.md` was read, not modified. No legacy build or source copy was performed.
- **Historical executed evidence:** PLAN 4.7 closes M4 after 168 tests with no failures/errors/skips and 115 copied-distribution processes. Earlier review-pending statements are historical. This investigation does not reopen that closure and did not rerun those full suites.
- **Executed here:** incremental offline staging, real API baseline checks, two experiment-only implementation overlays, separate application processes, a negative library-import probe and a standalone range-lowering probe. Final runner: **26 process expectations passed**, including expected runtime failures; this is not 26 production tests.
- **Proposed:** supported surface, annotation rejection, polished diagnostics, public kind API and complete acceptance in spec 005. Particularly, the prototype does **not** implement the proposed annotation gate.

No production/build files, README or IMPORTS changed. Maintained changes are PLAN, new 005 documentation and experiment inputs. Generated source overlays, classes, JARs, applications, reports and logs stay in ignored `build/` directories. The scripts never read the sibling checkout. No commits, delegation, publishing or other chats.

## Candidate comparison

These are relative engineering assessments grounded in the paths below, not measured delivery-time estimates.

| Candidate | Practical value | Size and required runtime | Semantic risk / reversibility | Dependencies unlocked / recommendation |
| --- | --- | --- | --- | --- |
| Void alone | Removes dummy scalar returns from Java effect APIs; little text/file utility by itself | Small reader/model/result-context change; no runtime | Low, provided void is not a scalar value; easily bounded | Helpful subincrement, insufficient overall next milestone value |
| **String arguments + void results** | Text predicates/counting and application text output/storage through an ordinary Java façade; proved file output, not merely another arithmetic call | Small coherent extension of existing physical/model/call paths; five-file overlay proves feasibility; raw annotation gate and acceptance add real work; no new runtime | Moderate model/detail risk, low architectural commitment; subset can expand without changing parameter meaning | **Recommend**: adds an external text/effect boundary without ABI, Java object model or null-return policy |
| String arguments **and results** | Much more convenient read/transform APIs and text pipelines | Adds unchecked-null propagation, context-sensitive fences and eventually optional narrowing; representation alone is already available | Higher semantic risk: naive extension executed incorrectly; blanket String? or blanket null fence is not legacy semantics | Follow with a coherent nullable-text result/execution design; not silently included in 005 |
| Constructors / instance methods / selected JDK access | Opens many real APIs without a façade | Receiver representation/lifetime, method lookup, inherited surfaces, overload/property rules; JDK module/export visibility separate from file roots | Larger semantic/dependency-policy expansion; harder to retract | Not prerequisites for the tested static façade. Choose actual motivating APIs before broadening |
| Direct Integer range `for` loops | Idiomatic finite calculations and less manual loop bookkeeping | Small/medium backend work; typed Range<Integer> already exists; direct-loop specialization can avoid allocating a Range/runtime | Medium: descending endpoints, single evaluation, overflow, break/continue/else and scope. Easy to keep syntactically bounded | Good independent next language increment, but existing while loops already express many of these calculations; smaller new practical reach than text/effects |
| Optional String execution, then sequences/classes | Null-aware text work, then materially richer Ceylon data processing | Optional String can stay a nullable Java reference, but requires null, narrowing/scope/control-flow IR; generic sequences/classes involve runtime protocols and possibly boxing/reification | Higher runtime/semantics risk and more representation decisions; avoid a fake List/Array mapping | Optional String pairs naturally with later String results. General collections warrant separate runtime investigation |
| Separately compiled scalar Ceylon libraries | Reuse between independently compiled applications, genuine packaging/composition | Export naming, public ABI, metadata writer/reader, library compile mode, dependency graph/validation and version policy even with scalar-only bodies | High architectural commitment; a provisional explicit version can limit compatibility promises but cannot eliminate the contract | Defer until there is a deliberate ABI contract and stronger reusable code demand. Current application JAR is not a library |

The recommendation is not simply the fewest edits. Void-only and direct range loops are comparably bounded, but text arguments plus effects cross a useful boundary: Ceylon can hand computed content and a destination to ordinary platform/library code. A façade can use constructors, instances and JDK APIs privately without making those types part of the Ceylon model. This is useful for controlled embedding/report generation, not a claim that Fenix is now suitable for general application development.

Alternatives requiring explicit scope choice: (a) adopt 005's façade-oriented boundary; (b) prioritize direct range loops for language expressiveness; (c) invest in String results/optional execution for bidirectional text APIs. Recommendation is (a), followed by investigation of (c); reusable libraries follow their own ABI decision. If a façade is unacceptable to intended users, do not implement (a) merely because the prototype is small.

## Current implementation trace (inspected)

Paths are relative to Fenix; symbols are navigation anchors at the baseline revision.

| Path / symbols | Actual responsibility and 005 implication |
| --- | --- |
| `typechecker/.../semantic/CeylonTypechecker.java`: `run`, `checkPrepared` | Complete source validation/parsing/preflight; Java facts before fresh bootstrap, attach before declarations, imports then use gate, remaining phases, resolved validation; restores TypeCache/depth. No old compiler startup. |
| Same directory `LanguageBootstrap.load/bind`, `SemanticPipeline.declarations/imports/afterImports` | 200 embedded unchanged language sources fully checked freshly; genuine String/Anything/Null models already exist. No executable language runtime follows from these models. |
| `typechecker/.../fenix/interop/PreparedJavaDependencies.java`: `prepare/add/inspectElement/recheck/rejectBinaryCollision` | Explicit roots, raw classfile/metadata/format checks, canonical origins/fingerprints and Program preflight. Raw annotation presence is available to inspect but is not currently detached for the proposed annotation policy. |
| Same directory `JavaSymbolReader.Reader.owner/indexedOwner/closure/primitive/descriptor` | Package-member lookup fixes class/package prefix obstruction; DECLARED mirrors retain binary identity; exact primitive-only admission after accessible signature closure. Platform Object checked against java.base; all other known reference signatures currently rejected. |
| `JavaInterop.attach/admit/validateResolved`, `JavaBindings`, `JavaStaticTarget` | Eager Java models with genuine Basic supertype; identity maps; preliminary owner-context gate plus final resolved-target check. Primitive physical vector currently cannot express String/void. |
| `jvm/.../ScalarLowering.originalSyntax/scalar/call/statement/function` | Positive syntax and type admission, identity-bound internal `$bN` names. External result currently goes through scalar type checking; source void already has statement/expression-body handling. String/VOID carriers exist in ScalarIr. |
| `ScalarIr.Expr`, `JavaEmitter.expression/type/reference` | Explicit externalStaticCall payload; String is Java String; direct static invocation emission; every physical type reference feeds isolation. No general null value/provenance operations or null-result fences exist. |
| `CeylonJvmCompiler.compile`, `GeneratedJavaFileManager.list/getJavaFileForInput` | Same validated roots rechecked before generated javac; source/module/processor paths empty; release 25. Generated package/type-capture filtering is separate from reader's exact owner lookup. Neither fix should be replaced with simple textual name matching. |
| `OutputPublication.publish` | Private staging, final nonreplacing move, bounded AccessDenied delays only, destination/interruption checks. Compiler retains internal-javac staging and cleans normal failures. No change needed for new signatures. |
| `cli/.../{TypecheckCommand,CompileCommand,JavaDependencyOptions,SourceInputs}` | Existing explicit local inputs/source mapping, diagnostics and 0/1/2/3 API-to-CLI classification; no new syntax/options needed. |
| `typechecker/.../interop/{JavaCheckingTest,JavaInputsTest,JavaPolicyTest,JavaMetadataTest}` | Genuine model identities, fresh invocation, early gate, full accessible surface, signature/metadata/format/closure controls. Current void/String signature negatives need precise replacement, not wholesale deletion. |
| `jvm/.../{JvmCompilerTest,JavaInteropCompilerTest,OutputPublicationTest}`, `cli/.../JavaDependencyCommandTest`, `scripts/verify-java-interop.ps1` | Execution/order, isolation, output failure/publication and name-collision regressions. All earlier helper/Program cases remain necessary when adding reference signatures. |

## Legacy trace and reuse boundary (inspected, not executed)

Started with `../ceylon-eclipse/PROJECT_OVERVIEW.md`, then inspected these sources at `060c4faecbcf0f334565832354683b4bb1d31e2c`:

| Legacy path / relevant symbols | Finding |
| --- | --- |
| `model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java`: `applyTypeMapping` (~5881), `getUnderlyingType` (~5806) | Top-level Java String maps to Ceylon String; generic type-parameter position is different; underlying Java String retained. Exact long/boolean have no special underlying string. Do not generalize this rule to generic signatures. |
| Same: `getUncheckedNullPolicy` (~4316), method construction (~3861), `setParameters` (~4627–4648), `markDeclaredVoid` (~5090), `markUnboxed` (~5120) | Unannotated reference parameters become optional. Unannotated reference results set unchecked-null; nullable annotations alter type, non-null annotations alter policy. Void carries declared-void, and String is an unboxed Java carrier in the appropriate contexts. This is language/compiler logic worth following, not a reason to import the loader. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ExpressionTransformer.java`: `transformExpression` null-fence branch (~387–396), null handling around ~8365 | Null checks depend on expected type and target-accepts-null context, before erasure/boxing. Simply emitting the same Java call is insufficient for returned String. |
| `language/runtime/org/eclipse/ceylon/compiler/java/Util.java`: `checkNull` (~1016) | Throws `ceylon.language.AssertionError` on null in the guarded case. Neither a random Java NPE nor unconditional `Objects.requireNonNull` establishes legacy compatibility. No runtime code copied. |
| `compiler-java/.../codegen/StatementTransformer.java`: `spanOpIteration`, `SpanOpIterationOptimization`, `ForStatementTransformation` | Real backend has direct range-loop specialization, endpoint temporaries, direction/overflow handling and continue/loop-completion machinery. General iteration has a separate path. It builds forked javac trees, so cannot be transplanted as standard Java source emission. |
| `language/src/ceylon/language/Span.ceylon`: `increasing`, `iterator`; `language/runtime/ceylon/language/Integer.java`: `offset`, `offsetSign`, `getSuccessor` | Inclusive endpoints, descending direction and finishing before stepping past the endpoint; offsetSign compares without overflow, while offset can throw OverflowException. A simple general Range replacement needs more than Java `i <= last; i++`. Extreme-width spans and loop-control semantics still require exact cross-reference before admission. |
| `language/runtime/ceylon/language/String.java` | Full boxed String references ReifiedType, TypeDescriptor, generated language interfaces and impl BaseIterable/BaseIterator/collections. It is not a standalone tiny runtime to copy for scalar text passing. |
| `model/src/org/eclipse/ceylon/compiler/java/metadata/{TypeInfo,Method,Name}.java`, `model/.../loader/TypeParser.decodeType` | TypeInfo records type/declaredVoid/unchecked-null/erasure; Method marks a top-level function container, Name records source naming. TypeParser needs a ModelLoader; erasure descriptors alone are insufficient. |
| `AbstractModelLoader.addModuleToClassPath/loadCompiledModule`, overview loader/runtime graph | ArtifactResult, module completion and repository/runtime integration are coupled to the loader. CeylonModelLoader uses the forked javac context; CMR/JBoss module startup is infrastructure, not a prerequisite for reading an explicit local binary. |

Potential reuse is established mapping/typing/lowering logic and the already imported genuine frontend. Importing AbstractModelLoader, CeylonModelLoader, old boxed String, repository modules or the old compiler is disproportionate and violates the intended boundary. Any later actual legacy copy requires original headers/packages/licenses and an IMPORTS entry; none occurred here.

For the Java-emission portion, [JLS 25 §15.7.4](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.7.4) specifies argument evaluation order and abrupt completion. [JDK 25 String](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/String.html) documents immutable UTF-16 representation. These support ordinary direct Java calls/value passing, not Ceylon nullability or ABI claims.

## Minimum genuine Ceylon library contract (proposal, not implemented)

A smallest credible scalar library increment could exclude generics, classes, optional values, defaulted/sequenced parameters and named modules, and still needs all of the following:

1. **Library compile mode and exports:** compile an explicit source batch without an application entry; export shared top-level scalar functions, preserve source package/name identity and private implementation boundaries. No requirement for a JPMS module per Ceylon module or per JAR. Specify package visibility for the initial default-module grouping.
2. **Stable physical names/calling convention:** public static export targets with collision-safe deterministic names derived from logical declarations, not encounter-order `$bN`; exact parameter order/descriptors and declared-void behavior; private implementation names may remain unstable. Reject duplicate logical and physical exports. One explicitly identified library container or per-package/per-declaration wrappers are options; do not accidentally reuse Program in every library.
3. **Versioned authoritative metadata:** a Fenix-owned classfile annotation schema or a `META-INF/...` sidecar carrying format/ABI version, logical package/declaration names, kinds/shared flags, parameter names/order/types, return type/declaredVoid and physical owner/name/descriptor. Even scalar Ceylon String is non-null while plain Java String adaptation differs. Reject unknown versions, duplicate/missing records and descriptor/metadata mismatch. Do not emit legacy @Ceylon unless actually implementing that ABI.
4. **Importer and dependency contract:** explicit Ceylon-library roots, separate from plain Java adaptation; validate metadata, reconstruct fresh real Ceylon functions and resolve imports through the existing graph without provider source. Define transitive export/dependency identity and conflicts, and validate caller-supplied dependency requirements. No discovery/downloading; ordinary classpath runtime roots remain separate. A legacy marked library remains rejected unless separately supported.
5. **Runtime contract:** for a scalar-only first ABI, long/boolean/non-null Java String and static void can avoid a boxed Ceylon runtime, but that is still an ABI. Define target JDK, arithmetic/String/exception behavior, initializer behavior, dependency roots and compiler/runtime compatibility version. Richer types cannot later be erased to Object without a version/representation decision.
6. **Actual round-trip proof:** compile library A, package its ordinary JAR, remove A's sources/working directory from B's invocation, independently compile B importing A's Ceylon declaration, then run B with A explicitly supplied. Check wrong metadata/version, absent runtime dependency, source-order/addition stability, multiple libraries, nonshared members, duplicate exports and transitive requirements. Launching A's application JAR or importing a hand-written Java bridge is not this proof.

A new, deliberately provisional Fenix ABI/sidecar is smaller and more reversible than legacy compatibility, but creates real loader/writer/version obligations. Reusing the legacy ABI preserves more existing conventions but pulls in wider metadata/naming/runtime contracts. Deferring both preserves flexibility while users can still supply one source batch. This is why libraries are not the recommended immediate milestone.

## Reproduce

From the Fenix root, with already provisioned Gradle dependencies:

```powershell
python specs/experiments/005-java-text-effects/run.py `
  --jdk 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Python 3.10+ is an experiment-only orchestration dependency; observed Python was 3.14.6. The runner sets environment only for children, clears ambient Java option/classpath overrides, uses argument arrays and timeouts, calls `:cli:prepareCompiler --offline --console=plain`, and writes a unique `build/experiments/005-java-text-effects/<timestamp-id>/`. It never modifies staged JARs or tracked production sources. Full native output is retained in per-process `.log` files; `summary.txt` records expectation count.

Mechanism: `run.py` reads five current Fenix source files (`JavaPrimitive`, `JavaStaticTarget`, `JavaSymbolReader`, `JavaInterop`, `ScalarLowering`), asserts exact replacement anchors, writes adapted copies under build, compiles them with staged dependencies, and places those classes **before** staged JARs only in experiment JVMs. Each overlay has a retained `overlay.diff`. The unchanged emitter, compiler lifecycle, publication, parser, bootstrap, visitors, dependency index and admission gates are used. This is stronger than hand-written Java feasibility but is still an incomplete shadow implementation, not support in production. Do not move it wholesale into production.

The first overlay adds String parameters/void results with real optional/declared-void models; it excludes String results. The second deliberately admits unchecked String results **without backend null fences** to test whether representation alone suffices. Its apparent successful compile is a negative control, not permission to support these results.

`RangeProbe` is standalone hand-written Java, not emitted from Ceylon. `LibraryProbe` uses only baseline production classes. Separate application processes use only generated application classes plus the explicit Java dependency; compiler/overlay JARs are absent at runtime.

## Observed results and limits

Final full runner exit **0**, output `build/experiments/005-java-text-effects/20261031-134802-0b1e0b61/`: **26 processes met asserted expectations**. Initial narrower run `20261031-134555-9ed3387b/` passed 20 process expectations; the final run adds library/range probes, class/package collision helpers and lookalike-String controls. No failed production test was suppressed, and no unsuccessful runner is being omitted.

| Executed case | Observed result | Limit |
| --- | --- | --- |
| Baseline candidate check/compile | Both reject TextOps.write(String)V with source-located UNSUPPORTED | Confirms feature is not production support |
| Candidate overlay, dir and JAR | Real check/compile succeeds; runtime prints `total: 42`, `true`, `2`, `order:12`, `done`; report.txt is exact `total: 2` | Concrete text/effect capability via fixture façade, not general Java support |
| Real models | write result Anything + declaredVoid; parameter String? with underlying java.lang.String and genuine String declaration; distinct owners on repeated checks; resolved targets identity-bound | No concurrent API guarantee |
| Bytecode/output | `invokestatic demo/TextOps.write:(Ljava/lang/String;)V`; only Program.class in application classes | No reusable Ceylon export metadata |
| Runtime dependency omitted | Both launches exit 1 with JVM missing-class failure | Runtime dependency still caller-owned |
| Throwing void method | Compile succeeds; both launches exit 1 with IllegalStateException: boom, no later output | No catch syntax, checked-exception or comprehensive initializer probe added |
| Null argument | Checker succeeds against String?; compiler rejects scalar null / UNSUPPORTED 1 | Nullable execution is not implemented |
| Void value / void argument | Inferred Anything local fails backend scalar admission; nested void argument fails semantic code 2100 | Dedicated void-value diagnostic is proposed; frontend must not be rewritten just to simplify backend |
| Wrong scalar argument | Integer-to-String? gets existing semantic code 2100 | No new conversions |
| Imported String-return owner, constructor, callable reference, JDK import, demo.String parameter | Rejected in bounded overlay | Preserves boundary; not exhaustive policy coverage |
| Prefix/type capture helpers | Default-package demo plus generated-package java/demo/String coexist with real demo.TextOps; both formats compile/run | Covers these combinations, not every previous 004 naming fixture |
| Unsafe result overlay | Real method is String, unchecked=true, underlying java.lang.String; non-null String assignment checks/compiles, runtime prints literal `null` | **Semantic counterexample**: no guarded-assignment assertion. It is not working returned-String support and is not a baseline regression |
| Result forwarding and exists narrowing | Real frontend accepts forwarding absent() to String? parameter and exists narrowing | Shows why one unconditional call-result fence or one optional return type is not enough; these paths were checked, not emitted/run |
| Range source | Existing frontend types range as Range<Integer>; compiler rejects ForStatement | Backend feature absent |
| Optional source | Existing checker accepts String?/exists; compiler rejects OptionalType/ExistsCondition | Runtime/narrowing IR remains work |
| Standalone range control | Ascending, descending, singleton, adjacent MAX and MIN endpoint cases terminate with expected values | Not a full Ceylon range implementation; no huge spans, break/continue/else, arbitrary iterable or allocation tested |
| Baseline library probe | Source-batch app compiles; lib::twice is private `$b1`, shifts to `$b2` when an unrelated earlier function is added; using generated classes as dependency cannot resolve package lib | Direct evidence that application packaging does not provide exports/import metadata; no positive separate-library round trip claimed |

The complete 168-test/115-process production baseline was not repeated for documentation/experiments. Final staging was incremental and offline, not clean regeneration. No OS-enforced network/filesystem denial, other OS/newer JDK, annotation gate, full null policy, nullable codegen, Ceylon library round trip, general Java overload/inheritance or full runtime extraction was validated. Source inspection and explicit roots are narrower evidence than an OS access audit.
