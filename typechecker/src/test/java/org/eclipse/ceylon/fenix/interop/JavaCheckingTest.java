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
    @Test void sourceAndBinarySiblingsShareOnePackage() throws Exception {
        var inputs = fixture();
        var checked = CeylonTypechecker.check(List.of(
                new SourceUnit("demo/answer.ceylon", "demo", "import demo { Numbers } shared Integer answer => Numbers.twice(21);"),
                new SourceUnit("demo/Other.ceylon", "demo", "shared class Other() {}")), inputs);
        assertTrue(checked.successful(), checked.diagnostics().toString());
    }
    @Test void returnedStringIsGenuineUncheckedAndInvocationOwned() throws Exception {
        var root = temp.resolve("returned-text");
        JavaInputsTest.compile(root, "demo.Text", "package demo; public final class Text {public static String read(){throw new AssertionError(\"EXECUTED\");}}");
        var inputs = new JavaDependencyInputs(List.of(root));
        var models = new ArrayList<Function>();
        var locals = new ArrayList<Value>();
        for (int i=0; i<2; i++) {
            var checked = check(inputs, "import demo {Text} shared void run(){value raw=Text.read(); value copy=raw; if(exists copy){print(copy);} }");
            assertTrue(checked.successful(), checked.diagnostics().toString());
            checked.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.QualifiedMemberExpression n) {
                    var method = (Function)n.getDeclaration(); models.add(method);
                    assertTrue(method.hasUncheckedNullType()); assertFalse(method.isDeclaredVoid());
                    assertSame(method.getUnit().getStringDeclaration(), method.getType().getDeclaration());
                    assertEquals("java.lang.String", method.getType().getUnderlyingType());
                    assertNull(method.getUnit().getStringType().getUnderlyingType());
                    assertEquals(JavaResultKind.STRING, checked.javaBindings().staticTarget(method).orElseThrow().result());
                    assertEquals("()Ljava/lang/String;", checked.javaBindings().staticTarget(method).orElseThrow().descriptor());
                    super.visit(n);
                }
                @Override public void visit(Tree.AttributeDeclaration n) {
                    var d = n.getDeclarationModel(); locals.add(d);
                    assertTrue(d.hasUncheckedNullType()); super.visit(n);
                }
                @Override public void visit(Tree.Variable n) {
                    assertFalse(n.getDeclarationModel().hasUncheckedNullType());
                    assertNotNull(n.getDeclarationModel().getOriginalDeclaration()); super.visit(n);
                }
            }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
        }
        assertNotSame(models.getFirst(), models.getLast());
        assertNotSame(models.getFirst().getType(), models.getLast().getType());
        assertNotSame(locals.getFirst(), locals.getLast());
        assertThrows(IllegalArgumentException.class, () -> new JavaStaticTarget("demo.Text", "read", "()V", List.of(), JavaResultKind.STRING));
    }
    @TempDir(factory = JavaInputsTest.WorkspaceTemp.class) Path temp;
    JavaDependencyInputs fixture() throws Exception {
        var root = temp.resolve("classes");
        JavaInputsTest.compile(root, "demo.Numbers", "package demo; public final class Numbers { public static long twice(long n){return n*2;} }");
        return new JavaDependencyInputs(List.of(root));
    }
    TypecheckResult check(JavaDependencyInputs inputs, String text) throws Exception {
        return CeylonTypechecker.check(List.of(new SourceUnit("test.ceylon", "", text)), inputs);
    }
    /** One bootstrap for compatible failures; every source must retain its own located error. */
    TypecheckResult rejectedBatch(JavaDependencyInputs inputs, List<String> texts,
                                 boolean completed, String message) throws Exception {
        var sources = new ArrayList<SourceUnit>();
        for (int i = 0; i < texts.size(); i++)
            sources.add(new SourceUnit("case" + i + "/test.ceylon", "case" + i, texts.get(i)));
        var result = CeylonTypechecker.check(sources, inputs);
        assertFalse(result.successful()); assertEquals(completed, result.analysisCompleted(), result.diagnostics().toString());
        for (var source : sources)
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.sourceName().equals(source.sourceName())
                    && d.severity() == org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Severity.ERROR
                    && d.line() > 0 && d.column() > 0 && d.message().contains(message)),
                    source.source() + result.diagnostics());
        return result;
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
        var early = rejectedBatch(inputs, List.of("value n=N();", "value f=N.twice;", "N? n=null;", "print(`N`);", "print(N.twice { arg0=21; });")
                .stream().map(body -> "import demo { N=Numbers } shared void run(){" + body + "}").toList(),
                false, "Unsupported Java owner use");
        assertTrue(early.javaBindings().classPath().isEmpty());
        rejectedBatch(inputs, List.of("print(N.twice(true));", "print(N.twice());", "print(N.missing(21));")
                .stream().map(body -> "import demo { N=Numbers } shared void run(){" + body + "}").toList(), true, "");
        for (var imports : List.of("import demo { ... }", "import demo { Numbers { twice } }")) {
            var result = check(inputs, imports + " shared void run(){}"); assertFalse(result.successful()); assertFalse(result.analysisCompleted());
        }
    }
    @Test void typePositionsAliasesShadowingAndJdkIsolation() throws Exception {
        var inputs = fixture();
        var positions = rejectedBatch(inputs, List.of("void consume(N? n) {}", "alias Alias => N;", "class Child() extends N() {}",
                "interface Child satisfies N {}", "void consume(Object o){if(is N o){}}", "void consume(){value t=`class N`;}",
                "void consume(){value f=N.twice;}", "void consume(){value n=N();}")
                .stream().map(declaration -> "import demo { N=Numbers } " + declaration + " shared void run(){}").toList(), false, "");
        for (var source : positions.units())
            assertTrue(positions.diagnostics().stream().anyMatch(d -> d.sourceName().equals(source.sourceName())
                    && d.origin() == org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic.Origin.UNSUPPORTED));
        var shadow = check(inputs, "import demo { N=Numbers } shared void run(){class N(){} value n=N();}");
        assertTrue(shadow.successful(), shadow.diagnostics().toString());
        var unused = check(inputs, "import demo { N=Numbers } shared void run(){}");
        assertTrue(unused.successful(), unused.diagnostics().toString());
        for (var pkg : List.of("java.lang", "java.util")) {
            var result = check(inputs, "import " + pkg + " { ... } shared void run(){}");
            assertFalse(result.successful());
        }
    }

    @Test void optionalStringAndVoidAreRealFreshBootstrapModels() throws Exception {
        var root = temp.resolve("text");
        JavaInputsTest.compile(root, "demo.Text", "package demo; public final class Text { public static void write(String s){} public static long size(String s,long n,boolean b){return n;} public static void done(){} }");
        var inputs = new JavaDependencyInputs(List.of(root));
        String source = "import demo { T=Text } void forward(String? text)=>T.write(text); shared void run(){T.write(null); T.write(\"hello\"); T.done(); T.size(\"\",1,true);}";
        var types = new ArrayList<Type>();
        for (int i=0; i<2; i++) {
            var result = check(inputs, source); assertTrue(result.successful(), result.diagnostics().toString());
            result.units().getFirst().compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.QualifiedMemberExpression member) {
                    var method = (Function)member.getDeclaration(); var unit = method.getUnit();
                    var target = result.javaBindings().staticTarget(method).orElseThrow();
                    assertTrue(method.isJava()); assertTrue(method.isStatic());
                    assertEquals(target.result()==JavaResultKind.VOID, method.isDeclaredVoid());
                    if (method.isDeclaredVoid()) assertSame(unit.getAnythingDeclaration(), method.getType().getDeclaration());
                    if (method.getName().equals("write")) {
                        var p = method.getFirstParameterList().getParameters().getFirst();
                        var type = p.getModel().getType(); types.add(type);
                        assertTrue(unit.isOptionalType(type));
                        assertSame(unit.getStringDeclaration(), unit.getDefiniteType(type).getDeclaration());
                        assertEquals("java.lang.String", type.getUnderlyingType());
                        assertNull(unit.getStringType().getUnderlyingType());
                        assertSame(method, p.getDeclaration()); assertSame(method, p.getModel().getContainer());
                        assertEquals("(Ljava/lang/String;)V", target.descriptor());
                    }
                    super.visit(member);
                }
            }.setExceptionHandler((e,n)->{throw new AssertionError(e);}));
        }
        assertNotSame(types.getFirst(), types.getLast());
        rejectedBatch(inputs, List.of("T.write(1);", "T.write(true);", "T.write();", "T.missing();")
                .stream().map(body -> "import demo {T=Text} shared void run(){" + body + "}").toList(), true, "");
        assertFalse(check(inputs, "import demo {T=Text} shared void run(){T.write {arg0=\"x\";}}").successful());
        assertThrows(IllegalArgumentException.class, () -> new JavaStaticTarget("demo.Text", "write", "(J)V", List.of(JavaParameterKind.STRING), JavaResultKind.VOID));
        assertThrows(IllegalArgumentException.class, () -> new JavaStaticTarget("demo.Text", "write", "()Ljava/lang/String;", List.of(), JavaResultKind.VOID));
    }
}
