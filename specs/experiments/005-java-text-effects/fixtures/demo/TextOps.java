package demo;

import java.lang.String;

/** Ordinary local Java facade; all side effects occur only in the launched application. */
public final class TextOps {
    private static long counter;
    public static void write(String text) { System.out.println(text); }
    public static long count(String text) { return text.codePointCount(0, text.length()); }
    public static boolean matches(String text) { return text.equals("ceylon"); }
    public static long next() { return ++counter; }
    public static void record(String label, long first, long second) {
        System.out.println(label + ":" + first + second);
    }
    public static void store(String path, String text) {
        try { java.nio.file.Files.writeString(java.nio.file.Path.of(path), text); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    public static void explode(String text) { throw new IllegalStateException(text); }
}
