package org.eclipse.ceylon.fenix.jvm;

import static org.junit.jupiter.api.Assertions.*;
import static org.eclipse.ceylon.fenix.javatree.Flags.*;
import java.io.StringWriter;
import java.net.URLClassLoader;
import java.nio.file.*;
import javax.tools.*;
import org.eclipse.ceylon.fenix.javatree.*;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JavaSourceLoweringTest {
    @TempDir Path temp;
    final TreeMaker m = new TreeMaker();
    final Names names = new Names();
    Name n(String name) { return names.fromString(name); }
    JCExpression id(String name) { return m.Ident(n(name)); }
    JCExpression integer() { return m.TypeIdent(TypeTag.INT); }
    JCBlock block(JCStatement... statements) { return m.Block(0, List.from(statements)); }
    JCStatement assign(String name, JCExpression value) { return m.Exec(m.Assign(id(name), value)); }
    JCMethodDecl method(long flags, String name, JCExpression type, JCBlock body) {
        return m.MethodDef(m.Modifiers(flags), n(name), type, List.nil(), List.nil(), List.nil(), body, null);
    }

    @Test void recoveryFieldsRetainSuccessAndFailureValues() throws Exception {
        var value = m.VarDef(m.Modifiers(PRIVATE | STATIC | FINAL), n("value"), integer(), null);
        var failure = m.VarDef(m.Modifiers(PRIVATE | STATIC | FINAL), n("failure"), m.qualified("java.lang.Throwable"), null);
        var success = m.VarDef(m.Modifiers(PRIVATE | STATIC | FINAL), n("success"), integer(), null);
        var immutable = m.VarDef(m.Modifiers(PRIVATE | STATIC | FINAL), n("immutable"), integer(), null);
        var error = m.NewClass(null, List.nil(), m.qualified("java.lang.IllegalStateException"), List.nil(), null);
        var caught = m.VarDef(m.Modifiers(0), n("caught"), m.qualified("java.lang.Throwable"), null);
        var fail = method(STATIC, "fail", integer(), block(m.Throw(error)));
        var invocation = m.Apply(List.nil(), id("fail"), List.nil());
        var initializer = m.Block(STATIC, List.of(m.Try(block(assign("value", invocation), assign("failure", m.Literal(null))),
                List.of(m.Catch(caught, block(assign("failure", id("caught")), assign("value", m.Literal(7))))), null),
                m.Try(block(assign("success", m.Literal(3))),
                        List.of(m.Catch(caught, block(assign("success", m.Literal(0))))), null),
                assign("immutable", m.Literal(1))));
        assertEquals(11, run(block(m.Return(m.Binary(JCTree.Tag.PLUS,
                m.Binary(JCTree.Tag.PLUS, id("value"), id("success")), id("immutable")))),
                value, success, failure, immutable, fail, initializer));
        assertEquals(0, value.mods.flags & FINAL);
        assertNotEquals(0, immutable.mods.flags & FINAL);
    }

    @Test void checkedThrowsAndCallsPreserveThrowableIdentityAndFinally() throws Exception {
        var expected = m.VarDef(m.Modifiers(STATIC | FINAL), n("expected"), m.qualified("java.lang.Exception"),
                m.NewClass(null, List.nil(), m.qualified("java.io.IOException"), List.of(m.Literal("same")), null));
        var trace = m.VarDef(m.Modifiers(STATIC), n("trace"), integer(), m.Literal(0));
        var fail = method(STATIC, "fail", m.TypeIdent(TypeTag.VOID),
                block(m.Try(block(m.Throw(id("expected"))), List.nil(), block(assign("trace", m.Literal(1))))));
        var load = method(STATIC, "load", m.TypeApply(m.qualified("java.lang.Class"), List.of(m.Wildcard(m.TypeBoundKind(BoundKind.UNBOUND), null))),
                block(m.Return(m.Apply(List.nil(), m.qualified("java.lang.Class.forName"), List.of(m.Literal("java.lang.String"))))));
        var caught = m.VarDef(m.Modifiers(0), n("caught"), m.qualified("java.lang.Throwable"), null);
        var same = m.Binary(JCTree.Tag.AND, m.Binary(JCTree.Tag.EQ, id("caught"), id("expected")),
                m.Binary(JCTree.Tag.EQ, id("trace"), m.Literal(1)));
        assertEquals(true, run(block(m.Exec(m.Apply(List.nil(), id("load"), List.nil())),
                m.Try(block(m.Exec(m.Apply(List.nil(), id("fail"), List.nil())), m.Return(m.Literal(false))),
                        List.of(m.Catch(caught, block(m.Return(same)))), null)), expected, trace, fail, load));
    }

    @Test void constructorPrologueAndDelegationStayOutsideTheHandler() throws Exception {
        var value = m.VarDef(m.Modifiers(FINAL), n("value"), integer(), null);
        var parameter = m.VarDef(m.Modifiers(PARAMETER), n("argument"), integer(), null);
        var target = m.MethodDef(m.Modifiers(0), n("<init>"), null, List.nil(), List.of(parameter), List.nil(),
                block(m.Exec(m.Assign(m.Select(id("this"), n("value")), id("argument")))), null);
        var prologue = m.VarDef(m.Modifiers(0), n("argument"), integer(), m.Literal(4));
        var delegate = m.Exec(m.Apply(List.nil(), id("this"), List.of(id("argument"))));
        var load = m.Exec(m.Apply(List.nil(), m.qualified("java.lang.Class.forName"), List.of(m.Literal("java.lang.String"))));
        var constructor = method(0, "<init>", null, block(prologue, delegate, load));
        assertEquals(4, run(block(m.Return(m.Select(m.NewClass(null, List.nil(), id("Program"), List.nil(), null), n("value")))),
                value, target, constructor));
    }

    @Test void generatedHelpersStayOutOfCeylonMetamodel() throws Exception {
        var regression = LegacyCorpusRunner.cases().stream()
                .filter(c -> c.id().equals("issues/IssuesTests_2000_2499/testBug2334"))
                .findFirst().orElseThrow();
        try (var worker = new LegacyCorpusRunner.Worker(0, false, temp.resolve("metamodel"))) {
            var result = worker.run(regression);
            assertTrue(result.passed(), result.cause() + "\n" + result.detail());
        }
    }

    @Test void annotationFreeOwnersRemainPlainJavaDependencies() throws Exception {
        var regression = LegacyCorpusRunner.cases().stream()
                .filter(c -> c.id().equals("issues/PackageIssuesTests/testBug148"))
                .findFirst().orElseThrow();
        try (var worker = new LegacyCorpusRunner.Worker(0, false, temp.resolve("plain-java"))) {
            var result = worker.run(regression);
            assertTrue(result.passed(), result.cause() + "\n" + result.detail());
        }
    }

    Object run(JCBlock body, JCTree... extra) throws Exception {
        var members = new ListBuffer<JCTree>().append(method(PUBLIC | STATIC, "run", m.qualified("java.lang.Object"), body))
                .appendList(List.from(extra));
        var declaration = m.ClassDef(m.Modifiers(PUBLIC), n("Program"), List.nil(), null, List.nil(), members.toList());
        JavaSourceLowering.lower(declaration);
        String source = new JavaPrinter().print(declaration);
        Path input = temp.resolve("Program.java"); Files.writeString(input, source);
        Path classes = Files.createDirectory(temp.resolve("classes"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var writer = new StringWriter();
        assertTrue(IsolatedJavac.compile(java.util.List.of(input), classes, java.util.List.of(), diagnostics, writer, manager -> manager),
                () -> diagnostics.getDiagnostics() + "\n" + writer + "\n" + source);
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            return loader.loadClass("Program").getMethod("run").invoke(null);
        }
    }
}
