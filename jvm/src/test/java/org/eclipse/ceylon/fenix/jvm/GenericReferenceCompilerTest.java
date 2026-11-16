package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** M13's logical applied types remain distinct from their private erased carriers. */
class GenericReferenceCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;

    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup();
    }

    @Test void finishedSurvivesGenericStorageCallsAndOriginalPredicates() throws Exception {
        objects.execute("""
            T carry<T>(T x) => x;
            class Box<T>(shared T item) {}
            Finished end() => finished;
            shared void run() {
                value saved = Box<Finished>(carry<Finished>(end()));
                print(saved.item.string);
                print(not<Finished>((Finished x) => x === finished)(finished));
                value order = Box<Comparison>(carry<Comparison>(smaller));
                print(order.item.reversed.string);
                print(order.item.reversed.reversed === smaller);
            }
            """, "finished\nfalse\nlarger\ntrue\n");
    }

    @Test void allFourCheckpointsExecuteWithOneBodyPerDeclaration() throws Exception {
        var result = objects.execute("""
            interface Named { shared formal String name; }
            class Label(shared actual String name) satisfies Named {}
            class Other(shared actual String name) satisfies Named {}
            T carry<T>(T item) => item;
            X first<X,Y>(X left, Y right) => left;
            class Box<T>(shared T item) {}
            shared void run() {
                Label a=Label("a"); print(Box<Label>(carry<Label>(a)).item.name);
                carry(a); Other b=Other("b"); print(first(b,a).name);
                value nested=Box<Box<Label>>(Box<Label>(a)); print(nested.item.item.name);
                print(42); print(true); print("text");
            }
            """, "a\nb\na\n42\ntrue\ntext\n");
        try (var files = Files.walk(objects.helper.classes(result))) {
            assertEquals(5, files.filter(p -> p.toString().endsWith(".class")).count());
        }
    }

    @Test void canonicalCandidateExecutesAndJavacSuppliesOnlyResultBridge() throws Exception {
        var api = new SourceUnit("api/Source.ceylon", "api", """
            shared interface Named { shared formal String name; }
            shared interface Source<out T> { shared formal T item; shared default T read()=>item; }
            shared interface Forward<out T> satisfies Source<T> {}
            """);
        var impl = new SourceUnit("impl/Box.ceylon", "impl", """
            import api { Named, Source, Forward }
            shared class Label(shared actual String name) satisfies Named {}
            shared class Box<T>(shared actual T item) satisfies Forward<T> {}
            shared class Fixed(shared actual Label item) satisfies Source<Label> {}
            """);
        var app = new SourceUnit("app/run.ceylon", "app", """
            import api { Named, Source } import impl { Label, Box, Fixed }
            T carry<T>(T item)=>item; T first<T>(T left,T right)=>left;
            Label mark(String tag){print(tag);return Label(tag);}
            Source<Label> receiver(Source<Label> source){print("receiver");return source;}
            shared void run(){
              value box=Box<Label>(mark("create")); Source<Label> exact=box; Source<Named> wide=exact;
              print(wide.read().name); print(receiver(exact).item.name); print(carry<Label>(mark("carry")).name);
              print(first(mark("left"),mark("right")).name); value nested=Box<Box<Label>>(box);
              print(nested.item.item.name); Source<Label> fixed=Fixed(Label("fixed")); print(fixed.read().name);
              print(false&&receiver(exact).read().name=="BAD"); if(false){print(receiver(exact).item.name);}
            }
            """);
        Path output=temp.resolve("canonical");
        var result=CeylonJvmCompiler.compile(List.of(app,impl,api),new JvmCompileOptions(new EntryPoint("app","run"),output));
        assertTrue(result.successful(),result.diagnostics().toString());
        var execution=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
        assertEquals(0,execution.exit(),execution.output());
        assertEquals("create\ncreate\nreceiver\ncreate\ncarry\ncarry\nleft\nright\nleft\ncreate\nfixed\nfalse\n",execution.output());
        try(var files=Files.walk(objects.helper.classes(result))) {
            assertEquals(7,files.filter(p->p.toString().endsWith(".class")).count());
        }
        String fixed=objects.helper.tool("javap","-classpath",objects.helper.classes(result).toString(),"-p","-s",
                CeylonJvmCompiler.MAIN_CLASS+"$$t5").output();
        assertTrue(fixed.contains("descriptor: ()Ljava/lang/Object;"),fixed);
        assertTrue(fixed.contains("descriptor: ()Lorg/eclipse/ceylon/fenix/generated/Program$$t3;"),fixed);
    }

    @Test void invariantApplicationsRemainLogicalAndCovariantProducerUpcastsWork() throws Exception {
        objects.execute("""
            interface Named {shared formal String name;}
            class Label(shared actual String name) satisfies Named {}
            interface Source<out T>{shared formal T item;}
            class Box<T>(shared actual T item) satisfies Source<T>{}
            Source<Named> widen(Source<Label> source)=>source;
            shared void run(){Box<Label> box=Box<Label>(Label("ok")); print(widen(box).item.name);}
            ""","ok\n");
        objects.rejected("""
            interface Named {shared formal String name;} class Label(shared actual String name) satisfies Named {}
            class Box<T>(shared T item) {} shared void run(){Box<Label> a=Box<Label>(Label("x")); Box<Named> b=a;}
            """, Diagnostic.Origin.SEMANTIC);
    }

    @Test void aliasesSameSpelledTypesAndSourceOrdersKeepApplicationIdentity() throws Exception {
        var left=new SourceUnit("left/Types.ceylon","left","""
            shared class Item(shared String name){} shared class Box<T>(shared T item){}
            """);
        var right=new SourceUnit("right/Types.ceylon","right","""
            shared class Item(shared String name){} shared class Box<T>(shared T item){}
            """);
        var app=new SourceUnit("app/run.ceylon","app","""
            import left { LItem=Item, LBox=Box } import right { RItem=Item, RBox=Box }
            T carry<T>(T item)=>item;
            shared void run(){LBox<LItem> l=LBox<LItem>(LItem("left"));RBox<RItem> r=RBox<RItem>(RItem("right"));
            print(carry(l.item).name);print(carry(r.item).name);}
            """);
        for(var batch:List.of(List.of(left,right,app),List.of(app,right,left))) {
            var result=CeylonJvmCompiler.compile(batch,new JvmCompileOptions(new EntryPoint("app","run"),temp.resolve("alias"+objects.helper.sequence++)));
            assertTrue(result.successful(),result.diagnostics().toString());
            var execution=objects.helper.tool("java","-cp",objects.helper.classes(result).toString(),result.mainClass());
            assertEquals("left\nright\n",execution.output());
        }
    }

    @Test void genericPrintBodiesFailBeforeEmissionEvenWhenUnusedOrInMixedBatches() throws Exception {
        var valid = new SourceUnit("valid.ceylon", "", "void valid(){print(42);print(true);print(\"text\");}");
        for (String invocation : List.of("show(Label());", "")) {
            var bad = new SourceUnit("bad.ceylon", "", """
                class Label() {}
                void show<T>(T x) { print(x); }
                shared void run() { %s }
                """.formatted(invocation));
            for (var batch : List.of(List.of(bad), List.of(valid, bad), List.of(bad, valid))) {
                Path output = temp.resolve("generic-print-" + objects.helper.sequence++);
                var result = CeylonJvmCompiler.compile(batch,
                        new JvmCompileOptions(new EntryPoint("", "run"), output),
                        app -> { throw new AssertionError("Generic print reached emission"); },
                        stage -> { throw new AssertionError("Generic print reached publication"); });
                assertFalse(result.successful());
                assertTrue(result.artifacts().isEmpty());
                assertFalse(Files.exists(output));
                assertEquals(1, result.diagnostics().size(), result.diagnostics().toString());
                var diagnostic = result.diagnostics().getFirst();
                assertEquals(Diagnostic.Origin.UNSUPPORTED, diagnostic.origin());
                assertEquals("bad.ceylon", diagnostic.sourceName());
                assertEquals(2, diagnostic.line());
                assertEquals(21, diagnostic.column());
                assertTrue(diagnostic.message().contains("stringification"), diagnostic.message());
            }
        }
    }



    @Test void stringsUseExistingBoxesDispatchAndBoundRecovery() throws Exception {
        var result = objects.execute("""
            import ceylon.language {Text=String}
            interface Source<out T>{shared formal T item;shared default T read()=>item;}
            class Box<T>(shared actual T item) satisfies Source<T>{}
            class Fixed(shared actual Text item) satisfies Source<Text>{}
            T carry<T>(T x)=>x;
            shared void run(){value b=Box(Box<Text>(carry("stored")));print(b.item.item);
                Source<Text> s=Fixed("dispatch");print(s.read());value f=s.read;print(f());
                print(Box<Text>("").item);print(carry<Text>("a😀"));}
            """, "stored\ndispatch\ndispatch\n\na😀\n");
        // Observe the transport contract without pinning generated private names.
        try (var loader = new java.net.URLClassLoader(
                new java.net.URL[]{objects.helper.classes(result).toUri().toURL()}, null)) {
            var program = loader.loadClass(result.mainClass());
            var box = Arrays.stream(program.getDeclaredClasses())
                    .filter(c -> Arrays.stream(c.getDeclaredFields()).anyMatch(f -> f.getType()==Object.class))
                    .findFirst().orElseThrow();
            var constructor = box.getDeclaredConstructor(Object.class); constructor.setAccessible(true);
            var read = Arrays.stream(box.getDeclaredMethods())
                    .filter(m -> m.getParameterCount()==0 && m.getReturnType()==Object.class).findFirst().orElseThrow();
            read.setAccessible(true);
            for (String value : List.of(new String(""), new String("same"), new String("same"), new String("a😀")))
                assertSame(value, read.invoke(constructor.newInstance(value)));
        }
    }


}
