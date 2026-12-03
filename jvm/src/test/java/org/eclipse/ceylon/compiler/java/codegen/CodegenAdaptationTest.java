package org.eclipse.ceylon.compiler.java.codegen;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.tools.ToolProvider;
import org.antlr.runtime.CommonToken;
import org.eclipse.ceylon.compiler.java.loader.CeylonModelLoader;
import org.eclipse.ceylon.compiler.java.loader.TypeFactory;
import org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.javatree.*;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;
import org.eclipse.ceylon.model.typechecker.model.Modules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CodegenAdaptationTest {
    @TempDir Path temp;

    @Test void checkedLanguageModelSuppliesPrimitiveAndReferenceTypeDecisions() {
        var checked = CeylonTypechecker.check(java.util.List.of(new SourceUnit("run.ceylon", "sample",
                "shared void run() { value result = 42; }")));
        assertTrue(checked.successful(), () -> checked.diagnostics().toString());
        var unit = checked.units().getFirst().compilationUnit().getUnit();
        var modules = new Modules();
        modules.setLanguageModule(unit.getPackage().getModule().getLanguageModule());
        modules.getListOfModules().add(modules.getLanguageModule());
        var context = new Context();
        context.put(Modules.class, modules);
        var factory = new TypeFactory(context);
        factory.setPackage(unit.getPackage());
        context.put(TypeFactory.class, factory);
        var transformer = CeylonTransformer.getInstance(context);
        transformer.make().at(42);
        var integer = transformer.makeJavaType(unit.getIntegerType());
        var string = transformer.makeJavaType(unit.getStringType());
        assertEquals("long", new JavaPrinter().print(integer));
        assertEquals("java.lang.String", new JavaPrinter().print(string));
        assertEquals(42, integer.pos);
        assertSame(unit.getStringDeclaration(), transformer.loader().getDeclaration(modules.getLanguageModule(),
                "ceylon.language", "ceylon.language.String", null));
    }

    @Test void namedTypesAreFreshAtEachUseAndKeepSourcePositions() {
        var context = new Context();
        var maker = TreeMaker.instance(context);
        var symbols = Symtab.instance(context);
        var naming = Naming.instance(context);
        var first = naming.makeIdent(symbols.stringType);
        maker.at(73);
        var second = naming.makeIdent(symbols.stringType);
        assertNotSame(first, second);
        assertNotSame(symbols.stringType, second);
        assertEquals(Position.NOPOS, first.pos);
        assertEquals(73, second.pos);
        assertEquals(73, ((JCFieldAccess) second).selected.pos);
        assertEquals("java.lang.String", CeylonModelLoader.qualifiedName(second));
        assertEquals("java.lang", CeylonModelLoader.packageName(second));
        assertEquals("org.eclipse.ceylon.compiler.java.language.LazyIterable",
                new JavaPrinter().print(naming.makeIdent(symbols.ceylonLazyIterableType)));
    }

    @Test void primitiveVoidAndBoxedTypesKeepTheCorrectNullabilityAnnotations() {
        var maker = new TreeMaker();
        var annotation = maker.Annotation(maker.qualified("example.Nullable"), List.nil());
        var primitive = new TransformedType(maker.TypeIdent(TypeTag.INT), null, annotation);
        var voidType = new TransformedType(maker.TypeIdent(TypeTag.VOID), null, annotation);
        var boxed = new TransformedType(maker.qualified("java.lang.Integer"), null, annotation);
        assertTrue(primitive.isPrimitive());
        assertFalse(voidType.isPrimitive());
        assertTrue(voidType.isPrimitiveOrVoid());
        assertTrue(primitive.getTypeAnnotations().isEmpty());
        assertTrue(voidType.getTypeAnnotations().isEmpty());
        assertEquals(List.of(annotation), boxed.getTypeAnnotations());
    }

    @Test void radixLiteralsPreserveFullWidthBitPatternsAndOverflowDiagnostics() throws Exception {
        assertEquals(-1L, ExpressionTransformer.literalValue(natural("#ffffffffffffffff")).longValue());
        assertEquals(Long.MIN_VALUE, ExpressionTransformer.literalValue(natural("$1" + "0".repeat(63))).longValue());
        assertEquals(Long.MAX_VALUE, ExpressionTransformer.literalValue(natural("9223372036854775807")).longValue());
        var error = assertThrows(ErroneousException.class,
                () -> ExpressionTransformer.literalValue(natural("#10000000000000000")));
        assertTrue(error.getMessage().contains("more than 64 bits"));
    }

    @Test void copiedInitializerBodiesRunIndependentlyAndRetainNestedPositions() throws Exception {
        var context = new Context();
        var maker = TreeMaker.instance(context);
        var names = Names.instance(context);
        maker.at(61);
        var singleton = TreeTools.apply(maker, List.of(maker.qualified("java.lang.Integer")),
                maker.qualified("java.util.Collections.singletonList"), List.of(maker.Literal(21)));
        var value = maker.Apply(List.nil(), maker.Select(singleton, names.fromString("get")), List.of(maker.Literal(0)));
        var original = maker.at(61).Block(0, List.of(maker.Exec(maker.Assign(
                maker.Ident(names.fromString("value")), value))));
        var copied = TreeTools.copy(original);
        ((JCAssign) ((JCExpressionStatement) copied.stats.head).expr).rhs = maker.at(89).Literal(22);
        assertEquals(61, copied.pos);
        assertEquals(61, copied.stats.head.pos);
        assertEquals(61, ((JCExpressionStatement) copied.stats.head).expr.pos);
        var unit = maker.TopLevel(List.nil(), null, List.of(maker.ClassDef(maker.Modifiers(Flags.PUBLIC),
                names.fromString("Program"), List.nil(), null, List.nil(), List.of(
                    maker.VarDef(maker.Modifiers(0), names.fromString("value"), maker.TypeIdent(TypeTag.INT), null),
                    maker.MethodDef(maker.Modifiers(Flags.PUBLIC), names.init, null, List.nil(), List.nil(), List.nil(), original, null),
                    maker.MethodDef(maker.Modifiers(Flags.PUBLIC), names.init, null, List.nil(), List.of(
                        maker.VarDef(maker.Modifiers(Flags.PARAMETER), names.fromString("ignored"), maker.TypeIdent(TypeTag.INT), null)),
                        List.nil(), copied, null)))));
        var source = temp.resolve("Program.java");
        Files.writeString(source, new JavaPrinter().print(unit));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-d", temp.toString(), source.toString()));
        try (var loader = new URLClassLoader(new java.net.URL[]{temp.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            var type = loader.loadClass("Program");
            var field = type.getDeclaredField("value");
            field.setAccessible(true);
            assertEquals(21, field.get(type.getConstructor().newInstance()));
            assertEquals(22, field.get(type.getConstructor(int.class).newInstance(0)));
        }
    }

    private static Tree.NaturalLiteral natural(String text) {
        return new Tree.NaturalLiteral(new CommonToken(0, text));
    }
}
