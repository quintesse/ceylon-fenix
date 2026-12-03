import ceylon.language.Callable;
import ceylon.language.Collection;
import ceylon.language.Correspondence;
import ceylon.language.Iterable;
import ceylon.language.List;
import ceylon.language.Ranged;
import ceylon.language.Sequential;
import ceylon.language.Sequence;
import ceylon.language.Iterator;
import ceylon.language.emptyIterator_;
import cycle.Cycle;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;

public final class ObserveCallableContracts {
    private static void expect(boolean good, Object details) {
        if (!good) throw new AssertionError(details);
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static Object project(Callable<?> callback, Object value) {
        return callback.$call$(value);
    }

    private static Object variadic(Callable<?> callback, Object head, Sequential<?> tail) {
        return callback.$callvariadic$(head, tail);
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        var runtime=Path.of(args[0]).toRealPath();
        for (var type:new Class<?>[]{Callable.class, Sequential.class, List.class, Collection.class, Correspondence.class,
                Ranged.class, Iterable.class, Iterator.class})
            expect(origin(type).equals(runtime),type);
        expect(Callable.class.getTypeParameters().length == 1
                && Callable.class.getMethod("$call$",Object.class).getReturnType() == Object.class, Callable.class);
        expect(Arrays.stream(Callable.class.getMethods()).filter(method -> method.getName().equals("$callvariadic$")
                && Arrays.asList(method.getParameterTypes()).contains(Sequential.class)).count()==4,Callable.class);
        for (var parent:new Class<?>[]{List.class, Collection.class, Ranged.class, Correspondence.class, Iterable.class})
            expect(parent.isAssignableFrom(Sequential.class),parent);
        expect(Sequential.class.getMethod("sublist",long.class,long.class).getReturnType()==Sequential.class,Sequential.class);
        var calls=new ArrayList<String>();
        var seqHolder=new Object[1];
        var tail=(Sequential<String>)Proxy.newProxyInstance(Sequential.class.getClassLoader(),new Class<?>[]{Sequential.class},
                (receiver, method, parameters) -> {
                    calls.add(method.getName());
                    return switch(method.getName()) {
                        case "iterator" -> emptyIterator_.get_();
                        case "getSize" -> 0L;
                        case "span" -> seqHolder[0];
                        default -> throw new AssertionError(method);
                    };
                });
        seqHolder[0]=tail;
        var callback=(Callable<Object>)Proxy.newProxyInstance(Callable.class.getClassLoader(),new Class<?>[]{Callable.class},
                (receiver, method, parameters) -> {
                    calls.add(method.getName());
                    expect(method.getDeclaringClass()==Callable.class,method);
                    if (method.getName().equals("$call$")) return parameters[0];
                    expect(parameters[0].equals("head") && parameters[1]==tail,method);
                    return ((Sequential<?>)parameters[1]).iterator();
                });
        var witness=new String("雪🦆");
        expect(project(callback,witness)==witness
                && variadic(callback,"head",tail)==emptyIterator_.get_()
                && tail.getSize()==0L && tail.span(0L,0L)==tail
                && calls.equals(java.util.List.of("$call$","$callvariadic$","iterator","getSize","span")),calls);
        expect(origin(Cycle.class).equals(Path.of(args[1]).toRealPath()), Cycle.class);
        var seen = new ArrayList<Object>();
        var fault = new IllegalStateException("callback failure");
        var unary = (Callable<String>) Proxy.newProxyInstance(Callable.class.getClassLoader(), new Class<?>[]{Callable.class},
                (receiver, method, parameters) -> {
                    expect(method.getDeclaringClass() == Callable.class && method.getName().equals("$call$"), method);
                    var item = parameters[0];
                    seen.add(item);
                    if ("fault".equals(item)) throw fault;
                    return item;
                });
        var consumer = new Cycle();
        expect(consumer.run(unary, null) == null && consumer.relayed(unary, witness) == witness
                && consumer.expression(unary, "").equals("") && seen.size() == 3 && seen.get(1) == witness, seen);
        try { consumer.relayed(unary, "fault"); throw new AssertionError("fault was suppressed"); }
        catch (IllegalStateException actual) { expect(actual == fault && seen.size() == 4, seen); }
        var sequence = (Sequence<?>) Proxy.newProxyInstance(Sequence.class.getClassLoader(), new Class<?>[]{Sequence.class},
                (receiver, method, parameters) -> InvocationHandler.invokeDefault(receiver, method, parameters));
        expect(!sequence.getEmpty() && !sequence.$permitsEmpty(), Sequence.class);
        var positioned = (List<?>) Proxy.newProxyInstance(List.class.getClassLoader(), new Class<?>[]{List.class},
                (receiver, method, parameters) -> {
                    if (method.getName().equals("getFromFirst")) {
                        expect(parameters[0].equals(0L), method);
                        return witness;
                    }
                    return InvocationHandler.invokeDefault(receiver, method, parameters);
                });
        expect(positioned.getFirst() == witness && List.class.getMethod("getLast").getDeclaringClass() == List.class,
                List.class);
        expect(Collection.class.getMethod("getEmpty").getDeclaringClass() == Collection.class, Collection.class);
        System.out.println("original native Callable descriptors preserve real sequence inheritance and dispatch");
    }
}
