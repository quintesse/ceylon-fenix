package org.eclipse.ceylon.fenix.javatree;

import org.eclipse.ceylon.fenix.javatree.JCTree.*;

/** Factory for the syntax surface used by compiler-java; no javac attribution. */
public final class TreeMaker implements JCTree.Factory {
    public int pos = Position.NOPOS;
    public JCCompilationUnit toplevel;
    private final Names names;
    private final Context context;
    public TreeMaker() { this(new Context()); }
    public TreeMaker(Context context) { this.context = context; names = Names.instance(context); }
    public static TreeMaker instance(Context context) {
        TreeMaker result = context.get(TreeMaker.class);
        if (result == null) { result = new TreeMaker(context); context.put(TreeMaker.class, result); }
        return result;
    }
    public TreeMaker at(int position) { pos = position; return this; }
    public TreeMaker forToplevel(JCCompilationUnit unit) {
        TreeMaker maker = new TreeMaker(context); maker.toplevel = unit; return maker;
    }
    private <T extends JCTree> T positioned(T tree) { tree.pos = pos; return tree; }
    public JCExpression qualified(String name) {
        String[] parts = name.split("\\.");
        JCExpression result = Ident(names.fromString(parts[0]));
        for (int i = 1; i < parts.length; i++) result = Select(result, names.fromString(parts[i]));
        return result;
    }

    @Override public JCCompilationUnit TopLevel(List<JCAnnotation> packageAnnotations, JCExpression pid, List<JCTree> defs) {
        return positioned(new JCCompilationUnit(packageAnnotations, pid, defs));
    }

    @Override public JCImport Import(JCTree qualid, boolean staticImport) {
        return positioned(new JCImport(qualid, staticImport));
    }

    @Override public JCClassDecl ClassDef(JCModifiers mods, Name name, List<JCTypeParameter> typarams, JCExpression extending, List<JCExpression> implementing, List<JCTree> defs) {
        return positioned(new JCClassDecl(mods, name, typarams, extending, implementing, defs));
    }

    @Override public JCMethodDecl MethodDef(JCModifiers mods, Name name, JCExpression restype, List<JCTypeParameter> typarams, JCVariableDecl recvparam, List<JCVariableDecl> params, List<JCExpression> thrown, JCBlock body, JCExpression defaultValue) {
        return positioned(new JCMethodDecl(mods, name, restype, typarams, recvparam, params, thrown, body, defaultValue));
    }

    @Override public JCVariableDecl VarDef(JCModifiers mods, Name name, JCExpression vartype, JCExpression init) {
        return positioned(new JCVariableDecl(mods, name, vartype, init));
    }

    @Override public JCSkip Skip() {
        return positioned(new JCSkip());
    }

    @Override public JCBlock Block(long flags, List<JCStatement> stats) {
        return positioned(new JCBlock(flags, stats));
    }

    @Override public JCDoWhileLoop DoLoop(JCStatement body, JCExpression cond) {
        return positioned(new JCDoWhileLoop(body, cond));
    }

    @Override public JCWhileLoop WhileLoop(JCExpression cond, JCStatement body) {
        return positioned(new JCWhileLoop(cond, body));
    }

    @Override public JCForLoop ForLoop(List<JCStatement> init, JCExpression cond, List<JCExpressionStatement> step, JCStatement body) {
        return positioned(new JCForLoop(init, cond, step, body));
    }

    @Override public JCEnhancedForLoop ForeachLoop(JCVariableDecl var, JCExpression expr, JCStatement body) {
        return positioned(new JCEnhancedForLoop(var, expr, body));
    }

    @Override public JCLabeledStatement Labelled(Name label, JCStatement body) {
        return positioned(new JCLabeledStatement(label, body));
    }

    @Override public JCSwitch Switch(JCExpression selector, List<JCCase> cases) {
        return positioned(new JCSwitch(selector, cases));
    }

    @Override public JCCase Case(JCExpression pat, List<JCStatement> stats) {
        return positioned(new JCCase(pat, stats));
    }

    @Override public JCSynchronized Synchronized(JCExpression lock, JCBlock body) {
        return positioned(new JCSynchronized(lock, body));
    }

    @Override public JCTry Try(List<JCTree> resources, JCBlock body, List<JCCatch> catchers, JCBlock finalizer) {
        return positioned(new JCTry(resources, body, catchers, finalizer));
    }

    @Override public JCCatch Catch(JCVariableDecl param, JCBlock body) {
        return positioned(new JCCatch(param, body));
    }

    @Override public JCConditional Conditional(JCExpression cond, JCExpression truepart, JCExpression falsepart) {
        return positioned(new JCConditional(cond, truepart, falsepart));
    }

    @Override public JCIf If(JCExpression cond, JCStatement thenpart, JCStatement elsepart) {
        return positioned(new JCIf(cond, thenpart, elsepart));
    }

    @Override public JCExpressionStatement Exec(JCExpression expr) {
        return positioned(new JCExpressionStatement(expr));
    }

    @Override public JCBreak Break(Name label) {
        return positioned(new JCBreak(label));
    }

    @Override public JCContinue Continue(Name label) {
        return positioned(new JCContinue(label));
    }

    @Override public JCReturn Return(JCExpression expr) {
        return positioned(new JCReturn(expr));
    }

    @Override public JCThrow Throw(JCExpression expr) {
        return positioned(new JCThrow(expr));
    }

    @Override public JCAssert Assert(JCExpression cond, JCExpression detail) {
        return positioned(new JCAssert(cond, detail));
    }

    @Override public JCMethodInvocation Apply(List<JCExpression> typeargs, JCExpression meth, List<JCExpression> args) {
        return positioned(new JCMethodInvocation(typeargs, meth, args));
    }

    @Override public JCNewClass NewClass(JCExpression encl, List<JCExpression> typeargs, JCExpression clazz, List<JCExpression> args, JCClassDecl def) {
        return positioned(new JCNewClass(encl, typeargs, clazz, args, def));
    }

    @Override public JCNewArray NewArray(JCExpression elemtype, List<JCExpression> dims, List<JCExpression> elems) {
        return positioned(new JCNewArray(elemtype, dims, elems));
    }

    @Override public JCParens Parens(JCExpression expr) {
        return positioned(new JCParens(expr));
    }

    @Override public JCAssign Assign(JCExpression lhs, JCExpression rhs) {
        return positioned(new JCAssign(lhs, rhs));
    }

    @Override public JCAssignOp Assignop(Tag opcode, JCTree lhs, JCTree rhs) {
        return positioned(new JCAssignOp(opcode, lhs, rhs));
    }

    @Override public JCUnary Unary(Tag opcode, JCExpression arg) {
        return positioned(new JCUnary(opcode, arg));
    }

    @Override public JCBinary Binary(Tag opcode, JCExpression lhs, JCExpression rhs) {
        return positioned(new JCBinary(opcode, lhs, rhs));
    }

    @Override public JCTypeCast TypeCast(JCTree clazz, JCExpression expr) {
        return positioned(new JCTypeCast(clazz, expr));
    }

    @Override public JCInstanceOf TypeTest(JCExpression expr, JCTree clazz) {
        return positioned(new JCInstanceOf(expr, clazz));
    }

    @Override public JCArrayAccess Indexed(JCExpression indexed, JCExpression index) {
        return positioned(new JCArrayAccess(indexed, index));
    }

    @Override public JCFieldAccess Select(JCExpression selected, Name name) {
        return positioned(new JCFieldAccess(selected, name));
    }

    @Override public JCIdent Ident(Name name) {
        return positioned(new JCIdent(name));
    }

    @Override public JCLiteral Literal(TypeTag typetag, Object value) {
        return positioned(new JCLiteral(typetag, value));
    }

    @Override public JCPrimitiveTypeTree TypeIdent(TypeTag typetag) {
        return positioned(new JCPrimitiveTypeTree(typetag));
    }

    @Override public JCArrayTypeTree TypeArray(JCExpression elemtype) {
        return positioned(new JCArrayTypeTree(elemtype));
    }

    @Override public JCTypeApply TypeApply(JCExpression clazz, List<JCExpression> arguments) {
        return positioned(new JCTypeApply(clazz, arguments));
    }

    @Override public JCTypeParameter TypeParameter(Name name, List<JCExpression> bounds, List<JCAnnotation> annotations) {
        return positioned(new JCTypeParameter(name, bounds, annotations));
    }

    @Override public JCWildcard Wildcard(TypeBoundKind kind, JCTree inner) {
        return positioned(new JCWildcard(kind, inner));
    }

    @Override public TypeBoundKind TypeBoundKind(BoundKind kind) {
        return positioned(new TypeBoundKind(kind));
    }

    @Override public JCAnnotation Annotation(JCTree annotationType, List<JCExpression> args) {
        return positioned(new JCAnnotation(annotationType, args));
    }

    @Override public JCModifiers Modifiers(long flags, List<JCAnnotation> annotations) {
        return positioned(new JCModifiers(flags, annotations));
    }

    @Override public JCErroneous Erroneous(List<? extends JCTree> errs) {
        return positioned(new JCErroneous(errs));
    }

    @Override public LetExpr LetExpr(List<JCStatement> defs, JCTree expr) {
        return positioned(new LetExpr(defs, expr));
    }

    @Override public JCMethodDecl MethodDef(JCModifiers mods, Name name, JCExpression restype, List<JCTypeParameter> typarams, List<JCVariableDecl> params, List<JCExpression> thrown, JCBlock body, JCExpression defaultValue) {
        return MethodDef(mods, name, restype, typarams, null, params, thrown, body, defaultValue);
    }

    @Override public JCClassDecl AnonymousClassDef(JCModifiers mods, List<JCTree> defs) {
        return ClassDef(mods, names.empty, List.nil(), null, List.nil(), defs);
    }

    @Override public JCTry Try(JCBlock body, List<JCCatch> catchers, JCBlock finalizer) {
        return Try(List.nil(), body, catchers, finalizer);
    }

    @Override public JCTypeParameter TypeParameter(Name name, List<JCExpression> bounds) {
        return TypeParameter(name, bounds, List.nil());
    }

    @Override public JCModifiers Modifiers(long flags) {
        return Modifiers(flags, List.nil());
    }

    @Override public JCErroneous Erroneous() {
        return Erroneous(List.nil());
    }

    @Override public LetExpr LetExpr(JCVariableDecl def, JCTree expr) {
        return LetExpr(List.of(def), expr);
    }

    @Override public LetExpr LetExpr(JCVariableDecl def, List<JCStatement> stats, JCTree expr) {
        return LetExpr(stats.prepend(def), expr);
    }

    @Override public LetExpr LetExpr(List<JCVariableDecl> defs, List<JCStatement> stats, JCTree expr) {
        return LetExpr(new ListBuffer<JCStatement>().appendList(defs).appendList(stats).toList(), expr);
    }

    @Override public LetExpr LetExpr(List<JCStatement> prestats, List<JCVariableDecl> defs, List<JCStatement> stats, JCTree expr) {
        return LetExpr(new ListBuffer<JCStatement>().appendList(prestats).appendList(defs).appendList(stats).toList(), expr);
    }

    @Override public JCExpression Type(JCExpression type) {
        return type;
    }

    @Override public JCExpression QualIdent(JCExpression type) {
        return type;
    }

    @Override public JCExpression QualIdent(Name qualifiedName) {
        return qualified(qualifiedName.toString());
    }

    @Override public JCIdent Ident(JCVariableDecl variable) {
        return Ident(variable.name);
    }

    @Override public JCLiteral Literal(Object value) {
        if (value == null) return Literal(TypeTag.BOT, null);
        if (value instanceof Boolean b) return Literal(TypeTag.BOOLEAN, b ? 1 : 0);
        if (value instanceof Character c) return Literal(TypeTag.CHAR, (int) c);
        if (value instanceof Byte || value instanceof Short || value instanceof Integer) return Literal(TypeTag.INT, ((Number) value).intValue());
        if (value instanceof Long) return Literal(TypeTag.LONG, value);
        if (value instanceof Float) return Literal(TypeTag.FLOAT, value);
        if (value instanceof Double) return Literal(TypeTag.DOUBLE, value);
        if (value instanceof String) return Literal(TypeTag.CLASS, value);
        throw new IllegalArgumentException("Unsupported literal: " + value.getClass().getName());
    }
}
