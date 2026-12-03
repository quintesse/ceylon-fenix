import cycle.Cycle;
import ceylon.language.Boolean;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Callable;
import ceylon.language.finished_;
import java.lang.reflect.Proxy;

public final class ObserveCompiledClosures {
    private static void require(boolean present) { if (!present) throw new AssertionError(); }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        var cycle = new Cycle();
        var text = new String("雪");
        var closure = cycle.capture(text);
        var nil = cycle.capture(null);
        require(closure != cycle.capture(text) && closure.$call$((Object)null) == text && nil.$call$(text) == null);
        require(cycle.stamp("α").$call$("😀").equals("α😀"));
        require(closure.$getVariadicParameterIndex$() == -1);
        try { closure.$call$(); throw new AssertionError(); }
        catch (UnsupportedOperationException expected) { }
        var end = finished_.get_();
        var input = new Iterable<String,Void>() {
            public Iterator<String> iterator() { return new Iterator<>() {
                int next;
                public Object next() { return next++ == 0 ? null : end; }
            }; }
        };
        require(cycle.first(input,closure) == text && cycle.first(input,nil) == null);
        Callable<Boolean> test = (Callable<Boolean>) Proxy.newProxyInstance(Callable.class.getClassLoader(),
                new Class<?>[] { Callable.class }, (receiver, method, operands) -> Boolean.instance(operands[0] == null));
        require(cycle.matches(input,test) && cycle.testOnce(test,null) && !cycle.testOnce(test,text));
        System.out.println("separately compiled closures retain exact caller values");
    }
}
