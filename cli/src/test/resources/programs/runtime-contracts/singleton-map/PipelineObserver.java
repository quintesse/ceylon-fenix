package ceylon.language;

import ceylon.language.impl.BaseIterator;
import ceylon.language.impl.BaseIterable;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public class PipelineObserver {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor ABSENCE = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor ARGS = TypeDescriptor.klass(Tuple.class, INTEGER, INTEGER,
            TypeDescriptor.klass(Empty.class));

    public static void main(java.lang.String[] args) throws java.lang.Exception {
        var archive = java.nio.file.Path.of(args[0]).toRealPath();
        if (!archive.equals(java.nio.file.Path.of(
                Iterable.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath())) {
            throw new AssertionError("Unexpected Iterable owner");
        }
        Iterable<Integer, Null> input = new BaseIterable<Integer, Null>(INTEGER, ABSENCE) {
            @Override public Iterator<Integer> iterator() {
                return new BaseIterator<Integer>(INTEGER) {
                    private int pulls;

                    @Override public java.lang.Object next() {
                        return switch (++pulls) {
                            case 1 -> Integer.instance(20);
                            case 2 -> finished_.get_();
                            default -> throw new AssertionError("Mapped cursor pulled an exhausted source");
                        };
                    }
                };
            }
        };
        var first = new AbstractCallable<Integer>(INTEGER, ARGS, "first", (short) -1) {
            @Override public Integer $call$(java.lang.Object item) {
                System.out.println("first " + ((Integer) item).longValue());
                return Integer.instance(((Integer) item).longValue() + 1);
            }
        };
        var second = new AbstractCallable<Integer>(INTEGER, ARGS, "second", (short) -1) {
            @Override public Integer $call$(java.lang.Object item) {
                System.out.println("second " + ((Integer) item).longValue());
                return Integer.instance(((Integer) item).longValue() * 2);
            }
        };
        var composed = CheckedPipeline.composed(input, INTEGER, ABSENCE, first, second).iterator();
        var direct = CheckedPipeline.direct(input, INTEGER, ABSENCE, first, second).iterator();
        System.out.println("cursors ready");
        System.out.println(((Integer) composed.next()).longValue());
        System.out.println(((Integer) direct.next()).longValue());
        if (composed.next() != finished_.get_() || direct.next() != finished_.get_()
                || composed.next() != finished_.get_() || direct.next() != finished_.get_()) {
            throw new AssertionError("Expected both cursors to finish after one element");
        }
    }
}
