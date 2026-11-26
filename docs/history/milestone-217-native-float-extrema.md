# M217 native Float stream extrema

## 2026-11-26 Implementation and focused verification

The verified `--float-native-extrema` product publishes the original
Float.min and Float.max Array, List and Iterator paths. All paths
consume their inputs through exhaustion or a propagated failure. The
only native source change replaces `Math.max` with `Math.min` in the
iterator minimum at upstream Float.java line 211. The original
Float.ceylon stays byte-identical. The source discrepancy and the
approved follow-up are recorded in the plan.
[Contract](../../specs/r4-native-float-extrema.md) |
[Provenance](../../IMPORTS.md#m217-native-float-stream-extrema) |
[Post-R6 follow-up](../../PLAN.md#post-r6-follow-up)

The independently compiled Ceylon caller binds exact Float Array,
List and Iterable arguments to the same verified Float owner and
`(TypeDescriptor,Iterable)Object` descriptor. It statically distinguishes
Null and Nothing. A raw native empty result remains null for either
descriptor. The linked Nothing call validates the result before unboxing
and throws the original Ceylon AssertionError for a falsely nonempty
input. No extra iterator pull is needed for the assertion.

The maintained application adds six lines to the 167-line witness.
The Java observer tests binary32 and binary64 Array storage, indexed
List and ordinary Iterator on empty and singleton inputs, both finite
orders, both zero orders, infinities and the two NaN orders. It verifies
signed zeros, exact binary64 NaN bits, boxed results, one List size read,
increasing indexes, one acquired plain cursor through canonical Finished,
and the same exception identity after NaN or decisive infinity. The
classfile check distinguishes the first `Iterable.getFromFirst(0)`
from the subsequent `List.getFromFirst` site. The maintained absence,
alias and effect witnesses still run. Registered admission checks
the new native extrema ledger alongside the earlier guards.

All three preliminary matched cases passed. The Float case took
19.851 seconds, down 0.169 from M216 and up 5.599 from M203. The
matched wrapper took 56.105 seconds. The batch-start case threshold
still requires investigation.

### Isolated runtime and compatibility replay

`python build/m217/replay.py` rebuilt all three products from the
staged compiler with an empty user home. The M206 checked control
matches its original SHA-256
`09a360c905f4654cf963b80b8a594f1dad4ed2f25cf43501f371c0efd86697f5`.
M216 matches
`66499ad7941131aa9a1f4e6bad78300afff277d53017a645ee2ec2cf098e7f9c`.
The successor has 159 entries at
`2262ccd9dfe3bfcb74dc13a82b9f7edd3eb606f40a6a8821f37f3d4eb68c3d16`
and 154 M216 entries match byte-for-byte. The new native ledger
replaces the checked extrema ledger. The three artifact ledgers
and Float.class change. The other Float methods' disassembly matches
after normalizing constant-pool indexes and `jdeps` reports zero
missing dependencies.

The uncorrected pinned JVM iterator minimum returned 2.0 on
`[2.0, 1.0]`. The new minimum returned 1.0. Direct comparison with
the rebuilt M206 and M216 artifacts observed the checked early cutoff
after either a decisive infinity or NaN. The new implementation reached
and propagated the throwing second pull, and it consumed the later NaN
in a successful stream. Both historical products raised their original
raw Nothing assertion. The new raw call returned null with the same
single Finished pull. The maintained Ceylon caller tests its linked
assertion separately.

The new ordinary and registered packaged runs matched all 173 lines,
while M216 replayed the 167-line prefix and rejected the new typed Array
and List extrema caller. Strict javac independently rebuilt the Java
observer. Both genuine M216 Float.class substitution and native ledger
damage were refused by compilation and registration. The six protected
artifacts retained their digests. Logs and artifacts are in
`build/m217/replay/`.

### Growth reconciliation

The hash-checked matched command passed all three cases. The Float case
took 20.550 seconds, up 0.530 from M216 and 6.298 seconds
(44.2 percent) from M203. The wrapper took 56.604 seconds, down 0.180
from M216. The other cases moved by −0.587 seconds for Byte and
−0.189 seconds for boxed Float. The 0.699-second range between the two
M217 measurements used identical production, build and fixture inputs.
The post-run manifest and staged compiler hashes are archived with the
preliminary report. The 5.768 seconds already present at M216 retain
the prior Float operations, parser and formatter, collection and Array
witnesses, native sum and product, and the independent ledger and
typed carrier refusals.
[M216 growth reconciliation](milestone-216-native-float-aggregates.md#matched-timing-and-growth-reconciliation)

The six separate registered native-extrema ledger refusals took
0.196–0.205 seconds, with median 0.201. This check exercises a fresh JVM
with the altered native-extrema record and independently proves refusal
before witness output. The earlier altered aggregate ledger and the
compiler-side checks remain separate. Three alternating publication
pairs changed between −0.100 and +0.023 seconds, with median −0.068.
Five positive JVM launch pairs had median changes of about +0.002
seconds for ordinary, −0.002 for registered and +0.002 for the observer
while replaying the complete oracles. These controls preserve all
existing launcher and verifier coverage.

Four warmed compilation pairs measured a median library change of
minus 0.045 seconds and a median application increase of 0.046 seconds.
Library differences ranged from minus 0.146 to plus 0.200, and
application differences ranged from plus 0.039 to plus 0.166.
The application comparison includes the new Array and List call
witness and its linked output. The paired phases and matched case
timings measure different levels of work.

The 0.329-second local remainder after the measured required ledger
refusal falls to about 0.283 seconds after the measured application
compile change. It lies within the 0.699-second same-input Float
spread and the 0.587-second absolute Byte movement. The preliminary run also
showed a 0.169-second decrease from M216. The bench separates these
sources of variation from the cost of the new causal check.
Reports are in `build/m217/phase/`, `build/m217/preliminary-matched/`
and `build/m217/matched-timing/`.
[Development feedback](development-feedback.md#2026-11-26-m217-matched-timing-comparison)

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **545.1977317 seconds**, 84.8022683 seconds
under budget. All 27 tasks ran and the 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), without skips. The test
identities match M216. The run used Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and four workers.
The 862 paths retain manifest SHA-256 `2882ff49255a8dd4a938728f00ca98973962f395b7143baf433fda7aa73f1743`,
and the five documentation hashes match. The baseline is
`863f87a64a2fb52da66b145742d75c37d879dff0`. Reports, the test
identity comparison and the timing logs are in `build/m217/completion/`.

The wrapper changed -2.346 seconds from the comparable M216 clean.
The Float case took 19.899 seconds (+0.247), and Byte replay took
29.338 seconds (+0.269). CLI check finished last, followed by
compiler staging. The equivalent batch-start comparison is the
matched run above.
[Development feedback](development-feedback.md#2026-11-26-m217-native-float-extrema-clean-validation)


## 2026-11-26 Independent review round 1

**APPROVED**

The reviewer verified the 862 unchanged input paths at SHA-256 `2882ff49255a8dd4a938728f00ca98973962f395b7143baf433fda7aa73f1743`, five frozen documents and both roadmap decision records. All 688 test identities match M216. The 96 CLI, 421 JVM and 171 typechecker cases passed with no failures, errors or skips. The canonical clean wrapper took 545.1977317 seconds, down 2.346 from M216, with CLI check and compiler staging finishing last. The clean Float case took 19.899 seconds, up 0.247, and no clean-comparison timing threshold was crossed.

The checked Float.ceylon is byte-identical to the upstream blob. The normalized native excerpt differs from the pinned JVM source at the one documented iterator-minimum token. A separately compiled package peer using the uncorrected original returned 9.0 over the same inputs that produced −8.5 under the corrected minimum. Both paths acquired one cursor and pulled through the same Finished. Disassembly verified the binary32 and binary64 Math calls, native first indexed access through Iterable and later accesses through List, and separation of the raw JVM and checked Nothing boundaries. The other 103 normalized, code-bearing Float methods matched M216, including native sum and product.

The independently compiled Ceylon caller and strict Java observer exercised all four native paths, each zero order, empty and singleton inputs, late NaN, and the same indexed or cursor failure after either NaN or decisive infinity. The native path traverses through Finished or the later failure. Authentic M206 and M216 retained the earlier cutoff with the same producer, and raw M217 empty Nothing returned null while the checked M217 caller raised the original Ceylon assertion with exact text after one pull. Both ordinary and registered application routes reproduced the argument effect and signed-zero results. The prior verified runtime refused the new closed Array/List client. Runtime publication reproduced all three exact products. M216 and M217 have 159 entries apiece and 154 unchanged shared payloads. The altered binding and reindexed older Float owner failed both compiler and registered admission before publication or program output. Protected digests matched and `jdeps` reported no missing dependencies. Scratch witnesses and results are in `build/m217/review-round-1/`.

The runtime growth finding is closed. The hash-checked matched Float case took 20.550 seconds, up 6.298 from M203 and 0.530 from M216. The previously reviewed 5.768 seconds retain the parser, formatter, collection, native aggregate and independent admission coverage. The new native-extrema registration refusal costs a median 0.201 seconds across six fresh JVMs and exercises a different admission path from compilation and the earlier aggregate refusal. Alternating publication, positive launches and warmed compilation measured median movements of −0.068 seconds for publication, approximately +0.002 across the three positive JVM launches, −0.045 for the libraries and +0.046 for the application. These phase measurements leave roughly 0.394 seconds of local difference, within both the 0.587-second absolute movement of unchanged Byte replay and the 0.699-second spread of matched Float measurements on the same candidate. The preliminary matched report and staged JAR digests match their recorded inputs. The original Ceylon early-return change remains tracked for after R6. [Timing reconciliation](#matched-timing-and-growth-reconciliation)

## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M217. The 862 working and staged inputs match the reviewed SHA-256
manifest `2882ff49255a8dd4a938728f00ca98973962f395b7143baf433fda7aa73f1743`.
The five reviewed documentation hashes and the approved batch proposal
hash match. The clean offline check passed 688 fresh tests in
545.1977317 seconds. The independent replay confirmed the corrected
minimum operator, the full native traversal, the linked absence
assertion and the exact historical control. The required registered
refusal, compile measurements and control variation close the
[matched growth finding](#growth-reconciliation).

M218 consolidates the Float owner. The original checked Ceylon
discrepancy remains tracked in the [post-R6 follow-up](../../PLAN.md#post-r6-follow-up).
