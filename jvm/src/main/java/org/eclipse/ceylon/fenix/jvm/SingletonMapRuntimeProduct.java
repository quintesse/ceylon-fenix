package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;

/** Artifact metadata and linkage validation for the covariant Singleton refinement. */
final class SingletonMapRuntimeProduct {
    static final String BINDINGS = "singleton-map-bindings.tsv";
    static final String RECORD = """
            source	selection	owner	member	logical-signature
            language/src/ceylon/language/Singleton.ceylon	checked Iterable.map override and single collecting(element) call	ceylon.language.Singleton	map	<Result>(Result(Element)) -> Singleton<Result>
            """;

    private SingletonMapRuntimeProduct() {}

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
