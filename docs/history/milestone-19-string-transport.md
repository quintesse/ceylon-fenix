# M19 investigation — choosing the next original-library execution target

## 19.1 Investigation and proposed scope, 2026-11-15

Recommend admitting **non-null String as one new leaf in the existing generic transport rules**. A disposable compiler executed an ordinary caller composing all three original predicates on text, including short-circuit effects, capture and generic return values. Closed M18 rejects the same checked caller. The practical gain would be using real text with the existing algorithms and user generic code. The complete original-file/body count would stay at three. Scope, private representation, gates and exclusions are awaiting approval. [Proposed spec](../../specs/019-string-transport.md)

The starting checkout was clean at `d8837ff5d1ef6022bf85b6e76dac721788ed3756`. The investigation used the M18 review/closure and predecessor ledger as baseline evidence. The 305-test gate and 17 final gates reported there were not rerun for planning. [M18 record](milestone-18-original-and-or.md) · [M16 body investigation](../../specs/016-generic-callables-investigation.md) · [Library reuse report](../../specs/language-library-reuse-report.md)

### Original code candidates

Paths in this comparison are relative to pinned upstream `language/src/ceylon/language/` at `060c4faecbcf0f334565832354683b4bb1d31e2c`. The relevant core files already exist in the bundled semantic bootstrap. Source and dependency inspection establishes which operations a real execution would need. The probes below cover representative boundaries rather than every library declaration.

| Candidate | What could actually execute | Dependency and decision |
| --- | --- | --- |
| Select `functions.ceylon:13` identity on the M16 reference domain | **One additional original body, zero additional whole executable files** if declaration-level selection were authorized. A supplied generic function returning its argument already runs on a source reference. | The body only reads its parameter. In the same 740-byte file `noop(Anything* arguments)` needs a sequenced calling convention and an Anything domain even though its block is empty. M18 pins the parser input and verifies its *sole* shared method against the fresh package member. Selecting just identity from an intact, fully checked multi-declaration unit is a real alternative. It needs an explicit sibling/annotation/selection policy, and modestly improves coverage for an operation users can already write. A full-file milestone would also need actual variadic argument evaluation and packing. No extraction, stub or renaming should be counted as file preservation plus whole-file execution. |
| Other small functions | No additional complete file demonstrated with the current body and trust rules among the candidates inspected. | `forItem.ceylon:18–20` invokes a functional parameter on `entry.item`. The real `Object->Item` is `Entry` with covariant parameters, an Object key bound, tuple-valued `pair`, optional intersection, tested equality, hash and string bodies. `plus` needs constrained `Summable<Value>` dispatch. `identical` needs the actual Identifiable domain and `===`. `any` and `every` loop over `{Boolean*}`, beyond M7 literal spans. `parseBoolean` also needs its private switch helper and a real ParseException. Pinning these files alone would supply neither the missing control flow nor the dependent implementations. |
| Non-null String transport | **Zero new original bodies/files.** Three original bodies gain a common concrete actual. Generic boxes, producers, ordinary calls and captured callbacks gain it under the same rule. | Existing scalar text already uses a JVM reference. Conversion to Object and checked recovery suffice inside the private application layout. Predicate-specific lowering would leave user generics blocked and duplicate a shared conversion. Integer/Boolean use primitive carriers and need a boxing or specialization decision. Optional actuals need null-aware signature, capture and substitution rules. A raw Java string cannot be passed as a boxed Ceylon String to legacy native code. See `language/runtime/ceylon/language/String.java`, especially `instance` and the argument checks in `contains`. |
| Genuine `Finished.ceylon` | Potentially **one additional complete file**, an empty abstract enumerated base plus an object with one executable string refinement (line 21). A standalone demo could obtain the value from distinct functions, compare identity and read `finished.string`. | `Finished() of finished` is a type, while the declaration `finished extends Finished()` has a value and an anonymous class. Bind both to the same fresh trusted unit, including case relation, supertype and inherited Object.string refinement. Preserve `see (interface Iterator)` as checked descriptive metadata, without pulling in iterator execution to evaluate the getter. The private emitter currently produces final classes and interfaces, with instance construction and interface satisfaction only. Decide the single owner and initialization lifetime (an application-private holder per defining class loader is viable for standalone output, but separately compiled applications sharing a runtime need a common owner). Prove repeated/cross-caller identity, including concurrent first access if using lazy initialization. A fresh marker object, null, an enum chosen by spelling, or a constant `"finished"` would bypass the source. Larger than text transport, but the leading alternative if obtaining a fourth complete original file takes precedence. |
| Genuine Iterator protocol and stream algorithms | `Iterator.ceylon` adds a **formal signature**, with zero executable `next` bodies. A supplied `Once<T>` could then exercise a protocol implementation. Neither case executes an original iterator algorithm. | `Iterator<out Element>.next()` returns `Element\|Finished` and must keep returning finished after exhaustion. Besides genuine singleton ownership this needs covariant result dispatch, representation of the union, single-evaluation narrowing/branching, null as a legitimate element, and a decision for element types overlapping Finished. Start any future restricted protocol with an explicit disjoint domain or specify overlap before admitting it. For a user iterator test require element, finished, same finished on repeat (and null as data if admitted). A finite source-class union cannot stand in for the genuine singleton. |

`CycledIterator.ceylon` starts with `emptyIterator`, tests a negatively narrowed next value, increments a counter and swaps iterators from the supplied iterable. `ChainedIterator.ceylon` starts from `first.iterator()`, switches to the second once and returns an `Element|Other|Finished` result. Both string bodies interpolate their iterables. `emptyIterator` belongs to `Empty.ceylon` together with Empty/empty and its Sequential/List closure. `Iterable.ceylon` has a formal iterator and implemented `each`/collection algorithms. `loop.ceylon` constructs nested anonymous Iterable/Iterator instances with a retained callback and mutable union state. A user iterator, or even a fully working Finished value, leaves all of those original transitions to prove separately.

### Why the proposed compiler boundary is shared

* `LanguageBootstrap.read`'s resource-loading path hashes the actual parser bytes for the fixed three descriptors. `VerifiedLanguageFunction.verified` checks the sole method and the fresh package member by identity. `ScalarLowering.lower` selects units from genuine uses/named imports and associates annotation permissions with their owners. For String we need no additional descriptor, runtime body, bootstrap analysis mode or reflective metadata. For identity or Finished this boundary would have to change. [Bootstrap](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageBootstrap.java) · [Verified handle](../../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageFunction.java)
* `scalar` already recognizes the actual String declaration. `validateGenericArgument` accepts type parameters and recursively validates source applications through `references`. `validateApplication` is used in class/interface and function paths. Adding the leaf there exposes constructors, members and nested source types alongside predicates. Preserve the distinction between a checked String and a physically unchecked Java result. `consume` calls `nonNull` before accepting erased arguments. `consumeArguments` on constructors/members sees declared parameter carriers, so raw erased compatibility alone cannot be the proof of the applied type. [ScalarLowering](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java)
* `closed` records logical applications and projections. Direct generic calls consume the substituted parameter before adapting to the formal representation. `boundary` recursively adapts callable inputs in reverse and outputs forward. `adapt` recovers substituted results at reads/calls. `reference` constructs a bound-method closure with a separate erased-result recovery path. The dispatch probe takes both the direct slot and the saved reference. Preserve the M16 exactness check before creating any adapter, including when both physical values are Objects. [IR](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarIr.java)
* `JavaEmitter.type` maps Variable/ERASED to Object and both String kinds to Java String. The emitter already emits typed casts and named closures. M12 expression regions retain argument/callee evaluation order and lazy right operands. The proposal changes logical admission and proven conversions, not string member dispatch, native Java ABI or javac configuration. [Emitter](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/JavaEmitter.java) · [Expression regions](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ExpressionRegions.java)

### Reproduction and observed evidence

Run from the Fenix root with provisioned Temurin 25.0.4.1+1. Only the first command inspects the sibling checkout. The baseline command without `--prototype` on the planning runner repeats just the public-path controls. Both planning modes expect the closed M18 behavior, so preserve this result when a future implementation changes it.

```powershell
python specs/experiments/016-generic-callables/inspect_sources.py --legacy ../ceylon-eclipse --output build/investigation-019/sources.json
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/019-string-transport/investigate.py --prototype
```

All 35 inspected Git blobs matched sibling checkout bytes and all 26 corresponding bootstrap resources matched exactly. The six staged entries additionally checked against Fenix bytes include the existing three executable pins and functions, Finished and Iterator. The latter three hashes are reported as provenance only. Staging completed in 718 ms with all 14 actionable tasks up to date. The five copied compiler JAR hashes in the final run match M18 §18.5. No original file, native implementation, production source, bootstrap resource, build input or published API was edited.

| Route | Fresh observation at the closed baseline |
| --- | --- |
| Unmodified compiler, ordinary frontend | All 13 baseline user cases typechecked. These included genuine `identity<Label>`, `finished.string`, a supplied `Once<T>` implementing the genuine Iterator signature, the canonical text policy and the two production controls. |
| Unmodified compiler, actual executions | The original M18 application matched its established 26-line oracle from classes and JAR. The user-defined identity-shaped generic body on a source class printed `x` through both launches. Both JARs require only `java.base`. This control credits the supplied function alone. |
| Unmodified compiler, backend boundaries | Canonical text policy exited 1 at 25:20 for the unsupported generic actual. The separate ordinary carry/box, interface dispatch and nested callable cases also failed the generic-domain guard. Genuine `identity<Label>` was rejected at 1:58 as an unsupported read despite a previously admitted actual type. `finished.string` failed at 1:25 on the qualified expression, and `Once<T>` at 1:84 on UnionType. Each failure produced empty stdout and no output directory. |
| Disposable compiler, execution | A copy of one source class under ignored build output extended four boundaries (actual validation, erased consumption, result/adapter recovery, bound-reference recovery). Standard javac compiled it into a separate compiler-only overlay. No library AST, pin, annotation, resource, descriptor, signature or application source was rewritten. The canonical caller then matched the exact 20-line oracle from classes and executable JAR, each with empty stderr. Direct/box printed `text\nstored\n`, interface/box/direct/bound dispatch printed `stored\ndispatch\ndispatch\n`, and generic forwarding/nested callable recovery printed `forward\nnested\n`. These four standalone prototype JARs require only `java.base`. |
| Disposable compiler, representation and limits | Canonical output had 27 class files. The map locates the three emitted stage expressions at generated Java lines 161, 173 and 185, respectively at not 17:13, and 19:12/22 and or 19:12/22. Generated adapters cast Object inputs/results back to Java String. The stage bodies still call retained predicates through their Object parameter and return primitive Boolean. `javap -p -c -l` records String checkcasts, indirect calls and conditional branches. This is evidence for the proposed layout, not a required class count or name. |
| Disposable compiler, guards | String? callable signatures, Integer actuals, projected callback mismatch, printing opaque T, unrelated identity, Finished and the union example remained rejected. With an explicit local Java utility, `carry<String>(Text.read(true))` typechecked but failed at 1:63 for physically possibly-null text. Two `exists` snapshots with true/false input executed from classes and printed `read\nvalue\nread\nabsent\n`. The text-producing helper ran once per snapshot. |

The final run `build/investigation-019/tmp43b6xid9/` recorded **82 sequential child commands**, 150.030 s summed child time. `commands.json` has argv, stdout, stderr, exit and elapsed time. `summary.json` has observations and hashes. `prototype.diff`, generated Java, source maps and `canonical-out-prototype/javap.txt` identify exactly which path ran. The caller SHA-256 was `2b4f187046ae539d81af128de9a835a9e86074743666ee21d76a8407ccb7bd0e`, the oracle `fedfd5eec9921f8cdd3a509867025b7d009a6c7d93e25702960f2642deb2532f`. The first fixture used reserved word `nonempty` as a function name and failed parsing. Renaming it to `hasText` fixed the fixture. A 76-command preliminary run preceded adding the supplied identity-body control and the standalone transport checkpoint. [Reproducible planning runner](../../specs/experiments/019-string-transport/investigate.py)

The compiler and applications used copied local inputs, separate working/home directories and scrubbed ambient Java options. Application launches had only classes/JAR, plus the explicit Java helper where needed. File/argv inspection and the bootstrap resource path supply the isolation evidence here. OS filesystem/network denial, full production acceptance on String, all adversarial substitutions, and boxed/native String compatibility were outside this experiment. The application-private representation, all three implementation checkpoints and the historical-test migrations are for approval in spec 019.

## 19.2 Implementation authorization, 2026-11-15

The user accepted spec 019 for implementation and requested instructions to pass to an implementor. The approval covers non-null String in the existing M13/M16 transport forms, the private String/Object representation, all three runnable checkpoints and the regression mapping. Section 19.1 records planning evidence. Production validation and independent review are pending. [Accepted spec](../../specs/019-string-transport.md) · [Implementor handoff](../../specs/019-string-transport-implementation-handoff.md)

## 19.3 Production implementation and checkpoint feedback, 2026-11-15

Implemented the shared one-leaf contract in `ScalarLowering`: the current unit's
String declaration is admitted recursively alongside source applications and type
variables; non-null String values enter existing erased argument slots; proven
concrete results and adapter inputs recover String with a cast, including closed
bound methods. Recursive callable conversion keeps the existing exact logical
signature check. Before conversion to an erased variable/Object carrier,
`boundary` explicitly checks physical non-nullness. Constructor/member consumption
also uses the existing non-null check before erased admission. No String spelling,
fixture identifier, coordinate, selected predicate name or expected value selects
a production outcome. No library source, public API, origin pin, build module,
runtime input or native implementation changed.

The five historical runners gained explicit M19 modes. Their default historical
contracts remain intact. The shared migration proof records the original dormant
String success separately from its adjacent rejection, validates the intended
frontend/backend boundary, checks no emission/publication and launches the correct
entry. M17 keeps its M18 migrations. The four ordinary JUnit migration families
retain their remaining batch assertions/hooks. New tests cover nested/aliased text
transport, producer/direct/bound results, unchecked Java crossings and present
snapshots through both directory and JAR inputs. See the [coverage ledger](../../specs/019-string-transport-coverage.md).

Incremental commands ran from `E:/ProjectsOther/ceylon/ceylon-fenix` with Temurin
25.0.4.1+1 (JAVA_HOME `C:/Users/tako/.jbang/currentjdk`), one suite at a time:

* The initial filtered `:jvm:test` command selected GenericReference,
  ReferenceObject, Jvm, Nullable, GenericCallable and Original* compiler tests. It
  passed in 4m32s without clean. The recorded invocation also exercised inherited
  affected tests through the matching class filters.
* `./gradlew.bat :jvm:test :cli:prepareCompiler --offline --console=plain` stopped
  after 168 tests with one new assertion failure, in 9m54s. The implementation
  correctly rejected an unchecked nullable capture; the new assertion had only
  accepted the ordinary nullable-consumption diagnostic. The assertion now also
  accepts the existing capture-specific physical-null diagnostic. Production
  semantics were unchanged. Do not count this attempt as a passing gate.
* The focused rerun of `*NullableTextCompilerTest.genericCrossings*`,
  `*GenericReferenceCompilerTest.string*`, `*ReferenceObjectCompilerTest.string*`
  and `*JvmCompilerTest.string*`, followed by `:cli:prepareCompiler`, passed six
  tests in 34s. No clean or deadline change was used.
* Checkpoint 1 used source-launch `compile.java` against the unchanged transport
  fixture, then class/JAR launches and `jdeps`. All five commands passed with exact
  `stored\ndispatch\ndispatch\n`, empty stderr, exit 0 and `java.base`.
  Raw argv, stdout/stderr and durations are in
  `build/m19-transport-checkpoint-7c5d9a36/commands.json`.
* The first M19 `--preflight` run is
  `build/acceptance-string-transport/20261115-025208-5dca1624/`. Canonical CLI
  classes/JAR, original source-map/bytecode checks and the API matrix through the
  new projection cases passed. It stopped at `opaque-69`: equality on an
  unconstrained T is already a semantic error, not a typed backend rejection.
  The raw API command ran 479.459s and preserves the failure in `commands.json`.
  A separate five-case frontend diagnosis in `opaque-frontend-diagnosis.json`
  confirms print is frontend-valid, while equality/template/string/hash are
  semantic errors on potentially-null T. The new ledger now distinguishes these
  errors with stable descriptive IDs. No earlier failure is used in place of a
  required frontend-valid backend guard. This incomplete run is not final evidence.

Thread samples during long suites showed active checking/javac/process launches,
not a reproducible host stall. No broad suite ran concurrently, no sibling checkout
was used, no retries with increased deadlines were introduced, and no interrupted
attempt is accepted. The planning caller SHA-256 remains
`2b4f187046ae539d81af128de9a835a9e86074743666ee21d76a8407ccb7bd0e` and the exact
oracle remains `fedfd5eec9921f8cdd3a509867025b7d009a6c7d93e25702960f2642deb2532f`.
The original section 19.1 prototype and supplied spec/handoff/fixtures remain
separate, preserved planning inputs.

The first `--execution-only` checkpoint,
`build/acceptance-string-transport/20261115-030101-54e8606c/`, passed canonical
API/CLI, transport bridges, nested callbacks/stages, mixed identities and the
String-reference identity probe. Its new prepared-JAR packaging case stopped
because replacing the suffix of an output directory already named `.jar` selected
the directory itself as the archive path. The runner now appends `-app.jar`. This
was a harness output-name error, with no production change; the incomplete run is
not accepted as final evidence.

The second execution checkpoint,
`build/acceptance-string-transport/20261115-030342-76e8c3e3/`, passed the corrected
prepared CLI class/JAR cases. Its focused null helper stopped at `null-18`: the
fixture declared a local method before the intended unchecked not argument. The
compiler rejected the unsupported local method first, and the assertion correctly
refused that unrelated boundary. The predicate is now top-level; the adjacent raw
Java text remains in the original unused/untaken second-list position. A fresh
focused TextProof run validates the corrected intended boundary. No production
change or relaxed diagnostic assertion was made.

The corrected focused TextProof passed all 40 frontend-valid physical-null API
rejections and both directory/JAR snapshot executions. Its raw commands and
outputs are `build/m19-text-checkpoint-27131c2f/commands.json` and `text-summary.txt`.
The mapped helper checkpoint `build/m19-mapped-checkpoint-ac9c09af/` passed M13,
M16, M17 and M18 representative success/replacement groups, including intended
entry execution and located backend diagnostics. A frontend-valid opaque-T
type-test probe also reached backend rejection. Before freeze, layout review
restored M16's persistent order-1 reversal and numeric physical filenames, and
M17/M18's original bad-unit declaration anchors; imports stay first for the new
prepared-Java replacement. The M18 helper copy matched those refinements and
passed. Fresh M16/M17 rechecks passed in
`build/m19-layout-checkpoint-f2caa6b5/`. These focused helpers are not the complete
historical migration gates; all exact IDs and unused/untaken layouts remain
required in the frozen final run.

The complete execution/artifact checkpoint
`build/acceptance-string-transport/20261115-031559-4578f278/` passed **330 commands**
in **532.170s**, with all canonical API/CLI class/JAR launches, prepared inputs,
40 physical-null API rejections, 24 source-launch null rejections, independent
String stages, original throwing frames, pins, dynamic directory/JAR collisions
and output preservation. `execution-checkpoint.json` explicitly marks this as
incomplete; it skips the full logical-type batch matrix and predecessor gates.
The frozen final candidate must pass those separately before delivery.

The first final-driver dispatch (`build/final-m19/20261115-032633-fe85c456/`)
stopped in 0.019s before Gradle launched: Windows cmd interpreted the Python
subprocess argument `./gradlew.bat` as `.`. The driver now uses the resolved
absolute wrapper path with the same arguments. No clean/build/test gate ran in
that attempt. A fresh freeze is required after this driver-only correction.

### Production-discovered M9 mapping addendum, 2026-11-15

The `20261115-032652-c515b809` frozen run passed gates 1–8 sequentially:
311 fresh JUnit tests, complete M19 (404 commands, 444 logical API batches plus
40 physical-null API batches), mapped M18 (274 commands), mapped M17 (136), mapped
M16 (650), and M6–M8. It stopped at M9 in 124.222s. This was not a host stall:
`generic-interface-after` reached the fail-fast emitter hook because its existing
`I<String>` application correctly became admitted under the shared M19 leaf.
The complete failure is retained in `09.log` and
`build/acceptance-interface-implementations/20261115-050700-324f5727/`.

Spec 019's historical mapping list omitted this String-only interface application.
Rejecting it in production would contradict the accepted all-M13/M16 transport
contract. The original spec/handoff and exact fixtures remain preserved. M9 now
has an explicit `--m19-contract` mapping, retaining its default historical contract:
the same declaration/before/after/mixed layouts in both source orders succeed with
the original empty entry, and a separate `I<String?>` replacement retains each
frontend-valid located rejection with no emission/publication. The remaining M9
assertions, especially explicit generic member calls, are unchanged.

The focused `--m19-contract --case generic-interface` run passed 49 processes,
eight API/eight CLI dormant successes and eight API/eight CLI optional replacements
in `build/acceptance-interface-implementations/20261115-102133-19c8a9f8/`.
`M9MigrationProof.java` checks both frontends and launches every success; the
existing admission probe retains its hooks and additionally checks the intended
optional-generic diagnostic. This is a harness-only correction: compiler,
library resources, exact source/output fixtures, build inputs and staged JARs did
not change. The final run resumes at the failed M9 gate after an explicit input
manifest delta check; gates 1–8 remain valid on their identical consumed inputs.
The delta, reused logs/XML and all later fresh gates must be identified in the
final reviewer handoff rather than described as one unchanged all-file freeze.

## 19.4 Frozen production validation and independent-review candidate, 2026-11-15

**All three checkpoints are implemented and validated. The working tree remains
uncommitted; M19 is ready for independent review, not closed.** Baseline HEAD is
`d8837ff5d1ef6022bf85b6e76dac721788ed3756`. Original library sources/public APIs,
accepted planning files and exact output fixtures are preserved. The approved
preservation gain remains zero additional complete original files/bodies: three
existing originals now execute on non-null String as well as the admitted source
references.

### Candidate identity and evidence reuse

The final evidence directory is
`build/final-m19/resume-20261115-102633-ba574aa3/`. Its **606-input** `inputs.json`
has SHA-256 `881d2d1a13c74818f26b47539d404ab7533a88cf668f0ed77d9db7752430b11c`.
`summary.json` records 18 passing gates and 9760.985s summed accepted gate time.
`gates.json` preserves exact argv, cwd, exits, timings and the source of reused
logs. `remaining-commands.json` records the actual resumed commands.

This is explicitly a **production freeze with a documented M9-only harness delta**,
not a claim that every harness file remained unchanged throughout. Gates 1–8 ran
freshly under the original 605-input freeze
`build/final-m19/20261115-032652-c515b809/` (manifest SHA-256
`58b3e1d238743ffce040fd5ab190de9428095ba759d5095b124612fe596d2a7b`). The failed M9
attempt and its diagnosis above are preserved there. Before resuming, an exact
comparison allowed only M9's runner/admission assertion, the new M9 migration
proof and the final driver's M9 flag. Every other old input and all five staged
JARs had to match. The complete delta is `frozen-input-delta.json`: three changed
harness files, one added helper; no compiler, library, Ceylon fixture, oracle,
build or generator changes. Gates 1–8 consume none of those changed files, so
their passing logs and fresh XML were copied byte-for-byte with `reused_from`
metadata. Gates 9–18 then ran freshly and sequentially. The new 606-input manifest
and staged JAR hashes were checked before every resumed gate and at completion.
This avoids repeating unchanged production checks for a test-only mapping fix,
while retaining an auditable candidate identity. No failed attempt is credited.

The selected JDK is Temurin **25.0.4.1+1**, selected through
`C:/Users/tako/.jbang/currentjdk`; both environment records preserve the baseline,
JDK/version and time context. No increased deadlines or parallel whole suites
were used. The current `final_candidate.py --jdk $env:JAVA_HOME` reproduces all
18 gates from scratch, including M9's addendum flag. Completed documentation is
excluded from the code freeze; AGENTS and the accepted M19 spec/handoff remain
included and unchanged.

### Fresh ordinary JUnit and staged artifacts

The clean offline command passed in 800.019s (Gradle 13m19s), with all 25 actionable
tasks executed. The saved `junit/` XML and `junit-summary.json` record **311 fresh
tests**, zero failures/errors/skips: 105 typechecker, 171 JVM and 35 CLI; model has
no tests. M11 additionally passed all **280 fresh unskipped matrix cases** plus
66 retained external commands. That complete aggregate uses one worker and is
separate from ordinary JUnit.

`staged.json` records these five unchanged-between-gates compiler inputs:

| JAR | SHA-256 |
| --- | --- |
| antlr-runtime-3.5.2.jar | ce3fc8ecb10f39e9a3cddcbb2ce350d272d9cd3d0b1e18e6fe73c3b9389c8734 |
| cli-0.1.0.jar | 9e7629fcfba29c6ba16692b92f6c7ec8feed40abe5392b2b01cc377e536451e3 |
| jvm-0.1.0.jar | 61b0adb33e1905f2c28a406c59aeeb58a88a841b6d041a03064b14a25af82700 |
| model-0.1.0.jar | c982033bc2d77311bbeb8bb8ead13ba72fdf2b015875d6d605eaf02e0bd3839a |
| typechecker-0.1.0.jar | 711514890c148ce4aa891a903a2cff5ce2127b3fb0ca405a31d5d732db9eb4a1 |

### Complete sequential gate results

Run all commands from the Fenix root with the selected JDK. The exact absolute
wrapper/JDK paths and arguments are preserved in `gates.json`; Python gates use
`--jdk C:/Users/tako/.jbang/currentjdk`. M17 uses both flags. M8/M9/M13/M16/M18
use their M19 modes. Gates 1–8 below are the unchanged-input results described
above; gates 9–18 are the fresh resumed run.

| Gate | Accepted command / scope | Exit | Seconds | Raw log |
| --- | --- | --- | --- | --- |
| 1 | Clean ordinary JUnit + staging | 0 | 800.019 | [01.log](../../build/final-m19/resume-20261115-102633-ba574aa3/01.log) |
| 2 | M19 complete production | 0 | 1207.213 | [02.log](../../build/final-m19/resume-20261115-102633-ba574aa3/02.log) |
| 3 | M18 --m19-contract | 0 | 962.284 | [03.log](../../build/final-m19/resume-20261115-102633-ba574aa3/03.log) |
| 4 | M17 --m18-contract --m19-contract | 0 | 676.047 | [04.log](../../build/final-m19/resume-20261115-102633-ba574aa3/04.log) |
| 5 | M16 --m19-contract | 0 | 2202.487 | [05.log](../../build/final-m19/resume-20261115-102633-ba574aa3/05.log) |
| 6 | M6 nullable text | 0 | 46.951 | [06.log](../../build/final-m19/resume-20261115-102633-ba574aa3/06.log) |
| 7 | M7 loops | 0 | 44.332 | [07.log](../../build/final-m19/resume-20261115-102633-ba574aa3/07.log) |
| 8 | M8 --m19-contract | 0 | 67.845 | [08.log](../../build/final-m19/resume-20261115-102633-ba574aa3/08.log) |
| 9 | M9 --m19-contract (addendum) | 0 | 653.968 | [09.log](../../build/final-m19/resume-20261115-102633-ba574aa3/09.log) |
| 10 | M10 properties | 0 | 451.527 | [10.log](../../build/final-m19/resume-20261115-102633-ba574aa3/10.log) |
| 11 | M11 complete acceptance | 0 | 706.399 | [11.log](../../build/final-m19/resume-20261115-102633-ba574aa3/11.log) |
| 12 | M12 conditional expressions | 0 | 656.937 | [12.log](../../build/final-m19/resume-20261115-102633-ba574aa3/12.log) |
| 13 | M13 --m19-contract | 0 | 201.320 | [13.log](../../build/final-m19/resume-20261115-102633-ba574aa3/13.log) |
| 14 | M14 instance state | 0 | 285.653 | [14.log](../../build/final-m19/resume-20261115-102633-ba574aa3/14.log) |
| 15 | M14 untaken | 0 | 16.522 | [15.log](../../build/final-m19/resume-20261115-102633-ba574aa3/15.log) |
| 16 | M15 callable capture | 0 | 525.047 | [16.log](../../build/final-m19/resume-20261115-102633-ba574aa3/16.log) |
| 17 | verify-jvm -SkipBuild | 0 | 8.627 | [17.log](../../build/final-m19/resume-20261115-102633-ba574aa3/17.log) |
| 18 | verify-java-interop | 0 | 247.808 | [18.log](../../build/final-m19/resume-20261115-102633-ba574aa3/18.log) |

### M19 production behavior and attribution

The complete M19 run is
`build/acceptance-string-transport/20261115-034012-83afe2a0/`: **404 recorded
commands**, **444 logical API rejection batches** across 74 families, **40
frontend-valid physical-null API rejections**, and **24 source-launch null
rejections**. Canonical classes and executable JARs matched the entire unchanged
20-line oracle, including final newline, exit 0 and empty stderr. This includes
two instrumented fresh ordinary API invocations, the public API, both nonempty
prepared dependency forms through the public API, and ordinary/prepared CLI
inputs. Every primary canonical variant was launched in both forms; standalone
`jdeps` yielded `java.base`. The transport fixture matched
`stored\ndispatch\ndispatch\n`. No prototype overlay was on the compiler path.

`resources.json` verifies all three original parser-byte pins and equality with
repository resources. `ProductionProof.java` connects fresh checked declarations,
imports/uses, intact annotations and the actual callback/argument bindings to the
original bodies. Canonical and mixed String/source-reference inventories connect
factory → stage → retained callback in generated Java, maps and bytecode, with one
factory/stage body per selected declaration. The String exception probes match
trace prefixes, skipped effects and the original mapped stage at not 17 or
and/or 19. JVM frames use Program.java; the map plus markers/bytecode recover the
original location. String stages exercise both truth outcomes and independent
interleaving. The unchanged M18 26-line source-reference control also passed.

The transport bytecode records Object storage, concrete String checkcasts and
javac result-only ACC_BRIDGE/ACC_SYNTHETIC methods. A private probe confirms the
same String object survives erased storage, including empty, equal-but-distinct
and supplementary-character values. Nested callable arguments/results, forwarded
variables, separately retained stages, alias/homonymous source types, and captures
execute independently. Optional actuals, scalar boxing, generic function values,
opaque-body operations and both projected callback-slot mismatches remain
rejected at their classified semantic/backend boundaries. The text helper checks
raw/local/conditional/constructor/member/callback/capture crossings through
explicit directory and JAR inputs, plus null/present/empty snapshots, effects
once and retained snapshots after mutation. Output preservation, entire-batch
admission, all actual binary-name collisions, resource corruption/impersonation,
processor/dependency isolation and fresh-home distribution checks passed.

`input-sha256.json`, `case-input-sha256.json`, `*-inventory.json`, generated Java,
`source-map.tsv`, bytecode files, `commands.json`, `text-summary.txt` and
`summary.json` preserve actual inputs, outputs, maps, exits and hashes. The caller
and oracle retain their section 19.1 SHA-256 values. Planning/prototype section
19.1 remains separate evidence and earns no production credit.

### Historical migrations and review delivery

`migration-rollup.json` aggregates the six M19 mapping groups, with per-ID route,
layout, result and evidence path: **58 API + 22 CLI successes**, and the same
counts of distinct adjacent rejections. This includes the production-discovered
M9 addendum; the original five-runner mapping is otherwise unchanged. Every
formerly rejected String input retains its dormant placement and intended entry.
The successes do not claim the dormant use executed. The separately executing
transport/canonical/independent-stage probes supply that behavior evidence.

M18 retained 378 ordinary API rejection batches plus 24 mapped replacements
(402 total), alongside 24 new String successes. M17 retained 168 ordinary batches
plus 12 String replacements (180 total), its earlier 24 API/four CLI M18 successes
and four Integer replacement families, and adds 12 API/two CLI String successes.
M16 retained 696 ordinary batches plus 12 replacements (708 total), adding 12
API/six CLI successes. M13 retained 38 ordinary batches plus two replacements
(40 total), adding two API/one CLI successes. M8's empty Box declaration prints
the established `ready` entry; its optional replacement remains rejected. M9
retains all 312 rejection batches with optional replacements and adds eight
API/eight CLI successes. Generic member calls in M9/M11, M15 generic function
values, M13 generic printing and M16 projection guards remain exclusions.
M14 untaken passed six API/two CLI rejections; M15 passed 339 commands and 474 API
rejection batches. Final Java interop passed 190 processes.

The [coverage ledger](../../specs/019-string-transport-coverage.md) and
[reviewer handoff](../../specs/019-string-transport-review-handoff.md) identify the
candidate and changed-area review seams. Usage and PLAN are current. Isolation
is evidenced by copied distributions, argv/classpaths, fresh homes, explicit local
inputs, hashes and executed guards; OS-level filesystem/network denial and
legacy/native String ABI compatibility are not claimed. No independent review,
milestone closure or commit is claimed. Those remain subsequent decisions.

## 19.5 Independent review (2026-11-15)

Reviewed the uncommitted candidate against spec 019 on Temurin 25.0.4.1+1.
Re-enumerating the inputs and staged JARs and comparing their SHA-256 values
matched all 606 inputs and five JARs recorded in §19.4. The review used the
independent-review tier and the implementation's recorded full-gate evidence.

### Findings

1. The shared M13/M16/M17/M18 migration helper passes a nonempty Java classpath to
   every API and CLI compile. This selects `checkPrepared` in `CeylonJvmCompiler`
   and bypasses the ordinary checker hook used by the historical API tests.
   Only M17's replacement needs the Java text helper. Restore the empty dependency
   inputs for the other cases on both interfaces and retain the ordinary API
   checker-invocation assertion.
2. The historical M17/M18 source-launch cases pass the entry file first
   (`z.ceylon`, then `a.ceylon`). The shared helper uses layout 0 for these CLI
   cases and consequently sorts both polarities in ascending order. Restore the
   historical order for both the positive and replacement while preserving M16's
   layout-specific ordering.
3. The final-candidate driver rehashes only paths present in its initial
   dictionaries. A new eligible source, fixture or staged JAR can appear during
   the gate sequence without failing the freeze guard. Evaluating the driver's
   actual guard on a scratch inventory after adding a second Java source returned
   true. Compare the freshly enumerated path sets as well as their contents.

### Fresh checks

The following ran sequentially from the Fenix root with JDK 25.

```powershell
./gradlew.bat :jvm:test --rerun --tests '*GenericReferenceCompilerTest' --tests '*GenericCallableCompilerTest' --tests '*NullableTextCompilerTest' --tests '*OriginalNotCompilerTest' --tests '*OriginalAndOrCompilerTest' --tests '*JvmCompilerTest' --tests '*ReferenceObjectCompilerTest' --offline --console=plain
python specs/experiments/019-string-transport/production.py --jdk $env:JAVA_HOME --smoke
python specs/experiments/009-interface-implementations/production.py --jdk $env:JAVA_HOME --m19-contract --case generic-interface
python build/m19-independent-review/review.py
python build/m19-independent-review/api.py
```

- Fresh JUnit XML recorded 73 passing tests across seven classes with zero
  failures, errors or skips. Gradle took 4m49s.
- [M19 smoke commands](../../build/acceptance-string-transport/20261115-123856-179b46be/commands.json)
  recorded 115 commands (237s summed child time). API and CLI outputs matched the
  20-line oracle from class directories and executable JARs. The transport bytecode
  contains Object storage, String checkcasts and a synthetic result bridge. The
  canonical stage map points to not line 17 and and/or line 19. All 40 API physical-null
  rejections and both dependency forms' snapshot executions passed.
- The [filtered M9 run](../../build/acceptance-interface-implementations/20261115-124254-03da2193/summary.txt)
  passed 49 processes, including eight API and eight CLI layouts per polarity.
- The [review CLI replay](../../build/m19-independent-review/b7e396f5/runs.json)
  passed 46 commands in 90.63s. It exercised the M8/M13/M16/M17/M18 mapped cases
  with the historical ordering and Java inputs only on the M17 replacement.
  An independent constructor-to-capture probe rejected `hold(Box(Text.read(false)))`
  at the constructor. Capturing a box containing a present snapshot, then setting
  the source to null and reading twice, produced exactly `read\nvalue\nvalue\n`.
  A nested `Box<Box<String>>` projection mismatch in the second slot of `or`
  produced a located backend diagnostic. Both rejected compilations left the
  destination absent.
- The [review API replay](../../build/m19-independent-review/589b841d/) passed
  50 successes and 50 replacements across M13/M16/M17/M18 in 131.65s. Its
  checker hook observed the ordinary route for 88 compiles. The other 12 were
  M17 replacements using the explicit dependency. Every replacement retained
  fail-fast emitter/publication hooks and a located diagnostic. Together with
  M9 and M8, the review freshly covered all 58 API and 22 CLI cases per polarity.

The review found no execution defect in the production lowering within spec 019.
M19 remains open pending corrections to the acceptance harness and verification
of the corrected gates.


## 19.6 Acceptance-harness corrections and re-review candidate (2026-11-15)

Corrected all three §19.5 findings from the uncommitted reviewed candidate.
Production implementation, fixtures, oracles, accepted spec/planning inputs and
historical default modes are unchanged. M19 remains open for independent
re-review; no closure or commit is claimed.

### Maintained runner changes

`MigrationProof.java` supplies the Java text dependency only for M17 replacements.
Every success and every M13/M16/M18 replacement receives empty dependency inputs.
Its invocation-local checker hook now observes the **actual compiler invocation**:
exactly one ordinary checker call, or zero on the prepared M17 replacement route.
The separate frontend-validity checks remain, as do original-body source-map and
execution checks, intended located diagnostics, fail-fast emission/publication
hooks, empty artifacts and absent rejected outputs.

`migration.py` likewise omits `--java-dependency` except on M17 replacements.
Both polarities of M17/M18 pass `app/z.ceylon` before `app/a.ceylon`. Explicit
operand assertions preserve M13's one file and M16's distinct CLI layouts:
0 = `bad.ceylon`, `good.ceylon`; 4 = `alpha/0.ceylon`, `zeta/1.ceylon`;
5 = `zeta/2.ceylon`, `alpha/1.ceylon`. The ledger records the actual argument
list, expected operands and dependency presence. Located CLI diagnostics and
absent-output checks remain required.

`final_candidate.py` now uses one input selector for the initial snapshot and
all verifications. Each verification re-enumerates eligible paths and compares
the complete path-to-SHA-256 mapping. Staged JARs use the same complete-inventory
rule after staging, around subsequent gates and at completion. Failures report
all added, removed and modified paths. The driver is importable for its maintained
`final_candidate_test.py`, which uses a disposable Git repository and JAR folder.
Unchanged controls pass; added Java source, added JAR, removed and modified source,
and removed and modified JAR are each detected with the intended path classification.

### Fresh executed feedback and affected mapped gates

All work ran from the Fenix root, sequentially, on Temurin 25.0.4.1+1 through
`C:/Users/tako/.jbang/currentjdk`. No deadline increases or whole-suite concurrency
were used. Evidence: [correction run](../../build/m19-harness-corrections/20261115-191134/summary.json).

Focused feedback called the maintained `migration.migrate`/`MigrationProof.java`
helpers directly for M13/M16/M17/M18, with unchanged `cases.tsv` inputs from the
§19.4 migration evidence. It passed **48 commands**, 50 API successes and 50
replacements, plus 13 CLI successes and 13 replacements (326.257s summed child
time). The disposable driver is `build/m19-harness-corrections/focused.py`;
[commands](../../build/m19-harness-corrections/20261115-191134/commands.json) and
[focused audit](../../build/m19-harness-corrections/20261115-191134/focused-audit.json)
retain the results. Two earlier incomplete feedback attempts receive no acceptance
credit: `20261115-190924` used an incorrect copied-distribution launcher path;
`20261115-190951` exposed an incorrect expected M16 layout-0 operand assertion,
which was corrected to retain both historical CLI files before freezing again.

The following complete maintained gates then ran freshly, in this order:

```powershell
python specs/experiments/013-generic-references/production.py --jdk $env:JAVA_HOME --m19-contract
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME --m19-contract
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --m18-contract --m19-contract
python specs/experiments/018-original-and-or/production.py --jdk $env:JAVA_HOME --m19-contract
python -B specs/experiments/019-string-transport/final_candidate_test.py
```

| Fresh gate | Evidence directory under `build/` | Commands | Result / elapsed seconds |
| --- | --- | ---: | --- |
| M13 mapped | `acceptance-generic-references/20261115-191719-c1741c19` | 90 | PASS / 195.609 |
| M16 mapped | `acceptance-generic-callables/20261115-192035-afa54859` | 649 | PASS / 2170.075 |
| M17 both contracts | `acceptance-original-not/20261115-195648-850fe76a` | 136 | PASS / 658.584 |
| M18 mapped | `acceptance-original-and-or/20261115-200747-ecd7dfd6` | 273 | PASS / 916.426 |

[Gates/argv/exits/timings](../../build/m19-harness-corrections/20261115-191134/gates.json)
and four gate logs retain 3940.694s summed gate time. Canonical oracles, all success
and rejection assertions, retained matrices, location/boundary checks and output/
publication assertions passed. Retained API rejection batches were M13 38, M16
696, M17 168 and M18 378; adding respective mapped replacements gives 40, 708,
180 and 402. M17 also retained its 24 API/four CLI M18 success migrations and
Integer replacements. The final disposable inventory test passed one test
containing all controls/mutations, exit 0, 0.202s unittest time; see
[freeze test log](../../build/m19-harness-corrections/20261115-191134/freeze-test.log).
It had also passed during incremental editing.

The [full-gate migration audit](../../build/m19-harness-corrections/20261115-191134/mapped-audit.json)
checks each ledger argument list against exactly one **recorded command array**,
then checks that command's operands and dependency flag explicitly. This is not
an inference from compilation success. Both focused and full-gate audits passed:

| Migration | API successes / replacements | Ordinary / prepared API compiles | CLI successes / replacements |
| --- | ---: | ---: | ---: |
| M13 | 2 / 2 | 4 / 0 | 1 / 1 |
| M16 | 12 / 12 | 24 / 0 | 6 / 6 |
| M17 | 12 / 12 | 12 / 12 | 2 / 2 |
| M18 | 24 / 24 | 48 / 0 | 4 / 4 |
| Total | **50 / 50** | **88 / 12** | **13 / 13** |

All 26 migrated CLI compile arrays passed, including M16 layouts 4/5 and both
M17/M18 polarities. Only the two M17 CLI replacements contain the dependency flag.

### Candidate identity, evidence reuse and handoff

The correction freeze contains **607 eligible inputs**. Its
[inputs.json](../../build/m19-harness-corrections/20261115-191134/inputs.json)
SHA-256 is `3fd11a9cce532c722070cf8dca47deb4353bab5f6cba98fe6f7da16f66b8f90e`.
The five-JAR [staged.json](../../build/m19-harness-corrections/20261115-191134/staged.json)
SHA-256 is `3a471e359567a4cbcf611f57ccc9ab69707aec92e54b62e50319b3656034037c`.
Complete inventories matched before/after each mapped gate and at completion.
Mutable documentation follows the existing selector exclusions.

[Reused-evidence delta](../../build/m19-harness-corrections/20261115-191134/reused-evidence-delta.json)
compares against §19.4's `build/final-m19/resume-20261115-102633-ba574aa3/`:
606-input manifest SHA-256
`881d2d1a13c74818f26b47539d404ab7533a88cf668f0ed77d9db7752430b11c`,
staged-manifest SHA-256
`0e96ce148f75860be81293f20298035e1fc8fcd14c9fcc2d01d0c5294a3bf6fa`.
Only the three corrected harness files changed and `final_candidate_test.py` was
added; no eligible file was removed. All other selected inputs and every staged
JAR hash match. The staged manifest serialization now uses forward-slash paths;
the five JAR contents are identical.

This is independent-review correction feedback, not a new full 18-gate or clean
build run. The broad 311-test JUnit/clean build, full M19, and unaffected gates
**1, 2, 6–12 and 14–18** reuse §19.4's recorded evidence and its explicit earlier
M9 harness delta. Gates 3/4/5/13's earlier results are replaced here by the fresh
M18/M17/M16/M13 runs. No production/build/generator input changed, so clean
regeneration and another broad JUnit run were not repeated. The complete current
18-gate driver was regression-tested through its inventory functions, not run
end-to-end again. Historical default runner modes were preserved by inspection;
the freshly executed complete gates use the mapped flags listed above.

PLAN and the reviewer handoff now point to this corrected, uncommitted candidate.
Independent re-review, closure and commit remain separate decisions.

## 19.7 Independent re-review (2026-11-15)

Recomputed the §19.6 manifest independently using UTF-8, NUL-delimited Git paths.
All 607 eligible inputs and five staged JARs matched. Inspected the actual compiler
hook and the four completed gate records. The API summaries recorded 88 ordinary
and 12 prepared compiles. Verified all 26 migrated CLI compile argument arrays
against the historical order, expected exits and dependency policy. Only the two
M17 CLI replacements supplied the Java dependency. These checks used §19.6's
completed execution evidence.

Freshly ran `python -B specs/experiments/019-string-transport/final_candidate_test.py`;
the existing inventory test passed. A separate temporary Git repository reproduced
a remaining freeze failure. With one file `A.java`, take `input_snapshot(root)`,
add `Café.java`, then call `verify_snapshot(before,input_snapshot(root),'inputs')`.
The verifier returns successfully. Git quotes the accented filename with octal byte
escapes in newline-delimited output, and the subsequent file-existence filter drops
the quoted pathname. Use `git ls-files -z`, split on NUL and decode the literal
paths. Add the accented filename to the disposable regression test. No production
change or broad gate rerun was made during this re-review.


## 19.8 Literal Git path inventory correction (2026-11-15)

Fixed the remaining §19.7 finding on the uncommitted candidate. The independently
resolved checker-route and CLI-order corrections are unchanged. `input_snapshot()`
now runs `git ls-files --cached --others --exclude-standard -z`, captures bytes,
splits on `b'\0'`, discards the trailing empty field and decodes each literal path
as UTF-8. Eligibility filters, deduplication/sorting and SHA-256 calculation are
unchanged. No production, fixture, oracle, migration or build change was made.

### Fresh regression evidence

Both disposable Git repositories explicitly set `core.quotePath=true`. The new
regression takes an initial snapshot, adds `Café.java`, and requires the exact
literal filename in the added-path failure. It then stages that file, takes a new
baseline, changes its contents and requires the literal filename in the
modified-path failure. The original source and staged-JAR controls remain intact.

From the project root, with Python 3.14.6 and Git 2.56.1.windows.1, executed this
same maintained command before and after changing the helper:

```powershell
python -B specs/experiments/019-string-transport/final_candidate_test.py
```

- **Old helper plus new regression:** exit 1, two tests, one expected failure,
  0.380s unittest time. `test_literal_git_paths` failed with
  `AssertionError: AssertionError not raised` after adding `Café.java`.
  The original inventory test passed. See
  [before.log](../../build/m19-literal-paths/20261115-214307/before.log) and
  [command/helper hash](../../build/m19-literal-paths/20261115-214307/before.json).
- **Fixed helper:** exit 0, both tests passed, 0.420s unittest time. This executes
  both accented-name assertions, including the staged-file modification, along
  with all existing input/JAR controls. See
  [after.log](../../build/m19-literal-paths/20261115-214307/after.log) and
  [command/helper hash](../../build/m19-literal-paths/20261115-214307/after.json).

### Corrected candidate identity and reused evidence

Recomputed the complete workspace input and staged-JAR mappings with the corrected
`input_snapshot(Path.cwd())` and `staged_snapshot(Path.cwd())` functions, comparing
all path keys and SHA-256 values against §19.6. The
[delta](../../build/m19-literal-paths/20261115-214307/delta.json) has exactly two
modified inputs, no additions/removals, and no staged-JAR delta:

| Input | §19.6 SHA-256 | Corrected SHA-256 |
| --- | --- | --- |
| `specs/experiments/019-string-transport/final_candidate.py` | `03a6f2a6e75bced6ee5754f36b0f3ba91a335836e91c15910f8e3572895b57b4` | `be99e9c0438a61bc82949805044e82f186ea0813ec30f7b91f217315953b8cf4` |
| `specs/experiments/019-string-transport/final_candidate_test.py` | `730976dffc8487c6fccf7f57f460b0ce42b842c45100108690af355d5d7398d6` | `000715ca78d9cbcf56690d79de2108d2be9b6653e3e10b86c4d81e7339d3652d` |

All **605 other selected inputs** and **all five staged JARs** match §19.6.
There is no additional inventory delta to investigate. Mutable documentation
continues to follow the existing eligibility exclusions. The new
[607-input manifest](../../build/m19-literal-paths/20261115-214307/inputs.json)
SHA-256 is `c61c30d189008e47b7378e2a9047a86a1a0e2dc79b6c38bcbe3552fc251a45a4`.
The [staged manifest](../../build/m19-literal-paths/20261115-214307/staged.json)
SHA-256 remains `3a471e359567a4cbcf611f57ccc9ab69707aec92e54b62e50319b3656034037c`.
[Summary/environment](../../build/m19-literal-paths/20261115-214307/summary.json)
records the comparison against §19.6's input manifest
`3fd11a9cce532c722070cf8dca47deb4353bab5f6cba98fe6f7da16f66b8f90e` and unchanged
HEAD `d8837ff5d1ef6022bf85b6e76dac721788ed3756`.

Only the regression command ran freshly for this correction, first red and then
green. The full compiler/build/JUnit gates retain §19.4's recorded evidence, and
the complete mapped M13/M16/M17/M18 gates retain §19.6's recorded evidence;
none was rerun here. The inventory comparison supports that reuse: compiler,
fixtures, oracles, migration helpers/runners and staged binaries are unchanged.
The existing 88 ordinary / 12 prepared API compile and 26 CLI argument-array
checks remain resolved, as independently confirmed in §19.7. The full eighteen-gate
freeze driver was not executed end-to-end for this two-file correction.

PLAN and the reviewer handoff identify this corrected manifest. The candidate
remains uncommitted and M19 remains open for independent re-review; no closure
or commit is claimed.

## 19.9 Final independent re-review (2026-11-15)

Ran `python -B specs/experiments/019-string-transport/final_candidate_test.py`
from the project root. Both tests passed in 0.422s, including the original
`Café.java` addition and staged-file modification. An independent temporary
repository containing `nest space/Café.java` yielded the same literal path and
expected content hash under both values of `core.quotePath`.

Independently enumerated and hashed all 607 eligible paths and five staged JARs.
The §19.8 manifest matched. Only the freeze helper and its regression test changed
from §19.6. Compiler and migration validation use the recorded gates in §§19.4
and 19.6. All review findings are resolved. Closure and commit remain separate
decisions.

## 19.10 Milestone closure, 2026-11-15

The user approved closing and committing M19 after the independent re-review in
§19.9. Closure covers the non-null String transport contract in spec 019. The
three original predicate bodies now execute on this additional domain, with
zero additional original library files or bodies claimed.

Closure relies on the compiler and acceptance gates in §19.4, corrected migration
gates in §19.6 and final freeze verification in §§19.8–19.9. The next milestone
remains open for selection.
