# Ceylon Fenix

Ceylon Fenix is a revival and modernization of Ceylon: preserve its language
semantics and reuse proven compiler code with modern toolchains. Applications
use ordinary class directories and JARs, with explicit local dependencies.
There is no automatic Ceylon repository lookup, `.car` requirement, JBoss Modules
or forked Java compiler.

The maintained compiler suite runs with one offline command (after dependencies
are provisioned):

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

This freshly executes behavior, real CLI and packaging tests. A required clean
offline check already executes the full suite and counts as the timed completion
run. For focused feedback, see the
[development validation guide](docs/usage/development-feedback.md).

## Current capabilities

Ceylon Fenix parses Ceylon syntax, typechecks explicit source batches and compiles
an executable subset to JVM class directories and JARs. Supported features include:

- Original Number magnitude/sign/compare defaults on exact source witnesses,
  including all seven formals and inherited arithmetic/order clients; see
  [the Number contract](specs/029-number.md).
- Original Numeric/Invertible/Multiplicable/Summable on concrete source classes,
  all six numeric operators, inherited subtraction and original plus/times clients
  with exact closed source witnesses; see [the Numeric contract](specs/028-numeric-hierarchy.md).
- Practical signed Integer and binary64 Float arithmetic, numeric members and local
  updates, plus original generic plus/times and the four numeric protocol views
  for these native witnesses; see [the numeric contract](specs/030-practical-numbers.md).
- Source-produced `Iterator<E>` / `{E*}` streams with nullable scalar elements,
  Finished narrowing, original `any`/`every`/`count`, and seventeen selected
  Iterable defaults including lazy mapping, filtering and coalescing, fold,
  length bounds, element access and search. [Source streams](docs/usage/jvm-execution.md#source-streams)
- Integer, Float, Boolean and String operations; functions and recursion; local variables,
  assignment, if/while control flow, bounded integer-literal range loops and
  short-circuit Boolean operators.
- Nullable text, `exists` snapshots, lazy scalar/text conditional expressions,
  text defaulting, string templates and Unicode text.
- Explicit local Java dependencies and static utility calls with
  long/boolean/String parameters and long/boolean/String/void results, including
  effects and exceptions.
- Source classes, immutable scalar/reference properties, ordered instance
  initialization and private mutable state; interface dispatch, inherited methods
  and computed getters, exact refinements and single-parent interface chains.
- Generic transport and invariant containers for non-null source references and
  String, plus covariant producer interfaces with substituted result dispatch.
- Required-arity callable values, top-level and bound method references, indirect
  invocation, immutable capture, generic callbacks and required curried top-level
  functions, including explicit closed generic function references.
- Source-object reference identity with `===` and checked `Identifiable`
  parameters; top-level singletons and enumerated bases with optional literal
  String state, an exact-base formal property and checked `.string` dispatch.
- Unchanged original `ceylon.language` implementations: `not`, `and` and `or` on
  non-null source references and String; `identical` on source objects; and the
  `Finished` unit with its singleton value and string getter; the whole
  `Comparison` unit with its three original reversed getters and stored labels;
  the whole `Comparable` unit with four Boolean defaults on direct concrete
  self-applications such as `Comparable<Rank>`; original `increasing`,
  `decreasing`, `smallest` and `largest` on these exact source-class types,
  preserving virtual equality/ordering and the selected input's identity;
  `byIncreasing`/`byDecreasing` with exact closed projections, and `identity`
  for non-null source references and String.

The checker understands more Ceylon than the executable subset. Parsing does not
perform typechecking; typechecking does not generate code. The full original
language-library runtime, general Java loading and full language execution are
not yet supported. See [JVM execution](docs/usage/jvm-execution.md#current-behavior)
for detailed limits and runnable examples, [PLAN.md](PLAN.md) for current work
and open decisions, and the [project history](docs/history/README.md) for
implementation records, validation and reviews.

## Quick start

Install a local **JDK 25** and select it with `JAVA_HOME` and `PATH`.
Run these PowerShell commands from the **ceylon-fenix project root**:

```powershell
java -version
.\gradlew.bat check :cli:prepareCompiler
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
| Build the JDK 25 language slice, call it from Java, or link it to a Ceylon application | [Standalone language-library slice](docs/usage/jvm-language-library.md) |
| Supply Java dependencies; text effects and nullable reads | [Java interop](docs/usage/java-interop.md) |
| Current status, approved next action and unresolved decisions | [Implementation plan](PLAN.md) |
| Historical commands, results, reviews and approvals | [Project history](docs/history/README.md) |
| Project rules and source preservation | [AGENTS.md](AGENTS.md) |
| Imported source inventory, provenance and adaptations | [IMPORTS.md](IMPORTS.md) |

Exact execution contracts and investigations live in [specs/](specs).
Generated files, applications, caches and validation logs belong under ignored
build directories. Read the relevant usage guide for command options and limits.
