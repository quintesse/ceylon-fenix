package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Reified virtual members linked from checked declarations to the authenticated runtime interface. */
final class ReifiedIterableMembers {
    static final Reference CALLABLE = new Reference(LanguageRuntime.CALLABLE);
    private static final String ERASED_CALLBACK = "$reifiedMemberCallback";

    record Binding(String name, List<Kind> parameters, Kind result) {}
    private record Method(String name, String descriptor) {}

    private final Set<Method> interfaceMethods;

    ReifiedIterableMembers(byte[] bytes) {
        var owner = ClassFile.of().parse(bytes);
        if (!owner.thisClass().asInternalName().equals(LanguageRuntime.ITERABLE.replace('.', '/'))
                || !owner.flags().has(AccessFlag.INTERFACE) || !owner.flags().has(AccessFlag.PUBLIC))
            throw new IllegalStateException("Invalid public Iterable JVM owner");
        var methods = new HashSet<Method>();
        for (var method : owner.methods()) {
            if (method.flags().has(AccessFlag.PUBLIC) && !method.flags().has(AccessFlag.STATIC)
                    && !method.flags().has(AccessFlag.BRIDGE) && !method.flags().has(AccessFlag.SYNTHETIC))
                methods.add(new Method(method.methodName().stringValue(), method.methodType().stringValue()));
        }
        interfaceMethods = Set.copyOf(methods);
    }

    static boolean direct(Tree.StaticMemberOrTypeExpression member) {
        return member instanceof Tree.BaseMemberExpression
                || member instanceof Tree.QualifiedMemberExpression qualified && !qualified.getStaticMethodReference()
                    && qualified.getMemberOperator() instanceof Tree.MemberOp;
    }

    Binding resolve(Declaration target) {
        if (!(target instanceof Function method) || method.getTypeParameters().size() != 1
                || !(method.getRefinedDeclaration() instanceof Function root)) return null;
        var unit = method.getUnit();
        var owner = unit.getIterableDeclaration();
        if (root.getContainer() != owner || root != owner.getDirectMember(root.getName(), null, false)
                || root.getTypeParameters().size() != 1 || root.getParameterLists().size() != 1) return null;
        var variable = root.getTypeParameters().getFirst();
        if (variable.isConstrained() || variable.isDefaulted() || variable.isTypeConstructor()) return null;

        var result = resultCarrier(root.getType(), variable, unit);
        if (result == null) return null;
        var physical = new ArrayList<Kind>();
        for (var formal : root.getFirstParameterList().getParameters()) {
            if (formal.isDefaulted() || formal.isSequenced()) return null;
            var type = root.getTypedReference().getTypedParameter(formal).getFullType().resolveAliases();
            if (type.isExactly(variable.getType())) physical.add(Kind.ERASED);
            else if (positions(type, unit) != null && unit.getCallableReturnType(type).isExactly(variable.getType()))
                physical.add(CALLABLE);
            else return null;
        }
        if (!physical.contains(CALLABLE)) return null;
        var descriptor = new StringBuilder("(").append(descriptor(NominalDescriptor.TYPE));
        physical.forEach(parameter -> descriptor.append(descriptor(parameter)));
        descriptor.append(")").append(descriptor(result));
        return interfaceMethods.contains(new Method(root.getName(), descriptor.toString()))
                ? new Binding(root.getName(), List.copyOf(physical), result) : null;
    }

    private static String descriptor(Kind kind) {
        return kind == Kind.ERASED ? "Ljava/lang/Object;"
                : "L" + ((Reference) kind).binding().replace('.', '/') + ";";
    }

    static Kind resultCarrier(Type raw, TypeParameter variable, Unit unit) {
        var type = raw.resolveAliases();
        if (type.isExactly(variable.getType())) return Kind.ERASED;
        if (type.getDeclaration() != unit.getIterableDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var arguments = type.getTypeArgumentList();
        var absent = arguments.getLast();
        return arguments.getFirst().isExactly(variable.getType()) && (absent.isNothing()
                || absent.isExactly(unit.getNullType())
                || absent.getDeclaration() == unit.getIterableDeclaration().getTypeParameters().getLast())
                ? LinkedMapRuntime.ITERABLE : null;
    }

    static Type iterable(Type type, Unit unit) {
        var iterable = type == null ? null : type.getSupertype(unit.getIterableDeclaration());
        if (iterable == null || !iterable.getVarianceOverrides().isEmpty()) return null;
        var absent = iterable.getTypeArgumentList().getLast();
        return absent.isExactly(unit.getNullType()) || absent.isNothing() ? iterable : null;
    }

    static Kind scalar(Type type, Unit unit) {
        if (type == null) return null;
        if (type.isExactly(unit.getCharacterType())) return Kind.CHARACTER;
        return type.isExactly(unit.getIntegerType()) ? Kind.INTEGER : null;
    }

    private static List<Type> positions(Type callable, Unit unit) {
        if (callable.getDeclaration() != unit.getCallableDeclaration() || !callable.getVarianceOverrides().isEmpty())
            return null;
        var positions = unit.getCallableArgumentTypes(callable);
        return !positions.isEmpty() && positions.size() <= 2
                && unit.getCallableTuple(callable).isExactly(unit.getTupleType(positions, null, -1)) ? positions : null;
    }

    static Callable refinementCallback(Type raw, TypeParameter variable, Kind variableCarrier, Unit unit) {
        var type = raw.resolveAliases();
        var positions = positions(type, unit);
        if (positions == null || !unit.getCallableReturnType(type).isExactly(variable.getType())) return null;
        var parameters = new ArrayList<Logical>();
        for (var position : positions) {
            var carrier = position.isExactly(variable.getType()) ? variableCarrier : scalar(position, unit);
            if (carrier == null) return null;
            parameters.add(new Logical(carrier, List.of()));
        }
        return new Callable(ERASED_CALLBACK, new Logical(variableCarrier, List.of()), parameters);
    }

    static boolean refinementCallback(Kind kind) {
        return kind instanceof Callable callable && callable.binding().equals(ERASED_CALLBACK);
    }
}
