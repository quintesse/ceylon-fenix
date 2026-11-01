/** Handwritten representation control ONLY; never Fenix-generated output. */
public class ChainPrototype {
    interface Root {
        long size();
        default String caption() { return "root"; }
        default boolean empty() { return size()==0; }
        default long weight(long n) { return size()+n; }
        default String report() { return caption(); }
        default boolean vacant() { return empty(); }
        default long observed(long n) { return weight(n); }
        default Root self() { return this; }
    }
    interface Child extends Root {
        default String caption() { return "child"; }
        default boolean empty() { return size()==0; }
        default long weight(long n) { return size()+n+10; }
    }
    interface Leaf extends Child { default String caption() { return "leaf"; } }
    interface Tagged { default String tag() { return "tag"; } }
    interface OtherRoot { default String caption() { return "other"; } }
    static final class Other implements OtherRoot {}
    static final class Plain implements Child {
        final long size; Plain(long size) { this.size=size; }
        public long size() { return size; }
    }
    static final class FinalItem implements Leaf, Tagged {
        final long size; FinalItem(long size) { this.size=size; }
        public long size() { return size; }
    }
    static final class Special implements Child {
        final long size; Special(long size) { this.size=size; }
        public long size() { return size; }
        public String caption() { System.out.println("caption:special"); return "special"; }
        public boolean empty() { System.out.println("empty:special"); return true; }
        public long weight(long n) { System.out.println("weight:special"); return size()+n+100; }
    }
    static Root receiver(Root item) { System.out.println("receiver"); return item; }
    static long argument() { System.out.println("argument"); return 2; }
    public static void main(String[] args) {
        var plain=new Plain(0); Child child=plain; Root root=child;
        System.out.println(plain.caption()); System.out.println(root.report());
        System.out.println(root.vacant()); System.out.println(root.observed(2));
        var last=new FinalItem(3); Leaf leaf=last; Root ancestor=leaf;
        System.out.println(ancestor.report()); System.out.println(ancestor.observed(2));
        System.out.println(last.tag());
        var special=new Special(7); Root view=special;
        if(view.self()!=special) throw new AssertionError("receiver identity");
        System.out.println(view.report()); System.out.println(view.self().caption());
        System.out.println(receiver(view).observed(argument()));
        System.out.println(view.empty()); System.out.println(view.empty());
        var snapshot=view.empty(); System.out.println(snapshot); System.out.println(snapshot);
        System.out.println(false && view.empty()); System.out.println(true || view.empty());
        System.out.println(new Other().caption());
    }
}
