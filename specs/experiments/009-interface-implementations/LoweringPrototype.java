/** Handwritten Java representation experiment, NOT Fenix-generated code. */
public class LoweringPrototype {
    interface D {
        String name(); String decorate(String text);
        default String render(String prefix) { System.out.println("body"); return this.decorate(prefix+name()); }
        default D self() { return this; }
        default String twice() { return render("1")+render("2"); }
    }
    static final class Plain implements D {
        private final String name; Plain(String n){name=n;}
        public String name(){return name;} public String decorate(String t){return "P:"+t;}
    }
    static final class Loud implements D {
        private final String text; Loud(String t){text=t;}
        public String name(){return observed(text);} public String decorate(String t){return "L:"+t;}
    }
    static final class Override implements D {
        private final String name; Override(String n){name=n;}
        public String name(){return name;} public String decorate(String t){return t;}
        public String render(String p){return "override:"+p+name;}
    }
    interface H { String name(); String decorate(String text); String render(String prefix); H self(); String twice(); }
    // Explicit receiver; internal calls still dispatch virtually on that receiver.
    static final class Body {
        static String render(H self,String prefix){System.out.println("body");return self.decorate(prefix+self.name());}
        static H self(H self){return self;}
        static String twice(H self){return self.render("1")+self.render("2");}
    }
    static final class HPlain implements H {
        private final String name; HPlain(String n){name=n;}
        public String name(){return name;} public String decorate(String t){return "P:"+t;}
        public String render(String p){return Body.render(this,p);}
        public H self(){return Body.self(this);} public String twice(){return Body.twice(this);}
    }
    static final class HLoud implements H {
        private final String text; HLoud(String t){text=t;}
        public String name(){return observed(text);} public String decorate(String t){return "L:"+t;}
        public String render(String p){return Body.render(this,p);}
        public H self(){return Body.self(this);} public String twice(){return Body.twice(this);}
    }
    static final class HOverride implements H {
        private final String name; HOverride(String n){name=n;}
        public String name(){return name;} public String decorate(String t){return t;}
        public String render(String p){return "override:"+p+name;}
        public H self(){return Body.self(this);} public String twice(){return Body.twice(this);}
    }
    interface Other { default String render(String s){return "other:"+s;} }
    static final class OtherClass implements Other {}
    static String observed(String s){System.out.println("get:"+s);return s;}
    static String argument(String s){System.out.println("arg:"+s);return s;}
    static D receiver(D d){System.out.println("receiver");return d;}
    static H receiver(H h){System.out.println("receiver");return h;}
    static String read(D d){return d.render("?");} static String read(H h){return h.render("?");}
    public static void main(String[] args){
        if(args[0].equals("defaults")) {
            var plain=new Plain("a");var loud=new Loud("b");
            if(plain.self()!=plain||loud.self()!=loud)throw new AssertionError("receiver identity");
            System.out.println(plain.render("!"));System.out.println(read(loud));
            System.out.println(receiver(loud).render(argument("#")));
            System.out.println(loud.self().name());System.out.println(plain.self().name());
            System.out.println(loud.self().decorate("self"));System.out.println(loud.twice());
            System.out.println(read(new Override("c")));
        } else {
            var plain=new HPlain("a");var loud=new HLoud("b");
            if(plain.self()!=plain||loud.self()!=loud)throw new AssertionError("receiver identity");
            System.out.println(plain.render("!"));System.out.println(read(loud));
            System.out.println(receiver(loud).render(argument("#")));
            System.out.println(loud.self().name());System.out.println(plain.self().name());
            System.out.println(loud.self().decorate("self"));System.out.println(loud.twice());
            System.out.println(read(new HOverride("c")));
        }
        System.out.println(new OtherClass().render("x"));
    }
}
