import cycle.Cycle;
import ceylon.language.Boolean;
import ceylon.language.Callable;
import ceylon.language.Singleton;
import java.lang.reflect.Proxy;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class ObserveCompiledClosures {
    private static void require(boolean present) { if (!present) throw new AssertionError(); }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        var cycle = new Cycle();
        var text = new String("雪");
        var closure = cycle.capture(text);
        var nil = cycle.capture(null);
        require(closure != cycle.capture(text) && closure.$call$((Object) null).toString() == text && nil.$call$(ceylon.language.String.instance(text)) == null);
        require(cycle.stamp("α").$call$(ceylon.language.String.instance("😀")).toString().equals("α😀"));
        require(closure.$getVariadicParameterIndex$() == -1);
        try { closure.$call$(); throw new AssertionError(); }
        catch (UnsupportedOperationException expected) { }
        var textType = TypeDescriptor.klass(ceylon.language.String.class);
        var nullable = TypeDescriptor.union(textType, TypeDescriptor.klass(ceylon.language.Null.class));
        var input = new Singleton<>(nullable, (ceylon.language.String) null);
        require(cycle.first(input,closure) == text && cycle.first(input,nil) == null);
        Callable<Boolean> test = (Callable<Boolean>) Proxy.newProxyInstance(Callable.class.getClassLoader(),
                new Class<?>[] { Callable.class }, (receiver, method, operands) -> Boolean.instance(operands[0] == null));
        var array = new ceylon.language.Array<>(textType, 1, ceylon.language.String.instance("real"));
        require(cycle.first(array, cycle.stamp("prefix ")).equals("prefix real"));
        require(cycle.matches(input,test) && cycle.testOnce(test,null) && !cycle.testOnce(test,text));
        System.out.println("separately compiled closures retain exact caller values");
    }
}
