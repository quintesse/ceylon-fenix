# M218c standalone Float streams

[Checkpoint contract](../../specs/r4-standalone-float-streams.md)

## 2026-11-26 Implementation

M218c starts from `0d032b194deaf8fdb971b87df34edc41a78e3a1a`.
The previous staged compiler refused the three audited positive sources
SourceProducer, SourceProducerMin and ListedSum. This checkpoint selects
standalone Float producer and cursor declarations through the checked
Iterable and Iterator refinements of the verified complete runtime. The
runtime owners and Float traversal bodies still come from the existing
product.

Exact closed named Float stream views support Null and Nothing absence,
including source aliases and helpers. Direct iteration invokes the real
public slots. Float values crossing next use the runtime Float box, and
every exhaustion returns the same canonical Finished. Array to List to
Iterable adaptation preserves the same native receiver. Listed braces
use the existing lazy Float supplier helper. Direct listed tuple input
uses eager evaluation where adapted for the native operation. The
direct Float? print path uses the pinned Float text and print's
`<null>` spelling.

The integrated test retains the 197-line prefix and adds 49 observations,
including fresh cursor starts, signed-zero yields, nullable extrema,
native traversal through throwing tails after infinity and NaN, a listed
loop that breaks before its next supplier, and repeated full traversal.
Both loaders also check the concrete source interfaces and original
runtime box, sentinel, Array identity and JVM bindings.

A first positive build exposed a regression for a previously private
single-owner Float producer using first and any. Checked unprojected
default reads now preserve the original private owner and associated
cursor. The integrated fixture covers the private concrete route beside
the public stream, and isolated named-legacy and predecessor fixtures
check the old ABI. No global public Iterator owner is installed.


## 2026-11-26 Initial frozen clean

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The canonical clean wrapper exited 0 in **542.5722066 seconds** on
Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. All 27 tasks executed. The 688 fresh
tests match M218b, with 96 CLI, 421 JVM and 171 typechecker tests
and no failures, errors or skips.

The 871 input paths retain SHA-256
`51a9131e3bcf2ab53b0e29856cca0cb2b663287c259a720f933dcf31229b4f91`.
The baseline is `0d032b194deaf8fdb971b87df34edc41a78e3a1a`.
The first CLI worker started at +14.721 seconds alongside the
typechecker and two JVM forks. The CLI check and compiler staging
finished last. Compared with M218b, wrapper time decreased 10.085
seconds, Float decreased 0.261 and Byte decreased 1.087. No common
case crossed the clean growth threshold. The before and after input
manifests, five document hashes and reports are in
`build/m218c/completion/`.
[Development feedback](development-feedback.md#2026-11-26-m218c-initial-frozen-clean)


## 2026-11-26 Independent review round 1

**CHANGES REQUIRED**

**P2. Existing applications that share or delegate a Float cursor can fail under the unchanged complete runtime.** The independent `SharedLegacyCursor.ceylon` witness has two checked Float producers returning the same concrete cursor. One uses the prior private `first` default and the other explicitly acquires and reads its cursor. M218b compiled it against the exact complete-owner runtime and both loaders printed three `true` lines. The frozen M218c compiler rejected the second producer's return at line 6 with an incompatible private-to-public Iterator carrier. The same candidate continued to run that witness with the genuine M217 runtime or the private no-runtime path. The private default reserves the shared cursor but leaves the other producer projected onto the public Iterator slot.

The independent `HelperLegacyCursor.ceylon` witness has a private-default producer whose iterator calls an exact top-level helper returning its concrete cursor as `Iterator<Float>`. M218b with the identical complete runtime and current M218c with the M217 or private route all compiled and printed `true`. Current M218c with the complete runtime rejected the helper return at line 5. The private reservation visits concrete cursor terms inside the producer but misses the helper's separate body. Preserve one compatible representation across checked connected producer, cursor and helper declarations. Keep unrelated public producer components executable and retain maintained coverage for both prior-success witnesses. The staged refusals published no application outputs. Exact fixtures and results are in `build/m218c/review-round-1/`.

The reviewer verified all 871 before and after inputs at SHA-256 `51a9131e3bcf2ab53b0e29856cca0cb2b663287c259a720f933dcf31229b4f91`, five documentation hashes, unchanged complete-owner JAR bytes, and all 688 fresh test identities. The canonical clean wrapper exited 0 in 542.5722066 seconds, down 10.085 from M218b, with no comparable clean case flag. The CLI started at +15.470 seconds with one checker and two JVM suite intervals overlapping at all six early sample times. The exact three original audit source files all compiled with the fresh isolated compiler and both ordinary and registered launches printed 2.75, 2.75 and 3.0 respectively. Retain this evidence for the corrective round and complete the matched timing comparison on the final candidate.



## 2026-11-26 Round 2 cursor representation correction

The checked producer and cursor selection retains one representation
through connected iterator bodies. Concrete checked cursor references
and direct references to existing Iterator<Float> helpers establish the
dependencies. A private producer or helper reserves its connected
component. Separate compatible public producers can still share a
public cursor. No second physical Iterator interface is attached
to a source declaration.

The exact independent SharedLegacyCursor and HelperLegacyCursor witnesses
passed on the corrected compiler under both loaders. The maintained
source now puts both legacy shapes alongside two public producers sharing
their own public cursor. The original 197-line prefix is retained and
the combined application now has 248 observations.


## 2026-11-26 Round 2 canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **545.2237097 seconds**, 84.776 seconds below
the limit and 7.434 seconds faster than M218b. All 27 tasks executed
and all 688 tests passed. The 96 CLI, 421 JVM and 171 typechecker tests
had no failures, errors or skips and retained the M218b identities.
The CLI check and compiler staging finished last. The host was Windows
11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 with Gradle 9.2.1
and four workers.

The 871-path source, build and fixture freeze remained
`8ca138b606e22f60bf06dce942fcb3b1480905b2e905f0246ef5e57a99366a61`.
The five documentation hashes match. Live CLI worker startup was
+15.911 seconds alongside the typechecker and two JVM workers.
Float took 20.410 seconds against 20.459 in M218b, and Byte took
28.322 against 29.161. No common case crossed both clean growth
thresholds. Reports, focused replay, document hashes and worker
samples are in `build/m218c/round-2/`.
[Development feedback](development-feedback.md#2026-11-26-m218c-round-2-clean-validation)


## 2026-11-26 Independent review round 2

**CHANGES REQUIRED**

**P2. Public cursor selection breaks existing exact Iterator<Float> parameter calls.** The independent `CapturedLegacyCursor.ceylon` keeps an `Iterator<Float>` constructor argument and returns it from its concrete producer's iterator. The prior `first` access selects the private producer. M218b with the byte-identical complete owner compiled and both launchers printed `true`. The corrected M218c compiler with the genuine M217 owner did the same, as did its no-runtime route. The corrected M218c compiler with the complete owner rejected the checked actual argument at line 14, column 21. It selected a public interface for the concrete cursor while the constructor parameter continued to require the private Iterator carrier.

`ParameterLegacyCursor.ceylon` reduces this to a plain standalone cursor passed to a top-level function that accepts exact `Iterator<Float>` and calls `next()`. It has no Iterable declaration. Its three controls printed `true`, including the ordinary and registered launches wherever a runtime was supplied. The corrected complete-owner candidate rejected the checked argument at line 13, column 11. Both refusals produced empty stdout and no application directory. The connected selection currently sees direct iterator and helper bodies but no relation between checked cursor arguments and existing private constructor or ordinary function inputs. Preserve the checked representations at those boundaries and keep independent public components executable. The probes, exact inputs and outputs are in `build/m218c/review-round-2/`.

The round-1 reproducers are fixed. Their unchanged input digests were verified and both ran through the complete owner, the genuine M217 predecessor and the private route. An independent component that connects a concrete legacy producer and cursor through two checked member helpers also passed alongside a separate public producer and cursor. The two loaders printed `true`, `true`, `true` and `2.75`. Its generated declarations use the private protocol for the first component and the genuine public Iterable and Iterator for the second. The three byte-identical audit sources still produced 2.75, 2.75 and 3.0 with both loaders. The staged packaged ordinary and registered logs matched all 248 lines, including the exact 197-line M218b prefix. Both runtime archives match the established 159-entry M217 and 160-entry complete-owner products byte for byte.

The canonical command passed all 688 fresh tests on the 871-path freeze `8ca138b606e22f60bf06dce942fcb3b1480905b2e905f0246ef5e57a99366a61` in 545.2237097 seconds, 7.434 below M218b. The first CLI case began at +16.726 seconds while the checker and two JVM forks were active. Float took 20.410 seconds against 20.459 and Byte 28.322 against 29.161. The reviewer verified all test identities, before and after file hashes, five document hashes, and no common clean case crossed both growth thresholds. The final corrected candidate still needs the prescribed clean run and matched batch comparison.


## 2026-11-26 Round 3 rooted representation correction

Public Float stream representation now begins at exact checked native
consumption and explicitly public stream transitions. The compiler
follows checked argument bindings, local initializers and returned
expressions to find the relevant source producer and named views.
Private Iterator parameters, returns and defaults preserve private
components, including detached and constructor-captured cursors.
Frames using a separate public stream in the same application still use
the verified runtime. The compiler diagnoses a native call whose source
component also requires the private representation.

The corrected standalone cases include the exact shared, delegated,
captured and ordinary-parameter reviewer witnesses. The maintained
app now combines captured and detached legacy cursors and a legacy
named Iterable argument with the distinct public source component.
It retains the 197 original observations and prints 251 overall under
both launchers.


## 2026-11-26 Round 3 canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **545.2334521 seconds**, 84.767 seconds below
budget and 7.424 seconds below the M218b clean. All 27 tasks executed.
The 96 CLI, 421 JVM and 171 typechecker tests passed without failures,
errors or skips. All 688 test identities match M218b. Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four
workers remained the check environment.

The 871 source, fixture and build paths retained SHA-256
`91f73e4a532e1cbe8ced65ff8cfc7a104f5aec3fdfedfca35ed1a7c32ff8b420`.
The five frozen documentation hashes match. The CLI worker started at
+16.040 seconds, with the typechecker and two JVM workers joining
within 4.27 seconds of one another. The CLI check and staging finished
last. Float took 20.375 seconds against 20.459 in M218b, and Byte took
28.444 against 29.161. No common case or the wrapper crossed the clean
growth criteria. Full XML, input and document hashes, case comparison
and the worker sample are in `build/m218c/round-3/`.
[Development feedback](development-feedback.md#2026-11-26-m218c-round-3-clean-validation)


## 2026-11-26 Round 3 staged reproduction

`python build/m218c/replay.py build/m218c/replay-round-3` ran from a
copied staged compiler with an empty user home. The authentic M217 and
complete Float runtimes reproduced their established SHA-256 digests
and 159- and 160-entry archives. The compiled ordinary and registered
launchers matched all 251 lines. A separate recompilation without the
new fixture reproduced the 197-line prior oracle and all old Program
class bytes. Rebuilt Ceylon source-library classes also matched.

The isolated Java observer checked runtime owner types, reified loop
carriers and the Array/List identity path. The three original source
forms ran with the complete owner and had located failures with the
genuine prior product. The same-component native conflict received its
located diagnostic. Both source compilation and registered loading
refused the modified new runtime record and all protected outputs
retained their hashes. Logs, reproduced artifacts and reconciliation
are in `build/m218c/replay-round-3/`.


## 2026-11-26 Independent review round 3

**CHANGES REQUIRED**

**P2. Existing listed and widened Float Iterable flows fail when a private argument or return follows an eagerly selected public binding.** The exact M218b compiler compiled each of the four independent fixtures below with the byte-identical complete owner. Both verified launchers matched the expected stdout. The frozen M218c compiler did the same with the genuine M217 product and with its no-runtime private route. With that complete owner, the frozen M218c compiler rejected each source with an incompatible public-to-private carrier before publishing any application or printing stdout.

| Fixture | Existing checked operation | Complete-owner rejection | Prior stdout |
| --- | --- | --- | --- |
| `ListedArgumentLegacy.ceylon` | Explicit `Iterable<Float,Nothing>` listed local passed to an ordinary parameter of that exact type | 8:11 | `true` |
| `ListedReturnLegacy.ceylon` | Explicit `Iterable<Float,Nothing>` listed local returned through a result of that exact type | 3:5 | `-0.0`, `2.75` |
| `OptionalListedArgumentLegacy.ceylon` | Explicit `Iterable<Float,Null>` listed local passed to an ordinary parameter of that exact type | 8:11 | `true` |
| `WidenedArgumentLegacy.ceylon` | A source producer widens from the closed nonempty view and enters a plain `Iterable<Float,Null>` parameter | 18:11 | `true` |

Explicit listed locals and closed absence widening can currently select public carriers without a use that needs the published runtime owner. The graph follows demand backward through source arguments and results, which leaves these ordinary downstream slots on the established private carrier. Preserve consistent carriers for these previously working flows, including both exact absence types. The actual native aggregation and Array/List identity paths still need their genuine public objects. The reviewer retained all fixtures, source controls and logs in `build/m218c/review-round-3/`.

All four byte-identical earlier cursor reproducers passed with the fresh isolated compiler and the complete owner. The earlier transitive member-helper witness retained its separate public producer and cursor classes and both loaders produced `true`, `true`, `true`, `2.75`. An explicitly typed Iterator local passed to a private helper still worked. Adding only an aggregate on that same cursor component caused M218b and M218c to give the same located public-stream requirement at 18:21 with no output. The three unchanged audit positives still produced 2.75, 2.75 and 3.0 with both loaders. The two packaged logs matched all 251 lines, including the exact 197-line M218b prefix. The established 159-entry and 160-entry runtime bytes matched independently.

The 871-path freeze `91f73e4a532e1cbe8ced65ff8cfc7a104f5aec3fdfedfca35ed1a7c32ff8b420` passed the canonical clean command in 545.2334521 seconds. The reviewer checked all 688 fresh test identities, every before and after input and each of the five document hashes. The first CLI case began at +16.915 seconds. The CLI, two JVM suite intervals and the typechecker overlapped at all six sampled times through +120 seconds. The wrapper was 7.424 seconds faster than M218b. Float took 20.375 seconds against 20.459, and Byte took 28.444 against 29.161. No common clean case crossed both growth thresholds. Complete the matched batch and clean acceptance on the corrected freeze.

## 2026-11-26 Round 4 verified-consumer selection

Closed Float stream annotations and pure closed absence widening now
preserve their prior representation when no verified consumer needs the
public owner. Actual native Float inputs and transfers of existing public
Array or List carriers still start public selection. Checked input bindings,
initializers and returns preserve the path to the consumer. This keeps
lazy listed streams and absence widening through the native helper chain.

The maintained case exercises the four round-3 legacy flows and now has
256 observations in both launchers. The original 197-line prefix is intact.
A fresh focused case passed. The isolated warm staged tools compiled the
four exact listed and widened reproducers and the four earlier checked cursor
reproducers without any source edits. Both launchers matched all expected
results. Three applications with separate private and public components
also passed. The explicit private-cursor use works, and adding a native
aggregate to that same component retains the located diagnostic.

The isolated constructor-field and reassignment controls matched M218b
through both launchers. Passing a listed value through the constructor
field to an actual Float sum produced 2.75 through both launchers. A
conditional choosing between two Iterable references received the same
existing matching-carrier diagnostic on M218b and M218c. The preflight
also reproduced both established runtime archives, all older Program
classes, the independently compiled source-library classes, all 256
lines and the three original approved audit forms. Logs and artifacts are
under `build/m218c/round-4-probes/`, `build/m218c/extra-r4-probes/`
and `build/m218c/replay-round-4-preflight/`.


## 2026-11-26 Round 4 canonical completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **544.2722838 seconds**, 85.728 seconds below
budget and 8.385 seconds below the M218b clean. All 27 tasks executed.
The 96 CLI, 421 JVM and 171 typechecker tests passed without failures,
errors or skips. All 688 test identities match M218b. The check used
Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
with four workers.

The 871 source, fixture and build paths retained SHA-256
`29070c0fd9c2b3e84771b45e46041b28885c10dc5ff1ddf2ad1e544cb8fc7e13`.
The five frozen documentation hashes match. The CLI worker started at
+14.957 seconds, the checker at +12.703 and two JVM workers at +16.490
and +16.500. The CLI check and staging finished last. Float took 20.432
seconds against 20.459 in M218b, and Byte took 28.300 against 29.161.
No common case or the wrapper crossed the clean growth criteria. The full
XML, input and document hashes, timing comparison and worker sample are
in `build/m218c/round-4/`.
[Development feedback](development-feedback.md#2026-11-26-m218c-round-4-clean-validation)


## 2026-11-26 Round 4 staged reproduction

`python build/m218c/replay-r4.py build/m218c/replay-round-4` used the
fresh isolated staged toolchain and an empty user home. The copied pinned
Float sources and the verified M217 and complete owner archives match their
established digests and ordered entry counts. The staged application
matches all 256 lines in ordinary and registered launches. Recompiling
the prior 197-line entry produced the same Program class bytes. The
separately compiled producer and consumer classes also match M218b.

The isolated Java observer confirmed public cursor ownership, reification
and the Array/List identity path. Native producer, minimum and listed
source probes passed on the complete owner and failed with the genuine
M217 predecessor at the expected located Float requirement. The conflicting
private and public consumer received its located diagnostic. A changed
complete owner record produced the expected entry fingerprint refusal in
source compilation and registered loading. All protected output hashes
match before and after. Evidence is in `build/m218c/replay-round-4/`.


## 2026-11-26 Round 4 matched growth reconciliation

`python build/m218c/matched.py matched-timing build/m218c/round-4`
verified the frozen input hashes and ran the same three CLI tests used
in the M203 and M218b comparison. The Gradle test command was:

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Matched measure | M203 (s) | M218b (s) | M218c (s) | M218c delta from M218b (s) |
| --- | ---: | ---: | ---: | ---: |
| Float transport | 14.252 | 21.184 | 21.060 | −0.124 |
| Byte transport | 25.624 | 26.315 | 26.410 | +0.095 |
| Boxed Float owner | 8.264 | 8.592 | 8.260 | −0.332 |
| Wrapper | 49.706 | 57.782 | 57.341 | −0.442 |

The cumulative Float comparison remains flagged at +6.808 seconds versus
M203. The retained M218b review accounts for +6.932 seconds of cumulative
coverage and required publishing, compilation and refusal work. M218c
preserves that coverage and adds standalone streams to the existing fixture.
The final matched Float case and its comparable clean case both improved
from M218b. Native owners, published artifacts and independent producer
and consumer compilation remain unchanged. The case adds no launches or
publication phases. [Earlier batch timing](milestone-218b-checked-float-calls.md#2026-11-26-round-4-canonical-completion)

`python build/m218c/phase-r4.py` also alternated the staged compilers and
fixtures. Each compile group used six compiles in one JVM, dropping the
first from the group median. The two old-input groups grew by 0.021 and
0.022 seconds on M218c and emitted the same Program class bytes. Adding
the standalone fixture cost 0.036 and 0.004 seconds in the paired newer
compiler groups. Isolated observer javac medians improved 0.008 and 0.006
seconds and reproduced the observer bytes. Across five paired runs per
launch, the median extra time was 0.008 seconds ordinary, 0.008 seconds
registered and 0.023 seconds for the JVM observer. The expanded fixture
and observer therefore add measured work on the order of hundredths of a
second, within the movement of the matched peer cases. The retained
cumulative timing finding is accounted for by earlier accepted coverage.
Matched XML and command output are under `build/m218c/matched-timing/`.
Raw phase values and staged compiler digests are under `build/m218c/phase/`.


## 2026-11-26 Independent review round 4

**APPROVED**

The fix removes the provisional public seeds for listed initializers and pure closed absence widening. Genuine checked native inputs and existing physical Array or List transfers still start selection. Exact checked declaration and parameter identities preserve a consistent carrier across connected producer and cursor declarations. Independently compiled copies of all eight prior failing sources ran with the unchanged complete runtime under both verified loaders. Their generated declarations retained the private protocol. The transitive shared-cursor witness kept its private producers and separate genuine public producer and cursor. Its two loaders printed `true`, `true`, `true` and `2.75`. Passing a cursor through a private helper still worked. Adding a native aggregation that requires the same component remains outside this checkpoint and received the located public-stream diagnostic without publishing an application.

A separate named-argument and return chain widened a nonempty Float Iterable before executing native sum and product. Both loaders printed the first marker before any element supplier, ran the two suppliers once per cursor in source order, and reported 2.75 and a strictly negative product. Disassembly confirms calls to the actual Float sum and product and the runtime's DoubleSupplier-based listed helper. A native Array/List view returned 2.75 and then 8.5 after a mutation to the same backing Array. The emitted Array-to-Iterable method uses the existing List helper, whose bytecode loads, casts and returns that physical receiver. The three byte-identical audit positives returned 2.75, 2.75 and 3.0 in both loaders. The independent artifacts, bytecode and outputs are in `build/m218c/review-round-4/`.

The ordinary and registered packaged launches matched all 256 lines and the exact 197-line M218b prefix. Independent staged compiler JAR hashes matched the reproduction, and the authentic M217 and complete owner runtime artifacts matched their established 159- and 160-entry JARs byte for byte. The separate Java observer verified the runtime owner, cursor box, canonical Finished and Array/List identity. The genuine predecessor and altered complete-owner record refusals and the protected output byte checks remain covered.

The independent reviewer verified all 871 before and after inputs at `29070c0fd9c2b3e84771b45e46041b28885c10dc5ff1ddf2ad1e544cb8fc7e13`, all five document hashes and all 688 fresh test identities. The canonical wrapper exited 0 in 544.2722838 seconds, down 8.385 from M218b. The first CLI case started at +15.699 seconds while the checker and two JVM forks were active throughout the six early sample points. The CLI check and staging finished last. No comparable clean case crossed both growth thresholds.

The exact matched Float case took 21.060 seconds, down 0.124 from M218b. Its 6.808-second cumulative growth from M203 is below the previously accepted and explained 6.932 seconds. Byte replay increased 0.095 seconds and the boxed owner control decreased 0.332. The matched wrapper decreased 0.442. The frozen phase controls retain identical common application classes. Reversed-order blocks measured unchanged compilation at +0.021 and +0.022 seconds, and the expanded fixture added +0.036 and +0.004. Observer javac medians decreased 0.008 and 0.006. The complete ordinary, registered and observer launches added medians of 0.008, 0.008 and 0.023 seconds. These controls reconcile the retained cumulative cost and the bounded local additions. The completion and timing evidence satisfy the M218c review. [Growth comparison](#2026-11-26-round-4-matched-growth-reconciliation)


## 2026-11-26 Closure

M218c closes the approved standalone Float stream checkpoint after
[independent review round 4](#2026-11-26-independent-review-round-4).
The 871 reviewed source, build and fixture inputs retained SHA-256
`29070c0fd9c2b3e84771b45e46041b28885c10dc5ff1ddf2ad1e544cb8fc7e13`.
The five reviewed document hashes and the authorized commit paths were
verified in the working tree and index. The canonical offline validation
passed all 688 fresh tests in 544.2722838 seconds. The matched growth
finding is closed. [Canonical evidence](#2026-11-26-round-4-canonical-completion)

The complete Float runtime and authentic M217 output remain byte-identical.
Ordinary and registered launches matched 256 observations, including the
197-line M218b prefix. Standalone verified native inputs use actual public
Float cursor carriers. Legacy connected components keep their private
representation. An application component requiring both representations
remains outside this checkpoint. M218 continues with callable values.
