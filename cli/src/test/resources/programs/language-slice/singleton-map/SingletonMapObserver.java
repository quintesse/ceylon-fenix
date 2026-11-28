import ceylon.language.Callable;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Null;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import consumer.Consumer;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Producer;
import producer.LazyInput;

final class SingletonMapObserver {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, TypeDescriptor.klass(Null.class));
    private static final TypeDescriptor EMPTY = TypeDescriptor.klass(Empty.class);
    private static final TypeDescriptor RESULT = TypeDescriptor.klass(Singleton.class, INTEGER);

    public static void main(String[] args) throws Exception {
        verify(args, false);
    }

    static void verify(String[] args, boolean sharedEmptyIterable) throws Exception {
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
        lazyMap(consumer, args, sharedEmptyIterable);
        packagedMap(args);
    }

    private static void packagedMap(String[] args) throws Exception {
        var application = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        owner(application, args[3]);
        var dispatch = Arrays.stream(application.getDeclaredMethods())
                .filter(method -> Arrays.equals(method.getParameterTypes(), new Class<?>[]{Iterable.class, Callable.class})
                        && method.getReturnType() == Iterable.class)
                .findFirst().orElseThrow();
        dispatch.setAccessible(true);
        var producer = Arrays.stream(application.getDeclaredClasses())
                .filter(Iterable.class::isAssignableFrom).findFirst().orElseThrow();
        owner(producer, args[3]);
        var constructor = producer.getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        var input = constructor.newInstance((Object) null);

        var calls = new int[1];
        var eagerValue = Integer.instance(42);
        var lazyValue = Integer.instance(99);
        var projection = new AbstractCallable<Integer>(INTEGER, tuple(OPTIONAL), "shared", (short) -1) {
            @Override public Integer $call$(Object item) {
                calls[0]++;
                if (item == null) return lazyValue;
                demand(((Integer) item).longValue() == 41);
                return eagerValue;
            }
        };
        var eager = (Iterable<?, ?>) dispatch.invoke(null, new Singleton<>(INTEGER, Integer.instance(41)), projection);
        demand(calls[0] == 1 && eager.getClass() == Singleton.class);
        demand(((ReifiedType) eager).$getType$().equals(RESULT));
        var done = finished_.get_();
        var eagerCursor = eager.iterator();
        demand(eagerValue.equals(eagerCursor.next()) && eagerCursor.next() == done && calls[0] == 1);

        var lazy = (Iterable<?, ?>) dispatch.invoke(null, input, projection);
        demand(calls[0] == 1);
        var type = ((ReifiedType) lazy).$getType$();
        demand(type.getKlass() == Iterable.class && type.arguments().getFirst() == ((ReifiedType) lazy.iterator()).$getType$().arguments().getFirst()
                && type.arguments().equals(List.of(INTEGER, TypeDescriptor.klass(Null.class))));
        var cursor = lazy.iterator();
        demand(calls[0] == 1 && lazyValue.equals(cursor.next()) && calls[0] == 2);
        demand(cursor.next() == done && cursor.next() == done && calls[0] == 2);
        for (var typeOwner : List.of(Iterable.class, eager.getClass(), lazy.getClass(), eagerCursor.getClass(), cursor.getClass()))
            owner(typeOwner, args[0]);
        System.out.println("packaged common map slot preserves result descriptors, owners and dispatch timing");
    }

    private static void lazyMap(Consumer consumer, String[] args, boolean sharedEmptyIterable) throws Exception {
        demand(Iterable.class.isAssignableFrom(Singleton.class));
        boolean nativeCompanion;
        try {
            Class.forName("ceylon.language.Iterable$impl", false, Iterable.class.getClassLoader());
            nativeCompanion = true;
        } catch (ClassNotFoundException earlierProfile) {
            nativeCompanion = false;
        }
        demand(Iterable.class.isAssignableFrom(Empty.class) == sharedEmptyIterable
                && Iterable.class.isAssignableFrom(Tuple.class) == nativeCompanion);
        var source = new LazyInput();
        var callback = source.projection();
        descriptor(callback, OPTIONAL);
        var result = consumer.projectLazy(source, callback);
        demand(source.acquisitions() == 0 && source.calls() == 0);
        var type = ((ReifiedType) result).$getType$();
        demand(type.equals(TypeDescriptor.klass(Iterable.class, INTEGER, TypeDescriptor.klass(Null.class))));
        demand(consumer.optionalView(result) == result && ((ReifiedType) consumer.optionalView(result)).$getType$().equals(type));
        var first = consumer.traverse(result);
        var second = result.iterator();
        demand(first != second && source.acquisitions() == 2 && source.calls() == 0);
        demand(((ReifiedType) first).$getType$().equals(TypeDescriptor.klass(BaseIterator.class, INTEGER)));

        var done = finished_.get_();
        demand(((Integer) first.next()).longValue() == 42 && source.calls() == 1 && source.nullCount() == 0);
        demand(((Integer) first.next()).longValue() == 99 && source.calls() == 2 && source.nullCount() == 1);
        demand(((Integer) second.next()).longValue() == 42 && source.calls() == 3 && source.nullCount() == 1);
        demand(first.next() == done && first.next() == done && source.calls() == 3);
        demand(((Integer) second.next()).longValue() == 99 && source.calls() == 4 && source.nullCount() == 2);
        demand(second.next() == done && second.next() == done && source.calls() == 4);

        var failure = new IllegalStateException("original lazy failure");
        var sent = Integer.instance(19);
        var calls = new int[1];
        var throwing = new AbstractCallable<Integer>(INTEGER, tuple(OPTIONAL), "throwing", (short) -1) {
            @Override public Integer $call$(Object value) {
                calls[0]++;
                if (value == null) throw failure;
                return sent;
            }
        };
        var delayed = consumer.projectLazy(source, throwing);
        demand(calls[0] == 0 && source.acquisitions() == 2);
        var cursor = delayed.iterator();
        demand(calls[0] == 0 && source.acquisitions() == 3);
        demand(cursor.next() == sent && calls[0] == 1);
        try {
            cursor.next();
            throw new AssertionError("Expected the callback to fail on the null pull");
        } catch (IllegalStateException caught) {
            demand(caught == failure && calls[0] == 2);
        }
        demand(cursor.next() == done && cursor.next() == done && calls[0] == 2);
        demand(((Integer) consumer.pullLazy(source, callback)).longValue() == 42);
        demand(source.acquisitions() == 4 && source.calls() == 5 && source.nullCount() == 2);

        var inherited = source.transformed(callback);
        demand(source.acquisitions() == 4 && source.calls() == 5);
        var implicit = inherited.iterator();
        demand(source.acquisitions() == 5 && source.calls() == 5);
        demand(((Integer) implicit.next()).longValue() == 42 && source.calls() == 6);
        demand(((Integer) implicit.next()).longValue() == 99 && source.calls() == 7 && source.nullCount() == 3);
        demand(implicit.next() == done && implicit.next() == done && source.calls() == 7);
        for (var owner : List.of(Iterable.class, result.getClass(), first.getClass()))
            owner(owner, args[0]);
        owner(source.getClass(), args[1]);
        owner(source.iterator().getClass(), args[1]);
        System.out.println("lazy map 41 and null to 42 and 99, independent cursors and delayed failure");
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
        if (!condition) throw new AssertionError("Map witness failed");
    }
}
