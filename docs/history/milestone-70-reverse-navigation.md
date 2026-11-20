# M70 original Reverse slicing and navigation

M70 starts at closed M69 `b97d51cb0937925f53d6e25f34c75e9b2c945d9b`
under the [approved batch](../../specs/jvm-sequence-views-range-tuple-proposal.md).

The JVM compiler lowers the checked `Reverse.span` shortcut from
`Sequence.ceylon`. Each endpoint goes through the same original
`outerIndex` helper as an indexed read. The translated span dispatches
on the captured owner. A Subsequence span can dispatch to a Reverse,
and a Reverse span can dispatch to a Subsequence. Each call steps to an
older captured owner and the materialized span supplies ArraySequence or
canonical Empty.

The shared sequence interfaces now carry the navigation slots for both
views. Sequence's inherited tail and sublist bodies construct a view with
the actual owner's element nullability. Subsequence's nested tails keep
their captured owner. The use proof follows the results of reversal, tails
and direct sublists, and continues tracking identity through `sequence()`.
It admits materialized spans, windows, measures and trims for existing
sort and collect. Sort and collect on physical views and retained sublist
methods remain deferred.

The original Ceylon and native sources were preserved. The provenance
script compared eleven original Ceylon sources from pinned upstream Git
blobs, bundled bootstrap resources and staged typechecker JAR entries.
All matched byte-for-byte. The build and executable probes used the bundled
resources. The comparison is in `build/m70/upstream-provenance.tsv`.
[Source provenance](../../IMPORTS.md#m70-original-reverse-slicing-and-navigation)

## 2026-11-20 signed endpoint evidence

`python build/m70/calc-spans.py` independently derives nine expected
results from ArraySequence's branch order, Subsequence's signed addition
and clamping, and Reverse's signed subtraction. The same cases execute in
the stream fixture. Its mixed Reverses and Subsequence views cover
endpoint ordering, both signed limits, inherited trim, and translated
endpoints outside the visible window.

| Call | Result |
| --- | --- |
| `r[1..2]` / `r[2..1]` | `3, 2` / `2, 3` |
| `r[min..0]` / `r[0..min]` | `1, 2, 3, 4` / `4, 3, 2, 1` |
| `r[min..max]` | canonical Empty |
| `s[-2..-1]` / `s[2..3]` | `3, 4` / `1, 2` |
| `v[4..5]` / `v.trim(zero)` | `9, 0` / `7, 4` |

`r` is `{1,2,3,4}.sequence().reversed`, `s` is
`r.rest.exceptLast` and `v` is
`{9,0,4,7,0,8}.sequence().rest.exceptLast.reversed`.

## 2026-11-20 focused evidence

~~~powershell
.\gradlew.bat :typechecker:test --rerun --tests '*StreamProtocolTest' :jvm:test --rerun --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.unsupportedReverseUsesPublishNoApplication' --tests '*StreamCompilerTest.unsupportedSubsequenceUsesPublishNoApplication' --tests '*StreamCompilerTest.reverseSlicesWorkWithoutSubsequenceProducers' :cli:test --rerun --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in 81.9905587 seconds. All 29 checker checks, four
JVM checks and one CLI check passed. The class-directory and executable
JAR launches matched the 2,094-line oracle, including all 1,977 M69
lines. The added cases exercise retained span, measured and one-ended
slicing, windows, inherited trims and searches, mixed views through
typed helpers and guards, and sort of a full Reverse span. Reflection
checks that Subsequence captures the same physical Reverse, including
in nested tails and sublists. It also checks nullable replay, the
non-null assertion on malformed data, distinct cursors, identity through
`sequence()`, and canonical Empty after signed endpoint translation.

The rejection batch checks sort and collect on physical views, including
`r.sequence().sort(...)`, plus escaping to Iterable, retained sublist and
view-producing calls through a typed alias and guard. Each rejection has
a located diagnostic and publishes no application.

The first focused run exposed that the original Reverse span is a
shortcut specifier in the checked syntax. A standalone staged CLI probe
then exposed missing inherited slice selection in applications that create
Reverse without a Subsequence producer. The passing candidate verifies
the shortcut and admits the inherited Sequence slice bodies in both
cases. A separate JVM regression covers Reverse alone. The focused log
and copied XML are under `build/m70/`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **449.2007792 seconds**.
All **433 tests** passed with zero failures, errors or skips. The
505 frozen inputs matched before and after, with manifest SHA-256
`68914633481d73abfbc7e60d8e52b2d3a16563ee847113d3e88ab6b0003be5dd`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m70-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched the 505 frozen inputs and reconciled
all 433 passing test records with the timed run. A 409-line oracle covered
seven alternating view shapes and 98 signed endpoint pairs, including
sort through a retained span and collect on a materialized slice.
Standalone M68 and M69 controls matched 13-, nine- and 12-line oracles.
Five unsupported uses failed with located diagnostics before application
publication.

An eight-line execution probe checked captured-owner nullability.
Reflection confirmed the actual owner and backing nullability for
both policies and distinguished materialized slices from physical views.
The independent probes, including `summary.json` and
`owner-nullability.reflect.txt`, are under `build/m70-review/`.

## 2026-11-20 milestone closure

M70 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 505 reviewed code, build, test
and fixture inputs. Verification is under `build/m70/closure/`.
