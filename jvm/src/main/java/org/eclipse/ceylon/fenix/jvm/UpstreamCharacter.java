package org.eclipse.ceylon.fenix.jvm;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked Character declarations and their shared 32-bit and boxed carriers. */
final class UpstreamCharacter {
    static final Reference BOX = new Reference(LanguageRuntime.CHARACTER);
    private static final Map<String, String> PROPERTIES = Map.ofEntries(
            Map.entry("string", "toString"), Map.entry("integer", "getInteger"), Map.entry("hash", "hashCode"),
            Map.entry("successor", "getSuccessor"), Map.entry("predecessor", "getPredecessor"),
            Map.entry("lowercase", "getLowercase"), Map.entry("uppercase", "getUppercase"),
            Map.entry("digit", "getDigit"), Map.entry("letter", "getLetter"),
            Map.entry("whitespace", "getWhitespace"), Map.entry("control", "getControl"),
            Map.entry("lowercased", "getLowercased"), Map.entry("uppercased", "getUppercased"),
            Map.entry("titlecased", "getTitlecased"));
    private static final List<String> METHODS = List.of("compare", "neighbour", "offset", "offsetSign",
            "largerThan", "smallerThan", "notLargerThan", "notSmallerThan");

    final ClassOrInterface character;
    final Map<ClassOrInterface, Reference> protocols;

    UpstreamCharacter(Unit unit) {
        character = (ClassOrInterface) unit.getLanguageModuleDeclaration("Character");
        // The model's union and intersection declarations have no Java equality.
        var selected = new IdentityHashMap<ClassOrInterface, Reference>();
        selected.put(protocol(unit, "Comparable"), new Reference(LanguageRuntime.COMPARABLE));
        selected.put(protocol(unit, "Ordinal"), new Reference(LanguageRuntime.ORDINAL));
        selected.put(protocol(unit, "Enumerable"), new Reference(LanguageRuntime.ENUMERABLE));
        protocols = Collections.unmodifiableMap(selected);
    }

    private static ClassOrInterface protocol(Unit unit, String name) {
        return (ClassOrInterface) unit.getLanguageModuleDeclaration(name);
    }

    static boolean property(Tree.QualifiedMemberExpression member) {
        var character = member.getUnit().getCharacterType().getDeclaration();
        return member.getPrimary().getTypeModel() != null
                && member.getPrimary().getTypeModel().resolveAliases().getDeclaration() == character
                && member.getDeclaration().getContainer() == character && member.getDeclaration().isNative()
                && PROPERTIES.containsKey(member.getDeclaration().getName());
    }

    static String propertyName(Declaration member) { return PROPERTIES.get(member.getName()); }

    boolean nativeMethod(Declaration member) {
        return member.getContainer() == character && member.isNative() && METHODS.contains(member.getName());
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
