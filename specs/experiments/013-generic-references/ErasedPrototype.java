/** Handwritten representation experiment, NOT Fenix output or library source. */
public final class ErasedPrototype {
    interface Named { String name(); }
    record Label(String name) implements Named {}
    interface Source {
        Object item();
        default Object read() { return item(); }
    }
    interface Forward extends Source {}
    record Box(Object item) implements Forward {}
    record Fixed(Label item) implements Source {}
    static Object carry(Object item) { return item; }
    static Object first(Object left, Object right) { return left; }
    static Label mark(String tag) { System.out.println(tag); return new Label(tag); }
    static Source receiver(Source source) { System.out.println("receiver"); return source; }
    public static void main(String[] args) {
        var box = new Box(mark("create"));
        Source exact = box;
        Source wide = exact;
        System.out.println(((Named)wide.read()).name());
        System.out.println(((Label)receiver(exact).item()).name());
        System.out.println(((Label)carry(mark("carry"))).name());
        System.out.println(((Label)first(mark("left"), mark("right"))).name());
        var nested = new Box(box);
        System.out.println(((Label)((Box)nested.item()).item()).name());
        Source fixed = new Fixed(new Label("fixed"));
        System.out.println(((Label)fixed.read()).name());
        System.out.println(false && ((Label)receiver(exact).read()).name().equals("BAD"));
        if (false) System.out.println(((Label)receiver(exact).item()).name());
        if (wide.item() != box.item() || ((Box)nested.item()) != box)
            throw new AssertionError("Reference transport changed identity");
    }
}
