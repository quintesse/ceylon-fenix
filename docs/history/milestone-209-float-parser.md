# M209 checked Float parser

## 2026-11-26 Implementation and focused verification

The `--float-parse` successor compiles the checked original
parseFloatInternal body and both public wrappers. The two unchanged
Ceylon source files match the pinned upstream bytes. The JVM Float
forwarding signature follows the original native Float.java method.
[Contract](../../specs/r4-float-parser.md) |
[Provenance](../../IMPORTS.md#m209-checked-float-parsing)

The private carrier has eleven canonical states. The projection
validates each checked Value read separately from its checked
Constructor case type. It emits the nine ordered switch arms,
including two grouped arms, from the checked conditions and
expressions. The result domain excludes the initial state. The final
state test uses the same five checked singleton reads. The emitted
body uses the existing Character, String and Finished slots,
including code-point interpolation for the first offending character.
It invokes the verified private JDK conversion leaf and reads messages
with the original JVM Throwable fallback.

The public Float.parse slot returns the exact Float|ParseException
carrier through Object. The public parseFloat(String?) slot returns a
nullable runtime Float, skips the parser for null, and forwards the
successful reference. Source-library calls retain the public carrier.
Scalar application calls use the established optional Float bridge
when their private storage requires it. The earlier private Float
stream witness caught an incompatible representation during focused
development and verified the corrected bridge.

The maintained CLI family compiles the caller as an independent Ceylon
library with a Float type alias and a parseFloat import alias. The JVM
observer checks both result arms and the actual caller and runtime
origins in the ordinary and registered loaders. The cases cover all
ten SI suffixes, decimal and exponent forms, grouping and suffix
errors, Unicode and whitespace, negative zero, overflow, underflow,
NaN and infinity spellings, and nullable results. Classfile inspection
checks both public descriptors, their delegation, the private native
leaf and the original JVM catch table. The combined 87-line oracle
keeps its 79-line prefix and observes one evaluation of a nullable
wrapper input. The compiler and registration reject a substituted
private parser implementation before publication or witness stdout.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The focused wrapper passed in 21 seconds. The report is in
`build/m209/focused/`. The executable checked-tree oracle from
`build/r4-post203-plan/m209-parse-oracle.zip` was adapted in ignored
scratch files to select the actual M208 verified tree and compare the
M209 runtime outputs. All 22,643 strings matched both public forms,
including raw bits for 343 valid inputs and exact failure messages for
22,300 invalid inputs. The original oracle's injected Throwable control
also passed. Logs and adapted sources are in `build/m209/oracle/`.

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **549.1730724 seconds**, 80.8269276 seconds
under budget. All 27 tasks executed, and all 688 tests ran freshly
(96 CLI, 421 JVM and 171 typechecker), with zero failures, errors or
skips. The test identities match M208. Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 used four workers.
The before and after 822-path manifests match at SHA-256
`9e5271313514b4618ca9c2ac528347a79ddc785adde53c2aa507a6d62467bb84`
on base `8127fb61762751638bc7b4791b72601ce421b8b6`. Logs, JUnit
reports, task timings and reviewed documentation hashes are under
`build/m209/completion/`. The expanded Float case took 17.065 JUnit
seconds. [Timing and coverage](development-feedback.md#2026-11-26-m209-float-parser-clean-validation)

### Runtime reconciliation

`python build/m209/replay.py` reproduced the 136-entry M208 runtime
exactly at SHA-256
`ca8ed98531f2141df0ee7d9b6d4d9db573ed1a0918b533e9ec44d7800fd86906`.
The 139-entry M209 successor SHA-256 is
`b3145b8dad93ebfa7bafbc913cebc1aecc394adbe2983b25afa0d485247579c9`.
The successor adds the private parser owner, its private state class
and the binding record. The Float and parseFloat wrapper owners and
the entry index change. The other 133 entries match byte-for-byte,
including the private JVM conversion's dependencies, the String
cursor and the ParseException owner.

The staged replay verified both unchanged Ceylon files against their
pinned upstream Git blobs and reconciled the original native Float.java
forwarding method. The staged compiler rebuilt an independent Ceylon
caller and the 87-line application witness. Ordinary and registered
`java.base` launches passed with full JVM verification. The genuine
predecessor refused both parser calls with located diagnostics and
published no library.

Separate test-only shadow classes exercised the compiled parser's
actual exception table and original message fallback with a JVM
conversion exception, a cause-only message, an absent message, and
Error escaping. A second isolated shadow returned a known Float
reference and counted calls. The actual nullable wrapper skipped
null, invoked the parser once per non-null input, and forwarded the
exact successful reference. The verified runtimes remained unchanged.
The output, disassembly and runtime inventory are under
`build/m209/replay/`.

### Matched batch-baseline comparison

The three matched CLI cases passed. The wrapper took 54.620 seconds,
up 4.914 seconds from M203 and 0.714 from M208. The expanded Float
case took 18.191 seconds, up 3.939 and 0.735 seconds against the same
baselines. The two controls stayed within 0.745 seconds of M203 and
0.022 seconds of M208. No case or wrapper growth threshold was
crossed. Logs, XML and the comparison are in
`build/m209/matched-timing/`.
[Matched timing](development-feedback.md#2026-11-26-m209-matched-timing-comparison)

## 2026-11-26 Independent review round 1

**APPROVED** against `8127fb61762751638bc7b4791b72601ce421b8b6` and
the 822-path manifest at
`9e5271313514b4618ca9c2ac528347a79ddc785adde53c2aa507a6d62467bb84`.
All build and test file paths, byte counts, hashes and five frozen
document hashes matched. The checked parseFloat.ceylon and Float.ceylon
matched the upstream Git blobs byte-for-byte. The before and after
manifests match.

The state lowering binds the eleven original Value declarations and
their Constructor case types separately. It uses their canonical
identity for the nine ordered switch arms, two grouped arms, and five
terminal states. It derives local assignments, character comparisons,
membership, interpolation, return and catch shapes from the checked
syntax. The verified conversion leaf and Throwable message helper are
the M208 owners. The checked Float.parse and nullable wrappers both
delegate to that same private body.

The isolated staged compiler reproduced the 136-entry M208 predecessor
byte-for-byte. The 139-entry successor adds the internal parser and
its state carrier and one binding record. It updates Float.class, the
nullable wrapper owner and the index. The other 133 predecessor
entries match. All 138 index rows match the actual payloads.

Independent live tests exercised 3,105 parser inputs through both
public JVM slots and separately compiled Ceylon methods. The tests
checked exact valid-result bits and invalid-result text, including all
suffixes, Unicode, boundary exponent behavior and null. Verified
ordinary and registered applications checked aliased calls, a
same-spelled local parseFloat, once-only argument evaluation, and
the existing private optional Float bridge for extrema and parsing.
Classfile inspection checked the public Object and nullable Float
descriptors, and the live observer checked actual runtime and source
class origins. The maintained packaged oracle retained 79 prior
observations and added eight parser results. The checked-tree oracle
separately matched 22,643 strings and both return forms.

Two isolated package-peer controls exercised the actual compiled
wrappers and internal body with controlled callees. The wrappers
forwarded the exact result objects, and the nullable wrapper bypassed
the parser on null. The internal parser converted a NumberFormatException,
a RuntimeException with only a cause message, and a bare exception
using the original fallback. The thrown Error escaped with its exact
identity. The controls used separate classpaths with the staged
artifact and did not change the admitted runtime.

The verified M208 predecessor rejected the new parsing call with a
located diagnostic. Checked invalid arguments and private entry-point
references received source errors. Removing the binding marker,
changing it with a matching forged index, or substituting the
predecessor wrapper class failed compilation and registered loading
with exit 2. Fresh output stayed absent and witness stdout stayed
empty. All 12 protected artifact digests matched.

~~~powershell
python build/m209/review-round-1/provenance.py
python build/m209/review-round-1/probe.py
~~~

The fresh canonical wrapper executed all 27 tasks and 688 tests, with
zero failures, errors or skips. Independent JUnit identities matched
M208 and M203. CLI check finished last, followed by compiler staging.
The wrapper took 549.1730724 seconds, up 0.024 seconds from M208.
The Float case took 17.065 seconds, up 0.304, and Byte replay took
29.817 seconds, up 0.339. No case crossed the clean growth threshold.

The independently checked matched wrapper took 54.620 seconds, up
4.914 seconds from M203 and 0.714 from M208. The expanded Float case
took 18.191 seconds, up 3.939 and 0.735 seconds. The Byte replay
and boxed owner controls changed by less than one second against
both baselines. No matched growth threshold was crossed.
[Matched timing](development-feedback.md#2026-11-26-m209-matched-timing-comparison)

## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M209. All 822 working and staged inputs match the reviewed manifest at
SHA-256
`9e5271313514b4618ca9c2ac528347a79ddc785adde53c2aa507a6d62467bb84`.
The five reviewed documentation hashes match. The clean offline check
passed 688 fresh tests in 549.1730724 seconds, and the matched command
stayed within the runtime growth thresholds. The checked-tree replay
agreed with both compiled entry points on all 22,643 input strings.

M210 checks and lowers the JVM StringBuilder behavior reached by
formatFloat.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
