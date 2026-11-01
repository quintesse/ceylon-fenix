/** Handwritten representation control. This is NOT Fenix-generated code. */
public class DefaultGetterPrototype {
    interface Sized {
        long size();
        default boolean empty() { return size()==0; }
        default long doubled() { return size()+size(); }
        default String caption() { return "empty="+this.empty(); }
        default boolean occupied() { return !empty(); }
        default boolean observed() { return this.empty(); }
        default String describe() { return caption(); }
        default boolean throughMethod() { return observed(); }
        default Sized self() { return this; }
    }
    static long readSize(String name,long result) { System.out.println("read:"+name); return result; }
    static boolean readEmpty() { System.out.println("override:empty"); return true; }
    static class Zero implements Sized { public long size(){return readSize("zero",0);} }
    static class Full implements Sized {
        final long size; Full(long size){this.size=size;} public long size(){return size;}
    }
    static class Special implements Sized {
        public long size(){return readSize("special",9);}
        public boolean empty(){return readEmpty();}
        public long doubled(){return 99;}
        public String caption(){return "special";}
    }
    interface OtherView { default boolean empty(){return false;} }
    static class Other implements OtherView {}
    static Sized receiver(Sized item){System.out.println("receiver");return item;}
    static long later(){System.out.println("LATER");return 1;}
    interface Throwing {
        long size();
        default boolean empty(){return size()==0;}
        default long pair(){return size()+later();}
        default boolean observe(){return empty();}
    }
    static class Broken implements Throwing { public long size(){return probe.Effects.fail();} }
    static Throwing failReceiver(){probe.Effects.fail();return new Broken();}
    public static void main(String[] args) {
        if(args.length>0) {
            switch(args[0]) {
                case "read" -> System.out.println(new Broken().empty());
                case "pair" -> System.out.println(new Broken().pair());
                case "method" -> System.out.println(new Broken().observe());
                case "receiver" -> System.out.println(failReceiver().empty());
                default -> throw new AssertionError(args[0]);
            }
            System.out.println("AFTER"); return;
        }
        var zero=new Zero(); Sized full=new Full(3); var special=new Special(); Sized view=special;
        if(view.self()!=special)throw new AssertionError("receiver replaced");
        System.out.println(zero.empty()); System.out.println(full.empty());
        System.out.println(zero.doubled()); System.out.println(zero.caption());
        System.out.println(special.observed()); System.out.println(view.observed());
        System.out.println(view.occupied()); System.out.println(view.throughMethod());
        System.out.println(special.doubled()); System.out.println(view.describe());
        System.out.println(receiver(zero).empty()); System.out.println(zero.empty()&&zero.empty());
        System.out.println(false&&zero.empty()); System.out.println(true||zero.empty());
        System.out.println(view.self().empty()); OtherView other=new Other(); System.out.println(other.empty());
    }
}
