# M136 typed catch and explicit throw

## 2026-11-23 dependency investigation

The [contract and Ceylon witness](../../specs/136-typed-catch-and-throw.md)
were investigated against M134 commit
`7ffe2fc5de9935a0f6ba5cdb54695b4fc90d429e` while M135 was in progress.
The prepared local CLI and Temurin 25.0.4.1+1 on Windows were used. The
probes below wrote to a fresh temporary directory. No Gradle suite ran for
this investigation.

### Checked source

With the spec's Ceylon example saved as `$probe/overflow.ceylon`, these
commands ran from the project root.

```powershell
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java "$probe/overflow.ceylon"
java --class-path 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/baseline" "$probe/overflow.ceylon"
```

The typechecker exited 0 and reported one successful source file. Application
compilation exited 1 at line 6, column 5 with
`Unsupported JVM scalar syntax: TryCatchStatement`. The output directory
was absent. In a separate frontend probe, a function throwing a stored
`Exception("saved")` and nested nominal catches also typechecked. Inspection
of the legacy JVM test fixture `compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/statement/trycatch/TryCatch.src`
found that a source catch of the root `Exception` maps to
`java.lang.Exception`. Choosing the precise concrete `OverflowException`
keeps that wider Java interoperability rule outside this milestone.

### Physical closure in both modes

The [native provenance](../../IMPORTS.md) records the adapted numeric exception
sources. The original checked Ceylon declaration has one defaulted String
parameter and extends `Exception(message)`. The selected existing Java
constructor takes one `java.lang.String`. The pinned parent uses only JDK
types. `LanguageRuntime.boxedPins()` already verifies both classfiles and
`NativeNumbers` verifies both packaged Java resources.

This independent Java witness exercised identity in the matching handler and
after an unmatched exception propagated to its caller.

```java
public class Witness {
    static void match(ceylon.language.OverflowException failure) {
        try {
            System.out.println("before");
            throw failure;
        } catch (ceylon.language.OverflowException caught) {
            System.out.println(caught == failure);
        }
    }
    static void miss(ArithmeticException failure) {
        try { throw failure; }
        catch (ceylon.language.OverflowException caught) { throw new AssertionError("wrong handler"); }
    }
    public static void main(String[] args) {
        match(new ceylon.language.OverflowException("saved"));
        var failure = new ArithmeticException("original");
        try { miss(failure); }
        catch (ArithmeticException caught) { System.out.println(caught == failure); }
    }
}
```

With that file saved as `$probe/Witness.java`, the following commands all
exited 0.

```powershell
$native = 'jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/numeric'
javac --release 25 -proc:none -d "$probe/embedded" "$native/Exception.java" "$native/OverflowException.java" "$probe/Witness.java"
java --limit-modules java.base -cp "$probe/embedded" Witness
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-integer "$probe/boxed.jar"
javap -cp "$probe/boxed.jar" ceylon.language.Exception ceylon.language.OverflowException
javac --release 25 -proc:none -cp "$probe/boxed.jar" -d "$probe/linked" "$probe/Witness.java"
java --limit-modules java.base -cp "$probe/linked;$probe/boxed.jar" Witness
```

Both processes printed `before`, `true` and `true` on separate lines with
empty stderr. Embedded javac produced exactly three classfiles, the witness
and the two exception owners. Linked javac produced only `Witness.class`.
`javap` confirmed the JVM parent chain and the String constructors. These
are runtime and frontend results. Production application lowering, packaging
and source-map checks belong to implementation validation.

## 2026-11-23 implementation and focused validation

The syntax pass admits the plain try shape with one explicit catch binding.
Checked lowering resolves the constructor, catch type and operand by the
language declaration, including import aliases. The concrete carrier remains
private to the admitted local, argument and catch positions. The generated
Java uses a typed catch and its delivered instance, with source-map entries
for both the throw and catch sites. Source throws use the emitter's existing
condition helper to keep the synthetic nonvoid epilogue reachable to javac.
The verified Integral assertion site retains its original lowering.

The compiler records concrete exception references at constructor, catch and
type positions. Exception demand stages the pinned subclass and its parent
with the license when they are absent from the selected language runtime.
Native numeric references still select their existing owners. Both exception
owners remain subject to the existing dependency collision checks. The language
sources and runtime inputs are unchanged. This milestone executes zero new
unchanged original library bodies.

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.typedCatch*' --tests '*JvmCompilerTest.unsupportedExceptionShapes*' --tests '*JavaInteropCompilerTest.typedCatch*' --tests '*GenericReferenceCompilerTest.completeOriginalNumericBodiesAndExactReferencesExecute' --tests '*LoopCompilerTest.integerRangeFailuresReachTheOriginalDemandedOperation' :cli:test --tests '*CompileCommandTest.typedOverflowCatch*' --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain --max-workers=4
~~~

All seven cases passed in 42.9885941 seconds with exit 0. The new JVM cases
exercise an alias, single evaluation of a constructor argument, fallthrough,
identity on catch and rethrow, exact source-map positions in an independently
named source, and located rejection before emission and publication. The Java
interop case verifies the unmatched failure is the caller's original object
and that the handler and later effects do not run. The relocated CLI compiles
the specification witness and runs it from embedded and boxed-linked class
directories and JARs. Their oracles require `before`, `true`, `done`, exit 0
and empty stderr. The class and JAR inventories check the two embedded
exception owners, their absence from the linked output, and the embedded
license. A Finished-only runtime also compiled and ran the same witness with
the exception owners embedded. Existing tests covered the original numeric,
Integral and range failure paths.

## 2026-11-23 completion validation

The frozen candidate passed all 598 fresh tests (62 CLI, 371 JVM, 165
checker) in 393.3071584 seconds with exit 0 and zero failures, errors or
skips. The command, reports and manifest are in the
[development feedback history](development-feedback.md#2026-11-23-m136-typed-catch-and-explicit-throw).

The specification witness was also built directly from
`build/m136/overflow.ceylon` and run through its generated entry point:

~~~powershell
$probe = 'build/m136'
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$probe/overflow-out" --entry run "$probe/overflow.ceylon"
java --limit-modules java.base --class-path "$probe/overflow-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Both commands exited 0. The program printed `before`, `true` and `done`
on separate lines with empty stderr. The generated Java has a typed
`ceylon.language.OverflowException` handler and the guarded explicit throw in
the nonvoid helper. `native-origins.tsv` lists `Exception` and
`OverflowException`. Outputs and logs are under `build/m136/`.

## 2026-11-23 independent review and closure

Independent review round 1 approved M136. The reviewer recomputed all 605
inputs against the frozen manifest, reused the matching 598-test run and
reproduced the production oracle. Independent staged CLI probes under
`build/m136-review-m01o5_es/` exercised overflow parameters in member
methods, returns and loop control in try and catch blocks, and a homonymous
source class with its own construction and behavior. A type-position-only
reference staged exactly the two exception owners. A native
`Integer.neighbour` failure produced `before`, `true` and `done` when
caught in both embedded and boxed-linked applications. A dependency defining
the reserved Java binary was rejected before publication.

Closure verified the staged inputs against the approved manifest. The user
authorized a local closure commit as part of the batch. M137 now exercises
the approved behavior through original lazy `Iterable.map`.
