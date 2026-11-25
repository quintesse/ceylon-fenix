import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Sequence;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.emptyOrSingleton_;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import consumer.Consumer;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Producer;

public final class SingletonObserver {
    public static void main(String[] args) throws Exception {
        var box = Integer.instance(42L);
        var integer = TypeDescriptor.klass(Integer.class);
        var consumer = new Consumer();
        var value = new Producer().make(42L);
        var sequence = consumer.widen(value);
        var first = sequence.getFirst();
        var empty = empty_.get_();
        require(value.getClass() == Singleton.class && sequence == value
                && consumer.size(sequence) == 1 && consumer.first(sequence) == 42L
                && sequence.get(0) == first && sequence.getFromFirst(0) == first
                && consumer.at(sequence, 0).longValue() == 42L && consumer.fromFirst(value, 0).longValue() == 42L
                && sequence.get(-1) == null && sequence.get(1) == null
                && consumer.at(sequence, 1) == null && consumer.fromFirst(value, -1) == null
                && consumer.rest(value) == empty && (Object) sequence.getRest() == empty,
                "public Ceylon boundary");

        var direct = new Singleton<>(integer, box);
        require(direct.getFirst() == box && direct.get(0) == box && direct.getFromFirst(0) == box,
                "constructor capture preserves the supplied box");
        require(Singleton.class.getMethod("get", long.class).getDeclaringClass() == ceylon.language.List.class
                && ceylon.language.List.class.getMethod("get", long.class).isDefault(), "checked List.get default");
        require(value.$getType$().getKlass() == Singleton.class && value.$getType$().arguments().equals(List.of(integer))
                && value.$getType$().arguments().getFirst().getKlass() == Integer.class, "Singleton element descriptor");

        var one = consumer.cursor(sequence);
        var two = sequence.iterator();
        var finished = finished_.get_();
        require(one != two && one.getClass() == two.getClass()
                && one.getClass().getName().equals("ceylon.language.Singleton$Cursor"), "independent cursor objects");
        require(consumer.pull(one) == first && one.next() == finished
                && two.next() == first && one.next() == finished
                && consumer.pull(two) == finished && two.next() == finished, "interleaved Ceylon and Java cursor pulls");
        var directCursor = direct.iterator();
        require(directCursor.next() == box && directCursor.next() == finished && directCursor.next() == finished, "direct cursor capture");
        for (var cursor : List.of(one, two, directCursor)) {
            var type = ((ReifiedType) cursor).$getType$();
            require(type.getKlass() == BaseIterator.class && type.arguments().equals(List.of(integer)), "cursor element descriptor");
        }
        require(emptyOrSingleton_.emptyOrSingleton(integer, null) == empty
                && emptyOrSingleton_.emptyOrSingleton(integer, box).getClass() == Tuple.class, "emptyOrSingleton still selects Empty and Tuple");

        rejects(() -> new Singleton<>(integer, "wrong"));
        rejects(() -> new Singleton<>(TypeDescriptor.klass(String.class), box));
        rejects(() -> new Singleton<>(integer, null));
        for (Class<?> runtimeOwner : List.of(Singleton.class, Sequence.class, ceylon.language.List.class, Empty.class,
                Iterator.class, Integer.class, one.getClass(), finished.getClass(), empty.getClass(), TypeDescriptor.class))
            require(owner(runtimeOwner).equals(Path.of(args[0]).toRealPath()), "defining runtime JAR " + runtimeOwner.getName());
        require(owner(Producer.class).equals(Path.of(args[1]).toRealPath())
                && owner(Consumer.class).equals(Path.of(args[2]).toRealPath()), "independent source-library JARs");
        System.out.println("Singleton<Integer> one identical box null bounds Empty two independent cursors Finished");
    }

    private static Path owner(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void rejects(Runnable create) {
        try {
            create.run();
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains("Integer box and its nominal descriptor"), "constructor input diagnostic");
            return;
        }
        throw new AssertionError("Invalid Singleton construction succeeded");
    }

    private static void require(boolean valid, String operation) {
        if (!valid) throw new AssertionError(operation);
    }
}
