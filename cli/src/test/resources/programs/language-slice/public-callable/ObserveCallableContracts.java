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
import ceylon.language.Singleton;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import cycle.Cycle;
import producer.Producer;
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
                && tail.getSize()==0L && tail.span(ceylon.language.Integer.instance(0), ceylon.language.Integer.instance(0))==tail
                && calls.equals(java.util.List.of("$call$","$callvariadic$","iterator","getSize","span")),calls);
        expect(origin(Cycle.class).equals(Path.of(args[1]).toRealPath()), Cycle.class);
        var seen = new ArrayList<Object>();
        var fault = new IllegalStateException("callback failure");
        var textType = TypeDescriptor.klass(ceylon.language.String.class);
        var nullableText = TypeDescriptor.union(textType, TypeDescriptor.klass(ceylon.language.Null.class));
        var unary = new AbstractCallable<ceylon.language.String>(nullableText, TypeDescriptor.NothingType,
                "String?(String?)", (short) -1) {
            @Override
            public ceylon.language.String $call$(Object input) {
                var item = (ceylon.language.String) input;
                seen.add(item);
                if (item != null && item.toString().equals("fault")) throw fault;
                return item;
            }
        };
        var consumer = new Cycle();
        expect(consumer.run(unary, null) == null && consumer.relayed(unary, witness) == witness
                && consumer.expression(unary, "").equals("") && seen.size() == 3
                && ((ceylon.language.String) seen.get(1)).toString() == witness, seen);
        try { consumer.relayed(unary, "fault"); throw new AssertionError("fault was suppressed"); }
        catch (IllegalStateException actual) { expect(actual == fault && seen.size() == 4, seen); }
        var producer = new Producer();
        expect(origin(Producer.class).equals(Path.of(args[2]).toRealPath()), Producer.class);
        var input = ceylon.language.String.instance(witness);
        var sequence = new Singleton<>(textType, input);
        expect(!sequence.getEmpty() && sequence.getFirst() == input, sequence);
        var mapped = sequence.map(nullableText, producer.capture(witness));
        expect(mapped.getFirst().toString() == witness, mapped);
        expect(sequence.map(nullableText, producer.capture(null)).getFirst() == null, sequence);
        expect(consumer.run(producer.capture(witness), null) == witness
                && consumer.relayed(producer.capture(null), witness) == null, producer);
        var predicate = new AbstractCallable<ceylon.language.Boolean>(TypeDescriptor.klass(ceylon.language.Boolean.class),
                TypeDescriptor.NothingType, "Boolean(String?)", (short) -1) {
            @Override
            public ceylon.language.Boolean $call$(Object input) {
                seen.add(input);
                return ceylon.language.Boolean.instance(input == null);
            }
        };
        expect(origin(ceylon.language.Boolean.class).equals(runtime)
                && consumer.test(predicate, null) && !consumer.test(predicate, witness)
                && seen.size() == 6 && seen.get(4) == null
                && ((ceylon.language.String) seen.get(5)).toString() == witness, seen);
        System.out.println("original native Callable descriptors preserve real sequence inheritance and dispatch");
    }
}
