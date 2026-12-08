# Dependencies, modules and packaging

Status: agreed direction (2026-12-06). Task 15 implements the JDK module/package
inventories; Task 16 implements artifact identity matching and transitive visibility.
Task 17 implements pom/module descriptors and modular javac output. Task 18
implements runtime graph discovery and explicit embedding registration. Packaging work
(Gradle/Maven plugins, module output, runtime registration) starts from this
document after Phase 4. Until then, do not make choices that contradict it
without asking the user.

## Principles

- **No module repository.** Fenix has no CMR, no repository lookup and no lazy
  fetching. Like any Java application, all dependencies are present before the
  program runs, on the module path or the classpath.
- **`module.ceylon` is the source of truth.** Ceylon module declarations and
  imports keep their full meaning: names, versions, `shared`, `optional`,
  `native("jvm")`, and imports by Ceylon module name or `"group:artifact"`.
- **Build tools resolve, Fenix validates.** Gradle/Maven plugins read the Ceylon
  descriptors, merge the imports with the build file's own dependencies and let
  the build tool resolve them. For a Ceylon-only application the build file
  needs no dependency declarations. Fenix receives the resolved artifacts as
  explicit inputs and checks that every imported module is present.
- **Compiled modules describe themselves**, for the runtime and for other builds.
- **One version per module** in a running process, chosen by the build tool.
  Multiple versions (via separate module layers) can be revisited later.
- **One kind of dependency.** Without a CMR there is no separate Ceylon
  repository, so there is no distinction between "Ceylon" and "Maven"
  dependencies. Every dependency is an artifact resolved by the build tool.
  If it carries Ceylon metadata, Fenix uses it; otherwise Fenix treats it
  through Java interop. The only separate category is JDK modules. (This is
  how Kotlin and Scala work, and how the legacy model loader already decides
  per class: `@Ceylon` metadata present or not.)

## One kind of dependency

An import in `module.ceylon` names a dependency; it does not say where it comes
from. An import matches an artifact if its name equals **any** identity the
artifact has:

- the Ceylon module name in its `module_` metadata, if it has Ceylon metadata;
- its Maven coordinates `group:artifact` (from `META-INF/maven/.../pom.properties`
  or as reported by the build tool);
- its Java module name (`module-info`, `Automatic-Module-Name`, or the
  file-name-derived automatic name).

So `import ceylon.collection "1.3.4"` and
`import "org.ceylon-lang:ceylon.collection" "1.3.4"` resolve to the same JAR.
Quoted `"group:artifact"` names were already accepted by Ceylon 1.3. The
`maven:` prefix stays accepted for source compatibility but has no meaning of
its own. `npm:` and other non-JVM namespaces are out of scope.

`shared`, `optional` and `native` apply to any import, whatever the resolved
artifact contains. What Fenix reads from the artifact:

| Artifact contains | Model | Module identity and dependencies |
| --- | --- | --- |
| Ceylon metadata (`module_`, `@Ceylon`) | Ceylon model from metadata | From the `@Module` annotation |
| Java `module-info` only | Java interop model | From the descriptor (`requires`, `requires transitive`) |
| Plain JAR with pom | Java interop model | Coordinates and dependencies from the pom |
| Plain JAR, nothing else | Java interop model | Identity from the build tool; no dependency information |

The model loaders and module managers use explicit artifact aliases rather than
Maven-only flat-classpath/auto-export rules or coordinate-to-dotted-name guesses.
The legacy `maven:` namespace is normalized at source and binary import boundaries.

Transitive visibility (Task 16): only directly imported artifacts and re-exported
dependencies are visible. Ceylon metadata's `shared` and Java
`requires transitive` re-export; pom dependencies are non-shared. Automatic Java
module readability does not imply Ceylon re-export. Inputs remain explicit,
including transitive artifacts; Fenix reads local pom dependency facts but does
not resolve parents, dependency management or remote metadata.

## Flow

1. **Describe.** Fenix offers a small API (and CLI command) that parses a
   project's module descriptors and returns, per module: name, version, Maven
   coordinates, native backends, and imports with version, `shared`,
   `optional` and backend, and whether the import is written as a Ceylon
   module name or as `"group:artifact"` (a legacy `maven:` prefix is dropped).
2. **Resolve (build tool).** The plugin maps imports to dependencies:

   | Ceylon import | Gradle | Maven |
   | --- | --- | --- |
   | `import x "v"` | `implementation` | compile scope |
   | `shared import x "v"` | `api` | compile scope (transitive) |
   | `optional import x "v"` | `compileOnly` (or feature variant) | `<optional>true</optional>` |
   | `import "g:a" "v"` (or legacy `maven:"g:a"`) | `g:a:v` | `g:a:v` |
   | JDK module import | filtered out | filtered out |

   Imports written as Ceylon module names become coordinates through the
   default rule below (which is also what Fenix writes into the `pom.xml` of
   every module it compiles); imports written as `"group:artifact"` are used
   as is. Version conflicts are resolved by the build tool.
3. **Compile and validate (Fenix).** Resolved JARs are explicit inputs. Missing
   modules are reported as today ("unavailable module: X"). How strictly to
   treat a resolved version that differs from the descriptor's is undecided
   (see Open questions).
4. **Self-description (compiler output).** Each compiled module JAR contains:
   - the `module_` class with its `@Module` annotation (identity, version,
     dependencies), as today;
   - `META-INF/maven/<group>/<artifact>/pom.xml` and `pom.properties`, so other
     builds get the transitive dependencies (port of legacy `MavenPomUtil`);
   - a `module-info.class` (see "Ceylon modules as Java modules").
5. **Run.** The runtime registers the Ceylon modules that are present, without
   a launcher or repository: on the module path by listing the boot layer's
   modules and their descriptors; on the classpath from the `module_` metadata.
   Registration happens at startup or lazily on first metamodel use. An
   embedding API (explicit registration of a module graph) remains available
   for hosts that need control.

## Runtime registration (Task 18)

Discovery is lazy on the first metamodel model query. It passes a local graph to
`Metamodel.registerModuleGraph`; hosts may invoke that API first to suppress
implicit discovery. The historical single-module `Metamodel.loadModule` and
explicit reset remain available. Reset does not restart discovery.

- Module path: resolved boot-layer module descriptors supply locations and
  loaders; their Ceylon metadata supplies Ceylon identities/dependencies.
- Classpath: JAR/directory `module_` classfile annotations supply Ceylon module
  graphs. Unclaimed Ceylon declarations form the default module. Java inputs use
  the same local artifact metadata reader as the compiler. Local manifest paths
  and URL-classloader inputs are included without network access.
- Registration first establishes every alias, inventory and classloader, then
  completes metadata with language package descriptors first. This handles
  dependency cycles during reflection without classloader/repository discovery.
- Service annotations produce legacy service files plus JPMS uses/provides; the
  runtime declares its dynamic JPMS read/use before standard ServiceLoader use.

`RuntimeModuleGraph.read(paths, loader)` prepares an explicit graph without
changing the metamodel; its registration records also accept host artifacts.
One version per module remains the contract; new module layers are not scanned.

Executable fat JARs preserve this graph in
`META-INF/ceylon/fenix-module-graph.properties`: identities and aliases,
requirements, and each original artifact's retained entry inventory. Ordinary
discovery reads it before scanning the combined archive, so Java dependencies
keep their module identities alongside Ceylon modules. No launcher or repository
is involved. The merger also maps Java descriptor `provides` entries to merged
`META-INF/services` files before removing module descriptors.

## Maven coordinates

Default, as in legacy Ceylon (`ModuleUtil.getMavenCoordinates`):

- `com.example.foo` → groupId `com.example`, artifactId `foo`;
- a single-segment name `foo` → groupId and artifactId `foo`;
- version = module version.

A module descriptor may declare its group and artifact explicitly (Ceylon 1.3
syntax, read by `ModuleVisitor` into `Module.groupId` / `artifactId`); that
overrides the default. Task 17 preserves `MavenPomUtil`'s legacy group-only
rule: when a groupId is declared without an artifactId, the artifactId is the
**full module name** (for example `org.ceylon-lang:ceylon.collection`). This
preserves the published language/SDK coordinates. With no declared group,
`ModuleUtil.getMavenCoordinates` still supplies the last-segment default. The
same helper selects pom paths, properties and dependency coordinates; binary
models retain the declared group/artifact metadata too.

## Ceylon modules as Java modules

Ceylon was built on JBoss Modules with strict module separation; Fenix maps
Ceylon modules to Java (JPMS) modules. Ceylon 1.3 had a precedent:
`--generate-module-info` and the `ceylon jigsaw` tool
(`tools/src/org/eclipse/ceylon/tools/jigsaw`).

| Ceylon | `module-info` |
| --- | --- |
| `module com.example.foo "1.0"` | `module com.example.foo` (with version) |
| `import x "v"` | `requires x` |
| `shared import x "v"` | `requires transitive x` |
| `optional import x "v"` | `requires static x` |
| `shared package p` | `exports p` |
| JDK module import | `requires` of the real JDK module (aliases below) |

Task 17 implementation:

- **Reflection.** The metamodel reflects into user modules, including
  non-shared declarations: every emitted user package has qualified `opens` to
  `ceylon.language` (metamodel access/invocation) and `org.eclipse.ceylon.model`
  (reflection model/annotation access). A module-path test reads a non-shared
  value and annotated Ceylon/Java imports. Language implementation packages are
  exported for the Java calling convention and open to the reflection model.
- **Plain Java JARs.** A `"g:a"` import of a JAR without Ceylon metadata becomes `requires` of that JAR's
  actual module name (its own `module-info`, `Automatic-Module-Name`, or the
  file-name-derived automatic name), read from the resolved JAR, never guessed.
- **Classpath mode stays supported.** `module-info.class` is ignored on the
  classpath, so the same JARs work for classpath-only applications and
  frameworks.
- **Compilation** uses stock in-process javac with `module-info.java`, an explicit
  module path, source path and `--module-version`, in source-module dependency
  order. Handwritten and generated Java sources compile together in each module;
  Java source models are available to the Ceylon typechecker before that javac
  invocation. Explicit same-module binary helpers use `--patch-module`. Both
  retain their Java debug metadata in the module output. Explicit
  unnamed inputs remain on the classpath with an explicit read edge.
  Unnamed/default source batches keep classpath compilation.
- **Multi-module batches** additionally publish individual named module JARs
  (`<library.jar>.modules/*.jar` for library batches, `modules/*.jar` for
  class-directory batches). The original aggregate remains a classpath view;
  use the individual JARs together on the module path. Anonymous/default source
  libraries have no declared Maven/JPMS identity.
- **Split packages are illegal in JPMS.** Compiler loader/mirror/model classes
  and common helpers moved from `jvm` into `model`, keeping package names and
  headers. The three runtime JARs have disjoint packages.
- **`ceylon.language`, common and model** are named modules with artifact versions.
  The language module reads/re-exports common and model; common reads/re-exports
  `java.logging`. Java compiler annotation support is a static language dependency.

The compiler and runtime share one compiled `org.eclipse.ceylon.model` source
set and one common JAR. `org.eclipse.ceylon.model.loader.*` is JVM-specific;
when a second backend (JS) arrives it could move into a separate `model-jvm`
module. There is no split now.

## JDK modules

- Module and package lists come from the JDK itself, never from hard-coded
  lists: at run time from the running JVM (`ModuleFinder.ofSystem()`,
  `ModuleLayer.boot()`, `ModuleDescriptor` packages/exports); at compile time
  from the JDK javac compiles against (public `javax.lang.model`).
- The only fixed table is the legacy Ceylon → Java 9 module-name aliasing from
  `JDKUtils`, applied to imports with a version below 9 (e.g. `import javax.xml "7"`):
  `java.auth`→`java.security.sasl`, `java.auth.kerberos`→`java.security.jgss`,
  `java.jdbc`→`java.sql`, `java.jdbc.rowset`→`java.sql.rowset`,
  `javax.script`→`java.scripting`, `javax.xml`→`java.xml`,
  `javax.xmldsig`→`java.xml.crypto`, `javax.jaxws`→`java.xml.ws`,
  `java.tls`→`java.base`, `oracle.jdk.base`→`jdk.unsupported` (approximate),
  `oracle.jdk.httpserver`→`jdk.httpserver`, `oracle.jdk.sctp`→`jdk.sctp`.
- An alias whose target no longer exists in the running JDK (e.g. `java.xml.ws`,
  removed in Java 11) is a clear "module not available in this JDK" error,
  unless an explicit artifact supplies it.

## Historical pieces to port

| Legacy source | Use |
| --- | --- |
| `common/.../ModuleUtil.getMavenCoordinates` | Default coordinates |
| `compiler-java/.../tools/MavenPomUtil` | `pom.xml` / `pom.properties` generation |
| `typechecker/.../analyzer/ModuleVisitor` (group/artifact) | Declared coordinates |
| `--generate-module-info` (compiler-java) | `module-info.class` generation |
| `tools/.../jigsaw/CeylonJigsawTool` | Module-path layout reference |
| `model/.../cmr/JDKUtils` aliases | JDK module-name aliases |
| `java-main/.../runtime/Main.setup`, `registerInMetamodel` | What runtime registration must establish |

## Open questions

- Version mismatch between a descriptor and the build tool's resolution:
  error, warning or ignore. To be investigated when the plugins are built.
- Whether optional imports map to Gradle `compileOnly` or a feature variant.
- Multiple versions per process (module layers): deferred; one version per
  module for now.
