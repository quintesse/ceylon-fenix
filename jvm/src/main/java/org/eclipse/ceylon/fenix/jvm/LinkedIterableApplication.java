package org.eclipse.ceylon.fenix.jvm;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Selects the public representation only at shared map sites with a checked Singleton input. */
final class LinkedIterableApplication {
    private final Map<Function, Tree.InvocationExpression> maps = new IdentityHashMap<>();
    private final Set<Class> producers = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Declaration> iterators = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Value> callbacks = Collections.newSetFromMap(new IdentityHashMap<>());

    LinkedIterableApplication(TypecheckResult checked, LinkedIterable iterable, Predicate<Tree.Term> publicSingleton) {
        var anchors = Collections.newSetFromMap(new IdentityHashMap<Function, Boolean>());
        var calls = new IdentityHashMap<Function, Set<Class>>();
        var arguments = new IdentityHashMap<Function, List<Tree.BaseMemberExpression>>();
        var lambdas = Collections.newSetFromMap(new IdentityHashMap<Value, Boolean>());
        var reads = new IdentityHashMap<Declaration, Integer>();
        for (var unit : checked.units()) {
            for (var syntax : unit.compilationUnit().getDeclarations()) {
                if (syntax instanceof Tree.AnyMethod method) {
                    var call = candidate(method, iterable);
                    if (call != null) maps.put(method.getDeclarationModel(), call);
                }
            }
            unit.compilationUnit().visit(new Visitor() {
                @Override public void visit(Tree.AttributeDeclaration attribute) {
                    var model = attribute.getDeclarationModel();
                    var initializer = attribute.getSpecifierOrInitializerExpression();
                    if (!model.isToplevel() && !model.isClassOrInterfaceMember() && !model.isVariable() && initializer != null
                            && !(initializer instanceof Tree.LazySpecifierExpression)
                            && initializer.getExpression().getTerm() instanceof Tree.FunctionArgument
                            && LinkedCallable.OPTIONAL_SIGNATURE.equals(LinkedCallable.signature(model.getType(), model.getUnit(), true)))
                        lambdas.add(model);
                    super.visit(attribute);
                }
                @Override public void visit(Tree.BaseMemberExpression member) {
                    reads.merge(member.getDeclaration(), 1, Integer::sum);
                    super.visit(member);
                }
                @Override public void visit(Tree.InvocationExpression call) {
                    super.visit(call);
                    if (!(call.getPrimary() instanceof Tree.BaseMemberExpression member)
                            || !(member.getDeclaration() instanceof Function method)
                            || call.getPositionalArgumentList() == null) return;
                    for (var argument : call.getPositionalArgumentList().getPositionalArguments()) {
                        if (!(argument instanceof Tree.ListedArgument supplied) || argument.getParameter() == null
                                || method.getFirstParameterList() == null
                                || method.getFirstParameterList().getParameters().size() != 2) continue;
                        var parameters = method.getFirstParameterList().getParameters();
                        var operand = supplied.getExpression();
                        if (argument.getParameter() == parameters.getFirst()) {
                            var actual = operand.getTypeModel();
                            if (publicSingleton.test(operand)) anchors.add(method);
                            if (iterable.sourceProducer(actual) != null)
                                calls.computeIfAbsent(method, unused -> Collections.newSetFromMap(new IdentityHashMap<>()))
                                        .add((Class) actual.resolveAliases().getDeclaration());
                        } else if (argument.getParameter() == parameters.getLast()
                                && operand.getTerm() instanceof Tree.BaseMemberExpression read) {
                            arguments.computeIfAbsent(method, unused -> new java.util.ArrayList<>()).add(read);
                        }
                    }
                }
            });
        }
        maps.keySet().retainAll(anchors);
        maps.keySet().forEach(map -> producers.addAll(calls.getOrDefault(map, Set.of())));
        var callbackUses = new IdentityHashMap<Declaration, Integer>();
        maps.keySet().forEach(map -> arguments.getOrDefault(map, List.of()).forEach(read ->
                callbackUses.merge(read.getDeclaration(), 1, Integer::sum)));
        for (var lambda : lambdas)
            if (reads.containsKey(lambda) && reads.get(lambda).equals(callbackUses.get(lambda))) callbacks.add(lambda);
        for (var owner : producers) {
            var inherited = owner.getType().getTypedReference(iterable.iterator, List.of()).getType();
            if (owner.getDirectMember(iterable.iterator.getName(), null, false) instanceof Function iterator
                    && iterator.getRefinedDeclaration() == iterable.iterator && iterator.getType().isExactly(inherited))
                iterators.add(iterator);
        }
    }

    private static Tree.InvocationExpression candidate(Tree.AnyMethod syntax, LinkedIterable iterable) {
        var method = syntax.getDeclarationModel();
        var parameters = method.getFirstParameterList();
        if (!method.isToplevel() || !method.getTypeParameters().isEmpty()
                || method.getParameterLists().size() != 1 || parameters.getParameters().size() != 2
                || parameters.getParameters().stream().anyMatch(parameter -> parameter.isDefaulted() || parameter.isSequenced())
                || !LinkedIterable.INTEGER.equals(iterable.carrier(method.getType()))
                || !LinkedIterable.OPTIONAL.equals(iterable.carrier(parameters.getParameters().getFirst().getType()))
                || !LinkedCallable.OPTIONAL_SIGNATURE.equals(LinkedCallable.signature(
                        parameters.getParameters().getLast().getModel().getTypedReference().getFullType(), method.getUnit(), true)))
            return null;
        var body = switch (syntax) {
            case Tree.MethodDeclaration declared when declared.getSpecifierExpression() != null ->
                    declared.getSpecifierExpression().getExpression();
            case Tree.MethodDefinition defined when defined.getBlock().getStatements().size() == 1
                    && defined.getBlock().getStatements().getFirst() instanceof Tree.Return returned ->
                    returned.getExpression();
            default -> null;
        };
        return body != null && body.getTerm() instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && iterable.slot(member, iterable.map) && iterable.integerMap(call, member)
                && member.getPrimary() instanceof Tree.BaseMemberExpression receiver
                && receiver.getDeclaration() == parameters.getParameters().getFirst().getModel() ? call : null;
    }

    boolean result(Declaration declaration) { return maps.containsKey(declaration); }
    boolean map(Tree.InvocationExpression call) { return maps.containsValue(call); }
    boolean producer(Declaration declaration) { return producers.contains(declaration); }
    boolean iterator(Declaration declaration) { return iterators.contains(declaration); }
    boolean callback(Declaration declaration) { return callbacks.contains(declaration); }

    ScalarIr.Kind parameter(Declaration declaration) {
        if (!maps.containsKey(declaration.getContainer())) return null;
        var parameters = ((Function) declaration.getContainer()).getFirstParameterList().getParameters();
        if (declaration == parameters.getFirst().getModel()) return LinkedIterable.OPTIONAL;
        return declaration == parameters.getLast().getModel() ? LinkedCallable.OPTIONAL_SIGNATURE : null;
    }
}
