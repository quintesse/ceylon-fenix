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
The separate JAR currently serves Java consumers. Explicit binding from a
Ceylon application is the next step. [Approved scope](../../specs/jvm-language-library-first-batch.md)
