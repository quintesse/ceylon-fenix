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
Failed javac staging is retained. The first JAR builds in 24.193 seconds;
see STATUS.md for the two ABI inventories and remaining differences.

**Native erasure proof.** Only `ClassInitializerConstructor.getType()` requires
a native generic adaptation after the generated ancestry is normalized. Its
`ClassModel<?,?>` return cannot implement `Type<? extends Type>`. The pinned
getter has no TypeInfo, so the existing Java-signature fallback supplies
`ceylon.language.meta.model::ClassModel<ceylon.language::Object,ceylon.language::Sequential<ceylon.language::Object>>`.
This exact payload is exported through the binary loader, then added before the
return becomes raw `ClassModel`. No ancestry or type-parameter bound changes;
`hasNonErasedBounds` remains equal. All existing metadata and bodies are unchanged.

```powershell
.\gradlew.bat :jvm:modelMemberMetadata "-Pmodel.jar=C:/path/pinned.jar" '-Pmodel.owner=org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassInitializerConstructor' '-Pmodel.member=type' '-Pmodel.output=build/task13/class-initializer-type-info.java.txt' --offline
```

`AbstractModelLoader.obtainType:5713` checks the member TypeInfo before Java
conversion, independently of the owner's Ceylon annotation. Runtime reflection
mirrors expose the same member annotation to that inherited loader; the runtime
metamodel uses its resulting getter type. The first candidate has **zero model
differences for every edited native class**, including this class and the eight
Generated-import adaptations. Both inventories have 5,549 declarations and
59,324 properties. The ten remaining differences are generated exception ancestry,
not native erasure effects. Reports: `build/task13/model-first`.

**Java-visible inventory and compiler artifacts.** `:jvm:auditLanguageAbi --offline`
reads both physical JARs and the explicit `java-erasure-sites.tsv` selectors.
It preserves JarAbi's raw differences and writes `classified.tsv`, `counts.tsv`,
`evidence.tsv`, `class-versions.tsv` and a regenerable
[`java-visible-erasures.md`](java-visible-erasures.md). All complete Ceylon models
must compare equal before accepting an erasure category; the audit does not replace
that gate. The current model comparison is zero over 61,252 properties.

The **37** justified property differences in **Java-inexpressible generic
inheritance, erased** comprise 18 Signature properties, 3 interface-list properties,
6 method flag properties and 10 metadata properties. The latter include relocated
properties when a return descriptor changes, plus the two required native TypeInfo
properties (method and javac bridge). The inventory lists 16 erased sites and one
necessary self-bound variance projection. Existing annotations preserve the source
model at generated sites; only the one native getter needed an annotation addition.

The following **676** properties are excluded only with the recorded bytecode evidence:

- **510 interface covariance-bridge properties**: new `ACC_BRIDGE | ACC_SYNTHETIC`
  methods in interfaces with code, each forwarding to exactly one narrower
  declaration already present in the pinned ABI. The old interface class version
  is 51; the new version is 69. Java 7 interfaces could not contain those forwarding
  bodies. The evidence records every bridge and its existing target.
- **73 anonymous-class final flags**: both binaries have anonymous InnerClasses
  entries (no inner name); the class access flags differ only by `ACC_FINAL`.
  Anonymous Java source has no syntax for an explicit final modifier, so this is
  the old compiler's implicit class-flag convention.
- **73 anonymous InnerClasses static flags**: both entries have no inner name,
  and their captured-field/constructor descriptor shapes match exactly; only
  `ACC_STATIC` differs. This is likewise an implicit anonymous-class convention,
  rather than a declaration or capture change.
- **15 nestmate-access-token properties**: three removed empty synthetic token
  classes. Each appeared only as the extra argument of a synthetic constructor
  accessor; the candidate has the original private constructor plus NestHost.
  The evidence names each accessor and replacement.

- **5 private-enum switch-helper properties**: removed `Array$7` holds a single
  synthetic `$SwitchMap$...` field and its initializer. Every former user now
  invokes `Array$ArrayType.ordinal()` followed by a direct switch; the private
  enum's fields and constructor descriptors match. `Array.java` itself remains
  byte-identical to the imported source. The evidence records all former users;
  the before/after javap dumps are `build/task13/array-{before,after}-javap.txt`.

Separately, **932 matched class-file version differences** (51.0 → 69.0) are
listed in `class-versions.tsv`; versions are outside JarAbi's original inventory
and do not reduce its raw 861 count. No other properties are excluded. Remaining
unexplained differences and the next root fixes are recorded in STATUS.md.

**Model-first erasure acceptance (2026-12-05).** The follow-up decision permits
minimal native erasure after adding missing metadata from the pinned model. The
fallback analysis below remains relevant; it is no longer a blanket blocker.
`:jvm:compareModel` loads each JAR through Fenix ClassFile mirrors and the existing
model loader in a binary-only session. It supplies no checked language-source
models and never borrows candidate owners from the pinned JAR. Existing fallback
logic is unchanged; the diagnostic session selects its existing binary mode.

```powershell
.\gradlew.bat :jvm:compareModel "-Pmodel.before=C:/path/pinned.jar" "-Pmodel.after=C:/path/candidate.jar" '-Pmodel.output=build/model-abi' --offline
```

Common/model inputs come from `FENIX_BOOTSTRAP_LIB`, as for `languageJar`. Reports
contain per-declaration types, ancestry, parameters (including function-valued
parameters), getters/setters, type-parameter variance/bounds/defaults and Java
`hasNonErasedBounds`. Overload sets, physical small-parameter distinctions and
unnamed constructors have distinct stable model identities; Java descriptors and
archive order do not identify Ceylon declarations. Local qualifiers distinguish
same-named lexical declarations. Coverage distinguishes loaded declarations from
ignored helpers/descriptors and local implementations. The diagnostic traversal
also walks the actual loader caches: lazy containers keep local declarations
outside `Scope.getMembers()`. This reads declarations already registered in their
real enclosing scopes, without changing resolution or fallback logic.
Unexpected loading/traversal failures exit 2;
model differences exit 1. Explicit `UnknownType` model results retain diagnostics
in the inventory and a separate `*-unknowns.tsv` report. They are not resolved
types and cannot supply an added metadata payload (`ModelAbi.metadataType`
rejects them). Expanded pinned self-check and candidate comparison: **5,898
declarations / 61,252 properties, zero differences**, 81 explicit existing unknown
properties on both sides, zero traversal errors. The earlier root/member-only
inventory had 5,549 declarations, 59,324 properties and 28 unknown properties;
349 cached declarations are now included. Six focused tests cover equality after
metadata-preserved erasure, missing metadata, variance/bounds/default changes,
non-erased-bound differences and a changed getter type in a loaded local class.

**Task 13 native-erasure prerequisite (2026-12-05): failed.** The proposed
metadata-only safety argument does not hold for every Ceylon-annotated class.
Metadata takes precedence when present, but both compiler and runtime loaders
have Java-signature fallbacks even for `@Ceylon` declarations. No native generic
adaptation or new ABI waiver was applied after this finding.

Code paths (line numbers in the unchanged sources at this checkpoint):

| Information | Ceylon metadata path | Java signature dependency |
| --- | --- | --- |
| Satisfied types | `AbstractModelLoader.java:5397` decodes `@SatisfiedTypes` when the annotation is present, including an explicit empty array. | If absent, the same method calls `ClassMirror.getInterfaces()` at 5407, without excluding Ceylon classes. `getNonPrimitiveType` / `applyTypeArguments` at 5901 / 5916 consume the mirror's generic arguments, with raw-bound substitution when those arguments disappear. |
| Extended class | `AbstractModelLoader.java:4394` uses nonempty `@Class.extendsType` at 4420-4422. | Empty/default or absent `extendsType` falls through to the generic Java superclass at 4431. `@Ceylon` does not disable that fallback. |
| Member type | `AbstractModelLoader.java:5713` decodes `@TypeInfo` when present. | Missing `@TypeInfo` calls `obtainType(moduleScope, mirrorType, ...)` at 5726 and then `applyTypeArguments`. Getter loading at 4210 and ordinary method loading at 3789 supply the Java return-type mirror. There is no inherited-metadata lookup in this fallback. |
| Type parameters | `setTypeParameters` at 5629 / 5645 prefers `@TypeParameters` for logical names, variance, bounds and defaults. | Missing metadata uses Java parameters/bounds. Even with metadata, `setTypeParametersFromAnnotations` at 5516 calls `hasNonErasedBounds` (5564), which reads Java bounds from the mirror. |

The Fenix path is `ClassFileModelInputs extends AbstractModelLoader` (line 25).
`ClassFileMirrors.BinaryClass` reads the class `Signature` at line 106, returns
signature-based superclass/interfaces at 158-167 and type parameters at 150.
`BinaryMethod` reads the method `Signature` at 200 and exposes its return type
at 213. Thus these are not merely raw-descriptor fallbacks.

The runtime path is `RuntimeModelLoader extends ReflectionModelLoader` (copied
`runtime/model/RuntimeModelLoader.java:44`), whose pinned superclass extends
`AbstractModelLoader`. At the pinned revision, reference
`model/src/org/eclipse/ceylon/model/loader/impl/reflect/mirror/ReflectionClass.java:185-211`
uses `Class.getGenericSuperclass()`, `getGenericInterfaces()` and Java type
parameters; `ReflectionMethod.java:220-239` uses `getGenericReturnType()` and
Java method parameters. These are reflection's view of `Signature` attributes.
The runtime metamodel consumes the resulting model types:
`metamodel/meta/ClassOrInterfaceImpl.java:113-119` reads extended/satisfied types
from the declaration; `metamodel/decl/ClassOrInterfaceDeclarationImpl.java:344-347`
exposes those satisfied types. It does not reconstruct missing metadata first.
The pinned model JAR's `javap -c -p` confirms the same fallback branches:
`setSatisfiedTypes` jumps to Java interfaces when the annotation is null
(bytecode offsets 7 -> 40, interface query 66); `obtainType` jumps to Java type
conversion when `@TypeInfo` is null (12 -> 61, conversion 69).

Concrete pinned-binary counterexamples, verified through **both** Fenix ClassFile
mirrors and the pinned runtime's `ReflectionClass` (three classes, six observations):

| Annotated native class/member | Missing metadata | Information currently recovered from Java `Signature` |
| --- | --- | --- |
| `metamodel.meta.ClassOrInterfaceImpl<Type>` | No `@SatisfiedTypes`; `@Ceylon`, `@Class`, `@TypeParameters` are present. | Satisfies `ceylon.language.meta.model.ClassOrInterface<Type>`. |
| `metamodel.meta.ClassImpl<Type,Arguments>` | No `@SatisfiedTypes`; `@Class.extendsType` is the empty default. `@Ceylon` and `@TypeParameters` are present. | Extends `ClassOrInterfaceImpl<Type>` and satisfies `ceylon.language.meta.model.Class<Type,Arguments>`. |
| `metamodel.meta.CallableConstructorImpl<Type,Arguments>.getType()` | Class has `@Ceylon`, `@Class`, `@SatisfiedTypes`, `@TypeParameters`, but this getter has no `@TypeInfo`. | Getter returns `ceylon.language.meta.model.ClassModel<Type,?>`. |

Erasing a fallback declaration's Java type arguments with its annotations
unchanged can therefore alter the Ceylon model, not just Java observers. This
is not proof that every proposed native edit is unsafe; it disproves the blanket
prerequisite. A narrower per-edit safety proof or authorization to supply missing
metadata/change the fallback is needed before continuing.

Reproduction evidence is ignored under `build/task13/metadata-audit/`:
`MetadataProbe.java`, `probe.txt` (successful probe), pinned loader/mirror
`javap` output and `pinned-loader-fallbacks.txt`. The original ABI inventory at
`build/task12/abi-self/before.tsv` independently shows the same annotations and
signatures. No build reads the sibling checkout; its reflection sources were
consulted manually as reference only. This audit changed documentation only;
the previous green full-suite results remain the last implementation validation.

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

## Approved Task 13 checkpoint measurements

The checkpoint table below is historical; the following section records the
approved metadata follow-up. Generated evidence belongs under `build/task14`.

| Root fix / checkpoint | JarAbi differences by category | Result |
| --- | --- | --- |
| Task 12 oracle self-check | 0 in all categories; 936 classes / 37,107 properties | Pinned versus pinned only, **not** a bootstrap result. |
| Task 13 start | **Unavailable**: no Fenix-built JAR | No candidate inventory. |
| Full source/native bootstrap models | **Unavailable**: no Fenix-built JAR | All 230 files typecheck; generation reaches mixed javac. First attempt **20.914s**, fails on parameterized enclosing `this` syntax. |
| Nested generic enclosing-instance syntax | **Unavailable**: no Fenix-built JAR | Printer compile/run regression test passes; mixed javac reaches type attribution (**20.903s**), then reports generic inheritance/override failures (first 100 diagnostics). |
| Bootstrap annotation mode shared by every transformer | **Unavailable**: no Fenix-built JAR | Compact `@Annotations` metadata restored; **753 mixed-javac errors**, attempt **22.801s**. All **824 tests** pass (**7m 59.797s**). |
| Complete cached-local model traversal / final rebuild | Raw **861**, model **0**; **676** proven javac artifacts, **148** unexplained | Pinned self and candidate: **5,898 declarations / 61,252 properties**, 81 explicit existing unknowns each, no traversal errors. Six focused tests pass; final fresh JAR **26.266s**. |
| Private enum switch proof | Raw **861**, model **0**; **676** proven javac artifacts, **148** unexplained | Array$7 has a single synthetic switch-map field; all former users become direct ordinal switches, private enum fields/constructors unchanged. Java erasures now rendered as readable signatures. |
| Evidence-based ABI classification / Java inventory | Raw **861**, model **0**; **37** justified adaptation, **671** proven javac artifacts, **153** unexplained | Regenerable 16-site erasure inventory plus one variance projection; 932 matched class-version changes separate. Audit pinned self-check **0**. |
| Retain legal projected recursive bounds | **861**: class-changed **158**, class-removed **65**, method-added **520**, method-changed **95**, method-removed **23**. Model **0** | Avoid a second captured-bound erasure after graph attribution; useful F-bounds stay generic. Java observer chains through a captured self-bound under -Werror; JAR **24.427s**. |
| Bootstrap exception ancestry metadata | **882**: class-changed **164**, class-removed **65**, method-added **520**, method-changed **110**, method-removed **23**. Model **10 → 0** | Preserve the swapped native header as the actual superclass in @Class. JAR builds **25.350s**; both complete inventories remain 5,549 declarations / 59,324 properties and 28 existing unknowns. |
| Native getter metadata before erasure; first JAR | **892**: class-changed **174**, class-removed **65**, method-added **520**, method-changed **110**, method-removed **23**. Model **10** (extended type), edited native classes **0** | JAR builds **24.193s**. Native getType raw return plus pinned-model TypeInfo, no body change. 28 existing unknown model properties on both sides. |
| Mixed-output native debug publication | Candidate JarAbi / model counts **unavailable** | With the pending native getter adaptation, mixed javac has **0 errors** (**23.906s**); publication exposed a missing source-map assumption for native Array.java. Preserve explicitly registered native Java debug tables; focused native/anonymous debug test green (**6s**). |
| Bottom-type Java refinement returns | Candidate JarAbi / model counts **unavailable** | **26 → 2 javac errors**, both native; attempt **23.264s**. Only incompatible generated override returns are erased; existing Ceylon metadata retained. Source-library and model tests green (**25s**). |
| Inherited generic delegate parameter capture | Candidate JarAbi / model counts **unavailable** | **57 → 26 javac errors** (24 generated / 2 native); attempt **21.524s**. Scoped aliases preserve enclosing and inherited method parameter identities; compile/run regression green. |
| Minimal generated ancestry / variant F-bounds | Candidate JarAbi / model counts **unavailable** | **753 → 57 javac errors** (55 generated / 2 native); mixed javac attempt **20.656s**. Generic Java observer compiles with unchecked warnings fatal and runs; source-library + model comparator focused tests green. |
| Binary-only Ceylon model comparator | Candidate JarAbi / model counts **unavailable**; pinned model self-check **0** | **5,549 declarations, 59,324 properties** per side; 28 explicit unknown properties each, no traversal errors. Five focused tests pass. |



## Metadata follow-up and class-name accounting

The approved starting inventory is 861 properties: class-changed 158,
class-removed 65, method-added 520, method-changed 95, method-removed 23.
Its 37 justified generic erasures, 676 proven compiler artifacts and 148
unexplained properties remain the historical accounting above; none is silently
removed from the raw inventory.

`CallableBuilder.methodArgument` already attaches Method, Name and
LocalDeclaration annotations, but Java source cannot annotate an anonymous
class declaration. The printer dropped those annotations. A named final local
subclass now carries them and forwards the original AbstractCallable constructor
arguments at the original allocation site. Let lowering keeps declaration-only
carriers in lexical scope (no evaluation moves), including captures of local
function classes; nested scopes share a reserved name namespace. The compile/run
regression checks captures, nested functions and a local function; the full ABI
audit checks exact annotation equality for every bootstrap carrier.
No native or Ceylon source changes were needed.

The first candidate corpus exposed Bug6840: changing ordinary callable class
names invalidated the legacy LocalDeclarations paths of nested local objects.
The carrier adaptation is therefore **bootstrap-only**, as scoped by Task 13;
ordinary compilation retains its established anonymous-class output. The
language JAR and its 45 metadata matches/model comparison are unchanged. The
ordinary nested-callable/capture regression remains behavioral; bootstrap
annotation equality is verified in the full ABI report. No loader fallback or
runtime repair is introduced. Initial comparative corpus before this correction:
1,841 passed / 2,050, 1,823 compiled / 234 ran, one locked regression (Bug6840),
12m06s including SDK rebuilding; retained in build/task14's before-scope reports.

Bootstrap module metadata now includes explicit native common/model dependencies,
retains the declared java.base import once, and omits the checker-only synthetic
fenix.java.classpath input. Ordinary consumer inputs still use authenticated pins.

After these root fixes and the local-scope correction: JAR **19.171s**, model
**0 differences**, 5,898 declarations / 61,252 properties on each side, 81 existing
unknown properties each. Raw ABI **1,925**: class-added **348**, class-changed **156**,
class-removed **368**, method-added **727**, method-changed **96**, method-removed
**230**, no field differences. The earlier helper-based carrier build also had
1,925 raw / 0 model differences (20.206s); the scope fix changes no ABI counts.

| Raw property category | Approved start | After metadata fixes |
| --- | ---: | ---: |
| class-added | 0 | 348 |
| class-changed | 158 | 156 |
| class-removed | 65 | 368 |
| method-added | 520 | 727 |
| method-changed | 95 | 96 |
| method-removed | 23 | 230 |
| field differences | 0 | 0 |
| **Total** | **861** | **1,925** |

Named carriers change binary names and nearby anonymous numbering. The audit
retains raw differences and emits `class-matches` evidence alongside them:

- All **45** former missing annotation properties match exactly by Ceylon source
  and complete declaration metadata. Module dependency metadata differences: **0**.
- Every original **65** removed property is in
  `approved-checkpoint-removed-accounting.tsv`: **45 restored matched metadata**,
  **20 proven artifacts** (15 nestmate access tokens, 5 private enum switch helper
  properties). The original 65 have **0 unexplained** entries.
- Current **368** removed properties are all in `class-removed-accounting.tsv`:
  **306 matched**, **20 proven artifacts**, **42 explicitly unexplained**. Matching
  a class does not excuse a differing property; both values remain in the report.
  The unresolved classes are Collection$impl$1anonymous_0_$1anonymous_5_$3 and
  its $1 child; Iterable$impl$10$1, $5$1, $6$1$1 and $8$1; List$impl$3$1
  (all in ceylon.language, six properties each). Their remaining differences stay bugs to
  investigate; no artifact exclusion is claimed for them.
- **150** unique local classes match, **61 renamed**. The stricter diagnostic
  name-aligned comparison has **983** properties: class-added 48, class-changed
  207, class-removed 68, method-added 532, method-changed 93, method-removed 35.
  This is partial alignment, not a fully normalized equivalence claim.
- Raw proven exclusions now total **650**: interface covariance bridges 510,
  anonymous final flags 60, anonymous static inner flags 60, nestmate access
  tokens 15, private enum switch helper properties 5. The same bytecode proofs
  apply; physical-name matches decrease when classes move. **37** justified
  generic inheritance adaptations remain separate. The other **1,238** raw
  properties include moves and unresolved Java API items, not proven artifacts.
- **881** class-version differences at matching physical names remain separate
  from raw properties. Version 51 versus 69 is recorded explicitly; version alone
  is never used to excuse another differing property.

Reproduce using `:jvm:languageJar`, `:jvm:compareModel` with explicit before/after
JAR properties, and `:jvm:auditLanguageAbi -Pabi.output=build/task14/step2-complete-audit`.
The report includes inventories, raw classifications, annotation equality and
per-property class matching. Java API cleanup (91 method Signature changes,
interleave signatures and small method items) remains deferred as approved.

## Task 14 comparative language tests

The new `:jvm:languageSuite` measurement compiles and runs the copied original
suite independently against the pinned and Fenix-built JARs. Each compiler and
runtime worker is isolated. Runtime classpaths contain the selected language,
pinned common/model, fixture classes, and exact explicit Java dependencies; they
do not include Fenix's frontend model. A local ArtifactResult adapter registers
these files with the historical metamodel; no resolver, remote module lookup,
CMR or JBoss runtime is introduced. Runtime acceptance of a candidate requires an
explicit SHA-256 property and still authenticates common/model. Normal defaults
are unchanged. A regression test checks default rejection, wrong digest
rejection, explicit acceptance and missing-support rejection.

The 185 copied test/resource inputs remain byte-identical to revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`; their manifest is verified before each
run. The original Ceylon entry points are default, javaa, metamodel, annotations,
jvm, resmod and serialization. Optional-module classes are omitted from the
runtime test archive as in the original harness. Resource files and a mapping
derived from the compiled fixture's real SourceFile attributes are packaged in
that archive, preventing a fallback to a runtime's unrelated mapping resource.
The original five-class LanguageUnitTestSuite contributes 19 Java tests.
WrappingTest is copied but excluded because it tests legacy compiler.wrapping,
which is absent here and outside the runtime suite's applicable Java selection.

| Group | Pinned | Fenix-built | Counted assertions / failures, each |
| --- | --- | --- | --- |
| default | Compile diagnostics | Same diagnostics | Not run |
| javaa | Passed | Passed | No counter; its inline Ceylon assertion passed |
| metamodel | Compiler exception | Same exception | Not run |
| annotations | Seven assertion failures | Same seven failures | 250 / 7 |
| jvm | Runtime metamodel error | Same error | 0 / 0 before error |
| resmod | Passed | Passed | 15 / 0 |
| serialization | Compiler exception | Same exception | Not run |
| Java suite | 19 passed, 0 failed | 19 passed, 0 failed | JUnit tests, not assertion counts |

Totals are **265 counted Ceylon assertions / 7 failed assertions per runtime**,
plus the successful Java interop entry and **19/19 JUnit tests**. This is partial
execution, not a fully passing language suite. Shared gaps are retained:

- default: four CODEGEN diagnostics in constructors.ceylon (277/292, anonymous
  function definite return; 331/340, nothing to return from).
- metamodel: JCErroneous cannot be printed as Java, position 28571, during
  JavaSourceLowering.eraseReferenceCastChecks.
- annotations: failed labels `module 1` through `module 6` and
  `import.annotated<Doc>`. These exercise the already recorded missing module
  import annotation carriers and synthetic checker imports in ordinary modules;
  Task 15's runtime carrier policy remains deferred.
- jvm: java.base/7 cannot resolve java.util.function.UnaryOperator while the
  historical runtime metamodel loads JDK 25 APIs.
- serialization: TypeParser.parseIterableAbbreviatedType sees a null unit during
  frontend semantic analysis of serialization.ceylon, line 26.

There are **zero differing outcomes, assertions or failed-check labels**. The
complete normalized diagnostics/trace comparison retains **one difference**:
the pinned JVM error trace has a StringBuilder.append frame before
Util.assertIsFailed; the Fenix-built trace does not. Bytecode evidence in
`build/task14/{pinned,fenix}-Util-bytecode.txt` shows historical javac's explicit
StringBuilder concatenation versus JDK 25's invokedynamic makeConcatWithConstants
in that unchanged native method. The error type/message and all other trace
lines match. This trace-only compiler artifact is listed, not hidden by the
comparison. Generated detailed reports are
`jvm/build/language-suite/{results.tsv,differences.tsv,outcome-differences.tsv}`
and the per-group compile/run logs. The completed measurement took **1m30s**;
the first correct SDK-plus-suite comparison took **2m24s** (seven SDK modules
compiled in 54.755s summed worker time).

Use `-PlanguageComparison.jar=jvm/build/language/ceylon.language-1.3.4-SNAPSHOT.jar`
with `:jvm:corpus` or `:cli:cliPrograms` for explicit candidate-runtime runs.
These use separate `sdk-comparison`, `corpus-comparison` and
`cli-programs-comparison` reports; pinned task defaults and must-pass
expectations remain intact.

Two differential compiler/Java API cases are retained for investigation:

- `expression/ExpressionTests/testErsErasureCasting`: pinned javac rejects an
  Object result where Callable is required; candidate compilation passes. The
  generated `ec_callableWithBonds` helper is raw against the pin and retains its
  Result/FirstArgs/SecondArgs parameters and nested Callable return against the
  candidate.
- `issues/IssuesTests_1000_1499/testBug1154`: pinned javac rejects Rest as outside
  Tuple's bound; candidate compilation passes. The generated bound is raw
  Sequential against the pin and Sequential<? extends Element> against the
  candidate.

The snapshots in each report's `stage-0/generated-java` expose the differences.
`JavaGenericLowering` erases a generic method when a bound owner is conflicting,
and erases a type application when its bound is conflicting/invalid. The
candidate's adapted ancestry permits useful generic declarations here. These
are compile-only manifest cases, not differing runtime results. They stay
listed as differential Java API/compiler quality items; no upstream-bug or
artifact exclusion is claimed. Ceylon-model equality remains zero.

### Final consumer measurements

| Measurement | Pinned | Fenix-built |
| --- | --- | --- |
| Corpus pass / total | 1,840 / 2,050 | 1,842 / 2,050 |
| Corpus compiled / ran | 1,821 / 234 | 1,823 / 234 |
| Locked corpus expectations | All 1,837 pass | All 1,837 pass |
| Corpus runner time | 13m14.939s | 10m57.563s |
| Corpus wall time | 14m20.851s, includes SDK rebuild | 10m58.596s, SDK up-to-date |
| Selected SDK modules compiled | 7 / 7 | 7 / 7 |
| SDK summed worker compilation | 64.494s | 55.816s |
| CLI programs | 125 / 125 | 125 / 125 |
| CLI runner time | 4m52.509s | 5m09.671s |
| CLI wall time | 4m53.758s | 5m11.809s |

The outcome/cause comparison covers every one of the 2,050 corpus records and
has exactly the two compile-only differences listed above, no runtime outcome
changes or locked regressions. The shared scope improvement also makes Bug2056
and KlsInlineObject pass against both JARs (pinned total 1,838 → 1,840). No corpus
or CLI oracle/expectation was changed. Remaining corpus failures are 210 pinned
and 208 candidate; these are measured gaps, not green cases.
All 125 CLI outcome/cause records match, as do all seven SDK compile outcomes.

Final `test --offline` is green: **836 reported tests**, zero failed/skipped,
**6m18.665s**; 516 JVM and 142 CLI tests reran, 178 unchanged frontend tests were
up-to-date. It precedes the final pinned corpus and CLI validations sequentially.
Both final validations are green, including every locked corpus case and all
125 CLI programs. The earlier Bug6840 regression was fixed before these runs;
its failure and correction remain recorded above rather than discarded.
The final language-suite workers total **42.853s pinned / 42.369s candidate**;
the complete JAR build, model/ABI comparison and language-suite command took
**1m56.883s**, including a **20.679s** language build. Its Ceylon model is still
zero differences, raw ABI 1,925, name-aligned diagnostic 983. Input snapshots
remain byte-identical; no additional native or Ceylon source adaptation was made.

Reproduce the two runtime measurements with the commands above. The full final
normal checks are `test --offline`, `:jvm:corpus --offline`, then
`:cli:cliPrograms --offline`. Logs, times, every corpus/CLI/SDK differential row
and final model/ABI reports are under `build/task14`; per-runtime suite reports
are under `jvm/build/language-suite`. The selected Fenix-built JAR SHA-256 is
`33b3d43ca549ed0a4c26efba55c1b4dbfa0f09b503bc439328e4e3cea1774a9e`.
