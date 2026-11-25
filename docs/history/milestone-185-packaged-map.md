# M185 packaged common map dispatch

## 2026-11-25 Implementation

One Ceylon helper takes the checked `Iterable<Integer?,Null>` and
fixed-unary callback and returns `Iterable<Integer,Null>`. A Singleton
argument exposes the common public interface. The separately defined
source producer implements the same JVM interface with a checked Null
absence and returns a fresh runtime iterator. Singleton retains its
independent Nothing view through its covariant eager override.
The standalone use sites erase the absence distinction with a Java
wildcard, and checked Ceylon types still govern calls and transport.
The compiler selects the linked shape from the checked map declaration
and an admitted Singleton argument. The program also executes an
unrelated private listed stream map under the same runtime.

The packaged Ceylon program calls that one helper twice with the same
captured callable. Counts stay at one through eager traversal and
through acquisition of the lazy cursor. The successful lazy pull raises
the count to two. The two paths yield 42 and return canonical Finished.
The same run includes empty and present branches of `emptyOrSingleton`,
a Singleton yielding one null, and `infinity > 1.0`. Existing eager
controls and the original library observer continue to run.

The test checks one JVM interface invoker in the common helper and
two calls using the same callable local. A separate Java observer invokes
the packaged helper with each receiver and checks its result and cursor
descriptors, callback effects and class origins. The packaged Ceylon
application runs first with its own JAR and the runtime only. Missing
and substituted runtime inputs leave fresh destinations unpublished
and preserve the verified outputs.
[Approved scope](../../specs/r4-singleton-map-nightly-proposal.md#m185--dispatch-both-maps-through-one-packaged-ceylon-call-site) ·
[Reproduction commands](../usage/jvm-language-library.md#execute-the-lazy-iterablemap-default)

## 2026-11-25 Focused and clean validation

The focused maps and fixed-unary Callable CLI cases passed in
47.3414439 seconds. The canonical clean offline check passed all
**681** fresh tests in **600.3127498 seconds** and preserved every
M184 test identifier.

~~~powershell
.\gradlew.bat :cli:test --tests '*invokesOriginalMapsAcrossIndependentLibraries' --tests '*invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 721 frozen inputs match SHA-256
`cbdc763e7266529ff9a4d112ebc786643791bfc0e40aa6903556252499918818`.
[Full validation](development-feedback.md#2026-11-25-m185-packaged-map-clean-validation)

## 2026-11-25 Round-1 isolated replay and review

The isolated checkout staged all 15 tasks offline in 17 seconds from
the 721 frozen inputs. It rebuilt the M184 runtime and its 97 indexed
entries byte-for-byte at SHA-256
`321e7f8f0d4df2f75b55f0b0cdb5c3bc6b96ee34e646c82fdf45a81aa6f791d6`,
and reproduced the M183 predecessor. Working and isolated producer,
consumer and application class inventories matched. Fresh relocated
launches produced identical output with only `java.base`.
The predecessor, missing runtime and substituted owner cases failed
without publishing outputs. The summary, inventories and disassembly
are in `build/m185/replay/products/`.

Independent review confirmed that replay and required two changes.
Forwarding the optional callback through a Ceylon lambda passed the
application's private Integer box to the shared Callable slot. A
qualified invocation of the selected producer's own iterator had
the private cursor type in the application. A single-return helper
block also needed its checked map site to select the public call.
The probes are in `build/m185/review-round1/`.

The forwarding call now uses the existing nullable Integer boxing
boundary. It evaluates the operand once, passes data null through,
and otherwise supplies the runtime Integer. Qualified producer
iterator calls retain the linked cursor type through their next pull.
The main fixture exercises these spellings and still has one
`Iterable.map` invocation. A standalone projected producer must
return a linked runtime Iterator from its iterator formal. The
compiler rejects a private application cursor at that source return
and publishes no output. Independent source libraries retain their
own emitted iterator implementations.

## 2026-11-25 Corrected validation

The focused maps and fixed-unary Callable CLI cases passed in
47.337315 seconds. The canonical clean check passed all **681**
fresh tests in **602.8751445 seconds** and preserved every
M184 test identifier. Corrected frozen manifests contain 721
inputs at SHA-256
`f39ece5129107fb1db62ea87707e0b3feb0f06fc7c555c4c68ee026784c834ed`.
[Full corrected validation](development-feedback.md#2026-11-25-m185-corrected-packaged-map-clean-validation)

The corrected candidate also reproduced from the isolated checkout,
including all 97 indexed runtime entries and matching producer,
consumer and application class bytes. Disassembly verified one public
map site, a forwarding Callable invocation and the qualified cursor
call. Both observer and packaged application results matched the
working build with only `java.base`. The replay command was
`python build/m185/reproduce.py build/m185/round-2/inputs-before.json --output build/m185/replay-round2`.

## 2026-11-25 Independent round 2 and corrections

Independent review confirmed the previously corrected spellings and
the isolated replay. It identified an implicit call to the producer's
iterator, a first-class bound iterator reference, and an implicit
inherited map that could fall through to private JVM lowering.
The probes are in `build/m185/review-round2/`.

The selected iterator declaration now supplies the same public result
through implicit and qualified calls, including a saved cursor and
its next pull. Standalone map selection retains the actual checked
invocation of the common helper. An additional qualifying or implicit
map gets a located source diagnostic, as do bound member references.
Private traversal lowering checks for a private carrier. Independent
private listed stream execution still runs in the mixed package.

## 2026-11-25 Round-3 validation

The focused maps and fixed-unary Callable CLI cases passed in
52.067738 seconds. The canonical clean offline check passed all
**681** fresh tests in **601.9389039 seconds**. The 721 frozen
before and after inputs match SHA-256
`700d60d1007bd56a45665523b8e41af0e57c5ba3dd2bb1d462aba8080740b6cd`.
[Round-3 clean validation](development-feedback.md#2026-11-25-m185-round-3-packaged-map-clean-validation)

The isolated checkout staged all 15 tasks offline in 17 seconds,
without a sibling legacy checkout or seeded artifacts. Its 98-entry
runtime matches the working build and the M184 runtime byte for byte,
including all 97 indexed entries. Both builds produced matching
inventories and class digests for the 35 application classes, six
producer classes and one consumer class. The application and runtime
class sets are disjoint. `jdeps --list-deps` returned only
`java.base` for the linked application and runtime. The app's 27
output lines and the observer's three lines matched in fresh
`--limit-modules java.base -Xverify:all` launches.

The disassembly shows one public map instruction and two loads of
the same callback local at its callers. It identifies the public
iterator and pull in the producer's implicit call, the forwarding
Callable slot, and Singleton's covariant bridge. The isolated compile
refused the absent and substituted runtime artifacts and the
predecessor `Iterable.map` probe without publishing outputs.
The replay command was
`python build/m185/reproduce.py build/m185/round-3/inputs-before.json --output build/m185/replay-round3`.
The summary, class digests, disassembly and logs are in
`build/m185/replay-round3/products/`.

## 2026-11-25 Independent round 3 and closure

Independent review approved frozen manifest
`700d60d1007bd56a45665523b8e41af0e57c5ba3dd2bb1d462aba8080740b6cd`.
The reviewer executed the implicit iterator probe and verified the
located refusals for bound references, extra qualified and implicit
map, and private-style traversal of a projected receiver. Private
traversal in the mixed package still worked. The reviewer confirmed
the public dispatch instruction, shared callback at the helper
boundary, defining artifacts and isolated replay.

M185 is closed within the approved packaged map scope.

## 2026-11-25 Batch reassessment

M179 through M185 are closed after independent review. M179 reduced
the measured test cost. M180 through M184 established the
boxed and optional Singleton, captured Callable, eager and lazy map
slots, and independent library boundaries. This witness exercises the
two map paths through one ordinary virtual call in a packaged Ceylon
application. The text/List/Character and default-argument witness,
complete trusted JVM source selection and descriptor processing, and
class/resource reconciliation still gate R4.
[Current R4 gate audit](r4-gate-audit.md#2026-11-25-reassessment-after-the-packaged-map-witness)
