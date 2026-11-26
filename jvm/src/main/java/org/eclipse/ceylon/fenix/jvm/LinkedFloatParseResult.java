package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked identities and runtime slots for the Float parse-result carrier. */
final class LinkedFloatParseResult {
    static final String BINDINGS = "float-parse-result-bindings.tsv";
    static final String RECORD = """
            role\towner\tmember\tdescriptor
            checked ParseException constructor\tceylon.language.ParseException\t<init>\t(Ljava/lang/String;)V
            inherited Throwable message\tceylon.language.Exception\tgetMessage\t()Ljava/lang/String;
            Float result boxing\tceylon.language.Float\tinstance\t(D)Lceylon/language/Float;
            Float case recovery\tceylon.language.Float\tdoubleValue\t()D
            closed nominal descriptor\torg.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor\tklass\t(Ljava/lang/Class;[Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;)Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
            """;

    enum Parse {
        STATIC(LanguageRuntime.FLOAT, "parse"), NULLABLE(FloatParserRuntimeProduct.OWNER, "parseFloat");

        final String owner;
        final String method;

        Parse(String owner, String method) {
            this.owner = owner;
            this.method = method;
        }
    }

    static Parse parse(Tree.InvocationExpression call) {
        var unit = call.getUnit();
        var primary = call.getPrimary();
        if (primary instanceof Tree.BaseMemberExpression member
                && nullableParser(member.getDeclaration(), unit)) return Parse.NULLABLE;
        if (primary instanceof Tree.QualifiedMemberExpression member
                && member.getMemberOperator() instanceof Tree.MemberOp
                && member.getPrimary() instanceof Tree.BaseTypeExpression qualifier) {
            var floating = unit.getFloatDeclaration();
            if (qualifier.getDeclaration() == floating
                    && member.getDeclaration() == floating.getDirectMember("parse", null, false)) return Parse.STATIC;
        }
        return null;
    }

    static boolean nullableParser(Declaration declaration, Unit unit) {
        return declaration != null && declaration == unit.getLanguageModuleDeclaration("parseFloat");
    }

    private LinkedFloatParseResult() {}

    static boolean failure(Type type, Unit unit) {
        return type.resolveAliases().getDeclaration() == unit.getLanguageModuleDeclaration("ParseException");
    }

    static boolean result(Type type, Unit unit) {
        var resolved = type.resolveAliases();
        if (!resolved.isUnion()) return false;
        var alternatives = resolved.getCaseTypes();
        return alternatives.size() == 2 && alternatives.stream().anyMatch(part -> failure(part, unit))
                && alternatives.stream().anyMatch(part -> part.isExactly(unit.getFloatType()));
    }

    static boolean constructor(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() == call.getUnit().getLanguageModuleDeclaration("ParseException");
    }

    static boolean message(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        var throwable = (ClassOrInterface) unit.getLanguageModuleDeclaration("Throwable");
        return member.getMemberOperator() instanceof Tree.MemberOp && !member.getStaticMethodReference()
                && failure(member.getPrimary().getTypeModel(), unit)
                && member.getDeclaration() == throwable.getDirectMember("message", null, false);
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        var failure = loader.loadClass(NominalRuntimeProduct.FAILURE);
        var exception = loader.loadClass(LanguageRuntime.EXCEPTION);
        var floating = loader.loadClass(LanguageRuntime.FLOAT);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        lookup.findConstructor(failure, MethodType.methodType(void.class, String.class));
        var message = lookup.findVirtual(failure, "getMessage", MethodType.methodType(String.class));
        if (lookup.revealDirect(message).getDeclaringClass() != exception)
            throw new IllegalStateException("Float parse failure must inherit the verified Exception message");
        lookup.findStatic(floating, "instance", MethodType.methodType(floating, double.class));
        lookup.findVirtual(floating, "doubleValue", MethodType.methodType(double.class));
        lookup.findStatic(descriptor, "klass", MethodType.methodType(descriptor, Class.class, descriptor.arrayType()));
    }
}
