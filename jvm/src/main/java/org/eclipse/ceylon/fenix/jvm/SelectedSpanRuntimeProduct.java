package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.FloatArrayRuntimeProduct.select;
import static org.eclipse.ceylon.fenix.jvm.SelectedArrayRuntimeProduct.bind;
import static org.eclipse.ceylon.fenix.jvm.SelectedArrayRuntimeProduct.unit;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSelectedSpans;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;

/** Bounded virtual span dispatch over the selected nullable-Integer sequence owners. */
final class SelectedSpanRuntimeProduct {
    static final String BINDINGS = "sequence-view-span-bindings.tsv";
    static final String OWNER = "org.eclipse.ceylon.fenix.runtime.SequenceSpans";
    static final String REVERSE = "ceylon.language.Sequence$Reverse";

    private static final String ARRAY_SEQUENCE_SOURCE = "language/src/ceylon/language/ArraySequence.ceylon";
    private static final String SEQUENCE_SOURCE = "language/src/ceylon/language/Sequence.ceylon";
    private static final String INTEGER_SOURCE = "language/src/ceylon/language/Integer.ceylon";
    private static final String SEQUENCE = LanguageRuntime.SEQUENCE;
    private static final String VIEW = SEQUENCE + "$Subsequence";
    private static final String CURSOR = REVERSE + "$Cursor";
    private static final String PROTOCOL_DESCRIPTOR = "Lorg/eclipse/ceylon/fenix/runtime/SequenceSpans;";
    private static final String RANGE = "(JJ)Lceylon/language/Sequential;";
    private static final String ELEMENT = "()Ljava/lang/Object;";

    private SelectedSpanRuntimeProduct() {}

    static String emit(VerifiedLanguageSourceSet.Result selection, String nativePath, byte[] nativeArray,
                       Map<String, String> generated, Map<Branch, Binding> branches) {
        var arrayUnit = unit(selection, ARRAY_SEQUENCE_SOURCE);
        var sequenceUnit = unit(selection, SEQUENCE_SOURCE);
        var integerUnit = unit(selection, INTEGER_SOURCE);
        var arraySequence = (Tree.ClassDefinition) arrayUnit.unit().compilationUnit().getDeclarations().getFirst();
        var sequence = (Tree.InterfaceDefinition) sequenceUnit.unit().compilationUnit().getDeclarations().getFirst();
        var integer = (Tree.ClassDefinition) integerUnit.unit().compilationUnit().getDeclarations().getFirst();
        var verified = VerifiedSelectedSpans.verify(arraySequence, sequence, integer);
        bind(branches, unit(selection, SelectedArrayRuntimeProduct.ARRAY_SOURCE), verified.nativeLast(),
                FloatArrayRuntimeProduct.OWNER, "getLast", ELEMENT);
        var ledger = new StringBuilder("source\tline\tsyntax\towner\tmember\tdescriptor\tselection\n");
        add(ledger, nativePath, "1922-1924", "native Java", FloatArrayRuntimeProduct.OWNER, "getLast", ELEMENT,
                "Pinned native last reference read");
        for (var statement : verified.arraySequence()) {
            var declaration = (Tree.Declaration) statement;
            boolean span = declaration.getDeclarationModel().getName().equals("span");
            record(ledger, branches, arrayUnit, declaration, SelectedSequenceRuntimeProduct.ARRAY_SEQUENCE,
                    span ? "span" : "getLast", span ? RANGE : ELEMENT,
                    span ? "Ordered empty guards and native copy" : "One native last read and the checked reified assertion");
        }
        for (var statement : verified.sequence()) {
            var declaration = (Tree.Declaration) statement;
            var name = declaration.getDeclarationModel().getName();
            switch (name) {
                case "span" -> record(ledger, branches, sequenceUnit, declaration, SEQUENCE, "$span$default",
                        "(" + PROTOCOL_DESCRIPTOR + "JJ)Lceylon/language/Sequential;", "Checked default selected by the bounded protocol");
                case "sublist" -> record(ledger, branches, sequenceUnit, declaration, SEQUENCE, "$sublist$default",
                        "(" + PROTOCOL_DESCRIPTOR + "JJ)Lceylon/language/Sequential;", "Checked overlap guards and clamped Subsequence construction");
                case "reversed" -> record(ledger, branches, sequenceUnit, declaration, SEQUENCE, "$reversed$default",
                        "(" + PROTOCOL_DESCRIPTOR + ")" + PROTOCOL_DESCRIPTOR, "Capture the original outer Sequence");
                case "getElement" -> record(ledger, branches, sequenceUnit, declaration, SEQUENCE, "getElement",
                        "(J)Ljava/lang/Object;", "Single checked indexed read and reified null assertion");
                default -> throw new IllegalStateException("Unexpected checked Sequence declaration " + name);
            }
        }
        for (var statement : verified.subsequence()) {
            if (statement instanceof Tree.Declaration declaration) {
                record(ledger, branches, sequenceUnit, declaration, VIEW, "getLast", ELEMENT,
                        "Read the captured outer at the stored upper bound and apply the checked null assertion");
            } else {
                var shortcut = (Tree.SpecifierStatement) statement;
                shortcut(ledger, shortcut, VIEW, shortcut.getDeclaration().getName(), RANGE,
                        "Translate and clamp the bounds before virtual outer dispatch");
            }
        }
        for (var statement : verified.reverse()) {
            if (statement instanceof Tree.ClassDefinition declaration) {
                record(ledger, branches, sequenceUnit, declaration, REVERSE, "<type>",
                        "Lceylon/language/Sequence$Reverse;", "Checked reversed view");
            } else if (statement instanceof Tree.MethodDeclaration declaration) {
                record(ledger, branches, sequenceUnit, declaration, REVERSE, "outerIndex", "(J)J", "Checked wrapping index translation");
            } else if (statement instanceof Tree.AttributeDeclaration declaration) {
                record(ledger, branches, sequenceUnit, declaration, CURSOR, "index", "J", "Fresh descending position");
            } else {
                var specifier = (Tree.SpecifierStatement) statement;
                switch (specifier.getDeclaration().getName()) {
                    case "size" -> shortcut(ledger, specifier, REVERSE, "getSize", "()J", "Virtual outer size");
                    case "first" -> shortcut(ledger, specifier, REVERSE, "getFirst", ELEMENT, "Virtual outer last");
                    case "last" -> shortcut(ledger, specifier, REVERSE, "getLast", ELEMENT, "Virtual outer first");
                    case "reversed" -> shortcut(ledger, specifier, REVERSE, "getReversed", "()" + PROTOCOL_DESCRIPTOR, "Original outer identity");
                    case "getFromFirst" -> shortcut(ledger, specifier, REVERSE, "getFromFirst", "(J)Ljava/lang/Object;", "Virtual translated outer lookup");
                    case "span" -> shortcut(ledger, specifier, REVERSE, "span", RANGE, "Virtual outer span on translated endpoints");
                    case "iterator" -> shortcut(ledger, specifier, REVERSE, "iterator", "()Lceylon/language/Iterator;", "Fresh cursor captures outer");
                    default -> throw new IllegalStateException("Unexpected checked Reverse shortcut");
                }
            }
        }
        shortcut(ledger, verified.next(), CURSOR, "next", ELEMENT, "Checked cutoff and outer getElement with the postdecremented index");
        for (var statement : verified.clamps()) {
            var declaration = (Tree.MethodDeclaration) statement;
            add(ledger, INTEGER_SOURCE, Integer.toString(declaration.getIdentifier().getToken().getLine()),
                    "checked Ceylon clamp", SEQUENCE, declaration.getDeclarationModel().getName(), "(JJ)J",
                    "Shared lowered strict Integer comparison and original operand selection");
        }
        add(ledger, SEQUENCE_SOURCE, "101-122,232-251", "virtual adapter", OWNER, "<type>", PROTOCOL_DESCRIPTOR,
                "Selected virtual span, sublist, reversed and last dispatch");
        emit(nativeArray, generated);
        return ledger.toString();
    }

    private static void record(StringBuilder ledger, Map<Branch, Binding> branches, UnitResult unit, Tree.Declaration declaration,
                               String owner, String name, String descriptor, String explanation) {
        bind(branches, unit, declaration.getDeclarationModel(), new Binding(owner, name, descriptor, explanation));
        add(ledger, unit.unit().sourceName(), Integer.toString(declaration.getIdentifier().getToken().getLine()),
                declaration.getNodeType(), owner, name, descriptor, explanation);
    }

    private static void shortcut(StringBuilder ledger, Tree.SpecifierStatement syntax, String owner, String name,
                                 String descriptor, String reason) {
        add(ledger, SEQUENCE_SOURCE, Integer.toString(syntax.getBaseMemberExpression().getToken().getLine()),
                syntax.getNodeType() + ":" + syntax.getDeclaration().getName(), owner, name, descriptor, reason);
    }

    private static void add(StringBuilder ledger, String... fields) {
        ledger.append(String.join("\t", fields)).append('\n');
    }

    private static void emit(byte[] nativeArray, Map<String, String> generated) {
        generated.put(OWNER.replace('.', '/') + ".java", PROTOCOL);
        generated.compute("ceylon/language/ArraySequence.java", (path, source) -> addMembers(
                source.replace("import org.eclipse.ceylon.fenix.runtime.ArraySequenceSlices;",
                        "import org.eclipse.ceylon.fenix.runtime.ArraySequenceSlices;\n"
                                + "import org.eclipse.ceylon.fenix.runtime.SequenceSpans;")
                        .replace("implements Sequence<Element>, Iterable<Element, Null>, ArraySequenceSlices",
                                "implements SequenceSpans<Element>, ArraySequenceSlices"), ARRAY_SEQUENCE));
        generated.compute("ceylon/language/Sequence.java", (path, source) -> addMembers(
                source.replace("import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;",
                        "import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;\n"
                                + "import org.eclipse.ceylon.fenix.runtime.SequenceSpans;")
                        .replace("implements Sequence<E>, Iterable<E, Null>", "implements SequenceSpans<E>")
                        .replace("        @Override public long getSize() { return to - from + 1; }",
                                SUBSEQUENCE + "        @Override public long getSize() { return to - from + 1; }"), SEQUENCE_MEMBERS));
        var lines = new String(nativeArray, StandardCharsets.UTF_8).lines().toList();
        generated.compute(FloatArrayRuntimeProduct.SOURCE,
                (path, source) -> addMembers(source, select(lines, 1922, 1924)));
    }

    private static String addMembers(String source, String members) {
        if (!source.endsWith("}\n")) throw new IllegalStateException("Missing selected generated owner");
        return source.substring(0, source.length() - 2) + members + "}\n";
    }

    private static final String PROTOCOL = """
            package org.eclipse.ceylon.fenix.runtime;

            import ceylon.language.Iterable;
            import ceylon.language.Null;
            import ceylon.language.Sequence;
            import ceylon.language.Sequential;

            public interface SequenceSpans<Element> extends Sequence<Element>, Iterable<Element, Null> {
                Element getFromFirst(long index);
                Element getLast();

                default Sequential<Element> span(long from, long to) {
                    return Sequence.$span$default(this, from, to);
                }

                default Sequential<Element> sublist(long from, long to) {
                    return Sequence.$sublist$default(this, from, to);
                }

                default SequenceSpans<Element> getReversed() {
                    return Sequence.$reversed$default(this);
                }
            }
            """;

    private static final String ARRAY_SEQUENCE = """

                @Override public Element getLast() {
                    var last = array.getLast();
                    if (last == null && !elementType.containsNull()) throw List$impl.missingElement(elementType);
                    return last;
                }

                @Override public Sequential<Element> span(long from, long to) {
                    if (from <= to) {
                        if (to < 0 || from > getLastIndex()) return emptySpan();
                    } else {
                        if (from < 0 || to > getLastIndex()) return emptySpan();
                    }
                    return new ArraySequence<>(elementType, array.span(Integer.instance(from), Integer.instance(to)));
                }

                @SuppressWarnings("unchecked")
                private Sequential<Element> emptySpan() {
                    return (Sequential<Element>) (Sequential<?>) empty_.get_();
                }
            """;

    private static final String SUBSEQUENCE = """
                    @Override public E getLast() {
                        var last = outer.get(to);
                        if (last == null && !elementType.containsNull()) throw List$impl.missingElement(elementType);
                        return last;
                    }

                    @Override public Sequential<E> sublist(long from, long to) {
                        return spanOuter().sublist(largest(from + this.from, this.from), smallest(to + this.from, this.to));
                    }

                    @Override public Sequential<E> span(long from, long to) {
                        if (from <= to)
                            return spanOuter().span(largest(from + this.from, this.from), smallest(to + this.from, this.to));
                        return spanOuter().span(smallest(from + this.from, this.to), largest(to + this.from, this.from));
                    }

                    private SequenceSpans<E> spanOuter() {
                        // The selected caller proves the root before following its views.
                        return (SequenceSpans<E>) outer;
                    }

            """;

    private static final String SEQUENCE_MEMBERS = """

                static <E> Sequential<E> $span$default(SequenceSpans<E> receiver, long from, long to) {
                    if (from <= to) {
                        if (to < 0 || from > receiver.getLastIndex()) return emptyTail();
                        if (from <= 0 && to >= receiver.getLastIndex()) return receiver;
                        var element = receiver.$getType$().arguments().getFirst();
                        return new ArraySequence<>(element, new Array<>(element, copyInput(receiver.sublist(from, to))));
                    } else {
                        if (from < 0 || to > receiver.getLastIndex()) return emptyTail();
                        if (to <= 0 && from >= receiver.getLastIndex()) return receiver.getReversed();
                        var element = receiver.$getType$().arguments().getFirst();
                        var values = receiver.sublist(to, from);
                        if (!(values instanceof Empty)) values = ((SequenceSpans<E>) values).getReversed();
                        return new ArraySequence<>(element, new Array<>(element, copyInput(values)));
                    }
                }

                @SuppressWarnings("unchecked")
                private static <E> Iterable<E, ?> copyInput(Sequential<E> values) {
                    if (values instanceof Iterable<?, ?> iterable) return (Iterable<E, ?>) iterable;
                    return values::iterator;
                }

                static <E> Sequential<E> $sublist$default(SequenceSpans<E> receiver, long from, long to) {
                    return from <= to && from <= receiver.getLastIndex() && to >= 0
                            ? new Subsequence<>(receiver, largest(0, from), smallest(receiver.getLastIndex(), to))
                            : emptyTail();
                }

                static <E> SequenceSpans<E> $reversed$default(SequenceSpans<E> receiver) {
                    return new Reverse<>(receiver);
                }

                default Element getElement(long index) {
                    var element = getFromFirst(index);
                    if (element == null) {
                        var descriptor = $getType$().arguments().getFirst();
                        if (!descriptor.containsNull()) throw List$impl.missingElement(descriptor);
                    }
                    return element;
                }

                private static long largest(long x, long y) { return x > y ? x : y; }
                private static long smallest(long x, long y) { return x < y ? x : y; }

                final class Reverse<E> implements SequenceSpans<E> {
                    private final SequenceSpans<E> outer;
                    private final TypeDescriptor elementType;

                    private Reverse(SequenceSpans<E> outer) {
                        this.outer = outer;
                        this.elementType = outer.$getType$().arguments().getFirst();
                    }

                    @Override public long getSize() { return outer.getSize(); }
                    @Override public E getFirst() { return outer.getLast(); }
                    @Override public E getLast() { return outer.getFirst(); }
                    @Override public SequenceSpans<E> getReversed() { return outer; }

                    private long outerIndex(long index) { return getSize() - 1 - index; }

                    @Override public E getFromFirst(long index) {
                        return outer.getFromFirst(outerIndex(index));
                    }

                    @Override public Sequential<E> span(long from, long to) {
                        return outer.span(outerIndex(from), outerIndex(to));
                    }

                    @Override public Iterator<E> iterator() { return new Cursor<>(outer, outerIndex(0)); }
                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Reverse.class, elementType); }

                    private static final class Cursor<E> implements Iterator<E> {
                        private final Sequence<E> outer;
                        private long index;

                        private Cursor(Sequence<E> outer, long index) {
                            this.outer = outer;
                            this.index = index;
                        }

                        @Override public java.lang.Object next() {
                            return index < 0 ? finished_.get_() : outer.getElement(index--);
                        }
                    }
                }
            """;

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var protocol = loader.loadClass(OWNER);
        var sequence = loader.loadClass(LanguageRuntime.SEQUENCE);
        var sequential = loader.loadClass(LanguageRuntime.SEQUENTIAL);
        var array = loader.loadClass(FloatArrayRuntimeProduct.OWNER);
        var lookup = MethodHandles.publicLookup();
        lookup.findStatic(sequence, "$span$default", MethodType.methodType(sequential, protocol, long.class, long.class));
        lookup.findVirtual(sequence, "getElement", MethodType.methodType(Object.class, long.class));
        lookup.findVirtual(array, "getLast", MethodType.methodType(Object.class));
        for (var name : List.of(SelectedSequenceRuntimeProduct.ARRAY_SEQUENCE, "ceylon.language.Sequence$Subsequence", REVERSE)) {
            var owner = loader.loadClass(name);
            if (!protocol.isAssignableFrom(owner)) throw new IllegalStateException("Missing selected span owner: " + name);
            lookup.findVirtual(owner, "span", MethodType.methodType(sequential, long.class, long.class));
            lookup.findVirtual(owner, "getReversed", MethodType.methodType(protocol));
            lookup.findVirtual(owner, "getLast", MethodType.methodType(Object.class));
        }
    }
}
