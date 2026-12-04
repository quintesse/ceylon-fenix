# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

**Task 7 stopped at the language/backend decision below. Phase 2 is not complete;
Phase 3 has not started.** `pre-switch` tags `1d2eb5c1180e381f892e260c152cd8ea3103c2b8`.
The attempted switch and bulk test cleanup were reverted. Product compilation,
source libraries and the CLI retain their pre-switch routing; no scalar-backend
files or existing tests were deleted. The five boxed optional-String ABI
exceptions are approved. Their observer migration remains part of Task 7.

Retained work fixes stock-Java boundaries exposed during the attempt: anonymous
native type ownership, type cases without a binding, qualified outer `this`,
self-captured local objects, constructor-argument helpers, nested while continues,
large primitive captures, oversized String constants and located literal diagnostics. Nine new
behavioral/diagnostic tests exercise the transformer directly. Runtime pins,
language sources/API, corpus inputs and CLI oracles are unchanged.

## Validation

The final focused checks and full corpus pass. The normal suite remains red at
the pre-existing backend cleanup boundary; Task 7 is stopped for the decision below.

| Check | Result |
| --- | --- |
| Final regressions + smoke | **34 / 34**, **48s**, zero failures/skips: 9 new transformer tests, 24 corpus smoke cases and the existing native-header execution test |
| Full normal tests before final reverts | **903: 828 pass / 75 fail**, **8m 59s**, zero skips; the same 73 baseline identities plus two native-module regressions, both removed/rechecked in the final focused run |
| Full corpus | **1,520 / 2,050 (+11)**, compiled **1,501**, ran **182**; **0** earlier passes lost; Gradle **10m 43s**, corpus **10m 42.724s**; **891 / 891** guards; saved-results enforcement after 12 guard additions passed in **28s** |
| CLI comparison | Last completed baseline: old **93 / 118**, transformer **107 / 118**, **7m 41s**; not rerun on retained code |

Retained JUnit changes: **0 deleted, 0 existing tests updated, 9 added**.
Categories: source scoping/ownership (3), control flow and
constructor order (2), JVM size limits (2), native ABI identity (1),
invalid-code diagnostics (1). Corpus guards: **12 added** (11 new passes and the
previously passing type-family regression). No existing failure is reclassified
or disabled. The retained production-code diff is **242 added / 21 removed**
lines; the removals replace implementation code, not old-backend deletion.
The old backend remains intact: **0 old-backend lines deleted**. The module-native
adjustment responsible for the two added full-suite failures, and its new test,
were reverted. A broader source-header projection was also reverted after corpus
validation found two earlier-pass losses (one guarded). Both lost cases pass again. No
complete normal-suite rerun followed these final reverts. `typechecker:test` was
up-to-date (178/0); the last full run had JVM 580/51 and CLI 145/24 (tests/failures).
Zero normal-test failures has **not** been achieved.

Exploratory results belong to the reverted switch, not the retained code: an
initial JVM run was **448 tests / 76 failures, 7m 32s**; after fixes and migration,
**70 selected tests / 17 failures, 1m 41s**. A later focused run verified source
bounds and wide captures. The experimental full CLI run was interrupted after
the blocking type-function diagnostic was established. Logs: `build/task7/`.

## Open decisions

The existing `float-replay` application and normal test
`CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers`
include `cli/src/test/resources/programs/language-slice/float-singleton/withReifiedFloatAbsence.ceylon`:
line 30 stores `value f=least`, applies both `Null` and `Nothing` later, and line
37 stores `value highest=Float.max`. These are **polymorphic first-class function
values**, not ordinary applied method references.

The inherited frontend deliberately rejects them for the JVM:
`typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/analyzer/ExpressionVisitor.java:7860,8609`
(`checkNotJvm`: “type functions are not supported on the JVM”). The reference
checkout has the same checks. There is no existing JVM transformer implementation
to port. Keeping this execution test while requiring zero failures needs an
explicit decision about this language/backend boundary:

- Approve changing these program references to explicitly applied monomorphic
  references, preserving the Float, absence and numeric output oracles; or
- Authorize a new general JVM lowering for first-class type functions beyond
  the legacy backend, with its representation and application semantics defined.

No such decision was inferred. The switch, observer/test migration, scalar
removal, ordinary CLI acceptance conversion and usage/README rewrite remain
unfinished. Resume Task 7 after this decision; only a completed switch advances
the goal to Phase 3 (breadth) in `transformer-backend.md`.

Approved ABI observer migrations still pending:

- `library-base-iterators`: nullable String/Finished results use boxed String identity.
- `library-list-ordering`: optional String results use boxed String identity.
- `library-public-closures`: optional String parameters use runtime String boxes.
- `library-callable-contracts`: optional String parameters use runtime String boxes.
- `library-text-iteration`: optional String results use boxed String identity.

Other exposed switch failures still need work: default batches importing Java
JAR modules without changing native-header semantics; generic method-local types
in stock-Java bounds; comprehension iterator helper collisions; Java type/package
prefix captures; and historical runtime effects versus scalar-only test oracles.
These were not hidden by changing expectations or deleting execution tests.

## Corpus

Final retained-code reports and Java are in `jvm/build/corpus/`; logs and the
baseline/after audit are in `build/task7/`. The final run exceeded ten minutes.
It contains all 2,050 fresh-model outcomes. No earlier pass was lost. The first
full attempt with the now-discarded source-header projection was 1,521/2,050
(14 gains, two losses, one guarded), **10m 55s**; it was rejected, not retained.
The two lost cases passed after rollback in **2 / 2**, **6s**.

The pre-session baseline was **1,509 / 2,050**, compiled **1,491**, ran **178**,
and **879** guarded passes. No D3 first failure remained;
D4 helper signatures, source/method-local generics, Java API inputs, native module
contexts, serialization and runtime metamodel integration still needed work.
`ceylon.language` compiled by Fenix: **0**; the three pinned runtime JARs remain.

## Recent

- 2026-12-04: Task 7 tagged `pre-switch`; retained nine regressions, corpus 1,509 → 1,520 (+11), 891 guards, zero losses; reverted incomplete switch/test cleanup and stopped for the first-class type-function decision.
- 2026-12-04: Round 4 CLI transformer 107/118 vs old 93, five approved historical-ABI exceptions; corpus 1,509/2,050, 879 guards; normal tests 892 with 73 baseline failures.
