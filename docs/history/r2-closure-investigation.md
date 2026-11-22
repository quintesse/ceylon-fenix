# R2 gate investigation, 2026-11-22

Planning baseline `b1e3d2e2e68f43e2d0196b60dff62b8299a11ba5`, closed M126. Windows, Temurin `25.0.4.1+1-LTS`, Gradle 9.2.1. The [proposed roadmap](../../specs/r2-closure-roadmap.md) keeps R2 open. No compiler code, build inputs or maintained test fixtures changed in this investigation. The full suite was not run.

## Independent proposal review, 2026-11-22

Round 1 approved the revised planning proposal for user decision. The review
checked the original R2 gates, current lowering and the pinned concrete
input/result refinement fixture. Clarifications made during review require a
concrete input-forwarding classfile oracle, explicit closed method actuals in
the first generic-owner milestone, and separate cycle and ordinary-failure
tests for initialization. The proposal also records the superclass scope,
conditional hierarchy dependencies and the existing validation budget.

This is approval of the investigation and proposed route. R2 remains open and
implementation awaits user approval. The reviewer inspected sources and fixtures,
ran no suite and made no changes to production code.

## User approval, 2026-11-22

The user approved A–C as M127–M129, with independent review and one local
commit after each milestone meets its acceptance criteria. Reassess D–G after
M129. The [M127 contract](../../specs/127-reference-refinement-bridges.md)
defines the first application-layout increment.

## Observations from staged production entry points

The three-source success program passed the source-only checker and staged compiler, then ran in a separate `java.base`-limited JVM with only its application class directory. Stdout, one item per line, was `init, label, label, label, label, label`. Exit was 0 with empty stderr. It establishes:

- `Box<Label>` with a once-only instance initializer, read by inherited `Source<Named>.read()` and through the formal getter.
- Two virtual results of a nongeneric concrete `Fixed` viewed as `Source<Named>`. `javap -p -s -v` on the implementing class showed two public concrete methods returning the generated Label type, and two additional methods with descriptor `()Ljava/lang/Object;` and flags `0x1041 ACC_PUBLIC, ACC_BRIDGE, ACC_SYNTHETIC`. Each bridge invokes its own concrete result slot. The JVM generated class names below are observations from this run.
- An explicit generic method call `p.relay<Label>(l)` through a nongeneric interface to an alpha-renamed actual. This does not test that method on a generic owner.

Eight independent declarations and an empty entry passed as one nine-file batch through `cli/typecheck.java`. A combined compile stopped at the syntax prepass on `ObjectDefinition`. Compiling each declaration with the same entry isolated the other backend limits. All eight isolated invocations returned **1**, produced a located source diagnostic, and left the requested output directory absent.

| Package suffix | Source line/column and observed JVM diagnostic |
| --- | --- |
| arg | 1:100, parameter-carrier refinements require unsupported bridge adaptation |
| result | 1:157 and 1:191, refinement signatures must be equal after parent substitution (getter and method) |
| variance | 1:1, only invariant class/function parameters and invariant/out interface parameters are executable |
| owner | 1:29, function requires an explicit admitted result, required lists, no constraints, and no generic/curried members |
| superclass | 1:44, concrete objects require one positional initializer and no inheritance |
| object | 1:1, unsupported JVM scalar syntax `ObjectDefinition` |
| enumobj | 1:59, singletons require empty initialization and only computed properties or methods |
| global | 1:44, only top-level functions and admitted reference declarations are executable |

The current default `LanguageLibraryBuilder` built a fresh ordinary JAR, exit 0. `jar tf` found 10 classes and three non-class entries. `javap` showed `Finished.getString():String`, `finished_.get_():Finished` and its String getter. There was no generic reference bridge owner in that inventory. Application `Program$$t5` contained real synthetic bridges but is private to that application.

Staging freshness was checked with `.\gradlew.bat :cli:prepareCompiler --offline --console=plain`. Exit 0, all 15 actionable tasks up to date. Staged JVM JAR SHA-256 was `cabf576b3386399b44555936b91139df6fa9b8cdaca13870783d8d050636e5a8`. This checks Gradle's incremental stage state, without a clean rebuild. All probe sources, outputs and temporary drivers were confined to ignored `build/r2-investigate-597e3145`. A first negative run used the reserved package segment `object` and returned CLI input status 2. The valid `caseobject` replay above supplies the backend evidence.

## Reproduce the staged observations

Run the staging command above at the project root, then run this Python 3 snippet from the same directory. It creates a fresh directory under `build`. Each `run` call uses the normal staged command; no semantic or emission test seam is involved. The `javap` binding name is specific to this declaration/input order.

```python
from pathlib import Path
import subprocess
import tempfile

root = Path(tempfile.mkdtemp(prefix="r2-investigate-", dir="build"))
cli = ["java", "-cp", "cli/build/parser/lib/*"]
positive = {
    "api/Contracts": """shared interface Named {shared formal String text;}
shared interface Source<out T> {shared formal T item; shared default T read()=>item;}
shared interface Pass {shared formal T relay<T>(T x);}""",
    "impl/Boxes": """import api { Named, Source, Pass }
shared class Label(shared actual String text) satisfies Named {}
shared class Box<T>(shared actual T item) satisfies Source<T> {print("init");}
shared class Fixed(shared actual Label item) satisfies Source<Label> {shared actual Label read()=>item;}
shared class Relay() satisfies Pass {shared actual X relay<X>(X x)=>x;}""",
    "app/run": """import api { Named, Source, Pass }
import impl { Label, Box, Fixed, Relay }
shared void run() {
    value l=Label("label"); Source<Named> b=Box<Label>(l);
    print(b.read().text); print(b.item.text);
    Source<Named> f=Fixed(l); print(f.read().text); print(f.item.text);
    Pass p=Relay(); print(p.relay<Label>(l).text);
}""",
}
negative = {
    "arg": "class Label(){} interface Put<T>{shared formal void put(T x);} class Writer() satisfies Put<Label>{shared actual void put(Label x){}}",
    "result": "interface Named{} class Label() satisfies Named{} interface Source<out T>{shared formal T item;shared formal T read();} class Box() satisfies Source<Named>{shared actual Label item=>Label();shared actual Label read()=>item;}",
    "variance": "interface Sink<in T>{shared formal void put(T x);}",
    "owner": "class Box<T>(shared T item){shared U relay<U>(U x)=>x;}",
    "superclass": "class Base(shared String tag){print(tag);} class Child(String arg) extends Base(arg){print(arg);}",
    "object": 'shared object marker{print("init");shared String text=>"ok";}',
    "enumobj": 'abstract class End() of done {} object done extends End(){print("init");}',
    "global": 'String effect(){print("init");return "x";} shared String result=effect();',
}

def write_sources(directory, sources):
    paths = []
    for key, source in sources.items():
        path = directory / (key + ".ceylon")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(source, encoding="utf-8")
        paths.append(str(path))
    return paths

def run(args, expected=0):
    result = subprocess.run(args, timeout=100, capture_output=True, text=True)
    print(result.returncode, result.stdout, result.stderr)
    assert result.returncode == expected

def compile_args(directory, out):
    return cli + ["cli/compile.java", "--source-root", directory,
                  "--out", out, "--entry", "app::run"]

good = root / "good"
sources = write_sources(good, positive)
out = root / "good-out"
run(cli + ["cli/typecheck.java", "--source-root", good] + sources)
run(compile_args(good, out) + sources)
run(["java", "--limit-modules", "java.base", "-cp", out / "classes",
     "org.eclipse.ceylon.fenix.generated.Program"])
run(["javap", "-s", "-p", "-v", "-cp", out / "classes",
     "org.eclipse.ceylon.fenix.generated.Program$$t5"])

bad = root / "negative"
sources = write_sources(bad, {"case" + k + "/test": v for k, v in negative.items()})
entry = write_sources(bad, {"app/run": "shared void run(){}"})
run(cli + ["cli/typecheck.java", "--source-root", bad] + sources + entry)
for path in sources:
    out = root / ("reject-" + Path(path).parent.name)
    run(compile_args(bad, out) + [path] + entry, 1)
    assert not out.exists()

jar = root / "slice.jar"
run(cli + ["org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder", jar])
run(["jar", "tf", jar])
run(["javap", "-s", "-p", "-cp", jar, "ceylon.language.Finished", "ceylon.language.finished_"])
```

## Additional source-only probes

The staged checker accepted six independent small witnesses. These outputs are **semantic evidence only**. The proposed runtime traces in the roadmap are future acceptance criteria. Definitions are available in the temporary directory's `contracts/{A,B,C,D,E,F}.ceylon`. Each file can be checked with `java -cp 'cli/build/parser/lib/*' cli/typecheck.java <file>`. The declaration patterns below allow reconstruction after build-directory cleanup.

| File | Source pattern checked |
| --- | --- |
| A | `Port<I,O>` exposes `O send(I input)` and `O item`. `Channel(Label label) satisfies Port<Label,Named>` returns Label for both slots. `channel().send(getLabel()).text` crosses the boundary; `channel().item.text` reads the getter. |
| B | `Sink<in T>.put(T x)`; `Writer satisfies Sink<Named>`; assign a Writer to `Sink<Label>`. `Parcel<out T>(shared T item)`; assign `Parcel(Label("out"))` to `Parcel<Named>`. |
| C | `Pick<T>.use<U>(T item,U next)` has an alpha-renamed `Chooser<T>.use<X>` actual returning `next`. `Pick<Named> p=Chooser<Named>();` then `p.use<Label>(Label("ignored"),Label("selected"))`. |
| D | `Base(shared Label held)` prints and provides default getter `current`. `Child(Label x) extends Base(pass(x))` prints and returns inherited `held` from its actual getter. The call `Base b=Child(make());` is legal. |
| E | Shared `Label(shared String text)`. Shared `object store` prints and has eager `shared Label label=Label("data");`. Top-level `Label cached=load();` reads `store.label` and the caller checks `store.label===cached`. The first draft used an unshared Label type in a shared signature and received the correct visibility error; making the type shared passed. |
| F | `String a0()=>bb; String b0()=>aa; String aa=a0(); String bb=b0(); shared void run(){print(aa);}` passed. A cycle is observable even when the frontend accepts the references. |

## Java representation experiment

An independent Java 25 prototype used `interface Port<I,O>{O send(I x); O getItem();}`, an empty Named interface, a Label implementing Named, and `Channel implements Port<Label,Named>` with one stored Label, `public Label getItem(){return held;}` and `public Label send(Label value){return value;}`. A client invoked both through `Port<Label,Named>`. The check `p.send(input)==input && p.getItem()==p.getItem()` printed `true`. Compiled with `javac --release 25 -proc:none -d $r "$r/Smoke.java"` and executed with `java --limit-modules java.base -cp $r Smoke`, where `$r` was `build/r2-investigate-597e3145/adapter`.

`javap -s -v -p -cp $r Channel` showed `(Ljava/lang/Object;)Ljava/lang/Object;` with `ACC_BRIDGE, ACC_SYNTHETIC`, `checkcast Label`, then `invokevirtual send:(LLabel;)LLabel;`. The getter bridge returned Object and invoked `getItem:()LLabel;`. This independently demonstrates that generic Java declarations can realize the proposed physical slots. This prototype did not compile Ceylon, and supplies no evidence of working Fenix library bridge emission.

## Dependencies and provenance inspected

The following findings come from source inspection or earlier milestone records. Only the preceding probes were executed for this investigation.

- [M11](../../specs/011-interface-chains.md), [M13](../../specs/013-generic-references.md), [M14](../../specs/014-instance-state.md), [M21](../../specs/021-finished-singleton.md), [M23](../../specs/023-comparable.md) and [M33](../../specs/033-stream-fold.md) identify the separate dispatch, substitution, initialization and generic-member contracts. These historical exclusions can be superseded by later code. [Standalone library guide](../usage/jvm-language-library.md) documents the fixed slice and its two consumer roles.
- [ScalarLowering](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java) has a pre-check syntax filter rejecting ordinary implicit-base objects. Its typed inventory registers source members, substituted ancestry and singleton/enum identities. The ordinary graph includes satisfied interfaces and an enumerated superclass only on a qualifying anonymous class. `signatureCompatible` usually demands equality after parent substitution and rejects differing input carriers, with exceptions for particular supported families. `validateTypeParameters` limits general variance. `genericMember` restricts owners/parameter lists and `memberContract` checks an opaque method variable and allowed positions. `objectType` rejects ordinary extended or abstract classes and limits singleton statement bodies. Top-level attribute declarations reach the unsupported declaration branch. Adapt the actual paths rather than lifting a single guard and hoping javac accepts the result.
- [ScalarIr](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarIr.java) represents one optional String literal super argument. Its convenience `ObjectType` constructor infers singleton status from a non-null superclass. [ExpressionRegions](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ExpressionRegions.java) carries that argument through normalization. [JavaEmitter](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/JavaEmitter.java) emits private nested types, default bodies, per-class constructors and a lazy singleton holder; ordinary concrete classes are final. [CeylonJvmCompiler](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/CeylonJvmCompiler.java) requires an entry, guards generated names including holders using superclass presence, stages `Program.java` and publishes complete outputs. Generalizing superclass handling touches every one of these assumptions.
- [LanguageLibraryBuilder](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LanguageLibraryBuilder.java) reads pinned resources, calls `VerifiedLanguageSlice.check`, lowers the original Finished getter and invokes `JavaEmitter.emitFinished`. Isolated javac compiles the selected owners and native sources, verifies the native linkage and packages class and provenance entries. [LanguageRuntime](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/LanguageRuntime.java) validates the dedicated supplied JAR. A general source-declaration emitter and ordinary Ceylon artifact model loading are different missing facilities.
- [InitializationError.ceylon](../../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/InitializationError.ceylon) is already present as bootstrap source. Its only explicit super call is `AssertionError(description)`. [The existing numeric AssertionError adaptation](../../jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/numeric/AssertionError.java) exposes a String constructor. A semantic source or existing constructor alone does not prove a packaged language error class or coherent identity in both embedded and linked modes. Check duplicate owners, actual throwable identity and isolation before shipping that path.

Inspected upstream Git revision `060c4faecbcf0f334565832354683b4bb1d31e2c` (same as the local library builder pin). Root `T` in the following table denotes `compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/`. Blob IDs identify exact comparison inputs. These files were read as historical evidence. No build depends on their presence, and no upstream expected-Java file was compiled in this investigation.

| Upstream path | Git blob | Evidence used |
| --- | --- | --- |
| `T/structure/klass/RefinementIntersectionComposition.src` | `0c9714414f3c718ae94883fb723c200839c21763` | `RIC_Top<T>` declares `T getVal()` and `T get()`; concrete refinements have reference result owners. Remaining intersection/Nothing examples have additional dependencies. |
| `T/structure/klass/FunctionalParameterActual.src` | `386f7c1fdeb1a6318df4118ec2a21785587c02c4` | Concrete input/result pair: `FunctionalParameterActual<T>.m(T):T` and `FunctionalParameterActualString.m(ceylon.language.String):ceylon.language.String`. The expected Java instantiates the generic superclass; its Callable and descriptor implementation dependencies fall outside the comparison of these two declarations. The separate Java prototype measures the analogous classfile adapter for a source reference. |
| `T/structure/concrete/Raw.src` | `de78aa9814b6e21732eb123e7f34fd2e69a0ef48` | `RawIn<T,U>.m(T)`, helper receiver `RawIn<? super T,U>`, erased inputs; the historical implementation also has reified descriptors and default suppliers. Map and account for each relevant layout difference. |
| `T/structure/klass/RefinedVarianceInheritance.ceylon` | `9a204068fd00adde1f66038500c42700e0e91dce` | Same object observed through two covariant interface views and superclass/subclass virtual calls; useful behavior evidence including an inherited default calling the concrete method. |
| `T/structure/toplevel/ToplevelAttributeShared.src` | `557d24c4ee7370ee3b465f0d1cd6c5c42b326e8b` | Public holder/accessor, initialized bit independent of payload, saved Throwable, cycle error. |
| `T/structure/toplevel/ToplevelObjectWithValueMember.src` | `72f6b0dd3988fc5932ed2648d204a240c7b64d71` | Constructor evaluates state, holder caches object, failure or recursive read distinguished by accessor. |
| `T/issues/bug15xx/Bug1509.ceylon` | `f5ac71e2d0a18b7240c124a2d2940480505027a4` | Repeated cyclic reads yield InitializationError with message; ordinary failing initialization yields the original exception type/message twice. Identity retention follows from the saved Throwable field in the preceding expected Java. |
| `language/src/ceylon/language/InitializationError.ceylon` | `3066028baa0251f7287edb3786276624dc385f36` | Documents recursive dependency failure, extends AssertionError. |

The pinned `typechecker/en/modules/execution.xml` sections `initialization`, `toplevelinitialization` and `concurrency` give superclass-first execution, discard of incomplete instances, first access per loaded module, recursive InitializationError and JVM memory-model context. They do not specify an arbitrary cross-thread cycle detector. In `language/src/ceylon/language/impl/bases.ceylon`, BaseIterable, BaseIterator, BaseMap and their neighbors are abstract, explicitly extend Object and satisfy generic protocols. Some require bounds or serialization. A single successful ordinary superclass edge would establish a needed mechanism, without proving this file runs. Preserve source bytes, original notices and provenance for any later imported fixture; use checked-in comparison data for offline testing.
