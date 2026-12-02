package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Reified virtual members linked from checked declarations to the authenticated runtime interface. */
final class ReifiedIterableMembers {
    static final Reference CALLABLE = new Reference(LanguageRuntime.CALLABLE);
    private static final String ERASED_CALLBACK = "$reifiedMemberCallback";

    record Binding(String name, List<Kind> parameters, Kind result) {}
    private final JvmInstanceMembers members;

    ReifiedIterableMembers(JvmInstanceMembers members) {
        this.members = members;
    }

    boolean binds(String owner, Declaration target, String name, String descriptor) {
        return target != null && target.getContainer() instanceof org.eclipse.ceylon.model.typechecker.model.TypeDeclaration model
                && model.getQualifiedNameString().replace("::", ".").equals(owner)
                && members.contains(owner, name, descriptor);
    }

    Binding appliedResult(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member) || !direct(member)
                || !(member.getDeclaration() instanceof Function method) || !method.getTypeParameters().isEmpty()
                || method.getParameterLists().size() != 1 || !method.getFirstParameterList().getParameters().isEmpty()
                || method.getRefinedDeclaration().getContainer() != call.getUnit().getIterableDeclaration()) return null;
        var result = PublicAppliedTypes.map(call.getTypeModel().resolveAliases(), call.getUnit());
        if (result == null || !members.contains(LanguageRuntime.ITERABLE, method.getName(), "()" + descriptor(result)))
            return null;
        return new Binding(method.getName(), List.of(), result);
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
        return members.contains(LanguageRuntime.ITERABLE, root.getName(), descriptor.toString())
                ? new Binding(root.getName(), List.copyOf(physical), result) : null;
    }

    private static String descriptor(Kind kind) {
        if (kind == Kind.ERASED) return "Ljava/lang/Object;";
        if (kind == Kind.INTEGER) return "J";
        if (kind == Kind.BOOLEAN) return "Z";
        return "L" + ((Reference) kind).binding().replace('.', '/') + ";";
    }

    Binding resolveOrdinary(Declaration target) {
        if (!(target instanceof Function method) || !method.getTypeParameters().isEmpty()
                || !(method.getRefinedDeclaration() instanceof Function root)) return null;
        var unit = method.getUnit();
        var owner = unit.getIterableDeclaration();
        if (root.getContainer() != owner || root != owner.getDirectMember(root.getName(), null, false)
                || root.getParameterLists().size() != 1) return null;
        var element = owner.getTypeParameters().getFirst().getType();
        var expectedResult = root.getType().resolveAliases();
        Kind result;
        if (expectedResult.isExactly(unit.getIntegerType())) result = Kind.INTEGER;
        else if (expectedResult.isExactly(unit.getBooleanType())) result = Kind.BOOLEAN;
        else if (expectedResult.getDeclaration() == owner
                && expectedResult.getTypeArgumentList().getFirst().isExactly(element)) result = UpstreamIteration.PUBLIC_ITERABLE;
        else return null;
        var physical = new ArrayList<Kind>();
        for (var formal : root.getFirstParameterList().getParameters()) {
            if (formal.isDefaulted() || formal.isSequenced()) return null;
            var type = root.getTypedReference().getTypedParameter(formal).getFullType().resolveAliases();
            if (type.isExactly(unit.getIntegerType())) physical.add(Kind.INTEGER);
            else {
                var arguments = positions(type, unit);
                if (arguments == null || arguments.size() != 1 || !arguments.getFirst().isExactly(element)
                        || !unit.getCallableReturnType(type).isExactly(unit.getBooleanType())) return null;
                physical.add(CALLABLE);
            }
        }
        var descriptor = new StringBuilder("(");
        physical.forEach(parameter -> descriptor.append(descriptor(parameter)));
        descriptor.append(")").append(descriptor(result));
        return members.contains(LanguageRuntime.ITERABLE, root.getName(), descriptor.toString())
                ? new Binding(root.getName(), List.copyOf(physical), result) : null;
    }

    Binding resolveRead(Declaration target) {
        if (!(target instanceof Value value) || !(value.getRefinedDeclaration() instanceof Value root)) return null;
        var unit = value.getUnit();
        var owner = unit.getIterableDeclaration();
        if (root.getContainer() != owner || root != owner.getDirectMember(root.getName(), null, false)) return null;
        var logical = root.getType().resolveAliases();
        var element = owner.getTypeParameters().getFirst().getType();
        var absent = owner.getTypeParameters().getLast().getType();
        Kind result;
        if (logical.isExactly(unit.getIntegerType())) result = Kind.INTEGER;
        else if (logical.isExactly(unit.getBooleanType())) result = Kind.BOOLEAN;
        else if (logical.isExactly(element) || logical.isUnion() && logical.getCaseTypes().size() == 2
                && logical.getCaseTypes().stream().anyMatch(type -> type.isExactly(element))
                && logical.getCaseTypes().stream().anyMatch(type -> type.isExactly(absent))) result = Kind.ERASED;
        else return null;
        var name = SourceLibrarySymbols.getter(root.getName());
        return members.contains(LanguageRuntime.ITERABLE, name, "()" + descriptor(result))
                ? new Binding(name, List.of(), result) : null;
    }

    Binding iterableRead(Declaration target) {
        if (!(target instanceof Value value) || !(value.getRefinedDeclaration() instanceof Value root)) return null;
        var owner = value.getUnit().getIterableDeclaration();
        if (root.getContainer() != owner || root != owner.getDirectMember(root.getName(), null, false)
                || root.getType().resolveAliases().getDeclaration() != owner) return null;
        var name = SourceLibrarySymbols.getter(root.getName());
        var result = UpstreamIteration.PUBLIC_ITERABLE;
        return members.contains(LanguageRuntime.ITERABLE, name, "()" + descriptor(result))
                ? new Binding(name, List.of(), result) : null;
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
                ? UpstreamIteration.PUBLIC_ITERABLE : null;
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
