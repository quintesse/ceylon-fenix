import ceylon.language.Array;
import ceylon.language.AssertionError;
import ceylon.language.Character;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Tuple;
import ceylon.language.finished_;
import consumer.ViewCalls;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class IterableViewActuals {
    private static final TypeDescriptor INTEGER = Integer.$TypeDescriptor$;
    private static final TypeDescriptor NULLABLE = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);
    private static final TypeDescriptor CHARACTER = Character.$TypeDescriptor$;

    public static void main(java.lang.String[] args) throws Exception {
        verify();
        System.out.println("checked Iterable views");
    }

    public static void verify() throws Exception {
        var calls = new ViewCalls();
        var array = new Array<Integer>(NULLABLE, 4, null);
        var first = Integer.instance(137);
        var last = Integer.instance(291);
        array.set(0,first);
        array.set(2,last);
        var index = calls.indexedItems(array);
        var pair = calls.pairs(array);
        require(pair.getSize() == 3 && !pair.getEmpty(), "paired uses the source size");
        var indices = index.iterator();
        var e0 = (ceylon.language.Entry<?,?>) indices.next();
        var e1 = (ceylon.language.Entry<?,?>) indices.next();
        require(((Integer)e0.getKey()).longValue()==0 && e0.getItem()==first
                && ((Integer)e1.getKey()).longValue()==1 && e1.getItem()==null,"indexed keeps identities and nullable items");
        require(((ceylon.language.Entry<?,?>)index.iterator().next()).getItem()==first,"indexed fresh state");
        require(descriptor(index).arguments().getFirst().arguments().equals(List.of(INTEGER,NULLABLE)),"indexed element descriptor");
        var pairs = pair.iterator();
        var t0 = (Tuple<?,?,?>) pairs.next();
        var t1 = (Tuple<?,?,?>) pairs.next();
        require(t0.getFromFirst(0)==first && t0.getFromFirst(1)==null && t1.getFromFirst(0)==null && t1.getFromFirst(1)==last,
                "paired uses real overlapping tuples");
        var pairType = descriptor(pair).arguments().getFirst();
        require(pairType.getKlass()==Tuple.class && pairType.arguments().get(1).equals(NULLABLE)
                && pairType.arguments().getLast().arguments().get(1).equals(NULLABLE), "paired descriptor keeps both positions");
        require(descriptor(t0).arguments().get(1).equals(INTEGER)
                && descriptor(t0).arguments().getLast().arguments().get(1).equals(Null.$TypeDescriptor$), "actual pair descriptor reflects values");
        var stream = calls.interposed(array);
        require(values(stream).equals(List.of("137","x","null","x","291","x","null")),"interpose default and nullable data");
        require(values(calls.explicitInterposed(array, 2)).equals(List.of("137","null","x","291","null")), "interpose written stride");
        require(stream.getSize()==7 && stream.getFirst()==first && stream.getLast()==null && !stream.getEmpty(), "interpose refinements");
        require(calls.indexedHead(array)==first && calls.pairedHead(array)==first && calls.interposedHead(array)=='x',
                "separate typed Entry, Tuple and union traversal");
        require(calls.pairedEndpoint(array)==null && calls.pairedEndpoint(new Array<Integer>(NULLABLE, 1, null)).longValue()==-2,
                "optional Tuple endpoint keeps a present pair's nullable position distinct from an absent pair");
        require(descriptor(stream).arguments().getFirst().containsNull(), "interpose union retains nullable Element");
        var nullInterposed = calls.nullInterposed(array);
        require(values(nullInterposed).equals(List.of("137","null","null","null","291","null","null"))
                && descriptor(nullInterposed).arguments().getFirst().equals(NULLABLE), "null is an interposed value, not Finished");
        require(calls.stride(array,1)==array && values(calls.stride(array,2)).equals(List.of("137","291")),"native stride identity");

        var chars = new Array<Character>(CHARACTER,4,Character.instance('a'));
        var saved = chars.skip(1).take(2);
        var spaced = chars.by(2);
        require(saved.getClass().getName().equals("ceylon.language.Array$ArrayIterable"),"original nested Array view");
        chars.set(1,Character.instance(0x1f680));
        chars.set(2,Character.instance('z'));
        require(new ceylon.language.String(saved).toString().equals("🚀z"), "live offset code-point slice");
        require(calls.asText(chars,1).equals("🚀za") && calls.prefixText(chars,3).equals("a🚀z"),"separate String slice callers");
        require(calls.stridedText(chars,2).equals("az") && new ceylon.language.String(spaced).toString().equals("az"),"non-unit-stride fallback");
        require(calls.prefixText(chars,0).isEmpty(),"empty native view");
        var program = java.lang.Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var ordinary = java.util.Arrays.stream(program.getDeclaredMethods())
                .filter(method -> method.getReturnType() == java.lang.String.class
                        && java.util.Arrays.equals(method.getParameterTypes(), new java.lang.Class<?>[] { Array.class, Array.class }))
                .findFirst().orElseThrow();
        ordinary.setAccessible(true);
        require(ordinary.invoke(null, array, chars).equals("2505|🚀za|az"), "ordinary view calls and both String constructor routes");

        var nativeText = ceylon.language.String.instance("🚀ab");
        require(new ceylon.language.String(nativeText).toString().equals("🚀ab"),"String copy branch");
        require(nativeText.getFirst().intValue()==0x1f680 && nativeText.getLast().intValue()=='b',"original String endpoints");
        require(values(nativeText.by(2)).equals(List.of("🚀","b")),"native String stride companion");
        var nativeTuple = Tuple.pair(INTEGER,INTEGER,first,last);
        require(nativeTuple.getLast()==last && values(nativeTuple.by(2)).equals(List.of("137")),"native Tuple stride and last");
        try { calls.stride(array,0); throw new java.lang.AssertionError("native invalid step"); }
        catch (AssertionError expected) { require(expected.getMessage().contains("greater than zero"), "checked native step failure"); }
        try { calls.stride(array,Long.MAX_VALUE); throw new java.lang.AssertionError("native step conversion"); }
        catch (ceylon.language.OverflowException expected) {}

        var raw = new Source(1,2,3,4,5) {
            @Override public java.lang.String toString() { return "source"; }
        };
        require(calls.strideExact(raw,1)==raw && raw.events.isEmpty(),"checked stride identity without acquiring cursor");
        var nativeStride = calls.strideExact(raw,2);
        require(raw.events.isEmpty() && descriptor(nativeStride).arguments().equals(List.of(INTEGER,TypeDescriptor.NothingType)),
                "checked raw receiver's Element and Absent survive scope");
        require(nativeStride.toString().equals("(source).by(2)"), "original stride view string");
        var next = nativeStride.iterator();
        require(next.toString().equals("(source).by(2).iterator()"), "original stride cursor string");
        require(raw.events.equals(List.of("open")), "by acquires one fresh cursor");
        require(((Integer)next.next()).longValue()==1 && raw.events.equals(List.of("open","1","2")), "by saves a pull and discards in order");
        require(((Integer)next.next()).longValue()==3 && ((Integer)next.next()).longValue()==5 && next.next()==finished_.get_(),
                "by preserves the final short block");
        var lying = new Source();
        try { calls.firstNonempty(lying); throw new java.lang.AssertionError("lying nonempty input"); }
        catch (AssertionError expected) { require(expected.getMessage().replaceAll("\\s+", " ").contains("at least one element"),"first checks actual absence"); }
        var unstable = new Source(7,13) {
            @Override public Integer getFirst() { events.add("virtual first"); return Integer.instance(199); }
        };
        require(calls.lastNonempty(unstable)==13 && unstable.events.equals(List.of("virtual first","open","7","13","finished")),
                "last calls virtual first then traverses with a fresh cursor");
        Iterable<Integer,Null> nullable = () -> new Iterator<>() {
            private boolean first = true;
            @Override public Object next() {
                if (!first) return finished_.get_();
                first = false;
                return null;
            }
        };
        require(calls.optionalFirst(nullable)==null && calls.optionalLast(nullable)==null,"present null is data");
        var emptyOpens = new int[] { 0 };
        Iterable<Integer,Null> empty = () -> { emptyOpens[0]++; return finished_::get_; };
        var savedEmptyView = calls.nullableInterposed(empty);
        require(emptyOpens[0] == 0 && savedEmptyView.getFirst() == null && savedEmptyView.getLast() == null
                && emptyOpens[0] == 3, "stored interpose endpoints retain outer absence and acquisition order");
        var savedLyingView = calls.requiredInterposed(lying);
        for (var read : List.<java.util.function.Supplier<Object>>of(savedLyingView::getFirst, savedLyingView::getLast)) {
            try { read.get(); throw new java.lang.AssertionError("lying nonempty interpose input"); }
            catch (AssertionError expected) { require(expected.getMessage().replaceAll("\\s+", " ").contains("at least one element"), "stored interpose keeps the outer Nothing assertion"); }
        }
        var refined = new Source() {
            @Override public Integer getFirst() { events.add("virtual first"); return first; }
            @Override public Integer getLast() { events.add("virtual last"); return last; }
        };
        var savedRefinement = calls.requiredInterposed(refined);
        require(savedRefinement.getFirst() == first && savedRefinement.getLast() == last
                && refined.events.equals(List.of("virtual first", "virtual last")), "stored interpose preserves the original outer virtual receiver");
    }

    private static TypeDescriptor descriptor(Object value) { return ((ReifiedType)value).$getType$(); }
    private static List<java.lang.String> values(Iterable<?,?> source) {
        var output = new ArrayList<java.lang.String>();
        var cursor = source.iterator();
        for (Object item; (item = cursor.next()) != finished_.get_();) {
            if (item instanceof Integer i) output.add(java.lang.Long.toString(i.longValue()));
            else if (item instanceof Character c) output.add(new java.lang.String(java.lang.Character.toChars(c.intValue())));
            else output.add(java.lang.String.valueOf(item));
        }
        return output;
    }
    private static void require(boolean condition, java.lang.String detail) {
        if (!condition) throw new java.lang.AssertionError(detail);
    }

    private static class Source implements Iterable<Integer,Void> {
        final List<java.lang.String> events = new ArrayList<>();
        private final int[] values;

        Source(int... values) { this.values = values.clone(); }

        @Override public Iterator<Integer> iterator() {
            events.add("open");
            return new Iterator<>() {
                private int index;
                @Override public Object next() {
                    if (index == values.length) {
                        events.add("finished");
                        return finished_.get_();
                    }
                    var value = values[index++];
                    events.add(java.lang.Integer.toString(value));
                    return Integer.instance(value);
                }
            };
        }
    }
}
