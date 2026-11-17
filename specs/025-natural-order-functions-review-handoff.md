# M25 independent review handoff

Phase: closed on 2026-11-17 after independent round-2 approval and explicit user
closure/commit authorization. The [closure record](../docs/history/milestone-25-natural-order-functions.md#2026-11-17-milestone-closure)
records the verified reviewed inputs. This handoff preserves the review candidate. Base is closed M24
`0da129293906faab7149522be0b78e12b3cec4e0`. The user approved all four functions in
[spec 025](025-natural-order-functions.md); the implementation followed the
[handoff](025-natural-order-functions-implementation-handoff.md).

## Candidate and validation identity

All code/build/test/fixture inputs are frozen in
`build/m25-validation/round2/inputs-before.json` and `inputs-after.json`.
Identical: 628 inputs, SHA-256
`7cdcd8d4954ee5ace90d0e7f57aa3c312241f6de8dbbcb8fcae8cc7d859e7905`, no non-Markdown
additions/deletions. Final all-file inventory:
`build/m25-validation/round2/candidate-files.json`, generated after this handoff
and final documentation; its digest is supplied separately. Read-only helper:
`build/m25-round2-manifest.py`.

Round 1 returned CHANGES REQUIRED with one P2 scope leak. The corrected select
arm now requires an actual Tree.IfExpression and one Tree.BooleanCondition for
T results. Both defaulting and exists forms are separate unused-source rejection
cases. Existing primitive/text branches are untouched. Only ScalarLowering.java
and GenericReferenceCompilerTest.java differ from the round-1 tested inputs.

Focused feedback passed 12 tests (generic 2/conditional 10), wrapper 37s. The single
clean completion on the corrected frozen inputs was:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Passed exit 0 in **555.4494228 seconds**, all 26 actionable tasks executed, all test
tasks fresh, **331 tests** (CLI39/JVM185/typechecker107), zero failure/error/skip;
44.5505772s under 600. Reports, before/after manifests, focused XML and resource
checks are in `build/m25-validation/round2/`. See the
[dated feedback](../docs/history/development-feedback.md#2026-11-17-m25-round-1-p2-fix-clean-completion)
and [finding/fix record](../docs/history/milestone-25-natural-order-functions.md#2026-11-17-independent-review-round-1).
Previous failed-run and successful round-1 evidence remains intact at its original
paths. This result supersedes the prior 540.5067201s result for current inputs.

All 331 round-1 testcase identities remain, zero additions/removals. The existing
negative family gains two independently observable sources and retains its
emission/publication traps. Approved Boolean-if selectors, actual original bodies,
lazy branches and prior primitive/text defaulting/exists behavior passed. The
real comparable CLI fixture retains both exact oracles and shared class/JAR,
java.base and publication checks.

## Changes and review seams

- `VerifiedLanguageFunction`: four complete-resource pins; package-member owner,
  bound/result/parameter identities, exact comparator direction and extrema
  condition/branch identities. Invocation-owned handles survive prepared checking;
  a detached result has no capability. Multi-declaration owners retain whole ASTs.
- `ScalarLowering`: selected declarations govern syntax, inventories and lowering;
  genuine use/import dependency edges select Comparable then Comparison; metadata
  never selects opposite functions, siblings or Iterable. Original line maps are
  retained and user source names colliding with pins are prefixed.
- Finite lexical signature admission for arbitrary user function/parameter names;
  direct calls prove the particular original Comparable<K> concrete self-type.
  Open operators use normal virtual slots with one generated body per function.
- Strict predicates honor overrides; != invokes actual virtual equals exactly once
  even on the same reference. Exact genuine Object.equals refinement binds a Java
  override; default Object identity implements inherited Identifiable semantics.
  Its unused Object input is an ABI boundary, with no general Object value support.
- Reference selection is limited to that lexical T, with ordinary expression-region
  sequencing and lazy short circuit/branches. Generic callable values, open calls,
  native actuals, print/equality/member/conditional scope leaks remain rejected.
- Tests demonstrate renamed block comparator/selector, second concrete type,
  asymmetric comparator, both predicate overrides, genuine non-reflexive equality,
  tied distinct instances, lazy branch effects, concrete callback wrapper, import
  selection/omission and user source collisions. Rejection batches assert a located
  unsupported error independently for each supplied source and forbid publication.

Inspect/probe concrete uncovered risks; the development guide permits reusing
matching full evidence. Do not add predecessor gates or rerun the full suite merely
for review. `git -c core.whitespace=cr-at-eol diff --check` passes, respecting the
repository's preserved mixed/CRLF endings.

## Preserved sources and boundaries

No original `.ceylon` source, public library API, native implementation, build or
dependency input changed. All four original resource lengths/digests and staged
JAR matches are in `resource-pins.json` and IMPORTS.md. No compiler/build sibling
access or compiler-time remote discovery was introduced. The count is sixteen
original bodies: nine fully executable unchanged files and two further intact
files with one executable owner each. There is no full runtime/library ABI claim.
Native domains, broad equality/reference conditionals, generic function values
and broader constraints remain separate decisions. No unresolved review finding remains within the approved scope.
