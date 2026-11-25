import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Sequence;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import consumer.Consumer;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Producer;

public final class OptionalSingletonObserver {
    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        var integer = TypeDescriptor.klass(Integer.class);
        var nil = TypeDescriptor.klass(Null.class);
        var optional = TypeDescriptor.union(integer, nil);
        var reversed = TypeDescriptor.union(nil, integer);
        require(nil.getKlass() == Null.class && nil.arguments().isEmpty() && Modifier.isAbstract(Null.class.getModifiers()),
                "language Null has its own nominal class");
        require(optional.equals(reversed) && reversed.equals(optional) && optional.hashCode() == reversed.hashCode()
                && !optional.equals(integer) && !integer.equals(optional)
                && Set.of(optional.getMembers()).equals(Set.of(integer, nil)), "optional equality and alternatives");
        TypeDescriptor[] members = optional.getMembers();
        members[0] = nil;
        require(optional.equals(reversed), "defensive alternatives");

        var produce = new Producer();
        var consume = new Consumer();
        var box = Integer.instance(42L);
        var absent = produce.make(null);
        var present = produce.make(box);
        var explicitPresent = produce.explicitPresent(42);
        var definite = produce.widenDefinite(42);
        var direct = new Singleton<>(reversed, box);
        var empty = empty_.get_();
        var absentSequence = consume.widen(absent);
        var presentSequence = consume.widen(present);
        require(consume.size(absentSequence) == 1 && consume.size(presentSequence) == 1
                && consume.first(absentSequence) == null && consume.first(presentSequence) == box
                && present.getFirst() == box && present.get(0) == box && consume.at(consume.sequential(presentSequence), 0) == box
                && consume.at(consume.sequential(absentSequence), 0) == null && present.get(-1) == null && present.get(1) == null
                && consume.rest(absent) == empty && consume.rest(present) == empty, "size, identity and canonical rest");
        for (var value : List.of(absent, present, explicitPresent, direct))
            require(element(value, Singleton.class).equals(optional), "checked optional Singleton argument");
        require(explicitPresent.getFirst().longValue() == 42L && element(definite, Singleton.class).equals(integer),
                "explicit optional construction and definite widening preserve distinct descriptors");
        require(element(direct, Singleton.class) == reversed, "constructor retains the supplied descriptor");

        var one = consume.cursor(absentSequence);
        var two = consume.sequentialCursor(consume.sequential(presentSequence));
        var three = absentSequence.iterator();
        var finished = finished_.get_();
        require(one != two && one != three && one.getClass() == two.getClass(), "independent cursor objects");
        require(consume.pull(one) == null && consume.pull(two) == box && one.next() == finished
                && three.next() == null && one.next() == finished
                && consume.pull(two) == finished && two.next() == finished
                && three.next() == finished && three.next() == finished, "interleaved null, present and finished");
        for (var cursor : List.of(one, two, three, explicitPresent.iterator()))
            require(element((ReifiedType) cursor, BaseIterator.class).equals(optional), "captured optional descriptor");
        require(element((ReifiedType) direct.iterator(), BaseIterator.class) == reversed, "cursor retains descriptor identity");
        var widenedCursor = consume.widenCursor(definite.iterator());
        require(element((ReifiedType) widenedCursor, BaseIterator.class).equals(integer)
                && ((Integer) consume.pull(widenedCursor)).longValue() == 42L && widenedCursor.next() == finished,
                "widened definite cursor retains nominal descriptor");

        var collapsed = consume.widenSequential(produce.collapse(null));
        var presentTuple = consume.widenSequential(produce.collapse(box));
        require(collapsed == empty && collapsed.getSize() == 0 && collapsed.iterator().next() == finished
                && presentTuple.getClass() == Tuple.class && presentTuple.get(0) == box, "original emptyOrSingleton comparison");
        rejects(() -> new Singleton<>(integer, null), "descriptor and matching payload");
        rejects(() -> new Singleton<>(nil, null), "descriptor and matching payload");
        rejects(() -> new Singleton<>(optional, "wrong"), "descriptor and matching payload");
        rejects(() -> TypeDescriptor.klass(Integer.class, nil), "expects 0 descriptor arguments");
        rejects(() -> TypeDescriptor.klass(Singleton.class), "expects 1 descriptor arguments");
        rejects(() -> TypeDescriptor.union(integer, integer), "Only the Integer|Null union descriptor");
        rejects(() -> TypeDescriptor.union(integer, nil, TypeDescriptor.klass(String.class)), "Only the Integer|Null union descriptor");
        try (var foreign = new URLClassLoader(new URL[] {runtime.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            var foreignInteger = TypeDescriptor.klass(foreign.loadClass(Integer.class.getName()));
            var foreignNull = TypeDescriptor.klass(foreign.loadClass(Null.class.getName()));
            require(!foreignInteger.equals(integer) && !foreignNull.equals(nil), "nominal loader identity");
            rejects(() -> TypeDescriptor.union(foreignInteger, nil), "Only the Integer|Null union descriptor");
            rejects(() -> TypeDescriptor.union(integer, foreignNull), "Only the Integer|Null union descriptor");
        }
        for (Class<?> runtimeOwner : List.of(Singleton.class, Sequence.class, Empty.class, Null.class, Iterator.class,
                Integer.class, one.getClass(), finished.getClass(), TypeDescriptor.class))
            require(owner(runtimeOwner).equals(runtime), "defining runtime JAR " + runtimeOwner.getName());
        require(owner(Producer.class).equals(Path.of(args[1]).toRealPath())
                && owner(Consumer.class).equals(Path.of(args[2]).toRealPath()), "independent source-library JARs");
        System.out.println("Integer? null then Finished, present original box, equal union descriptors, empty comparison");
    }

    private static TypeDescriptor element(ReifiedType value, Class<?> owner) {
        var type = value.$getType$();
        require(type.getKlass() == owner && type.arguments().size() == 1, "generic descriptor " + owner.getName());
        return type.arguments().getFirst();
    }

    private static Path owner(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void rejects(Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains(message), "runtime rejection diagnostic");
            return;
        }
        throw new AssertionError("Invalid runtime application succeeded");
    }

    private static void require(boolean valid, String operation) {
        if (!valid) throw new AssertionError(operation);
    }
}
