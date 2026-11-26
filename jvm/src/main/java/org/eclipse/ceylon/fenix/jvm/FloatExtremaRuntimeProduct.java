package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Projection of the two checked Float extrema bodies onto the public traversal slots. */
final class FloatExtremaRuntimeProduct {
    static final String BINDINGS = "float-stream-extrema-bindings.tsv";
    static final String DESCRIPTOR = "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Iterable;)Ljava/lang/Object;";
    private static final List<String> NAMES = List.of("max", "min");
    private static final String SOURCE = "language/src/ceylon/language/Float.ceylon";

    record Projection(String members, String bindings) {}

    private FloatExtremaRuntimeProduct() {}

    static Function target(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getDeclaration() instanceof Function method)
                || !method.isStatic() || !NAMES.contains(method.getName())) return null;
        var floating = member.getUnit().getFloatDeclaration();
        return qualifier.getDeclaration() == floating && method.getContainer() == floating
                && floating.getDirectMember(method.getName(), null, false) == method ? method : null;
    }

    static Type absence(Tree.InvocationExpression call) {
        var reference = ((Tree.QualifiedMemberExpression) call.getPrimary()).getTarget();
        var arguments = reference.getTypeArgumentList();
        if (arguments.size() != 1) return null;
        var type = arguments.getFirst().resolveAliases();
        if (!type.isNothing() && !type.isExactly(call.getUnit().getNullType())) return null;
        var expected = type.isNothing() ? call.getUnit().getFloatType()
                : call.getUnit().getOptionalType(call.getUnit().getFloatType());
        return call.getTypeModel().isExactly(expected) ? type : null;
    }

    static boolean input(Type type, LinkedIterable iterable, boolean nativeDispatch) {
        var unit = type.getDeclaration().getUnit();
        if (nativeDispatch && (LinkedFloatArray.exact(type, unit) || LinkedFloatIndex.receiver(type, unit))) return true;
        return LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type))
                || LinkedSingleton.Numeric.FLOAT.singleton.equals(LinkedSingleton.carrier(type, false,
                        java.util.Set.of(LinkedSingleton.Numeric.FLOAT)))
                || iterable != null && (LinkedIterable.floatTransport(iterable.carrier(type))
                        || LinkedIterable.floatTransport(iterable.sourceProducer(type)));
    }

    static Projection project(VerifiedNativeNumbers verified) {
        var floating = verified.floating();
        var unit = floating.getUnit();
        var syntax = (Tree.ClassDefinition) verified.unit().compilationUnit().getDeclarations().getFirst();
        require(syntax.getDeclarationModel() == floating);
        var staged = new StringBuilder();
        var rows = new StringBuilder("source\tlines\tselection\towner\tmember\tdescriptor\n");
        for (var name : NAMES) {
            var model = (Function) floating.getDirectMember(name, null, false);
            require(model.getContainer() == floating && model.isShared() && model.isStatic() && !model.isNative()
                    && model.getTypeParameters().size() == 1 && model.getParameterLists().size() == 1);
            var absent = model.getTypeParameters().getFirst();
            require(absent.getName().equals("Absent") && !absent.isDefaulted()
                    && absent.getSatisfiedTypes().size() == 1 && absent.getSatisfiedTypes().getFirst().isExactly(unit.getNullType())
                    && model.getType().isExactly(ModelUtil.union(List.of(floating.getType(), absent.getType()), unit)));
            var formals = model.getFirstParameterList().getParameters();
            require(formals.size() == 1);
            var input = formals.getFirst();
            var type = input.getType();
            require(!input.isDefaulted() && !input.isSequenced() && type.getDeclaration() == unit.getIterableDeclaration()
                    && type.getVarianceOverrides().isEmpty() && type.getTypeArgumentList().size() == 2
                    && type.getTypeArgumentList().getFirst().isExactly(floating.getType())
                    && type.getTypeArgumentList().getLast().isExactly(absent.getType()));
            var body = syntax.getClassBody().getStatements().stream()
                    .filter(statement -> statement instanceof Tree.MethodDefinition method && method.getDeclarationModel() == model)
                    .map(Tree.MethodDefinition.class::cast).findFirst().orElseThrow();
            var statements = body.getBlock().getStatements();
            require(statements.size() == 3);
            var local = (Tree.AttributeDeclaration) statements.getFirst();
            var state = local.getDeclarationModel();
            require(state.isVariable() && state.getType().isExactly(floating.getType()));
            var loop = (Tree.ForStatement) statements.get(1);
            var clause = loop.getForClause();
            var iterator = (Tree.ValueIterator) clause.getForIterator();
            var item = iterator.getVariable().getDeclarationModel();
            require(loop.getElseClause() == null && !item.isVariable() && item.getType().isExactly(floating.getType())
                    && reads(iterator.getSpecifierExpression().getExpression(), input.getModel()));
            var values = Map.<Declaration, String>of(state, "$state", item, "$item");
            var loopStatements = clause.getBlock().getStatements();
            require(loopStatements.size() == 2);
            var cutoff = (Tree.IfStatement) loopStatements.getFirst();
            var replace = (Tree.IfStatement) loopStatements.get(1);
            require(cutoff.getElseClause() == null && replace.getElseClause() == null
                    && reads(only(cutoff, Tree.Return.class).getExpression(), item));
            var assignment = only(replace, Tree.SpecifierStatement.class);
            require(reads(assignment.getBaseMemberExpression(), state)
                    && reads(assignment.getSpecifierExpression().getExpression(), item));
            var tail = (Tree.IfStatement) statements.getLast();
            var whenEmpty = tail.getIfClause().getBlock().getStatements();
            require(whenEmpty.size() == 2 && tail.getElseClause().getBlock().getStatements().size() == 1
                    && reads(((Tree.Return) tail.getElseClause().getBlock().getStatements().getFirst()).getExpression(), state)
                    && reads(((Tree.Return) whenEmpty.getLast()).getExpression(), unit.getNullValueDeclaration()));
            var assertion = ((Tree.Assertion) whenEmpty.getFirst()).getConditionList().getConditions();
            require(assertion.size() == 1 && assertion.getFirst() instanceof Tree.IsCondition check
                    && !check.getNot() && check.getType().getTypeModel().isExactly(absent.getType())
                    && reads(check.getVariable().getSpecifierExpression().getExpression(), unit.getNullValueDeclaration()));

            staged.append("""
                    public static <Absent> java.lang.Object %s(@Ignore TypeDescriptor absent, @Name("%s")
                            Iterable<? extends Float, ?> input) {
                        Float $state = Float.instance(%s);
                        var cursor = input.iterator();
                        for (java.lang.Object pulled; (pulled = cursor.next()) != finished_.get_();) {
                            Float $item = (Float) pulled;
                            if (%s) return $item;
                            if (%s) $state = $item;
                        }
                        if (%s) {
                            if (!absent.containsNull()) throw new AssertionError("Assertion failed"
                                    + java.lang.System.lineSeparator() + "\\tviolated is Absent null");
                            return null;
                        }
                        return $state;
                    }
                    """.formatted(name, input.getName(),
                    number(local.getSpecifierOrInitializerExpression().getExpression(), values, verified),
                    condition(cutoff, values, verified), condition(replace, values, verified),
                    condition(tail, values, verified)));
            rows.append(SOURCE).append('\t').append(body.getIdentifier().getToken().getLine()).append('-')
                    .append(body.getBlock().getEndToken().getLine()).append("\tchecked body\t").append(LanguageRuntime.FLOAT)
                    .append('\t').append(name).append('\t').append(DESCRIPTOR).append('\n');
        }
        return new Projection(staged.toString(), rows.toString());
    }

    private static <T extends Tree.Statement> T only(Tree.IfStatement branch, Class<T> type) {
        var statements = branch.getIfClause().getBlock().getStatements();
        require(statements.size() == 1);
        return type.cast(statements.getFirst());
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        if (!(ungroup(term) instanceof Tree.BaseMemberExpression member)) return false;
        var actual = member.getDeclaration();
        while (actual instanceof TypedDeclaration typed && typed.getOriginalDeclaration() != null)
            actual = typed.getOriginalDeclaration();
        return actual == declaration;
    }

    private static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return term;
    }

    private static String condition(Tree.IfStatement branch, Map<Declaration, String> values, VerifiedNativeNumbers verified) {
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 1);
        return booleanExpression(((Tree.BooleanCondition) conditions.getFirst()).getExpression(), values, verified);
    }

    private static String booleanExpression(Tree.Term input, Map<Declaration, String> values, VerifiedNativeNumbers verified) {
        var term = ungroup(input);
        if (term instanceof Tree.QualifiedMemberExpression property) {
            var member = property.getDeclaration();
            var name = member.getName();
            require(List.of("undefined", "strictlyPositive", "strictlyNegative").contains(name)
                    && member == verified.floating().getDirectMember(name, null, false));
            return value(property.getPrimary(), values) + "." + SourceLibrarySymbols.getter(name) + "()";
        }
        var binary = (Tree.BinaryOperatorExpression) term;
        var op = switch (binary) {
            case Tree.OrOp ignored -> "||";
            case Tree.AndOp ignored -> "&&";
            case Tree.EqualOp ignored -> "==";
            case Tree.LargerOp ignored -> ">";
            case Tree.SmallerOp ignored -> "<";
            default -> throw new IllegalStateException("Unexpected checked Float extremum condition");
        };
        boolean logical = binary instanceof Tree.AndOp || binary instanceof Tree.OrOp;
        var left = logical ? booleanExpression(binary.getLeftTerm(), values, verified)
                : number(binary.getLeftTerm(), values, verified);
        var right = logical ? booleanExpression(binary.getRightTerm(), values, verified)
                : number(binary.getRightTerm(), values, verified);
        return "(" + left + " " + op + " " + right + ")";
    }

    private static String number(Tree.Term input, Map<Declaration, String> values, VerifiedNativeNumbers verified) {
        var term = ungroup(input);
        return switch (term) {
            case Tree.FloatLiteral literal -> literal.getText();
            case Tree.QuotientOp quotient -> "(" + number(quotient.getLeftTerm(), values, verified) + " / "
                    + number(quotient.getRightTerm(), values, verified) + ")";
            case Tree.NegativeOp negative -> "(-" + number(negative.getTerm(), values, verified) + ")";
            case Tree.BaseMemberExpression reference when reference.getDeclaration() == verified.infinity() -> "infinity_.get_()";
            default -> value(term, values) + ".doubleValue()";
        };
    }

    private static String value(Tree.Term term, Map<Declaration, String> values) {
        var name = values.get(((Tree.BaseMemberExpression) ungroup(term)).getDeclaration());
        require(name != null);
        return name;
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.FLOAT);
        var type = MethodType.fromMethodDescriptorString(DESCRIPTOR, loader);
        var lookup = MethodHandles.publicLookup();
        for (var name : NAMES)
            require(lookup.revealDirect(lookup.findStatic(owner, name, type)).getDeclaringClass() == owner);
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected checked Float stream extremum body or signature");
    }
}
