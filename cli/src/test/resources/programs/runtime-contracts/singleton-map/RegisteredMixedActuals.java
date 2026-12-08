import ceylon.language.Array;
import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Entry;
import ceylon.language.Float;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Null;
import ceylon.language.Singleton;
import ceylon.language.String;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.meta.declaration.covariant_;
import ceylon.language.meta.model.nothingType_;
import ceylon.language.meta.typeLiteral_;
import org.eclipse.ceylon.compiler.java.language.LongArray;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel;
import producer.CompleteIntegerCalls;
import producer.MetaInputs;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public final class RegisteredMixedActuals {
    public static void verify(Path runtime) throws Exception {
        var loader = Entry.class.getClassLoader();
        for (var type : List.of(Array.class, LongArray.class, Integer.class, Float.class, String.class,
                Entry.class, Tuple.class, TypeDescriptor.class, Metamodel.class, RegisteredLanguageModel.class,
                covariant_.class, nothingType_.class, ceylon.language.Anything.class)) {
            var location = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
            check(type.getClassLoader() == loader && location.toRealPath().equals(runtime.toRealPath()),
                    "registered origin " + type.getName());
        }
        var applicationLoader = RegisteredMixedActuals.class.getClassLoader();
        check(applicationLoader.getParent() == loader && MetaInputs.class.getClassLoader() == applicationLoader
                && CompleteIntegerCalls.class.getClassLoader() == applicationLoader, "independent Ceylon producers");

        var arithmetic = new CompleteIntegerCalls();
        long[] storage = {17, 3};
        var view = LongArray.getIntegerArray(storage);
        var snapshot = view.sequence();
        var actual = view.getFromFirst(0);
        var retained = arithmetic.keep(actual);
        check(retained == actual && arithmetic.modulo(retained, 5) == 2
                && actual.plus(Float.instance(0.5)).doubleValue() == 17.5, "native box and checked numeric path");
        var integer = TypeDescriptor.klass(Integer.class);
        var text = TypeDescriptor.klass(String.class);
        var nullType = TypeDescriptor.klass(Null.class);
        var nullable = TypeDescriptor.union(integer, nullType);
        var key = String.instance("n");
        var entry = new Entry<>(text, nullable, key, retained);
        var absent = new Entry<>(integer, nullable, actual, null);
        var pair = entry.getPair();
        var tail = (Tuple<?,?,?>) pair.getRest();
        check(entry.getItem() == actual && pair.getFirst() == key && tail.getFirst() == actual
                && tail.getRest() == empty_.get_() && entry.toString().equals("n->17")
                && absent.toString().equals("17-><null>"), "checked Entry and native positional Tuple");
        var collect = Metamodel.class.getDeclaredMethod("collectArguments", Iterable.class);
        collect.setAccessible(true);
        Iterable<Entry<?, ?>, Null> named = () -> new ceylon.language.Iterator<>() {
            private boolean yielded;

            public Object next() {
                if (yielded) return finished_.get_();
                yielded = true;
                return entry;
            }
        };
        var collected = (Map<?,?>) collect.invoke(null, named);
        check(collected.size() == 1 && collected.get("n") == retained, "original native named collector preserves identity");
        view.set(0, Integer.instance(6));
        storage[1] = 4;
        check(storage[0] == 6 && view.getFromFirst(1).longValue() == 4 && snapshot.getFromFirst(0).equals(actual)
                && entry.getItem() == retained, "live view writes and independent sequence");

        var bottom = TypeDescriptor.nothing();
        var character = TypeDescriptor.klass(Character.class);
        var choices = TypeDescriptor.union(nullable, character, integer, bottom);
        var reversed = TypeDescriptor.union(character, integer, nullType);
        check(bottom == TypeDescriptor.NothingType && TypeDescriptor.union() == bottom
                && TypeDescriptor.union(bottom, integer, integer) == integer
                && nullType.$withoutNull$() == bottom && nullable.$withoutNull$().equals(integer)
                && nullable.$withNullDefault$(character).equals(integer.$spreadUnion$(character))
                && choices.equals(reversed) && reversed.equals(choices) && choices.hashCode() == reversed.hashCode()
                && !choices.equals(nullable) && !nullable.equals(choices), "shared normalized descriptor algebra");
        var values = new ReifiedType[]{(ReifiedType) view.follow(nullable, character, Character.instance('x')),
                (ReifiedType) view.follow(TypeDescriptor.union(integer, character), nullType, null)};
        for (var stream : values) {
            var arguments = stream.$getType$().arguments();
            check(arguments.getFirst().equals(choices) && arguments.getLast() == bottom, "three-member follow and Nothing");
        }
        var cursor = ((Iterable<?,?>) values[1]).iterator();
        check(cursor.next() == null && cursor.next().equals(Integer.instance(6))
                && cursor.next().equals(Integer.instance(4)) && cursor.next() == finished_.get_(), "nullable follow cursor");

        var singleton = new Singleton<>(character, Character.instance('x'));
        var charModel = RegisteredLanguageModel.resolveAppliedType(character);
        var singletonModel = RegisteredLanguageModel.resolveAppliedType(singleton.$getType$());
        var nothing = typeLiteral_.typeLiteral(bottom);
        var argument = new MetaInputs().argument(nothing, covariant_.get_());
        check(nothing == nothingType_.get_() && argument.getFirst() == nothing
                && argument.getFromFirst(1) == covariant_.get_()
                && charModel == RegisteredLanguageModel.resolveAppliedType(character)
                && singletonModel == RegisteredLanguageModel.resolveAppliedType(singleton.$getType$())
                && singletonModel.getTypeArgumentList().getFirst().getDeclaration() == charModel.getDeclaration(),
                "loader-local semantic conversion, native typeLiteral and checked alias");
        var empty = TypeDescriptor.klass(Empty.class);
        var one = new Tuple<>(nullable, nullType, empty, null, empty_.get_());
        var oldCursor = one.iterator();
        check(((TypeDescriptor.Class) one.$getType$()).getTupleRest().equals(empty)
                && oldCursor.next() == null && oldCursor.next() == finished_.get_(),
                "one-element native Tuple and Empty");
    }

    private static void check(boolean condition, java.lang.String description) {
        if (!condition) throw new AssertionError(description);
    }
}
