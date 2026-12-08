import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Singleton;
import ceylon.language.impl.BaseList;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import java.util.ArrayList;

public final class ObserveNominalPositions {
    private static void must(boolean condition,Object detail) {if(!condition)throw new AssertionError(detail);}
    private static void trace(ArrayList<String> operations,String... events){
        must(operations.equals(java.util.List.of(events)),operations);
        operations.clear();
    }
    public static void main(String[] args) throws Exception {
        var events=new ArrayList<String>();
        var value=new Object();
        var expected=new Object();
        var error=new IllegalArgumentException("size failure");
        var sizeFails=new boolean[1];
        var actualLast=new boolean[1];
        var type = TypeDescriptor.klass(Object.class);
        var list = new BaseList<Object>(type) {
            @Override public Integer getLastIndex() { return Integer.instance(2); }
            @Override public Object getFromFirst(long index) { events.add("first " + index); return value; }
            @Override public long getSize() {
                events.add("size");
                if (sizeFails[0]) throw error;
                return 3;
            }
            @Override public Object getFromLast(long index) {
                if (!actualLast[0]) return super.getFromLast(index);
                events.add("actual last " + index);
                return expected;
            }
            @Override public Iterator<?> iterator() { throw new AssertionError("unexpected cursor"); }
        };
        must(list.getFirst()==value,"original first reference");trace(events,"first 0");
        must(list.getLast()==value,"original last reference");trace(events,"size","first 2");
        must(list.getFromLast(Long.MIN_VALUE)==value,"original signed wrap");trace(events,"size","first "+(2L-Long.MIN_VALUE));
        must(list.getFromLast(Long.MAX_VALUE)==value,"original signed wrap");trace(events,"size","first "+(2L-Long.MAX_VALUE));
        must(!list.defines(Integer.instance(-1)), "negative index"); trace(events);
        must(!list.defines(Integer.instance(Long.MAX_VALUE)), "positive overflow index"); trace(events, "size");
        must(list.defines(Integer.instance(2)), "existing index"); trace(events, "size");
        must(list.get(Integer.instance(Long.MIN_VALUE)) == value, "exact native position forwarded");
        trace(events, "first " + Long.MIN_VALUE);
        actualLast[0]=true;
        must(list.getLast()==expected,"virtual actual getFromLast override");trace(events,"actual last 0");
        actualLast[0]=false;
        sizeFails[0]=true;
        try { list.getLast(); throw new AssertionError("expected size fault"); }
        catch(IllegalArgumentException caught){must(caught==error,"wrong throwable");}
        trace(events,"size");
        var lastIndex = new Integer[1];
        var indexed = new BaseList<Object>(type) {
            @Override public Integer getLastIndex() { events.add("last index"); return lastIndex[0]; }
            @Override public Object getFromFirst(long index) { throw new AssertionError("unexpected element read"); }
            @Override public Iterator<?> iterator() { throw new AssertionError("unexpected cursor"); }
        };
        must(indexed.getSize()==0L,"exact missing-index size");trace(events,"last index");
        lastIndex[0] = Integer.instance(4);
        must(indexed.getSize()==5L,"exact checked default cardinality");trace(events,"last index");
        lastIndex[0] = Integer.instance(Long.MAX_VALUE);
        must(indexed.getSize()==Long.MIN_VALUE,"signed size addition wraps as original checked Integer");trace(events,"last index");
        var sequence = new Singleton<>(type, value);
        must(!sequence.getEmpty() && sequence.getFirst() == value, "selected real Sequence emptiness and identity");
        System.out.println("original checked List positions retain virtual override, signed offset and exact failure order");
    }
}
