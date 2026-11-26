# M206 linked checked Float stream extrema

## 2026-11-26 Implementation and focused verification

The verified `--float-stream-extrema` successor publishes Float.max and
Float.min on the existing runtime Float owner. It selects the declarations
by checked identity and validates their generic Absent bound, applied
Iterable input and Float|Absent result. The staged methods derive the
initializer, predicates and comparisons from the checked syntax and bind
the iterator argument, local accumulator, update and returns to their
original declarations. The final assertion tests the reified Absent and
uses the original Ceylon AssertionError owner. The runtime methods have
the erased descriptor `(TypeDescriptor,Iterable)Object`. The pinned
Float.ceylon bytes remain unchanged.
[Contract](../../specs/r4-float-stream-extrema.md) |
[Provenance](../../IMPORTS.md#m206-checked-float-stream-extrema)

Source-library consumers export Float or Float? according to the checked
Absent. `Iterable<Float,Nothing>` uses the Java Void generic signature
marker and the runtime bottom descriptor. `Iterable<Float,Null>` uses
the canonical runtime Null descriptor. Passing a nonempty source to
an explicit nullable invocation selects Null for that invocation and
preserves the same input object. The controlled covariance bridge keeps
the public iterator and object identity. The standalone application
takes the nullable runtime result across its existing private optional
numeric boundary. The inherited map implementation now delegates
absence through its source. The generated exact nonempty producer
supplies bottom, including through a chain of maps.

The maintained Float CLI case compiles separate source producer and
consumer JARs, checks the runtime and caller bytecode, and compiles a
separate Java observer. Under ordinary and registered loading the
observer checks caller and producer origins, Empty, Singleton and both
source Iterable shapes, finite ordering, signed zeros, raw NaN, decisive
infinity, abrupt traversal and the nonempty empty-iterator assertion.
Each measured iteration takes one iterator acquisition, pulls in order,
and stops at the original cutoff. The observer also checks once-only
argument evaluation and the Null and bottom descriptors of mapped results.
The bundled application preserves the 56-line prefix and adds three
extrema observations. Checked incompatible elements and absence fail
before publication. The runtime refuses altered or removed binding
records and preserves previously published artifacts.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The final focused run exited 0 in 18 wrapper seconds. Its report is
archived in `build/m206/focused/`.

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **540.6727212 seconds**, 89.3272788 seconds
under budget. Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin
25.0.4.1+1 and Gradle 9.2.1 used the four-worker configuration. All
27 tasks executed. All 688 tests ran freshly (96 CLI, 421 JVM and 171
typechecker), with zero failures, errors or skips and the same test
identifiers as M205. The before and after 806-path manifests match at
SHA-256 `26aab19fa74c61ab8d81e365feb2e0fc6dbd12d8fc804fa983609107c606b0dc`
on base `a2c8076282812e3fdfdde554eb858d3460f7eba9`. Logs, timing
and XML are in `build/m206/completion/`. The expanded Float case took
14.571 JUnit seconds, up 0.530 from M205. The focused run recorded
15.107 JUnit seconds.
[Timing and coverage](development-feedback.md#2026-11-26-m206-float-stream-extrema-clean-validation)

### Product reconciliation

The staged compiler reproduced the 132-entry M205 predecessor at SHA-256
`c87d897b29043efd1ed64b11a38186366d0e90e5899afef03d3a3652ddd4a364`.
The 133-entry successor SHA-256 is
`09a360c905f4654cf963b80b8a594f1dad4ed2f25cf43501f371c0efd86697f5`.
The checked body binding record is the only addition. Float.class,
TypeDescriptor.class, Iterable.class, Mapped.class, Mapped$Cursor.class
and the provenance, omission and index ledgers changed. The other 124
entries match. The omission ledger now reserves native stream extrema
fast paths.

`python build/m206/replay.py` rebuilt both products, compiled the
source producer and consumer separately, and verified the 59-line
application oracle with `--limit-modules java.base -Xverify:all` in
ordinary and registered class-directory launches. A direct extrema
source-library call using the authentic predecessor exited 1 with
the located missing binding diagnostic and no output JAR. Outputs,
runtime comparison and disassembly are in `build/m206/replay-final/`.

Standalone application calls use the prior public Empty and Float
Singleton transport. Source-defined Float producers and their cursors
use the separately compiled source-library path, including the new
nonempty carrier. The application-local private producer boundary
continues from the earlier Float traversal milestone.

### Matched batch-baseline comparison

All three cases passed under the same matched staging and focused
command as M203. The wrapper took 51.798 seconds, up 2.092 seconds
from M203 and 0.278 seconds from M205. The expanded Float case took
15.142 seconds, up 0.890 from M203 and down 0.096 from M205. No
individual case or wrapper threshold was crossed. The archived XML,
command and timeline are in `build/m206/matched-timing/`.
[Matched timing](development-feedback.md#2026-11-26-m206-matched-timing-comparison)

## 2026-11-26 Independent review round 1

**APPROVED** against `a2c8076282812e3fdfdde554eb858d3460f7eba9` and the
806-path candidate manifest at
`26aab19fa74c61ab8d81e365feb2e0fc6dbd12d8fc804fa983609107c606b0dc`.
The before and after manifests match byte-for-byte. The actual build and
test inputs and five frozen document hashes matched. The checked
Float.ceylon matched its upstream Git blob byte-for-byte. The two source
ledger ranges match the checked declarations. The emitter derives the
initializer, logical and numeric operators, and member reads from the
checked syntax. Verified declaration bindings supply the accumulator,
loop argument, item, update, returns and final reified assertion.

The isolated staged-compiler run reproduced the exact 132-entry M205
runtime. The 133-entry successor changes eight predecessor entries and
adds one binding record. All 132 index rows match their payloads.
Disassembly confirmed both public `(TypeDescriptor,Iterable)Object`
runtime slots, real iterator and Finished calls, and the absence
assertion path. Separately compiled producers expose
`Iterable<Float,Null>` and `Iterable<Float,Void>`. The source consumer
uses the exact Null and bottom descriptors independently of those
generic signatures. Its nullable result is the public Float box or
null, and its nonempty result is a primitive double.

The separate Java observer checked runtime, producer and consumer
origins, both signed-zero orders, exact selected box identity, raw NaN
payload, ordered pulls and cutoff at the decisive NaN or infinity.
Opposite infinity left a later failure observable. A false nonempty
claim raised the original assertion after one Finished pull. The same
input returned null when the Ceylon call explicitly chose Null absence.
A lazy two-map chain retained bottom from the nonempty source, and
mapping a nullable source retained Null. The Float-to-Integer Ceylon
source-map probe reached the existing projected Integer receiver gate.
The widened nonempty Float input still worked with the earlier sum.

The ordinary and registered application probes used Empty and
Singleton through the established public input path. The general
application carrier recovered Null and present values into the
existing private Float? representation. The existing 56-line prefix
still includes private Float cursor checks. Trying to pass an app-local
private Float producer directly to a linked extremum received a located
input/absence diagnostic. The exact source producers passed through
the separately compiled library route authorized for this milestone.
[Established source producer boundary](../../specs/r4-source-float-iterable.md)

The authentic M205 predecessor refused the new extremum binding with a
located diagnostic. Incompatible element and absence applications
failed. Removing the new binding record, changing it with a matching
forged index, and substituting M205's TypeDescriptor.class each failed
compilation and registered loading with exit 2. There was no fresh
output or witness stdout. All 13 protected artifact digests stayed
identical.

~~~powershell
python build/m206/review-round-1/provenance.py
python build/m206/review-round-1/probe.py
~~~

The fresh clean invocation executed all 27 tasks and all 688 tests,
with zero failures, errors or skips. The independent JUnit identities
matched M205 and M203. CLI check finished last, followed by staging.
The wrapper took 540.6727212 seconds, up 2.581 seconds (0.48%) from
M205. The expanded Float case took 14.571 seconds, up 0.530 seconds,
and Byte replay took 28.877 seconds, up 0.221 seconds. No case crossed
the growth threshold.

The matched M206 wrapper took 51.798 seconds, up 2.092 seconds from
M203 and 0.278 seconds from M205. Independent XML checks confirmed that
the Float case changed by +0.890 and −0.096 seconds, Byte replay by
+1.111 and +0.291 seconds, and the boxed Float ownership control by
−0.005 and +0.006 seconds against those baselines. The matched batch
comparison and the clean predecessor comparison require no growth fix.
[Matched timing](development-feedback.md#2026-11-26-m206-matched-timing-comparison)


## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M206. The working and staged inputs match all 806 paths in the reviewed
manifest at SHA-256
`26aab19fa74c61ab8d81e365feb2e0fc6dbd12d8fc804fa983609107c606b0dc`.
The matching clean offline check passed 688 fresh tests in 540.6727212
seconds and the matched focused run passed within the growth thresholds.
The successor verified the original checked extrema and preserved the
56-line application prefix with three additional observations.

The reviewed contract hash was `2b7a6b5f64a9ceae88e68e1538740410e402f0f1bb61972fccd9c1822324e517`.
Closure clarifies the existing application and source-library producer
boundary in the contract at `fb7aa499e448cc09de145774d671662d6b4fb007b7f5c6041910a447feee619a`.
The implementation and fixtures match the reviewed manifest.

M206 is closed within its approved checked stream scope. M207 links
the checked ParseException constructor and the Float|ParseException
result path.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
