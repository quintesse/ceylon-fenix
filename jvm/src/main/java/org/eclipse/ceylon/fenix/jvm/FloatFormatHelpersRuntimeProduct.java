package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedFormatHelpers;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Lowers the checked formatter helpers while keeping the original owners of numeric operations. */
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
            Span.ceylon\tceylon.language.CharacterSpan\t<init>\t(II)V
            Span.ceylon\tceylon.language.CharacterSpan\titerator\t()Lceylon/language/Iterator;
            """;

    private final VerifiedFormatHelpers checked;
    private final Unit unit;
    private final Map<Declaration, String> functions = new IdentityHashMap<>();
    private final Declaration constant;
    private final String log10Name;

    private FloatFormatHelpersRuntimeProduct(VerifiedFormatHelpers checked, Declaration constant) {
        this.checked = checked;
        this.unit = checked.checkedUnit().getUnit();
        this.constant = constant;
        this.log10Name = checked.log10().getName();
    }

    static void emit(VerifiedFormatHelpers checked, List<VerifiedLanguageFunction> extrema, Map<String, String> generated) {
        var root = checked.checkedUnit();
        var exponent = find(root, "exponent", Tree.MethodDeclaration.class);
        var scale = find(root, "scaleByPowerOfTen", Tree.MethodDefinition.class);
        var round = find(root, "halfEven", Tree.MethodDefinition.class);
        var twoFiftyTwo = find(root, "twoFiftyTwo", Tree.AttributeDeclaration.class);
        var scaleLocal = scale.getBlock().getStatements().stream().filter(Tree.MethodDefinition.class::isInstance)
                .map(Tree.MethodDefinition.class::cast).findFirst().orElseThrow();
        var generator = new FloatFormatHelpersRuntimeProduct(checked, twoFiftyTwo.getDeclarationModel());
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

                final class formatFloat_ {
                    private formatFloat_() {}
                """);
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
                .map(parameter -> Body.type(parameter.getType(), specialized) + " " + body.bind(parameter.getModel())).toList();
        return "\n    " + (privateMethod ? "private " : "") + "static " + Body.type(model.getType(), specialized)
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
                    var subtract = (Tree.SubtractAssignOp) term(effect.getExpression());
                    yield at + expression(subtract.getLeftTerm()) + " -= " + expression(subtract.getRightTerm()) + ";\n";
                }
                case Tree.IfStatement branch -> {
                    require(branch.getElseClause() == null, "bounded helper statement branch");
                    var clause = branch.getIfClause();
                    yield at + "if (" + condition(clause.getConditionList()) + ") {\n"
                            + block(clause.getBlock(), at + "    ") + at + "}\n";
                }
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
                case Tree.BaseMemberExpression member -> read(member.getDeclaration());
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

        private String property(Tree.QualifiedMemberExpression member) {
            var receiver = member.getPrimary();
            var target = member.getDeclaration();
            boolean floating = receiver.getTypeModel().isExactly(unit.getFloatType());
            var owner = floating ? unit.getFloatDeclaration() : unit.getIntegerDeclaration();
            var name = target.getName();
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
            require(invocation.getNamedArgumentList() == null && invocation.getPositionalArgumentList() != null, "ordered helper arguments");
            var args = invocation.getPositionalArgumentList().getPositionalArguments().stream().map(Tree.ListedArgument.class::cast)
                    .map(arg -> expression(arg.getExpression())).toList();
            if (target == checked.log10() || target.isNative() && ModelUtil.getNativeHeader(target) == checked.log10())
                return log10Name + "(" + String.join(", ", args) + ")";
            if (primary instanceof Tree.QualifiedMemberExpression member) {
                require(target == unit.getFloatDeclaration().getMember("powerOfInteger", null, false)
                        && member.getPrimary().getTypeModel().isExactly(unit.getFloatType()) && args.size() == 1, "checked Float power");
                return "Float.powerOfInteger(" + expression(member.getPrimary()) + ", " + args.getFirst() + ")";
            }
            var linked = functions.get(target);
            require(linked != null, "checked helper dispatch");
            if (linked.endsWith("Integer"))
                require(primary.getTarget().getTypeArgumentList().size() == 1
                        && primary.getTarget().getTypeArgumentList().getFirst().isExactly(unit.getIntegerType()), "exact Integer extrema application");
            return linked + "(" + String.join(", ", args) + ")";
        }

        private String binary(Tree.BinaryOperatorExpression binary) {
            String op = switch (binary) {
                case Tree.OrOp unused -> "||";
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

        static String type(Type type, boolean specialized) {
            if (type.isFloat()) return "double";
            if (type.isInteger() || specialized && type.getDeclaration() instanceof TypeParameter) return "long";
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
