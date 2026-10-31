package demo;

/** Planning fixture only. No checked exceptions or resource handles cross the facade. */
public final class Lines {
    private static long reads;
    public static String next() {
        reads++;
        return switch ((int) reads) {
            case 1 -> "";
            case 2 -> "# comment";
            case 3 -> "INFO ready";
            case 4 -> "ERROR disk [retry]";
            case 5 -> "ERROR disk full";
            case 6 -> "WARN disk [retry]";
            case 7 -> "STOP";
            default -> throw new AssertionError("read past STOP");
        };
    }
    public static long count() { return reads; }
    public static void write(String text) {
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("report.txt"), text + "\n",
                java.nio.charset.StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
}
