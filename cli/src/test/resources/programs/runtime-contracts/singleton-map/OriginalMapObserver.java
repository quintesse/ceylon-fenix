package ceylon.language;

import ceylon.language.impl.BaseIterable;
import ceylon.language.impl.BaseIterator;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class OriginalMapObserver {
    public static void main(java.lang.String[] args) throws java.lang.Exception {
        var archive = Path.of(args[0]).toRealPath();
        for (var owner : java.util.List.of(Iterable.class, Singleton.class, Empty.class, finished_.class)) {
            require(archive.equals(Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()),
                    "upstream owner " + owner.getName());
        }
        require(CheckedOriginalMap.class.getProtectionDomain().getCodeSource().getLocation()
                        .equals(OriginalMapObserver.class.getProtectionDomain().getCodeSource().getLocation()),
                "Fenix-emitted map body owner");
        var integer = TypeDescriptor.klass(Integer.class);
        var absence = TypeDescriptor.klass(Null.class);
        var nullable = TypeDescriptor.union(integer, absence);
        var empty = TypeDescriptor.klass(Empty.class);
        var descriptor = TypeDescriptor.klass(Tuple.class, nullable, nullable, empty);
        int[] callbacks = {0};
        var collecting = new AbstractCallable<Integer>(integer, descriptor, "collecting", (short) -1) {
            @Override public Integer $call$(java.lang.Object item) {
                callbacks[0]++;
                return Integer.instance(item == null ? 42 : ((Integer) item).longValue() + 1);
            }
        };
        var input = new BaseIterable<Integer, Null>(nullable, absence) {
            @Override public Iterator<Integer> iterator() {
                return new BaseIterator<Integer>(nullable) {
                    private int pulls;

                    @Override public java.lang.Object next() {
                        return switch (++pulls) {
                            case 1 -> null;
                            case 2 -> Integer.instance(98);
                            case 3 -> finished_.get_();
                            default -> throw new AssertionError("pull after exhaustion");
                        };
                    }
                };
            }
        };
        var mapped = CheckedOriginalMap.map(input, integer, absence, collecting);
        require(((ReifiedType) mapped).$getType$().equals(
                TypeDescriptor.klass(Iterable.class, integer, TypeDescriptor.klass(Null.class))), "reified result and absence");
        var first = mapped.iterator();
        var second = mapped.iterator();
        require(callbacks[0] == 0, "lazy construction and cursor acquisition");
        require(((Integer) first.next()).longValue() == 42 && ((Integer) first.next()).longValue() == 99,
                "original comprehension maps both nullable and nonnull items");
        require(first.next() == finished_.get_() && first.next() == finished_.get_(), "sticky exhaustion");
        require(((Integer) second.next()).longValue() == 42 && callbacks[0] == 3, "independent cursors");
        var failure = new IllegalStateException("callback failure");
        var raising = new AbstractCallable<Integer>(integer, descriptor, "raising", (short) -1) {
            @Override public Integer $call$(java.lang.Object item) {
                throw failure;
            }
        };
        var failingCursor = CheckedOriginalMap.map(input, integer, absence, raising).iterator();
        try {
            failingCursor.next();
            throw new java.lang.AssertionError("Expected callback failure on first pull");
        } catch (IllegalStateException actual) {
            require(actual == failure, "delayed callback failure identity");
        }
        var one = new Singleton<Integer>(nullable, null);
        Iterable<Integer, ?> widened = one;
        var eager = widened.map(integer, collecting);
        require(eager instanceof Singleton<?> && callbacks[0] == 4, "covariant eager override");
        require(((Integer) eager.iterator().next()).longValue() == 42 && callbacks[0] == 4, "eager result reuse");
        var canonicalEmpty = empty_.get_();
        require(canonicalEmpty.map(integer, collecting) == (java.lang.Object) canonicalEmpty && callbacks[0] == 4,
                "Empty refinement preserves its canonical value");
        System.out.println("checked original Iterable.map and upstream Singleton and Empty refinements");
    }

    private static void require(boolean condition, java.lang.String message) {
        if (!condition) throw new AssertionError(message);
    }
}
