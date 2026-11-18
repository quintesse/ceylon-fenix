# M36 — original stream element access and search

**Approved 2026-11-18 with search included.** Baseline is closed M35
`3d73fa41e12644dce221289fa1c108a3de85db4c`.
**Closed 2026-11-18 after independent round-2 approval and user authorization.**
[Milestone closure](../docs/history/milestone-36-stream-element-access.md#2026-11-18-milestone-closure)

Execute the original `Iterable.first` and `Iterable.last` getters and
the `getFromFirst(Integer)`, `find` and `findLast` methods on exact `Iterable<E,Null>` streams
within the closed M35 element domain. Preserve the original declarations and
bodies and enable exact source refinements through ordinary virtual dispatch.

## Observable contract

- An Integer stream yielding 1, 2, 3, mapped with `(Integer n)=>n*10`,
  yields 10 from `first`, 20 from a retained `getFromFirst` called with 1,
  30 from `last`, and null from `getFromFirst(3)`. Positive `exists`
  narrowing can consume these results as Integer, so a public program prints
  `10\n20\n30\nabsent\n` through both class-directory and executable JAR
  entry points under `java.base`, with empty stderr and exit 0.
- Empty streams return null for all five operations. On Boolean, Float and
  Byte, present values including false and zero survive transport and
  narrow back to the exact primitive type. Cover String and a nullable
  concrete source reference alongside a nullable String input, including
  identity and a genuine null payload.
- An effectful iterator makes traversal observable. `first` opens one
  iterator and pulls once even when the first payload is null.
  `getFromFirst` counts null payloads, returns immediately at a match, and
  takes the original exhaustion path for missing and negative indexes.
  `last` starts by reading virtual `first` and then opens a fresh iterator
  and exhausts it. On an unstable producer the two traversals can see
  different data. If the second traversal is empty, return the value from
  the first getter. Cover a final null replacing an earlier present value.
- Exact source actuals dispatch through concrete and exact Iterable receivers.
  A source override of `first` affects inherited `last`; an overridden
  indexed method is respected by a retained exact reference. Retaining
  `receiver.getFromFirst` evaluates the receiver once and defers traversal
  or override effects until invocation.
- Search skips null payloads before calling the exact `Boolean(Element&Object)`
  predicate. For the nullable String stream `[null,"early",null,"late"]`
  and a predicate matching both strings, `find` calls the predicate once and
  returns `"early"`. `findLast` visits both present elements and exhausts the
  stream before it returns `"late"`. Empty input and no match yield null.
  Direct and retained calls preserve virtual dispatch to exact source actuals.
  Retention evaluates the receiver once and defers the search until invocation.
- A source-checked application outside the admitted domain, or an otherwise
  legal widened callable signature, gets a located backend diagnostic and
  exit 1 without publishing output. Existing checker diagnostics remain in
  force for invalid accesses and using a potentially absent result where a
  present value is required.

## Architecture and boundary

Keep the exact checked element and absent arguments through admission. Use
private nullable carriers for the four admitted primitives, with boxing and
unboxing at optional boundaries. Keep existing nullable text and concrete
reference representations. An erased slot may carry the result internally,
with exact logical checks at call/refinement boundaries. Keep the genuine
Finished sentinel separate from null; never unbox before proving presence.
Permit exact optional scalar transport needed by these operations and their
refinements, including locals, return, assignment, retained call and positive
`exists`. Optional primitive results use the private numeric boxes already
used by stream erasure and a nullable Java Boolean carrier. Keep primitive-only operations guarded by the ordinary checked
type. The representation establishes no reusable Ceylon ABI.

Demand-select trusted executable bodies by checked declaration identity.
Select the inherited first getter when the original last body is reachable,
and preserve virtual dispatch for its call. Verify the first body's original
assertion against its owner Absent and genuine null. Under the admitted
Absent=Null contract this assertion succeeds; its success does not justify
admitting general assertions. Reuse existing Finished narrowing and
stream for/else where the checked shapes agree. In a statement without an
else branch, execute an ordered `if (exists binding, booleanExpression)`
by evaluating the exists source once and testing the Boolean expression only
in its narrowed branch. The original search predicates use their checked
owner `Element&Object`, which closes to the exact non-null element type.
Use ordinary checked source bodies for all five operations.

Out of scope are other Iterable methods, nonempty or widened streams,
nullable primitive stream elements, covariantly narrowed actual signatures,
arbitrary unions and intersections, generalized assertions and condition
lists, widened search callbacks or bound signatures, and library source,
API, native or dependency changes.

## Implementor handoff after approval

1. In `VerifiedStreamUnit.java`, extend identity and shape verification to
   the five selected declarations. Preserve the distinction between checked
   `Absent|Element` and `Element?` before closed substitution, and require the
   original search callback intersection and ordered guard. Extend
   `StreamProtocolTest` to cover the verified owners.
2. In `ScalarLowering.java`, extend `selectStreams` for getter references,
   actual declarations and the original last-to-first dependency. Lower
   the checked bodies through ordinary statement and expression lowering.
   Admit read-only block getters for exact refinements and the verified
   original getters. Lower the search guard through an exists branch containing
   a Boolean branch. Check optional type conversion and sequencing at the
   getter, loop and callable boundaries.
   Verify original selection is lazy and that M35-only applications omit
   the new bodies.
3. Extend `StreamCompilerTest` and the existing packaged stream fixture
   with the oracle, effect counts and rejection cases. Cover direct and
   retained use through the public compiler. Run affected tests during edits
   and reconcile existing original-source accounting. On target, the credit
   becomes 54 original bodies, including 16 Iterable defaults, with the
   same complete-file and intact selected-body file counts.
4. Freeze candidate inputs and run the single timed offline completion
   command from the [development guide](../docs/usage/development-feedback.md).
   Use the clean form if production build or generator inputs change.
   Record fresh totals, coverage changes, reports, input identity and elapsed
   time for independent review. M35's clean run took 576.2206576 seconds,
   leaving 23.7793424 seconds against the strict 600-second completion budget.
   Combine compatible cases in the existing suite.
