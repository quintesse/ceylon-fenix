# M31 closure status

**Closed 2026-11-17 following independent APPROVED verdict in round 1 and the
user's explicit close-and-commit authorization.** The reviewed inputs matched
before closure; the accepted 365-test clean result is reused without a suite rerun.
[Closure evidence](../docs/history/milestone-31-numerical-protocols.md#2026-11-17-milestone-closure).
The handoff and prior phase statements below are retained as historical records.

# M31 independent review handoff

Ready for review round 1, 2026-11-17. The user approved the entire
[spec 031](031-numerical-protocols.md), including both Integral's executable-string
witness boundary and private owner-field updates, then requested implementation
and an independent review/fix cycle. Baseline is closed M30
`3f4188d15f6c0d7f0e0567cb1ac5aac17403ee2b`. No commit or closure was authorized.

The candidate implements the six complete unchanged protocols, exact independent
operand applications, all original defaults plus Binary's original true expression,
virtual native/source slots, Byte's byte carrier/equality boundary, native Integer
bits/ordinal methods, bounded Integral rendering/assertion and owner-field updates.
All 200 original streams are unchanged. Original sources remain authoritative;
generated/boxed bridges and native headers receive no Ceylon body credit.
M30's three approved native JVM outcomes remain in direct/view tests.

Review the diff against HEAD and the source files linked by the
[implementation handoff](031-numerical-protocols-implementation-handoff.md).
The central changes are VerifiedNumericUnit/VerifiedNativeNumbers,
ScalarLowering's exact application/default/slot/update boundaries, ScalarIr's Byte
and bounded default-callable identity, JavaEmitter and transactional native staging.
The native primitive slices/retention ledger and IMPORTS describe every adaptation.
No sibling build/runtime dependency, remote resolver, metadata shell or public
library API change was introduced. General Object rendering, projected/widened
views, unrelated defaults, generalized generics, infix complement and the other
explicit exclusions remain out of scope.

The single required clean offline completion passed with the final frozen inputs:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

509.9736397 s wrapper-through-exit, exit 0, all 27 tasks executed; 365 fresh tests
(39 CLI / 219 JVM / 107 checker), zero failures/errors/skips. All 353 baseline IDs
remain; twelve tests were added. Environment: Windows 11 10.0.26200, Temurin
25.0.4.1+1-LTS, Gradle 9.2.1, existing bounded workers and provisioned offline inputs.

The 477 frozen code/build/test/fixture/license entries in
`build/m31-validation/inputs-before.json` match `inputs-after.json`; SHA-256:
`570dceb4e3c5479cbe25cea2f75f26c5996a07725a6aa72ca18466102bdc0b40`.
`candidate-files.json` identifies the full uncommitted candidate including the
finalized Markdown. No compiler/build/test/fixture input changed after completion.
Reuse this matching full result and probe concrete uncovered risks; do not repeat
an unchanged broad suite without a reason.

Evidence under `build/m31-validation/` includes:

- `completion.json`, `clean-completion.log`, `host.json`, `java-version.txt`,
  per-module XML copies, counts and the exact test-ID delta.
- `source-retention-before.json` and `packaged-retention.json`: all 200 streams
  match baseline/upstream and fresh JARs. Cumulative 35 bodies / 23 complete files /
  four intact selected-body files, plus one separately counted default expression.
- `native-retention.json`: all 115 original descriptors checked, 110 unchanged
  bodies and five documented adaptations (four unchanged from M30; Byte.equals new).
- `product-replay.json` and `isolated-product-candidate/`: exact accepted source,
  copied fresh compiler distribution, empty home, isolated classes/JAR stdout and
  stderr, jdeps, contents/javap, six located rejection cases and preexisting-output
  byte identity. The extra retained origin program shares one original plus body
  between Byte and Whole and checks native Byte minus/ordinal calls separately
  from the source default maps. These are durable artifact replays, not new gates.

The integrated suite covers original defaults versus overriding classes, native
actuals through exact views, retained defaults and full-arity callbacks, source/native
independent operand slots, numeric transport/equality, MIN/MAX signs/overflows,
true/false branches and throwing rendering, scale operand failures and failed
outer field stores preserving successful inner effects. The Binary+Ordinal-only
case also proves documentation edges do not select other protocols/native inputs.

Return APPROVED or CHANGES REQUIRED with impact, location, a concrete reproduction
or evidence, and focused fix/verification instructions. M31 remains open until a
review verdict; closure/commit requires later explicit user authorization.
