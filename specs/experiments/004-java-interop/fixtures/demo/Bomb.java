package demo;
public final class Bomb {
    static { if (true) throw new AssertionError("DEPENDENCY INITIALIZED"); }
    public static long twice(long n) { return n * 2; }
}
