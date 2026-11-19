# Build the standalone JVM language-library slice

With JDK 25 selected and Gradle dependencies provisioned, run from the project root.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder build/ceylon-language-slice.jar
~~~

The builder reads its pinned sources from the staged compiler JARs and uses
JDK 25 javac with empty class, source and module paths and annotation processing
disabled. It publishes the JAR after checking the native binding. Choose a
fresh output path. An existing destination is preserved. In Java code the same
build is available as `org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder.build(Path)`.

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
Use the original slice in the Ceylon linkage commands below.

## Link the slice to a Ceylon application

Build the slice as above and pass its local path to `compile.java` once
with `--language-runtime`. At runtime, include that same slice and the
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

The native `className` binding supports positional calls on checked Null
values and on the original Finished sentinel, including values narrowed to
`Finished` after pulling from an iterator. Broader representations such as
`className(0)` produce a located source diagnostic and exit 1. A missing
runtime option for a native `className` call also produces a located source
diagnostic. Invalid or conflicting runtime inputs exit 2. Failed compilation
publishes no application output.

The compiler checks the slice's class files, provenance record and licenses
against the reviewed M40 entry fingerprints. JAR entry order, timestamps
and compression can vary. Matching products were verified using Temurin
25.0.4.1 and independently using Temurin 25.0.3. A different JDK build is
accepted if its javac emits the same pinned class bytes. The runtime input is a single local JAR with this
inventory and without a manifest or multi-release entries. Keep it separate
from ordinary `--java-dependency` roots.

The equivalent API is the `JvmCompileOptions` constructor with entry point,
output directory, ordinary Java inputs and the runtime JAR path. Existing
constructors use the embedded-sentinel mode.
[Approved scope](../../specs/jvm-language-library-first-batch.md#m41--consume-the-library-through-the-public-compiler)
