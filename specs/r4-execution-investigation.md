# R4 execution and ABI investigation

Inspected Fenix `c39a473be843d998e00d465a6668869b2ad251e5` and upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c` on Windows with Temurin
25.0.4.1+1, 2026-11-24. This is planning evidence. The first proposed delivery
is a linked program using two unchanged native JVM Ceylon bodies. The next
delivery is a separately owned iterator protocol with observable payload and
sentinel ownership. Both can run before the complete sequence, Callable or
text runtime is buildable. [Original R4 obligations](language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build) · [R2 library-mode evidence](134-source-libraries-and-reference-bridges.md) · [R3 conversion and ownership evidence](../docs/history/r3-exit-audit.md)

## Current executable boundary

Each case below was passed independently to the staged production checker
and JVM compiler. All checked. Every rejection had origin UNSUPPORTED and
left the fresh output directory absent. Positive products ran in a new
`java --limit-modules java.base` process, exit 0. Columns below refer to
one-line sources. The existing packaged tests remain the authority for
regression coverage.

| Source operation | Observed result |
| --- | --- |
| `for (k->v in Singleton<Integer>(42).indexed) { print(k); print(v); }` | Printed 0 then 42. Generated Program.java contains private `$indexedSingleton$INTEGER`, its cursor, `$integerBox` and a private Finished holder. |
| Construct the same Singleton into `value xs`, then `for (x in xs)` | 1:64, “Traversal requires an exact admitted Iterable source”. |
| Explicit `.iterator()` then `next()`, or direct `.first` | At the Singleton expression, 1:30 or 1:27 respectively. The bounded indexed receiver admission rejected both. |
| `emptyOrSingleton<Integer?>(null).size` and its 42 counterpart | 1:27, “Stream elements require an exact admitted scalar or concrete source reference”. |
| `"A😀B".contains("😀")` / `"abc".startsWith("ab")` | Both 1:27, unsupported Object / List<Anything> scalar type respectively. |
| `"A😀B".contains('😀')`, `"A😀B".startsWith(['A','😀'])`, `String(['A','😀'])` | Located CharLiteral refusals. This is the first encountered failure for those expressions. |
| Mutable Integer count captured by a block lambda passed to `{Integer*}.map<Integer>` over 41 | Creation, iteration and post-iteration reads printed 0, 42, 1. The identical lambda body on a Singleton receiver failed at 1:60. |
| `identityHash(x)==identityHash(x)` for a source class instance | 1:55, unsupported Identifiable scalar type. |
| `infinity>1.0` | Printed true. The generated comparison receives a direct `Double.longBitsToDouble(9218868437227405312L)`. |
| `42.equals(42)` | Printed true. The existing ordering JAR's separately constructed Integer boxes have different observed equality behavior below. |

`ScalarLowering.constructIndexedSingleton`, `addIndexedSingletons` and
`singletonIterator` use verified source nodes, specialize payloads and
implement the selected iterator/indexed members. The logical Singleton value
travels on the private Iterable representation. `ExpressionRegions` and the
existing closure machinery are reusable for evaluation order and shared
capture. Current standalone source-library mode rejects application functions,
closure signatures, producers, boxes and fixed tuple machinery. Its
Java-consumer support covers an entryless checked source batch. The public
application compiler accepts an explicit verified language runtime.
[Lowering](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java) · [Source library compiler](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/SourceLibraryCompiler.java) · [CLI modes](../docs/usage/jvm-execution.md#compile-and-use-a-source-library)

## Original owners and closure edges

| Operation | Verified source and physical obligations |
| --- | --- |
| `Singleton<Integer>` and direct iteration | The original class captures Element, implements Sequence through `[Element+]`, creates a fresh anonymous Iterator on each call and stores an independent Boolean `done`. Its `next()` returns element once, then the canonical finished object forever. Null can be the first element. The entire class also contains List/heterogeneous equality, stringify/hash, slices, callback methods, an indexed Entry, a cyclic stream and assertion paths. An implementation of next/first alone earns credit for those bodies. Sequence supplies Sequential and nonempty Iterable views. Sequential reaches List and Ranged. List reaches Collection, Correspondence and Ranged. |
| `Iterator<out Element>` | The complete declaration has one formal member `Element\|Finished next()`. `see (interface Iterable)` is annotation metadata. The erased method needed by handwritten Java is `next()Ljava/lang/Object;`. Runtime observes one defining-loader sentinel. A source class implementing Iterator directly needs no BaseIterator. For a handwritten class that actually extends it, bind `language/src/ceylon/language/impl/bases.ceylon::BaseIterator` plus its reified constructor as consumed. The same file contains BaseIterable, BaseMap and other declarations with larger dependencies. |
| `emptyOrSingleton<Element>` | The **whole function** returns `[]\|[Element&Object]`. An exists test on the single evaluated argument refines the present arm, which constructs a **Tuple**, and the absent arm returns the actual empty singleton. A one-item Singleton class instance has a different runtime owner. The retained Java Tuple factory takes an element descriptor and Object array, supplies `empty_.get_()` as tail and uses a Sequential result hierarchy. Tuple also implements reification and serialization. Preserve exact tuple/empty semantics when choosing an internal transport. |
| `String` as scalar, Object, Iterable and List | Unboxed text is java.lang.String. The native `String.instance(java.lang.String)` preserves null and boxes present values. Its `contains(java.lang.String,Object)` tests boxed ceylon.language.String and Character. Passing a raw Java string silently takes the false branch. `startsWith(java.lang.String,List<?>)` tests boxed String, otherwise calls the actual List helper. Original List.startsWith uses shorterThan and everyPair with a **binary** callback and null-sensitive equality. List.endsWith additionally calls skip. String's Iterable<Character> constructor uses a String fast path, an Array.ArrayIterable fast path and a general iterator which appends code points to a JDK builder. StringIterator advances by Character.charCount and returns actual Finished. |
| `Character` and `Integer` | Native Character carries int codePoint, has `instance(int)`, `intValue()`, Enumerable/Comparable helper hooks, a class descriptor and code-point range handling. Supplementary characters require a full Unicode code point. M170's runtime provides Integer.instance(J) and longValue()J. Its projected Comparable lacks a Java type parameter. Compiling the original Character against it reports “type does not take parameters”. Physical bindings, generated hierarchy and native bodies must use the same contract. |
| Captured `Callable` and defaults | Whole native Callable declares fixed `$call$` 0–3 plus Object varargs, variadic forms with Sequential and `$getVariadicParameterIndex$()`. The unary erasure is `(Ljava/lang/Object;)Ljava/lang/Object;`. AbstractCallable holds return/arguments descriptors, display string and a short variadic index. Its further paths use Util and empty_. Generic map carries a result descriptor at this native boundary. **Singleton.map eagerly calls once and wraps the result. Iterable.map lazily calls during pulls.** Native String.map forwards through Iterable's helper. String.pad(size) provides a concrete default-argument witness, calling `pad$character(long):int` for space. The explicit two-argument form takes a code point. |
| Descriptors and metadata | TypeDescriptor has actual class/arguments, union/intersection and tuple construction/comparison. Its `toType(RuntimeModuleManager)` connects it to the runtime model. Handing the full upstream class an empty module manager or passing null descriptor operands loses real behavior. A bounded descriptor implementation for a documented slice needs executable operations and class-level dependencies for each consumer, independently reviewed signature/behavior evidence, and an explicit boundary to the future metamodel seam. |

The earlier ANY frontend graph places Iterator, Finished, Singleton,
Sequence, List, Character, String, Callable, Tuple and Empty in a
150-source strongly connected component. emptyOrSingleton is in a component
of one with direct edges to Empty, Object, Tuple and annotations. These are
checked source references including metadata. They do not set a 150-class
minimum for independently emitting a formal iterator protocol. Native Java
source and classfile linkage must be traced separately.
[Prior graph and classification](experiments/language-library-reuse/README.md) · [Pinned ABI source map](language-library-reuse-report.md#4-compilerlibrary-contract-and-fenix-gaps)

### Isolated javac and runtime evidence

Each unchanged native file below was compiled **individually** against
the 25-class M170 ordering JAR. JDK 25, empty source/module search
paths, explicit classpath, disabled processors and implicit source
compilation; all four calls exited 1 with zero classes in their output.

| Source | Diagnostics | Examples affecting design |
| --- | ---: | --- |
| Callable.java | 12 | TypeParameter, TypeParameters, Variance, Sequential. Fixed unary invocation alone still requires the Sequential signatures to compile the complete declaration. |
| Character.java | 39 | Generic Comparable shape; Enumerable and its helper, Comparable helper, TypeDescriptor, runtime utilities, annotations. |
| Tuple.java | 511 | Missing Sequential/Sequence, descriptors, generated helpers and serialization classes. The one-element factory body is a much smaller path than the whole native file. |
| String.java | 780 | Mixed generic/protocol/annotation, list-helper, iterator-base, descriptor and override diagnostics. Full class also references owners used only outside the witness. |

These counts include cascades. They measure the current single-file
compilation boundaries, not the number of missing features. An independent
Java consumer on the same unmodified JAR created two Integer.instance(42L)
values. It printed **42, false, false, true** for left.longValue(),
left.equals(right), ceylon.language.Integer.equals(42L,right), and equality
by reference of two finished_.get_() reads. Future boxed-value equality
needs a direct independent observer. Existing scalar equality and successful
transport each miss this fault line.

## Proposed deliveries and handoffs

1. **Standalone native-JDK leaves and shared application linkage.** Implement trusted selection of the real headers and JVM bodies in identityHash.ceylon and infinity.ceylon, including the local imports, with one checked declaration-to-runtime binding for invocation and value access. Real JDK signatures are System.identityHashCode(Object):int and Double.POSITIVE_INFINITY:double. Widen Java int to Ceylon Integer/long, including sign. Bind only an admitted Identifiable source reference at the public call. The source-level Double.positiveInfinity resolves to the static final field. javac can inline the constant. Verify the resolved field, source map and emitted runtime getter separately from its value. The complete JVM bodies can run on java.base with no collection, metamodel or Callable. Preserve whole upstream files and record excluded JS implementations. A source `Tag` and alias must agree with an independent Java observer's System.identityHashCode on the **same** instance. Check infinity's raw positive-infinity bits, public Java and Ceylon consumers, and absence of duplicate runtime owners. Include wrong argument, missing/wrong descriptor and spoofed artifact cases with located diagnostics or input rejection and no partially published product. Existing embedded scalar callers retain their current behavior. This is the smallest credible native selection + mixed build + link milestone. The private parseFloat JVM helper also calls Double.parseDouble(String); a public parseFloat acceptance would additionally require the original parsing algorithm and its real failure/result contract.
2. **Public Iterator and Finished across a real producer boundary.** Generate the complete original generic Iterator formal, reuse Finished and the real boxed Integer carrier, and build a separate Ceylon application producer with `satisfies Iterator<Integer?>`. In the minimum version the Ceylon producer and its driver compile together **after** the runtime, and an independent Java observer drives the public protocol. For a producer JAR independently consumed by a Ceylon driver, extend library-mode runtime linkage and read the producer's checked public declaration and physical target from explicitly provided local input. Pass the producer and runtime as ordinary distinct artifacts; the driver must compile without the producer implementation in its source batch. This three-artifact version adds a reusable local Ceylon consumer boundary and warrants a larger milestone. Two independent cursors should each return null, a real ceylon.language.Integer with value 42, and the exact same finished_.get_() on successive exhausted reads. Test an immediately exhausted producer, early failure without extra pulls and shared class ownership. The observer verifies the concrete payload class and descriptor `()Ljava/lang/Object;`. Include a wrong/absent runtime and wrong element use. Document the metadata omissions of the independent protocol slice, including any unimplemented reification. Charge BaseIterator only to a real consumer requiring it.
3. **Reified sequence and callable product, followed by text.** After measuring generated protocol and native class closure again, take the complete original emptyOrSingleton body and a standalone Singleton construction/iterator through the same ownership and representation path. Record which Singleton members execute, which types can be recovered through real descriptors, the emitted Tuple/Empty owners, all omitted members and the supporting checked views. Add the original eager Singleton.map and lazy Iterable.map, with a Java and Ceylon caller crossing the actual callable and descriptor boundary. Observe shared mutation across calls, independent closures, null payloads and exact thrown identity/call counts. A source program over 41 checks 0→1 at eager map creation and 0→1 only at traversal for a lazy receiver. Prevent inappropriate admission of a broader callback via an empty Sequential placeholder. When packaging whole retained Callable, its Sequential overloads must resolve to a genuine generated protocol. Implement or explicitly account for the applicable calling forms. Give fixed binary calls a real consumer (everyPair) before promising a List text path.
4. **Complete native text and R4 witness.** Close the measured Character, generic interfaces/helpers, String, List and tuple/sequence owners against the same generated library. Execute boxed String/String equality and Character membership; nonmatching Object must be false; use empty text, a supplementary code point and a non-String Character list whose prefix matches/mismatches; construct String from a list and compare; test `"x".pad(3)` and explicit supplementary fill. Exercise both the original List default and the fast text branch, checked descriptors for two distinct applied types, and default selection. Combine Singleton, exhaustion, both branches of emptyOrSingleton, mapped results and prior scalar applications with the **supplied runtime** in a separate JVM. Audit generated sources, class owners/flags/descriptors, symbolic edges, resources, notices, runtime closure and actual execution. Extend the original R4 obligations to the entire target inventory, including the other JVM-native semantic inputs and modern explicit-local seams. A witness or a closed subset cannot by itself close the full build.

Relative cost increases from two scalar JDK members, through cross-product
generic ownership, to collection/descriptor/helper closure. The text
product has three dependency directions at once (native Java, generated
protocols and language bodies). Shape review at the end of delivery 2
should decide how far deliveries 3–4 can close intact. If implementing a
real descriptor requires the runtime-module seam earlier, move that seam
forward. If generic Ceylon consumer metadata would dominate delivery 2,
retain the separate runtime and Java observer and schedule independent
Ceylon producer JAR consumption as its own explicit delivery. Do not
represent those two acceptance levels as equivalent.

## Reproduction

Staged compiler JAR SHA-256 was
`a6e1658c844210e2c70a5c06d50aeca502e8aced4b63cd13dd78a989a53fb57e`;
M170 ordering.jar was
`65c74388db5127f6d760bda8e766ae4809f756b31f493bfd3044f23f4baf2a7b`.
The scratch directory in this run was
`build/r4-execution-investigation-3a903ea3`. It contains the input cases,
driver, generated positive products, logs and four native sources. The
checker/compile driver ran this for each one-line source, using a fresh
output path per case:

~~~java
var units = List.of(new SourceUnit(name + ".ceylon", "", source));
var checked = CeylonTypechecker.check(units);
var result = CeylonJvmCompiler.compile(units,
        new JvmCompileOptions(new EntryPoint("", "run"), target));
~~~

For example, to reproduce the direct/indirect Singleton boundary using
the public CLI from the project root:

~~~powershell
$probe = New-Item -ItemType Directory ("build/r4-exec-" + [guid]::NewGuid())
$indexed = 'shared void run() { for (k->v in Singleton<Integer>(42).indexed) { print(k); print(v); } }'
$direct = 'shared void run() { value xs=Singleton<Integer>(42); for (x in xs) { print(x); } }'
Set-Content -Encoding utf8NoBOM "$probe/indexed.ceylon" $indexed
Set-Content -Encoding utf8NoBOM "$probe/iterate.ceylon" $direct
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$probe/iterate.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/idx" "$probe/indexed.ceylon"
java --limit-modules java.base -cp "$probe/idx/classes" org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/direct" "$probe/iterate.ceylon"
~~~

The CLI replay also ran. Typechecking returned 0, indexed compilation
returned 0 and its separate process printed 0 then 42 and returned 0.
Direct iteration returned 1 at line 1, column 64 with no output target.

For the raw Java boundary, explicitly acquire the four listed unchanged
files from the pinned source revision, then run the following for each
in a new working directory. The only read of the legacy checkout in this
probe supplied the named sources for inspection/copy. Compiler and javac
used the staged Fenix libraries, copied inputs and installed JDK.

~~~powershell
$empty = New-Item -ItemType Directory "$probe/empty"
foreach ($unit in 'Callable','Character','Tuple','String') {
    $classes = New-Item -ItemType Directory "$probe/classes-$unit"
    javac --release 25 -encoding UTF-8 -proc:none -implicit:none -sourcepath $empty --module-path $empty -classpath build/m170/audit/ordering.jar -d $classes -XDrawDiagnostics -Xmaxerrs 10000 "$probe/$unit.java"
}
javap -p -s -classpath build/m170/audit/ordering.jar ceylon.language.Comparable ceylon.language.finished_
javap -s --module java.base java.lang.System
javap -s -constants --module java.base java.lang.Double
~~~

A public `JavacTask` analyzing an empty source with `--release 25` and
empty class/source paths also resolved both JDK elements in module
java.base. The symbols reported `identityHashCode(java.lang.Object) int`
and `POSITIVE_INFINITY double = Infinity`. These probes used staged
artifacts and scratch outputs only. No production build, full Gradle
suite or source-rebuild validation ran for this planning investigation.
