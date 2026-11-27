package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.SelectedArrayRuntimeProduct.bind;
import static org.eclipse.ceylon.fenix.jvm.SelectedArrayRuntimeProduct.unit;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSelectedSequence;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStreamUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;

/** Checked nonempty sequence and traversal owners in the selected mixed library. */
final class SelectedSequenceRuntimeProduct {
    static final String BINDINGS = "array-sequence-bindings.tsv";
    static final String ITERABLE_SEQUENCE_BINDINGS = "iterable-sequence-bindings.tsv";
    static final String ITERABLE_COLLECT_BINDINGS = "iterable-collect-bindings.tsv";
    static final String COLLECT_DEFAULT = "$collect$default";
    static final String SLICE_BINDINGS = "array-sequence-slice-bindings.tsv";
    static final String SLICE_INTERFACE = "org.eclipse.ceylon.fenix.runtime.ArraySequenceSlices";
    static final String ARRAY_SEQUENCE = "ceylon.language.ArraySequence";
    private static final String SEQUENCE = LanguageRuntime.SEQUENCE;
    private static final String SUBSEQUENCE = SEQUENCE + "$Subsequence";
    private static final String ARRAY_SEQUENCE_SOURCE = "language/src/ceylon/language/ArraySequence.ceylon";
    private static final String SEQUENCE_SOURCE = "language/src/ceylon/language/Sequence.ceylon";
    static final List<String> SOURCES = List.of(ARRAY_SEQUENCE_SOURCE, SEQUENCE_SOURCE, IterableMapRuntimeProduct.UPSTREAM);
    private static final String ELEMENT = "()Ljava/lang/Object;";
    private static final String TAIL = "()Lceylon/language/Sequential;";
    private static final String SLICE = "(J)Lceylon/language/Iterable;";
    private static final String INTEGER = "Lceylon/language/Integer;";
    private static final String ARRAY = "Lceylon/language/Array;";
    private static final String ITERATOR = "()Lceylon/language/Iterator;";
    private static final String INDEXED = "(J)Ljava/lang/Object;";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String SUBSEQUENCE_INIT = "(Lceylon/language/Sequence;JJ)V";
    private static final String SEQUENCE_DEFAULT = "$sequence$default";
    private static final String SEQUENCE_DEFAULT_DESCRIPTOR = "(" + DESCRIPTOR + "Lceylon/language/Iterable;)Lceylon/language/Sequential;";
    private static final String SEQUENCE_DEFAULT_ATTRIBUTION =
            "Static JVM default-body binding for Iterable<Integer?,Null>; the caller selects the inherited body";

    private static final String COLLECT_DEFAULT_DESCRIPTOR = "(" + DESCRIPTOR
            + "Lceylon/language/Iterable;Lceylon/language/Callable;)Lceylon/language/Sequential;";
    private static final String COLLECT_DEFAULT_ATTRIBUTION =
            "Static JVM default-body binding for inherited collect and map, Null absence and Integer? result";

    static final String OMISSIONS = """
            Other ArraySequence and Sequence members	The selected ArraySequence and Subsequence expose construction, size, first, lastIndex, indexed reads, rest and traversal. ArraySequence also supplies the checked measure, spanFrom and spanTo refinements. Selected Sequence span, reversal and sublist views extend nullable Integer traversal and last. Other refinements, general reification and metadata remain open.
            Bounded Iterable.take and skip	The selected Iterable defaults provide the nonpositive branches and the lazy wrappers' iterator paths. Wrapper first and string and other refinements remain open.
            Other Iterable.sequence linkage	The finite checked body materializes the admitted Array element descriptors. BaseIterable exposes virtual sequence dispatch. General Iterable dispatch and broader reification remain open.
            Other sequence slices	Measure and directional slice dispatch require a proved ArraySequence. Span dispatch admits that root and its proved sublist, rest and reversed views. Other receiver families, other slice defaults and general List slicing remain open.
            Other Iterable.collect linkage	The selected caller is a source-library producer with inherited collect and map and Null absence. The selected result descriptor is Integer|Null, carried through map and materialization. Other receivers, refinements and result reification remain open.
            """;

    record Emission(Map<Branch, Binding> branches, String bindings, String iterableBindings, String collectBindings,
                    String sliceBindings, String spanBindings) {}

    private SelectedSequenceRuntimeProduct() {}

    static Emission emit(VerifiedLanguageSourceSet.Result selection, String nativeArray, byte[] nativeBytes, Map<String, String> generated) {
        var arrayUnit = unit(selection, ARRAY_SEQUENCE_SOURCE);
        var sequenceUnit = unit(selection, SEQUENCE_SOURCE);
        var iterableUnit = unit(selection, IterableMapRuntimeProduct.UPSTREAM);
        var arraySequence = (Tree.ClassDefinition) arrayUnit.unit().compilationUnit().getDeclarations().getFirst();
        var sequence = (Tree.InterfaceDefinition) sequenceUnit.unit().compilationUnit().getDeclarations().getFirst();
        var iterable = (Tree.InterfaceDefinition) iterableUnit.unit().compilationUnit().getDeclarations().getFirst();
        var traversal = VerifiedSelectedSequence.verify(arraySequence, sequence, iterable);
        var slicing = VerifiedSelectedSequence.verifySlices(arraySequence, sequence);
        var nativeArrayUnit = unit(selection, SelectedArrayRuntimeProduct.ARRAY_SOURCE);
        var materialization = VerifiedStreamUnit.verifySequence(iterable);
        var collect = VerifiedStreamUnit.verifyCollect(iterable);

        var arraySequenceModel = arraySequence.getDeclarationModel();
        var sequenceModel = sequence.getDeclarationModel();
        var iterableModel = iterable.getDeclarationModel();
        var nestedModel = (org.eclipse.ceylon.model.typechecker.model.Class)
                sequenceModel.getDirectMember("Subsequence", null, false);
        var outputs = new IdentityHashMap<Branch, Binding>();
        bind(outputs, arrayUnit, arraySequenceModel, ARRAY_SEQUENCE, "<type>", "Lceylon/language/ArraySequence;");
        bind(outputs, arrayUnit, arraySequenceModel.getDirectMember("array", null, false),
                ARRAY_SEQUENCE, "array", "Lceylon/language/Array;");
        bind(outputs, arrayUnit, arraySequenceModel.getDirectMember("first", null, false), ARRAY_SEQUENCE, "getFirst", ELEMENT);
        bind(outputs, sequenceUnit, sequenceModel, SEQUENCE, "<type>", "Lceylon/language/Sequence;");
        bind(outputs, sequenceUnit, sequenceModel.getDirectMember("first", null, false), SEQUENCE, "getFirst", ELEMENT);
        bind(outputs, sequenceUnit, sequenceModel.getDirectMember("lastIndex", null, false), SEQUENCE, "getLastIndex", "()J");
        bind(outputs, sequenceUnit, sequenceModel.getDirectMember("rest", null, false), SEQUENCE, "getRest", TAIL);
        bind(outputs, sequenceUnit, nestedModel, SUBSEQUENCE, "<type>", "Lceylon/language/Sequence$Subsequence;");
        for (var bound : List.of("from", "to"))
            bind(outputs, sequenceUnit, nestedModel.getDirectMember(bound, null, false), SUBSEQUENCE, bound, "J");
        bind(outputs, sequenceUnit, nestedModel.getDirectMember("first", null, false), SUBSEQUENCE, "getFirst", ELEMENT);
        bind(outputs, iterableUnit, iterableModel, LanguageRuntime.ITERABLE, "<type>", "Lceylon/language/Iterable;");
        bind(outputs, iterableUnit, iterableModel.getDirectMember("iterator", null, false), LanguageRuntime.ITERABLE, "iterator", ITERATOR);
        bind(outputs, iterableUnit, iterableModel.getDirectMember("map", null, false),
                new Binding(LanguageRuntime.ITERABLE, "map", "(" + DESCRIPTOR + "Lceylon/language/Callable;)Lceylon/language/Iterable;",
                        "Existing support projection in META-INF/ceylon-fenix/" + IterableMapRuntimeProduct.BINDINGS));
        bind(outputs, iterableUnit, iterableModel.getDirectMember("take", null, false), LanguageRuntime.ITERABLE, "take", SLICE);
        bind(outputs, iterableUnit, iterableModel.getDirectMember("skip", null, false), LanguageRuntime.ITERABLE, "skip", SLICE);
        bind(outputs, iterableUnit, materialization.method().getDeclarationModel(),
                new Binding(LanguageRuntime.ITERABLE, SEQUENCE_DEFAULT, SEQUENCE_DEFAULT_DESCRIPTOR, SEQUENCE_DEFAULT_ATTRIBUTION));
        bind(outputs, iterableUnit, collect.method().getDeclarationModel(),
                new Binding(LanguageRuntime.ITERABLE, COLLECT_DEFAULT, COLLECT_DEFAULT_DESCRIPTOR, COLLECT_DEFAULT_ATTRIBUTION));
        bind(outputs, iterableUnit, traversal.take().iterator().getDeclarationModel(),
                "ceylon.language.Taken", "iterator", ITERATOR);
        bind(outputs, iterableUnit, traversal.skip().iterator().getDeclarationModel(),
                "ceylon.language.Skipped", "iterator", ITERATOR);
        bind(outputs, iterableUnit, traversal.take().cursor().index().getDeclarationModel(),
                "ceylon.language.Taken$Cursor", "index", "J");

        for (var slice : slicing.methods()) {
            var method = slice.refinement().getName();
            boolean measure = method.equals("measure");
            bind(outputs, arrayUnit, slice.refinement(), ARRAY_SEQUENCE, method,
                    measure ? "(JJ)Lceylon/language/Sequential;" : "(J)Lceylon/language/Sequential;");
            bind(outputs, nativeArrayUnit, slice.nativeArray(), FloatArrayRuntimeProduct.OWNER, method,
                    "(" + INTEGER + (measure ? "J" : "") + ")" + ARRAY);
        }
        bind(outputs, nativeArrayUnit, slicing.nativeSpan(), FloatArrayRuntimeProduct.OWNER, "span",
                "(" + INTEGER + INTEGER + ")" + ARRAY);
        generated.put(SLICE_INTERFACE.replace('.', '/') + ".java", SLICE_INTERFACE_JAVA);
        generated.put("ceylon/language/ArraySequence.java", ARRAY_SEQUENCE_JAVA);
        generated.put("ceylon/language/Sequence.java", SEQUENCE_JAVA);
        var spanBindings = SelectedSpanRuntimeProduct.emit(selection, nativeArray, nativeBytes, generated, outputs);
        generated.compute("ceylon/language/Iterable.java", (path, content) ->
                content.replace("    Iterator<Element> iterator();\n",
                        "    Iterator<? extends Element> iterator();\n" + MATERIALIZATION_DEFAULT + SLICE_DEFAULTS)
                        .replace("\n}\n\nfinal class Mapped", COLLECT_DEFAULT_BODY + "\n}\n\nfinal class Mapped")
                        + SLICE_WRAPPERS);
        return new Emission(outputs, """
                source	lines	owner	member	descriptor	selection
                %1$s	1909-1917	ceylon.language.Array	getFirst	%2$s	Native first reads the positive-size reference array once
                %1$s	1997,1999-2009	ceylon.language.Array	sequence	%3$s	Native empty branch or checked ArraySequence over new Array wrapping the copy and original descriptor
                %1$s	1629,1631-1632	ceylon.language.Array	copyArray	%2$s	Arrays.copyOf preserves the Integer[] component and copies each reference
                %4$s	19-25	%5$s	<init>	(%6$sLceylon/language/Array;)V	Checked backing capture and nonempty assertion
                %4$s	27-28	%5$s	getFromFirst	%7$s	Checked delegate to native Array
                %4$s	33	%5$s	getSize	()J	Checked delegate to native Array
                %4$s	35	%5$s	iterator	%8$s	Checked delegate to native Array
                %4$s	37-44	%5$s	getFirst	%2$s	Read native Array.first once and apply the checked null assertion
                %4$s	19-21	%5$s	$getType$	()%6$s	Nominal owner and original element descriptor
                %9$s	52	%10$s	getFirst	%2$s	Published formal refined by the checked owners
                %9$s	68	%10$s	getLastIndex	()J	Virtual size minus one
                %9$s	87-90	%10$s	getRest	%3$s	Canonical Empty or create Subsequence with bounds 1 and lastIndex
                %9$s	332-336	%11$s	<init>	%12$s	Retain the enclosing receiver, its descriptor and inclusive bounds after ordered checks
                %9$s	338-345	%11$s	getFirst	%2$s	Indexed outer read and checked null assertion
                %9$s	357	%11$s	getSize	()J	Inclusive size
                %9$s	359-360	%11$s	getRest	%3$s	Create sibling view on the original outer receiver or return canonical Empty
                %9$s	365-368	%11$s	getFromFirst	%7$s	Guard the relative index before translating it into the outer sequence
                %9$s	370	%11$s	iterator	%8$s	Use existing Iterable dispatch or adapt outer List.iterator, then call take, skip and iterator
                %9$s	332-334	%11$s	$getType$	()%6$s	Nominal view owner and the captured element descriptor
                %13$s	1021-1035	ceylon.language.Iterable	skip	%14$s	Return the receiver for a nonpositive count, otherwise construct the lazy wrapper
                %13$s	1027-1032	ceylon.language.Skipped	iterator	%8$s	Open upstream once, skip with an early Finished check and return that cursor
                %13$s	1053-1071	ceylon.language.Iterable	take	%14$s	Return the canonical empty iterable for a nonpositive count, otherwise construct the lazy wrapper
                %13$s	1059-1066	ceylon.language.Taken	iterator	%8$s	Open upstream once and construct a fresh counted cursor
                %13$s	1062-1065	ceylon.language.Taken$Cursor	next	%2$s	Return canonical Finished at the cutoff without another upstream pull
                """.formatted(nativeArray, ELEMENT, TAIL, ARRAY_SEQUENCE_SOURCE, ARRAY_SEQUENCE, DESCRIPTOR,
                INDEXED, ITERATOR, SEQUENCE_SOURCE, SEQUENCE, SUBSEQUENCE, SUBSEQUENCE_INIT,
                IterableMapRuntimeProduct.UPSTREAM, SLICE),
                """
                source	lines	owner	member	descriptor	selection
                %s	294-304	ceylon.language.Iterable	%s	%s	%s. Construct one native Array with the supplied descriptor, test its empty property and return canonical Empty or pass that Array and descriptor to ArraySequence. Checked Null absence and Empty's Nothing element establish the assertion.
                """.formatted(IterableMapRuntimeProduct.UPSTREAM, SEQUENCE_DEFAULT, SEQUENCE_DEFAULT_DESCRIPTOR,
                        SEQUENCE_DEFAULT_ATTRIBUTION),
                """
                source	lines	owner	member	descriptor	selection
                %s	933-936	ceylon.language.Iterable	%s	%s	%s. Invoke virtual map with the original callable and result descriptor, then invoke the checked sequence binding on the mapped receiver with that same descriptor.
                """.formatted(IterableMapRuntimeProduct.UPSTREAM, COLLECT_DEFAULT, COLLECT_DEFAULT_DESCRIPTOR,
                        COLLECT_DEFAULT_ATTRIBUTION), """
                source	lines	owner	member	descriptor	selection
                %1$s	109-118	ceylon.language.ArraySequence	measure	(JJ)Lceylon/language/Sequential;	Ordered empty guards and fresh ArraySequence over native measure
                %1$s	136-146	ceylon.language.ArraySequence	spanFrom	(J)Lceylon/language/Sequential;	Identity, native suffix copy or canonical Empty
                %1$s	148-158	ceylon.language.ArraySequence	spanTo	(J)Lceylon/language/Sequential;	Identity, native prefix copy or canonical Empty
                %1$s	109-158	%2$s	<type>	Lorg/eclipse/ceylon/fenix/runtime/ArraySequenceSlices;	Virtual slots on a Sequence receiver with a checked ArraySequence proof
                %3$s	847-849	ceylon.language.Array	spanFrom	(%4$s)%5$s	Delegate to span from the supplied bound to size
                %3$s	852-854	ceylon.language.Array	spanTo	(%4$s)%5$s	Delegate to span from zero to the supplied bound
                %3$s	77,857-879,977-987,989-991	ceylon.language.Array	span	(%4$s%4$s)%5$s	Inclusive clipping and ordered or reversed reference copy
                %3$s	77,994-1010,1044-1045,1047-1049	ceylon.language.Array	measure	(%4$sJ)%5$s	Length clipping and reference copy
                """.formatted(ARRAY_SEQUENCE_SOURCE, SLICE_INTERFACE, nativeArray, INTEGER, ARRAY), spanBindings);
    }

    private static final String SLICE_INTERFACE_JAVA = """
            package org.eclipse.ceylon.fenix.runtime;

            import ceylon.language.Sequential;

            public interface ArraySequenceSlices {
                Sequential<?> measure(long from, long length);
                Sequential<?> spanFrom(long from);
                Sequential<?> spanTo(long to);
            }
            """;

    private static final String ARRAY_SEQUENCE_JAVA = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
            import org.eclipse.ceylon.fenix.runtime.ArraySequenceSlices;

            public final class ArraySequence<Element> implements Sequence<Element>, Iterable<Element, Null>, ArraySequenceSlices {
                private final Array<Element> array;
                private final TypeDescriptor elementType;

                public ArraySequence(TypeDescriptor elementType, Array<Element> array) {
                    this.array = array;
                    this.elementType = elementType;
                    if (array.getEmpty())
                        throw new AssertionError("Assertion failed" + System.lineSeparator() + "\\tviolated !array.empty");
                }

                @Override public long getSize() { return array.getSize(); }
                @Override public Element getFromFirst(long index) { return array.getFromFirst(index); }
                @Override public Iterator<Element> iterator() { return array.iterator(); }
                @Override public Element getFirst() {
                    var first = array.getFirst();
                    if (first == null && !elementType.containsNull()) throw List$impl.missingElement(elementType);
                    return first;
                }

                @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(ArraySequence.class, elementType); }

                @Override public Sequential<?> measure(long from, long length) {
                    if (from > getLastIndex() || length <= 0 || from + length <= 0) return empty_.get_();
                    return new ArraySequence<>(elementType, array.measure(Integer.instance(from), length));
                }

                @Override public Sequential<?> spanFrom(long from) {
                    if (from <= 0) return this;
                    if (from < getSize()) return new ArraySequence<>(elementType, array.spanFrom(Integer.instance(from)));
                    return empty_.get_();
                }

                @Override public Sequential<?> spanTo(long to) {
                    if (to >= getLastIndex()) return this;
                    if (to >= 0) return new ArraySequence<>(elementType, array.spanTo(Integer.instance(to)));
                    return empty_.get_();
                }
            }
            """;

    private static final String SEQUENCE_JAVA = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            public interface Sequence<Element> extends Sequential<Element>, ReifiedType {
                Element getFirst();

                default long getLastIndex() { return getSize() - 1; }

                @Override default Sequential<Element> getRest() {
                    return getSize() > 1 ? new Subsequence<>(this, 1, getLastIndex()) : emptyTail();
                }

                @SuppressWarnings("unchecked")
                private static <E> Sequential<E> emptyTail() {
                    // Empty supplies the same Ceylon Nothing view for every element type.
                    return (Sequential<E>) (Sequential<?>) empty_.get_();
                }

                final class Subsequence<E> implements Sequence<E>, Iterable<E, Null> {
                    private final Sequence<E> outer;
                    private final TypeDescriptor elementType;
                    private final long from;
                    private final long to;

                    Subsequence(Sequence<E> outer, long from, long to) {
                        if (from < 0 || to < 0 || from > to) List$impl.invalidBounds(from, to);
                        this.outer = outer;
                        this.elementType = outer.$getType$().arguments().getFirst();
                        this.from = from;
                        this.to = to;
                    }

                    @Override public E getFirst() {
                        var first = outer.get(from);
                        if (first == null && !elementType.containsNull()) throw List$impl.missingElement(elementType);
                        return first;
                    }

                    @Override public long getSize() { return to - from + 1; }

                    @Override public Sequential<E> getRest() {
                        return getSize() == 1 ? emptyTail() : new Subsequence<>(outer, from + 1, to);
                    }

                    @Override public E getFromFirst(long index) {
                        return 0 <= index && index <= to - from ? outer.getFromFirst(index + from) : null;
                    }

                    @Override @SuppressWarnings("unchecked")
                    public Iterator<E> iterator() {
                        // List retains its invariant ABI. The cursor only produces values from this Sequence<E>.
                        return (Iterator<E>) iterableOuter().take(to + 1).skip(from).iterator();
                    }

                    @SuppressWarnings("unchecked")
                    private Iterable<E, ?> iterableOuter() {
                        // List and Iterable retain their independently linked JVM parent contracts.
                        if (outer instanceof Iterable<?, ?> iterable) return (Iterable<E, ?>) iterable;
                        return outer::iterator;
                    }

                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Subsequence.class, elementType); }
                }
            }
            """;

    private static final String MATERIALIZATION_DEFAULT = """

                @SuppressWarnings("unchecked")
                static <E> Sequential<E> $sequence$default(TypeDescriptor elementType, Iterable<? extends E, ? extends Null> receiver) {
                    var array = new Array<E>(elementType, receiver);
                    if (array.getEmpty()) {
                        // Empty has Element=Nothing and Absent=Null in the checked source.
                        return (Sequential<E>) (Sequential<?>) empty_.get_();
                    } else {
                        return new ArraySequence<E>(elementType, array);
                    }
                }
            """;

    private static final String COLLECT_DEFAULT_BODY = """

                // Checked callers select the inherited collect body and map's Mapped result.
                static <E> Sequential<Integer> $collect$default(TypeDescriptor resultType, Iterable<E, Null> receiver,
                        Callable<? extends Integer> collecting) {
                    var mapped = receiver.<Integer>map(resultType, collecting);
                    return $sequence$default(resultType, mapped);
                }
            """;

    private static final String SLICE_DEFAULTS = """

                @SuppressWarnings("unchecked")
                default Iterable<Element, ?> take(long taking) {
                    if (taking <= 0) return (Iterable<Element, ?>) (Iterable<?, ?>) empty_.get_();
                    return new Taken<>(this, taking);
                }

                default Iterable<Element, ?> skip(long skipping) {
                    return skipping <= 0 ? this : new Skipped<>(this, skipping);
                }
            """;

    private static final String SLICE_WRAPPERS = """

            final class Taken<E> implements Iterable<E, Null> {
                private final Iterable<E, ?> outer;
                private final long taking;

                Taken(Iterable<E, ?> outer, long taking) {
                    this.outer = outer;
                    this.taking = taking;
                }

                @Override public Iterator<E> iterator() { return new Cursor<>(outer.iterator(), taking); }

                private static final class Cursor<E> implements Iterator<E> {
                    private final Iterator<? extends E> upstream;
                    private final long taking;
                    private long index;

                    Cursor(Iterator<? extends E> upstream, long taking) {
                        this.upstream = upstream;
                        this.taking = taking;
                    }

                    @Override public java.lang.Object next() {
                        return ++index > taking ? finished_.get_() : upstream.next();
                    }
                }
            }

            final class Skipped<E> implements Iterable<E, Null> {
                private final Iterable<E, ?> outer;
                private final long skipping;

                Skipped(Iterable<E, ?> outer, long skipping) {
                    this.outer = outer;
                    this.skipping = skipping;
                }

                @Override public Iterator<? extends E> iterator() {
                    var iter = outer.iterator();
                    long index = 0;
                    while (index++ < skipping && !(iter.next() instanceof Finished)) {}
                    return iter;
                }
            }
            """;

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var array = loader.loadClass(FloatArrayRuntimeProduct.OWNER);
        var sequence = loader.loadClass(SEQUENCE);
        var sequential = loader.loadClass(LanguageRuntime.SEQUENTIAL);
        var list = loader.loadClass(LanguageRuntime.LIST);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var root = loader.loadClass(ARRAY_SEQUENCE);
        var slice = loader.loadClass(SLICE_INTERFACE);
        var view = loader.loadClass(SUBSEQUENCE);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        var lookup = MethodHandles.publicLookup();
        lookup.findVirtual(array, "getFirst", MethodType.methodType(Object.class));
        lookup.findVirtual(array, "sequence", MethodType.methodType(sequential));
        lookup.findVirtual(sequence, "getLastIndex", MethodType.methodType(long.class));
        lookup.findVirtual(sequence, "getRest", MethodType.methodType(sequential));
        lookup.findVirtual(sequence, "getRest", MethodType.methodType(list));
        lookup.findVirtual(iterable, "take", MethodType.methodType(iterable, long.class));
        lookup.findVirtual(iterable, "skip", MethodType.methodType(iterable, long.class));
        lookup.findStatic(iterable, SEQUENCE_DEFAULT, MethodType.methodType(sequential, descriptor, iterable));
        lookup.findStatic(iterable, COLLECT_DEFAULT,
                MethodType.methodType(sequential, descriptor, iterable, loader.loadClass(LanguageRuntime.CALLABLE)));
        lookup.findConstructor(root, MethodType.methodType(void.class, descriptor, array));
        if (!slice.isAssignableFrom(root))
            throw new IllegalStateException("Missing selected ArraySequence slice slots");
        for (var owner : List.of(root, slice)) {
            lookup.findVirtual(owner, "measure", MethodType.methodType(sequential, long.class, long.class));
            for (var slot : List.of("spanFrom", "spanTo"))
                lookup.findVirtual(owner, slot, MethodType.methodType(sequential, long.class));
        }
        for (var owner : List.of(root, view)) {
            if (!sequence.isAssignableFrom(owner) || !iterable.isAssignableFrom(owner))
                throw new IllegalStateException("Missing checked sequence parents: " + owner.getName());
            lookup.findVirtual(owner, "$getType$", MethodType.methodType(descriptor));
            lookup.findVirtual(owner, "getSize", MethodType.methodType(long.class));
            lookup.findVirtual(owner, "getFirst", MethodType.methodType(Object.class));
            lookup.findVirtual(owner, "getFromFirst", MethodType.methodType(Object.class, long.class));
            lookup.findVirtual(owner, "iterator", MethodType.methodType(iterator));
        }
        view.getDeclaredConstructor(sequence, long.class, long.class);
    }
}
