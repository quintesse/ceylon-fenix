package org.eclipse.ceylon.fenix.jvm;

import java.math.BigInteger;
import java.util.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Positive syntax gate followed by declaration-identity-based typed admission/lowering. */
final class ScalarLowering {
    // Concrete syntax classes only: unknown future grammar nodes fail closed.
    private static final Set<String> SYNTAX = Set.of(
        "CompilationUnit", "ImportList", "Import", "ImportPath", "ImportMemberOrTypeList",
        "ImportMember", "ImportType", "ImportWildcard", "Alias", "Identifier", "MethodDefinition", "MethodDeclaration",
        "AnnotationList", "Annotation", "BaseMemberExpression", "InferredTypeArguments",
        "PositionalArgumentList", "ListedArgument", "ParameterList", "ValueParameterDeclaration",
        "AttributeDeclaration", "BaseType", "GroupedType", "OptionalType", "VoidModifier", "ValueModifier", "Block",
        "ExistsCondition", "Variable", "SyntheticVariable", "Break", "Continue",
        "ForStatement", "ForClause", "ValueIterator", "RangeOp",
        "SpecifierExpression", "LazySpecifierExpression", "InitializerExpression", "Expression",
        "ParExpression", "Return", "ExpressionStatement", "SpecifierStatement", "IfStatement", "IfClause", "ElseClause",
        "WhileStatement", "WhileClause", "ConditionList", "BooleanCondition", "NaturalLiteral",
        "StringLiteral", "StringTemplate", "InvocationExpression", "AssignOp",
        "PositiveOp", "NegativeOp", "NotOp", "SumOp", "DifferenceOp", "ProductOp", "QuotientOp",
        "RemainderOp", "SmallerOp", "LargerOp", "SmallAsOp", "LargeAsOp", "EqualOp", "NotEqualOp",
        "AndOp", "OrOp", "BaseTypeExpression", "QualifiedMemberExpression", "MemberOp"
    );
    /** Parser diagnostics and syntax-admission errors only; no semantic models escape this pass. */
    static List<Diagnostic> originalSyntax(List<SourceUnit> sources) {
        var diagnostics = new ArrayList<Diagnostic>();
        for (var source : sources) {
            var parsed = CeylonParserFacade.parse(source.sourceName(), source.source());
            diagnostics.addAll(parsed.diagnostics());
            // Collect diagnostics for every source, but never traverse broken trees.
            if (!parsed.successful()) continue;
            parsed.compilationUnit().visit(new Visitor() {
                private final Set<Tree.Term> directRanges = Collections.newSetFromMap(new IdentityHashMap<>());
                @Override public void visit(Tree.ForStatement n) {
                    var clause = n.getForClause();
                    var iterator = clause == null ? null : clause.getForIterator();
                    var specifier = iterator == null ? null : iterator.getSpecifierExpression();
                    var input = specifier == null ? null : ungroup(specifier.getExpression());
                    if (n.getElseClause() != null || !(iterator instanceof Tree.ValueIterator)
                            || !(input instanceof Tree.RangeOp)) {
                        diagnostics.add(diagnostic(source.sourceName(), n, Diagnostic.Origin.UNSUPPORTED,
                                "Only direct integer-literal range loops with one value iterator and no loop-else are executable"));
                        return;
                    }
                    directRanges.add(input);
                    try { super.visit(n); } finally { directRanges.remove(input); }
                }
                @Override public void visitAny(Node n) {
                    if (!SYNTAX.contains(n.getClass().getSimpleName())
                            || n instanceof Tree.RangeOp && !directRanges.contains(n)
                            || n instanceof Tree.ExistsCondition e && e.getNot()
                            || n instanceof Tree.ConditionList c && c.getConditions().size() != 1) {
                        diagnostics.add(diagnostic(source.sourceName(), n, Diagnostic.Origin.UNSUPPORTED,
                                "Unsupported JVM scalar syntax: " + n.getNodeType()));
                        return;
                    }
                    super.visitAny(n);
                }
            }.setExceptionHandler((e, n) -> { throw new IllegalStateException("Syntax admission failed", e); }));
        }
        return diagnostics;
    }

    private final List<Diagnostic> diagnostics;
    private final IdentityHashMap<Declaration, String> bindings = new IdentityHashMap<>();
    // Runtime null state is independent of the frontend's nominal String type.
    private final IdentityHashMap<Declaration, Kind> bindingKinds = new IdentityHashMap<>();
    private final IdentityHashMap<Tree.ConditionList, Capture> captures = new IdentityHashMap<>();
    private Kind functionResult;
    private final Deque<Loop> loops = new ArrayDeque<>();
    private int nextLoop;
    private final Set<Declaration> functions = Collections.newSetFromMap(new IdentityHashMap<>());
    private JavaBindings javaBindings = JavaBindings.empty();
    private CheckedUnit current;
    private Unit unit;
    ScalarLowering(List<Diagnostic> diagnostics) { this.diagnostics = diagnostics; }
    private static final class Rejected extends RuntimeException {}
    private void reject(Node n, String text) {
        diagnostics.add(diagnostic(current.sourceName(), n, Diagnostic.Origin.UNSUPPORTED, text));
        throw new Rejected();
    }
    private <T> T required(T value) {
        if (value == null) throw new IllegalStateException("Missing semantic model after successful checking");
        return value;
    }
    // '$' is a Java identifier character, but cannot start an admitted dependency package segment.
    private String bind(Declaration d) { return bindings.computeIfAbsent(required(d), key -> "$b" + bindings.size()); }
    private Location loc(Node n) {
        var t = n.getToken();
        return new Location(current.sourceName(), t == null ? 0 : t.getLine(),
                t == null ? 0 : t.getCharPositionInLine() + 1);
    }
    static Diagnostic diagnostic(String source, Node n, Diagnostic.Origin origin, String text) {
        var t = n == null ? null : n.getToken();
        return new Diagnostic(source, Diagnostic.Severity.ERROR, origin,
                t == null ? 0 : Math.max(0, t.getLine()),
                t == null || t.getLine() <= 0 ? 0 : t.getCharPositionInLine() + 1, text, 0);
    }
    private Kind scalar(Type type, Node n) {
        var t = required(type).resolveAliases();
        var d = required(t.getDeclaration());
        if (d == unit.getIntegerDeclaration()) return Kind.INTEGER;
        if (d == unit.getStringDeclaration()) return Kind.STRING;
        if (t.isExactly(unit.getOptionalType(unit.getStringType()))) return Kind.NULLABLE_STRING;
        if (d == unit.getBooleanDeclaration()
                || d == unit.getTrueValueDeclaration().getType().getDeclaration()
                || d == unit.getFalseValueDeclaration().getType().getDeclaration()) return Kind.BOOLEAN;
        reject(n, "Unsupported JVM scalar type: " + t.asString());
        throw new AssertionError();
    }
    private boolean language(Declaration d, String name) { return d == unit.getLanguageModuleDeclaration(name); }
    private boolean allowedImport(Declaration d) {
        return javaBindings.isOwner(d) || functions.contains(d) || List.of("Integer", "Boolean", "String", "true", "false",
                "print", "shared", "variable", "null").stream().anyMatch(name -> language(d, name));
    }
    private void annotations(Tree.Declaration n, boolean function) {
        var list = n.getAnnotationList();
        if (list == null) return;
        if (list.getAnonymousAnnotation() != null) reject(list, "Documentation annotations are outside JVM scalar scope");
        for (var a : list.getAnnotations()) {
            if (!(a.getPrimary() instanceof Tree.BaseMemberExpression m)
                    || !(function ? language(m.getDeclaration(), "shared") : language(m.getDeclaration(), "variable"))
                    || a.getPositionalArgumentList() == null
                    || !a.getPositionalArgumentList().getPositionalArguments().isEmpty()
                    || a.getNamedArgumentList() != null)
                reject(a, "Unsupported annotation for JVM scalar declaration");
        }
    }
    Application lower(TypecheckResult checked, EntryPoint entry) {
        javaBindings = checked.javaBindings();
        for (var u : checked.units()) for (var d : u.compilationUnit().getDeclarations())
            if (d instanceof Tree.AnyMethod m) { functions.add(required(m.getDeclarationModel())); bind(m.getDeclarationModel()); }
        String entryBinding = null;
        var lowered = new ArrayList<Function>();
        for (var u : checked.units()) {
            current = u; unit = u.compilationUnit().getUnit();
            if (u.compilationUnit().getImportList() != null)
                u.compilationUnit().getImportList().visit(new Visitor() {
                    @Override public void visit(Tree.ImportMemberOrType n) {
                        if (!allowedImport(required(n.getDeclarationModel())))
                            diagnostics.add(diagnostic(current.sourceName(), n, Diagnostic.Origin.UNSUPPORTED,
                                    "Imported declaration is outside JVM scalar scope"));
                        super.visit(n);
                    }
                    @Override public void visit(Tree.ImportMemberOrTypeList n) {
                        if (n.getImportWildcard() != null)
                            for (var imported : required(n.getImportList()).getImports())
                                if (!allowedImport(required(imported.getDeclaration())))
                                    diagnostics.add(diagnostic(current.sourceName(), n.getImportWildcard(), Diagnostic.Origin.UNSUPPORTED,
                                            "Wildcard imports a declaration outside JVM scalar scope"));
                        super.visit(n);
                    }
                }.setExceptionHandler((e,n) -> { throw new IllegalStateException("Import admission failed",e); }));
            for (var d : u.compilationUnit().getDeclarations()) {
                if (u.packageName().equals(entry.packageName())
                        && entry.functionName().equals(required(d.getDeclarationModel()).getName())) {
                    var model = d instanceof Tree.AnyMethod m ? m.getDeclarationModel() : null;
                    if (model != null && model.isShared() && model.isDeclaredVoid() && model.getParameterLists().size() == 1
                            && model.getFirstParameterList().getParameters().isEmpty()) entryBinding = bind(model);
                    else diagnostics.add(diagnostic(u.sourceName(), d, Diagnostic.Origin.UNSUPPORTED,
                            "Entry must be shared, declared void, and have one empty parameter list"));
                }
                try {
                    if (!(d instanceof Tree.AnyMethod)) reject(d, "Only top-level scalar functions are executable");
                    try { lowered.add(function((Tree.AnyMethod)d)); }
                    finally { loops.clear(); }
                } catch (Rejected ignored) { /* Keep checking every supplied top-level declaration. */ }
            }
        }
        if (entryBinding == null && diagnostics.stream().noneMatch(d -> d.message().startsWith("Entry must")))
            diagnostics.add(diagnostic(entry.packageName() + "::" + entry.functionName(), null,
                    Diagnostic.Origin.UNSUPPORTED, "Entry function not found"));
        return new Application(lowered, entryBinding);
    }
    private Function function(Tree.AnyMethod m) {
        annotations(m, true);
        if (m.getTypeParameterList() != null || m.getTypeConstraintList() != null
                || m.getParameterLists().size() != 1 || m.getType() instanceof Tree.FunctionModifier)
            reject(m, "Function requires explicit scalar/void result, one parameter list, and no generics");
        var model = required(m.getDeclarationModel());
        Kind result = model.isDeclaredVoid() ? Kind.VOID : scalar(model.getType(), m);
        functionResult = result;
        var parameters = new ArrayList<Parameter>();
        for (var p : m.getParameterLists().getFirst().getParameters()) {
            if (!(p instanceof Tree.ValueParameterDeclaration)) reject(p, "Only required scalar value parameters are supported");
            var pm = required(p.getParameterModel());
            if (pm.isDefaulted() || pm.isSequenced()) reject(p, "Defaulted and sequenced parameters are unsupported");
            var td = ((Tree.ValueParameterDeclaration)p).getTypedDeclaration();
            annotations(td, false);
            if (td.getAnnotationList() != null && !td.getAnnotationList().getAnnotations().isEmpty())
                reject(p, "Parameter modifiers are unsupported");
            var kind = scalar(pm.getModel().getType(), p);
            bindingKinds.put(pm.getModel(), kind);
            parameters.add(new Parameter(kind, bind(pm.getModel())));
        }
        List<Statement> body;
        if (m instanceof Tree.MethodDefinition definition) body = block(definition.getBlock());
        else {
            var spec = ((Tree.MethodDeclaration)m).getSpecifierExpression();
            if (spec == null) { reject(m, "Function must have a body"); throw new AssertionError(); }
            var term = spec.getExpression().getTerm();
            var e = result == Kind.VOID && term instanceof Tree.InvocationExpression c ? call(c, true) : expr(spec.getExpression());
            if (result != Kind.VOID) consume(e, result, spec);
            body = List.of(stmt(result == Kind.VOID ? "eval" : "return", null, result, e, List.of(), List.of(), m));
        }
        return new Function(bind(model), result, parameters, body, loc(m));
    }
    private Statement stmt(String op, String name, Kind type, Expr e, List<Statement> body, List<Statement> alt, Node n) {
        return new Statement(op, name, type, e, body, alt, loc(n));
    }
    private List<Statement> block(Tree.Block block) {
        if (block.getImportList() != null) reject(block, "Block imports are unsupported");
        var result = new ArrayList<Statement>();
        for (var s : block.getStatements()) result.add(statement(s));
        return result;
    }
    private Statement statement(Tree.Statement s) {
        if (s instanceof Tree.Break || s instanceof Tree.Continue) {
            // Invalid contexts must already have been diagnosed by ControlFlowVisitor.
            if (loops.isEmpty()) throw new IllegalStateException("Transfer without checked source loop");
            return new Statement(s instanceof Tree.Break ? "break" : "continue", null, null, null,
                    List.of(), List.of(), loc(s), null, loops.peek());
        }
        if (s instanceof CustomTree.GuardedVariable g) {
            var capture = captures.get(g.getConditionList());
            if (capture == null) reject(g, "Guarded binding requires an admitted exists condition");
            view(g, capture, g.isReversed() ? Kind.NULL : Kind.STRING);
            return stmt("view", null, null, null, List.of(), List.of(), s);
        }
        if (s instanceof Tree.SpecifierStatement spec) {
            if (!(spec.getBaseMemberExpression() instanceof Tree.BaseMemberExpression m)
                    || spec.getSpecifierExpression() instanceof Tree.LazySpecifierExpression)
                reject(s, "Only eager mutable-local assignment is supported");
            var d = required(((Tree.BaseMemberExpression)spec.getBaseMemberExpression()).getDeclaration());
            if (!(d instanceof org.eclipse.ceylon.model.typechecker.model.Value v) || !v.isVariable()
                    || !bindings.containsKey(d)) reject(s, "Assignment requires a mutable local");
            var value = expr(spec.getSpecifierExpression().getExpression());
            consume(value, required(bindingKinds.get(d)), s);
            return stmt("assign", bind(d), null, value, List.of(), List.of(), s);
        }
        if (s instanceof Tree.AttributeDeclaration a) {
            annotations(a, false);
            var d = required(a.getDeclarationModel());
            if (a.getSpecifierOrInitializerExpression() == null
                    || a.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression)
                reject(a, "Locals must have eager scalar initializers");
            Kind k = scalar(d.getType(), a);
            if (a.getType() instanceof Tree.ValueModifier && d.hasUncheckedNullType() && k == Kind.STRING)
                k = Kind.NULLABLE_STRING;
            var init = expr(a.getSpecifierOrInitializerExpression().getExpression());
            consume(init, k, a);
            bindingKinds.put(d, k);
            return stmt("local", bind(d), k, init, List.of(), List.of(), a);
        }
        if (s instanceof Tree.Return r) {
            var value = r.getExpression() == null ? null : expr(r.getExpression());
            if (value != null) consume(value, functionResult, r);
            return stmt("return", null, null, value, List.of(), List.of(), s);
        }
        if (s instanceof Tree.ExpressionStatement es) {
            var t = es.getExpression().getTerm();
            if (t instanceof Tree.AssignOp a) {
                if (!(a.getLeftTerm() instanceof Tree.BaseMemberExpression)) reject(a, "Assignment requires a mutable local");
                var d = required(((Tree.BaseMemberExpression)a.getLeftTerm()).getDeclaration());
                if (!(d instanceof org.eclipse.ceylon.model.typechecker.model.Value v) || !v.isVariable()
                        || !bindings.containsKey(d)) reject(a, "Assignment requires a mutable local");
                var value = expr(a.getRightTerm());
                consume(value, required(bindingKinds.get(d)), a);
                return stmt("assign", bind(d), null, value, List.of(), List.of(), s);
            }
            if (!(t instanceof Tree.InvocationExpression)) reject(s, "Only direct calls are expression statements");
            return stmt("eval", null, null, call((Tree.InvocationExpression)t, true), List.of(), List.of(), s);
        }
        if (s instanceof Tree.IfStatement i) {
            var c = i.getIfClause();
            var capture = capture(c.getConditionList());
            if (capture != null) {
                var body = block(c.getBlock());
                var alternative = i.getElseClause();
                if (alternative != null && alternative.getVariable() != null)
                    view(alternative.getVariable(), capture, Kind.NULL);
                return new Statement("ifExists", null, null, null, body,
                        alternative == null ? List.of() : block(alternative.getBlock()), loc(s), capture);
            }
            return stmt("if", null, null, condition(c.getConditionList()), block(c.getBlock()),
                    i.getElseClause() == null ? List.of() : block(i.getElseClause().getBlock()), s);
        }
        if (s instanceof Tree.WhileStatement w) {
            var target = new Loop(nextLoop++);
            loops.push(target);
            try {
                var c = w.getWhileClause();
                var capture = capture(c.getConditionList());
                return new Statement(capture == null ? "while" : "whileExists", null, null,
                        capture == null ? condition(c.getConditionList()) : null,
                        block(c.getBlock()), List.of(), loc(s), capture, target);
            } finally { loops.pop(); }
        }
        if (s instanceof Tree.ForStatement f) {
            var clause = required(f.getForClause());
            var iterator = (Tree.ValueIterator)required(clause.getForIterator());
            var range = (Tree.RangeOp)ungroup(required(iterator.getSpecifierExpression()).getExpression());
            var type = required(range.getTypeModel()).resolveAliases();
            if (required(type.getDeclaration()) != unit.getRangeDeclaration()
                    || type.getTypeArgumentList().size() != 1
                    || !required(type.getTypeArgumentList().getFirst()).isExactly(unit.getIntegerType()))
                reject(range, "Executable span requires genuine Range<Integer>");
            var variable = required(iterator.getVariable());
            annotations(variable, false);
            var declaration = required(variable.getDeclarationModel());
            if (declaration.isVariable()) reject(variable, "Range iterator must be immutable");
            if (!required(declaration.getType()).resolveAliases().isExactly(unit.getIntegerType()))
                reject(variable, "Range iterator must be Integer, not a broader carrier");
            long first = endpoint(range.getLeftTerm());
            long last = endpoint(range.getRightTerm());
            if (BigInteger.valueOf(last).subtract(BigInteger.valueOf(first)).abs()
                    .compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0)
                reject(range, "Integer span endpoint distance exceeds Long.MAX_VALUE");
            bindingKinds.put(declaration, Kind.INTEGER);
            var span = new IntegerSpan(first, last, bind(declaration));
            var target = new Loop(nextLoop++);
            loops.push(target);
            try {
                return new Statement("span", null, null, null, block(clause.getBlock()), List.of(),
                        loc(s), null, target, span);
            } finally { loops.pop(); }
        }
        reject(s, "Unsupported JVM scalar statement: " + s.getNodeType());
        throw new AssertionError();
    }
    private void view(Tree.Variable variable, Capture capture, Kind kind) {
        var d = required(variable.getDeclarationModel());
        if (kind == Kind.STRING && (scalar(d.getType(), variable) != Kind.STRING || d.hasUncheckedNullType()))
            reject(variable, "Present exists binding must be non-null scalar String");
        // Synthetic null views can be Nothing+unchecked. Only the originating
        // admitted condition authorizes this representation, never the type alone.
        bindings.put(d, capture.binding());
        bindingKinds.put(d, kind);
    }
    private Capture capture(Tree.ConditionList list) {
        if (list.getConditions().size() != 1) reject(list, "Requires exactly one Boolean or positive exists condition");
        if (!(list.getConditions().getFirst() instanceof Tree.ExistsCondition e)) return null;
        if (e.getNot() || !(e.getVariable() instanceof Tree.Variable))
            reject(e, "Requires one positive exists binding");
        var variable = (Tree.Variable)e.getVariable();
        var value = expr(required(variable.getSpecifierExpression()).getExpression());
        if (value.type() != Kind.STRING && value.type() != Kind.NULLABLE_STRING)
            reject(e, "exists requires nullable text");
        var captured = new Capture(bind(required(variable.getDeclarationModel())), value);
        view(variable, captured, Kind.STRING);
        captures.put(list, captured);
        return captured;
    }
    private boolean possiblyNull(Expr value) { return value.type() == Kind.NULLABLE_STRING || value.type() == Kind.NULL; }
    private void nonNull(Expr value, Node n) {
        if (possiblyNull(value)) reject(n, "Possibly-null text requires nullable storage or exists narrowing; implicit null fences are unsupported");
    }
    private void consume(Expr value, Kind expected, Node n) {
        if (expected != Kind.NULLABLE_STRING) nonNull(value, n);
        boolean text = expected == Kind.NULLABLE_STRING
                && (value.type() == Kind.STRING || possiblyNull(value));
        if (!text && value.type() != expected) reject(n, "Unsupported value carrier for scalar consumption");
    }
    private Expr condition(Tree.ConditionList list) {
        if (list.getConditions().size() != 1 || !(list.getConditions().getFirst() instanceof Tree.BooleanCondition))
            reject(list, "Requires exactly one Boolean condition");
        return expr(((Tree.BooleanCondition)list.getConditions().getFirst()).getExpression());
    }
    private Expr make(Kind type, String op, String value, List<Expr> args, Node n) {
        return new Expr(type, op, value, args, loc(n));
    }
    private Expr integer(Tree.NaturalLiteral n, boolean immediateNegative) {
        String text = n.getText();
        int radix = text.startsWith("#") ? 16 : text.startsWith("$") ? 2 : 10;
        BigInteger value = new BigInteger(radix == 10 ? text : text.substring(1), radix);
        BigInteger limit = radix == 10
                ? (immediateNegative ? BigInteger.ONE.shiftLeft(63) : BigInteger.valueOf(Long.MAX_VALUE))
                : BigInteger.ONE.shiftLeft(64).subtract(BigInteger.ONE);
        if (value.compareTo(limit) > 0) {
            diagnostics.add(diagnostic(current.sourceName(), n, Diagnostic.Origin.CODEGEN, "Integer literal exceeds JVM 64-bit range"));
            throw new Rejected();
        }
        if (immediateNegative) value = value.negate();
        return make(Kind.INTEGER, "literal", Long.toString(value.longValue()) + "L", List.of(), n);
    }
    private static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression e) term = e.getTerm();
        return term;
    }
    private long endpoint(Tree.Term term) {
        var shape = ungroup(required(term));
        if (shape instanceof Tree.PositiveOp || shape instanceof Tree.NegativeOp)
            shape = ungroup(((Tree.UnaryOperatorExpression)shape).getTerm());
        if (!(shape instanceof Tree.NaturalLiteral))
            reject(term, "Range endpoints require integer literals with at most one unary sign");
        if (!required(term.getTypeModel()).resolveAliases().isExactly(unit.getIntegerType()))
            reject(term, "Range endpoints must be Integer");
        // Lower the ORIGINAL shape, retaining immediate-negative-minimum rules:
        // -(9223372036854775808) must still fail, unlike (-9223372036854775808).
        return literalValue(expr(term));
    }
    private long literalValue(Expr e) {
        if (e.operation().equals("literal")) return Long.parseLong(e.value().substring(0, e.value().length()-1));
        if (e.operation().equals("unary")) {
            long value = literalValue(e.operands().getFirst());
            return e.value().equals("-") ? -value : value;
        }
        throw new IllegalStateException("Validated endpoint did not lower to integer literal");
    }
    private Expr string(Tree.StringLiteral s) {
        String value = s.getText();
        long bytes = value.chars().map(c -> c == 0 ? 2 : c <= 127 ? 1 : c <= 2047 ? 2 : 3).asLongStream().sum();
        if (bytes > 60000) reject(s, "String literal exceeds backend size limit (60000 modified UTF-8 bytes)");
        return make(Kind.STRING, "string", value, List.of(), s);
    }
    private Expr expr(Tree.Term t) {
        required(t);
        if (t instanceof Tree.Expression e) return expr(e.getTerm());
        if (t instanceof Tree.InvocationExpression call) return call(call, false);
        if (t instanceof Tree.BaseMemberExpression m) {
            var d = required(m.getDeclaration());
            if (language(d, "null")) return make(Kind.NULL, "literal", "null", List.of(), t);
            var kind = bindingKinds.get(d);
            if (kind != null && bindings.containsKey(d)) return make(kind, "read", bind(d), List.of(), t);
        }
        Kind k = scalar(t.getTypeModel(), t);
        if (t instanceof Tree.NaturalLiteral n) return integer(n, false);
        if (t instanceof Tree.StringLiteral s) return string(s);
        if (t instanceof Tree.StringTemplate st) {
            var parts = new ArrayList<Expr>();
            for (int i = 0; i < st.getStringLiterals().size(); i++) {
                parts.add(string(st.getStringLiterals().get(i)));
                if (i < st.getExpressions().size()) {
                    var part = expr(st.getExpressions().get(i)); nonNull(part, st.getExpressions().get(i)); parts.add(part);
                }
            }
            return make(k, "template", "", parts, t);
        }
        if (t instanceof Tree.BaseMemberExpression m) {
            var d = required(m.getDeclaration());
            if (d == unit.getTrueValueDeclaration() || d == unit.getFalseValueDeclaration())
                return make(k, "literal", d == unit.getTrueValueDeclaration() ? "true" : "false", List.of(), t);
            if (!bindings.containsKey(d) || functions.contains(d)) reject(t, "Only local scalar reads are supported");
            return make(k, "read", bind(d), List.of(), t);
        }
        if (t instanceof Tree.UnaryOperatorExpression u) {
            String op = t instanceof Tree.NegativeOp ? "-" : t instanceof Tree.PositiveOp ? "+" : t instanceof Tree.NotOp ? "!" : null;
            if (op == null) reject(t, "Unsupported unary operator");
            if (t instanceof Tree.NegativeOp && u.getTerm() instanceof Tree.NaturalLiteral n) return integer(n, true);
            var operand = expr(u.getTerm());
            nonNull(operand, u);
            if (operand.type() != (op.equals("!") ? Kind.BOOLEAN : Kind.INTEGER)) reject(t, "Unsupported unary operand");
            return make(k, "unary", op, List.of(operand), t);
        }
        if (t instanceof Tree.BinaryOperatorExpression b) {
            String op = switch (t) {
                case Tree.SumOp x -> "+"; case Tree.DifferenceOp x -> "-"; case Tree.ProductOp x -> "*";
                case Tree.QuotientOp x -> "/"; case Tree.RemainderOp x -> "%";
                case Tree.SmallerOp x -> "<"; case Tree.LargerOp x -> ">"; case Tree.SmallAsOp x -> "<=";
                case Tree.LargeAsOp x -> ">="; case Tree.EqualOp x -> "=="; case Tree.NotEqualOp x -> "!=";
                case Tree.AndOp x -> "&&"; case Tree.OrOp x -> "||"; default -> null;
            };
            if (op == null) reject(t, "Unsupported binary operator");
            var left = expr(b.getLeftTerm()); var right = expr(b.getRightTerm());
            nonNull(left, b.getLeftTerm()); nonNull(right, b.getRightTerm());
            if (left.type() != right.type()) reject(t, "Binary operands must have the same scalar type");
            boolean valid = switch (op) {
                case "==", "!=" -> true;
                case "&&", "||" -> left.type() == Kind.BOOLEAN;
                case "+" -> left.type() == Kind.INTEGER || left.type() == Kind.STRING;
                default -> left.type() == Kind.INTEGER;
            };
            if (!valid) reject(t, "Unsupported scalar operator operands");
            return make(k, "binary", op, List.of(left, right), t);
        }
        reject(t, "Unsupported JVM scalar expression: " + t.getNodeType());
        throw new AssertionError();
    }
    private static Kind carrier(JavaParameterKind p) {
        return switch (p) { case LONG -> Kind.INTEGER; case BOOLEAN -> Kind.BOOLEAN; case STRING -> Kind.NULLABLE_STRING; };
    }
    private static Kind carrier(JavaResultKind r) {
        return switch (r) { case LONG -> Kind.INTEGER; case BOOLEAN -> Kind.BOOLEAN; case VOID -> Kind.VOID;
            case STRING -> Kind.NULLABLE_STRING; };
    }
    private Expr call(Tree.InvocationExpression c, boolean statement) {
        if (c.getPrimary() instanceof Tree.QualifiedMemberExpression member) {
            var target = javaBindings.staticTarget(member.getDeclaration()).orElse(null);
            if (target == null || !member.getStaticMethodReference()
                    || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                    || !javaBindings.isOwner(qualifier.getDeclaration())
                    || member.getDeclaration().getContainer() != qualifier.getDeclaration()
                    || !(member.getMemberOperator() instanceof Tree.MemberOp)
                    || member.getTypeArguments() instanceof Tree.TypeArgumentList
                    || c.getNamedArgumentList() != null || c.getPositionalArgumentList() == null)
                reject(c, "Only admitted resolved Java static calls are supported");
            var args = new ArrayList<Expr>();
            for (var argument : c.getPositionalArgumentList().getPositionalArguments()) {
                if (!(argument instanceof Tree.ListedArgument)) reject(argument, "Java calls require listed arguments");
                args.add(expr(((Tree.ListedArgument)argument).getExpression()));
            }
            if (target.parameters().size() != args.size()) throw new IllegalStateException("Invalid resolved Java arity");
            for (int i = 0; i < args.size(); i++) consume(args.get(i), carrier(target.parameters().get(i)), c);
            Kind result = carrier(target.result());
            if (result == Kind.VOID && !statement) reject(c, "Void Java call cannot be used as a value");
            var function = (org.eclipse.ceylon.model.typechecker.model.Function)member.getDeclaration();
            if (function.isDeclaredVoid() != (result == Kind.VOID)) throw new IllegalStateException("Invalid Java void model");
            if (result != Kind.VOID && scalar(c.getTypeModel(), c) != (result == Kind.NULLABLE_STRING ? Kind.STRING : result))
                throw new IllegalStateException("Invalid resolved Java result type");
            return new Expr(result, "externalStaticCall", null, args, loc(c), target);
        }
        if (!(c.getPrimary() instanceof Tree.BaseMemberExpression)) reject(c, "Only direct top-level calls are supported");
        var member = (Tree.BaseMemberExpression)c.getPrimary();
        if (member.getTypeArguments() instanceof Tree.TypeArgumentList) reject(c, "Explicit type arguments are unsupported");
        var d = required(member.getDeclaration());
        boolean print = language(d, "print");
        if (!print && !functions.contains(d)) reject(c, "Call target is outside the supplied scalar functions");
        if (c.getNamedArgumentList() != null || c.getPositionalArgumentList() == null)
            reject(c, "Only positional required arguments are supported");
        var args = new ArrayList<Expr>();
        for (var a : c.getPositionalArgumentList().getPositionalArguments()) {
            if (!(a instanceof Tree.ListedArgument)) reject(a, "Only listed scalar arguments are supported");
            args.add(expr(((Tree.ListedArgument)a).getExpression()));
        }
        if (print) {
            if (!statement || args.size() != 1) reject(c, "print requires one scalar argument and statement position");
            nonNull(args.getFirst(), c);
            return make(Kind.VOID, "print", "", args, c);
        }
        var function = (org.eclipse.ceylon.model.typechecker.model.Function)d;
        var formals = function.getFirstParameterList().getParameters();
        if (args.size() != formals.size()) throw new IllegalStateException("Invalid source arity after checking");
        for (int i = 0; i < args.size(); i++) consume(args.get(i), scalar(formals.get(i).getType(), c), c);
        Kind result = function.isDeclaredVoid() ? Kind.VOID : scalar(c.getTypeModel(), c);
        if (!statement && result == Kind.VOID) reject(c, "Void call is only supported as a statement");
        return make(result, "call", bind(d), args, c);
    }
}
