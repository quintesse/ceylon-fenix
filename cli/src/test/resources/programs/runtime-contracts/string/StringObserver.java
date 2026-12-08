import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Iterable;
import ceylon.language.List;
import ceylon.language.OverflowException;
import ceylon.language.Singleton;
import ceylon.language.String;
import ceylon.language.empty_;
import ceylon.language.emptyIterator_;
import ceylon.language.finished_;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

@SuppressWarnings("unchecked")
public final class StringObserver {
    private static final int SUPPLEMENTARY = 0x1F600;

    public static void main(java.lang.String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        var scalar = "A😀";
        var original = String.instance(scalar);
        var copied = new String(original);
        check(copied.value == scalar, "native String construction retained the source value");
        check(copied.$getType$().equals(TypeDescriptor.klass(String.class)), "boxed String descriptor");
        List<Character> list = copied;
        Character boxed = list.get(ceylon.language.Integer.instance(1));
        check(list.getSize() == 2 && boxed.intValue() == SUPPLEMENTARY && list.get(ceylon.language.Integer.instance(2)) == null, "List read and bridge");
        check(boxed.$getType$().equals(TypeDescriptor.klass(Character.class)), "boxed Character descriptor");
        check(list.getRest().get(ceylon.language.Integer.instance(0)).intValue() == SUPPLEMENTARY, "covariant String rest bridge");
        try {
            list.get(ceylon.language.Integer.instance(1L << 31));
            throw new AssertionError("expected index overflow");
        } catch (OverflowException expected) {
            check(origin(expected.getClass()).equals(runtime), "native overflow owner");
        }
        Iterable<Character, Object> traversed = copied;
        var cursor = traversed.iterator();
        check(((Character) cursor.next()).intValue() == 'A' && ((Character) cursor.next()).intValue() == SUPPLEMENTARY,
                "native Iterator code points");
        var end = cursor.next();
        check(end == finished_.get_() && cursor.next() == end, "canonical Finished");
        for (var value : java.util.List.of(copied, boxed, cursor, end)) {
            check(origin(value.getClass()).equals(runtime), "shared owner " + value.getClass());
        }
        Empty empty = empty_.get_();
        check(empty.map(TypeDescriptor.klass(Character.class), null) == (Object) empty, "original empty map refinement");
        check(empty.iterator() == emptyIterator_.get_() && new String((Iterable)empty).getSize() == 0, "canonical empty input");

        var descriptor = TypeDescriptor.klass(Character.class);
        var singleton = new Singleton<>(descriptor, boxed);
        check(singleton.$getType$().equals(TypeDescriptor.klass(Singleton.class, descriptor))
                && singleton.getRest() == (Object) empty, "Singleton descriptor and canonical rest");
        var first = singleton.iterator();
        var second = singleton.iterator();
        check(first != second && first.next() == boxed && first.next() == end
                && second.next() == boxed && second.next() == end, "independent Singleton cursors");
        check(new String(singleton).value.equals("😀"), "native generic constructor cursor path");
        var mismatch = new Singleton<>(descriptor, ceylon.language.Integer.instance(1));
        check(mismatch.getFirst() instanceof ceylon.language.Integer, "upstream retains caller payload");
        check(" x ".equals(String.instance("x").pad(3))
                && "😀x😀".equals(String.instance("x").pad(3, SUPPLEMENTARY)), "native pad slots");
        System.out.println("native String, List, Character, Singleton and canonical traversal");
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean condition, java.lang.String message) {
        if (!condition) throw new AssertionError(message);
    }
}
