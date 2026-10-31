import java.math.BigInteger;
import java.nio.file.*;
import java.util.*;
import demo.Lines;

/** Hand-written Java evidence only; neither a Ceylon compiler nor a legacy-runtime run. */
public class StandaloneProbe {
    static void require(boolean test) { if (!test) throw new AssertionError(); }
    static boolean fits(BigInteger n) { return n.bitLength() < 64; }
    static boolean subtractionFits(long a, long b) {
        try { Math.subtractExact(a, b); return true; }
        catch (ArithmeticException e) { return false; }
    }
    static final StringBuilder trace = new StringBuilder();
    static long endpoint(String name, long n, boolean fail) {
        trace.append(name);
        if (fail) throw new IllegalStateException(name);
        return n;
    }
    static void snapshots(boolean leftFails, boolean rightFails) {
        trace.setLength(0);
        try {
            long first = endpoint("L", 1, leftFails);
            long last = endpoint("R", 3, rightFails);
            long source = last;
            var values = new ArrayList<Long>();
            for (long cursor = first;;) {
                source = 0;
                values.add(cursor);
                if (cursor == last) break;
                cursor += first <= last ? 1 : -1;
            }
            require(source == 0 && values.equals(List.of(1L, 2L, 3L)));
            trace.append("B");
        } catch (IllegalStateException e) { trace.append("!"); }
        require(trace.toString().equals(leftFails ? "L!" : rightFails ? "LR!" : "LRB"));
        System.out.println("SNAPSHOT " + trace);
    }
    static void ranges() {
        long[] points = {Long.MIN_VALUE, Long.MIN_VALUE+1, -Long.MAX_VALUE,
            -3, -2, -1, 0, 1, 2, 3, Long.MAX_VALUE-1, Long.MAX_VALUE};
        int pairs = 0, loops = 0;
        for (long first : points) for (long last : points) {
            BigInteger f = BigInteger.valueOf(first), l = BigInteger.valueOf(last);
            BigInteger distance = l.subtract(f).abs();
            boolean bound = distance.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) <= 0;
            boolean optimizedOffset = subtractionFits(last, first);
            boolean iteratorOffset = subtractionFits(first, last);
            require(optimizedOffset == fits(l.subtract(f)));
            require(iteratorOffset == fits(f.subtract(l)));
            require(bound == (optimizedOffset && iteratorOffset));
            pairs++;
            // Complete only spans of at most seven elements; no huge prefix execution either.
            if (distance.compareTo(BigInteger.valueOf(6)) <= 0) {
                var got = new ArrayList<Long>();
                for (long cursor = first;;) {
                    got.add(cursor);
                    if (cursor == last) break;
                    cursor += first <= last ? 1 : -1;
                }
                var want = new ArrayList<Long>();
                BigInteger step = first <= last ? BigInteger.ONE : BigInteger.ONE.negate();
                for (BigInteger n = f;; n = n.add(step)) {
                    want.add(n.longValueExact()); if (n.equals(l)) break;
                }
                require(got.equals(want)); loops++;
            }
        }
        for (long[] p : new long[][] {{Long.MIN_VALUE,0}, {0,Long.MIN_VALUE},
                {Long.MIN_VALUE,-1}, {Long.MIN_VALUE,Long.MAX_VALUE}}) {
            System.out.println("OFFSETS " + p[0] + ".." + p[1]
                + " optimizedFits=" + subtractionFits(p[1],p[0])
                + " iteratorFits=" + subtractionFits(p[0],p[1]));
        }
        System.out.println("RANGE pairs=" + pairs + " smallLoops=" + loops);
        snapshots(false,false); snapshots(true,false); snapshots(false,true);
    }
    static boolean sequenceAt(int[] text, int[] part, int at) {
        if (at < 0 || at + part.length > text.length) return false;
        for (int i=0; i<part.length; i++) if (text[at+i] != part[i]) return false;
        return true;
    }
    static void strings() {
        String[] texts = {"", "a", "abc", "A", "# comment", "\r\n", "\0", "😀", "a😀b", "é", "e\u0301"};
        int pairs=0;
        for (String text : texts) for (String part : texts) {
            int[] t=text.codePoints().toArray(), p=part.codePoints().toArray();
            require(text.isEmpty() == (t.length==0));
            require(text.startsWith(part) == sequenceAt(t,p,0));
            require(text.endsWith(part) == sequenceAt(t,p,t.length-p.length));
            boolean includes=false;
            for (int i=0; i<=t.length; i++) includes |= sequenceAt(t,p,i);
            require((text.indexOf(part)>=0) == includes); pairs++;
        }
        // Legacy native String branches use raw UTF-16 operations for these cases too.
        require("😀".startsWith("\uD83D"));
        require("😀".endsWith("\uDE00"));
        require("😀".indexOf("\uD83D") == 0);
        require(!"é".equals("e\u0301"));
        require(!"ERROR".startsWith("error"));
        System.out.println("STRING pairs=" + pairs + " extraChecks=5");
    }
    static void application() throws Exception {
        long selected=0;
        while (true) {
            String line=Lines.next();
            if (line==null) break;
            if (line.equals("STOP")) break;
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("ERROR ") && line.indexOf("disk")>=0 && !line.endsWith(" [retry]")) {
                Lines.write(line); selected++;
            }
        }
        require(selected==1 && Lines.count()==7);
        require(Files.readString(Path.of("report.txt")).equals("ERROR disk full\n"));
        System.out.println("selected: " + selected);
        System.out.println("reads: " + Lines.count());
    }
    public static void main(String[] args) throws Exception {
        ranges(); strings(); application(); System.out.println("PASS standalone controls");
    }
}
