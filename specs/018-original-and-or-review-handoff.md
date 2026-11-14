# M18 independent-review handoff

Review the uncommitted working tree on `aae397f0398acd85128fffeb27f634e69d69a048`
against [spec 018](018-original-and-or.md), its
[implementor handoff](018-original-and-or-implementation-handoff.md) and
[coverage ledger](018-original-and-or-coverage.md). The approved planning files
and prototype remain historical inputs. Closure and commit require separate
user authorization after independent review.

The candidate executes two additional complete unchanged original files,
`and.ceylon` and `or.ceylon`, at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Spec 018 and IMPORTS record their
byte counts and hashes. Both original bodies are at line 19. M17 not execution
is separate credit. No source/native adaptation, public API change, runtime
artifact, broader generic transport or general library linking is introduced.

Trace `LanguageBootstrap.read` from the actual consumed byte array through its
fixed descriptor hash check and UTF-8 parse. All three pins are checked on every
bootstrap, selected or not. The complete 200-unit semantic bootstrap produces
fresh handles by package/member/AST identity. Both checker routes carry the
immutable handle list separately from user units. Public constructors carry an
empty list. The singular accessor is retained for existing M17 callers and returns
the not handle; lowering uses the complete list.

In `ScalarLowering`, check whole-batch identity selection of resolved uses and
explicit named imports before function/type-variable registration. Stable
not/and/or order emits each selected unit once. The metadata owner map grants
only the verified method and its documented first-list parameters. Each full
checked tree passes syntax admission; annotation lists and specifier expressions
remain intact. Ordinary `functionStage`, immutable capture, indirect invocation,
AndOp/OrOp, expression regions and Java emission supply all execution behavior.
No predicate intrinsic or Java substitute is present. Current-unit attribution
and user-path escaping cover all pins, including unselected origins. Existing
collision admission sees every emitted signature and closure before publication.

Final evidence lives under `build/m18-final/`: the frozen non-document manifest,
staged JAR hashes, exact gate argv/logs/status/durations and copied fresh JUnit
XML/counts identify the candidate. The [dated history](../docs/history/milestone-18-original-and-or.md)
records complete acceptance directories, failed incremental attempts and limits.
Each M18 acceptance directory contains commands, resource pins, original/caller
maps, generated Java, dynamic factory/stage/binary inventories and bytecode.
Only `summary.json` indicates a complete runner pass. The planning prototype is
not production execution evidence.

Run changed-area tests and canonical proof freshly, sequentially:

```powershell
./gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --tests '*OriginalNotTest' --tests '*BootstrapTest' --rerun --offline --console=plain
./gradlew.bat :jvm:test --tests '*OriginalAndOrCompilerTest' --tests '*OriginalNotCompilerTest' --rerun :cli:prepareCompiler --offline --console=plain
python specs/experiments/018-original-and-or/production.py --jdk $env:JAVA_HOME --smoke
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --m18-contract
```

The M18 smoke is incomplete acceptance; the default command is the full proof.
Inspect its complete throwing cases and both line-19 callback sites. A shared JVM
line alone cannot distinguish p from q: require the markers, mapped source columns
and actual conditional branch over the second invokeinterface. Verify that stage
captures are distinct and the received Object is passed unchanged to both calls.

Audit the four mapped M17 families by stable ID in the ledger. Require the same
24 API layouts and four CLI batches to succeed with the correct user entry,
selected original factory/map and dormant-use behavior. Their Integer replacements
must typecheck, reject at backend admission with located diagnostics and preserve
no-emission/publication safeguards. All 26 unaffected families remain active.

Add an independent mixed-origin or callback-order probe, preferably with aliased
user homonyms and a genuine pair in one batch, or independently interleaved
stages with a skipped throwing callback. Broaden checks if findings or evidence
gaps warrant it. Source/argv/classpath audits do not claim an OS filesystem or
network trace. Mutable frontend trees remain invocation-owned.

All 17 final gates passed. The candidate contains 593 frozen non-document inputs.
The manifest SHA-256 is `1e6d7f333e9d26eace12f1d745019258ac75989b36ed1f9fdf89fa22d52b0d55`.
See the [final evidence](../docs/history/milestone-18-original-and-or.md#185-final-validation-and-independent-review-handoff-2026-11-14)
for commands, counts, hashes and verification limits.
