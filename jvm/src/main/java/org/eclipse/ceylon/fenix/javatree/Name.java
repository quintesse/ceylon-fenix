package org.eclipse.ceylon.fenix.javatree;

/** A name interned by a compilation's Names table. */
public final class Name implements javax.lang.model.element.Name {
    private final String value;
    Name(String value) { this.value = value; }
    public int length() { return value.length(); }
    public char charAt(int index) { return value.charAt(index); }
    public CharSequence subSequence(int start, int end) { return value.subSequence(start, end); }
    public boolean contentEquals(CharSequence other) { return value.contentEquals(other); }
    @Override public String toString() { return value; }
}
