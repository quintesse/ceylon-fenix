package demo;
public final class Order {
    private static long counter;
    public static long next() { return ++counter; }
    public static long pair(long a, long b) { return a * 10 + b; }
}
