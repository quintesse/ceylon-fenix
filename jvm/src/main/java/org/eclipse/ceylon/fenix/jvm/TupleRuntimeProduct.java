package org.eclipse.ceylon.fenix.jvm;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked public Sequence projection and linkage checks for the selected native Tuple. */
final class TupleRuntimeProduct {
    static final String BINDINGS = "tuple-bindings.tsv";
    private static final String TUPLE_OMISSIONS = """
            Tuple other constructors, shapes, flattening and collection methods	The native selection accepts one payload and the canonical Empty tail
            Tuple metamodel descriptor lookup and union	Integer and Empty have closed nominal mappings; Character provides ReifiedType and Empty contributes bottom
            Tuple Java serialization interface and serialVersionUID	Java object stream serialization is outside the selected native projection
            Tuple Ceylon serialization interface, annotation and graph hooks	Serialization constructor, MemberImpl, reachable references and metamodel declarations are outside the selected native projection
            Tuple unselected native annotations and mixin delegates	Selected native metadata and linked public slots provide the bounded JVM projection
            """;

    private TupleRuntimeProduct() {}

    static String omissions(boolean selectedSequence) {
        return (selectedSequence
                ? "Other Sequence slots\tThe checked first, lastIndex and rest slots are projected alongside the inherited List and Sequential slots.\n"
                : "Sequence outside first and inherited List and Sequential slots\tOnly the checked public slots needed for a one-item native Tuple are projected\n")
                + TUPLE_OMISSIONS;
    }

    static String emit(VerifiedSequences checked, Map<String, String> generated) {
        var sequence = checked.sequence().declaration();
        var unit = sequence.getUnit();
        var element = sequence.getTypeParameters().getFirst();
        var first = (Value) sequence.getDirectMember("first", null, false);
        require(sequence == unit.getSequenceDeclaration() && element.isCovariant()
                && sequence.getType().getSupertype(unit.getSequentialDeclaration()).isExactly(unit.getSequentialType(element.getType()))
                && first.isShared() && first.isFormal() && first.getType().isExactly(element.getType()), "Sequence slots");

        var tuple = unit.getTupleDeclaration();
        var parameters = tuple.getTypeParameters();
        require(tuple.isShared() && tuple.isFinal() && tuple.isNative()
                && parameters.stream().map(TypeParameter::getName).toList().equals(List.of("Element", "First", "Rest"))
                && parameters.stream().allMatch(TypeParameter::isCovariant), "Tuple declaration");
        var tupleElement = parameters.get(0).getType();
        var tupleFirst = parameters.get(1).getType();
        var tupleRest = parameters.get(2).getType();
        var initializer = tuple.getParameterList().getParameters();
        require(tuple.getType().getSupertype(sequence).isExactly(sequence.appliedType(null, List.of(tupleElement)))
                && parameters.get(1).getSatisfiedTypes().getFirst().isExactly(tupleElement)
                && parameters.get(2).getSatisfiedTypes().getFirst().isExactly(unit.getSequentialType(tupleElement))
                && parameters.get(2).getDefaultTypeArgument().isExactly(unit.getEmptyType())
                && initializer.size() == 2 && initializer.get(0).getName().equals("first")
                && initializer.get(0).getType().isExactly(tupleFirst) && initializer.get(1).getName().equals("rest")
                && initializer.get(1).getType().isExactly(tupleRest), "Tuple initializer and generic bounds");

        generated.put("ceylon/language/Sequence.java", """
                package ceylon.language;
                public interface %s<%s> extends %s<%s> {
                    %s %s();
                }
                """.formatted(sequence.getName(), element.getName(), checked.sequential().declaration().getName(),
                        element.getName(), element.getName(), SourceLibrarySymbols.getter(first.getName())));
        return """
                source	selection	owner	member	descriptor
                language/src/ceylon/language/Sequence.ceylon	formal first and inherited sequence slots	ceylon.language.Sequence	getFirst	()Ljava/lang/Object;
                language/src/ceylon/language/Tuple.ceylon	checked logical arguments Element,First,Rest	ceylon.language.Tuple	<init>	three ordered TypeDescriptor arguments and two value arguments
                language/runtime/ceylon/language/Tuple.java	adapted native initializer, first, rest, size, indexed read and cursor	ceylon.language.Tuple	<init>,getFirst,getRest,getSize,getFromFirst,iterator	selected native methods
                language/runtime/ceylon/language/Tuple.java	adapted nominal descriptor computation and original cache	ceylon.language.Tuple	$getType$	()Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;
                language/runtime/ceylon/language/Tuple.java	original native cursor with adapted tail type	ceylon.language.Tuple$TupleIterator	next	()Ljava/lang/Object;
                """;
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var tuple = loader.loadClass(LanguageRuntime.TUPLE);
        var sequence = loader.loadClass(LanguageRuntime.SEQUENCE);
        var sequential = loader.loadClass(LanguageRuntime.SEQUENTIAL);
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var empty = loader.loadClass(LanguageRuntime.EMPTY);
        var emptyValue = loader.loadClass(LanguageRuntime.EMPTY_SINGLETON).getMethod("get_").invoke(null);
        var finished = loader.loadClass(LanguageRuntime.SINGLETON).getMethod("get_").invoke(null);
        var integer = loader.loadClass(LanguageRuntime.INTEGER);
        var character = loader.loadClass(LanguageRuntime.CHARACTER);
        var descriptor = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor");
        var descriptorArray = descriptor.arrayType();
        var klass = descriptor.getMethod("klass", Class.class, descriptorArray);
        var arguments = descriptor.getMethod("arguments");
        var tail = klass.invoke(null, empty, java.lang.reflect.Array.newInstance(descriptor, 0));
        var constructor = tuple.getConstructor(descriptor, descriptor, descriptor, Object.class, sequential);
        var cursor = tuple.getMethod("iterator");
        var next = iterator.getMethod("next");
        var tupleType = tuple.getMethod("$getType$");
        var base = loader.loadClass("ceylon.language.impl.BaseIterator");
        var cursorType = base.getMethod("$getType$");
        var getOwner = descriptor.getMethod("getKlass");
        require(sequential.isAssignableFrom(sequence) && sequence.isAssignableFrom(tuple)
                && Arrays.stream(tuple.getTypeParameters()).map(java.lang.reflect.TypeVariable::getName).toList()
                        .equals(List.of("Element", "First", "Rest"))
                && tuple.getMethod("getRest").getGenericReturnType().equals(tuple.getTypeParameters()[2])
                && tuple.getMethod("getFirst").getGenericReturnType().equals(tuple.getTypeParameters()[1]), "Tuple JVM ABI");
        for (var value : List.of(integer.getMethod("instance", long.class).invoke(null, 42L),
                character.getMethod("instance", int.class).invoke(null, 0x1f642))) {
            var element = klass.invoke(null, value.getClass(), java.lang.reflect.Array.newInstance(descriptor, 0));
            var item = constructor.newInstance(element, element, tail, value, emptyValue);
            var actualType = tupleType.invoke(item);
            var one = cursor.invoke(item);
            var two = cursor.invoke(item);
            require(getOwner.invoke(actualType) == tuple && arguments.invoke(actualType).equals(List.of(element, element, tail))
                    && getOwner.invoke(cursorType.invoke(one)) == base && arguments.invoke(cursorType.invoke(one)).equals(List.of(element))
                    && one != two && next.invoke(one) == value && next.invoke(two) == value
                    && next.invoke(one) == finished && next.invoke(one) == finished
                    && next.invoke(two) == finished && next.invoke(two) == finished
                    && sequence.getMethod("getFirst").invoke(item) == value
                    && sequence.getMethod("getSize").invoke(item).equals(1L)
                    && sequence.getMethod("getRest").invoke(item) == emptyValue
                    && sequence.getMethod("get", long.class).invoke(item, 0L) == value
                    && sequence.getMethod("get", long.class).invoke(item, 1L) == null, "Tuple runtime linkage");
        }
    }

    private static void require(boolean condition, String location) {
        if (!condition) throw new IllegalStateException("Unexpected one-element Tuple runtime binding: " + location);
    }
}
