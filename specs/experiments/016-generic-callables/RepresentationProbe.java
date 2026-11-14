/** Handwritten representation/oracle control, never Fenix-generated output. */
public class RepresentationProbe {
    record Label(String text) {}
    record Code(long number) {}
    interface LabelPredicate { boolean invoke(Label value); }
    interface ErasedPredicate { boolean invoke(Object value); }
    interface ErasedSupplier { Object invoke(); }
    interface ErasedTransform { Object invoke(Object value); }
    interface Stage { StageEnd invoke(Object value); }
    interface StageEnd { Object invoke(Object value); }
    static final class Flip implements ErasedPredicate {
        private final ErasedPredicate test;
        Flip(ErasedPredicate test) { this.test = test; }
        public boolean invoke(Object value) { return !test.invoke(value); }
    }
    static final class Both implements ErasedPredicate {
        private final ErasedPredicate first, second;
        Both(ErasedPredicate first, ErasedPredicate second) { this.first = first; this.second = second; }
        public boolean invoke(Object value) { return first.invoke(value) && second.invoke(value); }
    }
    static final class Keep implements ErasedSupplier {
        private final Object item;
        Keep(Object item) { this.item = item; }
        public Object invoke() { return item; }
    }
    // Compiler-proved substitution Label for Item licenses these casts.
    static final class Erase implements ErasedPredicate {
        private final LabelPredicate target;
        Erase(LabelPredicate target) { this.target = target; }
        public boolean invoke(Object value) { return target.invoke((Label)value); }
    }
    static final class Recover implements LabelPredicate {
        private final ErasedPredicate target;
        Recover(ErasedPredicate target) { this.target = target; }
        public boolean invoke(Label value) { return target.invoke(value); }
    }
    static Object apply(ErasedTransform transform, Object item) { return transform.invoke(item); }
    static ErasedPredicate forward(ErasedPredicate test) { return new Flip(test); }
    static Stage third(Object first) { return second -> value -> value; }
    static boolean accept(Label item) { System.out.println(item.text()); return true; }
    static boolean reject(Label item) { System.out.println("reject"); return false; }
    static LabelPredicate select() { System.out.println("select"); return RepresentationProbe::accept; }
    static Label echo(Label item) { System.out.println("echo"); return item; }
    static Label argument(String text) { System.out.println(text); return new Label(text); }
    public static void main(String[] args) {
        var label = new Label("label");
        var inverted = new Recover(new Flip(new Erase(select())));
        System.out.println("ready");
        System.out.println(inverted.invoke(label));
        System.out.println(new Both(new Erase(RepresentationProbe::reject), new Erase(RepresentationProbe::accept)).invoke(label));
        System.out.println(new Both(new Erase(RepresentationProbe::accept), new Erase(RepresentationProbe::accept)).invoke(label));
        var saved = new Keep(label);
        var code = new Code(7);
        var other = new Keep(code);
        if (saved.invoke() != label || other.invoke() != code) throw new AssertionError("identity");
        System.out.println(((Label)saved.invoke()).text());
        System.out.println(((Code)other.invoke()).number());
        System.out.println(((Label)apply(x -> echo((Label)x), label)).text());
        System.out.println(new Recover(forward(new Erase(RepresentationProbe::accept))).invoke(label));
        var stage = third(argument("first"));
        System.out.println("between");
        var last = stage.invoke(argument("second"));
        System.out.println("later");
        System.out.println(((Label)last.invoke(argument("third"))).text());
        if (false) System.out.println(inverted.invoke(argument("UNTAKEN")));
    }
}
