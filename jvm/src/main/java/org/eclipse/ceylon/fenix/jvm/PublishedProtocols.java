package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.CheckedLibraryExports.*;

/** Checked type applications and member slots available from the authenticated archive. */
final class PublishedProtocols {
    record Slot(String owner, String name, List<ScalarIr.Kind> arguments, ScalarIr.Kind result, List<Integer> arities,
                boolean abstractMethod, boolean reifiedResult) {}

    record Companion(String owner, String accessor, List<Slot> defaults, boolean binarySet) {}

    private final Map<String, Companion> companions = new java.util.HashMap<>();
    private final Map<ClassOrInterface, String> owners = new IdentityHashMap<>();
    private final Map<Declaration, Slot> slots = new IdentityHashMap<>();
    private boolean unaryCallable;
    private boolean nativeBooleanBox;
    private final Map<Declaration, ScalarIr.Reference> singletons = new IdentityHashMap<>();

    static PublishedProtocols resolve(TypecheckResult checked, LanguageRuntime runtime) {
        var result = resolveNumeric(checked, runtime);
        if (runtime == null) return result;
        result.unaryCallable = runtime.members().contains(LanguageRuntime.CALLABLE,
                "$call$", "(Ljava/lang/Object;)Ljava/lang/Object;");
        result.nativeBooleanBox = nativeBooleanBox(runtime);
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

    static PublishedProtocols resolveNumeric(TypecheckResult checked, LanguageRuntime runtime) {
        var result = new PublishedProtocols();
        if (runtime == null) return result;
        for (var protocol : checked.executableNumericUnits()) result.index(protocol.declaration(), runtime);
        var comparable = checked.executableComparableUnit();
        if (comparable != null) result.index(comparable.declaration().getDeclarationModel(), runtime);
        return result;
    }

    private static ScalarIr.Kind numericErasure(Type type, ClassOrInterface declaration, ScalarIr.Kind fallback) {
        if (boundedNumericProtocol(declaration) && type.getDeclaration() instanceof TypeParameter parameter
                && parameter.getContainer() == declaration && !parameter.getSatisfiedTypes().isEmpty())
            return new ScalarIr.Reference(parameter.getSatisfiedTypes().getFirst().getDeclaration()
                    .getQualifiedNameString().replace("::", "."));
        return fallback;
    }

    private static boolean boundedNumericProtocol(ClassOrInterface declaration) {
        return declaration.getSelfType() != null
                || declaration.getQualifiedNameString().equals("ceylon.language::Comparable");
    }

    private void indexSingleton(Declaration declaration, LanguageRuntime runtime) {
        if (declaration instanceof Value value) {
            var reference = runtime.topLevels.publishedSingleton(value);
            if (reference != null) singletons.put(declaration, reference);
        }
    }

    private void index(ClassOrInterface declaration, LanguageRuntime runtime) {
        var owner = declaration.getQualifiedNameString().replace("::", ".");
        if (!runtime.owns(owner) || owners.containsKey(declaration)) return;
        var bindings = new IdentityHashMap<Declaration, Slot>();
        var defaults = new ArrayList<Slot>();
        var companion = owner + "$impl";
        var accessor = "$ceylon$language$" + declaration.getName() + "$impl";
        var ownerType = new ScalarIr.Reference(owner);
        var companionType = new ScalarIr.Reference(companion);
        boolean hasCompanion = boundedNumericProtocol(declaration)
                && runtime.members().contains(owner, accessor, descriptor(List.of(), companionType))
                && runtime.members().contains(companion, "<init>",
                    descriptor(List.of(new ScalarIr.Reference(LanguageRuntime.TYPE_DESCRIPTOR), ownerType), ScalarIr.Kind.VOID));
        boolean binarySet = hasCompanion && owner.equals(LanguageRuntime.BINARY)
                && runtime.members().contains(companion, "set$bit", "(J)Z")
                && runtime.members().contains(owner, "set$bit", "(J)Z")
                && runtime.members().contains(owner, "set", descriptor(List.of(ScalarIr.Kind.INTEGER, ScalarIr.Kind.BOOLEAN), ownerType));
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
                        bridged.set(i, new ScalarIr.Reference(LanguageRuntime.INTEGER));
                }
                arguments = List.copyOf(bridged);
            }
            if (boundedNumericProtocol(declaration)) {
                output = numericErasure(typed.getType(), declaration, output);
                if (typed instanceof Function method) {
                    var specialized = new ArrayList<>(arguments);
                    var parameters = method.getFirstParameterList().getParameters();
                    for (int i = 0; i < parameters.size(); i++)
                        specialized.set(i, numericErasure(formalType(parameters.get(i)), declaration, arguments.get(i)));
                    arguments = List.copyOf(specialized);
                }
            }
            var boxedResult = optionalHostScalar(typed.getType());
            if (boxedResult == null && typed instanceof Value && typed.isActual() && root(typed) instanceof Value inherited)
                boxedResult = optionalHostScalar(inherited.getType());
            if (boxedResult != null && !runtime.members().contains(owner, name, descriptor(arguments, output)))
                output = new ScalarIr.Reference(boxedResult.erasure().equals("java.lang.Long")
                        ? LanguageRuntime.INTEGER : boxedResult.erasure());
            var reified = owner.equals(LanguageRuntime.ITERABLE) && name.equals("map")
                    ? runtime.reifiedIterableMembers().resolve(typed) : null;
            boolean reifiedResult = reified != null && reified.parameters().equals(arguments) && reified.result().equals(output);
            if (!reifiedResult && !runtime.members().contains(owner, name, descriptor(arguments, output))) {
                if (boundedNumericProtocol(declaration) || typed.isFormal()) return;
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
            var descriptor = descriptor(arguments, output);
            boolean delegated = hasCompanion && !typed.isFormal() && runtime.members().contains(companion, name, descriptor);
            var slot = new Slot(owner, name, arguments, output, List.copyOf(arities),
                    runtime.members().abstractInstance(owner, name, descriptor) && !delegated, reifiedResult);
            bindings.put(typed, slot);
            if (delegated) defaults.add(slot);
        }
        owners.put(declaration, owner);
        slots.putAll(bindings);
        if (hasCompanion) {
            defaults.sort(java.util.Comparator.comparing(Slot::name));
            companions.put(owner, new Companion(companion, accessor, List.copyOf(defaults), binarySet));
        }
        for (var parent : declaration.getSatisfiedTypes()) if (parent.getDeclaration() instanceof ClassOrInterface inherited
                && !owners.containsKey(inherited)) index(inherited, runtime);
    }

    boolean unaryCallable() { return unaryCallable; }
    boolean nativeBooleanBox() { return nativeBooleanBox; }
    static boolean nativeBooleanBox(LanguageRuntime runtime) {
        return runtime.members().contains(LanguageRuntime.BOOLEAN, "booleanValue", "()Z")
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

    Companion companion(String owner) { return companions.get(owner); }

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
