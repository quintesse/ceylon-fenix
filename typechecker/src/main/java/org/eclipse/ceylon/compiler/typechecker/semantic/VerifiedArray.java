package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Constructor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Invocation-owned identities for the admitted native Array surface. */
public record VerifiedArray(CheckedUnit unit, Class declaration, Tree.Constructor constructor,
        Tree.AttributeDeclaration empty, Tree.AttributeDeclaration size, Tree.MethodDeclaration iterator,
        Function collect, Function indexedRead, Function sort, Function sortInPlace) {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/Array.ceylon";
    static final int BYTES = 12074;
    public static final String SHA256 = "42cbacc8d032d18bc8bb7477ee180acf5afb2e5bbc97e304773d53ec29debaa6";

    public boolean ownsMember(Declaration member) {
        return member == empty.getDeclarationModel() || member == size.getDeclarationModel()
                || member == iterator.getDeclarationModel();
    }

    static VerifiedArray verified(List<CheckedUnit> units, Module module) {
        var unit = units.stream().filter(u -> SOURCE.equals(u.sourceName())).findFirst().orElseThrow();
        var syntax = (Tree.ClassDefinition) unit.compilationUnit().getDeclarations().getFirst();
        var model = syntax.getDeclarationModel();
        var language = model.getUnit();
        var pkg = module.getPackage("ceylon.language");
        require(model == pkg.getDirectMember("Array", null, false) && model.isFinal() && model.isNative());
        require(model.getTypeParameters().size() == 1);
        var element = model.getTypeParameters().getFirst();
        require(!element.isCovariant() && !element.isContravariant() && !element.isDefaulted());
        Constructor initializer = model.getDefaultConstructor();
        require(initializer != null && initializer.isShared() && initializer.isNative());
        var parameters = initializer.getParameterList().getParameters();
        require(parameters.size() == 1 && !parameters.getFirst().isDefaulted() && !parameters.getFirst().isSequenced());
        var input = parameters.getFirst().getType();
        require(input.getDeclaration() == pkg.getDirectMember("Iterable", null, false)
                && input.getTypeArgumentList().getFirst().getDeclaration() == element
                && input.getTypeArgumentList().getLast().isExactly(language.getNullType()));
        var empty = (Value) model.getDirectMember("empty", null, false);
        var size = (Value) model.getDirectMember("size", null, false);
        var iterator = (Function) model.getDirectMember("iterator", null, false);
        var list = (Interface) pkg.getDirectMember("List", null, false);
        var collect = (Function) model.getMember("collect", null, false);
        var indexedRead = (Function) model.getDirectMember("getFromFirst", null, false);
        var sort = (Function) model.getDirectMember("sort", null, false);
        require(sort.getContainer() == model && sort.isNative() && sort.isActual() && sort.isShared()
                && sort.getRefinedDeclaration() == language.getIterableDeclaration().getDirectMember("sort", null, false));
        require(sort.getType().isUnion() && sort.getType().getCaseTypes().size() == 2
                && sort.getType().getCaseTypes().stream().anyMatch(type -> type.isExactly(language.getEmptyType()))
                && sort.getType().getCaseTypes().stream().anyMatch(type -> type.isExactly(language.getSequenceType(element.getType()))));
        verifyComparator(sort, element.getType());
        var sortInPlace = (Function) model.getDirectMember("sortInPlace", null, false);
        require(sortInPlace.getContainer() == model && sortInPlace.isNative() && sortInPlace.isShared()
                && sortInPlace.isDeclaredVoid() && sortInPlace.getRefinedDeclaration() == sortInPlace);
        verifyComparator(sortInPlace, element.getType());
        require(collect == list.getDirectMember("collect", null, false) && collect.getContainer() == list
                && indexedRead.isNative() && indexedRead.getRefinedDeclaration()
                        == list.getDirectMember("getFromFirst", null, false).getRefinedDeclaration()
                && indexedRead.getFirstParameterList().getParameters().getFirst().getType().isExactly(language.getIntegerType())
                && indexedRead.getType().isExactly(language.getOptionalType(element.getType())));
        require(empty.isNative() && size.isNative() && iterator.isNative()
                && empty.isActual() && size.isActual() && iterator.isActual()
                && !empty.isVariable() && !size.isVariable()
                && empty.getType().isExactly(language.getBooleanType())
                && size.getType().isExactly(language.getIntegerType())
                && iterator.getTypeParameters().isEmpty() && iterator.getParameterLists().size() == 1
                && iterator.getFirstParameterList().getParameters().isEmpty()
                && iterator.getType().getDeclaration() == pkg.getDirectMember("Iterator", null, false)
                && iterator.getType().getTypeArgumentList().getFirst().getDeclaration() == element);
        var owners = syntax.getClassBody().getStatements().stream()
                .filter(Tree.Declaration.class::isInstance).map(Tree.Declaration.class::cast).toList();
        return new VerifiedArray(unit, model,
                owners.stream().filter(Tree.Constructor.class::isInstance).map(Tree.Constructor.class::cast)
                        .filter(d -> d.getConstructor() == initializer).findFirst().orElseThrow(),
                (Tree.AttributeDeclaration) owners.stream().filter(d -> d.getDeclarationModel() == empty).findFirst().orElseThrow(),
                (Tree.AttributeDeclaration) owners.stream().filter(d -> d.getDeclarationModel() == size).findFirst().orElseThrow(),
                (Tree.MethodDeclaration) owners.stream().filter(d -> d.getDeclarationModel() == iterator).findFirst().orElseThrow(),
                collect, indexedRead, sort, sortInPlace);
    }

    static Function verifyComparator(Function method, Type element) {
        require(method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1);
        var parameters = method.getFirstParameterList().getParameters();
        require(parameters.size() == 1 && !parameters.getFirst().isDefaulted() && !parameters.getFirst().isSequenced()
                && parameters.getFirst().getModel() instanceof Function);
        var callback = (Function) parameters.getFirst().getModel();
        require(!callback.isDeclaredVoid() && callback.getTypeParameters().isEmpty()
                && callback.getParameterLists().size() == 1
                && callback.getType().getDeclaration() == method.getUnit().getLanguageModuleDeclaration("Comparison"));
        var inputs = callback.getFirstParameterList().getParameters();
        require(inputs.size() == 2 && inputs.stream().allMatch(input -> input.getModel() instanceof Value
                && !input.isDefaulted() && !input.isSequenced() && input.getType().isExactly(element)));
        return callback;
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Pinned Array declaration mismatch");
    }
}
