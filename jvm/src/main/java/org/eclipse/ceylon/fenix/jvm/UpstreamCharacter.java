package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

/** Authenticated JVM bindings and ABI carriers for the native Character type. */
final class UpstreamCharacter {
    static final Reference BOX = new Reference(LanguageRuntime.CHARACTER);

    record Binding(String name, boolean widensInteger) {}

    final ClassOrInterface character;
    final Map<ClassOrInterface, Reference> protocols;
    private final JvmInstanceMembers members;

    UpstreamCharacter(Unit unit, JvmInstanceMembers members) {
        this.members = members;
        character = (ClassOrInterface) unit.getLanguageModuleDeclaration("Character");
        // Model declarations use identity. A closed application uses the same boxed Character.
        var selected = new IdentityHashMap<ClassOrInterface, Reference>();
        selected.put(protocol(unit, "Comparable"), new Reference(LanguageRuntime.COMPARABLE));
        selected.put(protocol(unit, "Ordinal"), new Reference(LanguageRuntime.ORDINAL));
        selected.put(protocol(unit, "Enumerable"), new Reference(LanguageRuntime.ENUMERABLE));
        protocols = Collections.unmodifiableMap(selected);
    }

    private static ClassOrInterface protocol(Unit unit, String name) {
        return (ClassOrInterface) unit.getLanguageModuleDeclaration(name);
    }

    Binding resolve(Tree.QualifiedMemberExpression member) {
        var declaration = member.getDeclaration();
        var receiver = member.getPrimary().getTypeModel();
        if (!ReifiedIterableMembers.direct(member) || receiver == null
                || receiver.resolveAliases().getDeclaration() != character || declaration.getContainer() != character
                || !declaration.isNative() || member.getTarget() == null) return null;
        var unit = member.getUnit();
        var result = descriptor(member.getTarget().getType(), unit);
        if (result == null) return null;
        var parameters = new ArrayList<String>();
        parameters.add("I");
        if (declaration instanceof Function function) {
            if (!function.getTypeParameters().isEmpty() || function.getParameterLists().size() != 1) return null;
            for (var formal : function.getFirstParameterList().getParameters()) {
                var physical = descriptor(member.getTarget().getTypedParameter(formal).getFullType(), unit);
                if (formal.isDefaulted() || formal.isSequenced() || physical == null) return null;
                parameters.add(physical);
            }
        } else if (!(declaration instanceof Value)) return null;
        var name = declaration instanceof Value ? SourceLibrarySymbols.getter(declaration.getName()) : declaration.getName();
        if (declaration instanceof Value && declaration.getRefinedDeclaration().getContainer() == unit.getObjectDeclaration()) {
            // These Java Object methods supply the corresponding Ceylon properties.
            name = switch (declaration.getName()) {
                case "string" -> "toString";
                case "hash" -> "hashCode";
                default -> name;
            };
        }
        var arguments = "(" + String.join("", parameters) + ")";
        if (members.containsStatic(LanguageRuntime.CHARACTER, name, arguments + result)) return new Binding(name, false);
        if (result.equals("J") && members.containsStatic(LanguageRuntime.CHARACTER, name, arguments + "I"))
            return new Binding(name, true);
        return null;
    }

    private static String descriptor(Type type, Unit unit) {
        if (type.isExactly(unit.getIntegerType())) return "J";
        if (type.isExactly(unit.getCharacterType())) return "I";
        if (type.isExactly(unit.getBooleanType())) return "Z";
        if (type.isExactly(unit.getStringType())) return "Ljava/lang/String;";
        if (type.isExactly(unit.getObjectDeclaration().getType())) return "Ljava/lang/Object;";
        return null;
    }

    boolean ownsReference(Reference reference) {
        return protocols.values().stream().anyMatch(reference::equals);
    }

    boolean application(Type type) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        return protocols.containsKey(resolved.getDeclaration()) && resolved.getVarianceOverrides().isEmpty()
                && resolved.getTypeArgumentList().size() == 1
                && resolved.getTypeArgumentList().getFirst().isExactly(character.getType());
    }
}
