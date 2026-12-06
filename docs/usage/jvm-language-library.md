# Use the Fenix-built JVM language runtime

The build compiles the language, common and model sources into three runtime
JARs. Supply those local outputs explicitly to compiler options and the JVM
classpath. [Build and run](jvm-execution.md#runtime-inputs)

The runtime provides boxed numeric values, numeric protocol defaults, Array
operations and language errors using the historical 1.3.4 calling convention.
The compiler distribution contains the compiler and its source-checking
bootstrap; application and source-library JARs contain the caller's code.

## Compile independent Callable libraries

Use the runtime variables from the range example and choose fresh output names.
The producer returns a closure that captures a nullable String. The separately
compiled consumer invokes it through the runtime's Callable interface. Compile
the Java observer against both output JARs and the supplied runtime.

~~~powershell
$fixture = 'cli/src/test/resources/programs/language-slice/public-callable'
$compiler = 'cli/build/parser/lib/*'
java -cp $compiler cli/compile.java --library --source-root $fixture --out build/producer.jar --language-runtime $language --java-dependency $common --java-dependency $model "$fixture/producer/Producer.ceylon"
java -cp $compiler cli/compile.java --library --source-root $fixture --out build/consumer.jar --language-runtime $language --java-dependency $common --java-dependency $model "$fixture/cycle/Cycle.ceylon"
$classPath = "build/producer.jar;build/consumer.jar;$runtime"
javac --release 25 -proc:none -cp $classPath -d build/callable-observer "$fixture/ObserveCallableContracts.java"
java -Xverify:all -cp "build/callable-observer;$classPath" ObserveCallableContracts $language build/consumer.jar build/producer.jar
~~~

The observer checks the defining JARs, reference and null transport, Boolean
callback results, sequence dispatch and propagation of the original callback
failure. It prints `original native Callable descriptors preserve real sequence
inheritance and dispatch`.

The public JVM `Iterator` and `Iterable` signatures use
`ceylon.language.String` for text elements. `Iterator.next()` transports those
boxes, data null and the historical `Finished` singleton through its erased
result. Direct String parameters and results on ordinary source-library
methods use `java.lang.String`.

The former Fenix-built archive and its profiles are documented in the
historical cutover record.
