package ceylon.language.serialization;

import ceylon.language.Array;
import ceylon.language.CorrespondenceMutator;
import ceylon.language.IndexedCorrespondenceMutator;
import ceylon.language.Integer;
import ceylon.language.KeyedCorrespondenceMutator;
import ceylon.language.Null;
import ceylon.language.finished_;
import ceylon.language.meta.model.Gettable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.metadata.CaseTypes;
import org.eclipse.ceylon.compiler.java.metadata.Name;
import org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes;
import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.metadata.Variance;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class GenericInterfacesObserver {
    public static void main(String[] args) throws Exception {
        verify(Path.of(args[0]).toRealPath(), Path.of(args[1]).toRealPath());
    }

    static void verify(Path runtime, Path observer) throws Exception {
        check(!runtime.equals(observer) && origin(GenericInterfacesObserver.class).equals(observer), "separate observer origin");
        for (var owner : List.of(CorrespondenceMutator.class, IndexedCorrespondenceMutator.class,
                KeyedCorrespondenceMutator.class, Gettable.class, Array.class, TypeParameters.class)) {
            check(origin(owner).equals(runtime), "runtime contract origin " + owner);
        }
        metadata();
        array();
        implementations();
    }

    private static void metadata() throws Exception {
        var root = CorrespondenceMutator.class;
        var indexed = IndexedCorrespondenceMutator.class;
        var keyed = KeyedCorrespondenceMutator.class;
        var gettable = Gettable.class;
        check(root.getDeclaredMethods().length == 0 && root.getGenericInterfaces().length == 0,
                "complete root is an empty interface");
        check(Arrays.equals(root.getAnnotation(CaseTypes.class).value(), new String[] {
                "ceylon.language::IndexedCorrespondenceMutator<Item>",
                "ceylon.language::KeyedCorrespondenceMutator<ceylon.language::Nothing,Item>"}), "ordered applied case metadata");
        parameter(root, 0, "Item", Variance.IN, "");
        parameter(indexed, 0, "Element", Variance.IN, "");
        parameter(keyed, 0, "Key", Variance.IN, "", "ceylon.language::Object");
        parameter(keyed, 1, "Item", Variance.IN, "");
        parameter(gettable, 0, "Get", Variance.OUT, "ceylon.language::Anything");
        parameter(gettable, 1, "Set", Variance.IN, "ceylon.language::Nothing");
        parent(indexed, root, 0, "ceylon.language::CorrespondenceMutator<Element>");
        parent(keyed, root, 1, "ceylon.language::CorrespondenceMutator<Item>");
        check(!gettable.isSealed() && gettable.getDeclaredMethods().length == 3, "JVM Gettable permits native implementors");
        var indexedSet = indexed.getDeclaredMethod("set", long.class, Object.class);
        formalVoid(indexedSet);
        check(Arrays.equals(indexedSet.getGenericParameterTypes(), new java.lang.reflect.Type[] {
                long.class, indexed.getTypeParameters()[0]}), "primitive index, owner variable for value");
        var put = keyed.getDeclaredMethod("put", Object.class, Object.class);
        formalVoid(put);
        check(Arrays.equals(put.getGenericParameterTypes(), keyed.getTypeParameters()), "distinct keyed parameter identities");
        var get = gettable.getDeclaredMethod("get");
        check(get.getReturnType() == Object.class && get.getGenericReturnType().equals(gettable.getTypeParameters()[0])
                && Modifier.isAbstract(get.getModifiers()) && !get.getAnnotation(TypeInfo.class).declaredVoid(), "formal generic result");
        var set = gettable.getDeclaredMethod("set", Object.class);
        formalVoid(set);
        check(set.getGenericParameterTypes()[0].equals(gettable.getTypeParameters()[1]), "formal generic set value");
        var escaped = gettable.getDeclaredMethod("$setIfAssignable", Object.class);
        formalVoid(escaped);
        check(escaped.getGenericParameterTypes()[0] == Object.class
                && escaped.getAnnotation(Name.class).value().equals("setIfAssignable"), "escaped source name and Anything carrier");
    }

    private static void parameter(Class<?> owner, int index, String name, Variance variance, String defaultType, String... bounds) {
        var variable = owner.getTypeParameters()[index];
        var annotations = owner.getAnnotation(TypeParameters.class).value();
        var metadata = annotations[index];
        check(annotations.length == owner.getTypeParameters().length && variable.getName().equals(name)
                && variable.getGenericDeclaration() == owner && Arrays.equals(variable.getBounds(), new Object[] {Object.class})
                && metadata.value().equals(name) && metadata.variance() == variance && metadata.defaultValue().equals(defaultType)
                && Arrays.equals(metadata.satisfies(), bounds), "parameter metadata " + owner.getSimpleName() + "." + name);
    }

    private static void parent(Class<?> owner, Class<?> raw, int argument, String metadata) {
        var types = owner.getGenericInterfaces();
        check(types.length == 1 && types[0] instanceof ParameterizedType parent && parent.getRawType() == raw
                && Arrays.equals(parent.getActualTypeArguments(), new Object[] {owner.getTypeParameters()[argument]}),
                "direct applied runtime parent of " + owner);
        check(Arrays.equals(owner.getAnnotation(SatisfiedTypes.class).value(), new String[] {metadata}),
                "direct applied Ceylon parent of " + owner);
    }

    private static void formalVoid(Method method) {
        var info = method.getAnnotation(TypeInfo.class);
        check(Modifier.isAbstract(method.getModifiers()) && method.getReturnType() == Object.class
                && info.declaredVoid() && info.value().equals("ceylon.language::Anything"), "abstract declared-void slot " + method);
    }

    private static void array() {
        var parent = Arrays.stream(Array.class.getGenericInterfaces()).filter(type -> type instanceof ParameterizedType parameterized
                && parameterized.getRawType() == IndexedCorrespondenceMutator.class).findFirst().orElseThrow();
        check(Arrays.equals(((ParameterizedType) parent).getActualTypeArguments(), Array.class.getTypeParameters()),
                "exact direct native refinement application");
        var first = Integer.instance(1001);
        var changed = Integer.instance(2002);
        var descriptor = TypeDescriptor.union(TypeDescriptor.klass(Integer.class), TypeDescriptor.klass(Null.class));
        var values = Arrays.asList(first, null, first);
        var array = new Array<Integer>(descriptor, () -> {
            var elements = values.iterator();
            return () -> elements.hasNext() ? elements.next() : finished_.get_();
        });
        var tail = array.getRest();
        check(indexedWrite(array, 1, changed) == null && array.getFromFirst(1) == changed
                && tail.getFromFirst(0) == changed, "interface dispatch stores boxed identity in live storage");
        check(indexedWrite(array, 2, null) == null && array.getFromFirst(2) == null
                && tail.getFromFirst(1) == null, "interface dispatch stores null in live storage");
        check(directWrite(array, 1, null) == null && directWrite(array, 2, changed) == null
                && array.getFromFirst(1) == null && array.getFromFirst(2) == changed
                && tail.getFromFirst(0) == null && tail.getFromFirst(1) == changed, "direct slot shares native storage");
        rejects(array, -1, first, "array index -1 may not be negative");
        rejects(array, 3, first, "array index 3 must be less than size of array 3");
        check(array.getSize() == 3 && array.getFromFirst(0) == first && array.getFromFirst(1) == null
                && array.getFromFirst(2) == changed && tail.getFromFirst(1) == changed, "failed writes preserve storage");
    }

    private static Object indexedWrite(IndexedCorrespondenceMutator<Integer> target, long index, Integer item) {
        return target.set(index, item);
    }

    private static Object directWrite(Array<Integer> target, long index, Integer item) {
        return target.set(index, item);
    }

    private static void rejects(IndexedCorrespondenceMutator<Integer> target, long index, Integer item, String message) {
        try {
            indexedWrite(target, index, item);
            throw new AssertionError("accepted bad index " + index);
        } catch (ceylon.language.AssertionError failure) {
            check(failure.getMessage().equals(message), "original native bounds assertion");
        }
    }

    private static void implementations() {
        var typed = new SeparateValue();
        Gettable<String, StringBuilder> gettable = typed;
        var input = new StringBuilder("typed");
        var other = new Object();
        check(gettable.get() == typed.result && gettable.set(input) == null && typed.assigned == input
                && typed.other == null, "typed get/set dispatch");
        check(gettable.$setIfAssignable(other) == null && typed.other == other && typed.assigned == input
                && gettable.get() == typed.result, "escaped assignment dispatch remains distinct");

        var pair = new Object[2];
        KeyedCorrespondenceMutator<String, StringBuilder> keyed = (key, item) -> {
            pair[0] = key;
            pair[1] = item;
            return null;
        };
        var key = new String(new char[] {'k'});
        check(keyed.put(key, input) == null && pair[0] == key && pair[1] == input, "keyed identity");
        check(keyed.put(key, null) == null && pair[0] == key && pair[1] == null, "keyed nullable item");
    }

    private static final class SeparateValue implements Gettable<String, StringBuilder> {
        final String result = new String(new char[] {'v'});
        StringBuilder assigned;
        Object other;

        @Override public String get() { return result; }
        @Override public Object set(StringBuilder input) { assigned = input; return null; }
        @Override public Object $setIfAssignable(Object input) { other = input; return null; }
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
