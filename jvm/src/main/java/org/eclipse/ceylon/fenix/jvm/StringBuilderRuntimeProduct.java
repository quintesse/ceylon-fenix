package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStringBuilder;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformStringBuilder;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.interop.PlatformStringBuilder.*;

/** JVM projection of the checked formatter-reached StringBuilder behavior. */
final class StringBuilderRuntimeProduct {
    static final String BINDINGS = "string-builder-bindings.tsv";

    private final VerifiedStringBuilder checked;
    private final Unit unit;
    private final Declaration backing;

    private StringBuilderRuntimeProduct(VerifiedStringBuilder checked) {
        this.checked = checked;
        unit = checked.implementation().getUnit();
        var field = member("builder", Tree.AttributeDeclaration.class);
        var initializer = call(field.getSpecifierOrInitializerExpression().getExpression());
        require(initializer.getPrimary() instanceof Tree.BaseTypeExpression type && type.getDeclaration() == platform(CONSTRUCTOR)
                && arguments(initializer).isEmpty() && !field.getDeclarationModel().isShared(), "native backing constructor");
        backing = field.getDeclarationModel();
    }

    static String emit(VerifiedStringBuilder checked, Map<String, String> generated) {
        var projection = new StringBuilderRuntimeProduct(checked);
        generated.put("ceylon/language/StringBuilder.java", projection.source());
        return projection.bindings();
    }

    private String source() {
        var text = member("string", Tree.AttributeDeclaration.class);
        var read = (Tree.QualifiedMemberExpression) term(text.getSpecifierOrInitializerExpression().getExpression());
        require(read.getDeclaration() == unit.getObjectDeclaration().getDirectMember("string", null, false)
                && reference(read.getPrimary()) == backing
                && text.getDeclarationModel().getType().isExactly(unit.getStringType()), "native Object.string mapping");
        var stringAppend = append("append", APPEND, unit.getStringType());
        var characterAppend = append("appendCharacter", APPEND_CODE_POINT, unit.getCharacterType());
        verifyCursor();
        verifyMembership();
        return """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.Util;

                public final class StringBuilder implements Iterable<Character, Null> {
                    private final java.lang.StringBuilder builder = new java.lang.StringBuilder();

                    public StringBuilder() {}

                    public StringBuilder append(java.lang.String string) {
                        builder.%s(string);
                        return this;
                    }

                    public StringBuilder appendCharacter(int character) {
                        builder.%s(character);
                        return this;
                    }

                    public java.lang.String getString() {
                        return builder.%s();
                    }

                    public Iterator<Character> iterator() {
                        return new Cursor();
                    }

                    private final class Cursor implements Iterator<Character> {
                        private long offset;

                        public java.lang.Object next() {
                            if (offset < builder.%s()) {
                                int codePoint = builder.%s(Util.toInt(offset));
                                offset += java.lang.Character.%s(codePoint);
                                return Character.instance(codePoint);
                            }
                            return finished_.get_();
                        }
                    }

                    public boolean contains(java.lang.Object element) {
                        var cursor = iterator();
                        for (java.lang.Object item; (item = cursor.next()) != finished_.get_();) {
                            if (item != null && item.equals(element)) return true;
                        }
                        return false;
                    }

                    public boolean containsAny(Iterable<?, ?> elements) {
                        var cursor = elements.iterator();
                        for (java.lang.Object item; (item = cursor.next()) != finished_.get_();) {
                            if (contains(item)) return true;
                        }
                        return false;
                    }
                }
                """.formatted(stringAppend, characterAppend, name(TEXT), name(LENGTH), name(CODE_POINT_AT), name(CHAR_COUNT));
    }

    private String append(String name, PlatformStringBuilder selection, org.eclipse.ceylon.model.typechecker.model.Type type) {
        var method = member(name, Tree.MethodDefinition.class);
        var statements = method.getBlock().getStatements();
        var formals = method.getDeclarationModel().getFirstParameterList().getParameters();
        require(formals.size() == 1 && formals.getFirst().getType().isExactly(type) && statements.size() == 2,
                "checked append signature and body");
        var parameter = formals.getFirst().getModel();
        var effect = call(((Tree.ExpressionStatement) statements.getFirst()).getExpression());
        var inputs = arguments(effect);
        require(platformCall(effect, selection, backing) && inputs.size() == 1
                && term(((Tree.Return) statements.getLast()).getExpression()) instanceof Tree.This, "fluent native append");
        if (selection == APPEND_CODE_POINT) {
            var codePoint = (Tree.QualifiedMemberExpression) term(inputs.getFirst());
            require(codePoint.getDeclaration() == unit.getCharacterDeclaration().getMember("integer", null, false)
                    && reference(codePoint.getPrimary()) == parameter, "checked Character.integer operand");
        } else require(reference(inputs.getFirst()) == parameter, "checked String append operand");
        return name(selection);
    }

    private void verifyCursor() {
        var iterator = member("iterator", Tree.MethodDefinition.class);
        require(iterator.getDeclarationModel().getType().isExactly(unit.getIteratorDeclaration()
                .appliedType(null, List.of(unit.getCharacterType()))), "checked iterator signature");
        var block = iterator.getBlock().getStatements();
        require(block.size() == 2, "iterator object and return");
        var object = (Tree.ObjectDefinition) block.getFirst();
        require(reference(((Tree.Return) block.getLast()).getExpression()) == object.getDeclarationModel(), "original cursor object");
        var members = object.getClassBody().getStatements();
        require(members.size() == 2, "two cursor members");
        var offset = (Tree.AttributeDeclaration) members.getFirst();
        require(offset.getDeclarationModel().isVariable() && offset.getDeclarationModel().getType().isExactly(unit.getIntegerType())
                && term(offset.getSpecifierOrInitializerExpression().getExpression()) instanceof Tree.NaturalLiteral zero
                && zero.getText().equals("0"), "fresh integer cursor offset");
        var next = (Tree.MethodDefinition) members.getLast();
        var branch = only(next.getBlock(), Tree.IfStatement.class);
        var bound = (Tree.SmallerOp) term(condition(branch));
        var length = call(bound.getRightTerm());
        require(reference(bound.getLeftTerm()) == offset.getDeclarationModel() && platformCall(length, LENGTH, backing)
                && arguments(length).isEmpty(), "live JVM length check");
        var hit = branch.getIfClause().getBlock().getStatements();
        require(hit.size() == 3, "cursor code point, advancement and yield");
        var point = (Tree.AttributeDeclaration) hit.getFirst();
        var read = call(point.getSpecifierOrInitializerExpression().getExpression());
        require(platformCall(read, CODE_POINT_AT, backing) && arguments(read).size() == 1
                && reference(arguments(read).getFirst()) == offset.getDeclarationModel(), "actual JVM codePointAt");
        var advance = (Tree.AddAssignOp) term(((Tree.ExpressionStatement) hit.get(1)).getExpression());
        var count = call(advance.getRightTerm());
        require(reference(advance.getLeftTerm()) == offset.getDeclarationModel() && target(count) == platform(CHAR_COUNT)
                && arguments(count).size() == 1 && reference(arguments(count).getFirst()) == point.getDeclarationModel(),
                "code point width advancement");
        var value = (Tree.QualifiedMemberExpression) term(((Tree.Return) hit.getLast()).getExpression());
        require(value.getDeclaration() == unit.getIntegerDeclaration().getMember("character", null, false)
                && reference(value.getPrimary()) == point.getDeclarationModel()
                && reference(only(branch.getElseClause().getBlock(), Tree.Return.class).getExpression())
                        == unit.getLanguageModuleDeclaration("finished"), "Character yield and canonical Finished");
    }

    private void verifyMembership() {
        var contains = checked.contains();
        var containsParameter = contains.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        var collectionLoop = only(contains.getBlock(), Tree.ForStatement.class);
        var elements = collectionLoop.getForClause();
        var element = (Tree.ValueIterator) elements.getForIterator();
        var matches = only(elements.getBlock(), Tree.IfStatement.class);
        var conditions = matches.getIfClause().getConditionList().getConditions();
        require(term(element.getSpecifierExpression().getExpression()) instanceof Tree.This && conditions.size() == 2
                && conditions.getFirst() instanceof Tree.ExistsCondition exists && !exists.getNot()
                && matches.getElseClause() == null, "checked Collection.contains traversal and null guard");
        var narrowed = (Tree.Variable) ((Tree.ExistsCondition) conditions.getFirst()).getVariable();
        var equality = (Tree.EqualOp) term(((Tree.BooleanCondition) conditions.getLast()).getExpression());
        require(original(reference(equality.getLeftTerm())) == element.getVariable().getDeclarationModel()
                && reference(equality.getRightTerm()) == containsParameter
                && original(narrowed.getDeclarationModel()) == element.getVariable().getDeclarationModel(),
                "checked Collection equality operand order");
        membershipReturns(collectionLoop, matches);

        var any = checked.containsAny();
        var anyParameter = any.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        var categoryLoop = only(any.getBlock(), Tree.ForStatement.class);
        var candidates = categoryLoop.getForClause();
        var candidate = (Tree.ValueIterator) candidates.getForIterator();
        var match = only(candidates.getBlock(), Tree.IfStatement.class);
        var test = call(condition(match));
        require(reference(candidate.getSpecifierExpression().getExpression()) == anyParameter && match.getElseClause() == null
                && target(test) == contains.getDeclarationModel().getRefinedDeclaration() && arguments(test).size() == 1
                && reference(arguments(test).getFirst()) == candidate.getVariable().getDeclarationModel(),
                "checked Category.contains dispatch and candidate order");
        membershipReturns(categoryLoop, match);
    }

    private void membershipReturns(Tree.ForStatement loop, Tree.IfStatement match) {
        require(reference(only(match.getIfClause().getBlock(), Tree.Return.class).getExpression()) == unit.getTrueValueDeclaration()
                && reference(only(loop.getElseClause().getBlock(), Tree.Return.class).getExpression())
                        == unit.getFalseValueDeclaration(), "early true and exhausted false");
    }

    private String bindings() {
        var record = new StringBuilder("selection\trole\tdeclaring owner\tinvocation owner\tmember\tdescriptor\n");
        for (var selection : PlatformStringBuilder.values()) {
            var fact = checked.platform().get(selection);
            var key = fact.key();
            String role = switch (selection) {
                case CONSTRUCTOR, APPEND, APPEND_CODE_POINT, TEXT, LENGTH, CODE_POINT_AT, CHAR_COUNT -> "executed";
                default -> "semantic checking";
            };
            record.append(selection.name()).append('\t').append(role).append('\t').append(fact.declaringOwner()).append('\t')
                    .append(key.owner()).append('\t').append(key.name()).append('\t').append(key.descriptor()).append('\n');
        }
        record.append("INDEX_ERROR\tsemantic checking\tjava.lang.IndexOutOfBoundsException\tjava.lang.IndexOutOfBoundsException")
                .append("\t<type>\tLjava/lang/IndexOutOfBoundsException;\n");
        record.append("CHAR_ARRAY\tsemantic checking\t[C\tjava.lang.CharArray\t<type>\t[C\n");
        return record.toString();
    }

    private Declaration platform(PlatformStringBuilder member) {
        return checked.declarations().get(member);
    }

    private String name(PlatformStringBuilder member) {
        return checked.platform().get(member).key().name();
    }

    private boolean platformCall(Tree.InvocationExpression call, PlatformStringBuilder member, Declaration receiver) {
        return call.getPrimary() instanceof Tree.QualifiedMemberExpression qualified
                && qualified.getDeclaration() == platform(member) && reference(qualified.getPrimary()) == receiver;
    }

    private <T extends Tree.Declaration> T member(String name, Class<T> kind) {
        return checked.implementation().getClassBody().getStatements().stream().filter(kind::isInstance)
                .map(kind::cast).filter(site -> site.getDeclarationModel().getName().equals(name)).findFirst().orElseThrow();
    }

    private static Tree.Term term(Tree.Term value) {
        while (value instanceof Tree.Expression expression) value = expression.getTerm();
        return value;
    }

    private static Declaration reference(Tree.Term value) { return ((Tree.BaseMemberExpression) term(value)).getDeclaration(); }
    private static Tree.InvocationExpression call(Tree.Term value) { return (Tree.InvocationExpression) term(value); }
    private static Declaration target(Tree.InvocationExpression call) {
        return ((Tree.StaticMemberOrTypeExpression) call.getPrimary()).getDeclaration();
    }

    private static List<Tree.Expression> arguments(Tree.InvocationExpression invocation) {
        require(invocation.getNamedArgumentList() == null && invocation.getPositionalArgumentList() != null, "ordered arguments");
        return invocation.getPositionalArgumentList().getPositionalArguments().stream()
                .map(Tree.ListedArgument.class::cast).map(Tree.ListedArgument::getExpression).toList();
    }

    private static Declaration original(Declaration declaration) {
        while (declaration instanceof TypedDeclaration typed && typed.getOriginalDeclaration() != null)
            declaration = typed.getOriginalDeclaration();
        return declaration;
    }

    private static <T extends Tree.Statement> T only(Tree.Block block, Class<T> type) {
        require(block.getStatements().size() == 1, "one selected statement");
        return type.cast(block.getStatements().getFirst());
    }

    private static Tree.Expression condition(Tree.IfStatement branch) {
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 1, "one selected condition");
        return ((Tree.BooleanCondition) conditions.getFirst()).getExpression();
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.STRING_BUILDER);
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var lookup = MethodHandles.publicLookup();
        require(iterable.isAssignableFrom(owner), "public checked iterator carrier");
        lookup.findConstructor(owner, MethodType.methodType(void.class));
        lookup.findVirtual(owner, "append", MethodType.methodType(owner, String.class));
        lookup.findVirtual(owner, "appendCharacter", MethodType.methodType(owner, int.class));
        lookup.findVirtual(owner, "getString", MethodType.methodType(String.class));
        lookup.findVirtual(owner, "iterator", MethodType.methodType(iterator));
        lookup.findVirtual(owner, "contains", MethodType.methodType(boolean.class, Object.class));
        lookup.findVirtual(owner, "containsAny", MethodType.methodType(boolean.class, iterable));
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new IllegalStateException("Unexpected checked StringBuilder body: " + detail);
    }
}
