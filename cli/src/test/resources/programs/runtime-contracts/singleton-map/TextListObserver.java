import ceylon.language.Anything;
import ceylon.language.Boolean;
import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Iterator;
import ceylon.language.List;
import ceylon.language.List$impl;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.everyPair_;
import ceylon.language.finished_;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

final class TextListObserver {
    private static final Character SMILE = Character.instance(0x1f600);
    private static final Character LETTER = Character.instance('A');
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor ANYTHING = TypeDescriptor.klass(Anything.class);

    public static void main(String[] args) throws Exception {
        SingletonMapObserver.verify(args, true);
        verifyPrefix(Path.of(args[0]).toRealPath());
        System.out.println("native text and original List prefix retain boxed owners, size guard and pair order");
    }

    private static void verifyPrefix(Path runtime) throws Exception {
        var text = ceylon.language.String.instance("😀A");
        var boxedPrefix = ceylon.language.String.instance("😀");
        List<Character> prefix = new Singleton<>(CHARACTER, SMILE);
        check(text.startsWith(boxedPrefix) && !text.startsWith(ceylon.language.String.instance("😀B")), "native String branch");
        check(text.startsWith(prefix) && !ceylon.language.String.instance("A😀").startsWith(prefix), "non-String Character list");
        check(text.startsWith(empty_.get_()) && !ceylon.language.String.instance("").startsWith(prefix), "empty and long list");

        var trace = new ArrayList<String>();
        var longPrefix = new ObservedList<>(trace, "right", java.util.List.of(SMILE, LETTER));
        check(!boxedPrefix.startsWith(longPrefix), "supplementary size guard counts code points");
        expect(trace, "right size");
        var start = new ObservedList<>(trace, "right", java.util.List.of(SMILE));
        check(text.startsWith(start), "List iterator adapter");
        expect(trace, "right size", "right open", "right 0", "right 1");

        var leftNull = new List$impl<>(ANYTHING, new ObservedList<>(trace, "left", Arrays.asList(null, LETTER)));
        var nullPrefix = new ObservedList<>(trace, "right", Arrays.asList((Object) null));
        check(leftNull.startsWith(nullPrefix), "two null elements compare equal");
        expect(trace, "right size", "left size", "left open", "right open", "left 0", "right 0", "left 1", "right 1");
        var presentPrefix = new ObservedList<>(trace, "right", java.util.List.of(SMILE));
        check(!leftNull.startsWith(presentPrefix), "null on the left is data and differs from a present value");
        expect(trace, "right size", "left size", "left open", "right open", "left 0", "right 0");
        var leftPresent = new List$impl<>(CHARACTER, new ObservedList<>(trace, "left", java.util.List.of(SMILE)));
        check(!leftPresent.startsWith(nullPrefix), "null on the right is data and differs from a present value");
        expect(trace, "right size", "left size", "left open", "right open", "left 0", "right 0");
        var unrelated = new ObservedList<>(trace, "right", java.util.List.of(new Object()));
        check(!text.startsWith(unrelated), "checked List<Anything> accepts a non-Character list");
        expect(trace, "right size", "right open", "right 0");

        check(text.equals(ceylon.language.String.instance("😀A")) && !text.equals(boxedPrefix)
                && !text.equals("😀A") && text.hashCode() == ceylon.language.String.instance("😀A").hashCode(), "boxed equality");
        check(text.contains(boxedPrefix) && text.contains(SMILE) && !text.contains(new Object())
                && !text.contains("😀"), "native membership uses shared boxes");
        var cursor = text.iterator();
        check(SMILE.equals(cursor.next()) && LETTER.equals(cursor.next()) && cursor.next() == finished_.get_(), "native cursor");
        check(text.$getType$().equals(TypeDescriptor.klass(ceylon.language.String.class))
                && SMILE.$getType$().equals(CHARACTER), "native box descriptors");

        var predicate = Class.forName("ceylon.language.List$impl$PrefixPredicate");
        var constructor = predicate.getDeclaredConstructor(TypeDescriptor.class);
        constructor.setAccessible(true);
        var descriptor = ((ReifiedType) constructor.newInstance(CHARACTER)).$getType$();
        var tail = TypeDescriptor.klass(Tuple.class, ANYTHING, ANYTHING, TypeDescriptor.klass(Empty.class));
        var arguments = TypeDescriptor.klass(Tuple.class, ANYTHING, CHARACTER, tail);
        check(descriptor.equals(TypeDescriptor.klass(AbstractCallable.class, TypeDescriptor.klass(Boolean.class), arguments)),
                "left Character and right Anything descriptor positions");
        for (var owner : java.util.List.of(text.getClass(), SMILE.getClass(), cursor.getClass(), prefix.getClass(),
                List$impl.class, everyPair_.class, predicate, Anything.class)) {
            check(Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(runtime),
                    "runtime defining owner " + owner.getName());
        }
    }

    private record ObservedList<Element>(ArrayList<String> trace, String name, java.util.List<Element> elements)
            implements List<Element> {
        @Override public long getSize() {
            trace.add(name + " size");
            return elements.size();
        }

        @Override public Element getFromFirst(long index) {
            return index < 0 || index >= elements.size() ? null : elements.get((int) index);
        }

        @Override public List<Element> getRest() {
            return elements.isEmpty() ? this
                    : new ObservedList<>(trace, name, elements.subList(1, elements.size()));
        }

        @Override public Iterator<Element> iterator() {
            trace.add(name + " open");
            return new Iterator<>() {
                private int position;

                @Override public Object next() {
                    trace.add(name + " " + position);
                    return position < elements.size() ? elements.get(position++) : finished_.get_();
                }
            };
        }
    }

    private static void expect(ArrayList<String> trace, String... expected) {
        check(trace.equals(java.util.List.of(expected)), "pull order " + trace);
        trace.clear();
    }

    private static void check(boolean predicate, String message) {
        if (!predicate) throw new AssertionError(message);
    }
}
