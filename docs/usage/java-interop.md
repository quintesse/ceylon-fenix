# Explicit Java utilities and nullable text

Run every command from the **ceylon-fenix project root**, not this directory.
[Quick start](../../README.md) · [Current plan](../../PLAN.md) · [History](../history/README.md)

Select JDK 25 and stage the compiler as described in [building and parsing](build-and-parser.md).

## Explicit local Java utility calls

`typecheck.java` and `compile.java` accept repeatable `--java-dependency <jar-or-class-directory>`. Each option supplies one local root. The compiler launch classpath still contains only its five JARs; dependencies must be supplied separately again when running the application. `parse.java` stays syntax-only and has no dependency option.

The supported owners are public final top-level nongeneric Java utility classes directly extending Object, with no interfaces and only public static nonnative methods accepting exact `long`, `boolean` or `java.lang.String`, and returning exact `long`, `boolean`, `java.lang.String` or `void` (specs 005/006). Every public/protected nonconstructor member is checked, even unused methods. Overloads, fields, instance methods, nested types, other signatures, throws clauses and JavaBean/reserved names are rejected. Only explicit class imports (including aliases) and direct calls are admitted; Java types, construction, callable values, wildcard/static imports and metamodel uses are outside this boundary. Private implementation members remain private. See [spec 004](../../specs/004-java-interop.md) for the exact naming and admission rules.

For the ordinary javac-built `demo.Numbers` fixture, from the project root (choose fresh output directories on reruns):

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$trial = 'build/java-example'
New-Item -ItemType Directory -Force "$trial/dependency" | Out-Null
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$trial/dependency" specs/experiments/004-java-interop/fixtures/demo/Numbers.java
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$trial/numbers.jar" -C "$trial/dependency" .
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/dependency" specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/dependency" --out "$trial/dir-app" --entry run specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/dir-app/classes;$trial/dependency" org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/numbers.jar" specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/numbers.jar" --out "$trial/jar-app" --entry run specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/jar-app/classes;$trial/numbers.jar" org.eclipse.ceylon.fenix.generated.Program
```

Both application launches print `42`. Dependencies are not copied into application output. An application JAR can be packaged using ordinary `jar --create --file app.jar -C <app>/classes .`, then launched with `java -cp "app.jar;<dependency roots>" org.eclipse.ceylon.fenix.generated.Program`. Use `:` as the classpath separator on Unix. Omitting runtime roots produces the JVM's linkage error; private bytecode/resource dependencies are not a statically checked runtime closure.

Compilation reserves the exact binary name `org.eclipse.ceylon.fenix.generated.Program`. A dependency defining it, even as an unimported helper, fails with a structured dependency-input diagnostic and exit 2 before emission/publication. Other supported classes in that package remain usable. Generated local/parameter/function names use `$bN` to avoid shadowing admitted Java package names.

The API adds `CeylonTypechecker.check(sources, JavaDependencyInputs)` (throws IOException), `TypecheckResult.javaBindings()`, and a three-argument `JvmCompileOptions(entry, output, dependencies)`. Existing overloads/constructors retain empty-dependency behavior. Bindings use declaration identity and immutable physical targets, with fresh Java and language models per invocation. Java Object maps to the genuine Ceylon Basic; exact long/boolean use Integer/Boolean with no boxed conversion. String formals use the real optional bootstrap String type with its Java carrier; void uses Anything plus declared-void.

Inputs are canonicalized and fully indexed before analysis. Duplicate/overlapping roots, duplicate binaries, exact source/binary package collisions, malformed/unsupported classfiles, reserved platform/bootstrap packages, manifest Class-Path, multi-release layouts, module descriptors and recognizable Ceylon metadata fail as input errors (exit 2). Unsupported owners/uses and missing signature references are source-located errors (exit 1). Internal failures remain exit 3; no failed compilation publishes an application. No JDK declarations become visible to user Ceylon code. Both javac tasks use release 25, explicit classpath and empty source/module/processor paths, with processors disabled. No source discovery, repository lookup, download, dependency classloading or loading-time initialization occurs.

Reproduce production acceptance, including copied distributions, separate runtime linkage, Boolean/alias calls, hostile processors, hidden-source controls, manifest rejection and Windows locked/reparse inputs:

```powershell
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The first script performs the full clean offline regression. The second stages incrementally and records production CLI probes under `build/acceptance-java-interop/`; it never invokes the experimental translator. Windows/JDK 25 is the validated platform. Other platforms, OS-enforced network denial, general Java/JDK interop, JPMS, named Ceylon modules and a reusable Ceylon binary ABI remain unestablished. Independent Milestone 4 review passed; see the [M4 record](../history/milestone-04-java-interop.md), section 4.7. The publication fix has separately passed independent review; see the [M3 record](../history/milestone-03-jvm-execution.md), section 3.13.





## Java text arguments and effects

[Milestone 5](../../specs/005-java-text-effects.md) added String parameters and void results to the explicit utility boundary. [Milestone 6](../../specs/006-nullable-text-results.md) extends it with String results and bounded nullable text. Scalar Strings pass directly to Java, including literals, templates, source-function results and locals. Java results may be discarded. Void calls execute in statements and declared-void expression bodies; they cannot supply executable values.

Unannotated Java String parameters are modeled as `String?` and now accept nullable text and null at execution. A String result retains the genuine String model with unchecked-null state. It can flow into `String?` storage/parameters/results or Java String arguments, or through `exists` narrowing. Non-null declarations/assignments, non-null source arguments/results, print, templates and operators reject possibly-null text before javac, explaining that nullable storage or exists narrowing is required. Ordinary typechecking may still accept these fence-requiring uses. No implicit null fence or null-to-text conversion is added.

For owners with any String parameter or result, raw annotations on the owner/package and on String-bearing methods, parameters or type uses are unsupported, even when annotation classes are absent. Primitive-only annotation behavior is unchanged. Constructors, instance methods, fields, callable values, JDK imports and the remaining spec 004 exclusions remain.

A caller-supplied façade can write computed text. From the project root with the JDK selected as above (use a fresh application output directory on reruns):

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$trial = 'build/java-text-example'
New-Item -ItemType Directory -Force "$trial/dependency" | Out-Null
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$trial/dependency" examples/java-text/demo/Reports.java
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$trial/reports.jar" -C "$trial/dependency" .
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/reports.jar" examples/java-text/report.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/reports.jar" --out "$trial/app" --entry run examples/java-text/report.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/app/classes;$trial/reports.jar" org.eclipse.ceylon.fenix.generated.Program
Get-Content "$trial/report.txt"
```

Only the separate application launch writes `build/java-text-example/report.txt`, containing exact UTF-8 `total: 42` without a trailing newline. The façade owns I/O and exceptions. Dependencies remain separate runtime inputs; argument evaluation is once in source order, short circuiting is preserved, and JVM exceptions propagate without compiler wrapping.

The physical `JavaStaticTarget` record uses `JavaParameterKind { LONG, BOOLEAN, STRING }` and `JavaResultKind { LONG, BOOLEAN, STRING, VOID }`, with descriptor agreement checked at construction. M6 adds STRING to the public result enum: rebuild Java clients and update exhaustive switches. The high-level checker/compiler overloads, options and CLI syntax are unchanged.



## Nullable text reads and narrowing

The [nullable-text example](../../examples/nullable-text/run.ceylon) reads an optional file through an explicitly supplied façade, writes present text, and consumes repeated reads until null. `if (exists text)` and `if (exists captured = expression)` test one snapshot; a while initializer runs once per test, including the final null result. A capture of a mutable variable keeps its snapshot after reassignment. The frontend rejects shorthand narrowing of a mutable variable; use a new binding.

Verified PowerShell commands from the project root, with a fresh application output directory:

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$trial = 'build/nullable-text-example'
New-Item -ItemType Directory -Force "$trial/dependency" | Out-Null
[IO.File]::WriteAllText((Join-Path $PWD "$trial/input.txt"), 'hello')
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$trial/dependency" examples/nullable-text/demo/Text.java
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$trial/text.jar" -C "$trial/dependency" .
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/text.jar" examples/nullable-text/run.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/text.jar" --out "$trial/app" --entry run examples/nullable-text/run.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/app/classes;$trial/text.jar" org.eclipse.ceylon.fenix.generated.Program
Get-Content "$trial/output.txt"
```

The application prints `first` and an empty line, and writes exact UTF-8 `read: hello` without a trailing newline. With the input absent, it prints `No text` before the repeated-read output. Checking and compilation perform no façade I/O. Java owns resource lifetime, exceptions and null argument consequences; runtime dependency roots remain separate. Nullable text uses Java String references and null, with no new runtime artifact.

String? supports initialized immutable/mutable locals, inferred optionals and unchecked String copies, required source parameters, explicit source results, forwarding, assignment and returns. Successful exists bindings permit scalar operations. Optional Integer/Boolean, explicit Null/Nothing declarations, standalone inferred null locals, arbitrary unions, negated/multiple conditions, assert/is/nonempty, default/conditional expressions, safe navigation and general iteration remain excluded.




## Acceptance and evidence

The interop runner above also covers Java text/effects. After staging, reproduce
nullable-text acceptance with:

```powershell
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
```

M4–M6 are closed after independent review. Historical commands, counts and limits
are in the [M4](../history/milestone-04-java-interop.md), [M5](../history/milestone-05-java-text-effects.md) and [M6](../history/milestone-06-nullable-text.md) records.
