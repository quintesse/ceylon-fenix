package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.ParameterizedType;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNominalRuntime;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Source projections and linkage checks for Boolean and the native iterator helpers. */
final class NominalRuntimeProduct {
    static final String BOOLEAN = "ceylon.language.Boolean";
    static final String PARSER = "ceylon.language.parseBoolean_";
    static final String FAILURE = "ceylon.language.ParseException";
    private static final String BASE = "ceylon.language.impl.BaseIterator";
    private static final String SUPPORT = "org.eclipse.ceylon.compiler.java.";
    private static final String DESCRIPTOR = SUPPORT + "runtime.model.TypeDescriptor";
    static final String BINDINGS = "nominal-bindings.tsv";
    private static final String OMISSIONS = """
            Descriptor subtype queries and metamodel conversion\tNo declaration or supertype model is provided by this projection
            Nonstatic member, local, anonymous, hidden, primitive and array owners\tThese JVM owners require shapes outside the closed nominal ABI
            Source-generated reification and other native collections\tOnly the selected Boolean owners and BaseIterator supply reified descriptors
            Other ceylon.language.impl.bases declarations\tThe original source is checked and only BaseIterator is emitted
            ParseException, parseBoolean and BaseIterator documentation\tChecked source metadata is omitted from these Java projections
            AbstractAnnotation and StaticAnnotation class and constructor shells\tOnly Java annotation interfaces used by native sources are emitted
            """;

    static String omissions(boolean optional) {
        return optional ? OMISSIONS
                : "Unions, intersections, null, variance overrides and tuple descriptors\tThe descriptor ABI accepts only closed nominal JVM applications\n"
                    + OMISSIONS;
    }

    private NominalRuntimeProduct() {}

    static Map<String, String> emit(VerifiedNominalRuntime checked, Map<String, String> generated) {
        var constructor = checked.failure().getDeclarationModel();
        var parameter = constructor.getParameterList().getParameters().getFirst().getName();
        generated.put(path(FAILURE), """
                package ceylon.language;
                public class %s extends Exception {
                    public %s(java.lang.String %s) { super(%s); }
                }
                """.formatted(constructor.getName(), constructor.getName(), parameter, parameter));
        var base = checked.baseIterator().getDeclarationModel();
        var type = base.getTypeParameters().getFirst().getName();
        var protocol = base.getSatisfiedTypes().getFirst().getDeclaration().getName();
        generated.put(path(BASE), """
                package ceylon.language.impl;
                import ceylon.language.%s;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                public abstract class %s<%s> implements %s<%s>, ReifiedType {
                    private final TypeDescriptor $reified$Element;
                    public %s(TypeDescriptor element) {
                        this.$reified$Element = java.util.Objects.requireNonNull(element, "Element descriptor");
                    }
                    public TypeDescriptor $getType$() {
                        return TypeDescriptor.klass(%s.class, $reified$Element);
                    }
                }
                """.formatted(protocol, base.getName(), type, protocol, type, base.getName(), base.getName()));

        var source = new StringBuilder("package ceylon.language;\npublic final class parseBoolean_ {\n"
                + "    private parseBoolean_() {}\n");
        var optional = checked.optionalParser().getDeclarationModel().getName();
        var parser = checked.parser().getDeclarationModel().getName();
        source.append("""
                    public static Boolean %s(java.lang.String string) {
                        if (string != null && %s(string) instanceof Boolean result) return result;
                        return null;
                    }
                    public static java.lang.Object %s(java.lang.String string) {
                        return switch (string) {
                """.formatted(optional, parser, parser));
        var arms = checked.cases().getSwitchCaseList();
        for (var arm : arms.getCaseClauses()) {
            var match = (Tree.MatchCase) arm.getCaseItem();
            var literal = (Tree.StringLiteral) match.getExpressionList().getExpressions().getFirst().getTerm();
            var read = (Tree.BaseMemberExpression) arm.getExpression().getTerm();
            source.append("            case ").append(JavaEmitter.quote(literal.getText())).append(" -> ")
                    .append(read.getDeclaration().getName()).append("_.get_();\n");
        }
        var failure = (Tree.InvocationExpression) arms.getElseClause().getExpression().getTerm();
        var argument = (Tree.ListedArgument) failure.getPositionalArgumentList().getPositionalArguments().getFirst();
        var message = (Tree.StringLiteral) argument.getExpression().getTerm();
        source.append("            default -> new ").append(constructor.getName()).append("(")
                .append(JavaEmitter.quote(message.getText())).append(");\n")
                .append("        };\n    }\n")
                .append("""
                        public static java.lang.Boolean $optionalCarrier(Boolean value) {
                            return value == null ? null : java.lang.Boolean.valueOf(value.booleanValue());
                        }
                        public static java.lang.Object $unionCarrier(java.lang.Object value) {
                            return value instanceof Boolean bool ? $optionalCarrier(bool) : value;
                        }
                    }
                    """);
        generated.put(path(PARSER), source.toString());

        return Map.of(BINDINGS, """
                source\tselection\towner\tmember\tdescriptor
                language/src/ceylon/language/ParseException.ceylon\tconstructor delegation\tceylon.language.ParseException\t<init>\t(Ljava/lang/String;)V
                language/src/ceylon/language/impl/bases.ceylon\tIterator<Element> and reified argument\tceylon.language.impl.BaseIterator\t<init>\t(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;)V
                language/src/ceylon/language/impl/bases.ceylon\tclosed base descriptor\tceylon.language.impl.BaseIterator\t$getType$\t()Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
                language/src/ceylon/language/parseBoolean.ceylon\texists and is Boolean\tceylon.language.parseBoolean_\tparseBoolean\t(Ljava/lang/String;)Lceylon/language/Boolean;
                language/src/ceylon/language/parseBoolean.ceylon\tString switch\tceylon.language.parseBoolean_\tparseBooleanInternal\t(Ljava/lang/String;)Ljava/lang/Object;
                language/runtime/ceylon/language/Boolean.java\tunchanged native source\tceylon.language.Boolean\tparse\t(Ljava/lang/String;)Ljava/lang/Object;
                language/runtime/ceylon/language/Boolean.java\tunchanged native source\tceylon.language.Boolean\tinstance\t(Z)Lceylon/language/Boolean;
                language/runtime/ceylon/language/true_.java\tunchanged native source\tceylon.language.true_\tget_\t()Lceylon/language/true_;
                language/runtime/ceylon/language/false_.java\tunchanged native source\tceylon.language.false_\tget_\t()Lceylon/language/false_;
                language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractIterator.java\tunchanged native source\torg.eclipse.ceylon.compiler.java.language.AbstractIterator\t<init>\t(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;)V
                language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.java\tunchanged native source\torg.eclipse.ceylon.compiler.java.language.AbstractArrayIterator\t<init>\t(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;III)V
                language/runtime/org/eclipse/ceylon/compiler/java/runtime/model/ReifiedType.java\tunchanged native source\torg.eclipse.ceylon.compiler.java.runtime.model.ReifiedType\t$getType$\t()Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
                bounded TypeDescriptor.java\tclosed nominal factory\torg.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor\tklass\t(Ljava/lang/Class;[Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;)Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
                bounded TypeDescriptor.java\towner identity\torg.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor\tgetKlass\t()Ljava/lang/Class;
                bounded TypeDescriptor.java\timmutable ordered arguments\torg.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor\targuments\t()Ljava/util/List;
                language/src/ceylon/language/annotations.ceylon\tannotation constraint projection\tceylon.language.AbstractAnnotation$annotation$\t-\t-
                language/src/ceylon/language/annotations.ceylon\tannotation constraint projection\tceylon.language.StaticAnnotation$annotation$\t-\t-
                model/src/org/eclipse/ceylon/compiler/java/metadata/CaseTypes.java\tunchanged annotation\torg.eclipse.ceylon.compiler.java.metadata.CaseTypes\tvalue\t()[Ljava/lang/String;
                model/src/org/eclipse/ceylon/compiler/java/metadata/Class.java\tunchanged annotation\torg.eclipse.ceylon.compiler.java.metadata.Class\t-\t-
                model/src/org/eclipse/ceylon/compiler/java/metadata/Object.java\tunchanged annotation\torg.eclipse.ceylon.compiler.java.metadata.Object\t-\t-
                model/src/org/eclipse/ceylon/compiler/java/metadata/SatisfiedTypes.java\tunchanged annotation\torg.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes\tvalue\t()[Ljava/lang/String;
                model/src/org/eclipse/ceylon/compiler/java/metadata/Transient.java\tunchanged annotation\torg.eclipse.ceylon.compiler.java.metadata.Transient\t-\t-
                model/src/org/eclipse/ceylon/compiler/java/metadata/ValueType.java\tunchanged annotation\torg.eclipse.ceylon.compiler.java.metadata.ValueType\t-\t-
                """);
    }

    private static String path(String owner) { return owner.replace('.', '/') + ".java"; }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var base = loader.loadClass(BASE);
        var descriptor = loader.loadClass(DESCRIPTOR);
        var reified = loader.loadClass(SUPPORT + "runtime.model.ReifiedType");
        var type = loader.loadClass(BOOLEAN);
        var parser = loader.loadClass(PARSER);
        var failure = loader.loadClass(FAILURE);
        var element = base.getTypeParameters()[0];
        var applied = (ParameterizedType) base.getGenericInterfaces()[0];
        if (applied.getRawType() != iterator || !applied.getActualTypeArguments()[0].equals(element)
                || !reified.isAssignableFrom(base) || failure.getSuperclass() != loader.loadClass(LanguageRuntime.EXCEPTION))
            throw new IllegalStateException("Unexpected BaseIterator or ParseException ABI");
        lookup.findConstructor(base, MethodType.methodType(void.class, descriptor));
        lookup.findVirtual(reified, "$getType$", MethodType.methodType(descriptor));
        lookup.findConstructor(failure, MethodType.methodType(void.class, String.class));
        lookup.findStatic(type, "parse", MethodType.methodType(Object.class, String.class));
        lookup.findStatic(parser, "parseBooleanInternal", MethodType.methodType(Object.class, String.class));
        lookup.findStatic(parser, "parseBoolean", MethodType.methodType(type, String.class));
        for (var name : List.of("true_", "false_")) {
            var singleton = loader.loadClass("ceylon.language." + name);
            if (singleton.getSuperclass() != type) throw new IllegalStateException("Unexpected Boolean case: " + name);
            lookup.findStatic(singleton, "get_", MethodType.methodType(singleton));
        }
        var helper = loader.loadClass(SUPPORT + "language.AbstractIterator");
        var array = loader.loadClass(SUPPORT + "language.AbstractArrayIterator");
        if (helper.getSuperclass() != base || array.getSuperclass() != base)
            throw new IllegalStateException("Unexpected native iterator helper superclass");
        lookup.findConstructor(helper, MethodType.methodType(void.class, descriptor));
        lookup.findConstructor(array, MethodType.methodType(void.class, descriptor, int.class, int.class, int.class));
        lookup.findVirtual(array, "next", MethodType.methodType(Object.class));
    }
}
