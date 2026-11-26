# M205 direct Float constructor and members

## 2026-11-26 Implementation and focused verification

The verified `--float-direct` successor selects the checked unnamed Float
constructor and all 29 direct shared instance members by model identity.
It validates their required input types, JVM carriers and actual declaring
owner. The new binding ledger covers those 30 instance slots and the
binary64 comparison helper. The builder retains the native Number and
Exponentiable edges and verifies the inherited earlier products.

The runtime stages the seven previously absent boxed getters and the
pinned primitive comparison helper. Both linked compare slots use the
original `new Exception(new String(...))` throw body. The selected native
Exception constructors and default message rules accept the existing
Ceylon String. The Java String overload retains its former superclass
initialization, including subsequent `initCause`. OverflowException
retains its class and its Java String message bridge. Its superclass
remains the same Ceylon Exception owner. The original Float.ceylon
declarations remain byte-identical.
[Contract](../../specs/r4-float-direct-members.md) |
[Provenance](../../IMPORTS.md#m205-original-float-constructor-and-direct-members)

Direct positional construction emits `new Float(double)`. Direct member
calls use the typed runtime Float slots. A Float result is recovered as a
double or passed forward as the same box across an admitted protocol
boundary. Exact Float `<=>` calls the linked primitive comparison helper.
The scalar and source declaration routes for authentic predecessor
products are still available.

The maintained Float CLI case adds an independent Ceylon consumer and
verifies all 31 required JVM signatures for construction, members
and primitive compare in its bytecode. It checks actual runtime-owner and consumer-class
origins. The separate Java observer covers predicates, signed zero, edge
powers, mixed numeric equality and hash, comparison and integer conversion,
exception class and message, cause behavior, and receiver and argument
evaluation. The packaged ordinary and registered launches preserve the
first 52 observations and add four direct constructor and member results,
including a same-spelled source member. Runtime admission refuses altered
or missing successor markers and a substituted Exception owner before
publishing output.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The final focused case passed in 16 wrapper seconds. Its XML is archived
under `build/m205/focused/`.

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **538.0917452 seconds** on Windows 11 Pro build
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four
workers. All 27 tasks executed. All 688 tests ran freshly with zero
failures, errors or skips (96 CLI, 421 JVM and 171 typechecker).
Their identifiers match M204. The 800-path working input manifests
before and after the run match at SHA-256
`71affc2cc5e12da70ea94599e8b1f88d0d7ac507b5aef5a6c3f9720a3b53e8e1`
on base `3823a0c8d7c5609e8d4f0992c41005c9c77435f0`. Logs, timelines,
XML and the candidate input delta are under `build/m205/completion/`.
The Float CLI case took 14.041 JUnit seconds, compared with 14.748
for M204. The final focused case took 14.746 JUnit seconds.
[Timing and coverage](development-feedback.md#2026-11-26-m205-direct-float-clean-validation)

### Runtime reconciliation

The staged compiler reproduced the 131-entry M204 predecessor at SHA-256
`51592f23be1d7c27e72f0ce52e2ec75ece6658f13582a8c58d779be27301bd31`.
The 132-entry successor SHA-256 is
`c87d897b29043efd1ed64b11a38186366d0e90e5899afef03d3a3652ddd4a364`.
The new direct binding record is the only added entry. The Float and
Exception classes, Float protocol binding record, entry index, source
ledger and omission ledger changed. The remaining 125 entries,
including OverflowException.class, match exactly. The updated
protocol binding record identifies the restored original boxed compare.
The compiler and programs use this checkout's staged inputs and the
explicit runtime JAR. An independent read of the pinned upstream Git
blobs reproduced the eight native excerpts and the unchanged checked
Float.ceylon bytes. That provenance comparison is in
`build/m205/upstream.json`.

`python build/m205/replay.py` rebuilt both runtimes, compiled the direct
Ceylon library against the successor and checked the authentic
predecessor refusal with exit 1 and no output JAR. Three separately
compiled applications exercised uncaught direct compare, scalar
compare and integer overflow against the successor with
`--limit-modules java.base -Xverify:all`. Each exited 1, with empty
stdout and the exact language exception owner and message. Runtime
JARs, bytecode, refusal output and failure traces are in
`build/m205/replay-final/`.

### Matched batch-baseline comparison

All three focused cases passed using M203's matched staging and
canonical focused command. The wrapper took 51.520 seconds, up 1.815
from M203 and 0.650 from M204. The expanded Float case grew 0.986 and
0.780 JUnit seconds against those baselines. Byte replay and the boxed
ownership control were faster than M204. The XML and timing
comparison are under `build/m205/matched-timing/`.
[Matched comparison](development-feedback.md#2026-11-26-m205-matched-timing-comparison)

## 2026-11-26 Independent review round 1

**APPROVED** against `3823a0c8d7c5609e8d4f0992c41005c9c77435f0` and the
800-path candidate manifest at
`71affc2cc5e12da70ea94599e8b1f88d0d7ac507b5aef5a6c3f9720a3b53e8e1`.
All actual build and test inputs and the five frozen document hashes
matched. The before and after manifests were byte-identical. The checked
Float.ceylon matched the upstream Git blob byte-for-byte. Its unnamed
constructor and 29 direct shared instance members matched the verifier's
inventory. Extracting the documented native ranges independently
reproduced Float.direct. The reviewed Exception input retains the
upstream boxed constructor and message logic, with the prior Java
String bridge and documented class-name adaptation.

An independent rebuild reproduced the exact 131-entry M204 JAR at
`51592f23be1d7c27e72f0ce52e2ec75ece6658f13582a8c58d779be27301bd31`.
The successor added one binding record and changed six entries, leaving
125 predecessors byte-identical. All 131 indexed payloads reconciled
with actual entry paths, sizes and digests. Disassembly checked all 31
public Float slots, the source library's direct constructor and boxed
and primitive compare calls, and both original boxed Ceylon String
exception call sites on Float.

The ordinary and registered application runs distinguished Ceylon Float
under an imported alias from a user type named Float. Both evaluated
the receiver before the argument's let prelude. A failing receiver's
comparison emitted the original exception and skipped the argument.
The predecessor and successor both executed the earlier bound method
reference, string, scalar compare and conversion control. The authentic
predecessor refused the newly bound constructor at its source location.
Arbitrary-object equality and named-call boundaries also held.

A separately compiled Java observer exercised the source library's
Number box identity, direct calls, signed-zero comparison, conversion
at both signed 64-bit boundaries and their neighbors, and symmetric
Float/Integer equality and signed hash around the strict ±2^53 bounds.
It checked exact exception classes, messages, cause fallback and
initialization, and the code source of runtime owners. The maintained
observer exercised the full direct member family and boundary powers.
Both packaged launches retained the 52-line prefix and appended the
four expected new observations.

A missing binding record, a same-size modified record with a matching
forged index, and the authentic predecessor Exception.class substituted
into the successor each failed compilation and registered loading with
exit 2. Fresh output remained absent, no witness stdout ran, and all
12 protected file digests matched.

~~~powershell
python build/m205/review-round-1/provenance.py
python build/m205/review-round-1/probe.py
~~~

The fresh clean run executed all 27 tasks and 688 tests, with zero
failures, errors or skips. The independent JUnit inventory matched
M204 and M203. CLI finished last, followed by staging. The wrapper
took 538.0917452 seconds, 10.315 seconds (1.88%) less than the last
comparable clean run at M204. The Float case improved by 0.707 seconds
to 14.041 seconds, and the Byte replay improved by 0.469 seconds to
28.656 seconds. No case crossed the growth threshold.

Independent XML checks also confirmed the matched M203 batch control.
M205 took 51.520 wrapper seconds, 1.815 seconds longer than M203 and
0.650 seconds longer than M204. The affected Float case grew 0.986 and
0.780 seconds against those baselines. The Byte replay changed by
+0.820 and −0.063 seconds, with the boxed Float owner control slightly
faster than both. No matched change requires a runtime growth fix.
[Matched timing](development-feedback.md#2026-11-26-m205-matched-timing-comparison)


## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M205. The working and staged inputs match all 800 paths in the reviewed
manifest at SHA-256
`71affc2cc5e12da70ea94599e8b1f88d0d7ac507b5aef5a6c3f9720a3b53e8e1`.
The matching clean offline check passed 688 fresh tests in 538.0917452
seconds. The matched focused run passed within the growth thresholds.
The successor preserved the verified Float owner and the 52-line
packaged prefix, with four new direct Float observations.

M205 is closed within the approved direct positional call scope. The
next milestone publishes checked stream extrema over exact Float
iterables.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
