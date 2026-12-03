import ceylon.language.List;
import ceylon.language.Sequence;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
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
        var list=(List<?>)Proxy.newProxyInstance(List.class.getClassLoader(),new Class<?>[]{List.class},(receiver,slot,params)->{
            var name=slot.getName();
            if(name.equals("getFromFirst")) {events.add("first "+params[0]);return value;}
            if(name.equals("getFromLast")&&actualLast[0]) {events.add("actual last "+params[0]);return expected;}
            if(name.equals("getSize")) {events.add("size");if(sizeFails[0]) throw error;return 3L;}
            if(name.equals("iterator")) throw new AssertionError("original positional default opened a cursor");
            return InvocationHandler.invokeDefault(receiver,slot,params);
        });
        must(list.getFirst()==value,"original first reference");trace(events,"first 0");
        must(list.getLast()==value,"original last reference");trace(events,"size","first 2");
        must(list.getFromLast(Long.MIN_VALUE)==value,"original signed wrap");trace(events,"size","first "+(2L-Long.MIN_VALUE));
        must(list.getFromLast(Long.MAX_VALUE)==value,"original signed wrap");trace(events,"size","first "+(2L-Long.MAX_VALUE));
        var defines=List.class.getMethod("defines",Long.class);
        must(defines.invoke(list,-1L).equals(false),"negative index");trace(events);
        must(defines.invoke(list,Long.MAX_VALUE).equals(false),"positive overflow index");trace(events,"size");
        must(defines.invoke(list,2L).equals(true),"existing index");trace(events,"size");
        var get=List.class.getMethod("get",Long.class);
        must(get.invoke(list,Long.MIN_VALUE)==value,"exact native position forwarded");trace(events,"first "+Long.MIN_VALUE);
        actualLast[0]=true;
        must(list.getLast()==expected,"virtual actual getFromLast override");trace(events,"actual last 0");
        actualLast[0]=false;
        sizeFails[0]=true;
        try { list.getLast(); throw new AssertionError("expected size fault"); }
        catch(IllegalArgumentException caught){must(caught==error,"wrong throwable");}
        trace(events,"size");
        var lastIndex=new Long[1];
        var indexed=(List<?>)Proxy.newProxyInstance(List.class.getClassLoader(),new Class<?>[]{List.class},(receiver,slot,params)->{
            if(slot.getName().equals("getLastIndex")){events.add("last index");return lastIndex[0];}
            if(slot.getName().equals("iterator")) throw new AssertionError("size unnecessarily opened a cursor");
            return InvocationHandler.invokeDefault(receiver,slot,params);
        });
        must(indexed.getSize()==0L,"exact missing-index size");trace(events,"last index");
        lastIndex[0]=4L;
        must(indexed.getSize()==5L,"exact checked default cardinality");trace(events,"last index");
        lastIndex[0]=Long.MAX_VALUE;
        must(indexed.getSize()==Long.MIN_VALUE,"signed size addition wraps as original checked Integer");trace(events,"last index");
        var sequence=(Sequence<?>)Proxy.newProxyInstance(Sequence.class.getClassLoader(),new Class<?>[]{Sequence.class},(receiver,slot,params)->{
            if(slot.getName().equals("iterator")) throw new AssertionError("nonempty Sequence asked to open iterator");
            return InvocationHandler.invokeDefault(receiver,slot,params);
        });
        must(!sequence.getEmpty()&&!sequence.$permitsEmpty(),"selected real Sequence emptiness and absence");
        System.out.println("original checked List positions retain virtual override, signed offset and exact failure order");
    }
}
