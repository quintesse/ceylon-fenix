package org.eclipse.ceylon.fenix.interop;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;

class JavaCheckingTest {
    @TempDir(factory = JavaInputsTest.WorkspaceTemp.class) Path temp;
    JavaDependencyInputs fixture() throws Exception {
        var root = temp.resolve("classes");
        JavaInputsTest.compile(root, "demo.Numbers", "package demo; public final class Numbers { public static long twice(long n){return n*2;} }");
        return new JavaDependencyInputs(List.of(root));
    }
    TypecheckResult check(JavaDependencyInputs inputs, String text) throws Exception {
        return CeylonTypechecker.check(List.of(new SourceUnit("test.ceylon", "", text)), inputs);
    }
    @Test void realIdentityAndFreshModels() throws Exception {
        var inputs = fixture(); String text = "import demo { N=Numbers } shared void run(){print(N.twice(21));}";
        var first = check(inputs, text); assertTrue(first.successful(), first.diagnostics().toString());
        var second = check(inputs, text); assertTrue(second.successful(), second.diagnostics().toString());
        var owners = new ArrayList<Declaration>();
        for (var result : List.of(first, second)) result.units().getFirst().compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                var declaration = member.getDeclaration(); var owner = (Declaration)declaration.getContainer(); owners.add(owner);
                assertTrue(result.javaBindings().isOwner(owner)); assertTrue(owner.isJava());
                assertFalse(ModelUtil.isCeylonDeclaration(owner));
                var unit = owner.getUnit(); assertSame(unit.getBasicDeclaration(), ((TypeDeclaration)owner).getExtendedType().getDeclaration());
                assertTrue(((TypeDeclaration)owner).getType().isSubtypeOf(unit.getObjectType()));
                assertSame(unit.getIntegerDeclaration(), ((Function)declaration).getType().getDeclaration());
                assertNull(((Function)declaration).getType().getUnderlyingType());
                assertEquals("(J)J", result.javaBindings().staticTarget(declaration).orElseThrow().descriptor());
                assertFalse(((Function)declaration).getFirstParameterList().isNamedParametersSupported());
                super.visit(member);
            }
        }.setExceptionHandler((e,n) -> {throw new AssertionError(e);}));
        assertEquals(2, owners.size()); assertNotSame(owners.get(0), owners.get(1));
        assertFalse(first.javaBindings().isOwner(owners.get(1)));
        assertFalse(check(JavaDependencyInputs.empty(), text).successful());
    }
    @Test void earlyUseBarrierAndNormalArgumentErrors() throws Exception {
        var inputs = fixture();
        for (var body : List.of("value n=N();", "value f=N.twice;", "N? n=null;", "print(`N`);", "print(N.twice { arg0=21; });")) {
            var result = check(inputs, "import demo { N=Numbers } shared void run(){" + body + "}");
            assertFalse(result.successful(), body); assertFalse(result.analysisCompleted(), result.diagnostics().toString());
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.message().contains("Unsupported Java owner use")), result.diagnostics().toString());
            assertTrue(result.javaBindings().classPath().isEmpty());
        }
        for (var body : List.of("print(N.twice(true));", "print(N.twice());", "print(N.missing(21));")) {
            var result = check(inputs, "import demo { N=Numbers } shared void run(){" + body + "}");
            assertFalse(result.successful()); assertTrue(result.analysisCompleted(), result.diagnostics().toString());
        }
        for (var imports : List.of("import demo { ... }", "import demo { Numbers { twice } }")) {
            var result = check(inputs, imports + " shared void run(){}"); assertFalse(result.successful()); assertFalse(result.analysisCompleted());
        }
    }
    @Test void typePositionsAliasesShadowingAndJdkIsolation() throws Exception {
        var inputs = fixture();
        for (String declaration : List.of("void consume(N? n) {}", "alias Alias => N;", "class Child() extends N() {}",
                "interface Child satisfies N {}", "void consume(Object o){if(is N o){}}", "void consume(){value t=`class N`;}",
                "void consume(){value f=N.twice;}", "void consume(){value n=N();}")) {
            var result = check(inputs, "import demo { N=Numbers } " + declaration + " shared void run(){}");
            assertFalse(result.successful(), declaration); assertFalse(result.analysisCompleted(), result.diagnostics().toString());
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED), result.diagnostics().toString());
        }
        var shadow = check(inputs, "import demo { N=Numbers } shared void run(){class N(){} value n=N();}");
        assertTrue(shadow.successful(), shadow.diagnostics().toString());
        var unused = check(inputs, "import demo { N=Numbers } shared void run(){}");
        assertTrue(unused.successful(), unused.diagnostics().toString());
        for (var pkg : List.of("java.lang", "java.util")) {
            var result = check(inputs, "import " + pkg + " { ... } shared void run(){}");
            assertFalse(result.successful());
        }
    }
}
