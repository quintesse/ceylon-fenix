# M78 Tuple final spread and withLeading

M78 starts at closed M77 `7d6636cfc703069e131d623474357c9ebecb5cc8`.
[Approved scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Tuple checkpoint](milestone-75-integer-range-collections.md#2026-11-20-tuple-checkpoint)

One or more listed expressions can precede a single final spread. The
checked shape retains known positions and a final Empty, Sequence or
Sequential terminal. A fixed Tuple tail contributes its checked positions.
The original Sequence and Empty `withLeading` bodies have verified
source positions, while the native Tuple refinement uses its prefix copy.
Literal arguments evaluate from left to right and the `withLeading`
receiver evaluates first, including when an operand needs an expression
region.

The private JVM owner retains the physical terminal and copies only a
physical Tuple's prefix into fresh immutable storage. The terminal
supplies virtual size, emptiness, last, indexed reads and traversal.
Construction checks the signed sum of prefix length and terminal size.
Cursor opening opens the terminal cursor, then reads the prefix before
pulling the terminal. After the stored prefix, `rest` exposes the
original terminal. The collection proof follows recovered sequences
through immutable locals and direct typed helpers and permits reads,
traversal and repacking.

[Usage](../usage/jvm-execution.md#one-final-spread-and-withleading) · [Provenance](../../IMPORTS.md#m78-tuple-final-spread-and-withleading)

## 2026-11-20 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.fixedTuple*' --tests '*StreamCompilerTest.sliceRejections*' --tests '*ConditionalExpressionCompilerTest.everyCanonicalBinaryCollision*' :cli:test --tests '*CompileCommandTest.fixedTuple*' --offline --console=plain
python build/m78/provenance.py
pwsh -NoProfile -File build/m78/package.ps1
~~~

The focused invocation passed. Reflection verified that materialized
and Range terminals retain identity, reference elements survive indexed
reads, physical Tuple prefixes flatten into fresh arrays, and suffix
copies preserve the terminal. Virtual dispatch exercised Sequence,
Empty and Tuple refinements of `withLeading`. The source map contains
the Sequence and Empty literal bodies at lines 182 and 211 respectively.
The range-size cases distinguish ordinary signed wrap from the pinned
Span overflow, which occurs at tuple construction. A controlled terminal
exercised the signed-zero assertion and verified that opening the terminal
cursor occurs at tuple iterator construction. Rejection cases cover raw
Iterable and Range tails, argument spread, method references and
unsupported operations reached by aliasing a recovered terminal.

Four launches matched the 70-line oracle under `--limit-modules java.base`,
with empty stderr and exit 0. The oracle covers fixed and open shapes,
effect order, Reverse and Range traversal, replay, the Integer/String
union payload, nullable elements, Empty and older Array operations.
It ran as an embedded class directory and executable JAR and as a linked
class directory and JAR with the separate boxed runtime. Package outputs,
the source maps, process streams, and owner and cursor disassembly are
in `build/m78/`.

Seven original Ceylon files match the pinned Git blobs, bundled sources,
and staged typechecker JAR byte for byte. The provenance probe checked
the pinned Java Tuple constructor, prefix copy, virtual terminal reads,
cursor and native `withLeading`. Only the provenance comparison read the
sibling checkout. The compiler, JVM and packaged checks used the staged
local JARs and checked-in bootstrap resources.

## 2026-11-20 initial completion attempt

The timed offline suite executed 454 tests in 499.8069371 seconds and
exited 1. The profiling regression had used a now-admitted final spread
as its syntax rejection input. The test failed because the compiler
correctly continued to bootstrap. The other 453 tests passed. The
test now uses a spread-only literal and still checks that profiling
records only the syntax-admission phase when that input is rejected.
The focused rerun passed in 9 seconds. The first run and corrected
focused results are in `build/m78/attempt-1/` and
`build/m78/focused-correction/`.

## 2026-11-20 frozen candidate and completion

The corrected offline wrapper exited 0 in **494.8328676 seconds**.
All **454 tests** passed with zero failures, errors or skips. All three
test tasks executed freshly. The 514 inputs matched before and after
with manifest SHA-256
`e8b745483ec2feab2bac205deda9ba9446d8cacbd43a6a77d94410987aca2416`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m78-offline-completion)

## 2026-11-20 review correction

The first review found that the collection use proof rejected a Tuple
or view returned from a `let` expression with a scalar binding. The
proof now follows the clause's exact result expression through the
owning `let` expression, carrying the same helper context and collection
provenance. The binding initializer remains subject to the existing use
proof and lowering rules.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.fixedTuple*' :cli:test --tests '*CompileCommandTest.fixedTuple*' --offline --console=plain
python build/m78/round2/provenance.py
pwsh -NoProfile -File build/m78/round2/package.ps1
~~~

The focused invocation passed in 23 seconds. The 82-line oracle covers
listed head, binding initializer and tail evaluation order for a fixed
Tuple and a Reverse view. It also covers a wrapped Tuple receiver
evaluating before the `withLeading` head. The rejection test follows a
Range-backed terminal through scalar `let` expressions and a typed
helper to report the prohibited `exceptLast` call at its use site. All
four packaged launches matched the extended oracle under
`--limit-modules java.base`, with empty stderr and exit 0. The repeated
provenance comparison matched the same seven original Ceylon files and
pinned native Tuple reference. Evidence is in `build/m78/round2/`.

## 2026-11-20 review-corrected frozen candidate and completion

The offline wrapper exited 0 in **505.9060447 seconds**. All **454
tests** passed with zero failures, errors or skips. All three test
tasks executed freshly. The 514 inputs matched before and after with
manifest SHA-256
`bdae4c1443aa945a39fee5de6a0c9097c378c755f35fb611ad9c21b4f8b042fa`.
The candidate is ready for independent round-two review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m78-review-corrected-offline-completion)

## 2026-11-20 independent review, round 2

**APPROVED.** Independent review matched all 514 frozen inputs and
reconciled the 454 passing tests with the 505.9060447-second run.
The three scalar `let` reproductions passed, and a recovered Range
tail received a located rejection at its unsupported use. The reviewer
checked rejection of raw Range spread, argument spread, and collection
`let` bindings. All four packaged launches matched the 82-line oracle
under `--limit-modules java.base`. Linked-runtime reflection confirmed
terminal identity, fresh prefix copies, nullable elements, terminal
cursor timing, and the signed-size checks.
Review probes are in `build/m78/review/`.

## 2026-11-20 milestone closure

Closed M78 after independent round-two approval under the approved
one-commit-per-milestone batch. The working tree, staged index and
committed tree matched the inventory and bytes of all 514 reviewed
code, build, test and fixture inputs. Verification is in
`build/m78/closure/`. M79 is the next approved milestone.
