# M30 closure status

**Closed 2026-11-17 following independent APPROVED verdict in round 2 and the
user's explicit close-and-commit authorization.** The reviewed inputs matched
before closure; the accepted 353-test clean result is reused without a suite rerun.
[Closure evidence](../docs/history/milestone-30-practical-numbers.md#2026-11-17-milestone-closure).
The handoff and prior phase statements below are retained as historical records.

---

# Round 2 verdict

**APPROVED, awaiting user closure.** Both round-1 findings are independently
verified. The reviewed 649-input manifest and matching 353-test clean run are
identified below. The post-verdict inventory of all 809 tracked/nonignored files
is `build/m30-validation/round2/review/post-verdict-files.json`.
[Independent review](../docs/history/milestone-30-practical-numbers.md#2026-11-17-independent-review-round-2).

# Round 2 implementation handoff

Phase: **ready for independent review round 2**. Round 1 returned CHANGES REQUIRED; both P1/P2 fixes are
implemented and await independent verification. No closure/commit authorized.

The indirect-call argument loop now invokes the existing checked boundary after
consumption. Source constructors count long/double as two JVM slots, other
carriers as one, and reject more than 254 explicit slots before emission. Four
changed files, no added/deleted inputs relative to the original candidate.
Regression coverage includes scalar-to-view I/F retained callbacks, callee/operand
order and abrupt paths, a running 127-Float constructor, and located pre-emission
128-Float/mixed-width rejection with CLI status/stream/publication assertions.

Matching clean offline completion: **502.9410019s, exit 0, 353 fresh tests
(39 CLI / 207 JVM / 107 checker), zero failures/errors/skips**, all 27 tasks
executed; 97.0589981s below 600s. Revised 649-input SHA-256:
`da6dbdad855ced1927ea32b272982fc2a54f7bf81dcefe6a86175884b74762f2`. `build/m30-validation/round2/` contains matching before/after
manifests, input delta, candidate inventory/patch, full/focused reports and exact
reviewer repro commands/streams. All 200 Ceylon streams, 67/71 native retention
and 29/17 plus four partial-file accounting remain unchanged. Review may reuse
this matching completion and probe the two fixes. Original round-1 evidence is
preserved below and under `round1-candidate/` / `review1/`.

---

# M30 practical numbers — independent review handoff

Phase: **ready for independent review round 1**, review round 0; no commit/closure authorized.
Base: `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc` (closed M29).
Authority: [accepted spec](030-practical-numbers.md), [implementation handoff](030-practical-numbers-implementation-handoff.md),
[approval and evidence](../docs/history/milestone-30-practical-numbers.md).

## Candidate identity

Frozen 649 implementation/build/test/fixture/resource/license inputs have matching
before/after SHA-256 `24d45f5809ed35552c5ecf80f8ac030089cffb8d3df87873ddc780e26c5a9645`. Exact files/sizes/hashes, additions and deletions
are in `build/m30-validation/inputs-before.json` and `inputs-after.json`.
`candidate-files.json` identifies every tracked/nonignored candidate path, including
documentation; `candidate.patch` covers tracked changes. Fourteen inputs added,
none deleted. The working tree remains uncommitted.

## Behavior and review seams

- LanguageBootstrap/TypecheckResult/VerifiedNativeNumbers: whole-stream pre-parse
  pins and invocation-owned exact native/predicate identities; detached results
  do not acquire trusted selections. No original Ceylon source/API bytes changed.
- ScalarIr/ScalarLowering/ExpressionRegions/JavaEmitter: double bits, checked
  literal diagnostics, native overload selection, direct/native view arithmetic,
  local update sequencing and native numeric casts distinct from existing fixed
  scalar Long ABI slots. Existing primitive II paths remain primitive.
- NativeBox members implement the demanded original M28 protocol slots, including
  native minus; one original plus/times body serves native and source witnesses.
  Unary-positive exact I/F views recover the app box payload through NumericCastExpr;
  source self identity/casts are unchanged. Regression covers branches, callback,
  getters/fields and retained methods. General Box<Integer>/identity<Float> stay rejected.
- CeylonJvmCompiler/NativeNumbers: pinned packaged Java excerpts/license stage in
  the existing fresh-output transaction, explicit binary collision protection,
  JDK-only errors and no sibling/runtime/network inputs. Original helpers retain
  their packages; NumericValue is `org.eclipse.ceylon.fenix.runtime`.
- Native equality/compare adaptations and throwable seams are explicit in IMPORTS;
  `native-origins.tsv` is separate from genuine Ceylon source-map anchors. Original
  Float predicate trees execute, including a colliding user filename regression.

## Executed evidence

Exact completion: `.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`.
JDK 25.0.4.1+1 Temurin, Windows NT 10.0.26200.0, pinned Gradle 9.2.1, offline.
**499.4791255s, exit 0, 352 fresh tests (39/206/107), no failures/errors/skips**;
all 27 actionable tasks executed; 100.5208745s below the limit. See completion.json, log, copied module
XML, counts and test-identifier delta. Seven JVM IDs added, none removed from M29.

The retained standalone public CLI application matches the exact 24-line oracle
as classes and a JAR, empty stderr, java.base only, with license packaged:
`build/m30-validation/acceptance/commands.json`. The maintained CLI case also runs
source/native witnesses together in both modes. Focused feedback and superseded
failed/interrupted/over-budget attempts are separately retained.

All 200 original streams match baseline/upstream/fresh JAR. Native ledger verifies
71 exact descriptors: 67 unchanged normalized bodies and four adaptations. Native
shells, three real throwable counterparts and compiler-owned seam have separate
accounting. Cumulative Ceylon execution is 29 bodies, 17 whole unchanged files plus
four intact selected-body files. No full native wrapper/runtime closure claimed.

## Remaining findings and limits

No known functional findings remain. Prior green
inputs exceeded the timing budget; the final matching run is below it by
100.52087449999999s. Review may reuse this matching completion and
probe specific risks. Numerical protocols/Byte, general numeric transport and
reusable ABI remain outside the approved contract.
