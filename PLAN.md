# Ceylon Fenix: current implementation plan

Updated 2026-11-01. **M1–M9 are completed and closed after independent review.
M9 closure is limited to the approved scope of spec 009.**

Read [AGENTS.md](AGENTS.md) for the project contract and [README.md](README.md)
for the quick start. This file contains current status, next action and open
decisions. Detailed contracts stay in specs; dated evidence stays in
[docs/history/](docs/history/README.md). Read only the records relevant to the task.

## Direction

Revive and modernize Ceylon using JDK 25, a standalone Gradle build, ordinary
class directories/JARs and explicit local dependency inputs. Preserve language
semantics and aim for 100% Ceylon and `ceylon.language` source compatibility.
Prefer unchanged original `.ceylon` implementations and minimize justified native
adaptations. Changes to the library's Ceylon-facing API require explicit approval;
compiler APIs and legacy binary compatibility are not preservation constraints.

Parsing, semantic checking, dependency loading and code generation remain
separate responsibilities. No CMR, JBoss Modules, compiler fork, automatic remote
module discovery or dependency on the sibling legacy checkout is permitted.
Build-time resolution of explicitly declared Java dependencies remains allowed.

## Milestone status and evidence

Historical references such as “PLAN §8.7” now refer to the original numbered
sections in the linked records. Section numbers, commands, failures and approval
evidence are preserved. Historical pending statements do not override this table.

| Milestone | Current status / contract | Historical record |
| --- | --- | --- |
| M0: project contract | Established; [AGENTS](AGENTS.md) governs ongoing work | [Foundation](docs/history/project-foundation.md) |
| M1: parser | Closed — [001](specs/001-parser.md) | [§1.1–1.8](docs/history/milestone-01-parser.md) |
| M2: source typechecker | Closed — [002](specs/002-typechecker.md) | [§2.1–2.6](docs/history/milestone-02-typechecker.md) |
| M3: scalar JVM execution | Closed — [003](specs/003-jvm-scalar-execution.md); performance and publication fixes independently reviewed | [§3.1–3.13](docs/history/milestone-03-jvm-execution.md) |
| M4: explicit Java utilities | Closed — [004](specs/004-java-interop.md) | [§4.1–4.7](docs/history/milestone-04-java-interop.md) |
| M5: Java text/effects | Closed — [005](specs/005-java-text-effects.md) | [§5.1–5.4](docs/history/milestone-05-java-text-effects.md) |
| M6: nullable text | Closed — [006](specs/006-nullable-text-results.md) | [§6.1–6.3](docs/history/milestone-06-nullable-text.md) |
| M7: bounded integer loops | Closed — [007](specs/007-bounded-loops.md) | [§7.1–7.5](docs/history/milestone-07-bounded-loops.md) |
| M8: reference objects/formal interfaces | Closed — [008](specs/008-reference-objects.md) | [§8.1–8.7](docs/history/milestone-08-reference-objects.md) |
| M9: direct inherited interface methods | Closed after independent review — [009](specs/009-interface-implementations.md) | [§9.1–9.7](docs/history/milestone-09-interface-implementations.md) |

The earlier M8 [String-predicate proposal](specs/008-text-predicates.md) remains
**parked, not approved**. The completed [library reuse investigation](specs/language-library-reuse-report.md)
provides roadmap R1–R5, not blanket implementation approval. Its historical
record is [§8.5](docs/history/milestone-08-reference-objects.md#85-complete-jvm-language-library-investigation-2026-10-31).

## Next action: specify the next milestone

The recommended M10 candidate is inherited expression-bodied interface properties,
with exact class overrides and one evaluation per source read, initially using
the existing non-null scalar property types and direct interface satisfaction.
Investigate original semantics and define acceptance before implementation.
This is a recommendation, not an approved implementation contract; hierarchies,
generics, bridges and initialization remain separate decisions.

## Latest completed milestone: M9

Independent review covered [spec 009](specs/009-interface-implementations.md), the production changes
in `ScalarIr`, `ScalarLowering` and `JavaEmitter`, the new
`InterfaceImplementationCompilerTest`, CLI regression and separately named
[production acceptance](specs/experiments/009-interface-implementations/README.md#production-m9-acceptance).
The [M9 record §9.4–9.5](docs/history/milestone-09-interface-implementations.md#94-approved-implementation-and-focused-validation-2026-11-01)
contains implementation evidence. [Independent review §9.6](docs/history/milestone-09-interface-implementations.md#96-independent-implementation-review-2026-11-01)
found no actionable defects: 93 JVM tests, the new CLI regression, 345 production
acceptance processes (including 328 API rejection checks), and additional dispatch
probes passed. The user authorized M9 completion on 2026-11-01, recorded in
[closure §9.7](docs/history/milestone-09-interface-implementations.md#97-milestone-closure-2026-11-01).
Broader scope remains a separate specification decision.

Direct inherited shared methods, exact class actual overrides and disjoint direct
interfaces execute through ordinary Java defaults in the private application
representation. Clean offline check/prepareCompiler passed 228 tests; M9 production
acceptance passed 345 processes plus a 25-process focused fixture rerun. Existing
scalar, Java-interop, nullable-text, loop and object acceptances passed. A stronger
inherited nullable/effect test also passed after the clean run; production code
was unchanged. Independent review passed; M9 is completed and closed.

Interface-parent edges, computed interface properties, bridges, superclass
inheritance/initialization, defaulted/sequenced arguments, generics, reification,
runtime imports and broader Java loading remain excluded. No original library
implementation has a demonstrated complete unchanged executable closure here;
no permanent library ABI or dependency-policy change is selected. The explicit
approval remains recorded in [§9.3](docs/history/milestone-09-interface-implementations.md#93-user-approval-2026-11-01).

## Decisions intentionally left open

| Decision | Resolve when |
| --- | --- |
| Broader Java loading and compiled Ceylon metadata | Before extending the bounded explicit utility boundary; no implicit runtime imports |
| Named Ceylon modules, version mediation and classpath/JPMS mapping | Before named-module support; do not assume one JPMS module per Ceylon module |
| Library-mode backend layout, metadata and matched compiler/runtime calling convention | Before reusable library/native-source execution; legacy helper ABI reuse is an option, not a compatibility goal |
| Boxed scalars, generics, reification, collections and full runtime closure | At their roadmap boundaries; current scalar/reference applications establish no full runtime |
| Interface hierarchies, computed interface properties, bridges and initialization | In separately specified increments after the direct-method scope; M9 approval does not include them |
| Dynamic Integer loop endpoints | Before admitting them; preserve M7's symmetric distance bound or explicitly decide guard/failure semantics |

## Maintaining this plan

Keep current status and decisions here, implementation contracts in specs, and
commands/options in README.md and docs/usage/. Append dated implementation,
validation and review records to docs/history/ without rewriting earlier evidence.
Link the relevant record here instead of growing this file into another log.
