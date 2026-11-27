package org.eclipse.ceylon.fenix.jvm;

import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;

/** Emits the checked listed head and spread receiver as a lazy Iterable. */
final class IterableFollowRuntimeProduct {
    private IterableFollowRuntimeProduct() {}

    static void emit(Tree.InterfaceDefinition checked, Map<String, String> generated) {
        var owner = checked.getDeclarationModel();
        var unit = owner.getUnit();
        var declaration = owner.getDirectMember("follow", null, false);
        if (!(declaration instanceof Function method) || method.getTypeParameters().size() != 1
                || method.getParameterLists().size() != 1 || method.getFirstParameterList().getParameters().size() != 1)
            throw new IllegalStateException("Unexpected checked Iterable.follow signature");
        var head = method.getFirstParameterList().getParameters().getFirst().getModel();
        var other = method.getTypeParameters().getFirst().getType();
        var element = owner.getTypeParameters().getFirst().getType();
        var result = method.getType().getSupertype(owner);
        var arguments = result.getTypeArgumentList();
        if (!head.getType().isExactly(other) || !arguments.getFirst().isUnion()
                || arguments.getFirst().getCaseTypes().size() != 2
                || arguments.getFirst().getCaseTypes().stream().noneMatch(element::isExactly)
                || arguments.getFirst().getCaseTypes().stream().noneMatch(other::isExactly)
                || !arguments.getLast().isNothing())
            throw new IllegalStateException("Unexpected checked Iterable.follow type arguments");
        var syntax = checked.getInterfaceBody().getStatements().stream()
                .filter(node -> node instanceof Tree.MethodDeclaration candidate && candidate.getDeclarationModel() == method)
                .map(Tree.MethodDeclaration.class::cast).findFirst().orElseThrow();
        if (!(syntax.getSpecifierExpression() instanceof Tree.LazySpecifierExpression lazy)
                || !(lazy.getExpression().getTerm() instanceof Tree.SequenceEnumeration sequence)
                || sequence.getSequencedArgument().getPositionalArguments().size() != 2
                || !(sequence.getSequencedArgument().getPositionalArguments().getFirst() instanceof Tree.ListedArgument listed)
                || !(listed.getExpression().getTerm() instanceof Tree.BaseMemberExpression read) || read.getDeclaration() != head
                || !(sequence.getSequencedArgument().getPositionalArguments().getLast() instanceof Tree.SpreadArgument spread)
                || !(spread.getExpression().getTerm() instanceof Tree.This receiver)
                || receiver.getTypeModel().getDeclaration() != owner || owner != unit.getIterableDeclaration())
            throw new IllegalStateException("Unexpected checked Iterable.follow body");
        generated.compute("ceylon/language/Iterable.java", (path, source) -> {
            var end = source.indexOf("\n}\n");
            return source.substring(0, end) + """

                    @org.eclipse.ceylon.compiler.java.metadata.TypeInfo("{Element|Other+}")
                    @org.eclipse.ceylon.compiler.java.metadata.TypeParameters({
                        @org.eclipse.ceylon.compiler.java.metadata.TypeParameter("Other")})
                    default <Other> Iterable<java.lang.Object, java.lang.Void> follow(
                            @org.eclipse.ceylon.compiler.java.metadata.Ignore org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor element,
                            @org.eclipse.ceylon.compiler.java.metadata.Ignore org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor other,
                            @org.eclipse.ceylon.compiler.java.metadata.Name("head") Other head) {
                        return new Follow(element.$spreadUnion$(other), head, this);
                    }
                """.stripTrailing() + source.substring(end);
        });
        generated.put("ceylon/language/Follow.java", """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                final class Follow implements Iterable<java.lang.Object, java.lang.Void>, ReifiedType {
                    private final TypeDescriptor element;
                    private final java.lang.Object head;
                    private final Iterable<?, ?> tail;

                    Follow(TypeDescriptor element, java.lang.Object head, Iterable<?, ?> tail) {
                        this.element = element;
                        this.head = head;
                        this.tail = tail;
                    }

                    @Override
                    public TypeDescriptor $getType$() {
                        return TypeDescriptor.klass(Iterable.class, element, TypeDescriptor.nothing());
                    }

                    @Override
                    public Iterator<java.lang.Object> iterator() {
                        return new Iterator<>() {
                            private Iterable<?, ?> pending = Follow.this;
                            private Iterator<?> cursor;
                            private boolean finished;

                            @Override
                            public java.lang.Object next() {
                                if (pending instanceof Follow step) {
                                    pending = step.tail;
                                    return step.head;
                                }
                                if (finished) return finished_.get_();
                                if (cursor == null) {
                                    cursor = pending.iterator();
                                    pending = null;
                                }
                                var result = cursor.next();
                                finished = result == finished_.get_();
                                return result;
                            }
                        };
                    }
                }
                """);
    }
}
