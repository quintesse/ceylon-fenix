package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;

/** Selected JVM Float extrema with two primitive operands. */
final class FloatPairRuntimeProduct {
    static final String SOURCE = "Float.pair-extrema";
    static final String SOURCE_DIGEST = "b5305a5e95edb25cdae13207c7a864d649f23b5d7ffbec58a256582f7de76164";
    static final String BINDINGS = "float-pair-bindings.tsv";
    private static final Set<String> METHODS = Set.of("smallest", "largest");
    private static final MethodType SIGNATURE = MethodType.methodType(double.class, double.class, double.class);

    private FloatPairRuntimeProduct() {}

    static Function target(Tree.InvocationExpression invocation) {
        if (!(invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getDeclaration() instanceof Function method)
                || !method.isStatic() || !METHODS.contains(method.getName())) return null;
        var floating = member.getUnit().getFloatDeclaration();
        return qualifier.getDeclaration() == floating && method.getContainer() == floating
                && floating.getDirectMember(method.getName(), null, false) == method ? method : null;
    }

    static String bindings(VerifiedNativeNumbers verified) {
        var floating = verified.floating();
        var declaration = (Tree.ClassDefinition) verified.unit().compilationUnit().getDeclarations().getFirst();
        require(declaration.getDeclarationModel() == floating);
        var rows = new StringBuilder("source\tlines\timplementation\tlines\towner\tmember\tdescriptor\n");
        for (var name : List.of("smallest", "largest")) {
            var member = floating.getDirectMember(name, null, false);
            var syntax = declaration.getClassBody().getStatements().stream()
                    .filter(node -> node instanceof Tree.MethodDeclaration method && method.getDeclarationModel() == member)
                    .map(Tree.MethodDeclaration.class::cast).findFirst().orElseThrow();
            var function = syntax.getDeclarationModel();
            require(function.getContainer() == floating && function.isShared() && function.isStatic()
                    && !function.isNative() && function.getType().isExactly(floating.getType())
                    && function.getTypeParameters().isEmpty() && function.getParameterLists().size() == 1
                    && syntax.getSpecifierExpression() != null);
            var parameters = function.getFirstParameterList().getParameters();
            require(parameters.stream().map(parameter -> parameter.getName()).toList().equals(List.of("x", "y"))
                    && parameters.stream().allMatch(parameter -> !parameter.isDefaulted() && !parameter.isSequenced()
                            && parameter.getType().isExactly(floating.getType())));
            rows.append("language/src/ceylon/language/Float.ceylon\t")
                    .append(syntax.getIdentifier().getToken().getLine()).append('-')
                    .append(syntax.getEndToken().getLine()).append('\t')
                    .append(FloatProtocolRuntimeProduct.UPSTREAM).append('\t')
                    .append(name.equals("smallest") ? "289-291" : "293-295").append('\t')
                    .append(LanguageRuntime.FLOAT).append('\t').append(name).append('\t')
                    .append(SIGNATURE.descriptorString()).append('\n');
        }
        return rows.toString();
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.FLOAT);
        for (var name : METHODS) {
            var method = MethodHandles.publicLookup().findStatic(owner, name, SIGNATURE);
            require(MethodHandles.publicLookup().revealDirect(method).getDeclaringClass() == owner);
        }
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected pinned Float pair signature");
    }
}
