package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Direct bindings to the checked Array declarations, restricted to the Float application. */
final class LinkedFloatArray {
    static final Reference CARRIER = new Reference(FloatArrayRuntimeProduct.OWNER, List.of(Kind.FLOAT));
    static final Reference SIZE_MARKER = new Reference(FloatArrayRuntimeProduct.OWNER + ".ofSize_");

    enum Slot { READ, SET, SIZE, EMPTY, ITERATOR, REST }
    record Construction(List<Parameter> formals, boolean sized) {}

    private LinkedFloatArray() {}

    static boolean exact(Type source, Unit unit) {
        if (source == null) return false;
        var type = source.resolveAliases();
        var owner = unit.getArrayDeclaration();
        if (type.getDeclaration() != owner) {
            if (!(owner.getDirectMember("ofSize", null, false) instanceof Function sized)
                    || type.getDeclaration() != sized.getTypeDeclaration()) return false;
            type = type.getSupertype(owner);
        }
        return type != null && type.getVarianceOverrides().isEmpty() && type.getTypeArgumentList().size() == 1
                && type.getTypeArgumentList().getFirst().isExactly(unit.getFloatType());
    }

    static Construction constructor(Tree.InvocationExpression call) {
        var unit = call.getUnit();
        if (!exact(call.getTypeModel(), unit) || !(unit.getArrayDeclaration() instanceof Class owner)) return null;
        if (call.getPrimary() instanceof Tree.BaseTypeExpression base && base.getDeclaration() == owner
                || call.getPrimary() instanceof Tree.QualifiedTypeExpression type && type.getDeclaration() == owner
                        && type.getPrimary() instanceof Tree.Package)
            return new Construction(owner.getDefaultConstructor().getParameterList().getParameters(), false);
        if (call.getPrimary() instanceof Tree.QualifiedMemberExpression access
                && access.getMemberOperator() instanceof Tree.MemberOp
                && access.getPrimary() instanceof Tree.StaticMemberOrTypeExpression qualifier
                && qualifier.getDeclaration() == owner
                && access.getDeclaration() == owner.getDirectMember("ofSize", null, false)
                && access.getDeclaration() instanceof Function sized)
            return new Construction(sized.getFirstParameterList().getParameters(), true);
        return null;
    }

    static Slot slot(Tree.QualifiedMemberExpression access) {
        var unit = access.getUnit();
        if (access.getStaticMethodReference() || !(access.getMemberOperator() instanceof Tree.MemberOp)
                || !exact(access.getPrimary().getTypeModel(), unit) || access.getDeclaration() == null) return null;
        var owner = unit.getArrayDeclaration();
        var member = access.getDeclaration();
        if (member != owner.getMember(member.getName(), null, false)) return null;
        return switch (member.getName()) {
            case "getFromFirst" -> Slot.READ;
            case "set" -> Slot.SET;
            case "size" -> Slot.SIZE;
            case "empty" -> Slot.EMPTY;
            case "iterator" -> Slot.ITERATOR;
            case "rest" -> Slot.REST;
            default -> null;
        };
    }

    static boolean index(Tree.IndexExpression index) {
        return index.getElementOrRange() instanceof Tree.Element element
                && exact(index.getPrimary().getTypeModel(), index.getUnit())
                && element.getExpression().getTypeModel().isExactly(index.getUnit().getIntegerType());
    }

    static List<Tree.Expression> listed(Tree.SequencedArgument arguments, Unit unit) {
        if (arguments == null || arguments.getPositionalArguments().isEmpty()) return null;
        var elements = new ArrayList<Tree.Expression>();
        for (var argument : arguments.getPositionalArguments()) {
            if (!(argument instanceof Tree.ListedArgument item)
                    || !item.getExpression().getTypeModel().isExactly(unit.getFloatType())) return null;
            elements.add(item.getExpression());
        }
        return List.copyOf(elements);
    }
}

