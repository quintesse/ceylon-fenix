package demo;

/** Caller-supplied façade; compile separately and supply at compile time and runtime. */
public final class Reports {
    public static void store(String path, String text) {
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of(path), text);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
