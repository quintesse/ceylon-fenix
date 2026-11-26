package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedFloatParser;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** JVM projection of the pinned, checked Float state machine and its two wrappers. */
final class FloatParseRuntimeProduct {
    static final String OWNER = "ceylon.language.parseFloatInternal_";
    static final String BINDINGS = "float-parse-bindings.tsv";
    static final String RECORD = """
            source\trole\towner\tmember\tdescriptor
            parseFloat.ceylon\tchecked state machine\tceylon.language.parseFloatInternal_\tparseFloatInternal\t(Ljava/lang/String;)Ljava/lang/Object;
            parseFloat.ceylon\tchecked nullable wrapper\tceylon.language.parseFloat_\tparseFloat\t(Ljava/lang/String;)Lceylon/language/Float;
            Float.ceylon\tchecked static entry point\tceylon.language.Float\tparse\t(Ljava/lang/String;)Ljava/lang/Object;
            """;

    record Projection(String floating, String wrapper) {}

    private final VerifiedFloatParser parser;
    private final Unit unit;
    private final Map<Declaration, String> locals = new IdentityHashMap<>();
    private final Map<Declaration, String> states = new IdentityHashMap<>();
    private final List<String> stateOrder = new ArrayList<>();
    private final Map<Declaration, String> constructors = new IdentityHashMap<>();
    private final Type stateType;
    private String initialState;
    private int nextBinding;

    private FloatParseRuntimeProduct(VerifiedFloatParser parser, Tree.ClassDefinition definition) {
        this.parser = parser;
        unit = parser.checkedUnit().getUnit();
        var owner = definition.getDeclarationModel();
        stateType = owner.getType();
        require(owner.isFinal() && !owner.isShared() && owner.getTypeParameters().isEmpty(), "private state owner");
        for (var statement : definition.getClassBody().getStatements()) {
            var state = (Tree.Enumerated) statement;
            var value = state.getDeclarationModel();
            var constructor = state.getEnumerated();
            var name = value.getName();
            require(value.isShared() && value.getContainer() == owner && constructor.getContainer() == owner
                    && constructor.isValueConstructor() && value.getType().getDeclaration() == constructor
                    && state.getBlock().getStatements().isEmpty()
                    && name.equals(constructor.getName()) && states.putIfAbsent(value, name) == null
                    && constructors.put(constructor, name) == null, "empty canonical state constructor");
            stateOrder.add(name);
        }
        require(states.size() == 11 && cases(stateType).size() == 11, "eleven declared states");
    }

    static Projection project(VerifiedFloatParser parser, VerifiedNativeNumbers numbers, Map<String, String> generated) {
        var root = parser.checkedUnit();
        var implementation = find(root, "parseFloatInternal", Tree.MethodDefinition.class);
        var nullable = find(root, "parseFloat", Tree.MethodDeclaration.class);
        var state = find(root, "ParseFloatState", Tree.ClassDefinition.class);
        return new FloatParseRuntimeProduct(parser, state).project(implementation, nullable, numbers, generated);
    }

    private Projection project(Tree.MethodDefinition body, Tree.MethodDeclaration nullable, VerifiedNativeNumbers numbers,
            Map<String, String> generated) {
        var internal = body.getDeclarationModel();
        require(!internal.isShared() && internal.isToplevel()
                && LinkedFloatParseResult.result(internal.getType(), unit), "private parser result");
        locals.put(parameter(internal, unit.getStringType()), "input");
        var declaration = (Tree.AttributeDeclaration) body.getBlock().getStatements().getFirst();
        initialState = state(declaration.getSpecifierOrInitializerExpression().getExpression());
        String source = """
                package ceylon.language;

                final class parseFloatInternal_ {
                    private parseFloatInternal_() {}

                    private enum State { %s }

                    static java.lang.Object parseFloatInternal(java.lang.String input) {
                %s    }
                }
                """.formatted(String.join(", ", stateOrder), block(body.getBlock(), "        "));
        generated.put(OWNER.replace('.', '/') + ".java", source);

        var floating = numbers.floating();
        var model = (Function) floating.getDirectMember("parse", null, false);
        var owner = (Tree.ClassDefinition) numbers.unit().compilationUnit().getDeclarations().getFirst();
        var entry = owner.getClassBody().getStatements().stream().filter(Tree.MethodDeclaration.class::isInstance)
                .map(Tree.MethodDeclaration.class::cast).filter(site -> site.getDeclarationModel() == model)
                .findFirst().orElseThrow();
        require(model.isShared() && model.isStatic() && !model.isNative()
                && LinkedFloatParseResult.result(model.getType(), unit), "checked Float.parse signature");
        var argument = parameter(model, unit.getStringType());
        var delegation = (Tree.InvocationExpression) term(entry.getSpecifierExpression().getExpression());
        require(target(delegation) == internal && reference(argument(delegation)) == argument,
                "Float.parse delegates the original argument");

        verifyWrapper(nullable, internal);
        return new Projection("""
                    public static java.lang.Object parse(java.lang.String input) {
                        return parseFloatInternal_.parseFloatInternal(input);
                    }
                    """, """
                    public static Float parseFloat(java.lang.String input) {
                        if (input == null) return null;
                        java.lang.Object result = parseFloatInternal_.parseFloatInternal(input);
                        return result instanceof Float value ? value : null;
                    }
                    """);
    }

    private void verifyWrapper(Tree.MethodDeclaration nullable, Function internal) {
        var wrapper = nullable.getDeclarationModel();
        require(wrapper.isShared() && wrapper.isToplevel()
                && wrapper.getType().isExactly(unit.getOptionalType(unit.getFloatType())), "nullable wrapper signature");
        var input = parameter(wrapper, unit.getOptionalType(unit.getStringType()));
        var choice = (Tree.IfExpression) term(nullable.getSpecifierExpression().getExpression());
        var conditions = choice.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 2, "two ordered wrapper gates");
        var exists = (Tree.ExistsCondition) conditions.getFirst();
        var available = (Tree.Variable) exists.getVariable();
        var is = (Tree.IsCondition) conditions.getLast();
        var result = (Tree.Variable) is.getVariable();
        var parse = (Tree.InvocationExpression) term(result.getSpecifierExpression().getExpression());
        require(!exists.getNot() && !is.getNot() && reference(available.getSpecifierExpression().getExpression()) == input
                && available.getDeclarationModel().getType().isExactly(unit.getStringType())
                && is.getType().getTypeModel().isExactly(unit.getFloatType())
                && target(parse) == internal && reference(argument(parse)) == available.getDeclarationModel()
                && reference(choice.getIfClause().getExpression()) == result.getDeclarationModel()
                && reference(choice.getElseClause().getExpression()) == unit.getNullValueDeclaration(),
                "original null guard, parse call and Float forwarding");
    }

    private String block(Tree.Block block, String at) {
        var source = new StringBuilder();
        for (var statement : block.getStatements()) source.append(statement(statement, at));
        return source.toString();
    }

    private String statement(Tree.Statement node, String at) {
        return switch (node) {
            case Tree.AttributeDeclaration local -> {
                var declaration = local.getDeclarationModel();
                var type = declaration.getType();
                String carrier;
                if (type.isExactly(unit.getIntegerType())) carrier = "long";
                else if (type.isExactly(unit.getOptionalType(unit.getIntegerType()))) carrier = "java.lang.Long";
                else {
                    require(!cases(type).isEmpty(), "parser state carrier");
                    carrier = "State";
                }
                require(declaration.isVariable(), "mutable parser local");
                yield at + carrier + " " + bind(declaration) + " = "
                        + expression(local.getSpecifierOrInitializerExpression().getExpression()) + ";\n";
            }
            case Tree.ExpressionStatement effect -> at + expression(effect.getExpression()) + ";\n";
            case Tree.SpecifierStatement write -> at + local(reference(write.getBaseMemberExpression())) + " = "
                    + expression(write.getSpecifierExpression().getExpression()) + ";\n";
            case Tree.Return result -> at + "return " + expression(result.getExpression()) + ";\n";
            case Tree.ForStatement loop -> loop(loop, at);
            case Tree.IfStatement branch -> branch(branch, at);
            case Tree.TryCatchStatement attempt -> attempt(attempt, at);
            default -> throw unexpected(node.getNodeType());
        };
    }

    private String loop(Tree.ForStatement loop, String at) {
        var clause = loop.getForClause();
        var iterator = (Tree.ValueIterator) clause.getForIterator();
        var source = iterator.getSpecifierExpression().getExpression();
        var item = iterator.getVariable().getDeclarationModel();
        require(loop.getElseClause() == null && source.getTypeModel().isExactly(unit.getStringType())
                && !item.isVariable() && item.getType().isExactly(unit.getCharacterType()), "checked String traversal");
        String cursor = binding(), pull = binding();
        return at + "var " + cursor + " = String.iterator(" + expression(source) + ");\n"
                + at + "for (java.lang.Object " + pull + "; (" + pull + " = " + cursor + ".next()) != finished_.get_();) {\n"
                + at + "    int " + bind(item) + " = ((Character) " + pull + ").intValue();\n"
                + block(clause.getBlock(), at + "    ") + at + "}\n";
    }

    private String branch(Tree.IfStatement branch, String at) {
        var clause = branch.getIfClause();
        var condition = onlyCondition(clause.getConditionList());
        String prelude = "", leading = "", predicate;
        if (condition instanceof Tree.ExistsCondition exists) {
            var variable = (Tree.Variable) exists.getVariable();
            var optional = variable.getSpecifierExpression().getExpression();
            require(!exists.getNot() && optional.getTypeModel().isExactly(unit.getOptionalType(unit.getIntegerType()))
                    && variable.getDeclarationModel().getType().isExactly(unit.getIntegerType()), "optional exponent");
            var saved = binding();
            prelude = at + "java.lang.Long " + saved + " = " + expression(optional) + ";\n";
            predicate = saved + " != null";
            leading = at + "    long " + bind(variable.getDeclarationModel()) + " = " + saved + ";\n";
        } else {
            predicate = expression(((Tree.BooleanCondition) condition).getExpression());
        }
        return prelude + at + "if (" + predicate + ") {\n" + leading + block(clause.getBlock(), at + "    ")
                + at + "}" + (branch.getElseClause() == null ? "\n"
                        : " else {\n" + block(branch.getElseClause().getBlock(), at + "    ") + at + "}\n");
    }

    private String attempt(Tree.TryCatchStatement attempt, String at) {
        var handlers = attempt.getCatchClauses();
        require(attempt.getFinallyClause() == null && attempt.getTryClause().getResourceList() == null
                && handlers.size() == 1, "one original catch");
        var handler = handlers.getFirst();
        var variable = handler.getCatchVariable().getVariable();
        var caught = variable.getDeclarationModel();
        require(variable.getType() instanceof Tree.ValueModifier
                && caught.getType().getDeclaration() == unit.getExceptionDeclaration(), "checked inferred JVM exception");
        return at + "try {\n" + block(attempt.getTryClause().getBlock(), at + "    ") + at
                + "} catch (java.lang.Exception " + bind(caught) + ") {\n" + block(handler.getBlock(), at + "    ")
                + at + "}\n";
    }

    private String expression(Tree.Term node) {
        return switch (term(node)) {
            case Tree.BaseMemberExpression read -> {
                var declaration = read.getDeclaration();
                yield declaration == unit.getNullValueDeclaration() ? "null"
                        : states.containsKey(declaration) ? "State." + states.get(declaration) : local(declaration);
            }
            case Tree.NaturalLiteral literal -> Long.parseLong(literal.getText()) + "L";
            case Tree.CharLiteral literal -> java.lang.Integer.toString(literal.getText().codePointAt(1));
            case Tree.StringLiteral literal -> JavaEmitter.quote(literal.getText());
            case Tree.PostfixIncrementOp increment -> local(reference(increment.getTerm())) + "++";
            case Tree.NotOp not -> "!(" + expression(not.getTerm()) + ")";
            case Tree.OrOp or -> binary(or, "||");
            case Tree.EqualOp eq -> binary(eq, "==");
            case Tree.SumOp sum -> binary(sum, "+");
            case Tree.DifferenceOp diff -> binary(diff, "-");
            case Tree.WithinOp range -> within(range);
            case Tree.InOp membership -> member(membership);
            case Tree.IfExpression choice -> choice(choice);
            case Tree.SwitchExpression select -> stateSwitch(select);
            case Tree.StringTemplate template -> template(template);
            case Tree.QualifiedMemberExpression property -> property(property);
            case Tree.IndexExpression index -> measure(index);
            case Tree.InvocationExpression call -> call(call);
            default -> throw unexpected(node.getNodeType());
        };
    }

    private String binary(Tree.BinaryOperatorExpression term, String operator) {
        return "(" + expression(term.getLeftTerm()) + " " + operator + " " + expression(term.getRightTerm()) + ")";
    }

    private String within(Tree.WithinOp range) {
        var middle = term(range.getTerm());
        require(range.getLowerBound() instanceof Tree.ClosedBound && range.getUpperBound() instanceof Tree.ClosedBound
                && middle instanceof Tree.BaseMemberExpression read && locals.containsKey(read.getDeclaration())
                && middle.getTypeModel().isExactly(unit.getCharacterType())
                && range.getLowerBound().getTerm() instanceof Tree.CharLiteral
                && range.getUpperBound().getTerm() instanceof Tree.CharLiteral, "pure Character range");
        var value = expression(middle);
        return "(Character.notLargerThan(" + expression(range.getLowerBound().getTerm()) + ", " + value
                + ") && Character.notLargerThan(" + value + ", " + expression(range.getUpperBound().getTerm()) + "))";
    }

    private String member(Tree.InOp membership) {
        var right = term(membership.getRightTerm());
        if (right instanceof Tree.StringLiteral && membership.getLeftTerm().getTypeModel().isExactly(unit.getCharacterType()))
            return "String.contains(" + expression(right) + ", Character.instance(" + expression(membership.getLeftTerm()) + "))";
        var searched = reference(membership.getLeftTerm());
        require(locals.containsKey(searched) && !cases(membership.getLeftTerm().getTypeModel()).isEmpty(), "state membership");
        var items = ((Tree.Tuple) right).getSequencedArgument().getPositionalArguments();
        var accepted = items.stream().map(Tree.ListedArgument.class::cast).map(arg -> state(arg.getExpression())).toList();
        require(accepted.size() == 5 && Set.copyOf(accepted).size() == 5, "five distinct accepting states");
        return "(" + String.join(" || ", accepted.stream().map(state -> local(searched) + " == State." + state).toList()) + ")";
    }

    private String choice(Tree.IfExpression choice) {
        var clause = choice.getIfClause();
        require(!cases(choice.getTypeModel()).isEmpty(), "state choice result");
        var condition = (Tree.BooleanCondition) onlyCondition(clause.getConditionList());
        return "(" + expression(condition.getExpression()) + " ? " + expression(clause.getExpression())
                + " : " + expression(choice.getElseClause().getExpression()) + ")";
    }

    private String stateSwitch(Tree.SwitchExpression select) {
        var selector = select.getSwitchClause().getSwitched().getExpression();
        var clauses = select.getSwitchCaseList();
        var result = cases(select.getTypeModel());
        require(cases(selector.getTypeModel()).size() == 11 && result.size() == 10 && !result.contains(initialState)
                && clauses.getElseClause() == null && clauses.getCaseClauses().size() == 9, "closed original state switch");
        var source = new StringBuilder("switch (" + expression(selector) + ") {\n");
        var seen = new HashSet<String>();
        int grouped = 0;
        for (var arm : clauses.getCaseClauses()) {
            var matches = ((Tree.MatchCase) arm.getCaseItem()).getExpressionList().getExpressions();
            var labels = matches.stream().map(this::state).toList();
            var output = cases(arm.getExpression().getTypeModel());
            require((labels.size() == 1 || labels.size() == 2) && labels.stream().allMatch(seen::add)
                    && !output.isEmpty() && result.containsAll(output), "distinct checked state groups");
            if (labels.size() == 2) grouped++;
            source.append("                case ").append(String.join(", ", labels))
                    .append(" -> ").append(expression(arm.getExpression())).append(";\n");
        }
        require(seen.size() == 11 && grouped == 2, "complete switch state groups");
        return source.append("            }").toString();
    }

    private String template(Tree.StringTemplate template) {
        var parts = new ArrayList<String>();
        for (int i = 0; i < template.getStringLiterals().size(); i++) {
            parts.add(expression(template.getStringLiterals().get(i)));
            if (i == template.getExpressions().size()) continue;
            var value = template.getExpressions().get(i);
            require(value.getTypeModel().isExactly(unit.getCharacterType()), "Character interpolation");
            parts.add("Character.toString(" + expression(value) + ")");
        }
        return String.join(" + ", parts);
    }

    private String property(Tree.QualifiedMemberExpression property) {
        var receiver = property.getPrimary();
        var member = property.getDeclaration();
        if (receiver.getTypeModel().isExactly(unit.getIntegerType())
                && member == unit.getIntegerDeclaration().getMember("string", null, false))
            return "Integer.toString(" + expression(receiver) + ")";
        var throwable = (org.eclipse.ceylon.model.typechecker.model.Class) unit.getLanguageModuleDeclaration("Throwable");
        require(receiver.getTypeModel().getDeclaration() == unit.getExceptionDeclaration()
                && member == throwable.getDirectMember("message", null, false), "checked inherited exception message");
        return FloatParserRuntimeProduct.UTIL + ".throwableMessage(" + expression(receiver) + ")";
    }

    private String measure(Tree.IndexExpression index) {
        var range = (Tree.ElementRange) index.getElementOrRange();
        require(index.getPrimary().getTypeModel().isExactly(unit.getStringType()) && !index.getAssigned()
                && range.getLowerBound() != null && range.getUpperBound() == null && range.getLength() != null, "String measure");
        return "String.measure(" + expression(index.getPrimary()) + ", " + expression(range.getLowerBound())
                + ", " + expression(range.getLength()) + ")";
    }

    private String call(Tree.InvocationExpression call) {
        var target = target(call);
        var argument = expression(argument(call));
        if (target == parser.suffixDeclaration()) return "parseFloat_.parseSuffix(" + argument + ")";
        if (target == parser.nativeHeader() || target.isNative() && ModelUtil.getNativeHeader(target) == parser.nativeHeader())
            return "Float.instance(parseFloat_.nativeParseFloat(" + argument + "))";
        require(target == unit.getLanguageModuleDeclaration("ParseException"), "checked ParseException constructor");
        return "new ParseException(" + argument + ")";
    }

    private String local(Declaration model) {
        while (!locals.containsKey(model) && model instanceof TypedDeclaration typed && typed.getOriginalDeclaration() != null)
            model = typed.getOriginalDeclaration();
        require(locals.containsKey(model), "checked local read " + model.getName());
        return locals.get(model);
    }

    private String binding() {
        return "$p" + nextBinding++;
    }

    private String bind(Declaration model) {
        var name = binding();
        require(locals.put(model, name) == null, "one checked local binding");
        return name;
    }

    private String state(Tree.Term value) {
        var name = states.get(reference(value));
        require(name != null, "canonical state read");
        return name;
    }

    private Set<String> cases(Type type) {
        var checked = type.resolveAliases();
        var alternatives = checked.isExactly(stateType) ? stateType.getDeclaration().getCaseTypes()
                : checked.isUnion() ? checked.getCaseTypes() : List.of(checked);
        var names = new HashSet<String>();
        for (var alternative : alternatives) {
            var state = constructors.get(alternative.getDeclaration());
            if (state == null || !names.add(state)) return Set.of();
        }
        return names;
    }

    private static Tree.Condition onlyCondition(Tree.ConditionList list) {
        var conditions = list.getConditions();
        require(conditions.size() == 1, "one parser condition");
        return conditions.getFirst();
    }

    private static Declaration parameter(Function method, Type type) {
        require(method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1, "one parameter list");
        var parameters = method.getFirstParameterList().getParameters();
        require(parameters.size() == 1 && parameters.getFirst().getType().isExactly(type)
                && !parameters.getFirst().isDefaulted() && !parameters.getFirst().isSequenced(), "one exact parser parameter");
        return parameters.getFirst().getModel();
    }

    private static Tree.Term term(Tree.Term value) {
        while (value instanceof Tree.Expression wrapper) value = wrapper.getTerm();
        return value;
    }

    private static Declaration reference(Tree.Term value) {
        return ((Tree.BaseMemberExpression) term(value)).getDeclaration();
    }

    private static Declaration target(Tree.InvocationExpression call) {
        return ((Tree.StaticMemberOrTypeExpression) call.getPrimary()).getDeclaration();
    }

    private static Tree.Expression argument(Tree.InvocationExpression call) {
        var supplied = call.getPositionalArgumentList().getPositionalArguments();
        require(call.getNamedArgumentList() == null && supplied.size() == 1, "one listed argument");
        return ((Tree.ListedArgument) supplied.getFirst()).getExpression();
    }

    private static <T extends Tree.Declaration> T find(Tree.CompilationUnit root, String name, Class<T> type) {
        return root.getDeclarations().stream().filter(type::isInstance).map(type::cast)
                .filter(site -> site.getDeclarationModel().getName().equals(name)).findFirst().orElseThrow();
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        var floating = loader.loadClass(LanguageRuntime.FLOAT);
        var wrapper = loader.loadClass(FloatParserRuntimeProduct.OWNER);
        var implementation = loader.loadClass(OWNER);
        lookup.findStatic(floating, "parse", MethodType.methodType(Object.class, String.class));
        lookup.findStatic(wrapper, "parseFloat", MethodType.methodType(floating, String.class));
        MethodHandles.privateLookupIn(implementation, MethodHandles.lookup())
                .findStatic(implementation, "parseFloatInternal", MethodType.methodType(Object.class, String.class));
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw unexpected(detail);
    }

    private static IllegalStateException unexpected(String detail) {
        return new IllegalStateException("Unexpected checked Float parse body: " + detail);
    }
}
