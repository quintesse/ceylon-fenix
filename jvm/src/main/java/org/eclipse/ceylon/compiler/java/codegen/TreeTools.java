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
    @SuppressWarnings("unchecked")
    static <T extends JCTree> T copy(T tree) {
        if (tree == null) return null;
        JCTree result = switch (tree) {
            case JCImport node -> new JCImport(copy(node.qualid), node.staticImport);
            case JCClassDecl node -> new JCClassDecl(copy(node.mods), node.name, copy(node.typarams), copy(node.extending), copy(node.implementing), copy(node.defs));
            case JCMethodDecl node -> new JCMethodDecl(copy(node.mods), node.name, copy(node.restype), copy(node.typarams), copy(node.recvparam), copy(node.params), copy(node.thrown), copy(node.body), copy(node.defaultValue));
            case JCVariableDecl node -> new JCVariableDecl(copy(node.mods), node.name, copy(node.vartype), copy(node.init));
            case JCSkip node -> new JCSkip();
            case JCBlock node -> new JCBlock(node.flags, copy(node.stats));
            case JCDoWhileLoop node -> new JCDoWhileLoop(copy(node.body), copy(node.cond));
            case JCWhileLoop node -> new JCWhileLoop(copy(node.cond), copy(node.body));
            case JCForLoop node -> new JCForLoop(copy(node.init), copy(node.cond), copy(node.step), copy(node.body));
            case JCEnhancedForLoop node -> new JCEnhancedForLoop(copy(node.var), copy(node.expr), copy(node.body));
            case JCLabeledStatement node -> new JCLabeledStatement(node.label, copy(node.body));
            case JCSwitch node -> new JCSwitch(copy(node.selector), copy(node.cases));
            case JCCase node -> new JCCase(copy(node.pat), copy(node.stats));
            case JCSynchronized node -> new JCSynchronized(copy(node.lock), copy(node.body));
            case JCTry node -> new JCTry(copy(node.resources), copy(node.body), copy(node.catchers), copy(node.finalizer));
            case JCCatch node -> new JCCatch(copy(node.param), copy(node.body));
            case JCConditional node -> new JCConditional(copy(node.cond), copy(node.truepart), copy(node.falsepart));
            case JCIf node -> new JCIf(copy(node.cond), copy(node.thenpart), copy(node.elsepart));
            case JCExpressionStatement node -> new JCExpressionStatement(copy(node.expr));
            case JCBreak node -> new JCBreak(node.label);
            case JCContinue node -> new JCContinue(node.label);
            case JCReturn node -> new JCReturn(copy(node.expr));
            case JCThrow node -> new JCThrow(copy(node.expr));
            case JCAssert node -> new JCAssert(copy(node.cond), copy(node.detail));
            case JCMethodInvocation node -> new JCMethodInvocation(copy(node.typeargs), copy(node.meth), copy(node.args));
            case JCNewClass node -> new JCNewClass(copy(node.encl), copy(node.typeargs), copy(node.clazz), copy(node.args), copy(node.def));
            case JCNewArray node -> new JCNewArray(copy(node.elemtype), copy(node.dims), copy(node.elems));
            case JCParens node -> new JCParens(copy(node.expr));
            case JCAssign node -> new JCAssign(copy(node.lhs), copy(node.rhs));
            case JCAssignOp node -> new JCAssignOp(node.opcode, copy(node.lhs), copy(node.rhs));
            case JCUnary node -> new JCUnary(node.opcode, copy(node.arg));
            case JCBinary node -> new JCBinary(node.opcode, copy(node.lhs), copy(node.rhs));
            case JCTypeCast node -> new JCTypeCast(copy(node.clazz), copy(node.expr));
            case JCInstanceOf node -> new JCInstanceOf(copy(node.expr), copy(node.clazz));
            case JCArrayAccess node -> new JCArrayAccess(copy(node.indexed), copy(node.index));
            case JCFieldAccess node -> new JCFieldAccess(copy(node.selected), node.name);
            case JCIdent node -> new JCIdent(node.name);
            case JCLiteral node -> new JCLiteral(node.typetag, node.value);
            case JCPrimitiveTypeTree node -> new JCPrimitiveTypeTree(node.typetag);
            case JCArrayTypeTree node -> new JCArrayTypeTree(copy(node.elemtype));
            case JCTypeApply node -> new JCTypeApply(copy(node.clazz), copy(node.arguments));
            case JCTypeParameter node -> new JCTypeParameter(node.name, copy(node.bounds), copy(node.annotations));
            case JCWildcard node -> new JCWildcard(copy(node.kind), copy(node.inner));
            case TypeBoundKind node -> new TypeBoundKind(node.kind);
            case JCAnnotation node -> new JCAnnotation(copy(node.annotationType), copy(node.args));
            case JCModifiers node -> new JCModifiers(node.flags, copy(node.annotations));
            case JCErroneous node -> new JCErroneous(copy(node.errs));
            case LetExpr node -> new LetExpr(copy(node.defs), copy(node.expr)).withResultType(copy(node.resultType()));
            default -> throw new IllegalArgumentException("Cannot copy " + tree.getClass().getName());
        };
        result.pos = tree.pos;
        return (T) result;
    }
    static <T extends JCTree> List<T> copy(List<T> trees) {
        if (trees == null) return null;
        org.eclipse.ceylon.fenix.javatree.ListBuffer<T> result = new org.eclipse.ceylon.fenix.javatree.ListBuffer<>();
        for (T tree : trees) result.add(copy(tree));
        return result.toList();
    }
}
