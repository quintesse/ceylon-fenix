# JVM execution

Ceylon Fenix compiles explicit Ceylon source batches to readable Java, then uses
JDK 25's stock Java compiler in process to produce ordinary class directories or
JARs. The backend ports the historical Ceylon JVM code generator and links its
1.3.4 calling convention against the source-built runtime. Applications need those
runtime JARs when they run; the compiler itself is not a runtime dependency.

## Installed command

Use the [ceylon command](ceylon-command.md) to compile module JARs, run them
with the shipped runtime, and describe source descriptors. That guide covers
the distribution, explicit inputs, original samples and the public
`CeylonToolProvider` embedding API. The remaining sections document the
lower-level compiler API and developer source-launch tools, which also expose
class directories and generated Java for debugging. Their fresh-output and
explicit-runtime options apply to those developer APIs.

## Developer runtime inputs

Use a full JDK 25, with `JAVA_HOME` and `PATH` selecting it. The Gradle wrapper
pins Gradle 9.2.1. Build dependencies must already be provisioned for `--offline`.
The commands below are verified with PowerShell on Windows, from the project
root. On Unix use `./gradlew` and `:` between classpath entries; that platform
has not been verified here.

`:cli:prepareCompiler` builds the compiler and all three runtime JARs from
Fenix's copied sources. Runtime outputs are under `jvm/build/runtime/lib`:
`ceylon.language-1.3.4-SNAPSHOT.jar`, `org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar`
and `org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar`. The dedicated `:jvm:runtime`
task builds only the compiler prerequisites and runtime. `assemble` also builds it.
The language archive carries an output SHA-256 inventory to detect accidental
entry substitution; this is an integrity check, not an external authenticity pin.
No historical binary or `FENIX_BOOTSTRAP_LIB` cache is used in the default build.

```powershell
.\gradlew.bat :cli:prepareCompiler --offline
$lib = (Resolve-Path 'jvm/build/runtime/lib').Path
$language = Join-Path $lib 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $lib 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $lib 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$runtime = "$language;$common;$model"
```

Keep the staged `cli/build/parser/lib` directory together when relocating the
CLI. Its JARs supply the compiler. The three runtime inputs above are supplied
separately. There is no remote module lookup or repository resolution.

## Compile, run and package

Compile a small arithmetic application into a fresh output directory:

```powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/squares-app --entry run --language-runtime $language --java-dependency $common --java-dependency $model examples/jvm/squares.ceylon
java -cp "build/squares-app/classes;$runtime" run_
jar --create --file build/squares-app.jar --main-class run_ -C build/squares-app/classes .
java -cp "build/squares-app.jar;$runtime" run_
```

Both launches print:

```text
sum of squares: 55
true
-2
-1
```

The CLI reports the generated main class. A top-level function `run` has the
historical owner `run_`; in package `demo`, it is `demo.run_`. Use the reported
name, especially with packages containing Java keywords. An entry must be a
shared, parameterless `void` function with no type parameters.

Application output contains `classes/` and readable Java under `src/`, with
separate owners for source declarations. Package the whole class directory.
The compiler never overwrites an existing destination, including a destination
created during publication. Choose a new `--out` path for another compilation.
Application output includes Java helper classfiles patched into the same module.
Supply external module dependencies when running it.

The classpath launch above works for a regular JAR. To launch with `java -jar`,
the JAR manifest must also supply a `Class-Path` containing the runtime and any
other dependencies. `java -jar` does not use a separate `-cp` option.

## Packages and source batches

List every source file explicitly. `--source-root` derives packages from each
file's parent directory; a source below `helper/` belongs to package `helper`.
Select a packaged entry with `--entry package.name::run`. The API accepts the
same package identity in each `SourceUnit`.

An explicitly supplied `module.ceylon` declares a named application module.
Its directory must match the declared name beneath the source root. A batch can
contain several source modules with explicit imports between them; select the
entry from the application module. Descriptors pass through to the frontend and
code generator. Dependencies remain explicit local inputs; a module descriptor
does not cause a network lookup.

Source order does not determine declaration visibility within the batch.
Classes, interfaces, objects and functions can refer to declarations in the
other supplied files and packages. Compile reusable declarations separately
when their clients must link to an existing artifact.

## Compile and use a source library

Library mode compiles an entryless source batch to a new `.jar`, retaining the
historical JVM metadata used by separately compiled Ceylon clients. It uses the
same transformer pipeline as application compilation.

The repository's package example can be compiled as a library and then a
separate application:

```powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root examples/packages --out build/helper.jar --language-runtime $language --java-dependency $common --java-dependency $model examples/packages/helper/answer.ceylon
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root examples/packages --out build/library-client --entry run --language-runtime $language --java-dependency $common --java-dependency $model --java-dependency build/helper.jar examples/packages/run.ceylon
java -cp "build/library-client/classes;build/helper.jar;$runtime" run_
```

The application prints `42`. Supply the library at both compile time and run
time. Java clients can also call its public historical JVM surface. For example,
the source function above is `helper.answer_.answer()` in Java. Java clients
must follow historical boxing and generic signatures: optional `String?`
values use `ceylon.language.String`, while a required `String` commonly uses
`java.lang.String`. Generic declarations can have leading reified type-descriptor
parameters. Inspect public signatures with `javap` when writing a Java observer.

## Self-describing modules

A declared module is compiled by stock javac as a named Java module. Its JAR
contains `module-info.class`, its Ceylon descriptor and Maven descriptors at
`META-INF/maven/<group>/<artifact>/{pom.xml,pom.properties}`. Shared packages are
exported; imports become `requires`, shared imports `requires transitive`, and
optional imports `requires static`. Java dependencies use their actual Java
module names. JDK aliases such as `java.jdbc` map to `java.sql`.

The runtime, SDK and application JARs work on either path. For a compiled module
`demo.app` with main class `demo.app.run_`, package its whole `classes/` directory,
then run it with all resolved dependencies supplied explicitly:

```powershell
java -cp "build/demo.app.jar;build/dependency.jar;$runtime" demo.app.run_
java -p "build/demo.app.jar;build/dependency.jar;$runtime" -m demo.app/demo.app.run_
```

A library batch containing several declared modules also writes individual JARs
under `<output.jar>.modules/`; an application batch puts them under `modules/`.
The compile result lists those artifacts. Supply the individual JARs on the
module path; the aggregate output remains usable on the classpath. Source batches
without a module descriptor remain unnamed, including libraries compiled from
such sources.

Default coordinates split the last segment (`com.example.foo` becomes
`com.example:foo`). An explicit group with no artifact preserves the historical
full module artifactId (`org.ceylon-lang:ceylon.collection`); an explicit artifact
wins. Poms include JVM dependencies and optional flags, omit JDK/internal checker
inputs, and preserve the implicit language dependency.

User packages open reflectively to the language metamodel and reflection model.
The first metamodel query discovers and registers the local module graph; these
plain Java launches need no registration code or launcher. On the module path,
discovery uses resolved boot-layer descriptors and Ceylon metadata. On the
classpath it finds `module_` metadata in JARs and class directories. Java
artifacts use the same descriptor, Maven and automatic-module identities as the
compiler. Local manifest `Class-Path` entries are honored; nothing is fetched.
Anonymous Ceylon classes share the historical default module.

Hosts can install a graph before the first query to take explicit control:

```java
import org.eclipse.ceylon.model.loader.RuntimeModuleGraph;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;

var graph = RuntimeModuleGraph.read(localPaths, applicationClassLoader);
Metamodel.registerModuleGraph(graph);
```

The graph can also contain host-created `RuntimeModuleGraph.Registration`
records with artifact inventories, dependencies, aliases and classloaders.
`Metamodel.loadModule` remains the lower-level single-module API. A deliberate
`Metamodel.resetModuleManager()` clears existing models before a host replaces
the graph. Explicit setup suppresses automatic discovery. Separate module layers
and multiple versions remain deferred.

Ceylon `service` declarations publish standard `META-INF/services` resources
and JPMS `uses`/`provides` directives. The metamodel uses ordinary Java service
loading and retains Ceylon's reified type filtering.

## Java dependencies and execution behavior

Repeat `--java-dependency` for local class directories and JARs. These inputs are
indexed and checked before compilation and rechecked before publication. Source
batches consume their classfile models, including Ceylon metadata in libraries.
Default batches use Java inputs as a classpath; named modules retain their
module imports. Annotation processors and ambient compiler classpaths are not
used to compile generated Java.

The execution suite covers arithmetic and text, nullable and union values,
classes and interfaces with inheritance and defaults, generic and curried
callables, bound method references, tuple/sequence operations, comprehensions,
iteration, native language values, assertions, exceptions and resource cleanup.
These operations execute against the source-built runtime. Iterator creation and
first pull can therefore occur at different times for different runtime views.

Stack traces from compiled Ceylon declarations use the original `.ceylon`
basename and source line, including class methods, callables and compiler helper
frames. This applies to applications launched from classes or JARs and to source
libraries; generated Java remains available under the application output's `src/`.

A Java method's unchecked null result must be explicitly transported through an
optional Ceylon type when null is intended. A nominally non-null result can cause
a runtime null assertion. Generic method calls and explicitly applied references
are supported; first-class generic function values are rejected by the inherited
JVM frontend. For example, use `Float.max<Null>` for a monomorphic reference.

The full legacy corpus still has unsupported cases. Current compatibility work
includes remaining Java interop and separate-compilation edges, generic/local
helpers and runtime metamodel integration. Passing typechecking alone does not
guarantee successful JVM generation. See [STATUS](../../STATUS.md) for measured
coverage. The runtime is built from the copied original language sources.

## Selected SDK libraries

Build the copied 1.3.4 SDK sources as ordinary local JARs:

```powershell
.\gradlew.bat :jvm:sdkModules --offline
```

This compiles `ceylon.collection`, `ceylon.buffer`, `ceylon.file`, `ceylon.io`,
`ceylon.math`, `ceylon.numeric` and `ceylon.interop.java`, in dependency order.
The sources are under `jvm/src/test/resources/sdk-source`; normal builds never
read an SDK checkout. The task uses the source-built runtime and javac’s JDK 25 platform model,
including stock javac for interop.java's Java helpers. It runs no SDK test suites.

Outputs are `jvm/build/sdk/<module>/<module>.jar`. Pass the required JARs and
their SDK dependencies through repeated `--java-dependency` arguments, at
compile time and on the runtime classpath or module path. `jvm/build/sdk/inputs.tsv` records
the exact local files, versions and direct SDK dependencies; the runners add
their transitive closure explicitly. This is a build fixture manifest. Corpus and CLI acceptance tasks build these
inputs automatically. Requests for collection 1.3.0 or interop.java 1.2.0 are
not substituted with these 1.3.4 artifacts.

Library compilation captures stock javac output directly into the JAR, retaining
case-distinct public owners such as file's `parseUri` and `parseURI` even on
Windows. Generated Java remains plain Java; the optional ClassFile transform
still changes only debug information. The seven SDK acceptance programs run
on both paths (and as manifest-linked executable JARs).

The optional SDK test acceptance task also source-builds `ceylon.test` and runs
collection's original 364 tests on both classpath and module path:

```powershell
.\gradlew.bat :jvm:sdkCollectionSuite --offline
```

Its copied `ceylon.test` drops the obsolete JBoss/runtime loader dependencies;
tested modules come from the registered local graph. Results and logs are under
`jvm/build/sdk-collection-suite`.

## Diagnostics and API

The CLI writes source diagnostics to stderr as
`path:line:column: error|warning: message`. Positions are one-based UTF-16;
unknown positions use `?`. Source failures publish no application. Internal
code-generation or javac failures retain a staging directory with emitted Java
for diagnosis. Exit codes are 0 for success/help, 1 for source errors, 2 for
invalid inputs or I/O, and 3 for internal/bootstrap failures.

`org.eclipse.ceylon.fenix.jvm.CeylonJvmCompiler` is the compiler API:

- `compile(List<SourceUnit>, JvmCompileOptions)` publishes an application.
- `compileLibrary(List<SourceUnit>, JvmLibraryCompileOptions)` publishes a JAR.

Application options supply `EntryPoint`, output directory, `JavaDependencyInputs`
and the language runtime path. Library options supply the JAR path, Java inputs
and runtime path. `JvmCompileResult` reports success, diagnostics, the application's
main class and artifacts. Failed source results have no main class or artifacts;
library results have no application entry.

Inputs/results are snapshots and each invocation owns fresh frontend models.
An embedding caller can add a build-tool identity to any local artifact
with `new JavaDependencyInputs(paths, Map.of(path, new JavaDependencyInputs.ModuleIdentity(name, version)))`.
This associates an exact local file or class directory with a module name/version;
it performs no lookup. Every artifact also advertises its Ceylon `@Module` name,
all `META-INF/maven/**/pom.properties` coordinates, and its Java module name
(from `module-info.class`, `Automatic-Module-Name`, or the JAR filename).
Imports match any advertised identity at its recorded version. A `maven:` import
prefix is accepted and ignored. Ceylon metadata selects the Ceylon model even
when the import uses coordinates; other artifacts use Java interop.

For named source modules, a dependency is visible when directly imported or
re-exported by an imported module. Ceylon `shared import` and Java
`requires transitive` re-export dependencies. Local pom dependencies are recorded
as non-shared edges; supplying their JARs alone does not expose their packages
to consumers. Only explicitly supplied inputs are inspected, with no parent-pom,
repository or remote resolution. Default-module source batches retain their
explicit-classpath behavior.
There is no concurrent API guarantee. Invalid arguments throw
`IllegalArgumentException`, I/O throws `IOException`, and internal failures
propagate as exceptions.
