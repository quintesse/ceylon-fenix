package demo;
public final class Logic {
    public static boolean flip(boolean value) { return !value; }
    public static boolean positive(long value) { return value > 0; }
    public static long choose(boolean value, long yes, long no) { return value ? yes : no; }
}
