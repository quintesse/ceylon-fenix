package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Adds the checked public slice slots to the existing registered owners. */
final class VariadicSequenceSlices {
    private static final String ROOT = "language/src/ceylon/language/";

    private static final String BOXED = "Lceylon/language/Integer;";
    private static final String RESULT = "Lceylon/language/Sequential;";
    private static final String NONEMPTY = "Lceylon/language/Sequence;";

    private VariadicSequenceSlices() {}

    static void generate(CheckedRuntimeAllocation allocation, Map<String, String> sources) throws IOException {
        var graph = allocation.graph();
        var unit = graph.unit(ROOT + "Sequential.ceylon").unit().compilationUnit().getUnit();
        var sequential = unit.getSequentialDeclaration();
        var ranged = (TypeDeclaration) unit.getLanguageModuleDeclaration("Ranged");
        var applied = sequential.getType().getSupertype(ranged);
        var element = sequential.getTypeParameters().getFirst().getType();
        if (applied == null || !applied.isExactly(ranged.appliedType(null,
                java.util.List.of(unit.getIntegerType(), element, sequential.getType()))))
            throw new IOException("Unexpected checked Sequential Ranged application");
        for (var type : java.util.List.of(ranged, unit.getSequenceDeclaration(), unit.getEmptyDeclaration(),
                unit.getTupleDeclaration(), unit.getLanguageModuleDeclaration("Singleton"))) {
            for (var name : java.util.List.of("span", "spanFrom")) {
                if (!(type.getDirectMember(name, null, false) instanceof Function function)
                        || !function.isShared())
                    throw new IOException("Missing checked slice declaration " + type.getName() + "." + name);
            }
        }
        insert(sources, "Sequential", SEQUENTIAL);
        sources.compute("ceylon/language/Sequence.java", (path, body) -> sequence(body));
        insert(sources, "Singleton", SINGLETON);
        sources.compute("ceylon/language/ArraySequence.java", (path, body) -> append(body
                .replace("public Sequential<?> spanFrom(long from)", "public Sequential<? extends Element> spanFrom(long from)")
                .replace("array.spanFrom(Integer.instance(from)));\n        return empty_.get_();",
                        "array.spanFrom(Integer.instance(from)));\n        return Sequence.$emptySlice$();"),
                "    @Override public boolean getEmpty() { return false; }\n"));
        sources.compute("ceylon/language/Array.java", (path, body) -> append(body
                .replace("private static java.lang.Class<?> arrayElementClass(TypeDescriptor element)",
                        "private static java.lang.Class<?> $arrayElementClassOrNull$(TypeDescriptor element)")
                .replace("        if (owner == null)\n"
                                + "            throw new IllegalArgumentException(\"Array requires Integer|Null or one of Integer, Float, Character, Boolean, Byte\");\n",
                        ""), ARRAY));
        sources.compute("org/eclipse/ceylon/fenix/runtime/SequenceSpans.java", (path, body) ->
                append(body, "    @Override default boolean getEmpty() { return Sequence.super.getEmpty(); }\n"));
        insert(sources, "Empty", EMPTY);
    }

    private static String sequence(String original) {
        var body = original.replace("return spanOuter().sublist(", "return outer.sublist(")
                .replace("return spanOuter().span(largest(from + this.from, this.from), smallest(to + this.from, this.to));",
                        "return spanResult(outer.span(largest(from + this.from, this.from), smallest(to + this.from, this.to)));")
                .replace("return spanOuter().span(smallest(from + this.from, this.to), largest(to + this.from, this.from));",
                        "return spanResult(outer.span(smallest(from + this.from, this.to), largest(to + this.from, this.from)));");
        int marker = body.indexOf("        private SequenceSpans<E> spanOuter()");
        int next = body.indexOf("        @Override public long getSize()", marker);
        if (marker < 0 || next < 0) throw new IllegalStateException("Missing established Subsequence slice boundary");
        body = body.substring(0, marker) + body.substring(next);
        int start = body.indexOf("        if (from <= to) {", body.indexOf("static <E> Sequential<E> $span$default("));
        int end = body.indexOf("    @SuppressWarnings", start);
        if (start < 0 || end < 0) throw new IllegalStateException("Missing established Sequence span default");
        body = body.substring(0, start) + """
                        return spanResult($publicSpan$default(receiver, from, to));
                    }

                """ + body.substring(end);
        return append(body, SEQUENCE);
    }

    static void bindSequence(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
                             TypeDeclaration sequence) {
        var reverse = sequence.getDirectMember("Reverse", null, false);
        var root = (Tree.InterfaceDefinition) allocation.graph().root(sequence).syntax();
        var syntax = root.getInterfaceBody().getStatements().stream()
                .filter(Tree.ClassDefinition.class::isInstance).map(Tree.ClassDefinition.class::cast)
                .filter(body -> body.getDeclarationModel() == reverse).findFirst().orElseThrow();
        allocation.useAnchoredOwner(syntax, "ceylon.language.Sequence$PublicReverse", source);
        allocation.useAnchoredOwner(syntax, "ceylon.language.Sequence$PublicReverse$Cursor", source);
        var span = syntax(allocation, sequence, "span");
        var slot = new Slot(LanguageRuntime.SEQUENCE, "$publicSpan$default", "(" + NONEMPTY + "JJ)" + RESULT);
        bind(allocation, source, span, slot, "checked-shared-sequence-span");
        IterableTableProduct.derived(allocation, source, span,
                new Slot(LanguageRuntime.SEQUENCE, "span", "(JJ)" + RESULT), "public-sequence-span-forwarder");
        allocation.checkDerivedInvocation(new Slot(LanguageRuntime.SEQUENCE, "span", "(JJ)" + RESULT), slot, Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(slot, new Slot(LanguageRuntime.SEQUENCE, "sublist", "(JJ)" + RESULT), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(slot, new Slot(LanguageRuntime.SEQUENCE, "getReversed", "()" + NONEMPTY), Opcode.INVOKEINTERFACE);
        var suffix = new Slot(LanguageRuntime.SEQUENCE, "spanFrom", "(J)" + RESULT);
        bind(allocation, source, syntax(allocation, sequence, "spanFrom"), suffix, "checked-virtual-sequence-span-from");
        allocation.checkDerivedInvocation(suffix, new Slot(LanguageRuntime.SEQUENCE, "span", "(JJ)" + RESULT), Opcode.INVOKEINTERFACE);
        var reversed = syntax(allocation, sequence, "reversed");
        bind(allocation, source, reversed, new Slot(LanguageRuntime.SEQUENCE, "$reversedPublic$default", "(" + NONEMPTY + ")" + NONEMPTY),
                "checked-reverse-view");
    }

    static void bindInterface(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
                              TypeDeclaration sequential) {
        var ranged = (TypeDeclaration) sequential.getUnit().getLanguageModuleDeclaration("Ranged");
        for (var name : java.util.List.of("span", "spanFrom")) {
            var origin = syntax(allocation, ranged, name);
            var kind = name.equals("span") ? BOXED + BOXED : BOXED;
            var bridge = new Slot(LanguageRuntime.SEQUENTIAL, name, "(" + kind + ")" + RESULT);
            IterableTableProduct.derived(allocation, source, origin, bridge, "checked-public-ranged-bridge");
            var primitive = name.equals("span") ? "JJ" : "J";
            allocation.checkDerivedInvocation(bridge, new Slot(LanguageRuntime.SEQUENTIAL, name, "(" + primitive + ")" + RESULT),
                    Opcode.INVOKEINTERFACE);
        }
    }

    static void bindEmpty(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
                          TypeDeclaration empty) {
        for (var name : java.util.List.of("span", "spanFrom")) {
            var slot = new Slot("ceylon.language.Empty", name, (name.equals("span") ? "(JJ)" : "(J)") + "Lceylon/language/Empty;");
            bind(allocation, source, syntax(allocation, empty, name), slot, "checked-empty-identity-slice");
        }
    }

    static void bindFinalOwners(CheckedRuntimeAllocation allocation, Map<String, String> generated,
                                NativeSourceInventory inventory, byte[] rawTuple) throws IOException {
        var unit = allocation.graph().unit(ROOT + "Singleton.ceylon").unit().compilationUnit().getUnit();
        var singleton = (TypeDeclaration) unit.getLanguageModuleDeclaration("Singleton");
        var source = allocation.adoptSource(singleton);
        allocation.useAnchoredOwner(syntax(allocation, singleton, "iterator"), "ceylon.language.Singleton$Cursor", source);
        for (var name : java.util.List.of("span", "spanFrom")) {
            var slot = new Slot("ceylon.language.Singleton", name, (name.equals("span") ? "(JJ)" : "(J)") + RESULT);
            bind(allocation, source, syntax(allocation, singleton, name), slot, "checked-singleton-slice");
        }
        allocation.define(source, generated.remove(source.path()));

        var tuple = unit.getTupleDeclaration();
        var provider = inventory.requireEntry(EntryTupleMetamodelProduct.TUPLE);
        for (var name : java.util.List.of("span", "spanFrom", "reversed")) {
            boolean reversed = name.equals("reversed");
            var origin = syntax(allocation, reversed ? unit.getSequenceDeclaration() : tuple, name);
            var slot = new Slot(LanguageRuntime.TUPLE, reversed ? "getReversed" : name,
                    reversed ? "()" + NONEMPTY : "(" + (name.equals("span") ? BOXED + BOXED : BOXED) + ")" + RESULT);
            allocation.contribution(origin, slot, "pinned-native-tuple-slice");
            switch (name) {
                case "span" -> allocation.requireNativeSpan(origin, slot, provider, rawTuple, 396, 459);
                case "spanFrom" -> allocation.requireNativeSpan(origin, slot, provider, rawTuple, 478, 489);
                case "reversed" -> allocation.requireNativeForwarder(origin, tuple, slot, provider, rawTuple, 1454, 1457);
            }
        }
        var span = new Slot(LanguageRuntime.TUPLE, "span", "(" + BOXED + BOXED + ")" + RESULT);
        allocation.checkDerivedInvocation(span, new Slot(LanguageRuntime.SEQUENTIAL, "span", span.descriptor()), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(span, new Slot(LanguageRuntime.TUPLE, "getReversed", "()" + NONEMPTY), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(new Slot(LanguageRuntime.TUPLE, "spanFrom", "(" + BOXED + ")" + RESULT), span, Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(new Slot(LanguageRuntime.TUPLE, "getReversed", "()" + NONEMPTY),
                new Slot("ceylon.language.Sequence$impl", "getReversed", "()" + NONEMPTY), Opcode.INVOKEVIRTUAL);
    }

    private static void bind(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
                             org.eclipse.ceylon.compiler.typechecker.tree.Node syntax, Slot slot, String role) {
        allocation.contribution(syntax, slot, role);
        allocation.requireBody(source, syntax, slot);
    }

    private static org.eclipse.ceylon.compiler.typechecker.tree.Node syntax(CheckedRuntimeAllocation allocation,
                                                                           TypeDeclaration owner, String name) {
        var member = owner.getDirectMember(name, null, false);
        return allocation.graph().sites(member).stream().filter(site -> site.declaration() == member)
                .map(site -> site.syntax()).findFirst().orElseThrow();
    }

    private static void insert(Map<String, String> sources, String owner, String members) {
        sources.compute("ceylon/language/" + owner + ".java", (path, source) -> append(source, members));
    }

    private static String append(String source, String members) {
        int end = source.lastIndexOf('}');
        return source.substring(0, end) + members + "}\n";
    }

    static byte[] tuple(byte[] staged, byte[] pinned) {
        var lines = new String(pinned, StandardCharsets.UTF_8).lines().toList();
        var body = String.join("\n", lines.subList(395, 464)) + "\n"
                + String.join("\n", lines.subList(477, 489)) + "\n"
                + String.join("\n", lines.subList(1453, 1457)) + "\n";
        body = body.replace("Util.toInt", "org.eclipse.ceylon.compiler.java.Util.toInt")
                .replace("toInt(fromIndex)", "org.eclipse.ceylon.compiler.java.Util.toInt(fromIndex)")
                .replace("toInt(toIndex)", "org.eclipse.ceylon.compiler.java.Util.toInt(toIndex)")
                .replace("org.eclipse.ceylon.compiler.java.Util.org.eclipse.ceylon.compiler.java.Util.",
                        "org.eclipse.ceylon.compiler.java.Util.")
                .replace("Arrays.copyOfRange", "java.util.Arrays.copyOfRange");
        body = body.replace("@Annotations(", "@org.eclipse.ceylon.compiler.java.metadata.Annotations(")
                .replace("@Annotation(", "@org.eclipse.ceylon.compiler.java.metadata.Annotation(")
                .replace("return rest.span(", "return (Sequential<? extends Element>) rest.span(");
        var source = new String(staged, StandardCharsets.UTF_8)
                .replace("return $getType$().arguments().getFirst();", "return $reifiedElement;")
                .replace("((TypeDescriptor.Class) restType).getSequenceElement()", "sliceTailElement(restType)");
        return append(source, """
                    private static TypeDescriptor sliceTailElement(TypeDescriptor type) {
                        var owner = type.getKlass();
                        if (owner == Empty.class) return TypeDescriptor.nothing();
                        if (owner == Tuple.class || owner == Sequence.class || owner == Sequential.class
                                || Sequence.class.isAssignableFrom(owner) && type.arguments().size() == 1)
                            return type.arguments().getFirst();
                        throw new IllegalArgumentException("Expected a reified checked Tuple tail");
                    }
                    @Override public boolean getEmpty() { return false; }
                """ + body).getBytes(StandardCharsets.UTF_8);
    }

    private static final String SEQUENTIAL = """
                default boolean getEmpty() { return getSize() == 0; }
                default Sequential<? extends Element> span(Integer from, Integer to) {
                    return span(from.longValue(), to.longValue());
                }
                default Sequential<? extends Element> spanFrom(Integer from) { return spanFrom(from.longValue()); }
                default Sequential<? extends Element> span(long from, long to) {
                    if (getEmpty()) return $covariantSpan$(empty_.get_());
                    throw new IllegalArgumentException("Expected a checked Sequence or Empty span receiver");
                }
                default Sequential<?> spanFrom(long from) {
                    if (from < getSize()) return span(from, getSize() - 1);
                    return empty_.get_();
                }
                """.replace("return spanFrom(from.longValue());",
                        "return $covariantSpan$(spanFrom(from.longValue()));") + """
                @SuppressWarnings("unchecked")
                private Sequential<? extends Element> $covariantSpan$(Sequential<?> value) {
                    // The existing primitive bridge has a wildcard result, but Ranged preserves this Element.
                    return (Sequential<? extends Element>) value;
                }
                """;

    private static final String ARRAY = """
                private static java.lang.Class<?> arrayElementClass(TypeDescriptor element) {
                    var owner = $arrayElementClassOrNull$(element);
                    if (owner == null)
                        throw new IllegalArgumentException("Array requires Integer|Null or one of Integer, Float, Character, Boolean, Byte");
                    return owner;
                }

                static <E> Sequential<E> $sequenceSliceCopy$(TypeDescriptor element, Iterable<? extends E, ?> items) {
                    if (MATERIALIZED.containsKey(element))
                        return new ArraySequence<>(element, new Array<>(element, items));
                    return $objectSequenceSnapshot$(element, items);
                }

                static <E> Sequential<E> $objectSequenceSnapshot$(TypeDescriptor element, Iterable<? extends E, ?> items) {
                    var values = new ArrayList<java.lang.Object>();
                    var cursor = items.iterator();
                    for (java.lang.Object value; (value = cursor.next()) != finished_.get_();)
                        values.add(value);
                    if (values.isEmpty()) return Sequence.$emptySlice$();
                    var component = $arrayElementClassOrNull$(element);
                    var storage = (java.lang.Object[]) java.lang.reflect.Array.newInstance(
                            component == null ? java.lang.Object.class : component, values.size());
                    values.toArray(storage);
                    return new ArraySequence<>(element, new Array<>(element, storage, ArrayType.Other));
                }
                """;

    private static final String EMPTY = """
                @Override default boolean getEmpty() { return true; }
                @Override default Empty span(long from, long to) { return this; }
                @Override default Empty spanFrom(long from) { return this; }
                """;

    private static final String SINGLETON = """
                @Override public boolean getEmpty() { return false; }
                @Override public Sequential<? extends Element> span(long from, long to) {
                    return from <= 0 && to >= 0 || from >= 0 && to <= 0 ? this : Sequence.emptyTail();
                }
                @Override public Sequential<? extends Element> spanFrom(long from) {
                    return from > 0 ? Sequence.emptyTail() : this;
                }
                @Override public Singleton<Element> getReversed() { return this; }
                @Override public Element getLast() { return getFirst(); }
                """.replace("Sequence.emptyTail()", "Sequence.$emptySlice$()");

    private static final String SEQUENCE = """
                static <E> Sequential<E> $emptySlice$() { return emptyTail(); }
                static java.lang.Object $firstSliceElement$(Sequential<?> receiver) {
                    return receiver instanceof Sequence<?> present ? present.getFirst() : receiver.getFromFirst(0);
                }
                static java.lang.Object $lastSliceElement$(Sequential<?> receiver) {
                    return receiver instanceof Sequence<?> present ? present.getLast() : receiver.getFromFirst(receiver.getSize() - 1);
                }
                @Override default boolean getEmpty() { return false; }
                default Element getLast() { return getElement(getLastIndex()); }
                @Override default Sequential<? extends Element> spanFrom(long from) {
                    return from < getSize() ? span(from, getSize() - 1) : emptyTail();
                }
                @Override default Sequential<? extends Element> span(long from, long to) {
                    return $publicSpan$default(this, from, to);
                }
                static <E> Sequential<? extends E> $publicSpan$default(Sequence<E> receiver, long from, long to) {
                    if (from <= to) {
                        if (to < 0 || from > receiver.getLastIndex()) return emptyTail();
                        if (from <= 0 && to >= receiver.getLastIndex()) return receiver;
                        return copySlice(receiver, receiver.sublist(from, to));
                    }
                    if (from < 0 || to > receiver.getLastIndex()) return emptyTail();
                    if (to <= 0 && from >= receiver.getLastIndex()) return receiver.getReversed();
                    var values = receiver.sublist(to, from);
                    if (values instanceof Sequence<E> nonempty) return copySlice(receiver, nonempty.getReversed());
                    return emptyTail();
                }
                default Sequential<Element> sublist(long from, long to) {
                    return from <= to && from <= getLastIndex() && to >= 0
                            ? new Subsequence<>(this, largest(0, from), smallest(getLastIndex(), to))
                            : emptyTail();
                }
                default Sequence<? extends Element> getReversed() { return $reversedPublic$default(this); }

                static <E> Sequence<E> $reversedPublic$default(Sequence<E> receiver) {
                    return new PublicReverse<>(receiver);
                }

                private static <E> Sequential<E> copySlice(Sequence<E> receiver, Sequential<? extends E> values) {
                    var type = receiver.$getType$().arguments().getFirst();
                    return Array.$sequenceSliceCopy$(type, () -> values.iterator());
                }

                @SuppressWarnings("unchecked")
                private static <E> Sequential<E> spanResult(Sequential<? extends E> result) {
                    // The preserved predecessor JVM slot uses invariant Java where the actual Ceylon result is covariant.
                    return (Sequential<E>) result;
                }

                final class PublicReverse<E> implements Sequence<E> {
                    private final Sequence<E> outer;
                    PublicReverse(Sequence<E> outer) { this.outer = outer; }
                    public long getSize() { return outer.getSize(); }
                    public E getFirst() { return outer.getLast(); }
                    public E getLast() { return outer.getFirst(); }
                    public E getFromFirst(long index) { return outer.getFromFirst(getSize() - 1 - index); }
                    public Sequence<E> getReversed() { return outer; }
                    public Sequential<? extends E> span(long from, long to) {
                        return outer.span(getSize() - 1 - from, getSize() - 1 - to);
                    }
                    public Iterator<E> iterator() {
                        return new Cursor<>(outer);
                    }
                    private static final class Cursor<E> implements Iterator<E> {
                        private final Sequence<E> outer;
                        private long index;
                        Cursor(Sequence<E> outer) {
                            this.outer = outer;
                            index = outer.getSize() - 1;
                        }
                        public java.lang.Object next() {
                            return index < 0 ? finished_.get_() : outer.getElement(index--);
                        }
                    }
                    public TypeDescriptor $getType$() {
                        return TypeDescriptor.klass(PublicReverse.class, outer.$getType$().arguments().getFirst());
                    }
                }
                """;
}
