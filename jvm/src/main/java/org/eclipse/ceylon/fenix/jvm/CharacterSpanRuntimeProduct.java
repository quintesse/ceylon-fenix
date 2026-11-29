package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked Character specialization of the original Span factory, initialization and cursor. */
final class CharacterSpanRuntimeProduct {
    static final String OWNER = "ceylon.language.CharacterSpan";
    static final ScalarIr.Reference CARRIER = new ScalarIr.Reference(OWNER);

    private CharacterSpanRuntimeProduct() {}

    /** Temporary carrier for products that still construct the specialized Character span. */
    static boolean usesCarrier(Type input, Unit unit) {
        if (input == null) return false;
        var type = input.resolveAliases();
        var owner = type.getDeclaration();
        var parameters = type.getTypeArgumentList();
        return (owner == unit.getRangeDeclaration() || owner == unit.getSpanDeclaration())
                && type.getVarianceOverrides().isEmpty() && parameters.size() == 1
                && parameters.getFirst().isExactly(unit.getCharacterType());
    }

    static void emit(VerifiedSpan span, Map<String, String> generated) {
        var model = span.span().getDeclarationModel();
        var unit = model.getUnit();
        var first = model.getDirectMember("first", null, false);
        var last = model.getDirectMember("last", null, false);
        var enumerable = unit.getEnumerableDeclaration();
        var offsetSign = enumerable.getDirectMember("offsetSign", null, false);
        var offset = enumerable.getDirectMember("offset", null, false);
        var successor = enumerable.getDirectMember("successor", null, false);
        var predecessor = enumerable.getDirectMember("predecessor", null, false);
        for (var formal : new Declaration[] {offsetSign, offset, successor, predecessor}) {
            var actual = unit.getCharacterDeclaration().getDirectMember(formal.getName(), null, false);
            require(actual.isNative() && actual.getRefinedDeclaration() == formal.getRefinedDeclaration(),
                    "checked Character dispatch " + formal.getName());
        }
        var increasing = (Tree.LargeAsOp) term(span.increasing().getSpecifierExpression().getExpression());
        require(call(increasing.getLeftTerm(), offsetSign, last, first) && zero(increasing.getRightTerm()), "original direction");
        var recursive = (Tree.AndOp) term(span.recursive().getSpecifierOrInitializerExpression().getExpression());
        var lower = (Tree.LargerOp) term(recursive.getLeftTerm());
        var upper = (Tree.LargerOp) term(recursive.getRightTerm());
        var left = (Tree.InvocationExpression) term(lower.getLeftTerm());
        var right = (Tree.InvocationExpression) term(upper.getLeftTerm());
        require(target(left, offsetSign) && reads(primary(left).getPrimary(), first)
                && property(argument(left), successor, first) && zero(lower.getRightTerm())
                && target(right, offsetSign) && property(primary(right).getPrimary(), predecessor, last)
                && reads(argument(right), last) && zero(upper.getRightTerm()), "ordered recursive initialization");
        var step = (Tree.DefaultOp) term(span.step().getSpecifierExpression().getExpression());
        var forward = (Tree.ThenOp) term(step.getLeftTerm());
        var parameter = span.step().getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        require(reads(forward.getLeftTerm(), span.increasing().getDeclaration())
                && property(forward.getRightTerm(), successor, parameter)
                && property(step.getRightTerm(), predecessor, parameter), "original successor and predecessor step");
        verifyCursor(span, first, last, offset);

        generated.put(OWNER.replace('.', '/') + ".java", """
                package ceylon.language;

                public final class CharacterSpan implements Iterable<Character, java.lang.Void> {
                    private final int first;
                    private final int last;
                    private final boolean increasing;

                    public CharacterSpan(int first, int last) {
                        this.first = first;
                        this.last = last;
                        increasing = Character.offsetSign(last, first) >= 0;
                        // The checked recursive test can throw during initialization, even in a traversal-only view.
                        if (Character.offsetSign(first, Character.getSuccessor(first)) > 0)
                            Character.offsetSign(Character.getPredecessor(last), last);
                    }

                    public Iterator<Character> iterator() {
                        return new Cursor();
                    }

                    private final class Cursor implements Iterator<Character> {
                        private boolean firstTime = true;
                        private java.lang.Object element = Character.instance(first);

                        public java.lang.Object next() {
                            if (element == finished_.get_()) return element;
                            int current = ((Character) element).intValue();
                            int result;
                            if (firstTime) {
                                firstTime = false;
                                result = current;
                            } else {
                                result = increasing ? Character.getSuccessor(current) : Character.getPredecessor(current);
                            }
                            Character value = Character.instance(result);
                            element = Character.offset(result, last) == 0 ? finished_.get_() : value;
                            return value;
                        }
                    }
                }
                """);
    }

    private static void verifyCursor(VerifiedSpan span, Declaration first, Declaration last, Declaration offset) {
        var unit = span.span().getUnit();
        var element = span.element().getDeclarationModel();
        var firstTime = span.firstTime().getDeclarationModel();
        var finished = unit.getLanguageModuleDeclaration("finished");
        require(reads(initializer(span.firstTime()), unit.getTrueValueDeclaration())
                && reads(initializer(span.element()), first), "original cursor initialization");
        var branch = (Tree.IfStatement) span.pull().getBlock().getStatements().getFirst();
        var is = (Tree.IsCondition) branch.getIfClause().getConditionList().getConditions().getFirst();
        var captured = (Tree.Variable) is.getVariable();
        require(is.getNot() && reads(captured.getSpecifierExpression().getExpression(), element)
                && is.getType().getTypeModel().getDeclaration() == unit.getLanguageModuleDeclaration("Finished"),
                "canonical Finished guard");
        var active = branch.getIfClause().getBlock().getStatements();
        var result = ((Tree.AttributeDeclaration) active.getFirst()).getDeclarationModel();
        var advance = (Tree.IfStatement) active.get(1);
        var onFirst = advance.getIfClause().getBlock().getStatements();
        var onNext = (Tree.SpecifierStatement) advance.getElseClause().getBlock().getStatements().getFirst();
        var next = (Tree.InvocationExpression) term(onNext.getSpecifierExpression().getExpression());
        require(active.size() == 4 && reads(condition(advance.getIfClause().getConditionList()), firstTime)
                && onFirst.size() == 2 && writes(onFirst.getFirst(), firstTime, unit.getFalseValueDeclaration())
                && writes(onFirst.getLast(), result, captured.getDeclarationModel())
                && reads(onNext.getBaseMemberExpression(), result)
                && target(next, span.step().getDeclarationModel()) && term(primary(next).getPrimary()) instanceof Tree.Outer
                && reads(argument(next), captured.getDeclarationModel()), "first value and later step");
        var update = (Tree.IfStatement) active.get(2);
        var end = (Tree.EqualOp) term(condition(update.getIfClause().getConditionList()));
        require(call(end.getLeftTerm(), offset, result, last) && zero(end.getRightTerm())
                && writes(update.getIfClause().getBlock().getStatements().getFirst(), element, finished)
                && writes(update.getElseClause().getBlock().getStatements().getFirst(), element, result)
                && reads(((Tree.Return) active.getLast()).getExpression(), result)
                && reads(((Tree.Return) branch.getElseClause().getBlock().getStatements().getFirst()).getExpression(), element),
                "exact exhaustion and yielded value");
    }

    private static Tree.Term initializer(Tree.AttributeDeclaration attribute) {
        return attribute.getSpecifierOrInitializerExpression().getExpression();
    }

    private static boolean writes(Tree.Statement statement, Declaration target, Declaration value) {
        var write = (Tree.SpecifierStatement) statement;
        return reads(write.getBaseMemberExpression(), target) && reads(write.getSpecifierExpression().getExpression(), value);
    }

    private static Tree.Expression condition(Tree.ConditionList list) {
        require(list.getConditions().size() == 1, "one original Boolean condition");
        return ((Tree.BooleanCondition) list.getConditions().getFirst()).getExpression();
    }

    private static boolean call(Tree.Term source, Declaration method, Declaration receiver, Declaration operand) {
        var call = (Tree.InvocationExpression) term(source);
        return target(call, method) && reads(primary(call).getPrimary(), receiver) && reads(argument(call), operand);
    }

    private static Tree.QualifiedMemberExpression primary(Tree.InvocationExpression call) {
        return (Tree.QualifiedMemberExpression) call.getPrimary();
    }

    private static boolean target(Tree.InvocationExpression call, Declaration method) {
        return primary(call).getDeclaration() == method;
    }

    private static Tree.Term argument(Tree.InvocationExpression call) {
        var args = call.getPositionalArgumentList().getPositionalArguments();
        require(call.getNamedArgumentList() == null && args.size() == 1, "one original argument");
        return ((Tree.ListedArgument) args.getFirst()).getExpression();
    }

    private static boolean property(Tree.Term source, Declaration property, Declaration receiver) {
        return term(source) instanceof Tree.QualifiedMemberExpression access && access.getDeclaration() == property
                && reads(access.getPrimary(), receiver);
    }

    private static Tree.Term term(Tree.Term source) {
        while (source instanceof Tree.Expression expression) source = expression.getTerm();
        return source;
    }

    private static boolean reads(Tree.Term source, Declaration target) {
        return term(source) instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() == target;
    }

    private static boolean zero(Tree.Term source) {
        return term(source) instanceof Tree.NaturalLiteral literal && literal.getText().equals("0");
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        var owner = loader.loadClass(OWNER);
        lookup.findConstructor(owner, MethodType.methodType(void.class, int.class, int.class));
        lookup.findVirtual(owner, "iterator", MethodType.methodType(loader.loadClass(LanguageRuntime.ITERATOR)));
        if (!loader.loadClass(LanguageRuntime.ITERABLE).isAssignableFrom(owner))
            throw new IllegalStateException("Character Span must use its checked Iterable carrier");
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new IllegalStateException("Unexpected checked Character Span: " + detail);
    }
}
