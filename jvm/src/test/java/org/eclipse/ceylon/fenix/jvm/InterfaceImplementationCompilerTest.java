package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import java.net.URLClassLoader;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Production M9 regressions, independent of the historical Java prototypes. */
class InterfaceImplementationCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    JavaInteropCompilerTest helper;
    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup(); helper = objects.helper;
    }
    @Test void explicitBodyAndRefinementIdentitiesAreFreshAndSeparate() throws Exception {
        String source = """
            interface I {
                shared formal String name;
                shared default void empty() {}
                shared default String render(String text) => text + name;
                shared I self() => this;
            }
            class C(shared actual String name) satisfies I {
                shared actual String render(String text) => name + text;
            }
            shared void run() {}
            """;
        var units = List.of(new SourceUnit("identity.ceylon", "", source));
        Object previous = null;
        for (int i=0; i<2; i++) {
            var checked = CeylonTypechecker.check(units);
            assertTrue(checked.successful(), checked.diagnostics().toString());
            var model = checked.units().getFirst().compilationUnit().getDeclarations().getFirst().getDeclarationModel();
            assertNotSame(previous, model); previous = model;
            var diagnostics = new ArrayList<Diagnostic>();
            var app = new ScalarLowering(diagnostics).lower(checked, new EntryPoint("", "run"));
            assertTrue(diagnostics.isEmpty(), diagnostics.toString());
            var members = app.objects().getFirst().members();
            assertEquals(ScalarIr.BodyKind.ABSTRACT, members.get(0).bodyKind());
            assertEquals(ScalarIr.BodyKind.OVERRIDABLE, members.get(1).bodyKind());
            assertTrue(members.get(1).body().isEmpty());
            var emitted = new JavaEmitter().emit(app);
            assertTrue(emitted.source().contains("public default void " + members.get(1).binding() + "() {"));
            assertTrue(emitted.sourceMap().contains("\tidentity.ceylon\t3\t5\n"), emitted.sourceMap());
            assertEquals(ScalarIr.BodyKind.IMPLEMENTED, members.get(3).bodyKind());
            var actual = app.objects().get(1).members().getFirst();
            assertEquals(members.get(2).binding(), actual.binding());
            assertNotEquals(members.get(2).implementation(), actual.implementation());
        }
    }
    @Test void defaultsDispatchVirtuallyWithEmptyVoidAndScalarReferenceTransport() throws Exception {
        objects.execute("""
            import ceylon.language { expose=shared, replacement=actual, required=formal, overridable=default }
            interface Empty {}
            interface Name { expose required Integer count; }
            interface Unused { expose void unused() {} }
            interface Algorithm {
                expose required String name;
                expose overridable String render(String prefix) => prefix + this.name;
                expose String twice() => render("1") + render("2");
                expose Algorithm self() => this;
                expose Algorithm choose(Algorithm other, Boolean yes) { if(yes){return this;} return other; }
                expose void empty() {}
                expose void effect(String text) { print(text); }
                expose Boolean yes() {print("YES"); return true;}
                expose Integer sum(Integer n) {
                    if(n==0){return 0;} variable Integer total=0;
                    for(i in 1..3){if(i==2){continue;} total=total+i;}
                    return total + sum(n-1);
                }
            }
            interface Other { expose String other() => "other"; }
            class Label(expose replacement String name) satisfies Algorithm & Other & Empty & Name {
                expose replacement Integer count => 7;
                expose replacement String render(String prefix) => "override:" + prefix + name;
            }
            class Plain(expose replacement String name) satisfies Algorithm {}
            expose void run() {
                value label=Label("c"); Algorithm view=label;
                print(label.twice()); print(view.twice());
                label.empty(); view.effect("effect"); print(view.sum(2));
                print(label.choose(Plain("p"),false).render("!"));
                print(label.choose(Plain("p"),true).self().render("?"));
                print(label.other()); print(false && view.yes()); print(true || view.yes());
            }
            """, "override:1coverride:2c\noverride:1coverride:2c\neffect\n8\n!p\noverride:?c\nother\nfalse\ntrue\n");
    }
    @Test void generatedSelfReturnsOriginalReceiver() throws Exception {
        var result = helper.compile("interface I {shared I self()=>this;} class C() satisfies I {} shared void run(){}");
        try (var loader = new URLClassLoader(new java.net.URL[]{helper.classes(result).toUri().toURL()}, null)) {
            var type = loader.loadClass(result.mainClass()+"$$t1");
            var constructor = type.getDeclaredConstructor(); constructor.setAccessible(true);
            var instance = constructor.newInstance();
            var iface = loader.loadClass(result.mainClass()+"$$t0");
            var method = iface.getDeclaredMethods()[0]; method.setAccessible(true);
            assertTrue(method.isDefault()); assertSame(instance, method.invoke(instance));
        }
    }
    @Test void unsupportedBodyIsAdmittedEvenWhenAlwaysOverriddenOrUnimplemented() throws Exception {
        for(String suffix : List.of("", "class C() satisfies I {shared actual String f()=>\"ok\";}"))
            objects.rejected("interface I {shared default String f(){value callable=f; print(callable); return \"x\";}}" + suffix + " shared void run(){}", Diagnostic.Origin.UNSUPPORTED);
    }
    @Test void frontendOwnsIllegalDefaultRefinements() throws Exception {
        RejectionBatch.reject(temp.resolve("semantic"), List.of(
                "interface I {shared String f()=>\"i\";} class C() satisfies I {shared actual String f()=>\"c\";}",
                "interface I {shared default String f()=>\"i\";} class C() satisfies I {shared actual Integer f()=>1;}",
                "interface I {shared formal String f();} class C() satisfies I {}",
                "interface I {shared default String f()=>\"i\";} interface J {shared default String f()=>\"j\";} class C() satisfies I & J {}",
                "interface I {shared default String f()=>\"i\";} interface J {shared default String f()=>\"j\";} class C() satisfies I & J {shared actual String f()=>\"c\";}").stream()
                .map(text -> text + " shared void run(){}").toList(),
                d -> d.origin() == Diagnostic.Origin.SEMANTIC);
    }
    @Test void inheritedNullableSnapshotsAndAbruptCompletion() throws Exception {
        var dep=temp.resolve("effects");
        helper.javac(dep,"demo.Effects", """
            package demo; public final class Effects {
                public static String read(){return "snapshot";}
                public static String absent(){return null;}
                public static long fail(){throw new IllegalStateException("failed");}
            }
            """);
        String common="""
            import demo { Effects }
            interface I {
                shared formal Integer first();
                shared formal Integer number;
                shared String snapshotText(String? text) {
                    variable String? current=text;
                    while(exists saved=current){current=null; return saved;}
                    return "empty";
                }
                shared String? maybe(String? text) => text;
                shared Integer add(Integer a,Integer b){print("BODY"); return first()+a+b;}
                shared Integer work(){return first()+number+later();}
            }
            class C() satisfies I {
                shared actual Integer first()=>Effects.fail();
                shared actual Integer number=>observed();
            }
            Integer observed(){print("GET"); return 1;}
            Integer later(){print("LATER"); return 7;}
            C receiver(){Effects.fail(); return C();}
            """;
        objects.execute(common+"""
            shared void run(){
                variable String? text=Effects.read(); I item=C();
                if(exists saved=text){text="changed"; if(exists result=item.maybe(saved)){print(result);}}
                print(item.snapshotText(Effects.read())); print(item.snapshotText(Effects.absent()));
            }
            """, "snapshot\nsnapshot\nempty\n",dep);
        for (String body:List.of("receiver().add(later(),later());", "C().add(Effects.fail(),later());", "C().work();")) {
            var result=helper.compile(common+"shared void run(){"+body+"}",dep);
            var execution=helper.tool("java","-cp",helper.classes(result)+java.io.File.pathSeparator+dep,result.mainClass());
            assertNotEquals(0,execution.exit()); assertTrue(execution.output().contains("IllegalStateException: failed"));
            assertFalse(execution.output().contains("LATER"),execution.output());
            assertFalse(execution.output().contains("BODY"),execution.output());
            assertFalse(execution.output().contains("GET"),execution.output());
        }
    }
    @Test void defaultBodiesResistHostileNamesAndEveryBinaryIsInventoried() throws Exception {
        var dep=temp.resolve("hostile");
        for(String name:List.of("java","org","demo","String","Program$$unused","System","AssertionError"))
            helper.javac(dep,"org.eclipse.ceylon.fenix.generated."+name,
                "package org.eclipse.ceylon.fenix.generated; public class "+name+" {}");
        helper.javac(dep,"demo.Numbers","package demo; public final class Numbers {public static long next(){return 42;}}");
        String source="""
            import demo { Numbers }
            interface String {shared Integer number()=>Numbers.next();}
            interface Program {shared String self(String other)=>other;}
            class System() satisfies String & Program {}
            shared void run(){value item=System(); print(item.self(item).number());}
            """;
        for(var dependency:List.of(dep,helper.jar(dep))) objects.execute(source,"42\n",dependency);
        Files.delete(temp.resolve("dependency.jar"));
        String collisionSource="""
            interface A {shared String f()=>"a";}
            interface B {shared String g()=>"b";}
            class C() satisfies A & B {} class D() satisfies A {}
            class E() satisfies B {} interface F {}
            shared void run(){}
            """;
        for(int index=0; index<6;index++) {
            var collision=temp.resolve("collision"+index);
            String binary=CeylonJvmCompiler.MAIN_CLASS+"$$t"+index;
            helper.javac(collision,binary,"package org.eclipse.ceylon.fenix.generated; public class Program$$t"+index+" {}");
            for(var dependency:List.of(collision,helper.jar(collision))) {
                var output=temp.resolve("reject-collision"+helper.sequence++);
                assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
                    List.of(new SourceUnit("collision.ceylon","",collisionSource)),
                    new JvmCompileOptions(new EntryPoint("","run"),output,
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))),
                    app->{fail("collision emitted"); return null;},stage->fail("collision published")));
                assertFalse(Files.exists(output));
            }
            Files.delete(temp.resolve("dependency.jar"));
        }
    }

    @Test void defaultedInheritedTargetsDiagnoseBothReceiverKinds() throws Exception {
        String declaration="interface I {shared default String f(String s=\"x\")=>s;} class C() satisfies I {}";
        for(boolean before:List.of(false)) for(String argument:List.of(""))
            for(String call:List.of("i.f(","C().f(")) {
                String caller="void unused(){I i=C(); print("+call+argument+"));}";
                String source=(before?caller+"\n"+declaration:declaration+"\n"+caller)+"\nshared void run(){}";
                var result=objects.rejected(source,Diagnostic.Origin.UNSUPPORTED);
                int line=before?1:2; int column=caller.indexOf(call)+1;
                assertTrue(result.diagnostics().stream().anyMatch(d->d.origin()==Diagnostic.Origin.UNSUPPORTED
                    &&d.line()==line &&d.column()==column &&d.message().contains("Defaulted and sequenced")),result.diagnostics().toString());
            }
    }

}
