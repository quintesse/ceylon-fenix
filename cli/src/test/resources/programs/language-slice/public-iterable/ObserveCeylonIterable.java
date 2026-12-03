import bag.Checking;
import bag.Matching;
import ceylon.language.Category;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.finished_;
import passing.Navigation;
import real.OptionalView;
import real.RequiredView;
import real.FalseNonempty;
import real.OverrideView;
import java.nio.file.Path;

public final class ObserveCeylonIterable {
    private static void must(boolean condition,Object message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    public static void main(String[] args) throws Exception {
        var runtime=Path.of(args[0]).toRealPath();
        var producer=Path.of(args[1]).toRealPath();
        var reader=Path.of(args[2]).toRealPath();
        var category=Path.of(args[3]).toRealPath();
        for (var checked:new Class<?>[]{Iterable.class,Iterator.class,Category.class,ceylon.language.AssertionError.class}) {
            must(origin(checked).equals(runtime),checked);
        }
        must(origin(OptionalView.class).equals(producer) && origin(Navigation.class).equals(reader)
            && origin(Checking.class).equals(category), "compilations lost distinct artifact origins");

        var text=new String("雪🦆");
        var nav=new Navigation();
        var optional=new OptionalView(text);
        must(optional.$permitsEmpty() && nav.observed(optional)==null && !nav.misses(optional),
            "first null changed or wrong absence evidence");
        must(nav.terminal(optional)==text && nav.terminal(new OptionalView(null))==null,
            "last loses original nullable payload");
        var left=nav.acquire(optional);
        var right=nav.acquire(optional);
        must(left!=right && nav.direct(left)==null && nav.direct(right)==null,"shared Ceylon cursor or consumed on open");
        must(nav.direct(left)==text && left.next()==finished_.get_() && nav.direct(right)==text
            && right.next()==finished_.get_(),"separate Ceylon cursors lost identity");
        var overrides=new OverrideView(text);
        must(nav.observed(overrides)==text && nav.terminal(overrides)==text && nav.misses(overrides), "Ceylon actual first lost virtual dispatch or empty iteration");
        var nonempty=new RequiredView(text);
        must(!nonempty.$permitsEmpty() && nav.required(nonempty)==text,"checked Nothing failed to propagate");
        var forged=new FalseNonempty();
        must(!forged.$permitsEmpty(),"checked absence erased on ordinary Ceylon producer");
        try { nav.required(forged); throw new java.lang.AssertionError("missing actual assertion"); }
        catch(ceylon.language.AssertionError error) {
            must(error.getMessage().contains("iterator for nonempty iterable must produce at"),error);
        }

        var gate=new Checking();
        var candidate=new Matching(text);
        must(gate.lookup(candidate,new String(text)) && !gate.lookup(candidate,"other"),"Category dispatch lost actual Ceylon behavior");
        Category<String> external = item -> item == text;
        must(gate.lookup(external,text) && !gate.lookup(external,new String(text)),"Category dispatch lost distinct Java behavior");
        System.out.println("separate Ceylon producers and consumers preserve checked Null/Nothing and virtual Category ownership");
    }
}
