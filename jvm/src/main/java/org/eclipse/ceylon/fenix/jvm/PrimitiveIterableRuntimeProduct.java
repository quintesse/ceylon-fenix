package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.fenix.jvm.LanguageSelectionReport.Binding;
import org.eclipse.ceylon.model.typechecker.model.Declaration;

/** Checked defaults inherited by the bounded JVM BaseIterable projection. */
final class PrimitiveIterableRuntimeProduct {
    static final String OWNERS = "primitive-array-iterable-bindings.tsv";
    private static final String ITERABLE = "language/src/ceylon/language/Iterable.ceylon";
    private static final String BASE = "ceylon.language.impl.BaseIterable";
    private static final String TYPE = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String VIEW = "Lceylon/language/Iterable;";

    private record Default(String name, String member, String descriptor, String attribution) {}

    private static final List<Default> DEFAULTS = List.of(
            new Default("contains", "contains", "(Ljava/lang/Object;)Z", "Virtual any with non-null equality predicate"),
            new Default("empty", "getEmpty", "()Z", "One checked cursor read"),
            new Default("size", "getSize", "()J", "Checked count with an always-true predicate"),
            new Default("longerThan", "longerThan", "(J)Z", "Short-circuit at the checked length"),
            new Default("shorterThan", "shorterThan", "(J)Z", "Short-circuit at the checked length"),
            new Default("first", "getFirst", "()Ljava/lang/Object;", "One checked cursor read with the absence assertion"),
            new Default("last", "getLast", "()Ljava/lang/Object;", "Read first and traverse to the checked last element"),
            new Default("rest", "getRest", "()" + VIEW, "Virtual skip of one item"),
            new Default("any", "any", "(Lceylon/language/Callable;)Z", "Checked Boolean predicate with early exit"),
            new Default("by", "by", "(J)" + VIEW, "Validate step and project a lazy strided cursor"),
            new Default("defaultNullElements", "defaultNullElements", "(" + TYPE + "Ljava/lang/Object;)" + VIEW,
                    "Virtual map over the actual non-null-or-default result descriptor"),
            new Default("coalesced", "getCoalesced", "()" + VIEW, "Lazy checked null filter"));

    private PrimitiveIterableRuntimeProduct() {}

    static String bind(VerifiedLanguageSourceSet.Result selection, Map<VerifiedLanguageSourceSet.Branch, Binding> bindings) {
        var unit = SelectedArrayRuntimeProduct.unit(selection, ITERABLE);
        var checked = unit.unit().compilationUnit().getUnit();
        var owner = checked.getIterableDeclaration();
        if (!owner.getTypeParameters().getFirst().isCovariant()
                || !owner.getSatisfiedTypes().getFirst().isExactly(checked.getCategoryDeclaration().appliedType(null, List.of(checked.getObjectType()))))
            throw new IllegalStateException("Expected the checked covariant Iterable and Category<Object> parent");
        var ledger = new StringBuilder("source\tline\towner\tmember\tdescriptor\tselection\n");
        for (var slot : DEFAULTS) {
            Declaration declaration = owner.getDirectMember(slot.name(), null, false);
            if (declaration == null || !declaration.isShared() || !declaration.isDefault())
                throw new IllegalStateException("Missing checked Iterable default: " + slot.name());
            var site = unit.selectedDeclarations().stream().filter(selected -> selected.declaration().getDeclarationModel() == declaration)
                    .findFirst().orElseThrow(() -> new IllegalStateException("Missing checked Iterable source: " + slot.name()));
            bindings.put(site.branch(), new Binding(BASE, slot.member(), slot.descriptor(), slot.attribution()));
            ledger.append(ITERABLE).append('\t').append(site.branch().line()).append('\t').append(BASE).append('\t')
                    .append(slot.member()).append('\t').append(slot.descriptor()).append('\t').append(slot.attribution()).append('\n');
        }
        ledger.append(ITERABLE).append("\t294–304\t").append(BASE)
                .append("\tsequence\t()Lceylon/language/Sequential;\tInvoke the checked generic sequence materializer\n");
        ledger.append("language/src/ceylon/language/Category.ceylon\t88,103\t").append(BASE)
                .append("\tcontainsEvery,containsAny\t(Lceylon/language/Iterable;)Z\tDelegate to the original checked companion with virtual contains\n");
        ledger.append("language/src/ceylon/language/Null.ceylon\t\tceylon.language.Null")
                .append("\t$TypeDescriptor$\t").append(TYPE).append("\tNominal descriptor for the original native constructors\n");
        ledger.append(ITERABLE).append("\t1222–1241\torg.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor")
                .append("\t$withoutNull$,$withNullDefault$\t\tReify Element&Object and (Element&Object)|Default\n");
        return ledger.toString();
    }

    static String emit(String owner) {
        return """
                package ceylon.language.impl;

                import ceylon.language.AssertionError;
                import ceylon.language.Boolean;
                import ceylon.language.Callable;
                import ceylon.language.Category;
                import ceylon.language.Category$impl;
                import ceylon.language.Empty;
                import ceylon.language.Iterable;
                import ceylon.language.Iterator;
                import ceylon.language.Null;
                import ceylon.language.Sequential;
                import ceylon.language.Tuple;
                import ceylon.language.empty_;
                import ceylon.language.finished_;
                import java.util.Objects;
                import java.util.function.Function;
                import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public abstract class %1$s<Element, Absent extends Null>
                        implements Iterable<Element, Absent>, Category<Object>, ReifiedType {
                    protected final TypeDescriptor elementType;
                    private final TypeDescriptor absentType;
                    private final Category$impl<Object> category = new Category$impl<>(this);

                    public %1$s(TypeDescriptor elementType, TypeDescriptor absentType) {
                        this.elementType = Objects.requireNonNull(elementType, "Element descriptor");
                        this.absentType = Objects.requireNonNull(absentType, "Absent descriptor");
                    }

                    public TypeDescriptor $getType$() { return TypeDescriptor.klass(%1$s.class, elementType, absentType); }
                    public Category$impl<Object> $ceylon$language$Category$impl() { return category; }

                    public boolean containsAny(Iterable<? extends Object, ? extends Object> elements) {
                        return category.containsAny(elements);
                    }

                    public boolean containsEvery(Iterable<? extends Object, ? extends Object> elements) {
                        return category.containsEvery(elements);
                    }

                    public boolean contains(Object sought) {
                        return any(unary(Boolean.$TypeDescriptor$, element -> Boolean.instance(element != null && element.equals(sought))));
                    }

                    public boolean any(Callable<? extends Boolean> predicate) {
                        var cursor = iterator();
                        for (var value = cursor.next(); value != finished_.get_(); value = cursor.next())
                            if (predicate.$call$(value).booleanValue()) return true;
                        return false;
                    }

                    public boolean getEmpty() { return iterator().next() == finished_.get_(); }

                    public long getSize() {
                        var cursor = iterator();
                        long count = 0;
                        while (cursor.next() != finished_.get_()) count++;
                        return count;
                    }

                    public boolean longerThan(long length) {
                        if (length < 0) return true;
                        var cursor = iterator();
                        long count = 0;
                        while (cursor.next() != finished_.get_())
                            if (count++ == length) return true;
                        return false;
                    }

                    public boolean shorterThan(long length) {
                        if (length <= 0) return false;
                        var cursor = iterator();
                        long count = 0;
                        while (cursor.next() != finished_.get_())
                            if (++count == length) return false;
                        return true;
                    }

                    @SuppressWarnings("unchecked")
                    public Element getFirst() {
                        var first = iterator().next();
                        if (first != finished_.get_()) return (Element) first;
                        if (!absentType.containsNull())
                            throw new AssertionError("iterator for nonempty iterable must produce at least one element");
                        return null;
                    }

                    @SuppressWarnings("unchecked")
                    public Element getLast() {
                        var last = getFirst();
                        var cursor = iterator();
                        for (var value = cursor.next(); value != finished_.get_(); value = cursor.next())
                            last = (Element) value;
                        return last;
                    }

                    public Iterable<Element, ?> getRest() { return skip(1); }

                    public Sequential<? extends Element> sequence() {
                        var result = Iterable.$sequence$default(elementType, this);
                        if ((Object) result == empty_.get_() && !absentType.containsNull())
                            throw new AssertionError("nonempty stream has no elements");
                        return result;
                    }

                    public Iterable<Element, ?> by(long step) {
                        if (step <= 0) throw new AssertionError("step size must be greater than zero");
                        if (step == 1) return this;
                        return new BaseIterable<Element, Absent>(elementType, absentType) {
                            @Override public Iterator<Element> iterator() {
                                var cursor = BaseIterable.this.iterator();
                                return () -> {
                                    var first = cursor.next();
                                    for (long i = 1; i < step && cursor.next() != finished_.get_(); i++) {}
                                    return first;
                                };
                            }
                        };
                    }

                    public <Default> Iterable<? extends Object, ? extends Null> defaultNullElements(
                            TypeDescriptor defaultType, Default defaultValue) {
                        Objects.requireNonNull(defaultValue, "Default must satisfy Object");
                        var resultType = elementType.$withNullDefault$(defaultType);
                        return map(resultType, unary(resultType, value -> value == null ? defaultValue : value));
                    }

                    public Iterable<? extends Element, ? extends Object> getCoalesced() {
                        return new BaseIterable<Element, Null>(elementType.$withoutNull$(), Null.$TypeDescriptor$) {
                            @Override public Iterator<Element> iterator() {
                                var cursor = BaseIterable.this.iterator();
                                return () -> {
                                    Object value;
                                    do { value = cursor.next(); } while (value == null);
                                    return value;
                                };
                            }
                        };
                    }

                    private <Result> Callable<Result> unary(TypeDescriptor resultType, Function<Object, Result> body) {
                        var arguments = TypeDescriptor.klass(Tuple.class, elementType, elementType, TypeDescriptor.klass(Empty.class));
                        return new AbstractCallable<Result>(resultType, arguments, "Iterable callback", (short)-1) {
                            @Override public Result $call$(Object value) { return body.apply(value); }
                        };
                    }
                }
                """.formatted(owner);
    }
}
