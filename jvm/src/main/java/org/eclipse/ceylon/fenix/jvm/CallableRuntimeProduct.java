package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.Array;
import java.lang.reflect.Modifier;
import java.util.List;

/** Verification and provenance for the bounded native AbstractCallable projection. */
final class CallableRuntimeProduct {
    static final String BINDINGS = "callable-bindings.tsv";
    static final String RECORD = """
            source	selection	owner	member	descriptor
            language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractCallable.java	original constructor, instance methods and metadata	org.eclipse.ceylon.compiler.java.language.AbstractCallable	$call$	(Ljava/lang/Object;)Ljava/lang/Object;
            language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractCallable.java	original boxed return and arguments descriptor	org.eclipse.ceylon.compiler.java.language.AbstractCallable	$getType$	()Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
            """;
    private static final String OMISSIONS = """
            AbstractCallable.$spreadVarargs$ (both helpers)	General sequencing and Util.sequentialCopy remain outside this projection
            Callable application beyond fixed %s	General spread, tuple shapes and binary callable emission remain open for source libraries
            """;

    private CallableRuntimeProduct() {}

    static String omissions(boolean optionalInput, boolean fixedBinary) {
        var selected = optionalInput ? "Integer(Integer) and Integer(Integer?)" : "Integer(Integer)";
        if (!fixedBinary) return OMISSIONS.formatted(selected);
        return OMISSIONS.formatted(selected + " and the checked everyPair Boolean predicates")
                .replace("General spread, tuple shapes and binary callable emission remain open for source libraries",
                        "General spread, other tuple shapes and other binary callables remain open for source libraries");
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var base = loader.loadClass(LanguageRuntime.ABSTRACT_CALLABLE);
        var callable = loader.loadClass(LanguageRuntime.CALLABLE);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var integer = loader.loadClass(LanguageRuntime.INTEGER);
        var empty = loader.loadClass(LanguageRuntime.EMPTY);
        var arguments = Array.newInstance(descriptor, 0);
        var factory = descriptor.getMethod("klass", Class.class, arguments.getClass());
        var returnType = factory.invoke(null, integer, arguments);
        var other = factory.invoke(null, empty, arguments);
        var pair = Array.newInstance(descriptor, 2);
        Array.set(pair, 0, returnType);
        Array.set(pair, 1, other);
        var applied = factory.invoke(null, base, pair);
        base.getConstructor(descriptor, descriptor, String.class, short.class);
        if (!Modifier.isAbstract(base.getModifiers()) || base.getTypeParameters().length != 1
                || !callable.isAssignableFrom(base) || base.getDeclaredMethods().length != 18
                || descriptor.getMethod("getKlass").invoke(applied) != base
                || !descriptor.getMethod("arguments").invoke(applied).equals(List.of(returnType, other)))
            throw new IllegalStateException("Unexpected native AbstractCallable contract");
    }
}
