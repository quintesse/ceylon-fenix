# JVM execution

Ceylon Fenix produces bounded JVM applications with JDK 25's ordinary Java
compiler. Parsing, checking, admission, lowering and publication remain distinct.
The checker accepts more constructs than the executable subset. Full Ceylon
source compatibility remains the goal; the current bounds are temporary.

Examples that build a historical runtime profile with a named `LanguageLibraryBuilder` flag describe M23 commit `6fa6c4d6`. See the [standalone native archive](jvm-language-library.md) and [M24 cutover record](../history/r4-gate-audit.md#2026-12-02-bootstrap-m24-baseline-dependency-and-witness-inventory) for the branch status.

## Compile, run and package

Run from the project root after provisioning build dependencies:

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/squares-app --entry run examples/jvm/squares.ceylon
java -cp build/squares-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/squares-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/squares-app/classes .
java -jar build/squares-app.jar
jdeps --print-module-deps build/squares-app.jar
~~~

Output is sum of squares: 55, true, -2 and -1 on separate lines. The application
needs only java.base. Choose a fresh output path for subsequent runs. Compilation
never replaces an existing destination, including one created during publication.
Output contains classes/, readable Java under src/, and source-map.tsv. Package
all generated classes together; no compiler JAR or .car archive is needed at runtime.

Use --source-root to derive packages from directories, supply all sources explicitly,
and select a packaged entry with --entry app::run. An entry is a shared,
parameterless void function. Repeat --java-dependency for local directories/JARs;
callers supply those same inputs at runtime. Dependencies are not bundled.
See [Java interop](java-interop.md). No automatic remote module lookup occurs.

Use `--language-runtime <slice.jar>` to link the standalone language-library
artifact for Finished and native `className` calls. The boxed variant also
supplies the Integer owner and accepts checked non-null Integer arguments to
`className`. [Build and link the language slice](jvm-language-library.md#link-the-slice-to-a-ceylon-application)

Status is 0 for success/help, 1 for source/admission errors, 2 for invalid
input/options or I/O, and 3 for internal/bootstrap failure. Diagnostics on stderr
use path:line:column: error|warning: message, 1-based UTF-16 positions, ? for
unknown positions and escaped terminal controls. Source failures publish no
application. Unexpected backend failures retain staging, sources, maps and
internal diagnostic details.

The API is CeylonJvmCompiler.compile(List<SourceUnit>, JvmCompileOptions) in
org.eclipse.ceylon.fenix.jvm, using EntryPoint and returning JvmCompileResult.
JvmCompileOptions(entry, output, JavaDependencyInputs) accepts explicit inputs;
the shorter constructor uses none. Inputs/results are snapshotted and frontend
models are invocation-local. There is no concurrent API guarantee.
Invalid inputs throw IllegalArgumentException, I/O throws IOException, and
unexpected failures propagate as internal exceptions. Failed source results
have no main class or artifacts.

### Run the upstream range application

Use the three verified local JARs from the
[upstream bootstrap build](../history/r4-gate-audit.md#2026-11-29-upstream-134-bootstrap).
Provision byte-for-byte copies of the supplied bootstrap JARs and set
`FENIX_BOOTSTRAP_LIB` to their directory. The compiler checks all three
archive hashes. The Ant commands document their origin. Archive timestamps
and generated manifest metadata can give a fresh build different hashes.
The language JAR is supplied as `--language-runtime` and its matching common
and model JARs as explicit `--java-dependency` inputs. The command accepts one
explicitly supplied, import-free `module.ceylon` whose name matches its
directory beneath `--source-root`. Application sources and the entry must
belong to that module.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$sources = 'cli/src/test/resources/programs/upstream-range'
$lib = $env:FENIX_BOOTSTRAP_LIB
$language = Join-Path $lib 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $lib 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $lib 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$runtime = "$language;$common;$model"
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $sources --entry demo::run --out build/upstream-range-app --language-runtime $language --java-dependency $common --java-dependency $model "$sources/demo/module.ceylon" "$sources/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-range-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-range-classes build/upstream-range-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-range-app.jar -C build/upstream-range-classes .
java -cp "build/upstream-range-app.jar;$runtime" org.eclipse.ceylon.fenix.generated.Program
~~~

The program prints `1`, `2`, `3`, `a`, `b`, and `c` on separate lines.
Its single checked loop calls the upstream Iterable and Iterator interfaces.
Range construction currently binds Integer and Character to the upstream
factory. Application output contains no language runtime classes.
The ordinary CLI suite requires these three JARs. Set `FENIX_BOOTSTRAP_LIB`
to their directory before running the suite. On Windows the test defaults
to `%LOCALAPPDATA%/ceylon-fenix/bootstrap/060c4faecb/lib`, which survives
Gradle clean. A missing bootstrap directory fails the execution case with
the provisioning instruction.

### Compile the upstream formatter consumer

Use the same three bootstrap JARs and variables as in the range example.
The unchanged `FormatterInputs.ceylon` source compiles as an independent
library. Its `span` method returns upstream `Range<Character>` and its
`cursor` method takes that range and returns upstream `Iterator<Character>`.

~~~powershell
$formatter = 'cli/src/test/resources/programs/language-slice/float-singleton'
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $formatter --out build/upstream-formatter-consumer.jar --language-runtime $language --java-dependency $common --java-dependency $model "$formatter/consumer/FormatterInputs.ceylon"
$observer = 'cli/src/test/resources/programs/upstream-range/FormatterUpstreamObserver.java'
New-Item -ItemType Directory build/upstream-formatter-observer
javac --release 25 -proc:none -cp "build/upstream-formatter-consumer.jar;$runtime" -d build/upstream-formatter-observer $observer
java --limit-modules java.base -Xverify:all -cp "build/upstream-formatter-observer;build/upstream-formatter-consumer.jar;$runtime" FormatterUpstreamObserver $language build/upstream-formatter-consumer.jar
~~~

The observer checks all nine original methods and obtains a genuine upstream
range and cursor for forward, reverse, supplementary and singleton ranges.
It also checks the canonical `Finished` singleton and Unicode overflow.

Retained Float formatter slices and mixed Float runtimes require
`FENIX_BOOTSTRAP_LIB` in the **executing** JVM's environment when a
Character range is first used. Keep those slices on the application
classpath. The range adapter verifies the three supplied archives and
loads their checked class bytes with the platform loader as parent,
so the upstream range uses its own language classes. The adapter gives
slice callers the local Iterable, Iterator, Character and Finished
values their existing ABI expects. A missing or modified archive fails
linkage. The registered runtime's separate public range family still uses
its registered Range and Span implementation for its existing callers.

### Pass empty and source-defined iterables

When an application passes a checked `Empty` into a supported upstream
`Iterable` parameter, the compiler uses the upstream empty singleton. An
`Empty` returned by a function is evaluated before this conversion. Empty
sequence operations such as `.size` or indexed lookup keep their existing
lowering.

With the same `$sources`, `$language`, `$common`, `$model`, and `$runtime`
variables from the upstream range example, supply the same-package
`iteration.ceylon` source and select its entry.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $sources --entry demo::runGeneral --out build/upstream-iteration-app --language-runtime $language --java-dependency $common --java-dependency $model "$sources/demo/module.ceylon" "$sources/demo/run.ceylon" "$sources/demo/iteration.ceylon"
New-Item -ItemType Directory build/upstream-iteration-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-iteration-classes build/upstream-iteration-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-iteration-app.jar -C build/upstream-iteration-classes .
java -cp "build/upstream-iteration-app.jar;$runtime" org.eclipse.ceylon.fenix.generated.Program
~~~

After the original six lines, the application prints `100`, `101`, `1`,
`7`, `11`, `2`, `7`, and `11`, each on its own line. Both empty values
finish without a loop body execution. The source-defined iterable and cursor
use the upstream protocol bases for concrete classes that directly satisfy
the supported Iterable or Iterator shapes. The class bodies still define
how each cursor opens, advances and finishes.

### Traverse a String as an Iterable of Character

Use the same `$language`, `$common`, `$model`, and `$runtime` variables from
the upstream range example. The application passes a String parameter to
both a direct String loop and a helper that takes `{Character*}`.

~~~powershell
$labels = 'cli/src/test/resources/programs/upstream-string'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $labels --entry demo::run --out build/upstream-string-app --language-runtime $language --java-dependency $common --java-dependency $model "$labels/demo/module.ceylon" "$labels/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-string-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-string-classes build/upstream-string-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-string-app.jar -C build/upstream-string-classes .
java -cp "build/upstream-string-app.jar;$runtime" org.eclipse.ceylon.fenix.generated.Program
~~~

After each `direct` or `iterable` marker, the program prints each character
on its own line. Each path prints five lines for `Fenix`, zero for the empty
String and three for `A😀B`. Both use the actual String iterator in the
supplied language JAR, which returns the emoji as a single Character.

### Count words in command-line arguments

Use PowerShell 7.3 or later and the same three bootstrap JARs and variables
from the upstream range example. Compile the Ceylon source once, then
compile and package the emitted Java with JDK 25.

~~~powershell
$words = 'cli/src/test/resources/programs/upstream-word-count'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $words --entry demo::run --out build/upstream-words-app --language-runtime $language --java-dependency $common --java-dependency $model "$words/demo/module.ceylon" "$words/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-words-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-words-classes build/upstream-words-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-words-app.jar -C build/upstream-words-classes .
$app = "build/upstream-words-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program ''
java -cp $app org.eclipse.ceylon.fenix.generated.Program '  one  two' 'A😀B' "three`tfour"
~~~

These launches print `0`, `0` and `5` respectively, one line per launch.
The generated main publishes its arguments to the upstream runtime before
entering Ceylon. The checked `process.arguments` value can pass through a
`String[]` local, parameter or result. Iteration preserves the order and
contents of the individual arguments, including empty strings, spaces, tabs
and supplementary Unicode characters.

### Tally command-line ballots

Use the same pinned runtime classpath and JDK 25 as the upstream range
example. Each argument is one ballot.

~~~powershell
$ballots = 'cli/src/test/resources/programs/upstream-ballot-tally'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $ballots --entry demo::run --out build/upstream-ballot-app --language-runtime $language --java-dependency $common --java-dependency $model "$ballots/demo/module.ceylon" "$ballots/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-ballot-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-ballot-classes build/upstream-ballot-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-ballot-app.jar -C build/upstream-ballot-classes .
$app = "build/upstream-ballot-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'red' 'blue' 'red'
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'two words' '' 'two words' '🙂' ''
~~~

The first launch prints no lines. The second prints `red=2` and `blue=1`.
The third prints `two words=2`, `=2` and `🙂=1`. The program prints one
complete line per key in the upstream map's iteration order.

### Count characters in command-line arguments

Use the JDK 25 compiler and the same three pinned upstream JARs as the range
example. Each argument is a separate input to the histogram.

~~~powershell
$histogram = 'cli/src/test/resources/programs/upstream-character-histogram'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $histogram --entry demo::run --out build/upstream-histogram-app --language-runtime $language --java-dependency $common --java-dependency $model "$histogram/demo/module.ceylon" "$histogram/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-histogram-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-histogram-classes build/upstream-histogram-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-histogram-app.jar -C build/upstream-histogram-classes .
$app = "build/upstream-histogram-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program ''
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'A🙂A🙂' ''
~~~

The first two launches print no lines. The third prints `A=2` and
`🙂=2` in the upstream map's iteration order. String iteration uses
Unicode code points, so each supplementary character is a single key.

### Look up selected ballot counts

Use the JDK 25 compiler and the same three pinned upstream JARs as the range
example. The application looks up `yes` and `no` in the upstream frequency
map and prints those counts in that order. Each absent choice prints zero.

~~~powershell
$lookup = 'cli/src/test/resources/programs/upstream-ballot-lookup'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $lookup --entry demo::run --out build/upstream-lookup-app --language-runtime $language --java-dependency $common --java-dependency $model "$lookup/demo/module.ceylon" "$lookup/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-lookup-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-lookup-classes build/upstream-lookup-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-lookup-app.jar -C build/upstream-lookup-classes .
$app = "build/upstream-lookup-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'yes' 'no' 'yes' 'undecided'
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'yes' '' '🙂'
~~~

The three launches print `0` then `0`, `2` then `1`, and `1` then `0`,
respectively. `counts[choice]` and `counts.get(choice)` both return `Integer?`
on the supported frequency maps, and `else` evaluates its fallback on a miss.

### Display excerpts from command-line arguments

Use PowerShell 7.3 or later, JDK 25 and the same three pinned upstream JARs
as the range example. The application skips the first code point of each
argument and prints up to two following code points, one per line.

~~~powershell
$excerpt = 'cli/src/test/resources/programs/upstream-character-excerpt'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $excerpt --entry demo::run --out build/upstream-excerpt-app --language-runtime $language --java-dependency $common --java-dependency $model "$excerpt/demo/module.ceylon" "$excerpt/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-excerpt-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-excerpt-classes build/upstream-excerpt-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-excerpt-app.jar -C build/upstream-excerpt-classes .
$app = "build/upstream-excerpt-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program ''
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'A🙂BC' '' 'xy'
~~~

The first two launches print no lines. The third prints `🙂`, `B` and `y`
in order. All three exit 0. The checked Character or Integer result of
upstream `Iterable.skip()` and `take()` can pass through a typed return, a
local and a helper parameter. Upstream iteration determines when the
source opens and how subsequent traversals behave.

### Count non-whitespace characters in command-line arguments

Use PowerShell 7.3 or later, JDK 25 and the same three pinned upstream JARs
as the range example. Each argument is one String. The application prints
the number of code points whose Ceylon `Character.whitespace` property is
false, including a zero for each empty argument.

~~~powershell
$count = 'cli/src/test/resources/programs/upstream-character-count'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $count --entry demo::run --out build/upstream-count-app --language-runtime $language --java-dependency $common --java-dependency $model "$count/demo/module.ceylon" "$count/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-count-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-count-classes build/upstream-count-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-count-app.jar -C build/upstream-count-classes .
$app = "build/upstream-count-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program ''
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'A🙂 B' '' "x`ty" '  '
~~~

All three launches exit 0. The first prints no lines, the second prints
`0`, and the third prints `3`, `0`, `2` and `0` in order. Checked
upstream `Iterable.count()` accepts a unary `Boolean(Character)` or
`Boolean(Integer)` predicate on the corresponding upstream receiver.
The inherited implementation calls the predicate once per element and
leaves it uncalled on an empty view. A source `actual count` on an
application class backed by the upstream Iterable also dispatches through
a typed Iterable helper.

### Display non-whitespace characters from command-line arguments

Use PowerShell 7.3 or later, JDK 25 and the same three pinned upstream JARs
as the range example. The application saves the filtered view of each
argument and prints its non-whitespace code points, one per line.

~~~powershell
$filter = 'cli/src/test/resources/programs/upstream-character-filter'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $filter --entry demo::run --out build/upstream-filter-app --language-runtime $language --java-dependency $common --java-dependency $model "$filter/demo/module.ceylon" "$filter/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-filter-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-filter-classes build/upstream-filter-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-filter-app.jar -C build/upstream-filter-classes .
$app = "build/upstream-filter-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program '' '  '
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'A🙂 B' '' "x`ty" '  '
~~~

All three launches exit 0. The first two print no lines. The third prints
`A`, `🙂`, `B`, `x` and `y` in order. Checked upstream `Iterable.filter()`
accepts a unary `Boolean(Character)` or `Boolean(Integer)` predicate on
the corresponding upstream receiver. The inherited implementation evaluates
the predicate during traversal and starts a fresh traversal on each iteration.
A source `actual filter` on an application class backed by the upstream
Iterable also dispatches through a typed Iterable helper.

### Display Unicode code point numbers from command-line arguments

Use PowerShell 7.3 or later, JDK 25 and the same three pinned upstream JARs
as the range example. The application saves the mapped view of each
argument and prints its Unicode code point numbers, one per line.

~~~powershell
$map = 'cli/src/test/resources/programs/upstream-character-map'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $map --entry demo::run --out build/upstream-map-app --language-runtime $language --java-dependency $common --java-dependency $model "$map/demo/module.ceylon" "$map/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-map-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-map-classes build/upstream-map-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-map-app.jar -C build/upstream-map-classes .
$app = "build/upstream-map-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program ''
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'A🙂' '' "x`ty"
~~~

All three launches exit 0. The first two print no lines. The third prints
`65`, `128578`, `120`, `9` and `121` in order. On a possibly empty
upstream iterable, the input and result of `Iterable.map<Result>()`
can each be Character or Integer. The inherited implementation calls the
mapper as the result is traversed.
A source `actual map` dispatches both on the source class and through a typed
Iterable helper.

### Checksum each command-line argument

Use PowerShell 7.3 or later, JDK 25 and the same three pinned upstream JARs
as the range example. The application folds each argument's Unicode code
points from seed `1` using `partial * 31 + letter.integer`.

~~~powershell
$fold = 'cli/src/test/resources/programs/upstream-character-fold'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $fold --entry demo::run --out build/upstream-fold-app --language-runtime $language --java-dependency $common --java-dependency $model "$fold/demo/module.ceylon" "$fold/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-fold-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-fold-classes build/upstream-fold-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-fold-app.jar -C build/upstream-fold-classes .
$app = "build/upstream-fold-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program ''
java -cp $app org.eclipse.ceylon.fenix.generated.Program 'AB' 'BA' '🙂' ''
~~~

All three launches exit 0. The first prints no lines, the second prints
`1`, and the third prints `3042`, `3072`, `128609` and `1` in order.
For `Iterable.fold(initial, accumulating)` on a possibly empty upstream
iterable, the element and accumulator can each be Character or Integer.
The seed has the checked accumulator type. The upstream implementation passes the partial
result first and the current element second, and returns the initial
value for an empty iterable. Source refinements dispatch through the
same slot, including calls on a subclass that inherits an actual.

### Count UTF-8 bytes in each command-line argument

The application maps each argument's Characters to Unicode code points,
maps those Integers to UTF-8 widths, and folds the widths from zero.
Use PowerShell 7.3 or later and the range example's three pinned JARs.

~~~powershell
$source = 'cli/src/test/resources/programs/upstream-utf8-byte-length'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $source --entry demo::run --out build/upstream-utf8-app --language-runtime $language --java-dependency $common --java-dependency $model "$source/demo/module.ceylon" "$source/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-utf8-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-utf8-classes build/upstream-utf8-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-utf8-app.jar -C build/upstream-utf8-classes .
$app = "build/upstream-utf8-app.jar;$runtime"
$PSNativeCommandArgumentPassing = 'Standard'
java -cp $app org.eclipse.ceylon.fenix.generated.Program
java -cp $app org.eclipse.ceylon.fenix.generated.Program '' 'A' 'é' '€' '🙂' 'Aé€🙂'
~~~

Both launches exit 0. The first prints no lines. The second prints
`0`, `1`, `2`, `3`, `4` and `10` on separate lines. The typed
`{Integer*}` helpers carry the mapped views between calls.

### Print the first square and the sum of squares in a range

The application maps each nonempty Integer range to a lazy view of its
squares. A `{Integer+}` helper takes the saved view, prints its first
value, then folds from zero and prints the sum. Use JDK 25 and the same
three pinned upstream JARs as the range example.

~~~powershell
$source = 'cli/src/test/resources/programs/upstream-nonempty-map-fold'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $source --entry demo::run --out build/upstream-squares-app --language-runtime $language --java-dependency $common --java-dependency $model "$source/demo/module.ceylon" "$source/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-squares-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-squares-classes build/upstream-squares-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-squares-app.jar -C build/upstream-squares-classes .
$app = "build/upstream-squares-app.jar;$runtime"
java -cp $app org.eclipse.ceylon.fenix.generated.Program
~~~

The launch exits 0 and prints `4`, `29`, `16`, `29`, `9` and `9` on
separate lines for `2..4`, `4..2` and `3..3`. On checked upstream
Character and Integer iterables, `map` preserves the receiver's
`Iterable` absent type. A `{Character+}` mapped to code points can
return `{Integer+}`. The checker rejects assigning a mapped
`{Integer*}` to `{Integer+}`. A nonempty Integer range can also call
`fold` directly, as in `(1..3).fold(0, add)`.

### Read the first item through one generic helper

`beginning<Element>({Element+} items)` reads `items.first`. The same
helper body receives the Integer range through `relay` and receives the
lazy mapped Character range directly. Use JDK 25 and the range example's
three pinned upstream JARs.

~~~powershell
$source = 'cli/src/test/resources/programs/upstream-generic-first'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $source --entry demo::run --out build/upstream-first-app --language-runtime $language --java-dependency $common --java-dependency $model "$source/demo/module.ceylon" "$source/demo/run.ceylon"
New-Item -ItemType Directory build/upstream-first-classes
javac --release 25 -proc:none -cp $runtime -d build/upstream-first-classes build/upstream-first-app/src/org/eclipse/ceylon/fenix/generated/Program.java
jar --create --file build/upstream-first-app.jar -C build/upstream-first-classes .
$app = "build/upstream-first-app.jar;$runtime"
java -Dfile.encoding=UTF-8 -cp $app org.eclipse.ceylon.fenix.generated.Program
~~~

The launch exits 0 and prints `4000000002`, `🙂` and `128578` on
separate lines. The mapper prints the character when `first` reads it.
A possibly empty `{Element*}` argument produces a type error at the
call to `beginning`.

## Compile and use a source library

Use the staged JDK 25 compiler from the project root. This example builds the
reviewed reference library and compiles a separate Java consumer against the
resulting JAR.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$fixture = 'cli/src/test/resources/programs/source-library'
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --out build/source-library.jar --source-root "$fixture/ceylon" "$fixture/ceylon/impl/Channel.ceylon" "$fixture/ceylon/api/Port.ceylon"
javac --release 25 -proc:none -cp build/source-library.jar -d build/source-library-consumer "$fixture/client/Consumer.java"
java --limit-modules java.base -cp 'build/source-library-consumer;build/source-library.jar' Consumer
~~~

The caller prints the [13-line oracle](../../cli/src/test/resources/programs/source-library/oracle.txt).
Choose a fresh output JAR for each compilation. Use `--library` with named
source packages and an explicit `--source-root`. Use `--entry` for an application.
The source library includes the first-access owners it emits. Use
`--language-runtime` in library mode to link a verified runtime for
[shared nullable Iterator](jvm-language-library.md#compile-independent-iterator-libraries).
Explicit `--java-dependency` inputs are validated for conflicts. The library
subset resolves source members and admitted language operations within the
supplied batch.

Java generic signatures preserve the checked type arguments. A library
refinement or expression can use Ceylon variance where the resulting
application also fits Java's invariant type arguments.

Shared source classes and interfaces keep their names and packages. Read-only
property `x` becomes `getX()`. Shared objects and stored values have a
source-qualified `x_` owner with static `get_()`. The defining loader owns
each once-only initializer and its published result or throwable. Inspect
the JAR's `META-INF/ceylon-fenix/` for the checked declaration map, source
provenance, generated Java and per-unit source maps.

The Java API is
`CeylonJvmCompiler.compileLibrary(List<SourceUnit>, JvmLibraryCompileOptions)`.
`new JvmLibraryCompileOptions(outputJar)` uses an empty explicit dependency
list. Supply `JavaDependencyInputs` in the two-argument constructor to
validate additional inputs. Supply the verified runtime JAR path as the third
argument for shared nullable Iterator linkage. A successful result has one artifact, the JAR,
and a null main class. The bounded source and binary contract is in
[spec 134](../../specs/134-source-libraries-and-reference-bridges.md).

## Current behavior

The specifications define the exact bounded contracts; tests are grouped by
current compiler behavior.

| Family and test owner | Implemented behavior |
| --- | --- |
| JvmCompilerTest — [003](../../specs/003-jvm-scalar-execution.md) | Integer/Boolean/String, functions, recursion, locals, assignment, if/while, lazy Boolean operators, Unicode/literals/templates |
| JavaInteropCompilerTest — [004](../../specs/004-java-interop.md), [005](../../specs/005-java-text-effects.md) | Explicit static Java utilities, long/boolean/String/void, effects, exceptions and linkage |
| NullableTextCompilerTest — [006](../../specs/006-nullable-text-results.md) | Optional/unchecked text transport, exists snapshots, mutation and post-guard views |
| LoopCompilerTest — [007](../../specs/007-bounded-loops.md) | Bounded literal spans, both directions, break/continue and nearest targets |
| ReferenceObjectCompilerTest — [008](../../specs/008-reference-objects.md), [020](../../specs/020-reference-identity.md), [021](../../specs/021-finished-singleton.md), [022](../../specs/022-comparison.md), [147](../../specs/147-exhaustive-singleton-switch-statements.md) | Construction, source references, virtual properties, reference identity, stateless singletons, enumerated bases and exhaustive singleton switch statements |
| InterfaceImplementationCompilerTest, InterfacePropertyCompilerTest — [009](../../specs/009-interface-implementations.md), [010](../../specs/010-interface-properties.md) | Inherited methods/getters, exact actual refinements and virtual dispatch on the original receiver |
| InterfaceChainCompilerTest — [011](../../specs/011-interface-chains.md) | Single-parent chains, lexical body owners and transitive reference transport |
| ConditionalExpressionCompilerTest — [012](../../specs/012-conditional-expressions.md), [148](../../specs/148-exhaustive-singleton-switch-expressions.md), [163](../../specs/163-optional-reference-expressions.md), [164](../../specs/164-exhaustive-type-case-switches.md) | Lazy conditional expressions, exhaustive singleton and type-case switches, text and optional source-reference defaulting, branch-local narrowing |
| GenericReferenceCompilerTest — [013](../../specs/013-generic-references.md) | Generic forwarding/containers, reference properties, covariant producers and result bridges |
| InstanceStateCompilerTest — [014](../../specs/014-instance-state.md) | Ordered initialization, private parameters/fields and owner mutation |
| InstanceStateCompilerTest and CompileCommandTest — [132](../../specs/132-first-access-top-level-values.md), [133](../../specs/133-first-access-top-level-objects.md) | First access for immutable top-level values and ordinary objects, loader ownership and retained failures |
| LanguageLibraryBuilderTest and CompileCommandTest — [134](../../specs/134-source-libraries-and-reference-bridges.md) | Entryless source JARs, generic reference bridges and separately compiled Java callers |
| JvmCompilerTest, JavaInteropCompilerTest and CompileCommandTest — [136](../../specs/136-typed-catch-and-throw.md) | Explicit OverflowException, matching catch, identity and unmatched Java failure propagation |
| CallableCompilerTest — [015](../../specs/015-callable-capture.md), [135](../../specs/135-shared-integer-capture.md), [141](../../specs/141-positional-default-arguments.md), [142](../../specs/142-named-specified-arguments.md) | Required callables, bound references, transitive capture, shared local Integer mutation, live owner state, positional defaults and ordered named arguments |
| GenericCallableCompilerTest — [016](../../specs/016-generic-callables.md) | Exact generic callback substitution, capture and required currying |
| OriginalNotCompilerTest, OriginalAndOrCompilerTest, TextPredicateCompilerTest — [017](../../specs/017-original-not.md), [018](../../specs/018-original-and-or.md), [019](../../specs/019-string-transport.md) | Unchanged original not/and/or bodies on non-null source references and String |

Integer operations use long wraparound, truncating division and signed remainder.
Literals are checked with exact arithmetic, including the immediate decimal
negative minimum. String equality compares values. Concatenation/templates retain
left-to-right effects and numeric grouping. Large text uses a fallback around Java
constant-pool/concat limits; a literal segment over 60000 modified-UTF-8 bytes
fails with a located diagnostic. Unicode/control/escaped text round-trips.

Direct `for` loops over a span operator use literal bounds within spec 007's
symmetric distance limit. Use a [saved integer span](#saved-integer-spans) for
dynamic endpoints and the original Span iterator.
Java text needs physical-presence proof before non-null consumption or entry into
an erased generic slot. Exists snapshots survive mutation of their source.
String transport uses existing String carriers and generic erasure; scalar
boxing, nullable actuals and wider callable variance remain separate decisions.

Interface chains have one parent; multiple class satisfactions need disjoint
ancestor chains. Diamonds/re-abstraction and general bridges remain outside the
boundary. Required callables can capture an eagerly initialized local
`variable Integer`, including an inferred Integer. The enclosing block and all
callables that capture the declaration share its current value. Each execution
of the declaration creates fresh storage, which a returned callable can retain.
Other mutable local types and late declarations remain outside capture support.
Public setters, inherited object shapes, defaulted and sequenced callable
arguments, and arbitrary callable storage remain open. Opaque generic values
cannot acquire scalar operations merely because their actual argument is String.

## Direct positional calls with defaults

In applications, ordinary non-generic top-level functions with one parameter
list can use trailing defaults for `Integer`, `Float`, `Byte`, `Boolean`
and non-null `String` value parameters. For example, calling
`total(4)` for `Integer total(Integer n, Integer limit = n + 1) => limit;`
returns `5`. The call evaluates the supplied positional arguments from left
to right, evaluates omitted defaults in formal order and then enters the
body. Each default can read earlier parameter values. An explicit argument
bypasses its default. A failure propagates before later expressions or the
body execute. [Spec 141](../../specs/141-positional-default-arguments.md)

## Direct calls with named arguments

The same top-level application functions accept named specified arguments,
including fully supplied calls and required-only declarations. Write
`total { n = 4; }` or `total { limit = 8; n = 4; }`. The call evaluates
supplied expressions in written order, evaluates omitted defaults in
parameter order, then enters the body. Named arguments use the same
argument types as positional calls. Duplicate names and missing required
arguments produce source checker diagnostics.
[Spec 142](../../specs/142-named-specified-arguments.md)

## Direct calls with listed Integer variadics

A non-generic top-level application function can declare a trailing
`Integer*` parameter after its required parameters. For
`Integer tally(Integer seed, Integer* values)`, `tally(10)`,
`tally(10, 2)`, and `tally(10, 2, 3)` supply empty, one-element and
two-element sequences. The compiler evaluates the supplied expressions
once, left to right, before entering the function. The body can traverse
the same saved sequence more than once.
[Spec 143](../../specs/143-listed-integer-variadic-calls.md)

Use a trailing `Integer+` parameter when at least one tail argument is
required. For `Integer head(Integer+ values) => values.first;`, `head(2)`
and `head(2, 3)` both return `2`. The body sees `values.first` as an
`Integer` and can traverse the sequence repeatedly. Calling `head()`
produces a located checker error for the missing nonempty tail.
[Spec 144](../../specs/144-listed-nonempty-integer-variadic-calls.md)

For a trailing `Integer*` parameter, an expression of checked type
`Integer[]` can be the final positional argument with a `*` prefix.
Given `Integer[] saved = {3, 4}.sequence();`, `tally(10, *saved)`
receives `3, 4`, and `tally(10, 2, *saved)` receives `2, 3, 4`.
All fixed arguments must be listed. The spread expression evaluates once,
after the fixed arguments and any listed tail elements. A spread without
a listed tail passes the saved sequence directly, including an empty
sequence. [Spec 145](../../specs/145-final-spread-integer-variadic-calls.md)

For a trailing `Integer+` parameter, the final spread can supply a
checked `[Integer+]` such as `[Integer+] sure = [2, 3];`.
`head(*sure)` returns `2`, and `head(4, *sure)` returns `4`. A listed
tail element also permits a final spread of a checked `Integer[]`,
including a saved empty sequence. A call with only a possibly empty
spread in the tail produces a located checker error.
[Spec 146](../../specs/146-nonempty-spread-and-variadic-batch-exit.md)

## Original predicates and text transport

The maintained caller combines generic boxes, callbacks, retained captures,
aliases and original predicate bodies:

~~~powershell
$src = 'jvm/src/test/resources/programs/text-predicates/candidate'
$out = Join-Path build ('text-predicates-' + [guid]::NewGuid().ToString('N'))
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $src --entry app::run --out $out "$src/app/run.ceylon"
java -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out/classes" .
java -jar "$out/app.jar"
~~~

Both launches match the [28-line oracle](../../jvm/src/test/resources/programs/text-predicates/candidate.expected.txt).
The suite also executes source-reference predicates and throwing/skipped callbacks.
Declaration identity, AST bindings and resource pins connect execution to the
unchanged originals. Sources, annotations and public library signatures remain
intact. Including the Comparison unit below, eight bodies from six complete
unchanged files execute within their admitted domains. Stored constructor
properties and empty initializers are counted separately.

Pins are verified even when unused. Named imports, including aliases, select
bodies; no-use emits none. User homonyms retain ordinary declarations and
annotation rules. Display paths cannot grant trust; colliding user paths carry
user: in maps. Layouts/calling conventions remain private to applications built
with this compiler.

## Source-object identity

`===` compares admitted source-class references, including stateless singletons,
or exact `Identifiable`
parameters of direct, non-generic, single-list top-level functions:

~~~ceylon
class Ticket() {}
Boolean same(Identifiable x, Identifiable y) => x === y;
shared void run() {
    value first = Ticket();
    print(same(first, first)); // true
    print(identical(first, Ticket())); // false
}
~~~

`identical` selects the complete unchanged original `identical.ceylon`; an alias
in a named import also selects it. Its original line 20 performs JVM reference
comparison through the ordinary call path. Operands and arguments evaluate once,
left to right. `identical(Ticket(), Stamp())` returns false for disjoint classes;
direct `Ticket() === Stamp()` retains the checker's empty-intersection error.
Strings fail semantic checking. Boolean identity is frontend-valid but its
primitive carrier receives a located backend rejection before emission.

The private Object parameter carrier accepts only checked source instances or
already proven parameters. Identifiable results, storage, members, generic or
callable positions, primitive boxing and native runtime identity remain outside
this scope.

## Stateless singletons and the original Finished

~~~ceylon
Finished end() => finished;
Finished other() => finished;
shared void run() {
    print(end().string);
    print(end() === other());
    print(identical(end(), other()));
}
~~~

The maintained caller appends these three operations to its original predicate
and reference-identity checks. Both launches print `finished`, `true`, `true` on
separate lines for the singleton check. A resolved value/type use or named
import of `Finished` or `finished`, including an import alias, selects the whole
original file. The getter executes the original line 21.

User declarations can define top-level singletons as the cases of an empty
abstract enumerated base, each extending the base directly with empty
initializer arguments. Each object's body permits supported member functions
and non-null computed scalar properties. The generated program initializes
each case lazily on first read. All callers in one generated application and
defining class loader share that instance. The scope of shared ownership
across applications and initialization with effects or cycles remains open.

Read `.string` explicitly to call a checked shortcut or explicit refinement.
A base-typed receiver requires the refinement on every case. Existing concrete
classes can supply a shortcut, an explicit computed getter or a shared actual
constructor parameter. Printing and interpolation accept non-null String,
Boolean, Integer, Float and Byte. Source iterators can return the original
Finished sentinel, and callers can narrow the result before reading a payload.
[Source streams](#source-streams)

## Comparison and inherited literal state

~~~ceylon
Comparison reverse(Comparison c) => c.reversed;
shared void run() {
    print(reverse(smaller).string);
    print(reverse(larger).string);
    print(reverse(equal).string);
    print(identical(reverse(equal), equal));
    print(reverse(reverse(smaller)) === smaller);
    print(reverse(larger) === larger);
}
~~~

This executes all three unchanged original getter bodies and prints `larger`,
`smaller`, `equal`, `true`, `true`, `false`. Named aliases and type-only uses of
Comparison or any case select the complete checked unit. In this Comparison-only
program Comparable stays a metadata dependency and is not emitted. The relocated CLI fixture is
`cli/src/test/resources/programs/comparison/run.ceylon`; compile it with the
same `cli/compile.java --out <new-directory> --entry run <file>` command above.

A source enumerated base may independently add one required immutable
`shared actual String string` initializer parameter refining Object.string,
and/or one shared formal immutable property with exactly that base type.
Each singleton supplies the parameter's one plain String literal and implements
the formal with a checked shortcut or explicit exact-result expression getter.
The base initializes a final field before lazy publication; getter bodies execute
on each read and may refer to sibling cases. Ordinary receivers evaluate once,
and skipped short-circuit branches stay unevaluated. Existing per-application,
per-defining-loader ownership continues to apply.

General super expressions (including interpolation and singleton reads),
defaulted parameters, extra base state/initializer statements, unrelated
reference getters and arbitrary class inheritance receive located unsupported
diagnostics before emission. Direct abstract construction and missing formal
implementations retain semantic errors. Print/templates still require scalars.
See [accepted spec 022](../../specs/022-comparison.md) for the exact boundary.

An exhaustive switch statement can select an exact admitted source enumerated
base or the original Comparison. Name each singleton once in a separate arm.
The selector runs once and the matching singleton selects one arm by identity.
The packaged Comparison fixture also runs `switch (read(c))` with an imported
case alias, printing `read` before each of `down`, `same` and `up`.
[Spec 147](../../specs/147-exhaustive-singleton-switch-statements.md)

The same exhaustive singleton cases can supply the value of a switch
expression with a non-null Integer, Boolean or String result. The selected
arm evaluates in place, so argument ordering and short-circuit behavior
are preserved. The packaged Comparison fixture prints the selector,
selected arm and result as three separate lines for each case.
[Spec 148](../../specs/148-exhaustive-singleton-switch-expressions.md)

An exhaustive type-case switch accepts a non-null union of two disjoint
alternatives from `Integer` and admitted concrete nongeneric source classes.
For a call such as `switch (read(flag))`, use `case (Integer)` and
`case (Label)`. The call runs once and selects one arm. On a named selector,
the checked case narrows that name inside the arm, so it can be used in
Integer arithmetic or as a source-class receiver. Switch expressions use
the same non-null Integer, Boolean and String result carriers.
[Spec 164](../../specs/164-exhaustive-type-case-switches.md)

## Original Comparable defaults

A concrete source class may directly satisfy `Comparable<Rank>` and implement
`shared actual Comparison compare(Rank other)`. It inherits the original
`largerThan`, `smallerThan`, `notSmallerThan` and `notLargerThan` methods.
Exact `Comparable<Rank>` views and closed bound references preserve virtual
refinement dispatch. Receiver and argument evaluate once, in that order.
The [exact runnable caller](../../cli/src/test/resources/programs/comparable/run.ceylon)
uses the ordinary compile command above and prints the
[required output](../../cli/src/test/resources/programs/comparable/expected.txt).

A renamed top-level `P<in T> given T satisfies P<T>` protocol has the same bounded
execution support when it has one formal reference-result method and Boolean
defaults, each with one required T input. Multiple independent concrete classes
may each directly satisfy their own exact application. The private JVM input
slot is Object; the concrete implementation recovers its proven source type
once at entry. This establishes no library ABI.

The complete pinned Comparable unit selects its Comparison execution dependency.
Comparison alone still omits Comparable. Cross-class satisfaction, native scalar
applications such as `Comparable<String>`, general constrained algorithms and
other input bridges receive located unsupported diagnostics before emission.
Named rank method calls and five binary comparison operators are supported.
For an admitted concrete K directly satisfying the original Comparable<K>, the
left operand may have type K or exact Comparable<K>; the right must have type K.
`<=>` calls compare and returns its canonical Comparison object. `<`, `>`, `<=`
and `>=` call smallerThan, largerThan, notLargerThan and notSmallerThan,
respectively, using virtual dispatch, including refinements.
Operands evaluate once, left before right; skipped Boolean branches stay lazy.
Integer and Float comparisons use their native scalar paths, including genuine
Comparison cases for three-way comparison. String relations, chained comparison syntax and broader constrained generic algorithms
remain outside this domain and receive located diagnostics before generation.
See [spec 023](../../specs/023-comparable.md) and
[spec 024](../../specs/024-comparison-operators.md).

## Original natural-order functions

Direct calls to `increasing`, `decreasing`, `smallest` and `largest` accept two
values of the exact same concrete, nongeneric source class K directly satisfying
the original `Comparable<K>`. Arguments evaluate once, left to right. The
comparators return the canonical Comparison from x.compare(y) or y.compare(x).
The extrema run the original self-inequality test, then lazily dispatch the
strict predicate on y, returning the exact chosen input reference and retaining
the first input on a tie. A genuine source Boolean equals(Object) refinement is
executed even for self-comparison; implicit Basic equality uses identity.

The [runnable fixture](../../cli/src/test/resources/programs/comparable/run.ceylon)
appends both [spec 025](../../specs/025-natural-order-functions.md) output blocks
to the named-call/operator examples. The ordinary compile, class-directory and
executable-JAR commands above apply. The compiler selects each requested owner from the intact multi-declaration
original file, or the sole method
from either extrema file; a named import alone selects its owner and genuine
Comparable/Comparison dependencies. Metadata selects no extra functions.

Same-shaped top-level functions with a single invariant T, exactly its recursive
Comparable<T> bound, two required T parameters and Comparison or T result use the
same lowering. Their own T operands admit <=>, <, > and !=; Boolean conditionals
may return that same T. Expression and block bodies use existing sequencing,
scalar effects and generic transport. Each declaration has one erased body.

Native String/Integer ordering keys, open-to-open constrained calls,
other constraint/signature shapes, open inclusive relations, arbitrary
Object operations, nested callable ordering and general reference conditionals
remain unsupported. Equality refinement admits only the exact genuine
Boolean equals(Object) signature on the bounded source-class domain; its Object
input cannot be inspected or transported. No hash/native runtime is imported.

## Projected comparators and closed generic function values

`byIncreasing<E,K>(project)` and `byDecreasing<E,K>(project)` capture an exact
`K(E)` projection once and return a retained `Comparison(E,E)` stage. Direct
calls may infer E and K. E is an admitted closed source reference/application
or non-null String; K is the same exact concrete original Comparable self type
accepted by the natural-order functions. The ascending body projects x then y;
the descending body projects y then x. Each calls the first key's virtual
compare once. Both caller arguments evaluate first, left to right; a failing
first projection prevents the second projection and comparison.

Same-shaped ordinary top-level two-list declarations work with either
`K project(E element)` or `K(E) project`, two invariant parameters E,K, and only
the genuine `given K satisfies Comparable<K>` constraint. Their final body
admits `<=>` on its own K; nested source lambdas gain no open ordering support.
Each declaration retains one ordinary erased implementation.

The unchanged `identity<T>(T argument)` returns the supplied reference or
non-null String. Inferred and explicit calls work, including closed containers.
Its intact functions.ceylon resource is checked and pinned in full; only
identity is executable. Its noop sibling remains unsupported.

An explicit complete reference such as `identity<Rank>`, `decreasing<Rank>` or
`byIncreasing<Row,Rank>` may be saved, forwarded, passed to an exact callback
consumer, and invoked. Admitted non-void generic top-level user functions work
as well. Type arguments must be transitively closed admitted transport types;
existing bounds are checked when the reference is created, even if unused.
Private adapters preserve the exact recursively substituted argument/result
signature, including nested callables, retained lists and source projections.
Boolean, `\Itrue` and `\Ifalse` remain distinct in these exact signatures,
even though their runtime values share the primitive Boolean representation.
Taking a reference executes no target body or factory. Open/contextually
inferred generic values, scalar actuals, generic members/constructors,
defaulted/sequenced/void targets and callable variance remain unsupported.

Named imports, aliases, references and direct uses select each original owner
independently. Plain and projected owners may coexist in their one checked
unit; metadata and unselected key/item algorithms add no execution dependencies.
Identity alone selects no Comparable/Comparison body. The integrated
[runnable fixture](../../cli/src/test/resources/programs/comparable/run.ceylon)
appends both exact [spec 026](../../specs/026-projected-comparators.md) traces to
the earlier comparison examples, using the ordinary class/JAR commands above.

## Validation

Use the [integrated suite](development-feedback.md) for every milestone. It
includes relocated source launchers, class-directory/JAR execution, java.base
inspection, explicit dependencies, processor isolation, corrupt bootstrap,
publication races and known defects. Historical milestone runners and standalone
infrastructure scripts are archival, with no required gate remaining.

Windows/Temurin JDK 25 is the exercised platform. OS-enforced network denial,
other platforms, general Java loading, named-module packaging, permanent library
ABI and full runtime/debugger integration remain unestablished.

## Listed comparator composition

The unchanged original `comparing` accepts individually listed callbacks and
returns an exact retained `Comparison(V,V)` callable. For example:

~~~ceylon
Comparison order(String x,String y) => equal;
shared void run() {
    value chain = comparing<String>(order, order);
    print(chain("left", "right").string);
    print(comparing<String>()("left", "right").string);
}
~~~

Each factory argument runs once, left to right. Invocation arguments run left
to right, including for an empty chain. Each invocation traverses from the first
callback and returns the first non-equal Comparison unchanged, or equal after
exhaustion. Callback exceptions propagate and skip later callbacks.

This bounded execution domain accepts closed non-null source-reference types,
applied source-reference types and String. Inference works when the checker
supplies such a closed type; empty factories need an explicit type argument.
Callback logical signatures must match exactly, including applied arguments and
projections. Variance-compatible wider callbacks are checked but unsupported
for execution. A reference to the variadic factory is also unsupported.

Ordinary top-level factories with the same two-list signature, one invariant or
`in` unconstrained type parameter and an ordinary block use the same lowering.
The listed parameter can only be traversed directly in the retained stage with
one immutable iterator. Optional exhaustion else, targeted break and continue
work, including nested range/while loops. Pack aliasing, member access, escape,
nested-lambda capture, arbitrary Iterable input, spreads and named arguments
remain unsupported. No runtime collection or Ceylon installation is required.
`!=` also works for genuine non-null original Comparison values and cases.

## Source-defined Numeric operations

Concrete nongeneric source classes can implement the unchanged original
`Numeric<Self>`, its `Invertible<Self>`/`Multiplicable<Self>` parents, or
`Summable<Self>` independently. Implement plus, negated, times and divided for
Numeric; the inherited original minus executes `this + -other`. An actual minus
override dispatches through both method and subtraction syntax. Exact ancestor
views retain the concrete self result, so ordinary calls/getters, closed bound
methods and operators can return it for further member access.

`+`, `-`, `*`, `/`, unary `-` and unary `+` bind to the checked original protocols.
Unary positive evaluates once and returns the same self value. Binary operations
evaluate left then right once; exceptions skip subsequent work. The receiver's
minus slot runs for subtraction, and its inherited body invokes the right
operand's negated getter before the left receiver's plus.

Original `plus<Self>(x,y)` requires Summable; original `times<Self>(x,y)` requires
Numeric. Direct calls may infer Self; function values require explicit fully
closed type arguments, for example `value multiply=times<Whole>;`. Ordinary
same-shaped constrained functions and renamed bounded self hierarchies also
execute. See the complete [example and contract](../../specs/028-numeric-hierarchy.md).

Native String generic witnesses, projected protocol views,
parameterized concrete witnesses, open function references, overlapping ancestor
diamonds and downstream Integral/Exponentiable protocols remain outside
this source-witness subset. The bounded native Integer/Float witnesses below
reuse the same original plus/times bodies; String concatenation retains its scalar path.

## Source-defined Number defaults

A concrete nongeneric class satisfying `Number<Self>` inherits both Numeric and
Comparable. Supply plus, negated, times, divided; Boolean positive/negative;
self-valued fractionalPart/wholePart; and self-valued timesInteger, plusInteger,
powerOfInteger with one Integer parameter. The unchanged original magnitude,
sign and compare bodies execute through virtual dispatch; exact Number/ancestor
views preserve their checked signatures. Compare binds subtraction once and
tests its actual result; a class compare override also governs operators and
Comparable's ordering defaults. Magnitude preserves receiver identity on its
nonnegative branch. See [the executable example](../../specs/029-number.md).

The bounded expression extension supports one simple immutable eager `let`
binding of an admitted non-null scalar/reference or proven self value, exact
owning-this self narrowing, fused lazy self `then`/`else` choices, and Boolean
`if` expressions returning original Comparison cases. Arbitrary reference
conditionals/unions, casts, multiple/destructured let bindings, optional reference
defaults for self type parameters and general recursive constraints remain outside this subset. Integer
and Float also support exact native Number views. [Numerical protocols and Byte](#numerical-protocols-and-byte)

## Optional source reference expressions

An `if` expression may join an exact concrete nongeneric source class
with null. An arm may also return that same optional type. To obtain an
exact reference, use `else` with a fallback of the present type.

~~~ceylon
class Label(shared String text) {}
Label? find(Boolean available, Label item) =>
    if (available) then item else null;
Label choose(Boolean available, Label item) =>
    find(available, item) else Label("fallback");
~~~

The optional expression runs once. A present result keeps the original
instance and skips the fallback. An absent result evaluates the fallback
once. The fallback may also be an admitted direct `Nothing` operation
such as a function that always throws. See [spec 163](../../specs/163-optional-reference-expressions.md).

## Practical Integer and Float

Exact non-null Integer and Float values use JVM long and double carriers in
ordinary scalar positions, source object state, typed callbacks, immutable
captures, conditional expressions, templates and printing. Float literals accept
the original checked grouped/exponent/magnitude forms. Literal overflow is a
located error; nonzero literal underflow to zero is a located warning with
successful compilation. Arithmetic may produce Infinity or NaN. JVM strings
preserve `-0.0`, `Infinity`, `-Infinity` and `NaN`.

Unary signs and `+ - * / ^` accept both same and mixed numeric operands; mixed
results are Float. Integer `%` is signed remainder; `.modulo` normalizes a positive
modulus. Equality is symmetric across numeric types and checks the original
strict ±2^53 Integer interval. Ordering accepts II or FF, with genuine original
Comparison cases for `<=>`; mixed ordering and mixed named arithmetic are checker
errors. NaN Boolean ordering is false and three-way comparison throws language
Exception. The [complete matrix](../../specs/030-practical-numbers.md) lists every
admitted property/method and the pinned JVM boundary outcomes.

Numeric mutable locals support `+= -= *= /=`, Integer `%=` and prefix/postfix
Integer `++ --`. Old value, RHS, operation and store occur once in that order;
exceptions skip the store. Private fields on the owning instance also support these updates under M31; public setters, other-receiver fields and index targets remain unsupported.
Original `Float.undefined`, `Float.infinite` and `Float.finite` execute their actual
Ceylon getter bodies. The genuine top-level `infinity` value supports named aliases.

Exact `Summable<N>`, `Invertible<N>`, `Multiplicable<N>` and `Numeric<N>` views
accept N=Integer or Float. Direct inferred/explicit plus/times, closed retained
references, required callbacks and same-shaped bounded functions use one original
body shared with source witnesses. Private per-application boxes implement the
selected virtual slots, including native subtraction. General generic scalar
transport (`Box<Integer>`, `identity<Float>`) and static reducers/parse/format
remain unsupported. A bounded union can carry distinct admitted numeric types.
Exact `Integer?` and `Float?` values support optional scalar transport and
positive `exists` narrowing. [Bounded heterogeneous unions](#reducing-exact-streams) ·
[Optional scalar transport](#element-access-and-search)

The [24-line application](../../specs/030-practical-numbers.md#acceptance-program)
compiles through the ordinary CLI commands above and runs as classes or a JAR
with only java.base. Packaged pinned native helpers and bounded genuine language
Exception, OverflowException and AssertionError counterparts accompany the product;
there is no compiler, Ceylon installation, sibling checkout or network requirement
at execution. Native source origins are recorded separately in `native-origins.tsv`;
`source-map.tsv` retains Ceylon call sites and selected original source bodies.

### Scalar assertions

An application can assert a list of scalar Boolean conditions and may add
a literal description before `assert`. The conditions run once in order.
On failure the original assertion class reports the condition source
text and the tested and untested statuses. Direct scalar comparisons
also report the captured operands. An embedded app carries the
assertion class when needed, and a verified boxed runtime can supply it.
[Spec 152](../../specs/152-ordered-scalar-boolean-assertions.md)

A single positive `assert (exists label = readLabel())` can bind a
checked `String?` input as `String` in an executable block. The checker
can also narrow an existing immutable name with `assert (exists label)`.
Following statements and admitted closures use the saved value.
[Spec 153](../../specs/153-exists-assertion-text-bindings.md)

One assertion can mix scalar Boolean conditions, positive `exists` on
exact checked `String?`, and positive `is Integer` on exact checked
`Integer|String`. A successful binding is available in later conditions
and following statements in the same block. The first failure stops
later conditions and statements.
[Spec 154](../../specs/154-ordered-mixed-assertion-conditions.md)

### Explicit throw and typed catch

An application can construct `OverflowException` or `AssertionError` with
one positional non-null String argument and throw that instance. An immutable
local, a required function parameter or a catch binding can carry it.
A plain `try` can use one explicit catch of either concrete type or
one catch for each type. A handler receives the original instance, so
`===` and rethrow preserve identity. A nonmatching failure or a throw
from a handler propagates past the sibling catch clauses. Catching
`AssertionError` retains the checker's warning about catch types
outside the Ceylon Exception hierarchy.
Use a checked import alias to spell the same catch type. An optional `finally`
block runs once as control leaves the protected block or its handler, including
when an unmatched or rethrown exception propagates. Code called by the cleanup
can fail and propagate its own exception. Returns in a nested lambda, control
targeting an inner loop and explicit throws caught inside the cleanup are
supported. A nested protected block inside the cleanup can use both exact
handlers. Resources, union and other catch types, bare throw and direct control
transfers out of the cleanup are outside this scope.
[Cleanup scope](../../specs/139-typed-catch-finally.md) ·
[Spec 165](../../specs/165-multiple-exact-catches.md)

The application uses the existing owners from a verified boxed Integer or
boxed Comparison runtime when supplied. In embedded and Finished-only modes,
the compiler stages the owners needed for the admitted failure type and the
language license. `OverflowException` uses its Ceylon Exception superclass.
`AssertionError` is an existing runtime class extending `java.lang.Error`.
[Spec 155](../../specs/155-exact-assertion-error-catch.md)

An application can also use `try { ... } finally { ... }` without a
catch. Cleanup runs once on fallthrough, return, loop transfer or
failure of the protected block. Nested cleanups run from the innermost
block outward. A failure raised during cleanup replaces a pending
transfer or failure. [Spec 156](../../specs/156-catchless-try-finally.md)

### Throwable transport and resource protocol calls

Both exact failure instances can flow through typed `Throwable` and
`Throwable?` parameters, results and locals. Use `exists` to obtain a
present value, then read `failure.cause` for its underlying cause, if any.
Values retain identity through both views.

Source classes can implement the original `Destroyable` and `Obtainable`
protocols and be passed as `Usable`. A direct call through either exact
protocol dispatches to its source implementation. The `destroy` and
`release` methods accept a nullable cause. The protocol interfaces
are private to the application, including when the failure classes
come from an explicit ordering runtime.
[Spec 166](../../specs/166-throwable-transport-and-resource-protocols.md)

### Single Destroyable resource

`try (lease = Lease(...)) { ... }` constructs one admitted source
Destroyable once. The protected block can read the immutable binding.
After successful acquisition, `destroy()` runs once with null on
normal completion or control transfer, and with the primary failure
on unwind. A distinct cleanup failure becomes suppressed when a
primary failure is pending. User catch and finally clauses see the
outcome after resource cleanup and also cover acquisition failure.
[Spec 167](../../specs/167-single-destroyable-resource.md)

### Single Obtainable resource

`try (lock) { ... }` can reuse a saved source Obtainable. The
expression runs once and `obtain()` runs before the protected
block. After a successful obtain, `release(Throwable?)` runs
on the same reference with the cleanup rules above. A failed
obtain skips the body and release, and can be caught by a user
handler around the statement.
[Spec 168](../../specs/168-single-obtainable-resource.md)

### Ordered resource lists

A resource list can contain direct Destroyable constructions followed
by at most one final Obtainable. Acquisition runs left to right, and
later initializers can refer to earlier immutable bindings. Only
successfully acquired resources clean up, in reverse order. If a
later constructor or obtain fails, earlier cleanup runs before user
catch and finally.
[Spec 169](../../specs/169-ordered-resource-lists.md)

The packaged R3 witness combines these resource paths with optional
reference selection and type-case switches. Its embedded and explicitly
linked launches share one output oracle under `java.base`.
[Fixture](../../cli/src/test/resources/programs/r3-resource-exit.ceylon) ·
[Closure audit](../history/r3-exit-audit.md)

## Numerical protocols and Byte

The approved [M31 contract](../../specs/031-numerical-protocols.md) is implemented.
Exact Ordinal, Enumerable, Integral, Exponentiable, Binary and Scalable applications
execute original defaults and source overrides. The exponent and scale factor may
be independent types. `s ** v` saves the factor before evaluating the vector and
calls its virtual scale once; the checked Integer factor for a Float scale uses
JVM widening. Named Float scale still requires a Float argument.

Binary supports complement, AND/OR, named xor, shifts, indexed bits, clear and flip.
An omitted set bit evaluates the original true default, including retained source,
view and native methods. A retained set also converts to a full-arity required
callback. Ordinary application functions have their own
[direct positional default rules](#direct-positional-calls-with-defaults).

Byte uses a signed JVM byte payload with low-eight-bit construction via `Byte(n)`
or `n.byte`. Its string, templates and print are unsigned; signed, unsigned and
hash retain the original JVM behavior. Arithmetic wraps; native bit indexes use
eight-bit bounds and shifts mask counts to three bits. Integer bit indexes use
64-bit bounds and shifts mask counts to six bits. Native Integer neighbour/offset
throw OverflowException on overflow, while successor/predecessor wrap. Byte
participates in Binary, Invertible/Summable and Enumerable/Ordinal, with its own
equality identity; it is not Number, Comparable or Integral.

Exact native Number/Comparable/Exponentiable views and Integer's Integral and
ordinal/bit views are supported as listed in the contract. Source Integral defaults
check positivity, remainder, sign and conditional addition in original order.
Nonpositive modulus renders that modulus once through its executable string
refinement before throwing language AssertionError. An inherited-only Object.string
witness is rejected even in unused code. Native Integer.modulo retains the approved
JVM zero/negative behavior. General fallback rendering remains outside the
execution boundary.

Compound arithmetic/bit updates and prefix/postfix ordinal updates work on mutable
locals and already writable private owner fields. They save the old value before
RHS evaluation and write once after normal return; a failure preserves successful
inner effects. This includes captured Integer locals. Public setters, index
stores, projected or widened protocol applications, infix `~`/`~=`, general collections and numeric
formatting remain outside this scope. Saved integer spans and measures have
their own [bounded collection operations](#bounded-integer-range-collections).

Exact `Byte?` values support M36's optional scalar transport and positive
`exists` narrowing. [Optional scalar transport](#element-access-and-search)

## Source streams

Named nongeneric source producers may satisfy exact `Iterator<E>` and
`Iterable<E,Null>` (`{E*}`) applications. E is Boolean, Integer, Float, Byte,
String, or a concrete admitted nongeneric source class. E can also be a normalized
union of up to two runtime-distinguishable admitted cases with optional Null.
An exact Null-only stream carries null payloads. The original formal
iterator/next slots dispatch to source actuals.
Null-only `coalesced`, `find` and `findLast` require a `Nothing` element
or callback input, which is outside the executable subset.
`for` evaluates its source once, acquires one iterator and calls next once per
attempt, including the terminating call. It preserves null elements, order,
identity, break/continue/return, exceptions and loop-else on normal exhaustion.
Factories may return fresh or shared iterators according to the source body.

The original top-level `any`, `every` and `count` execute their unchanged blocks.
The selected original Iterable defaults include `empty`, `size`, `each`,
`count`, `any`, `every`, `fold`, `filter`, `map`, `longerThan`, `shorterThan`,
`first`, `last`, `getFromFirst`, `find`, `findLast`, `coalesced`, `reduce`,
`defaultNullElements`, `sequence`, `select` and `collect`. Immutable sequences,
Empty and exact Iterable receivers also support lazy `take` and `skip`.
Calls and retained methods dispatch virtually. Inherited `size` calls the
class's `count` override. `each` accepts a required unary void callback and
predicate methods accept exact unary Boolean callbacks. `empty` performs a
single next call. `size` and `count` include null elements. `any` and `every`
stop at the decisive item.

Next results retain their checked `E|Finished` shape through parameters, returns,
locals, instance storage, immutable capture and exact callbacks. A null payload
is distinct from the genuine Finished singleton. `is Finished` / `!is Finished`
conditions support single-condition if/while narrowing, including binding form:

~~~ceylon
value cursor = source.iterator();
while (!is Finished item = cursor.next()) {
    print(item);
}
~~~

This print example assumes a printable non-null scalar E. Nullable payloads
support positive exists narrowing before their non-null use. These
conditions also work in existing scalar/text if expressions, with branch-local
payload recovery after the test. General reference/union conditional results
remain outside the executable result domain. The complete
[accepted example](../../specs/032-source-streams.md#acceptance-program) is also
maintained as [one shared fixture](../../jvm/src/test/resources/programs/streams/success.ceylon)
for API and isolated CLI classes/JAR tests using the commands above.

The full original checked Iterable/Category source remains intact, but the private
JVM layout includes only executable stream slots. Category values and other
Iterable members such as `contains` receive located unsupported execution
diagnostics even in unused user code. Object/Anything or Finished-overlapping
elements, projected applications, general element covariance and generic
producer classes remain outside this execution boundary. Source iterators are
responsible for returning `finished` on subsequent pulls after exhaustion.
[Nonempty streams](#nonempty-streams) also support same-element
widening.


### Exact generic member fold

`stream.fold<Integer>(0, (Integer total,Integer element)=>total+element)` executes
the unchanged original ordered left fold. Empty streams return the identical
initial argument. Null elements/accumulators are data; callback/iterator failures
propagate before another next. Closed result types are independent of E and use
the same stream domain, including the nullable forms. Singleton, Object/Anything,
Finished, protocol and generic-class result arguments remain
unsupported.

Shared members on admitted nongeneric source classes/interfaces may declare one
invariant implicit-bound T, one required list and explicit T result. Value and
unary/binary callback positions use T or a fixed closed domain type. T stays
opaque. Alpha-renamed actual refinements use the same virtual slot. Additional
or constrained type parameters, generic owners, generic forwarding and
curried/defaulted/sequenced lists remain unsupported. Exact original Iterable is
the existing owner exception.

Direct calls may infer R. Retained members require explicit complete arguments,
for example `value fold=stream.fold<Integer>;`, and save the receiver once. Exact
callable transport/capture works without stored-callable variance conversions.
Required callback declarations support functional and explicit Callable-value
spellings with the same checked signature. Inline callbacks keep exact input
positions and use the expected member result.
Unselected Iterable members such as `flatMap` receive unsupported diagnostics
even in unused user bodies. See
[spec 033](../../specs/033-stream-fold.md) for the bounded contract.


### Lazy filter and bounded comprehensions

`stream.filter((Integer n)=>n%2==1)` executes the unchanged original filter
comprehension. The compiler selects filter, fold, map and each length bound
when a call demands its body. The original select body also demands filter.
A retained
`value selecting=stream.filter;` saves the receiver once and dispatches to its
actual override when invoked, including through an exact Iterable view.

Brace comprehensions admit one value generator, one optional guard and one
yield. The guard can be Boolean, as in `{for(n in source()) if(n%2==0) n.string}`,
or a positive `exists` binding, as in
`{for(n in source()) if(exists present=checked(n)) present*10}`.
`if(exists n)` also narrows a nullable generator value directly. Source and
result element types are independent exact members of the stream domain above.
The result supports exact storage, parameters, return, immutable capture and
composition as a source for another stage. Direct mutable capture by the
comprehension is rejected.
Capturing an owner retains identity and reads its fields when the relevant
source, guard or yield expression executes.

Construction captures immutable locals/owner without evaluating the source.
Each iterator acquisition evaluates the source expression once and acquires
one underlying iterator. Each next pulls until an accepted element, evaluates
its yield once and returns it. There is no prefetch or exhaustion cache: an
explicit next after Finished calls the underlying next once again, with no
guard/yield. Null remains data and Finished is checked before payload recovery.
A presence guard evaluates its expression once per payload, including null,
and binds the present value for the yield only when the test succeeds.
Exceptions propagate from their original evaluation region.

Multiple generator or guard clauses, negated presence, arbitrary type-test
guards, condition lists, general protocol-valued yielded elements, comprehension
call arguments, open source elements in user producers and broader collection/runtime
support remain outside this boundary. Concrete admitted source references, including nullable references, retain their
domain even when the class itself satisfies Iterable. A nested producer may be
consumed to an admitted scalar/reference within a yield expression; yielding the
producer itself remains outside the logical element domain. String remains an
admitted scalar despite its language-level Iterable supertype. See [spec 034](../../specs/034-lazy-filter.md)
and the shared stream fixture for implemented traces and transport examples.

### Lazy map and length bounds

`stream.map((Integer n)=>n.string)` returns `{String*}` from an
`{Integer*}` receiver and `{String+}` from an `{Integer+}` receiver. The
original `map<Result>` keeps the input's Absent parameter and supports the
same closed element domain for source and result. Iterator acquisition and
each mapper invocation follow the lazy producer rules above. A mapped stream
can be traversed repeatedly or used by `filter`, `fold` and the other selected
defaults. Null results remain elements. A retained `stream.map<String>` saves
its receiver once and invokes the same virtual slot as a direct call. Exact
retained signatures support storage, argument passing, return and capture.
For a nullable mapped result, a direct or retained call can use an inline
mapper that always returns null, such as `stream.map<String?>((Integer n)=>null)`.

The [stateful map witness](../../specs/137-lazy-map-capture-and-throw.md)
updates a captured local Integer before calling a helper that throws on the
second input. The typed handler around traversal sees both completed updates.
The first mapped result is yielded, and traversal stops before pulling the
third input. The same trace runs from class directories and JARs in embedded
and boxed-linked mode.

A shared member on an admitted nongeneric class or interface can also declare
an exact result `{T*}` and one required callback `T(E)` with closed E. A bounded
comprehension can yield its own opaque T. Formal, default and actual methods use
the same exact refinement checks as `fold`. A stored callback must match the
closed logical signature. Stream arguments, results and `let` bindings preserve
their exact applications through the private JVM transport.

`stream.longerThan(length)` and `stream.shorterThan(length)` execute the original
blocks. `longerThan(-1)` and `shorterThan(0)` decide before acquiring an iterator.
Other bounds pull only until the result is known, including on infinite streams.
Null elements count toward the length and Finished ends the traversal. Direct
and retained bound methods dispatch to a source actual when present.
[Spec 035](../../specs/035-stream-map.md)

### Element access and search

`stream.first` pulls once. `stream.getFromFirst(index)` counts null elements and
returns at the matching index or on exhaustion. `stream.last` starts with a
virtual read of `first`, then traverses a fresh iterator to exhaustion. If that
traversal is empty, it returns the first result.

`stream.find(predicate)` returns the first matching present element.
`stream.findLast(predicate)` completes the traversal and returns the last match.
Both skip null elements and pass the exact non-null element type to the predicate.
A retained method such as `value find=stream.find;` saves its receiver once and
searches only when invoked. Methods and read-only getters dispatch through exact
source actuals.

An absent result is null. Exact `Boolean?`, `Integer?`, `Float?` and `Byte?`
values support storage, passing, return and positive `exists` narrowing. This
includes standalone source parameters and results, direct and exact retained
calls, and stream-access results. For an exact Integer stream, the following
prints its first element greater than 10 when one is present.

~~~ceylon
if (exists match=stream.find((Integer n)=>n>10)) {
    print(match);
}
~~~

In an `if` statement without else, `if (exists item=optional, predicate(item))`
evaluates the optional once and calls the predicate only after a present value
has been bound. [Spec 036](../../specs/036-stream-element-access.md)

### Coalescing nullable streams

`stream.coalesced` executes the unchanged original getter and yields the present
elements in order. On an exact `{Integer?*}` stream the result is `{Integer*}`.
For an already non-null exact stream the element type stays the same. Reading
the property evaluates its receiver once. A source actual runs at the read and
dispatches through concrete and exact Iterable receivers. The inherited getter
creates a lazy view that acquires its source iterator when traversed.

Element access exposes a single nullable element. Search passes only present
values to its predicate. Exact read-only `first` and `last` refinements can
use computed getters, eager fields or shared constructor parameters. Ordinary
callbacks such as `filter` and `fold` receive
the original nullable element. A mapper can produce null and a fold can accept
or return it with an exact nullable accumulator. The class-directory and JAR
example is in [spec 037](../../specs/037-stream-coalesced.md).


### Reducing exact streams

`stream.reduce<Result>(step)` invokes the unchanged original declaration
through an exact `{E*}` or `{E+}` view. The first payload seeds the accumulator,
including a null payload. A possibly-empty producer that exhausts on the
first pull returns null. A singleton returns its payload
without calling `step`. Each remaining element invokes
`Result step(Result|Element partial, Element next)` in order. The method returns
`Result|Element|Absent`, which simplifies to `Result|Element` for `{E+}`.
A retained method value such as `value reduce = stream.reduce<String>;`
applies the same exact signature and dispatches to an exact source refinement
when present. With an explicit nullable Result, either call form can take an
inline callback that always returns null and declares the exact input types.
If a declared nonempty producer exhausts on the first pull, the inherited
method raises `ceylon.language.AssertionError` with `iterable must be empty`,
including through a same-element `{E*}` reference.

Functions, callbacks and locals can carry a checked union of up to two
distinct admitted scalar or concrete source-reference cases, with optional
null. A single `is` or `!is` guard can test an exact case, evaluate the input
once and bind the narrowed value. The complement remains available in the other
branch. Element, Result and their combined accumulator and final result must
each fit the same two-case bound. [Spec 038](../../specs/038-heterogeneous-reduce.md) ·
[Spec 039](../../specs/039-listed-stream-defaults.md)

### Nonempty streams

~~~ceylon
{Integer?+} numbers() => {1, null, 3};
{Integer?+} pass({Integer?+} input) => input;
{Integer?*} widen({Integer?+} input) => input;

shared void run() {
    {Integer?+} exact = pass(numbers());
    {Integer?*} wide = widen(exact);
    for (item in wide) {
        if (exists item) { print(item); } else { print("null data"); }
    }
}
~~~

A positional brace literal has checked type `Iterable<E,Nothing>` (`{E+}`).
Exact parameters, results, locals, callable signatures and `for` traversal
carry that type. An exact same-element `{E*}` context accepts the producer by
reference, without opening an iterator. Element expressions run in list order
as each iterator is pulled. Creation and iterator acquisition evaluate no
element expressions. Each new iterator starts at the first position. Elements
can capture immutable locals and owning instances. Direct mutable local captures
receive a located backend diagnostic.

Source classes can satisfy `Iterable<E,Nothing>` and provide an exact
`Iterator<E>`. Read `first` on a listed or source producer as its
checked element type. The original getter opens one iterator and pulls
once. A null payload succeeds when `E` admits null. If the first pull
returns `finished` from a declared nonempty producer, the getter raises
`ceylon.language.AssertionError`, including through a same-element
`{E*}` reference. An exact source refinement of `first` dispatches
virtually.

The original `map` supports direct and explicitly closed retained calls on
exact nonempty streams. A mapper returning `String?` produces `{String?+}`,
and `sequence()` materializes it as `[String?+]`. When a nonempty source is
passed through a same-element `{E*}` reference, `map` and
`defaultNullElements` preserve its runtime nonempty guarantee. The original
`filter` and `coalesced` can produce empty streams.
[Approved nonempty stream scope](../../specs/jvm-nonempty-streams-next-batch.md) ·
[Nonempty map scope](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m58--preserve-nonempty-stream-projection)

### Materializing an Array

~~~ceylon
shared void run() {
    {Integer+} source = {3, 4};
    value saved = Array(source);
    print(saved.empty);
    print(saved.size);
    for (item in saved) { print(item); }
    for (item in saved) { print(item); }
}
~~~

The positional Array constructor takes one finite stream with the same
element type as the invariant Array result. This includes possibly empty
and nonempty producers and admits the existing scalar and concrete
reference payloads, including null where the element type permits it.
The constructor evaluates the argument once, opens one iterator and
drains it through the first `finished`. A source exception propagates
at construction time. Every later traversal reads the stored elements in
order with a fresh cursor. Source references retain their identity.

Use exact Array types with `empty`, `size`, `iterator()`, or a direct
`for` loop. An exhausted Array iterator continues to return `finished`.
The snapshot is private to the compiled application. It uses the linked
Finished singleton if a language-runtime JAR was supplied and the
application's singleton otherwise.
[Approved materialization scope](../../specs/jvm-sequence-next-batch.md#m47--eagerly-materialize-an-array-from-a-finite-stream)

### Immutable sequences

~~~ceylon
shared void run() {
    {Integer*} source = {3, 4};
    Integer[] values = Array(source).sequence();
    for (item in values) { print(item); }
    for (item in values) { print(item); }
    if (nonempty values) { print(values.first); }
}
~~~

`Array<E>.sequence()` returns the canonical `empty` when the Array is
empty. For a nonempty Array it makes a shallow copy of the backing
storage. The resulting sequence holds the same element references.
`[]` and `empty` denote the same object. The existing Finished singleton
terminates its iterator, including when the sequence was compiled against
an explicit language-runtime JAR.

An `E[]` result can be narrowed to `[E+]` with a `nonempty` guard. Both
sequence shapes pass to exact same-element `{E*}` consumers by reference.
The supported Iterable slots dispatch to the original sequence or empty
refinement on the actual receiver. Other existing producers keep their
own implementations at the same call sites. The reachable operations
and their owners are listed in the approved scope.
[Sequence refinement scope](../../specs/jvm-sequence-next-batch.md#m48-refinement-closure-approved-after-the-dispatch-probe)

Call `source.sequence()` to materialize an admitted Iterable directly.
The original inherited method opens one iterator and consumes the
stream through its first `finished`. Later traversals replay the
snapshot. A `{E+}` application returns `[E+]`, while a `{E*}`
application may return the canonical empty sequence. A null payload
still counts as one element. A source exception propagates at the
call, and a source declared nonempty that immediately returns
`finished` raises `ceylon.language.AssertionError` with
`nonempty stream has no elements`, including through a widened view.

A retained call such as `value freeze = source.sequence;` captures
its receiver once. Each invocation dispatches virtually. Calling
`sequence()` on an existing sequence returns that sequence through its
original refinement, including through a same-element Iterable alias.
[Inherited materialization scope](../../specs/jvm-sequence-next-batch.md#m49--run-the-unchanged-iterablesequence-body)

### Eager stream projection

`source.collect(mapper)` projects and materializes an admitted stream
before returning. The original Iterable implementation calls `map`
and `sequence()` virtually. A `{E+}` receiver yields `[Result+]` and a
`{E*}` receiver can yield the canonical empty sequence. Null results
occupy positions and replay reads the saved elements. A throwing mapper
fails the collect call at that element.

`value project = source.collect<String?>;` captures the receiver once.
`project(mapperFactory())` evaluates the factory at invocation. An empty
receiver still evaluates the factory and returns without invoking its
callback. Materialized ArraySequence and Empty use their original
collect refinements, including when passed to a `{E*}` parameter. Exact
Array uses its original List.collect path.
[Iterable.collect scope](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m59--original-iterablecollect)

Direct and retained collect calls on Subsequence and Reverse use the
original Sequence.collect body, including through direct typed
`{E*}` and `{E+}` helpers. The callback visits the elements once in
view order. The returned sequence replays the saved results.
[Sequence view scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)

### Materialized sequence access

Read a materialized sequence with an Integer key, using brackets, a direct
`get` call, or a retained method.

~~~ceylon
[Integer+] values = {4, 7}.sequence();
Integer first = values[0];
Integer? second = values.get(1);
value lookup = values.get;
Integer? missing = lookup(4294967296);
~~~

Brackets preserve the checker's precise type for the first element of a
nonempty sequence. The declared result of `get` on a sequence of Integer
is `Integer?`. Both forms return null for absent positions and preserve
stored nulls and object identity. They evaluate the receiver before the
key, with no traversal. Retaining `get` captures the receiver once.
Use `values.get(i) else -1` to supply an Integer fallback. The fallback
evaluates only when the lookup yields null.
[Indexed sequence scope](../../specs/jvm-indexed-selection-batch.md#m50--read-an-immutable-sequence-by-integer-index)

Read `values.lastIndex` as Integer on a definitely nonempty sequence
or as Integer? on a maybe-empty sequence. Exact Empty yields Null.
The same getter is available on inferred List results with a verified
materialized slice carrier.

`values.initial(length)` and `values.terminal(length)` return the
leading or trailing window. The original defaults evaluate
`length-1` and `size-length` using signed 64-bit Integer arithmetic,
then invoke the corresponding virtual slice. An ordinary nonpositive
length yields the canonical empty sequence. A window covering the
whole input returns that sequence. Both signed extremes cover the
whole input for a nonempty materialized sequence. Exact Empty returns
itself. A retained window method evaluates the receiver at capture
and the length expression at invocation.
[Sequence boundary and window scope](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m60--immutable-sequence-boundaries-and-one-ended-windows)

Use `values.firstIndexWhere(predicate)` or `values.lastIndexWhere(predicate)`
to find the matching index in the chosen direction. The original List loops
read each candidate through the virtual indexed getter, skip nulls, and stop
on the first successful predicate call. A miss returns null. Exact Empty
returns Null after evaluating the predicate expression and has a
Nothing-input callback. Retained queries capture the receiver once and
perform the search at invocation. A retained Empty query can be returned
with its checked `Null(Boolean(Nothing))` signature.
[Matching index scope](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m61--first-and-last-matching-index)

`values.indexesWhere(predicate)` yields matching indexes in ascending
order as a lazy Integer stream. Creating the stream evaluates the
receiver and predicate expression. Pulling the iterator reads the next
present elements and invokes the predicate until a match or Finished.
Each new iterator starts at index zero. Materialize with `sequence()`
to replay the saved indexes without running the predicate again.
Exact Empty evaluates the predicate expression and returns itself.
[Lazy matching indexes scope](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m62--lazy-matching-indexes)

`values.trimLeading(predicate)` and `values.trimTrailing(predicate)`
eagerly remove matching elements and nulls at the scanned edge.
The first present element for which the predicate returns false
stops the scan. Interior nulls remain in the saved sequence, whose
replay reads the stored elements. Exact Empty evaluates the
predicate expression and returns itself. A retained trim method
captures the receiver and performs the scan at invocation.
[One-sided trim scope](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m63--one-sided-eager-trim)

`values.trim(predicate)` searches from the leading edge and then the
trailing edge. Each search stops at the first present element for which
the predicate returns false. Exhausting either search produces Empty.
The same surviving element can reach the predicate once in each
direction. A stateful predicate can choose the final endpoints in
descending order, and the result follows that span order.
[Two-ended trim scope](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m64--two-ended-eager-trim)

`values.sort(compare)` eagerly orders an immutable sequence or admitted view using
a two-argument callback returning Comparison. Equal elements keep
their input order, and nullable elements reach the comparator as
values. On a view, the original Sequence method copies its elements
in traversal order before comparing any pair. The result uses a
fresh backing array for a nonempty input. The view and its owner
retain their order even if the comparator throws. Exact Empty evaluates
the comparator expression and returns itself. A retained method captures
the receiver once and accepts the comparator at invocation. Exact Empty
retains the checked
`[](Comparison(Nothing,Nothing))` signature.
An admitted view can also reach sort through `sequence()` in a
direct typed helper. [Sequence view sort scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)

### Subsequence views

The `rest` and `exceptLast` getters and the `sublist`, `sublistFrom` and
`sublistTo` methods can produce a view over an immutable sequence. A view
preserves element identity, can be traversed repeatedly, and returns itself
from `sequence()`. Pass views through immutable local bindings and direct
typed sequence helpers. Use sublist methods as direct calls. Span, window,
index search and trim methods can also be retained as callables.

~~~ceylon
value view = {9,0,4,0,8}.sequence().rest.exceptLast;
value descending = view[2..0];                   // 0, 4, 0
value beyondEnd = view[3..4];                    // 8, 0
value missing = view.sublist(3,4);               // []
value middle = view.trim((Integer n) => n == 0); // 4
~~~

Spans, measured slices, windows and trims return materialized sequences or
canonical Empty. The original `Subsequence.span` converts endpoints to
captured-owner indexes and calls that owner's `span`. Crossed endpoints can
select elements outside the visible view. `sublist` applies the owner's
sublist bounds instead. Index queries and predicate searches use the visible
view's zero-based indexes. Sort accepts the materialized slice results.
[Subsequence navigation scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)

### Reverse views

The `reversed` getter creates a view of a nonempty sequence. Reversing that
view returns its original owner. Empty returns itself from `reversed`.
The same typed transport, slices, windows, sublists, trims, index searches
and eager projection also accept a Reverse view.

~~~ceylon
value reversed = {1,2,3,4}.sequence().reversed;
value middle = reversed[1..2]; // 3, 2
value tail = reversed.rest;   // 3, 2, 1
~~~

The original `Reverse.span` translates both endpoints before slicing its
captured owner. A slice may therefore extend outside a captured Subsequence
where the original Subsequence clamping crosses the translated endpoints.
Sort accepts materialized slice and collect results.

### Eager selection

~~~ceylon
{Integer+} input = {1, 3, 2};
Integer[] saved = input.select((Integer item) => item > 1);
print(saved[1] else -1);
~~~

The original `Iterable.select` calls `filter` and then `sequence` on the
returned stream. With the inherited implementations, this evaluates the
predicate once per item in source order and completes traversal before
returning. The saved sequence can then be indexed and traversed again.
A selected null still occupies one position. A nonempty input can yield
an empty result.

A retained method captures its receiver once and performs selection on
each invocation. Dispatch honors source refinements of `select`,
`filter` and `sequence`. The exact Empty refinement evaluates the
callback argument and returns the canonical empty sequence without
invoking the predicate.
[Eager selection scope](../../specs/jvm-indexed-selection-batch.md#m51--execute-the-original-eager-iterableselect)

### Null replacement

~~~ceylon
{Integer?*} input = {1, null, 3};
{Integer|String*} output = input.defaultNullElements("missing");
~~~

The unchanged original `defaultNullElements` calls `map` virtually. The call
evaluates its receiver and then its non-null fallback once. The inherited map
uses that fallback on null payloads during traversal. For a retained method
write `value replace = input.defaultNullElements<String>;`. Exact source
refinements dispatch through the bound or direct call. The resulting element
type must fit the two-case bound. [Spec 039](../../specs/039-listed-stream-defaults.md)

### Saved integer spans

~~~ceylon
Range<Integer> bounds(Integer first, Integer last) => first..last;

shared void run() {
    value saved = bounds(3, 1);
    print(saved.first);
    print(saved.last);
    for (item in saved) { print(item); }
    for (item in saved) { print(item); }
}
~~~

Both loops print 3, 2, 1. The span operator evaluates the two `Integer`
endpoints once in source order. An exact `Range<Integer>` can flow through
immutable local declarations and direct typed top-level calls and returns.
It supports `first`, `last`, direct `iterator()` calls and `for` traversal.
Each iterator has independent state. Its original offset check can raise
`OverflowException` on a pull even when construction and endpoint reads
succeed. A singleton at either `Integer` limit finishes after yielding that
endpoint.

Direct literal-span loops retain their original JVM distance check.
[Approved scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)

### Saved integer measures

~~~ceylon
Range<Integer>|[] measures(Integer first, Integer length) => first:length;

shared void run() {
    value saved = measures(3, 2);
    if (nonempty saved) {
        print(saved.first);
        print(saved.last);
    }
    for (item in saved) { print(item); }
    for (item in saved) { print(item); }
}
~~~

The getter reads and both loops produce 3, 4. The measure operator evaluates
the start and length once in that order. Nonpositive lengths yield the
canonical empty sequence. Immutable locals and direct typed top-level
helpers can carry the exact `Range<Integer>|[]` union with either case
order. Saved integer spans also fit this union. Use `nonempty` or
`is Range<Integer>` to narrow before reading the two endpoints.
The complementary branch of an `is Empty` or `is []` guard can also
read the endpoints. The Boolean expression `!(saved is Empty)` checks
the same case without a new binding. Use `for` or a direct `iterator()`
call to traverse the union.

Each Measure cursor starts from the captured first value and uses the
native wrapping successor on subsequent pulls. At Integer maximum,
`max:1` yields maximum and finishes. `max:2` yields maximum and minimum
and finishes. Reading `.last` of `max:2` instead raises the original
native neighbour overflow. A measure stores its bounds without allocating
storage for each element.

### Bounded integer range collections

On a checked `Range<Integer>`, `size`, indexed reads, `reversed`, and
the four slicing operations `span`, `spanFrom`, `spanTo`, and `measure`
dispatch to the original Span or Measure implementation. For example,
`range[1..3]`, `range[1...]`, `range[...3]`, and `range[1:2]` call the
same slots as the corresponding methods. Narrow `Range<Integer>|[]`
before using these operations.

~~~ceylon
Integer[] read(Integer[] values) => values.sequence();
Comparison parity(Integer a, Integer b) => (a%2) <=> (b%2);

shared void run() {
    value range = 5:4;
    if (nonempty range) {
        value slice = read(range[0..2]);
        value reversed = slice.reversed;
        for (item in reversed) { print(item); }
        for (item in reversed.sort(parity)) { print(item); }
        for (item in slice) { print(item); }
    }
}
~~~

The three loops emit 7, 6, 5, then 6, 7, 5, then 5, 6, 7. The slice
retains its Measure storage. Reversal uses the inherited view and
stable sort copies the view into a new sequence. An admitted helper
can pass or return the range-backed sequence through its exact
sequence type. Raw Range values use an exact Range carrier.

Slicing retains the bounds and error timing of its original owner.
For example, a Measure of size greater than one raises its original
size assertion on `spanTo(0)`. Preparing a sort snapshot raises the
original overflow when the requested size cannot fit in a signed
32-bit integer.
[Approved scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)

## Fixed listed tuples

Listed tuple positions hold `Integer`, `String`, their union, and their nullable forms.
Items evaluate once in source order. Eager immutable locals and direct
top-level helpers can carry a checked fixed shape. Each supplied position
must be a subtype of the corresponding declared position.

~~~ceylon
[Integer, String?] pair([Integer, String?] input) => input;

void replay({Integer|String|Null*} items) {
    for (item in items) {
        if (is Integer item) { print(item); }
        else if (is String item) { print(item); }
        else { print("missing"); }
    }
}

shared void run() {
    value items = pair([7, null]);
    Integer head = items.first;
    [String?] tail = items.rest;
    Null missing = items[2];
    print(head);
    print(tail.first else "missing");
    replay(items);
    replay(items);
}
~~~

An integer literal index and `first` use the checked positional type.
A dynamic integer index takes the checked optional element type.
Negative and out-of-range indexes yield null. `last` uses the checked
element type, which may be a union. `rest` returns an immutable suffix
or the canonical Empty value for a singleton. Every iterator opens an
independent cursor and preserves null elements.

A fixed listed tuple widened to `Sequence`, `Sequential`, or `Iterable`
supports bounded reads or traversal through immutable locals and direct typed
helpers. General tuple slicing, append, callable capture and object storage
remain outside the executable subset.

### One final spread and withLeading

A tuple literal can end with one spread after one or more listed
positions. The tail can be a checked Tuple, Empty, or an admitted
Sequence or Sequential, including a materialized sequence, view, or
integer Range slice. The checker retains fixed positions and distinguishes
a possibly empty suffix (`[Head, Element*]`) from a nonempty suffix
(`[Head, Element+]`). Listed positions evaluate in order, followed by
the tail expression. `withLeading` evaluates the receiver before the
new head.

~~~ceylon
shared void run() {
    Integer[] tail = (3..5).spanFrom(0);
    [String, Integer*] packed = ["range", *tail];
    [Integer, Integer*] leading = packed.rest.withLeading(0);
    print(packed.first);
    for (item in leading) { print(item); }
}
~~~

The tuple keeps the terminal sequence. Spreading another Tuple copies
its listed positions into a fresh prefix and retains its terminal.
After the listed prefix is removed, `rest` exposes the retained
sequence. Recovered tails support reads, traversal and repacking through
immutable locals and direct typed helpers. Application calls have a separate
[spread rule for saved Integer sequences](#direct-calls-with-listed-integer-variadics).

[Approved scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)

### Nonempty sequence-to-tuple conversion

Call `tuple()` directly on an admitted nonempty sequence, sequence view or
Tuple. The checked type `[Element+]` guarantees at least one element and
preserves the receiver's element type, including any null case. Use a
`nonempty` guard before converting a possibly empty sequence such as an
integer Range slice. A raw Range and a retained reference to the conversion method are
outside this JVM subset.

~~~ceylon
shared void run() {
    [Integer+] converted = {7,8}.sequence().tuple();
    print(converted.first);
    for (item in converted.rest) { print(item); }
}
~~~

This prints `7` and `8` on separate lines. Conversion preserves element order,
null positions and reference identity. The receiver determines how the
converted tuple obtains its elements.

- An ArraySequence creates a new closed Tuple over its existing immutable backing array.
- The inherited Sequence implementation checks that the size fits a signed 32-bit
  length, then copies that many elements from one iterator in traversal order.
  Admitted views such as `reversed` use this path.
- A Tuple with the canonical Empty terminal returns itself. A Tuple with an open
  terminal creates a closed Tuple by copying the listed prefix and reading the
  terminal by index, using its size narrowed to a JVM `int`.

Callers can read the head, size and indexed elements, traverse the saved
`rest` repeatedly, or repack it with a final spread. Successive tails reach
the canonical Empty. Immutable locals, guards and direct helpers typed
`[Element+]` or `Element[]` preserve these uses. Passing a converted tail to
a wider `Iterable` helper, slicing it or reading its `exceptLast` property triggers
a JVM admission diagnostic. The example runs with embedded output and with
the explicitly linked boxed Integer slice. General tuple serialization and
a standalone Tuple runtime ABI remain open.
[Approved scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) ·
[M79 conversion tests and review](../history/milestone-79-tuple-conversion.md)

### Lazy chaining of integer streams

Call `chain()` directly on an admitted `Iterable` with matching
`Integer` or `Integer?` elements. Canonical Empty is also an operand.
The result traverses the left stream followed by the right stream,
preserving null positions and the checked absence type.

~~~ceylon
{Integer?*} together({Integer?*} left, {Integer?*} right)
    => left.chain(right);

shared void run() {
    value combined = together({1,null}, {null,3});
    for (item in combined) { print(item else -1); }
    for (item in { for (item in combined) item }) { print(item else -1); }
}
~~~

Each pass prints `1`, `-1`, `-1` and `3` on separate lines. Chaining
stores both operands. Opening a cursor opens the left stream. The first
Finished from the left opens the right stream and pulls its first
result. A canonical Empty receiver returns its argument unchanged.
Calling `[].chain([])` also returns the canonical Empty and retains
the checker's `{Nothing*}` result.

A chain result supports traversal, a direct `iterator()` or `chain()`
call, an existing single-generator comprehension, and transport through
immutable locals and direct typed parameters or results. The other
wrapper bodies, including `any`, `size` and `findLast`, receive a JVM
diagnostic when a chain can reach them.
[M80 implementation and validation](../history/milestone-80-lazy-iterable-chain.md)


### Appending and prepending saved sequences

Call `append()` or `prepend()` directly on admitted saved sequences with
matching Integer or nullable Integer elements. Canonical Empty is also an
operand. A nonempty receiver retains its checked nonempty result. A widened
`Element[]` helper retains the possible Empty case.

~~~ceylon
[Integer+] join([Integer+] left, Integer[] right) => left.append(right);
shared void run() {
    value joined = join({1,2}.sequence(), {3,4}.sequence());
    print(joined.size);
    for (item in joined) { print(item); }
}
~~~

This prints `4` followed by `1`, `2`, `3` and `4`. A join of two
nonempty sequences retains the inputs and traverses them in order.
Appending or prepending Empty on a nonempty receiver returns the receiver.
An Empty receiver returns its argument.

A saved join supports size, first, last, indexed lookup, repeated traversal,
direct iterator reads and further joins. Immutable locals and direct typed
sequence helpers carry these uses. Tuple values are outside prepend
and cannot be used as an append argument.
[M81 implementation and validation](../history/milestone-81-joined-sequences.md)

Use `sublist(from,to)` for an inclusive, clipped view of a saved join. The
same view can be reversed, held in an immutable local, or passed to a
direct typed sequence helper. Reversing a Reverse returns the sequence it
captured. The corresponding views over ordinary saved sequences work
through the same helpers.

~~~ceylon
Integer[] middle(Integer[] xs) => xs.sublist(1,2);
shared void run() {
    value xs = {1,2}.sequence().append({3,4}.sequence());
    value view = middle(xs).reversed;
    for (item in Array(view)) { print(item); }
    print(Array(xs.sublist(7,8)).size);
}
~~~

This prints `3`, `2` and `0`. The view defers element access until a read
or traversal. The Array constructor eagerly copies an admitted Integer
or nullable Integer view into an independent array.
[M86 implementation and validation](../history/milestone-86-joined-sequence-views.md)

For an inclusive span of a saved join, use `xs[from..to]` or
`xs.span(from,to)`. A span ending at the seam can return the left input
itself, and a span starting at the seam can return the right input.
A full descending span is a reverse view of the join. An interior span
copies the selected elements into a new sequence.

~~~ceylon
Integer[] cut(Integer[] xs, Integer from, Integer to) => xs[from..to];
shared void run() {
    value xs = {1,2}.sequence().append({3,4}.sequence());
    for (item in cut(xs,2,1)) { print(item); }
    for (item in xs.span(-4,1)) { print(item); }
    print(cut(xs,8,6).size);
}
~~~

This prints `3`, `2`, `1`, `2` and `0` on separate lines. A direct
typed helper can read the size or elements and traverse a saved result.
[M87 implementation and validation](../history/milestone-87-joined-sequence-spans.md)

Use `xs[...to]` or `xs.spanTo(to)` for a prefix and `xs[from...]` or
`xs.spanFrom(from)` for a suffix. Use `xs[from:length]` or
`xs.measure(from,length)` for a measured span. These forms accept
dynamic Integer bounds through direct typed helpers.

For the join of `{1,2}.sequence()` and `{3,4}.sequence()`, `xs[...1]`
and `xs[2...]` return the left and right sequences respectively.
`xs[1:2]` traverses `2`, `3`. A measured span with length zero or
less is empty. The original joined defaults retain the owner and
overflow behavior of the Sequence methods they call.
[M88 implementation and validation](../history/milestone-88-joined-directional-slices.md)


### Appending to a Tuple

Call `append()` on a supported fixed Tuple with an Empty or admitted
Integer sequence terminal. Pass a saved Integer or nullable Integer
sequence, or canonical Empty. The checker retains the head type and
may widen the tail element type.

~~~ceylon
shared void run() {
    value tail = {2,3}.sequence();
    value result = ["tag", *tail].append({4,5}.sequence());
    String head = result.first;
    print(head);
    for (item in result.rest) {
        if (is String item) { print(item); } else { print(item); }
    }
}
~~~

The result prints `tag`, `2`, `3`, `4` and `5`. With an Empty
terminal, native append checks the argument's size and copies the
prefix and iterator payloads into a fresh Tuple. Appending Empty
also creates a fresh Tuple. With a nonempty terminal, the Tuple
keeps its prefix and delegates append to that terminal. A direct
nonempty Integer sequence helper can receive an ordinary sequence
or a converted Tuple and dispatch to the physical owner.
[M82 implementation and validation](../history/milestone-82-native-tuple-append.md)
