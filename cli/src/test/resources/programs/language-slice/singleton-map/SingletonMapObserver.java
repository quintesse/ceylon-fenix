import ceylon.language.Callable;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Null;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import consumer.Consumer;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Producer;

final class SingletonMapObserver {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, TypeDescriptor.klass(Null.class));
    private static final TypeDescriptor EMPTY = TypeDescriptor.klass(Empty.class);
    private static final TypeDescriptor RESULT = TypeDescriptor.klass(Singleton.class, INTEGER);

    public static void main(String[] args) throws Exception {
        var producer = new Producer(1);
        var consumer = new Consumer();
        var source = producer.one(41);
        var optionalSource = producer.optionalOne(null);
        var fixed = producer.fixed();
        var optional = producer.optional();
        descriptor(fixed, INTEGER);
        descriptor(optional, OPTIONAL);

        demand(producer.count() == 0 && producer.nullCount() == 0);
        var mapped = consumer.project(source, fixed);
        demand(producer.count() == 1 && producer.nullCount() == 0);
        demand(mapped != source && mapped.getFirst().longValue() == 42);
        traversal(mapped, mapped.getFirst());
        demand(producer.count() == 1);

        var mappedNull = consumer.projectOptional(optionalSource, optional);
        demand(producer.count() == 2 && producer.nullCount() == 1);
        demand(mappedNull.getFirst().longValue() == 42 && optionalSource.getFirst() == null);
        demand(optionalSource.$getType$().arguments().equals(List.of(OPTIONAL)));
        traversal(mappedNull, mappedNull.getFirst());
        demand(producer.count() == 2 && producer.nullCount() == 1);
        var presentOptional = consumer.projectOptional(producer.optionalOne(Integer.instance(41)), optional);
        demand(presentOptional.getFirst().longValue() == 42 && producer.count() == 3 && producer.nullCount() == 1);
        demand(consumer.invokeOptional(optional) == 42 && producer.count() == 4 && producer.nullCount() == 2);
        var definiteView = consumer.definiteView(optional);
        demand(definiteView == optional);
        descriptor(definiteView, OPTIONAL);
        var mappedAlias = consumer.projectAliased(source, optional);
        demand(mappedAlias.getFirst().longValue() == 42 && producer.count() == 5 && producer.nullCount() == 2);
        traversal(mappedAlias, mappedAlias.getFirst());
        demand(producer.count() == 5);

        var input = source.getFirst();
        var returned = Integer.instance(42);
        var calls = new int[1];
        var javaProjection = new AbstractCallable<Integer>(INTEGER, tuple(INTEGER), "java", (short) -1) {
            @Override public Integer $call$(Object value) {
                demand(value == input);
                calls[0]++;
                return returned;
            }
        };
        var direct = source.map(INTEGER, javaProjection);
        demand(calls[0] == 1);
        traversal(direct, returned);
        demand(calls[0] == 1);

        var failure = new IllegalStateException("original failure");
        var throwing = new AbstractCallable<Integer>(INTEGER, tuple(OPTIONAL), "throwing", (short) -1) {
            @Override public Integer $call$(Object value) {
                demand(value == null);
                calls[0]++;
                throw failure;
            }
        };
        try {
            consumer.projectOptional(optionalSource, throwing);
            throw new AssertionError("Expected the callback to fail inside map");
        } catch (IllegalStateException caught) {
            demand(caught == failure && calls[0] == 2);
        }

        for (var type : List.of(Singleton.class, Callable.class, TypeDescriptor.class, AbstractCallable.class, mapped.getClass()))
            owner(type, args[0]);
        owner(Producer.class, args[1]);
        owner(optional.getClass(), args[1]);
        owner(Consumer.class, args[2]);
        System.out.println("eager map 41 and null to 42, one invocation, original box and failure");
    }

    private static TypeDescriptor tuple(TypeDescriptor element) {
        return TypeDescriptor.klass(Tuple.class, element, element, EMPTY);
    }

    private static void descriptor(Callable<Integer> callback, TypeDescriptor input) {
        var type = ((AbstractCallable<?>) callback).$getType$();
        demand(type.getKlass() == AbstractCallable.class);
        demand(type.arguments().equals(List.of(INTEGER, tuple(input))));
        demand(callback.$getVariadicParameterIndex$() == -1);
    }

    private static void traversal(Singleton<Integer> result, Integer item) {
        demand(result.getClass() == Singleton.class && result.$getType$().equals(RESULT));
        demand(result.getSize() == 1 && result.getFirst() == item && result.get(0) == item);
        var first = result.iterator();
        var second = result.iterator();
        demand(((BaseIterator<?>) first).$getType$().arguments().equals(List.of(INTEGER)));
        var finished = finished_.get_();
        demand(first.next() == item && second.next() == item);
        demand(first.next() == finished && first.next() == finished && second.next() == finished);
    }

    private static void owner(Class<?> type, String artifact) throws Exception {
        demand(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(Path.of(artifact).toRealPath()));
    }

    private static void demand(boolean condition) {
        if (!condition) throw new AssertionError("Eager Singleton.map witness failed");
    }
}
