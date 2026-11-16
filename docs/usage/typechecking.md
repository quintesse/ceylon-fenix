# Source typechecking and inspection

Run every command from the **ceylon-fenix project root**, not this directory.
[Quick start](../../README.md) · [Current plan](../../PLAN.md) · [History](../history/README.md)

Select JDK 25 as described in [building and parsing](build-and-parser.md).

## Typechecking

`cli/typecheck.java` parses and checks the supplied Ceylon sources for name,
type, refinement and control-flow errors. It does not execute the program or
generate JVM class files.

To check the included [hello example](../../examples/hello.ceylon), stage the
compiler and launch the script from the project root:

```powershell
.\gradlew.bat :cli:prepareCompiler
java --class-path "cli/build/parser/lib/*" cli/typecheck.java examples/hello.ceylon
```

Expected stdout, with exit code **0** and empty stderr:

```text
Typechecked 1 source file(s) successfully (source-only semantics).
```

After build dependencies are provisioned, add `--offline` to the Gradle command.
The compiler uses the same five staged JARs as the parser; `:cli:prepareCompiler`
and `:cli:prepareParser` prepare the same directory. The frontend JAR contains
the exact 200-source language bootstrap and manifest. Each check validates that
bundle through all semantic phases and constructs fresh invocation-owned models.

For a batch spanning multiple packages, provide the source root and each file:

```powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --source-root examples/packages examples/packages/run.ceylon examples/packages/helper/answer.ceylon
```

This example reports `Typechecked 2 source file(s) successfully (source-only semantics).`
and exits **0**.

Supply every `.ceylon` file explicitly; directories are never searched. Without `--source-root`, all inputs belong to the default package. With it, relative parent directories define package identities. File operands remain relative to the process working directory. Inputs must resolve beneath the root; invalid package directories, duplicates, unreadable files, and malformed UTF-8 fail before analysis. `--help` describes usage.

Exit codes are **0** semantic success/help (warnings allowed), **1** source errors or unsupported constructs, **2** usage/input errors, and **3** internal/bootstrap failures. Diagnostics use the parser's escaped `path:line:column` format on stderr, with 1-based UTF-16 positions. Success summaries appear only on stdout. `--ast` and `--types` optionally replace the typechecker success summary with inspection output; they do not change analysis or exit codes.

To inspect only the supplied user sources:

```powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --ast examples/hello.ceylon
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --source-root examples/packages --types examples/packages/run.ceylon examples/packages/helper/answer.ceylon
```

Use **one** output flag, once, before or after `--source-root`. Repeated/combined flags are usage errors (exit 2). Plain invocation retains its concise success summary. Inspection output has a source-name heading for each file, sorted by source name, with no extra success summary or bootstrap trees/declarations.

`--ast` reuses `PrintVisitor` with semantic annotations: expression/inferred types, resolved declarations/references, generic arguments, argument/parameter bindings and refinements. Attached diagnostic annotations are suppressed, so diagnostics still appear once on stderr. This is human-readable debugging output, not a stable serialization format.

`--types` walks user declarations in source order and uses their semantic models and existing type formatting. It reports values, functions, classes, interfaces and type aliases, nesting members/locals under their containing declarations. Function/constructor parameters stay in signatures; generic names, variance/default type arguments and multiple parameter lists are retained. `= ...` marks a defaulted parameter without reproducing its expression. `*`/`+` appended to a parameter name mark variadic zero-or-more/one-or-more parameters; their model sequence type is also shown (for example `String[] words*`). Functional parameter signatures retain their own parameter lists. Inferred value/function declarations use the original AST `value`/`function` syntax to add `[inferred]`, rather than guessing from the resulting type.

The compact report deliberately omits annotations/modifiers, generic constraint clauses, full inheritance clauses, setter/constructor entries and default-expression bodies; it is not a full Ceylon signature serializer. Synthetic narrowing declarations, anonymous declarations, imports and bootstrap declarations have no standalone rows. Null and unknown types are shown as `<unavailable>` and `<unknown>`; partly unknown compound types are labeled. Failed inference is marked `[inference unavailable]`, and missing declaration models are explicit. It never substitutes `Anything` for missing information.

With either flag, completed analysis containing source errors still exits 1 and labels output **incomplete: source errors**. If analysis did not complete, `--ast` labels available recovered trees **syntax-only; semantic information unavailable** (and handles absent trees); `--types` states that semantic information is unavailable instead of presenting untyped declarations. Usage/input failures stay at exit 2; bootstrap or report-traversal failures stay at exit 3. Output is buffered so a traversal failure does not publish an apparently completed report. Diagnostics remain on stderr in every mode.

The checker accepts functions, calls, arithmetic, strings/interpolation, booleans, optionals/narrowing, tuples, generic classes, and cross-package references among supplied sources. It diagnoses name/type/refinement/flow errors using the original analyzers. This is focused semantic support, not a complete language-conformance claim. Module/package descriptors, user native/backend-specific declarations, and dynamic constructs receive unsupported diagnostics. Packages under `ceylon.language` are reserved. Unused/deprecation analysis and warning suppression are not implemented.

The API is `CeylonTypechecker.check(List<SourceUnit>)` in `org.eclipse.ceylon.compiler.typechecker.semantic`. `SourceUnit(sourceName, packageName, source)` supplies an explicit label, package, and text, without filesystem lookup. A nonempty batch is required. Inputs and result lists are snapshotted; returned ASTs and models remain mutable and invocation-owned. The API parses fresh trees, so it never normalizes a caller's parser tree. `TypecheckResult.analysisCompleted()` distinguishes preflight rejection from completed analysis; `successful()` additionally requires no errors. Malformed source can retain null/recovered ASTs. Invalid API inputs throw `IllegalArgumentException`; damaged bootstrap resources throw `BootstrapException`, retaining source diagnostics. Unexpected Java visitor exceptions propagate as internal failures, and cache state is restored on exit.

Without dependency options, only explicitly supplied source packages and the embedded `ceylon.language` module are visible. Putting Java or Ceylon JARs on the launcher's classpath does not make their declarations available. Supported plain Java dependencies require the [explicit dependency option](java-interop.md). Ceylon binary metadata and named external module graphs remain separate designs. No `.car`, CMR, JBoss Modules, legacy installation, or user repository is used.




M2 is closed after independent review. Commands, counts and validation limits
are in the [M2 record](../history/milestone-02-typechecker.md), sections 2.4–2.6.
