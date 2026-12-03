import ceylon.language.Finished;
import ceylon.language.Iterator;
import ceylon.language.finished_;
import ceylon.language.Callable;
import ceylon.language.impl.BaseIterable;
import ceylon.language.impl.BaseIterator;
import cycle.Cycle;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("unchecked")
public final class ObserveCheckedPublicMap {
    private static final Finished END = finished_.get_();
    private static final TypeDescriptor NULL = TypeDescriptor.klass(ceylon.language.Null.class);
    private static final TypeDescriptor TEXT = TypeDescriptor.union(TypeDescriptor.klass(ceylon.language.String.class), NULL);

    private static void expect(boolean good, List<String> operations) {
        if (!good) throw new AssertionError(operations);
    }

    private static final class Input extends BaseIterable<ceylon.language.String,Object> {
        final Object[] items;
        final List<String> operations;
        Input(List<String> operations, Object... items) {
            super(TEXT, NULL);
            this.operations = operations;
            this.items = items;
        }
        @Override public Iterator<ceylon.language.String> iterator() {
            operations.add("open");
            return new BaseIterator<>(TEXT) {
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


    private static Callable<ceylon.language.String> project(List<String> operations, RuntimeException failure) {
        return new AbstractCallable<>(TEXT, TypeDescriptor.NothingType, "String?(String?)", (short) -1) {
            @Override
            public ceylon.language.String $call$(Object argument) {
                var input = (ceylon.language.String) argument;
                operations.add("project " + input);
                if (input != null && input.toString().equals("fault")) throw failure;
                return input == null ? null : ceylon.language.String.instance(">" + input);
            }
        };
    }

    public static void main(String[] args) {
        var seen=new ArrayList<String>();
        var sentinel=new RuntimeException("callback failure");
        var source = new Input(seen, null, ceylon.language.String.instance("雪"), ceylon.language.String.instance("fault"));
        var view = new Cycle().through(source, project(seen, sentinel));
        expect(seen.isEmpty(),seen);
        var left=view.iterator();
        var right=view.iterator();
        expect(left != right && seen.isEmpty(), seen);
        expect(left.next()==null && right.next()==null
            && seen.equals(List.of("open","pull 0","project null","open","pull 0","project null")),seen);
        var a=left.next();
        var b=right.next();
        expect(a.toString().equals(">雪") && b.equals(a) && b != a, seen);
        try { left.next(); throw new AssertionError(); }
        catch (RuntimeException thrown) { expect(thrown == sentinel,seen); }
        expect(left.next()==END && left.next()==END,seen);
        seen.clear();
        var membership = new Input(seen, null, ceylon.language.String.instance("yes"), ceylon.language.String.instance("later"));
        expect(membership.contains(ceylon.language.String.instance("yes")) && seen.equals(List.of("open","pull 0","pull 1")),seen);
        System.out.println("checked public projection calls the actual native Callable and original membership body");
    }
}
