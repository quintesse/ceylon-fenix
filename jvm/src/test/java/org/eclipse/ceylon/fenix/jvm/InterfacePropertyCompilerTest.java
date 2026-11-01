package org.eclipse.ceylon.fenix.jvm;

import java.util.*;
import java.nio.file.Files;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

/** Production regressions for the direct scalar computed-getter boundary. */
class InterfacePropertyCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    ReferenceObjectCompilerTest objects;
    @BeforeEach void setup() {
        objects = new ReferenceObjectCompilerTest(); objects.temp = temp; objects.setup();
    }
    @Test void getterKindsSlotsAndVirtualReads() throws Exception {
        String source = """
            interface I {
                shared formal Integer size;
                shared default Boolean empty => size==0;
                shared Integer doubled => size+size;
                shared Boolean observed() => this.empty;
            }
            class C(shared actual Integer size) satisfies I {}
            class D() satisfies I {
                shared actual Integer size => 9;
                shared actual Boolean empty => true;
            }
            shared void run() { I c=C(0); I d=D(); print(c.empty); print(d.observed()); print(d.doubled); }
            """;
        var checked = org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker.check(
                List.of(new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("property.ceylon", "", source)));
        assertTrue(checked.successful(), checked.diagnostics().toString());
        var diagnostics = new ArrayList<Diagnostic>();
        var app = new ScalarLowering(diagnostics).lower(checked, new EntryPoint("", "run"));
        assertTrue(diagnostics.isEmpty(), diagnostics.toString());
        var inherited = app.objects().getFirst().members();
        assertEquals(List.of(BodyKind.ABSTRACT, BodyKind.OVERRIDABLE, BodyKind.IMPLEMENTED, BodyKind.IMPLEMENTED),
                inherited.stream().map(Function::bodyKind).toList());
        var override = app.objects().get(2).members().get(1);
        assertEquals(inherited.get(1).binding(), override.binding());
        assertNotEquals(inherited.get(1).implementation(), override.implementation());
        assertEquals("memberCall", inherited.get(2).body().getFirst().expression().operands().getFirst().operation());
        assertTrue(new JavaEmitter().emit(app).source().contains("public default boolean " + inherited.get(1).binding()));
        objects.execute(source, "true\ntrue\n18\n");
    }
    @Test void excludedGetterShapesRejectWholeBatch() throws Exception {
        for (String declaration : List.of(
                "interface I {shared default String name {return \"x\";}}",
                "interface I {shared String? name=>null;}",
                "interface I {shared default Boolean empty=>true;} interface J satisfies I {}",
                "interface I {shared default String name=>\"x\";} class C() satisfies I {shared actual String name {return \"y\";}}"))
            objects.rejected(declaration + " shared void run(){}", Diagnostic.Origin.UNSUPPORTED);
    }
    @Test void excludedBodiesRejectBeforeEmissionRegardlessOfUseOrder() throws Exception {
        for (String[] shape : List.of(
                new String[]{"interface I {shared default String name {return \"x\";}} class C() satisfies I {}", "I i=C(); print(i.name);"},
                new String[]{"interface I {shared String? name=>null;} class C() satisfies I {}", "I i=C(); print(i.name else \"x\");"},
                new String[]{"interface I {shared default Boolean empty=>true;} interface J satisfies I {} class C() satisfies J {}", "J j=C(); print(j.empty);"})) {
            String caller = "void unused(){" + shape[1] + "}";
            for (boolean first : List.of(true, false)) {
                String source = (first ? caller + "\n" + shape[0] : shape[0] + "\n" + caller) + "\nshared void run(){}";
                objects.rejected(source, Diagnostic.Origin.UNSUPPORTED);
            }
        }
    }
    @Test void frontendRetainsGetterLegality() throws Exception {
        for (String shape : List.of(
                "interface I {shared formal Integer size;} class C() satisfies I {}",
                "interface I {shared formal Integer size=>1;}",
                "interface I {shared formal default Integer size;}",
                "interface I {shared Integer size;}",
                "interface I {shared Integer size=>1;} class C() satisfies I {shared actual Integer size=>2;}",
                "interface I {shared default Integer size=>1;} class C() satisfies I {shared actual String size=>\"x\";}"))
            objects.rejected(shape + " shared void run(){}", Diagnostic.Origin.SEMANTIC);
    }
    @Test void unsupportedGetterBodyRejectsWithoutImplementorOrWhenOverridden() throws Exception {
        for (String suffix : List.of("", "class C() satisfies I {shared actual String text=>\"ok\";}"))
            objects.rejected("interface I {shared default String text=>[\"x\"].string;} " + suffix
                    + " shared void run(){}", Diagnostic.Origin.UNSUPPORTED);
    }
    @Test void generatedPropertyBinaryCollisionRejectsBeforeEmission() throws Exception {
        var collision = temp.resolve("collision");
        String binary = CeylonJvmCompiler.MAIN_CLASS + "$$t0";
        objects.helper.javac(collision, binary,
                "package org.eclipse.ceylon.fenix.generated; public class Program$$t0 {}");
        String source = "interface I {shared default Boolean empty=>true;} class C() satisfies I {} shared void run(){}";
        for (Path dependency : List.of(collision, objects.helper.jar(collision))) {
            Path output = temp.resolve("collision-output" + objects.helper.sequence++);
            assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class, () -> CeylonJvmCompiler.compile(
                    List.of(new org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit("collision.ceylon", "", source)),
                    new JvmCompileOptions(new EntryPoint("", "run"), output,
                            new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(dependency))),
                    app -> { fail("collision emitted"); return null; }, stage -> fail("collision published")));
            assertFalse(Files.exists(output));
        }
    }
    @Test void repeatedReadsSnapshotsReceiverAndShortCircuit() throws Exception {
        var dep = temp.resolve("effects");
        objects.helper.javac(dep, "probe.Reads", """
            package probe;
            public final class Reads {
                private static long n;
                public static long next() { System.out.println("read:" + ++n); return n; }
            }
            """);
        objects.execute("""
            import probe { Reads }
            interface I {
                shared formal Integer size;
                shared default Integer twice => size+size;
                shared Boolean positive => size>0;
                shared Boolean observed() => this.positive;
            }
            class C() satisfies I { shared actual Integer size => Reads.next(); }
            I receiver(I item) { print("receiver"); return item; }
            shared void run() {
                I item=C();
                print(item.twice);
                value saved=item.size;
                print(saved+saved);
                print(false && item.positive);
                print(receiver(item).observed());
            }
            """, "read:1\nread:2\n3\nread:3\n6\nfalse\nreceiver\nread:4\ntrue\n", dep);
    }
    @Test void inheritedGetterUsesOriginalAndSecondObjectReceivers() throws Exception {
        objects.execute("""
            interface I {
                shared formal Integer size;
                shared formal I next();
                shared Integer pair => size+next().size;
            }
            Integer one(){print("one"); return 1;}
            Integer two(){print("two"); return 2;}
            class One() satisfies I {
                shared actual Integer size => one();
                shared actual I next() => Two();
            }
            class Two() satisfies I {
                shared actual Integer size => two();
                shared actual I next() => this;
            }
            shared void run(){ print(One().pair); }
            """, "one\ntwo\n3\n");
    }
    @Test void throwingReadStopsLaterEvaluation() throws Exception {
        var dep = temp.resolve("throwing");
        objects.helper.javac(dep, "probe.Effects", """
            package probe;
            public final class Effects {
                public static long fail() { System.out.println("FAIL"); throw new IllegalStateException("getter-failed"); }
            }
            """);
        String common = """
            import probe { Effects }
            interface I {
                shared formal Integer size;
                shared default Integer twice => size+later();
                shared Boolean observed() => size==0;
            }
            Integer later() { print("LATER"); return 1; }
            class C() satisfies I { shared actual Integer size => Effects.fail(); }
            """;
        for (String read : List.of("C().size", "C().twice", "C().observed()", "view.size")) {
            var result = objects.helper.compile(common + "shared void run(){I view=C(); print(" + read + "); print(\"AFTER\");}", dep);
            var execution = objects.helper.tool("java", "-cp", objects.helper.classes(result) + java.io.File.pathSeparator + dep,
                    result.mainClass());
            assertNotEquals(0, execution.exit());
            assertEquals(1, execution.output().split("FAIL", -1).length-1, execution.output());
            assertTrue(execution.output().contains("IllegalStateException: getter-failed"), execution.output());
            assertFalse(execution.output().contains("LATER") || execution.output().contains("AFTER"), execution.output());
        }
    }
}
