# M80 lazy Iterable chaining

## 2026-11-20 implementation and focused validation

Implemented the [approved M80 scope](../../specs/jvm-collection-composition-proposal.md#proposed-milestones)
from M79 commit `b590d24ed598507135f42d830158f22e58ff69a6`.

- A call on the inherited Iterable slot captures the receiver and argument
  once in source order. Opening its iterator constructs the original
  ChainedIterator and opens the left iterator. The first left Finished
  opens the right and pulls it in the same call. The mutable cursor and
  transition flag belong to each traversal. Null is distinct from Finished.
- The canonical Empty refinement returns the exact argument, including
  through a widened Iterable helper. It opens neither iterator.
- The checker retains the exact element and `Absent&OtherAbsent`. The JVM
  admits matching Integer or nullable Integer streams, with canonical Empty
  as an operand. The use proof permits immutable local bindings, direct
  typed helper parameters and results, traversal, explicit iterator access,
  another direct chain and the existing single-generator comprehension.
  Located diagnostics reject other uses of a reachable chain wrapper,
  including `size`, `any` and `findLast` through widened helpers. Ordinary
  stream uses in the same program retain their existing dispatch.
- The lowering reuses the private Iterable and Iterator slots and the
  pinned Finished singleton. M81 can construct the same ChainedIterator
  for the original JoinedSequence iterator. Its two inputs use the same
  cursor interface. JoinedSequence and the append/prepend slots are pending.

~~~powershell
.gradlew.bat :typechecker:test --tests '*StreamProtocolTest.chainRetains*' :jvm:test --tests '*StreamCompilerTest.chain*' :cli:test --tests '*CompileCommandTest.streamChain*' --offline --console=plain
python build/m80/provenance.py
~~~

The final focused wrapper passed in 19 seconds as reported by Gradle.
A source-map inspection interrupted an earlier full run when it found the
pinned ChainedIterator listed as user code. The corrected focused test
expects the full trusted resource path. The interrupted log and original
manifest are preserved in `build/m80/aborted-source-map/`.
The JVM test checked left-to-right argument evaluation, construction
without cursor opens, one left open per cursor, an early break before
right opens, nullable order on replay, and first-pull transition from a
non-Empty producer whose cursor is already exhausted. Reflection probes
observed the exact right object for direct and virtual Empty dispatch,
distinct cursor instances, and right-open failure at the transition for
both nonempty and already exhausted left cursors. The generated source map
identifies the pinned wrapper iterator, cursor initialization, transition
and return, and the Empty refinement.

The CLI fixture replayed nullable payloads and consumed a nonempty
chain through an Iterable helper. Both class directories and both JAR
forms exited 0 under `--limit-modules java.base` with exact stdout and
empty stderr. Two launches used the explicitly linked boxed Integer
slice. The preceding Range/Tuple package fixture remains in the suite.

The byte comparison matched the original Iterable, Iterator, Empty
and ChainedIterator against pinned Git blobs, bootstrap resources
and the staged typechecker JAR. Only the provenance comparison
read the sibling checkout. [Original bodies](../../IMPORTS.md#m80-lazy-iterable-chaining)

The first completed full run took 532.805244 seconds. Its 50 CLI
and 271 JVM tests passed. The checker owner inventory failed because
it still expected 26 registered Iterable owners. The assertion now
expects 27 and checks that the verified chain method is present.
The log, reports and manifest for that run are in
`build/m80/failed-owner-inventory/`. The follow-up changes only the
checker test assertion.

## 2026-11-20 frozen candidate and completion

The final offline wrapper exited 0 in **536.6150009 seconds**.
All **461 tests** passed across the three freshly executed test
tasks, with zero failures, errors or skips. The 519 frozen inputs
matched before and after the run. Both manifests have SHA-256
`8f282791378e41d31ef0e72fc13c4997f59d3c752873d2b35ae1cdbcc2ddd10a`.
The implementation is ready for independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m80-offline-completion)

The separate package reproduction retained the four exact output
streams, empty stderr files, source maps and disassembly under
`build/m80/`. Run the same probe from the project directory.

~~~powershell
pwsh -NoProfile -File build/m80/package.ps1 *> build/m80/package.log
python build/m80/package-results.py
~~~

## 2026-11-20 independent review, round 1 and correction

The reviewer found that `[].chain([])` checked as `{Nothing*}`
but failed JVM admission at the call because the result had no
Integer element. The lowered call now retains the checked bottom
result when both operands have exact Empty type and the selected
declaration is the verified Empty refinement. It evaluates both
operands in order and returns the exact right object. A direct
result can initialize an immutable local or widen to a bounded
possibly empty Integer stream. General `Iterable<Nothing,Null>`
applications retain their existing JVM admission rules.

The four focused checks passed in 18 seconds as reported by Gradle.
The checker test now verifies the result's `Nothing` element and
`Null` absence. JVM coverage checks operand order, canonical
object identity and direct iterator recovery through an inferred
local. The real CLI packaging fixture includes the literal call.
The reviewer's minimal program compiles and prints `ok` under
`--limit-modules java.base`.

## 2026-11-20 review-corrected frozen candidate and completion

The review-corrected offline wrapper exited 0 in **522.2074871
seconds**. All **461 tests** passed across the three freshly executed
test tasks. The 519 frozen inputs matched before and after with
manifest SHA-256
`6dae5bb914b70836c195b892e6784d2ebc28b6d1131a0aa60b30d9dd1e6fbd1a`.
The separate four-form package reproduction also passed with exact
stdout bytes and empty stderr. The log, manifests, reports, original
source hashes and raw streams are in `build/m80/round2/`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m80-review-corrected-offline-completion)

## 2026-11-20 independent review, round 2

**APPROVED.** The retained reviewer matched all 519 live input hashes
against both round-two manifests and reconciled the 461 fresh passes
with the 522.2074871-second wrapper result. All four package launches
matched their exact stdout and empty stderr under `--limit-modules
java.base`. The independent minimal Empty/Empty probe printed `ok`.
The side-effecting and widened probe printed `left`, `right`, `1`
and `ok` in order. An unrelated bottom Iterable application still
received a located JVM diagnostic. Probe inputs and outputs are under
`build/m80-review/`.

## 2026-11-20 milestone closure

Closed M80 after independent round-two approval under the user's
M80–M82 batch authorization. M81 is next and reuses the verified
cursor for the original JoinedSequence iterator.

The working tree, staged index and committed tree matched the
inventory and bytes of all 519 reviewed code, build, test and fixture
inputs. Verification is in `build/m80/closure/`.
