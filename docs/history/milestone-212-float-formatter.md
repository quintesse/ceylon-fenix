# M212 Float formatter

## 2026-11-26 Implementation and focused verification

The `--float-format` successor lowers the complete original checked
`formatFloat.ceylon` body. It verifies that the original Ceylon
`Float.format` calls `package.formatFloat` with five distinct bound
formals in order. The two JVM entry points use the same checked body.
Each owner exposes five positional arities and four default methods.
Direct calls use the existing written-order snapshots and fill missing
arguments in formal order, through the defaults on the selected owner.
The ABI carries the nullable thousands separator as the original
boxed Character. The selected math helper, builder, String text
operations and Character span retain their existing JVM owners.
[Contract](../../specs/r4-float-formatter.md) |
[Provenance](../../IMPORTS.md#m212-checked-float-formatter)

The maintained Float case adds 20 application observations after the
existing 113-line prefix and runs the same 133 lines under ordinary and
registered JVM verification. It compares separately compiled Ceylon
calls to both entry points with the 55 adapted `numbers.ceylon` examples,
the minimum-subnormal and maximum-finite examples, 13 further exact
outputs and six exact assertion messages. The new observations cover
preserved alias and shadowing behavior, written argument effects,
omitted and explicit-null separators, supplementary decimal and grouping
characters and an abrupt argument that cuts off the later argument.
The separator assertions check order before NaN, infinity and zero.

Disassembly checks both owner descriptors, the exact default call
sequence, the static wrapper's single call to the top-level formatter
and the actual body calls to the builder, Character range and numeric
helpers. The existing observer verifies the separately compiled caller
and both runtime owners in ordinary and registered loaders. The
maintained refusal family adds a changed formatter record and checks
independent compilation and registration failures with preserved
output digests. The existing owner-substitution refusals still run.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The focused wrapper passed in 20 seconds. Its XML is at
`build/m212/focused/CompileCommandTest.xml`. The investigation archive
at `build/r4-post203-plan/m212-format-probe.zip` has SHA-256
`6f0547b6ebeff427c3f657e70d3e2d23d2f071ebe950cf6a0ca485e1fad909b5`.

### Matched batch-baseline comparison

The same three focused CLI cases ran freshly on the frozen M212 inputs.
The wrapper took 54.847 seconds, up 0.606 from M211 and 5.141 from M203.
The Float case took 18.664 seconds, up 0.309 and 4.412 seconds against
the same baselines. Its cumulative increase was 31.0 percent and stayed
0.588 seconds below the absolute threshold. The Byte replay and boxed
owner controls moved by no more than 0.646 seconds against either
baseline. All three cases passed. Logs and XML are in
`build/m212/matched-timing/`.
[Matched timing](development-feedback.md#2026-11-26-m212-matched-timing-comparison)

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **541.8159002 seconds**, 88.1840998 seconds under
budget. All 27 tasks executed and 688 tests ran freshly (96 CLI, 421 JVM
and 171 typechecker), with zero failures, errors or skips. Test identities
match M211. Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1
and Gradle 9.2.1 used four workers.

The 840 before and after inputs match, and all five frozen documentation
hashes match. The input manifest SHA-256 is
`b160958d482be9786d6a618b604e147f1da5c3a3450c163a251d27b430df914e`
on base `d573568a4c3f67648c7ed7df41fabe31d7e940b9`. Reports and
per-case comparisons are in `build/m212/completion/`.

The clean wrapper decreased 0.909 seconds from M211. The expanded Float
case took 18.657 seconds, up 0.496. Byte replay took 28.536 seconds, down
0.210. CLI check finished last, followed by compiler staging. The clean
and matched timing reviews found zero growth flags.
[Timing and coverage](development-feedback.md#2026-11-26-m212-float-formatter-clean-validation)

### Staged runtime reconciliation

`python build/m212/replay.py` rebuilt the 146-entry M211 runtime
exactly at SHA-256
`95a3bd07bc42a5a7431c4a8cfed825566e8d1f356f2f53ed5380a0fca7c83888`.
The 147-entry M212 successor hash is
`0830fc54c8ffc65631c8de61a809c88e03842ef8b1611ad258ca15eda0606aaf`.
It adds the formatter binding ledger and changes the index and two
formatter owners. The other 143 entries match byte-for-byte.

The staged compiler rebuilt the separate Ceylon consumer, emitted
both owners and ran both 133-line launches under `java.base` with
full JVM verification. The replay matched the original formatter,
Float and their selected prerequisite source bytes to the pinned Git
blobs and verified the selected fixture hash. M211 replayed the
113-line prefix and refused each new formatter entry point in a
separate app compile with a located diagnostic and no output.
Archives, signatures, witness output and refusal logs are under
`build/m212/replay/`.

## 2026-11-26 Independent review round 1

**APPROVED**

Reviewed the complete M212 diff on
`d573568a4c3f67648c7ed7df41fabe31d7e940b9`. The 840 candidate
inputs match the canonical and matched manifests, and all five
reviewed documentation hashes match. The checked formatter and
Float sources, numeric helpers, range sources and native String
match the pinned upstream Git blobs.

The formatter projection lowers the whole pinned checked body. The
checked JVM wrapper forwards the distinct declaration-site
parameters in order. Both runtime owners expose all five
positional arities and four declaration-site defaults. The default
completion path snapshots supplied values in written order and
invokes missing defaults in formal order. The body uses the
existing Float arithmetic, Character digit and neighbor, String
repeat and reversal, builder, and Character range owners.
The assertion string uses the original Ceylon annotation and
condition fragment, matching the legacy assertion diagnostic's
operand text and line separators.

The clean staged compiler reproduced the 147-entry successor at
SHA-256
`0830fc54c8ffc65631c8de61a809c88e03842ef8b1611ad258ca15eda0606aaf`
and the exact 146-entry M211 predecessor. All 143 shared payloads
and 146 successor index rows matched. The 18 binding rows describe
the two owners' verified public calls and defaults, with JVM
Character for a nullable grouping separator.

The independent JVM observer extracted 55 checks from pinned
numbers.ceylon and ran those and its two full-range endpoint
expectations through the two JVM slots and separately compiled
Ceylon calls. A Java BigDecimal reference checked 8,192 raw-bit
Float inputs through all four routes. Further controls checked exact
Ceylon assertion class and text, Unicode Nd validation and duplicate
precedence before special Float values, ties and grouped carry, signed
rounded zero, and precision normalization. Actual loaded class
origins and disassembled calls matched the emitted owners.

The independently compiled source library verified written-order
named effects through five state changes and an abrupt call that
stopped after two. The independently compiled application matched
the same oracle in ordinary and registered JVM verification. It
observed local formatter shadowing, omitted and nullable separators,
supplementary grouping and decimal output, and abrupt evaluation.
The selected named form is the existing named specified syntax
`name = expression;`. Shorthand, anonymous and inline declaration
forms received the established located JVM syntax diagnostics.

Both launch modes accepted the genuine M211 predecessor's existing
operations, and the predecessor rejected each new entry with a
located verified-runtime diagnostic. Malformed arguments received
located source diagnostics. Removing the formatter marker and
substituting the real predecessor Float class with a recomputed
index refused compilation and registration before publishing
output or writing witness stdout. All eleven protected artifact
digests matched.

~~~powershell
python build/m212/review-round-1/provenance.py
python build/m212/review-round-1/probe.py
~~~

The canonical wrapper freshly executed 688 tests, with JUnit
identities matching M211 and no failure, error or skip. CLI check
finished last, followed by compiler staging. The wrapper took
541.816 seconds, down 0.909 from M211. The expanded Float case took
18.657 seconds, up 0.496, and Byte replay took 28.536 seconds, down
0.210. No clean growth threshold was crossed.

The matched wrapper took 54.847 seconds, up 0.606 from M211 and
5.141 from M203. The expanded Float case took 18.664 seconds, up
0.309 and 4.412. Byte replay and boxed owner controls shifted by at
most 0.646 seconds. No matched growth threshold was crossed.
[Matched timing](development-feedback.md#2026-11-26-m212-matched-timing-comparison)

## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M212. All 840 working and staged inputs match the reviewed manifest at
SHA-256
`b160958d482be9786d6a618b604e147f1da5c3a3450c163a251d27b430df914e`.
All five reviewed documentation hashes matched before closure. The usage
guide now specifies `name = expression;` for the supported named syntax.
Its reviewed SHA-256 was
`1f4e0a24f7597a465be7efbdbc0aef6cb395036f762ce07c8dc3b54bc38f7873`.
The staged wording has SHA-256
`8c9815724a9ca5bd4aa1f29b64ded9e992745e4e51dec2be5e742d0489d39dc1`.
The other four reviewed documentation hashes match.

The clean offline check passed 688 fresh tests in 541.8159002 seconds
and the matched cases remained within the runtime growth thresholds.
Both packaged launches preserved the first 113 lines and added 20
formatter observations. M213 links the Float-indexed Iterable and List
paths and the checked Iterable.getFromFirst default.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
