package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;

/** JVM companion for the checked original List prefix body. */
final class ListPrefixRuntimeProduct {
    static final String BINDINGS = "list-prefix-bindings.tsv";
    static final String OWNER = "ceylon.language.List$impl";
    static final String RECORD = """
            source\tselection\towner\tmember\tdescriptor
            language/runtime/ceylon/language/String.java\tnative fast path and List default dispatch\tceylon.language.String\tstartsWith\t(Lceylon/language/List;)Z
            language/runtime/ceylon/language/String.java\tnative boxed membership and equality\tceylon.language.String\tcontains,equals\t(Ljava/lang/Object;)Z
            language/runtime/ceylon/language/String.java\tnative code-point length guard and equality hash\tceylon.language.String\tshorterThan,hashCode\t(J)Z,()I
            language/src/ceylon/language/List.ceylon\toriginal size guard over the virtual slot\tceylon.language.List\tshorterThan\t(J)Z
            language/src/ceylon/language/List.ceylon\toriginal List<Anything> parameter, size guard and everyPair\tceylon.language.List$impl\tstartsWith\t(Lceylon/language/List;)Z
            language/src/ceylon/language/List.ceylon\tchecked null-sensitive Boolean(Element,Anything)\tceylon.language.List$impl$PrefixPredicate\t$call$\t(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
            """;

    static final String OMISSIONS = """
            List prefix Iterable transport\tList and Iterable keep their existing JVM parent contracts. Both adapters delegate to the public List.iterator slot.
            String prefix call-site carriers\tThe linked compiler admits boxed String, canonical Empty and Singleton<Character> as prefix values in the checked List<Anything> parameter.
            List companions outside prefix matching\tThe bounded companion supplies only startsWith and its original binary predicate. Other List defaults remain open.
            """;

    private ListPrefixRuntimeProduct() {}

    static String emit(VerifiedSequences checked, Map<String, String> generated) {
        var definition = (Tree.InterfaceDefinition) checked.list().syntax();
        var list = definition.getDeclarationModel();
        var unit = definition.getUnit();
        var element = list.getTypeParameters().getFirst().getType();
        var size = list.getDirectMember("size", null, false);
        var shorter = member(definition, "shorterThan");
        var shorterModel = shorter.getDeclarationModel();
        var length = shorterModel.getFirstParameterList().getParameters().getFirst();
        var prefix = member(definition, "startsWith");
        var prefixModel = prefix.getDeclarationModel();
        var sublist = prefixModel.getFirstParameterList().getParameters().getFirst();
        require(shorterModel.isDefault() && shorterModel.isShared()
                && length.getType().isExactly(unit.getIntegerType())
                && term(shorter) instanceof Tree.SmallerOp less
                && reference(less.getLeftTerm(), size) && reference(less.getRightTerm(), length.getModel()), "shorterThan size body");
        require(prefixModel.isDefault() && prefixModel.isShared()
                && prefixModel.getType().isExactly(unit.getBooleanType())
                && sublist.getType().isExactly(list.appliedType(null, List.of(unit.getAnythingType()))), "startsWith parameter");
        require(term(prefix) instanceof Tree.AndOp, "short-circuit size guard");
        var conjunction = (Tree.AndOp) term(prefix);
        require(conjunction.getLeftTerm() instanceof Tree.NotOp not
                && not.getTerm() instanceof Tree.InvocationExpression guard
                && reference(guard.getPrimary(), shorterModel)
                && arguments(guard, 1).getFirst() instanceof Tree.QualifiedMemberExpression argumentSize
                && argumentSize.getDeclaration() == size && reference(argumentSize.getPrimary(), sublist.getModel()),
                "virtual size guard");
        require(conjunction.getRightTerm() instanceof Tree.InvocationExpression, "everyPair call");
        var pair = (Tree.InvocationExpression) conjunction.getRightTerm();
        var inputs = arguments(pair, 3);
        require(reference(pair.getPrimary(), unit.getLanguageModuleDeclaration("everyPair"))
                && inputs.getFirst() instanceof Tree.This self && self.getTypeModel().isExactly(list.getType())
                && reference(inputs.get(1), sublist.getModel())
                && inputs.getLast() instanceof Tree.FunctionArgument, "ordered everyPair arguments");
        var predicate = (Tree.FunctionArgument) inputs.getLast();
        var positions = unit.getCallableArgumentTypes(predicate.getTypeModel());
        require(positions.size() == 2 && positions.getFirst().isExactly(element)
                && positions.getLast().isExactly(unit.getAnythingType()), "checked predicate types");
        verifyEquality(predicate);
        generated.put("ceylon/language/List$impl.java", """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public final class List$impl<Element> {
                    private final TypeDescriptor elementType;
                    private final List<Element> owner;

                    public List$impl(TypeDescriptor elementType, List<Element> owner) {
                        this.elementType = elementType;
                        this.owner = owner;
                    }

                    public boolean startsWith(List<?> sublist) {
                        return !owner.shorterThan(sublist.getSize())
                                && everyPair_.everyPair(iterable(owner), iterable(sublist), new PrefixPredicate(elementType));
                    }

                    private static <Element> Iterable<Element, Null> iterable(List<Element> list) {
                        return list::iterator;
                    }

                    private static final class PrefixPredicate extends AbstractCallable<Boolean> {
                        private static final TypeDescriptor ANYTHING = TypeDescriptor.klass(Anything.class);
                        private static final TypeDescriptor TAIL = TypeDescriptor.klass(
                                Tuple.class, ANYTHING, ANYTHING, TypeDescriptor.klass(Empty.class));

                        PrefixPredicate(TypeDescriptor elementType) {
                            super(TypeDescriptor.klass(Boolean.class),
                                    TypeDescriptor.klass(Tuple.class, ANYTHING, elementType, TAIL),
                                    "Boolean(Element,Anything)", (short) -1);
                        }

                        @Override public Boolean $call$(java.lang.Object first, java.lang.Object second) {
                            return Boolean.instance(first != null && second != null
                                    ? first.equals(second) : (first != null) == (second != null));
                        }
                    }
                }
                """);
        return "    default boolean shorterThan(long length) { return getSize() < length; }\n";
    }

    private static Tree.MethodDeclaration member(Tree.InterfaceDefinition owner, String name) {
        return owner.getInterfaceBody().getStatements().stream()
                .filter(statement -> statement instanceof Tree.MethodDeclaration method
                        && method.getDeclarationModel().getName().equals(name))
                .map(Tree.MethodDeclaration.class::cast).findFirst().orElseThrow();
    }

    private static Tree.Term term(Tree.MethodDeclaration method) {
        return method.getSpecifierExpression().getExpression().getTerm();
    }

    private static List<Tree.Term> arguments(Tree.InvocationExpression call, int size) {
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == size && arguments.stream().allMatch(Tree.ListedArgument.class::isInstance),
                "listed arguments");
        return arguments.stream().map(Tree.ListedArgument.class::cast).map(arg -> arg.getExpression().getTerm()).toList();
    }

    private static boolean reference(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression ref && ref.getDeclaration() == declaration;
    }

    private static void verifyEquality(Tree.FunctionArgument predicate) {
        var parameters = predicate.getParameterLists().getFirst().getParameters();
        require(parameters.size() == 2 && predicate.getExpression().getTerm() instanceof Tree.IfExpression, "predicate body");
        var first = parameters.getFirst().getParameterModel().getModel();
        var second = parameters.getLast().getParameterModel().getModel();
        var comparison = (Tree.IfExpression) predicate.getExpression().getTerm();
        var then = comparison.getIfClause();
        var conditions = then.getConditionList().getConditions();
        require(conditions.size() == 2, "predicate presence guards");
        var presentFirst = present(conditions.getFirst(), first);
        var presentSecond = present(conditions.getLast(), second);
        require(then.getExpression().getTerm() instanceof Tree.EqualOp equality
                && reference(equality.getLeftTerm(), presentFirst) && reference(equality.getRightTerm(), presentSecond)
                && comparison.getElseClause().getExpression().getTerm() instanceof Tree.EqualOp presence
                && presence.getLeftTerm() instanceof Tree.Exists left && reference(left.getTerm(), first)
                && presence.getRightTerm() instanceof Tree.Exists right && reference(right.getTerm(), second),
                "null-sensitive equality");
    }

    private static Declaration present(Tree.Condition condition, Declaration input) {
        require(condition instanceof Tree.ExistsCondition exists && !exists.getNot()
                && exists.getVariable() instanceof Tree.Variable variable
                && reference(variable.getSpecifierExpression().getExpression().getTerm(), input),
                "predicate presence argument");
        return ((Tree.Variable) ((Tree.ExistsCondition) condition).getVariable()).getDeclarationModel();
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        var list = loader.loadClass(LanguageRuntime.LIST);
        var string = loader.loadClass(LanguageRuntime.STRING);
        var companion = loader.loadClass(OWNER);
        lookup.findVirtual(list, "shorterThan", MethodType.methodType(boolean.class, long.class));
        lookup.findVirtual(companion, "startsWith", MethodType.methodType(boolean.class, list));
        lookup.findVirtual(string, "$ceylon$language$List$impl", MethodType.methodType(companion));
        lookup.findVirtual(string, "startsWith", MethodType.methodType(boolean.class, list));
        lookup.findVirtual(string, "contains", MethodType.methodType(boolean.class, Object.class));
        lookup.findVirtual(string, "equals", MethodType.methodType(boolean.class, Object.class));
    }

    private static void require(boolean condition, String binding) {
        if (!condition) throw new IllegalStateException("Unexpected checked List prefix " + binding);
    }
}
