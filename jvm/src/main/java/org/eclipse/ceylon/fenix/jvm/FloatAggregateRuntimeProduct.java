package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

import static org.eclipse.ceylon.fenix.jvm.LinkedFloatAggregates.exactIterable;

/** Projection of the checked Float loops onto the public traversal slots. */
final class FloatAggregateRuntimeProduct {
    static final String BINDINGS = "float-aggregate-bindings.tsv";
    private static final Set<String> METHODS = Set.of("sum", "product");
    private static final String DESCRIPTOR = "(Lceylon/language/Iterable;)D";

    record Projection(String members, String bindings) {}

    private FloatAggregateRuntimeProduct() {}

    static Projection project(VerifiedNativeNumbers verified) {
        var floating = verified.floating();
        var declaration = (Tree.ClassDefinition) verified.unit().compilationUnit().getDeclarations().getFirst();
        require(declaration.getDeclarationModel() == floating);
        var java = new StringBuilder();
        var rows = new StringBuilder("source\tlines\tselection\towner\tmember\tdescriptor\n");
        int selected = 0;
        for (var statement : declaration.getClassBody().getStatements()) {
            if (!(statement instanceof Tree.MethodDefinition definition)) continue;
            var function = definition.getDeclarationModel();
            var name = function.getName();
            if (!METHODS.contains(name)) continue;
            require(function == floating.getDirectMember(name, null, false) && function.isShared()
                    && function.isStatic() && !function.isNative() && function.getType().isExactly(floating.getType())
                    && function.getTypeParameters().isEmpty() && function.getParameterLists().size() == 1);
            var formals = function.getFirstParameterList().getParameters();
            require(formals.size() == 1);
            var parameter = formals.getFirst();
            require(!parameter.isDefaulted() && !parameter.isSequenced() && exactIterable(parameter.getType()));
            var statements = definition.getBlock().getStatements();
            require(statements.size() == 3);
            var local = (Tree.AttributeDeclaration) statements.getFirst();
            var value = local.getDeclarationModel();
            var initial = local.getSpecifierOrInitializerExpression().getExpression().getTerm();
            require(value.isVariable() && value.getType().isExactly(floating.getType())
                    && initial instanceof Tree.FloatLiteral && initial.getTypeModel().isExactly(floating.getType()));
            var loop = (Tree.ForStatement) statements.get(1);
            var clause = loop.getForClause();
            var iterator = (Tree.ValueIterator) clause.getForIterator();
            var item = iterator.getVariable().getDeclarationModel();
            require(loop.getElseClause() == null && !item.isVariable() && item.getType().isExactly(floating.getType())
                    && reads(iterator.getSpecifierExpression().getExpression().getTerm(), parameter.getModel())
                    && clause.getBlock().getStatements().size() == 1);
            var update = (Tree.AssignmentOp) ((Tree.ExpressionStatement) clause.getBlock().getStatements().getFirst())
                    .getExpression().getTerm();
            require(reads(update.getLeftTerm(), value) && reads(update.getRightTerm(), item)
                    && reads(((Tree.Return) statements.getLast()).getExpression().getTerm(), value));
            var operation = switch (update) {
                case Tree.AddAssignOp ignored -> "+=";
                case Tree.MultiplyAssignOp ignored -> "*=";
                default -> throw new IllegalStateException("Unsupported pinned Float aggregate operation");
            };
            java.append("""
                    public static double %s(Iterable<? extends Float, ? extends java.lang.Object> %s) {
                        double %s = %s;
                        var cursor = %s.iterator();
                        while (true) {
                            var payload = cursor.next();
                            if (payload == finished_.get_()) break;
                            var %s = (Float) payload;
                            %s %s %s.doubleValue();
                        }
                        return %s;
                    }
                    """.formatted(name, "$" + parameter.getName(), "$" + value.getName(), initial.getText(), "$" + parameter.getName(),
                    "$" + item.getName(), "$" + value.getName(), operation, "$" + item.getName(), "$" + value.getName()));
            rows.append("language/src/ceylon/language/Float.ceylon\t")
                    .append(definition.getIdentifier().getToken().getLine()).append('-')
                    .append(definition.getBlock().getEndToken().getLine()).append("\tchecked body\t")
                    .append(LanguageRuntime.FLOAT).append('\t').append(name).append('\t').append(DESCRIPTOR).append('\n');
            selected++;
        }
        require(selected == METHODS.size());
        return new Projection(java.toString(), rows.toString());
    }

    private static boolean reads(Tree.Term term, org.eclipse.ceylon.model.typechecker.model.Declaration model) {
        return term instanceof Tree.BaseMemberExpression reference && reference.getDeclaration() == model;
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var floating = loader.loadClass(LanguageRuntime.FLOAT);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        for (var name : List.of("sum", "product")) {
            var method = floating.getDeclaredMethod(name, iterable);
            require(Modifier.isPublic(method.getModifiers()) && Modifier.isStatic(method.getModifiers())
                    && method.getReturnType() == double.class);
        }
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected checked Float aggregate body or signature");
    }
}
