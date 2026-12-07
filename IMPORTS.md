# Legacy source provenance

## Runtime support built from source (Task 15)

| Original path / group | Legacy revision | Adaptation |
| --- | --- | --- |
| `common/src/**` (complete Java sources/resources) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Copied to `model/src/common`; dedicated source set produces the runtime common JAR without a pinned binary. Original packages, headers and resources unchanged. |
| `model/src/**/*.java` (except unused fork-dependent `loader/ClassFileUtil.java`) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Copied to `model/src/main`; one shared source set reconciles runtime reflection/model contracts with the compiler adaptations. No package-list resources, repository implementation or forked javac. |
| `model/src/org/eclipse/ceylon/model/cmr/JDKUtils.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | `// Fenix:` runtime versions are numeric; packages/exports come from `ModuleFinder.ofSystem()` / boot-layer `ModuleDescriptor`s. Retain only the 12 historical pre-9 aliases; remove package-list loading. |
| `model/src/org/eclipse/ceylon/model/loader/Java9ModuleReader.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | `// Fenix:` public `ModuleDescriptor.read` replaces forked classfile APIs for explicit JAR descriptors. |
| `model/src/org/eclipse/ceylon/model/loader/model/LazyModuleManager.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | `// Fenix:` share only packages exported without qualification by the actual system descriptor. |
| `model/src/org/eclipse/ceylon/model/typechecker/util/JdkModules.java` (existing alias adaptation), `compiler-java/.../codegen/AbstractTransformer.java` and Fenix JDK bridges | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Compile-time module/package/export inventory comes from the public `javax.lang.model` API of the same stock javac target (`--release 25`); no running-JVM inventory or fixed package/module list. Missing alias targets give a specific diagnostic unless an explicit artifact supplies the module. |
| `model/src/org/eclipse/ceylon/model/{loader/**,typechecker/**}` and `common/src/**` (consolidation) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Compiler/runtime share `model/src/main/java`; common helpers share `model/src/common/java`. Retain runtime local artifact/package support, compiler metadata fixes and aliases; target-JDK and running-JVM inventories share one provider class. |

## Language bootstrap (Task 13)

| Original path / group | Legacy revision | Adaptation |
| --- | --- | --- |
| `language/src/**/*.ceylon` (230 files) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Byte-identical copies under `jvm/src/language/src`; all declarations supply bootstrap models, with the original 25-file native swap list selecting 205 files for emission. |
| `language/runtime/**/*.java` (163 files) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Copies under `jvm/src/language/runtime`, compiled together with generated Java. Only the eight primitive-array wrappers replace `javax.annotation.Generated` with `javax.annotation.processing.Generated`, each marked `// Fenix:`. No reflective-access adaptations. Further native adaptation is listed separately below. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/AbstractTransformer.java` (`simpleAnnotationModels`) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Restore the legacy bootstrap option through an invocation-local Context key shared by every transformer; compact annotation metadata is enabled only for the language bootstrap. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/{Naming,AbstractTransformer,ClassTransformer}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Scoped Java aliases for inherited method type parameters that collide with enclosing type parameters; preserve model identities and metadata names while printing stock Java source. |
| `language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/meta/ClassInitializerConstructor.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | `// Fenix:` erase only `getType(): ClassModel<?,?>` to raw `ClassModel`; add its previously absent `@TypeInfo("ceylon.language.meta.model::ClassModel<ceylon.language::Object,ceylon.language::Sequential<ceylon.language::Object>>")`, exported from the pinned loaded getter model by `:jvm:modelMemberMetadata`. Ancestry, type-parameter bounds, bodies and all existing metadata unchanged. Full class model comparison: zero differences. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/{AbstractTransformer,ClassDefinitionBuilder}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Bootstrap-only @Class ancestry uses the actual swapped native superclass header (e.g. Exception), rather than that header's parent (Throwable); ordinary consumers retain existing behavior. |

Task 15 local getter/setter adaptation at the same legacy revision:

| Original path / group | Legacy revision | Adaptation |
| --- | --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/CeylonTransformer.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | `// Fenix:` local getters omit the Java-illegal forward setter class literal; preserve the setter's getter back-reference. No classfile link repair. |
| `language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/RuntimeModelLoader.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | `// Fenix:` for a local getter with the default absent link, inspect its actual Java nest members for a `@Setter` whose getter back-reference equals that class. Supply the inverse link only to the reflection model loader; no names guessed, annotations rewritten or Ceylon APIs changed. Original `metamodel/locals.ceylon` compiles/runs unchanged. |

## Selected SDK consumers (Task 11)

| Original path / group | SDK revision | Adaptation |
| --- | --- | --- |
| `ceylon-sdk/source/ceylon/{collection,buffer,file,io,math,numeric,interop/java}/**` (175 Ceylon files, 11 Java helpers) | `e19b70e4d747426d7c657440f657937fc362dc73` | Byte-identical source fixtures under `jvm/src/test/resources/sdk-source`; preserve original headers. Module descriptors declare `1.3.4-SNAPSHOT`; their implicit language import uses Fenix's pinned 1.3.4 language graph. Compile with the dedicated `:jvm:sdkModules` task, explicit preceding SDK outputs and JDK inputs. No SDK tests, third-party libraries, sibling-checkout reads or binary SDK artifacts. The checkout's old `build.properties` says `1.3.3-SNAPSHOT`; it is not an input and does not override the module descriptors. |

## Legacy compiler corpus (Task 5)

| Original path / group | Legacy revision | Adaptation |
| --- | --- | --- |
| `compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/**` (2,164 `.ceylon`, 1,600 `.src`, 116 Java fixtures) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Byte-identical inputs under `jvm/src/test/resources/legacy-corpus`; preserve GPLv2/Classpath Exception headers. Exclude `bc`, `cargeneration`, `cmr`, `compat`, `fordebug`, classfile/model-loader tests (`model`), fork recovery tests (`recovery`), and Java harness/suite classes. Derive `cases.tsv` source batches, reference paths, expected diagnostic lines and invocations from the legacy `*Tests*.java` classes and `CompilerTests`; no legacy checkout access during the build. See the corpus README for coverage and harness limits. |

Imported from Eclipse Ceylon revision `060c4faecbcf0f334565832354683b4bb1d31e2c` in the legacy checkout. The checkout was read only during extraction; it is not a build or runtime input. Original copyright/license headers are preserved. Component Apache 2.0 licenses from `model/LICENSE`, `common/LICENSE`, and `typechecker/LICENSE` are in `licenses/`; the applicable ANTLR notice is extracted from `dist/NOTICE`. These are also included in project JARs. New integration code follows the same Apache 2.0 license.

## Transformer codegen import (Task 2)

All groups below use legacy revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.
The unchanged codegen copy is commit `5b525026`; adaptations retain the original
packages, headers and line endings. `licenses/compiler-java-LICENSE` is copied
from `compiler-java/LICENSE` (GPLv2 with Classpath Exception).

| Original path / group | Adaptation |
| --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/*.java` (79 files) | Import unchanged first; replace langtools with Fenix syntax, qualified names and Ceylon model queries. Delete CeylonClassWriter and CeylonFileObject fork wrappers, options/Target/repository paths; explicit Deferred entries in javac-surface.md. Task 8 deletes the unused JavaPositionsRetriever and its static AbstractTransformer collector; Fenix JavaPrinter tracks emitted lines directly. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/recovery/*.java` (13 files) | Keep recovery logic; only Errors changes Context import. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/{TypeFactory,SourceDeclarationVisitor}.java` | Keep Unit/model helpers and source visitor; replace compiler Context bootstrap with explicit checked-model registration and Fenix Context/List. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/util/Util.java` | Retain quoting, copying and declaration helpers; delete archive/repository paths and fork ClassSymbol helpers. |
| `common/src/org/eclipse/ceylon/common/{BooleanUtil,JVMModuleUtil,Nullable}.java` | Unchanged self-contained helpers, imported into jvm. |
| `model/src/org/eclipse/ceylon/model/loader/{NamingBase,LanguageAnnotation,ModelCompleter,JvmBackendUtil}.java` | Keep naming/model behavior and completion contract; inline qualified metadata names instead of AbstractModelLoader constants; delete repository/static-metamodel I/O from JvmBackendUtil. |
| `model/src/org/eclipse/ceylon/model/loader/mirror/*.java` (12 files) | Unchanged mirror interfaces/value types; no mirror implementation or classfile loader. |
| `model/src/org/eclipse/ceylon/model/loader/model/{AnnotationProxyClass,AnnotationProxyMethod,FieldValue,JavaBeanValue,JavaMethod,JavaParameterValue,LazyClass,LazyClassAlias,LazyContainer,LazyFunction,LazyInterface,LazyInterfaceAlias,LazyTypeAlias,LazyValue,LocalDeclarationContainer,SetterWithLocalDeclarations}.java` | Keep model wrappers; replace loader metadata constants with qualified names; call the split annotation target helpers. No LazyModule/manager/package repository infrastructure. |
| `model/src/org/eclipse/ceylon/model/loader/model/AnnotationTarget.java` (model-dependent helper methods) | Extract as AnnotationTargets in the same package under jvm so the existing model-core enum does not depend on jvm's lazy/mirror types. Original methods/behavior and Apache header retained. |

Task 4 additions at the same legacy revision `060c4faecbcf0f334565832354683b4bb1d31e2c`:

| Original path | Adaptation |
| --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/ForcedCaptureVisitor.java` | Imported unchanged for CeylonEnter-order capture preparation. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/MethodOrValueReferenceVisitor.java` | Preserve capture analysis; explicitly import checked model Package instead of the legacy loader subclass. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/JvmMissingNativeVisitor.java` | Preserve native checks; accept a language native header only when its generated owner is present in the authenticated pinned runtime. |

Task 6 adaptations at the same legacy revision:

| Original path | Adaptation |
| --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/Decl.java` | Recognize pinned scalar value types in checked source models as well as binary LazyClass metadata. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/BoxingDeclarationVisitor.java` | Expose existing declaration boxing, raw-type and erasure rules for source-loaded language declarations before application preparation. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/{ExpressionTransformer,ClassTransformer}.java` | Reuse legacy model-derived outer-this/$this/static-owner selection for stock-Java generic invocation syntax, including default delegates and setters; retain checked expression result syntax for helper signatures and result casts after generic receiver erasure; reuse signed-literal parsing in Byte optimization and make primitive operand widening explicit in Java source. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/CallBuilder.java` | Carry checked Invocation result syntax into LetExpr, including statement calls that bypass transformExpression and ordinary calls wrapped later by named arguments. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/Naming.java` | Map anonymous native class types to their historical singleton binary owners, matching their value declarations. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/StatementTransformer.java` | Preserve legacy type tests for expression-selector cases without narrowing bindings; restore the ordinary continue target inside a nested while during optimized range lowering. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ExpressionTransformer.java` | Preserve unsigned Byte.string through boxed template formatting; give comprehension context helpers fresh synthetic names for stock Java method namespaces; copy cached comparison type arguments before selecting primitive widths; retain Boolean result syntax for membership LetExpr and unboxed String operator syntax before boxing for stock-Java constant limits. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/CallableBuilder.java` | Reuse applied Callable result erasure/boxing for Ceylon static method references, matching instance references. |
| `model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java` | Expose existing binary erasure/untrusted flag preparation to the checked-language ABI bridge; retain declaration identity and Ceylon types. |

Fenix-owned `CeylonModelLoader`, `JdkModelProjection`, `CeylonLog` and `TreeTools` supply only the
members used by the port: checked-model queries and public-javac JDK type-header
projection, source/position diagnostics, and syntax copying/naming. They do not emulate javac semantics. No build task
reads the reference checkout. The old backend files are unchanged.

Task 6 round 2 compiled-model imports at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`:

| Original path / group | Adaptation |
| --- | --- |
| `model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java` | Preserve metadata/declaration completion; omit repository and alternate-JDK setup, use the split AnnotationTargets helpers, and bind binary language imports to the one checked/pinned graph. Checked language source packages remain source models; other pinned language packages load their real binary descriptors. |
| `model/src/org/eclipse/ceylon/model/loader/{ModelLoader,ModelResolutionException,ParameterNameLexer,ParameterNameParser,ParameterNameParserException,SimpleReflType,Timer,TypeLexer,TypeParser,TypeParserException}.java` | Unchanged loader contracts, type/parameter metadata parsers and helpers. |
| `model/src/org/eclipse/ceylon/model/loader/model/LazyModule.java` | Preserve package/module lookup; remove repository artifact package-list loading. Inventories come from explicitly supplied classfiles. |
| `model/src/org/eclipse/ceylon/model/loader/model/LazyPackage.java` | Unchanged source/binary package lookup and metadata completion. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/AnnotationLoader.java` | Unchanged annotation-constructor and Java annotation proxy decoder. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/CeylonModelLoader.java` (`setupSourceFileObjects`) | Port source declaration/descriptor registration into ClassFileModelInputs using the existing SourceDeclarationVisitor and Naming rules, so explicit sources take precedence over earlier classfiles. |

Task 11 adaptations at the same legacy revision:

| Original path / group | Adaptation |
| --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/{AbstractTransformer,CeylonTransformer,ExpressionTransformer}.java` | Retain checked getter/array/sequence helper results and primitive JVM kinds, select raw static value-type owners, cast covariant iterable spreads at the invariant runtime constructor, and preserve Java iterator binding names and wildcard element projections. Original transformer decisions remain; these adapt them to stock Java syntax. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/AnnotationLoader.java` | Decode the authenticated runtime's annotation-constructor metadata onto existing checked language Functions as well as binary LazyFunctions, retaining declaration identity and using the supplied method's declaring class for default arguments. |
| `model/src/org/eclipse/ceylon/model/loader/impl/reflect/mirror/{ReflectionClass,ReflectionType}.java` (mirror contracts) | ClassFileMirrors projects interfaces without an Object superclass and treats void.class annotation sentinels as primitive, matching the legacy reflection mirror contracts. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/UnsupportedVisitor.java` (native-backend gate) | Apply the JVM backend selection gate in CeylonTypechecker preflight so JavaScript-only dynamic bodies are not diagnosed as JVM constructs. |

Fenix-owned ClassFileMirrors and ClassFileModelInputs connect the legacy loader to
JDK 25 ClassFile data from explicit dependencies, the authenticated runtime snapshot
and jrt. JdkProvider uses immutable facts from the running JDK; no repository,
reflection, user class loading or javac internals are involved.

Task 9 additional corpus support inputs at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`:

| Original path / group | Adaptation |
| --- | --- |
| `compiler-java/test/java8/src/com/ceylon/java8/{Interface,Test,TypeAnnotation,TypeAnnotations}.java` | Copied unchanged under `legacy-corpus/support/java8`; compile as the separate `com.ceylon.java8/1` prerequisite used by IssuesTests_1000_1499. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/AbstractTransformer.java` (`getImportVersionFromDescriptor`) | Match canonical legacy JDK aliases when retaining source import versions in emitted module metadata. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/CeylonTransformer.java` (`transformModuleDescriptor`) | Apply the approved plain-Java policy: omit import annotation carriers whose historical names are illegal Java identifiers; retain dependency metadata and legal carriers. Annotated omitted carriers have the documented Phase 4 metamodel limitation. |

## Current JVM runtime provenance

Task 6 round 2 frontend imports, revision `060c4faecbcf0f334565832354683b4bb1d31e2c`:

| Original path / group | Adaptation |
| --- | --- |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/ModuleVisitor.java` | Preserve descriptor validation and metadata; replace repository namespace constants with their literal syntax. Fenix ModuleSourceMapper keeps only node/dependency links. |
| `model/src/org/eclipse/ceylon/model/typechecker/util/ModuleManager.java` | Preserve in-memory registry and package binding; remove artifact/repository overrides. |
| `common/src/org/eclipse/ceylon/common/Versions.java` | Unchanged version/metadata constants. |
| `common/src/org/eclipse/ceylon/common/ModuleUtil.java` | Extract module identity/namespace and binary-version helpers; omit filesystem/repository helpers and Android selection. |
| `model/src/org/eclipse/ceylon/model/cmr/JDKUtils.java` (JDK alias table) | Extract as JdkModules; use the running JDK's modules and feature version instead of historical package lists, retaining 7/8 module aliases. |

The pinned historical language, common and model JARs supply JVM language
implementations. Callers provide those JARs as explicit local inputs.
Fenix retains the original source-checking bootstrap in `typechecker` and the
applicable notices above. The JVM backend's former resource tree contained
169 native source and support resources. It and the three numeric metadata
classfiles generated from its inputs were retired in M24. The import entries
below also document historical implementations.
[Runtime provisioning](docs/usage/jvm-execution.md#run-the-upstream-range-application)
[M24 cutover](docs/history/r4-gate-audit.md#first-version-runtime-and-resource-removal)

## M47 native Array materialization

`language/src/ceylon/language/Array.ceylon` remains byte-for-byte upstream
at the pinned revision (12,074 bytes, Git blob
`fc0c525bdb64d86e42845b7d577a14be9fd604f1`, SHA-256
`42cbacc8d032d18bc8bb7477ee180acf5afb2e5bbc97e304773d53ec29debaa6`).
Bootstrap verifies the whole resource and obtains the checked default
constructor and three native members by declaration identity.

The Array emitter in
`jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/JavaEmitter.java` adapts
`language/runtime/ceylon/language/Array.java` (Git blob
`983718b9bd32c05aa2233eab93d392a1fba50892`). The constructor call at
116–121 and the stream drain at 161–175 retain one iterator acquisition,
an ArrayList, and the identity comparison with Finished. The generated
owner uses a private Object array to store the existing stream carriers.
The size and empty checks at 1057–1066 use the backing length. The
ArrayIterator index and terminal sentinel at 1135–1149 and the fresh
iterator at 1202–1205 use the generated Iterator interface and slot.
The original Apache 2.0 header is retained with the adapted code.
These four native entry points execute in M47. The upstream List fast
path, reified storage specialization and remaining native Array surface
are outside this extraction. No original Ceylon body gets new execution
credit in M47.

## M48 sequence owners and Array delegates

The whole bundled `ArraySequence.ceylon`, `Sequence.ceylon`,
`Sequential.ceylon`, `Empty.ceylon` and `List.ceylon` are byte-identical
to `language/src/ceylon/language/` at the pinned revision. The compiler
now verifies each resource's size and SHA-256.

| File | Bytes | Upstream Git blob |
| --- | ---: | --- |
| ArraySequence.ceylon | 4337 | `18ea38cc3f6a033f1386a101d73c01330804d4d1` |
| Sequence.ceylon | 15465 | `c27800e28dc85aa48ddaf9f21565d1646067fe37` |
| Sequential.ceylon | 8147 | `a0fbb3117fa054a4e622144beb8a4d16525a6240` |
| Empty.ceylon | 7676 | `98cfe862ecc3d7dd084c5abc61e033c28dd821e0` |
| List.ceylon | 29399 | `4aca2da73ac902f20afcd843cdde9e33f9686015` |

Execution selects 38 unchanged member bodies and the ArraySequence
initializer. This covers twelve ArraySequence refinements, four Sequence
refinements, eighteen Empty refinements, the three List fallbacks, and
`emptyIterator.next()`. The sealed checker shape and virtual sequence slot
use Sequential declarations. ArraySequence retains its backing field and
nonempty and nullable assertion nodes. The five inherited Iterable bodies
on ArraySequence were already counted as reused. These owners retain their
original headers. Only the selected closure is executable.

The native `Array.java` revision and blob are the ones recorded above.
The adapted emitter retains empty-singleton selection and the shallow
backing copy from lines 1629–1670 and 2000–2008. It keeps the long index
bounds before conversion at 1228–1236, first and last checks at
1910–1924, and callback order, null skipping and short-circuit behavior
from 1744–1817, 1892–1904 and 2118–2126. Reference arrays replace the
upstream storage branches. The generated private callback interfaces
replace the legacy Callable ABI. One element-nullability bit travels
with the backing Array and one result-nullability bit through the reduce
slot when sequence owners are emitted. They support the original
ArraySequence membership assertions and leave the existing producer
absence operation intact. There is no new external runtime input.

## M49 original Iterable.sequence

`language/src/ceylon/language/Iterable.ceylon` remains byte-identical to
the pinned upstream revision. The compiler now selects the checked
`sequence()` body at lines 294–304, including `Array(this)`,
the branch on `array.empty`, the empty-intersection assertion bound to
`[]`, and `ArraySequence(array)`. This adds one original executable
member. The existing private Sequence, Empty and native Array methods
share its virtual slot. The original inherited body wraps the newly
materialized Array directly. The native Array override continues to
make its shallow copy.

The virtual slot carries whether its applied Element type admits the
null value. The original constructor uses this for its backing Array,
while the checked assertion reads the separate producer absence
operation. The assertion message comes from its original source
annotation. No Ceylon source or native runtime implementation was
changed for M49.

## M50 original List.get

M50 selects the original checked `List.get(Integer)` body at lines
81–82 from the byte-pinned `List.ceylon` recorded above. The body
dispatches to the existing `ArraySequence.getFromFirst` and
`Empty.getFromFirst` refinements. The M48 native bounds check is reused
with its full-width Integer argument. M50 adds one executable original
member without changes to Ceylon library source or native runtime code.

The imported `ExpressionVisitor` analyzer now refines element indices
using the normalized signed decimal and full-width hexadecimal and
binary Integer forms. It narrows a position only after matching a
known tuple element. Malformed and overflowing literals keep their
existing diagnostic paths.

## M51 original eager selection

The pinned `language/src/ceylon/language/Iterable.ceylon` and
`Empty.ceylon` at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`
supply two additional executable bodies. `Iterable.select` at lines
949–952 calls the existing `filter` and `sequence` slots. `Empty.select`
at lines 184–185 returns `this`. Both files retain their whole-file pins.
ArraySequence inherits the original Iterable body.

The JVM compiler passes the applied Element nullability through the
private select slot to the existing sequence slot. Exact Empty keeps
its checked `[]` result and the predicate's uninhabited input. The two
original bodies use existing runtime owners. There are no Ceylon source
or native implementation changes.
[M51 execution evidence](docs/history/milestone-51-eager-selection.md)

## M52 original one-ended sequence slices

The byte-pinned source at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` supplies five additional
executable members from `language/src/ceylon/language/`.

- `ArraySequence.ceylon` lines 136–158 provide `spanFrom` and `spanTo`.
- `Empty.ceylon` lines 113–118 provide the canonical empty refinements.
- `Sequence.ceylon` line 68 provides the `lastIndex` getter rooted in
  `List.ceylon`.

`Ranged.ceylon`, already bundled, now has a whole-file pin for its
`spanFrom` and `spanTo` declarations. The pinned `List` refinements
also identify method calls on an explicit `Sequence|Empty` view.
The compiler implements the native backing calls identified by
`Array.ceylon` lines 173–176. These
private operations clamp the signed Integer bound before narrowing and
preserve the backing array's nullability flag on a shallow copy. All
six library files retain their pinned upstream bytes.

The imported `ExpressionVisitor` reuses the full-width index literal
reader for suffix type refinement. It narrows only within the known
tuple size, preserving fixed tuple inference for valid suffixes.
[M52 execution evidence](docs/history/milestone-52-one-ended-slices.md)

## M53 original inclusive sequence spans

The existing byte pins at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` now supply
`ArraySequence.span` at lines 120–134 and `Empty.span` at lines
109–110. The nonempty body reuses the original `Sequence.lastIndex`
getter and identifies each backing range and construction by checked
node identity. The associated `Ranged`, `List` and `Sequence`
declarations supply the virtual member identities.

The private native operation mapped to `Array.ceylon` lines 171–172
compares the signed endpoints, clips them before narrowing, then
copies the selected references. The descending path reverses the
copy. Both paths retain the backing Element nullability flag.
[M53 execution evidence](docs/history/milestone-53-inclusive-spans.md)

## M54 original length-based sequence slices

The byte-pinned sources at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` supply
`ArraySequence.measure` at lines 108–118, `Empty.measure` at lines
105–106 and the reused `Sequence.lastIndex` at line 68. The verifier
binds the checked `Ranged`, `List`, `Sequence`, `ArraySequence`, `Empty`
and `Array` declarations and identifies the original backing range at
`ArraySequence.ceylon` line 116 by receiver and parameter identities.

The private native adaptation maps to `Array.ceylon` lines 177–178
and follows `language/runtime/ceylon/language/Array.java`'s `measure`
endpoint arithmetic. It computes the signed exclusive end before
clipping the original start at zero and the end at the backing size.
The original Ceylon guard establishes positive overlap before the
adaptation copies the selected references and their Element nullability
flag. The Ceylon sources remain byte-identical to the pinned sources.
[M54 execution evidence](docs/history/milestone-54-measured-slices.md)

## M55 original immutable sequence position queries

The byte-pinned sources at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` supply `List.getFromLast`
at lines 99–100 and `List.defines` at lines 125–126. The exact Empty
refinements at lines 29 and 38 return `null` and `false`. The existing
bundled `Correspondence.ceylon` is now pinned for its formal `defines`
declaration at line 53. All three sources match upstream byte for byte.

The original bodies use the existing virtual size and forward lookup
slots. The generated JVM comparison follows the middle snapshot and
short-circuit order of `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ExpressionTransformer.java`
at lines 2545–2557 and its `WithinTransformation` helper in the same
upstream revision. This increment adds no native adaptation or library
source edit.
[M55 execution evidence](docs/history/milestone-55-sequence-positions.md)

## M56 original eager projection on Array

The existing bundled Array, ArraySequence, List, Sequence, Sequential, Empty,
Iterable and Iterator sources match upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The exact Array member resolves
to List.collect, matching the forwarding method in
`language/runtime/ceylon/language/Array.java:2754–2756`.

The JVM lowers the checked `language/src/ceylon/language/List.ceylon:623–645`
body and its local indexed getter at lines 638–641, the private getElement
at lines 102–110, and the iterator and cursor next at lines 158–173. The local
List captures the Array and callback, initializes its size from the Array,
and gives each cursor its own size and index. Both indexed receivers
call the same original getElement body. Its assertion reads the nullability
of the receiver's applied Element. The checked local lastIndex getter
delegates to the outer List and has no callers in this constructor path.
The cursor's string member lies outside that path.

The bounded native List copy adapts the size and iterator path in
`Array.java:createArrayFromList` at lines 280–405. It allocates private
reference storage at the projected List's size, obtains one cursor and
advances it exactly that many times. The copy preserves the callback's
references and uses a separate applied Result nullability bit. The
original ArraySequence constructor and its backing-Array assertion consume
the copy. Native Array indexed reads, stored size, emptiness and the
existing stream constructor retain their previous representations.
[M56 execution evidence](docs/history/milestone-56-array-collect.md)

## M57 original eager projection on immutable sequences

The checked Sequence, List and Empty declarations resolve to one private
dispatch slot on materialized sequence receivers. The executed nonempty
body is `language/src/ceylon/language/ArraySequence.ceylon:92–98`. It calls
the inherited List.collect on its backing Array with the same applied
Result nullability and evaluates the original nonempty assertion before
return. The Empty body at `language/src/ceylon/language/Empty.ceylon:179–181`
returns its receiver.

The in-tree Ceylon bodies match upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The projection uses M56's native
List forwarding and copying adaptations. Both the ArraySequence
override and the existing List body receive source-map entries.
[M57 execution evidence](docs/history/milestone-57-sequence-collect.md)

## M58 original map on nonempty streams

The checked `map<Result>` declaration and comprehension at
`language/src/ceylon/language/Iterable.ceylon:406–409` now execute on exact
nonempty streams. The projected producer retains the original owner's
absence guarantee. Materialization uses the existing original
`Iterable.sequence` body at lines 294–304 and its linked native Array path.
Both executed bodies already count toward the original body total. The Ceylon
inputs remain byte-identical to revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, with zero new native adaptations.
[M58 execution evidence](docs/history/milestone-58-nonempty-stream-map.md)

## M59 original eager projection on Iterable

The unchanged `language/src/ceylon/language/Iterable.ceylon:932–936`
adds one executed body. The checker verifies the applied generic
callback and the original virtual `map` and `sequence()` calls. The
generated Iterable owner implements their composition in the private
collect slot shared with the M57 ArraySequence and Empty refinements.
Exact Array uses the M56 List path. The Ceylon inputs match upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`, and this scope adds zero
native adaptations.
[M59 execution evidence](docs/history/milestone-59-iterable-collect.md)

## M60 original sequence boundaries and windows

The pinned formal `List.lastIndex` at
`language/src/ceylon/language/List.ceylon:115` identifies the shared
virtual getter. The existing original Sequence body at
`Sequence.ceylon:68` supplies the nonempty result.
`Empty.ceylon:67` supplies the exact null result.

The original `Sequential.initial` and `Sequential.terminal` bodies
at `Sequential.ceylon:80–89` execute through the existing virtual
`spanTo` and `spanFrom` slots. `Empty.ceylon:235` and
`Empty.ceylon:238` return the original Empty receiver. M60 adds five
executed bodies and reuses the existing Sequence.lastIndex and slice
implementation, with zero new native adaptations. The Ceylon inputs
match upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`.
[M60 execution evidence](docs/history/milestone-60-sequence-boundaries.md)

## M61 original first and last matching indexes

The pinned loops in `language/src/ceylon/language/List.ceylon:414–447`
and the exact Empty refinements at `Empty.ceylon:245–250` add four
executed bodies. The backend lowers the original directional bounds,
ordered exists and predicate conditions, updates and returns. The
checked reads dispatch through the existing size and indexed getter
slots. Empty preserves its Nothing-input callback contract. The
Ceylon inputs match upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`.
M61 adds zero native adaptations.
[M61 execution evidence](docs/history/milestone-61-matching-indexes.md)

## M62 original lazy matching indexes

The checked comprehension in `language/src/ceylon/language/List.ceylon:399–406`
and the Empty refinement at `Empty.ceylon:241–242` add two executed
bodies. The checked `0:size` source uses a compiler-owned bounded
cursor over the same immutable sequence owners. The original
virtual indexed read, presence test, predicate call and yielded
index execute through the existing producer. The Ceylon sources
match upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`.
M62 adds zero native adaptations.
[M62 execution evidence](docs/history/milestone-62-lazy-indexes.md)

## M63 original one-sided sequence trim

The original List bodies at `language/src/ceylon/language/List.ceylon:499–513`
and `List.ceylon:522–536` run their guarded directional spans over the
owned sequence size. The original Sequential wrappers at
`Sequential.ceylon:109–114` and `Sequential.ceylon:120–125` call the
verified List implementations and materialize the result through
the existing virtual sequence slot. The Empty refinements at
`Empty.ceylon:256` and `Empty.ceylon:259` return their receiver.
These are six additional executed bodies. The Ceylon sources match
upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`. M63 adds zero
native adaptations.
[M63 execution evidence](docs/history/milestone-63-one-sided-trim.md)

## M64 original two-ended sequence trim

The original List body at `language/src/ceylon/language/List.ceylon:457–490`
executes both guarded directional spans and the original break and
exhaustion branches. The Sequential wrapper at `Sequential.ceylon:98–103`
calls the exact List implementation and materializes its result through
the existing virtual sequence slot. The Empty refinement at
`Empty.ceylon:253` returns its receiver. These are three additional
executed bodies. The Ceylon sources match upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`. M64 adds zero native adaptations.
[M64 execution evidence](docs/history/milestone-64-two-ended-trim.md)

## M65 original immutable sequence sort

Two original Ceylon bodies execute from revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The ArraySequence
refinement at `language/src/ceylon/language/ArraySequence.ceylon:100–106`
calls the pinned native Array declaration and checks the original
nonempty assertion before returning. The Empty refinement at
`language/src/ceylon/language/Empty.ceylon:175–177` returns its
receiver. Both files and the already executable Comparison cases
remain byte-identical to upstream.

The milestone adapts one native path from
`language/runtime/ceylon/language/Array.java:1930–1938, 2423–2472`
(Git blob `983718b9bd32c05aa2233eab93d392a1fba50892`). On the
nonempty branch, the generated private Array carrier clones its
reference storage, stably sorts the clone with JDK `Arrays.sort`,
and constructs the original ArraySequence with the same element
nullability. Comparator signs come from the original singleton
identities. An empty Array returns canonical Empty. The native
adaptation uses Fenix's existing reference storage and private
binary callable interface in place of the legacy mutable list
adapter and callable ABI.
[M65 execution evidence](docs/history/milestone-65-sequence-sort.md)

## M66 original lazy stream limits and skips

The unchanged `Iterable.ceylon` from revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` supplies six executed
bodies. `skip` and its iterator are at
`language/src/ceylon/language/Iterable.ceylon:1021–1037`. `take`,
its wrapper's iterator and first getter, and its nested cursor's next
are at lines 1053–1072. The unchanged `Empty.ceylon` supplies the
two self-returning refinements at lines 195–199. Each body is selected
by checked declaration identity. The JVM backend models the lexical
captures and mutable cursor counter using existing private object fields.
The original loop, short-circuit test, increment expressions and virtual
property and iterator calls use their checked source terms.

The pinned JVM compiler's `ExpressionTransformer.transform(Tree.SequenceEnumeration)`
and `AbstractTransformer.makeEmpty()` establish that the empty stream
expression in `take` returns the language singleton. This uses the
existing Fenix Empty owner. M66 adds zero source adaptations and zero
native adaptations.
[M66 execution evidence](docs/history/milestone-66-lazy-stream-slices.md)

## M67 original Subsequence tails

The unchanged `language/src/ceylon/language/Sequence.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` supplies the Sequence
tail defaults at lines 87–97 and the nested Subsequence constructor
assertion and seven selected refinements at lines 332–370. The original
`Sequence.sequence()` at line 80 also runs on Subsequence. The unchanged
`Empty.ceylon` supplies both self-returning tail refinements at lines
76 and 80. The original List lookup and Iterable take and skip continue
to supply the indexed read and iterator paths.

The JVM lowering stores the original captured owner and inclusive bounds
in private fields. It preserves the captured owner's element nullability
for the checked first and last assertions. Nested tails capture the same
outer owner as their input view. M67 adds eleven executed member bodies
and an original constructor assertion, with zero Ceylon source or native
implementation adaptations.
[M67 execution evidence](docs/history/milestone-67-subsequence-tails.md)

## M68 original Subsequence navigation

The unchanged sources at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`
supply thirteen newly executed member bodies under `language/src/ceylon/language/`.
`Sequence.ceylon` supplies `sublist` and both wrappers at lines 99–117,
the inherited `spanFrom`, `spanTo` and `measure` at lines 253–265,
and the Subsequence `sublist` and `span` refinements at lines 372–387.
`Empty.ceylon` supplies the three self-returning sublist refinements at lines
225–232. `Integer.ceylon` supplies the original Ceylon-bodied `smallest` and
`largest` at lines 134–140. Four checked calls use named `from` and `to`
arguments. The JVM backend lowers those arguments in their original order.

Subsequence dispatch reuses the existing ArraySequence and Empty slice
bodies and the existing List and Sequential boundary, search and trim
bodies. There are zero Ceylon source and zero native implementation
adaptations. [M68 execution evidence](docs/history/milestone-68-subsequence-navigation.md)

## M69 original Reverse traversal

The unchanged sources at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`
supply eleven newly executed member bodies under `language/src/ceylon/language/`.
`Sequence.ceylon` supplies `Sequence.reversed` at line 122, the private
`getElement` at lines 270–278, the bounds and indexed reads of the Reverse
owner at lines 284–293, and its iterator and private cursor at lines 298–304.
`Empty.ceylon` supplies the self-returning `reversed` at line 53.

The JVM backend stores the captured physical owner and gives each cursor its
own index. It lowers the original postfix decrement and dispatches
`getFromFirst` on the captured owner inside the original `getElement`.
The original failed-null-read assertion uses the owner's element nullability.
There are zero Ceylon source and zero native implementation adaptations.
[M69 execution evidence](docs/history/milestone-69-reverse-traversal.md)

## M70 original Reverse slicing and navigation

The same pinned `language/src/ceylon/language/Sequence.ceylon` executes one
additional unchanged body, `Reverse.span` at lines 295–296. The two checked
calls to `outerIndex` translate the endpoints in argument order, and the
resulting span dispatches on the captured owner. Reverse and Subsequence
reuse the existing Sequence, Sequential and List navigation bodies.
The JVM uses the captured owner's element nullability when constructing a
Subsequence. There are zero Ceylon source and zero native implementation
adaptations. [M70 execution evidence](docs/history/milestone-70-reverse-navigation.md)

## M71 original Sequence projection on views

The JVM lowers the unchanged `language/src/ceylon/language/Sequence.ceylon`
body at lines 158–175 from pinned revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Its local List keeps a lazy
`lastIndex`, captures `outer.size` during initialization and calls the
original private `Sequence.getElement` before applying the callback.
The projected List reads its results through the distinct original
`List.getElement` and iterator. Both projection adapters use the existing
M56 native List copy, which materializes the result before the
`ArraySequence` constructor returns. The ArraySequence and Empty
refinements retain their existing dispatch. There are zero Ceylon source
and zero native implementation adaptations.
[M71 execution evidence](docs/history/milestone-71-sequence-view-collect.md)

## M72 original Sequence sort on views

The JVM lowers the unchanged `language/src/ceylon/language/Sequence.ceylon`
body at lines 146–155 from pinned revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. It constructs `Array(this)`,
calls the verified native `Array.sortInPlace` declaration, and wraps the
same Array in ArraySequence. ArraySequence and Empty retain their own
original refinements.

The private adaptations of `createArrayFromList` and `sortInPlace` refer
to `language/runtime/ceylon/language/Array.java` at that revision. The
sized copy uses the view's physical element nullability, reads size
once, and pulls exactly that many elements from one iterator. Admitted
views are bounded by existing array storage. The in-place operation
uses Fenix's boxed reference storage directly and shares the stable
M65 comparator bridge based on the original Comparison singletons.
Both sort bodies call it on a fresh Array. No Ceylon sources changed.
[M72 execution evidence](docs/history/milestone-72-sequence-view-sort.md)

## M73 original integer Span construction and traversal

The JVM specializes the original `span` factory, endpoint fields, direction
and recursion initializers, `next` helper and anonymous iterator from
`language/src/ceylon/language/Span.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Bootstrap verifies the checked
factory, range and iterator declarations, and the existing native Integer
members used for stepping and offset checks. The original `Range.ceylon`,
`Span.ceylon` and `Enumerable.ceylon` are byte-pinned. The private Range
interface and concrete Span and cursor specialize the exposed bodies to
primitive Integer endpoints and use the existing boxed cursor payload and
Finished singleton. The already pinned native Integer code supplies
`offsetSign`, `offset`, `successor` and `predecessor` unchanged. No original
Ceylon or native source changed.
[M73 execution evidence](docs/history/milestone-73-integer-span.md)

## M74 original integer Measure construction and traversal

The bundled `language/src/ceylon/language/Measure.ceylon` matches upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c` byte for byte. Bootstrap pins
its 7,092 bytes at SHA-256
`268cfe12995881b941c458e1ab452dec90024e4edf1c4f13f1bda06e705728ac`.
The JVM specialization follows the checked original factory branch,
positive-size assertion, first and size fields, last getter and anonymous
iterator. Only Range owners and the existing canonical Empty implement
the private result interface. The iterator uses the existing native
`Integer.getSuccessor` and the last getter uses `Integer.neighbour`.
Both native method bodies match the pinned original
`language/runtime/ceylon/language/Integer.java`. M74 uses the bundled
Ceylon and native implementations as previously imported.
[M74 execution evidence](docs/history/milestone-74-integer-measure.md)

The original Milestone 1 set of 88 handwritten runtime files consists of 63 direct model-package classes, TypeCache, TypePrinter, four loader/model support types, three common utility types, and 16 frontend support classes. Its four `analyzer` files contain diagnostics only. `PrintVisitor` supports `Node.toString()`. Milestone 2 adds the analyzer and language-source inventory recorded below; no model loader/mirror implementation, repository client, or backend is included.

Significant adaptations:

- `SpecificationVisitor` (upstream `typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/SpecificationVisitor.java`, revision `060c4faecbcf0f334565832354683b4bb1d31e2c`): retain all declaration-specific flow checks and original termination rules, but share pure statement-continue and block-termination facts by AST identity for one compilation unit's final flow pass. The existing nested traversal exclusions and exception behavior are preserved; immutable continue summaries replace repeated scans. `SemanticPipeline` creates/closes the fact owner inside each unit loop after hierarchy/control-flow prerequisites. Cross-unit/closed reuse is rejected; no static/model/AST sharing across checks, semantic pass pruning, library/native adaptation or original-source credit increase.

The 2026-11-25 timing changes extend the same per-unit flow facts to the
nonempty iteration test on a typed for clause. The subtype predicate and the
definite-assignment analysis retain their original implementations. In
`model/src/org/eclipse/ceylon/model/typechecker/model/ModelUtil.java` at the
same pinned revision, three member scans check the requested name before
testing resolvability. Candidate order, signature matching and native
backend selection are preserved.

- `AnnotationTarget`: removed the four loader-dependent helpers and their unused imports. Enum constants and output mappings remain real. Future Java annotation extraction belongs in a dedicated interop adapter; no placeholder implementation was added.
- `PrintVisitor`: added an optional diagnostic-suppression constructor for CLI `--ast` output. Existing constructors retain diagnostic annotations; the CLI suppresses them to keep diagnostics on stderr. Syntax printing works with unpopulated semantic fields.
- `Generate`: explicit input/output arguments, UTF-8, resource closing, output-directory creation, lexer/parser error detection (including recovered errors), and write-error detection for all five generated helpers. It is build-only.
- `Walkergen.g`: generated traversal skips null recovered children in both unnamed and named child lists, matching the existing treatment of nullable single children. Truncated tuple patterns can retain a partial AST without crashing diagnostic collection or printing.
- `CeylonInterpolatingLexer`: forwards nested lexer diagnostics to the root error collection, translating line, column and absolute index using the original string token and interpolation prefix. New coordinate calculations count LF (including CRLF) rather than the old wrapper's suspicious CR/form-feed condition. Replacement string segments are anchored to the original string token; nested tokens translate their lexer-relative start/stop offsets and line/column from the interpolation origin. Skipped illegal characters therefore cannot shift following tokens, AST offsets or parser diagnostics. Nested-token translation does not rescan the string prefix per token. Lexical rules and AST shape are unchanged.
- Gradle ANTLR tasks also reject grammar lexer diagnostics on stderr: ANTLR 3 may exit zero after those errors. Inputs and independent output directories are declared; generated files are never source inputs.

No temporary adapters or model stubs are present. The facade, result/diagnostic records, CLI, build, and tests are new. Imported Java packages remain unchanged. Source files below were relocated into standard `src/main/java` (model/frontend), `src/treegen/java` (generator), `src/main/antlr`, `src/main/tree`, and `src/treegen/antlr` (generation inputs).

## Original source inventory

```text
common/src/org/eclipse/ceylon/common/Backend.java
common/src/org/eclipse/ceylon/common/Backends.java
common/src/org/eclipse/ceylon/common/NonNull.java
model/src/org/eclipse/ceylon/model/loader/model/AnnotationTarget.java
model/src/org/eclipse/ceylon/model/loader/model/FunctionOrValueInterface.java
model/src/org/eclipse/ceylon/model/loader/model/LazyElement.java
model/src/org/eclipse/ceylon/model/loader/model/OutputElement.java
model/src/org/eclipse/ceylon/model/typechecker/context/TypeCache.java
model/src/org/eclipse/ceylon/model/typechecker/model/Annotated.java
model/src/org/eclipse/ceylon/model/typechecker/model/Annotation.java
model/src/org/eclipse/ceylon/model/typechecker/model/Canceler.java
model/src/org/eclipse/ceylon/model/typechecker/model/Cancellable.java
model/src/org/eclipse/ceylon/model/typechecker/model/Class.java
model/src/org/eclipse/ceylon/model/typechecker/model/ClassAlias.java
model/src/org/eclipse/ceylon/model/typechecker/model/ClassOrInterface.java
model/src/org/eclipse/ceylon/model/typechecker/model/ConditionScope.java
model/src/org/eclipse/ceylon/model/typechecker/model/Constructor.java
model/src/org/eclipse/ceylon/model/typechecker/model/ControlBlock.java
model/src/org/eclipse/ceylon/model/typechecker/model/DecidabilityException.java
model/src/org/eclipse/ceylon/model/typechecker/model/Declaration.java
model/src/org/eclipse/ceylon/model/typechecker/model/DeclarationCompleter.java
model/src/org/eclipse/ceylon/model/typechecker/model/DeclarationFlags.java
model/src/org/eclipse/ceylon/model/typechecker/model/DeclarationKind.java
model/src/org/eclipse/ceylon/model/typechecker/model/DeclarationWithProximity.java
model/src/org/eclipse/ceylon/model/typechecker/model/Element.java
model/src/org/eclipse/ceylon/model/typechecker/model/ExternalUnit.java
model/src/org/eclipse/ceylon/model/typechecker/model/Function.java
model/src/org/eclipse/ceylon/model/typechecker/model/Functional.java
model/src/org/eclipse/ceylon/model/typechecker/model/FunctionOrValue.java
model/src/org/eclipse/ceylon/model/typechecker/model/Generic.java
model/src/org/eclipse/ceylon/model/typechecker/model/Getter.java
model/src/org/eclipse/ceylon/model/typechecker/model/Import.java
model/src/org/eclipse/ceylon/model/typechecker/model/ImportableScope.java
model/src/org/eclipse/ceylon/model/typechecker/model/ImportList.java
model/src/org/eclipse/ceylon/model/typechecker/model/ImportScope.java
model/src/org/eclipse/ceylon/model/typechecker/model/Interface.java
model/src/org/eclipse/ceylon/model/typechecker/model/InterfaceAlias.java
model/src/org/eclipse/ceylon/model/typechecker/model/IntersectionType.java
model/src/org/eclipse/ceylon/model/typechecker/model/LanguageModuleCache.java
model/src/org/eclipse/ceylon/model/typechecker/model/LanguageModuleProvider.java
model/src/org/eclipse/ceylon/model/typechecker/model/LazyType.java
model/src/org/eclipse/ceylon/model/typechecker/model/ModelUtil.java
model/src/org/eclipse/ceylon/model/typechecker/model/Module.java
model/src/org/eclipse/ceylon/model/typechecker/model/ModuleImport.java
model/src/org/eclipse/ceylon/model/typechecker/model/ModuleImportList.java
model/src/org/eclipse/ceylon/model/typechecker/model/Modules.java
model/src/org/eclipse/ceylon/model/typechecker/model/Named.java
model/src/org/eclipse/ceylon/model/typechecker/model/NamedArgumentList.java
model/src/org/eclipse/ceylon/model/typechecker/model/NothingType.java
model/src/org/eclipse/ceylon/model/typechecker/model/Package.java
model/src/org/eclipse/ceylon/model/typechecker/model/Parameter.java
model/src/org/eclipse/ceylon/model/typechecker/model/ParameterList.java
model/src/org/eclipse/ceylon/model/typechecker/model/Reference.java
model/src/org/eclipse/ceylon/model/typechecker/model/Referenceable.java
model/src/org/eclipse/ceylon/model/typechecker/model/Scope.java
model/src/org/eclipse/ceylon/model/typechecker/model/Scoped.java
model/src/org/eclipse/ceylon/model/typechecker/model/Setter.java
model/src/org/eclipse/ceylon/model/typechecker/model/SiteVariance.java
model/src/org/eclipse/ceylon/model/typechecker/model/Sourced.java
model/src/org/eclipse/ceylon/model/typechecker/model/Specification.java
model/src/org/eclipse/ceylon/model/typechecker/model/Type.java
model/src/org/eclipse/ceylon/model/typechecker/model/TypeAlias.java
model/src/org/eclipse/ceylon/model/typechecker/model/Typed.java
model/src/org/eclipse/ceylon/model/typechecker/model/TypedDeclaration.java
model/src/org/eclipse/ceylon/model/typechecker/model/TypeDeclaration.java
model/src/org/eclipse/ceylon/model/typechecker/model/TypedReference.java
model/src/org/eclipse/ceylon/model/typechecker/model/TypeParameter.java
model/src/org/eclipse/ceylon/model/typechecker/model/UnionType.java
model/src/org/eclipse/ceylon/model/typechecker/model/Unit.java
model/src/org/eclipse/ceylon/model/typechecker/model/UnknownType.java
model/src/org/eclipse/ceylon/model/typechecker/model/Value.java
model/src/org/eclipse/ceylon/model/typechecker/util/TypePrinter.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/AnalysisError.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/UnsupportedError.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/UsageWarning.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/Warning.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/CeylonInterpolatingLexer.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/LexError.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/ParseError.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/RecognitionError.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/AnalysisMessage.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/CustomTree.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/ErrorCode.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/Message.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/MissingToken.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/Node.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/UnexpectedError.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/util/PrintVisitor.java
typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/parser/Ceylon.g
typechecker/antlr/Ceylon.nodes
typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/Treegen.g
typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/Validatorgen.g
typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/VisitorAdaptorgen.g
typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/Visitorgen.g
typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/Walkergen.g
typechecker/src/org/eclipse/ceylon/compiler/typechecker/treegen/Generate.java
typechecker/src/org/eclipse/ceylon/compiler/typechecker/treegen/Util.java
```

## Milestone 2 semantic imports

Legacy revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. Imported from `typechecker/src/` into `typechecker/src/main/java/`, retaining headers and existing licenses:

- `org/eclipse/ceylon/compiler/typechecker/analyzer/AliasVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/AnalyzerUtil.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/AnnotationVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/ControlFlowVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/DeclarationVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/DefaultTypeArgVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/ExpressionVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/ImportVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/InheritanceVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/LiteralVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/LocalDeclarationVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/MissingNativeVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/RefinementVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/SelfReferenceVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/SpecificationVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/SupertypeVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/TypeArgumentInference.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/TypeArgumentVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/TypeHierarchyVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/TypeVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/analyzer/VisibilityVisitor.java`
- `org/eclipse/ceylon/compiler/typechecker/tree/TreeUtil.java`
- `org/eclipse/ceylon/compiler/typechecker/util/NativeUtil.java`
- `org/eclipse/ceylon/compiler/typechecker/util/Levenshtein.java`
- `org/eclipse/ceylon/compiler/typechecker/util/NormalizedLevenshtein.java`

`util/SourceNames.java` extracts six unchanged naming implementations from `model/src/org/eclipse/ceylon/model/loader/{NamingBase,JvmBackendUtil}.java`; analyzer naming references use this helper without the binary loader. Missing-package guidance is adapted to explicit supplied sources.

The 200 unchanged `language/src/` files listed in `typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/sources.txt` are copied at the same revision. Module identity/version (`ceylon.language`, `1.3.4-SNAPSHOT`) comes from original `language/src/ceylon/language/module.ceylon`; shared package flags come from the four original `package.ceylon` descriptors. Descriptors are metadata references, not bundled/analyzed inputs. No implementation, serialization, runtime, or template sources are bundled.

Nested visitors in `DeclarationVisitor`, `SpecificationVisitor` (including `ContinueVisitor`), and `TreeUtil.ErrorVisitor` propagate unexpected Java exceptions instead of converting them to `UnexpectedError`; the intentional error-search sentinel remains intact. The new orchestration also installs throwing exception handlers on every top-level visitor and collector.

## Milestone 3 backend provenance (2026-10-29)

No additional legacy Java/Ceylon implementation files or algorithms were copied or adapted for the JVM milestone. The jvm subproject is new project-owned integration/lowering/emission code, guided by the semantic rules and exact reference paths/revision recorded in spec 003 and its investigation. It consumes the existing real parser, analyzer, model and 200-source bootstrap unchanged. It imports no boxed language runtime, loader, metadata or forked javac implementation. Generated applications reference only JDK classes; the compiler distribution adds the project-owned JVM JAR to its previous four-JAR inventory.

## M17 original predicate execution (2026-11-14)

The existing bootstrap resource
`org/eclipse/ceylon/fenix/bootstrap/ceylon/language/not.ceylon` now also supplies
an executable implementation. Original path:
`language/src/ceylon/language/not.ceylon`, revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`3cc59e0735b51f3edf80a1f92acc5fa5a2669182`; **716 unchanged bytes**, SHA-256
`b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584`.
Its Apache-2.0 header, Red Hat et al. attribution, documentation, signature,
parameter modifiers and original expression are retained. No original source or
native implementation is copied anew or adapted for M17. The root Apache-2.0
LICENSE matches the pinned upstream language/LICENSE; compiler JARs retain the
component licenses and applicable ANTLR notice in `META-INF/licenses/`.

The loader hashes the same byte array decoded for parsing. After the full fresh
200-unit semantic bootstrap, the checker retains an invocation-owned handle to
this checked unit/method/model separately from user units. Resolved uses/imports
select the declaration by object identity. Ordinary typed lowering traverses its
original annotated AST, including the specifier `!p(val)` on line 17. Only the
verified method's doc/tagged/since/shared metadata and first parameter's doc
receive scoped admission; descriptive runtime metadata is omitted from the
application-private implementation. Source bytes and frontend annotation
analysis are unchanged. User origins cannot acquire this capability by package,
display path, bytes, spelling or dependency resource.

Execution is bounded to M16's non-null source-reference actuals and exact callback
agreement. One complete original file and one body execute; this does not establish
full-domain generic transport, runtime metadata, and/or, Finished, general library
linking or a reusable native/binary ABI. The other 199 bootstrap units retain their
semantic role. See [spec 017](specs/017-original-not.md), its
[coverage ledger](specs/017-original-not-coverage.md) and the
[dated implementation/validation record](docs/history/milestone-17-original-not.md).

## M18 original conjunction/disjunction execution (2026-11-14)

The existing complete `language/src/ceylon/language/and.ceylon` (784 bytes,
SHA-256 `75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee`)
and `or.ceylon` (782 bytes, SHA-256
`42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6`)
at upstream `060c4faecbcf0f334565832354683b4bb1d31e2c` now have an executable
role in addition to their semantic-bootstrap role. Both files remain byte-for-byte
unchanged, including documentation, headers, signatures and line-19 bodies.
No new source import, native adaptation, dependency or library API change occurs.
The existing Apache-2.0 license and component notices continue to apply.

Every bootstrap hashes all three predicate inputs before parsing. Invocation-owned
handles bind each checked unit/method to the fresh package member. Whole-batch
identity selection emits only used or explicitly named-imported predicates, once
per declaration. Metadata exceptions belong to each verified method and its
first-list documented parameters; ASTs remain intact. Ordinary function stages,
capture, indirect calls and short-circuit lowering execute the original bodies.
M16's non-null source-reference and exact callback-substitution limits apply to
both slots. These two additional exercised files/bodies do not establish general
library linking, unrestricted generic transport or a reusable library ABI.
See [spec 018](specs/018-original-and-or.md), the
[coverage ledger](specs/018-original-and-or-coverage.md) and
[M18 evidence](docs/history/milestone-18-original-and-or.md).

## M21 original Finished unit

The existing bootstrap resource
`org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Finished.ceylon`
retains the exact 885 bytes from `language/src/ceylon/language/Finished.ceylon`
at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. Its SHA-256 is
`23aeb048eb7e58296ef9a49cd8f81966a363ef0d7aa0946ea6824440e1acc68e`.
The file preserves its Red Hat copyright, Apache-2.0 header, metadata,
declarations and line-21 getter. M21 changes the executable use of the existing
resource through checked singleton and virtual getter lowering. It adds no
library source or native adaptation. Iterator, Basic and Identifiable are
already bundled and supply descriptive metadata or checked ancestry here.
See the [M21 evidence](docs/history/milestone-21-finished-singleton.md).

## M22 original Comparison unit

The existing bootstrap resource `org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Comparison.ceylon`
retains the exact 1,287 bytes of `language/src/ceylon/language/Comparison.ceylon`
at upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`, SHA-256
`45b9f3b7875263e5cfef0ecf7c6f540c00a98d82e80dc1557a6cb1aaa9b4ea12`.
Its Red Hat copyright, Apache-2.0 header, metadata, public API and real
line-25/31/37 getter bodies remain unchanged. No new imported source, native
adaptation, runtime dependency or library API change occurs. The parameter-backed
string property and empty singleton initializers are accounted for separately
from the three executable original getters. Comparable is checked metadata,
not executable output. See [M22 evidence](docs/history/milestone-22-comparison.md).

## M23 original Comparable unit (implementation candidate)

The existing bootstrap resource `org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Comparable.ceylon`
retains all 3,917 bytes of `language/src/ceylon/language/Comparable.ceylon`
at upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`, SHA-256
`15d74d3dd293132164bee6de52cb6655f8bb4e8a4ea9d6c98148b988cb2d6a57`.
Its Red Hat copyright, Apache-2.0 header, public API, documentation, metadata,
recursive bound, formal method and four real bodies (lines 98/104/110/116)
remain unchanged. No source was copied or adapted for M23; no native code,
production dependency or library API changed. The complete unit now has an
executable role alongside its semantic-bootstrap role, selected by checked use
or a genuine named import. Its real result/case dependencies select the complete
Comparison unit. Comparison's documentation reference selects no reverse edge.

Four additional original bodies in one complete unchanged file bring demonstrated
execution to twelve bodies in seven files within the admitted domains. This
selects no permanent ABI or generalized library linker. See
[spec 023](specs/023-comparable.md) and [M23 evidence](docs/history/milestone-23-comparable.md).

M157 projects the same complete checked Comparable unit into the
standalone ordering artifact. The formal compare and all four default
bodies share the pinned standalone Comparison cases. No original
Ceylon source or native Java resource is added or adapted.
[M157 evidence](docs/history/milestone-157-standalone-comparable-runtime.md)

## M25 four original natural-order bodies

The existing bundled resources under
`org/eclipse/ceylon/fenix/bootstrap/ceylon/language/` remain byte-for-byte copies
from upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, original paths
under `language/src/ceylon/language/`. No source, API, copyright/license header or
native implementation is adapted.

| Original basename | Bytes | SHA-256 | Executable selection |
| --- | ---: | --- | --- |
| byIncreasing.ceylon | 2478 | ef28d5c6c9b8cd553be10ef3114cb55fa41c1a276962d435ada56b4e786a675b | increasing only; all four declarations retained |
| byDecreasing.ceylon | 2476 | 08c194e38d1e6d902db393f02a36d658e1869b076f7b8c8fe56fdd588724dbd8 | decreasing only; all four declarations retained |
| smallest.ceylon | 1249 | 5a0472a43ae14a5e1b57bf20b9bbf1fb9a6746ef089a2a5dfd26afa73ea4d9cf | Complete sole-method unit |
| largest.ceylon | 1244 | 9d9eddf090f87ffd58720ca1b828238b71f56e51f867e6a1a705ac0ab2d3fdde | Complete sole-method unit |

Whole-resource bytes are pinned on the parser's input read. Full bootstrap
semantic analysis precedes invocation-owned owner/parameter/bound/result checks.
Only resolved user uses or named imports select an executable owner; its genuine
Comparable and Comparison dependencies follow. Documentation and `see` links
remain inert. The other six comparator declarations retain their checking models
and receive unsupported diagnostics when requested for execution.

Four additional unchanged bodies bring the bounded executable total to sixteen:
nine fully executable unchanged files and two intact partial-file owners. The
private JVM equals(Object) override and inherited identity fallback add no
original implementation bodies and no runtime/library adaptation. Ordinary AST
lowering also handles same-shaped user functions; there are no name-based
algorithm replacements or new dependency inputs.

M158 lowers both complete checked extrema bodies into the standalone
ordering product against its Comparable interface. The two original
sources and their pinned bytes stay unchanged.
[M158 evidence](docs/history/milestone-158-standalone-ordering-extrema.md)

## M26 projected comparators and identity

The unchanged upstream `060c4faecbcf0f334565832354683b4bb1d31e2c` resources
remain at their original bundled paths. Both comparator pins in the M25 table
now authorize the independently selected `byIncreasing`/`increasing` and
`byDecreasing`/`decreasing` owners, respectively. Key/item declarations remain
in the complete checked files and unsupported for execution. Resource pins
are distinct from the invocation-owned declaration handles, so two selected
owners share one fresh checked unit and lower once in original source order.

| Original path | Bytes | SHA-256 | Executable selection |
| --- | ---: | --- | --- |
| language/src/ceylon/language/functions.ceylon | 740 | 539c100994574a4f54809584ee4ac6e3e0b99a6179c7467c9a2432d227e28c7c | identity at line 13 only; noop remains intact and unsupported |

All three additional bodies use ordinary generic/callable lowering. No original
`.ceylon` file, native implementation, API, license/header or dependency changed.
The demonstrated total is 19 original bodies: nine fully executable unchanged
files and three further intact files with selected declarations. Identity alone
has no ordering dependency; projected owners select genuine Comparable and
Comparison. Whole-resource pinning includes unused key/item/noop siblings.
[Spec 026](specs/026-projected-comparators.md) records the bounded domains.

## M27 original comparing

The already bundled complete upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`
`language/src/ceylon/language/comparing.ceylon` now executes unchanged. Its
1,582 parser-input bytes have SHA-256
`5c6b305b836c5ba9940b75b6b759dd901f57e613508397a104c5d382c43b052b`.
The invocation-owned verified handle retains the actual block, both lists,
sequenced formal, iterator, callback call, result local, case reads and returns.
Named imports select only this owner and original Comparison; documentation
references do not select Comparable, projections or Iterable.

Ordinary same-shaped factories use an internal immutable typed callback array,
created once per first application and captured in the retained stage. Only
ordered direct traversal of that formal is admitted. This temporary adapter
must be replaced or extended when a real sequence/Iterable calling convention
is implemented; it supplies no source-visible collection API. Traversal lowers
the actual block, including targeted break/continue and normal-exhaustion else.
No source, API, native implementation or dependency was adapted. This adds one
complete unchanged file and one body: 20 original bodies, ten complete unchanged
files and three additional intact files with selected owners. See
[spec 027](specs/027-comparing.md).

## M28 complete Numeric hierarchy and arithmetic clients

The six complete resources below were already bundled from upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`, under
`language/src/ceylon/language/`. M28 promotes their actual checked declarations
and bodies to execution, preserving every parser-input byte and header.

| Original file | Bytes | SHA-256 |
| --- | ---: | --- |
| Summable.ceylon | 1,936 | 24db457adcf25064cdf37e0f2c4d93ace21094122efcd298f687ef5d683812d9 |
| Invertible.ceylon | 1,524 | d9571ac6326bc60e97fbac775a03b3bb53d6ac879616f0b7bb2b836caa189764 |
| Multiplicable.ceylon | 1,805 | 9ec1121c8d918f9fff5b8ead086355f848d78b7054df52182a2f0c99dff38067 |
| Numeric.ceylon | 2,983 | f2f8f8cf82be1b70b2cbcc9a5446ed1526d808052e4f131fc6d8bd8b3a6074d0 |
| plus.ceylon | 712 | 482d6b935482e5b4214ba1752a3db3fe91af53514e4b99f8ae4bfbd907073dc8 |
| times.ceylon | 720 | afdf9f97e1b69758be8b6cfbf6ed4987bda1777ff3cfa8d882fe1c34458a954f |

Whole-resource pins precede parsing even for unused resources. Invocation-owned
handles verify original package, self-case, recursive bound, exact parent and
member identities, formal signatures, metadata owners and the actual inherited
minus AST. The top-level plus/times declarations are distinct from their
same-named member slots. Selection follows actual executable parent closure;
metadata links neither select executable owners nor resolve artifacts.

The original Invertible.minus at line 43 and plus/times at line 17 lower through
ordinary checked virtual calls and getters, retaining one body per owner.
Erased input slots, checked reference recovery and covariant Java result bridges
are private compiler conventions, with no library API or native adaptation.
Bounded renamed self interfaces/functions use the same mechanisms. Native
Integer/Float/String witnesses and downstream protocols remain unsupported.
This adds three bodies and six complete unchanged files: cumulative 23 original
bodies in 16 complete unchanged files plus three intact selected-owner files.
All 200 original source streams remain preserved. See [spec 028](specs/028-numeric-hierarchy.md).

## M29 complete Number source witness

`language/src/ceylon/language/Number.ceylon` at the pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` is now an executable complete unit.
The existing resource is unchanged: 4,108 bytes, SHA-256
`f3a9746b22d3e5118072ca8acbbdf5f71add75081febca3cdda329dd64c8e324`.
Its three original bodies (magnitude, sign, compare) execute on exact source
self witnesses via Numeric and Comparable; annotations remain inert metadata.
Fresh checked owner/signature/self/parent/refinement proofs accompany its pin.
No native code or runtime was imported or adapted. This brings executable
preservation to 26 bodies in 17 complete unchanged files plus three intact
selected-owner files. All 200 bundled original streams remain unchanged.
See [approved spec 029](specs/029-number.md).

## M30 practical Integer and Float native boundary

Pinned upstream remains `060c4faecbcf0f334565832354683b4bb1d31e2c`.
All 200 original `.ceylon` streams remain byte-for-byte unchanged. Whole-stream
pins for Integer, Float, infinity and the three error declarations are listed in
`VerifiedNativeNumbers.PINS` and verified before parsing. The three selected
non-native Float getters (`undefined`, `infinite`, `finite`) lower their actual
checked trees with a primitive receiver parameter, using ordinary expression
lowering. No native Ceylon body is substituted for the selected JVM behavior.
`infinity` alone binds to `Double.POSITIVE_INFINITY` under its whole-file pin;
its JVM/JS/header branches are retained. This adds three bodies, for 29 bodies in
17 complete unchanged files and four intact files with selected bodies. Integer,
Float, infinity and the error API are not complete-file execution claims.

Selected native inputs live under
`jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/numeric/`, retain package
`ceylon.language` and original copyright/license headers, and are compiled only
from packaged, hash-verified resources in the fresh output transaction. The
language Apache 2.0 license is retained in `licenses/language-LICENSE`, packaged
alongside the inputs and copied into generated applications. There is no upstream
language NOTICE file. Existing Apache/LICENSE and ANTLR notice files remain.

| Upstream original path | Full upstream SHA-256 | Reuse |
| --- | --- | --- |
| language/runtime/ceylon/language/Integer.java | b18ddd9b572b01753899fd9d2728f787424302e1f3af54461592b8fd72b1d796 | 64-bit primitive methods and long power helpers |
| language/runtime/ceylon/language/Float.java | 794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e | binary64 primitive methods and mixed overloads |
| language/runtime/ceylon/language/AssertionError.java | d921a8183797f35582530f68f6db15b4ed58a9443a599d7a48c4f0cacf2a7e79 | bounded Error hierarchy/message/rendering counterpart |
| language/runtime/ceylon/language/Exception.java | 199bb45a07493f066c1413b910f1a231cac8b0cef03d609fe12fb991f22b50e6 | bounded RuntimeException hierarchy/message/rendering counterpart |
| language/src/ceylon/language/OverflowException.ceylon | 3bd2a82009ff4634dfda9d9ccda176bd5610cc45a2164428f085527052c58f17 | bounded subclass relationship, no source body credit |

First access for stored top-level declarations translates the complete
one-String constructor of
`language/src/ceylon/language/InitializationError.ceylon` from Eclipse Ceylon
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The unchanged
953-byte bootstrap source has SHA-256
`453405c9407afc2942e9a54286bac086b5e52d66a6b60ff0606dc8f66fbc50c4`.
The bootstrap verifies the bytes, checked String parameter, superclass
identity and delegation before the JVM backend translates
`super(description)`. The generated constructor maps to the original
extends invocation. The output includes the Apache 2.0 license and
records both language error origins. Standalone and Finished-only
applications stage the pinned adapted native `AssertionError.java`
listed above. The boxed Integer runtime already owns that class.

`numeric/retention.json` enumerates all **71 exact original class/method/parameter
descriptors**, their normalized-text original body SHA-256 and whether the selected
body is unchanged. **67 bodies are unchanged**. Only four bodies are adapted:
the two `compare` methods receive the application's genuine Comparison cases as
extra generic parameters instead of calling legacy holders; Float compare also
accepts the ordinary Java String message. The two `equals` methods test the
compiler-owned `NumericValue` tag/payload seam instead of legacy wrapper classes
and fields. The original arithmetic, strict mixed-equality interval and branch
ordering remain intact. Static helper class shells omit metadata, wrapper
instances, generated supertypes, reducers, Byte/Character, mixin machinery and
unselected members; constants and private long power helpers are retained.
These helper classes never instantiate or represent a numeric box.

Compiler-owned per-application immutable I/F boxes implement only demanded M28
protocols and their ancestors, with native `minus` overriding the original default.
They own the sole boxed numeric identities and invoke the same primitive methods
as direct calls. Exact logical N controls native unboxing; fixed scalar Integer
parameters on existing Number source-witness slots keep their prior private Long
calling convention. `NumericCastExpr` makes the distinction explicit. The
`org.eclipse.ceylon.fenix.runtime.NumericValue` interface and generated boxes receive no source/body retention
credit. General native Object/Identifiable/Number views remain outside admission.

The three concrete throwable counterparts adapt boxed strings and metadata class
names to Java strings and exact qualified JVM class names; preserve messages,
normal abrupt propagation and Error/Exception/OverflowException hierarchy, and
provide no general language exception/metamodel API. They receive no unchanged
file/body credit. Every packaged Java input is pinned in `NativeNumbers`; a missing
or corrupt required input is an internal failure before publication. Generated
`source-map.tsv` anchors source calls and original Float/plus/times bodies;
`native-origins.tsv` separately records native JVM source provenance, never a
fabricated Ceylon body line. As reusable runtime coverage expands, replace the
bounded helper shells, tag seam and throwable adapters with the matching runtime
implementation while preserving source contracts and one box per native type.

The compiler-owned NumericValue seam uses `org.eclipse.ceylon.fenix.runtime`.
The two imported helper excerpts explicitly import it; their own packages remain
`ceylon.language`. The only generated/staged classes in that original package
are the adapted original Integer/Float helpers and the three expressly approved
original Exception/OverflowException/AssertionError counterparts with their
required JVM identities. All other new runtime and generated compiler classes
use `org.eclipse.ceylon.fenix` packages. The invocation-owned verifier follows
the existing semantic package's package-private trusted bootstrap/result boundary.
Existing primitive II arithmetic/equality/Boolean ordering retain ordinary scalar
IR and do not demand native artifacts; power, three-way comparison, selected
native members and protocol slots select the pinned native boundary.

## M31 numerical protocols and native Byte

The user-approved spec 031 extends M30 at the same upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. No original Ceylon resource was changed.
The six complete original files Ordinal, Enumerable, Integral, Exponentiable,
Binary and Scalable are byte pinned and checked by invocation-owned identity,
self/bound/variance and parent proofs. Enumerable contributes three original
getter/method bodies, Integral two and Binary.clear one. Binary.set's original
Boolean default expression is verified and lowered separately, including retained
one-argument calls. The cumulative executable-source count is **35 bodies in
23 complete unchanged files plus four intact selected-body files**; the default
expression has its own count of one. Native Byte headers and all bridges add zero.

The packaged native retention ledger now lists **115 exact descriptors**:
56 Integer, 31 Float and 28 Byte. **110 bodies are unchanged**; the four M30
adaptations remain and Byte.equals is the fifth. The new selections are sixteen
Integer conversion/bit/ordinal overloads and twenty-eight Byte methods. Every
selected descriptor/body hash is recorded in `numeric/retention.json`. Full
upstream Byte.java SHA-256 is
`39171aadf7845649d3373334c06f6443323263cd9a34e3cc259ecaf120b01ce3`
at original path `language/runtime/ceylon/language/Byte.java`. Copyright/package
headers are retained, and the existing Apache license is packaged with the inputs.

Byte.equals changes only the legacy wrapper type/field access to the application's
sole `ByteValue` marker/payload. Byte boxes do not implement NumericValue, so the
existing Integer/Float mixed-equality implementation never treats a Byte as a
Float. All other new primitive method bodies are unchanged. `Byte(Integer)` uses
the unchanged Integer.getByte narrowing method as its constructor representation
seam; no second wrapper or legacy constructor shell is imported. Byte's wrapper
metadata, serialization, TypeDescriptor, generated mixins and Util are omitted.
The new ByteValue interface and generated box/slot methods are compiler-owned
adapters, receive no original-source credit, and use `org.eclipse.ceylon.fenix`.

Native boxes derive each parameter/result from its checked protocol application
and root slot. Fixed Integer/Boolean positions keep Java primitive-wrapper
carriers on erased inputs; substituted native exponent/factor/self positions use
the application's matching numeric box. Each demanded kind has one box; it
implements only demanded exact views and ancestors and invokes the original
native overrides, including minus, modulo, clear, successor and offsetSign.
No native API, public library declaration or M30 compatibility decision changed.

Source Integral's original assertion calls the existing one-String AssertionError
counterpart. Its modulus is rendered by an internal virtual Object.string slot;
source witnesses require an executable refinement. This is an execution boundary,
not a library API edit. The general inherited Object renderer remains unsupported.
Native origins stay separate from original Ceylon body/default source locations.
No product, build or runtime reads the sibling checkout; only the explicit
provenance comparison used its pinned Git blobs.

## M32 original source streams

Spec 032 adds no imported resource and changes none of the existing 200 original
Ceylon streams. Whole-byte pins at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` now cover Iterator, Iterable, Category,
any, every and count. The checked capability verifies original owners, parameter
variance/defaults, the genuine Category<Object> semantic edge, formal signatures
and selected callable signatures. Invocation-owned capabilities retain the full
checked source/model; public detached TypecheckResult constructors confer no trust. The
verifier continues the established package-private semantic bootstrap/result
boundary; new JVM representation code uses the project-owned fenix package.

The complete Iterator file contributes its formal next slot and zero bodies.
The three complete any/every/count files contribute three original blocks.
Iterable contributes six selected unchanged bodies: empty, size, each, count, any
and every. Its remaining declarations and helper owners remain byte intact and
semantically checked, with zero executable credit. Category contributes zero
bodies. This adds nine bodies, four complete unchanged files and one intact
selected-body file: cumulative **44 bodies in 27 complete unchanged files plus
five additional intact selected-body files**, with Binary's default expression
still separately counted once. This is partial Iterable execution.

Private protocol interfaces omit unselected slots and the nonexecutable Category
parent identity. They do not constitute a reusable complete library ABI. Actual
source refinements and original defaults share checked dispatch roots; typed
callable adapters preserve exact signatures. Next results carry the admitted
payload shape independently of Java Object erasure, using the genuine Finished
singleton; null remains data. Integer/Float/Byte reuse existing matched native
boxes, Boolean uses Java's private boxed carrier at stream/callback boundaries,
and String/source references retain their existing reference identity. No native
Boolean wrapper is imported. The 115 native descriptors and their 110 unchanged
bodies/five documented adaptations remain unchanged; all new carrier/test/bridge
code is compiler-owned and receives zero original-source credit.

There is no library API/source adaptation, placeholder implementation, legacy
module/runtime wrapper, remote lookup or sibling build input in this change.


## M33 original stream fold

The already pinned Iterable stream supplies one additional unchanged body,
`fold<Result>(Result initial, Result accumulating(Result partial, Element element))`.
Its accumulator, for loop and callback execute in one erased member body with
private exact typed adapters. Ordinary generic members add no original credit.

One body, zero complete-file and zero selected-file additions bring the validated
candidate to **45 bodies / 27 complete unchanged files / five intact selected-body
files**. Independent round 1 approved without findings; M33 closed with user
authorization on 2026-11-17. Iterable now has seven selected defaults. Iterator/Category add zero
executable bodies; Binary's separate default-expression credit is unchanged.
All 200 streams and 115 native descriptors (110 unchanged, five adapted) remain
the preservation boundary, without an M33 source/API/native adaptation.
See [spec 033](specs/033-stream-fold.md) and
[validation record](docs/history/milestone-33-stream-fold.md).


## M34 original lazy filter

The existing whole-byte pinned Iterable source supplies one additional unchanged
body, filter's `=> { for (elem in this) if (selecting(elem)) elem };` at line 477.
Its original AST lowers through the same lazy producer construct as admitted
user comprehensions. One erased default implementation serves all admitted E
applications. The compiler-generated producer/iterator classes are private
compiler artifacts with zero original-library body credit.

Execution evidence in [the M34 record](docs/history/milestone-34-lazy-filter.md)
adds one original body, zero complete files and zero selected-body files:
**46 bodies / 27 complete unchanged files / five intact selected-body files**.
Iterable has eight selected defaults; Iterator and Category add zero body credit,
and Binary's separate default-expression credit is unchanged. No original
Ceylon resource, native implementation, library API, dependency or module changed.
The preservation boundary remains 200 original streams and 115 native descriptors
(110 unchanged bodies and five previously documented adaptations). This remains
partial Iterable execution with a private matched representation.

## M35 original lazy map and length bounds

The pinned `Iterable.ceylon` supplies three more unchanged bodies. `map` uses
the original one-generator comprehension at line 409 with its method Result
and owner Absent. `longerThan` at lines 203–214 and `shorterThan` at lines
220–231 use ordinary checked traversal, comparisons, increments and early
returns. Selection uses each checked declaration's identity. The generic
projection uses the existing private deferred producer and callable adapters.

These bodies bring executable source credit to **49 bodies / 27 complete
unchanged files / five intact selected-body files**, with eleven selected
Iterable defaults. The library and native inventories remain 200 original
Ceylon streams and 115 native descriptors, including 110 unchanged native
bodies and five earlier adaptations. [M35 evidence](docs/history/milestone-35-stream-map.md)


## M38 original stream reduction

The pinned `Iterable.ceylon` contributes one unchanged body, `reduce`, at
lines 561–580. The checker verifies its iterator acquisition, both Finished
guards, accumulation callback and Absent assertion. The backend lowers those
checked statements through its ordinary capture, loop and virtual-call machinery.
The combined accumulator stays opaque at the open implementation boundary and
exact at each closed callable boundary.

The M38 implementation reaches **56 original bodies / 27 complete unchanged
files / five intact selected-body files**, including 18 selected Iterable
defaults. The original-source and native inventories remain 200 Ceylon streams
and 115 native descriptors, with 110 unchanged bodies and five previously
recorded adaptations. [M38 evidence](docs/history/milestone-38-heterogeneous-reduce.md)

## M39 original stream replacement

The existing whole-byte-pinned `Iterable.ceylon` supplies
`defaultNullElements`, whose expression body is at line 1226. The checker
verifies the Object bound, the resolved call to the original generic `map` slot,
and the lambda's element and fallback bindings. The backend lowers the
unchanged call and lambda with virtual dispatch. Listed producers and their
cursor state are compiler-owned.

This brings executable source credit to **57 original bodies / 27 complete
unchanged files / five intact selected-body files**, including 19 Iterable
defaults. The library and native inventories remain 200 original Ceylon streams
and 115 native descriptors, with 110 unchanged native bodies and five
previously recorded adaptations.
[M39 evidence](docs/history/milestone-39-listed-stream-defaults.md)

## M40 mixed-source language-library slice

Pinned upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c` supplies
these complete, byte-identical Java inputs under
`jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/`.

| Original path | Use |
| --- | --- |
| `language/runtime/ceylon/language/className_.java` | Complete native implementation of `className` |
| `model/src/org/eclipse/ceylon/compiler/java/metadata/{Ceylon,Method,Name,TypeInfo}.java` | Runtime annotations used by the original native file |
| `model/src/org/eclipse/ceylon/compiler/java/metadata/Ignore.java` | Metadata emitted on the two projected annotation interfaces |
| `language/LICENSE`, `model/LICENSE` | Source licenses included in the output JAR under `META-INF/licenses/` |

The existing bootstrap already contains byte-identical
`language/src/ceylon/language/{Finished,className,annotations}.ceylon` from
the same revision. The separate build verifies their digests and checks
their declarations before emitting the Finished owners and the Java
annotation interfaces. The projection follows the target and sequenced
member rules in `ClassTransformer.transformAnnotationConstraints` and
`ClassTransformer.makeAnnotationMethod` at the same revision, under
`compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/`.

The Ceylon source inventory and previous Ceylon implementation totals stay
at 200 streams and 57 bodies across 27 complete and five selected-body files.
The separate artifact runs one additional complete original native body,
`className`. The application compiler's existing 115 native descriptors
remain the prior inventory. The new Java sources have zero adaptations.
[M40 build and execution evidence](docs/history/milestone-40-mixed-language-library.md)

## M42 standalone boxed Integer

The same upstream revision supplies four members from
`language/runtime/ceylon/language/Integer.java`: the `long value` field,
`Integer(long)`, `instance(long)` and `longValue()`. The upstream file has
SHA-256 `b18ddd9b572b01753899fd9d2728f787424302e1f3af54461592b8fd72b1d796`.
The checked-in `numeric/Integer.box` excerpt keeps the copyright and license
header and all four member implementations. It qualifies the `Ignore` and
`Name` metadata annotations for insertion into the previously adapted
Integer helper. The expanded build combines both verified inputs before
javac, keeping one `ceylon.language.Integer` owner for the static primitive
operations and the instance payload. Embedded applications still use the
existing static helper and their existing compiler-generated private boxes.

The expanded artifact also compiles the existing adapted `AssertionError`,
`OverflowException` and `Exception` classes and the project-owned
`NumericValue` seam. The field and three executable members add three
unchanged bodies to the standalone native slice. Full Integer protocols and
mixins, reification, reducers, parsing and formatting, additional boxed
owners and broader metadata are outside this slice. No original Ceylon
inputs or application native sources changed. The original `className_.java`
and M40 metadata sources and licenses remain byte-identical.
[M42 evidence](docs/history/milestone-42-boxed-integer.md)

## M75 original integer Range collection bodies

The specialization uses the existing pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Its checked owners and slot
identities come from the same bundled `language/src/ceylon/language/`
sources as previous milestones. The Ceylon files for Range, Span,
Measure, Sequence, Sequential, List, Array, and ArraySequence retain
their upstream bytes.

`Span.ceylon` owns size, indexed access, reversal, all four slices and
the supporting fromFirst and longerThan bodies. `Measure.ceylon` owns
its stored size, indexed access, and the four slice bodies. Measure
inherits the unchanged Sequence reversed body. The recursive branch of
Span reversal constructs the same private Reverse owner as Sequence.
Indexed reads through List.get call the virtual getFromFirst slot.
Generated JVM classes adapt these checked bodies to native Integer and
bridge the original primitive endpoints to erased Sequence slots.
Curated native helpers in `language/runtime/ceylon/language/Integer.java`
retain their pinned bodies for magnitude, offset, offsetSign,
neighbour, successor and predecessor.

The private sized Array bridge adapts
`language/runtime/ceylon/language/Array.java#createArrayFromList` and
`language/runtime/org/eclipse/ceylon/compiler/java/Util.java#toInt(long)`.
For storage that may be range-backed, the bridge checks the narrowing
conversion before opening the iterator and allocating the sort
snapshot. This specialization does not import the Java Util class or
change either language API.
[M75 execution evidence](docs/history/milestone-75-integer-range-collections.md)

## M76 fixed Tuple native adaptation

The checked Tuple owner and slots use the bundled
`language/src/ceylon/language/Tuple.ceylon` from upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. `Tuple.ceylon`,
`List.ceylon`, `Sequence.ceylon`, and `Empty.ceylon` match the pinned
Git blobs and the staged typechecker JAR byte for byte.

The Fenix emitter specializes the constructor, `getFirst`, `getSize`,
`getLast`, and `getFromFirst` from
`language/runtime/ceylon/language/Tuple.java` for a nonempty boxed prefix
with an implicit canonical Empty tail. The generated Java owner takes
ownership of a fresh array and retains the nonempty constructor check.
For an Empty tail the native size is the prefix length, the last item
is the last prefix entry, and out-of-range reads yield null. Bracket
reads use the native `getFromFirst` behavior through the checked
positional model, corresponding to `List.get` forwarding the index.
The adaptation uses Fenix's existing scalar carriers and checks its
64-bit index bounds before narrowing. The legacy Java owner, reified
descriptors, inherited sequence machinery, and public runtime ABI are
outside this adaptation. The executable additions are native
specializations of the pinned Java reference.
[M76 execution evidence](docs/history/milestone-76-fixed-tuples.md)

## M77 fixed Tuple tail and iterator adaptation

The Fenix emitter adds the fixed-prefix cases of `getRest`, `iterator`,
and `TupleIterator.next` from the same pinned native `Tuple.java`.
`getRest` returns canonical Empty for a singleton and copies an immutable
suffix for longer prefixes. Fenix keeps each source position's checked
nullability with the prefix. A cursor walks the shared immutable prefix
and returns the canonical Finished singleton when the implicit Empty
tail is reached. This specializes the native iterator's delegation to
the Empty tail cursor. The checked Integer index still tests signed
bounds before narrowing, including through widened reads. The original
Ceylon sources and their declarations are unchanged.
[M77 evidence](docs/history/milestone-77-tuple-transport.md)

## M78 Tuple final spread and withLeading

The compiler verifies the original declarations and bodies from upstream
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.
`Sequential.ceylon` owns the formal slot, `Sequence.ceylon` supplies the
`[element, *this]` default, and `Empty.ceylon` supplies `[element]`.
The generated implementations keep those original source locations and pass
a private Boolean alongside the erased head to preserve nullability
metadata. `Tuple.ceylon` provides the native refinement declaration.

The private Tuple owner specializes
`language/runtime/ceylon/language/Tuple.java` for checked Fenix carriers.
Its prefix copy adapts `makeArray`, `makeRest`, and native `withLeading`.
The ultimate constructor performs the same signed `prefix.length + rest.size`
check. Size, indexed lookup, last, rest and cursor opening/pulls use the
pinned native delegation rules against the retained terminal. This
specialization uses Fenix's erased collection slots in place of the
legacy reified descriptors. The original Ceylon files retain their pinned bytes.
[M78 evidence](docs/history/milestone-78-tuple-spread.md)

## M79 nonempty tuple conversion

The original `Sequence.ceylon:83–84` and `ArraySequence.ceylon:57`
bodies are bound to their checked zero-argument declarations. The
former executes `arrayToTuple(Array(this))` and the latter passes its
existing Array backing to the native conversion. The checker represents
the result `[Element+]` as `Sequence<Element>`. Fenix follows the
physical Tuple result separately and dispatches its admitted tail reads
through the existing Sequential slot. The original Ceylon sources
retain their pinned bytes.

The private JVM adaptation uses the following native references from
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Pinned path under `language/runtime/` | Git blob | Adaptation |
| --- | --- | --- |
| `ceylon/language/Array.java` | `983718b9bd32c05aa2233eab93d392a1fba50892` | `createArrayFromList` reads size, checks its length, opens one cursor and pulls exactly that many times. Fenix uses its boxed storage. |
| `org/eclipse/ceylon/compiler/java/Util.java` | `21bf7eeaf4ff361e604fcb0d5c1a84b22ac63afc` | `toInt` supplies the signed length check and overflow text for the sized Array copy. |
| `ceylon/language/arrayToTuple_.java` | `54684f122ea3225691d92eb46339904a645cd1a2` | The native empty assertion precedes construction of a closed Tuple over the boxed array. |
| `ceylon/language/Tuple.java` | `12a53ca022fd08f9b574e252becf02bd40eadf93` | `tuple()` preserves identity with a physical Empty terminal. With an open terminal it narrows size as a raw JVM int, copies the prefix, and reads the terminal by index into a new closed Tuple. |

Fenix retains nullable and reference payloads in its existing erased
carriers and carries the checked nullability through private storage.
[M79 evidence](docs/history/milestone-79-tuple-conversion.md)

## M80 lazy Iterable chaining

The JVM executes the checked anonymous wrapper's `iterator` body in
`language/src/ceylon/language/Iterable.ceylon`, the original
`Empty.chain` identity refinement in `language/src/ceylon/language/Empty.ceylon`,
and the constructor initialization and `next` body in
`language/src/ceylon/language/ChainedIterator.ceylon`. They are unchanged
bootstrap resources from upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The newly pinned
`ChainedIterator.ceylon` is 1,249 bytes with SHA-256
`9ec3d30ef65d6a3579306e8a3fb83c453810556d96aee6bc4066dabcca356d59`.
The lowering uses existing private Iterable/Iterator slots and the exact
Finished singleton. The chain wrapper's additional overrides and
`ChainedIterator.string` remain outside its executable surface. No native
source adaptations were needed.


## M81 saved sequence append and prepend

The JVM executes the checked `append`, `prepend`, and selected
`JoinedSequence` bodies from `language/src/ceylon/language/Sequence.ceylon`
and the two identity refinements from `language/src/ceylon/language/Empty.ceylon`.
The JoinedSequence iterator shares the original cursor execution established in
M80. The original Sequential and ArraySequence declarations supply the verified
contract and inherited slot. These bootstrap resources match upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` byte for byte. The JVM stores
the two sequence references in the library's order. Its private join slots
admit Empty, ArraySequence and JoinedSequence. The other JoinedSequence
overrides and native Tuple composition remain open.


## M82 native Tuple append

The checked declaration in `language/src/ceylon/language/Tuple.ceylon`
matches upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.
The JVM emitter adapts the native `append` body from
`language/runtime/ceylon/language/Tuple.java` and the signed length
conversion from `language/runtime/org/eclipse/ceylon/compiler/java/Util.java`
at that revision. Their respective SHA-256 values are
`3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3`
and `f795b90ec1fbc1b5e48b3568d0f64dc7af5d68d6911173ce721add594dab1319`.

The adaptation maps the original calls to private fixed-Tuple and
sequence slots. The checked nullability bit carries the bounded
payload metadata in place of the reified element descriptor. The
verified Finished singleton supplies the cursor test. The original
copy order, checked length narrowing, int addition, and open-terminal
delegation are retained. The stage reuses the unchanged Iterable,
Iterator, Sequential, Sequence, ArraySequence, Empty and ChainedIterator
sources used by the prior milestones.


## M83 lazy chain cardinality

The JVM executes the original wrapper overrides of `empty` and `size`
in `language/src/ceylon/language/Iterable.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The checked bodies read
the original slot on `outer` and `other` through the captured private
Iterable references. `empty` short-circuits and `size` adds the two
results in source order. The checked inherited `size` body still
calls `count` with the original always-true predicate. Its default
`count` advances the operand's iterator and counts every payload,
including null. The imported Ceylon sources are byte-identical to
the pinned revision, and this milestone adds no native adaptations.


## M84 lazy chain predicate queries

The JVM executes the original `any`, `every` and `count` wrapper
overrides in `language/src/ceylon/language/Iterable.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The verified dispatch on
`outer` and `other` forwards the same callable. `any` uses the
original disjunction, `every` uses the original conjunction, and
`count` uses the original sum of the operand results.

The checked inherited loops and the existing Empty and ArraySequence
refinements come from the same pinned revision. ArraySequence forwards
to the existing JVM Array predicate operations, which preserve the
native loops in `language/runtime/ceylon/language/Array.java` at that
revision. Its SHA-256 is
`bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`.
The nine compared Ceylon units match the pinned Git blobs byte for byte.
The Array predicate adapters predate M84.


## M85 lazy chain directional search

The JVM executes the original `find` and `findLast` wrapper overrides
in `language/src/ceylon/language/Iterable.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. It stores the result of
the first operand's search and dispatches to the other operand only on
null. The checked callbacks accept the present element type. Both
operand calls use the same callable and their original slots.

The verified original Iterable defaults, Empty `find`, inherited List
`findLast` on Empty, and the ArraySequence forwarding bodies retain
their behavior. The existing JVM Array operations retain the
forward and reverse loops and null filtering of the native methods in
`language/runtime/ceylon/language/Array.java` at the same revision.
The ten compared Ceylon units match the pinned Git blobs byte for byte.
The Array search adapters predate M85.


## M86 views over saved sequence joins

The compiler uses the checked `Sequence.sublist` and `Sequence.reversed`
defaults on the JoinedSequence owner in the original
`language/src/ceylon/language/Sequence.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The existing Subsequence
and Reverse bodies retain the original owner. They use the checked
clamps, index reads and cursors, including the Subsequence take/skip
iterator and the Reverse identity when reversed again. The checked Empty
refinements use the canonical instance. The ten compared language units
match the pinned Git blobs and the staged checker JAR byte for byte.

The native List-copy adaptation in `JavaEmitter.arrayListCopy` now also
serves direct Array construction from proven Integer and nullable
Integer views. Its reference is `createArrayFromList` in the pinned
`language/runtime/ceylon/language/Array.java`, SHA-256
`bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`.
It uses Fenix's existing boxed backing, checks that size fits a JVM int,
then opens an iterator and copies exactly that many elements. The private
view carrier selects this path. Other owners reaching the same typed
helper use the existing Iterable constructor.


## M87 inclusive spans over saved sequence joins

The JVM executes the original `JoinedSequence.span` and
`Sequence.span` method bodies from
`language/src/ceylon/language/Sequence.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The checked override
short-circuits the seam comparisons and returns the exact captured
operand. Its lexical fallback uses the original direction, disjoint and
full-span checks. Reads inside the default still dispatch against the
physical joined owner. A partial span uses the checked Subsequence and
Reverse views, the existing bounded native List copy and the
ArraySequence constructor.

The private JVM span capability carries the lexical default for
JoinedSequence. The native copy retains M86's boxed backing and
checked-length iterator loop. The ten compared Ceylon sources match the
pinned Git blobs and staged checker JAR byte for byte.


## M88 directional spans and measures over saved sequence joins

The JVM executes the original `JoinedSequence.spanTo`, `spanFrom`
and `measure` overrides and their three lexical Sequence defaults from
`language/src/ceylon/language/Sequence.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The checked overrides
retain the operand comparisons and exact capture returns. Each default
calls the inclusive span slot on the physical receiver, so a seam
reached through the default can still return a captured operand.
The original signed Integer expression `from+length-1` retains its
wraparound.

The existing private spanning capability carries the checked defaults
and the inclusive override. Partial spans use the M86 views and bounded
List-copy adaptation through M87. The ten compared Ceylon sources
match their pinned Git blobs and the staged checker JAR byte for byte.


## M90 ordinary and Empty sequence split

The JVM executes the original `Sequence.slice` and `Empty.slice`
bodies from `language/src/ceylon/language/` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The Sequence body
virtually dispatches its two indexed ranges to the original
`ArraySequence.spanTo` and `ArraySequence.spanFrom` overrides on an
ArraySequence. The Empty implementation returns both references to
its canonical receiver. The checked declarations refine the original
`List.slice` slot. The JVM uses a private interface for these two
physical implementations and stores the two results in the existing
fixed Tuple prefix.

The pinned Ceylon resource bytes and native runtime adaptations are
unchanged. Partial ArraySequence results use the existing native
Array range and copy operations.


## M91 split at and around a saved sequence join

The JVM executes the original `JoinedSequence.slice` from
`language/src/ceylon/language/Sequence.ceylon` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The checked seam branch
reads the left size once and puts both captured references in the
fixed Tuple carrier. The original lexical `super.slice` enters
the existing private Sequence split interface. Its original indexed
prefix and suffix operations dispatch virtually on the join.

Partial results use the existing checked Subsequence and native
List-copy path. The pinned Ceylon resource bytes and native runtime
adaptations are unchanged.


## M92 inclusive native span on a closed Tuple

The JVM specializes the native prefix-copy branch of
`language/runtime/ceylon/language/Tuple.java:402` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` and Git blob
`12a53ca022fd08f9b574e252becf02bd40eadf93`. The checked Ceylon
declaration requires both Integer bounds. The emitted body narrows
the first bound before reading size, orders the signed bounds,
checks disjointness and clips the interval. The result is canonical
Empty or a new Tuple with a copied prefix and an Empty terminal.

The existing overflow emitter follows the pinned `Util.toInt(long)`
from `language/runtime/org/eclipse/ceylon/compiler/java/Util.java`,
Git blob `21bf7eeaf4ff361e604fcb0d5c1a84b22ac63afc`. The adaptation
copies or reverses Fenix's parallel nullability array alongside the
prefix. The verified Empty terminal bounds the clipped casts to JVM
array indexes. The pinned Ceylon sources are unchanged.


## M93 directional native spans on a closed Tuple

The JVM implements the pinned native `Tuple.spanTo` and `Tuple.spanFrom`
guards from `language/runtime/ceylon/language/Tuple.java` at
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`12a53ca022fd08f9b574e252becf02bd40eadf93`. A negative prefix
returns canonical Empty before reading size. A suffix reads size
before its past-end guard and reaches the existing checked native
span only when the guard permits. Both use M92's closed-prefix copy
and overflow adaptation.

The lowering proves the checker's positional result for a literal
suffix bracket against the copied prefix. The other directional
forms carry their checked Sequential result. The bundled Ceylon
sources and runtime reference blobs are unchanged.


## M94 native measure on a closed Tuple

The JVM specializes `Tuple.measure` from
`language/runtime/ceylon/language/Tuple.java:352` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`12a53ca022fd08f9b574e252becf02bd40eadf93`. The native prefix
path uses signed 64-bit length adjustment before the size read
and empty guards. It clips the copied prefix and follows the
pinned crossing branch at the exact prefix boundary by calling
the verified Empty measure with bounds `0, 0`.

Fenix copies its per-position nullability array alongside the
values. The proven closed prefix bounds the narrowed array indexes.
The original Ceylon resources and native reference blobs are unchanged.


## M95 native Tuple reversal forwarder

The pinned `language/runtime/ceylon/language/Tuple.java:1454` at
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`12a53ca022fd08f9b574e252becf02bd40eadf93`, forwards `getReversed`
to the inherited Sequence implementation. Fenix's Tuple carrier
inherits that verified default directly. The unchanged original
`Sequence.ceylon` constructs `Reverse()` and implements its
identity reversal, lookup and cursor. The generated Tuple carrier
retains the original view's owner and deferred reads.


## M96 native Tuple span across a terminal

The JVM applies the open-terminal branches of
`language/runtime/ceylon/language/Tuple.java:402` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`12a53ca022fd08f9b574e252becf02bd40eadf93`. The first-bound
conversion and M93's directional guards remain in effect. A
prefix-only result short-circuits the terminal emptiness test.
A terminal-only cut forwards the relative bounds in the requested
orientation. A crossing cut copies the prefix and per-position
nullability metadata, sends ascending bounds to the original
terminal span, and wraps the new Tuple in the original Reverse
only for the descending case. The pinned Ceylon resources and
native reference blobs are unchanged.


## M97 native Tuple measure across a terminal

The JVM follows the open-terminal branches of
`language/runtime/ceylon/language/Tuple.java:352` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`12a53ca022fd08f9b574e252becf02bd40eadf93`. The initial signed
length adjustment, size read and clipping retain their native
order. A terminal-only result dispatches directly to the original
terminal, and a crossing result copies the prefix and its
nullability metadata and retains the returned terminal. A measure
ending at the exact prefix boundary still performs a zero-length
terminal measure. The pinned Ceylon resources and native references
are unchanged.


## M98 native Tuple split forwarder

`language/runtime/ceylon/language/Tuple.java:1472` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`12a53ca022fd08f9b574e252becf02bd40eadf93`, forwards `slice` to
the Sequence implementation. The generated Tuple inherits that
verified default and implements its directional slots with the native
Tuple guards. The original Sequence pair expression evaluates the
prefix before the suffix. The Tuple halves retain their checked
sequence element types, including the admitted closed String|Integer
case. The pinned Ceylon library resources are unchanged.


## M99 immutable Tuple pattern statement

The evaluation order follows the pinned
`compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/StatementTransformer.java`
at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`8b489049642fba51a9bc442c744a4b5ea3f64442`. A single temporary
receives the right-hand side, then `getFromFirst` reads positions
0 and 1 for the two immutable locals. Fenix applies this to a
checked fixed pair with plain names, using the existing Tuple
storage and owner proof. No legacy backend source or Ceylon library
source was changed or imported for this milestone.

## M162 original `nothing` getter

The already bundled `language/src/ceylon/language/nothing.ceylon`
at upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`,
Git blob `f794436970a85c5b3d5ab5b864b4bf1df6021cdf`, now executes
as a complete Ceylon unit in application mode. Its 858 bytes retain
SHA-256 `4a3eb129d7c7ae28d59485a1705cb31b23f3188ee1073bc89c93e7841969282b`.
The header, annotations, declaration and assertion body are unchanged.
Bootstrap pins these bytes before selecting the checked getter.
Application emission evaluates the original assertion from the pinned
source on every read. It uses the existing `ceylon.language.AssertionError`
owner, embedded in the application or provided by the verified ordering
runtime. No native code was imported or adapted for this milestone.

## M166 Throwable and resource protocol declarations

The existing bootstrap units retain the bytes of
`language/src/ceylon/language/` at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Original unit | Git blob |
| --- | --- |
| `Throwable.ceylon` | `4fa41f734b9afbc9e6570ffc0a0569707f81e706` |
| `Usable.ceylon` | `778ecec6640ab0c25cf7660e4655357f87a64867` |
| `Destroyable.ceylon` | `4f114644c865e300c757f363be09f5f920b894a7` |
| `Obtainable.ceylon` | `dcad311a3a6fda7cb52104d2254802c68013eccb` |

Bootstrap pins the bytes and verifies the original declaration identities
and protocol signatures. Applications emit the three original interfaces
as private JVM interfaces when selected. The checked Throwable transport
uses the same `java.lang.Throwable` erasure as the pinned upstream JVM
transformer. Reading the original `cause` uses the JVM's `getCause()`
method, as in the two pinned native exception owners. The existing Fenix
native owners and the source headers, annotations and formal slots are
unchanged. No executable Throwable class is imported.

## M171 original JVM identity hash and infinity

The existing bootstrap resources are byte-identical to the files under
`language/src/ceylon/language/` at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| File | Upstream Git blob | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `identityHash.ceylon` | `a56082a04e118c9cb98e3aced8a57bf37bdecdbd` | 1265 | `205c97ad1aad4da6177c4206dc8cca1f876e8b0ed6afd8cd4f91d1e8c9f6c51e` |
| `infinity.ceylon` | `116fc19bad569f79cdeef4dc67a12a2f3622676f` | 1299 | `50fad09e21e61fe8ceb923865c7b09a91ebb62d857bea5dadd159bb02d7800fa` |

Fenix checks and projects their original `native("jvm")` bodies. The JVM
projection carries `Identifiable` as the same Java Object reference, widens
the Java `int` result to `long` and maps the Ceylon field spelling to
`Double.POSITIVE_INFINITY`. The source files retain both JS bodies and
the JS-only `_BasicId` declaration. No new native Java source was imported.
The existing ordering adaptation and license records apply to the base product.

## M172 shared Iterator and boxed Integer

`language/src/ceylon/language/Iterator.ceylon` retains the original 1,874 bytes
at `060c4faecbcf0f334565832354683b4bb1d31e2c`, Git blob
`9898e0518d1d98649c122b85c2a47647a8f2f381`, SHA-256
`205d8145f4f3cabb171c0a746fbd8555f2a12eb1ecbf5b36c300a9e098890422`.
The generated JVM interface preserves the checked `Element` type parameter
and formal name. Erasure uses `Object` for `Element|Finished`. The product
records compile-time variance and the omitted runtime type descriptors.

The `Integer.iterator-box` native excerpt uses the same-type comparison and
instance hash fold from `language/runtime/ceylon/language/Integer.java`, Git
blob `f7db14968568467c1d95cfd3ca0b79eb1a154aaf`, lines 923–945. It projects
the comparison directly onto the box and implements the existing
`NumericValue` carrier seam. The original `Name` annotation is retained.
The instance hash's `Transient` metadata and the instance mixed Float
branch belong to the deferred boxed Float surface. The existing scalar
Integer and Float comparison code and prior slice class bytes are retained.

## M173 runtime and system JVM objects

The existing bootstrap copies of `language/src/ceylon/language/runtime.ceylon`
and `language/src/ceylon/language/system.ceylon` are byte-identical to
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. M173 uses the shared
headers, shared `string` refinements and matching JVM implementations in
those files. See the Git blobs and executable evidence in the
[M173 record](docs/history/milestone-173-runtime-system.md).

The shared first-access cell uses the existing projection of
`language/src/ceylon/language/InitializationError.ceylon`. Trusted native
reference reads preserve the unchecked-null guard from
`language/runtime/org/eclipse/ceylon/compiler/java/Util.java#checkNull`
at the same revision. That guard uses the previously adapted
`ceylon.language.AssertionError`. The product adds generated classes and
binding records from these verified sources.

## M174 Boolean and reified iterator helpers

The source revision is `060c4faecbcf0f334565832354683b4bb1d31e2c`.
The `library/` resources under the JVM compiler preserve these complete
upstream files byte-for-byte and retain their package names and headers.

| Upstream directory | Files | Emitted binary owners |
| --- | --- | --- |
| `language/runtime/ceylon/language/` | `Boolean.java`, `true_.java`, `false_.java` | Classes of the same names under `ceylon.language` |
| `language/runtime/org/eclipse/ceylon/compiler/java/language/` | `AbstractIterator.java`, `AbstractArrayIterator.java` | Native helpers of the same names in the original package |
| `language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/` | `ReifiedType.java` | Original interface at its native binary name |
| `model/src/org/eclipse/ceylon/compiler/java/metadata/` | `CaseTypes.java`, `Class.java`, `Object.java`, `SatisfiedTypes.java`, `Transient.java`, `ValueType.java` | Annotations of the same names in the original package |

The checked `Boolean.ceylon`, `ParseException.ceylon`,
`parseBoolean.ceylon` and `annotations.ceylon` bootstrap resources remain
byte-identical. The complete `language/src/ceylon/language/impl/bases.ceylon`
is now copied byte-for-byte to the trusted bootstrap resources. The runtime
builder checks it in the private `ceylon.language.impl` package and emits
only the checked `BaseIterator<Element>` declaration, with the original
`Iterator<Element>` relationship and an added JVM constructor slot for
the reified element argument. The resulting descriptor identifies the
base owner and retains the element descriptor passed through the native
helper constructors.

`ParseException` projects the checked String constructor and exception
delegation. The original Ceylon String switch and optional parser project
into `parseBoolean_` separately from the unchanged native `Boolean.parse`
body. Two compiler bridges adapt returned cases to the application's
existing JVM Boolean carrier. `AbstractAnnotation$annotation$` and
`StaticAnnotation$annotation$` project the checked original annotations'
target constraints into Java annotation interfaces for the native classes.

The bounded replacement at the native `TypeDescriptor` binary name is new
Fenix code. The original implementation in
`language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java`,
blob `a7644db3b60e16648022dbc404dd69a230c3b49d`, is a reference for the
native factory linkage. The artifact records the new implementation as a
Fenix input. The existing language and model Apache 2.0 license resources
cover the inherited sources.
[M174 implementation and validation](docs/history/milestone-174-nominal-descriptors.md)

## M175 Character and generic ordering and enumeration

The JVM compiler's `library/ceylon/language/Character.java` resource is
the complete, byte-identical native file at `language/runtime/ceylon/language/Character.java`,
revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, blob
`e953e144a2aacb81d4e5d3e6c0a605178b34a486`. It uses the existing Apache 2.0
language license resource, retains the original annotations and references
the shared nominal descriptor.

The checked bootstrap copies of `Character.ceylon`, `Comparable.ceylon`,
`Ordinal.ceylon`, `Enumerable.ceylon` and `annotations.ceylon` already match
that revision. The runtime builds the Comparable defaults using the existing
lowering and projects the checked Enumerable defaults from their typed
expression bodies. It emits the original Ordinal formals and the
`FinalAnnotation$annotation$` interface from the checked annotation constraint.
Java's explicit Object-first intersection bounds preserve the self parameter
in generic signatures while retaining Object erasure for existing Comparable
callers. The companion classes supply the native mixin accessor signatures and
execute the Ceylon defaults on source implementations.

`library/org/eclipse/ceylon/compiler/java/Util.java` retains the original
header and extracts the method bodies of `toInt(long)` and
`makeUnimplementedMixinAccessException()` from
`language/runtime/org/eclipse/ceylon/compiler/java/Util.java` at the same
revision, blob `21bf7eeaf4ff361e604fcb0d5c1a84b22ac63afc`. The surrounding
shell is limited to a private constructor and the OverflowException import.
The source record carries hashes for both the upstream reference and the
compiled extraction. [M175 implementation and validation](docs/history/milestone-175-character.md)

## M176 shared Empty and native Callable

The `library/ceylon/language/Callable.java` JVM resource is the complete
native file from `language/runtime/ceylon/language/Callable.java` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The matching `TypeParameter.java`,
`TypeParameters.java` and `Variance.java` resources come from
`model/src/org/eclipse/ceylon/compiler/java/metadata/`. All four are
byte-identical, preserve their original headers and packages, and use the
existing Apache 2.0 language and model license resources.

The existing bootstrap resources `language/src/ceylon/language/{List,Sequential,Empty,Iterator,Finished,Callable}.ceylon`
remain byte-identical. The mixed builder projects the checked public slots
from List and Sequential and emits the original List lookup delegation,
Empty refinements and `emptyIterator.next` body. Java `Void` is the type
argument for the selected `Nothing` applications. The Java Empty interface
permits only the checked `empty` case. The native Callable retains all 15
declared methods, a single Java type parameter, and the two original Ceylon
type parameter records. `empty-sequence-bindings.tsv` records the selected
slots and `library-omissions.tsv` records the deferred members and owners.
[M176 implementation and validation](docs/history/milestone-176-empty-sequence.md)

## M177 public one-element Tuple

The checked `language/src/ceylon/language/Sequence.ceylon` and `Tuple.ceylon`
bootstrap resources remain byte-identical to revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The builder checks the Sequence
parent and formal `first` slot and checks Tuple's initializer and the ordered
covariant `Element`, `First` and `Rest` bounds and default. The Java Sequence
interface projects `first` and inherits the existing List and Sequential slots.

The `library/ceylon/language/Tuple.java` JVM resource is an extraction from
`language/runtime/ceylon/language/Tuple.java` at that revision. The complete
upstream file has SHA-256
`3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3`.
The extraction retains the original package, license header, selected native
annotations, storage types, first, size, indexed read, descriptor cache, and
cursor constructor, `next` and `toString` bodies. `getRest` selects its original
one-element branch. The initializer retains the ordered descriptor argument
slots and enforces the selected one-element shape and exact descriptors. Its
array initialization is the original one-item `makeArray` branch. The erased
Java `Rest extends Sequential` bound lets `Empty` retain its existing
`Sequential<Void>` signature while the checked Ceylon bound and the canonical
tail check establish the concrete tail. The cursor's tail has an unbounded Java
type argument for the same reason. The original `toInt` and descriptor-taking
`BaseIterator` are reused.

Descriptor computation specializes the original reverse accumulation to one
item. Integer and Empty use the projected runtime class identities. Character
supplies its actual reified descriptor. Empty contributes Ceylon bottom to the
original element union. This contribution requires no Java `Void` descriptor or
metamodel lookup. The nominal arguments remain `Element`, `First`, `Rest`.
General flattening, other shape constructors, collection methods, unselected
annotations and Java and Ceylon serialization dependencies are recorded in the
omission ledger. The compiled extraction and upstream reference are both
fingerprinted in the product source record.
[M177 implementation and validation](docs/history/milestone-177-one-element-tuple.md)

## M178 original emptyOrSingleton

The checked `language/src/ceylon/language/emptyOrSingleton.ceylon` bootstrap
resource remains byte-identical to revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` at SHA-256
`a36b660cb4e3406950be7bdd300fbdb5426d56618a541337ba1530a162f65cb0`.
The builder verifies the generic declaration, original parameter identity,
existence narrowing, single narrowed element and empty alternative. It emits
the complete expression once in `ceylon.language.emptyOrSingleton_` and
records the logical `[]|[Element&Object]` result in both the binding record and
the generated method's Ceylon type metadata.

The JVM signature retains the method's `Element` parameter. The lowered
call supplies the closed descriptor for `Element&Object` in the admitted
`Integer?` application. Both results use the existing `Sequential<?>` owner
because the Java projection represents the Empty branch as `Sequential<Void>`.
The generated body calls the shared native Tuple constructor or canonical
Empty accessor and forwards the original payload reference on the present
arm. All earlier runtime classes keep their definitions.
[M178 implementation and validation](docs/history/milestone-178-empty-or-singleton.md)

## M180 source-defined Singleton

The checked bootstrap resource for `language/src/ceylon/language/Singleton.ceylon`
matches the upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`,
Git blob `4c1505b7d27051261fb648b46880a048d31d4be4` and SHA-256
`9ad8644ef76c735bcf5d0dbe0263551eeae6508b86d6ce8a2c9d10d4861141b3`.
The runtime builder checks the pinned initializer parameter and captured
element identities and selects the original `first`, `size`, `rest`,
`getFromFirst`, `iterator` and cursor `next` bodies. It inherits the
already checked List.get delegation to getFromFirst.

The public Java projection retains its generic `Element` parameter and
uses the existing `Sequence`, `BaseIterator` and nominal descriptor
owners. A runtime precondition restricts construction to the closed
Integer box and descriptor. The canonical Empty reference crosses
the checked covariant `Sequential<Nothing>` return through a confined
Java cast. The object expression is represented by a private static cursor
class with the captured element and its own Boolean `done` state. The
omission ledger records the other source members, both `string`
refinements, and serialization.
[M180 implementation and validation](docs/history/milestone-180-singleton.md)

## M181 optional Singleton and Null descriptor

The checked bootstrap resource for `language/src/ceylon/language/Null.ceylon`
matches upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`,
Git blob `02de654c54321938d69f10a8d76061c711466707` and SHA-256
`d740c32ebd4fd4c2861f246f754dbe15990e8aa916ab08ce0b1de60c0b1cfd6b`.
The builder verifies the abstract nominal declaration, its Anything
supertype and single `null` case. The class supplies the descriptor's
defining class identity and the one value travels as JVM null.

The selected project-owned TypeDescriptor variant is a bounded adaptation
of the existing nominal projection. Upstream `TypeDescriptor.Union`
and its `getMembers` and `union` entry points establish the representation
and the order-independent equality contract. The selected variant
retains nominal arity and loader checks and represents the two alternative
descriptors for `Integer|Null`. The broader upstream union, tuple,
intersection and metamodel machinery remains outside the slice. The
builder validates and records the variant separately so predecessor
products still select their artifacts byte-for-byte.

Singleton adds the bounded constructor input check for the optional
argument. The original captured Integer or null and cursor state
bodies remain selected from the same pinned Singleton source. Full
serialization, subtype queries and metamodel conversion remain open.
[M181 implementation and validation](docs/history/milestone-181-optional-singleton.md)

## M182 native AbstractCallable and logical argument descriptor

The fixed-unary runtime projection adds
`language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractCallable.java`
from upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`. The original bytes
have SHA-256 `7e39d34fed6c01edff14849f9ca9664e767fbc40d029a0d6759651823e2aebf3`.
The checked-in projection has SHA-256
`9173f01baa692be3c611cab7429b43b3b00eb9e1ae49d7c8b1fd569db057e88f`.
It removes only both `$spreadVarargs$` helpers and their unused `Util` import.
The helpers depend on general sequence copying through
`Util.sequentialCopy` and `ObjectArrayIterable`. The original header,
metadata, constructor, call methods, forwarding, descriptor, equality,
and string behavior remain byte-for-byte in the retained source.

The callable-specific Fenix `TypeDescriptor.java` projection extends the
optional Singleton variant with the two-argument logical arity for the
exact defining `AbstractCallable.class`. Its Java declaration uses one
type parameter while its Ceylon metadata and inherited `$getType$` retain
Return and Arguments in that order. Other class owners follow their existing
arity rules, including the Callable interface and equal names from other
loaders. No Ceylon source was changed. AbstractCallable's native Callable,
Sequential, Empty and reification dependencies come from the same slice.
[M182 implementation and validation](docs/history/milestone-182-fixed-unary-callable.md)

## M183 original eager Singleton.map

The eager Singleton.map projection uses the existing, unchanged
`language/src/ceylon/language/Singleton.ceylon` pinned at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Before emission the
builder verifies the checked declaration's Iterable.map refinement,
the Result application of the Singleton constructor, the callback's
Element and Result bindings, and the callback's read of the captured
constructor parameter. The Java projection passes the Result descriptor
to that constructor and invokes the callback through the native Callable
slot. The new binding record identifies this selection. The retained
AbstractCallable native source and TypeDescriptor variant are those
recorded for M182.
[M183 implementation and validation](docs/history/milestone-183-singleton-map.md)

## M184 original lazy Iterable.map

The lazy map projection selects the existing, byte-identical
`language/src/ceylon/language/Iterable.ceylon` from upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Its SHA-256 is
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.
The checked source selection verifies `this`, the comprehension's
bound element and callback, and the result's Element and Absent
arguments. The JVM projection emits the original iterator formal
and a deferred comprehension that advances the source cursor and
applies the callback through the native fixed-unary slot. The
public Singleton implements the interface and javac supplies the
covariant bridge to its original eager override. The projected
default uses the checked Null absence of the admitted source
producers. The runtime binding, omission and source records
identify this selection. No imported source or native adapter changes.
[M184 implementation and validation](docs/history/milestone-184-iterable-map.md)

## M186 bounded native String

The pinned upstream source `language/runtime/ceylon/language/String.java`
from `060c4faecbcf0f334565832354683b4bb1d31e2c` is stored byte-for-byte at
`jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/ceylon/language/String.java`
with SHA-256
`95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740`.
The already imported `language/src/ceylon/language/String.ceylon` is
unchanged and pinned at SHA-256
`4c695cf6a306b228a6bbebe6d29e2bf7eade61f80278aad6ecb2fa7eafa44208`.
The existing language license applies.

During the product build, the native compilation source selects the
String constructor's boxed String fast path and generic Iterator loop
with the original accumulation and Finished termination. It omits the
Array.ArrayIterable optimization. Its Java Iterable and local Iterator
use wildcard element types because the Java Void projection of canonical
Empty cannot express Ceylon's covariant Nothing as a subtype of Character.
The checked compiler admits only String, canonical Empty and
Singleton<Character> at this entry point.

The selected size, indexed read, StringIterator, rest, boxing, descriptor,
unboxing and padding bodies are preserved. The generated shell selects
List, Iterable and ReifiedType. It omits the other parents, companion
accessors, metadata and unrelated methods, including searchable-list
prefix, native membership, equality and tokenization. The extracted
pad declaration omits the JVM Defaulted metadata while retaining the
native omitted-argument overload, its default member and the full-arity
body. The size alias metadata is omitted from the projection; the checked
Ceylon declaration retains it. No original Ceylon body was edited.
[Implementation and validation](docs/history/milestone-186-linked-string.md)


## M187 original everyPair and fixed-binary descriptors

The existing upstream `language/src/ceylon/language/pairs.ceylon` and
`language/src/ceylon/language/Anything.ceylon` are unchanged from
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Their SHA-256 values are
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`
and `5e4bb8de30adf3bebfa85c66208311e4f0c3d3e38b9cd5b9e0eb6e671f91efdb`.
The builder checks the original method's typed iterator acquisitions,
ordered Finished guards and selecting call, and lowers that body to the
public Iterable, Iterator and Callable slots. It projects only everyPair
from the pinned pairs unit. Its generated Anything owner records the
logical descriptor independently of java.lang.Object, which remains the
erased carrier for all Anything payloads.

The `binary-callable` variant of the Fenix TypeDescriptor projection
has SHA-256
`5fb2f13014ad8f0bc7695507da4d75b4a05194188897499df0ff1d9f472b0a80`.
It extends the existing callable variant with the exact Character|Null
union. A two-position predicate descriptor uses nested applications of
the existing nominal Tuple owner. This requires no new Tuple values.
The native Callable interface and AbstractCallable implementation come
from the previous products. The fixed-binary predicate uses their existing
two-Object overload and boxes Boolean through the native Boolean owner.
[Implementation and validation](docs/history/milestone-187-linked-every-pair.md)


## M188 native String prefix, equality and membership

The byte-pinned upstream String.java from M186 is unchanged. The
`--list-prefix` product also selects lines 169–190 (boxed and scalar
equality), 204–213 (hash), 1195–1212 (membership), 1214–1235 (prefix),
1304–1331 (code-point length guard), and 3377–3379 (List companion
access). The bodies are preserved. The selected membership, prefix and
companion declarations omit their Java Override annotations because the
bounded Java List interface exposes the length and iteration slots.
The companion getter retains Ignore.

The original, already pinned List.ceylon supplies the size comparison
and startsWith body. The builder checks `List<Anything>` on the prefix
parameter and the ordered `Boolean(Element,Anything)` predicate, including
its two existence conditions and null-sensitive equality. The emitted
companion keeps the virtual shorterThan call and invokes the original
everyPair. The two method-reference adapters delegate to List.iterator
because the existing Java List projection has no Iterable parent.
This keeps the established Empty, Tuple and Singleton parent contracts.
The native getter passes Character's descriptor into the companion.
[M188 implementation and evidence](docs/history/milestone-188-packaged-text-list.md)

## M189 language module and package descriptors

Seven byte-identical files from `language/src/ceylon/language/` at
`060c4faecbcf0f334565832354683b4bb1d31e2c` are staged beneath the same
package paths in the typechecker bootstrap resources. They retain their
upstream headers and are pinned individually.

| Path under `language/src/ceylon/language/` | SHA-256 |
| --- | --- |
| `module.ceylon` | `f3f673cba00de9f0f364335cae963578b9d2d6b2a3fa4ddfdb5ae0f51f44470b` |
| `package.ceylon` | `b0bb14a9626f8a1feb6e3a76952d034e102b0fe091f4c1c78060726a644334ef` |
| `impl/package.ceylon` | `4a44db2938152b31310e9c100339bb148b321e1a2ff58ff76e2fdcf2ee9ddd4d` |
| `meta/package.ceylon` | `91e79adb553acab9f032d4c2ae7d7c04bfae098dd07d7036fdc3bbf0d6fa6717` |
| `meta/declaration/package.ceylon` | `196740077b5c9f602cdc2aec3089f51e26fd8e2a882489cb913bc523e22b6c2e` |
| `meta/model/package.ceylon` | `6c240e327e6d6b64181e5cefba3a1cd76d692f47706c6a66970c21aa2052e1b2` |
| `serialization/package.ceylon` | `059026005286fc8c0e84497318be79c1605d97ff45aad0f70cdf2d1fb13048ee` |

The trusted builder records their source digests in the product and projects
parsed descriptor metadata into a UTF-8 JAR resource. The JVM-only import
retains version `7` as declared and records the system module URI separately.
[Historical descriptor record](docs/history/milestone-189-language-descriptors.md) · [Runtime cutover](docs/history/r4-gate-audit.md#round-5-approval-and-closure)

## M191 runtime-owned Float box

The byte-identical `language/src/ceylon/language/Float.ceylon` from
`060c4faecbcf0f334565832354683b4bb1d31e2c` stays in the existing bootstrap
path. The builder checks its previously pinned SHA-256
`827328c6d9e1a4c240e1537587e1527b6ea3989ed333a44dbbcdbbfb2c01b4bc`.
The upstream `language/runtime/ceylon/language/Float.java` at the same
revision has SHA-256
`794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`.

The runtime builder combines the unchanged scalar helper resource
`numeric/Float.java` with the pinned `numeric/Float.box` excerpt
(`e02d55a803f7561a3391a55fdeabd4e85d4eb2d760edc84692156aa7b4db8909`).
The excerpt keeps the original descriptor field, value field, constructor,
`instance`, `doubleValue`, instance hash, and `$getType$` bodies and the
upstream header. The builder adds the imports and the existing
`ReifiedType` and `NumericValue` interfaces to the class declaration.
The three `NumericValue` methods adapt the Float payload to the existing
implementation carrier. Float's instance equality gates the original
helper dispatch to the genuine final numeric box classes. The selected
primitive hash and comparison bodies are reused from the existing
resource, whose static equality also serves generated scalar carriers.

The `numeric/Integer.float-box` excerpt
(`b9f5f0d759481a9bce7f890598afd64aeeef214bfe7f9c9090203567be7b300b`)
is the existing `Integer.iterator-box` excerpt with matching nominal
guards and delegation to the existing Integer equality helper. This
preserves upstream mixed Integer/Float behavior and strict precision
bounds without admitting implementation carriers in public equality.
The older runtime products still use their original inputs. No Ceylon
source was adapted.
[M191 evidence](docs/history/milestone-191-boxed-float.md)

## M192 original Singleton with a runtime Float element

The checked original `language/src/ceylon/language/Singleton.ceylon`
and its captured cursor bodies remain unchanged. The existing
projection retains the stored element for `first` and the first pull,
and returns the runtime's canonical Finished after the cursor advances.
The builder adds a constructor admission branch requiring the
runtime-owned Float and its nominal descriptor. The Float native
implementation and upstream declaration inputs are unchanged from
M191. The standalone Float transport binding record names the selected
original Singleton slots and their checked types.
[M192 implementation and evidence](docs/history/milestone-192-float-singleton.md)

## M193 original Summable and Invertible projections

The builder reuses the unadapted declarations under the existing
`typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/`
path. Both are byte-identical to their counterparts in
`language/src/ceylon/language/` at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| File | SHA-256 |
| --- | --- |
| `Summable.ceylon` | `24db457adcf25064cdf37e0f2c4d93ace21094122efcd298f687ef5d683812d9` |
| `Invertible.ceylon` | `d9571ac6326bc60e97fbac775a03b3bb53d6ac879616f0b7bb2b836caa189764` |

The checked self bounds and parent edge become Java generic signatures
with Object-erased slots. The JVM projection of `this + -other`
calls the checked negation and addition slots in that order through
`Invertible$impl`. The runtime binding record attributes each slot to
its original unit. Documentation and annotation metadata are recorded as
omissions.
[M193 implementation and evidence](docs/history/milestone-193-additive-protocols.md)

## M194 original Binary projection

The builder uses the existing byte-identical
`language/src/ceylon/language/Binary.ceylon` from
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Its pinned SHA-256
is `538bd1f4d08fcbdb6125764d0a5eea9b762ceef4b76ccc8da8dde20bd6a18025`.
The checked default calls the formal `set(index, false)` with the
original index parameter and language Boolean singleton. The checked
`set` default argument references the language `true` singleton.

The JVM projection preserves a bounded `Binary<Other>` Java signature,
Object-erased self slots, primitive Integer and Boolean parameters,
and a companion with the checked default bodies. A JVM overload calls
the runtime default provider and forwards the same index to the formal
two-argument slot. The runtime provenance and binding records attribute
the declaration and slots to the original Ceylon source.
[M194 implementation and evidence](docs/history/milestone-194-binary-protocol.md)

## M195 complete native JVM Byte

The two new library resources retain their upstream bytes at
`060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Upstream path | SHA-256 |
| --- | --- |
| `language/runtime/ceylon/language/Byte.java` | `39171aadf7845649d3373334c06f6443323263cd9a34e3cc259ecaf120b01ce3` |
| `model/src/org/eclipse/ceylon/compiler/java/metadata/Defaulted.java` | `203dd8e27c7acb5df7e4bc8793359f3483f0ef81435fd29bee55097776ebe722` |

The original Byte declaration remains in the bootstrap resources at
SHA-256 `ad49d4b57f5b025b9bf07167a01a77d1bcf22f40d6582719c61ebf76bad5a66a`.
The builder generates `AliasesAnnotation$annotation$` from the
checked `String* aliases` parameter and target constraints of the
existing original annotations source. It verifies the two shift
aliases, the defaulted Boolean parameter, the native constructors,
the complete JVM method inventory and the checked native declaration
mapping. The verified interfaces let javac derive the erased
bridges from the unmodified Byte implementation.

The compiler's private Byte helpers remain in the existing numeric
resource group. Programs linked to the complete owner omit that
helper class. Private protocol and stream adapters still transport
their existing primitive or `ByteValue` carriers. A protocol adapter
uses the runtime Byte box at the public slot boundary.
[M195 implementation and evidence](docs/history/milestone-195-boxed-byte.md)

## M196 original Singleton with a runtime Byte element

The pinned original Singleton and its cursor retain their storage,
first element, iteration and exhaustion bodies. The builder admits
the exact nominal Byte descriptor with the runtime Byte box in the
existing public constructor guard. The runtime uses the unchanged
native Byte implementation and metadata from M195. The additional
binding record identifies the selected Byte constructor, first
element, cursor and pull slots.
[M196 implementation and evidence](docs/history/milestone-196-byte-singleton.md)

## M198 original numeric protocols

The runtime uses the existing, byte-pinned sources from
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Each provenance path is under
`language/src/ceylon/language/`.

| Source | SHA-256 |
| --- | --- |
| `Multiplicable.ceylon` | `9ec1121c8d918f9fff5b8ead086355f848d78b7054df52182a2f0c99dff38067` |
| `Numeric.ceylon` | `f2f8f8cf82be1b70b2cbcc9a5446ed1526d808052e4f131fc6d8bd8b3a6074d0` |
| `Number.ceylon` | `f3a9746b22d3e5118072ca8acbbdf5f71add75081febca3cdda329dd64c8e324` |
| `Exponentiable.ceylon` | `940fa1123af8e4d954141239995c9abae0e5a4f63a4a1df77467ea659f3a4951` |

The JVM projections retain the applied parent edges and recursive
bounds in generic signatures. The first Java bound is Object, which
preserves the established erased signature layout. The default companion
uses the lowered original Number bodies and dispatches to the published
Invertible slot and Comparison singleton owners.
[M198 implementation and evidence](docs/history/milestone-198-linked-number-protocols.md)

## M199 original boxed Float protocol methods

`Float.protocols` records 23 methods selected from
`language/runtime/ceylon/language/Float.java` at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The upstream file's SHA-256 is
`794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`.
The excerpt uses LF, preserves the method text and attribution, and
trims trailing spaces in the license header. Its SHA-256 is
`c62cb33108ba93fcbc12b6a8690be2d129466258db4a91bb9db737fceb82b7fa`.

The staged Float class combines the scalar and box inputs with the
selected methods, their annotation and Util imports, and the two
applied interfaces. The staging step passes the Java literal directly
to the current Ceylon Exception constructor in the NaN branch of
`compare`. The other 22 selected methods retain their original bodies.
Javac emits the 17 erased bridges. The checked upstream Float.ceylon
source stays byte-identical. The runtime records both native source
fingerprints and the typed dispatch and bridge descriptors.
[M199 implementation and evidence](docs/history/milestone-199-boxed-float-protocols.md)

## M201 original Float aggregate bodies

The builder projects the checked sum and product declarations directly
from the pinned `language/src/ceylon/language/Float.ceylon` unit, lines
68-74 and 86-92. The pin remains
`827328c6d9e1a4c240e1537587e1527b6ea3989ed333a44dbbcdbbfb2c01b4bc`.
The projection derives the literals, source bindings and operations
from those checked trees and emits both members on the existing runtime
Float owner. The verified binding record attributes the JVM methods to
the original source lines. The M199 native excerpt and adaptation remain
unchanged. [M201 implementation and evidence](docs/history/milestone-201-linked-float-aggregates.md)

## M204 original two-operand Float extrema

`Float.pair-extrema` selects both original static JVM helpers, at lines
289–291 and 293–295 of `language/runtime/ceylon/language/Float.java` at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The whole upstream file has
SHA-256 `794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`.
The excerpt keeps the license and method text, with LF and whitespace
trimmed from line ends. Its SHA-256 is
`b5305a5e95edb25cdae13207c7a864d649f23b5d7ffbec58a256582f7de76164`.
The existing Float projection supplies the `Name` import. The builder
pairs these methods with the checked declarations and supplies both
public static `(DD)D` slots on the same verified Float owner. The checked
Float.ceylon source stays byte-identical.
[M204 contract](specs/r4-float-pair-extrema.md)


## M205 original Float constructor and direct members

The successor retains the original value constructor in Float.box, the
selected Float.protocols bodies, and the existing native scalar helpers.
Float.direct preserves the native JVM method text and annotations at lines
752-756, 764-768, 821-830, 832-835, 844-846, 860-864, 871-875 and 883-886 of
language/runtime/ceylon/language/Float.java from the pinned upstream
revision 060c4faecbcf0f334565832354683b4bb1d31e2c. The excerpt has LF and
trims trailing whitespace. Its SHA-256 is
`3c96f6f441e8a1fb364df43794f157e3b50cf15a0f1c29aa4e68fecbb96348e4`.
It publishes seven boxed getters and the original two-double comparison.
The successor also restores the pinned boxed compare throw expression.
The checked Float.ceylon stays byte-identical. The existing primitive
conversion and text helpers, mixed numeric overloads, private generic
compare helper, Float.instance and doubleValue remain available. The
binary32 power helper, compareTo and remaining Java helper inventory
are separate.

Exception.float-direct selects the boxed String constructors, default
providers and message rules from the pinned
language/runtime/ceylon/language/Exception.java, SHA-256
`199bb45a07493f066c1413b910f1a231cac8b0cef03d609fe12fb991f22b50e6`.
The adapted input retains the prior Java String constructor and renders
the JVM class name directly. A constructor flag keeps the Java bridge's
message and initCause behavior separate from the original boxed message
rules. Metadata and Throwable reification remain separate. Its SHA-256
is `a91bc3a42648c5734e29dd7436e4b8d20d2ce5873299d28433f780676ca20cce`.
The prior unboxed OverflowException bridge still forwards its message to
the Java String Exception constructor. The pinned OverflowException.ceylon
declaration keeps its original message parameter and inheritance.
[M205 contract](specs/r4-float-direct-members.md)


## M206 checked Float stream extrema

The checked Float.ceylon source retains its upstream SHA-256
`827328c6d9e1a4c240e1537587e1527b6ea3989ed333a44dbbcdbbfb2c01b4bc`.
The projection selects the original max declaration and body at
lines 99-122 and min at lines 129-152. It derives the floating initializer,
condition operators and properties from the checked syntax. It follows the
checked bindings for the traversal input, accumulator update, early return
and empty assertion. An explicit descriptor tests whether Null satisfies
the checked Absent. The projection returns the selected runtime Float box,
or null on the checked nullable path.

The successor TypeDescriptor projection adds a singleton bottom and its
null-admission predicate to the existing Fenix nominal and bounded union
representation. Its packaged source SHA-256 is
`96512c4ab2725cd298bb5901ad4a57e0f5c5fe66329eaf565193452a1dc097db`.
The Iterable.map projection derives a mapped result's absence from the
source's virtual slot. Compiled nonempty Float producers supply the bottom
descriptor. The Java Void generic marker is used in signatures only. This
projection leaves the native JVM Array, List and iterator extrema paths
for the later implementation decision.
[M206 contract](specs/r4-float-stream-extrema.md)


## M207 Float parse result transport

The successor reuses the runtime ParseException class emitted from the
checked original constructor delegation in ParseException.ceylon. The
source SHA-256 is
`2d9bd921e2041f865d1b7da510ac10e0ac7f1a8128d43d0a5ec83b1982a385bf`.
The Java projection retains its unboxed String parameter and inherited
Exception message. The existing runtime Float instance and doubleValue
methods carry the numeric arm. The binding ledger verifies those owners
and the existing nominal descriptor factory.

The runtime's class entries remain byte-identical to the predecessor.
The compiler uses the Object descriptor for the exact public
Float|ParseException union with a runtime Float box or ParseException.
The nominal descriptor resolves ParseException to the existing class.
General union reification and the parsing implementation are separate.
[M207 contract](specs/r4-float-parse-result.md)

## M208 Float parser prerequisites

The unchanged `language/src/ceylon/language/parseFloat.ceylon` has SHA-256
`829036721cd555ee99fbd0025a74869041e277692b4cfa6d2da8914176881c47`.
The successor checks the complete JVM unit and projects the private
`parseSuffix` switch and `nativeParseFloat` return from their checked
declarations. The selected scoped Java import resolves to the actual
JDK 25 Double.parseDouble method and its declared NumberFormatException.
The Character labels, Integer literals and assertion come from the
checked syntax.

The successor retains static `String.measure` from lines 1526–1555 of the
already pinned `language/runtime/ceylon/language/String.java`. It reuses
the existing String containment and cursor bodies. The selected native
String bodies use Unicode code points. The successor's adapted Util.java
adds the unchanged upstream throwableMessage method at lines 1038-1049,
retaining its direct-message, cause-message and empty-message behavior.
The adapted input SHA-256 is
`0ed8e4b94e6cc262b8d09d66a5f5deabdbbe2bae302a3880685df7d13f710cbf`.
[M208 contract](specs/r4-float-parser-inputs.md)

## M209 checked Float parsing

The successor compiles the complete parser body and both wrappers from
the unchanged checked `parseFloat.ceylon` and `Float.ceylon`. The
projection uses one private Java enum carrier for the checked
ParseFloatState value constructors. It resolves reads through the
checked Value declarations and validates case types through the
distinct Constructor declarations. The grouped state transitions and
accepting-state membership come from the checked tree.

The original static Float.parse specification delegates to
parseFloatInternal, matching the native JVM Float.java forwarding
method. The successor keeps that JVM slot and uses the same private
parser owner in the original nullable wrapper. It reuses the
M208 Double.parseDouble, Character, String and Throwable bindings.
[M209 contract](specs/r4-float-parser.md)

## M210 checked formatter StringBuilder

The StringBuilder successor checks the unchanged StringBuilder.ceylon,
formatFloat.ceylon, Collection.ceylon and Category.ceylon against their
pinned upstream bytes. Actual JDK 25 java.base symbols supply the
StringBuilder constructor, native String and Character append methods,
toString, length and codePointAt, plus Character.charCount. The
binding record preserves both the declaring AbstractStringBuilder owner
and accessible StringBuilder invocation owner of the cursor methods.

The remaining thirteen exact platform signatures, primitive char-array
mapping and authenticated IndexOutOfBoundsException allow the original
JVM unit to check. The runtime projects the formatter-reached builder
bodies and the original Collection.contains and Category.containsAny
loops. The later formatter prerequisites include the Character digit
range and String reversal.
[M210 contract](specs/r4-float-string-builder.md)

## M211 checked Float formatter prerequisites

The unchanged formatFloat.ceylon is checked for the JVM with the
measured java.base Math.log10 (D)D signature and empty declared throws
list. The successor compiles the original helpers and local doScale
function and specializes the checked smallest and largest bodies for
Integer at their original call sites. The public formatter follows
in M212.

The successor retains the static String reversal body at upstream
String.java lines 1742–1757 and the static repeat body at lines
1764–1776. Its Character range specializes the checked Span factory,
initializer, step and cursor using the pinned native Character
methods. It preserves the constructor's successor check even when
only traversal is used.
[M211 contract](specs/r4-float-format-helpers.md)

## M212 checked Float formatter

The original `formatFloat.ceylon` and `Float.ceylon` remain unchanged.
The compiler lowers the checked formatter body and verifies the five
forwarded formals of `Float.format`. The JVM overloads and default methods
follow the pinned native Float.java lines 343–396. The projection lowers
the checked defaults and forwards them through the same formatter owner.
Native Float method annotations remain part of the full owner audit.

The maintained formatting oracle adapts 55 cases from the pinned
`language/test/numbers.ceylon`, SHA-256
`027e00089d48bc75cc7932d0171690d55d66bba01578c677c26e6f0d3758acb7`.
It runs the two full-range endpoint cases and additional Unicode,
numeric, assertion and evaluation-order controls.
[M212 contract](specs/r4-float-formatter.md)

## M213 checked indexed collections

The unchanged `Iterable.ceylon` and `List.ceylon` supply the checked
index loop, List's indexed formal, size and rest defaults, and the
Sublist bounds and cursor. The linked rest returns a live view of its
original List. Its JVM generic return admits a covariant List while
retaining the existing erased descriptor.

The source Float list implements both existing JVM interfaces.
List and Iterable retain their independent JVM parent contracts.
The compiler widens the genuine dual carrier without allocating an
iterator adapter. The existing List companion also retains the
String prefix behavior.
[M213 contract](specs/r4-float-indexed-collections.md)

## M214 native Array storage group

The original native `language/runtime/ceylon/language/Array.java` is
retained byte-for-byte at SHA-256
`bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`.
`FloatArrayRuntimeProduct` selects its fields, constructors, copy and
classification bodies, Float-family factories, size, indexed read,
cursor and List rest forwarding. It uses the pinned `Array.ceylon`
model to check the named constructor and inherited List rest.

The generated class keeps JVM List, Iterable, reification and Java
Serializable. The unlinked search, range and mutation parents and
their metadata stay outside the projection. The used
`getArrayElementClass` queries resolve on the three closed nonnullable
Float descriptors through the existing descriptor owner. The default
constructor rejects other descriptors before reading input. The List
companion accessor drops its `@Override` annotation because the
existing JVM List contract has no companion accessor slot.

The original `model/src/org/eclipse/ceylon/compiler/java/metadata/ConstructorName.java`
is compiled unchanged at SHA-256
`eadf2af825b875cff912e6741cc91f8a017a05a0dfa6bf9cf7ce8a5b58759db2`.
Array's copied constructor and member metadata retains the upstream
owners. The runtime ledger accounts for the projections and open slots.
[M214 contract](specs/r4-float-array-storage.md)

## M215 public Float Array operations

The pinned native `Array.java` above is unchanged. The projection adds
`set` and its storage dispatch, `setJavaItem`, from upstream lines
1401–1434 and 1589–1621. The JVM continues to return null from `set`.
The generated class retains its declared-void signature metadata and
omits the override marker for the unprojected mutator parent.
The upstream legacy void bridge annotation at line 1400 is outside the
selected ABI. Ceylon indexed assignment emits the original setter
descriptor and makes the evaluated right operand available as its result.

Listed Float streams are lowered to deferred Float elements over the
verified Iterable/Iterator and canonical Finished slots. A constructor
from a fixed listed Tuple evaluates those elements before building the
input adapter. Both paths call the original Iterable constructor.
The Java primitive observer uses the pinned typed factories from M214.

[M215 contract](specs/r4-float-array-operations.md)

## M216 native Float sum and product

`numeric/Float.native-aggregates` retains the upstream copyright header
and lines 51–143 of the pinned native `language/runtime/ceylon/language/Float.java`.
The excerpt drops trailing whitespace and uses LF. Its SHA-256 is
`5499dbf4c5fde5da9d54eebba7564d2d72f372b0d8566f4a625a1bbec9dd3374`.
The complete upstream Float.java SHA-256 stays
`794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`.
The runtime adds the existing TypeInfo import and inserts these two
methods on the verified Float owner. The checked declarations and both
native method bodies retain their signatures. The native record replaces
the checked-body aggregate record for this product.
[M216 contract](specs/r4-native-float-aggregates.md)

## M217 native Float stream extrema

`numeric/Float.native-extrema` retains the upstream copyright header
and JVM Float.java lines 145–287. The excerpt uses LF and drops
trailing whitespace. The only method-body edit changes `Math.max` to
`Math.min` at line 211, in the iterator branch of `Float.min`.
The complete original file has SHA-256
`794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`.
The corrected excerpt has SHA-256
`c4bc3005dd215215967349c8ed1eaceb0ff1f7f661e19f1332852f7d67e72fc7`.

The generated owner uses the original TypeInfo and type parameter
annotations. The raw JVM methods preserve the native empty-null
result with either descriptor. The checked caller validates an empty
Nothing result with the same Ceylon AssertionError message used by the
earlier checked projection. Float.ceylon stays byte-identical.
[M217 contract](specs/r4-native-float-extrema.md)

## M218a complete native JVM Float owner

`numeric/Float.complete` retains the original
`language/runtime/ceylon/language/Float.java` bytes at SHA-256
`794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`.
The generated owner applies the M217 Math.min correction. It adds
the Fenix NumericValue interface and methods, checks the same private
carrier boundary in the existing native equality method, and retains
the Fenix scalar comparison overload with the boxed exception message.
The original comparison, parser and formatter methods use the real
published Ceylon runtime dependencies.

All 118 original constructor and method descriptors, including 18
bridges and their declared method metadata, are retained. The ABI
contains four additional Fenix methods. Float.ceylon stays byte-identical.
The remaining source compiler transport is recorded separately.
[M218a contract](specs/r4-complete-native-float-owner.md)

## M220 descriptor-aware JVM source selection

The trusted source inventory pins 230 Ceylon paths and the 27 Java
counterparts named by 24 native contracts at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The original build selections
and content hashes come from the [R4 source inventory](docs/history/r4-inventory.md#source-selection-and-package-coverage).
The frontend accepts an explicit local source export.

The offline test assembles that export with 208 existing original
Ceylon resources and 49 additional fixture streams under
`typechecker/src/test/resources/org/eclipse/ceylon/fenix/pinned-language/`.
The 22 Ceylon additions keep their original paths under `language/src/`
and the 27 Java files keep their original paths under `language/runtime/`.
All 257 source streams match their pinned upstream SHA-256 digests, retain
their original headers and fall under the preserved
[language license](licenses/language-LICENSE). No source adaptations were made.
The Java streams are verified as counterpart inputs.
[M220 contract](specs/r4-descriptor-aware-jvm-frontend.md)

## M225 selected Category default and native String linkage

The builder verifies the local export at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. It uses the original checked
`language/src/ceylon/language/Category.ceylon` and
`language/src/ceylon/language/String.ceylon`, and rechecks the digest of
the consumed `language/runtime/ceylon/language/String.java` bytes. The
original sources keep their original paths, bytes and license headers.

The native String projection adds the boxed and scalar membership
methods at lines 1195–1212, the scalar bridge at 1268–1273, the companion
accessor at 3340–3343 and boxed dispatch at 3350–3353. The generated
owner declaration adds `Category<java.lang.Object>`. The accessor
returns the exact Object application and passes the receiver to the
generated companion, whose checked loop requires no Object type
descriptor. The extracted membership bodies and both dispatch bodies
keep their original Java text. The tokenizer sources remain pinned for
the post-R6 compatibility work. [M225 evidence](docs/history/milestone-225-selected-string-contains-every.md)

## M226 second selected Category default on native String

The selected build continues to consume the same pinned Category.ceylon,
String.ceylon and native String.java bytes. It adds the original native
`containsAny` scalar bridge at lines 1261–1266 and its boxed dispatch at
lines 3345–3348. Both additions retain the original Java text and use the
M225 receiver-only companion accessor. The generator projects the predicate
and Boolean returns from the checked `containsAny` body and retains the
checked `containsEvery` path on the same Category owner.
[M226 evidence](docs/history/milestone-226-selected-string-contains-any.md)

## M228 selected native Array snapshot and checked sequence views

The selected build uses unchanged Array.ceylon, ArraySequence.ceylon,
Sequence.ceylon, Iterable.ceylon, List.ceylon and native Array.java inputs
from revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The generated
Array owner adds the reference copy at native lines 1629–1633, first at
1909–1917 and sequence at 1997–2009. It projects the reference copy directly
for the supported storage and adapts the native annotations to the selected
JVM slots. The checked delegates, views and cursor methods are bound to
their actual published owners in `array-sequence-bindings.tsv`. The
generated view shares the existing List assertion formatters. Published
generic projections use erased casts for the canonical Empty.
[M228 evidence](docs/history/milestone-228-selected-array-sequence.md)

## M229 selected Iterable.sequence default

The selected JVM build checks `language/src/ceylon/language/Iterable.ceylon`
at lines 294–304 in the verified export of revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Its SHA-256 is
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.
The checked Ceylon source, its native Array dependency and the loaded
ArraySequence and Empty source inputs retain their pinned bytes.
The JVM projection supplies Element explicitly and fixes Absent to
Null. Empty's covariant Nothing element type satisfies the source
assertion for this application. Both arms return through the published
Sequential carrier, and the nonempty arm passes the stored native Array
directly to ArraySequence. The JVM entry and source range are recorded
in `iterable-sequence-bindings.tsv`.
[M229 evidence](docs/history/milestone-229-selected-iterable-sequence.md)

## M230 selected Iterable.collect default

The selected JVM build also verifies the original Iterable.ceylon body at
lines 933–936 in the pinned export and emits its map-then-sequence
composition. The selection and `iterable-collect-bindings.tsv` identify the
static JVM body entry and its source range. The result argument is carried
unchanged to the existing virtual map and its M229 materializer. The Java
projection specializes `Result` to the nullable Integer storage domain and
`Absent` to Null. The Ceylon source and native Array inputs keep the M229
pinned bytes and the public Ceylon declarations are unchanged.
[M230 evidence](docs/history/milestone-230-selected-iterable-collect.md)

## M231 selected ArraySequence slices

The build verifies the original ArraySequence.ceylon `measure`, `spanFrom`
and `spanTo` bodies from revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` and checks their common Ranged
refinement identities on the explicit export. The native Array.java source
retains its pinned bytes. The Java projection selects its boxed directional
delegates, inclusive span and reversal logic, checked index conversion,
measure clipping, and reference-storage copy arms. It removes the unrelated
storage branches and their enclosing dispatch, and the native overrides
project onto the selected JVM owner contracts. The source implementation
and public Ceylon declarations retain their original bytes. The
`array-sequence-slice-bindings.tsv` record identifies the three refinements,
the four native members and the project-owned virtual dispatch interface.
[M231 evidence](docs/history/milestone-231-selected-array-sequence-slices.md)

## M232 selected Sequence and view spans

The selected build verifies ArraySequence, Sequence, Integer and the native
Array from revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. It projects the
original span and view bodies over nullable Integer storage, including the
Subsequence and Reverse shortcut refinements and Reverse cursor. It lowers the
checked strict Integer clamps to shared primitive-long comparisons on the
generated Sequence owner. The Array projection extracts the pinned native
`getLast` reference read and reuses M231's boxed native span. The original
Ceylon and native Java inputs retain their pinned bytes.

The binding ledger distinguishes declaration rows, exact shortcut sites,
native inputs and the project-owned virtual dispatch interface. The Sequence
default materializes partial spans through the published native Array
constructor and checked ArraySequence wrapper. ArraySequence's own refinement
preserves the checked native copy path. The public Ceylon API is unchanged.
[M232 evidence](docs/history/milestone-232-selected-sequence-view-spans.md)

## M233 selected JVM operatingSystem

The selected build verifies the original operatingSystem.ceylon and
process.ceylon from revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.
All six getters are selected through the checked JVM object and its
linked header. Only the linked JVM process.propertyValue body is emitted
from process.ceylon. The binding record retains the original
System.getProperty and System.lineSeparator symbol identities and
potential null from getProperty. The selected String inputs extract
the raw native lowercase and emptiness helpers. They retain the
original dotted-I normalization and root locale, with the Locale owner
fully qualified in the generated Java. Native String membership reuses
the selected boxed String path. The pinned source bytes and public
Ceylon API are unchanged.
[M233 evidence](docs/history/milestone-233-selected-operating-system.md)

## M234 selected primitive-array wrappers

The byte-exact `PrimitiveArray.java.template` comes from
`language/template/org/eclipse/ceylon/compiler/java/language/PrimitiveArray.java`
at `060c4faecbcf0f334565832354683b4bb1d31e2c`, SHA-256
`1b5746b1ec6c5a800f4fdced90a1cedda8e20563c20201f54248be51b418fad6`. The
local `filters.tsv` is derived from the eight active filter sets in
`language/build.xml` lines 222–437, SHA-256
`f2740d6f17390ecd4be765238d66d17d687134778134cf4833f4cbf510d22860`.
The inventory records the filter maps and generated source digests. The
local table also records the golden output digests. A dash denotes a
token absent from that map and an empty cell substitutes an empty string.

The source-only builder verifies and publishes the eight complete
original-generated texts. The selected compilation takes ranges
65–119, 192–236 and 289–409 with their documentation from the full files,
drops unused imports and adapts `javax.annotation.Generated` to
`javax.annotation.processing.Generated`. It retains the original
SOURCE-retention annotation and historical value. Copyright headers
stay in the complete and projected sources, and the selected archive
reuses the pinned language and model license copies.

The builder appends exactly lines 1567–1569 of the original
`language/runtime/org/eclipse/ceylon/compiler/java/Util.java` to the
selected Util support. The full upstream blob has SHA-256
`f795b90ec1fbc1b5e48b3568d0f64dc7af5d68d6911173ce721add594dab1319`.
The pinned verbatim excerpt has SHA-256
`49ca1b8455a38d7a72301c8155b3ce0b965d35752ffd0a92a08d62ed6d40c7bb`.
The existing pinned Defaulted source is included unchanged. The compiled
class digests and deferred members and companions are tracked separately
from the full generated texts.
[Inventory](specs/experiments/language-library-reuse/inventory.json) ·
[M234 evidence](docs/history/milestone-234-selected-primitive-array-wrappers.md)

## M235 selected JVM serialization helpers

The selected build retains the checked NativeMap.ceylon, NativeDeque.ceylon
and impl/bases.ceylon bytes from revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. It projects the original JVM
initializers, shared methods and backing-receiver String reads. Map views
and cursors use named private JVM owners that preserve reference identity,
original generic arguments and the canonical Finished value. No new
third-party source or dependency enters the product.

The checked BaseIterable projection keeps `Iterable<Element,Absent>` and
`Absent satisfies Null`. Its descriptor uses the named base owner and both
type arguments. Cursors reuse the existing BaseIterator descriptor. Java
generic calls erase to their verified JDK signatures. The separate ledger
records all 18 executed Java use sites, the two checked Object.string reads
and the source branches linked to each class and member.
[M235 evidence](docs/history/milestone-235-selected-serialization-helpers.md)

## M236.1 checked JVM emission foundation

The selected build emits the original `impl/rethrow.ceylon` body and
`meta/declaration/Variance.ceylon` cases from the verified export at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. It retains the original
declaration, case type and inherited shorthand identities. The selected
getter body comes from its checked String literal. JVM case holders
and the unchecked-throw helper are generated support, with separate
ledger entries. The selected CaseTypes annotation and TypeDescriptor
implementation are reused.

The selected Util extends its native support with the verbatim
`rethrow(Throwable)` member from the upstream
`language/runtime/org/eclipse/ceylon/compiler/java/Util.java` lines 1582–1584.
The source blob SHA-256 is
`f795b90ec1fbc1b5e48b3568d0f64dc7af5d68d6911173ce721add594dab1319`.
The local three-line excerpt has SHA-256
`50aa34f5647f8140233fbb2b9c8cf4246d9ba58fa0ec010e8686c56b9c8be88a`.
It uses the same verified member staging as the primitive-array exception
factory. The Ceylon source and public declarations retain their original bytes.
[M236.1 evidence](docs/history/milestone-236-1-checked-emission-foundation.md)

## M237.1 selected native getter and capture helpers

The [native input catalog](jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/native-inputs/inventory.tsv)
records all 163 Java paths in the pinned `language/runtime` tree and
the distinct 64 model metadata paths from
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The runtime and metadata
comparison locks match the original path and digest membership. The
selected builder compares the catalog with the trusted frontend's 27
counterparts, the eight verified generated wrapper texts, and raw pins
reused in product provenance.

The following whole-file copies retain their copyright and Apache-2.0
headers, original formatting, bodies and JVM declarations. Their source
root is `language/runtime/org/eclipse/ceylon/compiler/java/language/`.

| Upstream filename | SHA-256 |
| --- | --- |
| `Getter.java` | `db82f6cf93c2ba1f9128a5b07922b70d8ec40ecb5fb4e325a6441296d0e53946` |
| `GetterBoolean.java` | `f8c1bc23e5b11457fbe7ce5ff762a0811c2e99ac7afb27c40435c87f84876c8b` |
| `GetterByte.java` | `6089dc45dfcab49b4d8e47ec45a4a13e9810386cc013904f8a922b474d491fac` |
| `GetterChar.java` | `ae0fe7131535d6b85035f87d14b186cb3c1a08ee9b18f903a08dddb47b5da58a` |
| `GetterDouble.java` | `057f554bbc2eff50636973a475f9115d5edd4417ac0bdc66b682404073c5dc47` |
| `GetterFloat.java` | `1cd75afef1944968747045c99e6a3eef6d667fd51abb9dc43f714f1780c9ab73` |
| `GetterInt.java` | `ca580f47c05f896af501264da34f950a3360ff13a1e6cd8c8cc336b41d686e20` |
| `GetterLong.java` | `40937955fbc42795278fd86317447da6a0af27a15a1aaafc1143a63fa70c74de` |
| `VariableBox.java` | `e8bbb4f3909f70fff6cc64b67ce3ed219139e9a2e9eed493d8181c7e31513a5e` |
| `VariableBoxBoolean.java` | `1089921bbf6e3379730e4e16ca402bed071756c7c44367b704500879c0976bcc` |
| `VariableBoxByte.java` | `c0ebe6e4e6071983650181f8153b02cd633be2b315500c64e36286816ec3965d` |
| `VariableBoxDouble.java` | `cad48796f212442576a85363fab30403e57451520d67edbbe2ec2fa454d9f72e` |
| `VariableBoxInt.java` | `fa2cd2bff0beb158f1d59f0193cff52cecaeda3139c55a687db3cff2135d128d` |
| `VariableBoxLong.java` | `f2fd8531b92185c349ac20eb923ee9a8666b0f28f1a73da98549037d6dc55ac7` |

The archive retains the original language and model license streams and
the existing distribution notices. No common component enters this
selected runtime. No component NOTICE exists under these pinned roots.
The Java observer exercises the classes through their actual typed
interfaces. Checked Ceylon capture emission and the remaining metadata
owners stay open.
[M237.1 evidence](docs/history/milestone-237-1-native-source-foundation.md)

## M236.2 checked generic interface sources

The selected compiler reads four complete interfaces from existing
byte-exact pins at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Upstream path | SHA-256 |
| --- | --- |
| `language/src/ceylon/language/Correspondence.ceylon` | `d29dfc1507eb0f66a45acfb903d7cabcfb9f805aecb10f0eaaec53f3b8d68284` |
| `language/src/ceylon/language/meta/model/Gettable.ceylon` | `ea2a6e30a54ab3a4212e5aaea397490784e79216f0386d04c0a23d82a612cb76` |
| `language/src/ceylon/language/Array.ceylon` | `42cbacc8d032d18bc8bb7477ee180acf5afb2e5bbc97e304773d53ec29debaa6` |
| `language/runtime/ceylon/language/Array.java` | `bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da` |

Array's selected JVM header restores the checked indexed mutator
application from the original declaration and native header. The pinned
selected reference-storage setter and two bounds guards are reused
through their existing Java projection. Runtime metadata comes from the
previously packaged annotation types. No new upstream Java or Ceylon
copies are needed. The existing language and model license streams carry
forward.
[M236.2 evidence](docs/history/milestone-236-2-checked-generic-interfaces.md)

## M237.2 original model metadata definitions

The selected runtime compiles all 64 original Java files in
`model/src/org/eclipse/ceylon/compiler/java/metadata/` at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The
[native catalog](jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/native-inputs/inventory.tsv)
lists every original path and SHA-256. The 15 previously selected
sources and the existing `ConstructorName.java` from the native Float
Array profile are reused. The other 48 sources are exact Git blobs
with their original Apache-2.0 headers, formatting and line endings.
The archive retains the original model license, SHA-256
`cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30`.
[M237.2 evidence](docs/history/milestone-237-2-native-metadata-foundation.md)

## M236.3 checked Boolean stream bodies

The selected builder reads three original bodies from its verified
export at `060c4faecbcf0f334565832354683b4bb1d31e2c`. Their existing
source pins remain byte-exact.

| Original path | SHA-256 |
| --- | --- |
| `language/src/ceylon/language/any.ceylon` | `58a0624d9a6f9f2bc952d9c9f9c426298f81e175851d3d27983812b6efa0822f` |
| `language/src/ceylon/language/every.ceylon` | `035e29a07dfdb4134e52c9d8792a1244658c0ba04a1eeebf2eade3df20324c69` |
| `language/src/ceylon/language/count.ceylon` | `cc021bfa471fc26a134f228694de9cc2882336733120d38749c009366cbfda9f` |

The emitted bodies use the selected Iterable and Iterator slots,
canonical Finished, native Boolean conversion and the existing native
Integer successor. No additional upstream source copies are required.
[M236.3 evidence](docs/history/milestone-236-3-checked-boolean-stream-holders.md)

## M237.3 Java-boxed primitive-array views

The eight verified template outputs retain their M234 bytes. The
compilation copies select the existing Array import and both
`getArray` declarations at lines 246–255, with the same
`Generated` import adaptation. The original static declarations
forward directly to the eight Java overloads in
`language/runtime/ceylon/language/Array.java`. Its existing
pinned SHA-256 is
`bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`
at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

The selected compilation restores the original Java backing,
classification, boxing, unboxing and native copy branches. It narrows
the internal ArrayType to the eight Java primitive classifications and
reference storage, uses the selected nominal descriptor lookup, and
retains nullable-first classification. The iterable constructor keeps
its existing descriptor guard. No new upstream file copies enter the
tree.
[M237.3 evidence](docs/history/milestone-237-3-native-primitive-array-views.md)

## M238.2 registered compiler-model sources

The standalone descriptor builder stages the 64 existing compiler-model
sources listed in the [pinned manifest](jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/model-support/sources.tsv)
from `model/src/main/java`. The list records local and upstream paths,
the pinned upstream revision and both SHA-256 values. There are 61
original `model/src` paths and three `common/src` paths. Sixty-two
files retain their upstream bytes. `AnnotationTarget.java` and
`ModelUtil.java` retain their [earlier compiler-model adaptations](#original-source-inventory).
Both license roles are present in the descriptor runtime alongside the
language license.

Isolated javac compiles those sources with the existing descriptor
product and the Fenix graph adapter. The authenticated model source
and class ledgers distinguish 95 imported model classes from the two
adapter outputs and include anonymous and member class ownership.
The authenticated String binding identifies the checked declaration,
native input and emitted binary owner.
[M238.2 evidence](docs/history/milestone-238-2-explicit-runtime-model-graph.md)

## M238.3 registered nominal type conversion

The complete pinned upstream `TypeDescriptor.java` is retained under
`model-support/upstream/` for the exact model-bearing descriptor build.
The original copyright and license header is unchanged. Its SHA-256
is `76b9066af771fae3bb9ef53ae08572c9666c3456cd6c271f1d36eb38d5a3b42e`
at `060c4faecbcf0f334565832354683b4bb1d31e2c`. The isolated
javac parser checks enclosing classes, names, parameter types and
source spans before selecting Generic.applyUseSiteVariance,
Class.toType and Class.toProducedType.

The factory and ordinary descriptor operations come from the existing
binary-callable projection. The model-bearing build adds the selected
methods and the graph resolver interface. The adaptations replace
global module/model discovery and recursion with calls to the
registered graph. The copied variance branch retains its actual
`Type.setVariance` calls. An authenticated ledger records the three
spans, exact input and output hashes and the substitutions. The
separate nominal bindings ledger traces the Character JVM owner to
its unchanged native Java and checked Ceylon inputs, and Singleton to
its checked Ceylon implementation.
[M238.3 evidence](docs/history/milestone-238-3-registered-nominal-type-model.md)

## M237.4 Ceylon-boxed primitive-array views and scalar owners

The five named wrapper methods and their zero-argument witnesses
come from lines 265–275 of the existing verified generated sources.
The complete wrapper files retain their previous bytes. The native
factories, typed backing fields, Ceylon boxing and unboxing and empty
carrier handling are selected from the original Array.java. The
checked List and indexed mutator use the same native slots, and the
existing Java-view and nullable reference paths still run.

Byte.java comes unchanged from the verified export. The checked
Binary, Summable, Invertible and aliases metadata use their original
declaration units from the same export. The bounded Float and
mixed-equality Integer reuse the M191 numeric source and member
inputs. Integer adds its original descriptor field and reification
method from verified native lines 52–54 and 1099–1103. The selected
catalog records complete Byte and partial Float and Integer.
The independent complete Float runtime retains its earlier pin.
[M237.4 evidence](docs/history/milestone-237-4-native-ceylon-boxed-array-views.md)

## M238.4 binary runtime descriptors

The descriptor product adds the existing pinned native metadata inputs
`Module.java`, `Package.java` and `Import.java`. Their source and classfile
identity matches the native metadata catalog and the selected String product.
The original `Ceylon.java` retains its existing source owner. All four files
originate in `model/src/org/eclipse/ceylon/compiler/java/metadata/`
at `060c4faecbcf0f334565832354683b4bb1d31e2c`.

Two additional unchanged native model support interfaces originate at that
same revision under `model/src/org/eclipse/ceylon/model/loader/mirror/`.

| Original file | Raw SHA-256 |
| --- | --- |
| `AnnotatedMirror.java` | `b38449a23c1c9173e77848cb60d7f134d7807905d2a07eaac94d055ebaa9d977` |
| `AnnotationMirror.java` | `fa8c2e54595f576455488446e78c0f2310490deb456d1762f02e4a922a6c803e` |

Both keep their source headers and are covered by the existing Apache-2.0
model license. The descriptor product stages them on isolated javac paths and
attributes their classfiles separately from the original 64-source group and
the Fenix reader and graph adapter. No other mirror source is staged.

The seven unchanged Ceylon descriptor inputs retain their properties record
and source digests. The holder ledger adds a checked source path/digest and
Fenix emitter, generated Java digest, binary name and classfile digest for each
descriptor. The registered reader uses JDK ClassFile and the actual metadata
definition bytes to decode annotations and defaults. Full upstream model
loading remains outside the descriptor product.
[M238.4 evidence](docs/history/milestone-238-4-binary-runtime-descriptors.md)

## M236.4 checked annotation interfaces

The original `Annotation.ceylon`, `Annotated.ceylon`,
`ConstrainedAnnotation.ceylon`, `OptionalAnnotation.ceylon` and
`SequencedAnnotation.ceylon` remain byte-for-byte pinned in the checked
source export. The selected product compiles the full original
`language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/AnnotationBearing.java`
from `060c4faecbcf0f334565832354683b4bb1d31e2c` at SHA-256
`48ba347505fca41d76aee00c86053111ca7b3cece5691ff563fdfe15e369d54b`.
It retains the header and existing Apache-2.0 language license. The
native catalog attributes this one metamodel interface as a whole owner.
Its initializer and two ignored methods come from that exact source.

The checked method's Java carrier uses the JDK Annotation bound found in the
original ImportImpl and AliasDeclarationImpl Java overrides. Its original
Ceylon Annotation bound remains in method metadata. Nullable generic
arguments use their variable carrier and preserve the checked union in
metadata. Sequential arguments remain parameterized in Java. This adds no
annotation flags, wrappers or application operations.
[M236.4 evidence](docs/history/milestone-236-4-checked-annotation-protocols.md)

## M237.5 complete generated primitive Java wrappers

All eight complete source outputs retain their pinned template and
filter hashes. The compile copies use
`javax.annotation.processing.Generated` and omit two unused imports for
Entry and Iterable$impl, whose owners are outside this profile. Active
declarations, annotations and bodies use the original template expansion.
The selected artifact carries each outer owner, with marker, iterable
helper and anonymous iterator.

The unchanged `common/src/org/eclipse/ceylon/common/NonNull.java` from
`060c4faecbcf0f334565832354683b4bb1d31e2c` is staged for these wrappers
at SHA-256 `3a43bd2f2f1a08137aa3776677606e8a8f478c8fc939c7c3bbef70b9b474eab0`
with the original header and Apache-2.0 common license.

Array's source projection retains the corresponding native numeric,
Boolean and Character constructor arms, the String code-point path
and nullable Integer copies. The checked Iterable and Category
projections provide the inherited behavior. The separate BaseIterable
placement preserves existing List and Sequential descriptors.
[M237.5 evidence](docs/history/milestone-237-5-full-primitive-wrapper-iterables.md)

## M236.5a checked comparison source reuse

The selected runtime generates `Comparable`, `Comparison`, `Ordinal`, `Enumerable`, `smallest` and `largest` from their six original files under `language/src/ceylon/language/` at `060c4faecbcf0f334565832354683b4bb1d31e2c`. The authoritative source inventory supplies unchanged bytes and SHA-256 pins. The same source set supplies the three `Comparison.ceylon` case objects and their shorthand refinements. Existing native `Character.java` and `Byte.java` remain unchanged by this increment. The authenticated `checked-ordering.tsv` record accounts for their relevant JVM slots alongside the checked source emissions. This increment imports no new upstream files. [Implementation and verification record](docs/history/milestone-236-5a-checked-ordering.md)

## M236.5b checked numeric source reuse

The selected runtime emits `Summable`, `Multiplicable`, `Invertible`, `Numeric`, `Number`, `Integral`, `Scalable`, `Exponentiable`, `Binary`, `plus` and `times` from the original files under `language/src/ceylon/language/` at `060c4faecbcf0f334565832354683b4bb1d31e2c`. Their verified export bytes and individual source digests are unchanged. The `checked-numeric.tsv` ledger records the selected JVM ownership and relevant calls from the previously imported native Byte class. No upstream files were imported for this increment. [Implementation record](docs/history/milestone-236-5b-checked-numeric-protocols.md)

## M237.6 complete Float in the selected mixed product

The selected mixed build reuses the original native `language/runtime/ceylon/language/Float.java` at `060c4faecbcf0f334565832354683b4bb1d31e2c` and SHA-256 `794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`. It retains the existing Fenix numeric carriers, generic scalar comparison helper and iterator-minimum correction, with a nominal mixed instance-equality entry. The pinned `parseFloat.ceylon`, `formatFloat.ceylon`, `StringBuilder.ceylon`, `Span.ceylon` and Iterable index branch supply the generated helpers. String uses existing verified native excerpts and Util gains the existing Throwable-message method. The mixed descriptor incorporates the historical Nothing factory without replacing selected union behavior. No new upstream file is imported. [Implementation record](docs/history/milestone-237-6-mixed-complete-float.md)

## M236.6 checked type and metamodel protocols

The source-backed descriptor product emits the pinned `Type`, `UnionType`, `IntersectionType`, `Functional`, `Qualified` and `nothingType` units and compiles the whole original native `language/runtime/ceylon/language/meta/typeLiteral_.java` from the verified export. The counterpart already exists among the pinned exports at SHA-256 `9b3dec65a08cee6766ddb8bd62367e65faf84e4b004ce7b3d4b33a880032c81b` and retains its existing Apache-2.0 header and metadata.

The pinned `language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java` at revision `060c4faecbcf0f334565832354683b4bb1d31e2c` and SHA-256 `6cb9cc5352253c148bec9d68cb9d6c8fc3c8708602f5cedb7142dc55c939a432` is imported with its header in `jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/model-support/upstream/`. The descriptor overload, declaration read and applied Nothing branch are selected by enclosing source signature and exact line digests. Its original diagnostic uses an ordinary Java argument exception for unsupported forms. The early null guard precedes graph lookup. The projection restricts the semantic overload to the original branch and obtains its input from the loader-local registered graph.

The same product reuses the original bottom field, identity and hash, null test and semantic constructor from the previously pinned full TypeDescriptor. The constructor takes the installed language Unit from that graph. Existing Class conversion uses its prior resolver, and unions remain a distinct descriptor form. The packaged checked slot, source/class and partial-span ledgers document the exact boundaries. [Implementation record](docs/history/milestone-236-6-checked-type-metamodel-protocols.md)

## M237.7 checked Integer parser

The mixed runtime now emits the entire original `language/src/ceylon/language/parseInteger.ceylon` from revision `060c4faecbcf0f334565832354683b4bb1d31e2c` at SHA-256 `ae696d3a74924724b05274e2006071a5c7234cbdb1f1baff79a830a21e9eb994`. The checked unit supplies its four functions, five values, local specifications, Character cases and both default radix expressions. The mixed boxed Integer retains the three original parse methods and their annotations from the existing pinned `Integer.java` and uses its prior scalar, equality and reified-array surfaces. The mixed String adds the original nullable first code-point getter from its existing pin. The checked Integer parser record binds those excerpts and each checked declaration to its emitted member. No upstream source file was modified or added. [Implementation record](docs/history/milestone-237-7-checked-parse-integer.md)

## M237.8 complete native Integer and checked formatting

The selected mixed Java build compiles the complete pinned `language/runtime/ceylon/language/Integer.java` from revision `060c4faecbcf0f334565832354683b4bb1d31e2c` at SHA-256 `b18ddd9b572b01753899fd9d2728f787424302e1f3af54461592b8fd72b1d796`. It projects Fenix's `NumericValue` interface and three carrier methods, the existing five-argument scalar comparison, checked protocol `getString()` forwarding to native `toString()`, nominal instance equality and the established private-carrier static equality. All other declared native methods and fields are retained. The three original parse forwarders compile unchanged. The five original format forwarders link the checked `formatInteger.ceylon` at SHA-256 `1196734c87e5d25069cc3ebd41b760dbcae5e9e0851cb71f2063a2a937ddacbf`. The checked formatter consumes the original `Iterable.follow` and the selected native String character-stream constructor. The mixed archive binds the source, completed slots, javac-generated members and checked absence boundaries in `mixed-complete-integer.tsv`. No upstream source bytes changed. [Implementation record](docs/history/milestone-237-8-mixed-complete-integer.md)

## M236.7 registered Entry, Tuple and metamodel inputs

The source-backed descriptor product adds the verified Ceylon Entry, Applicable, Variance and TypeArgument declarations from revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The checked print unit supplies its package-local stringify helper. The native Tuple adds the original initializer, flattening, factory and reified rest algorithms from `language/runtime/ceylon/language/Tuple.java` at SHA-256 `3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3`. The right-to-left descriptor fold uses the registered descriptor projection and explicit boxed, null and singleton value descriptors. The complete original modelVarianceToMetaModel, getModelVariance and private collectArguments bodies are selected from the pinned Metamodel.java. Sequenced, Annotation, Annotations and NamedArgument reuse their exact catalogued Java sources. [M236.7 source and linkage evidence](docs/history/milestone-236-7-checked-entry-tuple-metamodel-inputs.md)

## M238.5 registered mixed runtime

The combined descriptor and mixed runtime compiles its selected Java and checked Ceylon families from the existing pinned inputs at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The two independently pinned NonNull inputs have the same bytes and share one compiled owner and the common license. The Java metadata, native Integer and Float, Tuple, typeLiteral, and original selected Metamodel spans retain their recorded provenance. The composed List companion and merged descriptor projection use the existing checked bodies and native resolver. No upstream files were added or modified. [Implementation record](docs/history/milestone-238-5-registered-mixed-source-integration.md)

## M237.9 native InternalMap and checked lookup

The complete `language/runtime/org/eclipse/ceylon/compiler/java/language/InternalMap.java` from revision `060c4faecbcf0f334565832354683b4bb1d31e2c` is retained byte-for-byte at SHA-256 `bd20279d0b7690d5bce05161b8a23d6d90cc0503914da0923f1e8d102315e4c0` with its Apache-2.0 header. The registered mixed builder reads the same pinned source from the caller's explicit export, and standard javac compiles the native owner and its private cursor with the selected originals of Map, Correspondence, Collection and BaseMap. The verified bindings preserve the existing Entry, BaseIterator, metadata and Category companions. The member ledger attributes native clone and its bridges separately from the original checked Map clone fallback. [Implementation record](docs/history/milestone-237-9-checked-internal-map.md)

## M238.6 registered declaration containers

The source-backed registered runtime compiles the whole original
`language/runtime/ceylon/language/meta/modules_.java` from the verified export at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The four raw native inputs in
`jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/native-inputs/`
retain their original Apache-2.0 headers and upstream paths. The export
uses that directory's corresponding files beneath `language/runtime/`.

| Upstream path relative to `language/runtime/` | SHA-256 |
| --- | --- |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/ModuleImpl.java` | `f3f94f761d169121497435f09216f7e78da27fc566aa4a696253f68e43e8c7c6` |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/PackageImpl.java` | `1207d5fe53bb1a751194eaf18c3c021a6531b5cae2c2165b9a6d8b190b619547` |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/ImportImpl.java` | `e6cbfc9b0824c377f8c33097030ca57fa9bab476221e14899f0a828c1be49c34` |
| `org/eclipse/ceylon/compiler/java/runtime/metamodel/ModelError.java` | `ef7849bbc625160e361255ac3163d7e59a9c562e56a98cc2dcee88b6d07dad1a` |

The registered builder compiles original ModelError whole and verifies the
three wrappers' selected declarations with javac's syntax tree before
projection. The wrapper changes use verified boot-module identity, the
graph's descriptor holders and identity cache, and the existing checked
sequence materializer for native reference snapshots. Common's original
`Nullable.java` retains its header and SHA-256
`2d3bd596de9f8a0c66c55a76f0771a6747a2c3dc28391f8379f28199f8b742ac`.
The shared Util owner adds original `sequentialWrapper` and `eq`. The
Metamodel and TypeDescriptor additions use their existing pinned sources.
[Implementation evidence](docs/history/milestone-238-6-registered-declaration-containers.md)

## M238.7 registered type parameter declarations and maps

Five complete native inputs from revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` retain their original bytes,
paths and Apache-2.0 headers. In the explicit runtime export they belong
beneath `language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/`.
Repository copies are under the same package in the JVM library's
`native-inputs` resources.

| Original source | SHA-256 |
| --- | --- |
| `NestableDeclarationImpl.java` | `75d2925ad48618c0828db999b837510ed3c3f27b0ac5d608516ef859cab9de8c` |
| `ClassOrInterfaceDeclarationImpl.java` | `618f4c21b5dcdaca6e898ca2e0e101772a2dee287a6c234d578390fe6b5bd752` |
| `ClassDeclarationImpl.java` | `628ccdf8266b3a8dcfe548486bcbff2a0540ef3fd93413fa1c4552e9f4ced913` |
| `ClassWithInitializerDeclarationImpl.java` | `b96fe8013a4e3d5abcb682e91ca19a23d8dbf3e9a83ae83abef4aaad2648a114` |
| `TypeParameterImpl.java` | `ade67be2bdb4b775fa257f3ea5cec93b212ef4ae311867efd73565b7d48bfa95` |

The source-backed builder verifies the whole inputs and parses the
selected constructor, field and method spans. It keeps the original
packages and compiles the selected wrappers together with the existing
Metamodel. The Metamodel projection uses the already pinned full raw
source for both original native argument map bodies, constructor and
containment queries, class equality and hashing, and parameter traversal.
The adapted paths use the loader-local graph for native ownership and
locking, limit lazy parameter initialization to the admitted recipe, and
represent the declared two-position map item in the existing Tuple
descriptor. [M238.7 implementation](docs/history/milestone-238-7-registered-type-parameter-maps.md)

## M236.11 checked Map items and native argument lists

The existing checked export supplies `Map.ceylon`, `Iterable.ceylon`,
`Sequence.ceylon`, `Empty.ceylon`, `ArraySequence.ceylon` and
`meta/model/Generic.ceylon` at the pinned revision. The two original closed
Generic helper bodies come from the already pinned complete Metamodel.java.
The builder verifies the raw spans before selecting each parsed Generic
overload. The first reuses the same declared Type descriptor as the native
map builder. The second retains the declared two-position Tuple descriptor.
No raw source or license file changes.
[M236.11 implementation](docs/history/milestone-236-11-checked-map-items-and-generic-lists.md)

## M238.8 registered applied interface and Generic

Read the three complete raw native inputs at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` from
`language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/`.

| Native source | SHA-256 |
| --- | --- |
| `decl/InterfaceDeclarationImpl.java` | `615e9f1cdfb843381d47b4efcd688b436fab3c8d4bc46e5dc6dfc72fceac03fd` |
| `meta/ClassOrInterfaceImpl.java` | `69e872063d1b5d6eedb269784fe7911271dc1809c8ae0e7d22c47369527622e9` |
| `meta/InterfaceImpl.java` | `72b1b60484cc1a7822ba3c34895e7378bb621fb1a26ab065ab80a01914950f2a` |

The mixed source builder compiles the complete InterfaceImpl. The
ClassOrInterfaceImpl and InterfaceDeclarationImpl projections retain their
selected original constructor, getters, lazy map initialization, Type
operations, declaration equality, and rendering. The installed graph
provides verified owner lookup, a model lock and the canonical bottom.
Existing pinned Metamodel and Tuple inputs supply the original native
dispatch and Tuple delegation. Checked List supplies structural equality
and hashing on the existing companion.
[M238.8 implementation](docs/history/milestone-238-8-registered-applied-interface.md)

## M238.9 registered applied classes and primary initializers

Import the exact native input bytes at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` under
`language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/`.

| Source | SHA-256 |
| --- | --- |
| `meta/ClassImpl.java` | `9dea872adfe3072a9fe0e03a69b778a4bf75f2f941793a121dd2c7b2bfb8af1c` |
| `ConstructorDispatch.java` | `b45832b2bb316d8d859330e8a23330a5b3e8bae6fcc345427ea544ef597aae4a` |
| `MethodHandleUtil.java` | `0eee2e62beca7fe2210f404a251b319d658a50bc4435533c865b89cf36916abe` |
| `DefaultValueProvider.java` | `c77a398bc3fa9f2df681214bcb6f6c6372d95b31db139510d3e1f1cd0321be37` |

The builder compiles DefaultValueProvider whole. The ClassImpl projection
keeps the original construction, lazy dispatch, Callable and Applicable
forwarders, equality and reification. ConstructorDispatch and
MethodHandleUtil retain the selected initializer filtering, descriptor
binding, Character conversion and invocation on JDK handles. Their
admissions use authenticated, required unary primary initializers.
The existing Metamodel and Util owners gain the original positional
and named validation and the fixed unary invocation branch. The Util
excerpt derives from original lines 1589–1595, 1642–1645 and 1654.
Its SHA-256 is
`9dead0a51cbd0a16d1646f1d0343be8725e9cbcdba6e45d8a800357d71bf71ae`.
The compiler-generated positional argument adapter uses the original
native Tuple factory. It packs listed arguments individually and
accepts the final native Sequential tail only when Ceylon source
spreads it. Class narrowing checks the registered initializer tuple
contravariantly and delegates result subtyping to the model.
[M238.9 implementation](docs/history/milestone-238-9-registered-applied-class.md)

## M236.12 reference-array views and checked Iterable loops

Import `AbstractArrayIterable.java` and `ObjectArrayIterable.java`
whole from `language/runtime/org/eclipse/ceylon/compiler/java/language/`
at upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`. The two
raw SHA-256 digests are
`3aca40c9788affcf0b6711d629f97a733acda4b40954231cb8ab1332929147eb` and
`74999452b7522d4f60af660e72da100cfbdc816d4f30fbad8c2e0740e7b96b15`.
The exact sources and licenses are retained. Their required slots are
six original checked defaults from Iterable.ceylon. The active mixed
product also restores the six native Array and String refinements as
pinned Java spans and restores the original ObjectArrayIterable use in
the two registered module readers. Module lookup retains the explicit
provider graph and cached dependency identity. The wrapper sequence path
uses the existing reference materializer to preserve stored boxes and
the declared type instead of selecting primitive storage.
The mixed nominal descriptor projection recognizes one language type
argument on the exact AbstractArrayIterable owner. The second Java
type parameter describes backing storage and is absent from the
original wrapper's reified descriptor.
[M236.12 implementation](docs/history/milestone-236-12-checked-iterable-loops-and-reference-wrappers.md)

## M238.10 registered open nominal types

Import the four OpenClassOrInterfaceTypeImpl, OpenClassTypeImpl,
OpenInterfaceTypeImpl and OpenTypeVariableImpl Java sources from
`language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/`
at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The
[contract](specs/r4-registered-open-nominal-types.md#checked-exports-and-native-producers)
records individual raw SHA-256 pins. The two refined class and
interface owners compile from the complete raw files. The common
owner retains the original synchronized lazy initialization, direct
substitution, argument maps, typed sequence packing and structural
methods. Its registered adaptations select the existing declaration
cache and check the observed scope before initialization. The
variable owner retains the original parameter lookup and equality,
hash and rendering. Lazy initialization verifies the original
model parameter's graph identity before the name lookup. Its
function-container branch has a scoped refusal.

The selected existing ClassOrInterfaceDeclarationImpl and
TypeParameterImpl restore the original getOpenType and defaulted
parameter branches. The registered Metamodel retains the original
class, interface and parameter dispatch, open Map.Items list
overloads, and declaration-side rendering. The package check uses
the full Ceylon declaration package name to distinguish it from the
model's Java Package import. The closed renderer shares the restored
type argument helper. The existing reference Array materializer
accepts the checked OpenType and open argument-tuple descriptors.
[Implementation and validation](docs/history/milestone-238-10-registered-open-nominal-types.md)

## M236.13 checked Iterable cardinality and native enumeration inputs

The exact upstream ConstantIterable.java, LazyIterable.java and
StringTokens.java are copied from
`language/runtime/org/eclipse/ceylon/compiler/java/language/` at
`060c4faecbcf0f334565832354683b4bb1d31e2c` with their source headers.
The registered writer pins all three raw inputs in the existing
native inventory and records their separately digested staged
adaptations. ConstantIterable and LazyIterable constrain `Absent`
to the published BaseIterable Java bound, and StringTokens gives
that same BaseIterable its actual Null carrier. The body algorithms,
iterator classes and native allocation are retained.

The selected String authorizes both pinned fully supplied split
spans. The generated owner qualifies the native helper and
annotation references. Its two original Singleton fast paths
require accepting the checked String element's actual descriptor
and boxed payload on the existing registered Singleton constructor.
The distinct JVM Ceylon StringTokens body stays deferred.
[Implementation record](docs/history/milestone-236-13-checked-iterable-cardinality.md)

## M236.14 checked Iterable companion and native forwarding

No upstream source files change. From the already pinned Array.java,
String.java and Tuple.java at 060c4faecbcf0f334565832354683b4bb1d31e2c,
the registered product restores all 19 selected native return
statements and three companion constructor calls. The code keeps the
stored Element and actual Null or Nothing descriptor. The selected
companion accessor generics express the compatible Java carrier, and
map, take and skip use the existing published override signatures.
Selected companion-shaped overloads and accessors retain Ignore and
omit the upstream Override where the interface has no such Java slot.

The checked compiler shares one generated body per operation between
the ordinary Iterable default and the new companion. Tuple explicitly
implements its verified Iterable<Element,Nothing> view with the
existing native iterator. The selected Tuple resolves the Java
shorterThan conflict through the existing Sequence default and
provides its actual Nothing absence. The selected Sequence hierarchy
continues to publish its prior Java parent interfaces.
[Implementation record](docs/history/milestone-236-14-checked-iterable-companion-dispatch.md)

## M236.15 checked Correspondence companion and native forwarding

The build keeps the original pinned Correspondence, List, Array and
String files. Selected native Array and String restore their two
boxed index methods, concrete reified accessor and three companion
forwarders from exact original source spans. The accessors pass
the original descriptors and actual receiver. The selected public
List hierarchy is preserved through a package-private generated
receiver above those two formal operations. Accessors and concrete
forwarders omit Override where that internal interface does not
declare the method and retain the original Ignore annotations.

The checked defaults share their receiver-explicit implementations
with the generated companion. The original lazy lookup cursor now
holds the internal receiver face with its original Item and Absent
descriptor behavior. The build retains one cursor implementation.
[Implementation record](docs/history/milestone-236-15-checked-correspondence-companion-dispatch.md)


## M236.16 checked SearchableList fixed-index search

The checked runtime consumes the unchanged upstream
[SearchableList.ceylon](specs/r4-checked-searchable-list-includes-at.md)
from revision 060c4faecbcf0f334565832354683b4bb1d31e2c. The original
Ceylon source remains an authenticated input. The checked default and
companion entry points share the emitted bodies, with separate evidence for
the indexed read, equality, virtual matching and reified null assertion.

The mixed build reuses the existing authenticated Array.java and String.java
inputs. The selected Array projection lacks the original unboxed String field
and JavaString storage discriminator, so their two unreachable arms are
omitted. Array's qualified shorterThan call now uses its direct SearchableList
superinterface, which inherits the same List method. The static native String
fast path uses the already narrowed String receiver for getEmpty in the
original exception branch. Both original constructors, Array's primitive and
Java-boxed storage paths and String's separate code-point and List paths stay
available. The receipt alongside the artifact records the nine raw source
spans and two omissions.


## M236.17 checked SearchableList inclusion ranges

The selected runtime emits firstInclusion, lastInclusion and includes from
the same pinned SearchableList unit used for fixed-index search. Checked
Measure, Sequence.Reverse and Empty source models supply the exact Integer
cursor specialization. Range storage and unrelated range queries remain
outside the registered profile. Checked source references bind both length
operands, the selected direction and the virtual match. Java forwards use
the existing verified Integer successor and neighbour methods.

The selected Array spans retain three explicit and three omitted native
forwarders and their constant-zero suppliers. The selected String spans
retain both arities for boxed and static entries, the constant-zero suppliers,
native code-point offsets, indexOf and lastIndexOf, Util.toInt and the
checked generic companion fallback. The Defaulted annotation is qualified in
the three appended String spans so the already published String iterator
retains identical bytecode and line numbers. All raw inputs remain unchanged.
[Contract](specs/r4-checked-searchable-list-inclusion-ranges.md)

## M237.10 native exceptions and stack traces

The registered source build takes whole `language/runtime/ceylon/language/AssertionError.java`
and `printStackTrace_.java` from pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The original trace source supplies both
Java anonymous classes. The existing checked source pins identify the constructor,
default writer and mapped Throwable contracts. The pinned `Throwable.java` serves as
a mapping reference. JVM throwable values and their cause, suppression and stack
behavior use `java.lang.Throwable`.

The registered adaptation of upstream `Exception.java` retains the published
`Exception(java.lang.String)` overload. That overload calls `RuntimeException(String)`
and preserves nullable Java messages and later cause initialization. The original
boxed constructors retain their own message and cause behavior. The receipt records
raw, staged and classfile digests along with exact invoked provider descriptors.
The generated Anything and Empty descriptor fields and the reference-array
suppression snapshot reuse existing registered owners.
[Contract](specs/r4-complete-native-exceptions-and-stack-traces.md)

## M236.18 checked Iterable predicate streams

The checked `language/src/ceylon/language/Iterable.ceylon` filter, select,
skipWhile and takeWhile bodies use the existing verified source revision.
The registered companion binds their nonvirtual body entries and the
checked select body calls filter on the original receiver and sequence on
its returned stream. Six checked produced classes share the normal
compiler control-flow representation and retain the original capture,
acquisition, branching and return behavior.

The eleven pinned forwarding spans come from the existing original
String, Tuple and Array Java inputs. The existing native Array.filter
span compiles with its original live storage loop and two anonymous
classes. The selected Java spelling for the nullable BaseIterable bound
is applied to the filter return and producer, and its native metadata and
helper names are qualified. All original exports remain byte-identical.
The authenticated ledger identifies the checked spans and emitted slots.
[Contract](specs/r4-checked-iterable-predicate-streams.md)

## M236.19 checked Iterable views

Six whole bodies from the verified `Iterable.ceylon` generate the selected
`first`, `last`, `indexed`, `paired`, `interpose` and `by` slots. The
checked default for `interpose` is emitted separately. The registered
Array, String and Tuple writers select original forwards and their native
refinements from the existing pinned Java export. Array includes the whole
`ArrayIterable` nested class and original `skip`, `take` and `by` bodies.
String uses the whole original character-iterable constructor, with an
erased-compatible Java wildcard to admit the projected Empty carrier.
Tuple obtains last through its original virtual tail route for registered
sequences. The projected fallback for low-level Java `Sequential` inputs
uses their existing size and indexed access contracts. All upstream files
retain their exact hashes.
[Contract](specs/r4-checked-iterable-indexed-paired-interpose-by.md)

## M236.20 checked nested Iterable producers

The original checked Iterable, expand and ChainedIterator sources retain
their pinned bytes. The shared nested cursor binds both checked generator
clauses and the yield. Product uses the existing real Tuple constructor,
and flatMap delegates to the actual virtual map result. Chain and cycled
retain their checked refinements and publish their own captured cursors.
The original Array, String and Tuple sources supply twelve selected
forwarding spans. Array also supplies its original storage membership loop.
The existing Array, String and Tuple Java writers stay authoritative, and
the checked expand and ChainedIterator owners enter the same source build.
[Contract](specs/r4-checked-iterable-nested-producers.md)

## M236.21 checked Iterable accumulators

The pinned Iterable source supplies the full fold, scan and max bodies.
Array, String and Tuple supply eight native instance forwarders. String also
supplies the three original static delegates. The shared checked allocation
records the callable sites, the nonempty scan view and cursor, and all native
spans. Tuple fold and scan retain their original companion targets. The
native Tuple.max tail body remains a separate source dependency.
[Contract](specs/r4-checked-iterable-accumulators.md)


## M236.22 checked Iterable tables

The verified export supplies the complete checked distinct, tabulate and
group bodies in `Iterable.ceylon`, the checked ElementEntry declaration in
that same file, and Map.mapItems, the private lookup and Missing in
`Map.ceylon`. The JVM projection lowers the bucket arrays, checked hash
and equality operations, local functions, conditionals and ordered
sequence construction through the shared checked Summary body machinery.
Group passes the reified constructor callable to summarize and leaves
ElementEntry conversion to the real mapped Map view. The mapped lookup
tests the applied Key before the scoped missing sentinel and distinguishes
a present null from a missing key.

The nine native Array, String and Tuple instance spans and the three static
String spans are copied from the verified native inputs. Array admits the
reified optional ElementEntry buckets and the supported heterogeneous
scalar reference backing needed by grouped sequences. Existing primitive
descriptor choices are preserved. The registered applied-key check uses the
actual reified descriptors and the checked covariant parameters of Singleton,
Entry and the metamodel's Type interface. Canonical Null and Nothing take
part in these descriptor comparisons directly. Exact and covariant
applications can be compared when one of their component declarations
is outside the selected closed metamodel. A direct Type key projects its
actual registered implementation to Type<Target> through the existing
semantic model and checked target descriptor conversion. Unrecognized
implementations cannot enter that projection. Other applied owners retain
the existing semantic model path where it is available.
[Contract](specs/r4-checked-iterable-distinct-group-tabulate.md)


## M236.23 checked partition and sort

The pinned Ceylon sources supply the complete Iterable.partition,
Iterable.sort and Sequence.sort bodies. The shared checked cursor lowering
retains the partition view and next-body lexical bindings. Its constructors
and mutations target the original Array size constructor, setter and prefix
span, and checked ArraySequence. The sort bodies use the same native Array
constructor and the pinned Array.sortInPlace member.

Array.java contributes the original clone, sort and sortInPlace spans at
1624–1627, 1926–1939 and 2423–2473. The projection drops clone's Java
Override annotation because the current List projection has no Array
clone slot. The native list and comparator stay inside that method and
use its existing backing storage. The selected reference backing extends
to String and the admitted nullable Character, Float, Byte and Boolean
descriptors. The existing primitive choices are preserved.

The native partition and sort forwarders retain Array, String and Tuple
receiver identity, including the two String static entries. The original
Tuple Sequence accessor and covariant sort slots route to the separate
checked Sequence companion. The shared Sequence projection coordinates
the JVM defaults without changing the existing Sequence or Iterable parent
signatures.
[Contract](specs/r4-checked-partition-sort-materialization.md)

## M236.24 public indexes and range bodies

The verified Ceylon export supplies the original Range, Measure and Span
declarations, both factories, cursor bodies, and the Iterable, Sequence,
Sequential and Empty indexes and keys refinements. The JVM selection
preserves their checked Enumerable self-bound and uses the installed
virtual Enumerable methods. The public generic range owners are distinct
from the existing primitive-only search cursor. Class metadata and
descriptors retain the sealed Range cases and applied element.

The product copies Array.java 2971–2975, String.java 396–419 and
3246–3249, and Tuple.java 1444–1452 from the existing pinned native
inputs. String's instance keys keeps its runtime Transient annotation.
Its Java Override annotation is omitted because the selected String
class has no physical List keys parent. The String static path preserves
the original Unicode code-point count and distinct Span construction.
The JVM erases the common Range-or-Empty call result to Object and the
checked separate caller uses the common Sequential carrier.
[Contract](specs/r4-checked-public-index-ranges.md)

## M236.25 fixed-arity argument sequences

The registered product binds the original checked apply and native unflatten
declarations from revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.
It compiles the exact whole native `language/runtime/ceylon/language/unflatten_.java`
from the local verified export, including its original anonymous Callable,
and gives the checked apply holder and the shared Util source distinct
allocations. The existing native AbstractCallable and its two reified
descriptor arguments remain in place.

The maintained Util excerpt retains the upstream license and exact file
lines 1–9, 945–965, and 1642–1726. The original file has SHA-256
`f795b90ec1fbc1b5e48b3568d0f64dc7af5d68d6911173ce721add594dab1319`.
The excerpt has SHA-256
`c00397966ad12d500ea43c06a5909a2a0f02b57a9d9c320a367be35db53ce0d4`.
The combined source selects its original List copy and fixed branches,
qualifies dependencies for the isolated input, and checks the runtime
variadic index and optional variadic descriptor before inspecting the
sequence. The archived class initializer profile retains its own pinned
artifact. [Contract](specs/r4-checked-callable-argument-sequences.md)


## M236.26 variadic argument sequences and retained Tuple tails

The registered product restores the full pinned Util.apply dispatch from
lines 1642-1726 in the existing callable excerpt. The new excerpt keeps
the upstream license at lines 1-9, the complete six-argument
sequentialCopy at 1409-1437 and safeSpanFrom at 1735-1749 verbatim.
Its SHA-256 is
`9c8ae74f98947cd7631b7ee35029df427b9f030e528bb431a0fad855e699a2ec`.
The larger fixed branch uses the already selected three-argument List
copy with an explicit empty prefix. The other branches retain the
original argument reads and overload selection. The whole native
unflatten source remains exact.

Tuple.java supplies span and its empty helper at 396-464, spanFrom at
478-489, and the Sequence companion forwarder at 1454-1457. The
projection qualifies the existing Java and metadata dependencies,
preserves the erased Sequential slot and uses the actual externally
supplied tail descriptor when folding retained tuples. It reads the
constructor's reified Element directly when creating a slice.
The checked public Sequence default and the established SequenceSpans
adapter share the span body and preserve existing virtual specializations.
Empty and Singleton follow their original checked identity branches.
For the native ObjectArrayIterable copy and heterogeneous Sequence
slices the registered Array owner retains actual boxed references with
the caller's reified descriptor. Established descriptors preserve
their physical array components. Heterogeneous snapshots use Object
reference storage within the new route.
[Contract](specs/r4-checked-variadic-argument-sequences.md)

## M24 native Boolean and checked ParseException publication

The standalone archive compiles the original Boolean.java, true_.java and
false_.java from language/runtime/ceylon/language at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. It also compiles the exact
ReifiedType interface and metadata annotations from the upstream model sources.
The archive's library-sources.tsv records the pins. The original Ceylon
Boolean and ParseException files are unchanged. The compiler emits the checked
ParseException constructor and invokes the existing bounded native Exception
adapter for its checked description argument. That adapter supplies the Java
exception superclass and constructor boundary. Its repository source digest
is recorded separately from the original Ceylon Exception and ParseException
pins.

The repository-local TypeDescriptor projection has SHA-256
`12cd5124eb49e8c087cf52bc17c61ed81814c7fcfa1a23b02fb430aa4e1573e3`.
It preserves closed nominal owners, ordered type arguments, supported arity and
classloader identity for the native Boolean cases. Union and intersection
descriptors, subtype queries, arrays and metamodel conversion remain outside
this projection. The original Iterable map and membership bodies are compiled
from unchanged Ceylon sources and retain their original source locations.

## M24 native base cursors and closed descriptor unions

The checked `ceylon/language/impl/bases.ceylon` supplies the generic
BaseIterator parent for the unchanged runtime Java sources
`org/eclipse/ceylon/compiler/java/language/AbstractIterator.java` and
`org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.java`
in the source archive.
The archive provenance lists the actual paths and source SHA-256 pins
from upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.

The repository-local TypeDescriptor projection now has SHA-256
`9356201749f5b34717d726b4a5a04dd7647a15294ae464370703f9f316ebe89f`.
It preserves closed finite unions, including flattened member equality
and Nothing, and retains ordered nominal type arguments and class
identity. Logical type arity is used only for runtime-owned types from
the same defining loader and known archive location. Foreign types use
their ordinary JVM type arity. Intersections, subtype queries, arrays
and metamodel conversion remain outside this projection.

## M24 native Array predicate bodies

The compiler uses checked Array predicate declarations to select full
instance method bodies from the already imported native
`language/runtime/ceylon/language/Array.java`. It authenticates
SHA-256 `bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`
at upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The
emitter retains the native statement text and source positions and
binds size, checked indexed storage and callback adaptation to the
private object-array representation. This slice leaves public Array
publication and the original primitive storage owners pending.

## M24 native Array slice bodies

The slice reader selects full native method bodies from the same
authenticated Array.java resource. It preserves native source text and
line mappings while binding constructor, storage and Java dependencies
to the application's physical owners. The existing bounded
org.eclipse.ceylon.compiler.java.Util adaptation is staged only when
the authenticated input has no Util owner. Its source SHA-256 is
`6c2ca25d55872a9026894ddcb57476f877210edf5fc00d69fc435fb8cd70b502`.
The application native-origin receipt records the selected source.
An authenticated upstream archive supplies its own Util.

ArraySequence.ceylon and Sequence.ceylon remain byte-identical to their
pinned sources. The compiler runs their original checked slices and
selected position dependencies. Array.java is unchanged from the
predicate slice. This checkpoint does not publish a public Array owner.

## M24 native Array ordering

The existing authenticated Array.java resource is unchanged. The
private native binding retains the original sortInPlace, sort, clone
and array copy bodies and maps them to their original source lines.
The checked Object[] storage chooses the applicable branch of the
original storage writer. The active checked callable slot supplies the
two operands and result, and the original Comparison cases retain
their owner identity. Comparison.ceylon and ArraySequence.ceylon are
unchanged. Explicit upstream linkage proves the numeric comparator and
case descriptors against the existing pinned archive.

## M24 indexed List and Array native copies

The existing authenticated Array.java is unchanged. The native
constructor binds the original createArrayFromList and
createArrayFromArray dependencies and retains their object storage
branch with the JDK Object[] descriptor. The source map retains
actual checked size, acquisition and copy statements. The old
adapted Util owner is staged only when its matching native check
is needed and the authenticated runtime did not supply it.

List.ceylon, Sequence.ceylon, ArraySequence.ceylon and Empty.ceylon
are unchanged. Their actual checked refinements, iterator bodies,
and eager projection are compiled against the private array and
indexed List carriers. The public Ceylon declarations stay intact.

## M24 checked sequence Reverse and endpoint reads

The original Sequence.ceylon Reverse and ArraySequence.ceylon
endpoint implementations remain unchanged. The checked enclosing
reference is captured by the same construction machinery used by
ordinary source member classes. The exact native Array.java endpoint
bodies bind physical object-array storage and map to their original
source lines. Existing byte pins and public declarations remain intact.

## M24 Subsequence and trimming source ownership

The pinned Sequence.ceylon, Sequential.ceylon, List.ceylon,
Iterable.ceylon and Integer.ceylon sources remain unchanged.
The checked implementation selects Sequence.Subsequence, Iterable
cursor views, the original Sequential and List trim bodies, and
the original primitive Integer static bodies when demanded. The
private List and sequence representations reuse the authenticated
native Array copy and indexing dependencies. No new runtime source
or legacy loader was introduced.

## M24 mixed Range and Sequence projection source ownership

The pinned Range, Span, Measure, Sequence, Sequential, List, Empty
and ArraySequence sources remain unchanged. The bounded virtual
projection executes the checked original bodies, including the
Sequence collector's local List, its original cursor, and the same
authenticated native Array copy. No new runtime source or archive
owner was introduced.

Task 10 descriptor adaptation:

| Original path / group | Legacy revision | Adaptation |
| --- | --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/loader/CeylonModelLoader.java` (`isFunctionalInterface`, `isFunctionalInterfaceType`, `getFunctionalInterfaceType`) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Restore the legacy descriptor queries through stock javac public Elements/Types in JavaFunctionalInterfaces and ClassFileModelInputs; detach substituted descriptor types for the original coercion and Callable code. |

## M24 checked join and split source ownership

Sequence.ceylon, Sequential.ceylon, Empty.ceylon, List.ceylon,
Tuple.ceylon and the verified ChainedIterator source remain unchanged.
The checked Statement and declaration worklist selects the actual
composition defaults, original JoinedSequence and source overrides,
including their original super fallback. The two result positions use
the existing checked private Tuple representation. No new runtime
binary owner or language source was introduced.

## Task 13 declaration metadata and Task 14 language tests

| Original path / group | Legacy revision | Adaptation |
| --- | --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/CallableBuilder.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Fenix: in language bootstrap only, carry anonymous function declaration annotations on a named local Java class; forward the original AbstractCallable constructor arguments at their original evaluation site. Ordinary compilation retains its established anonymous-class paths for LocalDeclarations. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/AbstractTransformer.java` (`makeAtModule`) | same | Fenix: omit checker-only classpath/undeclared java.base inputs from published metadata, retain explicit descriptor import order and bootstrap common/model support dependencies. |
| `language/test` (173 files), `language/test-java` (3), `language/test-jvm` (7), `language/test-resource` (2) → `jvm/src/test/resources/language-suite` | same | Exact byte copies, checked by `language-suite-sources.tsv`. New runner uses explicit local JAR inputs and runtime module registration; packages the actual fixture source mapping and resources. The five-class original Java suite runs unchanged (19 tests); WrappingTest needs the absent legacy compiler.wrapping implementation and is excluded explicitly. No original Ceylon/Java test source changed. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ThrowVisitor.java` | same | Fenix: start constructor-block throw-flow analysis with bare returns allowed while retaining its throw-only result and leave definite-return validation to the frontend instead of misusing the throw/return bitmask. |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ExpressionTransformer.java` (`transformQualifiedMemberPrimary`) | same | Fenix: project a member receiver from a known checked intersection component when invariant supertype merging has no principal type argument; preserve the Ceylon model without inventing UnknownType payloads. |
| `model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java` | same | Fenix: reuse checked source-package units for metadata type abbreviations in the mixed source/binary language graph; expose the original binary return-boxing routine to the detached loader adapter. |

## Task 16 artifact identities and visibility

| Original path / group | Legacy revision | Adaptation |
| --- | --- | --- |
| `model/src/org/eclipse/ceylon/model/typechecker/util/ModuleManager.java` → compiler and runtime model | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Compiler registers identities read from explicit artifacts as aliases of one module; remove coordinate-to-dotted-name similarity guessing in both models. |
| `model/src/org/eclipse/ceylon/model/loader/AbstractModelLoader.java` → compiler and runtime model | same | Remove Maven-only flat-classpath and auto/full-export hooks and namespace inference; traverse only actual dependency edges, honoring exports after the directly imported module. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/analyzer/ModuleVisitor.java` | same | Accept unprefixed coordinates without deprecation; treat the legacy `maven:` namespace as a compatibility spelling. |

| `compiler-java/.../codegen/CeylonTransformer.java`, `common/.../ModuleUtil.java`, `language/runtime/.../metamodel/decl/ImportImpl.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Approved Task 15 follow-up: injective Java-legal import annotation fields shared by compiler and source-built runtime, with historical binary lookup fallback. |

| `language/runtime/ceylon/language/Float.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Approved intentional upstream bug fix: general-Iterable minimum accumulates with Math.min, including negative zero. Original Ceylon sources/API preserved. |

| `compiler-java/src/org/eclipse/ceylon/compiler/java/tools/{MavenPomUtil,Java9Util}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Task 17: port pom/coordinate and Java module mapping to deterministic in-memory metadata and stock javac module-info source; retain group-only full-name artifactIds, include language/optional dependencies and qualified reflection opens. |
| `model/src/org/eclipse/ceylon/model/loader/**`, `common/src/org/eclipse/ceylon/common/{BooleanUtil,JVMModuleUtil,Nullable}.java` (existing compiler-side imports) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Move all compiler loader/mirror/model sources and common helpers from jvm to model without changing packages/headers, removing project split packages. Both binary loader variants now preserve group/artifact metadata. |

| `common/src/org/eclipse/ceylon/common/ModuleUtil.java` (`getMavenCoordinates`) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Add the original default-coordinate helper to the compiler's reduced common source set for Task 17 pom generation. |

## Runtime discovery and SDK test support (Task 18)

| Original path / group | Revision | Adaptation |
| --- | --- | --- |
| `java-main/src/org/eclipse/ceylon/compiler/java/runtime/Main.java` (`ClassPath`, `setup`, `registerInMetamodel`) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Local graph/inventory and language-first registration adapted to `RuntimeModuleGraph` and `Metamodel.registerModuleGraph`; boot descriptors/classpath metadata replace repository/JBoss loading. Artifact identity/pom parsing is shared with the compiler. |
| `compiler-java/.../tools/{JarOutputRepositoryManager,MetaInfServices}.java` (service publication) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Preserve checked module service declarations, provider-name conversion and UTF-8 service files in complete-batch output; merge aggregate service entries and emit JPMS uses/provides. Runtime ModuleImpl declares its dynamic JPMS service use/read. |
| `compiler-java/.../codegen/Naming.java` (local function instances) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Use existing Java keyword quoting for both synthetic local function instance declarations and wrapper-instance receivers; class/method metadata spellings stay unchanged. |
| `ceylon-sdk/source/ceylon/test/**` (55 Ceylon files) | `e19b70e4d747426d7c657440f657937fc362dc73` | Copied under SDK source fixtures. Only module.ceylon and Runner.ceylon adapted: omit obsolete JBoss/runtime dependencies and use the registered local graph for tested-module lookup. Original package/license headers retained. |
| `ceylon-sdk/test-source/test/ceylon/collection/**` (18 Ceylon files) | `e19b70e4d747426d7c657440f657937fc362dc73` | Byte-identical fixtures under `sdk-tests`; separate Fenix-owned entry calls createTestRunner on the original test module. |
| `language/runtime/.../runtime/model/RuntimeModuleManager.java` (artifact imports) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Link JPMS full-build JDK dependency versions to the running JDK's existing numeric feature-version models, including explicit/static graph registration. |

## Command framework (Task 19)

| Original path / group | Revision | Adaptation |
| --- | --- | --- |
| `cli/src/org/eclipse/ceylon/common/tool/**`, `cli/src/org/eclipse/ceylon/common/tools/{CeylonTool,CeylonToolLoader,CommandLine,Usage}.java`, `cli/src/org/eclipse/ceylon/common/tools/help/**`, resources/services | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Port annotation models, parsers, binding, subtools, help documentation/visitors and usage diagnostics. Remove CMR/JBoss module loading, repository-based `.plugin` tools, implicit PATH discovery and distribution downloading; use explicit classpath services. Retain Apache headers/packages. `CeylonDocToolTool` is not exposed/imported. |
| `cli/test/src/org/eclipse/ceylon/common/tool/**`, example service resource | same | Retain historical parser/binding/subtool/help-model assertions under JUnit Vintage; omit the old suite aggregator. |
| `cli/bin/{ceylon,ceylon.bat}` | same | Retain local-home/Java selection and argument forwarding; replace downloading bootstrap with direct classpath main, remove registry lookup and delayed expansion on Windows. |
| `tool-provider/src/org/eclipse/ceylon/compiler/java/runtime/tools/{CeylonToolProvider,Compiler,CompilerOptions,CompilationListener,Backend}.java` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Retain public compiler/listener contract and bean source/file/module/encoding settings. Replace repository/configuration inheritance with explicit classpath/module-path, local output and runtime directory settings; JVM implementation uses Fenix. Unsupported backends report errors; repository runners are omitted. |
| `dist/samples/{helloworld,interop-java,with-module,no-module}/source/**` | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Copy all 12 Ceylon/Java source files unchanged under examples/samples. Replace obsolete Ant build instructions with installed-command examples; omit repository-based plugin sample and Ant build files. |
| `compiler-java/src/org/eclipse/ceylon/ceylondoc/**` (15 legacy Java files and 14 assets) | `060c4faecbcf0f334565832354683b4bb1d31e2c` | Retain HTML API rendering, annotation Markdown, source pages, links, search and resources; replace repository/typechecker setup with explicit Fenix source/binary models and local output, including the default module; adapt phased-unit access through the new `DocUnit` adapter; route constructor-parameter links to their class pages, handle local file URIs/encoded spaces, and omit network link probing. GPLv2 with Classpath Exception headers/packages retained. |
| `tools/src/org/eclipse/ceylon/tools/fatjar/CeylonFatJarTool.java` | same | Port runnable manifest and archive entry merging under the original package/header. Replace CMR graph loading with explicit local artifact metadata and shipped runtime, reject duplicate identities/missing dependencies, merge file/JPMS service providers, strip signatures and JPMS descriptors, publish only after successful assembly. An archive-local snapshot of Task 18's discovery graph replaces the legacy static metamodel index and preserves Java/Ceylon identities, aliases and inventories through merging. |
| `tools/src/org/eclipse/ceylon/tools/new_/**`, `typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/ParseUtil.java` | same | Port all eight scaffolding classes/resources and keyword quoting. Omit obsolete Ant/Eclipse project generation and unused rest-option plumbing; use existing Fenix name validation, preflight collisions and avoid overwriting source files. Retain prompting, variable substitution and four subtools. |
| `dist/templates/{hello-world,java-interop,module,simple}/source/**` | same | Copy all 12 legacy source templates. Nine unchanged; update Java interop's SDK version to the installed version placeholder and remove obsolete Ant instructions from the two empty run templates. Ship sources under distribution `templates/`; Ant/Eclipse templates omitted. |
| `tools/src/org/eclipse/ceylon/tools/bashcompletion/CeylonBashCompletionTool.java`, `dist/contrib/scripts/ceylon-completion.bash` | same | Port framework-driven tool/option/File/enum suggestions; handle empty/unknown input and nested filename prefixes. Ship the Bash adapter under contrib, preserving array arguments and spaces. POSIX shell execution remains unverified. |
| `tools/src/org/eclipse/ceylon/tools/version/**` | same | Port version display, dependent reporting, confirmation modes, token-preserving rewrites and atomic per-descriptor replacement. Replace repository-aware frontend discovery with public local descriptor scans; update project imports by Ceylon name or Maven coordinates; validate all descriptors before writing, retain trailing comments/encoding and reject unsafe literals. Omit obsolete distribution-module update list. |
