package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedIndexedOwners;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;

/** Checks the original eager override before adding its native Callable dispatch slot. */
final class SingletonMapRuntimeProduct {
    static final String BINDINGS = "singleton-map-bindings.tsv";
    static final String RECORD = """
            source	selection	owner	member	logical-signature
            language/src/ceylon/language/Singleton.ceylon	checked Iterable.map override and single collecting(element) call	ceylon.language.Singleton	map	<Result>(Result(Element)) -> Singleton<Result>
            """;

    private SingletonMapRuntimeProduct() {}

    static String emit(VerifiedIndexedOwners checked) {
        var owner = checked.singleton();
        var model = owner.declaration();
        var unit = model.getUnit();
        var declaration = model.getDirectMember("map", null, false);
        var body = ((Tree.ClassDefinition) owner.syntax()).getClassBody().getStatements().stream()
                .filter(statement -> VerifiedSequences.declaration(statement) == declaration).findFirst().orElseThrow();
        require(body instanceof Tree.MethodDeclaration, "method body");
        var method = (Tree.MethodDeclaration) body;
        var map = method.getDeclarationModel();
        var iterable = unit.getIterableDeclaration();
        require(map.isShared() && map.isActual() && !map.isFormal() && !map.isDeclaredVoid()
                && map.getRefinedDeclaration() == iterable.getDirectMember("map", null, false)
                && map.getTypeParameters().size() == 1 && map.getParameterLists().size() == 1
                && map.getFirstParameterList().getParameters().size() == 1, "map declaration and Iterable refinement");

        var result = map.getTypeParameters().getFirst();
        var appliedResult = model.appliedType(null, List.of(result.getType()));
        var parameter = map.getFirstParameterList().getParameters().getFirst();
        require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getModel() instanceof Function,
                "required functional parameter");
        var collecting = (Function) parameter.getModel();
        require(collecting.isParameter() && !collecting.isDeclaredVoid() && collecting.getTypeParameters().isEmpty()
                && collecting.getParameterLists().size() == 1 && collecting.getFirstParameterList().getParameters().size() == 1
                && collecting.getType().isExactly(result.getType())
                && collecting.getFirstParameterList().getParameters().getFirst().getType().isExactly(checked.element().getType())
                && map.getType().isExactly(appliedResult), "checked Element and Result bindings");

        var outer = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
        require(outer.getPrimary() instanceof Tree.BaseTypeExpression constructor && constructor.getDeclaration() == model
                && constructor.getTarget().getTypeArgumentList().size() == 1
                && constructor.getTarget().getTypeArgumentList().getFirst().isExactly(result.getType())
                && outer.getTypeModel().isExactly(appliedResult), "result constructor application");
        var inner = (Tree.InvocationExpression) listed(outer).getExpression().getTerm();
        var element = listed(inner).getExpression().getTerm();
        require(inner.getPrimary() instanceof Tree.BaseMemberExpression callback && callback.getDeclaration() == collecting
                && inner.getTypeModel().isExactly(result.getType())
                && element instanceof Tree.BaseMemberExpression captured && captured.getDeclaration() == checked.captured()
                && element.getTypeModel().isExactly(checked.element().getType()), "single invocation on the captured Element");
        return """

                    public <%1$s> %2$s<%1$s> %3$s(TypeDescriptor resultType, Callable<? extends %1$s> %4$s) {
                        return new %2$s<>(resultType, %4$s.$call$(%5$s));
                    }
                """.formatted(result.getName(), model.getName(), map.getName(), collecting.getName(), checked.captured().getName());
    }

    private static Tree.ListedArgument listed(Tree.InvocationExpression invocation) {
        var arguments = invocation.getPositionalArgumentList();
        require(invocation.getNamedArgumentList() == null && arguments != null
                && arguments.getPositionalArguments().size() == 1
                && arguments.getPositionalArguments().getFirst() instanceof Tree.ListedArgument, "single listed argument");
        return (Tree.ListedArgument) arguments.getPositionalArguments().getFirst();
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.SINGLETON_CLASS);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var callable = loader.loadClass(LanguageRuntime.CALLABLE);
        var map = owner.getDeclaredMethod("map", descriptor, callable);
        require(map.getTypeParameters().length == 1, "JVM generic result");
        var result = map.getTypeParameters()[0];
        require(map.getGenericReturnType() instanceof ParameterizedType output && output.getRawType() == owner
                && output.getActualTypeArguments()[0].equals(result)
                && map.getGenericParameterTypes()[1] instanceof ParameterizedType input && input.getRawType() == callable
                && input.getActualTypeArguments()[0] instanceof WildcardType wildcard
                && wildcard.getUpperBounds()[0].equals(result), "JVM owner, parameter and return binding");
    }

    private static void require(boolean condition, String location) {
        if (!condition) throw new IllegalStateException("Unexpected checked Singleton.map " + location);
    }
}
