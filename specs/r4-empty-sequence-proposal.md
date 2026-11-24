# Proposed M176 — the shared empty sequence and native Callable signature

## Observable result

Publish the canonical empty sequence from a Ceylon producer. An independently
compiled Ceylon consumer receives it through the public sequence interface.
A separately compiled Java observer checks the same instance against the
relocated mixed runtime. Both see size zero, null at index zero, the same
empty object as its rest, and repeated canonical Finished from its iterator.
Compile the complete original native Callable.java against this public
Sequential owner. Exercise fixed and sequence-taking calls on a separately
compiled Java implementation. This last witness exercises the signatures
of native Callable. Capturing a Ceylon function requires additional work.

## Dependency evidence

The original emptyOrSingleton function selects the canonical empty object
for null and constructs a Tuple for a present value. Both branches must
eventually run from one published body with a runtime argument. Compiling
empty.size on M174 printed 0 using private application classes. Verify the
new public owners through their defining JAR and independently compiled
callers. Test missing or modified owners with existing outputs in place.

On the final isolated M175 compiler, both `emptyOrSingleton(null).size`
and `emptyOrSingleton(42).size` passed source typechecking and failed linked
compilation with a located diagnostic and exit 1. The explicit optional
argument also typechecked. The `empty.size` control ran and printed zero.
Commands, verified source inventory, diagnostics and class-loading logs
are recorded under `build/m175/coordinator/final-collection-probe/`.

The nonempty path also has a runtime dependency beyond the Tuple constructor.
TupleIterator requests the reified element type during construction.
Tuple.computeType asks for the iterated type of the empty tail, combines
it with the payload's type and constructs an applied Tuple descriptor.
The complete Tuple class additionally links sequence companions and
serialization and metamodel declarations. A later proposal must cover the
actual first, rest, descriptor, element identity and repeated exhaustion
on this path alongside emptyOrSingleton(null).

## Implementation and review boundary

After adding Character, the isolated JDK 25 probe verified 74 source inputs
against the pinned inventory. Its handwritten bounded protocol projection
compiled the complete native Callable interface. A Java observer inspected
all 15 declared methods and exercised fixed and typed variadic calls.
Taking Sequential off the classpath still allowed Callable to load, but
reflecting on its methods failed with NoClassDefFoundError. Verify method
resolution and execution during acceptance.

Against the same projected protocols, javac produced 302 diagnostics for
Tuple alone, one for AbstractCallable alone (the missing sequentialCopy
method), and 309 for Tuple, AbstractCallable and arrayToTuple together.
Applying the two logical Callable type arguments to the runtime descriptor
failed its JVM arity check. These probes identify concrete dependencies;
their diagnostic counts depend on the selected inputs.

Trace the required public slots into checked original List, Sequential,
Empty and iterator declarations. Generate their original bodies and owners,
record omissions, and preserve the Ceylon-facing declarations unchanged.
Inspect the erased and generic signatures of every native Callable overload.
Verify source-only reproduction, class and resource changes, the existing
integrated suite and the repository's 630-second budget. Before expanding
to Tuple or AbstractCallable, reconcile trusted logical descriptor arity
with JVM generic arity and the real dependencies of sequentialCopy.

M176 is proposed for approval. Full collection dispatch, nonempty Tuple
execution, captured Callable and String/List interaction remain on the R4
roadmap.
