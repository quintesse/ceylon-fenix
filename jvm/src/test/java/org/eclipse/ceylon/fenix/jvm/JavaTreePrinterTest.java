package org.eclipse.ceylon.fenix.jvm;

import static org.junit.jupiter.api.Assertions.*;
import static org.eclipse.ceylon.fenix.javatree.Flags.*;
import static org.eclipse.ceylon.fenix.javatree.JCTree.Tag.*;
import java.io.StringWriter;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.fenix.javatree.*;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class JavaTreePrinterTest {
    @TempDir Path temp;
    final Context context = new Context();
    final TreeMaker m = TreeMaker.instance(context);
    final Names names = Names.instance(context);
    final Symtab syms = Symtab.instance(context);
    Name n(String value) { return names.fromString(value); }
    JCExpression id(String name) { return m.Ident(n(name)); }
    JCExpression q(String name) { return m.qualified(name); }
    JCExpression lit(Object value) { return m.Literal(value); }
    JCExpression call(JCExpression target, JCExpression... arguments) { return m.Apply(List.nil(), target, List.from(arguments)); }
    JCExpression select(JCExpression target, String member) { return m.Select(target, n(member)); }
    JCVariableDecl var(String name, JCExpression type, JCExpression init) { return m.VarDef(m.Modifiers(0), n(name), type, init); }
    JCBlock block(JCStatement... statements) { return m.Block(0, List.from(statements)); }
    JCMethodDecl method(long flags, String name, JCExpression type, List<JCVariableDecl> params, JCBlock body) {
        return m.MethodDef(m.Modifiers(flags), n(name), type, List.nil(), params, List.nil(), body, null);
    }
    JCExpression integer() { return m.TypeIdent(TypeTag.INT); }
    JCClassDecl clazz(String name, long flags, JCTree... defs) {
        return m.ClassDef(m.Modifiers(flags), n(name), List.nil(), null, List.nil(), List.from(defs));
    }
    Object run(JCBlock body, JCTree... extra) throws Exception {
        var defs = new ListBuffer<JCTree>().append(method(PUBLIC | STATIC, "run", q("java.lang.Object"), List.nil(), body)).appendList(List.from(extra));
        return compileAndRun(m.TopLevel(List.nil(), null, List.of(m.ClassDef(m.Modifiers(PUBLIC), n("Program"), List.nil(), null, List.nil(), defs.toList()))), "Program");
    }
    Object compileAndRun(JCCompilationUnit unit, String className) throws Exception {
        String source = new JavaPrinter().print(unit, Position.makeLineMap(new char[]{'\n'}, 1, false)).source();
        Path input = temp.resolve("Program.java"); Files.writeString(input, source);
        Path classes = Files.createDirectories(temp.resolve("classes"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var output = new StringWriter();
        assertTrue(IsolatedJavac.compile(java.util.List.of(input), classes, java.util.List.of(), diagnostics, output, manager -> manager),
                () -> diagnostics.getDiagnostics() + "\n" + output + "\n" + source);
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            return loader.loadClass(className).getMethod("run").invoke(null);
        }
    }

    @Test void interfaceSuperclassSlotIsNotASourceSuperinterface() throws Exception {
        var base = m.ClassDef(m.Modifiers(INTERFACE), n("Base"), List.nil(), q("java.lang.Object"),
                List.nil(), List.nil());
        var child = m.ClassDef(m.Modifiers(INTERFACE), n("Child"), List.nil(), q("java.lang.Object"),
                List.of(id("Base"), q("java.io.Serializable")), List.nil());
        var implementation = m.ClassDef(m.Modifiers(STATIC), n("Implementation"), List.nil(), null,
                List.of(id("Child")), List.nil());
        assertEquals(true, run(block(m.Return(m.TypeTest(
                m.NewClass(null, List.nil(), id("Implementation"), List.nil(), null), id("Base")))),
                base, child, implementation));
    }

    @Test void nestedEnclosingThisOmitsAllEnclosingTypeArguments() throws Exception {
        m.at(0);
        var outerType = m.TypeApply(select(select(id(""), "Program"), "Outer"), List.of(id("T")));
        var innerType = m.TypeApply(select(outerType, "Inner"), List.of(id("U")));
        var receiver = select(innerType, "this");
        var reader = clazz("Reader", 0, method(PUBLIC, "get", integer(), List.nil(),
                block(m.Return(select(receiver, "value")))));
        var read = method(PUBLIC, "read", integer(), List.nil(), block(reader,
                m.Return(call(select(m.NewClass(null, List.nil(), id("Reader"), List.nil(), null), "get")))));
        var inner = m.ClassDef(m.Modifiers(0), n("Inner"), List.of(m.TypeParameter(n("U"), List.nil())),
                null, List.nil(), List.of(var("value", integer(), lit(7)), read));
        var outer = m.ClassDef(m.Modifiers(STATIC), n("Outer"), List.of(m.TypeParameter(n("T"), List.nil())),
                null, List.nil(), List.of(inner));
        var instance = m.NewClass(null, List.nil(), m.TypeApply(id("Outer"), List.of(q("java.lang.String"))), List.nil(), null);
        var nested = m.NewClass(instance, List.nil(), m.TypeApply(id("Inner"), List.of(q("java.lang.Integer"))), List.nil(), null);
        assertEquals(7, run(block(m.Return(call(select(nested, "read")))), outer));
    }

    @Test void discardedExpressionsRetainEffectsExceptionsAndConditionalBranches() throws Exception {
        var tick = method(STATIC, "tick", integer(), List.nil(),
                block(m.Return(m.Unary(PREINC, id("trace")))));
        var trace = m.VarDef(m.Modifiers(STATIC), n("trace"), integer(), lit(0));
        var nothing = method(STATIC, "nothing", m.TypeIdent(TypeTag.VOID), List.nil(),
                block(m.Exec(m.Unary(PREINC, id("trace")))));
        var badCast = m.TypeCast(q("java.lang.String"), m.TypeCast(q("java.lang.Object"), lit(1)));
        var caught = var("caught", q("java.lang.ClassCastException"), null);
        assertEquals(4, run(block(var("java", q("java.lang.Object"), lit(null)),
                m.Exec(lit(null)), m.Exec(m.Parens(call(id("nothing")))),
                m.Exec(m.Binary(PLUS, call(id("tick")), lit(1))),
                m.Exec(m.Conditional(lit(false), call(id("nothing")), lit(null))),
                m.Exec(m.Conditional(lit(true), call(id("nothing")), lit(null))),
                m.Try(block(m.Exec(badCast)), List.of(m.Catch(caught,
                        block(m.Exec(m.Unary(PREINC, id("trace")))))), null), m.Return(id("trace"))),
                trace, tick, nothing));
    }

    @Test void superValuesUseThisWithoutChangingSuperDispatchOrDelegation() throws Exception {
        var base = clazz("Base", 0, method(PUBLIC, "read", integer(), List.nil(), block(m.Return(lit(1)))));
        var same = call(q("java.util.Objects.equals"), id("super"), id("this"));
        var qualifiedSame = call(q("java.util.Objects.equals"), select(id("Program"), "super"), id("this"));
        var comparison = m.Binary(PLUS, call(select(m.Parens(id("super")), "read")),
                m.Conditional(m.Binary(AND, same, qualifiedSame), lit(10), lit(0)));
        var constructor = m.MethodDef(m.Modifiers(0), n("<init>"), null, List.nil(), List.nil(), List.nil(),
                block(m.Exec(call(id("super")))), null);
        var program = m.ClassDef(m.Modifiers(PUBLIC), n("Program"), List.nil(), id("Base"), List.nil(), List.of(
                constructor, method(PUBLIC, "read", integer(), List.nil(), block(m.Return(lit(2)))),
                method(PUBLIC, "compare", integer(), List.nil(), block(m.Return(comparison))),
                method(PUBLIC | STATIC, "run", q("java.lang.Object"), List.nil(), block(m.Return(call(select(
                        m.NewClass(null, List.nil(), id("Program"), List.nil(), null), "compare")))))));
        assertEquals(11, compileAndRun(m.TopLevel(List.nil(), null, List.of(base, program)), "Program"));
    }

    @Test void arithmeticGroupingAndUnaryTokenBoundaries() throws Exception {
        // 10 - (5 - 2), then multiply by a negated negative: losing either grouping changes the result.
        var expr = m.Binary(MUL, m.Binary(MINUS, lit(10), m.Binary(MINUS, lit(5), lit(2))), m.Unary(NEG, lit(-2)));
        assertEquals(14, run(block(m.Return(expr))));
    }

    static Stream<Arguments> binaryOperators() {
        return Stream.of(Arguments.of(PLUS, 8), Arguments.of(MINUS, 4), Arguments.of(MUL, 12), Arguments.of(DIV, 3),
                Arguments.of(MOD, 0), Arguments.of(SL, 24), Arguments.of(SR, 1), Arguments.of(USR, 1),
                Arguments.of(BITOR, 6), Arguments.of(BITAND, 2), Arguments.of(BITXOR, 4), Arguments.of(EQ, false),
                Arguments.of(NE, true), Arguments.of(LT, false), Arguments.of(GT, true), Arguments.of(LE, false), Arguments.of(GE, true));
    }
    @ParameterizedTest @MethodSource("binaryOperators") void binaryOperatorSemantics(JCTree.Tag tag, Object expected) throws Exception {
        assertEquals(expected, run(block(m.Return(m.Binary(tag, lit(6), lit(2))))));
    }

    static Stream<Arguments> assignmentOperators() {
        return Stream.of(Arguments.of(PLUS_ASG, 8), Arguments.of(MINUS_ASG, 4), Arguments.of(MUL_ASG, 12), Arguments.of(DIV_ASG, 3),
                Arguments.of(MOD_ASG, 0), Arguments.of(SL_ASG, 24), Arguments.of(SR_ASG, 1), Arguments.of(USR_ASG, 1),
                Arguments.of(BITOR_ASG, 6), Arguments.of(BITAND_ASG, 2), Arguments.of(BITXOR_ASG, 4));
    }
    @ParameterizedTest @MethodSource("assignmentOperators") void compoundAssignmentSemantics(JCTree.Tag tag, int expected) throws Exception {
        assertEquals(expected, run(block(var("x", integer(), lit(6)), m.Exec(m.Assignop(tag, id("x"), lit(2))), m.Return(id("x")))));
    }

    @Test void assignmentsCastsConditionalsAndShortCircuiting() throws Exception {
        var choose = m.Conditional(m.Binary(OR, m.Binary(AND, lit(false), m.Binary(GT, m.Unary(PREINC, id("x")), lit(0))),
                m.TypeTest(id("value"), m.Type(syms.stringType))),
                m.TypeCast(integer(), m.Parens(m.Assign(id("x"), lit(17)))), lit(0));
        assertEquals(17, run(block(var("x", integer(), lit(0)), var("value", m.Type(syms.objectType), lit("yes")), m.Return(choose))));
    }

    @Test void loopsLabelsSwitchTryCatchFinallyAndSynchronized() throws Exception {
        var loop = m.ForLoop(List.of(var("i", integer(), lit(0)), var("j", integer(), lit(0))),
                m.Binary(LT, id("i"), lit(5)), List.of(m.Exec(m.Unary(POSTINC, id("i"))), m.Exec(m.Unary(POSTINC, id("j")))),
                block(m.If(m.Binary(EQ, id("i"), lit(1)), m.Continue(n("outer")), null),
                        m.Switch(id("i"), List.of(m.Case(lit(3), List.of(m.Break(n("outer")))),
                                m.Case(null, List.of(m.Exec(m.Assignop(PLUS_ASG, id("sum"), id("j"))), m.Break(null)))))));
        var attempt = m.Try(block(m.Throw(m.NewClass(null, List.nil(), q("java.lang.IllegalStateException"), List.nil(), null))),
                List.of(m.Catch(var("error", q("java.lang.IllegalStateException"), null), block(m.Exec(m.Assignop(PLUS_ASG, id("sum"), lit(10)))))),
                block(m.Exec(m.Assignop(PLUS_ASG, id("sum"), lit(100)))));
        assertEquals(117, run(block(var("sum", integer(), lit(0)), m.Labelled(n("outer"), loop),
                m.DoLoop(block(m.Exec(m.Unary(PREINC, id("sum")))), m.Binary(LT, id("sum"), lit(3))),
                m.WhileLoop(m.Binary(LT, id("sum"), lit(5)), m.Exec(m.Unary(POSTINC, id("sum")))),
                m.ForeachLoop(var("v", integer(), null), m.NewArray(integer(), List.nil(), List.of(lit(1), lit(1))), m.Exec(m.Assignop(PLUS_ASG, id("sum"), id("v")))),
                m.Synchronized(q("Program.class"), block(attempt)), m.Assert(m.Binary(EQ, id("sum"), lit(117)), lit("bad sum")), m.Skip(), m.Return(id("sum")))));
    }

    @Test void danglingElseBindsToItsTreeAndEmptyReturnPrints() throws Exception {
        var helper = method(STATIC, "nothing", m.TypeIdent(TypeTag.VOID), List.nil(), block(m.Return(null)));
        assertEquals(2, run(block(var("x", integer(), lit(0)),
                m.If(lit(true), m.If(lit(false), m.Exec(m.Assign(id("x"), lit(1))), null), m.Exec(m.Assign(id("x"), lit(9)))),
                m.Exec(call(id("nothing"))), m.Return(m.Binary(PLUS, id("x"), lit(2)))), helper));
    }

    @Test void arraysWithDimensionsInitializersAndNestedInitializers() throws Exception {
        var ints = m.TypeArray(integer());
        assertEquals(12, run(block(var("a", m.TypeArray(ints), m.NewArray(ints, List.of(lit(2)), null)),
                m.Exec(m.Assign(m.Indexed(id("a"), lit(0)), m.NewArray(integer(), List.nil(), List.of(lit(7), lit(5))))),
                var("b", m.TypeArray(ints), m.NewArray(ints, List.nil(), List.of(m.NewArray(null, null, List.of(lit(0)))))),
                m.Return(m.Binary(PLUS, m.Indexed(m.Indexed(id("a"), lit(0)), lit(0)), m.Indexed(m.Indexed(id("a"), lit(0)), lit(1)))))));
    }

    @Test void indexingArrayCreationDoesNotBecomeAnotherAllocationDimension() throws Exception {
        var created = m.NewArray(integer(), List.of(lit(2)), null);
        assertEquals(0, run(block(m.Return(m.Indexed(created, lit(0))))));
        var initialized = m.NewArray(integer(), List.nil(), List.of(lit(3)));
        assertEquals(3, run(block(m.Return(m.Indexed(initialized, lit(0))))));
        assertEquals(2, run(block(m.Return(select(created, "length")))));
    }

    @Test void genericsWildcardBoundsAnonymousClassesAndExplicitTypeArguments() throws Exception {
        var t = m.TypeParameter(n("T"), List.of(q("java.lang.Number"), m.TypeApply(q("java.lang.Comparable"), List.of(id("T")))));
        var identity = m.MethodDef(m.Modifiers(PUBLIC | STATIC), n("identity"), id("T"), List.of(t), List.of(var("value", id("T"), null)),
                List.nil(), block(m.Return(id("value"))), null);
        var supplier = m.TypeApply(q("java.util.function.Supplier"), List.of(q("java.lang.String")));
        var anon = m.AnonymousClassDef(m.Modifiers(0), List.of(method(PUBLIC, "get", q("java.lang.String"), List.nil(), block(m.Return(lit("ok"))))));
        var wildcard = m.Wildcard(m.TypeBoundKind(BoundKind.EXTENDS), q("java.lang.Number"));
        var any = m.Wildcard(m.TypeBoundKind(BoundKind.UNBOUND), null);
        var lower = m.Wildcard(m.TypeBoundKind(BoundKind.SUPER), q("java.lang.Integer"));
        var value = m.Apply(List.of(q("java.lang.Integer")), select(id("Program"), "identity"), List.of(lit(6)));
        assertEquals("ok6", run(block(var("s", supplier, m.NewClass(null, List.nil(), supplier, List.nil(), anon)),
                var("upper", m.TypeApply(q("java.util.List"), List.of(wildcard)), m.NewClass(null, List.nil(), m.TypeApply(q("java.util.ArrayList"), List.of(q("java.lang.Integer"))), List.nil(), null)),
                var("lower", m.TypeApply(q("java.util.List"), List.of(lower)), lit(null)),
                var("any", m.TypeApply(q("java.util.List"), List.of(any)), id("upper")),
                m.Return(m.Binary(PLUS, call(select(id("s"), "get")), value))), identity));
    }

    @Test void declarationsConstructorsInterfacesAnnotationsVarargsAndImports() throws Exception {
        var mark = clazz("Mark", Flags.ANNOTATION | INTERFACE, m.MethodDef(m.Modifiers(0), n("value"), integer(), List.nil(), List.nil(), List.nil(), null, lit(4)));
        var itf = m.ClassDef(m.Modifiers(INTERFACE), n("Value"), List.nil(), null, List.nil(), List.of(method(PUBLIC | ABSTRACT, "get", integer(), List.nil(), null)));
        var ctor = method(PUBLIC, "<init>", null, List.nil(), block(m.Exec(m.Assign(select(id("this"), "value"), lit(9)))));
        var implementation = m.ClassDef(m.Modifiers(STATIC, List.of(m.Annotation(id("Mark"), List.of(m.Assign(id("value"), lit(2)))))), n("Impl"), List.nil(),
                m.QualIdent(syms.objectType), List.of(id("Value")), List.of(var("value", integer(), null), ctor, method(PUBLIC, "get", integer(), List.nil(), block(m.Return(id("value"))))));
        var args = m.VarDef(m.Modifiers(PARAMETER | VARARGS), n("values"), m.TypeArray(integer()), null);
        var count = method(STATIC | VARARGS, "count", integer(), List.of(args), block(m.Return(select(m.Ident(args), "length"))));
        var staticField = m.VarDef(m.Modifiers(STATIC), n("initialized"), integer(), null);
        var initializer = m.Block(STATIC, List.of(m.Exec(m.Assign(id("initialized"), lit(1)))));
        var answer = m.Binary(PLUS, m.Binary(PLUS, call(select(m.NewClass(null, List.nil(), id("Impl"), List.nil(), null), "get")), call(id("count"), lit(1), lit(2))), id("initialized"));
        var program = clazz("Program", PUBLIC, implementation, count, staticField, initializer,
                method(PUBLIC | STATIC, "run", m.Type(syms.objectType), List.nil(), block(var("unused", id("ArrayList"), m.NewClass(null, List.nil(), id("ArrayList"), List.nil(), null)), m.Return(answer))));
        var unit = m.TopLevel(List.nil(), q("printer.test"), List.of(m.Import(q("java.util.ArrayList"), false),
                m.Import(q("java.lang.Math.abs"), true), mark, itf, program));
        assertEquals(12, compileAndRun(unit, "printer.test.Program"));
    }

    @Test void qualifiedInnerClassCreationAndTryResources() throws Exception {
        var inner = clazz("Inner", PUBLIC, method(PUBLIC, "read", integer(), List.nil(), block(m.Return(lit(5)))));
        var outer = clazz("Outer", STATIC, inner);
        var resource = var("resource", m.QualIdent(n("java.io.StringReader")), m.NewClass(null, List.nil(), q("java.io.StringReader"), List.of(lit("A")), null));
        var read = m.Try(List.of(resource), block(m.Return(m.Binary(PLUS, call(select(id("resource"), "read")),
                call(select(m.NewClass(m.NewClass(null, List.nil(), id("Outer"), List.nil(), null), List.nil(), id("Inner"), List.nil(), null), "read"))))),
                List.of(m.Catch(var("error", q("java.io.IOException"), null), block(m.Throw(m.NewClass(null, List.nil(), q("java.lang.RuntimeException"), List.of(id("error")), null))))), null);
        assertEquals(70, run(block(read), outer));
    }

    @Test void literalsRoundTripTheirValuesAndEscapes() throws Exception {
        String text = "quote\" slash\\ line\n tab\t return\r form\f back\b nul\0 next7 literal\\u000a '\u007f \u2028 \ud83d\ude00 \ud800";
        assertEquals(text, run(block(m.Return(lit(text)))));
        assertEquals('\'', run(block(m.Return(m.Literal(TypeTag.CHAR, (int) '\'')))));
        assertEquals(true, run(block(m.Return(m.Literal(TypeTag.BOOLEAN, 1)))));
        assertNull(run(block(m.Return(m.Literal(TypeTag.BOT, null)))));
        assertEquals(Long.MIN_VALUE, run(block(m.Return(lit(Long.MIN_VALUE)))));
        assertEquals(Integer.MIN_VALUE, run(block(m.Return(lit(Integer.MIN_VALUE)))));
        assertEquals(-0.0, run(block(m.Return(lit(-0.0)))));
        assertEquals(Float.NaN, run(block(m.Return(lit(Float.NaN)))));
        assertEquals(Double.POSITIVE_INFINITY, run(block(m.Return(lit(Double.POSITIVE_INFINITY)))));
        assertEquals(Float.NEGATIVE_INFINITY, run(block(m.Return(lit(Float.NEGATIVE_INFINITY)))));
    }

    @Test void floatingAssociativityAndUnaryOperators() throws Exception {
        assertEquals(0.0, run(block(m.Return(m.Binary(PLUS, lit(1e20), m.Binary(PLUS, lit(-1e20), lit(3.0)))))));
        assertEquals(0, run(block(var("x", integer(), lit(1)), m.Exec(m.Unary(PREDEC, id("x"))), m.Exec(m.Unary(POSTDEC, id("x"))),
                m.Return(m.Unary(POS, m.Unary(COMPL, id("x")))))));
        assertEquals(false, run(block(m.Return(m.Unary(NOT, lit(true))))));
    }

    @Test void legacyNullTypeArgumentListsUseOrdinaryCallsAndConstructors() throws Exception {
        var created = m.NewClass(null, null, q("java.lang.StringBuilder"), List.nil(), null);
        assertEquals("ok", run(block(var("builder", q("java.lang.StringBuilder"), created),
                m.Exec(m.Apply(null, select(id("builder"), "append"), List.of(lit("ok")))),
                m.Return(m.Apply(null, select(id("builder"), "toString"), List.nil())))));
    }

    @Test void receiverParametersConstructorTypeArgumentsAndThrowsClauses() throws Exception {
        var parameter = m.TypeParameter(n("T"), List.nil(), List.nil());
        var genericConstructor = m.MethodDef(m.Modifiers(PUBLIC), names.init, null, List.of(parameter),
                List.of(var("value", id("T"), null)), List.nil(), block(), null);
        var receiver = var("this", id("Program"), null);
        var read = m.MethodDef(m.Modifiers(PUBLIC), n("read"), integer(), List.nil(), receiver, List.nil(),
                List.of(q("java.io.IOException")), block(m.Return(lit(8))), null);
        var instance = m.NewClass(null, List.of(q("java.lang.String")), id("Program"), List.of(lit("x")), null);
        var attempt = m.Try(block(m.Return(call(select(instance, "read")))),
                List.of(m.Catch(var("error", q("java.io.IOException"), null), block(m.Return(lit(0))))), null);
        assertEquals(8, run(block(attempt), genericConstructor, read));
    }

    @Test void allPrimitiveTypesAndTypedLiteralsCompile() throws Exception {
        assertEquals("1:2:z:3:4.5:6.25:true", run(block(
                var("b", m.TypeIdent(TypeTag.BYTE), m.Literal(TypeTag.BYTE, 1)),
                var("s", m.TypeIdent(TypeTag.SHORT), m.Literal(TypeTag.SHORT, 2)),
                var("c", m.TypeIdent(TypeTag.CHAR), m.Literal(TypeTag.CHAR, (int) 'z')),
                var("l", m.TypeIdent(TypeTag.LONG), m.Literal(TypeTag.LONG, 3L)),
                var("f", m.TypeIdent(TypeTag.FLOAT), m.Literal(TypeTag.FLOAT, 4.5f)),
                var("d", m.TypeIdent(TypeTag.DOUBLE), m.Literal(TypeTag.DOUBLE, 6.25)),
                var("bool", m.TypeIdent(TypeTag.BOOLEAN), m.Literal(TypeTag.BOOLEAN, 1)),
                m.Return(call(q("java.lang.String.format"), lit("%s:%s:%s:%s:%s:%s:%s"),
                        id("b"), id("s"), id("c"), id("l"), id("f"), id("d"), id("bool"))))));
    }

    @Test void emptyRootQualifiedNamesPrintAsJavaNames() throws Exception {
        var root = m.Select(m.Select(m.Select(m.Ident(names.empty), n("java")), n("lang")), n("Integer"));
        assertEquals(7, run(block(m.Return(call(select(root, "valueOf"), lit(7))))));
    }

    @Test void unloweredAndInvalidTreesFailClearlyEvenWhenNested() {
        var let = m.at(42).LetExpr(var("v", integer(), lit(1)), id("v"));
        var error = assertThrows(IllegalArgumentException.class, () -> new JavaPrinter().print(block(m.Return(let))));
        assertTrue(error.getMessage().contains("LetExpr must be lowered"));
        assertTrue(error.getMessage().contains("42"));
        assertThrows(IllegalArgumentException.class, () -> new JavaPrinter().print(m.Erroneous()));
        assertThrows(IllegalArgumentException.class, () -> new JavaPrinter().print(m.Erroneous(List.of(lit(1)))));
        assertThrows(IllegalArgumentException.class, () -> new JavaPrinter().print(m.LetExpr(List.nil(), lit(1))));
        assertThrows(IllegalArgumentException.class, () -> new JavaPrinter().print(m.LetExpr(var("v", integer(), lit(0)), List.nil(), id("v"))));
        assertThrows(IllegalArgumentException.class, () -> new JavaPrinter().print(m.LetExpr(List.of(var("v", integer(), lit(0))), List.nil(), id("v"))));
        assertThrows(IllegalArgumentException.class, () -> new JavaPrinter().print(m.LetExpr(List.nil(), List.of(var("v", integer(), lit(0))), List.nil(), id("v"))));
    }
}
