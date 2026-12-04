package org.eclipse.ceylon.compiler.java.codegen;

import org.eclipse.ceylon.fenix.javatree.JCTree;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;
import org.eclipse.ceylon.fenix.javatree.List;

/** Fenix: syntax-only copies for constructor bodies, retaining every source position. */
final class TreeTools {
    private TreeTools() {}
    // Fenix: javac's semantic Type factories allocated fresh trees at the maker's position.
    static JCExpression typeName(org.eclipse.ceylon.fenix.javatree.TreeMaker maker, JCExpression type) {
        if (type instanceof JCPrimitiveTypeTree primitive) return maker.TypeIdent(primitive.typetag);
        if (type instanceof JCArrayTypeTree array) return maker.TypeArray(typeName(maker, array.elemtype));
        return maker.qualified(org.eclipse.ceylon.compiler.java.loader.CeylonModelLoader.qualifiedName(type));
    }
    // Fenix: Java requires a receiver before explicit invocation type arguments.
    static JCMethodInvocation apply(org.eclipse.ceylon.fenix.javatree.TreeMaker maker,
            List<JCExpression> typeArguments, JCExpression method, List<JCExpression> arguments) {
        if (typeArguments != null && typeArguments.nonEmpty() && method instanceof JCIdent id
                && !id.name.contentEquals("this") && !id.name.contentEquals("super")) {
            throw new UnsupportedOperationException("Fenix: unqualified generic invocation needs a model-derived receiver");
        }
        return maker.Apply(typeArguments, method, arguments);
    }
    static <T extends JCTree> T copy(T tree) {
        return org.eclipse.ceylon.fenix.javatree.TreeCopier.copy(tree);
    }
    static <T extends JCTree> List<T> copy(List<T> trees) {
        return org.eclipse.ceylon.fenix.javatree.TreeCopier.copy(trees);
    }
}
