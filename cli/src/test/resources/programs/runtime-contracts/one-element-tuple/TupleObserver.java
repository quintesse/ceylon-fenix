import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Sequence;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import consumer.Consumer;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Producer;

public class TupleObserver {
    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]);
        var producer = new Producer();
        var consumer = new Consumer();
        var tuple = producer.create(42);
        var payload = tuple.getFirst();
        var first = consumer.cursor(tuple);
        var second = consumer.cursor(tuple);
        check(consumer.size(tuple) == 1 && consumer.first(tuple) == 42 && payload.longValue() == 42,
                "public size and first");
        check(consumer.at(tuple, 0) == payload && consumer.at(tuple, -1) == null
                && consumer.at(tuple, 1) == null && consumer.at(tuple, Long.MAX_VALUE) == null, "public indexed identity and bounds");
        check(consumer.rest(tuple) == empty_.get_(), "canonical rest through consumer");
        check(first != second && consumer.pull(first) == payload && consumer.pull(second) == payload
                && consumer.pull(first) == finished_.get_() && consumer.pull(first) == finished_.get_()
                && consumer.pull(second) == finished_.get_() && consumer.pull(second) == finished_.get_(), "independent public cursors");
        var constructed = producer.construct(43, empty_.get_());
        check(constructed.getFirst().longValue() == 43, "Ceylon explicit native constructor");

        var integerType = TypeDescriptor.klass(Integer.class);
        var characterType = TypeDescriptor.klass(Character.class);
        var emptyType = Empty.$TypeDescriptor$;
        var character = Character.instance(0x1f642);
        var characterTuple = new Tuple<Character, Character, Sequential<Character>>(characterType, characterType, emptyType, character, empty());
        var integerTuple = new Tuple<Integer, Integer, Sequential<Integer>>(integerType, integerType, emptyType, payload, empty());
        observe(tuple, payload, integerType);
        observe(integerTuple, payload, integerType);
        observe(characterTuple, character, characterType);
        var doubleton = new Tuple<>(integerType, integerType, integerTuple.$getType$(), payload, integerTuple);
        check(doubleton.getSize() == 2 && doubleton.getFirst() == payload && doubleton.getRest().getSize() == 1
                && doubleton.getRest().getFromFirst(0) == payload,
                "explicit runtime Tuple accepts a nonempty rest");

        for (var owner : List.of(Tuple.class, Sequence.class, Sequential.class, ceylon.language.List.class, Empty.class,
                empty_.class, empty_.get_().iterator().getClass(), Iterator.class, first.getClass(),
                finished_.get_().getClass(), Integer.class, Character.class, TypeDescriptor.class, ReifiedType.class, BaseIterator.class))
            defining(owner, runtime, Tuple.class.getClassLoader());
        defining(Producer.class, Path.of(args[1]), Tuple.class.getClassLoader());
        defining(Consumer.class, Path.of(args[2]), Tuple.class.getClassLoader());
        System.out.println("one same null empty finished Integer Character");
    }

    private static <Element> void observe(Tuple<Element, ?, ?> tuple, Element payload,
            TypeDescriptor element) {
        check(tuple.getSize() == 1 && tuple.getFirst() == payload && tuple.get(Integer.instance(0)) == payload
                && tuple.get(Integer.instance(-1)) == null && tuple.get(Integer.instance(Long.MAX_VALUE)) == null && tuple.getRest() == empty_.get_(), "native tuple slots");
        var type = (TypeDescriptor.Class) tuple.$getType$();
        var arguments = type.getTypeArguments();
        check(type.getKlass() == Tuple.class && arguments[1].equals(element)
                && arguments[2].equals(TypeDescriptor.klass(empty_.class))
                && org.eclipse.ceylon.compiler.java.Util.isReified(tuple, TypeDescriptor.tuple(false, false, -1, element)),
                "ordered Tuple descriptor");
        var one = tuple.iterator();
        var two = tuple.iterator();
        check(one != two, "native cursors");
        for (var cursor : List.of(one, two)) {
            check(org.eclipse.ceylon.compiler.java.Util.isReified(cursor, TypeDescriptor.klass(Iterator.class, element)),
                    "reified cursor element");
            check(cursor.next() == payload && cursor.next() == finished_.get_() && cursor.next() == finished_.get_(), "cursor values");
        }
    }

    private static void defining(Class<?> owner, Path expected, ClassLoader loader) throws Exception {
        check(owner.getClassLoader() == loader && Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI())
                .toRealPath().equals(expected.toRealPath()), "defining product for " + owner.getName());
    }

    @SuppressWarnings("unchecked")
    private static <E> Sequential<E> empty() { return (Sequential<E>) (Sequential<?>) empty_.get_(); }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
