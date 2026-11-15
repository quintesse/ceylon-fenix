# M19 independent review handoff

**Corrected, validated, uncommitted candidate for independent re-review. M19 remains open.**
Baseline HEAD is `d8837ff5d1ef6022bf85b6e76dac721788ed3756`. All three checkpoints
are implemented. Original library sources/public APIs, supplied planning files,
prototype and exact output fixtures are preserved. The first independent review
found three acceptance-harness issues (§19.5). Re-review §19.7 resolved the checker
routes and CLI orders and found a literal-path inventory issue; its correction is
validated below. Milestone closure and commit are not claimed.

## Current literal-path correction candidate

[History §19.8](../docs/history/milestone-19-string-transport.md#198-literal-git-path-inventory-correction-2026-11-15)
records the fresh red/green command and inventory comparison at
`build/m19-literal-paths/20261115-214307/`:

- `inputs.json`: **607 inputs**, SHA-256
  `c61c30d189008e47b7378e2a9047a86a1a0e2dc79b6c38bcbe3552fc251a45a4`.
- `staged.json`: **all five JARs match §19.6**, unchanged manifest SHA-256
  `3a471e359567a4cbcf611f57ccc9ab69707aec92e54b62e50319b3656034037c`.
- `before.log` / `before.json`: the new regression against the old helper failed
  as expected, exit 1, two tests/one failure (`AssertionError not raised`).
- `after.log` / `after.json`: the identical command against the fixed helper passed,
  exit 0, two tests. Command for both runs:
  `python -B specs/experiments/019-string-transport/final_candidate_test.py`.
- `delta.json`: only `final_candidate.py` and `final_candidate_test.py` have new
  hashes relative to §19.6's manifest
  `3fd11a9cce532c722070cf8dca47deb4353bab5f6cba98fe6f7da16f66b8f90e`.
  No selected paths were added/removed; the other 605 inputs and staged JARs match.

Review `input_snapshot()`'s `git ls-files ... -z` byte capture, NUL split/trailing
field removal and UTF-8 path decoding. Existing filters, ordering and SHA-256
calculation are unchanged. The disposable tests explicitly set `core.quotePath=true`
and check the literal added `Café.java`, then stage it, snapshot again and check
its changed contents as a literal modified path. Existing input/JAR controls remain.

The full compiler/JUnit/build and mapped migration gates below reuse their
recorded evidence by the compared hashes; they were not freshly rerun for this
freeze-only correction. The checker-route and CLI-order findings remain resolved
by §19.7, including the 88/12 route counts and 26 recorded CLI arrays. Independent
re-review of this corrected manifest is pending. Leave the candidate uncommitted.

## Earlier checker-route and CLI-order correction evidence

[History §19.6](../docs/history/milestone-19-string-transport.md#196-acceptance-harness-corrections-and-re-review-candidate-2026-11-15)
records the corrections and fresh evidence at
`build/m19-harness-corrections/20261115-191134/`:

- `inputs.json`: **607 inputs**, SHA-256
  `3fd11a9cce532c722070cf8dca47deb4353bab5f6cba98fe6f7da16f66b8f90e`.
- `staged.json`: **five identical production JARs**, manifest SHA-256
  `3a471e359567a4cbcf611f57ccc9ab69707aec92e54b62e50319b3656034037c`.
- `gates.json` and four logs: freshly passed complete mapped M13 (90 commands),
  M16 (649), M17 with **both** contract flags (136), and M18 (273), sequentially.
- `commands.json`, `focused-audit.json`: fresh maintained-helper feedback,
  48 commands; 50 API and 13 CLI successes and the same counts of replacements.
- `mapped-audit.json`: actual compiler hooks observed **88 ordinary / 12 prepared**
  migrated API compiles. All 26 migrated CLI compile arrays were checked against
  recorded commands: M17/M18 `z.ceylon` before `a.ceylon`, M16 layouts 0/4/5 intact,
  and Java dependency flags only on M17 replacements.
- `freeze-test.log`: fresh disposable unchanged/add/remove/modify source/JAR
  controls against the driver's real inventory functions; PASS.
- `reused-evidence-delta.json`: exactly three modified harness files and one added
  verifier test against the 606-input candidate below. All other selected inputs
  and staged JAR contents match. Complete current inventories were rechecked
  around each gate and at completion.

Frontend validity, located intended diagnostics, original-body/execution checks,
fail-fast emission/publication hooks and absent rejected outputs remain required.
Review these maintained seams in `MigrationProof.java`, `migration.py`,
`final_candidate.py` and `final_candidate_test.py`. Historical default modes,
production code, fixtures and oracles were preserved.

The broader JUnit/clean-build/full-M19 and unaffected gates reuse the exact
§19.4 evidence below; they were **not freshly rerun** for this harness correction.
Fresh gates replace old gates 3/4/5/13; old gates 1/2/6–12/14–18 are reused.
The old inputs manifest hash is `881d2d1a13c74818f26b47539d404ab7533a88cf668f0ed77d9db7752430b11c`;
its staged manifest hash is `0e96ce148f75860be81293f20298035e1fc8fcd14c9fcc2d01d0c5294a3bf6fa`.
This is a documented harness delta, not a claim of one unchanged all-file freeze
or a fresh end-to-end run of all eighteen gates. Independent re-review remains
pending; leave the candidate uncommitted.

## Earlier full-gate candidate and reused validation

Read [spec 019](019-string-transport.md), the unchanged
[implementation handoff](019-string-transport-implementation-handoff.md), the
[coverage ledger](019-string-transport-coverage.md), and
[final history §19.4](../docs/history/milestone-19-string-transport.md#194-frozen-production-validation-and-independent-review-candidate-2026-11-15).

The §19.4 record is `build/final-m19/resume-20261115-102633-ba574aa3/`:

- `inputs.json`: **606 inputs**, SHA-256
  `881d2d1a13c74818f26b47539d404ab7533a88cf668f0ed77d9db7752430b11c`.
- `staged.json`: the five exact compiler JAR hashes; these stayed unchanged.
- `gates.json`, `01.log`–`18.log`, `summary.json`: **18 passing accepted gates**,
  exact argv/cwd/exits/timings and 9760.985s summed accepted time.
- `junit/`, `junit-summary.json`: **311 fresh ordinary JUnit tests**, no
  failures/errors/skips (105 typechecker, 171 JVM, 35 CLI). Complete M11 separately
  passed 280 fresh matrix cases plus 66 retained external commands.
- `migration-rollup.json`: per-ID/route/layout evidence for 58 API/22 CLI M19
  successes and the same counts of adjacent rejections.

The evidence is a production freeze with an explicit M9-only harness delta.
Gates 1–8 ran freshly at `build/final-m19/20261115-032652-c515b809/`. M9 then caught
an omitted String-only `I<String>` historical negative that correctly became
admitted under the shared rule. M9's new explicit mode preserves the same four
layouts/two orders as dormant successes and adds `I<String?>` replacements,
retaining frontend validity, locations, hooks and the intended generic-domain
diagnostic. Generic member-call exclusions are unchanged. The accepted spec and
planning handoff were not rewritten to hide this addendum.

`frozen-input-delta.json` verifies only M9's runner/admission assertion and the
final driver's M9 flag changed, with one new M9 helper. Every other input and all
five JARs matched. None of those changed files is consumed by gates 1–8; their
passing logs and fresh XML were copied byte-for-byte with `reused_from` metadata.
Gates 9–18 ran freshly and sequentially. All 606 final inputs and staged hashes
were rechecked at completion. Do not describe this as one unchanged all-file
freeze. No production, library, fixture, oracle, build or generator change occurred
between the accepted gates. The rejected initial M9 run remains in the parent
record and earns no passing-gate credit.

JDK: Temurin 25.0.4.1+1, selected through
`C:/Users/tako/.jbang/currentjdk`. Environment/version records are retained. No
increased deadlines or concurrent whole suites were used. To rerun the complete
current candidate from scratch:

```powershell
python specs/experiments/019-string-transport/final_candidate.py --jdk $env:JAVA_HOME
```

## Production seams to review

The production diff is confined to `ScalarLowering`:

1. `validateGenericArgument` admits the current unit's exact String declaration,
   recursively through existing source applications; type variables and source
   declaration identity stay intact. Check aliases and the supplied class also
   named String. No spelling/fixture-based decision is introduced.
2. `consume` accepts String in existing erased slots only after the existing
   physical non-null check. Constructor/member arguments use that same check.
3. `boundary` recovers concrete String results/adapter inputs with a cast and
   checks physical presence before converting to a variable/Object carrier.
   A String cast accepts null and is never the non-null proof.
4. `reference` recovers String from erased closed bound-method results. Review
   direct/bound interface dispatch and javac's result-only bridges together.

Existing exact logical signatures, recursive applications/projections, semantic
refinement checks, one implementation per declaration, final captures, typed
adapters, primitive fixed leaves and expression sequencing remain in place.
Inspect both predicate slots after substitution, including same-erasure projected
mismatches and nested callable inputs/results. An uninstantiated T body still
gains no print, equality, template, member, hash or type-test operation. Inspect
Java raw/local/conditional text, constructor/member calls, callback inputs/results
and captures before erasure. A present snapshot must retain its proof after the
original mutable nullable value changes.

No library source/API, pin, runtime artifact, build module, native String ABI,
reification, primitive boxing, optional actual, wider callable variance,
Finished/Iterator or general linking change is authorized or claimed.

## Executed evidence to inspect

M19 evidence: `build/acceptance-string-transport/20261115-034012-83afe2a0/`.
The complete runner passed 404 recorded commands, 444 logical API rejection
batches, 40 physical-null API rejections and 24 source-launch null rejections.
All canonical API/CLI classes and executable-JAR launches matched the entire
20-line oracle, final newline, exit 0 and empty stderr, including nonempty prepared
directory/JAR inputs. Standalone dependency checks yielded java.base. The
transport oracle remains `stored\ndispatch\ndispatch\n`.

Follow `ProductionProof.java`'s checked declarations and intact body bindings into
`*-inventory.json`, generated Program.java, `source-map.tsv` and `*-bytecode.txt`.
Original stages map to not 17 and and/or 19. Throwing String callbacks check trace
prefixes, skipped later effects and the corresponding generated stage frame;
JVM frames use Program.java, so use the map and bytecode/markers for Ceylon
attribution. Mixed String/source-reference uses retain one body per original.
Independent String stages exercise both truth outcomes. The old source-reference
oracle still executes. Correct Booleans alone are not the body proof.

Inspect `transport-bytecode.txt` for Object storage, String checkcasts and
ACC_BRIDGE/ACC_SYNTHETIC result bridges. `StringIdentity.java` verifies the same
String reference through erased storage for empty, equal-but-distinct and
supplementary-character content. Nested callable arguments/results, distinct
forwarded variables, separately retained stages and captures execute independently.
`TextProof.java`, `text-summary.txt` and `null-cli-*` cover explicit dependency
forms, raw/inferred/conditional/constructor/member/callback/capture rejection and
null/present/empty snapshots with single effects. The dynamic collision inventory
covers every actual emitted binary name, including helpers. Whole-batch admission,
previous-output preservation, origin corruption/impersonation and processor/
dependency isolation checks also passed. Actual inputs/binaries/maps are hashed.

The preservation gain is **zero new complete original files/bodies** and three
existing unchanged bodies usable on a broader domain. Planning section 19.1's
disposable overlay is historical evidence only and is absent from production
compiler paths.

## Independent rechecks

Freshly run changed-area JUnit, the canonical API/CLI launch forms, and migrated
positives/replacements. For example, from the root:

```powershell
./gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --tests '*GenericCallableCompilerTest' --tests '*NullableTextCompilerTest' --tests '*OriginalNotCompilerTest' --tests '*OriginalAndOrCompilerTest' --offline --console=plain
python specs/experiments/019-string-transport/production.py --jdk $env:JAVA_HOME --smoke
python specs/experiments/009-interface-implementations/production.py --jdk $env:JAVA_HOME --m19-contract --case generic-interface
```

The smoke/filter commands are explicitly incomplete acceptance. The completed
full gates are the evidence above. Use full mapped modes for M8/M9/M13/M16/M18;
M17 requires `--m18-contract --m19-contract`. Per-ID ledgers and recorded commands
identify the original inputs and replacements; always use fresh output paths.
M17's four M18 successes/Integer replacements remain additional to M19's String
mapping. Distinguish dormant selection/empty-entry execution from the separate
real transport and original-body execution probes.

Add an independent unchecked-text or nested-substitution probe, especially a
constructor-to-capture crossing or projected mismatch in either pair slot. Broaden
review if findings or evidence gaps warrant it. Isolation evidence is copied
inputs, argv/classpaths, hashes, fresh homes and executed dependency/processor
checks; OS-level filesystem/network denial and native/legacy String ABI behavior
were not tested or claimed. Leave closure and commit for the user's separate
decision after review.
