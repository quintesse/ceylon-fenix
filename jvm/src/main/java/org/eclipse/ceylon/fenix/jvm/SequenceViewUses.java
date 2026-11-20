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
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Proves bounded uses of sequence views and the private integer range carrier. */
final class SequenceViewUses {
    private final Predicate<Declaration> tails;
    private final Predicate<Declaration> sublists;
    private final Declaration reversed;
    private final Set<Declaration> reads;
    private final Declaration sequence;
    private final Map<Declaration, Declaration> slots;
    private final Predicate<Type> sequenceType;
    private final Predicate<Type> iterableType;
    private final List<Diagnostic> diagnostics;
    private final Predicate<Declaration> rangeIterator;
    private final Predicate<Declaration> rangeRead;
    private final Predicate<Type> optionalRange;
    private final Predicate<Type> expandedRange;
    private final Map<Node, Node> parents = new IdentityHashMap<>();
    private final Map<Node, String> sources = new IdentityHashMap<>();
    private final Map<Declaration, List<Tree.StaticMemberOrTypeExpression>> references = new IdentityHashMap<>();
    private final Map<Function, Tree.AnyMethod> methods = new IdentityHashMap<>();
    private final List<Tree.Term> producers = new ArrayList<>();
    private final Set<Node> reported = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Use> visited = new HashSet<>();
    private final Set<Use> active = new HashSet<>();

    private record Call(Function target, Tree.InvocationExpression invocation, Call caller) {}
    private record Use(Tree.Term term, Call call) {}

    SequenceViewUses(Predicate<Declaration> tails, Predicate<Declaration> sublists,
                     Declaration reversed, Set<Declaration> reads,
                     Declaration sequence, Map<Declaration, Declaration> slots,
                     Predicate<Type> sequenceType, Predicate<Type> iterableType, List<Diagnostic> diagnostics) {
        this(tails, sublists, reversed, reads, sequence, slots, sequenceType, iterableType, diagnostics, null, null, t -> false, t -> false);
    }

    SequenceViewUses(Predicate<Declaration> rangeRead, Predicate<Declaration> rangeIterator, Predicate<Type> rangeType,
                     Predicate<Type> optionalRange, Predicate<Type> expandedRange,
                     List<Diagnostic> diagnostics) {
        this(d -> false, d -> false, null, Set.of(), null, Map.of(), rangeType, t -> false, diagnostics,
                rangeIterator, rangeRead, optionalRange, expandedRange);
    }

    private SequenceViewUses(Predicate<Declaration> tails, Predicate<Declaration> sublists,
                             Declaration reversed, Set<Declaration> reads,
                             Declaration sequence, Map<Declaration, Declaration> slots,
                             Predicate<Type> sequenceType, Predicate<Type> iterableType,
                             List<Diagnostic> diagnostics, Predicate<Declaration> rangeIterator,
                             Predicate<Declaration> rangeRead, Predicate<Type> optionalRange,
                             Predicate<Type> expandedRange) {
        this.tails = tails;
        this.sublists = sublists;
        this.reversed = reversed;
        this.reads = reads;
        this.sequence = sequence;
        this.slots = slots;
        this.sequenceType = sequenceType;
        this.iterableType = iterableType;
        this.diagnostics = diagnostics;
        this.rangeIterator = rangeIterator;
        this.rangeRead = rangeRead;
        this.optionalRange = optionalRange;
        this.expandedRange = expandedRange;
    }

    void check(List<CheckedUnit> units) {
        check(units, List.of());
    }

    void check(List<CheckedUnit> units, List<? extends Tree.Term> roots) {
        producers.addAll(roots);
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            private Node parent;

            @Override public void visit(Tree.AnnotationList node) {}

            @Override public void visitAny(Node node) {
                parents.put(node, parent);
                sources.put(node, unit.sourceName());
                if (node instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() != null) {
                    var declaration = member.getDeclaration();
                    references.computeIfAbsent(declaration, ignored -> new ArrayList<>()).add(member);
                    if (tails.test(slot(declaration))) producers.add(member);
                    if (slot(declaration) == reversed && !member.getTypeModel().isExactly(member.getUnit().getEmptyType()))
                        producers.add(member);
                    if (sublists.test(slot(declaration))) {
                        var invocation = directInvocation(member);
                        if (invocation == null) reject(member);
                        else producers.add(invocation);
                    }
                }
                if (node instanceof Tree.AnyMethod method && method.getDeclarationModel().isToplevel())
                    methods.put(method.getDeclarationModel(), method);
                var outer = parent;
                parent = node;
                super.visitAny(node);
                parent = outer;
            }
        });
        for (var producer : producers) follow(producer, null);
    }

    private Declaration slot(Declaration declaration) {
        return slots.getOrDefault(declaration, declaration);
    }

    private void follow(Tree.Term value, Call call) {
        var use = new Use(value, call);
        if (active.contains(use)) {
            reject(value);
            return;
        }
        if (!visited.add(use)) return;
        active.add(use);
        try {
            followUse(value, call);
        } finally {
            active.remove(use);
        }
    }

    private void followUse(Tree.Term value, Call call) {
        var use = parents.get(value);
        switch (use) {
            case Tree.Expression expression -> follow(expression, call);
            case Tree.QualifiedMemberExpression member when member.getPrimary() == value -> {
                var slot = slot(member.getDeclaration());
                if (rangeIterator != null) {
                    if (rangeIterator.test(slot)) {
                        if (directInvocation(member) == null) reject(member);
                    } else if (!rangeRead.test(slot)) reject(member);
                } else if (slot == sequence) {
                    var invocation = directInvocation(member);
                    if (invocation == null) reject(member);
                    else follow(invocation, call);
                } else if (!reads.contains(slot) && slot != reversed && !tails.test(slot) && !sublists.test(slot)) reject(member);
                // Reversal, tails and sublists are checked separately as view producers.
            }
            case Tree.IndexExpression index when index.getPrimary() == value
                    && !index.getAssigned() && rangeIterator == null -> {}
            case Tree.IsOp test when test.getTerm() == value && supportsGuard(value) -> {}
            case Tree.Nonempty test when test.getTerm() == value && supportsGuard(value) -> {}
            case Tree.SpecifierOrInitializerExpression specifier -> followSpecifier(specifier, call);
            case Tree.ListedArgument argument -> followArgument(argument, call);
            case Tree.Return returned -> followReturn(enclosingBody(returned), returned, call);
            case Tree.ExpressionStatement ignored -> {} // The result is discarded.
            case null, default -> reject(use == null ? value : use);
        }
    }

    private void followSpecifier(Tree.SpecifierOrInitializerExpression specifier, Call call) {
        var use = parents.get(specifier);
        switch (use) {
            case Tree.ForIterator iterator when iterator.getSpecifierExpression() == specifier
                    && (rangeIterator == null || parents.get(iterator) instanceof Tree.ForClause) -> {}
            case Tree.AttributeDeclaration attribute
                    when !(specifier instanceof Tree.LazySpecifierExpression) && local(attribute.getDeclarationModel()) ->
                    followBinding(attribute.getDeclarationModel(), enclosingBody(attribute), call);
            case Tree.Variable variable when sequenceGuard(variable) && supportsGuard(specifier.getExpression()) -> {
                if (local(variable.getDeclarationModel()) || expandedLocal(variable.getDeclarationModel()))
                    followBinding(variable.getDeclarationModel(), enclosingBody(variable), call);
                // The exact Empty case contains no range-backed value.
                else if (!optionalRange.test(specifier.getExpression().getTypeModel())
                        || !variable.getDeclarationModel().getType().isSubtypeOf(variable.getUnit().getEmptyType())) reject(variable);
            }
            case Tree.MethodDeclaration method -> followReturn(method, specifier, call);
            case null, default -> reject(specifier);
        }
    }

    private boolean supportsGuard(Tree.Term value) {
        return rangeIterator == null || optionalRange.test(value.getTypeModel());
    }

    private boolean sequenceGuard(Tree.Variable variable) {
        return switch (parents.get(variable)) {
            case Tree.NonemptyCondition condition -> condition.getVariable() == variable;
            case Tree.IsCondition condition -> condition.getVariable() == variable;
            case Tree.ElseClause alternative -> alternative.getVariable() == variable;
            case null, default -> variable instanceof CustomTree.GuardedVariable;
        };
    }

    private boolean local(Value value) {
        return immutableLocal(value)
                && (sequenceType.test(value.getType()) || iterableType.test(value.getType()));
    }

    private boolean expandedLocal(Value value) {
        return immutableLocal(value) && expandedRange.test(value.getType());
    }

    private boolean immutableLocal(Value value) {
        return !value.isVariable() && !value.isToplevel() && !value.isClassOrInterfaceMember();
    }

    private void followBinding(Declaration binding, Node body, Call call) {
        for (var read : references.getOrDefault(binding, List.of())) {
            if (enclosingBody(read) == body) follow(read, call);
            else reject(read);
        }
    }

    private void followArgument(Tree.ListedArgument argument, Call caller) {
        if (parents.get(argument) instanceof Tree.PositionalArgumentList arguments
                && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() instanceof Function target && helper(methods.get(target))
                && !recursiveCall(target, caller)) {
            int index = arguments.getPositionalArguments().indexOf(argument);
            var parameters = target.getFirstParameterList().getParameters();
            if (index >= 0 && index < parameters.size() && parameters.get(index).getModel() instanceof Value parameter
                    && local(parameter)) {
                followBinding(parameter, methods.get(target), new Call(target, invocation, caller));
                return;
            }
        }
        reject(argument);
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

    private void followReturn(Node body, Node site, Call call) {
        if (!(body instanceof Tree.AnyMethod method) || !helper(method)
                || !sequenceType.test(method.getDeclarationModel().getType())) {
            reject(site);
            return;
        }
        var target = method.getDeclarationModel();
        // A view received as an argument can return only to that same call.
        // A view created within a helper may return from any direct call to it.
        if (call != null && call.target() == target) {
            follow(call.invocation(), call.caller());
        } else {
            for (var reference : references.getOrDefault(target, List.of())) {
                var invocation = directInvocation(reference);
                if (invocation == null || !(reference instanceof Tree.BaseMemberExpression)) reject(reference);
                else follow(invocation, null);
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
                    rangeIterator == null ? "A sequence view requires a supported read, traversal, or direct typed helper"
                            : "An integer Range requires first, last, direct iterator(), traversal, or a direct typed helper"));
    }
}
