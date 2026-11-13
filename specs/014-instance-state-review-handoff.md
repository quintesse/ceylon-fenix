# M14 independent-review handoff

**Historical handoff:** independent review passed and the user authorized M14
closure and commit on 2026-11-13; see [closure §14.5](../docs/history/milestone-14-instance-state.md#145-milestone-closure-2026-11-13).
The instructions below record the review-stage boundary.

2026-11-13. Review the complete accepted spec 014 scope against baseline `e8bbe44`.
M1–M13 remain closed. M14 is implemented but **open**; do not close or commit.
The existing uncommitted planning documents and canonical/experiment fixtures
are intentional inputs. Include untracked files when reviewing the worktree.

Read AGENTS, PLAN, spec 014, its implementation handoff and history §§14.2–14.3.
Authorization covers all three checkpoints and the private field/constructor
representation; it does not authorize library changes or any excluded expansion.
The parked String proposal remains unapproved.

Review these implementation seams:

- `ScalarIr`: constructor parameters, typed mutable/immutable storage, optional shared
  getter slots and the ordered initializer are independent. There is one physical
  generic source type/body per declaration with the existing carriers.
- `ScalarLowering`: identity-based storage registration; private owning-instance
  reads/writes; shared virtual getter dispatch; explicit/inferred eager declarations;
  required immutable private parameters; logical frontend generic checking before
  erased lowering. Direct-body fields differ from nested-block locals. Verify no
  other-receiver write, public setter, deferred field or new generic operation leaks in.
- `ExpressionRegions`: initializer operations take the same pass as function/member
  bodies. The M12 single-traversal fix and snapshot-before-later-region behavior
  must remain intact. Writes execute their RHS completely before storing.
- `JavaEmitter`: private final versus mutable fields, constructor parameter binds
  followed by lexical operations, no declaration-site initializers or helper holders.
  Inspect branch-local source maps, abrupt completion and result-only bridges.
- `CeylonJvmCompiler`, semantic frontend and dependency/publication code are unchanged.
  Whole-batch admission, javac isolation, collision inventory, dependency recheck,
  nonreplacement/races and retained internal-failure evidence must still hold.

The retained frontend accepts bare initializer `return;` in some forms. M14 does
not change it: an explicit typed-admission guard rejects return anywhere inside
initializer statements, including nested control blocks. Forward/self-escape and
other invalid semantic programs retain frontend diagnostics. Check this distinction.

Reproduce the complete regression command sequence in the implementation handoff,
then run `production.py` and the supplemental `untaken.py` as documented in
[production instructions](experiments/014-instance-state/PRODUCTION.md).
Inspect the completed production summary, commands/hashes, physical inventory,
reflection harnesses and failed-attempt records referenced in history §14.3.
`InstanceStateCompilerTest` provides focused behavior, exact canonical source-map
checks and real declaration/file/package permutations. Older M8/M9/M11/M12/M13 runners
replace only newly admitted negatives, with positive replacements and adjacent
late/shared-variable/initializer-assert controls; inspect those changes explicitly.
Retain M12 long-chain and M13 invoked/unused P2 regressions.

Check every row of spec 014 §5, not just the canonical output. In particular inspect
argument/field/statement/write throws, failed-RHS retention, separate instances and
aliases, shared eager snapshots versus computed reads, all storage carriers,
reference identity and generic casts/refinements, nested loop targets, and lazy
constructor/mutation suppression. Production harnesses invoke real generated code;
they do not reimplement Cell or claim original library reuse.

Limitations remain those of specs 012–014: no public setter ABI, late/global/object
initialization, captured callables, broader generics, library linking or runtime
bundle. No original library files/imports/adaptations or complete unchanged original
implementation closures are newly demonstrated. Isolation audits are not an
OS-enforced denial claim. The generated layout remains private application output.


Accepted evidence to inspect first:

- `build/m14-final-validation.json`, `build/m14-clean-check.log`,
  `build/m14-final-check.log` and `build/m14-final-test-counts.json` distinguish the
  clean 267-test run from the corrected-source 166 fresh/101 reused results.
- `build/acceptance-instance-state/20261113-010641-c530a270/` is the final main
  production acceptance: 119 commands, 50 families, 300 fail-fast arrangements,
  exact unchanged oracle, constructor expression regions and a 229-file hash inventory.
- `build/acceptance-instance-state-untaken/20261113-011040-c8e8c99b/` adds six API
  and two CLI untaken P2 rejections; it claims no application execution.
- The corrected M11 full rerun is
  `build/acceptance-interface-chains/20261113-005800-08955c77/` (343 commands,
  280 API rejections). The earlier orchestrator retains its obsolete-negative
  failure; use the aggregate's replacement record, not a false all-green claim
  for that original process. All other final runner paths are in history §14.3.

These are implementor acceptance results, not independent review or milestone closure.
