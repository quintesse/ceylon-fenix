import book.Tape;
import readtext.LineReader;
import ribbon.Ribbon;
import ceylon.language.Iterator;
import ceylon.language.Finished;
import ceylon.language.Null;
import ceylon.language.impl.BaseIterable;
import ceylon.language.finished_;
import ceylon.language.emptyIterator_;
import java.net.URL;
import java.net.URLClassLoader;
import java.lang.reflect.ParameterizedType;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

@SuppressWarnings("unchecked")
public final class ObserveTextIteration {
    static void expect(boolean good, String message) { if (!good) throw new AssertionError(message); }

    private static final class Manual<T> implements Iterator<T> {
        final Object[] returns;
        int reads;
        final RuntimeException fault;
        Manual(RuntimeException fault, Object... returns) {
            this.fault = fault;
            this.returns = returns;
        }
        @Override public Object next() {
            if (reads==returns.length) {reads++; throw fault;}
            return returns[reads++];
        }
    }

    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        var producer = Path.of(args[1]).toRealPath();
        var consumer = Path.of(args[2]).toRealPath();
        for (Class<?> checked : new Class<?>[]{Iterator.class, Finished.class, finished_.class, emptyIterator_.class})
            expect(Path.of(checked.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(runtime),
                "not supplied by the actual iteration archive: "+checked);
        expect(Path.of(Tape.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(producer)
            && Path.of(LineReader.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(consumer),
            "Ceylon-owned producer or consumer lost its separate artifact");
        var receiver = new LineReader();
        var sentinel=finished_.get_();
        var idle=emptyIterator_.get_();
        expect((Object)receiver.empty()==idle && (Object)receiver.empty()==idle, "discarded canonical empty iterator");
        expect(idle.next()==sentinel && idle.next()==sentinel && receiver.ended(receiver.empty())
            && idle.toString().equals("empty.iterator()"),"canonical empty methods");
        var marker=new RuntimeException("same Java producer failure");
        var unicode=new String("雪🦆");
        var boxed=ceylon.language.String.instance(unicode);
        var javaInput=new Manual<ceylon.language.String>(marker,null,boxed,sentinel,sentinel);
        expect(receiver.one(javaInput)==null && javaInput.reads==1,"lost nullable payload or double read");
        expect(receiver.one(javaInput)==boxed && javaInput.reads==2, "text identity or double read");
        expect(receiver.one(javaInput).toString().equals("finished") && javaInput.reads==3 && receiver.ended(javaInput)
            && javaInput.reads==4,"sentinel traversal");
        var failing = new Manual<ceylon.language.String>(marker);
        try {receiver.one(failing); throw new AssertionError("Java producer failure suppressed");}
        catch(RuntimeException failure) {expect(failure==marker && failing.reads==1,"failure identity/order");}
        var empty = new String("");
        var first=new Tape(unicode);
        var second=new Tape(empty);
        expect(!first.advanced() && !second.advanced(), "producer pulled during construction");
        expect(first.next()==null && first.advanced() && second.next()==null && second.advanced(), "shared data cursor");
        expect(((ceylon.language.String) first.next()).toString()==unicode && first.next()==sentinel
            && first.next()==sentinel, "producer identity/end");
        expect(receiver.one(second).toString()==empty && receiver.one(second).toString().equals("finished"), "empty string was confused with null or Finished");
        var ribbon = new Ribbon(unicode);
        Iterator<ceylon.language.String> narrower = ribbon;
        expect(receiver.one(narrower).toString() == unicode && ribbon.direct() == unicode,
            "lost dynamically dispatched covariant result");
        var textType = TypeDescriptor.union(ceylon.language.String.$TypeDescriptor$, Null.$TypeDescriptor$);
        var stock = new BaseIterable<ceylon.language.String, Null>(textType, Null.$TypeDescriptor$) {
            public Iterator<ceylon.language.String> iterator() { return new Tape(unicode); }
        };
        expect(stock.getFirst() == null && ((ceylon.language.String) stock.getLast()).toString() == unicode,
            "historical Iterable consumes Fenix's erased String payloads");
        var unrelated=new Object();
        var generic=new Manual<Object>(marker,null,unrelated,sentinel);
        expect(generic.next()==null && generic.next()==unrelated && generic.next()==sentinel,"generic unrelated identity");
        var satisfied=java.util.Arrays.stream(Tape.class.getGenericInterfaces())
            .filter(t -> t instanceof ParameterizedType p && p.getRawType()==Iterator.class)
            .map(t -> (ParameterizedType)t).findFirst().orElseThrow();
        expect(satisfied.getRawType()==Iterator.class && satisfied.getActualTypeArguments()[0] == ceylon.language.String.class,
            "generic JVM relation was erased from signature: "+satisfied);
        URL[] runtimeUrls = { runtime.toUri().toURL(), Path.of(args[3]).toUri().toURL(), Path.of(args[4]).toUri().toURL() };
        try(var separate = new URLClassLoader(runtimeUrls, ClassLoader.getPlatformClassLoader())) {
            var otherFinished=separate.loadClass("ceylon.language.finished_").getMethod("get_").invoke(null);
            var otherEmpty=separate.loadClass("ceylon.language.emptyIterator_").getMethod("get_").invoke(null);
            expect(otherEmpty!=idle&&otherFinished!=sentinel,"runtime singleton leaked across a defining loader");
        }
        System.out.println("nullable String, Unicode identity and canonical cursor owners across separate artifacts");
    }
}
