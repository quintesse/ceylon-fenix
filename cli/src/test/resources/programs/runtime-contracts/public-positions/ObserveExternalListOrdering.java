import ceylon.language.List;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Singleton;
import ceylon.language.impl.BaseList;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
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
        var textType = TypeDescriptor.klass(ceylon.language.String.class);
        var boxed = ceylon.language.String.instance(text);
        var list = new BaseList<ceylon.language.String>(textType) {
            @Override public ceylon.language.String getFromFirst(long index) {
                events.add("first " + index);
                return boxed;
            }
            @Override public Integer getLastIndex() { return Integer.instance(2); }
            @Override public long getSize() { events.add("size"); return 3; }
            @Override public Iterator<ceylon.language.String> iterator() { throw new AssertionError("unexpected cursor"); }
        };
        Source source=new Source(){
            @Override public List<ceylon.language.String> acquire(){events.add("receiver");if(stage[0]==1)throw failReceiver; return list;}
            @Override public long select(){events.add("index");if(stage[0]==2)throw failIndex;return Long.MAX_VALUE;}
        };
        var consumer=new Locator();
        must(Path.of(consumer.getClass().getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(Path.of(args[0]).toRealPath()), "separately compiled source artifact");
        must(consumer.ordered(source)==boxed,"exact nullable carrier reference");confirm(events,"receiver","index","first "+Long.MAX_VALUE);
        must(consumer.bracket(source)==boxed,"checked bracket virtual reference");confirm(events,"receiver","index","first "+Long.MAX_VALUE);
        stage[0]=1;
        try { consumer.ordered(source);throw new AssertionError("receiver fault missing"); }
        catch(IllegalArgumentException caught){must(caught==failReceiver,caught);}
        confirm(events,"receiver");
        stage[0]=2;
        try { consumer.ordered(source);throw new AssertionError("index fault missing"); }
        catch(IllegalStateException caught){must(caught==failIndex,caught);}
        confirm(events,"receiver","index");
        must(consumer.fromEnd(list,1)==boxed,"checked positional dispatch");confirm(events,"size","first 1");
        must(consumer.latest(list)==boxed,"virtual last position");confirm(events,"size","first 2");
        must(!consumer.available(list,-1),"short circuit negative");confirm(events);
        must(consumer.count(list)==3L,"direct cardinality dispatch");confirm(events,"size");
        var sequence = new Singleton<>(textType, boxed);
        must(consumer.endIndex(sequence) == 0L, "original nonempty lastIndex");
        confirm(events);
        System.out.println("separate Ceylon ordered call preserves authentic boxed index and exact source/index/virtual effects");
    }
}
