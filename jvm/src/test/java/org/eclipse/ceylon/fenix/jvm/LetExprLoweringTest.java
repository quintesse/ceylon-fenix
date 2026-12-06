package org.eclipse.ceylon.fenix.jvm;

import static org.junit.jupiter.api.Assertions.*;
import static org.eclipse.ceylon.fenix.javatree.Flags.*;
import static org.eclipse.ceylon.fenix.javatree.JCTree.Tag.*;
import java.io.StringWriter;
import java.net.URLClassLoader;
import java.nio.file.*;
import javax.tools.*;
import org.eclipse.ceylon.fenix.javatree.*;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LetExprLoweringTest {
    @TempDir Path temp;
    final TreeMaker m = new TreeMaker();
    final Names names = new Names();
    JCExpression id(String name) { return m.Ident(names.fromString(name)); }
    JCExpression integer() { return m.TypeIdent(TypeTag.INT); }
    JCVariableDecl var(String name, JCExpression init) { return m.VarDef(m.Modifiers(0), names.fromString(name), integer(), init); }
    JCBlock block(JCStatement... statements) { return m.Block(0, List.from(statements)); }
    JCExpression call(String name, JCExpression... arguments) { return m.Apply(List.nil(), id(name), List.from(arguments)); }
    JCMethodDecl method(long flags, String name, JCExpression type, List<JCVariableDecl> params, JCBlock body) {
        return m.MethodDef(m.Modifiers(flags), names.fromString(name), type, List.nil(), params, List.nil(), body, null);
    }
    JCExpression let(String name, JCExpression value) { return m.LetExpr(var(name, value), id(name)); }

    @Test void hoistingPreservesMutableLocalUpdatesAndNestedDefinitions() throws Exception {
        var let = m.LetExpr(List.of(var("v", m.Literal(3))), List.of(m.Exec(m.Assign(id("x"), id("v")))), m.Binary(PLUS, id("x"), let("nested", m.Literal(4))));
        assertEquals(7, run(block(var("x", m.Literal(0)), m.Return(let))));
    }

    @Test void helperRetainsArgumentAndOperandEvaluationOrder() throws Exception {
        var tick = method(STATIC, "tick", integer(), List.of(var("v", null)),
                block(m.Exec(m.Assign(id("trace"), m.Binary(PLUS, m.Binary(MUL, id("trace"), m.Literal(10)), id("v")))),
                        m.Return(id("v"))));
        var combine = method(STATIC, "combine", integer(), List.of(var("a", null), var("b", null)), block(m.Return(id("trace"))));
        var trace = m.VarDef(m.Modifiers(STATIC), names.fromString("trace"), integer(), m.Literal(0));
        assertEquals(12, run(block(m.Return(call("combine", call("tick", m.Literal(1)), let("v", call("tick", m.Literal(2)))))),
                trace, tick, combine));
    }

    @Test void helpersPreserveShortCircuitAndConditionalBranches() throws Exception {
        var boom = method(STATIC, "boom", integer(), List.nil(), block(m.Throw(m.NewClass(null, List.nil(),
                m.qualified("java.lang.AssertionError"), List.nil(), null))));
        var condition = m.Binary(AND, m.Literal(false), m.Binary(EQ, m.Literal(0), let("v", call("boom"))));
        assertEquals(9, run(block(m.Return(m.Conditional(condition, let("bad", call("boom")), let("ok", m.Literal(9))))), boom));
    }

    @Test void loopHelpersReadCurrentMutableLocalsOnEveryIteration() throws Exception {
        var condition = m.LetExpr(var("test", m.Binary(LT, id("i"), m.Literal(3))), id("test"));
        // The temporary is boolean; it is deliberately not constrained by a lambda capture.
        ((JCVariableDecl) condition.defs.head).vartype = m.TypeIdent(TypeTag.BOOLEAN);
        assertEquals(3, run(block(var("i", m.Literal(0)), m.WhileLoop(condition,
                block(m.Exec(m.Unary(POSTINC, id("i"))))), m.Return(id("i")))));
    }

    @Test void instanceHelpersRetainThisAndFieldAccess() throws Exception {
        var field = var("value", m.Literal(8));
        var read = method(PUBLIC, "read", integer(), List.nil(), block(m.Return(m.Binary(PLUS, m.Literal(1),
                let("v", m.Select(id("this"), names.fromString("value")))))));
        var instance = m.NewClass(null, List.nil(), id("Program"), List.nil(), null);
        assertEquals(9, run(block(m.Return(m.Apply(List.nil(), m.Select(instance, names.fromString("read")), List.nil()))), field, read));
    }

    @Test void genericHelpersRetainMethodTypeParameters() throws Exception {
        var generic = method(STATIC, "identity", id("T"), List.of(m.VarDef(m.Modifiers(PARAMETER), names.fromString("value"), id("T"), null)),
                block(m.Return(m.Conditional(m.Literal(true), m.LetExpr(m.VarDef(m.Modifiers(0), names.fromString("v"), id("T"), id("value")), id("v")), id("value")))));
        generic.typarams = List.of(m.TypeParameter(names.fromString("T"), List.nil()));
        assertEquals("ok", run(block(m.Return(call("identity", m.Literal("ok")))), generic));
    }

    @Test void helpersRetainDeclaredCheckedExceptions() throws Exception {
        var fail = method(STATIC, "fail", integer(), List.nil(), block(m.Throw(m.NewClass(null, List.nil(),
                m.qualified("java.io.IOException"), List.of(m.Literal("expected")), null))));
        fail.thrown = List.of(m.qualified("java.io.IOException"));
        var read = method(STATIC, "read", integer(), List.nil(), block(m.Return(m.Binary(PLUS, m.Literal(1), let("v", call("fail"))))));
        read.thrown = fail.thrown;
        var caught = m.VarDef(m.Modifiers(0), names.fromString("caught"), m.qualified("java.io.IOException"), null);
        assertEquals(7, run(block(m.Try(block(m.Return(call("read"))),
                List.of(m.Catch(caught, block(m.Return(m.Literal(7))))), null)), fail, read));
    }

    @Test void checkedResultTypeSupportsCallsUnavailableToSyntaxInference() throws Exception {
        var text = method(STATIC, "text", m.qualified("java.lang.String"), List.nil(), block(m.Return(m.Literal("ok"))));
        var let = m.LetExpr(List.of(var("unused", m.Literal(1))), call("text"))
                .withResultType(m.qualified("java.lang.String"));
        assertEquals("value=ok", run(block(m.Return(m.Binary(PLUS, m.Literal("value="), let))), text));
    }

    @Test void helpersShareMutableLocalAndParameterBindings() throws Exception {
        var update = m.LetExpr(List.of(m.Exec(m.Assign(id("x"), m.Literal(2)))), id("x"));
        var read = method(STATIC, "read", integer(), List.of(var("x", null)),
                block(var("value", m.Binary(PLUS, m.Literal(10), update)), m.Return(m.Binary(PLUS, id("value"), id("x")))));
        var condition = m.LetExpr(List.of(m.Exec(m.Unary(PREINC, id("i")))), m.Binary(LT, id("i"), m.Literal(3)));
        assertEquals(17, run(block(var("i", m.Literal(0)), m.WhileLoop(condition, block()),
                m.Return(m.Binary(PLUS, call("read", m.Literal(0)), id("i")))), read));
    }

    @Test void helperWritesRemainVisibleWhenItThrows() throws Exception {
        var fail = method(STATIC, "fail", integer(), List.nil(), block(m.Throw(m.NewClass(null, List.nil(),
                m.qualified("java.io.IOException"), List.nil(), null))));
        fail.thrown = List.of(m.qualified("java.io.IOException"));
        var update = m.LetExpr(List.of(m.Exec(m.Assign(id("x"), m.Literal(7))), m.Exec(call("fail"))), id("x"));
        var caught = m.VarDef(m.Modifiers(0), names.fromString("caught"), m.qualified("java.io.IOException"), null);
        var read = method(STATIC, "read", integer(), List.of(var("x", null)), block(m.Try(
                block(m.Return(m.Binary(PLUS, m.Literal(0), update))), List.of(m.Catch(caught, block(m.Return(id("x"))))), null)));
        read.thrown = fail.thrown;
        assertEquals(7, run(block(m.Try(block(m.Return(call("read", m.Literal(0)))),
                List.of(m.Catch(caught, block(m.Return(m.Literal(-1))))), null)), fail, read));
    }

    @Test void mutableGenericParametersKeepTheirErasedArrayComponent() throws Exception {
        var x = m.VarDef(m.Modifiers(PARAMETER), names.fromString("x"), id("T"), null);
        var y = m.VarDef(m.Modifiers(PARAMETER), names.fromString("y"), id("T"), null);
        var update = m.LetExpr(List.of(m.Exec(m.Assign(id("x"), id("y")))), id("x"));
        var read = method(STATIC, "read", id("T"), List.of(x, y), block(m.Return(m.Conditional(m.Literal(true), update, id("x")))));
        read.typarams = List.of(m.TypeParameter(names.fromString("T"), List.nil()));
        assertEquals("b", run(block(m.Return(call("read", m.Literal("a"), m.Literal("b")))), read));
    }

    @Test void independentLetBindingsMayShadowAndReuseTheSameSyntax() throws Exception {
        var shared = m.LetExpr(var("x", m.Literal(2)), id("x"));
        assertEquals(54, run(block(var("x", m.Literal(5)), var("first", shared), var("second", shared),
                m.Return(m.Binary(PLUS, m.Binary(MUL, id("x"), m.Literal(10)), m.Binary(PLUS, id("first"), id("second")))))));
    }

    @Test void repeatedLocalClassDefinitionsKeepTheirOwnScopes() throws Exception {
        var local = m.ClassDef(m.Modifiers(0), names.fromString("Local"), List.nil(), null, List.nil(),
                List.of(method(0, "read", integer(), List.nil(), block(m.Return(m.Literal(3))))));
        var creation = m.NewClass(null, List.nil(), id("Local"), List.nil(), null);
        var shared = m.LetExpr(List.of(local), m.Apply(List.nil(), m.Select(creation, names.fromString("read")), List.nil()))
                .withResultType(integer());
        assertEquals(6, run(block(var("first", shared), var("second", shared), m.Return(m.Binary(PLUS, id("first"), id("second"))))));
    }

    @Test void conditionalHelpersKeepLocalClassIdentityAndCapturedState() throws Exception {
        var local = m.ClassDef(m.Modifiers(0), names.fromString("Local"), List.nil(), null, List.nil(),
                List.of(method(0, "read", integer(), List.nil(), block(m.Return(id("value"))))));
        var creation = m.NewClass(null, List.nil(), id("Local"), List.nil(), null);
        var value = m.VarDef(m.Modifiers(FINAL), names.fromString("value"), integer(), m.Literal(7));
        var expression = m.LetExpr(List.of(m.VarDef(m.Modifiers(0), names.fromString("v"), id("Local"), creation)),
                m.Apply(List.nil(), m.Select(id("v"), names.fromString("read")), List.nil())).withResultType(integer());
        assertEquals(7, run(block(value, local, m.Return(m.Conditional(m.Literal(true), expression, m.Literal(0))))));
    }

    @Test void lexicalHelpersKeepEnclosingThisAndGenericMethodIdentity() throws Exception {
        var local = m.ClassDef(m.Modifiers(0), names.fromString("Local"), List.nil(), null, List.nil(),
                List.of(method(0, "read", id("T"), List.nil(), block(m.Return(id("value"))))));
        var creation = m.NewClass(null, List.nil(), id("Local"), List.nil(), null);
        var expression = m.LetExpr(List.of(m.VarDef(m.Modifiers(0), names.fromString("v"), id("Local"), creation)),
                m.Apply(List.nil(), m.Select(id("v"), names.fromString("read")), List.nil())).withResultType(id("T"));
        var parameter = m.VarDef(m.Modifiers(PARAMETER | FINAL), names.fromString("value"), id("T"), null);
        var read = method(0, "read", id("T"), List.of(parameter), block(local,
                m.Return(m.Conditional(m.Select(id("this"), names.fromString("flag")), expression, id("value")))));
        read.typarams = List.of(m.TypeParameter(names.fromString("T"), List.nil()));
        var flag = m.VarDef(m.Modifiers(0), names.fromString("flag"), m.TypeIdent(TypeTag.BOOLEAN), m.Literal(true));
        assertEquals("ok", run(block(m.Return(m.Apply(List.nil(), m.Select(
                m.NewClass(null, List.nil(), id("Program"), List.nil(), null), names.fromString("read")), List.of(m.Literal("ok"))))), flag, read));
    }

    private Object run(JCBlock body, JCTree... extra) throws Exception {
        var members = new ListBuffer<JCTree>().append(method(PUBLIC | STATIC, "run", m.qualified("java.lang.Object"), List.nil(), body))
                .appendList(List.from(extra));
        var declaration = m.ClassDef(m.Modifiers(PUBLIC), names.fromString("Program"), List.nil(), null, List.nil(), members.toList());
        LetExprLowering.lower(declaration);
        var source = new JavaPrinter().print(m.TopLevel(List.nil(), null, List.of(declaration)));
        var input = temp.resolve("Program.java");
        Files.writeString(input, source);
        var classes = Files.createDirectory(temp.resolve("classes"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var writer = new StringWriter();
        assertTrue(IsolatedJavac.compile(java.util.List.of(input), classes, java.util.List.of(), diagnostics, writer, manager -> manager),
                () -> diagnostics.getDiagnostics() + "\n" + writer + "\n" + source);
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            return loader.loadClass("Program").getMethod("run").invoke(null);
        }
    }
}
