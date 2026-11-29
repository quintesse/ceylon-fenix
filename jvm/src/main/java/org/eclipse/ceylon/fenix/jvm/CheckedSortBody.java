package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.Opcode;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Lower the original sort bodies with checked Array construction and mutation slots. */
final class CheckedSortBody {
    static final String ARRAY = "ceylon.language.Array";
    static final String ARRAY_TYPE = "Lceylon/language/Array;";
    static final Slot CONSTRUCTOR = new Slot(ARRAY, "<init>", "(" + TYPE + ITERABLE + ")V");
    static final Slot IN_PLACE = new Slot(ARRAY, "sortInPlace", "(" + CALLABLE + ")V");
    static final Slot SNAPSHOT = new Slot("ceylon.language.ArraySequence", "<init>", "(" + TYPE + ARRAY_TYPE + ")V");
    static final Slot EMPTY = new Slot(ARRAY, "getEmpty", "()Z");
    private static final Reference ARRAY_CARRIER = new Reference(ARRAY, List.of(new Reference("Element")));
    private static final Reference CHUNK = new Reference(SNAPSHOT.owner(), List.of(new Reference("Element")));
    private static final Reference INPUT = new Reference(LanguageRuntime.ITERABLE);
    private static final Reference COMPARING = new Reference(LanguageRuntime.CALLABLE, List.of(new Reference(LanguageRuntime.COMPARISON)));
    private static final Parameter RECEIVER = new Parameter(INPUT, "$receiver");
    private static final Parameter ELEMENT = new Parameter(NominalDescriptor.TYPE, "$element");
    private static final Parameter CALLBACK = new Parameter(COMPARING, "$comparing");
    private static final Parameter STORAGE = new Parameter(ARRAY_CARRIER, "$array");
    private final Tree.MethodDefinition syntax;
    private final Slot entry;
    private final TypeDeclaration array;
    private final Declaration comparing;
    private final String source;
    private final ArrayList<Call> calls = new ArrayList<>();

    record Result(ScalarIr.Function body, List<Call> calls) {}

    static Result lower(Tree.MethodDefinition syntax, Slot entry, boolean nonempty) {
        return new CheckedSortBody(syntax, entry, nonempty).body(nonempty);
    }

    private CheckedSortBody(Tree.MethodDefinition syntax, Slot entry, boolean nonempty) {
        this.syntax = syntax;
        this.entry = entry;
        var unit = syntax.getUnit();
        array = unit.getArrayDeclaration();
        var owner = nonempty ? unit.getSequenceDeclaration() : unit.getIterableDeclaration();
        source = "language/src/ceylon/language/" + owner.getName() + ".ceylon";
        var declared = syntax.getDeclarationModel();
        var element = owner.getTypeParameters().getFirst().getType();
        var actual = declared.getFirstParameterList().getParameters();
        expect(declared.getContainer() == owner && declared.isDefault() && !declared.isNative()
                && declared.getTypeParameters().isEmpty() && actual.size() == 1
                && actual.getFirst().getModel() instanceof Function, syntax, "the original checked sort declaration");
        var callback = (Function) actual.getFirst().getModel();
        var parameters = callback.getFirstParameterList().getParameters();
        var comparison = (TypeDeclaration) unit.getLanguageModuleDeclaration("Comparison");
        expect(parameters.size() == 2 && parameters.stream().allMatch(p -> p.getType().isExactly(element))
                && callback.getType().isExactly(comparison.getType()), syntax, "the original binary Element comparator");
        var sequence = unit.getSequenceDeclaration().appliedType(null, List.of(element));
        expect(nonempty ? declared.getType().isExactly(sequence) : sequence.isSubtypeOf(declared.getType()), syntax,
                "the checked nonempty sequence result arm");
        comparing = callback;
    }

    private Result body(boolean nonempty) {
        var statements = syntax.getBlock().getStatements();
        expect(statements.size() == (nonempty ? 3 : 2) && statements.getFirst() instanceof Tree.AttributeDeclaration,
                syntax, "one materialization local followed by sort and return");
        var binding = (Tree.AttributeDeclaration) statements.getFirst();
        var allocate = invoke(binding.getSpecifierOrInitializerExpression().getExpression());
        expect(allocate.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() == array
                && arguments(allocate).size() == 1 && arguments(allocate).getFirst() instanceof Tree.This,
                allocate, "the original Array(this) constructor");
        calls.add(new Call(allocate, array, entry, CONSTRUCTOR, Opcode.INVOKESPECIAL));
        var result = new ArrayList<Statement>();
        result.add(stmt("local", STORAGE, new ConstructExpr(ARRAY_CARRIER, ARRAY + "<>", List.of(read(ELEMENT, allocate), read(RECEIVER, allocate)), at(allocate)), binding));
        if (nonempty) result.addAll(sorted(statements.subList(1, statements.size()), binding.getDeclarationModel()));
        else {
            expect(statements.getLast() instanceof Tree.IfStatement, syntax, "the checked empty assertion and sort branches");
            var choose = (Tree.IfStatement) statements.getLast();
            var tests = choose.getIfClause().getConditionList().getConditions();
            expect(tests.size() == 1 && tests.getFirst() instanceof Tree.BooleanCondition test
                    && test.getExpression().getTerm() instanceof Tree.QualifiedMemberExpression property
                    && variable(property.getPrimary(), binding.getDeclarationModel())
                    && property.getDeclaration().refines(syntax.getUnit().getIterableDeclaration().getDirectMember("empty", null, false)),
                    choose, "the checked Array.empty test");
            var property = (Tree.QualifiedMemberExpression) ((Tree.BooleanCondition) tests.getFirst()).getExpression().getTerm();
            calls.add(new Call(property, property.getDeclaration(), entry, EMPTY, Opcode.INVOKEVIRTUAL));
            var empty = choose.getIfClause().getBlock().getStatements();
            expect(empty.size() == 2 && empty.getFirst() instanceof Tree.Assertion && empty.getLast() instanceof Tree.Return,
                    choose, "the checked absence assertion followed by canonical Empty");
            result.add(new Statement("if", null, null,
                    new RuntimeMemberCall(Kind.BOOLEAN, read(STORAGE, property), EMPTY.member(), List.of(), at(property)),
                    empty((Tree.Assertion) empty.getFirst(), (Tree.Return) empty.getLast()),
                    sorted(choose.getElseClause().getBlock().getStatements(), binding.getDeclarationModel()), at(choose)));
        }
        var output = new Reference(nonempty ? LanguageRuntime.SEQUENCE : "ceylon.language.Sequential");
        var arguments = nonempty ? List.of(RECEIVER, ELEMENT, CALLBACK)
                : List.of(RECEIVER, ELEMENT, ABSENT, CALLBACK);
        var lowered = new ScalarIr.Function(entry.member(), output, arguments, result, at(syntax));
        return new Result(new ExpressionRegions().function(lowered), List.copyOf(calls));
    }

    private List<Statement> sorted(List<Tree.Statement> statements, Declaration storage) {
        expect(statements.size() == 2 && statements.getFirst() instanceof Tree.ExpressionStatement
                && statements.getLast() instanceof Tree.Return, syntax, "the checked mutation and sequence construction");
        var sort = invoke(((Tree.ExpressionStatement) statements.getFirst()).getExpression());
        var nativeSort = array.getDirectMember("sortInPlace", null, false);
        expect(sort.getPrimary() instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() == nativeSort
                && variable(member.getPrimary(), storage) && arguments(sort).size() == 1 && variable(arguments(sort).getFirst(), comparing),
                sort, "the original virtual sortInPlace callback");
        calls.add(new Call(sort, nativeSort, entry, IN_PLACE, Opcode.INVOKEVIRTUAL));
        var sequence = invoke(((Tree.Return) statements.getLast()).getExpression());
        var result = syntax.getUnit().getLanguageModuleDeclaration("ArraySequence");
        expect(sequence.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() == result
                && arguments(sequence).size() == 1 && variable(arguments(sequence).getFirst(), storage), sequence,
                "the original checked ArraySequence return");
        calls.add(new Call(sequence, result, entry, SNAPSHOT, Opcode.INVOKESPECIAL));
        return List.of(stmt("eval", null, new RuntimeMemberCall(Kind.VOID, read(STORAGE, sort), IN_PLACE.member(),
                        List.of(read(CALLBACK, sort)), at(sort)), sort),
                stmt("return", null, new ConstructExpr(CHUNK, SNAPSHOT.owner() + "<>",
                        List.of(read(ELEMENT, sequence), read(STORAGE, sequence)), at(sequence)), sequence));
    }

    private List<Statement> empty(Tree.Assertion syntax, Tree.Return returned) {
        var conditions = syntax.getConditionList().getConditions();
        expect(conditions.size() == 1 && conditions.getFirst() instanceof Tree.IsCondition condition && !condition.getNot()
                && condition.getVariable().getSpecifierExpression().getExpression().getTerm() instanceof Tree.Tuple tuple
                && tuple.getSequencedArgument() == null && variable(returned.getExpression().getTerm(), condition.getVariable().getDeclarationModel()),
                syntax, "the original empty Iterable narrowing");
        var test = IterableAccumulatorProduct.MAX_ABSENCE;
        calls.add(new Call(syntax, this.syntax.getUnit().getIterableDeclaration(), entry, test, Opcode.INVOKESTATIC));
        var allowed = new RuntimeCall(Kind.BOOLEAN, test.owner(), test.member(), List.of(read(RECEIVER, syntax), read(ABSENT, syntax)), at(syntax));
        var description = syntax.getAnnotationList().getAnonymousAnnotation().getStringLiteral();
        var error = new ConstructExpr(new Reference("ceylon.language.AssertionError"), "ceylon.language.AssertionError",
                List.of(new StringLiteral(description.getText(), at(description))), at(description));
        var assertion = new Statement("if", null, null, new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, allowed, at(syntax)),
                List.of(stmt("throw", null, error, syntax)), List.of(), at(syntax));
        var empty = new RuntimeCall(new Reference("ceylon.language.Empty"), "ceylon.language.empty_", "get_", List.of(), at(returned));
        return List.of(assertion, stmt("return", null, empty, returned));
    }

    private Tree.InvocationExpression invoke(Tree.Expression expression) {
        expect(expression.getTerm() instanceof Tree.InvocationExpression, expression, "a checked construction or invocation");
        return (Tree.InvocationExpression) expression.getTerm();
    }

    private List<Tree.Term> arguments(Tree.InvocationExpression syntax) {
        expect(syntax.getPositionalArgumentList() != null, syntax, "original positional exact arguments");
        return syntax.getPositionalArgumentList().getPositionalArguments().stream().map(argument -> {
            expect(argument instanceof Tree.ListedArgument, argument, "unspread exact argument");
            return ((Tree.ListedArgument) argument).getExpression().getTerm();
        }).toList();
    }

    private static boolean variable(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression member && member.getDeclaration() == declaration;
    }

    private Statement stmt(String operation, Parameter binding, Expr expr, Node node) {
        return new Statement(operation, binding == null ? null : binding.binding(), binding == null ? null : binding.type(),
                expr, List.of(), List.of(), at(node));
    }

    private Expr read(Parameter parameter, Node node) { return new LocalRead(parameter.type(), parameter.binding(), at(node)); }

    private Location at(Node node) { return new Location(source, node.getToken().getLine(), node.getToken().getCharPositionInLine() + 1); }

    private void expect(boolean passes, Node node, String expected) {
        if (!passes) throw new IllegalStateException(at(node) + ": expected " + expected);
    }
}
