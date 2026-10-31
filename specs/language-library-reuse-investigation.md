# Investigation instructions: reuse the legacy Ceylon language library

Status: **investigation brief, not an approved implementation specification**.
Prepared at the user's request after the M8 String-predicate proposal. This task
reopens the next-milestone recommendation around broad library reuse. It does not
authorize production implementation, a new runtime architecture or a changed ABI.

## Objective

Preservation priority clarified by the user on 2026-10-31: retaining as much
original `ceylon.language` code as possible is a final goal and evidence of compiler
progress. Preserve its Ceylon-facing public API and observable contract; any exception requires
an exceptionally strong justification and explicit user confirmation before
implementation. Aim to keep `.ceylon` files byte-for-byte unchanged. Native code
has more adaptation flexibility, but should remain as close to upstream as
practical. Prefer compiler prerequisites over rewriting library implementations
to accommodate current compiler limitations. Record and justify source differences.

The public API preservation requirement applies only to `ceylon.language`, not to
compiler APIs. Compiler interfaces may be redesigned freely. Aim for 100% Ceylon
language and library source compatibility; binary compatibility is not a goal.
Evaluate legacy calling conventions as source-reuse options, not mandatory binary
compatibility constraints. Matching the selected compiler/runtime contract remains
necessary for correct execution.

Determine a concrete, evidence-backed path to reuse the **complete legacy Ceylon
language library on the JVM**, preserving as much real implementation as possible.
The user accepts prioritizing prerequisite language features over immediately
adding individual String intrinsics. Do not assume the current scalar backend's
restrictions are the desired permanent architecture.

Answer: what can be brought over unchanged, what requires mechanical adaptation,
what requires compiler/runtime work, what remains tied to obsolete infrastructure,
and in which order can Fenix reach a usable, independently built library?

Investigate wholesale reuse seriously. Do not stop at saying that String has many
dependencies, or recommend reimplementing one method at a time without comparing
the total costs. Equally, do not equate copying source files, compiling Java helpers,
loading a JAR or running one method with restoring the whole library.

## Starting state and working rules

1. Read AGENTS.md, PLAN.md, README.md, IMPORTS.md, specs 002–007, the proposed
   `008-text-predicates.md` and its experiment notes. Read relevant current sources.
   Verify HEAD and complete working-tree status before editing. Expected HEAD when
   this brief was prepared: `eead4df16886933145a3a30ea751d3a5eaef7850`. M1–7 are
   closed after independent review. Preserve newer work and existing uncommitted
   PLAN/spec/probe files; never reset them to the expected baseline.
2. Consult `../ceylon-eclipse/PROJECT_OVERVIEW.md` and actual sources as read-only
   reference. Verify its revision; previously inspected revision was
   `060c4faecbcf0f334565832354683b4bb1d31e2c`. No builds or edits in that checkout.
3. Planning/investigation only. Disposable source copies, temporary adapters and
   executable probes may live under `build/`. Preserve useful original probe
   sources and reproduction instructions under `specs/experiments/`. Keep copied
   source headers, licenses and exact path/revision/adaptation provenance even in
   experiments. Do not put generated classes, JARs or logs in source control.
4. No production changes, commits, publication, delegation or contact with other
   chats. Resolve routine investigation mechanics independently. Record proposals
   as proposed; seek approval for the eventual production scope and material
   semantic/architecture/dependency decisions.
5. Preserve JDK 25 minimum and ordinary Gradle/JDK tooling as the target. Final
   builds must regenerate from controlled inputs without the sibling checkout,
   old JDK bootclasspath, Ant, a preinstalled Ceylon distribution or compiler fork.
   Ordinary JARs/class directories, explicit local dependencies, no compiler-time
   downloading or repository discovery, no CMR/JBoss Modules/.car requirement.
   A language runtime JAR is a legitimate option to investigate, not an approved
   production dependency. Distinguish build-time dependencies from application
   runtime dependencies and from compiler-time semantic loading.

## 1. Define and inventory the complete target

Treat the initial target as the JVM implementation of `ceylon.language`, including
its public subpackages, core types, collections/iteration, functions, exceptions,
annotations and metamodel facilities. Inventory the exact boundary from this
revision rather than assuming a directory contains all of it. The separate SDK,
JS backend, IDE and distribution tools are not automatically part of this target.

Identify sources in `language/src`, `language/runtime`, `language/template`, relevant
compiler-java runtime/helper/metadata packages, shared model/common code and
generated outputs. Read the legacy build files to learn the source graph and
generation steps; do not inherit that build. Check generated interface helpers,
annotation classes and Ceylon declarations referenced from handwritten Java.

Produce a machine-readable inventory and a concise summary. For each source group
record owner/package, language, handwritten/generated/native status, generator
input, license/provenance, build inputs and runtime role. Classify each dependency
as required for library implementation, compiler emission/ABI, reflection or
reification, optional service, build tooling, or obsolete infrastructure. Use
actual symbols and call paths, not imports alone or directory names.

Build a dependency graph with strongly connected components. Show which cycles
join handwritten Java, generated Ceylon code and compiler/runtime support. Count
the groups and unresolved symbols. Separate the full-library target from any
initial executable slice; list every proposed deferral instead of silently removing
metamodel, process support or difficult collection members from "wholesale".

## 2. Establish how the legacy library is built and bootstrapped

Trace the complete route from checked-in inputs to a JVM language-library artifact:
templates/code generators, native declaration selection, Java and Ceylon compilation
order, generated classes, metadata and packaged resources. Determine which outputs
exist only after running the legacy compiler and which are genuine maintained Java
sources. Do not mistake stale generated files or an existing distribution for an
independent source build.

Explain the compiler/library cycle precisely. Compare practical bootstrap routes:

- Building the Java/runtime foundation first, then compiling remaining Ceylon
  sources with Fenix once their required features exist.
- A staged mixed Java/Ceylon build with justified intermediate artifacts.
- A reproducible bootstrap seed strategy, if necessary: provenance, regeneration,
  verification, dependency inputs and removal/self-hosting plan. Historical binaries
  may be inspected as evidence, but final dependence on a prebuilt legacy
  distribution violates the current contract and must not be silently introduced.

Identify the minimum compiler capability needed for each stage and the capability
needed for the whole library. Distinguish support needed to **call** existing library
code from support needed to **compile** its Ceylon implementation. A working Java
build of part of the runtime does not establish either capability for Fenix users.

## 3. Trace the compiler-to-library contract

Starting with actual legacy emitted code and runtime declarations, document:

- Java representations of Integer/Boolean/String and other basic types; boxed and
  unboxed boundaries; identity/equality and null/Anything/Object/Basic/Nothing.
- Construction, classes/interfaces/inheritance, interface implementation helpers,
  properties/getters/setters, top-level functions/values, and initialization order.
- Generic methods/classes, variance, erasure/bridges and reified type descriptors.
- Callable representations, closures/captured mutable variables, defaulted and
  sequenced parameters, tuples and argument conventions.
- Iterable/Iterator/Finished, collections and arrays, protocol calls versus direct
  loop optimizations, and exception/error representation and propagation.
- Native JVM declaration linkage, generated names, annotations/metadata, reflection,
  metamodel initialization and module/package lookup.

For each, provide an actual declaration, generated-call shape or checked-in legacy
test, runtime target, and Fenix gap. Classify contracts as observable language
semantics, ABI requirements, optional optimizations, or legacy integration choices.
Do not preserve accidental optimization differences as language rules without
investigation; the M7 extreme-range offset discrepancy is a concrete caution.

Map canonical frontend declarations to runtime targets. Compare reusing the old
calling convention with a bounded adapter and with a new convention; quantify
what code must change under each. Source-library reuse does not require promising
compatibility with every third-party legacy Ceylon binary. Treat those as separate
decisions, and do not accidentally make generated Program's layout a public ABI.

## 4. Determine frontend and binary-model integration needs

Fenix already checks embedded language declaration sources. Investigate whether
those invocation-owned models can remain the semantic authority while runtime
linkage uses a controlled library artifact, and how version/signature agreement
would be verified. Compare that approach with loading compiled Ceylon metadata.

Do not assume broad Java interop is required to call the language runtime: its
compiler-known identities and ABI may support a distinct integration boundary.
Conversely, do not route Ceylon binaries through the bounded plain-Java loader,
strip their metadata, or fabricate models to make signatures fit. Preserve genuine
declarations, type arguments, flow/narrowing and fresh invocation ownership.

Trace what is actually needed from legacy model loaders, mirrors, metadata readers
and runtime module registration. Identify separable parts and exact CMR/JBoss
couplings. Show how explicit local runtime/dependency inputs could satisfy necessary
lookup without remote discovery or one-Ceylon-module-per-JPMS assumptions.

## 5. Assess JDK 25 and infrastructure removal

Try standard javac/JavaCompiler and ordinary Gradle orchestration on isolated,
provenance-recorded source copies. Record the first genuine blockers and follow
their dependency closure. Classify failures: missing generated library class,
unsupported JDK API, javac-internal dependency, ABI mismatch, resource/generator
input, or build-only issue. Do not repeatedly add empty stubs to silence errors.

Inspect class initialization and runtime paths, not just whether the JAR compiles.
Check reflection/metamodel loading, resource access, service loading, module lookup
and invocation helpers for hidden distribution/repository assumptions. Separate
language runtime code physically located under compiler-java from compiler-only
code; package placement alone is not justification to copy the compiler.

Identify mechanical modernization edits versus semantic changes. Inventory license
and notice requirements by source group, especially boundaries between language
runtime, backend and compiler-fork material. Do not give a blanket licensing
conclusion based on the repository's root license.

## 6. Run representative, reproducible experiments

Use independent experiment directories, explicit paths and timeouts. Start by
compiling actual reusable code and expand to a coherent closure. A failing probe
with a traced missing dependency is useful evidence; a fake successful stub is not.
Choose probes covering these architectural boundaries:

| Probe | Evidence sought |
| --- | --- |
| Real legacy String operations with actual boxed and unboxed signatures | Correct carriers, Unicode/null/equality behavior and the exact supporting closure; compare String, Character and List argument paths. |
| Generic collection and iterator | Genuine elements, Finished termination, empty/nonempty cases, type arguments and runtime descriptors. |
| Ceylon-implemented library function | Real generation/bootstrap requirement, not only handwritten Java feasibility. |
| Class/interface/property and callable-based operation | Actual dispatch, constructor/default/bridge conventions and closure representation. |
| Exception and representative metamodel use | Exception identity, reification/reflection initialization and any remaining module/repository coupling. |
| Existing scalar application linked to the experiment runtime | Coexistence with current carriers; no accidental boxing/null/evaluation changes. |

Do as much as the evidence permits without production changes. For each probe,
state whether it exercises raw Java runtime calls, a standalone lowering sketch,
the real Fenix frontend, the unchanged production backend, or a historical binary.
Do not claim Fenix support from a Java-only control. If a probe is blocked, preserve
the exact error and next dependency to resolve instead of marking it passed.

Preserve useful source and a runner under specs/experiments; log exact commands,
JDK/version/revision, exit status, stdout/bytes, classpath, and resulting artifact
dependencies under build. The eventual reproduction must not rely on undeclared
files in the sibling checkout. Distinguish source inspection from executed tests
and enforced isolation from simply using explicit paths. Never execute enormous
Integer spans to test overflow.

## 7. Compare architectures and derive prerequisite milestones

Compare at least these alternatives on concrete evidence:

1. Reuse the full JVM language runtime with its existing ABI, modernizing its build
   and only necessary infrastructure seams.
2. Reuse the same library in coherent stages, retaining a credible path to complete
   coverage and explicitly tracking the omitted closure at each stage.
3. Continue scalar specialization/intrinsics with later runtime integration, as a
   cost/risk baseline rather than the predetermined recommendation.

Evaluate retained source, adaptation burden, JDK compatibility, language fidelity,
compiler/backend complexity, bootstrap reproducibility, metamodel support, artifact
dependencies, test coverage and long-term maintenance. Estimate relative effort
with evidence/confidence; avoid fabricated precise schedules. Identify any blocker
that cannot be reconciled with the current project contract and present concrete
options requiring approval. Do not weaken the contract unilaterally.

Produce a feature-dependency matrix derived from the library's actual source and
ABI. Distinguish parsing/typechecking already available from missing executable
lowering. Prioritize foundational capabilities with the greatest verified library
coverage, even if the next milestone becomes classes, generic dispatch, callables,
boxing or another prerequisite instead of text operations. Do not presume that
all language features must be finished before any useful runtime slice can work.

Propose a sequence of small runnable milestones leading to the complete target.
For each specify the exact newly reusable library group, prerequisite language
features, ABI/runtime changes, admission/exclusions, one useful end-to-end program,
focused acceptance, exit criteria and what remains unproven. Explain which step
breaks the bootstrap cycle and which establishes an independent source rebuild.

## 8. Preserve established guarantees and report decisions

The proposed transition must account for M1–7 behavior: declaration identity,
nullable snapshots/unchecked Java results, left-to-right single evaluation, short
circuiting and abrupt completion, scalar overflow, M7's bound/transfers, complete
batch rejection before emission, diagnostics/source maps, generated-name isolation,
javac input isolation, dependency validation and nonreplacing output publication.
Identify necessary adaptations and regressions explicitly. Do not silently broaden
accepted programs or change those semantics to accommodate a copied runtime.

Deliver:

1. A concise recommendation answering whether wholesale reuse is feasible under
   the project contract, what "wholesale" includes, and what remains uncertain.
2. Source/provenance inventory, dependency graph/cycles, bootstrap diagram and
   compiler/runtime ABI and feature-gap matrices with concrete source anchors.
3. Reproducible successful and failed experiments, with evidence classifications
   and artifact/dependency results. State unexecuted parts plainly.
4. Architecture comparison and a complete staged roadmap toward library reuse;
   avoid an isolated first step with no account of the remaining library.
5. A proposed replacement M8 specification and implementation sequence for the
   recommended next prerequisite/capability, with concrete acceptance examples.
6. Specific approval decisions: runtime packaging/input policy, ABI/representation
   strategy, bootstrap artifacts, necessary new language scope, any adaptation of
   legacy semantics, and any unavoidable boundary conflict. Separate routine
   mechanics from decisions that change architecture or supported behavior.

Update PLAN with the investigation status and preserve all earlier milestone and
String-predicate evidence. Keep the old predicate proposal parked unless the new
evidence supports it as the next step. Do not rewrite README to describe proposed
support as implemented. Finish with an approval-ready recommendation; do not begin
production implementation as part of this investigation.
