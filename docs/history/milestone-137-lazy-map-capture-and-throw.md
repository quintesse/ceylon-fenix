# M137 shared capture and typed failure in original lazy map

## 2026-11-23 investigation and implementor handoff

The [capstone spec](../../specs/137-lazy-map-capture-and-throw.md)
records the exact Ceylon witness and expected six-line trace. Probes used
the staged M134 application compiler from commit
`7ffe2fc5de9935a0f6ba5cdb54695b4fc90d429e` on Windows with Temurin
25.0.4.1+1 while M135 was being implemented. They used the existing local
staging directory and wrote to `build/m137-investigation-7ffe2fc/`.

~~~powershell
$probe = 'build/m137-investigation-7ffe2fc'
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java "$probe/capstone.ceylon"
java --class-path 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/capstone-out" "$probe/capstone.ceylon"
~~~

The source checker exited 0. Application compilation exited 1 at line 19,
column 5 with `Unsupported JVM scalar syntax: TryCatchStatement`. The
requested output directory was absent. The capstone trace remains an
acceptance oracle until both prerequisite milestones are implemented.

### Executed lazy traversal control

The following control retained the exact listed source, original map
application and effectful consumption. It used a loop break on result
21 to exercise the same traversal prefix on M134.

~~~ceylon
Integer pull(Integer item) {
    print("pull ``item``");
    return item;
}
shared void run() {
    {Integer*} source = { pull(10), pull(20), pull(30) };
    value mapped = source.map<Integer>((Integer item) {
        print("map ``item``");
        return item + 1;
    });
    print("mapped");
    for (result in mapped) {
        if (result == 21) { break; }
        print("yield ``result``");
    }
    print("after");
}
~~~

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/control-out" "$probe/control.ceylon"
java --limit-modules java.base --class-path "$probe/control-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Both commands exited 0. The program printed `mapped`, `pull 10`,
`map 10`, `yield 11`, `pull 20`, `map 20` and `after` on separate lines.
The published source map contained rows attributed to the pinned
`org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon`,
line 409. Its observed SHA-256 was
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`,
matching `VerifiedStreamUnit.RESOURCES`. The selected original comprehension
is `{ for (elem in this) collecting(elem) }`.

### Implementation and validation

1. After M135 and M136 close, run the exact witness against the resulting
   staged compiler. Investigate the first failing behavior if the callback
   adapter, expression sequencing or throw/catch placement loses an effect.
   Reuse the existing checked map and required-callable paths.
2. Add the source and oracle to `jvm/src/test/resources/programs/streams/`
   for the existing shared stream fixture setup. Reuse
   `CompileCommandTest.assertStreamExitRunsInClassesAndJars`, which already
   exercises real production CLI compilation, a standalone embedded
   executable JAR and both linked executions with the explicit boxed
   runtime. From the same test, inspect the published source map for the
   pinned map body. Existing stream compiler tests exercise its IR shape.
3. Use the affected test for focused feedback. Freeze inputs, run one
   timed integrated completion command per the [development guide](../usage/development-feedback.md),
   and record fresh totals, elapsed time, coverage change and review inputs.
   Reassess the R3 prerequisites against the [library reuse roadmap](../../specs/language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)
   after the batch's final observable result.

## 2026-11-23 implementation and focused validation

The exact capstone witness already compiled on M136 commit
`16ab12bce85b46defe0507fee7590005786f5cc6`. With the specification source
copied to `build/m137/capstone.ceylon`, the following commands exited 0:

~~~powershell
$probe = 'build/m137'
java --class-path 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/baseline-out" "$probe/capstone.ceylon"
java --limit-modules java.base --class-path "$probe/baseline-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The application emitted the six specified stdout lines and empty stderr.
`source-map.tsv` recorded the original `Iterable.ceylon` yield at `409:37`.
M137 therefore adds the exact witness and stdout oracle to the shared stream
fixtures and verifies the composition in the packaged CLI suite.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars' --offline --console=plain --max-workers=4
~~~

The focused case passed in 12.2222704 seconds with exit 0. It compiled the
same fixture in embedded and boxed-linked modes, ran both class directories
and both JARs, and ran the linked executable JAR with an explicit manifest
runtime path. Every run used `--limit-modules java.base` and checked exit 0,
the six-line stdout oracle and empty stderr. Both published source maps
contain the pinned resource path and `409:37` for the original map yield.

## 2026-11-23 completion validation

The frozen candidate passed 599 fresh tests (63 CLI, 371 JVM, 165 checker)
in 499.1767099 seconds with exit 0 and zero failures, errors or skips.
The new packaged regression passed with all 598 baseline test identifiers
retained. The command, report locations and 607-input manifest are in the
[development feedback history](development-feedback.md#2026-11-23-m137-shared-capture-and-typed-failure-in-original-lazy-map).
The pinned `Iterable.ceylon` resource matched SHA-256
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.

## 2026-11-23 R3 reassessment

The batch demonstrates that a required callback can retain a mutable local
Integer, update it during traversal of the original lazy map body, and
transfer control to a typed handler with both completed updates visible.
The matched trace covers construction, first yield, failure on the second
input, and continuation after the handler in embedded and linked products.
This is a newly verified composition of an already executable original
library body.

The wider [R3 exit](../../specs/language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)
remains open. Capture beyond eagerly initialized Integer locals, defaulted
and variadic calls, broader exception types and resource lifetime remain
separate capabilities. The capstone uses Integer elements. A combined
record and nullable-element witness with the same failure behavior remains
future work. Separate library closure and ABI work remains on the roadmap.

## 2026-11-23 independent review and batch closure

Independent review round 1 approved M137. The reviewer matched all 607
inputs and reused the 599-test completion run. The witness and oracle
matched the specification byte for byte. Using a relocated compiler with
an empty home, the reviewer reproduced all six lines with exit 0 and empty
stderr in five launches. The launches covered embedded classes and an
executable JAR, boxed-linked classes, a linked plain JAR with an explicit
classpath, and a linked executable JAR with a manifest classpath. The
commands' outputs and packaged artifacts are in `build/m137-review-4mc07d8t/`.

The reviewer verified that the pinned `Iterable.ceylon:409:37` maps to the
generated callback invocation and that its resource hash matches the pin.
The embedded application contains the two exception classfiles. The linked
application obtains both exception owners and boxed Integer from the
verified boxed runtime.

Closure verified the staged inputs against the approved manifest. The user's
batch authorization covers one local commit per milestone. M135–M137 close
with the packaged lazy traversal witness and the bounded R3 reassessment
above.
