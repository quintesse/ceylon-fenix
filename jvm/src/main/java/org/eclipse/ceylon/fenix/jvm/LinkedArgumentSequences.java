package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.ClassFile;
import java.lang.reflect.AccessFlag;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Callable;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Kind;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Logical;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

/** Checked fixed-arity call shapes with the registered Callable and Sequential carriers. */
final class LinkedArgumentSequences {
    static final Reference SEQUENCE = new Reference(LanguageRuntime.SEQUENTIAL);
    private static final String FIXED = "registered-fixed-argument-sequence";

    private static final String VARIADIC = "registered-variadic-argument-sequence";
    private static final String NONEMPTY_VARIADIC = "registered-nonempty-variadic-argument-sequence";

    enum Operation { SPREAD, APPLY, UNFLATTEN }

    record Call(Operation operation, Tree.Term function, Tree.Term arguments, Function declaration) {}

    static final class Demand {
        private boolean variadic;
        private final Set<Tree.Term> terms = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Tree.Type> types = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Declaration> values = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Declaration> results = Collections.newSetFromMap(new IdentityHashMap<>());

        Kind carrier(Type type, Node site) {
            boolean selected = switch (site) {
                case Tree.MethodDeclaration method -> results.contains(method.getDeclarationModel())
                        || values.contains(method.getDeclarationModel());
                case Tree.MethodDefinition method -> results.contains(method.getDeclarationModel())
                        || values.contains(method.getDeclarationModel());
                case Tree.Parameter parameter -> parameter.getParameterModel() != null
                        && values.contains(parameter.getParameterModel().getModel());
                case Tree.Declaration declaration -> values.contains(declaration.getDeclarationModel());
                case Tree.Term term -> terms.contains(term);
                case null, default -> false;
            };
            if (!selected) return null;
            var callable = signature(type, site.getUnit(), variadic);
            return callable != null ? callable : sequence(type, site.getUnit()) ? SEQUENCE : null;
        }

        boolean value(Declaration declaration) { return values.contains(declaration); }

        boolean result(Declaration declaration) { return results.contains(declaration); }

        boolean selected(Tree.Term term) { return terms.contains(unwrap(term)); }

        boolean selected(Tree.Type type) { return types.contains(type); }

        boolean callable(Tree.Term expression) {
            var term = unwrap(expression);
            return terms.contains(term) || term instanceof Tree.StaticMemberOrTypeExpression read
                    && values.contains(read.getDeclaration());
        }

        boolean sequenceValue(Tree.Term expression) {
            var term = unwrap(expression);
            if (term == null || !sequence(term.getTypeModel(), term.getUnit())) return false;
            if (terms.contains(term)) return true;
            return switch (term) {
                case Tree.StaticMemberOrTypeExpression read -> values.contains(read.getDeclaration());
                case Tree.InvocationExpression call -> call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                        && results.contains(member.getDeclaration());
                case Tree.IndexExpression index -> index(index) && sequenceValue(index.getPrimary());
                case Tree.IfExpression choice -> sequenceValue(choice.getIfClause().getExpression())
                        && sequenceValue(choice.getElseClause().getExpression());
                default -> false;
            };
        }

        Set<Tree.Term> terms() { return Set.copyOf(terms); }

        void select(List<? extends Node> roots, boolean separate, boolean variadic) {
            this.variadic = variadic;
            var pending = new ArrayDeque<Tree.Term>();
            var initializers = new IdentityHashMap<Declaration, Tree.Term>();
            var returns = new IdentityHashMap<Declaration, List<Tree.Term>>();
            var actuals = new IdentityHashMap<Declaration, List<Tree.Term>>();
            var listedCalls = new ArrayList<Tree.InvocationExpression>();
            var annotations = new IdentityHashMap<Declaration, Tree.Type>();
            var sequenceTerms = new ArrayList<Tree.Term>();
            var ownedBodies = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
            for (var root : roots) root.visit(new Visitor() {
                @Override public void visit(Tree.AnnotationList ignored) {}

                @Override public void visit(Tree.Term term) {
                    if (sequence(term.getTypeModel(), term.getUnit())) sequenceTerms.add(term);
                    super.visit(term);
                }

                @Override public void visit(Tree.TypedDeclaration node) {
                    if (node.getType() != null) annotations.put(node.getDeclarationModel(), node.getType());
                    super.visit(node);
                }

                @Override public void visit(Tree.AttributeDeclaration node) {
                    var model = node.getDeclarationModel();
                    if (node.getSpecifierOrInitializerExpression() instanceof Tree.SpecifierExpression init
                            && !(init instanceof Tree.LazySpecifierExpression) && LinkedIterableCardinality.immutableLocal(model))
                        initializers.put(model, init.getExpression());
                    super.visit(node);
                }

                @Override public void visit(Tree.MethodDeclaration node) {
                    var model = node.getDeclarationModel();
                    if (node.getSpecifierExpression() != null) {
                        ownedBodies.add(model);
                        returns.computeIfAbsent(model, ignored -> new ArrayList<>()).add(node.getSpecifierExpression().getExpression());
                    }
                    publish(model);
                    super.visit(node);
                }

                @Override public void visit(Tree.MethodDefinition node) {
                    if (node.getBlock() != null) ownedBodies.add(node.getDeclarationModel());
                    publish(node.getDeclarationModel());
                    super.visit(node);
                }

                @Override public void visit(Tree.FunctionArgument node) {
                    if (node.getType() != null) annotations.put(node.getDeclarationModel(), node.getType());
                    if (node.getExpression() != null)
                        returns.computeIfAbsent(node.getDeclarationModel(), ignored -> new ArrayList<>()).add(node.getExpression());
                    super.visit(node);
                }

                private void publish(Function model) {
                    if (!separate || !model.isShared()) return;
                    if (newExport(model.getType(), model.getUnit(), variadic))
                        results.add(model);
                    for (var list : model.getParameterLists()) for (var parameter : list.getParameters()) {
                        var type = parameter.getModel() instanceof Function function ? function.getTypedReference().getFullType()
                                : parameter.getType();
                        if (newExport(type, model.getUnit(), variadic)) values.add(parameter.getModel());
                    }
                }

                @Override public void visit(Tree.IndexExpression index) {
                    if (variadic && slice(index) != null) {
                        pending.add(index.getPrimary());
                        pending.add(index);
                    }
                    super.visit(index);
                }

                @Override public void visit(Tree.Return node) {
                    if (node.getDeclaration() instanceof Function function && node.getExpression() != null)
                        returns.computeIfAbsent(function, ignored -> new ArrayList<>()).add(node.getExpression());
                    super.visit(node);
                }

                @Override public void visit(Tree.InvocationExpression node) {
                    var target = call(node, variadic);
                    if (variadic && slice(node) != null) {
                        terms.add(unwrap(node.getPrimary()));
                        pending.add(((Tree.QualifiedMemberExpression) node.getPrimary()).getPrimary());
                        pending.add(node);
                    }
                    if (target != null) {
                        pending.add(target.function());
                        if (target.arguments() != null) pending.add(target.arguments());
                        if (target.operation() == Operation.UNFLATTEN || carriedResult(node, separate)) pending.add(node);
                    }
                    if (node.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                            && member.getDeclaration() instanceof Function function && function.getParameterLists().size() == 1) {
                        var supplied = CheckedArguments.written(node, function);
                        if (supplied != null) supplied.forEach((formal, actual) ->
                                actuals.computeIfAbsent(formal.getModel(), ignored -> new ArrayList<>()).add(actual));
                        var formals = function.getFirstParameterList().getParameters();
                        if (variadic && !formals.isEmpty() && formals.getLast().isSequenced()
                                && node.getPositionalArgumentList() != null) {
                            var positionals = node.getPositionalArgumentList().getPositionalArguments();
                            if (!positionals.isEmpty() && positionals.getLast() instanceof Tree.SpreadArgument spread
                                    && positionals.size() >= formals.size())
                                actuals.computeIfAbsent(formals.getLast().getModel(), ignored -> new ArrayList<>())
                                        .add(spread.getExpression());
                        }
                    }
                    if (node.getPositionalArgumentList() != null
                            && node.getPositionalArgumentList().getPositionalArguments().stream().allMatch(Tree.ListedArgument.class::isInstance)
                            && (carriedResult(node, separate)
                                || node.getPositionalArgumentList().getPositionalArguments().stream().anyMatch(item ->
                                    sequence(((Tree.ListedArgument) item).getExpression().getTypeModel(), node.getUnit())))
                            && signature(node.getPrimary().getTypeModel(), node.getUnit(), variadic) != null)
                        listedCalls.add(node);
                    super.visit(node);
                }
            });
            values.forEach(declaration -> pending.addAll(actuals.getOrDefault(declaration, List.of())));
            results.forEach(declaration -> pending.addAll(returns.getOrDefault(declaration, List.of())));
            do {
                propagate(pending, initializers, returns, actuals);
                initializers.forEach((declaration, initializer) -> {
                    var type = ((TypedDeclaration) declaration).getType();
                    boolean carried = sequence(type, declaration.getUnit()) && sequenceValue(initializer)
                            || separate && optionalInteger(type, declaration.getUnit()) && selectedOutcome(initializer, initializers);
                    if (carried && values.add(declaration))
                        pending.add(initializer);
                });
                actuals.forEach((formal, operands) -> {
                    if (!ownedBodies.contains(formal.getContainer())) return;
                    var type = ((TypedDeclaration) formal).getType();
                    boolean carried = sequence(type, formal.getUnit()) && operands.stream().anyMatch(this::sequenceValue)
                            || separate && optionalInteger(type, formal.getUnit())
                                    && operands.stream().anyMatch(operand -> selectedOutcome(operand, initializers));
                    if (carried && values.add(formal))
                        pending.addAll(operands);
                });
                returns.forEach((declaration, operands) -> {
                    var result = ((Function) declaration).getType();
                    if ((sequence(result, declaration.getUnit()) || signature(result, declaration.getUnit(), variadic) != null
                            || separate && optionalInteger(result, declaration.getUnit()))
                            && operands.stream().anyMatch(operand -> selectedOutcome(operand, initializers))
                            && results.add(declaration)) pending.addAll(operands);
                });
                for (var call : listedCalls) {
                    var callee = unwrap(call.getPrimary());
                    var aliases = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
                    while (callee instanceof Tree.BaseMemberExpression local && initializers.containsKey(local.getDeclaration())
                            && aliases.add(local.getDeclaration())) {
                        if (values.contains(local.getDeclaration())) break;
                        callee = unwrap(initializers.get(local.getDeclaration()));
                    }
                    boolean bound = terms.contains(callee) || callee instanceof Tree.StaticMemberOrTypeExpression read
                            && values.contains(read.getDeclaration());
                    if (!bound) continue;
                    terms.add(unwrap(call.getPrimary()));
                    if (carriedResult(call, separate) && !terms.contains(call)) pending.add(call);
                    for (var item : call.getPositionalArgumentList().getPositionalArguments()) {
                        var operand = unwrap(((Tree.ListedArgument) item).getExpression());
                        if (!terms.contains(operand) && sequence(operand.getTypeModel(), call.getUnit())) pending.add(operand);
                    }
                }
            } while (!pending.isEmpty());
            for (var term : sequenceTerms) if (sequenceValue(term)) terms.add(unwrap(term));
            annotations.forEach((declaration, syntax) -> {
                if (values.contains(declaration) || results.contains(declaration)) syntax.visit(new Visitor() {
                    @Override public void visit(Tree.Type type) {
                        types.add(type);
                        super.visit(type);
                    }
                });
            });
        }

        private boolean selectedOutcome(Tree.Term expression, IdentityHashMap<Declaration, Tree.Term> initializers) {
            var term = unwrap(expression);
            if (term instanceof Tree.InvocationExpression invocation) {
                return terms.contains(invocation) || invocation.getPrimary() instanceof Tree.StaticMemberOrTypeExpression read
                        && results.contains(read.getDeclaration());
            }
            if (term instanceof Tree.IfExpression choice)
                return selectedOutcome(choice.getIfClause().getExpression(), initializers)
                        || selectedOutcome(choice.getElseClause().getExpression(), initializers);
            return term instanceof Tree.BaseMemberExpression local && (values.contains(local.getDeclaration())
                    || initializers.containsKey(local.getDeclaration())
                            && selectedOutcome(initializers.get(local.getDeclaration()), initializers));
        }

        private void propagate(ArrayDeque<Tree.Term> pending, IdentityHashMap<Declaration, Tree.Term> initializers,
                IdentityHashMap<Declaration, List<Tree.Term>> returns, IdentityHashMap<Declaration, List<Tree.Term>> actuals) {
            while (!pending.isEmpty()) {
                var term = unwrap(pending.removeFirst());
                if (!terms.add(term)) continue;
                if (term instanceof Tree.StaticMemberOrTypeExpression read) {
                    var declaration = read.getDeclaration();
                    if (initializers.containsKey(declaration)) {
                        if (values.add(declaration)) pending.add(initializers.get(declaration));
                    } else if (declaration instanceof TypedDeclaration typed && typed.isParameter() && values.add(typed))
                        pending.addAll(actuals.getOrDefault(typed, List.of()));
                    else if (declaration instanceof Function function && returns.containsKey(function)
                            && signature(read.getTypeModel(), read.getUnit(), variadic) != null) {
                        selectCallbackParameters(function, pending, actuals);
                        if (sequence(function.getType(), function.getUnit()) && results.add(function))
                            pending.addAll(returns.get(function));
                    }
                } else if (term instanceof Tree.FunctionArgument lambda) {
                    var function = lambda.getDeclarationModel();
                    selectCallbackParameters(function, pending, actuals);
                    if (sequence(function.getType(), function.getUnit()) && results.add(function))
                        pending.addAll(returns.getOrDefault(function, List.of()));
                } else if (term instanceof Tree.InvocationExpression call
                        && call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                        && returns.containsKey(member.getDeclaration()) && results.add(member.getDeclaration())) {
                    pending.addAll(returns.get(member.getDeclaration()));
                } else if (term instanceof Tree.IfExpression choice) {
                    pending.add(choice.getIfClause().getExpression());
                    pending.add(choice.getElseClause().getExpression());
                } else if (variadic && term instanceof Tree.IndexExpression index && index(index)) {
                    pending.add(index.getPrimary());
                } else if (term instanceof Tree.Tuple tuple && tuple.getSequencedArgument() != null) {
                    for (var element : tuple.getSequencedArgument().getPositionalArguments()) {
                        if (element instanceof Tree.ListedArgument listed && sequence(listed.getExpression().getTypeModel(), term.getUnit()))
                            pending.add(listed.getExpression());
                        else if (variadic && element instanceof Tree.SpreadArgument spread
                                && sequence(spread.getExpression().getTypeModel(), term.getUnit()))
                            pending.add(spread.getExpression());
                    }
                }
            }
        }

        private void selectCallbackParameters(Function function, ArrayDeque<Tree.Term> pending,
                IdentityHashMap<Declaration, List<Tree.Term>> actuals) {
            for (var parameter : function.getFirstParameterList().getParameters())
                if (sequence(parameter.getType(), function.getUnit()) && values.add(parameter.getModel()))
                    pending.addAll(actuals.getOrDefault(parameter.getModel(), List.of()));
        }
    }

    private static boolean carriedResult(Tree.InvocationExpression call, boolean separate) {
        return sequence(call.getTypeModel(), call.getUnit())
                || separate && optionalInteger(call.getTypeModel(), call.getUnit());
    }

    private static Tree.Term unwrap(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return term;
    }

    static boolean index(Tree.IndexExpression index) {
        var unit = index.getUnit();
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element element
                && element.getExpression().getTypeModel() != null
                && element.getExpression().getTypeModel().isExactly(unit.getIntegerType())
                && value(index.getTypeModel(), unit) != null;
    }

    static Function slice(Tree.InvocationExpression invocation) {
        if (!(invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getDeclaration() instanceof Function method)
                || !Set.of("span", "spanFrom").contains(method.getName())) return null;
        var unit = invocation.getUnit();
        var ranged = (org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) unit.getLanguageModuleDeclaration("Ranged");
        var receiver = member.getPrimary().getTypeModel();
        if (!sequence(receiver, unit) || LinkedPublicRanges.element(receiver, unit) != null
                || !method.refines(ranged.getDirectMember(method.getName(), null, false))) return null;
        var args = CheckedArguments.written(invocation, method);
        return args != null && args.size() == method.getFirstParameterList().getParameters().size() ? method : null;
    }

    static LinkedPublicRanges.Slice slice(Tree.IndexExpression index) {
        if (index.getAssigned() || !(index.getElementOrRange() instanceof Tree.ElementRange bounds)
                || !sequence(index.getPrimary().getTypeModel(), index.getUnit())
                || LinkedPublicRanges.element(index.getPrimary().getTypeModel(), index.getUnit()) != null) return null;
        var from = bounds.getLowerBound();
        var to = bounds.getUpperBound();
        if (from == null || bounds.getLength() != null) return null;
        return to == null ? new LinkedPublicRanges.Slice("spanFrom", List.of(from))
                : new LinkedPublicRanges.Slice("span", List.of(from, to));
    }

    static Kind projectedProperty(Tree.QualifiedMemberExpression access) {
        if (!(access.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var unit = access.getUnit();
        if (!sequence(access.getPrimary().getTypeModel(), unit)) return null;
        var property = access.getDeclaration();
        var inherited = unit.getIterableDeclaration().getDirectMember(property.getName(), null, false);
        if (inherited == null || !property.refines(inherited)) return null;
        return switch (property.getName()) {
            case "size" -> Kind.INTEGER;
            case "empty" -> Kind.BOOLEAN;
            case "first", "last" -> value(access.getTypeModel(), unit);
            default -> null;
        };
    }

    private LinkedArgumentSequences() {}

    static Call call(Tree.InvocationExpression call, boolean variadic) {
        var primary = call.getPrimary();
        if (primary instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() instanceof Function method) {
            var unit = call.getUnit();
            var operation = method == unit.getLanguageModuleDeclaration("apply") ? Operation.APPLY
                    : method == unit.getLanguageModuleDeclaration("unflatten") ? Operation.UNFLATTEN : null;
            if (operation != null) {
                var arguments = CheckedArguments.written(call, method);
                var formals = method.getFirstParameterList().getParameters();
                if (arguments != null && arguments.size() == formals.size())
                    return new Call(operation, arguments.get(formals.getFirst()),
                            operation == Operation.APPLY ? arguments.get(formals.getLast()) : null, method);
            }
            // A directly known variadic method retains its existing ABI.
            if (method.getParameterLists().stream().anyMatch(list -> list.getParameters().stream().anyMatch(p -> p.isSequenced())))
                return null;
        }
        if (call.getPositionalArgumentList() == null) return null;
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        if (arguments.size() != 1 || !(arguments.getFirst() instanceof Tree.SpreadArgument spread)
                || signature(primary.getTypeModel(), call.getUnit(), variadic) == null) return null;
        return new Call(Operation.SPREAD, primary, spread.getExpression(), null);
    }

    static List<Type> tuple(Type input, Unit unit) {
        if (input == null) return null;
        var type = input.resolveAliases();
        if (type.isEmpty()) return List.of();
        if (!type.isTuple() || !type.getVarianceOverrides().isEmpty()) return null;
        var elements = unit.getTupleElementTypes(type);
        return type.isExactly(unit.getTupleType(elements, null, -1)) ? elements : null;
    }

    static Callable signature(Type input, Unit unit, boolean variadic) {
        if (input == null) return null;
        var type = input.resolveAliases();
        if (type.getDeclaration() != unit.getCallableDeclaration() || !type.getVarianceOverrides().isEmpty())
            return null;
        var result = value(unit.getCallableReturnType(type), unit);
        var args = unit.getCallableTuple(type);
        var elements = tuple(args, unit);
        String binding = FIXED;
        if (elements == null && variadic && unboundedTuple(args, unit)) {
            elements = unit.getTupleElementTypes(args);
            binding = unit.isTupleVariantAtLeastOne(args) ? NONEMPTY_VARIADIC : VARIADIC;
        }
        if (result == null || elements == null) return null;
        var carriers = new ArrayList<Logical>();
        for (var element : elements) {
            var carrier = value(element, unit);
            if (carrier == null) return null;
            carriers.add(logical(carrier));
        }
        if (!binding.equals(FIXED)) {
            var tailElement = value(unit.getSequentialElementType(elements.getLast()), unit);
            carriers.set(carriers.size() - 1, new Logical(SEQUENCE, List.of(logical(tailElement))));
        }
        return new Callable(binding, logical(result), carriers);
    }

    static boolean unboundedTuple(Type args, Unit unit) {
        if (args == null || !unit.isTupleLengthUnbounded(args) || !args.getVarianceOverrides().isEmpty()) return false;
        var positions = unit.getTupleElementTypes(args);
        if (positions.isEmpty() || !unit.isSequentialType(positions.getLast())) return false;
        return args.isExactly(unit.getTupleType(positions.subList(0, positions.size() - 1), positions.getLast(), -1));
    }

    static boolean registered(Kind kind) {
        return kind instanceof Callable callable && (FIXED.equals(callable.binding()) || variadic(callable));
    }

    static boolean variadic(Callable callable) {
        return VARIADIC.equals(callable.binding()) || NONEMPTY_VARIADIC.equals(callable.binding());
    }

    static boolean nonempty(Callable callable) { return NONEMPTY_VARIADIC.equals(callable.binding()); }

    static boolean optionalInteger(Type type, Unit unit) {
        return type != null && type.isExactly(unit.getOptionalType(unit.getIntegerType()));
    }

    private static boolean newExport(Type type, Unit unit, boolean variadic) {
        if (signature(type, unit, variadic) != null)
            return LinkedCallable.signature(type, unit, true, true, true) == null
                    && LinkedIterablePredicates.callback(type, unit) == null
                    && LinkedNativeThrowables.writer(type, unit) == null
                    && LinkedSummary.callback(type, unit, true) == null;
        var elements = tuple(type, unit);
        return elements != null && !elements.isEmpty() && sequence(type, unit)
                && !LinkedAppliedClass.characterTuple(type, unit) && !EntryTupleMetamodelProduct.pair(type, unit)
                && !LinkedTuple.TUPLE.equals(LinkedTuple.carrier(type));
    }

    private static Logical logical(Kind kind) { return new Logical(kind, List.of()); }

    static Kind value(Type input, Unit unit) {
        if (input == null) return null;
        var type = input.resolveAliases();
        if (!type.isNothing() && type.isSubtypeOf(unit.getBooleanType())) return Kind.BOOLEAN;
        if (type.isExactly(unit.getAnythingType())) return Kind.ERASED;
        if (type.isNull() || type.isNullValue()) return Kind.NULL;
        var scalar = LinkedSummary.carrier(type, unit, true);
        if (scalar != null) return scalar;
        return sequence(type, unit) ? SEQUENCE : null;
    }

    static boolean sequence(Type input, Unit unit) {
        if (input == null) return false;
        var type = input.resolveAliases();
        var elements = tuple(type, unit);
        if (elements != null) return elements.stream().allMatch(element -> value(element, unit) != null);
        if (LinkedPublicRanges.element(type, unit) != null) return true;
        if (type.isTuple() && unboundedTuple(type, unit))
            return unit.getTupleElementTypes(type).stream().allMatch(element -> value(element, unit) != null);
        if (type.getDeclaration() != unit.getSequentialDeclaration() && type.getDeclaration() != unit.getSequenceDeclaration())
            return false;
        var element = unit.getSequentialElementType(type);
        return element != null && (type.isExactly(unit.getSequentialType(element)) || type.isExactly(unit.getSequenceType(element)))
                && value(element, unit) != null;
    }

    static String box(Kind kind) {
        if (kind == Kind.NULL) return "java.lang.Object";
        if (SEQUENCE.equals(kind)) return LanguageRuntime.SEQUENTIAL;
        return LinkedSummary.box(kind);
    }

    static void verify(LanguageRuntime runtime) {
        for (var slot : List.of(CallableSequenceProduct.INVOKE, CallableSequenceProduct.CHECKED_APPLY,
                CallableSequenceProduct.CHECKED_UNFLATTEN)) {
            var owner = ClassFile.of().parse(runtime.checkedClassEntry(slot.owner()));
            if (owner.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                    && method.methodType().equalsString(slot.descriptor()) && method.flags().has(AccessFlag.PUBLIC)
                    && method.flags().has(AccessFlag.STATIC) && method.code().isPresent()))
                throw new IllegalStateException("Missing authenticated fixed argument sequence slot " + slot);
        }
    }
}
