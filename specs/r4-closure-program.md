# Proposed R4 program after M170

**Decision requested.** Approve M171 and M172 as one batch, with a separate
working product, validation, independent review and local commit for each.
The scope of this proposal is the first shared runtime calls and iteration
protocol. R4 remains open at both exits. The [gate audit](../docs/history/r4-gate-audit.md)
records the verified starting point. The [execution investigation](r4-execution-investigation.md), [per-path target inventory](../docs/history/r4-inventory.md)
and [native investigation](r4-native-investigation.md) trace the larger cycle.

## Capability stages

| Stage and dependency | Observable exit | Relative effort and confidence |
| --- | --- | --- |
| Build and call selected JVM implementations; cross an artifact boundary with real values and iteration | Checked JVM bodies and generic iterator owner in a verified mixed JAR. Independent consumers observe identity, boxed values, null and stable exhaustion. | First batch below. Higher confidence in the two native leaves than in cross-artifact generic lowering. |
| Close the shared collections, callables, native scalar and descriptor dependencies needed by the acceptance program | Execute the combined Singleton, Tuple/Empty, text and captured-map witness from a linked application. Inspect actual defining owners, default dispatch and descriptors across boundaries. Keep an omission manifest. | Substantially larger. Compilation probes expose mutually dependent native and generated implementations. Next batch depends on the ABI learned in stage one. |
| Rebuild the complete target and demonstrate R4 | Select and check every required JVM body, emit and compile all groups, modernize required loader seams, package every resource, reconcile ownership and execute the gate suite from a clean source-only build. | Largest, lower confidence on loader, metamodel, serialization and the extent of shared syntax still to lower. Some work must move into the previous stage if its witness reaches it. |

### M171. Trusted JVM leaves in a linked runtime

Build the complete JVM implementations of original `identityHash` and
`infinity` into a mixed runtime that can also serve the existing ordering
and scalar consumers. Deliver their shared compiler-to-runtime binding,
including a function and a getter. The build inputs are the byte-identical
Ceylon files, the JDK's actual signatures, and the explicitly selected
runtime sources. Own the checked native header/JVM-body pairing, scoped JDK
imports, Ceylon-to-Java member naming, object/primitive conversions and source
locations. Pairing must survive same-named JS branches. Record the selected
declarations, source digests, target members, generated owners, current full
target omissions and applicable adaptation notes.

**Witness.** Compile a Ceylon program defining an identifiable Tag. Call
`identityHash` twice on one instance and compare the results. Observe that
`infinity > 1.0`. From a separately compiled Java consumer compare the hash
with `(long) System.identityHashCode(theSameObject)` and compare the getter
with positive infinity. Inspect generated source/map plus bytecode for both
linked calls into the runtime. JVM constant inlining inside the getter is
valid. An existing application literal or JVM identity comparison would pass
a value-only test. No assumption about distinct objects' hash values.

**Implementor handoff.** Start at LanguageBootstrap and the semantic pipeline,
VerifiedLanguageSlice, LanguageLibraryBuilder, SourceLibrarySymbols,
ScalarLowering, JavaEmitter, LanguageRuntime and IsolatedJavac. Add an explicit
trusted selection to the library-build path. Use public JDK symbol APIs for
the selected class, static method and field. Derive linkage from resolved
declarations and verified product inputs. Avoid admitting arbitrary user
native declarations or broadening plain-Java interop. Reuse the existing
staged publication, verification and CLI linkage. A file selected for JVM
semantics may contain JS bodies which have no JVM output. A trusted product
must be authenticated against compiler-side expectations independent of its
self-reported hashes.

**Failures and review.** Exercise absent/wrong JVM implementation, incompatible
or absent JDK member, altered input, ordinary untrusted native source, and
absent or substituted runtime. Expect a source diagnostic for a semantic
mismatch and an input/linkage diagnostic for an invalid product, with no
partially published artifact. Keep current named products and scalar programs
working. Verify Java int widening including its sign at the binding, effective
JVM member identity and absence of any app copy of the two new owners. Expected
effort medium to high; no language API change required.

### M172. Shared Iterator, Finished and boxed nullable elements

Extend the new runtime with the original `Iterator<out Element>` contract.
Publish one library-owned Finished type and canonical singleton per loader,
one verified Integer carrier for the new cross-artifact paths, and a callable
`next()` boundary for `Element|Finished`. Lower a Ceylon producer implementing
`Iterator<Integer?>` and a consumer of that protocol across compilation
boundaries. Reuse declaration/refinement information, ordered evaluation,
nullable storage and single-evaluation narrowing from application mode.
Runtime identity must survive both Java and Ceylon calls. Keep scope to the
actual Iterator and emitted member contract. A test producer can implement
this formal interface directly.

**Witness.** Independently compile the producer and consumer against the built
runtime. A Java driver can wire their exported entry points, avoiding a new
general Ceylon module loader. Use a stateful producer returning integer 42,
null, finished, finished. Count calls and print four classified results in
order. Also pass an immediately exhausted producer and a separately compiled
Java implementation to the Ceylon consumer. Check canonical sentinel identity
and that nullable data round-trips through the actual shared Integer carrier.
Check equal values from independent boxed allocations through both a Ceylon
call and an independently compiled Java observer. Check unequal values and
consistent hashes for equal boxes. Current ordering boxes fail this equality
probe. Derive the new owner behavior from the pinned implementation, and
account explicitly for mixed Integer/Float behavior and any remaining limits. Inspect bytecode for a call to the runtime
interface and the defining owners of the box/sentinel. Test direct next
calls, so Iterable/Singleton need no substitute implementation.

**Implementor handoff.** Use M171's verified mixed artifact, entryless source
library exporter, explicit runtime link and the existing stream, union and
Integer lowering. Extend the symbol map to retain the generic formal, applied
type, nullable element, result union and erased JVM signature through library
and client lowering. Run a javac/javap producer-consumer probe against the
candidate ABI as the first checkpoint. Record the real descriptor contract
and every omitted metadata/reification operation. Static generic signatures
alone do not witness a runtime type test. If these examples need a wider
descriptor or collection cycle, return the measured edge for a batch decision
before widening scope. Preserve source bodies, boxing semantics, metadata
already required by the product, and existing verified product contracts.

**Failures and review.** A String-producing implementation must fail checking
against an Integer iterator. A wrong `next` descriptor, duplicate or stale
runtime owner, and a missing input must fail at the appropriate compiler or
link boundary. Rejection must preserve existing outputs. Exercise null before
Finished, repeated exhaustion, independent consumers and relocated runtime in
the existing behavior families. Review the class inventory for private app
cursor/box substitution on the cross-artifact path. Expected effort high with
medium confidence. Packaging a complete Singleton, Iterable or Callable is a
later stage.

## Batch operation and cost

At milestone start, refine against its exact committed baseline. Run focused
checker, builder, emitter/ABI and CLI cases during edits. Extend existing
families with combined success fixtures and individually observable failures.
Share prepared immutable artifacts within a test where compatible. Keep real
packaging, Java compilation and separate-JVM execution. Freeze the candidate,
use the timed clean offline command for generated/compiler/distribution output
changes, and apply the development guide's incremental command only when its
criteria apply. Keep one suite invocation at a time. The M170 incremental
cost leaves 28.94 s to the 630 s limit; the clean cost for a changed generator
is unmeasured on this candidate. Inspect staging, CLI critical path and repeated
compilations before adding work. Record command, environment, timing, totals
and coverage in development-feedback. Over budget leaves the milestone open.

A separate reviewer verifies the candidate identity, ABI evidence, input
isolation, regression preservation and timed result. Reuse full evidence only
for identical inputs. Fix actionable findings and revalidate. After approval,
verify the frozen manifest, record closure and commit locally before starting
the next milestone. At batch end compare measured review/suite cost, supported
call shapes, emitted ownership and remaining inventory before proposing another
batch. No later stage is authorized by this proposal.

## Full-product decision

Use the gate audit as a living exit checklist. Reconcile expected versus
actual entries and source provenance in both directions. Build from only
checked-in sources, regenerated compiler outputs, provisioned Gradle dependencies
and JDK 25 in an isolated location without an accessible sibling or seed. Compare
JAR and class digests, verify classfile/source ABI plus metadata and resources,
inspect missing dependencies, and launch the prescribed combined witness and
scalar controls in a clean JVM with explicit runtime inputs. Keep all temporary
source, native, generated-owner, metadata and resource omissions visible until
resolved. Full R5 reflective invocation, services, process and serialized graph
semantics remain a separate behavioral assessment.
