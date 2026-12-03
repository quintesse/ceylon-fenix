package org.eclipse.ceylon.fenix.javatree;

/** Flag values match the historical tree-building API, including its high bits. */
public final class Flags {
    private Flags() {}
    public static final int PUBLIC = 1, PRIVATE = 1 << 1, PROTECTED = 1 << 2,
            STATIC = 1 << 3, FINAL = 1 << 4, SYNCHRONIZED = 1 << 5, VOLATILE = 1 << 6,
            TRANSIENT = 1 << 7, NATIVE = 1 << 8, INTERFACE = 1 << 9, ABSTRACT = 1 << 10,
            STRICTFP = 1 << 11, SYNTHETIC = 1 << 12, ANNOTATION = 1 << 13, ENUM = 1 << 14;
    public static final long PARAMETER = 1L << 33, VARARGS = 1L << 34, DEFAULT = 1L << 43;
    public static String toString(long flags) {
        var words = new java.util.ArrayList<String>();
        long[] bits = {PUBLIC, PROTECTED, PRIVATE, ABSTRACT, STATIC, FINAL, TRANSIENT,
                VOLATILE, SYNCHRONIZED, NATIVE, STRICTFP, DEFAULT};
        String[] names = {"public", "protected", "private", "abstract", "static", "final", "transient",
                "volatile", "synchronized", "native", "strictfp", "default"};
        for (int i = 0; i < bits.length; i++) if ((flags & bits[i]) != 0) words.add(names[i]);
        return String.join(" ", words);
    }
}
