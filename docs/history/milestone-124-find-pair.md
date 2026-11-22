# M124 original findPair

## 2026-11-22 implementation

The [approved M124 scope](../../specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance)
starts from M123 at `1aef74affdcae8a3a414ef0bb54940883652b7c6`.
The backend selects the checked original `findPair` declaration from
`pairs.ceylon` and specializes its body for String/Integer and
Integer/nullable Integer inputs. Its original ordered cursor tests
guard the predicate call. The Tuple return and the final null return
both use M123's checked optional fixed-pair transport. The application
may use an inline predicate or a direct top-level function reference
with the exact checked parameter types.

The bundled resource, staged checker JAR and upstream Git blob
`2ca5e52f2a14c2c384872256745421f6311a85e3` match at 8,034 bytes
with SHA-256
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
The upstream resource is
`language/src/ceylon/language/pairs.ceylon` at
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. Build and execution use
the repository resource. The sibling checkout supplied the comparison
bytes.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.findPair*' :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :cli:prepareCompiler :cli:testClasses :jvm:test --tests '*StreamCompilerTest.findPair*' --tests '*StreamCompilerTest.optionalFixedPairs*' --tests '*StreamCompilerTest.pairedPredicates*' --tests '*StreamCompilerTest.nullablePairedInputs*' --tests '*StreamCompilerTest.zipPairs*' :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
python build/m124/oracle.py
~~~

The [JVM fixture](../../jvm/src/test/resources/programs/streams/find-pair.ceylon)
matched a 53-line trace. The two successful types narrow to the
checked present pair positions and print `chosen` with `2`, and `2`
with `missing reading`. The traced early match evaluated the arguments
once in order, opened both cursors, then performed two left/right/predicate
cycles and stopped. Both empty orders and both unequal-length orders
show which cursor was pulled on exhaustion. The predicate did not run
on an incomplete row. The equal-length miss reached outer null.
An empty canonical stream also reached outer null.

The grouped JVM negative cases reject unsupported input positions,
stored predicates and a saved search function with located errors and
fresh output absent. The existing checker test confirms the original
declaration identity and checks the two cursor values bind the
corresponding predicate inputs and Tuple positions. Its resource-pin
checks cover missing, swapped and changed `pairs.ceylon`, including
a changed `findPair` Tuple return.

The staged CLI shows String/Integer and Integer/Integer? positions
and ran the fixture under `--limit-modules java.base` with exit 0 and
empty stderr. Source-map entries cover original `pairs.ceylon` lines
83–88 and 91. The compile of an Integer/Integer search reported a
located JVM error at line 1, column 21 with exit 1 and fresh output
absent. Captured commands and results are in `build/m124/oracle/`.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, the wrapper exited 0 in **589.7017522 seconds**.
The run finished 10.2982478 seconds below the limit. All three
test tasks executed freshly and passed **569 tests** with zero
failures, errors or skips. The CLI, JVM and checker totals were
57, 347 and 165. The prior 567 identifiers remain. The two
added JVM cases took 2.483 seconds in the test reports.

The 557-input before and after manifests match SHA-256
`cb9cff795ecce85ff01b28547fd9e72039df484572c891c87157a6373a864893`.
Timing, matching manifests, copied XML, input and test deltas, staged
proof and the timing comparison are in `build/m124/`.
`git diff --check` passed.

## 2026-11-22 independent review round 1

**APPROVED.** Review independently matched the live inventory and all
557 input hashes against both manifests at SHA-256
`cb9cff795ecce85ff01b28547fd9e72039df484572c891c87157a6373a864893`.
The completion log recorded all three test tasks executing, and their
XML contained 569 distinct cases with zero failures, errors or skips.
All 567 M123 identifiers remain, with two new `findPair` cases. The
wrapper exited 0 in 589.7017522 seconds.

The dispatcher selects the capability by checked declaration identity.
The checked signature and lowering retain the exact argument and result
types. Review matched the resource and staged checker JAR entry to
the pinned upstream Git blob and verified original source-map lines
83–88 and 91. The staged fixture produced the complete 53-line trace
under `--limit-modules java.base` with exit 0 and empty stderr.

A first-of-multiple-matches probe ran the same search twice on the
same inputs. Each run opened fresh cursors, pulled left then right
once, called the predicate once and returned the first row. A
declaration shadowing probe invoked an application `findPair` and
the original via an import alias. Both resolved to their checked
owners. The staged checker accepted a wider predicate and a nullable
left position. The JVM compiler rejected each at the call, exited 1
and left the fresh output absent. Commands, captured results and
verification are in `build/m124/review1/`.

## 2026-11-22 closure and search checkpoint

M124 closed after independent round 1 approval. The working and staged
implementation inputs match the reviewed 557-input manifest. M123 and
M124 establish exact optional transport and original search for both
approved pair types. The original search returns a checked
`[String,Integer]` present row with the same positions used by the
approved projection stage. M125 proceeds with original positional
`Iterable.map`, and M126 composes the two projections through original
`unzipPairs`. The 569-test suite leaves 10.2982478 seconds under the
600-second limit for this checkpoint. The approved scope continues.
