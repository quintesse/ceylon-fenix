package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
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
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Proves bounded uses of private collection carriers. */
final class SequenceViewUses {
    private final Predicate<Declaration> tails;
    private Predicate<Tree.StaticMemberOrTypeExpression> singletonTail = member -> false;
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
    private final Predicate<Declaration> rangeCollection;
    private final Predicate<Declaration> rangeSlices;
    record TupleUses(Predicate<Type> exact, Predicate<Type> pair, Predicate<Type> transport, Declaration rest,
                     Declaration sequenceRest, Set<Declaration> reads, Map<Declaration, ScalarIr.TupleSlice> slices,
                     Declaration terminalSpan, Declaration terminalMeasure, Declaration split,
                     Predicate<Declaration> append, Declaration reversed, Predicate<Type> reverseInput,
                     Predicate<Tree.InvocationExpression> variadicSpread, boolean explicitRoots) {}
    private TupleUses tuples;
    private Set<Tree.Term> materializedTuples = Set.of();

    void allowMaterializedTuples(Set<Tree.Term> expressions) {
        materializedTuples = expressions;
    }
    record ChainUses(Predicate<Declaration> method, Declaration iterator, Set<Declaration> getters, Set<Declaration> queries,
                     Predicate<Type> transport, Set<Tree.Term> comprehensionSources,
                     Set<Tree.QualifiedMemberExpression> querySites, Predicate<Tree.InvocationExpression> registered) {}
    private ChainUses chain;
    record BoundedStreamUses(Predicate<Type> transport, Set<Declaration> iterators, Declaration next,
                             Predicate<Tree.QualifiedMemberExpression> terminal, Set<Declaration> terminalMethods,
                             Set<Declaration> terminalFunctions, String diagnostic) {
        BoundedStreamUses(Predicate<Type> transport, Set<Declaration> iterators, Declaration next, String subject) {
            this(transport, iterators, next, member -> false, Set.of(), Set.of(),
                    subject + " requires ordinary traversal, direct iteration, an immutable local or a direct typed helper");
        }
    }
    private BoundedStreamUses boundedStream;
    private Set<Declaration> privateStreamBindings;
    private Predicate<Type> tentativeRangeParameter;
    private Set<PrivateCall> pendingPrivateCalls;
    private Set<Node> pendingPrivateReturns;
    private boolean pendingPrivateRejection;
    private Predicate<Type> streamPairs;
    private boolean exactStreamTransport;
    record DefaultOwners(Predicate<Tree.Term> producer,
                         java.util.function.Function<Tree.InvocationExpression, Tree.Term> receiver) {}
    private DefaultOwners defaultOwners;
    private final Map<Value, Tree.Term> ownerInitializers = new IdentityHashMap<>();
    private final Map<Function, List<Tree.Term>> ownerReturns = new IdentityHashMap<>();
    private final Map<Tree.InvocationExpression, Tree.Term> ownerReceivers = new java.util.LinkedHashMap<>();
    private final Set<OwnerUse> activeOwners = new HashSet<>();
    record JoinedUses(Predicate<Declaration> method, Set<Declaration> reads, Predicate<Type> transport,
                      TupleUses tuple, Declaration reversed, Set<Declaration> slices, Declaration split,
                      java.util.function.Function<Tree.ElementRange, Declaration> rangedSlot, ViewCopies copies) {}
    private JoinedUses joined;
    private final Set<Declaration> joinedSlices = new LinkedHashSet<>();

    Set<Declaration> joinedSlices() {
        return Set.copyOf(joinedSlices);
    }
    record ViewCopies(Declaration array, Predicate<Type> input, Declaration sublist,
                      Set<Tree.InvocationExpression> sites) {}
    private ViewCopies viewCopies;
    private BlockedTupleTerminals blockedTupleTerminals;
    private Set<Declaration> leadingMembers = Set.of();
    private Set<Declaration> conversionMembers = Set.of();
    private boolean rangeCollections;
    private final Map<Node, Node> parents = new IdentityHashMap<>();
    private final Map<Node, String> sources = new IdentityHashMap<>();
    private final Map<Declaration, List<Tree.StaticMemberOrTypeExpression>> references = new IdentityHashMap<>();
    private final Map<Function, Tree.AnyMethod> methods = new IdentityHashMap<>();
    private final Map<Function, List<Node>> rangeReturns = new IdentityHashMap<>();
    private final List<Tree.Term> producers = new ArrayList<>();
    private final Set<Node> reported = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Use> visited = new HashSet<>();
    private final Set<Use> active = new HashSet<>();

    private record Call(Function target, Tree.InvocationExpression invocation, Call caller) {}
    private record OwnerUse(Tree.Term term, Call call) {}
    private enum Flow {
        ORIGINAL, DERIVED, VIEW, REVERSED_JOIN, SPANNED, TUPLE_SPANNED, TUPLE_REVERSED, TUPLE_RESTORED,
        PAIR, PAIR_LEFT, PAIR_RIGHT, PAIR_BOTH, TUPLE_SPLIT_PAIR;

        boolean isPair() {
            return this == PAIR || this == PAIR_LEFT || this == PAIR_RIGHT || this == PAIR_BOTH || this == TUPLE_SPLIT_PAIR;
        }

        boolean isView() {
            return this == VIEW || this == REVERSED_JOIN;
        }

        boolean isTupleReversal() {
            return this == TUPLE_REVERSED || this == TUPLE_RESTORED;
        }

        Flow reversed() {
            // Reversing a Reverse over a join restores its captured operand.
            return switch (this) {
                case ORIGINAL -> REVERSED_JOIN;
                case REVERSED_JOIN -> ORIGINAL;
                default -> this;
            };
        }
    }
    private record Use(Tree.Term term, Call call, Flow flow) {}

    static final class BlockedTupleTerminals {
        private final Set<Use> uses = new LinkedHashSet<>();

        boolean isEmpty() {
            return uses.isEmpty();
        }

        private void add(Tree.Term tuple, Call call) {
            uses.add(new Use(tuple, call, Flow.DERIVED));
        }
    }

    SequenceViewUses(Predicate<Declaration> tails, Predicate<Declaration> sublists,
                     Declaration reversed, Set<Declaration> reads,
                     Declaration sequence, Map<Declaration, Declaration> slots,
                     Predicate<Type> sequenceType, Predicate<Type> iterableType, List<Diagnostic> diagnostics) {
        this(tails, sublists, reversed, reads, sequence, slots, sequenceType, iterableType, diagnostics,
                null, null, t -> false, t -> false, d -> false, d -> false);
    }

    SequenceViewUses(Predicate<Declaration> rangeRead, Predicate<Declaration> rangeIterator, Predicate<Type> rangeType,
                     Predicate<Type> optionalRange, Predicate<Type> expandedRange, Predicate<Declaration> rangeCollection,
                     Predicate<Declaration> rangeSlices, Declaration reversed, Set<Declaration> derivedReads, Declaration sequence,
                     Map<Declaration, Declaration> slots, Predicate<Type> derivedType, List<Diagnostic> diagnostics) {
        this(d -> false, d -> false, reversed, derivedReads, sequence, slots, rangeType, derivedType, diagnostics,
                rangeIterator, rangeRead, optionalRange, expandedRange, rangeCollection, rangeSlices);
    }

    private SequenceViewUses(Predicate<Declaration> tails, Predicate<Declaration> sublists,
                             Declaration reversed, Set<Declaration> reads,
                             Declaration sequence, Map<Declaration, Declaration> slots,
                             Predicate<Type> sequenceType, Predicate<Type> iterableType,
                             List<Diagnostic> diagnostics, Predicate<Declaration> rangeIterator,
                             Predicate<Declaration> rangeRead, Predicate<Type> optionalRange,
                             Predicate<Type> expandedRange, Predicate<Declaration> rangeCollection,
                             Predicate<Declaration> rangeSlices) {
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
        this.rangeCollection = rangeCollection;
        this.rangeSlices = rangeSlices;
    }

    SequenceViewUses(TupleUses tuples, Map<Declaration, Declaration> slots, List<Diagnostic> diagnostics) {
        this(d -> false, d -> false, null, Set.of(), null, slots, tuples.transport(), tuples.transport(), diagnostics);
        this.tuples = tuples;
    }

    SequenceViewUses(ChainUses chain, List<Diagnostic> diagnostics) {
        this(d -> false, d -> false, null, Set.of(), null, Map.of(), chain.transport(), chain.transport(), diagnostics);
        this.chain = chain;
    }

    SequenceViewUses(BoundedStreamUses stream, List<Diagnostic> diagnostics) {
        this(d -> false, d -> false, null, Set.of(), null, Map.of(), stream.transport(), stream.transport(), diagnostics);
        boundedStream = stream;
    }

    SequenceViewUses(JoinedUses joined, Map<Declaration, Declaration> slots, List<Diagnostic> diagnostics) {
        this(d -> false, d -> false, null, Set.of(), null, slots, joined.transport(), joined.tuple().transport(), diagnostics);
        this.joined = joined;
        this.viewCopies = joined.copies();
    }

    void trackViewCopies(ViewCopies copies) {
        viewCopies = copies;
    }

    void recognizeSingletonTails(Predicate<Tree.StaticMemberOrTypeExpression> singletonTail) {
        this.singletonTail = singletonTail;
    }

    private Set<Tree.InvocationExpression> terminalReceiverCalls = Set.of();

    void allowTerminalReceiverCalls(Set<Tree.InvocationExpression> calls) {
        terminalReceiverCalls = calls;
    }

    void trackBlockedTupleTerminals(BlockedTupleTerminals blockedTupleTerminals) {
        this.blockedTupleTerminals = blockedTupleTerminals;
    }

    void trackDefaultOwners(DefaultOwners owners) {
        defaultOwners = owners;
    }

    void requireExactStreamTransport() {
        exactStreamTransport = true;
    }

    void trackPrivateRangeBindings(Set<Declaration> bindings, Predicate<Type> tentativeRangeParameter) {
        privateStreamBindings = bindings;
        this.tentativeRangeParameter = tentativeRangeParameter;
    }

    void check(List<CheckedUnit> units, List<? extends Tree.Term> roots, Set<Declaration> leadingMembers,
               Set<Declaration> conversionMembers) {
        producers.addAll(roots);
        index(units, leadingMembers, conversionMembers);
        for (var producer : producers) follow(producer, null, rootFlow(producer));
        if (tentativeRangeParameter != null) retainUnconstrainedRangeParameters();
        ownerReceivers.forEach((site, receiver) -> {
            if (!defaultOwner(receiver, null))
                diagnostics.add(ScalarLowering.diagnostic(sources.get(site), site, Diagnostic.Origin.UNSUPPORTED,
                        "Fixed-pair projection requires a receiver using the original lazy Iterable.map default"));
        });
    }

    private record PrivateCall(Declaration binding, Tree.InvocationExpression invocation) {}
    private record TentativeRangeUse(Set<Declaration> bindings, Set<PrivateCall> calls, Set<Node> returns,
                                     boolean collections) {}

    private void retainUnconstrainedRangeParameters() {
        var candidates = new ArrayList<TentativeRangeUse>();
        for (var method : methods.values()) {
            if (!helper(method)) continue;
            for (var formal : method.getDeclarationModel().getFirstParameterList().getParameters()) {
                if (formal.getModel() instanceof Value parameter && tentativeRangeParameter.test(parameter.getType())) {
                    var use = tentativeRangeUse(method, parameter);
                    if (use != null) candidates.add(use);
                }
            }
        }
        // Check agreement only for signatures with competing Range carriers.
        // Derived sequences keep the existing bounded-use proof.
        boolean removed;
        do {
            var calls = new HashSet<PrivateCall>();
            var returns = Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());
            for (var use : candidates) {
                calls.addAll(use.calls());
                returns.addAll(use.returns());
            }
            removed = candidates.removeIf(use -> use.bindings().stream().anyMatch(binding ->
                    !privateStreamBindings.contains(binding) && binding instanceof TypedDeclaration typed
                            && tentativeRangeParameter.test(typed.getType())
                            && !coveredPrivateSignature(binding, calls, returns)));
        } while (removed);
        for (var use : candidates) {
            privateStreamBindings.addAll(use.bindings());
            rangeCollections |= use.collections();
        }
    }

    private TentativeRangeUse tentativeRangeUse(Tree.AnyMethod method, Value parameter) {
        var bindings = privateStreamBindings;
        var collections = rangeCollections;
        var blocked = blockedTupleTerminals;
        privateStreamBindings = Collections.newSetFromMap(new IdentityHashMap<>());
        blockedTupleTerminals = null;
        pendingPrivateCalls = new HashSet<>();
        pendingPrivateReturns = Collections.newSetFromMap(new IdentityHashMap<>());
        pendingPrivateRejection = false;
        visited.clear();
        try {
            followBinding(parameter, method, null, Flow.ORIGINAL);
            return pendingPrivateRejection ? null
                    : new TentativeRangeUse(privateStreamBindings, pendingPrivateCalls, pendingPrivateReturns, rangeCollections);
        } finally {
            privateStreamBindings = bindings;
            rangeCollections = collections;
            blockedTupleTerminals = blocked;
            pendingPrivateCalls = null;
            pendingPrivateReturns = null;
        }
    }

    private boolean coveredPrivateSignature(Declaration binding, Set<PrivateCall> calls, Set<Node> returns) {
        if (binding instanceof Function function && !returns.containsAll(rangeReturns.getOrDefault(function, List.of())))
            return false;
        var method = switch (binding) {
            case Function function -> function;
            case Value parameter when parameter.isParameter() -> parameter.getInitializerParameter().getDeclaration();
            default -> null;
        };
        return method == null || references.getOrDefault(method, List.of()).stream()
                .allMatch(reference -> calls.contains(new PrivateCall(binding, directInvocation(reference))));
    }

    /** Select transport already supported by the private stream lowering. */
    void selectPrivateStreamRoots(List<CheckedUnit> units, List<? extends Tree.Term> roots,
            java.util.function.BiConsumer<Tree.Term, Set<Declaration>> select) {
        if (roots.isEmpty()) return;
        index(units, Set.of(), Set.of());
        var bindings = Collections.newSetFromMap(new IdentityHashMap<Declaration, Boolean>());
        privateStreamBindings = bindings;
        try {
            for (var root : roots) {
                visited.clear();
                reported.clear();
                diagnostics.clear();
                bindings.clear();
                follow(root, null, Flow.ORIGINAL);
                if (diagnostics.isEmpty()) select.accept(root, bindings);
            }
        } finally {
            privateStreamBindings = null;
        }
    }

    void checkStreamPairs(List<CheckedUnit> units, List<Tree.Term> roots, Predicate<Type> pairs) {
        streamPairs = pairs;
        check(units, roots, Set.of(), Set.of());
    }

    void checkBlocked(List<CheckedUnit> units, BlockedTupleTerminals blocked, Set<Declaration> leadingMembers,
                      Set<Declaration> conversionMembers) {
        index(units, leadingMembers, conversionMembers);
        for (var use : blocked.uses) follow(use.term(), use.call(), use.flow());
    }

    private Flow rootFlow(Tree.Term producer) {
        if (streamPairs != null && streamPairs.test(producer.getTypeModel())) return Flow.PAIR_BOTH;
        if (tuples != null && tuples.pair().test(producer.getTypeModel())) return Flow.PAIR;
        if (producer instanceof Tree.InvocationExpression invocation && conversion(invocation)) return Flow.DERIVED;
        if (viewCopies != null && joined == null) {
            if (producer instanceof Tree.StaticMemberOrTypeExpression member && slot(member.getDeclaration()) == reversed)
                return Flow.VIEW;
            if (producer instanceof Tree.InvocationExpression invocation
                    && invocation.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member
                    && slot(member.getDeclaration()) == viewCopies.sublist()) return Flow.VIEW;
        }
        return Flow.ORIGINAL;
    }

    private void index(List<CheckedUnit> units, Set<Declaration> leadingMembers, Set<Declaration> conversionMembers) {
        this.leadingMembers = leadingMembers;
        this.conversionMembers = conversionMembers;
        for (var unit : units) unit.compilationUnit().visit(new Visitor() {
            private Node parent;

            @Override public void visit(Tree.AnnotationList node) {}

            @Override public void visitAny(Node node) {
                parents.put(node, parent);
                sources.put(node, unit.sourceName());
                if (defaultOwners != null) indexOwner(node);
                if (node instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() != null) {
                    var declaration = member.getDeclaration();
                    references.computeIfAbsent(declaration, ignored -> new ArrayList<>()).add(member);
                    if (chain != null && chain.method().test(declaration)) {
                        var invocation = directInvocation(member);
                        if (invocation == null) reject(member);
                        else if (!chain.registered().test(invocation) && declaration.getRefinedDeclaration() == declaration)
                            producers.add(invocation);
                        // Exact Empty returns an existing value. Any chain reaching the input is followed below.
                    }
                    if (joined != null && joined.method().test(declaration)) {
                        var invocation = directInvocation(member);
                        if (invocation == null) reject(member);
                        else if (!joined.tuple().exact().test(invocation.getTypeModel())) producers.add(invocation);
                    }
                    if (tails.test(slot(declaration)) && !singletonTail.test(member)) producers.add(member);
                    if (tuples == null && rangeIterator == null && slot(declaration) == reversed && !member.getTypeModel().isExactly(member.getUnit().getEmptyType()))
                        producers.add(member);
                    if (sublists.test(slot(declaration))) {
                        var invocation = directInvocation(member);
                        if (invocation == null) reject(member);
                        else producers.add(invocation);
                    }
                }
                if (tuples != null && !tuples.explicitRoots() && node instanceof Tree.Term term && tuples.exact().test(term.getTypeModel())
                        && (term instanceof Tree.Tuple || term instanceof Tree.InvocationExpression
                            || term instanceof Tree.BaseMemberExpression)) producers.add(term);
                if (tuples != null && !tuples.explicitRoots() && node instanceof Tree.InvocationExpression invocation && conversion(invocation))
                    producers.add(invocation);
                if (node instanceof Tree.AnyMethod method && method.getDeclarationModel().isToplevel())
                    methods.put(method.getDeclarationModel(), method);
                if (tentativeRangeParameter != null) {
                    if (node instanceof Tree.Return returned && returned.getDeclaration() instanceof Function function
                            && returned.getExpression() != null)
                        rangeReturns.computeIfAbsent(function, ignored -> new ArrayList<>()).add(returned);
                    if (node instanceof Tree.MethodDeclaration method && method.getSpecifierExpression() != null)
                        rangeReturns.computeIfAbsent(method.getDeclarationModel(), ignored -> new ArrayList<>())
                                .add(method.getSpecifierExpression());
                }
                var outer = parent;
                parent = node;
                super.visitAny(node);
                parent = outer;
            }
        });
    }

    private void indexOwner(Node node) {
        switch (node) {
            case Tree.AttributeDeclaration local
                    when immutableLocal(local.getDeclarationModel())
                        && local.getSpecifierOrInitializerExpression() instanceof Tree.SpecifierExpression specifier
                        && !(specifier instanceof Tree.LazySpecifierExpression) ->
                ownerInitializers.put(local.getDeclarationModel(), specifier.getExpression());
            case Tree.Variable local
                    when parents.get(local) instanceof Tree.LetClause && immutableLocal(local.getDeclarationModel())
                        && local.getSpecifierExpression() != null ->
                ownerInitializers.put(local.getDeclarationModel(), local.getSpecifierExpression().getExpression());
            case Tree.Return returned when returned.getDeclaration() instanceof Function method && returned.getExpression() != null ->
                ownerReturns.computeIfAbsent(method, ignored -> new ArrayList<>()).add(returned.getExpression());
            case Tree.InvocationExpression invocation -> {
                var receiver = defaultOwners.receiver().apply(invocation);
                if (receiver != null) ownerReceivers.put(invocation, receiver);
            }
            default -> {}
        }
    }

    private boolean defaultOwner(Tree.Term term, Call call) {
        if (defaultOwners.producer().test(term)) return true;
        var use = new OwnerUse(term, call);
        if (!activeOwners.add(use)) return false;
        try {
            return switch (term) {
                case Tree.Expression expression -> defaultOwner(expression.getTerm(), call);
                case Tree.LetExpression let -> defaultOwner(let.getLetClause().getExpression(), call);
                case Tree.BaseMemberExpression read
                        when read.getDeclaration() instanceof Value value && immutableLocal(value) -> {
                    var initializer = ownerInitializers.get(value);
                    yield initializer != null ? defaultOwner(initializer, call) : defaultOwnerParameter(value, call);
                }
                case Tree.InvocationExpression invocation
                        when invocation.getPrimary() instanceof Tree.BaseMemberExpression member
                            && member.getDeclaration() instanceof Function target -> defaultOwnerReturn(target, invocation, call);
                default -> false;
            };
        } finally {
            activeOwners.remove(use);
        }
    }

    private boolean defaultOwnerParameter(Value parameter, Call call) {
        var formal = parameter.getInitializerParameter();
        if (formal == null || !(formal.getDeclaration() instanceof Function target) || !helper(methods.get(target)))
            return false;
        int position = target.getFirstParameterList().getParameters().indexOf(formal);
        if (position < 0) return false;
        for (var context = call; context != null; context = context.caller())
            if (context.target() == target)
                return defaultOwnerArgument(context.invocation(), position, context.caller());
        // A projection inside a helper must be safe for every direct caller.
        return references.getOrDefault(target, List.of()).stream()
                .allMatch(reference -> defaultOwnerArgument(directInvocation(reference), position, null));
    }

    private boolean defaultOwnerArgument(Tree.InvocationExpression invocation, int position, Call call) {
        if (invocation == null || invocation.getPositionalArgumentList() == null) return false;
        var arguments = invocation.getPositionalArgumentList().getPositionalArguments();
        return position < arguments.size() && arguments.get(position) instanceof Tree.ListedArgument argument
                && defaultOwner(argument.getExpression(), call);
    }

    private boolean defaultOwnerReturn(Function target, Tree.InvocationExpression invocation, Call caller) {
        var method = methods.get(target);
        if (!helper(method) || recursiveCall(target, caller)) return false;
        var call = new Call(target, invocation, caller);
        if (method instanceof Tree.MethodDeclaration expression && expression.getSpecifierExpression() != null)
            return defaultOwner(expression.getSpecifierExpression().getExpression(), call);
        var returns = ownerReturns.getOrDefault(target, List.of());
        return !returns.isEmpty() && returns.stream().allMatch(result -> defaultOwner(result, call));
    }

    private boolean conversion(Tree.InvocationExpression invocation) {
        return invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && conversionMembers.contains(member.getDeclaration());
    }

    boolean usesRangeCollections() {
        return rangeCollections;
    }

    private Declaration slot(Declaration declaration) {
        return slots.getOrDefault(declaration, declaration);
    }

    private void follow(Tree.Term value, Call call, Flow flow) {
        if (materializedTuples.contains(value)) return;
        var use = new Use(value, call, flow);
        if (active.contains(use)) {
            if (pendingPrivateCalls == null) reject(value);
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
        boolean derived = flow == Flow.DERIVED;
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
                if (flow == Flow.TUPLE_SPANNED || flow.isTupleReversal()) {
                    var policy = joined == null ? tuples : joined.tuple();
                    var slot = slot(member.getDeclaration());
                    if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()) {
                        reject(member);
                    } else if (flow.isTupleReversal() && slot == policy.reversed()) {
                        // Reverse.reversed returns its captured Tuple. Keep its carrier proof.
                        follow(member, call, flow == Flow.TUPLE_REVERSED ? Flow.TUPLE_RESTORED : Flow.TUPLE_REVERSED);
                    } else if (!policy.reads().contains(slot) || slot instanceof Function && directInvocation(member) == null) {
                        reject(member);
                    }
                    return;
                }
                if (flow.isPair()) {
                    var tuple = member.getUnit().getTupleDeclaration();
                    if (member.getMemberOperator() instanceof Tree.MemberOp && !member.getStaticMethodReference()
                            && member.getDeclaration() == tuple.getMember("first", null, false))
                        projectPair(member, call, flow, 0);
                    else reject(member);
                    return;
                }
                if (leadingMembers.contains(member.getDeclaration()) && (rangeIterator == null || derived)
                        && (joined == null || derived)) {
                    // withLeading retains the terminal. Keep proving its origin after repacking.
                    var invocation = directInvocation(member);
                    if (!(member.getMemberOperator() instanceof Tree.MemberOp) || invocation == null) reject(member);
                    else if (blockedTupleTerminals != null) blockedTupleTerminals.add(invocation, call);
                    else if (joined != null || tuples != null && tuples.explicitRoots()) follow(invocation, call, Flow.DERIVED);
                    return;
                }
                if ((rangeIterator == null || derived) && (joined == null || derived)
                        && conversionMembers.contains(member.getDeclaration())) {
                    // The Tuple proof starts separately at the closed result.
                    if (!(member.getMemberOperator() instanceof Tree.MemberOp) || directInvocation(member) == null)
                        reject(member);
                    return;
                }
                var slot = slot(member.getDeclaration());
                if (chain != null) {
                    if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()) reject(member);
                    else if (chain.getters().contains(slot)) chain.querySites().add(member);
                    else if (directInvocation(member) == null) reject(member);
                    else if (chain.queries().contains(slot)) chain.querySites().add(member);
                    else if (slot != chain.iterator() && !chain.method().test(slot)) reject(member);
                } else if (joined != null && derived) {
                    followTupleMember(joined.tuple(), value, call, true, member, slot);
                } else if (joined != null) {
                    if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()) {
                        reject(member);
                    } else if (slot == joined.reversed() || slot == viewCopies.sublist()) {
                        var view = slot == joined.reversed() ? member : directInvocation(member);
                        if (view == null || !viewCopies.input().test(value.getTypeModel())) reject(member);
                        else follow(view, call, slot == joined.reversed() ? flow.reversed() : Flow.VIEW);
                    } else if (slot == joined.split() || joined.slices().contains(slot)) {
                        var invocation = directInvocation(member);
                        if (flow != Flow.ORIGINAL || invocation == null || !viewCopies.input().test(value.getTypeModel()))
                            reject(member);
                        else followJoinedSlice(invocation, call, slot);
                    } else if ((!joined.reads().contains(slot)
                            && (flow != Flow.ORIGINAL || !joined.method().test(member.getDeclaration())))
                            || slot instanceof Function && directInvocation(member) == null) reject(member);
                } else if (tuples != null) {
                    followTupleMember(tuples, value, call, derived, member, slot);
                } else if (derived) {
                    if (slot == reversed) follow(member, call, Flow.DERIVED);
                    else if (slot == sequence || rangeSlices.test(slot)) followInvocation(member, call);
                    else if (!reads.contains(slot) || slot instanceof Function && directInvocation(member) == null) reject(member);
                } else if (rangeIterator != null) {
                    if (rangeIterator.test(slot)) {
                        if (directInvocation(member) == null) reject(member);
                    } else if (rangeCollection.test(member.getDeclaration())) {
                        rangeCollections = true;
                        switch (member.getDeclaration().getName()) {
                            case "reversed" -> follow(member, call, Flow.DERIVED);
                            case "span", "spanFrom", "spanTo", "measure" -> followInvocation(member, call);
                            case "get", "getFromFirst" -> {
                                if (directInvocation(member) == null) reject(member);
                            }
                            case "size" -> {}
                            default -> throw new IllegalStateException();
                        }
                    } else if (!rangeRead.test(slot)) reject(member);
                } else if (slot == sequence) {
                    var invocation = directInvocation(member);
                    if (invocation == null) reject(member);
                    else follow(invocation, call, Flow.ORIGINAL);
                } else if (!reads.contains(slot) && slot != reversed && !tails.test(slot) && !sublists.test(slot)) reject(member);
                // Reversal, tails and sublists are checked separately as view producers.
            }
            case Tree.IndexExpression index when chain == null && index.getPrimary() == value && !index.getAssigned() -> {
                if (boundedStream != null) {
                    reject(index);
                    return;
                }
                if (flow.isPair()) {
                    var position = ScalarLowering.sequencePairIndex(index);
                    if (position < 0) reject(index);
                    else projectPair(index, call, flow, position);
                    return;
                }
                var policy = joined == null ? tuples : derived ? joined.tuple() : null;
                var slice = ScalarLowering.tupleBracketSlice(index);
                if (flow == Flow.TUPLE_SPANNED || flow.isTupleReversal()) {
                    if (!(index.getElementOrRange() instanceof Tree.Element)) reject(index);
                } else if (policy != null && !policy.explicitRoots() && policy.exact().test(value.getTypeModel())
                        && slice != null && (joined == null || openTuple(value))) {
                    followTupleSlice(index, call, policy, openTuple(value), slice);
                } else if (joined != null && index.getElementOrRange() instanceof Tree.ElementRange range) {
                    var slot = joined.rangedSlot().apply(range);
                    if (flow == Flow.ORIGINAL && slot != null && joined.slices().contains(slot)
                            && viewCopies.input().test(value.getTypeModel()))
                        followJoinedSlice(index, call, slot);
                    else reject(index);
                } else if ((tuples != null || joined != null) && !(index.getElementOrRange() instanceof Tree.Element)) reject(index);
                if (rangeIterator != null) {
                    rangeCollections = true;
                    if (index.getElementOrRange() instanceof Tree.ElementRange) follow(index, call, Flow.DERIVED);
                }
            }
            case Tree.IsOp test when test.getTerm() == value && !flow.isPair() && supportsGuard(value, derived) -> {}
            case Tree.Nonempty test when test.getTerm() == value && !flow.isPair() && supportsGuard(value, derived) -> {}
            case Tree.SpecifierOrInitializerExpression specifier -> followSpecifier(specifier, call, flow);
            case Tree.ListedArgument argument -> followArgument(argument, call, flow);
            case Tree.SpreadArgument spread when tuples != null && (flow == Flow.ORIGINAL || flow == Flow.DERIVED)
                    && parents.get(spread) instanceof Tree.PositionalArgumentList arguments
                    && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                    && tuples.variadicSpread().test(invocation) -> followVariadicSpread(spread, invocation, call, flow);
            case Tree.SpreadArgument spread when flow != Flow.TUPLE_SPANNED && !flow.isTupleReversal()
                    && !flow.isPair() && chain == null && boundedStream == null && (rangeIterator == null || derived)
                    && parents.get(spread) instanceof Tree.SequencedArgument arguments
                    && parents.get(arguments) instanceof Tree.Tuple tuple
                    && ScalarLowering.finalTupleSpread(arguments.getPositionalArguments()) -> {
                if (flow == Flow.SPANNED) reject(spread);
                else if (blockedTupleTerminals != null) blockedTupleTerminals.add(tuple, call);
                else if (joined != null || tuples != null && tuples.explicitRoots()) follow(tuple, call, Flow.DERIVED);
            }
            case Tree.Return returned -> followReturn(enclosingBody(returned), returned, call, flow);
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
        if (flow == Flow.TUPLE_SPLIT_PAIR) return Flow.TUPLE_SPANNED;
        if (flow == Flow.PAIR_BOTH || position == 0 && flow == Flow.PAIR_LEFT || position == 1 && flow == Flow.PAIR_RIGHT)
            return Flow.ORIGINAL;
        return null;
    }

    private void followJoinedSlice(Tree.Term slice, Call call, Declaration slot) {
        joinedSlices.add(slot);
        // Prefix and suffix in split produce only Empty, ArraySequence or the remembered joins.
        follow(slice, call, slot == joined.split() ? Flow.PAIR_BOTH : Flow.SPANNED);
    }

    private boolean openTuple(Tree.Term value) {
        return value.getUnit().isTupleLengthUnbounded(value.getTypeModel());
    }

    private void followTupleSlice(Tree.Term slice, Call call, TupleUses policy, boolean open, ScalarIr.TupleSlice kind) {
        if (joined != null)
            joinedSlices.add(kind == ScalarIr.TupleSlice.MEASURE ? policy.terminalMeasure() : policy.terminalSpan());
        var result = slice.getTypeModel();
        if (!result.isExactly(slice.getUnit().getEmptyType()))
            follow(slice, call, !open && policy.exact().test(result) ? Flow.ORIGINAL : Flow.TUPLE_SPANNED);
    }

    private void followTupleMember(TupleUses policy, Tree.Term value, Call call, boolean derived,
                                   Tree.QualifiedMemberExpression member, Declaration slot) {
        if (!(member.getMemberOperator() instanceof Tree.MemberOp) || member.getStaticMethodReference()) reject(member);
        else if (policy.exact().test(value.getTypeModel()) && slot == policy.rest() || derived && slot == policy.sequenceRest()) {
            if (!member.getTypeModel().isExactly(member.getUnit().getEmptyType()))
                follow(member, call, (joined == null ? derived : policy.exact().test(member.getTypeModel()))
                        ? Flow.DERIVED : Flow.ORIGINAL);
        } else if (policy.split() != null && slot == policy.split()) {
            var invocation = directInvocation(member);
            if (invocation == null) reject(member);
            else {
                if (joined != null) joinedSlices.add(policy.terminalSpan());
                follow(invocation, call, Flow.TUPLE_SPLIT_PAIR);
            }
        } else if (policy.exact().test(value.getTypeModel()) && policy.slices().containsKey(slot)
                && (joined == null || openTuple(value))) {
            var invocation = directInvocation(member);
            if (invocation == null) reject(member);
            else followTupleSlice(invocation, call, policy, openTuple(value), policy.slices().get(slot));
        } else if (policy.reversed() != null && slot == policy.reversed()
                && policy.exact().test(value.getTypeModel()) && policy.reverseInput().test(value.getTypeModel())) {
            follow(member, call, Flow.TUPLE_REVERSED);
        } else if (policy.append().test(member.getDeclaration())) followInvocation(member, call);
        else if (!policy.reads().contains(slot) || slot instanceof Function && directInvocation(member) == null) reject(member);
    }

    private void followInvocation(Tree.StaticMemberOrTypeExpression member, Call call) {
        var invocation = directInvocation(member);
        if (invocation == null) reject(member);
        else follow(invocation, call, Flow.DERIVED);
    }

    private void followSpecifier(Tree.SpecifierOrInitializerExpression specifier, Call call, Flow flow) {
        var use = parents.get(specifier);
        switch (use) {
            case Tree.ForIterator iterator when !flow.isPair() && iterator.getSpecifierExpression() == specifier
                    && (rangeIterator == null && tuples == null && joined == null && boundedStream == null
                        || parents.get(iterator) instanceof Tree.ForClause) -> {
                if (chain != null && parents.get(iterator) instanceof Tree.ForComprehensionClause)
                    chain.comprehensionSources().add(specifier.getExpression());
            }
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
                    && supportsGuard(specifier.getExpression(), flow == Flow.DERIVED) -> {
                if (local(variable.getDeclarationModel(), flow) || flow != Flow.DERIVED && expandedLocal(variable.getDeclarationModel()))
                    followBinding(variable.getDeclarationModel(), enclosingBody(variable), call, flow);
                // The exact Empty case contains no range-backed value.
                else if ((tuples == null && flow != Flow.DERIVED && !optionalRange.test(specifier.getExpression().getTypeModel()))
                        || !variable.getDeclarationModel().getType().isSubtypeOf(variable.getUnit().getEmptyType())) reject(variable);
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
            case Tree.MethodDeclaration method -> followReturn(method, specifier, call, flow);
            case null, default -> {
                if (flow.isPair()) rejectPair(specifier);
                else reject(specifier);
            }
        }
    }

    private boolean supportsGuard(Tree.Term value, boolean derived) {
        return chain == null && (tuples != null ? !tuples.exact().test(value.getTypeModel())
                : rangeIterator == null || derived || optionalRange.test(value.getTypeModel()));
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
        if (flow.isPair()) return (joined == null ? tuples : joined.tuple()).pair().test(type);
        if (rangeIterator != null || joined != null) return transportFor(flow).test(type);
        return sequenceType.test(type) || iterableType.test(type);
    }

    private boolean exactStreamTransport(Tree.Term source, Type expected, Flow flow) {
        return !exactStreamTransport || flow.isPair() || source.getTypeModel().resolveAliases().isExactly(expected.resolveAliases());
    }

    private Predicate<Type> transportFor(Flow flow) {
        return flow == Flow.DERIVED || flow == Flow.TUPLE_SPANNED || flow.isTupleReversal() ? iterableType : sequenceType;
    }

    private boolean expandedLocal(Value value) {
        return immutableLocal(value) && expandedRange.test(value.getType());
    }

    private boolean immutableLocal(Value value) {
        return !value.isVariable() && !value.isToplevel() && !value.isClassOrInterfaceMember();
    }

    private void followBinding(Declaration binding, Node body, Call call, Flow flow) {
        if (privateStreamBindings != null) privateStreamBindings.add(binding);
        for (var read : references.getOrDefault(binding, List.of())) {
            if (enclosingBody(read) == body) follow(read, call, flow);
            else reject(read);
        }
    }

    private void followArgument(Tree.ListedArgument argument, Call caller, Flow flow) {
        if (tuples != null && flow == Flow.ORIGINAL && parents.get(argument) instanceof Tree.SequencedArgument arguments
                && parents.get(arguments) instanceof Tree.SequenceEnumeration stream
                && ScalarLowering.listedPairElement(stream, argument.getExpression())) return;
        if (joined != null && !flow.isPair() && parents.get(argument) instanceof Tree.SequencedArgument arguments
                && parents.get(arguments) instanceof Tree.Tuple tuple && joined.tuple().pair().test(tuple.getTypeModel())) {
            if (flow != Flow.ORIGINAL || arguments.getPositionalArguments().size() != 2) reject(argument);
            else follow(tuple, caller, arguments.getPositionalArguments().getFirst() == argument ? Flow.PAIR_LEFT : Flow.PAIR_RIGHT);
            return;
        }
        if (flow.isView() && viewCopies != null && viewCopies.input().test(argument.getExpression().getTypeModel())
                && parents.get(argument) instanceof Tree.PositionalArgumentList arguments
                && arguments.getPositionalArguments().size() == 1
                && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                && invocation.getNamedArgumentList() == null
                && invocation.getPrimary() instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() == viewCopies.array()) {
            viewCopies.sites().add(invocation);
            return;
        }
        if (chain != null && parents.get(argument) instanceof Tree.PositionalArgumentList arguments
                && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && chain.method().test(member.getDeclaration())) {
            // Empty's refinement returns its argument, so this proof must continue from the call.
            if (member.getDeclaration() != member.getDeclaration().getRefinedDeclaration())
                follow(invocation, caller, flow);
            return;
        }
        if (joined != null && !flow.isPair() && parents.get(argument) instanceof Tree.PositionalArgumentList arguments
                && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && joined.method().test(member.getDeclaration())) {
            if (flow == Flow.SPANNED || flow == Flow.TUPLE_SPANNED || flow.isTupleReversal()) reject(argument);
            else if (joined.tuple().exact().test(invocation.getTypeModel())) follow(invocation, caller, Flow.DERIVED);
            return;
        }
        if (parents.get(argument) instanceof Tree.PositionalArgumentList arguments
                && parents.get(arguments) instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() instanceof Function target) {
            if (boundedStream != null && boundedStream.terminalFunctions().contains(target)) return;
            if (helper(methods.get(target)) && (pendingPrivateCalls != null || !recursiveCall(target, caller))) {
                int index = arguments.getPositionalArguments().indexOf(argument);
                var parameters = target.getFirstParameterList().getParameters();
                if (index >= 0 && index < parameters.size() && parameters.get(index).getModel() instanceof Value parameter
                        && local(parameter, flow) && exactStreamTransport(argument.getExpression(), parameter.getType(), flow)) {
                    if (pendingPrivateCalls != null && !pendingPrivateCalls.add(new PrivateCall(parameter, invocation))
                            && recursiveInvocation(invocation, caller)) return;
                    followBinding(parameter, methods.get(target), new Call(target, invocation, caller), flow);
                    return;
                }
            }
        }
        if (flow.isPair()) rejectPair(argument);
        else reject(argument);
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

    private boolean recursiveInvocation(Tree.InvocationExpression invocation, Call caller) {
        for (var call = caller; call != null; call = call.caller())
            if (call.invocation() == invocation) return true;
        return false;
    }

    private Tree.InvocationExpression directInvocation(Tree.StaticMemberOrTypeExpression function) {
        if (parents.get(function) instanceof Tree.InvocationExpression invocation && invocation.getPrimary() == function)
            return invocation;
        return null;
    }

    private void followReturn(Node body, Node site, Call call, Flow flow) {
        if (!(body instanceof Tree.AnyMethod method) || !helper(method)
                || !(flow.isPair() ? transport(method.getDeclarationModel().getType(), flow)
                        : transportFor(flow).test(method.getDeclarationModel().getType()))) {
            reject(site);
            return;
        }
        var target = method.getDeclarationModel();
        if (privateStreamBindings != null) privateStreamBindings.add(target);
        if (exactStreamTransport && !flow.isPair()) {
            var result = site instanceof Tree.Return returned ? returned.getExpression()
                    : ((Tree.SpecifierOrInitializerExpression) site).getExpression();
            if (!exactStreamTransport(result, target.getType(), flow)) {
                reject(site);
                return;
            }
        }
        // A view received as an argument can return only to that same call.
        // A view created within a helper may return from any direct call to it.
        if (pendingPrivateReturns != null) pendingPrivateReturns.add(site);
        if (call != null && call.target() == target) {
            if (pendingPrivateCalls != null) pendingPrivateCalls.add(new PrivateCall(target, call.invocation()));
            follow(call.invocation(), call.caller(), flow);
        } else {
            for (var reference : references.getOrDefault(target, List.of())) {
                var invocation = directInvocation(reference);
                if (invocation == null || !(reference instanceof Tree.BaseMemberExpression)) reject(reference);
                else {
                    if (pendingPrivateCalls != null) pendingPrivateCalls.add(new PrivateCall(target, invocation));
                    follow(invocation, null, flow);
                }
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
                    || chain == null && parent instanceof Tree.Comprehension) return parent;
        }
        return null;
    }

    private void reject(Node site) {
        if (pendingPrivateCalls != null) {
            pendingPrivateRejection = true;
            return;
        }
        if (reported.add(site))
            diagnostics.add(ScalarLowering.diagnostic(sources.get(site), site, Diagnostic.Origin.UNSUPPORTED,
                    chain != null ? "An Iterable.chain result requires traversal, a supported direct query, iterator(), another direct chain, or a direct typed helper"
                    : boundedStream != null ? boundedStream.diagnostic()
                    : joined != null ? "A joined sequence requires a supported read, traversal, direct join or direct typed helper"
                    : tuples != null ? "A fixed Tuple requires a supported read, traversal, or direct typed helper"
                    : rangeIterator == null ? "A sequence view requires a supported read, traversal, or direct typed helper"
                            : "An integer Range requires a supported read, traversal, or direct typed helper, including for range-backed views"));
    }

    private void rejectPair(Node site) {
        if (reported.add(site))
            diagnostics.add(ScalarLowering.diagnostic(sources.get(site), site, Diagnostic.Origin.UNSUPPORTED,
                    streamPairs != null ? "A projected-stream Tuple requires a two-name let, immutable local or direct typed helper"
                            : "A sequence-valued Tuple pair requires a positional read, immutable local or direct typed helper"));
    }
}
