import java.util.*;

/** Standalone lowering feasibility only; not emitted from a Ceylon AST. */
public class RangeProbe {
    static List<Long> span(long first, long last) {
        var values = new ArrayList<Long>();
        boolean increasing = last >= first;
        long value = first;
        while (true) {
            values.add(value);
            if (value == last) return values;
            if (values.size() > 10) throw new AssertionError("Unexpected nontermination");
            value += increasing ? 1 : -1;
        }
    }
    public static void main(String[] args) {
        for (long[] ends : List.of(new long[]{1,3}, new long[]{3,1}, new long[]{2,2},
                new long[]{Long.MAX_VALUE-1,Long.MAX_VALUE}, new long[]{Long.MIN_VALUE+1,Long.MIN_VALUE})) {
            var actual = span(ends[0], ends[1]);
            if (actual.getFirst()!=ends[0] || actual.getLast()!=ends[1]
                    || actual.size() != Math.abs(ends[1]-ends[0])+1) throw new AssertionError(actual);
            System.out.println(actual);
        }
    }
}
