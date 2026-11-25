# Ceylon Fenix: project instructions

## Purpose

Ceylon Fenix is a revival of Ceylon. Bring the language back into practical use with modern toolchains by preserving its language semantics and reusing proven compiler code, while removing the obsolete infrastructure and tightly coupled ecosystem that make it difficult to build, adopt, and maintain. The goal is a small, maintainable compiler that turns Ceylon source into running code through standard platform tooling.

Describe this work as a revival and modernization of Ceylon. Use `ceylon-fenix` for the project directory and build name, and `org.eclipse.ceylon.fenix` for project-owned packages. Preserve the original package names and attribution of imported Ceylon sources.

The first milestone is parsing `.ceylon` files. Typechecking, basic-type bootstrapping, and code generation follow as separate milestones. Parser success must not be described as a functioning typechecker or compiler.

The legacy source is currently in the sibling `../ceylon-eclipse/` directory. Its `PROJECT_OVERVIEW.md` provides an architectural map. Treat that checkout as reference material; implement Ceylon Fenix in this directory. Copied sources must ultimately build without depending on the sibling checkout or its generated artifacts.

## Agreed direction

- Use JDK 25 as the minimum supported JDK for building and running Ceylon Fenix. Do not preserve compatibility with earlier JDKs at the cost of complexity.
- Create a minimal, independent Gradle build with a pinned wrapper version verified to support JDK 25. Do not inherit the legacy Gradle/Ant build infrastructure.
- Begin by bringing over the useful parts of the legacy `typechecker` module and making its parser runnable, without executing semantic analysis.
- Add a small `cli` module with a Java source-launchable `parse.java` script for exercising the parser.
- Use ordinary class directories and JARs. Do not produce or require Ceylon `.car` archives.
- Accept explicit local dependency inputs through Java classpath/module-path mechanisms. Let Maven, Gradle, or the caller assemble dependencies.
- Do not implement automatic remote Ceylon module discovery, dependency downloading, or repository lookup in the compiler or CLI.
- Remove reliance on CMR, JBoss Modules, the custom Ceylon module-loading ecosystem, and the forked Java compiler.
- Reuse language/compiler logic selectively. Do not recreate the legacy ecosystem merely to make its original build work.

Build-time resolution of explicitly declared Java dependencies by Gradle is allowed. It is distinct from compiler-time discovery and downloading of modules named in Ceylon source. Once build dependencies are provisioned, parser execution must work without network access or a Ceylon installation.

An initial JVM execution target is a working assumption based on the JDK and Java classpath requirements. The backend implementation and the mapping of Ceylon modules to Java packaging remain design decisions. Do not assume that each Ceylon module must become a JPMS module or that the JavaScript backend is part of the initial scope.

## How the agent should help

1. Read `PLAN.md` and the relevant source before making changes. Keep the plan aligned with actual implementation progress and record unresolved design questions explicitly. Follow its links to the relevant specification and milestone record as needed; historical evidence lives in `docs/history/` and does not need to be read in full for every task.
2. Work in small, reviewable increments with a runnable result at each milestone. Explain what changed, why it was necessary, and what was verified.
3. Trace actual dependencies before copying code. Identify whether each dependency is required for parsing, semantic analysis, runtime behavior, or only legacy infrastructure.
4. Prefer the smallest coherent set of real implementation code. Avoid large sets of placeholder types or fake semantic behavior just to satisfy compilation. Document any temporary adapter and how it will be removed or completed.
5. Preserve existing syntax and useful diagnostics initially. Keep parser extraction separate from language redesign and broad package renaming.
6. Resolve routine implementation details autonomously. Discuss choices that materially change language semantics, architecture, dependency policy, or milestone scope, with concrete options and tradeoffs.
7. Use focused tests that demonstrate behavior: valid input, malformed input, diagnostics, and later semantic or execution regressions. Do not silently disable tests to get a successful build.
8. Report observed results accurately. Distinguish source inspection from executed tests, proposed commands from verified commands, and planned support from working support.

## Source reuse and boundaries

- Retaining as much original `ceylon.language` code as possible is a final project goal and a measure of compiler progress. Prefer implementing missing compiler capabilities so the original library works over rewriting the library to fit the compiler's current subset. This preservation goal does not authorize importing obsolete infrastructure.
- Preserve the original Ceylon-facing public API of `ceylon.language` and its observable contract. Only changes to that library API require an exceptionally strong, concrete justification and explicit user confirmation before implementation. This preservation rule does not constrain compiler APIs, including public compiler interfaces; those may be redesigned freely. Milestone subsets are temporary execution boundaries, not permission to remove or narrow library declarations.
- Aim for 100% Ceylon language and `ceylon.language` source compatibility as the final goal. Binary compatibility is not a goal: legacy binaries, generated JVM layouts, calling conventions and compiler binaries need not remain compatible. Reuse a legacy ABI where it helps preserve implementation source, not as an independent compatibility requirement. Compiler and runtime artifacts built together must still agree on their chosen calling convention.
- Aim to retain original `.ceylon` files byte-for-byte, including their real implementation bodies. Justify and record any necessary source adaptation against the pinned upstream revision; compiler convenience alone is not a reason to alter them. Public API changes remain subject to the confirmation rule above.
- Preserve native implementation code as closely as practical. Necessary JDK/infrastructure adaptations have more flexibility than changes to `.ceylon` sources, but minimize and document them; avoid unrelated rewrites or refactoring. Validation should report unchanged files and justified adaptations separately, alongside execution evidence for the original implementations.
- Preserve copyright/license headers and applicable license/notice files when importing code. Record the source revision, original paths, and significant adaptations in an import/provenance note when code is copied.
- Keep grammar and AST-generation inputs as the source of truth. Generate lexer/parser/tree helpers into build output directories; make regeneration part of the build.
- Start by evaluating the existing ANTLR 3 grammar and tree generator. A parser-generator migration is a separate decision, not an implicit prerequisite for extraction.
- Expect parser/AST sources to reference shared model and utility types. Either copy a justified subset or isolate the coupling; do not pull in repository and runtime machinery transitively without examining alternatives.
- Keep parsing, typechecking, dependency loading, and code generation as distinct responsibilities. The CLI should call a small parser entry point rather than orchestrating legacy compiler startup.
- Build and runtime code must not require `.ceylon` user repositories, a prebuilt Ceylon distribution, old JDK bootclasspath files, Ant installation, or the legacy compiler fork.
- Preserve the distinction between parsing module/import syntax and resolving dependencies. Parsing an import must not trigger artifact discovery.

## Build and validation expectations

Use a standalone Gradle root here, initially with `typechecker` and `cli` subprojects. Add other subprojects only when their responsibilities justify them. The `parse.java` script must be launchable using JDK 25 with an explicit local classpath assembled by the build; document the exact command once implemented.

Keep generated outputs and caches out of source control. Prefer standard Gradle Java source/resource layouts for imported code where practical. Pin dependency versions and distinguish generator dependencies from parser runtime dependencies.

For the parser milestone, verify clean regeneration/compilation, a valid source file, syntax and lexer failures, missing/unreadable input, and syntactically valid input containing unresolved names. Report file/line/column diagnostics and meaningful exit status. No typechecking, external module lookup, or language-library bootstrap should occur during these checks.

Run commands from the `ceylon-fenix` directory. Use `README.md` for quick-start build/run commands, `docs/usage/` for detailed implemented usage, and `PLAN.md` for current milestone status, next action and unresolved decisions. Append dated validation/review evidence to the relevant record in `docs/history/`, preserving earlier results, and link it from the plan. Record reproducible commands and results, and verify that the build and compiler do not read the sibling legacy checkout.

Use the integrated suite and focused-feedback workflow in
[docs/usage/development-feedback.md](docs/usage/development-feedback.md).
Future milestones extend existing behavior families; do not add predecessor
gates, milestone exclusion matrices or migration flags. Run affected cases during
edits, then freeze code/build/fixtures and choose one timed completion command.
For production build or generator changes affecting generated/compiler/distribution
outputs, use the clean offline command in the development guide. Its `check` runs
the full suite. For other changes use:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

Run one suite invocation at a time. The incremental command allows independent
project test tasks to overlap within four global Gradle workers. Per-task test
fork limits stay in effect and JUnit thread concurrency stays disabled. All
participating test tasks must execute freshly, including real CLI and packaged
program runs. Time the wrapper through exit. Completion requires less than
630 seconds on the normal JDK 25 development machine. Record command,
environment, elapsed time, exit, test totals and coverage changes in
docs/history/development-feedback.md. If necessary coverage remains over budget,
report its measured cost and leave the plan open. Historical M1–M19 acceptance,
the M11 coordinator and standalone infrastructure scripts are archival evidence,
not additional required commands.

Milestone implementation handoffs and independent reviews must also apply the
[runtime growth review](docs/usage/development-feedback.md#runtime-growth-review).
A passing run below 630 seconds can still require a timing investigation and
fix round. Resolve or justify the measured cost before approval and closure.

A successful fresh clean check completes suite validation for those inputs. Test-only wiring
changes use task discovery and affected tests. Diagnose host stalls before
retrying. Independent review may reuse full evidence
for identical inputs and probe specific uncovered risks.
