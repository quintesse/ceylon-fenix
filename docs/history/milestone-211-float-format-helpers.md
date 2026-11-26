# M211 Float formatter prerequisites

## 2026-11-26 Implementation and focused verification

The `--float-format-helpers` successor checks the complete pinned JVM
`formatFloat.ceylon` unit. The trusted resolver measures the exact public
static `java.lang.Math.log10(D)D` in `java.base` and its empty declared
throws list. The selected native body forwards the original Float parameter
through that checked binding. The linked private helpers use the checked
`exponent`, `scaleByPowerOfTen`, `halfEven` and `twoFiftyTwo` declarations.
Lowering preserves the mutable local parameter value, once-only `let`,
capture-free `doScale` calls and the original generic extrema specialized
for the exact Integer operands. The public formatter and its argument
forwarding are scheduled for M212.
[Contract](../../specs/r4-float-format-helpers.md) |
[Provenance](../../IMPORTS.md#m211-checked-float-formatter-prerequisites)

The original native `String.repeat` and `getReversed` bodies use the
existing String carrier. The checked Character Span factory, initializer,
direction, step and iterator select the linked Character protocol and
canonical `Finished` object. Construction preserves the eager recursive
test, its short circuit and the Character boundary exception. Both standalone
and independently compiled Ceylon consumers exercise the new String
members and offer an exact Character range to `StringBuilder.containsAny`.

The maintained CLI case preserves the 100-line witness prefix and adds
13 observations under ordinary and registered launches. It inspects
linked JVM calls and invokes the actual runtime owners under both loader
routes. Controls include negative zero, infinities, a raw NaN payload,
subnormal and maximum finite scaling, supplementary text, String repeat
identity and failure, ordered Character traversal and boundary overflow.
Substituting the formatter helper class into the successor causes separate
compiler and registered-launch refusals before publishing output. The
existing bootstrap case checks the Math leaf and rejects the wrong
descriptor and a fabricated declared exception contract.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
.\gradlew.bat :typechecker:test --tests '*BootstrapTest.rejectsMissingOrMismatchedJvmBodiesAndPlatformMembersWithSourceLocations' --offline --console=plain --max-workers=4
~~~

The focused wrappers passed in 22 and 4 seconds before the final archive
change. The optimized CLI case then passed against the frozen inputs
with the two matched controls. The reports, logs and comparisons are in
`build/m211/focused/` and `build/m211/matched-timing/`.

The investigator archive `build/r4-post203-plan/m211-format-probe.zip`
has SHA-256
`c7b85db1f3c2376127920fb621029fb954c431b4fddfaaea3a8b3695020adde9`.
The reproduction checked the missing and genuine Math binding, ran
the original String and Character controls and exercised 10,020 raw
rounding comparisons. It reported minimum subnormal exponent −324,
power +338 and normalized integer 494065645841247, and maximum finite
exponent 308, power −294 and normalized integer 179769313486232. A
second run sent those controls through the actual generated JVM helpers.
Its output is in `build/m211/oracle-runtime.log`.

### Measured refusal archive setup

The maintained Float case spent 19.163 seconds before optimizing setup.
A six-trial scratch comparison rewrote the 19 M210 refusal archives from
the actual runtime. The existing writer took 0.637–0.682 seconds per
batch. An ordered snapshot of entry bytes with buffered, uncompressed
ZIP writing took 0.022–0.029 seconds. Each trial checked the same ordered
names and payload bytes in all 19 archives. The final fixture uses one
snapshot to construct each of the 20 distinct malformed artifacts. The
individual compiler and registered-launch assertions and protected output
digests still run. Measurements are in `build/m211/zip-growth-buffered.log`.

The matched Float case passed in 18.355 seconds after the change, down
0.835 seconds from M210 and up 4.103 seconds from the matched M203 case.
The expanded case is 28.8 percent slower than the M203 case and stays
0.897 seconds below the absolute case threshold. The wrapper
took 54.241 seconds, down 1.411 from M210 and up 4.535 from M203. Byte
and boxed Float controls changed by no more than 0.461 seconds against
the two baselines. [Matched timing](development-feedback.md#2026-11-26-m211-matched-timing-comparison)

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **542.7249885 seconds**, 87.2750115 seconds
under budget. All 27 tasks executed and 688 tests ran freshly (96 CLI,
421 JVM and 171 typechecker), with zero failures, errors or skips.
Test identities match M210. Windows 11 Pro build 26200, Ryzen 9 5950X,
Temurin 25.0.4.1+1 and Gradle 9.2.1 used four workers. The before and
after 837-path inputs and five documentation hashes match at input
manifest SHA-256
`8db4d2e437e284b870ab0e9ba91e2fdde891843cc6dad7512554dafa37ba0c0b`
on base `ee318f8f640abb5f7cf77869389f8d4ab94ffb6f`. Logs, test XML,
task timings and documentation hashes are in `build/m211/completion/`.

The clean wrapper decreased 7.595 seconds from M210 and the expanded
Float case decreased 0.609 seconds to 18.161. The clean timing audit
found zero growth flags against the preceding comparable run. The M203
incremental wrapper stays separate. The matched comparison above uses
the same three-case command and equivalent staging at all three points.
[Timing and coverage](development-feedback.md#2026-11-26-m211-float-format-helpers-clean-validation)

### Staged runtime reconciliation

`python build/m211/replay.py` rebuilt the 142-entry M210 runtime
exactly at SHA-256
`38107062851b976055f5f6263e48b916c3925533de43a3ef0b29edcd0b5e48c1`.
The 146-entry M211 successor SHA-256 is
`95a3bd07bc42a5a7431c4a8cfed825566e8d1f356f2f53ed5380a0fca7c83888`.
It adds `formatFloat_`, `CharacterSpan`, its cursor and the binding
ledger. The entry index and `String.class` change. The remaining 140
entries match byte-for-byte.

The replay compared six checked Ceylon files and the selected native
String source to their pinned Git blobs, then ran whole-unit JVM checking.
It compiled the independent Ceylon consumer, recorded disassembly and
ran both 113-line application launches with `java.base` and full JVM
verification. The actual successor produced all 10,020 expected rounding
results and the normalization endpoints. The genuine M210 runtime
refused the Character Span executable route with a located diagnostic
before publication. The runtime inventory, disassembly, upstream
hashes, witness output and refusal are in `build/m211/replay/`.

## 2026-11-26 Independent review round 1

**APPROVED**

Reviewed the complete diff on
`ee318f8f640abb5f7cf77869389f8d4ab94ffb6f`. The 837 candidate
inputs match the canonical and matched-run manifests, and all five
reviewed document hashes match. The formatter, Span, Range, Character,
smallest and largest Ceylon units and the native String source match
their pinned upstream Git blobs.

The Java leaf has the measured static java.base Math.log10(D)D
descriptor and empty declared throws list. The checked private native
body resolves that exact declaration and forwards its actual
parameter. Ordinary Ceylon source still receives a located diagnostic
on importing Math. The projection emits a distinct checked local
binding for each let, lowers doScale as a capture-free private method,
preserves the changing local power and executes the original generic
Integer extrema bodies with concrete long parameters. The eager
constant is exactly 2^52, a pure, representable Integer-to-Float
conversion on the admitted owners.

The staged compiler reproduced the 146-entry successor at SHA-256
`95a3bd07bc42a5a7431c4a8cfed825566e8d1f356f2f53ed5380a0fca7c83888`
and the byte-identical 142-entry M210 predecessor. All 140 shared
payloads and 145 successor index rows matched. Separate Ceylon
callers and JVM disassembly verified the String, CharacterSpan,
cursor and membership descriptors and the actual runtime code
origins. The private owner ran 16,384 deterministic raw arithmetic
inputs, 175 scaling steps and exact zero, ties, exponent and NaN
payload controls. The source-library test ran 60 text combinations
and five independently observed range traces. It checked both
directions, canonical Finished, unpaired surrogates, the original
String repeat overflow, and the Character upper boundary in the
eager recursive test.

The independent 11-line oracle matched ordinary and registered
launches. Receiver, count and endpoint effects appeared once in
order. Supplementary traversal and both outcomes of range
membership through the builder remained observable. The successor
retains the selected Character range construction, cursor and
membership paths. The remaining range operations and the public
formatter are outside this projection.

The genuine M210 predecessor retained its builder and parser behavior
in both launch modes and causally refused the new range. A missing
binding marker and a reindexed substituted helper class failed
compilation and registered launch with exit 2, empty stdout and
absent fresh output. The protected runtime, source library and
application digests matched across all eleven artifacts.

Compared both actual refusal archive writers on all twenty M211
mutations. Entry names, entry order and uncompressed contents
matched every time. The maintained test retains all nineteen earlier
compiler refusals and four registered refusals, adds the helper
owner in each route, and still checks the protected output digests.

~~~powershell
python build/m211/review-round-1/provenance.py
python build/m211/review-round-1/probe.py
~~~

The canonical wrapper executed all 27 tasks and 688 fresh tests
with no failure, error or skip. JUnit identities match M210. CLI
check finished last, followed by compiler staging. The wrapper took
542.725 seconds, down 7.595 from M210. Float and Byte replay took
18.161 and 28.746 seconds, down 0.609 and 0.341. No clean growth
threshold was crossed.

Matched Float time fell from 19.163 to 18.355 seconds with the
archive setup change. It was down 0.835 from M210 and up 4.103 from
M203. The 54.241-second wrapper fell 1.411 seconds from M210 and
rose 4.535 from M203. Byte replay and boxed owner controls were
within 0.461 seconds of both accepted samples. No matched growth
threshold was crossed.
[Matched timing](development-feedback.md#2026-11-26-m211-matched-timing-comparison)

## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M211. All 837 working and staged inputs match the reviewed manifest at
SHA-256
`8db4d2e437e284b870ab0e9ba91e2fdde891843cc6dad7512554dafa37ba0c0b`.
The five reviewed documentation hashes match. The clean offline check
passed 688 fresh tests in 542.7249885 seconds. The matched Float case
took 18.355 seconds, down 0.835 seconds from M210 and 4.103 seconds
above M203. Both packaged launches preserved the 100-line prefix and
added thirteen formatter prerequisite observations.

M212 compiles the original public formatter and its Float.format caller.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
