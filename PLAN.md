# Ceylon Fenix: current implementation plan

## Bootstrap M24 — retire specialized runtime builders and callers

**Open. Merge recommendation: hold `codex/m24-bulk-retirement`.** The current frozen source tree is `88b0ff3b77fd028cc6d3cbdc3c85e0c30406b203`. Relative to the M23 closure `6fa6c4d6`, M24 removes all 78 Product and 46 Linked production files, retires 47 named builder flags and the registered launcher, and preserves every tracked original Ceylon source. The compiler discovers callable declarations and verifies JVM slots against authenticated classfiles. Its native archive builds the original className implementation.

The approved recovery in `fa14e118` restored six private Iterable cases. The approved inherited defaults and finite bound callable arities in `e217879f` restored six further cases, including original Binary behavior and source dispatch. Four preserved tests fail because they expect those inherited calls to be rejected. Two preserved tests expect the earlier counts of emitted private defaults.

The approved nullable transport in `61b0a1a5` restored both mixed map cases. The approved original Iterable and ArraySequence materialization in `2f84c889` restored four variadic tests. The approved direct generic applications in `796bbfc5` compile the original paired predicate, search, fold, and effect bodies with their checked argument types. Five preserved tests recovered.

The approved inherited List position queries in `e1d7cc81` recover the original membership and reverse lookup test. Each selected checked body uses the required Empty, nonempty or shared sequence receiver.

The approved local and anonymous objects in `6c51fabc` recover original lazy `mapPairs` and its checked absence applications. The two preserved tests that expect rejection of local block objects now fail.

The approved fixed Tuple callable transport in `21452d23` recovers original `zipPairs` through the lazy paired cursor. The approved contextual constructor references in `af7c9f8f` recover original `zipEntries` by allocating its checked private Entry through that same cursor.

The approved contextual public Sequential literals and indexing in `24762e78` recover the original process argument boundary case.

The approved stored Integer Span recovery compiles the original factory, generic superclass and cursor. Two preserved generic inheritance rejection groups remain red.

The approved stored Integer Measure recovery in `6eeb77b2` restores two maintained cases through the original Measure constructor, cursor, and canonical Empty. The saved-Measure test retains its historical JVM return type name assertion.

The approved adjacent Iterable pair recovery compiles the original cursor shortcut and Empty refinement. It recovered both targeted cases.

The approved checked chaining recovery executes the original cursor, Empty refinement and predicate forwarding with both checked type arguments. Two preserved cases recovered. Two historical rejection groups now contain valid programs, and the historical Java cardinality proxy still expects a private one-argument JVM signature.

The approved linked producer transport recovers the original paired-stream CLI case in embedded and pinned classes and JARs.

The approved private collection projection recovers the original fixed-pair and linked listed-Entry cases. It preserves canonical Empty at both JVM boundaries and carries checked result nullability through actual overrides. The sibling-free clean suite ran 726 cases in 418.898 seconds and exited 1. CLI passed 84 of 127, JVM passed 348 of 425, and the typechecker passed all 174. Two preserved refusal groups now contain valid programs, leaving 120 failures.

The checked indexed recovery compiles the original cursor step and exact Empty and Singleton owners. Four maintained tests recovered, including both packaged Entry-map callback cases. The sibling-free clean suite in 446.227 seconds ran 728 cases with 612 passes, 116 failures, and 0 skips. The recently supported source refinements still conflict with a preserved rejection assertion.

The approved applied Tuple batch recovers both original unzip JVM tests and the packaged Entry-producer test. The clean suite ran 730 cases in 445.814 seconds, with 615 passes and 115 failures. Two preserved refusal groups contain eight programs that now execute.

The approved public ordering recovery publishes the original Comparison cases, Comparable interface and extrema bodies. Three maintained Java and Ceylon consumers recovered. The clean suite ran 731 cases in 432.331 seconds with 619 passes and 112 failures.

The approved self-typed protocol cohort publishes the original operator interfaces and their checked defaults. Both maintained tests with separately compiled Ceylon and Java consumers recovered. The clean suite ran 732 cases in 420.252 seconds with 622 passes and 110 failures.

The approved Finished and JVM platform cohort publishes the original exhaustion object, identity hash and infinity. The two maintained cross-artifact cases recovered. The clean suite ran 734 cases in 430.855 seconds, with 626 passes and 108 failures.

The approved Range cohort executes the original Span and Measure positions and slices and the nested reverse view. The maintained clipping test recovered. The clean suite ran 736 cases in 437.158 seconds with 628 passes and 108 failures. One historical rejection group expects the compiler to refuse a valid optional Integer assertion.
[Range implementation and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-checked-range-positions-and-slices) · [Frozen range evidence](docs/history/development-feedback.md#checked-range-positions-and-slices)

The approved runtime and system cohort publishes original checked JVM bodies, maintains the original first-access state and reads the current JVM environment. The maintained relocated consumer recovered. Three historical tests expect application-owned error classes when this same archive supplies those classes. The clean suite ran 736 cases in 445.175 seconds with 626 passes and 110 failures.
[Runtime object publication and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-checked-runtime-and-system-objects) · [Frozen runtime evidence](docs/history/development-feedback.md#checked-runtime-and-system-object-publication)

The approved public Iterator cohort publishes the checked interface and original empty iterator, with independent Ceylon and Java producers and consumers. The clean suite ran 737 cases in 457.218 seconds with 627 passes and 110 failures. The new linkage witness passed.
[Iterator publication and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-public-iterator-and-emptyiterator) · [Frozen iteration evidence](docs/history/development-feedback.md#public-iterator-and-emptyiterator)

The approved public Iterable reads cohort publishes Category's membership formal, Iterable's iterator formal, and the original empty, first and last bodies. The independently compiled Java and Ceylon observers pass, including the original nonempty assertion and covariant virtual override. The clean suite ran 738 cases in 441.749 seconds with 628 passes and 110 failures.
[Iterable publication and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-public-category-and-iterable-reads) · [Frozen Iterable evidence](docs/history/development-feedback.md#public-category-and-iterable-reads)

The approved Category membership checkpoint publishes the original containsAny and containsEvery bodies and links them through independently compiled Ceylon and Java. The clean suite ran 738 cases in 442.883 seconds with 628 passes and 110 failures.
[Membership publication and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-public-category-membership-defaults) · [Frozen membership evidence](docs/history/development-feedback.md#public-category-membership-defaults)

The approved native Callable checkpoint publishes the original Java interface and its checked nominal sequence dependencies. Independently compiled Ceylon libraries invoke externally supplied nullable reference callbacks through the authentic unary slot. The clean suite ran 739 cases in 451.867 seconds with 629 passes and 110 failures.
[Native Callable publication and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-native-callable-and-sequence-contracts) · [Frozen Callable evidence](docs/history/development-feedback.md#native-callable-and-sequence-contracts)

The approved public projection checkpoint publishes the original Boolean native classes, the checked ParseException subclass and the original Iterable projection and predicates. Independent source libraries can emit fixed unary reference closures and exchange them with Java callers. The clean suite ran 740 cases in 460.432 seconds with 626 passes and 114 failures. Four preserved assertions expect unavailable members or application-local owners that are now supplied by the verified runtime. The next dependencies are canonical Empty, genuine Tuple construction and Singleton's own refinements.
[Public projection publication and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-native-boolean-and-public-iterable-projection) · [Frozen public projection evidence](docs/history/development-feedback.md#native-boolean-and-public-iterable-projection)

The approved positional checkpoint publishes the original List lookup and cardinality defaults and Sequence.lastIndex. Separate source libraries use the authenticated virtual slots, including checked bracket access. Embedded generic stream calls omit private descriptors where their observers are proved independent. The preserved chain cardinality test passes through its one-argument virtual slot. The clean suite ran 741 cases in 445.823 seconds with 628 passes and 113 failures. Native base cursors and descriptor projections are the next independently executable prerequisites for Tuple and canonical Empty.
[Positional publication and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-public-list-positions-and-private-stream-descriptors) · [Frozen positional evidence](docs/history/development-feedback.md#public-list-positions-and-private-stream-descriptors)

The approved native cursor checkpoint builds the original Java array cursor subclasses over the checked Ceylon base. The runtime keeps closed union descriptors and independently compiled cursors preserve nullable payloads and canonical Finished. Failed imported original bodies now report both the import and the original source location. Two maintained JVM tests recovered. The clean suite ran 742 cases in 453.130 seconds with 631 passes and 111 failures.
[Native cursor and import review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-native-base-iterators-and-import-diagnostics) · [Frozen native cursor evidence](docs/history/development-feedback.md#native-base-iterators-and-import-diagnostics)

The approved directional search checkpoint dispatches the checked chain searches through the actual operands and preserves the native Array delegates of a materialized sequence. Invalid slice receivers still report out-of-range literals at the written bounds. Both maintained tests recovered. The clean suite ran 743 cases in 453.192 seconds with 634 passes and 109 failures.
[Directional search and slice diagnostic review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-directional-search-and-slice-literals) · [Frozen search evidence](docs/history/development-feedback.md#directional-search-and-slice-literals)

The approved eager sequence checkpoint executes the original Iterable.select and Iterable.collect defaults and dispatches their filter, map and materialization calls virtually. The maintained select witness retains its historical hidden-parameter assertion. The clean suite ran 744 cases in 513.650 seconds with 635 passes and 109 failures.
[Eager sequence implementation and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-eager-sequence-defaults) · [Frozen eager sequence evidence](docs/history/development-feedback.md#checked-eager-sequence-defaults)

The approved native slice checkpoint executes the original Array span and measure methods with signed bounds, plus the checked ArraySequence refinements. The clean suite ran 746 tests in 468.253 seconds with 637 passes and 109 failures. A preserved rejection test still expects six Array calls that now execute.
[Native slice implementation and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-native-array-slices) · [Frozen native slice evidence](docs/history/development-feedback.md#native-array-and-checked-arraysequence-slices)

The approved native ordering checkpoint uses the actual Array sort, clone and storage operations and runs the checked ArraySequence refinement. The boxed Comparison cross-loader test now passes. The clean suite ran 748 tests in 453.676 seconds with 640 passes and 108 failures.
[Native ordering implementation and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-native-array-ordering) · [Frozen ordering evidence](docs/history/development-feedback.md#native-array-ordering-and-linked-comparison)

The approved List projection checkpoint runs the original sized List copy, the native Array subtype copy, and checked List, ArraySequence and Empty projection bodies. Retained Range ordering and the overflow-before-cursor path run in the embedded compiler. The clean suite ran 752 tests in 482.611 seconds with 644 passes and 108 failures.
[Indexed List implementation and review](docs/history/r4-gate-audit.md#m24-demand-recovery-for-indexed-list-copy-and-projection) · [Frozen List evidence](docs/history/development-feedback.md#checked-indexed-list-copy-and-projection)

The approved member-class checkpoint executes the original Sequence.Reverse with an enclosing sequence captured per instance. The verified paths cover independent replay, positional and endpoint reads, and bracket, named and retained spans. The clean suite ran 754 tests in 470.433 seconds with 646 passes and 108 failures.
[Checked member classes and Reverse](docs/history/r4-gate-audit.md#m24-checked-member-classes-and-reverse) · [Frozen Reverse evidence](docs/history/development-feedback.md#checked-member-classes-and-reverse)

The approved Subsequence and trimming checkpoint compiles the original clipped views, cursor dependencies, and checked Sequential and List defaults. It recovered the existing reverse-slice test and added two independent regression tests. The clean suite ran 756 tests in 495.482 seconds with 649 passes and 107 failures.
[Subsequence and trimming](docs/history/r4-gate-audit.md#m24-checked-subsequence-and-trimming) · [Frozen sequence evidence](docs/history/development-feedback.md#checked-subsequence-and-trimming)

The approved mixed Range and Sequence checkpoint executes the checked virtual positional calls and genuine Sequence collector, including widened views and original positional reads. It recovers four historical tests and adds a retained-ordering regression test. The clean suite ran 757 tests in 486.379 seconds with 652 passes and 105 failures.
[Mixed Range and Sequence projection](docs/history/r4-gate-audit.md#m24-mixed-range-and-sequence-projection) · [Frozen sequence evidence](docs/history/development-feedback.md#mixed-range-and-sequence-projection)

The approved Join and split checkpoint executes checked Sequence and Empty composition, original JoinedSequence reads and split dispatch, and positional reads of sequence-valued pairs. It recovers one historical test and adds an independent seam and evaluation-order test. The clean suite ran 758 tests in 471.014 seconds with 653 passes and 105 failures.
[Checked joins, split and pair positions](docs/history/r4-gate-audit.md#m24-checked-joins-split-and-pair-positions) · [Frozen joined-sequence evidence](docs/history/development-feedback.md#checked-joins-split-and-pair-positions)

For the remainder of M24, record elapsed time and test totals from the prescribed timed suite. A run below 600 seconds needs no runtime-growth investigation. This milestone-specific decision applies to all remaining M24 recovery increments.

[Baseline inventory](docs/history/r4-gate-audit.md#2026-12-02-bootstrap-m24-baseline-dependency-and-witness-inventory) · [Behavior and ownership ledger](docs/history/r4-gate-audit.md#m24-cli-witness-ledger) · [Approved private Iterable recovery](docs/history/r4-gate-audit.md#2026-12-02-m24-checked-private-iterable-defaults) · [Approved inherited defaults](docs/history/r4-gate-audit.md#2026-12-02-m24-inherited-defaults-and-bound-callable-arities) · [Approved nullable transport](docs/history/r4-gate-audit.md#2026-12-02-m24-nullable-iterable-iterator-and-callable-transport) · [Approved materialization](docs/history/r4-gate-audit.md#2026-12-02-m24-checked-iterable-materialization) · [Approved applied calls](docs/history/r4-gate-audit.md#2026-12-02-m24-applied-generic-function-calls) · [Approved List position queries](docs/history/r4-gate-audit.md#2026-12-02-m24-inherited-list-position-queries) · [Approved local objects](docs/history/r4-gate-audit.md#2026-12-02-m24-checked-local-and-anonymous-objects) · [Fixed Tuple callables](docs/history/r4-gate-audit.md#2026-12-02-m24-fixed-tuple-callable-transport) · [Contextual constructors](docs/history/r4-gate-audit.md#contextual-checked-constructor-references) · [Public Sequential literals](docs/history/r4-gate-audit.md#contextual-public-sequential-literals-and-indexing) · [Stored Span](docs/history/r4-gate-audit.md#stored-integer-spans-from-checked-generic-classes) · [Stored Measure](docs/history/r4-gate-audit.md#checked-measure-construction-and-range-unions) · [Adjacent pairs and current reproducers](docs/history/r4-gate-audit.md#checked-adjacent-iterable-pairs) · [Checked chaining and current reproducers](docs/history/r4-gate-audit.md#checked-chained-iterable-methods) / [Linked producer transport and current reproducers](docs/history/r4-gate-audit.md#checked-linked-producer-transport) · [Private projection and current reproducers](docs/history/r4-gate-audit.md#checked-private-collection-projection) · [Indexed iteration](docs/history/r4-gate-audit.md#m24-demand-recovery-for-checked-selectors-and-nominal-stream-values) · [Tuple results and consumers](docs/history/r4-gate-audit.md#m24-demand-recovery-for-applied-tuple-results-and-stream-consumers) · [Clean validation](docs/history/development-feedback.md#checked-tuple-results-and-stream-consumers) · [Public ordering](docs/history/r4-gate-audit.md#m24-demand-recovery-for-public-ordering-declarations) · [Ordering validation](docs/history/development-feedback.md#public-checked-ordering-declarations) · [Self-typed protocols](docs/history/r4-gate-audit.md#m24-demand-recovery-for-independently-consumed-self-protocols) · [Self protocol validation](docs/history/development-feedback.md#self-typed-protocols-and-external-source-libraries) · [Finished and JVM platform declarations](docs/history/r4-gate-audit.md#m24-demand-recovery-for-finished-and-checked-jvm-platform-declarations) · [Platform validation](docs/history/development-feedback.md#finished-and-checked-jvm-platform-declarations)

## Bootstrap M23 — compile the original map implementations

**Closed on 2026-12-02 after independent round 1 approval of candidate 1.** The Fenix-built runtime lowers the original Iterable comprehension and the eager Singleton and Empty refinements from checked Ceylon declarations. The standalone Singleton profile, reified absence descriptors and registered native forwards retain their existing runtime contracts. The remaining product classes supply the selected public interface, binding records and artifact verification.

The source-sensitive stock JDK test returned 42 for the nested callback and 40 for the direct callback. The sibling-free clean suite passed all 696 tests in 572.971 seconds, 57.029 seconds below budget and 44.515 seconds faster than M22. The reviewer approved the implementation and closed the timing investigation. The closure snapshot matches the reviewed computation inputs.
[Scope](specs/bootstrap-m23-checked-map-bodies.md) · [Implementation and approval](docs/history/r4-gate-audit.md#2026-12-02-bootstrap-m23-checked-map-implementations) · [Full validation and timing](docs/history/development-feedback.md#2026-12-02-bootstrap-m23-checked-map-bodies) · [Closure](docs/history/r4-gate-audit.md#2026-12-02-bootstrap-m23-closure)

## Bootstrap M22 — derive packaged Iterable calls from declarations and runtime bindings

**Closed on 2026-12-02 after independent approval of candidate 8.** The compiler now chooses the public Iterable and Callable signature from the checked function declaration. It resolves the invoked method against the selected runtime's authenticated Iterable classfile. The same binding path serves the Fenix-built and M21 upstream runtimes. The application-wide Singleton and callback-use scan has been deleted.

The mixed package retains eager Singleton and lazy source dispatch through one captured callback. A separate public CLI program passes only a user-defined iterable to the helper and observes the null callback on first pull. Review exposed regressions in private stream relays, direct cursor boxing, and passing source producers to private callers. The corrected candidate keeps private stream relays on their existing ABI, emits both interface views on source classes when needed, and converts iterator elements lazily at public/private boundaries.

The sibling-free clean offline suite passed all 696 tests in 617.487 seconds, 12.513 seconds below budget. Independent review verified the inherited properties and bound methods and accepted the runtime-growth investigation. The working tree matches the tested manifest.
[Validation and runtime growth review](docs/history/development-feedback.md#candidate-8-clean-run-and-growth-review) · [Independent approval](docs/history/r4-gate-audit.md#candidate-8-independent-approval) · [Closure](docs/history/r4-gate-audit.md#2026-12-02-bootstrap-m22-closure)

The next runtime-product group is the lazy mapped iterable and cursor, the eager Singleton override, and the Empty override. Retiring their emitters requires compiling the checked comprehension and refinements, including capture, reified element and absence types, and the covariant bridge. The caller inventory also records the source-library and native-forwarding dependencies.
[M22 implementation, regressions and retirement inventory](docs/history/r4-gate-audit.md#2026-12-02-bootstrap-m22-packaged-nullable-iterable-calls)

## Bootstrap M21 — compile map, fold and a third method from their declarations

**Closed on 2026-12-02 after independent round 2 approval.** The priority after bootstrap M20 is to eliminate per-operation
`*Product` and `Linked*` helpers for ordinary library declarations. Use checked
definitions, JVM binding metadata and shared calling conventions to compile
library implementations and their callers. Start with application calls to
upstream `Iterable.map` and `Iterable.fold`. Use later milestones to retire
the remaining special cases and source-built product helpers as their callers migrate.

- Trace one call to each method from the checked target through
  `ScalarLowering` to the emitted JVM invocation. Identify where the declared
  parameters, substituted types and JVM binding supply each argument, including
  the reified result descriptor. Record any missing binding information.
- Implement one call path that derives the target, callback parameter and
  result types, boxing and result conversion from that information. Preserve
  named-argument evaluation order and virtual dispatch to source overrides.
  Remove the dedicated map and fold call branches and their superseded helper
  code. Moving method names into a compiler-owned table would retain the same
  per-operation dependency.
- Prove generality with a third, independently named method that uses the same
  calling convention and has no backend special case. With the compiler fixed,
  compile and run its caller through the public CLI and stock JDK 25. Verify
  the expected result and the emitted invocation of the third method through
  the same path. A test-local library declaration and its normal binding
  metadata are suitable if an upstream method cannot isolate this proof.
- Reuse the packaged map and fold witnesses for laziness, empty and nonempty
  inputs, callback and seed evaluation, and overrides. Follow the
  [development validation and runtime growth review](docs/usage/development-feedback.md).
  At handoff, identify deleted branches and files, explain any surviving
  map/fold-specific code by its concrete caller, and record the third-method evidence.

The candidate binds checked upstream `map`, `fold` and `scan` through the
authenticated public Iterable classfile. The expanded squares package uses
`scan` through the public CLI and stock JDK 25. The named call prints the
seed for empty input and the seed followed by the running totals for
nonempty input. It emits the reified `Iterable.scan` interface call.

Candidate 2 restores direct upstream Empty lowering for a source override
and keeps listed Entry projections on their private path. Focused and
stock JDK checks passed. The clean offline suite passed all 696 tests in
552.095 seconds, 77.905 seconds below budget. Support for open method
type arguments and source-built product migrations remains pending.
[Implementation, stock JDK checks and handoff](docs/history/r4-gate-audit.md#2026-12-01-bootstrap-m21-reified-iterable-calls)
[Round 1 corrections](docs/history/r4-gate-audit.md#reified-iterable-round-1-corrections)
[Candidate 2 clean run and runtime growth review](docs/history/development-feedback.md#2026-12-01-bootstrap-m21-reified-iterable-candidate-2)
[Round 2 approval](docs/history/r4-gate-audit.md#reified-iterable-candidate-2-round-2-approval)
[Closure](docs/history/r4-gate-audit.md#2026-12-02-bootstrap-m21-closure)

## Twentieth milestone — read the first item through one generic helper

**Closed after independent round 1 approval.** Frozen candidate 1
passed all 695 clean offline tests in 547.407 seconds, 82.593 seconds
below budget.
The [application](cli/src/test/resources/programs/upstream-generic-first/demo/run.ceylon)
uses the same erased `beginning<Element>({Element+} items)` body for an
Integer range passed through `relay` and a lazy mapped Character range.
The [packaged range witnesses](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
choose one of two nonempty inputs and carry it through a generic return,
local and helper call. The frontend rejects a possibly empty input
at the call to `beginning`.

The implementation covers direct top-level helpers on checked upstream
Character and Integer nonempty Iterable values. Open element descriptors
for generic `map` and `fold`, first-class references to these helpers,
and broader generic stream representations remain open.
[CLI procedure](docs/usage/jvm-execution.md#read-the-first-item-through-one-generic-helper)
[Implementation and stock-tool checks](docs/history/r4-gate-audit.md#2026-12-01-generic-first-on-upstream-nonempty-iterable)
[Clean run and runtime growth review](docs/history/development-feedback.md#2026-12-01-generic-first-candidate-1)
[Review handoff](docs/history/r4-gate-audit.md#generic-first-candidate-1-handoff)
[Approval and closure](docs/history/r4-gate-audit.md#generic-first-round-1-approval-and-closure)

## Nineteenth milestone — print the first square and the sum of squares in a range

**Closed after independent round 1 approval.** Frozen candidate 1
passed all 694 clean offline tests in 546.908 seconds, 83.092 seconds
below budget. The [squares application](cli/src/test/resources/programs/upstream-nonempty-map-fold/demo/run.ceylon)
maps each range and passes the saved `{Integer+}` view through typed
helpers. It prints the first square and sum for ascending, descending
and singleton inputs.

The [packaged range witnesses](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
map nonempty Character ranges to Integer code points, fold the saved
result through a typed helper, and fold an Integer range directly.
The frontend rejects assigning a mapped `{Integer*}` to `{Integer+}`.
General source generic helpers remain open.
[CLI procedure](docs/usage/jvm-execution.md#print-the-first-square-and-the-sum-of-squares-in-a-range)
[Implementation and stock-tool checks](docs/history/r4-gate-audit.md#2026-12-01-nonempty-upstream-iterable-map-and-fold)
[Clean run and runtime growth review](docs/history/development-feedback.md#2026-12-01-nonempty-upstream-iterable-candidate-1)
[Review handoff](docs/history/r4-gate-audit.md#nonempty-iterable-candidate-1-handoff)
[Approval and closure](docs/history/r4-gate-audit.md#nonempty-iterable-round-1-approval-and-closure)

## Eighteenth milestone — count UTF-8 bytes in each command-line argument

**Closed after independent round 1 approval.** Frozen candidate 1
passed all 693 clean offline tests in 618.132 seconds, 11.868 seconds
below budget.
The [UTF-8 byte counter](cli/src/test/resources/programs/upstream-utf8-byte-length/demo/run.ceylon)
maps each argument's Characters to code points and then to UTF-8 widths.
It folds those widths from zero and prints one count per argument.

On possibly empty upstream iterables, the element type and the map
result or fold accumulator can each be Character or Integer. The
[packaged range witnesses](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
carry a Character map through a typed helper, keep the fold seed on
empty input, and demonstrate ordered Integer accumulation. At M18
closure, direct nonempty receiver transport and general source generic
helpers remained open.
[CLI procedure](docs/usage/jvm-execution.md#count-utf-8-bytes-in-each-command-line-argument)
[Implementation and stock-tool checks](docs/history/r4-gate-audit.md#2026-12-01-upstream-iterable-map-and-fold-composition)
[Clean run and runtime growth review](docs/history/development-feedback.md#2026-12-01-upstream-iterable-map-and-fold-composition-candidate-1)
[Review handoff](docs/history/r4-gate-audit.md#iterable-map-and-fold-composition-candidate-1-handoff)
[Approval and closure](docs/history/r4-gate-audit.md#iterable-map-and-fold-composition-round-1-approval-and-closure)

## Seventeenth milestone — checksum each command-line argument

**Closed after independent round 1 approval.** Frozen candidate 1
passed all 692 clean offline tests in 619.250 seconds, 10.750 seconds below
budget.

The [checksum application](cli/src/test/resources/programs/upstream-character-fold/demo/run.ceylon)
uses checked upstream `Iterable.fold(initial, accumulating)` to add each
Unicode code point to a running checksum. The fold starts with `1` for
each argument, including an empty argument.

The [packaged range witnesses](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
exercise the reverse pairing with a saved bound method, preserve the
seed on an empty view, and call an inherited source `actual fold<Result>`
directly and through a typed helper. The named-argument witness traces
the receiver and arguments in written order.

This milestone admitted Character iterables with an Integer accumulator
and Integer iterables with a Character accumulator.
[CLI procedure](docs/usage/jvm-execution.md#checksum-each-command-line-argument)
[Implementation and checks](docs/history/r4-gate-audit.md#2026-12-01-upstream-iterable-fold)
[Clean run and runtime growth review](docs/history/development-feedback.md#2026-12-01-upstream-iterable-fold-candidate-1)
[Review handoff](docs/history/r4-gate-audit.md#iterable-fold-candidate-1-handoff)
[Approval and closure](docs/history/r4-gate-audit.md#iterable-fold-round-1-approval-and-closure)

## Sixteenth milestone — display Unicode code point numbers from command-line arguments

**Closed after independent round 2 approval.** Frozen candidate 4
passed all 691 clean offline tests in 612.506 seconds, 17.494 seconds below
budget. The correction follows source superclasses to the verified upstream
base so subclass-typed values cross the Iterable boundary.
The [Character application](cli/src/test/resources/programs/upstream-character-map/demo/run.ceylon)
saves `letters.map(codePoint)`, passes it to a typed Integer display helper,
and prints a supplementary Unicode character as one code point. The same
package prints no lines for zero arguments and for one empty argument.

The [Integer witnesses](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
save a mapped view with a bound method, consume zero or one element, then
traverse the same view from the start. Both direct and typed helper calls
to a source `actual map<Result>` run its body and call its mapper without
opening its iterator. Subclass-typed calls cover both an overriding and an
inherited actual, and a subclass instance crosses a typed Iterable helper.

This milestone admitted Character-to-Integer and Integer-to-Character
for checked upstream `Iterable.map<Result>` on possibly empty iterables.
[CLI procedure](docs/usage/jvm-execution.md#display-unicode-code-point-numbers-from-command-line-arguments)
[Implementation and stock-tool checks](docs/history/r4-gate-audit.md#2026-12-01-upstream-iterable-map)
[Clean run and runtime growth review](docs/history/development-feedback.md#2026-12-01-upstream-iterable-map-candidate-1)
[Candidate 3 clean confirmation](docs/history/development-feedback.md#map-candidate-3-clean-confirmation)
[Review handoff](docs/history/r4-gate-audit.md#iterable-map-candidate-3-handoff)
[Round 1 correction](docs/history/r4-gate-audit.md#iterable-map-round-1-source-inheritance-correction)
[Candidate 4 clean confirmation](docs/history/development-feedback.md#map-candidate-4-clean-confirmation)
[Round 2 review handoff](docs/history/r4-gate-audit.md#iterable-map-candidate-4-handoff)
[Approval and closure](docs/history/r4-gate-audit.md#iterable-map-round-2-approval-and-closure)

## Fifteenth milestone — display non-whitespace characters from command-line arguments

**Closed after independent round 1 approval.** Frozen candidate 2 passed all 690
clean offline tests in 627.020 seconds, 2.980 seconds below budget.
The first candidate took 644.707 seconds. Sharing the stock Java tool
worker reduced the summed packaging case time by 3.759 seconds in the
matched replay.

The [Character application](cli/src/test/resources/programs/upstream-character-filter/demo/run.ceylon)
passes each String through a `{Character*}` helper that calls the upstream
`Iterable.filter()` with the top-level `nonblank` function. It saves the
filtered view and passes it to a typed display helper. With no arguments,
or an empty argument followed by two spaces, it prints nothing. The mixed
launch with `A🙂 B`, an empty argument, `x` followed by a tab and `y`, and
two spaces prints `A`, `🙂`, `B`, `x` and `y` on separate lines.

The [Integer witnesses](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
pass a bound predicate through a typed helper, show that saving an inherited
filter or taking zero items leaves the predicate uncalled, and demonstrate
fresh traversal with Integer arithmetic. Direct and typed helper calls to
a source `actual filter` run its body without opening its iterator.
The checked slot covers Character and Integer. Additional element carriers
and predicate operations remain open.
[CLI procedure](docs/usage/jvm-execution.md#display-non-whitespace-characters-from-command-line-arguments)
[Implementation and stock-tool checks](docs/history/r4-gate-audit.md#2026-12-01-upstream-iterable-filter)
[Clean run and runtime growth review](docs/history/development-feedback.md#2026-12-01-upstream-iterable-filter-candidate-1)
[Matched stock tool replay](docs/history/development-feedback.md#filter-candidate-2-matched-stock-tool-replay)
[Clean confirmation](docs/history/development-feedback.md#filter-candidate-2-clean-confirmation)
[Approval and closure](docs/history/r4-gate-audit.md#iterable-filter-round-1-approval-and-closure)

## Fourteenth milestone — count non-whitespace characters in command-line arguments

**Closed after independent round 2 approval.** Candidate 2 preserves
dispatch to source overrides and passed 689 fresh tests in 629.8494947
seconds, 0.151 seconds below budget. The reviewer closed the timing
finding after checking both clean runs, the matched replay and the
previously accepted batch-start costs.

The [Character application](cli/src/test/resources/programs/upstream-character-count/demo/run.ceylon)
passes each String through a `{Character*}` helper that calls the upstream
`Iterable.count()` with the top-level `nonblank` function. Zero arguments
produce no lines. An empty argument produces `0`. The mixed launch with
`A🙂 B`, an empty string, `x` followed by a tab and `y`, and two spaces
prints `3`, `0`, `2` and `0` in order.

The [Integer witness](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
passes a stored bound method through a typed helper. The predicate sees
`3`, `4` and `5` in order and the helper returns `2`. A zero-length
view returns `0` without invoking the predicate. The inherited library
slot owns that traversal and counting. A source `actual count` keeps its
own body through both direct and typed helper calls. Wider predicate
operations and additional element carriers remain open.
[CLI procedure](docs/usage/jvm-execution.md#count-non-whitespace-characters-in-command-line-arguments)
[Implementation and focused checks](docs/history/r4-gate-audit.md#2026-12-01-upstream-iterable-predicate-counts)
[Round 1 correction and stock override checks](docs/history/r4-gate-audit.md#iterable-predicate-count-round-1-dispatch-correction)
[Clean confirmation and runtime growth review](docs/history/development-feedback.md#predicate-count-override-same-input-clean-confirmation)
[Approval and closure](docs/history/r4-gate-audit.md#iterable-predicate-count-round-2-approval-and-closure)

## Thirteenth milestone — display excerpts from command-line arguments

**Closed after independent round 1 approval.** The same-input clean
confirmation passed all 688 cases in 627.850 seconds with 2.150 seconds
of budget headroom. The reviewer closed the timing finding after
examining both clean runs and the matched replay.
The [excerpt application](cli/src/test/resources/programs/upstream-character-excerpt/demo/run.ceylon)
passes each String through a `{Character*}` helper that skips the first
code point and takes the next two. It saves the result and passes it to a
typed display helper. With no arguments or a single empty argument it
prints nothing. With `"A🙂BC" "" "xy"` it prints `🙂`, `B` and `y`, one per line.

Checked upstream `Iterable.skip(Integer)` and `take(Integer)` use the pinned
JVM interface for Character and Integer streams. The
[Integer witness](cli/src/test/resources/programs/upstream-range/demo/iteration.ceylon)
traverses a saved page twice and uses each Integer in arithmetic. It also
checks that requesting a zero-length page leaves the source unopened.
Additional upstream element carriers and Iterable operations remain open.
[CLI procedure](docs/usage/jvm-execution.md#display-excerpts-from-command-line-arguments)
[Implementation and stock-tool checks](docs/history/r4-gate-audit.md#2026-12-01-upstream-iterable-excerpts)
[Clean validation and runtime growth review](docs/history/development-feedback.md#iterable-excerpt-same-input-clean-confirmation)
[Approval and closure](docs/history/r4-gate-audit.md#iterable-excerpt-round-1-approval-and-closure)

## Twelfth milestone — look up selected command-line ballot counts

**Closed after independent round 1 approval.** The clean offline
confirmation passed all 687 tests in 539.488 seconds, 90.512 seconds
under the 630-second budget. The reviewer closed the timing finding after
examining both clean runs and the matched replay. The
[ballot lookup application](cli/src/test/resources/programs/upstream-ballot-lookup/demo/run.ceylon)
saves the result of `process.arguments.frequencies()` and passes it to a
typed helper returning `Integer?` via `counts[choice]`. It prints the counts
for `yes` and `no` in that order, using zero for an absent choice.

Indexed reads and explicit `get()` share the checked upstream
`Map.get(Object)` lowering for the existing String, Character and Integer
frequency map carriers. The lookup preserves a null miss and the ordinary
`else` evaluation rule. The Integer witness passes an `Object` key through
a typed helper and distinguishes `4` from `"4"`. Other Map operations and
additional Map carriers remain open.
[CLI procedure](docs/usage/jvm-execution.md#look-up-selected-ballot-counts)
[Implementation and stock-tool checks](docs/history/r4-gate-audit.md#2026-12-01-upstream-frequency-map-lookup)
[Clean confirmation and timing](docs/history/development-feedback.md#frequency-map-lookup-same-input-clean-confirmation)
[Approval and closure](docs/history/r4-gate-audit.md#frequency-map-lookup-round-1-approval-and-closure)

## Eleventh milestone — count Unicode characters in each command-line argument

**Closed after independent round 1 approval.** Frozen candidate 3
passed all 686 clean offline tests in 604.423 seconds, 25.577 seconds
under the 630-second budget. The timing review is closed.
[Approval and closure](docs/history/r4-gate-audit.md#histogram-round-1-approval-and-closure)
[Timing and coverage](docs/history/development-feedback.md#character-histogram-candidate-3-completion)

The [histogram application](cli/src/test/resources/programs/upstream-character-histogram/demo/run.ceylon)
passes each String through a `{Character*}` helper that calls the upstream
`Iterable.frequencies()`. It saves the resulting `Map<Character,Integer>`
and passes it to a typed reporter, which traverses the map and interpolates
each key and count. The same packaged application must exit 0 with no
stdout for zero arguments and for one empty argument. With `"A🙂A🙂" ""`,
it must print exactly `A=2` and `🙂=2` in either order. The Integer witness
passes `3..5` through the same lowering with `{Integer*}` and
`Map<Integer,Integer>` and uses both entry fields in arithmetic.

The scope covers the checked frequency call, typed result transport, map
iteration and Entry reads for the String, Character and Integer key types.
Indexed and explicit lookup for these maps followed in milestone 12.
[CLI procedure](docs/usage/jvm-execution.md#count-characters-in-command-line-arguments)
[Implementation and validation](docs/history/r4-gate-audit.md#2026-12-01-upstream-character-histogram)

<a id="next-milestone--tally-command-line-ballots-with-the-upstream-library"></a>

## Tenth milestone — tally command-line ballots with the upstream library

**Closed after independent round 1 approval.**

At `b96259db` the word counter accepts real process arguments and uses the
upstream String iterator. The next application adds a capability useful to
other programs: call an inherited library method and pass its typed collection
result between ordinary Ceylon functions. [Progress review and baseline](docs/history/r4-gate-audit.md#2026-11-30-ballot-tally-baseline)

Each command-line argument is one ballot, including an empty argument or one
containing spaces. Compile this `run.ceylon` in `module demo "1" {}` once:

```ceylon
Map<String,Integer> tally({String*} ballots) => ballots.frequencies();

void report(Map<String,Integer> counts) {
    for (entry in counts) {
        print("``entry.key``=``entry.item``");
    }
}

shared void run() {
    report(tally(process.arguments));
}
```

| Launch arguments | Required stdout lines (in any order) |
| --- | --- |
| No arguments | No lines |
| `"red" "blue" "red"` | `red=2`, `blue=1` |
| `"two words" "" "two words" "🙂" ""` | `two words=2`, `=2`, `🙂=1` |

Use the public CLI and stock JDK 25. Launch the same packaged artifact against
the three pinned upstream JARs, require exit 0 and exactly one line per distinct
key. Inspect the emitted Java or bytecode for the upstream `frequencies()`
call and traversal of its returned map. Retain the checked key and item types
across the return and parameter. Also pass a saved result to the reporting
helper. Lookup, sorting and the wider Map API can wait for an application
that needs them.

Investigate the checked method, receiver and result together, including the
existing conversion between upstream arguments and Fenix's private String
sequence. Reuse shared declaration and type lowering where possible. Keep
counting in the upstream implementation. Remove superseded branches when their
callers migrate. Preserve the word counter and argument-boundary witness.
Use focused checks during edits and the normal validation and runtime-growth
review at closure. The word-counter clean run had 0.861 seconds of headroom;
factor that measured cost into test design from the outset.

The approved implementation passed all three stock JDK 25 launches and the
saved-result probe. The clean offline suite passed all 683 tests in 558.134
seconds.
[CLI procedure](docs/usage/jvm-execution.md#tally-command-line-ballots)
[Ballot tally evidence](docs/history/r4-gate-audit.md#2026-12-01-upstream-ballot-tally)
[Validation and timing](docs/history/development-feedback.md#2026-12-01-upstream-ballot-tally)
[Approval and closure](docs/history/r4-gate-audit.md#ballot-tally-round-1-approval-and-closure)

## Test priorities during the bootstrap

Keep tests that can expose a Fenix compiler defect: wrong values or effects,
lost types across a call, incorrect dispatch, bad diagnostics, or generated
code that fails to compile, link or run. Existing black-box tests of Ceylon
programs, the typechecker and the library can continue to provide coverage.
Use upstream behavior as the reference when implementing a capability.

Remove tests and assertions whose only failure would be a change to temporary
Fenix scaffolding. Examples include the exact rows of an allocation report,
private generated class names, or a particular intermediate slice's resource
fingerprint. For a test with both kinds of assertions, keep the compiler
regression and drop the scaffolding checks in place. Apply this now, including
while the corresponding production code is still in use. Prioritize expensive
fixture builds that serve only retired assertions. Keep upstream JAR identity
and class-origin checks where they establish which implementation a program ran.
[Pruning and validation record](docs/history/development-feedback.md#2026-11-30-compiler-focused-test-pruning)

## Ninth milestone — command-line word counter

**Closed after independent round 2 approval.** The `demo/1` word counter
compiled through the public CLI and was packaged on JDK 25. Three
separate launches of that artifact against the pinned upstream runtime
JARs printed `0`, `0` and `5` for no arguments, one empty argument and
the specified whitespace and Unicode inputs.

The pinned upstream application now passes all three stock JDK 25 launches.
A second packaged application preserves each argument through a saved local,
helper parameter and result. The first review found regressions in existing
String sequence programs. The revised implementation keeps their existing
carrier and converts upstream arguments when they enter those sequence
operations. Frozen candidate 3 passed all 700 tests in 629.139 seconds.
The ballot tally above follows this closure.
[Implementation and stock-tool verification](docs/history/r4-gate-audit.md#2026-11-30-upstream-command-line-word-counter)
[CLI commands](docs/usage/jvm-execution.md#count-words-in-command-line-arguments)
[Validation and timing](docs/history/development-feedback.md#word-counter-candidate-3)
[Approval and closure](docs/history/r4-gate-audit.md#word-counter-round-2-approval-and-closure)

Updated 2026-12-01. **Twelve bootstrap milestones are closed.** The label
printer uses upstream String iteration both directly and through a
`{Character*}` parameter. Round 3 approved the frozen candidate after
all 698 tests passed in 625.168 seconds on JDK 25 with the pinned JARs.
[Approval and closure](docs/history/r4-gate-audit.md#string-traversal-round-3-approval-and-closure)
[Validation and timing](docs/history/development-feedback.md#isolated-checkout-clean-completion)

**The upstream 1.3.4-SNAPSHOT range application milestone
is closed after independent round 3 approval.** The original application
ran against the supplied bootstrap JARs on JDK 25. Candidate 4's clean suite
passed all 696 cases in 608.527 seconds, below the 630-second limit.
[Validation and timing](docs/history/development-feedback.md#2026-11-29-upstream-134-range-application)
[Approval and closure](docs/history/r4-gate-audit.md#round-3-approval-and-closure)
**The upstream Iterable argument milestone is closed after independent
round 5 approval.** Empty input and a user-defined iterable run through
the same checked `show` body. Candidate 5 passed all 696 tests in
619.756 seconds, below the 630-second limit.
[Milestone evidence](docs/history/r4-gate-audit.md#upstream-empty-and-source-defined-iteration)
[Validation and timing](docs/history/development-feedback.md#2026-11-29-upstream-empty-and-source-defined-iterable-application)
[Approval and closure](docs/history/r4-gate-audit.md#iterable-round-5-approval-and-closure)
The previous library-build batch stopped at M236.26 (`4c776f4`). Its results
remain available below. Its open tranches are off the active schedule.

Read [AGENTS.md](AGENTS.md) for the project contract and [README.md](README.md)
for the quick start. This file contains current status, next action and open
decisions. Detailed contracts stay in specs; dated evidence stays in
[docs/history/](docs/history/README.md). Read only the records relevant to the task.

<a id="proposed-next-milestone--print-a-label-one-character-per-line"></a>

## Eighth milestone — use String as an Iterable of Character

Compile an import-free `demo` application with both of these ordinary
Ceylon helpers.

```ceylon
void printLabel(String label) {
    for (letter in label) {
        print(letter);
    }
}

void printCharacters({Character*} characters) {
    for (letter in characters) {
        print(letter);
    }
}

void printBoth(String label) {
    printLabel(label);
    printCharacters(label);
}
```

**Acceptance.** Invoke both paths with `"Fenix"`, `""` and `"A😀B"`
through the public compile CLI. Compile and package the emitted Java with
stock JDK 25, then launch with the application and the three pinned
1.3.4-SNAPSHOT JARs. Require exit 0. Each path prints five lines for
`Fenix`, zero for the empty label and three for `A😀B`, with the
supplementary character on its own line. Follow the
[classpath procedure](docs/usage/jvm-execution.md#run-the-upstream-range-application).

**Implementation and review.** Adapt the checked String's Java String
carrier to the upstream Iterable wherever these application paths need it.
Use the runtime's String boxing and common iterator, next and finished
operations. Remove duplicate character-loop lowering after tracing the
retained Float parser input and StringBuilder callers. Preserve their
runtime representations and record a concrete caller for any remaining
specialized path. The independent reviewer inspects emitted Java, varies
the input with a saved String and checks existing range and source-defined
Iterable behavior. A change to typechecking requires a separate user
decision. The [baseline and dependency trace](docs/history/r4-gate-audit.md#checked-string-traversal-investigation)
record the two lowering failures.

**Closed after independent round 3 approval.** The application and all
698 tests passed. A byte-identical replica outside the active editor
workspace completed the clean run in 625.168 seconds.
[Implementation and reproduction](docs/history/r4-gate-audit.md#2026-11-30-upstream-string-traversal)
[CLI commands](docs/usage/jvm-execution.md#traverse-a-string-as-an-iterable-of-character)
[Validation and timing](docs/history/development-feedback.md#isolated-checkout-clean-completion)
[Approval and closure](docs/history/r4-gate-audit.md#string-traversal-round-3-approval-and-closure)

## Seventh milestone — pass an upstream range through an application

Use one milestone for the complete application. Local storage, parameters,
returns and iteration are ordinary ways of using the same checked value.
They belong in the same deliverable. The user-visible outcome is that
extracting a range into a variable or function preserves program behavior.

The unchanged `run.ceylon` in `module demo "1" {}` compiles through the
public Fenix CLI.

```ceylon
Range<Integer> route(Integer first, Integer last) => first..last;

void reportStops(Range<Integer> floors) {
    for (floor in floors[1..3]) {
        print(floor);
    }
}

shared void run() {
    value outbound = route(9, 5);
    reportStops(outbound);
    reportStops(route(5, 9));
}
```

**Acceptance.** Run the generated application on stock JDK 25 with the three
pinned upstream JARs. Require exit 0 and six lines in order, `8 7 6 6 7 8`.
Also exercise the direct-expression, saved-local and function-parameter forms
from the review. Each must print `8 7 6` on the descending route. Inspect the
emitted Java to verify that the produced upstream range travels through the
return, local and parameter to the shared slice and iterator calls. Use the
existing [CLI and classpath procedure](docs/usage/jvm-execution.md#run-the-upstream-range-application).

**Pruning.** Replace the restriction that selects upstream slicing only when
the receiver has direct span-construction syntax. Trace the range representation
through the relevant declaration and expression paths. Remove superseded
recognition and projection code as existing callers migrate. Record a specific
live caller for any targeted branch or product still required. The previous
[pruning table](#product-code-to-prune) identifies wider range and Float slice
dependencies.

The [before and after results](docs/history/r4-gate-audit.md#2026-11-30-upstream-integer-range-transport)
record the existing Iterable program, the three probes and this application.
Round 5 accepted the output, shared emitted slice, private carrier controls,
and the runtime growth investigation. Further range operators can wait until
a program needs them.

## First milestone — transpile the 1.3.4 range application

Use the three JARs built from `ceylon-eclipse` revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The language, common and model
JARs are explicit local inputs. A copy is staged under
`build/bootstrap/060c4faecb/lib/`, which Gradle clean can erase. Keep a copy
outside the build tree for clean validation. Verify the hashes of the supplied
JARs. The JDK 8/Ant record establishes their origin. Fenix transpilation,
Java compilation and application execution use JDK 25.
[Bootstrap build and reference run](docs/history/r4-gate-audit.md#2026-11-29-upstream-134-bootstrap)

Use the upstream probe unchanged. Its module descriptor is `module demo "1" {}`
and its `run.ceylon` is:

```ceylon
void show({Object*} values) {
    for (item in values) {
        print(item);
    }
}
shared void run() {
    show(1..3);
    show('a'..'c');
}
```

1. Put the probe under the ordinary CLI's test fixtures. Capture the current
   Fenix result, then typecheck the source and transpile it through the public
   compile entry point. Keep the language and typechecker semantics intact.
   If the descriptor needs CLI support, keep that work local to the supplied
   source module and entry point.
2. Emit Java that constructs both ranges through the upstream range factory,
   with the appropriate element descriptors. Compile one body for `show` that
   obtains an iterator from its argument, calls `next()` and stops on the
   upstream `finished` singleton. Bind printing to the checked operation.
3. Compile the emitted Java with stock JDK 25 and launch a fresh JVM with the
   application and the three bootstrap JARs on its classpath. Require exit 0
   and exactly six output lines, in order: `1`, `2`, `3`, `a`, `b`, `c`.
   Inspect the generated Java and application artifact to confirm that both
   calls use the shared loop and the language classes come from the supplied
   JAR. Record the CLI, javac and launch commands and the pruning outcome.
   Follow the [existing validation workflow](docs/usage/development-feedback.md).

### Product code to prune

| When | Removal and evidence |
| --- | --- |
| Completed in the first milestone | Replaced the linked Character iteration branch and its special-purpose iterator recognition with ordinary `Iterable` dispatch. The existing linked Character loop and explicit cursor passed alongside the probe. Removed `LinkedCharacterSpan`. |
| Formatter and mixed Float | The third milestone removed `CharacterSpanRuntimeProduct` and its build, verification and lowering references. Upstream-backed source libraries use a typed upstream range. Retained slices adapt the actual upstream cursor at the incompatible iteration boundary. |
| In progress for the wider range implementation | The fourth milestone moves scalar reads of directly constructed Integer spans to upstream, and the sixth shares inclusive slice lowering. The seventh carries upstream Integer ranges through application declarations and removes direct-span recognition at linked slicing and indexing. `PublicRangeProduct` still installs `PublicRangeSources` for retained indexes, slices and materialization callers. Delete templates and allocation records as their callers migrate. The whole product can be deleted once its last caller, including the Iterable companion and materialization builders, has migrated or its build mode has been retired. |
| When retiring an intermediate build mode | Move its Ceylon behavior tests to the supported runtime, then remove the mode, its packaging-only checks and code with no remaining caller. For example, `--float-direct` and the mixed Float build both use `FloatDirectRuntimeProduct.slots()`. Removing the flag alone leaves a live caller. |

[First application and pruning evidence](docs/history/r4-gate-audit.md#fenix-application-and-pruning)

### After the first application

Extend the ordinary transpiler one capability at a time. Choose each capability
from failures in upstream examples, independently written programs and unchanged
language-module bodies. Track which programs typecheck, compile and run with
the expected behavior. Use the bootstrap library for runtime functionality as
compiler coverage grows. The eventual library milestone is to rebuild and
qualify the upstream implementations with Fenix, preserving the Ceylon source
wherever practical. A durable distribution location for the bootstrap JARs is open.

## Second milestone — upstream Iterable arguments

Compile the unchanged range application and the same-package
`iteration.ceylon` source through the public CLI using the same verified
bootstrap JARs. The new entry calls both the original range entry and
`show`. The named empty value and empty tuple literal produce no lines
between the markers `100` and `101`. The same stateful producer yields
`7` and `11` on both passes, opening a fresh cursor each time.

The source classes supply their checked state and method bodies. The
upstream runtime supplies the empty singleton, iteration protocol bases
and boxed values. Verify one compiled `show` body for all six calls and
a fresh JDK 25 launch.
[Commands](docs/usage/jvm-execution.md#pass-empty-and-source-defined-iterables)

## Third milestone — remove the formatter Character span product

The checked Float formatter and mixed Float build use the pinned upstream
Character span factory and cursor. The upstream-backed `FormatterInputs`
library exposes `Range<Character>` and `Iterator<Character>` through its
public methods. The original formatter and consumer sources, upstream
ownership and retained registered range behavior passed validation.
Independent round 2 approved the milestone after all 696 clean cases
passed in 568.122 seconds. The Character span product and its build,
verification and lowering references are removed.
[Approval and closure](docs/history/r4-gate-audit.md#character-span-round-2-approval-and-closure)
[Validation and timing](docs/history/development-feedback.md#2026-11-30-formatter-character-span-ownership)
[Provisioning and commands](docs/usage/jvm-execution.md#compile-the-upstream-formatter-consumer)

## Fourth milestone — upstream Integer span subscripts

The ordinary CLI now lowers a scalar Integer subscript on a directly
constructed Integer span against the pinned bootstrap runtime. The same
checked descending-span witness runs with the valid offset and both
out-of-bounds offsets. Linked sequence and retained range callers share
the virtual indexed-read lowering. Upstream slices, range transport and
materialization are outside this milestone. **Independent round 1 approved
and closed the milestone.** The clean gate passed all 696 cases in 629.232
seconds. Independent review accepted the matched replays and closed the
timing finding.
[Ownership, scope and reproduction](docs/history/r4-gate-audit.md#2026-11-30-upstream-integer-span-subscripts)
[Validation and timing](docs/history/development-feedback.md#2026-11-30-upstream-integer-span-subscripts)
[Approval and closure](docs/history/r4-gate-audit.md#integer-span-subscript-round-1-approval-and-closure)

## Fifth milestone — upstream measured Integer range subscripts

The ordinary CLI now uses the pinned measure factory when an immutable
local Integer measure is consumed through exact Range guards in
single-condition `if` statements and each
guarded value is used only for a scalar Integer subscript. The checked
hit, both misses and the empty case produce `5`, `-7`, `-7`, and
`-8`. Other measure consumers retain their existing lowering, including
different uses of the same saved measure. The clean gate passed all
696 cases in 607.074 seconds. **Independent round 1 approved and closed
the milestone.**
[Ownership and reproduction](docs/history/r4-gate-audit.md#2026-11-30-upstream-measured-integer-range-subscripts)
[Validation and timing](docs/history/development-feedback.md#2026-11-30-upstream-measured-integer-range-subscripts)
[Approval and closure](docs/history/r4-gate-audit.md#measured-integer-range-subscript-round-1-approval-and-closure)

## Sixth milestone — upstream inclusive Integer span slices

The ordinary CLI routes `[from..to]` on a directly constructed Integer
span to the pinned runtime. Forward and reversed bounds preserve the
span's order and include both endpoints. The checked slice reaches
ordinary Ceylon iteration, using the iterable result from the pinned
runtime. Registered range slice callers share the linked lowering
and their existing slots remain live. Round 1 found that private
sequence operations could reach javac on a linked result. The repair
restores the located refusals for private operations and sequence
guards. The admitted iteration route remains available. **Independent
round 2 approved and closed the milestone.** Clean validation passed
all 696 cases on the repaired inputs in 547.515 seconds.
[Ownership and reproduction](docs/history/r4-gate-audit.md#2026-11-30-upstream-inclusive-integer-span-slices)
[Validation and timing](docs/history/development-feedback.md#2026-11-30-upstream-inclusive-integer-span-slices)
[Review and repair](docs/history/r4-gate-audit.md#inclusive-integer-span-slice-review-round-1-and-repair)
[Approval and closure](docs/history/r4-gate-audit.md#inclusive-integer-span-slice-round-2-approval-and-closure)

## R4 progress

The following sections record the earlier source-built library roadmap and its
evidence. At the 2026-11-28 checkpoint, M1–M235 were closed after independent
review. M10 closure covered spec 010's direct scalar-getter scope. M11 covered
spec 011's single-parent interface chain. M12 covered spec 012's bounded
scalar/text scope with its P2 fix verified. M236.1–M236.11, M237.1–M237.9 and
M238.1–M238.8 were closed with their wider envelopes still open.

R4.1 is complete and R4.2–R4.4 remain open. The rows follow the order in which
whole-library results can be demonstrated. Individual source families can
advance through several rows in one batch, as Float did.

| Substage | Current progress | Whole-library completion evidence |
| --- | --- | --- |
| **R4.1 — Select and typecheck JVM sources** | Complete after independent review of M222. The trusted JVM frontend verifies all seven descriptors and 257 source digests and checks all 223 declaration units cleanly. | The trusted frontend processes the descriptors, selects JVM bodies and Java counterparts, and checks the complete selection using real JDK signatures. [M222 closure](docs/history/milestone-222-complete-jvm-library-frontend.md#2026-11-26-closure-and-batch-reassessment) |
| **R4.2 — Compile and link the mixed library** | Partial. M223 links the checked `identityHash` and `infinity` branches from the verified export. M224 links selected JVM `Contextual` and resource protocols with a separate Java consumer. M225–M226 link both checked Category membership defaults to native String and back to native membership through the formal virtual call. M227–M229 link native nullable Integer Array storage, live List tails, snapshot and checked sequence views, and the original Iterable materialization for a separately compiled finite Ceylon producer. M230 composes virtual map and that materialization through the inherited collect body with an explicit nullable Integer result descriptor. M231 links the three native-backed ArraySequence slice refinements through a guarded Sequence caller. M232 links the original Sequence span default and the ArraySequence, Subsequence and Reverse implementations. M233 links all six original JVM operatingSystem getters and the selected process.propertyValue body. M234 regenerates all eight original primitive-array sources and links their selected native outer owners. M235 links the checked NativeMap and NativeDeque JVM bodies and their reified BaseIterable and BaseIterator paths. M236.1 adds checked JVM owner allocation and shorthand attribution, and links the original rethrow and Variance bodies with the native Util delegate. M237.1 verifies the native source catalog and compiles the 14 original Java getter and capture helpers. M236.2 emits four checked generic interfaces with runtime-retained metadata and restores Array's indexed mutator refinement. M237.2 compiles all 64 original Java metadata definitions and reconciles their source and class hashes. M236.3 emits the original Boolean stream any, every and count bodies through shared checked loop lowering. M238.1 registers a verified descriptor-bearing runtime JAR or exact expanded directory and defines language classes from its snapshot. M237.3 links all eight original Java-boxed primitive-array factories to live native Array storage with copied slices and sequences. M238.2 builds the registered descriptor runtime with the original model classes and materializes a loader-local semantic graph. M238.3 applies the actual Character and Singleton<Character> instance descriptors to their canonical checked declarations in that graph. M237.4 links five Ceylon-boxed native Array views and the scalar owners they use. M238.4 builds all seven checked descriptor classfiles and initializes the registered graph from their binary annotations. M236.4 emits the five checked annotation protocols and links the original native AnnotationBearing interface. M237.5 compiles all eight primitive wrapper families and links their live iterable views and snapshot materialization. M236.5a and M236.5b emit all 17 original numeric and ordering units and link separately compiled generic Ceylon forwarders to the checked arithmetic and extrema holders. M237.6 links complete native Float and its checked parser and formatter into the same selected mixed runtime as the live arrays and checked numeric protocols. M236.6 links the five checked type protocols and original typeLiteral to a registered semantic Nothing type and its checked singleton. M237.7 links the original checked Integer parser, its native forwarders and the nullable String first getter into the selected mixed runtime. M237.8 compiles complete native Integer with checked formatting and the generic lazy Iterable.follow default alongside native Float and the numeric protocols. M236.7 links checked Entry, Applicable, Variance and TypeArgument to the real reified Tuple and original registered metamodel inputs, with native Integer rendering and optional reads. M238.5 builds the selected mixed numeric, collection and registered metamodel runtime together from one verified source export with one javac invocation. M237.9 links checked Map and Correspondence lookup and Collection defaults to the complete native InternalMap, with independently compiled Ceylon callers. M236.8 indexes the complete checked source selection and uses one dependency allocation for the 17 ordering and numeric units and their 29 JVM owners. M236.9 links the original eager Summary, both map factory arities and Map.clone through shared checked allocation and the native Array size constructor. M236.10 links the original live Map and Correspondence keys, checked Set factories and protocol, and generic identity through the registered mixed runtime. M238.6 links the whole original modules holder and native Module, Package and Import declarations to the installed graph and checked reference snapshots. M238.7 links checked registered class declaration literals and native type parameter wrappers to both original Metamodel argument maps and separately compiled Map and Correspondence callers. M236.11 links the original live Map items view, reference-preserving Collection snapshots and both native Generic list helpers to actual registered maps. M238.8 links the original applied InterfaceImpl for registered Iterator<Nothing>, its four native Generic getters and semantic Type relations. M238.9 links the original applied Class dispatcher for registered Character and Singleton, including native positional and named validation, stored argument spread and checked Class variance. M236.12 links six original checked Iterable defaults and both whole native reference-array wrappers, and restores the registered module and import traversals. M238.10 links the original registered open class, interface and variable producers to canonical parameters and checked substituted ancestors. M239.1 makes the checked owner allocator stage the finalized Iterable and both whole native reference wrappers into the same verified mixed build. M236.13 links four original checked Iterable cardinality defaults, native ConstantIterable and LazyIterable, and fully supplied String.split with native token traversal. M239.2 reconciles the full checked selection and native catalog against allocation receipts for the verified Iterable lineage while preserving the selected archive. M236.14 links 19 original native Array, String and Tuple forwarders and their three accessors to nine receiver-explicit checked Iterable defaults. M236.15 shares three original checked Correspondence defaults across the six native Array and String forwarders and previously registered public callers. M236.16 links the checked SearchableList fixed-index defaults to native Array and String refinements, their registered callers and the verified receiver-explicit companion. M236.17 links checked first and last inclusion and includes to the native Array and String overloads and exact registered Integer measure traversal. M237.10 builds whole native AssertionError and printStackTrace and adapted-whole Exception with the existing JVM Throwable mapping, genuine callbacks and both registered runtime forms. M236.18 links original checked Iterable filter, select, skipWhile and takeWhile to native String, Tuple and Array refinements and preserves ordinary private producers. M236.19 links original checked indexed, paired, interpose and by views, scoped first and last, and the native Array view used by the complete String constructor. M236.20 links original checked nested and chained Iterable producers, expand, cycled and native Array, String and Tuple forwarders. M236.21 links the original checked fold, scan and max bodies with eight native forwarders, including Tuple.fold and Tuple.scan. Native Tuple.max remains open. M236.22 links the checked distinct, tabulate, group and Map.mapItems bodies, their native Array, String and Tuple dispatch, and genuine registered applied keys. M236.23 links checked partition, Iterable.sort and Sequence.sort with their original native Array, String and Tuple dispatch, stable sorting and authenticated materialization receipts. M236.24 links source-backed Range, Measure and Span, native indexes and String keys, and checked ordinary and separate case and slice callers. M236.25 links checked fixed-arity argument spread and apply, original native unflatten and shared Util dispatch through ordinary and separate callers. M236.26 adds true variadic callable dispatch with retained public Sequential and Tuple suffix slicing, preserving the earlier callable and Class profiles. Wider collection, native Java, generated Ceylon and runtime support linkage remain open. | The selected original bodies, native Java implementations, generated support and required resources build together from source. [M236.26 closure](docs/history/milestone-236-26-checked-variadic-arguments.md#2026-11-29-closure) · [M236.25 closure](docs/history/milestone-236-25-checked-callable-argument-sequences.md#2026-11-29-closure) · [M236.24 closure](docs/history/milestone-236-24-checked-public-index-ranges.md#2026-11-29-closure) · [M236.23 closure](docs/history/milestone-236-23-checked-partition-sort-materialization.md#2026-11-29-closure) · [M236.22 closure](docs/history/milestone-236-22-checked-iterable-distinct-group-tabulate.md#2026-11-29-closure) · [M236.21 closure](docs/history/milestone-236-21-checked-iterable-accumulators.md#2026-11-29-closure) · [M236.20 closure](docs/history/milestone-236-20-checked-iterable-nested-producers.md#2026-11-29-closure) · [M236.19 closure](docs/history/milestone-236-19-checked-iterable-indexed-paired-interpose-by.md#2026-11-29-closure) · [M236.18 closure](docs/history/milestone-236-18-checked-iterable-predicate-streams.md#2026-11-29-closure) · [M237.10 closure](docs/history/milestone-237-10-complete-native-exceptions-and-stack-traces.md#2026-11-28-closure) · [M236.17 closure](docs/history/milestone-236-17-checked-searchable-list-inclusion-ranges.md#2026-11-28-closure) · [M236.16 closure](docs/history/milestone-236-16-checked-searchable-list-includes-at.md#2026-11-28-closure) · [M236.15 closure](docs/history/milestone-236-15-checked-correspondence-companion-dispatch.md#2026-11-28-closure) · [M236.14 closure](docs/history/milestone-236-14-checked-iterable-companion-dispatch.md#2026-11-28-closure) · [M239.2 closure](docs/history/milestone-239-2-complete-target-allocation-accounting.md#2026-11-28-closure) · [M236.13 closure](docs/history/milestone-236-13-checked-iterable-cardinality.md#2026-11-28-closure) · [M239.1 closure](docs/history/milestone-239-1-registered-mixed-source-allocation.md#2026-11-28-closure) · [M238.10 closure](docs/history/milestone-238-10-registered-open-nominal-types.md#2026-11-28-closure) · [M236.12 closure](docs/history/milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-closure) · [M238.9 closure](docs/history/milestone-238-9-registered-applied-class.md#2026-11-28-closure) · [M238.8 closure](docs/history/milestone-238-8-registered-applied-interface.md#2026-11-28-closure) · [M236.11 closure](docs/history/milestone-236-11-checked-map-items-and-generic-lists.md#2026-11-28-closure) · [M238.7 closure](docs/history/milestone-238-7-registered-type-parameter-maps.md#2026-11-27-closure) · [M238.6 closure](docs/history/milestone-238-6-registered-declaration-containers.md#2026-11-27-closure) · [M236.10 closure](docs/history/milestone-236-10-checked-key-views-and-set.md#2026-11-27-closure) · [M236.9 closure](docs/history/milestone-236-9-checked-summary-map.md#2026-11-27-closure) · [M236.8 closure](docs/history/milestone-236-8-checked-owner-dependency-graph.md#2026-11-27-closure) · [M237.9 closure](docs/history/milestone-237-9-checked-internal-map.md#2026-11-27-closure) · [M238.5 closure](docs/history/milestone-238-5-registered-mixed-source-integration.md#2026-11-27-closure) · [M236.7 closure](docs/history/milestone-236-7-checked-entry-tuple-metamodel-inputs.md#2026-11-27-closure) · [M237.8 closure](docs/history/milestone-237-8-mixed-complete-integer.md#2026-11-27-closure) · [M237.7 closure](docs/history/milestone-237-7-checked-parse-integer.md#2026-11-27-closure) · [M236.6 closure](docs/history/milestone-236-6-checked-type-metamodel-protocols.md#2026-11-27-closure) · [M237.6 closure](docs/history/milestone-237-6-mixed-complete-float.md#2026-11-27-closure) · [M236.5b closure](docs/history/milestone-236-5b-checked-numeric-protocols.md#2026-11-27-closure) · [M236.5a closure](docs/history/milestone-236-5a-checked-ordering.md#2026-11-27-closure) · [M237.5 closure](docs/history/milestone-237-5-full-primitive-wrapper-iterables.md#2026-11-27-closure) · [M236.4 closure](docs/history/milestone-236-4-checked-annotation-protocols.md#2026-11-27-closure) · [M238.4 closure](docs/history/milestone-238-4-binary-runtime-descriptors.md#2026-11-27-closure) · [M237.4 closure](docs/history/milestone-237-4-native-ceylon-boxed-array-views.md#2026-11-27-closure) · [M238.3 closure](docs/history/milestone-238-3-registered-nominal-type-model.md#2026-11-27-closure) · [M238.2 closure](docs/history/milestone-238-2-explicit-runtime-model-graph.md#2026-11-27-closure) · [M237.3 closure](docs/history/milestone-237-3-native-primitive-array-views.md#2026-11-27-closure) · [M238.1 closure](docs/history/milestone-238-1-explicit-runtime-registration.md#2026-11-27-closure) · [M236.3 closure](docs/history/milestone-236-3-checked-boolean-stream-holders.md#2026-11-27-closure) · [M237.2 closure](docs/history/milestone-237-2-native-metadata-foundation.md#2026-11-27-closure) · [M236.2 closure](docs/history/milestone-236-2-checked-generic-interfaces.md#2026-11-27-closure) · [M237.1 closure](docs/history/milestone-237-1-native-source-foundation.md#2026-11-27-closure) · [M236.1 closure](docs/history/milestone-236-1-checked-emission-foundation.md#2026-11-27-closure) · [M235 closure](docs/history/milestone-235-selected-serialization-helpers.md#2026-11-27-closure) · [M234 closure](docs/history/milestone-234-selected-primitive-array-wrappers.md#2026-11-27-closure) · [M233 closure](docs/history/milestone-233-selected-operating-system.md#2026-11-27-closure) · [M232 closure](docs/history/milestone-232-selected-sequence-view-spans.md#2026-11-27-closure) · [M231 closure](docs/history/milestone-231-selected-array-sequence-slices.md#2026-11-27-closure) · [M230 closure](docs/history/milestone-230-selected-iterable-collect.md#2026-11-27-closure) · [M229 and batch closure](docs/history/milestone-229-selected-iterable-sequence.md#2026-11-26-closure-and-batch-reassessment) · [M225 and batch closure](docs/history/milestone-225-selected-string-contains-every.md#2026-11-26-closure-and-batch-reassessment) · [M224 closure](docs/history/milestone-224-selected-contextual.md#2026-11-26-closure) · [M223 closure](docs/history/milestone-223-selected-jvm-leaves.md#2026-11-26-closure) · [M219 closure](docs/history/milestone-219-complete-float-witness-replay.md#2026-11-26-closure) |
| **R4.3 — Reconcile the artifact with the target inventory** | Verified for the M219 slice of 114 classes and 46 resources. The M237.4 selected product separately accounts for 205 classes and 45 resources after the Ceylon-boxed views and scalar-owner slice, with 24 explicitly deferred primitive-array helpers. Whole-target reconciliation is open. | Every required class and resource is accounted for, payload hashes and ABI checks pass, and all temporary R4 omissions are resolved. [Target inventory](docs/history/r4-inventory.md) · [M235 checkpoint](docs/history/r4-inventory.md#2026-11-27-m235-selected-mixed-build-checkpoint) · [M237.1 inventory](docs/history/r4-inventory.md#2026-11-27-m2371-native-source-checkpoint) · [M237.1 index evidence](docs/history/milestone-237-1-native-source-foundation.md#2026-11-27-reproducible-selected-product) · [M237.3 index evidence](docs/history/milestone-237-3-native-primitive-array-views.md#2026-11-27-reproducible-selected-product) |
| **R4.4 — Rebuild and replay the complete artifact** | Verified for the M219 slice, with two matching source-only rebuilds and 16 relocated launches. M237.1 separately reproduced its selected product, all eight full generated wrapper sources and all 14 standalone helper classes, then replayed the helper observer and preceding bounded callers. Replay on the complete artifact is open. | Independent source-only rebuilds reproduce the reconciled runtime, and both scalar and combined witnesses pass against it after relocation. [M219 replay](docs/history/milestone-219-complete-float-witness-replay.md#2026-11-26-closure) · [M237.1 replay](docs/history/milestone-237-1-native-source-foundation.md#2026-11-27-relocated-replay-and-compatibility) |

At each R4 batch reassessment, update the affected rows with the source
families or capabilities completed, what remains, and the dated evidence.
Use a fraction only when the total is defined and the numerator and denominator
measure the same thing. The [R4 contract](specs/language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)
covers the metadata and local linkage needed for this build and replay.
Full reflection, process, resources, services, registration and serialization
behavior are tracked under [R5](specs/language-library-reuse-report.md#r5--complete-metamodel-processresourcesservices-and-serialization-behavior).

### R4.1 source checklist

At M219, 210 of 223 non-descriptor units passed the whole-library JVM semantic
probe. The following 13 original files under `language/src/ceylon/language/`
accounted for all 157 diagnostics. Tick a file when the trusted library frontend
selects its original JVM implementation and checks the whole unit without errors
in the library source set. Link the dated result beside the tick. Existing
execution evidence for narrower paths is recorded inline. [Probe and per-file counts](docs/history/r4-gate-audit.md#native-semantic-probe)

- [x] `Contextual.ceylon` — Whole unit checks with generic `ThreadLocal<Element>`. [M221 evidence](docs/history/milestone-221-generic-java-platform-types.md#whole-unit-results)
- [x] `process.ceylon` — Whole unit checks with Java stream fields, reader constructors and the declared IOException. [M222 evidence](docs/history/milestone-222-complete-jvm-library-frontend.md#whole-unit-results)
- [x] `StringTokens.ceylon` — Whole unit checks with Java String construction, Ceylon text bridges and Character operations. [M222 evidence](docs/history/milestone-222-complete-jvm-library-frontend.md#whole-unit-results)
- [x] `serialization/NativeMap.ceylon` — Whole unit checks with generic `HashMap<Key,Element>` and separate key and value iterators. [M221 evidence](docs/history/milestone-221-generic-java-platform-types.md#whole-unit-results)
- [x] `serialization/NativeDeque.ceylon` — Whole unit checks with the generic `ArrayDeque` to `Deque` relationship and inherited `empty`. [M221 evidence](docs/history/milestone-221-generic-java-platform-types.md#whole-unit-results)
- [x] `operatingSystem.ceylon` — Whole unit checks with `System.lineSeparator()`. [M220 evidence](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#whole-unit-results)
- [x] `StringBuilder.ceylon` — Whole unit checks with distinct String and character-array builder overloads. [M222 evidence](docs/history/milestone-222-complete-jvm-library-frontend.md#whole-unit-results)
- [x] `runtime.ceylon` — Whole unit checks with Java numeric wrappers, Math and System. [M222 evidence](docs/history/milestone-222-complete-jvm-library-frontend.md#whole-unit-results)
- [x] `system.ceylon` — Whole unit checks with Java System, charset, locale and time-zone APIs. [M222 evidence](docs/history/milestone-222-complete-jvm-library-frontend.md#whole-unit-results)
- [x] `identityHash.ceylon` — Whole unit checks with `System.identityHashCode(Object)`. [M220 evidence](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#whole-unit-results)
- [x] `infinity.ceylon` — Whole unit checks with `Double.POSITIVE_INFINITY`. [M220 evidence](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#whole-unit-results)
- [x] `parseFloat.ceylon` — Whole unit checks with `Double.parseDouble(String)`. [M220 evidence](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#whole-unit-results)
- [x] `formatFloat.ceylon` — Whole unit checks with `Math.log10(double)`. [M220 evidence](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#whole-unit-results)

Whole-library selection also has three checks outside that 13-file count:

- [x] Process the original `module.ceylon` and all six `package.ceylon` descriptors, including package visibility and the module's JVM import. [M220 evidence](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#descriptor-and-source-selection)
- [x] Verify common declarations, nested JVM branches and Java counterpart selection against the pinned source inventory. [M220 evidence](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#descriptor-and-source-selection)
- [x] The descriptor-aware frontend checks all 223 declaration units with real JDK signatures. Ordinary application admission and diagnostics match before and after. [M222 evidence](docs/history/milestone-222-complete-jvm-library-frontend.md#whole-unit-results)

### Approved R4.1 batch — M220–M222

Approved 2026-11-26 against the M219 baseline. The batch covers investigation,
implementation, independent review and local closure commits for the following
frontend capabilities. Checklist credit requires dated whole-unit evidence in
the trusted library source set.

| Milestone | Compiler capability | Expected checklist closures |
| --- | --- | --- |
| **M220** | Descriptor-aware selection and trusted static Java members | Seven module/package descriptors, common declarations, nested JVM branches and Java counterpart selection. Whole units: `identityHash.ceylon`, `infinity.ceylon`, `operatingSystem.ceylon`, `parseFloat.ceylon`, `formatFloat.ceylon`. |
| **M221** | Generic Java types, constructors, inherited members and iterator results | `Contextual.ceylon`, `serialization/NativeMap.ceylon`, `serialization/NativeDeque.ceylon`. |
| **M222** | Java overloads, conversions, exception types and complete frontend verification | `StringTokens.ceylon`, `StringBuilder.ceylon`, `process.ceylon`, `runtime.ceylon`, `system.ceylon`. Complete descriptor-aware JVM check with real JDK signatures and ordinary application admission. |

M220 closed the descriptor and source selection work and checked the five
static-member units. M221 closed generic Java types, constructors,
inherited members and iterator results for three more units. M222 closed the
remaining five units and independently verified the complete source selection.
The batch is closed with all R4.1 checklist items complete.
[Batch closure](docs/history/milestone-222-complete-jvm-library-frontend.md#2026-11-26-closure-and-batch-reassessment)

### Approved R4.2 batch — M223–M225

Approved 2026-11-26 against M222 and closed after independent review.
At approval, the frontend checked 223 units with zero
diagnostics from 257 pinned streams. A separate builder probe reproduced the
M219 JAR with 114 classes and 46 resources. The mixed builder then chose
its inputs independently of the verified frontend selection.

| Milestone | Compiler capability | Build and linkage gap |
| --- | --- | --- |
| **M223** | Feed checked JVM source selection into mixed emission | Route the existing `identityHash` and `infinity` emitters through verified selection and account for the remaining omissions. Preserve the established builder entry point and its output. |
| **M224** | Lower generic Java instance calls and nested owners | Link the original JVM `Contextual` body through `ThreadLocal<Element>`, `Using` and `Obtainable`, including callable values and restore/cleanup. |
| **M225** | Link native Java to generated Ceylon | Link native `String.containsEvery` to the original checked `Category.containsEvery` default. Approved after the isolated `String.split` probe exposed the tokenizer discrepancy recorded below. |

The batch closed the [selected JVM leaves](specs/r4-selected-jvm-leaves.md),
[selected JVM Contextual](specs/r4-selected-contextual.md) and
[native String and Category linkage](specs/r4-selected-string-contains-every.md)
scopes. Whole-library compilation and linkage, artifact reconciliation,
and full replay remain open.
[Batch reassessment](docs/history/milestone-225-selected-string-contains-every.md#2026-11-26-closure-and-batch-reassessment)

<a id="approved-r42-batch--m226m228"></a>

### Approved R4.2 batch — M226–M229

Approved 2026-11-26 against M225 (`c79bfb5`) and closed after independent
review. After the M227 probe, the user approved
staging the required List and Sequence tails across M227 and M228, with
original Iterable materialization following in M229. Each increment gets
an independent review and a local closure commit. The batch outcome is a
selected-source collection path from a separately compiled caller through
an original default, native Array construction and a generated sequence
owner. The target inventory counts 230 Ceylon units, 162 Java runtime
candidates and one maintained template. The M225 product index counts 85
classes and 24 resources for its own profile. The M219 replay product has
a different profile. Measure closures by source declaration, implementation
and linkage edge. [Target inventory](docs/history/r4-inventory.md) ·
[M225 product evidence](docs/history/milestone-225-selected-string-contains-every.md#2026-11-26-closure-and-batch-reassessment)

| Milestone | Compiler capability | Closure and runnable evidence |
| --- | --- | --- |
| **M226** | Multiple checked defaults on one native companion | Closed. The original `containsAny` joins `containsEvery` on the same generated companion and native String owner. A relocated Ceylon caller verifies match, miss and empty input. A guarded JVM iterable proves early success before a throwing read alongside M225's early failure. [Closure](docs/history/milestone-226-selected-string-contains-any.md#2026-11-26-closure) |
| **M227** | Native nullable Array storage and live List tail | Closed after independent round 1. A relocated JVM observer exercises the three constructor routes, indexed mutation and the checked live List tail with boxed nullable Integer storage. [Contract](specs/r4-selected-nullable-array.md) · [Closure](docs/history/milestone-227-selected-nullable-array.md#2026-11-26-closure) |
| **M228** | Checked ArraySequence construction, first, tail, view and traversal, and native snapshot | Closed after independent round 2. The relocated observer verifies the native snapshot, checked nested Sequence views, retained element descriptors and bounded take/skip traversal. [Contract](specs/r4-selected-array-sequence.md) · [Closure](docs/history/milestone-228-selected-array-sequence.md#2026-11-26-closure) |
| **M229** | Checked Iterable.sequence() default | Closed after independent round 1. The inherited default on a separately compiled finite Ceylon producer with Null absence goes through the native constructor to checked ArraySequence or canonical Empty. All 694 fresh tests passed in 569.192 seconds. [Contract](specs/r4-selected-iterable-sequence.md) · [Closure](docs/history/milestone-229-selected-iterable-sequence.md#2026-11-26-closure-and-batch-reassessment) |

Use the same verified export and explicit local runtime throughout the
batch. For each increment, attribute the selected declarations, native code,
generated classes and linkage edges in the product records. Compile and
relocate a consumer, inspect its binding and runtime ownership, and retain
previous selected-build and replay coverage. Keep remaining collection slots,
general reification and the preserved tokenizer discrepancy outside this
batch. Establish the first Array storage and descriptor checkpoint before
advancing to Iterable materialization.

Later R4.2 work includes wider collection defaults and refinements, native
owners and wrappers including the eight template outputs, and the mixed
metamodel and serialization support cycle. Resolve metadata, descriptor
and resource obligations against actual consumers using the local artifact
and modern JDK seams. R4.3 then reconciles source attribution and expected
entries against the complete artifact. R4.4 repeats source-only builds and
relocated scalar and combined witnesses. Full behavioral validation for
metamodel, services and serialization follows in R5.

M225's 694-test clean run took 589.185 seconds. Reuse one mixed build and
relocated launch for related witness cases where practical. Apply the clean
offline completion command and runtime growth review to each accepted
production increment. M227's fresh clean run passed all 694 tests in
567.119 seconds and independent round 1 approved the frozen candidate.
M228's corrected linkage and attribution passed independent round 2 and
the fresh clean run passed all 694 tests in 568.860 seconds. M229
closed the staged collection path after independent round 1. Its
clean run took 569.192 seconds with 694 fresh tests. The separate
product and replay evidence establish the bounded batch output.
Whole-library R4.2 linkage, R4.3 inventory reconciliation and R4.4
rebuild and replay remain open.
[Batch closure and reassessment](docs/history/milestone-229-selected-iterable-sequence.md#2026-11-26-closure-and-batch-reassessment) · [Development feedback](docs/usage/development-feedback.md#runtime-growth-review)

### Approved overnight R4.2 batch — M230–M240

Approved 2026-11-26 against M229 (`8194e74`). M230–M235, M236.1, M237.1, M236.2, M237.2, M236.3, M238.1, M237.3, M238.2, M238.3, M237.4, M238.4, M236.4, M237.5, M236.5a, M236.5b, M237.6, M236.6, M237.7, M237.8, M236.7, M238.5, M237.9, M236.8, M236.9, M236.10, M238.6, M238.7, M236.11, M238.8, M238.9, M236.12, M238.10, M239.1, M236.13, M239.2, M236.14, M236.15, M236.16, M236.17, M237.10, M236.18, M236.19, M236.20, M236.21, M236.22, M236.23, M236.24, M236.25 and M236.26 closed after independent review. The user ended the current batch at the M236.26 checkpoint. [M237.5 inventory](docs/history/r4-inventory.md#2026-11-27-m2375-complete-primitive-wrapper-families)
The batch authorizes specification, implementation, independent review and
local closure commits. Resolve in-scope decisions autonomously and report
them at the end, subject to the project rule for changes to the Ceylon-facing
public API. The 630-second suite limit is advisory for this batch only. Run
the full clean suite, record elapsed time and growth, and keep validation
failures and unresolved review findings as closure blockers.

A separately
compiled Ceylon caller should be able to transform a finite producer, materialize
it through the mixed runtime, and slice the resulting sequence through a virtual
call. The batch then targets the complete source-built mixed JVM library.
The M229 selection report already accounts for the checked `map` projection.
Its `sequence` binding admits a bounded inherited nullable-Integer producer, and
the selected ArraySequence projection leaves slicing open.
[M229 contract](specs/r4-selected-iterable-sequence.md) ·
[M229 closure](docs/history/milestone-229-selected-iterable-sequence.md#2026-11-26-closure-and-batch-reassessment)

| Milestone | Compiler capability | What it closes and how to verify it |
| --- | --- | --- |
| **M230** | Generic default composition and reified result transport | Link the original `Iterable.collect<Result>` body through virtual `map` and the selected materialization path. Start with the M229 finite `Absent=Null` producer and a captured mapper returning `Integer?`. Verify ordered results including a mapped null, one mapper invocation per element, and canonical Empty with zero mapper calls for empty input. Inspect the caller and runtime bindings and the descriptor on the mapped stream and result. Probe an input element type distinct from the result type to expose receiver/result descriptor confusion. General reification, non-Null absence and the full Iterable surface remain later work. Closed after independent round 1. [Contract](specs/r4-selected-iterable-collect.md) · [Closure](docs/history/milestone-230-selected-iterable-collect.md#2026-11-27-closure) |
| **M231** | Covariant Sequence refinement and native Array slice linkage | On the nullable-Integer ArraySequence returned by the selected runtime, link the original `ArraySequence.measure`, `spanFrom` and `spanTo` refinements to their native Array slice operations. Probe those exact native dependencies before finalizing scope. Through a Sequence-typed caller, verify interior and clipped slices, empty results, retained nulls and descriptors, and the original receiver identity on the full-range `spanFrom` and `spanTo` branches. Verify virtual ownership and retain the existing snapshot and live-tail regressions. M232 picks up wider sequence-view slicing. Sort and other collection owners remain later work. Closed after independent round 1. [Contract](specs/r4-selected-array-sequence-slices.md) · [Closure](docs/history/milestone-231-selected-array-sequence-slices.md#2026-11-27-closure) |
| **M232** | Sequence view dispatch and index translation | Extend the M231 slice path to the original Sequence and Subsequence span bodies and the reachable reversed view. Verify forward and descending ranges, nested offsets, clipping, empty output and nullable element traversal through a Sequence-typed relocated caller. Trace the exact reverse-view dependencies before freezing the spec. Broader List slicing and sorting remain outside this scope. Closed after independent round 1. [Contract](specs/r4-selected-sequence-view-spans.md) · [Closure](docs/history/milestone-232-selected-sequence-view-spans.md#2026-11-27-closure) |
| **M233** | Checked JVM platform calls and initialization | Link the original JVM operatingSystem owner, building on M220 semantic evidence and the selected static Java call seam. Compare its name, version and line separator with the same JVM's properties and System.lineSeparator(), and verify owner initialization after relocation. Leave process streams and broader system/runtime linkage for a later increment. Closed after independent round 1. [Contract](specs/r4-selected-operating-system.md) · [Closure](docs/history/milestone-233-selected-operating-system.md#2026-11-27-closure) |
| **M234** | Deterministic native wrapper generation | Regenerate all eight primitive-array wrappers from the pinned template and its filter sets, account for the resulting class entries, and link a representative wrapper consumer. Verify all eight signatures and a relocated array construction/read/write path. Trace required metadata and helper imports up front. Broader Java interop and object-array wrappers remain outside this scope. Closed after independent round 1. [Contract](specs/r4-selected-primitive-array-wrappers.md) · [Closure](docs/history/milestone-234-selected-primitive-array-wrappers.md#2026-11-27-closure) |
| **M235** | Generic Java-backed serialization helpers | Link the original JVM bodies of serialization/NativeMap.ceylon and NativeDeque.ceylon against real HashMap and ArrayDeque/Deque owners. Exercise their actual map lookup and key/value iteration and deque ordering and empty behavior through a package-local observer after relocation. Full graph serialization and the metamodel cycle remain later work. Closed after independent round 1. [Contract](specs/r4-selected-serialization-helpers.md) · [Closure](docs/history/milestone-235-selected-serialization-helpers.md#2026-11-27-closure) |
| **M236** | Complete selected Ceylon emission | Use the verified export to drive the remaining checked declarations and JVM bodies into emission. Close outstanding collection owners and refinements, environment and text bodies, and generated annotation, holder and descriptor code. Track every selected declaration as emitted, represented by a verified native counterpart, or blocked on a named mixed-support edge. Exercise representative newly emitted bodies through a separate caller. |
| **M237** | Native Java closure and build-time generation | Compile the remaining required native owners, helpers and wrappers with standard javac against the emitted declarations and generated wrappers. Account for each runtime candidate by inclusion, documented replacement or established exclusion. Verify native-to-generated and generated-to-native linkage with separate consumers. Carry forward only explicit cycle edges assigned to M238. |
| **M238** | Mixed bootstrap cycle, metadata and local registration | Close the generated Ceylon and Java dependency cycle across reification, metamodel and serialization. Supply the required metadata and resources, explicit local registration and modern JDK reader seams. Verify representative generated-to-native-to-generated operations and a local registration lookup against the linked product. Exhaustive reflection and graph behavior remain R5. |
| **M239** | Full-target build integration | Make the verified complete selection build as one source-only mixed library with pinned inputs and standard javac. Check the build inputs and output for unresolved declarations, missing linkage, and temporary R4.2 omissions. Run the probe with explicit local inputs and without a seed binary, sibling checkout or legacy infrastructure. |
| **M240** | R4.2 exit validation | Freeze the full-target inputs, build offline, and compile and run separate scalar and combined consumers against the relocated product. Cover native and generated owners, boxed equality, descriptors, defaults, captured callable mapping, canonical Finished and representative metadata/support linkage. Close R4.2 only after independent review confirms complete mixed compilation and linkage and the clean suite passes. Record any timing excess under the batch override. |

Run M230–M232 in dependency order. M233–M235 are separate capability
checkpoints. At handoff, confirm actual support dependencies and use the next
runnable in-scope milestone if a candidate's investigation exposes a material
prerequisite. Preserve any active candidate before advancing. Reassess the complete-build route after M235.
Treat M236–M238 as capability envelopes and split a checkpoint if its probe
finds independently verifiable prerequisites. Keep M239 and M240 after the
required support closes. Stop on verified R4.2 closure or when no approved
milestone can advance. Record any scope decision needed.
Each increment uses the verified
export and one explicit local runtime, attributes new source and binding rows,
and runs a separately compiled consumer after relocation. Retain existing
selected and scalar coverage, including the distinct M219 replay profile.
Use the clean offline completion command, independent review and local closure
per approved milestone. Compare runtime growth with the preceding run and M229
(694 fresh tests, 569.192 seconds). Report any excess over 630 seconds. Reuse mixed
build and launch setup across related assertions where practical.
[Development feedback](docs/usage/development-feedback.md#runtime-growth-review)

#### 2026-11-27 full-target reassessment after M235

M235 publishes 118 classes and 33 resources. The verified frontend export
contains 230 Ceylon units and 27 Java counterparts. The target has another
127 hand-maintained Java runtime sources and eight generated wrapper
sources. The branch report is a declaration-occurrence ledger. Formal
declarations, shortcut refinements, companion members and output ownership
need a join before it can measure emitted coverage. The M219 and M235
profiles carry distinct implementations of shared owners. Reconcile those
owners from source, preserving the scalar and collection witnesses.

Continue the checked Fenix emitter. The original JVM backend relies on
fork-specific javac trees and attribution, so its wholesale reuse would
reintroduce a dependency outside the approved build. Reuse isolated
source/model analyses where their dependencies and provenance fit.

- **M236.1** closed after independent round 2. It allocates JVM owners,
  binds checked shorthand refinements and emits the original rethrow
  body and the Variance interface and cases. [M236.1 closure](docs/history/milestone-236-1-checked-emission-foundation.md#2026-11-27-closure)
- **M236.2** closed after independent round 1. It emits the four checked
  generic interface contracts and links the existing native Array setter
  through the indexed mutator interface. [M236.2 closure](docs/history/milestone-236-2-checked-generic-interfaces.md#2026-11-27-closure)
- **M236.3** closed after independent round 1. The three original Boolean
  stream functions use shared checked loop lowering. Remaining collection,
  text, callable and platform work keeps M236 open.
  [M236.3 closure](docs/history/milestone-236-3-checked-boolean-stream-holders.md#2026-11-27-closure)
- **M237.1** closed after independent round 1. The pinned catalog and the
  original getter and mutable-capture helpers are linked. Wrapper
  iterable bodies and native storage dependencies remain open in M237. [M237.1 closure](docs/history/milestone-237-1-native-source-foundation.md#2026-11-27-closure)
- **M237.2** closed after independent round 1. All 64 original native
  metadata definitions are linked with source and class accounting.
  [M237.2 closure](docs/history/milestone-237-2-native-metadata-foundation.md#2026-11-27-closure)
- **M237.3** closed after independent round 1. It links all eight original
  Java-boxed primitive-array views and preserves copied slices and sequences.
  The five Ceylon-boxed views and wrapper helpers remain open in M237.
  [M237.3 closure](docs/history/milestone-237-3-native-primitive-array-views.md#2026-11-27-closure)
- **M238.1** closed after independent round 1. The verified launcher
  registers either physical runtime form and preserves its original snapshot.
  [M238.1 closure](docs/history/milestone-238-1-explicit-runtime-registration.md#2026-11-27-closure)
- **M238.2** closed after independent round 2. The verified runtime
  materializes the original module, import, package and unit model in its
  own loader. [M238.2 closure](docs/history/milestone-238-2-explicit-runtime-model-graph.md#2026-11-27-closure)
- **M238.3** closed after independent round 1. The actual Character
  and Singleton<Character> descriptors resolve through the original
  nominal conversion methods adapted to the registered graph.
  [M238.3 closure](docs/history/milestone-238-3-registered-nominal-type-model.md#2026-11-27-closure)
- **M237.4** closed after independent round 1. The five original Ceylon-boxed
  primitive-array views share storage with the Java views and keep typed snapshots.
  Named constructors, wrapper companions and the complete mixed Float owner remain
  open in M237.
  [M237.4 closure](docs/history/milestone-237-4-native-ceylon-boxed-array-views.md#2026-11-27-closure)
- **M238.4** closed after independent round 1. The original module and
  six package holders initialize the verified registered model using their
  compiled metadata and loader-local identities. Broader declaration
  loading and the generated, metamodel and serialization cycle remain
  open in M238.
  [M238.4 closure](docs/history/milestone-238-4-binary-runtime-descriptors.md#2026-11-27-closure)
- **M236.4** closed after independent round 1. The five original checked
  annotation protocols link to native AnnotationBearing. General annotation
  queries and values remain open.
  [M236.4 closure](docs/history/milestone-236-4-checked-annotation-protocols.md#2026-11-27-closure)
- **M237.5** closed after independent round 1. The eight complete
  primitive wrapper families expose live iterable views and use
  the bounded checked sequence materializer. Wider native linkage
  and Ceylon wrapper recognition remain open in M237.
  [M237.5 closure](docs/history/milestone-237-5-full-primitive-wrapper-iterables.md#2026-11-27-closure)
- **M236.5a** closed after independent round 1. The six original ordering
  units and separately compiled generic Ceylon forwarders link to the selected
  runtime, with native Character and Byte and an independent Java actual.
  [M236.5a closure](docs/history/milestone-236-5a-checked-ordering.md#2026-11-27-closure)
- **M236.5b** closed after independent round 1. It emits the remaining eleven
  numeric protocol and operator units, completing the 17-unit checked numeric
  and ordering target with M236.5a.
  [Numeric protocol contract](specs/r4-checked-numeric-protocol-emission.md) ·
  [M236.5b closure](docs/history/milestone-236-5b-checked-numeric-protocols.md#2026-11-27-closure)
- **M237.6** closed after independent round 1. Complete native Float and its
  checked parser and formatter helpers now compile in the selected mixed
  runtime with the numeric protocols and live native Array views.
  [M237.6 contract](specs/r4-mixed-complete-float.md) · [M237.6 closure](docs/history/milestone-237-6-mixed-complete-float.md#2026-11-27-closure)
- **M236.6** closed after independent round 1. Its source-backed descriptor
  runtime emits the five type protocols and resolves the original native
  typeLiteral for Nothing against the installed model.
  [M236.6 contract](specs/r4-checked-type-metamodel-protocols.md) · [M236.6 closure](docs/history/milestone-236-6-checked-type-metamodel-protocols.md#2026-11-27-closure)
- **M237.7** closed after independent round 1. The selected mixed runtime
  links all nine checked Integer parsing declarations, native forwarding
  and the nullable code-point getter.
  [M237.7 contract](specs/r4-checked-parse-integer.md) · [M237.7 closure](docs/history/milestone-237-7-checked-parse-integer.md#2026-11-27-closure)
- **M237.8** closed after independent round 1. The complete native Integer,
  checked formatter and generic lazy Iterable.follow run in the selected mixed
  runtime with separately compiled numeric protocol callers.
  [M237.8 contract](specs/r4-mixed-complete-integer.md) · [M237.8 closure](docs/history/milestone-237-8-mixed-complete-integer.md#2026-11-27-closure)
- **M236.7** closed after independent round 2. Checked Entry, Applicable,
  Variance and TypeArgument link to the real native Tuple and the registered
  metamodel input paths. Separate Ceylon and Java callers verify native
  Integer rendering, nullable reads and narrowing.
  [M236.7 contract](specs/r4-checked-entry-tuple-metamodel-inputs.md) · [M236.7 closure](docs/history/milestone-236-7-checked-entry-tuple-metamodel-inputs.md#2026-11-27-closure)
- **M238.5** closed after independent round 1. One verified source build
  produces the unified selected runtime. Its native arithmetic and
  collections, checked Entry and Tuple, and registered metamodel execute
  through the same verified loader.
  [M238.5 contract](specs/r4-registered-mixed-source-integration.md) · [M238.5 closure](docs/history/milestone-238-5-registered-mixed-source-integration.md#2026-11-27-closure)
- **M237.9** closed after independent round 2. Its checked Map, Correspondence
  and Collection paths use the complete original InternalMap and its cursor.
  Separate Ceylon callers verify nullable lookup, mixed defaults, ordered
  traversal and native clone through the same registered runtime.
  [M237.9 contract](specs/r4-checked-internal-map.md) · [M237.9 closure](docs/history/milestone-237-9-checked-internal-map.md#2026-11-27-closure)
- **M236.8** closed after independent round 2. The whole-export checked
  declaration graph allocates 29 JVM owners across 17 ordering and numeric
  units and verifies their native, platform and derived call paths.
  [M236.8 contract](specs/r4-checked-owner-dependency-graph.md) · [M236.8 closure](docs/history/milestone-236-8-checked-owner-dependency-graph.md#2026-11-27-closure)
- **M236.9** closed after independent round 2. The original eager Summary,
  both map factory arities and the inherited Map clone run through the checked
  graph and native Array buckets in the registered mixed runtime.
  [M236.9 contract](specs/r4-checked-summary-map.md) · [M236.9 closure](docs/history/milestone-236-9-checked-summary-map.md#2026-11-27-closure)
- **M236.10** closed after independent round 2. The registered mixed runtime
  executes the original live Map and Correspondence key views, Set factories,
  selected Set protocol, snapshot clone and generic identity.
  [M236.10 contract](specs/r4-checked-key-views-and-set.md) · [M236.10 closure](docs/history/milestone-236-10-checked-key-views-and-set.md#2026-11-27-closure)
- **M238.6** closed after independent round 2. The original modules holder
  and native declaration containers use the registered semantic graph,
  checked reference snapshots and loader-local wrapper identity.
  [M238.6 contract](specs/r4-registered-declaration-containers.md) · [M238.6 closure](docs/history/milestone-238-6-registered-declaration-containers.md#2026-11-27-closure)
- **M238.7** closed after independent round 2. Registered class declaration
  literals and native type parameters supply both original Metamodel argument
  maps, with separate Ceylon lookup through Map and Correspondence.
  [M238.7 contract](specs/r4-registered-type-parameter-maps.md) · [M238.7 closure](docs/history/milestone-238-7-registered-type-parameter-maps.md#2026-11-27-closure)
- **M236.11** closed after independent round 2. The original live Map items
  view and shallow Collection snapshots supply both native Generic list
  helpers on actual registered maps.
  [M236.11 contract](specs/r4-checked-map-items-and-generic-lists.md) · [M236.11 closure](docs/history/milestone-236-11-checked-map-items-and-generic-lists.md#2026-11-28-closure)
- **M238.8** closed after independent round 2. Ordinary Ceylon obtains the
  original applied Iterator interface. Separate Ceylon calls the four Generic
  getters and Type relations through the registered runtime.
  [M238.8 contract](specs/r4-registered-applied-interface.md) · [M238.8 closure](docs/history/milestone-238-8-registered-applied-interface.md#2026-11-28-closure)
- **M238.9** closed after independent round 3. Registered Character and
  Singleton use the original applied Class and native initializer dispatch.
  Ordinary and separate Ceylon exercise listed and spread positional calls,
  named validation and checked Class variance.
  [M238.9 contract](specs/r4-registered-applied-class.md) · [M238.9 closure](docs/history/milestone-238-9-registered-applied-class.md#2026-11-28-closure)
- **M236.12** closed after independent round 3. Six checked Iterable defaults
  link to whole native reference-array wrappers and the registered module and
  import traversals. Empty reduction reads the receiver's checked absence,
  including live and mapped Map items.
  [M236.12 contract](specs/r4-checked-iterable-loops-and-reference-wrappers.md) · [M236.12 closure](docs/history/milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-closure)
- **M238.10** closed after independent round 2. Registered open class,
  interface and variable producers use canonical type parameter keys and
  checked substituted ancestors. Ordinary and separate Ceylon narrow
  nullable open faces, and native lazy initialization verifies parameter
  identity.
  [M238.10 contract](specs/r4-registered-open-nominal-types.md) · [M238.10 closure](docs/history/milestone-238-10-registered-open-nominal-types.md#2026-11-28-closure)
- **M239.1** closed after independent round 2. The shared checked allocator
  stages the finalized Iterable source and the whole native reference wrappers
  and verifies their real source and JVM providers. The reviewed registered
  archive is byte-identical.
  [M239.1 contract](specs/r4-registered-mixed-source-allocation.md) · [M239.1 closure](docs/history/milestone-239-1-registered-mixed-source-allocation.md#2026-11-28-closure)
- **M236.13** closed after independent round 5. Four original Iterable
  cardinality defaults link to the actual ConstantIterable, LazyIterable and
  native String token paths. Ordinary registered traversal uses the public
  iterator, and the prior private producer and map remain executable.
  [M236.13 contract](specs/r4-checked-iterable-cardinality-and-native-enumerations.md) · [M236.13 closure](docs/history/milestone-236-13-checked-iterable-cardinality.md#2026-11-28-closure)
- **M239.2** closed after independent round 2. The checked inventory
  reconciles all selected sites and the native catalog. Verified receipts
  cover the Iterable lineage and expose the first scoped missing body.
  [M239.2 contract](specs/r4-complete-target-allocation-accounting.md) · [M239.2 closure](docs/history/milestone-239-2-complete-target-allocation-accounting.md#2026-11-28-closure)
- **M236.14** closed after independent round 4. Native Array, String and
  Tuple dispatch through nine receiver-explicit checked Iterable defaults.
  The shared allocation verifies the actual invoked slots and receiver.
  [M236.14 contract](specs/r4-checked-iterable-companion-dispatch.md) · [M236.14 closure](docs/history/milestone-236-14-checked-iterable-companion-dispatch.md#2026-11-28-closure)
- **M236.15** closed after independent round 3. Native Array and String share
  three checked Correspondence defaults with public callers through the actual
  virtual boxed key operations. The existing List and Map keys paths remain.
  [M236.15 contract](specs/r4-checked-correspondence-companion-dispatch.md) · [M236.15 closure](docs/history/milestone-236-15-checked-correspondence-companion-dispatch.md#2026-11-28-closure)
- **M236.16** closed after independent round 2. The original checked
  SearchableList occursAt and includesAt share a receiver-explicit body path
  with the native Array and String refinements. Registered callers preserve
  canonical Empty, nullable matches and both native String paths.
  [M236.16 contract](specs/r4-checked-searchable-list-includes-at.md) · [M236.16 closure](docs/history/milestone-236-16-checked-searchable-list-includes-at.md#2026-11-28-closure)
- **M236.17** closed after independent round 1. The original first and last
  inclusion and includes now use the exact checked measure traversal and
  native Array and String overloads. Lazy inclusions remains separate.
  [M236.17 contract](specs/r4-checked-searchable-list-inclusion-ranges.md) · [M236.17 closure](docs/history/milestone-236-17-checked-searchable-list-inclusion-ranges.md#2026-11-28-closure)
- **M237.10** closed after independent round 1. The registered runtime uses
  original native assertion and stack writer sources, preserves the Java String
  Exception constructor and carries real JVM Throwable causes and suppression.
  [M237.10 contract](specs/r4-complete-native-exceptions-and-stack-traces.md) · [M237.10 closure](docs/history/milestone-237-10-complete-native-exceptions-and-stack-traces.md#2026-11-28-closure)
- **M236.18** closed after independent round 4. The four original predicate
  stream bodies retain virtual native dispatch and exact checked Element
  across ordinary and separate registered callers. Proven ordinary private
  finite producers and helpers keep their existing carrier.
  [M236.18 contract](specs/r4-checked-iterable-predicate-streams.md) · [M236.18 closure](docs/history/milestone-236-18-checked-iterable-predicate-streams.md#2026-11-29-closure)
- **M236.19** closed after independent round 2. Indexed, paired, interpose
  and by retain their checked views and native refinements, including saved
  carriers, scoped outer endpoints and the original Array-backed String path.
  [M236.19 contract](specs/r4-checked-iterable-indexed-paired-interpose-by.md) · [M236.19 closure](docs/history/milestone-236-19-checked-iterable-indexed-paired-interpose-by.md#2026-11-29-closure)
- **M236.20** closed after independent round 2. The checked chain, product,
  flatMap, expand and cycled paths retain native dispatch, checked absence and
  the existing ordinary private chain path.
  [M236.20 contract](specs/r4-checked-iterable-nested-producers.md) · [M236.20 closure](docs/history/milestone-236-20-checked-iterable-nested-producers.md#2026-11-29-closure)
- **M236.21** closed after independent round 2. The checked fold, scan and
  max bodies preserve actual receiver absence, registered callable descriptors
  and ordinary private fold. Native Tuple.max remains open.
  [M236.21 contract](specs/r4-checked-iterable-accumulators.md) · [M236.21 closure](docs/history/milestone-236-21-checked-iterable-accumulators.md#2026-11-29-closure)
- **M236.22** closed after independent round 4. The selected mixed product uses
  the checked distinct, tabulate, group and Map.mapItems bodies, native forwarders
  and verified applied keys through the registered runtime.
  [M236.22 contract](specs/r4-checked-iterable-distinct-group-tabulate.md) · [M236.22 closure](docs/history/milestone-236-22-checked-iterable-distinct-group-tabulate.md#2026-11-29-closure)
- **M236.23** closed after independent round 5. The checked partition and
  sorting bodies use genuine native Array materialization with verified
  Iterable and Sequence dispatch. Allocation now identifies the original
  indexes result and its missing public Range/Measure provider.
  [M236.23 contract](specs/r4-checked-partition-sort-materialization.md) · [M236.23 closure](docs/history/milestone-236-23-checked-partition-sort-materialization.md#2026-11-29-closure)
- **M236.24** closed after independent round 2. The verified runtime
  supplies genuine public index ranges, the native Array, String and Tuple
  dispatch and the earlier checked Range slices. The indexed allocation
  report identifies the unallocated Span.By view and cursor providers.
  [M236.24 contract](specs/r4-checked-public-index-ranges.md) · [M236.24 closure](docs/history/milestone-236-24-checked-public-index-ranges.md#2026-11-29-closure)
- **M236.25** closed after independent round 5. Checked spread and apply
  share the original fixed-arity dispatch of native unflatten, with
  genuine registered callables, sequences and prior Class invocation.
  [M236.25 contract](specs/r4-checked-callable-argument-sequences.md) · [M236.25 closure](docs/history/milestone-236-25-checked-callable-argument-sequences.md#2026-11-29-closure)
- **M236.26** closed after independent round 2. The verified mixed
  runtime dispatches actual variadic Callable targets through checked
  spread, apply and original native unflatten. It retains the real
  public Sequential and Tuple suffix providers and typed native copy.
  [M236.26 contract](specs/r4-checked-variadic-argument-sequences.md) · [M236.26 closure](docs/history/milestone-236-26-checked-variadic-arguments.md#2026-11-29-closure)
- The user stopped the batch at M236.26. Original flatten and its
  dependent spread and combinator work, the M236, M237 and M238
  envelopes, M239 full-target integration, M240 exit validation and
  R4.2 remain open. Any later tranche requires new authorization.

These are approved in-scope splits, each with fresh validation, independent
review and a local commit. Keep exact omissions visible and record decisions
when evidence changes the order. The full-target milestones remain open.
[M235 inventory](docs/history/r4-inventory.md#2026-11-27-m235-selected-mixed-build-checkpoint)

R4.2 closes when the complete selected sources, native counterparts and required
support build and link together. R4.3 reconciles that artifact against the target
inventory. R4.4 independently rebuilds it and replays scalar and combined
witnesses after relocation. Full metamodel, process, resources, services and
serialization behavior remains R5.
[R4 contract](specs/language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build) ·
[Target inventory](docs/history/r4-inventory.md)

## Post-R6 follow-up

**Fix the original Ceylon `Float.min` and `Float.max` bodies once R0–R6 is
complete and the compiler is working.** The pinned `Float.ceylon` bodies
return early on NaN or on decisive infinity. For example,
`Float.max([infinity, NaN])` can return infinity because it skips the later
NaN. The documented result is NaN, and both original `Integer` extrema
implementations traverse the whole input. Preserve the pinned Ceylon source
during the roadmap. After R6, align its extrema bodies with full traversal and
add regressions for infinity followed by NaN and for later iterator failures.
[Original-source evidence and M217 decision](specs/r4-complete-float-witness-proposal.md#compatibility-decision-and-route-checkpoints)

**Fix the original Ceylon `StringTokens` regular-token branch after R6.**
The inline `String.split` contract ties a trailing empty token to an input
that ends in a separator and counts regular tokens toward `limit`. The
pinned Ceylon JVM body calls `token(start, true)` after scanning a regular
token. This marks the token as a separator and skips the count increment.
For `"abc"`, the next pull at EOF then yields `""` before `Finished`. The
native Java helper passes `false` for regular tokens and returns only
`"abc"`. The source trace and isolated differential probe establish a
bug in the original Ceylon implementation. Preserve the original bodies
through R6. Afterwards, change the regular-token flag, retain the
actual separator flag, and check token limits, leading and trailing empty
tokens, and JVM/JS behavior before deciding how to reconcile the two paths.
[M225 tokenizer evidence and follow-up scope](specs/r4-selected-string-contains-every.md#stringsplit-after-r6)

## Direction

Revive and modernize Ceylon using JDK 25, a standalone Gradle build, ordinary
class directories/JARs and explicit local dependency inputs. Preserve language
semantics and aim for 100% Ceylon and `ceylon.language` source compatibility.
Prefer unchanged original `.ceylon` implementations and minimize justified native
adaptations. Changes to the library's Ceylon-facing API require explicit approval;
compiler APIs and legacy binary compatibility are not preservation constraints.

Parsing, semantic checking, dependency loading and code generation remain
separate responsibilities. No CMR, JBoss Modules, compiler fork, automatic remote
module discovery or dependency on the sibling legacy checkout is permitted.
Build-time resolution of explicitly declared Java dependencies remains allowed.

## Milestone status and evidence

Historical references such as “PLAN §8.7” now refer to the original numbered
sections in the linked records. Section numbers, commands, failures and approval
evidence are preserved. Historical pending statements do not override this table.

| Milestone | Current status / contract | Historical record |
| --- | --- | --- |
| M0: project contract | Established; [AGENTS](AGENTS.md) governs ongoing work | [Foundation](docs/history/project-foundation.md) |
| M1: parser | Closed — [001](specs/001-parser.md) | [§1.1–1.8](docs/history/milestone-01-parser.md) |
| M2: source typechecker | Closed — [002](specs/002-typechecker.md) | [§2.1–2.6](docs/history/milestone-02-typechecker.md) |
| M3: scalar JVM execution | Closed — [003](specs/003-jvm-scalar-execution.md); performance and publication fixes independently reviewed | [§3.1–3.13](docs/history/milestone-03-jvm-execution.md) |
| M4: explicit Java utilities | Closed — [004](specs/004-java-interop.md) | [§4.1–4.7](docs/history/milestone-04-java-interop.md) |
| M5: Java text/effects | Closed — [005](specs/005-java-text-effects.md) | [§5.1–5.4](docs/history/milestone-05-java-text-effects.md) |
| M6: nullable text | Closed — [006](specs/006-nullable-text-results.md) | [§6.1–6.3](docs/history/milestone-06-nullable-text.md) |
| M7: bounded integer loops | Closed — [007](specs/007-bounded-loops.md) | [§7.1–7.5](docs/history/milestone-07-bounded-loops.md) |
| M8: reference objects/formal interfaces | Closed — [008](specs/008-reference-objects.md) | [§8.1–8.7](docs/history/milestone-08-reference-objects.md) |
| M9: direct inherited interface methods | Closed after independent review — [009](specs/009-interface-implementations.md) | [§9.1–9.7](docs/history/milestone-09-interface-implementations.md) |
| M10: inherited computed interface properties | Closed after independent review — [010](specs/010-interface-properties.md) | [§10.1–10.5](docs/history/milestone-10-interface-properties.md) |
| M11: single-parent interface chains | Closed after independent review — [011](specs/011-interface-chains.md) | [Investigation, implementation, review and closure §11.1–11.5](docs/history/milestone-11-interface-chains.md) |
| M12: bounded lazy conditional expressions | Closed after independent review — [012](specs/012-conditional-expressions.md) | [Investigation, implementation, reviews and closure §12.1–12.7](docs/history/milestone-12-conditional-expressions.md) |
| M13: reference-only generics | Closed after independent review — bounded reference-only scope of [013](specs/013-generic-references.md) | [Implementation, reviews, P2 fix and closure §13.1–13.7](docs/history/milestone-13-generic-references.md) |
| M14: ordered instance initialization/private state | Closed after independent review — bounded scope of [014](specs/014-instance-state.md) | [Implementation, review and closure §14.1–14.5](docs/history/milestone-14-instance-state.md) |
| M15: required callables/immutable capture | Closed after independent review — bounded scope of [015](specs/015-callable-capture.md) | [Investigation, implementation, review and closure §15.1–15.5](docs/history/milestone-15-callable-capture.md) |
| M16: reference generic callables/required currying | Closed after independent review within [spec 016](specs/016-generic-callables.md) | [Planning through closure §16.1–16.7](docs/history/milestone-16-generic-callables.md) |
| M17: first original predicate | Closed after independent review within [spec 017](specs/017-original-not.md) | [Review and closure §§17.4–17.5](docs/history/milestone-17-original-not.md#175-milestone-closure-2026-11-14) |
| M18: original conjunction/disjunction | Closed after independent review within [spec 018](specs/018-original-and-or.md) | [Review and closure §§18.6–18.7](docs/history/milestone-18-original-and-or.md#187-milestone-closure-2026-11-15) |
| M19: non-null String generic transport | Closed after independent review within [spec 019](specs/019-string-transport.md) | [Closure §19.10](docs/history/milestone-19-string-transport.md#1910-milestone-closure-2026-11-15) |
| M20: original reference identity | Closed after independent review within [spec 020](specs/020-reference-identity.md) | [Review](docs/history/milestone-20-reference-identity.md#independent-review-2026-11-16) · [P2 fix](docs/history/milestone-20-reference-identity.md#2026-11-16-m20-p2-stringification-fix) |
| M21: original Finished singleton | Closed after independent review within [spec 021](specs/021-finished-singleton.md) | [Review](docs/history/milestone-21-finished-singleton.md#2026-11-16-independent-review-round-1) · [Closure](docs/history/milestone-21-finished-singleton.md#2026-11-16-milestone-closure) |
| M22: original Comparison cases | Closed after independent review round 2 within [spec 022](specs/022-comparison.md) | [Review](docs/history/milestone-22-comparison.md#2026-11-16-independent-review-round-2) · [Closure](docs/history/milestone-22-comparison.md#2026-11-16-milestone-closure) |
| M23: original Comparable defaults | Closed after independent review round 2 within [spec 023](specs/023-comparable.md) | [Review](docs/history/milestone-23-comparable.md#2026-11-16-independent-review-round-2) · [Closure](docs/history/milestone-23-comparable.md#2026-11-16-milestone-closure) |
| M24: source-class comparison operators | Closed after independent review round 1 within [spec 024](specs/024-comparison-operators.md) | [Review](docs/history/milestone-24-comparison-operators.md#2026-11-17-independent-review-round-1) · [Closure](docs/history/milestone-24-comparison-operators.md#2026-11-17-milestone-closure) |
| M25: original increasing/decreasing and smallest/largest | Closed after independent review round 2 within [spec 025](specs/025-natural-order-functions.md) | [Review](docs/history/milestone-25-natural-order-functions.md#2026-11-17-independent-review-round-2) · [Closure](docs/history/milestone-25-natural-order-functions.md#2026-11-17-milestone-closure) |
| M26: projected comparators, identity and closed generic function values | Closed after independent review round 2 — [026](specs/026-projected-comparators.md) | [Review](docs/history/milestone-26-projected-comparators.md#2026-11-17-independent-review-round-2) · [Closure](docs/history/milestone-26-projected-comparators.md#2026-11-17-milestone-closure) |
| M27: original comparing and bounded listed callback traversal | Closed after independent review round 1 — [027](specs/027-comparing.md) | [Review](docs/history/milestone-27-comparing.md#2026-11-17-independent-review-round-1) · [Closure](docs/history/milestone-27-comparing.md#2026-11-17-milestone-closure) |
| M28: complete original Numeric hierarchy on source classes | Closed after independent review round 2 — [028](specs/028-numeric-hierarchy.md) | [Numeric investigation](docs/history/milestone-28-source-addition.md#2026-11-17-expanded-numeric-investigation) |
| M29: original Number on source classes | Closed after independent review round 2 — [029](specs/029-number.md) | [Review](docs/history/milestone-29-number.md#2026-11-17-independent-review-round-2) · [Closure](docs/history/milestone-29-number.md#2026-11-17-milestone-closure) |
| M30: practical Integer and Float | Closed after independent review round 2 — [accepted contract](specs/030-practical-numbers.md) | [Review](docs/history/milestone-30-practical-numbers.md#2026-11-17-independent-review-round-2) |
| M31: numerical protocols and Byte | Closed after independent review round 1 — [031](specs/031-numerical-protocols.md); 365 fresh tests in 509.9736397 s | [Investigation](docs/history/milestone-31-numerical-protocols.md) · [Implementation handoff](specs/031-numerical-protocols-implementation-handoff.md) |
| M32: original stream algorithms on source iterators | Closed after independent review round 2 — [032](specs/032-source-streams.md); 377 fresh tests in 543.3663655 s | [Review and closure](docs/history/milestone-32-source-streams.md#2026-11-17-milestone-closure) · [Review handoff](specs/032-source-streams-review-handoff.md) |
| M33: original stream fold and exact generic members | Closed after independent review round 1 — 381 fresh tests in 542.0012243 s — [033](specs/033-stream-fold.md) | [Review and closure](docs/history/milestone-33-stream-fold.md#2026-11-17-milestone-closure) · [Review handoff](specs/033-stream-fold-review-handoff.md) |
| M34: original filter and lazy comprehensions | Closed after independent round 3 — 384 fresh tests in 477.57949 s — [034](specs/034-lazy-filter.md) | [Review/closure](docs/history/milestone-34-lazy-filter.md#2026-11-18-milestone-closure) · [Review handoff](specs/034-lazy-filter-review-handoff.md) |
| M35: original lazy map and length bounds | Closed after independent round 2 — 384 fresh tests in 576.2206576 s — [035](specs/035-stream-map.md) | [Review and closure](docs/history/milestone-35-stream-map.md#2026-11-18-milestone-closure) · [Review handoff](specs/035-stream-map-review-handoff.md) |
| M36: original stream element access and search | Closed after independent round 2 — 384 fresh tests in 466.5485706 s — [036](specs/036-stream-element-access.md) | [Review](docs/history/milestone-36-stream-element-access.md#2026-11-18-independent-review-round-2) · [Closure](docs/history/milestone-36-stream-element-access.md#2026-11-18-milestone-closure) |
| M37: original stream coalescing and nullable primitive elements | Closed after independent round 2 — 384 fresh tests in 584.5860923 s — [037](specs/037-stream-coalesced.md) | [Review](docs/history/milestone-37-stream-coalesced.md#2026-11-18-independent-review-round-2) · [Closure](docs/history/milestone-37-stream-coalesced.md#2026-11-18-milestone-closure) |
| M38: heterogeneous union transport and original reduction | Closed after independent round 4 and timing verification — 384 fresh tests in 521.3959648 s — [038](specs/038-heterogeneous-reduce.md) | [Approval](docs/history/milestone-38-heterogeneous-reduce.md#2026-11-19-independent-verification-of-canonical-timing) · [Closure](docs/history/milestone-38-heterogeneous-reduce.md#2026-11-19-milestone-closure) |
| M39: listed stream literals and original null replacement | Closed after independent round 4 — 384 fresh tests in 520.8596117 s — [039](specs/039-listed-stream-defaults.md) | [Approval](docs/history/milestone-39-listed-stream-defaults.md#2026-11-19-independent-review-round-4) · [Closure](docs/history/milestone-39-listed-stream-defaults.md#2026-11-19-milestone-closure) |
| M40: standalone mixed-source language-library slice | Closed after independent round 1. Clean offline check passed 387 fresh tests in 599.411425 s | [Approved batch](specs/jvm-language-library-first-batch.md#m40--build-and-run-the-mixed-source-library-slice) · [Review and closure](docs/history/milestone-40-mixed-language-library.md#2026-11-19-independent-review-round-1) |
| M41: explicit application consumption of the slice | Closed after independent round 1. Offline suite passed 388 fresh tests in 496.6562928 s | [Approved batch](specs/jvm-language-library-first-batch.md#m41--consume-the-library-through-the-public-compiler) · [Review and closure](docs/history/milestone-41-linked-language-library.md#2026-11-19-independent-review-round-1) |
| M42: boxed Integer in the standalone slice | Closed after independent round 1. Offline suite passed 390 fresh tests in 501.6692615 s | [Approved batch](specs/jvm-language-library-next-batch.md#m42--build-the-boxed-integer-owner) · [Review and closure](docs/history/milestone-42-boxed-integer.md#2026-11-19-independent-review-round-1) |
| M43: link boxed Integer from Ceylon | Closed after independent round 1. Offline suite passed 392 fresh tests in 501.8494347 s | [Approved batch](specs/jvm-language-library-next-batch.md#m43--link-and-use-the-boxed-owner-from-ceylon) · [Review and closure](docs/history/milestone-43-linked-boxed-integer.md#2026-11-19-independent-review-round-1) |
| M44: nonempty stream producers and transport | Closed after independent round 2. Offline suite passed 394 fresh tests in 535.4886641 s | [Approved scope](specs/jvm-nonempty-streams-next-batch.md#m44--producers-transport-and-traversal) · [Review and closure](docs/history/milestone-44-nonempty-stream-transport.md#2026-11-19-independent-review-round-2) |
| M45: source nonempty producers and original first | Closed after independent round 1. Offline suite passed 395 fresh tests in 508.2673104 s | [Approved scope](specs/jvm-nonempty-streams-next-batch.md#m45--source-producers-and-original-first-on-nonempty-receivers) · [Review and closure](docs/history/milestone-45-nonempty-stream-first.md#2026-11-19-independent-review-round-1) |
| M46: original reduce on nonempty streams | Closed after independent round 1. Offline suite passed 396 fresh tests in 512.0778033 s | [Approved scope](specs/jvm-nonempty-streams-next-batch.md#m46--original-reduce-on-nonempty-receivers) · [Review and closure](docs/history/milestone-46-nonempty-stream-reduce.md#2026-11-19-independent-review-round-1) |
| M47: stream-to-Array materialization | Closed after independent round 1. Offline suite passed 397 fresh tests in 552.7051654 s | [Scope](specs/jvm-sequence-next-batch.md#m47--eagerly-materialize-an-array-from-a-finite-stream) · [Review and closure](docs/history/milestone-47-array-materialization.md#2026-11-19-independent-review-round-1) |
| M48: immutable sequence owners | Closed after independent round 1. Offline suite passed 398 fresh tests in 441.2529978 s | [Scope](specs/jvm-sequence-next-batch.md#m48-refinement-closure-approved-after-the-dispatch-probe) · [Review and closure](docs/history/milestone-48-sequence-owners.md#2026-11-19-independent-review-round-1) |
| M49: original Iterable sequence | Closed after independent round 1. Offline suite passed 399 fresh tests in 430.2030595 s | [Scope](specs/jvm-sequence-next-batch.md#m49--run-the-unchanged-iterablesequence-body) · [Review and closure](docs/history/milestone-49-iterable-sequence.md#2026-11-19-independent-review-round-1) |
| M50: immutable sequence indexing | Closed after independent round 1. Offline suite passed 401 fresh tests in 525.8789254 s | [Scope](specs/jvm-indexed-selection-batch.md#m50--read-an-immutable-sequence-by-integer-index) · [Review and closure](docs/history/milestone-50-indexed-sequences.md#2026-11-19-independent-review-round-1) |
| M51: original eager Iterable.select | Closed after independent round 2. Offline suite passed 403 fresh tests in 536.2408126 s | [Scope](specs/jvm-indexed-selection-batch.md#m51--execute-the-original-eager-iterableselect) · [Review and closure](docs/history/milestone-51-eager-selection.md#2026-11-19-independent-review-round-2) |
| M52: one-ended immutable sequence slices | Closed after independent round 2. Offline suite passed 405 fresh tests in 464.2203472 s | [Scope](specs/jvm-sequence-slicing-batch.md#m52--one-ended-slices) · [Review and closure](docs/history/milestone-52-one-ended-slices.md#2026-11-19-independent-review-round-2) |
| M53: inclusive two-ended spans | Closed after independent round 1. Offline suite passed 406 fresh tests in 458.4409774 s | [Scope](specs/jvm-sequence-slicing-batch.md#m53--inclusive-two-ended-spans) · [Review and closure](docs/history/milestone-53-inclusive-spans.md#2026-11-19-independent-review-round-1) |
| M54: length-based immutable sequence slices | Closed after independent round 1. Offline suite passed 408 fresh tests in 471.1292904 s | [Scope](specs/jvm-sequence-measure-lookup-batch.md#m54--length-based-sequence-slices) · [Review and closure](docs/history/milestone-54-measured-slices.md#2026-11-19-independent-review-round-1) |
| M55: immutable sequence position queries | Closed after independent round 1. Offline suite passed 411 fresh tests in 471.0904777 s | [Scope](specs/jvm-sequence-measure-lookup-batch.md#m55--query-positions-in-immutable-sequences) · [Review and closure](docs/history/milestone-55-sequence-positions.md#2026-11-19-independent-review-round-1) |
| M56: original eager projection on Array | Closed after independent round 1. Offline suite passed 414 fresh tests in 476.5774336 s | [Scope](specs/jvm-eager-collect-batch.md#m56--original-listcollect-on-an-exact-array) · [Review and closure](docs/history/milestone-56-array-collect.md#2026-11-19-independent-review-round-1) |
| M57: original eager projection on immutable sequences | Closed after independent round 2. Offline suite passed 416 fresh tests in 477.1485078 s | [Scope](specs/jvm-eager-collect-batch.md#m57--original-arraysequencecollect-and-emptycollect) · [Review and closure](docs/history/milestone-57-sequence-collect.md#2026-11-19-independent-review-round-2) |
| M58: nonempty stream projection | Closed after independent round 1. Offline suite passed 417 fresh tests in 499.4839868 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m58--preserve-nonempty-stream-projection) · [Review and closure](docs/history/milestone-58-nonempty-stream-map.md#2026-11-19-independent-review-round-1) |
| M59: original eager projection on Iterable | Closed after independent round 1. Offline suite passed 418 fresh tests in 490.2515023 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m59--original-iterablecollect) · [Review and closure](docs/history/milestone-59-iterable-collect.md#2026-11-19-independent-review-round-1) |
| M60: immutable sequence boundaries and windows | Closed after independent round 1. Offline suite passed 419 fresh tests in 492.6127724 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m60--immutable-sequence-boundaries-and-one-ended-windows) · [Review and closure](docs/history/milestone-60-sequence-boundaries.md#2026-11-20-independent-review-round-1) |
| M61: first and last matching index | Closed after independent round 2. Offline suite passed 420 fresh tests in 485.3738583 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m61--first-and-last-matching-index) · [Review and closure](docs/history/milestone-61-matching-indexes.md#2026-11-20-independent-review-round-2) |
| M62: lazy matching indexes | Closed after independent round 1. Offline suite passed 421 fresh tests in 477.2456680 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m62--lazy-matching-indexes) · [Review and closure](docs/history/milestone-62-lazy-indexes.md#2026-11-20-independent-review-round-1) |
| M63: one-sided eager trim | Closed after independent round 1. Offline suite passed 422 fresh tests in 438.2594552 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m63--one-sided-eager-trim) · [Review and closure](docs/history/milestone-63-one-sided-trim.md#2026-11-20-independent-review-round-1) |
| M64: two-ended eager trim | Closed after independent round 1. Offline suite passed 423 fresh tests in 454.9340809 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m64--two-ended-eager-trim) · [Review and closure](docs/history/milestone-64-two-ended-trim.md#2026-11-20-independent-review-round-1) |
| M65: stable immutable sequence sort | Closed after independent round 1. Offline suite passed 425 fresh tests in 472.2278888 s | [Scope](specs/jvm-stream-projection-and-sequence-navigation-batch.md#m65--stable-sort-on-materialized-immutable-sequences) · [Review and closure](docs/history/milestone-65-sequence-sort.md#2026-11-20-independent-review-round-1) |
| M66: lazy stream take and skip | Closed after independent round 1. Offline suite passed 426 fresh tests in 448.7259155 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-66-lazy-stream-slices.md#2026-11-20-independent-review-round-1) |
| M67: original Subsequence tails | Closed after independent round 2. Offline suite passed 428 fresh tests in 454.6533843 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-67-subsequence-tails.md#2026-11-20-independent-review-round-2) |
| M68: original Subsequence navigation | Closed after independent round 1. Offline suite passed 429 fresh tests in 446.9158473 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-68-subsequence-navigation.md#2026-11-20-independent-review-round-1) |
| M69: original Reverse traversal | Closed after independent round 1. Offline suite passed 431 fresh tests in 452.871249 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-69-reverse-traversal.md#2026-11-20-independent-review-round-1) |
| M70: original Reverse slicing and navigation | Closed after independent round 1. Offline suite passed 433 fresh tests in 449.2007792 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-70-reverse-navigation.md#2026-11-20-independent-review-round-1) |
| M71: original Sequence.collect on views | Closed after independent round 1. Offline suite passed 435 fresh tests in 453.0570689 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-71-sequence-view-collect.md#2026-11-20-independent-review-round-1) |
| M72: original Sequence.sort on views | Closed after independent round 1. Offline suite passed 437 fresh tests in 458.3055174 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-72-sequence-view-sort.md#2026-11-20-independent-review-round-1) |
| M73: saved integer Span | Closed after independent round 1. Offline suite passed 440 fresh tests in 464.0085217 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-73-integer-span.md#2026-11-20-independent-review-round-1) |
| M74: saved integer Measure | Closed after independent round 2. Offline suite passed 444 fresh tests in 471.4439258 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-74-integer-measure.md#2026-11-20-independent-review-round-2) |
| M75: bounded integer Range collections | Closed after independent round 2. Offline suite passed 449 fresh tests in 482.0477703 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-75-integer-range-collections.md#2026-11-20-independent-review-round-2) |
| M76: fixed listed Tuple and positional reads | Closed after independent round 1. Offline suite passed 451 fresh tests in 490.6889934 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-76-fixed-tuples.md#2026-11-20-independent-review-round-1) |
| M77: fixed Tuple tails, transport and iteration | Closed after independent round 1. Offline suite passed 452 fresh tests in 505.6254261 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-77-tuple-transport.md#2026-11-20-independent-review-round-1) |
| M78: Tuple final spread and withLeading | Closed after independent round 2. Offline suite passed 454 fresh tests in 505.9060447 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-78-tuple-spread.md#2026-11-20-independent-review-round-2) |
| M79: nonempty tuple conversion | Closed after independent round 1. Offline suite passed 457 fresh tests in 511.2060321 s | [Scope](specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Review and closure](docs/history/milestone-79-tuple-conversion.md#2026-11-20-independent-review-round-1) |
| M80: lazy Iterable chaining | Closed after independent round 2. Offline suite passed 461 fresh tests in 522.2074871 s | [Approved scope](specs/jvm-collection-composition-proposal.md#proposed-milestones) · [Review and closure](docs/history/milestone-80-lazy-iterable-chain.md#2026-11-20-independent-review-round-2) |
| M81: saved sequence append and prepend | Closed after independent round 1. Offline suite passed 465 fresh tests in 526.0049223 s | [Approved scope](specs/jvm-collection-composition-proposal.md#proposed-milestones) · [Review and closure](docs/history/milestone-81-joined-sequences.md#2026-11-20-independent-review-round-1) |
| M82: native Tuple append | Closed after independent round 2. Offline suite passed 469 fresh tests in 530.7909168 s | [Approved scope](specs/jvm-collection-composition-proposal.md#proposed-milestones) · [Review and closure](docs/history/milestone-82-native-tuple-append.md#2026-11-20-independent-review-round-2) |
| M83: lazy chain cardinality | Closed after independent round 2. Offline suite passed 471 fresh tests in 572.5795152 s | [Approved scope](specs/jvm-chain-queries-proposal.md#proposed-milestones) · [Review and closure](docs/history/milestone-83-lazy-chain-cardinality.md#2026-11-20-independent-review-round-2) |
| M84: lazy chain predicates | Closed after independent round 1. Offline suite passed 473 fresh tests in 544.4158606 s | [Approved scope](specs/jvm-chain-queries-proposal.md#proposed-milestones) · [Review and closure](docs/history/milestone-84-lazy-chain-predicates.md#2026-11-20-independent-review-round-1) |
| M85: lazy chain directional search | Closed after independent round 1. Offline suite passed 475 fresh tests in 541.3688434 s | [Approved scope](specs/jvm-chain-queries-proposal.md#proposed-milestones) · [Review and closure](docs/history/milestone-85-lazy-chain-searches.md#2026-11-20-independent-review-round-1) |
| M86: views over saved sequence joins | Closed after independent round 2. Offline suite passed 477 fresh tests in 547.0903954 s | [Approved scope](specs/jvm-joined-sequence-slicing-proposal.md#m86--traverse-and-materialize-views-of-a-saved-join) · [Review and closure](docs/history/milestone-86-joined-sequence-views.md#2026-11-20-independent-review-round-2) |
| M87: inclusive spans over saved sequence joins | Closed after independent round 1. Offline suite passed 479 fresh tests in 553.8965671 s | [Approved scope](specs/jvm-joined-sequence-slicing-proposal.md#m87--inclusive-two-ended-spans) · [Review and closure](docs/history/milestone-87-joined-sequence-spans.md#2026-11-20-independent-review-round-1) |
| M88: directional spans and measures over saved sequence joins | Closed after independent round 1. Offline suite passed 481 fresh tests in 551.9353768 s | [Approved scope](specs/jvm-joined-sequence-slicing-proposal.md#m88--prefixes-suffixes-and-measured-slices) · [Review and closure](docs/history/milestone-88-joined-directional-slices.md#2026-11-20-independent-review-round-1) |
| M89: fixed Tuple pairs of sequences | Closed after independent round 3 under a user-authorized M89 timing exception. Offline suite passed 484 fresh tests in 660.8066612 s | [Approved scope](specs/jvm-sequence-split-proposal.md#m89--two-sequence-valued-tuple-positions) · [Review and closure](docs/history/milestone-89-sequence-valued-tuple-pairs.md#2026-11-21-independent-review-round-3-and-closure) |
| M90: ordinary and Empty sequence split | Closed after independent round 1. Offline suite passed 487 fresh tests in 533.1850627 s | [Approved scope](specs/jvm-sequence-split-proposal.md#m90--ordinary-sequence-and-empty-split) · [Review and closure](docs/history/milestone-90-ordinary-sequence-split.md#2026-11-21-independent-review-round-1-and-closure) |
| M91: split at and around a saved join | Closed after independent round 1. Offline suite passed 490 fresh tests in 535.5787765 s | [Approved scope](specs/jvm-sequence-split-proposal.md#m91--split-at-and-around-a-saved-join) · [Review and closure](docs/history/milestone-91-joined-sequence-split.md#2026-11-21-independent-review-round-1-and-closure) |
| M92: inclusive native span on a closed Tuple | Closed after independent round 1. Offline suite passed 493 fresh tests in 527.8028134 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-92-closed-tuple-inclusive-span.md#2026-11-21-independent-review-round-1-and-closure) |
| M93: directional native spans on a closed Tuple | Closed after independent round 1. Offline suite passed 496 fresh tests in 521.8362189 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-93-closed-tuple-directional-spans.md#2026-11-21-independent-review-round-1-and-closure) |
| M94: native measure on a closed Tuple | Closed after independent round 1. Offline suite passed 499 fresh tests in 527.2148273 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-94-closed-tuple-measure.md#2026-11-21-independent-review-round-1-and-closure) |
| M95: native Tuple reversal | Closed after independent round 1. Offline suite passed 502 fresh tests in 530.3977558 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-95-tuple-reversal.md#2026-11-21-independent-review-round-1-and-closure) |
| M96: native span across a Tuple terminal | Closed after independent round 1. Offline suite passed 505 fresh tests in 533.5184475 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-96-open-tuple-span.md#2026-11-21-independent-review-round-1-and-closure) |
| M97: native measure across a Tuple terminal | Closed after independent round 1. Offline suite passed 508 fresh tests in 541.0312933 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-97-open-tuple-measure.md#2026-11-21-independent-review-round-1-and-closure) |
| M98: split a physical Tuple | Closed after independent round 1. Offline suite passed 511 fresh tests in 532.845247 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-98-tuple-split.md#2026-11-21-independent-review-round-1-and-closure) |
| M99: bind both halves in an immutable Tuple let | Closed after independent round 1. Offline suite passed 516 fresh tests in 546.4485202 s | [Approved scope](specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-99-tuple-let.md#2026-11-21-independent-review-round-1-and-batch-closure) |
| M100: ordered cursor conditions | Closed after independent round 1. The user accepted the diagnostic run with `--no-daemon`, which passed 519 fresh tests in 552.1561107 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-100-ordered-cursor-conditions.md#2026-11-21-independent-review-round-1-and-closure) |
| M101: original paired predicates | Closed after independent round 1. Offline suite passed 521 fresh tests in 556.1514982 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-101-paired-predicates.md#2026-11-21-independent-review-round-1-and-closure) |
| M102: original eachPair | Closed after independent round 1. Offline suite passed 523 fresh tests in 550.5064133 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-102-each-pair.md#2026-11-21-independent-review-round-1-and-closure) |
| M103: original foldPairs | Closed after independent round 1. Offline suite passed 525 fresh tests in 554.8286725 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-103-fold-pairs.md#2026-11-21-independent-review-round-1-and-closure) |
| M104: nullable paired inputs | Closed after independent round 1. Offline suite passed 526 fresh tests in 539.9623149 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-104-nullable-paired-inputs.md#2026-11-21-independent-review-round-1-and-closure) |
| M105: original lazy mapPairs | Closed after independent round 1. Offline suite passed 528 fresh tests in 542.6845972 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-105-lazy-map-pairs.md#2026-11-22-independent-review-round-1-and-closure) |
| M106: checked mapPairs absence | Closed after independent round 1. Offline suite passed 530 fresh tests in 543.3880494 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-106-map-pairs-absence.md#2026-11-22-independent-review-round-1-and-closure) |
| M107: streams of fixed pairs | Closed after independent round 2. Offline suite passed 533 fresh tests in 547.2774386 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-107-fixed-pair-streams.md#2026-11-22-independent-review-round-2-and-closure) |
| M108: original zipPairs | Closed after independent round 1. Offline suite passed 536 fresh tests in 550.3641983 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-108-zip-pairs.md#2026-11-22-independent-review-round-1-and-closure) |
| M109: original Iterable.paired | Closed after independent round 1. Offline suite passed 539 fresh tests in 546.3620343 s | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-109-iterable-paired.md#2026-11-22-independent-review-round-1-and-closure) |
| M110: fixed-pair traversal bindings | Closed after independent round 1. Offline suite passed 543 fresh tests in 560.0748526 s. The staged batch oracle matched in four launch configurations | [Approved scope](specs/jvm-paired-streams-proposal.md#milestones-and-acceptance) · [Review and batch closure](docs/history/milestone-110-fixed-pair-traversal.md#2026-11-22-independent-review-round-1-and-batch-closure) |
| M111: closed Entry construction and reads | Closed after independent round 2. Offline suite passed 546 fresh tests in 563.6548422 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-111-closed-entry.md#2026-11-22-independent-review-round-2-and-closure) |
| M112: original Entry pair | Closed after independent round 1. Offline suite passed 547 fresh tests in 562.9216584 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-112-entry-pair.md#2026-11-22-independent-review-round-1-and-closure) |
| M113: listed Entry streams | Closed after independent round 1. Offline suite passed 549 fresh tests in 561.5062366 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-113-listed-entry-streams.md#2026-11-22-independent-review-round-1-and-closure) |
| M114: keyed Entry traversal | Closed after independent round 1. Offline suite passed 552 fresh tests in 567.8693159 s. The record and consumer stage matched in four launch modes | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-114-keyed-traversal.md#2026-11-22-independent-review-round-1-and-closure) |
| M115: original Entry constructor callback | Closed after independent round 1. Offline suite passed 554 fresh tests in 578.8888542 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-115-entry-constructor-callback.md#2026-11-22-independent-review-round-1-and-closure) |
| M116: original zipEntries | Closed after independent round 1. Offline suite passed 555 fresh tests in 573.7757824 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-116-zip-entries.md#2026-11-22-independent-review-round-1-and-closure) |
| M117: original Iterable.indexed default | Closed after independent round 2. Offline suite passed 557 fresh tests in 569.2024 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-117-iterable-indexed.md#2026-11-22-independent-review-round-2-and-closure) |
| M118: original Empty and Singleton indexed | Closed after independent round 1. Offline suite passed 559 fresh tests in 581.2216282 s. The original producer stage matched in four launch modes | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-118-indexed-owners.md#2026-11-22-independent-review-round-1-and-closure) |
| M119: original Entry member references | Closed after independent round 1. Offline suite passed 561 fresh tests in 583.5930979 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-119-entry-member-reference.md#2026-11-22-independent-review-round-1-and-closure) |
| M120: original Entry map projection | Closed after independent round 2. Offline suite passed 563 fresh tests in 584.1131104 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-120-entry-map.md#2026-11-22-independent-review-round-2-and-closure) |
| M121: typed Tuple transport for both Entry projections | Closed after independent round 1. Offline suite passed 565 fresh tests in 587.7186552 s | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-121-projected-stream-pair.md#2026-11-22-independent-review-round-1-and-closure) |
| M122: original unzipEntries and batch capstone | Closed after independent round 1. Offline suite passed 565 fresh tests in 584.0591633 s. The capstone matched in all four launch modes | [Approved scope](specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-122-unzip-entries.md#2026-11-22-independent-review-round-1-and-batch-closure) |
| M123: optional fixed-pair transport | Closed after independent round 2. Offline suite passed 567 fresh tests in 582.4149462 s | [Approved scope](specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-123-optional-fixed-pair.md#2026-11-22-closure) |
| M124: original findPair | Closed after independent round 1. Offline suite passed 569 fresh tests in 589.7017522 s | [Approved scope](specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance) · [Search checkpoint](docs/history/milestone-124-find-pair.md#2026-11-22-closure-and-search-checkpoint) |
| M125: original map over fixed pairs | Closed after independent round 2. Offline suite passed 571 fresh tests in 585.9933992 s | [Approved scope](specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance) · [Review and closure](docs/history/milestone-125-fixed-pair-map.md#2026-11-22-closure) |
| M126: original unzipPairs and fixed-pair batch capstone | Closed after independent round 1. Offline suite passed 573 fresh tests in 586.7772678 s. The capstone matched in all four launch modes | [Approved scope](specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance) · [Batch closure and reassessment](docs/history/milestone-126-unzip-pairs.md#2026-11-22-batch-closure-and-reassessment) |
| M127: ordinary reference refinement bridges | Closed after independent round 2. Offline suite passed 575 fresh tests in 586.3579665 s | [Spec 127](specs/127-reference-refinement-bridges.md) · [Review and closure](docs/history/milestone-127-reference-refinement-bridges.md#2026-11-22-independent-review-round-2-and-closure) |
| M128: declaration-site reference variance | Closed after independent round 1. Offline suite passed 577 fresh tests in 585.0646904 s | [Spec 128](specs/128-reference-variance.md) · [Review and closure](docs/history/milestone-128-reference-variance.md#2026-11-22-independent-review-round-1-and-closure) |
| M129: method type parameters on generic owners | Closed after independent round 1. Offline suite passed 579 fresh tests in 591.6140573 s | [Spec 129](specs/129-generic-owner-methods.md) · [Review, closure and reassessment](docs/history/milestone-129-generic-owner-methods.md#2026-11-22-independent-review-round-1-and-closure) |
| M130: ordinary superclass construction and dispatch | Closed after independent round 2. Offline suite passed 580 fresh tests in 610.7852431 s | [Spec 130](specs/130-ordinary-superclass-construction.md) · [Review and closure](docs/history/milestone-130-ordinary-superclass-construction.md#2026-11-23-independent-review-round-2-and-closure) |
| M131: generic and abstract superclass construction | Closed after independent round 1. Offline suite passed 581 fresh tests in 369.8659721 s | [Spec 131](specs/131-generic-abstract-superclass-construction.md) · [Review and closure](docs/history/milestone-131-generic-abstract-superclass-construction.md#2026-11-23-independent-review-and-closure) |
| M132: first access for immutable top-level values | Closed after independent round 1. Offline suite passed 584 fresh tests in 372.1229007 s | [Spec 132](specs/132-first-access-top-level-values.md) · [Review and closure](docs/history/milestone-132-first-access-top-level-values.md#2026-11-23-independent-review-and-closure) |
| M133: first access for ordinary top-level objects | Closed after independent round 1. Offline suite passed 587 fresh tests in 383.1483189 s | [Spec 133](specs/133-first-access-top-level-objects.md) · [Review and closure](docs/history/milestone-133-first-access-top-level-objects.md#2026-11-23-independent-review-and-closure) |
| M134: entryless source libraries and reference bridges | Closed after independent round 2. Offline suite passed 592 fresh tests in 383.3113049 s | [Spec 134](specs/134-source-libraries-and-reference-bridges.md) · [Review and closure](docs/history/milestone-134-source-libraries-and-reference-bridges.md#2026-11-23-independent-review-round-2-and-closure) |
| M135: shared mutable Integer capture | Closed after independent round 1. Offline suite passed 594 fresh tests in 476.1413498 s | [Spec 135](specs/135-shared-integer-capture.md) · [Review and closure](docs/history/milestone-135-shared-integer-capture.md#2026-11-23-independent-review-and-closure) |
| M136: typed catch and explicit throw | Closed after independent round 1. Offline suite passed 598 fresh tests in 393.3071584 s | [Spec 136](specs/136-typed-catch-and-throw.md) · [Review and closure](docs/history/milestone-136-typed-catch-and-throw.md#2026-11-23-independent-review-and-closure) |
| M137: shared capture and typed failure in original lazy map | Closed after independent round 1. Offline suite passed 599 fresh tests in 499.1767099 s | [Spec 137](specs/137-lazy-map-capture-and-throw.md) · [Review and closure](docs/history/milestone-137-lazy-map-capture-and-throw.md#2026-11-23-independent-review-and-batch-closure) |
| M138: inline nullable Entry callback in original lazy map | Closed after independent round 1. Offline suite passed 600 fresh tests in 423.6164251 s | [Spec 138](specs/138-inline-nullable-entry-map.md) · [Review and closure](docs/history/milestone-138-inline-nullable-entry-map.md#2026-11-23-independent-review-and-closure) |
| M139: finalizers on typed catches | Closed after independent round 1. Offline suite passed 600 fresh tests in 425.8180039 s | [Spec 139](specs/139-typed-catch-finally.md) · [Review and closure](docs/history/milestone-139-typed-catch-finally.md#2026-11-23-independent-review-and-closure) |
| M140: lazy Entry map with shared capture and cleanup | Closed after independent round 1. Offline suite passed 601 fresh tests in 434.2957049 s | [Spec 140](specs/140-lazy-entry-map-capture-and-cleanup.md) · [Review and closure](docs/history/milestone-140-lazy-entry-map-capture-and-cleanup.md#2026-11-23-independent-review-and-batch-closure) |
| M141: positional default arguments | Closed after independent round 1. Offline suite passed 603 fresh tests in 529.1360963 s | [Spec 141](specs/141-positional-default-arguments.md) · [Review and closure](docs/history/milestone-141-positional-default-arguments.md#2026-11-23-independent-review-and-closure) |
| M142: named specified arguments | Closed after independent round 2. Offline suite passed 607 fresh tests in 524.3044654 s | [Spec 142](specs/142-named-specified-arguments.md) · [Review and closure](docs/history/milestone-142-named-specified-arguments.md#2026-11-23-independent-review-round-2-and-closure) |
| M143: listed Integer variadic calls | Closed after independent round 1. Offline suite passed 610 fresh tests in 436.262913 s | [Spec 143](specs/143-listed-integer-variadic-calls.md) · [Review and batch closure](docs/history/milestone-143-listed-integer-variadic-calls.md#2026-11-23-independent-review-and-batch-closure) |
| M144: listed nonempty Integer variadic calls | Closed after independent round 1. Offline suite passed 612 fresh tests in 535.562701 s | [Spec 144](specs/144-listed-nonempty-integer-variadic-calls.md) · [Review and closure](docs/history/milestone-144-listed-nonempty-integer-variadic-calls.md#2026-11-23-independent-review-and-closure) |
| M145: final spreads in Integer variadic calls | Closed after independent round 1. Offline suite passed 614 fresh tests in 536.4170897 s | [Spec 145](specs/145-final-spread-integer-variadic-calls.md) · [Review and closure](docs/history/milestone-145-final-spread-integer-variadic-calls.md#2026-11-23-independent-review-and-closure) |
| M146: nonempty spreads and variadic batch exit | Closed after independent round 1. Offline suite passed 616 fresh tests in 537.5309298 s | [Spec 146](specs/146-nonempty-spread-and-variadic-batch-exit.md) · [Review and batch closure](docs/history/milestone-146-nonempty-spread-and-variadic-batch-exit.md#2026-11-23-independent-review-and-batch-closure) |
| M147: exhaustive singleton switch statements | Closed after independent round 1. Offline suite passed 618 fresh tests in 452.3430082 s | [Spec 147](specs/147-exhaustive-singleton-switch-statements.md) · [Review and closure](docs/history/milestone-147-exhaustive-singleton-switch-statements.md#2026-11-24-independent-review-and-closure) |
| M148: exhaustive singleton switch expressions | Closed after independent round 1. Offline suite passed 620 fresh tests in 449.3500735 s | [Spec 148](specs/148-exhaustive-singleton-switch-expressions.md) · [Review and closure](docs/history/milestone-148-exhaustive-singleton-switch-expressions.md#2026-11-24-independent-review-and-closure) |
| M149: standalone Comparison runtime | Closed after independent round 1. Offline suite passed 622 fresh tests in 549.3782257 s | [Spec 149](specs/149-standalone-comparison-runtime.md) · [Review and closure](docs/history/milestone-149-standalone-comparison-runtime.md#2026-11-24-independent-review-and-closure) |
| M150: linked Comparison runtime | Closed after independent round 1. Offline suite passed 625 fresh tests in 458.9685826 s | [Spec 150](specs/150-linked-comparison-runtime.md) · [Review and closure](docs/history/milestone-150-linked-comparison-runtime.md#2026-11-24-independent-review-and-closure) |
| M151: linked Comparison className and batch exit | Closed after independent round 1. Offline suite passed 626 fresh tests in 479.4634082 s | [Spec 151](specs/151-linked-comparison-classname-and-batch-exit.md) · [Review and closure](docs/history/milestone-151-linked-comparison-classname-and-batch-exit.md#2026-11-24-independent-review-and-batch-closure) |
| M152: ordered scalar Boolean assertions | Closed after independent round 1. Offline suite passed 629 fresh tests in 465.4178053 s | [Spec 152](specs/152-ordered-scalar-boolean-assertions.md) · [Review and closure](docs/history/milestone-152-ordered-scalar-boolean-assertions.md#2026-11-24-independent-review-and-closure) |
| M153: exists assertion text bindings | Closed after independent round 2. Offline suite passed 631 fresh tests in 536.6683286 s | [Spec 153](specs/153-exists-assertion-text-bindings.md) · [Review and closure](docs/history/milestone-153-exists-assertion-text-bindings.md#2026-11-24-independent-review-round-2-and-closure) |
| M154: ordered mixed assertion conditions | Closed after independent round 1. Offline suite passed 633 fresh tests in 531.5319165 s | [Spec 154](specs/154-ordered-mixed-assertion-conditions.md) · [Review and closure](docs/history/milestone-154-ordered-mixed-assertion-conditions.md#2026-11-24-independent-review-and-closure) |
| M155: exact AssertionError catch and throw | Closed after independent round 1. Offline suite passed 635 fresh tests in 534.6094487 s | [Spec 155](specs/155-exact-assertion-error-catch.md) · [Review and closure](docs/history/milestone-155-exact-assertion-error-catch.md#2026-11-24-independent-review-and-closure) |
| M156: catchless try/finally | Closed after independent round 1. Offline suite passed 637 fresh tests in 535.3179092 s | [Spec 156](specs/156-catchless-try-finally.md) · [Review and closure](docs/history/milestone-156-catchless-try-finally.md#2026-11-24-independent-review-and-closure) |
| M157: standalone Comparable runtime | Closed after independent round 1. Offline suite passed 639 fresh tests in 538.4104397 s | [Spec 157](specs/157-standalone-comparable-runtime.md) · [Review and closure](docs/history/milestone-157-standalone-comparable-runtime.md#2026-11-24-independent-review-and-closure) |
| M158: standalone ordering extrema | Closed after independent round 1. Offline suite passed 640 fresh tests in 541.1400383 s | [Spec 158](specs/158-standalone-ordering-extrema.md) · [Review and closure](docs/history/milestone-158-standalone-ordering-extrema.md#2026-11-24-independent-review-and-closure) |
| M159: linked Comparable runtime | Closed after independent round 2. Offline suite passed 642 fresh tests in 546.2168162 s | [Spec 159](specs/159-linked-comparable-runtime.md) · [Review and closure](docs/history/milestone-159-linked-comparable-runtime.md#2026-11-24-independent-review-round-2-and-closure) |
| M160: linked extrema and asserted ranking | Closed after independent round 1. Offline suite passed 643 fresh tests in 554.0447512 s | [Spec 160](specs/160-linked-extrema-and-asserted-ranking.md) · [Review and closure](docs/history/milestone-160-linked-extrema-and-asserted-ranking.md#2026-11-24-independent-review-and-closure) |
| M161: Nothing results in JVM applications | Closed after independent round 2. Offline suite passed 645 fresh tests in 557.1535537 s | [Spec 161](specs/161-nothing-results.md) · [Review and closure](docs/history/milestone-161-nothing-results.md#2026-11-24-independent-review-round-2-and-closure) |
| M162: original nothing getter | Closed after independent round 1. Offline suite passed 647 fresh tests in 571.9499044 s | [Spec 162](specs/162-original-nothing-getter.md) · [Review and closure](docs/history/milestone-162-original-nothing-getter.md#2026-11-24-independent-review-and-closure) |
| M163: optional reference expressions | Closed after independent round 1. Offline suite passed 649 fresh tests in 587.3065083 s | [Spec 163](specs/163-optional-reference-expressions.md) · [Review and closure](docs/history/milestone-163-optional-reference-expressions.md#2026-11-24-independent-review-and-closure) |
| M164: exhaustive type-case switches | Closed after independent round 1. Offline suite passed 651 fresh tests in 583.1063903 s | [Spec 164](specs/164-exhaustive-type-case-switches.md) · [Review and closure](docs/history/milestone-164-exhaustive-type-case-switches.md#2026-11-24-independent-review-and-closure) |
| M165: multiple exact catches | Closed after independent round 1. Offline suite passed 652 fresh tests in 532.7975393 s | [Spec 165](specs/165-multiple-exact-catches.md) · [Review and closure](docs/history/milestone-165-multiple-exact-catches.md#2026-11-24-independent-review-and-closure) |
| M166: Throwable transport and resource protocols | Closed after independent round 1. Offline suite passed 654 fresh tests in 591.3822399 s | [Spec 166](specs/166-throwable-transport-and-resource-protocols.md) · [Review and closure](docs/history/milestone-166-throwable-transport-and-resource-protocols.md#2026-11-24-independent-review-and-closure) |
| M167: single Destroyable resource | Closed after independent round 1. Offline suite passed 656 fresh tests in 601.5914375 s | [Spec 167](specs/167-single-destroyable-resource.md) · [Review and closure](docs/history/milestone-167-single-destroyable-resource.md#2026-11-24-independent-review-and-closure) |
| M168: single Obtainable resource | Closed after independent round 1. Offline suite passed 657 fresh tests in 597.9840541 s | [Spec 168](specs/168-single-obtainable-resource.md) · [Review and closure](docs/history/milestone-168-single-obtainable-resource.md#2026-11-24-independent-review-and-closure) |
| M169: ordered resource lists | Closed after independent round 1. Offline suite passed 658 fresh tests in 597.6811102 s | [Spec 169](specs/169-ordered-resource-lists.md) · [Review and closure](docs/history/milestone-169-ordered-resource-lists.md#2026-11-24-independent-review-and-closure) |
| M170: packaged R3 witness | Closed after independent round 1. Offline suite passed 659 fresh tests in 601.0565489 s | [Spec 170](specs/170-packaged-r3-witness.md) · [Review and closure](docs/history/milestone-170-packaged-r3-witness.md#2026-11-24-independent-review-and-closure) |
| M171: trusted JVM leaves | Closed after independent round 2. Clean offline check passed 663 fresh tests in 567.4480257 s | [Spec 171](specs/171-trusted-jvm-leaves.md) · [Review and closure](docs/history/milestone-171-trusted-jvm-leaves.md#2026-11-24-independent-review-and-closure) |
| M172: linked nullable Iterator | Closed after independent round 1. Clean offline check passed 664 fresh tests in 578.5651481 s | [Spec 172](specs/172-linked-iterator.md) · [Review and closure](docs/history/milestone-172-linked-iterator.md#2026-11-24-independent-review-and-closure) |
| M173: original JVM runtime and system objects | Closed after independent round 2. Clean offline check passed 667 fresh tests in 608.7177126 s | [Scope](specs/r4-runtime-system-proposal.md) · [Implementation, validation and review](docs/history/milestone-173-runtime-system.md) |
| M174: Boolean cases and reified iterator helpers | Closed after independent round 2. Clean offline check passed 669 fresh tests in 556.4269148 s | [Scope](specs/r4-nominal-descriptors-proposal.md) · [Review and closure](docs/history/milestone-174-nominal-descriptors.md#2026-11-24-independent-review-and-closure) |
| M175: Character and generic ordering and enumeration | Closed after independent round 2. Clean offline check passed 671 fresh tests in 586.1903982 s | [Scope](specs/r4-character-proposal.md) · [Review and closure](docs/history/milestone-175-character.md#2026-11-24-independent-round-2-and-closure) |
| M176: shared empty sequence and native Callable | Closed after independent round 4. Clean offline check passed 673 fresh tests in 580.7835131 s | [Scope](specs/r4-empty-sequence-proposal.md) · [Review and closure](docs/history/milestone-176-empty-sequence.md#2026-11-24-independent-round-4-and-closure) |
| M177: public one-element Tuple | Closed after independent round 2. Clean offline check passed 674 fresh tests in 619.0117047 s | [Approved scope](specs/r4-one-element-tuple-proposal.md#m177--construct-and-traverse-a-public-one-element-tuple) · [Review and closure](docs/history/milestone-177-one-element-tuple.md#2026-11-24-independent-round-2-and-closure) |
| M178: original emptyOrSingleton | Closed after independent round 2. Clean offline check passed 674 fresh tests in 625.5973674 s | [Approved scope](specs/r4-one-element-tuple-proposal.md#m178--execute-the-original-emptyorsingleton-function-across-artifacts) · [Review and closure](docs/history/milestone-178-empty-or-singleton.md#2026-11-24-independent-round-2-and-closure) |
| M179: clean-suite runtime | Closed after independent review. Final clean offline check passed the same 674 tests in 557.4902437 s | [Approved scope](specs/r4-suite-runtime-investigation.md) · [Review and closure](docs/history/milestone-179-suite-runtime.md#2026-11-25-independent-review-and-closure) |
| M180: original Singleton of Integer | Closed after independent round 2. Clean offline check passed 676 fresh tests in 551.579505 s | [Approved scope](specs/r4-singleton-map-nightly-proposal.md#m180--construct-and-traverse-the-original-singleton-of-integer) · [Review and closure](docs/history/milestone-180-singleton.md#2026-11-25-independent-round-2-and-closure) |
| M181: optional Singleton element descriptor | Closed after independent round 1. Clean offline check passed 678 fresh tests in 562.9731517 s | [Approved scope](specs/r4-singleton-map-nightly-proposal.md#m181--retain-optional-element-identity-through-singleton-and-its-cursor) · [Review and closure](docs/history/milestone-181-optional-singleton.md#2026-11-25-independent-round-1-and-closure) |
| M182: captured fixed-unary Callable | Closed after independent round 2. Clean offline check passed 680 fresh tests in 581.6924375 s | [Approved scope](specs/r4-singleton-map-nightly-proposal.md#m182--export-a-captured-fixed-unary-native-callable) · [Review and closure](docs/history/milestone-182-fixed-unary-callable.md#2026-11-25-independent-round-2-and-closure) |
| M183: original eager Singleton.map | Closed after independent round 2. Clean offline check passed 681 fresh tests in 595.4325293 s | [Approved scope](specs/r4-singleton-map-nightly-proposal.md#m183--link-and-execute-the-original-eager-singletonmap-override) · [Review and closure](docs/history/milestone-183-singleton-map.md#2026-11-25-independent-round-2-and-closure) |
| M184: original lazy Iterable.map | Closed after independent round 2. Clean offline check passed 681 fresh tests in 603.3814052 s | [Approved scope](specs/r4-singleton-map-nightly-proposal.md#m184--link-and-execute-the-original-lazy-iterablemap-default) · [Review and closure](docs/history/milestone-184-iterable-map.md#2026-11-25-independent-round-2-and-closure) |
| M185: packaged common map dispatch | Closed after independent round 3. Clean offline check passed 681 fresh tests in 601.9389039 s | [Approved scope](specs/r4-singleton-map-nightly-proposal.md#m185--dispatch-both-maps-through-one-packaged-ceylon-call-site) · [Review and closure](docs/history/milestone-185-packaged-map.md#2026-11-25-independent-round-3-and-closure) |
| M186: linked native String construction, code-point reads and pad | Closed after independent round 2. Clean offline check passed 677 fresh tests in 520.5473445 s | [Approved scope](specs/r4-text-list-witness-proposal.md#m186--linked-string-construction-code-point-reads-and-padding) · [Review and closure](docs/history/milestone-186-linked-string.md#2026-11-25-independent-round-2-and-closure) |
| M187: original everyPair and fixed-binary Callable | Closed after independent round 1. Clean offline check passed 678 fresh tests in 477.0801786 s and isolated replay matched | [Approved scope](specs/r4-text-list-witness-proposal.md#m187--fixed-binary-callable-through-original-everypair) · [Review and closure](docs/history/milestone-187-linked-every-pair.md#2026-11-25-independent-round-1-and-closure) |
| M188: native String and original List prefix in the packaged witness | Closed after independent round 1. Clean offline check passed 678 fresh tests in 574.5317948 s and isolated replay matched | [Approved scope](specs/r4-text-list-witness-proposal.md#m188--original-list-prefix-dispatch-in-the-packaged-witness) · [Review and closure](docs/history/milestone-188-packaged-text-list.md#2026-11-25-independent-round-1-and-closure) |
| M189: original language module and package descriptors | Closed after independent round 1. Clean offline check passed 681 fresh tests in 468.1182339 s and isolated replay matched | [Approved scope](specs/r4-language-descriptors-proposal.md#m189--build-and-verify-the-original-descriptors) · [Review and closure](docs/history/milestone-189-language-descriptors.md#2026-11-25-independent-round-1-and-closure) |
| M190: explicit language runtime registration and lookup | Closed after independent round 1. Clean offline check passed 681 fresh tests in 461.8085026 s and isolated replay matched | [Approved scope](specs/r4-language-descriptors-proposal.md#m190--register-the-explicit-artifact-for-runtime-metadata-lookup) · [Review and closure](docs/history/milestone-190-runtime-registration.md#2026-11-25-independent-round-1-and-closure) |
| M191: verified runtime-owned boxed Float | Closed after independent round 1. Clean offline check passed 683 fresh tests in 498.7587156 s and isolated replay matched | [Approved scope](specs/r4-boxed-float-proposal.md#m191--verify-one-runtime-owned-float) · [Review and closure](docs/history/milestone-191-boxed-float.md#2026-11-25-independent-round-1-and-closure) |
| M192: separately compiled Singleton<Float> transport | Closed after independent round 2. Clean offline check passed 684 fresh tests in 486.0067559 s and isolated replay matched | [Approved scope](specs/r4-boxed-float-proposal.md#m192--transport-float-through-the-original-singleton) · [Review and closure](docs/history/milestone-192-float-singleton.md#2026-11-25-independent-round-2-and-closure) |
| M198: original linked numeric protocols | Closed after independent round 1. Clean offline check passed 688 fresh tests in 533.3498381 s | [Contract](specs/r4-linked-number-protocols.md) · [Review and closure](docs/history/milestone-198-linked-number-protocols.md#2026-11-25-closure) |
| M199: boxed Float protocol dispatch | Closed after independent round 2. Clean offline check passed 688 fresh tests in 528.5389336 s | [Contract](specs/r4-boxed-float-protocols.md) · [Review and closure](docs/history/milestone-199-boxed-float-protocols.md#2026-11-25-closure) |
| M200: source Float Iterable | Closed after independent round 1. Clean offline check passed 688 fresh tests in 548.993741 s and matched timing resolved wrapper growth | [Contract](specs/r4-source-float-iterable.md) · [Review and closure](docs/history/milestone-200-source-float-iterable.md#2026-11-25-closure) |
| M201: linked Float sum and product | Closed after independent round 1. Clean offline check passed 688 fresh tests in 532.834938 s | [Contract](specs/r4-linked-float-aggregates.md) · [Review and closure](docs/history/milestone-201-linked-float-aggregates.md#2026-11-25-closure) |
| M202: deterministic private scalar helpers | Closed after independent round 1. Clean offline check passed 688 fresh tests in 533.7399824 s and isolated class outputs matched | [Contract](specs/r4-deterministic-scalar-helpers.md) · [Review and closure](docs/history/milestone-202-deterministic-scalar-helpers.md#2026-11-25-closure) |
| M203: rebuilt successor witness replay | Closed after independent round 1. Offline incremental suite passed 688 fresh tests in 527.9467171 s and both isolated witness replays matched | [Contract](specs/r4-successor-witness-replay.md) · [Review and batch closure](docs/history/milestone-203-successor-witness-replay.md#2026-11-26-closure) |
| M204: original two-operand Float extrema | Closed after independent round 1. Clean offline check passed 688 fresh tests in 548.4062856 s and matched timing passed | [Contract](specs/r4-float-pair-extrema.md) · [Review and closure](docs/history/milestone-204-float-pair-extrema.md#2026-11-26-closure) |
| M205: original Float constructor and direct members | Closed after independent round 1. Clean offline check passed 688 fresh tests in 538.0917452 s and matched timing passed | [Contract](specs/r4-float-direct-members.md) · [Review and closure](docs/history/milestone-205-float-direct-members.md#2026-11-26-closure) |
| M206: checked Float stream extrema | Closed after independent round 1. Clean offline check passed 688 fresh tests in 540.6727212 s and matched timing passed | [Contract](specs/r4-float-stream-extrema.md) · [Review and closure](docs/history/milestone-206-float-stream-extrema.md#2026-11-26-closure) |
| M207: linked Float parse result | Closed after independent round 1. Clean offline check passed 688 fresh tests in 544.4349275 s and matched timing passed | [Contract](specs/r4-float-parse-result.md) · [Review and closure](docs/history/milestone-207-float-parse-result.md#2026-11-26-closure) |
| M208: checked Float parser prerequisites | Closed after independent round 2. Clean offline check passed 688 fresh tests in 549.148869 s and matched timing passed | [Contract](specs/r4-float-parser-inputs.md) · [Review and closure](docs/history/milestone-208-float-parser-inputs.md#2026-11-26-closure) |
| M209: checked Float parser | Closed after independent round 1. Clean offline check passed 688 fresh tests in 549.1730724 s and matched timing passed | [Contract](specs/r4-float-parser.md) · [Review and closure](docs/history/milestone-209-float-parser.md#2026-11-26-closure) |
| M210: formatter StringBuilder | Closed after independent round 1. Clean offline check passed 688 fresh tests in 550.319678 s and matched timing passed | [Contract](specs/r4-float-string-builder.md) · [Review and closure](docs/history/milestone-210-float-string-builder.md#2026-11-26-closure) |
| M211: Float formatter helpers | Closed after independent round 1. Clean offline check passed 688 fresh tests in 542.7249885 s and matched timing passed | [Contract](specs/r4-float-format-helpers.md) · [Review and closure](docs/history/milestone-211-float-format-helpers.md#2026-11-26-closure) |
| M212: Float formatter | Closed after independent round 1. Clean offline check passed 688 fresh tests in 541.8159002 s and matched timing passed | [Contract](specs/r4-float-formatter.md) · [Review and closure](docs/history/milestone-212-float-formatter.md#2026-11-26-closure) |
| M213: Float indexed collections | Closed after independent round 2. Clean offline check passed 688 fresh tests in 544.8901443 s and matched timing passed | [Contract](specs/r4-float-indexed-collections.md) · [Review and closure](docs/history/milestone-213-float-indexed-collections.md#2026-11-26-closure) |
| M214: native Float Array storage | Closed after independent round 1. Clean offline check passed 688 fresh tests in 542.0759629 s and matched timing passed after removing observer compiler startup | [Contract](specs/r4-float-array-storage.md) · [Review and closure](docs/history/milestone-214-float-array-storage.md#2026-11-26-closure) |
| M215: public Float Array operations | Closed after independent round 2. The clean offline check passed 688 fresh tests in 546.0465754 s and the matched growth finding is closed | [Contract](specs/r4-float-array-operations.md) · [Review and closure](docs/history/milestone-215-float-array-operations.md#2026-11-26-closure) |
| M216: native Float sum and product | Closed after independent round 1. The clean offline check passed 688 fresh tests in 547.5441457 s and the matched growth finding is closed | [Contract](specs/r4-native-float-aggregates.md) · [Review and closure](docs/history/milestone-216-native-float-aggregates.md#2026-11-26-closure) |
| M217: native Float stream extrema | Closed after independent round 1. The clean offline check passed 688 fresh tests in 545.1977317 s and the matched growth finding is closed | [Contract](specs/r4-native-float-extrema.md) · [Review and closure](docs/history/milestone-217-native-float-extrema.md#2026-11-26-closure) |
| M218a: complete native JVM Float owner | Checkpoint closed after independent round 1. The clean offline check passed 688 fresh tests in 558.0359583 s and the matched growth finding is closed. M218f completes the source audit | [Contract](specs/r4-complete-native-float-owner.md) · [Review and closure](docs/history/milestone-218a-complete-native-float-owner.md#2026-11-26-closure) |
| M218b: checked Float calls and Object transport | Checkpoint closed after independent round 4. The clean offline check passed 688 fresh tests in 552.6576025 s and the timing finding is closed | [Contract](specs/r4-checked-float-calls.md) · [Review and closure](docs/history/milestone-218b-checked-float-calls.md#2026-11-26-closure) |
| M218c: standalone Float streams | Checkpoint closed after independent round 4. The clean offline check passed 688 fresh tests in 544.2722838 s and the timing finding is closed | [Contract](specs/r4-standalone-float-streams.md) · [Review and closure](docs/history/milestone-218c-standalone-float-streams.md#2026-11-26-closure) |
| M218d: checked Float callable references | Checkpoint closed after independent round 2. The clean offline check passed 688 fresh tests in 541.7784689 s and the timing finding is closed | [Contract](specs/r4-checked-float-callable-references.md) · [Review and closure](docs/history/milestone-218d-checked-float-callable-references.md#2026-11-26-closure) |
| M218e: formatter callable arities | Checkpoint closed after independent review. The clean offline check passed 688 fresh tests in 536.4417862 s and the timing finding is closed | [Contract](specs/r4-formatter-callable-arities.md) · [Review and closure](docs/history/milestone-218e-formatter-callable-arities.md#2026-11-26-closure) |
| M218f: constrained Float absence forwarding | Closed M218 after independent round 1. The clean offline check passed 688 fresh tests in 541.3837298 s and the timing finding is closed | [Contract](specs/r4-reified-float-absence.md) · [Review and closure](docs/history/milestone-218f-reified-float-absence.md#2026-11-26-closure) |
| M219: complete Float witness replay | Closed the M204–M219 batch after independent round 1. The incremental suite passed 688 fresh tests in 527.1085555 s. Two source-only builds matched both witnesses in all 16 relocated launches | [Contract](specs/r4-complete-witness-replay.md) · [Review and closure](docs/history/milestone-219-complete-float-witness-replay.md#2026-11-26-closure) |
| M220: descriptor-aware JVM frontend | Closed after independent round 2. The trusted frontend checks 215 of 223 original units cleanly. All 691 fresh offline tests passed in 548.241359 s | [Contract](specs/r4-descriptor-aware-jvm-frontend.md) · [Review and closure](docs/history/milestone-220-descriptor-aware-jvm-frontend.md#2026-11-26-closure) |
| M221: generic Java signatures in the trusted JVM frontend | Closed after independent round 1. The trusted frontend checks 218 of 223 original units cleanly. All 691 fresh offline tests passed in 544.6511516 s | [Contract](specs/r4-generic-java-platform-types.md) · [Review and closure](docs/history/milestone-221-generic-java-platform-types.md#2026-11-26-closure) |
| M222: complete descriptor-aware JVM frontend | Closed after independent round 1. All 223 original declaration units check cleanly against local JDK signatures. All 691 fresh offline tests passed in 532.674771 s | [Contract](specs/r4-complete-jvm-library-frontend.md) · [Review and closure](docs/history/milestone-222-complete-jvm-library-frontend.md#2026-11-26-closure-and-batch-reassessment) |
| M223: selected JVM leaves in the mixed library | Closed after independent round 1. The verified export supplies both emitted leaf bodies and a selection report. All 692 fresh offline tests passed in 568.3972248 s | [Contract](specs/r4-selected-jvm-leaves.md) · [Review and closure](docs/history/milestone-223-selected-jvm-leaves.md#2026-11-26-closure) |
| M224: selected JVM Contextual and resource protocols | Closed after independent round 1. A relocated Java consumer exercises the selected bodies, callable dispatch and cleanup. All 693 fresh offline tests passed in 560.9331601 s | [Contract](specs/r4-selected-contextual.md) · [Review and closure](docs/history/milestone-224-selected-contextual.md#2026-11-26-closure) |
| M225: native String and selected Category linkage | Closed after independent round 1. Separate Ceylon and Java callers verify the native-to-generated-to-native call path. All 694 fresh offline tests passed in 589.1847235 s | [Contract](specs/r4-selected-string-contains-every.md) · [Review and closure](docs/history/milestone-225-selected-string-contains-every.md#2026-11-26-closure-and-batch-reassessment) |
| M226: both checked Category membership defaults on native String | Closed after independent round 1. Separate callers verify both native bridges, exhaustion and guarded early exit. All 694 fresh offline tests passed in 578.4476243 s | [Contract](specs/r4-selected-string-contains-any.md) · [Review and closure](docs/history/milestone-226-selected-string-contains-any.md#2026-11-26-closure) |
| M227: native nullable Array and live List tail | Closed after independent round 1. The relocated JVM observer verifies native storage, copy routes and live view dispatch. All 694 fresh offline tests passed in 567.1192077 s | [Contract](specs/r4-selected-nullable-array.md) · [Review and closure](docs/history/milestone-227-selected-nullable-array.md#2026-11-26-closure) |
| M228: native Array snapshot and checked sequence views | Closed after independent round 2. The relocated JVM observer verifies snapshot isolation, nested views and bounded traversal. All 694 fresh offline tests passed in 568.860014 s | [Contract](specs/r4-selected-array-sequence.md) · [Review and closure](docs/history/milestone-228-selected-array-sequence.md#2026-11-26-closure) |
| M229: checked Iterable.sequence() default | Closed after independent round 1. The separately compiled Ceylon producer and relocated JVM caller verify one materialization and canonical Empty and Finished. All 694 fresh offline tests passed in 569.1917819 s | [Contract](specs/r4-selected-iterable-sequence.md) · [Review and closure](docs/history/milestone-229-selected-iterable-sequence.md#2026-11-26-closure-and-batch-reassessment) |
| M230: checked Iterable.collect default composition | Closed after independent round 1. The separately compiled Ceylon caller preserves descriptor and callable identity through virtual map and materialization. All 694 fresh offline tests passed in 575.6487828 s | [Contract](specs/r4-selected-iterable-collect.md) · [Review and closure](docs/history/milestone-230-selected-iterable-collect.md#2026-11-27-closure) |
| M231: selected ArraySequence slicing | Closed after independent round 1. A guarded Sequence caller dispatches the three checked refinements to native Array copies and preserves identity on the full directional branches. All 694 fresh offline tests passed in 567.3882984 s | [Contract](specs/r4-selected-array-sequence-slices.md) · [Review and closure](docs/history/milestone-231-selected-array-sequence-slices.md#2026-11-27-closure) |
| M232: selected Sequence and view spans | Closed after independent round 1. Guarded Ceylon calls exercise actual span refinements, and a separate JVM receiver exercises the inherited default. All 694 fresh offline tests passed in 569.4792707 s | [Contract](specs/r4-selected-sequence-view-spans.md) · [Review and closure](docs/history/milestone-232-selected-sequence-view-spans.md#2026-11-27-closure) |
| M233: selected JVM operatingSystem | Closed after independent round 1. A relocated Java consumer exercises all six checked getters and the JVM property body. All 694 fresh offline tests passed in 573.2033036 s | [Contract](specs/r4-selected-operating-system.md) · [Review and closure](docs/history/milestone-233-selected-operating-system.md#2026-11-27-closure) |
| M234: selected primitive-array wrappers | Closed after independent round 1. The build reproduces all eight full sources, and separate JVM consumers exercise the linked outer owners and primitive copy and clone. All 694 fresh offline tests passed in 578.0286513 s | [Contract](specs/r4-selected-primitive-array-wrappers.md) · [Review and closure](docs/history/milestone-234-selected-primitive-array-wrappers.md#2026-11-27-closure) |
| M235: selected JVM serialization helpers | Closed after independent round 1. A separately packaged JVM observer exercises the original NativeMap and NativeDeque bodies, reified map views and canonical Finished. All 694 fresh offline tests passed in 573.0222885 s | [Contract](specs/r4-selected-serialization-helpers.md) · [Review and closure](docs/history/milestone-235-selected-serialization-helpers.md#2026-11-27-closure) |
| M236.1: checked JVM emission foundation | Closed after independent round 2. A separate JVM observer exercises the original throw, the native Util delegate and the Variance cases. All 694 fresh offline tests passed in 570.8494264 s | [Contract](specs/r4-checked-emission-foundation.md) · [Review and closure](docs/history/milestone-236-1-checked-emission-foundation.md#2026-11-27-closure) |
| M237.1: native source staging foundation | Closed after independent round 1. The selected runtime links all 14 unchanged getter and capture helpers and reconciles its pinned native catalog. All 694 fresh offline tests passed in 582.3520424 s | [Contract](specs/r4-native-source-foundation.md) · [Review and closure](docs/history/milestone-237-1-native-source-foundation.md#2026-11-27-closure) |

The completed [library reuse investigation](specs/language-library-reuse-report.md)
provides roadmap R1–R5. The user approved M40 and M41 together within the
[first JVM language-library batch](specs/jvm-language-library-first-batch.md).

## R2 closure and open scope

On 2026-11-22 the user selected R2 closure as the planning priority, including
R3 prerequisites where needed. The [gate audit and proposed roadmap](specs/r2-closure-roadmap.md)
and [investigation evidence](docs/history/r2-closure-investigation.md) assess the
current implementation against the original inheritance, generic dispatch,
initialization and library-mode declaration gates. The approved A–C batch
closed as M127–M129, with independent review and one local commit per
milestone. Its application witnesses establish ordinary reference refinements,
declaration-site variance and closed generic-owner method dispatch.

[M130](specs/130-ordinary-superclass-construction.md) established ordered
concrete superclass construction, virtual dispatch and failure cutoff.
[M131](specs/131-generic-abstract-superclass-construction.md) completed
the representative R2-D witness with a closed generic abstract parent,
applied constructor inputs and formal method and getter dispatch. General
inheritance and constructor forms remain open.
[M132](specs/132-first-access-top-level-values.md) completed E for immutable
top-level values, including ordered dependencies, concurrent first access,
failure identity and defining-loader ownership.
[M133](specs/133-first-access-top-level-objects.md) completed F for ordinary
effectful top-level objects with implicit Basic ancestry, including mixed
value/object failures and cycles. [M134](specs/134-source-libraries-and-reference-bridges.md)
completed G with an entryless source JAR, the reviewed declaration and
classfile comparison, and a separately compiled Java consumer. The
consumer and the Ceylon source-batch caller matched the same oracle.
R2 is closed within the agreed representative boundaries. General
inheritance, broader library ABI and separately compiled Ceylon callers,
cross-thread initialization cycles, and execution of the full original
language library remain open.
[R2 reassessment](docs/history/milestone-134-source-libraries-and-reference-bridges.md#2026-11-23-r2-reassessment)

## Batch status and open scope

**R4 status.** M171 built the original JVM `identityHash` and `infinity`
implementations. M172 linked independent Ceylon producer and consumer JARs
through the original `Iterator<Integer?>` formal, library-owned Finished
singleton and shared Integer carrier. M173 added the original JVM `runtime`
and `system` objects. M174 added the original Boolean cases, both parse paths
and the native iterator helpers with the approved bounded nominal descriptor
ABI. M175 added the complete original native Character, the checked ordering
and enumeration protocols, and their default bodies. The 70-entry mixed
product reproduces from isolated sources. Separate Ceylon JARs and an
independent Java observer exercise the nullable iterator boundary, code
points and generic dispatch. [M175 review and closure](docs/history/milestone-175-character.md#2026-11-24-independent-round-2-and-closure)

M176 added the canonical empty sequence and iterator, bounded public List,
Sequential and Empty slots, and the complete original native Callable
interface. The 80-entry mixed product reproduces from isolated sources.
Separate Ceylon JARs and an independent Java observer exercise the shared
empty sequence and all 15 native Callable methods. Mixed applications also
exercise existing private sequence operations.
[M176 review and closure](docs/history/milestone-176-empty-sequence.md#2026-11-24-independent-round-4-and-closure)

The [approved M177–M178 batch](specs/r4-one-element-tuple-proposal.md) is
complete. Both milestones closed after independent round 2. The final
86-entry runtime executes both branches of the original `emptyOrSingleton`
across independently compiled artifacts and retains all 69 M177 classes.
[M178 review and closure](docs/history/milestone-178-empty-or-singleton.md#2026-11-24-independent-round-2-and-closure)

The [approved nightly batch](specs/r4-singleton-map-nightly-proposal.md)
began with [M179 suite runtime investigation](specs/r4-suite-runtime-investigation.md).
M179 is closed after independent review. The second canonical clean run
passed all 674 prior tests in 557.490 seconds, 68.107 seconds faster than
M178 and below the 560-second target.
[M179 review and closure](docs/history/milestone-179-suite-runtime.md#2026-11-25-independent-review-and-closure)
M180's original Singleton of Integer is closed after independent review.
M181's optional Integer Singleton, M182's captured fixed-unary Callable,
M183's eager Singleton.map, and M184's original lazy Iterable.map are
closed after independent review. M185's packaged common dispatch
witness is closed after independent round 3. The M179–M185 batch
approved on 2026-11-25 is complete. The user approved M186–M188
on 2026-11-25 with independent review and closure at each milestone.
M186 closed after independent review round 2, and M187 and M188 closed
after independent round 1. The approved batch is complete. The combined
packaged witness covers the native text and original List paths alongside
the earlier map checks. R4 remains open for the complete JVM product.
The accepted M188 timing baseline passed all 678 tests in 524.182 s after sharing CLI fixture setup. [Timing and coverage](docs/history/development-feedback.md#2026-11-25-m188-cli-fixture-setup-recovery)
The [M189–M190 batch](specs/r4-language-descriptors-proposal.md) is
complete after independent round 1 for each milestone. M189 processes
the seven pinned descriptors. M190 runs the packaged witness through
registration and lookup tied to the explicit verified artifact and its
defining loader. Its clean suite passed all 681 tests in 461.809 s.
The [M191–M192 batch](specs/r4-boxed-float-proposal.md) was approved
on 2026-11-25 with independent review and local closure at each
milestone. M191 closed after independent round 1. It adds the
verified runtime-owned Float with the native box, nominal descriptor,
equality and hash. M192 closed after independent round 2. It
retains the runtime Float across the original Singleton's first
and iterator slots and independently compiled producer and
consumer classes. The batch is complete. R4 remains open for the
complete reproducible JVM product.
[M192 review and closure](docs/history/milestone-192-float-singleton.md#2026-11-25-independent-round-2-and-closure) ·
[Batch reassessment](docs/history/milestone-192-float-singleton.md#2026-11-25-m191m192-batch-reassessment)
[M191 review and closure](docs/history/milestone-191-boxed-float.md#2026-11-25-independent-round-1-and-closure)
[M189 review and closure](docs/history/milestone-189-language-descriptors.md#2026-11-25-independent-round-1-and-closure)
[M190 review and closure](docs/history/milestone-190-runtime-registration.md#2026-11-25-independent-round-1-and-closure)
[M186 review and closure](docs/history/milestone-186-linked-string.md#2026-11-25-independent-round-2-and-closure) ·
[M187 review and closure](docs/history/milestone-187-linked-every-pair.md#2026-11-25-independent-round-1-and-closure) ·
[M188 review and closure](docs/history/milestone-188-packaged-text-list.md#2026-11-25-independent-round-1-and-closure)
Full collection dispatch,
Ranged, wider Callable signatures and String/List
interaction remain open. Descriptor subtype queries, model conversion and
source-generated reification remain open. R4 also requires the complete
trusted JVM source selection and implementation closure, reconciliation of
the target class and resource inventories, and separate collection and
scalar witnesses against the complete reproducible product.
[M174 review and closure](docs/history/milestone-174-nominal-descriptors.md#2026-11-24-independent-review-and-closure) ·
[Batch reassessment](docs/history/milestone-172-linked-iterator.md#2026-11-24-batch-reassessment) ·
[M173 proposal](specs/r4-runtime-system-proposal.md) ·
[M179–M185 batch reassessment](docs/history/milestone-185-packaged-map.md#2026-11-25-batch-reassessment) ·
[Approved M186–M188 text and List witness](specs/r4-text-list-witness-proposal.md) ·
[Gate audit and current reassessment](docs/history/r4-gate-audit.md#2026-11-25-reassessment-after-float-singleton-transport) ·
[Target inventory](docs/history/r4-inventory.md)

The [approved M193–M197 numeric witness batch](specs/r4-linked-numeric-witness-proposal.md)
will move Byte into the verified runtime, close its native implementation,
transport it through the original Singleton, and replay both R4 witnesses
with the expanded runtime. The user approved M193–M197 on 2026-11-25
for implementation, independent review and local closure at each milestone.
M193 implements the original runtime `Summable` and `Invertible` projections.
An independently compiled Ceylon source library exercises the inherited
`minus` body through the runtime interface. M193 closed after independent
round 2. M194 publishes the original Binary declaration, its inherited
`clear` body and the `set` default argument provider. M194 closed after
independent round 1. M195 publishes the complete pinned native Byte
with these runtime protocols and the existing Enumerable contract.
M195 closed after independent round 1. M196 adds runtime Byte
transport through the original Singleton's first and iterator slots.
M196 closed after independent round 1. M197 now replays the unchanged scalar
and extended combined witnesses against the same independently rebuilt
runtime and reconciles the numeric slice's class and resource inventory.
Independent round 1 approved M197 and the M193–M197 batch is closed.
R4 remains open for complete JVM source selection, the mixed runtime closure
and both witnesses on the complete artifact. The next Float group's Array
dependencies are recorded in the reassessment.
[M193 review and closure](docs/history/milestone-193-additive-protocols.md#2026-11-25-independent-round-2-and-closure)
[M194 review and closure](docs/history/milestone-194-binary-protocol.md#2026-11-25-independent-round-1-and-closure)
[M195 review and closure](docs/history/milestone-195-boxed-byte.md#2026-11-25-independent-round-1-and-closure)
[M196 review and closure](docs/history/milestone-196-byte-singleton.md#2026-11-25-independent-round-1-and-closure)
[M197 review and batch closure](docs/history/milestone-197-numeric-replay.md#2026-11-25-independent-round-1-and-batch-closure)

The [approved M198–M203 batch](specs/r4-float-witness-next-batch.md) adds
linked Float protocol dispatch and aggregation through the original Ceylon
loop bodies, stabilizes private scalar helper naming, and replays both R4
witnesses against the independently rebuilt successor. Native Array fast
paths and Float parse and format remain open. The user approved the batch
on 2026-11-25 for implementation, independent review and local closure
at each milestone. M198 closed after independent round 1. It publishes
the original Multiplicable, Numeric, Number and Exponentiable interfaces,
executes Number's checked defaults and links a distinct exponent through
a separately compiled Ceylon library and Java observer.
[M198 review and closure](docs/history/milestone-198-linked-number-protocols.md#2026-11-25-closure)

M199 closed after independent round 2. The verified runtime's Float
box implements Number<Float> and Exponentiable<Float,Float> through
selected native methods. Separate Ceylon and Java artifacts exercise
both views and retain native box identity at direct protocol boundaries.
[M199 review and closure](docs/history/milestone-199-boxed-float-protocols.md#2026-11-25-closure)

M200 closed after independent round 1. Separately compiled Ceylon
libraries use a source Iterable and fresh Iterators to traverse exact
runtime Float values and canonical Finished. The verified runtime
is byte-identical to M199.
[M200 review and closure](docs/history/milestone-200-source-float-iterable.md#2026-11-25-closure)

M201 closed after independent round 1. The verified Float class
publishes both original checked aggregate bodies. Source libraries and
packaged applications call them through the existing traversal ABI,
covering Empty, Float Singleton and the exact source Float Iterable.
[M201 review and closure](docs/history/milestone-201-linked-float-aggregates.md#2026-11-25-closure)

M202 closed after independent round 1. Canonical generic member roots
receive private helper bindings in deterministic order. Working and
source-only isolated compiler runs agree on every emitted scalar class,
generated source, source map and the 41-line oracle.
[M202 review and closure](docs/history/milestone-202-deterministic-scalar-helpers.md#2026-11-25-closure)

M203 closed after independent round 1, completing the approved M198–M203
batch. Working and source-only isolated builds reproduce the 130-entry
successor runtime and both witness oracles in four verified launch forms.
Each combined replay preserves the first 65 lines and adds five Float
observations. The scalar oracle remains 41 lines. The combined package uses
an explicit Java fixture adapter and a checked copy of the scalar launcher.
General Ceylon binary imports and registration of external dependency graphs
remain open.
[M203 review and batch closure](docs/history/milestone-203-successor-witness-replay.md#2026-11-26-closure)

R4 remains open for full JVM declaration selection, the mixed implementation
and artifact inventory, and both witnesses on the complete independently
rebuilt runtime.
[Batch reassessment and timing](docs/history/milestone-203-successor-witness-replay.md#2026-11-26-batch-reassessment)

The [approved M204–M219 batch](specs/r4-complete-float-witness-proposal.md)
closes the remaining Float member, text and collection paths before a
complete-owner audit and replay of both witnesses. The user approved the
batch on 2026-11-26. M204 closed after independent round 1. The verified
successor publishes the original two-operand Float extrema through direct
positional calls with finite values, signed zero, infinities and NaN
verified through separately compiled Ceylon consumers.
[M204 closure](docs/history/milestone-204-float-pair-extrema.md#2026-11-26-closure)

M205 closed after independent round 1. The verified runtime publishes
the original Float constructor and all 29 direct instance members for
positional calls. It retains the earlier numeric compatibility behavior
and the original comparison and overflow exceptions.
[M205 closure](docs/history/milestone-205-float-direct-members.md#2026-11-26-closure)

M206 closed after independent round 1. The successor executes the
original checked Float stream extrema with Null and Nothing absence.
The separate source-library path admits both exact Float producer shapes
and their cursors. Standalone calls use the established public Empty
and Float Singleton inputs under the earlier Float traversal boundary.
[M206 closure](docs/history/milestone-206-float-stream-extrema.md#2026-11-26-closure)

M207 closed after independent round 1. The verified runtime carries
the exact Float|ParseException result across separately compiled Ceylon
libraries. Both arms retain object identity and narrow through the
existing runtime Float and checked ParseException owners.
[M207 closure](docs/history/milestone-207-float-parse-result.md#2026-11-26-closure)

M208 closed after independent round 2. The verified runtime checks the
original Float parser unit, links the exact JDK conversion leaf and
executes the private Character suffix switch. Checked applications
exercise Unicode String traversal and slicing, Character range order
and inferred catch with the original exception-message fallback.
[M208 closure](docs/history/milestone-208-float-parser-inputs.md#2026-11-26-closure)

M209 closed after independent round 1. The successor compiles the checked
original parser state machine and publishes Float.parse and the nullable
parseFloat wrapper. Compiled calls preserve the public result carriers,
exact malformed-input diagnostics and raw Float success bits.
[M209 closure](docs/history/milestone-209-float-parser.md#2026-11-26-closure)

M210 closed after independent round 1. The successor checks the original
JVM StringBuilder source and links the formatter-reached operations,
including fluent identity, Unicode code points, live cursors and the
inherited membership loops. A direct builder operand for containsAny
uses the linked carrier. Exporting a builder through an Iterable
signature remains subject to the exact paired Iterable carrier guard.
[M210 closure](docs/history/milestone-210-float-string-builder.md#2026-11-26-closure)

M211 closed after independent round 1. It links the original checked Float
formatter helpers through the measured Math.log10 leaf and executes the
selected String repetition, reversal and Character Span traversal paths.
[M211 closure](docs/history/milestone-211-float-format-helpers.md#2026-11-26-closure)

M212 closed after independent round 1. It executes the original formatFloat
body and its Float.format caller with defaults, positional arguments and
named specified arguments. [M212 closure](docs/history/milestone-212-float-formatter.md#2026-11-26-closure)

M213 closed after independent round 2. It links the checked Iterable
index default, the List indexed override and live List rest. Source Float
lists preserve their identity across the two JVM interfaces.
[M213 closure](docs/history/milestone-213-float-indexed-collections.md#2026-11-26-closure)

M214 closed after independent round 1. It publishes the pinned Array
storage and cursor group for Ceylon Float, Java Float and Java Double.
It links the live List tail and preserves canonical Finished.
[M214 closure](docs/history/milestone-214-float-array-storage.md#2026-11-26-closure)

M215 closed after independent round 2. It links the public Ceylon Float
Array constructor, ofSize, reads and mutation and verifies the typed JVM
primitive backing aliases. [M215 closure](docs/history/milestone-215-float-array-operations.md#2026-11-26-closure)

M216 closed after independent round 1. It binds the pinned native Float
sum and product paths for Array, List and Iterator, including binary32
and binary64 accumulation. [M216 closure](docs/history/milestone-216-native-float-aggregates.md#2026-11-26-closure)

M217 closed after independent round 1. It binds full traversal for native
Float.min and Float.max and corrects the iterator minimum operator. The
[post-R6 follow-up](#post-r6-follow-up) tracks the separate original Ceylon
source defect. [M217 closure](docs/history/milestone-217-native-float-extrema.md#2026-11-26-closure)

M218a closed after independent round 1. It builds and verifies the complete
pinned JVM Float owner with the four Fenix service methods.
[M218a closure](docs/history/milestone-218a-complete-native-float-owner.md#2026-11-26-closure)

M218b closed after independent round 4. It supports direct specified named
Float calls, nested static import aliases and checked Object transport in
applications and separate source libraries. The canonical offline check
passed within budget after restoring early CLI worker admission.
[M218b closure](docs/history/milestone-218b-checked-float-calls.md#2026-11-26-closure)

M218c closed after independent round 4. Standalone Float producers and listed
streams can supply verified native inputs through closed absence views. Legacy
cursor and listing paths retain their private representation, and the staged
ordinary and registered programs preserve the 197-line predecessor prefix.
[M218c closure](docs/history/milestone-218c-standalone-float-streams.md#2026-11-26-closure)

M218d closed after independent round 2. The verified Float owner supports
fixed constructor, static and instance callable references in applications.
Transparent source class aliases support direct construction and qualify the
checked instance references. Both launchers preserve the 256-line prefix.
[M218d closure](docs/history/milestone-218d-checked-float-callable-references.md#2026-11-26-closure)

M218e closed after independent review. Both formatter declarations support
inferred application callables with arities one through five and fixed
views. The callable bodies use the original definition-owned defaults.
[M218e closure](docs/history/milestone-218e-formatter-callable-arities.md#2026-11-26-closure)

M218f closed after independent round 1, completing the approved M218 Float
source acceptance audit. Constrained application helpers and local polymorphic
extrema forward the checked absence descriptor. The complete runtime retains
all 38 checked Float bindings and removes the remaining Float linkage omission.
The original source audit has 45 runnable cases. Its two well-typed backend
exclusions exercise ordinary Object equality independently of Float.
[M218 closure](docs/history/milestone-218f-reified-float-absence.md#2026-11-26-closure)

M219 closed after independent round 1, completing the approved M204–M219
Float batch. Two independent source-only rebuilds produce the same verified
160-entry runtime, scalar and combined application payloads and five separate
Ceylon libraries. All 16 relocated launches match the 41-line scalar and
377-line combined oracles. The combined witness preserves the original 70
observations and appends 307 Float observations. The runtime growth finding
is closed.
[M219 review and batch closure](docs/history/milestone-219-complete-float-witness-replay.md#2026-11-26-closure)

The broader R4 gate remains open for complete JVM declaration selection and
the full mixed library inventory and witness replay. Propose the next bounded
R4 increment from those open requirements.
[R4 acceptance](specs/language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)

The [approved M163–M170 batch](specs/jvm-r3-control-and-resources-proposal.md)
targets observable gaps in R3 expression and control execution, including
resource lifetime. It ends with a packaged witness and an audit of reference
conversions and the exercised class closure. The user approved implementation,
independent review and local closure commits on 2026-11-24. All eight
milestones are closed. R3 is closed within the agreed representative
application boundary. M170 verifies identical packaged behavior across
five launch forms and records the shipped and reachable class closure.
General control and resource shapes, the outstanding resource evaluation
ordering decision, and execution of the full original JVM library remain open.
[Batch reassessment](docs/history/milestone-170-packaged-r3-witness.md#2026-11-24-batch-reassessment) ·
[R3 exit audit](docs/history/r3-exit-audit.md#r3-exit-assessment)

The approved [M161–M162 batch](specs/jvm-nothing-results-and-original-getter-proposal.md)
is closed after independent review. M161 established abrupt completion for
selected application expressions with checked `Nothing` results. M162 executes
the complete original `nothing` unit from an embedded class directory and an
ordering-linked application JAR with the existing AssertionError owner.
Standalone getter publication remains deferred until a separate consumer
needs that owner.
[Batch reassessment](docs/history/milestone-162-original-nothing-getter.md#2026-11-24-batch-reassessment)

The approved M152–M160 batch is closed after independent review and
one local commit per milestone.
[M152](specs/152-ordered-scalar-boolean-assertions.md) adds ordered
scalar Boolean assertions, source-derived messages and failure cutoff.
[M153](specs/153-exists-assertion-text-bindings.md) adds the checked
`String?` to `String` binding in a single positive `exists` assertion.
[M154](specs/154-ordered-mixed-assertion-conditions.md) combines
Boolean, text presence and exact Integer type conditions.
[M155](specs/155-exact-assertion-error-catch.md) adds construction,
explicit throw, catch and rethrow of the original AssertionError.
[M156](specs/156-catchless-try-finally.md) adds catchless cleanup
with the established effect and failure semantics.
[M157](specs/157-standalone-comparable-runtime.md) publishes the
checked original Comparable defaults in the standalone ordering JAR.
[M158](specs/158-standalone-ordering-extrema.md) adds the complete
original smallest and largest units to the standalone ordering JAR.
[M159](specs/159-linked-comparable-runtime.md) links checked
Comparable classes and virtual slots to the ordering JAR.
[M160](specs/160-linked-extrema-and-asserted-ranking.md) binds
eligible extrema calls to the ordering JAR and packages the asserted
ranking witness. All three linked launch forms produce the same
38 lines under `java.base`. Wider assertion and exception handling
and further standalone language-library coverage remain open.
[Batch reassessment](docs/history/milestone-160-linked-extrema-and-asserted-ranking.md#2026-11-24-batch-reassessment)

The approved M147–M151 overnight batch is closed after independent
review and one local commit per milestone.
[M147](specs/147-exhaustive-singleton-switch-statements.md) supports
exhaustive switch statements on already supported source enumerations and the
original Comparison. [M148](specs/148-exhaustive-singleton-switch-expressions.md)
extends the same cases to non-null Integer, Boolean and String results.
[M149](specs/149-standalone-comparison-runtime.md) emits the checked original
Comparison owners in a standalone JVM library product.
[M150](specs/150-linked-comparison-runtime.md) links that product in Ceylon
applications. [M151](specs/151-linked-comparison-classname-and-batch-exit.md)
adds linked Comparison support to `className` and the packaged batch
witness. It matched 36 lines in linked classes, a plain JAR and an
executable JAR under `java.base`. The 28-line portable witness runs
with embedded Comparison and with both earlier runtime products.
Richer case and selector forms, wider result carriers and broader
original-source reuse remain open at this checkpoint.
[Batch reassessment](docs/history/milestone-151-linked-comparison-classname-and-batch-exit.md#2026-11-24-batch-reassessment)

The approved M135–M137 R3 batch is closed after independent review and one
local commit per milestone. [M135](specs/135-shared-integer-capture.md) adds
shared mutable Integer capture. [M136](specs/136-typed-catch-and-throw.md)
adds typed throw and catch. [M137](specs/137-lazy-map-capture-and-throw.md)
runs both through the original lazy `Iterable.map` body with a six-line
trace in embedded and boxed-linked class directories and JARs.
[Batch closure](docs/history/milestone-137-lazy-map-capture-and-throw.md#2026-11-23-independent-review-and-batch-closure)

The approved M138–M140 follow-on is closed after independent review and one
local commit per milestone. [M138](specs/138-inline-nullable-entry-map.md)
established the inline nullable Entry callback in the original lazy map.
[M139](specs/139-typed-catch-finally.md) added optional cleanup to the
application typed catch. The [M140 capstone](specs/140-lazy-entry-map-capture-and-cleanup.md)
matched the 12-line trace in embedded and boxed-linked class directories and
JARs and completed the representative R3 record-mapping witness. Broader
capture, defaulted and variadic calls, general unions and exception handling,
resource lifetime, the reference conversion audit, and the library closure
and ABI remain open.
[Batch closure](docs/history/milestone-140-lazy-entry-map-capture-and-cleanup.md#2026-11-23-independent-review-and-batch-closure) ·
[R3 reassessment](docs/history/milestone-140-lazy-entry-map-capture-and-cleanup.md#2026-11-23-r3-reassessment)

The approved M141–M143 call-argument batch is closed after independent
review and one local commit per milestone. Ordinary top-level application
functions support [positional defaults](specs/141-positional-default-arguments.md),
[named specified arguments](specs/142-named-specified-arguments.md), and
[listed Integer variadics](specs/143-listed-integer-variadic-calls.md).
The combined program matched a 32-line oracle in five embedded and
boxed-linked Java launches at the M143 checkpoint.
[Batch closure](docs/history/milestone-143-listed-integer-variadic-calls.md#2026-11-23-independent-review-and-batch-closure) ·
[R3 reassessment](docs/history/milestone-143-listed-integer-variadic-calls.md#2026-11-23-batch-reassessment)

The approved M144–M146 batch is closed after independent review and one
local commit per milestone.
[M144](specs/144-listed-nonempty-integer-variadic-calls.md) established listed
`Integer+` calls with typed first access and repeated traversal.
[M145](specs/145-final-spread-integer-variadic-calls.md) added one final
spread of a saved `Integer[]` into the admitted `Integer*` call form.
[M146](specs/146-nonempty-spread-and-variadic-batch-exit.md) added final
spreads into `Integer+` and extended the packaged witness to 93 lines
across five embedded and boxed-linked launches.
[Batch closure](docs/history/milestone-146-nonempty-spread-and-variadic-batch-exit.md#2026-11-23-independent-review-and-batch-closure) ·
[R3 reassessment](docs/history/milestone-146-nonempty-spread-and-variadic-batch-exit.md#2026-11-23-batch-reassessment)

The [M100–M110 paired-stream batch](specs/jvm-paired-streams-proposal.md)
was approved on 2026-11-21 and is closed through M110. The final CLI
program queries, folds, maps, zips and binds pairs using original
library bodies. It matched its ten-line oracle in embedded and linked
class directories and executable JARs.
[Eager stage checkpoint](docs/history/milestone-104-nullable-paired-inputs.md#2026-11-21-eager-stage-checkpoint) ·
[Lazy stage checkpoint](docs/history/milestone-108-zip-pairs.md#2026-11-22-lazy-stage-checkpoint) ·
[Batch closure](docs/history/milestone-110-fixed-pair-traversal.md#2026-11-22-independent-review-round-1-and-batch-closure)

The [M111–M122 Entry and indexed-stream batch](specs/jvm-entry-indexed-streams-proposal.md)
was approved and closed on 2026-11-22 with twelve independently
reviewed milestones and one local closure commit each. The record and
consumer stage, original producer stage and complete batch program
matched their 10-, 24- and 12-line oracles in embedded and linked class
directories and executable JARs. The accepted suite leaves 15.94
seconds of timing headroom.
[Record stage checkpoint](docs/history/milestone-114-keyed-traversal.md#2026-11-22-record-stage-checkpoint) ·
[Original producer stage checkpoint](docs/history/milestone-118-indexed-owners.md#2026-11-22-original-producer-stage-checkpoint) ·
[Batch reassessment](docs/history/milestone-122-unzip-entries.md#2026-11-22-batch-reassessment)

The capstone executes original Entry, zipEntries, indexed and
unzipEntries paths within the approved element and owner domains.
The [M123–M126 fixed-pair search and projection batch](specs/jvm-fixed-pair-search-and-projection-proposal.md)
closed on 2026-11-22 with four independently reviewed milestones and
one local closure commit each. The packaged capstone executes original
`zipPairs`, `unzipPairs`, both `Iterable.map` projections and
`findPair`. It matched its six-line oracle in embedded and explicitly
linked class directories and executable JARs. The maintained suite has
13.22 seconds of timing headroom at closure.
Pair materialization and a separate-compilation prototype for collection
producers and consumers remain open.
[Batch closure and reassessment](docs/history/milestone-126-unzip-pairs.md#2026-11-22-batch-closure-and-reassessment)

The [fixed-pair snapshot proposal](specs/jvm-fixed-pair-snapshots-proposal.md)
remains deferred. It extends the existing zipped row stream through
Array and Sequence snapshots, original navigation and query bodies, and
packaged unzip of a saved snapshot. The staged checker accepted the
capstone. The JVM baseline rejected its new paths with located diagnostics.
Its scope and prerequisites are open for later planning. Separate compilation
for Ceylon consumers remains an open architectural checkpoint.

All eight milestones in M58–M65 are closed. The combined projection,
navigation and sort program matched its 17-line oracle in four launch
configurations, including explicit local runtime linkage.
[Batch closure](docs/history/milestone-65-sequence-sort.md#2026-11-20-milestone-and-batch-closure) ·
[Batch reassessment](docs/history/milestone-65-sequence-sort.md#2026-11-20-batch-reassessment)

The user approved the [M66–M79 batch](specs/jvm-sequence-views-range-tuple-proposal.md)
on 2026-11-20 with independent review and one local commit per milestone.
All fourteen milestones are closed. The sequence view stage exit matched
its 27-line oracle in four launch configurations, including explicit
local runtime linkage.
The [Range checkpoint](docs/history/milestone-72-sequence-view-sort.md#2026-11-20-range-checkpoint)
confirmed the bounded M73–M75 route. The
[Tuple checkpoint](docs/history/milestone-75-integer-range-collections.md#2026-11-20-tuple-checkpoint)
confirmed the bounded M76–M79 route. The final batch program passed with
exact stdout `range`, `1`, and `2`, empty stderr, and exit 0 under
`--limit-modules java.base` in embedded and explicitly linked class
directories and JARs.
[Sequence view stage exit](docs/history/milestone-72-sequence-view-sort.md#2026-11-20-sequence-view-stage-exit) ·
[M66–M79 batch closure](docs/history/milestone-79-tuple-conversion.md#2026-11-20-milestone-and-batch-closure)

General Tuple slicing, serialization, a standalone Tuple runtime
ABI, and wider Iterable transport for converted tails remain open.

The user approved M80–M82 on 2026-11-20 with independent review and
one local commit per milestone. All three milestones are closed. The
batch exit composes lazy chaining, a saved sequence join and native
Tuple append. It prints `tag` followed by `0` through `5` on separate
lines in embedded and explicitly linked class directories and JARs
under `--limit-modules java.base`. Each launch exited 0 with empty
stderr.
[Approved batch](specs/jvm-collection-composition-proposal.md) ·
[Final program](jvm/src/test/resources/programs/streams/collection-composition-batch-exit.ceylon) ·
[Output oracle](jvm/src/test/resources/programs/streams/collection-composition-batch-exit.txt) ·
[M80–M82 closure](docs/history/milestone-82-native-tuple-append.md#2026-11-20-milestone-and-batch-closure)

The user approved the [M83–M85 batch](specs/jvm-chain-queries-proposal.md)
on 2026-11-20. All three milestones are closed after independent review
and local commits. The final program prints `false`, `4`, `true`, `true`,
`2`, `2`, `4`, `1`, `2`, `3`, `4` on separate lines before exercising
the prior traversal, materialization, sequence join and Tuple append.
Embedded and explicitly linked class directories and JARs match the
complete 36-line oracle with empty stderr and exit 0 under
`--limit-modules java.base`.
[Final program](jvm/src/test/resources/programs/streams/collection-composition-batch-exit.ceylon) ·
[Output oracle](jvm/src/test/resources/programs/streams/collection-composition-batch-exit.txt) ·
[Batch closure](docs/history/milestone-85-lazy-chain-searches.md#2026-11-20-milestone-and-batch-closure)

The user approved the [M86–M88 batch](specs/jvm-joined-sequence-slicing-proposal.md)
on 2026-11-20 with independent review and one local commit per successful
milestone. All three milestones closed after independent review and local
commits. The stage program prints `3`, `2`, `3`, `2`, `1`, `2`, `3`, `4`,
`2`, `3` and `0` on separate lines. Embedded and explicitly linked class
directories and JARs matched this oracle under `--limit-modules java.base`.
[Batch closure](docs/history/milestone-88-joined-directional-slices.md#2026-11-20-milestone-and-batch-closure)

The user approved the [M89–M99 overnight batch](specs/jvm-sequence-and-tuple-overnight-proposal.md)
on 2026-11-20 with independent review and one local commit per successful
milestone. The M89–M91 first stage is closed. M89 closed under its timing
exception, and its repeat later measured 537.945818 seconds. M90
and M91 completed under the standard timing requirement. The stage
program prints `1, 2, 3, 4, 1, 2, 3, 4, 4, 4, 0, 0` on separate lines
in all four CLI package forms. The M92–M94 second stage is closed.
Inclusive, directional and measured native slices now execute on
closed scalar Tuples. The M95–M97 third stage is closed. It uses
the original Sequence reversal view and dispatches native span and
measure across ArraySequence and joined terminals. The stage program
traverses the descending crossing span and returns the captured
sequence at the measured join seam in all four package forms.
The M98–M99 final stage is closed. A shared helper splits a
prefixed Tuple and the caller binds both halves in one two-name
immutable statement. The exact overnight program matched its
12-line oracle in standalone and linked class directories and
executable JARs. All eleven milestones are closed after independent
review and one local commit per milestone.
[M89 closure](docs/history/milestone-89-sequence-valued-tuple-pairs.md#2026-11-21-independent-review-round-3-and-closure) ·
[M90 closure](docs/history/milestone-90-ordinary-sequence-split.md#2026-11-21-independent-review-round-1-and-closure) ·
[M91 closure](docs/history/milestone-91-joined-sequence-split.md#2026-11-21-independent-review-round-1-and-closure) ·
[M92 closure](docs/history/milestone-92-closed-tuple-inclusive-span.md#2026-11-21-independent-review-round-1-and-closure) ·
[M93 closure](docs/history/milestone-93-closed-tuple-directional-spans.md#2026-11-21-independent-review-round-1-and-closure) ·
[M94 closure](docs/history/milestone-94-closed-tuple-measure.md#2026-11-21-independent-review-round-1-and-closure) ·
[M95 closure](docs/history/milestone-95-tuple-reversal.md#2026-11-21-independent-review-round-1-and-closure) ·
[M96 closure](docs/history/milestone-96-open-tuple-span.md#2026-11-21-independent-review-round-1-and-closure) ·
[M97 closure](docs/history/milestone-97-open-tuple-measure.md#2026-11-21-independent-review-round-1-and-closure) ·
[M98 closure](docs/history/milestone-98-tuple-split.md#2026-11-21-independent-review-round-1-and-closure) ·
[M99 and batch closure](docs/history/milestone-99-tuple-let.md#2026-11-21-independent-review-round-1-and-batch-closure) ·
[Final stage oracle](docs/history/milestone-99-tuple-let.md#2026-11-21-overnight-stage-oracle)
M89–M91 retain the [saved-sequence split scope](specs/jvm-sequence-split-proposal.md)
and prove that both halves retain their original owners and dispatch.
M92–M97 extend that work to native Tuple slicing, preserving checked
positions and dispatch across the prefix and terminal. M98–M99 split a
physical Tuple and bind both returned halves through a two-name `let`.
Each milestone has its own executable result, timed fresh-suite evidence
and independent review. The next milestone needs a scope decision.
Open candidates include broader Tuple append and collection dispatch,
additional pattern forms, and standalone language library linkage.
[Split investigation](docs/history/milestone-88-joined-directional-slices.md#2026-11-20-next-batch-investigation) ·
[Tuple probe](docs/history/milestone-88-joined-directional-slices.md#2026-11-20-overnight-batch-probe)

## Latest completed milestone: M117

Original `Iterable.indexed` opens its source on demand, with zero-based
cursor-local counters and nullable items distinct from Finished.
Independent round two approved the corrected source refinement
boundary after 557 fresh tests passed in 569.2024 seconds.
[M117 review and closure](docs/history/milestone-117-iterable-indexed.md#2026-11-22-independent-review-round-2-and-closure)

## Previous completed milestone: M116

Original `zipEntries` calls original `mapPairs` with the closed
Entry constructor adapter. Its result keeps the checked absence
and opens fresh cursors for each traversal. Independent round one
approved the frozen candidate after 555 fresh tests passed in
573.7757824 seconds.
[M116 review and closure](docs/history/milestone-116-zip-entries.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M115

A direct typed helper invokes the original closed Entry constructor
through an adapter with String and Integer inputs. Independent round
one approved the frozen candidate and verified the existing carrier
and callback scope. The fresh suite passed 554 tests in 578.8888542
seconds.
[M115 review and closure](docs/history/milestone-115-entry-constructor-callback.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M114

Keyed traversal reads each yielded Entry once and binds its checked
key and item in the ordinary stream loop. Independent round one
approved the frozen candidate after 552 fresh tests passed in
567.8693159 seconds and rechecked all four stage launches.
[M114 review and closure](docs/history/milestone-114-keyed-traversal.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M113

Listed Entry streams preserve checked element types and absence through
direct helpers. Ordinary loops and independent cursors preserve ordered
construction and distinguish null items from exhaustion. Independent
round one approved the corrected candidate after 549 fresh tests passed
in 561.5062366 seconds.
[M113 review and closure](docs/history/milestone-113-listed-entry-streams.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M112

The original `Entry.pair` getter returns a fixed pair whose checked
positions bind through `let`. Integer-key entries also carry Integer,
String and nullable String items. Independent round one approved
the frozen candidate after 547 fresh tests passed in 562.9216584 seconds.
[M112 review and closure](docs/history/milestone-112-entry-pair.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M111

The JVM constructs closed `String->Integer` entries with `->` and the
original positional constructor. Exact typed helpers carry the result
and `key` and `item` return the original stored values. Independent round
two approved plain and aliased imports after 546 fresh tests passed in
563.6548422 seconds.
[M111 review and closure](docs/history/milestone-111-closed-entry.md#2026-11-22-independent-review-round-2-and-closure)

## Previous completed milestone: M110

A direct traversal binds the two checked positions from one saved
pair and uses the ordinary loop targets. Independent round one
approved the frozen candidate after 543 fresh tests passed in
560.0748526 seconds and rechecked the staged batch oracle.
[M110 review and batch closure](docs/history/milestone-110-fixed-pair-traversal.md#2026-11-22-independent-review-round-1-and-batch-closure)

## Previous completed milestone: M109

Original `Iterable.paired` seeds each new cursor and yields adjacent
Integer or nullable Integer pairs. The canonical Empty override returns
itself even through a widened receiver. Independent round one approved
the candidate after 539 fresh tests passed in 546.3620343 seconds.
[M109 review and closure](docs/history/milestone-109-iterable-paired.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M108

Original `zipPairs` supplies its typed Tuple callback to original
`mapPairs`. The result preserves checked absence and yields fresh
pairs on each traversal. Independent round one approved the candidate
after 536 fresh tests passed in 550.3641983 seconds.
[M108 review and closure](docs/history/milestone-108-zip-pairs.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M107

Listed streams of fixed pairs cross direct helpers and preserve
checked positional types during traversal and `let` binding.
Replay evaluates each pair's positions in source order. Independent
round two approved the corrected shorthand admission after 533
fresh tests passed in 547.2774386 seconds.
[M107 review and closure](docs/history/milestone-107-fixed-pair-streams.md#2026-11-22-independent-review-round-2-and-closure)

## Previous completed milestone: M106

Original `mapPairs` retains the checked nonempty guarantee when
both Integer inputs are nonempty. The result crosses a direct
nonempty helper, widens and remains lazy. Independent round one
approved the frozen candidate after 530 fresh tests passed in
543.3880494 seconds.
[M106 review and closure](docs/history/milestone-106-map-pairs-absence.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M105

The verified original `mapPairs` wrapper delays opening both Integer
cursors until iterator creation. Each cursor progresses independently
and runs the original ordered `next()` body. Independent round one
approved the frozen candidate after 528 fresh tests passed in
542.6845972 seconds.
[M105 review and closure](docs/history/milestone-105-lazy-map-pairs.md#2026-11-22-independent-review-round-1-and-closure)

## Previous completed milestone: M104

The original eager pair operations now transport nullable Integer
on either side. A single program can call the same operation
with multiple exact signatures. String/Integer predicates and
effects also execute. Independent round one approved the frozen
candidate after 526 fresh tests passed in 539.9623149 seconds.
[M104 review and closure](docs/history/milestone-104-nullable-paired-inputs.md#2026-11-21-independent-review-round-1-and-closure)

## Previous completed milestone: M103

The unchanged `foldPairs` body folds two exact Integer streams
through a ternary Integer callback. It threads the accumulator
in pair order and returns the seed unchanged when either side
yields no pair. Independent round one approved the frozen candidate
after 525 fresh tests passed in 554.8286725 seconds.
[M103 review and closure](docs/history/milestone-103-fold-pairs.md#2026-11-21-independent-review-round-1-and-closure)

## Previous completed milestone: M102

The unchanged `eachPair` body visits two exact Integer streams in
lockstep with a binary `void` callback. A throwing callback stops
iteration at the first failure. Independent round one approved the
frozen candidate after 523 fresh tests passed in 550.5064133 seconds.
[M102 review and closure](docs/history/milestone-102-each-pair.md#2026-11-21-independent-review-round-1-and-closure)

## Previous completed milestone: M101

The unchanged `anyPair` and `everyPair` bodies traverse exact Integer
streams in lockstep. Binary Boolean callbacks can decide the result
before exhaustion. Independent round one approved the frozen candidate
after 521 fresh tests passed in 556.1514982 seconds.
[M101 review and closure](docs/history/milestone-101-paired-predicates.md#2026-11-21-independent-review-round-1-and-closure)

## Previous completed milestone: M100

Two checked `!is Finished` Iterator bindings in an `if` or `while`
pull left to right and expose each successful binding to the next clause
or body. An exhausted left cursor skips the right pull. The warm
prescribed run passed all 519 tests in 673.9435539 seconds. The user
accepted the 552.1561107-second diagnostic run with `--no-daemon`
for M100 closure after independent round 1 approval.
[M100 review and closure](docs/history/milestone-100-ordered-cursor-conditions.md#2026-11-21-independent-review-round-1-and-closure)

## Previous completed milestone: M99

A checked two-position Tuple let evaluates its RHS once and
binds the two positions in order. Scalar position types and
possible sequence owners are preserved across the new names.
Independent round one approved the corrected frozen candidate
after 516 fresh tests passed in 546.4485202 seconds.
[M99 and batch closure](docs/history/milestone-99-tuple-let.md#2026-11-21-independent-review-round-1-and-batch-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m99-offline-completion)

## Previous completed milestone: M98

Tuples inherit the original Sequence split body and dispatch its two
directions through the native Tuple guards. Typed helpers preserve
the possible owners of both halves, including a closed tagged pair.
Independent round one approved the frozen candidate after 511 fresh
tests passed in 532.845247 seconds.
[M98 review and closure](docs/history/milestone-98-tuple-split.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m98-offline-completion)

## Previous completed milestone: M97

Measured brackets and direct calls cross admitted Tuple terminals.
Terminal-only cuts return the original terminal's result, crossing
cuts retain that result behind a copied prefix, and an exact prefix
boundary still calls terminal measure with length zero. Independent
round one approved the frozen candidate after 508 fresh tests passed
in 541.0312933 seconds.
[M97 review and closure](docs/history/milestone-97-open-tuple-measure.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m97-offline-completion)

## Previous completed milestone: M96

Native Tuple spans dispatch across widened Empty, ArraySequence and
integer-domain joined terminals. Terminal-only cuts retain the
terminal's result, and descending crossing cuts reverse a reconstructed
Tuple. A suffix at a nonempty seam retains its checked type.
Independent round one approved the frozen candidate after 505 fresh
tests passed in 533.5184475 seconds.
[M96 review and closure](docs/history/milestone-96-open-tuple-span.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m96-offline-completion)

## Previous completed milestone: M95

Admitted closed and open Integer or nullable Integer Tuples inherit
the original Sequence reversal view. Replaying the view opens a
fresh cursor, and double reversal returns the same Tuple by identity.
Direct sequence helpers read endpoints, index and size and traverse
the view. Independent round one approved the frozen candidate after
502 fresh tests passed in 530.3977558 seconds.
[M95 review and closure](docs/history/milestone-95-tuple-reversal.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m95-offline-completion)

## Previous completed milestone: M94

Closed scalar Tuples execute native measure through brackets and
direct calls. Negative starts adjust length with signed Integer
wraparound before the size read. A nonempty result copies its
prefix and nullability metadata, and the exact prefix boundary
dispatches Empty.measure. Independent round one approved the frozen
candidate after 499 fresh tests passed in 527.2148273 seconds.
[M94 review and closure](docs/history/milestone-94-closed-tuple-measure.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m94-offline-completion)

## Previous completed milestone: M93

Closed scalar Tuples execute the native prefix and suffix guards
through brackets and direct calls. A literal suffix carries its
checked positions through immutable locals and typed helpers.
Independent round one approved the frozen candidate after 496 fresh
tests passed in 521.8362189 seconds.
[M93 review and closure](docs/history/milestone-93-closed-tuple-directional-spans.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m93-offline-completion)

## Previous completed milestone: M92

Closed scalar Tuples execute native inclusive spans through brackets
and direct calls. The first Integer bound is narrowed before size is
read. Valid nonempty spans copy the prefix and its nullability metadata.
Disjoint intervals give canonical Empty. Independent round one approved
the frozen candidate after 493 fresh tests passed in 527.8028134 seconds.
[M92 review and closure](docs/history/milestone-92-closed-tuple-inclusive-span.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m92-offline-completion)

## Previous completed milestone: M91

The original JoinedSequence split returns both captured references at
the seam and reads only the left size once. Its lexical fallback uses
the original directional operations on the physical owner. The two
positions carry the joined-owner restrictions through projection and
typed helpers. Independent round one approved the frozen candidate
after 490 fresh tests passed in 535.5787765 seconds.
[M91 review and closure](docs/history/milestone-91-joined-sequence-split.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m91-offline-completion)

## Previous completed milestone: M90

ArraySequence and Empty execute their original split bodies through
the same typed helper. The two returned positions retain endpoint
identities, and partial ArraySequence results have independent
backings. The offline suite passed 487 fresh tests in 533.1850627
seconds, and independent round one approved the frozen candidate.
[M90 review and closure](docs/history/milestone-90-ordinary-sequence-split.md#2026-11-21-independent-review-round-1-and-closure) ·
[Timed completion](docs/history/development-feedback.md#2026-11-21-m90-offline-completion)

## Previous completed milestone: M89

Fixed Tuple pairs now carry matching Integer or nullable Integer
sequences through immutable locals and typed helpers. The checked
spellings preserve both positional types and owner identities through
`.first`, `[0]` and `[1]`. The join proof tracks each position across
calls and rejects mutable escapes. Independent round three approved
the corrected candidate under the user's M89-only timing exception.
[M89 review and closure](docs/history/milestone-89-sequence-valued-tuple-pairs.md#2026-11-21-independent-review-round-3-and-closure)

## Previous completed milestone: M88

Saved joins support prefix, suffix and measured slices through indexing
and direct calls. The checked original defaults redispatch inclusive span
on the physical receiver. The JVM keeps the capture identities, Empty
paths and original signed Integer wraparound. The offline suite passed
481 fresh tests in 551.9353768 seconds, and independent round one
approved the frozen candidate.
[M88 review and closure](docs/history/milestone-88-joined-directional-slices.md#2026-11-20-independent-review-round-1) ·
[Timed completion](docs/history/development-feedback.md#2026-11-20-m88-offline-completion)

## Previous completed milestone: M87

Saved joins support inclusive indexing and direct `span` calls. The
original override can return either captured operand, and the lexical
Sequence fallback handles whole, reversed, disjoint and partial spans.
Partial spans use the existing bounded List copy. The offline suite
passed 479 fresh tests in 553.8965671 seconds, and independent round one
approved the frozen candidate.
[M87 review and closure](docs/history/milestone-87-joined-sequence-spans.md#2026-11-20-independent-review-round-1) ·
[Timed completion](docs/history/development-feedback.md#2026-11-20-m87-offline-completion)

## Previous completed milestone: M86

Saved Integer and nullable Integer joins support the original two-ended
sublist and reversal. Their views preserve the captured owners and
defer element reads. Array copies from proven views use the checked
List copy. The offline suite passed 477 fresh tests in 547.0903954
seconds, and independent round two approved the corrected candidate.
[M86 review and closure](docs/history/milestone-86-joined-sequence-views.md#2026-11-20-independent-review-round-2) ·
[Timed completion](docs/history/development-feedback.md#2026-11-20-m86-review-corrected-offline-completion)

## Previous completed milestone: M85

The original `find` and `findLast` overrides dispatch left first and
right first respectively. Both forward the same predicate on present
elements, preserve null fallback and propagate first-side failure.
The offline suite passed 475 fresh tests in 541.3688434 seconds, and
independent round one approved the frozen candidate.
[M85 review and closure](docs/history/milestone-85-lazy-chain-searches.md#2026-11-20-independent-review-round-1) ·
[Timed completion](docs/history/development-feedback.md#2026-11-20-m85-offline-completion)

## Previous completed milestone: M84

The original lazy chain `any`, `every` and `count` overrides dispatch
on both captured operands through their checked slots. The wrapper
forwards the same unary predicate and preserves query order and short
circuiting, including with nullable elements. The offline suite passed
473 fresh tests in 544.4158606 seconds. Independent round one approved
the frozen candidate.
[M84 review and closure](docs/history/milestone-84-lazy-chain-predicates.md#2026-11-20-independent-review-round-1) ·
[Timed completion](docs/history/development-feedback.md#2026-11-20-m84-offline-completion)

## Previous completed milestone: M83

Direct and saved Integer and nullable Integer chains execute the original
`empty` and `size` overrides through checked getter slots. The proof admits
nonempty getter sites reached by a chain, including typed helpers shared with
ordinary producers. The corrected offline suite passed 471 fresh tests in
572.5795152 seconds, and independent round two approved the frozen candidate.
[M83 review and closure](docs/history/milestone-83-lazy-chain-cardinality.md#2026-11-20-independent-review-round-2) ·
[Timed completion](docs/history/development-feedback.md#2026-11-20-m83-review-corrected-offline-completion)

## Previous completed milestone: M82

Supported fixed Tuples execute native append against an Empty or
admitted Integer sequence terminal. The Empty-terminal branch checks
length and copies the prefix and cursor payloads. The open-terminal
branch retains the prefix and dispatches append on the saved sequence.
The checker preserves the head type and its widened tail element type.
The corrected offline suite passed 469 fresh tests in 530.7909168 seconds,
and independent round two approved the frozen candidate.
[M82 review and closure](docs/history/milestone-82-native-tuple-append.md#2026-11-20-independent-review-round-2) ·
[Timed completion](docs/history/development-feedback.md#2026-11-20-m82-review-corrected-offline-completion)

## Previous completed milestone: M81

Direct append and prepend on bounded Integer or nullable Integer
sequences execute the original Sequence and Empty bodies. The
JoinedSequence retains two nonempty operands, supplies size and
endpoint and indexed reads, and traverses through the verified
ChainedIterator. The checked nonempty and possibly empty sequence
helpers carry the result through immutable locals and supported
reads. The offline suite passed 465 fresh tests in 526.0049223 seconds,
and independent round one approved the frozen candidate.
[M81 review and closure](docs/history/milestone-81-joined-sequences.md#2026-11-20-independent-review-round-1)

## Previous completed milestone: M80

Direct `chain()` on bounded Integer or nullable Integer streams executes
the original Iterable wrapper's iterator and the original ChainedIterator
constructor and next body. The left cursor opens on traversal and the right
opens on the first left Finished. Canonical Empty returns its exact argument,
including when both operands are Empty. The use proof covers direct typed
helpers, iterator reads, traversal and a single-generator comprehension.
The corrected suite passed 461 fresh tests in 522.2074871 seconds, and
independent round two approved the frozen candidate.
[M80 review and closure](docs/history/milestone-80-lazy-iterable-chain.md#2026-11-20-independent-review-round-2)

## Previous completed milestone: M79

Admitted nonempty sequences and views support direct `tuple()` calls.
ArraySequence passes its boxed backing to a new closed Tuple. The
inherited Sequence path copies through a sized cursor with a checked
length. Native Tuple preserves identity with an Empty terminal and
copies an open terminal by indexed reads after raw size narrowing.
Converted results and their tails support bounded reads, traversal
and repacking through direct typed sequence helpers.
[M79 closure](docs/history/milestone-79-tuple-conversion.md#2026-11-20-milestone-and-batch-closure)

## Previous completed milestone: M78

A Tuple literal accepts a listed prefix and one final spread over an
admitted sequence or Tuple. The private JVM owner retains the terminal
sequence and copies a physical Tuple prefix into fresh storage. The
verified Sequence, Empty and Tuple `withLeading` paths preserve operand
order. Recovered tails retain their bounded use proof through direct
typed helpers, immutable locals and scalar `let` results.
[M78 closure](docs/history/milestone-78-tuple-spread.md#2026-11-20-milestone-closure)

## Previous completed milestone: M77

Fixed Tuple values flow through direct typed helpers and retain checked
position types. `rest` copies the immutable suffix or returns canonical
Empty for a singleton. Dynamic indexing checks signed bounds before
narrowing, and independent cursors preserve null items. The use proof
admits checked reads and replay through widened sequence and Iterable
types. A private span capability preserves dispatch on the other owners.
[M77 closure](docs/history/milestone-77-tuple-transport.md#2026-11-20-milestone-closure)

## Previous completed milestone: M76

Fixed listed tuples evaluate their Integer, String and nullable elements
once in source order. Ordinary immutable locals can preserve the checked
shape. First and literal index reads recover the checked position type,
and an out-of-range literal yields Null. Size and last use the pinned
native behavior specialized for a private boxed prefix with an Empty tail.
[M76 closure](docs/history/milestone-76-fixed-tuples.md#2026-11-20-milestone-closure)

## Previous completed milestone: M75

A checked integer Range dispatches size, indexed reads, reversal and
four slice operations through the original Span and Measure owners.
Bracket slices and direct calls share the same slots. Bounded
range-backed slices flow through typed sequence helpers and reversal
to stable sort. The sort snapshot checks the 32-bit size conversion
before opening the iterator, allocating storage or calling the comparator.
[M75 closure](docs/history/milestone-75-integer-range-collections.md#2026-11-20-milestone-closure)

## Previous completed milestone: M74

Saved integer measures carry the exact `Range<Integer>|[]` union through
immutable locals and direct typed top-level helpers. Zero and negative
lengths return canonical Empty after both operands evaluate. Each cursor
uses the original wrapping successor. Reading `.last` separately demands
the native checked neighbour. Exact Range and Empty guards support
endpoint reads on the Range branch.
[M74 closure](docs/history/milestone-74-integer-measure.md#2026-11-20-milestone-closure)

## Previous completed milestone: M73

Saved spans evaluate their two Integer endpoints once in source order and
flow through immutable locals and direct typed top-level helpers. The
original Span cursor supports replay, and `first` and `last` read the
saved endpoints. Direct literal loops retain the symmetric distance gate.
[M73 closure](docs/history/milestone-73-integer-span.md#2026-11-20-milestone-closure)

## Previous completed milestone: M72

Subsequence and Reverse execute original `Sequence.sort`. The sized
Array constructor copies the view in traversal order before comparison.
The stable native bridge preserves tied order and reference identity.
The view and owner replay in their original order after success or
comparator failure. Direct typed helpers can reach the slot through
`sequence()`. ArraySequence and Empty use their original refinements.
[M72 closure](docs/history/milestone-72-sequence-view-sort.md#2026-11-20-milestone-closure)

## Previous completed milestone: M71

Subsequence and Reverse execute original `Sequence.collect` through the
local List adapter and materialize the result eagerly. Direct and retained
calls through typed Iterable helpers use the physical receiver's dispatch.
The indexed input read uses the physical sequence owner's nullability.
Replaying the materialized result reads the saved projection.
[M71 closure](docs/history/milestone-71-sequence-view-collect.md#2026-11-20-milestone-closure)

## Previous completed milestone: M70

Reverse executes its original two-ended span and inherits Sequence
navigation. A span translates both endpoints and dispatches on the
captured owner. Reverse and Subsequence may capture one another. Each
span delegation steps to an older owner, so spans, windows, measures
and trims return materialized sequences or canonical Empty. The view
proof still tracks results of reversal, tails and sublists through
typed helpers and preserves their identity through `sequence()`.
[M70 closure](docs/history/milestone-70-reverse-navigation.md#2026-11-20-milestone-closure)

## Previous completed milestone: M69

The original Sequence and Empty reversal bodies execute on materialized
sequences and Subsequence views. Reverse reads through its captured owner
and creates independent descending iterators. Each iterator calls the
original private checked read. Double reversal returns the exact owner.
The compiler tracks possible Reverse values through aliases, guards and
direct typed helpers. Reverse results support core reads and traversal.
[M69 closure](docs/history/milestone-69-reverse-traversal.md#2026-11-20-milestone-closure)

## Previous completed milestone: M68

Subsequence spans, measures, windows and trims dispatch through the
original bodies and return materialized sequences or canonical Empty.
The original sublist methods can produce views over the same captured
owner. Index searches preserve direction, null handling and lazy replay.
Sort accepts materialized slice results. The bounded view proof checks
sublist results through direct typed helpers and rejects retained sublist
methods that could escape that proof.
[M68 closure](docs/history/milestone-68-subsequence-navigation.md#2026-11-20-milestone-closure)

## Previous completed milestone: M67

The original Sequence tail getters construct Subsequence views with
virtual take and skip. Views preserve nullable endpoint and indexed
reads, fresh iterators, `sequence()` identity and canonical Empty tails.
The JVM compiler follows view use through immutable aliases and direct
typed helpers. Existing materialized sort remains available alongside
view traversal.
[M67 closure](docs/history/milestone-67-subsequence-tails.md#2026-11-20-milestone-closure)

## Previous completed milestone: M66

Immutable sequences and admitted Iterable receivers use the original lazy
take and skip defaults. Take opens its cursor on demand and checks the
count before each pull. Skip advances the upstream cursor at opening and
returns that cursor. The original Empty refinements preserve the singleton
through exact and widened calls.
[M66 closure](docs/history/milestone-66-lazy-stream-slices.md#2026-11-20-milestone-closure)

## Previous completed milestone: M65

The original ArraySequence and Empty refinements implement stable
sorting on materialized immutable sequences. The private native
bridge sorts a copy, preserves nullability and reference identity,
and leaves the input unchanged if the comparator throws. Exact
Empty returns itself after evaluating the comparator expression.
[M65 closure](docs/history/milestone-65-sequence-sort.md#2026-11-20-milestone-and-batch-closure)

## Previous completed milestone: M64

The original two-ended trim scans each edge of a materialized
sequence. Each scan stops at its first survivor and returns Empty
on exhaustion. A stateful predicate can select crossed endpoints,
which the final virtual span preserves in descending order.
[M64 closure](docs/history/milestone-64-two-ended-trim.md#2026-11-20-milestone-closure)

## Previous completed milestone: M63

The original trimLeading and trimTrailing wrappers call the distinct
List bodies, which scan the finite sequence and return their virtual
span or Empty. The wrapper dispatches sequence on the physical result.
Both scans stop at the first survivor and preserve interior nulls.
[M63 closure](docs/history/milestone-63-one-sided-trim.md#2026-11-20-milestone-closure)

## Previous completed milestone: M62

The original indexesWhere comprehension yields matching indexes lazily
from a verified finite sequence range. It skips nulls, evaluates the
predicate during demand and starts each new iterator at index zero.
Exact Empty returns itself and retains its Nothing-input callable type.
[M62 closure](docs/history/milestone-62-lazy-indexes.md#2026-11-20-milestone-closure)

## Previous completed milestone: M61

The original first and last matching index loops skip null elements
and stop at the first match in their respective directions. Exact
Empty evaluates the predicate expression and returns Null. Retained
Empty queries preserve the checked callable type across typed returns
and indirect calls.
[M61 closure](docs/history/milestone-61-matching-indexes.md#2026-11-20-milestone-closure)

## Previous completed milestone: M60

Public lastIndex preserves the checked Integer, Integer? and Null
results on materialized sequence carriers. The original initial and
terminal bodies call the virtual slice slots and preserve the original
signed arithmetic, partial copies and full-range identity.
[M60 closure](docs/history/milestone-60-sequence-boundaries.md#2026-11-20-milestone-closure)

## Previous completed milestone: M59

The original Iterable.collect eagerly calls virtual map and sequence.
The result preserves checked absence, nullable elements and references.
ArraySequence and Empty keep their concrete dispatch through widened
Iterable parameters. Exact Array still takes the List.collect path.
[M59 closure](docs/history/milestone-59-iterable-collect.md#2026-11-19-milestone-closure)

## Previous completed milestone: M58

The original Iterable.map runs on exact nonempty receivers through direct
and retained calls. Nullable projections materialize as nonempty sequences
and preserve null elements. Replay acquires a fresh source iterator. The
original sequence assertion detects a nonempty producer that ends on its
first pull, including through a widened receiver.
[M58 closure](docs/history/milestone-58-nonempty-stream-map.md#2026-11-19-milestone-closure)

## Previous completed milestone: M57

Direct and retained projections on materialized immutable sequences
execute the original ArraySequence and Empty refinements. ArraySequence
delegates through M56 and checks the nonempty result. The measured-window
program replays the saved nullable projection without invoking the
callback again. Independent review verified grouped calls, linked
launches and the revised 416-test suite.
[M57 closure](docs/history/milestone-57-sequence-collect.md#2026-11-19-milestone-and-batch-closure)

## Previous completed milestone: M56

Direct and retained projections on exact Array execute the original
List.collect body and cursor. The new sequence retains the checked
Result nullability and the callback's references. Independent review
verified the frozen inputs, linked launches, additional nullable and
numeric projections, evaluation order and the 414-test suite.
[M56 closure](docs/history/milestone-56-array-collect.md#2026-11-19-milestone-closure)

## Previous completed milestone: M55

Direct and retained `defines` and `getFromLast` execute the original List
and Empty bodies on materialized immutable sequences. The JVM preserves
the checked optional and exact Null results. Chained Integer comparisons
evaluate the middle before the lower bound and short-circuit the upper
bound. Independent review verified the frozen inputs, nested comparisons,
nullable elements, linked launches and the 411-test suite.
[M55 closure](docs/history/milestone-55-sequence-positions.md#2026-11-19-milestone-and-batch-closure)

## Previous completed milestone: M54

Length-based brackets, direct and retained `measure` execute the original
ArraySequence and Empty refinements. The original signed Integer guard
preserves overflow behavior, and each overlapping measure copies the
selected references with the backing nullability flag. Independent review
verified the frozen inputs, original source locations, effect order,
linked launches and the 408-test suite.
[M54 closure](docs/history/milestone-54-measured-slices.md#2026-11-19-milestone-closure)

## Previous completed milestone: M53

Two-ended brackets, direct `span` and retained `span` execute the
original ArraySequence and Empty refinements. Both endpoint orders
clip at full Integer width. A full nonempty span copies its backing
references into a fresh owner. Independent review verified the
300-case matrix, evaluation order, nullable elements, the linked
oracles and the 406-test suite.
[M53 closure](docs/history/milestone-53-inclusive-spans.md#2026-11-19-milestone-and-batch-closure)

## Previous completed milestone: M52

One-ended brackets, direct calls and retained methods execute the
original ArraySequence and Empty refinements and the Sequence getter.
The corrected candidate supports the checked List results of methods on
explicit Sequence/Empty unions, with replay and indexing of inferred
immutable results. Independent review verified aliasing, nullable data,
the published class-directory and JAR oracles, and the 405-test suite.
[M52 closure](docs/history/milestone-52-one-ended-slices.md#2026-11-19-milestone-closure)

## Previous completed milestone: M51

The original `Iterable.select` eagerly visits a finite stream and
produces a sequence that can be indexed and traversed repeatedly.
Direct and retained calls dispatch to checked refinements, including
the canonical Empty result. Independent review verified exact Empty
predicates, callback argument evaluation and the linked result oracles.
[M51 closure](docs/history/milestone-51-eager-selection.md#2026-11-19-milestone-and-batch-closure)

## Previous completed milestone: M50

Bracket reads and direct or retained `get` use the unchanged List delegate
for materialized sequences, including the canonical empty sequence.
Independent round 1 verified retained receiver capture, effectful keys,
radix boundaries and the 401-test offline suite.
[M50 closure](docs/history/milestone-50-indexed-sequences.md#2026-11-19-milestone-closure)

## Previous completed milestone: M49

The unchanged inherited `Iterable.sequence()` eagerly consumes the
source once and returns the canonical empty or a replayable nonempty
sequence. Direct and retained calls share the original refinements
through widened views. Independent round 1 verified original assertion
behavior, mixed-producer dispatch and the 399-test offline suite.
[M49 closure](docs/history/milestone-49-iterable-sequence.md#2026-11-19-milestone-and-batch-closure)

## Previous completed milestone: M48

The native Array override makes a shallow snapshot or returns the canonical
empty sequence. Both private result owners execute their selected original
refinements through the existing virtual Iterable slots. Independent round 1
verified mixed-producer dispatch and the 398-test offline suite.
[M48 closure](docs/history/milestone-48-sequence-owners.md#2026-11-19-milestone-closure)

## Previous completed milestone: M47

The checked positional Array constructor takes one finite stream and eagerly
materializes a private snapshot. Exact Array values support `empty`, `size`,
`iterator()` and direct traversal. The native adaptation preserves one
source traversal, nullable payloads, reference identity and the selected
Finished singleton. Independent round 1 approved the candidate after 397
fresh offline tests.
[M47 closure](docs/history/milestone-47-array-materialization.md#2026-11-19-milestone-closure)

## Previous completed milestone: M46

Direct and retained `reduce` calls on exact nonempty streams use the
unchanged original body and dispatch to exact source refinements. Execution
verified accumulation order, singleton and null payloads, and the original
assertion through exact and widened views. Independent round 1 approved the
candidate after 396 fresh offline tests.
[M46 and batch closure](docs/history/milestone-46-nonempty-stream-reduce.md#2026-11-19-milestone-and-batch-closure)

## Previous completed milestone: M45

Source classes can produce nonempty streams and use the original
`Iterable.first`. Both pinned assertions use the producer's absence
contract through same-element widening and the original map and null
replacement paths. Class-directory, JAR and linked execution preserve
null payloads, Finished and the Ceylon assertion owner. Independent
round 1 approved the candidate after 395 fresh offline tests.
[M45 closure](docs/history/milestone-45-nonempty-stream-first.md#2026-11-19-milestone-closure)

## Previous completed milestone: M44

Listed brace producers support checked `{E+}` transport, callable signatures
and traversal. Same-element widening to `{E*}` carries the original producer
reference. The compiler checks nested generic views involving nonempty
streams, including substituted constructor and member inputs. Independent
round 2 approved the candidate after 394 fresh offline tests.
[M44 closure](docs/history/milestone-44-nonempty-stream-transport.md#2026-11-19-milestone-closure)

## Previous completed milestone: M43

The compiler verifies either reviewed language slice and uses its binary
owners to stage the remaining numeric helpers. The boxed slice links exact
Integer arguments to the original `className` while ordinary Integer
arithmetic stays primitive. Separate class-directory, JAR and split-loader
runs exercised mixed numeric operations and linked streams. The offline
suite passed 392 fresh tests in 501.8494347 seconds.
[M43 and batch closure](docs/history/milestone-43-linked-boxed-integer.md#2026-11-19-milestone-and-batch-closure)

## Previous completed milestone: M42

The standalone builder's `--boxed-integer` option combines the existing
primitive Integer methods with the pinned boxed constructor, factory and
accessor under one JVM owner. A separately compiled Java consumer verified
signed 64-bit payloads and the unchanged native `className` implementation.
The one-argument builder still produces the original runtime slice. The
offline suite passed 390 fresh tests in 501.6692615 seconds.
[M42 closure](docs/history/milestone-42-boxed-integer.md#2026-11-19-milestone-closure)

## Previous completed milestone: M41

Separately compiled Ceylon applications link the authorized library slice via
`--language-runtime`. Class-directory and packaged execution use the same
external native implementation and preserve the shared Finished sentinel
through stream exhaustion, with null still available as stream data. The
offline suite passed 388 fresh tests in 496.6562928 seconds.
[M41 closure](docs/history/milestone-41-linked-language-library.md#2026-11-19-milestone-closure)

## Previous completed milestone: M40

The standalone JDK 25 library JAR combines the checked original Finished getter
with the unchanged JVM implementation of `className`. Separate Java consumers
observed one sentinel in their shared defining loader and received the expected
native names for the sentinel and null. The clean offline run passed 387 fresh
tests in 599.411425 seconds. [M40 closure](docs/history/milestone-40-mixed-language-library.md#2026-11-19-milestone-closure)

## Previous completed milestone: M39

Positional brace literals run lazily in exact `{E*}` contexts. Each cursor
evaluates the original expressions in order. Exact streams carry up to two
normalized non-null cases with optional Null and distinguish null payloads
from Finished. The unchanged `Iterable.defaultNullElements` calls `map`
virtually and honors exact source refinements through direct and retained
calls.

The reviewed offline suite passed 384 fresh tests in 520.8596117 seconds.
The public listed, retained and shared programs matched their 3-, 8- and
664-line class-directory and executable JAR oracles under `java.base`.
Source credit is 57 original bodies, including 19 Iterable defaults,
across 27 complete files and five intact selected-body files.
[Independent approval](docs/history/milestone-39-listed-stream-defaults.md#2026-11-19-independent-review-round-4) ·
[Milestone closure](docs/history/milestone-39-listed-stream-defaults.md#2026-11-19-milestone-closure)

## Previous completed milestone: M38

The unchanged original `Iterable.reduce` executes on exact Null-absent
streams through direct and retained calls and exact source overrides. The
JVM backend transports closed unions of up to two admitted non-null cases
with optional Null and supports checked exact-case guards. A reduction
distinguishes null payloads from Finished and seeds with the first payload.

The reviewed offline suite passed 384 fresh tests in 521.3959648 seconds.
The public and shared fixtures matched their class-directory and executable
JAR outputs under `java.base`. Source credit is 56 original bodies, including
18 Iterable defaults, across 27 complete files and five intact selected-body
files. [Independent approval](docs/history/milestone-38-heterogeneous-reduce.md#2026-11-19-independent-verification-of-canonical-timing) ·
[Milestone closure](docs/history/milestone-38-heterogeneous-reduce.md#2026-11-19-milestone-closure)

## Previous completed milestone: M37

The unchanged `Iterable.coalesced` getter executes on exact source and projected
streams. One positive `exists` comprehension guard narrows the yield binding.
Nullable Boolean, Integer, Float and Byte pass through exact streams and their
existing generic members. The round-1 fix restores the located diagnostic for an
unsupported `Object.string` read.

M37 is closed after independent round-2 approval and user authorization. The
reviewed offline suite passed 384 fresh tests in 584.5860923 seconds. The public
example and shared fixture matched their class-directory and executable JAR
oracles under `java.base`. Source credit is 55 original bodies in 27 complete
files and five intact selected-body files, including 17 Iterable defaults.
[Validation](docs/history/milestone-37-stream-coalesced.md#2026-11-18-round-2-candidate-validation) ·
[Milestone closure](docs/history/milestone-37-stream-coalesced.md#2026-11-18-milestone-closure)

## Previous completed milestone: M36

The original `Iterable.first`, `last`, `getFromFirst`, `find` and `findLast`
execute on exact M35 streams and dispatch to exact source actuals. Search skips
null payloads before calling the predicate. Exact optional primitive transport
supports positive `exists` narrowing.

M36 is closed after independent round-2 approval and user authorization.
The reviewed offline suite passed 384 fresh tests in 466.5485706 seconds.
Class-directory and executable JAR runs each matched 409 lines under
`java.base`. Executable source credit is 54 original bodies in 27 complete
files and five intact selected-body files, including sixteen Iterable defaults.
[Frozen validation](docs/history/milestone-36-stream-element-access.md#2026-11-18-frozen-completion-and-review-handoff) ·
[Milestone closure](docs/history/milestone-36-stream-element-access.md#2026-11-18-milestone-closure)

## Previous completed milestone: M35

The original lazy `Iterable.map` returns an exact stream carrying its generic
member's result type. Source-defined projections use the same private producer
and virtual dispatch. Direct and retained inline callbacks can return null for
nullable results. Typed `let` bindings preserve exact stream applications. The
original `longerThan` and `shorterThan` short-circuit on the existing stream domain.

The reviewed clean offline suite passed 384 tests in 576.2206576 seconds.
Class-directory and executable JAR runs each matched 272 lines using `java.base`.
Source credit is 49/27/five, with eleven selected Iterable defaults. All 482
frozen inputs matched at closure. [Independent review](docs/history/milestone-35-stream-map.md#2026-11-18-independent-review-round-2-approved)

## Previous completed milestone: M34

The unchanged original Iterable.filter executes through one-generator lazy
comprehensions with an optional Boolean guard, exact independent source/result
domains, immutable/owner capture and virtual retained/actual dispatch. Null and
genuine Finished remain distinct; source/iterator/guard/yield timing is deferred
correctly. Structural flow facts are shared only during one unit's final flow
pass, preserving all semantic checks and diagnostics while reducing repeated
queries. Final independent round 3 approved both the implementation and measured
sub-600 completion, with all 384 tests passing and all 382 earlier IDs retained.

Source credit is 46/27/five. All 200 original streams and 115 native descriptors
retain preservation accounting; no Ceylon-facing API/native adaptation or full
Iterable/runtime ABI is claimed. Broader comprehensions/domains, map/reduce and
new library closure remain separate decisions.

## Previous completed milestone: M33

The unchanged original Iterable.fold executes over source-produced streams with
an independent exact closed result type, ordered callbacks and null-preserving
opaque accumulation. Bounded generic source members share the checked erased
representation, alpha-renamed virtual refinements and explicit closed retained
references. Functional and explicit Callable-valued parameter spellings agree;
stored callable signatures remain exact.

Source credit is **45 bodies in 27 complete unchanged files plus five intact
selected-body files**: one additional original fold body, no new complete or
selected-file credit. All 200 original streams and 115 native descriptors remain
preserved; Iterator and Category add zero executable bodies and Binary's separate
default-expression credit is unchanged. Full Iterable/runtime support, wider
generic methods and a reusable library ABI remain separate decisions.

## Previous completed milestone: M32

Real exact Iterator/Iterable source producers execute through genuine Finished
narrowing and null-preserving traversal. The three complete original any/every/
count blocks and six selected Iterable defaults execute with actual dispatch,
including size -> count. Cumulative source credit is 44 bodies in 27 complete
unchanged files plus five intact selected-body files; Iterator adds zero bodies
and Category has zero executable credit. Full Iterable/Category/runtime closure
and a reusable library ABI are not claimed.

The approved candidate retains all 200 original Ceylon streams and 115 native
descriptors. All 375 prior-candidate test IDs remain among 377 passing fresh tests
(40 CLI / 228 JVM / 109 checker), with no failures/errors/skips. The three round-1
findings are independently verified fixed. See the
[review handoff](specs/032-source-streams-review-handoff.md),
[review record](docs/history/milestone-32-source-streams.md#2026-11-17-independent-review--round-2-of-3)
and [closure](docs/history/milestone-32-source-streams.md#2026-11-17-milestone-closure).

## Backend maintenance

The expression IR refactor is complete and user-reviewed/accepted on 2026-11-16. A sealed Expr interface
and 22 records replace the generic expression record; unary/binary operators use
enums. Exhaustive sequencing/emission preserves the existing supported domains.
The clean offline suite passed 316 tests in 544.8060339 seconds, exit 0; see
[scope and validation](docs/history/development-feedback.md#2026-11-16-structured-expression-ir-refactor).
A requested fresh original/refactored comparison passed in 550.5627358 and
523.6904847 seconds respectively, with the refactor restored. The comparison
[does not reproduce a refactor-specific slowdown](docs/history/development-feedback.md#2026-11-16-originalrefactored-ir-timing-comparison).
This maintenance change itself selected no new language milestone scope; M22 is separately approved below the maintenance baseline.

## Previous completed milestone: M31

Numerical protocols and native Byte are closed within [spec 031](specs/031-numerical-protocols.md)
after independent round-1 approval and explicit closure authorization. The matching
clean result passed 365 fresh tests in 509.9736397 seconds. Preservation totals
35 original bodies in 23 complete unchanged files plus four intact selected-body
files, with Binary's default expression counted separately. All 200 original streams
and 115 native descriptors (110 unchanged bodies, five documented adaptations)
were verified. See the [closure record](docs/history/milestone-31-numerical-protocols.md#2026-11-17-milestone-closure).

## Previous completed milestone: M30

Practical Integer/Float execution is closed within [spec 030](specs/030-practical-numbers.md).
Independent round 2 approved both callback-boundary and constructor-slot fixes;
the user explicitly authorized closure and commit on 2026-11-17. All 809 reviewed
paths and 649 frozen implementation inputs matched before closure. Reused the
matching clean result: 353 fresh tests in 502.9410019s, exit 0, all 27 tasks executed,
zero failures/errors/skips. Preservation remains 29 original bodies in 17 complete
unchanged files plus four intact selected-body files; all 200 streams are unchanged.
Native reuse/adaptations remain separately recorded in IMPORTS and the
[closure record](docs/history/milestone-30-practical-numbers.md#2026-11-17-milestone-closure).

## Previous completed milestone: M29

M29 is closed within [spec 029](specs/029-number.md), after independent
[round-2 approval](docs/history/milestone-29-number.md#2026-11-17-independent-review-round-2)
and the user's explicit **close and commit** authorization on 2026-11-17.
The [closure record](docs/history/milestone-29-number.md#2026-11-17-milestone-closure)
records exact matches for all 787 reviewed paths and 635 frozen implementation
inputs. Accepted clean completion: 345 fresh tests in 479.8253209s, exit 0,
all 26 tasks executed. Both P2 fixes are independently verified; no findings remain.
Original execution totals 26 bodies in 17 complete unchanged files plus three
intact selected-owner files; all 200 bundled streams remain unchanged.

## Previous completed milestone: M28

M28 is closed within [spec 028](specs/028-numeric-hierarchy.md). Four complete
unchanged original Numeric hierarchy units and original plus/times clients
execute on exact nongeneric source self witnesses. All six operators, inherited
minus versus actual override, ancestor calls/getters, exact bound references and
ordinary renamed bounded hierarchies preserve checked dispatch and evaluation.
The round-1 extra self-parameter case-bound finding is independently verified
fixed; round 2 approved with no remaining findings.

Closure verified all 779 post-verdict paths and 631 frozen input hashes.
The matching clean offline completion passed 345 fresh tests in 594.3109416
seconds, exit 0, all 26 tasks executed. All 200 original resource streams remain
unchanged, with zero source/API/native/dependency adaptations. Cumulative
execution is 23 original bodies in 16 complete unchanged files and three intact
selected-owner files. See [review](docs/history/milestone-28-source-addition.md#2026-11-17-independent-review-round-2)
and [closure](docs/history/milestone-28-source-addition.md#2026-11-17-milestone-closure).

## Previous completed milestone: M27

M27 is closed within [spec 027](specs/027-comparing.md). The complete unchanged
original `comparing` executes through ordinary bounded listed-callback factories,
private immutable capture and direct ordered traversal. Retained stages preserve
first-decisive return, zero-callback exhaustion, targeted break/continue and
nested-loop targets; genuine Comparison inequality and original block/source
identity are verified. The round-1 independent review approved without findings.

Closure matched all 770 approved post-verdict paths and 628 implementation
hashes. The matching clean offline suite passed 340 tests in 560.7036033 seconds,
exit 0, with all 26 actionable tasks fresh. All 200 original resource streams
remain unchanged; cumulative execution is 20 bodies in ten complete unchanged
files and three additional intact selected-owner files. No original API/source/
native/dependency adaptation was made. See
[review](docs/history/milestone-27-comparing.md#2026-11-17-independent-review-round-1)
and [closure](docs/history/milestone-27-comparing.md#2026-11-17-milestone-closure).

## Previous completed milestone: M26

M26 is closed within [spec 026](specs/026-projected-comparators.md). Original
`byIncreasing`, `byDecreasing` and `identity` execute unchanged, alongside
explicit fully closed generic top-level function values. Ordinary immutable
capture, retained stages and typed adapters preserve callback evaluation,
virtual ordering, reference identity and exact recursive callable signatures.
The round-1 Boolean singleton signature finding is independently verified fixed.
Nineteen original bodies now execute in nine complete unchanged files and three
intact files with selected declarations; no library/API/native/dependency
adaptation was made.

Closure matched all 766 post-verdict paths and 628 implementation hashes. The
matching clean offline suite passed 336 tests in 575.3310278 seconds, exit 0,
with all 26 actionable tasks executed. See
[review](docs/history/milestone-26-projected-comparators.md#2026-11-17-independent-review-round-2)
and [closure](docs/history/milestone-26-projected-comparators.md#2026-11-17-milestone-closure).

## Previous completed milestone: M25

M25 is closed within [spec 025](specs/025-natural-order-functions.md). The four
unchanged original increasing/decreasing/smallest/largest bodies execute on
exact concrete source classes directly satisfying original Comparable<K>.
Ordinary bounded generic lowering preserves virtual comparison/equality,
left-to-right arguments, lazy Boolean-if branches and selected-reference identity.
Owner-specific selection keeps the two multi-declaration files intact and their
unselected siblings out of generated output. Sixteen original bodies now execute
in nine complete unchanged files plus two intact partial-file owners.

The round-1 conditional-admission finding is fixed and independently verified.
The [round-2 clean completion](docs/history/development-feedback.md#2026-11-17-m25-round-1-p2-fix-clean-completion)
passed 331 tests in 555.4494228 seconds, exit 0, all 26 tasks fresh. Before closure,
all 762 approved post-verdict paths and 628 implementation inputs matched their
reviewed hashes. No original-library/API/native/dependency adaptation was made.
See [closure](docs/history/milestone-25-natural-order-functions.md#2026-11-17-milestone-closure)
for the preserved validation/review evidence and bounded exclusions.

## Previous completed milestone: M24

M24 is closed within [spec 024](specs/024-comparison-operators.md). All five
binary comparison operators execute on exact original Comparable<K> source-class
applications, preserving canonical Comparison identity, named virtual predicate
overrides, left-before-right evaluation and Boolean laziness. No library API,
source, native implementation or dependency changed; seven unchanged original
files and twelve original bodies remain the count.

Closure verified the 758-file post-verdict inventory and all 628 implementation
hashes. The matching clean offline suite passed 329 tests in 516.5960156 seconds,
exit 0, zero failures/errors/skips. See [review](docs/history/milestone-24-comparison-operators.md#2026-11-17-independent-review-round-1)
and [closure](docs/history/milestone-24-comparison-operators.md#2026-11-17-milestone-closure).

## Previous completed milestone: M23

M23 is closed within [spec 023](specs/023-comparable.md) after independent
round-2 approval and explicit user authorization. All four unchanged Comparable
Boolean defaults execute on direct concrete self-applications through one erased
input slot with checked entry recovery and ordinary virtual dispatch. The complete
unit selects its real Comparison dependency; reverse metadata stays inert.
Twelve original bodies in seven complete unchanged files now execute within the
admitted domains, with no library source/API/native adaptation or new dependency.

Closure verified the full reviewed 754-file inventory and all 628 implementation
hashes. The fresh clean offline suite passed 328 tests in 581.3234559 seconds,
exit 0, zero failures/errors/skips. See [closure](docs/history/milestone-23-comparable.md#2026-11-16-milestone-closure),
[review](docs/history/milestone-23-comparable.md#2026-11-16-independent-review-round-2)
and [validation](docs/history/development-feedback.md#2026-11-16-m23-round-1-fixes-and-round-2-candidate).
Broader bounds/variance, native scalar implementations and library ABI
remain separate decisions.

## Previous completed milestone: M22

M22 is closed with explicit user authorization on 2026-11-16 after independent
[review round 2](docs/history/milestone-22-comparison.md#2026-11-16-independent-review-round-2)
approved the candidate with no actionable findings. The whole unchanged Comparison
unit executes through optional literal String state and an exact-base formal
getter on enumerated bases. Eight original bodies in six complete unchanged files
now execute within the admitted domains; stored properties and empty initializers
are counted separately.

The fresh final suite passed **323 tests in 557.8027053 seconds**, exit 0,
zero failures/errors/skips, with 625 matching frozen input hashes. The production,
build and fixtures match the clean 565.35895-second generator/distribution run.
Closure verified the exact reviewed 747-file inventory, including seven additions
and no deletions. See the [closure record](docs/history/milestone-22-comparison.md#2026-11-16-milestone-closure)
and [validation evidence](docs/history/development-feedback.md#2026-11-16-m22-p2-concurrency-harness-validation).
No original library source/API/native adaptation or production dependency was added.

## Previous completed milestone: M21

M21 is closed with user authorization on 2026-11-16 after
[review round 1](docs/history/milestone-21-finished-singleton.md#2026-11-16-independent-review-round-1)
found no actionable issues. Stateless singleton cases, empty enumerated bases
and checked string refinements execute, including the unchanged original Finished
unit. Five complete unchanged original files now execute within admitted domains.

The single clean offline completion run passed **315 tests in 437.2614607 seconds**,
exit 0, zero failures/errors/skips. Review verified all 618 frozen input hashes
and added eight focused CLI probes. The exact Finished caller runs from class
directories and executable JARs with only java.base dependencies. See the
[closure record](docs/history/milestone-21-finished-singleton.md#2026-11-16-milestone-closure)
and [validation evidence](docs/history/development-feedback.md#2026-11-16-m21-clean-completion-validation).

## Previous completed milestone: M20

The [M20 P2 fix is independently verified](docs/history/milestone-20-reference-identity.md#2026-11-16-independent-verification-of-the-p2-fix). M20 is closed with user authorization on 2026-11-16. Print and string templates now reject an Identifiable parameter with a located unsupported-stringification diagnostic before emission. Separate regressions cover both sites. Source-object `===`
and required checked Identifiable parameters now execute, including forwarding.
The complete unchanged `identical.ceylon` executes through an ordinary call; the
single generated comparison is attributed to original line 20. Direct disjoint
identity retains its semantic error while the original call returns false.
Four complete unchanged original files/bodies now execute in their admitted domains.

The single clean offline completion run for the fix freshly passed **308 tests
in 483.207 s**, with zero failures, errors or skips, and staged the compiler.
The run included real CLI and packaged-program launches and stayed below the
strict 600-second budget. All 617 frozen non-document inputs matched before
and after the run. See the
[feedback record](docs/history/development-feedback.md#2026-11-16-m20-p2-stringification-fix).
Independent verification passed. See the [closure record](docs/history/milestone-20-reference-identity.md#2026-11-16-milestone-closure).

The [pre-M20 test consolidation](specs/test-suite-consolidation.md) closed on
2026-11-16 after independent review. The unfiltered offline command freshly passed **305 tests in
523.332 seconds**, including real CLI and packaged-program execution, below the
600-second budget. All historical milestone gates are retired from required
validation; future milestones extend the integrated behavior families.
[Coverage decisions and measured evidence](docs/history/development-feedback.md#2026-11-15-integrated-compiler-suite-before-m20)
record the M19 baseline, over-budget diagnosis, replacement and final result.
No production compiler or original library implementation changed.

The three coverage findings from the
[independent consolidation review](docs/history/development-feedback.md#2026-11-16-independent-consolidation-review)
are resolved and verified: explicit-dependency processor isolation, selective
original-predicate emission and exact projected-callback controls.
[Focused and fresh full-suite evidence](docs/history/development-feedback.md#2026-11-16-consolidation-coverage-findings-resolved)
records the changes and measurement. The [independent follow-up](docs/history/development-feedback.md#2026-11-16-independent-review-of-the-three-fixes)
confirms the fixes and compares the two full-run timings. M20 validation follows the
[development validation workflow](docs/usage/development-feedback.md), without
predecessor gates. The design questions below remain open.

## Previous completed milestone: M19

M19 extends generic transport to non-null String and executes the unchanged
original `not`, `and` and `or` predicates on that domain. Java text requires proof
of physical presence before entering an erased generic slot. The public API and
CLI passed the 20-line execution oracle from class directories and executable JARs.
All review findings were resolved. See [closure §19.10](docs/history/milestone-19-string-transport.md#1910-milestone-closure-2026-11-15).

## Previous completed milestone: M18

Independent review found no actionable defects within spec 018. Twelve focused
JUnit tests, the 39-command canonical smoke, an independent mixed-origin/capture/
composition probe, and focused M17 migration checks passed freshly. All 593 frozen
inputs and five staged JARs match the final-gate candidate. See
[review §18.6](docs/history/milestone-18-original-and-or.md#186-independent-implementation-review-2026-11-14).
The user authorized closure and commit on 2026-11-15;
[closure §18.7](docs/history/milestone-18-original-and-or.md#187-milestone-closure-2026-11-15)
closes M18 within spec 018.

The M18 candidate passed all 17 final gates. The production compiler executes the
complete unchanged original and/or bodies on M16's admitted non-null source
references and requires exact substituted agreement for both callbacks.

Clean offline validation passed 305 fresh JUnit tests. M18 acceptance passed 263
commands and 402 API rejection batches. The public API and source-launch CLI
outputs matched the exact 26-line oracle from classes and executable JARs.
Declaration identity, bytecode, source maps and throwing callback traces connect
the observed behavior to original line 19 in each file.

Mapped M17 passed all 24 API and four CLI migrated successes, four Integer
replacement families, and 26 unaffected families. Full M16, the M6–M15
inventory, and both infrastructure gates passed sequentially on the same freeze.

The implementation and review are documented by the
[coverage ledger](specs/018-original-and-or-coverage.md),
[review handoff](specs/018-original-and-or-review-handoff.md) and
[final evidence](docs/history/milestone-18-original-and-or.md#185-final-validation-and-independent-review-handoff-2026-11-14).
Earlier candidate/handoff pending statements remain historical evidence.

## Previous completed milestone: M17

Independent review found no actionable defects within spec 017. Eight focused
tests, the 23-command canonical smoke and independent impersonation/composition
probes passed freshly. All 585 frozen non-document inputs and five staged JAR
hashes matched the full-gate candidate. See [review §17.4](docs/history/milestone-17-original-not.md#174-independent-implementation-review-2026-11-14).
The user authorized closure and commit on 2026-11-14; [closure §17.5](docs/history/milestone-17-original-not.md#175-milestone-closure-2026-11-14) closes M17 within spec 017.

All three approved checkpoints of [spec 017](specs/017-original-not.md) are
implemented and validated. The compiler hashes the actual parser input, binds
genuine uses and imports by checked declaration identity, and lowers the original
annotated body through the existing callable path.

The clean offline gate passed 301 tests. Complete M17 acceptance passed 121
commands and 180 rejected API batches across 30 families. M16 and every required
predecessor and infrastructure gate passed sequentially. The canonical API and
CLI class-directory and JAR launches matched the six-line oracle. The generated
callback bytecode and throwing callback frame map to original line 17.

Use the [review handoff](specs/017-original-not-review-handoff.md),
[coverage ledger](specs/017-original-not-coverage.md), and
[dated evidence](docs/history/milestone-17-original-not.md#final-validation-and-independent-review-candidate).
The planning probes remain historical evidence. M17 exercises one complete
unchanged original file and body on M16's admitted non-null source references.
Full-domain transport, Finished, and reflective metadata remain open.
Earlier handoff and pending statements remain historical evidence.

## Previous completed milestone: M16

M16 is closed within [spec 016](specs/016-generic-callables.md). It implements
reference-only generic callbacks, immutable generic capture and required curried
top-level functions. The canonical class-directory and JAR launches matched all
21 oracle lines. The clean gate passed 295 tests and M16 production acceptance
passed 635 commands, including 708 API rejection batches across 118 families.
[Final-candidate evidence](docs/history/milestone-16-generic-callables.md#165-p2-fixes-and-validation-2026-11-14)

Independent re-review verified exact callable agreement for projected types and
correct entry selection in the negative permutations. All M16 executions were
synthetic. The count of newly executed complete original-library implementations
remains zero. [Re-review](docs/history/milestone-16-generic-callables.md#166-independent-re-review-of-both-fixes-2026-11-14)
and [closure](docs/history/milestone-16-generic-callables.md#167-milestone-closure-2026-11-14).

## Previous completed milestone: M15

M1–M14 remain closed at `7a42961`. M15 implements all three accepted checkpoints
of [spec 015](specs/015-callable-capture.md): closed required-arity callable values,
top-level/bound references, immutable/nested/owner capture and indirect invocation.
Private signature interfaces and named final-capture classes preserve logical
signatures independently of erased carriers. M12 sequencing/performance, M13
opaque-generic guards and M14 initialization/private-state behavior remain active.

[Implementation evidence §15.3](docs/history/milestone-15-callable-capture.md#153-production-implementation-and-validation-2026-11-13)
records 280 fresh passing tests and the 339-command M15 production run, including
79 negative families and 474 fail-fast API batches with physical source/declaration/
package permutations. The unchanged canonical fixture now executes through Fenix
and matches all 31 oracle lines in class-directory and JAR forms. The historical
planning frontend/prototype evidence remains separate and unchanged.

All required M1–M14 production/infrastructure gates passed sequentially; their
commands, observed results and evidence paths are recorded in §15.3.
Validation uses a hashed exact source copy on C: after E: native file writes
stalled; only source-launch test I/O deadlines use an explicit bounded 180-second
allowance, with normal defaults and algorithm/application runtime limits unchanged.
Do not count interrupted/default-deadline attempts as accepted gates. See the
[independent review handoff](specs/015-callable-capture-review-handoff.md).
Independent review found no actionable defects: 280 freshly executed tests and
the 339-command M15 production runner passed, including 474 API rejection batches.
[Review §15.4](docs/history/milestone-15-callable-capture.md#154-independent-implementation-review-2026-11-13)
records additional probes and validation limits. The user authorized closure and
commit on 2026-11-13; [closure §15.5](docs/history/milestone-15-callable-capture.md#155-milestone-closure-2026-11-13)
closes M15 within spec 015. Earlier handoffs and pending statements are historical.

The [post-M14 investigation](specs/015-callable-capture-investigation.md) retains the
original-body dependency comparison and accepted rationale. No library
source/API/native adaptation or runtime input
was added. Newly demonstrated complete unchanged original-library closures: zero.
M16 extends this baseline with exact reference-generic callable substitution and
required top-level lists. Mutable cells, callable variance/storage, defaults/
variadics and native library linking remain separate decisions.

## Previous completed milestone: M14

[Spec 014](specs/014-instance-state.md) is closed within its approved ordered
instance initialization and private mutable-state scope, across all three checkpoints.
Private retained parameters, eager immutable/private mutable fields and lexical
initializer statements use the existing carriers and private constructor/field layout.
Shared virtual getters, generic transport and lazy expression sequencing are preserved.
Shared setters, late/global/object initialization, captured callables, broader generics
and runtime linking remain separate decisions.

Independent review found no actionable defects: a clean offline run passed 267 fresh
tests, all required regression/production gates passed, and the unchanged 26-line
canonical oracle matched class-directory and JAR execution. See
[implementation §14.3](docs/history/milestone-14-instance-state.md#143-production-implementation-and-validation-2026-11-13),
[review §14.4](docs/history/milestone-14-instance-state.md#144-independent-implementation-review-2026-11-13)
and [closure §14.5](docs/history/milestone-14-instance-state.md#145-milestone-closure-2026-11-13).
The handoffs and earlier pending statements are historical records.
This is a bounded R2(a) prerequisite, with zero newly demonstrated complete unchanged
original-library implementation closures. No library source/API change, runtime input
or permanent library ABI is authorized by closure.

## Previous completed milestone: M13

[Spec 013](specs/013-generic-references.md) is closed within its bounded
reference-only generics and substituted interface-dispatch scope: immutable
reference properties, generic transport functions, invariant containers and
covariant producer views with result-only bridges. Its private erased
representation uses one body/type per source declaration and checked recovery
casts; it establishes no public library ABI or full runtime closure.

The canonical class-directory/JAR application matches its unchanged 12-line
oracle. Independent review found a P2 generic-print admission bypass; the fix
rejects opaque generic values in scalar-only guards. Follow-up review found no
remaining actionable findings, with six fresh focused tests and three fresh CLI
rejection probes. Broader validation and cached-versus-executed results remain in
[implementation §13.3](docs/history/milestone-13-generic-references.md#133-implementation-and-validation-2026-11-12),
[fix §13.5](docs/history/milestone-13-generic-references.md#135-p2-generic-stringification-admission-fix-2026-11-12),
[follow-up §13.6](docs/history/milestone-13-generic-references.md#136-independent-p2-follow-up-review-2026-11-12)
and [closure §13.7](docs/history/milestone-13-generic-references.md#137-milestone-closure-2026-11-12).
Captured callables, state beyond M14, broader generics and library
integration remain future decisions. Zero new complete unchanged original-library
implementation closures are demonstrated. Library changes and new runtime inputs
remain unauthorized.

## Previous completed milestone: M12

Independent review on 2026-11-12 found exponential repeated lowering of ordinary
`&&`/`||` chains when the right operand has no region statements. The pass now lowers
operand regions once in `ExpressionRegions.region` and reuses them in both paths.
Follow-up review verified the fix and both deterministic/runtime chain regressions,
with no remaining actionable findings. The user authorized closure and commit.
See [follow-up review §12.6](docs/history/milestone-12-conditional-expressions.md#126-independent-p2-follow-up-review-2026-11-12),
[fix §12.5](docs/history/milestone-12-conditional-expressions.md#125-p2-logical-chain-traversal-fix-2026-11-12) and
[review §12.4](docs/history/milestone-12-conditional-expressions.md#124-independent-review-2026-11-12).

The user accepted [spec 012](specs/012-conditional-expressions.md) for implementation
on 2026-11-12; [history §12.2](docs/history/milestone-12-conditional-expressions.md#122-user-acceptance-and-implementor-handoff-2026-11-12)
records authorization. The [implementor handoff](specs/012-conditional-expressions-implementation-handoff.md)
defines the accepted contract. The bounded R3(a) scalar/text expressions and private
branch-local sequencing now use the existing carriers. The accepted exclusions
and prerequisite-only outcome remain: no new runtime ABI/input or complete original
library closure is promised. The review handoff is retained as historical guidance.

M11 remains closed at 379c76e. M12 lowering is implemented, and actual Fenix
class-directory/JAR execution matches the unchanged 26-line canonical oracle.
The fix’s clean offline gate passed 255 tests with zero failures/errors/skips.
M12 production acceptance passed 308 commands and 238 API rejection batches,
including the exact class/JAR oracle. The earlier standalone M1–M11 acceptance
runs remain historical evidence in §12.3; they were not repeated for this fix. See
[implementation evidence §12.3](docs/history/milestone-12-conditional-expressions.md#123-implementation-and-validation-2026-11-12).
Preserve the [investigation](specs/012-conditional-expressions-investigation.md)
and M11 rejection/handwritten-prototype evidence as historical baselines.
The [review handoff](specs/012-conditional-expressions-review-handoff.md) maps the
accepted coverage and review seams. The performance fix passed follow-up review;
closure and commit were authorized on 2026-11-12.
No new original library closure is claimed.

## Previous completed milestone: M11

M10 remains closed at `8b7315b`. The accepted [spec 011](specs/011-interface-chains.md)
is implemented: non-generic single-parent source-interface chains, exact implemented
interface refinements and transitive reference transport, including mutable-local
assignment; multiple class satisfaction requires disjoint ancestor chains. The
private Java-default representation now emits interface `extends`. Diamonds,
re-abstraction, generics, bridges, initialization and library ABI/import decisions
remain separate.

The canonical four-file program now executes through Fenix and matches its exact
25-line oracle in class-directory and executable-JAR forms. Clean offline checks,
all M1–M10 regression/acceptance gates and the expanded M11 production runner pass.
[Implementation evidence §11.3](docs/history/milestone-11-interface-chains.md#113-implementation-and-validation-2026-11-01)
keeps the new Fenix results separate from historical baseline/prototype evidence.
Use the [independent review handoff](specs/011-interface-chains-review-handoff.md)
to audit the implementation and full spec 011 coverage. Independent review has
not been claimed by the implementor. The subsequent [independent review §11.4](docs/history/milestone-11-interface-chains.md#114-independent-implementation-review-2026-11-02)
found no actionable defects: 109 JVM tests, 35 freshly executed CLI tests,
341 production commands and 280 API rejection batches passed, along with an
additional mutable-reference reassignment/snapshot probe. The user authorized
closure and commit on 2026-11-02, recorded in
[closure §11.5](docs/history/milestone-11-interface-chains.md#115-milestone-closure-2026-11-02).

This is **compiler prerequisites only**, with zero newly demonstrated complete
unchanged original library implementation closures. No library sources or public
APIs, runtime dependencies, remote discovery policy or permanent ABI are changed.
Broader R2–R5 work remains a separate decision.

## Previous completed milestone: M10

[Spec 010](specs/010-interface-properties.md) admits shared expression-bodied
interface getters, default and non-default, with non-null Integer/Boolean/String
results, exact class actual refinements and direct satisfaction. Inherited reads
preserve virtual dispatch and one evaluation per executed occurrence, reusing
M9's ordinary Java-default private representation.

[Implementation §10.3](docs/history/milestone-10-interface-properties.md#103-implementation-and-validation-2026-11-01)
records the clean offline build and regression gates.
[Independent review §10.4](docs/history/milestone-10-interface-properties.md#104-independent-implementation-review-2026-11-01)
found no actionable defects: 102 JVM tests, 35 CLI tests, 171 production acceptance
commands including 128 API rejection batches, exact source-map checks and an
additional constructor-override/disjoint-interface probe passed.
The user authorized closure and commit on 2026-11-01, recorded in
[closure §10.5](docs/history/milestone-10-interface-properties.md#105-milestone-closure-2026-11-01).

M11 subsequently added bounded interface-parent edges. Generics, bridges,
initialization, new state, setters, block/reference/nullable getters and broader
runtime imports remain excluded.
No original library implementation has a newly demonstrated complete unchanged
executable closure; no permanent library ABI or dependency-policy change is selected.

## Decisions intentionally left open

| Decision | Resolve when |
| --- | --- |
| Tuple and Sequence scope after M99 | The overnight batch is closed. Decide the next scope before extending Tuple append beyond admitted element domains, general collection dispatch, nested or variadic patterns, pattern loops and expressions, or standalone library compilation and its runtime ABI. |
| Beyond M39 listed streams and replacement | [Closed 039](specs/039-listed-stream-defaults.md) covers exact two-case stream elements, listed literals in `{E*}` contexts and original null replacement. General nonempty streams, spread and tuple literals, wider unions, larger condition lists and nested generators have separate dependencies. |
| Beyond M35 exact generic projections and length bounds | [Closed 035](specs/035-stream-map.md) admits one unary projection shape on the existing exact stream domain and adds two original length methods. Nonempty streams and other protocol results remain open. |
| Beyond M34 lazy filter/comprehension capability | [Closed 034](specs/034-lazy-filter.md) admits one generator and an optional Boolean guard. Multiple generators, broader domains and full runtime remain open. |
| M33 original fold and bounded generic members | [Closed 033](specs/033-stream-fold.md), independent round-1 approval and user-authorized closure: independent closed result types over the M32 domain, opaque generic member accumulation, exact alpha-matched actuals and retained closed methods using private erased adapters. No broader generic methods, reducers or source/API changes implied |
| Beyond M32 source streams and selected Iterable defaults | [Closed M32](specs/032-source-streams.md) establishes exact source producers, null distinct from Finished, private matched carriers and selective executable slots. Full Iterable/Category, nonempty/widened streams, collections/ranges and reducers remain later work |
| Remaining numerical protocols, native Byte and writable targets | [Approved M31](specs/031-numerical-protocols.md) is closed after implementation, validation and independent round-1 approval. It carries forward all three approved [M30 JVM choices](specs/030-practical-numbers.md). General Object.string rendering, first-class ranges, collections/reducers and numeric parse/format have separate dependencies |
| Beyond M26's approved comparators, identity and closed generic function values | [Closed 026](specs/026-projected-comparators.md) covers two projected functions, identity's owner in functions.ceylon and explicit fully closed generic references. Native key ordering, Entry, noop, open/polymorphic function values, callable variance and general source selection remain open |
| Source-object identity beyond M20 | [Accepted 020](specs/020-reference-identity.md) covers a logical Identifiable parameter with a private JVM reference representation for the admitted source-class domain. Broader Identifiable values and native/runtime classification remain open |
| Expansion beyond accepted M16 | [Spec 016](specs/016-generic-callables.md) covers reference-only actuals, exact logical substitution, private typed adapters, immutable T capture and required currying. Both review fixes are verified. Mutable cells, callable variance/storage and wider invocation conventions remain separate |
| Singleton ownership, refinement and protocol iteration | [Accepted 021](specs/021-finished-singleton.md) covers stateless source singletons, empty enumerated bases, explicit string refinements and lazy per-application/per-loader ownership. [Accepted 022](specs/022-comparison.md) adds one literal String parameter and one exact-base formal property. Effectful/cyclic initialization and shared library ownership stay open. Iterator unions/narrowing, null-as-data, Finished overlap and Iterable/Empty closure remain separate |
| General sequence/Iterable representation beyond M27 | [Approved 027](specs/027-comparing.md) uses a private typed array only for listed comparator factory inputs and direct traversal. Real sequence protocols, arbitrary Iterable input and a general variadic ABI remain future decisions |
| Further trusted source selection | M20 authorizes four sole-method pins. M21–M23 authorize the whole Finished, Comparison and Comparable units. [Closed 025](specs/025-natural-order-functions.md) adds the plain comparators and the two complete extrema units. [Closed 026](specs/026-projected-comparators.md) adds the two projected comparators and identity. Other owners, including noop, general library linking and reflective metadata remain open |
| Broader predicate domain | [Accepted 019](specs/019-string-transport.md) covers one non-null String leaf under private erasure. Scalar boxing/specialization, optional actuals, native ABI and callable variance remain open |
| State beyond accepted M14 | [Spec 014](specs/014-instance-state.md) authorizes private state/constructor lowering; M15 permits immutable/owner capture, while public setters, late/global/object state and mutable lexical cells remain separate decisions |
| General reference/optional-numeric conditional results and generalized condition lists | Beyond M29's bounded self and original Comparison choices; scalar/text conditionals remain supported |
| Broader Java loading and compiled Ceylon metadata | Before extending the bounded explicit utility boundary; no implicit runtime imports |
| Named Ceylon modules, version mediation and classpath/JPMS mapping | Before named-module support; do not assume one JPMS module per Ceylon module |
| General library-mode backend layout, metadata and calling convention | M40 establishes the bounded Finished and className owners and two annotation projections. M41 links these owners through a local slice. M42–M43 add a boxed Integer owner and its explicit native call boundary. Broader metadata, native dispatch and standalone library compilation remain open |
| Generic scope beyond M13, boxed scalars, reification, collections and full runtime closure | Spec 013 accepts reference-only generics with private erasure; broader capabilities need separate decisions and no full runtime is established |
| Broader interface hierarchies, bridges, property kinds and initialization | Single-parent chains work under spec 011; spec 013 accepts bounded reference properties/result bridges. Diamonds, re-abstraction, parameter bridges, broader properties and initialization remain later decisions |
| Dynamic Integer loop endpoints | Before admitting them; preserve M7's symmetric distance bound or explicitly decide guard/failure semantics |

## Maintaining this plan

Keep current status and decisions here, implementation contracts in specs, and
commands/options in README.md and docs/usage/. Append dated implementation,
validation and review records to docs/history/ without rewriting earlier evidence.
Link the relevant record here instead of growing this file into another log.
