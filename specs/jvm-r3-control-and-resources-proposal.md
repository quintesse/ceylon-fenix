# Approved M163–M170 R3 control and resources batch

Approved on 2026-11-24 against closed M162 (`ba8d4be`). The batch
authorizes implementation, independent review and one local closure commit
per successful milestone.

## Goal and baseline

Move R3(a) and R3(c) toward a representative exit by executing a scoped
resource workflow with optional reference selection, type dispatch, typed
failure and nested cleanup. The [R3 roadmap](language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)
also requires negative admission, documented reference conversions and an
updated class-level closure inventory. M140 already supplies its lazy record
mapping witness. M141–M146 supply bounded defaulted and variadic calls.
M147–M156 supply singleton switches, assertions, two exact throwable kinds
and finally. M161–M162 supply abrupt expression completion and the original
`nothing` getter. Reuse those witnesses for their distinct behaviors.

Staged M162 CLI probes under `build/r3-m162-planning/` typechecked an
optional source-reference join/default, a mixed Integer/source-reference
type-case switch, two exact catches, and a Destroyable resource statement.
The JVM compiler rejected each with located diagnostics: reference
conditional/default carrier, named-singleton-only switch, and one-catch/no-resource
try admission. A separate Integer/source-reference conditional returned through
a helper and narrowed with `if (is Label item)` compiled and printed `label`
under `java.base`. That existing union transport is the switch starting point.
The probes used `java --class-path "cli/build/parser/lib/*" cli/typecheck.java
<source>` and the same classpath with `cli/compile.java --out <out> --entry
run <source>`. Separate in-memory probes found that `Throwable?` parameters
and source satisfaction of `Destroyable` are rejected by JVM admission.
The checker itself rejects a saved Destroyable as a resource. These are
focused baseline observations.

## Proposed sequence

| Milestone | Executable result and acceptance | Prerequisites and scope |
| --- | --- | --- |
| **M163 Optional reference expressions** | `find(flag) else makeFallback()` returns a source `Label` through a typed helper. `find` joins `Label` and null through an `if` expression. Trace both paths, one evaluation per operand, receiver identity, and a skipped throwing fallback. | Existing exact source reference and nullable carriers, `ScalarLowering` selection and `ExpressionRegions`. Start with a concrete nongeneric source class. Keep unrelated joins and wider result domains separately diagnosed. |
| **M164 Exhaustive type-case switches** | Switch on an effectful `Integer\|Label` producer. Statement cases print the Integer or read `Label.text`. Expression cases return String. Require a single selector read, case-local checked narrowing and lazy arms, alongside the existing singleton cases. | Existing heterogeneous transport and checked `is` narrowing. Limit to two disjoint, runtime-testable alternatives in the established Integer/source-class domain, with plain selector expressions. Leave generic/reified tests, mixed literal/pattern cases and wider result carriers open. |
| **M165 Multiple exact catches** | One try catches `OverflowException` or `AssertionError` in two explicit clauses. Trace both handlers, unmatched propagation from an inner single-catch try, rethrow identity, sibling handler isolation and finally once. | Extend the existing catch IR/emitter and cleanup analysis. Retain existing restrictions on outward control from explicit finally. Leave union handlers, inferred catches and arbitrary throwable classes open. |
| **M166 Throwable transport and resource protocol dispatch** | Pass each existing exact failure through checked `Throwable` and `Throwable?` boundaries with identity intact. Call `destroy(Throwable?)` and `release(Throwable?)` through the original protocol types, including a null normal path and a narrowed cause read. | Check original bootstrap `Usable`, `Destroyable` and `Obtainable` declarations by identity. Verify the private `java.lang.Throwable` carrier fits the two native owners and pinned upstream erasure. Prove the interface slots and class owners in embedded and explicit runtime modes before admitting resource syntax. General Throwable construction, broad catch, Java exception interop and a public ABI stay open. |
| **M167 Single Destroyable resource** | `try (lease = Lease()) { … }` constructs once, destroys once, and passes null on normal/return completion or the same primary failure on unwind. Verify cleanup-only failure, distinct suppressed cleanup failure and self-suppression by identity using a Java observer where needed. A failed initializer triggers no destroy. | M166 and established try/finally lowering. Preserve user catch/finally outside cleanup. The pinned legacy lowering supplies the semantic comparison for primary failure and suppression. Restrict to source resources and original protocol slots. |
| **M168 Single Obtainable resource** | `try (lock) { … }` reuses a saved source object across two acquisitions. Verify obtain before body, release after body, failed obtain with no release, and the body failure passed to release. | M166–M167, sharing failure preservation and cleanup lowering. Leave non-source and Java AutoCloseable resources out. |
| **M169 Ordered resource lists** | `try (lease = Lease(), lock)` evaluates left to right and cleans right to left. If the final obtain fails, the earlier resource still cleans up. Exercise return and loop exits where admitted, primary and suppressed identity/order, and user handler/finally order. | M165, M167–M168. Admit direct Destroyable constructions with at most one final Obtainable. Keep other list shapes diagnosed until the ordering decision below. |
| **M170 Packaged witness and R3 exit audit** | Run one exact trace through embedded classes/JAR and explicit linked classes/plain/executable JAR under `--limit-modules java.base`. Include optional selection, type-case dispatch, partial acquisition failure and typed recovery. Verify linked owner uniqueness, source-map provenance, exit, stdout and stderr. | M163–M169. Inventory source-linked versus packaged bodies, actual class entries and symbolic dependency closure for the exercised slice, and provenance and ownership of native/generated classes. Audit admitted reference conversions and their negative tests. Classify each original R3 exit requirement from evidence. |

## Implementation and validation

Use checked declaration identity from the existing frontend. Start with
`ScalarLowering`, `ScalarIr`, `ExpressionRegions` and `JavaEmitter`;
inspect `LanguageRuntime` for native owner selection. Keep the resource
primary Throwable private to each acquired scope. The existing finally
path alone would replace an in-flight exception with a cleanup failure.
Match the pinned resource lowering, including the self-suppression guard
and cleanup around each successfully acquired resource. Use the two owners
already provided by the verified runtime products. If the protocol probe
requires a new shared cross-artifact ABI or a wider runtime closure, pause
at M166 and revise the remaining route from that evidence.

The pinned execution specification (`typechecker/en/modules/execution.xml`)
describes evaluating all resource expressions before calling `obtain()`.
The pinned JVM `StatementTransformer` nests evaluation and obtain for each
resource before proceeding to the next expression. M169 puts any Obtainable
last so that these orderings agree for admitted lists. Expanding beyond that
boundary requires a decision on the observable order of later resource
expressions relative to earlier `obtain()` calls.

For M170, audit reference widening/refinement, optional presence/default,
union transport/recovery, erased arguments/results and bridge casts,
callable and collection boundaries, and throwable conversion. Document
carrier, proof for each narrowing, coverage and known exclusions. Compare
class inventories and dependencies with JDK tools and verify actual packaged
execution. Keep new ordinary cases in existing JVM families and reserve
new launch variants for the packaged witness or a concrete linkage risk.
Each milestone gets a focused pass, one fresh timed completion run on
frozen inputs and independent review. M162 recorded 647 tests in 571.9499044
seconds, leaving 58.05 seconds against the strict 630-second limit. Use the
clean offline command if production build or generator changes require it.
[Validation workflow](../docs/usage/development-feedback.md) ·
[M162 evidence](../docs/history/milestone-162-original-nothing-getter.md)

The batch prioritizes resource lifetime over more standalone ordering
owners, general call conventions and fixed-pair snapshots. It leaves wider
unions, general catch and throw, broader callable/default/variadic domains,
Character representation and remaining collection and comprehension
boundaries for reassessment against the R3 audit. The audit may support a
representative R3 closure only where all agreed exit evidence exists.
Full mixed-library build, new standalone getter publication, library API
changes and broader runtime ABI are outside this proposal.
