package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;

/** The checked nominal Null owner and its one case, represented by JVM null. */
public record VerifiedNullRuntime(Class owner) {
    public static final String SOURCE = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Null.ceylon";
    public static final String SHA256 = "d740c32ebd4fd4c2861f246f754dbe15990e8aa916ab08ce0b1de60c0b1cfd6b";

    static VerifiedNullRuntime verify(List<Tree.Declaration> declarations) {
        var declaration = (Tree.ClassDefinition) declarations.getFirst();
        var object = (Tree.ObjectDefinition) declarations.getLast();
        var owner = declaration.getDeclarationModel();
        var unit = owner.getUnit();
        var value = object.getDeclarationModel();
        if (declarations.size() != 2 || owner != unit.getNullDeclaration() || !owner.isShared() || !owner.isAbstract()
                || !owner.getExtendedType().isExactly(unit.getAnythingType())
                || !owner.getTypeParameters().isEmpty() || !owner.getParameterList().getParameters().isEmpty()
                || value != unit.getNullValueDeclaration() || !value.isShared()
                || owner.getCaseTypes().size() != 1 || !owner.getCaseTypes().getFirst().isExactly(value.getType())
                || !value.getType().getDeclaration().getExtendedType().isExactly(owner.getType())
                || !declaration.getClassBody().getStatements().isEmpty()
                || !object.getClassBody().getStatements().isEmpty())
            throw new IllegalStateException("Unexpected checked Null declaration");
        return new VerifiedNullRuntime(owner);
    }
}
