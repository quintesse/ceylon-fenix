# M204 linked Float pair extrema

## 2026-11-26 Implementation and focused verification

The `--float-pair-extrema` product builds on the verified
`--float-aggregates` runtime. The builder selects the two direct static
declarations from the fresh checked Float model and verifies their
required Float parameter and result types. It stages the pinned original
JVM members on the existing Float class, verifies the public static
slots and fingerprints the whole runtime payload. The binding record
maps the Float.ceylon declarations at lines 158–167 and 173–182 to the
Java methods at lines 289–291 and 293–295, respectively. Both emit
`(DD)D`. The original Java methods retain `@Name("x")` and `@Name("y")`
and call `java.lang.Math.min` and `java.lang.Math.max`. The compiler
selects a direct call by the checked Float owner and declaration
identity. The checked Float.ceylon unit stays byte-identical.
[Contract](../../specs/r4-float-pair-extrema.md) ·
[Provenance](../../IMPORTS.md#m204-original-two-operand-float-extrema)

The maintained Float CLI case compiles PairExtrema independently of the
producer, then separately compiles a Java observer against the Ceylon
caller and runtime JAR. It verifies finite values, both operand orders
for signed zero, infinities and NaN, and two effectful operand calls
evaluated once in written order. Classfile inspection verifies the
native Math calls and public static Float descriptors, plus the
Ceylon caller's actual owner and invocation kind. The separate observer
checks the caller and runtime class origins, including when its
verification runs inside the registered application loader. The bundled
ordinary and registered launches both match the same 52-line oracle.
The packaged fixture now exercises a nested call to both extrema.

The companion M203 replay case uses the authentic aggregate predecessor
for its existing scalar and combined oracles. A separate compile of
PairExtrema with that validated JAR exits 1 with the located missing
binding diagnostic and leaves the requested output absent. The Float
case refuses modified or missing binding records and a substituted
Float.class at runtime admission with exit 2, publishes no new output,
and compares the existing consumer JAR before and after those attempts.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The final focused Float run exited 0 in 16 wrapper seconds. Its one case
used 14.515 JUnit seconds. The companion Byte/replay case passed in the
earlier two-case focused check. The final measurement of both cases
comes from the completion suite. Reports are under `build/m204/focused/`.

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **548.4062856 seconds**, 81.5937144 seconds
under budget on Windows 11 Pro 26200, Ryzen 9 5950X, Temurin
25.0.4.1+1 and Gradle 9.2.1 with four workers. All 27 tasks executed.
All 688 tests ran freshly, with zero failures, errors or skips
(96 CLI, 421 JVM, 171 typechecker). Their identifiers match M203.
The 794-path before and after input manifests match at SHA-256
`895cb6e2c3897feb3a73c3da9febdc720ef219a61fd25b75a5667ee4d0db67e8`
on base `b627fd419b43260025f3d9adc964cb72c3579af3`. The clean
log, timeline, XML, test identities and inputs are archived in
`build/m204/completion/`.
[Timing and coverage](development-feedback.md#2026-11-26-m204-float-pair-extrema-clean-validation)

### Product reconciliation

`python build/m204/replay.py` rebuilt both products using the clean staged
compiler. The 130-entry predecessor reproduces M203 byte-for-byte at
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
The successor contains 131 entries and has SHA-256
`51592f23be1d7c27e72f0ce52e2ec75ece6658f13582a8c58d779be27301bd31`.
The new binding record is the only added entry. The updated Float.class,
source ledger, omission ledger and entry index account for the four
changes. The other 126 entries match exactly. There are zero removed
entries. The omission ledger now names stream extrema specifically.
The packaged build and application runs use inputs from this checkout,
the staged compiler, JDK and the explicit verified runtime JAR.

The staged compiler independently compiled the PairExtrema source
library and the 52-line application. Disassembly verifies both static
Float call sites in the application, and ordinary and registered
class-directory launches with `--limit-modules java.base -Xverify:all`
match the oracle. The artifact comparison, JARs, class inventories in
the compared archives, disassembly and outputs are in `build/m204/replay/`.

### Matched timing against the batch baseline

The matched focused command passed the same three cases as M203. The
wrapper took 50.870 seconds, up 1.165 seconds. The changed Float and
Byte/replay cases increased 0.206 and 0.883 JUnit seconds, respectively.
The unchanged boxed Float control increased 0.043 seconds. The command,
logs and XML are under `build/m204/matched-timing/`.
[Matched comparison](development-feedback.md#2026-11-26-m204-matched-timing-comparison)

## 2026-11-26 Independent review round 1

**APPROVED** against `b627fd419b43260025f3d9adc964cb72c3579af3` and the
794-path candidate manifest at
`895cb6e2c3897feb3a73c3da9febdc720ef219a61fd25b75a5667ee4d0db67e8`.
The independent inventory matched all actual input paths, byte counts
and SHA-256s before and after validation. The checked Float.ceylon is
byte-identical to the pinned upstream file. Independently extracting
Float.java lines 1–9 and 289–295 with the documented whitespace
normalization reproduced the native excerpt.

The builder verifies direct member identity, static/shared shape, exact
Float types, and the required `x` and `y` parameters against the checked
source. The runtime supplies both public static `(DD)D` methods on the
same Float owner with the original Name metadata and direct Math calls.
An independent rebuild matched the authentic predecessor JAR digest.
The successor had 131 entries, with the new pair binding record, four
changed entries and 126 byte-identical predecessor entries. All 130
index rows matched the actual payloads in both directions.

A separate application and a separately compiled source library each
called both extrema through an imported Float alias. Disassembly traced
the library calls to `ceylon.language.Float` and the native methods to
`java.lang.Math`. Under `--limit-modules java.base -Xverify:all`, ordinary
and registered application launches ran the left operand once before
the right operand's let prelude. The same-spelled application instance
and top-level methods retained their own results. The maintained Java
observer checked finite extrema, signed zero, opposite infinities, NaN
and effectful operands through the compiled Ceylon consumer under both
loaders. The packaged 52-line oracle and M203 replay oracles passed.

The authentic predecessor refused the new calls with located diagnostics
for both application and library compilation. The positional-only
boundary held. Removing the successor binding, altering it with a
forged matching index, and substituting the authentic predecessor
Float.class each stopped compilation and registered loading with exit 2.
There was no new compiler output or witness stdout. All 12 protected
file digests matched after the refusals.

~~~powershell
python build/m204/review-round-1/provenance.py
python build/m204/review-round-1/probe.py
~~~

The clean offline completion command executed all 27 tasks, with 688
fresh tests and zero failures, errors or skips. The independent JUnit
inventory matched M202 and M203. CLI finished last, followed by staging.
The wrapper took 548.4062856 seconds, 14.666 seconds (2.75%) longer than
the last comparable clean run at M202. The Float case grew 1.036 seconds
to 14.748 seconds. The Byte replay grew 4.899 seconds to 29.125 seconds.
None of those changes crossed both thresholds. M203 used the incremental
command. Its Float and Byte replay cases were 0.813 and 1.572 seconds
faster than M204 in the respective completion runs.

The matched M203 and M204 focused XML records confirm the Float and
Byte replay increases were 0.206 and 0.883 seconds. The unchanged boxed
Float case increased 0.043 seconds. The matched wrapper took 50.870
seconds, 1.165 seconds longer than M203. The current batch baseline and
last comparable clean run need no runtime growth fix.
[Matched timing](development-feedback.md#2026-11-26-m204-matched-timing-comparison)


## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M204. The working and staged inputs match all 794 paths in the reviewed
manifest at SHA-256
`895cb6e2c3897feb3a73c3da9febdc720ef219a61fd25b75a5667ee4d0db67e8`.
The matching clean offline check passed 688 fresh tests in 548.4062856
seconds, and the matched focused timing passed. The successor retained
the verified Float owner and both existing packaged witness oracles.

M204 is closed within the approved direct positional call scope. The
next milestone is the direct Float constructor, properties and methods.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
