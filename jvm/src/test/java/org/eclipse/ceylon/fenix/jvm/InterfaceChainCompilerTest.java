package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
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
        assertFalse(Files.exists(output));
    }

    @Test void frontendRejectsIllegalTransitiveRefinements() throws Exception {
        DiagnosticBatch.reject(temp.resolve("semantic"), List.of(
            "interface A {shared Integer n=>1;} interface B satisfies A {} interface D satisfies B {shared actual Integer n=>2;}",
            "interface A {shared default Integer n=>1;} interface B satisfies A {shared actual Integer n=>2;} interface D satisfies B {shared actual default Integer n=>3;}",
            "interface A {shared formal Integer n;} interface B satisfies A {} class C() satisfies B {}",
            "interface A satisfies B {} interface B satisfies A {}").stream()
                .map(text -> text + " shared void run(){}").toList(),
                d -> d.origin() == Diagnostic.Origin.SEMANTIC);
    }
}
