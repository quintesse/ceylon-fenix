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
    record Slot(String owner, String name, List<ScalarIr.Kind> arguments, ScalarIr.Kind result, List<Integer> arities, boolean abstractMethod) {}

    private final Map<ClassOrInterface, String> owners = new IdentityHashMap<>();
    private final Map<Declaration, Slot> slots = new IdentityHashMap<>();
    private boolean unaryCallable;
    private boolean nativeBooleanBox;
    private final Map<Declaration, ScalarIr.Reference> singletons = new IdentityHashMap<>();

    static PublishedProtocols resolve(TypecheckResult checked, LanguageRuntime runtime) {
        var result = new PublishedProtocols();
        if (runtime == null) return result;
        result.unaryCallable = !runtime.isUpstream() && runtime.members().contains(LanguageRuntime.CALLABLE,
                "$call$", "(Ljava/lang/Object;)Ljava/lang/Object;");
        result.nativeBooleanBox = nativeBooleanBox(runtime);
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
        if (sequences != null) {
            result.indexSingleton(sequences.emptyIterator().syntax().getDeclarationModel(), runtime);
            for (var owner : List.of(sequences.list(), sequences.sequential(), sequences.sequence()))
                result.index(owner.declaration(), runtime);
        }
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
            if (!runtime.members().contains(owner, name, descriptor(arguments, output)) && typed instanceof Function method
                    && PublishedProtocols.root(method) instanceof Function inherited && inherited != method) {
                var bridged = new ArrayList<>(arguments);
                for (int i = 0; i < arguments.size(); i++) {
                    var original = formalType(inherited.getFirstParameterList().getParameters().get(i));
                    if (arguments.get(i) == ScalarIr.Kind.INTEGER && original.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.TypeParameter)
                        bridged.set(i, new ScalarIr.Reference("java.lang.Long"));
                }
                arguments = List.copyOf(bridged);
            }
            var boxedResult = optionalHostScalar(typed.getType());
            if (boxedResult == null && typed instanceof Value && typed.isActual() && root(typed) instanceof Value inherited)
                boxedResult = optionalHostScalar(inherited.getType());
            if (boxedResult != null && !runtime.members().contains(owner, name, descriptor(arguments, output)))
                output = new ScalarIr.Reference(boxedResult.erasure());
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
            bindings.put(typed, new Slot(owner, name, arguments, output, List.copyOf(arities),
                    runtime.members().abstractInstance(owner, name, descriptor(arguments, output))));
        }
        owners.put(declaration, owner);
        slots.putAll(bindings);
        for (var parent : declaration.getSatisfiedTypes()) if (parent.getDeclaration() instanceof ClassOrInterface inherited
                && !owners.containsKey(inherited)) index(inherited, runtime);
    }

    boolean unaryCallable() { return unaryCallable; }
    boolean nativeBooleanBox() { return nativeBooleanBox; }
    static boolean nativeBooleanBox(LanguageRuntime runtime) {
        return !runtime.isUpstream()
                && runtime.members().contains(LanguageRuntime.BOOLEAN, "booleanValue", "()Z")
                && runtime.members().containsStatic(LanguageRuntime.BOOLEAN, "instance", "(Z)Lceylon/language/Boolean;");
    }

    Slot index(org.eclipse.ceylon.compiler.typechecker.tree.Tree.IndexExpression index) {
        if (index.getAssigned() || !(index.getElementOrRange() instanceof org.eclipse.ceylon.compiler.typechecker.tree.Tree.Element element))
            return null;
        var type = index.getPrimary().getTypeModel().resolveAliases();
        if (owner(type.getDeclaration()) == null) return null;
        var unit = index.getUnit();
        var correspondence = unit.getCorrespondenceDeclaration();
        var applied = type.getSupertype(correspondence);
        if (applied == null || applied.getTypeArgumentList().isEmpty()
                || !applied.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType())
                || !element.getExpression().getTypeModel().isExactly(unit.getIntegerType())) return null;
        var root = correspondence.getDirectMember("get", null, false);
        var member = type.getDeclaration().getMember(root.getName(), null, false);
        return member != null && root(member) == root ? slot(member) : null;
    }

    String owner(Declaration declaration) { return owners.get(declaration); }
    Slot slot(Declaration declaration) { return slots.get(declaration); }
    java.util.Set<Declaration> slotDeclarations() { return slots.keySet(); }
    boolean implementsArchiveContracts(ClassOrInterface model, java.util.function.Predicate<Declaration> sourceImplementation) {
        for (var entry : slots.entrySet()) {
            var required = entry.getKey();
            if (!entry.getValue().abstractMethod() || model.getType().getSupertype((ClassOrInterface) required.getContainer()) == null)
                continue;
            var implementation = model.getMember(required.getName(), null, false);
            var owned = slots.get(implementation);
            if (implementation == null || root(implementation) != root(required)
                    || !(sourceImplementation.test(implementation) && !implementation.isFormal() || owned != null && !owned.abstractMethod()))
                return false;
        }
        return true;
    }
    ScalarIr.Reference singleton(Declaration declaration) { return singletons.get(declaration); }
    void registerTypes(Map<Declaration, ScalarIr.Reference> references,
            Map<ScalarIr.Reference, Declaration> models) {
        owners.forEach((model, binary) -> {
            var reference = new ScalarIr.Reference(binary);
            references.putIfAbsent(model, reference);
            models.putIfAbsent(reference, model);
        });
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
