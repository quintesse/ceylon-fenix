# 003: first executable JVM application from a scalar source batch

Status: **closed after independent acceptance review**, Windows/JDK 25, 2026-10-30. All 81 tests passed in a clean offline build and a separate parallel test run; twelve additional review probes passed. See PLAN sections 3.7–3.8 and [review/timing evidence](experiments/003-review/README.md). Read `../AGENTS.md`, `../PLAN.md` and spec 002 first. Investigation, source trace, alternatives and executed probes are in [experiments/003-jvm-boundary/README.md](experiments/003-jvm-boundary/README.md). The source-emission choice is bounded to this milestone; it does not settle the permanent JVM backend or binary ABI.

## Outcome and order

Compile a useful, deliberately small subset of already typechecked Ceylon to Java source and then ordinary JDK 25 classfiles. Execute with the standard Java launcher and **only the generated application classes**. Support scalar calculations, top-level functions, local state, conditionals, loops and printed results. Preserve the Ceylon semantics of admitted programs; reject unsupported constructs explicitly.

Do this before binary loading. The checker already resolves the language declarations and an explicit source batch. The backend needs no semantic declarations from an external Java library to emit its own implementation calls to `StringBuilder` and standard output. javac resolves those JDK calls. A public Java symbol reader was demonstrated, but mapping those symbols into Ceylon models and handling Ceylon metadata/visibility is separate work.

This milestone produces a **closed application from one source batch**, not a separately importable Ceylon library. It does not claim complete Ceylon support, legacy binary compatibility, a complete executable `ceylon.language`, or a stable generated Java API. The project remains a revival and modernization effort, reusing the real frontend and established lowering rules.

## Decisions and rationale

1. Use the standard JDK `javax.tools.JavaCompiler` API to compile emitted Java with `--release 25`, `-proc:none` and `-implicit:none`. No fork, javac internal classes, preview features, `--add-exports`, shell compilation, or new external dependency. Check for a full JDK and fail clearly if its compiler is unavailable.
2. Add one justified `jvm` Gradle subproject for admission/lowering/emission and compilation. It depends on `typechecker`; `cli` depends on `jvm` as well as its existing frontend use. New code belongs under `org.eclipse.ceylon.fenix.jvm` and `org.eclipse.ceylon.fenix.cli`.
3. Keep model/parser/analyzer/bootstrap behavior unchanged. `CeylonTypechecker.check` remains the semantic authority. Its source-only scope is broader than the executable subset; successful typechecking alone is never permission to emit a construct.
4. Use primitive `long`, primitive `boolean` and `java.lang.String` representations only where their semantics match the admitted built-in types. No new runtime subproject or copied boxed language classes. No hand-built semantic stubs.
5. Lower to a small internal typed representation before writing Java. It need only represent this milestone's operations, declaration bindings and source locations. Do not create a general multi-backend framework. This boundary keeps support checking separate from text emission and leaves a later bytecode emitter possible.
6. Generate one application class, `org.eclipse.ceylon.fenix.generated.Program`, containing uniquely named static functions and `public static void main(String[] args)`. All source packages remain semantic identities in the frontend; packing functions into this class is an internal application implementation, not a Ceylon-to-JPMS rule.
7. Reject everything outside the admission contract, including unreachable/unused declarations. No fallback interpreter, partial successful compilation, generic Java `Object` erasure, silent truncation of runtime types, or accidental execution of user code during compilation.

## Exact source/dependency boundary

```text
cli -> jvm -> typechecker -> model
                        -> antlr-runtime 3.5.2

generated application -> java.base only
```

Keep Gradle 9.2.1, JDK 25, ANTLR 3.5.2 and existing test versions. Do not import any new legacy Java or Ceylon implementation files for this milestone. Use the existing 200 embedded source declarations for checking, not for runtime compilation. The project-owned lowering is new code guided by the inspected references below.

| Reference at legacy revision `060c4faecbcf0f334565832354683b4bb1d31e2c` | Use |
| --- | --- |
| `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ExpressionTransformer.java`, `literalValue` and `transformStringExpression` | Numeric range/sign behavior and scalar interpolation semantics |
| Same directory, `Operators.java` | Scalar operator mappings and String equality distinction |
| `language/runtime/ceylon/language/{Integer,Boolean,String}.java` | Value representation, arithmetic and scalar text/equality reference |
| `language/src/ceylon/language/{print,process}.ceylon` | Print/stringification/newline semantics |
| Existing Fenix semantic API, analyzer `LiteralVisitor`, generated `Tree`, model declarations | Consume normalized, typed source with actual symbol bindings |

Do not copy `AbstractTransformer`, `CeylonVisitor`, `CeylonModelLoader`, `AbstractModelLoader`, mirror/lazy-loader sets, `TypeDescriptor`, `Metamodel`, `Util`, `language/runtime`, compiler fork, CMR or distribution machinery. The investigation explains their coupling. If implementation needs copied algorithm fragments, preserve their original headers/attribution and record the exact original path, revision and adaptation in `IMPORTS.md`, with applicable component license material. In particular, the old JVM backend has different licensing from the frontend; prefer a small new implementation of the documented operation rather than transplanting its compiler framework. Do not claim imported code is original.

## Admission contract

All of the following must hold for **every explicitly supplied user unit**, not just reachable functions. This is a positive allowlist. Concrete AST subclasses and their expression types must be handled intentionally; a generic visitor that merely skips unknown nodes is not an admission check.

| Area | Supported |
| --- | --- |
| Units | Same explicit batch/default-module/package model as spec 002; ordinary imports of supplied functions and supported bootstrap declarations, including aliases |
| Top-level declarations | Explicitly typed functions returning Integer, Boolean, String, or declared `void`; one parameter list, zero or more required scalar value parameters; block or expression bodies; direct recursion/mutual calls |
| Modifiers | Built-in `shared` on functions and `variable` on local values; resolve annotation identity, not spelling. Parameter syntax has no defaults/variadics/functional parameters. Other annotations/modifiers are outside this increment. |
| Locals | Initialized explicit scalar values or inferred `value`; mutable initialized values via `variable`; lexically scoped blocks and direct local reads |
| Statements | Local declarations; simple `=` assignment to a mutable local; direct calls as statements; `return expression;` or `return;`; `if`/`else` with one Boolean condition; `while` with one Boolean condition and ordinary body |
| Literals | Normalized Integer natural literals (decimal, magnitudes/grouping, hexadecimal, binary), ordinary/verbatim String literals and String templates; language `true`/`false` |
| Integer operations | Unary `+`/`-`; binary `+`, `-`, `*`, `/`, `%`; `<`, `<=`, `>`, `>=`; same-type `==`/`!=` |
| Boolean operations | `!`, `&&`, `||`, same-type equality/inequality |
| String operations | String + String, value equality/inequality; interpolation of Integer/Boolean/String expressions |
| Calls | Positional, required arguments to top-level functions in the batch; built-in `print` with exactly one Integer/Boolean/String expression, used as a statement |
| Parentheses | Preserve grouping and evaluation order for admitted expressions |

The Boolean carrier also admits the singleton types of the actual language `true`/`false` declarations. Identify scalar types from the invocation's real bootstrap declarations and permitted Boolean subtypes, not from a user type's name. `void` is a declaration property (`isDeclaredVoid`/syntax), not an alias for admitting arbitrary `Anything` values. All other user parameter/return/local/expression types must be exactly supported scalar types after normal model alias resolution; user alias declarations themselves are excluded in this milestone.

Calls and name references use declaration identity from the checked AST. A local/user function called `print` is not an intrinsic; an alias of the real language `print` is. Do not treat unbound name strings, arbitrary members named `plus`, or user classes named `String` as built-ins. Imports used only to name admitted types/annotations/constants may be allowed; importing excluded language functionality must produce an unsupported diagnostic even if unused. `typecheck.java` retains its broader successful behavior.

Explicit exclusions: user classes/interfaces/objects/type aliases; top-level values/getters/setters; nested functions/closures/function values; generics, tuples, collections, arrays and iteration protocols; Float/Character/Byte; null/optionals/unions/intersections as values; boxing into Anything/Object; member calls/access (including `.string`); `is`/`exists`/`nonempty` and other narrowing; named/defaulted/sequenced/spread arguments; destructuring; callable references; `for`, `switch`, `try`/`catch`, exceptions/assert statements; break/continue and loop-else; assignment expressions and compound/inc/dec operators; identity/three-way comparison, powers, ranges and bit operators; metamodel, annotation execution, native/dynamic constructs, descriptors, Java interop, external dependencies, resources/process arguments. Unsupported code is diagnosed even when it would not execute.

This exclusion list does not permit silently changing semantics within the supported set. If a supported form cannot be preserved, report the evidence and amend the specification before narrowing the promised acceptance boundary.

## Lowering rules and hazards

1. Check original syntax as well as the analyzed tree. `LiteralVisitor` also rewrites some constructs (for example patterns); checking only rewritten AST node kinds could accidentally admit excluded source syntax. Validate the entire source batch and options before a parser-only admission pass over the original source strings; discard those syntax trees. Collect lexer/parser/grammar diagnostics across the whole batch, without traversing broken trees. If syntax/admission errors exist, return them without semantic analysis/bootstrap: later semantic, typed-admission and entry diagnostics are unavailable. Otherwise call `CeylonTypechecker.check` on the originals to obtain fresh, normalized typed ASTs, retaining its diagnostics without duplicating grammar warnings. Do not normalize caller-owned parse trees or expose partially checked models. This bounded performance follow-up leaves ordinary typechecking unchanged.
2. Preserve ordinary parser errors and, when semantic analysis runs, semantic errors; only lower after semantic success. The typed admission pass verifies model availability and permitted types/targets before generating anything. Unexpected missing semantic data after success is an internal failure, not a fabricated type or an unsupported user feature. Propagate visitor Java exceptions.
3. Assign deterministic internal function/local/parameter names from declaration identity and stable source ordering. Do not use raw user identifiers as Java identifiers, paths or class names. Distinct lexical scopes and escaped/Unicode/Java-keyword identifiers must not collide. Preserve original locations in the internal representation.
4. Integer operations use 64-bit two's-complement Java long behavior, including wraparound. `/` truncates toward zero and `%` is signed remainder, matching the original runtime. Division/remainder by zero fails at runtime; catching/typing exceptions is excluded. Preserve `MIN_VALUE / -1` and negation overflow. Do not use checked-arithmetic helpers or floating conversion.
5. Range-check literals in the backend: frontend literal checking does not enforce JVM representability. Decimal naturals are at most `Long.MAX_VALUE`, except the immediate decimal operand of unary minus may encode `Long.MIN_VALUE` as in legacy `literalValue(NegativeOp)`. Hex/binary values allow up to 64 bits with two's-complement interpretation. Reject excess magnitude with a source diagnostic; never truncate. Use `BigInteger` or equivalent exact parsing, then emit an unambiguous long constant. Unary parentheses/sign cases must follow the legacy AST distinction, not guess from text. Grouping and magnitudes have already been normalized by the frontend.
6. String equality uses value equality (`String.equals`) and inequality its negation; never Java reference `==`. String addition is admitted only for two Strings. Interpolation uses readable Java `+` expressions in source order, with an initial String operand and preserved numeric grouping. Concatenations with large constant text retain a `StringBuilder` fallback for classfile/javac limits (user-approved emission update, 2026-10-30). Do not turn Integer arithmetic into string concatenation by losing typed grouping.
7. For built-in `print`, emit the scalar equivalent of stringification followed by the platform newline, using JDK stdout. Evaluate the argument once. No general Anything/null print support is implied. User calls, operands and arguments evaluate left to right exactly once; `&&`/`||` retain short circuit behavior.
8. Emit from normalized literal values with correct Java escaping. Ceylon escapes are not Java source text. Handle quotes, backslashes, controls, line terminators, supplementary Unicode and literal backslash-u sequences without Java Unicode preprocessing altering the program. Do not construct Java source by pasting raw Ceylon tokens. A modified-UTF-8 constant over JVM limits must either be split without constant folding or rejected explicitly as an unsupported backend size limit, never silently altered.
9. Java reachability and definite-assignment rules must not reject a supported Ceylon program. For example, a literal false while predicate may need a nonconstant Java Boolean temporary/helper to avoid javac's unreachable-body rule; reevaluate predicates each iteration. If that loses javac's proof of a non-void function returning, a defensive unreachable epilogue may be emitted after the Ceylon flow checker has established correctness. It must not be reachable in accepted programs or replace a missing-return error. Exercise these cases, rather than relying on naive text-for-text control flow translation.
10. No need to emit runtime metadata, reified descriptors or Ceylon annotation classes for this closed scalar application. Do not emit the legacy `@Ceylon` binary marker. Future binary-library support must design/test a real metadata and ABI round trip first.

## API and compilation lifecycle

Add the following public integration surface in `org.eclipse.ceylon.fenix.jvm` (internal helper names are routine implementation choices):

```java
public record EntryPoint(String packageName, String functionName) {}
public record JvmCompileOptions(EntryPoint entryPoint, Path outputDirectory) {}
public record JvmCompileResult(boolean successful, List<Diagnostic> diagnostics,
                               String mainClass, List<Path> artifacts) {}
public final class CeylonJvmCompiler {
    public static JvmCompileResult compile(List<SourceUnit> sources,
                                          JvmCompileOptions options)
        throws IOException;
}
```

Use the existing source/diagnostic types. Snapshot lists; document invocation ownership and no concurrency guarantee. Invalid API inputs/options throw `IllegalArgumentException`. Unexpected compiler/bootstrap/backend failures propagate as descriptive internal exceptions. Filesystem failures throw `IOException`. No ClassLoader, artifact resolver, dependency path or pretyped mutable AST is accepted in this API.

The entry must identify an existing **shared top-level declared-void function with no parameters** in the batch. Diagnose a missing/invalid entry as a source/configuration diagnostic with origin `UNSUPPORTED`, using its declaration location when available and unknown coordinates otherwise. No guessing when there are multiple `run` functions. `main` invokes exactly that function; Java command-line arguments have no Ceylon meaning in this milestone.

Reuse `Diagnostic.Origin.UNSUPPORTED` for unsupported features. Add `CODEGEN` for ordinary backend source errors such as an out-of-range Integer literal. Preserve all existing enum values and sorting/position conventions. Generated-Java rejection of admitted, valid source is an internal backend failure, retaining javac diagnostics, generated source and its Ceylon location mapping for investigation. Do not mislabel it as a Ceylon type error or return exit 0.

Require `outputDirectory` not to exist; reject an existing file or directory instead of merging or overwriting it. Validate output/input separation in the CLI. Create a private staging directory on the same filesystem, with `src/` and `classes/`. Run javac against only the generated sources; explicitly empty the application classpath and sourcepath and disable annotation processors. Never inherit the compiler launcher's dependencies, `CLASSPATH`, current-directory Java files or annotation processor configuration. Use public file-manager locations; no implicit source discovery. Close the compiler file manager.

Keep emitted Java under `src/org/eclipse/ceylon/fenix/generated/Program.java` and classfiles under `classes/`. Capture all compiler output with a diagnostic listener and writer. Maintain a generated-line-to-Ceylon source/location map, at least for every emitted statement and declaration. This map supports compiler failures; source-level stepping and Ceylon runtime stack traces are deferred. Generated sources remain useful inspection artifacts and use UTF-8.

Publish the complete staging directory to the requested new output only after success; a concurrent destination creation must fail without replacement. An unsuccessful result has `mainClass == null`, no artifact paths, and no published executable. A successful result names `org.eclipse.ceylon.fenix.generated.Program` and lists published artifacts. On internal javac failure, retain a clearly marked diagnostic staging location outside the requested output, and report it; ordinary source failures need no retained staging. No failed run may leave stale classes that look newly compiled. The compiler must never execute the emitted program.

Final publication uses a move without replacement options, never `REPLACE_EXISTING` or `ATOMIC_MOVE`. Only `AccessDeniedException` from this move is retried: after the initial attempt, wait 25, 75, 200 and 500 milliseconds, for at most five moves and 800 ms cumulative requested delay. Actual elapsed time can exceed requested delay due to scheduling/I/O. Check destination existence without following symbolic links before each attempt and after each denial; stop if any file, directory or symbolic-link entry exists. These checks supplement the move's no-overwrite protection. Stop on interruption, restoring the interrupt flag when catching `InterruptedException`, and throw `InterruptedIOException`. Persistent denial and unrelated I/O propagate as I/O failures (CLI exit 2); ordinary-failure staging is cleaned. No semantic checking, emission, javac or unrelated I/O is retried. The public API and invocation ownership remain unchanged; retry timing is fixed and has no user configuration.

## CLI and staging

Add thin `cli/compile.java` plus compiled `CompileCommand.run(args, out, err)`:

```text
compile.java --out <new-directory> --entry <function-or-package::function>
             [--source-root <directory>] <file.ceylon>...
compile.java --help
```

`run` denotes the default package; `demo::run` denotes package `demo`. Require each option once and reject unknown flags or missing operands. The source-root/input rules, strict UTF-8 reading, canonical duplicates, source names and package validation are the same as `typecheck.java`. Do not discover files. Reuse/extract the existing CLI input and diagnostic helpers where useful without changing old commands.

| Result | Exit/output |
| --- | --- |
| Compiled application or help | 0; stdout gives output location and exact main class; warnings on stderr |
| Syntax, semantic, entry, unsupported or codegen source error | 1; source diagnostics on stderr; no success message/output application |
| Invalid invocation, missing/unreadable input, invalid UTF-8, invalid output path/existing output or I/O failure | 2; actionable stderr message |
| Bootstrap, unexpected Java exception, unavailable JDK compiler or generated-Java compilation failure | 3; explicit internal failure and useful details on stderr |

No automatic `--run`, compiler dependency flags, pass-through javac options, module flags or packaging command in this increment. Use standard `java` and optionally standard `jar` afterward.

Keep existing `:cli:prepareParser` and its staging path working. Its common CLI runtime inventory now deliberately grows from four to **five** JARs: CLI, jvm, frontend, model, antlr-runtime. Add `:cli:prepareCompiler` as a convenient alias depending on the same staging task. Update inventory assertions and README transparently; this is the only intended parser/typechecker distribution change. Their syntax/semantic behavior remains unchanged. No generated application requires any of these compiler JARs at runtime.

## Implementation sequence

1. Add the `jvm` boundary and API/result contract, original-syntax and typed admission checks, entry validation and diagnostics. Prove supported inputs lower into typed internal operations and unsupported inputs fail. Keep existing checker/parser tests passing.
2. Implement literal representation, declaration binding and the Java emitter. Start with one function/print, then scalar functions/calls, locals/assignments, branches and loops. Add semantic-edge tests as each operation becomes executable; do not widen the table incidentally.
3. Integrate public `JavaCompiler`, isolated classpath/sourcepath, staging/publication, source mapping and failures. Run generated output in a separate JDK process, never in compiler tests through a shared compiler classpath.
4. Add source-launch CLI and the staging alias. Document implemented commands, runtime boundary, limitations and any provenance changes. Add the acceptance example at `examples/jvm/squares.ceylon` using the checked investigation fixture.
5. Run clean/offline regression and isolated execution acceptance. Update this spec and PLAN with observed results and deviations; request independent acceptance review in the normal handoff workflow. Do not close the milestone solely from implementation tests, and do not start binary loading/runtime expansion.

## Acceptance tests

Required behavior, tested through APIs and actual copied-distribution source launches where relevant:

- All previous 60 tests remain passing, with no skips/disabled tests. Adjust only explicit staging-inventory expectations for the fifth JAR. Parser-only unresolved names remain accepted; checker-supported constructs outside the executable subset still typecheck successfully.
- Compile the exact investigation `program.ceylon`, then run with **only generated classes**: output `sum of squares: 55`, `true`, `-2`, `-1`, each on its own line, exit 0. Also compile/run the existing `examples/hello.ceylon`.
- Cross-file and cross-package calls among explicitly supplied functions; reversed input order; direct/mutual recursion; same simple function/local names in different scopes; aliases, Unicode/escaped identifiers and Java keywords. Verify output and declaration targeting.
- Typed scalar locals/parameters/results, assignments, both branches, zero/multiple loop iterations, early returns, non-void functions returning through branches and constant-loop cases. Runtime tests have timeouts so an incorrect loop cannot hang the suite.
- Integer max/min, `max + 1`, `-min`, `min / -1`, negative division/remainder, hex/binary high bit, grouping/magnitude normalization; positive out-of-range and >64-bit literals rejected before javac. Test the immediate signed-minimum AST special case and parentheses separately against the legacy rule.
- Distinct dynamically constructed equal strings compare true; unequal strings compare false. Test grouping in templates, quotes, multiline normalized strings, backslashes, supplementary Unicode, control characters and literal backslash-u text. Oversized string handling follows the documented emit-or-reject rule.
- Prove single evaluation and left-to-right call-argument/interpolation order with scalar helper functions that print labels; verify short circuiting prevents observable calls. A user function named `print` must execute its own body; an import alias of built-in print must use the intrinsic. Reject `print` of a class, tuple, optional or other unsupported type.
- Every excluded construct family receives a useful source-located unsupported diagnostic; include an excluded construct in an unused function and syntax transformed by `LiteralVisitor`. No partial output. Unknown names/wrong types/missing returns retain semantic errors; syntax/lexer failures do not crash admission.
- Entry absent, nonshared, wrong package, parameters or nonvoid return: exit 1 with no output. Existing output destination, duplicate input, source-root escape, malformed UTF-8, unreadable/missing file, invalid flags: exit 2. Corrupt bootstrap and injected emitter/javac/internal failures: exit 3. Verify stderr/stdout separation and no stale executable publication, including a destination race.
- Generated Java compiles with empty user classpath/sourcepath and `-proc:none` even with unrelated JARs/processors on the compiler launcher classpath. Run from copied staged JARs/scripts and fresh user home with ambient Java options removed. No Ceylon repository/distribution or sibling source tree is needed. Inspect generated class references or `jdeps`: application dependencies are only `java.base`.
- Package generated classes into an ordinary JAR using the standard `jar` tool and execute with `java -jar`. This verifies packaging, not Ceylon binary importability. Repeated API invocations must not reuse mutable models or output state.

Implemented acceptance commands (choose fresh output paths; the reproducible acceptance script creates a new run directory):

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
java -version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/squares-app --entry run examples/jvm/squares.ceylon
java --class-path build/squares-app/classes org.eclipse.ceylon.fenix.generated.Program
jdeps --print-module-deps build/squares-app/classes
jar --create --file build/squares-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/squares-app/classes .
java -jar build/squares-app.jar
```

Choose a fresh output directory/file on reruns; the compile command intentionally does not overwrite an existing destination. The investigation remains separate feasibility evidence. Production implementation acceptance results and exact reproduction are recorded below.

## Deferred decisions and handoff boundary

The investigation recommends Java/JDK local binary loading next, but does not freeze its API/module graph or promise its size. Java null/overload/generic mapping, modern JPMS and multi-release input handling need their own acceptance specification. Ceylon binary-library metadata, stable naming/calling convention and boxed/reified runtime require a coordinated round trip before publishing reusable libraries. Full language conformance, optimization, caching, concurrency, debugger mappings, other-platform validation and OS-enforced network isolation are not established here.

For the implementation workhorse: implement only this specification in Fenix, keep the legacy checkout read-only, and resolve routine mechanics autonomously. If evidence requires a full language runtime, imported loader, a different backend, or changed semantics for the supported table, stop that expansion and bring back the concrete failing example and alternatives. Do not create/message another chat, publish artifacts, initialize Git or begin the next milestone as part of this handoff.

## Implementation record (2026-10-29)

The approved source/dependency and semantic boundaries are implemented. New project-owned files under `jvm/src/main/java/org/eclipse/ceylon/fenix/jvm` provide the public records/compiler, original-syntax gate, declaration-identity typed admission, scalar IR, Java emitter and staged JavaCompiler lifecycle. `cli/compile.java` and `CompileCommand` are thin adapters; `SourceInputs` extracts the existing input validation/read logic for reuse without changing old commands. Diagnostic origins append `CODEGEN`. Gradle adds only the `jvm` project and the `prepareCompiler` alias; the existing staging inventory deliberately grows to five JARs. The exact investigation Ceylon fixture is now `examples/jvm/squares.ceylon`.

No backend, runtime or loader implementation was imported. Existing grammar, analyzers, bootstrap source bytes and dependency pins remain unchanged. IMPORTS records that provenance boundary.

Concrete implementation choices within the contract:

- A private typed IR carries scalar kinds, operations, unique identity-derived bindings and original locations; the emitter receives no frontend trees or raw user names.
- Original syntax is checked with a concrete positive node allowlist before normalization; semantic diagnostics remain authoritative and lowering starts only after successful checking. Every supplied declaration is checked, including unused ones. Explicit imports use model identity. Wildcards are permitted only when every imported declaration is within the same admission contract.
- BigInteger range checks precede javac; the direct negative decimal natural permits 2^63, while a parenthesized positive operand does not. Hex/binary permit exactly the unsigned 64-bit magnitude range before two's-complement interpretation.
- Java strings preserve ordinary printable ASCII and Unicode (including supplementary pairs) in readable form. Quotes, backslashes and common controls use standard Java escapes; remaining controls, format/line-separator characters and unpaired surrogates are escaped. Literal backslash-u text cannot become Java Unicode preprocessing syntax. This readability policy was updated on 2026-10-30 at user request and verified through javac and application execution. Ordinary String addition and templates use Java `+`; empty trailing template segments are omitted, while the initial String operand is retained. A conservative 60000-byte bound on constant text (modified UTF-8, plus scalar formatting bounds) selects StringBuilder only for large concatenations, protecting both folded constants and invokedynamic recipe constants. A nested fallback breaks folding and is treated as dynamic by its parent. This readable-concatenation policy was requested by the user on 2026-10-30; String value semantics and evaluation order are unchanged. Each literal segment over 60000 modified-UTF-8 bytes gets a source-located unsupported size-limit diagnostic.
- Nonconstant identity predicates guard Java conditions and returns. This preserves Ceylon constant-loop/branch acceptance and Java reachability; defensive nonvoid epilogues occur after the real frontend's missing-return checks.
- Emission retains a TSV generated-line/source/line/column map. javac uses public file-manager locations with empty classpath, sourcepath and processor path, release 25, no implicit sources and no annotation processing.
- Publication uses a same-parent move without replacement. ATOMIC_MOVE is deliberately omitted because providers may replace an existing destination with that option. New-destination publication and concurrent destination creation are tested. No cross-platform atomic-publication guarantee is claimed.
- Source failures produce no staging/output. A javac internal failure retains source, map, diagnostics and an INTERNAL-FAILURE marker outside the requested destination. Invocation-local package-private seams test javac/emitter exceptions and destination races without process-global hooks.

There are no intentional deviations from the approved supported subset, semantics, backend or runtime boundary. Source-level stepping, runtime Ceylon stack traces, binary inputs/ABI, richer runtime support, other-platform behavior, concurrency and OS-enforced network denial remain deferred as specified.

### Independent acceptance handoff (completed 2026-10-30)

Review covered `ScalarLowering`'s original-syntax allowlist, typed target/type identity, modifier/import checks and direct negative-literal distinction; `JavaEmitter`'s evaluation order/short circuiting and flow barriers; and `CeylonJvmCompiler`'s isolated javac inputs, failure retention and destination-race handling. The clean offline suite executed isolated source-launch compile/run/JAR/dependency acceptance, followed by twelve additional review probes. No blocking issue was found within scope. Closure and performance evidence are in PLAN sections 3.7–3.8 and the linked review report; no production code changed during review.

## Executed validation

Environment verified by absolute executable: Temurin `25.0.4.1+1-LTS` at `C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang`. Gradle/dependency pins are unchanged: Gradle 9.2.1, ANTLR 3.5.2, JUnit Jupiter 5.14.1. All work was in Fenix; the legacy checkout was read-only reference material. No Git initialization, publication or chat creation/messaging occurred.

Executed from the Fenix root:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat check :cli:prepareCompiler --offline --console=plain
.\gradlew.bat :jvm:test --tests '*crossPackageAliasesAndEscapedNames' --tests '*divisionByZeroRemainsRuntimeFailure' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*bootstrapAliasesAndSameNamesInDifferentPackages' --tests '*allExcludedFamiliesFailEvenUnused' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

The full acceptance script executes `.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain`, then the actual source-launch compiler, separate JDK-only class-directory applications, jdeps, standard jar packaging and java -jar. Its latest version chooses a fresh run directory under `build/acceptance-jvm/`; compiled source/maps/classes/JAR and logs stay there. The manual README commands using `build/squares-app` were also executed successfully by the first script run.

Final corrected-source acceptance completed successfully in **4m 16s**, with 24 Gradle tasks executed. Evidence: `build/acceptance-jvm/20261029-180937-d77e313e/`. The integer execution regression includes the nested-literal-negation correction recorded in PLAN.

Observed: **80 tests passed, zero failures/errors/skips**: all previous 60 regressions, 14 JVM API/execution cases and 6 compiler CLI cases. Clean generation/compilation succeeds offline; only the existing imported-source deprecation/unchecked warnings remain. The first full incremental run passed 77 tests before the final three additional acceptance cases were added.

Acceptance evidence includes:

- The exact investigation Ceylon source is now compiled by the real Ceylon emitter. Class-directory and executable JAR launches both exit 0 with `sum of squares: 55`, `true`, `-2`, `-1`. Hello compiles and runs with output `Hello`. jdeps reports only `java.base`.
- Cross-file/package calls, reverse input order, direct/mutual recursion, distinct same-named declarations/scopes, escaped/Unicode/Java-keyword names, scalar type/annotation/constant/print aliases and scalar-only wildcard imports pass.
- Typed locals/parameters/results, mutable assignment, branches, zero/multiple loop iterations, early returns, constant false/true loops and defensive nonvoid epilogues execute correctly.
- Integer max/min, wraparound, minimum negation/division overflow (including nested literal negation), signed division/remainder, high-bit hex/binary, grouping/magnitudes and direct-vs-parenthesized negative minimum are covered. Excess decimal/hex/binary magnitude is CODEGEN before javac. Division by zero compiles and fails only when the separate application runs.
- Dynamic String value equality/inequality, concatenation/grouping, templates, scalar text, left-to-right single evaluation, short circuiting, quotes, multiline verbatim strings, backslashes, controls/NUL, supplementary Unicode and literal backslash-u text pass. Literal size-limit rejection is explicit; two 35000-byte segments concatenate successfully without javac constant folding.
- Unsupported families are checked in unused code, including original destructuring syntax rewritten by LiteralVisitor. Entry and semantic/syntax/lexer failures publish no output. The checker and parser retain their broader existing behavior.
- The actual source-launch CLI runs from copied five-JAR distributions with fresh homes and ambient Java option overrides removed. A deliberately throwing annotation processor on the launcher classpath does not execute. Generated applications run with only their classes.
- Existing outputs and concurrent destinations are preserved; source failures have no artifacts/main class. Injected javac rejection retains source/map/diagnostics in marked staging; emitter and unexpected failures propagate and the CLI returns 3. Corrupt packaged bootstrap also returns 3; I/O and malformed invocation/input return 2. Windows sharing-denied compiler input returns 2.
- Result-list snapshots, repeated invocation isolation, complete staged inventory, diagnostic coordinates/origins, stream separation and timeouts are tested. Public javac/classpath/processor isolation and production source/dependency inspection establish the local boundary; OS network denial was not enforced.


The implementation command/result log and corrected fixture notes are recorded in PLAN section 3.4. No approved semantics/backend/runtime/scope deviations were required. The explicit string-segment size policy and deferred limitations above remain. These historical implementation results are followed by the independent review and closure in PLAN section 3.7, including both readable-emission follow-ups and the 81-test baseline.
