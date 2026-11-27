package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStreamUnit;
import org.eclipse.ceylon.model.typechecker.model.Function;

/** JVM transport for the checked Iterable.map comprehension and its virtual override. */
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

    static void emit(VerifiedStreamUnit checked, Map<String, String> generated, boolean nonemptyFloat) {
        var owner = checked.declaration();
        var iterator = (Function) owner.getDirectMember("iterator", null, false);
        var map = (Function) owner.getDirectMember("map", null, false);
        var members = checked.owners().stream().map(syntax -> syntax.getDeclarationModel()).toList();
        var element = owner.getTypeParameters().getFirst();
        require(members.contains(map) && members.contains(iterator) && iterator.isFormal()
                && iterator.getFirstParameterList().getParameters().isEmpty()
                && iterator.getType().getDeclaration() == owner.getUnit().getIteratorDeclaration()
                && iterator.getType().getTypeArgumentList().getFirst().isExactly(element.getType()), "iterator formal and checked map");
        var projection = """
                package ceylon.language;

                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public interface Iterable<%1$s, %2$s> {
                    Iterator<%1$s> %3$s();

                    default <%4$s> Iterable<%4$s, %2$s> %5$s(TypeDescriptor resultType, Callable<? extends %4$s> collecting) {
                        return new Mapped<>(this, resultType, collecting);
                    }
                }

                final class Mapped<R, A> implements Iterable<R, A>, ReifiedType {
                    private final Iterable<?, A> source;
                    private final TypeDescriptor resultType;
                    private final Callable<? extends R> collecting;

                    Mapped(Iterable<?, A> source, TypeDescriptor resultType, Callable<? extends R> collecting) {
                        this.source = source;
                        this.resultType = resultType;
                        this.collecting = collecting;
                    }

                    public TypeDescriptor $getType$() {
                        // The admitted receivers inheriting the default have checked Absent=Null.
                        return TypeDescriptor.klass(Iterable.class, resultType, TypeDescriptor.klass(Null.class));
                    }

                    public Iterator<R> iterator() {
                        return new Cursor<>(resultType, source.iterator(), collecting);
                    }

                    private static final class Cursor<R> extends BaseIterator<R> {
                        private final Iterator<?> source;
                        private final Callable<? extends R> collecting;
                        private boolean exhausted;

                        Cursor(TypeDescriptor resultType, Iterator<?> source, Callable<? extends R> collecting) {
                            super(resultType);
                            this.source = source;
                            this.collecting = collecting;
                        }

                        public java.lang.Object next() {
                            if (exhausted) return finished_.get_();
                            var element = source.next();
                            if (element == finished_.get_()) {
                                exhausted = true;
                                return element;
                            }
                            return collecting.$call$(element);
                        }
                    }
                }
                """.formatted(element.getName(), owner.getTypeParameters().getLast().getName(), iterator.getName(),
                        map.getTypeParameters().getFirst().getName(), map.getName());
        if (nonemptyFloat) projection = projection.replace(
                "    Iterator<Element> iterator();",
                """
                    Iterator<Element> iterator();

                    default TypeDescriptor $mappedAbsentType$() {
                        return TypeDescriptor.klass(Null.class);
                    }""".indent(4).stripTrailing())
                .replace("        // The admitted receivers inheriting the default have checked Absent=Null.\n", "")
                .replace("return TypeDescriptor.klass(Iterable.class, resultType, TypeDescriptor.klass(Null.class));",
                        "return TypeDescriptor.klass(Iterable.class, resultType, $mappedAbsentType$());")
                .replace("    public Iterator<R> iterator() {", """
                    public TypeDescriptor $mappedAbsentType$() {
                        return source.$mappedAbsentType$();
                    }

                    public Iterator<R> iterator() {""".indent(4).stripTrailing());
        generated.put("ceylon/language/Iterable.java", projection);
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
