package org.eclipse.ceylon.fenix.javatree;

/** Syntax-only Java trees. Fields deliberately mirror the legacy javac tree API. */
public abstract class JCTree {
    public int pos = Position.NOPOS;
    public enum Tag { TOPLEVEL, IMPORT, CLASSDEF, METHODDEF, VARDEF, SKIP, BLOCK, DOLOOP, WHILELOOP, FORLOOP, FOREACHLOOP, LABELLED, SWITCH, CASE, SYNCHRONIZED, TRY, CATCH, CONDEXPR, IF, EXEC, BREAK, CONTINUE, RETURN, THROW, ASSERT, APPLY, NEWCLASS, NEWARRAY, PARENS, ASSIGN, TYPECAST, TYPETEST, INDEXED, SELECT, IDENT, LITERAL, TYPEIDENT, TYPEARRAY, TYPEAPPLY, TYPEPARAMETER, WILDCARD, TYPEBOUNDKIND, ANNOTATION, MODIFIERS, ERRONEOUS, LETEXPR, POS, NEG, NOT, COMPL, PREINC, PREDEC, POSTINC, POSTDEC, OR, AND, BITOR, BITXOR, BITAND, EQ, NE, LT, GT, LE, GE, SL, SR, USR, PLUS, MINUS, MUL, DIV, MOD, BITOR_ASG, BITXOR_ASG, BITAND_ASG, SL_ASG, SR_ASG, USR_ASG, PLUS_ASG, MINUS_ASG, MUL_ASG, DIV_ASG, MOD_ASG }
    public abstract Tag getTag();
    public boolean hasTag(Tag tag) { return getTag() == tag; }
    public int getPreferredPosition() { return pos; }
    public int getStartPosition() { return pos; }
    public JCTree setPos(int position) { pos = position; return this; }
    public abstract void accept(Visitor visitor);
    @Override public String toString() { return new JavaPrinter().print(this); }
    public abstract static class JCStatement extends JCTree {}
    public abstract static class JCExpression extends JCTree {
        // Fenix: checked Java result syntax, separate from syntax children.
        private JCExpression checkedType;
        public JCExpression checkedType() { return checkedType; }
        public void checkedType(JCExpression type) { checkedType = type; }
    }

    public static class JCCompilationUnit extends JCTree {
        public List<JCAnnotation> packageAnnotations;
        public JCExpression pid;
        public List<JCTree> defs;
        public javax.tools.JavaFileObject sourcefile;
        public Position.LineMap lineMap;
        public JCCompilationUnit(List<JCAnnotation> packageAnnotations, JCExpression pid, List<JCTree> defs) {
            this.packageAnnotations = packageAnnotations;
            this.pid = pid;
            this.defs = defs;
        }
        @Override public Tag getTag() { return Tag.TOPLEVEL; }
        @Override public void accept(Visitor visitor) { visitor.visitTopLevel(this); }
    }

    public static class JCImport extends JCTree {
        public JCTree qualid;
        public boolean staticImport;
        public JCImport(JCTree qualid, boolean staticImport) {
            this.qualid = qualid;
            this.staticImport = staticImport;
        }
        @Override public Tag getTag() { return Tag.IMPORT; }
        @Override public void accept(Visitor visitor) { visitor.visitImport(this); }
    }

    public static class JCClassDecl extends JCStatement {
        public JCModifiers mods;
        public Name name;
        public List<JCTypeParameter> typarams;
        public JCExpression extending;
        public List<JCExpression> implementing;
        public List<JCTree> defs;
        public JCClassDecl(JCModifiers mods, Name name, List<JCTypeParameter> typarams, JCExpression extending, List<JCExpression> implementing, List<JCTree> defs) {
            this.mods = mods;
            this.name = name;
            this.typarams = typarams;
            this.extending = extending;
            this.implementing = implementing;
            this.defs = defs;
        }
        @Override public Tag getTag() { return Tag.CLASSDEF; }
        @Override public void accept(Visitor visitor) { visitor.visitClassDef(this); }
    }

    public static class JCMethodDecl extends JCTree {
        public JCModifiers mods;
        public Name name;
        public JCExpression restype;
        public List<JCTypeParameter> typarams;
        public JCVariableDecl recvparam;
        public List<JCVariableDecl> params;
        public List<JCExpression> thrown;
        public JCBlock body;
        public JCExpression defaultValue;
        public JCMethodDecl(JCModifiers mods, Name name, JCExpression restype, List<JCTypeParameter> typarams, JCVariableDecl recvparam, List<JCVariableDecl> params, List<JCExpression> thrown, JCBlock body, JCExpression defaultValue) {
            this.mods = mods;
            this.name = name;
            this.restype = restype;
            this.typarams = typarams;
            this.recvparam = recvparam;
            this.params = params;
            this.thrown = thrown;
            this.body = body;
            this.defaultValue = defaultValue;
        }
        @Override public Tag getTag() { return Tag.METHODDEF; }
        @Override public void accept(Visitor visitor) { visitor.visitMethodDef(this); }
    }

    public static class JCVariableDecl extends JCStatement {
        public JCModifiers mods;
        public Name name;
        public JCExpression vartype;
        public JCExpression init;
        public JCVariableDecl(JCModifiers mods, Name name, JCExpression vartype, JCExpression init) {
            this.mods = mods;
            this.name = name;
            this.vartype = vartype;
            this.init = init;
        }
        @Override public Tag getTag() { return Tag.VARDEF; }
        @Override public void accept(Visitor visitor) { visitor.visitVarDef(this); }
    }

    public static class JCSkip extends JCStatement {
        public JCSkip() {
        }
        @Override public Tag getTag() { return Tag.SKIP; }
        @Override public void accept(Visitor visitor) { visitor.visitSkip(this); }
    }

    public static class JCBlock extends JCStatement {
        public long flags;
        public List<JCStatement> stats;
        public JCBlock(long flags, List<JCStatement> stats) {
            this.flags = flags;
            this.stats = stats;
        }
        @Override public Tag getTag() { return Tag.BLOCK; }
        @Override public void accept(Visitor visitor) { visitor.visitBlock(this); }
    }

    public static class JCDoWhileLoop extends JCStatement {
        public JCStatement body;
        public JCExpression cond;
        public JCDoWhileLoop(JCStatement body, JCExpression cond) {
            this.body = body;
            this.cond = cond;
        }
        @Override public Tag getTag() { return Tag.DOLOOP; }
        @Override public void accept(Visitor visitor) { visitor.visitDoLoop(this); }
    }

    public static class JCWhileLoop extends JCStatement {
        public JCExpression cond;
        public JCStatement body;
        public JCWhileLoop(JCExpression cond, JCStatement body) {
            this.cond = cond;
            this.body = body;
        }
        @Override public Tag getTag() { return Tag.WHILELOOP; }
        @Override public void accept(Visitor visitor) { visitor.visitWhileLoop(this); }
    }

    public static class JCForLoop extends JCStatement {
        public List<JCStatement> init;
        public JCExpression cond;
        public List<JCExpressionStatement> step;
        public JCStatement body;
        public JCForLoop(List<JCStatement> init, JCExpression cond, List<JCExpressionStatement> step, JCStatement body) {
            this.init = init;
            this.cond = cond;
            this.step = step;
            this.body = body;
        }
        @Override public Tag getTag() { return Tag.FORLOOP; }
        @Override public void accept(Visitor visitor) { visitor.visitForLoop(this); }
    }

    public static class JCEnhancedForLoop extends JCStatement {
        public JCVariableDecl var;
        public JCExpression expr;
        public JCStatement body;
        public JCEnhancedForLoop(JCVariableDecl var, JCExpression expr, JCStatement body) {
            this.var = var;
            this.expr = expr;
            this.body = body;
        }
        @Override public Tag getTag() { return Tag.FOREACHLOOP; }
        @Override public void accept(Visitor visitor) { visitor.visitForeachLoop(this); }
    }

    public static class JCLabeledStatement extends JCStatement {
        public Name label;
        public JCStatement body;
        public JCLabeledStatement(Name label, JCStatement body) {
            this.label = label;
            this.body = body;
        }
        @Override public Tag getTag() { return Tag.LABELLED; }
        @Override public void accept(Visitor visitor) { visitor.visitLabelled(this); }
    }

    public static class JCSwitch extends JCStatement {
        public JCExpression selector;
        public List<JCCase> cases;
        public JCSwitch(JCExpression selector, List<JCCase> cases) {
            this.selector = selector;
            this.cases = cases;
        }
        @Override public Tag getTag() { return Tag.SWITCH; }
        @Override public void accept(Visitor visitor) { visitor.visitSwitch(this); }
    }

    public static class JCCase extends JCStatement {
        public JCExpression pat;
        public List<JCStatement> stats;
        public JCCase(JCExpression pat, List<JCStatement> stats) {
            this.pat = pat;
            this.stats = stats;
        }
        @Override public Tag getTag() { return Tag.CASE; }
        @Override public void accept(Visitor visitor) { visitor.visitCase(this); }
    }

    public static class JCSynchronized extends JCStatement {
        public JCExpression lock;
        public JCBlock body;
        public JCSynchronized(JCExpression lock, JCBlock body) {
            this.lock = lock;
            this.body = body;
        }
        @Override public Tag getTag() { return Tag.SYNCHRONIZED; }
        @Override public void accept(Visitor visitor) { visitor.visitSynchronized(this); }
    }

    public static class JCTry extends JCStatement {
        public List<JCTree> resources;
        public JCBlock body;
        public List<JCCatch> catchers;
        public JCBlock finalizer;
        public JCTry(List<JCTree> resources, JCBlock body, List<JCCatch> catchers, JCBlock finalizer) {
            this.resources = resources;
            this.body = body;
            this.catchers = catchers;
            this.finalizer = finalizer;
        }
        @Override public Tag getTag() { return Tag.TRY; }
        @Override public void accept(Visitor visitor) { visitor.visitTry(this); }
    }

    public static class JCCatch extends JCTree {
        public JCVariableDecl param;
        public JCBlock body;
        public JCCatch(JCVariableDecl param, JCBlock body) {
            this.param = param;
            this.body = body;
        }
        @Override public Tag getTag() { return Tag.CATCH; }
        @Override public void accept(Visitor visitor) { visitor.visitCatch(this); }
    }

    public static class JCConditional extends JCExpression {
        public JCExpression cond;
        public JCExpression truepart;
        public JCExpression falsepart;
        public JCConditional(JCExpression cond, JCExpression truepart, JCExpression falsepart) {
            this.cond = cond;
            this.truepart = truepart;
            this.falsepart = falsepart;
        }
        @Override public Tag getTag() { return Tag.CONDEXPR; }
        @Override public void accept(Visitor visitor) { visitor.visitConditional(this); }
    }

    public static class JCIf extends JCStatement {
        public JCExpression cond;
        public JCStatement thenpart;
        public JCStatement elsepart;
        public JCIf(JCExpression cond, JCStatement thenpart, JCStatement elsepart) {
            this.cond = cond;
            this.thenpart = thenpart;
            this.elsepart = elsepart;
        }
        @Override public Tag getTag() { return Tag.IF; }
        @Override public void accept(Visitor visitor) { visitor.visitIf(this); }
    }

    public static class JCExpressionStatement extends JCStatement {
        public JCExpression expr;
        public JCExpressionStatement(JCExpression expr) {
            this.expr = expr;
        }
        @Override public Tag getTag() { return Tag.EXEC; }
        @Override public void accept(Visitor visitor) { visitor.visitExec(this); }
    }

    public static class JCBreak extends JCStatement {
        public Name label;
        public JCBreak(Name label) {
            this.label = label;
        }
        @Override public Tag getTag() { return Tag.BREAK; }
        @Override public void accept(Visitor visitor) { visitor.visitBreak(this); }
    }

    public static class JCContinue extends JCStatement {
        public Name label;
        public JCContinue(Name label) {
            this.label = label;
        }
        @Override public Tag getTag() { return Tag.CONTINUE; }
        @Override public void accept(Visitor visitor) { visitor.visitContinue(this); }
    }

    public static class JCReturn extends JCStatement {
        public JCExpression expr;
        public JCReturn(JCExpression expr) {
            this.expr = expr;
        }
        @Override public Tag getTag() { return Tag.RETURN; }
        @Override public void accept(Visitor visitor) { visitor.visitReturn(this); }
    }

    public static class JCThrow extends JCStatement {
        public JCExpression expr;
        public JCThrow(JCExpression expr) {
            this.expr = expr;
        }
        @Override public Tag getTag() { return Tag.THROW; }
        @Override public void accept(Visitor visitor) { visitor.visitThrow(this); }
    }

    public static class JCAssert extends JCStatement {
        public JCExpression cond;
        public JCExpression detail;
        public JCAssert(JCExpression cond, JCExpression detail) {
            this.cond = cond;
            this.detail = detail;
        }
        @Override public Tag getTag() { return Tag.ASSERT; }
        @Override public void accept(Visitor visitor) { visitor.visitAssert(this); }
    }

    public static class JCMethodInvocation extends JCExpression {
        public List<JCExpression> typeargs;
        public JCExpression meth;
        public List<JCExpression> args;
        public JCMethodInvocation(List<JCExpression> typeargs, JCExpression meth, List<JCExpression> args) {
            this.typeargs = typeargs == null ? List.nil() : typeargs;
            this.meth = meth;
            this.args = args;
        }
        @Override public Tag getTag() { return Tag.APPLY; }
        @Override public void accept(Visitor visitor) { visitor.visitApply(this); }
    }

    public static class JCNewClass extends JCExpression {
        public JCExpression encl;
        public List<JCExpression> typeargs;
        public JCExpression clazz;
        public List<JCExpression> args;
        public JCClassDecl def;
        public JCNewClass(JCExpression encl, List<JCExpression> typeargs, JCExpression clazz, List<JCExpression> args, JCClassDecl def) {
            this.encl = encl;
            this.typeargs = typeargs == null ? List.nil() : typeargs;
            this.clazz = clazz;
            this.args = args;
            this.def = def;
        }
        @Override public Tag getTag() { return Tag.NEWCLASS; }
        @Override public void accept(Visitor visitor) { visitor.visitNewClass(this); }
    }

    public static class JCNewArray extends JCExpression {
        public JCExpression elemtype;
        public List<JCExpression> dims;
        public List<JCExpression> elems;
        public JCNewArray(JCExpression elemtype, List<JCExpression> dims, List<JCExpression> elems) {
            this.elemtype = elemtype;
            this.dims = dims;
            this.elems = elems;
        }
        @Override public Tag getTag() { return Tag.NEWARRAY; }
        @Override public void accept(Visitor visitor) { visitor.visitNewArray(this); }
    }

    public static class JCParens extends JCExpression {
        public JCExpression expr;
        public JCParens(JCExpression expr) {
            this.expr = expr;
        }
        @Override public Tag getTag() { return Tag.PARENS; }
        @Override public void accept(Visitor visitor) { visitor.visitParens(this); }
    }

    public static class JCAssign extends JCExpression {
        public JCExpression lhs;
        public JCExpression rhs;
        public JCAssign(JCExpression lhs, JCExpression rhs) {
            this.lhs = lhs;
            this.rhs = rhs;
        }
        @Override public Tag getTag() { return Tag.ASSIGN; }
        @Override public void accept(Visitor visitor) { visitor.visitAssign(this); }
    }

    public static class JCAssignOp extends JCExpression {
        public Tag opcode;
        public JCTree lhs;
        public JCTree rhs;
        public JCAssignOp(Tag opcode, JCTree lhs, JCTree rhs) {
            this.opcode = opcode;
            this.lhs = lhs;
            this.rhs = rhs;
        }
        @Override public Tag getTag() { return opcode; }
        @Override public void accept(Visitor visitor) { visitor.visitAssignop(this); }
    }

    public static class JCUnary extends JCExpression {
        public Tag opcode;
        public JCExpression arg;
        public JCUnary(Tag opcode, JCExpression arg) {
            this.opcode = opcode;
            this.arg = arg;
        }
        @Override public Tag getTag() { return opcode; }
        @Override public void accept(Visitor visitor) { visitor.visitUnary(this); }
    }

    public static class JCBinary extends JCExpression {
        public Tag opcode;
        public JCExpression lhs;
        public JCExpression rhs;
        public JCBinary(Tag opcode, JCExpression lhs, JCExpression rhs) {
            this.opcode = opcode;
            this.lhs = lhs;
            this.rhs = rhs;
        }
        @Override public Tag getTag() { return opcode; }
        @Override public void accept(Visitor visitor) { visitor.visitBinary(this); }
    }

    public static class JCTypeCast extends JCExpression {
        public JCTree clazz;
        public JCExpression expr;
        public JCTypeCast(JCTree clazz, JCExpression expr) {
            this.clazz = clazz;
            this.expr = expr;
        }
        @Override public Tag getTag() { return Tag.TYPECAST; }
        @Override public void accept(Visitor visitor) { visitor.visitTypeCast(this); }
    }

    public static class JCInstanceOf extends JCExpression {
        public JCExpression expr;
        public JCTree clazz;
        public JCInstanceOf(JCExpression expr, JCTree clazz) {
            this.expr = expr;
            this.clazz = clazz;
        }
        @Override public Tag getTag() { return Tag.TYPETEST; }
        @Override public void accept(Visitor visitor) { visitor.visitTypeTest(this); }
    }

    public static class JCArrayAccess extends JCExpression {
        public JCExpression indexed;
        public JCExpression index;
        public JCArrayAccess(JCExpression indexed, JCExpression index) {
            this.indexed = indexed;
            this.index = index;
        }
        @Override public Tag getTag() { return Tag.INDEXED; }
        @Override public void accept(Visitor visitor) { visitor.visitIndexed(this); }
    }

    public static class JCFieldAccess extends JCExpression {
        public JCExpression selected;
        public Name name;
        public JCFieldAccess(JCExpression selected, Name name) {
            this.selected = selected;
            this.name = name;
        }
        @Override public Tag getTag() { return Tag.SELECT; }
        @Override public void accept(Visitor visitor) { visitor.visitSelect(this); }
    }

    public static class JCIdent extends JCExpression {
        public Name name;
        public JCIdent(Name name) {
            this.name = name;
        }
        @Override public Tag getTag() { return Tag.IDENT; }
        @Override public void accept(Visitor visitor) { visitor.visitIdent(this); }
    }

    public static class JCLiteral extends JCExpression {
        public TypeTag typetag;
        public Object value;
        public JCLiteral(TypeTag typetag, Object value) {
            this.typetag = typetag;
            this.value = value;
        }
        @Override public Tag getTag() { return Tag.LITERAL; }
        @Override public void accept(Visitor visitor) { visitor.visitLiteral(this); }
        public Object getValue() { return value; }
    }

    public static class JCPrimitiveTypeTree extends JCExpression {
        public TypeTag typetag;
        public JCPrimitiveTypeTree(TypeTag typetag) {
            this.typetag = typetag;
        }
        @Override public Tag getTag() { return Tag.TYPEIDENT; }
        @Override public void accept(Visitor visitor) { visitor.visitTypeIdent(this); }
    }

    public static class JCArrayTypeTree extends JCExpression {
        public JCExpression elemtype;
        public JCArrayTypeTree(JCExpression elemtype) {
            this.elemtype = elemtype;
        }
        @Override public Tag getTag() { return Tag.TYPEARRAY; }
        @Override public void accept(Visitor visitor) { visitor.visitTypeArray(this); }
    }

    public static class JCTypeApply extends JCExpression {
        public JCExpression clazz;
        public List<JCExpression> arguments;
        public JCTypeApply(JCExpression clazz, List<JCExpression> arguments) {
            this.clazz = clazz;
            this.arguments = arguments;
        }
        @Override public Tag getTag() { return Tag.TYPEAPPLY; }
        @Override public void accept(Visitor visitor) { visitor.visitTypeApply(this); }
    }

    public static class JCTypeParameter extends JCTree {
        public Name name;
        public List<JCExpression> bounds;
        public List<JCAnnotation> annotations;
        public JCTypeParameter(Name name, List<JCExpression> bounds, List<JCAnnotation> annotations) {
            this.name = name;
            this.bounds = bounds;
            this.annotations = annotations;
        }
        @Override public Tag getTag() { return Tag.TYPEPARAMETER; }
        @Override public void accept(Visitor visitor) { visitor.visitTypeParameter(this); }
    }

    public static class JCWildcard extends JCExpression {
        public TypeBoundKind kind;
        public JCTree inner;
        public JCWildcard(TypeBoundKind kind, JCTree inner) {
            this.kind = kind;
            this.inner = inner;
        }
        @Override public Tag getTag() { return Tag.WILDCARD; }
        @Override public void accept(Visitor visitor) { visitor.visitWildcard(this); }
    }

    public static class TypeBoundKind extends JCTree {
        public BoundKind kind;
        public TypeBoundKind(BoundKind kind) {
            this.kind = kind;
        }
        @Override public Tag getTag() { return Tag.TYPEBOUNDKIND; }
        @Override public void accept(Visitor visitor) { visitor.visitTypeBoundKind(this); }
    }

    public static class JCAnnotation extends JCExpression {
        public JCTree annotationType;
        public List<JCExpression> args;
        public JCAnnotation(JCTree annotationType, List<JCExpression> args) {
            this.annotationType = annotationType;
            this.args = args;
        }
        @Override public Tag getTag() { return Tag.ANNOTATION; }
        @Override public void accept(Visitor visitor) { visitor.visitAnnotation(this); }
    }

    public static class JCModifiers extends JCTree {
        public long flags;
        public List<JCAnnotation> annotations;
        public JCModifiers(long flags, List<JCAnnotation> annotations) {
            this.flags = flags;
            this.annotations = annotations;
        }
        @Override public Tag getTag() { return Tag.MODIFIERS; }
        @Override public void accept(Visitor visitor) { visitor.visitModifiers(this); }
    }

    public static class JCErroneous extends JCExpression {
        public List<? extends JCTree> errs;
        public JCErroneous(List<? extends JCTree> errs) {
            this.errs = errs;
        }
        @Override public Tag getTag() { return Tag.ERRONEOUS; }
        @Override public void accept(Visitor visitor) { visitor.visitErroneous(this); }
    }

    public static class LetExpr extends JCExpression {
        public List<JCStatement> defs;
        public JCTree expr;
        // A syntax type supplied by codegen's checked expression, not a javac Type.
        private JCExpression resultType;
        public JCExpression resultType() { return resultType; }
        public LetExpr withResultType(JCExpression type) { resultType = type; return this; }
        public LetExpr(List<JCStatement> defs, JCTree expr) {
            this.defs = defs;
            this.expr = expr;
        }
        @Override public Tag getTag() { return Tag.LETEXPR; }
        @Override public void accept(Visitor visitor) { visitor.visitLetExpr(this); }
    }

    public abstract static class Visitor {
        public void visitTree(JCTree tree) { throw new UnsupportedOperationException("Unhandled tree: " + tree.getClass().getSimpleName()); }
        public void visitTopLevel(JCCompilationUnit tree) { visitTree(tree); }
        public void visitImport(JCImport tree) { visitTree(tree); }
        public void visitClassDef(JCClassDecl tree) { visitTree(tree); }
        public void visitMethodDef(JCMethodDecl tree) { visitTree(tree); }
        public void visitVarDef(JCVariableDecl tree) { visitTree(tree); }
        public void visitSkip(JCSkip tree) { visitTree(tree); }
        public void visitBlock(JCBlock tree) { visitTree(tree); }
        public void visitDoLoop(JCDoWhileLoop tree) { visitTree(tree); }
        public void visitWhileLoop(JCWhileLoop tree) { visitTree(tree); }
        public void visitForLoop(JCForLoop tree) { visitTree(tree); }
        public void visitForeachLoop(JCEnhancedForLoop tree) { visitTree(tree); }
        public void visitLabelled(JCLabeledStatement tree) { visitTree(tree); }
        public void visitSwitch(JCSwitch tree) { visitTree(tree); }
        public void visitCase(JCCase tree) { visitTree(tree); }
        public void visitSynchronized(JCSynchronized tree) { visitTree(tree); }
        public void visitTry(JCTry tree) { visitTree(tree); }
        public void visitCatch(JCCatch tree) { visitTree(tree); }
        public void visitConditional(JCConditional tree) { visitTree(tree); }
        public void visitIf(JCIf tree) { visitTree(tree); }
        public void visitExec(JCExpressionStatement tree) { visitTree(tree); }
        public void visitBreak(JCBreak tree) { visitTree(tree); }
        public void visitContinue(JCContinue tree) { visitTree(tree); }
        public void visitReturn(JCReturn tree) { visitTree(tree); }
        public void visitThrow(JCThrow tree) { visitTree(tree); }
        public void visitAssert(JCAssert tree) { visitTree(tree); }
        public void visitApply(JCMethodInvocation tree) { visitTree(tree); }
        public void visitNewClass(JCNewClass tree) { visitTree(tree); }
        public void visitNewArray(JCNewArray tree) { visitTree(tree); }
        public void visitParens(JCParens tree) { visitTree(tree); }
        public void visitAssign(JCAssign tree) { visitTree(tree); }
        public void visitAssignop(JCAssignOp tree) { visitTree(tree); }
        public void visitUnary(JCUnary tree) { visitTree(tree); }
        public void visitBinary(JCBinary tree) { visitTree(tree); }
        public void visitTypeCast(JCTypeCast tree) { visitTree(tree); }
        public void visitTypeTest(JCInstanceOf tree) { visitTree(tree); }
        public void visitIndexed(JCArrayAccess tree) { visitTree(tree); }
        public void visitSelect(JCFieldAccess tree) { visitTree(tree); }
        public void visitIdent(JCIdent tree) { visitTree(tree); }
        public void visitLiteral(JCLiteral tree) { visitTree(tree); }
        public void visitTypeIdent(JCPrimitiveTypeTree tree) { visitTree(tree); }
        public void visitTypeArray(JCArrayTypeTree tree) { visitTree(tree); }
        public void visitTypeApply(JCTypeApply tree) { visitTree(tree); }
        public void visitTypeParameter(JCTypeParameter tree) { visitTree(tree); }
        public void visitWildcard(JCWildcard tree) { visitTree(tree); }
        public void visitTypeBoundKind(TypeBoundKind tree) { visitTree(tree); }
        public void visitAnnotation(JCAnnotation tree) { visitTree(tree); }
        public void visitModifiers(JCModifiers tree) { visitTree(tree); }
        public void visitErroneous(JCErroneous tree) { visitTree(tree); }
        public void visitLetExpr(LetExpr tree) { visitTree(tree); }
    }

    public interface Factory {
        JCCompilationUnit TopLevel(List<JCAnnotation> packageAnnotations, JCExpression pid, List<JCTree> defs);
        JCImport Import(JCTree qualid, boolean staticImport);
        JCClassDecl ClassDef(JCModifiers mods, Name name, List<JCTypeParameter> typarams, JCExpression extending, List<JCExpression> implementing, List<JCTree> defs);
        JCMethodDecl MethodDef(JCModifiers mods, Name name, JCExpression restype, List<JCTypeParameter> typarams, JCVariableDecl recvparam, List<JCVariableDecl> params, List<JCExpression> thrown, JCBlock body, JCExpression defaultValue);
        JCVariableDecl VarDef(JCModifiers mods, Name name, JCExpression vartype, JCExpression init);
        JCSkip Skip();
        JCBlock Block(long flags, List<JCStatement> stats);
        JCDoWhileLoop DoLoop(JCStatement body, JCExpression cond);
        JCWhileLoop WhileLoop(JCExpression cond, JCStatement body);
        JCForLoop ForLoop(List<JCStatement> init, JCExpression cond, List<JCExpressionStatement> step, JCStatement body);
        JCEnhancedForLoop ForeachLoop(JCVariableDecl var, JCExpression expr, JCStatement body);
        JCLabeledStatement Labelled(Name label, JCStatement body);
        JCSwitch Switch(JCExpression selector, List<JCCase> cases);
        JCCase Case(JCExpression pat, List<JCStatement> stats);
        JCSynchronized Synchronized(JCExpression lock, JCBlock body);
        JCTry Try(List<JCTree> resources, JCBlock body, List<JCCatch> catchers, JCBlock finalizer);
        JCCatch Catch(JCVariableDecl param, JCBlock body);
        JCConditional Conditional(JCExpression cond, JCExpression truepart, JCExpression falsepart);
        JCIf If(JCExpression cond, JCStatement thenpart, JCStatement elsepart);
        JCExpressionStatement Exec(JCExpression expr);
        JCBreak Break(Name label);
        JCContinue Continue(Name label);
        JCReturn Return(JCExpression expr);
        JCThrow Throw(JCExpression expr);
        JCAssert Assert(JCExpression cond, JCExpression detail);
        JCMethodInvocation Apply(List<JCExpression> typeargs, JCExpression meth, List<JCExpression> args);
        JCNewClass NewClass(JCExpression encl, List<JCExpression> typeargs, JCExpression clazz, List<JCExpression> args, JCClassDecl def);
        JCNewArray NewArray(JCExpression elemtype, List<JCExpression> dims, List<JCExpression> elems);
        JCParens Parens(JCExpression expr);
        JCAssign Assign(JCExpression lhs, JCExpression rhs);
        JCAssignOp Assignop(Tag opcode, JCTree lhs, JCTree rhs);
        JCUnary Unary(Tag opcode, JCExpression arg);
        JCBinary Binary(Tag opcode, JCExpression lhs, JCExpression rhs);
        JCTypeCast TypeCast(JCTree clazz, JCExpression expr);
        JCInstanceOf TypeTest(JCExpression expr, JCTree clazz);
        JCArrayAccess Indexed(JCExpression indexed, JCExpression index);
        JCFieldAccess Select(JCExpression selected, Name name);
        JCIdent Ident(Name name);
        JCLiteral Literal(TypeTag typetag, Object value);
        JCPrimitiveTypeTree TypeIdent(TypeTag typetag);
        JCArrayTypeTree TypeArray(JCExpression elemtype);
        JCTypeApply TypeApply(JCExpression clazz, List<JCExpression> arguments);
        JCTypeParameter TypeParameter(Name name, List<JCExpression> bounds, List<JCAnnotation> annotations);
        JCWildcard Wildcard(TypeBoundKind kind, JCTree inner);
        TypeBoundKind TypeBoundKind(BoundKind kind);
        JCAnnotation Annotation(JCTree annotationType, List<JCExpression> args);
        JCModifiers Modifiers(long flags, List<JCAnnotation> annotations);
        JCErroneous Erroneous(List<? extends JCTree> errs);
        LetExpr LetExpr(List<JCStatement> defs, JCTree expr);
        JCMethodDecl MethodDef(JCModifiers mods, Name name, JCExpression restype, List<JCTypeParameter> typarams, List<JCVariableDecl> params, List<JCExpression> thrown, JCBlock body, JCExpression defaultValue);
        JCClassDecl AnonymousClassDef(JCModifiers mods, List<JCTree> defs);
        JCTry Try(JCBlock body, List<JCCatch> catchers, JCBlock finalizer);
        JCTypeParameter TypeParameter(Name name, List<JCExpression> bounds);
        JCModifiers Modifiers(long flags);
        JCErroneous Erroneous();
        LetExpr LetExpr(JCVariableDecl def, JCTree expr);
        LetExpr LetExpr(JCVariableDecl def, List<JCStatement> stats, JCTree expr);
        LetExpr LetExpr(List<JCVariableDecl> defs, List<JCStatement> stats, JCTree expr);
        LetExpr LetExpr(List<JCStatement> prestats, List<JCVariableDecl> defs, List<JCStatement> stats, JCTree expr);
        JCExpression Type(JCExpression type);
        JCExpression QualIdent(JCExpression type);
        JCExpression QualIdent(Name qualifiedName);
        JCIdent Ident(JCVariableDecl variable);
        JCLiteral Literal(Object value);
    }
}
