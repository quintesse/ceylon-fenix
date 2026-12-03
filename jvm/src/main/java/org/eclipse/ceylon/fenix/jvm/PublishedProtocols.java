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
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.CheckedLibraryExports.*;

/** Checked type applications and member slots available from the authenticated archive. */
final class PublishedProtocols {
    record Slot(String owner, String name, List<ScalarIr.Kind> arguments, ScalarIr.Kind result, List<Integer> arities) {}

    private final Map<ClassOrInterface, String> owners = new IdentityHashMap<>();
    private final Map<Declaration, Slot> slots = new IdentityHashMap<>();
    private final Map<Declaration, ScalarIr.Reference> singletons = new IdentityHashMap<>();

    static PublishedProtocols resolve(TypecheckResult checked, LanguageRuntime runtime) {
        var result = new PublishedProtocols();
        if (runtime == null) return result;
        for (var protocol : checked.executableNumericUnits()) {
            var declaration = protocol.declaration();
            if (declaration.getSelfType() != null) result.index(declaration, runtime);
        }
        for (var stream : checked.executableStreamUnits()) result.index(stream.declaration(), runtime);
        var finished = checked.executableFinishedUnit();
        if (finished != null) {
            result.index(finished.baseDeclaration(), runtime);
            result.indexSingleton(finished.valueDeclaration(), runtime);
        }
        var sequences = checked.executableSequences();
        if (sequences != null) result.indexSingleton(sequences.emptyIterator().syntax().getDeclarationModel(), runtime);
        return result;
    }

    private void indexSingleton(Declaration declaration, LanguageRuntime runtime) {
        if (declaration instanceof Value value) {
            var reference = runtime.topLevels.publishedSingleton(value);
            if (reference != null) singletons.put(declaration, reference);
        }
    }

    private void index(ClassOrInterface declaration, LanguageRuntime runtime) {
        var owner = declaration.getQualifiedNameString().replace("::", ".");
        if (!runtime.owns(owner)) return;
        var bindings = new IdentityHashMap<Declaration, Slot>();
        for (var member : declaration.getMembers()) {
            if (!(member instanceof TypedDeclaration typed) || !typed.isShared()) continue;
            var name = memberName(typed);
            var arguments = argumentCarriers(typed);
            var output = carrier(typed.getType());
            if (!runtime.members().contains(owner, name, descriptor(arguments, output))) {
                if (declaration.getSelfType() != null || typed.isFormal()) return;
                continue;
            }
            var arities = new ArrayList<Integer>();
            arities.add(arguments.size());
            if (typed instanceof Function method) {
                var parameters = method.getFirstParameterList().getParameters();
                for (int i = parameters.size() - 1; i >= 0 && parameters.get(i).isDefaulted(); i--) {
                    if (!runtime.members().contains(owner, name, descriptor(arguments.subList(0, i), output))) break;
                    arities.add(i);
                }
            }
            bindings.put(typed, new Slot(owner, name, arguments, output, List.copyOf(arities)));
        }
        owners.put(declaration, owner);
        slots.putAll(bindings);
    }

    String owner(Declaration declaration) { return owners.get(declaration); }
    Slot slot(Declaration declaration) { return slots.get(declaration); }
    ScalarIr.Reference singleton(Declaration declaration) { return singletons.get(declaration); }
    void registerSingletonTypes(Map<Declaration, ScalarIr.Reference> references,
            Map<ScalarIr.Reference, Declaration> models) {
        singletons.forEach((value, reference) -> {
            var model = ((Value) value).getType().getDeclaration();
            references.putIfAbsent(model, reference);
            models.putIfAbsent(reference, model);
        });
    }

    static Declaration root(Declaration declaration) {
        while (declaration.getRefinedDeclaration() != declaration)
            declaration = declaration.getRefinedDeclaration();
        return declaration;
    }
}
