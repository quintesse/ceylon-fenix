# M218c standalone Float streams

Baseline is M218b commit `0d032b194deaf8fdb971b87df34edc41a78e3a1a`.
With the verified complete Float runtime, a standalone application can use
closed `Iterable<Float,Null>` and `Iterable<Float,Nothing>` views and direct
source implementations of those interfaces and `Iterator<Float>`. Exact
checked refinements bind the public iterator and next slots. Each producer
acquisition and pull retains its source effects, yields a runtime Float box
or the canonical Finished, and preserves the checked absence and widening
rules. The verified Array and List views retain their physical identity.

Nonempty listed Float stream enumerations supplying a verified Float stream
operation use the existing public deferred-list helper. The helper's arguments execute lazily at each
pull through fresh cursors. Float Array keeps its eager direct tuple adaptation.
Native Float aggregation and extrema continue to traverse the admitted stream
and propagate errors along their original dispatch paths. Direct print of a
linked optional Float uses the runtime's Float text and the pinned print
function's `<null>` spelling.

The application and registered JAR observations retain the M218b prefix.
Public linkage begins at checked native Float inputs or actual public Array
and List transfers. Named views follow checked declarations, arguments and
returns. A listed initializer or a closed absence widening on a legacy path
retains the existing private representation. A producer using an unprojected default and an existing private
Iterator formal or result retain their private representation across the
connected component. Separate public and private components can coexist
in one application. A component required by both cursor representations
retains its private representation, so a native call requiring that
component remains outside this checkpoint.
The dual Iterator and Iterable witness, prior public products and the
Integer map route remain executable. General streams,
callable values and open Absent forwarding remain outside this checkpoint.
