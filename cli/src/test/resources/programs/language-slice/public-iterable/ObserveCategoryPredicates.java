import bag.Checking;
import ceylon.language.Category;
import ceylon.language.Iterator;
import ceylon.language.Iterable;
import ceylon.language.finished_;
import java.util.ArrayList;
import java.util.List;

public final class ObserveCategoryPredicates {
    private static void expect(boolean good, List<String> operations) {
        if (!good) throw new AssertionError(operations);
    }

    private static final class Input implements Iterable<String, Void> {
        final String[] items;
        final List<String> operations;
        Input(List<String> operations, String... items) { this.operations=operations; this.items=items; }
        @Override public boolean contains(Object ignored) { throw new AssertionError("unexpected source contains"); }
        @Override public Iterator<String> iterator() {
            operations.add("open");
            return new Iterator<>() {
                int offset;
                @Override public Object next() {
                    operations.add("pull " + offset);
                    return offset==items.length ? finished_.get_() : items[offset++];
                }
            };
        }
    }

    public static void main(String[] args) {
        var seen=new ArrayList<String>();
        var sentinel=new RuntimeException("callback failure");
        var checking=new Checking();
        Category<String> membership = item-> {
            seen.add("membership " + item);
            if (item.equals("throw")) throw sentinel;
            return item.startsWith("y");
        };
        expect(checking.some(membership,new Input(seen,"no","yes","throw"))
            && seen.equals(List.of("open","pull 0","membership no","pull 1","membership yes")),seen);
        seen.clear();
        expect(!checking.all(membership,new Input(seen,"yes","no","throw"))
            && seen.equals(List.of("open","pull 0","membership yes","pull 1","membership no")),seen);
        seen.clear();
        expect(!membership.containsAny(new Input(seen)) && membership.containsEvery(new Input(seen))
            && seen.equals(List.of("open","pull 0","open","pull 0")),seen);
        seen.clear();
        try { membership.containsEvery(new Input(seen,"yes","throw","yes")); throw new AssertionError(); }
        catch (RuntimeException thrown) {
            expect(thrown == sentinel && seen.equals(List.of("open","pull 0","membership yes","pull 1","membership throw")),seen);
        }
        System.out.println("checked Category aggregates preserve virtual membership, pull order and empty identity");
    }
}
