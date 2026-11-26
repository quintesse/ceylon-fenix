# M204 original two-operand Float extrema

Publish the original JVM members `Float.smallest(Float x, Float y)` and
`Float.largest(Float x, Float y)` in the `--float-pair-extrema` successor to
`--float-aggregates`. Keep the checked Float.ceylon intact. Verify the source
declarations by direct member identity on the pinned Float class, including
public/static shape, exact Float parameters and result, and parameter names.
Import the exact pinned Java method excerpt with its license header. Its
`Math.min` and `Math.max` calls require only `java.base` and the existing
metadata annotation. Record the upstream paths, line ranges and selected
public static JVM descriptor `(DD)D`.

Support direct calls with two listed arguments on the verified successor
in applications and independently compiled source libraries. Evaluate each
operand once in source order. Check the static target by declaration
identity so matching spellings elsewhere retain their own bindings.
The verified predecessor is still accepted for its existing bindings.
It must refuse these calls with a located diagnostic. A missing, altered
or substituted successor entry must fail runtime admission and preserve
previously published output.

Extend the existing Float behavior family with independently compiled
Ceylon calls and a separate Java observer. Check finite values and both
orders of signed zero, opposite infinities and NaN with a numeric operand.
Inspect the runtime signature, native calls, Ceylon call sites and origin
of the loaded Float class. Preserve predecessor payload fingerprints,
the existing witness oracles and runtime-owned Float protocol and
aggregation coverage. Fixed function references, general named-argument
and user static lowering, stream extrema and the remaining Float members
stay in their existing later scope.

Run focused tests while editing and the clean offline suite for the frozen
runtime builder change. Compare the affected Float case and wrapper with
the last comparable clean candidate, and keep the M203 incremental
measurements separate.
[Approved milestone](r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
