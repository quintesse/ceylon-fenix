# M20 independent review candidate

Implementation baseline: `63b260e1b6aef30418d36ddd1d458cfa255bf00d`.
[Accepted contract](020-reference-identity.md) · [implementation handoff](020-reference-identity-implementation-handoff.md) · [dated evidence](../docs/history/milestone-20-reference-identity.md).
Review and P2 fix verification are complete. The user authorized milestone closure
and commit on 2026-11-16. See the [closure record](../docs/history/milestone-20-reference-identity.md#2026-11-16-milestone-closure).

## Review seams

- `ScalarLowering.parameterKind` admits the fresh language module's exact
  Identifiable type only at required top-level non-generic single-list parameters.
  `ScalarIr.Identity` retains that logical distinction from generic erasure.
  `identityValue`, checked frontend subtyping at direct argument crossings and
  `consume` admit concrete source instances or already proven parameters.
  Existing result/storage/capture/callable/generic gates remain active.
- The original operation and user `===` share one IR operation. `ExpressionRegions`
  retains sequencing; `JavaEmitter` casts references to Object before Java `==`
  (also permitting distinct concrete generated types after frontend checking).
  It tracks Object as a referenced type and adds an expression source-map anchor.
- `VerifiedLanguageFunction` adds the 863-byte SHA-256 pin and validates both
  parameter-read declaration identities. `LanguageBootstrap` hashes the parser
  bytes before decoding; both checker routes create invocation-owned handles.
  Owner-specific metadata permits Comparisons and the resolved descriptive
  identityHash literal only in this verified method. No hash implementation runs.
  DocLink syntax is admitted only under verified documentation sites.
- `ReferenceObjectCompilerTest` covers same/fresh objects, parameter forwarding,
  once-only ordered operands, alias/homonym separation, caller-to-single-method
  IR binding, source-map line 20 and javap reference-comparison/call instructions.
  Independent located rejections cover disjoint direct operands, String,
  frontend-valid Boolean calls, and out-of-scope Identifiable positions.
- `OriginalAndOrTest` preserves predicate binding checks and adds the fourth
  handle on ordinary/prepared routes plus corruption cases. Selective named
  import tests now check all four descriptors; the text fixture executes all four.
  Existing predicate-specific callback controls remain predicate-specific.
- `CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar` shares the
  maintained fixture with JVM tests. It retains all M19 output, appends the exact
  five-line M20 trace, checks empty stderr in both launch forms and java.base only.

## Evidence and reproduction

Use the [M20 record](../docs/history/milestone-20-reference-identity.md) and
[feedback record](../docs/history/development-feedback.md) for final commands,
results, timings, counts and artifact paths. Reuse the archived clean run after checking its frozen inputs and reports.
It already executed the maintained suite.
No historical gate or new exclusion/filter is required. Broader Identifiable
storage, native values, boxing and library ABI remain outside this candidate.
