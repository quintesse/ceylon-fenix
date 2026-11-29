package org.eclipse.ceylon.fenix.jvm;

/** JVM projections of the checked public Range family. */
final class PublicRangeSources {
    private static final String HEADER = """
            package ceylon.language;

            import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
            import org.eclipse.ceylon.compiler.java.metadata.Ignore;
            import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
            import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
            import org.eclipse.ceylon.fenix.runtime.SequenceSpans;

            @Ceylon(major = 8)
            @TypeParameters(@TypeParameter(value = "Element", satisfies = "ceylon.language::Enumerable<Element>"))
            """;

    static final String RANGE = HEADER + """
            @org.eclipse.ceylon.compiler.java.metadata.Class
            @org.eclipse.ceylon.compiler.java.metadata.CaseTypes({"ceylon.language::Span<Element>", "ceylon.language::Measure<Element>"})
            @org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes("ceylon.language::Sequence<Element>")
            public abstract sealed class Range<Element extends Enumerable<Element>> implements SequenceSpans<Element>
                    permits Span, Measure {
                private final TypeDescriptor element;

                protected Range(@Ignore TypeDescriptor element) {
                    this.element = java.util.Objects.requireNonNull(element);
                }

                final TypeDescriptor elementType() { return element; }

                @Ignore
                public static boolean $isRangeOf$(java.lang.Object value, TypeDescriptor element) {
                    return value instanceof Range<?> range && range.elementType().equals(element);
                }

                @Override public final TypeDescriptor $getType$() {
                    return TypeDescriptor.klass(getClass(), element);
                }

                @Override public final TypeDescriptor $iterableAbsentType$() { return TypeDescriptor.nothing(); }
                @Override public final boolean getEmpty() { return false; }
                @Override public final Range<Element> sequence() { return this; }
                @Override public final Range<Element> getCoalesced() { return this; }
                @Override public final Range<Element> getDistinct() { return this; }

                public abstract boolean containsElement(Element element);
                public abstract boolean includesRange(Range<Element> range);
                public abstract Range<Element> shifted(long shift);
                public abstract boolean getIncreasing();
                public abstract boolean getDecreasing();
                @Override public abstract Sequential<Element> span(long from, long to);
                public abstract Sequential<Element> measure(long from, long length);
                public abstract Sequential<Element> spanFrom(long from);
                public abstract Sequential<Element> spanTo(long to);

                @Override @SuppressWarnings("unchecked")
                public final boolean contains(java.lang.Object candidate) {
                    return element.getKlass().isInstance(candidate)
                            && (element.arguments().isEmpty()
                                || candidate instanceof ReifiedType reified && element.equals(reified.$getType$()))
                            && containsElement((Element) candidate);
                }

                public final long getHash() { return List$impl.listHash(this); }
                @Override public final int hashCode() { return (int) getHash(); }
                @Override public boolean equals(java.lang.Object other) { return List$impl.listEquals(this, other); }

                public abstract java.lang.String getString();
                @Override public final java.lang.String toString() { return getString(); }

                @SuppressWarnings("unchecked")
                static <E> Sequential<E> emptyRange() { return (Sequential<E>) (Sequential<?>) empty_.get_(); }
            }
            """;

    static final String MEASURE = HEADER + """
            @org.eclipse.ceylon.compiler.java.metadata.Class(extendsType = "ceylon.language::Range<Element>")
            public final class Measure<Element extends Enumerable<Element>> extends Range<Element> {
                private final Element first;
                private final long size;

                public Measure(@Ignore TypeDescriptor element, Element first, long size) {
                    super(element);
                    this.first = first;
                    this.size = size;
                    if (size <= 0) throw new AssertionError("must be nonempty\\n\\tviolated size > 0");
                }

                @Override public Element getFirst() { return first; }
                @Override public long getSize() { return size; }
                @Override public java.lang.String getString() { return first.toString() + ":" + Integer.toString(size); }
                @Override public Element getLast() { return first.neighbour(size - 1); }
                @Override public boolean longerThan(long length) { return size > length; }
                @Override public boolean shorterThan(long length) { return size < length; }
                @Override public long getLastIndex() { return size - 1; }
                @Override public Sequential<Element> getRest() {
                    return size > 1 ? new Measure<>(elementType(), first.getSuccessor(), size - 1) : emptyRange();
                }
                @Override public Element getFromFirst(long index) {
                    return index >= 0 && index < size ? first.neighbour(index) : null;
                }
                @Override public boolean getIncreasing() { return true; }
                @Override public boolean getDecreasing() { return false; }

                @Override public Iterator<Element> iterator() { return new Cursor(); }

                private final class Cursor implements Iterator<Element>, ReifiedType {
                    private long count;
                    private Element current = first;

                    @Override public java.lang.Object next() {
                        if (count >= size) return finished_.get_();
                        if (count++ == 0) return current;
                        return current = current.getSuccessor();
                    }

                    @Override public java.lang.String toString() { return "(" + Measure.this + ").iterator()"; }
                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Iterator.class, elementType()); }
                }

                @Override public Range<Element> shifted(long shift) {
                    return shift == 0 ? this : new Measure<>(elementType(), first.neighbour(shift), size);
                }
                @Override public boolean containsElement(Element candidate) {
                    long offset = candidate.offset(first);
                    return offset >= 0 && offset < size;
                }
                @Override public boolean includesRange(Range<Element> range) {
                    if (range instanceof Span<?> && range.getDecreasing()) return false;
                    long offset = range.getFirst().offset(first);
                    return offset >= 0 && offset <= size - range.getSize();
                }
                @Override public boolean equals(java.lang.Object other) {
                    if (other instanceof Measure<?> that) return that.size == size && that.first.equals(first);
                    if (other instanceof Span<?> that)
                        return that.getIncreasing() && that.getFirst().equals(first) && that.getSize() == size;
                    return super.equals(other);
                }

                public Sequential<Element> measure(long from, long length) {
                    if (length <= 0) return emptyRange();
                    long len = from + length < size ? length : size - from;
                    return new Measure<>(elementType(), first.neighbour(from), len);
                }

                @Override public Sequential<Element> span(long from, long to) {
                    if (from <= to) {
                        if (to < 0 || from >= size) return emptyRange();
                        long len = to < size ? to - from + 1 : size - from;
                        return new Measure<>(elementType(), first.neighbour(from), len);
                    }
                    if (from < 0 || to >= size) return emptyRange();
                    long len = from < size ? from - to + 1 : size - to;
                    return new Measure<>(elementType(), first.neighbour(to), len).getReversed();
                }

                public Sequential<Element> spanFrom(long from) {
                    if (from <= 0) return this;
                    if (from < size) return new Measure<>(elementType(), first.neighbour(from), size - from);
                    return emptyRange();
                }

                public Sequential<Element> spanTo(long to) {
                    if (to < 0) return emptyRange();
                    if (to < size - 1) return new Measure<>(elementType(), first, to);
                    return this;
                }
            }
            """;

    private static final String SPAN = HEADER + """
            @org.eclipse.ceylon.compiler.java.metadata.Class(extendsType = "ceylon.language::Range<Element>")
            public final class Span<Element extends Enumerable<Element>> extends Range<Element> {
                private final Element first;
                private final Element last;
                private final boolean increasing;
                private final boolean recursive;

                public Span(@Ignore TypeDescriptor element, Element first, Element last) {
                    super(element);
                    this.first = first;
                    this.last = last;
                    this.increasing = last.offsetSign(first) >= 0;
                    this.recursive = first.offsetSign(first.getSuccessor()) > 0
                            && last.getPredecessor().offsetSign(last) > 0;
                }

                @Override public Element getFirst() { return first; }
                @Override public Element getLast() { return last; }
                @Override public java.lang.String getString() { return first.toString() + ".." + last; }
                @Override public boolean getIncreasing() { return increasing; }
                @Override public boolean getDecreasing() { return !increasing; }

                private Element next(Element value) {
                    return increasing ? value.getSuccessor() : value.getPredecessor();
                }
                private Element fromFirst(long offset) {
                    return increasing ? first.neighbour(offset) : first.neighbour(-offset);
                }
                private boolean afterLast(Element value) {
                    return increasing ? value.offsetSign(last) > 0 : value.offsetSign(last) < 0;
                }
                private boolean beforeLast(Element value) {
                    return increasing ? value.offsetSign(last) < 0 : value.offsetSign(last) > 0;
                }
                private boolean beforeFirst(Element value) {
                    return increasing ? value.offsetSign(first) < 0 : value.offsetSign(first) > 0;
                }
                private boolean afterFirst(Element value) {
                    return increasing ? value.offsetSign(first) > 0 : value.offsetSign(first) < 0;
                }

                @Override public long getSize() {
                    long lastIndex = Integer.getMagnitude(last.offset(first));
                    if (lastIndex < java.lang.Long.MAX_VALUE) return lastIndex + 1;
                    throw new OverflowException("size of range");
                }
                @Override public boolean longerThan(long length) {
                    if (length < 1) return true;
                    return recursive ? getSize() > length : beforeLast(fromFirst(length - 1));
                }
                @Override public boolean shorterThan(long length) {
                    if (length < 1) return CHECKED_SHORT_LENGTH;
                    return recursive ? getSize() < length : afterLast(fromFirst(length - 1));
                }
                @Override public long getLastIndex() { return getSize() - 1; }
                @Override public Sequential<Element> getRest() {
                    return first.equals(last) ? emptyRange() : new Span<>(elementType(), next(first), last);
                }
                @Override public SequenceSpans<Element> getReversed() {
                    return recursive ? Sequence.$reversed$default(this) : new Span<>(elementType(), last, first);
                }
                @Override public Element getFromFirst(long index) {
                    if (index < 0) return null;
                    if (recursive) return index < getSize() ? fromFirst(index) : null;
                    var result = fromFirst(index);
                    return afterLast(result) ? null : result;
                }

                @Override public Iterator<Element> iterator() { return new Cursor(); }

                private final class Cursor implements Iterator<Element>, ReifiedType {
                    private boolean firstTime = true;
                    private java.lang.Object element = first;

                    @Override @SuppressWarnings("unchecked")
                    public java.lang.Object next() {
                        if (element == finished_.get_()) return element;
                        var current = (Element) element;
                        Element result;
                        if (firstTime) {
                            firstTime = false;
                            result = current;
                        } else {
                            result = Span.this.next(current);
                        }
                        element = result.offset(last) == 0 ? finished_.get_() : result;
                        return result;
                    }

                    @Override public java.lang.String toString() { return "(" + Span.this + ").iterator()"; }
                    @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Iterator.class, elementType()); }
                }

                @Override public Range<Element> shifted(long shift) {
                    return shift == 0 ? this : new Span<>(elementType(), first.neighbour(shift), last.neighbour(shift));
                }
                @Override public boolean containsElement(Element value) {
                    return recursive ? value.offset(first) <= last.offset(first) : !afterLast(value) && !beforeFirst(value);
                }
                @Override @SuppressWarnings("unchecked")
                public boolean includesRange(Range<Element> range) {
                    if (range instanceof Span<?> candidate) {
                        var that = (Span<Element>) candidate;
                        if (recursive) return that.first.offset(first) < getSize() && that.last.offset(first) < getSize();
                        return increasing == that.increasing && !that.afterFirst(first) && !that.beforeLast(last);
                    }
                    if (getDecreasing()) return false;
                    long offset = range.getFirst().offset(first);
                    return offset >= 0 && offset <= getSize() - range.getSize();
                }
                @Override public boolean equals(java.lang.Object other) {
                    if (other instanceof Span<?> that) return that.first.equals(first) && that.last.equals(last);
                    if (other instanceof Measure<?> that)
                        return increasing && that.getFirst().equals(first) && that.getSize() == getSize();
                    return super.equals(other);
                }

                public Sequential<Element> measure(long from, long length) {
                    return length <= 0 ? emptyRange() : span(from, from + length - 1);
                }
                @Override public Sequential<Element> span(long from, long to) {
                    if (from <= to) {
                        if (to < 0 || !longerThan(from)) return emptyRange();
                        return new Span<>(elementType(), or(getFromFirst(from), first), or(getFromFirst(to), last));
                    }
                    if (from < 0 || !longerThan(to)) return emptyRange();
                    var range = new Span<>(elementType(), or(getFromFirst(to), first), or(getFromFirst(from), last));
                    return range.getReversed();
                }
                public Sequential<Element> spanFrom(long from) {
                    if (from <= 0) return this;
                    if (!longerThan(from)) return emptyRange();
                    var start = getFromFirst(from);
                    if (start == null) throw new AssertionError("Assertion failed\\n\\tviolated exists first = this[from]");
                    return new Span<>(elementType(), start, last);
                }
                public Sequential<Element> spanTo(long to) {
                    if (to < 0) return emptyRange();
                    if (!longerThan(to + 1)) return this;
                    var end = getFromFirst(to);
                    if (end == null) throw new AssertionError("Assertion failed\\n\\tviolated exists last = this[to]");
                    return new Span<>(elementType(), first, end);
                }
                private static <T> T or(T value, T otherwise) { return value == null ? otherwise : value; }
            }
            """;

    static String span(boolean shorterThanBelowOne) {
        return SPAN.replace("CHECKED_SHORT_LENGTH", java.lang.Boolean.toString(shorterThanBelowOne));
    }

    static final String SPAN_FACTORY = """
            package ceylon.language;
            import org.eclipse.ceylon.compiler.java.metadata.Ignore;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            @org.eclipse.ceylon.compiler.java.metadata.Method
            public final class span_ {
                private span_() {}
                public static <Element extends Enumerable<Element>> Range<Element> span(
                        @Ignore TypeDescriptor element, Element first, Element last) {
                    return new Span<>(element, first, last);
                }
            }
            """;

    static final String MEASURE_FACTORY = """
            package ceylon.language;
            import org.eclipse.ceylon.compiler.java.metadata.Ignore;
            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

            @org.eclipse.ceylon.compiler.java.metadata.Method
            public final class measure_ {
                private measure_() {}
                public static <Element extends Enumerable<Element>> java.lang.Object measure(
                        @Ignore TypeDescriptor element, Element first, long size) {
                    return size <= 0 ? empty_.get_() : new Measure<>(element, first, size);
                }
            }
            """;

    private PublicRangeSources() {}
}
