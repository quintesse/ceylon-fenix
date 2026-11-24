# Proposed next R4 batch: complete runtime and system objects

Approved on 2026-11-24 against M172 at `ecc9fc0`. Deliver the original JVM implementations of both
`runtime.ceylon` and `system.ceylon` together in one independently built
mixed runtime. These two units accounted for 16 of the 157 JVM-mode errors
in the M170 census. Measuring the new trusted selection is necessary before
claiming that any errors have been removed from a full-source check.

## Evidence from the first batch

M171 added two runtime owners. Its clean suite ran in 567.448 seconds after
project task scheduling was corrected. M172 added the generic Iterator owner
and changed the shared Integer carrier. Four ordered pulls through separately
compiled artifacts now distinguish 42, null and two canonical Finished
results. A reviewer also passed a runtime box through a Ceylon forwarding
iterator by reference. The M172 product has 28 classes and eight resources.
Its 664-test clean run took 578.565 seconds, leaving 51.435 seconds of margin.
Neither witness exercises boxed Float, runtime reification, native Callable
or the full collection family. The first batch made the native JDK path and
cross-artifact transport usable. The probes below determine the next boundary.
[Native leaf evidence](../docs/history/milestone-171-trusted-jvm-leaves.md) ·
[Iterator evidence](../docs/history/milestone-172-linked-iterator.md)

## M173 acceptance and handoff

Merge the two native object headers, their shared Ceylon members and their
JVM actuals. Emit both original objects, their 17 native properties and
their two original string refinements. Preserve canonical first access,
stored initializers and per-read computed getters. Extend the existing
trusted platform model to select multiple members from one owner, aliased
and nested imports, static bean properties, instance receivers and overloads.
Cover the actual field and method types in the selected body, including
`Math.ulp(double)`, signed int widening, Java strings and Java long bounds.
Preserve the original files byte-for-byte.

Use M171's trusted checking, Java symbol resolution, source mapping and
linked runtime publication. Reuse library object and initialization lowering.
Retain M172's iterator and boxing contracts in the new product. Include the
source-to-member and owner/resource records, explicit omissions and ABI
checks. Avoid introducing a feature-specific alternate implementation of any
property. Select platform symbols by their resolved JDK declarations.

Compile a Ceylon consumer and an independent Java observer and run them in
a clean JVM with the explicit runtime JAR. Call every property. Compare
numeric bounds and floating-point bits, runtime version, charset and original
string renderings. Compare clock results within bracketing reads of the same
JDK clock. Re-read timezone and locale after a controlled change in that JVM,
and verify the same singleton instance serves each read. Inspect generated
instructions and maps to establish which getters read on demand. Pin expected
signatures; avoid pinning machine-specific locale, clock or charset values.
Reject a mismatched field/method descriptor, missing JVM member, tampered
artifact and attempted ordinary-user native declaration with located diagnostics
and intact prior outputs. Exercise existing scalar and iterator consumers.
Run focused existing behavior families, freeze, time the documented clean
suite below 630 seconds, review independently, verify the candidate and commit.

**Probe.** On JDK 25 with `java.base`, an independent Java program resolved
15 JDK member bindings via public MethodHandles and executed a sample reading.
Under the probe's locale and timezone the sample produced
`25 en-US 0 UTF-8 7ffffff7 3cb0000000000000`. Those last two values are
the maximum array size and the raw bits of the ulp of 1.0. The probe only
establishes the platform side. Effort is high, with moderate confidence once
native object merging and overload resolution work through the checked tree.

## Dependency checkpoint before committing to the collection cycle

Before choosing the subsequent implementation batch, measure a nominal
descriptor design against original Boolean, ParseException and iterator
helper consumers. Decide which class/applied-type operations have complete
implementation and which require the explicit local model catalog. Any
bounded representation needs genuine observable descriptor behavior, a
specified expansion path and an omission ledger. An API or architectural
tradeoff outside approved scope returns for a decision.

Scratch javac controls used the M171 runtime, all 64 unchanged metadata
sources and empty source/module search paths. Callable alone produced four
missing Sequential references. Callable, AbstractCallable, Tuple and
arrayToTuple together produced 440 errors. Extending that trial with the
descriptor sources produced 542 errors. The three Boolean sources alone
produced 18 errors; adding the full upstream descriptor pair produced 200.
Two native iterator helper sources produced nine errors. These counts refer
to different selected inputs. None produced a usable class set.
`TypeDescriptor.klass` itself consults Tuple, and actual generic subtype
paths can reach the metamodel loader. A future Boolean/iterator batch
therefore depends on the result of this checkpoint.

For the eventual collection batch, generate real Sequential/List/Ranged,
Empty, Callable/default/variadic helpers and descriptor/serialization
dependencies before compiling the mutually dependent Java sources together.
Require a separately linked one-element Tuple from emptyOrSingleton, true
empty and nonempty variadic tails, and an actual captured Callable consumed
by native code. Follow with the full Singleton/String/Character/List oracle.
Confidence on the exact split is lower until checked-body and binary dependency
evidence agree. The complete target ledger, clean regeneration and scalar
regressions remain R4 gates. Broad metamodel and serialization behavior
remain R5.
