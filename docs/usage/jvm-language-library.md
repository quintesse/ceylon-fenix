# Build the standalone JVM language-library slice

With JDK 25 selected and Gradle dependencies provisioned, run from the project root.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder build/ceylon-language-slice.jar
~~~

The builder reads its pinned sources from the staged compiler JARs and uses
JDK 25 javac with empty class, source and module paths and annotation processing
disabled. It publishes the JAR after compiling the pinned native sources. Choose a
fresh output path. An existing destination is preserved. In Java code the same
build is available as `org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder.build(Path)`.

The M24 builder produces the pinned native `ceylon.language.className_`
implementation and checked public owners for Finished, ordering,
selected numeric interfaces, and the original `runtime` and `system`
objects. The two objects expose canonical Java accessors
`ceylon.language.runtime_.get_()` and `ceylon.language.system_.get_()`.
The original stored properties initialize once per defining loader.
The clocks, default environment settings and JVM version are read by
their original checked getters. The archive records its source digests
in `META-INF/ceylon-fenix/library-sources.tsv` and the entry checksums
in `META-INF/ceylon-fenix/library-entries.tsv`.

## Historical M23 runtime profiles

The following examples describe the implementation at commit `6fa6c4d6`. M24 retires the flags, their larger runtime archives and the registered launcher. The [M24 inventory and witness record](../history/r4-gate-audit.md#2026-12-02-bootstrap-m24-baseline-dependency-and-witness-inventory) tracks their Ceylon behaviors.

Java code can use `ceylon.language.Finished` and get the sole sentinel in
its defining loader via `ceylon.language.finished_.get_()`. The sentinel's
`getString()` executes the checked original string getter.
`ceylon.language.className_.className(Object)` is the unchanged upstream
Java implementation of the checked `shared native String className(Anything obj)`
header. The JAR includes its runtime annotations, license notices and
`META-INF/ceylon-fenix/library-sources.tsv` with the upstream revision and
input SHA-256 digests.

Save this Java consumer as `Consumer.java`.

~~~java
import ceylon.language.Finished;
import ceylon.language.className_;
import ceylon.language.finished_;

public class Consumer {
    public static void main(String[] args) {
        Finished sentinel = finished_.get_();
        System.out.println(sentinel.getString());
        System.out.println(className_.className(sentinel));
        System.out.println(className_.className(null));
    }
}
~~~

Compile and run with the slice JAR as the only dependency.

~~~powershell
javac --release 25 -proc:none -cp build/ceylon-language-slice.jar -d build/library-consumer Consumer.java
java --limit-modules java.base -cp 'build/library-consumer;build/ceylon-language-slice.jar' Consumer
~~~

The three lines are `finished`, `ceylon.language.finished_`, and
`ceylon.language.null_`. The Java process needs only `java.base`.

## Build the boxed Integer slice for Java

The expanded slice adds `ceylon.language.Integer.instance(long)` and
`longValue()` to the owner of the selected static Integer operations. Pass
`--boxed-integer` to the staged builder or call
`LanguageLibraryBuilder.buildWithBoxedInteger(Path)` from Java.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-integer build/ceylon-language-boxed.jar
~~~

With `build/ceylon-language-boxed.jar` as your Java dependency, the following
call returns `ceylon.language.Integer` through the upstream native method.

~~~java
var boxed = ceylon.language.Integer.instance(java.lang.Long.MIN_VALUE);
System.out.println(boxed.longValue());
System.out.println(ceylon.language.className_.className(boxed));
~~~

The slice also carries the three throwable classes and the compiler-owned
`NumericValue` interface used by the static Integer methods. Its source
record lists the pinned Fenix numeric resources by project-relative path.

## Build the boxed Comparison slice for Java

Pass `--boxed-comparison` to extend the boxed Integer slice with the original
Comparison unit. The Java builder API is `buildWithBoxedComparison(Path)`.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-comparison build/ceylon-language-comparison.jar
~~~

On a classpath containing that JAR, a separate Java program can use
`ceylon.language.Comparison value = ceylon.language.smaller_.get_();`.
`value.getString()` returns `smaller`, and `value.getReversed()` returns
the instance from `ceylon.language.larger_.get_()`. Calling
`ceylon.language.equal_.get_().getReversed()` returns the same equal
instance. Each case is unique within its defining loader.

The JAR needs only `java.base` at runtime. Its source record includes
the original Comparison digest. The `library-entries.tsv` record covers
the rest of the JAR, and `library-omissions.tsv` gives the projection
boundary. The same JAR can supply Comparison to a compiled application.
[Spec 149](../../specs/149-standalone-comparison-runtime.md)

## Build the boxed ordering slice for Java

Pass `--boxed-ordering` or call
`LanguageLibraryBuilder.buildWithBoxedOrdering(Path)` to add the
checked original Comparable interface to the boxed Comparison slice.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-ordering build/ceylon-language-ordering.jar
~~~

A Java class can implement `ceylon.language.Comparable` by defining
`Comparison compare(Object)`. Its `largerThan`, `smallerThan`,
`notSmallerThan` and `notLargerThan` defaults each call that virtual
method once and test the returned canonical case. Java callers need
only the product and `java.base`.
[Spec 157](../../specs/157-standalone-comparable-runtime.md)

The ordering JAR also exposes `ceylon.language.smallest_.smallest(x, y)`
and `ceylon.language.largest_.largest(x, y)`. The original bodies check
`x.equals(x)` first. When it succeeds, the methods call the right
operand's virtual ordering method. A tie returns the original left
instance. The source, entry and omission records describe this
projection. [Spec 158](../../specs/158-standalone-ordering-extrema.md)

## Build and link the JVM leaves

`--jvm-leaves` or `LanguageLibraryBuilder.buildWithJvmLeaves(Path)` adds the
original JVM implementations of `identityHash` and `infinity` to the ordering
slice. The compiler and the generated application each take the runtime JAR
as an explicit local input.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --jvm-leaves build/ceylon-language-leaves.jar
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/leaves-app --entry run --language-runtime build/ceylon-language-leaves.jar cli/src/test/resources/programs/language-slice/jvm-leaves.ceylon
java --limit-modules java.base -cp 'build/leaves-app/classes;build/ceylon-language-leaves.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The example prints `true` on two lines. Java can independently call
`ceylon.language.identityHash_.identityHash(Object)` and
`ceylon.language.infinity_.get_()`. The JVM leaves product provides
`jvm-leaf-bindings.tsv` and `jvm-leaf-source-map.tsv` under
`META-INF/ceylon-fenix/`. [Spec 171](../../specs/171-trusted-jvm-leaves.md)

### Build the JVM leaves from a pinned source export

Pass a local Ceylon source export of revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, with its root immediately above
`language/`. The builder verifies the seven descriptors, 223 declaration
units and 27 native Java counterparts, checks the Ceylon declarations with
JDK 25 signatures, and emits `identityHash` and `infinity` from the checked
JVM branches. It uses the staged compiler's mixed-build inputs for the
supporting owners. From the Fenix root, run the following commands with a
fresh output directory.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$export = 'C:/path/to/pinned-ceylon-export'
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --selected-jvm-leaves $export build/selected-leaves
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/selected-leaves-app --entry run --language-runtime build/selected-leaves/leaves.jar cli/src/test/resources/programs/language-slice/jvm-leaves.ceylon
java --limit-modules java.base -cp 'build/selected-leaves-app/classes;build/selected-leaves/leaves.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

Java callers can use `LanguageLibraryBuilder.buildSelectedJvmLeaves(Path sourceExport, Path outputDirectory)`.
The builder publishes `leaves.jar` and `selection.tsv` together after
verification and compilation. Missing or modified pinned inputs are
reported by upstream path. An existing destination is preserved.

`selection.tsv` is UTF-8 with LF line endings. Each bracketed section
starts with a tab-separated column header. Fields escape backslash, tab,
carriage return and line feed as `\\`, `\t`, `\r` and `\n`.
`[build]` records the revision, JAR digest and supporting JAR records.
`[sources]` lists verified paths, digests, source kinds and counterpart
links. `[branches]` lists declaration selections and emission outcomes.
A `header_line` of zero indicates no link. The two emitted rows give JVM
owners, members and descriptors. Omission reasons describe this
selection-driven route. The JAR's source and binding records account for
its supporting owners. `[platform_uses]` records the checked Java
expressions and identifies the two uses that drive emission.
[M223 contract](../../specs/r4-selected-jvm-leaves.md)

### Build the JVM Contextual runtime from a pinned source export

Use the same pinned export to build the selected JVM `Contextual` class,
its nonstatic `Using` member and the checked `Usable` and `Obtainable`
interfaces. The product also contains the selected JVM leaves and the
existing fixed-unary callable runtime support.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$export = 'C:/path/to/pinned-ceylon-export'
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --selected-contextual $export build/selected-contextual
$runtime = 'build/selected-contextual/contextual.jar'
New-Item -ItemType Directory -Force build/contextual-observer-empty, build/contextual-observer | Out-Null
javac --release 25 -proc:none -implicit:none -sourcepath build/contextual-observer-empty --module-path build/contextual-observer-empty -classpath $runtime -d build/contextual-observer cli/src/test/resources/programs/language-slice/ContextualObserver.java
java -Xverify:all --limit-modules java.base -cp "build/contextual-observer;$runtime" ContextualObserver $runtime
~~~

`LanguageLibraryBuilder.buildSelectedContextual(Path sourceExport, Path outputDirectory)`
provides the same operation to Java callers. The builder publishes
`contextual.jar` and `selection.tsv` together in the fresh directory.
The report records the Contextual and resource protocol contributions and
all seven checked ThreadLocal call sites. The JAR contains their generated
line mappings in `META-INF/ceylon-fenix/contextual-source-map.tsv`.

Java consumers construct `Contextual<Element>` with an element
`TypeDescriptor` for `Integer`, `Integer|Null` or the fixed nullary
`Integer()` callable. Instantiate `context.new Using(value)` and use
the `Obtainable` slots to manage acquisition and cleanup. A normal release
receives null. A release during unwinding receives the original failure.
Factories use `AbstractCallable` with `Empty` arguments and a descriptor
returning a supported subtype of the element. The stored callable in a
context of `Integer()` keeps its identity. A factory for that context has
a distinct result descriptor. Unsupported descriptors and callable
shapes raise `IllegalArgumentException` at the Java linkage boundary.
Ordinary Ceylon source using this Contextual API remains outside the
application compiler's lowering scope.
[M224 contract](../../specs/r4-selected-contextual.md)

### Build the selected String.containsEvery runtime

Use the same pinned source export. The builder compiles the native String
bridges against the checked Category interface and generated
`Category$impl`. The companion traverses the operand's runtime iterator
and dispatches each membership test back to the native String receiver.
The product carries the selected Contextual and leaf contributions.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$export = 'C:/path/to/pinned-ceylon-export'
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --selected-string-contains-every $export build/selected-string
$runtime = 'build/selected-string/string.jar'
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/selected-string-app --entry run --language-runtime $runtime cli/src/test/resources/programs/language-slice/category-contains-every.ceylon
java -Xverify:all --limit-modules java.base -cp "build/selected-string-app/classes;$runtime" org.eclipse.ceylon.fenix.generated.Program
~~~

The example prints `true`, `false`, `true`, `false` for `containsEvery`
and `true`, `false`, `false` for `containsAny`. Ordinary Ceylon
applications can call either checked inherited method with an exact
String receiver and String operand. The operand is traversed as its
original Character iterable. Separately compiled Java callers can also
supply a runtime `Iterable` of Character boxes or boxed String substrings.

`LanguageLibraryBuilder.buildSelectedStringContainsEvery(Path sourceExport, Path outputDirectory)`
publishes the same `string.jar` and `selection.tsv`. The report includes
the checked branches and a `[category_bindings]` table that matches the
JAR's `META-INF/ceylon-fenix/category-bindings.tsv` entry. The ordinary
`--language-runtime` reader verifies the fingerprints of all entries.
The same product exposes native `Array<Element>` to separately compiled JVM
callers for the `Integer|Null` element descriptor in either member order.
Its iterable constructor accepts a producer, a sized List or another Array.
An Array held through the public `List` interface returns a live `getRest()`
view, so indexed changes remain visible in existing views and their cursors.
Native `Array.sequence()` returns canonical Empty or a sequence backed by
an independent copy of the reference storage. A nonempty result is an
`ArraySequence`. Use the published `Sequence` slots for first, size,
indexed reads and iteration. Its `getRest()` yields an inclusive view,
and taking the rest of a singleton returns canonical Empty. Root and tail
descriptors preserve the original element argument. Null is a valid element
for the supported descriptor and iterator exhaustion is canonical Finished.

The `[nullable_array_bindings]` and `[array_sequence_bindings]` tables record
the native ranges, the checked declaration bodies, and the published JVM
slots. The same selected product exposes the checked `Iterable.sequence()`
default through `Iterable.$sequence$default(elementType, receiver)` to
JVM callers. Supply a finite source producer checked as
`Iterable<Integer?,Null>` that inherits this default, and pass its
`Integer|Null` element descriptor in either constituent order. The Java
receiver signature fixes Absent to Null, while the explicit descriptor
preserves element nullability that the erased Integer box cannot express.
The caller selects the inherited body using this static binding. Array's
virtual snapshot and ordinary Ceylon sequence dispatch continue through
their existing entry points.

The binding eagerly visits the producer once. It returns canonical Empty
or materializes an ArraySequence over the Array populated by that visit.
The result uses the published Sequential slots. The
`[iterable_sequence_bindings]` table records the source range and the JVM
signature.
[M225 contract](../../specs/r4-selected-string-contains-every.md) ·
[M226 contract](../../specs/r4-selected-string-contains-any.md) ·
[M227 contract](../../specs/r4-selected-nullable-array.md) ·
[M228 contract](../../specs/r4-selected-array-sequence.md) ·
[M229 contract](../../specs/r4-selected-iterable-sequence.md)

### Collect with a nullable Integer result

A source library compiled against the selected product can use the inherited
`Iterable.collect<Integer?>` on self in a supplied class directly implementing
`Iterable<Integer?,Null>` or `Iterable<Integer,Null>`. Both `collect` and
`map` must be inherited from Iterable on that receiver. For example, a producer
can declare this method:

~~~ceylon
shared Integer?[] collectOffset(Integer offset) {
    return collect<Integer?>(function (Integer? item) {
        if (exists number = item) { return number + offset; }
        return null;
    });
}
~~~

The selected source-library Callable ABI carries unary Integer and Integer?
inputs and returns independently. The generated caller invokes
`Iterable.$collect$default` with the nullable result descriptor, the producer
and the original Callable. The default passes the descriptor and Callable to
virtual `map`, then passes that descriptor and the mapped stream to the
selected sequence body. The call traverses eagerly and yields canonical
Empty or an ArraySequence backed by nullable boxed Integer storage. The
`[iterable_collect_bindings]` table records the source body and JVM signature.
[M230 contract](../../specs/r4-selected-iterable-collect.md)

### Slice a selected ArraySequence through Sequence

A separately compiled source library can call `measure`, `spanFrom` or
`spanTo` on a `Sequence<Integer?>` parameter in the true arm of its
`ArraySequence<Anything>` type test. The test must read that same parameter.
The caller can supply its own alternate branch for other Sequence owners.

~~~ceylon
shared Integer?[] suffix(Sequence<Integer?> source, Integer from) {
    if (is ArraySequence<Anything> actualSource = source) {
        return source.spanFrom(from);
    }
    return source;
}
~~~

The selected refinement delegates successful copies to the native Array.
It retains the nullable element descriptor and returns canonical Empty for the
checked empty cases. The full `spanFrom` and `spanTo` branches return the
receiver. A successful `measure` makes an independent copy, including when
the requested measure covers the whole receiver. The
`[array_sequence_slice_bindings]` table identifies the virtual slots and native
dependencies.
[M231 contract](../../specs/r4-selected-array-sequence-slices.md)

### Span a selected Sequence or view

The selected span runtime admits `span(from, end)` on a guarded
`Sequence<Integer?>` ArraySequence parameter and on its proved views.
Within the guard, `source.reversed` is a nonempty view. A positive
`nonempty view = source.sublist(from, end)` or `nonempty view = source.rest`
condition proves its result in the true arm. These proofs also support
nested sublists and reversals.

~~~ceylon
shared Integer?[] reversedSpan(Sequence<Integer?> source, Integer from, Integer end) {
    if (is ArraySequence<Anything> actualSource = source) {
        if (nonempty tail = source.rest) {
            return tail.reversed.span(from, end);
        }
        return [];
    }
    return source;
}
~~~

A successful ArraySequence span copies the native backing Array in either
direction. Subsequence and Reverse translate the endpoints before dispatching
to the original outer Sequence. The selected bodies preserve canonical Empty,
nullable element descriptors and JVM Integer arithmetic even when translated
endpoints cross or wrap. The `[sequence_view_span_bindings]` table records
the checked defaults, refinements and JVM dispatch.
[M232 contract](../../specs/r4-selected-sequence-view-spans.md)

### Read the selected JVM operating system

Use the selected JAR on the JVM classpath. The Java entry
`ceylon.language.operatingSystem_.get_()` retrieves the canonical object.
The six getters return raw Java strings. They read the current JVM
properties on demand, and `getNewline()` calls `System.lineSeparator()`.

~~~java
var platform = ceylon.language.operatingSystem_.get_();
System.out.println(platform.getString());
~~~

`getName()` applies the Ceylon name classification to `os.name`.
`getVersion()` returns `Unknown` when `os.version` is absent. The file and
path separator getters require their respective property to exist and
accept an empty string. The selected process property body is usable as
`ceylon.language.process_.$propertyValue$(key)`. It returns Java null for
an empty key or missing property. The `[operating_system_bindings]` table
records the checked getters, process body and JDK targets.
[M233 contract](../../specs/r4-selected-operating-system.md)

## Compile independent Iterator libraries

The language archive supplies the original generic Iterator and canonical
emptyIterator and Finished values. Compile each source library against the
same explicit runtime JAR.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/public-iteration'
$runtime = 'build/iteration/relocated/iterator.jar'
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out build/iteration/producer.jar "$fixture/book/Tape.ceylon" "$fixture/ribbon/Ribbon.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out build/iteration/consumer.jar "$fixture/readtext/LineReader.ceylon"
$classpath = "$runtime;build/iteration/producer.jar;build/iteration/consumer.jar"
javac --release 25 -proc:none -cp $classpath -d build/iteration/observer "$fixture/ObserveTextIteration.java"
java --limit-modules java.base -Xverify:all -cp "$classpath;build/iteration/observer" ObserveTextIteration $runtime build/iteration/producer.jar build/iteration/consumer.jar
~~~

The observer prints `nullable String, Unicode identity and canonical cursor
owners across separate artifacts`. It checks that Java and Ceylon producers
use the same interface, and exercises null, empty strings, Unicode text,
exhaustion and original exception identity. A narrower Ceylon `String`
override has both its typed result and a Java bridge for `Iterator.next()`.
The original boxed Integer producer remains an open linkage case.
[Spec 172](../../specs/172-linked-iterator.md)

### Read public Iterable values

The same archive supplies the checked `Category.contains` and
`Iterable.iterator` formals and the original `Iterable.empty`,
`Iterable.first` and `Iterable.last` bodies. A separately compiled
`--library` source can call these slots and transport the cursor without
copying its values. Both null and a first payload remain ordinary data.
On exhaustion, the original `first` body uses the producer's checked
`Null` or `Nothing` absence and enforces the nonempty contract.

An authored concrete `Iterable` can inherit the original membership
default or supply its own actual `contains`. Callers can also use a
separately compiled `Category` with its ordinary checked implementation.
The original `containsAny` and `containsEvery` defaults use that
implementation virtually and stop at the decisive element.
See the independent source libraries and Java observers
for matching examples.
[Public Iterable fixtures](../../cli/src/test/resources/programs/language-slice/public-iterable)

### Receive native Callable values from Java

The archive also supplies the original native `ceylon.language.Callable`
interface with its full fixed and variadic JVM signatures. The checked
nominal interfaces needed by its `Sequential` argument are in the same
archive. The contract receipt retains the original Ceylon parents and
the Java classfile projection.

An independent Ceylon `--library` consumer can receive an externally
supplied fixed unary callback with admitted reference input and result
types. The abbreviated and explicit type spellings use the same
authenticated `Callable.$call$(Object)` slot. Null and reference identity
cross directly. A compiler-authored, fixed unary reference closure can capture
parameters and instance state in an expression body. Reference results
keep their identity and Boolean results use the native runtime cases.
[Native Callable and source consumer fixture](../../cli/src/test/resources/programs/language-slice/public-callable)

The archive publishes the original `Iterable.map`, `contains`, `any`
and `every` implementations. `map` creates a lazy view with a fresh
cursor per acquisition and invokes the supplied callable only after
receiving a data element. The native Boolean owners and the checked
`ParseException` subclass also support stock Java calls to
`Boolean.parse`. The current public projection uses the checked
fixed unary reference carrier. Canonical Empty and Singleton default
refinements and additional calling forms remain open.
[Public map, closure and native Boolean fixtures](../../cli/src/test/resources/programs/language-slice/public-map)

A separately compiled source library can read an authenticated
`List<String?>` using bracket indexing, `get`, `getFromLast`, `last`,
`defines` and `size`. `Sequence.lastIndex` also uses the original
nonempty default. These operations dispatch through the actual reader
and preserve its nulls, object identity, and thrown failures. The
published `Correspondence` bridge uses Java Long for the Integer key
and retains the primitive long carrier at checked scalar boundaries.
[Independent positional consumer and stock Java observers](../../cli/src/test/resources/programs/language-slice/public-positions)

The standalone archive supplies the checked BaseIterator parent and its
original Java AbstractIterator and AbstractArrayIterator subclasses.
A Java implementation can override the native element read and pass its
cursor to a separately compiled Ceylon Iterator consumer. Null remains
data and the archive's canonical Finished remains exhaustion. The
bounded descriptor API supports closed nominal types and unions.
[Independent native cursor observer](../../cli/src/test/resources/programs/language-slice/native-base-iterators)

## Read the JVM runtime and system objects

`--runtime-objects` or `LanguageLibraryBuilder.buildWithRuntimeObjects(Path)`
extends the Iterator JAR with the original JVM `runtime` and `system` objects.
Pass it to the compiler and keep it on the application classpath. The
generated Java owners are `ceylon.language.runtime_` and
`ceylon.language.system_`. Each exposes `get_()` and instance property
getters such as `getEpsilon()` and `getTimezoneOffset()`.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/runtime-objects'
$runtime = 'build/environment/relocated/environment.jar'
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --runtime-objects $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out build/environment/app --entry run "$fixture/environment.ceylon"
New-Item -ItemType Directory -Force build/environment/empty | Out-Null
javac --release 25 -proc:none -implicit:none -sourcepath build/environment/empty --module-path build/environment/empty -cp $runtime -d build/environment/observer "$fixture/RuntimeObjectsObserver.java"
java --limit-modules java.base -cp "$runtime;build/environment/app/classes;build/environment/observer" RuntimeObjectsObserver
~~~

The Ceylon application prints `linked` after the Java observer checks the
original numeric values, clocks, timezone, locale, charset and renderings.
The runtime JAR contains the source-to-member records
`runtime-object-bindings.tsv` and `runtime-platform-bindings.tsv`, plus
`runtime-object-source-map.tsv`, under `META-INF/ceylon-fenix/`. The same JAR
can link the existing JVM-leaf and Iterator examples.
[M173 scope](../../specs/r4-runtime-system-proposal.md)

## Use the linked Boolean cases and iterator helpers

`--nominal-descriptors` or `LanguageLibraryBuilder.buildWithNominalDescriptors(Path)`
extends the runtime-object JAR with the original JVM Boolean cases, both Boolean
parse paths, and the native `AbstractIterator` and `AbstractArrayIterator`
helpers. The Ceylon executable lowering accepts direct positional calls to
`Boolean.parse(String)` and `parseBoolean(String?)` against this runtime.
Java callers receive the canonical Ceylon Boolean case objects.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/nominal-descriptors'
$runtime = 'build/nominal/relocated/nominal.jar'
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --nominal-descriptors $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out build/nominal/app --entry run "$fixture/boolean.ceylon"
java --limit-modules java.base -cp "$runtime;build/nominal/app/classes" org.eclipse.ceylon.fenix.generated.Program
New-Item -ItemType Directory -Force build/nominal/empty | Out-Null
javac --release 25 -proc:none -implicit:none -sourcepath build/nominal/empty --module-path build/nominal/empty -cp $runtime -d build/nominal/observer "$fixture/NominalRuntimeObserver.java"
java --limit-modules java.base -cp "$runtime;build/nominal/observer" NominalRuntimeObserver $runtime
~~~

The application prints `invalid` and `null`. The independent Java observer
prints `nominal` after verifying canonical cases, Java serialization, the
original null assertion, the iterator helpers and the descriptor ABI.
`TypeDescriptor.klass(Class<?>, TypeDescriptor...)` checks arity and snapshots
closed arguments in order. Its owner identity includes the defining class
loader. Descriptor subtyping, metamodel conversion and nonnominal descriptor
shapes remain outside this runtime. The JAR's source, entry and omission
records include `META-INF/ceylon-fenix/nominal-bindings.tsv`.
[M174 scope](../../specs/r4-nominal-descriptors-proposal.md)

## Link Character through an iterator

`--character` or `LanguageLibraryBuilder.buildWithCharacter(Path)` builds the
original native Character with the checked Comparable, Ordinal and Enumerable
protocols. Direct Character transfers use a JVM `int` code point. An optional
Character or an `Iterator<Character?>` element uses the runtime's Character box.
The iterator returns Java null for absent data and the shared Finished object
for exhaustion.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/character'
$work = 'build/character'
$runtime = "$work/relocated/character.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --character $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out "$work/dispatch" --entry run "$fixture/dispatch.ceylon"
java --limit-modules java.base -cp "$runtime;$work/dispatch/classes" org.eclipse.ceylon.fenix.generated.Program
New-Item -ItemType Directory -Force "$work/empty" | Out-Null
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/CharacterObserver.java"
java --limit-modules java.base -cp "$classpath;$work/observer" CharacterObserver $runtime "$work/producer.jar" "$work/consumer.jar"
~~~

The application prints `128512`, `16515334144`, `true`, `-1` and three
further `true` lines. The second value is the square of the Character hash
using Ceylon's Integer width.
It uses the three shared generic protocols and calls an inherited Comparable
default on a Ceylon source class. The Java observer prints
`128512 null finished finished` after verifying independent boxes, supplementary
Unicode text, exhaustion, generic dispatch, Enumerable defaults and overflow.
The runtime includes `META-INF/ceylon-fenix/character-bindings.tsv` and its
source, entry and omission records. String and full collection owners remain
outside this slice. [M175 scope](../../specs/r4-character-proposal.md)

## Link the shared empty sequence and native Callable

`--empty-sequence` or `LanguageLibraryBuilder.buildWithEmptySequence(Path)`
adds a shared `empty` and `emptyIterator` to the Character slice. A checked
`Empty`, `Sequential<Nothing>` or `List<Nothing>` can use the supported
size, indexed read, rest and iterator members. `Empty` is sealed to the
canonical case, and the iterator returns the canonical Finished on each pull.
The Java projection uses `Void` as the `Nothing` type argument.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/empty-sequence'
$work = 'build/empty-sequence'
$runtime = "$work/relocated/empty.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --empty-sequence $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon"
New-Item -ItemType Directory -Force "$work/empty" | Out-Null
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/EmptySequenceObserver.java"
java -Xverify:all --limit-modules java.base -cp "$classpath;$work/observer" EmptySequenceObserver $runtime "$work/producer.jar" "$work/consumer.jar"
javap -v -classpath $runtime ceylon.language.Callable
~~~

The observer prints `0 null same finished finished callable`. It checks
that the two independently compiled Ceylon JARs use the runtime's public
owners, then resolves and invokes Callable on an independently compiled Java
implementation. `javap` reports each JVM descriptor and generic signature.
`META-INF/ceylon-fenix/empty-sequence-bindings.tsv` lists the projected slots.
Full collections, nonempty Tuple, Callable capture and the String/List
boundary remain separate milestones. [M176 scope](../../specs/r4-empty-sequence-proposal.md)

The standalone application exercises the same sequence and iterator owners
without the producer and consumer JARs. It stores `empty.rest` as a public
`List<Nothing>`. It prints `0` twice, `true` and two
`ceylon.language.finished_` lines.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out "$work/application" --entry run "$fixture/application.ceylon"
java -Xverify:all --limit-modules java.base -cp "$runtime;$work/application/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

## Link the public one-element Tuple

`--one-element-tuple` or `LanguageLibraryBuilder.buildWithOneElementTuple(Path)`
adds `Sequence` and the one-item native Tuple projection to the shared Empty
and Callable slice. Source libraries can publish `[Integer]` literals as
public Tuple values. Applications use the explicit
`Tuple<Integer,Integer,Empty>(item, tail)` constructor for public values and
keep their existing private tuple literal operations. The constructor takes
the canonical Empty tail. A public `Sequence<Integer>` view can read size,
first and an integer index, or open an `Iterator<Integer>`. The exact Tuple
exposes its canonical rest. Java can also construct a one-item Character
Tuple, which exercises the native Character's reified descriptor.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/one-element-tuple'
$work = 'build/one-element-tuple'
$runtime = "$work/relocated/tuple.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --one-element-tuple $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon"
New-Item -ItemType Directory -Force "$work/empty" | Out-Null
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/TupleObserver.java"
java -Xverify:all --limit-modules java.base -cp "$classpath;$work/observer" TupleObserver $runtime "$work/producer.jar" "$work/consumer.jar"
javap -p -s -c -classpath $classpath producer.Producer consumer.Consumer ceylon.language.Tuple 'ceylon.language.Tuple$TupleIterator'
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out "$work/mixed" --entry run "$fixture/mixed.ceylon"
java -Xverify:all --limit-modules java.base -cp "$runtime;$work/mixed/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The observer prints `one same null empty finished Integer Character` after
checking reference identity, both cursor descriptors and defining JARs. The
runtime's `META-INF/ceylon-fenix/tuple-bindings.tsv` lists the projection and
selected native methods. `emptyOrSingleton` and general tuple shapes remain
open. [M177 scope](../../specs/r4-one-element-tuple-proposal.md#m177--construct-and-traverse-a-public-one-element-tuple)

## Link the original emptyOrSingleton

`--empty-or-singleton` or `LanguageLibraryBuilder.buildWithEmptyOrSingleton(Path)`
adds the checked original function to the one-element Tuple slice. Use
`emptyOrSingleton<Integer?>(item)` with a nullable Integer. The checked
result is `[]|[Integer]`. A public `Sequential<Integer>` view accepts both
arms and supports size, indexed reads, rest and cursor opening. The JVM
uses `Sequential<?>` at public boundaries for both concrete runtime owners.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/one-element-tuple'
$work = 'build/empty-or-singleton'
$runtime = "$work/relocated/optional.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --empty-or-singleton $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon" "$fixture/producer/OptionalProducer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon" "$fixture/consumer/OptionalConsumer.ceylon"
New-Item -ItemType Directory -Force "$work/empty" | Out-Null
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/TupleObserver.java" "$fixture/EmptyOrSingletonObserver.java"
java -Xverify:all --limit-modules java.base -cp "$classpath;$work/observer" EmptyOrSingletonObserver $runtime "$work/producer.jar" "$work/consumer.jar"
javap -v -p -classpath $classpath ceylon.language.emptyOrSingleton_ producer.OptionalProducer consumer.OptionalConsumer
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out "$work/mixed" --entry runBoth "$fixture/mixed.ceylon" "$fixture/optional-application.ceylon"
java -Xverify:all --limit-modules java.base -cp "$runtime;$work/mixed/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The observer prints `one same null empty finished Integer Character` and
`1 same empty finished 0 empty finished evaluations=2`. The two Ceylon
libraries and the application disassemble to calls to the runtime function.
`META-INF/ceylon-fenix/empty-or-singleton-bindings.tsv` records its logical
and JVM signatures. [M178 scope](../../specs/r4-one-element-tuple-proposal.md#m178--execute-the-original-emptyorsingleton-function-across-artifacts)

## Construct and traverse the original Singleton

`--singleton` or `LanguageLibraryBuilder.buildWithSingleton(Path)` adds
the original source-defined `Singleton<Integer>` to the previous slice.
The public owner retains the checked generic `Element` parameter and
implements `Sequence<Element>`. Its admitted constructor requires an
Integer box and the closed nominal Integer descriptor. A Ceylon producer
receives a primitive Integer and boxes it at construction. A Java caller
can pass an existing box and observe the same reference at `first`, index
zero and the cursor's first pull.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/singleton'
$work = 'build/singleton'
New-Item -ItemType Directory -Force "$work/relocated","$work/empty" | Out-Null
$runtime = "$work/relocated/singleton.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --singleton $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon"
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/SingletonObserver.java"
java -Xverify:all --limit-modules java.base -cp "$classpath;$work/observer" SingletonObserver $runtime "$work/producer.jar" "$work/consumer.jar"
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out "$work/mixed" --entry run "$fixture/mixed.ceylon"
java -Xverify:all --limit-modules java.base -cp "$runtime;$work/mixed/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The observer checks size one, null bounds, the canonical Empty rest, two
independent cursors and stable exhaustion by the canonical Finished. The
mixed executable also uses the private Singleton `indexed` and Tuple
paths. The public projection covers `first`, `size`, `rest`,
`getFromFirst`, the inherited `List.get` and `iterator`. The product
records the source selections and omitted refinements in
`META-INF/ceylon-fenix/singleton-bindings.tsv` and
`META-INF/ceylon-fenix/library-omissions.tsv`.
A typed helper in a standalone application uses one representation for
each Singleton parameter and result. A helper call that mixes the
public and private indexed paths receives a located diagnostic.
[M180 scope](../../specs/r4-singleton-map-nightly-proposal.md#m180--construct-and-traverse-the-original-singleton-of-integer)

## Construct and traverse a Singleton of optional Integer

`--optional-singleton` or `LanguageLibraryBuilder.buildWithOptionalSingleton(Path)`
adds the checked `Singleton<Integer?>` application. A singleton created
with either null or a boxed Integer has size one and retains `Integer|Null`
in its descriptor and in every cursor. A null element is returned once
before canonical Finished. The original `emptyOrSingleton<Integer?>(null)`
still returns the canonical Empty of size zero.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/optional-singleton'
$work = 'build/optional-singleton'
New-Item -ItemType Directory -Force "$work/relocated","$work/empty" | Out-Null
$runtime = "$work/relocated/optional-singleton.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --optional-singleton $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon"
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/OptionalSingletonObserver.java"
java -Xverify:all --limit-modules java.base -cp "$classpath;$work/observer" OptionalSingletonObserver $runtime "$work/producer.jar" "$work/consumer.jar"
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out "$work/mixed" --entry run "$fixture/run.ceylon"
java -Xverify:all --limit-modules java.base -cp "$runtime;$work/mixed/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The runtime uses the checked `Null` owner and has an order-independent
`TypeDescriptor.union` restricted to the nominal Integer and Null
alternatives. Use `getMembers()` to read the alternatives. Ordinary
nominal descriptors retain owner and arity checks. Widening a
`Singleton<Integer>` or its cursor to an optional public view retains
the descriptor supplied when the object was created. The two logical
applications share Java signatures where both use the Integer reference.
The separately compiled libraries record their checked logical types in
`META-INF/ceylon-fenix/declarations.tsv`.
[M181 scope](../../specs/r4-singleton-map-nightly-proposal.md#m181--retain-optional-element-identity-through-singleton-and-its-cursor)

## Export and invoke a captured fixed-unary Callable

Build the slice with `--fixed-unary-callable` or
`LanguageLibraryBuilder.buildWithFixedUnaryCallable(Path)`. Source libraries
can pass and return checked `Integer(Integer)` values through the native
`ceylon.language.Callable<ceylon.language.Integer>` interface. Closures in
classes and objects extend the pinned native `AbstractCallable` projection.
They dispatch through `$call$(Object)`, retain the Integer return and
`Tuple<Integer,Integer,Empty>` argument descriptors, and report a variadic
parameter index of `-1`. Closures from the same lexical binding share a mutable
Integer cell, and each factory invocation creates its own cell.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/fixed-unary-callable'
$work = 'build/fixed-unary-callable'
New-Item -ItemType Directory -Force "$work/relocated","$work/empty" | Out-Null
$runtime = "$work/relocated/callable.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --fixed-unary-callable $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon"
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/CallableObserver.java"
java -Xverify:all --limit-modules java.base -cp "$classpath;$work/observer" CallableObserver $runtime "$work/producer.jar" "$work/consumer.jar"
~~~

The observer exercises independent artifacts, both immutable and mutable
captures, exception identity and variadic forwarding to canonical Empty.
The source-library witness covers fixed unary Integer input and output.
General spread, other tuple argument shapes and binary callable emission
remain open. Standalone application compilation continues to use its private
callable ABI. [M182 scope](../../specs/r4-singleton-map-nightly-proposal.md#m182--export-a-captured-fixed-unary-native-callable)

## Execute the eager Singleton.map override

Build the slice with `--singleton-map` or
`LanguageLibraryBuilder.buildWithSingletonMap(Path)`. A checked
`Singleton<Integer>` or `Singleton<Integer?>` can call `map` to produce
`Singleton<Integer>`. The caller passes the checked Result descriptor.
The runtime invokes the callback before returning and keeps that result
box in the new Singleton and its cursors.

Source libraries can also pass and return fixed `Integer(Integer?)`
callbacks. Such a callback takes the optional Integer box or JVM null
and advertises a `Tuple<Integer?,Integer?,Empty>` argument descriptor.
Standalone applications wrap their private callable at the call site
for native dispatch. The combined example below verifies this override
alongside the lazy default using the runtime that supplies both.
[M183 scope](../../specs/r4-singleton-map-nightly-proposal.md#m183--link-and-execute-the-original-eager-singletonmap-override)

## Execute the lazy Iterable.map default

Build with `--iterable-map` or `LanguageLibraryBuilder.buildWithIterableMap(Path)`.
The JVM projection provides the checked iterator formal and the map
default. A Ceylon source library can implement `Iterable<Integer?,Null>` or
`Iterable<Integer,Null>` to compose its own iterator with that default.
A mapped view acquires a fresh upstream cursor when iterated, applies the
callback to each element as it is pulled, and preserves the canonical
Finished sentinel. The mapped result and cursor retain the Result descriptor.
In this slice the lazy result uses `Absent=Null`. Singleton implements the
same JVM interface with its eager refinement. Empty and Tuple keep their
existing JVM interfaces.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/singleton-map'
$work = 'build/iterable-map'
New-Item -ItemType Directory -Force "$work/relocated","$work/empty" | Out-Null
$runtime = "$work/relocated/iterable-map.jar"
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --iterable-map $runtime
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/producer.jar" "$fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $fixture --language-runtime $runtime --out "$work/consumer.jar" "$fixture/consumer/Consumer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --language-runtime $runtime --out "$work/app" --entry run "$fixture/run.ceylon"
jar --create --file "$work/relocated/app.jar" -C "$work/app/classes" .
java -Xverify:all --limit-modules java.base -cp "$runtime;$work/relocated/app.jar" org.eclipse.ceylon.fenix.generated.Program
$classpath = "$runtime;$work/producer.jar;$work/consumer.jar"
javac --release 25 -proc:none -implicit:none -sourcepath "$work/empty" --module-path "$work/empty" -cp $classpath -d "$work/observer" "$fixture/SingletonMapObserver.java"
java -Xverify:all --limit-modules java.base -cp "$classpath;$work/relocated/app.jar;$work/observer" SingletonMapObserver $runtime "$work/producer.jar" "$work/consumer.jar" "$work/relocated/app.jar"
~~~

The packaged Ceylon application passes the same callback to one
`Iterable.map` site with both receiver types. The Singleton increments
the counter during map. The source producer increments it on its first
data pull. The standalone producer's iterator formal returns a linked
runtime Iterator. The standalone slice supports direct iterator calls and
map in the checked common helper. The program runs with only the application and runtime
JARs on the classpath. In a separate launch, the observer checks descriptor and class
origin information from that site and the two independent libraries.
[M184 scope](../../specs/r4-singleton-map-nightly-proposal.md#m184--link-and-execute-the-original-lazy-iterablemap-default) ·
[M185 scope](../../specs/r4-singleton-map-nightly-proposal.md#m185--dispatch-both-maps-through-one-packaged-ceylon-call-site)

## Link the slice to a Ceylon application

Build the minimal, boxed Integer, boxed Comparison, boxed ordering, JVM leaves, Iterator, runtime objects, nominal descriptors, Character, empty sequence, one-element Tuple, emptyOrSingleton, Singleton, optional Singleton, fixed-unary Callable, eager Singleton.map, or lazy Iterable.map
slice as above and pass its local path to `compile.java` once with
`--language-runtime`. At runtime, include that same slice and the
compiled application in the Java classpath.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/linked-app --entry run --language-runtime build/ceylon-language-slice.jar cli/src/test/resources/programs/language-slice/run.ceylon
java --limit-modules java.base -cp 'build/linked-app/classes;build/ceylon-language-slice.jar' org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/linked-app.jar -C build/linked-app/classes .
java --limit-modules java.base -cp 'build/linked-app.jar;build/ceylon-language-slice.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The example prints `ceylon.language.finished_`, `ceylon.language.null_` and
`finished` first. It also exercises null data and repeated exhaustion with
the same sentinel. Applications compiled in this mode use the sentinel from
the slice's defining class loader. Omitting the option keeps the embedded
sentinel for ordinary application compilation.

All slice variants support positional `className` calls on checked Null
values and on the original Finished sentinel, including values narrowed to
`Finished` after pulling from an iterator. The boxed slices also support
checked non-null Integer arguments.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/boxed-app --entry run --language-runtime build/ceylon-language-boxed.jar cli/src/test/resources/programs/language-slice/boxed.ceylon
java --limit-modules java.base -cp 'build/boxed-app/classes;build/ceylon-language-boxed.jar' org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/boxed-app.jar -C build/boxed-app/classes .
java --limit-modules java.base -cp 'build/boxed-app.jar;build/ceylon-language-boxed.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The boxed example prints `ceylon.language.Integer` for a literal and a
computed Integer, and prints the computed argument's marker once. Integer
arithmetic still uses JVM `long`. The compiler uses the runtime's Integer
for selected primitive methods and stages the remaining numeric helpers
when the application uses them. The example also exercises Float, Byte,
null stream elements and repeated exhaustion with the shared sentinel.

The [nonempty sequence-to-tuple example](jvm-execution.md#nonempty-sequence-to-tuple-conversion)
also runs with the boxed slice on the classpath. Its Tuple implementation is
generated in the application. The slice supplies the shared Finished sentinel.

Calling `className` on Integer with the original slice, calling it without
an explicit runtime JAR, or passing an unsupported argument type produces a
located source diagnostic and exit 1. Invalid or conflicting runtime inputs
exit 2. Failed compilation publishes no application output.

The compiler checks the supplied JAR against the complete reviewed inventory
for each slice. JAR entry order, timestamps and compression can vary. A
different JDK build is accepted if its javac emits the same pinned class
bytes. Use a single local JAR without a manifest or multi-release entries
and pass it separately from ordinary `--java-dependency` roots.

The equivalent API is the `JvmCompileOptions` constructor with entry point,
output directory, ordinary Java inputs and the runtime JAR path. Existing
constructors use the embedded-sentinel mode.
[Original linkage scope](../../specs/jvm-language-library-first-batch.md#m41--consume-the-library-through-the-public-compiler) ·
[Boxed Integer scope](../../specs/jvm-language-library-next-batch.md#m43--link-and-use-the-boxed-owner-from-ceylon)

## Share Comparison across applications

Compile the existing Comparison program against the boxed Comparison JAR
and keep that JAR on the Java classpath when running the program.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/linked-comparison --entry run --language-runtime build/ceylon-language-comparison.jar cli/src/test/resources/programs/comparison/run.ceylon
java --limit-modules java.base -cp 'build/linked-comparison/classes;build/ceylon-language-comparison.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The original singleton references, reversals, numeric comparisons and
switch arms use the JAR's case instances. Apps that delegate to the
same runtime-defining loader share those instances. A separate
runtime-defining loader has its own instances. The earlier runtime
products and embedded applications keep their private Comparison owners.
[Spec 150](../../specs/150-linked-comparison-runtime.md)

With the boxed Comparison or boxed ordering JAR, `className(smaller.reversed)` prints
`ceylon.language.larger_`. The call uses the same runtime-owned reference
as comparison, reversal and switch dispatch. This form accepts the original
non-null Comparison base and case types.

Use both Comparison source files for the packaged witness. Its linked entry
runs the portable comparisons and shows the case class names.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/comparison-witness --entry linkedRun --language-runtime build/ceylon-language-comparison.jar cli/src/test/resources/programs/comparison/run.ceylon cli/src/test/resources/programs/comparison/linked-batch-exit.ceylon
java --limit-modules java.base -cp 'build/comparison-witness/classes;build/ceylon-language-comparison.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The portable program also runs with embedded Comparison, the minimal
slice and the boxed Integer slice. The linked entry accepts the boxed
Comparison and boxed ordering JARs. For the ordering JAR, substitute
its path in both commands.
[Spec 151 and the conversion table](../../specs/151-linked-comparison-classname-and-batch-exit.md)

## Share Comparable across applications

With the boxed ordering JAR, an admitted source class satisfying
exact original `Comparable<Rank>` implements the JAR's actual
`ceylon.language.Comparable`. Its checked refinements use the
external erased signatures and the same canonical Comparison cases.
The runtime supplies inherited defaults. Application class
directories and JARs carry their source implementations.

The boxed ordering JAR uses the same Comparison and `className`
ownership as the boxed Comparison slice. The three earlier products
retain their existing Comparable behavior.
[Spec 159](../../specs/159-linked-comparable-runtime.md)

## Run the asserted ranking application

With the verified ordering JAR, original `smallest` and `largest` calls
on an admitted exact source Comparable self type use the runtime
methods. The source arguments keep their identities. Earlier runtime
products and embedded applications use the existing application
lowering.

~~~powershell
New-Item -ItemType Directory -Force build/asserted-ranking
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-ordering build/asserted-ranking/ordering.jar
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/asserted-ranking/app --entry run --language-runtime build/asserted-ranking/ordering.jar cli/src/test/resources/programs/ordering/asserted-ranking.ceylon
$entry = 'org.eclipse.ceylon.fenix.generated.Program'
java --limit-modules java.base -cp 'build/asserted-ranking/app/classes;build/asserted-ranking/ordering.jar' $entry
jar --create --file build/asserted-ranking/plain.jar -C build/asserted-ranking/app/classes .
java --limit-modules java.base -cp 'build/asserted-ranking/plain.jar;build/asserted-ranking/ordering.jar' $entry
@'
Manifest-Version: 1.0
Main-Class: org.eclipse.ceylon.fenix.generated.Program
Class-Path: ordering.jar

'@ | Set-Content -Encoding ascii build/asserted-ranking/manifest.mf
jar --create --file build/asserted-ranking/executable.jar --manifest build/asserted-ranking/manifest.mf -C build/asserted-ranking/app/classes .
java --limit-modules java.base -jar build/asserted-ranking/executable.jar
~~~

Each run prints named winners, retains the left rank on ties and
reports cleanup before each invalid-input marker. The program also
shows that a nonreflexive rank bypasses comparison and a failing
first call argument skips the second argument. The compiler's
AssertionError catch warning remains visible.
[Spec 160](../../specs/160-linked-extrema-and-asserted-ranking.md)

## Execute linked native String construction and padding

Build the bounded String runtime from the staged compiler and link the
Ceylon witness to that explicit local JAR. Use new output paths.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
$compilerClasspath = 'cli/build/parser/lib/*'
java -cp $compilerClasspath org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --string build/ceylon.language-string.jar
java -cp $compilerClasspath cli/compile.java --language-runtime build/ceylon.language-string.jar --out build/string-witness --entry run cli/src/test/resources/programs/language-slice/string/run.ceylon
java --limit-modules java.base -Xverify:all -cp 'build/string-witness/classes;build/ceylon.language-string.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The Ceylon fixture constructs from String, canonical Empty and
Singleton<Character>. It reads the supplementary code point in `"A😀"`,
checks omitted and supplied padding, and traces evaluation order. The
runtime boxes String at public native operations. Application scalars
continue to use java.lang.String.

The original String prefix and membership operations and general
Character iterable transport remain open. The bounded constructor
selects only the three checked inputs above.
[M186 contract](../../specs/r4-text-list-witness-proposal.md#m186--linked-string-construction-code-point-reads-and-padding)


## Execute original everyPair with linked binary predicates

Use the String successor runtime to compile the independent predicate
producer and everyPair consumer. Choose new JAR paths.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
$compilerClasspath = 'cli/build/parser/lib/*'
$fixture = 'cli/src/test/resources/programs/language-slice/every-pair'
java -cp $compilerClasspath org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --every-pair build/ceylon.language-every-pair.jar
java -cp $compilerClasspath cli/compile.java --library --source-root $fixture --language-runtime build/ceylon.language-every-pair.jar --out build/pair-producer.jar "$fixture/producer/Producer.ceylon"
java -cp $compilerClasspath cli/compile.java --library --source-root $fixture --language-runtime build/ceylon.language-every-pair.jar --out build/pair-consumer.jar "$fixture/consumer/Consumer.ceylon"
javac -encoding UTF-8 --release 25 -proc:none -implicit:none -cp 'build/ceylon.language-every-pair.jar;build/pair-producer.jar;build/pair-consumer.jar' -d build/pair-observer "$fixture/EveryPairObserver.java"
java --limit-modules java.base -Xverify:all -cp 'build/ceylon.language-every-pair.jar;build/pair-producer.jar;build/pair-consumer.jar;build/pair-observer' EveryPairObserver build/ceylon.language-every-pair.jar build/pair-producer.jar build/pair-consumer.jar
~~~

The observer uses the checked Character and Character? positions and the
List-compatible Character/Anything predicate. It traces cursor acquisition
and pulls, verifies null as data, and checks the original result when
either iterator exhausts or the predicate returns false.
[M187 contract](../../specs/r4-text-list-witness-proposal.md#m187--fixed-binary-callable-through-original-everypair)


## Run the packaged map and native List prefix witness

Choose new output paths for the bounded runtime and the packaged
application. Its two source files share the original M185 map call site
and exercise native text, List fallback and padding.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
$compilerClasspath = 'cli/build/parser/lib/*'
$fixture = 'cli/src/test/resources/programs/language-slice/singleton-map'
java -cp $compilerClasspath org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --list-prefix build/ceylon.language-list-prefix.jar
java -cp $compilerClasspath cli/compile.java --language-runtime build/ceylon.language-list-prefix.jar --out build/combined-witness --entry combined "$fixture/run.ceylon" "$fixture/combined.ceylon"
jar --create --file build/combined-witness.jar -C build/combined-witness/classes .
java --limit-modules java.base -Xverify:all -cp 'build/ceylon.language-list-prefix.jar;build/combined-witness.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

The expected output is in
[combined.out](../../cli/src/test/resources/programs/language-slice/singleton-map/combined.out).
The app uses String, Empty and Singleton<Character> in the native
`String.startsWith(List<Anything>)` argument. The separate observer
checks native box owners, null-sensitive List prefix equality, size and
pull order, and the shared eager and lazy map call site.
[M188 scope](../../specs/r4-text-list-witness-proposal.md#m188--original-list-prefix-dispatch-in-the-packaged-witness)

## Build the descriptor-bearing language library

Build the same bounded executable library with the seven original
`ceylon.language` module and package descriptors:

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
$compilerClasspath = 'cli/build/parser/lib/*'
java -cp $compilerClasspath org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --module-descriptors build/ceylon.language-descriptors.jar
~~~

Use the resulting JAR as `--language-runtime` and on the Java classpath for
the packaged witness above. Its JVM class entries are the same as the
list-prefix product. The builder validates the pinned source bytes and
descriptor consistency before publishing. The compiler validates the
entire explicitly supplied artifact, including the descriptor record.

Read `META-INF/ceylon-fenix/language-descriptors.properties` as UTF-8 with
`java.util.Properties.load(Reader)`. Format `1` uses these keys.

| Keys | Meaning |
| --- | --- |
| `module.name`, `module.version`, `module.namespace`, `module.group` | Declared module coordinates |
| `import.name`, `import.declaredVersion`, `import.systemModule` | Declared JVM dependency and the installed JDK module URI |
| `package.count`, `package.<i>.name`, `package.<i>.shared` | Package count, names and visibility |
| `<owner>.annotation.<name>.count`, `<owner>.annotation.<name>.<i>` | Present annotation and its string arguments in declared order. Owners are `module`, `import` and `package.<i>` |

Indices begin at zero. Marker annotations such as `shared` have zero
arguments. Documentation is represented by the `doc` annotation and retains
its line breaks after decoding. The `native` import annotation has the
argument `jvm`. The declared version is `7`, and the resolved module URI
is `jrt:/java.base`. The existing entries and provenance records include
the metadata resource and the seven original source digests, respectively.
[M189 scope](../../specs/r4-language-descriptors-proposal.md#m189--build-and-verify-the-original-descriptors)

## Launch with explicit language runtime registration

Compile the combined witness above with the descriptor-bearing JAR as
`--language-runtime`. Applications compiled without extra Java dependency
inputs receive `org.eclipse.ceylon.fenix.generated.RegisteredProgram` in
their classes directory. Package it with the other application classes.
Pass either the local language JAR or its exact expanded class directory
as the registered launcher's single argument. The application JAR alone
supplies the JVM classpath.

~~~powershell
java --limit-modules java.base -Xverify:all -cp build/combined-witness.jar org.eclipse.ceylon.fenix.generated.RegisteredProgram build/ceylon.language-descriptors.jar
java --limit-modules java.base -Xverify:all -cp build/combined-witness.jar org.eclipse.ceylon.fenix.generated.RegisteredProgram build/expanded-language-runtime
~~~

Expand the runtime into an empty directory with the original entry names
and every payload, including the index and descriptors. The compiler
embeds the verified index length and SHA-256 from the JAR used for
compilation. At launch, both forms require that same index and all
recorded payloads. Expanded entries use exact names and require
regular files and unlinked directories. The language loader defines
classes from the verified in-memory snapshot, with the JDK platform
loader as its parent. The application has its own defining loader.
A refusal exits with status 2 and a diagnostic on standard error.
The existing `Program` main class supports ordinary classpath launch.

Keep the explicit local directory tree stable until registration
finishes. The launcher rejects existing links and junctions and
authenticates the bytes it captures. The verified snapshot isolates
execution from later disk changes. Concurrent replacement of
filesystem path components is outside the registration contract.

Java callers of the generated launcher can call `RegisteredProgram.register(Path)`
to obtain a registration. It provides the declared module name, version and
package visibility, along with `owns(Class<?>)` to test actual defining
ownership. `resource(String)` accepts an exact, case-sensitive entry name
such as `META-INF/licenses/language-LICENSE`, with no leading slash.
It returns an optional stream over the verified bytes. An absent path produces
an empty result. Each fresh registration gets a distinct runtime loader.
Rechecking the original path leaves its snapshot active even when the
disk input fails verification. Compile-time `--language-runtime` uses
the verified JAR.
[M238.1 contract](../../specs/r4-explicit-runtime-registration.md)

The current `--module-descriptors` build also carries the original
compiler-model classes needed for registration. Each successful
registered launch builds its own semantic language module, six
packages, seven original descriptor units and the JVM import.
The declared `java.base "7"` import connects to the installed
`java.base` module. The verified runtime's boxed String class maps
to its declared package through the internal graph. Another loader's
String is a different class. Earlier descriptor and Float products
retain their respective registration profiles.
[M238.2 contract](../../specs/r4-explicit-runtime-model-graph.md)

The current descriptor product also resolves the actual runtime
descriptors for Character and Singleton<Character> to applied types
in that registration. Singleton's argument refers to the same
Character type that the registration resolves directly. This
internal lookup uses the two checked class headers and preserves
their original source-unit and package identities. General
metamodel lookup and other descriptor conversions remain open.
[M238.3 contract](../../specs/r4-registered-nominal-type-model.md)

The current descriptor build initializes that same graph from seven compiled
descriptor holders. Each holder's binary annotations and omitted defaults
are read from the verified snapshot. The module and its six packages map
back to their own loader-local holder classes. Earlier exact descriptor
artifacts remain usable with newly compiled launchers.
[M238.4 contract](../../specs/r4-binary-runtime-descriptors.md)

## Build the runtime-owned Float slice

Build the boxed Float variant after staging the compiler. Pass it as the
explicit runtime for the existing scalar and stream witness.

~~~powershell
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-float build/ceylon.language-boxed-float.jar
java -cp "cli/build/parser/lib/*" cli/compile.java --out build/boxed-float-witness --entry run --language-runtime build/ceylon.language-boxed-float.jar cli/src/test/resources/programs/language-slice/boxed.ceylon
java --limit-modules java.base -Xverify:all -cp "build/boxed-float-witness/classes;build/ceylon.language-boxed-float.jar" org.eclipse.ceylon.fenix.generated.Program
java --limit-modules java.base -Xverify:all -cp build/boxed-float-witness/classes org.eclipse.ceylon.fenix.generated.RegisteredProgram build/ceylon.language-boxed-float.jar
~~~

This verified JAR contains the descriptor-bearing product and owns the
single `ceylon.language.Float` class, its primitive helpers and its
boxed Java entry points. `Float.instance(double)` and `doubleValue()`
preserve the binary64 value. `$getType$()` returns the nominal descriptor
for the runtime's Float class. Float and Integer boxes compare as equal
and share hashes for numerically equal values with the Integer strictly
inside (-2^53, 2^53). Signed zeros compare equally, NaN compares unequal
even with itself, and infinities compare equally to the same sign.

The scalar witness retains its original output and supplies its Byte
helper in the application. General boxed numeric protocols and
collection transport are outside this slice.
[Approved M191 scope](../../specs/r4-boxed-float-proposal.md#m191--verify-one-runtime-owned-float)

## Link Float through the original Singleton

Build the Float aggregate runtime after staging the compiler.
Compile each source library separately against that explicit runtime.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/float-singleton'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-aggregates build/ceylon.language-float-aggregates.jar
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/float-producer.jar --language-runtime build/ceylon.language-float-aggregates.jar "$fixture/producer/Producer.ceylon" "$fixture/producer/Values.ceylon"
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/float-consumer.jar --language-runtime build/ceylon.language-float-aggregates.jar "$fixture/consumer/Consumer.ceylon"
~~~

The producer accepts a binary64 primitive and puts one runtime Float
box in the original `Singleton<Float>`. The singleton's first element
and the first iterator pull share that box. Their nominal descriptors
carry Float. Repeated exhaustion yields canonical Finished. The
consumer exposes the underlying `Iterator<Float>` and checks Finished
before recovering the Float as a scalar. The runtime constructor
requires a matching nominal descriptor and runtime box.

The transport covers the exact Singleton constructor, `first`,
`iterator()` and `next()`. Java callers use the same
`Singleton<ceylon.language.Float>` and `Iterator<ceylon.language.Float>`
generic signatures. The Java return descriptor of `next()` is
`Object` for the `Float|Finished` result.

Both consumers can pass the box through `Number<Float>` and
`Exponentiable<Float,Float>`. The source-library signatures use the
runtime Float class inside both generic applications. Scalar parameters
still use `double`. A call such as `item.power(factor)` boxes the scalar
factor, dispatches through the erased interface slot, and recovers a
scalar when the caller expects a scalar result. A direct protocol result
retains the box returned by the native method, including the original
receiver for a nonzero pure fraction. The source producer's `asNumber`
boxes its scalar once. The existing `--float-singleton` runtime remains
available for the collection boundary.
[M192 transport scope](../../specs/r4-boxed-float-proposal.md#m192--transport-float-through-the-original-singleton) ·
[M199 protocol contract](../../specs/r4-boxed-float-protocols.md)

## Traverse Float values through a source Iterable

The Float producer command above also compiles `Values` and its
private cursor. The producer exports `Iterable<Float,Null>` and
returns a fresh source `Iterator<Float>` each time. The separately
compiled consumer can store that iterator, access the raw
`Float|Finished` result, and unbox a Float after checking Finished.

The source classes implement the existing Java `Iterable<Float,Null>`
and `Iterator<Float>` interfaces with runtime Float type arguments.
The runtime supplies the Float box, nominal payload descriptor and
Finished singleton. The source Iterable and cursor come from the
producer's JAR. The M200 traversal uses the same runtime ABI and collection ledger as
M199. That ledger describes runtime-supplied Float collection transport,
which covers Singleton. The compiler emits this Iterable and cursor
into the source-library JAR. This boundary requires exact Float elements
with Null absence and leaves Float map, Array and List outside its scope.
[M200 source traversal contract](../../specs/r4-source-float-iterable.md)

## Sum and multiply Float streams

With `--float-aggregates`, the runtime Float class publishes both checked
Ceylon bodies. Direct calls to `Float.sum(items)` or `Float.product(items)`
accept the implicit Empty, an explicit `Singleton<Float>` or the exact
source `Iterable<Float,Null>`. The original loops acquire one iterator,
consume each payload in encounter order and stop at Finished. A failed
pull propagates to the caller. Native Array and List fast paths, extrema
and Float text conversion remain separate.
[M201 aggregate contract](../../specs/r4-linked-float-aggregates.md)

## Link a source-library implementation of Invertible

Stage the compiler, build the additive slice and compile the checked
source witness against that explicit runtime.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/additive-protocols'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --additive-protocols build/ceylon.language-additive.jar
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/additive-witness.jar --language-runtime build/ceylon.language-additive.jar "$fixture/witness/Step.ceylon"
javac --release 25 -proc:none -implicit:none -cp "build/ceylon.language-additive.jar;build/additive-witness.jar" -d build/additive-observer "$fixture/AdditiveObserver.java"
java --limit-modules java.base -Xverify:all -cp "build/ceylon.language-additive.jar;build/additive-witness.jar;build/additive-observer" AdditiveObserver
~~~

The runtime owns `Summable<Other>`, `Invertible<Other>` and the
companion for the original `minus` default. The source library
supplies addition and negation for its exact self type. Subtraction
can call the default through an `Invertible<Step>` view or use the
`-` operator on concrete operands. The observer checks the exact
results and prints the evaluation order. Application-private numeric
protocols and native scalar operations continue to use their
existing representations.
[Approved M193 scope](../../specs/r4-linked-numeric-witness-proposal.md#m193-publish-summable-and-invertible)

## Link a source-library implementation of Binary

Build the Binary variant and compile the example against that explicit
runtime. Compile and run the Java observer with the emitted library.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/binary-protocol'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --binary-protocol build/ceylon.language-binary.jar
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/binary-witness.jar --language-runtime build/ceylon.language-binary.jar "$fixture/witness/Bit.ceylon"
javac --release 25 -proc:none -implicit:none -cp "build/ceylon.language-binary.jar;build/binary-witness.jar" -d build/binary-observer "$fixture/BinaryObserver.java"
java --limit-modules java.base -Xverify:all -cp "build/ceylon.language-binary.jar;build/binary-witness.jar;build/binary-observer" BinaryObserver
~~~

The Ceylon class supplies the formal slots for its exact self type.
The runtime supplies inherited `clear(index)` and the provider
for `set(index)`. The omitted form calls `set$bit(long)` before
the two-argument slot. An explicit Boolean or inherited `clear`
passes its Boolean directly to that slot. The Java observer
checks provider dispatch and receiver and argument evaluation order.
[Approved M194 scope](../../specs/r4-linked-numeric-witness-proposal.md#m194-publish-binary-and-its-default-argument)

## Link the native Byte runtime

The `--boxed-byte` variant owns the complete original JVM Byte
class. Compile the scalar witness against its explicit local JAR.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-byte build/ceylon.language-byte.jar
java -cp "cli/build/parser/lib/*" cli/compile.java --out build/byte-witness --entry run --language-runtime build/ceylon.language-byte.jar "$fixture/boxed.ceylon"
java --limit-modules java.base -Xverify:all -cp "build/byte-witness/classes;build/ceylon.language-byte.jar" org.eclipse.ceylon.fenix.generated.Program
java --limit-modules java.base -Xverify:all -cp build/byte-witness/classes org.eclipse.ceylon.fenix.generated.RegisteredProgram build/ceylon.language-byte.jar
~~~

Concrete Byte expressions call the original primitive helpers.
An application-private protocol adapter boxes its payload and
Byte arguments at the boundary, invokes the verified runtime
interface and recovers its scalar result. Private closures and
streams retain their existing transport, including `ByteValue`
where they need an erased Byte. Compile without an explicit
runtime to use the standalone scalar helpers.
[Approved M195 scope](../../specs/r4-linked-numeric-witness-proposal.md#m195-close-the-original-native-byte-implementation)

## Link Byte through the original Singleton

Stage the compiler, build the Byte Singleton variant and compile each
source library against that explicit runtime.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/byte-singleton'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --byte-singleton build/ceylon.language-byte-singleton.jar
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/byte-producer.jar --language-runtime build/ceylon.language-byte-singleton.jar "$fixture/byteproducer/Producer.ceylon"
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/byte-consumer.jar --language-runtime build/ceylon.language-byte-singleton.jar "$fixture/byteconsumer/Consumer.ceylon"
~~~

The producer takes a primitive byte and stores the runtime Byte box
with its nominal descriptor. The original Singleton returns the same
box through `first` and its first iterator pull. The cursor returns
canonical Finished on each subsequent pull. The consumer checks
Finished before recovering the signed byte and dispatching a Byte
operation.

The accepted public collection views are exact `Singleton<Byte>`
and the runtime Singleton's `Iterator<Byte>`. Public cursor results
use the runtime Byte or Finished. The compiler converts the payload
at explicit boundaries to its existing private `Byte|Finished`
carrier, while retaining canonical Finished.
[Approved M196 scope](../../specs/r4-linked-numeric-witness-proposal.md#m196-transport-byte-through-the-original-singleton)

## Link a source-library implementation of Number and Exponentiable

Build the numeric protocol runtime and compile the Ceylon witness with
that explicit runtime. Compile the Java observer separately and launch
it with the source library and runtime on the classpath.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$fixture = 'cli/src/test/resources/programs/language-slice/number-protocols'
$runtime = 'build/ceylon.language-number-protocols.jar'
$witness = 'build/number-witness.jar'
New-Item -ItemType Directory -Force build/number-empty | Out-Null
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --number-protocols $runtime
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out $witness --language-runtime $runtime "$fixture/witness/Step.ceylon"
javac --release 25 -proc:none -implicit:none -sourcepath build/number-empty --module-path build/number-empty -cp "$runtime;$witness" -d build/number-observer "$fixture/NumberProtocolObserver.java"
java --limit-modules java.base -Xverify:all -cp "$runtime;$witness;build/number-observer" NumberProtocolObserver $runtime $witness
~~~

The runtime publishes the original `Multiplicable`, `Numeric`, `Number`
and `Exponentiable` interfaces. The `Number` defaults for magnitude, sign
and comparison delegate to a companion generated from the checked Ceylon
bodies. `Step` implements `Number<Step>` and `Exponentiable<Step,Count>`,
sharing the `Numeric<Step>` ancestor. The compiler retains both parent
applications in the JAR. Java's erased power bridge takes `Object`, checks
for `Count` and calls the typed implementation. `Count` also implements
`Numeric<Count>`. The observer exercises both Ceylon and Java call sites.
[Approved M198 contract](../../specs/r4-linked-number-protocols.md)

## Link the two-operand Float extrema

Build the Float pair runtime and give its JAR to each direct Ceylon caller.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$fixture = 'cli/src/test/resources/programs/language-slice/float-singleton'
$runtime = 'build/ceylon.language-float-pair-extrema.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-pair-extrema $runtime
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/pair-extrema.jar --language-runtime $runtime "$fixture/consumer/PairExtrema.ceylon"
~~~

The runtime publishes `Float.smallest(x, y)` and `Float.largest(x, y)`
with two required positional Float operands. Calls evaluate each operand
once in source order and reach the original JVM Math operations through
the verified Float owner. Mixed signed zeros yield negative zero for
`smallest` and positive zero for `largest`. A NaN operand yields NaN.
The same runtime includes the checked Float sum and product.
[M204 contract](../../specs/r4-float-pair-extrema.md)


## Link direct Float construction and members

Build the direct Float runtime and pass its JAR to each caller.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$fixture = 'cli/src/test/resources/programs/language-slice/float-singleton'
$runtime = 'build/ceylon.language-float-direct.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-direct $runtime
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/direct-float.jar --language-runtime $runtime "$fixture/consumer/Direct.ceylon"
~~~

The successor supports direct positional construction with `Float(x)`,
direct instance calls such as `x.plus(y)` and property reads such as
`x.integer` in applications and source libraries. Numeric equality
accepts statically numeric operands. The runtime also includes
the earlier Float pair extrema and checked aggregates.
[M205 contract](../../specs/r4-float-direct-members.md)


## Link checked Float stream extrema

Build the verified runtime and compile the producer and consumer as
separate source libraries.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$fixture = 'cli/src/test/resources/programs/language-slice/float-singleton'
$runtime = 'build/ceylon.language-float-stream-extrema.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-stream-extrema $runtime
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/extrema-producer.jar --language-runtime $runtime "$fixture/producer/Values.ceylon" "$fixture/producer/Nonempty.ceylon"
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/extrema-consumer.jar --language-runtime $runtime "$fixture/consumer/Extrema.ceylon"
~~~

`Float.min` and `Float.max` return Float? for an input with Null
absence and Float for an input with Nothing absence. A nonempty
input also accepts an explicitly nullable `Float.min<Null>` or
`Float.max<Null>` call. The original checked loop stops on a NaN
or when it reaches the decisive infinity. The optional result in a
source-library signature is the runtime Float box or null. The
successor also includes the prior direct and pair Float members.
[M206 contract](../../specs/r4-float-stream-extrema.md)


## Carry a Float parse result across source libraries

Build the verified runtime, then compile the producer and consumer
separately with that same explicit JAR.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline
$fixture = 'cli/src/test/resources/programs/language-slice/float-singleton'
$runtime = 'build/ceylon.language-float-parse-result.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-parse-result $runtime
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/parse-result-producer.jar --language-runtime $runtime "$fixture/producer/ParseResults.ceylon"
java -cp "cli/build/parser/lib/*" cli/compile.java --library --source-root $fixture --out build/parse-result-consumer.jar --language-runtime $runtime "$fixture/consumer/ParseResultReader.ceylon"
~~~

The checked `Float|ParseException` source signature uses Object on
the JVM. The producer can supply a runtime Float box or construct
`ParseException(message)`. The consumer uses checked `is Float` and
`is ParseException` guards and can forward the same object across the
boundary. This product includes the result transport for the future
Float parser.
[M207 contract](../../specs/r4-float-parse-result.md)

## Link Float parser prerequisites

The Float parser prerequisites product extends the parse-result product
with checked Character comparison ranges and Character membership in
String. A for loop over an exact String pulls Character code points from
the native cursor. A String measure expression `text[from:length]` also
uses code points. The application subset accepts one inferred
`catch (e)` on a try statement and can read the caught exception's
`message`. The JVM handler catches `java.lang.Exception` and applies the
original message fallback when the exception lacks its own message.

```powershell
$runtime = 'build/ceylon.language-float-parser-inputs.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-parser-inputs $runtime
```

Supply this JAR through `--language-runtime`. The private suffix and
conversion methods are present for the original parser. M209 owns the
public parse operations.
[M208 contract](../../specs/r4-float-parser-inputs.md)

## Parse Float values

The Float parser product publishes `Float.parse(String)`, which
returns Float|ParseException, and `parseFloat(String?)`, which
returns Float? and yields null for a null or invalid input. Both
use the checked original parser, including the first invalid
character or unexpected end-of-string diagnostic.

```powershell
$runtime = 'build/ceylon.language-float-parse.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-parse $runtime
```

Supply this JAR through `--language-runtime` for application and
source-library compilation. JVM callers receive a runtime Float
or ParseException through Object for the checked result and a
nullable runtime Float for the nullable wrapper.
[M209 contract](../../specs/r4-float-parser.md)

## Build and inspect a StringBuilder

Use the StringBuilder runtime for the linked constructor, fluent
`append` and `appendCharacter`, `string`, `iterator`, `contains` and
`containsAny`. The runtime uses the original code-point iterator,
preserves snapshots taken with `string`, and observes appends through
existing iterators. `containsAny` accepts linked String, Empty, and
public Character iterable inputs.

```powershell
$runtime = 'build/ceylon.language-string-builder.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --string-builder $runtime
```

Supply this JAR through `--language-runtime` for application and
source-library compilation. The formatter uses this product's
builder slots once its remaining operations are linked.
[M210 contract](../../specs/r4-float-string-builder.md)

## Use the Float formatter prerequisites

The formatter helpers runtime links native Unicode String.repeat
and String.reversed and the checked Character span used by
StringBuilder.containsAny. Applications can traverse a Character
range, and source libraries can publish its exact carrier or
Iterator<Character>. The private Float helpers support the
original formatter, which is published in M212.

```powershell
$runtime = 'build/ceylon.language-float-format-helpers.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-format-helpers $runtime
```

Supply this JAR through `--language-runtime` for application and
source-library compilation.
[M211 contract](../../specs/r4-float-format-helpers.md)

## Format a Float

The formatter runtime executes `Float.format` and the deprecated
`formatFloat` function. Direct calls accept positional arguments or named
specified arguments written as `name = expression;`, with the original
defaults. Argument expressions run in written order. The optional thousands
separator accepts a Character or `null`.
Separators may be supplementary Unicode characters. The formatter
validates them before handling signed zero, NaN and infinities.

```powershell
$runtime = 'build/ceylon.language-float-format.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-format $runtime
```

Supply the runtime JAR through `--language-runtime` for application and
source-library compilation.
[M212 contract](../../specs/r4-float-formatter.md)

## Read indexed Float collections

A source library can export an exact `List<Float>` and implement it
with a concrete source class that explicitly extends `Object()`.
Both its List and Iterable views call its indexed implementation.
The plain Iterable default acquires an iterator and reads in order,
including on a negative index. A List tail uses the original live
view with captured bounds.

```powershell
$runtime = 'build/ceylon.language-float-indexed.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-indexed $runtime
```

Supply the runtime JAR through `--language-runtime`.
[M213 contract](../../specs/r4-float-indexed-collections.md)

## Build the native Float Array runtime

The Float Array runtime supplies the original JVM Array owner with
constructors, typed primitive storage, independent cursors, and live
List rest. It supports closed Ceylon Float, Java Float and Java Double
descriptors. The Java factories retain the caller's primitive storage.
The Iterable constructor copies its input.

```powershell
$runtime = 'build/ceylon.language-float-array.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-array $runtime
```

The selected storage-group ABI can be used from the verified JVM runtime.
[M214 contract](../../specs/r4-float-array-storage.md)

## Construct and mutate a Float Array

Applications and source libraries can use the verified `Array<Float>`
for construction from public Float iterables, `ofSize`, nullable indexed
reads and `set`. Indexed assignment yields the assigned Float. Widening
to `List<Float>` or `Iterable<Float,Null>` keeps the same Array object.
The size initializer follows the original zero-fill rule, which stores
positive zero for a negative-zero fill. The Iterable constructor and
setter preserve the sign bit.

```powershell
$runtime = 'build/ceylon.language-float-array-operations.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-array-operations $runtime
```

Supply the JAR through `--language-runtime`. JVM code can use
`Array.instanceForFloats(double[])` to share a binary64 array with
Ceylon Float reads and writes. `Array.instance(float[])` and
`Array.instance(double[])` retain their distinct Java element types.

[M215 contract](../../specs/r4-float-array-operations.md)

## Use native Float sum and product

With this runtime, the original Float aggregate methods use the storage
loop for a primitive Array, the index loop for a List or the cursor loop
for another admitted Float Iterable. A Ceylon Float Array accumulates in
binary64. The JVM method also retains its binary32 loop for Java Float
Array storage. Ordinary typed calls require a Ceylon Float Iterable.

```powershell
$runtime = 'build/ceylon.language-float-native-aggregates.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-native-aggregates $runtime
```

Supply the JAR through `--language-runtime`.
[M216 contract](../../specs/r4-native-float-aggregates.md)

## Use native Float min and max

The native extrema product uses the primitive Array, indexed List and
Iterator branches of the original JVM methods. Iterator minimum uses
the corrected minimum operator. Traversal continues through exhaustion
or an exception, including after NaN or decisive infinity. An empty
nullable Ceylon call returns null. A checked Nothing call preserves the
nonempty assertion if its input is empty.

```powershell
$runtime = 'build/ceylon.language-float-native-extrema.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --float-native-extrema $runtime
```

Supply the JAR through `--language-runtime`.
[M217 contract](../../specs/r4-native-float-extrema.md)

## Use the complete native JVM Float owner

This product compiles the full pinned native Float.java with the
verified runtime. It includes the original Java Comparable and
Serializable contracts, overloads, metadata and Java valueOf, and
retains the Ceylon parser, formatter and native traversal behavior.
The checkpoint retains the existing Ceylon compiler call scope.

```powershell
$runtime = 'build/ceylon.language-complete-float-owner.jar'
java -cp "cli/build/parser/lib/*" org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --complete-float-owner $runtime
```

Supply the JAR through `--language-runtime`.
[M218a contract](../../specs/r4-complete-native-float-owner.md)

## Use checked Float calls and Object equality

With the complete native Float runtime, applications and source libraries
can use specified named arguments for the Float constructor and direct
Float methods. Explicit nested imports can rename the original Float static
functions, including the pair and stream operations, parser and formatter.

```ceylon
import ceylon.language { Float { low=smallest } }

shared Float lowerBound(Float first, Float second)
        => low { y=second; x=first; };
```

Float.equals accepts an admitted non-null Object value. A checked Object
signature carries source references unchanged and uses the language runtime's
boxes for scalar values. Source libraries also admit initialized immutable
Object locals. Use the complete-owner JAR through
`--language-runtime`.
[M218b contract](../../specs/r4-checked-float-calls.md)


## Use standalone Float streams

With the complete Float runtime, a standalone application can pass source
implementations of `Iterable<Float,Null>` or `Iterable<Float,Nothing>` to
the verified Float stream operations. A closed nonempty view can widen to
a nullable-absence view while retaining the same receiver. Direct cursor
reads use the runtime's Float box and Finished singleton. Listed Float
streams such as `{first(), second()}` acquire independent cursors and
evaluate each expression when pulled.

Public linkage begins at verified Float stream operations or a transfer from
a public Float Array or List. Local listings and closed absence widening in
legacy code retain their private representation.
Existing private Iterator formals, helpers and unprojected Iterable
defaults keep their connected source components on the private owner.
Direct Float extrema can print an optional result, with `<null>` for absence.
[M218c contract](../../specs/r4-standalone-float-streams.md)

## Use Float callable references

A standalone application linked to the complete Float runtime can store and
invoke required-parameter Float references. The constructor follows checked
import aliases and a transparent `class Real(Float item) => Float(item)`
declaration. A bound instance method captures its receiver when the value is
created. An unbound method first takes the receiver and returns a bound method.
An unbound property takes the receiver and returns the property value. The
same transparent alias qualifies these unbound members, such as
`Real.strictlyNegative`.

```ceylon
Float(Float) make = Float;
value adding = Float.plus(make(1.0));
value least = Float.min<Nothing>;
print(adding(2.0));
print(least(Singleton(4.0)));
```

The fixed static values include `smallest`, `largest`, `parse`, `sum`, `product`
and `min` or `max` with explicit `Null` or `Nothing` type arguments. Stream
inputs use the public Float carriers and preserve lazy listed evaluation.
The source-library calling conventions and formatter defaults have separate
admission rules.
[M218d contract](../../specs/r4-checked-float-callable-references.md)

## Use formatter callable arities

In a standalone application linked to the complete Float runtime, an inferred
`Float.format` or `formatFloat` value accepts one through five arguments.
A fixed callable type can select one arity. Missing trailing arguments use
the original formatter's defaults.

```ceylon
value render = Float.format;
String(Float,Integer) padded = render;
print(render(1234.5));
print(padded(1234.5, 2));
print(render(1234.5, 1, 2, ',', null));
```

Supplied arguments evaluate in written order. Explicit `null` is a supplied
fifth argument. A fixed five-argument view can also require a Character or
require Null in that position. Use positional arguments when invoking a
callable value.
[M218e contract](../../specs/r4-formatter-callable-arities.md)

## Forward a checked Float absence type

In a standalone application linked to the complete Float runtime, a
constrained function can forward the checked absence descriptor to the
native extrema operation. The result retains the absence type supplied
by the caller.

```ceylon
Float|A minOf<A>(Iterable<Float,A> values) given A satisfies Null
        => Float.min(values);
print(minOf(empty));
print(minOf(Singleton(1.5)));
```

An immutable local `value lower = Float.min` can also be applied directly
with explicit or inferred `Null` and `Nothing`. Its uses stay local to the
application. A stream checked as nonempty requires a non-null extrema
result. Applying `Null` explicitly allows null for the same stream.
[M218f contract](../../specs/r4-reified-float-absence.md)

## Call the selected primitive-array wrappers from Java

The selected build invoked with `--selected-string-contains-every`
publishes the eight full generated sources under `generated/` next to
`string.jar` and `selection.tsv`. The JAR includes the Boolean, Byte,
Char, Double, Float, Int, Long and Short array outer classes in
`org.eclipse.ceylon.compiler.java.language`.

A Java caller uses ordinary JVM arrays for allocation and indexed
access. The selected static copy and clone bindings use the original
runtime methods.

~~~java
int[] source = {2, 4, 8};
int[] target = new int[2];
org.eclipse.ceylon.compiler.java.language.IntArray.copyTo(source, target, 1);
int[] snapshot = org.eclipse.ceylon.compiler.java.language.IntArray.$clone(target);
~~~

The wrapper constructors and direct get/set members retain their
original throwing bodies, including the named with constructor and
the static from witness. The JAR now carries all eight iterable
companions, their cursors and the named constructor markers.
Ceylon source-level Java-array recognition and lowering remain open.
[M234 contract](../../specs/r4-selected-primitive-array-wrappers.md)

Each wrapper's static `getArray` also exposes a live Java-boxed Array
view of its primitive carrier. Direct writes to the primitive array
are visible through the view and its List tail. A checked indexed
mutator writes the same primitive storage. Array sequences and native
slices take independent copies.

~~~java
int[] storage = {4, 9};
ceylon.language.Array<java.lang.Integer> view =
        org.eclipse.ceylon.compiler.java.language.IntArray.getArray(storage);
view.set(1, 12);
assert storage[1] == 12;
~~~

A null carrier returns null. A zero-length carrier keeps its backing
identity and yields canonical Empty when converted to a sequence.
The iterable constructor supports nullable Ceylon Integer and unboxed
Boolean, Byte, Character, Float and Integer materialization.
[M237.3 contract](../../specs/r4-native-primitive-array-views.md)

Five named getters expose the same primitive storage with Ceylon
element types. They are `BooleanArray.getBooleanArray`,
`ByteArray.getByteArray`, `DoubleArray.getFloatArray`,
`IntArray.getCodePointArray` and `LongArray.getIntegerArray`.
For example, an `int[]` can have a live Java Integer view and a
live Ceylon Character view at the same time. Indexing and writes
honor the declared box on each view. Sequence and native slice
results copy the storage and preserve that descriptor.

This selected product also supplies the complete native Byte owner
and bounded Float and Integer scalar projections. The complete
native Float owner belongs to its separate runtime product.
[M237.4 contract](../../specs/r4-native-ceylon-boxed-array-views.md)

Static `getIterable` creates a live view for each of the eight primitive
array types. Use the returned `Iterable` for iteration, skip and take.
The wrapper extends public `ceylon.language.impl.BaseIterable`, which
exposes the bounded membership, predicate, length, first/last, rest,
stride, null-handling and sequence methods. The original wrapper
overrides remain virtual. A sequence copies the elements yielded by the
view. Passing a null carrier to `getIterable` fails in the view constructor.

~~~java
int[] storage = {4, 9, 12};
ceylon.language.Iterable<ceylon.language.Integer, ceylon.language.Null> view =
        org.eclipse.ceylon.compiler.java.language.IntArray.getIterable(storage);
ceylon.language.impl.BaseIterable<ceylon.language.Integer, ceylon.language.Null> nativeView =
        (ceylon.language.impl.BaseIterable<ceylon.language.Integer, ceylon.language.Null>) view;
var snapshot = nativeView.sequence();
storage[0] = 7;
assert nativeView.getFirst().longValue() == 7;
assert snapshot.getFromFirst(0).longValue() == 4;
~~~

[M237.5 contract](../../specs/r4-full-primitive-wrapper-iterables.md)

## Exercise the selected JVM serialization helpers

The selected runtime contains the package-local
`ceylon.language.serialization.NativeMap` and `NativeDeque` projections.
A same-package Java observer can call them when its JAR and the selected
runtime share an application classloader. Map construction takes the
checked Key and Element descriptors in declaration order. Map views and
cursors transport original references, including null values, and use
canonical Finished for exhaustion. NativeDeque delegates to ArrayDeque
and rejects null pushes.

The linked helpers cover backing collections, iteration, descriptors
and rendering. Graph serialization and deserialization remain open.
[M235 contract](../../specs/r4-selected-serialization-helpers.md)

## Call the selected throw and Variance owners

The selected runtime exports the checked void method
`ceylon.language.impl.rethrow_.rethrow(Throwable)` and the original
`org.eclipse.ceylon.compiler.java.Util.rethrow(Throwable)` delegate.
Both propagate the supplied object by identity and expose JVM methods
with no declared checked exceptions.

The three `ceylon.language.meta.declaration` Variance cases are available
as `invariant_.get_()`, `covariant_.get_()` and `contravariant_.get_()`.
A Variance-typed Java caller can obtain their rendered names through
`getString()` or `toString()`. The interface retains the checked case
order and its nominal descriptor. Full metamodel linkage remains open.
[M236.1 contract](../../specs/r4-checked-emission-foundation.md)

## Use the original Java getter and capture helpers

The selected runtime contains the eight original Getter interfaces and
six VariableBox classes in `org.eclipse.ceylon.compiler.java.language`.
Java consumers can capture a box and read its current field through the
matching getter. The boxes preserve their original primitive or reference
constructor and field signatures. Reference boxes can hold null.

The selected archive includes the pinned native source catalog and
a separate ledger for the fourteen compiled whole-file helpers.
Checked Ceylon capture lowering remains open.
[M237.1 contract](../../specs/r4-native-source-foundation.md)

## Use the selected generic interface contracts

Java callers can pass a selected `Array<Integer>` through
`IndexedCorrespondenceMutator<Integer>` and call `set(long, Integer)`.
The method returns null on success and updates the same reference
storage as the direct Array method. A previously obtained List tail
sees the write. Array construction retains the selected Integer-or-Null
descriptor boundary.

The selected archive also exports `CorrespondenceMutator`,
`KeyedCorrespondenceMutator` and `ceylon.language.meta.model.Gettable`.
The generic signatures and runtime annotations describe the declared
parameters, cases, bounds and defaults. Three native-compatible
Gettable methods can be implemented in Java. Reflective value lookup
and mutation through the Ceylon metamodel remain open.
[M236.2 contract](../../specs/r4-checked-generic-interfaces.md)

## Use the original JVM metadata definitions

The selected runtime exports all 64 original definitions in
`org.eclipse.ceylon.compiler.java.metadata`. Java consumers can use
these annotations and enums directly. Java retention rules apply.
For example, reflection can inspect nested `Import` values on the
`Module` annotation. A classfile reader can inspect
`AnnotationInstantiation`. The compiler discards `NeedsVoidBridge`
at source retention.

The archive includes a separate ledger of the 64 verified source
paths and compiled class digests. Generated annotation application
and reflective Ceylon declaration mapping remain open.
[M237.2 contract](../../specs/r4-native-metadata-foundation.md)

## Call the selected Boolean stream functions

Java consumers can call `ceylon.language.any_.any(stream)`,
`ceylon.language.every_.every(stream)` and
`ceylon.language.count_.count(stream)` with the selected
`Iterable<Boolean,Null>` of native Ceylon Boolean values. The methods
return primitive Java `boolean`, `boolean` and `long`, respectively.
Any and every stop as soon as the result is decided. Count pulls
through canonical Finished. Selected `Iterable.map` can lazily supply
the Boolean stream from a separately compiled Ceylon producer.
[M236.3 contract](../../specs/r4-checked-boolean-stream-holders.md)

## Use the selected annotation interfaces from Java

The current `--selected-string-contains-every` runtime includes the original
`Annotation`, `Annotated`, `ConstrainedAnnotation`, `OptionalAnnotation`
and `SequencedAnnotation` interfaces. A separately compiled Java consumer can
implement native `AnnotationBearing` and supply a `TypeDescriptor` to the
Boolean `Annotated.annotated` formal. The native interface provides two
Java annotation slots and its original empty-array constant. Recursive
bounds, applied and self cases, and default arguments are available as
checked compiler metadata. Language-level annotation construction and
general metamodel queries remain open.
[M236.4 contract](../../specs/r4-checked-annotation-protocols.md)

## Checked comparison protocols and source-library forwarders

The verified selected String runtime emits the original `Comparable`, `Comparison`, `Ordinal`, `Enumerable`, `smallest` and `largest` units from its single checked source set. The authenticated `checked-ordering.tsv` record connects source branches and shorthand refinements to erased JVM slots, generic signatures and emitted calls. `Character` and `Byte` retain their native assignments and bridges. Character supplies both ordering and enumeration. Byte supplies enumeration.

A source library compiled with `--language-runtime` pointing to this selected product can publish a shared positional forwarding function such as `shared T least<T>(T first, T second) given T satisfies Comparable<T> => smallest(first, second);`. The checked shape accepts two required arguments of its recursive type variable and one expression forwarding them to `smallest` or `largest`. The library JAR calls the authenticated runtime holder and preserves operand order, including an intentional reversal in the source. Normal library package, owner collision and transactional publication checks apply. Generic class methods and the remaining numeric protocol group are outside this increment. [M236.5 specification](../../specs/r4-checked-numeric-protocol-emission.md)

## Checked numeric protocols

The verified selected String runtime also emits the original `Summable`, `Multiplicable`, `Invertible`, `Numeric`, `Number`, `Integral`, `Scalable`, `Exponentiable`, `Binary`, `plus` and `times` units. `checked-numeric.tsv` records the source sites, JVM slots, bridges, inherited defaults and the Binary.set default argument. The selected Byte implements its actual Summable and Binary paths. Independent integral and scaling witnesses supply the relevant self types and virtual arithmetic.

The normal `compile --library` entry accepts the same checked positional generic forwarding shape for `plus` with a `Summable<T>` bound and for `times` with a `Numeric<T>` bound when this runtime is supplied. The generated producer JAR binds to the runtime holders. The selected Integer and Float boxes keep their existing admitted ABI. The independent complete Float product continues to supply its own previously verified native path. [Numeric protocol contract](../../specs/r4-checked-numeric-protocol-emission.md)

## Complete Float in the selected mixed runtime

The `--selected-string-contains-every` build emits the complete native `Float` alongside the live primitive array views and checked numeric protocols. A source library can accept `Number<Float>` or `Exponentiable<Float,Float>` and dispatch virtually to the Float box read from a native double-array view. The mixed artifact supports checked Float.parse and Float.format, nullable extrema and the checked assertion for an empty `Iterable<Float,Nothing>`. `mixed-complete-float.tsv` records the classfile ABI, helper origins and links. The earlier selected artifact and the independent complete Float and descriptor-bearing profiles retain their authenticated runtime paths. [Mixed Float contract](../../specs/r4-mixed-complete-float.md)

### Registered Nothing type literal

Build the source-backed descriptor profile with a verified language export:

~~~powershell
java -cp $compilerClasspath org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --module-descriptors $sourceExport build/ceylon.language-type-metamodel.jar
~~~

Use that JAR with the compiler's `--language-runtime` option. Launch the result with `RegisteredProgram` and either that JAR or its exact expanded class directory. The ordinary Ceylon import `ceylon.language.meta { typeLiteral }` supports `typeLiteral<Nothing>()` in this profile. The call returns the checked `nothingType` singleton belonging to that registration. Its predicates and reified union and intersection slots use the checked originals. The same loader owns the real semantic Nothing declaration and its installed language Unit.

The two-argument `--module-descriptors <new-output.jar>` form still builds the earlier binary descriptor profile. The source-backed profile retains semantic conversion for the existing Character and Singleton witnesses. Applied nominal and composite conversion remain open. [Checked type metamodel contract](../../specs/r4-checked-type-metamodel-protocols.md)

### Checked Integer parsing in the mixed runtime

The existing selected mixed runtime build also supports `Integer.parse(text)`, `Integer.parse(text, radix)`, `parseInteger(text)` and `parseInteger(text, radix)` through ordinary Ceylon compilation. Use its authenticated JAR with `--language-runtime`. The native entry returns a boxed Integer or ParseException, and the shared function returns Integer or null. The default radix is 10. Present input with a radix outside 2–36 raises the checked assertion. A null input to the shared function returns null before checking the radix. Decimal suffixes, Unicode code-point diagnostics and signed overflow retain the original checked behavior. [Contract](../../specs/r4-checked-parse-integer.md)

### Complete Integer in the selected mixed runtime

The same build supports checked `formatInteger(value[, radix[, groupingSeparator]])` and `Integer.format` through ordinary Ceylon compilation. The radix defaults to 10 and must be between 2 and 36. The optional separator groups decimal digits by three and binary or hexadecimal digits by four. A supplied separator must be neither a Unicode letter or decimal digit nor the minus sign. A supplementary separator remains one Unicode code point. Use ungrouped output with the checked parser. The selected runtime exposes the native Integer box through exact `Integral<Integer>`, `Binary<Integer>` and `Exponentiable<Integer,Integer>` source-library slots. At the selected native boundary, the Integer stream aggregations operate on their native Array, indexed List and arbitrary Iterable paths. A checked nonempty minimum or maximum preserves the original absence assertion.

The mixed `Iterable.follow` default takes the receiver's Element descriptor, the checked Other descriptor and the evaluated head. It preserves their union as the result Element and uses Nothing for Absent. Each resulting iterator yields the head before obtaining a tail cursor. [Contract](../../specs/r4-mixed-complete-integer.md)

### Registered Entry, Tuple and metamodel inputs

The source-backed `--module-descriptors <source-export> <new-output.jar>` build supplies reified Entry and native two-element Tuple, the checked Applicable interface and the three Variance case singletons. A checked source library can return TypeArgument as the native Tuple of a closed Type and Variance. The registered model keeps the Type of the Nothing singleton distinct from the semantic bottom descriptor. Tuple positions preserve actual element types, including nullable items, and the first rest has its own descriptor.

The registered Metamodel translates declared and supplied site variances from the installed semantic graph. The private named-argument collector reads the actual stored Entry keys and items. Full reflective named application and the wider declaration-model interfaces remain open. [Contract](../../specs/r4-checked-entry-tuple-metamodel-inputs.md)

### Registered mixed runtime

Use the source-backed descriptor command with a verified language source export to build one registered runtime containing the selected native Integer and Float, collection bodies, Entry and reified Tuple, and registered metamodel. Compile each application or library against this JAR using `--language-runtime`. Run metamodel applications through the generated `RegisteredProgram` with the matching JAR or its exact expanded directory. The launcher's index is tied to the runtime used during compilation. Previous authenticated runtime artifacts and their matching launchers retain their earlier profiles.

The registered runtime lets an Integer boxed by the live native LongArray view cross the checked Integral and Entry slots while the same loader owns the native collector and registered semantic graph. The selected descriptor methods normalize unions and use the graph's canonical bottom descriptor. Applied conversion remains limited to the existing supported shapes. [Contract](../../specs/r4-registered-mixed-source-integration.md)

### Registered native Map lookup

The explicit source export for the registered mixed build includes the pinned original `language/runtime/org/eclipse/ceylon/compiler/java/language/InternalMap.java`. A byte-exact copy is available in the repository under `jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/native-inputs/org/eclipse/ceylon/compiler/java/language/InternalMap.java`. Place that file at its upstream path in the export and use the source-backed descriptor builder.

The selected Map and Correspondence slots support direct lookup and the item operator, definedness, entry membership, defaulted lookup, and lazy ordered lookups with null results. Compile the caller against the registered runtime and use its matching JAR or exact expanded directory at launch. A native InternalMap exposes a live backing map and the original shallow-copy clone. Checked Collection defaults and native overrides use the scoped JVM collection ABI. The Set-valued keys surface and the generic Map factory remain open. [Contract](../../specs/r4-checked-internal-map.md)

The caller can narrow the supported mixed Integer, String, and Character branches of a defaulted lookup, including a stored null where Item permits it. Collection traversal accepts native scalar elements such as the String values of a `Collection<String>`.

### Registered declaration containers

The source-backed descriptor export also includes the four pinned declaration
wrapper and error sources listed in the import record. Place them at their
original paths below `language/runtime/`. The verified language export already
contains the original `ceylon/language/meta/modules_.java`.
[Native inputs and paths](../../IMPORTS.md#m2386-registered-declaration-containers)

With the matching registered runtime, a Ceylon application or separate library
can use `ceylon.language.meta::modules` and the public declaration Module, Package
and Import interfaces. Use `modules.list` for the registered modules,
`modules.find(name, version)` for an exact coordinate, and `modules.\idefault`
for the default module if installed. This profile installs the verified Ceylon
language module and its explicit `java.base/7` import. A missing coordinate and
the default query in this profile return null.

Module members, dependencies, direct and imported package lookup, and
the declarations' names, containment and flags are available on the
loader-local wrappers. Package visibility for `java.base` follows the verified
provider's unqualified exports. Module members use the original native Tuple,
and nonempty module and dependency snapshots use ArraySequence with their
declared element descriptor. A module without dependencies returns Empty.
The annotation predicate supports the general Ceylon `Annotation` check and
the native typed and constrained checks in the scoped Java bridge. Annotation
value construction, package-member queries and module service/resource
operations remain outside this profile.
[Declaration containers contract](../../specs/r4-registered-declaration-containers.md)

### Registered class declarations and type argument maps

The source-backed descriptor export now includes the five original
declaration inputs at the paths listed in the import record.
[Native source inputs](../../IMPORTS.md#m2387-registered-type-parameter-declarations-and-maps)

With the matching registered product, ordinary and separately compiled
Ceylon can use class declaration literals for Character and Singleton.
The declaration uses the real initializer-class wrapper. The selected
operations cover its name, registered package and module, annotation
predicate and type parameter queries. Singleton's Element has the same
wrapper across traversal and lookup, is covariant, has no default
argument, and has canonical empty explicit bound lists.

A separate Java caller inside the defining registration can supply the
installed declaration and semantic Character or Singleton<Nothing>
reference to the two original Metamodel argument map methods. The
returned maps use native TypeParameter keys. Their values are the actual
Nothing type singleton and the actual two-position Type/Variance Tuple.
A separate Ceylon library can look up and iterate those two exact map
types. Public applied class dispatch, named constructors, nonempty open
bounds and general Generic list operations remain outside this slice.
[Contract](../../specs/r4-registered-type-parameter-maps.md)

### Registered Map items and closed type argument lists

With the source-backed registered product, `Map.items` returns a live
Collection whose iterator projects the actual entries in encounter order.
Duplicates and null values remain visible. Its clone returns the shallow
sequence snapshot as the same concrete Collection and Sequential object.
Item bags compare and hash by nonnull frequencies.

A same-loader Java caller with the original registered Type and Variance
maps can supply a public Generic receiver to the two native Metamodel list
helpers. A separate Ceylon library can read the selected Generic lists and
the typed Map.items views. Empty results use the canonical Empty singleton.
Public applied class or function creation remains open.
[Contract](../../specs/r4-checked-map-items-and-generic-lists.md)

### Registered applied Iterator interface

With the applied-interface runtime profile, ordinary Ceylon can call
`typeLiteral<Iterator<Nothing>>()` and obtain the original applied
InterfaceImpl. The registered object `emptyIterator` satisfies that
interface and a boxed Character does not. Separate Ceylon code can call
the four Generic argument getters, the declaration getter through Model,
and the selected Type relations. The four argument getters also work
directly on the Interface. Argument maps use the registered
Iterator.Element declaration, and their lists read the real map items.
Null is outside this Iterator application. Self-union accepts the
inferred Iterator application.

The same operations work with explicit JAR and expanded-directory
registration. Each registration supplies its own semantic types and
declaration wrappers. The new recipe covers this top-level application
and the registered singleton. Applied classes, member models and
unsimplified composite types remain open.
[Contract](../../specs/r4-registered-applied-interface.md)

### Registered applied classes

Ordinary `typeLiteral<Character>()` and
`typeLiteral<Singleton<Character>>()` return the registered applied
Class model. A checked Class type test includes the initializer tuple.
Ordinary and separate Ceylon can invoke the unary initializer, use
positional apply or supply named Entry arguments. The registered
Singleton initializer retains the supplied Character object when the
caller supplies that box in the argument sequence or named iterable.
The registered Class also exposes the inherited Type relations.

`Singleton<Nothing>` has an inspectable applied model and one required
Nothing parameter. Applying a Character value raises the original
IncompatibleTypeException. The existing Iterator and bottom Type
profiles remain available. Member, named, defaulted or variadic
constructors and constructor enumeration remain open.

For positional calls, `applied.apply(character)` and
`applied.apply(*[character])` supply the same one Character argument.
An unspread tuple or Character sequence stays one value. A stored
Character[] from a listed Character tuple, a genuine Singleton<Character>,
and a Character[] reached by widening either type keep their native
runtime values. Storing the sequence does not evaluate its initializer
again on each call. The original
validation rejects that incompatible value and also checks missing and
extra arguments. A checked Class test recognizes the covariant result
and the contravariant fixed argument tuple, including `[Nothing]`.
[Contract](../../specs/r4-registered-applied-class.md)

### Checked Iterable loops and native reference-array views

The registered mixed runtime links the checked each, reduce, find,
findLast, count and every methods through the real Iterable and
Callable slots. The ordinary and source-library entry points accept
inline captured predicates and actions for the selected Integer and
nullable Integer Iterable receivers. The selected reducer uses a
String result and the checked union of its result and input element
as the partial. Its empty branch reads receiver absence evidence.
Compiled source-library receivers with a closed Null or Nothing
absence carry that actual checked fact. A Java Iterator-only Iterable
remains a SAM. An empty reduction requires explicit absence evidence.
The registered taken, skipped and coalesced views carry their
checked Null absence. Mapped views carry the source's actual absence
type. An inconsistent empty Nothing receiver raises the original
Ceylon assertion, including through a mapped view.
Registered Collection implementations, including the live Map items
and keys, supply their checked Null absence when the receiver
carries no exact Iterable descriptor. The selected StringBuilder
supplies the same fact from its checked source declaration.

The original native reference wrapper methods alias their backing
arrays. Calling sequence copies the references and uses the declared
element descriptor. Direct native Array and String refinements are
preserved, including reverse short-circuit Array.findLast and forward
Unicode-code-point String.findLast. The registered module list and
cached dependency sequence now use the whole original reference
wrapper. [Contract](../../specs/r4-checked-iterable-loops-and-reference-wrappers.md)

### Registered open nominal types

The selected registered applied Singleton<Character> and
Iterator<Nothing> declarations supply their original checked
openType property. Their open applications expose the declared
Element variable through the two open argument maps and the two
open argument lists. The declaration and its variable share the
same graph-local parameter key. The applied models retain their
closed Character and Nothing arguments.

Checked type tests can narrow an optional open type returned by a
map lookup, list index or parameter default. A missing key, missing
index or absent default does not match an open face.

The registered source hierarchy provides the actual Object and
Anything declarations and Singleton's substituted Sequence view.
Sequence exposes its own Element key, the source's default Anything
type, and its original substituted direct edges. The selected
open producers use loader-local declarations and preserve native
structural equality, hashing and rendering. Deeper unsupported
open queries raise a scoped error. Open union, intersection,
declaration-side bottom and function-owned variables remain outside
this checkpoint.
[Contract](../../specs/r4-registered-open-nominal-types.md)


### Checked cardinality, enumerations and String splitting

The explicitly registered mixed runtime supplies the checked
Iterable empty, size, longerThan and shorterThan defaults. Size
uses virtual count, and threshold checks stop once their result is
known. These calls work from ordinary and separate Ceylon against
the verified Iterable carrier.

Admitted Integer and Character enumerations use the original
constant and lazy JVM helpers. A captured expression is evaluated
when its cursor pulls that position. Separate Ceylon exposes exact
nonempty and nullable stream signatures. Fully supplied String.split
uses the original separator and token iterator, including Unicode
code points, grouping and limit behavior. Omitted split arguments
and the separate JVM Ceylon StringTokens body remain open.
[Contract](../../specs/r4-checked-iterable-cardinality-and-native-enumerations.md)

### Checked Iterable companion dispatch

The explicitly registered mixed runtime links selected native Array,
String and Tuple methods to the original checked Iterable defaults.
Native forwarding preserves the receiver and its actual element and
absence descriptors. Tuple implements the published Iterable interface
using its existing native iterator and the Nothing descriptor.

Ordinary and separately compiled Ceylon can pass a String and an
Integer length to take or skip and consume the returned Character
Iterable. String traversal counts Unicode code points. Existing
registered caller forms for Array and the checked Iterable defaults
remain available. The registered Java ABI also exposes the selected
native Array, String and Tuple companion forwarders.
[Contract](../../specs/r4-checked-iterable-companion-dispatch.md)

### Native Array and String key lookups

In the registered mixed runtime, ordinary and separate Ceylon can
call definesEvery, definesAny and getAll on the admitted Integer
Array and String receivers with a checked Integer stream.
The predicates short-circuit. The getAll cursor reads the actual
receiver when it pulls a key. A nullable Array defines an in-range
index even when it stores null, and String indexes by Unicode code
point. The result preserves the key stream's Null or Nothing
absence and returns an optional item for every key.

Array and String share the checked Correspondence implementations
with existing public Correspondence callers. Their published List
hierarchy still uses the selected primitive indexing path.
[Contract](../../specs/r4-checked-correspondence-companion-dispatch.md)


### Fixed-index SearchableList operations

The selected registered mixed runtime links the original
SearchableList.occursAt and SearchableList.includesAt defaults with actual
native Array and String entries. Ordinary and separate Ceylon callers can use
the proven Integer, nullable Integer and Character Array shapes, and String's
Character lookup. For inclusion, the demonstrated patterns are registered
Arrays, String values and canonical Empty, including through a stored value or a typed parameter. String uses code-point offsets
and its native fast path for a String pattern. A Character Array pattern
reaches the checked companion and real List cursor. The empty literal is the
same registered singleton as other selected operations.

The checked default reads the receiver once for occursAt. IncludesAt checks
its bounds and pulls each pattern element once until mismatch or exhaustion.
On its null arm it checks the receiver's reified Element. An independent JVM
SearchableList receiver supplies the actual descriptor and companion accessor.
The range-dependent inclusion operations have their own follow-on scope.
[Contract](../../specs/r4-checked-searchable-list-includes-at.md)


### SearchableList inclusion ranges

The selected registered runtime also links firstInclusion, lastInclusion and
includes with the original optional from parameter. Omission uses zero.
The two index queries return a nullable Integer. Checked Array and the
generic boxed String fallback preserve the original candidate measure and
its traversal direction. String's native fast path retains its code-point
indexing, including the native static normalization of from. String,
registered Array and canonical Empty patterns can cross the admitted caller
boundary.

The checked cursor does not compute the terminal value at creation. A
forward measure advances with the ordinary wrapping Integer successor,
whereas its reversed view reads an index using checked neighbour semantics.
Lazy inclusions and the general Range collection owner remain separate.
[Contract](../../specs/r4-checked-searchable-list-inclusion-ranges.md)

### Native exceptions and stack traces

The selected registered runtime supports the original Exception and
AssertionError constructors and genuine JVM Throwable values. Checked
ordinary and separately compiled callers can throw and catch these values,
read their causes and suppression snapshots, and call `printStackTrace`
with a unary `void(String)` callback.

~~~ceylon
value failure = Exception("operation failed");
failure.addSuppressed(AssertionError("cleanup failed"));
printStackTrace(failure, (String part) => print(part));
~~~

The callback receives text chunks in JVM stack rendering order and may be
called more than once for a line. A caller that needs the exact trace can
concatenate the chunks. Omit the callback to write to standard error with
the original default writer. The Java `Exception(java.lang.String)` overload
continues to accept a nullable message and supports subsequent `initCause`.
[Contract](../../specs/r4-complete-native-exceptions-and-stack-traces.md)

### Iterable predicate streams

The registered runtime links `filter`, `select`, `skipWhile` and
`takeWhile` for the admitted String, one-Integer Tuple and Array
receivers and exact scalar Iterable applications. A checked unary
`Boolean(Element)` predicate can receive a nullable element. At checked
calls the registered boundary supplies Element to inherited defaults
on unreified receivers while retaining the original receiver, callable
and virtual refinements. Native receivers still supply their own
descriptor through the companion.

`filter` and `takeWhile` call the predicate during pulls. `skipWhile`
scans when its iterator is acquired and returns the first rejected
element before delegating further pulls. `select` materializes during
the call. Native Array filtering reads live storage and each cursor
starts again at index zero.
[Contract](../../specs/r4-checked-iterable-predicate-streams.md)

### Iterable indexed, paired, interpose and by views

Registered callers can use the selected `indexed`, `paired`, `interpose`
and `by` operations on admitted Array, String, Tuple and exact scalar
Iterable receivers. Indexed entries preserve keys and nullable elements.
Paired windows overlap, and the produced tuples retain descriptors for the
actual values. `interpose` accepts a scalar separator and defaults to a
stride of one. Iterators retain their own state and distinguish present
null from exhaustion. The checked `first` and `last` defaults account for
the receiver's absence contract, and `last` starts from virtual `first`.

`String(characterArray.skip(start))` can consume a real Array view.
A unit-stride code-point view uses the backing array directly
to construct the String. A nonunit view takes the original iterator route.
Changes to the source Array before construction are visible through its view.
[Contract](../../specs/r4-checked-iterable-indexed-paired-interpose-by.md)

### Nested and chained Iterable producers

The registered runtime links `chain`, `product`, `flatMap`, `cycled` and
top-level `expand` for the admitted Iterable applications. `product` opens
the same right-hand receiver for each left value and yields genuine Tuples.
`flatMap` invokes virtual `map` on the original receiver and flattens the
returned stream. Nested iteration skips empty inner streams and retains
present null elements.

`chain` preserves the original evaluation order of its two receivers,
including short-circuiting membership and predicate calls. `cycled` opens
a fresh receiver iterator when the current cursor is exhausted. It reads
live values on each cycle, and its size getter raises the original assertion.
The supported collecting callable returns an admitted registered Iterable.
An inline or named collector may return a checked empty enumeration from a
branch. Immutable aliases retain the collector's checked result and absence.
[Contract](../../specs/r4-checked-iterable-nested-producers.md)

### Fold, scan and max

Registered callers can use the selected checked accumulator operations on
admitted scalar Iterable types. Fold consumes the input in order and returns
the original initial value for empty input. Scan creates a nonempty view.
Each iterator opens its own source and yields the initial value before pulling
the first input element. Optional results retain null independently of the
Finished marker. Max keeps the first value on a tie and uses the checked
absence contract for input that yields no elements.

String and Array use their original native forwards. The three original
static String entries also call through their native boxed counterparts.
Tuple supports its original fold and scan forwarders. A Tuple max call
reports the missing native tail dispatch.
[Contract](../../specs/r4-checked-iterable-accumulators.md)


### Distinct, tabulate, group and mapped Map views

The registered mixed runtime links distinct as a lazy iterable. Each
iterator opens the actual source and retains the first equal representative,
including one null. The checked implementation rebuilds its bucket chains
when it passes the original load threshold. Tabulate uses the actual
coalesced stream, skips null keys and repeats the callback when an earlier
result for that key is null.

Group consumes the input through the actual summarize call. A null grouping
key discards that input. Each mapped access creates a nonempty sequence from
the saved group in encounter order. The selected ordinary and separate
callers use scalar grouping, collecting and mapping callbacks, and can read
the resulting sequence through its public size, first, index and traversal
paths. The nine native instance forwarders and three static String delegates
also use the checked bodies.

The mapped Map view invokes its callback when a key is present, including
when the stored item is null. Its get and getOrDefault require a genuine
applied Key match before looking up the original receiver. Defines, keys,
size and clone delegate to that receiver. The view iterates through its
original virtual map and preserves the key and result descriptors in
each Entry.
[Contract](../../specs/r4-checked-iterable-distinct-group-tabulate.md)


### Partition and sorting

Registered callers can partition admitted scalar streams into nonempty
sequences. Partition checks the length immediately. Each result cursor
opens its own input cursor and fills a native Array when requested. Null
can occupy any position in a nullable chunk. Size and empty read the
original receiver's corresponding properties, and an emitted chunk stays
independent of subsequent input mutations.

Sort materializes a separate Array and passes the actual comparison
callable to the native in-place implementation. Array.sort sorts its
native clone. String uses Unicode Character values, and the native Tuple
sort reaches the checked nonempty Sequence refinement. Sorting preserves
the order of equal values and propagates comparator failures. The actual
Array.sortInPlace changes the receiver's backing storage. The registered
ordinary, separate and typed Java forms retain their checked result
descriptors. A saved partition view keeps its virtual size and empty
properties. A saved sorted sequence exposes its actual first, index, size
and empty values and can be narrowed with an explicit nonempty binding.
[Contract](../../specs/r4-checked-partition-sort-materialization.md)

### Public index ranges

Registered Iterable indexes call virtual size once and return a native
language Measure or the canonical Empty. Registered Sequence indexes
use virtual lastIndex and return a Span. Sequence keys delegates to
virtual indexes, including a refinement on an independently implemented
Sequence. The selected native String boxed indexes takes the Iterable
route. The String static indexes and keys use code-point length and
return Span or the canonical Empty. Native Array continues to use the
Iterable indexes route. Its separate List keys contract remains a live
view in the original API.

Ordinary and separate Ceylon calls accept the checked Integer and Character
range applications in this slice. The JVM factories keep the generic
Enumerable bound and call the original virtual slots, including for
recursive Byte and Character. A caller can guard an indexes result
against Range or Empty and iterate, inspect endpoints and perform checked
indexed reads on the actual result. The complete Range-family traversal
and serialization surface remains open, including the original Span.By
views and their two cursor cases.
[Contract](../../specs/r4-checked-public-index-ranges.md)

### Fixed callable argument sequences

The registered runtime accepts checked fixed Callable argument tuples
through `f(*args)`, `apply(f,args)` and `unflatten(f)(args)`. Ceylon
checks the tuple arity and positional types. The registered JVM paths use
the actual Callable and Sequential values, including mixed positions,
nullable elements and nested sequence references. Supported immutable
bindings and separately compiled providers can carry both values.

The dispatch checks the callable's actual variadic index before reading the
sequence. It uses the matching physical Callable entry, copies four or
more arguments through the original iterator path and preserves callback
exceptions. The native unflatten factory accepts one outer Sequential
argument, including canonical Empty for an inner zero-argument call.
General variadic dispatch and flatten remain open.
[Contract](../../specs/r4-checked-callable-argument-sequences.md)


### Variadic callable arguments and retained sequence slices

The explicit combined registered runtime accepts a checked Callable
with a required prefix and a trailing `T*` or `T+` in direct
`f(*args)`, `apply(f,args)` and the original native `unflatten(f)(args)`.
Create the target or arguments in independently compiled Ceylon and
pass the actual Callable or Sequential to the consuming module.
The original runtime selects the physical overload using the target's
real variadic index. A compatible fixed-looking formal still accepts
the actual variadic target. Fixed calls, earlier private spreads
and the registered Class initializer retain their established behavior.

A caller supplying the descriptor-bearing Java Util entry can request
a fresh typed suffix copy. The checked and unflatten paths pass null
to preserve the trusted suffix and the offset-zero identity. Registered
Tuple supports boxed span and spanFrom, including a separately retained
Sequence tail such as Range. The registered Sequence default uses
actual virtual sublist and reverse paths, and the Empty and Singleton
branches preserve identity. The original flatten factory and combinators
depending on it remain outside this projection.
