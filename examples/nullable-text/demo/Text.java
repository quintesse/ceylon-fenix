package demo;

/** Explicit application utility; Fenix never executes this code while compiling. */
public final class Text {
    private static int line;
    public static String read(String path) {
        try {
            var input = java.nio.file.Path.of(path);
            return java.nio.file.Files.exists(input) ? java.nio.file.Files.readString(input) : null;
        } catch (java.io.IOException failure) {
            throw new java.io.UncheckedIOException(failure);
        }
    }
    public static void write(String path, String text) {
        try { java.nio.file.Files.writeString(java.nio.file.Path.of(path), text); }
        catch (java.io.IOException failure) { throw new java.io.UncheckedIOException(failure); }
    }
    public static String nextLine() { return ++line == 1 ? "first" : line == 2 ? "" : null; }
    public static void writeLine(String text) { System.out.println(text); }
}
