package org.eclipse.ceylon.fenix.javatree;

/** Mutable builder. Published lists remain stable after subsequent buffer edits. */
public final class ListBuffer<A> extends java.util.AbstractQueue<A> {
    private final java.util.LinkedList<A> values = new java.util.LinkedList<>();
    public static <A> ListBuffer<A> lb() { return new ListBuffer<>(); }
    public ListBuffer<A> append(A value) { values.add(value); return this; }
    public ListBuffer<A> prepend(A value) { values.addFirst(value); return this; }
    public ListBuffer<A> appendList(Iterable<? extends A> list) { for (A value : list) append(value); return this; }
    public ListBuffer<A> appendList(ListBuffer<? extends A> list) { return appendList((Iterable<? extends A>) list); }
    public List<A> toList() { return List.from(values); }
    public int length() { return size(); }
    public boolean nonEmpty() { return !isEmpty(); }
    public A first() { return peek(); }
    public A last() { return values.peekLast(); }
    @Override public int size() { return values.size(); }
    @Override public java.util.Iterator<A> iterator() { return values.iterator(); }
    @Override public boolean offer(A value) { return values.add(value); }
    @Override public A poll() { return values.poll(); }
    public A next() { return poll(); }
    @Override public A peek() { return values.peek(); }
    @Override public void clear() { values.clear(); }
}
