# Milestone 3 investigation: local binaries and first JVM execution

Observed on 2026-10-29, Windows, Temurin `25.0.4.1+1-LTS`. Legacy reference revision: `060c4faecbcf0f334565832354683b4bb1d31e2c` (confirmed with `git rev-parse HEAD`). Fenix still has no `.git` directory. Only Fenix files/build outputs were written. This investigation is not a production backend, binary loader, or independent acceptance review.

## Reproduce the executed experiments

Run from the Fenix root, with the existing four-JAR Milestone 2 distribution staged. If necessary, first run the existing `:cli:prepareParser --offline --console=plain` task with JDK 25 selected. The probe does not invoke Gradle or provision dependencies.

```powershell
pwsh -NoProfile -File specs/experiments/003-jvm-boundary/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

The script source-launches the two Java probes and then the existing typechecker. It explicitly expects exit 1 from the final missing-dependency test; the script itself exits 0. Generated sources/classes/JARs stay under `build/experiments/003-jvm-boundary`. No probe source is part of a production Gradle source set. `MetadataProbe` reads exactly two original Java annotation sources from the sibling reference checkout and compiles them into probe output; this is a deliberate experiment input, never a production dependency. No legacy Java implementation source is copied into maintained Fenix sources by this experiment.

Executed results:

| Probe | Observation | What it does not prove |
| --- | --- | --- |
| Check `program.ceylon` with `CeylonTypechecker` | Completed semantic success | No Ceylon code was translated by this probe |
| Hand-written scalar lowering, `javax.tools.JavaCompiler`, release 25 | Compiled with empty application classpath/sourcepath, annotation processing disabled | No general Ceylon emitter or source mapping exists |
| Launch `HandLowered` with only its output directory | Exit 0; output below | No general language runtime or legacy ABI compatibility |
| JDK Class-File API emit/parse/load | Classfile version 69; static `answer()` returned `42L`, no preview flags or third-party library | No control flow, frames across branches, source debugging, or complete direct-bytecode backend tested |
| `JavacTask`/`Elements` over explicit directory and JAR | Found a generic class with `Number` bound and both overloaded methods | These are Java elements, not Ceylon model declarations |
| JDK symbol lookup | Found `java.lang.String` in `java.base` | No JPMS module-path input/export policy tested |
| Binary fixture with throwing static initializer | Symbol inspection succeeded without executing the initializer | No arbitrary reflection/classloading safety claim |
| Raw classfile inspection | Generic Signature attribute available | Generic signature parsing/mapping to Ceylon not implemented |
| Real legacy `Ceylon`/`TypeInfo` annotations on a synthetic fixture | `()Ljava/lang/Object;` descriptor plus `ceylon.language::String\|ceylon.language::Integer` annotation value read without loading annotation classes | Not a compiled legacy Ceylon artifact or a validated binary-model round trip |
| Actual `typecheck.java` launch with fixture JAR also on launcher classpath | Exit 1: package `fixture` missing from semantic graph | Confirms that the launcher classpath alone supplies no semantic loading |

Expected executable output (line endings normalized by the probe):

```text
sum of squares: 55
true
-2
-1
```

An initial probe compile failed because wildcard imports made `Attributes` ambiguous; qualifying `java.lang.classfile.Attributes` fixed the probe. The final complete script passed. The existing 60-test baseline was not rerun: production/build sources were unchanged. These experiments do not enforce network denial or establish other-platform behavior.

## Source dependency trace

All paths in this section are relative to the legacy checkout unless explicitly marked Fenix. Inspect these exact files/methods before extending the boundary. This is source inspection, not an attempted full legacy build.

### Binary declarations

1. `model/src/org/eclipse/ceylon/model/loader/mirror/{ClassMirror,MethodMirror,TypeMirror,AnnotationMirror}.java` separate physical Java information from Ceylon declaration construction. `ClassMirror` includes superclass/interfaces, generic parameters, nested classes, visibility and Ceylon top-level declaration classification. Reading method descriptors alone is insufficient.
2. `model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java` converts those mirrors into declarations and completes lazy models. It handles overload abstractions (`setOverloaded`/`setAbstraction`), JavaBean values, visibility, boxing/underlying Java types, generic bounds, and null policy (`getUncheckedNullPolicy`). `obtainType`/`decodeType` read Ceylon metadata; the latter calls `TypeParser.decodeType`.
3. The same class also takes `ArtifactResult`, uses `ModuleManager`, exposes `addModuleToClassPath`, and reads module/dependency metadata in `loadCompiledModule`. Thus its useful language mapping is not currently an isolated loader that can simply be copied. It is over 6,000 lines plus mirror/lazy-model dependencies; no minimal compiling extraction was attempted here.
4. `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/CeylonModelLoader.java` binds that loader to forked javac symbols, `LanguageCompiler`, `PhasedUnits`, module source mapping and artifact interfaces. Its mirror implementations use relocated javac internals. Do not import it as a standard-javac adapter.
5. `model/src/org/eclipse/ceylon/model/loader/impl/reflect/ReflectionModelLoader.java` still extends `AbstractModelLoader`, uses old JDK/module utilities, and requires a `loadClass(Module, name)` provider. Reflection does not remove the language mapping work and introduces runtime linkage requirements. It is not the preferred compile-time reader.
6. Fenix already retains real `Module`, `ModuleImport` and `Package` models. `Module.getAllVisiblePackages` follows direct imports and exported transitive imports, exposing shared packages. Version strings are identities, not an artifact selection algorithm. A caller-supplied graph can use these models without CMR.

### Metadata a compiled Ceylon library needs

Read `model/src/org/eclipse/ceylon/compiler/java/metadata/` and `model/src/org/eclipse/ceylon/model/loader/TypeParser.java`. Relevant contracts include:

| Information lost or distorted in Java erasure | Legacy carrier |
| --- | --- |
| Ceylon binary format version | `Ceylon.major/minor` |
| Union/intersection/optional/tuple/callable types, declared void, erasure/null flags | `TypeInfo`, parsed by `TypeParser` |
| Variance, bounds, case types, default type arguments | `TypeParameter(s)`, `SatisfiedTypes`, `CaseTypes` |
| Ceylon names, top-level function/value/object vs Java container class, aliases | `Name`, `Method`, `Attribute`, `Object`, `Alias`, `TypeAlias`, naming conventions |
| Defaulted/sequenced/functional parameters, hidden implementation artifacts | `Defaulted`, `Sequenced`, `FunctionalParameter`, `Ignore` |
| Module identity/version/imports, package identity/sharing | `Module`, nested `Import`, `Package`, descriptor classes |
| Language modifiers/annotations and nesting | Language annotation classes, `Container`/`Members` and related metadata |

JVM descriptors and generic signatures remain needed alongside these annotations. Changing `.car` to `.jar` changes the container, not the type encoding or calling convention. Metadata alone also cannot make incompatible generated code interoperable with the legacy runtime. No compatibility claim follows from reading one annotation. Milestone 3 therefore emits an application, not a reusable Ceylon binary library, and must not emit a legacy `@Ceylon` marker falsely claiming that ABI.

### JVM lowering and runtime

| Reference | Finding / implication |
| --- | --- |
| `compiler-java/.../codegen/{AbstractTransformer,ExpressionTransformer,StatementTransformer}.java` | Transformations build relocated `JCTree` objects and depend on compiler context, loader, naming/boxing infrastructure. Use as semantic references, not wholesale imports. |
| `ExpressionTransformer.literalValue` overloads | Decimal range validation is backend work; special treatment of the immediate negative natural literal permits `-9223372036854775808`. Hex/binary literals represent up to 64 bits. |
| `ExpressionTransformer.transformStringExpression` | Uses `java.lang.StringBuilder`; unboxed scalar interpolation uses primitive append, otherwise boxed `toString`. |
| `codegen/Operators.java` | Primitive arithmetic/comparison/short-circuit operators are established optimizations. String equality is explicitly excluded from primitive `==` optimization. |
| `ExpressionTransformer` uses of `make().LetExpr`; fork `langtools/.../tree/Pretty.visitLetExpr` | The old printed tree contains `let ... returning ...`, not valid Java source. Printing the existing javac tree is not a replacement backend. Named arguments and other expressions need explicit statement/temporary lowering in any future Java-source backend. |
| `language/runtime/ceylon/language/Integer.java` | `plus`, `minus`, `times`, `divided`, `remainder`, `getNegated` use Java long operations; `toString(long)` delegates to `Long.toString`. Overflow wraps. `%` is remainder, not the separate `modulo` operation. |
| `language/runtime/ceylon/language/Boolean.java` | Scalar text is `true`/`false`. |
| `language/src/ceylon/language/{print,process}.ceylon` | `print` stringifies a value then writes a platform newline. General `print` accepts Anything and prints null as `<null>`; the proposed subset admits only three non-null scalar argument types. |
| `language/runtime/ceylon/language/{Integer,String}.java` | Full boxed classes depend on generated language interfaces/annotation classes, collection implementations, metadata, `Util`, `ReifiedType` and `TypeDescriptor`. String additionally imports `ceylon.language.impl` classes. Copying two boxed classes does not yield a small independent runtime. |
| `language/runtime/org/eclipse/ceylon/compiler/java/runtime/{model/TypeDescriptor,metamodel/Metamodel}.java` | Reified type and reflection paths involve model loaders, module managers and a large metamodel implementation. They are not prerequisites for closed scalar expressions. |

No additional runtime source is needed for the proposed scalar subset. Reuse is primarily the already imported real frontend plus the established primitive lowering rules. Future tuples/iteration/callables/classes will need a new runtime extraction boundary, potentially using the original implementation; do not use placeholder interfaces to compile a truncated runtime now.

## Backend comparison and recommended ordering

| Choice | Benefits | Costs / limits |
| --- | --- | --- |
| Java source + standard `JavaCompiler` | Inspectable output; javac handles JVM verification, slots/frames and class writing; public supported API; demonstrated locally | Must lower Ceylon control flow/evaluation order explicitly; Java reachability/definite-assignment rules differ; later reification/erasure still substantial work |
| Direct JDK Class-File API | Public JDK API, no additional dependency; direct control over JVM structures; simple emission demonstrated | Must design typed instruction lowering, locals, branches, exception ranges and debugging; API frame support does not replace semantic lowering |
| Adapt old backend or print its trees | Retains much proven lowering logic in principle | Strong compiler-fork coupling and non-Java tree forms; extraction/port is much larger than first execution |

Recommend **source emission for Milestone 3 only**, behind a small typed lowering boundary. This does not establish it as the permanent backend or promise a stable generated ABI. Direct bytecode remains a credible later choice; no obsolete ASM dependency argument is used to reject it.

Order: (1) scalar source-batch application execution; (2) bounded explicit Java/JDK binary semantics and calls; (3) decide a reusable Ceylon library ABI/runtime/metadata round trip before separately compiled Ceylon libraries. Runtime expansion may proceed separately when justified by a useful executable example. Full binary loading is not a prerequisite for (1): user functions resolve within the source batch, bootstrap types already resolve, and javac can resolve the small set of emitted JDK implementation references. Binary loading alone would still leave no execution path.

## Follow-on local dependency design (proposal, not Milestone 3 implementation)

Separate acquisition, indexing, semantic adaptation and runtime linkage. Maven/Gradle/the caller supplies a complete set of paths; no compiler resolver fetches or selects artifacts.

- Prefer a public `JavacTask`/`javax.lang.model` reader for Java declarations, since it already handles Java signatures and JDK symbols. Keep it behind a small reader boundary. The Class-File API is appropriate for raw Ceylon annotations and artifact indexing/validation; using it alone means implementing Java signature/inheritance interpretation. Neither reader has yet been adapted to the Ceylon model. Do not confuse `javax.lang.model` mirrors with the legacy Ceylon mirror interfaces.
- Use explicit classpath roots and separately explicit module-path roots/JDK module roots. No ambient launcher classpath, current-directory scan, JAR manifest `Class-Path` expansion, Maven coordinate lookup, or `.ceylon` fallback. Every indirectly required artifact must already be supplied. Explicit missing references are diagnostics; do not substitute Anything.
- Represent semantic module identity separately from physical path and optional JPMS name. Proposed input is an in-memory graph of `(namespace, name, version)` identities, artifact roots and direct import edges with `export`/`optional`, plus package visibility. Plain Java classpath roots may initially be one caller-declared Java dependency group; do not infer Ceylon versions from filenames. JPMS exports/readability constrain Java visibility in addition to Ceylon import/package rules.
- Validate conflicts before analysis: canonical duplicate roots, duplicate binary names, conflicting versions for one semantic module, ambiguous package ownership, and metadata-vs-caller identity mismatches. Recommend one selected version per semantic module per compilation initially and explicit ambiguity errors, rather than classpath-order wins or automatic version mediation. Split Java packages within a single classpath group require an explicit rule; split packages across named JPMS modules follow JPMS restrictions. Details remain for the binary-loader spec.
- Handle multi-release JAR selection for the target JDK, `module-info`, nested classes, generics/wildcards, overloads, primitive/boxed conversions, null conventions, bean properties and annotations deliberately. A tiny static-method-only Java example is a useful first acceptance case, but unsupported signatures must be rejected rather than approximated. Reuse proven conversion rules selectively after compiling their actual dependency closure.
- Named Ceylon modules and old binary compatibility remain separate decisions. No new repository format, dependency lockfile, JPMS mapping, or metadata schema is established by this note.

## Public JDK references checked during investigation

- [JavaCompiler, JDK 25](https://docs.oracle.com/en/java/javase/25/docs/api/java.compiler/javax/tools/JavaCompiler.html): compilation tasks, file-manager boundary and diagnostics.
- [JavacTask, JDK 25](https://docs.oracle.com/en/java/javase/25/docs/api/jdk.compiler/com/sun/source/util/JavacTask.html): supported access to analysis, Elements and Types.
- [Class-File API, JDK 25](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/classfile/package-summary.html): parsing and generation APIs; classfile models are lazily decoded and malformed attributes may fail when accessed.

Remaining uncertainty is principally the effort of broad Java-to-Ceylon adaptation and runtime/ABI expansion. Neither was measured by these small probes. The next implementation is specified in [003-jvm-scalar-execution.md](../../003-jvm-scalar-execution.md).
