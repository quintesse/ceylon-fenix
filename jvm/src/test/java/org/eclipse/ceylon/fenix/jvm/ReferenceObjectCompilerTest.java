package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import java.io.File;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ReferenceObjectCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    JavaInteropCompilerTest helper;
    @BeforeEach void setup() { helper = new JavaInteropCompilerTest(); helper.temp = temp; }
    JvmCompileResult execute(String source, String expected, Path... dependencies) throws Exception {
        var result = helper.compile(source, dependencies);
        var classes = helper.classes(result);
        String cp = classes + String.join("", Arrays.stream(dependencies).map(p -> File.pathSeparator + p).toList());
        var execution = helper.tool("java", "-cp", cp, result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals(expected, execution.output());
        assertTrue(Files.readString(classes.getParent().resolve("source-map.tsv")).contains("test.ceylon\t"));
        return result;
    }
    @Test void concreteConstructionAndIndependentState() throws Exception {
        execute("""
            class Label(shared String name, shared Integer count, shared Boolean active) {
                shared String render(String prefix) => prefix + name;
            }
            Label make(String name) => Label(name, 7, true);
            shared void run() {
                value one = make("one"); Label two = Label("two", 8, false);
                print(one.name); print(two.render("!")); print(one.count); print(two.active);
            }
            """, "one\n!two\n7\nfalse\n");
    }
    @Test void exactAcceptance() throws Exception {
        execute("""
            shared interface Named { shared formal String name; }
            shared class Label(shared actual String name) satisfies Named {}
            String read(Named item) => item.name;
            shared void run() { print(read(Label("ready"))); }
            """, "ready\n");
    }
    @Test void methodsGettersThisReferencesAndRecursion() throws Exception {
        execute("""
            interface Named {
                shared formal String name;
                shared formal String render(String prefix);
                shared formal Named choose(Named other, Boolean yes);
            }
            String observed(String name) { print("get:" + name); return name; }
            class Label(shared actual String name) satisfies Named {
                shared actual String render(String prefix) => prefix + this.name;
                shared actual Named choose(Named other, Boolean yes) {
                    if (yes) { return this; } else { return other; }
                }
                shared Integer sum(Integer n) {
                    if(n==0) { return 0; }
                    variable Integer s=0;
                    for(i in 1..3) { if(i==2){continue;} s=s+i; }
                    return s + sum(n-1);
                }
            }
            class Loud(shared String text) satisfies Named {
                shared actual String name => observed(text);
                shared actual String render(String prefix) => prefix + name;
                shared actual Named choose(Named other, Boolean yes) => other;
            }
            Named forward(Named item) => item;
            shared void run() {
                value a=Label("a"); Named b=Loud("b");
                print(a.sum(2)); print(forward(a).render("!"));
                print(b.name); print(b.name); print(b.render("?"));
                print(a.choose(b,false).name); print(a.choose(b,true).name);
            }
            """, "8\n!a\nget:b\nb\nget:b\nb\nget:b\n?b\nget:b\nb\na\n");
    }
    JvmCompileResult rejected(String source, Diagnostic.Origin origin) throws Exception {
        var output = temp.resolve("reject" + helper.sequence++);
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("bad.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { fail("Rejected batch reached emission"); return null; }, stage -> fail("Rejected batch published"));
        assertFalse(result.successful(), source);
        assertFalse(Files.exists(output)); assertTrue(result.artifacts().isEmpty());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == origin && d.line() > 0 && d.column() > 0),
                source + result.diagnostics());
        return result;
    }
    void omittedDefaultRejected(String declarations, String call) throws Exception {
        String entry = "shared void run(){" + call + "}";
        for (boolean before : List.of(false, true)) {
            String source = before ? entry + "\n" + declarations : declarations + "\n" + entry;
            var result = rejected(source, Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.sourceName().equals("bad.ceylon") && d.line() == (before ? 1 : 2)
                    && d.column() == source.lines().toList().get(d.line()-1).indexOf(call.contains("c.f()") ? "c.f()" : call) + 1
                    && d.message().contains("Defaulted and sequenced")), result.diagnostics().toString());
        }
    }
    @Test void omittedDefaultConstructorArgumentIsUnsupported() throws Exception {
        omittedDefaultRejected("class Box(shared String name=\"x\") {}", "Box();");
    }
    @Test void omittedDefaultInstanceArgumentIsUnsupported() throws Exception {
        omittedDefaultRejected("class Box(){shared void call(String s=\"x\") {}}", "Box().call();");
    }
    @Test void omittedDefaultFormalInterfaceArgumentIsUnsupported() throws Exception {
        omittedDefaultRejected("interface I {shared formal String f(String s=\"x\");} "
                + "class C() satisfies I {shared actual String f(String s)=>s;}", "I c=C(); print(c.f());");
    }
    @Test void compatibleMultipleInterfacesAndEmptyObjects() throws Exception {
        execute("""
            interface Empty {} class EmptyClass() satisfies Empty {}
            interface First { shared formal String name; }
            interface Second { shared formal Integer size(String text); }
            class Both(shared actual String name) satisfies First & Second {
                shared actual Integer size(String text) => 42;
            }
            void first(First one) {print(one.name);}
            void second(Second two) {print(two.size("y"));}
            shared void run() { EmptyClass(); value both=Both("both"); first(both); second(both); }
            """, "both\n42\n");
    }
    @Test void receiverArgumentsConstructionAndShortCircuitOrder() throws Exception {
        execute("""
            String trace(String s) { print(s); return s; }
            class Record(shared String name) {
                shared String join(String a, String b) => name + a + b;
                shared Boolean yes() { print("yes"); return true; }
            }
            class Pair(shared String first, shared String second) {}
            Record receiver() {print("receiver"); return Record(trace("state"));}
            shared void run() {
                print(receiver().join(trace("a"),trace("b")));
                print(Pair(trace("c"),trace("d")).first);
                print(false && Record(trace("bad")).yes());
                print(true || receiver().yes());
            }
            """, "receiver\nstate\na\nb\nstateab\nc\nd\nc\nfalse\ntrue\n");
    }
    @Test void abruptReceiverAndArgumentsPreventLaterEffects() throws Exception {
        var dep = temp.resolve("dependency");
        helper.javac(dep, "demo.Fail", "package demo; public final class Fail {public static long now(){throw new IllegalStateException(\"failed\");}}");
        String common = """
            import demo { Fail }
            Integer later() { print("LATER"); return 7; }
            class Record(shared Integer number) { shared Integer add(Integer a, Integer b) => number+a+b; }
            class Pair(shared Integer first, shared Integer second) {}
            Record receiver() {print("receiver"); return Record(Fail.now());}
            """;
        for (String body : List.of("receiver().add(later(),later());", "Record(1).add(Fail.now(),later());", "Record(Fail.now());", "Pair(Fail.now(),later());")) {
            var result = helper.compile(common + "shared void run(){" + body + "}", dep);
            var execution = helper.tool("java", "-cp", helper.classes(result) + File.pathSeparator + dep, result.mainClass());
            assertNotEquals(0, execution.exit()); assertTrue(execution.output().contains("IllegalStateException: failed"));
            assertFalse(execution.output().contains("LATER"), execution.output());
        }
    }
    @Test void nullableSnapshotsAndNullableMethodsRemainBounded() throws Exception {
        var dep = temp.resolve("text");
        helper.javac(dep, "demo.Text", "package demo; public final class Text {public static String read(){return \"snapshot\";}}");
        execute("""
            import demo { Text }
            class Label(shared String name) {
                shared String? maybe(String? text) => text;
            }
            shared void run() {
                variable String? text=Text.read();
                if(exists saved=text) {
                    value label=Label(saved); text="changed";
                    print(label.name);
                    if(exists result=label.maybe(saved)) {print(result);}
                }
            }
            """, "snapshot\nsnapshot\n", dep);
        var result = helper.compile("import demo { Text } class Label(shared String name) {} shared void run(){Label(Text.read());}", dep);
        assertFalse(result.successful());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("Possibly-null")));
    }
    @Test void crossPackageAliasesShadowingAndInvocationOwnedIdentities() throws Exception {
        var left = new SourceUnit("left.ceylon", "left", """
            shared interface Named { shared formal String name; }
            shared class Label(shared actual String name) satisfies Named { shared String render(String name) => name + this.name; }
            shared Named make(String name) => Label(name);
            """);
        var right = new SourceUnit("right.ceylon", "right", """
            shared class Label(shared String name) { shared String render(String name) => this.name + name; }
            """);
        var main = new SourceUnit("run.ceylon", "app", """
            import left { N=Named, A=Label, make }
            import right { B=Label }
            String read(N item) => item.name;
            shared void run() {
                value a=A("left"); value b=B("right");
                print(a.render("!")); print(b.render("?")); print(read(make("again")));
            }
            """);
        for (var batch : List.of(List.of(left,right,main),List.of(main,right,left))) {
            var result = CeylonJvmCompiler.compile(batch, new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("batch"+helper.sequence++)));
            var execution = helper.tool("java", "-cp", helper.classes(result).toString(), result.mainClass());
            assertEquals(0, execution.exit(), execution.output()); assertEquals("!left\nright?\nagain\n",execution.output());
        }
    }
    @Test void excludedNeighborsFailWithoutEmissionEvenUnused() throws Exception {
        for (String source : List.of(
                "class Box<T>(shared T item) {}",
                "class Box(shared String name=\"x\") {}", "class Box(shared String* names) {}",
                "class Box(String name) {}", "class Box(shared variable String name) {}",
                "class Box(shared String? name) {}", "class Item() {} class Box(shared Item item) {}",
                "class Box() { shared String name=\"eager\"; }",
                "class Box() { shared String name { return \"block\"; } }",
                "class Box() { print(\"init\"); }", "class Box() { shared late String name; }",
                "abstract class Box() {}", "class Base() {} class Box() extends Base() {}",
                "interface Base {} interface Child satisfies Base {}",
                "interface Named {shared String name => \"default\";}",
                "interface Named {shared void call(){}}",
                "class Box() {shared String generic<T>(T t) => \"x\";}",
                "class Box() {shared void call(String s=\"x\") {}}",
                "class Box() {shared void call(String* s) {}}",
                "class Box() {shared String call()() => \"x\";}",
                "class Box() {} void unused(){variable Box b=Box();}",
                "class Box() {} void unused(){Box? b=Box();}",
                "class Box() {} void unused(){Object b=Box();}",
                "class Box() {} void unused(){Anything b=Box();}",
                "class Box() {} void unused(){print(Box());}",
                "class Box() {} void unused(){print(Box()==Box());}",
                "class Box() {} void unused(){print(Box().string);}",
                "class Box() {} void unused(){value f=Box;}",
                "class Box() {shared String method()=>\"x\";} void unused(){value f=Box().method;}",
                "class Box(shared String name) {} void unused(){Box { name=\"x\"; };}",
                "class Box() { class Inner() {} }", "void unused(){class Local() {}}",
                "class Box() {} void unused(){value type=`Box`;}",
                "interface Parent {} class Child() satisfies Parent {} interface Maker {shared formal Parent make();} "
                    + "class Factory() satisfies Maker {shared actual Child make()=>Child();}")) {
            rejected(source + " shared void run(){}", Diagnostic.Origin.UNSUPPORTED);
        }
        rejected("class Box() {} shared void run(){print(\"~~Box()~~\");}".replace("~~", String.valueOf((char)96).repeat(2)), Diagnostic.Origin.UNSUPPORTED);
    }
    @Test void frontendStillOwnsInvalidObjectsAndMembers() throws Exception {
        for (String source : List.of(
                "interface Named {shared formal String name;} class Box() satisfies Named {}",
                "interface Named {shared formal String name;} class Box(shared actual Integer name) satisfies Named {}",
                "class Box(shared String name) {} void unused(){value b=Box(\"x\"); b.name=\"y\";}",
                "class Box() {String name=>\"x\";} void unused(){print(Box().name);}",
                "void unused(){print(this);}",
                "interface First {shared formal String name;} interface Second {shared formal String name;} "
                    + "class Both(shared actual String name) satisfies First & Second {}",
                "class Box(shared String name) {} void unused(){Box(1);}"))
            rejected(source + " shared void run(){}", Diagnostic.Origin.SEMANTIC);
    }
    @Test void everyGeneratedBinaryCollidesBeforeEmission() throws Exception {
        String source = "interface Named {shared formal String name;} class Box(shared actual String name) satisfies Named {} shared void run(){}";
        for (String nested : List.of("$t0", "$t1")) {
            var root = temp.resolve("collision"+helper.sequence++);
            helper.javac(root, CeylonJvmCompiler.MAIN_CLASS + "$" + nested,
                    "package org.eclipse.ceylon.fenix.generated; public class Program$" + nested + " {}");
            for (var dependency : List.of(root, helper.jar(root))) {
                var output = temp.resolve("collision-output"+helper.sequence++);
                var failure = assertThrows(DependencyInputException.class, () -> CeylonJvmCompiler.compile(
                        List.of(new SourceUnit("collision.ceylon", "", source)),
                        new JvmCompileOptions(new EntryPoint("","run"),output,new JavaDependencyInputs(List.of(dependency))),
                        app -> {fail("Collision reached emission"); return null;}, stage -> fail("Collision reached publication")));
                assertTrue(failure.getMessage().contains("Program$"+nested),failure.toString());
                assertFalse(Files.exists(output));
            }
            Files.delete(temp.resolve("dependency.jar"));
        }
    }

    @Test void nestedObjectsResistHostileDependencyTypePrefixes() throws Exception {
        var root = temp.resolve("hostile");
        for (String name : List.of("java", "org", "demo", "String", "System", "AssertionError", "Program$$unused"))
            helper.javac(root, "org.eclipse.ceylon.fenix.generated." + name,
                    "package org.eclipse.ceylon.fenix.generated; public final class " + name + " {}");
        helper.javac(root, "demo.Numbers", "package demo; public final class Numbers {public static long next(){return 42;}}");
        for (var dependency : List.of(root, helper.jar(root)))
            execute("""
                import demo { Numbers }
                interface Named {shared formal String name;}
                class Label(shared actual String name) satisfies Named {
                    shared Integer number() => Numbers.next();
                }
                shared void run(){value label=Label("ready"); Named named=label; print(named.name); print(label.number());}
                """, "ready\n42\n", dependency);
    }

    @Test void voidDispatchReferenceParametersAndAnnotationAliases() throws Exception {
        execute("""
            import ceylon.language { expose=shared, implementation=actual, required=formal }
            interface Sink {expose required void accept(Label label);}
            class Label(expose String name) {}
            class Writer() satisfies Sink {
                expose implementation void accept(Label label) {
                    for(i in 1..3) {if(i==2){break;} print(label.name);}
                    return;
                }
            }
            expose void run(){Sink sink=Writer(); sink.accept(Label("written"));}
            """, "written\n");
    }

}
