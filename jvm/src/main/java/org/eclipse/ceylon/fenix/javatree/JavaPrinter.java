package org.eclipse.ceylon.fenix.javatree;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;
import java.util.StringJoiner;
import java.util.function.Function;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;

/** Prints syntax trees as stock Java source. LetExpr must be lowered before printing. */
public final class JavaPrinter {
    private String enclosingClass;
    private boolean trackPositions;

    /** One generated Java file, including the lines used by its nested/anonymous classes. */
    public record PrintedSource(String source, Map<Integer, Integer> lines, Map<Integer, String> syntheticMethods) {
        public PrintedSource { lines = Map.copyOf(lines); syntheticMethods = Map.copyOf(syntheticMethods); }
    }

    public PrintedSource print(JCTree tree, Position.LineMap ceylonLines) {
        var printer = new JavaPrinter();
        printer.trackPositions = true;
        String marked = printer.print(tree);
        var source = new StringBuilder();
        var lines = new TreeMap<Integer, Integer>();
        var positions = new ArrayDeque<Integer>();
        positions.push(Position.NOPOS);
        var methods = new ArrayDeque<String>();
        methods.push("");
        var syntheticMethods = new TreeMap<Integer, String>();
        int javaLine = 1;
        boolean occupied = false;
        for (int i = 0; i < marked.length(); i++) {
            char ch = marked.charAt(i);
            if (ch == '\0') {
                int end = marked.indexOf('\0', i + 1);
                String position = marked.substring(i + 1, end);
                // Method scopes identify plumbing by its printed location, even in
                // local/anonymous classes; never infer it from a name prefix.
                if (position.startsWith("m:")) {
                    methods.push(position.substring(2));
                    i = end;
                    continue;
                }
                if (position.equals("/m")) {
                    methods.pop();
                    i = end;
                    continue;
                }
                if (position.isEmpty()) positions.pop();
                else positions.push(Integer.parseInt(position));
                int current = positions.peek();
                // Distinct Ceylon lines must not share a javac line number. Markers
                // occur only between complete Java tokens, where whitespace is legal.
                if (occupied && current >= 0 && !Integer.valueOf(ceylonLines.getLineNumber(current)).equals(lines.get(javaLine))) {
                    source.append('\n');
                    javaLine++;
                    occupied = false;
                }
                i = end;
            } else {
                source.append(ch);
                if (ch == '\n') { javaLine++; occupied = false; }
                else if (!Character.isWhitespace(ch)) {
                    occupied = true;
                    if (positions.peek() >= 0) lines.putIfAbsent(javaLine, ceylonLines.getLineNumber(positions.peek()));
                    if (!methods.peek().isEmpty()) syntheticMethods.put(javaLine, methods.peek());
                }
            }
        }
        return new PrintedSource(source.toString(), lines, syntheticMethods);
    }

    // NUL cannot occur in printed tokens: literal control characters are escaped.
    // Boundaries are resolved after concatenation, so recursive printing needs no
    // mutable output cursor and repeated/shared tree nodes keep each printed site.
    private String positioned(JCTree tree, String text) {
        return trackPositions && tree.pos >= 0 ? "\0" + tree.pos + "\0" + text + "\0\0" : text;
    }

    public String print(JCTree tree) {
        if (tree == null) throw new IllegalArgumentException("Cannot print a null tree");
        String text = switch (tree) {
            case JCExpression e -> expression(e, 0);
            case JCCompilationUnit t -> compilationUnit(t);
            case JCImport t -> "import " + (t.staticImport ? "static " : "") + print(t.qualid) + ";\n";
            case JCClassDecl t -> classDeclaration(t);
            case JCMethodDecl t -> method(t);
            case JCVariableDecl t -> variable(t, false) + ";\n";
            case JCBlock t -> ((t.flags & Flags.STATIC) != 0 ? "static " : "") + block(t);
            case JCSkip t -> ";\n";
            case JCExpressionStatement t -> expressionStatement(t.expr);
            case JCIf t -> "if (" + print(t.cond) + ") " + controlled(t.thenpart)
                    + (t.elsepart == null ? "" : "else " + controlled(t.elsepart));
            case JCWhileLoop t -> "while (" + print(t.cond) + ") " + controlled(t.body);
            case JCDoWhileLoop t -> "do " + controlled(t.body) + "while (" + print(t.cond) + ");\n";
            case JCForLoop t -> "for (" + forInitializers(t.init) + "; " + nullable(t.cond) + "; "
                    + join(t.step, ", ", e -> statementExpression(e.expr)) + ") " + controlled(t.body);
            case JCEnhancedForLoop t -> "for (" + variable(t.var, false) + " : " + print(t.expr) + ") " + controlled(t.body);
            case JCLabeledStatement t -> t.label + ": " + print(t.body);
            case JCBreak t -> "break" + (t.label == null ? "" : " " + t.label) + ";\n";
            case JCContinue t -> "continue" + (t.label == null ? "" : " " + t.label) + ";\n";
            case JCReturn t -> "return" + (t.expr == null ? "" : " " + print(t.expr)) + ";\n";
            case JCThrow t -> "throw " + print(t.expr) + ";\n";
            case JCAssert t -> "assert " + print(t.cond) + (t.detail == null ? "" : " : " + print(t.detail)) + ";\n";
            case JCSwitch t -> "switch (" + print(t.selector) + ") {\n" + join(t.cases, "", this::print) + "}\n";
            case JCCase t -> (t.pat == null ? "default" : "case " + print(t.pat)) + ":\n" + join(t.stats, "", this::print);
            case JCSynchronized t -> "synchronized (" + print(t.lock) + ") " + block(t.body);
            case JCTry t -> tryStatement(t);
            case JCCatch t -> "catch (" + variable(t.param, false) + ") " + block(t.body);
            case JCModifiers t -> modifiers(t, 0);
            case JCTypeParameter t -> join(t.annotations, " ", this::print) + (t.annotations.nonEmpty() ? " " : "")
                    + t.name + (t.bounds.isEmpty() ? "" : " extends " + join(t.bounds, " & ", this::print));
            case TypeBoundKind t -> switch (t.kind) { case EXTENDS -> "extends"; case SUPER -> "super"; case UNBOUND -> ""; };
            default -> throw unsupported(tree, "Unknown Java tree");
        };
        if (trackPositions && tree instanceof JCMethodDecl method)
            text = "\0m:" + ((method.mods.flags & Flags.SYNTHETIC) != 0 ? method.name : "") + "\0" + text + "\0/m\0";
        return tree instanceof JCExpression ? text : positioned(tree, text);
    }

    private JCExpression unparenthesized(JCExpression expression) {
        while (expression instanceof JCParens parens) expression = parens.expr;
        return expression;
    }

    private String expressionStatement(JCExpression expression) {
        expression = unparenthesized(expression);
        // A discarded conditional may contain void calls in either branch.
        if (expression instanceof JCConditional conditional) {
            return "if (" + print(conditional.cond) + ") {\n" + expressionStatement(conditional.truepart)
                    + "} else {\n" + expressionStatement(conditional.falsepart) + "}\n";
        }
        return statementExpression(expression) + ";\n";
    }

    private String statementExpression(JCExpression expression) {
        expression = unparenthesized(expression);
        if (expression instanceof JCAssign || expression instanceof JCAssignOp
                || expression instanceof JCMethodInvocation || expression instanceof JCNewClass
                || expression instanceof JCUnary unary && (unary.opcode == Tag.PREINC
                    || unary.opcode == Tag.PREDEC || unary.opcode == Tag.POSTINC || unary.opcode == Tag.POSTDEC))
            return print(expression);
        // Evaluate once, including exceptions/unboxing, without invoking user code on the discarded value.
        // Type positions cannot be shadowed by a local named java. This static
        // selection has no receiver effects and introduces no local binding.
        return "((java.util.Objects) null).isNull(" + print(expression) + ")";
    }

    private String compilationUnit(JCCompilationUnit t) {
        return (t.packageAnnotations.isEmpty() ? "" : join(t.packageAnnotations, "\n", this::print) + "\n")
                + (t.pid == null ? "" : "package " + print(t.pid) + ";\n") + join(t.defs, "", this::print);
    }

    private String classDeclaration(JCClassDecl t) {
        long flags = t.mods.flags;
        boolean annotation = (flags & Flags.ANNOTATION) != 0;
        boolean itf = (flags & Flags.INTERFACE) != 0;
        if ((flags & Flags.ENUM) != 0) throw unsupported(t, "Enum declarations require enum-constant trees");
        String header = modifiers(t.mods, Flags.INTERFACE | Flags.ANNOTATION | (itf || annotation ? Flags.ABSTRACT : 0))
                + (annotation ? "@interface " : itf ? "interface " : "class ") + t.name
                + typeParameters(t.typarams) + (itf || annotation || t.extending == null ? "" : " extends " + print(t.extending))
                + (t.implementing.isEmpty() ? "" : itf ? " extends " : " implements ");
        if (t.implementing.nonEmpty()) header += join(t.implementing, ", ", this::print);
        String previous = enclosingClass;
        enclosingClass = t.name.toString();
        try { return header + " {\n" + join(t.defs, "", this::print) + "}\n"; }
        finally { enclosingClass = previous; }
    }

    private String method(JCMethodDecl t) {
        boolean constructor = t.name.contentEquals("<init>");
        if (constructor && (enclosingClass == null || enclosingClass.isEmpty()))
            throw unsupported(t, "Constructor has no enclosing named class");
        var parameters = new ArrayList<String>();
        if (t.recvparam != null) parameters.add(variable(t.recvparam, false));
        for (var param : t.params) parameters.add(variable(param, (param.mods.flags & Flags.VARARGS) != 0
                || ((t.mods.flags & Flags.VARARGS) != 0 && param == t.params.last())));
        return modifiers(t.mods, 0) + typeParameters(t.typarams) + (t.typarams.nonEmpty() ? " " : "")
                + (constructor ? enclosingClass : print(t.restype) + " " + t.name)
                + "(" + String.join(", ", parameters) + ")"
                + (t.thrown.isEmpty() ? "" : " throws " + join(t.thrown, ", ", this::print))
                + (t.defaultValue == null ? "" : " default " + print(t.defaultValue))
                + (t.body == null ? ";\n" : " " + block(t.body));
    }

    private String variable(JCVariableDecl t, boolean varargs) {
        String type;
        if (varargs) {
            if (!(t.vartype instanceof JCArrayTypeTree array)) throw unsupported(t, "Varargs parameter must have array type");
            type = print(array.elemtype) + "...";
        } else type = print(t.vartype);
        return positioned(t, modifiers(t.mods, 0) + type + " " + t.name + initializer(t));
    }

    private String initializer(JCVariableDecl t) { return t.init == null ? "" : " = " + print(t.init); }
    private String modifiers(JCModifiers t, long suppress) {
        String annotations = join(t.annotations, " ", this::print);
        String flags = Flags.toString(t.flags & ~suppress);
        return (annotations.isEmpty() ? "" : annotations + " ") + (flags.isEmpty() ? "" : flags + " ");
    }
    private String typeParameters(List<JCTypeParameter> parameters) {
        return parameters.isEmpty() ? "" : "<" + join(parameters, ", ", this::print) + ">";
    }
    private String block(JCBlock t) { return positioned(t, "{\n" + join(t.stats, "", this::print) + "}\n"); }
    // Braces also protect dangling else binding and declarations used as controlled bodies.
    private String controlled(JCStatement t) { return t instanceof JCBlock b ? block(b) : "{\n" + print(t) + "}\n"; }
    private String forInitializers(List<JCStatement> init) {
        if (init.isEmpty()) return "";
        if (!(init.head instanceof JCVariableDecl first))
            return join(init, ", ", t -> {
                if (t instanceof JCExpressionStatement e) return statementExpression(e.expr);
                throw unsupported(t, "Invalid for initializer");
            });
        var parts = new ArrayList<String>(); parts.add(variable(first, false));
        for (var tree : init.tail) {
            if (!(tree instanceof JCVariableDecl v) || !new JavaPrinter().print(v.vartype).equals(new JavaPrinter().print(first.vartype))
                    || !new JavaPrinter().print(v.mods).equals(new JavaPrinter().print(first.mods))) throw unsupported(tree, "Incompatible for declarations");
            parts.add(v.name + initializer(v));
        }
        return String.join(", ", parts);
    }
    private String tryStatement(JCTry t) {
        String resources = join(t.resources, "; ", resource -> resource instanceof JCVariableDecl v ? variable(v, false) : print(resource));
        return "try" + (t.resources.isEmpty() ? " " : " (" + resources + ") ") + block(t.body)
                + join(t.catchers, "", this::print) + (t.finalizer == null ? "" : "finally " + block(t.finalizer));
    }
    private String nullable(JCTree tree) { return tree == null ? "" : print(tree); }
    private <T> String join(Iterable<T> values, String delimiter, Function<T, String> render) {
        var result = new StringJoiner(delimiter);
        for (T value : values) result.add(render.apply(value));
        return result.toString();
    }

    private String expression(JCExpression tree, int minimum) {
        return expression(tree, minimum, false);
    }

    private boolean superReceiver(JCExpression expression) {
        expression = unparenthesized(expression);
        return expression instanceof JCIdent id && id.name.contentEquals("super")
                || expression instanceof JCFieldAccess access && access.name.contentEquals("super");
    }

    private String expression(JCExpression tree, int minimum, boolean receiver) {
        int precedence = precedence(tree);
        String result = switch (tree) {
            case LetExpr t -> throw unsupported(t, "LetExpr must be lowered before JavaPrinter");
            case JCErroneous t -> throw unsupported(t, "Erroneous tree cannot be printed as Java");
            case JCIdent t -> !receiver && t.name.contentEquals("super") ? "this" : t.name.toString();
            case JCFieldAccess t -> t.selected instanceof JCIdent root && root.name.length() == 0
                    ? t.name.toString() : ((t.name.contentEquals("this") || t.name.contentEquals("super"))
                            ? enclosingReceiver(t.selected) : expression(t.selected, 16, true)) + "."
                            + (!receiver && t.name.contentEquals("super") ? "this" : t.name);
            case JCLiteral t -> literal(t);
            case JCPrimitiveTypeTree t -> primitive(t.typetag);
            case JCParens t -> receiver && superReceiver(t.expr) ? expression(t.expr, 0, true)
                    : "(" + expression(t.expr, 0, receiver) + ")";
            case JCBinary t -> stringConcatenation(t)
                    ? "new java.lang.StringBuilder().append(" + print(t.lhs) + ").append(" + print(t.rhs) + ").toString()"
                    : expression(t.lhs, precedence) + " " + operator(t.opcode) + " " + expression(t.rhs, precedence + 1);
            case JCAssign t -> expression(t.lhs, 2) + " = " + expression(t.rhs, 1);
            case JCAssignOp t -> operand(t.lhs, 2) + " " + operator(t.opcode) + " " + operand(t.rhs, 1);
            case JCUnary t -> t.opcode == Tag.POSTINC || t.opcode == Tag.POSTDEC
                    ? expression(t.arg, 15) + operator(t.opcode) : operator(t.opcode) + " " + expression(t.arg, 14);
            case JCConditional t -> expression(t.cond, 3) + " ? " + print(t.truepart) + " : " + expression(t.falsepart, 2);
            case JCTypeCast t -> "(" + print(t.clazz) + ") (" + print(t.expr) + ")";
            case JCInstanceOf t -> expression(t.expr, 9) + " instanceof " + print(t.clazz);
            case JCArrayAccess t -> expression(t.indexed, 16) + "[" + print(t.index) + "]";
            case JCArrayTypeTree t -> print(t.elemtype) + "[]";
            case JCTypeApply t -> print(t.clazz) + "<" + join(t.arguments, ", ", this::print) + ">";
            case JCWildcard t -> "?" + (t.kind.kind == BoundKind.UNBOUND ? "" : " " + print(t.kind) + " " + print(t.inner));
            case JCAnnotation t -> "@" + print(t.annotationType) + "(" + join(t.args, ", ", this::print) + ")";
            case JCMethodInvocation t -> invocation(t);
            case JCNewClass t -> newClass(t);
            case JCNewArray t -> newArray(t);
            default -> throw unsupported(tree, "Unknown Java expression");
        };
        return positioned(tree, precedence < minimum ? "(" + result + ")" : result);
    }
    // A qualified this/super uses a Java type name, with no type arguments
    // anywhere in the enclosing chain (Outer<T>.Inner<U>.this included).
    private String enclosingReceiver(JCExpression type) {
        if (type instanceof JCTypeApply applied) return enclosingReceiver(applied.clazz);
        if (type instanceof JCFieldAccess selected) {
            if (selected.selected instanceof JCIdent root && root.name.length() == 0) return selected.name.toString();
            String prefix = enclosingReceiver(selected.selected);
            return prefix.isEmpty() ? selected.name.toString() : prefix + "." + selected.name;
        }
        return expression(type, 16, true);
    }
    private boolean stringConcatenation(JCBinary expression) {
        if (expression.opcode != Tag.PLUS) return false;
        // Checked String expressions must not become javac constant expressions:
        // even individually legal literals/final locals can fold past 65,535 bytes.
        if (expression.checkedType() != null && new JavaPrinter().print(expression.checkedType()).equals("java.lang.String")) return true;
        String constant = constantString(expression);
        if (constant == null) return false;
        int bytes = 0;
        for (char ch : constant.toCharArray()) bytes += ch == 0 ? 2 : ch < 128 ? 1 : ch < 2048 ? 2 : 3;
        return bytes > 65535;
    }

    private String constantString(JCTree tree) {
        if (tree instanceof JCLiteral literal && literal.value instanceof String text) return text;
        if (tree instanceof JCParens parens) return constantString(parens.expr);
        if (tree instanceof JCBinary binary && binary.opcode == Tag.PLUS) {
            String left = constantString(binary.lhs), right = constantString(binary.rhs);
            return left == null || right == null ? null : left + right;
        }
        return null;
    }

    private String operand(JCTree tree, int minimum) {
        if (tree instanceof JCExpression expr) return expression(expr, minimum);
        throw unsupported(tree, "Expected an expression operand");
    }
    private String invocation(JCMethodInvocation t) {
        String types = t.typeargs.isEmpty() ? "" : "<" + join(t.typeargs, ", ", this::print) + ">";
        String target;
        if (types.isEmpty()) target = expression(t.meth, 16, true);
        else if (t.meth instanceof JCFieldAccess select) target = expression(select.selected, 16, true) + "." + types + select.name;
        else if (t.meth instanceof JCIdent ident && (ident.name.contentEquals("this") || ident.name.contentEquals("super"))) target = types + ident.name;
        else if (t.meth instanceof JCIdent) throw unsupported(t, "Explicit method type arguments require a qualified method name");
        else throw unsupported(t, "Explicit method type arguments require a named method");
        return target + "(" + join(t.args, ", ", this::print) + ")";
    }
    private String newClass(JCNewClass t) {
        String result = (t.encl == null ? "" : expression(t.encl, 16) + ".") + "new "
                + (t.typeargs.isEmpty() ? "" : "<" + join(t.typeargs, ", ", this::print) + "> ")
                + print(t.clazz) + "(" + join(t.args, ", ", this::print) + ")";
        if (t.def != null) {
            String previous = enclosingClass; enclosingClass = null;
            try { result += " {\n" + join(t.def.defs, "", this::print) + "}"; }
            finally { enclosingClass = previous; }
        }
        return result;
    }
    private String newArray(JCNewArray t) {
        String result = "";
        if (t.elemtype != null) {
            JCExpression element = t.elemtype;
            int trailing = 0;
            while (element instanceof JCArrayTypeTree a) { trailing++; element = a.elemtype; }
            result = "new " + print(element) + join(t.dims, "", d -> "[" + print(d) + "]")
                    + "[]".repeat(trailing + (t.elems == null ? 0 : 1));
        } else if (t.elems == null) throw unsupported(t, "Array initializer has no elements");
        if (t.elems != null) result += "{" + join(t.elems, ", ", this::print) + "}";
        return result;
    }
    private int precedence(JCExpression tree) {
        if (tree instanceof JCAssign || tree instanceof JCAssignOp) return 1;
        if (tree instanceof JCConditional) return 2;
        if (tree instanceof JCInstanceOf) return 9;
        if (tree instanceof JCBinary b) return switch (b.opcode) {
            case OR -> 3; case AND -> 4; case BITOR -> 5; case BITXOR -> 6; case BITAND -> 7;
            case EQ, NE -> 8; case LT, GT, LE, GE -> 9; case SL, SR, USR -> 10;
            case PLUS, MINUS -> 11; case MUL, DIV, MOD -> 12;
            default -> throw unsupported(tree, "Invalid binary operator");
        };
        // Parenthesize array creation before indexing: new int[2][0] allocates a different array.
        if (tree instanceof JCNewArray) return 15;
        if (tree instanceof JCTypeCast) return 14;
        if (tree instanceof JCUnary u) return u.opcode == Tag.POSTINC || u.opcode == Tag.POSTDEC ? 15 : 14;
        // Negative numeric literals are unary expressions in Java source.
        if (tree instanceof JCLiteral l && l.value instanceof Number && l.value.toString().startsWith("-")) return 14;
        return 16;
    }
    private String operator(Tag tag) {
        return switch (tag) {
            case POS, PLUS -> "+"; case NEG, MINUS -> "-"; case NOT -> "!"; case COMPL -> "~";
            case PREINC, POSTINC -> "++"; case PREDEC, POSTDEC -> "--";
            case OR -> "||"; case AND -> "&&"; case BITOR -> "|"; case BITXOR -> "^"; case BITAND -> "&";
            case EQ -> "=="; case NE -> "!="; case LT -> "<"; case GT -> ">"; case LE -> "<="; case GE -> ">=";
            case SL -> "<<"; case SR -> ">>"; case USR -> ">>>"; case MUL -> "*"; case DIV -> "/"; case MOD -> "%";
            case PLUS_ASG -> "+="; case MINUS_ASG -> "-="; case MUL_ASG -> "*="; case DIV_ASG -> "/="; case MOD_ASG -> "%=";
            case BITOR_ASG -> "|="; case BITXOR_ASG -> "^="; case BITAND_ASG -> "&="; case SL_ASG -> "<<="; case SR_ASG -> ">>="; case USR_ASG -> ">>>=";
            default -> throw new IllegalArgumentException("Not a Java operator: " + tag);
        };
    }
    private String primitive(TypeTag tag) {
        return switch (tag) {
            case BYTE, CHAR, SHORT, INT, LONG, FLOAT, DOUBLE, BOOLEAN, VOID -> tag.name().toLowerCase(java.util.Locale.ROOT);
            default -> throw new IllegalArgumentException("Not a primitive Java type: " + tag);
        };
    }
    private String literal(JCLiteral t) {
        return switch (t.typetag) {
            case BOT -> "null";
            case BOOLEAN -> Boolean.TRUE.equals(t.value) || t.value instanceof Number n && n.intValue() != 0 ? "true" : "false";
            case CHAR -> "'" + escape(Character.toString(t.value instanceof Character c ? c : (char) ((Number) t.value).intValue()), '\'') + "'";
            case CLASS -> stringLiteral((String) t.value);
            case LONG -> t.value + "L";
            case FLOAT -> floating(((Number) t.value).floatValue(), true);
            case DOUBLE -> floating(((Number) t.value).doubleValue(), false);
            case BYTE, SHORT, INT -> t.value.toString();
            default -> throw unsupported(t, "Unsupported literal type " + t.typetag);
        };
    }
    private String stringLiteral(String text) {
        // Classfile CONSTANT_Utf8 uses modified UTF-8, including two-byte NULs.
        int bytes = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            bytes += ch == 0 ? 2 : ch < 128 ? 1 : ch < 2048 ? 2 : 3;
        }
        if (bytes <= 65535) return "\"" + escape(text, '"') + "\"";
        var result = new StringBuilder("new java.lang.StringBuilder()");
        int start = 0;
        bytes = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int width = ch == 0 ? 2 : ch < 128 ? 1 : ch < 2048 ? 2 : 3;
            if (bytes + width > 60000) {
                result.append(".append(\"").append(escape(text.substring(start, i), '"')).append("\")");
                start = i; bytes = 0;
            }
            bytes += width;
        }
        return result.append(".append(\"").append(escape(text.substring(start), '"')).append("\").toString()").toString();
    }

    private String floating(double value, boolean single) {
        String owner = single ? "java.lang.Float" : "java.lang.Double";
        if (Double.isNaN(value)) return owner + ".NaN";
        if (Double.isInfinite(value)) return owner + (value < 0 ? ".NEGATIVE_INFINITY" : ".POSITIVE_INFINITY");
        return single ? Float.toString((float) value) + "F" : Double.toString(value) + "D";
    }
    private String escape(String text, char quote) {
        var result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '\b' -> result.append("\\b"); case '\t' -> result.append("\\t"); case '\n' -> result.append("\\n");
                case '\f' -> result.append("\\f"); case '\r' -> result.append("\\r"); case '\\' -> result.append("\\\\");
                default -> {
                    if (ch == quote) result.append('\\').append(ch);
                    // Octal avoids Unicode-escape preprocessing turning control characters into source syntax.
                    else if (ch < 32 || ch == 127) result.append(String.format("\\%03o", (int) ch));
                    else if (Character.isSurrogate(ch)) result.append(String.format("\\u%04x", (int) ch));
                    else result.append(ch);
                }
            }
        }
        return result.toString();
    }
    private IllegalArgumentException unsupported(JCTree tree, String message) {
        return new IllegalArgumentException(message + " (" + tree.getClass().getSimpleName() + ", position " + tree.pos + ")");
    }
}
