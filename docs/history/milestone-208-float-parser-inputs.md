# M208 Float parser prerequisites

## 2026-11-26 Implementation and focused verification

The `--float-parser-inputs` successor checks the whole unchanged pinned
`parseFloat.ceylon` unit with its JVM backend selected. It binds the scoped
import inside the private native implementation to the public static
`java.lang.Double.parseDouble(Ljava/lang/String;)D` in `java.base`. The
trusted symbol reader requires its declared unchecked
`java.lang.NumberFormatException`. Existing trusted members retain their
empty exception requirements.
[Contract](../../specs/r4-float-parser-inputs.md) |
[Provenance](../../IMPORTS.md#m208-float-parser-prerequisites)

The runtime emits the original private conversion and Character suffix
switch through the checked method selections. Their helpers are
package-private. The successor adds the byte-pinned native String
measure body and reuses the native contains and cursor methods. Checked
applications lower Character ranges in middle, lower, upper order,
with the upper bound skipped on lower failure. Membership evaluates
the sought Character once before the String. Iteration uses canonical
Finished and measurement indexes code points. One inferred catch on an
application try statement catches `java.lang.Exception` and reads the
caught message. M209 owns the public parse methods and state machine.

The maintained Float CLI case checks all ten suffixes and the original
invalid-suffix assertion, binary64 negative zero, overflow and
underflow, and the JDK exception type and message in the existing Java
observer under both defining loaders. The bundled Ceylon witness keeps
the earlier 61 lines and adds 18 observations for operand order,
supplementary traversal and slicing, native exception message and Error
escaping inferred catch. Classfile checks confirm the native leaf
invocation, exact Character and String methods, canonical Finished
getter and JVM exception table. The CLI and registration paths reject a
substituted helper. Removing the marker while retaining its product
provenance also fails admission. Runtime, producer, consumer and app
digests match across the refusal cases. The maintained bootstrap test
accepts the exact platform request and rejects the wrong descriptor,
missing throws declaration, wrong exception and an existing member
with a fabricated exception request.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' :typechecker:test --tests '*BootstrapTest.rejectsMissingOrMismatchedJvmBodiesAndPlatformMembersWithSourceLocations' --offline --console=plain --max-workers=4
~~~

The focused Float case passed in 15.986 JUnit seconds in the 17-second
final focused wrapper. The focused bootstrap case passed in 2.692
JUnit seconds and was up to date in the final focused wrapper. The
JUnit reports are in `build/m208/focused/`.

## 2026-11-26 Initial frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The first candidate exited 0 in **545.1209879 seconds**. All 27 tasks
executed and all 688 tests ran freshly (96 CLI, 421 JVM and 171
typechecker), with no failures, errors or skips and the same test
identities as M207. The 815-path before and after manifests match at
SHA-256 `7b0ff9dfbcba7ca6fb503d42f869b8ce546d29745ccff6c7588edfe60654b39c`
on base `35797ceee2e71914fb180de7db8f28f4a10709e0`. The machine used
Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle
9.2.1 with four workers. The logs, manifests and XML are archived in
`build/m208/completion-initial/`.

## 2026-11-26 Independent review round 1

**CHANGES REQUIRED** against `35797ceee2e71914fb180de7db8f28f4a10709e0`
and frozen 815-path manifest
`7b0ff9dfbcba7ca6fb503d42f869b8ce546d29745ccff6c7588edfe60654b39c`.

### P2 inferred catch loses the Throwable message fallback

The new inferred-catch branch in
[ScalarLowering.java](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java)
calls `java.lang.Exception.getMessage()` directly and treats its result
as the checked non-null Ceylon String. The original JVM compiler uses
`Util.throwableMessage` for the checked Throwable member. Its pinned
body returns an empty String for a bare Java exception and uses the
immediate cause's message when the exception has no message of its own.

The independent scratch app compiled successfully against the frozen
staged compiler and an admitted Java static dependency. It caught a
bare RuntimeException, a RuntimeException with a null direct message
and a cause with a message, and a RuntimeException with an explicit
message. The run printed `null`, `null` and `direct 😀`, then exited 1
with NullPointerException while reading the first checked message's
String size. The expected lines are empty, `underlying Ω`,
`direct 😀`, and `0`.

Select the original utility body for the successor and use it for
this checked message read. Keep the actual JVM exception table and
Error propagation. Add focused coverage of the direct, empty and
cause-message paths and rerun the frozen candidate validation.

~~~powershell
python build/m208/review-round-1/message_probe.py
~~~

The scratch directory retains the frozen compiler JARs, Java dependency,
Ceylon reproducer, emitted application, stdout and stderr.

### Other verified paths

All 815 input paths and five frozen document hashes matched. The original
parseFloat.ceylon and native String.java matched their upstream Git
blobs byte-for-byte. The independent rebuild reproduced the 134-entry
M207 predecessor. The 136-entry successor adds the private parser owner
and its binding ledger, updates String.class and the source/index
records, and reconciles all 135 index rows.

The private helpers executed all ten suffixes, preserved the pinned
invalid-suffix assertion, and agreed with the actual Java leaf on
signed zero, overflow, underflow, and NumberFormatException payloads.
Reflection and the measured resolver verified the exact java.base
owner, public static descriptor and declared unchecked exception.
Other exception or member requests were rejected. Ordinary Ceylon
source could not import the trusted leaf. Verified ordinary and
registered launches exercised supplementary membership, negative and
clipped code-point slices, String iteration including break and else,
and Character range order including a skipped upper-bound prelude.
The predecessor and successor controls matched. Three changed runtime
products failed compilation and registration before output or witness
stdout, preserving all 10 protected artifact digests.

~~~powershell
python build/m208/review-round-1/provenance.py
python build/m208/review-round-1/probe.py
~~~

The initial clean offline wrapper passed all 688 fresh tests in
545.1209879 seconds. Independent JUnit identities and before/after
manifests match. The wrapper increased 0.686 seconds from M207.
Float and Byte cases increased 0.685 and 0.422 seconds respectively.
No existing case or wrapper crossed the clean growth threshold.

## 2026-11-26 Round 1 correction and focused verification

Inferred catch now links the checked Throwable.message read to
`Util.throwableMessage(Ljava/lang/Throwable;)Ljava/lang/String;`. The
successor-only Util source retains the previous methods and adds the
exact upstream method at lines 1038–1049 inclusive. The builder
pins that adapted input and verifies the public method on the same
runtime owner. Earlier runtime products keep their prior Util payloads.

The maintained CLI case now compiles an additional small Ceylon
application against an independently compiled Java dependency. The
Java fixture throws three RuntimeExceptions and a Java AssertionError.
The application prints the bare message's size as `0`, the Unicode
message of a cause when the exception has no message of its own, and
the explicit Unicode message when both are present. The AssertionError
escapes the inferred handler and the JVM exits 1. The linked catch
descriptor is verified directly in the bundled application bytecode.
The 79-line ordinary and registered application witnesses and both
runtime owner observations still pass.

The focused CLI test completed in 17.206 JUnit seconds and the
wrapper exited 0 in 19 seconds. The report is in
`build/m208/focused-fixed/`.

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The corrected candidate exited 0 in **549.148869 seconds**, 80.851131
seconds under budget, with the same JDK 25, Gradle, worker and host
configuration as the initial run. All 27 tasks executed, and all 688
tests ran freshly (96 CLI, 421 JVM and 171 typechecker), with no
failures, errors or skips. The test identities match M207. The
818-path before and after manifests match at SHA-256
`595cd9782f0878b494e5f7029b1d97ef8f549fab5a75ef7316286fc9382a8625`
on base `35797ceee2e71914fb180de7db8f28f4a10709e0`. Logs, task timings,
input and document hashes, and JUnit reports are in
`build/m208/completion/`. The expanded Float case took 16.761 JUnit
seconds. [Timing and coverage](development-feedback.md#2026-11-26-m208-float-parser-inputs-clean-validation)

### Runtime reconciliation

`python build/m208/replay.py` used the staged compiler to reproduce the
134-entry M207 predecessor exactly at SHA-256
`bc22889f40d53814ed493dc630641388953bf4dff24c052e9b23b03a9e57109f`.
The 136-entry successor has SHA-256
`ca8ed98531f2141df0ee7d9b6d4d9db573ed1a0918b533e9ec44d7800fd86906`.
It adds the package-private parser owner class and its binding ledger.
It changes the String and Util classes and the entry index, omission
and provenance records. The other 129 entries match exactly, including
the String cursor and previously verified Float and ParseException
owners. The original pinned parseFloat.ceylon and String.java match
their upstream Git blobs byte-for-byte. The method added to Util also
matches the original JVM source byte-for-byte.

The replay inspected the JVM method descriptors and ran the 79-line
oracle under ordinary and registered `java.base` launches with full
verification. The predecessor refused the Character range prerequisite
with a located diagnostic and no publication. The independent Java
dependency supplied the bare, cause-only and explicit messages, and
its Java Error escaped the inferred handler. Logs, disassembly and
artifact inventories are in `build/m208/replay/`.

### Matched batch-baseline comparison

All three cases passed with the same matched staging and focused
command as M203 and M207. The wrapper took 53.906 seconds, up 4.200
from M203 and 1.779 from M207. The expanded Float case took 3.204 and
1.660 seconds longer against those baselines. The Byte and boxed Float
controls remained within 0.767 seconds of M203 and 0.021 seconds of
M207. No case or wrapper threshold was crossed. The XML, comparison
and logs are under `build/m208/matched-timing/`.
[Matched timing](development-feedback.md#2026-11-26-m208-matched-timing-comparison)

## 2026-11-26 Independent review round 2

**APPROVED** against `35797ceee2e71914fb180de7db8f28f4a10709e0` and
the fixed 818-path manifest at
`595cd9782f0878b494e5f7029b1d97ef8f549fab5a75ef7316286fc9382a8625`.
The actual file paths, sizes, hashes and five frozen document hashes
matched. The round-2 delta consists of the successor utility selection
and binding, the catch lowering and the related test additions. The
ordinary parser input fixture's byte change is its final line ending.

The successor-only Util resource adds the exact upstream
`throwableMessage(Throwable)` method at lines 1038–1049 and leaves
the existing two method bodies intact. The checked inferred-catch
message read now invokes its public static
`(Throwable)String` slot. The JVM handler still catches Exception.
The original method checks an immediate cause only when the direct
message is null. The no-cause branch supplies an empty String.

The independent round-1 Ceylon reproducer compiled and ran against
the independently rebuilt successor. It printed an empty line,
`underlying Ω`, `direct 😀`, and `0`, then exited 0. The maintained
ordinary Java-dependency fixture also demonstrated explicit-message
precedence and Java Error escaping inferred catch. Existing ordinary
and registered launches retained the 79-line oracle and the checked
parser prerequisites.

The rebuilt M207 predecessor stayed byte-identical. The fixed successor
contains 136 entries and its 135 index rows match the payloads. The
independent JVM probes confirmed the original suffix switch and trusted
leaf, Unicode Character and String behavior, bound evaluation order
and predecessor controls. Both compiler and registration refused a
successor containing the predecessor's Util.class. The earlier missing
marker, forged index and substituted parser owner trials also failed
before output or witness stdout. All 10 protected digests matched.

~~~powershell
python build/m208/review-round-2/provenance.py
python build/m208/review-round-2/probe.py
python build/m208/review-round-1/message_probe.py build/m208/review-round-2/evidence/float-parser-inputs.jar 'build/m208/review-round-2/staged/*'
~~~

All 27 tasks and 688 test cases ran freshly and passed. The independent
JUnit identities match the first M208 candidate, M207 and M203.
The before and after input manifests match. CLI check finished last,
followed by staging. The fixed wrapper took 549.148869 seconds, up
4.714 seconds (0.87%) from M207. The Float case took 16.761 seconds,
up 1.618 seconds, and Byte replay took 29.478 seconds, up 0.852.

The matched wrapper took 53.906 seconds, up 4.200 seconds from M203
and 1.779 seconds from M207. The Float case rose 3.204 and 1.660
seconds, respectively. Both other cases changed by less than one
second against each comparison. No runtime growth threshold was
crossed. The inferred-catch finding is resolved.
[Matched timing](development-feedback.md#2026-11-26-m208-matched-timing-comparison)

## 2026-11-26 Closure

[Independent round 2](#2026-11-26-independent-review-round-2) approved
M208. All 818 working and staged inputs match the reviewed manifest at
SHA-256
`595cd9782f0878b494e5f7029b1d97ef8f549fab5a75ef7316286fc9382a8625`.
The matching clean offline check passed 688 fresh tests in 549.148869
seconds. The matched focused run stayed within the growth thresholds.

At closure the provenance note now gives the inclusive original
Util.throwableMessage line range 1038–1049, including its closing brace.
The reviewed IMPORTS.md SHA-256 was `022ae0125278d7fff1afa083604bee1a00a884c2825d1b6d57d1e1478ba2614f` and the corrected
document SHA-256 is `fe98e7dab9f3e5402e9bd47d5f5db0d292d37d58cc9a025226da9cc0505cfb57`. The four other reviewed documents
match their reviewed hashes.

M209 compiles the original parser state machine and publishes Float.parse
and the nullable parseFloat wrapper.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
