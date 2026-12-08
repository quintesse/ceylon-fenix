import ceylon.language.Callable;
import ceylon.language.List;
import ceylon.language.Sequential;
import ceylon.language.Empty;
import ceylon.language.empty_;
import ceylon.language.meta.model.Functional;
import ceylon.language.meta.model.IntersectionType;
import ceylon.language.meta.model.Qualified;
import ceylon.language.meta.model.Type;
import ceylon.language.meta.model.UnionType;
import ceylon.language.meta.model.nothingType_;
import ceylon.language.meta.typeLiteral_;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes;
import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.metadata.Variance;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class TypeMetamodelActuals {
    public static void verify() throws ReflectiveOperationException {
        var bottom = nothingType_.get_();
        var descriptor = TypeDescriptor.NothingType;
        check(typeLiteral_.<Void>typeLiteral(descriptor) == bottom && bottom.getString().equals("Nothing")
                && bottom.toString().equals("Nothing"), "native bottom object and string");
        var distinct = new Actual(bottom);
        var unrelated = new Actual(distinct);
        Type<Object> view = distinct;
        check(!unrelated.subtypeOf(view) && view.subtypeOf(unrelated),
                "inherited default dispatches on the supplied receiver");
        check(bottom.subtypeOf(distinct) && bottom.exactly(bottom) && bottom.supertypeOf(bottom)
                && !bottom.exactly(distinct) && !bottom.supertypeOf(distinct)
                && !bottom.typeOf(distinct) && !bottom.typeOf(null), "checked bottom predicates");
        check(bottom.union(descriptor, distinct) == distinct && genericUnion(bottom, descriptor, distinct) == distinct
                && bottom.intersection(descriptor, distinct) == bottom
                && genericIntersection(bottom, descriptor, distinct) == bottom, "reified argument and receiver identity");
        check(!new EqualToBottom(bottom).subtypeOf(view) && bottom.exactly(new EqualToBottom(bottom)),
                "checked equality evaluates the supplied type receiver");

        var types = typedEmpty(empty_.get_());
        var collections = new Collections(types, bottom);
        UnionType<Object> union = collections;
        IntersectionType<Object> intersection = collections;
        Functional functional = collections;
        check(union.getCaseTypes() == types && intersection.getSatisfiedTypes() == types
                && functional.getParameterTypes() == types, "real List and Sequential getter identity");

        var called = new Object();
        Qualified<Object, Object> qualified = new QualifiedActual(descriptor, called);
        Callable<Object> unary = qualified;
        check(unary.$call$(called) == called && qualified.bind(called) == qualified
                && qualified.bind(null) == null, "separate native unary and bind slots");
        var variables = Qualified.class.getAnnotation(TypeParameters.class).value();
        check(variables.length == 2 && variables[0].variance() == Variance.OUT
                && variables[0].defaultValue().equals("ceylon.language::Anything")
                && variables[1].variance() == Variance.IN
                && variables[1].defaultValue().equals("ceylon.language::Nothing"), "Qualified variance and defaults");
        var parents = Qualified.class.getAnnotation(SatisfiedTypes.class).value();
        check(parents.length == 1 && parents[0].contains("Kind") && parents[0].contains("Container")
                && parents[0].contains("Callable"), "full checked Callable application");
        var typeVariables = Type.class.getAnnotation(TypeParameters.class).value();
        check(typeVariables.length == 1 && typeVariables[0].value().equals("Target")
                && typeVariables[0].variance() == Variance.OUT, "Type owner variable");
        for (var name : java.util.List.of("union", "intersection")) {
            var method = Type.class.getMethod(name, TypeDescriptor.class, Type.class);
            var logical = method.getAnnotation(TypeInfo.class).value();
            check(method.getTypeParameters()[0].getName().equals("Other")
                    && method.getGenericParameterTypes()[1].getTypeName().endsWith("Type<? extends Other>")
                    && logical.contains("Other") && logical.contains("Target")
                    && logical.contains(name.equals("union") ? "|" : "&"), "logical and erased reified slots");
        }
    }

    @SuppressWarnings("unchecked")
    private static Sequential<Type<?>> typedEmpty(Empty empty) {
        return (Sequential<Type<?>>) (Sequential<?>) empty;
    }

    private static <Other> Type<?> genericUnion(Type<?> self, TypeDescriptor descriptor, Type<Other> other) {
        return self.union(descriptor, other);
    }

    private static <Other> Type<?> genericIntersection(Type<?> self, TypeDescriptor descriptor, Type<Other> other) {
        return self.intersection(descriptor, other);
    }

    private static class Actual implements Type<Object> {
        private final Type<?> accepted;
        Actual(Type<?> accepted) { this.accepted = accepted; }
        public boolean typeOf(Object instance) { return instance == this; }
        public boolean supertypeOf(Type<?> supplied) { return supplied == accepted; }
        public boolean exactly(Type<?> supplied) { return supplied == this; }
        public <Other> Type<?> union(TypeDescriptor descriptor, Type<? extends Other> other) { return other; }
        public <Other> Type<?> intersection(TypeDescriptor descriptor, Type<? extends Other> other) { return this; }
    }

    private static final class EqualToBottom extends Actual {
        private final Object bottom;
        EqualToBottom(Type<?> bottom) { super(bottom); this.bottom = bottom; }
        @Override public boolean equals(Object other) { return other == this || other == bottom; }
        @Override public int hashCode() { return bottom.hashCode(); }
    }

    private static final class Collections extends Actual
            implements UnionType<Object>, IntersectionType<Object>, Functional {
        private final Sequential<Type<?>> types;
        Collections(Sequential<Type<?>> types, Type<?> accepted) { super(accepted); this.types = types; }
        public List<? extends Type<?>> getCaseTypes() { return (List<? extends Type<?>>) types; }
        public List<? extends Type<?>> getSatisfiedTypes() { return (List<? extends Type<?>>) types; }
        public Sequential<? extends Type<?>> getParameterTypes() { return types; }
    }

    private static final class QualifiedActual extends AbstractCallable<Object> implements Qualified<Object, Object> {
        private final Object accepted;
        QualifiedActual(TypeDescriptor descriptor, Object accepted) {
            super(descriptor, descriptor, "qualified", (short) -1);
            this.accepted = accepted;
        }
        @Override public Object $call$(Object argument) { return argument == accepted ? argument : null; }
        @Override public Object bind(Object argument) { return argument == accepted ? this : null; }
    }

    static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
