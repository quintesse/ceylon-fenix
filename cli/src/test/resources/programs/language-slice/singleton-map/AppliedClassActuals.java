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
import ceylon.language.meta.declaration.invariant_;
import ceylon.language.meta.model.IncompatibleTypeException;
import ceylon.language.meta.model.InvocationException;
import ceylon.language.meta.model.Type;
import ceylon.language.meta.model.nothingType_;
import ceylon.language.meta.typeLiteral_;
import consumer.AppliedClassCalls;
import java.lang.invoke.MethodType;
import java.util.List;
import org.eclipse.ceylon.compiler.java.metadata.Ignore;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.ConstructorDispatch;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.MethodHandleUtil;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.meta.ClassImpl;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class AppliedClassActuals {
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor BOTTOM = TypeDescriptor.NothingType;
    private static final TypeDescriptor EMPTY = TypeDescriptor.klass(Empty.class);
    private static final TypeDescriptor STRING = TypeDescriptor.klass(ceylon.language.String.class);
    private static final TypeDescriptor ENTRY = TypeDescriptor.klass(Entry.class, STRING, CHARACTER);
    private static final TypeDescriptor SINGLETON = TypeDescriptor.klass(Singleton.class, CHARACTER);
    private static final TypeDescriptor BOTTOM_SINGLETON = TypeDescriptor.klass(Singleton.class, BOTTOM);

    public static Object[] verify() throws Exception {
        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var value = Character.instance(0x1f642);
        var a = (ClassImpl<?, ?>) typeLiteral_.typeLiteral(SINGLETON);
        var b = (ClassImpl<?, ?>) typeLiteral_.typeLiteral(SINGLETON);
        var character = (ClassImpl<?, ?>) typeLiteral_.typeLiteral(CHARACTER);
        var bottom = (ClassImpl<?, ?>) typeLiteral_.typeLiteral(BOTTOM_SINGLETON);
        check(a != b && a.equals(b) && b.equals(a) && a.hashCode() == b.hashCode()
                && a.getDeclaration() == b.getDeclaration() && !a.equals(bottom)
                && a.getContainer() == null && a.exactly(b) && a.getDeclaration().getName().equals("Singleton"), "actual applied class");
        check(a.$getType$().arguments().equals(List.of(SINGLETON, tuple(CHARACTER)))
                && character.$getType$().arguments().equals(List.of(CHARACTER, tuple(CHARACTER)))
                && bottom.$getType$().arguments().equals(List.of(BOTTOM_SINGLETON, tuple(BOTTOM)))
                && Metamodel.isRegisteredAppliedClass(a, SINGLETON, tuple(BOTTOM))
                && Metamodel.isRegisteredAppliedClass(character, CHARACTER, tuple(BOTTOM))
                && Metamodel.isRegisteredAppliedClass(bottom, SINGLETON, tuple(BOTTOM))
                && !Metamodel.isRegisteredAppliedClass(bottom, SINGLETON, tuple(CHARACTER))
                && !Metamodel.isRegisteredAppliedClass(a, BOTTOM_SINGLETON, tuple(BOTTOM))
                && !Metamodel.isRegisteredAppliedClass(character, SINGLETON, tuple(BOTTOM)),
                "actual reified instance, covariant result and contravariant initializer tuple");

        var calls = new AppliedClassCalls();
        var parameter = a.getDeclaration().getTypeParameterDeclaration("Element");
        var map = calls.arguments(a);
        var pair = (Tuple<?, ?, ?>) calls.variances(a).get(parameter);
        check(calls.model(a) == a && calls.generic(a) == a && calls.declaration(a) == a.getDeclaration()
                && map == a.getTypeArguments() && map.getSize() == 1 && map.get(parameter) instanceof ClassImpl<?, ?> model
                && model.exactly(character) && pair.getFromFirst(0).equals(model)
                && pair.getFromFirst(1) == invariant_.get_() && calls.argumentList(a).getFromFirst(0) == model
                && calls.varianceList(a).getFromFirst(0) == pair, "actual four Generic getters");
        check(character.getTypeArguments().getEmpty() && character.getTypeArgumentWithVariances().getEmpty()
                && (Object) character.getTypeArgumentList() == empty_.get_() && (Object) character.getTypeArgumentWithVarianceList() == empty_.get_()
                && bottom.getTypeArguments().get(parameter) == nothingType_.get_(), "Character and bottom Generic shapes");

        var positional = one(value);
        var args = named("element", value);
        var first = (Singleton<?>) a.apply(positional);
        var second = (Singleton<?>) a.namedApply(args);
        var third = (Singleton<?>) a.$call$(value);
        check(first != second && first != third && second != third && first.getFirst() == value
                && second.getFirst() == value && third.getFirst() == value && first.$getType$().equals(SINGLETON)
                && second.$getType$().equals(SINGLETON) && third.$getType$().equals(SINGLETON), "fresh actual Singleton and box identity");
        var external = calls.positional(a, positional);
        check(external.getFirst() == value && calls.named(a, args).getFirst() == value
                && calls.call(a, value.intValue()).getFirst().equals(value)
                && calls.character(character, positional) == value.intValue()
                && ((Character) character.apply(positional)).intValue() == value.intValue(), "separate Callable and Character filter");
        check(calls.exact(character, character) && calls.unionSelf(character).exactly(character)
                && calls.containsSingleton(a, external) && !calls.containsNull(character), "separate inherited Type relations");
        check(((Singleton<?>) ordinary(program, Singleton.class, int.class).invoke(null, value.intValue())).getFirst().equals(value)
                && ((int) ordinary(program, int.class, int.class).invoke(null, value.intValue())) == value.intValue(),
                "ordinary typeLiteral and checked applied class invocation");

        check(calls.listed(a, value.intValue()).getFirst().equals(value)
                && calls.spreadTuple(a, value.intValue()).getFirst().equals(value)
                && calls.mixed(a, value.intValue(), empty_.get_()).getFirst().equals(value),
                "separate listed, literal spread and mixed cursors");
        require(InvocationException.class, "Not enough arguments", () -> calls.zero(a));
        require(InvocationException.class, "To many arguments", () -> calls.two(a, value.intValue(), value.intValue()));
        require(InvocationException.class, "To many arguments", () -> calls.mixed(a, value.intValue(), positional));
        calls.effect(a, value.intValue(), empty_.get_());
        require(InvocationException.class, "To many arguments", () -> calls.effect(a, value.intValue(), positional));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> calls.listedTuple(a, value.intValue()));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> calls.listedSequence(a, positional));
        check(calls.bottomArguments(a) && calls.bottomArguments(bottom)
                && calls.characterArguments(a) && !calls.characterArguments(bottom), "separate Class variance guard");

        var ordinary = ordinary(program, Singleton.class, ceylon.language.meta.model.Class.class,
                Sequential.class, int.class, long.class);
        require(InvocationException.class, "Not enough arguments", () -> invoke(ordinary, a, positional, value.intValue(), 0L));
        require(InvocationException.class, "To many arguments", () -> invoke(ordinary, a, positional, value.intValue(), 1L));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> invoke(ordinary, a, positional, value.intValue(), 2L));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> invoke(ordinary, a, positional, value.intValue(), 3L));
        check(((Singleton<?>) invoke(ordinary, a, positional, value.intValue(), 4L)).getFirst() == value,
                "ordinary sequence spread and exact box");
        require(InvocationException.class, "To many arguments", () -> invoke(ordinary, a, positional, value.intValue(), 5L));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> invoke(ordinary, a, positional, value.intValue(), 6L));
        require(InvocationException.class, "Not enough arguments", () -> invoke(ordinary, a, empty_.get_(), value.intValue(), 4L));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> invoke(ordinary, a, positional, value.intValue(), 8L));
        require(InvocationException.class, "To many arguments", () -> invoke(ordinary, a, positional, value.intValue(), 9L));
        check(calls.concreteSpread(a, new Singleton<>(CHARACTER, value)).getFirst() == value
                && calls.storedSpread(a, value.intValue()).getFirst().equals(value),
                "separate actual Singleton and stored Tuple spreads");
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> calls.concreteListed(a, new Singleton<>(CHARACTER, value)));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> calls.storedListed(a, value.intValue()));
        var stored = ordinary(program, Singleton.class, ceylon.language.meta.model.Class.class, int.class, long.class);
        for (long route : new long[]{0, 2, 4, 5, 7})
            check(((Singleton<?>) invoke(stored, a, value.intValue(), route)).getFirst().equals(value),
                    "ordinary stored, exact or widened spread " + route);
        for (long route : new long[]{1, 3, 6, 9})
            require(IncompatibleTypeException.class, "Invalid argument 0", () -> invoke(stored, a, value.intValue(), route));
        require(InvocationException.class, "Not enough arguments", () -> invoke(stored, a, value.intValue(), 8L));
        var variance = ordinary(program, boolean.class, Type.class, long.class);
        check((boolean) invoke(variance, a, 0L) && (boolean) invoke(variance, bottom, 0L)
                && (boolean) invoke(variance, a, 1L) && !(boolean) invoke(variance, bottom, 1L), "ordinary Class variance guard");

        require(InvocationException.class, "Not enough arguments", () -> a.apply());
        require(InvocationException.class, "To many arguments", () -> a.apply(Tuple.pair(CHARACTER, CHARACTER, value, value)));
        require(InvocationException.class, "Missing value for non-defaulted parameter element", () -> a.namedApply(named("wrong", value)));
        require(InvocationException.class, "No such parameter extra", () -> a.namedApply(named("element", value, "extra", value)));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> bottom.apply(positional));
        require(IncompatibleTypeException.class, "Invalid argument 0", () -> calls.bottomApply(bottom, positional));
        require(IncompatibleTypeException.class, "Invalid argument element", () -> bottom.namedApply(args));
        require(IncompatibleTypeException.class, "Invalid argument element", () -> calls.bottomNamed(bottom, args));
        var last = Character.instance(0x1001d);
        check(((Singleton<?>) a.namedApply(named("element", value, "element", last))).getFirst() == last, "original repeated-name ordering");

        var reflection = Singleton.class.getConstructor(TypeDescriptor.class, Object.class);
        check(!reflection.isAnnotationPresent(Ignore.class) && reflection.getParameters()[0].isAnnotationPresent(Ignore.class)
                && !reflection.getParameters()[1].isAnnotationPresent(Ignore.class)
                && MethodHandleUtil.isReifiedTypeSupported(reflection, false), "actual hidden parameter metadata");
        var dispatch = dispatch(a);
        check(dispatch == dispatch(a) && dispatch.firstDefaulted == -1 && dispatch.variadicIndex == -1
                && dispatch.getProducedParameterTypes().size() == 1
                && dispatch.getProducedParameterTypes().getFirst().isExactly(Metamodel.getModel(character))
                && dispatch.getParameterTypes().getFromFirst(0).exactly(character), "lazy real substituted parameter model");
        var field = ConstructorDispatch.class.getDeclaredField("constructor");
        field.setAccessible(true);
        var singletonHandle = (java.lang.invoke.MethodHandle) field.get(dispatch);
        var characterHandle = (java.lang.invoke.MethodHandle) field.get(dispatch(character));
        check(singletonHandle.type().equals(MethodType.methodType(Object.class, Object.class))
                && characterHandle.type().equals(singletonHandle.type()) && characterHandle != singletonHandle,
                "bound fixed unary handles");
        var semantic = (org.eclipse.ceylon.model.typechecker.model.Class) Metamodel.getModel(a).getDeclaration();
        var initializer = semantic.getFirstParameterList().getParameters().getFirst();
        check(initializer.getName().equals("element") && initializer.getDeclaration() == semantic
                && initializer.getModel().getUnit() == semantic.getUnit()
                && initializer.getModel().getInitializerParameter() == initializer
                && initializer.getModel().getType().getDeclaration() == semantic.getTypeParameters().getFirst(),
                "checked source initializer and value links");
        return new Object[]{a, character, bottom, dispatch, singletonHandle, characterHandle, initializer};
    }

    private static TypeDescriptor tuple(TypeDescriptor first) {
        return TypeDescriptor.klass(Tuple.class, first, first, EMPTY);
    }

    private static Sequential<Character> one(Character value) {
        return new Tuple<>(CHARACTER, CHARACTER, EMPTY, value, empty_.get_());
    }

    private static Iterable<Entry<ceylon.language.String, Character>, Null> named(String key, Character value) {
        return named(java.util.List.of(entry(key, value)));
    }

    private static Iterable<Entry<ceylon.language.String, Character>, Null> named(String key, Character value, String next, Character other) {
        return named(java.util.List.of(entry(key, value), entry(next, other)));
    }

    private static Entry<ceylon.language.String, Character> entry(String key, Character value) {
        return new Entry<>(STRING, CHARACTER, ceylon.language.String.instance(key), value);
    }

    private static Iterable<Entry<ceylon.language.String, Character>, Null> named(java.util.List<Entry<ceylon.language.String, Character>> entries) {
        return new ceylon.language.impl.BaseIterable<>(ENTRY, Null.$TypeDescriptor$) {
            @Override public ceylon.language.Iterator<Entry<ceylon.language.String, Character>> iterator() {
                var iterator = entries.iterator();
                return () -> iterator.hasNext() ? iterator.next() : finished_.get_();
            }
        };
    }

    private static ConstructorDispatch<?, ?> dispatch(ClassImpl<?, ?> model) throws Exception {
        var method = ClassImpl.class.getDeclaredMethod("getDispatch");
        method.setAccessible(true);
        return (ConstructorDispatch<?, ?>) method.invoke(model);
    }

    private static java.lang.reflect.Method ordinary(java.lang.Class<?> owner, java.lang.Class<?> result, java.lang.Class<?>... adapters) {
        var method = java.util.Arrays.stream(owner.getDeclaredMethods()).filter(candidate -> candidate.getReturnType() == result
                && java.util.Arrays.equals(candidate.getParameterTypes(), adapters)).findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    private static Object invoke(java.lang.reflect.Method method, Object... inputs) {
        try {
            return method.invoke(null, inputs);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException operation) throw operation;
            throw new AssertionError(e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void require(java.lang.Class<? extends Throwable> type, String message, Runnable operation) {
        try {
            operation.run();
            throw new AssertionError("unexpected successful initializer");
        } catch (RuntimeException e) {
            check(e.getClass() == type && e.getMessage().contains(message), "initializer diagnostic: " + e);
        }
    }

    private static void check(boolean valid, String label) {
        if (!valid) throw new AssertionError(label);
    }
}
