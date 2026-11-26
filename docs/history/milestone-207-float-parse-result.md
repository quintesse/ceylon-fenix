# M207 linked Float parse result

## 2026-11-26 Implementation and focused verification

The verified `--float-parse-result` successor adds a binding ledger for
the exact Float|ParseException carrier. The builder verifies the original
checked ParseException constructor projection, the inherited Exception
message slot, runtime Float boxing and recovery, and the nominal
descriptor factory. The runtime reuses the existing compiled classes
and the pinned ParseException.ceylon declaration.
[Contract](../../specs/r4-float-parse-result.md) |
[Provenance](../../IMPORTS.md#m207-float-parse-result-transport)

Source-library signatures carry the exact union through Object. The
compiler boxes a Float with the runtime Float owner when it enters the
union. Checked narrowing tests the actual Float or ParseException class
and recovers the scalar or message through the verified method.
Forwarding the union preserves either reference. Exact ParseException
signatures can use the verified class, and the nominal descriptor
resolves that class. Reified heterogeneous union descriptors and the
parsing algorithm remain separate.

The maintained Float CLI case compiles the new producer and reader
separately in the existing source libraries. It checks the actual
classfile descriptors, constructor call, type tests and recovery
calls. A separately compiled Java observer under the ordinary and
registered loaders verifies the two source-library origins, defining
runtime owners, negative zero, Unicode message, nominal descriptor,
true subtype narrowing, and both forwarded identities with a once
evaluated source call. The two packaged application launches preserve
the 59-line prefix and add two union observations. Null and a lookalike
failure are rejected by the checker. A separate, semantically valid
lookalike union is rejected by the source-library carrier check.
The compiler rejects a removed or modified binding and a substituted
ParseException owner. The registered launch rejects the substituted
owner before it prints. Runtime, producer, consumer and app digests
match before and after the refusals.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The focused test passed in 18 wrapper seconds. Its XML is in
`build/m207/focused/`.

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **544.4349275 seconds**, 85.5650725 seconds
under budget. Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin
25.0.4.1+1 and Gradle 9.2.1 used the four-worker configuration. All
27 tasks executed. All 688 tests ran freshly (96 CLI, 421 JVM and
171 typechecker), with zero failures, errors or skips. Test identities
match M206. The 811-path manifests match before and after at SHA-256
`536fa469f1aaeeab837b19fde1a9bc9d182a1e9807c86d3f6c65fd55426e05dd`
on base `75db829c474976be3e58824fa6606b80d38c6fbf`. Logs, timeline
and XML are in `build/m207/completion/`. The expanded Float case
took 15.143 JUnit seconds and the focused run took 15.696.
[Timing and coverage](development-feedback.md#2026-11-26-m207-float-parse-result-clean-validation)

### Runtime reconciliation

The staged compiler reproduced the 133-entry M206 predecessor at SHA-256
`09a360c905f4654cf963b80b8a594f1dad4ed2f25cf43501f371c0efd86697f5`.
The 134-entry successor SHA-256 is
`bc22889f40d53814ed493dc630641388953bf4dff24c052e9b23b03a9e57109f`.
It adds only the float-parse-result binding record and changes only
the entry index. The other 132 entries match exactly. ParseException.class
has SHA-256
`145db76daa579599a6849519d51ae9e96bcd5ad240f16f3c4c8432119a50c033`.
Reading the pinned upstream Git blob independently verified the
unchanged ParseException.ceylon source recorded in `build/m207/upstream.json`.

`python build/m207/replay.py` rebuilt both products with the clean staged
compiler. It compiled the producer and consumer independently and
disassembled their ABI and runtime ParseException. It also compiled the
application and verified the 61-line oracle under ordinary and
registered `java.base` launches with full JVM verification. The
authentic predecessor refused the source-library union signature with
a located diagnostic and exit 1 before publication. The output,
disassembly and artifact inventory are under `build/m207/replay/`.

### Matched batch-baseline comparison

All three cases passed under the same matched staging and focused
command as M203. The wrapper took 52.127 seconds, up 2.421 from M203
and 0.329 from M206. The expanded Float case grew 1.544 and 0.654
seconds against those baselines. No case or wrapper threshold was
crossed. The archived XML, comparison and logs are under
`build/m207/matched-timing/`.
[Matched timing](development-feedback.md#2026-11-26-m207-matched-timing-comparison)

## 2026-11-26 Independent review round 1

**APPROVED** against `75db829c474976be3e58824fa6606b80d38c6fbf` and the
811-path manifest at
`536fa469f1aaeeab837b19fde1a9bc9d182a1e9807c86d3f6c65fd55426e05dd`.
All build and test paths, actual byte counts, their hashes and the five
frozen document hashes matched. The before and after manifests match
byte-for-byte. The checked ParseException.ceylon exactly matches its
upstream Git blob and delegates the String parameter to Exception.

The staged compiler independently reproduced the exact 133-entry M206
runtime and the 134-entry successor. Every predecessor entry except the
index was byte-identical. The successor adds only the binding record
and updates the index. All 133 index rows match actual payloads. The
checked source projection still emits the same ParseException subclass
with the String constructor. It inherits the message method from the
verified Exception containing the existing string bridge.

An independent writer and reader were compiled as separate source
libraries against the staged successor. Classfile inspection showed
Object descriptors for union inputs and results, direct Float and
ParseException construction and casts and recovery on those runtime
classes. The Java observer exercised complements of both checked guards,
negative zero, the Unicode message, Java subtype admission, exact
nominal identity and separately defined owner origins. Direct and nested
union forwarding preserved the references of both arms, including through
an interface call evaluated once. A nested producer receiving a nonempty
stream forwarded the exact Float box returned by the original checked
Float.max implementation.

The standalone application reproduced both narrowed results, including
a supplementary musical symbol and emoji, under ordinary and registered
loading with `--limit-modules java.base -Xverify:all`. The maintained
packaged launches retained 59 prior observations and added the two
expected results. A direct Boolean.parse failure message and Float.max
control executed identically with the authentic predecessor and
successor. The predecessor refused the new source-library union.

Null and a foreign lookalike failed during semantic checking, and a
well-typed unrelated union failed source-library carrier admission.
Removing the result binding record, changing it with a matching
forged index, or substituting an unrelated runtime exception class
failed both compilation and registered launch with exit 2. Fresh
output remained absent, no witness stdout ran, and all 12 protected
artifact digests matched.

~~~powershell
python build/m207/review-round-1/provenance.py
python build/m207/review-round-1/probe.py
~~~

The fresh clean invocation executed all 27 tasks. Its 688 test
identities match M206 and M203, with zero failures, errors or skips.
CLI check finished last, followed by compiler staging. The wrapper
took 544.4349275 seconds, up 3.762 seconds (0.70%) from M206. The Float
case took 15.143 seconds, up 0.572, and Byte replay took 28.626 seconds,
down 0.251. No individual case or wrapper crossed the clean growth
thresholds.

The matched wrapper took 52.127 seconds, up 2.421 from M203 and
0.329 from M206. Independent XML checks confirm the expanded Float
case changed by +1.544 and +0.654 seconds, Byte replay changed by
+0.746 and −0.365 seconds, and the boxed Float control changed by
+0.005 and +0.010 seconds against those baselines. The matched
comparison requires no runtime growth fix.
[Matched timing](development-feedback.md#2026-11-26-m207-matched-timing-comparison)


## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M207. The working and staged inputs match all 811 paths in the reviewed
manifest at SHA-256
`536fa469f1aaeeab837b19fde1a9bc9d182a1e9807c86d3f6c65fd55426e05dd`.
The matching clean offline check passed 688 fresh tests in 544.4349275
seconds, and the matched focused run passed within the growth thresholds.
Both verified application launches retained the 59-line prefix and added
the two result observations.

M207 is closed within the approved exact result transport scope. M208
selects the checked parser prerequisites and the JVM numeric leaf.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
