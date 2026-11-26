package org.eclipse.ceylon.compiler.java.runtime.model;

import ceylon.language.Character;
import ceylon.language.Integer;
import ceylon.language.Null;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;

/** Closed nominal applications and the Integer|Null and Character|Null projections, and the checked bottom type. */
public final class TypeDescriptor {
    private static final TypeDescriptor NOTHING = new TypeDescriptor(null, List.of());
    private final Class<?> owner;
    private final List<TypeDescriptor> components;

    private TypeDescriptor(Class<?> owner, List<TypeDescriptor> components) {
        this.owner = owner;
        this.components = components;
    }

    public static TypeDescriptor klass(Class<?> owner, TypeDescriptor... arguments) {
        Objects.requireNonNull(owner, "Descriptor owner");
        if (owner.isArray() || owner.isPrimitive() || owner.isHidden()
                || owner.isAnonymousClass() || owner.isLocalClass()
                || owner.isMemberClass() && !Modifier.isStatic(owner.getModifiers()))
            throw new IllegalArgumentException("Unsupported nominal descriptor owner: " + owner.getTypeName());
        // The native Java signature erases the Ceylon Arguments parameter.
        int arity = owner == AbstractCallable.class ? 2 : owner.getTypeParameters().length;
        var closed = List.of(arguments);
        if (closed.size() != arity)
            throw new IllegalArgumentException(owner.getTypeName() + " expects " + arity
                    + " descriptor arguments, received " + closed.size());
        return new TypeDescriptor(owner, closed);
    }

    public static TypeDescriptor nothing() {
        return NOTHING;
    }

    public boolean containsNull() {
        return owner == Null.class || owner == null && components.stream().anyMatch(TypeDescriptor::containsNull);
    }

    public static TypeDescriptor union(TypeDescriptor... members) {
        var alternatives = List.of(members);
        if (alternatives.size() != 2 || !alternatives.contains(klass(Null.class))
                || !(alternatives.contains(klass(Integer.class)) || alternatives.contains(klass(Character.class))))
            throw new IllegalArgumentException("Only Integer|Null and Character|Null union descriptors are supported");
        return new TypeDescriptor(null, alternatives);
    }

    public Class<?> getKlass() {
        if (owner == null) throw new IllegalStateException("A union or bottom descriptor has no nominal owner");
        return owner;
    }

    public List<TypeDescriptor> arguments() {
        if (owner == null) throw new IllegalStateException("A union descriptor has alternatives");
        return components;
    }

    public TypeDescriptor[] getMembers() {
        if (owner != null || this == NOTHING) throw new IllegalStateException("Only a union descriptor has alternatives");
        return components.toArray(TypeDescriptor[]::new);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TypeDescriptor type && owner == type.owner
                && (owner == null ? components.size() == type.components.size() && components.containsAll(type.components) : components.equals(type.components));
    }

    @Override
    public int hashCode() {
        return owner == null ? Set.copyOf(components).hashCode() : 31 * owner.hashCode() + components.hashCode();
    }
}
