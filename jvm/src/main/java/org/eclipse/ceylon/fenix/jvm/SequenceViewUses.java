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

/** Proves bounded uses of the physical sequence owners introduced by view-producing slots. */
final class SequenceViewUses {
    private final Predicate<Declaration> tails;
    private final Predicate<Declaration> sublists;
    private final Declaration reversed;
    private final Set<Declaration> coreReads;
    private final Set<Declaration> navigationReads;
    private final Declaration sequence;
    private final Map<Declaration, Declaration> slots;
    private final Predicate<Type> sequenceType;
    private final List<Diagnostic> diagnostics;
    private final Map<Node, Node> parents = new IdentityHashMap<>();
    private final Map<Node, String> sources = new IdentityHashMap<>();
    private final Map<Declaration, List<Tree.StaticMemberOrTypeExpression>> references = new IdentityHashMap<>();
    private final Map<Function, Tree.AnyMethod> methods = new IdentityHashMap<>();
    private final List<Use> producers = new ArrayList<>();
    private final Set<Node> reported = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Use> visited = new HashSet<>();
    private final Set<Use> active = new HashSet<>();

    private record Call(Function target, Tree.InvocationExpression invocation, Call caller) {}
    private enum View { SUBSEQUENCE, REVERSE }
    private record Use(Tree.Term term, Call call, View view) {}

    SequenceViewUses(Predicate<Declaration> tails, Predicate<Declaration> sublists,
                     Declaration reversed, Set<Declaration> coreReads, Set<Declaration> navigationReads,
                     Declaration sequence, Map<Declaration, Declaration> slots,
                     Predicate<Type> sequenceType, List<Diagnostic> diagnostics) {
        this.tails = tails;
        this.sublists = sublists;
        this.reversed = reversed;
        this.coreReads = coreReads;
        this.navigationReads = navigationReads;
        this.sequence = sequence;
        this.slots = slots;
        this.sequenceType = sequenceType;
        this.diagnostics = diagnostics;
    }

    void check(List<CheckedUnit> units) {
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            private Node parent;

            @Override public void visit(Tree.AnnotationList node) {}

            @Override public void visitAny(Node node) {
                parents.put(node, parent);
                sources.put(node, unit.sourceName());
                if (node instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() != null) {
                    var declaration = member.getDeclaration();
                    references.computeIfAbsent(declaration, ignored -> new ArrayList<>()).add(member);
                    if (tails.test(slot(declaration))) producers.add(new Use(member, null, View.SUBSEQUENCE));
                    if (slot(declaration) == reversed && !member.getTypeModel().isExactly(member.getUnit().getEmptyType()))
                        producers.add(new Use(member, null, View.REVERSE));
                    if (sublists.test(slot(declaration))) {
                        var invocation = directInvocation(member);
                        if (invocation == null) reject(member);
                        else producers.add(new Use(invocation, null, View.SUBSEQUENCE));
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
        for (var producer : producers) follow(producer.term(), producer.call(), producer.view());
    }

    private Declaration slot(Declaration declaration) {
        return slots.getOrDefault(declaration, declaration);
    }

    private void follow(Tree.Term value, Call call, View view) {
        var use = new Use(value, call, view);
        if (active.contains(use)) {
            reject(value);
            return;
        }
        if (!visited.add(use)) return;
        active.add(use);
        try {
            followUse(value, call, view);
        } finally {
            active.remove(use);
        }
    }

    private void followUse(Tree.Term value, Call call, View view) {
        var use = parents.get(value);
        switch (use) {
            case Tree.Expression expression -> follow(expression, call, view);
            case Tree.QualifiedMemberExpression member when member.getPrimary() == value -> {
                var slot = slot(member.getDeclaration());
                if (slot == reversed) follow(member, call, View.REVERSE);
                else if (view == View.SUBSEQUENCE && tails.test(slot)) follow(member, call, view);
                else if (slot == sequence) {
                    var invocation = directInvocation(member);
                    if (invocation == null) reject(member);
                    else follow(invocation, call, view);
                } else if (!coreReads.contains(slot)
                        && !(view == View.SUBSEQUENCE && (navigationReads.contains(slot) || sublists.test(slot)))) reject(member);
            }
            case Tree.IndexExpression index when index.getPrimary() == value
                    && !index.getAssigned() && (view == View.SUBSEQUENCE || index.getElementOrRange() instanceof Tree.Element) -> {}
            case Tree.IsOp test when test.getTerm() == value -> {}
            case Tree.Nonempty test when test.getTerm() == value -> {}
            case Tree.SpecifierOrInitializerExpression specifier -> followSpecifier(specifier, call, view);
            case Tree.ListedArgument argument -> followArgument(argument, call, view);
            case Tree.Return returned -> followReturn(enclosingBody(returned), returned, call, view);
            case Tree.ExpressionStatement ignored -> {} // The result is discarded.
            case null, default -> reject(use == null ? value : use);
        }
    }

    private void followSpecifier(Tree.SpecifierOrInitializerExpression specifier, Call call, View view) {
        var use = parents.get(specifier);
        switch (use) {
            case Tree.ForIterator iterator when iterator.getSpecifierExpression() == specifier -> {}
            case Tree.AttributeDeclaration attribute
                    when !(specifier instanceof Tree.LazySpecifierExpression) && local(attribute.getDeclarationModel()) ->
                    followBinding(attribute.getDeclarationModel(), enclosingBody(attribute), call, view);
            case Tree.Variable variable when local(variable.getDeclarationModel()) && sequenceGuard(variable) ->
                    followBinding(variable.getDeclarationModel(), enclosingBody(variable), call, view);
            case Tree.MethodDeclaration method -> followReturn(method, specifier, call, view);
            case null, default -> reject(specifier);
        }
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
        return !value.isVariable() && !value.isToplevel() && !value.isClassOrInterfaceMember()
                && sequenceType.test(value.getType());
    }

    private void followBinding(Declaration binding, Node body, Call call, View view) {
        for (var read : references.getOrDefault(binding, List.of())) {
            if (enclosingBody(read) == body) follow(read, call, view);
            else reject(read);
        }
    }

    private void followArgument(Tree.ListedArgument argument, Call caller, View view) {
        if (parents.get(argument) instanceof Tree.PositionalArgumentList arguments
                && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() instanceof Function target && helper(methods.get(target))
                && !recursiveCall(target, caller)) {
            int index = arguments.getPositionalArguments().indexOf(argument);
            var parameters = target.getFirstParameterList().getParameters();
            if (index >= 0 && index < parameters.size() && parameters.get(index).getModel() instanceof Value parameter
                    && local(parameter)) {
                followBinding(parameter, methods.get(target), new Call(target, invocation, caller), view);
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

    private void followReturn(Node body, Node site, Call call, View view) {
        if (!(body instanceof Tree.AnyMethod method) || !helper(method)
                || !sequenceType.test(method.getDeclarationModel().getType())) {
            reject(site);
            return;
        }
        var target = method.getDeclarationModel();
        // A view received as an argument can return only to that same call.
        // A view created within a helper may return from any direct call to it.
        if (call != null && call.target() == target) {
            follow(call.invocation(), call.caller(), view);
        } else {
            for (var reference : references.getOrDefault(target, List.of())) {
                var invocation = directInvocation(reference);
                if (invocation == null || !(reference instanceof Tree.BaseMemberExpression)) reject(reference);
                else follow(invocation, null, view);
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
                    "A sequence view requires a supported read, traversal, or direct typed sequence helper"));
    }
}
