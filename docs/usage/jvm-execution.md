# JVM applications, source objects and loops

Run every command from the **ceylon-fenix project root**, not this directory.
[Quick start](../../README.md) · [Current plan](../../PLAN.md) · [History](../history/README.md)

Select JDK 25 and stage the compiler as described in [building and parsing](build-and-parser.md).

## Bounded scalar JVM applications

`compile.java` consumes the same explicit source batch and embedded language bootstrap as the checker, then applies the stricter [Milestone 3 admission contract](../../specs/003-jvm-scalar-execution.md). The separate `jvm` subproject checks original syntax, lowers fresh typed trees using declaration identity into scalar and source-reference operations, emits Java source, and invokes the standard JDK JavaCompiler API. The parser and semantic phases are unchanged. No compiler dependencies or Ceylon runtime are required by the generated application.

Supported execution includes Integer, Boolean, String and bounded nullable text (`String?`); explicitly typed top-level functions (including recursion), required parameters, initialized locals, mutable-local assignment, return, Boolean if/else and while, one positive text `exists` condition, direct bounded integer-literal range loops, nearest-loop break/continue, the specified scalar arithmetic/comparison/logical operators, String templates, and scalar print. Built-in annotations/constants/types/print and import aliases use resolved declaration identity. The entire supplied batch must be admitted, including unused code. Bounded source classes, formal interfaces, instance members and reference-only generics are supported as described below. Tuples, collections, other optional types, general member access, closures, generic members, other control structures and all other excluded syntax receive diagnostics. `typecheck.java` retains its broader semantic scope.

Use the verified JDK explicitly. These commands run from the project root on PowerShell:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/squares-app --entry run examples/jvm/squares.ceylon
java --class-path build/squares-app/classes org.eclipse.ceylon.fenix.generated.Program
jdeps --print-module-deps build/squares-app/classes
jar --create --file build/squares-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/squares-app/classes .
java -jar build/squares-app.jar
```

Both executions print `sum of squares: 55`, `true`, `-2`, `-1` on separate lines. `jdeps` reports `java.base`. `examples/hello.ceylon` also compiles with `--entry run` and prints `Hello`. Choose a new output directory on subsequent compiles: the compiler refuses an existing file or directory and does not merge or replace its contents. `:cli:prepareCompiler` aliases the existing shared five-JAR staging task; `:cli:prepareParser` remains available.

CLI syntax:

```text
compile.java --out <new-directory> --entry <function-or-package::function>
             [--source-root <directory>] [--java-dependency <jar-or-class-directory>]... <file.ceylon>...
compile.java --help
```

The entry must be a shared, top-level, declared-void function with one empty parameter list. `run` selects the default package; `demo::run` selects package `demo`. Entry names use logical, normalized declaration names. Input/source-root rules and strict UTF-8 reading are shared with `typecheck.java`; the compiler never searches for files or dependencies. `--out`, `--entry` and `--source-root` are accepted once; `--java-dependency` is repeatable. Exit codes are 0 for success/help, 1 for source/admission/entry/codegen errors, 2 for invalid invocation/input/output or I/O failure, and 3 for bootstrap/internal/backend failures. Diagnostics go to stderr; a successful compile prints the output path and exact main class on stdout. Applications are never executed during compilation.

The public API is `CeylonJvmCompiler.compile(List<SourceUnit>, JvmCompileOptions)` under `org.eclipse.ceylon.fenix.jvm`, using `EntryPoint` and returning `JvmCompileResult`. Inputs and result lists are snapshotted; each invocation owns its frontend models. There is no concurrency guarantee. Invalid inputs throw IllegalArgumentException, I/O failures throw IOException, and unexpected compiler failures propagate as internal exceptions. Failed source results have no main class, artifacts or published output.

Compilation validates the complete input batch and options before admission. Original-syntax admission collects lexer/parser/grammar diagnostics across every file, including mixed malformed/unsupported batches. An error at that boundary returns those diagnostics plus original-syntax admission errors without semantic analysis or language bootstrap; later semantic/typed-admission/entry diagnostics are unavailable in that case. Otherwise the checker parses fresh trees and supplies diagnostics once. The ordinary typechecker behavior is unchanged; no bootstrap ASTs or models are cached.

Publication occurs only after successful javac compilation in a private sibling staging directory. Output contains `src/org/eclipse/ceylon/fenix/generated/Program.java`, `classes/`, and `source-map.tsv` (generated line, Ceylon source, line, column). javac uses release 25, the validated explicit Java dependency classpath (empty by default), empty sourcepath/module path/processor path, `-proc:none` and `-implicit:none`. Internal javac rejection retains diagnostics, source and mapping in a marked staging directory outside the requested output. Ordinary source failures publish nothing, and destination races cannot replace an existing output.

Integer literals are checked exactly with BigInteger, including the immediate decimal negative minimum special case. Operations use Java long wraparound, truncating division and signed remainder. String equality uses value equality; ordinary concatenation and templates use readable Java `+` expressions with scalar operands in source order and preserved numeric grouping. Large constant text uses a StringBuilder fallback to avoid javac constant-pool/concat-recipe limits. Generated string literals keep printable text readable, including Unicode. Quotes, backslashes, controls, format/line-separator characters and unpaired surrogates are escaped while preserving their values, including literal backslash-u text. A single literal segment over **60000 modified-UTF-8 bytes** is explicitly rejected as a backend size limit; the large-concatenation fallback prevents oversized folded constants. Nonconstant Boolean barriers preserve Ceylon flow behavior across Java reachability checks; nonvoid functions have a defensive unreachable epilogue after frontend flow validation.

Reproduce clean implementation acceptance (including class-directory execution, ordinary executable JAR packaging, java.base inspection and Windows sharing-denied input):

```powershell
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Evidence stays under `build/acceptance-jvm`; generated applications stay under `build/`. Tests additionally use copied distributions, fresh homes, removed ambient Java option overrides, timeout-bounded execution, a hostile annotation processor, source and entry failures, output races and injected internal failures. See the [M3 record](../history/milestone-03-jvm-execution.md) and spec 003 for observed counts/results. Windows/JDK 25 is the tested platform; OS-enforced network denial, other platforms, Ceylon runtime stack traces/debugger mappings, a permanent backend and reusable binary ABI remain unestablished. This produces closed applications and makes no legacy binary-compatibility claim.



## Bounded source objects

[Milestone 8](../../specs/008-reference-objects.md) introduced top-level non-generic concrete
classes, required positional construction, shared immutable Integer/Boolean/non-null
String constructor properties, expression-bodied computed scalar getters, and required
instance methods. Source interfaces support formal dispatch, implemented methods/getters and the
single-parent chains described below.
Non-null source references may pass through initialized locals, mutable-local assignment
and source function/method parameters/results; direct property reads and ordinary `this` use declaration identity.
Computed getters execute once per read, with receiver evaluation before arguments.
M13 subsequently admits non-null source-reference and in-scope type-parameter
property results under its bounded generic contract.

```powershell
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/label-app --entry run specs/experiments/008-reference-objects/candidate.ceylon
java --class-path build/label-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/label-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/label-app/classes .
java -jar build/label-app.jar
```

Both executions print `ready` and a newline. Include every nested classfile when packaging;
the application needs only `java.base`. Generated classes/interfaces are private application
implementation details. No language runtime or separately importable Ceylon binary is produced.
M13 subsequently adds the bounded generics and result bridges described below.
Superclass inheritance, multiple interface parents, diamonds, parameter bridges,
defaulted/sequenced arguments, mutable constructor parameters,
nullable objects, Object/Anything reference storage, object equality/stringification,
Java/unbound/constructor callable references, metamodels and Java instances remain excluded.
Closed source callable references and immutable capture are described under M15 below. Existing nullable-text
narrowing is required before possibly-null Java text enters non-null constructor state.

Reproduce object acceptance after staging with
`python specs/experiments/008-reference-objects/run.py --jdk <JDK-home> --m19-contract`.
For the existing scalar runner, `scripts/verify-jvm.ps1 -SkipBuild` reuses a just-completed
clean offline check/prepareCompiler run; omitting the switch still performs a clean build.
See the [M8 record](../history/milestone-08-reference-objects.md), §8.6 for implementation evidence and §8.7 for independent review and closure. M8 is closed within spec 008.

## Direct inherited interface methods

[Milestone 9](../../specs/009-interface-implementations.md) adds shared interface
method bodies: both overridable `shared default` methods and non-overridable
`shared` concrete methods. Classes inherit those methods directly and may provide
exact-signature `shared actual` implementations/overrides. Calls from inherited
bodies remain virtual on the actual receiver, including formal getters/methods
and another default overridden by the class. `this` returns that same object.
Multiple direct interfaces may have disjoint implemented/formal member sets.

Methods require explicit admitted results and one required positional parameter
list. Existing scalar/reference transport, nullable-text narrowing, loops, empty
void bodies, effects, evaluation order and short circuiting remain available.
`default` does **not** admit defaulted arguments, including unused declarations
or calls supplying every argument. Covariance/bridges and other spec exclusions
remain; bounded interface chains are described below.
The private application representation uses ordinary Java default methods;
it does not select a permanent library ABI or execute the original library.

The tracked four-file Greeter application uses package aliases, distinct class
implementations, a class override and an unrelated same-spelled interface.
From the project root, choose a fresh output path:

```powershell
$m9Sources = Get-ChildItem specs/experiments/009-interface-implementations/candidate -Recurse -Filter '*.ceylon' | Sort-Object FullName | Select-Object -ExpandProperty FullName
java --class-path 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/009-interface-implementations/candidate --out build/m9-greeter-app --entry app::run @m9Sources
java --class-path build/m9-greeter-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/m9-greeter-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m9-greeter-app/classes .
java -jar build/m9-greeter-app.jar
```

Both runtimes print the exact [21-line oracle](../../specs/experiments/009-interface-implementations/candidate.expected.txt).
Include all seven generated binaries in the JAR; the application needs only
`java.base`. Reproduce complete copied-distribution acceptance after staging:

```powershell
python specs/experiments/009-interface-implementations/production.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang' --m19-contract
```

The [M9 record](../history/milestone-09-interface-implementations.md#95-clean-regression-and-production-acceptance-2026-11-01)
contains exact validation, corrections and evidence. M9 is closed within spec 009.

## Inherited computed interface properties

The [M10 implementation](../../specs/010-interface-properties.md) admits shared,
expression-bodied Integer, Boolean and String getters in direct interfaces, with
or without `default`. Classes may provide exact `shared actual` getters or required
immutable constructor properties. Reads from inherited methods and other getters
dispatch virtually on the original object. Each executed source read evaluates
the getter again. Formal interface properties and M9 methods continue to work.
Block getters, nullable/reference results, mutable properties, setters, generics,
bridges and initialization remain excluded. M11 adds the bounded parent edges below.

After `:cli:prepareCompiler`, the exact four-file application can be run with:

```powershell
$m10Sources = Get-ChildItem specs/experiments/010-interface-properties/candidate -Recurse -Filter '*.ceylon' | Sort-Object FullName | Select-Object -ExpandProperty FullName
java --class-path 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/010-interface-properties/candidate --out build/m10-sized-app --entry app::run @m10Sources
java --class-path build/m10-sized-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/m10-sized-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m10-sized-app/classes .
java -jar build/m10-sized-app.jar
```

The two executions produce the [29-line oracle](../../specs/experiments/010-interface-properties/candidate.expected.txt).
The separate copied-distribution runner is
`python specs/experiments/010-interface-properties/production.py --jdk <JDK-home>`.

## Single-parent interface chains

[Spec 011](../../specs/011-interface-chains.md) extends the private application
representation with non-generic source interfaces having at most one parent.
Children may implement inherited formals or override defaults with exact
`shared actual` methods and scalar expression getters; adding `default` permits
further refinement. Non-default implementations remain non-overridable under
Ceylon rules. Class actuals, including immutable scalar constructor properties,
can refine inherited members at any depth. Calls through concrete, child and
ancestor views dispatch on the original object, including calls inside root bodies.

Reference initialization, assignment, arguments, returns and lexical `this` may
upcast transitively through admitted edges. Multiple class satisfaction requires
pairwise-disjoint source ancestor chains. Multiple interface parents, repeated
ancestors/diamonds (even empty, passive or explicitly resolved), re-abstraction,
nullable signature adaptations and parameter bridges remain excluded. M13 adds
checked generic parent substitution, out-interface upcasts and result-only bridges.
No library/runtime input, dependency discovery or permanent library ABI is added.
This demonstrates zero new complete unchanged original library implementation closures.

After staging, choose fresh output paths and run the canonical four-file application:

```powershell
$m11Sources = Get-ChildItem specs/experiments/011-interface-chains/candidate -Recurse -Filter '*.ceylon' | Sort-Object FullName | Select-Object -ExpandProperty FullName
java --class-path 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/011-interface-chains/candidate --out build/m11-chain-app --entry app::run @m11Sources
java --class-path build/m11-chain-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/m11-chain-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m11-chain-app/classes .
java -jar build/m11-chain-app.jar
```

Both forms produce the exact [25-line oracle](../../specs/experiments/011-interface-chains/candidate.expected.txt).
Include all ten generated binaries; the canonical application depends on `java.base`
only. Reproduce production acceptance with
`python specs/experiments/011-interface-chains/production.py --jdk <JDK-home>`.
The historical `run.py` expects M10 rejection and is not an M11 success gate.

## Bounded integer loops and transfers

`for (i in 1..6)` executes an inclusive Integer span. Descending and singleton
spans work too. Each endpoint must be an integer literal, optionally grouped and
with at most one unary `+` or `-`; the complete range may be grouped. Existing
decimal, hexadecimal, binary and immediate-negative-minimum rules apply.
After literal validation, the exact distance `abs(last-first)` must be at most
`Long.MAX_VALUE`. This limits endpoint distance, not iterations or execution time.

The iterator is immutable and scoped to its body. It may be inferred or explicitly
Integer-typed, including imported aliases of Integer. Broader carriers such as
Object are unsupported. `break;` and `continue;` target the nearest enclosing
range, Boolean while or positive-exists while loop. Continue advances a span once,
or starts the next while test/read; break prevents that advancement/test. The
final range endpoint is processed without advancing beyond it.

Dynamic/arithmetic bounds, stored/passed/returned ranges, general iteration,
Character spans, segments, `.by()`, destructuring, loop-else and labels remain
excluded. Unsupported forms fail before javac/publication, including unused code.

The [Records example](../../specs/experiments/007-bounded-loops/candidate.ceylon) uses
an [ordinary Java façade](../../specs/experiments/007-bounded-loops/fixture/demo/Records.java)
to skip absent/empty records and stop on `STOP`. Reproduce from the project root:

```powershell
pwsh -NoProfile -File scripts/verify-loops.ps1 -JdkHome $env:JAVA_HOME
```

The script stages and copies the compiler, builds directory/JAR dependencies,
checks and compiles the example, then runs classes and ordinary application JARs
in isolated working directories. Each prints exactly `written: 2` and `reads: 5`
on separate lines, and writes UTF-8 bytes `1:alpha\n3:beta\n` to `report.txt`.
Checking/compilation perform no façade effects. Runtime roots remain separate;
application output contains only generated application code and its source map.


M7 is closed after independent review. Loop counts and evidence are in the
[M7 record](../history/milestone-07-bounded-loops.md) and [acceptance notes](../../specs/experiments/007-bounded-loops/README.md).

## Lazy conditional expressions

[Spec 012](../../specs/012-conditional-expressions.md) adds lazy scalar/text
expressions throughout existing expression positions, including inherited getters,
arguments, arithmetic/templates, local initialization/assignment and loop conditions:

```ceylon
Integer score(Boolean ok) => ok then 7 else 9;
String caption(String? text) => if (exists text) then text else "missing";
String recover(String? text) => text else "fallback";
String? selected(Boolean ok) => ok then "present";
```

An if expression requires one Boolean or positive text `exists` condition and an
else arm. Results join Integer with Integer, Boolean with Boolean, or text with
text/null (String or String?). A paired `then/else` accepts non-null Integer,
Boolean or String then values; standalone `then` supports only String? results.
Reference-valued conditionals, optional numeric storage/defaulting, general unions,
multiple/negated/type/nonempty conditions, switch/let and safe navigation remain
excluded. Existing property and constructor carrier restrictions still apply.

Conditions and default left operands evaluate once. Only the selected arm or
needed fallback executes; `&&`/`||` retain their lazy right operands. Earlier
operands finish before later expression work, including receivers and constructor
arguments. While conditions reevaluate after each continue. Text exists bindings
refer to one snapshot in their frontend-defined scope; a shorthand binding's else
null view uses the same snapshot. Explicit redeclarations must obey the original
frontend's naming restrictions.

Unchecked Java String results remain physically nullable through branch joins.
Use nullable storage and explicit exists narrowing, or a non-null default, before
nonnull consumption. A nullable fallback keeps the result nullable. A nonoptional
text default left operand remains legal and retains the frontend warning.
No implicit null fence, conversion to empty text or additional runtime is introduced.

The canonical two-file application has been executed through Fenix and matches
its exact [26-line oracle](../../specs/experiments/012-conditional-expressions/candidate.expected.txt).
Choose fresh output paths, from the project root after staging:

```powershell
$m12Java = "$env:JAVA_HOME/bin/java.exe"
& $m12Java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/012-conditional-expressions/candidate --out build/m12-app --entry app::run specs/experiments/012-conditional-expressions/candidate/api/Caption.ceylon specs/experiments/012-conditional-expressions/candidate/app/run.ceylon
& $m12Java -cp build/m12-app/classes org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME/bin/jar.exe" --create --file build/m12-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m12-app/classes .
& $m12Java -jar build/m12-app.jar
python specs/experiments/012-conditional-expressions/production.py --jdk $env:JAVA_HOME
```

The app contains Program and two nested source types, needs only java.base and
runs without compiler JARs. Ordered regions use private local temporaries rather
than closure/helper binaries. This is compiler-prerequisite progress: no original
library implementation closure or permanent library ABI is established. See the
[M12 record](../history/milestone-12-conditional-expressions.md) for validation status;
M12 is closed after independent review within spec 012. The preserved planning runner and
handwritten Java prototype are separate baseline evidence, not production gates.

## Reference-only generics

[Spec 013](../../specs/013-generic-references.md) admits immutable required
constructor properties and formal/expression getters whose values are non-null
source references or in-scope type parameters. Top-level functions and invariant
classes may declare ordinary type parameters; interfaces may additionally declare
`out` parameters. Required positional calls support explicit or inferred arguments,
nested applications and forwarding. Concrete generic actuals must themselves be
admitted non-null source references or the language String type (M19). Integer, Boolean, Java/runtime types,
null, optionals, unions/intersections, tuples and callables cannot cross this
generic boundary.

The private generated representation emits one Java type/body per source declaration,
erases transported type parameters to `java.lang.Object`, and inserts checked casts
where a concrete source or String carrier is recovered. Logical invariance and covariance are
checked using frontend applied types and substitutions. Existing single-parent
chains may substitute parameters; covariant producer views upcast safely. Exact
refinements after substitution are required. A concrete result implementing an
erased Object-result slot uses javac's covariant result bridge. Parameter-carrier
adaptations and further covariant refinements remain excluded.

Run the unchanged canonical three-file candidate after staging, using fresh paths:

```powershell
$m13Sources = Get-ChildItem specs/experiments/013-generic-references/candidate -Recurse -Filter '*.ceylon' | Sort-Object FullName | Select-Object -ExpandProperty FullName
java --class-path 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/013-generic-references/candidate --out build/m13-app --entry app::run @m13Sources
java --class-path build/m13-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/m13-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m13-app/classes .
java -jar build/m13-app.jar
python specs/experiments/013-generic-references/production.py --jdk $env:JAVA_HOME --m19-contract
```

Class-directory and JAR execution produce the exact
[12-line oracle](../../specs/experiments/013-generic-references/candidate.expected.txt).
The application contains Program plus six source-type binaries, depends only on
`java.base`, and needs no compiler JARs at runtime. The historical `run.py` and
`ErasedPrototype.java` remain pre-implementation rejection and handwritten Java
representation evidence; they are not actual Fenix generic execution. M13 is
closed after independent review. It demonstrates compiler
prerequisites and zero complete unchanged original-library implementation closures.


## Ordered instance initialization and private state

[Spec 014](../../specs/014-instance-state.md) adds private retained required
constructor parameters, eager class-body immutable fields (private or shared),
and private eager `variable` fields. Explicit admitted types and inferred
`value`/`variable value` declarations work. Storage uses non-null Integer, Boolean,
String, source references/applied references and in-scope owner type parameters.
M13's generic restrictions still apply; an opaque T is transport-only.

Constructor arguments finish left-to-right before parameter binding and body
execution. Direct eager fields and initializer statements execute in lexical order,
once per instance; method and computed-getter declarations do not execute there.
Immutable fields keep snapshots; computed getters run on every read. Shared reads
retain virtual getter dispatch. Private stored reads and simple `=` statement writes
resolve by declaration identity on the owning instance, with an unqualified name
or explicit `this.member`. Other-receiver writes, assignment expressions, compound
assignment and updates remain excluded. A failed RHS leaves prior state intact.

Initializer statements use the existing calls/effects, Boolean or bounded text-exists
if/while, literal-range loops, nested locals and loop-targeted break/continue.
Existing lazy scalar/text regions preserve ordering and suppress untaken effects.
Frontend forward/definite-assignment/self-escape rules are unchanged. Initializer
return is explicitly rejected by backend admission (the retained frontend accepts
bare initializer return in some forms). No Java default field value is introduced
as a successful Ceylon initialization convention.

Use fresh output paths from the project root after staging:

```powershell
$m14Sources = Get-ChildItem specs/experiments/014-instance-state/candidate -Recurse -Filter '*.ceylon' | Sort-Object FullName | Select-Object -ExpandProperty FullName
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/014-instance-state/candidate --out build/m14-app --entry app::run @m14Sources
java -cp build/m14-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/m14-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m14-app/classes .
java -jar build/m14-app.jar
python specs/experiments/014-instance-state/production.py --jdk $env:JAVA_HOME
```

Both runs produce the unchanged [26-line oracle](../../specs/experiments/014-instance-state/candidate.expected.txt).
The application contains four binaries, requires only java.base and runs with no
compiler JARs. The private representation uses final immutable fields, ordinary
mutable fields and a constructor body; generic fields retain M13 Object erasure
and checked recovery casts. This is not a public library ABI.

Shared variable properties/setters, late/deferred fields, split parameter declarations,
nullable state, default eager properties, top-level/object/static initialization,
callable state, broader generics, library linking and automatic dependency discovery
remain excluded. M14 is closed after independent review; no unchanged original
library implementation closure is demonstrated. Historical investigation `run.py`
and its rejection results remain separate from `production.py` execution evidence.


## Required callables and immutable capture

M15 implements the bounded [spec 015](../../specs/015-callable-capture.md) scope;
independent review and milestone closure are complete within spec 015. A closed callable type
uses `R(P...)`, with one required positional list (including an empty list).
Parameters and results may be Integer, Boolean, String, a non-null admitted source
reference with closed type arguments, or another closed callable. For example:

```ceylon
Integer(Integer) offset(Integer amount)
        => (Integer n) => amount + n;
Integer inc(Integer n) => n + 1;
shared void run() {
    value f = offset(2);
    value g = inc;
    print(f(3));
    print(g(3));
}
```

This prints 5 and 4. Expression/block anonymous functions, top-level function
references and bound shared source method references work as local values,
required method/function arguments and results. Callable local reassignment
requires the exact logical signature; sharing an erased Java carrier does not
make two callable signatures interchangeable. Ordinary checked source-reference
upcasts still work for arguments supplied to an invocation.

Immutable parameters, locals, references and other callables can outlive their
creating invocation. Nested capture retains values needed by later-created inner
functions. Owning-instance capture preserves `this`; reads/writes of M14 state
remain live operations when the body runs. A bound reference evaluates and keeps
its receiver when formed, even if its former mutable local is rebound. Capturing
that mutable local in a lambda remains excluded. Each executed creation allocates
a private named closure with final captures; wrappers do not execute their bodies
when formed. Callee/receiver evaluation precedes left-to-right arguments, with
M12 snapshots and lazy effects preserved. Each body has its own return/loop scope.

Use fresh output paths, JDK 25 and the staged local compiler:

```powershell
$m15Sources = Get-ChildItem specs/experiments/015-callable-capture/candidate -Recurse -Filter '*.ceylon' | Sort-Object FullName | Select-Object -ExpandProperty FullName
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root specs/experiments/015-callable-capture/candidate --out build/m15-app --entry app::run @m15Sources
java -cp build/m15-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/m15-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/m15-app/classes .
java -jar build/m15-app.jar
python specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
```

Both forms use the unchanged [31-line oracle](../../specs/experiments/015-callable-capture/candidate.expected.txt).
The canonical application has ten binaries: Program, two source types, two
signature interfaces and five closure sites. It runs with java.base alone.
Primitive arguments/captures remain long/boolean; source generics retain one
erased body per declaration. This private representation establishes no library
Callable ABI. Source maps provide 1-based source anchors, including multiple
operands sharing a generated line, without precise runtime stack/column recovery.

Mutable lexical capture, generic callable actuals,
variance conversions, generic/unbound/Java/constructor references, void/Anything/
nullable callable types, defaults/variadics, named/spread calls,
source callable fields/properties/constructor inputs, callable conditional results and
callable reflection/stringification/equality remain excluded. Unsupported forms
fail whole-batch admission even when unused or untaken. Frontend arity/type/
control-flow/definite-assignment/visibility diagnostics remain frontend diagnostics.
JVM parameter-slot limits receive located admission errors, with no arbitrary
small arity cap.

Historical `run.py`, frontend probes and `RepresentationProbe.java` retain their
preimplementation meaning. Use the separate production runner for actual Fenix
execution. No library sources/APIs or runtime dependencies changed; newly
established complete unchanged original-library implementation closures: zero.
The String-predicate proposal remains parked.

## Reference generic callbacks and required currying

M16 extends the callable boundary with [reference-only generic callbacks and
required top-level currying](../../specs/016-generic-callables.md). M16 is closed after independent review.

```ceylon
class Label(shared String text) {}
Boolean flip<in T>(Boolean(T) test)(T item) => !test(item);
T() keep<T>(T item) => () => item;
Boolean accept(Label item) => true;
shared void run() {
    value predicate = flip<Label>(accept);
    value saved = keep(Label("saved"));
    print(predicate(saved()));
    print(saved().text);
}
```

This prints `false` and `saved`. Generic actuals are non-null source references,
recursively applied source references, non-null String (M19) or forwarded type variables. Integer and
Boolean remain excluded as actuals; fixed scalar leaves such as the
Boolean result above are allowed. Callable agreement is exact after substitution,
including nested callable inputs/results and source applications. Typed private
adapters preserve those logical types across one erased implementation per generic
declaration. Adapter construction captures its target once and executes no callback.

Immutable generic values/callbacks support nested, transitive capture. Each required
parameter list is applied separately; only the final list executes the declared
expression/block body. Saved stages may be invoked repeatedly and independently.
Every supplied argument executes once, including unused parameters, in callee then
left-to-right argument order. Non-generic curried top-level references are supported.

```powershell
$s16 = 'specs/experiments/016-generic-callables/candidate'
$o16 = Join-Path 'build' ('m16-app-' + [guid]::NewGuid().ToString('N'))
$files16 = Get-ChildItem $s16 -Recurse -Filter '*.ceylon' | Sort-Object FullName | Select-Object -ExpandProperty FullName
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $s16 --out $o16 --entry app::run @files16
java -cp "$o16/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$o16.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$o16/classes" .
java -jar "$o16.jar"
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME --m19-contract
```

Both application forms must match the unchanged [21-line oracle](../../specs/experiments/016-generic-callables/candidate.expected.txt).
The separate production runner uses copied compiler JARs, a fresh home and scrubbed
Java overrides. Historical planning probes retain their original expectations.
These input audits do not establish OS-enforced filesystem or network denial.

Generic function references, generic/curried members, open bound references,
generic owner capture, callable variance/storage/constructor inputs, mutable lexical
cells, multi-list lambdas, void curried results, defaults/variadics/named/spread/
functional parameters, bounds, reification, tuple values and new control forms
remain excluded. Opaque T cannot be printed, compared or tested, even inside unused
or untaken closures. Whole-batch failure precedes emission/publication.

For M16, no library source/native files, trusted bootstrap bodies, runtime bundle or policy
are added. Newly demonstrated complete unchanged original-library execution
closures: **zero**. Synthetic flip/both are not original not/and/or; String
predicates remain parked.

## Original `ceylon.language::not` on reference arguments

M17 executes the complete unchanged original `not.ceylon` implementation for
M16's non-null source-reference actuals. Implicit calls, explicit imports/aliases
and admitted inferred actuals resolve to the checked declaration. The first list
evaluates/captures its predicate once; each retained-stage application passes
the identical reference once and returns the negated Boolean, propagating a
callback failure. Independent stages keep independent captures.

After staging the compiler, choose a fresh output path:

```powershell
$fixture = 'specs/experiments/017-original-not/candidate'
$out17 = 'build/not-app'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $fixture --entry app::run --out $out17 "$fixture/app/run.ceylon"
java -cp "$out17/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out17/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out17/classes" .
java -jar "$out17/app.jar"
jdeps --print-module-deps "$out17/app.jar"
```

Both launches print `select`, `ready`, `first`, `false`, `second`, `true`, each on
its own line, with a final newline. The application needs only `java.base`.
The same explicit source batch works through `CeylonJvmCompiler.compile` with
`new JvmCompileOptions(new EntryPoint("app", "run"), output)`.

The compiler verifies the raw parser input against the pinned original hash and
carries its checked declaration identity. The original AST's annotations remain
intact; only descriptive metadata at the verified sites is omitted from private
application output. No library-body substitution or name intrinsic is used.
`source-map.tsv` links generated callback/negation code to the original resource
at line 17, column 13. Runtime stack frames name generated Java; use that map to
recover the original location. A user source with the identical display path is
recorded as `user:<path>` so it cannot be confused with compiler provenance.

A user-defined `not` executes its own body and keeps ordinary annotation rules.
Compiler-resource corruption is an internal/bootstrap failure (CLI 3); reserved
`ceylon.language` input packages are invalid input (CLI 2). Unsupported but valid
source instantiations fail ordinary admission (CLI 1): Integer, Boolean,
nullable arguments, projected callable conversions and generic function values
remain outside this execution boundary. The original public library signature
is unchanged. Finished, full library execution and reusable binary
linking remain outside M17. No source/native adaptation or runtime library is
added. This demonstrates one original file/body on the stated domain.

Run the complete production proof with
`python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --m18-contract --m19-contract`.
The [coverage ledger](../../specs/017-original-not-coverage.md) maps assertions
to [spec 017](../../specs/017-original-not.md); the
[M17 history](../history/milestone-17-original-not.md) records final results and
review status. Planning probes remain historical evidence.


For slow validation hosts, source-launch I/O waits have an optional bounded override;
normal defaults remain 30/45 seconds. It does not change compiler/application
flags, API deadlines or M12 application/algorithmic performance limits:

~~~powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain -PfenixSourceLauncherTimeoutSeconds=180
python specs/experiments/015-callable-capture/source_launch_allowance.py specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
~~~

The wrapper extends only Java source-launch subprocess deadlines to at least
180 seconds; ordinary generated application, javac, JAR, jdeps and API process
deadlines are retained. See M15 history for the actual copied-source validation
location, hashes and the host I/O failures that required this allowance.

## Original `ceylon.language::and` and `or` on reference arguments

M18 executes the complete unchanged originals on M16's admitted
non-null source-reference actuals. Both callbacks must agree exactly with the
substituted signature. The first list evaluates both factories left to right,
once, and retains independent callback values. Applying the returned stage
evaluates its argument once and invokes the left callback once. Conjunction
invokes the right callback only for a true left result; disjunction invokes it
only for a false left result. Both receive the identical reference. Exceptions
propagate at the point of failure. Reused/interleaved stages retain their captures.

```powershell
./gradlew.bat :cli:prepareCompiler --offline --console=plain
$src18 = 'specs/experiments/018-original-and-or/candidate'
$out18 = Join-Path 'build' ('m18-app-' + [guid]::NewGuid().ToString('N'))
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $src18 --entry app::run --out $out18 "$src18/app/run.ceylon"
java -cp "$out18/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out18/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out18/classes" .
java -jar "$out18/app.jar"
jdeps --print-module-deps "$out18/app.jar"
python specs/experiments/018-original-and-or/production.py --jdk $env:JAVA_HOME --m19-contract
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --m18-contract --m19-contract
```

Both canonical launches match the [26-line oracle](../../specs/experiments/018-original-and-or/candidate.expected.txt),
including its final newline, with empty stderr and exit zero. The public API
accepts the same source with `CeylonJvmCompiler.compile` and
`new JvmCompileOptions(new EntryPoint("app", "run"), output)`. Applications need
only `java.base`; compiler resources are compile-time inputs.

The three fixed resource pins are verified even when unused. Explicit named
imports (including aliases) select their own body even without a call. No-use
emits no library body. Homonyms remain user declarations with ordinary metadata
admission. User display paths colliding with any pinned origin carry `user:` in
maps. Each pair body maps its two calls to original line 19, columns 12 and 22.
A JVM frame covers the generated Java line, so distinguishing callbacks also
requires the trace markers and bytecode branch. No AST annotation is removed.

Integer/Boolean, nullable, Java and callable generic actuals, wider callable
variance, generic function values, Finished/iteration and general library linking
remain excluded. Public library signatures and original sources remain intact.
M17 baseline mode retains its historical rejection expectations; use
`--m18-contract --m19-contract` for the approved M18 and M19 migrations. See the
[M18 coverage ledger](../../specs/018-original-and-or-coverage.md) and
[history](../history/milestone-18-original-and-or.md). M18 is closed after independent review.

## Non-null String generic transport

M19 admits the current language module's exact non-null `String` wherever M13/M16
already transports a supplied source reference. Import aliases and inferred actuals
work, including `Box<Box<String>>`, covariant producer results, closed bound method
references, generic forwarding, nested callable arguments/results, immutable capture
and separately retained curried stages. The original unchanged `not`, `and`, and
`or` use the same rule. Exact logical callable agreement after substitution remains
required in both pair slots, including nested types and projections.

```ceylon
class Box<T>(shared T item) {}
T() remember<T>(T item) => () => item;
Boolean hasText(String text) => text != "";
shared void run() {
    value saved = remember<String>("hello");
    print(Box(saved()).item);
    print(not<String>(hasText)(""));
}
```

This prints `hello` and `true`. String values remain Java String references in this
private application layout; erased storage holds the same value and concrete reads
recover it with a cast. Only a statically known String supports ordinary text
operations. An opaque `T` still cannot be printed, compared, interpolated, tested
or used for member access. Integer/Boolean boxing, optional actuals, callable
variance, generic function values, native String members, Finished/iteration and
general library linking remain excluded.

Explicit Java utility text results may physically be null even when the checker
reports String. Unchecked results retain possible nullness through inferred locals and conditional
joins. They require proof before generic calls, constructors, members, callbacks
or captures. An `exists` snapshot or supported `else` defaulting supplies that
proof. For example `if (exists text=Text.read()) { value saved=remember(text); }`.
The read runs once. A cast supplies no non-null proof. Existing nullable storage
and null branches keep their M6 behavior.

After staging, use a fresh output path for the canonical policy:

```powershell
./gradlew.bat :cli:prepareCompiler --offline --console=plain
$src19 = 'specs/experiments/019-string-transport/candidate'
$out19 = Join-Path build ('m19-app-' + [guid]::NewGuid().ToString('N'))
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $src19 --entry app::run --out $out19 "$src19/app/run.ceylon"
java -cp "$out19/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out19/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out19/classes" .
java -jar "$out19/app.jar"
jdeps --print-module-deps "$out19/app.jar"
python specs/experiments/019-string-transport/production.py --jdk $env:JAVA_HOME
```

The [20-line oracle](../../specs/experiments/019-string-transport/candidate.expected.txt)
includes interleaved selection/callback effects and its final newline. The public
API accepts the same input through `CeylonJvmCompiler.compile`; a nonempty
`JavaDependencyInputs` selects the prepared dependency route. Both launch forms
need only `java.base` for this standalone caller. No original library source or
public API changes; zero additional original files or bodies are claimed.

Historical M8, M9, M13, M16 and M18 runners require `--m19-contract` on this candidate;
M17 requires both `--m18-contract --m19-contract`. Their default modes preserve
historical expectations. The [coverage ledger](../../specs/019-string-transport-coverage.md)
and [review handoff](../../specs/019-string-transport-review-handoff.md) separate
production evidence from the planning prototype. M19 is [closed within spec 019](../history/milestone-19-string-transport.md#1910-milestone-closure-2026-11-15).
