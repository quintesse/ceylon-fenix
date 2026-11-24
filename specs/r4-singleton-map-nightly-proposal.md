# Approved nightly batch after M178 · Singleton and captured map

Start with **M179**, the [suite runtime investigation](r4-suite-runtime-investigation.md). M178 passed 674 fresh tests in 625.5973674 seconds, leaving 4.40 seconds against the 630-second limit. The same frozen candidate previously took 643.7432608 seconds. Begin the six witness milestones below after the M179 checkpoint, including if the 560-second target is missed. Each has its own executable exit, review and closure. R4 stays open through M185. [M178 timings and closure](../docs/history/milestone-178-empty-or-singleton.md)

## Evidence at the planning baseline

At clean main `e7604c5`, Temurin 25.0.4.1+1, the staged M178 runtime matched SHA-256 `b8710b5b1c2fc8ee53ffd737310030dd66dbccb90695d8c458ec313e7f2d73c4`. Its public Sequence inherits List's iterator and adds first. Disassembly found the 15 native Callable methods, including the erased unary call, and only nominal descriptor construction. Lookup of the public Singleton and Iterable owners failed. The bootstrap Singleton and Iterable files matched upstream Git blobs `4c1505b7d27051261fb648b46880a048d31d4be4` and `c7384fb54533d990e18bf797639e3d51556f03b2` at pin `060c4fa`.

Four one-method classes in package `probe` passed `cli/typecheck.java --source-root`. Each independent `cli/compile.java --library --source-root … --language-runtime … --out …` returned 1 and published no JAR.

| Checked source method | Observed JVM diagnostic |
| --- | --- |
| `shared Singleton<Integer> make(Integer item) => Singleton<Integer>(item);` | Source library types require admitted source references, String or String? |
| `shared Iterator<Integer?> make(Integer? item) => Singleton<Integer?>(item).iterator();` | Source libraries support direct calls to supplied members and print |
| `shared Integer(Integer) offset(Integer delta) => (Integer item) => item + delta;` | Source library type restriction at the exported callable |
| `shared {Integer*} transform({Integer*} items, Integer project(Integer item)) => items.map<Integer>(project);` | Source library type restriction at the stream boundary |

Whole upstream `AbstractCallable.java` produced one javac error for the five-argument `Util.sequentialCopy`; whole native `String.java` produced 417 diagnostics. Each invocation used `javac --release 25 -proc:none -implicit:none -XDrawDiagnostics -Xmaxerrs 1000`, empty source and module paths, and only the verified M178 runtime on the classpath. Both returned 1 with zero classes. Scratch sources and javac logs are under `build/r4-post178-planning/`. These probes used the staged compiler. Planning did not run a fresh suite.

The source-defined Singleton can reuse the existing public Sequence, Iterator, Integer and Empty. Its original iterator captures the element and gives each cursor its own Boolean. Fixed-unary calls can reuse the existing native Callable interface. Bringing all of String forward would also need List defaults, binary callbacks and additional native protocol owners. The javac count includes cascades. It measures whole-file admission and gives no estimate for an individual method. [Earlier dependency investigation](r4-execution-investigation.md)

## M180 · Construct and traverse the original Singleton of Integer

From the pinned, checked `Singleton.ceylon`, emit its generic owner, captured constructor parameter and the original first, size, rest, indexed read and iterator/next bodies. Trace the parameter binding, independent `done` field, both returns and inherited List.get delegation. Record the omitted members, including both string refinements and serialization. Preserve the current private indexed path in mixed applications.

A Ceylon producer returns `Singleton<Integer>(item)` across a library boundary. A second Ceylon library consumes the public view. An independent Java driver observes size one, an identical Integer box at first and index zero, null out of bounds and the canonical empty rest. Interleave two cursors. Each yields the original box then Finished repeatedly. Inspect the exact defining Singleton, sequence and iterator owners. Check the applied element descriptor against the supplied Integer owner and reject a wrong box/descriptor combination at its supported entry point. The M178 present branch still constructs Tuple.

## M181 · Retain optional element identity through Singleton and its cursor

Extend the same owner and public transport to `Singleton<Integer?>`. Derive the element descriptor from the checked application for both 42 and null. Both instances have size one and the same optional element descriptor. Null is yielded exactly once before canonical Finished. Interleave null and present cursors. Compare with `emptyOrSingleton<Integer?>(null)`, whose size is zero and first pull is Finished.

Represent Null and the bounded optional descriptor faithfully. The Java observer checks that the two orders of the optional alternatives compare equally and have equal hashes, and that the optional differs from plain Integer. Verify the element descriptor retained by the owner and cursor even when a payload supplies no runtime class. Preserve existing nominal factory arity checks and loader identity. Wrong closed argument types and a missing descriptor dependency must produce a located source or artifact diagnostic. Record larger unions, subtype queries, metamodel conversion and full serializable classes as open.

## M182 · Export a captured fixed-unary native Callable

Compile a Ceylon closure factory and a separate consumer taking and invoking `Integer(Integer)`. Exercise the actual `ceylon.language.Callable.$call$(Object)` slot from both Ceylon and Java. Calls with 41 and a captured offset of one return a runtime Integer of 42. Have two closures share a mutable capture in one factory instance and a second factory maintain independent state. Observe the same thrown instance through a caller with no exception translation. Check fixed arity, the return type and the one-argument tuple descriptor.

Start with the pinned native AbstractCallable. Its original constructor, fixed overloads, descriptor and overload-failure behavior are reusable. Its two static spread helpers reach `Util.sequentialCopy`, which uses general sequence copying and ObjectArrayIterable. A documented native projection may omit those two helpers. Preserve the original callable methods and forwarding behavior, including the canonical empty argument used by variadic wrappers. The original descriptor uses **two logical arguments** for an AbstractCallable declaring **one Java parameter**. Apply a verified owner-specific logical arity, keep ordinary owner checks, and prove argument order with distinguishable descriptors. Reject wrong source argument/result types. General spread, tuple construction and binary callable emission remain open.

## M183 · Link and execute the original eager Singleton.map override

Emit the checked generic expression `Singleton(collecting(element))` once on the runtime owner. Supply the checked result descriptor at the call and propagate it into the result owner and cursor. Observe the callback count go from zero to one before `map` returns, with no further calls on traversal. Map 41 to 42 with captured state, and map a null payload to 42 with a callback that records receiving null. Inspect the new Singleton's element descriptor and class identity. For a throwing callback, observe the original exception during the map call with one invocation. Exercise independent Ceylon and Java callers and reject an incompatible callback before publication.

## M184 · Link and execute the original lazy Iterable.map default

Emit the checked original comprehension `{ for (elem in this) collecting(elem) }` on a public Iterable projection. Preserve the checked type parameters Element, Absent and Result, the iterator formal and the map result's Absent argument. Start with a separately compiled source producer that implements the iterator formal and inherits the default. Use a fresh cursor over 41, null, Finished for each traversal. A recording projection yields 42 and a distinct value for null. Observe zero calls at construction and iterator acquisition, one per yielded element and none on repeated exhaustion. A second traversal starts independently. A throwing callback fails on the corresponding pull with the same exception.

Probe the JVM interface and bridge with javac and javap before integrating lowering. Sequence refines the possibly-empty List view with a nonempty Iterable view. Preserve this Ceylon distinction through checked signatures and descriptors while choosing one compatible erased dispatch slot. Keep newly exposed receiver types within their checked refinement behavior. In particular Empty has its own `map => this`. Restrict the public projection to the witnessed receivers if exposing another receiver would silently select the wrong body.

## M185 · Dispatch both maps through one packaged Ceylon call site

Compile one Ceylon function against the common public Iterable view. Pass a Singleton with 41 and a source producer using the default to the same function, with a shared counting projection. The first call increments immediately and its result traverses without further calls. The second defers every increment until a successful data pull. Derive both paths from ordinary virtual dispatch. Disassemble that common call site, the covariant Singleton override/bridge and the default. Inspect the generic result descriptor and which artifact supplies each class. Include the original optional function's empty and present branches, the one-null Singleton and one existing linked scalar control in the same relocated run.

Use a fresh JVM with full verification, explicit classpath and only `java.base`. Run the packaged application without compiler JARs. The earlier independent producer/consumer JARs can still be driven by a Java observer. The Ceylon application itself must exercise the shared runtime calls. Compare the stable output and owner inventory after an isolated rebuild. Reject an absent or substituted runtime and preserve prior outputs. Record the still-open text/List/Character default-argument witness and complete inventory in the [R4 gate audit](../docs/history/r4-gate-audit.md).

## Implementation and review handoff

Start with `VerifiedSequences`, `TupleRuntimeProduct`, `LinkedIterator`, `SourceLibrarySymbols`, `ScalarLowering`, `JavaEmitter`, `LanguageLibraryBuilder` and `LanguageRuntime`. Reuse their checked declaration identities, staged publication, entry verification and private/public carrier distinction. Keep original Ceylon inputs byte-identical and record each native adaptation and omission. Extend the language-slice CLI and builder behavior families. Share builds, JVM launches and immutable fixture products within related tests. Test rejected inputs separately enough to identify their cause.

After M181, inspect the actual descriptor and shared owner contracts before committing to the callable implementation. After M183, verify callback timing, callable descriptor arity and the source of dispatch before adding the Iterable default. Return for a scope decision if a witness requires general metamodel registration, broad collection machinery, a different dependency policy or changes to the public language API. M185 cannot establish whole-runtime closure. Native String/List, binary everyPair, full trusted JVM source/descriptor selection and class/resource reconciliation remain separate work.

For each frozen milestone follow the [development guide](../docs/usage/development-feedback.md), including one timed completion command appropriate to the changed inputs, all mandatory coverage and the existing 630-second limit. Rebuild changed runtime products from isolated checked-in inputs, compare manifests and verify relocated execution. Record actual command, environment, tests, timing and review verdict. The size of the M179 improvement and the cost of each new executable case remain unmeasured at this planning baseline.
