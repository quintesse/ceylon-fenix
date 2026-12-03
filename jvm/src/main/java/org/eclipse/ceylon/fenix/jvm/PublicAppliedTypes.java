package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** JVM carriers for checked, applied Map and Entry types. */
final class PublicAppliedTypes {
    static final String MAP = "ceylon.language.Map";
    static final String ENTRY = "ceylon.language.Entry";

    static Reference map(Type type, Unit unit) {
        if (type == null || type.getDeclaration() != unit.getMapDeclaration()
                || !type.getVarianceOverrides().isEmpty() || type.getTypeArgumentList().size() != 2) return null;
        var arguments = new ArrayList<Kind>();
        for (var argument : type.getTypeArgumentList()) {
            var box = argument.isExactly(unit.getStringType()) ? new Reference(LanguageRuntime.STRING)
                    : UpstreamIteration.elementBox(argument, unit);
            if (box == null) return null;
            arguments.add(box);
        }
        return new Reference(MAP, List.copyOf(arguments));
    }

    static boolean map(Kind kind) { return applied(kind, MAP); }
    static boolean entry(Kind kind) { return applied(kind, ENTRY); }

    static Reference entryForMap(Kind kind) {
        return map(kind) ? new Reference(ENTRY, ((Reference) kind).arguments()) : null;
    }

    private static boolean applied(Kind kind, String binding) {
        return kind instanceof Reference ref && ref.binding().equals(binding) && ref.arguments().size() == 2;
    }
}
