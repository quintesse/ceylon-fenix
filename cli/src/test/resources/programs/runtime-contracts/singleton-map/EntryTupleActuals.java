import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Entry;
import ceylon.language.Iterable;
import ceylon.language.Null;
import ceylon.language.Sequential;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.meta.typeLiteral_;
import ceylon.language.meta.declaration.Variance;
import ceylon.language.meta.declaration.contravariant_;
import ceylon.language.meta.declaration.covariant_;
import ceylon.language.meta.declaration.invariant_;
import ceylon.language.meta.model.Applicable;
import ceylon.language.meta.model.Type;
import ceylon.language.meta.model.nothingType_;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel;
import org.eclipse.ceylon.model.typechecker.model.SiteVariance;
import producer.MetaInputs;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class EntryTupleActuals {
    public static void verify() throws Exception {
        var charType = TypeDescriptor.klass(Character.class);
        var singleton = new Singleton<>(charType, Character.instance('x'));
        var parameter = RegisteredLanguageModel.resolveAppliedType(singleton.$getType$()).getDeclaration().getTypeParameters().getFirst();
        var variance = Metamodel.modelVarianceToMetaModel(null, parameter);
        check(variance == covariant_.get_() && variance == Metamodel.getModelVariance(parameter), "declared variance");
        check(Metamodel.modelVarianceToMetaModel(Map.of(), parameter) == invariant_.get_(), "absent override");
        check(Metamodel.modelVarianceToMetaModel(Map.of(parameter, SiteVariance.IN), parameter) == contravariant_.get_(), "IN");
        check(Metamodel.modelVarianceToMetaModel(Map.of(parameter, SiteVariance.OUT), parameter) == variance, "OUT");
        check(variance.toString().equals("Covariant") && invariant_.get_().toString().equals("Invariant")
                && contravariant_.get_().toString().equals("Contravariant"), "checked nominal case text");

        Type<?> bottom = typeLiteral_.typeLiteral(TypeDescriptor.NothingType);
        check(bottom == nothingType_.get_(), "registered bottom object");
        var bottomValue = TypeDescriptor.klass(nothingType_.class);
        var outValue = TypeDescriptor.klass(covariant_.class);
        var closed = TypeDescriptor.klass(Type.class, TypeDescriptor.klass(ceylon.language.Anything.class));
        check(Tuple.closedTypeDescriptor(false).equals(closed), "declared closed Type uses Ceylon Anything");
        var declared = TypeDescriptor.tupleUnion(closed, TypeDescriptor.klass(Variance.class));
        var producer = new MetaInputs();
        var fromCeylon = producer.argument(bottom, variance);
        var constructorElement = Tuple.class.getDeclaredField("$reifiedElement");
        constructorElement.setAccessible(true);
        check(constructorElement.get(fromCeylon).equals(declared), "the checked alias caller passes the declared union");
        var nativePair = Tuple.instance(declared, new Object[]{bottom, variance});
        var reversed = Tuple.instance(declared, new Object[]{variance, bottom});
        var same = Tuple.instance(declared, new Object[]{variance, variance});
        var emptyType = TypeDescriptor.klass(Empty.class);
        var tailType = TypeDescriptor.klass(Tuple.class, outValue, outValue, emptyType);
        var union = TypeDescriptor.tupleUnion(bottomValue, outValue);
        var full = TypeDescriptor.klass(Tuple.class, union, bottomValue, tailType);
        check(fromCeylon.getFirst() == bottom && fromCeylon.getFromFirst(1) == variance
                && fromCeylon.$getType$().equals(full) && fromCeylon.$getType$() == fromCeylon.$getType$()
                && nativePair.$getType$().equals(full), "checked and native pair descriptor");
        var tail = (Tuple<?,?,?>) fromCeylon.getRest();
        check(tail.$getType$().equals(tailType) && tail.getFirst() == variance && tail.getRest() == empty_.get_(), "reified suffix");
        check(reversed.$getType$().arguments().getFirst().equals(union)
                && !reversed.$getType$().equals(full) && same.$getType$().arguments().getFirst().equals(outValue)
                && !bottomValue.equals(TypeDescriptor.NothingType), "ordered positions and collapsed identical element union");
        check(Arrays.asList(union.getMembers()).containsAll(java.util.List.of(bottomValue, outValue)), "precise singleton element union");
        var initialized = new Tuple<>(union, bottomValue, tailType, bottom, tail);
        check(initialized.$getType$().equals(full) && initialized.getFromFirst(-1) == null
                && initialized.getFromFirst(2) == null && initialized.getFromFirst(Long.MAX_VALUE) == null, "initializer and bounded reads");
        var cursor = initialized.iterator();
        check(cursor.next() == bottom && cursor.next() == variance && cursor.next() == finished_.get_(), "native cursor");
        var array = new Object[]{bottom, variance};
        var shared = Tuple.instance(declared, array);
        var copied = new Tuple<>(declared, array, empty_.get_(), true);
        array[0] = variance;
        check(shared.getFirst() == variance && copied.getFirst() == bottom, "factory aliases and copying constructor snapshots");
        try {
            Tuple.instance(declared, new Object[0]);
            throw new AssertionError("empty Tuple accepted");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("zero elements"), "original empty assertion");
        }

        var present = producer.named("first", bottom);
        var absent = producer.named("empty", null);
        var duplicate = producer.arrow(new String("first"), bottom);
        var key = ceylon.language.String.instance("glyph");
        var glyph = new Entry<>(TypeDescriptor.klass(ceylon.language.String.class), charType, key, Character.instance(0x1f642));
        check(present != duplicate && present.getKey() != duplicate.getKey() && present.equals(duplicate)
                && present.getItem() == bottom && absent.getItem() == null
                && !present.equals(absent) && !present.equals("first"), "real Entry equality and boxed keys");
        check(present.getCoalesced() != present && present.getCoalesced().equals(present)
                && absent.getCoalesced() == null && producer.coalescedText(present).equals("first->Nothing")
                && producer.coalescedText(absent).equals("<absent>") && producer.same(present, duplicate)
                && !producer.same(present, absent), "checked coalesced and equality");
        check(producer.text(absent).equals("empty-><null>") && producer.text(present).equals("first->Nothing")
                && glyph.toString().equals("glyph->🙂")
                && producer.entryHash(absent) == (31L + "empty".hashCode()) * 31, "checked rendering and hash");
        var absentPair = producer.pair(absent);
        var nullType = TypeDescriptor.klass(Null.class);
        check(absentPair.getFirst() == absent.getKey() && absentPair.getFromFirst(1) == null
                && ((Tuple<?,?,?>) absentPair.getRest()).$getType$().arguments().get(1).equals(nullType)
                && absentPair.$getType$().arguments().getFirst().containsNull(), "reified nullable Entry pair");

        var integerType = TypeDescriptor.klass(ceylon.language.Integer.class);
        var optionalInteger = TypeDescriptor.tupleUnion(integerType, nullType);
        var seventeen = ceylon.language.Integer.instance(17);
        var numeric = new Entry<>(integerType, optionalInteger, seventeen, seventeen);
        var noNumber = new Entry<>(integerType, optionalInteger, seventeen, null);
        check(producer.numericText(numeric).equals("17->17") && producer.numericItem(numeric) == 17
                && producer.numericText(noNumber).equals("17-><null>") && producer.numericItem(noNumber) == -1,
                "source-library nullable Integer carrier and native text");

        var actual = new Actual();
        Applicable<Object, Empty> applicable = actual;
        check(applicable.apply() == empty_.get_() && applicable.apply(empty_.get_()) == empty_.get_(), "omitted and provided empty sequence");
        @SuppressWarnings("unchecked")
        Iterable<Entry<?,?>, Null> args = () -> new ceylon.language.Iterator<>() {
            final Entry<?,?>[] entries = {present, absent, duplicate, glyph,
                    producer.arrow(new String("first"), null)};
            int index;
            public Object next() { return index == entries.length ? finished_.get_() : entries[index++]; }
        };
        @SuppressWarnings("unchecked")
        var typed = (Iterable<? extends Entry<? extends ceylon.language.String, ? extends Object>, ? extends Object>) (Iterable<?, ?>) args;
        var collected = (Map<?,?>) applicable.namedApply(typed);
        check(collected.getClass() == HashMap.class && collected.size() == 3 && collected.containsKey("first")
                && collected.get("first") == null && collected.containsKey("empty") && collected.get("empty") == null
                && !collected.containsKey("missing") && collected.get("glyph") == glyph.getItem(), "native named-argument collection");
    }

    private static final class Actual extends AbstractCallable<Object> implements Applicable<Object, Empty> {
        Actual() {
            super(TypeDescriptor.klass(Object.class), TypeDescriptor.klass(Empty.class), "checked Applicable observer", (short)-1);
        }

        public Object apply(Sequential<? extends Object> arguments) { return arguments; }

        public Object namedApply(Iterable<? extends Entry<? extends ceylon.language.String, ? extends Object>, ?> arguments) {
            try {
                var collect = Metamodel.class.getDeclaredMethod("collectArguments", Iterable.class);
                collect.setAccessible(true);
                return collect.invoke(null, arguments);
            } catch (ReflectiveOperationException failure) {
                throw new AssertionError(failure);
            }
        }
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
