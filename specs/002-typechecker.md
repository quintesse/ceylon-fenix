# 002: source-based Ceylon semantic analysis

Status: **closed** after independent acceptance review on Windows/JDK 25, 2026-10-29. All four implementation stages and the optional `--ast`/`--types` reports are complete. The clean offline regression baseline passed all 60 tests, including all 35 parser regressions; additional independent API and CLI probes found no blocker in the source-only scope. See `../PLAN.md` sections 2.4–2.6 for implementation evidence, review results and validation limits. Read `../AGENTS.md` and `../PLAN.md` first.

## Outcome

Add a standalone semantic checker that accepts an explicit batch of Ceylon sources, constructs their declaration/type models, and reports name, type, refinement, and flow errors. Bootstrap basic types from a bounded set of original Ceylon language sources embedded in the frontend JAR. Keep `parse.java` syntax-only.

The first user-facing command is:

```text
java --class-path "cli/build/parser/lib/*" cli/typecheck.java examples/hello.ceylon
```

The hello example's `print` reference should now resolve through the language model. Success means semantic acceptance within the documented source-only scope. It does not mean runnable output, JVM compatibility of every construct, or availability of a language runtime.

## Settled design

1. Reuse the real analyzer visitors and existing model. Replace legacy orchestration with a small batch pipeline. Do not import `TypeChecker`, `TypeCheckerBuilder`, `PhasedUnit`, `PhasedUnits`, `Context`, `TypecheckerUnit`, `ModuleManager`, or any of the four `Module*` analyzer classes.
2. Bootstrap from original source, including semantic checking of the bootstrap. Do not hand-construct primitive declarations, reduce their signatures, strip annotations/bodies, or create a mock language model. Only the small module/package graph is constructed directly using existing model classes.
3. Bundle **200 unchanged Ceylon files**: the direct `ceylon.language` package and its three metamodel packages, excluding descriptors. This is a coherent tested boundary, not a claim that each public utility is individually indispensable. The bundle is about one small source library; it contains no Java/JS runtime implementation.
4. Keep three Gradle projects. Put the bootstrap in `typechecker` resources, with an explicit manifest. No new runtime dependency or separate language-runtime project is needed yet. Ordinary JARs carry the compiler and its bootstrap resources.
5. Check one explicit source batch in the existing default-module model. Package imports may resolve only within that batch or the embedded bootstrap. User module/package descriptors, Java binary dependencies, and separately compiled Ceylon dependencies are outside this increment and must not be silently accepted or resolved.
6. Use a backend-neutral semantic environment (`Backends.ANY`), as in the successful probe. Explicitly reject user native/backend-specific declarations and dynamic constructs in this milestone. The bundled library is trusted compiler input and contains native headers/implementations; backend-specific native checking is not established by this bootstrap.
7. Build a fresh mutable language model and fresh user graph per invocation. Bootstrap source text may be cached immutably; ASTs, `Unit`s, modules, packages, and model caches must not be shared between invocations. Optimization and concurrency guarantees are later work.

The source-only scope is an incremental boundary, not a replacement for the agreed Java classpath/module-path direction. Reading Java classfiles and preserving Ceylon-specific type metadata need a separate design; putting a JAR on the Java launcher classpath does not automatically make its declarations visible to this checker.

## Investigation evidence

The reproducible probe is in [experiments/002-semantic-bootstrap](experiments/002-semantic-bootstrap/README.md). It compiles new analyzer sources against Milestone 1 JARs in temporary storage. It does not change production sources or build files. Legacy revision: `060c4faecbcf0f334565832354683b4bb1d31e2c`; JDK: Temurin 25.0.4.1+1.

| Experiment | Observed result |
| --- | --- |
| Compile 25 additional legacy Java files plus one extracted naming helper | Successful, using only JDK and existing frontend/model/ANTLR runtime JARs |
| All 223 non-descriptor language sources | Zero errors through declarations, types, refinement, expressions, and flow |
| Omit only `ceylon.language.impl` (217 files) | Fails: serialization implementations import the omitted package |
| Omit both `impl` and `serialization` (200 files) | Zero bootstrap errors through tree validation, all semantic phases, and flow |
| Also omit metamodel packages (126 files) | Fails: 55 errors by type analysis, then annotation errors; metamodel types constrain annotations |
| Bootstrap the 200-file model completely before creating user units | Works; no user declarations are needed to initialize it |
| Valid user batch | Arithmetic, functions/calls, `print`, interpolation, cross-file package imports, optional types/narrowing, tuples, and generic classes accepted |
| Invalid user batch | String-to-Integer assignment, unknown name, missing return, and unassigned local all diagnosed |
| Reverse user-file order | Same per-file error counts; valid files remain error-free |
| Inspect built-in model types | `Integer` is a subtype of `Object`; `String` is not a subtype of `Integer`; `Nothing` is a subtype of `String` |

These are focused experiments, not full language conformance or runtime tests. The probe disables `TypeCache` for the run and throws on visitor exceptions. It uses inspected source inputs from the legacy checkout; the implemented product must instead load its own resources. No OS-level network-denial test, Linux/macOS execution, Java interoperability, or executable code generation was performed.

## Additional Java source inventory

Preserve packages, source headers, and licenses. Update `IMPORTS.md` with exact original paths, revision, and adaptations. Existing Milestone 1 model classes are sufficient; no further model imports were needed.

Copy the following 21 files from `typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/` into the equivalent standard source package:

```text
AliasVisitor.java          AnalyzerUtil.java          AnnotationVisitor.java
ControlFlowVisitor.java    DeclarationVisitor.java    DefaultTypeArgVisitor.java
ExpressionVisitor.java     ImportVisitor.java         InheritanceVisitor.java
LiteralVisitor.java        LocalDeclarationVisitor.java
MissingNativeVisitor.java  RefinementVisitor.java     SelfReferenceVisitor.java
SpecificationVisitor.java  SupertypeVisitor.java      TypeArgumentInference.java
TypeArgumentVisitor.java   TypeHierarchyVisitor.java  TypeVisitor.java
VisibilityVisitor.java
```

Also copy `tree/TreeUtil.java` and `util/{NativeUtil,Levenshtein,NormalizedLevenshtein}.java` from the same legacy typechecker root. `MissingNativeVisitor` is a dependency of other analyzer logic; it is not an extra top-level pipeline phase.

Two analyzer files reference loader classes solely for naming operations. Create `util/SourceNames.java`, retaining the original implementations of:

- `capitalize`, `getJavaBeanName`, `constant_case_toCamelCase`, and `is_CONSTANT_CASE` from `model/.../loader/NamingBase.java`.
- `isInitialLowerCase` and `isLowerCase` from `model/.../loader/JvmBackendUtil.java`.

Redirect the corresponding imports/calls in `AnalyzerUtil` and `ImportVisitor` to this helper. Preserve code-point handling and underscore/acronym behavior; include focused examples for these adaptations. Do not copy the complete loader classes or emulate their APIs with stubs. The existing adapted `AnnotationTarget` enum suffices for `AnnotationVisitor`.

One further narrow adaptation is appropriate: `AnalyzerUtil.importedPackage()` currently recommends adding a module descriptor when a package is missing. In this frontend, keep the error/code/location but explain that the package must be present in supplied sources and that binary dependency loading is not yet supported. Do not change successful lookup or import visibility rules.

## Bootstrap resource inventory and metadata

Use `typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/` as the bundle root. Preserve original source-relative paths under it, such as `ceylon/language/Integer.ceylon`. The exact 200-file list is [bootstrap-sources.txt](experiments/002-semantic-bootstrap/bootstrap-sources.txt), with paths relative to legacy `language/src/`.

| Direct package | Non-descriptor files | Role |
| --- | ---: | --- |
| `ceylon.language` | 126 | Basic types, collections, numeric protocols, callable/tuple types, annotations, functions and native headers |
| `ceylon.language.meta` | 7 | Metamodel functions/types referenced by the language declarations |
| `ceylon.language.meta.declaration` | 32 | Declaration types used by annotation constraints |
| `ceylon.language.meta.model` | 35 | Applied-type models and dependencies of those declarations |

Do not include `impl`, `serialization`, `language/runtime`, `runtime-js`, or templates. Do not process the old `module.ceylon`: it requests `java.base "7"` and contains legacy Maven metadata, neither of which describes this bootstrap. Its module identity remains `ceylon.language`, version `1.3.4-SNAPSHOT`, matching the pinned source; this is semantic metadata, not a repository coordinate or Ceylon Fenix's JAR version. The four selected packages are shared in their original `package.ceylon` descriptors. Record those metadata sources in `IMPORTS.md`; initialize the package flags explicitly instead of importing `ModuleVisitor` just to process descriptors.

Store an explicit, sorted UTF-8 resource manifest with the selected paths. Read only listed resources using the compiler class's classloader; do not enumerate JAR directories, consult the working directory/user home, scan classpath entries, or fall back to the legacy checkout. Missing/duplicate/unreadable manifest entries and bootstrap errors are internal/bootstrap failures, not user source errors. Assert the inventory in tests so accidental resource omission fails early. Resource names in bootstrap diagnostics should identify their bundled path.

Construct a language `Module` whose language-module reference points to itself. Bind the four `Package`s bidirectionally to it. Mark it available before declaration/type lookup; here availability means that the supplied source model can be consulted. Never publish a successfully initialized bootstrap until its complete pipeline has finished without errors. Register a real `Unit` in its package before visiting its AST, set filename/full path/relative path, package and supported backends, and assign it to the compilation unit.

The existing model supplies `NothingType`, union/intersection representations, `UnknownType` for error recovery, and `LanguageModuleCache`. `Nothing` is not a missing source class to invent: the legacy `Nothing.ceylon` file declares the getter `nothing`. Keep the special model behavior. An `UnknownType` must never substitute for a missing bootstrap declaration to make initialization appear successful.

## Semantic phase orchestration

Use the ordering in legacy `TypeChecker.executePhases()` and `PhasedUnit`, with a batch-wide barrier between rows below. Finish the bootstrap batch first, then create/analyze the user batch. Do not completely analyze one user file before scanning declarations in the others.

| Phase | Visitors/actions, in order within each unit |
| --- | --- |
| Parse/preflight | Parse every supplied unit. If any unit has a syntax error or unsupported construct, return diagnostics without running semantic visitors on the batch. |
| Structure/literals/declarations | `Validator`; `LiteralVisitor`; `DeclarationVisitor(unit)`; `LocalDeclarationVisitor` |
| Types | `ImportVisitor(null)`; `DefaultTypeArgVisitor`; `SupertypeVisitor(false)`; `TypeVisitor(null)` |
| Refinement | `Type.resetDepth(0)`; `AliasVisitor`; `SupertypeVisitor(true)`; `InheritanceVisitor`; `RefinementVisitor` |
| Expressions | `Type.resetDepth(-100)`; `ExpressionVisitor(null)`; `VisibilityVisitor`; `AnnotationVisitor`; `TypeArgumentVisitor` |
| Flow | `TypeHierarchyVisitor`; `ControlFlowVisitor`; for each unit declaration with a name or that is a `Constructor`, `SpecificationVisitor(declaration)` and, for `TypeDeclaration`, `SelfReferenceVisitor(declaration)` |

For the two abstract `DeclarationVisitor` hooks, return `false` from `shouldIgnoreOverload` and `true` from `isAllowedToChangeModel`, as in the ordinary legacy frontend. Use new visitor instances as the legacy orchestrator does. The table's structure/literal/declaration group may run per unit; all units must finish that group before the types group starts.

Disable `TypeCache` for an entire check initially (this is the configuration exercised by the probe). Save its previous thread-local setting and restore it in `finally`, including bootstrap failures. Reset type-recursion depth at the legacy phase boundaries and to zero on exit. No process-global change to the cache default. Do not retain partially analyzed models in a global cache.

Every visitor must propagate actual Java exceptions through an exception handler, including validator and diagnostic collectors. Legacy visitors otherwise may turn implementation exceptions into `UnexpectedError` nodes. Such a failure must become an internal error, never a successful check or an ordinary type error. Do not swallow exceptions to keep visiting. Ordinary semantic diagnostics remain collected on nodes and may accumulate through the phases.

Literal processing is essential: it normalizes literals and validates escapes before typing. Do not run it inside the parser-only API, mutate a previously returned caller-owned `ParseResult`, or run it twice on the same tree. Parse fresh ASTs for the semantic API.

Unused/deprecation analysis and warning suppression are not required in this increment. Do not promise the complete legacy warning set. Preserve existing grammar warnings and warnings emitted by the selected phases.

## Public API and source boundary

Add public classes under `org.eclipse.ceylon.compiler.typechecker.semantic`:

```java
public record SourceUnit(String sourceName, String packageName, String source) {}
public record CheckedUnit(String sourceName, String packageName,
                          Tree.CompilationUnit compilationUnit) {}
public record TypecheckResult(List<CheckedUnit> units,
                              List<Diagnostic> diagnostics,
                              boolean analysisCompleted) {
    public boolean successful();
}
public final class CeylonTypechecker {
    public static TypecheckResult check(List<SourceUnit> sources);
}
```

The names/signatures above are the implementation target. Reuse the existing `parser.Diagnostic` record and add `SEMANTIC` and `UNSUPPORTED` origins; retain its existing enum values and parser behavior. Moving all diagnostics to a new package is unnecessary churn.

- Snapshot input/result lists; source strings are immutable. Returned ASTs/models remain mutable and invocation-owned; document this. A `CheckedUnit` may contain a null/recovered AST when syntax failed. `analysisCompleted` is false for preflight/syntax rejection and true after the full user pipeline. It is not synonymous with validity. `successful()` requires completed analysis and no error diagnostics.
- Reject null/empty batches, duplicate source names, duplicate package/filename pairs, invalid package-name segments, and reserved `ceylon.language` package names/prefixes as invalid API input. Names must supply a meaningful `.ceylon` basename for `Unit`; use source names as labels, without filesystem access. Package names are explicit, dot-separated Ceylon identifier segments, with the empty string representing the default package. Validate identifiers with the existing lexer rather than an ASCII-only regex. Reject keyword/escaped/path-separator forms in this API field; the CLI maps directory names directly.
- Create one available default module named `default`, version `unversioned`, with an explicit import of the language module and a language-module reference. Create only the caller-specified packages and units. No package discovery or filesystem traversal occurs in the API.
- User `module` and `package` descriptors receive a clear unsupported diagnostic. Reject native annotations/backend implementations and `Dynamic`, `DynamicModifier`, or `DynamicStatement` constructs rather than silently skipping their checking. Use structural AST inspection; do not reject words appearing in strings/comments or a user function merely named `native`. A declaration-model check following the declaration phase may be used for native annotations if needed; do not proceed to later phases after unsupported input is identified.
- Ordinary package imports, including cross-file imports, use the existing `ImportVisitor` and model lookup. Missing packages/declarations produce errors; they never trigger lookup outside the explicit graph. Importing a Java package does not read its JAR even if that JAR is on the launcher's classpath.
- Sort units deterministically by source name for execution and results. Sort diagnostics by source name, then 1-based UTF-16 line/column, preserving traversal order for ties. Keep zero as unknown. Preserve semantic diagnostic codes and severity. Collect messages from all AST nodes, deduplicating by message identity; preserve parser-origin diagnostics without relabeling/doubling grammar warnings already attached during parsing.
- Bootstrap errors must abort with a descriptive internal exception, retaining bootstrap source diagnostics. Successful bootstrap warnings may be retained internally for inspection/tests; do not repeat library warnings as user diagnostics on every call.

No API for Java artifact loading, named module graphs, resolution callbacks, or arbitrary classloaders is introduced here. The later dependency-loading spec must cover explicit local JARs/directories, Ceylon type metadata, JDK modules, duplicate/version conflicts, and Ceylon-vs-JPMS identity. It must continue to delegate artifact acquisition to the caller/build tool.

## CLI and build integration

Add thin `cli/typecheck.java` and compiled `TypecheckCommand`, using the same staging directory/classpath as `parse.java`. Keep `:cli:prepareParser` working; its staged four-JAR inventory does not change because bootstrap resources live in the frontend JAR. Update help/README to explain the shared staging task.

```text
typecheck.java [--ast | --types] [--source-root <directory>] <file.ceylon>...
typecheck.java --help
```

Read only the explicitly listed regular files as strict UTF-8. Do not recursively discover files or accept directories/JARs as source operands. Without `--source-root`, all files belong to the default package. With it, normalize/resolve the root and each input, require each input to be beneath that root, and derive package names from the relative parent directories. Paths are resolved relative to the process working directory; the root does not change how file operands are resolved. Validate all inputs before semantic work. Reject duplicate canonical files and invalid package mappings as usage/input failures. Do not infer named modules from directory names.

Use the existing diagnostic presentation conventions and escaped control characters. Exit 0 for completed semantic success (warnings allowed), 1 for source errors/unsupported constructs, 2 for invocation/input errors, and 3 for bootstrap/internal failures. Print diagnostics on stderr and a concise success summary on stdout only on success. A successful parse must still fail semantic checking when it contains unresolved names. The optional inspection modes below are a user-requested addition; neither changes semantic analysis or defines a stable serialization format.

Document both single-file and cross-package multi-file invocations. Keep build/run requirements at JDK 25, existing Gradle and ANTLR versions, and the existing runtime dependencies. Bootstrap must be read from copied staged JARs successfully with a fresh user home and no source checkout.

### Optional inspection output (user-requested addition, 2026-10-29)

Support `--ast` or `--types` before or after `--source-root`. Reject repeated or combined output flags as usage errors (2). Plain invocation keeps the existing concise success summary; either inspection flag replaces that summary with the requested report on stdout. Only supplied user units are printed, in deterministic source-name order, each preceded by its escaped source name. Diagnostics still appear once on stderr and exit codes remain 0/1/2/3.

- `--ast`: reuse the existing `PrintVisitor(writer, false)` unchanged. It already shows expression/inferred types, resolved declarations/references, generic arguments, parameter bindings and declaration refinements. Propagate traversal exceptions as internal failures, as in the parser CLI. Human-readable tree output is not a serialization contract.
- `--types`: a small source-order AST visitor reports named value/function/class/interface/type-alias models and indents members/locals under their containing declarations. Type strings use the existing model formatter. Parameters appear within signatures; retain generic parameter names, variance/default type arguments, multiple parameter lists, functional parameter signatures, defaulted markers (`= ...`) and variadic markers (`name*` / `name+`, alongside the model sequence type). AST declaration syntax, not model types, determines inferred-value/function labels. Exclude parameters, type parameters, synthetic narrowing variables, anonymous, imported and bootstrap declarations as standalone entries.
- Missing declaration models/types and unknown types are explicit (`[model unavailable]`, `<unavailable>`, `<unknown>`, or `[contains unknown types]`). Use `[inference unavailable]` instead of implying successful inference when an inferred declaration has no usable type. Never replace missing information with `Anything`.
- Completed semantic analysis with errors prints available information headed `incomplete: source errors` and exits 1. With incomplete analysis, AST mode labels available recovered syntax trees `syntax-only; semantic information unavailable`; missing trees are explicit. Types mode states that semantic information is unavailable and emits no declaration rows. Internal/bootstrap failures remain 3. Buffer reports before publishing to stdout so report-traversal failures cannot look like completed reports.

Deliberate compact-report limits: omit annotations/modifiers, generic constraint clauses, complete inheritance clauses, standalone setter/constructor rows and default-expression bodies. Class parameter signatures remain visible. This is an inspection outline, not a complete Ceylon declaration serializer. The unchanged checker may reject top-level inferred declarations even while reporting their available types; examples using inferred values/functions should normally place them inside a function.

Validation must exercise actual copied-distribution source launches for both modes, inferred values/functions, explicit-vs-inferred syntax, nested and generic declarations, model annotations/bindings/refinements, multiple files/source-root ordering, partial errors, syntax-only recovery/unavailable information, diagnostic separation, flag conflicts and existing exit codes. Focused reporting tests also inject missing ASTs/models/types and traversal exceptions. Executed on Windows/JDK 25: `check :cli:prepareParser --offline --console=plain` and an explicit `:typechecker:test --rerun --offline --console=plain` passed; all 60 tests have zero failures/errors/skips. Both README inspection commands exited 0. Actual commands, test breakdown, corrected assertion and limitations are recorded in PLAN section 2.5.

## Acceptance and implementation sequence

Implement in these reviewable steps; do not add a backend or binary loader while completing them:

1. Import the 25 legacy files, extract the six naming methods, and compile. Update provenance. Confirm runtime dependencies remain model + ANTLR runtime.
2. Bundle the 200 resources/manifest and implement the model/bootstrap pipeline. Assert resource inventory, zero bootstrap errors, and real fundamental type relationships. Deliberately remove/corrupt a resource in a test fixture and verify a clear bootstrap failure with no user-success result.
3. Add source-batch API, diagnostic collection, source/module boundary, and semantic tests. Add the CLI only after the API works.
4. Run full parser regression checks and semantic/CLI acceptance. Update README, IMPORTS, PLAN and this spec's status with actual commands/results; leave unverified claims explicit.

Required checks:

- Existing 35 parser/CLI tests still pass, including recovered AST and interpolation offsets; parser-only imports/unresolved names remain accepted.
- Independently packaged bootstrap passes every phase, with real `Integer`, `String`, `Boolean`, `Anything`, `Object`, `Null`, `Nothing`, `Callable`, `Tuple`, collection/numeric protocols and annotation models. Verify inferred/declared types on meaningful AST nodes, not just an empty diagnostic list.
- Accept functions, calls, arithmetic, strings/interpolation, booleans, optional narrowing, tuples, a generic class, and references across explicitly provided source files/packages. Reverse file order and obtain equivalent results.
- Diagnose unknown names, wrong assignment and return types, wrong argument types/arity, duplicate declarations, missing packages, missing return paths and unassigned locals. Include location/code assertions for representative semantic errors and a Unicode/multiline case.
- A parser-valid invalid literal must produce a semantic literal diagnostic. Malformed syntax must not crash the semantic pipeline or trigger bootstrap-dependent cascades.
- Reject module/package descriptors, user native declarations, dynamic constructs, reserved bootstrap package injection, duplicates and invalid API inputs. Missing Java packages and omitted local source dependencies must fail without discovery.
- Repeated checks in the same JVM do not retain declarations/diagnostics or reuse mutated ASTs. Check cache-state restoration on success and on an injected internal failure. A damaged bootstrap and a visitor Java exception must not masquerade as user errors.
- Actual source-file launches from an isolated copied four-JAR distribution: valid input exits 0; type errors and unsupported syntax exit 1; missing/unreadable/invalid UTF-8 input and bad usage exit 2; a corrupt bootstrap fixture exits 3. Exercise cross-package inputs and source-root containment. Preserve stdout/stderr separation.
- Clean generation/compilation/check/staging succeeds on JDK 25, then succeeds offline with provisioned Gradle dependencies. Inspect packaged resources/dependencies and confirm executable production code has no reference to the legacy checkout or repository clients. Clearly distinguish inspection/offline execution from OS-enforced network isolation.

## Completion and later work

Milestone 2 closes when this source-only semantic boundary is implemented and independently verified. It does not close Java/Ceylon binary dependency loading or make Milestone 3 ready for blind implementation. Investigate classpath metadata/loading before expanding imported-artifact support; investigate runtime requirements and backend strategy before emitting runnable code. The bootstrap bundle may later be reduced or replaced by validated metadata, but keep its original sources and validation as a correctness reference.
