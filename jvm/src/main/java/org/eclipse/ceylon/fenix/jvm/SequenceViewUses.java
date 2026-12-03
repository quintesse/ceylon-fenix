package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.CustomTree;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Proves bounded uses of private collection carriers. */
final class SequenceViewUses {
    record TupleUses(Predicate<Type> exact, Predicate<Type> pair, Predicate<Type> transport, Predicate<Type> callable, Declaration rest,
                     Set<Declaration> reads, Predicate<Tree.InvocationExpression> variadicSpread) {}
    private final TupleUses tuples;
    private final Map<Declaration, Declaration> slots;
    private final List<Diagnostic> diagnostics;
    private Set<Tree.Term> materializedTuples = Set.of();

    void allowMaterializedTuples(Set<Tree.Term> expressions) {
        materializedTuples = expressions;
    }
    record BoundedStreamUses(Predicate<Type> transport, Set<Declaration> iterators, Declaration next,
                             Predicate<Tree.QualifiedMemberExpression> terminal, Set<Declaration> terminalMethods,
                             Set<Declaration> terminalFunctions, Predicate<Value> getter, String diagnostic) {
        BoundedStreamUses(Predicate<Type> transport, Set<Declaration> iterators, Declaration next, String subject) {
            this(transport, iterators, next, member -> false, Set.of(), Set.of(), value -> false,
                    subject + " requires ordinary traversal, direct iteration, an immutable local or a direct typed helper");
        }
    }
    private final BoundedStreamUses boundedStream;
    private Predicate<Type> streamPairs;
    private boolean exactStreamTransport;
    private final Map<Node, Node> parents = new IdentityHashMap<>();
    private final Map<Node, String> sources = new IdentityHashMap<>();
    private final Map<Declaration, List<Tree.StaticMemberOrTypeExpression>> references = new IdentityHashMap<>();
    private final Map<Function, Tree.AnyMethod> methods = new IdentityHashMap<>();
    private final List<Tree.Term> producers = new ArrayList<>();
    private final Set<Node> reported = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Use> visited = new HashSet<>();
    private final Set<Use> active = new HashSet<>();

    private record Call(Function target, Tree.InvocationExpression invocation, Call caller) {}
    private enum Flow {
        ORIGINAL, PAIR, PAIR_BOTH;

        boolean isPair() {
            return this != ORIGINAL;
        }
    }

    private record Use(Tree.Term term, Call call, Flow flow) {}

    SequenceViewUses(TupleUses tuples, Map<Declaration, Declaration> slots, List<Diagnostic> diagnostics) {
        this.tuples = tuples;
        this.slots = slots;
        this.diagnostics = diagnostics;
        boundedStream = null;
    }

    SequenceViewUses(BoundedStreamUses stream, List<Diagnostic> diagnostics) {
        tuples = null;
        slots = Map.of();
        this.diagnostics = diagnostics;
        boundedStream = stream;
    }

    private Set<Tree.InvocationExpression> terminalReceiverCalls = Set.of();

    private Predicate<Function> appliedFunctions = ignored -> false;

    void allowAppliedFunctions(Predicate<Function> declarations) {
        appliedFunctions = declarations;
    }

    void allowTerminalReceiverCalls(Set<Tree.InvocationExpression> calls) {
        terminalReceiverCalls = calls;
    }

    void requireExactStreamTransport() {
        exactStreamTransport = true;
    }

    void check(List<CheckedUnit> units, List<? extends Tree.Term> roots) {
        producers.addAll(roots);
        index(units);
        for (var producer : producers) follow(producer, null, rootFlow(producer));
    }

    void checkStreamPairs(List<CheckedUnit> units, List<Tree.Term> roots, Predicate<Type> pairs) {
        streamPairs = pairs;
        check(units, roots);
    }

    private Flow rootFlow(Tree.Term producer) {
        if (streamPairs != null && streamPairs.test(producer.getTypeModel())) return Flow.PAIR_BOTH;
        if (tuples != null && tuples.pair().test(producer.getTypeModel())) return Flow.PAIR;
        return Flow.ORIGINAL;
    }

    private void index(List<CheckedUnit> units) {
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            private Node parent;

            @Override public void visit(Tree.AnnotationList node) {}

            @Override public void visitAny(Node node) {
                parents.put(node, parent);
                sources.put(node, unit.sourceName());
                if (node instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() != null) {
                    var declaration = member.getDeclaration();
                    references.computeIfAbsent(declaration, ignored -> new ArrayList<>()).add(member);
                }
                if (tuples != null && node instanceof Tree.Term term && tuples.exact().test(term.getTypeModel())
                        && (term instanceof Tree.Tuple || term instanceof Tree.InvocationExpression
                            || term instanceof Tree.BaseMemberExpression)) producers.add(term);
                if (node instanceof Tree.AnyMethod method && method.getDeclarationModel().isToplevel())
                    methods.put(method.getDeclarationModel(), method);
                var outer = parent;
                parent = node;
                super.visitAny(node);
                parent = outer;
            }
        });
    }

    private Declaration slot(Declaration declaration) {
        return slots.getOrDefault(declaration, declaration);
    }

    private void follow(Tree.Term value, Call call, Flow flow) {
        if (materializedTuples.contains(value)) return;
        var use = new Use(value, call, flow);
        if (active.contains(use)) {
            reject(value);
            return;
        }
        if (!visited.add(use)) return;
        active.add(use);
        try {
            followUse(value, call, flow);
        } finally {
            active.remove(use);
        }
    }

    private void followUse(Tree.Term value, Call call, Flow flow) {
        var use = parents.get(value);
        switch (use) {
            case Tree.Expression expression -> follow(expression, call, flow);
            case Tree.LetClause clause when clause.getExpression() == value
                    && parents.get(clause) instanceof Tree.LetExpression let
                    && let.getLetClause() == clause -> follow(let, call, flow);
            case Tree.QualifiedMemberExpression member when member.getPrimary() == value -> {
                if (!terminalReceiverCalls.isEmpty() && !flow.isPair()
                        && terminalReceiverCalls.contains(directInvocation(member))) return;
                if (boundedStream != null) {
                    if (flow.isPair()) {
                        rejectPair(member);
                        return;
                    }
                    if (boundedStream.terminal().test(member)) return;
                    var invocation = directInvocation(member);
                    if (!(member.getMemberOperator() instanceof Tree.MemberOp) || invocation == null)
                        reject(member);
                    else if (boundedStream.iterators().contains(member.getDeclaration())) follow(invocation, call, flow);
                    else if (member.getDeclaration() != boundedStream.next()
                            && !boundedStream.terminalMethods().contains(member.getDeclaration())) reject(member);
                    return;
                }
                if (flow.isPair()) {
                    if (ScalarLowering.sequencePairFirst(member)) projectPair(member, call, flow, 0);
                    else reject(member);
                } else followTupleMember(value, call, member, slot(member.getDeclaration()));
            }
            case Tree.IndexExpression index when index.getPrimary() == value && !index.getAssigned() -> {
                if (flow.isPair()) {
                    var position = ScalarLowering.sequencePairIndex(index);
                    if (position < 0) reject(index);
                    else projectPair(index, call, flow, position);
                } else if (boundedStream != null || !(index.getElementOrRange() instanceof Tree.Element)) reject(index);
            }
            case Tree.IsOp test when test.getTerm() == value && !flow.isPair() && supportsGuard(value) -> {}
            case Tree.Nonempty test when test.getTerm() == value && !flow.isPair() && supportsGuard(value) -> {}
            case Tree.SpecifierOrInitializerExpression specifier -> followSpecifier(specifier, call, flow);
            case Tree.ListedArgument argument -> followArgument(argument, call, flow);
            case Tree.SpreadArgument spread when tuples != null && flow == Flow.ORIGINAL
                    && parents.get(spread) instanceof Tree.PositionalArgumentList arguments
                    && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                    && tuples.variadicSpread().test(invocation) -> followVariadicSpread(spread, invocation, call, flow);
            case Tree.SpreadArgument spread when flow == Flow.ORIGINAL && tuples != null
                    && parents.get(spread) instanceof Tree.SequencedArgument arguments
                    && parents.get(arguments) instanceof Tree.Tuple
                    && ScalarLowering.finalTupleSpread(arguments.getPositionalArguments()) -> {}
            case Tree.Return returned -> followReturn(enclosingBody(returned), returned, call, flow);
            case Tree.FunctionArgument lambda when lambda.getExpression() == value && callableTupleResult(lambda, value, flow) -> {}
            case Tree.ExpressionStatement ignored -> {} // The result is discarded.
            case null, default -> {
                if (flow.isPair()) rejectPair(use == null ? value : use);
                else reject(use == null ? value : use);
            }
        }
    }

    private void projectPair(Tree.Term projection, Call call, Flow flow, int position) {
        var projected = pairPosition(flow, position);
        if (projected != null) follow(projection, call, projected);
    }

    private Flow pairPosition(Flow flow, int position) {
        return flow == Flow.PAIR_BOTH ? Flow.ORIGINAL : null;
    }

    private void followTupleMember(Tree.Term value, Call call, Tree.QualifiedMemberExpression member, Declaration slot) {
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()) reject(member);
        else if (tuples.exact().test(value.getTypeModel()) && slot == tuples.rest()) {
            if (!member.getTypeModel().isExactly(member.getUnit().getEmptyType()))
                follow(member, call, Flow.ORIGINAL);
        } else if (!tuples.reads().contains(slot) || slot instanceof Function && directInvocation(member) == null) reject(member);
    }

    private void followSpecifier(Tree.SpecifierOrInitializerExpression specifier, Call call, Flow flow) {
        var use = parents.get(specifier);
        switch (use) {
            case Tree.ForIterator iterator when !flow.isPair() && iterator.getSpecifierExpression() == specifier
                    && parents.get(iterator) instanceof Tree.ForClause -> {}
            case Tree.AttributeDeclaration attribute when boundedStream != null && !flow.isPair()
                    && specifier instanceof Tree.LazySpecifierExpression
                    && boundedStream.getter().test(attribute.getDeclarationModel())
                    && specifier.getExpression().getTypeModel().isSubtypeOf(attribute.getDeclarationModel().getType()) -> {}
            case Tree.AttributeDeclaration attribute
                    when !(specifier instanceof Tree.LazySpecifierExpression) && local(attribute.getDeclarationModel(), flow)
                        && exactStreamTransport(specifier.getExpression(), attribute.getDeclarationModel().getType(), flow) ->
                    followBinding(attribute.getDeclarationModel(), enclosingBody(attribute), call, flow);
            case Tree.Destructure destructure when parents.get(destructure) instanceof Tree.LetStatement let -> {
                var bindings = ScalarLowering.tupleLetBindings(let);
                if (bindings.isEmpty()) reject(destructure);
                else if (flow.isPair()) {
                    for (int index = 0; index < bindings.size(); index++) {
                        var projected = pairPosition(flow, index);
                        if (projected != null)
                            followBinding(bindings.get(index).getDeclarationModel(), enclosingBody(let), call, projected);
                    }
                } else if (tuples == null || flow != Flow.ORIGINAL || !tuples.exact().test(specifier.getExpression().getTypeModel())
                        || tuples.pair().test(specifier.getExpression().getTypeModel())) reject(destructure);
            }
            case Tree.Variable variable when !flow.isPair() && sequenceGuard(variable)
                    && supportsGuard(specifier.getExpression()) -> {
                if (local(variable.getDeclarationModel(), flow))
                    followBinding(variable.getDeclarationModel(), enclosingBody(variable), call, flow);
                else if (tuples == null || !variable.getDeclarationModel().getType().isSubtypeOf(variable.getUnit().getEmptyType()))
                    reject(variable);
            }
            case Tree.Variable variable when tuples != null && flow == Flow.ORIGINAL
                    && parents.get(variable) instanceof Tree.ExistsCondition condition
                    && condition.getVariable() == variable -> {
                var present = ScalarLowering.optionalTuplePresent(specifier.getExpression().getTypeModel(), variable.getUnit());
                if (condition.getNot() || present == null || !variable.getDeclarationModel().getType().isExactly(present)
                        || !local(variable.getDeclarationModel(), flow)) reject(variable);
                else followBinding(variable.getDeclarationModel(), enclosingBody(variable), call, flow);
            }
            case Tree.Variable variable when tuples != null && flow == Flow.ORIGINAL
                    && parents.get(variable) instanceof Tree.ElseClause alternative && alternative.getVariable() == variable
                    && ScalarLowering.optionalTuplePresent(specifier.getExpression().getTypeModel(), variable.getUnit()) != null
                    && variable.getDeclarationModel().getType().isExactly(variable.getUnit().getNullType()) -> {
                // This synthetic complement contains only outer null.
            }
            case Tree.SpecifiedArgument argument -> {
                if (!followDirectArgument(argument, specifier.getExpression(), argument.getParameter(), call, flow))
                    rejectArgument(argument, flow);
            }
            case Tree.MethodDeclaration method -> followReturn(method, specifier, call, flow);
            case Tree.FunctionArgument lambda -> followReturn(lambda, specifier, call, flow);
            case null, default -> {
                if (flow.isPair()) rejectPair(specifier);
                else reject(specifier);
            }
        }
    }

    private boolean supportsGuard(Tree.Term value) {
        return tuples == null || !tuples.exact().test(value.getTypeModel());
    }

    private boolean sequenceGuard(Tree.Variable variable) {
        return switch (parents.get(variable)) {
            case Tree.NonemptyCondition condition -> condition.getVariable() == variable;
            case Tree.IsCondition condition -> condition.getVariable() == variable;
            case Tree.ElseClause alternative -> alternative.getVariable() == variable;
            case null, default -> variable instanceof CustomTree.GuardedVariable;
        };
    }

    private boolean local(Value value, Flow flow) {
        return immutableLocal(value) && transport(value.getType(), flow);
    }

    private boolean transport(Type type, Flow flow) {
        if (flow.isPair() && streamPairs != null) return streamPairs.test(type);
        if (flow.isPair()) return tuples.pair().test(type);
        return (tuples == null ? boundedStream.transport() : tuples.transport()).test(type);
    }

    private boolean exactStreamTransport(Tree.Term source, Type expected, Flow flow) {
        return !exactStreamTransport || flow.isPair() || source.getTypeModel().resolveAliases().isExactly(expected.resolveAliases());
    }

    private boolean immutableLocal(Value value) {
        return !value.isVariable() && !value.isToplevel() && !value.isClassOrInterfaceMember();
    }

    private void followBinding(Declaration binding, Node body, Call call, Flow flow) {
        for (var read : references.getOrDefault(binding, List.of())) {
            var consumer = enclosingBody(read);
            if (consumer == body || consumer instanceof Tree.FunctionArgument && binding instanceof Value value
                    && callableTuple(value.getType(), flow)) follow(read, call, flow);
            else reject(read);
        }
    }

    private boolean callableTuple(Type type, Flow flow) {
        return tuples != null && flow == Flow.ORIGINAL && tuples.callable().test(type);
    }

    private boolean callableTupleResult(Tree.FunctionArgument lambda, Tree.Term expression, Flow flow) {
        var callable = lambda.getTypeModel();
        var result = callable == null ? null : lambda.getUnit().getCallableReturnType(callable);
        return expression != null && callableTuple(result, flow) && expression.getTypeModel().isSubtypeOf(result);
    }

    private void followArgument(Tree.ListedArgument argument, Call caller, Flow flow) {
        if (tuples != null && flow == Flow.ORIGINAL && parents.get(argument) instanceof Tree.SequencedArgument arguments
                && parents.get(arguments) instanceof Tree.SequenceEnumeration stream
                && ScalarLowering.listedPairElement(stream, argument.getExpression())) return;
        if (followDirectArgument(argument, argument.getExpression(), argument.getParameter(), caller, flow)
                || callableTupleArgument(argument, flow)) return;
        rejectArgument(argument, flow);
    }

    private boolean followDirectArgument(Node argument, Tree.Expression expression, Parameter formal, Call caller, Flow flow) {
        var list = parents.get(argument);
        if (!(list instanceof Tree.PositionalArgumentList || list instanceof Tree.NamedArgumentList)
                || !(parents.get(list) instanceof Tree.InvocationExpression invocation)
                || !(invocation.getPrimary() instanceof Tree.BaseMemberExpression member)
                || !(member.getDeclaration() instanceof Function target)
                || formal == null || !target.getFirstParameterList().getParameters().contains(formal)) return false;
        if (boundedStream != null && boundedStream.terminalFunctions().contains(target)) return true;
        if (appliedFunctions.test(target) && member.getTarget() != null
                && member.getTarget().getTypeArgumentList().stream().noneMatch(Type::involvesTypeParameters)) {
            var expected = member.getTarget().getTypedParameter(formal).getFullType();
            // The applied body validates its actual carrier boundaries with this substitution.
            return transport(expected, flow) && expression.getTypeModel().isSubtypeOf(expected);
        }
        if (helper(methods.get(target)) && !recursiveCall(target, caller)
                && formal.getModel() instanceof Value parameter && local(parameter, flow)
                && exactStreamTransport(expression, parameter.getType(), flow)) {
            followBinding(parameter, methods.get(target), new Call(target, invocation, caller), flow);
            return true;
        }
        return false;
    }

    private void rejectArgument(Node argument, Flow flow) {
        if (flow.isPair()) rejectPair(argument);
        else reject(argument);
    }

    private boolean callableTupleArgument(Tree.ListedArgument argument, Flow flow) {
        if (!callableTuple(argument.getExpression().getTypeModel(), flow)
                || !(parents.get(argument) instanceof Tree.PositionalArgumentList arguments)
                || !(parents.get(arguments) instanceof Tree.InvocationExpression invocation)) return false;
        var callee = invocation.getPrimary();
        if (callee instanceof Tree.StaticMemberOrTypeExpression member
                && member.getDeclaration() instanceof Function function && !function.isParameter()) return false;
        var unit = argument.getUnit();
        var callable = callee.getTypeModel();
        if (callable == null || callable.getDeclaration() != unit.getCallableDeclaration() || unit.isCallableVariadic(callable)) return false;
        var inputs = unit.getCallableArgumentTypes(callable);
        int index = arguments.getPositionalArguments().indexOf(argument);
        if (unit.getCallableRequiredParamCount(callable) != inputs.size()
                || inputs.size() != arguments.getPositionalArguments().size() || index < 0) return false;
        var expected = inputs.get(index);
        return callableTuple(expected, flow) && argument.getExpression().getTypeModel().isSubtypeOf(expected);
    }

    private void followVariadicSpread(Tree.SpreadArgument spread, Tree.InvocationExpression invocation, Call caller, Flow flow) {
        var target = (Function)((Tree.BaseMemberExpression)invocation.getPrimary()).getDeclaration();
        var method = methods.get(target);
        var formal = target.getFirstParameterList().getParameters().getLast().getModel();
        if (!helper(method) || recursiveCall(target, caller) || !(formal instanceof Value parameter) || !local(parameter, flow)) {
            reject(spread);
            return;
        }
        // A listed prefix changes positions. The formal's Sequence type controls exact shape checks,
        // and the flow carries the source's transport restrictions through the call.
        followBinding(parameter, method, new Call(target, invocation, caller), flow);
    }

    private boolean recursiveCall(Function target, Call caller) {
        for (var call = caller; call != null; call = call.caller())
            if (call.target() == target) return true;
        return false;
    }

    private Tree.InvocationExpression directInvocation(Tree.StaticMemberOrTypeExpression function) {
        if (parents.get(function) instanceof Tree.InvocationExpression invocation && invocation.getPrimary() == function)
            return invocation;
        return null;
    }

    private void followReturn(Node body, Node site, Call call, Flow flow) {
        var expression = site instanceof Tree.Return returned ? returned.getExpression()
                : ((Tree.SpecifierOrInitializerExpression) site).getExpression();
        if (body instanceof Tree.FunctionArgument lambda) {
            if (callableTupleResult(lambda, expression, flow)) return;
        }
        if (body instanceof Tree.AnyMethod method && expression != null && callableTuple(expression.getTypeModel(), flow)) {
            var payload = ScalarLowering.fixedTupleCursorElement(method.getDeclarationModel().getType(), method.getUnit());
            if (payload != null && expression.getTypeModel().isSubtypeOf(payload)) return;
        }
        if (!(body instanceof Tree.AnyMethod method)) {
            reject(site);
            return;
        }
        var target = method.getDeclarationModel();
        var applied = appliedFunctions.test(target);
        if (!applied && (!helper(method) || !transport(target.getType(), flow))) {
            reject(site);
            return;
        }
        if (!applied && exactStreamTransport && !flow.isPair() && !exactStreamTransport(expression, target.getType(), flow)) {
            reject(site);
            return;
        }
        // A view received as an argument can return only to that same call.
        // A view created within a helper may return from any direct call to it.

        if (call != null && call.target() == target) {

            follow(call.invocation(), call.caller(), flow);
        } else {
            for (var reference : references.getOrDefault(target, List.of())) {
                var invocation = directInvocation(reference);
                if (invocation == null || !(reference instanceof Tree.BaseMemberExpression)) reject(reference);
                else if (applied && !invocation.getTypeModel().involvesTypeParameters()
                        && !transport(invocation.getTypeModel(), flow)) reject(invocation);
                else follow(invocation, null, flow);
            }
        }
    }

    private boolean helper(Tree.AnyMethod method) {
        return method != null && method.getDeclarationModel().isToplevel()
                && method.getTypeParameterList() == null && method.getParameterLists().size() == 1;
    }

    private Node enclosingBody(Node node) {
        for (var parent = parents.get(node); parent != null; parent = parents.get(parent)) {
            if (parent instanceof Tree.AnyMethod || parent instanceof Tree.FunctionArgument
                    || parent instanceof Tree.AttributeGetterDefinition || parent instanceof Tree.ClassBody
                    || parent instanceof Tree.Comprehension) return parent;
        }
        return null;
    }

    private void reject(Node site) {
        if (reported.add(site))
            diagnostics.add(ScalarLowering.diagnostic(sources.get(site), site, Diagnostic.Origin.UNSUPPORTED,
                    boundedStream == null ? "A fixed Tuple requires a supported read, traversal, or direct typed helper"
                            : boundedStream.diagnostic()));
    }

    private void rejectPair(Node site) {
        if (reported.add(site))
            diagnostics.add(ScalarLowering.diagnostic(sources.get(site), site, Diagnostic.Origin.UNSUPPORTED,
                    streamPairs != null ? "A projected-stream Tuple requires a two-name let, immutable local or direct typed helper"
                            : "A sequence-valued Tuple pair requires a positional read, immutable local or direct typed helper"));
    }
}
