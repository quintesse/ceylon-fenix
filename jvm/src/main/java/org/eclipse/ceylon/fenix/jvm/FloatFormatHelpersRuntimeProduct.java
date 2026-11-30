package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedFormatHelpers;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Lowers the checked formatter and helpers while retaining their linked runtime operations. */
final class FloatFormatHelpersRuntimeProduct {
    static final String OWNER = "ceylon.language.formatFloat_";
    static final String BINDINGS = "float-format-helpers-bindings.tsv";
    static final String RECORD = """
            source\towner\tmember\tdescriptor
            formatFloat.ceylon\tceylon.language.formatFloat_\texponent\t(D)J
            formatFloat.ceylon\tceylon.language.formatFloat_\tscaleByPowerOfTen\t(DJ)D
            formatFloat.ceylon\tceylon.language.formatFloat_\tdoScale\t(DJ)D
            formatFloat.ceylon\tceylon.language.formatFloat_\thalfEven\t(D)D
            formatFloat.ceylon\tceylon.language.formatFloat_\ttwoFiftyTwo\tD
            formatFloat.ceylon\tjava.lang.Math\tlog10\t(D)D
            smallest.ceylon\tceylon.language.formatFloat_\tsmallestInteger\t(JJ)J
            largest.ceylon\tceylon.language.formatFloat_\tlargestInteger\t(JJ)J
            String.java\tceylon.language.String\trepeat\t(Ljava/lang/String;J)Ljava/lang/String;
            String.java\tceylon.language.String\tgetReversed\t(Ljava/lang/String;)Ljava/lang/String;
            Span.ceylon\torg.eclipse.ceylon.fenix.runtime.UpstreamSpans\tcharacters\t(II)Lceylon/language/Iterable;
            Span.ceylon\tceylon.language.span_\tspan\t(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Enumerable;Lceylon/language/Enumerable;)Lceylon/language/Range;
            """;

    static final String FORMAT_BINDINGS = "float-format-bindings.tsv";
    static final String FORMAT_DESCRIPTOR = "(DJJILceylon/language/Character;)Ljava/lang/String;";
    private static final List<String> FORMAT_PARAMETERS = List.of(
            "float", "minDecimalPlaces", "maxDecimalPlaces", "decimalSeparator", "thousandsSeparator");

    private final VerifiedFormatHelpers checked;
    private final Unit unit;
    private final Map<Declaration, String> functions = new IdentityHashMap<>();
    private final Declaration constant;
    private final String log10Name;
    private final String originalSource;

    private FloatFormatHelpersRuntimeProduct(VerifiedFormatHelpers checked, Declaration constant, String originalSource) {
        this.checked = checked;
        this.unit = checked.checkedUnit().getUnit();
        this.constant = constant;
        this.originalSource = originalSource;
        this.log10Name = checked.log10().getName();
    }

    static String emit(VerifiedFormatHelpers checked, List<VerifiedLanguageFunction> extrema, Map<String, String> generated,
            VerifiedNativeNumbers numbers, String originalSource) {
        var root = checked.checkedUnit();
        var exponent = find(root, "exponent", Tree.MethodDeclaration.class);
        var scale = find(root, "scaleByPowerOfTen", Tree.MethodDefinition.class);
        var round = find(root, "halfEven", Tree.MethodDefinition.class);
        var twoFiftyTwo = find(root, "twoFiftyTwo", Tree.AttributeDeclaration.class);
        var scaleLocal = scale.getBlock().getStatements().stream().filter(Tree.MethodDefinition.class::isInstance)
                .map(Tree.MethodDefinition.class::cast).findFirst().orElseThrow();
        var generator = new FloatFormatHelpersRuntimeProduct(checked, twoFiftyTwo.getDeclarationModel(), originalSource);
        generator.verify(exponent, root.getUnit().getIntegerType(), List.of(root.getUnit().getFloatType()), true);
        generator.verify(scale, root.getUnit().getFloatType(), List.of(root.getUnit().getFloatType(), root.getUnit().getIntegerType()), true);
        generator.verify(round, root.getUnit().getFloatType(), List.of(root.getUnit().getFloatType()), true);
        generator.verify(scaleLocal, root.getUnit().getFloatType(), List.of(root.getUnit().getFloatType(), root.getUnit().getIntegerType()), false);
        require(scaleLocal.getDeclarationModel().getName().equals("doScale")
                && scale.getDeclarationModel().getFirstParameterList().getParameters().getLast().getModel().isVariable()
                && !twoFiftyTwo.getDeclarationModel().isShared() && !twoFiftyTwo.getDeclarationModel().isVariable()
                && twoFiftyTwo.getDeclarationModel().getType().isExactly(root.getUnit().getFloatType()), "original locals and mutable power");
        generator.functions.put(scaleLocal.getDeclarationModel(), "doScale");
        var integerOrders = extrema.stream().filter(order -> List.of("smallest", "largest").contains(order.declaration().getName())).toList();
        require(integerOrders.size() == 2, "selected checked generic extrema");
        for (var order : integerOrders) generator.functions.put(order.declaration(), order.declaration().getName() + "Integer");

        var source = new StringBuilder("""
                package ceylon.language;

                %sfinal class formatFloat_ {
                    private formatFloat_() {}
                """.formatted(numbers == null ? "" : "public "));
        String floating = "";
        if (numbers != null) {
            for (var method : List.of(exponent, scale, round))
                generator.functions.put(method.getDeclarationModel(), method.getDeclarationModel().getName());
            var format = find(root, "formatFloat", Tree.MethodDefinition.class);
            var wrapper = generator.wrapper(numbers, format);
            source.append(generator.method(format, "formatFloat", false, false));
            generator.appendDefaults(source, format, null);
            var members = new StringBuilder();
            generator.appendDefaults(members, wrapper, "formatFloat_");
            members.append("""
                    public static java.lang.String format(double value, long min, long max, int decimal, Character thousands) {
                        return formatFloat_.formatFloat(value, min, max, decimal, thousands);
                    }
                    """);
            floating = members.toString();
        }
        source.append("    static final double twoFiftyTwo = ")
                .append(generator.new Body().expression(twoFiftyTwo.getSpecifierOrInitializerExpression().getExpression())).append(";\n");
        for (var method : List.of(exponent, scale, round))
            source.append(generator.method(method, method.getDeclarationModel().getName(), false, false));
        source.append(generator.method(scaleLocal, "doScale", true, false));
        for (var order : integerOrders)
            source.append(generator.method(order.method(), generator.functions.get(order.declaration()), true, true));
        var leaf = checked.leaf().key();
        source.append("    static double log10(double input) {\n        return ")
                .append(leaf.owner()).append('.').append(leaf.name()).append("(input);\n    }\n}\n");
        generated.put(OWNER.replace('.', '/') + ".java", source.toString());
        return floating;
    }

    private Tree.MethodDeclaration wrapper(VerifiedNativeNumbers numbers, Tree.MethodDefinition core) {
        var format = core.getDeclarationModel();
        var method = (Function) numbers.floating().getDirectMember("format", null, false);
        var owner = (Tree.ClassDefinition) numbers.unit().compilationUnit().getDeclarations().getFirst();
        var wrapper = owner.getClassBody().getStatements().stream().filter(Tree.MethodDeclaration.class::isInstance)
                .map(Tree.MethodDeclaration.class::cast).filter(site -> site.getDeclarationModel() == method).findFirst().orElseThrow();
        verifyPublic(core, false);
        verifyPublic(wrapper, true);
        var invocation = (Tree.InvocationExpression) term(wrapper.getSpecifierExpression().getExpression());
        require(invocation.getPrimary() instanceof Tree.QualifiedMemberExpression target
                && target.getPrimary() instanceof Tree.Package && target.getDeclaration() == format
                && invocation.getNamedArgumentList() == null, "checked package.formatFloat forwarder");
        var args = invocation.getPositionalArgumentList().getPositionalArguments();
        require(args.size() == FORMAT_PARAMETERS.size(), "forward every format argument");
        var wrapperFormals = method.getFirstParameterList().getParameters();
        var coreFormals = format.getFirstParameterList().getParameters();
        for (int i = 0; i < args.size(); i++) {
            var arg = (Tree.ListedArgument) args.get(i);
            require(arg.getParameter() == coreFormals.get(i) && wrapperFormals.get(i) != coreFormals.get(i)
                    && term(arg.getExpression()) instanceof Tree.BaseMemberExpression read
                    && read.getDeclaration() == wrapperFormals.get(i).getModel(), "distinct checked wrapper formals");
        }
        return wrapper;
    }

    private void verifyPublic(Tree.AnyMethod syntax, boolean wrapper) {
        var model = syntax.getDeclarationModel();
        var arguments = model.getFirstParameterList().getParameters();
        var types = List.of(unit.getFloatType(), unit.getIntegerType(), unit.getIntegerType(),
                unit.getCharacterType(), unit.getOptionalType(unit.getCharacterType()));
        require(model.isShared() && !model.isNative() && model.isStatic() == wrapper && model.isToplevel() != wrapper
                && model.getType().isExactly(unit.getStringType()) && model.getTypeParameters().isEmpty()
                && model.getParameterLists().size() == 1 && arguments.size() == types.size(), "public formatter signature");
        for (int i = 0; i < arguments.size(); i++) {
            var formal = arguments.get(i);
            require(formal.getName().equals(FORMAT_PARAMETERS.get(i)) && formal.getType().isExactly(types.get(i))
                    && formal.isDefaulted() == (i > 0) && !formal.isSequenced()
                    && formal.getModel().isVariable() == (!wrapper && (i == 1 || i == 2)), "checked precision and separator parameters");
        }
    }

    private void appendDefaults(StringBuilder out, Tree.AnyMethod syntax, String forwardingOwner) {
        var name = syntax.getDeclarationModel().getName();
        var parameters = syntax.getParameterLists().getFirst().getParameters();
        var body = new Body();
        var names = new ArrayList<String>();
        var declarations = new ArrayList<String>();
        for (int i = 0; i < parameters.size(); i++) {
            var parameter = (Tree.ValueParameterDeclaration) parameters.get(i);
            var declaration = (Tree.AttributeDeclaration) parameter.getTypedDeclaration();
            var formal = parameter.getParameterModel();
            require(declaration.getDeclarationModel() == formal.getModel(), "checked default declaration");
            var type = body.type(formal.getType(), false);
            if (formal.isDefaulted()) {
                var defaultMethod = name + "$" + formal.getName();
                var params = String.join(", ", declarations);
                var args = String.join(", ", names);
                out.append("    public static final ").append(type).append(' ').append(defaultMethod).append('(').append(params)
                        .append(") { return ").append(body.expression(declaration.getSpecifierOrInitializerExpression().getExpression())).append("; }\n");
                out.append("    public static java.lang.String ").append(name).append('(').append(params).append(") { return ");
                if (forwardingOwner == null)
                    out.append(name).append('(').append(args).append(", ").append(defaultMethod).append('(').append(args).append(")); }\n");
                else out.append(forwardingOwner).append(".formatFloat(").append(args).append("); }\n");
            }
            var binding = body.bind(formal.getModel());
            names.add(binding);
            declarations.add(type + " " + binding);
        }
    }

    private void verify(Tree.AnyMethod syntax, Type result, List<Type> args, boolean toplevel) {
        var method = syntax.getDeclarationModel();
        var parameters = method.getFirstParameterList().getParameters();
        require(!method.isShared() && method.isToplevel() == toplevel && method.getTypeParameters().isEmpty()
                && method.getParameterLists().size() == 1 && method.getType().isExactly(result)
                && parameters.size() == args.size(), "private helper signature " + method.getName());
        for (int i = 0; i < args.size(); i++)
            require(parameters.get(i).getType().isExactly(args.get(i)) && !parameters.get(i).isDefaulted()
                    && !parameters.get(i).isSequenced(), "checked helper parameter");
    }

    private String method(Tree.AnyMethod syntax, String name, boolean privateMethod, boolean specialized) {
        var model = syntax.getDeclarationModel();
        var body = new Body();
        var parameters = model.getFirstParameterList().getParameters().stream()
                .map(parameter -> body.type(parameter.getType(), specialized) + " " + body.bind(parameter.getModel())).toList();
        return "\n    " + (privateMethod ? "private " : model.isShared() && !specialized ? "public " : "") + "static " + body.type(model.getType(), specialized)
                + " " + name + "(" + String.join(", ", parameters) + ") {\n"
                + (syntax instanceof Tree.MethodDefinition block ? body.block(block.getBlock(), "        ")
                        : body.value(((Tree.MethodDeclaration) syntax).getSpecifierExpression().getExpression(), "        ", "return "))
                + "    }\n";
    }

    private final class Body {
        private final Map<Declaration, String> locals = new IdentityHashMap<>();


        String bind(Declaration declaration) {
            var name = "$v" + locals.size();
            require(locals.put(declaration, name) == null, "one checked local declaration");
            return name;
        }

        String read(Declaration declaration) {
            if (declaration == constant) return "twoFiftyTwo";
            var name = locals.get(declaration);
            require(name != null, "capture-free checked local " + declaration.getName());
            return name;
        }

        String block(Tree.Block block, String indent) {
            var out = new StringBuilder();
            for (var statement : block.getStatements()) out.append(statement(statement, indent));
            return out.toString();
        }

        String statement(Tree.Statement statement, String at) {
            return switch (statement) {
                case Tree.Return returned -> value(returned.getExpression(), at, "return ");
                case Tree.AttributeDeclaration declared -> {
                    var model = declared.getDeclarationModel();
                    yield value(declared.getSpecifierOrInitializerExpression().getExpression(), at,
                            (model.isVariable() ? "" : "final ") + type(model.getType(), false) + " " + bind(model) + " = ");
                }
                case Tree.SpecifierStatement write -> value(write.getSpecifierExpression().getExpression(), at,
                        expression(write.getBaseMemberExpression()) + " = ");
                case Tree.ExpressionStatement effect -> {
                    var body = term(effect.getExpression());
                    var operation = switch (body) {
                        case Tree.SubtractAssignOp subtract -> expression(subtract.getLeftTerm()) + " -= " + expression(subtract.getRightTerm());
                        case Tree.DivideAssignOp divide -> expression(divide.getLeftTerm()) + " /= " + expression(divide.getRightTerm());
                        default -> expression(body);
                    };
                    yield at + operation + ";\n";
                }
                case Tree.IfStatement branch -> branch(branch, at);
                case Tree.Assertion assertion -> assertion(assertion, at);
                case Tree.WhileStatement loop -> {
                    var clause = loop.getWhileClause();
                    yield at + "while (" + condition(clause.getConditionList()) + ") {\n"
                            + block(clause.getBlock(), at + "    ") + at + "}\n";
                }
                case Tree.MethodDefinition local -> {
                    require("doScale".equals(functions.get(local.getDeclarationModel())), "selected capture-free local method");
                    yield "";
                }
                default -> throw unexpected(statement.getNodeType());
            };
        }

        private String branch(Tree.IfStatement branch, String at) {
            var clause = branch.getIfClause();
            var control = clause.getConditionList().getConditions().getFirst();
            var inside = "";
            String test;
            if (control instanceof Tree.ExistsCondition exists) {
                var variable = (Tree.Variable) exists.getVariable();
                var input = variable.getSpecifierExpression().getExpression();
                require(!exists.getNot() && LinkedFloatFormat.optionalCharacter(input.getTypeModel(), unit)
                        && variable.getDeclarationModel().getType().isExactly(unit.getCharacterType()), "checked optional separator narrowing");
                // The checked narrowing here is a read of the immutable thousandsSeparator parameter.
                require(term(input) instanceof Tree.BaseMemberExpression read && read.getDeclaration() instanceof Value value
                        && !value.isVariable(),
                        "immutable optional separator");
                var read = expression(input);
                test = read + " != null";
                inside = at + "    final int " + bind(variable.getDeclarationModel()) + " = " + read + ".intValue();\n";
            } else test = condition(clause.getConditionList());
            var result = at + "if (" + test + ") {\n" + inside + block(clause.getBlock(), at + "    ") + at + "}\n";
            var alternate = branch.getElseClause();
            return alternate == null ? result : result + at + "else {\n"
                    + block(alternate.getBlock(), at + "    ") + at + "}\n";
        }

        private String assertion(Tree.Assertion assertion, String at) {
            var conditions = assertion.getConditionList();
            var condition = (Tree.BooleanCondition) conditions.getConditions().getFirst();
            var literal = assertion.getAnnotationList().getAnonymousAnnotation().getStringLiteral();
            require(originalSource != null, "pinned assertion text source");
            var original = originalSource.substring(condition.getStartIndex(), condition.getEndIndex())
                    .replace("\r\n", "\n").replace('\r', '\n');
            var message = JavaEmitter.quote("Assertion failed: " + literal.getText())
                    + " + System.lineSeparator() + " + JavaEmitter.quote("\tviolated " + original);
            var test = expression(condition.getExpression());
            if (term(condition.getExpression()) instanceof Tree.NotEqualOp comparison) {
                require(comparison.getLeftTerm().getTypeModel().isExactly(unit.getCharacterType())
                        && comparison.getRightTerm().getTypeModel().isExactly(unit.getCharacterType()), "checked duplicate separator diagnostic");
                message += " + System.lineSeparator() + " + JavaEmitter.quote("\t\tleft-hand expression is ")
                        + " + Character.toString(" + expression(comparison.getLeftTerm()) + ") + System.lineSeparator() + "
                        + JavaEmitter.quote("\t\tright-hand expression is ")
                        + " + Character.toString(" + expression(comparison.getRightTerm()) + ")";
            }
            require(conditions.getConditions().size() == 1, "one original separator condition");
            return at + "if (!(" + test + ")) throw new AssertionError(" + message + ");\n";
        }

        String value(Tree.Term expression, String at, String destination) {
            if (!(term(expression) instanceof Tree.LetExpression let))
                return at + destination + expression(expression) + ";\n";
            var clause = let.getLetClause();
            require(clause.getVariables().size() == 1, "one original let binding");
            var variable = (Tree.Variable) clause.getVariables().getFirst();
            require(!variable.getDeclarationModel().isVariable(), "immutable let binding");
            var input = expression(variable.getSpecifierExpression().getExpression());
            var binding = bind(variable.getDeclarationModel());
            return at + "final " + type(variable.getDeclarationModel().getType(), false) + " " + binding + " = " + input + ";\n"
                    + at + destination + expression(clause.getExpression()) + ";\n";
        }

        String condition(Tree.ConditionList list) {
            require(list.getConditions().size() == 1, "checked Boolean guard");
            return expression(((Tree.BooleanCondition) list.getConditions().getFirst()).getExpression());
        }

        String expression(Tree.Term node) {
            return switch (term(node)) {
                case Tree.BaseMemberExpression member -> {
                    var target = member.getDeclaration();
                    if (target == unit.getTrueValueDeclaration()) yield "true";
                    if (target == unit.getFalseValueDeclaration()) yield "false";
                    if (target == unit.getNullValueDeclaration()) yield "null";
                    yield read(target);
                }
                case Tree.StringLiteral text -> JavaEmitter.quote(text.getText());
                case Tree.CharLiteral point -> java.lang.Integer.toString(point.getText().codePointAt(1));
                case Tree.StringTemplate template -> template(template);
                case Tree.DefaultOp fallback -> {
                    var safe = (Tree.QualifiedMemberExpression) term(fallback.getLeftTerm());
                    require(safe.getMemberOperator() instanceof Tree.SafeMemberOp
                            && selects(safe, unit.getCharacterDeclaration(), "string")
                            && LinkedFloatFormat.optionalCharacter(safe.getPrimary().getTypeModel(), unit)
                            && term(safe.getPrimary()) instanceof Tree.BaseMemberExpression read
                            && read.getDeclaration() instanceof Value value && !value.isVariable(),
                            "checked safe Character string followed by default");
                    var receiver = expression(safe.getPrimary());
                    yield "(" + receiver + " == null ? " + expression(fallback.getRightTerm()) + " : " + receiver + ".toString())";
                }
                case Tree.RangeOp range -> {
                    require(LinkedRuntimeIteration.characterRange(range.getTypeModel(), unit), "checked formatter Character range");
                    yield UpstreamSpans.OWNER + ".characters(" + expression(range.getLeftTerm()) + ", " + expression(range.getRightTerm()) + ")";
                }
                case Tree.PostfixIncrementOp increment -> "(" + expression(increment.getTerm()) + "++)";
                case Tree.PostfixDecrementOp decrement -> expression(decrement.getTerm()) + "--";
                case Tree.NotOp not -> "(!" + expression(not.getTerm()) + ")";
                case Tree.NaturalLiteral n -> Long.parseLong(n.getText()) + "L";
                case Tree.FloatLiteral n -> Double.toString(Double.parseDouble(n.getText()));
                case Tree.QualifiedMemberExpression member -> property(member);
                case Tree.InvocationExpression invocation -> call(invocation);
                case Tree.IfExpression branch -> {
                    var test = branch.getIfClause();
                    yield "(" + condition(test.getConditionList()) + " ? " + expression(test.getExpression())
                            + " : " + expression(branch.getElseClause().getExpression()) + ")";
                }
                case Tree.NegativeOp negative -> "(-" + expression(negative.getTerm()) + ")";
                case Tree.PowerOp power -> {
                    require(power.getTypeModel().isExactly(unit.getIntegerType()), "checked Integer power");
                    yield "Integer.power(" + expression(power.getLeftTerm()) + ", " + expression(power.getRightTerm()) + ")";
                }
                case Tree.BinaryOperatorExpression binary -> binary(binary);
                default -> throw unexpected(node.getNodeType());
            };
        }

        private String template(Tree.StringTemplate template) {
            var literals = template.getStringLiterals();
            var parts = new StringBuilder("(").append(JavaEmitter.quote(literals.getFirst().getText()));
            for (int i = 0; i < template.getExpressions().size(); i++) {
                var part = template.getExpressions().get(i);
                var type = part.getTypeModel();
                require(type.isExactly(unit.getCharacterType()) || type.isExactly(unit.getStringType()), "checked text interpolation");
                parts.append(" + ").append(type.isExactly(unit.getCharacterType())
                        ? "Character.toString(" + expression(part) + ")" : expression(part));
                parts.append(" + ").append(JavaEmitter.quote(literals.get(i + 1).getText()));
            }
            return parts.append(')').toString();
        }

        private boolean selects(Tree.QualifiedMemberExpression site, org.eclipse.ceylon.model.typechecker.model.Class owner, String name) {
            return site.getDeclaration() == owner.getMember(name, null, false);
        }

        private String property(Tree.QualifiedMemberExpression member) {
            var receiver = member.getPrimary();
            var target = member.getDeclaration();
            boolean floating = receiver.getTypeModel().isExactly(unit.getFloatType());
            var owner = floating ? unit.getFloatDeclaration() : unit.getIntegerDeclaration();
            var name = target.getName();
            var type = receiver.getTypeModel();
            if (type.isExactly(unit.getCharacterType()) && selects(member, unit.getCharacterDeclaration(), "digit"))
                return "Character.getDigit(" + expression(receiver) + ")";
            if (type.isExactly(unit.getStringType()) && selects(member, unit.getStringDeclaration(), "reversed"))
                return "String.getReversed(" + expression(receiver) + ")";
            if (LinkedStringBuilder.slot(member) == LinkedStringBuilder.Slot.STRING)
                return expression(receiver) + ".getString()";
            if (floating && selects(member, unit.getFloatDeclaration(), "string"))
                return "Float.toString(" + expression(receiver) + ")";
            require(target == owner.getMember(name, null, false)
                    && (floating ? List.of("magnitude", "fractionalPart", "wholePart", "integer", "sign", "infinite", "undefined").contains(name)
                        : receiver.getTypeModel().isExactly(unit.getIntegerType()) && List.of("magnitude", "float", "nearestFloat").contains(name)),
                    "selected numeric property " + name);
            var operand = expression(receiver);
            var getter = SourceLibrarySymbols.getter(name);
            if (List.of("infinite", "undefined").contains(name)) return "Float.instance(" + operand + ")." + getter + "()";
            return owner.getName() + "." + getter + "(" + operand + ")";
        }

        private String call(Tree.InvocationExpression invocation) {
            var primary = (Tree.StaticMemberOrTypeExpression) invocation.getPrimary();
            var target = primary.getDeclaration();
            if (invocation.getNamedArgumentList() != null) {
                require("smallestInteger".equals(functions.get(target)) && integerArguments(primary),
                        "checked named Integer extrema call");
                var arguments = CheckedArguments.written(invocation, (Function) target);
                var formals = ((Function) target).getFirstParameterList().getParameters();
                require(arguments != null && List.copyOf(arguments.keySet()).equals(formals), "original named operand order");
                return "smallestInteger(" + String.join(", ", arguments.values().stream().map(this::expression).toList()) + ")";
            }
            require(invocation.getPositionalArgumentList() != null, "ordered helper arguments");
            var args = invocation.getPositionalArgumentList().getPositionalArguments().stream().map(Tree.ListedArgument.class::cast)
                    .map(arg -> expression(arg.getExpression())).toList();
            if (LinkedStringBuilder.exact(invocation.getTypeModel(), unit) && primary instanceof Tree.BaseTypeExpression) {
                require(LinkedStringBuilder.constructor(invocation) && args.isEmpty(), "checked StringBuilder constructor");
                return "new StringBuilder()";
            }
            if (target == checked.log10() || target.isNative() && ModelUtil.getNativeHeader(target) == checked.log10())
                return log10Name + "(" + String.join(", ", args) + ")";
            if (primary instanceof Tree.QualifiedMemberExpression member) {
                var receiver = member.getPrimary();
                var type = receiver.getTypeModel();
                if (type.isExactly(unit.getStringType()) && selects(member, unit.getStringDeclaration(), "repeat"))
                    return "String.repeat(" + expression(receiver) + ", " + args.getFirst() + ")";
                if (type.isExactly(unit.getCharacterType()) && selects(member, unit.getCharacterDeclaration(), "neighbour"))
                    return "Character.neighbour(" + expression(receiver) + ", " + args.getFirst() + ")";
                if (type.isExactly(unit.getIntegerType()) && selects(member, unit.getIntegerDeclaration(), "divides"))
                    return "Integer.divides(" + expression(receiver) + ", " + args.getFirst() + ")";
                if (LinkedStringBuilder.exact(type, unit)) {
                    var slot = LinkedStringBuilder.slot(member);
                    require(slot == LinkedStringBuilder.Slot.APPEND || slot == LinkedStringBuilder.Slot.APPEND_CHARACTER
                            || slot == LinkedStringBuilder.Slot.ANY, "checked formatter StringBuilder call");
                    return expression(receiver) + "." + target.getName() + "(" + args.getFirst() + ")";
                }
                require(target == unit.getFloatDeclaration().getMember("powerOfInteger", null, false)
                        && member.getPrimary().getTypeModel().isExactly(unit.getFloatType()) && args.size() == 1, "checked Float power");
                return "Float.powerOfInteger(" + expression(member.getPrimary()) + ", " + args.getFirst() + ")";
            }
            var linked = functions.get(target);
            require(linked != null, "checked helper dispatch");
            if (linked.endsWith("Integer"))
                require(integerArguments(primary), "exact Integer extrema application");
            return linked + "(" + String.join(", ", args) + ")";
        }

        private boolean integerArguments(Tree.StaticMemberOrTypeExpression primary) {
            var types = primary.getTarget().getTypeArgumentList();
            return types.size() == 1 && types.getFirst().isExactly(unit.getIntegerType());
        }

        private String binary(Tree.BinaryOperatorExpression binary) {
            String op = switch (binary) {
                case Tree.OrOp unused -> "||";
                case Tree.AndOp unused -> "&&";
                case Tree.RemainderOp unused -> "%";
                case Tree.EqualOp unused -> "==";
                case Tree.NotEqualOp unused -> "!=";
                case Tree.LargerOp unused -> ">";
                case Tree.SmallerOp unused -> "<";
                case Tree.SmallAsOp unused -> "<=";
                case Tree.LargeAsOp unused -> ">=";
                case Tree.ProductOp unused -> "*";
                case Tree.QuotientOp unused -> "/";
                case Tree.SumOp unused -> "+";
                case Tree.DifferenceOp unused -> "-";
                default -> throw unexpected(binary.getNodeType());
            };
            return "(" + expression(binary.getLeftTerm()) + " " + op + " " + expression(binary.getRightTerm()) + ")";
        }

        String type(Type type, boolean specialized) {
            if (type.isFloat()) return "double";
            if (type.isInteger() || specialized && type.getDeclaration() instanceof TypeParameter) return "long";
            if (type.isExactly(unit.getStringType())) return "java.lang.String";
            if (type.isExactly(unit.getBooleanType())) return "boolean";
            if (type.isExactly(unit.getCharacterType())) return "int";
            if (LinkedFloatFormat.optionalCharacter(type, unit)) return "Character";
            if (LinkedStringBuilder.exact(type, unit)) return "StringBuilder";
            throw unexpected(type.asString());
        }
    }

    private static Tree.Term term(Tree.Term value) {
        while (value instanceof Tree.Expression expression) value = expression.getTerm();
        return value;
    }

    private static <T extends Tree.Declaration> T find(Tree.CompilationUnit root, String name, Class<T> type) {
        return root.getDeclarations().stream().filter(type::isInstance).map(type::cast)
                .filter(site -> site.getDeclarationModel().getName().equals(name)).findFirst().orElseThrow();
    }

    static String formatRecord() {
        var record = new StringBuilder("source\towner\tmember\tdescriptor\n");
        var parameters = List.of("D", "J", "J", "I", "Lceylon/language/Character;");
        for (var owner : List.of(OWNER, LanguageRuntime.FLOAT)) {
            var core = owner.equals(OWNER);
            var prefix = (core ? "formatFloat.ceylon" : "Float.ceylon") + "\t" + owner + "\t";
            var method = core ? "formatFloat" : "format";
            for (int i = 1; i < parameters.size(); i++) {
                var arguments = "(" + String.join("", parameters.subList(0, i)) + ")";
                record.append(prefix).append(method).append('\t').append(arguments).append("Ljava/lang/String;\n");
                record.append(prefix).append(method).append('$').append(FORMAT_PARAMETERS.get(i)).append('\t')
                        .append(arguments).append(parameters.get(i)).append('\n');
            }
            record.append(prefix).append(method).append('\t').append(FORMAT_DESCRIPTOR).append('\n');
        }
        return record.toString();
    }

    static void verifyFormat(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        var parameters = List.of(double.class, long.class, long.class, int.class, loader.loadClass(LanguageRuntime.CHARACTER));
        for (var name : List.of(OWNER, LanguageRuntime.FLOAT)) {
            var owner = loader.loadClass(name);
            var method = name.equals(OWNER) ? "formatFloat" : "format";
            for (int i = 1; i <= parameters.size(); i++) {
                var args = parameters.subList(0, i);
                lookup.findStatic(owner, method, MethodType.methodType(String.class, args));
                if (i < parameters.size()) lookup.findStatic(owner, method + "$" + FORMAT_PARAMETERS.get(i),
                        MethodType.methodType(parameters.get(i), args));
            }
        }
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(OWNER);
        var lookup = MethodHandles.privateLookupIn(owner, MethodHandles.lookup());
        lookup.findStatic(owner, "exponent", MethodType.methodType(long.class, double.class));
        lookup.findStatic(owner, "scaleByPowerOfTen", MethodType.methodType(double.class, double.class, long.class));
        lookup.findStatic(owner, "halfEven", MethodType.methodType(double.class, double.class));
        lookup.findStatic(owner, "log10", MethodType.methodType(double.class, double.class));
        lookup.findStaticGetter(owner, "twoFiftyTwo", double.class);
    }

    private static void require(boolean enabled, String detail) {
        if (!enabled) throw unexpected(detail);
    }

    private static IllegalStateException unexpected(String detail) {
        return new IllegalStateException("Unexpected checked formatter helper: " + detail);
    }
}
