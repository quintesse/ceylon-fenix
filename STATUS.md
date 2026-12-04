# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

Task 6 round 4 is implementing CLI parity before Task 7. Entryless transformer
library compilation now uses `JvmLibraryCompileOptions`, the shared deterministic
JAR packager and `OutputPublication`; CLI comparison prerequisites use each
backend's library entry point. The product CLI remains on the old backend.
The switch-over criterion is entry-by-entry inclusion, with justified exceptions.

## Numbers

| Measure | Before round 3 | After round 3 |
| --- | ---: | ---: |
| Corpus pass | 1,339 / 2,050 | **1,471 / 2,050 (+132)** |
| Compiled / ran | 1,319 / 152 | **1,453 / 172** |
| Must-pass | 708 | **841 / 841** |
| Earlier passes lost | — | **0** |
| Normal tests | 876 tests: 803 pass / 73 fail | **886 tests: 813 pass / same 73 fail** |
| CLI comparison | no agreed manifest | **118 entries: old 93 pass / transformer 73 pass** |

`:jvm:corpus --offline`: **BUILD SUCCESSFUL**, Gradle **12m 27s**, corpus
**11m 58.861s**, eight workers. This concurrent CLI-comparison run exceeded ten
minutes; the earlier round-3 run was 9m 45s. Fresh checked language models and ASTs
remain mandatory per compilation; worker processes alone are reused/recycled.
`ceylon.language` compiled by Fenix: **0**; the three pinned runtime JARs remain.

## Normal suite

`test --offline --continue`: **BUILD FAILED**, **11m 56s**, with exactly the same
73 failure identities as the baseline (zero additions/removals). JVM 563/49,
CLI 145/24, typechecker 178/0 (tests/failures); zero errors or skipped tests.
There are ten more passing JVM tests. All 24 corpus smoke cases pass. This run
overlapped the CLI comparison and exceeded ten minutes. Logs are under
`build/round3/final-test.log`; the full corpus and CLI comparisons both succeed.

## Round 4 work in progress

- Library publication: all 15 checks now reach the actual compiler/consumer;
  6 pass, with remaining failures exposing generic encoding or ABI assertions.
  Focused entryless library coverage compiles Java and separate Ceylon consumers,
  checks null entry and rejects replacing an existing JAR. Corpus unchanged.
- Generic compatibility: public stock-javac mirrors detect invalid captured upper
  bounds and conflicting inherited arguments. Raw nominal types and erased method
  subsignatures retain Ceylon metadata/descriptors; checked result casts preserve
  results after receiver erasure. All 22 originally grouped CLI cases now pass;
  the 57-case generic corpus probe recovers 30 passes, now guarded (871 total).
- Minimum Integer: the Byte literal optimization now reuses legacy signed-literal
  parsing before visiting the positive operand. `byte-edges` and the focused
  minimum-Integer/Byte execution test pass; no measured corpus gain yet.
- Character arithmetic: the legacy primitive-widening path now explicitly widens
  normal Integer/Float operands too, so Java int-returning native hash methods do
  not multiply at 32 bits. `character-dispatch` and focused arithmetic execution pass.
- D4: preserve checked call results even when named arguments wrap a call after
  `CallBuilder.build`, deriving ordinary-call boxing from the checked node rather
  than Invocation's optional explicit-boxing state. `retained-refinements` and
  `streams-sequence-and-tuple-overnight-batch-exit` pass; `streams` advances to a
  local iterator member name collision. Four former D4 corpus cases now pass and
  are guarded (875 guards). Unknown and method-local signatures remain explicit.
- Empty conversion: reference casts now pass through Object before checking the
  intended target, avoiding Java's disjoint invariant generic-instantiation check.
  The existing `empty-mixed` oracle and focused singleton-tail execution pass.
- Prefix/postfix increment targets retain their lvalue form while arithmetic reads
  widen. The regression test covers all four increment/decrement operators. Both
  replay programs now compile all transformer library prerequisites: Float next
  rejects generic function values through the legacy JVM unsupported check; Byte
  compiles/runs but its Java observer requires the old generated Program owner.
- Full validation found and fixed a named generic-call regression: union return
  types erased to Object at declaration level must retain that Java result in
  helper signatures even when Ceylon instantiation narrows to Integer. The original
  Bug973 corpus case and an execution test pass; Bug973 is additionally guarded.
  The first full corpus attempt was stopped at 1,250 cases to apply this fix.
- Full round-4 validation is pending. No manifest, oracle or classification changed.

## Round 3 root fixes

Recovery counts below are incremental passes after each root fix, not the number
of cases whose first diagnostic advanced. Every new pass is guarded. One earlier
baseline spread-reference pass is additionally guarded after catching and fixing
an intermediate regression.

| Root / generic fix | New passes |
| --- | ---: |
| Language interface companions: use authenticated runtime `$impl` mirrors, matching legacy `setupCompanionClass` | 52 |
| External language declarations: run full legacy boxing/raw/erasure preparation | 9 |
| D3: select model-derived instance, outer-this, `$this`, companion or static owners for generic calls/default delegates/setters | 26 |
| D4 result types: retain checked Java result syntax through copies; infer assignment, conditional and array results | 26 |
| D4 writes: share helper-written locals/parameters through array cells, retaining loops, generic erasure and exceptional writes | 3 |
| LetExpr scopes: copy evaluations and freshen local/compiler-only-class bindings; preserve metadata-bearing binary names | 15 |
| Statement invocations: carry checked result hints on calls that bypass expression transformation | 1 |
| Binary ABI flags after source preparation: restore the scalar spread-reference baseline pass | 0 additional |
| **Total** | **132** |

Applying the legacy binary-loader erasure/untrusted-result flags after source
preparation restores the scalar spread-reference regression (zero additional
baseline gain). Focused execution covers companions, generic receiver dispatch,
mutable captures, loop tests, exceptional writes, lexical shadowing and spread
scalar results. TreeCopier preserves positions and checked result hints.

| Requested first-cause group | Before | Now | Baseline cases now passing |
| --- | ---: | ---: | ---: |
| `cant.resolve.location` | 84 | 20 | 54 |
| `prob.found.req` | 31 | 18 | 9 |
| `cant.inherit.diff.arg` | 29 | 47 | 0 |
| `already.defined` | 17 | 5 | 12 |
| `not.within.bounds` | 9 | 10 | 0 |
| D3 | 39 | 0 | 30 |
| D4 | 49 | 14 | 25 |

Two additional passes had other javac resolution codes. D3's 39 former first
failures all advance; later fixes bring 30 to pass. All nine enclosing-write
blockers advance. D4 still needs signatures involving unavailable/method-local
result types and broader statement normalization. D2's ClassFile model-loader
infrastructure was completed in round 2; no D2 first failure remains. Its label
and retained header-only prototype survive. The Phases and Deferred lists agree.

## Corpus by folder

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 54 | 3 | 54 |
| expression | 281 | 246 | 15 | 246 |
| interop | 149 | 7 | 0 | 11 |
| issues | 813 | 535 | 67 | 535 |
| metamodel | 25 | 15 | 11 | 11 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 10 | 3 | 10 |
| nativecode | 72 | 46 | 40 | 64 |
| quoting | 32 | 28 | 1 | 28 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 164 | 13 | 164 |
| structure | 392 | 338 | 14 | 339 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1453 | 172 | 1471 |

All 2,050 cases produced results. Full causes, generated Java and diagnostics are
under `jvm/build/corpus/`; `build/round3/before.tsv` is the comparison baseline.

## Native module context and package inputs

The 205 native-reference failures are omitted existing `native("jvm")` module
descriptors, not a missing implementation exemption for source language headers.
Examples reference Java `IntArray` and `Arrays.asList`. Legacy
`LanguageCompiler.loadModuleFromSource` discovers containing descriptors;
AbstractModelLoader loads the language ABI from binaries. Restoring those
batches' descriptors also introduces unavailable explicit inputs and affects
currently passing cases. No descriptor discovery or native-check weakening was
introduced. The authorized relabel changed **zero compiled/ran/pass outcomes**.

| Folder | Cases | Missing containing-module imports |
| --- | ---: | --- |
| expression | 2 | none |
| interop | 104 | ceylon.interop.java; javax.inject; validation-api; ws.rs-api; persistence-api; cdi-api |
| issues | 84 | ceylon.io; ceylon.math |
| metamodel | 3 | javax.inject; hibernate-jpa-2.1-api |
| statement | 10 | ceylon.interop.java |
| structure | 2 | none |

Versions and individual module contexts are in the corpus report. The separate
56 package-not-found cases were triaged without reclassification or input changes:

| Category | Cases | Evidence |
| --- | ---: | --- |
| Runner gaps | 15 | 7 imported-package prerequisites; 1 prior corpus-module output; 2 source-root/sibling contexts; 2 omitted Java module fixtures; 3 Java 8/9 external fixture packages |
| Missing Ceylon SDK | 15 | collection 6, interop.java 6, file 1, math.whole 1, buffer.charset 1 |
| Missing Java/third-party inputs | 25 | persistence/inject/ws.rs/validation/annotation/bind, Guava and other explicit APIs |
| Historical API | 1 | `ceylon.language.model` absent from the pinned runtime |

The legacy StructureTests harness compiles `structure/importIt` C1/C2 first;
Fenix's preserved batches do not. No corpus prerequisites were compiled in this
round. The per-case audit is `build/round3/package-triage.tsv`.

## CLI comparison

The agreed manifest has **118 entries**: 103 application programs and 15 public
library execution checks. Repeated argument runs do not inflate the denominator.
Inline fixtures and multi-program directories are represented explicitly in
`cli/src/test/resources/programs/manifest.tsv`; its companion manifest.md explains
the scope and original check locations. No product backend was switched.

| Eligible checks | Old backend | Transformer |
| --- | ---: | ---: |
| Applications | 82 / 103 | 73 / 103 |
| Public libraries with Java consumers | 11 / 15 | 0 / 15 |
| **Total** | **93 / 118** | **73 / 118** |

`:cli:cliPrograms --offline`: **BUILD SUCCESSFUL**, **8m 44s**. Rechecking the
additional argument oracles for eight programs takes **48s**, with identical
counts. Both paths use the same source batches, arguments, oracles and runtime.
The transformer has no library-publication entry point; those 15 checks report
that capability gap, rather than silently invoking the old library compiler.
Replay application prerequisites retain the existing CLI library path on both
backends. **Task 7 cannot start: 73 < 93**, including applications alone (73 < 82).

All 45 transformer failures, grouped by their first cause:

| First cause | Count | Manifest IDs |
| --- | ---: | --- |
| javac: conflicting Ranged inheritance | 8 | `upstream-nonempty-map-fold`, `upstream-private-iterator`, `generic-producers`, `upstream-nullable-fold`, `streams-inline-4107`, `singleton-map`, `map-source-defaults`, `map-private-boundaries` |
| D4: unavailable LetExpr helper signature | 3 | `streams`, `retained-refinements`, `streams-sequence-and-tuple-overnight-batch-exit` |
| javac: Ranged Subrange bound | 14 | `array-slices`, `tuple-validation`, `range-floor-stop`, `range-mixed`, `range-general-inline`, `streams-batch-exit`, `streams-view-stage-exit`, `streams-collection-composition-batch-exit`, `boxed-integer`, `boxed-float`, `boxed-byte`, `range-control-0`, `range-control-1`, `byte-replay-scalar` |
| Codegen: minimum Integer literal visited as positive literal | 1 | `byte-edges` |
| javac: Sequential cannot convert to Empty | 1 | `empty-mixed` |
| Runtime: Character arithmetic uses 32-bit multiplication | 1 | `character-dispatch` |
| Existing Float producer library prerequisite: unsupported source-library types | 1 | `float-replay` |
| Existing Byte producer library prerequisite: unsupported source-library types | 1 | `byte-replay` |
| Library publication API unavailable | 15 | `library-additive`, `library-binary`, `library-fixed-callable`, `library-base-iterators`, `library-list-positions`, `library-list-ordering`, `library-public-map`, `library-public-closures`, `library-callable-contracts`, `library-iterable-linkage`, `library-category-predicates`, `library-text-iteration`, `library-independent-iteration`, `library-self-protocols`, `library-source-client` |

The complete per-backend causes and execution output are under
`cli/build/cli-programs/`. The Character mismatch is 16515334144 expected versus
-664535040 actual. The minimum-Integer case fails while visiting the positive
9223372036854775808 operand of a negation. Neither oracle was changed.

## Remaining and newly exposed failures

The largest causes are the 205 omitted native contexts, 56 missing packages,
47 conflicting generic inheritances, 20 unresolved locations, 18 incompatible
types, 14 D4 signatures, 13 runtime NPEs, and 10 generic bound failures.

Newly exposed first causes relative to round 2 include conflicting inheritance
(+18), non-annotation constructors (5), before-super instance helper references
(4), incompatible types (3), D4 signatures (2), unresolved locations (2), runtime
NPEs (2), and missing abstract override / generic bounds / definite assignment /
illegal `this` identifier (one each). These are later blockers exposed by the
fixes, with no changed expectations or lost baseline pass.

## Switch-over exceptions

The five old-pass/new-fail library entries assert the old scalar backend's Java
carrier ABI. Legacy `structure/type/BasicTypes.src:71,293` uses boxed
`ceylon.language.String` for optional strings; the pinned calling convention is
preserved. These are criterion exceptions only; manifest outcomes stay failures.

- `library-base-iterators`: expects a nullable String/Finished union to return the old backend's unboxed Java String carrier by identity.
- `library-list-ordering`: compares optional String results with Java String by identity, incompatible with the historical boxed nullable signature.
- `library-public-closures`: passes Java String into optional String parameters, asserting the old backend's nullable carrier ABI.
- `library-callable-contracts`: passes Java String into optional String parameters, asserting the old backend's nullable carrier ABI.
- `library-text-iteration`: compares optional String results with Java String by identity, asserting the old backend's nullable carrier ABI.

## Open decisions

None required for round 4. Approved later work remains explicit Java/Maven test
inputs; SDK modules require a later milestone compiling their source with Fenix.
Do not drop imports or fabricate modules.

## Recent

- 2026-12-04: Round 4 added shared entryless transformer JAR publication and backend-specific CLI prerequisites; six library manifest checks pass; generic lowering is next.

- 2026-12-04: Round 3 corpus 1,339 → 1,471 (+132), 841 guards, no earlier pass lost; D3 implemented, D4 widened, omitted native contexts relabeled without outcome changes; CLI old 93/118 vs transformer 73/118; normal suite retains exactly the same 73 failures.
- 2026-12-04: Round 2 corpus 1,123 → 1,339 (+216), 708 guards; explicit ClassFile model loading completed; fresh models retained.
