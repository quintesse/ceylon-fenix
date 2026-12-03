package org.eclipse.ceylon.compiler.java.runtime.model;

import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;

/** Closed JVM nominal types and their unions, independent of the legacy metamodel. */
public final class TypeDescriptor {
    private enum Form { NOMINAL, UNION, BOTTOM }

    public static final TypeDescriptor NothingType = new TypeDescriptor(Form.BOTTOM, null, List.of());

    private final Form form;
    private final Class<?> owner;
    private final List<TypeDescriptor> arguments;

    private TypeDescriptor(Form form, Class<?> owner, List<TypeDescriptor> arguments) {
        this.form = form;
        this.owner = owner;
        this.arguments = arguments;
    }

    public static TypeDescriptor klass(Class<?> owner, TypeDescriptor... arguments) {
        Objects.requireNonNull(owner, "Descriptor owner");
        if (owner.isArray() || owner.isPrimitive() || owner.isHidden()
                || owner.isAnonymousClass() || owner.isLocalClass()
                || owner.isMemberClass() && !Modifier.isStatic(owner.getModifiers()))
            throw new IllegalArgumentException("Unsupported nominal descriptor owner: " + owner.getTypeName());
        var archive = TypeDescriptor.class.getProtectionDomain().getCodeSource();
        var declared = archive != null && archive.getLocation() != null
                && owner.getClassLoader() == TypeDescriptor.class.getClassLoader()
                && archive.equals(owner.getProtectionDomain().getCodeSource())
                ? owner.getDeclaredAnnotation(TypeParameters.class) : null;
        int arity = declared == null ? owner.getTypeParameters().length : declared.value().length;
        var closed = List.of(arguments);
        if (closed.size() != arity)
            throw new IllegalArgumentException(owner.getTypeName() + " expects " + arity
                    + " descriptor arguments, received " + closed.size());
        return new TypeDescriptor(Form.NOMINAL, owner, closed);
    }

    public static TypeDescriptor union(TypeDescriptor... supplied) {
        if (supplied == null || supplied.length == 0) throw new AssertionError("members can't be null or empty");
        var members = new LinkedHashSet<TypeDescriptor>();
        for (var member : supplied) {
            switch (Objects.requireNonNull(member).form) {
                case NOMINAL -> members.add(member);
                case UNION -> members.addAll(member.arguments);
                case BOTTOM -> { }
            }
        }
        return switch (members.size()) {
            case 0 -> NothingType;
            case 1 -> members.getFirst();
            default -> new TypeDescriptor(Form.UNION, null, List.copyOf(members));
        };
    }

    public Class<?> getKlass() {
        if (form != Form.NOMINAL) throw new IllegalStateException("Descriptor has no nominal JVM owner");
        return owner;
    }

    public TypeDescriptor[] getMembers() {
        if (form != Form.UNION) throw new IllegalStateException("Descriptor is not a union");
        return arguments.toArray(TypeDescriptor[]::new);
    }

    public List<TypeDescriptor> arguments() { return arguments; }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof TypeDescriptor type) || form != type.form) return false;
        return switch (form) {
            case NOMINAL -> owner == type.owner && arguments.equals(type.arguments);
            case UNION -> arguments.size() == type.arguments.size() && arguments.containsAll(type.arguments);
            case BOTTOM -> true;
        };
    }

    @Override
    public int hashCode() {
        return switch (form) {
            case NOMINAL -> 31 * owner.hashCode() + arguments.hashCode();
            case UNION -> Set.copyOf(arguments).hashCode();
            case BOTTOM -> 0;
        };
    }
}
