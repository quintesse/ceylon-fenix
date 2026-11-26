# M206 checked Float stream extrema

Publish the checked generic Float.min and Float.max on the existing Float
runtime owner. Verify their original Ceylon declarations, including the
sole type parameter Absent bounded by Null, the exact Iterable<Float,Absent>
argument and the Float|Absent result. Project the checked initial value,
ordering, zero and NaN branches, returns and absence assertion. Keep the
pinned Float.ceylon byte-identical and attribute the two checked bodies.
The public JVM descriptor is (TypeDescriptor,Iterable)Object.

Support direct listed Ceylon calls with an inferred or explicit closed
Absent of Null or Nothing. Admit exact Float source Iterable producers,
including independently compiled nullable and nonempty applications, the
existing Float Singleton and canonical Empty. Preserve the checked
Absent result even when a nonempty input is passed to an explicitly
nullable call. Void is the Java generic marker for Nothing. A separate
bottom descriptor answers false for whether null is admitted. The JVM
optional Float result carries either the runtime Float box or null across
a source-library boundary. Applications convert that nullable result at
the call boundary to their existing private optional numeric carrier.
The checked nonempty result unboxes as a Float. Reject unsupported or
incompatible iterable and Absent applications before publication.

Standalone application calls use the established public Empty and
Float Singleton inputs. Source-defined Float producers and their
cursors cross the separately compiled source-library boundary. The
application-local private producer representation follows the existing
M200 transport boundary.

Acquire the original iterator once. Use canonical Finished and preserve
each pull in encounter order. Preserve both signed-zero orderings and a
NaN payload. An encountered NaN or the decisive infinity cuts off later
pulls. An opposite infinity leaves the stream open and a later exception
escapes. Empty returns null when allowed. A lying nonempty iterator
raises the original assertion. Correct the inherited map projection so
a mapped admitted nonempty source and a chain of maps preserve the
bottom absence descriptor. Existing Ceylon map admission remains scoped
to the already supported element and callback shapes.

Use the maintained Float behavior family to check separate source
compilation, actual JVM call descriptors, nullable and nonempty result
carriers, signatures, origin, real execution and causal refusal.
Retain the earlier products and witness oracles. Open Absent forwarding
and the JVM-native Array, List and iterator alternatives remain later
work. The checked loops provide the control for that native decision.
Run the canonical clean suite and compare completion and affected case
times against M205 and the batch baseline.
[Approved scope](r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
