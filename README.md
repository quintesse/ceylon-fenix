# Ceylon Fenix

Ceylon Fenix is a revival and modernization of Ceylon: preserve its language
semantics and reuse proven compiler code with modern toolchains. Applications
use ordinary class directories and JARs, with explicit local dependencies.
There is no automatic Ceylon repository lookup, `.car` requirement, JBoss Modules
or forked Java compiler.

The maintained compiler suite runs with one offline command (after dependencies
are provisioned):

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

This freshly executes behavior, real CLI and packaging tests; a required clean offline check already
executes the full suite and counts as the timed completion run. Historical milestone gates are retired. For focused feedback, see the
[development validation guide](docs/usage/development-feedback.md).

## Current capabilities

Milestones 1–20 are closed after independent review. Syntax parsing, source-batch
typechecking and bounded JVM applications work today, including scalar operations,
explicit Java utility calls, nullable text, bounded integer loops, source classes,
immutable scalar properties, formal-interface dispatch, direct inherited interface
methods, inherited expression-bodied scalar interface getters and exact class
overrides. M10 is closed within the approved direct scalar-getter scope.
M11 adds single-parent interface chains, exact interface actuals and transitive
reference upcasts; validation and independent review are complete with no actionable findings.
M11 is closed within the approved single-parent interface-chain scope.
M12 adds bounded lazy scalar/text conditional expressions, text defaulting and
expression-local text narrowing. M12 is closed after independent review within
[spec 012](specs/012-conditional-expressions.md), including verification of the
logical-chain lowering performance fix.
M13 adds bounded reference-valued properties, reference-only generic transport
functions and invariant containers, plus covariant producer interfaces with
substituted dispatch and result-only bridges. Its erased representation is private
to generated applications; Integer/Boolean generic arguments and broader generic,
bridge and runtime-library families remain excluded. M14 adds bounded ordered
instance initialization and private mutable state; shared setters and late/global/
object initialization remain excluded. M15 implements closed required-arity callable values,
top-level/bound method references, immutable capture and indirect invocation;
M15 is closed after independent review within the bounded scope of spec 015. See [callable usage](docs/usage/jvm-execution.md#current-behavior) and [implemented JVM usage](docs/usage/jvm-execution.md#current-behavior).

M16 adds reference-only generic callbacks, immutable generic capture and required
curried top-level functions. See [usage and class/JAR commands](docs/usage/jvm-execution.md#current-behavior).
M16 is closed after independent review. Its execution fixtures are synthetic.

M17 implements the original unchanged `ceylon.language::not` body for M16's
non-null source-reference arguments. See [usage and a runnable predicate
example](docs/usage/jvm-execution.md#original-predicates-and-text-transport).
M17 is closed after independent review within the bounded scope of spec 017.
M18 is closed and adds unchanged original `and`/`or` execution on that reference
domain; see [usage](docs/usage/jvm-execution.md#original-predicates-and-text-transport).
M19 extends existing generic transport and all three
original predicates to non-null String, including boxes, producer dispatch,
callbacks and immutable capture. Java text requires non-null proof before entering
a generic slot, for example an `exists` snapshot. See
[String transport usage](docs/usage/jvm-execution.md#original-predicates-and-text-transport).
M19 is closed after independent review within spec 019.

The checker understands more Ceylon than the executable subset. Parsing does not
perform typechecking; typechecking does not generate code. The original language
library runtime, general Java loading and full language execution are not yet
supported. See [PLAN.md](PLAN.md) for current work and exclusions, and
[JVM execution](docs/usage/jvm-execution.md#current-behavior) for
the implemented boundary and runnable examples.

## Quick start

Install a local **JDK 25** and select it with `JAVA_HOME` and `PATH`.
Run these PowerShell commands from the **ceylon-fenix project root**:

```powershell
java -version
.\gradlew.bat check :cli:prepareCompiler
java --class-path "cli/build/parser/lib/*" cli/parse.java examples/hello.ceylon
java --class-path "cli/build/parser/lib/*" cli/typecheck.java examples/hello.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/squares-app --entry run examples/jvm/squares.ceylon
java --class-path build/squares-app/classes org.eclipse.ceylon.fenix.generated.Program
```

The application prints `sum of squares: 55`, `true`, `-2` and `-1` on separate
lines. Choose a fresh `--out` directory on subsequent runs; compilation never
replaces existing output. To package the generated application:

```powershell
jar --create --file build/squares-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/squares-app/classes .
java -jar build/squares-app.jar
```

Gradle **9.2.1** is pinned. After build dependencies are provisioned, add
`--offline` to Gradle commands. Compiler execution uses the five staged local
JARs and explicit inputs; it needs no Ceylon installation. `:cli:prepareCompiler`
and `:cli:prepareParser` use the same staging directory. Windows/Temurin 25 is
the tested platform; on Unix use `./gradlew`, but Unix execution is not verified.

## Detailed documentation

| Need | Read |
| --- | --- |
| Build, stage or relocate the CLI; parse files; inspect syntax | [Building and parsing](docs/usage/build-and-parser.md) |
| Check explicit source batches; packages, diagnostics, AST/type reports and API | [Typechecking](docs/usage/typechecking.md) |
| Compile/run/package applications; source objects, loops, output and API | [JVM execution](docs/usage/jvm-execution.md) |
| Supply Java dependencies; text effects and nullable reads | [Java interop](docs/usage/java-interop.md) |
| Current status, approved next action and unresolved decisions | [Implementation plan](PLAN.md) |
| Historical commands, results, reviews and approvals | [Milestone history](docs/history/README.md) |
| Project rules and source preservation | [AGENTS.md](AGENTS.md) |
| Imported source inventory, provenance and adaptations | [IMPORTS.md](IMPORTS.md) |

Exact execution contracts and investigations live in [specs/](specs).
Generated files, applications, caches and validation logs belong under ignored
build directories. Read the relevant usage guide for command options and limits.

M20 adds source-object `===` and the unchanged original `identical` through ordinary
calls with checked Identifiable parameters. See [identity usage](docs/usage/jvm-execution.md#source-object-identity).
The [stringification fix passed independent verification](docs/history/milestone-20-reference-identity.md#2026-11-16-independent-verification-of-the-p2-fix). M20 is closed within the approved scope of spec 020.
