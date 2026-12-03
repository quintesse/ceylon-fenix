package org.eclipse.ceylon.fenix.javatree;

/** Persistent cons list with the head/tail shape used by the legacy transformers. */
public class List<A> extends java.util.AbstractList<A> {
    private static final List<?> NIL = new List<>(null, null);
    public A head;
    public List<A> tail;
    public List(A head, List<A> tail) { this.head = head; this.tail = tail; }
    @SuppressWarnings("unchecked") public static <A> List<A> nil() { return (List<A>) NIL; }
    @SafeVarargs public static <A> List<A> of(A... values) { return from(values); }
    public static <A> List<A> from(A[] values) { return from(java.util.Arrays.asList(values)); }
    public static <A> List<A> from(Iterable<? extends A> values) {
        List<A> result = nil();
        for (A value : values) result = result.prepend(value);
        return result.reverse();
    }
    public boolean nonEmpty() { return tail != null; }
    @Override public boolean isEmpty() { return tail == null; }
    @Override public int size() { return length(); }
    public int length() { int n = 0; for (List<A> l = this; l.nonEmpty(); l = l.tail) n++; return n; }
    public List<A> prepend(A value) { return new List<>(value, this); }
    public List<A> prependList(List<A> values) { return values.appendList(this); }
    public List<A> append(A value) { return appendList(of(value)); }
    public List<A> appendList(List<? extends A> values) {
        List<A> result = List.from(values);
        for (A value : reverse()) result = result.prepend(value);
        return result;
    }
    public List<A> reverse() {
        List<A> result = nil();
        for (A value : this) result = result.prepend(value);
        return result;
    }
    public A last() { A result = null; for (A value : this) result = value; return result; }
    @Override public A get(int index) {
        if (index < 0) throw new IndexOutOfBoundsException(index);
        List<A> l = this;
        for (int i = 0; i < index && l.nonEmpty(); i++) l = l.tail;
        if (l.isEmpty()) throw new IndexOutOfBoundsException(index);
        return l.head;
    }
    @Override public java.util.Iterator<A> iterator() {
        return new java.util.Iterator<>() {
            private List<A> rest = List.this;
            public boolean hasNext() { return rest.nonEmpty(); }
            public A next() {
                if (!hasNext()) throw new java.util.NoSuchElementException();
                A value = rest.head; rest = rest.tail; return value;
            }
        };
    }
    public String toString(String separator) {
        var result = new java.util.StringJoiner(separator);
        for (A value : this) result.add(String.valueOf(value));
        return result.toString();
    }
    @Override public String toString() { return toString(","); }
}
