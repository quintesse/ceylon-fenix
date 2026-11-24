package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedEmptyOrSingleton;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Emits the verified conditional once, with both results using the shared Sequential owner. */
final class EmptyOrSingletonRuntimeProduct {
    static final String BINDINGS = "empty-or-singleton-bindings.tsv";
    static final String OMISSIONS = """
            emptyOrSingleton applications outside Integer?\tThe checked generic body is emitted once; Ceylon call lowering supplies the closed Integer intersection descriptor
            emptyOrSingleton general union descriptors\tThe logical result is []|[Element&Object]; the JVM uses Sequential<?> for the common view
            """;

    private EmptyOrSingletonRuntimeProduct() {}

    static String emit(VerifiedEmptyOrSingleton checked, Map<String, String> generated) {
        var method = checked.method().getDeclarationModel();
        var name = method.getName();
        var element = method.getTypeParameters().getFirst().getName();
        var parameter = method.getFirstParameterList().getParameters().getFirst().getName();
        var guard = (Tree.Variable) checked.exists().getVariable();
        var tested = ((Tree.BaseMemberExpression) guard.getSpecifierExpression().getExpression().getTerm()).getDeclaration().getName();
        var item = (Tree.ListedArgument) checked.present().getSequencedArgument().getPositionalArguments().getFirst();
        var narrowed = ((Tree.BaseMemberExpression) item.getExpression().getTerm()).getDeclaration().getName();
        var absent = checked.absent().getUnit().getLanguageModuleDeclaration("empty").getName();
        generated.put("ceylon/language/" + name + "_.java", """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.Name;
                import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public final class %1$s_ {
                    private %1$s_() {}

                    @TypeInfo("[]|[Element&Object]")
                    public static <%2$s> Sequential<?> %1$s(@Ignore TypeDescriptor $present, @Name("%3$s") %2$s %3$s) {
                        return %4$s != null
                                ? new Tuple<%2$s,%2$s,Empty>($present, $present, TypeDescriptor.klass(Empty.class), %5$s, %6$s_.get_())
                                : %6$s_.get_();
                    }
                }
                """.formatted(name, element, parameter, tested, narrowed, absent));
        return """
                source\towner\tmember\tlogical-signature\tdescriptor
                language/src/ceylon/language/emptyOrSingleton.ceylon\tceylon.language.emptyOrSingleton_\temptyOrSingleton\t<Element>(Element) -> []|[Element&Object]\t(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Ljava/lang/Object;)Lceylon/language/Sequential;
                """;
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.EMPTY_OR_SINGLETON);
        var sequential = loader.loadClass(LanguageRuntime.SEQUENTIAL);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var method = owner.getMethod(VerifiedEmptyOrSingleton.NAME, descriptor, Object.class);
        var generic = method.getTypeParameters();
        if (method.getReturnType() != sequential || generic.length != 1 || !generic[0].getName().equals("Element")
                || !method.getGenericParameterTypes()[1].equals(generic[0])
                || !(method.getGenericReturnType() instanceof ParameterizedType result) || result.getRawType() != sequential
                || !(result.getActualTypeArguments()[0] instanceof WildcardType))
            throw new IllegalStateException("Unexpected emptyOrSingleton JVM signature");

        var integer = loader.loadClass(LanguageRuntime.INTEGER);
        var present = descriptor.getMethod("klass", Class.class, descriptor.arrayType())
                .invoke(null, integer, java.lang.reflect.Array.newInstance(descriptor, 0));
        var payload = integer.getMethod("instance", long.class).invoke(null, 42L);
        var empty = loader.loadClass(LanguageRuntime.EMPTY_SINGLETON).getMethod("get_").invoke(null);
        var tuple = method.invoke(null, present, payload);
        if (method.invoke(null, present, null) != empty || tuple.getClass() != loader.loadClass(LanguageRuntime.TUPLE)
                || sequential.getMethod("get", long.class).invoke(tuple, 0L) != payload
                || sequential.getMethod("getRest").invoke(tuple) != empty)
            throw new IllegalStateException("Unexpected emptyOrSingleton runtime results");
    }
}
