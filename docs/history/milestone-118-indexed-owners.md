# M118 original Empty and Singleton indexed refinements

## 2026-11-22 implementation

[Approved M118 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M117 at `e61ddbe8568b19fc3e23c33d880e559f28dc9a99`.
The direct Empty refinement returns its actual receiver.
A checked, possibly empty Iterable calls the same original Empty body
through the specialized indexed slot when the runtime owner is Empty.

The original Singleton constructor evaluates and stores its item once.
Its checked indexed getter returns the result of the original
`{ 0->element }` expression. The listed producer captures the stored
item and supplies an independent cursor at each opening.
The checked default slots dispatch to this owner through both nonempty
and possibly empty Iterable receivers. Integer, String and nullable
String are the admitted item carriers. Traversing a nullable Singleton's
indexed result yields a record with key zero and a null item before
exhaustion.

The constructor's producer-use proof follows immutable locals and
direct typed helpers. Indexed results still use the existing bounded
Entry stream checks. The proof rejects dispatch to Singleton's eager
`map` through a widened receiver, and the M117 source-refinement
boundary is retained.

### Provenance

The bundled `Empty.ceylon` and `Singleton.ceylon` are byte-identical
to `language/src/ceylon/language/` at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. Their Git blobs are
`98cfe862ecc3d7dd084c5abc61e033c28dd821e0` and
`4c1505b7d27051261fb648b46880a048d31d4be4` respectively. The checked
capability verifies the original owner declarations, Empty's
`this` result, Singleton's constructor parameter and listed indexed
expression, and its iterator's initial state and exhaustion branch.
The hashes and file sizes are recorded in
`build/m118/original-owners.json`.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.iterableIndexed*' --tests '*StreamCompilerTest.indexedDispatch*' --tests '*StreamCompilerTest.zipEntries*' :typechecker:test --tests '*StreamProtocolTest.checkedProtocolOwners*' :cli:test --tests '*CompileCommandTest.originalEntryProducers*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The JVM checks compare the original Empty receiver by reference with
the direct and widened indexed results. For Singleton they verify the
constructor effect precedes result replay, independent cursors produce
key zero and the null item, and the next pull returns Finished. The
nonempty String and direct Integer cases exercise the other admitted
item carriers. The boundary batch checks located unsupported
diagnostics and fresh output absence for both excluded item domains
and a Singleton passed to the eager map slot through a typed helper.
Existing zipEntries and original Iterable.indexed checks also passed.

During focused development the AST inspection showed that assignment
to the cursor's done field is a specifier statement. The first CLI
oracle matched the output and then reported an assertion on the
Entry.pair line, which this stage does not execute. The revised oracle
asserts the original Entry constructor mapping. A broader JVM run
passed 103 cases and caught the reserved word used for a new local
fixture variable. The targeted command above passed after the fixture
was corrected.

~~~powershell
& build/m118/oracle.ps1
~~~

The standalone [M115–M118 fixture](../../cli/src/test/resources/programs/streams/indexed-producer-stage-exit.ceylon)
passed the staged checker. Its [24-line oracle](../../cli/src/test/resources/programs/streams/indexed-producer-stage-exit.txt)
covers the direct binary Entry constructor callback, short zip and
replay, default indexing through a null item, canonical Empty, and
direct and widened Singleton indexing. Embedded classes, embedded
executable JAR, linked classes and linked executable JAR each exited
0 with matching stdout and empty stderr using
`--limit-modules java.base`. The linked app uses the separate
`boxed.jar` runtime and omits `ceylon/language/Integer.class`.
The source map contains the original Entry constructor, zipEntries,
mapPairs, Iterable indexed, Empty indexed and Singleton indexed
bodies. Captures are in `build/m118/oracle/`.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, the PowerShell wrapper stopwatch recorded
**581.2216282 seconds** through exit 0, leaving 18.7783718 seconds
under the 600-second limit. Fresh CLI, JVM and typechecker test tasks
passed **559 tests** with zero failures, errors or skips. The tasks
ran 57, 337 and 165 tests respectively. The two additions cover
original indexed owner dispatch and the packaged M115–M118 oracle.
The existing indexed boundary cases retain their test identifiers.

The before and after manifests have 550 entries and match SHA-256
`293b4b00331ee64c5abe9024fdcc7e0334668eaae9dfdc9e1e46a89b633797ea`.
The PowerShell wrapper timing, manifest pair, copied test XML,
input and test deltas and launch outputs are in `build/m118/`.
`git -c core.whitespace=cr-at-eol diff --check` passed.
The candidate is ready for independent review.

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The reviewer matched all 550 frozen inputs and confirmed
559 fresh tests in 581.2216282 seconds. Independent probes exercised
all three admitted Singleton item carriers, direct typed transport,
and Empty in isolation. The reviewer inspected the generated dispatch
and reran the four packaging modes. Negative probes preserved the
covariant transport, source-defined override and widened Singleton map
boundaries. Results are in `build/m118/review-round-1/`.

M118 is closed within the approved indexed-owner scope.

## 2026-11-22 original producer stage checkpoint

The 24-line stage oracle covers Entry constructor callback application,
the original zip and indexed defaults, and the Empty and Singleton
indexed refinements. The stage matched in embedded and linked class
directories and executable JARs. The accepted suite leaves 18.78
seconds of headroom.

The batch continues to M119 and the approved original projection and
composition stage. The checked Entry carriers and independently opened
iterators can serve the upcoming projections through bounded owners
of the original Iterable map default. Singleton's eager map override
remains outside the projection scope.
