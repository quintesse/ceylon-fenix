package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Single-parent chains retain root slots and each source implementation. */
class InterfaceChainCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup();
    }
    @Test void rootsBodiesAndLexicalOwnersRemainDistinctAcrossChecks() throws Exception {
        String source = """
            interface A {shared default Integer n=>1; shared Integer read()=>n; shared A self()=>this;}
            interface B satisfies A {shared actual default Integer n=>2; shared Integer nearer()=>n;}
            interface D satisfies B {shared actual Integer n=>3;}
            class C() satisfies D {}
            shared void run(){A a=C(); print(a.read());}
            """;
        org.eclipse.ceylon.model.typechecker.model.Declaration previous=null;
        for (int invocation=0; invocation<2; invocation++) {
            var checked=CeylonTypechecker.check(List.of(new SourceUnit("test.ceylon", "", source)));
            assertTrue(checked.successful(), checked.diagnostics().toString());
            var declarations=checked.units().getFirst().compilationUnit().getDeclarations();
            var a=(org.eclipse.ceylon.model.typechecker.model.TypeDeclaration)declarations.get(0).getDeclarationModel();
            var b=(org.eclipse.ceylon.model.typechecker.model.TypeDeclaration)declarations.get(1).getDeclarationModel();
            var d=(org.eclipse.ceylon.model.typechecker.model.TypeDeclaration)declarations.get(2).getDeclarationModel();
            assertSame(a.getMember("n",null,false),d.getMember("n",null,false).getRefinedDeclaration());
            assertSame(b.getMember("nearer",null,false),d.getMember("nearer",null,false));
            var declaration=declarations.getFirst().getDeclarationModel();
            assertNotSame(previous,declaration); previous=declaration;
            var diagnostics=new ArrayList<Diagnostic>();
            var app=new ScalarLowering(diagnostics).lower(checked,new EntryPoint("","run"));
            assertTrue(diagnostics.isEmpty(),diagnostics.toString());
            var root=app.objects().get(0).members().getFirst();
            var child=app.objects().get(1).members().getFirst();
            var leaf=app.objects().get(2).members().getFirst();
            assertEquals(root.binding(),child.binding()); assertEquals(root.binding(),leaf.binding());
            assertEquals(3,Set.of(root.implementation(),child.implementation(),leaf.implementation()).size());
            assertEquals(BodyKind.OVERRIDABLE,child.bodyKind()); assertEquals(BodyKind.IMPLEMENTED,leaf.bodyKind());
            assertEquals(2,app.objects().get(1).members().size());
            assertEquals(app.objects().getFirst().type(), app.objects().getFirst().members().get(2).body().getFirst().expression().type());
            assertTrue(new JavaEmitter().emit(app).source().contains(" extends "));
        }
        objects.execute(source,"3\n");
    }
    @Test void deepTransportExactMethodsAndConstructorActuals() throws Exception {
        objects.execute("""
            interface A {
                shared formal Integer n;
                shared formal Boolean flag;
                shared formal String text;
                shared formal Integer f(Integer x);
                shared formal String? nullable(String? s);
                shared formal A pass(A a);
                shared formal void effect(Boolean b, String s);
                shared A self()=>this;
                shared String report()=>text;
            }
            interface B satisfies A {
                shared actual default Integer n=>1;
                shared actual default Boolean flag=>false;
                shared actual default String text=>"b";
                shared actual default Integer f(Integer x)=>n+x;
                shared actual String? nullable(String? s)=>s;
                shared actual A pass(A a)=>a;
                shared actual void effect(Boolean b,String s){print(b); print(s);}
            }
            interface D satisfies B {}
            interface E satisfies D {}
            interface F satisfies E {}
            interface Tag {shared String tag=>"tag";}
            interface TagChild satisfies Tag {}
            class C(shared actual Integer n,shared actual Boolean flag,shared actual String text) satisfies F & TagChild {}
            A forward(E a)=>a;
            shared void run(){
                value c=C(7,true,"c"); F f=c; E e=f; variable A a=forward(e); a=c;
                print(a.f(2)); print(a.flag); print(a.report()); print(a.pass(c).self().text);
                if(exists saved=a.nullable("ok")){print(saved);} a.effect(true,"effect"); print(c.tag);
            }
            ""","9\ntrue\nc\nc\nok\ntrue\neffect\ntag\n");
    }
    @Test void excludedGraphAndSignaturesRejectBeforeEmission() throws Exception {
        for(String shape:List.of(
            "interface A {} interface B {} interface D satisfies A & B {}",
            "interface A {} interface B satisfies A {} class C() satisfies B & A {}",
            "interface A {} interface L satisfies A {} interface R satisfies A {} class C() satisfies L & R {}",
            "interface A {shared default Integer n=>1;} interface B satisfies A {shared actual formal Integer n;}",
            "interface A {shared formal Integer n;} interface B satisfies A {shared actual formal Integer n;}",
            "interface P {} class Q() satisfies P {} interface A {shared default P f()=>Q();} interface B satisfies A {shared actual Q f()=>Q();}",
            "interface A {shared default String? f()=>null;} interface B satisfies A {shared actual String f()=>\"x\";}")) {
            for(boolean first:List.of(false,true)) {
                String entry="shared void run(){}";
                objects.rejected(first?entry+"\n"+shape:shape+"\n"+entry,Diagnostic.Origin.UNSUPPORTED);
            }
        }
    }
    @Test void frontendRejectsIllegalTransitiveRefinements() throws Exception {
        for(String shape:List.of(
            "interface A {shared Integer n=>1;} interface B satisfies A {} interface D satisfies B {shared actual Integer n=>2;}",
            "interface A {shared default Integer n=>1;} interface B satisfies A {shared actual Integer n=>2;} interface D satisfies B {shared actual default Integer n=>3;}",
            "interface A {shared formal Integer n;} interface B satisfies A {} class C() satisfies B {}",
            "interface A satisfies B {} interface B satisfies A {}"))
            objects.rejected(shape+" shared void run(){}",Diagnostic.Origin.SEMANTIC);
    }
    @Test void everyNewNestedBinaryIsCollisionChecked() throws Exception {
        String source="interface A0 {} " + java.util.stream.IntStream.range(1,8)
                .mapToObj(i->"interface A"+i+" satisfies A"+(i-1)+" {} ").collect(java.util.stream.Collectors.joining())
                + "class C() satisfies A7 {} shared void run(){}";
        for(int index=0;index<9;index++) {
            var dependency=temp.resolve("collision"+index);
            String simple="Program$$t"+index;
            objects.helper.javac(dependency,CeylonJvmCompiler.MAIN_CLASS+"$$t"+index,
                "package org.eclipse.ceylon.fenix.generated; public class "+simple+" {}");
            for(Path input:List.of(dependency,objects.helper.jar(dependency))) {
                Path output=temp.resolve("output"+objects.helper.sequence++);
                assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
                    List.of(new SourceUnit("test.ceylon","",source)),
                    new JvmCompileOptions(new EntryPoint("","run"),output,new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(input))),
                    app->{fail("collision emitted"); return null;},stage->fail("collision published")));
                assertFalse(Files.exists(output));
            }
        }
    }
    @Test void chainsResistHostileDependencyNamesAndRecheckMutation() throws Exception {
        var dependency=temp.resolve("hostile");
        for(String name:List.of("java","org","demo","String","Program$$unused","System","AssertionError"))
            objects.helper.javac(dependency,"org.eclipse.ceylon.fenix.generated."+name,
                "package org.eclipse.ceylon.fenix.generated; public class "+name+" {}");
        objects.helper.javac(dependency,"demo.Numbers","package demo; public final class Numbers {public static long next(){return 42;}}");
        String source="""
            import demo {Numbers}
            interface String {shared default Integer number()=>Numbers.next();}
            interface Child satisfies String {shared actual Integer number()=>Numbers.next(); shared String up()=>this;}
            interface Leaf satisfies Child {}
            interface Program {shared String self(String other)=>other;}
            class System() satisfies Leaf & Program {}
            shared void run(){value item=System(); print(item.self(item.up()).number());}
            """;
        for(var input:List.of(dependency,objects.helper.jar(dependency))) objects.execute(source,"42\n",input);
        var output=temp.resolve("mutated-output");
        assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,()->CeylonJvmCompiler.compile(
            List.of(new SourceUnit("test.ceylon","",source)),new JvmCompileOptions(new EntryPoint("","run"),output,
                new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))),
            app->{
                try {Files.write(dependency.resolve("demo/Numbers.class"),new byte[]{1});}
                catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
                return new JavaEmitter().emit(app);
            },stage->fail("mutated dependency published")));
        assertFalse(Files.exists(output));
    }
    @Test void chainPublicationCannotReplaceRacingDestination() throws Exception {
        var output=temp.resolve("race");
        assertThrows(FileAlreadyExistsException.class,()->CeylonJvmCompiler.compile(
            List.of(new SourceUnit("test.ceylon","","interface A {shared Integer n=>1;} interface B satisfies A {} class C() satisfies B {} shared void run(){print(C().n);}")),
            new JvmCompileOptions(new EntryPoint("","run"),output),new JavaEmitter()::emit,
            stage->{try {Files.createDirectory(output); Files.writeString(output.resolve("sentinel"),"preserved");}
                catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}}));
        assertEquals("preserved",Files.readString(output.resolve("sentinel")));
        try(var files=Files.list(temp)){assertFalse(files.anyMatch(f->f.getFileName().toString().startsWith(".fenix-staging-")));}
    }

}
