# M179 suite runtime

[Approved investigation](../../specs/r4-suite-runtime-investigation.md)

## 2026-11-25 M178 baseline and isolation checks

The baseline was commit `e7604c5` on ESPERANZA, Windows 11 Pro
10.0.26200, Ryzen 9 5950X with 32 logical processors, Temurin
25.0.4.1+1-LTS and Gradle 9.2.1. The archived M178 clean wrapper
took 625.597 seconds for 674 tests. The four focused cases use
three distinct linked runtime products and one embedded stream
application. Each runtime builder emits a different JAR with its
own selection and rejection contracts.

The focused runs added elapsed-time capture around the existing
process and direct-command helpers. For each process the probe
records the command, exit status and time through output capture.
The direct-command entry records diagnostics and publication work
in the same measurement. JUnit's remaining case time includes
fixture staging, class/JAR inspection, file hashing and assertions.
Source-launch time includes any Ceylon compile performed by the
command. Seconds are wall time.

| Baseline case | Case | Runtime builder | Source launch | Direct command | Observer javac | Child program | jdeps / jar | Remainder |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Character | 21.109 | 4.158 | 9.525 | 6.124 | 0.583 | 0.462 | 0 / 0 | 0.258 |
| Embedded source streams | 49.467 | 0 | 24.106 | 14.543 | 0 | 6.931 | 1.040 / 0.557 | 2.290 |
| Tuple and emptyOrSingleton | 19.389 | 4.045 | 9.368 | 4.551 | 0.657 | 0.482 | 0 / 0 | 0.286 |
| Empty and Callable | 18.941 | 3.875 | 12.104 | 1.141 | 0.550 | 1.105 | 0 / 0 | 0.166 |

Character, Empty and Tuple each launch their own runtime builder,
producer compile, consumer compile, observer javac and fresh observer
JVM. The shared products also have distinct standalone application
compiles and rejection inputs. The embedded stream case retries one
compile against existing output to verify exit 2 and exact output
preservation. It separately launches four modified compiler archives
to exercise pinned-input failures. Repeated use of the Java launcher
therefore does different work depending on the invocation.

A separate control ran the copied `compile.java` and the same script
compiled once with javac against the same staged classpath. Five
paired `--help` launches had medians of 0.392 seconds in source mode
and 0.084 seconds in class mode. Two pairs compiling the same small
Ceylon application had medians of 2.802 and 2.691 seconds. Compiling the
Java wrapper accounts for only part of the cold process cost.
The test harness uses the existing CLI command directly where the
test is checking emitted products or ordinary diagnostics.

## 2026-11-25 Implementation and focused validation

The shared stream packaging helper invokes `CompileCommand.run` for
its embedded and linked products, with fresh compiler inputs and
separate output directories on both calls. It still invokes the JDK
`jar` tool and runs each class directory and JAR in a fresh JVM.
The standalone linked application compiles in the Character, Empty
and Tuple cases use the same direct command. Those cases still
source-launch the two independent Ceylon library compiles, build the
specific runtime in a child process, run javac against their product
JARs, and run the observer and application processes with their
original runtime classpaths and loader checks.

The embedded stream case moves the selective fixture and two
diagnostic-only calls to the direct command. Cold source launch
remains on its main success, existing-output check and all four
modified compiler distributions. Source launches for independent
distribution and compiler status tests elsewhere in the class also
remain. All original inputs, bytecode and source-map checks,
diagnostics, transaction and defect assertions, and child-process
deadlines for retained subprocesses were preserved.

For the four-case probe, use the following focused command from the
project root. The original experiment archived temporary test-helper
instrumentation and per-invocation outputs outside tracked sources.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksNativeOneElementTupleAcrossIndependentLibraries' --tests '*CompileCommandTest.sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable' --tests '*CompileCommandTest.linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols' --offline --no-build-cache --console=plain --max-workers=4
~~~

| Case | Baseline seconds | Candidate seconds | Selected calls before → after |
| --- | ---: | ---: | --- |
| Character | 21.109 | 17.983 | 3.241 → 3.358, standalone dispatch |
| Embedded source streams | 49.467 | 38.169 | 8.798 → 3.684, selective success and two diagnostic calls |
| Tuple and emptyOrSingleton | 19.389 | 16.419 | 3.304 → 1.270, standalone mixed application |
| Empty and Callable | 18.941 | 14.765 | 6.218 → 2.268, two standalone applications |
| Four-case wrapper | 111.656 | 89.599 | Exit 0 in both runs |

Direct compilation took longer than the old child command on the
first cold invocation of the Character case. The first Java execution
in the embedded stream case took 6.047 seconds in the baseline, and
the unchanged child-execution group varied by 3.228 seconds between
runs. The whole-case deltas include this variation. The seconds for
selected calls report the changed work separately.

For the shared packaging helper, both selected cases produced
the same results before and after:

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.pairedStreamBatchExitRunsInClassesAndExecutableJars' --tests '*CompileCommandTest.originalEntryProducersRunInClassesAndExecutableJars' --offline --no-build-cache --console=plain --max-workers=4
~~~

The sum of the four compile calls went from 13.815 to 7.876 seconds.
The case totals changed from 11.759 to 7.940 seconds and from 8.680
to 4.899 seconds, respectively. The remainder of the first case
includes ordinary one-time preparation of the boxed runtime within
the test run. Both wrapper runs exited 0, taking 22.304 and 14.524
seconds.

The per-case XML, per-invocation timing JSON and local reproducer
scripts are under `build/m179/`, with the inputs in `baseline/`,
`candidate/`, `packaging-baseline/` and `packaging-candidate/`.
The control's timings are in `source-launch-probe.json`.

## 2026-11-25 Frozen clean validation

The first canonical timing round ran from 00:18:01 to 00:27:24 CET
on the same Windows host, JDK 25 and wrapper. The stopwatch ran
through wrapper exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Exit 0 in **562.5892125 seconds**. All 27 actionable tasks executed,
including parser and tree generation, all three test tasks and
distribution staging. All **674** test identifiers match M178.
CLI ran 89 tests, JVM 416 and checker 169. There were zero failures,
errors or skipped tests. The wrapper saved **63.008 seconds** from
M178's accepted 625.597-second run, leaving **67.411 seconds** against
the 630-second project limit. It missed the batch's 560-second
target by **2.589 seconds**.

| Module | M178 class activity window | M179 class activity window | M178 summed case seconds | M179 summed case seconds |
| --- | ---: | ---: | ---: | ---: |
| CLI | 16.080–625.372 | 15.620–562.368 | 609.276 | 546.727 |
| JVM | 16.556–503.278 | 16.029–557.562 | 1176.250 | 1292.151 |
| Typechecker | 13.815–165.977 | 14.025–185.330 | 151.932 | 171.035 |

Windows are relative to wrapper start and derived from Gradle XML.
The 16 cases using the stream packaging helper fell from 146.677
to 81.593 summed case seconds. The four profiled cases fell from
116.058 to 105.496 summed case seconds in the canonical comparison.
The remaining CLI cases took 13.097 seconds more in aggregate.
JVM and checker case durations also increased with identical inputs.
The checker worker ended roughly 19 seconds later than in the
accepted M178 run. Process sampling showed that the third JVM fork
started after that checker worker exited. The JVM ended only 4.806
seconds before the CLI. The measurements show overlap and variation
across unchanged tests. They cannot identify a single host cause.

The before and after 694-input manifests both have SHA-256
`0d8a883ad9a9f4f4d7c86e8f345cdb2597d4859457ec240ec086d1b1d7cab542`.
Only `CompileCommandTest.java` differs from the M178 compiler, test
and fixture manifest. `build/m179/round-1/` contains the wrapper log,
timestamped task output, report copies, test identifiers, input
manifests and timing comparisons. [Development feedback](development-feedback.md#2026-11-25-m179-suite-runtime)

## 2026-11-25 Focused follow-up on Nothing and resource packaging

The five Nothing and resource tests still launched the Java source
script nine times to build ordinary application fixtures. Eight calls
now use the same CLI command directly. The R3 witness still source
launches its linked compile against the ordering runtime. Both
embedded and linked applications still compile independently where
the test calls for both products. The edited cases retain all warning
counts and source mappings, all six JDK jar calls, and all 14
generated-program and observer launches. They also retain the
owner, ABI, exception identity, uncaught-error and packaging checks.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.catchlessFinallyRunsBeforeAssertionHandlersInClassesAndJar' --tests '*CompileCommandTest.nothingResultsPreserveOrderAndTheThrownInstanceInClassesAndJar' --tests '*CompileCommandTest.originalNothingGetterRunsInEmbeddedClassesAndOrderingLinkedJar' --tests '*CompileCommandTest.resourceProtocolsKeepThrowableIdentityWithEmbeddedAndExplicitOwners' --tests '*CompileCommandTest.r3ResourceWitnessRunsInFiveFormsWithVerifiedOwners' --offline --no-build-cache --console=plain --max-workers=4
~~~

| Case | Round 1 seconds | Round 2 seconds |
| --- | ---: | ---: |
| Throwable identity and resource protocols | 9.496 | 6.694 |
| R3 five execution forms | 7.446 | 5.832 |
| Nothing abrupt results | 3.478 | 1.715 |
| Original Nothing getter | 9.395 | 4.358 |
| Catchless finally | 3.676 | 1.734 |
| Five-case wrapper | 36.012 | 22.504 |

Both focused wrappers exited 0. The compile calls fell from 27.192
to 14.125 seconds. The 14 unchanged program and observer launches
took 1.853 and 1.859 seconds, respectively. The six jar commands
took 0.966 and 0.952 seconds. The evidence is in
`build/m179/resources-baseline/` and `build/m179/resources-candidate/`.
The instrumentation was removed before the second canonical run.

## 2026-11-25 Final frozen clean validation

The second canonical run used the same clean offline command and
environment from 00:30:04 to 00:39:22 CET. It exited 0 in
**557.4902437 seconds**, with all 27 actionable tasks freshly
executed. All **674** tests passed without failures, errors or skips
(89 CLI, 416 JVM and 169 checker). The identifiers match M178 and
the first M179 round. The final result is 68.107 seconds faster
than the accepted M178 run and 5.099 seconds faster than round 1.
It is 2.510 seconds below the 560-second target and leaves
72.510 seconds against the 630-second limit.

| Module | Final class activity window | Final summed case seconds |
| --- | ---: | ---: |
| CLI | 16.763–552.625 | 535.848 |
| JVM | 17.409–556.976 | 1292.235 |
| Typechecker | 14.539–184.262 | 169.452 |

The five Nothing and resource cases declined from 35.921 to
21.854 summed case seconds between canonical rounds. The 16
stream packaging cases held their gain at 81.566 seconds against
146.677 at M178. The CLI test's final class ended 9.743 seconds
earlier than in round 1. The JVM ended 4.351 seconds after the
CLI and determined the final wrapper tail. The JVM and checker
had identical inputs across the three compared runs.

The matching 694-input before and after manifests have SHA-256
`6e2fa40d1fe29e55a1a2bdbd68b562061819d4b3bbc4d6db8c768e99dc558adb`.
The only input changed against M178 is `CompileCommandTest.java`.
The wrapper log, task timeline, affected-case comparisons, XML
reports and input and test identifier manifests are archived
under `build/m179/round-2/`. [Development feedback](development-feedback.md#2026-11-25-m179-final-clean-validation)

## 2026-11-25 Independent review and closure

The independent reviewer approved the final candidate and reported
no actionable findings. The reviewer audited all 47 launch
substitutions at their affected call sites and confirmed retention of
the independent source-launched library compiles, product assertions,
and the R3 linked source launch and all five R3 execution forms. The
follow-up preserved all 14 existing child or observer JVM launches
and six JAR tool calls in the five Nothing and resource tests.

The reviewer independently compared the archived M178 and final M179
XML identifiers and outcomes. All 674 identifiers match and all
tests passed without skips or failures. The reviewed 694-input
manifest SHA-256 was
`6e2fa40d1fe29e55a1a2bdbd68b562061819d4b3bbc4d6db8c768e99dc558adb`.
Only `CompileCommandTest.java` differs among compiler, test, build
and fixture inputs. The canonical wrapper exited 0 with all 27
actionable tasks freshly executed.

The approved batch authorized local closure and commit. Staged
compiler, test, build and fixture blobs matched the reviewed
manifest. M179 is closed after meeting the clean-suite target.
The next milestone is M180, construction and traversal of the
original Singleton of Integer. [Approved batch](../../specs/r4-singleton-map-nightly-proposal.md#m180--construct-and-traverse-the-original-singleton-of-integer)
