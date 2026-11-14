# M18 investigation — original conjunction and disjunction

## 18.1 Investigation and proposal, 2026-11-14

**Recommend selecting the two complete original predicate bodies on M16's reference domain.** Both ran with the proposed application's observable side effects when a disposable handoff supplied their checked expressions. The normal compiler still rejects that application. The remaining work is bounded by three known resource pins, declaration identity, exact annotation sites and a two-callback execution proof. Approval is pending. [Proposed spec and acceptance mapping](../../specs/018-original-and-or.md)

Fenix started clean at `aae397f0398acd85128fffeb27f634e69d69a048`. Read AGENTS and PLAN first, then [spec 017](../../specs/017-original-not.md), its [review and closure](milestone-17-original-not.md#174-independent-implementation-review-2026-11-14), the [M16 investigation](../../specs/016-generic-callables-investigation.md), the [library reuse report](../../specs/language-library-reuse-report.md) and the [feedback guide](../usage/development-feedback.md). M17's clean 301-test gate and reviewed production acceptance remain historical. M17 executed one original file on a restricted domain. This investigation adds zero production library executions beyond that file.

### Candidates and dependency costs

| Candidate | Smallest useful outcome | Cost and disposition |
| --- | --- | --- |
| Original `and` and `or` | Two new unchanged whole files. User-selected callbacks run in order and the second callback is conditional. Existing `not` can compose with either. | Exactly the same signature and metadata layout across the new pair. The left result that suppresses the right callback differs. The major change, moving from one verified handle to independent selection, is necessary even to add just `and`. Including `or` adds a second pin, identity and branch proof without another type or representation decision. Recommend both. |
| More actual types for original `not` | For example, `not<String>(p)("x")` would make an already selected original body useful to callers without a wrapper class. Scalar or nullable transport could later help many generic declarations. | Non-null String is the smallest plausible alternative: physically a reference today, logically a scalar. Current generic-actual validation and recovery from erased carriers only recognize admitted source references. A sound text slice must preserve checked logical substitution, nested adapters, and the physical nullability of Java text until narrowed. No new complete original file. Integer/Boolean add primitive-to-erased conversion in both directions (private boxing vs specialization, preserving long/Boolean semantics). Optional references need a true nullable logical kind and null-safe callbacks, distinct from optional text. Full unrestricted Value raises union, projection and reification questions. Defer a concrete transport design; a predicate-specific conversion would bypass the shared type boundary. |
| Genuine `Finished` singleton before the iterator protocol | Construct the real singleton once per applicable runtime scope, return it repeatedly and observe its identity and original `string` getter. That could exercise one original file without a complete collection library. | The 885-byte `Finished.ceylon` contains two declarations: `shared abstract class Finished() of finished {}` and `shared object finished extends Finished()` refining `string`. A function-only origin handle cannot grant either. Need enumerated class/object checking, singleton construction/lifetime, inheritance and member refinement, plus method/type-literal documentation sites such as `see (interface Iterator)`. Observable identity across callers must be specified. Worth proposing when streams are the priority; broader compiler and initialization work than the predicate pair. |
| Generic iterator prerequisite | A supplied `Once<T>` satisfying genuine `Iterator<T>` returns its one value then the real `finished` forever. | `Iterator.ceylon` declares a formal `Element\|Finished next()`, with no implementation body to execute. The protocol adds covariant views, union results and narrowing ahead of any original transition algorithm. Null can be an element; treating it as exhaustion breaks the contract. Start with a closed domain only after deciding singleton identity and handling of overlapping element types. |
| Original `forItem` | Apply a retained callback to the item of a real key/item entry. A second source-driven client of callback capture. | `forItem.ceylon:18–20` has a functional-style parameter and reads `entry.item` from `Object->Item`. It reaches the real `Entry` class. The complete latter declaration has covariant type parameters, a key bound, a tuple-valued `pair`, optional/intersection `coalesced`, generic type tests, hash and string bodies. A fabricated pair or an extracted getter would not demonstrate this closure. Defer with the collection work. |

The iterator dependency extends beyond the formal signature. `CycledIterator.ceylon` initializes and resets its iterator from `emptyIterator`, tests `!is Finished`, increments a count, obtains the next iterator from its iterable and interpolates that iterable in `string`. `emptyIterator` shares `Empty.ceylon` with `Empty` and `empty`, including the sequential/list hierarchy. `ChainedIterator.ceylon` stores the first iterable's iterator, switches once to the second at exhaustion, returns `Element|Other|Finished` and formats both iterables. `Iterable.ceylon` introduces a formal iterator and implemented algorithms such as `each` and `map`. Singleton execution alone cannot count any of those as exercised. The [M16 source manifest](../../specs/experiments/016-generic-callables/source-manifest.json) identifies the pinned inputs.

### Original predicate trace and trust boundary

The sibling checkout and [IMPORTS.md](../../IMPORTS.md) agree at `060c4faecbcf0f334565832354683b4bb1d31e2c`. The source inspector verified 35 upstream Git blobs exactly against checkout bytes and 26 corresponding Fenix resources exactly against those blobs. Sibling status reported only the untracked architectural overview. For the three predicates we additionally verified the uncompressed staged JAR entries against local resource bytes and independent SHA-256 pins. Sizes and hashes for the new files are in [spec 018](../../specs/018-original-and-or.md#source-and-behavioral-contract). Upstream `language/LICENSE` and Fenix `LICENSE` match SHA-256 `cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30`.

- In each new file, lines 10–13 document and tag the function. Lines 14–18 declare the shared contravariant parameter, two separately documented predicate parameters and the required second parameter list. The frontend resolves Boolean, Value and callable/argument tuple types. Descriptive annotations and callable tuple **types** participate in checking. The expression on line 19 invokes the two parameter values and combines Boolean results; it never constructs a tuple or calls a native library helper. The sample, marker strings, factories and printing belong to the user fixture.
- [LanguageBootstrap](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageBootstrap.java) already checks 200 units, including both originals, in a fresh language module. Today only the not resource is byte-verified for execution. [VerifiedLanguageFunction](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageFunction.java) checks the sole declaration against the fresh package member. [CeylonTypechecker](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/CeylonTypechecker.java) attaches the single handle separately from the user units also on the prepared-dependency route.
- [ScalarLowering](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java) has a single selected handle, one Boolean selection flag, method/first-parameter doc sites, and single-unit checks for source maps and entries. The traversal already sees resolved member uses and named imports. A set keyed by invocation-local declaration identity must distinguish the selected owners at all these sites. Name-only lookup or appending every verified unit would change emission even for a caller importing just one.
- The ordinary lowerer already constructs curried stages with independent final captures, typed adapters and primitive Boolean results. `expr` recognizes both logical operators. `ExpressionRegions.region` preserves right-side evaluation inside the taken branch if its operand produces statements. With simple right operands Java's logical operator performs the conditional call directly. Generic transport expansion would cut across `validateGenericArgument`, `closed`, `consume`, `boundary` and null-state tracking. The pair requires no change to those contracts.

### Fresh baseline evidence

From the Fenix root on Windows, Temurin 25.0.4.1+1. Only the provenance commands inspect the read-only sibling:

```powershell
git rev-parse HEAD
git -C ../ceylon-eclipse rev-parse HEAD
python specs/experiments/016-generic-callables/inspect_sources.py --legacy ../ceylon-eclipse --output build/investigation-018/sources.json
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/018-original-and-or/baseline.py
```

Offline staging succeeded in 774 ms, all 14 actionable tasks up-to-date. The [probe runner](../../specs/experiments/018-original-and-or/baseline.py) used copied compiler jars and launch scripts, explicit source operands and a fresh Java home. The final run is `build/investigation-018/tmp9dw0vfxj/`: 28 sequential child commands, 43.974 s summed child time. `commands.json` contains argv, stdout, stderr, exits and elapsed times. `summary.json` contains jar, fixture, oracle and pin hashes. The five compiler/distribution hashes match the M17 freeze manifest. An earlier 23-command public-path/control run succeeded before adding the checked-body experiment. No full suite or clean rebuild ran. Compiler and application classpaths/argv and the loader source show no sibling input, Ceylon repository or discovery path. This check did not trace OS filesystem or network access.

| Public input or experimental control | Observed on closed M17 |
| --- | --- |
| Canonical pair | Public typecheck CLI exit 0, one user file. Public compile CLI exit 1: aliased import at 1:26 outside JVM scalar scope, implicit `and` at 26:18 rejected as a local scalar read. Empty stdout, no output directory. No class or JAR launch of the original pair through this route. |
| Genuine `not<Integer>`, `not<String>`, `not<X?>` with exact predicates | Each typechecks. Compiler rejects Integer at 1:53 and String at 1:52 at the generic-actual guard. For nullable source class `X?` it rejects the type at 1:23 and 1:68. Each exits 1 without an output directory. The existing not binding alone cannot expand its domain. |
| `Once<T>` implementing `Iterator<T>` with `T\|Finished next()` | Typechecks. Public compile exit 1 for unsupported `UnionType` at 1:84 during syntax admission. No output directory. This exercises the frontend of a protocol example only. |
| Application-owned `bothOf/eitherOf` replacing just the two targets in the fixture | Ordinary compiler succeeds. Classes and JAR exactly match all 26 lines, empty stderr, `jdeps` reports `java.base`. Both stages map to user source. This verifies the oracle and ordinary generic/short-circuit lowering. |
| Genuine original M17 `not` control | Public compile succeeds; class and JAR launches exactly match the established six-line oracle, empty stderr and `java.base`. Map contains original `not.ceylon:17`. This is the sole genuine production library execution in these probes. |
| Same canonical pair, **modified checked-tree handoff** | Reused M17's [BootstrapProbe](../../specs/experiments/017-original-not/BootstrapProbe.java) and [BodyControl](../../specs/experiments/017-original-not/BodyControl.java) in an isolated process. In the same 200-unit bootstrap each caller target matched its checked package/AST declaration (one call each, one returned user unit). Observed `AndOp` and `OrOp` on original line 19. The control appends those units and suppresses their checked annotation lists for lowering, retaining `shared` and the original specifiers. Its class and JAR launches match the full oracle with empty stderr. This is experimental execution of the original expressions; the public compiler still lacks the complete annotated-file path. |

The modified-handoff artifact contained 15 classes. Its two stages each retained two final callback fields and passed the same Object parameter to both calls. In this artifact generated Java lines 91 and 103 contained the two short-circuit expressions. Each line maps twice, to original columns 12 and 22 in its own file on line 19. This measured layout motivates inspecting both callback source anchors and the conditional bytecode branch. It supplies neither a production class-count requirement nor a way to distinguish two columns from a Java stack frame alone.

### Approval boundary

The proposal advances unchanged whole-file coverage from one to three only after normal API/CLI execution, preservation checks and independent review. Its three checkpoints and the migration of the four obsolete rejection expectations are in [spec 018](../../specs/018-original-and-or.md#runnable-implementation-checkpoints). Other M17 safeguards and predecessor gates remain required. The broader transport representation, singleton identity/lifetime, iterator union protocol, general source/native linking and public runtime ABI remain open. The String-predicate proposal stays parked. No production source, library API, build input or prior milestone record was changed for this investigation.

## 18.2 Implementation authorization, 2026-11-14

The user accepted [spec 018](../../specs/018-original-and-or.md) for implementation, including its three checkpoints and M17 regression mapping. The [implementor handoff](../../specs/018-original-and-or-implementation-handoff.md) directs delivery of a validated working tree for independent review. The original-pair runs in §18.1 remain experimental. Production execution, final-candidate validation, independent review and closure are pending.

## 18.3 Production implementation candidate, 2026-11-14

Work began on the authorized uncommitted planning inputs at `aae397f0398acd85128fffeb27f634e69d69a048`.
`build/m18-final/planning-input-sha256.json` preserves their initial hashes;
all seven planning inputs matched before appending this section. The accepted
spec, implementor handoff, canonical caller/oracle and planning baseline remain
unchanged. No commit or milestone closure is authorized by this work.

The production change extends the M17 pin to exactly three immutable descriptors,
hashes each actual parser input even if unused, and carries fresh checked
unit/method/declaration handles on both checker routes. User units remain separate;
public result construction grants no handles. A compatibility singular accessor
retains M17's not handle. Whole-batch resolved-use/named-import identity selection
registers only selected originals, once each in stable order. Metadata permissions
belong to each selected method and its first-list parameters; full syntax checks
and intact ASTs remain. User origins colliding with any pin are disambiguated.
Original curried bodies take ordinary capture/call/logical lowering. No generic
transport or library API/source/native change was needed.

Incremental commands from the root with Temurin 25.0.4.1+1:

```powershell
./gradlew.bat :typechecker:test --tests '*OriginalNotTest' :jvm:test --tests '*OriginalNotCompilerTest' :cli:prepareCompiler --offline --console=plain
./gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' :jvm:test --tests '*OriginalAndOrCompilerTest' --tests '*GenericCallableCompilerTest' --tests '*ConditionalExpressionCompilerTest' --offline --console=plain
python specs/experiments/018-original-and-or/production.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang --smoke
./gradlew.bat :jvm:test --offline --console=plain
```

The first command passed in 25 seconds, preserving M17 execution. The first new
frontend run failed because its corruption-test string replacements undid an
operator mutation. Fixing the test yielded two passing frontend tests in 4.325 s.
The neighboring filtered run then executed 24 JVM tests, of which 23 passed and
one subset test failed because its fixture imported `ceylon.language` twice.
The subset fixture now uses one comma-separated import list. These were test
construction failures, not waived assertions. The full JVM rerun includes the fix.

The initial production smoke passed at
`build/acceptance-original-and-or/20261114-203803-96fb7eba/`.
It used public CLI and two public API compiles; each application launched from
classes and executable JAR and matched the complete 26-line oracle. Canonical
CLI bytecode dynamically identified factories `$b5`/`$b6` and stages `$closure8`/
`$closure9`, with two final callback fields and conditional indirect invocations.
Generated Java lines 91 and 103 map respectively to original and/or line 19,
columns 12 and 22. These observed private names are evidence, not test constants.
This smoke is incomplete acceptance and predates further proof/negative additions.
The full runner and mapped M17 gate remain required below.

The JVM worker was inspected with `jcmd <pid> Thread.print` during the broad run:
it was actively analyzing types, with increasing CPU, rather than blocked on I/O.
No retry or deadline increase was applied. The production harness uses explicit
local compiler JARs, launcher, sources and dependencies, a fresh home and scrubbed
Java overrides. OS filesystem/network tracing is not claimed.

The corrected broad incremental JVM gate passed in 10m33s: 165 fresh tests, zero failures/errors/skips. The adjacent filtered run had already passed the generic-callable and conditional-expression classes. The next complete M18 production run is recorded below.

Two incomplete production attempts (`20261114-204910-a2a616f9` and
`20261114-204940-0f96b849`) stopped on a mistaken harness expectation that Java
reference actuals would pass the prepared frontend. Diagnostics show the existing
explicit-Java boundary rejects Java owner type use before generic lowering
(`Unsupported Java owner use`, located at the two Fail type sites). The corrected
probe asserts this earlier classified rejection and still requires no artifacts,
emitter or publication. No compiler policy or deadline was changed. The second
attempt used `--preflight`; neither failed attempt is accepted gate evidence.

The `20261114-205015-38f23b8f` complete attempt stopped after 474.312 s in the API
matrix: the wildcard family's layout 4 placed the declaration-order anchor before
an import. Its semantic rejection was earlier than the intended backend wildcard
boundary. The permutation now keeps imports first. This failure is retained in
that run's commands.json and is not acceptance evidence. The M18 matrix now
observes the actual compiler checker result through the existing invocation-local
checker seam, avoiding a duplicate standalone frontend pass for each backend case.
Every compiler batch/layout remains fresh, semantic diagnostics must still be
preserved, syntax rejection must precede the checker, and syntax-rejected families
also get a separate frontend check in layout 0. No production code or deadline
changed. `--execution-only` is an explicitly incomplete incremental mode that
skips the rejection matrix while exercising runtime/artifact/corruption cases;
it writes `execution-checkpoint.json`, never a complete summary.

Explicit read-only provenance commands compared all three resources with Git
blobs at `060c4faecbcf0f334565832354683b4bb1d31e2c`, plus the upstream language
license with the root LICENSE. All matched byte-for-byte. See
`build/m18-final/provenance.json`. The sibling was used only by this provenance
inspection, never supplied to a build/compiler/application invocation.

The incomplete execution run `20261114-205847-3b1a7974` passed canonical API/CLI
launches, all selection subsets, nested actuals, state/interleaving, composition,
and all twelve abrupt-completion cases with mapped callback frames. It later
failed constructing the final swapped-resource JAR (`zipfile.BadZipFile`). Passing
source ZipInfo objects directly to writestr mutated their offsets, so rereading
an earlier entry during a swap used an altered offset. Cloning each ZipInfo for
the destination fixes construction without changing any compiler assertion.
No OS I/O stall or timeout occurred; the rerun retains all corruption cases.

The next incomplete execution attempt, `20261114-210140-f5025f26`, exposed a
harness-local name collision: its `copy` directory variable shadowed the newly
imported copy module. The clone helper is now imported under `clone_zip_info`.
This attempt also is not accepted validation. Corruption construction and all
production assertions remain enabled; no compiler change or retry/deadline
policy adjustment was made.

Public-boundary clarification: the repeated observed-checker compiles use the
compiler's package-private invocation-local seam so their actual checked trees
can be inspected after lowering. The final runner additionally compiles the
canonical caller through the public two-argument `CeylonJvmCompiler.compile`
entry point, then launches and inspects that output from both classes and JAR.
All four canonical output directories (CLI, public API, two observed compiles)
must match the unchanged 26-line oracle and java.base closure. The earlier smoke's
two API observations alone were not this additional public-entry proof.

The corrected execution checkpoint passed at
`build/acceptance-original-and-or/20261114-210411-56ebbe12/`:
189 sequential commands in 240.393 s, zero original source/native adaptations.
It includes all runtime, pin corruption (including unselected resources),
impersonation, dependency-resource and 15-binary directory/JAR collision checks.
Its explicit `execution-checkpoint.json` records zero negative families/API matrix
batches and is intentionally incomplete. The following canonical smoke adds the
strict public two-argument API output before freezing the final candidate.

The updated canonical smoke passed at `20261114-210848-f9a906c5`, including the
public two-argument API and both launch forms for all four outputs. The first
mapped-M17 preflight (`20261114-210925-da138c9f`) stopped at javac: a new inner
`map` local collided with the existing outer forged-path map. Renaming it to
`migratedMap` passed direct javac verification before the fresh preflight. This
was a harness compile error; predecessor assertions and production code were
not changed or disabled.

The corrected mapped-M17 preflight passed at
`build/acceptance-original-not/20261114-211102-3a12b96e/`: 24 migrated API successes
and 180 rejected API batches. It includes the four exact-Integer replacements,
all 26 unaffected negative families, not identity/annotated AST, and canonical
class/JAR launches. `--preflight` omits the later external matrices and four CLI
migration batches, so this is checkpoint evidence, not a complete M17 gate.

### Frozen final candidate

The final sequence uses `python build/m18-final/validate.py` from the project
root. It freezes every non-Markdown tracked/untracked unignored input, scrubs
Java overrides, sets the exact Temurin JDK, and runs the 17 required gates
sequentially, stopping on failure. `frozen-input-sha256.json`, `environment.json`,
`gates.json`, individual logs, copied fresh XML/counts and
`staged-jar-sha256.json` identify the candidate. Inputs and staged hashes are
rechecked before each later gate and at completion. Documentation may record
results without changing those frozen compiler/fixture/build inputs.

A pre-freeze planning-preservation bookkeeping check initially compared a Windows
backslash path against forward-slash documentation exclusions and flagged the
intentionally appended history. Rechecking with normalized path separators
confirmed that all accepted specs, handoff, fixture/oracle and historical probes
remain unchanged. The final clean gate had already started; no frozen input
needed a change or retry. PLAN and this history are the authorized documentation
updates. The exact final commands/results follow below.

## 18.4 Frozen production execution proof, 2026-11-14

The clean offline gate passed in 857.838 s (Gradle: 14m17s, 25 actionable tasks,
all freshly executed). Fresh ordinary XML records **305 tests, zero failures,
errors or skips**: CLI 35, JVM 165, typechecker 105; model has no test sources.
Clean regeneration and staging used no build cache. XML and totals are copied
under `build/m18-final/junit/` and `junit-counts.json`.

The non-document freeze contains **593 inputs**, manifest SHA-256
`1e6d7f333e9d26eace12f1d745019258ac75989b36ed1f9fdf89fa22d52b0d55`.
The staged compiler hashes are:

| Artifact | SHA-256 |
| --- | --- |
| `antlr-runtime-3.5.2.jar` | `ce3fc8ecb10f39e9a3cddcbb2ce350d272d9cd3d0b1e18e6fe73c3b9389c8734` |
| `cli-0.1.0.jar` | `9e7629fcfba29c6ba16692b92f6c7ec8feed40abe5392b2b01cc377e536451e3` |
| `jvm-0.1.0.jar` | `1f51e237b30b101cc3567bab189f6e616fe7859abd0e793956fa16ec3266b5b5` |
| `model-0.1.0.jar` | `c982033bc2d77311bbeb8bb8ead13ba72fdf2b015875d6d605eaf02e0bd3839a` |
| `typechecker-0.1.0.jar` | `711514890c148ce4aa891a903a2cff5ce2127b3fb0ca405a31d5d732db9eb4a1` |

Complete M18 acceptance passed at
`build/acceptance-original-and-or/20261114-213450-f75d5c99/`:
**263 sequential child commands, 67 negative families and 402 rejected API
batches**, in 867.937 s runner time (868.103 s outer gate). Complete `summary.json`
records two additional original files and two bodies, zero source/native
adaptations, the three verified pins and M16's non-null source-reference domain.
All 67 CLI negative families passed too. No failed final M18 attempt or increased
deadline is hidden in this result. Earlier failed checkpoints remain above.

The unchanged canonical caller compiled through the source-launch CLI, the public
two-argument API, and two additional observed-checker compiles. All four outputs
launched from classes and executable JARs: **eight exact 26-line oracle matches**,
including final newline, exit 0 and empty stderr. Their dependency closure is
`java.base`. Each output has 15 binaries: Program, Program$$t0, Program$$sig0–2
and Program$$closure0–9. Each binary was collided against both explicit directory
and JAR inputs before publication. Dynamic inventories for `canonical`,
`api-public`, `api-canonical-0` and `api-canonical-1` record every generated
source/class/map hash; `case-input-sha256.json` additionally hashes the executable
JARs and all case products. Exact argv, stdout/stderr, exits and times are in
`commands.json`.

The public caller's `app/run.ceylon:26:18` and `:28:22` map to generated Java
lines 150 and 152 and invoke private factories `$b5` and `$b6`. Those construct
captured stages `$closure8` and `$closure9`, respectively. Each stage retains two
distinct final callback fields. Their bodies at generated Java 91 and 103 each
have two indirect calls with the same Object argument. Both map to the appropriate
complete original file at **19:12 and 19:22**. Observed canonical bytecode has
`invokeinterface ...$invoke:(Ljava/lang/Object;)Z` at offsets **12 and 25**.
The branch at offset **17** is `ifeq 37` for and, skipping q after false, and
`ifne 33` for or, skipping q after true. These are observed names/offsets, not
hard-coded test assumptions. All actual source, maps and `javap -p -c -l` output
are retained in the run directory.

Post-lowering checked AST observations match both original package members,
method declarations, operator classes, callback parameter declarations p/q and
the common val parameter by identity. Both doc parameters and method annotations
remain intact. Repeated compiles have fresh declarations; both checker routes
and public no-trust construction pass. All eight selection subsets, aliases,
duplicate uses, two concrete actuals, recursively admitted Box<X>, a generic
forwarder, genuine-not composition and same-name user functions pass.

Twelve abrupt-completion cases cover left/taken-right/skipped-right callbacks,
left/right factories and argument failure independently for both operators.
Exact trace prefixes and absent later markers distinguish p/q even though they
share one JVM line. Throwing left and taken-right frames name the dynamically
identified stage line, which maps to original line 19. Canonical marker order,
state/capture probes, direct Object loads and these frames connect the observed
behavior to each original implementation; maps alone are not execution credit.

All pin corruption modes, including unused pins and swapped pair entries, fail
as bootstrap/internal errors (CLI 3) without publication. Same-path resources on
explicit Java dependencies do not replace compiler bytes. Impersonation, ordinary
metadata, unsupported wildcard/other bootstrap calls, scalar/String/nullable and
callable actuals, Java-owner type rejection, independent callback exactness,
whole-batch ordering, no-emission hooks, output nonreplacement and collision
checks pass. Existing-output refusal precedes source admission, as recorded above.
Broader generic transport, library ABI/linking, reflective metadata, native
execution and Finished/iteration are not established. No OS access/network trace
is claimed; explicit local argv/classpaths, empty homes, source inspection and
bare JDK application launches are the observed isolation evidence.

The mapped M17 and remaining required regression/infrastructure gates run
sequentially after this result; their final ledger follows.

The complete mapped M17 gate also passed at
`build/acceptance-original-not/20261114-214918-6f444960/`: **129 commands**,
24 migrated API successes, four migrated CLI successes, 30 negative families and
180 rejected API batches, in 678.333 s runner time (678.469 s outer gate).
The 30 families comprise the unchanged 26 and four exact-Integer replacements.
All canonical not, throw/map/bytecode, no-use/import-only, impostor, corruption,
collision and output-preservation assertions remain active. Baseline mode is
preserved as historical behavior and was not claimed as a passing M18 gate.
Complete `summary.json`, `migrated-api-summary.txt`, `api-summary.txt`, command
logs and per-case products supply the old-to-new evidence listed in the coverage
ledger. M16 and all guide-mandated predecessor/infrastructure gates follow.

## 18.5 Final validation and independent review handoff, 2026-11-14

All 17 final gates passed in sequence in 8391.355 s. The
593 frozen inputs and five staged JARs retained their hashes. The input manifest
SHA-256 is `1e6d7f333e9d26eace12f1d745019258ac75989b36ed1f9fdf89fa22d52b0d55`. The checked-out baseline remains
`aae397f0398acd85128fffeb27f634e69d69a048`. The candidate is uncommitted.

Exact argv, start times, exits, and durations are in `build/m18-final/gates.json`.
Each log also identifies the acceptance evidence directories reported by its runner.
The editing and checkpoint failures are recorded in §18.3.

| Gate | Exit | Seconds | Log |
| --- | ---: | ---: | --- |
| clean-check | 0 | 857.838 | `build/m18-final/clean-check.log` |
| m18 | 0 | 868.103 | `build/m18-final/m18.log` |
| m17-mapped | 0 | 678.469 | `build/m18-final/m17-mapped.log` |
| m16 | 0 | 2197.324 | `build/m18-final/m16.log` |
| 006-nullable-text-run | 0 | 47.197 | `build/m18-final/006-nullable-text-run.log` |
| 007-bounded-loops-run | 0 | 44.382 | `build/m18-final/007-bounded-loops-run.log` |
| 008-reference-objects-run | 0 | 65.459 | `build/m18-final/008-reference-objects-run.log` |
| 009-interface-implementations-production | 0 | 564.498 | `build/m18-final/009-interface-implementations-production.log` |
| 010-interface-properties-production | 0 | 442.927 | `build/m18-final/010-interface-properties-production.log` |
| 011-interface-chains-acceptance | 0 | 711.020 | `build/m18-final/011-interface-chains-acceptance.log` |
| 012-conditional-expressions-production | 0 | 646.994 | `build/m18-final/012-conditional-expressions-production.log` |
| 013-generic-references-production | 0 | 184.484 | `build/m18-final/013-generic-references-production.log` |
| 014-instance-state-production | 0 | 289.358 | `build/m18-final/014-instance-state-production.log` |
| 014-instance-state-untaken | 0 | 16.680 | `build/m18-final/014-instance-state-untaken.log` |
| 015-callable-capture-production | 0 | 522.255 | `build/m18-final/015-callable-capture-production.log` |
| verify-jvm | 0 | 8.553 | `build/m18-final/verify-jvm.log` |
| verify-java-interop | 0 | 245.815 | `build/m18-final/verify-java-interop.log` |

Reproduce from the project root with the provisioned Temurin 25.0.4.1+1 JDK.
Run one command at a time and stop on failure.

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
python specs/experiments/018-original-and-or/production.py --jdk $env:JAVA_HOME
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --m18-contract
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
python specs/experiments/007-bounded-loops/run.py --jdk $env:JAVA_HOME
python specs/experiments/008-reference-objects/run.py --jdk $env:JAVA_HOME
python specs/experiments/009-interface-implementations/production.py --jdk $env:JAVA_HOME
python specs/experiments/010-interface-properties/production.py --jdk $env:JAVA_HOME
python specs/experiments/011-interface-chains/acceptance.py --jdk $env:JAVA_HOME
python specs/experiments/012-conditional-expressions/production.py --jdk $env:JAVA_HOME
python specs/experiments/013-generic-references/production.py --jdk $env:JAVA_HOME
python specs/experiments/014-instance-state/production.py --jdk $env:JAVA_HOME
python specs/experiments/014-instance-state/untaken.py --jdk $env:JAVA_HOME
python specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
./scripts/verify-jvm.ps1 -SkipBuild -JdkHome $env:JAVA_HOME
./scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The clean gate passed 305 fresh JUnit tests with zero failures, errors, or skips.
M18 production acceptance passed 263 commands and 402 API rejection batches
across 67 families. Mapped M17 passed 129 commands, including 24 API and four CLI
migrated successes and 180 API rejection batches across 30 families.
The full M16 gate, M6–M15 inventory, and JVM and Java interop infrastructure
gates also passed. See the [coverage ledger](../../specs/018-original-and-or-coverage.md)
and [review handoff](../../specs/018-original-and-or-review-handoff.md).

Independent review is next. Closure and commit require separate authorization.

## 18.6 Independent implementation review, 2026-11-14

No actionable defects found within spec 018. Reviewed the working-tree production
diff against `aae397f`, the spec, coverage ledger, new tests and acceptance runners,
including the four M17 migrations. Traced the consumed-byte pins through fresh
declaration handles, whole-batch identity selection, per-method metadata ownership,
ordinary callable lowering, user-only entry selection and source attribution.
The complete annotated original bodies remain intact; no predicate intrinsic or
additional runtime implementation was introduced.

Fresh commands, run sequentially from the project root with provisioned Temurin
25.0.4.1+1:

```powershell
./gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --tests '*OriginalNotTest' --tests '*BootstrapTest' --rerun --offline --console=plain
./gradlew.bat :jvm:test --tests '*OriginalAndOrCompilerTest' --tests '*OriginalNotCompilerTest' --rerun :cli:prepareCompiler --offline --console=plain
python specs/experiments/018-original-and-or/production.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang --smoke
python build/m18-review/probe.py
```

Both Gradle commands passed (13 s and 31 s reported build time): six frontend
and six JVM tests, zero failures/errors/skips. Tests were freshly executed;
compilation and staging remained up-to-date. Copied XML and counts are under
`build/m18-review/junit/` and `junit-counts.json`.

The fresh M18 smoke passed 39 commands at
`build/acceptance-original-and-or/20261114-234613-91e126c0/`, including canonical
CLI/public API class-directory and JAR execution, exact oracle comparisons,
source maps, bytecode, intact AST identity and impersonation checks. This is
focused review evidence, not a repeat of complete acceptance.

The independent probe combines both genuine predicates and genuine not with
aliased user and/or homonyms in one reversed-input batch. Independently retained
stages are interleaved on two mutable objects, then composed. Exact factory order,
callback counts/state, skipped callbacks, homonym results and nested composition
matched the independent oracle from both classes and a JAR.

Focused reuse of the unchanged M17 Java proof freshly passed all 24 migrated API
layouts and all 24 exact-Integer replacement rejection layouts. The four migrated
CLI batches also freshly passed with expected entry output and original maps.
Artifacts, exact argv, outputs and timings are in
`build/m18-review/probe-run2/commands.json`; `PASS.json` records 14 commands.
The initial review harness attempt omitted the proof's explicit Java helper and
stopped with `DependencyInputException` before its migration matrix. This was a
review setup error, not a compiler finding. Its outputs remain in
`build/m18-review/commands.json`. The corrected harness copied the helper and
used fresh output directories; no deadline was raised.

Verified all 593 frozen non-document inputs and five staged JARs against the
final candidate manifests with zero mismatches (`build/m18-review/hash-verification.json`).
Inspected the complete final 17-gate ledger, M17 migration summary and M18 throwing
traces. The canonical bytecode loads distinct captures, passes the same argument
to each indirect invocation and conditionally skips the second invocation;
original 19:12/19:22 map anchors and throwing markers distinguish callback sites.
The full final JUnit/predecessor/acceptance suites were inspected as earlier
evidence, not rerun in review. No OS filesystem/network trace is claimed.

Only review documentation changed. M18 is independently reviewed within its
accepted non-null source-reference domain; closure and commit remain pending.

## 18.7 Milestone closure, 2026-11-15

The user authorized marking M18 closed and committing its relevant changes after
independent review. M18 is closed within spec 018: two additional complete,
unchanged original files (`and.ceylon` and `or.ceylon`) execute through ordinary
callable lowering on M16's admitted non-null source references, with exact
substituted agreement for both callbacks. M17's original not remains separate
credit. This establishes three selected original predicate implementations, not
full-domain library support or general library linking.

Closure relies on the complete final gates in §18.5 and independent review in
§18.6. Before the closure edits, all 593 frozen non-document inputs and five staged
JARs were rechecked and matched. No compiler, fixture or test behavior changed
after review. Closure updates only status documentation and adds Python cache
ignore rules so acceptance-runner bytecode is excluded from the commit. No test
suite was rerun for these documentation/ignore-only edits; staged whitespace and
file-inventory checks accompany the commit.

The next action is investigation and a concrete M19 proposal. Broader generic
transport, Finished/iterator protocols, singleton lifetime, general source/native
linking, reflective metadata and a reusable runtime ABI remain open. The earlier
String-predicate proposal remains parked. No next-milestone implementation is
authorized by this closure. Earlier pending statements are historical evidence.
