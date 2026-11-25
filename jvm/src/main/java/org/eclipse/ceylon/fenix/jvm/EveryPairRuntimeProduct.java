package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Projection of the checked original everyPair loop onto the public JVM protocols. */
final class EveryPairRuntimeProduct {
    static final String BINDINGS = "every-pair-bindings.tsv";
    static final String RECORD = """
            source\tselection\towner\tmember\tdescriptor
            language/src/ceylon/language/pairs.ceylon\toriginal everyPair body\tceylon.language.everyPair_\teveryPair\t(Lceylon/language/Iterable;Lceylon/language/Iterable;Lceylon/language/Callable;)Z
            language/runtime/ceylon/language/Callable.java\toriginal binary overload\tceylon.language.Callable\t$call$\t(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
            language/src/ceylon/language/Anything.ceylon\tdistinct nominal descriptor identity\tceylon.language.Anything\t-\t-
            """;
    static final String OMISSIONS = """
            pairs.ceylon outside everyPair\tOther algorithms have no owner in this linked product
            Anything inheritance and runtime instances\tAnything supplies a checked nominal descriptor only and its values use java.lang.Object
            Binary predicate outside closed Character, Character? and List-compatible Anything positions\tOnly a required two-position Boolean invocation is projected
            """;

    private EveryPairRuntimeProduct() {}

    static void emit(VerifiedLanguageFunction checked, VerifiedSequences sequences, Map<String, String> generated) {
        var method = (Tree.MethodDefinition) checked.method();
        var unit = method.getUnit();
        var params = checked.declaration().getFirstParameterList().getParameters();
        var statements = method.getBlock().getStatements();
        require(statements.size() == 4 && statements.get(2) instanceof Tree.WhileStatement, "body statements");
        var left = cursor(statements.get(0), params.get(0).getModel(), unit);
        var right = cursor(statements.get(1), params.get(1).getModel(), unit);
        var loop = ((Tree.WhileStatement) statements.get(2)).getWhileClause();
        var pulls = loop.getConditionList().getConditions();
        require(pulls.size() == 2, "paired pull count");
        var first = pull(pulls.getFirst(), left, unit);
        var second = pull(pulls.getLast(), right, unit);
        var loopBody = loop.getBlock().getStatements();
        require(loopBody.size() == 1 && loopBody.getFirst() instanceof Tree.IfStatement, "predicate guard");
        var guard = (Tree.IfStatement) loopBody.getFirst();
        var clause = guard.getIfClause();
        var conditions = clause.getConditionList().getConditions();
        require(guard.getElseClause() == null && conditions.size() == 1
                && conditions.getFirst() instanceof Tree.BooleanCondition condition
                && condition.getExpression().getTerm() instanceof Tree.NotOp not
                && not.getTerm() instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.BaseMemberExpression target
                && target.getDeclaration() == params.getLast().getModel()
                && operands(call, first, second), "ordered predicate invocation");
        require(clause.getBlock().getStatements().size() == 1
                && booleanReturn(clause.getBlock().getStatements().getFirst(), unit, "false")
                && booleanReturn(statements.getLast(), unit, "true"), "short-circuit and exhaustion results");
        verifyListPredicate(sequences);
        var anything = (org.eclipse.ceylon.model.typechecker.model.Class) unit.getAnythingType().getDeclaration();
        require(anything.isShared() && anything.isAbstract()
                && anything.getCaseTypes().size() == 2
                && anything.getCaseTypes().getFirst().isExactly(unit.getObjectType())
                && anything.getCaseTypes().getLast().isExactly(unit.getNullType()), "Anything cases");
        generated.put("ceylon/language/Anything.java", """
                package ceylon.language;
                public abstract class Anything {
                    private Anything() {}
                }
                """);
        generated.put("ceylon/language/everyPair_.java", """
                package ceylon.language;
                public final class everyPair_ {
                    private everyPair_() {}
                    public static boolean everyPair(Iterable<?,?> %1$s, Iterable<?,?> %2$s, Callable<Boolean> %3$s) {
                        var %4$s = %1$s.iterator();
                        var %5$s = %2$s.iterator();
                        java.lang.Object %6$s;
                        java.lang.Object %7$s;
                        while (!((%6$s = %4$s.next()) instanceof Finished)
                                && !((%7$s = %5$s.next()) instanceof Finished)) {
                            if (!%3$s.$call$(%6$s, %7$s).booleanValue()) {
                                return false;
                            }
                        }
                        return true;
                    }
                }
                """.formatted(params.get(0).getName(), params.get(1).getName(), params.getLast().getName(),
                        left.getName(), right.getName(), first.getName(), second.getName()));
    }

    private static Declaration cursor(Tree.Statement statement, Declaration input, Unit unit) {
        require(statement instanceof Tree.AttributeDeclaration, "cursor local");
        var attribute = (Tree.AttributeDeclaration) statement;
        require(memberCall(attribute.getSpecifierOrInitializerExpression().getExpression().getTerm(), input,
                unit.getIterableDeclaration().getDirectMember("iterator", null, false)), "iterator acquisition");
        return attribute.getDeclarationModel();
    }

    private static Declaration pull(Tree.Condition condition, Declaration cursor, Unit unit) {
        require(condition instanceof Tree.IsCondition pull && pull.getNot()
                && pull.getType().getTypeModel().getDeclaration() == unit.getLanguageModuleDeclaration("Finished")
                && memberCall(pull.getVariable().getSpecifierExpression().getExpression().getTerm(), cursor,
                    unit.getIteratorDeclaration().getDirectMember("next", null, false)), "Finished-guarded cursor pull");
        return ((Tree.IsCondition) condition).getVariable().getDeclarationModel();
    }

    private static boolean memberCall(Tree.Term term, Declaration receiver, Declaration member) {
        return term instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.QualifiedMemberExpression target
                && target.getDeclaration() == member && reference(target.getPrimary(), receiver)
                && call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null
                && call.getPositionalArgumentList().getPositionalArguments().isEmpty();
    }

    private static boolean operands(Tree.InvocationExpression call, Declaration first, Declaration second) {
        var args = call.getPositionalArgumentList().getPositionalArguments();
        return args.size() == 2 && args.getFirst() instanceof Tree.ListedArgument left
                && reference(left.getExpression().getTerm(), first) && args.getLast() instanceof Tree.ListedArgument right
                && reference(right.getExpression().getTerm(), second);
    }

    private static boolean reference(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression member && member.getDeclaration() == declaration;
    }

    private static boolean booleanReturn(Tree.Statement statement, Unit unit, String name) {
        return statement instanceof Tree.Return result
                && reference(result.getExpression().getTerm(), unit.getLanguageModuleDeclaration(name));
    }

    private static void verifyListPredicate(VerifiedSequences sequences) {
        var list = (Tree.InterfaceDefinition) sequences.list().syntax();
        var startsWith = (Tree.MethodDeclaration) list.getInterfaceBody().getStatements().stream()
                .filter(statement -> statement instanceof Tree.MethodDeclaration method
                        && method.getDeclarationModel().getName().equals("startsWith")).findFirst().orElseThrow();
        var conjunction = (Tree.AndOp) startsWith.getSpecifierExpression().getExpression().getTerm();
        var call = (Tree.InvocationExpression) conjunction.getRightTerm();
        var predicate = (Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getLast();
        var unit = startsWith.getUnit();
        var input = unit.getCallableArgumentTypes(predicate.getExpression().getTypeModel());
        require(input.size() == 2 && input.getFirst().isExactly(list.getDeclarationModel().getTypeParameters().getFirst().getType())
                && input.getLast().isExactly(unit.getAnythingType()), "List prefix predicate positions");
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var callable = loader.loadClass(LanguageRuntime.CALLABLE);
        var owner = loader.loadClass(LanguageRuntime.EVERY_PAIR);
        MethodHandles.publicLookup().findStatic(owner, "everyPair", MethodType.methodType(boolean.class, iterable, iterable, callable));
        MethodHandles.publicLookup().findVirtual(callable, "$call$", MethodType.methodType(Object.class, Object.class, Object.class));
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var descriptors = java.lang.reflect.Array.newInstance(descriptor, 0);
        var nominal = descriptor.getMethod("klass", Class.class, descriptors.getClass());
        var anything = nominal.invoke(null, loader.loadClass(LanguageRuntime.ANYTHING), descriptors);
        require(!anything.equals(nominal.invoke(null, Object.class, descriptors)), "distinct Anything descriptor");
        var alternatives = java.lang.reflect.Array.newInstance(descriptor, 2);
        var character = nominal.invoke(null, loader.loadClass(LanguageRuntime.CHARACTER), descriptors);
        var nil = nominal.invoke(null, loader.loadClass(LanguageRuntime.NULL_CLASS), descriptors);
        java.lang.reflect.Array.set(alternatives, 0, character);
        java.lang.reflect.Array.set(alternatives, 1, nil);
        var optional = descriptor.getMethod("union", alternatives.getClass()).invoke(null, alternatives);
        require(List.of((Object[]) descriptor.getMethod("getMembers").invoke(optional)).equals(List.of(character, nil)),
                "Character or Null descriptor");
    }

    private static void require(boolean condition, String binding) {
        if (!condition) throw new IllegalStateException("Unexpected checked everyPair " + binding);
    }
}
