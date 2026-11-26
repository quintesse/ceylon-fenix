package floatparser;

public final class NativeFailures {
    private NativeFailures() {}

    public static long bare() {
        throw new RuntimeException();
    }

    public static long causeMessage() {
        throw new RuntimeException(null, new RuntimeException("underlying Ω"));
    }

    public static long explicitMessage() {
        throw new RuntimeException("direct 😀", new RuntimeException("underlying Ω"));
    }

    public static long error() {
        throw new AssertionError("native error escaped");
    }
}
