# M17 independent-review handoff

Review the working tree on baseline `7654102` against
[spec 017](017-original-not.md), the
[implementation handoff](017-original-not-implementation-handoff.md) and
[coverage ledger](017-original-not-coverage.md). All three implementation
checkpoints were authorized. Closure and commit require separate instruction.

The implementation executes one complete unchanged original file:
`language/src/ceylon/language/not.ceylon` at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`, 716 bytes, SHA-256
`b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584`.
The exercised actuals are M16's admitted non-null source references with exact
callback agreement. No original source/native adaptation, new runtime artifact,
broader generic transport or library API change is claimed.

Trace the exact byte array in `LanguageBootstrap.read` through UTF-8 decoding and
the single resource parse. The successful full bootstrap creates a
`VerifiedLanguageFunction` for its sole checked shared method. `CeylonTypechecker`
attaches it on both successful normal/prepared routes; `TypecheckResult.units()`
still contains only user inputs. Public constructors cannot attach trust.

In `ScalarLowering`, inspect whole-batch resolved-use/import selection before
function/type-variable registration. Selection uses `==` on the genuine model.
The selected unit's full checked tree passes the shared syntax visitor with
exceptions only for the two exact doc nodes. Typed metadata checks are scoped to
the method and first parameter; annotation lists are never edited. Its existing
specifier then takes the ordinary `functionStage`/indirect-call/Boolean-negation
path. Context switches to the original unit for source locations. The entry
remains a user function; no selected use/import means zero emitted library bodies.

Review evidence is in the [dated M17 record](../docs/history/milestone-17-original-not.md),
especially §17.3 and its final gate appendix. `build/m17-final/` stores freeze
manifests, per-gate logs/status/durations, copied fresh XML, counts and compiler JAR
hashes. The complete M17 run directory is identified there; it contains every
command/exit/stdout/stderr, raw resource hash, API identity observations, generated
Java/maps, dynamic helper inventories/hashes and javap output. `summary.json`
distinguishes a complete run from incomplete `--smoke`/`--preflight` evidence.
The §17.1 planning probes remain historical and are not production implementations.

Run focused changed-area checks freshly, one suite at a time:

```powershell
./gradlew.bat :typechecker:test --tests '*OriginalNotTest' --tests '*BootstrapTest' --rerun --offline --console=plain
./gradlew.bat :jvm:test --tests '*OriginalNotCompilerTest' --rerun :cli:prepareCompiler --offline --console=plain
python specs/experiments/017-original-not/production.py --jdk $env:JAVA_HOME --smoke
```

The smoke includes CLI/public API canonical class/JAR launches, dynamic
factory/stage/bytecode/map inspection, a throwing callback frame mapped to the
original call at `not.ceylon:17:13`, repeated identities, the prepared checker
route and a forged user display path alongside a genuine call. It is explicitly
incomplete acceptance. Run the default command for the complete M17 gate.

Add an independent impersonation probe. Useful boundaries include a same-signature
user alias mixed with genuine not, exact original display-path collision, the
byte-identical annotated user copy, explicit import without a call, and a same-path
resource on a local Java dependency. Check that the genuine target is selected
only by identity and ordinary user metadata remains rejected. Inspect canonical
bytecode and the throwing callback's runtime frame rather than relying on matching
stdout alone. Broaden validation if findings or evidence gaps warrant it.
