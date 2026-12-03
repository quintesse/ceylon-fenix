import ceylon.language.List;
import ceylon.language.Sequence;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import shelf.Locator;
import shelf.Source;
public final class ObserveExternalListOrdering {
    private static void must(boolean condition,Object detail){if(!condition)throw new AssertionError(detail);}
    private static void confirm(ArrayList<String> operations,String... events){
        must(operations.equals(java.util.List.of(events)),operations);
        operations.clear();
    }
    public static void main(String[] args) throws Exception {
        var events=new ArrayList<String>();
        var text=new java.lang.String("雪🦆");
        var failReceiver=new IllegalArgumentException("receiver");
        var failIndex=new IllegalStateException("index");
        var stage=new int[1];
        @SuppressWarnings("unchecked")
        var list=(List<String>)Proxy.newProxyInstance(List.class.getClassLoader(),new Class<?>[]{List.class},(receiver,slot,params)->{
            var name=slot.getName();
            if(name.equals("getFromFirst")){events.add("first "+params[0]);return text;}
            if(name.equals("getSize")){events.add("size"); return 3L;}
            if(name.equals("iterator")) throw new AssertionError("unexpected cursor");
            return InvocationHandler.invokeDefault(receiver,slot,params);
        });
        Source source=new Source(){
            @Override public List<String> acquire(){events.add("receiver");if(stage[0]==1)throw failReceiver; return list;}
            @Override public long select(){events.add("index");if(stage[0]==2)throw failIndex;return Long.MAX_VALUE;}
        };
        var consumer=new Locator();
        must(Path.of(consumer.getClass().getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(Path.of(args[0]).toRealPath()), "separately compiled source artifact");
        must(consumer.ordered(source)==text,"exact nullable carrier reference");confirm(events,"receiver","index","first "+Long.MAX_VALUE);
        must(consumer.bracket(source)==text,"checked bracket virtual reference");confirm(events,"receiver","index","first "+Long.MAX_VALUE);
        stage[0]=1;
        try { consumer.ordered(source);throw new AssertionError("receiver fault missing"); }
        catch(IllegalArgumentException caught){must(caught==failReceiver,caught);}
        confirm(events,"receiver");
        stage[0]=2;
        try { consumer.ordered(source);throw new AssertionError("index fault missing"); }
        catch(IllegalStateException caught){must(caught==failIndex,caught);}
        confirm(events,"receiver","index");
        must(consumer.fromEnd(list,1)==text,"checked positional dispatch");confirm(events,"size","first 1");
        must(consumer.latest(list)==text,"virtual last position");confirm(events,"size","first 2");
        must(!consumer.available(list,-1),"short circuit negative");confirm(events);
        must(consumer.count(list)==3L,"direct cardinality dispatch");confirm(events,"size");
        @SuppressWarnings("unchecked")
        var sequence = (Sequence<String>) Proxy.newProxyInstance(Sequence.class.getClassLoader(),
                new Class<?>[] { Sequence.class }, (receiver, slot, operands) -> {
                    if (slot.getName().equals("getSize")) {
                        events.add("nonempty size");
                        return 5L;
                    }
                    return InvocationHandler.invokeDefault(receiver, slot, operands);
                });
        must(consumer.endIndex(sequence) == 4L, "original nonempty lastIndex");confirm(events,"nonempty size");
        System.out.println("separate Ceylon ordered call preserves authentic boxed index and exact source/index/virtual effects");
    }
}
