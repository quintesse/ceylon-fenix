package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Constructor;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked fixed-index operations and concrete reified carriers for the selected profile. */
final class LinkedSearchableList {
    static final Reference CHARACTERS = new Reference(FloatArrayRuntimeProduct.OWNER, List.of(Kind.CHARACTER));

    record Call(Tree.QualifiedMemberExpression member, Function method, boolean text) {
        boolean range() { return RANGES.contains(method.getName()); }
        boolean indexResult() { return range() && !method.getName().equals("includes"); }
        boolean hasPattern() { return !method.getName().equals("occursAt"); }
        int patternIndex() { return range() ? 0 : 1; }

        java.util.LinkedHashMap<org.eclipse.ceylon.model.typechecker.model.Parameter, Tree.Expression> arguments(
                Tree.InvocationExpression site) {
            var formals = method.getFirstParameterList().getParameters();
            var written = CheckedArguments.written(site, formals);
            if (written == null || !written.containsKey(formals.getFirst()) || !range() && written.size() != 2)
                return null;
            return written;
        }
    }

    private static final Set<String> RANGES = Set.of("includes", "firstInclusion", "lastInclusion");

    private LinkedSearchableList() {}

    static Reference array(Type raw, Unit unit) {
        if (raw == null) return null;
        var type = raw.resolveAliases();
        if (type.getDeclaration() instanceof Constructor) type = type.getSupertype(unit.getArrayDeclaration());
        if (LinkedIterableLoops.array(type, unit)) return LinkedIterableLoops.ARRAY;
        if (type == null) return null;
        if (type.getDeclaration() != unit.getArrayDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        return type.getTypeArgumentList().getFirst().isExactly(unit.getCharacterType()) ? CHARACTERS : null;
    }

    static SourceLibrarySymbols.TypeUse signature(Type raw, Unit unit) {
        if (!CHARACTERS.equals(array(raw, unit))) return null;
        return new SourceLibrarySymbols.TypeUse(CHARACTERS.binding() + "<" + LanguageRuntime.CHARACTER + ">",
                CHARACTERS.binding(), raw.asString(), Set.of(CHARACTERS.binding(), LanguageRuntime.CHARACTER));
    }

    static boolean empty(Type type) {
        return LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type));
    }

    static boolean pattern(Type raw, Unit unit) {
        return array(raw, unit) != null || LinkedString.exact(raw, unit) || empty(raw);
    }

    static Call call(Tree.InvocationExpression site, boolean ranges) {
        if (!(site.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getDeclaration() instanceof Function method)) return null;
        var unit = site.getUnit();
        var receiver = member.getPrimary().getTypeModel();
        var text = LinkedString.exact(receiver, unit);
        if (!text && array(receiver, unit) == null) return null;
        var name = method.getName();
        if (!name.equals("occursAt") && !name.equals("includesAt") && !(ranges && RANGES.contains(name))) return null;
        var searchable = unit.getLanguageModuleDeclaration("SearchableList");
        if (!(searchable instanceof org.eclipse.ceylon.model.typechecker.model.TypeDeclaration type)) return null;
        var formal = type.getDirectMember(name, null, false);
        if (method != formal && method.getRefinedDeclaration() != formal) return null;
        return new Call(member, method, text);
    }
}
