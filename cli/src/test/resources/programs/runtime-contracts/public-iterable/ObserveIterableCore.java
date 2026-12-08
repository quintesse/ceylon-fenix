import ceylon.language.Category;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@SuppressWarnings("unchecked")
public final class ObserveIterableCore {
    static final Object FINISHED = finished_.get_();

    static void expect(boolean good, Object detail) {
        if (!good) throw new AssertionError(detail);
    }

    static class Trace<T,A> extends BaseIterable<T,A> {
        final List<String> operations = new ArrayList<>();
        private final List<Object[]> scripts;
        private int opened;

        Trace(boolean acceptsAbsence, Object[]... scripts) {
            super(ceylon.language.Anything.$TypeDescriptor$,
                    acceptsAbsence ? ceylon.language.Null.$TypeDescriptor$ : TypeDescriptor.NothingType);
            this.scripts = Arrays.asList(scripts);
        }

        @Override public Iterator<T> iterator() {
            int id=opened++;
            operations.add("open " + id);
            var attempt=scripts.get(id);
            if (attempt.length==1 && attempt[0] instanceof Opening fault) throw fault.problem();
            return new Iterator<T>() {
                private int step;
                @Override public Object next() {
                    operations.add("pull " + id + ":" + step);
                    var item=attempt[step++];
                    if (item instanceof RuntimeException fault) throw fault;
                    return item;
                }
            };
        }

        @Override public boolean contains(Object element) {
            operations.add("contains " + element);
            return element instanceof String text && text.equals("allowed");
        }
    }

    record Opening(RuntimeException problem) {}
    static Object[] steps(Object... returned) { return returned; }

    public static void main(String[] args) throws Exception {
        var unicode = new String("雪🦆");
        var tail = new Object();
        var nullableFirst=new Trace<String,Void>(false,steps(null,unicode,FINISHED));
        expect(nullableFirst.getFirst()==null && nullableFirst.operations.equals(List.of("open 0","pull 0:0")),nullableFirst.operations);
        var absentFirst=new Trace<String,Void>(true,steps(FINISHED));
        expect(absentFirst.getFirst()==null && absentFirst.operations.equals(List.of("open 0","pull 0:0")),absentFirst.operations);
        var empty=new Trace<String,Void>(false,steps(FINISHED),steps(null,FINISHED));
        expect(empty.getEmpty() && !empty.getEmpty()
            && empty.operations.equals(List.of("open 0","pull 0:0","open 1","pull 1:0")),empty.operations);
        var forged=new Trace<String,Void>(false,steps(FINISHED));
        try {
            forged.getLast();
            throw new java.lang.AssertionError("missing first assertion");
        } catch(ceylon.language.AssertionError expected) {
            expect(expected.getMessage().contains("iterator for nonempty iterable must produce at"),expected);
        }
        expect(forged.operations.equals(List.of("open 0","pull 0:0")),forged.operations);

        var plain=new Trace<Object,Void>(false,steps(unicode,FINISHED),steps(unicode,tail,null,FINISHED));
        expect(plain.getLast()==null && plain.operations.equals(List.of("open 0","pull 0:0","open 1","pull 1:0","pull 1:1",
            "pull 1:2","pull 1:3")),plain.operations);
        var overriding=new Trace<Object,Void>(false,steps(FINISHED)) {
            @Override public Object getFirst() {
                operations.add("actual first");
                return unicode;
            }
        };
        expect(overriding.getLast()==unicode && overriding.operations.equals(List.of("actual first","open 0","pull 0:0")),overriding.operations);
        var another=new Trace<Object,Void>(true,steps(FINISHED),steps(FINISHED));
        expect(another.getLast()==null && another.operations.equals(List.of("open 0","pull 0:0","open 1","pull 1:0")),another.operations);
        var hostError=new IllegalStateException("opening");
        var failing=new Trace<String,Void>(true,steps(new Opening(hostError)));
        try { failing.getFirst(); throw new java.lang.AssertionError(); }
        catch(IllegalStateException actual) { expect(actual==hostError,actual); }
        expect(failing.operations.equals(List.of("open 0")),failing.operations);
        var innerError=new IllegalStateException("late pull");
        var later=new Trace<String,Void>(true,steps(unicode),steps(unicode,innerError));
        try { later.getLast(); throw new java.lang.AssertionError(); }
        catch(IllegalStateException actual) { expect(actual==innerError,actual); }
        expect(later.operations.equals(List.of("open 0","pull 0:0","open 1","pull 1:0","pull 1:1")),later.operations);

        Category<Object> category=overriding;
        expect(category.contains("allowed") && !category.contains("blocked"),overriding.operations);
        expect(Iterable.class.getGenericInterfaces()[0].getTypeName().equals("ceylon.language.Category<java.lang.Object>"),
                Iterable.class.getGenericInterfaces()[0]);
        System.out.println("published Category and checked Iterable defaults preserve virtual order, absence, and failure identity");
    }
}
