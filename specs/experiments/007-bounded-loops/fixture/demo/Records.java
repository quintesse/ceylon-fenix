package demo;
public final class Records {
    private static long count;
    public static String read(long id) {
        count++;
        if (id == 1) return "alpha";
        if (id == 2) return "";
        if (id == 3) return "beta";
        if (id == 4) return null;
        if (id == 5) return "STOP";
        throw new AssertionError("read after stop");
    }
    public static long calls() { return count; }
    public static void write(String text) {
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("report.txt"), text + "\n",
                    java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
