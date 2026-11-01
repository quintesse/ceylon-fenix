# Project foundation and planning context

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

# Ceylon Fenix: implementation plan

Status: Milestone 1 **closed** after implementation and independent acceptance review on Windows/JDK 25, 2026-10-29. Milestone 2 **closed** after independent acceptance review on Windows/JDK 25, 2026-10-29, including the optional semantic inspection reports. Milestone 3 **closed** after independent acceptance review on Windows/JDK 25, 2026-10-30, including readable Java strings/concatenation; see section 3.7 and [specs/003-jvm-scalar-execution.md](../../specs/003-jvm-scalar-execution.md). Bounded explicit Java binary loading is implemented under spec 004; general Java/Ceylon binary loading remains outside scope. [specs/002-typechecker.md](../../specs/002-typechecker.md) records the implemented source-only semantic boundary. See [README.md](../../README.md) for currently implemented usage and [IMPORTS.md](../../IMPORTS.md) for the current imported inventory.

Milestone 4 production implementation is complete for the bounded Java utility-call contract in [specs/004-java-interop.md](../../specs/004-java-interop.md), with initial implementation acceptance recorded in section 4.3, the two original review corrections in section 4.4, generated-Java type-capture isolation in section 4.5, and package-prefix owner lookup in section 4.6. Milestone 4 is closed after independent review of all corrections; see section 4.7. Publication fix `c564a5b` passed independent review after the implementation instructions were generated; its review evidence is recorded in section 3.13. That completed review is separate from the Milestone 4 review.

Milestone 5 is **closed after independent review** for spec 005: String parameters and void results on the existing explicit Java utility boundary. Independent clean offline validation passed 178 tests, 190 copied-distribution acceptance processes and 11 supplementary review processes (section 5.4). Milestones 1–4 remain closed.

Current status: Milestones 1–8 are closed after independent review (M6: §6.3;
M7: §7.5; M8: §8.7). The initial Milestone 8 investigation proposed bounded String
predicates; that proposal remains **parked, not approved**. The comprehensive
language-library reuse investigation is now complete: see §8.5 and the
[evidence-backed report](../../specs/language-library-reuse-report.md). It recommends
staged complete JVM library reuse and a source-driven mixed Java/Ceylon build.
Legacy ABI reuse is an implementation option for minimizing source adaptations,
not a binary-compatibility goal. M8 implements bounded source classes,
formal interfaces and immutable properties, a compiler prerequisite rather than
a claim of a working library runtime. The user approved bounded spec 008 reference-object implementation on 2026-10-31;
implementation, validation and independent review are complete. M8 is closed within spec 008; see §8.7.
Later runtime architecture decisions remain unapproved; M1–7 evidence and the earlier String probes remain.

M9 is **approved for implementation** by the user on 2026-11-01: see §9.3 and the
[approved direct-interface-method contract](../../specs/009-interface-implementations.md).
Investigation is complete; implementation has not started.

## Goal and scope

Preservation priority clarified by the user on 2026-10-31: retain as much original
`ceylon.language` code as possible. Keep its Ceylon-facing public API and observable contract
unchanged; any exception needs an exceptionally strong justification and explicit
user confirmation before implementation. Aim to retain `.ceylon` files byte-for-byte.
Native code may require more adaptation, but should remain as close to upstream as
practical. Prefer compiler capability work over library rewrites, and use successful
execution of original implementations as evidence of compiler progress. Track source
differences and their justification alongside behavioral acceptance. This clarifies
the final goal; it does not approve M8, runtime architecture or production changes.
The user further clarified that this API preservation rule applies only to
`ceylon.language`: compiler APIs, including public compiler interfaces, may change
freely. Binary compatibility is not a goal. Aim for 100% Ceylon language and library
source compatibility; current milestone subsets are temporary and do not establish
that result. Legacy calling conventions may be reused to reduce native-source
changes, but are not mandatory compatibility constraints.

Revive Ceylon as Ceylon Fenix: preserve the language and reuse proven compiler logic while removing the obsolete infrastructure that makes Ceylon difficult to adopt and maintain. Make it work with modern toolchains, using JDK 25 as the baseline and ordinary Java classpath/module-path inputs, with Maven/Gradle responsible for assembling dependencies. The eventual compiler must turn Ceylon source into running code.

The first deliverable is a standalone parser for `.ceylon` files, driven by a minimal Gradle build and `cli/parse.java`. Semantic checking and a source-based language-model bootstrap are the next stage. Executable code generation follows separately, with its design driven by frontend and runtime requirements.

Ceylon Fenix will use JARs/class directories rather than `.car` files, perform no automatic remote module resolution, and avoid CMR, JBoss Modules, the legacy distribution/launcher system, and the forked Java compiler. Explicit Gradle build dependencies may be downloaded during build setup; the parser/compiler itself receives local inputs.

Project identity (2026-10-29): the project directory and Gradle root name are `ceylon-fenix`. Project-owned CLI packages, bootstrap resources and build coordinates use `org.eclipse.ceylon.fenix`; imported Ceylon packages retain their original names. This is a revival and modernization effort, preserving language semantics while simplifying its integration with standard tooling.

Rename validation (2026-10-29): a clean offline `clean check :cli:prepareParser --offline --console=plain` build on JDK 25 passed all 60 tests with 0 failures, 0 errors and 0 skipped tests. Both CLI source launchers and the relocated bootstrap resources are covered by the regression suite. The 200 bundled Ceylon sources and manifest retain their original bytes; no old project-name references remain in maintained source/configuration/documentation.

## Initial findings from the legacy source

Legacy source root: `../ceylon-eclipse/`, inspected at commit `060c4faecb`.

| Source | Relevance |
| --- | --- |
| `typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/parser/Ceylon.g` | ANTLR 3 grammar containing lexer/parser behavior and AST construction actions; `compilationUnit` is the source-file parser rule. |
| `typechecker/antlr/Ceylon.nodes` | Definitions used to generate AST classes and traversal support. |
| `typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/` | Grammars for generating tree, visitor, walker, and validation helpers. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/treegen/` | Java generator driver/helpers. `Generate` currently writes to a relative `gensrc` path; adapt its output handling for Gradle. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/` | Parser/lexer diagnostic support, including `ParseError` and `LexError`. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/` | Handwritten AST infrastructure, including `Node` and `CustomTree`, that works with generated classes. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/TypeChecker.java` | Reference for later semantic phase ordering; not the entry point for the parser-only milestone. |
| `model/`, `common/` | Candidate sources for the small set of shared types required by the AST and, later, semantic analysis. |
| `language/src/`, `language/runtime/`, `language/runtime-js/`, `language/template/` | Candidates for investigating basic-type definitions and later runtime support. Do not import wholesale in the parser milestone. |

The grammar constructs Ceylon AST nodes directly. `Node` imports `Scope`, `Unit`, `Backend`, diagnostic classes, and `PrintVisitor`. Investigation established a working subset of 88 handwritten runtime source files: 72 model/common files and 16 frontend files, plus generation inputs. The chosen design keeps a real, isolated model core in a third `model` subproject and removes loader-specific helpers from `AnnotationTarget`. No language bootstrap is required for parsing. The spec records the exact inventory and a reproduced/fixed nested-interpolation lexer diagnostic bug.

## Milestone 0: establish the project contract

- [x] Write `AGENTS.md` with goals, boundaries, and collaboration/build expectations.
- [x] Write this initial plan with milestones and open design decisions.
- [ ] Record any further user decisions as they arise.

## Decisions intentionally left open

| Question | When to resolve |
| --- | --- |
| How should broader Java and compiled Ceylon binary metadata be loaded? | Spec 004 is closed after independent review (4.7). Spec 006 settles bounded unannotated String results and nullable text without implicit fences; inheritance/overload/JDK semantics and Ceylon metadata/ABI remain separate decisions. |
| What follows the façade-oriented text/effects milestone? | The user approved spec 006's bidirectional nullable-text scope. Richer Ceylon execution or Java access needs a separate scope decision. |
| How do Ceylon module names/versions map to caller-supplied classpath or JPMS inputs? | Before named modules. Spec 004 uses one internal unversioned Java classpath group, not a module per JAR or JPMS mapping. Named graphs/version mediation remain deferred. |
| What JVM backend, compiler/runtime calling convention and library metadata should be used? | Decide as reusable libraries become executable. Binary compatibility is not a goal; source compatibility aims for 100%. A matched compiler/runtime contract is still necessary. Spec 003 establishes source emission only for its scalar application boundary. |
| Which boxed language/runtime components should be reused for richer execution? | Before admitting classes, collections, callables, broader optional types or reification. Bounded String? uses Java references/null without a runtime artifact. No full runtime extraction is claimed by the scalar probe. |
| What follows the closed M8 reference-object milestone? | M9 spec 009 is approved for implementation (§9.3): direct inherited interface methods, exact class overrides and temporary Java default-method emission. Hierarchies, interface getters and the later runtime architecture remain separate decisions. String predicates remain parked. |
| How can dynamic Integer endpoints preserve M7's symmetric distance bound? | Before admitting them: choose a proven subset or explicitly decide runtime guard/failure semantics. Legacy optimized/generic offset directions differ outside the bound; spec 008 investigation records the evidence without choosing new behavior. |

Milestones 1–4 retain their historical closure. The open questions must be resolved at the corresponding expansion boundary; none invalidates the closed parser, checker, scalar application or Java utility-call milestones. Investigation evidence is not production implementation approval.

## Next action

Implement the approved [spec 009](../../specs/009-interface-implementations.md), using its
[investigation](../../specs/009-interface-implementations-investigation.md) and staged
implementation sequence. The approved scope is direct inherited
interface method bodies, exact-signature class actual overrides and disjoint
multiple direct interfaces, using ordinary Java defaults in the private
application representation. Interface hierarchies, computed interface properties,
bridges and initialization remain excluded. No unchanged library implementation
has a demonstrated complete executable closure in this boundary. Approval covers
the scope and temporary representation, not a permanent library ABI or broader
R2. Milestones 1–8 remain closed (§8.7); historical
implementation and review evidence is preserved.

Independent review of publication fix `c564a5b` has passed. Its implementation evidence in section 3.12 and independent review evidence in section 3.13 are preserved. No other chat was created or contacted, and no agent delegation or commits were used for Milestone 4.
