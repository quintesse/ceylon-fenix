# Complete JVM language-library reuse: investigation and proposed direction

Status: **investigation completed; architecture and implementation proposals require approval**.
2026-10-31. No production implementation, commits, delegation or milestone reopening.
Read with the [brief](language-library-reuse-investigation.md),
[experiment record](experiments/language-library-reuse/README.md), and
[replacement M8 proposal](008-reference-objects.md). The original
[String-predicate proposal](008-text-predicates.md) remains parked and intact.

## Recommendation and confidence

**User-confirmed preservation priority (2026-10-31):** retain as much original
`ceylon.language` code as possible. Its Ceylon-facing public API and observable contract must
remain unchanged unless an exceptionally strong, concrete reason is presented
and the user explicitly confirms the change **before implementation**. Preserve
the original `.ceylon` files byte-for-byte wherever possible. Native implementation
changes have more flexibility, but should be minimal, necessary and documented.
Prefer developing compiler capabilities over adapting library bodies to a smaller
compiler. Running the original implementations is itself an important demonstration
that the compiler work succeeds. Temporary executable subsets do not redefine the
final library API or authorize permanent omissions.

The API preservation rule applies **only to `ceylon.language`**, not compiler APIs;
public compiler interfaces may be redesigned freely. **Aim for 100% Ceylon language
and library source compatibility. Binary compatibility is not a goal.** References
below to legacy ABI reuse are an engineering recommendation for minimizing native
source changes, not a requirement to preserve old binary layouts or calling
conventions. Reassess them against source fidelity and maintenance cost. A matched
compiler/runtime contract is necessary; backward binary compatibility is not.

Pursue **complete source reuse in coherent stages**, reusing the legacy library's
JVM calling convention where it reduces implementation-source changes. Retain the existing unboxed
scalar carriers where valid. Build new Fenix lowering with standard Java source
and JDK JavaCompiler; do not import the old backend/fork to get a library build.
Prioritize object construction, interfaces and properties next, then generic
representation, closures/control flow and library bootstrap. Text intrinsics
should cease to be the organizing principle for the roadmap.

Wholesale reuse is a credible engineering direction under the current contract,
**not a demonstrated complete build**. The maintained source, declarations and
reference ABI exist. Standard javac compiled a substantial genuine model/support
closure. The dominant failure in the library Java build is absent classes that
must be generated from Ceylon, not a need for Ant or a compiler fork. However,
those classes contain substantial executable language features and form cycles
with handwritten Java. Full JDK 25 runtime behavior, native-JVM body checking,
metadata fidelity and metamodel initialization remain unproved. Confidence:
high in the dependency diagnosis; medium in the proposed architecture; low in
effort estimates until the first complete mixed-source cycle compiles.

Do **not** approve a purported drop-in runtime import on these results. Approve
the direction and the bounded M8 prerequisite separately. The proposed target
has no permanent historical binary or compiler-fork dependency. A bootstrap seed
is an explicit fallback decision, not a hidden prerequisite of this plan.

## 1. Baseline, exact target and source inventory

Verified Fenix HEAD `eead4df16886933145a3a30ea751d3a5eaef7850`, legacy HEAD
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Initial working changes were PLAN plus
the untracked 008 proposal, its six probe files and the investigation brief.
They were preserved. M1–7 closure and their historic 200-test/acceptance evidence
remain authoritative; no root clean or production regression rerun occurred.

For source anchors below, **L** means the pinned legacy checkout, and **F** means
Fenix. A symbol alongside a path is the anchor when a line range is omitted.
All source inspection was read-only. Experiments used git-object snapshots under
Fenix `build/`, including licenses, rather than legacy build outputs.

The complete target is the JVM implementation of `ceylon.language`, versioned
source identity `1.3.4-SNAPSHOT`, with all five public packages and the private
implementation package needed to make them work. It includes numeric/basic
types, text, arrays, tuples, collections, iteration, functions, exceptions,
annotations, process/environment/contextual facilities, serialization and the
entire language metamodel. SDK modules, JS execution, IDE launcher, Ceylon CLI,
repository acquisition and distribution packaging are outside the target.
Java wrappers/helpers needed by the library or its emitted ABI remain in scope
even when their packages begin `org.eclipse.ceylon.compiler.java`.

### Checked-in inputs at the pinned revision

| Group | Count | Maintained input and output role |
| --- | ---: | --- |
| `language/src/ceylon/language` | 126 non-descriptor Ceylon files | Core declarations and real bodies; some native headers and JVM/JS branches |
| `.../meta` | 7 | Functions delegating to JVM metamodel and related declarations |
| `.../meta/declaration` | 32 | Declaration/reflection API |
| `.../meta/model` | 35 | Applied model API |
| `.../serialization` | 17 | Public serialization API and JVM implementations |
| `.../impl` | 6 | Private bases, rethrow/reach helpers; necessary implementation closure |
| Module/package descriptors | 7 | Six package flags, one module identity/native JDK import |
| `language/runtime` | 163 Java files | 27 native language implementations; 67 helpers; 52 metamodel; 4 descriptor/loader; 2 serialization; 10 wrappers; 1 IDE launcher |
| `language/template` | 1 | `PrimitiveArray.java`, generator input for eight of those 67 helpers |
| `model/.../compiler/java/metadata` | 64 Java files | Real annotations/enums; compiler emission and runtime/binary readers |
| Remaining model | 148 Java + 6 resources | 66 semantic model, 71 binary loader, 11 integration; six JDK package lists |
| common | 39 Java + 2 properties | Utility/version/logging/platform code; entire group is a probe superset |
| old classfile reader | 61 Java | Relocated OpenJDK-derived reader, investigated but proposed for replacement |

The inventory has **726 entries in 21 groups**, including build/license/reference
files. It is an acquisition envelope, **not a recommendation to import 726 files**.
The actual Java closure trial was 475 files: 163 runtime + 312 model/common/reader.
The independently executable foundation was 78 legacy sources: 64 metadata and
14 `Getter*`/`VariableBox*` helpers. FoundationProbe is one additional new source.

[inventory.json](experiments/language-library-reuse/inventory.json) records each
path, SHA-256, byte/line size, owner, package, language, lexical native/generated
hint, source license, role and generator input, plus group build inputs and
runtime roles. Native hints are explicitly lexical; the authoritative JVM
selection is the build's **25 excluded Ceylon files** and included Java replacements,
recorded separately. Some files contain several declarations; file counts are
not class or API counts. In particular `annotations.ceylon` and `impl/bases.ceylon`
generate many classes. Eight checked-in array wrappers are generated, not eight
independently maintained implementations.

### Licensing and provenance boundaries

Language and model sources examined, and 38 of 39 common Java files, carry
Apache-2.0 headers and their component licenses. The common ModuleDescriptorReader
proxy lacks a per-file header; inventory flags it for component-provenance review
rather than assigning an invented SPDX notice. Preserve existing headers and component LICENSE material,
original packages and attribution. The snapshot includes the upstream NOTICE
for attribution review; this is not a declaration that every distribution notice
applies to every eventual JAR. The new foundation JARs include license/notice
files. Extracted String methods keep the original header and identify the
changed class/extracted method set.

`langtools-classfile/ClassFile.java` has Oracle GPLv2 plus Classpath Exception
text, and `compiler-java/.../codegen/ClassTransformer.java` has Red Hat GPLv2
plus Classpath Exception text. Their presence in a repository with Apache runtime
sources does not change that provenance. No backend or fork implementation is
proposed for import. Any later algorithm copying must be reviewed and recorded
per file, not described as an Apache-only runtime extraction. The compilation
experiment included the reader only as a diagnostic control; replace its
`ClassFileUtil` boundary with the public JDK Class-File API for the target.

## 2. Dependency graph and what the cycles mean

Two graphs are supplied, with deliberately different evidence strength:

* [semantic-graph.json](experiments/language-library-reuse/semantic-graph.json):
  executed, real Fenix analyzer references across **223 source files**, **5,281
  source/target/symbol edges**, **1,600 unique directed file edges**, **67 SCCs**.
  The four nonsingleton SCC sizes are **150, 4, 3, 3**. Edges cover member/type
  expression and simple-type references, including annotation/type dependencies.
  This is backend-neutral semantic dependency data, not complete JVM emission
  reachability and not a minimal runtime slice. Native branch incompleteness is
  particularly important: zero ANY-mode errors does not prove JVM bodies checked.
* [build-graph.json](experiments/language-library-reuse/build-graph.json): **18
  architectural groups and 29 curated, source-anchored edges**, **10 SCCs**. A
  nine-group SCC connects native Java, generated core/impl/meta/serialization,
  helpers, descriptors, metamodel and runtime loader. Grouping intentionally
  overapproximates class-level closure. Every edge names a concrete use; it is
  not an import-count claim that every file in a group is indispensable.

Representative actual cycles:

1. `String.java.startsWith(List<?>)` falls through to
   `$ceylon$language$List$impl().startsWith(...)`; `List.ceylon` contains that real
   algorithm. Java `StringIterator` extends generated `impl.BaseIterator`, while
   `bases.ceylon` satisfies `Iterator<Element>` and the core interfaces use the
   native scalar classes. Copying String plus a marker List interface would lose
   both implementation and the language protocol.
2. `String.$TypeDescriptor$` calls `TypeDescriptor.klass(String.class)`.
   `TypeDescriptor.Class.toType` calls into `Metamodel`; Metamodel static fields
   reference generated `meta.model.Type`, `Anything` and declaration `Variance`.
   Its static initializer calls `resetModuleManager`, which constructs and prepares
   `RuntimeModuleManager/RuntimeModelLoader`. Reification has a model-loader path
   even when an application never explicitly writes a metamodel literal. This
   does **not** imply every `klass(...)` construction immediately initializes all
   of Metamodel; that timing must be tested by actual call path.
3. `Util.rethrow(Throwable)` calls generated `impl.rethrow_.rethrow(t)`;
   `AbstractCallable` uses generated `Sequential`/`empty_`, and Java `String`
   builds callables/iterables. Default implementations, closure ABI and runtime
   code are mutually dependent, not separate independently compilable libraries.
4. `serialization.PartialImpl.java` implements generated serialization interfaces;
   serialization's Ceylon JVM bodies use native/Java collections and helpers.
   Dropping serialization would drop a public package, not just a test tool.

Unresolved-symbol evidence is also machine-readable in each run's `failures.json`:
String alone produced **749 diagnostic errors / 50 distinct symbol labels**;
the full Java trial **5,932 / 168**. These are javac diagnostic labels, not unique
qualified missing declarations or 5,932 independent defects. The unresolved
generated types cause override, erasure and wrong-type-argument cascades (for
example missing Ceylon Iterable leaves java.lang.Iterable visible). Do not treat
those secondary messages as established JDK ABI incompatibilities.

## 3. Legacy build and independent bootstrap route

L `language/build.xml`, targets `generate.sources.java` and `ceylon.language.java`,
is the source-selection authority. It expands one template into eight primitive
array wrappers, then invokes the **mixed Java/Ceylon compiler** over language/src
and runtime with `-Xbootstrapceylon`, `target=7`, old system-repository/output
paths and 25 native source exclusions. That is not "javac first, then Ceylon".
The 230 Ceylon inputs minus 25 exclusions leave 205 selected files including
seven descriptors (198 non-descriptor files). Native implementations within the
remaining files still require backend selection.

L `language/language.gradle` invokes an Ant bridge and waits for compiler/support
publication; it does not supply an independent modern library build. Metadata
annotations physically live in model, and compiler startup/model loading treats
source native declarations specially during bootstrap. Generated JVM output
includes interfaces and `$impl` helpers, top-level `name_` holders, annotation
classes, object holders, descriptor fields and module/package metadata. Ordinary
JAR packaging can contain these; `.car` is an integration convention, not a
requirement of those bytecodes.

All eight template regenerations matched checked-in wrapper text after newline
normalization. Their template still imports `javax.annotation.Generated`, absent
from this JDK's standard inputs. A disposable one-line template adaptation to
`javax.annotation.processing.Generated` removed all 16 related diagnostics, leaving
5,916 errors / 167 distinct symbol labels. This is a mechanical generation fix,
not a working runtime build. The replacement annotation has SOURCE retention
([JDK 25 documentation](https://docs.oracle.com/en/java/javase/25/docs/api/java.compiler/javax/annotation/processing/Generated.html));
it need not become an application runtime dependency.

### Proposed bootstrap, with no seed on the critical path

```mermaid
flowchart TD
  S[Pinned Ceylon declarations and bodies] --> F[Fresh Fenix semantic models]
  J[Explicit JDK symbols for JVM native bodies] --> F
  F --> E[Fenix library-mode lowering: complete generated Java bodies]
  T[PrimitiveArray template and controlled filter data] --> G[Generated Java wrappers]
  H[Maintained native Java and adapted runtime seams] --> C[One standard javac compilation per complete cycle]
  E --> C
  G --> C
  A[Metadata and independent Java foundation] --> C
  C --> R[Ordinary runtime JAR plus ABI and source fingerprint manifest]
  R --> V[Separate JVM behavior and reflection acceptance]
```

Semantic models come from source, so emitting Java **does not need a precompiled
language JAR**. Generate all bodies belonging to a mixed cycle before invoking
javac on its full Java input set. Standard javac can mutually resolve source
classes in that set. No empty implementation classes, semantic stubs or stale
generated artifacts are needed. The missing capability is Fenix lowering of the
required bodies, not a logical necessity for a historical runtime binary.

| Bootstrap option | What it buys | Cost / decision |
| --- | --- | --- |
| Java foundation first | Already demonstrated 78-source helper/metadata closure, and separately 312-source model/common/reader control | Does not build String, Callable or core protocols; cannot by itself break the main cycle |
| **Source-driven mixed build (recommended)** | Preserves real bodies; library Java becomes an ordinary javac input set; no seed/fork at any target build stage | Requires the source backend and trusted native-JVM semantic boundary before the big cycle closes; no claim that M8 immediately delivers a language JAR |
| Generated portable Java source seed | Could run the cycle earlier while Fenix gains features | Needs exact revision, license, generation toolchain, deterministic transformation and regeneration proof. Checked-in legacy `.src` expectations contain fork-only `let` trees and leading-dot names, so they are not a ready javac seed |
| Historical binary seed | Quick behavioral control or temporary linking experiment | Exact revision/ABI may differ; no independent source rebuild. Permanent dependence violates the contract. Not used in this investigation and not recommended as an unapproved shortcut |

A source seed, if later requested, must be an explicitly approved temporary
artifact: hash every input/output; retain licenses; document the old generation
environment; compare signatures and behavior; regenerate with Fenix; remove the
old generator before declaring independence. Merely converting `.car` to `.jar`
does not satisfy that gate. If a bootstrap task cannot be made fork-free,
approval is needed to change that *temporary* contract or to choose the slower
source-driven route; no contract was weakened here.

Useful Fenix application milestones can precede the big mixed build. They need
only their admitted source representations, not all runtime interfaces. Conversely,
the exact earliest complete native-library class closure is **not yet established**:
the graphs and failed builds rule out a simple String-only closure, but do not
prove every language feature must precede every useful slice. Require a measured
closed class set before advertising an early runtime slice.

## 4. Compiler/library contract and Fenix gaps

Legend: **S** observable language semantics; **A** library ABI; **O** optional
optimization; **I** legacy integration choice. Checked-in `.src` files below are
legacy compiler output expectations, inspected rather than executed. Their
non-Java tree-printing syntax must not be fed directly to standard javac.

| Contract and actual anchor | Runtime target / generated-call shape | Fenix gap and classification |
| --- | --- | --- |
| L `Integer.java`, `Boolean.java`, `String.java`; codegen `AbstractTransformer` boxing paths | long / boolean / java.lang.String in unboxed positions; `Integer.instance(long)`, `Boolean.instance(boolean)` (true_/false_), `String.instance(java.lang.String)` at boxed boundaries; String.instance(null) returns null | Existing carriers align. Object/generic/nullable scalar boundaries need actual Ceylon wrappers, not Java Long/Boolean. S+A |
| L String `equals`, `contains`, `startsWith`, `endsWith` (170, 1195–1260) | Boxed equality tests Ceylon String; static `contains(java.lang.String,Object)` recognizes **boxed** String or Character; static startsWith takes `List<?>`, boxes receiver for general-list path | Fenix's java.lang.String equality is correct for its bounded scalar surface, but passing raw Java String as Object to legacy contains returns false. Need explicit identity-bound boxing; the old four-predicate specialization is not the general ABI. S+A; direct JDK fast path O |
| L `Anything.ceylon`, `Object.ceylon`, `Basic.ceylon`, `Null.ceylon`, `Nothing.ceylon`; Util `isBasic/isIdentifiable` | Runtime reference erasure often java.lang.Object; null is JVM null; Nothing has special descriptor/model treatment, not an allocatable missing class; Basic/Identifiable classification uses metadata flags | Add reference type/representation algebra and narrowing; do not equate all nonnull Java objects with Ceylon Basic semantics or invent Nothing instances. S+A |
| L String implements SearchableList and calls `$ceylon$language$List$impl`; `Resource$impl` field in FileResource | Constructors, getter `getName`/setter `setName`, interface declaration plus `$impl` body/forwarders, refinements/bridges | No executable source classes/interfaces/properties today. Next prerequisite; Java default methods alone would not satisfy handwritten helper calls. S+A |
| L `ToplevelMethodWithDefaultedParams.src`; process JVM object; `functions.ceylon` | Top-level `f_ .f(...)`, default supplier `f$parameter(previous...)`, object `name_.get_()`, stable initialization and property access | Program's private static methods remain internal; library mode needs separate top-level holders, evaluation/initialization ordering and ABI names. S+A; naming is an ABI choice, not language syntax |
| L TypeDescriptor `Class`, `Tuple`, `Member`, `Union`, `Intersection`; `Callable.src` | Leading TypeDescriptor parameters, `$getType$`, `$TypeDescriptor$`, Java wildcards/erasure with bridge methods; descriptors encode type arguments and use-site variance | Source checker already models generic bounds/variance. Backend lacks generics, boxing, descriptors and reified tests; Java erasure alone loses language type information. S+A |
| L Callable.java, AbstractCallable.java, Util.apply; `structure/reified/Callable.src` | `$call$` overloads 0–3/Object..., `$callvariadic$`, `$getVariadicParameterIndex$`; AbstractCallable(ReturnTD, ArgumentsTD, display, index); boxed result; captured mutable slots via VariableBox* | Need closure conversion, capture identity, nullable/reference slots, defaulted/sequenced argument packing and lazy evaluation infrastructure. Java functional interfaces are not a substitute at this library boundary. S+A |
| L Tuple.java, `expression/literal/SequenceLiteral.src` | `Tuple.instance(ElementTD,Object[])`; empty_.get_(); sequential tails and union/tuple descriptors; callable result unboxing | No executable tuples, sequences, spreads or destructuring. S+A; optimized fixed-arity paths O |
| L Iterator.ceylon, Iterable.ceylon, StringIterator, `impl/bases.ceylon` | `iterator()`; `Object next()` returns actual element or `finished_.get_()`; Finished sentinel distinct from null | Need general iteration/union discrimination. Null can be a legitimate element. Do not use null termination. M7 literal loops remain separate bounded optimization. S+A, direct scalar loop O |
| L Array.java, template wrappers, Wrappings | Array element type descriptor selects object/primitive storage; get/set and Java array wrapper helpers; collection wrappers preserve element conversions | Array/collection construction, optional access, bounds, variance, native primitive carriers, Character/Byte/Float lowering all missing. S+A; primitive storage optimization O subject to ABI callers |
| L Exception.java, Throwable.java, Util.rethrow, impl/rethrow.ceylon | Language Exception extends RuntimeException; description is boxed optional String; causes are java.lang.Throwable; rethrow preserves original object | Need throw/try/catch/finally/resources and exception type tests. Standard Java source must bypass checked-throw restrictions without changing throwable identity (a real generic rethrow bridge is an option). No blanket wrapping. S+A |
| L annotations.ceylon; metadata package; metamodel MethodHandleUtil | Generated `$annotation$` types, @Ceylon/@TypeInfo/@TypeParameters/@Class metadata, parameter/default flags; MethodHandle filters box/unbox at invocation | Generation and fidelity required for library build/reflection. Metadata is not decoration that can be stripped to pass plain Java input validation. A supporting S |
| L meta/type_.java -> Metamodel.getAppliedMetamodel(getTypeDescriptor(instance)); modules_ | Runtime model, module/package registration, reflection constructors and callable dispatch | Complete metamodel needs model-loader seams and resources; cannot promise it from metadata-only compilation. S+A; CMR/JBoss resolution and .car layout I |
| L process.ceylon JVM body; Util.storeArgs; vmArguments_ | Generated entry stores arguments; process uses System/BufferedReader; native property/instance Java calls and checked I/O | Caller-visible process behavior belongs to full target. Current source-only JDK visibility and scalar entry do not implement it. S; old runner startup I |

Canonical declarations must be the current invocation's real language model
objects. Proposed library linkage is an immutable catalog of logical qualified
identity + signature + physical target (descriptor parameters, boxing, bridge
and default/variadic rules). Bind it to real declarations after bootstrap; never
recognize a member by user spelling or rewrite its broad formal to fit a carrier.
For example, String.startsWith keeps List<Anything>; String-only uses may select
a fast path only after preserving the general contract and null/evaluation rules.

### Calling convention choices

| Strategy | Concrete scope of change | Assessment |
| --- | --- | --- |
| Existing library ABI everywhere | Implement holders, helpers, descriptors, boxing, callables, annotations and bridges in Fenix; retain 163 Java source candidates except seams/IDE exclusion | Lowest library-source churn, highest initial emitter fidelity work; does not mean importing the fork |
| **Legacy ABI at the library boundary; bounded internal adapters** | Same retained library; central conversion/target catalog plus temporary private application layouts; bridges only for real representation boundaries | Recommended. Keep long/boolean/String in scalar slots. Never synthesize a fake List/Callable model. Internal Program/classes are not a published Ceylon binary ABI |
| New library ABI | Change handwritten native classes/helpers, metamodel MethodHandle lookup and naming, generated declarations, and relevant binary readers; 163 runtime sources plus 64 metadata definitions are the measured review envelope, not an assertion every file changes | Largest migration/validation burden; no evidence that rewriting this contract costs less than implementing lowering. Avoid committing to this during M8 |

Binary compatibility is **not a project goal**, for either the library or compiler.
Source-library reuse may retain conventions consumed by unchanged native sources,
but may also change them where justified by the implementation design. Preserve
the Ceylon-facing library API and source behavior regardless of physical layout.

## 5. Frontend and local artifact integration

Keep invocation-owned source declarations as semantic authority initially.
F `LanguageBootstrap` currently checks exactly 200 embedded files in four packages,
with Backends.ANY, fresh model graph and no filesystem fallback. A library build
mode will need all 223 files, private package flags, native JVM selection and a
controlled source manifest. It must not quietly change the ordinary user gate for
native/module declarations or install serialization stubs to fit the old count.

The experiment checks **223 files with zero errors in ANY mode**, but the same
pipeline with JVM units reports **157 semantic errors**. Thirteen files account
for these: StringBuilder 74, serialization/NativeMap 16, process 15, Contextual 9,
StringTokens 9, runtime 8, serialization/NativeDeque 8, system 8, and formatFloat,
identityHash, infinity, operatingSystem and parseFloat 2 each. The first errors
are missing `java.lang`, `ThreadLocal`, etc. These are not evidence that the
language sources are broken. They prove that backend-neutral bootstrap success
is insufficient to compile the JVM implementations.

Two Java integration needs must be separated:

1. **Calling known language-runtime declarations** can use the language model and
   ABI catalog. No general Java source exposure or plain-Java model adaptation is
   required for `String`, `Iterable` or metamodel calls.
2. **Compiling the JVM native Ceylon bodies** needs genuine JDK constructor,
   instance/property/static, generic and exception signatures (ThreadLocal,
   BufferedReader, System, StringBuilder, maps/deques, etc.). Recommend a trusted
   library-build JDK-symbol capability using public javac APIs and real Ceylon
   mapping, separately specified from broad user Java interop. Alternatively move
   those native bodies to maintained Java: fewer Java-interoperation features but
   significant source rewrites and duplicate semantic maintenance. Prefer source
   preservation; do not extend spec 004 by silently admitting runtime JARs.

### Agreement and registration proposal

Propose an ordinary `ceylon-fenix-language-runtime` JAR (build/project name remains
`ceylon-fenix`), with original imported package names and project-owned glue under
`org.eclipse.ceylon.fenix`. It may initially package its required model/metadata
closure together; do not duplicate model classes across application runtime JARs.
Separate compiler distribution staging from runtime staging. The exact physical
one-vs-two-JAR split can be finalized after class-level closure measurement;
the approved policy should be one explicitly versioned runtime **bundle manifest**,
not unrecorded transitive dependencies. A runtime artifact is not an ambient
compiler source of declarations.

Before emitting runtime calls, validate a compiler-known ABI version, source
manifest hash, per-entry class hash and normalized logical signatures/physical
descriptors. Physical descriptor checks must include getters, bridges, descriptor
arguments, default suppliers, variadic convention and metadata flags. A version
string alone is insufficient. Revalidate inputs before javac as existing explicit
dependencies do. Do not initialize classes during validation. Store matching
runtime identity in generated output metadata for runtime mismatch diagnostics.

Recommend a distinct explicit local runtime input, e.g. `--language-runtime
<bundle-manifest>`, leaving `--java-dependency`'s metadata/reserved-package rejection
intact. No compiler launcher classpath discovery, user repository, Class-Path
manifest traversal, module downloading or one-Ceylon-module-per-JPMS assumption.
Runtime launch uses explicit ordinary classpaths; application output does not
bundle dependencies. Scalar-only applications retain their java.base-only path.
This option and packaging policy require approval; neither exists today.

Compiled metadata loading is a viable later semantic authority, but imports a
larger reader/completer/annotation/variance/default/alias surface and needs
round-trip parity tests before replacing source bootstrap. The bounded plain-Java
loader is intentionally not that reader. Do not remove @Ceylon or pretend these
classes are utility owners to bypass it.

### Concrete loader seams

* `RuntimeModelLoader` extends `ReflectionModelLoader`, which extends
  `AbstractModelLoader`. Reflection mirrors, TypeParser, lazy model completion and
  metadata interpretation are separable from artifact acquisition. The 312-source
  control compiled without CMR implementation or JBoss JARs; model.cmr interfaces
  are contracts, not by themselves a network client.
* `CachedTOCJars` consumes ArtifactResult/ContentAwareArtifactResult for package
  lists, class bytes and resource URIs. Replace this with an immutable explicitly
  registered local artifact catalog; no recursive acquisition callback. Preserve
  package/module membership and conflict handling rather than return empty lists.
* `RuntimeModuleManager.loadModule` uses artifact names/files/dependencies to
  initialize Unit/module/import facts and attaches a ClassLoader. Feed verified
  records; replace RuntimeResolver version mediation with exact registered
  identities/conflict rejection. Preserve optional-import availability semantics.
* `RuntimeModelLoader.findModuleForClass` has a CeylonModuleClassLoader registration
  and wait path (four waits, 5-second timeout constant). Remove that path for the
  explicit classpath catalog; map class/package ownership without scanning for
  repositories. Its dynamic metamodel fallback must not search ambient loaders.
* `Metamodel.loadModule/getOrCreateMetamodel` and module declaration lookups require
  registration before reflection. Class initialization and caches remain real
  runtime behavior; do not share these runtime models with compiler invocations.
* `ModuleImpl.resourceByPath` tries catalog contents, archive, sibling
  `module-resources`, then classloader fallback. Keep explicitly supplied JAR/dir
  resources; remove sibling/distribution fallback. `findServiceProviders` uses
  both module ServiceLoader and `loadInstalled`; proposed scope is registered
  application loaders only. These observable lookup-scope changes need approval,
  not a claim of mechanical modernization.
* `java-main`/module-loader/runtime distribution startup is not necessary merely
  to call Metamodel.loadModule with local facts. Do not bring their repository
  implementations back in as a convenient bootstrap.

## 6. JDK 25 experiments and remaining blockers

The [runner](experiments/language-library-reuse/run.py) makes fresh evidence
directories, verifies input hashes, regenerates templates, clears ambient Java
options/classpath, uses explicit empty source/module/processor paths and timeouts,
and copies the existing five-JAR compiler for frontend/scalar controls. The
reference checkout is used only by the explicit snapshot acquisition step.
There was no OS-enforced filesystem or network denial, and no other-platform test.

| Probe | Executed result | What it establishes / next dependency |
| --- | --- | --- |
| 78 real metadata/capture/getter sources | javac and isolated Gradle 9.2.1 clean jar pass on Temurin 25.0.4.1+1; capture/reference/metadata control passes; jdeps java.base | A real independently buildable Java foundation; not Ceylon Callable/collections |
| 312 model/common/old-reader sources | javac passes; jdeps java.base,java.logging | The semantic/reflection support code is not inherently tied to the javac fork; obsolete classfile reader still must be removed for target |
| JDK detection using compiled actual JDKUtils | `host=25.0.4.1 legacy=JDK7` | Genuine runtime defect in modern-host selection despite compile success; replace fixed package lists/version detection |
| String leaf extraction | Original getSize/getEmpty bodies: six empty/Unicode/control/surrogate inputs plus null propagation pass | True code reuse in two isolated static methods, explicitly a renamed extracted class; no boxed/full String execution |
| Complete unchanged String.java | javac fails: absent ceylon.language.impl.BaseCharacterList/BaseIterable/BaseIterator, TypeDescriptor, generated interfaces/helpers/annotations | Boxed/unboxed signatures are source traced; actual String/Character/List dispatch execution is blocked, not passed |
| 475 Java sources after template regeneration | 5,932 errors; first missing generated types include Annotated, Anything, Iterator, Null, Sequential, empty_, finished_, meta.model/declaration | Need generated Ceylon bodies and metadata helpers. No stubs introduced |
| Same closure, modern Generated import | 5,916 errors; javax.annotation blocker gone | One mechanical JDK fix isolated; cascading errors remain and no artifact claimed |
| Generic collection/iterator | Actual frontend checks Singleton<Integer>, empty and loop models; production rejects general iteration without output; Java closure lacks BaseIterator/Iterable/Finished | Need generated core protocols, descriptors, boxed carriers and iteration lowering before raw runtime or Fenix execution |
| Ceylon function | Actual frontend checks emptyOrSingleton(42).size; production rejects execution; real body is exists/tuple/empty expression | Requires generic/optional/tuple lowering and mixed generation, not another Java helper |
| Class/interface/property + callable | Actual frontend checks Label satisfies Named, property read, generic Box, Iterable.map lambda; production rejects before emission | Class dispatch and closure lowering missing; Java-only VariableBox test is not a Callable test |
| Exception and metamodel | Actual frontend checks throw/catch Exception and meta.type; production rejects; Java closure misses generated annotations/meta interfaces | Exception identity/reflection initialization were inspected, **not executed**. Next: generated core/meta closure and local registration |
| Existing scalar app alongside experiment foundation JAR | Unchanged production compiler succeeds; separate JVM prints sum of squares: 55, true, -2, -1; application jdeps java.base | Coexistence only with the foundation. It does not establish coexistence with a complete runtime or scalar boxing conversions |
| Full source model, ANY vs JVM | 223 / 0 errors vs 223 / 157 errors | Fresh source authority works broadly; JVM JDK-symbol integration remains a separate prerequisite |

All eight representative user programs passed their expected checker/backend
assertions. No full String, generic iterator, Callable, Exception or metamodel
runtime was executed; the failed closure and missing classes are retained as the
blocking evidence. No historical distribution/binary was used. A failing javac
output directory is never treated as a usable partial runtime.

Additional inspection risks: JDK strong encapsulation may affect reflective
constructor/private-member access in metamodel code; this was not reached by
execution. Resource/service behavior, native arrays, Java serialization and
modern classfile attributes also require dedicated runtime tests. Missing classes
currently mask later compiler errors, so the present failure count is not a
complete modernization backlog.

Proposed modern seams use [JDK ClassFile](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/classfile/ClassFile.html)
for class/annotation input and [ModuleFinder.ofSystem](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/module/ModuleFinder.html)
for the running JDK's module packages. This avoids treating the old package-list
resources as modern platform truth. It does not require exposing JPMS packaging
as Ceylon module semantics.

## 7. Architecture comparison and feature priorities

| Alternative | Source retained / maintenance | Compiler, bootstrap and test cost | Judgment |
| --- | --- | --- | --- |
| Full runtime/old ABI in one milestone | Best preservation of Java and Ceylon algorithms; seam edits localized in principle | All missing generation, native body checking and metamodel work at once; no short runnable acceptance boundary; full build unproved | Credible final architecture, poor first milestone |
| **Coherent stages toward same complete runtime** | Same final retained source; explicit temporary omissions and ABI boundary; no method-by-method library rewrite | More intermediate admission/IR work and repeated ABI validation, but runnable applications and observable gates; first complete cycle remains substantial | Recommended; medium confidence, largest risk is native-source generation/metadata fidelity |
| Scalar specialization then runtime later | Small short-term edits; repeats optimized paths and grows feature-specific admission | Does not generate List$impl, closures, descriptors or metadata. Integration debt compounds while metamodel remains absent | Keep existing optimized behavior; use only a baseline, not the roadmap |
| Whole portable-Java seed plus later Fenix regeneration | Could make large runtime usable sooner | Parallel generated-source maintenance, generation/provenance tooling and eventual emitter still needed; no such seed validated | Explicit fallback requiring separate bootstrap approval |

Relative effort: M8 object lowering is **medium** relative to the earlier bounded
scalar increments; generic/reified representation and closure/default conventions
are **large**; completing native-JVM library generation and metamodel fidelity is
**very large**. These are dependency-based comparisons, not calendar estimates.
Preserving the existing ABI avoids auditing/replacing every handwritten call site,
but requires exact bridges and reification. The two leaf methods' trivial compile
cost says little about the 150-file semantic SCC or full runtime effort.

The [feature inventory](experiments/language-library-reuse/features.json) counts
real parser nodes by source. Counts include JS branches and signatures; they
are upper-bound exposure indicators, not percentages of executable coverage.

| Missing capability | Files with representative AST kind | Actual library driver | Already available vs missing |
| --- | ---: | --- | --- |
| Classes/interfaces/refinement/properties | 56 ClassDefinition; 101 InterfaceDefinition; 149 SatisfiedTypes; 22 getters | List/Iterable/Iterator; Singleton; impl bases; model interfaces | Parser/model/refinement checks available; no emitted objects/dispatch |
| Generics, variance, constraints | 129 type-parameter files; 89 constraints | Nearly all collection and metamodel protocols; descriptors and helpers | Frontend yes; erasure/bridges/reification/boxing no |
| Closures, object expressions, capture | 16 function-argument; 17 object-expression files | Iterable.map/filter; String tokens; adapters | Frontend yes; closures/callables/captured writes no |
| Tuples/sequences/defaulted/sequenced invocation | 22 tuple; 21 sequenced-argument files | Tuple/Sequential; emptyOrSingleton; Callable and annotation API | Frontend yes; argument packing and runtime representation no |
| Optional/union/intersection/narrowing | 32 exists; 37 is; 28 default-expression files | Collections, indexing, serialization, metamodel | Frontend broad; execution only bounded String? exists snapshots |
| General iteration and lazy comprehensions | 22 for; 18 while; 6 comprehension files | Iterable, List, Span, Sequence | Bounded literal Integer loops/while already run; protocol iteration/lazy streams do not |
| Exceptions/assertions/switch/resources | 33 assertion; 11 switch; 3 try; 6 throw files | Span bounds, process I/O, parsing and serialization | Frontend largely available; executable broader control absent |
| Native JVM Java binding | 157 errors in 13 files when selecting JVM | process, Contextual, StringBuilder, NativeMap/Deque | Source declarations available; required JDK source model/instance access missing |
| Metadata/metamodel/serialization | All 74 meta non-descriptor files plus 17 serialization | Reflective generic construction/invocation, modules/resources and graph serialization | Declaration bootstrap yes for meta; actual runtime and serializer emission no |

Class/interface and generic foundations have much broader verified source
exposure than four String operations. That supports changing the next milestone
without claiming those foundations alone restore the library.

## 8. Staged roadmap with explicit gates

These are approval-ready stage boundaries, not approved milestone numbers after
M8. Larger stages must be split into the runnable increments named below during
their own specifications. No stage silently declares its omissions permanent.

### R0 — controlled foundation and ABI manifest (can accompany M8 preparation)

New reusable group: the measured 64 metadata + 14 getter/capture helpers, with
headers/licenses and no obsolete dependencies. Generate template wrappers as
controlled outputs but do not publish them until their closure exists. Introduce
a versioned ABI catalog design and classfile-based verification fixture.
Useful control: captured mutable counter prints 42; compiled metadata round-trips.
Exit: independent Gradle/JDK build, source inventory and no-sibling reproduction.
No user language feature or full runtime support follows from this foundation.
All core/native collections, descriptors, callables, process, metamodel and
serialization remain deferred. Packaging a foundation is optional until consumed.

### R1 / replacement M8 — reference objects, formal interfaces and properties

See [the exact proposed spec](008-reference-objects.md). Required constructors,
immutable scalar fields, direct instance calls and formal-interface dispatch
make a labeled-record application executable. Preserve source checking and
whole-batch admission. Extend typed IR and Java emission, not the Java utility
loader. No complete native-library class is newly runnable; this is an honest
compiler prerequisite for the 56/101 class/interface-bearing source files.
Exit: class identity/property/interface program, ordering/failure/alias/name tests,
all M1–7 guarantees and copied-distribution validation. Generics, superclass and
default-interface bodies, callables, reification and runtime artifact input remain
excluded. The private application layout must be replaceable by library-mode ABI.

### R2 — inheritance, generic reference dispatch and initialization

Split acceptance: (a) inherited/default interface method bodies and explicit
initialization order; (b) generic classes/methods with reference-only actuals and
variance/refinement bridges; (c) object/top-level value initialization. A useful
program is `Box<Label>` passed through a generic interface and read twice with a
single initialization trace. Add no Java Long boxing or fake descriptors merely
to admit scalar generic arguments. Require method/getter bridge descriptors and
cross-file/cross-package dispatch tests.
New reusable implementation shapes: real interface/default-body and generic-class
logic needed by impl bases, Collection/List and meta API. Complete legacy protocol
classes are still not promised before their Java closure builds. Exit: a documented
library-mode Java declaration/bridge output comparison against pinned fixtures,
without publishing compile-only placeholders. Remaining: boxed scalar generics,
reified tests, closure/sequence ABI, native body binding and entire full-runtime
closure. These restrictions are temporary application admission boundaries.

### R3 — expression sequencing, closures and full control prerequisites

Split into runnable acceptance increments: (a) lazy conditional/default/narrowing
expressions with statement temporaries; (b) captured immutable/mutable closures,
required/defaulted/variadic calls; (c) general unions/optionals, exceptions,
assertions, switch and resource lifetime; (d) tuples/iterables, comprehensions,
numeric/Character/Byte/Float representations as their real dependencies become
available. A useful source program maps labeled records through a captured
predicate and preserves one read/effect per element, including null elements and
an early exception. Do not execute an unclosed copied native class for acceptance.

New source reuse candidates: Iterable algorithms, emptyOrSingleton/functions,
Sequence/Tuple/Span and the impl bases, once their **measured complete generated
and Java class closure** is admitted. Classify each as source-linked application
execution versus packaged runtime execution. For an early standalone source-only
closure, private Fenix application calls may be used; do not call those the legacy
Callable ABI. Before linking a handwritten consumer, emit real Callable/descriptor/
helper conventions and prove the whole class set. No stub class bodies or hand
reimplementations of library methods. If there is no smaller closed set, finish
these compiler capabilities with user-code acceptance and carry runtime execution
forward to R4; this uncertainty is explicit, not a promise of cheap early String.

Exit: each admitted feature executes useful user code with complete negative
admission; all reference conversions are documented; a revised class-level
closure manifest names any first executable library slice. All unclosed classes,
general metamodel and serialization remain deferred, as do JS/SDK permanently.
The M7 extreme-distance discrepancy remains separately excluded throughout.

### R4 — native JVM semantic inputs and first complete mixed-library build

This is the **bootstrap-cycle-breaking stage**. Add trusted library-build source
selection, native linkage and real JDK signatures for the 13 observed failing
source files; lower their required syntax. Generate annotation/helper/holder/
descriptor bodies and runtime metadata. Implement explicit local artifact and
modern JDK seams before shipping the metamodel-bearing runtime; do not build with
old reader/fork/CMR and defer their removal indefinitely.

Compile the entire closed mixed Java set with standard javac. The default target
is all selected library sources; a smaller first cycle is allowed only with a
documented omission manifest, never called complete. Useful end-to-end program:
construct a real `Singleton<Integer>`, iterate to actual Finished, invoke
emptyOrSingleton and String with String/Character/List arguments, then map with a
captured Callable. Verify empty, nullable-element and nonempty cases, descriptors,
boxed equality and default arguments. Existing scalar applications also run with
the complete runtime. Artifact inputs are explicit and separate from plain Java.

Exit: clean source-only regeneration/build with no seed/sibling/fork; JAR/class
hash and ABI checks; representative full-runtime operations in a separate JVM;
no unresolved classes on used paths. **The first independent complete source
rebuild is established here only if every target class/resource is included.**
Otherwise call it an independent slice and require R5 to finish the target.
Successful compilation alone does not close the whole-library milestone.

### R5 — complete metamodel, process/resources/services and serialization behavior

New verified groups: all 74 metamodel declaration files and their 52 Java
implementations, remaining private helpers, all 17 serialization files and Java
support, process/contextual/native environment features and required wrappers.
The source may already build in R4; this stage establishes complete behavior.
Useful programs: reflect a generic class/property/function and call it with
defaults; inspect module/package annotations; read a resource and service from
explicit registered inputs; serialize/deserialize an object graph with identity
and cycles; exercise process arguments/stdin and Contextual lifetime in subprocesses.

Acceptance must cover declaration vs applied models, variance, unions/intersections,
type literals, bound member references, exception identity/causes/suppression,
registration order, absent optional modules, duplicate/conflicting inputs,
initialization concurrency where promised, resource paths and deterministic service
visibility. Missing registration must fail locally without discovery/download.
Exit: full inventory has zero temporary omissions; provenance regeneration and
no-seed rebuild pass; relevant legacy JVM language tests are ported with explicit
inputs and their exclusions individually accounted for. No "whole library"
claim while metamodel or serialization remains disabled. Exhaustive language
source conformance remains the 100% compatibility target; binary compatibility
is not a completion criterion or a scheduled later goal.

### R6 — stabilize the public library boundary

Compare the final source manifest against the pinned upstream hashes: report
unchanged `.ceylon` files, unchanged native files and each adapted file separately,
with reasons and any required `ceylon.language` public API approval. Compare
Ceylon-facing declaration signatures and behavior, rather than requiring identical
generated JVM signatures. Unchanged source-level signatures alone do
not prove preservation of the observable contract. Do not count rewritten bodies
as evidence that Fenix can compile the original implementation.

Run clean/offline copied-distribution and relocated-runtime acceptance on JDK 25,
add other-platform coverage before promising it, version the ABI/source manifest
and document actual implemented commands. Verify no duplicate compiler/runtime
model classes in supported launches and no accidental dependency on compiler JARs
in applications. Decide external Ceylon binary loading separately. Keep optimized
scalar paths only where differential tests demonstrate agreement with general
runtime semantics. Do not retrospectively reinterpret M7 extreme ranges.

## 9. Preservation obligations during the transition

| Established guarantee | Required adaptation / regression |
| --- | --- |
| Invocation declaration identity and fresh models | Bind ABI targets to each bootstrap; do not cache mutable declaration/type/AST instances; source/runtime agreement test |
| Nullable snapshots and unchecked Java String results | Representation includes null-state separately from semantic type; constructors/property receivers and boxing cannot introduce implicit fences or rereads |
| Left-to-right single evaluation, short circuiting, abrupt completion | Receiver before arguments; constructor arguments before initialization; temporaries scoped to taken branches; throw prevents later effects; defaults called once in declared order |
| Scalar overflow and M7 bounds/transfers | Keep existing long wrapping and abs(last-first) <= MAX admission; nearest source loop targets; generic iteration gets a separately approved extreme-span contract |
| Complete batch rejection before emission | Scan class members, initializers, closure bodies and unused declarations; do not javac a supported subset after rejecting another |
| Diagnostics and maps | Preserve source locations across generated constructors/getters/helpers and every emitted compilation unit; ordinary unsupported syntax never becomes internal javac failure |
| Generated-name isolation | Existing one-Program assumptions must expand to all generated binary names/type references; check collisions for every output class and helper; adversarial package/type tests |
| Javac and dependency isolation | Separate controlled runtime role from plain Java input role; validate hashes/duplicates/metadata; empty source/module/processor paths and no processing; compiler classpath never leaks |
| Nonreplacing publication and useful internal failures | Stage all new files together; retain current publication retry/race semantics and tests; no per-class partial publication |

## 10. Decisions requested for approval

1. **Direction and scope:** pursue the complete target above in stages; keep text
   predicates parked; approve the bounded M8 object/interface/property prerequisite
   separately from later runtime integration.
2. **Representation:** preserve source semantics and current scalar behavior;
   prefer existing library helper/default/Callable/metadata conventions where they
   minimize native-source changes. If that convention is used, pass its genuine
   boxed values/reified descriptors. Alternative physical representations remain
   design options: binary compatibility and compiler API preservation impose no
   constraint. The Ceylon-facing `ceylon.language` API remains protected.
3. **Runtime packaging/inputs:** approve an ordinary versioned runtime bundle,
   separately staged and explicitly supplied, with source/ABI/hash verification;
   do not relax plain Java metadata/reserved-package rejection. Final physical
   artifact split follows measured closure, not a new remote dependency resolver.
4. **Bootstrap:** prefer source-driven mixed generation and javac, no seed or fork.
   A temporary portable-source/historical seed requires a separate concrete
   proposal and retirement proof; it is not presently necessary or authorized.
5. **Language growth:** approve M8 only now. Later generics/closures/control flow,
   trusted native-JVM JDK model access, annotation generation, reification and
   metamodel/serialization need their own bounded execution specs. Broad public
   Java interop is not an implicit prerequisite of runtime calls.
6. **Infrastructure seams:** approve removing repository/JBoss/distribution fallback
   and mapping resources/services/modules only to explicit registered inputs.
   Resource/service visibility changes are observable integration policy changes;
   any effect on the public library contract requires an exceptionally strong
   justification and explicit user confirmation before implementation. The earlier
   seam proposals are not authorization to change that contract.
   JDK detection/Generated modernization is mechanical maintenance. No adaptation
   of numeric/range/null/equality language semantics is proposed here.

There is no demonstrated irreconcilable contract conflict. There is a substantial
unimplemented backend and integration program, and no verified shortcut that
turns copying the runtime into a full rebuild. If the user wants a much earlier
complete-runtime execution target, the concrete tradeoff is a separately approved
temporary seed effort versus waiting for the source-driven compiler prerequisites.
