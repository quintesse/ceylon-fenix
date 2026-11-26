package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Exact standalone source implementations of the two public Float stream owners. */
final class LinkedFloatStreams {
    private final Map<Declaration, ScalarIr.Reference> parents = new IdentityHashMap<>();
    private final Map<Declaration, ScalarIr.Kind> results = new IdentityHashMap<>();
    private final Set<Declaration> publicBindings = identities();
    private final Map<Declaration, Tree.Term> callableInitializers = new IdentityHashMap<>();
    private final Set<Tree.SequenceEnumeration> publicListings = Collections.newSetFromMap(new IdentityHashMap<>());

    LinkedFloatStreams(List<CheckedUnit> units, LinkedIterable iterable, LinkedFloatAbsence absence) {
        var producers = identities();
        var cursors = identities();
        for (var unit : units) {
            for (var declaration : unit.compilationUnit().getDeclarations()) {
                if (!(declaration instanceof Tree.ClassDefinition syntax)) continue;
                var model = syntax.getDeclarationModel();
                if (LinkedIterable.floatTransport(iterable.carrier(model.getType().getSupertype(iterable.owner))))
                    producers.add(model);
                var cursor = model.getType().getSupertype(syntax.getUnit().getIteratorDeclaration());
                if (exactCursor(cursor, syntax.getUnit())) cursors.add(model);
                if (model.isAbstract() || !model.getTypeParameters().isEmpty() || model.getSatisfiedTypes().size() != 1)
                    continue;
                var applied = model.getSatisfiedTypes().getFirst().resolveAliases();
                var carrier = iterable.carrier(applied);
                if (LinkedIterable.floatTransport(carrier)) {
                    select(model, applied, iterable.iterator, carrier, LinkedSingleton.Numeric.FLOAT.cursor);
                } else if (exactCursor(applied, syntax.getUnit())) {
                    var next = (Function) syntax.getUnit().getIteratorDeclaration().getDirectMember("next", null, false);
                    var floats = LinkedSingleton.Numeric.FLOAT;
                    select(model, applied, next, floats.cursor, floats.next);
                }
            }
        }
        var sources = new IdentityHashMap<Declaration, List<Tree.Term>>();
        var demand = new ArrayList<Tree.Term>();
        var privateInputs = new ArrayList<Tree.Term>();
        var privateFormals = identities();
        collectTransfers(units, iterable, absence, producers, sources, demand, privateInputs, privateFormals);
        reservePrivateDefaults(units, iterable, privateInputs);

        var publicRoots = identities();
        var privateRoots = identities();
        follow(demand, producers, sources, publicRoots, publicBindings, publicListings);
        var privateBindings = identities();
        var privateListings = Collections.<Tree.SequenceEnumeration>newSetFromMap(new IdentityHashMap<>());
        var sourceOwners = identities();
        sourceOwners.addAll(producers);
        sourceOwners.addAll(cursors);
        follow(privateInputs, sourceOwners, sources, privateRoots, privateBindings, privateListings);
        publicBindings.removeAll(privateBindings);
        publicListings.removeAll(privateListings);
        reservePrivateComponents(units, iterable, producers, cursors, publicRoots, privateRoots, privateFormals);
    }

    private void collectTransfers(List<CheckedUnit> units, LinkedIterable iterable, LinkedFloatAbsence absence, Set<Declaration> producers,
            Map<Declaration, List<Tree.Term>> sources, List<Tree.Term> demand, List<Tree.Term> privateInputs,
            Set<Declaration> privateFormals) {
        var indirectCalls = new ArrayList<Tree.InvocationExpression>();
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.InvocationExpression call) {
                if (LinkedFloatAggregates.target(call, true) != null || FloatExtremaRuntimeProduct.target(call, true) != null
                        || absence.streamCall(call)) {
                    var input = CheckedArguments.single(call);
                    if (input == null && absence.streamCall(call)) input = CheckedArguments.singleListed(call);
                    if (input != null && (streamInput(input, iterable, producers) || absence.openStream(input.getTypeModel()) != null))
                        demand.add(input);
                }
                var primary = ungroup(call.getPrimary());
                if (primary instanceof Tree.BaseMemberExpression read && read.getDeclaration() instanceof Value
                        || primary != call.getPrimary() && LinkedFloatCallables.streamInput(primary) != null)
                    indirectCalls.add(call);
                var array = LinkedFloatArray.constructor(call);
                if (array != null && !array.sized()) {
                    var inputs = CheckedArguments.written(call, array.formals());
                    if (inputs != null) inputs.values().stream()
                            .filter(input -> streamInput(input, iterable, producers)).forEach(demand::add);
                }
                super.visit(call);
            }

            @Override public void visit(Tree.AttributeDeclaration attribute) {
                var initializer = attribute.getSpecifierOrInitializerExpression();
                var binding = attribute.getDeclarationModel();
                if (initializer != null) {
                    var value = initializer.getExpression();
                    transfer(binding, binding.getType(), value);
                    if (!binding.isVariable() && binding.getType().getDeclaration() == attribute.getUnit().getCallableDeclaration()
                            && binding.getType().isExactly(value.getTypeModel())) callableInitializers.put(binding, value);
                    if (binding.isClassOrInterfaceMember() && exactCursor(binding.getType(), attribute.getUnit())) {
                        privateFormals.add(binding);
                        privateInputs.add(value);
                    }
                }
                super.visit(attribute);
            }

            @Override public void visit(Tree.MethodDeclaration method) {
                var model = method.getDeclarationModel();
                if (method.getSpecifierExpression() != null)
                    transfer(model, model.getType(), method.getSpecifierExpression().getExpression());
                super.visit(method);
            }

            @Override public void visit(Tree.Return returned) {
                if (returned.getDeclaration() instanceof TypedDeclaration model && returned.getExpression() != null)
                    transfer(model, model.getType(), returned.getExpression());
                super.visit(returned);
            }

            @Override public void visit(Tree.ValueParameterDeclaration parameter) {
                var formal = parameter.getParameterModel();
                if (formal != null && exactCursor(formal.getType(), parameter.getUnit()))
                    privateFormals.add(formal.getModel());
                super.visit(parameter);
            }

            @Override public void visit(Tree.ListedArgument argument) {
                argument(argument.getParameter(), argument.getExpression());
                super.visit(argument);
            }

            @Override public void visit(Tree.SpecifiedArgument argument) {
                argument(argument.getParameter(), argument.getSpecifierExpression().getExpression());
                super.visit(argument);
            }

            private void argument(Parameter formal, Tree.Term value) {
                if (formal == null) return;
                transfer(formal.getModel(), formal.getType(), value);
                if (exactCursor(formal.getType(), value.getUnit())) {
                    privateFormals.add(formal.getModel());
                    privateInputs.add(value);
                }
            }

            private void transfer(Declaration destination, Type expected, Tree.Term value) {
                if (value == null || expected == null || value.getTypeModel() == null) return;
                var target = iterable.carrier(expected);
                if (LinkedIterable.floatTransport(target) || absence.openStream(expected) != null || exactCursor(expected, value.getUnit()))
                    sources.computeIfAbsent(destination, unused -> new ArrayList<>()).add(value);
                if (!LinkedIterable.floatTransport(target)) return;
                var source = value.getTypeModel();
                if (LinkedFloatArray.exact(source, value.getUnit()) || LinkedFloatIndex.receiver(source, value.getUnit())) {
                    publicBindings.add(destination);
                    demand.add(value);
                }
            }
        }.setExceptionHandler((failure, site) -> {
            throw new IllegalStateException("Checked Float stream demand selection failed", failure);
        }));
        for (var call : indirectCalls) {
            if (!streamCallable(call.getPrimary())) continue;
            var input = CheckedArguments.singleListed(call);
            if (input != null && streamInput(input, iterable, producers)) demand.add(input);
        }
    }

    boolean streamCallable(Tree.Term term) {
        term = ungroup(term);
        if (!(term instanceof Tree.BaseMemberExpression read) || !callableInitializers.containsKey(read.getDeclaration()))
            return LinkedFloatCallables.streamInput(term) != null;
        var visited = identities();
        while (term instanceof Tree.BaseMemberExpression member && visited.add(member.getDeclaration())) {
            var initializer = callableInitializers.get(member.getDeclaration());
            if (initializer == null) break;
            term = ungroup(initializer);
        }
        return LinkedFloatCallables.streamInput(term) != null;
    }

    private static boolean streamInput(Tree.Term input, LinkedIterable iterable, Set<Declaration> producers) {
        var type = input.getTypeModel();
        return type != null && (LinkedIterable.floatTransport(iterable.carrier(type))
                || producers.contains(type.resolveAliases().getDeclaration()));
    }

    private static void follow(List<Tree.Term> terms, Set<Declaration> owners,
            Map<Declaration, List<Tree.Term>> sources, Set<Declaration> found, Set<Declaration> bindings,
            Set<Tree.SequenceEnumeration> listings) {
        var pending = new ArrayDeque<>(terms);
        var visited = Collections.<Tree.Term>newSetFromMap(new IdentityHashMap<>());
        var followed = identities();
        while (!pending.isEmpty()) {
            var term = ungroup(pending.removeFirst());
            if (!visited.add(term)) continue;
            var type = term.getTypeModel();
            if (type != null && owners.contains(type.resolveAliases().getDeclaration()))
                found.add(type.resolveAliases().getDeclaration());
            if (term instanceof Tree.SequenceEnumeration sequence
                    && LinkedFloatArray.listed(sequence.getSequencedArgument(), sequence.getUnit()) != null)
                listings.add(sequence);
            var binding = binding(term);
            if (binding != null && followed.add(binding)) {
                bindings.add(binding);
                pending.addAll(sources.getOrDefault(binding, List.of()));
            }
            if (term instanceof Tree.IfExpression choice) {
                pending.add(choice.getIfClause().getExpression());
                pending.add(choice.getElseClause().getExpression());
            }
        }
    }

    private static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression expression) term = expression.getTerm();
        return term;
    }

    private static Declaration binding(Node site) {
        if (site instanceof Tree.Expression expression) site = ungroup(expression);
        if (site instanceof Tree.InvocationExpression call) site = call.getPrimary();
        if (site instanceof Tree.StaticMemberOrTypeExpression member) return member.getDeclaration();
        if (site instanceof Tree.Declaration declaration) return declaration.getDeclarationModel();
        if (site instanceof Tree.Return returned) return returned.getDeclaration();
        return null;
    }

    private void reservePrivateDefaults(List<CheckedUnit> units, LinkedIterable iterable, List<Tree.Term> privateInputs) {
        var index = iterable.owner.getDirectMember("getFromFirst", null, false);
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            @Override public void visit(Tree.QualifiedMemberExpression member) {
                var receiver = member.getPrimary();
                if (reserve(receiver.getTypeModel(), member.getDeclaration())
                        && LinkedIterable.floatTransport(iterable.carrier(receiver.getTypeModel()))) privateInputs.add(receiver);
                super.visit(member);
            }

            @Override public void visit(Tree.BaseMemberExpression member) {
                var owner = ModelUtil.getContainingClassOrInterface(member.getScope());
                if (owner != null) reserve(owner.getType(), member.getDeclaration());
                super.visit(member);
            }

            private boolean reserve(Type receiver, Declaration member) {
                if (receiver == null || member == null) return false;
                var slot = member.getRefinedDeclaration();
                if (slot == iterable.iterator || slot == index || slot.getContainer() != iterable.owner) return false;
                var owner = receiver.resolveAliases().getDeclaration();
                if (LinkedIterable.floatTransport(parent(owner))) parents.remove(owner);
                return true;
            }
        }.setExceptionHandler((failure, site) -> {
            throw new IllegalStateException("Private Float stream selection failed", failure);
        }));
    }

    private void reservePrivateComponents(List<CheckedUnit> units, LinkedIterable iterable,
            Set<Declaration> producers, Set<Declaration> cursors, Set<Declaration> publicRoots,
            Set<Declaration> privateRoots, Set<Declaration> privateFormals) {
        var bodies = new IdentityHashMap<Declaration, Tree.AnyMethod>();
        var helpers = identities();
        for (var unit : units) {
            for (var declaration : unit.compilationUnit().getDeclarations()) {
                if (declaration instanceof Tree.AnyMethod method) registerPrivateHelper(method, bodies, helpers);
                if (!(declaration instanceof Tree.ClassDefinition type)) continue;
                var owner = type.getDeclarationModel();
                for (var member : type.getClassBody().getStatements()) {
                    if (!(member instanceof Tree.AnyMethod method)) continue;
                    if (producers.contains(owner) && method.getDeclarationModel().getRefinedDeclaration() == iterable.iterator)
                        bodies.put(owner, method);
                    else registerPrivateHelper(method, bodies, helpers);
                }
            }
        }
        var dependencies = new IdentityHashMap<Declaration, Set<Declaration>>();
        bodies.forEach((owner, method) -> method.visit(new Visitor() {
            @Override public void visitAny(Node node) {
                if (node instanceof Tree.Term term && term.getTypeModel() != null) {
                    var model = term.getTypeModel().resolveAliases().getDeclaration();
                    if (cursors.contains(model)) connect(owner, model);
                }
                super.visitAny(node);
            }

            @Override public void visit(Tree.StaticMemberOrTypeExpression member) {
                if (helpers.contains(member.getDeclaration()) || privateFormals.contains(member.getDeclaration()))
                    connect(owner, member.getDeclaration());
                super.visit(member);
            }

            private void connect(Declaration left, Declaration right) {
                dependencies.computeIfAbsent(left, unused -> identities()).add(right);
                dependencies.computeIfAbsent(right, unused -> identities()).add(left);
            }
        }.setExceptionHandler((failure, site) -> {
            throw new IllegalStateException("Private Float cursor dependency selection failed", failure);
        })));
        // Producer and cursor method signatures must agree across the component.
        // Direct helpers typed as Iterator<Float> already have a private app ABI.
        dependencies.keySet().stream().filter(type -> !parents.containsKey(type)).forEach(privateRoots::add);
        parents.keySet().retainAll(connected(publicRoots, dependencies));
        parents.keySet().removeAll(connected(privateRoots, dependencies));
    }

    private static Set<Declaration> connected(Set<Declaration> roots, Map<Declaration, Set<Declaration>> dependencies) {
        var pending = new ArrayDeque<>(roots);
        var reached = identities();
        while (!pending.isEmpty()) {
            var type = pending.removeFirst();
            if (reached.add(type)) pending.addAll(dependencies.getOrDefault(type, Set.of()));
        }
        return reached;
    }

    private static void registerPrivateHelper(Tree.AnyMethod method, Map<Declaration, Tree.AnyMethod> bodies,
            Set<Declaration> helpers) {
        var model = method.getDeclarationModel();
        if (!exactCursor(model.getType(), method.getUnit())) return;
        helpers.add(model);
        bodies.put(model, method);
    }

    private static Set<Declaration> identities() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    private void select(Class model, Type applied, Function slot, ScalarIr.Reference parent, ScalarIr.Kind result) {
        if (!(model.getDirectMember(slot.getName(), null, false) instanceof Function method)
                || !method.isShared() || !method.isActual() || method.getRefinedDeclaration() != slot
                || !method.getTypeParameters().isEmpty() || method.getParameterLists().size() != 1
                || !method.getFirstParameterList().getParameters().isEmpty()
                || !method.getType().isExactly(applied.getTypedReference(slot, List.of()).getType())) return;
        parents.put(model, parent);
        results.put(method, result);
    }

    static boolean exactCursor(Type type, Unit unit) {
        return type != null && type.resolveAliases().getDeclaration() == unit.getIteratorDeclaration()
                && LinkedSingleton.Numeric.FLOAT.cursor.equals(LinkedSingleton.carrier(type, false,
                        Set.of(LinkedSingleton.Numeric.FLOAT)));
    }

    ScalarIr.Reference parent(Declaration model) { return parents.get(model); }
    ScalarIr.Kind result(Declaration method) {
        return method != null && parents.containsKey(method.getContainer()) ? results.get(method) : null;
    }

    boolean publicListing(Tree.SequenceEnumeration sequence) { return publicListings.contains(sequence); }

    boolean publicBinding(Declaration declaration) { return publicBindings.contains(declaration); }

    boolean publicBinding(Node site) { return publicBinding(binding(site)); }

    ScalarIr.Reference iterable(Tree.Term term, LinkedIterable iterable) {
        var type = term.getTypeModel();
        var carrier = publicBinding(term) || ungroup(term) instanceof Tree.SequenceEnumeration sequence && publicListing(sequence)
                ? iterable.carrier(type) : null;
        if (carrier == null && type != null) carrier = parent(type.resolveAliases().getDeclaration());
        return LinkedIterable.floatTransport(carrier) ? carrier : null;
    }

    boolean projectedParent(ClassOrInterface model, Type type, LinkedIterable iterable) {
        var parent = parent(model);
        return parent != null && (parent.equals(iterable.carrier(type))
                || LinkedSingleton.Numeric.FLOAT.cursor.equals(parent) && exactCursor(type, model.getUnit()));
    }
}
