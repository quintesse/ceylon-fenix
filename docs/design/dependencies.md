# Dependencies, modules and packaging

Status: agreed direction (2026-12-06). Task 15 implements the JDK module/package
inventories; packaging and runtime registration remain follow-up work. Packaging work
(Gradle/Maven plugins, module output, runtime registration) starts from this
document after Phase 4. Until then, do not make choices that contradict it
without asking the user.

## Principles

- **No module repository.** Fenix has no CMR, no repository lookup and no lazy
  fetching. Like any Java application, all dependencies are present before the
  program runs, on the module path or the classpath.
- **`module.ceylon` is the source of truth.** Ceylon module declarations and
  imports keep their full meaning: names, versions, `shared`, `optional`,
  `native("jvm")` and `maven:"group:artifact"` imports.
- **Build tools resolve, Fenix validates.** Gradle/Maven plugins read the Ceylon
  descriptors, merge the imports with the build file's own dependencies and let
  the build tool resolve them. For a Ceylon-only application the build file
  needs no dependency declarations. Fenix receives the resolved artifacts as
  explicit inputs and checks that every imported module is present.
- **Compiled modules describe themselves**, for the runtime and for other builds.
- **One version per module** in a running process, chosen by the build tool.
  Multiple versions (via separate module layers) can be revisited later.

## Flow

1. **Describe.** Fenix offers a small API (and CLI command) that parses a
   project's module descriptors and returns, per module: name, version, Maven
   coordinates, native backends, and imports with version, `shared`,
   `optional`, backend and namespace (`maven:` or Ceylon).
2. **Resolve (build tool).** The plugin maps imports to dependencies:

   | Ceylon import | Gradle | Maven |
   | --- | --- | --- |
   | `import x "v"` | `implementation` | compile scope |
   | `shared import x "v"` | `api` | compile scope (transitive) |
   | `optional import x "v"` | `compileOnly` (or feature variant) | `<optional>true</optional>` |
   | `import maven:"g:a" "v"` | `g:a:v` | `g:a:v` |
   | JDK module import | filtered out | filtered out |

   Ceylon module imports become Maven coordinates through the default rule
   below. Version conflicts are resolved by the build tool.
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

## Maven coordinates

Default, as in legacy Ceylon (`ModuleUtil.getMavenCoordinates`):

- `com.example.foo` → groupId `com.example`, artifactId `foo`;
- a single-segment name `foo` → groupId and artifactId `foo`;
- version = module version.

A module descriptor may declare its group and artifact explicitly (Ceylon 1.3
syntax, read by `ModuleVisitor` into `Module.groupId` / `artifactId`); that
overrides the default. Note: legacy `MavenPomUtil.artifactId` used the full
module name as artifactId when only a groupId was declared; settle this case
when porting.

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

To be designed when implemented:

- **Reflection.** The metamodel reflects into user modules, including
  non-shared declarations: generated descriptors need qualified `opens` to the
  runtime module(s), or equivalent.
- **Plain Maven JARs.** A `maven:"g:a"` import becomes `requires` of that JAR's
  actual module name (its own `module-info`, `Automatic-Module-Name`, or the
  file-name-derived automatic name), read from the resolved JAR, never guessed.
- **Classpath mode stays supported.** `module-info.class` is ignored on the
  classpath, so the same JARs work for classpath-only applications and
  frameworks.
- **Compilation** moves from one flat classpath batch to javac with
  `module-info` and a module path.
- **Split packages are illegal in JPMS.** Known case to fix first: imported
  `org.eclipse.ceylon.model.loader` classes live in the `jvm` project while the
  `model` project has the same package.
- **`ceylon.language`, common and model** become named modules too.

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
- The exact reflection grants (`opens`) the metamodel needs.
- The legacy artifactId inconsistency noted above.
- Whether optional imports map to Gradle `compileOnly` or a feature variant.
- Multiple versions per process (module layers): deferred; one version per
  module for now.
