# The installed ceylon command

Select a full JDK 25 or newer with `JAVA_HOME` or `PATH`. Build dependencies
must be provisioned once before an offline distribution build:

```powershell
.\gradlew.bat :cli:distribution :cli:installDist --offline
```

Archives are `cli/build/distributions/ceylon-fenix-0.1.0.zip` and `.tar`.
Unpack either into a local directory (spaces are supported), and add its
`bin` directory to `PATH`. `ceylon.bat` is the Windows launcher; `ceylon` is
the POSIX launcher. `:cli:installDist` installs the same tree under
`cli/build/install/ceylon-fenix`. The layout is:

```text
ceylon-fenix-0.1.0/
  bin/ceylon, ceylon.bat
  lib/cli, jvm, typechecker, ceylon.language, common, model, ANTLR, Markdown JARs
  samples/helloworld, interop-java, with-module, no-module
  doc/ceylon-command.md
  licenses/
```

Avoid installation directory components ending in `!`: the JDK JAR URL loader
interprets `!/` as an archive boundary. Keep the tree together when relocating
it. Compilation automatically supplies
the source-built language, common and model JARs. Running supplies only those
runtime JARs, plus the paths you give it. The command performs no repository
lookup or download. `--rep`, `--offline`, distribution bootstrap downloading,
CMR/JBoss loading and repository `.plugin` files are absent. Build-tool plugins are planned separately. `JAVA_OPTS` configures the tool JVM.

## Compile

```powershell
ceylon compile --source source --out build/modules com.example.hello
ceylon compile --source source --out build/modules -p lib com.example.app
ceylon compile --source source --out build/modules -cp 'lib/java-api.jar' com.example.app
```

The default roots/output are `source` and `modules`. Repeat `--source` for
multiple source roots. `--encoding` defaults to UTF-8. `--classpath`/`-cp` and
`--module-path`/`-p` accept platform-separated paths (`;` on Windows, `:` on
POSIX), and may be repeated. A module-path directory contributes its immediate
JARs. Dependencies must already be present, including transitive dependencies.

Operands select module names, `default`, `*`, or `.ceylon`/`.java` files inside
the roots. No operands selects all modules. File selection includes the owning
module/package descriptors; list any other needed source declarations explicitly.
Named and default modules can be compiled together. Put handwritten `.java`
files beside the Ceylon sources, with matching package declarations. The
Ceylon typechecker reads Java source declarations through public javac models;
generated and handwritten Java then compile together with stock javac, once
per module in dependency order. Calls in either direction and mutual references
within a module are supported. Java sources use the same `--encoding` as Ceylon
and are bundled with their owning module, including Java-only subpackages.
Java calls use the historical JVM convention (for example, top-level Ceylon
`answer()` is `answer_.answer()`).

Outputs are flat `com.example.hello.jar` and `default.jar`, with versions in
metadata. Named JARs contain Maven metadata and a Java module descriptor. A
successful recompilation replaces the selected JARs; compilation diagnostics
leave previous outputs intact. Unselected module JARs stay in the output directory.

## Run

```powershell
ceylon run -p build/modules com.example.hello/1.0
ceylon run -p 'build/modules;lib' --run greet com.example.hello World
ceylon run --classpath-mode -cp 'build/modules/com.example.hello.jar;lib/api.jar' com.example.hello
ceylon run -p build/modules default
```

The version suffix is optional; when present it must match the local artifact.
One version per module is supported. The default local module path is `modules`.
Run uses JPMS by default. Inputs with Java module identities join the module
path, matching compilation; directories without descriptors stay on the
classpath. `--classpath-mode` places all application inputs on the classpath.
The `default` module uses the classpath automatically because it
has no JPMS identity. A shared top-level function with no required parameters
can be an entry. `--run` accepts a function in the module's root package or a
qualified `package::function` (the default is `run`).

All options precede the module. Every following argument, including switches,
is passed to the program. The child JVM inherits input/output/error streams;
its nonzero exit code is returned by the command. Ordinary Java launches work
too, without the compiler on the application path:

```powershell
java -p 'build/modules;ceylon-fenix-0.1.0/lib' -m com.example.hello/com.example.hello.run_
```

For deployment, select just the three runtime JARs from `lib`, together with
your application and dependencies. Classpath deployments use the same JARs.

## Describe and help

```powershell
ceylon describe --source source
ceylon describe --json source/com/example/hello/module.ceylon
ceylon help compile
ceylon compile --help
```

Describe performs parsing and descriptor phases only, without bootstrapping
the language, checking program bodies or resolving imports. Text and JSON
include module name/version, effective Maven coordinates, native backends,
and imports with version, `shared`, `optional`, native backends and kind
(`ceylon` or `coordinates`). The legacy `maven:` namespace is normalized away.
`--encoding` applies to descriptors as well. Directory operands scan all
`module.ceylon` files. Help, argument files (`@arguments.txt`), `--option=value`,
`--option value`, short flags and `--` use the historical tool framework.

## Embed the compiler

Add the distribution's `lib/*` to the host classpath. These public classes keep
their historical package `org.eclipse.ceylon.compiler.java.runtime.tools`:

```java
CompilerOptions options = new CompilerOptions();
options.addSourcePath(new File("source"));
options.addModule("com.example.hello");
options.setOutputDirectory(new File("build/modules"));
options.setRuntimeDirectory(new File("/installed/ceylon/lib"));
options.addModulePath(new File("lib"));
boolean ok = CeylonToolProvider.getCompiler(Backend.Java).compile(options, listener);
```

`CompilationListener.error`/`warning` receive file, line, column and message;
input errors without a source file use `null` and zero positions.
`moduleCompiled` runs after successful publication. `Compiler.compile` returns
false for input/compiler diagnostics; unexpected implementation failures
propagate. Options are invocation-owned; there is no shared semantic model.
`workingDirectory`, `files`, `sourcePath`, `classPath`, `modulePath`, `encoding`
and an optional output writer have bean getters/setters. A null runtime directory
uses the launcher's `ceylon.runtime.lib` or `ceylon.home/lib`. Embedders should
supply it explicitly. Repository options and repository-based runner APIs were
removed; only the JVM compiler backend is implemented.

`ModuleDescriptors.read(path)` and `scan(paths, charset)` return immutable
`Description`/`Import` records containing the same data as `describe`. They do
not require a runtime directory. `RuntimeLayout` exposes the installed runtime
inputs for hosts. The lower-level `CeylonJvmCompiler` API also supports class-directory and
generated-Java output; see the API notes below.

## Original sample projects

See `samples/README.md` in the distribution or
`examples/samples/README.md` in the source checkout. The four original source
trees are unchanged. `with-module` requires an explicitly supplied source-built
`ceylon.collection` JAR. The repository-based plugin sample and Ant builds are
omitted.

## API documentation

Generate the historical HTML API pages, annotation Markdown, declaration links,
type hierarchies, search index and optional source pages from local sources:

```text
ceylon doc --source source --out docs --source-code --module-path libraries example
```

Output is `docs/example/<version>/module-doc/api/index.html`. Dependencies are
explicit local JARs, as with `compile`; the installed runtime is automatic.
With no module operands, document all source modules. `ceylon doc default`
documents sources without a descriptor under
`<out>/default/unversioned/module-doc/api/index.html`.
`--non-shared` includes private API. `--header`, `--footer`, `--link` and
`--doc` retain their legacy meanings; external documentation links are emitted
without network probing. Use `--ignore-missing-doc`, `--ignore-missing-throws`
and `--ignore-broken-link` to suppress the corresponding documentation warnings.
Local `--link` directories and file URIs support paths containing spaces.
`--encoding` defaults to UTF-8. For the language module's original source tree,
add `--bootstrap-ceylon --java-source jvm/src/language/runtime` and use
`--source jvm/src/language/src`. This supplies the same native implementation
models used by the language build; it does not compile or alter those sources.

## Executable fat JARs

```text
ceylon fat-jar --module-path modules --out application.jar example/1.0
java -jar application.jar argument
```

The first module supplies `run()`; `--run greet` or `--run package::greet`
selects another entry. With no paths the tool uses the local `modules`
directory. Supply all dependencies with `--classpath`/`-cp` or
`--module-path`/`-p`; all supplied artifacts and the three runtime JARs are
included. The default name is `<module>-<version>.jar` (`default.jar` for
the default module). The result runs on the classpath, with automatic
metamodel discovery. Service files are merged; signatures and Java module
descriptors are removed, with descriptor-only service providers retained.
An archive-local module graph preserves each dependency's identities, aliases
and class inventory for metamodel discovery, including plain Java libraries.
Conflicting classes, duplicate module identities,
missing required dependencies and missing entry classes are errors.

## New projects and modules

```text
ceylon new hello-world --module-name example.hello --module-version 1.0 hello
ceylon --cwd hello compile example.hello
ceylon --cwd hello run example.hello
```

The four original templates are `hello-world`, `java-interop`, `simple` and
`module`. The first three take an optional destination directory and
`--module-name`/`--module-version` (omitted values prompt as before).
`ceylon new module example.library 1.0` adds a module to the current project.
Existing source files are preserved; a collision is an error before copying.
Ant and Eclipse project generation are omitted.

`hello-world` prints `Hello, World!`; `java-interop` prints `Java Interop Test`.
`simple` and `module` contain empty `run()` functions and run without output.
Java interop retains the original SDK import at the installed runtime version;
supply the source-built `ceylon.interop.java` and `ceylon.collection` JARs
explicitly to `compile` and `run` with `--module-path`.

## Bash completion

Source the installed `contrib/ceylon-completion.bash` from `.bashrc` (optionally
pass the path to your `ceylon` command as its first argument). It calls:

```text
ceylon bash-completion --cword=1 -- ceylon fat
fat-jar
```

This plumbing command suggests visible tool names, long options and local
File/enum option values. Pass `COMP_CWORD` and every `COMP_WORDS` element,
including empty strings, after `--`. Suggestions are one per line; a unique
suggestion gets a trailing space. The Bash adapter preserves spaces and empty
arguments. Windows distribution tests verify the suggestion engine;
`:cli:posixDistributionTests` also executes the shipped Bash adapter on Linux.

## Project module versions

```text
ceylon version
ceylon version --dependencies example.library
ceylon version --set 2.0 --confirm=none example.library
```

With no operands, show or update every module under `source`. Module names
select specific descriptors. `--dependencies` also lists project modules
that import the selection. `--set` updates selected versions and all imports
of those modules elsewhere in the source roots, matching either the Ceylon
name or the module's Maven coordinates. `--no-update-dependencies` limits
the change to selected module declarations. External imports stay unchanged.

Use repeatable `--source`/`--src` roots and `--encoding` (default UTF-8).
The legacy default is interactive confirmation for each update;
`--confirm=dependencies` confirms import edits only and `--confirm=none`
allows noninteractive edits. Comments, whitespace, line endings and encoding
are preserved. All descriptors are validated before the first write, and each
edited descriptor is replaced atomically. No typechecking or dependency
lookup is needed.

## Java interop and reusable libraries

Local Java JARs and class directories are explicit `-cp` inputs; Java modules
can be supplied with `-p`. Putting a JAR on the tool JVM's own classpath does not
make it a program dependency. Imports match Ceylon names, Maven coordinates or
actual Java module identities. Named modules see direct imports and dependencies
re-exported through Ceylon `shared` or Java `requires transitive` edges.
Supplying a transitive JAR does not itself make its packages visible.
No parent pom, dependency management or remote metadata is resolved.

Compile a library's module and then its client with the library output on `-p`.
Supply the same dependencies to `run`. Java clients use the historical surface:
a function `helper::answer()` becomes `helper.answer_.answer()`; optional text
uses `ceylon.language.String`, while required text commonly uses
`java.lang.String`. Generic declarations can have leading reified
TypeDescriptor parameters. Inspect signatures with `javap` when writing Java
clients. Iterator.next transports boxed values, null data and the canonical
Finished sentinel through its erased result.

Unannotated Java results can be null. Use an optional Ceylon type and `exists`
when null is intended; a nominally non-null result can cause a runtime null
assertion. Ordinary generic calls and explicitly applied references work;
first-class generic function values are rejected by the inherited JVM frontend.
Use a monomorphic reference such as `Float.max<Null>`.

## Module metadata and embedding the runtime

Named output JARs carry Ceylon module metadata, Maven pom/properties and a Java
module descriptor. Shared packages are exported. Imports become `requires`,
shared imports `requires transitive`, optional imports `requires static`.
User packages open reflectively to the language metamodel and reflection model.
Default Maven coordinates split the last segment (`com.example.foo` becomes
`com.example:foo`). An explicit group without an artifact uses the full module
name as artifactId; an explicit artifact wins.

Plain Java launches discover local modules lazily on the first metamodel query.
The module path uses resolved boot-layer descriptors; the classpath scans
`module_` metadata in JARs/directories. Local manifest paths and URL-classloader
inputs are supported without downloads. Unclaimed Ceylon declarations share the
default module. Service declarations publish standard service files and JPMS
uses/provides; runtime loading retains Ceylon's reified type filtering.
Hosts may register a graph before the first query:

```java
var graph = org.eclipse.ceylon.model.loader.RuntimeModuleGraph.read(
        localPaths, applicationClassLoader);
org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.registerModuleGraph(graph);
```

Host-created Registration records can supply aliases, dependencies, inventories
and classloaders. Explicit setup suppresses automatic discovery. The lower-level
Metamodel.loadModule and deliberate resetModuleManager remain available.
Only the boot layer and one version per module are supported.

## Lower-level compiler and frontend APIs

`CeylonJvmCompiler.compile(List<SourceUnit>, JvmCompileOptions)` publishes a fresh
application directory with `classes/` and readable Java in `src/`.
`compileLibrary(List<SourceUnit>, JvmLibraryCompileOptions)` publishes a fresh JAR.
Options supply explicit dependencies and the language runtime path; application
options also select EntryPoint. JvmCompileResult reports diagnostics, main class
and artifacts. Failed source results have no entry or artifacts. Unlike the
installed command's replaceable module outputs, these APIs require a new target.
Multi-module batches expose individual module JARs beside the classpath aggregate.

`JavaDependencyInputs(paths, identities)` can associate a local artifact with a
build-tool ModuleIdentity(name, version), without lookup. Inputs/results are
snapshots; ASTs/models remain mutable and invocation-owned. There is no concurrent
API guarantee. Invalid arguments throw IllegalArgumentException, I/O throws
IOException, and unexpected implementation failures propagate.

For syntax-only work, `CeylonParserFacade.parse(sourceName, source)` or `parse(Path)`
returns a ParseResult with a recovered AST, diagnostics and successful flag.
`CeylonTypechecker.check(List<SourceUnit>)` checks explicit package/text inputs.
TypecheckResult.analysisCompleted distinguishes incomplete analysis from completed
analysis with errors; successful additionally requires no errors. Damaged bootstrap
resources throw BootstrapException. All calls create fresh parser/checker state.
These APIs perform no repository lookup. Human AST/type reports are debugging
views, not stable serialization formats.

Source diagnostics carry a file, line and column (one-based UTF-16 positions).
Compilation errors leave prior installed-command outputs intact. Stack traces
from generated Ceylon owners use original .ceylon basenames/lines, including
nested functions and extracted helpers. Passing typechecking alone does not
ensure that every program is supported by JVM generation.

## Selected SDK libraries

The source checkout can build collection, buffer, file, io, math, numeric and
interop.java with `./gradlew :jvm:sdkModules --offline` (`.\gradlew.bat` on Windows).
Outputs are `jvm/build/sdk/<module>/<module>.jar`. Supply required JARs and their
transitive dependencies explicitly to compile/run with `-p` or `-cp`.
The build reads copied fixtures, not a sibling SDK checkout. Older requested
versions are not substituted automatically. These are selected module builds;
other SDK modules and their prerequisites remain outside the verified scope.
