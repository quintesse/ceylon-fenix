# Language bootstrap and ABI comparison

Bootstrap investigation completed 2026-12-05; Task 13 is in progress.
All legacy paths below refer to revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.
The sibling checkout was inspected manually; no build task reads it.

**Task 13 build entry point.** `:jvm:languageJar --offline` reads the copied
`jvm/src/language/{src,runtime}` trees and `native-swaps.txt`, with common/model
from `FENIX_BOOTSTRAP_LIB` (the same default provisioned directory as consumers).
It checks all 230 original Ceylon declarations, including the native signatures,
and emits only the 205 selected files. Native support mirrors use public javac
Elements/Types without pinned language owners. Bootstrap source companions and
compact annotation models replace binary-consumer shortcuts. Generated and native
Java enter one fresh in-process stock-javac invocation; the prospective output is
`jvm/build/language/ceylon.language-1.3.4-SNAPSHOT.jar`. Consumer defaults are unchanged.
Diagnostics, generated Java and compiler timing are under `jvm/build/language`;
`javac-counts.tsv` counts errors by diagnostic code and generated/native origin.
Failed javac staging is retained. The current build is blocked on mixed-source
generic compatibility; see STATUS.md for measured counts and next steps.

**Inputs and options.** `language/build.xml:ceylon.language.java` first runs
`generate.sources.java`, generating the eight primitive-array wrappers (Short,
Int, Long, Byte, Boolean, Float, Char, Double) from `language/template/.../PrimitiveArray.java`.
All eight generated files are already tracked in `language/runtime` at this revision.
The task deletes the old output CAR before compiling. Its two roots are
`language/src` and `language/runtime`: `**/*.ceylon`, `org/eclipse/**/*.java`,
and the explicit Java replacements below. There are **230 Ceylon files minus 25
swaps = 205 selected Ceylon files**, including module/package descriptors, and
**163 selected Java files** (136 under `org/eclipse`, 27 under `ceylon/language`).
Neither language tests nor JS sources are included. `true_.java`, `false_.java`
and `arrayToTuple_.java` are additional Java inputs associated with Boolean/Tuple.

| Excluded Ceylon path, relative to `language/src/ceylon/language` | Java replacement, relative to `language/runtime/ceylon/language` |
| --- | --- |
| `Array.ceylon` | `Array.java` |
| `Boolean.ceylon` | `Boolean.java`, `true_.java`, `false_.java` |
| `Byte.ceylon` | `Byte.java` |
| `Callable.ceylon` | `Callable.java` |
| `Character.ceylon` | `Character.java` |
| `className.ceylon` | `className_.java` |
| `Throwable.ceylon` | `Throwable.java` |
| `AssertionError.ceylon` | `AssertionError.java` |
| `Exception.ceylon` | `Exception.java` |
| `suppressedExceptions.ceylon` | `suppressedExceptions_.java` |
| `Float.ceylon` | `Float.java` |
| `Integer.ceylon` | `Integer.java` |
| `printStackTrace.ceylon` | `printStackTrace_.java` |
| `vmArguments.ceylon` | `vmArguments_.java` |
| `String.ceylon` | `String.java` |
| `Tuple.ceylon` | `Tuple.java`, `arrayToTuple_.java` |
| `flatten.ceylon` | `flatten_.java` |
| `unflatten.ceylon` | `unflatten_.java` |
| `meta/annotations.ceylon` | `meta/annotations_.java` |
| `meta/classDeclaration.ceylon` | `meta/classDeclaration_.java` |
| `meta/modules.ceylon` | `meta/modules_.java` |
| `meta/type.ceylon` | `meta/type_.java` |
| `meta/typeLiteral.ceylon` | `meta/typeLiteral_.java` |
| `serialization/PartialImpl.ceylon` | `serialization/PartialImpl.java` |
| `impl/reach.ceylon` | `impl/reach_.java` |

The Ant invocation uses `fork=true`, `inheritAll=true`, `verbose=false`, UTF-8,
`noMtimeCheck=true`, target **7**, `sysrep=${ceylon.repo.dir}`, output
`${build.dist.repo}`, `-Xbootstrapceylon`, `-g`, and suppresses `ceylonNamespace`,
`unusedDeclaration`, `unusedImport`, `expressionTypeNothing`. `generateModuleInfo`
is `${jigsaw}` when defined, otherwise `no`. The declared `compile.classpath`
contains common/model, but is not passed as `classpathref` to this invocation;
the legacy repository supplies modules. Fenix's equivalent is an explicit local
common/model classpath, UTF-8, `-g`, stock **JDK 25** in process, ordinary JAR
publication, and no repository, mtime reuse, CAR or fork. Warning suppression
does not alter semantics. This investigation adds no JPMS descriptor generation.

**Bootstrap flag effects and Fenix equivalents.** The complete direct flag scan
finds four compiler consumers plus the fork's Symtab; the inherited loader has
three further branches. `PhasedUnitsModelLoader` receives a separate bootstrap
boolean for documentation tooling, not this compiler invocation.

| Legacy site / effect | Fenix equivalent, including work still needed in Task 13 |
| --- | --- |
| `AbstractTransformer:197,3398` sets `simpleAnnotationModels`; emits compact `@Annotations` modifier masks and named/positional arguments. It does not suppress all metadata. | Retained `makeAtAnnotations` implementation; currently `simpleAnnotationModels=false`. Enable it explicitly for language compilation only. |
| `Symtab:674,958` delays loading language/metadata symbols until `CeylonModelLoader.setupSourceFileObjects:183` has registered source owners; then calls `loadCeylonSymbols`. | Fenix Symtab holds syntax names, not javac symbols. Checked Modules/TypeFactory and `sourcesBound` supply source identities; stock javac resolves generated plus native Java together. No symbol-table reset API is required. |
| Inherited `AbstractModelLoader:1973,6185` resolves missing language mirrors and language `getDeclaration` directly from the module being compiled (including singleton value-to-type and special Nothing handling). | Existing checked language graph, Nothing model and `ClassFileModelInputs.languageSource` already prefer checked declarations. Task 13 must bind the full source module, including impl/serialization, rather than the current 200-file consumer graph. Native Java models must be available before checking dependent Ceylon bodies. |
| Inherited `AbstractModelLoader:2235` skips binary language package descriptors. | Source ModuleVisitor/package descriptors and `sourcePackage(...).setDescriptorLoaded(true)` already own visibility. The port removes binary descriptor loading for these source packages. |
| `LanguageCompiler:607` assigns otherwise unmatched packages, notably `org.eclipse.ceylon.*` Java support, to the language module instead of default. | `ClassFileModelInputs` already assigns binary runtime/language/metadata packages to language. Task 13 must assign **all selected native Java packages** to that output module explicitly. |
| `LanguageCompiler.attribute:759` attributes **Java inputs too** in CEYLON SourceLanguage mode (relaxed bounds/inference, conflicting inherited instantiations, erased conversions/results, local/nested visibility and generic Throwable checks; Ceylon model access checks for Java imports are bypassed). | Stock javac has no such mode. Existing JavaGenericLowering/casts/naming/local-scope normalization replace fork concessions for generated code. Native Java may need minimal source adaptations for the same rules. These are compiler compatibility issues, not JDK API removals; their exact failures await Task 13. Bootstrap does not enable Ceylon-only flow/desugar/code-generation overrides for ordinary Java files. |
| `CeylonEnter:219–299` always performs initial Enter on source skeletons/Java, checks/transforms Ceylon, clears compiled/type/annotation/Enter/Todo state and source class symbols/types, then re-enters the complete mixed batch in CEYLON mode. | Keep checked Ceylon models separate from javac; preserve existing preparation batch barriers, then one **fresh** javac invocation over complete generated and native Java. Task 13 must supply native Java model inputs without publishing an intermediate language JAR or using stale pinned owners as output. |

In particular, the current consumer pipeline authenticates the pinned language
JAR, reads companion presence/annotation constructors/erasure flags from it
(`prepareLanguageAbi`), and accepts native headers only if their owners exist in
that binary. Task 13 needs an explicit bootstrap path using source/native owners
and source declaration preparation instead of those binary-consumer shortcuts.
The pinned JAR remains the ABI oracle, not the implementation of output owners.
The delayed source/Java cycle is an implementation task, not a reason to restore
forked javac or require a correctness-dependent post-javac rewrite.

**Revision check.** All **200/200** files in the current typechecker bootstrap
`sources.txt` match the same upstream revision byte-for-byte; so do the other
eight bundled Ceylon files (descriptors and `impl/bases.ceylon`). The source
checkout is at the pinned revision and has no tracked changes in `language/src`
or `language/runtime`; all **163 runtime Java files** are tracked there. Thus
the typechecked source subset and the prospective Java inputs are the **same
revision**, although the current subset is not the full language compilation
set. No Ceylon source or runtime Java file was changed/copied by Task 12.

**JDK 25 survey (adaptations not applied).** Source scans of all 163 files,
`javap`, and `jdeps --jdk-internals` / `jdeprscan --release 25` on the authenticated
runtime with its matching support JARs give this inventory:

| Area | Finding / Task 13 action |
| --- | --- |
| Removed `javax.annotation.Generated` | Eight `org/eclipse/ceylon/compiler/java/language/{Boolean,Byte,Char,Double,Float,Int,Long,Short}Array.java` imports and `@Generated("ant")` uses. Switch imports to `javax.annotation.processing.Generated` (SOURCE retention, no binary ABI effect); change the template too only if importing/regenerating it. `javap` confirms old type absent and replacement present on JDK 25. [JDK API](https://docs.oracle.com/en/java/javase/25/docs/api/java.compiler/javax/annotation/processing/Generated.html). |
| Strong encapsulation | 27 `setAccessible(true)` sites across 11 files: Util, SerializationProxy, ide/Launcher, metamodel/{ConstructorDispatch,Metamodel,Reflection}, metamodel/decl/ImportImpl, metamodel/meta/{FunctionImpl,ValueConstructorImpl,ValueImpl}, serialization/PartialImpl. Classpath-owned Ceylon classes are in open unnamed modules and need no blanket replacement. Access to non-public JDK/named-module members can fail; use public members without access override where possible, and handle inaccessible private members explicitly when exercising metamodel integration. No default `--add-opens` is indicated by this survey. [JDK migration guide](https://docs.oracle.com/en/java/javase/25/migrate/migrating-jdk-8-later-jdk-releases.html). |
| Internals, finalization, security manager, removed EE/CORBA, native loading | No sun.misc/sun.reflect/com.sun dependencies, finalizers/finalization calls, SecurityManager/AccessController, JAXB/JAX-WS/CORBA, JNI loading, deprecated Thread control or Class.newInstance() calls found. `jdeps --jdk-internals` is empty; `jdeprscan` reports no deprecated API uses. No adaptation identified in these categories. SecurityException catch clauses alone do not install/use a security manager. |

This is a source/API survey, not proof that the native sources already compile
under stock javac. Fork-only source legality and generated/native ABI integration
remain Task 13 work. Runtime reflection tests remain Task 14/follow-up work.

**ABI baseline tool.** `org.eclipse.ceylon.fenix.jvm.JarAbi` uses only the JDK 25
ClassFile API and JarFile, with no class loading or dependency resolution. It
lists every class (including nonpublic support classes), superclass/interfaces,
class/InnerClasses flags, and every public/protected declared field, constructor
and method, including bridges/synthetic members, with JVM descriptors, raw
generic signatures and flags. Constants, throws and annotation defaults are
included. Runtime-visible/invisible `org.eclipse.ceylon.compiler.java.metadata`
annotations and parameter annotations retain nested values, enum/class values,
ordered arrays and visibility/parameter positions. Element names and annotation
sets are sorted; values are escaped. Stored annotation values are compared
without expanding omitted defaults; changes to defaults are reported on the
annotation declaration. Ceylon metadata annotations have declaration/parameter
targets; arbitrary Java type-use annotations are outside this baseline.
Code, debug attributes, private/package members and JAR resources are excluded;
class version is excluded so Java 7 versus Java 25 alone creates no difference.
Multi-release class entries are listed separately, without host-specific selection.
Differences are counted per property as class/field/method added/removed/changed;
a descriptor change appears as removal plus addition. No ABI differences are
automatically waived, including intentional Fenix policy differences.

Run (quote dotted Gradle properties in PowerShell):
```powershell
.\gradlew.bat :jvm:compareAbi "-Pabi.before=C:/path/pinned.jar" "-Pabi.after=C:/path/candidate.jar" '-Pabi.output=build/abi' --offline
```
The task writes `before.tsv`, `after.tsv`, `differences.tsv`, `summary.txt` under
the requested ignored build directory; the Java main also supports two paths
alone to print differences. Exit codes: 0 equal, 1 differences, 2 invalid input.
Pinned language SHA-256 `7d9a2696b289ff7879a5d179691a4f695c0ab65288e653a759af7152dc813250`
versus itself: **936 classes, 37,107 properties per side, zero differences**.
Task 12's sanity command took **1.347s**; five focused ABI tests passed in **3.593s**.
