package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStreamUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;

/** Artifact metadata and linkage validation for the public Iterable projection. */
final class IterableMapRuntimeProduct {
    static final String BINDINGS = "iterable-map-bindings.tsv";
    static final String UPSTREAM = "language/src/ceylon/language/Iterable.ceylon";
    static final String RECORD = """
            source	selection	owner	member	logical-signature
            language/src/ceylon/language/Iterable.ceylon	checked formal	ceylon.language.Iterable	iterator	() -> Iterator<Element>
            language/src/ceylon/language/Iterable.ceylon	checked comprehension over this	ceylon.language.Iterable	map	<Result>(Result(Element)) -> Iterable<Result,Absent>
            language/src/ceylon/language/Singleton.ceylon	covariant JVM bridge	ceylon.language.Singleton	map	<Result>(Result(Element)) -> Singleton<Result>
            """;
    private static final String OMISSIONS = """
            Iterable surface	%s
            Iterable.map receivers	Source producers with Null absence inherit the default. Singleton retains its eager refinement and the Nothing view. %s
            """;

    private IterableMapRuntimeProduct() {}

    static String omissions(boolean string, boolean selectedSequence) {
        var surface = selectedSequence ? "The iterator formal, the map, take and skip defaults and the bounded sequence and collect default-body bindings are projected."
                : "Only the iterator formal and map default are projected";
        var receivers = selectedSequence
                ? "Empty exposes its original map refinement. String, native Array, its live List view, ArraySequence and Subsequence expose the projected JVM Iterable."
                : string ? "Empty exposes its original map refinement and String uses this JVM interface for construction and traversal."
                : "Empty and other sequence implementations do not expose this JVM interface.";
        return OMISSIONS.formatted(surface, receivers);
    }

    static String surface(VerifiedStreamUnit checked,
            String staticEntry, boolean receiverAbsence) {
        var owner = checked.declaration();
        var iterator = (Function) owner.getDirectMember("iterator", null, false);
        var map = owner.getDirectMember("map", null, false);
        var element = owner.getTypeParameters().getFirst();
        if (!iterator.isFormal() || !iterator.getFirstParameterList().getParameters().isEmpty()
                || iterator.getType().getDeclaration() != owner.getUnit().getIteratorDeclaration()
                || !iterator.getType().getTypeArgumentList().getFirst().isExactly(element.getType())
                || checked.owners().stream().noneMatch(syntax -> syntax.getDeclarationModel() == iterator))
            throw new IllegalStateException("Missing checked Iterable iterator formal");
        var syntax = checked.owners().stream().filter(candidate -> candidate.getDeclarationModel() == map)
                .map(Tree.MethodDeclaration.class::cast).findFirst().orElseThrow();
        var lowered = JavaEmitter.emitIterableComprehension(syntax, "Mapped", staticEntry, receiverAbsence);
        var header = """
                package ceylon.language;

                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public interface Iterable<%s, %s> {
                    Iterator<%s> %s();

                """.formatted(element.getName(), owner.getTypeParameters().getLast().getName(), element.getName(), iterator.getName());
        if (receiverAbsence) header += """
                    default TypeDescriptor $mappedAbsentType$() {
                        return TypeDescriptor.klass(Null.class);
                    }

                """;
        return header + lowered.instanceMethod() + lowered.staticMethod() + "}\n\n" + lowered.classes();
    }

    static void verify(ClassLoader loader, boolean covariant) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.ITERABLE);
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var singleton = loader.loadClass(LanguageRuntime.SINGLETON_CLASS);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var callable = loader.loadClass(LanguageRuntime.CALLABLE);
        var parameters = owner.getTypeParameters();
        var map = owner.getDeclaredMethod("map", descriptor, callable);
        var result = map.getTypeParameters()[0];
        require(parameters.length == 2 && map.isDefault()
                && owner.getDeclaredMethod("iterator").getGenericReturnType() instanceof ParameterizedType cursor
                && cursor.getRawType() == iterator && (covariant
                    ? cursor.getActualTypeArguments()[0] instanceof WildcardType item && item.getUpperBounds()[0].equals(parameters[0])
                    : cursor.getActualTypeArguments()[0].equals(parameters[0]))
                && map.getGenericReturnType() instanceof ParameterizedType output && output.getRawType() == owner
                && Arrays.equals(output.getActualTypeArguments(), new Object[]{result, parameters[1]})
                && map.getGenericParameterTypes()[1] instanceof ParameterizedType input && input.getRawType() == callable
                && input.getActualTypeArguments()[0] instanceof WildcardType wildcard
                && wildcard.getUpperBounds()[0].equals(result), "JVM iterator and map signatures");
        require(Arrays.stream(singleton.getDeclaredMethods()).anyMatch(method -> method.isBridge()
                && method.getName().equals(map.getName()) && method.getReturnType() == owner
                && Arrays.equals(method.getParameterTypes(), map.getParameterTypes())), "covariant Singleton bridge");
    }

    private static void require(boolean condition, String location) {
        if (!condition) throw new IllegalStateException("Unexpected Iterable.map " + location);
    }
}
