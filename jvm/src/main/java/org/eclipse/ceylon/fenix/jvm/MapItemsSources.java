package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.SourcePositions;
import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** Java lowering for the checked Items recipe and the two parsed native list methods. */
final class MapItemsSources {
    private static final String METAMODEL = "org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel";
    private static final String TYPE = "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor";
    private static final String FIRST_SHA = "03c9e701e2d3527733610c8877b6e93845453403ea9fa376a61994f1afa18751";
    private static final String SECOND_SHA = "224d69ec8033cc24b4b47ef742870ba208b78ad850f7ed040cdb8264400a7e8b";

    private MapItemsSources() {}

    static String sequence(String method) {
        return """
                package ceylon.language;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                @org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)
                public final class sequence_ {
                    private sequence_() {}

                    public static <Element, Absent extends Null> Sequence<? extends Element> %s(
                            TypeDescriptor element, TypeDescriptor absent, Iterable<? extends Element, Absent> elements) {
                        var sequence = elements.sequence();
                        if (sequence instanceof Sequence<? extends Element> nonempty) return nonempty;
                        if (!absent.containsNull()) throw new AssertionError("Assertion failed: violated is Absent null");
                        return null;
                    }
                }
                """.formatted(method);
    }

    static String generic(String metadata) {
        return """
                package ceylon.language.meta.model;
                import ceylon.language.Map;
                import ceylon.language.Sequence;
                import ceylon.language.Sequential;
                import ceylon.language.meta.declaration.TypeParameter;

                @org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)
                %s
                public interface Generic {
                    Map<? extends TypeParameter, ? extends Type<?>> getTypeArguments();
                    Sequential<? extends Type<?>> getTypeArgumentList();
                    Map<? extends TypeParameter, ? extends Sequence<? extends java.lang.Object>> getTypeArgumentWithVariances();
                    Sequential<? extends Sequence<? extends java.lang.Object>> getTypeArgumentWithVarianceList();
                }
                """.formatted(metadata);
    }

    static void extend(Map<String, String> generated) {
        generated.compute("ceylon/language/Iterable.java", (path, previous) -> {
            previous = replace(previous, "Iterable<? extends E, ? extends Null> receiver)",
                    "Iterable<? extends E, ?> receiver)");
            int close = previous.indexOf("\n}\n");
            if (close < 0) throw new IllegalStateException("Missing Iterable body");
            return previous.substring(0, close) + ITERABLE_MEMBERS + previous.substring(close);
        });
        generated.compute("ceylon/language/ArraySequence.java", (path, previous) -> add(replace(previous,
                "ArraySequenceSlices {", "ArraySequenceSlices, Collection<Element> {"), """
                    @Override public ArraySequence<Element> $clone() { return this; }
                    @Override public ArraySequence<Element> sequence() { return this; }
                """));
        generated.compute("ceylon/language/Empty.java", (path, previous) -> add(replace(previous,
                "Iterable<java.lang.Void, Null> permits ", "Collection<java.lang.Void> permits "), """
                    @Override default Empty $clone() { return this; }
                    @Override default Empty sequence() { return this; }
                """));
        generated.compute("ceylon/language/Summary.java", (path, previous) -> add(previous, OBJECT_BRIDGES));
        generated.compute("ceylon/language/Array.java", (path, previous) -> referenceSnapshot(replace(previous,
                "if (element.equals(ceylon.language.meta.declaration.Module.$TypeDescriptor$))",
                """
                if (element.equals(org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.TD_ClosedTypeOfAnything))
                                return ceylon.language.meta.model.Type.class;
                            if (element.equals(org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.TD_ClosedTypeArgument))
                                return Tuple.class;
                            if (element.equals(TypeDescriptor.klass(String.class))
                                    || element.equals(TypeDescriptor.union(TypeDescriptor.klass(String.class), Null.$TypeDescriptor$)))
                                return String.class;
                            if (element.equals(TypeDescriptor.union(TypeDescriptor.klass(Character.class), Null.$TypeDescriptor$)))
                                return Character.class;
                            if (element.equals(TypeDescriptor.klass(Anything.class))
                                    || element.equals(TypeDescriptor.klass(Object.class))
                                    || element.equals(Null.$TypeDescriptor$) || element == TypeDescriptor.nothing())
                                return java.lang.Object.class;
                            if (element.equals(ceylon.language.meta.declaration.Module.$TypeDescriptor$))""")));
    }

    private static String referenceSnapshot(String source) {
        source = replace(source, """
                private Array(@Ignore TypeDescriptor $reifiedElement, java.lang.Object array) {
                        this.$reifiedElement = $reifiedElement;
                        assert(array.getClass().isArray());
                        elementType = elementType($reifiedElement);""", """
                private Array(@Ignore TypeDescriptor $reifiedElement, java.lang.Object array) {
                        this($reifiedElement, array, elementType($reifiedElement));
                    }

                    private Array(TypeDescriptor $reifiedElement, java.lang.Object array, ArrayType storage) {
                        this.$reifiedElement = $reifiedElement;
                        assert(array.getClass().isArray());
                        elementType = storage;""");
        // Slices and snapshots copy the physical storage of the source instance.
        source = source.replace("new Array<Element>($reifiedElement, EMPTY_ARRAY)",
                        "new Array<Element>($reifiedElement, EMPTY_ARRAY, elementType)")
                .replace("new Array<Element>($reifiedElement, newArray)",
                        "new Array<Element>($reifiedElement, newArray, elementType)")
                .replace("                            copyArray()));", "                            copyArray(), elementType));");
        return add(source, """
                    @SuppressWarnings("unchecked")
                    static <E> Sequential<E> $itemsSnapshot$(TypeDescriptor element, Iterable<? extends E, Null> items) {
                        var component = arrayElementClass(element);
                        var values = new ArrayList<java.lang.Object>();
                        var cursor = items.iterator();
                        for (java.lang.Object value; (value = cursor.next()) != finished_.get_();)
                            values.add(value);
                        if (values.isEmpty()) return (Sequential<E>) (Sequential<?>) empty_.get_();
                        var storage = (java.lang.Object[]) java.lang.reflect.Array.newInstance(component, values.size());
                        values.toArray(storage);
                        return new ArraySequence<>(element, new Array<>(element, storage, ArrayType.Other));
                    }
                """);
    }

    private static String add(String source, String members) {
        int close = source.lastIndexOf("\n}");
        if (close < 0) throw new IllegalStateException("Missing generated class body");
        return source.substring(0, close) + "\n" + members + source.substring(close);
    }

    private static String replace(String value, String old, String replacement) {
        if (!value.contains(old) || value.indexOf(old) != value.lastIndexOf(old))
            throw new IllegalStateException("Unexpected generated source around " + old);
        return value.replace(old, replacement);
    }

    static String nativeMethods(ClassTree owner, CompilationUnitTree unit, SourcePositions positions, List<String> source) {
        var first = DeclarationContainersProduct.select(owner, unit, positions, source, "getTypeArgumentList",
                List.of("Generic"), 1981, 1986);
        var second = DeclarationContainersProduct.select(owner, unit, positions, source, "getTypeArgumentWithVarianceList",
                List.of("Generic"), 1995, 2000);
        return first.replace("TypeDescriptor.klass(ceylon.language.meta.model.Type.class, Anything.$TypeDescriptor$)",
                "TD_ClosedTypeOfAnything") + second;
    }

    static void verifyNativeSpans(byte[] raw) throws IOException {
        var lines = new String(raw, StandardCharsets.UTF_8).split("(?<=\\n)", -1);
        if (!digest(lines, 1981, 1986).equals(FIRST_SHA) || !digest(lines, 1995, 2000).equals(SECOND_SHA))
            throw new IOException("Pinned closed type argument list span mismatch");
    }

    private static String digest(String[] lines, int first, int last) {
        return NativeNumbers.digest(String.join("", java.util.Arrays.copyOfRange(lines, first - 1, last))
                .getBytes(StandardCharsets.UTF_8));
    }

    static void recordNative(Path classes, StringBuilder ledger) throws IOException {
        var model = ClassFile.of().parse(classes.resolve(METAMODEL + ".class"));
        for (var entry : List.of("getTypeArgumentList", "getTypeArgumentWithVarianceList")) {
            var member = model.methods().stream().filter(method -> method.methodName().equalsString(entry)
                    && method.methodType().equalsString("(Lceylon/language/meta/model/Generic;)Lceylon/language/Sequential;"))
                    .findFirst().orElseThrow();
            ledger.append("native-span\t").append(METAMODEL).append(".java\t")
                    .append(entry.equals("getTypeArgumentList") ? "1981-1986\t" + FIRST_SHA : "1995-2000\t" + SECOND_SHA)
                    .append('\t').append(entry).append('\t').append(member.methodType().stringValue()).append('\n');
            var calls = member.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).toList();
            String getter = entry.equals("getTypeArgumentList") ? "getTypeArguments" : "getTypeArgumentWithVariances";
            require(calls, Opcode.INVOKEINTERFACE, "ceylon/language/meta/model/Generic", getter, "()Lceylon/language/Map;");
            require(calls, Opcode.INVOKEINTERFACE, "ceylon/language/Map", "getItems", MapItemsRuntimeProduct.GET_ITEMS);
            require(calls, Opcode.INVOKESTATIC, "ceylon/language/sequence_", "sequence",
                    "(L" + TYPE.replace('.', '/') + ";L" + TYPE.replace('.', '/') + ";Lceylon/language/Iterable;)Lceylon/language/Sequence;");
            require(calls, Opcode.INVOKESTATIC, "ceylon/language/empty_", "get_", "()Lceylon/language/Empty;");
            for (var call : calls)
                ledger.append(String.join("\t", "native-invoke", entry, call.opcode().name(), call.owner().asInternalName(),
                        call.name().stringValue(), call.type().stringValue())).append('\n');
        }
    }

    private static void require(List<InvokeInstruction> calls, Opcode opcode, String owner, String name, String descriptor)
            throws IOException {
        if (calls.stream().noneMatch(call -> call.opcode() == opcode && call.owner().asInternalName().equals(owner)
                && call.name().equalsString(name) && call.type().equalsString(descriptor)))
            throw new IOException("Missing original list helper invoke " + owner + "." + name + descriptor);
    }

    static final String OBJECT_BRIDGES = """
                @Override public boolean equals(java.lang.Object other) { return $mapEquals$(other); }
                @Override public int hashCode() { return (int) getHash(); }
            """;

    static final String MAP_MEMBERS = """
                default Collection<? extends Item> getItems() { return new Items<Key, Item>(this); }

                default boolean $mapEquals$(java.lang.Object other) {
                    if (!(other instanceof Map<?, ?> that) || that.getSize() != getSize()) return false;
                    var cursor = iterator();
                    for (java.lang.Object next; (next = cursor.next()) != finished_.get_();) {
                        var entry = (Entry<?, ?>) next;
                        var thisItem = entry.getItem();
                        var thatItem = that.get(entry.getKey());
                        if (thisItem != null && thatItem != null) {
                            if (!thisItem.equals(thatItem)) return false;
                        } else if ((thisItem != null) != (thatItem != null)) {
                            return false;
                        }
                    }
                    return true;
                }

                default long getHash() {
                    long hash = 0;
                    var cursor = iterator();
                    for (java.lang.Object next; (next = cursor.next()) != finished_.get_();)
                        hash += ((Entry<?, ?>) next).getHash();
                    return hash;
                }

                final class Items<Key, Item> implements Collection<Item>, ReifiedType {
                    private final Map<Key, Item> outer;
                    private final TypeDescriptor key;
                    private final TypeDescriptor item;

                    Items(Map<Key, Item> outer) {
                        this.outer = outer;
                        this.key = outer.$mapKey$();
                        this.item = outer.$correspondenceItem$();
                    }

                    @Override public boolean contains(java.lang.Object item) {
                        var selecting = new org.eclipse.ceylon.compiler.java.language.AbstractCallable<Boolean>(
                                TypeDescriptor.klass(Boolean.class), set_.$one(entry()), "Items.contains", (short) -1) {
                            @Override public Boolean $call$(java.lang.Object argument) {
                                var stored = ((Entry<?, ?>) argument).getItem();
                                return Boolean.instance(stored != null && stored.equals(item));
                            }
                        };
                        Iterable<Entry<? extends Key, ? extends Item>, Null> entries = outer;
                        return entries.any(selecting);
                    }

                    @Override public Iterator<? extends Item> iterator() {
                        var projection = new org.eclipse.ceylon.compiler.java.language.AbstractCallable<Item>(
                                item, set_.$one(entry()), "Entry.item", (short) -1) {
                            @Override @SuppressWarnings("unchecked")
                            public Item $call$(java.lang.Object argument) { return (Item) ((Entry<?, ?>) argument).getItem(); }
                        };
                        Iterable<Entry<? extends Key, ? extends Item>, Null> entries = outer;
                        return entries.map(item, projection).iterator();
                    }

                    private TypeDescriptor entry() { return TypeDescriptor.klass(Entry.class, key, item); }
                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Items.class, key, item); }
                    @Override public long getSize() { return ((Collection<?>) outer).getSize(); }
                    @Override public boolean getEmpty() { return ((Collection<?>) outer).getEmpty(); }

                    @Override public Collection<? extends Item> $clone() {
                        return (Collection<? extends Item>) sequence();
                    }

                    @Override public Sequential<? extends Item> sequence() { return Array.$itemsSnapshot$(item, this); }
                    public long getHash() { return frequencies(item).getHash(); }
                    @Override public int hashCode() { return (int) getHash(); }

                    @Override public boolean equals(java.lang.Object other) {
                        return other instanceof Items<?, ?> that
                                && covers(key, that.key) && covers(item, that.item)
                                && frequencies(item).equals(that.frequencies(that.item));
                    }

                    private static boolean covers(TypeDescriptor expected, TypeDescriptor actual) {
                        if (expected.equals(actual) || actual == TypeDescriptor.nothing()
                                || expected.equals(TypeDescriptor.klass(Anything.class))) return true;
                        if (expected.equals(TypeDescriptor.klass(Object.class))) return !actual.containsNull();
                        var actualAlternatives = alternatives(actual);
                        if (actualAlternatives.length != 0)
                            return java.util.Arrays.stream(actualAlternatives).allMatch(member -> covers(expected, member));
                        var expectedAlternatives = alternatives(expected);
                        if (expectedAlternatives.length != 0)
                            return java.util.Arrays.stream(expectedAlternatives).anyMatch(member -> covers(member, actual));
                        return false;
                    }

                    private static TypeDescriptor[] alternatives(TypeDescriptor descriptor) {
                        try {
                            return descriptor.getMembers();
                        } catch (IllegalStateException nominalOrBottom) {
                            return new TypeDescriptor[0];
                        }
                    }
                }
            """;

    private static final String ITERABLE_MEMBERS = """

                default Sequential<? extends Element> sequence() {
                    if (this instanceof org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType reified
                            && reified.$getType$().arguments().size() == 1)
                        return $sequence$default(reified.$getType$().arguments().getFirst(), this);
                    throw new IllegalArgumentException("The selected sequence requires an element descriptor or a receiver override");
                }

                default boolean any(Callable<? extends Boolean> selecting) {
                    var cursor = iterator();
                    for (java.lang.Object element; (element = cursor.next()) != finished_.get_();)
                        if (selecting.$call$(element).booleanValue()) return true;
                    return false;
                }

                default Iterable<? extends Element, ?> getCoalesced() { return new Coalesced<>(this); }

                default Map<Element, Integer> frequencies(TypeDescriptor element) {
                    var definite = element.equals(TypeDescriptor.klass(Anything.class))
                            ? TypeDescriptor.klass(Object.class) : element.withoutNull();
                    var count = TypeDescriptor.klass(Integer.class);
                    var grouping = new org.eclipse.ceylon.compiler.java.language.AbstractCallable<Element>(
                            definite, set_.$one(definite), "identity", (short) -1) {
                        @Override @SuppressWarnings("unchecked")
                        public Element $call$(java.lang.Object argument) { return identity_.identity(definite, (Element) argument); }
                    };
                    var accumulating = new org.eclipse.ceylon.compiler.java.language.AbstractCallable<Integer>(
                            count, set_.$two(TypeDescriptor.union(count, Null.$TypeDescriptor$), definite),
                            "frequencies accumulator", (short) -1) {
                        @Override public Integer $call$(java.lang.Object prior, java.lang.Object ignored) {
                            return Integer.instance((prior == null ? 0L : ((Integer) prior).longValue()) + 1L);
                        }
                    };
                    return getCoalesced().summarize(definite, definite, count, grouping, accumulating);
                }

                final class Coalesced<E> implements Iterable<E, Null> {
                    private final Iterable<E, ?> source;
                    Coalesced(Iterable<E, ?> source) { this.source = source; }
                    @Override public Iterator<E> iterator() {
                        var cursor = source.iterator();
                        return new Iterator<E>() {
                            @Override public java.lang.Object next() {
                                java.lang.Object value;
                                do { value = cursor.next(); } while (value == null);
                                return value;
                            }
                        };
                    }
                }
            """;
}
