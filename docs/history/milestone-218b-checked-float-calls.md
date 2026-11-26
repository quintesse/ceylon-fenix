# M218b checked Float calls and Object equality

[Checkpoint contract](../../specs/r4-checked-float-calls.md)

## 2026-11-26 Implementation

M218b starts from `10b0771328a91f2e70a2d77ef8b63a8a26e90065`.
The prior checked source audit reproduced named constructor, instance and
pair call failures, nested static import failures and exact Float.equals
rejecting valid nonnumeric arguments.

The direct-call paths now use checked argument bindings and reuse the
formatter's evaluation and argument arrangement. An instance receiver
is evaluated before specified named arguments. The Float static matcher
requires the original declaration and owner, including for explicitly
imported aliases. The current carrier and runtime checks still apply to
each selected operation. The complete-owner runtime admission gates the
new source forms.

The checked Object carrier preserves source references and uses the verified
runtime's scalar boxes. Float.equals uses the original
`(Ljava/lang/Object;)Z` method. The separately compiled Ceylon consumer
checks exact public Object signatures and invokes the named operations.
The maintained Java observer exercises the two defining loaders, the
opposite mixed equality direction, both signs of the M30 boundary,
argument effects, exception identity and cutoff. The integrated Ceylon
witness retains its 173-line prefix before the new 24 observations.

The complete Float JVM native source and Ceylon declarations are unchanged.
M218 still has source class-alias declarations, general callable values and defaulted arities, application-local
Float producers, generic reified Absent forwarding and the remaining
source-form audit. The independent M219 witness replay remains open.

## 2026-11-26 First frozen clean and worker scheduling investigation

The canonical clean offline wrapper exited 0 with 688 fresh passing tests
in **678.5644219 seconds**. The 868 build, source and fixture inputs retained
SHA-256 `d206937e7c76e4b7c910631d4169c306f3aa2776765b8b7abaed8e0176b36fac`.
The wrapper exceeded the limit by 48.564 seconds, so this run remains
over-budget evidence. Its original log, XML and input manifests are in
`build/m218b/completion/`.

The comparable M218a wrapper was 558.0359583 seconds. The first CLI test XML
timestamp moved from +16.950 to +130.284 seconds. This +113.334-second
start delay accounts for about 94% of the +120.529-second wrapper increase.
At sampled seconds +20 through +120, the first M218b invocation ran the
typechecker and three JVM forks. The M218a invocation ran the typechecker,
two JVM forks and the CLI. The first M218b CLI test started 0.811 seconds
after the final typechecker test, consistent with the fourth worker becoming
available at that point. These findings come from the executed test
timestamps, which expose worker start timing separately from Gradle's
task-name announcements.

CLI's 96 cases summed to 548.025 seconds from 540.860 seconds in M218a.
Float grew 3.348 seconds while Byte and boxed Float fell 2.284 and
0.329 seconds. No common individual case crossed both case thresholds.
The 421 JVM cases summed to 840.564 seconds from 772.340, while the
171 typechecker cases summed to 112.668 from 110.458. Those sums measure
overlapping work. Late sampling found one remaining Gradle test worker
and ongoing child processes.
[Development feedback](development-feedback.md#2026-11-26-m218b-first-frozen-clean-worker-overlap)


## 2026-11-26 Independent review round 1

**CHANGES REQUIRED**

- **P2. An initialized immutable Object local blocks the approved source-library transport.** The freshly staged compiler rejected `shared Object forward(Object input) { Object held = input; return held; }` in a separate library with exit 1 and no JAR. The diagnostic points at the immutable declaration and lists the earlier admitted local carriers. The same library signature forwards directly when the local is removed, and explicit local Object storage worked in the application. Extend the verified complete-owner source-library admission to the checked immutable initialized Object carrier and keep the maintained forwarding witness through that local. The standalone reproducer is `build/m218b/review-round-1/source/consumer/LocalObjectBoundary.ceylon`.
- **Clean validation remains open.** The matching 868-path canonical run executed all 688 tests without failure in 678.5644219 seconds. It exceeds the 630-second budget by 48.564 seconds and M218a by 120.528 seconds. The independently read XML shows that the first CLI case started at +130.284 seconds versus +16.950 for M218a, a delay of 113.333 seconds. CLI JUnit duration only grew from 540.860 to 548.025 seconds, of which 3.348 seconds was the expanded Float case. The unchanged Byte and boxed cases took 2.284 and 0.329 seconds less. The JVM and untouched typechecker sums grew by 68.224 and 2.210 seconds across overlapping forks. No single clean case crossed both case thresholds. The workflow still needs a compliant clean run with measured worker overlap and the matched Float phase comparison.

The reviewer verified the 868 before/after paths at SHA-256 `d206937e7c76e4b7c910631d4169c306f3aa2776765b8b7abaed8e0176b36fac`, the five documentation hashes, the original Float source bytes and all 688 suite identities. A separate source caller matched its checked parameter bindings and genuine native descriptors. Different NaN payloads independently proved formal (x)/(y) placement while effects ran in written order. The ordinary and registered paths each verified receiver-first evaluation, exact exception identity and cutoff, all six canonical Object boxes, the identity of a separately compiled source Token, formatter defaults and ordered arguments, and both signed M30 boundaries. Exact M218a complete-owner and M217 runtime bytes were reproduced. The genuine predecessor runtime, historical compiler, unknown ambient alias, checked null argument and altered owner ledger all refused the appropriate probes before publication or execution. Scratch evidence is in `build/m218b/review-round-1/`.


## 2026-11-26 Round 2 correction

The original source-library local whitelist rejected the independent
reviewer's exact Object local before lowering. A verified complete-owner
source library now admits an initialized immutable local with checked type
Object. Existing local-variable restrictions still apply. The independent
Ceylon consumer's forwarding method stores the incoming Object in that
local, and its ordinary and registered Java callers check reference identity.
The focused Float replay passed through the exact staged compiler and still
checks scalar boxes, abrupt operand order and the 197-line oracle.

The first staged replay reproduced the complete runtime JAR at SHA-256
`f3346b1eaf72242ea1568e8aabb73846d623726ae2720d7c0cd703d536d1c668`
and the genuine M217 artifact. It preserved old application class bytes
when rebuilding the 173-line scope from the same inputs, all eight original
producer classes, and all 16 original consumer classes. All four paired
previous-runtime refusals and both altered-index refusals passed without
modifying protected files. The original 53-case source audit kept the same
47 successful semantic checks and six semantic refusals. Eleven additional
already valid cases now compile, with the remaining callable, class-alias,
producer and reified forwarding work retained. Those reports are in
`build/m218b/replay/` and `build/m218b/source-audit/`.

The fix changes one compiler admission file and the independent Ceylon
consumer fixture. The new 868-path freeze is
`d7d1836f4e47805c619ffe0201242e0570683f9b737bf728066d916a441bf0f5`.
The before manifest, document hashes and focused XML are in
`build/m218b/round-2/`.


## 2026-11-26 Round 2 matched timing and phase controls

The first matched three-case run on the round-2 freeze measured Float at
22.161 seconds, up 1.161 from M218a and 7.909 from M203. The cumulative
increase triggers the case growth review. Byte measured 27.838 seconds
against 28.088 in M218a, and the boxed Float owner measured 8.785 against
8.847. The identical focused command, complete XML and frozen input
identity are in `build/m218b/matched-timing/`.

Warmed isolated comparisons ran the old and new staged compilers with
identical M218a consumer/application inputs and the same full runtime
JAR. They also compiled the actual expanded inputs on the new compiler
and a no-runtime control with 300 nested source-call operands on both.
Each reported median uses ten warmed samples from two input-order blocks.

| Compile phase | M218a same inputs | M218b same inputs | M218b expanded |
| --- | ---: | ---: | ---: |
| Separate public consumer (s) | 1.657529 | 1.674008 | 1.717500 |
| Packaged application source (s) | 1.750097 | 1.723521 | 1.756223 |
| Unchanged no-runtime scalar (s) | 1.309483 | 1.336768 | 1.305709 |

The new actual inputs add about 0.076 seconds across the two expanded
compile phases on the same compiler. The old Float application and scalar
controls still emit identical class bytes. Five paired verified launch
measurements reported median changes of −0.0014 seconds ordinary, −0.0017
registered and +0.0057 observer. Strict isolated observer javac had a
−0.0063-second paired change and recreated every observer class exactly.
The staged digests and raw reports are in `build/m218b/phase/`.


## 2026-11-26 Round 2 clean and broader host slowdown

The corrected 868-path candidate completed the canonical wrapper with
688 fresh passing tests in **648.7389483 seconds**, 18.739 seconds over
the limit. All 27 tasks ran and the input and document hashes verified.
The original and corrected attempts are archived separately. The actual
CLI JUnit start was +18.684 seconds. Runtime process sampling also saw
the CLI worker with the typechecker and two JVM workers at the beginning.
Their XML overlaps match M218a at every sampled second in +20 through
+120. The first attempt's worker allocation gap did not recur.

The second CLI duration was 629.775 seconds, up 88.915, with 92 of 96
cases slower than M218a. The Expanded Float test grew 3.420 seconds
and the unchanged Byte test grew 9.283 seconds. The summed JVM and
untouched typechecker case times grew 153.424 and 9.860 seconds.
The warm old/new compiler comparators measured nearly flat with identical
inputs. After the wrapper the coordinator observed 88% processor load
and one Chrome process consumed 22.92 CPU seconds during a roughly
2.5-second sample. This was an observed nonbuild load after the run.
The second run remains over-budget evidence while the host conditions
are investigated. Reports are in `build/m218b/round-2/` and
`build/m218b/worker-overlap.json`.


## 2026-11-26 Independent review round 2

**CHANGES REQUIRED**

The Object-local finding is resolved. The fix admits the exact checked Object type when the complete-owner runtime is verified and the local has an eager initializer and is immutable. Only the validator and its maintained consumer fixture changed among the 868 frozen paths. The reviewer verified before and after manifest SHA-256 `d7d1836f4e47805c619ffe0201242e0570683f9b737bf728066d916a441bf0f5`, the five frozen documents and all 688 unchanged test identities. The freshly staged compiler published the exact previous complete-owner runtime JAR. It compiled the unchanged round-1 reproducer and an independent scalar initializer into an Object local. Strict javac and verified ordinary and registered execution confirmed source-reference identity, canonical Float and Integer boxes, signed zero and the M30 equality boundary. The round-1 compiler and genuine M217 runtime refused the reproducer. Mutable and lazy Object locals still received the bounded source-library diagnostic and produced no JAR. Scratch commands and results are in `build/m218b/review-round-2/`.

**The remaining finding is mandatory completion timing.** The corrected frozen candidate passed all 688 fresh tests with exit 0 in 648.7389483 seconds, 18.739 seconds over the limit and 90.703 above M218a. Independent XML timestamps put the first CLI test at +18.684 seconds. At +20, +30, +45, +60, +90 and +120 seconds, the corrected run and M218a each had one active CLI, two JVM and one typechecker suite interval. The round-1 CLI admission delay is resolved. CLI case time still increased by 88.915 seconds and 92 of 96 CLI cases slowed. Three existing controls crossed the case threshold. Additive defaults increased 7.951 seconds, iterator transport 5.629 and Byte replay 9.283. The JVM and untouched typechecker sums increased 153.424 and 9.860 seconds across their overlapping tests. The verified comparison of earlier inputs on both compilers stays near flat and emits identical application and scalar class bytes. The expanded consumer and application compiler phases add approximately 0.076 seconds, and paired ordinary and registered launches and observer javac stayed essentially flat.

The exact matched Float case took 22.161 seconds, up 1.161 over M218a and 7.909 over M203, with both matched peers slightly faster than M218a. That finding remains open pending the same-frozen matched repeat in comparable host conditions. Three post-run samples found a sustained Chrome workload while zero Gradle workers were active. It consumed approximately 56–58 CPU seconds per five-second sample. These measurements document subsequent host contention and the archived broad test drift. When measured host load recovers, rerun the exact matched command and the unchanged canonical completion command on this freeze, then reconcile both growth findings against the completed reports. [Worker and host evidence](#2026-11-26-round-2-clean-and-broader-host-slowdown)



## 2026-11-26 Host recovery and frozen matched repeat

Six sampled windows across 11:20 and 11:23 showed no Gradle or compiler
probe workers. Windows reported 60–85% total processor load while the
Chrome GPU process used 51.531–58.094 core-seconds in each roughly
five-second sample. The 11:25 samples still showed the same competing
process. At 11:29 three more windows showed 2%, 3% and 9% total load,
no compiler workers and no competing Chrome process. The most active
process consumed at most 0.47 core-seconds in a five-second window.
The repeated host reports are under `build/m218b/*-host-samples.json`.

The identical three-case command then passed again on the same
`d7d1836f4e47805c619ffe0201242e0570683f9b737bf728066d916a441bf0f5`
freeze.

| Matched case (s) | M203 | M218a | M218b first | M218b quiet repeat |
| --- | ---: | ---: | ---: | ---: |
| Float transported through independent libraries | 14.252 | 21.000 | 22.161 | 21.184 |
| Byte transported through independent libraries | 25.624 | 28.088 | 27.838 | 26.315 |
| Boxed Float with verified owner | 8.264 | 8.847 | 8.785 | 8.592 |

Float varied 0.977 seconds across the same frozen inputs, and Byte and
boxed Float moved 1.523 and 0.193 seconds in the same direction. The
quiet comparison adds 0.184 seconds to M218a. The measured additional
consumer and witness compilation accounts for about 0.076 seconds.
Remaining local variation is small relative to the repeated matched
spread, with flat classfile and launcher controls. The cumulative
6.932-second difference from M203 includes 6.748 seconds previously
reviewed for independent Float publication, validation and runtime
coverage through M218a. The new test keeps those phases and uses the
existing positive and negative processes. The quiet matched reports
are in `build/m218b/matched-repeat/`.


## 2026-11-26 Quiet-host canonical run and worker admission

The user asked to try again after the competing load cleared. The exact
canonical clean wrapper used the same 868 frozen inputs from round 2.
All 27 tasks executed, all 688 tests passed, and the wrapper exited 0
in **661.9231773 seconds**. It exceeded the budget by 31.923 seconds.
The five reviewed document hashes and before and after input manifests
still match. The reports are in `build/m218b/quiet-completion/`.

The CLI actually ran for 535.461 seconds, 5.399 seconds less than
M218a. The unchanged typechecker sum was 109.103 versus 110.458,
and JVM case work was 793.262 versus 772.340. No significant nonbuild
load appeared in the late live snapshot. CLI JUnit started at
+126.239 seconds versus +16.950 in M218a. A live +58-second sample
showed typechecker and three JVM workers, and CLI started 0.767
seconds after the last typechecker test. The 109.289-second admission
delay accounts for the +103.887-second wrapper difference with a
faster actual CLI duration. This reproduces the first invocation's
worker allocation independently of its host workload. The restored
round-2 admission and the quiet round-3 execution each address a
different measured delay.


## 2026-11-26 Independent review round 3

**CHANGES REQUIRED**

The Object-local behavior remains verified. All 868 frozen paths and five document hashes match round 2 at SHA-256 `d7d1836f4e47805c619ffe0201242e0570683f9b737bf728066d916a441bf0f5`. The five freshly staged compiler JARs also match the independent round-2 probe byte-for-byte. Both archived verified launch routes preserve all 197 lines, including the exact 173-line M218a prefix.

The matched Float growth finding is resolved. Three five-second preflight samples had zero Gradle workers and 2–9% processor load after the earlier sustained external Chrome activity ceased. The same frozen matched test improved from 22.161 to 21.184 seconds. Unchanged Byte replay and boxed Float also improved by 1.523 and 0.193 seconds. The quiet Float sample adds 0.184 seconds over M218a, with approximately 0.076 seconds measured across the expanded consumer and application compile phases. The local remainder is within the unchanged controls and same-input variation. The 6.932-second cumulative difference from M203 includes the prior 6.748 seconds already accepted for the preserved Float scope. [Matched evidence](#2026-11-26-host-recovery-and-frozen-matched-repeat)

**Mandatory clean completion remains open because the CLI admission delay recurred on a quiet host.** The exact canonical command exited 0 after all 688 fresh tests passed in 661.9231773 seconds, 31.923 over budget. The first CLI test started at +126.239 seconds, 0.767 seconds after the final typechecker test and 109.289 seconds later than in M218a. Across the six early sample times from +20 through +120 seconds, the XML shows three concurrent JVM suite intervals and one typechecker interval, with no CLI suite active. The quiet CLI case sum was 535.461 seconds, down 5.399 from M218a, and none of the round-2 individual case flags recurred. The admission delay explains the 103.887-second wrapper increase after accounting for the shorter CLI duration. Establish a reliable early CLI admission in the combined four-worker run, preserve every test and keep independent test JVM isolation. Then validate the corrected build inputs with the prescribed fresh clean wrapper and recorded suite overlap. [Clean evidence](#2026-11-26-quiet-host-canonical-run-and-worker-admission)



## 2026-11-26 Round 4 test build ordering

An ignored init script first exercised the proposed ordering on the
clean graph. Joint task discovery placed CLI preparation before JVM
test compilation. Standalone JVM discovery selected no CLI tasks.
A real filtered diagnostic kept four global workers and all per-task fork
limits. It passed 38 tests in 69.624 seconds. The CLI worker started at
+18.379 seconds while the typechecker was active. Two JVM workers followed
at +19.880 and +19.891 seconds, and the third started after the checker
at +27.029. The task graphs and live samples are in
`build/m218b/admission-*.log` and `build/m218b/admission-workers.json`.

The approved build correction adds those ordering edges to JVM test
compilation. Its source and test binaries still come from the same
reviewed inputs. The observed startup opportunity is a property of
the clean graph and the measured worker admission. Gradle still
controls worker assignment.


## 2026-11-26 Round 4 canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The exact canonical wrapper exited 0 in **552.6576025 seconds**, 77.342
seconds below the budget and 5.378 seconds faster than M218a. All 27
tasks executed, and all 688 test identities matched M218a with zero
failures, errors or skips. The CLI check and compiler staging finished
last. The host was Windows 11 Pro build 26200, Ryzen 9 5950X and Temurin
25.0.4.1+1, with Gradle 9.2.1 and four workers.

The 868 source, build and fixture paths retained SHA-256
`1a1ee46cc7d03198bab7f05b907e210d6d713684214f172b6a61f49ba06d8a25`.
The sole change from the round-2 and quiet freezes was the JVM test
compile ordering. All five reviewed documents still match their
round-4 hashes. All five staged JARs match the actual round-2 reviewed
archives byte-for-byte. Joint, standalone JVM and standalone CLI
task discovery verified the directed scope of the new ordering.

Live startup admitted the checker at +12.877 seconds, CLI at +15.875
and two JVM forks at +17.512 and +17.524. The actual CLI JUnit start was
+16.802 seconds compared with +126.239 in the preceding quiet clean,
restoring 109.437 seconds of overlap. Actual CLI case work was
535.639 seconds compared with 535.461 before the ordering change.
The wrapper recovered 109.266 seconds. Test time in the accepted Float
case increased 0.023 seconds against M218a while Byte decreased 0.413.
No common case crossed both clean timing thresholds. The earlier
quiet matched comparison covers the unchanged CLI-only task graph.
Its repeated controls explain the local variation and measured cost
of the extra source and bytecode coverage.

The complete reports are in `build/m218b/round-4/`. The earlier
over-budget attempts and both matched comparisons are retained.
[Development feedback](development-feedback.md#2026-11-26-m218b-round-4-clean-validation)


## 2026-11-26 Independent review round 4

**APPROVED**

The final 868 reviewed inputs match before and after at SHA-256 `1a1ee46cc7d03198bab7f05b907e210d6d713684214f172b6a61f49ba06d8a25`. The sole build, source or fixture delta from the previously reviewed candidate is `jvm/build.gradle`. The order-only edge makes CLI staging and CLI test classes precede JVM test compilation when those tasks are already selected. The joint and standalone graph diagnostics verify this distinction. The four-worker cap, JVM fork limit and sequential JUnit execution remain as configured. Fresh report identities confirm full discovery and execution of the same 96 CLI, 421 JVM and 171 typechecker tests.

The canonical clean wrapper exited 0 in 552.6576025 seconds with all 688 passing and no failures, errors or skips. The actual first CLI test started at +16.802 seconds, 109.437 seconds earlier than the quiet pre-order run. CLI case sums were 535.639 and 535.461 seconds respectively. From +20 to +120 across all six sampled times, the new run had one CLI interval, two JVM intervals and one typechecker interval. The third JVM interval became active after the checker. A live worker sample independently shows CLI creation at +15.875 seconds, before the JVM workers at +17.512 and +17.524. The wrapper improved 109.266 seconds from the quiet pre-order run and 5.378 from M218a, finishing 77.342 seconds under the budget. The clean Float case took 20.459 seconds, up 0.023 from M218a. No clean-comparison timing threshold was crossed.

The five freshly staged compiler JARs match the artifacts exercised in the independent Object-local probes. The runtime remains byte-identical and the two verified launch reports retain all 197 observations, including the M218a prefix. The unchanged CLI-only matched task graph excludes JVM test compilation, so the previously reviewed 21.184-second quiet Float comparison and measured compiler-phase attribution still apply. This closes the worker admission and completion timing finding. The remaining M218 source checkpoints and M219 replay stay open. Independent verification is in `build/m218b/review-round-4/`.



## 2026-11-26 Closure

M218b closed locally after independent round 4 approved the 868 frozen
inputs at SHA-256
`1a1ee46cc7d03198bab7f05b907e210d6d713684214f172b6a61f49ba06d8a25`
and the five reviewed documents. Working and staged verification matched
the reviewed inputs. The 25 authorized paths include the directed test
build ordering and the closure records.

The fresh clean offline wrapper passed 688 tests in 552.6576025 seconds
and the timing investigation is closed. The separate application and
source-library paths exercise checked named and imported Float calls and
reference-preserving Object transport through the verified complete
owner. The complete M218 source audit and M219 replay remain open.
[Independent review](#2026-11-26-independent-review-round-4)
