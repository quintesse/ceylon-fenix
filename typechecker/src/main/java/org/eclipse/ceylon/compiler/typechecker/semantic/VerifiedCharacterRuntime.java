package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;

/** Checked declarations used by the native Character and its protocol projections. */
public record VerifiedCharacterRuntime(Tree.ClassDefinition character,
        Tree.InterfaceDefinition ordinal, Tree.InterfaceDefinition enumerable) {
    public enum Source {
        CHARACTER("Character", 8414, "206b49c114821e1b817d4b3888d4c491d185441faba71b0f82a3f9a8a4b30ada"),
        ORDINAL("Ordinal", 2097, "ebd0df864f4f3bddad7ec6e11a4174b66d1b9beb138914c5048d7c9b4b2e608f"),
        ENUMERABLE("Enumerable", 3399, "8a1a0434750235703fa3f31eaa38cf2de24048880fbce83d3a3dd8595dac57bb");

        final String relative;
        final int bytes;
        private final String digest;

        Source(String name, int bytes, String digest) {
            this.relative = "ceylon/language/" + name + ".ceylon";
            this.bytes = bytes;
            this.digest = digest;
        }
        public String path() { return LanguageBootstrap.ROOT + relative; }
        public String upstream() { return "language/src/" + relative; }
        public String digest() { return digest; }
    }

    static Source source(String name) {
        for (var source : Source.values()) if (source.path().equals(name)) return source;
        return null;
    }

    public static boolean selects(String name) { return source(name) != null; }

    static VerifiedCharacterRuntime verify(List<CheckedUnit> units) {
        var character = declaration(units, Source.CHARACTER, Tree.ClassDefinition.class);
        var ordinal = declaration(units, Source.ORDINAL, Tree.InterfaceDefinition.class);
        var enumerable = declaration(units, Source.ENUMERABLE, Tree.InterfaceDefinition.class);
        return verify(character, ordinal, enumerable);
    }

    static VerifiedCharacterRuntime verify(Tree.ClassDefinition character, Tree.InterfaceDefinition ordinal,
            Tree.InterfaceDefinition enumerable) {
        var model = character.getDeclarationModel();
        var ord = ordinal.getDeclarationModel();
        var en = enumerable.getDeclarationModel();
        var comparable = (Interface) model.getUnit().getLanguageModuleDeclaration("Comparable");
        require(model.isFinal() && model.isNative() && model.isShared() && model.getSatisfiedTypes().size() == 2
                && applies(model.getSatisfiedTypes().getFirst(), comparable, model)
                && applies(model.getSatisfiedTypes().getLast(), en, model), "Character satisfied types");
        verifySelf(ord);
        verifySelf(en);
        require(ord.getTypeParameters().getFirst().isCovariant() && ord.getSatisfiedTypes().isEmpty()
                && en.getSatisfiedTypes().size() == 1
                && applies(en.getSatisfiedTypes().getFirst(), ord, en.getTypeParameters().getFirst()),
                "Enumerable refines Ordinal");
        return new VerifiedCharacterRuntime(character, ordinal, enumerable);
    }

    private static void verifySelf(Interface model) {
        require(model.isShared() && model.getTypeParameters().size() == 1
                && model.getCaseTypes().size() == 1, model.getName());
        var parameter = model.getTypeParameters().getFirst();
        require(model.getCaseTypes().getFirst().getDeclaration() == parameter
                && parameter.getSatisfiedTypes().size() == 1
                && applies(parameter.getSatisfiedTypes().getFirst(), model, parameter), model.getName() + " self");
    }

    private static boolean applies(Type type, TypeDeclaration owner, TypeDeclaration argument) {
        return type.getDeclaration() == owner && type.getVarianceOverrides().isEmpty()
                && type.getTypeArgumentList().size() == 1
                && type.getTypeArgumentList().getFirst().getDeclaration() == argument;
    }

    private static <T extends Tree.Declaration> T declaration(List<CheckedUnit> units, Source source,
            java.lang.Class<T> kind) {
        var declarations = units.stream().filter(unit -> unit.sourceName().equals(source.path()))
                .findFirst().orElseThrow().compilationUnit().getDeclarations();
        require(declarations.size() == 1 && kind.isInstance(declarations.getFirst()), source.upstream());
        var declaration = kind.cast(declarations.getFirst());
        var model = declaration.getDeclarationModel();
        require(model == declaration.getUnit().getLanguageModuleDeclaration(model.getName()), model.getName());
        return declaration;
    }

    private static void require(boolean condition, String member) {
        if (!condition) throw new IllegalStateException("Unexpected pinned Character runtime declaration: " + member);
    }
}
