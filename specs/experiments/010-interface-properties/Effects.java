package probe;
/** Explicit local utility for investigation, never a compiler/runtime dependency. */
public final class Effects {
    public static long fail() {
        System.out.println("FAIL");
        throw new IllegalStateException("getter-failed");
    }
}
