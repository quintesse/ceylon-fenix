# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

Task 6 round 4 is complete. Task 7 can start under the entry-by-entry CLI criterion
with the five historical-ABI exceptions below: every old-passing application
passes, and 88 of the old backend's 93 passes are shared. The product CLI and
`CeylonJvmCompiler` still use the old backend; no switch-over was performed.
The pinned language sources/API, corpus batches, oracles and classification are
unchanged. `ceylon.language` compiled by Fenix: **0**; the three pinned runtime
JARs remain. The next task is the switch-over and its required test cleanup.

## Numbers

| Measure | Before round 4 | After round 4 |
| --- | ---: | ---: |
| Corpus pass | 1,471 / 2,050 | **1,509 / 2,050 (+38)** |
| Compiled / ran | 1,453 / 172 | **1,491 / 178** |
| Must-pass | 841 | **879 / 879** |
| Earlier passes lost | — | **0** |
| Normal tests | 886: 813 pass / 73 fail | **892: 819 pass / same 73 fail** |
| CLI comparison | old 93 / transformer 73 | **old 93 / transformer 107**, of 118 |

## CLI comparison

`:cli:cliPrograms --offline`: **BUILD SUCCESSFUL**, **7m 41s**. All 236
program/backend runs are fresh and include every argument oracle. Inputs,
expectations and manifest entries are unchanged. Library prerequisites now use
each backend's own library compiler, with prior artifacts as explicit dependencies.

| Eligible checks | Old backend | Transformer |
| --- | ---: | ---: |
| Applications | 82 / 103 | **100 / 103** |
| Public libraries with Java consumers | 11 / 15 | **7 / 15** |
| **Total** | **93 / 118** | **107 / 118** |

The criterion in `agent-tasks.md` requires passing every old-passing entry,
with one-line justifications for exceptions. There are exactly five old-pass /
transformer-fail entries; all assert the old scalar backend's Java String-carrier
ABI. Legacy `structure/type/BasicTypes.src:71,293` uses boxed
`ceylon.language.String` for optional strings. The historical calling convention
is preserved; these entries remain reported as failures, not reclassified passes.

- `library-base-iterators`: expects a nullable String/Finished union to return the old backend's unboxed Java String carrier by identity.
- `library-list-ordering`: compares optional String results with Java String by identity, incompatible with the historical boxed nullable signature.
- `library-public-closures`: passes Java String into optional String parameters, asserting the old backend's nullable carrier ABI.
- `library-callable-contracts`: passes Java String into optional String parameters, asserting the old backend's nullable carrier ABI.
- `library-text-iteration`: compares optional String results with Java String by identity, asserting the old backend's nullable carrier ABI.

The other six transformer failures also fail with the old backend: `streams`
(local iterator helper collides with `next`), `float-replay` (legacy JVM rejection
of generic function values), `byte-replay` (observer requires the old generated
Program owner), `library-fixed-callable` (invariant Java Callable expectation),
`library-iterable-linkage` (Java carrier ABI and omitted sibling Java observer),
and `library-independent-iteration` (old Java-carrier identity assertion).
Both replay programs now compile all transformer library prerequisites.
Full diagnostics and execution output: `cli/build/cli-programs/`.

## Root fixes and recoveries

CLI gains below are incremental passes, including entries that also failed on
the old backend. Corpus gains are separately grouped by original first cause,
since the lowering fixes interact. All 38 new corpus passes are guarded.

| Root | Generic fix | New CLI passes |
| --- | --- | ---: |
| Library publication | Entryless `compileLibrary(JvmLibraryCompileOptions)` shares the deterministic JAR packager and `OutputPublication`; Java and Ceylon consumers are covered | 6 |
| Bounds / conflicting inheritance | Legacy fork Check skipped both checks; stock-javac public mirrors drive raw applications/bounds, erased method subsignatures and result casts. No name-based cases | 23 (all 22 targeted applications, plus `library-category-predicates`) |
| Minimum Integer | Byte literal optimization reuses signed parsing before visiting the positive operand | 1 (`byte-edges`) |
| Character arithmetic | Explicit primitive operand widening preserves Ceylon Integer/Float width; increment/decrement targets retain their lvalue form | 1 (`character-dispatch`) |
| D4 results | Ordinary calls retain checked result syntax across later named-argument lets; use checked boxing and declaration-level union erasure | 2 (`retained-refinements`, `streams-sequence-and-tuple-overnight-batch-exit`) |
| Reference conversions | Reference casts pass through Object before the intended runtime target check | 1 (`empty-mixed`) |
| **Total** | | **34** |

Corpus gains by the original first failure: **28 conflicting inheritances**,
**3 bound failures**, **5 D4 failures**, **2 incompatible conversions**. Generic
encoding, checked result hints and casts together account for all 38. Details of
the stock-Java rules and their legacy evidence are in `transformer-backend.md`.
The Bug973 generic named-call regression found during validation was fixed and
its existing guard retained; a new execution test verifies narrowing/unboxing.
Six new behavioral tests cover libraries, generic defaults/slices, minimum
Integer, scalar width/increment lvalues, Empty tails and erased generic results.

## Standalone test timing

`test --offline --continue`: **BUILD FAILED**, **8m 4s**, run alone with no corpus
or CLI comparison overlap. Exactly the same **73 failure identities** as round 3
(zero additions/removals): JVM **569/49**, CLI **145/24**, typechecker **178/0**
(tests/failures); zero errors/skips. Typechecker tests were up-to-date. All six new
tests and all 24 corpus smoke cases pass. The earlier standalone run was 7m 49s;
the final code was rerun after fixing Bug973. Log: `build/round4/final-test.log`.

## Full corpus

`:jvm:corpus --offline`: **BUILD SUCCESSFUL**, Gradle **10m 49s**, corpus
**10m 48.225s**, eight workers, no concurrent CLI/test run. This exceeds ten
minutes; the requested standalone normal-suite timing is under ten minutes.
Fresh checked models and ASTs remain mandatory; only worker processes are reused.
The first attempt was stopped at 1,250 cases to fix Bug973. The final run produced
all 2,050 outcomes with no earlier pass lost. A report-only guard enforcement
passes after adding the last four guards; no compiler outcome was reclassified.

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 54 | 3 | 54 |
| expression | 281 | 252 | 15 | 252 |
| interop | 149 | 7 | 0 | 11 |
| issues | 813 | 562 | 73 | 562 |
| metamodel | 25 | 15 | 11 | 11 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 10 | 3 | 10 |
| nativecode | 72 | 46 | 40 | 64 |
| quoting | 32 | 28 | 1 | 28 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 164 | 13 | 164 |
| structure | 392 | 343 | 14 | 344 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1491 | 178 | 1509 |

Reports and generated Java: `jvm/build/corpus/`; before/after audits and logs:
`build/round4/`. The preserved baseline is `build/round4/before.tsv`.

## Remaining work

No D3 first failure remains. D4 is down from 14 to 5 first failures; unknown or
method-local helper signatures still need statement normalization. Generic
conflicts fall from 47 to 18; bounds from 10 to 9 (three original bound cases pass,
two later bounds are exposed). Source-declared generic ancestry and unresolved
source types remain outside the binary-mirror normalization. Other large groups
are 205 omitted native module contexts, 56 missing packages, 20 unresolved Java
locations, 18 incompatible types and 13 runtime NPEs. Inputs were not weakened.
The package/native-context audits remain under `build/round3/`.

## Open decisions

None required for round 4. Approved later work remains provisioning Java/Maven
APIs as explicit Gradle test inputs. SDK modules require a later milestone
compiling SDK source with Fenix. Do not drop imports or fabricate modules.

## Recent

- 2026-12-04: Round 4 CLI transformer 73 → 107/118 vs old 93; all old-passing applications pass, five historical-ABI exceptions documented; corpus 1,471 → 1,509 (+38), 879 guards, zero losses; standalone test 8m 4s with the same 73 baseline failures.
- 2026-12-04: Round 3 corpus 1,339 → 1,471 (+132), 841 guards; D3 implemented, D4 widened; CLI old 93/118 vs transformer 73/118.
- 2026-12-04: Round 2 corpus 1,123 → 1,339 (+216), 708 guards; explicit ClassFile model loading completed; fresh models retained.
