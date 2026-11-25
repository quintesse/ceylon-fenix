# Proposed R4 Float and reproducibility batch

Proposed on 2026-11-25 against M197 at `6bd77c3fff79bd331204a7c37f361ec0044d2e2c`.
The user approved M198–M203 on 2026-11-25 for implementation, independent
review and local closure commits. Each milestone has a runnable exit. The
batch exit adds boxed Float protocol dispatch and
stream aggregation to the combined R4 witness, preserves the scalar oracle,
and checks that independently rebuilt applications and runtime agree by
class and resource content.

## Evidence and route

M197 ran the 41-line scalar and 65-line combined oracles against a
reproducible 122-entry runtime with 70 projection omission rows. The suite
passed 688 fresh tests in 524.359 seconds. The scalar application showed
variation in private helper numbering that was also reproduced with M196.

The M197 probe compiled the List and iterator portions of the original
native `Float.sum`. The exact native method failed at two Array references.
The full Array input drew 317 javac diagnostics including cascades, with
collection, descriptor, metadata, metamodel and serialization dependencies.
The checked `Float.ceylon` unit also contains original sum and product loop
bodies. The proposed witness uses those bodies on the admitted Empty,
Singleton and source-Iterable inputs. Native primitive Array fast paths,
including float-array accumulation precision, remain an explicit R4
obligation. Parse and format remain separate groups. Source inspection found
the parser's enumerated state machine, String slicing and ParseException,
and the formatter's StringBuilder, rounding and default-argument
dependencies. The batch relies on the archived M197 probes and current
source inspection for feasibility.
[M197 evidence](../docs/history/milestone-197-numeric-replay.md) ·
[Target inventory](../docs/history/r4-inventory.md)

## M198 · Link the original numeric protocol hierarchy

Start with the checked `Numeric`, `Number` and `Exponentiable` declarations and
the published Comparable and additive protocols. Probe their shared parent
slots, self bounds, erased signatures and refinements with isolated javac
and javap before freezing the contract. Verify whether the existing
Comparable projection and Number defaults fit the same dispatch layout.
Reuse source-mode lowering for the original Number defaults where it agrees
with the checked linked declarations.

An independently compiled source implementation exercises inherited
Number behavior and one Exponentiable operation through exported protocol
types. Observe the actual defaults, bridges and dispatch from Ceylon and
Java. Reject bad self and exponent arguments and a substituted bridge.
Retain Byte, Character and standalone source Numeric behavior. This milestone
publishes the protocol prerequisites for Float.

## M199 · Dispatch boxed Float through the published protocols

Use M198 to extend the existing Float owner with the original native
instance bodies and required bridges for the admitted Number and
Exponentiable contracts. First compare the pinned Java signatures with the
current projected Float and report each necessary adaptation. Use one box
through separately compiled Ceylon producer and consumer JARs. Read sign and
fractional part through Number and invoke power through Exponentiable.
Observe the runtime owner and erased bridge from Java, including dynamic
dispatch through an interface view. Cover signed zero, NaN, infinity and the
existing Float/Integer equality and hash regressions. Keep Float Singleton
transport and standalone scalar callers working.

Array aggregates, Float parse and format, and native members outside the
selected protocol contract stay in the omission ledger.

## M200 · Traverse runtime Float values through a source Iterable

Extend the linked Float transport beyond Singleton to a separately compiled
source Iterable producing an exact Float stream. Reuse the checked Iterable
and Iterator contracts and the existing Float carrier. A separate Ceylon
consumer reads two different values, then Finished. A Java observer confirms
that two cursors advance independently, exhaustion is canonical, and the
payloads and descriptor come from the explicit runtime. Include an empty
path and a throwing pull. Reject optional or incompatible element types at
the source boundary. Preserve Float Singleton, nullable Integer and existing
captured map behavior. General List and Array linking remain separate.

## M201 · Link original Float sum and product bodies

Lower the two checked loop bodies in the pinned Float declaration into the
runtime using M200's public traversal slots. Confirm that trusted static
member selection and loop lowering can publish these bodies with the same
Float owner as M199. Stop for reassessment if this requires a broad
native-owner or collection ABI change. Exercise Empty, Float Singleton and
the M200 source producer through separately compiled Ceylon calls. Compare
raw floating-point bits where signed zero matters, and exercise NaN,
encounter order with non-associative operands, and exception cutoff.
Inspect calls to the published Float methods and original Iterator slot.
Preserve the native Array and extrema omissions and existing scalar behavior.

## M202 · Stabilize scalar helper numbering

This milestone can run after M197 independently of M198–M201. Begin by
reproducing the archived M197 scalar class differences and locating the
ordering decision that assigns private helper names. Compile the unchanged
scalar fixture in fresh processes in the worktree and in an isolated checkout,
with a fixed equivalent input set. Require equal per-class hashes and
disassembly, then run the unchanged oracle in ordinary and registered
launch. Verify that stable naming preserves overload identity, evaluation
order and source locations, and that relocated output paths have no effect
on the compared class bytes. Use the existing emission and replay coverage.
Record any independent difference outside helper numbering before expanding
the scope.

## M203 · Replay both witnesses against the rebuilt successor

Use the outputs of M201 and M202. Extend the combined fixture with boxed
Float interface dispatch and aggregation through the separate producer.
Preserve all 65 prior combined observations and the unchanged 41-line scalar
oracle. Build the mixed runtime in a source-only isolated checkout with
provisioned offline dependencies. Compare class and resource names, bytes,
provenance and index in both directions. Compare the scalar and combined
class inventories and hashes across rebuilds. Replay class-directory and
JAR executions in ordinary and registered modes with explicit local inputs,
full verification and `java.base`. Inspect owner origins and call sites.
Verify that missing, conflicting or tampered runtime inputs preserve the
accepted outputs. Reconcile the remaining omissions and identify the next
measured dependency group.

## Validation and batch boundary

Use focused checks during edits and one timed completion invocation at a
time on frozen inputs. Use the development guide's clean offline command
for production compiler, generator or distribution changes. Compare each
run to the preceding comparable baseline and to M197, including the
expanded CLI cases and critical path. Reuse fixture preparation, retain real
separate compilation and execution, and investigate threshold crossings.
The M197 run leaves about 106 seconds to the 630-second limit. Record
elapsed time, test totals, coverage and independent review for each
milestone before closure.
[Development feedback](../docs/usage/development-feedback.md)

R4 remains open after this batch for complete JVM source selection and
mixed implementation closure, complete class/resource reconciliation and both
witnesses on the independently rebuilt full product. Reassess Array and the
remaining native and generated groups from measured dependencies at the
batch exit.
