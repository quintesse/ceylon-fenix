# R4 native bindings and mixed compilation

Planning investigation on Fenix `c39a473`, 2026-11-24. The pinned Ceylon revision is
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The first broad mixed build depends
on generated sequence owners, callable entry points and type descriptors that the
M170 ordering JAR omits. An early independent release can still exercise a smaller
closed set with the omitted declarations and their dependencies recorded.
[R4 and R5 contracts](language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)

## What compiled on the M170 baseline

On Windows with Temurin 25.0.4.1+1, the probe verified the SHA-256 of every upstream
input against the tracked inventory, compiled all 64 unchanged metadata sources
into a fresh directory and tried the following independent compilation units. The
classpath for each trial contained that directory, the M170 audit ordering JAR
(`65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b`)
and the current Fenix model JAR. The ordering JAR served only as a diagnostic
control. [Pinned inventory](experiments/language-library-reuse/inventory.json)

| Sources from the snapshot | javac exit | Result |
| --- | ---: | --- |
| 64 metadata definitions alone, empty classpath | 0 | Foundation classes available for the three negative trials and the positive control. |
| `ceylon/language/className_.java` | 0 | Existing mixed native leaf recompiles unchanged. |
| `ceylon/language/Callable.java` | 1 | Four diagnostics, all on `Sequential<?>` in variadic signatures. |
| `org/eclipse/ceylon/compiler/java/language/AbstractCallable.java` alone | 1 | 46 diagnostics including Callable, Sequential, empty_, ReifiedType, TypeDescriptor and Util. |
| `runtime/model/TypeDescriptor.java` and `ReifiedType.java` together under `org/eclipse/ceylon/compiler/java/` | 1 | 118 diagnostics including Tuple, Empty, native arrays, generated language roots, Metamodel, runtime module manager and model-loader interfaces. |

Diagnostic totals include cascades. The full Java probe in the earlier reuse
report used a different input set. These new results isolate the boundary even
after supplying the M170 slice. Reproduce with the [snapshot acquisition
recipe](experiments/language-library-reuse/README.md#reproduction-from-the-fenix-root).
Run the following javac command per row with a fresh output directory. Use
all explicit paths under the snapshot's `language/runtime` for the native
rows and `model/src/org/eclipse/ceylon/compiler/java/metadata/*.java`
(expanded into individual paths) for the foundation. Set `$empty` to a
new empty directory. For the native rows set `$cp` to the three classpath
entries above joined with `[IO.Path]::PathSeparator`. Use `$empty` for metadata.

~~~powershell
javac --release 25 -encoding UTF-8 -proc:none -implicit:none -Xmaxerrs 10000 -sourcepath $empty --module-path $empty -classpath $cp -d $dest @sources
~~~

## Binding Java and selecting implementations

Supply trusted JDK members from the running JDK's exported packages. Record the
declaring owner, source-level overload, JVM descriptor, invocation kind and
argument/result conversions for each checked use. Fenix already uses javac
elements/types for explicit Java utilities and the JDK Class-File API for byte
inspection. The utility policy requires a public final nongeneric class with
unoverloaded static members and narrow carriers. A platform-symbol adapter can
share the underlying readers while retaining that caller-visible policy.
[JavaSymbolReader](../typechecker/src/main/java/org/eclipse/ceylon/fenix/interop/JavaSymbolReader.java)
and [PreparedJavaDependencies](../typechecker/src/main/java/org/eclipse/ceylon/fenix/interop/PreparedJavaDependencies.java)

* In the original `runtime.ceylon`, `Int=Integer` aliases a Java owner. Field
  aliases such as `Long.minValue` resolve to `MIN_VALUE`, and `Math.ulp(1.0)`
  selects a floating overload. In `system.ceylon`, `TimeZone.default` calls
  `getDefault()` and a nested import binds `Charset.defaultCharset()`.
* `StringBuilder.ceylon` constructs a Java instance and passes Ceylon Integer
  to Java int slots for code point indexing. The upstream `Util.toInt(long)`
  checks range. Preserve the checked narrowing when required by the selected
  conversion, supplementary Unicode behavior, checked exception handling and
  Java reference nullability. Compiling an unchecked Java cast would miss a
  behavior observable at the Ceylon call site.
* `NativeMap.ceylon` uses `HashMap<Key,Element>`, `get(Object)`, nullable
  output and `values().iterator()` on a substituted receiver. `NativeDeque`
  uses `Deque<Anything>` through its interface. Use checked receiver models and
  selected declarations for generated invocations. Recheck overloaded members,
  bridge deduplication, missing classes and inaccessible members with negative
  cases. Rank the first executable owner by complete body dependencies.

The 25 source exclusions in the legacy Java build identify replacement files.
The excluded Ceylon declarations still supply the source-facing contract.
Inventory each header and JVM implementation pair, native Java owner or owners,
member descriptor and generated sibling types. Record synthesized helpers,
bridges, default entry points and the two logical generic arguments of
`Callable<Return,Arguments>`, whose native Java interface declares only
`<Return>`. Java generic arity alone cannot reconstruct the Ceylon signature.
[Source selection and input inventory](language-library-reuse-report.md#3-legacy-build-and-independent-bootstrap-route)

## ABI debts on the first mixed cycle

| Crossing | Maintained implementation dependency | Proposed executable proof |
| --- | --- | --- |
| Primitive and boxed instances | Native String and Integer define value boxing, generic transport and descriptors. M170 uses projected Integer/equality and `java.lang.String`. Java `String(Iterable<Character,?>)` reads its String fast path and then tests `Array.ArrayIterable` before pulling Character code points to Finished. `startsWith(List<?>)` delegates the non-String case to `List$impl`. | Make a real String and a non-String list containing a supplementary Character. Exercise construction and prefix match through the fallback. Pass boxed Integer through an independently compiled generic caller and check value equality. Inspect owners in both classpath forms. |
| Sequence, default bodies and generic helpers | `Sequential.ceylon` extends List and Ranged and includes executable defaults. `Singleton.ceylon` satisfies Sequence, captures iterator state in an object, returns null elements before Finished, and implements `map` as `Singleton(collecting(element))`. `emptyOrSingleton` constructs a one-element Tuple or the shared empty object. | Require two independent iterators, stable exhaustion, null distinct from Finished, one-element Tuple and empty branches, and a captured mapper called once by the eager Singleton map. Use a separate JVM consumer and inspect generated/helper bindings against the real native callers. |
| Retained calls and default dispatch | Native `Callable` declares five fixed/array `$call$` entry points, variadic overloads with positional heads and/or a real Sequential tail, and a variadic index. `AbstractCallable` captures result/arguments descriptors, supplies empty tails and delegates prefix/spread packing to `Util.sequentialCopy`. Native `printStackTrace_` includes a callable default factory and a shorter overload. Reflection dispatch indexes overloads using parameter/default metadata. | Establish one compiler/native convention for required, omitted, retained and spread calls. Compare direct, retained and separately compiled consumer calls with observable argument/default order, omitted versus explicitly supplied values, empty and nonempty tails and a failing default. Exercise a wider-than-three-argument call through the array entry. M141–146 supply the direct-call effect oracle. |
| Reified generics | `TypeDescriptor.klass` calls `unwrapTupleType`, whose first comparison references `Tuple.class` even for a requested String descriptor. `Class.is` handles some raw class tests locally. Assignable generic instances can fall through to the base `is` method, which obtains produced types through Metamodel and tests model subtyping. `Class.toProducedType` looks up the class's module and declaration, applies arguments and variance. | Test descriptor construction and equality independently of generic subtype tests. Distinguish Singleton<Integer> from Singleton<String>, exercise declared covariance and a nullable element. Register the defining artifact for the model-dependent case. Trace class loading and class initialization as distinct events. |
| Metadata and serialization connections | Compiler metadata annotations are Java source. Language annotations such as `SharedAnnotation$annotation$`, object/function holders, implicit roots and module/package metadata have separate generated owners. Tuple and Array have serialization members. `PartialImpl` has special Tuple initialization. | Audit referenced binary names and descriptors, annotation values, parameter metadata, generic signatures, inner/bridge classes and actual entry/resource bytes. Resolve used paths in a separate JVM. Include generated bodies for everything claimed as part of a complete artifact. |

The table describes inspected source paths and proposed acceptance. The three
negative javac trials never reached runtime. M141's private declaration-scope
default helpers and M146's terminal sequence carrier preserve useful evaluation
behavior for application-local calls. Shared native callers need concrete owners
and callable/sequence linkage. Match consumed native signatures where that
preserves upstream Java. Other generated layouts remain implementation choices
when the compiler, runtime and metadata reader agree.
[Direct defaults](141-positional-default-arguments.md) and
[variadic execution](146-nonempty-spread-and-variadic-batch-exit.md)

## JDK 25 and artifact ownership

An independent JDK control compiled the original `model/.../cmr/JDKUtils.java`
and copied its six pinned package-list resources. In a fresh Java process
`JDKUtils.jdk` reported `JDK7` and
`getJDKModuleNameForPackage("java.lang.classfile")` returned null.
`Runtime.version().feature()` reported 25. `ModuleFinder.ofSystem()`
located that package in `java.base`. A `ModuleReader` read
`java/lang/StringBuilder.class` and `ClassFile.of().parse(byte[])` showed
two `appendCodePoint(int)` descriptors. `javap -v java.lang.StringBuilder`
confirmed the public StringBuilder result and the synthetic bridge returning
package-private AbstractStringBuilder. Scanning public bytecode names alone
would manufacture an overload ambiguity for a call in unchanged source.

A second operation in that process used the upstream `Util.setter` sequence
(`getDeclaredField`, `setAccessible(true)`, `lookup.unreflectSetter`,
`invokeExact`) on a private final ordinary instance field owned by the
application. The read returned 42. This narrow JDK 25 control had no VM
opening flags. Real Tuple/Array completion, named-module access and graph
identity remain to be exercised using the actual runtime. For array wrappers,
apply the previously verified `javax.annotation.processing.Generated` import
once at the generator template, report the eight output hashes, and keep its
source-retained annotation a build-time dependency.
[Original generator experiment](language-library-reuse-report.md#3-legacy-build-and-independent-bootstrap-route)

Build the metamodel-facing runtime against an immutable catalog of explicitly
supplied artifacts. Record module name/version, class/resource bytes, package
membership, declared dependencies and the corresponding runtime classloader.
Reject conflicting ownership and missing required registrations locally. The
upstream `Metamodel` static initializer calls `resetModuleManager`.
`RuntimeModuleManager.loadModule` requires artifact facts before populating
the Unit and loading package metadata. `RuntimeModelLoader` otherwise includes
JBoss registration waits and ambient classloader fallbacks. Implement the
catalog boundary before shipping the model-bearing runtime. Use JDK system
modules for platform ownership and public Class-File API for binary metadata.
Preserve annotation interpretation and type application where reusable.
Keep compiler models scoped to each invocation and runtime caches scoped to their registered loaders.
[Audited loader seams](language-library-reuse-report.md#concrete-loader-seams)

## Handoff and completion boundaries

1. Derive a complete expected owner/resource ledger from the pinned source
   selection, Java sources, wrapper template and offline generator outputs.
   Carry omissions for the current projections down to the source declaration
   or generated role. Assign provenance, source hash and an emission route to
   each entry, reconcile duplicate owners before javac and distinguish build
   tools, excluded infrastructure and shipped payload. Ordinary application
   library compilation currently reserves `ceylon.language`. Only the trusted
   build may emit those owners.
2. Deliver the checked JDK model and prove one unchanged native JVM Ceylon
   body from semantic input through execution. Expand to the 13 exposed files
   and resolve any cascaded diagnostics. Extend shared source emission,
   companion forwarding, generic conversions, default and variadic helpers
   against real native call sites. A foundation-only artifact can validate
   the input and packaging machinery while the mixed cycle remains open.
3. Generate the mutually dependent bodies first and compile the closed Java
   input set together with standard javac. Implement the catalog before
   generic descriptor tests that consult the model. Isolate javac source,
   processor, module and class paths. Compare clean outputs across relocated
   builds. Reject stale/duplicate classes, missing symbolic edges and
   unresolved reflective entry points. Verify directory and JAR packaging,
   ABI and runtime behavior with separate Java and Fenix consumers. The
   existing scalar program must run with the resulting artifact.
4. Declare a complete independent **source rebuild** only when every target
   class and resource, including metamodel and serialization inputs, is
   accounted for, emitted and packaged. If any source/owner/resource remains
   outside the first mixed cycle, publish the independent slice ledger, its
   runnable witnesses and the owner-by-owner remaining work. Under the present full-R4 objective those gaps stay open in R4. R5 owns
   broader behavioral validation.
5. R5 verifies declaration versus applied metamodels, generic reflective
   calls with defaults, local module/package/resource/service visibility,
   serialization cycles/identity, Tuple/Array completion and process/context
   lifetime. Upstream `ModuleImpl` uses distribution-adjacent resource lookup
   and `ServiceLoader.loadInstalled`. The visibility of explicitly registered
   resources/providers needs a concrete user-facing contract before that
   behavior ships. Keep the Ceylon API and original bodies throughout.
   Completion requires the full behavior and relevant ported JVM tests.

This investigation ran only targeted javac, java and javap controls. It added
no production implementation. The original nine-group mixed dependency cycle
remains open. [Build dependency graph](experiments/language-library-reuse/build-graph.json)
