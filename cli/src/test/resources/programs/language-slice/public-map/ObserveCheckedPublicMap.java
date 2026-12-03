import ceylon.language.Finished;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.finished_;
import ceylon.language.Callable;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public final class ObserveCheckedPublicMap {
    private static final Finished END=finished_.get_();

    private static void expect(boolean good, List<String> operations) {
        if (!good) throw new AssertionError(operations);
    }

    private static final class Input implements Iterable<String,Void> {
        final Object[] items;
        final List<String> operations;
        Input(List<String> operations, Object... items) { this.operations=operations; this.items=items; }
        @Override public boolean $permitsEmpty() { return false; }
        @Override public Iterator<String> iterator() {
            operations.add("open");
            return new Iterator<>() {
                int offset;
                @Override public Object next() {
                    operations.add("pull " + offset);
                    if (offset==items.length) return END;
                    Object item=items[offset++];
                    if (item instanceof RuntimeException err) throw err;
                    return item;
                }
            };
        }
    }


    @SuppressWarnings("unchecked")
    private static Callable<String> project(List<String> operations, RuntimeException failure) {
        return (Callable<String>) Proxy.newProxyInstance(Callable.class.getClassLoader(), new Class<?>[]{Callable.class},
                (receiver, method, parameters) -> {
                    expect(method.getDeclaringClass() == Callable.class && method.getName().equals("$call$"), operations);
                    Object input = parameters[0];
                    operations.add("project " + input);
                    if ("fault".equals(input)) throw failure;
                    return input == null ? null : new String(">" + input);
                });
    }

    public static void main(String[] args) {
        var seen=new ArrayList<String>();
        var sentinel=new RuntimeException("callback failure");
        var source=new Input(seen,null,"雪","fault");
        var view=source.map(project(seen,sentinel));
        expect(seen.isEmpty(),seen);
        var left=view.iterator();
        var right=view.iterator();
        expect(left!=right && seen.equals(List.of("open","open")),seen);
        expect(left.next()==null && right.next()==null
            && seen.equals(List.of("open","open","pull 0","project null","pull 0","project null")),seen);
        var a=left.next();
        var b=right.next();
        expect(a.equals(">雪") && b.equals(a) && b!=a,seen);
        try { left.next(); throw new AssertionError(); }
        catch (RuntimeException thrown) { expect(thrown == sentinel,seen); }
        expect(left.next()==END && left.next()==END,seen);
        expect(!view.$permitsEmpty(),seen);
        seen.clear();
        var membership=new Input(seen,null,"yes","later");
        expect(membership.contains(new String("yes")) && seen.equals(List.of("open","pull 0","pull 1")),seen);
        System.out.println("checked public projection calls the actual native Callable and original membership body");
    }
}
