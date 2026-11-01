# 004: explicit local Java dependencies and scalar static calls

Status: **closed after implementation and independent review** (2026-10-31). The production checker, compiler and CLI implement this bounded contract. The two original review fixes, generated-Java type-capture follow-up and package-prefix owner-lookup correction are recorded below; all findings are resolved. Independent review passed with 168 tests and 115 acceptance processes; see PLAN section 4.7. The isolated [004 experiments](experiments/004-java-interop/README.md) remain historical feasibility evidence and are not the production implementation. Milestones 1–3 retain their historical closure. Publication fix `c564a5b` passed independent review after the implementation instructions were generated, as confirmed by the user; its completed review evidence is in PLAN section 3.13. This review is separate from the completed Milestone 4 review.

Read [AGENTS.md](../AGENTS.md), [PLAN.md](../PLAN.md), [002](002-typechecker.md), [003](003-jvm-scalar-execution.md) and both the [003 boundary investigation](experiments/003-jvm-boundary/README.md) and [004 investigation](experiments/004-java-interop/README.md) before implementation. All commands run from `ceylon-fenix`. The sibling legacy checkout is read-only reference, never a build/runtime input.

## Outcome and limits

Ceylon Fenix is a revival and modernization of Ceylon. Extend the existing source-batch checker and scalar application backend to accept explicit local Java class directories/JARs and call a bounded set of Java static methods. Acquisition remains the caller's responsibility.

The acceptance dependency is an ordinary javac-built class:

```java
package demo;
public final class Numbers {
    public static long twice(long n) { return n * 2; }
}
```

The acceptance source is unchanged Ceylon syntax:

```ceylon
import demo { Numbers }
shared void run() {
    print(Numbers.twice(21));
}
```

Typechecking and compilation must accept this with either explicitly supplied root format. A separate Java process, with the dependency explicitly on its runtime classpath, prints `42`. No dependencies are bundled in the application. The production commands below are implemented; reproduction and observed results are recorded in the implementation record.

Keep JDK 25 minimum, target/release 25, Gradle 9.2.1 and current dependencies. No new external library or Gradle subproject is needed. Put dependency policy, reading, adaptation and Java-use admission in `typechecker`, under project-owned `org.eclipse.ceylon.fenix.interop`; keep scalar IR/emission in `jvm` and CLI handling in `cli`. Existing imported packages remain unchanged.

### Exact admitted Java surface

This deliberately admits utility-class containers, not general Java object interoperation. Restrictions on finality, names and the entire accessible member surface are conservative milestone policy, not claims that the frontend inherently requires them.

| Item | Milestone 4 contract |
| --- | --- |
| Container | A public, final, top-level ordinary Java class, no type parameters, direct superclass exactly `java.lang.Object`, no implemented interfaces. No records, enums, annotation types, interfaces, nested/local/anonymous classes or sealed hierarchy. |
| Methods | Directly declared public static, nonnative, nonsynthetic/nonbridge methods. Zero or more required parameters, each exactly Java `long` or `boolean`; result exactly `long` or `boolean`. No `throws` clause, method type parameters, varargs, arrays, reference types or other primitives. Synchronized methods may remain synchronized in the dependency; Fenix does not reimplement their bodies. |
| Overloads | No repeated name among directly declared public/protected methods, even if one descriptor would otherwise be admitted. Do not select the one convenient overload or create an overload abstraction. |
| Other declared members | Any public/protected field, instance method or nested type makes an imported owner unsupported. Constructors are recorded as physical facts but are not exposed as callable declarations. Private/package-private implementation members and `<clinit>` are not exposed. Their bodies are not executed or interpreted. |
| Naming | Package segments must be unescaped ordinary lowercase-starting Ceylon identifiers and legal Java identifiers. Class simple name must match `[A-Z][A-Za-z0-9_]*`; method name `[a-z][A-Za-z0-9_]*`, legal as an ordinary Ceylon lower identifier and Java identifier. Exclude `hash`, `string`, `equals`, `hashCode`, `toString`, and every method name starting `get`, `is` or `set` followed by an uppercase character or `_`. This intentionally rejects a superset of JavaBean cases. No case adaptation, keyword quoting, `$` mangling or bean/property conversion. Source import aliases may use ordinary existing Ceylon alias syntax. |
| Source use | Explicit top-level class imports, optionally aliased, and direct `ImportedClass.method(listedArguments)` calls using ordinary `.`. The qualifier must resolve to that imported class and the method to its admitted declaration. No static nested-member imports or wildcards from Java dependency packages. An unused explicit import is permitted only if its whole owner passes admission. |
| Type mapping | Java `long` ↔ the invocation's real `ceylon.language::Integer`; `boolean` ↔ real `Boolean`, including normal acceptance of `true`/`false` singleton arguments. No numeric narrowing, boxing, null convention, String conversion or user-defined same-name type substitution. |

Validate the **whole accessible surface of each explicitly imported owner**, including unused public methods. This makes unsupported signatures explicit without fabricating `Anything`, `UnknownType`, or incomplete overload sets. Do not reject every unimported helper class in an otherwise valid artifact for having a broad Java API: artifact structural validation is global; semantic owner admission is demand-driven by explicit class imports. An unsupported owner yields an import-site diagnostic naming its first unsupported member(s), JVM descriptor and artifact. Do not publish a partially adapted owner. Private/package-private members do not participate in the Ceylon model; constructors and inherited Object operations cannot be used through the Java-use gate.

All source uses of a loaded Java owner outside the two admitted contexts (import and direct call qualifier) fail explicitly, including constructors, type annotations, inheritance/satisfaction, casts/narrowing, metamodel expressions, callable values, instance/field/property access and alias declarations referring to Java types. This restriction applies to `typecheck.java` as well as compilation. It does not restrict ordinary source/bootstrap Ceylon declarations when no external Java identity is involved. Existing broader source-only checking remains available.

External `void` returns are deferred; existing Ceylon declared-void functions and `print` remain supported. Also defer constructors, instance calls, fields, overload resolution, generics/wildcards, varargs, boxed/null conversions, JavaBean properties, arbitrary Java Strings, public JDK interoperation, Java source input, module-path/JPMS, named Ceylon modules, reusable Ceylon binaries, metadata/ABI design, boxed runtime extraction and stable generated-library ABI. No bootstrap caching or performance redesign.

## Evidence and reader decision

Legacy evidence is pinned to `060c4faecbcf0f334565832354683b4bb1d31e2c`. Paths in this table are relative to that checkout unless marked Fenix. These are inspected source relationships, not a successful build of the legacy loader.

| Source / symbol | Consequence |
| --- | --- |
| `model/src/org/eclipse/ceylon/model/loader/mirror/{ClassMirror,MethodMirror,TypeMirror,VariableMirror,AnnotatedMirror,AccessibleMirror}.java` | The old reader boundary includes owner kind, nesting, superclass/interfaces, visibility, direct members, type parameters, annotations and physical names. JVM method descriptors alone do not supply a correct semantic class. These interfaces are not `javax.lang.model` interfaces. |
| `AbstractModelLoader.addMethod`, `setMethodOrValueFlags`, `setParameters`, `applyTypeMapping`, `getUnderlyingType` | Reference for static/shared flags, containers/scopes/units, parameter models, primitive mapping and physical type information. Long/Boolean use the canonical Ceylon types; `getUnderlyingType` returns **null** for these two, unlike int/short/float/char/String adaptations. Record the exact JVM descriptor separately. |
| `AbstractModelLoader.setExtendedType` (around lines 4463–4512) | A Java class directly extending `java.lang.Object` is modeled as extending the genuine Ceylon `Basic`. This is the legacy unerasure rule, not an invented superclass. Basic already extends Object in the fully checked bootstrap. No Java Object stub is needed. |
| `AbstractModelLoader.isGetter/isSetter`, `addMethod`; `NamingBase` and `JvmBackendUtil` | Java name/bean transformations can change the apparent declaration kind/name. The above name restrictions avoid claiming incompatible plain-method semantics. |
| `model/.../loader/model/{LazyClass,JavaMethod,JavaParameterValue}.java` | Java provenance matters: `isJava()` overrides and the `LazyElement.isCeylon()` marker influence existing model logic. `LazyClass` also pulls `ModelCompleter`, `AbstractModelLoader`, naming/backend helpers and local declarations; `JavaMethod` retains a legacy mirror and local-declaration API. Do not copy these types to satisfy a tiny adapter. |
| `AbstractModelLoader` imports and `loadCompiledModule` | Depends on model CMR `ArtifactResult`/repository contracts, `ModuleManager`, `Versions`/JDK/module utilities, `TypeParser`, many lazy and annotation/bean/field models, mirrors, completers, caches and module/package machinery. Its 6,000+ lines are not an isolated primitive mapper. |
| `compiler-java/.../loader/CeylonModelLoader.java` and `loader/mirror/Javac*` | Depend on relocated javac symbols/context/file managers, LanguageCompiler, PhasedUnits, CompilerModuleManager and artifacts; unsuitable for a public javac reader. |
| `model/.../loader/impl/reflect/ReflectionModelLoader.java` | Still extends AbstractModelLoader; requires ModuleManager, JDKUtils, Java9ModuleUtil, package providers and a `loadClass` provider. Reflection does not remove adaptation or linkage work. |
| Fenix `ModelUtil.isCeylonDeclaration`; `Module.getPackage/getAllVisiblePackages`; `Package.getMembers` | Need real Java provenance and bidirectional package/unit registration. Package members derive from unit declarations; calling `Package.addMember` alone is insufficient. Direct module imports expose shared dependency packages. |
| Fenix `ImportVisitor.importMember`, `ExpressionVisitor` static-reference path and `checkStaticPrimary` | Existing visitors can resolve `Numbers.twice` through class/member declarations with static flags. No parser change or special spelling recognition is required. |

Use public `JavacTask`, `Elements`, `Types` and `javax.lang.model` for Java symbol reading, with a fresh standard file manager and explicit paths. Use the JDK 25 Class-File API for class indexing, classfile headers and raw metadata rejection; this does not require a third-party library. The [JavacTask API](https://docs.oracle.com/en/java/javase/25/docs/api/jdk.compiler/com/sun/source/util/JavacTask.html) exposes analysis and element/type utilities; [StandardJavaFileManager](https://docs.oracle.com/en/java/javase/25/docs/api/java.compiler/javax/tools/StandardJavaFileManager.html) supplies the closeable path boundary. These APIs are supported public APIs despite `com.sun.source` naming; no `com.sun.tools.javac`, exports flags or compiler fork.

Alternatives: raw classfile-only adaptation would suffice for some descriptors but would need its own signature/reference/owner interpretation; retain it as validation support rather than a second semantic reader. Reflection introduces dependency classloading/linkage and still needs all mapping rules. Importing the old loader/mirror closure is disproportionate and reintroduces forbidden infrastructure. The selected public reader is now demonstrated beyond symbol printing: `ModelProbe` translates its real facts to existing Ceylon model classes, runs the unmodified semantic visitors, verifies resolved identities, and emits calls from those ASTs. Its minimal translator is deliberately outside production.

No legacy implementation is newly copied by this investigation. New probe code and the small model adapter follow documented rules; `SemanticBridge` alone uses the existing semantic package for test-seam access and is never shipped. Production integration belongs under `org.eclipse.ceylon.fenix`, apart from edits to existing orchestration entry points. If implementation copies any legacy algorithm, retain the original package/header where applicable and record exact revision/path, extracted symbols and adaptations in `IMPORTS.md`; preserve component license/notice material. Do not silently copy differently licensed JVM backend code. The preferred boundary needs no additional legacy files.

## Explicit local input policy

Inputs are an ordered immutable list of local **class-directory roots or ordinary `.jar` files**. Resolve relative paths against the invocation working directory, canonicalize using `toRealPath`, then use the normalized explicit list for both symbol reading and generated Java compilation. Order is retained for reproducible diagnostics, never used to select a winner for duplicate classes. No launcher classpath, `CLASSPATH`, current-directory fallback, recursive dependency acquisition, wildcard expansion, Maven coordinates, URLs, `.car`, user repositories or environment-based dependency selection.

Index class entries recursively **inside each supplied directory**, not neighboring directories or nested JARs. This is binary-root indexing, not source discovery. Directory roots may resolve through a symlink; reject symlink/reparse entries encountered beneath the canonical root rather than following paths outside it. Reject overlapping directory roots as well as canonical duplicates (including same-file aliases detectable by `Files.isSameFile`). Read only classfiles and relevant JAR metadata; `.java`, Ceylon source, resources and nested archives are not sources or additional roots.

| Condition | Required behavior |
| --- | --- |
| Missing/unreadable input, wrong path kind, non-JAR file | Input error / CLI 2, identifying supplied and resolved path where available. Open/read files rather than relying only on `isReadable`. |
| Bad ZIP, truncated/invalid class, mismatched class internal name vs entry path, duplicate ZIP entry/class name within one root | Input error / 2. Validate class headers before calling the Class-File parser, then force the structure/attributes used by indexing and admission; do not treat parser exceptions as compiler bugs. No JVM bytecode verifier claim. |
| Classfile version | Accept nonpreview versions valid for target Java 25 (major 45–69 and legal minor versions for that major; normal modern minor 0). Reject preview minor 65535, newer majors, illegal header combinations and classfile features the JDK reader cannot decode as input error / 2. Host JDK upgrades must not silently raise the release-25 boundary. |
| Duplicate binary names across roots | Reject all ambiguity before analysis, even byte-identical copies or unused classes. Identify binary name and both roots; no first/last-wins rule or version mediation. |
| Split Java package across roots | Permit within the single dependency group if binary names are unique. |
| Source/binary package conflict | Reject any exact package shared by the user source batch and dependency index, even with distinct class names, as input error / 2. Child packages do not conflict merely by prefix. This avoids `Module.getPackage` source-first hiding. |
| Generated application binary (compilation only) | Reject any indexed dependency definition of exactly `org.eclipse.ceylon.fenix.generated.Program`, including unimported implementation helpers, before emission/publication as a structured DEPENDENCY input error / CLI 2 identifying the binary name and artifact entry. Other binary names in that package remain permitted under the existing rules. Standalone checking does not generate an application and retains its existing Java owner admission. |
| Reserved packages | Reject binary definitions in `ceylon.language` and descendants and in the running JDK's system-module package names (obtain descriptor package sets via `ModuleFinder.ofSystem()`, without user module paths); reject `java.*` regardless. This reserves host platform packages without a javac symbol task; compilation still targets release 25. No replacing bootstrap/JDK symbols. A package matching one of the compiler's own packages is not ambiently visible; no special exemption from collisions. |
| Manifest `Class-Path` | **Reject any nonempty value**, before opening a javac task, including when all linked roots were also supplied explicitly. Empty/absent is allowed. This is intentionally stricter than ignoring it, and is demonstrated by a control where ordinary javac followed a linked JAR. No unsupported option may silently expand roots. |
| Multi-release JAR | Reject `Multi-Release: true` or any `META-INF/versions/` entry. No selecting base entries as though that implements multi-release semantics. |
| Module descriptors | Reject any `module-info.class` in a supplied root, including versioned entries. Reject module-path options. `Automatic-Module-Name` has no semantic effect on these explicitly classpath-only inputs; no automatic/named modules are created. |
| Default-package binary types or names outside the naming subset | May exist as unimported implementation classes; reject an attempt to expose them. No same-package implicit Java lookup. |
| Package annotations / `package-info.class` | Index structurally and inspect for recognizable Ceylon metadata; do not expose as a class or interpret Java package annotations as Ceylon semantics. |

Each supplied root is structurally checked, including unused classes, for conflicts, metadata markers and format policy. Only explicitly imported Java owners receive semantic models. Build their packages in one invocation-local module named `fenix.java.classpath`, version `unversioned`, available, with its language-module pointer set to the freshly bootstrapped language module. The default source module has one nonoptional, nonexported direct import of that module. Each indexed usable package is shared within this explicit group. These synthetic names are internal grouping identities, not filenames, artifact coordinates, Ceylon module versions or JPMS names. Do not add user module descriptors or a user-facing module-graph API.

### Reference closure and JDK visibility

The reader has release-25 platform symbols for internal inspection and generated Java compilation. **No JDK packages/declarations are exposed to Ceylon user source in this milestone.** There is no `--jdk-module` option. `import java.lang { ... }` and `import java.util { ... }` remain unavailable; the dependency index cannot be used to smuggle replacement JDK definitions into the graph. Internal references to Object, System, String and compiler APIs are different from source visibility. Do not claim whole-JDK semantic loading because javac resolves these implementation symbols.

For an admitted owner, the necessary semantic closure is its real direct Object superclass plus the existing Ceylon Basic/Integer/Boolean/bootstrap declarations. No Object method set or Java Object declaration is imported into Ceylon. Verify Object is the platform `java.base` type via `Types.isSameType`, not just a textual superclass spelling. Read the complete accessible declaration surface before adaptation. Resolve superclass/interfaces and public/protected field/method signature types (including array components, type arguments/bounds and declared thrown types) sufficiently to distinguish a **missing reference** from a known but unsupported signature. A missing referenced class is a source-associated `DEPENDENCY` error at the owner import, naming the referring owner/member and unavailable binary name; no `Anything`/Unknown recovery model is installed. Once all references are known, unsupported surface yields `UNSUPPORTED`. A known non-Object superclass or reference signature is rejected, not recursively adapted.

All nonplatform classes needed for that inspected surface must be in the explicit index. Javac lookup alone is not authorization to expose a class: require indexed ownership or an internal platform symbol. Inspect `TypeKind.ERROR`, unavailable element lookups and task diagnostics. The probe's absent return type appears as `ERROR`; do not assume every missing reference will use precisely that representation. Expected symbol-resolution failures become dependency diagnostics, while unrelated implementation exceptions remain internal failures. Do not import javac-internal exception classes.

Private method bodies, bytecode instructions, bootstrap methods, reflection names and arbitrary runtime resources are **not a transitive link analysis**. Their dependencies may be needed at runtime without being needed for Ceylon semantic checking or javac's call signature. The caller supplies those roots at runtime; no constant-pool graph walker or automatic download is implied. Missing runtime-only classes can therefore fail during execution. Document this distinction rather than claiming that compile success establishes a closed runtime dependency graph.

The caller must keep inputs unchanged for the duration of an invocation. Keep canonical origins and class/JAR content fingerprints from validation; recheck before javac and fail as input error if changed. Do not promise atomic snapshot isolation against concurrent external writers. No process-global file-manager/class cache. All resources close on syntax rejection, bootstrap failure, dependency failure, semantic failure and success.

## Model construction and phase integration

Use small **eager real declarations**, derived only from validated Java facts. Do not implement fake methods of AbstractModelLoader, mirror stubs or placeholder supertypes. Separate immutable physical facts from invocation-owned Ceylon models.

1. Validate source/options and dependency inputs/index before semantic analysis. Compilation preserves its full validation-before-original-syntax gate: invalid dependency inputs do not hide behind unsupported source syntax. Parse every source, preserve syntax diagnostics and existing early-return behavior. No language bootstrap or javac symbol task is needed for syntax-rejected input.
2. Identify explicit Java package/class imports from parsed trees against the index; reject Java wildcard/nested/block imports at their source locations. Read and fully validate each selected owner's physical facts. Do this before installing any declarations. Imported classes in other user/bootstrap packages continue through existing behavior.
3. Load the unchanged 200-source bootstrap freshly. Construct default module/source units as today; add the dependency module/packages/units and complete admitted owners **before `SemanticPipeline.declarations` and import lookup**. No lazy Java completion during a visitor.
4. Run the declaration phase; run `ImportVisitor` for all units, then a Java-use admission barrier before the remaining type/expression/refinement/flow phases. Keep source-only visitor ordering otherwise unchanged; do not run imports twice. This gate uses actual scope/import declarations, not an alias spelling allowlist. For a normally named type use the same `Scope.getMemberOrParameter(unit, name, null, false)` lookup underlying `AnalyzerUtil.getTypeDeclaration`; package-qualified syntax uses package lookup. Only identities in this invocation's Java-owner set trigger the extra restriction. Restrict names as above so legacy fallback case transformations are unnecessary. Build parent links in the gate to require an owner reference to be the immediate primary of a member reference which itself is the immediate primary of an invocation; require ordinary `.`, no explicit type arguments, named/spread/sequenced arguments or member-reference values. Reject any external-owner `BaseType` and other type/metamodel positions. Import alias/shadowing tests must exercise this identity boundary. Stop later phases if this gate fails, with `analysisCompleted=false`.
5. Existing visitors resolve the actual methods and check required argument arity/types normally. After successful analysis, validate the resolved invocation target and qualifier identity against the prepared bindings again. No admitted source call is lowered using only the gate's preliminary scope lookup. Missing model information after reported success remains an internal error. Preserve existing semantic diagnostics and codes for ordinary wrong arguments/missing members.

The additional gate is necessary evidence, not optional cleanup: the unguarded experiment accepts `Numbers?` as a parameter type and `value f=Numbers.twice`. It reports a misleading missing-default-constructor error for `Numbers()` because constructor models are deliberately absent. Production must reject these as outside Java interop scope **before** invoking phases that could treat the bounded model as a full constructible Java class. A separate probe stops after the real declaration/import visitors and verifies that scope lookup resolves an aliased owner by identity at this point: exactly one of four references is a direct-call qualifier, distinguishable from construction, a parameter type and a callable reference by its AST parents. This establishes the gate's basic placement/mechanism, not exhaustive admission. Broader existing Ceylon-only code must continue to pass its regressions.

| Model object | Required facts/registration |
| --- | --- |
| Module/package | Fresh group as above, shared packages, available flag, language-module pointer, direct source import. Do not set native/backend-specific language declarations to evade checking. |
| ExternalUnit | Actual binary source label/origin, package, filename/relative/full path, supported backends consistent with current source-batch context; register with package. Origin contains canonical root and entry, not a sibling path. |
| Java class | Existing `Class` subclass with real name/package/container/scope/unit, shared/final true, nonabstract/nonanonymous, no type parameters/interfaces; extended type is the invocation's actual `Basic` from the verified Object mapping. `isJava=true`, erased-type-arguments Java behavior. Implement the already imported `LazyElement` provenance contract honestly as eager/loaded/nonlocal/non-Ceylon; it does not require lazy loading. A true local setter request is rejected. Preserve base model equality conventions (`getModelClass` as in legacy LazyClass) without using equality as a replacement for identity bindings. |
| Java method | Existing `Function` subclass with `isJava=true`; actual class container and scope, same ExternalUnit; shared/static/unboxed true; no overload/abstraction/formal/default/native/actual/unchecked-null flags. Refined declaration self, visible scope set. Exact Ceylon primitive return type, `declaredVoid=false`. |
| Parameters | One first `ParameterList`, positional supported, **named unsupported**. Each parameter has declaration=method, model=a Java `Value`, with matching name, unit, scope/container, initializer-parameter link, primitive type and unboxed flag. No defaulted/sequenced/at-least-one behavior. Register values as method members. Parameter metadata names may be used for diagnostics; otherwise deterministic `arg0` etc. Named calls stay unsupported regardless of `-parameters`. |
| Membership | Add classes/methods to their ExternalUnit declarations and members to the proper class/function. Register units and invalidate package member caches after adding top-level declarations. Use `ModelUtil.setVisibleScope`. No user declarations leak into bootstrap. |
| Type and physical binding | Use actual bootstrap Integer/Boolean types; do not mutate shared Type instances to attach descriptors. For canonical long/boolean keep `underlyingType=null`, matching legacy. Store owner binary name, actual method name, descriptor and primitive parameter/result vector in a separate immutable target, keyed by **Declaration identity**. Keep origin/fingerprint there or in the same invocation's fact table. |

Build all immutable Java facts while the javac task/file manager is open; close it before returning. No `Element`, `TypeMirror`, task, classloader, file object or lazy completer escapes into the Ceylon graph/results. Close JAR streams and directory walks with try-with-resources. Each check/compile rebuilds models and bindings; no sharing of mutable bootstrap, Java or source graphs. Restore TypeCache and recursion-depth state through the current finally paths. No in-process concurrency guarantee is added.

## API and CLI

The record/kind definitions below describe the closed Milestone 4 contract. Approved [spec 005](005-java-text-effects.md) extends the parameter/result kinds to String inputs and void results, replacing `JavaPrimitive` with separate exact kind enums; high-level API and CLI behavior remain.

Keep `SourceUnit`, `CheckedUnit`, parser APIs, old checker call and existing two-argument compile options source-compatible. New value types live in `org.eclipse.ceylon.fenix.interop`:

```java
public record JavaDependencyInputs(List<Path> classPath) {
    public static JavaDependencyInputs empty();
}
public enum JavaPrimitive { LONG, BOOLEAN }
public record JavaStaticTarget(String binaryOwner, String methodName,
                               String descriptor,
                               List<JavaPrimitive> parameters,
                               JavaPrimitive result) {}
public final class JavaBindings {
    public static JavaBindings empty();
    public List<Path> classPath(); // validated canonical roots, immutable
    public boolean isOwner(Declaration declaration); // identity
    public Optional<JavaStaticTarget> staticTarget(Declaration declaration); // identity
}
public final class DependencyInputException extends IOException {
    public List<Diagnostic> diagnostics();
}
```

`JavaDependencyInputs` snapshots its list and rejects nulls; empty means **no external Java visibility**. No I/O in its constructor. Targets/bindings expose no mutable maps; only the loader can populate an invocation's bindings, preserving IdentityHashMap semantics (do not use Map.copyOf to change key comparison). All parameter/path lists are snapshots. Paths supply neither versions nor module identities.

Extend the existing APIs:

```java
// CeylonTypechecker: original method remains, equivalent to empty dependencies,
// with its original no-checked-exception contract.
public static TypecheckResult check(List<SourceUnit> sources);
public static TypecheckResult check(List<SourceUnit> sources,
                                    JavaDependencyInputs dependencies) throws IOException;

// TypecheckResult gains bindings; retain its current three-argument constructor,
// delegating to JavaBindings.empty(). Models remain mutable and invocation-owned.
public record TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics,
                              boolean analysisCompleted, JavaBindings javaBindings) {
    public TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics,
                           boolean analysisCompleted);
    public boolean successful();
}

// Same package as current JvmCompileOptions; retain its existing two-argument constructor.
public record JvmCompileOptions(EntryPoint entryPoint, Path outputDirectory,
                                 JavaDependencyInputs javaDependencies) {
    public JvmCompileOptions(EntryPoint entryPoint, Path outputDirectory);
}
// CeylonJvmCompiler.compile(List<SourceUnit>, JvmCompileOptions) throws IOException unchanged.
```

This does not promise compatibility with already compiled clients of a changed record; rebuild local clients. No stable library ABI is being introduced. Internally prepare/index inputs once per invocation and pass the same prepared object through checker and compiler; an internal overload/helper for this is appropriate, not a public user callback or arbitrary model injection API. It must not permit reuse of semantic graphs across invocations. Failed/preflight results expose empty bindings, no usable partial Java graph. A completed analysis with ordinary source errors may retain owned bindings for inspection, but is never lowerable.

```text
typecheck.java [--ast | --types] [--source-root <directory>]
               [--java-dependency <jar-or-class-directory>]... <file.ceylon>...
compile.java --out <new-directory> --entry <function-or-package::function>
             [--source-root <directory>]
             [--java-dependency <jar-or-class-directory>]... <file.ceylon>...
```

`--java-dependency` is repeatable; each occurrence consumes exactly one local path, including paths with spaces when shell-quoted. It accepts neither path-separated lists nor `*`, empty values or module coordinates. Other option repetition rules remain unchanged. The compiler launcher's `--class-path` continues to carry the compiler's five JARs only. Missing value/unknown flag is usage error 2. `parse.java` acquires no dependency option and continues to accept unresolved imports as syntax.

Append `DEPENDENCY` to `Diagnostic.Origin`. Keep escaped `path:line:column: error|warning: message` formatting and 1-based UTF-16 positions; unknown positions are zero internally / `?` in CLI. Root errors use the root or `root!entry` label. Import/member errors have the user's source location and include the physical origin and member descriptor in the message. Sort with existing deterministic ordering. Do not print raw javac messages directly to stdout or leak an apparently successful summary after a dependency failure.

| Exit | Meaning |
| --- | --- |
| 0 | Semantic success / successful publication / standalone help. Checking success text must no longer say source-only when dependencies are supplied. |
| 1 | Syntax, ordinary semantic, unsupported Java owner/use/signature, missing imported declaration/package, missing referenced signature class, entry or scalar admission/codegen diagnostic. No application output published. |
| 2 | Invalid options/API shape, invalid/missing/unreadable/changed dependency root, bad classfile/JAR/version/metadata policy, duplicates/package conflicts, source/output I/O. DependencyInputException carries structured diagnostics for dependency input errors; ordinary IOException retains existing CLI I/O handling. |
| 3 | Damaged bootstrap, missing full JDK compiler, unexpected reader/adapter/visitor/emitter exceptions, generated javac rejection after validated admitted input (retain diagnostic staging as today). Do not blanket-catch RuntimeException as a user dependency error. |

Examples of stable diagnostic content (exact prose may improve without losing these facts): `demo.Numbers.twice(J)J`, the root/entry, an explicit unsupported reason; `missing referenced class absent.Gone in broken.Uses.missing()Labsent/Gone;`; `duplicate binary name demo.Numbers in <root1> and <root2>`; `JAR manifest Class-Path is unsupported; supply a JAR without this attribute and list dependency roots explicitly`. Do not advise adding a Ceylon module descriptor or downloading anything. Update the existing `AnalyzerUtil.importedPackage` guidance to include explicit Java dependencies without claiming arbitrary Java support.

## Backend integration

`ScalarLowering.originalSyntax` currently excludes qualified member/type expressions; `allowedImport` permits only batch functions and selected bootstrap declarations; `call` accepts only BaseMemberExpression calls to source functions/print. `ScalarIr.Expr` carries internal operations, and `JavaEmitter.expression` renders only them. `CeylonJvmCompiler` currently uses an empty javac application classpath. These are the specific extension points; keep publication and scalar arithmetic/string rules intact.

1. Extend the original-syntax allowlist with the necessary `BaseTypeExpression`, `QualifiedMemberExpression` and ordinary `MemberOp` nodes, without pretending syntax alone establishes Java support. All previously rejected ordinary member syntax must still fail typed admission (it may now fail later). Preserve full source/dependency validation and syntax-error early return. Do not broaden the language grammar.
2. Permit imports only when `checked.javaBindings().isOwner(importedDeclaration)` or already allowed by spec 003. Do not allow all imported classes or all `isJava` declarations. Java wildcard/nested imports are rejected by the semantic integration boundary, even unused.
3. Extend typed call lowering for a QualifiedMemberExpression that is a resolved static method reference; require its direct BaseTypeExpression qualifier to resolve to the recorded owner and the target declaration to be an identity key in the invocation's bindings. Validate descriptor/primitive vector, argument count and return carrier. Ordinary source calls/print still follow their current paths. All scalar argument expressions are lowered in order once. External calls may be used as scalar expressions or discarded call statements. No arbitrary member operator, instance qualifier or callable reference.
4. Add an explicit IR external-static-call operation with a **typed target payload**, e.g. `ExternalTarget(binaryOwner, methodName, descriptor, parameters, result)`. Extend Expr with an optional target (existing constructors default null), or use a dedicated expression record; enforce that only this operation carries a target. Do not put `owner.method` strings into the existing internal function binding field or forward AST/source identifiers to emission. Preserve source locations for mapping.
5. Validate binary owner/method identifiers against indexed physical facts and the naming policy before emission. Emit a fully qualified `demo.Numbers.twice(<long expression>)` from that target, not Ceylon import spelling. No Java import statements are needed; Ceylon aliases do not change the physical target. Same-name user functions and different Java owners must remain distinct. Generated source-function, local and parameter bindings use `$bN`: `$` is legal in a Java identifier but cannot start an admitted dependency package segment, so these bindings cannot shadow the first segment of a fully qualified external call. Physical Java owner/member names and the admitted naming policy are unchanged.
6. Java evaluates the static arguments left to right once; emit a single invocation preserving the lowered operand order and parentheses. Exact long/boolean signatures need no boxing/casts/narrowing or overload strategy. Nested calls and Boolean short circuiting retain spec 003 behavior. Dependency class initialization occurs normally on first **runtime** use, never while checking or compiling.
7. Pass the same validated canonical root list used for semantic facts into the generated-Java file manager CLASS_PATH; recheck input fingerprints before use. Keep SOURCE_PATH, ANNOTATION_PROCESSOR_PATH and MODULE_PATH explicitly empty, no source discovery, `--release 25`, `-proc:none`, `-implicit:none`, UTF-8. Apply the same isolation to the symbol-reader task, using an in-memory empty anchor compilation unit if needed. Do not supply user Java sources to either task. A nonempty sourcepath is not needed to read binaries. The [javac documentation](https://docs.oracle.com/en/java/javase/25/docs/specs/man/javac.html) distinguishes source lookup, implicit generation and processing; `-implicit:none` alone is not a source-discovery barrier.
8. Close file managers before output publication. Leave `OutputPublication`, its bounded retries, destination protections, cleanup and retained-internal-javac-failure staging unchanged. No application output on dependency/semantic/admission failures. Do not catch/retry the whole compilation to mask errors.

Generated application output contains only its generated source/classes/source map; dependencies and compiler libraries are not copied there. Ordinary `jar` can package application classes, but launch with `java -cp "app.jar;<dependency roots>" org.eclipse.ceylon.fenix.generated.Program`; `java -jar` does not combine an extra `-cp` with that JAR's classpath. Do not generate a manifest dependency list. On Unix the separator is `:`. Omitted runtime dependency produces the JVM's nonzero failure (the probe observes `NoClassDefFoundError: demo/Numbers`); there is no Fenix downloader/runner/error remapping. Runtime bytecode/resources may require additional explicit roots beyond the signature closure.

## Compiled Ceylon is a separate boundary

A Java method descriptor cannot reconstruct Ceylon unions/intersections, defaulted or sequenced parameters, top-level declaration wrappers, reified arguments, name mangling, module versions or calling conventions. The 003 metadata experiment recovered TypeInfo on an erased Object method; it did not validate a reusable binary round trip. Renaming `.car` to `.jar` does not establish compatibility.

Before any Java semantic adaptation, inspect raw runtime-visible/invisible annotations on classes, fields, methods, parameters, type uses and package descriptors in every explicit root. Reject the root as unsupported compiled Ceylon input / exit 2 if an annotation descriptor belongs to `org/eclipse/ceylon/compiler/java/metadata/` or the recognizable earlier `com/redhat/ceylon/compiler/java/metadata/` namespace. Report the exact marker and entry. This conservative namespace rule includes Ceylon, TypeInfo, Module, Package, Method, Attribute, Ignore and Name without requiring annotation classes on the compiler classpath. Never load annotation implementations. Do not silently honor Ignore or treat the remaining public JVM methods as plain Java. Reject `.car` as an input format independently.

Other annotations are not a source of new semantics for exact primitive signatures; they are neither executed nor imported. Raw metadata detection must work even if referenced annotation classes are absent. It is not detection of deliberately stripped/obfuscated Ceylon metadata, and unmarked bytecode alone cannot prove language origin. No legacy metadata writer, ABI compatibility promise, named Ceylon module resolver, language runtime JAR or reusable generated-library contract is added.

## Small implementation sequence and acceptance

Each step is intended to be a reviewable Sol Medium work unit with focused tests and a runnable result. Do not start a broad loader port when a boundary fails.

1. **Input policy and physical facts.** Add immutable inputs, canonical index, duplicate/format/metadata checks and a public-JDK reader returning detached facts. Test dirs/JARs, missing references, malformed/version/manifest/MR/module inputs and absence of ambient/source lookup. Keep production checker/CLI behavior unchanged until this component passes.
2. **Model adaptation and admission.** Add eager Java class/method/parameter models and identity bindings. Wire explicit imports, the import-phase/use-admission barrier and the new checker overload/result constructor. Test the exact acceptance source, Boolean combinations, actual AST target/parameter/type identities, Basic/Object relationship, fresh invocation state, source-only regressions, and rejection of every excluded Java use. Deliver a callable checker API with no backend expansion yet.
3. **External call lowering.** Add the narrow syntax/typed admission, typed IR target and Java emission. Feed validated roots to javac; preserve publication. API compile/run tests use separately compiled fixture roots and separately launched JVMs. Verify generated bytecode has the expected `invokestatic` owner/name/descriptor and no bundled dependency classes.
4. **CLI and documentation.** Add repeatable `--java-dependency` to checker/compiler with shared parsing/validation and correct 0/1/2/3 handling; keep parser unchanged. Document actual commands in README only after implemented. Keep staging at five JARs and no new external dependency. Update IMPORTS only if code is actually copied, and PLAN/spec with observed implementation results.
5. **Acceptance and handoff for independent review.** Run full existing regressions, clean offline generation/compilation and copied-distribution command/compile/run probes. Record counts and limits, without disabling tests or claiming independent closure from implementation validation. Publication fix review remains a separate status item.

Required behavioral matrix:

- Generated bindings: local and parameter calls through dependencies in packages such as `b1`/`b2` compile and run with output 42, for directories and JARs. Direct imports of the generated Program binary and hidden helpers with that binary name fail compilation with structured dependency-input diagnostics, exit 2 and no output; other classes in its package still compile and run.
- Directory and JAR: exact Numbers example typechecks, compiles and prints 42; compiler and application launcher classpaths are separate. Repeat with a path containing spaces, class import alias, two distinct owners sharing a method name, two roots splitting a Java package, and reversed root/source order.
- Boolean results/parameters, mixed `boolean,long,long` signature, zero arguments, nested calls, discarded result, Integer min/max and wraparound through Java long, short-circuit operands and a mutable counter proving left-to-right single evaluation. Preserve all existing scalar/source checking tests.
- Wrong type/arity and nonexistent method retain frontend diagnostics; named arguments, callable references, constructors, Java class annotations/types/inheritance/metamodel uses, static imports, wildcard imports and unsupported unused imported owners fail explicitly. A same-spelled local Ceylon declaration must not acquire Java behavior. Test alias/shadowing around the pre-expression gate.
- Every excluded signature/member/owner family, especially overload with one admitted member plus one unsupported member, JavaBean-style names, int/short/void/String/boxed types, arrays, throws, generics, superclass/interface closure and fields. Verify no fake or partly installed model is returned and no unexpected visitor crash.
- Dependency absent and launcher-only dependency fail; explicit roots succeed. Corrupt ZIP/class, future/preview class version, unreadable/locked input, duplicate roots (including aliases/overlap), duplicate binary names, source/binary package conflicts, reserved JDK/bootstrap packages, MR and module descriptors fail with expected paths/origins/exits. Unrelated unimported helper APIs do not become semantic failures.
- Missing signature class is diagnosed distinctly from a resolved but unsupported signature. Missing bytecode-only helper is documented/tested as a runtime linkage failure, without a false full-closure claim. A throwing initializer does not execute during indexing/loading/checking/javac; executing a call can initialize it normally.
- Nonempty manifest Class-Path is rejected before either javac task, even if linked roots are explicit. Source-only dependencies alongside classfiles are never discovered or emitted; hostile annotation processor service registrations on both launcher and dependency classpaths never execute. Do not read sibling checkout or user repositories. OS-level network denial remains a separate validation claim.
- Legacy metadata markers (including TypeInfo without Ceylon, invisible and member/parameter annotations, absent annotation classes) reject. A plain unannotated Java utility JAR remains usable. No claim about stripped metadata.
- Repeated success/failure/check/compile calls rebuild all models, preserve TypeCache cleanup and release JAR/file handles. Dependency failure cannot publish partial output. Retain existing output-publication race/retry/internal-javac staging regressions, without reopening their independent review in this implementation report.

### Reproducible commands

**Executed investigation**, requiring already provisioned/staged Fenix libraries:

```powershell
pwsh -NoProfile -File specs/experiments/004-java-interop/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

This compiles durable fixture/probe sources with javac, builds a JAR with jar, runs the real semantic adapter and tiny AST emitter, and launches each generated application separately. It also expects the **current production checker to fail** when the JAR appears only on its launcher classpath. It uses no legacy sources at execution time. Full results and limitations are in the experiment README.

**Production acceptance** (choose a fresh output suffix):

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
$trial = 'build/acceptance-004-example' # choose a new directory on rerun
New-Item -ItemType Directory -Force "$trial/dependency" | Out-Null
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$trial/dependency" `
  specs/experiments/004-java-interop/fixtures/demo/Numbers.java
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$trial/numbers.jar" -C "$trial/dependency" .
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java `
  --java-dependency "$trial/dependency" specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java `
  --java-dependency "$trial/dependency" --out "$trial/dir-app" --entry run `
  specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/dir-app/classes;$trial/dependency" `
  org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java `
  --java-dependency "$trial/numbers.jar" specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java `
  --java-dependency "$trial/numbers.jar" --out "$trial/jar-app" --entry run `
  specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/jar-app/classes;$trial/numbers.jar" `
  org.eclipse.ceylon.fenix.generated.Program
```

Each successful launch must print only 42 and exit 0. Check `$LASTEXITCODE` after each command in an automated runner. Follow with copied-five-JAR CLI isolation, new negative tests and the existing full regression commands; do not substitute the experiment for production acceptance.

## Remaining uncertainty and material decisions

The central feasibility question is resolved for this bounded primitive surface: real binary facts can be adapted without the old loader closure, and the existing frontend resolves a static call. Experimentally demonstrated: dir/JAR, aliases, long/boolean, nested argument order, no loading-time initialization, explicit runtime linkage, canonical conflicts, manifest/source isolation controls and missing signature symbol. At specification time the complete validator, early-use gate, metadata rejection, resource/error lifecycle, CLI exits, typed backend integration and regression acceptance were production obligations; their implemented evidence is recorded below.

The early gate's scope/identity lookup at that phase boundary was first demonstrated experimentally; production type-position, metamodel, alias/shadowing, direct-call and failure integration tests now validate the boundary described in the implementation record. The experiment does not implement a complete admission gate. Public-JDK diagnostics for additional malformed or partly missing signatures may vary; adapt only known dependency failures and keep unknown exceptions visible. No other-platform, newer-host-JDK, full Java/Ceylon compatibility, concurrency or OS-enforced network-isolation claim. Private runtime dependencies are not statically linked.

Chosen narrow decisions are explicit: final utility owners with whole accessible-surface admission; long/boolean only; established Object-to-Basic mapping; one unversioned classpath group; no user-visible JDK declarations; rejection of manifest expansion, MR and module descriptors; Ceylon metadata rejected. These fit the requested milestone and avoid a wider object/type/runtime commitment. A need for constructors, inheritance, nonfinal owners, reference types, overloads, user JDK APIs or named modules is a separate scope discussion with a concrete failing use case. Do not weaken diagnostics, fabricate types or import AbstractModelLoader to make that expansion appear routine. Reusable Ceylon metadata/ABI and runtime extraction remain separate design work.


## Implementation record and acceptance (2026-10-31)

**Implemented and validated; independent review pending.** Production code lives under `typechecker/.../org/eclipse/ceylon/fenix/interop`, with narrow changes to the existing semantic orchestration, scalar IR/lowering/emitter, generated-javac classpath and checker/compiler CLIs. No new external dependency/subproject or legacy implementation import was needed; IMPORTS is unchanged. Existing API overloads and constructors retain empty-dependency behavior. No grammar, bootstrap sources, language semantics or publication-retry logic changed.

The physical index validates every root/class, including unused entries, while public javac facts are detached only for explicitly imported owners. Complete owner admission precedes all model installation. Each invocation receives a fresh language bootstrap, real eager Java declarations and private identity maps. The import barrier runs before type/expression phases; source-only checking remains broader. Physical names/descriptors and primitive vectors are immutable typed payloads, validated independently of source alias spelling. Both javac tasks use validated canonical roots and explicit empty source/module/processor paths, release 25 and disabled processing. Rechecking class/JAR fingerprints precedes generated javac; no dependency class is bundled or initialized during compilation.

Reproduction and all observed evidence, including unsuccessful development validation, are recorded in [PLAN section 4.3](../docs/history/milestone-04-java-interop.md#43-production-implementation-and-acceptance-2026-10-31). Main executed commands:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
.\gradlew.bat clean check :cli:prepareCompiler --parallel --max-workers=3 --offline --console=plain
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

Final clean result: **155 passed, zero failures/errors/skips** (**93 frontend, 33 JVM, 29 CLI**), **2m 19s**, all **24 tasks executed**. This includes all previous 94 tests and 61 new cases. Logs/totals: `build/interop-implementation/final-clean.log` and `test-totals.csv`. The existing JVM acceptance script also passed its earlier clean 154-test suite and ordinary scalar class-directory/JAR execution; final validation includes the added malformed-signature regression. A supplementary production CLI probe confirms invalid generic Signature attributes now exit 2 rather than being misreported as missing symbols.

Production interop acceptance passed **37 processes**, exit 0, using copied five-JAR distributions and scripts, fresh homes, and time-bounded JDK processes. Final evidence: `build/acceptance-java-interop/20261031-103539-08311779/`, plus `build/interop-implementation/final-production-acceptance.log`. Candidate directory and ordinary JAR typecheck/compile/run each print **42**. Alias/Boolean/order output is **42, true, true, 42, 12, 3**. Application JARs launch with explicit runtime classpaths. Omitting the runtime dependency fails with `NoClassDefFoundError: demo/Numbers`; javap confirms the physical invokestatic; dependencies are absent from application output. The exact README Numbers-only fixture commands also passed for both formats (`build/java-example`, `build/interop-implementation/readme-example.log`). These paths exercise the production backend, never ModelProbe's translator.

| Acceptance concern | Production evidence |
| --- | --- |
| Canonical dirs/JARs, format/version/conflict/manifest/metadata policy, detached facts, signatures and handle release | JavaInputsTest, JavaMetadataTest and JavaPolicyTest; locked-JAR/reparse and manifest CLI probes |
| Real Java provenance, Basic/Object and primitive identities, fresh models, identity bindings | JavaCheckingTest; resolved declarations inspected in the actual checked AST |
| Alias/shadowing, early type/constructor/metamodel/callable/named-use rejection, ordinary argument/member errors, no JDK visibility | JavaCheckingTest and JavaDependencyCommandTest; unsupported-result bindings stay empty |
| All excluded owner/member/signature/name families, no partly installed owner, unimported helper tolerance, missing signature closure | 41 dynamic owner exclusions plus raw synthetic-member and missing superclass/interface/field/array/generic/throws tests |
| Primitive execution, zero/mixed/Boolean calls, aliases, same names, split packages/reversed orders, evaluation order, overflow, explicit runtime linking | JavaInteropCompilerTest; separate JVMs and physical bytecode assertions |
| Initialization/runtime-only missing helpers, changed inputs and no failed output | JavaInteropCompilerTest; throwing initializer runs only in the application JVM |
| Repeatable CLI paths/exits, copied distribution, hostile processors, launcher/source isolation, syntax-only parser | JavaDependencyCommandTest and scripts/verify-java-interop.ps1 |
| Historical semantics, source failures, publication protections, cleanup and retained internal-javac staging | All original 94 tests retained and passing; no publication implementation/assertion edits |

One intermediate full run failed an unchanged deterministic publication assertion after a broad test-temp environment change exposed an extra native access denial. The broad change was removed; new tests alone use workspace-local temporary factories, and existing environments/assertions were restored. The failed log is retained, followed by a passing ten-test focused run and the final clean 155-test result. This is Milestone 4 implementation validation; it does not reopen or replace the separately passed independent review of publication fix c564a5b.

There are no intentional deviations from the specified supported surface. Runtime-only dependencies still require explicit caller linkage; content rechecks are not atomic snapshots. Raw metadata namespace detection cannot identify stripped/obfuscated Ceylon origin. Windows/JDK 25 is the executed platform; newer hosts, other platforms, concurrency and OS-enforced network isolation are unestablished. General Java/JDK types, constructors/instance members, overloads/generics/reference conversions, JPMS/named Ceylon modules and reusable Ceylon binaries remain outside scope. Independent Milestone 4 review remains pending; the publication fix's independent review has separately passed (PLAN section 3.13).


## Review-fix record: package shadowing and generated binary collisions (2026-10-31)

**Fixed and implementation-validated; independent review pending.** The independent 155-test baseline did not cover these cases. PLAN [section 4.4](../docs/history/milestone-04-java-interop.md#44-milestone-4-review-corrections-generated-names-and-binary-collision-2026-10-31) records the full commands, evidence and unsuccessful harness assertion.

- ScalarLowering uses `$bN` for generated function/local/parameter bindings, which cannot match admitted lowercase-starting package segments. Local `b1` and parameter `b2` regressions each compile/run with output **42** for a directory and ordinary JAR. Physical JVM targets and the admitted Java surface are unchanged.
- The compiler rejects the exact generated application binary `org.eclipse.ceylon.fenix.generated.Program` from the complete prepared dependency index, including unimported helper entries, before syntax/semantic analysis, emission or staging. DependencyInputException carries a DEPENDENCY error identifying the binary and canonical artifact/class entry; the existing compile CLI handler returns **2** with no output/publication. The check does not reserve its package or alter checker-only owner admission. Other supported classes in that package compile/run as 42.
- Four new JVM tests and one CLI test cover both fixes, direct and hidden collision usage, directory/JAR inputs, structured errors, no emission/staging/publication, and the same-package positive control. Before the code correction, three of the four selected JVM tests failed; after it, all five focused tests passed.

Executed acceptance:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The first runner performed a full clean offline build (`clean check :cli:prepareCompiler --offline --console=plain`): **160 passed, zero failures/errors/skips**, **93 frontend / 37 JVM / 30 CLI**, **4m 55s**, 24 tasks executed. Its production scalar directory/JAR/Hello/dependency/locked-source checks also passed. Evidence: `build/m4-review-fixes/full-offline-jvm.log`, `test-totals.csv`, `build/acceptance-jvm/20261031-110117-29047072/`.

The expanded copied-distribution interop runner passed **59 processes**, exit 0: both binding cases print **42** in both formats, and all four direct/hidden collision commands return **2** with the binary/artifact diagnostic and no output. Existing interop acceptance remains included. Evidence: `build/acceptance-java-interop/20261031-110429-034718b7/` and `build/m4-review-fixes/production-interop-final.log`. An earlier runner assertion compared a mixed-slash supplied JAR path with the correct canonical diagnostic path; canonicalizing the expected path fixed the harness. That unsuccessful run is retained separately; no production change, compilation retry or weakened assertion was used to hide an error.

Publication implementation and existing tests/assertions are unchanged. No dependencies, legacy code or semantic surface were added. The namespace separation depends on the current admitted naming rules; collision detection covers explicit compile-time index entries, not arbitrary extra runtime roots or a transitive bytecode-body closure. Existing platform/runtime/ABI limits remain. Independent review of Milestone 4, including these fixes, is pending; publication fix c564a5b retains its separate passed review.

## Follow-up review fix: generated Java type capture (2026-10-31)

**Implemented; independent review pending.** The two fixes above remain intact. An independent 160-test/59-process baseline missed unimported same-package `String`, `AssertionError`, `java`, and external-package-prefix helper classes. These helpers remain permitted under the admitted dependency contract.

Java qualification alone does not force a package interpretation: a visible type can capture a qualified name's prefix under [JLS 6.5](https://docs.oracle.com/javase/specs/jls/se25/html/jls-6.html#jls-6.5). Consequently, qualifying the main parameter and epilogue fixes only the simple-name cases. Imports alone also fail to provide distinct aliases for multiple external owners sharing a simple name.

The chosen strategy keeps one Program and canonical physical references. JavaEmitter qualifies String and AssertionError and records all emitted platform/external types. GeneratedJavaFileManager wraps the existing standard file manager using the public [JavaFileManager API](https://docs.oracle.com/en/java/javase/25/docs/api/java.compiler/javax/tools/JavaFileManager.html). For generated javac only, CLASS_PATH listing and direct type lookup exclude types whose binary name matches a canonical package prefix, or whose name in the generated package matches the first package component of a referenced type. This removes the capturing `generated.java`/`generated.demo` symbols without rejecting their artifacts. Other locations, output paths and publication are delegated unchanged. The standard manager remains scoped/closed exactly as before.

This is a generated-source symbol isolation rule, not a new admission restriction: all roots retain complete indexing, metadata/format/conflict checks, fingerprint rechecks and unchanged runtime linkage. No admitted owner is hidden, because admitted package components start lowercase and owner simple names start uppercase. No extra generated binaries or package reservation is needed. The alternative of separate per-owner bridge compilation units was presented before implementation; it would require extra output classes, mapping and binary reservations. The chosen rule avoids that expansion.

Durable directory/JAR compile-and-run regressions cover all four reproduced cases (each prints 42), plus same-named physical owners in multiple packages, the generated-package owner control, platform String results and the large-concatenation StringBuilder path. The external-prefix case additionally invokes the helper from dependency bytecode at runtime. Existing binding-name and exact-Program input-error regressions remain unchanged. The acceptance script adds all four cases to the copied-distribution production CLI path.

Commands from Fenix, with session-local JAVA_HOME selecting verified Temurin 25.0.4.1+1-LTS (Gradle 9.2.1, dependency pins unchanged):

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*JavaInteropCompilerTest' :cli:test --tests '*JavaDependencyCommandTest' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

Before the fix the four minimal new tests failed all four cases (`build/review-m4-followup-before-durable.log`). The final focused selection passed 14 JVM and 2 CLI tests, with the CLI task up to date from the initial focused success; **1m 1s**, `build/review-m4-followup-focused.log`. PLAN section 4.5 records the initial focused command/result and full validation evidence.

The unchanged verify-jvm runner passed one clean offline `clean check :cli:prepareCompiler --offline --console=plain`: **165 tests, zero failures/errors/skips** (**93 frontend / 42 JVM / 30 CLI**), **5m 23s**, all 24 tasks executed. Its scalar directory/JAR, Hello, java.base inspection and locked-source checks passed. Evidence: `build/review-m4-followup-full-offline.log`, `build/review-m4-followup-test-totals.csv`, `build/acceptance-jvm/20261031-112549-602c45dc/`.

The production copied-five-JAR runner passed **83 processes**, exit **0**: all previous 59 processes plus 24 new ones. All four collision cases compile and print **42** with both directories and JARs; existing binding-name and exact-Program regressions, runtime linkage, processor/source/manifest isolation, locked/reparse inputs and handle-release checks pass. Evidence: `build/review-m4-followup-production-interop.log`, `build/acceptance-java-interop/20261031-112625-f62d4e95/`. No test disabling, assertion weakening, concealed compilation retries or publication changes occurred. After final focused success, the full suite and production runner each passed on one execution. No sibling checkout, Ceylon installation or repository is needed by the copied distribution; OS-enforced isolation remains untested.

Limits: the proof relies on the current lowercase-package/uppercase-owner contract and closed emission recording every type reference. Broader naming, richer Java signatures or additional generated classes require revisiting isolation. This is not a general Java namespace transformation or a static runtime-body/linkage closure. Existing platform, concurrency, runtime-root and ABI limits remain. Independent Milestone 4 review is pending; publication behavior and its separately passed review are preserved.

## Final review fix: indexed owners obstructed by package-prefix helpers (2026-10-31)

**Implemented; independent review pending.** The 165-test / 83-process independent baseline lacked a default-package `demo` helper alongside `demo.Numbers` and a helper `alpha.demo` alongside `alpha.demo.Numbers`. Each helper remains permitted and must not turn an indexed readable owner into a missing-reference error. Generated-javac filtering occurs after checking and cannot correct this reader failure.

JavaSymbolReader resolves an indexed top-level owner through Elements.getPackageElement and its enclosed TypeElement members, selecting the exact Elements.getBinaryName. It avoids Elements.getTypeElement's qualified-name interpretation across ambiguous type/package prefixes. Signature-closure validation consumes the already resolved DECLARED mirror and binary name, retaining ERROR-type detection and explicit index membership for unnamed-module symbols, without a second qualified-name lookup. Public JDK APIs, detached immutable facts, invocation-local symbols, explicit paths and closeable resource scopes are preserved. No helper filtering/reservation/rejection, fake model, new semantic surface or publication change is involved. Existing generated-javac isolation, internal binding names and exact Program preflight remain unchanged.

Two durable JVM tests separately compile owner/helper sources, assemble each dependency root and check/compile a Ceylon unit in package `app`. Both prefix depths run against directories and JARs; separate JVMs print 42 through Numbers.answer(), whose dependency bytecode reflectively invokes the helper. A durable reader test covers an existing unsupported reference signature and the same signature with its referenced class removed, for both formats, checking the missing-versus-unsupported distinction and JAR release. The signature control passed before the fix; the two owner regressions failed before the fix. No test reads disposable review fixtures.

Executed commands and results, including the two pre-fix commands, are recorded in [PLAN section 4.6](../docs/history/milestone-04-java-interop.md#46-milestone-4-final-review-finding-package-prefix-helpers-in-symbol-reading-2026-10-31). After the correction this focused command passed **25 tests**, zero failures/errors/skips, **1m 26s**:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*JavaInteropCompilerTest' :typechecker:test --tests '*JavaInputsTest' :cli:test --tests '*JavaDependencyCommandTest' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1
pwsh -NoProfile -File scripts/verify-java-interop.ps1
```

The unchanged verify-jvm runner passed one full clean offline build: **168 tests, zero failures/errors/skips**, **94 frontend / 44 JVM / 30 CLI**, **5m 28s**, all **24 tasks executed**. Scalar directory/JAR execution, Hello, java.base inspection and locked-source checks also passed. Evidence: `build/review-m4-prefix-full-offline.log`, `build/review-m4-prefix-test-totals.csv`, and `build/acceptance-jvm/20261031-114801-3542e618/`.

The expanded copied-five-JAR production runner passed **115 processes**, exit **0**, retaining all previous 83 and adding 32. For both prefix depths and directory/JAR formats, checking/compilation succeed and separate JVMs print **42** through runtime helper invocation. Missing signature classes still yield the expected `missing referenced class demo.Value` / `alpha.demo.Value` diagnostic in `api.Missing.answer`, checker/compiler exit **1**, and no output application. Successful and failed-read JAR handles are released. Earlier generated-code shadowing, exact-Program collisions and all previous runtime/isolation controls pass. Evidence: `build/review-m4-prefix-production-interop.log` and `build/acceptance-java-interop/20261031-114816-cae1f6ff/`.

The full offline and production runners each passed once after focused success, without compilation retries, weakened/disabled tests, publication changes or new dependencies. Copied-distribution execution and generated fixtures require no sibling checkout, Ceylon installation or repository. OS-enforced filesystem/network isolation was not exercised.

Limits: this is exact indexed top-level owner selection within the existing bounded contract, not a general Java source name-resolution algorithm or permission to expose helper classes. General/nested Java owners, richer signatures and static runtime closure remain outside scope. Reflection exists only in the Java test fixtures' runtime bodies. Existing platform/concurrency/ABI/isolation limits remain. Independent Milestone 4 review remains pending, and publication fix c564a5b retains its separate passed review.
