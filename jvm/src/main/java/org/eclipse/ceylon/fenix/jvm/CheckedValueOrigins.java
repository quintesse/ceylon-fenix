package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;

/** Proves checked value origins through aliases and call-specific formal bindings. */
final class CheckedValueOrigins {
    private final Map<Declaration, List<Tree.Term>> definitions = new IdentityHashMap<>();
    private final Map<Declaration, List<Tree.Term>> arguments = new IdentityHashMap<>();

    private record Frame(Map<Declaration, Tree.Term> formals, Frame caller) {}

    CheckedValueOrigins(List<CheckedUnit> units) {
        var calls = new ArrayList<Tree.InvocationExpression>();
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            private Declaration returning;

            @Override public void visit(Tree.AnnotationList ignored) {}

            @Override public void visit(Tree.AttributeDeclaration value) {
                var initializer = value.getSpecifierOrInitializerExpression();
                if (initializer != null) record(definitions, value.getDeclarationModel(), initializer.getExpression());
                super.visit(value);
            }

            @Override public void visit(Tree.Variable value) {
                var initializer = value.getSpecifierExpression();
                if (initializer != null) record(definitions, value.getDeclarationModel(), initializer.getExpression());
                super.visit(value);
            }

            @Override public void visit(Tree.SpecifierStatement set) {
                if (set.getSpecifierExpression() != null)
                    record(definitions, set.getDeclaration(), set.getSpecifierExpression().getExpression());
                super.visit(set);
            }

            @Override public void visit(Tree.AssignOp set) {
                if (term(set.getLeftTerm()) instanceof Tree.StaticMemberOrTypeExpression member)
                    record(definitions, member.getDeclaration(), set.getRightTerm());
                super.visit(set);
            }

            @Override public void visit(Tree.MethodDeclaration function) {
                var specifier = function.getSpecifierExpression();
                if (specifier != null) record(definitions, function.getDeclarationModel(), specifier.getExpression());
                super.visit(function);
            }

            @Override public void visit(Tree.MethodDefinition function) {
                var original = returning;
                returning = function.getDeclarationModel();
                super.visit(function);
                returning = original;
            }

            @Override public void visit(Tree.AttributeGetterDefinition getter) {
                var original = returning;
                returning = getter.getDeclarationModel();
                super.visit(getter);
                returning = original;
            }

            @Override public void visit(Tree.FunctionArgument lambda) {
                var original = returning;
                returning = lambda.getDeclarationModel();
                record(definitions, returning, lambda.getExpression());
                super.visit(lambda);
                returning = original;
            }

            @Override public void visit(Tree.Return returned) {
                record(definitions, returning, returned.getExpression());
                super.visit(returned);
            }

            @Override public void visit(Tree.InvocationExpression call) {
                calls.add(call);
                super.visit(call);
            }
        });
        for (var call : calls) {
            var primary = term(call.getPrimary());
            var target = primary instanceof Tree.StaticMemberOrTypeExpression member ? member.getDeclaration() : null;
            if (target instanceof org.eclipse.ceylon.model.typechecker.model.Class || target instanceof Function)
                actuals(call, target).forEach((formal, value) -> record(arguments, formal, value));
            else for (var callee : functions(primary, Collections.newSetFromMap(new IdentityHashMap<>())))
                actuals(call, callee).forEach((formal, value) -> record(arguments, formal, value));
        }
    }

    Tree.Term unproven(Tree.Term value, Predicate<Tree.Term> known) {
        return find(value, known, null, Collections.newSetFromMap(new IdentityHashMap<>()), false);
    }

    private Tree.Term find(Tree.Term value, Predicate<Tree.Term> known, Frame frame, Set<Tree.Term> path, boolean recursive) {
        if (value == null) return null;
        value = term(value);
        if (!path.add(value)) {
            // Call-specific bindings may change on a recursive edge. Revisit
            // the cycle once with every checked argument association.
            return recursive || frame == null ? null
                    : find(value, known, null, Collections.newSetFromMap(new IdentityHashMap<>()), true);
        }
        try {
            if (known.test(value)) return null;
            return switch (value) {
                case Tree.StaticMemberOrTypeExpression member -> {
                    var model = member.getDeclaration();
                    var supplied = frame;
                    while (supplied != null && !supplied.formals().containsKey(model)) supplied = supplied.caller();
                    if (supplied != null)
                        yield find(supplied.formals().get(model), known, supplied.caller(), path, recursive);
                    var candidates = new ArrayList<>(definitions.getOrDefault(model, List.of()));
                    candidates.addAll(arguments.getOrDefault(model, List.of()));
                    yield candidates.isEmpty() ? value : first(candidates, known, frame, path, recursive);
                }
                case Tree.InvocationExpression call -> {
                    var targets = functions(term(call.getPrimary()), Collections.newSetFromMap(new IdentityHashMap<>()));
                    Tree.Term source = targets.isEmpty() ? value : null;
                    for (var target : targets) {
                        var returns = definitions.getOrDefault(target, List.of());
                        if (returns.isEmpty()) {
                            source = value;
                            break;
                        }
                        var bound = recursive ? null : new Frame(actuals(call, target), frame);
                        source = first(returns, known, bound, path, recursive);
                        if (source != null) break;
                    }
                    yield source;
                }
                case Tree.IfExpression conditional -> first(List.of(conditional.getIfClause().getExpression(),
                        conditional.getElseClause().getExpression()), known, frame, path, recursive);
                case Tree.SwitchExpression choice -> {
                    var cases = choice.getSwitchCaseList();
                    var branches = new ArrayList<Tree.Term>();
                    cases.getCaseClauses().forEach(branch -> branches.add(branch.getExpression()));
                    if (cases.getElseClause() != null) branches.add(cases.getElseClause().getExpression());
                    yield first(branches, known, frame, path, recursive);
                }
                case Tree.LetExpression let -> find(let.getLetClause().getExpression(), known, frame, path, recursive);
                case Tree.DefaultOp choices -> first(List.of(choices.getLeftTerm(), choices.getRightTerm()), known, frame, path, recursive);
                case Tree.ThenOp conditional -> find(conditional.getRightTerm(), known, frame, path, recursive);
                case Tree.OfOp ascription -> find(ascription.getTerm(), known, frame, path, recursive);
                case Tree.AssignOp set -> find(set.getRightTerm(), known, frame, path, recursive);
                default -> value;
            };
        } finally {
            path.remove(value);
        }
    }

    private Tree.Term first(List<Tree.Term> candidates, Predicate<Tree.Term> known, Frame frame, Set<Tree.Term> path, boolean recursive) {
        for (var candidate : candidates) {
            var found = find(candidate, known, frame, path, recursive);
            if (found != null) return found;
        }
        return null;
    }

    private List<Function> functions(Tree.Term raw, Set<Declaration> visited) {
        return switch (term(raw)) {
            case Tree.FunctionArgument lambda -> List.of(lambda.getDeclarationModel());
            case Tree.StaticMemberOrTypeExpression member when member.getDeclaration() instanceof Function function
                    && !function.isParameter() -> List.of(function);
            case Tree.StaticMemberOrTypeExpression member when visited.add(member.getDeclaration()) ->
                    definitions.getOrDefault(member.getDeclaration(), List.of()).stream()
                            .flatMap(value -> functions(value, visited).stream()).toList();
            case Tree.IfExpression conditional -> List.of(conditional.getIfClause().getExpression(),
                    conditional.getElseClause().getExpression()).stream()
                            .flatMap(value -> functions(value, visited).stream()).toList();
            case null, default -> List.of();
        };
    }

    private static Map<Declaration, Tree.Term> actuals(Tree.InvocationExpression call, Declaration target) {
        var formals = switch (target) {
            case Function function when !function.getParameterLists().isEmpty() -> function.getFirstParameterList();
            case org.eclipse.ceylon.model.typechecker.model.Class owner -> owner.getParameterList();
            default -> null;
        };
        if (formals == null) return Map.of();
        var parameters = formals.getParameters();
        var supplied = CheckedArguments.written(call, parameters);
        var actuals = new IdentityHashMap<Declaration, Tree.Term>();
        if (supplied != null) {
            supplied.forEach((formal, expression) -> actuals.put(formal.getModel(), expression));
        } else if (call.getPositionalArgumentList() != null
                && parameters.stream().noneMatch(Parameter::isSequenced)) {
            var operands = call.getPositionalArgumentList().getPositionalArguments();
            if (operands.size() != parameters.size() || !operands.stream().allMatch(Tree.ListedArgument.class::isInstance))
                return Map.of();
            for (int i = 0; i < parameters.size(); i++)
                actuals.put(parameters.get(i).getModel(), ((Tree.ListedArgument) operands.get(i)).getExpression());
        }
        return actuals;
    }

    private static void record(Map<Declaration, List<Tree.Term>> bindings, Declaration declaration, Tree.Term value) {
        if (declaration != null && value != null)
            bindings.computeIfAbsent(declaration, ignored -> new ArrayList<>()).add(value);
    }

    private static Tree.Term term(Tree.Term value) {
        while (value instanceof Tree.Expression expression) value = expression.getTerm();
        return value;
    }
}