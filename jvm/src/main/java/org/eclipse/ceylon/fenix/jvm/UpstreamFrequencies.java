package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Kind;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

/** The applied frequency Map and Entry carriers supported by upstream applications. */
final class UpstreamFrequencies {
    private UpstreamFrequencies() {}

    static final String CALL = "$upstreamFrequencies";
    static final String STRING_VIEW = "$upstreamStringIterable";
    static final String MAP_OWNER = "ceylon.language.Map";
    static final String ENTRY_OWNER = "ceylon.language.Entry";

    static Reference map(Type type, Unit unit) {
        if (type.getDeclaration() != unit.getMapDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var arguments = type.getTypeArgumentList();
        if (arguments.size() != 2 || !arguments.getLast().isExactly(unit.getIntegerType())) return null;
        var key = arguments.getFirst();
        var box = key.isExactly(unit.getStringType()) ? new Reference(LanguageRuntime.STRING) : UpstreamIteration.elementBox(key, unit);
        if (box == null || box.equals(ScalarIr.OBJECT)) return null;
        return new Reference(MAP_OWNER, List.of(box, new Reference(LanguageRuntime.INTEGER)));
    }

    static boolean map(Kind kind) {
        return kind instanceof Reference ref && ref.binding().equals(MAP_OWNER) && ref.arguments().size() == 2;
    }

    static Reference entryForMap(Kind kind) {
        return map(kind) ? new Reference(ENTRY_OWNER, ((Reference) kind).arguments()) : null;
    }

    static boolean entry(Kind kind) {
        return kind instanceof Reference ref && ref.binding().equals(ENTRY_OWNER) && ref.arguments().size() == 2;
    }

    static Tree.Expression indexKey(Tree.IndexExpression index) {
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.Element key)
                || !lookupReceiver(index.getPrimary(), index.getUnit())) return null;
        return key.getExpression();
    }

    static boolean get(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        return !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && member.getDeclaration() != null
                && member.getDeclaration() == unit.getMapDeclaration().getDirectMember("get", null, false)
                && lookupReceiver(member.getPrimary(), unit);
    }

    private static boolean lookupReceiver(Tree.Term receiver, Unit unit) {
        return receiver.getTypeModel() != null && map(receiver.getTypeModel().resolveAliases(), unit) != null;
    }

    static Reference call(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null) return null;
        var unit = call.getUnit();
        if (member.getDeclaration().getRefinedDeclaration() != unit.getIterableDeclaration()
                .getDirectMember("frequencies", null, false)) return null;
        var type = call.getTypeModel().resolveAliases();
        var map = map(type, unit);
        if (map == null) return null;
        var element = UpstreamIteration.element(member.getPrimary().getTypeModel().resolveAliases(), unit);
        return element != null && element.isExactly(type.getTypeArgumentList().getFirst()) ? map : null;
    }
}
