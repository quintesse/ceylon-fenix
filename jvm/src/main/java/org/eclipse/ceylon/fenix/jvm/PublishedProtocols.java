package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedLibraryExports.*;

/** Checked self-type applications available from the selected, authenticated archive. */
final class PublishedProtocols {
    record Slot(String owner, String name, List<ScalarIr.Kind> arguments, ScalarIr.Kind result, List<Integer> arities) {}

    private final Map<ClassOrInterface, String> owners = new IdentityHashMap<>();
    private final Map<Declaration, Slot> slots = new IdentityHashMap<>();

    static PublishedProtocols resolve(TypecheckResult checked, LanguageRuntime runtime) {
        var result = new PublishedProtocols();
        if (runtime == null) return result;
        for (var protocol : checked.executableNumericUnits()) {
            var declaration = protocol.declaration();
            var owner = declaration.getQualifiedNameString().replace("::", ".");
            if (declaration.getSelfType() == null || !runtime.owns(owner)) continue;
            var bindings = new IdentityHashMap<Declaration, Slot>();
            for (var member : declaration.getMembers()) {
                if (!(member instanceof TypedDeclaration typed) || !typed.isShared()) continue;
                var name = memberName(typed);
                var arguments = argumentCarriers(typed);
                var output = carrier(typed.getType());
                if (!runtime.members().contains(owner, name, descriptor(arguments, output))) break;
                var arities = new ArrayList<Integer>();
                arities.add(arguments.size());
                if (typed instanceof Function method) {
                    var parameters = method.getFirstParameterList().getParameters();
                    for (int i = parameters.size() - 1; i >= 0 && parameters.get(i).isDefaulted(); i--) {
                        if (!runtime.members().contains(owner, name, descriptor(arguments.subList(0, i), output)))
                            break;
                        arities.add(i);
                    }
                }
                bindings.put(typed, new Slot(owner, name, arguments, output, List.copyOf(arities)));
            }
            if (declaration.getMembers().stream().anyMatch(member ->
                    member instanceof TypedDeclaration && member.isShared() && !bindings.containsKey(member))) continue;
            result.owners.put(declaration, owner);
            result.slots.putAll(bindings);
        }
        return result;
    }

    String owner(Declaration declaration) { return owners.get(declaration); }
    Slot slot(Declaration declaration) { return slots.get(declaration); }

    static Declaration root(Declaration declaration) {
        while (declaration.getRefinedDeclaration() != declaration)
            declaration = declaration.getRefinedDeclaration();
        return declaration;
    }
}
