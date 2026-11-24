package org.eclipse.ceylon.compiler.java.runtime.model;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Objects;

/** A closed nominal JVM type and its ordered arguments. */
public final class TypeDescriptor {
    private final Class<?> owner;
    private final List<TypeDescriptor> arguments;

    private TypeDescriptor(Class<?> owner, List<TypeDescriptor> arguments) {
        this.owner = owner;
        this.arguments = arguments;
    }

    public static TypeDescriptor klass(Class<?> owner, TypeDescriptor... arguments) {
        Objects.requireNonNull(owner, "Descriptor owner");
        if (owner.isArray() || owner.isPrimitive() || owner.isHidden()
                || owner.isAnonymousClass() || owner.isLocalClass()
                || owner.isMemberClass() && !Modifier.isStatic(owner.getModifiers()))
            throw new IllegalArgumentException("Unsupported nominal descriptor owner: " + owner.getTypeName());
        int arity = owner.getTypeParameters().length;
        var closed = List.of(arguments);
        if (closed.size() != arity)
            throw new IllegalArgumentException(owner.getTypeName() + " expects " + arity
                    + " descriptor arguments, received " + closed.size());
        return new TypeDescriptor(owner, closed);
    }

    public Class<?> getKlass() { return owner; }

    public List<TypeDescriptor> arguments() { return arguments; }

    @Override
    public boolean equals(Object other) {
        return other instanceof TypeDescriptor type && owner == type.owner && arguments.equals(type.arguments);
    }

    @Override
    public int hashCode() {
        return 31 * owner.hashCode() + arguments.hashCode();
    }
}
